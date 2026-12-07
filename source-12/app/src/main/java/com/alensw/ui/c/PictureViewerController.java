package com.alensw.ui.c;

import android.annotation.TargetApi;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap.Config;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.Animation.AnimationListener;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import com.alensw.a.PictureLoader;
import com.alensw.jni.AnimationFormats;
import com.alensw.jni.JniUtils;
import com.alensw.jni.PageIndicator;
import com.alensw.jni.ReaderMode;
import com.alensw.jni.RustLocalReader;
import com.alensw.jni.RustOrdinaryReader;
import com.alensw.jni.RustSlideshow;
import com.alensw.jni.ViewerControls;
import com.alensw.ui.activity.MainPreference;
import com.alensw.ui.view.PictureView;
import io.github.jason840709.quickpic.QuickApp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.concurrent.Future;

/** Owns the displayed frame, gestures and controls for local albums and URI viewing; reader bridges select eligible loads while Android retains Bitmap handling and fallback playback. */
public class PictureViewerController extends a implements ReaderMode.Host, RustLocalReader.LocalHost {
    // File timestamp used for resume invalidation.
    private int observedFileTimestamp;
    // Primary display, full-quality upgrade, neighboring preview.
    private com.alensw.a.PictureRequest displayRequest;
     com.alensw.a.PictureRequest qualityUpgradeRequest;
    private com.alensw.a.PictureRequest neighborPreviewRequest;
    // Slideshow animation, duration, interval, target and shuffle state.
    private int slideshowAnimation;
    private int slideshowIntervalMillis;
    private int slideshowTargetIndex;
    private int slideshowTransitionCount;
     boolean slideshowPanAndZoom;
    private boolean slideshowShuffle;
    private long slideStartedAtMillis;
    private Runnable slideshowFrameTask;
    private ArrayList<Integer> shuffledPageIndices;
    private ArrayList<Integer> shuffledAnimations;
    // Viewer and its overlay, playback, details, 3D and zoom controls.
     PictureView pictureView;
     ImageView outgoingFrameOverlay;
    private ImageView playButton;
    private TextView detailsText;
    private ImageView stereoButton;
    private ImageView zoomInButton;
    private ImageView zoomOutButton;
    // Album, MIME family, active URI, actions, and retained previews.
     com.alensw.a.e album;
     df pictureActions;
     com.alensw.b.h.j retainedNeighborPreview;
    private com.alensw.b.h.j retainedReaderSlide;
     boolean singleTapZoomEnabled;
    private boolean delayFullDecode;
     boolean upgradeOnZoomPending;
    private boolean showPictureDetails;
     boolean hasPlaybackAction;
    private float[] restoredTransform;
     char mediaKind = 'I';
     Uri currentUri = Uri.EMPTY;
    private int requestedOrientation = -1;
     boolean lastTurnForward = true;
    private final com.alensw.ui.d.g playButtonDrawable = new com.alensw.ui.d.g(0);
    private final Rect contentInsets = new Rect();
    private Uri previousDisplayedUri = Uri.EMPTY;
    private final com.alensw.ui.view.q pictureGestures = new ViewerPictureGestures(this);
    private int slideshowAnimationMillis = 1000;
    private Interpolator slideshowInterpolator = new DecelerateInterpolator();
    private final AnimationListener slideshowAnimationListener = new SlideshowAnimationListener(this);
    private final Runnable albumRefreshTask = new ViewerAlbumRefreshTask(this);

    /** Prepare the stock shuffle order if the Rust slideshow cannot supply one. */
    private void prepareShuffledPages() {
        if (this.album != null) {
            int pageCount = this.album.j();
            this.shuffledPageIndices = new ArrayList<>(pageCount);
            for (int pageIndex = 0; pageIndex < pageCount; pageIndex++) {
                this.shuffledPageIndices.add(Integer.valueOf(pageIndex));
            }
            if (this.album.quickpicCursor() >= 0 && this.album.quickpicCursor() < pageCount) {
                this.shuffledPageIndices.remove(this.album.quickpicCursor());
            }
            Collections.shuffle(this.shuffledPageIndices);
        }
    }

    /** Commits a ready reader slide or cached preview after validating the target index, then releases the frame reference acquired for display. */
     void commitSlideshowFrame() {
        if (ReaderMode.enabled(this.C)) {
            int targetIndex = this.slideshowTargetIndex;
            if (targetIndex < 0 || targetIndex >= readerCount()) {
                return;
            }
            if (readerImage(targetIndex)) {
                com.alensw.b.h.j decodedSlide = this.retainedReaderSlide;
                if (decodedSlide != null && decodedSlide.readerReady() && decodedSlide.a(readerUri(targetIndex))) {
                    this.retainedReaderSlide = null;
                    try {
                        PictureView pictureView = this.pictureView;
                        pictureView.clearAnimation();
                        pictureView.h();
                        ImageView overlay = this.outgoingFrameOverlay;
                        overlay.clearAnimation();
                        overlay.setVisibility(View.INVISIBLE);
                        retainOutgoingFrame(false);
                        ReaderMode.commitSlide(this, decodedSlide, targetIndex);
                    } finally {
                        decodedSlide.m();
                    }
                    requestNextSlideshowFrame(true);
                }
                return;
            }
        }
        if (this.slideshowTargetIndex < 0 || this.slideshowTargetIndex >= this.album.j()) {
            return;
        }
        this.album.quickpicCursor(this.slideshowTargetIndex);
        this.currentUri = this.album.d(this.album.quickpicCursor());
        this.mediaKind = this.album.f(this.album.quickpicCursor());
        com.alensw.b.h.j cachedSlide = QuickApp.u.acquireCachedPicture(this.currentUri);
        if (cachedSlide == null && this.displayRequest != null && this.displayRequest.isActiveForUri(this.currentUri)) {
            return;
        }
        retainOutgoingFrame(true);
        if (this.outgoingFrameOverlay.getVisibility() != 0) {
            this.outgoingFrameOverlay.setVisibility(0);
        }
        this.pictureView.h();
        displayDecodedPicture(cachedSlide, true);
        if (cachedSlide != null) {
            cachedSlide.m();
        }
        animateSlideshowTransition();
    }

    private boolean isSlideshowRunning() {
        return this.slideshowFrameTask != null;
    }

    private void stopSlideshowIfRunning() {
        if (isSlideshowRunning()) {
            toggleSlideshow();
        }
    }

