package com.alensw.b.h;
/** Packed tile key with two 14-bit coordinates and a four-bit sample exponent. */
public class m {
    public static int a=8,b=256;
    public static final int a(int key) { return key&15; }
    public static final int a(int x,int y,int exponent) {
        int shift=a+exponent;
        return ((x>>shift)<<4)|exponent|((y>>shift)<<18);
    }
    public static final int b(int key) { return 1<<a(key); }
    public static final int c(int key) { return ((key>>4)&0x3fff)<<(a(key)+a); }
    public static final int d(int key) { return ((key>>18)&0x3fff)<<(a(key)+a); }
    public static String e(int key) { return "("+c(key)+","+d(key)+")x"+b(key); }
}
