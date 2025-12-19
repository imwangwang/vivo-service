package vendor.vivoservices.x.com.google.common.util.concurrent;

import vendor.vivoservices.x.com.google.common.util.concurrent.AbstractFuture;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public final class SettableFuture<V> extends AbstractFuture.TrustedFuture<V> {
    public static <V> SettableFuture<V> create() {
        return new SettableFuture<>();
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.AbstractFuture
    public boolean set(@ParametricNullness V value) {
        return super.set(value);
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.AbstractFuture
    public boolean setException(Throwable throwable) {
        return super.setException(throwable);
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.AbstractFuture
    public boolean setFuture(ListenableFuture<? extends V> future) {
        return super.setFuture(future);
    }

    private SettableFuture() {
    }
}
