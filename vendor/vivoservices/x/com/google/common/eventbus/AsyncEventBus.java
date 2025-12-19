package vendor.vivoservices.x.com.google.common.eventbus;

import com.android.server.wm.VivoMultiWindowConfig;
import java.util.concurrent.Executor;
import vendor.vivoservices.x.com.google.common.eventbus.EventBus;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public class AsyncEventBus extends EventBus {
    public AsyncEventBus(String identifier, Executor executor) {
        super(identifier, executor, Dispatcher.legacyAsync(), EventBus.LoggingHandler.INSTANCE);
    }

    public AsyncEventBus(Executor executor, SubscriberExceptionHandler subscriberExceptionHandler) {
        super(VivoMultiWindowConfig.KEY_DEFAULT, executor, Dispatcher.legacyAsync(), subscriberExceptionHandler);
    }

    public AsyncEventBus(Executor executor) {
        super(VivoMultiWindowConfig.KEY_DEFAULT, executor, Dispatcher.legacyAsync(), EventBus.LoggingHandler.INSTANCE);
    }
}
