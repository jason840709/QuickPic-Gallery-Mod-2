package com.alensw.a;

/** Holds source, request kind and Handler identity with reference-counted decode state; publishes retained frames and coordinates Android cancellation, metadata previews and source cleanup. */
class PictureDecodeTask implements com.alensw.b.k.k {
    public final com.alensw.bean.CommonFile sourceFile;
    public final int requestKind;
    final com.alensw.a.PictureLoader loader;
    private final android.os.Handler resultHandler;
    private final android.net.Uri sourceUri;
    private final String sourcePath;
    private boolean useRegionTiles;
    private long modifiedSeconds;
    private com.alensw.b.h.a decodeOptions;
    private com.alensw.b.h.c exifSession;
     final java.util.concurrent.atomic.AtomicReference previewReference = new java.util.concurrent.atomic.AtomicReference();
    private final java.util.concurrent.atomic.AtomicInteger referenceCount = new java.util.concurrent.atomic.AtomicInteger(1);
    private boolean decodedSuccessfully = false;

    public PictureDecodeTask(com.alensw.a.PictureLoader loader, com.alensw.bean.CommonFile commonFile, int requestKind, android.os.Handler handler) {
        this.loader = loader;
        this.sourceFile = commonFile;
        this.requestKind = requestKind;
        this.resultHandler = handler;
        String resolvedPath = this.sourceFile.j();
        this.sourceUri = this.sourceFile.i();
        this.sourcePath = resolvedPath == null ? com.alensw.b.c.f.a(this.sourceUri) ? this.sourceUri.getPath() : null : resolvedPath;
    }

    private com.alensw.b.h.j decodePreview(com.alensw.b.c.f source, android.net.Uri uri) {
        android.graphics.Bitmap cachedBitmap;
        boolean decodedFromSource;
        android.graphics.Bitmap decodedBitmap;
        boolean sampledOrAnimated;
        com.alensw.b.h.j cachedPicture = (com.alensw.b.h.j) this.loader.pictureCache.b(uri);
        if (cachedPicture != null) {
            return cachedPicture.c();
        }
        this.loader.pictureCache.b(2);
        this.loader.openPreviewDiskCache();
        this.loader.releaseReserveBitmap();
        char mediaKind = this.sourceFile.h();
        boolean video = mediaKind == 'V';
        String sourcePath = this.sourcePath;
        com.alensw.b.h.a options = this.decodeOptions;
        String mimeType = options.outMimeType;
        int orientation = options.c;
        int sourceWidth = options.outWidth;
        int sourceHeight = options.outHeight;
        int minimumPreviewArea = video ? 0 : Math.min(sourceWidth * sourceHeight, (this.loader.previewTargetArea * 2) / 3);
        android.graphics.Bitmap embeddedPreview = null;
        boolean previewWriteActive = false;
        if (!video && this.loader.previewTargetArea <= 196608 && this.exifSession.b() && !options.mCancel) {
            embeddedPreview = com.alensw.b.h.b.a(this.exifSession, this.loader.previewTargetArea, options);
        }
        if (this.loader.previewDiskCacheEnabled && embeddedPreview == null) {
            boolean existingPreviewWrite = this.loader.isPreviewWriteActive(uri);
            if (existingPreviewWrite || options.mCancel) {
                previewWriteActive = existingPreviewWrite;
                cachedBitmap = embeddedPreview;
            } else {
                previewWriteActive = existingPreviewWrite;
                cachedBitmap = this.loader.decodeCachedPreview(uri, sourcePath, this.modifiedSeconds, options, minimumPreviewArea);
            }
        } else {
            cachedBitmap = embeddedPreview;
        }
        options.outWidth = sourceWidth;
        options.outHeight = sourceHeight;
        options.c = orientation;
        options.outMimeType = mimeType;
        if (cachedBitmap != null || options.mCancel) {
            decodedFromSource = false;
            decodedBitmap = cachedBitmap;
            sampledOrAnimated = false;
        } else {
            decodedFromSource = true;
            dispatchPicture((com.alensw.b.h.j) this.previewReference.get());
            if (mediaKind == 'I') {
                decodedBitmap = com.alensw.b.h.b.a(source, false, this.loader.previewDecodeWidth, options);
                sampledOrAnimated = options.inSampleSize > 1 || com.alensw.jni.AnimationFormats.isCandidate(options.outMimeType);
            } else {
                decodedBitmap = (mediaKind == 'D' || mediaKind == 0) ? com.alensw.b.h.b.a(source, false, this.loader.previewDecodeWidth, options) : cachedBitmap;
                if (decodedBitmap == null) {
                    decodedBitmap = com.alensw.b.h.b.a(source);
                }
                sampledOrAnimated = true;
            }
        }
        if (decodedBitmap == null) {
            return null;
        }
        android.graphics.Bitmap resizedBitmap = this.loader.resizeToAreaLimit(decodedBitmap, this.loader.previewTargetArea, this.loader.previewMaximumArea);
        boolean transformedPreview = sampledOrAnimated | (resizedBitmap != decodedBitmap);
        com.alensw.b.h.j previewPicture = new com.alensw.b.h.j(resizedBitmap, video ? 4 : (!decodedFromSource || transformedPreview) ? 1 : 2, uri, options);
        this.loader.cachePicture(previewPicture);
        dispatchPicture(previewPicture);
        if (this.loader.previewDiskCacheEnabled && decodedFromSource && transformedPreview && !previewWriteActive) {
            this.loader.schedulePreviewWrite(uri, sourcePath, this.modifiedSeconds);
        }
        return previewPicture;
    }

    

