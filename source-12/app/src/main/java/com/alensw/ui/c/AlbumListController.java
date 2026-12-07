package com.alensw.ui.c;

/** Binds CommonFolder results to the album grid and owns selection, content observation and load callbacks; folder loading and thumbnail references stay at the existing Java boundaries. */
public class AlbumListController extends com.alensw.ui.c.a {
    private java.lang.String rootDocumentId;
    private com.alensw.b.h.h folderPlaceholder;
     com.alensw.b.k.d folderLoadFuture;
    private java.util.Set excludedEntries;
     com.alensw.b.a.a thumbnailCache;
    private int transitionTopOffset;
    protected com.alensw.ui.view.ImageGridView imageGrid;
    protected android.view.ViewGroup messageBar;
    protected android.widget.TextView messageText;
    protected int pickMode;
    protected int browseMode;
    protected int sortOrder;
    protected boolean useWideThumbnails;
    protected boolean isLocalFolder;
    protected boolean isRootFolder;
    protected boolean supportsSorting;
    protected boolean showDateTiles;
    protected boolean viewerOpen;
    protected int placeholderStyle;
    protected int thumbnailWidth;
    protected int thumbnailHeight;
    protected com.alensw.bean.CommonFolder currentFolder;
    public static final java.util.HashMap savedScrollPositions = new java.util.HashMap(16);
    public static final com.alensw.b.k.a folderLoadExecutor = new com.alensw.b.k.a(2, 3, 8, 5);
    protected boolean refreshOnResume = true;
    protected final java.util.LinkedHashSet selectedFiles = new java.util.LinkedHashSet(256);
    protected final android.graphics.Paint dayLabelPaint = new android.graphics.Paint(1);
    protected final android.graphics.Paint monthLabelPaint = new android.graphics.Paint(1);
    private final android.graphics.Rect contentInsets = new android.graphics.Rect();
    private final com.alensw.a.aj thumbnailCallback = new com.alensw.ui.c.AlbumThumbnailCallback(this);
    private final com.alensw.ui.view.aj gridAdapter = new com.alensw.ui.c.AlbumGridAdapter(this);
     final java.lang.Runnable refreshRunnable = new com.alensw.ui.c.AlbumRefreshRunnable(this);
    private final android.database.ContentObserver folderObserver = new com.alensw.ui.c.AlbumContentObserver(this, this.b);
    private final com.alensw.a.az folderLoadCallback = new com.alensw.ui.c.AlbumLoadCallback(this);

    public static android.content.Intent createFolderIntent(com.alensw.bean.CommonFolder folder, boolean isRoot, java.lang.String rootId) {
        android.content.Intent intent = new android.content.Intent();
        intent.setData(folder.i());
        intent.putExtra("QuickPic.folder", folder);
        intent.putExtra("QuickPic.is_root", isRoot);
        if (rootId != null) {
            intent.putExtra("QuickPic.root_id", rootId);
        }
        return intent;
    }

    

    

    

    

    

    

     void createChildFolder(java.lang.String name) {
        new com.alensw.ui.c.AlbumCreateFolderTask(this, this.C, g(io.quickpic.eink.R.string.add), 0, this.C.getContentResolver(), this.currentFolder.i(), name).c();
    }

    private void promptNewFolder() throws android.content.res.Resources.NotFoundException {
        com.alensw.ui.a.f.a(this.C, io.quickpic.eink.R.string.new_folder, "", (java.lang.CharSequence) null, new com.alensw.ui.c.AlbumNewFolderInput(this));
    }

    private void pickFilesForUpload() {
        android.content.Intent intent = new android.content.Intent("io.quickpic.eink.action.PICK_MULTIPLE");
        intent.setComponent(new android.content.ComponentName(this.C.getPackageName(), io.github.jason840709.quickpic.GalleryActivity.class.getName()));
        com.alensw.ui.activity.a.a((android.app.Activity) this.C, intent, 1);
    }

     void invalidateFolderThumbnail() {
        if (this.currentFolder == null || (this.currentFolder.c() & 1) == 0) {
            return;
        }
        if (this.H == 2) {
            this.thumbnailCache.c(this.currentFolder);
        }
        io.github.jason840709.quickpic.QuickApp.r.invalidatePath(this.currentFolder.i().toString());
    }

