package com.alensw.ui.view;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorManager;

public abstract class cd {
    private final SensorManager a;
    private com.alensw.ui.view.ce b;
    private boolean c;
    private final int d;
    private final Sensor e;
    private int f;

    public cd(Context context) {
        this(context, 2);
    }

    private cd(Context context, int i) {
        this.f = -1;
        this.d = i;
        this.a = (SensorManager) context.getSystemService("sensor");
        this.e = this.a.getDefaultSensor(1);
        if (this.e != null) {
            this.b = new com.alensw.ui.view.ce(this);
        }
    }

    static int a(com.alensw.ui.view.cd cdVar) {
        return cdVar.f;
    }

    public void a() {
        if (this.e == null || this.c) {
            return;
        }
        this.a.registerListener(this.b, this.e, this.d);
        this.c = true;
    }

    public abstract void a(int i);

    public void b() {
        if (this.e == null || !this.c) {
            return;
        }
        this.a.unregisterListener(this.b);
        this.c = false;
    }
}
