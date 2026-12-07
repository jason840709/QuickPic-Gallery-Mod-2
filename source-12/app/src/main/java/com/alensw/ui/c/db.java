package com.alensw.ui.c;

class db implements android.nfc.NfcAdapter.CreateBeamUrisCallback {
    final com.alensw.ui.c.cx a;

    db(com.alensw.ui.c.cx cxVar) {
        this.a = cxVar;
    }

    @Override
    public android.net.Uri[] createBeamUris(android.nfc.NfcEvent nfcEvent) {
        return this.a.f();
    }
}
