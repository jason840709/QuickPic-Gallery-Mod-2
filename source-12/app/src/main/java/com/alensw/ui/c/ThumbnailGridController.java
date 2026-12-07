package com.alensw.ui.c;

import android.annotation.TargetApi;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import com.alensw.a.d;
import com.alensw.a.e;
import com.alensw.jni.CompatIntents;
import com.alensw.jni.DateSort;
import com.alensw.jni.ModernShare;
import com.alensw.ui.activity.ao;
import com.alensw.ui.view.ImageGridView;

import io.github.jason840709.quickpic.QuickApp;
import io.quickpic.eink.R;
import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;

/** Binds album records to ImageGridView and owns selection, scroll restoration and navigation; thumbnail callbacks connect existing decode work while Android retains drawing and input. */
public class ThumbnailGridController extends a {
    protected static final HashMap<String, Float> savedScrollPositions = new HashMap<>(16);
    public static final String[] RENAME_DATE_TOKENS = {"%Y", "%M", "%D", "%h", "%m", "%s"};

    // Keep the existing DEX field names used by other gallery controllers.
    protected ImageGridView imageGrid;
    protected e currentAlbum;
    protected int pickMode;
    protected int browseMode;
    protected int sortOrder;
    protected final LinkedHashSet<d> selectedImages = new LinkedHashSet<>(256);

    private int transitionTopOffset;
    private final Rect contentInsets = new Rect();
    private final com.alensw.a.aj thumbnailCallback = new GridThumbnailCallback(this);
    private final com.alensw.ui.view.aj gridAdapter = new ThumbnailGridAdapter(this);

     void requestThumbnail(d image) {
        QuickApp.t.a(image, false, thumbnailCallback);
    }

    

    @Override
    public long animateTransition(boolean entering, RectF anchor) {
        return imageGrid.a(entering, C.b(entering), anchor);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (transitionTopOffset != 0) {
            D.setPadding(D.getPaddingLeft(), D.getPaddingTop() - transitionTopOffset,
                    D.getPaddingRight(), D.getPaddingBottom());
            transitionTopOffset = 0;
        }
        imageGrid.setHorizontal(PreferenceManager.getDefaultSharedPreferences(C)
                .getBoolean("horizontal_scroll", imageGrid.c));
        if (a(pickMode)) {
            currentAlbum.k();
        }
        reloadAlbum();
    }

    @Override
    public void onContentInsetsChanged(int left, int top, int right, int bottom) {
        super.onContentInsetsChanged(left, top, right, bottom);
        C.a(contentInsets);
        imageGrid.setPadding(contentInsets.left, contentInsets.top, contentInsets.right, contentInsets.bottom);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent result) {
        if (pickMode != 0 && requestCode == 2 && resultCode == Activity.RESULT_OK) {
            cx activity = C;
            CompatIntents.prepareResult(activity, result);
            activity.setResult(resultCode, result);
            C.finish();
        }
    }

    protected void performImageAction(int action, d image) {
        Uri uri = currentAlbum.b(image.b);
        String mime = com.alensw.b.f.c.a(image.b, image.c);
        if (currentAlbum.e(currentAlbum.quickpicCursor()) != image) {
            currentAlbum.quickpicCursor(currentAlbum.a(image));
        }
        View anchor = C.c(action);
        switch (action) {
            case R.id.details:
                new df(C, uri, image.c, mime, null).a(
                        Integer.toString(currentAlbum.quickpicCursor() + 1) + "/" + currentAlbum.j(), new GridDateEditCallback(this, image));
                break;
            case R.id.rename:
                if (!a || !d()) {
                    promptRenameImage(currentAlbum.a(image));
                }
                break;
            case R.id.edit:
                new df(C, uri, image.c, mime, null).a(anchor, (Bundle) null);
                break;
            case R.id.set_as:
                new df(C, uri, image.c, mime, null).b(anchor, null);
                break;
            case R.id.show_in_map:
                new df(C, uri, image.c, mime, null).b(anchor);
                break;
            default:
                break;
        }
    }

