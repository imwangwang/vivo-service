package com.android.server.net.watchlist.vivonetevolve.careermode;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.ContentObserver;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.ArraySet;
import android.util.FtFeature;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.net.watchlist.vivonetevolve.base.BaseCallbackWithExecutor;
import com.android.server.net.watchlist.vivonetevolve.base.VneLog;
import com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor;
import com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher;
import com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher;
import java.io.File;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/* loaded from: classes.dex */
public class CareerModeMonitor extends Handler {
    private static final String PREFERENCES_FILE = "career_mode_network_acc.xml";
    public static final String SETTINGS_KEY_CAREER_MODE_ENABLED = "vivo_career_mode_toggle_state";
    public static final String SETTINGS_KEY_CAREER_MODE_NETWORK_ACC_ENABLED = "vivo_career_mode_order_assistance_toggle_state";
    public static final String SP_KEY_TOAST_CACHE = "toast_cache";
    public static final String TAG = "VNE-CareerModeMonitor";
    private static final Object mLock = new Object();
    private static CareerModeMonitor sInstance;
    private final HashSet<Integer> mAllAliveApps;
    private final HashSet<Integer> mAllAliveCareerApps;
    private final Set<CareerModeCallback> mCareerModeCallbacks;
    private final Context mContext;
    private NetworkCapabilities mDefaultNetCapa;
    private final DefaultNetworkWatcher mDefaultNetworkWatcher;
    private SharedPreferences.Editor mEditor;
    private final boolean mFeatureSupport;
    private boolean mIsDefaultCellularNet;
    private final Set<Integer> mOnlineConfigCareerApps;
    private boolean mOnlineConfigEnabled;
    private SharedPreferences mPreferences;
    private final ProcessStateWatcher mProcessStateWatcher;
    private final ContentResolver mResolver;
    private boolean mUserFeatureEnabled;
    private boolean mUserNetAccEnabled;
    private final VivoNetEvolve mVivoNetEvolve;

    private CareerModeMonitor(Context context, Looper looper, VivoNetEvolve vivoNetEvolve) {
        super(looper);
        this.mCareerModeCallbacks = new ArraySet();
        this.mDefaultNetCapa = null;
        this.mIsDefaultCellularNet = false;
        this.mOnlineConfigEnabled = false;
        this.mUserFeatureEnabled = false;
        this.mUserNetAccEnabled = false;
        this.mOnlineConfigCareerApps = new HashSet();
        this.mAllAliveApps = new HashSet<>();
        this.mAllAliveCareerApps = new HashSet<>();
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
        this.mResolver = this.mContext.getContentResolver();
        this.mProcessStateWatcher = ProcessStateWatcher.getInstance();
        this.mDefaultNetworkWatcher = DefaultNetworkWatcher.getInstance();
        this.mFeatureSupport = FtFeature.isFeatureSupport("vivo.software.professionmode");
        if (this.mFeatureSupport && isSupportChargeLimit()) {
            initSharedPreferences();
            registerEvents();
        }
    }

    public static CareerModeMonitor create(Context context, Looper looper, VivoNetEvolve vivoNetEvolve) {
        CareerModeMonitor careerModeMonitor;
        synchronized (mLock) {
            if (sInstance == null) {
                logd("CareerModeMonitor created.");
                sInstance = new CareerModeMonitor(context, looper, vivoNetEvolve);
            }
            careerModeMonitor = sInstance;
        }
        return careerModeMonitor;
    }

    public static CareerModeMonitor getInstance() {
        if (sInstance == null) {
            throw new RuntimeException("CareerModeMonitor.getInstance can't be called before create()");
        }
        return sInstance;
    }

