package com.android.storage.s2;

import com.android.storage.util.BitwiseUtils;

/* loaded from: classes.dex */
public final class S2Support {
    private static final int BIT_COUNT_PER_LEVEL = 2;
    public static final int FACE_BIT_COUNT = 3;
    private static final long FACE_BIT_MASK = -2305843009213693952L;
    public static final int MAX_FACE_ID = 5;
    public static final int MAX_S2_LEVEL = 30;
    private static final long[] MIN_CELL_ID = new long[31];
    private static final long[] MAX_CELL_ID = new long[31];

    static {
        for (int i = 0; i < MIN_CELL_ID.length; i++) {
            MIN_CELL_ID[i] = calcMinS2CellId(i);
            MAX_CELL_ID[i] = calcMaxS2CellId(i);
        }
    }

    private S2Support() {
    }

    public static String cellIdToString(long cellId) {
        int level = getS2Level(cellId);
        int faceId = getValidFaceId(cellId);
        long index = getValidIndex(cellId);
        return Long.toUnsignedString(cellId) + " (level=" + level + " faceId=" + faceId + " index=" + index + ")";
    }

    private static int getValidFaceId(long cellId) {
        int faceId = getFaceIdValue(cellId);
        checkValidFaceId(faceId);
        return faceId;
    }

    private static int getFaceIdValue(long cellId) {
        return (int) ((BitwiseUtils.getHighBitsMask(3) & cellId) >>> 61);
    }

    private static long getValidIndex(long cellId) {
        int unusedBitCount = Long.numberOfTrailingZeros(cellId) + 1;
        if (unusedBitCount > 61) {
            throw new IllegalArgumentException("There must be at least one bit set in every S2 cell ID");
        }
        if (unusedBitCount % 2 == 0) {
            throw new IllegalArgumentException("Invalid number of index bits in " + cellId);
        }
        long indexBits = 2305843009213693951L & cellId;
        return indexBits >>> unusedBitCount;
    }

    public static long cellId(int level, int faceId, long index) {
        checkValidFaceId(faceId);
        if (index < 0) {
            throw new IllegalArgumentException("index must be >= 0, index=" + index);
        }
        long maxIndexValue = getMaxIndex(level);
        if (index > maxIndexValue) {
            throw new IllegalArgumentException("index=" + index + " > the max index value at level=" + level + " (" + maxIndexValue + ")");
        }
        int storageBitCountForLevel = storageBitCountForLevel(level);
        int indexBitCount = storageBitCountForLevel - 3;
        int suffixBitCount = indexBitCount + 1;
        long suffix = (index << 1) | 1;
        long cellId = faceId << suffixBitCount;
        return (cellId | suffix) << (64 - (storageBitCountForLevel + 1));
    }

    public static long getMaxIndex(int s2Level) {
        checkValidLevel(s2Level);
        return BitwiseUtils.getLowBitsMask(s2Level * 2);
    }

    public static int storageBitCountForLevel(int level) {
        checkValidLevel(level);
        return (level * 2) + 3;
    }

    public static void validateCellId(long cellId) {
        getValidFaceId(cellId);
        getValidIndex(cellId);
    }

    public static long offsetCellId(long cellId, int offset) {
        int level = getS2Level(cellId);
        int faceId = getValidFaceId(cellId);
        if (offset == 0) {
            return cellId;
        }
        long cellsPerFace = 0;
        long cellsAtLevel = 6;
        if (level > 0) {
            cellsPerFace = 1 << (level * 2);
            cellsAtLevel = 6 * cellsPerFace;
        }
        if (Math.abs(offset) >= cellsAtLevel) {
            throw new IllegalArgumentException("abs(offset) (offset=" + offset + ") > cellsAtLevel (" + cellsAtLevel + ") for cellId=" + cellIdToString(cellId));
        }
        if (level == 0) {
            int faceId2 = faceId + offset;
            if (faceId2 < 0) {
                faceId2 += 6;
            } else if (faceId2 > 5) {
                faceId2 -= 6;
            }
            long facePlusTrailingBit = (faceId2 << 1) | 1;
            return facePlusTrailingBit << 60;
        }
        long cellIndex = getValidIndex(cellId);
        long newCellIndex = offset + cellIndex;
        int faceAdjustment = 0;
        while (newCellIndex < 0) {
            faceAdjustment--;
            newCellIndex += cellsPerFace;
        }
        while (newCellIndex >= cellsPerFace) {
            faceAdjustment++;
            newCellIndex -= cellsPerFace;
        }
        int newFaceId = faceId + faceAdjustment;
        if (newFaceId < 0) {
            newFaceId += 6;
        } else if (newFaceId >= 6) {
            newFaceId -= 6;
        }
        return cellId(level, newFaceId, newCellIndex);
    }

    public static int getS2Level(long cellId) {
        int trailingZeroCount = Long.numberOfTrailingZeros(cellId);
        if (trailingZeroCount == 64) {
            throw new IllegalArgumentException("No trailing bit in " + cellId);
        }
        int cellIdBitCount = 64 - trailingZeroCount;
        int cellIdBitCountWithoutFaceBitCount = cellIdBitCount - 3;
        if (cellIdBitCountWithoutFaceBitCount % 2 != 1) {
            throw new IllegalArgumentException(cellId + " is not a valid cell Id, bitCount=" + cellIdBitCount);
        }
        return (cellIdBitCountWithoutFaceBitCount - 1) / 2;
    }

    public static long getMinCellId(int s2Level) {
        checkValidLevel(s2Level);
        return MIN_CELL_ID[s2Level];
    }

    public static long getMaxCellId(int s2Level) {
        checkValidLevel(s2Level);
        return MAX_CELL_ID[s2Level];
    }

    private static void checkValidLevel(int s2Level) {
        if (s2Level < 0 || s2Level > 30) {
            throw new IllegalArgumentException("s2Level " + s2Level + " is invalid");
        }
    }

    private static void checkValidFaceId(int faceId) {
        if (faceId < 0 || faceId > 5) {
            throw new IllegalArgumentException("faceId=" + faceId + " is invalid");
        }
    }

    private static long calcMinS2CellId(int s2Level) {
        return cellId(s2Level, 0, 0L);
    }

    private static long calcMaxS2CellId(int s2Level) {
        long maxIndex = getMaxIndex(s2Level);
        return cellId(s2Level, 5, maxIndex);
    }
}
