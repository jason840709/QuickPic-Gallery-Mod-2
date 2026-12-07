// SPDX-License-Identifier: MIT
package com.alensw.jni;

import com.alensw.a.d;
import com.alensw.a.e;
import java.lang.reflect.Field;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicLong;

/** Use the app's own Android collator to prepare keys for a single Rust sort. */
final class RustNameSort {
    private static final boolean ENABLED = false;
    private static final boolean AUDIT = false;
    private static final AtomicLong SORTED = new AtomicLong();

    private RustNameSort() {}

    private static final class Original {
        final Comparator<?> localAsc, localDesc, folderAsc, folderDesc;
        final Field current, collator;
        final Class<?> ordinary, natural;

        Original() throws ReflectiveOperationException {
            Class<?> folders = Class.forName("com.alensw.a.x");
            localAsc = comparator(e.class, "j");
            localDesc = comparator(e.class, "k");
            folderAsc = comparator(folders, "d");
            folderDesc = comparator(folders, "e");
            current = Class.forName("com.alensw.b.b.b").getField("a");
            ordinary = current.getType();
            natural = Class.forName("com.alensw.b.b.a");
            collator = ordinary.getDeclaredField("a");
            collator.setAccessible(true);
        }

        private static Comparator<?> comparator(Class<?> owner, String name) throws ReflectiveOperationException {
            return (Comparator<?>)owner.getField(name).get(null);
        }
    }

    private static final class Settings {
        static final Original ORIGINAL = resolve();
        private static Original resolve() {
            try {
                System.loadLibrary("rust_quickpic");
                return new Original();
            } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
                return null;
            }
        }
    }

    static Object naturalMode() {
        try {
            Original original = Settings.ORIGINAL;
            if (original == null) return null;
            Object mode = original.current.get(null);
            return mode != null && mode.getClass() == original.natural ? mode : null;
        } catch (IllegalAccessException | RuntimeException unavailable) {
            return null;
        }
    }

    static boolean trySort(ArrayList<?> items, Comparator<?> comparator) {
        if (!ENABLED || items == null || items.getClass() != ArrayList.class || items.size() < 2) return false;
        try {
            Original original = Settings.ORIGINAL;
            if (original == null || comparator == null) return false;
            boolean folder = comparator == original.folderAsc || comparator == original.folderDesc;
            if (!folder && comparator != original.localAsc && comparator != original.localDesc) return false;
            boolean descending = comparator == original.folderDesc || comparator == original.localDesc;
            Object mode = original.current.get(null);
            if (mode == null) return false;
            boolean natural = mode.getClass() == original.natural;
            if (!natural && mode.getClass() != original.ordinary) return false;
            Collator collator = natural ? null : (Collator)((Collator)original.collator.get(mode)).clone();
            Object[] before = items.toArray();
            if (before.length > Integer.MAX_VALUE / 5) return false;
            int[] ranges = new int[before.length * 5];
            KeyBytes packed = new KeyBytes();
            TreeSet<String> pinned = folder ? new TreeSet<>(String.CASE_INSENSITIVE_ORDER) : null;
            TreeSet<String> regular = folder ? new TreeSet<>(String.CASE_INSENSITIVE_ORDER) : null;
            for (int index = 0; index < before.length; index++) {
                Object item = before[index];
                int slot = index * 5;
                if (item == null || item.getClass() != (folder ? e.class : d.class)) return false;
                if (folder) {
                    e album = (e)item;
                    int group = DateSort.pinned(album);
                    String path = album.getPath();
                    // The original album path equality takes precedence over the basename comparison.
                    if (!(group == 0 ? pinned : regular).add(path)) return false;
                    ranges[slot] = group;
                    packed.put(ranges, slot + 1, album.getName(), collator);
                    packed.put(ranges, slot + 3, path, collator);
                } else {
                    String name = ((d)item).b;
                    if (name == null) return false;
                    packed.put(ranges, slot + 1, name, collator);
                    ranges[slot + 3] = ranges[slot + 4] = packed.size;
                }
            }
            int[] indices = order(packed.bytes, ranges, folder, descending, natural);
            if (indices == null || original.current.get(null) != mode) return false;
            if (!RustDateSort.applyPermutation(items, before, indices)) return false;
            if (AUDIT) SORTED.incrementAndGet();
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError | OutOfMemoryError unavailable) {
            return false;
        }
    }

    private static final class KeyBytes {
        byte[] bytes = new byte[512];
        int size;

        void put(int[] ranges, int offset, String text, Collator collator) {
            byte[] order = collator == null ? null : collator.getCollationKey(text).toByteArray();
            long needed = size + (order == null ? 0L : order.length) + 2L * text.length();
            if (needed > Integer.MAX_VALUE - 8) throw new OutOfMemoryError("Name keys are too large");
            if (needed > bytes.length) {
                long grown = (long)bytes.length + (bytes.length >>> 1);
                bytes = Arrays.copyOf(bytes, (int)Math.min(Integer.MAX_VALUE - 8L, Math.max(needed, grown)));
            }
            if (order != null) {
                System.arraycopy(order, 0, bytes, size, order.length);
                size += order.length;
            }
            ranges[offset] = size;
            // Keep every UTF-16 unit, including surrogate pairs and unpaired units.
            for (int index = 0; index < text.length(); index++) {
                char unit = text.charAt(index);
                bytes[size++] = (byte)(unit >>> 8);
                bytes[size++] = (byte)unit;
            }
            ranges[offset + 1] = size;
        }
    }

    static long audit() { return SORTED.get(); }
    private static native int[] order(byte[] packed, int[] ranges, boolean folder, boolean descending, boolean natural);
}
