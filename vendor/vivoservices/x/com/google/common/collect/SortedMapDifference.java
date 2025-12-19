package vendor.vivoservices.x.com.google.common.collect;

import java.util.SortedMap;
import vendor.vivoservices.x.com.google.common.collect.MapDifference;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public interface SortedMapDifference<K, V> extends MapDifference<K, V> {
    @Override // vendor.vivoservices.x.com.google.common.collect.MapDifference
    SortedMap<K, MapDifference.ValueDifference<V>> entriesDiffering();

    @Override // vendor.vivoservices.x.com.google.common.collect.MapDifference
    SortedMap<K, V> entriesInCommon();

    @Override // vendor.vivoservices.x.com.google.common.collect.MapDifference
    SortedMap<K, V> entriesOnlyOnLeft();

    @Override // vendor.vivoservices.x.com.google.common.collect.MapDifference
    SortedMap<K, V> entriesOnlyOnRight();
}
