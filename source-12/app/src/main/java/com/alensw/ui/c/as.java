package com.alensw.ui.c;

import android.annotation.TargetApi;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.preference.PreferenceManager;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import com.alensw.a.PictureLoader;
import com.alensw.bean.CommonFile;
import com.alensw.bean.CommonFolder;
import com.alensw.bean.LocalFile;
import com.alensw.bean.UriFile;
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
import com.alensw.ui.view.q;
import io.github.jason840709.quickpic.QuickApp;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.concurrent.Future;

import io.quickpic.eink.R.dimen;
import io.quickpic.eink.R.id;
import io.quickpic.eink.R.layout;
import io.quickpic.eink.R.string;

/** External URI and folder reader. The controller owns provider permissions, lifecycle and resource release; native prefetch is optional. */
public class as extends a implements ReaderMode.Host, RustLocalReader.ProviderHost {
    // Historical fields and method names below are kept for the existing DEX ABI.
    // L/M/N track the current preview, its higher-resolution upgrade, and the adjacent preview.
    private int A;
    private com.alensw.a.PictureRequest L;
    private com.alensw.a.PictureRequest M;
    private com.alensw.a.PictureRequest N;
    private int P;
    // ViewerControls reflects R (millisecond interval) and X (active slideshow callback).
    private int R;
    private int S;
    private int T;
    private boolean U;
    private boolean V;
    private long W;
    private Runnable X;
    private ArrayList<Integer> Y;
    private ArrayList<Integer> Z;
    private PictureView f;
    private ImageView g;
    private ImageView h;
    private TextView i;
    private ImageView j;
    private CommonFolder k;
    private CommonFile l;
    private df m;
    private com.alensw.b.h.j n;
    private String o;
    private com.alensw.b.h.j quickpicReaderSlide;
    private boolean r;
    private boolean s;
    private boolean t;
    private boolean u;
    private boolean v;
    private boolean w;  // Folder supplies rich (HTML) captions.
    private float[] x;
    private int p = -1;
    private boolean q = true;
    private final com.alensw.ui.d.g y = new com.alensw.ui.d.g(0);
    private final Rect z = new Rect();
    private Uri B = Uri.EMPTY;
    private final q O = new be(this);
    private int Q = 1000;
    private Interpolator aa = new DecelerateInterpolator();
    private final Animation.AnimationListener ab = new au(this);
    private final Runnable ac = new aw(this);

    /** Exit slideshow mode if one is running. */
    private void H() {
        if (z()) {
            I();
        }
    }

    /** Toggle the slideshow and detach pending work when it stops. */
    private void I() {
        quickpicReaderClearSlide();
        o();
        QuickApp.u.clearMemoryCaches();
        if (this.X == null) {
            this.X = new av(this);
            b(false);
            this.b.postDelayed(this.ac, 3600000L);
        } else {
            this.b.removeCallbacks(this.ac);
            this.b.removeCallbacks(this.X);
            this.X = null;
            this.Y = null;
            RustSlideshow.reset(this);
            this.Z = null;
            this.T = 0;
            this.f.h();
            this.g.setVisibility(4);
            d(false);
        }
        boolean z = z();
        if (this.f.getKeepScreenOn() != z) {
            this.f.setKeepScreenOn(z);
        }
    }

    /** Prepare the folder/cursor extras used by the controller stack. */
    public static Intent a(CommonFolder folder, boolean z) {
        Intent intent = new Intent();
        intent.setData(folder.b(folder.quickpicCursor()));
        intent.putExtra("QuickPic.folder", folder);
        intent.putExtra("QuickPic.slide_show", z);
        return intent;
    }

    static com.alensw.a.PictureRequest a(as viewer, com.alensw.a.PictureRequest request) {
        viewer.M = request;
        return request;
    }

    private com.alensw.b.h.j a(CommonFile file, boolean currentPage) {
        Uri uri = file.i();
        PictureLoader loader = QuickApp.u;
        com.alensw.b.h.j cachedPicture = loader.acquireCachedPicture(uri);
        if (cachedPicture != null) {
            return cachedPicture;
        }
        if (this.L != null && this.L.isActiveForUri(uri)) {
            return this.L.acquirePicture();
        }
        if (this.N != null && this.N.isActiveForUri(uri)) {
            return this.N.acquirePicture();
        }
        if (currentPage) {
            o();
            this.L = loader.requestPicture(file, 1, this.b);
            return this.L.acquirePicture();
        }
        if (this.N != null) {
            this.N.cancel(false);
        }
        this.N = loader.requestPicture(file, 1, this.b);
        return this.N.acquirePicture();
    }

    static com.alensw.b.h.j a(as viewer, com.alensw.b.h.j picture) {
        viewer.n = picture;
        return picture;
    }

    static com.alensw.b.h.j a(as viewer, CommonFile file, boolean z) {
        return viewer.a(file, z);
    }

    static CommonFile a(as viewer, CommonFile file) {
        viewer.l = file;
        return file;
    }

