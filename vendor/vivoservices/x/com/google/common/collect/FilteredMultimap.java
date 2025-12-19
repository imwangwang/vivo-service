package vendor.vivoservices.x.com.google.common.collect;

import java.util.Map;
import vendor.vivoservices.x.com.google.common.base.Predicate;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
interface FilteredMultimap<K, V> extends Multimap<K, V> {
    Predicate<? super Map.Entry<K, V>> entryPredicate();

    Multimap<K, V> unfiltered();
}
