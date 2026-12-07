// SPDX-License-Identifier: MIT
package com.alensw.jni;

import com.alensw.a.e;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Stack;
import java.util.concurrent.atomic.AtomicLong;

/** Android metadata adapters for Rust-owned traversal and stable scan order. */
public final class RustScanPriority {
    private static final boolean OPT_IN = true;
    private static final boolean AUDIT = false;
    private static final boolean WARM_START = false;
    private static final AtomicLong WARM_SELECTED = new AtomicLong();
    private static final int CHUNK = 128;
    private static final AtomicLong OPENED = new AtomicLong();
    private static final AtomicLong CLOSED = new AtomicLong();
    private static final AtomicLong ADDED = new AtomicLong();
    private static final AtomicLong TAKEN = new AtomicLong();
    private static final AtomicLong SORTED = new AtomicLong();
    private static final AtomicLong DATE_BATCHES = new AtomicLong();
    private static final boolean BATCH_DATE_CALLS = false;

    private RustScanPriority() {}

    public static Stack<File> pending() {
        if (!OPT_IN || !RustScannerEntry.ready()) return ScanPriority.pending();
        return new Pending();
    }

    public static void release(Stack<?> pending) {
        if (pending instanceof Pending) ((Pending)pending).release();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void order(ArrayList folders) {
        if (!OPT_IN || !RustScannerEntry.ready()) {
            ScanPriority.order(folders);
            return;
        }
        if (folders == null || folders.size() < 2) return;
        try {
            Batch batch = new Batch(folders.size());
            for (Object value : folders) {
                if (!(value instanceof File)) return;
                batch.add((File)value);
            }
            int[] indices = permutation(batch.items(), batch.values(), batch.paths(), batch.nativeDates);
            if (AUDIT && batch.nativeDates) DATE_BATCHES.incrementAndGet();
            for (int index = 0; index < indices.length; index++) {
                folders.set(index, batch.files[indices[index]]);
            }
            if (AUDIT) SORTED.incrementAndGet();
        } catch (RuntimeException ignored) {
            // Preserve the original scanner's behavior when ranking is unavailable.
        }
    }

    private static final class Batch {
        final File[] files;
        final long[] metadata;
        final StringBuilder pathUnits = new StringBuilder();
        final boolean nativeDates;
        int count;

        Batch(int capacity) {
            files = new File[capacity];
            if (capacity > Integer.MAX_VALUE / 4) throw new OutOfMemoryError();
            metadata = new long[capacity * 4];
            nativeDates = capacity > 1 && BATCH_DATE_CALLS && RustDates.ready();
        }

        void add(File file) {
            int at = count * 4;
            if (!nativeDates) {
                metadata[at] = MediaDates.isNew(file) ? 1 : 0;
                try {
                    metadata[at + 1] = file.lastModified();
                } catch (SecurityException ignored) {
                    metadata[at + 1] = 0;
                }
                metadata[at + 2] = MediaDates.created(file);
            }
            String path = file.getPath();
            pathUnits.append(path);
            metadata[at + 3] = path.length();
            files[count++] = file;
        }

        char[] paths() {
            char[] packed = new char[pathUnits.length()];
            pathUnits.getChars(0, packed.length, packed, 0);
            return packed;
        }

        long[] values() {
            return count == files.length ? metadata : Arrays.copyOf(metadata, count * 4);
        }

        File[] items() {
            return count == files.length ? files : Arrays.copyOf(files, count);
        }
    }

    private static final class Pending extends Stack<File> {
        private static final long serialVersionUID = 1L;
        private long handle = open();
        private int count;
        private final Batch single = new Batch(1);

        Pending() {
            if (AUDIT) OPENED.incrementAndGet();
        }

        private void submit(Batch batch) {
            count = RustScanPriority.add(handle, batch.items(), batch.values(), batch.paths(), batch.nativeDates);
            if (AUDIT) {
                ADDED.addAndGet(batch.count);
                if (batch.nativeDates) DATE_BATCHES.incrementAndGet();
            }
        }

        @Override public synchronized File push(File file) {
            if (handle != 0) {
                single.count=0; single.pathUnits.setLength(0);
                single.add(file);
                try {submit(single);} finally {single.files[0]=null;}
            }
            return file;
        }

        @Override public synchronized boolean addAll(Collection<? extends File> files) {
            if (handle == 0) return false;
            Iterator<? extends File> iterator = files.iterator();
            while (iterator.hasNext()) {
                Batch batch = new Batch(CHUNK);
                try {
                    while (batch.count < CHUNK && iterator.hasNext()) batch.add(iterator.next());
                } finally {
                    if (batch.count != 0) submit(batch);
                }
            }
            return !files.isEmpty();
        }

        @Override public synchronized File pop() {
            if (count == 0) throw new NoSuchElementException();
            File value = take(handle);
            count--;
            if (AUDIT) TAKEN.incrementAndGet();
            return value;
        }

        @Override public synchronized int size() { return count; }
        @Override public synchronized boolean isEmpty() { return count == 0; }

        @Override public synchronized void clear() {
            if (handle == 0) return;
            long replacement = open();
            close(handle);
            handle = replacement;
            count = 0;
        }

        synchronized void release() {
            if (handle == 0) return;
            close(handle);
            handle = 0;
            count = 0;
            if (AUDIT) CLOSED.incrementAndGet();
        }
    }

    public static ArrayList<File> warmSeed(ArrayList<File> indexed) {
        if (!WARM_START || !OPT_IN || !RustScannerEntry.ready() || indexed.isEmpty()) return null;
        // Pick at most one candidate from the already validated disk index.
        // The original worker still verifies its current local contents.
        ArrayList<File> one = new ArrayList<>(1);
        // Use the same constructor as the normal index loader. The early
        // worker cannot mutate the later traversal's queued File model.
        one.add(new e(indexed.get(0).getPath(), 0));
        if (AUDIT) WARM_SELECTED.incrementAndGet();
        return one;
    }

    public static long warmStartAudit() { return WARM_SELECTED.get(); }

    public static long[] audit() {
        return new long[]{OPENED.get(), CLOSED.get(), ADDED.get(), TAKEN.get(), SORTED.get()};
    }

    public static long dateBatchAudit() { return DATE_BATCHES.get(); }

    private static native long open();
    private static native int add(long handle, File[] files, long[] metadata, char[] paths, boolean nativeDates);
    private static native File take(long handle);
    private static native void close(long handle);
    private static native int[] permutation(File[] files, long[] metadata, char[] paths, boolean nativeDates);
}