    static PictureView a(as viewer) {
        return viewer.f;
    }

    public static void a(Activity activity, CommonFile file) {
        Uri uri = file.i();
        String mimeType = file.b();
        String path = file.j();
        if (path != null) {
            com.alensw.ui.activity.a.a(activity, Uri.fromFile(new File(path)), mimeType);
        } else {
            com.alensw.ui.activity.a.a(activity, uri, mimeType);
        }
    }

    static void a(as viewer, boolean z) {
        viewer.d(z);
    }

    private void a(boolean z) {
        int i = z ? 0 : 8;
        if (this.h.getVisibility() != i) {
            this.h.setVisibility(i);
            if (com.alensw.ui.activity.ao.G) {
                Animation fade = this.C.c(i == 0);
                fade.setDuration(150L);
                this.h.startAnimation(fade);
            }
        }
    }

    private Animation b(int i, boolean z) {
        Animation animation = com.alensw.ui.view.e.a(i, z, this.f.getWidth(), this.f.getHeight(), this.f.ac);
        animation.setDuration(this.Q);
        if (i != 1) {
            animation.setInterpolator(this.aa);
        }
        return animation;
    }

    static CommonFolder b(as viewer) {
        return viewer.k;
    }

    /** Accept a decoded slide only for the selected image, and schedule its display. */
    private void b(com.alensw.b.h.j picture) {
        if (ReaderMode.enabled(this.C) && readerImage(this.S)) {
            if (!picture.readerReady() || !picture.a(readerUri(this.S))) {
                return;
            }
            quickpicReaderClearSlide();
            this.quickpicReaderSlide = picture.c();
            ReaderMode.slideReceived(this);
        }
        if (picture.k()) {
            b(true);
            return;
        }
        QuickApp.u.cachePicture(picture);
        boolean firstSlide = this.W == 0;
        long now = System.currentTimeMillis();
        if (firstSlide) {
            this.W = now;
        }
        long delay = firstSlide ? 0L : RustSlideshow.delay(Math.max(0L, this.R), now - this.W);
        this.b.removeCallbacks(this.X);
        this.b.postDelayed(this.X, delay);
    }

    /** Select and load the next slide through the existing Rust/legacy fallbacks. */
    private void b(boolean advance) {
        int next = RustSlideshow.next(this, this.S, advance, this.V);
        if (next != Integer.MIN_VALUE) {
            this.S = next;
        } else if (this.V) {
            if (this.Y == null || this.Y.isEmpty()) {
                x();
            }
            if (!this.Y.isEmpty()) {
                this.S = this.Y.remove(0);
            }
        } else if (advance) {
            this.S = a(this.S, true);
        } else {
            this.S = (this.k.quickpicCursor() < 0 || this.k.quickpicCursor() >= this.k.o()) ? 0 : this.k.quickpicCursor();
        }
        CommonFile nextSlide = this.k.a(this.S);
        if (!advance && !ReaderMode.enabled(this.C)) {
            this.l = nextSlide;
        }
        this.W = advance ? System.currentTimeMillis() : 0L;
        if (this.L != null) {
            this.L.cancel(false);
        }
        QuickApp.u.clearMemoryCaches();
        com.alensw.a.PictureRequest request = QuickApp.u.requestPicture(nextSlide, ReaderMode.slideshowRequest(this.C), this.b);
        this.L = request;
        if (ReaderMode.enabled(this.C) && readerImage(this.S)) {
            ReaderMode.watchSlide(this, request);
        }
    }

    static boolean b(as viewer, boolean z) {
        viewer.q = z;
        return z;
    }

    static void c(as viewer) {
        viewer.o();
    }

    static boolean c(as viewer, boolean z) {
        viewer.t = z;
        return z;
    }

    static CommonFile d(as viewer) {
        return viewer.l;
    }

    static void d(as viewer, boolean z) {
        viewer.a(z);
    }

    /** Capture or release the transition image, including its retained picture reference. */
    private void d(boolean z) {
        com.alensw.b.h.j picture;
        if (z) {
            com.alensw.b.h.j cachedPicture = this.f.a((Bitmap.Config) null);
            picture = (cachedPicture == null && this.f.getPictureType() == 1) ? this.f.getPicture() : cachedPicture;
        } else {
            picture = null;
        }
        Object tag = this.g.getTag();
        this.g.setImageBitmap(null);
        this.g.setTag(null);
        if (tag instanceof com.alensw.b.h.j) {
            ((com.alensw.b.h.j) tag).m();
        }
        if (picture != null) {
            BitmapDrawable bitmapDrawable = new BitmapDrawable(F(), picture.d());
            bitmapDrawable.setAntiAlias(true);
            this.g.setImageDrawable(bitmapDrawable);
            this.g.setTag(picture);
            Matrix matrix = new Matrix();
            picture.a(matrix, this.g.getWidth(), this.g.getHeight(), 1);
            this.g.setImageMatrix(matrix);
        }
        PageIndicator.transition(this.f, z);
    }

