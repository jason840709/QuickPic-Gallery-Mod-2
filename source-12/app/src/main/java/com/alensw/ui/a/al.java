package com.alensw.ui.a;

import java.io.File;

class al implements s {
    final ak a;

    al(ak createFolder) {
        a = createFolder;
    }

    @Override
    public void onTextConfirmed(String text) {
        String name = com.alensw.b.l.b.a(text.trim(), '.');
        if (name.isEmpty()) return;
        File created = a.c.a(name);
        if (created != null) a.b.a(created);
    }
}