    public void openImageViewer(Uri uri, String mime, boolean slideshow) {
        if (C.s()) {
            transitionTopOffset = 0;
        } else {
            int[] location = new int[2];
            View root = D;
            root.getLocationOnScreen(location);
            root.setPadding(root.getPaddingLeft(), root.getPaddingTop() + location[1],
                    root.getPaddingRight(), root.getPaddingBottom());
            transitionTopOffset = location[1];
        }
        Intent request = new Intent();
        request.setDataAndType(uri, mime);
        if (slideshow) {
            request.putExtra("QuickPic.slide_show", true);
        }
        C.a(PictureViewerController.class, request, null);
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        super.h(R.layout.browser);
        Uri current = E.getData();
        if (current == null && state != null) {
            current = (Uri) state.getParcelable("current_uri");
        }
        currentAlbum = QuickApp.o.a(C, current);
        if (currentAlbum == null) {
            Toast.makeText(C, R.string.load_failed, Toast.LENGTH_LONG).show();
            E();
            return;
        }
        pickMode = com.alensw.ui.activity.p.b(E);
        c = (ViewGroup) f(R.id.bottom_bar);
        imageGrid = (ImageGridView) f(R.id.grid);
        imageGrid.setFastScrollEnabled(true);
        imageGrid.setSpaceWidth((QuickApp.h / 320) * 2);
        if (pickMode == 5) {
            imageGrid.setMultiSelect(true);
        }
        browseMode = currentAlbum.a();
        sortOrder = currentAlbum.d();
        applyBrowseMode(browseMode);
    }

    public void shareSelection(View anchor) {
        Intent share = createSelectionShareIntent();
        if (share == null) {
            return;
        }
        if (Intent.ACTION_SEND.equals(share.getAction())) {
            Uri uri = (Uri) share.getParcelableExtra(Intent.EXTRA_STREAM);
            if (uri != null) {
                new df(C, uri, (char) 0, share.getType(), null).a(anchor);
            }
            return;
        }
        cx activity = C;
        activity.a(share);
        share.removeExtra("multiple_files");
        ModernShare.show(activity, share);
    }

    public void removeImages(Collection<?> changed) {
        for (Object image : changed) {
            QuickApp.w.c(image);
        }
        selectedImages.removeAll(changed);
        currentAlbum.a(changed);
        imageGrid.requestLayout();
    }
    /** Saves the scroll position, removes deferred grid callbacks and clears pending thumbnail work; then clears the cache or preserves its visible entries. */
    public void releaseGridResources(boolean clearCache) {
        savedScrollPositions.put(currentAlbum.getPath(), imageGrid.getScrollPos());
        imageGrid.c();
        QuickApp.t.a(true);
        if (clearCache) {
            QuickApp.w.c();
        } else {
            retainVisibleThumbnails();
        }
    }

    @Override
    @TargetApi(11)
    public boolean onCreateOptionsMenu(Menu menu) {
        if (pickMode == 5) {
            MenuItem done = menu.add(0, R.id.done, 0, android.R.string.ok);
            com.alensw.b.g.l.a(C, done);
            a(done, 2);
            menu.add(0, R.id.browse_mode, 0, R.string.browse_mode);
            menu.add(0, R.id.sort, 0, R.string.sort);
            menu.add(0, android.R.id.selectAll, 0, android.R.string.selectAll);
            return true;
        }
        if (imageGrid.d) {
            return false;
        }
        com.alensw.b.g.b.a(C, R.menu.folder, menu);
        if (pickMode == 0) {
            a(menu, R.id.slideshow, 2);
            a(menu, R.id.select, 2);
        } else {
            a(menu, R.id.slideshow, false);
            a(menu, R.id.select, false);
        }
        menu.removeItem(R.id.cover);
        menu.removeItem(R.id.delete);
        menu.removeItem(R.id.top);
        return true;
    }