    static void e(as viewer) {
        viewer.n();
    }

    static void e(as viewer, boolean z) {
        viewer.b(z);
    }

    static ImageView f(as viewer) {
        return viewer.g;
    }

    static boolean g(as viewer) {
        return viewer.q;
    }

    static com.alensw.b.h.j h(as viewer) {
        return viewer.n;
    }

    static boolean i(as viewer) {
        return viewer.r;
    }

    static boolean j(as viewer) {
        return viewer.t;
    }

    static com.alensw.a.PictureRequest k(as viewer) {
        return viewer.M;
    }

    static boolean l(as viewer) {
        return viewer.v;
    }

    static boolean m(as viewer) {
        return viewer.U;
    }

    /** Update the cursor after deletion, or close when the last image is removed. */
    private void n() {
        CommonFolder folder;
        int count;
        int cursor;
        if (ReaderMode.enabled(this.C) && (count = (folder = this.k).o()) > 1 && (cursor = folder.quickpicCursor()) >= 0 && cursor < count) {
            readerStopSlideshow();
            ReaderMode.cancel(this);
            readerCancelLegacy();
            folder.c(cursor);
            int remaining = folder.o();
            if (remaining <= 0) {
                E();
                return;
            }
            int nextCursor = Math.min(cursor, remaining - 1);
            folder.quickpicCursor(nextCursor);
            if (readerImage(nextCursor)) {
                ReaderMode.reloadTarget(this, nextCursor);
                return;
            }
            readerCommit(null, nextCursor);
            this.b.sendEmptyMessage(3000);
            return;
        }
        int legacyCount = this.k.o();
        int legacyCursor = this.k.quickpicCursor();
        if (legacyCursor < 0 || legacyCursor >= legacyCount) {
            return;
        }
        if (legacyCount == 1) {
            this.k.c(legacyCursor);
            E();
            return;
        }
        long duration = this.f.ad;
        Animation outAnimation = com.alensw.ui.view.e.a(false);
        outAnimation.setDuration(duration);
        outAnimation.setAnimationListener(new bc(this));
        d(true);
        this.g.setVisibility(0);
        this.g.startAnimation(outAnimation);
        this.q = legacyCursor < legacyCount - 1;
        this.O.turnPage(this.q ? 1 : -1);
        this.k.c(legacyCursor);
        Animation inAnimation = com.alensw.ui.view.e.a(true);
        inAnimation.setDuration(duration);
        inAnimation.setInterpolator(this.C.j(true));
        this.f.startAnimation(inAnimation);
    }

    static void n(as viewer) {
        viewer.y();
    }

    /** Cancel pending legacy decodes and prefetch messages. */
    private void o() {
        if (this.M != null) {
            this.M.cancel(false);
            this.M = null;
        }
        if (this.L != null) {
            this.L.cancel(false);
            this.L = null;
        }
        if (this.N != null) {
            this.N.cancel(false);
            this.N = null;
        }
        this.b.removeMessages(3000);
    }

    /** Legacy loading and prefetch sequence for a settled page. */
    private void p() {
        if (ReaderMode.enabled(this.C) && readerImage(-1)) {
            return;
        }
        q();
        Uri uri = this.l.i();
        if (this.f.e() || !s() || PictureLoader.supportsRegionDecoding(QuickApp.u.getCachedMetadata(uri))) {
            r();
        }
        t();
    }

    private void q() {
        Uri uri = this.l.i();
        if (this.L != null && !this.L.isActiveForUri(uri)) {
            this.L.cancel(false);
            this.L = null;
        }
        if (this.f.getPictureType() == 0) {
            PictureLoader loader = QuickApp.u;
            com.alensw.b.h.j cachedPicture = loader.acquireCachedPicture(uri);
            if (cachedPicture != null) {
                a(cachedPicture, true);
                cachedPicture.m();
            } else if (this.L == null) {
                this.L = loader.requestPicture(this.l, 1, this.b);
            }
        }
    }

    private void quickpicReaderClearSlide() {
        com.alensw.b.h.j picture = this.quickpicReaderSlide;
        if (picture != null) {
            picture.m();
            this.quickpicReaderSlide = null;
        }
    }

    /** Try Rust prefetch first, then fill the adjacent legacy slot when needed. */
    private void r() {
        int nextIndex;
        int pictureType = this.f.getPictureType();
        if (this.k != null) {
            if (pictureType == -1 || pictureType >= 1) {
                int cursor = this.k.quickpicCursor();
                boolean forward = this.q;
                if (RustLocalReader.prefetch(this, cursor, forward) || (nextIndex = a(cursor, forward)) == this.k.quickpicCursor()) {
                    return;
                }
                CommonFile nextFile = this.k.a(nextIndex);
                Uri uri = nextFile != null ? nextFile.i() : Uri.EMPTY;
                if (this.N != null && !this.N.isActiveForUri(uri)) {
                    this.N.cancel(false);
                    this.N = null;
                }
                PictureLoader loader = QuickApp.u;
                if (this.N != null || nextFile == null || loader.containsCachedPicture(uri)) {
                    return;
                }
                this.N = loader.requestPicture(nextFile, 1, this.b);
            }
        }
    }

