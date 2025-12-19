package com.vivo.services.rms.display;

import android.app.IApplicationThread;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.hardware.devicestate.DeviceState;
import android.hardware.devicestate.DeviceStateManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.Trace;
import android.text.TextUtils;
import android.util.ArraySet;
import android.util.FtDeviceInfo;
import android.util.SparseArray;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/* loaded from: classes.dex */
public class PromotionSettings {
    private static final int BINDER_CODE_SET_CONFIGS = 202308;
    private static final int FLIP_DEFAULT_DISPLAY = 0;
    private static final int FLIP_SECONDARY_DISPLAY = 1;
    private static final boolean IS_FLIP_OR_FOLD_DEVICE;
    private static final String KEY_DISABLED = "key_disabled";
    private static final String KEY_HAS_PROMOTION_DISABLED_LIST = "key_has_promotion_disabled_list";
    private static final String KEY_MODE120_PROMOTION_DISABLED_LIST = "key_mode120_promotion_disabled_list";
    private static final String KEY_PROMOTION = "key_promotion";
    private static final String KEY_SETTINGS = "key_settings";
    private static final String KEY_USER_ACTIVE_DISPLAY = "key_user_active_display";
    private static final String KEY_USER_SETTING_MODE = "key_user_setting_mode";
    private static final String KEY_VERSION = "key_version";
    private static final String KEY_XML_SETTINGS = "key_xml_settings";
    private static DeviceStateManager.DeviceStateCallback mCallback;
    private static DeviceStateManager sDeviceStateManager;
    public static int sFoldDisplayId;
    private static final Object LOCK = new Object();
    private static int sVersion = -1;
    private static final ArrayList<Bundle> COMMON_SETTINGS = new ArrayList<>();
    private static final HashMap<String, HashMap<String, ArrayList<Bundle>>> PROMOTION_SETTINGS = new HashMap<>();
    private static final ArraySet<String> PROMOTION_DISABLED_SET = new ArraySet<>();

    static {
        IS_FLIP_OR_FOLD_DEVICE = "foldable".equals(FtDeviceInfo.getDeviceType()) || "flip".equals(FtDeviceInfo.getDeviceType());
        sFoldDisplayId = 0;
        mCallback = new DeviceStateManager.DeviceStateCallback() { // from class: com.vivo.services.rms.display.PromotionSettings.1
            public void onStateChanged(int state) {
                int folddisplayId = PromotionSettings.sFoldDisplayId;
                if (state == 1 || state == 100) {
                    folddisplayId = 0;
                } else if (state == 0 || (state >= 101 && state <= 106)) {
                    folddisplayId = 1;
                }
                if (PromotionSettings.sFoldDisplayId != folddisplayId) {
                    PromotionSettings.sFoldDisplayId = folddisplayId;
                    PromotionSettings.dispatchAppSettings();
                }
            }

            public void onDeviceStateChanged(DeviceState deviceState) {
                if (deviceState != null) {
                    onStateChanged(deviceState.getIdentifier());
                }
            }
        };
    }

    public static void initialize(Context context, Looper looper) {
        Handler handler = new Handler(looper);
        if (sDeviceStateManager == null && IS_FLIP_OR_FOLD_DEVICE) {
            sDeviceStateManager = (DeviceStateManager) context.getSystemService(DeviceStateManager.class);
            sDeviceStateManager.registerCallback(new HandlerExecutor(handler), mCallback);
        }
    }

    public static void setConfigs(Bundle bundle) {
        if (!GlobalConfigs.isPromotionSupported()) {
            return;
        }
        boolean dispatch = false | updateDisabledList(bundle);
        if (dispatch | updateItemSettings(bundle)) {
            dispatchAppSettings();
        }
    }

    private static boolean updateDisabledList(Bundle bundle) {
        boolean hasDisabledList = bundle.getBoolean(KEY_HAS_PROMOTION_DISABLED_LIST, false);
        if (!hasDisabledList) {
            return false;
        }
        ArraySet<String> disabledSet = new ArraySet<>(bundle.getStringArrayList(KEY_MODE120_PROMOTION_DISABLED_LIST));
        if (PROMOTION_DISABLED_SET.equals(disabledSet)) {
            return false;
        }
        PROMOTION_DISABLED_SET.clear();
        PROMOTION_DISABLED_SET.addAll((ArraySet<? extends String>) disabledSet);
        return true;
    }

