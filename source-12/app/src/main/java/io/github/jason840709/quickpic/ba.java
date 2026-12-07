package io.github.jason840709.quickpic;

/** Foreground and last-activity transitions. */
class ba implements android.app.Application.ActivityLifecycleCallbacks {
    final io.github.jason840709.quickpic.QuickApp a;

    ba(io.github.jason840709.quickpic.QuickApp quickApp) {
        this.a = quickApp;
    }

    @Override
    public void onActivityCreated(android.app.Activity activity, android.os.Bundle bundle) {
        io.github.jason840709.quickpic.QuickApp.a(this.a).incrementAndGet();
    }

    @Override
    public void onActivityDestroyed(android.app.Activity activity) {
        if (io.github.jason840709.quickpic.QuickApp.a(this.a).decrementAndGet() == 0) {
            this.a.d();
        }
    }

    @Override
    public void onActivityPaused(android.app.Activity activity) {
    }

    @Override
    public void onActivityResumed(android.app.Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(android.app.Activity activity, android.os.Bundle bundle) {
    }

    @Override
    public void onActivityStarted(android.app.Activity activity) {
        if (io.github.jason840709.quickpic.QuickApp.b(this.a).incrementAndGet() == 1) {
            this.a.b();
        }
    }

    @Override
    public void onActivityStopped(android.app.Activity activity) {
        if (io.github.jason840709.quickpic.QuickApp.b(this.a).decrementAndGet() == 0) {
            this.a.c();
        }
    }
}
