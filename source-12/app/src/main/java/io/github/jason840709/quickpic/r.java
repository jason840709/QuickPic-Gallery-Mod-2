package io.github.jason840709.quickpic;

import android.media.FaceDetector;
import com.alensw.b.h.j;

/** Detects faces off the UI thread using the snapshot, then posts the candidate to the viewport. */
final class r implements Runnable {
    final q view;
    final j snapshot;
    r(q view, j snapshot) { this.view = view; this.snapshot = snapshot; }
    @Override public void run() {
        FaceDetector.Face face = null;
        try {
            FaceDetector.Face[] result = new FaceDetector.Face[1];
            FaceDetector detector = new FaceDetector(snapshot.e(), snapshot.f(), 1);
            if (detector.findFaces(snapshot.d(), result) > 0) face = result[0];
        } catch (RuntimeException ignored) { /* Unsupported bitmap dimensions are common on this API. */ }
        view.handler.post(new s(this, face));
    }
}
