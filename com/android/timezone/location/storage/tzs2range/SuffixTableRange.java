package com.android.timezone.location.storage.tzs2range;

import com.android.storage.s2.S2CellOrdering;
import com.android.storage.s2.S2LevelRange;
import com.android.storage.s2.S2Support;
import java.util.Objects;

/* loaded from: classes.dex */
public final class SuffixTableRange extends S2LevelRange {
    private final int mTzIdSetId;

    public SuffixTableRange(long startCellId, long endCellId, int tzIdSetId) {
        super(startCellId, endCellId);
        if (this.mStartCellIdNumeric > this.mEndCellIdNumeric && this.mEndCellIdNumeric != S2CellOrdering.getMinCellIdNumeric(this.mS2Level)) {
            throw new IllegalArgumentException("startCellId=" + S2Support.cellIdToString(startCellId) + " is higher than  endCellId=" + S2Support.cellIdToString(endCellId));
        }
        if (tzIdSetId < 0) {
            throw new IllegalArgumentException("tzIdSetId=" + tzIdSetId + " must not be negative");
        }
        this.mTzIdSetId = tzIdSetId;
    }

    public int getTzIdSetId() {
        return this.mTzIdSetId;
    }

    @Override // com.android.storage.s2.S2LevelRange
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass() || !super.equals(o)) {
            return false;
        }
        SuffixTableRange that = (SuffixTableRange) o;
        if (this.mTzIdSetId == that.mTzIdSetId) {
            return true;
        }
        return false;
    }

    @Override // com.android.storage.s2.S2LevelRange
    public int hashCode() {
        return Objects.hash(Integer.valueOf(super.hashCode()), Integer.valueOf(this.mTzIdSetId));
    }

    @Override // com.android.storage.s2.S2LevelRange
    public String toString() {
        return "SuffixTableRange{mStartCellId=" + S2Support.cellIdToString(this.mStartCellId) + ", mEndCellId=" + S2Support.cellIdToString(this.mEndCellId) + ", mS2Level=" + this.mS2Level + ", mTzIdSetId=" + this.mTzIdSetId + '}';
    }
}