    @Override
    @TargetApi(11)
    public boolean onOptionsItemSelected(MenuItem item) {
        int action = item.getItemId();
        View anchor = C.c(action);
        int selectionCount = selectedImages.size();
        int oldFlags = currentAlbum.d;
        int creationMode = DateSort.creationModeForItem(item, sortOrder);
        if (creationMode >= 0) {
            sortOrder = creationMode;
        } else {
            switch (action) {
                case android.R.id.selectAll:
                    if (imageGrid.d) {
                        if (selectedImages.size() < currentAlbum.j()) {
                            selectedImages.addAll(currentAlbum.i);
                        } else {
                            selectedImages.clear();
                        }
                        imageGrid.b();
                        if (C.q()) {
                            C.a(Integer.toString(selectedImages.size()) + "/" + currentAlbum.j(), false);
                        }
                    }
                    break;
                case R.id.done:
                    Intent result = createSelectionShareIntent();
                    if (result != null) {
                        super.a(result);
                    }
                    return true;
                case R.id.share:
                    shareSelection(C.c(action));
                    break;
                case R.id.details:
                case R.id.edit:
                case R.id.set_as:
                case R.id.show_in_map:
                    if (selectedImages.size() > 0) {
                        performImageAction(action, selectedImages.iterator().next());
                    }
                    break;
                case R.id.browse_mode:
                    com.alensw.b.g.b.a(C, anchor, new GridBrowseModeMenu(this));
                    break;
                case R.id.browse_grid:
                    browseMode = 0;
                    break;
                case R.id.browse_list:
                    browseMode = 2;
                    break;
                case R.id.delete:
                    com.alensw.ui.activity.a.a(C, selectionCount, C.c(action), new GridDeleteConfirmation(this));
                    break;
                case R.id.move_to:
                    if (a && d()) {
                        break;
                    }
                    // Move checks for a locked folder, then uses the same picker as copy.
                case R.id.copy_to:
                    a(copySelection(), action == R.id.copy_to, new GridTransferCallback(this));
                    break;
                case R.id.slideshow:
                    openImageViewer(Uri.fromFile(currentAlbum), "image/*", true);
                    break;
                case R.id.sort: {
                    int selected = 0;
                    boolean reverse = false;
                    switch (sortOrder) {
                        case 2:
                            reverse = true;
                        case 4:
                            selected = R.id.sort_by_name;
                            break;
                        case 3:
                            reverse = true;
                        case 1:
                            selected = R.id.sort_by_date;
                            break;
                        case 5:
                            reverse = true;
                        case 6:
                            selected = R.id.sort_by_exif;
                            break;
                        case 7:
                            reverse = true;
                        case 8:
                            selected = R.id.sort_by_size;
                            break;
                        default:
                            break;
                    }
                    int order = sortOrder;
                    com.alensw.ui.activity.a.a(C, anchor,
                            new int[]{R.id.sort_by_name, R.id.sort_by_date,
                                    R.id.sort_by_exif, R.id.sort_by_size},
                            DateSort.selected(order, selected), DateSort.reverse(order, reverse));
                    break;
                }
                case R.id.desktop_link:
                    a(currentAlbum);
                    break;
                case R.id.rotate:
                    com.alensw.ui.activity.a.c(C, C.c(action));
                    break;
                case R.id.select:
                    if (!C.q()) {
                        C.d(true);
                        updateTitleAndCount();
                    }
                    break;
                case R.id.hide:
                    if (currentAlbum.a(true)) {
                        a(currentAlbum, false, (Runnable) null);
                    } else if (!d()) {
                        com.alensw.ui.a.f.a(C, R.string.hide, g(R.string.hide_confirm),
                                new GridHideAlbumConfirmation(this), (Runnable) null);
                    }
                    break;
                case R.id.exclude:
                    a(currentAlbum, new GridExcludeFolderInput(this));
                    break;
                case R.id.rename:
                    if (a && d()) {
                        break;
                    }
                    if (imageGrid.d) {
                        int count = selectedImages.size();
                        if (count > 1) {
                            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(C);
                            com.alensw.ui.a.f.a(C, R.string.rename,
                                    preferences.getString("name_format", "IMG_%Y-%M-%D_%h.%m.%s"),
                                    g(R.string.rename_format), new GridRenamePatternInput(this, preferences));
                        } else if (count == 1) {
                            performImageAction(action, selectedImages.iterator().next());
                        }
                        break;
                    }
                    // With no selection mode active, rename the album itself.
                case 0x01020016: // Android's rename context item.
                    if (!a || !d()) {
                        com.alensw.ui.a.f.a(C, R.string.rename, currentAlbum.getName(), (CharSequence) null, new GridAlbumNameInput(this));
                    }
                    break;
                case R.id.fix_date:
                    com.alensw.ui.a.f.a(C, R.string.fix_date, g(R.string.fix_date_confirm),
                            new GridRepairDatesConfirmation(this), (Runnable) null);
                    break;
                case R.id.rotate_left:
                    rotateSelection(-90);
                    break;
                case R.id.rotate_right:
                    rotateSelection(90);
                    break;
                case R.id.rotate_180:
                    rotateSelection(180);
                    break;
                case R.id.sort_by_name:
                    sortOrder = sortOrder == 2 ? 4 : 2;
                    break;
                case R.id.sort_by_date:
                    sortOrder = sortOrder == 1 ? 3 : 1;
                    break;
                case R.id.sort_by_exif:
                    sortOrder = sortOrder == 6 ? 5 : 6;
                    break;
                case R.id.sort_by_size:
                    sortOrder = sortOrder == 7 ? 8 : 7;
                    break;
                default:
                    return super.onOptionsItemSelected(item);
            }
        }

        int updatedFlags = com.alensw.a.e.a(currentAlbum.b(), browseMode, sortOrder);
        if (updatedFlags == oldFlags) {
            return true;
        }
        int oldMode = currentAlbum.a();
        int oldSort = currentAlbum.d();
        currentAlbum.d = updatedFlags;
        com.alensw.a.q.a(C).b(currentAlbum);
        if (browseMode != oldMode) {
            browseMode = currentAlbum.a();
            applyBrowseMode(browseMode);
            int width = imageGrid.getWidth();
            int height = imageGrid.getHeight();
            if (width > 0 && height > 0) {
                imageGrid.a(true, C.b(true), new RectF(width / 4, height / 4, width * 3 / 4, height * 3 / 4));
            }
        }
        if (sortOrder != oldSort) {
            sortOrder = currentAlbum.d();
            releaseGridResources(true);
            currentAlbum.e = -1;
            reloadAlbum();
        }
        return true;
    }

