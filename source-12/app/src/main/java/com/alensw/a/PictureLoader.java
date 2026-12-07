package com.alensw.a;

/** Owns decode requests, preview and metadata caches, and retained pictures; RustImageScheduler selects queued work while Android Bitmap ownership and Handler delivery remain in Java. */
public class PictureLoader {
    protected int displayPixelArea;
     int previewDecodeWidth;
     int previewTargetArea;
     int previewMaximumArea;
     int displayMaximumDimension;
     int displayMaximumArea;
    private final android.content.Context context;
     final android.content.ContentResolver contentResolver;
     final com.alensw.b.a.f previewDiskCache;
     final com.alensw.b.a.a metadataCache;
     final com.alensw.b.a.a pictureCache;
    private com.alensw.b.h.j retainedPicture;
    private final Object reserveBitmapLock;
    private android.graphics.Bitmap reserveBitmap;
     final java.util.concurrent.ConcurrentHashMap pendingPreviewWrites;
    public boolean previewDiskCacheEnabled = true;
    private final com.alensw.b.k.a fallbackDecodePool;
    private com.alensw.jni.RustImageScheduler rustDecodePool = com.alensw.jni.RustImageScheduler.create(3, 4, 8, 5);
    private final com.alensw.b.k.a fallbackPreviewWritePool;
    private com.alensw.jni.RustImageScheduler rustThumbnailPool = com.alensw.jni.RustImageScheduler.create(1, 1, 8, 7);
     final java.util.concurrent.ConcurrentLinkedQueue activePreviewTasks = new java.util.concurrent.ConcurrentLinkedQueue();

    public PictureLoader(android.content.Context context) {
        fallbackDecodePool=rustDecodePool==null?new com.alensw.b.k.a(3,4,8,5):null;
        fallbackPreviewWritePool=rustThumbnailPool==null?new com.alensw.b.k.a(1,1,8,7):null;
        com.alensw.b.a.a metadataStorage = new com.alensw.b.a.a(3);
        this.metadataCache = metadataStorage;
        metadataStorage.selectPictureStorage(3, false);
        com.alensw.a.ReleasingPictureCache pictureStorage = new com.alensw.a.ReleasingPictureCache(this, 3);
        this.pictureCache = pictureStorage;
        pictureStorage.selectPictureStorage(3, true);
        this.reserveBitmapLock = new Object();
        this.pendingPreviewWrites = new java.util.concurrent.ConcurrentHashMap(8);
        this.context = context;
        this.contentResolver = context.getContentResolver();
        this.previewDiskCache = new com.alensw.b.a.f();
        this.previewDiskCache.a(0L);
        this.displayPixelArea = io.github.jason840709.quickpic.QuickApp.f * io.github.jason840709.quickpic.QuickApp.g;
        int screenWidth = io.github.jason840709.quickpic.QuickApp.f;
        this.previewDecodeWidth = screenWidth > 320 ? screenWidth <= 480 ? 480 : screenWidth <= 960 ? 512 : Math.min(screenWidth / 2, 1024) : 320;
        this.previewTargetArea = this.previewDecodeWidth * ((this.previewDecodeWidth * 3) / 4);
        this.previewMaximumArea = (this.previewTargetArea * 9) / 8;
        this.displayMaximumDimension = Math.max(io.github.jason840709.quickpic.QuickApp.f, io.github.jason840709.quickpic.QuickApp.g);
        this.displayMaximumArea = (this.displayPixelArea * 9) / 8;
    }

     android.graphics.Bitmap resizeToAreaLimit(android.graphics.Bitmap bitmap, int targetArea, int maximumArea) {
        if (bitmap == null) {
            return null;
        }
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int area = width * height;
        if (area <= maximumArea) {
            return bitmap;
        }
        float areaScale = (float) Math.sqrt((float) targetArea / area);
        float widthLimitScale = Math.round(width * areaScale) / 4096.0f;
        float heightLimitScale = Math.round(height * areaScale) / 4096.0f;
        if (widthLimitScale > 1.0f || heightLimitScale > 1.0f) {
            areaScale /= Math.max(widthLimitScale, heightLimitScale);
        }
        android.graphics.Bitmap resizedBitmap = com.alensw.b.h.b.a(bitmap, areaScale);
        if (resizedBitmap == null) {
            return bitmap;
        }
        bitmap.recycle();
        return resizedBitmap;
    }