    private static boolean updateItemSettings(Bundle bundle) {
        int version;
        final Bundle settings = bundle.getBundle(KEY_XML_SETTINGS);
        if (settings == null || settings.isEmpty() || sVersion >= (version = bundle.getInt("key_version", sVersion))) {
            return false;
        }
        sVersion = version;
        synchronized (LOCK) {
            PROMOTION_SETTINGS.clear();
            COMMON_SETTINGS.clear();
            final TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter('|');
            settings.keySet().forEach(new Consumer() { // from class: com.vivo.services.rms.display.PromotionSettings$$ExternalSyntheticLambda2
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    PromotionSettings.lambda$updateItemSettings$1(settings, splitter, (String) obj);
                }
            });
        }
        return true;
    }

    static /* synthetic */ void lambda$updateItemSettings$1(Bundle settings, TextUtils.SimpleStringSplitter splitter, String titles) {
        final ArrayList<Bundle> listSettings;
        if (TextUtils.isEmpty(titles) || (listSettings = settings.getParcelableArrayList(titles, Bundle.class)) == null || listSettings.isEmpty()) {
            return;
        }
        splitter.setString(titles);
        splitter.forEach(new Consumer() { // from class: com.vivo.services.rms.display.PromotionSettings$$ExternalSyntheticLambda0
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                PromotionSettings.addSettingItemLocked(((String) obj).trim(), listSettings);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void addSettingItemLocked(String title, ArrayList<Bundle> settings) {
        if (TextUtils.isEmpty(title)) {
            return;
        }
        ArrayList<Bundle> list = null;
        if (title.equals("*")) {
            list = COMMON_SETTINGS;
        } else {
            String packageName = null;
            int index = title.indexOf("/");
            if (index != -1) {
                if (index > 0 && index < title.length()) {
                    packageName = title.substring(0, index);
                }
            } else {
                packageName = title;
            }
            if (packageName != null) {
                String packageName2 = packageName.trim();
                HashMap<String, ArrayList<Bundle>> container = PROMOTION_SETTINGS.get(packageName2);
                if (container == null) {
                    container = new HashMap<>();
                    PROMOTION_SETTINGS.put(packageName2, container);
                }
                ArrayList<Bundle> list2 = container.get(title);
                list = list2;
                if (list == null) {
                    list = new ArrayList<>();
                    container.put(title, list);
                }
            }
        }
        if (list != null) {
            list.addAll(settings);
        }
    }

    public static void initAppCoreSettings(ProcessInfo pi, Bundle coreSettings, ApplicationInfo info) {
        if (!GlobalConfigs.isPromotionSupported() || coreSettings == null || info == null || info.packageName == null) {
            return;
        }
        Bundle bundle = getAppSetting(pi, info.packageName);
        if (!bundle.isEmpty()) {
            coreSettings.putBundle(KEY_PROMOTION, bundle);
        }
    }

    private static Bundle getAppSetting(ProcessInfo pi, String packageName) {
        Bundle config = new Bundle();
        synchronized (LOCK) {
            if (pi.mPromotionVersion < sVersion) {
                final Bundle settings = new Bundle();
                HashMap<String, ArrayList<Bundle>> pkgSettings = getSettingByPkgLocked(packageName);
                if (pkgSettings != null) {
                    Objects.requireNonNull(settings);
                    pkgSettings.forEach(new BiConsumer() { // from class: com.vivo.services.rms.display.PromotionSettings$$ExternalSyntheticLambda1
                        @Override // java.util.function.BiConsumer
                        public final void accept(Object obj, Object obj2) {
                            settings.putParcelableArrayList((String) obj, (ArrayList) obj2);
                        }
                    });
                }
                if (!COMMON_SETTINGS.isEmpty()) {
                    settings.putParcelableArrayList("*", COMMON_SETTINGS);
                }
                pi.mPromotionVersion = sVersion;
                config.putInt("key_version", sVersion);
                config.putBundle(KEY_SETTINGS, settings);
            }
            int mode = GlobalConfigs.getUserSettingRefreshRateMode();
            if (pi.mPromotionMode != mode) {
                pi.mPromotionMode = mode;
                config.putInt(KEY_USER_SETTING_MODE, mode);
            }
            if (pi.mPromotionDisplay != sFoldDisplayId) {
                pi.mPromotionDisplay = sFoldDisplayId;
                config.putInt(KEY_USER_ACTIVE_DISPLAY, sFoldDisplayId);
            }
            boolean disabled = (mode == 120 && PROMOTION_DISABLED_SET.contains(packageName)) || !GlobalConfigs.isPromotionEnabled(pi.mPromotionDisplay);
            if (pi.mPromotionDisabled != disabled) {
                pi.mPromotionDisabled = disabled;
                config.putBoolean(KEY_DISABLED, disabled);
            }
        }
        return config;
    }

    private static HashMap<String, ArrayList<Bundle>> getSettingByPkgLocked(String pkgName) {
        HashMap<String, ArrayList<Bundle>> pkgSettings = PROMOTION_SETTINGS.get(pkgName);
        if (pkgSettings != null) {
            return pkgSettings;
        }
        for (Map.Entry<String, HashMap<String, ArrayList<Bundle>>> entry : PROMOTION_SETTINGS.entrySet()) {
            if (pkgName.startsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void dispatchAppSettings() {
        if (!GlobalConfigs.isPromotionSupported()) {
            return;
        }
        AppManager appManager = AppManager.getInstance();
        synchronized (appManager) {
            Trace.traceBegin(8L, "dispatchAppPromotionSettings");
            SparseArray<ProcessInfo> processes = appManager.getProcsLocked();
            for (int index = 0; index < processes.size(); index++) {
                ProcessInfo process = processes.valueAt(index);
                String packageName = process.mPkgName;
                if (!TextUtils.isEmpty(packageName)) {
                    Bundle setting = getAppSetting(process, packageName);
                    try {
                        if (!setting.isEmpty()) {
                            sendSettingsToProcess(process, setting);
                        }
                    } catch (RemoteException e) {
                    }
                }
            }
            Trace.traceEnd(8L);
        }
    }

    public static void onUserSettingsModeChanged() {
        dispatchAppSettings();
    }

    public static void onPromotionStateChanged() {
        dispatchAppSettings();
    }

    private static boolean sendSettingsToProcess(ProcessInfo pi, Bundle settings) throws RemoteException {
        IApplicationThread thread = pi.mParent.mThread;
        IBinder remote = null;
        if (thread != null) {
            remote = thread.asBinder();
        }
        if (remote != null) {
            Parcel data = Parcel.obtain();
            try {
                data.writeBundle(settings);
                remote.transact(BINDER_CODE_SET_CONFIGS, data, null, 1);
            } finally {
                data.recycle();
            }
        }
        return true;
    }

    public static void dump(final PrintWriter pw, String[] args) {
        if (args.length > 0 && "--version".equals(args[0])) {
            pw.println(sVersion);
            return;
        }
        synchronized (LOCK) {
            pw.println("PromotionSettings:");
            PROMOTION_SETTINGS.forEach(new BiConsumer() { // from class: com.vivo.services.rms.display.PromotionSettings$$ExternalSyntheticLambda4
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    PromotionSettings.lambda$dump$4(pw, (String) obj, (HashMap) obj2);
                }
            });
            if (!COMMON_SETTINGS.isEmpty()) {
                pw.println("  #common");
                COMMON_SETTINGS.forEach(new Consumer() { // from class: com.vivo.services.rms.display.PromotionSettings$$ExternalSyntheticLambda5
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        PromotionSettings.lambda$dump$5(pw, (Bundle) obj);
                    }
                });
            }
            if (!PROMOTION_DISABLED_SET.isEmpty()) {
                pw.print("#Disabled list=");
                pw.println(PROMOTION_DISABLED_SET.toString());
            }
            if (IS_FLIP_OR_FOLD_DEVICE) {
                pw.println("  FoldDisplayId:" + sFoldDisplayId);
            }
            pw.println("  Version:" + sVersion);
            pw.println();
        }
    }

    static /* synthetic */ void lambda$dump$4(final PrintWriter pw, String title, HashMap settings) {
        pw.println("  #" + title);
        settings.forEach(new BiConsumer() { // from class: com.vivo.services.rms.display.PromotionSettings$$ExternalSyntheticLambda3
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                PromotionSettings.lambda$dump$3(pw, (String) obj, (ArrayList) obj2);
            }
        });
    }

    static /* synthetic */ void lambda$dump$3(final PrintWriter pw, String key, ArrayList list) {
        pw.println("    " + key);
        list.forEach(new Consumer() { // from class: com.vivo.services.rms.display.PromotionSettings$$ExternalSyntheticLambda6
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                PromotionSettings.lambda$dump$2(pw, (Bundle) obj);
            }
        });
    }

    static /* synthetic */ void lambda$dump$2(PrintWriter pw, Bundle bundle) {
        if (!bundle.isEmpty()) {
            pw.println("      " + bundle);
        }
    }

    static /* synthetic */ void lambda$dump$5(PrintWriter pw, Bundle bundle) {
        if (!bundle.isEmpty()) {
            pw.println("    " + bundle);
        }
    }
}
