package vendor.vivoservices.x.com.google.common.collect;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Set;
import java.util.SortedSet;
import vendor.vivoservices.x.com.google.common.collect.AbstractMapBasedMultimap;
import vendor.vivoservices.x.javax.annotation.CheckForNull;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
abstract class AbstractSortedSetMultimap<K, V> extends AbstractSetMultimap<K, V> implements SortedSetMultimap<K, V> {
    private static final long serialVersionUID = 430848587173315748L;

    /* JADX INFO: Access modifiers changed from: package-private */
    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractSetMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMapBasedMultimap
    public abstract SortedSet<V> createCollection();

    /* JADX WARN: Multi-variable type inference failed */
    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractSetMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMapBasedMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public /* bridge */ /* synthetic */ Collection get(@ParametricNullness Object obj) {
        return get((AbstractSortedSetMultimap<K, V>) obj);
    }

    /* JADX WARN: Multi-variable type inference failed */
    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractSetMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMapBasedMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public /* bridge */ /* synthetic */ Set get(@ParametricNullness Object obj) {
        return get((AbstractSortedSetMultimap<K, V>) obj);
    }

    /* JADX WARN: Multi-variable type inference failed */
    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractSetMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMapBasedMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public /* bridge */ /* synthetic */ Collection replaceValues(@ParametricNullness Object obj, Iterable iterable) {
        return replaceValues((AbstractSortedSetMultimap<K, V>) obj, iterable);
    }

    /* JADX WARN: Multi-variable type inference failed */
    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractSetMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMapBasedMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public /* bridge */ /* synthetic */ Set replaceValues(@ParametricNullness Object obj, Iterable iterable) {
        return replaceValues((AbstractSortedSetMultimap<K, V>) obj, iterable);
    }

    protected AbstractSortedSetMultimap(Map<K, Collection<V>> map) {
        super(map);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractSetMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMapBasedMultimap
    public SortedSet<V> createUnmodifiableEmptyCollection() {
        return (SortedSet<V>) unmodifiableCollectionSubclass((Collection) createCollection());
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractSetMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMapBasedMultimap
    public <E> SortedSet<E> unmodifiableCollectionSubclass(Collection<E> collection) {
        if (collection instanceof NavigableSet) {
            return Sets.unmodifiableNavigableSet((NavigableSet) collection);
        }
        return Collections.unmodifiableSortedSet((SortedSet) collection);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractSetMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMapBasedMultimap
    Collection<V> wrapCollection(@ParametricNullness K key, Collection<V> collection) {
        if (collection instanceof NavigableSet) {
            return new AbstractMapBasedMultimap.WrappedNavigableSet(key, (NavigableSet) collection, null);
        }
        return new AbstractMapBasedMultimap.WrappedSortedSet(key, (SortedSet) collection, null);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractSetMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMapBasedMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public SortedSet<V> get(@ParametricNullness K key) {
        return (SortedSet) super.get((AbstractSortedSetMultimap<K, V>) key);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractSetMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMapBasedMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public SortedSet<V> removeAll(@CheckForNull Object key) {
        return (SortedSet) super.removeAll(key);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractSetMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMapBasedMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public SortedSet<V> replaceValues(@ParametricNullness K key, Iterable<? extends V> values) {
        return (SortedSet) super.replaceValues((AbstractSortedSetMultimap<K, V>) key, (Iterable) values);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractSetMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public Map<K, Collection<V>> asMap() {
        return super.asMap();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractMapBasedMultimap, vendor.vivoservices.x.com.google.common.collect.AbstractMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap
    public Collection<V> values() {
        return super.values();
    }
}
