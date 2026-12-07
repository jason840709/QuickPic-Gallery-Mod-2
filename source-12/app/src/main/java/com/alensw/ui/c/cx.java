package com.alensw.ui.c;

/** Activity host glue for page controllers. Retains Android navigation and NFC callbacks. */
@android.annotation.SuppressLint({"Registered"})
public class cx extends com.alensw.ui.activity.p {
    private com.alensw.ui.view.ContainerLayout e;
    protected int a = 0;
    protected int b = 400;
    protected float c = 1.0f;
    protected final android.graphics.Rect d = new android.graphics.Rect();
    private final java.util.Stack f = new java.util.Stack();

    static com.alensw.ui.view.ContainerLayout a(com.alensw.ui.c.cx cxVar) {
        return cxVar.e;
    }

    static java.util.Stack b(com.alensw.ui.c.cx cxVar) {
        return cxVar.f;
    }

    public android.view.animation.Animation a(boolean z, boolean z2, android.graphics.RectF rectF, android.graphics.RectF rectF2) {
        com.alensw.ui.view.bu buVar = new com.alensw.ui.view.bu(z, z2, rectF, rectF2);
        buVar.setDuration(b(z));
        buVar.setInterpolator(j(z));
        return buVar;
    }

    public com.alensw.ui.c.cu a(java.lang.Class cls, android.content.Intent intent, android.os.Bundle bundle) {
        try {
            com.alensw.ui.c.cu cuVar = (com.alensw.ui.c.cu) cls.newInstance();
            cuVar.C = this;
            cuVar.E = intent;
            cuVar.e(1);
            cuVar.onCreate(bundle);
            b(cuVar);
            return cuVar;
        } catch (java.lang.Throwable th) {
            th.printStackTrace();
            android.widget.Toast.makeText(this, "create failed: " + th, 1).show();
            return null;
        }
    }

    public void a(android.graphics.Rect rect) {
        super.a(this.d, rect);
    }

    @android.annotation.TargetApi(11)
    protected void a(com.alensw.ui.c.cu cuVar) {
        if (cuVar != null) {
            setTitle(cuVar.F);
            a(cuVar.G);
            i(cuVar.J);
        }
        if (this.a >= 2) {
            invalidateOptionsMenu();
        }
        int iD = d();
        g(iD > 1);
        h(iD > 1);
    }

