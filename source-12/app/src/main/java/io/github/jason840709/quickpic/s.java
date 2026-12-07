package io.github.jason840709.quickpic;

import android.graphics.PointF;
import android.media.FaceDetector;

/** Applies the face-derived crop bounds and clears the progress display on the UI thread. */
final class s implements Runnable {
    private final r detection;
    private final FaceDetector.Face face;
    s(r detection, FaceDetector.Face face) { this.detection = detection; this.face = face; }
    @Override public void run() {
        q view = detection.view;
        try {
            if (face != null) {
                float xRadius = Math.max(face.eyesDistance() * 2.5f, 56f * view.density());
                float yRadius = view.aspect == 0 ? xRadius : xRadius / view.aspect;
                PointF center = new PointF();
                face.getMidPoint(center);
                center.offset(view.imageBounds().left, view.imageBounds().top);
                view.selection.set(center.x - xRadius, center.y - yRadius, center.x + xRadius, center.y + yRadius);
                view.clampSelection();
            }
        } finally {
            detection.snapshot.m();
            view.progress(0);
        }
    }
}