    private void registerEvents() {
        this.mDefaultNetworkWatcher.registerDefaultNetworkCallback(new DefaultNetworkWatcher.DefaultNetworkCallback(new Executor() { // from class: com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor$$ExternalSyntheticLambda6
            @Override // java.util.concurrent.Executor
            public final void execute(Runnable runnable) {
                this.f$0.post(runnable);
            }
        }) { // from class: com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor.1
            @Override // com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher.DefaultNetworkCallback
            public void onCapabilitiesChanged(Network network, NetworkCapabilities curNetCapa) {
                super.onCapabilitiesChanged(network, curNetCapa);
                CareerModeMonitor.this.mDefaultNetCapa = curNetCapa;
                boolean isCellular = curNetCapa.hasTransport(0);
                if (CareerModeMonitor.this.mIsDefaultCellularNet != isCellular) {
                    CareerModeMonitor.this.mIsDefaultCellularNet = isCellular;
                    CareerModeMonitor.this.updateStateAndNotifyIfNeed("onDefaultNetCapaCahanged");
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher.DefaultNetworkCallback
            public void onLost(Network network) {
                super.onLost(network);
                if (CareerModeMonitor.this.mDefaultNetCapa == null) {
                    return;
                }
                CareerModeMonitor.this.mDefaultNetCapa = null;
                if (CareerModeMonitor.this.mIsDefaultCellularNet) {
                    CareerModeMonitor.this.mIsDefaultCellularNet = false;
                    CareerModeMonitor.this.updateStateAndNotifyIfNeed("onDefaultNetLost");
                }
            }
        });
        this.mResolver.registerContentObserver(Settings.Secure.getUriFor(SETTINGS_KEY_CAREER_MODE_ENABLED), false, new ContentObserver(this) { // from class: com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor.2
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange, Uri uri) {
                CareerModeMonitor.this.updateUserCareerModeEnabled();
            }
        });
        this.mResolver.registerContentObserver(Settings.Secure.getUriFor(SETTINGS_KEY_CAREER_MODE_NETWORK_ACC_ENABLED), false, new ContentObserver(this) { // from class: com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor.3
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange, Uri uri) {
                CareerModeMonitor.this.updateUserCareerModeNetAccEnabled();
            }
        });
        this.mVivoNetEvolve.registerAnalyserConfigListener(new AnonymousClass4());
        this.mProcessStateWatcher.registerProcessCallback(new ProcessStateWatcher.ProcessStateCallback(new Executor() { // from class: com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor$$ExternalSyntheticLambda6
            @Override // java.util.concurrent.Executor
            public final void execute(Runnable runnable) {
                this.f$0.post(runnable);
            }
        }) { // from class: com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor.5
            @Override // com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher.ProcessStateCallback
            public void onAppFirstProcessCreated(int uid) {
                super.onAppFirstProcessCreated(uid);
                CareerModeMonitor.this.mAllAliveApps.add(Integer.valueOf(uid));
                if (CareerModeMonitor.this.mOnlineConfigCareerApps.contains(Integer.valueOf(uid))) {
                    CareerModeMonitor.this.updateStateAndNotifyIfNeed("onAppFirstProcessCreated");
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher.ProcessStateCallback
            public void onAppAllProcessDied(int uid) {
                super.onAppAllProcessDied(uid);
                CareerModeMonitor.this.mAllAliveApps.remove(Integer.valueOf(uid));
                if (CareerModeMonitor.this.mOnlineConfigCareerApps.contains(Integer.valueOf(uid))) {
                    CareerModeMonitor.this.updateStateAndNotifyIfNeed("onAppAllProcessDied");
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher.ProcessStateCallback
            public void onFgActEvent(int uid, boolean fg) {
                super.onFgActEvent(uid, fg);
                if (fg && CareerModeMonitor.this.mOnlineConfigCareerApps.contains(Integer.valueOf(uid))) {
                    CareerModeMonitor.this.sendToastBroadcastIfNeed(uid);
                }
            }
        });
        updateUserCareerModeEnabled();
        updateUserCareerModeNetAccEnabled();
    }

    /* renamed from: com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor$4, reason: invalid class name */
    class AnonymousClass4 extends VivoNetEvolveConstants.AnalyserConfigListener {
        AnonymousClass4() {
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.AnalyserConfigListener
        public void onCareerModeConfigChanged(final CareerModeConfig careerModeConfig) {
            super.onCareerModeConfigChanged(careerModeConfig);
            CareerModeMonitor.this.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor$4$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onCareerModeConfigChanged$0(careerModeConfig);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onCareerModeConfigChanged$0(CareerModeConfig careerModeConfig) {
            CareerModeMonitor.this.updateCareerModeConfig(careerModeConfig);
        }
    }

    public static boolean isSupportChargeLimit() {
        int chargeCapacityUpLimitSupport = SystemProperties.getInt("persist.vivo.charge_capacity_up_limit_support", 0);
        return chargeCapacityUpLimitSupport == 1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateUserCareerModeEnabled() {
        boolean curEnabled = Settings.Secure.getInt(this.mResolver, SETTINGS_KEY_CAREER_MODE_ENABLED, 0) != 0;
        logd("updateUserCareerModeEnabled, enabled:" + curEnabled);
        if (this.mUserFeatureEnabled == curEnabled) {
            return;
        }
        this.mUserFeatureEnabled = curEnabled;
        if (!curEnabled) {
            clearToastCache();
        }
        updateStateAndNotifyIfNeed("updateUserCareerModeEnabled");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateUserCareerModeNetAccEnabled() {
        boolean curEnabled = Settings.Secure.getInt(this.mResolver, SETTINGS_KEY_CAREER_MODE_NETWORK_ACC_ENABLED, 1) != 0;
        logd("updateUserCareerModeNetAccEnabled, enabled:" + curEnabled);
        if (this.mUserNetAccEnabled == curEnabled) {
            return;
        }
        this.mUserNetAccEnabled = curEnabled;
        if (!curEnabled) {
            clearToastCache();
        }
        updateStateAndNotifyIfNeed("updateUserCareerModeNetAccEnabled");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateCareerModeConfig(CareerModeConfig careerModeConfig) {
        logd("updateCareerModeConfig, careerModeConfig:" + careerModeConfig);
        this.mOnlineConfigEnabled = careerModeConfig.mFeatureEnabled;
        this.mOnlineConfigCareerApps.addAll(careerModeConfig.mUids);
        updateStateAndNotifyIfNeed("updateCareerModeConfig");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateStateAndNotifyIfNeed(String reason) {
        if (!this.mOnlineConfigEnabled || !this.mUserFeatureEnabled || !this.mUserNetAccEnabled || !this.mIsDefaultCellularNet) {
            if (!this.mAllAliveCareerApps.isEmpty()) {
                this.mAllAliveCareerApps.clear();
                final HashSet<Integer> notifyUids = new HashSet<>();
                logd("updateStateAndNotifyIfNeed, reason:" + reason + ", notifyUids:" + notifyUids + "(career mode disabled!)");
                this.mCareerModeCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor$$ExternalSyntheticLambda2
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        CareerModeMonitor.CareerModeCallback careerModeCallback = (CareerModeMonitor.CareerModeCallback) obj;
                        careerModeCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor$$ExternalSyntheticLambda0
                            @Override // java.lang.Runnable
                            public final void run() {
                                careerModeCallback.onCareerModeAppChanged(hashSet);
                            }
                        });
                    }
                });
                return;
            }
            return;
        }
        final HashSet<Integer> notifyUids2 = new HashSet<>(this.mOnlineConfigCareerApps);
        notifyUids2.retainAll(this.mAllAliveApps);
        if (Objects.equals(notifyUids2, this.mAllAliveCareerApps)) {
            return;
        }
        logd("updateStateAndNotifyIfNeed, reason:" + reason + ", notifyUids:" + notifyUids2);
        this.mAllAliveCareerApps.clear();
        this.mAllAliveCareerApps.addAll(notifyUids2);
        this.mCareerModeCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor$$ExternalSyntheticLambda3
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                CareerModeMonitor.CareerModeCallback careerModeCallback = (CareerModeMonitor.CareerModeCallback) obj;
                careerModeCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor$$ExternalSyntheticLambda4
                    @Override // java.lang.Runnable
                    public final void run() {
                        careerModeCallback.onCareerModeAppChanged(hashSet);
                    }
                });
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendToastBroadcastIfNeed(int uid) {
        if (!this.mOnlineConfigEnabled || !this.mUserFeatureEnabled || !this.mUserNetAccEnabled || !this.mIsDefaultCellularNet || checkToastInCache(uid)) {
            return;
        }
        addToastCache(uid);
        try {
            logd("sendToastBroadcastIfNeed, uid:" + uid);
            this.mContext.sendBroadcast(new Intent("com.networkspeed.toast"));
        } catch (Exception e) {
            loge("updateToastStateIfNeed uid:" + uid + ", error: " + e);
        }
    }

    private void addToastCache(int uid) {
        try {
            Set<String> toastCache = this.mPreferences.getStringSet(SP_KEY_TOAST_CACHE, null);
            if (toastCache == null) {
                toastCache = new HashSet();
            }
            toastCache.add(String.valueOf(uid));
            this.mEditor.putStringSet(SP_KEY_TOAST_CACHE, toastCache);
            this.mEditor.commit();
        } catch (Throwable e) {
            loge("addToastCache uid:" + uid + ", error: " + e);
        }
    }

    private boolean checkToastInCache(int uid) {
        try {
            Set<String> toastCache = this.mPreferences.getStringSet(SP_KEY_TOAST_CACHE, null);
            if (toastCache == null) {
                return false;
            }
            return toastCache.contains(String.valueOf(uid));
        } catch (Throwable e) {
            loge("checkToastInCache uid:" + uid + ", error: " + e);
            return false;
        }
    }

    private void clearToastCache() {
        try {
            this.mEditor.remove(SP_KEY_TOAST_CACHE);
            this.mEditor.commit();
        } catch (Throwable e) {
            loge("clearToastCache error: " + e);
        }
    }

    private void initSharedPreferences() {
        try {
            File prefsFile = new File(Environment.getDataSystemDeDirectory(0), PREFERENCES_FILE);
            this.mPreferences = this.mContext.createDeviceProtectedStorageContext().getSharedPreferences(prefsFile, 0);
            this.mEditor = this.mPreferences.edit();
        } catch (Throwable e) {
            loge("initSharedPreferences error: " + e);
        }
    }

    private boolean isRunningOnCareerModeThread() {
        return getLooper().getThread() == Thread.currentThread();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: registerProcessCallbackInternal, reason: merged with bridge method [inline-methods] */
    public void lambda$registerProcessCallback$5(final CareerModeCallback callback) {
        this.mCareerModeCallbacks.add(callback);
        final HashSet<Integer> notifyUids = new HashSet<>(this.mAllAliveCareerApps);
        callback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                callback.onCareerModeAppChanged(notifyUids);
            }
        });
    }

    public void registerProcessCallback(final CareerModeCallback callback) {
        if (isRunningOnCareerModeThread()) {
            lambda$registerProcessCallback$5(callback);
        } else {
            post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor$$ExternalSyntheticLambda7
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerProcessCallback$5(callback);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: unregisterProcessCallbackInternal, reason: merged with bridge method [inline-methods] */
    public void lambda$unregisterProcessCallback$6(CareerModeCallback callback) {
        this.mCareerModeCallbacks.remove(callback);
    }

    public void unregisterProcessCallback(final CareerModeCallback callback) {
        if (isRunningOnCareerModeThread()) {
            lambda$unregisterProcessCallback$6(callback);
        } else {
            post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$unregisterProcessCallback$6(callback);
                }
            });
        }
    }

    public static class CareerModeCallback extends BaseCallbackWithExecutor {
        public CareerModeCallback(Executor executor) {
            super(executor);
        }

        public void onCareerModeAppChanged(Set<Integer> uids) {
        }
    }

    private static void logd(String s) {
        VneLog.d(TAG, s);
    }

    private static void logw(String s) {
        VneLog.w(TAG, s);
    }

    private static void loge(String s) {
        VneLog.e(TAG, s);
    }
}