     void toggleSlideshow() {
        releaseReaderSlide();
        cancelDecodeRequests();
        QuickApp.u.clearMemoryCaches();
        if (this.slideshowFrameTask == null) {
            this.slideshowFrameTask = new SlideshowFrameCommitTask(this);
            requestNextSlideshowFrame(false);
            this.b.postDelayed(this.albumRefreshTask, 60000L);
        } else if (this.slideshowFrameTask != null) {
            this.b.removeCallbacks(this.albumRefreshTask);
            this.b.removeCallbacks(this.slideshowFrameTask);
            this.slideshowFrameTask = null;
            this.shuffledPageIndices = null;
            RustSlideshow.reset(this);
            this.shuffledAnimations = null;
            this.slideshowTransitionCount = 0;
            this.pictureView.h();
            this.outgoingFrameOverlay.setVisibility(4);
            retainOutgoingFrame(false);
        }
        boolean slideshowRunning = isSlideshowRunning();
        if (this.pictureView.getKeepScreenOn() != slideshowRunning) {
            this.pictureView.setKeepScreenOn(slideshowRunning);
        }
    }

    // Binary accessors used by the standalone event callbacks.
    

    

    

    

    /** Read from cache or reuse the existing request before scheduling a decode. */
     com.alensw.b.h.j requestPreview(Uri requestedUri, char requestedMediaKind, boolean primaryRequest) {
        PictureLoader pictureLoader = QuickApp.u;
        com.alensw.b.h.j cachedPreview = pictureLoader.acquireCachedPicture(requestedUri);
        if (cachedPreview != null) {
            return cachedPreview;
        }
        if (this.displayRequest != null && this.displayRequest.isActiveForUri(requestedUri)) {
            return this.displayRequest.acquirePicture();
        }
        if (this.neighborPreviewRequest != null && this.neighborPreviewRequest.isActiveForUri(requestedUri)) {
            return this.neighborPreviewRequest.acquirePicture();
        }
        if (primaryRequest) {
            cancelDecodeRequests();
            this.displayRequest = pictureLoader.requestPicture(requestedUri, requestedMediaKind, 1, this.b);
            return this.displayRequest.acquirePicture();
        }
        if (this.neighborPreviewRequest != null) {
            this.neighborPreviewRequest.cancel(false);
        }
        this.neighborPreviewRequest = pictureLoader.requestPicture(requestedUri, requestedMediaKind, 1, this.b);
        return this.neighborPreviewRequest.acquirePicture();
    }

    

    

    

     void setPlayButtonVisible(boolean visible) {
        int visibility = visible ? 0 : 8;
        if (this.playButton.getVisibility() != visibility) {
            this.playButton.setVisibility(visibility);
            if (com.alensw.ui.activity.ao.G) {
                Animation visibilityAnimation = this.C.c(visibility == 0);
                visibilityAnimation.setDuration(150L);
                this.playButton.startAnimation(visibilityAnimation);
            }
        }
    }

    

    private Animation createSlideshowAnimation(int animationType, boolean entering) {
        Animation animation = com.alensw.ui.view.e.a(animationType, entering, this.pictureView.getWidth(), this.pictureView.getHeight(), this.pictureView.ac);
        animation.setDuration(this.slideshowAnimationMillis);
        if (animationType != 1) {
            animation.setInterpolator(this.slideshowInterpolator);
        }
        return animation;
    }

    /** Retain a reader-mode frame or queue the stock slideshow deadline. */
    private void receiveSlideshowFrame(com.alensw.b.h.j decodedSlide) {
        if (ReaderMode.enabled(this.C) && readerImage(this.slideshowTargetIndex)) {
            if (!decodedSlide.readerReady() || !decodedSlide.a(readerUri(this.slideshowTargetIndex))) {
                return;
            }
            releaseReaderSlide();
            this.retainedReaderSlide = decodedSlide.c();
            ReaderMode.slideReceived(this);
        }
        if (decodedSlide.k()) {
            requestNextSlideshowFrame(true);
            return;
        }
        QuickApp.u.cachePicture(decodedSlide);
        boolean firstSlide = this.slideStartedAtMillis == 0;
        long nowMillis = System.currentTimeMillis();
        if (firstSlide) {
            this.slideStartedAtMillis = nowMillis;
        }
        long remainingDelayMillis = firstSlide ? 0L : RustSlideshow.delay(Math.max(0L, this.slideshowIntervalMillis), nowMillis - this.slideStartedAtMillis);
        this.b.removeCallbacks(this.slideshowFrameTask);
        this.b.postDelayed(this.slideshowFrameTask, remainingDelayMillis);
    }

    /** Choose and request the next slideshow item. */
     void requestNextSlideshowFrame(boolean advance) {
        int next = RustSlideshow.next(this, this.slideshowTargetIndex, advance, this.slideshowShuffle);
        if (next != Integer.MIN_VALUE) {
            this.slideshowTargetIndex = next;
        } else if (this.slideshowShuffle) {
            if (this.shuffledPageIndices == null || this.shuffledPageIndices.isEmpty()) {
                prepareShuffledPages();
            }
            if (!this.shuffledPageIndices.isEmpty()) {
                this.slideshowTargetIndex = this.shuffledPageIndices.remove(0);
            }
        } else if (advance) {
            this.slideshowTargetIndex = adjacentPageIndex(this.slideshowTargetIndex, true);
        } else {
            this.slideshowTargetIndex = (this.album.quickpicCursor() < 0 || this.album.quickpicCursor() >= this.album.j()) ? 0 : this.album.quickpicCursor();
        }
        Uri targetUri = this.album.d(this.slideshowTargetIndex);
        char targetMediaKind = this.album.f(this.slideshowTargetIndex);
        if (!advance && !ReaderMode.enabled(this.C)) {
            this.currentUri = targetUri;
            this.mediaKind = targetMediaKind;
        }
        this.slideStartedAtMillis = advance ? System.currentTimeMillis() : 0L;
        if (this.displayRequest != null) {
            this.displayRequest.cancel(false);
        }
        QuickApp.u.clearMemoryCaches();
        com.alensw.a.PictureRequest slideshowRequest = QuickApp.u.requestPicture(targetUri, targetMediaKind, ReaderMode.slideshowRequest(this.C), this.b);
        this.displayRequest = slideshowRequest;
        if (ReaderMode.enabled(this.C) && readerImage(this.slideshowTargetIndex)) {
            ReaderMode.watchSlide(this, slideshowRequest);
        }
    }

    

    

    

    

    