     android.graphics.Bitmap decodeCachedPreview(android.net.Uri uri, String sourcePath, long modifiedSeconds, com.alensw.b.h.a options, int minimumArea) {
        java.io.File previewFile = this.previewDiskCache.a(sourcePath != null ? "file://" + sourcePath : uri.toString(), modifiedSeconds);
        if (previewFile == null || options.mCancel) {
            return null;
        }
        return decodePreviewFile(previewFile.getPath(), options, minimumArea);
    }

    

    

    private static android.graphics.Bitmap decodePreviewFile(String path, com.alensw.b.h.a options, int minArea) {
        android.graphics.Bitmap decoded = null;
        try {
            com.alensw.b.c.f source = com.alensw.b.c.f.a(new java.io.File(path), true);
            options.b();
            decoded = android.graphics.BitmapFactory.decodeFileDescriptor(source.b(), null, options);
            source.h();
        } catch (Throwable failure) {
            // A cache file that disappeared is a normal miss.
            if (!(failure instanceof java.io.FileNotFoundException)) {
                android.util.Log.e("PictureLoader", "load thumbnail: " + path, failure);
            }
        }
        if (decoded != null && minArea > 0 && options.outWidth * options.outHeight < minArea) {
            decoded.recycle();
            return null;
        }
        return decoded;
    }

    

     void schedulePreviewWrite(android.net.Uri uri, String sourcePath, long modifiedSeconds) {
        com.alensw.a.PreviewWriteState writeState = new com.alensw.a.PreviewWriteState(this, null);
        if (this.pendingPreviewWrites.putIfAbsent(uri, writeState) != null) {
            android.util.Log.w("PictureLoader", "saving thumbnail: " + uri);
            return;
        }
        com.alensw.a.PreviewWriteTask writeTask = new com.alensw.a.PreviewWriteTask(this, uri, writeState, sourcePath, modifiedSeconds);
        com.alensw.jni.RustImageScheduler previewScheduler = this.rustThumbnailPool;
        if (previewScheduler != null) {
            previewScheduler.submitFuture(new com.alensw.b.k.d(writeTask));
        } else {
            this.fallbackPreviewWritePool.a(writeTask);
        }
    }

    

    

    public static boolean supportsRegionDecoding(com.alensw.b.h.k metadata) {
        if (!com.alensw.b.h.n.a || metadata == null) {
            return false;
        }
        int pixelArea = metadata.a * metadata.b;
        if ("image/jpeg".equals(metadata.o)) {
            return metadata.i && pixelArea > 1228800;
        }
        if ("image/png".equals(metadata.o)) {
            return pixelArea > 4096000;
        }
        return false;
    }

    

    

     static boolean encodePreviewFile(String path, com.alensw.b.h.j picture) {
        boolean compressed = false;
        try (java.io.FileOutputStream file = new java.io.FileOutputStream(path);
             java.io.BufferedOutputStream output = new java.io.BufferedOutputStream(file)) {
            android.graphics.Bitmap.CompressFormat encoding =
                    picture.i() && "image/png".equals(picture.h)
                    ? android.graphics.Bitmap.CompressFormat.PNG
                    : android.graphics.Bitmap.CompressFormat.JPEG;
            compressed = picture.d().compress(encoding, 80, output);
        } catch (Throwable failure) {
            android.util.Log.e("PictureLoader", "save thumbnail: " + path + ", " + failure);
        }
        return compressed;
    }

    

    

     boolean isPreviewWriteActive(android.net.Uri uri) {
        com.alensw.a.PreviewWriteState writeState = (com.alensw.a.PreviewWriteState) this.pendingPreviewWrites.get(uri);
        return writeState != null && writeState.writing;
    }

    

     synchronized boolean openPreviewDiskCache() {
        boolean opened;
        synchronized (this) {
            opened = this.previewDiskCache.d() ? true : this.previewDiskCache.a(this.context, com.alensw.b.c.b.b(this.context, "preview"), "preview", 1);
        }
        return opened;
    }

    

