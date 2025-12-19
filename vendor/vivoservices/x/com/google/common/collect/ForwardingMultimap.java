package vendor.vivoservices.x.com.google.common.collect;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import vendor.vivoservices.x.javax.annotation.CheckForNull;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public abstract class ForwardingMultimap<K, V> extends ForwardingObject implements Multimap<K, V> {
    /* JADX INFO: Access modifiers changed from: protected */
    @Override // vendor.vivoservices.x.com.google.common.collect.ForwardingObject
    public abstract Multimap<K, V> delegate();

    protected ForwardingMultimap() {
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public Map<K, Collection<V>> asMap() {
        return delegate().asMap();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap
    public void clear() {
        delegate().clear();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap
    public boolean containsEntry(@CheckForNull Object key, @CheckForNull Object value) {
        return delegate().containsEntry(key, value);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap
    public boolean containsKey(@CheckForNull Object key) {
        return delegate().containsKey(key);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap
    public boolean containsValue(@CheckForNull Object value) {
        return delegate().containsValue(value);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap
    public Collection<Map.Entry<K, V>> entries() {
        return delegate().entries();
    }

    public Collection<V> get(@ParametricNullness K key) {
        return delegate().get(key);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap
    public boolean isEmpty() {
        return delegate().isEmpty();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap
    public Multiset<K> keys() {
        return delegate().keys();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap
    public Set<K> keySet() {
        return delegate().keySet();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap
    public boolean put(@ParametricNullness K key, @ParametricNullness V value) {
        return delegate().put(key, value);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap
    public boolean putAll(@ParametricNullness K key, Iterable<? extends V> values) {
        return delegate().putAll(key, values);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap
    public boolean putAll(Multimap<? extends K, ? extends V> multimap) {
        return delegate().putAll(multimap);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap
    public boolean remove(@CheckForNull Object key, @CheckForNull Object value) {
        return delegate().remove(key, value);
    }

    public Collection<V> removeAll(@CheckForNull Object key) {
        return delegate().removeAll(key);
    }

    public Collection<V> replaceValues(@ParametricNullness K key, Iterable<? extends V> values) {
        return delegate().replaceValues(key, values);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap
    public int size() {
        return delegate().size();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap
    public Collection<V> values() {
        return delegate().values();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap, vendor.vivoservices.x.com.google.common.collect.ListMultimap
    public boolean equals(@CheckForNull Object object) {
        return object == this || delegate().equals(object);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.Multimap
    public int hashCode() {
        return delegate().hashCode();
    }
}
