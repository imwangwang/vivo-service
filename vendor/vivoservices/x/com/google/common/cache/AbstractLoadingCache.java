package vendor.vivoservices.x.com.google.common.cache;

import java.util.Map;
import java.util.concurrent.ExecutionException;
import vendor.vivoservices.x.com.google.common.collect.ImmutableMap;
import vendor.vivoservices.x.com.google.common.collect.Maps;
import vendor.vivoservices.x.com.google.common.util.concurrent.UncheckedExecutionException;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public abstract class AbstractLoadingCache<K, V> extends AbstractCache<K, V> implements LoadingCache<K, V> {
    protected AbstractLoadingCache() {
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.LoadingCache
    public V getUnchecked(K key) {
        try {
            return get(key);
        } catch (ExecutionException e) {
            throw new UncheckedExecutionException(e.getCause());
        }
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.LoadingCache
    public ImmutableMap<K, V> getAll(Iterable<? extends K> keys) throws ExecutionException {
        Map<K, V> result = Maps.newLinkedHashMap();
        for (K key : keys) {
            if (!result.containsKey(key)) {
                result.put(key, get(key));
            }
        }
        return ImmutableMap.copyOf((Map) result);
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.LoadingCache, vendor.vivoservices.x.com.google.common.base.Function
    public final V apply(K key) {
        return getUnchecked(key);
    }

    @Override // vendor.vivoservices.x.com.google.common.cache.LoadingCache
    public void refresh(K key) {
        throw new UnsupportedOperationException();
    }
}
