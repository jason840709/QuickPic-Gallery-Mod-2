package com.alensw.ui.c;

import android.net.Uri;
import android.os.Build.VERSION;
import com.alensw.jni.ReaderMode;
import com.alensw.jni.RustOrdinaryReader;
import io.github.jason840709.quickpic.QuickApp;

/** PictureView gestures and navigation for stock and Rust ordinary-reader paths. */
class ViewerPictureGestures implements com.alensw.ui.view.q, RustOrdinaryReader.Navigation {
    final PictureViewerController viewer;

    ViewerPictureGestures(PictureViewerController viewer) {
        this.viewer = viewer;
    }

    private void zoomAt(float focusX, float focusY) {
        onScaleChanged(this.viewer.pictureView.a(focusX, focusY), true);
    }

    @Override
    public com.alensw.b.h.j loadDragPreview(int direction, boolean requestDecode) {
        Object readerPreview = RustOrdinaryReader.preview(this, direction, requestDecode);
        if (readerPreview != RustOrdinaryReader.STOCK) {
            return (com.alensw.b.h.j) readerPreview;
        }
        if (this.viewer.album == null) {
            return null;
        }
        this.viewer.lastTurnForward = (direction > 0);
        int neighborIndex = this.viewer.adjacentPageIndex(this.viewer.album.quickpicCursor(), this.viewer.lastTurnForward);
        Uri neighborUri = this.viewer.album.d(neighborIndex);
        if (this.viewer.retainedNeighborPreview != null) {
            if (this.viewer.retainedNeighborPreview.a(neighborUri)) {
                return this.viewer.retainedNeighborPreview.c();
            }
            this.viewer.retainedNeighborPreview.m();
            this.viewer.retainedNeighborPreview = ((com.alensw.b.h.j) null);
        }
        this.viewer.retainedNeighborPreview = this.viewer.requestPreview(neighborUri, this.viewer.album.f(neighborIndex), requestDecode);
        if (this.viewer.retainedNeighborPreview != null) {
            return this.viewer.retainedNeighborPreview.c();
        }
        return null;
    }

    @Override
    public void onSingleTap(float tapX, float tapY) {
        if (this.viewer.C.Q && VERSION.SDK_INT < 19 && System.currentTimeMillis() < this.viewer.C.S + 500) {
            onDoubleTap(tapX, tapY);
        } else if (this.viewer.singleTapZoomEnabled) {
            zoomAt(tapX, tapY);
        } else if (this.viewer.H == 2) {
            this.viewer.C.v();
        }
    }

    @Override
    public void onScaleChanged(float scale, boolean userInitiated) {
        if (this.viewer.upgradeOnZoomPending && userInitiated && scale > 1.0f && this.viewer.pictureView.getPictureType() == 1) {
            this.viewer.upgradeOnZoomPending = false;
            if (this.viewer.qualityUpgradeRequest == null) {
                this.viewer.qualityUpgradeRequest = QuickApp.u.requestPicture(this.viewer.currentUri, this.viewer.mediaKind, 3, this.viewer.b);
            }
        }
        if (this.viewer.hasPlaybackAction) {
            float transScale = this.viewer.pictureView.getTransScale();
            this.viewer.setPlayButtonVisible((transScale > 0.95f && transScale < 1.05f));
        }
    }

    @Override
    public boolean canDrag(int direction) {
        int permission = RustOrdinaryReader.canDrag(this, direction);
        if (permission >= 0) {
            return permission != 0;
        }
        if (this.viewer.album == null) {
            return false;
        }
        boolean forward = direction > 0;
        int neighborIndex = this.viewer.adjacentPageIndex(this.viewer.album.quickpicCursor(), forward);
        return forward ? neighborIndex > this.viewer.album.quickpicCursor() : neighborIndex < this.viewer.album.quickpicCursor();
    }

    @Override
    public void onDoubleTap(float tapX, float tapY) {
        if (!this.viewer.singleTapZoomEnabled) {
            zoomAt(tapX, tapY);
        } else if (this.viewer.H == 2) {
            this.viewer.C.v();
        }
    }

    @Override
    public void turnPage(int direction) {
        if (ReaderMode.turn(this.viewer, direction) || RustOrdinaryReader.turn(this, direction) || this.viewer.album == null) {
            return;
        }
        this.viewer.lastTurnForward = (direction > 0);
        this.viewer.album.quickpicCursor(this.viewer.adjacentPageIndex(this.viewer.album.quickpicCursor(), this.viewer.lastTurnForward));
        this.viewer.currentUri = this.viewer.album.d(this.viewer.album.quickpicCursor());
        this.viewer.mediaKind = this.viewer.album.f(this.viewer.album.quickpicCursor());
        com.alensw.b.h.j decodedPicture = (this.viewer.retainedNeighborPreview == null || !this.viewer.retainedNeighborPreview.a(this.viewer.currentUri)) ? QuickApp.u.acquireCachedPicture(this.viewer.currentUri) : this.viewer.retainedNeighborPreview.c();
        this.viewer.displayDecodedPicture(decodedPicture, true);
        if (decodedPicture != null) {
            decodedPicture.m();
        }
        if (this.viewer.retainedNeighborPreview != null) {
            this.viewer.retainedNeighborPreview.m();
            this.viewer.retainedNeighborPreview = ((com.alensw.b.h.j) null);
        }
        if (this.viewer.b.hasMessages(3000)) {
            return;
        }
        this.viewer.b.sendEmptyMessageDelayed(3000, 20L);
    }

    @Override
    public void ordinaryCommit(int pageIndex, boolean forward) {
        PictureViewerController viewer = this.viewer;
        viewer.lastTurnForward = forward;
        viewer.album.quickpicCursor(pageIndex);
        this.viewer.currentUri = this.viewer.album.d(this.viewer.album.quickpicCursor());
        this.viewer.mediaKind = this.viewer.album.f(this.viewer.album.quickpicCursor());
        com.alensw.b.h.j decodedPicture = (this.viewer.retainedNeighborPreview == null || !this.viewer.retainedNeighborPreview.a(this.viewer.currentUri)) ? QuickApp.u.acquireCachedPicture(this.viewer.currentUri) : this.viewer.retainedNeighborPreview.c();
        this.viewer.displayDecodedPicture(decodedPicture, true);
        if (decodedPicture != null) {
            decodedPicture.m();
        }
        if (this.viewer.retainedNeighborPreview != null) {
            this.viewer.retainedNeighborPreview.m();
            this.viewer.retainedNeighborPreview = ((com.alensw.b.h.j) null);
        }
        if (this.viewer.b.hasMessages(3000)) {
            return;
        }
        this.viewer.b.sendEmptyMessageDelayed(3000, 20L);
    }

    @Override
    public ReaderMode.Host ordinaryHost() {
        return this.viewer;
    }

    @Override
    public Object ordinaryPreview(int pageIndex, boolean forward, boolean requestDecode) {
        this.viewer.lastTurnForward = forward;
        Uri targetUri = this.viewer.album.d(pageIndex);
        if (this.viewer.retainedNeighborPreview != null) {
            if (this.viewer.retainedNeighborPreview.a(targetUri)) {
                return this.viewer.retainedNeighborPreview.c();
            }
            this.viewer.retainedNeighborPreview.m();
            this.viewer.retainedNeighborPreview = ((com.alensw.b.h.j) null);
        }
        this.viewer.retainedNeighborPreview = this.viewer.requestPreview(targetUri, this.viewer.album.f(pageIndex), requestDecode);
        if (this.viewer.retainedNeighborPreview != null) {
            return this.viewer.retainedNeighborPreview.c();
        }
        return null;
    }
}