    @Override
    public void onPause() {
        super.onPause();
        if (currentAlbum != null) {
            Uri uri = Uri.fromFile(currentAlbum);
            E.setData(uri);
            if (pickMode == 2) {
                com.alensw.ui.activity.p.E = uri;
            } else {
                com.alensw.ui.activity.p.D = uri;
            }
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(C);
            if (preferences.getBoolean("open_last_folder", false)) {
                preferences.edit().putString("last_folder", currentAlbum.getPath()).commit();
            }
        }
        releaseGridResources(false);
    }

    protected void applyBrowseMode(int browseMode) {
        int textMode;
        switch (browseMode) {
            case 0:
                textMode = 1;
                break;
            case 2:
                textMode = 2;
                break;
            default:
                textMode = 0;
                break;
        }
        int thumbWidth;
        int thumbHeight;
        if (textMode == 2) {
            int[] size = e();
            thumbWidth = size[0];
            thumbHeight = size[1];
        } else {
            thumbWidth = QuickApp.r.thumbnailWidth;
            thumbHeight = QuickApp.r.thumbnailHeight;
        }
        imageGrid.a(gridAdapter, thumbWidth, thumbHeight);
        imageGrid.a(textMode, textMode == 2);
    }

    @Override
    public void onViewerResult(Intent intent) {
        if (intent == null || currentAlbum == null) {
            return;
        }
        Uri data = intent.getData();
        if (data == null) {
            return;
        }
        String path = data.getPath();
        if (path != null && !path.equals(currentAlbum.b(currentAlbum.quickpicCursor()))) {
            currentAlbum.quickpicCursor(currentAlbum.a(path, com.alensw.b.f.c.a(path)));
        }
        imageGrid.c(currentAlbum.quickpicCursor());
    }

