package com.alensw.a;

/** Carries scan inputs and cancellation through warm-cache and root traversal; Java merges folder results while existing Rust bridges assist priority, listing and cache work. */
class FolderScanRequest extends com.alensw.b.k.e {
    public int requestKind;
    public Object requestData;
    public android.os.Handler resultHandler;
    public boolean includeHiddenAlbums;
    public volatile boolean cancelled;
    final com.alensw.a.FolderScanWorker worker;
     com.alensw.a.al nativeScanner;
    private final String cacheDirectorySuffix;
    private java.util.ArrayList quickpicWarmSeed;

    private FolderScanRequest(com.alensw.a.FolderScanWorker worker) {
        this.worker = worker;
        this.cacheDirectorySuffix = java.io.File.separator + "cache";
    }

    FolderScanRequest(com.alensw.a.FolderScanWorker worker, com.alensw.a.t unusedConstructorMarker) {
        this(worker);
    }
    /** Traverses eligible folders in small batches until exhausted or cancelled, and always returns the borrowed pending-folder stack to RustScanPriority. */
    private int scanSubtree(com.alensw.a.e rootFolder) {
        java.util.ArrayList batch = new java.util.ArrayList(128);
        java.util.Stack<java.io.File> pendingFolders = com.alensw.jni.RustScanPriority.pending();
        try {
            pendingFolders.push(rootFolder);
            int scannedCount = 0;
            while (!this.cancelled) {
                while (pendingFolders.size() > 0) {
                    com.alensw.a.e folder = (com.alensw.a.e) pendingFolders.pop();
                    String path = folder.getPath();
                    if (!path.endsWith(this.cacheDirectorySuffix) || !io.github.jason840709.quickpic.QuickApp.p.g(path)) {
                        if (!isExcludedPath(path, true, true) && isIncludedPath(path, false)) {
                            batch.add(folder);
                            if (batch.size() >= 2) {
                                break;
                            }
                        }
                    }
                }
                if (batch.isEmpty() || this.cancelled) {
                    break;
                }
                int totalScanned = scanBatch(batch, false, false, (java.util.Stack) pendingFolders) + scannedCount;
                batch.clear();
                scannedCount = totalScanned;
            }
            return scannedCount;
        } finally {
            com.alensw.jni.RustScanPriority.release(pendingFolders);
        }
    }

     int scanFolder(com.alensw.a.e folder, boolean updateCache) {
        int scannedCount = 0;
        String path = folder.getPath();
        boolean storageRoot = io.github.jason840709.quickpic.QuickApp.p.a(path);
        boolean scanHidden = !this.includeHiddenAlbums;
        if (storageRoot) {
            scanHidden = false;
            updateCache = false;
        }
        folder.n();
        if (!updateCache || cacheNeedsScan(path, folder.e)) {
            folder.d = this.worker.folderModes.a(folder);
            if (folder.h == null) {
                folder.h = new com.alensw.jni.RustPageList(64);
            } else {
                folder.h.clear();
            }
            scannedCount = com.alensw.a.s.a(this.worker.scannerService, this.nativeScanner, folder, scanHidden, updateCache);
            if (updateCache && scannedCount > 0) {
                if (!folder.a(true)) {
                    com.alensw.a.s.a(this.worker.scannerService).a(folder);
                } else if (this.includeHiddenAlbums) {
                    com.alensw.a.s.b(this.worker.scannerService).a(folder);
                }
            }
        }
        return scannedCount;
    }

    
    /** Orders non-traversal batches and invokes per-folder tasks to collect their scan counts; skips execution when cancellation is already set. */
    private int scanBatch(java.util.ArrayList folders, boolean refreshExisting, boolean retainChildren, java.util.Stack pendingFolders) {
        if (pendingFolders == null) {
            com.alensw.jni.RustScanPriority.order(folders);
        }
        java.util.concurrent.atomic.AtomicInteger scannedCount = new java.util.concurrent.atomic.AtomicInteger();
        java.util.ArrayList tasks = new java.util.ArrayList(folders.size());
        java.util.Iterator foldersIterator = folders.iterator();
        while (foldersIterator.hasNext()) {
            tasks.add(new com.alensw.a.FolderScanTask(this, refreshExisting, (com.alensw.a.e) foldersIterator.next(), scannedCount, pendingFolders, retainChildren));
        }
        if (this.cancelled) {
            return 0;
        }
        try {
            com.alensw.a.s.d().invokeAll(tasks);
        } catch (Throwable scanFailure) {
            scanFailure.printStackTrace();
        }
        return scannedCount.get();
    }

    

    

