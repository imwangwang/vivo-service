package vendor.vivoservices.x.com.google.common.collect;

import java.util.Collection;
import java.util.List;
import vendor.vivoservices.x.javax.annotation.CheckForNull;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public abstract class ForwardingListMultimap<K, V> extends ForwardingMultimap<K, V> implements ListMultimap<K, V> {
    /* JADX INFO: Access modifiers changed from: protected */
    @Override // vendor.vivoservices.x.com.google.common.collect.ForwardingMultimap, vendor.vivoservices.x.com.google.common.collect.ForwardingObject
    public abstract ListMultimap<K, V> delegate();

    /* JADX WARN: Multi-variable type inference failed */
    @Override // vendor.vivoservices.x.com.google.common.collect.ForwardingMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public /* bridge */ /* synthetic */ Collection get(@ParametricNullness Object obj) {
        return get((ForwardingListMultimap<K, V>) obj);
    }

    /* JADX WARN: Multi-variable type inference failed */
    @Override // vendor.vivoservices.x.com.google.common.collect.ForwardingMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public /* bridge */ /* synthetic */ Collection replaceValues(@ParametricNullness Object obj, Iterable iterable) {
        return replaceValues((ForwardingListMultimap<K, V>) obj, iterable);
    }

    protected ForwardingListMultimap() {
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ForwardingMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public List<V> get(@ParametricNullness K key) {
        return delegate().get((ListMultimap<K, V>) key);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ForwardingMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public List<V> removeAll(@CheckForNull Object key) {
        return delegate().removeAll(key);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.ForwardingMultimap, vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public List<V> replaceValues(@ParametricNullness K key, Iterable<? extends V> values) {
        return delegate().replaceValues((ListMultimap<K, V>) key, (Iterable) values);
    }
}
