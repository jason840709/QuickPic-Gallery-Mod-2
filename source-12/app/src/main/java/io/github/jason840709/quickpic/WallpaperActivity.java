package io.github.jason840709.quickpic;

import android.app.WallpaperManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.widget.ListView;
import com.alensw.b.l.b;
import com.alensw.ui.activity.ao;
import java.util.ArrayList;

/** Wallpaper setup adapter. Gets requested dimensions from Android, computes choices once, and dispatches the existing crop intent. */
public class WallpaperActivity extends ao {
    private static final int REQUEST_IMAGE = 1;
    private ListView dimensionsList;
    private int wallpaperWidth;
    private int wallpaperHeight;
    private int screenWidth;
    private int screenHeight;
    private int wallpaperChoiceWidth, wallpaperChoiceHeight;
    private Uri imageUri;
    private final Paint previewPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF previewBounds = new RectF();

    // Retained preview and list classes invoke these original adapter entry points.
    static Paint a(WallpaperActivity activity) { return activity.previewPaint; }
    static RectF b(WallpaperActivity activity) { return activity.previewBounds; }

    protected Drawable a(Point dimensions) {
        float density = getResources().getDisplayMetrics().density;
        return new bg(this, (int) (density * 16f), dimensions, density * 16f,
                (int) (4f * density), (int) (220f * density));
    }

    /** Populate the two size choices calculated once by onCreate. */
    protected void a(Intent cropIntent) {
        ArrayList<Point> choices = new ArrayList<>(4);
        choices.add(new Point(screenWidth, screenHeight));
        choices.add(new Point(wallpaperChoiceWidth, wallpaperChoiceHeight));
        dimensionsList.setAdapter(new be(this, choices));
        dimensionsList.setOnItemClickListener(new bf(this, choices, cropIntent));
    }

    protected void a(Intent cropIntent, int width, int height) {
        try {
            WallpaperManager manager = WallpaperManager.getInstance(this);
            if (width != manager.getDesiredMinimumWidth() || height != manager.getDesiredMinimumHeight()) {
                manager.suggestDesiredDimensions(width, height);
            }
        } catch (Throwable unavailable) {
            unavailable.printStackTrace();
        }
        cropIntent.putExtra("aspectX", width);
        cropIntent.putExtra("aspectY", height);
        cropIntent.putExtra("outputX", width);
        cropIntent.putExtra("outputY", height);
        com.alensw.ui.activity.a.a(this, cropIntent);
        finish();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent result) {
        if (resultCode != RESULT_OK) {
            setResult(resultCode);
            finish();
        } else if (requestCode == REQUEST_IMAGE) {
            imageUri = result.getData();
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(io.quickpic.eink.R.layout.list_view);
        g(true);
        dimensionsList = (ListView) findViewById(io.quickpic.eink.R.id.list);
        boolean portrait = b.b(this) != Configuration.ORIENTATION_LANDSCAPE;
        setRequestedOrientation(portrait ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                : ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        Point display = b.a(this);
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
        wallpaperWidth = preferences.getInt("wallpaper_width", 0);
        wallpaperHeight = preferences.getInt("wallpaper_height", 0);
        if (wallpaperWidth <= 0 || wallpaperHeight <= 0) {
            WallpaperManager manager = WallpaperManager.getInstance(this);
            wallpaperWidth = manager.getDesiredMinimumWidth();
            wallpaperHeight = manager.getDesiredMinimumHeight();
            preferences.edit().putInt("wallpaper_width", wallpaperWidth)
                    .putInt("wallpaper_height", wallpaperHeight).commit();
        }
        int[] dimensions = com.alensw.jni.RustMaintenanceRules.wallpaperDimensions(
                portrait, display.x, display.y, wallpaperWidth, wallpaperHeight);
        screenWidth = dimensions[0];
        screenHeight = dimensions[1];
        wallpaperChoiceWidth = dimensions[2];
        wallpaperChoiceHeight = dimensions[3];
        imageUri = getIntent().getData();
        if (imageUri == null && state != null) imageUri = state.getParcelable("uri");
    }

    @Override public void onResume() {
        super.onResume();
        if (imageUri == null) {
            Intent chooseImage = new Intent(Intent.ACTION_GET_CONTENT)
                    .setClass(this, GalleryActivity.class).setType("image/*");
            com.alensw.ui.activity.a.a(this, chooseImage, REQUEST_IMAGE);
            return;
        }

        Intent crop = new Intent(Intent.ACTION_SET_WALLPAPER).setData(imageUri).setClass(this, CropActivity.class);
        crop.putExtras(getIntent());
        crop.putExtra("crop", "true");
        crop.putExtra("noFaceDetection", true);
        crop.putExtra("scale", true);
        crop.putExtra("setWallpaper", true);
        crop.putExtra("set-as-wallpaper", true);
        if ((QuickApp.b && wallpaperWidth > 0 && wallpaperHeight > 0)
                || (screenWidth == wallpaperWidth && screenHeight == wallpaperHeight)) {
            a(crop, wallpaperWidth, wallpaperHeight);
        } else {
            a(crop);
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        if (imageUri != null) state.putParcelable("uri", imageUri);
    }
}