    private void appendHiddenCachedFolders(java.util.ArrayList folders) {
        boolean sortByDate = io.github.jason840709.quickpic.QuickApp.o.d();
        com.alensw.b.c.d cachedFolders = new com.alensw.b.c.d(2048);
        if (com.alensw.jni.RustFolderCache.load(cachedFolders, com.alensw.a.s.d(this.worker.scannerService))) {
            folders.ensureCapacity(folders.size() + cachedFolders.c());
            java.util.Iterator cacheIterator = cachedFolders.f().iterator();
            while (cacheIterator.hasNext()) {
                String path = (String) ((java.util.Map.Entry) cacheIterator.next()).getKey();
                if (!isExcludedPath(path, true, false) && isIncludedPath(path, false)) {
                    com.alensw.a.e folder = new com.alensw.a.e(path, sortByDate ? com.alensw.jni.JniUtils.fuGetFileTime(path) : 0);
                    if (!folders.contains(folder)) {
                        folders.add(folder);
                    }
                }
            }
        }
        com.alensw.b.l.b.a(folders, io.github.jason840709.quickpic.QuickApp.o.a);
    }

    private boolean cacheNeedsScan(String path, int modifiedSeconds) {
        if (!com.alensw.a.s.a(this.worker.scannerService).a(path, modifiedSeconds)) {
            return false;
        }
        if (this.includeHiddenAlbums) {
            return com.alensw.a.s.b(this.worker.scannerService).a(path, modifiedSeconds);
        }
        return true;
    }

    private boolean isIncludedPath(String path, boolean includeAncestors) {
        if (this.worker.includedPaths == null || this.worker.includedPaths.length == 0) {
            return true;
        }
        for (String includedPath : this.worker.includedPaths) {
            if (com.alensw.b.l.b.c(includedPath, path)) {
                return true;
            }
            if (includeAncestors && com.alensw.b.l.b.c(path, includedPath)) {
                return true;
            }
        }
        return false;
    }

    private boolean isExcludedPath(String path, boolean includeImplicitExclusions, boolean exactPathOnly) {
        if (exactPathOnly && this.worker.exclusionRules != null) {
            Boolean excluded = (Boolean) this.worker.exclusionRules.get(path);
            return excluded != null && (includeImplicitExclusions || excluded.booleanValue());
        }
        if (this.worker.excludedPaths != null) {
            for (String excludedPath : this.worker.excludedPaths) {
                if (com.alensw.b.l.b.c(excludedPath, path)) {
                    return true;
                }
            }
        }
        return false;
    }

    private int scanRequestedFolder(com.alensw.a.e folder) {
        folder.h = new com.alensw.jni.RustPageList(64);
        int scannedCount = scanFolder(folder, false);
        java.util.ArrayList childFolders = folder.h;
        folder.h = null;
        if (scannedCount > 0) {
            this.resultHandler.obtainMessage(12, 0, 0, folder).sendToTarget();
        }
        boolean sortByDate = io.github.jason840709.quickpic.QuickApp.o.d();
        for (int childIndex = childFolders.size() - 1; childIndex >= 0; childIndex--) {
            com.alensw.a.e childFolder = (com.alensw.a.e) childFolders.get(childIndex);
            String path = childFolder.getPath();
            if (isExcludedPath(path, false, true) || !isIncludedPath(path, true)) {
                childFolders.remove(childIndex);
            } else if (sortByDate && childFolder.e == 0) {
                childFolder.n();
            }
        }
        com.alensw.b.l.b.a(childFolders, io.github.jason840709.quickpic.QuickApp.o.a);
        if (this.cancelled) {
            return 1;
        }
        return scanBatch(childFolders, false, true, (java.util.Stack) null) + 1;
    }

