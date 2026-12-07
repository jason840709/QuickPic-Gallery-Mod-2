package com.alensw.jni;

import com.alensw.bean.CommonFile;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.lang.ref.PhantomReference;
import java.lang.ref.ReferenceQueue;
import java.lang.reflect.Array;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * Original DEX fields use the ArrayList descriptor, so keep that ABI. Never put
 * an element in ArrayList's private backing array. Rust owns the ordered slot
 * numbers and cursor. The Java array is just an unordered GC-visible object
 * heap, avoiding one global JNI reference per photo or a parallel Java list.
 */
public class RustPageList<E> extends ArrayList<E> implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Object[] EMPTY = new Object[0];
    static { System.loadLibrary("rust_quickpic"); }

    private transient long handle;
    private transient Object[] payload = EMPTY;
    // Projection of the last committed mutation, guarded by this monitor.
    private transient int length;
    private transient int committedHighWater;
    private transient int[] committedOrder = new int[0];
    private transient long committedGeneration;
    private transient int committedCursor = -1;
    private transient int committedHidden, committedOptions, committedMode;

    public RustPageList() { super(0); }
    public RustPageList(int capacity) { this(); ensureCapacity(capacity); }
    public RustPageList(Collection<? extends E> source) { this(); replaceContents(source); }

    private static final class Owner extends PhantomReference<RustPageList<?>> {
        final long handle;
        Owner(RustPageList<?> list, long handle) { super(list, Reaper.QUEUE); this.handle = handle; }
    }
    private static final class Reaper {
        static final ReferenceQueue<RustPageList<?>> QUEUE = new ReferenceQueue<>();
        static final ConcurrentHashMap<Owner, Boolean> LIVE = new ConcurrentHashMap<>();
        static {
            Thread reaper = new Thread(() -> {
                for (;;) {
                    try {
                        Owner owner = (Owner)QUEUE.remove();
                        LIVE.remove(owner);
                        dispose(owner.handle);
                    } catch (InterruptedException ignored) { }
                }
            }, "quickpic-page-lists");
            reaper.setDaemon(true);
            reaper.start();
        }
    }
    private long active() {
        if (handle == 0) {
            long allocated = open();
            try {
                Reaper.LIVE.put(new Owner(this, allocated), Boolean.TRUE);
                handle = allocated;
            } catch (RuntimeException | Error failed) {
                dispose(allocated);
                throw failed;
            }
        }
        return handle;
    }
    synchronized long nativeHandle() { return handle; }
    public synchronized long generation() {
        return committedGeneration;
    }
    public synchronized int cursor() {
        return committedCursor;
    }
    public synchronized void cursor(int index) {
        if (handle == 0 && index == -1) return;
        cursorNative(active(), true, index);
        committedCursor = index;
    }
    @Override public synchronized int size() { return length; }
    @Override public synchronized boolean isEmpty() { return length == 0; }
    @Override public synchronized void ensureCapacity(int capacity) {
        if (capacity <= payload.length) return;
        long grown = (long)payload.length + (payload.length >> 1) + 1;
        int next = (int)Math.min(Integer.MAX_VALUE, Math.max(10L, Math.max(capacity, grown)));
        payload = Arrays.copyOf(payload, next);
        committedOrder = Arrays.copyOf(committedOrder, next);
    }
    // The Rust high-water slot can be greater than length after a removal.
    // Trimming must not truncate live slots. clear/replace reclaim all excess.
    @Override public void trimToSize() { }
    private void elementIndex(int index) {
        if (index < 0 || index >= length) throw new IndexOutOfBoundsException("page " + index);
    }
    private void insertionIndex(int index) {
        if (index < 0 || index > length) throw new IndexOutOfBoundsException("page " + index);
    }
    @SuppressWarnings("unchecked") private E item(int slot) { return (E)payload[slot]; }
    @Override public synchronized E get(int index) {
        elementIndex(index);
        return item(committedOrder[index]);
    }
    @Override public synchronized E set(int index, E value) {
        elementIndex(index);
        int slot = entry(handle, index, 3);
        E previous = item(slot);
        payload[slot] = value;
        committedGeneration = generationNative(handle);
        return previous;
    }
    @Override public synchronized boolean add(E value) { add(length, value); return true; }
    @Override public synchronized void add(int index, E value) {
        insertionIndex(index);
        if (length == Integer.MAX_VALUE) throw new OutOfMemoryError("page list capacity");
        ensureCapacity(length + 1);
        int slot = entry(active(), index, 1);
        payload[slot] = value;
        committedHighWater=Math.max(committedHighWater,slot+1);
        System.arraycopy(committedOrder,index,committedOrder,index+1,length-index);
        committedOrder[index]=slot;
        committedGeneration=generationNative(handle);
        length++;
        modCount++;
    }
    @Override public synchronized E remove(int index) {
        elementIndex(index);
        int slot = entry(handle, index, 2);
        E previous = item(slot);
        payload[slot] = null;
        System.arraycopy(committedOrder,index+1,committedOrder,index,length-index-1);
        committedGeneration=generationNative(handle);
        length--;
        modCount++;
        return previous;
    }
    @Override public synchronized boolean remove(Object value) {
        int index = indexOf(value);
        if (index < 0) return false;
        remove(index);
        return true;
    }
    @Override public synchronized void clear() { install(EMPTY); }
    private void install(Object[] source) {
        if (handle != 0 || source.length != 0) replace(active(), source.length);
        payload = source;
        length = source.length;
        committedHighWater=length;
        committedOrder=new int[length];
        for(int i=0;i<length;i++)committedOrder[i]=i;
        committedGeneration=handle==0?0:generationNative(handle);
        modCount++;
    }
    /** Copy an observer's completed model as one transaction, never publish an empty intermediate list. */
    public void replaceContents(Collection<? extends E> source) {
        if (source == this) return;
        Object[] incoming = source.toArray();
        synchronized (this) { install(incoming); }
    }
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void replaceContents(ArrayList target, Collection source) {
        ((RustPageList)target).replaceContents(source);
    }
    /** Provider observer publishes a complete filtered list and its cursor together. */
    public static void replaceProvider(RustPageList<CommonFile> target, RustPageList<CommonFile> source,
                                       CommonFile selected, boolean includeFolders) {
        if (target == source && includeFolders) return;
        final Object[] incoming;
        int selectedIndex = -1;
        synchronized (source) {
            int[] order = source.length == 0 ? null : Arrays.copyOf(source.committedOrder,source.length);
            int size = source.length;
            if (!includeFolders && order != null) {
                size = 0;
                for (int slot : order) if (source.item(slot).h() != 'D') size++;
            }
            incoming = new Object[size];
            int index = 0;
            if (order != null) for (int slot : order) {
                CommonFile entry = source.item(slot);
                if (includeFolders || entry.h() != 'D') {
                    if (entry == selected) selectedIndex = index;
                    incoming[index++] = entry;
                }
            }
        }
        synchronized (target) {
            target.install(incoming);
            if (selectedIndex != -1) target.cursor(selectedIndex);
        }
    }
    @Override public boolean addAll(Collection<? extends E> source) { return addSnapshot(-1, source.toArray()); }
    @Override public boolean addAll(int index, Collection<? extends E> source) {
        if (index < 0) throw new IndexOutOfBoundsException("page " + index);
        return addSnapshot(index, source.toArray());
    }
    @SuppressWarnings("unchecked")
    private synchronized boolean addSnapshot(int index, Object[] incoming) {
        if (index == -1) index = length;
        insertionIndex(index);
        if (incoming.length == 0) return false;
        if (length == 0) { install(incoming); return true; }
        if (incoming.length > Integer.MAX_VALUE - committedHighWater) throw new OutOfMemoryError("page list capacity");
        ensureCapacity(committedHighWater + incoming.length);
        int[] slots=insertBulk(active(),index,incoming.length);
        System.arraycopy(committedOrder,index,committedOrder,index+slots.length,length-index);
        for(int i=0;i<slots.length;i++){payload[slots[i]]=incoming[i];committedHighWater=Math.max(committedHighWater,slots[i]+1);committedOrder[index+i]=slots[i];}
        length+=slots.length;committedGeneration=generationNative(handle);modCount++;return true;
    }
    @Override public synchronized Object[] toArray() { return toArray(new Object[length]); }
    @SuppressWarnings("unchecked")
    @Override public synchronized <T> T[] toArray(T[] dest) {
        if (dest.length < length) dest = (T[])Array.newInstance(dest.getClass().getComponentType(), length);
        if (length != 0) {
            int[] order = Arrays.copyOf(committedOrder,length);
            for (int i = 0; i < length; i++) dest[i] = (T)payload[order[i]];
        }
        if (dest.length > length) dest[length] = null;
        return dest;
    }
    @Override public synchronized Object clone() { return new RustPageList<>(this); }
    @Override public synchronized int indexOf(Object value) {
        for (int i = 0; i < length; i++) if (Objects.equals(value, get(i))) return i;
        return -1;
    }
    @Override public synchronized int lastIndexOf(Object value) {
        for (int i = length - 1; i >= 0; i--) if (Objects.equals(value, get(i))) return i;
        return -1;
    }
    @Override public boolean contains(Object value) { return indexOf(value) >= 0; }
    @Override public synchronized Iterator<E> iterator() { return listIterator(0); }
    @Override public synchronized ListIterator<E> listIterator() { return listIterator(0); }
    @Override public synchronized ListIterator<E> listIterator(int index) {
        insertionIndex(index);
        return new ListIterator<E>() {
            private int next = index, previous = -1, expected = modCount;
            private void check() { if (expected != modCount) throw new ConcurrentModificationException(); }
            @Override public boolean hasNext() { return next != size(); }
            @Override public boolean hasPrevious() { return next > 0; }
            @Override public int nextIndex() { return next; }
            @Override public int previousIndex() { return next - 1; }
            @Override public E next() {
                synchronized (RustPageList.this) {
                    check();
                    if (next >= length) throw new NoSuchElementException();
                    previous = next++;
                    return get(previous);
                }
            }
            @Override public E previous() {
                synchronized (RustPageList.this) {
                    check();
                    if (next <= 0) throw new NoSuchElementException();
                    previous = --next;
                    return get(previous);
                }
            }
            @Override public void remove() {
                synchronized (RustPageList.this) {
                    check();
                    if (previous < 0) throw new IllegalStateException();
                    RustPageList.this.remove(previous);
                    next = previous;
                    previous = -1;
                    expected = modCount;
                }
            }
            @Override public void set(E value) {
                synchronized (RustPageList.this) {
                    check();
                    if (previous < 0) throw new IllegalStateException();
                    RustPageList.this.set(previous, value);
                }
            }
            @Override public void add(E value) {
                synchronized (RustPageList.this) {
                    check();
                    RustPageList.this.add(next, value);
                    next++;
                    previous = -1;
                    expected = modCount;
                }
            }
        };
    }
    @Override public synchronized Spliterator<E> spliterator() {
        return Spliterators.spliterator(iterator(), length, Spliterator.ORDERED);
    }
    @Override public void forEach(Consumer<? super E> action) {
        Objects.requireNonNull(action);
        for (E element : this) action.accept(element);
    }
    @Override public boolean equals(Object other) {
        if (other == this) return true;
        if (!(other instanceof List)) return false;
        Iterator<?> right = ((List<?>)other).iterator();
        for (E left : this) if (!right.hasNext() || !Objects.equals(left, right.next())) return false;
        return !right.hasNext();
    }
    @Override public int hashCode() {
        int hash = 1;
        for (E value : this) hash = 31 * hash + Objects.hashCode(value);
        return hash;
    }
    @Override public synchronized List<E> subList(int from, int to) {
        insertionIndex(from); insertionIndex(to);
        if (to < from) throw new IllegalArgumentException();
        return new AbstractList<E>() {
            private int count = to - from, version = RustPageList.this.modCount;
            private void check() {
                if (version != RustPageList.this.modCount) throw new ConcurrentModificationException();
            }
            private void index(int i, int upper) {
                if (i < 0 || i >= upper) throw new IndexOutOfBoundsException();
            }
            @Override public int size() { synchronized (RustPageList.this) { check(); return count; } }
            @Override public E get(int i) {
                synchronized (RustPageList.this) { check(); index(i, count); return RustPageList.this.get(from + i); }
            }
            @Override public E set(int i, E value) {
                synchronized (RustPageList.this) { check(); index(i, count); return RustPageList.this.set(from + i, value); }
            }
            @Override public void add(int i, E value) {
                synchronized (RustPageList.this) {
                    check(); index(i, count + 1); RustPageList.this.add(from + i, value);
                    count++; version = RustPageList.this.modCount; modCount++;
                }
            }
            @Override public E remove(int i) {
                synchronized (RustPageList.this) {
                    check(); index(i, count); E result = RustPageList.this.remove(from + i);
                    count--; version = RustPageList.this.modCount; modCount++; return result;
                }
            }
        };
    }
    @Override protected synchronized void removeRange(int from, int to) {
        insertionIndex(from); insertionIndex(to);
        if (to < from) throw new IndexOutOfBoundsException();
        for (int i = to - 1; i >= from; i--) remove(i);
    }
    @Override public boolean removeAll(Collection<?> other) { return removeIf(other::contains); }
    @Override public boolean retainAll(Collection<?> other) { return removeIf(value -> !other.contains(value)); }
    @Override public boolean removeIf(Predicate<? super E> predicate) {
        Objects.requireNonNull(predicate);
        Object[] before=toArray();
        ArrayList<E> retained=new ArrayList<>(before.length);
        for(Object value:before) { @SuppressWarnings("unchecked") E item=(E)value; if(!predicate.test(item))retained.add(item); }
        if(retained.size()==before.length)return false;
        replaceContents(retained);return true;
    }
    @Override public synchronized void replaceAll(UnaryOperator<E> op) {
        Objects.requireNonNull(op);
        for (ListIterator<E> i = listIterator(); i.hasNext();) i.set(op.apply(i.next()));
        modCount++;
    }
    @SuppressWarnings("unchecked")
    @Override public synchronized void sort(Comparator<? super E> comparator) {
        if(length<2)return;
        Object[] before=toArray();
        int[] order=originalOrder(before,comparator);
        if(order==null || !applyPermutation(before,order))throw new ConcurrentModificationException();
    }
    private void merge(int[] indices, int[] scratch, int[] slots, Comparator<? super E> cmp, int lo, int hi) {
        if (hi - lo < 2) return;
        int mid = lo + (hi - lo) / 2;
        merge(indices, scratch, slots, cmp, lo, mid);
        merge(indices, scratch, slots, cmp, mid, hi);
        if (cmp.compare(item(slots[indices[mid - 1]]), item(slots[indices[mid]])) <= 0) return;
        System.arraycopy(indices, lo, scratch, lo, hi - lo);
        int a = lo, b = mid;
        for (int i = lo; i < hi; i++) {
            indices[i] = b == hi || (a < mid && cmp.compare(item(slots[scratch[a]]), item(slots[scratch[b]])) <= 0)
                    ? scratch[a++] : scratch[b++];
        }
    }
    /** Commit the existing Rust date sort permutation without O(n) JNI sets. */
    synchronized boolean applyPermutation(Object[] before, int[] order) {
        if (before.length != length) return false;
        int[] slots = Arrays.copyOf(committedOrder,length);
        for (int i = 0; i < length; i++) if (payload[slots[i]] != before[i]) return false;
        if (!reorder(handle, generation(), order)) return false;
        for(int i=0;i<length;i++)committedOrder[i]=slots[order[i]];
        committedGeneration=generationNative(handle);
        modCount++;
        return true;
    }
    private synchronized void writeObject(ObjectOutputStream stream) throws IOException {
        stream.writeInt(cursor());
        stream.writeInt(length);
        for (E item : this) stream.writeObject(item);
    }
    private void readObject(ObjectInputStream stream) throws IOException, ClassNotFoundException {
        int saved = stream.readInt(), count = stream.readInt();
        if (count < 0) throw new IOException("Invalid page list size");
        Object[] values = new Object[count];
        for (int i = 0; i < count; i++) values[i] = stream.readObject();
        install(values);
        cursor(saved);
    }
    public synchronized int albumState(int which) {
        switch(which){case 0:return committedHidden;case 1:return committedOptions;case 2:return committedMode;default:throw new IndexOutOfBoundsException();}
    }
    public synchronized void albumState(int which, int value) { albumState(active(), which, true, value); if(which==0)committedHidden=value!=0?1:0;else if(which==1)committedOptions=value;else if(which==2)committedMode=value; committedGeneration=generationNative(handle); }
    public synchronized boolean albumHashes(int effect, int hash) { return albumHashes(active(), effect, hash); }

    final synchronized void sortAlbumSlots(long before, long[] keys) {
        if (length < 2) return;
        if (!albumOrder(handle, before, keys)) throw new ConcurrentModificationException();
        committedOrder=Arrays.copyOf(snapshot(handle),payload.length);
        committedGeneration=generationNative(handle);
        modCount++;
    }
    // One slot projection for background workers requiring a stable snapshot.
    public final synchronized ArrayList<E> stableSnapshot() {
        ArrayList<E> copy = new ArrayList<>(length);
        if (length != 0) for (int slot : Arrays.copyOf(committedOrder,length)) copy.add(item(slot));
        return copy;
    }
    interface AlbumSlotVisitor<T> { void accept(int position, T item); }

    final synchronized void readAlbumSlots(AlbumSlotVisitor<E> accept) {
        if (length == 0) return;
        int[] slots = Arrays.copyOf(committedOrder,length);
        for (int index = 0; index < slots.length; index++) accept.accept(index, item(slots[index]));
    }

    private static native int albumState(long handle, int which, boolean set, int value);
    private static native boolean albumHashes(long handle, int effect, int hash);
    private static native boolean albumOrder(long handle, long generation, long[] keys);
    private static native long open();
    private static native void dispose(long handle);
    private static native int entry(long handle, int index, int effect);
    private static native int[] originalOrder(Object[] values,Comparator comparator);
    private static native int[] insertBulk(long handle,int index,int count);
    private static native long generationNative(long handle);
    private static native void replace(long handle, int count);
    private static native int[] snapshot(long handle);
    private static native boolean reorder(long handle, long generation, int[] permutation);
    private static native int cursorNative(long handle, boolean set, int cursor);
}
