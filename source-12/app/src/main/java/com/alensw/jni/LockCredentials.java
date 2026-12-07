package com.alensw.jni;

import java.security.SecureRandom;

/** Android entropy for the Rust-owned, versioned pattern/PIN format. */
public final class LockCredentials {
    static { System.loadLibrary("rust_quickpic"); }
    private LockCredentials() { }

    public static String store(String input) {
        if (input == null || input.isEmpty()) return null;
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return nativeStore(input, salt);
    }

    public static boolean matches(String stored, String input) {
        return stored != null && input != null && nativeMatches(stored, input);
    }

    private static native String nativeStore(String input, byte[] salt);
    private static native boolean nativeMatches(String stored, String input);
}
