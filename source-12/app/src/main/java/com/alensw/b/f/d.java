package com.alensw.b.f;

/** Legacy reversible label encoding. This is not a password hash. */
public class d {
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    public static String a(String input) {
        char[] chars = input.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            char ch = chars[i];
            if (ch >= 'a' && ch <= 'z') chars[i] = (char) ('a' + (ch - 'a' + 13) % 26);
            else if (ch >= 'A' && ch <= 'Z') chars[i] = (char) ('A' + (ch - 'A' + 13) % 26);
        }
        return new String(chars);
    }

    public static String b(String input) {
        char[] chars = input.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            if (chars[i] == ' ') continue;
            char shifted = (char) (chars[i] + 47);
            chars[i] = shifted > '~' ? (char) (shifted - 94) : shifted;
        }
        return new String(chars);
    }

    public static String c(String input) {
        StringBuilder hex = new StringBuilder(input.length() * 4);
        for (int i = 0; i < input.length(); i++) {
            int unit = input.charAt(i);
            for (int shift = 12; shift >= 0; shift -= 4) hex.append(HEX[(unit >> shift) & 15]);
        }
        return b(a(hex.toString()));
    }

    public static String d(String input) {
        String hex = a(b(input));
        StringBuilder result = new StringBuilder(hex.length() / 4);
        for (int offset = 0; offset < hex.length(); offset += 4)
            result.append((char) Integer.parseInt(hex.substring(offset, offset + 4), 16));
        return result.toString();
    }
}
