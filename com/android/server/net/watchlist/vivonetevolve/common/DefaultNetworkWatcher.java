package com.android.server.net.watchlist.vivonetevolve.common;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import com.android.server.net.watchlist.vivonetevolve.base.BaseCallbackWithExecutor;
import com.android.server.net.watchlist.vivonetevolve.base.VneLog;
import com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher;
import java.util.HashSet;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/* loaded from: classes.dex */
public class DefaultNetworkWatcher extends Handler {
    public static final int EVENT_INIT = 1;
    public static final boolean LOG_DBG = false;
    public static final String LOG_TAG = "DefaultNetworkWatcher";
    private static final Object mLock = new Object();
    private static DefaultNetworkWatcher sInstance;
    private ConnectivityManager mConnectivityMgr;
    private Context mContext;
    public ConnectivityManager.NetworkCallback mDefaultNetworkCallback;
    private HashSet<DefaultNetworkCallback> mDefaultNetworkCallbacks;
    private LinkProperties mLinkProperties;
    private Network mNetwork;
    private NetworkCapabilities mNetworkCapabilities;

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        super.handleMessage(msg);
        switch (msg.what) {
            case 1:
                init();
                break;
            default:
                loge("recv unknown msg: " + msg);
                break;
        }
    }

    /* renamed from: com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher$1, reason: invalid class name */
    class AnonymousClass1 extends ConnectivityManager.NetworkCallback {
        AnonymousClass1() {
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onAvailable(final Network network) {
            super.onAvailable(network);
            DefaultNetworkWatcher.this.mNetwork = network;
            DefaultNetworkWatcher.this.mDefaultNetworkCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher$1$$ExternalSyntheticLambda6
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    DefaultNetworkWatcher.DefaultNetworkCallback defaultNetworkCallback = (DefaultNetworkWatcher.DefaultNetworkCallback) obj;
                    defaultNetworkCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher$1$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            defaultNetworkCallback.onAvailable(network);
                        }
                    });
                }
            });
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onCapabilitiesChanged(final Network network, final NetworkCapabilities networkCapabilities) {
            super.onCapabilitiesChanged(network, networkCapabilities);
            DefaultNetworkWatcher.this.mNetworkCapabilities = networkCapabilities;
            DefaultNetworkWatcher.this.mDefaultNetworkCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher$1$$ExternalSyntheticLambda2
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    DefaultNetworkWatcher.DefaultNetworkCallback defaultNetworkCallback = (DefaultNetworkWatcher.DefaultNetworkCallback) obj;
                    defaultNetworkCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher$1$$ExternalSyntheticLambda4
                        @Override // java.lang.Runnable
                        public final void run() {
                            defaultNetworkCallback.onCapabilitiesChanged(network, networkCapabilities);
                        }
                    });
                }
            });
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onLinkPropertiesChanged(final Network network, final LinkProperties linkProperties) {
            super.onLinkPropertiesChanged(network, linkProperties);
            DefaultNetworkWatcher.this.mLinkProperties = linkProperties;
            DefaultNetworkWatcher.this.mDefaultNetworkCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher$1$$ExternalSyntheticLambda7
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    DefaultNetworkWatcher.DefaultNetworkCallback defaultNetworkCallback = (DefaultNetworkWatcher.DefaultNetworkCallback) obj;
                    defaultNetworkCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher$1$$ExternalSyntheticLambda5
                        @Override // java.lang.Runnable
                        public final void run() {
                            defaultNetworkCallback.onLinkPropertiesChanged(network, linkProperties);
                        }
                    });
                }
            });
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onLost(final Network network) {
            super.onLost(network);
            DefaultNetworkWatcher.this.mNetwork = null;
            DefaultNetworkWatcher.this.mNetworkCapabilities = null;
            DefaultNetworkWatcher.this.mLinkProperties = null;
            DefaultNetworkWatcher.this.mDefaultNetworkCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher$1$$ExternalSyntheticLambda3
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    DefaultNetworkWatcher.DefaultNetworkCallback defaultNetworkCallback = (DefaultNetworkWatcher.DefaultNetworkCallback) obj;
                    defaultNetworkCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher$1$$ExternalSyntheticLambda1
                        @Override // java.lang.Runnable
                        public final void run() {
                            defaultNetworkCallback.onLost(network);
                        }
                    });
                }
            });
        }
    }

    public static DefaultNetworkWatcher create(Context context, Looper looper) {
        DefaultNetworkWatcher defaultNetworkWatcher;
        synchronized (mLock) {
            if (sInstance == null) {
                logd("DefaultNetworkWatcher created.");
                if (looper == null) {
                    looper = Looper.myLooper();
                }
                sInstance = new DefaultNetworkWatcher(context, looper);
            }
            defaultNetworkWatcher = sInstance;
        }
        return defaultNetworkWatcher;
    }

    public static DefaultNetworkWatcher getInstance() {
        if (sInstance == null) {
            throw new RuntimeException("DefaultNetworkWatcher.getInstance can't be called before create()");
        }
        return sInstance;
    }

    private DefaultNetworkWatcher(Context context, Looper looper) {
        super(looper);
        this.mDefaultNetworkCallbacks = new HashSet<>();
        this.mDefaultNetworkCallback = new AnonymousClass1();
        this.mContext = context;
        this.mConnectivityMgr = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        sendEmptyMessage(1);
    }

    private void init() {
        logd("init");
        this.mConnectivityMgr.registerDefaultNetworkCallback(this.mDefaultNetworkCallback, this);
    }

    public Network getNetwork() {
        return this.mNetwork;
    }

    public NetworkCapabilities getNetworkCapabilities() {
        return this.mNetworkCapabilities;
    }

    public LinkProperties getLinkProperties() {
        return this.mLinkProperties;
    }

    public void registerDefaultNetworkCallback(final DefaultNetworkCallback callback) {
        if (isRunningOnDefaultNetworkWatcherThread()) {
            lambda$registerDefaultNetworkCallback$0(callback);
        } else {
            post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerDefaultNetworkCallback$0(callback);
                }
            });
        }
    }

    public void unregisterDefaultNetworkCallback(final DefaultNetworkCallback callback) {
        if (isRunningOnDefaultNetworkWatcherThread()) {
            lambda$unregisterDefaultNetworkCallback$1(callback);
        } else {
            post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$unregisterDefaultNetworkCallback$1(callback);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: handleUnregisterDefaultNetworkCallback, reason: merged with bridge method [inline-methods] */
    public void lambda$unregisterDefaultNetworkCallback$1(DefaultNetworkCallback callback) {
        this.mDefaultNetworkCallbacks.remove(callback);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: handleRegisterDefaultNetworkCallback, reason: merged with bridge method [inline-methods] */
    public void lambda$registerDefaultNetworkCallback$0(final DefaultNetworkCallback callback) {
        this.mDefaultNetworkCallbacks.add(callback);
        if (this.mNetwork != null) {
            callback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$handleRegisterDefaultNetworkCallback$2(callback);
                }
            });
            if (this.mNetworkCapabilities != null) {
                callback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$handleRegisterDefaultNetworkCallback$3(callback);
                    }
                });
            }
            if (this.mLinkProperties != null) {
                callback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$handleRegisterDefaultNetworkCallback$4(callback);
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleRegisterDefaultNetworkCallback$2(DefaultNetworkCallback callback) {
        callback.onAvailable(this.mNetwork);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleRegisterDefaultNetworkCallback$3(DefaultNetworkCallback callback) {
        callback.onCapabilitiesChanged(this.mNetwork, this.mNetworkCapabilities);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleRegisterDefaultNetworkCallback$4(DefaultNetworkCallback callback) {
        callback.onLinkPropertiesChanged(this.mNetwork, this.mLinkProperties);
    }

    private void ensureRunningOnDefaultNetworkWatcherThread() {
        if (!isRunningOnDefaultNetworkWatcherThread()) {
            throw new IllegalStateException("Not running on DefaultNetworkWatcher thread: " + Thread.currentThread().getName());
        }
    }

    private boolean isRunningOnDefaultNetworkWatcherThread() {
        return getLooper().getThread() == Thread.currentThread();
    }

    public static class DefaultNetworkCallback extends BaseCallbackWithExecutor {
        public DefaultNetworkCallback(Executor executor) {
            super(executor);
        }

        public void onAvailable(Network network) {
        }

        public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
        }

        public void onLinkPropertiesChanged(Network network, LinkProperties linkProperties) {
        }

        public void onLost(Network network) {
        }
    }

    private static void logd(String s) {
        VneLog.d(LOG_TAG, s);
    }

    private static void logi(String s) {
        VneLog.i(LOG_TAG, s);
    }

    private static void logw(String s) {
        VneLog.w(LOG_TAG, s);
    }

    private static void loge(String s) {
        VneLog.e(LOG_TAG, s);
    }
}
