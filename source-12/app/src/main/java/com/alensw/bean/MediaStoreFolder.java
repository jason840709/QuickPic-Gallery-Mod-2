package com.alensw.bean;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;
import android.text.format.DateUtils;
import android.util.Log;
import com.alensw.a.ba;
import com.alensw.a.o;
import io.github.jason840709.quickpic.QuickApp;
import java.util.ArrayList;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.Iterator;

/** MediaStore-backed album, including virtual months and location groups. */
public class MediaStoreFolder extends CommonFolder {
    private Context A;
    private com.alensw.b.d.f B;
    private o C;
    private boolean D;
    private ArrayList E;
    private ArrayList F;
    private final boolean w;
    private final boolean x;
    private int y;
    private String z;
    protected static final HashMap u = new HashMap();
    public static final String[] v = {"_id", "_data", "_display_name", "mime_type", "_size", "date_modified", "datetaken", "latitude", "longitude"};
    public static final Parcelable.Creator CREATOR = new m();

    public MediaStoreFolder(int i, String str, int i2, long j, long j2, String str2, boolean z, boolean z2) {
        super(str, i2, j, j2, null);
        this.w = z;
        this.x = z2;
        this.y = i;
        this.z = str2;
        t();
    }

    public MediaStoreFolder(Parcel parcel, char c) {
        super(parcel, c);
        this.w = parcel.readInt() != 0;
        this.x = parcel.readInt() != 0;
        this.y = parcel.readInt();
        this.z = parcel.readString();
        t();
        int i = parcel.readInt();
        for (int i2 = 0; i2 < i; i2++) {
            char c2 = (char) parcel.readInt();
            this.n.add(c2 == 'D' ? new MediaStoreFolder(parcel, c2) : new MediaStoreFile(parcel, c2));
        }
    }

    public MediaStoreFolder(CommonFile commonFile, boolean z, boolean z2) {
        super(commonFile);
        this.w = z;
        this.x = z2;
        this.y = 0;
        this.z = null;
        t();
    }

    private String a(float f, float f2) {
        if (f == 0.0f && f2 == 0.0f) {
            return "";
        }
        long jA = com.alensw.b.d.f.a(f, f2);
        String strA = this.B.a(f, f2, jA);
        if (strA != null) {
            return strA;
        }
        this.B.a(f, f2, jA, null);
        this.D = true;
        return "";
    }

    private String a(long j) {
        return DateUtils.formatDateTime(this.A, j, 52);
    }

    /** Populate month/location buckets and seed this month's children. */
    private void a(ContentResolver resolver, char kind) {
        GregorianCalendar month = new GregorianCalendar();
        long thisMonth = b(month);
        a(month);
        long nextMonth = month.getTimeInMillis() / 1000;
        long start = thisMonth;
        long end = nextMonth;
        String monthName = a(1000 * start);
        Cursor cursor = null;
        try {
            cursor = resolver.query(ba.a(kind), v, null, null, "datetaken DESC");
            if (cursor == null || !cursor.moveToFirst()) return;
            reserve(cursor);
            do {
                long modified = cursor.getLong(5);
                long taken = cursor.getLong(6) / 1000;
                if (taken == 0) taken = modified;
                if (taken < start || taken >= end) {
                    month.setTimeInMillis(1000 * taken);
                    start = b(month);
                    a(month);
                    end = month.getTimeInMillis() / 1000;
                    monthName = a(1000 * start);
                }
                String path = cursor.getString(1);
                if (!a(path)) continue;
                int id = cursor.getInt(0);
                n key = new n(start, a(cursor.getFloat(7), cursor.getFloat(8)));
                MediaStoreFolder bucket = (MediaStoreFolder) u.get(key);
                if (bucket == null) {
                    bucket = new MediaStoreFolder(id, monthName, 268435507, modified, taken, path, true, false);
                    bucket.i = key.b;
                    insertMedia(kind, bucket);
                    u.put(key, bucket);
                } else {
                    bucket.updateCover(id, path, modified, taken);
                }
                if (taken >= thisMonth && taken < nextMonth) {
                    bucket.insertMedia(kind, readRow(cursor, kind, id, path, modified, taken));
                }
            } while (cursor.moveToNext());
        } catch (Throwable problem) {
            problem.printStackTrace();
        } finally {
            if (cursor != null) cursor.close();
        }
    }

