package io.github.jason840709.quickpic;

import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Message;
import android.preference.PreferenceManager;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;

import com.alensw.b.l.b;


/** Android MediaPlayer host. Keeps playback, surface, input, resume position and release tied to the Activity lifecycle. */
public class PlayerActivity extends com.alensw.ui.activity.p {
    private static final int CONTROL_COLOR = 0xccffffff;
    private static final String POSITION = "cur_pos";
    private static final int TICK = 100;
    static final int FOLLOW_VIDEO = -2;

    private final al layoutListener = new al(this);
    private final am dragListener = new am(this);
    final com.alensw.b.c.d bookmarks = new com.alensw.b.c.d(16);
    final com.alensw.ui.d.b batteryShape = new com.alensw.ui.d.b();
    private final Rect systemInsets = new Rect();
    private final Rect contentInsets = new Rect();

    ViewGroup volumePanel;
    private ImageView volumeIcon;
    VolumeBar volumeBar;
    SeekBar timeline;
    TextView clock;
    private TextView durationLabel;
    private ViewGroup transport;
    private ImageView playButton;
    ImageView replay;
    private PlayerView surface;
    VideoView video;
    MediaPlayer media;
    MediaPlayer.TrackInfo[] tracks;
    int audioTracks;
    int orientation;
    MenuItem batteryItem;
    AudioManager audio;
    boolean completed;
    boolean finishOnCompletion;
    boolean scrubbing;
    boolean showRemaining;
    private BroadcastReceiver batteryReceiver;
    private boolean windowFocused = true;
    private int lastDuration;
    private Drawable volumeOn, volumeOff;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        super.setContentView(io.quickpic.eink.R.layout.player);
        Intent source = getIntent();
        Uri uri = source.getData();
        if (uri == null) {
            finish();
            return;
        }

        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        if (!e(QuickApp.d || prefs.getBoolean("auto_hide_navigate_bar", false))) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        }
        setTitle(io.quickpic.eink.R.string.loading);
        i(true);
        I.getViewTreeObserver().addOnGlobalLayoutListener(layoutListener);
        orientation = source.getIntExtra("android.intent.extra.screenOrientation",
                b.a(prefs.getString("screen_orientation", "-1"), -1));
        if (orientation != FOLLOW_VIDEO) a(orientation);
        finishOnCompletion = source.getBooleanExtra("android.intent.extra.finishOnCompletion", true);

        bindControls();
        surface = (PlayerView) I.findViewById(io.quickpic.eink.R.id.player);
        surface.a(timeline, volumeBar, dragListener);
        surface.a(new ao(this, uri));
        video = surface.a();
        video.setOnCompletionListener(new ar(this));
        video.setOnErrorListener(new as(this, uri));
        if (!H) {
            batteryReceiver = new at(this);
            registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        }
        updatePlayButton();
        bookmarks.a(b.b(this, "video_bookmark"));
        int position = state != null && state.containsKey(POSITION)
                ? state.getInt(POSITION) : bookmarkPosition(uri);
        surface.a(source, position);
    }
    /** Connect the Android progress, transport and toolbar controls to the existing player state. */
    private void bindControls() {
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        volumePanel = (ViewGroup) I.findViewById(io.quickpic.eink.R.id.volume_bar);
        volumeIcon = (ImageView) volumePanel.findViewById(io.quickpic.eink.R.id.vol_icon);
        volumeBar = (VolumeBar) volumePanel.findViewById(io.quickpic.eink.R.id.volume);
        volumeBar.setMax(audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        volumeBar.setProgress(audio.getStreamVolume(AudioManager.STREAM_MUSIC));

        transport = (ViewGroup) I.findViewById(io.quickpic.eink.R.id.play_bar);
        playButton = transportButton(io.quickpic.eink.R.id.play);
        a(transportButton(io.quickpic.eink.R.id.rewind), new com.alensw.ui.d.g(3), CONTROL_COLOR);
        a(transportButton(io.quickpic.eink.R.id.forward), new com.alensw.ui.d.g(2), CONTROL_COLOR);
        replay = (ImageView) transport.findViewById(io.quickpic.eink.R.id.replay);
        timeline = (SeekBar) L.findViewById(io.quickpic.eink.R.id.seek);
        timeline.setMax(QuickApp.f);
        timeline.setProgress(0);
        timeline.setOnSeekBarChangeListener(dragListener);
        durationLabel = timeLabel(io.quickpic.eink.R.id.duration);
        clock = timeLabel(io.quickpic.eink.R.id.time);
        clock.setOnClickListener(new an(this));
    }

    private ImageView transportButton(int id) {
        ImageView button = (ImageView) transport.findViewById(id);
        button.setOnClickListener(Z);
        com.alensw.ui.d.d.a(button);
        return button;
    }

    private TextView timeLabel(int id) {
        TextView label = (TextView) L.findViewById(id);
        float density = getResources().getDisplayMetrics().density;
        label.setTextColor(CONTROL_COLOR);
        label.setShadowLayer(density / 2, density / 4, density / 4, Color.BLACK);
        return label;
    }
    /** Resolve the saved resume offset for an eligible local media URI. */
    private int bookmarkPosition(Uri uri) {
        Integer saved = (Integer) bookmarks.b(uri.toString());
        if (saved == null || saved <= 0) return 0;
        int size = getResources().getDimensionPixelSize(io.quickpic.eink.R.dimen.menu_icon_size);
        replay.setImageDrawable(com.b.a.b.a(getResources(), io.quickpic.eink.R.raw.ic_menu_retry, CONTROL_COLOR, size));
        replay.setVisibility(View.VISIBLE);
        replay.setOnClickListener(new au(this));
        return saved;
    }

    public void a(Rect insets) {
        if (!systemInsets.equals(insets)) {
            systemInsets.set(insets);
            applyInsets();
        }
    }

    View contentRoot() {
        return I;
    }

    void applyInsets() {
        a(systemInsets, contentInsets);
        L.setPadding(contentInsets.left, 0, contentInsets.right, contentInsets.bottom);
    }

    @Override public void a(boolean visible) {
        super.a(visible);
        if (volumePanel == null || transport == null) return;
        int visibility = visible ? View.VISIBLE : View.INVISIBLE;
        if (!visible && volumePanel.getVisibility() != visibility) {
            if (!G) volumePanel.setVisibility(View.GONE);
            volumePanel.setVisibility(visibility);
            volumePanel.startAnimation(c(false));
        }
        if (transport.getVisibility() != visibility) {
            transport.setVisibility(visibility);
            transport.startAnimation(c(visible));
        }
        if (visible) tick();
    }

    @Override public boolean a() {
        return super.a() || (volumePanel != null && volumePanel.getVisibility() == View.VISIBLE);
    }

    int updateProgress(boolean updateClock) {
        int duration = video.getDuration();
        if (duration != lastDuration) {
            lastDuration = duration;
            durationLabel.setText(b.a((long) duration));
        }
        long steps = timeline.getMax();
        int position = video.getCurrentPosition();
        if (duration > 0 && !scrubbing) timeline.setProgress((int) (position * steps / duration));
        timeline.setSecondaryProgress((int) (steps * video.getBufferPercentage() / 100));
        if (updateClock && !scrubbing) {
            boolean remaining = showRemaining && duration > 0;
            if (remaining) position = duration - position;
            clock.setText((remaining ? "-" : "") + b.a((long) position));
        }
        return position;
    }

    void updatePlayButton() {
        a(playButton, new com.alensw.ui.d.g(video.isPlaying() ? 1 : 0), CONTROL_COLOR);
    }

    void hideReplay() {
        if (replay.getVisibility() == View.VISIBLE) {
            replay.setVisibility(View.GONE);
            replay.startAnimation(c(false));
        }
    }

    void updateVolumeIcon() {
        boolean audible = volumeBar.getProgress() > 0;
        Drawable icon = audible ? volumeOn : volumeOff;
        if (icon == null) {
            icon = b.a(getResources(), audible ? "ic_volume_small" : "ic_volume_off_small");
            if (icon == null) icon = new ColorDrawable(Color.TRANSPARENT);
            if (audible) volumeOn = icon;
            else volumeOff = icon;
        }
        if (volumeIcon.getDrawable() != icon) volumeIcon.setImageDrawable(icon);
    }

    void beginScrub() {
        scrubbing = true;
        u();
        L.setVisibility(View.VISIBLE);
        A.removeMessages(TICK);
    }

    void tick() {
        A.sendEmptyMessage(TICK);
    }

    void postPreparedControls(ao prepared) {
        A.post(new ap(prepared));
        A.postDelayed(new aq(prepared), replay.getVisibility() == View.VISIBLE ? 5000 : 0);
        tick();
    }

    @Override public boolean handleMessage(Message msg) {
        if (msg.what == TICK && video != null) {
            int position = updateProgress(L.getVisibility() == View.VISIBLE);
            A.sendEmptyMessageDelayed(TICK, 1000 - position % 1000);
        }
        return true;
    }

    @Override public boolean onCreateOptionsMenu(Menu menu) {
        com.alensw.b.g.b.a(this, io.quickpic.eink.R.menu.player, menu);
        boolean multipleTracks = tracks != null && audioTracks > 1;
        MenuItem tracksItem = menu.findItem(io.quickpic.eink.R.id.tracks);
        a(tracksItem, multipleTracks);
        if (multipleTracks) {
            android.support.a.a.m icon = new android.support.a.a.m(this);
            icon.a(X);
            tracksItem.setIcon(icon);
        }
        a(menu, io.quickpic.eink.R.id.share, MenuItem.SHOW_AS_ACTION_ALWAYS);
        a(menu.findItem(io.quickpic.eink.R.id.rotation), MenuItem.SHOW_AS_ACTION_ALWAYS);
        batteryItem = menu.findItem(io.quickpic.eink.R.id.battery);
        if (H) {
            a(batteryItem, false);
        } else if (batteryItem != null) {
            int size = getResources().getDimensionPixelSize(io.quickpic.eink.R.dimen.menu_icon_size);
            batteryItem.setIcon(com.alensw.ui.d.d.a(batteryShape, size, size, X));
            a(batteryItem, MenuItem.SHOW_AS_ACTION_ALWAYS);
        }
        return true;
    }

    @Override public boolean onKeyDown(int key, KeyEvent event) {
        if (audio == null || (key != KeyEvent.KEYCODE_VOLUME_DOWN && key != KeyEvent.KEYCODE_VOLUME_UP)) {
            return super.onKeyDown(key, event);
        }
        audio.adjustVolume(key == KeyEvent.KEYCODE_VOLUME_DOWN
                ? AudioManager.ADJUST_LOWER : AudioManager.ADJUST_RAISE, 0);
        u();
        if (volumePanel.getVisibility() != View.VISIBLE) {
            if (!G) volumePanel.setVisibility(View.GONE);
            volumePanel.setVisibility(View.VISIBLE);
            volumePanel.startAnimation(c(true));
        }
        volumeBar.setProgress(audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        updateVolumeIcon();
        f(1500);
        return true;
    }

    @Override public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        switch (id) {
            case io.quickpic.eink.R.id.share:
                Intent source = getIntent();
                new com.alensw.ui.c.df(this, source.getData(), 'V', source.getType(), null)
                        .a(findViewById(id));
                return true;
            case io.quickpic.eink.R.id.forward:
            case io.quickpic.eink.R.id.rewind:
                video.seekTo(video.getCurrentPosition() + (id == io.quickpic.eink.R.id.forward ? 10000 : -10000));
                updateProgress(true);
                f(3000);
                return true;
            case io.quickpic.eink.R.id.play:
                if (video.isPlaying()) {
                    video.pause();
                    A.removeMessages(TICK);
                    u();
                } else {
                    video.start();
                    tick();
                    a(false);
                }
                updatePlayButton();
                return true;
            case io.quickpic.eink.R.id.tracks:
                if (tracks != null && audioTracks > 1) {
                    com.alensw.b.g.b.a(this, findViewById(id), new av(this));
                }
                return true;
            case io.quickpic.eink.R.id.rotation:
                a(getRequestedOrientation() == 0 ? 1 : 0);
                return true;
            default:
                return super.onOptionsItemSelected(item);
        }
    }

    @Override public void onPause() {
        Uri uri = getIntent().getData();
        if (uri != null && video != null) {
            int position = video.getCurrentPosition();
            int duration = video.getDuration();
            if (!completed && position > 5000 && position + 5000 < duration && duration > 60000) {
                bookmarks.a(uri.toString(), position);
            } else {
                bookmarks.c(uri.toString());
            }
            bookmarks.h();
        }
        if (surface != null) surface.c();
        super.onPause();
    }

    @Override public void onResume() {
        if (surface != null && windowFocused) surface.d();
        super.onResume();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        if (completed || video == null) state.remove(POSITION);
        else state.putInt(POSITION, video.getCurrentPosition());
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        if (!windowFocused && focused && surface != null) surface.d();
        windowFocused = focused;
        super.onWindowFocusChanged(focused);
    }

    @Override public void onDestroy() {
        super.onDestroy();
        if (batteryReceiver != null) unregisterReceiver(batteryReceiver);
        if (I != null) I.getViewTreeObserver().removeOnGlobalLayoutListener(layoutListener);
        A.removeCallbacksAndMessages(null);
        if (surface != null) surface.b();
    }
}
