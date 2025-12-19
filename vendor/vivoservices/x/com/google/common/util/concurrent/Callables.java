package vendor.vivoservices.x.com.google.common.util.concurrent;

import java.util.concurrent.Callable;
import vendor.vivoservices.x.com.google.common.base.Preconditions;
import vendor.vivoservices.x.com.google.common.base.Supplier;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public final class Callables {
    private Callables() {
    }

    static /* synthetic */ Object lambda$returning$0(Object value) throws Exception {
        return value;
    }

    public static <T> Callable<T> returning(@ParametricNullness final T value) {
        return new Callable() { // from class: vendor.vivoservices.x.com.google.common.util.concurrent.Callables$$ExternalSyntheticLambda2
            @Override // java.util.concurrent.Callable
            public final Object call() {
                return Callables.lambda$returning$0(value);
            }
        };
    }

    public static <T> AsyncCallable<T> asAsyncCallable(final Callable<T> callable, final ListeningExecutorService listeningExecutorService) {
        Preconditions.checkNotNull(callable);
        Preconditions.checkNotNull(listeningExecutorService);
        return new AsyncCallable() { // from class: vendor.vivoservices.x.com.google.common.util.concurrent.Callables$$ExternalSyntheticLambda1
            @Override // vendor.vivoservices.x.com.google.common.util.concurrent.AsyncCallable
            public final ListenableFuture call() {
                return listeningExecutorService.submit(callable);
            }
        };
    }

    static <T> Callable<T> threadRenaming(final Callable<T> callable, final Supplier<String> nameSupplier) {
        Preconditions.checkNotNull(nameSupplier);
        Preconditions.checkNotNull(callable);
        return new Callable() { // from class: vendor.vivoservices.x.com.google.common.util.concurrent.Callables$$ExternalSyntheticLambda0
            @Override // java.util.concurrent.Callable
            public final Object call() {
                return Callables.lambda$threadRenaming$2(nameSupplier, callable);
            }
        };
    }

    static /* synthetic */ Object lambda$threadRenaming$2(Supplier nameSupplier, Callable callable) throws Exception {
        Thread currentThread = Thread.currentThread();
        String oldName = currentThread.getName();
        boolean restoreName = trySetName((String) nameSupplier.get(), currentThread);
        try {
            return callable.call();
        } finally {
            if (restoreName) {
                trySetName(oldName, currentThread);
            }
        }
    }

    static Runnable threadRenaming(final Runnable task, final Supplier<String> nameSupplier) {
        Preconditions.checkNotNull(nameSupplier);
        Preconditions.checkNotNull(task);
        return new Runnable() { // from class: vendor.vivoservices.x.com.google.common.util.concurrent.Callables$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                Callables.lambda$threadRenaming$3(nameSupplier, task);
            }
        };
    }

    static /* synthetic */ void lambda$threadRenaming$3(Supplier nameSupplier, Runnable task) {
        Thread currentThread = Thread.currentThread();
        String oldName = currentThread.getName();
        boolean restoreName = trySetName((String) nameSupplier.get(), currentThread);
        try {
            task.run();
        } finally {
            if (restoreName) {
                trySetName(oldName, currentThread);
            }
        }
    }

    private static boolean trySetName(String threadName, Thread currentThread) {
        try {
            currentThread.setName(threadName);
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }
}
