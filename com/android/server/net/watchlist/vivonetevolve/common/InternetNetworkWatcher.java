package com.android.server.net.watchlist.vivonetevolve.common;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import com.android.server.net.watchlist.vivonetevolve.base.BaseCallbackWithExecutor;
import com.android.server.net.watchlist.vivonetevolve.base.VneLog;
import com.android.server.net.watchlist.vivonetevolve.common.InternetNetworkWatcher;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/* loaded from: classes.dex */
public class InternetNetworkWatcher extends Handler {
    public static final int EVENT_INIT = 1;
    public static final boolean LOG_DBG = true;
    public static final String LOG_TAG = "InternetNetworkWatcher";
    private static final Object mLock = new Object();
    private static InternetNetworkWatcher sInstance;
    private final ConnectivityManager mConnectivityMgr;
    private final Context mContext;
    public ConnectivityManager.NetworkCallback mInternalNetworkCallback;
    private final HashSet<InternetNetworkCallback> mInternalNetworkCallbacks;
    private final NetworkRequest mInternalNetworkRequest;
    private HashMap<Network, LinkProperties> mNetIdToLp;
    private HashMap<Network, NetworkCapabilities> mNetIdToNc;
    private HashSet<Network> mNetworks;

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

    /* renamed from: com.android.server.net.watchlist.vivonetevolve.common.InternetNetworkWatcher$1, reason: invalid class name */
    class AnonymousClass1 extends ConnectivityManager.NetworkCallback {
        AnonymousClass1() {
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onAvailable(final Network network) {
            super.onAvailable(network);
            InternetNetworkWatcher.logd("onAvailable network:" + network);
            InternetNetworkWatcher.this.mNetworks.add(network);
            InternetNetworkWatcher.this.mInternalNetworkCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.InternetNetworkWatcher$1$$ExternalSyntheticLambda6
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    InternetNetworkWatcher.InternetNetworkCallback internetNetworkCallback = (InternetNetworkWatcher.InternetNetworkCallback) obj;
                    internetNetworkCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.InternetNetworkWatcher$1$$ExternalSyntheticLambda7
                        @Override // java.lang.Runnable
                        public final void run() {
                            internetNetworkCallback.onAvailable(network);
                        }
                    });
                }
            });
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onCapabilitiesChanged(final Network network, final NetworkCapabilities networkCapabilities) {
            super.onCapabilitiesChanged(network, networkCapabilities);
            InternetNetworkWatcher.logd("onLinkPropertiesChanged network:" + network + ", networkCapabilities:" + networkCapabilities);
            InternetNetworkWatcher.this.mNetIdToNc.put(network, networkCapabilities);
            InternetNetworkWatcher.this.mInternalNetworkCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.InternetNetworkWatcher$1$$ExternalSyntheticLambda5
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    InternetNetworkWatcher.InternetNetworkCallback internetNetworkCallback = (InternetNetworkWatcher.InternetNetworkCallback) obj;
                    internetNetworkCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.InternetNetworkWatcher$1$$ExternalSyntheticLambda3
                        @Override // java.lang.Runnable
                        public final void run() {
                            internetNetworkCallback.onCapabilitiesChanged(network, networkCapabilities);
                        }
                    });
                }
            });
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onLinkPropertiesChanged(final Network network, final LinkProperties linkProperties) {
            super.onLinkPropertiesChanged(network, linkProperties);
            InternetNetworkWatcher.logd("onLinkPropertiesChanged network:" + network + ", linkProperties:" + linkProperties);
            InternetNetworkWatcher.this.mNetIdToLp.put(network, linkProperties);
            InternetNetworkWatcher.this.mInternalNetworkCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.InternetNetworkWatcher$1$$ExternalSyntheticLambda2
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    InternetNetworkWatcher.InternetNetworkCallback internetNetworkCallback = (InternetNetworkWatcher.InternetNetworkCallback) obj;
                    internetNetworkCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.InternetNetworkWatcher$1$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            internetNetworkCallback.onLinkPropertiesChanged(network, linkProperties);
                        }
                    });
                }
            });
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onLost(final Network network) {
            super.onLost(network);
            InternetNetworkWatcher.logd("onLost network:" + network);
            InternetNetworkWatcher.this.mNetworks.remove(network);
            InternetNetworkWatcher.this.mNetIdToNc.remove(network);
            InternetNetworkWatcher.this.mNetIdToLp.remove(network);
            InternetNetworkWatcher.this.mInternalNetworkCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.InternetNetworkWatcher$1$$ExternalSyntheticLambda1
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    InternetNetworkWatcher.InternetNetworkCallback internetNetworkCallback = (InternetNetworkWatcher.InternetNetworkCallback) obj;
                    internetNetworkCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.InternetNetworkWatcher$1$$ExternalSyntheticLambda4
                        @Override // java.lang.Runnable
                        public final void run() {
                            internetNetworkCallback.onLost(network);
                        }
                    });
                }
            });
        }
    }

    public static InternetNetworkWatcher create(Context context, Looper looper) {
        InternetNetworkWatcher internetNetworkWatcher;
        synchronized (mLock) {
            if (sInstance == null) {
                logd("InternetNetworkWatcher created.");
                if (looper == null) {
                    looper = Looper.myLooper();
                }
                sInstance = new InternetNetworkWatcher(context, looper);
            }
            internetNetworkWatcher = sInstance;
        }
        return internetNetworkWatcher;
    }

    public static InternetNetworkWatcher getInstance() {
        if (sInstance == null) {
            throw new RuntimeException("InternetNetworkWatcher.getInstance can't be called before create()");
        }
        return sInstance;
    }

    private InternetNetworkWatcher(Context context, Looper looper) {
        super(looper);
        this.mInternalNetworkCallbacks = new HashSet<>();
        this.mNetworks = new HashSet<>();
        this.mNetIdToNc = new HashMap<>();
        this.mNetIdToLp = new HashMap<>();
        this.mInternalNetworkCallback = new AnonymousClass1();
        this.mContext = context;
        this.mConnectivityMgr = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        NetworkRequest.Builder builder = new NetworkRequest.Builder().addCapability(12).addCapability(15);
        builder.addTransportType(0);
        builder.addTransportType(1);
        this.mInternalNetworkRequest = builder.build();
        sendEmptyMessage(1);
    }

    private void init() {
        logd("init");
        this.mConnectivityMgr.registerNetworkCallback(this.mInternalNetworkRequest, this.mInternalNetworkCallback, this);
    }

    public void registerInternalNetworkCallback(final InternetNetworkCallback callback) {
        if (isRunningOnInternetNetworkWatcherThread()) {
            lambda$registerInternalNetworkCallback$0(callback);
        } else {
            post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.InternetNetworkWatcher$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerInternalNetworkCallback$0(callback);
                }
            });
        }
    }

    public void unregisterInternalNetworkCallback(final InternetNetworkCallback callback) {
        if (isRunningOnInternetNetworkWatcherThread()) {
            lambda$unregisterInternalNetworkCallback$1(callback);
        } else {
            post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.InternetNetworkWatcher$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$unregisterInternalNetworkCallback$1(callback);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: handleUnregisterInternalNetworkCallback, reason: merged with bridge method [inline-methods] */
    public void lambda$unregisterInternalNetworkCallback$1(InternetNetworkCallback callback) {
        this.mInternalNetworkCallbacks.remove(callback);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: handleRegisterInternalNetworkCallback, reason: merged with bridge method [inline-methods] */
    public void lambda$registerInternalNetworkCallback$0(final InternetNetworkCallback callback) {
        this.mInternalNetworkCallbacks.add(callback);
        Iterator<Network> it = this.mNetworks.iterator();
        while (it.hasNext()) {
            final Network network = it.next();
            callback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.InternetNetworkWatcher$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    callback.onAvailable(network);
                }
            });
            final NetworkCapabilities networkCapabilities = this.mNetIdToNc.get(network);
            if (networkCapabilities != null) {
                callback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.InternetNetworkWatcher$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        callback.onCapabilitiesChanged(network, networkCapabilities);
                    }
                });
            }
            final LinkProperties linkProperties = this.mNetIdToLp.get(network);
            if (linkProperties != null) {
                callback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.InternetNetworkWatcher$$ExternalSyntheticLambda4
                    @Override // java.lang.Runnable
                    public final void run() {
                        callback.onLinkPropertiesChanged(network, linkProperties);
                    }
                });
            }
        }
    }

    private void ensureRunningOnInternetNetworkWatcherThread() {
        if (!isRunningOnInternetNetworkWatcherThread()) {
            throw new IllegalStateException("Not running on InternetNetworkWatcher thread: " + Thread.currentThread().getName());
        }
    }

    private boolean isRunningOnInternetNetworkWatcherThread() {
        return getLooper().getThread() == Thread.currentThread();
    }

    public static class InternetNetworkCallback extends BaseCallbackWithExecutor {
        public InternetNetworkCallback(Executor executor) {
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

    /* JADX INFO: Access modifiers changed from: private */
    public static void logd(String s) {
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