    private static void a(GregorianCalendar gregorianCalendar) {
        if (gregorianCalendar.get(2) == 11) {
            gregorianCalendar.roll(1, 1);
        }
        gregorianCalendar.roll(2, 1);
    }

    private boolean a(String str) {
        int size = this.E.size();
        for (int i = 0; i < size; i++) {
            if (com.alensw.b.l.b.c((String) this.E.get(i), str)) {
                return false;
            }
        }
        int size2 = this.F.size();
        if (size2 == 0) {
            return true;
        }
        for (int i2 = 0; i2 < size2; i2++) {
            if (com.alensw.b.l.b.c((String) this.F.get(i2), str)) {
                return true;
            }
        }
        return false;
    }

    private static long b(GregorianCalendar gregorianCalendar) {
        int i = gregorianCalendar.get(1);
        int i2 = gregorianCalendar.get(2);
        gregorianCalendar.clear();
        gregorianCalendar.set(i, i2, 1);
        return gregorianCalendar.getTimeInMillis() / 1000;
    }

    /** Reopen one month/location bucket using the same seconds-based boundaries. */
    private void b(ContentResolver resolver, char kind) {
        GregorianCalendar month = new GregorianCalendar();
        month.setTimeInMillis(h * 1000);
        long start = b(month);
        a(month);
        long end = month.getTimeInMillis() / 1000;
        readMedia(resolver, kind, "datetaken>=? AND datetaken<?",
                new String[]{Long.toString(start * 1000), Long.toString(end * 1000)}, true);
    }

    private void c(ContentResolver resolver, char kind) {
        readMedia(resolver, kind, null, null, false);
    }

    private void readMedia(ContentResolver resolver, char kind, String selection, String[] args, boolean filterLocation) {
        Cursor cursor = null;
        try {
            cursor = resolver.query(ba.a(kind), v, selection, args, "datetaken DESC");
            if (cursor == null || !cursor.moveToFirst()) return;
            reserve(cursor);
            do {
                long modified = filterLocation ? cursor.getLong(5) : 0;
                long taken = filterLocation ? cursor.getLong(6) / 1000 : 0;
                String path = cursor.getString(1);
                if (!a(path)) continue;
                int id = cursor.getInt(0);
                if (filterLocation) {
                    if (!a(cursor.getFloat(7), cursor.getFloat(8)).equals(i)) continue;
                } else {
                    modified = cursor.getLong(5);
                    taken = cursor.getLong(6) / 1000;
                }
                insertMedia(kind, readRow(cursor, kind, id, path, modified, taken));
                if (filterLocation) updateCover(id, path, modified, taken);
            } while (cursor.moveToNext());
        } catch (Throwable problem) {
            problem.printStackTrace();
        } finally {
            if (cursor != null) cursor.close();
        }
    }

    private void reserve(Cursor cursor) {
        int rows = cursor.getCount();
        if (rows > 0) n.ensureCapacity(n.size() + rows);
    }

    private void insertMedia(char kind, CommonFile row) {
        if (kind == 'I') n.add(row);
        else c(row);
    }

    private static MediaStoreFile readRow(Cursor cursor, char kind, int id, String path, long modified, long taken) {
        return new MediaStoreFile(kind, id, cursor.getString(2), cursor.getString(3), 5,
                cursor.getLong(4), modified, taken, path);
    }

    private void updateCover(int id, String path, long modified, long taken) {
        if (h >= taken) return;
        g = modified;
        h = taken;
        y = id;
        z = path;
        j = null;
    }

    private void t() {
        this.l = a(0, 1);
        this.m = r;
        this.A = QuickApp.a();
        this.B = com.alensw.b.d.f.a(this.A);
        this.C = com.alensw.a.o.a(this.A);
    }

