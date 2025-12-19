package com.vivo.services.game.vaa;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArraySet;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.vivo.services.autorecover.HomeKeyTracker;
import com.vivo.services.game.GameManagerService;
import com.vivo.services.game.sr.VSRController;
import java.io.PrintWriter;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class VAAController {
    private static final String ENABLE_GAME_VAA_GLES = "sys.game.vaa.gles.enable";
    private static final String ENABLE_GAME_VAA_VIVO = "sys.game.vaa.vivo.enable";
    private static final String ENABLE_GAME_VAA_VULKAN = "sys.game.vaa.vulkan.enable";
    public static final String KEY_VAA_DYNAMIC_WHITELIST_APPS = "vaa_dynamic_whitelist_apps";
    public static final String KEY_VAA_GLES_DYNAMIC_WHITELIST_APPS = "vaa_gles_dynamic_whitelist_apps";
    public static final String KEY_VAA_GLES_WHITELIST_APPS = "vaa_gles_whitelist_apps";
    public static final String KEY_VAA_TIPS_WHITELIST_APPS = "vaa_tips_whitelist_apps";
    public static final String KEY_VAA_VULKAN_DYNAMIC_WHITELIST_APPS = "vaa_vulkan_dynamic_whitelist_apps";
    public static final String KEY_VAA_VULKAN_WHITELIST_APPS = "vaa_vulkan_whitelist_apps";
    public static final String KEY_VAA_WHITELIST_APPS = "vaa_whitelist_apps";
    public static final boolean SUPPORT_VAA_VIVO;
    private static final String TAG = "VAAController";
    public static final int TYPE_VAA_GLES = 1;
    public static final int TYPE_VAA_VULKAN = 2;
    private static final String VAA_VALUE_FROM_GAMECUBE = "vaa_value_from_gamecube";
    private final Context mContext;
    private final H mH;
    private final GameManagerService mService;
    private final VAAValueFromGameCubeObserver mVAAValueFromGameCubeObserver;
    public static final boolean SUPPORT_VAA_GLES = VAAPackageConfig.supportVAAGles();
    public static final boolean SUPPORT_VAA_VULKAN = VAAPackageConfig.supportVAAVulkan();
    private final ArraySet<String> mVAAGlesWhitelistApp = new ArraySet<>();
    private int mVAAGlesRunning = 0;
    private final ArraySet<String> mVAAVulkanWhitelistApp = new ArraySet<>();
    private int mVAAVulkanRunning = 0;
    private String mCurVAAPackage = null;
    private int mCurVAAUserId = -1;

    static {
        SUPPORT_VAA_VIVO = SUPPORT_VAA_GLES || SUPPORT_VAA_VULKAN;
        enableOrDisableGameVAAGles(SUPPORT_VAA_GLES);
        enableOrDisableGameVAAVulkan(SUPPORT_VAA_VULKAN);
        enableOrDisableGameVAAVivo(SUPPORT_VAA_VIVO);
    }

    public VAAController(GameManagerService service, Context context, Looper looper) {
        this.mService = service;
        this.mContext = context;
        this.mH = new H(looper);
        this.mVAAValueFromGameCubeObserver = new VAAValueFromGameCubeObserver(this.mH);
    }

    public void systemReady() {
        if (SUPPORT_VAA_VIVO) {
            resetVAAValueFromGameCube();
            registerVAAValueFromGameCubeObserver();
            VAAPackageConfig.systemReady(this.mContext);
        }
    }

    private void registerVAAValueFromGameCubeObserver() {
        ContentResolver cr = this.mContext.getContentResolver();
        if (cr != null) {
            cr.registerContentObserver(Settings.Global.getUriFor(VAA_VALUE_FROM_GAMECUBE), false, this.mVAAValueFromGameCubeObserver);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVAAValueFromGameCube() {
        ContentResolver cr = this.mContext.getContentResolver();
        if (cr != null) {
            int valueFromGameCube = Settings.Global.getInt(cr, VAA_VALUE_FROM_GAMECUBE, 0);
            VSlog.i(TAG, "updateVAAValueFromGameCube: valueFromGameCube=" + valueFromGameCube);
            updateGameVAAState(valueFromGameCube);
        }
    }

    private void resetVAAValueFromGameCube() {
        ContentResolver cr = this.mContext.getContentResolver();
        if (cr != null) {
            Settings.Global.putInt(cr, VAA_VALUE_FROM_GAMECUBE, 0);
        }
    }

    private static void enableOrDisableGameVAAGles(boolean enable) {
        try {
            SystemProperties.set(ENABLE_GAME_VAA_GLES, enable ? "1" : "0");
        } catch (Exception e) {
        }
    }

    private static void enableOrDisableGameVAAVulkan(boolean enable) {
        try {
            SystemProperties.set(ENABLE_GAME_VAA_VULKAN, enable ? "1" : "0");
        } catch (Exception e) {
        }
    }

    private static void enableOrDisableGameVAAVivo(boolean enable) {
        try {
            SystemProperties.set(ENABLE_GAME_VAA_VIVO, enable ? "1" : "0");
        } catch (Exception e) {
        }
    }

    public void updateVAAGlesWhitelistApp(Collection<String> c) {
        synchronized (this.mVAAGlesWhitelistApp) {
            this.mVAAGlesWhitelistApp.clear();
            if (c != null) {
                this.mVAAGlesWhitelistApp.addAll(c);
            }
            VAAPackageConfig.writeWhitelistAppsToSettings(this.mContext, KEY_VAA_GLES_DYNAMIC_WHITELIST_APPS, this.mVAAGlesWhitelistApp);
        }
        updateVAAWhitelistApp();
    }

    public boolean isVAAGlesWhitelistApp(String pkgName) {
        boolean zContains;
        if (!SUPPORT_VAA_GLES || TextUtils.isEmpty(pkgName)) {
            return false;
        }
        synchronized (this.mVAAGlesWhitelistApp) {
            zContains = this.mVAAGlesWhitelistApp.contains(pkgName);
        }
        return zContains;
    }

    public void updateVAAVulkanWhitelistApp(Collection<String> c) {
        synchronized (this.mVAAVulkanWhitelistApp) {
            this.mVAAVulkanWhitelistApp.clear();
            if (c != null) {
                this.mVAAVulkanWhitelistApp.addAll(c);
            }
            VAAPackageConfig.writeWhitelistAppsToSettings(this.mContext, KEY_VAA_VULKAN_DYNAMIC_WHITELIST_APPS, this.mVAAVulkanWhitelistApp);
        }
        updateVAAWhitelistApp();
    }

    public boolean isVAAVulkanWhitelistApp(String pkgName) {
        boolean zContains;
        if (!SUPPORT_VAA_VULKAN || TextUtils.isEmpty(pkgName)) {
            return false;
        }
        synchronized (this.mVAAVulkanWhitelistApp) {
            zContains = this.mVAAVulkanWhitelistApp.contains(pkgName);
        }
        return zContains;
    }

    private void updateVAAWhitelistApp() {
        HashSet<String> packages = new HashSet<>();
        synchronized (this.mVAAGlesWhitelistApp) {
            packages.addAll(this.mVAAGlesWhitelistApp);
        }
        synchronized (this.mVAAVulkanWhitelistApp) {
            packages.addAll(this.mVAAVulkanWhitelistApp);
        }
        VAAPackageConfig.writeWhitelistAppsToSettings(this.mContext, KEY_VAA_DYNAMIC_WHITELIST_APPS, packages);
    }

    private boolean updateGameVAAState(int value) {
        boolean check = SUPPORT_VAA_VIVO && value >= 0;
        if (!check) {
            return false;
        }
        boolean enable = value > 0;
        String topFullScreenApp = this.mService.mTopFullScreenApp;
        int topFullscreenAppUserId = this.mService.mTopFullscreenAppUserId;
        if (enable) {
            if (isVAAGlesWhitelistApp(topFullScreenApp)) {
                if (this.mVAAGlesRunning != value) {
                    this.mVAAGlesRunning = value;
                    enableGameVAA(true, 1, value);
                    VSlog.i(TAG, String.format("updateGameVAAState: topApp=[%s, %d], VAA Gles enabled[%d].", topFullScreenApp, Integer.valueOf(topFullscreenAppUserId), Integer.valueOf(value)));
                    return true;
                }
            } else if (isVAAVulkanWhitelistApp(topFullScreenApp) && this.mVAAVulkanRunning != value) {
                this.mVAAVulkanRunning = value;
                enableGameVAA(true, 2, value);
                VSlog.i(TAG, String.format("updateGameVAAState: topApp=[%s, %d], VAA Vulkan enabled[%d].", topFullScreenApp, Integer.valueOf(topFullscreenAppUserId), Integer.valueOf(value)));
                return true;
            }
        } else {
            if (this.mVAAGlesRunning != 0) {
                this.mVAAGlesRunning = 0;
                enableGameVAA(false, 1, 0);
                VSlog.i(TAG, String.format("updateGameVAAState: topApp=[%s, %d], VAA Gles disabled.", topFullScreenApp, Integer.valueOf(topFullscreenAppUserId)));
                return true;
            }
            if (this.mVAAVulkanRunning != 0) {
                this.mVAAVulkanRunning = 0;
                enableGameVAA(false, 2, 0);
                VSlog.i(TAG, String.format("updateGameVAAState: topApp=[%s, %d], VAA Vulkan disabled.", topFullScreenApp, Integer.valueOf(topFullscreenAppUserId)));
                return true;
            }
        }
        return false;
    }

    private static String typeToString(int type) {
        switch (type) {
            case 1:
                return "TYPE_VAA_GLES";
            case 2:
                return "TYPE_VAA_VULKAN";
            default:
                return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
        }
    }

    private int getEnabledValue(int type, int valueFromGameCube, String pkgName) {
        return VAAPackageConfig.getEnabledValue(type, valueFromGameCube, pkgName, this.mService.getVSRRunning());
    }

    private void enableGameVAA(boolean enabled, int type, int value) {
        VSlog.i(TAG, "enableGameVAA: enabled=" + enabled + ", type=" + typeToString(type));
        if (enabled) {
            this.mCurVAAPackage = this.mService.mTopFullScreenApp;
            this.mCurVAAUserId = this.mService.mTopFullscreenAppUserId;
        }
        int enabledValue = getEnabledValue(type, value, this.mCurVAAPackage);
        this.mService.dispatchVAAEnabled(this.mCurVAAPackage, this.mCurVAAUserId, -1, enabledValue, type);
        if (!enabled) {
            this.mCurVAAPackage = null;
            this.mCurVAAUserId = -1;
        }
    }

    public void dispatchVAAEnabledIfNeeded(String packageName, int userId, int pid) {
        if (this.mVAAGlesRunning <= 0 && this.mVAAVulkanRunning <= 0) {
            return;
        }
        String curVAAPackage = this.mCurVAAPackage;
        int curVAAUserId = this.mCurVAAUserId;
        if (!VSRController.check(curVAAPackage, curVAAUserId) || TextUtils.isEmpty(packageName) || !packageName.equals(curVAAPackage) || userId != curVAAUserId) {
            return;
        }
        int type = this.mVAAGlesRunning > 0 ? 1 : 2;
        int value = this.mVAAGlesRunning > 0 ? this.mVAAGlesRunning : this.mVAAVulkanRunning;
        int enabledValue = getEnabledValue(type, value, curVAAPackage);
        this.mService.dispatchVAAEnabled(curVAAPackage, curVAAUserId, pid, enabledValue, type);
    }

    public void onVSREnabled() {
        if (SUPPORT_VAA_VIVO) {
            dispatchVAAEnabledForStateChanged();
        }
    }

    private void dispatchVAAEnabledForStateChanged() {
        if (this.mVAAGlesRunning <= 0) {
            return;
        }
        String curVAAPackage = this.mCurVAAPackage;
        int curVAAUserId = this.mCurVAAUserId;
        if (!VSRController.check(curVAAPackage, curVAAUserId) || !isVAAGlesWhitelistApp(curVAAPackage)) {
            return;
        }
        int enabledValue = getEnabledValue(1, this.mVAAGlesRunning, curVAAPackage);
        this.mService.dispatchVAAEnabled(curVAAPackage, curVAAUserId, -1, enabledValue, 1);
    }

    public void dump(PrintWriter pw, String[] args) {
        pw.println("VAA ANTI-ALIASING (dumpsys game_manager vaa)");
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
            if (value < 0) {
                pw.println("Invalid value: " + value);
                return;
            } else {
                updateGameVAAState(value);
                pw.println("updateGameVAAState Called!");
                return;
            }
        }
        pw.println("Unknown cmd: " + cmd);
    }

    public void dumpInfo(PrintWriter pw, String[] args) {
        pw.println("SUPPORT_VAA_GLES=" + SUPPORT_VAA_GLES);
        pw.println("SUPPORT_VAA_VULKAN=" + SUPPORT_VAA_VULKAN);
        pw.println("SUPPORT_VAA_VIVO=" + SUPPORT_VAA_VIVO);
        pw.println();
        pw.println("mVAAGlesRunning=" + this.mVAAGlesRunning);
        pw.println("mVAAVulkanRunning=" + this.mVAAVulkanRunning);
        pw.println("mCurVAAPackage=" + this.mCurVAAPackage);
        pw.println("mCurVAAUserId=" + this.mCurVAAUserId);
        pw.println();
        pw.println("mTopFullScreenApp=" + this.mService.mTopFullScreenApp);
        pw.println("mTopFullScreenActivity=" + this.mService.mTopFullScreenActivity);
        pw.println("mTopFullscreenAppUserId=" + this.mService.mTopFullscreenAppUserId);
        pw.println("mInMultiWindow=" + this.mService.mInMultiWindow);
        pw.println("mMonsterPlusMode=" + this.mService.mMonsterPlusMode);
        pw.println();
        pw.println("1.VAA Gles Whitelist App:");
        pw.println();
        synchronized (this.mVAAGlesWhitelistApp) {
            if (this.mVAAGlesWhitelistApp.size() > 0) {
                Iterator<String> it = this.mVAAGlesWhitelistApp.iterator();
                while (it.hasNext()) {
                    String pkgName = it.next();
                    pw.println("[" + pkgName + "]");
                }
            } else {
                pw.println("Nothing.");
            }
        }
        pw.println();
        pw.println("2.VAA Vulkan Whitelist App:");
        pw.println();
        synchronized (this.mVAAVulkanWhitelistApp) {
            if (this.mVAAVulkanWhitelistApp.size() > 0) {
                Iterator<String> it2 = this.mVAAVulkanWhitelistApp.iterator();
                while (it2.hasNext()) {
                    String pkgName2 = it2.next();
                    pw.println("[" + pkgName2 + "]");
                }
            } else {
                pw.println("Nothing.");
            }
        }
        pw.println();
    }

    private final class H extends Handler {
        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int i = msg.what;
        }
    }

    private final class VAAValueFromGameCubeObserver extends ContentObserver {
        public VAAValueFromGameCubeObserver(Handler h) {
            super(h);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VAAController.this.updateVAAValueFromGameCube();
        }
    }
}