    /** Capture or release the outgoing frame for a stock transition. */
     void retainOutgoingFrame(boolean retain) {
        com.alensw.b.h.j picture;
        if (retain) {
            com.alensw.b.h.j capturedFrame = this.pictureView.a((Config) null);
            picture = (capturedFrame == null && this.pictureView.getPictureType() == 1) ? this.pictureView.getPicture() : capturedFrame;
        } else {
            picture = null;
        }
        Object tag = this.outgoingFrameOverlay.getTag();
        this.outgoingFrameOverlay.setImageBitmap(null);
        this.outgoingFrameOverlay.setTag(null);
        if (tag instanceof com.alensw.b.h.j) {
            ((com.alensw.b.h.j) tag).m();
        }
        if (picture != null) {
            BitmapDrawable frameDrawable = new BitmapDrawable(F(), picture.d());
            frameDrawable.setAntiAlias(true);
            this.outgoingFrameOverlay.setImageDrawable(frameDrawable);
            this.outgoingFrameOverlay.setTag(picture);
            Matrix matrix = new Matrix();
            picture.a(matrix, this.outgoingFrameOverlay.getWidth(), this.outgoingFrameOverlay.getHeight(), 1);
            this.outgoingFrameOverlay.setImageMatrix(matrix);
        }
        PageIndicator.transition(this.pictureView, retain);
    }

    

    

    

    

    

    

    

    

    

    

    

    

    

    /** Remove the current record and navigate to its successor or predecessor. */
     void removeCurrentRecordAndNavigate() {
        com.alensw.a.e currentAlbum;
        int pageCount;
        int currentIndex;
        if (ReaderMode.enabled(this.C) && (pageCount = (currentAlbum = this.album).j()) > 1 && (currentIndex = currentAlbum.quickpicCursor()) >= 0 && currentIndex < pageCount) {
            readerStopSlideshow();
            ReaderMode.cancel(this);
            readerCancelLegacy();
            currentAlbum.h(currentIndex);
            int remainingPageCount = currentAlbum.j();
            if (remainingPageCount <= 0) {
                E();
                return;
            }
            int successorIndex = Math.min(currentIndex, remainingPageCount - 1);
            currentAlbum.quickpicCursor(successorIndex);
            if (readerImage(successorIndex)) {
                ReaderMode.reloadTarget(this, successorIndex);
                return;
            } else {
                readerCommit(null, successorIndex);
                this.b.sendEmptyMessage(3000);
                return;
            }
        }
        int legacyPageCount = this.album.j();
        int legacyCurrentIndex = this.album.quickpicCursor();
        if (legacyCurrentIndex < 0 || legacyCurrentIndex >= legacyPageCount) {
            return;
        }
        if (legacyPageCount == 1) {
            this.album.h(legacyCurrentIndex);
            E();
            return;
        }
        long animationMillis = this.pictureView.ad;
        Animation outgoingAnimation = com.alensw.ui.view.e.a(false);
        outgoingAnimation.setDuration(animationMillis);
        outgoingAnimation.setAnimationListener(new ViewerDeleteAnimationListener(this));
        retainOutgoingFrame(true);
        this.outgoingFrameOverlay.setVisibility(0);
        this.outgoingFrameOverlay.startAnimation(outgoingAnimation);
        this.lastTurnForward = legacyCurrentIndex < legacyPageCount + (-1);
        this.pictureGestures.turnPage(this.lastTurnForward ? 1 : -1);
        this.album.h(legacyCurrentIndex);
        Animation incomingAnimation = com.alensw.ui.view.e.a(true);
        incomingAnimation.setDuration(animationMillis);
        incomingAnimation.setInterpolator(this.C.j(true));
        this.pictureView.startAnimation(incomingAnimation);
    }

    

    private void releaseReaderSlide() {
        com.alensw.b.h.j retainedSlide = this.retainedReaderSlide;
        if (retainedSlide != null) {
            retainedSlide.m();
            this.retainedReaderSlide = null;
        }
    }

    /** Cancels the upgrade, primary and neighbor requests without interrupting workers, clears their slots and removes deferred load messages. */
     void cancelDecodeRequests() {
        if (this.qualityUpgradeRequest != null) {
            this.qualityUpgradeRequest.cancel(false);
            this.qualityUpgradeRequest = null;
        }
        if (this.displayRequest != null) {
            this.displayRequest.cancel(false);
            this.displayRequest = null;
        }
        if (this.neighborPreviewRequest != null) {
            this.neighborPreviewRequest.cancel(false);
            this.neighborPreviewRequest = null;
        }
        this.b.removeMessages(3000);
    }

    

    /** Let reader mode own still images. Keep stock playback for other media. */
    private void schedulePictureLoads() {
        if (ReaderMode.enabled(this.C) && readerImage(-1)) {
            return;
        }
        ensureDisplayPreview();
        if (this.pictureView.e() || !needsQualityUpgrade() || PictureLoader.supportsRegionDecoding(QuickApp.u.getCachedMetadata(this.currentUri))) {
            prefetchNeighbor();
        }
        requestQualityUpgrade();
    }

    private void ensureDisplayPreview() {
        if (this.displayRequest != null && !this.displayRequest.isActiveForUri(this.currentUri)) {
            this.displayRequest.cancel(false);
            this.displayRequest = null;
        }
        if (this.pictureView.getPictureType() == 0) {
            PictureLoader pictureLoader = QuickApp.u;
            com.alensw.b.h.j cachedPreview = pictureLoader.acquireCachedPicture(this.currentUri);
            if (cachedPreview != null) {
                displayDecodedPicture(cachedPreview, true);
                cachedPreview.m();
            } else if (this.displayRequest == null) {
                this.displayRequest = pictureLoader.requestPicture(this.currentUri, this.mediaKind, 1, this.b);
            }
        }
    }

    /** Use the indexed Rust prefetch path when it can handle the current album. */
    private void prefetchNeighbor() {
        int neighborIndex;
        int pictureType = this.pictureView.getPictureType();
        if (this.album != null) {
            if (pictureType == -1 || pictureType >= 1) {
                int currentIndex = this.album.quickpicCursor();
                boolean forward = this.lastTurnForward;
                if (RustLocalReader.prefetch(this, currentIndex, forward) || (neighborIndex = adjacentPageIndex(currentIndex, forward)) == this.album.quickpicCursor()) {
                    return;
                }
                Uri neighborUri = this.album.d(neighborIndex);
                if (this.neighborPreviewRequest != null && !this.neighborPreviewRequest.isActiveForUri(neighborUri)) {
                    this.neighborPreviewRequest.cancel(false);
                    this.neighborPreviewRequest = null;
                }
                PictureLoader pictureLoader = QuickApp.u;
                if (this.neighborPreviewRequest != null || pictureLoader.containsCachedPicture(neighborUri)) {
                    return;
                }
                this.neighborPreviewRequest = pictureLoader.requestPicture(neighborUri, this.album.f(neighborIndex), 1, this.b);
            }
        }
    }

