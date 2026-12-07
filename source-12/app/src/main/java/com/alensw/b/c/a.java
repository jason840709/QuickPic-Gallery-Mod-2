package com.alensw.b.c;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Version 2 property file with boolean values. */
public class a extends g {
    public a(int capacity) {
        super(capacity);
    }

    @Override
    protected String a() {
        return "Boolean";
    }

    protected Boolean a(DataInputStream input) throws IOException {
        return input.readBoolean();
    }

    @Override
    protected Object b(DataInputStream input) throws IOException {
        return a(input);
    }

    protected void a(DataOutputStream output, Boolean value) throws IOException {
        output.writeBoolean(value);
    }

    @Override
    protected void a(DataOutputStream output, Object value) throws IOException {
        a(output, (Boolean) value);
    }
}
