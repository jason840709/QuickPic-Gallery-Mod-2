// SPDX-License-Identifier: MIT
package com.alensw.jni;

import com.alensw.a.d;
import com.alensw.a.e;
import com.alensw.bean.CommonFile;
import com.alensw.bean.CommonFolder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;

/** Batch simple text searches; Android continues to resolve album and provider rows. */
public final class RustSearch implements AutoCloseable {
    public interface Host {
        boolean searchCanceled();
        void searchAlbum(e album);
        void searchPicture(d row);
        void searchCommon(CommonFile row);
    }

    private static final int BATCH = 64;
    private static final int ALBUM = 0, PICTURE = 1, PROVIDER = 2;
    private static final String ASCII_UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String ASCII_LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final String REGEX_SYNTAX = "\\.^$*+?()[]{}|";

    private static final class Library {
        static final boolean AVAILABLE = load();

        private static boolean load() {
            try {
                System.loadLibrary("rust_quickpic");
                return true;
            } catch (LinkageError unavailable) {
                return false;
            }
        }
    }

    private final Host host;
    private final long handle;
    private final Locale locale;
    private final String lower;
    private final Pattern pattern;
    private final Object[] rows = new Object[BATCH];
    private final String[] names = new String[BATCH];
    private final int[] ends = new int[BATCH];
    private final byte[] matches = new byte[BATCH];
    private char[] text = new char[512];
    private int count;
    private int hits;

    private RustSearch(Host host, long handle, Locale locale, String lower, Pattern pattern) {
        this.host = host;
        this.handle = handle;
        this.locale = locale;
        this.lower = lower;
        this.pattern = pattern;
    }

    private static RustSearch start(Host host, String lower, Pattern pattern) {
        if (!true || host.searchCanceled() || lower.isEmpty()) return null;
        String query = pattern.pattern();
        for (int index = 0; index < query.length(); index++) {
            char ch = query.charAt(index);
            if (REGEX_SYNTAX.indexOf(ch) >= 0) return null;
        }
        Locale locale = Locale.getDefault();
        if (pattern.flags() != Pattern.CASE_INSENSITIVE
                || !ASCII_UPPER.toLowerCase(locale).equals(ASCII_LOWER) || !Library.AVAILABLE) return null;
        long handle = open(query.toCharArray(), lower.toCharArray());
        if (handle == 0) return null;
        try {
            return new RustSearch(host, handle, locale, lower, pattern);
        } catch (OutOfMemoryError failure) {
            close(handle);
            throw failure;
        }
    }

    public static Integer tryLocal(Host host, ArrayList<e> albums, String lower, Pattern pattern) {
        RustSearch search = start(host, lower, pattern);
        if (search == null) return null;
        try (RustSearch run = search) {
            for (e album : albums) {
                if (host.searchCanceled()) return run.hits;
                run.append(album, album.getName());
                if (run.count == BATCH) run.flush(ALBUM);
            }
            run.flush(ALBUM);
            for (e album : albums) {
                if (host.searchCanceled()) return run.hits;
                int size = album.j();
                for (int index = 0; index < size && !host.searchCanceled(); index++) {
                    d row = album.e(index);
                    if (row == null) continue;
                    run.append(row, row.b);
                    if (run.count == BATCH) run.flush(PICTURE);
                }
            }
            run.flush(PICTURE);
            return run.hits;
        }
    }

    public static Integer tryProvider(Host host, CommonFolder album, String lower, Pattern pattern) {
        RustSearch search = start(host, lower, pattern);
        if (search == null) return null;
        try (RustSearch run = search) {
            int size = album.o();
            for (int index = 0; index < size && !host.searchCanceled(); index++) {
                CommonFile row = album.a(index);
                if (row == null) continue;
                run.append(row, row.a());
                run.append(row, row.g());
                if (run.count == BATCH) run.flush(PROVIDER);
            }
            run.flush(PROVIDER);
            return run.hits;
        }
    }

    private void append(Object row, String name) {
        rows[count] = row;
        names[count++] = name;
    }

    private boolean batchMatches() {
        if (!locale.equals(Locale.getDefault())) return false;
        int length = 0;
        for (int index = 0; index < count; index++) {
            String name = names[index];
            int units = name == null ? 0 : name.length();
            if (units > Integer.MAX_VALUE - length) return false;
            length += units;
            ends[index] = length;
        }
        if (text.length < length) text = new char[length];
        int start = 0;
        for (int index = 0; index < count; index++) {
            String name = names[index];
            if (name != null) name.getChars(0, name.length(), text, start);
            start = ends[index];
        }
        return matchLiteral(handle, text, ends, count, matches) && locale.equals(Locale.getDefault());
    }

    private boolean javaMatches(String name) {
        return name != null && !name.isEmpty() &&
                (name.toLowerCase().contains(lower) || pattern.matcher(name).matches());
    }

    private void flush(int kind) {
        if (count == 0) return;
        if (!host.searchCanceled()) {
            boolean nativeMatches = batchMatches();
            for (int index = 0; index < count; index++) {
                // The provider publishes the name and secondary label in that order,
                // checking cancellation between rows rather than between the two labels.
                if ((kind != PROVIDER || (index & 1) == 0) && host.searchCanceled()) break;
                if (nativeMatches && matches[index] != 2 ? matches[index] == 1 : javaMatches(names[index])) {
                    Object row = rows[index];
                    if (kind == ALBUM) {
                        host.searchAlbum((e)row);
                        hits++;
                    } else if (kind == PICTURE) {
                        host.searchPicture((d)row);
                        hits++;
                    } else {
                        host.searchCommon((CommonFile)row);
                        if ((index & 1) != 0) hits++;
                    }
                }
            }
        }
        Arrays.fill(rows, 0, count, null);
        Arrays.fill(names, 0, count, null);
        count = 0;
    }

    @Override public void close() { close(handle); }

    private static native long open(char[] query, char[] lower);
    private static native boolean matchLiteral(long handle, char[] text, int[] ends, int count, byte[] matches);
    private static native void close(long handle);
}
