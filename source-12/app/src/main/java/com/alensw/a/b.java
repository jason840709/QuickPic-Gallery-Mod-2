package com.alensw.a;

/** Persistent folder index with Rust-compatible cache records. */
class b extends com.alensw.b.c.g {
    public b(int i) {
        super(i);
    }

    protected com.alensw.a.a a(java.io.DataInputStream dataInputStream) throws java.io.IOException {
        return new com.alensw.a.a(dataInputStream.readInt(), -1);
    }

    @Override
    protected String a() {
        return "Integer";
    }

    public void a(com.alensw.a.e eVar) {
        super.a(eVar.getPath(), new com.alensw.a.a(eVar.e, eVar.i()));
    }

    protected void a(java.io.DataOutputStream dataOutputStream, com.alensw.a.a aVar) throws java.io.IOException {
        dataOutputStream.writeInt(aVar.a);
    }

    @Override
    protected void a(java.io.DataOutputStream dataOutputStream, Object obj) throws java.io.IOException {
        a(dataOutputStream, (com.alensw.a.a) obj);
    }

    public boolean a(String str, int i) {
        com.alensw.a.a aVar = (com.alensw.a.a) super.b(str);
        return (aVar != null && aVar.a == i && aVar.b == 0) ? false : true;
    }

    @Override
    protected Object b(java.io.DataInputStream dataInputStream) throws java.io.IOException {
        return a(dataInputStream);
    }

    @Override
    public final int quickpicFolderIndexValue(Object obj) {
        return ((com.alensw.a.a) obj).a;
    }

    @Override
    public final boolean quickpicFolderIndexWriter() {
        return getClass() == com.alensw.a.b.class;
    }
}
