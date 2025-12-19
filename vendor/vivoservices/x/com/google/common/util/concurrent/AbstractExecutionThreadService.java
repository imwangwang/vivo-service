package vendor.vivoservices.x.com.google.common.util.concurrent;

import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import vendor.vivoservices.x.com.google.common.base.Supplier;
import vendor.vivoservices.x.com.google.common.util.concurrent.Service;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public abstract class AbstractExecutionThreadService implements Service {
    private static final LazyLogger logger = new LazyLogger(AbstractExecutionThreadService.class);
    private final Service delegate = new AnonymousClass1();

    protected abstract void run() throws Exception;

    /* renamed from: vendor.vivoservices.x.com.google.common.util.concurrent.AbstractExecutionThreadService$1, reason: invalid class name */
    class AnonymousClass1 extends AbstractService {
        AnonymousClass1() {
        }

        @Override // vendor.vivoservices.x.com.google.common.util.concurrent.AbstractService
        protected final void doStart() {
            Executor executor = MoreExecutors.renamingDecorator(AbstractExecutionThreadService.this.executor(), (Supplier<String>) new Supplier() { // from class: vendor.vivoservices.x.com.google.common.util.concurrent.AbstractExecutionThreadService$1$$ExternalSyntheticLambda0
                @Override // vendor.vivoservices.x.com.google.common.base.Supplier
                public final Object get() {
                    return this.f$0.m6438x57e7ce58();
                }
            });
            executor.execute(new Runnable() { // from class: vendor.vivoservices.x.com.google.common.util.concurrent.AbstractExecutionThreadService$1$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.m6439x8fd8a977();
                }
            });
        }

        /* renamed from: lambda$doStart$0$vendor-vivoservices-x-com-google-common-util-concurrent-AbstractExecutionThreadService$1, reason: not valid java name */
        /* synthetic */ String m6438x57e7ce58() {
            return AbstractExecutionThreadService.this.serviceName();
        }

        /* renamed from: lambda$doStart$1$vendor-vivoservices-x-com-google-common-util-concurrent-AbstractExecutionThreadService$1, reason: not valid java name */
        /* synthetic */ void m6439x8fd8a977() {
            try {
                AbstractExecutionThreadService.this.startUp();
                notifyStarted();
                if (isRunning()) {
                    try {
                        AbstractExecutionThreadService.this.run();
                    } catch (Throwable t) {
                        Platform.restoreInterruptIfIsInterruptedException(t);
                        try {
                            AbstractExecutionThreadService.this.shutDown();
                        } catch (Exception ignored) {
                            Platform.restoreInterruptIfIsInterruptedException(ignored);
                            AbstractExecutionThreadService.logger.get().log(Level.WARNING, "Error while attempting to shut down the service after failure.", (Throwable) ignored);
                        }
                        notifyFailed(t);
                        return;
                    }
                }
                AbstractExecutionThreadService.this.shutDown();
                notifyStopped();
            } catch (Throwable t2) {
                Platform.restoreInterruptIfIsInterruptedException(t2);
                notifyFailed(t2);
            }
        }

        @Override // vendor.vivoservices.x.com.google.common.util.concurrent.AbstractService
        protected void doStop() {
            AbstractExecutionThreadService.this.triggerShutdown();
        }

        @Override // vendor.vivoservices.x.com.google.common.util.concurrent.AbstractService
        public String toString() {
            return AbstractExecutionThreadService.this.toString();
        }
    }

    protected AbstractExecutionThreadService() {
    }

    protected void startUp() throws Exception {
    }

    protected void shutDown() throws Exception {
    }

    protected void triggerShutdown() {
    }

    protected Executor executor() {
        return new Executor() { // from class: vendor.vivoservices.x.com.google.common.util.concurrent.AbstractExecutionThreadService$$ExternalSyntheticLambda0
            @Override // java.util.concurrent.Executor
            public final void execute(Runnable runnable) {
                this.f$0.m6437x7c3c5ef5(runnable);
            }
        };
    }

    /* renamed from: lambda$executor$0$vendor-vivoservices-x-com-google-common-util-concurrent-AbstractExecutionThreadService, reason: not valid java name */
    /* synthetic */ void m6437x7c3c5ef5(Runnable command) {
        MoreExecutors.newThread(serviceName(), command).start();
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
