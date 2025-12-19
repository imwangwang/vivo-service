package vendor.vivoservices.x.com.google.common.collect;

import java.util.Objects;
import vendor.vivoservices.x.com.google.common.base.Preconditions;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
class RegularImmutableList<E> extends ImmutableList<E> {
    static final ImmutableList<Object> EMPTY = new RegularImmutableList(new Object[0], 0);
    final transient Object[] array;
    private final transient int size;

    RegularImmutableList(Object[] array, int size) {
        this.array = array;
        this.size = size;
    }

    @Override // java.util.AbstractCollection, java.util.Collection, java.util.List
    public int size() {
        return this.size;
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ImmutableCollection
    boolean isPartialView() {
        return false;
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ImmutableCollection
    Object[] internalArray() {
        return this.array;
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ImmutableCollection
    int internalArrayStart() {
        return 0;
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ImmutableCollection
    int internalArrayEnd() {
        return this.size;
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ImmutableList, vendor.vivoservices.x.com.google.common.collect.ImmutableCollection
    int copyIntoArray(Object[] dst, int dstOff) {
        System.arraycopy(this.array, 0, dst, dstOff, this.size);
        return this.size + dstOff;
    }

    @Override // java.util.List
    public E get(int i) {
        Preconditions.checkElementIndex(i, this.size);
        return (E) Objects.requireNonNull(this.array[i]);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ImmutableList, vendor.vivoservices.x.com.google.common.collect.ImmutableCollection
    Object writeReplace() {
        return super.writeReplace();
    }
}