    @Override
    public long animateTransition(boolean entering, android.graphics.RectF anchor) {
        return this.imageGrid.a(entering, this.C.b(entering), anchor);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (this.transitionTopOffset != 0) {
            this.D.setPadding(this.D.getPaddingLeft(), this.D.getPaddingTop() - this.transitionTopOffset, this.D.getPaddingRight(), this.D.getPaddingBottom());
            this.transitionTopOffset = 0;
        }
        this.imageGrid.setHorizontal(android.preference.PreferenceManager.getDefaultSharedPreferences(this.C).getBoolean("horizontal_scroll", this.imageGrid.c));
        if (a(this.pickMode)) {
            if (this.supportsSorting) {
                this.currentFolder.s();
            }
            this.thumbnailCache.c();
        }
        this.viewerOpen = false;
        if (this.refreshOnResume) {
            this.refreshOnResume = false;
            reloadFolder();
        } else {
            this.imageGrid.requestLayout();
        }
        updateSelectionMode();
    }

    @Override
    public void onContentInsetsChanged(int left, int top, int right, int bottom) {
        super.onContentInsetsChanged(left, top, right, bottom);
        this.C.a(this.contentInsets);
        this.imageGrid.setPadding(this.contentInsets.left, this.contentInsets.top, this.contentInsets.right, this.contentInsets.bottom);
        if (this.messageBar != null) {
            this.messageBar.setPadding(this.contentInsets.left, this.contentInsets.top, this.contentInsets.right, 0);
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, android.content.Intent result) {
    }

    protected void performFileAction(int actionId, com.alensw.bean.CommonFile file) {
        if (this.currentFolder.a(this.currentFolder.quickpicCursor()) != file) {
            this.currentFolder.quickpicCursor(this.currentFolder.a(file));
        }
        if (file.h() == 'D') {
        }
        android.view.View anchor = this.C.c(actionId);
        switch (actionId) {
            case io.quickpic.eink.R.id.details:
                new com.alensw.ui.c.df(this.C, file, null).a(java.lang.Integer.toString(this.currentFolder.quickpicCursor() + 1) + "/" + this.currentFolder.o(), new com.alensw.ui.c.AlbumDateEditCallback(this, file));
                break;
            case io.quickpic.eink.R.id.edit:
                new com.alensw.ui.c.df(this.C, file, null).a(anchor, (android.os.Bundle) null);
                break;
            case io.quickpic.eink.R.id.set_as:
                new com.alensw.ui.c.df(this.C, file, null).b(anchor, null);
                break;
            case io.quickpic.eink.R.id.show_in_map:
                new com.alensw.ui.c.df(this.C, file, null).b(anchor);
                break;
        }
    }

    @Override
    public void onCreate(android.os.Bundle state) {
        super.onCreate(state);
        super.h(io.quickpic.eink.R.layout.browser);
        this.currentFolder = (com.alensw.bean.CommonFolder) this.E.getParcelableExtra("QuickPic.folder");
        if (this.currentFolder == null) {
            E();
            return;
        }
        this.thumbnailCache = io.github.jason840709.quickpic.QuickApp.w;
        this.isLocalFolder = !com.alensw.b.j.a.c(this.currentFolder.i());
        this.isRootFolder = this.E.getBooleanExtra("QuickPic.is_root", false);
        this.rootDocumentId = this.E.getStringExtra("QuickPic.root_id");
        if (this.rootDocumentId == null) {
            this.rootDocumentId = com.alensw.b.j.a.d(this.C.getContentResolver(), this.currentFolder.i());
        }
        int folderFlags = this.currentFolder.c();
        this.useWideThumbnails = (Integer.MIN_VALUE & folderFlags) != 0;
        this.supportsSorting = (268435456 & folderFlags) == 0;
        this.showDateTiles = (134217728 & folderFlags) != 0;
        if (this.isLocalFolder && this.isRootFolder && !this.useWideThumbnails) {
            this.isRootFolder = false;
        }
        if (this.showDateTiles) {
            android.graphics.Typeface monthTypeface = android.graphics.Typeface.create("sans-serif-light", 0);
            if (monthTypeface != null) {
                this.monthLabelPaint.setTypeface(monthTypeface);
            }
            android.graphics.Typeface dayTypeface = android.graphics.Typeface.create("sans-serif-thin", 0);
            if (dayTypeface != null) {
                this.dayLabelPaint.setTypeface(dayTypeface);
            } else if (monthTypeface != null) {
                this.dayLabelPaint.setTypeface(monthTypeface);
            }
        }
        this.dayLabelPaint.setTextAlign(android.graphics.Paint.Align.CENTER);
        this.monthLabelPaint.setTextAlign(android.graphics.Paint.Align.CENTER);
        // Select the title setter, not a.b(String), which strips a file extension.
        b((CharSequence) this.currentFolder.a());
        java.lang.String subtitle = this.currentFolder.g();
        if (subtitle == null || subtitle.length() <= 0) {
            subtitle = null;
        }
        c((java.lang.CharSequence) subtitle);
        this.pickMode = com.alensw.ui.activity.p.b(this.E);
        this.c = (android.view.ViewGroup) f(io.quickpic.eink.R.id.bottom_bar);
        this.imageGrid = (com.alensw.ui.view.ImageGridView) f(io.quickpic.eink.R.id.grid);
        this.imageGrid.setFastScrollEnabled(true);
        this.imageGrid.setSpaceWidth((io.github.jason840709.quickpic.QuickApp.h / 320) * 2);
        this.currentFolder.l = com.alensw.a.q.a(this.C).a(this.currentFolder);
        this.browseMode = this.currentFolder.k();
        this.sortOrder = this.currentFolder.l();
        applyBrowseMode(this.browseMode);
        this.currentFolder.a(this.C.getContentResolver(), this.folderObserver);
        com.alensw.ui.c.a.a(this.C, this.isLocalFolder ? "local" : "cloud");
    }

    public void shareSelection(android.view.View anchor) {
        android.content.Intent shareIntent = createSelectionShareIntent();
        if (shareIntent == null) {
            return;
        }
        if (!"android.intent.action.SEND".equals(shareIntent.getAction())) {
            com.alensw.ui.c.cx activity = this.C;
            activity.a(shareIntent);
            com.alensw.jni.ModernShare.show(activity, shareIntent);
        } else {
            android.net.Uri uri = (android.net.Uri) shareIntent.getParcelableExtra("android.intent.extra.STREAM");
            if (uri != null) {
                new com.alensw.ui.c.df(this.C, uri, (char) 0, shareIntent.getType(), null).a(anchor);
            }
        }
    }

    public void requestThumbnail(com.alensw.bean.CommonFile file) {
        io.github.jason840709.quickpic.QuickApp.t.a(file, this.useWideThumbnails, this.thumbnailCallback);
    }

    public void openFolder(com.alensw.bean.CommonFolder folder) {
        this.C.a(com.alensw.ui.c.AlbumListController.class, createFolderIntent(folder, false, this.rootDocumentId), (android.os.Bundle) null);
    }

    public void showMessage(java.lang.CharSequence message) {
        if (this.messageBar == null) {
            this.messageBar = (android.view.ViewGroup) android.view.View.inflate(this.C, io.quickpic.eink.R.layout.message_bar, null);
            ((android.view.ViewGroup) this.D).addView(this.messageBar, -1, -2);
            this.messageText = (android.widget.TextView) this.messageBar.findViewById(io.quickpic.eink.R.id.message);
            android.widget.ImageView closeButton = (android.widget.ImageView) this.messageBar.findViewById(io.quickpic.eink.R.id.message_close);
            closeButton.setImageDrawable(com.alensw.b.l.b.a(F(), io.quickpic.eink.R.raw.ic_menu_cancel, this.messageText.getTextColors().getDefaultColor()));
            closeButton.setOnClickListener(new com.alensw.ui.c.AlbumMessageDismissListener(this));
        }
        this.messageText.setText(message);
        if (this.messageBar.getVisibility() != 0) {
            this.messageBar.setPadding(this.contentInsets.left, this.contentInsets.top, this.contentInsets.right, 0);
            this.messageBar.setVisibility(0);
            this.messageBar.startAnimation(this.C.c(true));
        }
    }

    public void removeFiles(java.util.Collection removedFiles) {
        java.util.Iterator removedIterator = removedFiles.iterator();
        while (removedIterator.hasNext()) {
            io.github.jason840709.quickpic.QuickApp.w.c(removedIterator.next());
        }
        this.selectedFiles.removeAll(removedFiles);
        this.currentFolder.a(removedFiles);
        this.imageGrid.requestLayout();
    }

    public void moveSelectionToFolder(java.util.HashSet selection, android.net.Uri destination) {
        int selectionCount = selection.size();
        if (selectionCount == 0) {
            return;
        }
        android.net.Uri sourceFolderUri = this.currentFolder.i();
        if (sourceFolderUri.equals(destination)) {
            return;
        }
        releaseGridResources(false);
        com.alensw.a.ThumbnailDiskCache diskCache = io.github.jason840709.quickpic.QuickApp.r;
        new com.alensw.ui.c.AlbumMoveTask(this, this.C, g(io.quickpic.eink.R.string.move_to), selectionCount, selection, this.C.getContentResolver(), sourceFolderUri, destination, diskCache, new java.util.ArrayList(selectionCount)).c();
    }
    /** Saves folder scroll state, removes deferred grid callbacks and clears pending thumbnail work; keeps visible cached entries unless cache clearing was requested. */
    public void releaseGridResources(boolean clearCache) {
        savedScrollPositions.put(this.currentFolder.i(), java.lang.Float.valueOf(this.imageGrid.getScrollPos()));
        this.imageGrid.c();
        io.github.jason840709.quickpic.QuickApp.t.a(true);
        if (clearCache) {
            this.thumbnailCache.c();
        } else {
            retainVisibleThumbnails();
        }
    }

    @Override
    @android.annotation.TargetApi(11)
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        if (this.imageGrid.d) {
            return false;
        }
        com.alensw.b.g.b.a(this.C, io.quickpic.eink.R.menu.common_folder, menu);
        if (this.pickMode == 0) {
            a(menu, io.quickpic.eink.R.id.search, 2);
            a(menu, io.quickpic.eink.R.id.slideshow, 2);
        }
        android.net.Uri folderUri = this.currentFolder.i();
        if ((this.currentFolder.c() & 8) != 0) {
            a(menu, io.quickpic.eink.R.id.add, 1);
        } else {
            menu.removeItem(io.quickpic.eink.R.id.add);
        }
        a(menu, io.quickpic.eink.R.id.search, this.isRootFolder && this.isLocalFolder);
        a(menu, io.quickpic.eink.R.id.sort, this.supportsSorting);
        a(menu, io.quickpic.eink.R.id.settings, this.isRootFolder);
        if (!com.alensw.b.j.a.d(folderUri)) {
            menu.removeItem(io.quickpic.eink.R.id.desktop_link);
        }
        return true;
    }

