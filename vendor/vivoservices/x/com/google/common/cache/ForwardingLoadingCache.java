package vendor.vivoservices.x.com.google.common.cache;

import java.util.concurrent.ExecutionException;
import vendor.vivoservices.x.com.google.common.base.Preconditions;
import vendor.vivoservices.x.com.google.common.collect.ImmutableMap;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public abstract class ForwardingLoadingCache<K, V> extends ForwardingCache<K, V> implements LoadingCache<K, V> {
    /* JADX INFO: Access modifiers changed from: protected */
    @Override // vendor.vivoservices.x.com.google.common.cache.ForwardingCache, vendor.vivoservices.x.com.google.common.collect.ForwardingObject
    public abstract LoadingCache<K, V> delegate();

    protected ForwardingLoadingCache() {
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.LoadingCache
    public V get(K key) throws ExecutionException {
        return delegate().get(key);
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.LoadingCache
    public V getUnchecked(K key) {
        return delegate().getUnchecked(key);
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.LoadingCache
    public ImmutableMap<K, V> getAll(Iterable<? extends K> keys) throws ExecutionException {
        return delegate().getAll(keys);
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.LoadingCache, vendor.vivoservices.x.com.google.common.base.Function
    public V apply(K key) {
        return delegate().apply(key);
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.LoadingCache
    public void refresh(K key) {
        delegate().refresh(key);
    }

    public static abstract class SimpleForwardingLoadingCache<K, V> extends ForwardingLoadingCache<K, V> {
        private final LoadingCache<K, V> delegate;

        protected SimpleForwardingLoadingCache(LoadingCache<K, V> delegate) {
            this.delegate = (LoadingCache) Preconditions.checkNotNull(delegate);
        }

        /* JADX INFO: Access modifiers changed from: protected */
        @Override // vendor.vivoservices.x.com.google.common.cache.ForwardingLoadingCache, vendor.vivoservices.x.com.google.common.cache.ForwardingCache, vendor.vivoservices.x.com.google.common.collect.ForwardingObject
        public final LoadingCache<K, V> delegate() {
            return this.delegate;
        }
    }
}
