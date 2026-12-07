package com.alensw.b.h;
/** Frame buffer posted from the decoder to the drawing handler. */
class f extends com.alensw.b.k.e implements Runnable {
    public int a,b,c;
    private final d movie;
    public f(d movie,int buffer,int handle) {
        this.movie=movie;
        a=buffer;
        b=handle;
    }
    @Override public boolean a(int buffer,int handle,int unused,Object... args) { return a==buffer && b==handle; }
    @Override public boolean equals(Object other) {
        if (!(other instanceof f)) return false;
        f frame=(f)other;
        return a==frame.a && b==frame.b;
    }
    @Override public int hashCode() { return b+c; }
    @Override public void run() {
        if (movie.displayFrame(c,a,b)) movie.displayed(c);
        if (movie.view!=null) {
            movie.view.invalidate();
            if (movie.worker!=null) movie.worker.a(this);
        }
    }
}
