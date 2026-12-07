package com.alensw.ui.view;

/** One canonical coordinate for each part of the pattern grid. */
public class ao {
    static ao[][] c = new ao[3][3];
    int a, b;
    static {
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 3; col++) c[row][col] = new ao(row, col);
    }

    private ao(int row, int col) { a = row; b = col; }

    public static synchronized ao a(int row, int col) {
        if (row < 0 || row > 2) throw new IllegalArgumentException("row must be in range 0-2");
        if (col < 0 || col > 2) throw new IllegalArgumentException("column must be in range 0-2");
        return c[row][col];
    }

    public int a() { return a; }
    public int b() { return b; }
    @Override public String toString() { return "(row=" + a + ",clmn=" + b + ")"; }
}
