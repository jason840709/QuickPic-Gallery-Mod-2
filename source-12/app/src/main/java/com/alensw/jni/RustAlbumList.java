package com.alensw.jni;

import com.alensw.a.e;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.TreeSet;

/** Page-list storage plus native album ranking. Only Android collation keys and file dates are adapted here. */
public final class RustAlbumList extends RustPageList<e> {
    public RustAlbumList(int capacity) {
        super(capacity);
        albumState(2, 0x100);
    }

    public boolean hasPath(int hash) { return albumHashes(0, hash); }
    public boolean insertPath(int hash) { return albumHashes(1, hash); }
    public boolean removePath(int hash) { return albumHashes(2, hash); }
    public void clearPaths() { albumHashes(3, 0); }

    @SuppressWarnings("unchecked")
    public static void sort(ArrayList<?> list, Comparator<?> legacy) {
        RustAlbumList albums = (RustAlbumList)list;
        albums.sortAlbums((Comparator<e>)legacy);
    }

    private synchronized void sortAlbums(Comparator<e> legacy) {
        super.sort(legacy);
    }

    private static HashMap<String,Integer> ranks(String[] keys) {
        Comparator<String> compare = DateSort::compareNames;
        TreeSet<String> unique = new TreeSet<>(compare);
        unique.addAll(Arrays.asList(keys));
        HashMap<String,Integer> out = new HashMap<>();
        int rank = 0;
        for (String key : unique) out.put(key, rank++);
        // Comparators can tie for different spellings, e.g. non-ASCII case.
        for (String key : keys) if (!out.containsKey(key)) out.put(key, out.get(unique.ceiling(key)));
        return out;
    }
}
