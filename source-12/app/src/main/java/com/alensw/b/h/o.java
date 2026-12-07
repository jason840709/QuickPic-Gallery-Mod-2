package com.alensw.b.h;
/** Tile cache relinquishes its bitmap reference on eviction. */
class o extends com.alensw.b.a.a {
    o(n owner,int capacity) { super(capacity); }
    @Override protected void a(com.alensw.b.a.c tile) { a((q)tile); }
    protected void a(q tile) { tile.m(); }
}