     void refreshCachedFolders() {
        java.util.ArrayList folders = (java.util.ArrayList) this.requestData;
        java.util.HashMap visibleCache = com.alensw.a.s.a(this.worker.scannerService).g();
        java.util.HashMap hiddenCache = com.alensw.a.s.b(this.worker.scannerService).g();
        com.alensw.a.s.a(this.worker.scannerService).d();
        com.alensw.a.s.b(this.worker.scannerService).d();
        java.util.Iterator foldersIterator = folders.iterator();
        while (foldersIterator.hasNext()) {
            com.alensw.a.e folder = (com.alensw.a.e) foldersIterator.next();
            if (!folder.h()) {
                String path = folder.getPath();
                com.alensw.a.a hiddenEntry = (com.alensw.a.a) hiddenCache.get(path);
                if (hiddenEntry == null) {
                    com.alensw.a.a visibleEntry = (com.alensw.a.a) visibleCache.get(path);
                    if (visibleEntry != null) {
                        com.alensw.a.s.a(this.worker.scannerService).a(path, visibleEntry);
                    }
                } else if (this.includeHiddenAlbums && folder.a(true)) {
                    com.alensw.a.s.b(this.worker.scannerService).a(path, hiddenEntry);
                }
            }
        }
        com.alensw.a.s.a(this.worker.scannerService).a(com.alensw.a.s.a(this.worker.scannerService).c() != visibleCache.size());
        com.alensw.a.s.b(this.worker.scannerService).a(com.alensw.a.s.b(this.worker.scannerService).c() != hiddenCache.size());
        if (this.cancelled) {
            return;
        }
        scanBatch(folders, true, false, (java.util.Stack) null);
    }

    

