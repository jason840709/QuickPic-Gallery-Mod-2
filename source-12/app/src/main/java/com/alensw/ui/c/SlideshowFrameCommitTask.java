package com.alensw.ui.c;

/** Commit the next slideshow frame. */
class SlideshowFrameCommitTask implements Runnable {
    final PictureViewerController viewer;

    SlideshowFrameCommitTask(PictureViewerController viewer) {
        this.viewer = viewer;
    }

    @Override
    public void run() {
        this.viewer.commitSlideshowFrame();
    }
}
