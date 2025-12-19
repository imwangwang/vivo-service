package vendor.vivoservices.x.com.google.common.cache;

import java.util.concurrent.Executor;
import vendor.vivoservices.x.com.google.common.base.Preconditions;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public final class RemovalListeners {
    private RemovalListeners() {
    }

    public static <K, V> RemovalListener<K, V> asynchronous(final RemovalListener<K, V> listener, final Executor executor) {
        Preconditions.checkNotNull(listener);
        Preconditions.checkNotNull(executor);
        return new RemovalListener() { // from class: vendor.vivoservices.x.com.google.common.cache.RemovalListeners$$ExternalSyntheticLambda0
            @Override // vendor.vivoservices.x.com.google.common.cache.RemovalListener
            public final void onRemoval(RemovalNotification removalNotification) {
                executor.execute(new Runnable() { // from class: vendor.vivoservices.x.com.google.common.cache.RemovalListeners$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        removalListener.onRemoval(removalNotification);
                    }
                });
            }
        };
    }
}