    @Override
    public void onSaveInstanceState(Bundle state) {
        state.putParcelable("current_uri", Uri.fromFile(currentAlbum));
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        if (!imageGrid.d) {
            MenuItem hide = menu.findItem(R.id.hide);
            if (hide != null) {
                hide.setTitle(currentAlbum.a(true) ? R.string.unhide : R.string.hide);
            }
        }
        return true;
    }

    @Override
    protected String getAnalyticsScreenName() {
        return "Folder";
    }

    protected void promptRenameImage(int position) {
        super.a(currentAlbum, position, new GridRenameCallback(this));
    }

    @Override
    @TargetApi(11)
    protected boolean onCreateSelectionMenu(Menu menu) {
        com.alensw.b.g.b.a(C, R.menu.picture, menu);
        menu.add(0, android.R.id.selectAll, 0, android.R.string.selectAll);
        menu.removeItem(R.id.slideshow);
        menu.removeItem(R.id.settings);
        if (ao.F) {
            for (int index = menu.size() - 1; index >= 0; index--) {
                menu.getItem(index).setShowAsAction(0);
            }
        }
        a(menu, R.id.share, 2);
        a(menu, R.id.delete, 2);
        a(menu, R.id.rotate, 2);
        selectedImages.clear();
        imageGrid.setMultiSelect(true);
        if (currentAlbum != null) {
            d(currentAlbum.getPath());
        }
        return true;
    }

    public void rotateSelection(int degrees) {
        HashSet<d> selected = copySelection();
        int count = selected.size();
        if (count == 0) {
            return;
        }
        releaseGridResources(false);
        new GridRotateTask(this, C, g(R.string.rotate) + ": " + degrees, count, selected, degrees).c();
    }

    @Override
    protected boolean onPrepareSelectionMenu(Menu menu) {
        int count = selectedImages.size();
        boolean singleImage = count == 1 && selectedImages.iterator().next().c == 'I';
        a(menu, R.id.details, count == 1);
        a(menu, R.id.edit, singleImage);
        a(menu, R.id.set_as, singleImage);
        a(menu, R.id.show_in_map, singleImage);
        menu.findItem(android.R.id.selectAll).setTitle(
                count == imageGrid.getCount() ? R.string.deselect_all : android.R.string.selectAll);
        return true;
    }

    public void renameAlbum(String name) {
        e oldAlbum = currentAlbum;
        releaseGridResources(false);
        int index = QuickApp.o.a(QuickApp.o.a(oldAlbum), name);
        if (index < 0) {
            a(oldAlbum.getPath());
        } else {
            currentAlbum = QuickApp.o.b(index);
            new GridAlbumRenameCleanupTask(this, C, g(R.string.running_wait), 0, oldAlbum).c();
        }
    }

    public void renameSelectionByPattern(String format) {
        HashSet<d> selected = copySelection();
        int count = selected.size();
        if (count == 0) {
            return;
        }
        releaseGridResources(false);
        new GridBatchRenameTask(this, C, g(R.string.rename), count, format, selected, QuickApp.r,
                new ArrayList<String>(count)).c();
    }

    @Override
    public RectF getTransitionBounds() {
        RectF bounds = new RectF();
        imageGrid.c(currentAlbum.quickpicCursor());
        imageGrid.a(currentAlbum.quickpicCursor());
        if (currentAlbum.quickpicCursor() < 0 || !imageGrid.b(currentAlbum.quickpicCursor(), bounds)) {
            return super.getTransitionBounds();
        }
        bounds.offset(0f, transitionTopOffset);
        return bounds;
    }

    @Override
    public void clearTransitionHighlight() {
        imageGrid.a(-1);
        super.clearTransitionHighlight();
    }

    @Override
    protected Uri[] getSelectionUris() {
        return collectSelectionUris();
    }

    @Override
    protected void onSelectionModeFinished() {
        selectedImages.clear();
        imageGrid.setMultiSelect(false);
        updateTitleAndCount();
    }

    protected boolean updateSelectionMode() {
        if (C.q() && selectedImages.isEmpty()) {
            C.d(false);
        }
        return updateTitleAndCount() > 0;
    }