    private boolean s() {
        return AnimationFormats.needsAsUpgrade(this.s, this.f.getPictureType(), this.f.getMimeType());
    }

    private void t() {
        Uri uri = this.l.i();
        if (this.M != null && !this.M.isActiveForUri(uri)) {
            this.M.cancel(false);
            this.M = null;
        }
        if (this.M == null && s()) {
            this.M = QuickApp.u.requestPicture(this.l, 3, this.b);
        }
    }

    private void u() {
        if (this.w) {
            try {
                String html = this.l.g();
                if (html != null) {
                    html = html.replace("{{details}}", this.o);
                }
                this.i.setText(Html.fromHtml(html), TextView.BufferType.SPANNABLE);
                return;
            } catch (Throwable ignored) {
                // Fall back to the ordinary caption for malformed provider HTML.
            }
        }
        if (!this.u || this.f.getPictureType() <= 0) {
            this.i.setText("");
        } else {
            this.i.setText(this.m != null ? this.m.a('\n') : "");
        }
    }

    private void v() {
        if (this.k != null) {
            int count = this.k.o();
            if (!this.k.a(this.k.quickpicCursor()).equals(this.l)) {
                this.k.quickpicCursor(this.k.a(this.l));
            }
            if (this.k.quickpicCursor() < 0) {
                this.k.quickpicCursor(0);
            } else if (this.k.quickpicCursor() >= count) {
                this.k.quickpicCursor(count - 1);
            }
        }
    }

    private void w() {
        int style = this.P;
        if (style == 6) {
            this.ab.onAnimationEnd(null);
            return;
        }
        if (style == 0) {
            if (this.Z == null) {
                this.Z = new ArrayList<>(5);
                for (int i = 1; i < 6; i++) {
                    this.Z.add(i);
                }
                Collections.shuffle(this.Z);
            }
            int ordinal = this.T;
            this.T = ordinal + 1;
            int slot = ordinal % 5;
            if (slot == 0) {
                Collections.shuffle(this.Z);
            }
            style = this.Z.get(slot);
        }
        Animation incoming = b(style, true);
        incoming.setAnimationListener(this.ab);
        Animation outgoing = b(style, false);
        outgoing.setAnimationListener(null);
        this.f.startAnimation(incoming);
        this.g.startAnimation(outgoing);
    }