     void allocateReserveBitmap() {
        synchronized (this.reserveBitmapLock) {
            if (this.reserveBitmap == null) {
                this.reserveBitmap = com.alensw.b.h.b.a(this.displayPixelArea / 16, 32, android.graphics.Bitmap.Config.ARGB_8888);
            }
        }
    }

     void releaseReserveBitmap() {
        synchronized (this.reserveBitmapLock) {
            if (this.reserveBitmap != null) {
                this.reserveBitmap.recycle();
                this.reserveBitmap = null;
            }
        }
    }

    

    

    

    

    

    

    

    

    public com.alensw.a.PictureRequest requestPicture(android.net.Uri uri, char mediaKind, int requestKind, android.os.Handler handler) {
        return requestPicture(com.alensw.bean.UriFile.a(mediaKind, uri, null), requestKind, handler);
    }
    /** Wraps source, request kind and result handler in a decode task and future, then submits through the existing Rust scheduler or Java fallback pool. */
    public com.alensw.a.PictureRequest requestPicture(com.alensw.bean.CommonFile commonFile, int requestKind, android.os.Handler handler) {
        com.alensw.a.PictureRequest request = new com.alensw.a.PictureRequest(this, new com.alensw.a.PictureDecodeTask(this, commonFile, requestKind, handler));
        com.alensw.jni.RustImageScheduler decodeScheduler = this.rustDecodePool;
        if (decodeScheduler != null) {
            decodeScheduler.submitFuture(request);
        } else {
            this.fallbackDecodePool.a((com.alensw.b.k.d) request);
        }
        return request;
    }
    /** Returns a retained cached picture, or null on a miss; the caller must release a non-null result after use. */
    public com.alensw.b.h.j acquireCachedPicture(android.net.Uri uri) {
        com.alensw.b.h.j cachedPicture = (com.alensw.b.h.j) this.pictureCache.b(uri);
        if (cachedPicture != null) {
            return cachedPicture.c();
        }
        return null;
    }

    public void trimPreviewDiskCacheAsync() {
        if (this.previewDiskCache.d()) {
            com.alensw.jni.RustImageScheduler previewScheduler = this.rustThumbnailPool;
            if (previewScheduler != null) {
                previewScheduler.submitRunnable(new com.alensw.a.PreviewCacheTrimTask(this));
            } else {
                this.fallbackPreviewWritePool.submit(new com.alensw.a.PreviewCacheTrimTask(this));
            }
        }
    }

    public void invalidatePicture(android.net.Uri uri, boolean includeDiskCache) {
        this.pictureCache.c(uri);
        this.metadataCache.c(uri);
        if (includeDiskCache && openPreviewDiskCache()) {
            this.previewDiskCache.c(uri.toString());
        }
    }

    public void cachePicture(com.alensw.b.h.j picture) {
        this.pictureCache.a(picture.i, picture.c());
    }

    public void executeDecode(Runnable runnable) {
        com.alensw.jni.RustImageScheduler decodeScheduler = this.rustDecodePool;
        if (decodeScheduler != null) {
            decodeScheduler.submit(runnable);
        } else {
            this.fallbackDecodePool.execute(runnable);
        }
    }

    public com.alensw.b.h.k getCachedMetadata(android.net.Uri uri) {
        return (com.alensw.b.h.k) this.metadataCache.b(uri);
    }

    public void clearMemoryCaches() {
        this.pictureCache.c();
        this.metadataCache.c();
    }
    /** Retains the incoming picture before releasing the previous slot; takeRetainedPicture transfers this slot reference to its caller. */
    public void retainPicture(com.alensw.b.h.j picture) {
        if (picture != null) {
            picture.c();
        }
        if (this.retainedPicture != null) {
            this.retainedPicture.m();
        }
        this.retainedPicture = picture;
    }

    public void clearDiskCaches() {
        io.github.jason840709.quickpic.QuickApp.s.b();
        if (openPreviewDiskCache()) {
            this.previewDiskCache.e();
        }
    }

    public boolean containsCachedPicture(android.net.Uri uri) {
        return this.pictureCache.b(uri) != null;
    }

    public com.alensw.b.h.j takeRetainedPicture() {
        com.alensw.b.h.j picture = this.retainedPicture;
        this.retainedPicture = null;
        return picture;
    }
}