    private void dispatchPicture(com.alensw.b.h.j picture) {
        if (this.resultHandler == null || picture == null) {
            return;
        }
        this.resultHandler.obtainMessage(30, 0, 0, picture.c()).sendToTarget();
    }

    private void replaceMetadataPreview(boolean retainMetadataPreview) {
        com.alensw.b.h.j previousPreview = (com.alensw.b.h.j) this.previewReference.getAndSet((!retainMetadataPreview || this.decodeOptions.outWidth == 0 || this.decodeOptions.outHeight == 0) ? null : new com.alensw.b.h.j(this.sourceFile.i(), this.decodeOptions));
        if (previousPreview != null) {
            previousPreview.m();
        }
    }

    private com.alensw.b.h.j decodeDisplayPreview(com.alensw.b.c.f source, android.net.Uri uri) {
        com.alensw.b.h.a options = this.decodeOptions;
        com.alensw.b.h.d animation = (!com.alensw.jni.AnimationFormats.isCandidate(options.outMimeType) || options.mCancel) ? null : com.alensw.b.h.d.a(source, uri, this.resultHandler);
        if (animation != null) {
            animation.b.d = options.c;
            if (options.mCancel) {
                return animation;
            }
            dispatchPicture(animation);
            return animation;
        }
        if (options.mCancel) {
            return null;
        }
        this.loader.allocateReserveBitmap();
        android.graphics.Bitmap decodedBitmap = com.alensw.b.h.b.a(source, false, this.loader.displayMaximumDimension, options);
        this.loader.releaseReserveBitmap();
        if (decodedBitmap == null) {
            return null;
        }
        com.alensw.b.h.j displayPicture = new com.alensw.b.h.j(this.loader.resizeToAreaLimit(decodedBitmap, this.loader.displayPixelArea, this.loader.displayMaximumArea), 1, uri, options);
        dispatchPicture(displayPicture);
        return displayPicture;
    }

