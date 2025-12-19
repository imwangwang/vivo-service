package com.vivo.services.vivo4dgamevibrator;

import android.app.ActivityManager;
import android.app.ActivityManagerNative;
import android.app.IActivityManager;
import android.app.IVivoProcessObserver;
import android.app.WindowConfiguration;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class Vivo4DGameVibratorMonitor {
    public static final int BGMI_HURT_KEY = 1807;
    public static final int BGMI_SHOOT_KEY = 1804;
    private static final int DEFAULT_GAME_MODE_SWITCH = 1;
    private static final String ENABLED_BACK_LIGHT = "enabled_back_light";
    private static final String ENABLED_GAME_4D_SHOCK = "game_4d_shock_enabled";
    private static final String[] ENABLED_LIGHT_GAME_PKG_ARRAY = {Vivo4DGameVibratorService.EXCLUDE_AWI_SUPPORT_QQ_SPEED_PKG, "com.miHoYo.Nap", "com.miHoYo.Nap.bilibili", "com.miHoYo.Yuanshen", "com.miHoYo.ys.bilibili", "com.miHoYo.GenshinImpact", Vivo4DGameVibratorService.BGMI_PKG, Vivo4DGameVibratorService.PUBG_PKG};
    private static final String FULL_SKILL_SHOCK_STATE = "full_skill_shock_state";
    private static final String KEY_GAME_DO_NOT_DISTURB = "game_do_not_disturb";
    public static final int LIGHT_SWITCH_VALUE_OFF = 0;
    public static final int LIGHT_SWITCH_VALUE_ON = 1;
    public static final int MAIN_SWITCH_KEY = -99999;
    private static final int MSG_FOREGROUND = 1;
    private static final int MSG_PROCESS_DIED = 2;
    private static final int MSG_SETCLICK_MONITOR_APP_INFOR = 4;
    private static final int MSG_UPDATE_SETTING_INFOR = 3;
    private static final String SKILL_SHOCK_STATE = "skill_shock_state";
    public static final int SPEEDMOBILE_SWITCH_KEY = 1703;
    public static final String TAG = "gamevibrator";
    private static final int WINDOWING_MODE_VIVO_FREEFORM = 106;
    private int doubleLra;
    private final IActivityManager mActivityManager;
    private final ContentResolver mContentResolver;
    private final Context mContext;
    private final MonitorHandler mMonitorHandler;
    private final ProcessObserver mProcessObserver;
    private final SettingsValueChangeContentObserver mSettingsValueChangeContentObserver;
    private final HashMap<String, Integer> mSupport4DGameVibPkgsTypeMap;
    private final Vivo4DGameVibratorService mVivo4DGameVibratorService;
    private int mClickMonitorAppPid = -1;
    private final HashMap<String, Integer> mGamePidCacheMap = new HashMap<>(5);
    private String enableShockPkgsCache = null;
    private int userCache = 0;
    private ServiceConnection connection = null;
    private String[] mSupportVibrator4DPkgs = null;
    private final Intent mClickMonitorAppServiceIntent = createClickMonitorAppServiceIntent();
    private final HandlerThread mMonitorHandlerThrd = new HandlerThread("GameVibratorMonitorThrd");

    public Vivo4DGameVibratorMonitor(Context context, Vivo4DGameVibratorService vivo4DGameVibratorService) {
        byte b = 0;
        this.mContext = context;
        this.mVivo4DGameVibratorService = vivo4DGameVibratorService;
        this.mSupport4DGameVibPkgsTypeMap = this.mVivo4DGameVibratorService.m6305get4DGameVibSupportPkgs();
        this.mMonitorHandlerThrd.start();
        this.mMonitorHandler = new MonitorHandler(this.mMonitorHandlerThrd.getLooper());
        this.doubleLra = SystemProperties.getInt("persist.sys.vivo.support.double.lra", 0);
        this.mActivityManager = ActivityManagerNative.getDefault();
        this.mProcessObserver = new ProcessObserver(this.mMonitorHandler);
        try {
            Set<String> setKeySet = this.mSupport4DGameVibPkgsTypeMap.keySet();
            this.mActivityManager.registerVivoProcessObserverWithPkg(this.mProcessObserver, 5, (String[]) setKeySet.toArray(new String[setKeySet.size()]));
        } catch (Exception e) {
            VSlog.e(TAG, "register process observer failed", e);
        }
        this.mContentResolver = this.mContext.getContentResolver();
        this.mSettingsValueChangeContentObserver = new SettingsValueChangeContentObserver(this.mMonitorHandler);
        registerObserver();
        updateSettings();
        UserChangeReceiver userChangeReceiver = new UserChangeReceiver();
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.USER_SWITCHED");
        this.mContext.registerReceiver(userChangeReceiver, intentFilter, 2);
    }

    public void registerObserver() {
        VSlog.d(TAG, "registerObserver");
        this.mContentResolver.registerContentObserver(Settings.System.getUriFor(ENABLED_GAME_4D_SHOCK), true, this.mSettingsValueChangeContentObserver, -1);
        this.mContentResolver.registerContentObserver(Settings.System.getUriFor(SKILL_SHOCK_STATE), true, this.mSettingsValueChangeContentObserver, -1);
        this.mContentResolver.registerContentObserver(Settings.System.getUriFor(FULL_SKILL_SHOCK_STATE), true, this.mSettingsValueChangeContentObserver, -1);
        this.mContentResolver.registerContentObserver(Settings.System.getUriFor("game_do_not_disturb"), true, this.mSettingsValueChangeContentObserver, -1);
        for (String gamePkg : ENABLED_LIGHT_GAME_PKG_ARRAY) {
            String uriKey = "enabled_back_light_" + gamePkg;
            this.mContentResolver.registerContentObserver(Settings.System.getUriFor(uriKey), true, this.mSettingsValueChangeContentObserver, -1);
        }
    }

    public void unRegisterObserver() {
        VSlog.d(TAG, "unRegisterObserver");
        this.mContentResolver.unregisterContentObserver(this.mSettingsValueChangeContentObserver);
    }

    public void setClickMonitorAppInfor(int pid, int uid) {
        sendMsg(4, pid, null);
    }

    private class ProcessObserver extends IVivoProcessObserver.Stub {
        private final Handler mHandler;

        public ProcessObserver(Handler handler) {
            this.mHandler = handler;
        }

        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            VSlog.d(Vivo4DGameVibratorMonitor.TAG, "IVProcess foreground onForegroundActivitiesChanged pid=" + pid + ",uid=" + uid + ",foregroundActivities=" + foregroundActivities + ",packageName=" + packageName + ",processName=" + processName + ",cpn=" + cpn);
            if (foregroundActivities) {
                Vivo4DGameVibratorMonitor.this.sendMsg(1, pid, processName);
            }
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
            VSlog.d(Vivo4DGameVibratorMonitor.TAG, "IVProcess foreground onForegroundServicesChanged pid=" + pid + ",uid=" + uid + ",serviceTypes=" + serviceTypes + ",packageName=" + packageName + ",processName=" + processName);
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
            VSlog.d(Vivo4DGameVibratorMonitor.TAG, "IVProcess foreground onProcessDied pid=" + pid + ",uid=" + uid + ",packageName=" + packageName + ",processName=" + processName);
            Vivo4DGameVibratorMonitor.this.sendMsg(2, pid, processName);
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
            VSlog.d(Vivo4DGameVibratorMonitor.TAG, "IVProcess foreground onProcessCreated pid=" + pid + ",uid=" + uid + ",packageName=" + packageName + ",processName=" + processName);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendMsg(int what, int arg1, String obj) {
        sendMsg(this.mMonitorHandler, what, arg1, obj);
    }

    private void sendMsg(Handler handler, int what, int arg1, String obj) {
        if (handler != null) {
            Message message = handler.obtainMessage();
            message.what = what;
            message.arg1 = arg1;
            message.obj = obj;
            handler.sendMessage(message);
        }
    }

    private Intent createClickMonitorAppServiceIntent() {
        Intent intent = new Intent();
        intent.setComponent(new ComponentName("com.vivo.vibrator4d", "com.vivo.vibrator4d.Vibrator4DService"));
        intent.setAction("action_start");
        return intent;
    }

    private void stopClickMonitorAppService() {
        VSlog.d(TAG, "stop click monitor app service");
        this.mContext.stopService(this.mClickMonitorAppServiceIntent);
    }

    private void clickMonitorAppServiceStartOrStop(boolean start, boolean isStopService) {
        VSlog.d(TAG, "start or stop click monitor app service, start: " + start);
        try {
            this.mClickMonitorAppServiceIntent.setAction(start ? "action_start" : "action_stop");
            if (start) {
                if (this.connection == null) {
                    this.connection = new ServiceConnection() { // from class: com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorMonitor.1
                        @Override // android.content.ServiceConnection
                        public void onServiceConnected(ComponentName name, IBinder service) {
                            VSlog.d(Vivo4DGameVibratorMonitor.TAG, "onServiceConnected");
                        }

                        @Override // android.content.ServiceConnection
                        public void onServiceDisconnected(ComponentName name) {
                            VSlog.d(Vivo4DGameVibratorMonitor.TAG, "onServiceDisconnected");
                        }
                    };
                }
                VSlog.d(TAG, "start bindService");
                this.mContext.bindService(this.mClickMonitorAppServiceIntent, this.connection, 65);
                return;
            }
            if (this.connection != null) {
                VSlog.d(TAG, "start unbindService");
                this.mContext.unbindService(this.connection);
                this.connection = null;
            }
            if (isStopService) {
                this.mContext.stopService(this.mClickMonitorAppServiceIntent);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "bindService failed", e);
        }
    }

    private class MonitorHandler extends Handler {
        MonitorHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            switch (msg.what) {
                case 1:
                    Vivo4DGameVibratorMonitor.this.foregroundChange(msg.arg1, (String) msg.obj);
                    break;
                case 2:
                    Vivo4DGameVibratorMonitor.this.processDied(msg.arg1);
                    break;
                case 3:
                    Vivo4DGameVibratorMonitor.this.settingChange();
                    break;
                case 4:
                    Vivo4DGameVibratorMonitor.this.mClickMonitorAppPid = msg.arg1;
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void settingChange() {
        updateSettings();
        updateSupportGamePidCache();
        if (this.mGamePidCacheMap.size() > 0 || isPkgSupportGameLight(getTopAppPackageName(this.mContext))) {
            this.mVivo4DGameVibratorService.setPkgName(getTopAppPackageName(this.mContext));
            clickMonitorAppServiceStartOrStop(true, false);
        } else {
            clickMonitorAppServiceStartOrStop(false, false);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void processDied(int pid) {
        if (this.mClickMonitorAppPid == pid) {
            if (this.mGamePidCacheMap.size() > 0) {
                VSlog.d(TAG, "click monitor service app died, but game is running, start is again");
                clickMonitorAppServiceStartOrStop(true, false);
                return;
            }
            return;
        }
        String gamePkg = getGamePkg(pid);
        VSlog.d(TAG, "game pkg: " + gamePkg);
        if (gamePkg != null) {
            this.mGamePidCacheMap.remove(gamePkg);
            boolean isClickMonitorAppRunning = isPidRunning(this.mContext, this.mClickMonitorAppPid);
            VSlog.d(TAG, "isClickMonitorAppRunning: " + isClickMonitorAppRunning);
            if (isClickMonitorAppRunning) {
                clickMonitorAppServiceStartOrStop(false, true);
            }
        }
    }

    private String getGamePkg(int pid) {
        for (Map.Entry<String, Integer> entry : this.mGamePidCacheMap.entrySet()) {
            String pkg = entry.getKey();
            String pkg2 = pkg;
            Integer objPid = entry.getValue();
            if (objPid != null && objPid.intValue() == pid) {
                return pkg2;
            }
        }
        return null;
    }

    private boolean isPkgSupportAudioSolution(String pkg) {
        if (pkg == null || pkg.length() <= 0 || this.mSupport4DGameVibPkgsTypeMap == null || this.mSupport4DGameVibPkgsTypeMap.size() <= 0) {
            return false;
        }
        Integer type = this.mSupport4DGameVibPkgsTypeMap.get(pkg);
        if (type != null && (1 == type.intValue() || 4 == type.intValue() || 2 == type.intValue())) {
            return true;
        }
        String projectName = SystemProperties.get("ro.vivo.product.model");
        int i = 0;
        int sSupportGameEffectType = SystemProperties.getInt(Vivo4DGameVibratorService.PROP_DEVICE_SUPPORT_GAME_EFFECT, 0);
        if (Arrays.asList(Vivo4DGameVibratorService.NOT_SUPPORT_SKILL_VIBRATOR_PROJECT).contains(projectName) || !Arrays.asList(Vivo4DGameVibratorService.SUPPORT_SKILL_VIBRATOR_GAMES).contains(pkg) || sSupportGameEffectType == 0) {
            return false;
        }
        String skillShockPkgs = Settings.System.getStringForUser(this.mContext.getContentResolver(), SKILL_SHOCK_STATE, ActivityManager.getCurrentUser());
        boolean isSkillOpen = false;
        if (!TextUtils.isEmpty(skillShockPkgs)) {
            String[] split = skillShockPkgs.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
            int length = split.length;
            int i2 = 0;
            while (true) {
                if (i2 >= length) {
                    break;
                }
                String s = split[i2];
                if (!pkg.equals(s)) {
                    i2++;
                } else {
                    isSkillOpen = true;
                    break;
                }
            }
        }
        String fullSkillShockPkgs = Settings.System.getStringForUser(this.mContext.getContentResolver(), FULL_SKILL_SHOCK_STATE, ActivityManager.getCurrentUser());
        boolean isFullSkillOpen = false;
        if (!TextUtils.isEmpty(fullSkillShockPkgs)) {
            String[] fullSkillSplit = fullSkillShockPkgs.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
            int length2 = fullSkillSplit.length;
            while (true) {
                if (i >= length2) {
                    break;
                }
                String fullSkill = fullSkillSplit[i];
                if (!pkg.equals(fullSkill)) {
                    i++;
                } else {
                    isFullSkillOpen = true;
                    break;
                }
            }
        }
        if (!isSkillOpen && !isFullSkillOpen) {
            return false;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void foregroundChange(int pid, String pkgName) {
        try {
            if (isSupportGame(pkgName)) {
                if (isPkgSupportAudioSolution(pkgName)) {
                    VSlog.d(TAG, "start click monitor app service, foreground game pkg: " + pkgName + " ,pid: " + pid);
                    this.mVivo4DGameVibratorService.setPkgName(pkgName);
                    clickMonitorAppServiceStartOrStop(true, false);
                    this.mGamePidCacheMap.put(pkgName, Integer.valueOf(pid));
                } else {
                    VSlog.d(TAG, "pkg: " + pkgName + " not support audio solution");
                }
            } else if (isPkgSupportGameLight(pkgName)) {
                VSlog.d(TAG, "start light monitor app service, foreground game pkg: " + pkgName + " ,pid: " + pid);
                this.mVivo4DGameVibratorService.setPkgName(pkgName);
                clickMonitorAppServiceStartOrStop(true, false);
                this.mGamePidCacheMap.put(pkgName, Integer.valueOf(pid));
            }
        } catch (Exception e) {
            VSlog.e(TAG, "start click monitor app failed", e);
        }
    }

    private class SettingsValueChangeContentObserver extends ContentObserver {
        private SettingsValueChangeContentObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VSlog.d(Vivo4DGameVibratorMonitor.TAG, "setting value changed");
            Vivo4DGameVibratorMonitor.this.sendMsg(3, -1, null);
        }
    }

    private void updateSettings() {
        int currentUser = ActivityManager.getCurrentUser();
        VSlog.d(TAG, "currentUser = " + currentUser + " userCache = " + this.userCache);
        String enableShockPkgs = Settings.System.getStringForUser(this.mContext.getContentResolver(), ENABLED_GAME_4D_SHOCK, currentUser);
        if (currentUser != this.userCache) {
            if (currentUser != 0) {
                Settings.System.putString(this.mContext.getContentResolver(), ENABLED_GAME_4D_SHOCK, null);
            } else {
                Settings.System.putString(this.mContext.getContentResolver(), ENABLED_GAME_4D_SHOCK, this.enableShockPkgsCache);
            }
            this.userCache = currentUser;
        }
        if (currentUser == 0) {
            this.enableShockPkgsCache = enableShockPkgs;
        }
        int gameMode = Settings.System.getIntForUser(this.mContext.getContentResolver(), "game_do_not_disturb", 1, currentUser);
        VSlog.d(TAG, "updateSettings gameMode = " + gameMode);
        if (gameMode == 1) {
            VSlog.d(TAG, "pkgs: " + enableShockPkgs);
            if (!TextUtils.isEmpty(enableShockPkgs)) {
                this.mSupportVibrator4DPkgs = enableShockPkgs.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                VSlog.d(TAG, "support games: " + (this.mSupportVibrator4DPkgs == null ? 0 : this.mSupportVibrator4DPkgs.length));
                return;
            } else {
                this.mSupportVibrator4DPkgs = null;
                return;
            }
        }
        this.mSupportVibrator4DPkgs = null;
    }

    public HashMap<Integer, Integer> getGameLightSwitchMap(String pkg) {
        int currentUser = ActivityManager.getCurrentUser();
        String light_key = "enabled_back_light_" + pkg;
        String enableLightValue = Settings.System.getStringForUser(this.mContext.getContentResolver(), light_key, currentUser);
        VSlog.d(TAG, "light_key = " + light_key + " enableLightValue = " + enableLightValue);
        if (!TextUtils.isEmpty(enableLightValue)) {
            String[] mEnableLightSceneArray = enableLightValue.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
            HashMap<Integer, Integer> lightSceneMap = new HashMap<>();
            for (String scene : mEnableLightSceneArray) {
                if (!TextUtils.isEmpty(scene)) {
                    String[] sceneValue = scene.split("_");
                    if (sceneValue.length == 2) {
                        lightSceneMap.put(Integer.valueOf(Integer.parseInt(sceneValue[0])), Integer.valueOf(Integer.parseInt(sceneValue[1])));
                    }
                }
            }
            return lightSceneMap;
        }
        return null;
    }

    private boolean isPkgSupportGameLight(String pkg) {
        HashMap<Integer, Integer> lightSceneMap;
        try {
            VSlog.d(TAG, "isPkgSupportGameLight pkg = " + pkg);
            if (!Arrays.asList(ENABLED_LIGHT_GAME_PKG_ARRAY).contains(pkg) || (lightSceneMap = getGameLightSwitchMap(pkg)) == null) {
                return false;
            }
            VSlog.d(TAG, "lightSceneMap = " + lightSceneMap.toString());
            if (Vivo4DGameVibratorService.EXCLUDE_AWI_SUPPORT_QQ_SPEED_PKG.equals(pkg) && lightSceneMap.get(Integer.valueOf(MAIN_SWITCH_KEY)) != null && lightSceneMap.get(Integer.valueOf(MAIN_SWITCH_KEY)).intValue() == 1 && (lightSceneMap.get(Integer.valueOf(SPEEDMOBILE_SWITCH_KEY)) == null || lightSceneMap.get(Integer.valueOf(SPEEDMOBILE_SWITCH_KEY)).intValue() == 1)) {
                return true;
            }
            if (!Vivo4DGameVibratorService.BGMI_PKG.equals(pkg) && !Vivo4DGameVibratorService.PUBG_PKG.equals(pkg)) {
                return lightSceneMap.get(Integer.valueOf(MAIN_SWITCH_KEY)) != null && lightSceneMap.get(Integer.valueOf(MAIN_SWITCH_KEY)).intValue() == 1;
            }
            return lightSceneMap.get(Integer.valueOf(MAIN_SWITCH_KEY)) != null && lightSceneMap.get(Integer.valueOf(MAIN_SWITCH_KEY)).intValue() == 1 && (lightSceneMap.get(Integer.valueOf(BGMI_SHOOT_KEY)) == null || lightSceneMap.get(Integer.valueOf(BGMI_SHOOT_KEY)).intValue() == 1);
        } catch (Exception e) {
            VSlog.e(TAG, "isPkgSupportGameLight failed", e);
            return false;
        }
    }

    private boolean isSupportGame(String pkg) {
        boolean isSupport = false;
        if (this.mSupportVibrator4DPkgs != null) {
            String[] strArr = this.mSupportVibrator4DPkgs;
            int length = strArr.length;
            int i = 0;
            while (true) {
                if (i >= length) {
                    break;
                }
                String s = strArr[i];
                if (pkg == null || !pkg.equals(s)) {
                    i++;
                } else {
                    isSupport = true;
                    break;
                }
            }
        }
        VSlog.d(TAG, "isSupport = " + isSupport);
        return isSupport;
    }

    @Deprecated
    private String getPkgNameFromPid(Context context, int pid) {
        ActivityManager am;
        List<ActivityManager.RunningAppProcessInfo> list;
        if (context != null && (am = (ActivityManager) context.getSystemService(VivoFirewall.TYPE_ACTIVITY)) != null && (list = am.getRunningAppProcesses()) != null) {
            for (ActivityManager.RunningAppProcessInfo info : list) {
                if (info.pid == pid) {
                    return info.processName;
                }
            }
            return "";
        }
        return "";
    }

    @Deprecated
    public String getTopAppPackageName(Context context) throws SecurityException {
        ComponentName secondActivity;
        if (context == null) {
            return null;
        }
        ActivityManager mActivityManager = (ActivityManager) context.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        try {
            List<ActivityManager.RunningTaskInfo> runningTaskInfos = mActivityManager.getRunningTasks(2);
            if (runningTaskInfos != null && !runningTaskInfos.isEmpty() && runningTaskInfos.get(0) != null) {
                ComponentName topActivity = runningTaskInfos.get(0).topActivity;
                WindowConfiguration winConfig = runningTaskInfos.get(0).configuration.windowConfiguration;
                int windowingMode = winConfig.getWindowingMode();
                VSlog.d(TAG, "topActivity:" + topActivity.getPackageName());
                if (windowingMode == 106 && runningTaskInfos.size() > 1 && runningTaskInfos.get(1) != null && (secondActivity = runningTaskInfos.get(1).topActivity) != null) {
                    VSlog.d(TAG, "secondActivity:" + secondActivity.getPackageName());
                    return secondActivity.getPackageName();
                }
                if (topActivity != null) {
                    return topActivity.getPackageName();
                }
            }
            return null;
        } catch (SecurityException e) {
            VSlog.i(TAG, "getRunningTask fail");
            return null;
        }
    }

    private void updateSupportGamePidCache() {
        ActivityManager am;
        List<ActivityManager.RunningAppProcessInfo> list;
        this.mGamePidCacheMap.clear();
        if (this.mSupportVibrator4DPkgs != null && this.mSupportVibrator4DPkgs.length > 0 && this.mSupport4DGameVibPkgsTypeMap != null && (am = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY)) != null && (list = am.getRunningAppProcesses()) != null) {
            for (ActivityManager.RunningAppProcessInfo info : list) {
                for (String tempPkg : this.mSupportVibrator4DPkgs) {
                    if (info.processName != null && info.processName.equals(tempPkg) && isPkgSupportAudioSolution(tempPkg)) {
                        VSlog.i(TAG, "support game running, pkg: " + tempPkg + " , pid: " + info.pid);
                        this.mGamePidCacheMap.put(tempPkg, Integer.valueOf(info.pid));
                    }
                }
            }
        }
    }

    @Deprecated
    private boolean isThereAtLeastOnePkgRunning(Context context, String[] pkgs) {
        ActivityManager am;
        List<ActivityManager.RunningAppProcessInfo> list;
        boolean running = false;
        if (context != null && pkgs != null && pkgs.length > 0 && (am = (ActivityManager) context.getSystemService(VivoFirewall.TYPE_ACTIVITY)) != null && (list = am.getRunningAppProcesses()) != null) {
            for (ActivityManager.RunningAppProcessInfo info : list) {
                int length = pkgs.length;
                int i = 0;
                while (true) {
                    if (i < length) {
                        String tempPkg = pkgs[i];
                        if (info.processName == null || !info.processName.equals(tempPkg)) {
                            i++;
                        } else {
                            VSlog.d(TAG, "running pkg process name: " + info.processName + " ,param pkg: " + tempPkg);
                            running = true;
                            break;
                        }
                    }
                }
            }
        }
        return running;
    }

    private boolean isPidRunning(Context context, int pid) {
        ActivityManager am;
        List<ActivityManager.RunningAppProcessInfo> list;
        if (context == null || (am = (ActivityManager) context.getSystemService(VivoFirewall.TYPE_ACTIVITY)) == null || (list = am.getRunningAppProcesses()) == null) {
            return false;
        }
        for (ActivityManager.RunningAppProcessInfo info : list) {
            if (pid == info.pid) {
                return true;
            }
        }
        return false;
    }

    @Deprecated
    private int getPidFromAppName(Context context, String pkgName) {
        ActivityManager am;
        List<ActivityManager.RunningAppProcessInfo> list;
        if (pkgName != null && context != null && (am = (ActivityManager) context.getSystemService(VivoFirewall.TYPE_ACTIVITY)) != null && (list = am.getRunningAppProcesses()) != null) {
            for (ActivityManager.RunningAppProcessInfo info : list) {
                if (pkgName.equals(info.processName)) {
                    return info.pid;
                }
            }
        }
        return -1;
    }

    private class UserChangeReceiver extends BroadcastReceiver {
        private UserChangeReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            VSlog.d(Vivo4DGameVibratorMonitor.TAG, "userChange receive = " + action);
            if ("android.intent.action.USER_SWITCHED".equals(action)) {
                Vivo4DGameVibratorMonitor.this.sendMsg(3, -1, null);
            }
        }
    }
}
