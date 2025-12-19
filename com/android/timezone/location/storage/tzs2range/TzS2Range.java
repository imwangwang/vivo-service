package com.android.timezone.location.storage.tzs2range;

import com.android.storage.s2.S2CellOrdering;
import com.android.storage.s2.S2LevelRange;
import com.android.storage.s2.S2Support;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/* loaded from: classes.dex */
public final class TzS2Range extends S2LevelRange {
    private final List<String> mTzIdSet;

    public TzS2Range(long startCellId, long endCellId, List<String> tzIdSet) {
        super(startCellId, endCellId);
        if (this.mStartCellIdNumeric > this.mEndCellIdNumeric && this.mEndCellIdNumeric != S2CellOrdering.getMinCellIdNumeric(this.mS2Level)) {
            throw new IllegalArgumentException("startCellId=" + S2Support.cellIdToString(startCellId) + " is higher than  endCellId=" + S2Support.cellIdToString(endCellId));
        }
        this.mTzIdSet = Collections.unmodifiableList(new ArrayList(tzIdSet));
    }

    public List<String> getTzIdSet() {
        return this.mTzIdSet;
    }

    @Override // com.android.storage.s2.S2LevelRange
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        TzS2Range tzS2Range = (TzS2Range) o;
        if (super.equals(o) && this.mTzIdSet.equals(tzS2Range.mTzIdSet)) {
            return true;
        }
        return false;
    }

    @Override // com.android.storage.s2.S2LevelRange
    public String toString() {
        return "TzS2Range{mStartCellId=" + S2Support.cellIdToString(this.mStartCellId) + ", mEndCellId=" + S2Support.cellIdToString(this.mEndCellId) + ", mS2Level=" + S2Support.cellIdToString(this.mS2Level) + ", mTzIdSet=" + this.mTzIdSet + '}';
    }
}
