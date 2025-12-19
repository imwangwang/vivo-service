package vendor.vivoservices.x.com.google.common.collect;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
interface FilteredSetMultimap<K, V> extends FilteredMultimap<K, V>, SetMultimap<K, V> {
    @Override // vendor.vivoservices.x.com.google.common.collect.FilteredMultimap
    SetMultimap<K, V> unfiltered();
}
