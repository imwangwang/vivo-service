package vendor.vivoservices.x.com.google.common.collect;

import java.util.SortedSet;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
interface SortedMultisetBridge<E> extends Multiset<E> {
    @Override // vendor.vivoservices.x.com.google.common.collect.Multiset
    SortedSet<E> elementSet();
}
