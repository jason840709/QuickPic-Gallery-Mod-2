package com.alensw.a;

/** Connection and pending requests for the Android media scanner. */
public class an implements android.media.MediaScannerConnection.MediaScannerConnectionClient {
    private final android.media.MediaScannerConnection a;
    private final android.media.MediaScannerConnection.MediaScannerConnectionClient b;
    private final java.util.concurrent.ConcurrentLinkedQueue c = new java.util.concurrent.ConcurrentLinkedQueue();

    public an(android.content.Context context, android.media.MediaScannerConnection.MediaScannerConnectionClient mediaScannerConnection$MediaScannerConnectionClient) {
        this.b = mediaScannerConnection$MediaScannerConnectionClient;
        this.a = new android.media.MediaScannerConnection(context, this);
    }

    private void a() {
        String str = (String) this.c.peek();
        synchronized (this.a) {
            if (str != null) {
                this.a.scanFile(str, null);
            } else {
                this.a.disconnect();
            }
        }
    }

    public void a(String str) {
        if (str == null) {
            return;
        }
        this.c.remove(str);
    }

    public void b(String str) {
        if (str == null) {
            return;
        }
        if (!this.c.contains(str)) {
            this.c.add(str);
        }
        synchronized (this.a) {
            if (!this.a.isConnected()) {
                this.a.connect();
            }
        }
    }

    @Override
    public void onMediaScannerConnected() {
        if (this.b != null) {
            this.b.onMediaScannerConnected();
        }
        a();
    }

    @Override
    public void onScanCompleted(String str, android.net.Uri uri) {
        this.c.remove(str);
        a();
        if (this.b != null) {
            this.b.onScanCompleted(str, uri);
        }
    }
}
