package com.android.storage.s2;

/* loaded from: classes.dex */
public final class S2CellOrdering {
    private static final long[] MIN_CELL_ID_NUMERIC = new long[31];
    private static final long[] MAX_CELL_ID_NUMERIC = new long[31];

    static {
        for (int i = 0; i < MIN_CELL_ID_NUMERIC.length; i++) {
            MIN_CELL_ID_NUMERIC[i] = asUnsignedNumeric(S2Support.getMinCellId(i));
            MAX_CELL_ID_NUMERIC[i] = asUnsignedNumeric(S2Support.getMaxCellId(i));
        }
    }

    private S2CellOrdering() {
    }

    public static long asUnsignedNumeric(long cellId) {
        return cellId >>> 1;
    }

    public static long getMinCellIdNumeric(int s2Level) {
        return MIN_CELL_ID_NUMERIC[s2Level];
    }

    public static long getMaxCellIdNumeric(int s2Level) {
        return MAX_CELL_ID_NUMERIC[s2Level];
    }
}