    private com.alensw.b.h.j decodeFullPicture(com.alensw.b.c.f source, android.net.Uri uri) {
        android.graphics.Bitmap decodedBitmap;
        android.graphics.Bitmap bitmap;
        com.alensw.jni.EinkRender.init(io.github.jason840709.quickpic.QuickApp.a());
        com.alensw.b.h.a options = this.decodeOptions;
        com.alensw.b.h.j animationOrTiles = (!this.useRegionTiles || options.mCancel) ? (!com.alensw.jni.AnimationFormats.isCandidate(options.outMimeType) || options.mCancel) ? null : com.alensw.b.h.d.a(source, uri, this.resultHandler) : com.alensw.b.h.n.a(source, uri, options.outMimeType, this.resultHandler);
        if (animationOrTiles != null) {
            animationOrTiles.b.d = options.c;
            if (options.mCancel) {
                return animationOrTiles;
            }
            com.alensw.b.h.j picture = animationOrTiles;
            if (this.requestKind == 5) {
                boolean animated = animationOrTiles instanceof com.alensw.b.h.d;
                picture = animationOrTiles;
                if (animated) {
                    com.alensw.b.h.d animation = (com.alensw.b.h.d) animationOrTiles;
                    boolean readerPrimed = animation.readerPrime();
                    picture = animation;
                    if (!readerPrimed) {
                        animation.m();
                        return null;
                    }
                }
            }
            dispatchPicture(picture);
            return picture;
        }
        if (options.mCancel) {
            return null;
        }
        this.loader.allocateReserveBitmap();
        if (com.alensw.jni.EinkRender.decodeLimit() != 0) {
            options.a(false);
            decodedBitmap = com.alensw.jni.EinkDecode.decode(uri, options);
            if (decodedBitmap == null) {
                decodedBitmap = com.alensw.b.h.b.a(source, com.alensw.jni.EinkRender.decodeLimit(), options);
            }
        } else {
            decodedBitmap = com.alensw.b.h.b.a(source, 0, options);
        }
        if (decodedBitmap == null && !options.mCancel && options.d()) {
            options.a(false);
            decodedBitmap = com.alensw.b.h.b.a(source, 3145728, options);
        }
        this.loader.releaseReserveBitmap();
        if (decodedBitmap == null || !options.mCancel) {
            bitmap = decodedBitmap;
        } else {
            decodedBitmap.recycle();
            bitmap = null;
        }
        if (bitmap == null) {
            return null;
        }
        com.alensw.b.h.j fullPicture = new com.alensw.b.h.j(bitmap, 2, uri, options);
        dispatchPicture(fullPicture);
        return fullPicture;
    }

    private com.alensw.b.c.f openSource() {
        com.alensw.b.c.f source = null;
        if (this.sourcePath != null) {
            try {
                return com.alensw.b.c.f.a(new java.io.File(this.sourcePath), true);
            } catch (Throwable failure) {
                if (!(failure instanceof java.io.FileNotFoundException)) {
                    this.decodeOptions.outHeight = this.decodeOptions.outWidth = -1;
                    android.util.Log.e("PictureLoader", "open failed: " + this.sourceUri, failure);
                    return null;
                }
                android.util.Log.w("PictureLoader", "open failed: " + this.sourceUri);
            }
        }
        try {
            source = (this.sourceFile.h() == 'V' && com.alensw.b.j.a.c(this.sourceUri)) ? new com.alensw.b.c.f(this.sourceUri, com.alensw.b.j.a.a(this.loader.contentResolver, this.sourceUri, this.loader.previewDecodeWidth)) : com.alensw.b.c.f.a(this.loader.contentResolver, this.sourceUri);
        } catch (Throwable openFailure) {
            com.alensw.b.h.a options = this.decodeOptions;
            this.decodeOptions.outHeight = -1;
            options.outWidth = -1;
            replaceMetadataPreview(true);
            android.util.Log.e("PictureLoader", "open failed: " + this.sourceUri, openFailure);
        }
        return source;
    }

    private com.alensw.b.c.f prepareSourceMetadata() {
        com.alensw.jni.EinkRender.init(io.github.jason840709.quickpic.QuickApp.a());
        com.alensw.b.h.a options = this.decodeOptions;
        com.alensw.b.h.k metadata = (com.alensw.b.h.k) this.loader.metadataCache.b(this.sourceUri);
        boolean metadataCached = metadata != null;
        if (metadata != null) {
            options.outWidth = metadata.a;
            options.outHeight = metadata.b;
            options.b = metadata.c;
            options.c = metadata.d;
            options.d = metadata.i;
            options.outMimeType = metadata.o;
            replaceMetadataPreview(true);
        } else {
            metadata = new com.alensw.b.h.k();
            options.c = 360;
        }
        com.alensw.b.c.f source = openSource();
        if (source == null) {
            return null;
        }
        this.exifSession = new com.alensw.b.h.c();
        this.modifiedSeconds = this.sourceFile.e();
        if (this.modifiedSeconds == 0 && this.sourcePath != null) {
            this.modifiedSeconds = source.f() / 1000;
        }
        if (this.sourceFile.h() == 'I') {
            if (options.c == 360 && !options.mCancel) {
                if (this.exifSession.b(source, true)) {
                    this.exifSession.a(metadata, this.modifiedSeconds * 1000);
                    options.outWidth = metadata.a;
                    options.outHeight = metadata.b;
                    options.b = metadata.c;
                    options.c = metadata.d;
                    options.d = metadata.i;
                    options.outMimeType = metadata.o;
                    replaceMetadataPreview(true);
                } else {
                    options.c = 0;
                }
            }
            if ((options.outWidth <= 0 || options.outHeight <= 0) && !options.mCancel) {
                if (!com.alensw.b.h.b.b(source, options)) {
                    options.outHeight = -1;
                    options.outWidth = -1;
                    replaceMetadataPreview(true);
                    return null;
                }
                metadata.a = options.outWidth;
                metadata.b = options.outHeight;
                metadata.d = 0;
                metadata.i = "image/jpeg".equals(options.outMimeType) || "image/png".equals(options.outMimeType);
                metadata.o = options.outMimeType;
                replaceMetadataPreview(true);
            }
        } else {
            options.outWidth = 512;
            options.outHeight = 384;
            options.c = 0;
            replaceMetadataPreview(true);
        }
        if (!metadataCached) {
            this.loader.metadataCache.a(this.sourceUri, metadata);
        }
        if (this.requestKind == 3 || this.requestKind == 4) {
            this.useRegionTiles = com.alensw.jni.EinkRender.useTiles(com.alensw.a.PictureLoader.supportsRegionDecoding(metadata));
        }
        if (this.requestKind == 4) {
            options.a(true);
        }
        return source;
    }
    /** Cancels an active remote source when needed and requests cancellation on the current decode options under the task monitor. */
    @Override
    public void onTaskCancelled() {
        if (this.sourcePath == null && com.alensw.b.j.a.c(this.sourceUri)) {
            try {
                com.alensw.b.j.a.a(this.loader.contentResolver, this.sourceUri);
            } catch (Throwable ignoredFailure) {
            }
        }
        synchronized (this) {
            if (this.decodeOptions != null) {
                this.decodeOptions.requestCancelDecode();
            }
        }
    }

