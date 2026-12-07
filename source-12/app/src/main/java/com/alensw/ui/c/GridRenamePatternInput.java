package com.alensw.ui.c;

import android.content.SharedPreferences;
import com.alensw.ui.a.s;

/** Persists the date placeholder pattern and starts the batch rename. */
class GridRenamePatternInput implements s {
    final SharedPreferences preferences;
    final ThumbnailGridController controller;

    GridRenamePatternInput(ThumbnailGridController grid, SharedPreferences sharedPreferences) {
        this.controller = grid;
        this.preferences = sharedPreferences;
    }

    @Override
    public void onTextConfirmed(String pattern) {
        if (pattern == null || pattern.length() <= 0) {
            return;
        }
        this.preferences.edit().putString("name_format", pattern).commit();
        this.controller.renameSelectionByPattern(pattern);
    }
}
