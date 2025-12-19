package com.android.storage.s2;

import com.android.storage.s2.S2LevelRange;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Spliterator;
import java.util.function.Consumer;

/* loaded from: classes.dex */
public final class SortedS2Ranges<T extends S2LevelRange> implements Iterable<T> {
    private final List<T> mRanges;
    private final int mS2Level;

    private SortedS2Ranges(int s2Level, List<T> ranges) {
        this.mS2Level = s2Level;
        this.mRanges = Collections.unmodifiableList(new ArrayList(ranges));
    }

    public static <T extends S2LevelRange> SortedS2Ranges<T> createFromSorted(int s2Level, T... ranges) {
        return createFromSorted(s2Level, Arrays.asList(ranges));
    }

    public static <T extends S2LevelRange> SortedS2Ranges<T> createFromSorted(int s2Level, List<T> ranges) {
        S2LevelRange previousRange = null;
        for (S2LevelRange currentRange : ranges) {
            int currentRangeLevel = currentRange.getS2Level();
            if (s2Level != currentRangeLevel) {
                throw new IllegalArgumentException("currentRange=" + currentRange + " is not at level " + s2Level);
            }
            if (previousRange != null) {
                if (previousRange.overlaps(currentRange)) {
                    throw new IllegalArgumentException("previous range " + previousRange + " overlaps next range " + currentRange);
                }
                if (!previousRange.startsBefore(currentRange)) {
                    throw new IllegalArgumentException("previous range " + previousRange + " must start before next range " + currentRange);
                }
            }
            previousRange = currentRange;
        }
        return new SortedS2Ranges<>(s2Level, ranges);
    }

    public int getS2Level() {
        return this.mS2Level;
    }

    public List<T> getRanges() {
        return this.mRanges;
    }

    @Override // java.lang.Iterable
    public Iterator<T> iterator() {
        return this.mRanges.iterator();
    }

    @Override // java.lang.Iterable
    public void forEach(Consumer<? super T> action) {
        this.mRanges.forEach(action);
    }

    @Override // java.lang.Iterable
    public Spliterator<T> spliterator() {
        return this.mRanges.spliterator();
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        SortedS2Ranges<?> that = (SortedS2Ranges) o;
        if (this.mS2Level == that.mS2Level && this.mRanges.equals(that.mRanges)) {
            return true;
        }
        return false;
    }

    public int hashCode() {
        return Objects.hash(Integer.valueOf(this.mS2Level), this.mRanges);
    }

    public String toString() {
        return "SortedS2Ranges{mS2Level=" + this.mS2Level + ", mRanges=" + this.mRanges + '}';
    }
}
