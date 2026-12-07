package com.alensw.ui.c;
/** Supplies tile labels, cached thumbnails and selection overlays; converts viewport changes to existing thumbnail requests and routes item actions through the controller. */
class AlbumGridAdapter implements com.alensw.ui.view.aj {
    final com.alensw.ui.c.AlbumListController controller;
    private final java.util.GregorianCalendar dateCalendar = new java.util.GregorianCalendar();
    private final char[] dateBuffer = new char[32];
    private int lastScrollDirection;

    AlbumGridAdapter(com.alensw.ui.c.AlbumListController controller) {
        this.controller = controller;
    }

    private int formatYearMonth(char[] buffer, int year, int month) {
        int textOffset = formatDecimal(buffer, (year * 1000) + month, 0);
        buffer[buffer.length - 3] = '/';
        return textOffset;
    }

    private int formatDecimal(char[] buffer, int value, int minimumDigits) {
        int length = buffer.length;
        int writeOffset = length;
        while (value != 0) {
            int remainingDigits = value / 10;
            writeOffset--;
            buffer[writeOffset] = (char) ((value - (remainingDigits * 10)) + 48);
            value = remainingDigits;
        }
        while (length - writeOffset < minimumDigits) {
            writeOffset--;
            buffer[writeOffset] = '0';
        }
        return writeOffset;
    }

    private void quickpicOriginalThumbnailViewport(int first, int end, int direction) {
        boolean forward = true;
        if (this.controller.H != 2) {
            return;
        }
        if (direction != 0) {
            if (direction < 0) {
                forward = false;
            }
        } else if (this.lastScrollDirection < 0) {
            forward = false;
        }
        if (this.lastScrollDirection != direction) {
            this.lastScrollDirection = direction;
            io.github.jason840709.quickpic.QuickApp.t.a(false);
        }
        int visibleCount = end - first;
        for (int offset = 0; offset < visibleCount; offset++) {
            com.alensw.bean.CommonFolder folder = this.controller.currentFolder;
            int index = forward ? first + offset : (end - 1) - offset;
            com.alensw.bean.CommonFile file = folder.a(index);
            if (file != null && (file.c() & 1) != 0 && !this.controller.thumbnailCache.a(file)) {
                this.controller.requestThumbnail(file);
            }
        }
    }

    private boolean quickpicSearchFolder(int index) {
        com.alensw.ui.c.AlbumListController currentController = this.controller;
        if (currentController instanceof com.alensw.ui.c.dc) {
            return ((com.alensw.ui.c.dc) currentController).quickpicSearchFolder(index);
        }
        return false;
    }

    @Override
    public int getCount() {
        return this.controller.currentFolder.o();
    }

    @Override
    public java.lang.String getSectionLabel(int index) {
        com.alensw.bean.CommonFile file = this.controller.currentFolder.a(index);
        if (file != null) {
            return (this.controller.sortOrder == 3 || this.controller.sortOrder == 1) ? io.github.jason840709.quickpic.QuickApp.a(file.f() * 1000) : (this.controller.sortOrder == 7 || this.controller.sortOrder == 8) ? android.text.format.Formatter.formatFileSize(this.controller.C, file.d()) : this.controller.b(file.a());
        }
        return null;
    }

    @Override
    public void onViewportChanged(int first, int end, int direction) {
        quickpicOriginalThumbnailViewport(first, end, direction);
    }

    @Override
    public void setRangeSelected(int first, int end, boolean select) {
        while (first < end) {
            com.alensw.bean.CommonFile file = this.controller.currentFolder.a(first);
            if (file != null && (file.h() != 'D' || quickpicSearchFolder(first))) {
                if (select) {
                    this.controller.selectedFiles.add(file);
                } else {
                    this.controller.selectedFiles.remove(file);
                }
            }
            first++;
        }
        this.controller.imageGrid.b();
        this.controller.updateTitleAndCount();
    }

