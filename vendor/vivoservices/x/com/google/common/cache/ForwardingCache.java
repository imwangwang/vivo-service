package vendor.vivoservices.x.com.google.common.cache;

import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutionException;
import vendor.vivoservices.x.com.google.common.base.Preconditions;
import vendor.vivoservices.x.com.google.common.collect.ForwardingObject;
import vendor.vivoservices.x.com.google.common.collect.ImmutableMap;
import vendor.vivoservices.x.javax.annotation.CheckForNull;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public abstract class ForwardingCache<K, V> extends ForwardingObject implements Cache<K, V> {
    /* JADX INFO: Access modifiers changed from: protected */
    @Override // vendor.vivoservices.x.com.google.common.collect.ForwardingObject
    public abstract Cache<K, V> delegate();

    protected ForwardingCache() {
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.Cache
    @CheckForNull
    public V getIfPresent(Object key) {
        return delegate().getIfPresent(key);
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.Cache
    public V get(K key, Callable<? extends V> valueLoader) throws ExecutionException {
        return delegate().get(key, valueLoader);
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.Cache
    public ImmutableMap<K, V> getAllPresent(Iterable<? extends Object> keys) {
        return delegate().getAllPresent(keys);
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.Cache
    public void put(K key, V value) {
        delegate().put(key, value);
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.Cache
    public void putAll(Map<? extends K, ? extends V> m) {
        delegate().putAll(m);
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.Cache
    public void invalidate(Object key) {
        delegate().invalidate(key);
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.Cache
    public void invalidateAll(Iterable<? extends Object> keys) {
        delegate().invalidateAll(keys);
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.Cache
    public void invalidateAll() {
        delegate().invalidateAll();
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.Cache
    public long size() {
        return delegate().size();
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.Cache
    public CacheStats stats() {
        return delegate().stats();
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.Cache
    public ConcurrentMap<K, V> asMap() {
        return delegate().asMap();
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.Cache
    public void cleanUp() {
        delegate().cleanUp();
    }

    public static abstract class SimpleForwardingCache<K, V> extends ForwardingCache<K, V> {
        private final Cache<K, V> delegate;

        protected SimpleForwardingCache(Cache<K, V> delegate) {
            this.delegate = (Cache) Preconditions.checkNotNull(delegate);
        }

        /* JADX INFO: Access modifiers changed from: protected */
        @Override // vendor.vivoservices.x.com.google.common.cache.ForwardingCache, vendor.vivoservices.x.com.google.common.collect.ForwardingObject
        public final Cache<K, V> delegate() {
            return this.delegate;
        }
    }
}