    private boolean needsQualityUpgrade() {
        return AnimationFormats.needsDpUpgrade(this.delayFullDecode, this.pictureView.getPictureType(), this.pictureView.getMimeType());
    }

    private void requestQualityUpgrade() {
        if (this.qualityUpgradeRequest != null && !this.qualityUpgradeRequest.isActiveForUri(this.currentUri)) {
            this.qualityUpgradeRequest.cancel(false);
            this.qualityUpgradeRequest = null;
        }
        if (this.qualityUpgradeRequest == null && needsQualityUpgrade()) {
            this.qualityUpgradeRequest = QuickApp.u.requestPicture(this.currentUri, this.mediaKind, 3, this.b);
        }
    }

    private void updateDetailsText() {
        if (this.showPictureDetails) {
            this.detailsText.setText(this.pictureActions != null ? this.pictureActions.a('\n') : "");
        } else {
            this.detailsText.setText("");
        }
    }

     void synchronizeAlbumCursor() {
        if (this.album != null) {
            String path = this.currentUri.getPath();
            char detectedMediaKind = com.alensw.b.f.c.a(path);
            if (detectedMediaKind == 0) {
                detectedMediaKind = 'I';
            }
            this.mediaKind = detectedMediaKind;
            if (path != null && !this.album.b(this.album.quickpicCursor()).equals(path)) {
                this.album.quickpicCursor(this.album.a(path, this.mediaKind));
            }
            if (this.album.quickpicCursor() < 0) {
                this.album.quickpicCursor(0);
            } else if (this.album.quickpicCursor() >= this.album.j()) {
                this.album.quickpicCursor(this.album.j() - 1);
            }
        }
    }

    private void animateSlideshowTransition() {
        int animationType = this.slideshowAnimation;
        if (animationType == 6) {
            this.slideshowAnimationListener.onAnimationEnd(null);
            return;
        }
        if (animationType == 0) {
            if (this.shuffledAnimations == null) {
                this.shuffledAnimations = new ArrayList<>(5);
                for (int animationTypeIndex = 1; animationTypeIndex < 6; animationTypeIndex++) {
                    this.shuffledAnimations.add(Integer.valueOf(animationTypeIndex));
                }
                Collections.shuffle(this.shuffledAnimations);
            }
            int transitionCount = this.slideshowTransitionCount;
            this.slideshowTransitionCount = transitionCount + 1;
            int shuffleIndex = transitionCount % 5;
            if (shuffleIndex == 0) {
                Collections.shuffle(this.shuffledAnimations);
            }
            animationType = this.shuffledAnimations.get(shuffleIndex);
        }
        Animation incomingAnimation = createSlideshowAnimation(animationType, true);
        incomingAnimation.setAnimationListener(this.slideshowAnimationListener);
        Animation outgoingAnimation = createSlideshowAnimation(animationType, false);
        outgoingAnimation.setAnimationListener(null);
        this.pictureView.startAnimation(incomingAnimation);
        this.outgoingFrameOverlay.startAnimation(outgoingAnimation);
    }

    protected int adjacentPageIndex(int pageIndex, boolean forward) {
        int pageCount = this.album.j();
        if (!forward) {
            int previousIndex = pageIndex - 1;
            return previousIndex < 0 ? pageCount - 1 : previousIndex;
        }
        int nextIndex = pageIndex + 1;
        if (nextIndex >= pageCount) {
            return 0;
        }
        return nextIndex;
    }

    @Override
    public long animateTransition(boolean entering, RectF anchorBounds) {
        Animation transitionAnimation = this.C.a(entering, false, anchorBounds, (RectF) null);
        long duration = transitionAnimation.getDuration();
        if (duration > 0) {
            if (!entering) {
                transitionAnimation.setAnimationListener(new ViewerExitAnimationListener(this));
                Animation controlsAnimation = this.C.c(false);
                controlsAnimation.setDuration(duration / 2);
                controlsAnimation.setFillAfter(true);
                if (this.c != null && this.c.getVisibility() == 0) {
                    this.c.startAnimation(controlsAnimation);
                }
                if (this.playButton != null && this.playButton.getVisibility() == 0) {
                    this.playButton.startAnimation(controlsAnimation);
                }
            }
            this.pictureView.startAnimation(transitionAnimation);
        }
        return duration;
    }

