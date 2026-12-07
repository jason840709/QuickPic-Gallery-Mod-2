package com.alensw.a;

/** One unit of parallel scanning and its result dispatch. */
class FolderScanTask implements java.util.concurrent.Callable {
    final boolean refreshExisting;
    final com.alensw.a.e folder;
    final java.util.concurrent.atomic.AtomicInteger scannedCount;
    final java.util.Stack pendingFolders;
    final boolean retainChildren;
    final com.alensw.a.FolderScanRequest request;

    FolderScanTask(com.alensw.a.FolderScanRequest request, boolean refreshExisting, com.alensw.a.e folder, java.util.concurrent.atomic.AtomicInteger scannedCount, java.util.Stack pendingFolders, boolean retainChildren) {
        this.request = request;
        this.refreshExisting = refreshExisting;
        this.folder = folder;
        this.scannedCount = scannedCount;
        this.pendingFolders = pendingFolders;
        this.retainChildren = retainChildren;
    }

    public Void scanAndDispatch() {
        if (!this.refreshExisting) {
            int scannedPictures = this.request.scanFolder(this.folder, true);
            if (this.pendingFolders != null && this.folder.i() > 0) {
                this.pendingFolders.addAll(this.folder.h);
            }
            if (!this.retainChildren) {
                this.folder.h = null;
            }
            if (scannedPictures > 0 || this.folder.i() > 0) {
                this.request.resultHandler.obtainMessage(12, 0, 0, this.folder).sendToTarget();
            }
            this.scannedCount.incrementAndGet();
        } else if (this.folder.m() || (this.folder.g != 0 && !this.folder.getPath().startsWith(com.alensw.a.e.b))) {
            String path = this.folder.getPath();
            com.alensw.a.s.a(this.request.worker.scannerService).c(path);
            com.alensw.a.s.b(this.request.worker.scannerService).c(path);
            com.alensw.a.e refreshedFolder = new com.alensw.a.e(path, 0);
            int refreshedPictures = this.request.scanFolder(refreshedFolder, true);
            if (this.folder.h == null) {
                refreshedFolder.h = null;
            }
            if (refreshedPictures == 0 || refreshedFolder.e != this.folder.e) {
                this.request.resultHandler.obtainMessage(13, 0, 0, this.folder).sendToTarget();
            }
            if (refreshedPictures > 0 || this.folder.i() > 0) {
                this.request.resultHandler.obtainMessage(12, 0, 0, refreshedFolder).sendToTarget();
            }
            this.scannedCount.incrementAndGet();
        }
        return null;
    }

    @Override
    public Object call() {
        return scanAndDispatch();
    }
}