    private void x() {
        if (this.k != null) {
            int count = this.k.o();
            this.Y = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                this.Y.add(i);
            }
            if (this.k.quickpicCursor() >= 0 && this.k.quickpicCursor() < count) {
                this.Y.remove(this.k.quickpicCursor());
            }
            Collections.shuffle(this.Y);
        }
    }

    /** Commit the prepared slide, keeping its reference only through the display call. */
    private void y() {
        if (ReaderMode.enabled(this.C)) {
            int index = this.S;
            if (index < 0 || index >= readerCount()) {
                return;
            }
            if (readerImage(index)) {
                com.alensw.b.h.j slide = this.quickpicReaderSlide;
                if (slide != null && slide.readerReady() && slide.a(readerUri(index))) {
                    this.quickpicReaderSlide = null;
                    try {
                        PictureView pictureView = this.f;
                        pictureView.clearAnimation();
                        pictureView.h();
                        ImageView imageView = this.g;
                        imageView.clearAnimation();
                        imageView.setVisibility(4);
                        d(false);
                        ReaderMode.commitSlide(this, slide, index);
                    } finally {
                        slide.m();
                    }
                    b(true);
                }
                return;
            }
        }
        if (this.S < 0 || this.S >= this.k.o()) {
            return;
        }
        this.k.quickpicCursor(this.S);
        this.l = this.k.a(this.k.quickpicCursor());
        Uri uri = this.l.i();
        com.alensw.b.h.j cachedPicture = QuickApp.u.acquireCachedPicture(uri);
        if (cachedPicture == null && this.L != null && this.L.isActiveForUri(uri)) {
            return;
        }
        d(true);
        if (this.g.getVisibility() != 0) {
            this.g.setVisibility(0);
        }
        this.f.h();
        a(cachedPicture, true);
        if (cachedPicture != null) {
            cachedPicture.m();
        }
        w();
    }

    private boolean z() {
        return this.X != null;
    }

    protected int a(int index, boolean forward) {
        int count = this.k.o();
        if (!forward) {
            int previous = index - 1;
            return previous < 0 ? count - 1 : previous;
        }
        int next = index + 1;
        if (next >= count) {
            return 0;
        }
        return next;
    }

    @Override
    public long animateTransition(boolean entering, RectF sourceBounds) {
        Animation transition = this.C.a(entering, false, sourceBounds, null);
        long duration = transition.getDuration();
        if (duration > 0) {
            if (!entering) {
                transition.setAnimationListener(new ay(this));
                Animation fade = this.C.c(false);
                fade.setDuration(duration / 2);
                fade.setFillAfter(true);
                if (this.c != null && this.c.getVisibility() == 0) {
                    this.c.startAnimation(fade);
                }
                if (this.h != null && this.h.getVisibility() == 0) {
                    this.h.startAnimation(fade);
                }
            }
            this.f.startAnimation(transition);
        }
        return duration;
    }

    @Override
    @TargetApi(16)
    public void onResume() {
        super.onResume();
        this.C.g(true);
        this.C.h(true);
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this.C);
        this.f.b(-7829368, preferences.getBoolean("auto_black_bkgnd", false) ? -16777216 : this.C.U);
        this.f.setPattern(preferences.getBoolean("bkgnd_pattern", false));
        this.u = (preferences.getInt("show_controls", 2) & 1) != 0;
        this.i.setVisibility((this.u || this.w) ? 0 : 8);
        u();
        this.p = com.alensw.b.l.b.a(preferences.getString("screen_orientation", "-1"), -1);
        this.r = preferences.getBoolean("single_tap_zoom", false);
        com.alensw.b.h.b.a = preferences.getBoolean("force_true_color", false);
        QuickApp.u.previewDiskCacheEnabled = preferences.getBoolean("cache_to_media_store", true);
        this.s = preferences.getBoolean("delay_load", false);
        this.P = com.alensw.b.l.b.a(preferences.getString("slideshow_animation", "6"), 6);
        this.U = preferences.getBoolean("pan_and_zoom", false);
        this.V = preferences.getBoolean("slideshow_shuffle", false);
        this.R = com.alensw.b.l.b.a(preferences.getString("slideshow_interval", "3"), 3) * 1000;
        if (this.R < 1000) {
            this.R = 1000;
        }
        boolean startSlideshow = this.E.getBooleanExtra("QuickPic.slide_show", false);
        this.E.removeExtra("QuickPic.slide_show");
        if (startSlideshow) {
            I();
        } else {
            v();
            Uri uri = this.l.i();
            boolean reusePicture = this.f.getPictureType() >= 1 && this.f.getPictureUri().equals(uri);
            if (reusePicture && l()) {
                o();
                QuickApp.u.clearMemoryCaches();
                QuickApp.u.retainPicture((com.alensw.b.h.j) null);
                reusePicture = false;
            }
            if (reusePicture) {
                this.f.f();
                this.b.sendEmptyMessage(3000);
            } else {
                com.alensw.b.h.j cachedPicture = a(this.l, true);
                a(cachedPicture, true);
                if (cachedPicture != null) {
                    cachedPicture.m();
                }
                this.b.sendEmptyMessageDelayed(3000, com.alensw.ui.activity.ao.G ? 20L : this.C.b(true) + 50);
            }
        }
        ReaderMode.resume(this);
    }

    @Override
    @TargetApi(16)
    public void onContentInsetsChanged(int left, int top, int right, int bottom) {
        super.onContentInsetsChanged(left, top, right, bottom);
        this.C.a(this.z);
        this.c.setPadding(this.z.left, 0, this.z.right, this.z.bottom);
        if (right <= left || bottom <= top || this.x == null) {
            return;
        }
        this.f.setTransValues(this.x);
        this.x = null;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent intent) {
        if (requestCode == 2 && resultCode == -1 && intent != null) {
            Uri data = intent.getData();
            try {
                com.alensw.b.c.f document = com.alensw.b.c.f.a(this.C.getContentResolver(), data);
                long modifiedMillis = document.f();
                com.alensw.b.h.c metadata = new com.alensw.b.h.c();
                long captureMillis = metadata.b(document, true)
                        ? metadata.a(modifiedMillis) : modifiedMillis;
                this.l = UriFile.a('I', data, intent.getType(), document.e(),
                        modifiedMillis / 1000, captureMillis / 1000);
                this.k.quickpicCursor(this.k.c(this.l));
            } catch (Throwable ignored) {
                // The returned document may no longer be readable.
            }
        }
    }

    @Override
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        super.h(layout.viewer);
        Uri data = this.E.getData();
        String type = this.E.getType();
        if (bundle != null) {
            this.x = bundle.getFloatArray("matrix_values");
        }
        this.k = (CommonFolder) this.E.getParcelableExtra("QuickPic.folder");
        if (this.k == null && data == null) {
            Toast.makeText(this.C, string.load_failed, 1).show();
            E();
            return;
        }
        if (this.k != null) {
            this.l = this.k.a(this.k.quickpicCursor());
        }
        if (this.l == null) {
            this.l = UriFile.a('I', data, type);
        }
        v();
        this.w = this.k != null && (this.k.c() & 0x40000000) != 0;
        this.c = (ViewGroup) f(id.bottom_bar);
        this.f = (PictureView) f(id.image);
        this.f.setListener(this.O);
        this.f.setOnFocusChangeListener(new ax(this));
        this.g = (ImageView) f(id.showing);
        this.h = (ImageView) f(id.play);
        this.h.setOnClickListener(this.d);
        com.alensw.ui.activity.ao.a(this.h, this.y, -855638017);
        com.alensw.ui.d.d.a(this.h);
        Resources resources = F();
        this.o = resources.getString(string.details);
        float f = resources.getDisplayMetrics().density;
        this.i = (TextView) this.c.findViewById(id.details);
        this.i.setTextColor(-1);
        this.i.setLinkTextColor(-1);
        this.i.setShadowLayer(f / 2.0f, f / 4.0f, f / 4.0f, -16777216);
        if (this.w) {
            this.i.setBackgroundColor(0);
            this.i.setTextSize(0, resources.getDimension(dimen.comment_text_size));
            this.i.setMovementMethod(LinkMovementMethod.getInstance());
        } else {
            this.i.setOnClickListener(this.d);
        }
        this.j = (ImageView) this.c.findViewById(id.show3d);
        this.j.setOnClickListener(this.d);
        com.alensw.ui.activity.ao.a(this.j, new com.alensw.ui.d.f("3D"));
        this.c.findViewById(id.zoomin).setVisibility(8);
        this.c.findViewById(id.zoomout).setVisibility(8);
    }

    protected void a(com.alensw.b.h.j picture) {
        if (picture.a(this.l.i())) {
            a(picture, false);
        } else if (this.k != null) {
            if (picture.a(this.n != null ? this.n.i : this.k.b(a(this.k.quickpicCursor(), this.q)))) {
                if (this.n != null && this.n.d < picture.d) {
                    this.n.m();
                    this.n = null;
                }
                if (this.n == null) {
                    this.n = picture.c();
                    this.f.invalidate();
                }
            }
        }
        if (this.b.hasMessages(3000)) {
            return;
        }
        this.b.sendEmptyMessageDelayed(3000, 20L);
    }

    protected void a(com.alensw.b.h.j picture, boolean z) {
        PageIndicator.update(this.f, this);
        if (ReaderMode.beforeDisplay(this, picture)) {
            return;
        }
        Uri uri = this.l.i();
        char mediaKind = this.l.h();
        if (picture != null && picture.k() && this.k == null && picture.a(uri)) {
            String type = this.E.getType();
            if (type == null || type.length() == 0) {
                type = "image/*";
            }
            com.alensw.ui.activity.a.b(this.C, uri, type);
            picture.m();
            E();
            return;
        }
        this.f.a(picture, z);
        PageIndicator.update(this.f, this);
        this.f.f();
        if (this.B.equals(uri)) {
            this.t = z;
            return;
        }
        String path = this.l.j();
        String title = path != null ? com.alensw.b.l.b.c(path) : this.l.a();
        b((CharSequence) title);
        if (this.p == -2) {
            int pictureWidth = this.f.getPictureWidth();
            int pictureHeight = this.f.getPictureHeight();
            if (pictureWidth > 0 && pictureHeight > 0) {
                this.C.setRequestedOrientation(pictureWidth > pictureHeight ? 0 : 1);
            }
        }
        this.m = new df(this.C, this.l, QuickApp.u.getCachedMetadata(uri));
        this.v = mediaKind == 'V' || (QuickApp.c && this.m.b());
        if (this.v) {
            this.y.a(mediaKind == 'V' ? 0 : 4);
        }
        a(this.v);
        u();
        this.j.setVisibility(com.alensw.b.h.j.b(title) ? 0 : 8);
        this.t = true;
        a(this.C, picture, "local");
    }

    @Override
    public boolean onMenuOpened(int i, Menu menu) {
        this.C.a(true);
        return super.onMenuOpened(i, menu);
    }

    @Override
    public boolean onKeyEvent(KeyEvent keyEvent, boolean z) {
        H();
        return false;
    }

    @Override
    @TargetApi(11)
    public boolean onCreateOptionsMenu(Menu menu) {
        com.alensw.b.g.b.a(this.C, io.quickpic.eink.R.menu.picture, menu);
        menu.removeItem(id.rename);
        if (this.k != null) {
            a(menu, id.slideshow, 1);
            a(menu, id.share, 2);
            if ((this.k.c() & 2) != 0) {
                a(menu, id.delete, 2);
            } else {
                menu.removeItem(id.delete);
            }
            a(menu, id.rotate, 1);
        } else {
            menu.removeItem(id.slideshow);
            menu.removeItem(id.share);
            menu.removeItem(id.delete);
            menu.removeItem(id.rotate);
        }
        ViewerControls.configure(this.C, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 0x00f0a010) { // ViewerControls interval action.
            ViewerControls.showDialog(this.C, this);
            return true;
        }
        int itemId = item.getItemId();
        View anchor = this.C.c(itemId);
        switch (itemId) {
            case android.R.id.home:
            case id.home:
                if (this.k != null && this.C.d() == 1) {
                    this.C.c(this);
                    this.C.a(ThumbnailGridController.class, com.alensw.ui.c.AlbumListController.createFolderIntent(this.k, false, null), null);
                    return true;
                }
                break;
            case id.share:
                if (this.m != null && this.f.getPictureType() > 0) {
                    this.m.a(anchor);
                }
                return true;
            case id.play:
                if (this.l.h() == 'V') {
                    a(this.C, this.l);
                } else if (this.m != null && this.m.b()) {
                    com.alensw.ui.activity.a.a(this.C, this.l.i());
                }
                return true;
            case id.details:
                if (this.m != null && this.f.getPictureType() > 0) {
                    String position = this.k == null ? g(string.details)
                            : Integer.toString(this.k.quickpicCursor() + 1) + "/" + this.k.o();
                    this.m.a(position, new az(this, this.l));
                }
                return true;
            case id.show3d:
                com.alensw.ui.activity.a.b(this.C, this.l.i(), this.l.b());
                return true;
            case id.delete:
                com.alensw.ui.activity.a.a(this.C, 1, anchor, new ba(this));
                return true;
            case id.move_to:
            case id.copy_to:
                if (itemId == id.move_to && a && d()) {
                    return true;
                }
                if (this.k != null) {
                    HashSet<CommonFile> selection = new HashSet<>(1);
                    selection.add(this.l);
                    a(selection, itemId == id.copy_to, new bb(this));
                }
                return true;
            case id.slideshow:
                if (this.k != null) {
                    if (!this.V && !ReaderMode.enabled(this.C)) {
                        this.k.quickpicCursor(a(this.k.quickpicCursor(), true));
                    }
                    I();
                    this.C.a(!z());
                }
                return true;
            case id.settings:
                com.alensw.ui.activity.a.a(this.C, new Intent(this.C, MainPreference.class));
                return true;
            case id.rotate:
                com.alensw.ui.activity.a.c(this.C, anchor);
                return true;
            case id.edit:
            case id.set_as:
                if (this.m != null && this.f.getPictureType() > 0) {
                    Bundle options = new Bundle();
                    com.alensw.b.h.j fullPicture = this.f.getFullPicture();
                    if (fullPicture != null) {
                        if (fullPicture.d != 2 || fullPicture.g() * fullPicture.h() <= 3145728) {
                            QuickApp.u.retainPicture(fullPicture);
                        }
                        fullPicture.m();
                    }
                    if (itemId == id.edit) {
                        this.m.a(anchor, options);
                    } else {
                        this.m.b(anchor, options);
                    }
                }
                return true;
            case id.show_in_map:
                if (this.m != null) {
                    this.m.b(anchor);
                }
                return true;
            case id.rotate_left:
                b(-90);
                return true;
            case id.rotate_right:
                b(90);
                return true;
            case id.rotate_180:
                b(180);
                return true;
            default:
                break;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onTouchEvent(MotionEvent motionEvent) {
        switch (motionEvent.getAction() & 255) {
            case 0:
                H();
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
        quickpicReaderClearSlide();
        super.onPause();
        H();
        o();
        if (this.I) {
            this.f.a(0, false);
        }
        this.f.g();
        if (this.n != null) {
            this.n.m();
            this.n = null;
        }
        if (!this.I) {
            l();
        }
        if (this.l != null) {
            this.E.setData(this.l.i());
        }
    }

    protected void b(int degrees) {
        int newRotation;
        if (this.l.h() == 'I') {
            String path = this.l.j();
            if (path != null && (newRotation = com.alensw.b.l.b.a(path, this.f.getPictureRotation() + degrees, true)) != -1) {
                QuickApp.u.invalidatePicture(this.l.i(), false);
                QuickApp.s.a(path, newRotation);
                QuickApp.r.invalidatePath(path);
            }
            this.f.b(degrees);
        }
    }

    @Override
    public void onSaveInstanceState(Bundle bundle) {
        if (this.f.getPictureType() > 1) {
            bundle.putFloatArray("matrix_values", this.f.getTransValues());
        } else {
            bundle.remove("matrix_values");
        }
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        boolean z = this.l.h() == 'I';
        a(menu, id.edit, z);
        a(menu, id.set_as, z);
        a(menu, id.show_in_map, z);
        return true;
    }

    @Override
    protected String getAnalyticsScreenName() {
        return "Picture";
    }
    /** Cancel outstanding preload work on the external URI or folder route. */
    @Override
    public void cancelLocalPrefetch() {
        com.alensw.a.PictureRequest viewer = this.N;
        if (viewer != null) {
            viewer.cancel(false);
            this.N = null;
        }
    }

    @Override
    public void onOptionsMenuClosed(Menu menu) {
        // The stock activity has both a()Z and a()V; the build restores the boolean ABI.
        if (this.C.a()) {
            this.C.f(3000);
        }
        super.onOptionsMenuClosed(menu);
    }

    @Override
    public void onDestroy() {
        RustOrdinaryReader.close(this);
        ReaderMode.cancel(this);
        quickpicReaderClearSlide();
        super.onDestroy();
        QuickApp.u.clearMemoryCaches();
        QuickApp.u.retainPicture((com.alensw.b.h.j) null);
    }

    @Override
    public boolean handleMessage(Message message) {
        switch (message.what) {
            case 30:
                if (message.obj instanceof com.alensw.b.h.j) {
                    com.alensw.b.h.j picture = (com.alensw.b.h.j) message.obj;
                    if (this.H == 2) {
                        if (z()) {
                            b(picture);
                        } else {
                            a(picture);
                        }
                    }
                    picture.m();
                    break;
                }
                break;
            case 3000:
                if (this.H != 2) {
                    this.b.removeMessages(3000);
                    break;
                } else {
                    p();
                    break;
                }
        }
        return true;
    }

    @Override
    protected Uri[] getSelectionUris() {
        return new Uri[] {this.l.i()};
    }

    protected boolean l() {
        String path = this.l.j();
        int modified = path != null ? JniUtils.fuGetFileTime(path) : 0;
        if (this.A == modified) {
            return false;
        }
        this.A = modified;
        return true;
    }

    @Override
    public boolean localPrefetchCached(Uri uri) {
        return QuickApp.u.containsCachedPicture(uri);
    }

    @Override
    public int localPrefetchSlot(Uri uri) {
        com.alensw.a.PictureRequest viewer = this.N;
        if (viewer != null) {
            return viewer.isActiveForUri(uri) ? 1 : 2;
        }
        return 0;
    }

    protected void m() {
        com.alensw.a.ThumbnailDiskCache index = QuickApp.r;
        ContentResolver contentResolver = this.C.getContentResolver();
        Uri uri = this.l.i();
        if (!(this.l instanceof LocalFile)) {
            try {
                if (contentResolver.delete(uri, null, null) > 0) {
                    index.invalidatePath(uri.toString());
                    n();
                }
            } catch (Throwable ignored) {
                // Preserve the provider failure path.
            }
            return;
        }
        String path = this.l.j();
        int deletion = com.alensw.b.l.b.quickpicDelete(this.C, new File(path));
        if (deletion >= 0) {
            if (deletion == 0) {
                QuickApp.s.a(path, this.l.h(), false);
            } else {
                QuickApp.s.quickpicForget(path);
            }
            QuickApp.u.invalidatePicture(uri, true);
            index.invalidatePath(uri.toString());
            n();
        }
    }

    @Override
    public Object prefetchItem(int index) {
        return this.k.a(index);
    }

    @Override
    public Uri prefetchUri(Object item) {
        return ((CommonFile) item).i();
    }

    @Override
    public boolean readerActive() {
        return this.H == 2;
    }

    @Override
    public void readerCancelLegacy() {
        o();
        quickpicReaderClearSlide();
    }
    /** Publish an accepted provider frame and update the reader position without changing its URI ownership. */
    @Override
    public void readerCommit(Object frame, int index) {
        CommonFolder folder;
        if (index >= 0 && (folder = this.k) != null) {
            this.l = folder.a(index);
            folder.quickpicCursor(index);
        }
        com.alensw.b.h.j picture = this.n;
        if (picture != null) {
            picture.m();
            this.n = null;
        }
        a((com.alensw.b.h.j) frame, true);
    }

    @Override
    public Context readerContext() {
        return this.C;
    }

    @Override
    public int readerCount() {
        CommonFolder folder = this.k;
        if (folder != null) {
            return folder.o();
        }
        return 0;
    }

    @Override
    public Object readerFolderIdentity() {
        return this.k;
    }

    @Override
    public boolean readerImage(int index) {
        CommonFolder folder;
        CommonFile item = (index < 0 || (folder = this.k) == null) ? this.l : folder.a(index);
        return item.h() == 'I';
    }

    @Override
    public int readerIndex() {
        CommonFolder folder = this.k;
        if (folder != null) {
            return folder.quickpicCursor();
        }
        return -1;
    }

    @Override
    public Future<?> readerLoad(int index, Handler handler) {
        CommonFolder folder;
        CommonFile item = this.l;
        if (index >= 0 && (folder = this.k) != null) {
            item = folder.a(index);
        }
        return QuickApp.u.requestPicture(item, 5, handler);
    }

    @Override
    public boolean readerSlideReady() {
        return this.quickpicReaderSlide != null;
    }

    @Override
    public boolean readerSlideshow() {
        return z();
    }

    @Override
    public void readerStopSlideshow() {
        if (z()) {
            I();
        }
    }

    @Override
    public Uri readerUri(int index) {
        CommonFolder folder;
        CommonFile item = (index < 0 || (folder = this.k) == null) ? this.l : folder.a(index);
        return item.i();
    }

    @Override
    public void submitPrefetchItem(Object item, int index) {
        this.N = QuickApp.u.requestPicture((CommonFile) item, 1, this.b);
    }
}
