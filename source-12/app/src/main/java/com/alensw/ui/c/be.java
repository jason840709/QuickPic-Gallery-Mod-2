package com.alensw.ui.c;

import android.net.Uri;
import android.os.Build;
import com.alensw.bean.CommonFile;
import com.alensw.b.h.j;
import com.alensw.jni.ReaderMode;
import com.alensw.jni.RustOrdinaryReader;
import com.alensw.ui.view.q;
import io.github.jason840709.quickpic.QuickApp;

/** Route PictureView gestures through reader mode, ordinary Rust navigation, or the stock fallback. */
class be implements q, RustOrdinaryReader.Navigation {
    final as a;

    be(as viewer) {
        this.a = viewer;
    }

    private void c(float x, float y) {
        onScaleChanged(as.a(this.a).a(x, y), true);
    }

    @Override
    public j loadDragPreview(int direction, boolean immediate) {
        Object rustPreview = RustOrdinaryReader.preview(this, direction, immediate);
        if (rustPreview != RustOrdinaryReader.STOCK) {
            return (j) rustPreview;
        }
        if (as.b(this.a) == null) {
            return null;
        }
        as.b(this.a, direction > 0);
        CommonFile target = as.b(this.a).a(this.a.a(as.b(this.a).quickpicCursor(), as.g(this.a)));
        Uri uri = target != null ? target.i() : Uri.EMPTY;
        if (as.h(this.a) != null) {
            if (as.h(this.a).a(uri)) {
                return as.h(this.a).c();
            }
            as.h(this.a).m();
            as.a(this.a, (j) null);
        }
        if (target != null) {
            as.a(this.a, as.a(this.a, target, immediate));
        }
        if (as.h(this.a) != null) {
            return as.h(this.a).c();
        }
        return null;
    }

    @Override
    public void onSingleTap(float x, float y) {
        if (this.a.C.Q && Build.VERSION.SDK_INT < 19 && System.currentTimeMillis() < this.a.C.S + 500) {
            onDoubleTap(x, y);
        } else if (as.i(this.a)) {
            c(x, y);
        } else if (this.a.H == 2) {
            this.a.C.v();
        }
    }

    @Override
    public void onScaleChanged(float zoom, boolean userGesture) {
        if (as.j(this.a) && userGesture && zoom > 1.0f && as.a(this.a).getPictureType() == 1) {
            as.c(this.a, false);
            if (as.k(this.a) == null) {
                as.a(this.a, QuickApp.u.requestPicture(as.d(this.a), 3, this.a.b));
            }
        }
        if (as.l(this.a)) {
            float scale = as.a(this.a).getTransScale();
            as.d(this.a, scale > 0.95f && scale < 1.05f);
        }
    }

    @Override
    public boolean canDrag(int direction) {
        int canDrag = RustOrdinaryReader.canDrag(this, direction);
        if (canDrag >= 0) {
            return canDrag != 0;
        }
        if (as.b(this.a) == null) {
            return false;
        }
        boolean forward = direction > 0;
        int targetIndex = this.a.a(as.b(this.a).quickpicCursor(), forward);
        return forward ? targetIndex > as.b(this.a).quickpicCursor() : targetIndex < as.b(this.a).quickpicCursor();
    }

    @Override
    public void onDoubleTap(float x, float y) {
        if (!as.i(this.a)) {
            c(x, y);
        } else if (this.a.H == 2) {
            this.a.C.v();
        }
    }

    @Override
    public void turnPage(int direction) {
        if (ReaderMode.turn(this.a, direction) || RustOrdinaryReader.turn(this, direction) || as.b(this.a) == null) {
            return;
        }
        as.b(this.a, direction > 0);
        as.b(this.a).quickpicCursor(this.a.a(as.b(this.a).quickpicCursor(), as.g(this.a)));
        as.a(this.a, as.b(this.a).a(as.b(this.a).quickpicCursor()));
        Uri uri = as.d(this.a).i();
        j picture = (as.h(this.a) == null || !as.h(this.a).a(uri)) ? QuickApp.u.acquireCachedPicture(uri) : as.h(this.a).c();
        this.a.a(picture, true);
        if (picture != null) {
            picture.m();
        }
        if (as.h(this.a) != null) {
            as.h(this.a).m();
            as.a(this.a, (j) null);
        }
        if (this.a.b.hasMessages(3000)) {
            return;
        }
        this.a.b.sendEmptyMessageDelayed(3000, 20L);
    }

    @Override
    public void ordinaryCommit(int index, boolean forward) {
        as viewer = this.a;
        as.b(viewer, forward);
        as.b(viewer).quickpicCursor(index);
        as.a(this.a, as.b(this.a).a(as.b(this.a).quickpicCursor()));
        Uri uri = as.d(this.a).i();
        j picture = (as.h(this.a) == null || !as.h(this.a).a(uri)) ? QuickApp.u.acquireCachedPicture(uri) : as.h(this.a).c();
        this.a.a(picture, true);
        if (picture != null) {
            picture.m();
        }
        if (as.h(this.a) != null) {
            as.h(this.a).m();
            as.a(this.a, (j) null);
        }
        if (this.a.b.hasMessages(3000)) {
            return;
        }
        this.a.b.sendEmptyMessageDelayed(3000, 20L);
    }

    @Override
    public ReaderMode.Host ordinaryHost() {
        return this.a;
    }

    @Override
    public Object ordinaryPreview(int index, boolean forward, boolean immediate) {
        as.b(this.a, forward);
        CommonFile target = as.b(this.a).a(index);
        Uri uri = target != null ? target.i() : Uri.EMPTY;
        if (as.h(this.a) != null) {
            if (as.h(this.a).a(uri)) {
                return as.h(this.a).c();
            }
            as.h(this.a).m();
            as.a(this.a, (j) null);
        }
        if (target != null) {
            as.a(this.a, as.a(this.a, target, immediate));
        }
        if (as.h(this.a) != null) {
            return as.h(this.a).c();
        }
        return null;
    }
}