    @Override
    public void drawTileOverlay(int index, android.graphics.Canvas canvas, android.graphics.RectF bounds) {
        com.alensw.bean.CommonFile file = this.controller.currentFolder.a(index);
        if (file != null) {
            this.controller.dayLabelPaint.setColor((this.controller.C.U & 16777215) | (-872415232));
            canvas.drawRect(bounds, this.controller.dayLabelPaint);
            this.dateCalendar.setTimeInMillis(file.f() * 1000);
            int year = this.dateCalendar.get(1);
            int month = this.dateCalendar.get(2) + 1;
            int day = this.dateCalendar.get(5);
            char[] buffer = this.dateBuffer;
            float tileHeight = bounds.height();
            float dayTextSize = tileHeight / 2.0f;
            float monthTextSize = (2.0f * dayTextSize) / 7.0f;
            float labelGap = monthTextSize / 3.0f;
            this.controller.dayLabelPaint.setColor(this.controller.C.Y);
            this.controller.dayLabelPaint.setTextSize(dayTextSize);
            int dayTextOffset = formatDecimal(buffer, day, 2);
            float dayBaseline = bounds.top + ((tileHeight - ((dayTextSize + monthTextSize) + labelGap)) / 2.0f) + dayTextSize;
            canvas.drawText(buffer, dayTextOffset, buffer.length - dayTextOffset, bounds.centerX(), dayBaseline - this.controller.dayLabelPaint.descent(), this.controller.dayLabelPaint);
            this.controller.monthLabelPaint.setColor(this.controller.C.Y);
            this.controller.monthLabelPaint.setTextSize(monthTextSize);
            int monthTextOffset = formatYearMonth(buffer, year, month);
            canvas.drawText(buffer, monthTextOffset, buffer.length - monthTextOffset, bounds.centerX(), ((dayBaseline + monthTextSize) + labelGap) - this.controller.monthLabelPaint.descent(), this.controller.monthLabelPaint);
        }
    }

    @Override
    public void bindTile(int index, com.alensw.ui.view.ak tile) {
        com.alensw.bean.CommonFile file = this.controller.currentFolder.a(index);
        if (file != null) {
            int fileFlags = file.c();
            char mediaType = file.h();
            if ((fileFlags & 1) != 0) {
                tile.a = this.controller.thumbnailCache.quickpicAcquireThumbnail(file);
            } else {
                if (mediaType == 'D') {
                    tile.a = this.controller.getFolderPlaceholder();
                }
                if (tile.a != null) {
                    tile.a.l();
                }
            }
            boolean listMode = this.controller.browseMode == 2;
            if (mediaType != 'I' || listMode) {
                tile.c = file.a();
                java.lang.String subtitle = file.g();
                if (listMode) {
                    tile.d[0] = "";
                    tile.d[1] = subtitle;
                    if (subtitle == null) {
                        if (this.controller.sortOrder == 7 || this.controller.sortOrder == 8) {
                            tile.d[1] = android.text.format.Formatter.formatFileSize(this.controller.C, file.d());
                        } else {
                            tile.d[1] = io.github.jason840709.quickpic.QuickApp.b(1000 * file.f());
                        }
                    }
                } else {
                    tile.d[0] = subtitle;
                }
            }
            if (this.controller.imageGrid.d && this.controller.selectedFiles.contains(file)) {
                tile.b |= 2;
            }
            if ((134217728 & fileFlags) != 0) {
                tile.b |= 16;
            }
        }
    }

    @Override
    public void onItemClick(int index) {
        if (this.controller.H != 2) {
            return;
        }
        this.controller.currentFolder.quickpicCursor(index);
        com.alensw.bean.CommonFile file = this.controller.currentFolder.a(index);
        char mediaType = file.h();
        if (this.controller.imageGrid.d) {
            if (this.controller.selectedFiles.contains(file)) {
                this.controller.selectedFiles.remove(file);
            } else if (mediaType != 'D' || quickpicSearchFolder(index)) {
                this.controller.selectedFiles.add(file);
            }
            this.controller.imageGrid.d(index);
            if (this.controller.C.q() && this.controller.selectedFiles.isEmpty()) {
                this.controller.C.d(false);
                return;
            } else {
                this.controller.updateTitleAndCount();
                return;
            }
        }
        if (this.controller.pickMode != 0) {
            android.content.Intent intent = this.controller.C.getIntent();
            if (mediaType != 'I' || !intent.hasExtra("crop")) {
                this.controller.a(file.i(), file.b());
                return;
            }
            android.content.Intent cropIntent = new android.content.Intent(intent.getAction(), file.i());
            cropIntent.setClass(this.controller.C, io.github.jason840709.quickpic.CropActivity.class);
            cropIntent.putExtras(intent);
            com.alensw.ui.activity.a.a((android.app.Activity) this.controller.C, cropIntent, 2);
            return;
        }
        if (mediaType == 'D') {
            this.controller.openFolder((com.alensw.bean.CommonFolder) file);
        } else if (mediaType == 'I') {
            this.controller.openFolderViewer(false);
        } else if (mediaType == 'V') {
            com.alensw.ui.c.as.a(this.controller.C, file);
        }
    }

    @Override
    public void onItemLongClick(int index) {
        com.alensw.bean.CommonFile file;
        if (this.controller.H == 2 && this.controller.pickMode == 0 && (this.controller.currentFolder.c() & 2) != 0 && (file = this.controller.currentFolder.a(index)) != null) {
            if ((file.h() != 'D' || quickpicSearchFolder(index)) && !this.controller.C.q()) {
                this.controller.C.d(true);
                setRangeSelected(index, index + 1, true);
            }
        }
    }
}
