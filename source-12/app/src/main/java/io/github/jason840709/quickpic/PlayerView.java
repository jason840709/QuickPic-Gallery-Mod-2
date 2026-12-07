package io.github.jason840709.quickpic;

import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.SeekBar;
import android.widget.VideoView;

import java.util.HashMap;
import java.util.Map;

/** Player surface and controls. Android retains layout and MediaPlayer event dispatch. */
class PlayerView extends FrameLayout {
    static final int NO_DRAG = 0, SCRUB = 1, VOLUME = 2;
    private static final int FIT = 0, FILL = 1, NATIVE_SIZE = 2;

    final int edgeInset;
    final VideoView video;
    final GestureDetector detector;
    int dragMode;
    SeekBar timeline;
    SeekBar volume;
    SeekBar.OnSeekBarChangeListener controls;

    private int videoWidth;
    private int videoHeight;
    private int resumePosition;
    private boolean suspended;
    private int sizeMode = FIT;
    private float scale = 1f;
    private final float[] scales = new float[3];

    public PlayerView(Context context) {
        this(context, null);
    }

    public PlayerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        edgeInset = (int) (16f * getResources().getDisplayMetrics().density);
        detector = new GestureDetector(context, new ax(this), new Handler());
        video = new VideoView(context);
        int match = ViewGroup.LayoutParams.MATCH_PARENT;
        addView(video, new LayoutParams(match, match, Gravity.CENTER));
    }

    public final VideoView a() {
        return video;
    }

    /** Android browser VIEW intents may supply per-request HTTP headers. */
    public void a(Intent intent, int position) {
        try {
            Uri uri = intent.getData();
            Bundle extras = intent.getBundleExtra("com.android.browser.headers");
            if (extras == null) {
                video.setVideoURI(uri);
            } else {
                try {
                    Map<String, String> headers = new HashMap<>(extras.size());
                    for (String name : extras.keySet()) headers.put(name, extras.getString(name));
                    video.setVideoURI(uri, headers);
                } catch (Throwable unsupportedHeaders) {
                    video.setVideoURI(uri);
                }
            }
            if (position != 0) video.seekTo(position);
            video.requestFocus();
            video.start();
        } catch (Throwable mediaUnavailable) {
            // VideoView reports asynchronous decoder failures to the Activity's listener.
        }
    }

    public void a(MediaPlayer.OnPreparedListener listener) {
        video.setOnPreparedListener(new ay(this, listener));
    }

    public void a(SeekBar timeline, SeekBar volume, SeekBar.OnSeekBarChangeListener listener) {
        this.timeline = timeline;
        this.volume = volume;
        controls = listener;
    }

    public void b() {
        try {
            video.stopPlayback();
        } catch (Throwable unavailable) { /* The surface can already have been released. */ }
    }

    public void c() {
        try {
            suspended = true;
            resumePosition = video.getCurrentPosition();
            video.suspend();
        } catch (Throwable unavailable) { /* The decoder can be released before onPause. */ }
    }

    public void d() {
        if (!suspended) return;
        try {
            video.seekTo(resumePosition);
            video.resume();
        } catch (Throwable unavailable) { /* Surface recreation may still be pending. */ }
    }

    public float[] e() {
        float horizontal = videoWidth > 0 ? (float) getWidth() / videoWidth : 1f;
        float vertical = videoHeight > 0 ? (float) getHeight() / videoHeight : 1f;
        scales[FIT] = Math.min(horizontal, vertical);
        scales[FILL] = Math.max(horizontal, vertical);
        scales[NATIVE_SIZE] = 1f;
        return scales;
    }

    void setVideoDimensions(int width, int height) {
        videoWidth = width;
        videoHeight = height;
        setVideoScale(e()[sizeMode]);
    }

    void setVideoScale(float value) {
        scale = value;
        requestLayout();
    }

    void cycleSizeMode() {
        e();
        float target = scale;
        for (int attempt = 0; attempt < scales.length; attempt++) {
            sizeMode = (sizeMode + 1) % scales.length;
            target = scales[sizeMode];
            if (Math.abs(target - scale) > 0.05f) break;
        }
        if (target != scale) {
            new az(this, video, new com.alensw.ui.view.cc(), scale, target - scale, target)
                    .a(QuickApp.i, true);
        }
    }

    @Override protected boolean fitSystemWindows(Rect insets) {
        boolean consumed = super.fitSystemWindows(insets);
        ((PlayerActivity) getContext()).a(insets);
        return consumed;
    }

    @Override public void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        if (width > 0 && height > 0 && videoWidth > 0 && videoHeight > 0) {
            sizeMode = FIT;
            setVideoScale(e()[FIT]);
        }
    }

    @Override public void onLayout(boolean changed, int left, int top, int right, int bottom) {
        if (sizeMode == FIT && scale == scales[FIT]) {
            super.onLayout(changed, left, top, right, bottom);
            return;
        }
        int width = right - left;
        int height = bottom - top;
        if (width > 0 && height > 0 && videoWidth > 0 && videoHeight > 0) {
            int scaledWidth = Math.round(videoWidth * scale);
            int scaledHeight = Math.round(videoHeight * scale);
            left += (width - scaledWidth) / 2;
            top += (height - scaledHeight) / 2;
            right = left + scaledWidth;
            bottom = top + scaledHeight;
        }
        video.layout(left, top, right, bottom);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            if (dragMode != NO_DRAG && controls != null) {
                SeekBar bar = dragMode == SCRUB ? timeline : volume;
                dragMode = NO_DRAG;
                controls.onStopTrackingTouch(bar);
            } else {
                ((PlayerActivity) getContext()).f(3000);
            }
        }
        return detector.onTouchEvent(event);
    }
}
