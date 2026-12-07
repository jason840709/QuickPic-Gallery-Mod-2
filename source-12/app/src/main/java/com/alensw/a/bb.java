package com.alensw.a;

class bb implements android.media.MediaScannerConnection.MediaScannerConnectionClient {
    final com.alensw.a.ba a;

    bb(com.alensw.a.ba baVar) {
        this.a = baVar;
    }

    @Override
    public void onMediaScannerConnected() {
    }

    @Override
    public void onScanCompleted(String str, android.net.Uri uri) {
        try {
            com.alensw.a.ba.a(this.a).a(str, Integer.parseInt(uri.getLastPathSegment()));
        } catch (Throwable th) {
        }
    }
}
