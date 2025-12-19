package vendor.vivoservices.x.com.google.common.util.concurrent;

import java.util.concurrent.Callable;
import java.util.concurrent.Future;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public abstract class ForwardingListeningExecutorService extends ForwardingExecutorService implements ListeningExecutorService {
    /* JADX INFO: Access modifiers changed from: protected */
    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.ForwardingExecutorService, vendor.vivoservices.x.com.google.common.collect.ForwardingObject
    public abstract ListeningExecutorService delegate();

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.ForwardingExecutorService, java.util.concurrent.ExecutorService
    public /* bridge */ /* synthetic */ Future submit(Runnable runnable, @ParametricNullness Object obj) {
        return submit(runnable, (Runnable) obj);
    }

    protected ForwardingListeningExecutorService() {
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.ForwardingExecutorService, java.util.concurrent.ExecutorService
    public <T> ListenableFuture<T> submit(Callable<T> task) {
        return delegate().submit((Callable) task);
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.ForwardingExecutorService, java.util.concurrent.ExecutorService
    public ListenableFuture<?> submit(Runnable task) {
        return delegate().submit(task);
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.ForwardingExecutorService, java.util.concurrent.ExecutorService
    public <T> ListenableFuture<T> submit(Runnable task, @ParametricNullness T result) {
        return delegate().submit(task, (Runnable) result);
    }
}
