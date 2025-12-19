package vendor.vivoservices.x.com.google.common.util.concurrent;

import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import vendor.vivoservices.x.com.google.common.base.Supplier;
import vendor.vivoservices.x.com.google.common.util.concurrent.Service;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public abstract class AbstractIdleService implements Service {
    private final Service delegate;
    private final Supplier<String> threadNameSupplier;

    protected abstract void shutDown() throws Exception;

    protected abstract void startUp() throws Exception;

    private final class ThreadNameSupplier implements Supplier<String> {
        private ThreadNameSupplier() {
        }

        @Override // vendor.vivoservices.x.com.google.common.base.Supplier
        public String get() {
            return AbstractIdleService.this.serviceName() + " " + AbstractIdleService.this.state();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    final class DelegateService extends AbstractService {
        private DelegateService() {
        }

        @Override // vendor.vivoservices.x.com.google.common.util.concurrent.AbstractService
        protected final void doStart() {
            MoreExecutors.renamingDecorator(AbstractIdleService.this.executor(), (Supplier<String>) AbstractIdleService.this.threadNameSupplier).execute(new Runnable() { // from class: vendor.vivoservices.x.com.google.common.util.concurrent.AbstractIdleService$DelegateService$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.m6441xabf6ca75();
                }
            });
        }

        /* renamed from: lambda$doStart$0$vendor-vivoservices-x-com-google-common-util-concurrent-AbstractIdleService$DelegateService, reason: not valid java name */
        /* synthetic */ void m6441xabf6ca75() {
            try {
                AbstractIdleService.this.startUp();
                notifyStarted();
            } catch (Throwable t) {
                Platform.restoreInterruptIfIsInterruptedException(t);
                notifyFailed(t);
            }
        }

        @Override // vendor.vivoservices.x.com.google.common.util.concurrent.AbstractService
        protected final void doStop() {
            MoreExecutors.renamingDecorator(AbstractIdleService.this.executor(), (Supplier<String>) AbstractIdleService.this.threadNameSupplier).execute(new Runnable() { // from class: vendor.vivoservices.x.com.google.common.util.concurrent.AbstractIdleService$DelegateService$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.m6442x24571ee6();
                }
            });
        }

        /* renamed from: lambda$doStop$1$vendor-vivoservices-x-com-google-common-util-concurrent-AbstractIdleService$DelegateService, reason: not valid java name */
        /* synthetic */ void m6442x24571ee6() {
            try {
                AbstractIdleService.this.shutDown();
                notifyStopped();
            } catch (Throwable t) {
                Platform.restoreInterruptIfIsInterruptedException(t);
                notifyFailed(t);
            }
        }

        @Override // vendor.vivoservices.x.com.google.common.util.concurrent.AbstractService
        public String toString() {
            return AbstractIdleService.this.toString();
        }
    }

    protected AbstractIdleService() {
        this.threadNameSupplier = new ThreadNameSupplier();
        this.delegate = new DelegateService();
    }

    protected Executor executor() {
        return new Executor() { // from class: vendor.vivoservices.x.com.google.common.util.concurrent.AbstractIdleService$$ExternalSyntheticLambda0
            @Override // java.util.concurrent.Executor
            public final void execute(Runnable runnable) {
                this.f$0.m6440x1c2b9f9f(runnable);
            }
        };
    }

    /* renamed from: lambda$executor$0$vendor-vivoservices-x-com-google-common-util-concurrent-AbstractIdleService, reason: not valid java name */
    /* synthetic */ void m6440x1c2b9f9f(Runnable command) {
        MoreExecutors.newThread(this.threadNameSupplier.get(), command).start();
    }

    public String toString() {
        return serviceName() + " [" + state() + "]";
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.Service
    public final boolean isRunning() {
        return this.delegate.isRunning();
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.Service
    public final Service.State state() {
        return this.delegate.state();
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.Service
    public final void addListener(Service.Listener listener, Executor executor) {
        this.delegate.addListener(listener, executor);
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.Service
    public final Throwable failureCause() {
        return this.delegate.failureCause();
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.Service
    public final Service startAsync() {
        this.delegate.startAsync();
        return this;
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.Service
    public final Service stopAsync() {
        this.delegate.stopAsync();
        return this;
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.Service
    public final void awaitRunning() {
        this.delegate.awaitRunning();
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.Service
    public final void awaitRunning(long timeout, TimeUnit unit) throws TimeoutException {
        this.delegate.awaitRunning(timeout, unit);
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.Service
    public final void awaitTerminated() {
        this.delegate.awaitTerminated();
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.Service
    public final void awaitTerminated(long timeout, TimeUnit unit) throws TimeoutException {
        this.delegate.awaitTerminated(timeout, unit);
    }

    protected String serviceName() {
        return getClass().getSimpleName();
    }
}
