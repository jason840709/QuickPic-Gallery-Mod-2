package com.alensw.b.c;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Version 2 property file with integer values. */
public class d extends g {
    public d(int capacity) {
        super(capacity);
    }

    @Override
    protected String a() {
        return "Integer";
    }

    protected Integer a(DataInputStream input) throws IOException {
        return input.readInt();
    }

    @Override
    protected Object b(DataInputStream input) throws IOException {
        return a(input);
    }

    protected void a(DataOutputStream output, Integer value) throws IOException {
        output.writeInt(value);
    }

    @Override
    protected void a(DataOutputStream output, Object value) throws IOException {
        a(output, (Integer) value);
    }
}
