package vendor.vivoservices.x.com.google.common.collect;

import java.util.Collection;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
abstract class AbstractSortedKeySortedSetMultimap<K, V> extends AbstractSortedSetMultimap<K, V> {
    AbstractSortedKeySortedSetMultimap(SortedMap<K, Collection<V>> map) {
        super(map);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractSortedSetMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractSetMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public SortedMap<K, Collection<V>> asMap() {
        return (SortedMap) super.asMap();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractMapBasedMultimap
    public SortedMap<K, Collection<V>> backingMap() {
        return (SortedMap) super.backingMap();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap
    public SortedSet<K> keySet() {
        return (SortedSet) super.keySet();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractMapBasedMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMultimap
    Set<K> createKeySet() {
        return createMaybeNavigableKeySet();
    }
}
