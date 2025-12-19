package vendor.vivoservices.x.com.google.common.cache;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public interface Weigher<K, V> {
    int weigh(K k, V v);
}