    @Override
    @TargetApi(16)
    public void onResume() {
        super.onResume();
        this.C.g(true);
        this.C.h(true);
        SharedPreferences defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(this.C);
        this.pictureView.b(0, defaultSharedPreferences.getBoolean("auto_black_bkgnd", false) ? -16777216 : this.C.U);
        this.pictureView.setPattern(defaultSharedPreferences.getBoolean("bkgnd_pattern", false));
        int controlsMask = defaultSharedPreferences.getInt("show_controls", 2);
        this.showPictureDetails = (controlsMask & 1) != 0;
        this.detailsText.setVisibility(this.showPictureDetails ? 0 : 8);
        updateDetailsText();
        boolean showZoomControls = (controlsMask & 2) != 0;
        this.zoomInButton.setVisibility(showZoomControls ? 0 : 8);
        this.zoomOutButton.setVisibility(showZoomControls ? 0 : 8);
        this.requestedOrientation = com.alensw.b.l.b.a(defaultSharedPreferences.getString("screen_orientation", "-1"), -1);
        this.singleTapZoomEnabled = defaultSharedPreferences.getBoolean("single_tap_zoom", false);
        com.alensw.b.h.b.a = defaultSharedPreferences.getBoolean("force_true_color", false);
        QuickApp.u.previewDiskCacheEnabled = defaultSharedPreferences.getBoolean("cache_to_media_store", true);
        this.delayFullDecode = defaultSharedPreferences.getBoolean("delay_load", false);
        this.slideshowAnimation = com.alensw.b.l.b.a(defaultSharedPreferences.getString("slideshow_animation", "6"), 6);
        this.slideshowPanAndZoom = defaultSharedPreferences.getBoolean("pan_and_zoom", false);
        this.slideshowShuffle = defaultSharedPreferences.getBoolean("slideshow_shuffle", false);
        this.slideshowIntervalMillis = com.alensw.b.l.b.a(defaultSharedPreferences.getString("slideshow_interval", "3"), 3) * 1000;
        if (this.slideshowIntervalMillis < 1000) {
            this.slideshowIntervalMillis = 1000;
        }
        boolean startSlideshow = false;
        if (album != null) {
            startSlideshow = E.getBooleanExtra("QuickPic.slide_show", false);
            E.removeExtra("QuickPic.slide_show");
            boolean sortChanged = a(0);
            boolean reloadFolder = album.j() == 0 || album.m();
            if (reloadFolder || sortChanged) {
                QuickApp.o.a(album, true);
                QuickApp.w.c();
                a(album, new ViewerAlbumReadyTask(this, startSlideshow));
            } else if (startSlideshow) {
                toggleSlideshow();
            } else {
                synchronizeAlbumCursor();
            }
        }
        // A VIEW intent can open an image without an album.
        if (!startSlideshow) {
            boolean reusePicture = pictureView.getPictureType() >= 1 && currentUri.equals(pictureView.getPictureUri());
            if (reusePicture && hasFileTimestampChanged()) {
                cancelDecodeRequests();
                QuickApp.u.clearMemoryCaches();
                QuickApp.u.retainPicture((com.alensw.b.h.j) null);
                reusePicture = false;
            }
            if (reusePicture) {
                pictureView.f();
                b.sendEmptyMessage(3000);
            } else {
                com.alensw.b.h.j picture = requestPreview(currentUri, mediaKind, true);
                displayDecodedPicture(picture, true);
                if (picture != null) {
                    picture.m();
                }
                b.sendEmptyMessageDelayed(3000, com.alensw.ui.activity.ao.G ? 20L : C.b(true) + 50L);
            }
        }
        ReaderMode.resume(this);
    }

    @Override
    @TargetApi(16)
    public void onContentInsetsChanged(int left, int top, int right, int bottom) {
        super.onContentInsetsChanged(left, top, right, bottom);
        this.C.a(this.contentInsets);
        this.c.setPadding(this.contentInsets.left, 0, this.contentInsets.right, this.contentInsets.bottom);
        if (right <= left || bottom <= top || this.restoredTransform == null) {
            return;
        }
        this.pictureView.setTransValues(this.restoredTransform);
        this.restoredTransform = null;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent resultIntent) {
        Uri data;
        if (requestCode != 2 || resultCode != -1 || resultIntent == null || (data = resultIntent.getData()) == null) {
            return;
        }
        this.currentUri = data;
        this.mediaKind = 'I';
        synchronizeAlbumCursor();
    }

