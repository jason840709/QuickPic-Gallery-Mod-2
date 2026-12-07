package com.alensw.a;

/** Dispatches folder-scan and cache-invalidation requests with shared preference state and Handler notifications; cancellation marks both the request and its active scanner. */
class FolderScanWorker extends com.alensw.b.k.g {
    final com.alensw.a.s scannerService;
    private android.os.Handler resultHandler;
     com.alensw.a.o folderPreferences;
     com.alensw.a.q folderModes;
     java.util.HashMap exclusionRules;
     String[] excludedPaths;
     String[] includedPaths;
     final java.util.ArrayList implicitExcludedPaths;

    private FolderScanWorker(com.alensw.a.s scannerService) {
        this.scannerService = scannerService;
        this.implicitExcludedPaths = new com.alensw.jni.RustPageList(com.alensw.a.s.a.length);
    }

    FolderScanWorker(com.alensw.a.s scannerService, com.alensw.a.t unusedConstructorMarker) {
        this(scannerService);
    }

    

    

    

    

    

    

    

    

    
    /** Captures payload, result handler and the hidden-album setting, and prepares scanner state for scan requests rather than cache invalidation. */
    @Override
    protected com.alensw.b.k.e createRequest(int requestKind, int firstArgument, int secondArgument, Object... arguments) {
        com.alensw.a.FolderScanRequest request = new com.alensw.a.FolderScanRequest(this, null);
        request.requestKind = requestKind;
        request.requestData = arguments[0];
        request.resultHandler = (android.os.Handler) arguments[1];
        request.includeHiddenAlbums = this.scannerService.quickpicAlbumHidden();
        if (request.requestKind != 4) {
            request.nativeScanner = new com.alensw.a.al();
            request.nativeScanner.a(com.alensw.a.s.f(this.scannerService));
        }
        return request;
    }

    @Override
    public void initializeWorker() throws SecurityException, IllegalArgumentException {
        android.os.Process.setThreadPriority(3);
        this.folderPreferences = com.alensw.a.o.a(com.alensw.a.s.e(this.scannerService));
        this.folderModes = com.alensw.a.q.a(com.alensw.a.s.e(this.scannerService));
        com.alensw.a.n.a(com.alensw.a.s.e(this.scannerService));
        for (String storageRoot : io.github.jason840709.quickpic.QuickApp.p.a()) {
            for (String relativePath : com.alensw.a.s.a) {
                String excludedPath = storageRoot + java.io.File.separatorChar + relativePath;
                if (new java.io.File(excludedPath).exists()) {
                    this.implicitExcludedPaths.add(excludedPath);
                }
            }
        }
        com.alensw.a.e messagingRoot = new com.alensw.a.e(com.alensw.a.e.b + "/tencent/MicroMsg", 0);
        if (this.scannerService.a(messagingRoot, false) > 0) {
            java.util.Iterator messagingFoldersIterator = messagingRoot.h.iterator();
            while (messagingFoldersIterator.hasNext()) {
                com.alensw.a.e messagingFolder = (com.alensw.a.e) messagingFoldersIterator.next();
                String name = messagingFolder.getName();
                if (name.length() > 16 && com.alensw.b.l.b.a(name)) {
                    this.implicitExcludedPaths.add(messagingFolder.getPath());
                    return;
                }
            }
        }
    }
    /** Marks the request cancelled and forwards cancellation to its scanner when present; scan completion reporting remains in processRequest. */
    @Override
    protected void cancelRequest(com.alensw.b.k.e activeRequest) {
        com.alensw.a.FolderScanRequest request = (com.alensw.a.FolderScanRequest) activeRequest;
        request.cancelled = true;
        if (request.nativeScanner != null) {
            request.nativeScanner.a(true);
        }
    }
    /** Dispatches refresh, scan or cache invalidation, reports scan start and completion, and removes queued result messages after scan cancellation. */
    @Override
    protected int processRequest(com.alensw.b.k.e queuedRequest) {
        com.alensw.a.FolderScanRequest request = (com.alensw.a.FolderScanRequest) queuedRequest;
        this.resultHandler = request.resultHandler;
        switch (request.requestKind) {
            case 1:
                this.resultHandler.obtainMessage(10, request.requestKind, 0).sendToTarget();
                request.refreshCachedFolders();
                boolean refreshCompleted = !request.cancelled;
                if (!refreshCompleted) {
                    this.resultHandler.removeMessages(12);
                }
                this.resultHandler.obtainMessage(11, request.requestKind, refreshCompleted ? 1 : 0).sendToTarget();
                break;
            case 2:
            case 3:
                boolean fullScan = request.requestKind == 3;
                if (fullScan && com.alensw.a.s.g(this.scannerService).b()) {
                    com.alensw.a.s.g(this.scannerService).d(com.alensw.a.s.h(this.scannerService) + this.scannerService.quickpicAlbumOptions());
                }
                this.resultHandler.obtainMessage(10, request.requestKind, 0).sendToTarget();
                request.scanRoots();
                boolean scanCompleted = !request.cancelled;
                if (!scanCompleted) {
                    this.resultHandler.removeMessages(12);
                }
                this.resultHandler.obtainMessage(11, request.requestKind, scanCompleted ? 1 : 0).sendToTarget();
                if (fullScan && scanCompleted && com.alensw.a.s.g(this.scannerService).e()) {
                    com.alensw.a.s.g(this.scannerService).h();
                    break;
                }
                break;
            case 4:
                String path = (String) request.requestData;
                if (path != null) {
                    com.alensw.a.s.a(this.scannerService).c(path);
                    com.alensw.a.s.b(this.scannerService).c(path);
                    com.alensw.a.s.g(this.scannerService).c(path);
                } else {
                    com.alensw.a.s.a(this.scannerService).d();
                    com.alensw.a.s.b(this.scannerService).d();
                    com.alensw.a.s.g(this.scannerService).d();
                    com.alensw.b.l.b.c(com.alensw.a.s.c(this.scannerService));
                    com.alensw.b.l.b.c(com.alensw.a.s.d(this.scannerService));
                    for (int cacheVariant = 1; cacheVariant <= 3; cacheVariant++) {
                        com.alensw.b.l.b.i(com.alensw.a.s.h(this.scannerService) + cacheVariant);
                    }
                }
                com.alensw.a.s.a(this.scannerService).h();
                com.alensw.a.s.b(this.scannerService).h();
                com.alensw.a.s.g(this.scannerService).h();
                break;
        }
        this.resultHandler = null;
        return 0;
    }
}
