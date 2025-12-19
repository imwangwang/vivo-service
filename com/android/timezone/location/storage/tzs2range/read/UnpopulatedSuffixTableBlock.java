package com.android.timezone.location.storage.tzs2range.read;

import com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock;

/* loaded from: classes.dex */
final class UnpopulatedSuffixTableBlock implements SuffixTableBlock.SuffixTableBlockDelegate {
    private final int mPrefix;

    UnpopulatedSuffixTableBlock(int prefix) {
        this.mPrefix = prefix;
    }

    @Override // com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock.SuffixTableBlockDelegate
    public int getPrefix() {
        return this.mPrefix;
    }

    @Override // com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock.SuffixTableBlockDelegate
    public SuffixTableBlock.Entry findEntryByCellId(long cellId) {
        return null;
    }

    @Override // com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock.SuffixTableBlockDelegate
    public SuffixTableBlock.Entry findEntryByIndex(int i) {
        throw new IndexOutOfBoundsException("Unpopulated table");
    }

    @Override // com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock.SuffixTableBlockDelegate
    public int getEntryCount() {
        return 0;
    }

    @Override // com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock.SuffixTableBlockDelegate
    public int getTzIdSetBank() {
        throw new UnsupportedOperationException("Empty tables do not support this method.");
    }
}
