package com.android.server.net.watchlist.vivonetevolve.netsched;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemProperties;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedConfigurator;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.util.HashSet;
import java.util.function.Consumer;

/* loaded from: classes.dex */
public class NetSchedConfigurator extends Handler {
    public static final String SOLUTION = SystemProperties.get(ISystemPropKey.PRODUCT_SOLUTION, "unknown").toLowerCase();
    public static final String SOLUTION_MTK = "mtk";
    public static final String SOLUTION_QCOM = "qcom";
    public static final String SOLUTION_SAMSUNG = "samsung";
    public static final String SOLUTION_UNISOC = "unisoc";
    public static final String SOLUTION_UNKNOWN = "unknown";
    public static final String TAG = "VNE-NetSchedLocalConfigurator";
    private static volatile NetSchedConfigurator sInstance;
    private final Context mContext;
    private NetSchedConfig mNetSchedConfig;
    private final HashSet<NetSchedConfigCallback> mNetSchedConfigCallbacks;
    private VivoNetEvolveConstants.AnalyserConfigListener mNetSchedConfigListener;
    private boolean mNetSchedEnabled;
    private final VivoNetEvolve mVivoNetEvolve;

    /* renamed from: com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedConfigurator$1, reason: invalid class name */
    class AnonymousClass1 extends VivoNetEvolveConstants.AnalyserConfigListener {
        AnonymousClass1() {
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.AnalyserConfigListener
        public void onNetSchedConfigChanged(final NetSchedConfig netSchedConfig) {
            NetSchedConfigurator.this.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedConfigurator$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onNetSchedConfigChanged$0(netSchedConfig);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onNetSchedConfigChanged$0(NetSchedConfig netSchedConfig) {
            NetSchedConfigurator.this.updateNetSchedConfig(netSchedConfig);
        }
    }

    public static NetSchedConfigurator create(Context context, Looper looper, VivoNetEvolve vivoNetEvolve) {
        synchronized (NetSchedConfigurator.class) {
            if (sInstance == null) {
                sInstance = new NetSchedConfigurator(context, looper, vivoNetEvolve);
            } else {
                loge("NetSchedConfigurator already created!");
            }
        }
        return sInstance;
    }

    public static NetSchedConfigurator getInstance() {
        if (sInstance == null) {
            synchronized (NetSchedConfigurator.class) {
                if (sInstance == null) {
                    loge("NetSchedConfigurator was not yet created.");
                }
            }
        }
        return sInstance;
    }

    private NetSchedConfigurator(Context context, Looper looper, VivoNetEvolve vivoNetEvolve) {
        super(looper);
        this.mNetSchedConfigCallbacks = new HashSet<>();
        this.mNetSchedEnabled = false;
        this.mNetSchedConfig = new NetSchedConfig();
        this.mNetSchedConfigListener = new AnonymousClass1();
        logd("NetSchedConfigurator construct");
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
        this.mVivoNetEvolve.registerAnalyserConfigListener(this.mNetSchedConfigListener);
    }

    public void registerNetSchedConfigCallback(NetSchedConfigCallback callback) {
        this.mNetSchedConfigCallbacks.add(callback);
    }

    public void unregisterNetSchedConfigCallback(NetSchedConfigCallback callback) {
        this.mNetSchedConfigCallbacks.remove(callback);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNetSchedConfig(NetSchedConfig newNetSchedConfig) {
        logd("updateNetSchedConfig, " + newNetSchedConfig);
        this.mNetSchedConfig = newNetSchedConfig;
        final boolean curNetSchedEnabled = newNetSchedConfig.isFeatureEnabled();
        if (curNetSchedEnabled != this.mNetSchedEnabled) {
            this.mNetSchedEnabled = curNetSchedEnabled;
            this.mNetSchedConfigCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedConfigurator$$ExternalSyntheticLambda0
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    ((NetSchedConfigurator.NetSchedConfigCallback) obj).onNetSchedEnabledChanged(curNetSchedEnabled);
                }
            });
        }
    }

    public boolean isNetSchedEnabled() {
        return this.mNetSchedEnabled;
    }

    public boolean isNetSchedGamePkg(String pkgName) {
        return this.mNetSchedConfig.mGamePacks.contains(pkgName);
    }

    public boolean isNetSchedGameUid(int uid) {
        return this.mNetSchedConfig.mGameUids.contains(Integer.valueOf(uid));
    }

    public static boolean isMtkPlatform() {
        return SOLUTION_MTK.equals(SOLUTION);
    }

    public static boolean isQcomPlatform() {
        return SOLUTION_QCOM.equals(SOLUTION);
    }

    public static boolean isSamsungPlatform() {
        return SOLUTION_SAMSUNG.equals(SOLUTION);
    }

    public static boolean isUnisocPlatform() {
        return SOLUTION_UNISOC.equals(SOLUTION);
    }

    public static class NetSchedConfigCallback {
        public void onNetSchedEnabledChanged(boolean enabled) {
        }
    }

    private static void logd(String s) {
        NetSchedLog.d(TAG, s);
    }

    private static void logi(String s) {
        NetSchedLog.i(TAG, s);
    }

    private static void logw(String s) {
        NetSchedLog.w(TAG, s);
    }

    private static void loge(String s) {
        NetSchedLog.e(TAG, s);
    }
}