    protected int updateTitleAndCount() {
        int count = currentAlbum.j();
        if (imageGrid.d) {
            CharSequence title = Integer.toString(selectedImages.size()) + "/" + count;
            if (C.q()) {
                C.a(title, true);
            } else {
                b(title);
            }
        } else {
            String title = currentAlbum.getName();
            if (currentAlbum.g == 2) {
                title = g(R.string.camera);
            }
            if (count > 0) {
                title = title + " (" + count + ")";
            }
            b((CharSequence) title);
        }
        return count;
    }

    protected void repairImageDates() {
        ArrayList<d> images = new ArrayList<>(currentAlbum.i);
        int count = images.size();
        releaseGridResources(false);
        com.alensw.a.ba media = QuickApp.s;
        String[] columns = {"datetaken"};
        new GridRepairDatesTask(this, C, g(R.string.fix_date), count, images, media, columns).c();
    }
    /** Restores scroll immediately for a populated unchanged album; otherwise clears selection and stale thumbnails before loading the album and running the restore callback. */
    public void reloadAlbum() {
        Runnable restore = new GridRestoreScrollRunnable(this, savedScrollPositions.remove(currentAlbum.getPath()));
        if (currentAlbum.j() != 0 && !currentAlbum.m()) {
            restore.run();
            return;
        }
        selectedImages.clear();
        QuickApp.o.a(currentAlbum, true);
        QuickApp.w.c();
        imageGrid.setEmptyText(g(R.string.loading));
        a(currentAlbum, restore);
    }

    public void deleteSelection() {
        HashSet<d> selected = copySelection();
        int count = selected.size();
        if (count == 0) {
            return;
        }
        releaseGridResources(false);
        com.alensw.a.ThumbnailDiskCache thumbnails = QuickApp.r;
        new GridDeleteTask(this, C, g(R.string.delete), count, selected, QuickApp.s, thumbnails,
                new ArrayList<d>(count)).c();
    }

    public Uri[] collectSelectionUris() {
        int count = selectedImages.size();
        if (count == 0) {
            return null;
        }
        Uri[] uris = new Uri[count];
        int index = 0;
        for (d image : selectedImages) {
            uris[index++] = currentAlbum.b(image.b);
        }
        return uris;
    }

    public Intent createSelectionShareIntent() {
        int count = selectedImages.size();
        if (count == 0) {
            return null;
        }
        ArrayList<Uri> streams = new ArrayList<>(count);
        ArrayList<String> paths = new ArrayList<>(count);
        ArrayList<Integer> types = new ArrayList<>(count);
        int mediaKinds = 0;
        for (d image : selectedImages) {
            File file = new File(currentAlbum, image.b);
            if (image.c == 'I') {
                mediaKinds |= 1;
            } else if (image.c == 'V') {
                mediaKinds |= 2;
            }
            streams.add(Uri.fromFile(file));
            paths.add(file.getPath());
            types.add((int) image.c);
        }
        String mime = mediaKinds == 1 ? "image/jpeg" : mediaKinds == 2 ? "video/mp4" : "*/*";
        Intent intent;
        if (count > 1) {
            intent = new Intent(Intent.ACTION_SEND_MULTIPLE);
            intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, streams);
            intent.putStringArrayListExtra("multiple_files", paths);
            intent.putIntegerArrayListExtra("multiple_types", types);
        } else {
            intent = new Intent(Intent.ACTION_SEND);
            intent.putExtra(Intent.EXTRA_STREAM, streams.get(0));
        }
        intent.setType(mime);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return intent;
    }

    public HashSet<d> copySelection() {
        LinkedHashSet<d> selection = new LinkedHashSet<>(selectedImages.size());
        selection.addAll(selectedImages);
        return selection;
    }
    /** Promotes cached records in the visible range, then trims the thumbnail cache to that range size for reuse after navigation. */
    public void retainVisibleThumbnails() {
        int first = imageGrid.getFirstVisible();
        int last = imageGrid.getLastVisible();
        for (int index = first; index < last; index++) {
            QuickApp.w.b(currentAlbum.e(index));
        }
        if (last > first) {
            QuickApp.w.b(last - first);
        }
    }
}