    @Override
    @android.annotation.TargetApi(11)
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        boolean reverseSort;
        int selectedSortItem;
        int itemId = item.getItemId();
        android.view.View anchor = this.C.c(itemId);
        int selectionCount = this.selectedFiles.size();
        int previousViewFlags = this.currentFolder.l;
        int creationSortMode = com.alensw.jni.DateSort.creationModeForItem(item, this.sortOrder);
        if (creationSortMode >= 0) {
            this.sortOrder = creationSortMode;
        } else {
            if (itemId == 16908319 && (this instanceof com.alensw.ui.c.dc) && ((com.alensw.ui.c.dc) this).quickpicSearchSelectAll()) {
                return true;
            }
            switch (itemId) {
                case 16908319:
                    if (this.imageGrid.d) {
                        if (this.selectedFiles.size() < this.currentFolder.o()) {
                            this.selectedFiles.addAll(this.currentFolder.p());
                        } else {
                            this.selectedFiles.clear();
                        }
                        this.imageGrid.b();
                        if (this.C.q()) {
                            this.C.a((java.lang.CharSequence) (java.lang.Integer.toString(this.selectedFiles.size()) + "/" + this.currentFolder.o()), false);
                            break;
                        }
                    }
                    break;
                case io.quickpic.eink.R.id.share:
                    shareSelection(anchor);
                    break;
                case io.quickpic.eink.R.id.add:
                    promptNewFolder();
                    break;
                case io.quickpic.eink.R.id.details:
                case io.quickpic.eink.R.id.edit:
                case io.quickpic.eink.R.id.set_as:
                case io.quickpic.eink.R.id.show_in_map:
                    if (this.selectedFiles.size() > 0) {
                        performFileAction(itemId, (com.alensw.bean.CommonFile) this.selectedFiles.iterator().next());
                        break;
                    }
                    break;
                case io.quickpic.eink.R.id.browse_mode:
                    com.alensw.b.g.b.a(this.C, anchor, new com.alensw.ui.c.AlbumBrowseModeMenu(this));
                    break;
                case io.quickpic.eink.R.id.browse_grid:
                    this.browseMode = 0;
                    break;
                case io.quickpic.eink.R.id.browse_list:
                    this.browseMode = 2;
                    break;
                case io.quickpic.eink.R.id.delete:
                    com.alensw.ui.activity.a.a(this.C, selectionCount, anchor, new com.alensw.ui.c.AlbumDeleteConfirmation(this));
                    break;
                case io.quickpic.eink.R.id.download:
                    downloadSelection();
                    break;
                case io.quickpic.eink.R.id.move_to:
                    if (!this.isLocalFolder) {
                        moveRemoteSelection();
                        break;
                    } else if (!a || !d()) {
                        a(copySelection(), itemId == io.quickpic.eink.R.id.copy_to, new com.alensw.ui.c.AlbumTransferCallback(this));
                        break;
                    }
                    break;
                case io.quickpic.eink.R.id.search:
                    if (this.isLocalFolder && this.rootDocumentId != null) {
                        c(this.rootDocumentId);
                        break;
                    }
                    break;
                case io.quickpic.eink.R.id.slideshow:
                    openFolderViewer(true);
                    break;
                case io.quickpic.eink.R.id.upload:
                    pickFilesForUpload();
                    break;
                case io.quickpic.eink.R.id.sort:
                    switch (this.sortOrder) {
                        case 1:
                            reverseSort = false;
                            selectedSortItem = io.quickpic.eink.R.id.sort_by_date;
                            break;
                        case 2:
                            reverseSort = true;
                            selectedSortItem = io.quickpic.eink.R.id.sort_by_name;
                            break;
                        case 3:
                            reverseSort = true;
                            selectedSortItem = io.quickpic.eink.R.id.sort_by_date;
                            break;
                        case 4:
                            reverseSort = false;
                            selectedSortItem = io.quickpic.eink.R.id.sort_by_name;
                            break;
                        case 5:
                        case 6:
                        default:
                            reverseSort = false;
                            selectedSortItem = 0;
                            break;
                        case 7:
                            reverseSort = true;
                            selectedSortItem = io.quickpic.eink.R.id.sort_by_size;
                            break;
                        case 8:
                            reverseSort = false;
                            selectedSortItem = io.quickpic.eink.R.id.sort_by_size;
                            break;
                    }
                    int currentSortOrder = this.sortOrder;
                    com.alensw.ui.activity.a.a(this.C, anchor, new int[]{io.quickpic.eink.R.id.sort_by_name, io.quickpic.eink.R.id.sort_by_date, io.quickpic.eink.R.id.sort_by_size}, com.alensw.jni.DateSort.selected(currentSortOrder, selectedSortItem), com.alensw.jni.DateSort.reverse(currentSortOrder, reverseSort));
                    break;
                case io.quickpic.eink.R.id.desktop_link:
                    int fileCount = this.currentFolder.o();
                    int fileIndex = 0;
                    while (true) {
                        if (fileIndex < fileCount) {
                            com.alensw.bean.CommonFile candidate = this.currentFolder.a(fileIndex);
                            if (candidate != null && (candidate.c() & 1) != 0) {
                                a(this.currentFolder.a(), this.currentFolder.i(), this.currentFolder.b(fileIndex));
                                break;
                            } else {
                                fileIndex++;
                            }
                        } else {
                            break;
                        }
                    }
                    break;
                case io.quickpic.eink.R.id.rotate:
                    com.alensw.ui.activity.a.c(this.C, anchor);
                    break;
                case io.quickpic.eink.R.id.select:
                    if ((this.currentFolder.c() & 2) != 0 && !this.C.q()) {
                        this.C.d(true);
                        updateTitleAndCount();
                        break;
                    }
                    break;
                case io.quickpic.eink.R.id.copy_to:
                    break;
                case io.quickpic.eink.R.id.rotate_left:
                    rotateSelection(-90);
                    break;
                case io.quickpic.eink.R.id.rotate_right:
                    rotateSelection(90);
                    break;
                case io.quickpic.eink.R.id.rotate_180:
                    rotateSelection(180);
                    break;
                case io.quickpic.eink.R.id.sort_by_name:
                    this.sortOrder = this.sortOrder == 2 ? 4 : 2;
                    break;
                case io.quickpic.eink.R.id.sort_by_date:
                    this.sortOrder = this.sortOrder == 1 ? 3 : 1;
                    break;
                case io.quickpic.eink.R.id.sort_by_size:
                    this.sortOrder = this.sortOrder == 7 ? 8 : 7;
                    break;
                default:
                    return super.onOptionsItemSelected(item);
            }
        }
        int updatedViewFlags = com.alensw.bean.CommonFolder.a(this.browseMode, this.sortOrder);
        if (updatedViewFlags == previousViewFlags) {
            return true;
        }
        int previousBrowseMode = this.currentFolder.k();
        int previousSortOrder = this.currentFolder.l();
        this.currentFolder.l = updatedViewFlags;
        com.alensw.a.q.a(this.C).b(this.currentFolder);
        if (this.browseMode != previousBrowseMode) {
            this.browseMode = this.currentFolder.k();
            applyBrowseMode(this.browseMode);
            int width = this.imageGrid.getWidth();
            int height = this.imageGrid.getHeight();
            if (width > 0 && height > 0) {
                this.imageGrid.a(true, this.C.b(true), new android.graphics.RectF(width / 4, height / 4, (width * 3) / 4, (height * 3) / 4));
            }
        }
        if (this.sortOrder == previousSortOrder) {
            return true;
        }
        this.sortOrder = this.currentFolder.l();
        releaseGridResources(false);
        this.currentFolder.s();
        reloadFolder();
        return true;
    }

    @Override
    public void onPause() {
        super.onPause();
        releaseGridResources(false);
    }

    protected void applyBrowseMode(int browseMode) {
        int textMode;
        switch (browseMode) {
            case 2:
                int[] listThumbnailSize = e();
                this.thumbnailWidth = listThumbnailSize[0];
                this.thumbnailHeight = listThumbnailSize[1];
                this.placeholderStyle = 0;
                textMode = 2;
                break;
            default:
                this.thumbnailWidth = this.useWideThumbnails ? io.github.jason840709.quickpic.QuickApp.r.albumCoverWidth : io.github.jason840709.quickpic.QuickApp.r.thumbnailWidth;
                this.thumbnailHeight = this.useWideThumbnails ? io.github.jason840709.quickpic.QuickApp.r.albumCoverHeight : io.github.jason840709.quickpic.QuickApp.r.thumbnailHeight;
                this.placeholderStyle = 0;
                textMode = 1;
                break;
        }
        if (this.folderPlaceholder != null) {
            this.folderPlaceholder.m();
            this.folderPlaceholder = null;
        }
        this.imageGrid.a(this.gridAdapter, this.thumbnailWidth, this.thumbnailHeight);
        this.imageGrid.a(textMode, this.useWideThumbnails);
    }

    @Override
    public void onViewerResult(android.content.Intent intent) {
        android.net.Uri viewerUri;
        if (intent != null && this.currentFolder != null && (viewerUri = intent.getData()) != null) {
            if (!viewerUri.equals(this.currentFolder.b(this.currentFolder.quickpicCursor()))) {
                this.currentFolder.quickpicCursor(this.currentFolder.a(viewerUri));
            }
            this.imageGrid.c(this.currentFolder.quickpicCursor());
        }
        com.alensw.bean.CommonFile currentFile = this.currentFolder.a(this.currentFolder.quickpicCursor());
        if (this.isLocalFolder && (currentFile instanceof com.alensw.bean.CommonFolder) && ((com.alensw.bean.CommonFolder) currentFile).n()) {
            this.currentFolder.c(this.currentFolder.quickpicCursor());
            this.imageGrid.requestLayout();
        }
    }

    @Override
    public void onSaveInstanceState(android.os.Bundle state) {
    }

    public void openFolderViewer(boolean slideshow) {
        if (slideshow) {
            this.currentFolder.quickpicCursor(-1);
        }
        com.alensw.bean.CommonFolder viewerFolder = this.currentFolder.a(false);
        viewerFolder.a(this.currentFolder, false);
        if (viewerFolder.o() == this.currentFolder.o()) {
            viewerFolder = this.currentFolder;
        }
        if (viewerFolder.n() && slideshow && this.isLocalFolder) {
            int folderIndex = 0;
            com.alensw.bean.CommonFolder lastEmptyFolder = viewerFolder;
            while (true) {
                if (folderIndex >= this.currentFolder.o()) {
                    viewerFolder = lastEmptyFolder;
                    break;
                }
                com.alensw.bean.CommonFile candidate = this.currentFolder.a(folderIndex);
                if (candidate instanceof com.alensw.bean.CommonFolder) {
                    viewerFolder = (com.alensw.bean.CommonFolder) candidate;
                    if (!viewerFolder.n()) {
                        break;
                    } else {
                        lastEmptyFolder = viewerFolder;
                    }
                }
                folderIndex++;
            }
        }
        if (viewerFolder.n()) {
            return;
        }
        if (this.C.s()) {
            this.transitionTopOffset = 0;
        } else {
            int[] screenLocation = new int[2];
            android.view.View rootView = this.D;
            rootView.getLocationOnScreen(screenLocation);
            rootView.setPadding(rootView.getPaddingLeft(), rootView.getPaddingTop() + screenLocation[1], rootView.getPaddingRight(), rootView.getPaddingBottom());
            this.transitionTopOffset = screenLocation[1];
        }
        this.viewerOpen = true;
        this.C.a(com.alensw.ui.c.as.class, com.alensw.ui.c.as.a(viewerFolder, slideshow), (android.os.Bundle) null);
    }

    @Override
    public boolean onPrepareOptionsMenu(android.view.Menu menu) {
        return !this.imageGrid.d;
    }

    @Override
    protected java.lang.String getAnalyticsScreenName() {
        int accountSeparator;
        return this.isLocalFolder ? "local" : (this.rootDocumentId == null || (accountSeparator = this.rootDocumentId.lastIndexOf(64)) >= this.rootDocumentId.length() + (-1)) ? super.getAnalyticsScreenName() : this.rootDocumentId.substring(accountSeparator + 1);
    }

    public void rotateSelection(int degrees) {
        java.util.HashSet selection = copySelection();
        int selectionCount = selection.size();
        if (selectionCount == 0) {
            return;
        }
        releaseGridResources(false);
        new com.alensw.ui.c.AlbumRotateTask(this, this.C, g(io.quickpic.eink.R.string.rotate) + ": " + degrees, selectionCount, selection, degrees).c();
    }

    @Override
    @android.annotation.TargetApi(11)
    protected boolean onCreateSelectionMenu(android.view.Menu menu) {
        com.alensw.b.g.b.a(this.C, this.isLocalFolder ? io.quickpic.eink.R.menu.picture : io.quickpic.eink.R.menu.picture, menu);
        menu.add(0, 16908319, 0, 17039373);
        if (com.alensw.ui.activity.ao.F) {
            for (int itemIndex = menu.size() - 1; itemIndex >= 0; itemIndex--) {
                menu.getItem(itemIndex).setShowAsAction(0);
            }
        }
        if (this.isLocalFolder) {
            a(menu, io.quickpic.eink.R.id.share, 2);
            a(menu, io.quickpic.eink.R.id.delete, 2);
            a(menu, io.quickpic.eink.R.id.rotate, 2);
            menu.removeItem(io.quickpic.eink.R.id.rename);
            menu.removeItem(io.quickpic.eink.R.id.slideshow);
            menu.removeItem(io.quickpic.eink.R.id.settings);
        } else {
            a(menu, io.quickpic.eink.R.id.download, 2);
            a(menu, io.quickpic.eink.R.id.delete, 2);
            int folderFlags = this.currentFolder.c();
            if ((folderFlags & 8) == 0 || (folderFlags & 2) == 0) {
                menu.removeItem(io.quickpic.eink.R.id.move_to);
            }
        }
        this.selectedFiles.clear();
        this.imageGrid.setMultiSelect(true);
        return true;
    }

    @Override
    protected boolean onPrepareSelectionMenu(android.view.Menu menu) {
        int selectionCount = this.selectedFiles.size();
        if (this.isLocalFolder) {
            char selectedMediaType = selectionCount == 1 ? ((com.alensw.bean.CommonFile) this.selectedFiles.iterator().next()).h() : (char) 0;
            boolean singleImage = selectedMediaType == 'I';
            a(menu, io.quickpic.eink.R.id.rotate, selectedMediaType != 'D');
            a(menu, io.quickpic.eink.R.id.details, selectedMediaType == 'I' || selectedMediaType == 'V');
            a(menu, io.quickpic.eink.R.id.edit, singleImage);
            a(menu, io.quickpic.eink.R.id.set_as, singleImage);
            a(menu, io.quickpic.eink.R.id.show_in_map, singleImage);
        }
        menu.findItem(16908319).setTitle(selectionCount == this.imageGrid.getCount() ? io.quickpic.eink.R.string.deselect_all : 17039373);
        return true;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        android.content.ContentResolver contentResolver = this.C.getContentResolver();
        this.currentFolder.b(contentResolver, this.folderObserver);
        this.currentFolder.b(contentResolver);
        this.b.removeCallbacks(this.refreshRunnable);
        if (this.folderLoadFuture != null) {
            this.folderLoadFuture.cancel(false);
            this.folderLoadFuture = null;
        }
        if (this.folderPlaceholder != null) {
            this.folderPlaceholder.m();
            this.folderPlaceholder = null;
        }
    }

    @Override
    public android.graphics.RectF getTransitionBounds() {
        android.graphics.RectF bounds = new android.graphics.RectF();
        this.imageGrid.c(this.currentFolder.quickpicCursor());
        if (this.currentFolder.a(this.currentFolder.quickpicCursor()).h() == 'I') {
            this.imageGrid.a(this.currentFolder.quickpicCursor());
        }
        if (this.currentFolder.quickpicCursor() < 0 || !this.imageGrid.b(this.currentFolder.quickpicCursor(), bounds)) {
            return super.getTransitionBounds();
        }
        bounds.offset(0.0f, this.transitionTopOffset);
        return bounds;
    }

    @Override
    public void clearTransitionHighlight() {
        this.imageGrid.a(-1);
        super.clearTransitionHighlight();
    }

    @Override
    protected android.net.Uri[] getSelectionUris() {
        return collectSelectionUris();
    }

    @Override
    protected void onSelectionModeFinished() {
        this.selectedFiles.clear();
        this.imageGrid.setMultiSelect(false);
        updateTitleAndCount();
    }

    protected boolean updateSelectionMode() {
        if (this.C.q() && this.selectedFiles.isEmpty()) {
            this.C.d(false);
        }
        return updateTitleAndCount() > 0;
    }

    protected int updateTitleAndCount() {
        int fileCount = this.currentFolder.o();
        if (this.imageGrid.d) {
            java.lang.CharSequence selectionTitle = java.lang.Integer.toString(this.selectedFiles.size()) + "/" + fileCount;
            if (this.C.q()) {
                this.C.a(selectionTitle, true);
            } else {
                b(selectionTitle);
            }
        } else {
            java.lang.String folderTitle = this.currentFolder.a();
            if (fileCount > 0 && ((!this.isLocalFolder || !this.isRootFolder) && !this.showDateTiles)) {
                folderTitle = folderTitle + " (" + fileCount + ")";
            }
            b((java.lang.CharSequence) folderTitle);
        }
        return fileCount;
    }
    /** Restores saved scroll state when available and starts at most one folder-load future; the existing handler callback applies its results to the grid. */
    public void reloadFolder() {
        java.lang.Float savedPosition;
        if (!this.currentFolder.n() && (savedPosition = (java.lang.Float) savedScrollPositions.remove(this.currentFolder.i())) != null) {
            this.imageGrid.setScrollPos(savedPosition.floatValue());
        }
        if (this.folderLoadFuture == null) {
            c(true);
            this.imageGrid.setEmptyText(g(io.quickpic.eink.R.string.loading));
            this.folderLoadFuture = folderLoadExecutor.a(new com.alensw.a.av(this.C.getContentResolver(), this.currentFolder, false, this.excludedEntries, this.b, this.folderLoadCallback));
        }
    }

    public void deleteSelection() {
        java.util.HashSet selection = copySelection();
        int selectionCount = selection.size();
        if (selectionCount == 0) {
            return;
        }
        releaseGridResources(false);
        com.alensw.a.ThumbnailDiskCache diskCache = io.github.jason840709.quickpic.QuickApp.r;
        new com.alensw.ui.c.AlbumDeleteTask(this, this.C, g(io.quickpic.eink.R.string.delete), selectionCount, selection, this.C.getContentResolver(), diskCache, new java.util.ArrayList(selectionCount)).c();
    }

    public void downloadSelection() {
    }

    public void moveRemoteSelection() {
    }

    public android.net.Uri[] collectSelectionUris() {
        int selectionCount = this.selectedFiles.size();
        if (selectionCount == 0) {
            return null;
        }
        android.net.Uri[] selectedUris = new android.net.Uri[selectionCount];
        java.util.Iterator selectionIterator = this.selectedFiles.iterator();
        int selectionIndex = 0;
        while (selectionIterator.hasNext()) {
            selectedUris[selectionIndex] = ((com.alensw.bean.CommonFile) selectionIterator.next()).i();
            selectionIndex++;
        }
        return selectedUris;
    }

    public android.content.Intent createSelectionShareIntent() {
        android.content.Intent shareIntent;
        int selectionCount = this.selectedFiles.size();
        if (selectionCount == 0) {
            return null;
        }
        java.util.ArrayList<android.net.Uri> streams = new java.util.ArrayList<>(selectionCount);
        java.util.Iterator selectionIterator = this.selectedFiles.iterator();
        int mediaKinds = 0;
        while (selectionIterator.hasNext()) {
            com.alensw.bean.CommonFile selectedFile = (com.alensw.bean.CommonFile) selectionIterator.next();
            if (selectedFile.h() == 'I') {
                mediaKinds |= 1;
            } else if (selectedFile.h() == 'V') {
                mediaKinds |= 2;
            }
            streams.add(selectedFile.i());
        }
        java.lang.String mimeType = mediaKinds == 1 ? "image/jpeg" : mediaKinds == 2 ? "video/mp4" : "*/*";
        if (selectionCount > 1) {
            shareIntent = new android.content.Intent("android.intent.action.SEND_MULTIPLE");
            shareIntent.putParcelableArrayListExtra("android.intent.extra.STREAM", streams);
        } else {
            android.content.Intent singleShareIntent = new android.content.Intent("android.intent.action.SEND");
            singleShareIntent.putExtra("android.intent.extra.STREAM", streams.get(0));
            shareIntent = singleShareIntent;
        }
        shareIntent.setType(mimeType);
        shareIntent.addFlags(1);
        return shareIntent;
    }

    protected com.alensw.b.h.h getFolderPlaceholder() {
        if (this.folderPlaceholder == null) {
            this.folderPlaceholder = com.alensw.a.p.a(F(), this.placeholderStyle, this.thumbnailWidth, this.thumbnailHeight, this.C.U);
        }
        return this.folderPlaceholder;
    }

    public java.util.HashSet copySelection() {
        java.util.LinkedHashSet selection = new java.util.LinkedHashSet(this.selectedFiles.size());
        selection.addAll(this.selectedFiles);
        return selection;
    }
    /** Promotes visible folder entries in the thumbnail cache and trims older entries to the visible range size. */
    public void retainVisibleThumbnails() {
        int firstVisible = this.imageGrid.getFirstVisible();
        int lastVisible = this.imageGrid.getLastVisible();
        for (int visibleIndex = firstVisible; visibleIndex < lastVisible; visibleIndex++) {
            this.thumbnailCache.b(this.currentFolder.a(visibleIndex));
        }
        if (lastVisible > firstVisible) {
            this.thumbnailCache.b(lastVisible - firstVisible);
        }
    }
}
