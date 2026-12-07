package com.alensw.b.b;

/** Original numeric filename ordering, including leading zeros and signed overflow. */
public class a extends c {
    private static boolean digit(char value) { return value >= '0' && value <= '9'; }

    private static int endOfNumber(String value, int start) {
        int end = start + 1;
        while (end < value.length() && digit(value.charAt(end))) end++;
        return end;
    }

    private static long number(String value, int from, int to) {
        long result = 0;
        for (int i = from; i < to; i++) result = result * 10 + (value.charAt(i) - '0');
        return result;
    }

    @Override public int a(String left, String right) {
        int leftLength = left == null ? 0 : left.length();
        int rightLength = right == null ? 0 : right.length();
        int l = 0, r = 0;
        while (l < leftLength && r < rightLength) {
            char x = left.charAt(l), y = right.charAt(r);
            if (digit(x) && digit(y)) {
                int endL = endOfNumber(left, l), endR = endOfNumber(right, r);
                int order = Long.compare(number(left, l, endL), number(right, r, endR));
                if (order != 0) return order;
                order = (endR - r) - (endL - l);
                if (order != 0) return order;
                l = endL;
                r = endR;
            } else {
                if (x != y) {
                    int order = super.a(left.substring(l), right.substring(r));
                    if (order != 0) return order;
                }
                l++;
                r++;
            }
        }
        return leftLength - rightLength;
    }
}
