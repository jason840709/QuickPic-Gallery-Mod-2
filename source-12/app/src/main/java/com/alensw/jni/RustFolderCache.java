// SPDX-License-Identifier: MIT
package com.alensw.jni;

import android.os.ParcelFileDescriptor;
import android.util.Log;
import com.alensw.b.c.d;
import com.alensw.b.c.g;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

public final class RustFolderCache {
    private static final boolean OPT_IN = true;
    private static final boolean AUDIT = false;
    private static final AtomicLong DECODED = new AtomicLong();
    private static final AtomicLong ENCODED = new AtomicLong();

    private RustFolderCache() {}

    public static boolean load(d receiver, File file) {
        if (!OPT_IN || !RustScannerEntry.ready()) return receiver.a(file);
        boolean expand = receiver.quickpicStartFolderIndex(file);
        try (ParcelFileDescriptor descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)) {
            Index index = read(descriptor.getFd());
            if (AUDIT) DECODED.incrementAndGet();
            int offset = 0;
            for (int column = 0; column < index.records.length; column += 2) {
                int length = index.records[column];
                String key = new String(index.names, offset, length);
                offset += length;
                receiver.quickpicPutFolderIndex(expand ? g.e(key) : key, index.records[column + 1]);
            }
            if (!index.complete) {
                Log.e("PropertyFile", "Incomplete Integer folder index");
                return false;
            }
            return receiver.c() > 0;
        } catch (FileNotFoundException ignored) {
            return false;
        } catch (Throwable problem) {
            Log.e("PropertyFile", "load: ", problem);
            return false;
        }
    }

    public static long audit() { return DECODED.get(); }

    public static boolean canWrite(g receiver, File file) {
        if (!OPT_IN || !RustScannerEntry.ready() || file == null || !receiver.quickpicFolderIndexWriter()) {
            return false;
        }
        String name = file.getName();
        return name.equals("folder_cache") || name.equals("folder_cache2");
    }

    public static boolean write(g receiver, File file, ArrayList<?> snapshot, boolean encode) {
        try {
            boolean removed = file.delete();
            if (snapshot.isEmpty()) return removed;
            int mode = ParcelFileDescriptor.MODE_WRITE_ONLY
                    | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_TRUNCATE;
            try (ParcelFileDescriptor descriptor = ParcelFileDescriptor.open(file, mode)) {
                int fd = descriptor.getFd();
                if (!writeHeader(fd, snapshot.size())) throw new IOException("Folder index header write failed");
                Output output = new Output();
                for (Object object : snapshot) {
                    Map.Entry<?, ?> row = (Map.Entry<?, ?>)object;
                    String key = (String)row.getKey();
                    if (encode) key = g.f(key);
                    Object item = row.getValue();
                    if (key == null || item == null) continue;
                    output.add(key, receiver.quickpicFolderIndexValue(item));
                    if (output.fields == output.records.length) output.flush(fd);
                }
                output.flush(fd);
            }
            if (AUDIT) ENCODED.incrementAndGet();
            return true;
        } catch (Throwable problem) {
            Log.e("PropertyFile", "save: ", problem);
            return false;
        }
    }

    public static long writeAudit() { return ENCODED.get(); }

    private static final class Output {
        final StringBuilder names = new StringBuilder();
        final int[] records = new int[256];
        int fields;

        void add(String key, int value) {
            names.append(key);
            records[fields++] = key.length();
            records[fields++] = value;
        }

        void flush(int fd) throws IOException {
            if (fields == 0) return;
            char[] packed = new char[names.length()];
            names.getChars(0, packed.length, packed, 0);
            int[] entries = fields == records.length ? records : Arrays.copyOf(records, fields);
            if (!writeRecords(fd, packed, entries)) throw new IOException("Folder index record write failed");
            names.setLength(0);
            fields = 0;
        }
    }

    private static native boolean writeHeader(int fd, int count);
    private static native boolean writeRecords(int fd, char[] names, int[] records);
    private static native Index read(int fd);

    private static final class Index {
        final char[] names;
        final int[] records;
        final boolean complete;

        Index(char[] names, int[] records, boolean complete) {
            this.names = names;
            this.records = records;
            this.complete = complete;
        }
    }
}
