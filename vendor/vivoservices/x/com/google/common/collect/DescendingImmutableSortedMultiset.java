package vendor.vivoservices.x.com.google.common.collect;

import vendor.vivoservices.x.com.google.common.collect.Multiset;
import vendor.vivoservices.x.javax.annotation.CheckForNull;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
final class DescendingImmutableSortedMultiset<E> extends ImmutableSortedMultiset<E> {
    private final transient ImmutableSortedMultiset<E> forward;

    /* JADX WARN: Multi-variable type inference failed */
    @Override // vendor.vivoservices.x.com.google.common.collect.ImmutableSortedMultiset, vendor.vivoservices.x.com.google.common.collect.SortedMultiset
    public /* bridge */ /* synthetic */ SortedMultiset headMultiset(Object obj, BoundType boundType) {
        return headMultiset((DescendingImmutableSortedMultiset<E>) obj, boundType);
    }

    /* JADX WARN: Multi-variable type inference failed */
    @Override // vendor.vivoservices.x.com.google.common.collect.ImmutableSortedMultiset, vendor.vivoservices.x.com.google.common.collect.SortedMultiset
    public /* bridge */ /* synthetic */ SortedMultiset tailMultiset(Object obj, BoundType boundType) {
        return tailMultiset((DescendingImmutableSortedMultiset<E>) obj, boundType);
    }

    DescendingImmutableSortedMultiset(ImmutableSortedMultiset<E> forward) {
        this.forward = forward;
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multiset
    public int count(@CheckForNull Object element) {
        return this.forward.count(element);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.SortedMultiset
    @CheckForNull
    public Multiset.Entry<E> firstEntry() {
        return this.forward.lastEntry();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.SortedMultiset
    @CheckForNull
    public Multiset.Entry<E> lastEntry() {
        return this.forward.firstEntry();
    }

    @Override // java.util.AbstractCollection, java.util.Collection, vendor.vivoservices.x.com.google.common.collect.Multiset
    public int size() {
        return this.forward.size();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ImmutableSortedMultiset, vendor.vivoservices.x.com.google.common.collect.ImmutableMultiset, vendor.vivoservices.x.com.google.common.collect.Multiset
    public ImmutableSortedSet<E> elementSet() {
        return this.forward.elementSet().descendingSet();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ImmutableMultiset
    Multiset.Entry<E> getEntry(int index) {
        return (Multiset.Entry) this.forward.entrySet().asList().reverse().get(index);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ImmutableSortedMultiset, vendor.vivoservices.x.com.google.common.collect.SortedMultiset
    public ImmutableSortedMultiset<E> descendingMultiset() {
        return this.forward;
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ImmutableSortedMultiset, vendor.vivoservices.x.com.google.common.collect.SortedMultiset
    public ImmutableSortedMultiset<E> headMultiset(E upperBound, BoundType boundType) {
        return this.forward.tailMultiset((ImmutableSortedMultiset<E>) upperBound, boundType).descendingMultiset();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ImmutableSortedMultiset, vendor.vivoservices.x.com.google.common.collect.SortedMultiset
    public ImmutableSortedMultiset<E> tailMultiset(E lowerBound, BoundType boundType) {
        return this.forward.headMultiset((ImmutableSortedMultiset<E>) lowerBound, boundType).descendingMultiset();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ImmutableCollection
    boolean isPartialView() {
        return this.forward.isPartialView();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ImmutableSortedMultiset, vendor.vivoservices.x.com.google.common.collect.ImmutableMultiset, vendor.vivoservices.x.com.google.common.collect.ImmutableCollection
    Object writeReplace() {
        return super.writeReplace();
    }
}