    public boolean a(com.alensw.ui.c.cu cuVar, boolean z) {
        android.graphics.RectF rectFH = null;
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVar == null) {
            cuVar = cuVarC;
        }
        if (cuVar == null || !this.f.remove(cuVar)) {
            return false;
        }
        boolean z2 = cuVarC == cuVar;
        com.alensw.ui.c.cu cuVarC2 = c();
        cuVar.I = true;
        cuVar.e(1);
        if (z2) {
            a(cuVarC2);
        }
        if (cuVarC2 != null) {
            cuVarC2.onViewerResult(cuVar.E);
            cuVarC2.e(2);
            cuVarC2.D.setVisibility(0);
            rectFH = z ? cuVarC2.getTransitionBounds() : null;
        }
        long jA = rectFH != null ? cuVar.animateTransition(false, rectFH) : 0L;
        if (cuVarC2 != null && jA > 0 && G) {
            android.view.animation.AlphaAnimation alphaAnimation = new android.view.animation.AlphaAnimation(0.0f, 1.0f);
            alphaAnimation.setDuration(jA);
            cuVarC2.D.startAnimation(alphaAnimation);
        }
        this.e.postDelayed(new com.alensw.ui.c.cz(this, cuVar, cuVarC2), java.lang.Math.max(jA, 0L));
        return true;
    }

    protected android.view.ViewGroup a_() {
        com.alensw.ui.view.ContainerLayout containerLayout = new com.alensw.ui.view.ContainerLayout(this);
        setContentView(containerLayout);
        return containerLayout;
    }

    public long b(boolean z) {
        return (long) ((z ? 1.0f : 0.8f) * this.c * this.b);
    }

    public void b(com.alensw.ui.c.cu cuVar) {
        int iIndexOfChild;
        long jA = 0L;
        android.graphics.RectF rectFH = null;
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVarC != null) {
            iIndexOfChild = this.e.indexOfChild(cuVarC.D) + 1;
            rectFH = cuVarC.getTransitionBounds();
            cuVarC.e(1);
            cuVarC.D.setVisibility(4);
        } else {
            iIndexOfChild = 0;
        }
        this.f.push(cuVar);
        this.e.addView(cuVar.D, iIndexOfChild);
        cuVar.D.setVisibility(0);
        a(cuVar);
        if (this.a == 3) {
            cuVar.e(2);
            jA = (cuVarC == null || rectFH == null) ? 0L : cuVar.animateTransition(true, rectFH);
        }
        if (cuVarC != null) {
            if (jA > 0 && G) {
                android.view.animation.AlphaAnimation alphaAnimation = new android.view.animation.AlphaAnimation(1.0f, 0.0f);
                alphaAnimation.setDuration((3 * jA) / 4);
                cuVarC.D.startAnimation(alphaAnimation);
            }
            if (rectFH != null) {
                this.e.postDelayed(new com.alensw.ui.c.cy(this, cuVarC), java.lang.Math.max(jA, 0L));
            }
        }
    }

    public com.alensw.ui.c.cu c() {
        if (this.f.size() > 0) {
            return (com.alensw.ui.c.cu) this.f.peek();
        }
        return null;
    }

    @Override
    protected boolean c(android.view.Menu menu) {
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVarC != null) {
            return cuVarC.onCreateSelectionMenu(menu);
        }
        return false;
    }

    public boolean c(com.alensw.ui.c.cu cuVar) {
        return a(cuVar, true);
    }

    public int d() {
        return this.f.size();
    }

    @Override
    protected boolean d(android.view.Menu menu) {
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVarC != null) {
            return cuVarC.onPrepareSelectionMenu(menu);
        }
        return false;
    }

    @Override
    public boolean dispatchKeyEvent(android.view.KeyEvent keyEvent) {
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVarC == null || !cuVarC.onKeyEvent(keyEvent, false)) {
            return super.dispatchKeyEvent(keyEvent);
        }
        return true;
    }

    @Override
    @android.annotation.TargetApi(11)
    public boolean dispatchKeyShortcutEvent(android.view.KeyEvent keyEvent) {
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVarC == null || !cuVarC.onKeyEvent(keyEvent, true)) {
            return super.dispatchKeyShortcutEvent(keyEvent);
        }
        return true;
    }

    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent motionEvent) {
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVarC == null || !cuVarC.onTouchEvent(motionEvent)) {
            return super.dispatchTouchEvent(motionEvent);
        }
        return true;
    }

    protected void e() {
        for (int size = this.f.size() - 1; size >= 0; size--) {
            a((com.alensw.ui.c.cu) null, false);
        }
    }

    public android.net.Uri[] f() {
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVarC != null) {
            return cuVarC.getSelectionUris();
        }
        return null;
    }

    public android.view.animation.Interpolator j(boolean z) {
        return new com.alensw.ui.view.cc();
    }

    @Override
    public void onActivityResult(int i, int i2, android.content.Intent intent) {
        super.onActivityResult(i, i2, intent);
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVarC != null) {
            cuVarC.onActivityResult(i, i2, intent);
        }
    }

    @Override
    public void onBackPressed() {
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVarC == null || cuVarC.f()) {
            if (d() <= 1 || q()) {
                super.onBackPressed();
            } else {
                c((com.alensw.ui.c.cu) null);
            }
        }
    }

    @Override
    @android.annotation.TargetApi(16)
    public void onCreate(android.os.Bundle bundle) {
        super.onCreate(bundle);
        this.a = 1;
        this.b = java.lang.Math.max(getResources().getInteger(17694721), 400);
        this.c = android.provider.Settings.System.getFloat(getContentResolver(), android.os.Build.VERSION.SDK_INT >= 17 ? "transition_animation_scale" : "transition_animation_scale", 1.0f);
        android.view.ViewGroup viewGroupA_ = a_();
        if (viewGroupA_ instanceof com.alensw.ui.view.ContainerLayout) {
            this.e = (com.alensw.ui.view.ContainerLayout) viewGroupA_;
        } else {
            this.e = (com.alensw.ui.view.ContainerLayout) viewGroupA_.getChildAt(0);
        }
        this.e.setOnInsetsListener(new com.alensw.ui.c.da(this));
        if (android.os.Build.VERSION.SDK_INT < 11 && bundle == null) {
            bundle = (android.os.Bundle) getIntent().getParcelableExtra("activity_extras");
        }
        if (bundle != null) {
            java.lang.ClassLoader classLoader = getClassLoader();
            int i = bundle.getInt("iteraction_count");
            for (int i2 = 0; i2 < i; i2++) {
                try {
                    java.lang.Class<?> clsLoadClass = classLoader.loadClass(bundle.getString("iteraction_class_" + i2));
                    android.content.Intent intent = (android.content.Intent) bundle.getParcelable("iteraction_intent_" + i2);
                    intent.setExtrasClassLoader(classLoader);
                    a(clsLoadClass, intent, bundle.getBundle("iteraction_state_" + i2));
                } catch (java.lang.Throwable th) {
                    th.printStackTrace();
                }
            }
        }
        if (android.os.Build.VERSION.SDK_INT >= 16) {
            try {
                android.nfc.NfcAdapter defaultAdapter = android.nfc.NfcAdapter.getDefaultAdapter(this);
                if (defaultAdapter != null) {
                    defaultAdapter.setBeamPushUrisCallback(new com.alensw.ui.c.db(this), this);
                }
            } catch (java.lang.Throwable th2) {
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        boolean zOnCreateOptionsMenu = super.onCreateOptionsMenu(menu);
        com.alensw.ui.c.cu cuVarC = c();
        return cuVarC != null ? cuVarC.onCreateOptionsMenu(menu) : zOnCreateOptionsMenu;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        this.a = 0;
        while (this.f.size() > 0) {
            ((com.alensw.ui.c.cu) this.f.pop()).e(0);
        }
    }

    @Override
    public boolean onMenuOpened(int i, android.view.Menu menu) {
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVarC == null || cuVarC.onMenuOpened(i, menu)) {
            return super.onMenuOpened(i, menu);
        }
        return false;
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem menuItem) {
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVarC == null || !cuVarC.onOptionsItemSelected(menuItem)) {
            return super.onOptionsItemSelected(menuItem);
        }
        return true;
    }

    @Override
    public void onOptionsMenuClosed(android.view.Menu menu) {
        super.onOptionsMenuClosed(menu);
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVarC != null) {
            cuVarC.onOptionsMenuClosed(menu);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        this.a = 2;
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVarC != null) {
            cuVarC.e(1);
        }
    }

    @Override
    public boolean onPrepareOptionsMenu(android.view.Menu menu) {
        boolean zOnPrepareOptionsMenu = super.onPrepareOptionsMenu(menu);
        com.alensw.ui.c.cu cuVarC = c();
        return cuVarC != null ? cuVarC.onPrepareOptionsMenu(menu) : zOnPrepareOptionsMenu;
    }

    @Override
    public void onResume() {
        super.onResume();
        this.a = 3;
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVarC != null) {
            cuVarC.e(2);
        }
    }

    @Override
    public void onSaveInstanceState(android.os.Bundle bundle) {
        super.onSaveInstanceState(bundle);
        int i = 0;
        java.util.Iterator it = this.f.iterator();
        while (true) {
            int i2 = i;
            if (!it.hasNext()) {
                bundle.putInt("iteraction_count", i2);
                return;
            }
            com.alensw.ui.c.cu cuVar = (com.alensw.ui.c.cu) it.next();
            android.os.Bundle bundle2 = new android.os.Bundle();
            cuVar.onSaveInstanceState(bundle2);
            bundle.putString("iteraction_class_" + i2, cuVar.getClass().getName());
            bundle.putParcelable("iteraction_intent_" + i2, cuVar.E);
            bundle.putBundle("iteraction_state_" + i2, bundle2);
            i = i2 + 1;
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        this.a = 2;
    }

    @Override
    public void onStop() {
        super.onStop();
        this.a = 1;
    }

    @Override
    protected void r() {
        com.alensw.ui.c.cu cuVarC = c();
        if (cuVarC != null) {
            cuVarC.onSelectionModeFinished();
        }
    }

    @Override
    public void recreate() {
        super.recreate();
    }
}
