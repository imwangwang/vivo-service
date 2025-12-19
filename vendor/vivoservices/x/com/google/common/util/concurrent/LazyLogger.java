package vendor.vivoservices.x.com.google.common.util.concurrent;

import java.util.logging.Logger;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
final class LazyLogger {
    private volatile Logger logger;
    private final String loggerName;

    LazyLogger(Class<?> ownerOfLogger) {
        this.loggerName = ownerOfLogger.getName();
    }

    Logger get() {
        Logger local = this.logger;
        if (local != null) {
            return local;
        }
        synchronized (this) {
            Logger local2 = this.logger;
            if (local2 != null) {
                return local2;
            }
            Logger logger = Logger.getLogger(this.loggerName);
            this.logger = logger;
            return logger;
        }
    }
}