    @Override
    public void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        super.h(io.quickpic.eink.R.layout.viewer);
        this.currentUri = this.E.getData();
        if (savedState != null) {
            if (this.currentUri == null) {
                this.currentUri = (Uri) savedState.getParcelable("current_uri");
            }
            this.restoredTransform = savedState.getFloatArray("matrix_values");
        }
        String type = this.E.getType();
        this.mediaKind = (type == null || !type.startsWith("video/")) ? 'I' : 'V';
        this.album = QuickApp.o.a(this.C, this.currentUri);
        if (this.album == null && this.currentUri == null) {
            Toast.makeText(this.C, io.quickpic.eink.R.string.load_failed, 1).show();
            E();
            return;
        }
        if (this.album != null) {
            d(this.album.getPath());
            if (this.currentUri == null) {
                this.currentUri = this.album.d(this.album.quickpicCursor());
            }
            if (this.currentUri != Uri.EMPTY) {
                synchronizeAlbumCursor();
            }
        }
        this.c = (ViewGroup) f(io.quickpic.eink.R.id.bottom_bar);
        this.pictureView = (PictureView) f(io.quickpic.eink.R.id.image);
        this.pictureView.setListener(this.pictureGestures);
        this.pictureView.setOnFocusChangeListener(new ViewerFocusListener(this));
        this.outgoingFrameOverlay = (ImageView) f(io.quickpic.eink.R.id.showing);
        this.playButton = (ImageView) f(io.quickpic.eink.R.id.play);
        this.playButton.setOnClickListener(this.d);
        com.alensw.ui.activity.ao.a(this.playButton, this.playButtonDrawable, -855638017);
        com.alensw.ui.d.d.a(this.playButton);
        float displayDensity = F().getDisplayMetrics().density;
        this.detailsText = (TextView) this.c.findViewById(io.quickpic.eink.R.id.details);
        this.detailsText.setTextColor(-1);
        this.detailsText.setOnClickListener(this.d);
        this.detailsText.setShadowLayer(displayDensity / 2.0f, displayDensity / 4.0f, displayDensity / 4.0f, -16777216);
        this.stereoButton = (ImageView) this.c.findViewById(io.quickpic.eink.R.id.show3d);
        this.stereoButton.setOnClickListener(this.d);
        com.alensw.ui.activity.ao.a(this.stereoButton, new com.alensw.ui.d.f("3D"));
        this.zoomInButton = (ImageView) this.c.findViewById(io.quickpic.eink.R.id.zoomin);
        this.zoomOutButton = (ImageView) this.c.findViewById(io.quickpic.eink.R.id.zoomout);
        this.zoomInButton.setOnClickListener(this.d);
        this.zoomOutButton.setOnClickListener(this.d);
        com.alensw.ui.activity.ao.a(this.zoomInButton, new com.alensw.ui.d.h(true));
        com.alensw.ui.activity.ao.a(this.zoomOutButton, new com.alensw.ui.d.h(false));
    }

    protected void receiveDecodedPicture(com.alensw.b.h.j decodedPicture) {
        if (decodedPicture.a(this.currentUri)) {
            displayDecodedPicture(decodedPicture, false);
        } else if (this.album != null) {
            if (decodedPicture.a(this.retainedNeighborPreview != null ? this.retainedNeighborPreview.i : this.album.d(adjacentPageIndex(this.album.quickpicCursor(), this.lastTurnForward)))) {
                if (this.retainedNeighborPreview != null && this.retainedNeighborPreview.d < decodedPicture.d) {
                    this.retainedNeighborPreview.m();
                    this.retainedNeighborPreview = null;
                }
                if (this.retainedNeighborPreview == null) {
                    this.retainedNeighborPreview = decodedPicture.c();
                    this.pictureView.invalidate();
                }
            }
        }
        if (this.b.hasMessages(3000)) {
            return;
        }
        this.b.sendEmptyMessageDelayed(3000, 20L);
    }

    /** Offers the frame to ReaderMode before updating PictureView, current-URI metadata, controls and available actions. */
    protected void displayDecodedPicture(com.alensw.b.h.j decodedPicture, boolean resetTransform) {
        PageIndicator.update(this.pictureView, this);
        if (ReaderMode.beforeDisplay(this, decodedPicture)) {
            return;
        }
        if (decodedPicture != null && decodedPicture.k() && this.album == null && decodedPicture.a(this.currentUri)) {
            String type = this.E.getType();
            if (type == null || type.length() == 0) {
                type = "image/*";
            }
            com.alensw.ui.activity.a.b(this.C, this.currentUri, type);
            decodedPicture.m();
            E();
            return;
        }
        this.pictureView.a(decodedPicture, resetTransform);
        PageIndicator.update(this.pictureView, this);
        this.pictureView.f();
        if (this.previousDisplayedUri.equals(this.currentUri)) {
            this.upgradeOnZoomPending = resetTransform;
            return;
        }
        this.E.setData(this.currentUri);
        String lastPathSegment = isFileUri() ? this.currentUri.getLastPathSegment() : this.currentUri.toString();
        b((CharSequence) com.alensw.b.l.b.c(lastPathSegment));
        if (this.requestedOrientation == -2) {
            int pictureWidth = this.pictureView.getPictureWidth();
            int pictureHeight = this.pictureView.getPictureHeight();
            if (pictureWidth > 0 && pictureHeight > 0) {
                this.C.setRequestedOrientation(pictureWidth > pictureHeight ? 0 : 1);
            }
        }
        this.pictureActions = new df(this.C, this.currentUri, this.mediaKind, this.mediaKind == 'I' ? this.pictureView.getMimeType() : null, QuickApp.u.getCachedMetadata(this.currentUri));
        this.hasPlaybackAction = this.mediaKind == 'V' || (QuickApp.c && this.pictureActions.b());
        if (this.hasPlaybackAction) {
            this.playButtonDrawable.a(this.mediaKind == 'V' ? 0 : 4);
        }
        setPlayButtonVisible(this.hasPlaybackAction);
        updateDetailsText();
        this.stereoButton.setVisibility(com.alensw.b.h.j.b(lastPathSegment) ? 0 : 8);
        this.upgradeOnZoomPending = true;
        a(this.C, decodedPicture, "local");
    }

    @Override
    public boolean onMenuOpened(int featureId, Menu menu) {
        this.C.a(true);
        return super.onMenuOpened(featureId, menu);
    }

    @Override
    public boolean onKeyEvent(KeyEvent keyEvent, boolean keyDown) {
        stopSlideshowIfRunning();
        return false;
    }

    @Override
    @TargetApi(11)
    public boolean onCreateOptionsMenu(Menu menu) {
        com.alensw.b.g.b.a(this.C, io.quickpic.eink.R.menu.picture, menu);
        if (this.album != null) {
            a(menu, io.quickpic.eink.R.id.slideshow, 1);
            a(menu, io.quickpic.eink.R.id.share, 2);
            a(menu, io.quickpic.eink.R.id.delete, 2);
            a(menu, io.quickpic.eink.R.id.rotate, 1);
        } else {
            menu.removeItem(io.quickpic.eink.R.id.slideshow);
            menu.removeItem(io.quickpic.eink.R.id.share);
            menu.removeItem(io.quickpic.eink.R.id.delete);
            menu.removeItem(io.quickpic.eink.R.id.rotate);
            menu.removeItem(io.quickpic.eink.R.id.edit);
            menu.removeItem(io.quickpic.eink.R.id.rename);
            menu.removeItem(io.quickpic.eink.R.id.move_to);
            menu.removeItem(io.quickpic.eink.R.id.copy_to);
        }
        ViewerControls.configure(this.C, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem menuItem) {
        if (menuItem.getItemId() == 0x00f0a010) {
            ViewerControls.showDialog(this.C, this);
            return true;
        }
        int itemId = menuItem.getItemId();
        View actionView = this.C.c(itemId);
        String mimeType = currentMimeType();
        switch (itemId) {
            case android.R.id.edit:
            case io.quickpic.eink.R.id.rename:
                if (this.album == null) {
                    return true;
                }
                if (a && d()) {
                    return true;
                }
                renameCurrentPicture();
                return true;
            case android.R.id.home:
            case io.quickpic.eink.R.id.home:
                if (this.album != null && this.C.d() == 1) {
                    this.C.c(this);
                    this.C.a(ThumbnailGridController.class, new Intent((String) null, this.currentUri), (Bundle) null);
                    return true;
                }
                break;
            case io.quickpic.eink.R.id.share:
                if (this.pictureActions == null) {
                    return true;
                }
                this.pictureActions.a(actionView);
                return true;
            case io.quickpic.eink.R.id.play:
                if (this.mediaKind == 'V') {
                    com.alensw.ui.activity.a.a(this.C, this.currentUri, mimeType);
                    return true;
                }
                if (this.pictureActions == null || !this.pictureActions.b()) {
                    return true;
                }
                com.alensw.ui.activity.a.a(this.C, this.currentUri);
                return true;
            case io.quickpic.eink.R.id.details:
                if (this.pictureActions == null) {
                    return true;
                }
                this.pictureActions.a(this.album != null ? Integer.toString(this.album.quickpicCursor() + 1) + "/" + this.album.j() : g(io.quickpic.eink.R.string.details), new ViewerGpsCoordinatesCallback(this, this.album != null ? this.album.e(this.album.quickpicCursor()) : null));
                return true;
            case io.quickpic.eink.R.id.show3d:
                com.alensw.ui.activity.a.b(this.C, this.currentUri, "image/jpeg");
                return true;
            case io.quickpic.eink.R.id.zoomout:
            case io.quickpic.eink.R.id.zoomin:
                this.pictureGestures.onScaleChanged(this.pictureView.d(itemId == io.quickpic.eink.R.id.zoomin), true);
                com.alensw.b.f.a.a(this.C, com.alensw.b.f.b.c);
                return true;
            case io.quickpic.eink.R.id.delete:
                com.alensw.ui.activity.a.a(this.C, 1, actionView, new ViewerDeleteConfirmedTask(this));
                return true;
            case io.quickpic.eink.R.id.move_to:
                if (a && d()) {
                    return true;
                }
                // Fall through after checking the password for a move.
            case io.quickpic.eink.R.id.copy_to:
                if (album == null) {
                    return true;
                }
                HashSet<com.alensw.a.d> selection = new HashSet<>(1);
                com.alensw.a.d record = album.e(album.quickpicCursor());
                if (record == null) {
                    return true;
                }
                selection.add(record);
                a(selection, itemId == io.quickpic.eink.R.id.copy_to, new ViewerMoveCopyCallback(this));
                return true;
            case io.quickpic.eink.R.id.slideshow:
                if (this.album == null) {
                    return true;
                }
                if (!this.slideshowShuffle && !ReaderMode.enabled(this.C)) {
                    this.album.quickpicCursor(adjacentPageIndex(this.album.quickpicCursor(), true));
                }
                toggleSlideshow();
                this.C.a(!isSlideshowRunning());
                return true;
            case io.quickpic.eink.R.id.settings:
                com.alensw.ui.activity.a.a(this.C, new Intent(this.C, (Class<?>) MainPreference.class));
                return true;
            case io.quickpic.eink.R.id.rotate:
                com.alensw.ui.activity.a.c(this.C, actionView);
                return true;
            case io.quickpic.eink.R.id.edit:
            case io.quickpic.eink.R.id.set_as:
                if (this.pictureActions == null) {
                    return true;
                }
                Bundle editExtras = new Bundle();
                com.alensw.b.h.j fullPicture = this.pictureView.getFullPicture();
                if (fullPicture != null) {
                    if (fullPicture.d != 2 || fullPicture.g() * fullPicture.h() <= 3145728) {
                        QuickApp.u.retainPicture(fullPicture);
                    }
                    fullPicture.m();
                }
                if (itemId == io.quickpic.eink.R.id.edit) {
                    this.pictureActions.a(actionView, editExtras);
                    return true;
                }
                this.pictureActions.b(actionView, editExtras);
                return true;
            case io.quickpic.eink.R.id.show_in_map:
                if (this.pictureActions == null) {
                    return true;
                }
                this.pictureActions.b(actionView);
                return true;
            case io.quickpic.eink.R.id.rotate_left:
                rotatePicture(-90);
                return true;
            case io.quickpic.eink.R.id.rotate_right:
                rotatePicture(90);
                return true;
            case io.quickpic.eink.R.id.rotate_180:
                rotatePicture(180);
                return true;
            default:
                break;
        }
        return super.onOptionsItemSelected(menuItem);
    }

    @Override
    public boolean onTouchEvent(MotionEvent motionEvent) {
        switch (motionEvent.getAction() & 255) {
            case 0:
                stopSlideshowIfRunning();
                break;
            case 1:
                if (!this.C.a(motionEvent.getX(), motionEvent.getY())) {
                    this.C.f(3000);
                    break;
                } else {
                    this.C.u();
                    break;
                }
        }
        return false;
    }

    @Override
    public void onPause() {
        RustOrdinaryReader.close(this);
        ReaderMode.cancel(this);
        releaseReaderSlide();
        super.onPause();
        stopSlideshowIfRunning();
        cancelDecodeRequests();
        if (this.I) {
            this.pictureView.a(0, false);
        }
        this.pictureView.g();
        if (this.retainedNeighborPreview != null) {
            this.retainedNeighborPreview.m();
            this.retainedNeighborPreview = null;
        }
        if (!this.I) {
            hasFileTimestampChanged();
        }
        this.E.setData(this.currentUri);
    }

    protected void rotatePicture(int rotationDegrees) {
        String path;
        int updatedOrientation;
        if (this.mediaKind == 'I') {
            if (this.album != null && (updatedOrientation = com.alensw.b.l.b.a((path = this.currentUri.getPath()), this.pictureView.getPictureRotation() + rotationDegrees, true)) != -1) {
                com.alensw.a.d record = this.album.e(this.album.quickpicCursor());
                if (record != null) {
                    QuickApp.w.c(record);
                }
                QuickApp.o.a(this.album, this.album.quickpicCursor() < 4);
                QuickApp.u.invalidatePicture(this.currentUri, false);
                QuickApp.s.a(path, updatedOrientation);
                QuickApp.r.invalidatePath(path);
            }
            this.pictureView.b(rotationDegrees);
        }
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        if (this.currentUri == null || this.currentUri == Uri.EMPTY) {
            outState.remove("current_uri");
            outState.remove("matrix_values");
        } else {
            outState.putParcelable("current_uri", this.currentUri);
            outState.putFloatArray("matrix_values", this.pictureView.getTransValues());
        }
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        boolean imageActionsEnabled = this.mediaKind == 'I';
        a(menu, io.quickpic.eink.R.id.edit, imageActionsEnabled);
        a(menu, io.quickpic.eink.R.id.set_as, imageActionsEnabled);
        a(menu, io.quickpic.eink.R.id.show_in_map, imageActionsEnabled);
        return true;
    }

    @Override
    protected String getAnalyticsScreenName() {
        return "Picture";
    }

    // Rust reader and neighbor-prefetch contracts.
    @Override
    public void cancelLocalPrefetch() {
        com.alensw.a.PictureRequest prefetchRequest = this.neighborPreviewRequest;
        if (prefetchRequest != null) {
            prefetchRequest.cancel(false);
            this.neighborPreviewRequest = null;
        }
    }

    @Override
    public Future<?> decodeLocal(Uri uri, Handler handler) {
        return QuickApp.u.requestPicture(uri, 'I', 5, handler);
    }

    @Override
    public void onOptionsMenuClosed(Menu menu) {
        if (this.C.a()) {
            this.C.f(3000);
        }
        super.onOptionsMenuClosed(menu);
    }

    @Override
    public void onDestroy() {
        RustOrdinaryReader.close(this);
        ReaderMode.cancel(this);
        releaseReaderSlide();
        super.onDestroy();
        QuickApp.u.clearMemoryCaches();
        QuickApp.u.retainPicture((com.alensw.b.h.j) null);
    }

    @Override
    public boolean handleMessage(Message message) {
        switch (message.what) {
            case 30:
                if (message.obj instanceof com.alensw.b.h.j) {
                    com.alensw.b.h.j decodedPicture = (com.alensw.b.h.j) message.obj;
                    if (this.H == 2) {
                        if (isSlideshowRunning()) {
                            receiveSlideshowFrame(decodedPicture);
                        } else {
                            receiveDecodedPicture(decodedPicture);
                        }
                    }
                    decodedPicture.m();
                    break;
                }
                break;
            case 3000:
                if (this.H != 2) {
                    this.b.removeMessages(3000);
                    break;
                } else {
                    schedulePictureLoads();
                    break;
                }
        }
        return true;
    }

    @Override
    protected Uri[] getSelectionUris() {
        return new Uri[]{this.currentUri};
    }

    protected boolean hasFileTimestampChanged() {
        if (!isFileUri()) {
            return false;
        }
        String path = this.currentUri.getPath();
        int fileTimestamp = path != null ? JniUtils.fuGetFileTime(path) : 0;
        if (this.observedFileTimestamp == fileTimestamp) {
            return false;
        }
        this.observedFileTimestamp = fileTimestamp;
        return true;
    }

    @Override
    public com.alensw.a.e localFolder() {
        return this.album;
    }

    @Override
    public boolean localPrefetchCached(Uri uri) {
        return QuickApp.u.containsCachedPicture(uri);
    }

    @Override
    public int localPrefetchSlot(Uri uri) {
        com.alensw.a.PictureRequest prefetchRequest = this.neighborPreviewRequest;
        if (prefetchRequest != null) {
            return prefetchRequest.isActiveForUri(uri) ? 1 : 2;
        }
        return 0;
    }

    protected boolean isFileUri() {
        return com.alensw.b.c.f.a(this.currentUri);
    }

    protected String currentMimeType() {
        String mimeType = this.mediaKind == 'I' ? this.pictureView.getMimeType() : null;
        return mimeType == null ? this.album != null ? this.album.g(this.album.quickpicCursor()) : this.E.getType() : mimeType;
    }

    protected void deleteCurrentPicture() {
        if (this.album != null) {
            cancelDecodeRequests();
            String path = this.currentUri.getPath();
            if (!com.alensw.b.l.b.i(path)) {
                a(path);
                return;
            }
            QuickApp.s.a(path, this.mediaKind, false);
            QuickApp.o.a(this.album, this.album.quickpicCursor() < 4);
            QuickApp.u.invalidatePicture(this.currentUri, true);
            QuickApp.r.invalidatePath(path);
            removeCurrentRecordAndNavigate();
        }
    }

    public boolean onKeyDown(int keyCode, KeyEvent event) {
        Log.d("QuickPic-KeyDebug", "onKeyDown keyCode=" + keyCode);
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_PAGE_UP
                || keyCode == KeyEvent.KEYCODE_DPAD_UP) {
            if (pictureGestures != null) {
                pictureGestures.turnPage(-1);
                return true;
            }
        } else if ((keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_PAGE_DOWN
                || keyCode == KeyEvent.KEYCODE_DPAD_DOWN) && pictureGestures != null) {
            pictureGestures.turnPage(1);
            return true;
        }
        // Neither controller superclass defines onKeyDown. The stock View handles its own keys.
        return false;
    }

    protected void renameCurrentPicture() {
        a(this.album, this.album.quickpicCursor(), new ViewerRenameCallback(this));
    }

    @Override
    public Object prefetchItem(int pageIndex) {
        return readerUri(pageIndex);
    }

    @Override
    public Uri prefetchUri(Object prefetchEntry) {
        return (Uri) prefetchEntry;
    }

    @Override
    public boolean readerActive() {
        return this.H == 2;
    }

    @Override
    public void readerCancelLegacy() {
        cancelDecodeRequests();
        releaseReaderSlide();
    }
    /** Publish the decoded frame to the local reader and synchronize its current page index. */
    @Override
    public void readerCommit(Object decodedFrame, int pageIndex) {
        com.alensw.a.e currentAlbum;
        if (pageIndex >= 0 && (currentAlbum = this.album) != null) {
            this.currentUri = currentAlbum.d(pageIndex);
            this.mediaKind = currentAlbum.f(pageIndex);
            currentAlbum.quickpicCursor(pageIndex);
        }
        com.alensw.b.h.j neighborPreview = this.retainedNeighborPreview;
        if (neighborPreview != null) {
            neighborPreview.m();
            this.retainedNeighborPreview = null;
        }
        displayDecodedPicture((com.alensw.b.h.j) decodedFrame, true);
    }

    @Override
    public Context readerContext() {
        return this.C;
    }

    @Override
    public int readerCount() {
        com.alensw.a.e currentAlbum = this.album;
        if (currentAlbum != null) {
            return currentAlbum.j();
        }
        return 0;
    }

    @Override
    public Object readerFolderIdentity() {
        return this.album;
    }

    @Override
    public boolean readerImage(int pageIndex) {
        com.alensw.a.e currentAlbum;
        return ((pageIndex < 0 || (currentAlbum = this.album) == null) ? this.mediaKind : currentAlbum.f(pageIndex)) == 'I';
    }

    @Override
    public int readerIndex() {
        com.alensw.a.e currentAlbum = this.album;
        if (currentAlbum != null) {
            return currentAlbum.quickpicCursor();
        }
        return -1;
    }

    @Override
    public Future<?> readerLoad(int pageIndex, Handler handler) {
        com.alensw.a.e currentAlbum;
        Uri targetUri = this.currentUri;
        char targetMediaKind = this.mediaKind;
        if (pageIndex >= 0 && (currentAlbum = this.album) != null) {
            targetUri = currentAlbum.d(pageIndex);
            targetMediaKind = currentAlbum.f(pageIndex);
        }
        return QuickApp.u.requestPicture(targetUri, targetMediaKind, 5, handler);
    }

    @Override
    public boolean readerSlideReady() {
        return this.retainedReaderSlide != null;
    }

    @Override
    public boolean readerSlideshow() {
        return isSlideshowRunning();
    }

    @Override
    public void readerStopSlideshow() {
        if (isSlideshowRunning()) {
            toggleSlideshow();
        }
    }

    @Override
    public Uri readerUri(int pageIndex) {
        com.alensw.a.e currentAlbum;
        return (pageIndex < 0 || (currentAlbum = this.album) == null) ? this.currentUri : currentAlbum.d(pageIndex);
    }

    public void rustReaderDisplay(Object decodedFrame) {
        displayDecodedPicture((com.alensw.b.h.j) decodedFrame, true);
    }

    public void submitLocalPrefetch(Uri uri, int pageIndex) {
        this.neighborPreviewRequest = QuickApp.u.requestPicture(uri, this.album.f(pageIndex), 1, this.b);
    }

    @Override
    public void submitPrefetchItem(Object prefetchEntry, int pageIndex) {
        submitLocalPrefetch((Uri) prefetchEntry, pageIndex);
    }
}
