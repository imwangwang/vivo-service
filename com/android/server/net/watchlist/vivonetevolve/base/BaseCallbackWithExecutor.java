package com.android.server.net.watchlist.vivonetevolve.base;

import java.util.concurrent.Executor;

/* loaded from: classes.dex */
public class BaseCallbackWithExecutor {
    private final Executor mExecutor;

    public BaseCallbackWithExecutor(Executor executor) {
        this.mExecutor = executor;
    }

    public Executor getExecutor() {
        return this.mExecutor;
    }

    public void invokeFromExecutor(Runnable runnable) {
        this.mExecutor.execute(runnable);
    }
}