    @Override
    public void onTaskDone() {
        releaseTask();
    }

    public void releaseMetadataPreview() {
        if (this.decodedSuccessfully) {
            replaceMetadataPreview(false);
        }
    }

    @Override
    public Object call() {
        return decode();
    }

    public int retainTask() {
        return this.referenceCount.incrementAndGet();
    }
    /** Drops one task reference; at zero, releases the metadata preview if decoding completed successfully. */
    public int releaseTask() {
        int remainingReferences = this.referenceCount.decrementAndGet();
        if (remainingReferences == 0) {
            releaseMetadataPreview();
        }
        return remainingReferences;
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof com.alensw.a.PictureDecodeTask)) {
            return false;
        }
        com.alensw.a.PictureDecodeTask otherTask = (com.alensw.a.PictureDecodeTask) other;
        return this.requestKind == otherTask.requestKind && this.resultHandler == otherTask.resultHandler && this.sourceFile.equals(otherTask.sourceFile);
    }
    /** Coalesces active preview work and selects preview or full decoding after metadata preparation; normal completion releases source, EXIF, options and task references. */
    public Void decode() {
        boolean previewRequest = this.requestKind < 3;
        if (!previewRequest || !this.loader.activePreviewTasks.contains(this)) {
            retainTask();
            if (previewRequest) {
                this.loader.activePreviewTasks.add(this);
            }
            synchronized (this) {
                this.decodeOptions = com.alensw.b.h.a.e();
            }
            android.net.Uri uri = this.sourceUri;
            com.alensw.b.c.f source = prepareSourceMetadata();
            if (source == null) {
                if (!this.decodeOptions.mCancel) {
                    dispatchPicture((com.alensw.b.h.j) this.previewReference.get());
                }
            } else if (!this.decodeOptions.mCancel) {
                com.alensw.b.h.j decodedPicture = (this.requestKind <= 1 || this.sourceFile.h() == 'V') ? decodePreview(source, uri) : this.requestKind == 2 ? decodeDisplayPreview(source, uri) : decodeFullPicture(source, uri);
                if (decodedPicture != null) {
                    decodedPicture.m();
                    this.decodedSuccessfully = true;
                }
            }
            if (this.exifSession != null) {
                this.exifSession.a();
            }
            this.exifSession = null;
            if (source != null) {
                source.h();
            }
            synchronized (this) {
                com.alensw.b.h.a.a(this.decodeOptions);
                this.decodeOptions = null;
            }
            if (previewRequest) {
                this.loader.activePreviewTasks.remove(this);
            }
            releaseTask();
        }
        return null;
    }

    public int hashCode() {
        return this.sourceFile.hashCode() + this.requestKind;
    }

    public String toString() {
        return "uri=" + this.sourceFile.a() + ", req=" + this.requestKind;
    }
}
