package com.alensw.ui.view;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.util.FloatMath;

final class ce implements SensorEventListener {
    private static final int[][] b = {new int[]{-25, 70}, new int[]{-25, 65}, new int[]{-25, 60}, new int[]{-25, 65}};
    private final com.alensw.ui.view.cd a;
    private long c;
    private float d;
    private float e;
    private float f;
    private int g;
    private int h;
    private long i;
    private long j;
    private long k;
    private long l;
    private float[] m = new float[40];
    private long[] n = new long[40];
    private int o;

    public ce(com.alensw.ui.view.cd cdVar) {
        this.a = cdVar;
        a();
    }

    private int a(int i) {
        if (i == 0) {
            i = 40;
        }
        int i2 = i - 1;
        if (this.n[i2] != Long.MIN_VALUE) {
            return i2;
        }
        return -1;
    }

    private void a() {
        this.c = Long.MIN_VALUE;
        this.g = -1;
        this.j = Long.MIN_VALUE;
        this.k = Long.MIN_VALUE;
        this.l = Long.MIN_VALUE;
        b();
        c();
    }

    private void a(long j, float f) {
        this.m[this.o] = f;
        this.n[this.o] = j;
        this.o = (this.o + 1) % 40;
        this.n[this.o] = Long.MIN_VALUE;
    }

    private void a(long j, int i) {
        if (this.h != i) {
            this.h = i;
            this.i = j;
        }
    }

    private boolean a(float f) {
        return f < 5.80665f || f > 13.80665f;
    }

    private boolean a(int i, int i2) {
        return i2 >= b[i][0] && i2 <= b[i][1];
    }

    private boolean a(long j) {
        return j >= this.i + 40000000 && j >= this.j + 500000000 && j >= this.k + 300000000 && j >= this.l + 500000000;
    }

    private void b() {
        this.h = -1;
        this.i = Long.MIN_VALUE;
    }

    private boolean b(int i, int i2) {
        int iA = com.alensw.ui.view.cd.a(this.a);
        if (iA >= 0) {
            if (i == iA || i == (iA + 1) % 4) {
                int i3 = ((i * 90) - 45) + 22;
                if (i == 0) {
                    if (i2 >= 315 && i2 < i3 + 360) {
                        return false;
                    }
                } else if (i2 < i3) {
                    return false;
                }
            }
            if (i == iA || i == (iA + 3) % 4) {
                int i4 = ((i * 90) + 45) - 22;
                if (i == 0) {
                    if (i2 <= 45 && i2 > i4) {
                        return false;
                    }
                } else if (i2 > i4) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean b(long j) {
        int iA = this.o;
        do {
            iA = a(iA);
            if (iA < 0 || this.m[iA] < 75.0f) {
                return false;
            }
        } while (this.n[iA] + 1000000000 > j);
        return true;
    }

    private boolean b(long j, float f) {
        int iA = this.o;
        do {
            iA = a(iA);
            if (iA < 0 || this.n[iA] + 300000000 < j) {
                return false;
            }
        } while (this.m[iA] + 20.0f > f);
        return true;
    }

    private void c() {
        this.n[0] = Long.MIN_VALUE;
        this.o = 1;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int i) {
    }

    @Override
    public void onSensorChanged(SensorEvent sensorEvent) {
        boolean z;
        float f = sensorEvent.values[0];
        float f2 = sensorEvent.values[1];
        float f3 = sensorEvent.values[2];
        long j = sensorEvent.timestamp;
        long j2 = this.c;
        float f4 = (j - j2) * 1.0E-6f;
        if (j < j2 || j > j2 + 1000000000 || (f == 0.0f && f2 == 0.0f && f3 == 0.0f)) {
            a();
            z = true;
        } else {
            float f5 = f4 / (200.0f + f4);
            f = ((f - this.d) * f5) + this.d;
            f2 = ((f2 - this.e) * f5) + this.e;
            f3 = this.f + (f5 * (f3 - this.f));
            z = false;
        }
        this.c = j;
        this.d = f;
        this.e = f2;
        this.f = f3;
        if (!z) {
            float fSqrt = FloatMath.sqrt((f * f) + (f2 * f2) + (f3 * f3));
            if (fSqrt < 1.0f) {
                b();
            } else {
                if (a(fSqrt)) {
                    this.l = j;
                }
                int iRound = (int) Math.round(Math.asin(f3 / fSqrt) * 57.295780181884766d);
                a(j, (float) iRound);
                if (b(j)) {
                    this.j = j;
                }
                if (b(j, iRound)) {
                    this.k = j;
                }
                if (Math.abs(iRound) > 75) {
                    b();
                } else {
                    int iRound2 = (int) Math.round((-Math.atan2(-f, f2)) * 57.295780181884766d);
                    if (iRound2 < 0) {
                        iRound2 += 360;
                    }
                    int i = (iRound2 + 45) / 90;
                    if (i == 4) {
                        i = 0;
                    }
                    if (a(i, iRound) && b(i, iRound2)) {
                        a(j, i);
                    } else {
                        b();
                    }
                }
            }
        }
        int i2 = this.g;
        if (this.h < 0 || a(j)) {
            this.g = this.h;
        }
        if (this.g == i2 || this.g < 0) {
            return;
        }
        this.a.a(this.g);
    }
}
