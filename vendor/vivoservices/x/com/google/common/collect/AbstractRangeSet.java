package vendor.vivoservices.x.com.google.common.collect;

import java.lang.Comparable;
import vendor.vivoservices.x.javax.annotation.CheckForNull;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
abstract class AbstractRangeSet<C extends Comparable> implements RangeSet<C> {
    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public abstract boolean encloses(Range<C> range);

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    @CheckForNull
    public abstract Range<C> rangeContaining(C c);

    AbstractRangeSet() {
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public boolean contains(C value) {
        return rangeContaining(value) != null;
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public boolean isEmpty() {
        return asRanges().isEmpty();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public void add(Range<C> range) {
        throw new UnsupportedOperationException();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public void remove(Range<C> range) {
        throw new UnsupportedOperationException();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public void clear() {
        remove(Range.all());
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public boolean enclosesAll(RangeSet<C> other) {
        return enclosesAll(other.asRanges());
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public boolean enclosesAll(Iterable<Range<C>> ranges) {
        for (Range<C> range : ranges) {
            if (!encloses(range)) {
                return false;
            }
        }
        return true;
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public void addAll(RangeSet<C> other) {
        addAll(other.asRanges());
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public void addAll(Iterable<Range<C>> ranges) {
        for (Range<C> range : ranges) {
            add(range);
        }
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public void removeAll(RangeSet<C> other) {
        removeAll(other.asRanges());
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public void removeAll(Iterable<Range<C>> ranges) {
        for (Range<C> range : ranges) {
            remove(range);
        }
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public boolean intersects(Range<C> otherRange) {
        return !subRangeSet(otherRange).isEmpty();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public boolean equals(@CheckForNull Object obj) {
        if (obj == this) {
            return true;
        }
        if (obj instanceof RangeSet) {
            RangeSet<?> other = (RangeSet) obj;
            return asRanges().equals(other.asRanges());
        }
        return false;
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public final int hashCode() {
        return asRanges().hashCode();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.RangeSet
    public final String toString() {
        return asRanges().toString();
    }
}
