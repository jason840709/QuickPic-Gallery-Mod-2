// SPDX-License-Identifier: MIT
package com.alensw.jni;

import com.alensw.a.d;
import com.alensw.a.e;
import com.alensw.bean.CommonFile;
import com.alensw.bean.CommonFolder;

import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicLong;

/** Coarse sort transaction. Reuse the app's timestamp and Android collation adapters. */
public final class RustDateSort {
    private static final boolean ENABLED = false;
    private static final boolean AUDIT = false;
    private static final boolean MEDIA_ORDER = false;
    private static final AtomicLong NUMBERED_SORTS = new AtomicLong();
    private static final AtomicLong SORTED = new AtomicLong();
    private static final boolean BATCH_DATES = true;
    private static final AtomicLong CACHED_SORTED = new AtomicLong();
    private static final boolean SEARCH = false;
    private static final AtomicLong SEARCHED = new AtomicLong();
    private static final int FOLDER = 0, LOCAL = 1, COMMON = 2;

    private RustDateSort() {}

    private static final class Library {
        static final boolean AVAILABLE = load();
        static boolean load() {
            try {
                System.loadLibrary("rust_quickpic");
                return true;
            } catch (UnsatisfiedLinkError unavailable) {
                return false;
            }
        }
    }

    private static final class Modes {
        static final Comparator<?>[] ORDER = {
            DateSort.FOLDER_MODIFIED_ASC, DateSort.FOLDER_MODIFIED_DESC,
            DateSort.FOLDER_CREATED_ASC, DateSort.FOLDER_CREATED_DESC,
            DateSort.LOCAL_MODIFIED_ASC, DateSort.LOCAL_MODIFIED_DESC,
            DateSort.LOCAL_CREATED_ASC, DateSort.LOCAL_CREATED_DESC,
            DateSort.COMMON_MODIFIED_ASC, DateSort.COMMON_MODIFIED_DESC,
            DateSort.COMMON_CREATED_ASC, DateSort.COMMON_CREATED_DESC
        };
    }

    private static final class MediaOrder {
        static final Comparator<?>[] ORDER = {e.n, e.o, e.p, e.q, CommonFolder.s, CommonFolder.t};
        static final Field COMMON_SIZE = commonSize();

        private static Field commonSize() {
            try {
                Field field = CommonFile.class.getDeclaredField("f");
                field.setAccessible(true);
                return field;
            } catch (ReflectiveOperationException | RuntimeException unavailable) {
                return null;
            }
        }
    }

