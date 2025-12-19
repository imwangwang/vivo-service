package com.vivo.services.game.sr;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArraySet;
import android.util.FtFeature;
import com.android.internal.util.ArrayUtils;
import com.android.server.display.color.displayenhance.DisplayEnhanceNovaUsecaseController;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.vivo.common.VivoCloudData;
import com.vivo.services.autorecover.HomeKeyTracker;
import com.vivo.services.game.CommonConfig;
import com.vivo.services.game.GameManagerService;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class VSRController {
    private static final String ENABLE_GAME_VSR = "sys.game.vsr.enable";
    private static final String ENABLE_GAME_VSR_POST_PROCESSING = "sys.game.vsr.pp.enable";
    private static final String FEATURE_LDSR = "vivo.hardware.game.aisr";
    private static final String FEATURE_PAD_VSR = "vivo.hardware.game.padvsr";
    private static final String FEATURE_SW_VSR = "vivo.hardware.game.vsr";
    private static final int GAME_LDSR_TYPE = 9;
    private static final String GAME_VSR_SWITCH = "sys.game.vsr.vsr_output_format";
    private static final String KEY_ERROR_CODE = "errorCode";
    private static final String KEY_MSG = "msg";
    private static final String KEY_PKG_NAME = "pkgName";
    private static final String KEY_TYPE = "type";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_VSR_ALL_WHITELIST_APPS = "vsr_all_whitelist_apps";
    private static final String KEY_VSR_GLES_WHITELIST_APPS = "vsr_gles_whitelist_apps";
    private static final String KEY_VSR_POST_PROCESSING_WHITELIST_APPS = "vsr_pp_whitelist_apps";
    public static final boolean SUPPORT_LDSR;
    public static final boolean SUPPORT_PAD_VSR;
    public static final boolean SUPPORT_SW_VSR;
    private static final String TAG = "VSRController";
    public static final int TYPE_VSR = 1;
    public static final int TYPE_VSR_POST_PROCESSING = 2;
    public static final String VIVO_SR_STATUS = "vivo_sr_status";
    private static final String VSR_TEXTURE_PATH = "/system/res/game/textureMapData/";
    private static final String VSR_VALUE_FROM_GAMECUBE = "vsr_value_from_gamecube";
    private final Context mContext;
    private DisplayEnhanceNovaUsecaseController mDisplayEnhanceController;
    private final H mH;
    private final GameManagerService mService;
    private final VSRValueFromGameCubeObserver mVSRValueFromGameCubeObserver;
    private final VivoCloudData mVivoCloudData;
    private static final int[] ENABLE_VALUES = {1};
    private static final int[] DISABLE_VALUES = {0};
    public static final boolean SUPPORT_VSR = VSRPackageConfig.supportVSR();
    public static final boolean SUPPORT_VSR_POST_PROCESSING = VSRPackageConfig.supportVSRPostProcessing();
    private final ArraySet<String> mVSRWhitelistApp = new ArraySet<>();
    private final ArraySet<String> mVSRFailedApp = new ArraySet<>();
    private int mVSRRunning = 0;
    private final ArraySet<String> mVSRPostProcessingWhitelistApp = new ArraySet<>();
    private int mVSRPostProcessingRunning = 0;
    private String mCurVSRPackage = null;
    private int mCurVSRUserId = -1;

    static {
        boolean z;
        boolean z2 = true;
        if (FtFeature.isFeatureSupport(FEATURE_PAD_VSR) && (SUPPORT_VSR || SUPPORT_VSR_POST_PROCESSING)) {
            z = true;
        } else {
            z = false;
        }
        SUPPORT_PAD_VSR = z;
        if (!FtFeature.isFeatureSupport(FEATURE_SW_VSR) || (!SUPPORT_VSR && !SUPPORT_VSR_POST_PROCESSING)) {
            z2 = false;
        }
        SUPPORT_SW_VSR = z2;
        SUPPORT_LDSR = FtFeature.isFeatureSupport(FEATURE_LDSR);
        enableOrDisableGameVSR(SUPPORT_VSR);
        enableOrDisableGameVSRPostProcessing(SUPPORT_VSR_POST_PROCESSING);
    }

    public VSRController(GameManagerService service, Context context, Looper looper) {
        this.mService = service;
        this.mContext = context;
        this.mH = new H(looper);
        this.mVivoCloudData = VivoCloudData.getInstance(this.mContext);
        this.mVSRValueFromGameCubeObserver = new VSRValueFromGameCubeObserver(this.mH);
    }

    public void systemReady() {
        if (SUPPORT_PAD_VSR || SUPPORT_SW_VSR) {
            resetVSRValueFromGameCube();
            registerVSRValueFromGameCubeObserver();
        }
        VSRPackageConfig.systemReady(this.mContext);
    }

    private void registerVSRValueFromGameCubeObserver() {
        ContentResolver cr = this.mContext.getContentResolver();
        if (cr != null) {
            cr.registerContentObserver(Settings.Global.getUriFor(VSR_VALUE_FROM_GAMECUBE), false, this.mVSRValueFromGameCubeObserver);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVSRValueFromGameCube() {
        ContentResolver cr = this.mContext.getContentResolver();
        if (cr != null) {
            int valueFromGameCube = Settings.Global.getInt(cr, VSR_VALUE_FROM_GAMECUBE, 0);
            VSlog.i(TAG, "updateVSRValueFromGameCube: valueFromGameCube=" + valueFromGameCube);
            updateGameVSRState(9, new int[]{valueFromGameCube}, 1, false);
        }
    }

    private void resetVSRValueFromGameCube() {
        ContentResolver cr = this.mContext.getContentResolver();
        if (cr != null) {
            Settings.Global.putInt(cr, VSR_VALUE_FROM_GAMECUBE, 0);
        }
    }

    private static void enableOrDisableGameVSR(boolean enable) {
        try {
            SystemProperties.set(ENABLE_GAME_VSR, enable ? "1" : "0");
        } catch (Exception e) {
        }
    }

    private static void enableOrDisableGameVSRPostProcessing(boolean enable) {
        try {
            SystemProperties.set(ENABLE_GAME_VSR_POST_PROCESSING, enable ? "1" : "0");
        } catch (Exception e) {
        }
    }

    public void updateVSRWhitelistApp(Collection<String> c) {
        synchronized (this.mVSRWhitelistApp) {
            this.mVSRWhitelistApp.clear();
            if (c != null) {
                this.mVSRWhitelistApp.addAll(c);
            }
        }
        writeVSRWhitelistAppsToSettings(1, c);
    }

    public boolean isVSRWhitelistApp(String pkgName) {
        boolean zContains;
        if (TextUtils.isEmpty(pkgName)) {
            return false;
        }
        synchronized (this.mVSRWhitelistApp) {
            zContains = this.mVSRWhitelistApp.contains(pkgName);
        }
        return zContains;
    }

    private boolean addVSRFailedApp(String pkgName, int userId) {
        boolean zAdd;
        if (!check(pkgName, userId)) {
            return false;
        }
        synchronized (this.mVSRFailedApp) {
            zAdd = this.mVSRFailedApp.add(createKey(pkgName, userId));
        }
        return zAdd;
    }

    private boolean removeVSRFailedApp(String pkgName, int userId) {
        boolean zRemove;
        if (!check(pkgName, userId)) {
            return false;
        }
        synchronized (this.mVSRFailedApp) {
            zRemove = this.mVSRFailedApp.remove(createKey(pkgName, userId));
        }
        return zRemove;
    }

    private boolean isVSRFailedApp(String pkgName, int userId) {
        boolean zContains;
        if (!check(pkgName, userId)) {
            return false;
        }
        synchronized (this.mVSRFailedApp) {
            zContains = this.mVSRFailedApp.contains(createKey(pkgName, userId));
        }
        return zContains;
    }

    public void updateVSRPostProcessingWhitelistApp(Collection<String> c) {
        synchronized (this.mVSRPostProcessingWhitelistApp) {
            this.mVSRPostProcessingWhitelistApp.clear();
            if (c != null) {
                this.mVSRPostProcessingWhitelistApp.addAll(c);
            }
        }
        writeVSRWhitelistAppsToSettings(2, c);
    }

    public boolean isVSRPostProcessingWhitelistApp(String pkgName) {
        boolean zContains;
        if (TextUtils.isEmpty(pkgName)) {
            return false;
        }
        synchronized (this.mVSRPostProcessingWhitelistApp) {
            zContains = this.mVSRPostProcessingWhitelistApp.contains(pkgName);
        }
        return zContains;
    }

    private void writeVSRWhitelistAppsToSettings(int type, Collection<String> c) {
        if (c == null) {
            c = new ArrayList();
        }
        String key = type == 1 ? KEY_VSR_GLES_WHITELIST_APPS : KEY_VSR_POST_PROCESSING_WHITELIST_APPS;
        try {
            Settings.Global.putString(this.mContext.getContentResolver(), key, String.join(";", c));
        } catch (Exception ex) {
            VSlog.e(TAG, "writeVSRWhitelistAppsToSettings: msg=" + ex.getMessage());
        }
        writeVSRAllWhitelistAppsToSettings();
    }

    private void writeVSRAllWhitelistAppsToSettings() {
        Collection<String> c = new HashSet<>();
        String[] keys = {KEY_VSR_GLES_WHITELIST_APPS, KEY_VSR_POST_PROCESSING_WHITELIST_APPS};
        for (String key : keys) {
            String value = Settings.Global.getString(this.mContext.getContentResolver(), key);
            if (!TextUtils.isEmpty(value)) {
                String[] apps = value.split(";");
                if (!ArrayUtils.isEmpty(apps)) {
                    c.addAll(ArrayUtils.toList(apps));
                }
            }
        }
        Settings.Global.putString(this.mContext.getContentResolver(), KEY_VSR_ALL_WHITELIST_APPS, String.join(";", c));
    }

    public void resetAllKindsOfVSRWhitelistAppsSettings() {
        String[] keys = {KEY_VSR_GLES_WHITELIST_APPS, KEY_VSR_POST_PROCESSING_WHITELIST_APPS, KEY_VSR_ALL_WHITELIST_APPS};
        for (String key : keys) {
            Settings.Global.putString(this.mContext.getContentResolver(), key, null);
        }
    }

    public static boolean check(String pkgName, int userId) {
        return !TextUtils.isEmpty(pkgName) && userId >= 0;
    }

    private static String createKey(String pkgName, int userId) {
        return String.format(Locale.US, "%s,%d", pkgName, Integer.valueOf(userId));
    }

    public boolean updateGameVSRState(int type, int[] values, int count, boolean fromDisplayEnhance) {
        if (!check(type, values, count)) {
            return false;
        }
        int value = values[0];
        if (values[0] == 2) {
            values[0] = 1;
        }
        boolean enable = value > 0;
        String topFullScreenApp = this.mService.mTopFullScreenApp;
        int topFullscreenAppUserId = this.mService.mTopFullscreenAppUserId;
        if (enable) {
            if (SUPPORT_VSR && isVSRWhitelistApp(topFullScreenApp)) {
                if (isVSRFailedApp(topFullScreenApp, topFullscreenAppUserId)) {
                    return false;
                }
                if (this.mVSRRunning != value) {
                    this.mVSRRunning = value;
                    enableGameVSR(true, 1, value);
                }
                VSlog.i(TAG, String.format("updateGameVSRState: topApp=[%s, %d], VSR enabled[%d].", topFullScreenApp, Integer.valueOf(topFullscreenAppUserId), Integer.valueOf(value)));
                return true;
            }
            if (SUPPORT_VSR_POST_PROCESSING && isVSRPostProcessingWhitelistApp(topFullScreenApp)) {
                if (this.mVSRPostProcessingRunning != value) {
                    this.mVSRPostProcessingRunning = value;
                    enableGameVSR(true, 2, value);
                }
                VSlog.i(TAG, String.format("updateGameVSRState: topApp=[%s, %d], VSR Post-Processing enabled.", topFullScreenApp, Integer.valueOf(topFullscreenAppUserId)));
                return true;
            }
        } else {
            if (this.mVSRRunning != 0) {
                this.mVSRRunning = 0;
                enableGameVSR(false, 1, 0);
                VSlog.i(TAG, String.format("updateGameVSRState: topApp=[%s, %d], VSR disabled.", topFullScreenApp, Integer.valueOf(topFullscreenAppUserId)));
                return !fromDisplayEnhance;
            }
            if (this.mVSRPostProcessingRunning != 0) {
                this.mVSRPostProcessingRunning = 0;
                enableGameVSR(false, 2, 0);
                VSlog.i(TAG, String.format("updateGameVSRState: topApp=[%s, %d], VSR Post-Processing disabled.", topFullScreenApp, Integer.valueOf(topFullscreenAppUserId)));
                return !fromDisplayEnhance;
            }
        }
        return false;
    }

    private static boolean check(int type, int[] values, int count) {
        return (SUPPORT_VSR || SUPPORT_VSR_POST_PROCESSING) && type == 9 && values != null && values.length > 0 && values[0] >= 0;
    }

    private static String typeToString(int type) {
        switch (type) {
            case 1:
                return "VSR";
            case 2:
                return "VSR_POST_PROCESSING";
            default:
                return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
        }
    }

    private int getEnabledValue(int type, int valueFromGameCube, String pkgName) {
        boolean useMonsterPlusMode = GameManagerService.SUPPORT_MONSTER_PLUS_MODE_COMBINE && this.mService.mMonsterPlusMode;
        boolean isPromoteFrameRate = this.mService.getCurrentMEMCPolicy() == 1;
        return VSRPackageConfig.getEnabledValue(type, valueFromGameCube, pkgName, useMonsterPlusMode, isPromoteFrameRate);
    }

    private void enableGameVSR(boolean enabled, int type, int value) {
        VSlog.i(TAG, "enableGameVSR: enabled=" + enabled + ", type=" + typeToString(type));
        if (enabled) {
            this.mCurVSRPackage = this.mService.mTopFullScreenApp;
            this.mCurVSRUserId = this.mService.mTopFullscreenAppUserId;
        }
        int enabledValue = getEnabledValue(type, value, this.mCurVSRPackage);
        this.mService.dispatchVSREnabled(this.mCurVSRPackage, this.mCurVSRUserId, -1, enabledValue, type);
        if (!enabled) {
            this.mCurVSRPackage = null;
            this.mCurVSRUserId = -1;
        }
        if (type == 1) {
            try {
                SystemProperties.set(GAME_VSR_SWITCH, String.valueOf(enabledValue));
                Settings.System.putIntForUser(this.mContext.getContentResolver(), "vivo_sr_status", enabled ? 2 : 0, -2);
            } catch (Exception e) {
            }
            this.mService.updateVSREnabled();
        }
    }

    public void dispatchVSREnabledIfNeeded(String packageName, int userId, int pid) {
        if (this.mVSRRunning <= 0 && this.mVSRPostProcessingRunning <= 0) {
            return;
        }
        String curVSRPackage = this.mCurVSRPackage;
        int curVSRUserId = this.mCurVSRUserId;
        if (!check(curVSRPackage, curVSRUserId) || TextUtils.isEmpty(packageName) || !packageName.equals(curVSRPackage) || userId != curVSRUserId) {
            return;
        }
        int type = this.mVSRRunning > 0 ? 1 : 2;
        int value = this.mVSRRunning > 0 ? this.mVSRRunning : this.mVSRPostProcessingRunning;
        int enabledValue = getEnabledValue(type, value, curVSRPackage);
        this.mService.dispatchVSREnabled(curVSRPackage, curVSRUserId, pid, enabledValue, type);
    }

    public void onMonsterPlusModeChanged(boolean monsterPlusMode) {
        if (SUPPORT_VSR) {
            dispatchVSREnabledForStateChanged();
        }
    }

    private void dispatchVSREnabledForStateChanged() {
        if (this.mVSRRunning <= 0) {
            return;
        }
        String curVSRPackage = this.mCurVSRPackage;
        int curVSRUserId = this.mCurVSRUserId;
        if (!check(curVSRPackage, curVSRUserId) || !isVSRWhitelistApp(curVSRPackage)) {
            return;
        }
        int enabledValue = getEnabledValue(1, this.mVSRRunning, curVSRPackage);
        this.mService.dispatchVSREnabled(curVSRPackage, curVSRUserId, -1, enabledValue, 1);
        try {
            SystemProperties.set(GAME_VSR_SWITCH, String.valueOf(enabledValue));
        } catch (Exception e) {
        }
    }

    public void onCurrentMEMCPolicyChanged() {
        if (SUPPORT_VSR) {
            dispatchVSREnabledForStateChanged();
        }
    }

    public int getVSRRunning() {
        return this.mVSRRunning;
    }

    public void notifyResult(String pkgName, int userId, int errorCode, String msg, int type) {
        Message m = Message.obtain(this.mH, 0);
        Bundle data = new Bundle();
        data.putString("pkgName", pkgName);
        data.putInt(KEY_USER_ID, userId);
        data.putInt(KEY_ERROR_CODE, errorCode);
        data.putString(KEY_MSG, msg);
        data.putInt("type", type);
        m.setData(data);
        m.sendToTarget();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleResult(Bundle data) throws JSONException {
        String pkgName = data.getString("pkgName");
        int userId = data.getInt(KEY_USER_ID);
        int errorCode = data.getInt(KEY_ERROR_CODE);
        String msg = data.getString(KEY_MSG);
        int type = data.getInt("type");
        switch (errorCode) {
            case -1:
                handleGameVSRFailed(pkgName, userId);
                reportErrorCode(pkgName, userId, errorCode, msg, type);
                break;
            case 0:
                removeVSRFailedApp(pkgName, userId);
                break;
        }
    }

    private void handleGameVSRFailed(String pkgName, int userId) {
        VSlog.e(TAG, "handleGameVSRFailed: pkgName=" + pkgName + ", userId=" + userId);
        addVSRFailedApp(pkgName, userId);
        if (updateGameVSRState(9, DISABLE_VALUES, 1, false) && SUPPORT_LDSR) {
            notifyGameVSRFailed(9, ENABLE_VALUES, 1);
        }
    }

    private void notifyGameVSRFailed(int type, int[] values, int count) {
        if (this.mDisplayEnhanceController == null) {
            this.mDisplayEnhanceController = DisplayEnhanceNovaUsecaseController.getInstance();
        }
        if (this.mDisplayEnhanceController != null) {
            this.mDisplayEnhanceController.onGameVSRFailed(type, values, count);
        }
    }

    public void reportErrorCode(String pkgName, int userId, int errorCode, String msg, int type) throws JSONException {
        if (errorCode == 0) {
            return;
        }
        try {
            ArrayList<String> data = new ArrayList<>();
            JSONObject dt = new JSONObject();
            dt.put("extype", errorCode);
            dt.put("osysversion", CommonConfig.SOFTWARE_VERSION);
            dt.put("otime", System.currentTimeMillis());
            dt.put("times", 1);
            dt.put("cdsflag", 1);
            dt.put("ErrorCode", errorCode);
            dt.put("ErrorMessage", msg);
            dt.put("GameVSRType", type);
            data.add(VivoCloudData.initOneData("00110|012", dt));
            if (this.mVivoCloudData != null) {
                this.mVivoCloudData.sendData(300, data);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "reportErrorCode, msg=" + e.getMessage());
        }
    }

    public void onProcessDied(int pid, int uid, String packageName, String processName) {
        if (SUPPORT_VSR) {
            removeVSRFailedApp(processName, UserHandle.getUserId(uid));
        }
    }

    public long queryHighLevelMipmapBinaryDataSize(String fileName, String pkgName) {
        if (TextUtils.isEmpty(fileName)) {
            return -1L;
        }
        String path = VSR_TEXTURE_PATH + fileName;
        File file = new File(path);
        if (checkCanonicalPath(file, VSR_TEXTURE_PATH) && file.exists()) {
            return file.length();
        }
        return -1L;
    }

    public byte[] queryHighLevelMipmapBinaryData(String fileName, int offset, int length, String pkgName) throws IOException {
        if (TextUtils.isEmpty(fileName)) {
            return null;
        }
        String path = VSR_TEXTURE_PATH + fileName;
        File file = new File(path);
        if (!checkCanonicalPath(file, VSR_TEXTURE_PATH) || !file.exists() || offset < 0 || length <= 0 || offset + length > file.length()) {
            return null;
        }
        RandomAccessFile raf = null;
        byte[] data = new byte[length];
        try {
            try {
                raf = new RandomAccessFile(file, "r");
                raf.seek(offset);
                raf.read(data);
                try {
                    raf.close();
                } catch (Exception e) {
                    VSlog.e(TAG, "queryHighLevelMipmapBinaryData: msg=" + e.getMessage());
                }
                return data;
            } catch (Exception e2) {
                VSlog.e(TAG, "queryHighLevelMipmapBinaryData: msg=" + e2.getMessage());
                if (raf != null) {
                    try {
                        raf.close();
                    } catch (Exception e3) {
                        VSlog.e(TAG, "queryHighLevelMipmapBinaryData: msg=" + e3.getMessage());
                    }
                }
                return null;
            }
        } catch (Throwable th) {
            if (raf != null) {
                try {
                    raf.close();
                } catch (Exception e4) {
                    VSlog.e(TAG, "queryHighLevelMipmapBinaryData: msg=" + e4.getMessage());
                }
            }
            throw th;
        }
    }

    private static boolean checkCanonicalPath(File file, String targetCanonicalPath) throws IOException {
        if (file == null || TextUtils.isEmpty(targetCanonicalPath)) {
            return false;
        }
        String canonicalPath = null;
        try {
            canonicalPath = file.getCanonicalPath();
        } catch (Exception ex) {
            VSlog.e(TAG, "getCanonicalPath: msg=" + ex.getMessage());
        }
        if (TextUtils.isEmpty(canonicalPath)) {
            return false;
        }
        return canonicalPath.startsWith(targetCanonicalPath);
    }

    public void dump(PrintWriter pw, String[] args) {
        pw.println("SUPER RESOLUTION (dumpsys game_manager sr)");
        pw.println();
        if (args.length == 0) {
            dumpInfo(pw, args);
            return;
        }
        String cmd = args[0];
        if (VivoMultiLandsConstants.CLIENT_ENABLE.equals(cmd)) {
            if (args.length < 2) {
                pw.println("Missing params!");
                return;
            }
            int value = -1;
            try {
                value = Integer.parseInt(args[1]);
            } catch (Exception e) {
            }
            if (value >= 0) {
                updateGameVSRState(9, new int[]{value}, 1, false);
                pw.println("updateGameVSRState Called!");
                return;
            } else {
                pw.println("Invalid value: " + value);
                return;
            }
        }
        pw.println("Unknown cmd: " + cmd);
    }

    public void dumpInfo(PrintWriter pw, String[] args) {
        pw.println("SUPPORT_VSR=" + SUPPORT_VSR);
        pw.println("SUPPORT_VSR_POST_PROCESSING=" + SUPPORT_VSR_POST_PROCESSING);
        pw.println("SUPPORT_PAD_VSR=" + SUPPORT_PAD_VSR);
        pw.println("SUPPORT_SW_VSR=" + SUPPORT_SW_VSR);
        pw.println("SUPPORT_LDSR=" + SUPPORT_LDSR);
        pw.println();
        pw.println("mVSRRunning=" + this.mVSRRunning);
        pw.println("mVSRPostProcessingRunning=" + this.mVSRPostProcessingRunning);
        pw.println("mCurVSRPackage=" + this.mCurVSRPackage);
        pw.println("mCurVSRUserId=" + this.mCurVSRUserId);
        pw.println();
        pw.println("mTopFullScreenApp=" + this.mService.mTopFullScreenApp);
        pw.println("mTopFullScreenActivity=" + this.mService.mTopFullScreenActivity);
        pw.println("mTopFullscreenAppUserId=" + this.mService.mTopFullscreenAppUserId);
        pw.println("mInMultiWindow=" + this.mService.mInMultiWindow);
        pw.println("mMonsterPlusMode=" + this.mService.mMonsterPlusMode);
        pw.println();
        pw.println("1.VSR Whitelist App:");
        pw.println();
        synchronized (this.mVSRWhitelistApp) {
            if (this.mVSRWhitelistApp.size() > 0) {
                Iterator<String> it = this.mVSRWhitelistApp.iterator();
                while (it.hasNext()) {
                    String pkgName = it.next();
                    pw.println("[" + pkgName + "]");
                }
            } else {
                pw.println("Nothing.");
            }
        }
        pw.println();
        pw.println("2.VSR Failed App:");
        pw.println();
        synchronized (this.mVSRFailedApp) {
            if (this.mVSRFailedApp.size() > 0) {
                Iterator<String> it2 = this.mVSRFailedApp.iterator();
                while (it2.hasNext()) {
                    String pkgName2 = it2.next();
                    pw.println("[" + pkgName2 + "]");
                }
            } else {
                pw.println("Nothing.");
            }
        }
        pw.println();
        pw.println("3.VSR Post-Processing Whitelist App:");
        pw.println();
        synchronized (this.mVSRPostProcessingWhitelistApp) {
            if (this.mVSRPostProcessingWhitelistApp.size() > 0) {
                Iterator<String> it3 = this.mVSRPostProcessingWhitelistApp.iterator();
                while (it3.hasNext()) {
                    String pkgName3 = it3.next();
                    pw.println("[" + pkgName3 + "]");
                }
            } else {
                pw.println("Nothing.");
            }
        }
        pw.println();
    }

    private final class H extends Handler {
        private static final int MSG_HANDLE_RESULT = 0;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws JSONException {
            switch (msg.what) {
                case 0:
                    VSRController.this.handleResult(msg.getData());
                    break;
            }
        }
    }

    private static final class ErrorCode {
        private static final int RESULT_BASEPASS_HIGH_RESOLUTION_ENABLE_ERROR = 6;
        private static final int RESULT_BASEPASS_HIGH_RESOLUTION_NOT_SET_ERROR = 5;
        private static final int RESULT_FAIL = -1;
        private static final int RESULT_SHADER_ALL_MATCH_ERROR = 4;
        private static final int RESULT_SHADER_CACHE_MATCH_ERROR = 3;
        private static final int RESULT_SHADER_SERVICE_CONNECT_ERROR = 1;
        private static final int RESULT_SHADER_SERVICE_READ_ERROR = 2;
        private static final int RESULT_SUCCESS = 0;

        private ErrorCode() {
        }
    }

    private final class VSRValueFromGameCubeObserver extends ContentObserver {
        public VSRValueFromGameCubeObserver(Handler h) {
            super(h);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VSRController.this.updateVSRValueFromGameCube();
        }
    }
}
