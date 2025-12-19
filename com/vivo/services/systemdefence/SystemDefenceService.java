package com.vivo.services.systemdefence;

import android.content.ContentValues;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.ArrayMap;
import com.android.internal.util.DumpUtils;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;
import vivo.app.configuration.StringList;
import vivo.app.epm.ExceptionPolicyManager;
import vivo.app.systemdefence.ISystemDefenceManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SystemDefenceService extends ISystemDefenceManager.Stub {
    private static final String NETEASEGAMERATIO_MODELS = "neteasegameratio_models";
    private static final String NETEASEGAMERATIO_POLICY = "neteasegameratio_policy";
    private static final String SKIP_REGISTEROBSERVER_PACKAGES = "skip_registerObserver_packages";
    private static final String SWITCH_NETEASEGMAERATIO = "switch_neteasegameratio";
    private static final String SYSTEMDEFENCE_CONFIG_FILE = "/data/bbkcore/sysemdefence_switch_2.0.xml";
    private static final String SYSTEMDEFENCE_CONFIG_LIST_FILE = "/data/bbkcore/sysemdefence_common_2.0.xml";
    private static final String SYSTEMDEFENCE_FLAGS = "systemdefence_flags";
    private static final String SYSTEMDEFENCE_SWITCH = "systemdefence_switch";
    private static final String TAG = "SDS";
    private static final String USE_ART2_APP_LIST = "art_app_list";
    private final boolean IS_LOG_CTRL_OPEN;
    private boolean isNeteaseGameRatioEnable;
    private AbsConfigurationManager mConfigurationManager;
    private Context mContext;
    private SystemDefenceHandler mHandler;
    private HandlerThread mHandlerThread;
    private List<String> mNeteaseGameRatioModelsList;
    private ConfigurationObserver mNeteaseGameRatioModelsObserver;
    private StringList mNeteaseGameRatioModelsStringList;
    private ContentValuesList mNeteaseGameRatioPolicyList;
    private ConfigurationObserver mNeteaseGameRatioPolicyObserver;
    private ArrayMap<String, Float> mNeteaseGamgeRatioMap;
    private StringList mOldUseArt2AppStringList;
    private ConfigurationObserver mSwitchObserver;
    private ContentValuesList mSwitchValuesList;
    private List<String> mUseArt2AppList;
    private StringList mUseArt2AppStringList;
    private VivoFrameworkFactory mVivoFrameworkFactory;
    private StringList systemDefenceFlags;
    private ConfigurationObserver systemDefenceFlagsObserver;
    private ConfigurationObserver useArt2AppListObserver;

    class SystemDefenceHandler extends Handler {
        public SystemDefenceHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
        }
    }

    public SystemDefenceService(Context context) {
        this.IS_LOG_CTRL_OPEN = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes") || Build.TYPE.equals("eng");
        this.isNeteaseGameRatioEnable = true;
        this.mNeteaseGameRatioModelsList = new ArrayList<String>() { // from class: com.vivo.services.systemdefence.SystemDefenceService.1
            {
                add("PA2473");
                add("iPA2475");
            }
        };
        this.mUseArt2AppList = new ArrayList<String>() { // from class: com.vivo.services.systemdefence.SystemDefenceService.2
            {
                add("com.huaxiafortune");
                add("com.jiatingjiaoyujiaoshiban.rvd");
                add("net.xinhuamm.d0954");
                add("cn.com.gxnews.hongdou");
                add("com.eazytec.zqt.gov.baseapp.yxzfd");
                add("com.spdb.icps");
                add("com.alibaba.taurus.sznt");
            }
        };
        this.mNeteaseGamgeRatioMap = new ArrayMap<>();
        this.mNeteaseGamgeRatioMap.put("com.netease.aceracer.vivo", Float.valueOf(1.513f));
        this.mNeteaseGamgeRatioMap.put("com.netease.tank.vivo", Float.valueOf(1.513f));
        this.mNeteaseGamgeRatioMap.put("com.netease.g67.vivo", Float.valueOf(1.513f));
        this.mNeteaseGamgeRatioMap.put("com.netease.xy3d", Float.valueOf(1.513f));
        this.mNeteaseGamgeRatioMap.put("com.netease.g67", Float.valueOf(1.513f));
        this.mNeteaseGamgeRatioMap.put("com.netease.tank", Float.valueOf(1.513f));
        this.mNeteaseGamgeRatioMap.put("com.netease.aceracer", Float.valueOf(1.513f));
        this.mHandlerThread = new HandlerThread("SystemDefenceThread");
        this.mSwitchObserver = new ConfigurationObserver() { // from class: com.vivo.services.systemdefence.SystemDefenceService.4
            public void onConfigChange(String file, String name) {
                if (SystemDefenceService.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(SystemDefenceService.TAG, "onConfigChange file:" + file + ",name=" + name);
                }
                if (SystemDefenceService.this.mConfigurationManager == null) {
                    if (SystemDefenceService.this.IS_LOG_CTRL_OPEN) {
                        VSlog.i(SystemDefenceService.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                SystemDefenceService.this.mHandler.post(new Runnable() { // from class: com.vivo.services.systemdefence.SystemDefenceService.4.1
                    @Override // java.lang.Runnable
                    public void run() {
                        SystemDefenceService.this.mSwitchValuesList = SystemDefenceService.this.mConfigurationManager.getContentValuesList(SystemDefenceService.SYSTEMDEFENCE_CONFIG_FILE, SystemDefenceService.SYSTEMDEFENCE_SWITCH);
                        SystemDefenceService.this.updateSwitchConfig();
                    }
                });
            }
        };
        this.systemDefenceFlagsObserver = new ConfigurationObserver() { // from class: com.vivo.services.systemdefence.SystemDefenceService.5
            public void onConfigChange(String file, String name) {
                VSlog.d(SystemDefenceService.TAG, "onConfigChange file:" + file + ",name=" + name);
                if (SystemDefenceService.this.mConfigurationManager == null) {
                    VSlog.d(SystemDefenceService.TAG, "mConfigurationManager is null");
                } else {
                    SystemDefenceService.this.mHandler.post(new Runnable() { // from class: com.vivo.services.systemdefence.SystemDefenceService.5.1
                        @Override // java.lang.Runnable
                        public void run() throws NumberFormatException {
                            SystemDefenceService.this.udpateSystemDefenceFlagsToSettings();
                        }
                    });
                }
            }
        };
        this.mNeteaseGameRatioModelsObserver = new ConfigurationObserver() { // from class: com.vivo.services.systemdefence.SystemDefenceService.6
            public void onConfigChange(String file, String name) {
                if (SystemDefenceService.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(SystemDefenceService.TAG, "onConfigChange file:" + file + ",name=" + name);
                }
                if (SystemDefenceService.this.mConfigurationManager == null) {
                    if (SystemDefenceService.this.IS_LOG_CTRL_OPEN) {
                        VSlog.i(SystemDefenceService.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                SystemDefenceService.this.mHandler.post(new Runnable() { // from class: com.vivo.services.systemdefence.SystemDefenceService.6.1
                    @Override // java.lang.Runnable
                    public void run() {
                        SystemDefenceService.this.mNeteaseGameRatioModelsStringList = SystemDefenceService.this.mConfigurationManager.getStringList(SystemDefenceService.SYSTEMDEFENCE_CONFIG_LIST_FILE, SystemDefenceService.NETEASEGAMERATIO_MODELS);
                        SystemDefenceService.this.updateNeteaseGameRatioModels();
                    }
                });
            }
        };
        this.mNeteaseGameRatioPolicyObserver = new ConfigurationObserver() { // from class: com.vivo.services.systemdefence.SystemDefenceService.7
            public void onConfigChange(String file, String name) {
                if (SystemDefenceService.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(SystemDefenceService.TAG, "onConfigChange file:" + file + ",name=" + name);
                }
                if (SystemDefenceService.this.mConfigurationManager == null) {
                    if (SystemDefenceService.this.IS_LOG_CTRL_OPEN) {
                        VSlog.i(SystemDefenceService.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                SystemDefenceService.this.mHandler.post(new Runnable() { // from class: com.vivo.services.systemdefence.SystemDefenceService.7.1
                    @Override // java.lang.Runnable
                    public void run() {
                        SystemDefenceService.this.mNeteaseGameRatioPolicyList = SystemDefenceService.this.mConfigurationManager.getContentValuesList(SystemDefenceService.SYSTEMDEFENCE_CONFIG_FILE, SystemDefenceService.NETEASEGAMERATIO_POLICY);
                    }
                });
            }
        };
        this.useArt2AppListObserver = new ConfigurationObserver() { // from class: com.vivo.services.systemdefence.SystemDefenceService.8
            public void onConfigChange(String file, String name) {
                if (SystemDefenceService.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(SystemDefenceService.TAG, "onConfigChange file: " + file + ", name = " + name);
                }
                if (SystemDefenceService.this.mConfigurationManager == null) {
                    if (SystemDefenceService.this.IS_LOG_CTRL_OPEN) {
                        VSlog.i(SystemDefenceService.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                SystemDefenceService.this.mHandler.post(new Runnable() { // from class: com.vivo.services.systemdefence.SystemDefenceService.8.1
                    @Override // java.lang.Runnable
                    public void run() {
                        SystemDefenceService.this.mUseArt2AppStringList = SystemDefenceService.this.mConfigurationManager.getStringList(SystemDefenceService.SYSTEMDEFENCE_CONFIG_LIST_FILE, SystemDefenceService.USE_ART2_APP_LIST);
                        SystemDefenceService.this.updateUseArt2AppList();
                        if (!SystemProperties.get("sys.vivo.zygote_v64", "").equals("true") && !SystemDefenceService.this.mUseArt2AppStringList.getValues().equals(SystemDefenceService.this.mOldUseArt2AppStringList.getValues())) {
                            VSlog.i(SystemDefenceService.TAG, "If the 14.0 ART is not started, than start it!");
                            SystemProperties.set("sys.vivo.zygote_v64", "true");
                        }
                        SystemDefenceService.this.mOldUseArt2AppStringList = SystemDefenceService.this.mUseArt2AppStringList;
                    }
                });
            }
        };
        if (this.IS_LOG_CTRL_OPEN) {
            VSlog.i(TAG, "SystemDefenceService inital..");
        }
        this.mContext = context;
        this.mHandlerThread.start();
        this.mHandler = new SystemDefenceHandler(this.mHandlerThread.getLooper());
        this.mVivoFrameworkFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.systemdefence.SystemDefenceService.3
            @Override // java.lang.Runnable
            public void run() throws NumberFormatException {
                if (SystemDefenceService.this.mVivoFrameworkFactory != null) {
                    SystemDefenceService.this.mConfigurationManager = SystemDefenceService.this.mVivoFrameworkFactory.getConfigurationManager();
                    SystemDefenceService.this.initAndRegistSwitch();
                    SystemDefenceService.this.initAndRegistStringList();
                    SystemDefenceService.this.updateSwitchConfig();
                    SystemDefenceService.this.updateSystemDefenceStringList();
                    SystemDefenceService.this.updateUseArt2AppList();
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initAndRegistSwitch() {
        this.mSwitchValuesList = this.mConfigurationManager.getContentValuesList(SYSTEMDEFENCE_CONFIG_FILE, SYSTEMDEFENCE_SWITCH);
        this.mConfigurationManager.registerObserver(this.mSwitchValuesList, this.mSwitchObserver);
        this.mNeteaseGameRatioPolicyList = this.mConfigurationManager.getContentValuesList(SYSTEMDEFENCE_CONFIG_FILE, NETEASEGAMERATIO_POLICY);
        this.mConfigurationManager.registerObserver(this.mNeteaseGameRatioPolicyList, this.mNeteaseGameRatioPolicyObserver);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initAndRegistStringList() throws NumberFormatException {
        this.systemDefenceFlags = this.mConfigurationManager.getStringList(SYSTEMDEFENCE_CONFIG_LIST_FILE, SYSTEMDEFENCE_FLAGS);
        this.mConfigurationManager.registerObserver(this.systemDefenceFlags, this.systemDefenceFlagsObserver);
        udpateSystemDefenceFlagsToSettings();
        this.mNeteaseGameRatioModelsStringList = this.mConfigurationManager.getStringList(SYSTEMDEFENCE_CONFIG_LIST_FILE, NETEASEGAMERATIO_MODELS);
        this.mConfigurationManager.registerObserver(this.mNeteaseGameRatioModelsStringList, this.mNeteaseGameRatioModelsObserver);
        this.mUseArt2AppStringList = this.mConfigurationManager.getStringList(SYSTEMDEFENCE_CONFIG_LIST_FILE, USE_ART2_APP_LIST);
        this.mConfigurationManager.registerObserver(this.mUseArt2AppStringList, this.useArt2AppListObserver);
        this.mOldUseArt2AppStringList = this.mUseArt2AppStringList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSystemDefenceStringList() {
        updateNeteaseGameRatioModels();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSwitchConfig() {
        try {
            if (this.mSwitchValuesList != null) {
                VSlog.i(TAG, "updateSwitchConfig...");
                this.isNeteaseGameRatioEnable = this.mSwitchValuesList.getValue(SWITCH_NETEASEGMAERATIO) != null ? Boolean.parseBoolean(this.mSwitchValuesList.getValue(SWITCH_NETEASEGMAERATIO)) : true;
                if (this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(TAG, "  isNeteaseGameRatioEnable:" + this.isNeteaseGameRatioEnable);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateUseArt2AppList() {
        try {
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateUseArt2AppList..");
            }
            synchronized (this.mUseArt2AppList) {
                if (this.mUseArt2AppStringList != null) {
                    VSlog.i(TAG, "updateUseArt2AppList getValues = " + this.mUseArt2AppStringList.getValues());
                    this.mUseArt2AppList = this.mUseArt2AppStringList.getValues().size() > 0 ? this.mUseArt2AppStringList.getValues() : this.mUseArt2AppList;
                }
            }
            if (this.IS_LOG_CTRL_OPEN) {
                for (String name : this.mUseArt2AppList) {
                    VSlog.i(TAG, "name = " + name);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void udpateSystemDefenceFlagsToSettings() throws NumberFormatException {
        int flagsInt;
        try {
            if (this.mConfigurationManager != null) {
                this.systemDefenceFlags = this.mConfigurationManager.getStringList(SYSTEMDEFENCE_CONFIG_LIST_FILE, SYSTEMDEFENCE_FLAGS);
            }
            if (this.systemDefenceFlags != null && this.systemDefenceFlags.getValues().size() > 0) {
                String flagsString = (String) this.systemDefenceFlags.getValues().get(0);
                flagsInt = Integer.parseInt(flagsString);
                VSlog.d(TAG, "udpateSystemDefenceFlagsToSettings from config flagsString=" + flagsString + ", flagsInt=" + flagsInt);
            } else {
                flagsInt = -1;
                VSlog.d(TAG, "udpateSystemDefenceFlagsToSettings no config found, use default flagsInt=-1");
            }
            Settings.System.putInt(this.mContext.getContentResolver(), "sys_def_flags", flagsInt);
        } catch (Exception e) {
            VSlog.d(TAG, "udpateSystemDefenceFlagsToSettings got an Exception: " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNeteaseGameRatioModels() {
        try {
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateNeteaseGameRatioModels..");
            }
            if (this.mNeteaseGameRatioModelsStringList != null) {
                VSlog.i(TAG, "updateNeteaseGameRatioModels getValues=" + this.mNeteaseGameRatioModelsStringList.getValues());
                this.mNeteaseGameRatioModelsList = this.mNeteaseGameRatioModelsStringList.getValues().size() > 0 ? this.mNeteaseGameRatioModelsStringList.getValues() : this.mNeteaseGameRatioModelsList;
            }
            if (this.IS_LOG_CTRL_OPEN) {
                for (String model : this.mNeteaseGameRatioModelsList) {
                    VSlog.i(TAG, "model= " + model);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean isNeteaseGameRatioEnable() {
        return this.isNeteaseGameRatioEnable;
    }

    public boolean isNeteaseGameRatioModel() {
        return this.mNeteaseGameRatioModelsList.contains(Build.MODEL);
    }

    public float getNeteaseGameRatio(String pkgName) {
        if (!this.mNeteaseGameRatioPolicyList.isEmpty() && this.mNeteaseGameRatioPolicyList.getValue(pkgName) != null) {
            return Float.parseFloat(this.mNeteaseGameRatioPolicyList.getValue(pkgName));
        }
        if (this.mNeteaseGamgeRatioMap.containsKey(pkgName)) {
            return this.mNeteaseGamgeRatioMap.get(pkgName).floatValue();
        }
        if (pkgName != null) {
            if (pkgName.contains("com.netease.xy3d") || pkgName.contains("com.netease.g67") || pkgName.contains("com.netease.tank") || pkgName.contains("com.netease.aceracer")) {
                return 1.513f;
            }
            return 0.0f;
        }
        return 0.0f;
    }

    public boolean isUseArt2(String pkgName) {
        return this.mUseArt2AppList.contains(pkgName);
    }

    public List<String> getUseArt2AppList() {
        return this.mUseArt2AppList;
    }

    private void recordEventToEpm(int exeType, int subType, String packageName, String reason) {
        try {
            ContentValues cv = new ContentValues();
            cv.put("level", (Integer) 5);
            cv.put(VivoMediaMetricsHWContent.EPM_EventData.SUBTYPE, Integer.valueOf(subType));
            cv.put(VivoMediaMetricsHWContent.EPM_EventData.EXPOSE, packageName);
            cv.put("trouble", (Integer) 0);
            if (reason != null) {
                cv.put("reason", reason);
            }
            VSlog.i(TAG, "recordEventToEpm=" + cv.toString());
            ExceptionPolicyManager.getInstance().recordEvent(exeType, System.currentTimeMillis(), cv);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void onSetActivityResumed(String packageName, String recordInfo, int pid, ApplicationInfo appInfo) throws IllegalAccessException, NoSuchMethodException, ClassNotFoundException, SecurityException, IllegalArgumentException, InvocationTargetException {
        VSlog.i(TAG, "onSetActivityResumed=" + packageName + "  recordInfo=" + recordInfo + "  pid=" + pid);
        if ("com.tencent.mm".equals(packageName) && recordInfo != null && recordInfo.contains("DBRecoveryUI")) {
            VSlog.i(TAG, "Wechat EnMicroMsg.db corrupt,notify user modify.");
            reportDBCorrupt("Wechat", "EnMicroMsg.db", 2, packageName);
        } else if ("com.tencent.mobileqq".equals(packageName) && recordInfo != null && recordInfo.contains("DBFixDialogActivity")) {
            VSlog.i(TAG, "QQ QQ.db corrupt,notify user modify.");
            reportDBCorrupt("QQ", "QQ.db", 1, packageName);
        }
    }

    private void reportDBCorrupt(String appName, String dbName, int subType, String packageName) throws IllegalAccessException, NoSuchMethodException, ClassNotFoundException, SecurityException, IllegalArgumentException, InvocationTargetException {
        execRunShellWithResult(buildCmdString(appName, dbName));
        recordEventToEpm(42, subType, packageName, null);
    }

    private String buildCmdString(String moduleName, String dbName) {
        String timestamps = new SimpleDateFormat("yyyy-MM-dd-HH:mm:ss").format(Long.valueOf(System.currentTimeMillis()));
        String ret = "aTBNVJgAq/pMbJhXJigdWAkfKWG3B76Ae2K8KCexm1gFlDcMId46GfaKQQZgwyzQhnlyh9QWYBEM+EpjWhJLx4fffx0FSrgrR9tTUNSUuVG9CIW2hDxMAqZBYjPI+0BsaenT1AIbuGaCyRb4MjKKvd3mpk4aYJQNwKQ1t/UEf/Lf821XvVHf7seGsTxf1uoxHw6d7Wlxeto9FbFxhXXgCVpW4sE0mUekyhD46AgEqP24R9tzHRISAboZehi7Pz3SlhgWhcOrJ/sxRfhVpYY3Bhyho0dQ5+6kXC5rT8/W9qMW14yD4tEK44dpZyMw+0KoVtGNyeLFiYBZ+ShYIIWAqA==?" + moduleName + "?" + dbName + "?" + timestamps;
        return ret;
    }

    private String execRunShellWithResult(String cmd) throws IllegalAccessException, NoSuchMethodException, ClassNotFoundException, SecurityException, IllegalArgumentException, InvocationTargetException {
        String result = "";
        try {
            Class<?> ServiceManager = Class.forName("android.os.ServiceManager");
            Method getService = ServiceManager.getMethod("getService", String.class);
            Object service = getService.invoke(ServiceManager, "vivo_daemon.service");
            Class<?> VivoDmServiceProxy = Class.forName("com.vivo.services.daemon.VivoDmServiceProxy");
            Method asInterface = VivoDmServiceProxy.getMethod("asInterface", IBinder.class);
            Object dmService = asInterface.invoke(VivoDmServiceProxy, service);
            Method runShell = VivoDmServiceProxy.getMethod("runShellWithResult", String.class);
            result = (String) runShell.invoke(dmService, cmd);
            VSlog.d(TAG, "execRunShellWithResult result: " + result);
            return result;
        } catch (Exception e) {
            VSlog.e(TAG, "execRunShellWithResult get vivo_daemon.service failed: " + e);
            return result;
        }
    }

    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        String opt;
        if (DumpUtils.checkDumpPermission(this.mContext, TAG, pw)) {
            int opti = 0;
            while (opti < args.length && (opt = args[opti]) != null && opt.length() > 0 && opt.charAt(0) == '-') {
                opti++;
                if ("--clear".equals(opt)) {
                    synchronized (this.mUseArt2AppList) {
                        this.mUseArt2AppList.clear();
                    }
                } else if ("--update".equals(opt)) {
                    updateUseArt2AppList();
                } else if ("--add".equals(opt)) {
                    String packageName = args[opti];
                    synchronized (this.mUseArt2AppList) {
                        if (!this.mUseArt2AppList.contains(packageName)) {
                            this.mUseArt2AppList.add(packageName);
                            if (!SystemProperties.get("sys.vivo.zygote_v64", "").equals("true")) {
                                SystemProperties.set("sys.vivo.zygote_v64", "true");
                            }
                        }
                    }
                } else if ("--remove".equals(opt)) {
                    String packageName2 = args[opti];
                    synchronized (this.mUseArt2AppList) {
                        if (this.mUseArt2AppList.contains(packageName2)) {
                            this.mUseArt2AppList.remove(packageName2);
                        }
                    }
                } else {
                    continue;
                }
            }
            pw.println("isNeteaseGameRatioEnable:" + this.isNeteaseGameRatioEnable);
            pw.println("mNeteaseGameRatioModelsStringList:" + this.mNeteaseGameRatioModelsStringList);
            pw.println("mNeteaseGameRatioPolicyList:" + this.mNeteaseGameRatioPolicyList);
            pw.println("mUseArt2AppStringList:" + this.mUseArt2AppStringList);
            pw.println("mUseArt2AppList:" + this.mUseArt2AppList);
        }
    }
}