    @Override
    public int a(Uri uri) {
        if (!"media".equals(uri.getAuthority())) {
            return super.a(uri);
        }
        try {
            int iA = com.alensw.b.l.b.a(uri.getLastPathSegment(), 0);
            int size = this.n.size();
            for (int i = 0; i < size; i++) {
                CommonFile commonFile = (CommonFile) this.n.get(i);
                if ((commonFile instanceof MediaStoreFile) && ((MediaStoreFile) commonFile).k == iA) {
                    return i;
                }
            }
            return super.a(uri);
        } catch (Throwable th) {
            return super.a(uri);
        }
    }

    @Override
    public Cursor a(ContentResolver contentResolver, String str) {
        boolean z = (QuickApp.q.quickpicAlbumOptions() & 2) != 0;
        this.E = this.C.a(true);
        this.F = this.C.a(false);
        if (!this.w) {
            long jCurrentTimeMillis = System.currentTimeMillis();
            c(contentResolver, 'I');
            if (z) {
                c(contentResolver, 'V');
            }
            Log.d("MediaStoreFolder", "query: " + o() + " folders, used=" + (System.currentTimeMillis() - jCurrentTimeMillis));
            return null;
        }
        this.D = false;
        if (this.x) {
            u.clear();
            long jCurrentTimeMillis2 = System.currentTimeMillis();
            a(contentResolver, 'I');
            if (z) {
                a(contentResolver, 'V');
            }
            Log.d("MediaStoreFolder", "query: " + o() + " folders, used=" + (System.currentTimeMillis() - jCurrentTimeMillis2));
        } else {
            b(contentResolver, 'I');
            if (z) {
                b(contentResolver, 'V');
            }
        }
        if (!this.D) {
            return null;
        }
        this.D = false;
        this.B.a(new l(this, contentResolver));
        return null;
    }

    @Override
    public void a(ContentResolver contentResolver, ContentObserver contentObserver) {
        contentResolver.registerContentObserver(ba.a('I'), false, contentObserver);
        contentResolver.registerContentObserver(ba.a('V'), false, contentObserver);
    }

    @Override
    public CommonFolder a(boolean includeContents) {
        return b(includeContents);
    }

    public MediaStoreFolder b(boolean z) {
        MediaStoreFolder mediaStoreFolder = new MediaStoreFolder(this, this.w, this.x);
        mediaStoreFolder.quickpicCursor(quickpicCursor());
        mediaStoreFolder.l = this.l;
        if (z) {
            mediaStoreFolder.a((CommonFolder) this, true);
        }
        return mediaStoreFolder;
    }

    @Override
    public void b(ContentResolver contentResolver, ContentObserver contentObserver) {
        contentResolver.unregisterContentObserver(contentObserver);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof MediaStoreFolder)) {
            return false;
        }
        MediaStoreFolder mediaStoreFolder = (MediaStoreFolder) obj;
        return this.w == mediaStoreFolder.w && this.x == mediaStoreFolder.x && this.g == mediaStoreFolder.g && this.b == mediaStoreFolder.b && this.y == mediaStoreFolder.y;
    }

    @Override
    public int hashCode() {
        return this.y + ((int) this.g) + this.b;
    }

    @Override
    public Uri i() {
        if (this.j == null) {
            if (this.x) {
                this.j = ba.a('I');
            } else if (!n()) {
                this.j = b(0);
            } else if (this.z != null) {
                this.j = ba.a(com.alensw.b.f.c.a(this.z)).buildUpon().appendEncodedPath(Integer.toString(this.y)).build();
            } else {
                this.j = ba.a('I');
            }
        }
        return this.j;
    }

    @Override
    public String j() {
        return this.z;
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        super.writeToParcel(parcel, i);
        parcel.writeInt(this.w ? 1 : 0);
        parcel.writeInt(this.x ? 1 : 0);
        parcel.writeInt(this.y);
        parcel.writeString(this.z);
        parcel.writeInt(this.n.size());
        Iterator it = this.n.iterator();
        while (it.hasNext()) {
            ((CommonFile) it.next()).writeToParcel(parcel, i);
        }
    }
}
