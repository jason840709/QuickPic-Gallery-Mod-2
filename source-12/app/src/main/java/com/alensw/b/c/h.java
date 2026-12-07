package com.alensw.b.c;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Version 2 property file with string values. */
public class h extends g {
    public h(int capacity) {
        super(capacity);
    }

    @Override
    protected String a() {
        return "String";
    }

    protected String a(DataInputStream input) throws IOException {
        return input.readUTF();
    }

    @Override
    protected Object b(DataInputStream input) throws IOException {
        return a(input);
    }

    protected void a(DataOutputStream output, String value) throws IOException {
        output.writeUTF(value);
    }

    @Override
    protected void a(DataOutputStream output, Object value) throws IOException {
        a(output, (String) value);
    }
}
