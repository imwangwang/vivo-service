package vendor.vivoservices.x.com.google.common.collect;

import java.util.Comparator;
import java.util.Iterator;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
interface SortedIterable<T> extends Iterable<T> {
    Comparator<? super T> comparator();

    @Override // java.util.Collection, java.lang.Iterable, java.util.Set, java.util.NavigableSet, vendor.vivoservices.x.com.google.common.collect.SortedIterable
    Iterator<T> iterator();
}