    private void appendCachedAndMountedFolders(java.util.ArrayList folders) {
        com.alensw.a.e mountedFolder;
        int mountedInsertIndex;
        com.alensw.a.e cachedFolder;
        int cachedInsertIndex;
        com.alensw.b.c.d cachedFolders = new com.alensw.b.c.d(2048);
        if (com.alensw.jni.RustFolderCache.load(cachedFolders, com.alensw.a.s.c(this.worker.scannerService))) {
            folders.ensureCapacity(folders.size() + cachedFolders.c());
            java.util.Iterator cacheIterator = cachedFolders.f().iterator();
            while (cacheIterator.hasNext()) {
                String cachedPath = (String) ((java.util.Map.Entry) cacheIterator.next()).getKey();
                if (!isExcludedPath(cachedPath, true, false) && isIncludedPath(cachedPath, false) && (cachedInsertIndex = com.alensw.b.l.b.a(folders, (cachedFolder = new com.alensw.a.e(cachedPath, 0)), com.alensw.a.x.j)) < 0) {
                    folders.add((-cachedInsertIndex) - 1, cachedFolder);
                }
            }
        }
        this.quickpicWarmSeed = com.alensw.jni.RustScanPriority.warmSeed(folders);
        java.util.Iterator mountsIterator = com.alensw.a.am.b().iterator();
        while (mountsIterator.hasNext()) {
            String mountedPath = (String) mountsIterator.next();
            if (!isExcludedPath(mountedPath, true, false) && isIncludedPath(mountedPath, false) && (mountedInsertIndex = com.alensw.b.l.b.a(folders, (mountedFolder = new com.alensw.a.e(mountedPath, 0)), com.alensw.a.x.j)) < 0) {
                folders.add((-mountedInsertIndex) - 1, mountedFolder);
            }
        }
        if (io.github.jason840709.quickpic.QuickApp.o.d()) {
            java.util.Iterator foldersIterator = folders.iterator();
            while (foldersIterator.hasNext()) {
                ((com.alensw.a.e) foldersIterator.next()).n();
            }
        }
        com.alensw.b.l.b.a(folders, io.github.jason840709.quickpic.QuickApp.o.a);
    }
     /** Builds inclusion and exclusion state, merges warm-cache and root scans, and leaves result delivery to FolderScanWorker. */
     int scanRoots() {
        int scannedCount;
        com.alensw.a.bh storageRoots = io.github.jason840709.quickpic.QuickApp.p;
        boolean fullScan = this.requestKind == 3;
        java.util.ArrayList excludedFolders = this.worker.folderPreferences.a(true);
        java.util.ArrayList includedFolders = this.worker.folderPreferences.a(false);
        this.worker.exclusionRules = new java.util.HashMap(this.worker.implicitExcludedPaths.size() + excludedFolders.size());
        if (fullScan) {
            java.util.Iterator implicitExclusionsIterator = this.worker.implicitExcludedPaths.iterator();
            while (implicitExclusionsIterator.hasNext()) {
                this.worker.exclusionRules.put((String) implicitExclusionsIterator.next(), false);
            }
        }
        java.util.Iterator explicitExclusionsIterator = excludedFolders.iterator();
        while (explicitExclusionsIterator.hasNext()) {
            this.worker.exclusionRules.put((String) explicitExclusionsIterator.next(), true);
        }
        if (this.worker.exclusionRules.isEmpty()) {
            this.worker.exclusionRules = ((java.util.HashMap) null);
        } else {
            this.worker.excludedPaths = new String[this.worker.exclusionRules.size()];
            this.worker.exclusionRules.keySet().toArray(this.worker.excludedPaths);
        }
        if (includedFolders.isEmpty()) {
            this.worker.includedPaths = ((java.lang.String[])(null));
        } else {
            this.worker.includedPaths = new String[includedFolders.size()];
            includedFolders.toArray(this.worker.includedPaths);
        }
        if (fullScan) {
            java.util.ArrayList cachedFolders = new java.util.ArrayList(128);
            java.util.ArrayList roots = new java.util.ArrayList(128);
            java.util.Iterator includedFoldersIterator = includedFolders.iterator();
            while (includedFoldersIterator.hasNext()) {
                String path = (String) includedFoldersIterator.next();
                com.alensw.a.e root = new com.alensw.a.e(path, 0);
                if (root.exists()) {
                    if (storageRoots.a(path)) {
                        root.f = 0;
                    }
                    roots.add(root);
                }
            }
            if (roots.isEmpty()) {
                for (String rootPath : storageRoots.a()) {
                    com.alensw.a.e storageRoot = new com.alensw.a.e(rootPath, 0);
                    if (storageRoot.exists()) {
                        storageRoot.f = 0;
                        roots.add(storageRoot);
                    }
                }
            }
            long startedAtMillis = System.currentTimeMillis();
            if (this.includeHiddenAlbums) {
                appendCachedAndMountedFolders(cachedFolders);
                appendHiddenCachedFolders(cachedFolders);
            } else {
                appendCachedAndMountedFolders(cachedFolders);
            }
            java.util.ArrayList warmSeedFolders = this.quickpicWarmSeed;
            this.quickpicWarmSeed = null;
            if (warmSeedFolders != null) {
                scanBatch(warmSeedFolders, false, false, (java.util.Stack) null);
            }
            java.util.Iterator rootsIterator = roots.iterator();
            scannedCount = 0;
            while (rootsIterator.hasNext()) {
                com.alensw.a.e root = (com.alensw.a.e) rootsIterator.next();
                if (this.cancelled) {
                    break;
                }
                if (this.includeHiddenAlbums || !root.a(false)) {
                    scannedCount = scanSubtree(root) + scannedCount;
                }
            }
            if (!this.cancelled) {
                scannedCount += scanBatch(cachedFolders, false, false, (java.util.Stack) null);
            }
            android.util.Log.d("FolderScanner", "scan: " + scannedCount + ", used=" + (System.currentTimeMillis() - startedAtMillis));
            if (!this.cancelled) {
                if (com.alensw.a.s.a(this.worker.scannerService).e()) {
                    com.alensw.a.s.a(this.worker.scannerService).b(com.alensw.a.s.c(this.worker.scannerService));
                }
                if (this.includeHiddenAlbums && com.alensw.a.s.b(this.worker.scannerService).e()) {
                    com.alensw.a.s.b(this.worker.scannerService).b(com.alensw.a.s.d(this.worker.scannerService));
                }
            }
        } else {
            scannedCount = this.requestData != null ? 0 + scanRequestedFolder(new com.alensw.a.e((String) this.requestData, 0)) : 0;
        }
        this.worker.exclusionRules = ((java.util.HashMap) null);
        this.worker.excludedPaths = ((String[]) null);
        this.worker.includedPaths = ((java.lang.String[])(null));
        return scannedCount;
    }

    
}
