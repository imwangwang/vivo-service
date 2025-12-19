package com.android.storage.s2;

import java.util.Comparator;
import java.util.Objects;

/* loaded from: classes.dex */
public class S2LevelRange {
    public static Comparator<? super S2LevelRange> COMPARATOR = new Comparator() { // from class: com.android.storage.s2.S2LevelRange$$ExternalSyntheticLambda0
        @Override // java.util.Comparator
        public final int compare(Object obj, Object obj2) {
            return S2LevelRange.lambda$static$0((S2LevelRange) obj, (S2LevelRange) obj2);
        }
    };
    protected final long mEndCellId;
    protected final long mEndCellIdNumeric;
    protected final int mS2Level;
    protected final long mStartCellId;
    protected final long mStartCellIdNumeric;

    static /* synthetic */ int lambda$static$0(S2LevelRange o1, S2LevelRange o2) {
        long diff = o2.mStartCellIdNumeric - o1.mStartCellIdNumeric;
        if (diff < 0) {
            return 1;
        }
        if (diff > 0) {
            return -1;
        }
        long endDiff = o2.mEndCellIdNumeric - o1.mEndCellIdNumeric;
        if (endDiff < 0) {
            return 1;
        }
        return endDiff > 0 ? -1 : 0;
    }

    public S2LevelRange(long startCellId, long endCellId) {
        S2Support.validateCellId(startCellId);
        S2Support.validateCellId(endCellId);
        int startS2Level = S2Support.getS2Level(startCellId);
        int endS2Level = S2Support.getS2Level(endCellId);
        if (startS2Level != endS2Level) {
            throw new IllegalArgumentException("startCellId " + S2Support.cellIdToString(startCellId) + " level=" + startS2Level + " != endCellId " + S2Support.cellIdToString(endCellId) + " level=" + endS2Level);
        }
        if (startCellId == endCellId) {
            throw new IllegalArgumentException("A range cannot be zero length, startCellId=" + startCellId + ", endCellId=" + endCellId);
        }
        long startCellIdNumeric = S2CellOrdering.asUnsignedNumeric(startCellId);
        long endCellIdNumeric = S2CellOrdering.asUnsignedNumeric(endCellId);
        this.mStartCellId = startCellId;
        this.mStartCellIdNumeric = startCellIdNumeric;
        this.mEndCellId = endCellId;
        this.mEndCellIdNumeric = endCellIdNumeric;
        this.mS2Level = startS2Level;
    }

    public int getS2Level() {
        return this.mS2Level;
    }

    public long getStartCellId() {
        return this.mStartCellId;
    }

    public long getEndCellId() {
        return this.mEndCellId;
    }

    public boolean contains(long s2CellId) {
        long level = S2Support.getS2Level(s2CellId);
        if (level != this.mS2Level) {
            throw new IllegalArgumentException(s2CellId + "(" + S2Support.cellIdToString(s2CellId) + " is not at level " + this.mS2Level);
        }
        long s2CellIdNumeric = S2CellOrdering.asUnsignedNumeric(s2CellId);
        return this.mStartCellIdNumeric < this.mEndCellIdNumeric ? s2CellIdNumeric >= this.mStartCellIdNumeric && s2CellIdNumeric < this.mEndCellIdNumeric : s2CellIdNumeric >= this.mStartCellIdNumeric || s2CellIdNumeric < this.mEndCellIdNumeric;
    }

    public boolean startsBefore(S2LevelRange other) {
        checkSameLevel(other);
        return this.mStartCellIdNumeric < other.mStartCellIdNumeric;
    }

    public boolean overlaps(S2LevelRange other) {
        checkSameLevel(other);
        if (this.mStartCellIdNumeric < this.mEndCellIdNumeric) {
            return other.mStartCellIdNumeric < other.mEndCellIdNumeric ? other.mStartCellIdNumeric < this.mEndCellIdNumeric && other.mEndCellIdNumeric > this.mStartCellIdNumeric : other.mStartCellIdNumeric < this.mEndCellIdNumeric || other.mEndCellIdNumeric > this.mStartCellIdNumeric;
        }
        if (other.mStartCellIdNumeric < other.mEndCellIdNumeric) {
            return this.mStartCellIdNumeric < other.mEndCellIdNumeric || this.mEndCellIdNumeric > other.mStartCellIdNumeric;
        }
        return true;
    }

    private void checkSameLevel(S2LevelRange other) {
        if (this.mS2Level != other.mS2Level) {
            throw new IllegalArgumentException("Cannot compare ranges of different levels. this=" + this + ", other=" + other);
        }
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        S2LevelRange tzS2Range = (S2LevelRange) o;
        if (this.mStartCellId == tzS2Range.mStartCellId && this.mEndCellId == tzS2Range.mEndCellId) {
            return true;
        }
        return false;
    }

    public int hashCode() {
        return Objects.hash(Long.valueOf(this.mStartCellId), Long.valueOf(this.mEndCellId));
    }

    public String toString() {
        return "S2LevelRange{mS2Level=" + this.mS2Level + ", mStartCellId=" + S2Support.cellIdToString(this.mStartCellId) + ", mEndCellId=" + S2Support.cellIdToString(this.mEndCellId) + '}';
    }
}