    public static boolean trySort(ArrayList<?> items, Comparator<?> comparator) {
        return RustNameSort.trySort(items, comparator) || sort(items, comparator, BATCH_DATES);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static boolean sort(ArrayList items, Comparator comparator, boolean batchDates) {
        if (!ENABLED || items == null || comparator == null || (items.getClass() != ArrayList.class && !(items instanceof RustPageList))
                || items.size() < 2 || !Library.AVAILABLE) return false;
        try {
            int mode = 0;
            while (mode < Modes.ORDER.length && Modes.ORDER[mode] != comparator) mode++;
            if (mode == Modes.ORDER.length) return MEDIA_ORDER && sortMedia(items, comparator, true);
            int family = mode / 4;
            boolean created = (mode & 2) != 0;
            boolean descending = (mode & 1) != 0;

            Object[] before = items.toArray();
            if (before.length > Integer.MAX_VALUE / 2) return false;
            String[] names = new String[before.length];
            long[] keys = new long[before.length * 2];
            File[] deferred = batchDates && family != COMMON
                    ? new File[before.length] : null;
            TreeSet<String> pinned = family == FOLDER ? new TreeSet<>(String.CASE_INSENSITIVE_ORDER) : null;
            TreeSet<String> regular = family == FOLDER ? new TreeSet<>(String.CASE_INSENSITIVE_ORDER) : null;
            for (int index = 0; index < before.length; index++) {
                Object item = before[index];
                if (item == null) return false;
                if (family == FOLDER) {
                    if (!(item instanceof File)) return false;
                    File file = (File)item;
                    int group = DateSort.pinned(item);
                    String path = file.getPath();
                    // The original comparator treats these paths as equal even
                    // when their numeric dates differ. Keep that entire sort
                    // on the original path rather than approximating equality.
                    if (!(group == 0 ? pinned : regular).add(path)) return false;
                    keys[index * 2] = group;
                    if (deferred == null) keys[index * 2 + 1] = DateSort.date(file, created);
                    else deferred[index] = file;
                    names[index] = path;
                } else if (family == LOCAL) {
                    File file = DateSort.localFile(item);
                    if (file == null) keys[index * 2 + 1] = DateSort.localModified(item);
                    else if (deferred == null) keys[index * 2 + 1] = DateSort.date(file, created);
                    else deferred[index] = file;
                    names[index] = DateSort.localName(item);
                } else if (family == COMMON) {
                    keys[index * 2 + 1] = DateSort.commonDate(item, created);
                    names[index] = DateSort.stringCall(item, "a");
                }
            }

            int[] placement = deferred == null ? null : orderFromCache(deferred, keys, created, descending);
            boolean usedCache = placement != null;
            if (!usedCache) {
                if (deferred != null) {
                    for (int index = 0; index < deferred.length; index++) {
                        File file = deferred[index];
                        if (file != null) keys[index * 2 + 1] = DateSort.date(file, created);
                    }
                }
                placement = order(keys, descending);
            }
            sortTies(placement, before.length, (left, right) -> {
                int diff = DateSort.compareNames(names[left], names[right]);
                return descending ? -diff : diff;
            });

            if (!applyPermutation(items, before, placement)) return false;
            if (AUDIT) {
                SORTED.incrementAndGet();
                if (usedCache) CACHED_SORTED.incrementAndGet();
            }
            return true;
        } catch (Throwable unavailable) {
            return false; // The existing ListUtils path still handles its own retries.
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static boolean sortMedia(ArrayList items, Comparator comparator, boolean tryNumbered)
            throws IllegalAccessException {
        int mode = 0;
        while (mode < MediaOrder.ORDER.length && MediaOrder.ORDER[mode] != comparator) mode++;
        if (mode == MediaOrder.ORDER.length) return false;
        boolean local = mode < 4;
        boolean taken = mode < 2;
        if (!local && MediaOrder.COMMON_SIZE == null) return false;

        Object[] before = items.toArray();
        long[] values = new long[before.length];
        for (int index = 0; index < before.length; index++) {
            Object item = before[index];
            if (local) {
                if (item == null || item.getClass() != d.class) return false;
                d photo = (d)item;
                values[index] = taken ? photo.e : photo.f;
            } else {
                if (!(item instanceof CommonFile)) return false;
                values[index] = MediaOrder.COMMON_SIZE.getLong(item);
            }
        }
        boolean descending = (mode & 1) != 0;
        Object natural = taken && tryNumbered ? RustNameSort.naturalMode() : null;
        int[] placement = natural == null ? null : numberedOrder(before, values, descending);
        boolean numbered = placement != null;
        if (numbered && RustNameSort.naturalMode() != natural) return false;
        if (!numbered) {
            placement = orderMetric(values, descending, local);
            if (placement == null) return false;
            // Equal values keep the original Android collation.
            sortTies(placement, before.length,
                    (left, right) -> comparator.compare(before[left], before[right]));
        }
        if (!applyPermutation(items, before, placement)) return false;
        if (AUDIT) {
            SORTED.incrementAndGet();
            if (numbered) NUMBERED_SORTS.incrementAndGet();
        }
        return true;
    }

    private static boolean digit(char unit) { return unit >= '0' && unit <= '9'; }

    private static int[] numberedOrder(Object[] before, long[] values, boolean descending) {
        String seed = ((d)before[0]).b;
        if (seed == null) return null;
        int start = 0;
        while (start < seed.length() && !digit(seed.charAt(start))) start++;
        int end = start;
        while (end < seed.length() && digit(seed.charAt(end))) end++;
        if (start == end) return null;
        int suffix = seed.length() - end;
        // A second digit run can change the ordering inside a date tie.
        for (int index = end; index < seed.length(); index++) {
            if (digit(seed.charAt(index))) return null;
        }
        int[] ends = new int[before.length];
        StringBuilder digits = new StringBuilder();
        for (int index = 0; index < before.length; index++) {
            String name = ((d)before[index]).b;
            if (name == null) return null;
            int numberEnd = name.length() - suffix;
            if (numberEnd <= start || !name.regionMatches(0, seed, 0, start)
                    || !name.regionMatches(numberEnd, seed, end, suffix)) return null;
            digits.append(name, start, numberEnd);
            ends[index] = digits.length();
        }
        char[] packed = new char[digits.length()];
        digits.getChars(0, digits.length(), packed, 0);
        return orderNumberedMetric(values, packed, ends, descending);
    }

    private static void sortTies(int[] placement, int size, Comparator<Integer> compare) {
        for (int offset = size; offset < placement.length; offset += 2) {
            int start = placement[offset], end = placement[offset + 1];
            Integer[] group = new Integer[end - start];
            for (int index = 0; index < group.length; index++) group[index] = placement[start + index];
            Arrays.sort(group, compare);
            for (int index = 0; index < group.length; index++) placement[start + index] = group[index];
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    static boolean applyPermutation(ArrayList items, Object[] before, int[] placement) {
        if (items instanceof RustPageList) return ((RustPageList)items).applyPermutation(before, placement);
        // Check the same snapshot before overwriting the list after ranking.
        if (items.size() != before.length) return false;
        for (int index = 0; index < before.length; index++) {
            if (items.get(index) != before[index]) return false;
        }
        for (int index = 0; index < before.length; index++) {
            items.set(index, before[placement[index]]);
        }
        return true;
    }

    private static int[] orderFromCache(File[] files, long[] keys, boolean created, boolean descending) {
        int length = 0;
        int[] ends = new int[files.length];
        for (int index = 0; index < files.length; index++) {
            File file = files[index];
            // These original File models share the same key for ordinary absolute paths.
            if (file == null || (file.getClass() != File.class && file.getClass() != e.class)) return null;
            int size = file.getPath().length();
            if (size > Integer.MAX_VALUE - length) return null;
            length += size;
            ends[index] = length;
        }
        char[] packed = new char[length];
        int offset = 0;
        for (int index = 0; index < files.length; index++) {
            files[index].getPath().getChars(0, ends[index] - offset, packed, offset);
            offset = ends[index];
        }
        return orderCached(keys, packed, ends, created, descending);
    }

    public static long audit() { return SORTED.get(); }
    public static long cachedSortAudit() { return CACHED_SORTED.get(); }
    public static long numberedSortAudit() { return NUMBERED_SORTS.get(); }
    public static long searchAudit() { return SEARCHED.get(); }

    public static Integer tryFolderSearch(List<?> items, Object wanted, Comparator<?> comparator) {
        if (!SEARCH || items == null || items.getClass() != ArrayList.class || wanted == null
                || comparator == null || !Library.AVAILABLE) return null;
        for (int mode = 0; mode < 4; mode++) {
            if (Modes.ORDER[mode] != comparator) continue;
            try {
                long found = searchFolder((ArrayList<?>)items, wanted, mode);
                if (found == Long.MIN_VALUE) return null;
                if (AUDIT) SEARCHED.incrementAndGet();
                return Integer.valueOf((int)found);
            } catch (RuntimeException | LinkageError unavailable) {
                return null;
            }
        }
        return null;
    }

    private static native long searchFolder(ArrayList<?> items, Object wanted, int mode);
    private static native int[] order(long[] keys, boolean descending);
    private static native int[] orderMetric(long[] values, boolean descending, boolean narrow);
    private static native int[] orderNumberedMetric(long[] values, char[] digits, int[] ends,
                                                     boolean descending);
    private static native int[] orderCached(long[] keys, char[] paths, int[] ends,
                                            boolean created, boolean descending);
}
