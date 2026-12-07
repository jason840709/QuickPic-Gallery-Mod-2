package com.alensw.a;
/** Closes the preview-cache database through the loader's maintenance queue. */
class PreviewCacheTrimTask implements Runnable {
    final com.alensw.a.PictureLoader loader;

    PreviewCacheTrimTask(com.alensw.a.PictureLoader loader) {
        this.loader = loader;
    }

    @Override
    public void run() {
        this.loader.previewDiskCache.c();
    }
}
