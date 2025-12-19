package com.android.server.wm;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.FtDeviceInfo;
import com.android.server.policy.IVivoRatioControllerUtils;
import com.vivo.services.gfxdisp.VivoGfxDisplayService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.StringList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoWmsConfigManager {
    public static final String FOLDABLE_EXPANDLANDFULL_APPLIST = "foldable_expandlandfull_applist";
    public static final String FUN_FLIP_ROTATION_LIST = "flip_rotation_list";
    public static final String FUN_FOLDABLE_ROTATION_LIST = "foldable_rotation_list";
    public static final String FUN_FOLD_ADAPTIVE_APP_NOT_IN_LAB = "fold_adaptive_app_not_in_lab";
    public static final String FUN_FOLD_ADAPTIVE_SCREEN_APP_LIST = "fold_adaptive_screen_app_list";
    public static final String FUN_FOLD_CAMERA_NOT_ROTATE = "fold_camera_not_rotate";
    public static final String FUN_FOLD_ROTATE_NOT_RELAUNCH_LIST = "fold_rotate_not_relaunch_list";
    public static final String FUN_FOLD_ROTATE_RELAUNCH_LIST = "fold_rotate_relaunch_list";
    public static final String FUN_FOLD_STATE_CHANGE_APP_REBOOT_LIST = "fold_state_change_app_reboot_list";
    public static final String FUN_FOLD_STATE_CHANGE_SKIP_ACTIVITY_RELAUNCH_LIST = "fold_state_change_skip_activity_relaunch_list";
    public static final String FUN_FOLD_STATE_CHANGE_SKIP_RELAUNCH_LIST = "fold_state_change_skip_relaunch_list";
    public static final String FUN_PAD_CAMERA_NOT_ROTATE = "pad_camera_not_rotate";
    public static final String FUN_PAD_ROTATION_CHANGE_SKIP_RELAUNCH_LIST = "pad_rotation_change_skip_relaunch_list";
    public static final String FUN_PAD_ROTATION_FORCE_PORT_LIST = "pad_rotation_force_port_list";
    public static final String FUN_PAD_ROTATION_LIST = "pad_rotation_list";
    public static final String LIB_APP_NOT_IN_WHITELIST = "lib_app_not_in_whitelist";
    private static final String TAG = "WmsConfigManager";
    public static final String WMS_CONFIG_STRING_LIST_FILE = "wms_config_string_list.xml";
    private AbsConfigurationManager mConfigurationManager;
    private Context mContext;
    private StringList mOnlineCameraNotRotateList;
    private StringList mOnlineFlipRotationAppList;
    private StringList mOnlineFoldAdaptiveScreenList;
    private StringList mOnlineFoldRebootList;
    private StringList mOnlineFoldRotateNotRelaunchAppList;
    private StringList mOnlineFoldRotateRelaunchAppList;
    private StringList mOnlineFoldStateChangeSkipActivityRelaunchList;
    private StringList mOnlineFoldStateChangeSkipRelaunchList;
    private StringList mOnlineFoldableRotationAppList;
    private StringList mOnlineLandFullAppList;
    private StringList mOnlinePadCameraNotRotateList;
    private StringList mOnlinePadRotationAppList;
    private StringList mOnlinePadRotationChangeSkipRelaunchList;
    private StringList mOnlinePadRotationForcePortList;
    private VivoWmsConfigLoader mVivoWmsConfigLoader;
    private static boolean isFoldableDevice = IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT;
    private static boolean isHoldScreenDevice = IVivoRatioControllerUtils.HOLE_SCREEN_SUPPORT;
    private static boolean isFlipDevice = "flip".equals(FtDeviceInfo.getDeviceType());
    private static boolean isPadDevice = "tablet".equals(FtDeviceInfo.getDeviceType());
    private static VivoWmsConfigManager mInstance = null;
    private static final boolean IS_FLIP_DEVICE = "flip".equals(FtDeviceInfo.getDeviceType());
    private final Object mLock = new Object();
    private ContentResolver mContentResolver = null;
    private List<String> mSupportFoldableRotationAppList = new ArrayList();
    private List<String> mSupportFoldStateChangeSkipRelaunchList = new ArrayList();
    private List<String> mSupportCameraNotRotateList = new ArrayList();
    private List<String> mSupportFlipRotationAppList = new ArrayList();
    private List<String> mSupportPadRotationAppList = new ArrayList();
    private List<String> mSupportFoldRotateRelaunchAppList = new ArrayList();
    private List<String> mSupportFoldRotateNotRelaunchAppList = new ArrayList();
    private List<String> mSupportPadCameraNotRotateList = new ArrayList();
    private ConfigurationObserver mFoldableRotationObserver = new ConfigurationObserver() { // from class: com.android.server.wm.VivoWmsConfigManager.2
        public void onConfigChange(String file, String name) {
            try {
                if (VivoWmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.e(VivoWmsConfigManager.TAG, "configurationManager is null");
                } else {
                    VivoWmsConfigManager.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.2.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoWmsConfigManager.this.updateFoldableRotationAppList();
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };
    private ConfigurationObserver mFoldStateChangeSkipRelaunchObserver = new ConfigurationObserver() { // from class: com.android.server.wm.VivoWmsConfigManager.3
        public void onConfigChange(String file, String name) {
            try {
                if (VivoWmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.e(VivoWmsConfigManager.TAG, "configurationManager is null");
                } else {
                    VivoWmsConfigManager.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.3.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoWmsConfigManager.this.updateFoldStateChangeSkipRelaunchList();
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };
    private ConfigurationObserver mCameraNotRotateObserver = new ConfigurationObserver() { // from class: com.android.server.wm.VivoWmsConfigManager.4
        public void onConfigChange(String file, String name) {
            try {
                if (VivoWmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.e(VivoWmsConfigManager.TAG, "configurationManager is null");
                } else {
                    VivoWmsConfigManager.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.4.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoWmsConfigManager.this.updateCameraNotRotateList();
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };
    private ConfigurationObserver mFlipRotationObserver = new ConfigurationObserver() { // from class: com.android.server.wm.VivoWmsConfigManager.5
        public void onConfigChange(String file, String name) {
            try {
                if (VivoWmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.e(VivoWmsConfigManager.TAG, "configurationManager is null");
                } else {
                    VivoWmsConfigManager.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.5.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoWmsConfigManager.this.updateFlipRotationAppList();
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };
    private final ConfigurationObserver mPadRotationObserver = new ConfigurationObserver() { // from class: com.android.server.wm.VivoWmsConfigManager.6
        public void onConfigChange(String file, String name) {
            try {
                if (VivoWmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.e(VivoWmsConfigManager.TAG, "configurationManager is null");
                } else {
                    VivoWmsConfigManager.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.6.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoWmsConfigManager.this.updatePadRotationAppList();
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };
    private ConfigurationObserver mFoldRotateRelaunchObserver = new ConfigurationObserver() { // from class: com.android.server.wm.VivoWmsConfigManager.7
        public void onConfigChange(String file, String name) {
            try {
                if (VivoWmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.e(VivoWmsConfigManager.TAG, "configurationManager is null");
                } else {
                    VivoWmsConfigManager.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.7.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoWmsConfigManager.this.updateFoldRotateRelaunchAppList();
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };
    private ConfigurationObserver mFoldRotateNotRelaunchObserver = new ConfigurationObserver() { // from class: com.android.server.wm.VivoWmsConfigManager.8
        public void onConfigChange(String file, String name) {
            try {
                if (VivoWmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.e(VivoWmsConfigManager.TAG, "configurationManager is null");
                } else {
                    VivoWmsConfigManager.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.8.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoWmsConfigManager.this.updateFoldRotateNotRelaunchAppList();
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };
    private ConfigurationObserver mPadCameraNotRotateObserver = new ConfigurationObserver() { // from class: com.android.server.wm.VivoWmsConfigManager.9
        public void onConfigChange(String file, String name) {
            try {
                if (VivoWmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.e(VivoWmsConfigManager.TAG, "configurationManager is null");
                } else {
                    VivoWmsConfigManager.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.9.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoWmsConfigManager.this.updatePadCameraNotRotateList();
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };
    private List<String> mSupportFoldRebootList = new ArrayList();
    private ConfigurationObserver mFoldRebootListObserver = new ConfigurationObserver() { // from class: com.android.server.wm.VivoWmsConfigManager.10
        public void onConfigChange(String file, String name) {
            try {
                if (VivoWmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.e(VivoWmsConfigManager.TAG, "configurationManager is null");
                } else {
                    VivoWmsConfigManager.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.10.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoWmsConfigManager.this.updateFoldRebootList();
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };
    private List<String> mSupportLandFullAppList = new ArrayList();
    private ConfigurationObserver mLandFullAppListObserver = new ConfigurationObserver() { // from class: com.android.server.wm.VivoWmsConfigManager.11
        public void onConfigChange(String file, String name) {
            try {
                if (VivoWmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.e(VivoWmsConfigManager.TAG, "configurationManager is null");
                } else {
                    VivoWmsConfigManager.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.11.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoWmsConfigManager.this.updateLandFullAppList();
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };
    private int mCurrentUserId = 0;
    private List<String> mSupportFoldAdaptiveScreenList = new ArrayList();
    private List<String> mAdaptiveAppNotInLabList = new ArrayList();
    private HashMap<String, VivoGfxDisplayService.UidCot> mLocalFoldAdaptiveAppInfoList = new HashMap<>();
    private HashMap<String, VivoGfxDisplayService.UidCot> mOnlineFoldAdaptiveAppInfoList = new HashMap<>();
    private Handler mHandler;
    private ContentObserver mLauncherLibAppObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.wm.VivoWmsConfigManager.12
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri, int userId) {
            VSlog.d(VivoWmsConfigManager.TAG, "mLauncherLibAppObserver onChange:" + selfChange + " uri: " + uri + " userId:" + userId);
            Settings.System.getUriFor(VivoWmsConfigManager.LIB_APP_NOT_IN_WHITELIST);
            String extAppList = Settings.System.getString(VivoWmsConfigManager.this.mContext.getContentResolver(), VivoWmsConfigManager.LIB_APP_NOT_IN_WHITELIST);
            if (extAppList != null) {
                String[] list = extAppList.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                synchronized (VivoWmsConfigManager.this.mLock) {
                    for (String s : list) {
                        VSlog.d(VivoWmsConfigManager.TAG, "lib_app_not_in_whitelist app = " + s);
                        VivoGfxDisplayService.UidCot uc = new VivoGfxDisplayService.UidCot();
                        uc.appDensity = DisplayMetrics.DENSITY_DEVICE_STABLE;
                        uc.displayDensityArray.put(1, Integer.valueOf(uc.appDensity * 2));
                        VivoWmsConfigManager.this.mLocalFoldAdaptiveAppInfoList.put(s, uc);
                    }
                    if (VivoWmsConfigManager.this.mOnlineFoldAdaptiveAppInfoList != null && VivoWmsConfigManager.this.mOnlineFoldAdaptiveAppInfoList.size() > 0) {
                        VivoGfxDisplayService.getInstance(VivoWmsConfigManager.this.mContext).onLocalFoldAdaptiveAppInfoListUpdate(VivoWmsConfigManager.this.mOnlineFoldAdaptiveAppInfoList);
                    } else {
                        VivoGfxDisplayService.getInstance(VivoWmsConfigManager.this.mContext).onLocalFoldAdaptiveAppInfoListUpdate(VivoWmsConfigManager.this.mLocalFoldAdaptiveAppInfoList);
                    }
                }
            }
        }
    };
    private ConfigurationObserver mFoldAdaptiveObserver = new ConfigurationObserver() { // from class: com.android.server.wm.VivoWmsConfigManager.13
        public void onConfigChange(String file, String name) {
            try {
                if (VivoWmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.e(VivoWmsConfigManager.TAG, "configurationManager is null");
                } else {
                    VivoWmsConfigManager.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.13.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoWmsConfigManager.this.updateFoldAdaptiveList();
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };
    BroadcastReceiver mUserSwitchReceiver = new BroadcastReceiver() { // from class: com.android.server.wm.VivoWmsConfigManager.14
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if ("android.intent.action.USER_SWITCHED".equals(intent.getAction())) {
                int newUserId = ActivityManager.getCurrentUser();
                VSlog.d(VivoWmsConfigManager.TAG, "userchage CurrentUser = " + VivoWmsConfigManager.this.mCurrentUserId + " newUserId = " + newUserId);
                if (VivoWmsConfigManager.this.mCurrentUserId != newUserId) {
                    VivoWmsConfigManager.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.14.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoWmsConfigManager.this.updateFoldAdaptiveList();
                        }
                    });
                    VivoWmsConfigManager.this.mCurrentUserId = newUserId;
                }
            }
        }
    };
    private List<String> mPadRotationChangeSkipRelaunchList = new ArrayList();
    private List<String> mPadRotationForcePortList = new ArrayList();
    private List<String> mFoldStateChangeSkipActivityRelaunchList = new ArrayList();
    private ConfigurationObserver mPadRotationChangeSkipRelaunchListObserver = new ConfigurationObserver() { // from class: com.android.server.wm.VivoWmsConfigManager.15
        public void onConfigChange(String file, String name) {
            try {
                if (VivoWmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.e(VivoWmsConfigManager.TAG, "configurationManager is null");
                } else {
                    VivoWmsConfigManager.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.15.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoWmsConfigManager.this.updatePadRotationChangeSkipRelaunchList();
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };
    private ConfigurationObserver mPadRotationForcePortListObserver = new ConfigurationObserver() { // from class: com.android.server.wm.VivoWmsConfigManager.16
        public void onConfigChange(String file, String name) {
            try {
                if (VivoWmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.e(VivoWmsConfigManager.TAG, "configurationManager is null");
                } else {
                    VivoWmsConfigManager.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.16.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoWmsConfigManager.this.updatePadRotationForcePortList();
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };
    private ConfigurationObserver mFoldStateChangeSkipActivityRelaunchListObserver = new ConfigurationObserver() { // from class: com.android.server.wm.VivoWmsConfigManager.17
        public void onConfigChange(String file, String name) {
            try {
                if (VivoWmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.e(VivoWmsConfigManager.TAG, "configurationManager is null");
                } else {
                    VivoWmsConfigManager.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.17.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoWmsConfigManager.this.updateFoldStateChangeSkipActivityRelaunchList();
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };
    private VivoFrameworkFactory mVivoFrameworkFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();

    public static synchronized VivoWmsConfigManager getInstance() {
        VivoWmsConfigManager vivoWmsConfigManager;
        synchronized (VivoWmsConfigManager.class) {
            if (mInstance == null) {
                mInstance = new VivoWmsConfigManager();
            }
            vivoWmsConfigManager = mInstance;
        }
        return vivoWmsConfigManager;
        return vivoWmsConfigManager;
    }

    VivoWmsConfigManager() {
        if (this.mVivoFrameworkFactory != null) {
            this.mConfigurationManager = this.mVivoFrameworkFactory.getConfigurationManager();
        }
    }

    public void init(Context context) {
        this.mContext = context;
        this.mVivoWmsConfigLoader = new VivoWmsConfigLoader(context);
        this.mHandler = WmsConfigThread.getHandler();
        this.mContentResolver = this.mContext.getContentResolver();
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsConfigManager.1
            @Override // java.lang.Runnable
            public void run() {
                synchronized (VivoWmsConfigManager.this.mLock) {
                    if (VivoWmsConfigManager.this.mVivoWmsConfigLoader != null) {
                        VivoWmsConfigManager.this.mVivoWmsConfigLoader.loadLocalConfig();
                    }
                }
                VivoWmsConfigManager.this.updateWMSConfig();
            }
        });
    }

    private String getLocalConfigDir() {
        return "/system/etc";
    }

    private String getOnlineConfigDir() {
        return "/data/bbkcore/";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateWMSConfig() {
        if (this.mConfigurationManager == null) {
            return;
        }
        if (isFoldableDevice) {
            updateFoldableRotationAppList();
            this.mConfigurationManager.registerObserver(this.mOnlineFoldableRotationAppList, this.mFoldableRotationObserver);
            updateFoldStateChangeSkipRelaunchList();
            this.mConfigurationManager.registerObserver(this.mOnlineFoldStateChangeSkipRelaunchList, this.mFoldStateChangeSkipRelaunchObserver);
            updateCameraNotRotateList();
            this.mConfigurationManager.registerObserver(this.mOnlineCameraNotRotateList, this.mCameraNotRotateObserver);
            updateFoldRotateRelaunchAppList();
            this.mConfigurationManager.registerObserver(this.mOnlineFoldRotateRelaunchAppList, this.mFoldRotateRelaunchObserver);
            updateFoldRotateNotRelaunchAppList();
            this.mConfigurationManager.registerObserver(this.mOnlineFoldRotateNotRelaunchAppList, this.mFoldRotateNotRelaunchObserver);
            updateFoldRebootList();
            this.mConfigurationManager.registerObserver(this.mOnlineFoldRebootList, this.mFoldRebootListObserver);
            updateLandFullAppList();
            this.mConfigurationManager.registerObserver(this.mOnlineLandFullAppList, this.mLandFullAppListObserver);
            updateFoldStateChangeSkipActivityRelaunchList();
            this.mConfigurationManager.registerObserver(this.mOnlineFoldStateChangeSkipActivityRelaunchList, this.mFoldStateChangeSkipActivityRelaunchListObserver);
        }
        if (isFlipDevice) {
            updateFlipRotationAppList();
            this.mConfigurationManager.registerObserver(this.mOnlineFlipRotationAppList, this.mFlipRotationObserver);
        }
        if (this.mConfigurationManager != null && IS_FLIP_DEVICE) {
            updateFoldAdaptiveList();
            this.mConfigurationManager.registerObserver(this.mOnlineFoldAdaptiveScreenList, this.mFoldAdaptiveObserver);
            IntentFilter filter = new IntentFilter("android.intent.action.USER_SWITCHED");
            this.mContext.registerReceiver(this.mUserSwitchReceiver, filter, 2);
        }
        if (isPadDevice) {
            updatePadRotationAppList();
            this.mConfigurationManager.registerObserver(this.mOnlinePadRotationAppList, this.mPadRotationObserver);
            updatePadCameraNotRotateList();
            this.mConfigurationManager.registerObserver(this.mOnlinePadCameraNotRotateList, this.mPadCameraNotRotateObserver);
            updateFoldRotateRelaunchAppList();
            this.mConfigurationManager.registerObserver(this.mOnlineFoldRotateRelaunchAppList, this.mFoldRotateRelaunchObserver);
            updateFoldRotateNotRelaunchAppList();
            this.mConfigurationManager.registerObserver(this.mOnlineFoldRotateNotRelaunchAppList, this.mFoldRotateNotRelaunchObserver);
            updatePadRotationChangeSkipRelaunchList();
            this.mConfigurationManager.registerObserver(this.mOnlinePadRotationChangeSkipRelaunchList, this.mPadRotationChangeSkipRelaunchListObserver);
            updatePadRotationForcePortList();
            this.mConfigurationManager.registerObserver(this.mOnlinePadRotationForcePortList, this.mPadRotationForcePortListObserver);
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:6:0x000a  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public java.util.List<java.lang.String> getSupportFunctionList(java.lang.String r3) {
        /*
            r2 = this;
            java.lang.Object r0 = r2.mLock
            monitor-enter(r0)
            int r1 = r3.hashCode()     // Catch: java.lang.Throwable -> L8e
            switch(r1) {
                case -1209646859: goto L58;
                case -1128145389: goto L4d;
                case -129120165: goto L42;
                case 252864621: goto L37;
                case 401456945: goto L2c;
                case 832041413: goto L21;
                case 918206810: goto L16;
                case 948559075: goto Lb;
                default: goto La;
            }     // Catch: java.lang.Throwable -> L8e
        La:
            goto L63
        Lb:
            java.lang.String r1 = "fold_camera_not_rotate"
            boolean r1 = r3.equals(r1)     // Catch: java.lang.Throwable -> L8e
            if (r1 == 0) goto La
            r1 = 2
            goto L64
        L16:
            java.lang.String r1 = "fold_state_change_skip_relaunch_list"
            boolean r1 = r3.equals(r1)     // Catch: java.lang.Throwable -> L8e
            if (r1 == 0) goto La
            r1 = 1
            goto L64
        L21:
            java.lang.String r1 = "fold_rotate_not_relaunch_list"
            boolean r1 = r3.equals(r1)     // Catch: java.lang.Throwable -> L8e
            if (r1 == 0) goto La
            r1 = 6
            goto L64
        L2c:
            java.lang.String r1 = "fold_rotate_relaunch_list"
            boolean r1 = r3.equals(r1)     // Catch: java.lang.Throwable -> L8e
            if (r1 == 0) goto La
            r1 = 5
            goto L64
        L37:
            java.lang.String r1 = "flip_rotation_list"
            boolean r1 = r3.equals(r1)     // Catch: java.lang.Throwable -> L8e
            if (r1 == 0) goto La
            r1 = 3
            goto L64
        L42:
            java.lang.String r1 = "foldable_rotation_list"
            boolean r1 = r3.equals(r1)     // Catch: java.lang.Throwable -> L8e
            if (r1 == 0) goto La
            r1 = 0
            goto L64
        L4d:
            java.lang.String r1 = "pad_rotation_list"
            boolean r1 = r3.equals(r1)     // Catch: java.lang.Throwable -> L8e
            if (r1 == 0) goto La
            r1 = 4
            goto L64
        L58:
            java.lang.String r1 = "pad_camera_not_rotate"
            boolean r1 = r3.equals(r1)     // Catch: java.lang.Throwable -> L8e
            if (r1 == 0) goto La
            r1 = 7
            goto L64
        L63:
            r1 = -1
        L64:
            switch(r1) {
                case 0: goto L88;
                case 1: goto L84;
                case 2: goto L80;
                case 3: goto L7c;
                case 4: goto L78;
                case 5: goto L74;
                case 6: goto L70;
                case 7: goto L6c;
                default: goto L67;
            }     // Catch: java.lang.Throwable -> L8e
        L67:
            java.util.List r1 = java.util.Collections.emptyList()     // Catch: java.lang.Throwable -> L8e
            goto L8c
        L6c:
            java.util.List<java.lang.String> r1 = r2.mSupportPadCameraNotRotateList     // Catch: java.lang.Throwable -> L8e
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8e
            return r1
        L70:
            java.util.List<java.lang.String> r1 = r2.mSupportFoldRotateNotRelaunchAppList     // Catch: java.lang.Throwable -> L8e
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8e
            return r1
        L74:
            java.util.List<java.lang.String> r1 = r2.mSupportFoldRotateRelaunchAppList     // Catch: java.lang.Throwable -> L8e
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8e
            return r1
        L78:
            java.util.List<java.lang.String> r1 = r2.mSupportPadRotationAppList     // Catch: java.lang.Throwable -> L8e
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8e
            return r1
        L7c:
            java.util.List<java.lang.String> r1 = r2.mSupportFlipRotationAppList     // Catch: java.lang.Throwable -> L8e
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8e
            return r1
        L80:
            java.util.List<java.lang.String> r1 = r2.mSupportCameraNotRotateList     // Catch: java.lang.Throwable -> L8e
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8e
            return r1
        L84:
            java.util.List<java.lang.String> r1 = r2.mSupportFoldStateChangeSkipRelaunchList     // Catch: java.lang.Throwable -> L8e
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8e
            return r1
        L88:
            java.util.List<java.lang.String> r1 = r2.mSupportFoldableRotationAppList     // Catch: java.lang.Throwable -> L8e
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8e
            return r1
        L8c:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8e
            return r1
        L8e:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8e
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoWmsConfigManager.getSupportFunctionList(java.lang.String):java.util.List");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFoldableRotationAppList() {
        this.mOnlineFoldableRotationAppList = this.mConfigurationManager.getStringList(getOnlineConfigDir() + "/" + WMS_CONFIG_STRING_LIST_FILE, FUN_FOLDABLE_ROTATION_LIST);
        synchronized (this.mLock) {
            try {
                this.mSupportFoldableRotationAppList.clear();
                if (this.mOnlineFoldableRotationAppList != null && this.mOnlineFoldableRotationAppList.getValues() != null && this.mOnlineFoldableRotationAppList.getValues().size() > 0) {
                    this.mSupportFoldableRotationAppList = this.mOnlineFoldableRotationAppList.getValues();
                } else {
                    this.mSupportFoldableRotationAppList = this.mVivoWmsConfigLoader.getLocalFunctionList(FUN_FOLDABLE_ROTATION_LIST);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "load rotation data failed", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFoldStateChangeSkipRelaunchList() {
        this.mOnlineFoldStateChangeSkipRelaunchList = this.mConfigurationManager.getStringList(getOnlineConfigDir() + "/" + WMS_CONFIG_STRING_LIST_FILE, FUN_FOLD_STATE_CHANGE_SKIP_RELAUNCH_LIST);
        synchronized (this.mLock) {
            try {
                this.mSupportFoldStateChangeSkipRelaunchList.clear();
                if (this.mOnlineFoldStateChangeSkipRelaunchList != null && this.mOnlineFoldStateChangeSkipRelaunchList.getValues() != null && this.mOnlineFoldStateChangeSkipRelaunchList.getValues().size() > 0) {
                    this.mSupportFoldStateChangeSkipRelaunchList = this.mOnlineFoldStateChangeSkipRelaunchList.getValues();
                } else {
                    this.mSupportFoldStateChangeSkipRelaunchList = this.mVivoWmsConfigLoader.getLocalFunctionList(FUN_FOLD_STATE_CHANGE_SKIP_RELAUNCH_LIST);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "load rotation data failed", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateCameraNotRotateList() {
        this.mOnlineCameraNotRotateList = this.mConfigurationManager.getStringList(getOnlineConfigDir() + "/" + WMS_CONFIG_STRING_LIST_FILE, FUN_FOLD_CAMERA_NOT_ROTATE);
        synchronized (this.mLock) {
            try {
                this.mSupportCameraNotRotateList.clear();
                if (this.mOnlineCameraNotRotateList != null && this.mOnlineCameraNotRotateList.getValues() != null && this.mOnlineCameraNotRotateList.getValues().size() > 0) {
                    this.mSupportCameraNotRotateList = this.mOnlineCameraNotRotateList.getValues();
                } else {
                    this.mSupportCameraNotRotateList = this.mVivoWmsConfigLoader.getLocalFunctionList(FUN_FOLD_CAMERA_NOT_ROTATE);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "load rotation data failed", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFlipRotationAppList() {
        this.mOnlineFlipRotationAppList = this.mConfigurationManager.getStringList(getOnlineConfigDir() + "/" + WMS_CONFIG_STRING_LIST_FILE, FUN_FLIP_ROTATION_LIST);
        synchronized (this.mLock) {
            try {
                this.mSupportFlipRotationAppList.clear();
                if (this.mOnlineFlipRotationAppList != null && this.mOnlineFlipRotationAppList.getValues() != null && this.mOnlineFlipRotationAppList.getValues().size() > 0) {
                    this.mSupportFlipRotationAppList = this.mOnlineFlipRotationAppList.getValues();
                } else {
                    this.mSupportFlipRotationAppList = this.mVivoWmsConfigLoader.getLocalFunctionList(FUN_FLIP_ROTATION_LIST);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "load rotation data failed", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePadRotationAppList() {
        this.mOnlinePadRotationAppList = this.mConfigurationManager.getStringList(getOnlineConfigDir() + "/" + WMS_CONFIG_STRING_LIST_FILE, FUN_PAD_ROTATION_LIST);
        synchronized (this.mLock) {
            try {
                this.mSupportPadRotationAppList.clear();
                if (this.mOnlinePadRotationAppList != null && this.mOnlinePadRotationAppList.getValues() != null && this.mOnlinePadRotationAppList.getValues().size() > 0) {
                    this.mSupportPadRotationAppList = this.mOnlinePadRotationAppList.getValues();
                } else {
                    this.mSupportPadRotationAppList = this.mVivoWmsConfigLoader.getLocalFunctionList(FUN_PAD_ROTATION_LIST);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "load rotation data failed", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFoldRotateRelaunchAppList() {
        this.mOnlineFoldRotateRelaunchAppList = this.mConfigurationManager.getStringList(getOnlineConfigDir() + "/" + WMS_CONFIG_STRING_LIST_FILE, FUN_FOLD_ROTATE_RELAUNCH_LIST);
        synchronized (this.mLock) {
            try {
                this.mSupportFoldRotateRelaunchAppList.clear();
                if (this.mOnlineFoldRotateRelaunchAppList != null && this.mOnlineFoldRotateRelaunchAppList.getValues() != null && this.mOnlineFoldRotateRelaunchAppList.getValues().size() > 0) {
                    this.mSupportFoldRotateRelaunchAppList = this.mOnlineFoldRotateRelaunchAppList.getValues();
                } else {
                    this.mSupportFoldRotateRelaunchAppList = this.mVivoWmsConfigLoader.getLocalFunctionList(FUN_FOLD_ROTATE_RELAUNCH_LIST);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "load rotation data failed", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFoldRotateNotRelaunchAppList() {
        this.mOnlineFoldRotateNotRelaunchAppList = this.mConfigurationManager.getStringList(getOnlineConfigDir() + "/" + WMS_CONFIG_STRING_LIST_FILE, FUN_FOLD_ROTATE_NOT_RELAUNCH_LIST);
        synchronized (this.mLock) {
            try {
                this.mSupportFoldRotateNotRelaunchAppList.clear();
                if (this.mOnlineFoldRotateNotRelaunchAppList != null && this.mOnlineFoldRotateNotRelaunchAppList.getValues() != null && this.mOnlineFoldRotateNotRelaunchAppList.getValues().size() > 0) {
                    this.mSupportFoldRotateNotRelaunchAppList = this.mOnlineFoldRotateNotRelaunchAppList.getValues();
                } else {
                    this.mSupportFoldRotateNotRelaunchAppList = this.mVivoWmsConfigLoader.getLocalFunctionList(FUN_FOLD_ROTATE_NOT_RELAUNCH_LIST);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "load rotation data failed", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePadCameraNotRotateList() {
        this.mOnlinePadCameraNotRotateList = this.mConfigurationManager.getStringList(getOnlineConfigDir() + "/" + WMS_CONFIG_STRING_LIST_FILE, FUN_PAD_CAMERA_NOT_ROTATE);
        synchronized (this.mLock) {
            try {
                this.mSupportPadCameraNotRotateList.clear();
                if (this.mOnlinePadCameraNotRotateList != null && this.mOnlinePadCameraNotRotateList.getValues() != null && this.mOnlinePadCameraNotRotateList.getValues().size() > 0) {
                    this.mSupportPadCameraNotRotateList = this.mOnlinePadCameraNotRotateList.getValues();
                } else {
                    this.mSupportPadCameraNotRotateList = this.mVivoWmsConfigLoader.getLocalFunctionList(FUN_PAD_CAMERA_NOT_ROTATE);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "load rotation data failed", e);
            }
        }
    }

    public static final class WmsConfigThread extends HandlerThread {
        private static Handler sHandler;
        private static WmsConfigThread sInstance;

        private WmsConfigThread() {
            super("vivo.wmsconfig", 0);
        }

        private static void ensureThreadLocked() {
            if (sInstance == null) {
                sInstance = new WmsConfigThread();
                sInstance.start();
                sHandler = new Handler(sInstance.getLooper());
            }
        }

        public static Handler getHandler() {
            Handler handler;
            synchronized (WmsConfigThread.class) {
                ensureThreadLocked();
                handler = sHandler;
            }
            return handler;
        }
    }

    public List<String> getFoldStateChangeRebootList() {
        List<String> list;
        synchronized (this.mLock) {
            list = this.mSupportFoldRebootList;
        }
        return list;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFoldRebootList() {
        this.mOnlineFoldRebootList = this.mConfigurationManager.getStringList(getOnlineConfigDir() + "/" + WMS_CONFIG_STRING_LIST_FILE, FUN_FOLD_STATE_CHANGE_APP_REBOOT_LIST);
        VSlog.d(TAG, "updateFoldableActivityRatioList mOnlineFoldRebootList=" + this.mOnlineFoldRebootList);
        synchronized (this.mLock) {
            try {
                this.mSupportFoldRebootList.clear();
                if (this.mOnlineFoldRebootList != null && this.mOnlineFoldRebootList.getValues() != null && this.mOnlineFoldRebootList.getValues().size() > 0) {
                    this.mSupportFoldRebootList = this.mOnlineFoldRebootList.getValues();
                } else {
                    this.mSupportFoldRebootList = this.mVivoWmsConfigLoader.getLocalFoldRebootList();
                }
                VSlog.d(TAG, "mSupportFoldRebootList:" + this.mSupportFoldRebootList);
            } catch (Exception e) {
                VSlog.e(TAG, "load reboot data failed", e);
            }
        }
    }

    public List<String> getLandFullAppList() {
        List<String> list;
        synchronized (this.mLock) {
            list = this.mSupportLandFullAppList;
        }
        return list;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateLandFullAppList() {
        this.mOnlineLandFullAppList = this.mConfigurationManager.getStringList(getOnlineConfigDir() + "/" + WMS_CONFIG_STRING_LIST_FILE, FOLDABLE_EXPANDLANDFULL_APPLIST);
        VSlog.d(TAG, "updateLandFullAppList mOnlineLandFullAppList=" + this.mOnlineLandFullAppList);
        synchronized (this.mLock) {
            try {
                this.mSupportLandFullAppList.clear();
                if (this.mOnlineLandFullAppList != null && this.mOnlineLandFullAppList.getValues() != null && this.mOnlineLandFullAppList.getValues().size() > 0) {
                    this.mSupportLandFullAppList = this.mOnlineLandFullAppList.getValues();
                } else {
                    this.mSupportLandFullAppList = this.mVivoWmsConfigLoader.getLandFullAppList();
                }
                VSlog.d(TAG, "mSupportLandFullAppList:" + this.mSupportLandFullAppList);
            } catch (Exception e) {
                VSlog.e(TAG, "load LandFullApp data failed", e);
            }
        }
    }

    public List<String> getFoldAdaptiveScreenList() {
        List<String> list;
        synchronized (this.mLock) {
            list = this.mSupportFoldAdaptiveScreenList;
        }
        return list;
    }

    public void updateFoldAdaptiveList() {
        this.mOnlineFoldAdaptiveScreenList = this.mConfigurationManager.getStringList(getOnlineConfigDir() + "/" + WMS_CONFIG_STRING_LIST_FILE, FUN_FOLD_ADAPTIVE_SCREEN_APP_LIST);
        VSlog.d(TAG, "updateFoldAdaptiveList mOnlineFoldAdaptiveScreenList=" + this.mOnlineFoldAdaptiveScreenList);
        synchronized (this.mLock) {
            try {
                this.mSupportFoldAdaptiveScreenList = new ArrayList();
                this.mAdaptiveAppNotInLabList = new ArrayList();
                if (this.mOnlineFoldAdaptiveScreenList != null && this.mOnlineFoldAdaptiveScreenList.getValues() != null && this.mOnlineFoldAdaptiveScreenList.getValues().size() > 0) {
                    List<String> tempList = this.mOnlineFoldAdaptiveScreenList.getValues();
                    for (String s : tempList) {
                        try {
                            String[] data = s.split("#");
                            String pkg = data[0];
                            String displayId = data[1];
                            String density = data[2];
                            String appDensity = data[3];
                            String isInlab = data[4];
                            if ("0".equals(isInlab)) {
                                this.mAdaptiveAppNotInLabList.add(pkg);
                            }
                            this.mSupportFoldAdaptiveScreenList.add(pkg);
                            if (displayId != null && density != null) {
                                VivoGfxDisplayService.UidCot uc = new VivoGfxDisplayService.UidCot();
                                uc.displayDensityArray.put(Integer.parseInt(displayId), Integer.valueOf(Integer.parseInt(density)));
                                uc.appDensity = Integer.parseInt(appDensity);
                                this.mOnlineFoldAdaptiveAppInfoList.put(pkg, uc);
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                    VivoGfxDisplayService.getInstance(this.mContext).onLocalFoldAdaptiveAppInfoListUpdate(this.mOnlineFoldAdaptiveAppInfoList);
                } else {
                    this.mAdaptiveAppNotInLabList = this.mVivoWmsConfigLoader.getLocalAdaptiveAppNotInLabList();
                    this.mSupportFoldAdaptiveScreenList = this.mVivoWmsConfigLoader.getLocalFoldAdaptiveScreenList();
                    this.mLocalFoldAdaptiveAppInfoList = this.mVivoWmsConfigLoader.getLocalFoldAdaptiveAppInfoList();
                    VivoGfxDisplayService.getInstance(this.mContext).onLocalFoldAdaptiveAppInfoListUpdate(this.mLocalFoldAdaptiveAppInfoList);
                }
                VSlog.d(TAG, "updateFoldAdaptiveList mSupportFoldAdaptiveScreenList:" + this.mSupportFoldAdaptiveScreenList);
            } catch (Exception e2) {
                VSlog.e(TAG, "updateFoldAdaptiveList failed", e2);
            }
        }
        Settings.Secure.putStringForUser(this.mContext.getContentResolver(), FUN_FOLD_ADAPTIVE_APP_NOT_IN_LAB, String.join(VivoWmsFoldUiUtil.COMMA_SEPARATOR, this.mAdaptiveAppNotInLabList), -2);
        Settings.Secure.putStringForUser(this.mContext.getContentResolver(), FUN_FOLD_ADAPTIVE_SCREEN_APP_LIST, String.join(VivoWmsFoldUiUtil.COMMA_SEPARATOR, this.mSupportFoldAdaptiveScreenList), -2);
    }

    public List<String> getPadRotationChangeSkipRelaunchList() {
        List<String> list;
        synchronized (this.mLock) {
            list = this.mPadRotationChangeSkipRelaunchList;
        }
        return list;
    }

    public List<String> getPadRotationForcePortList() {
        List<String> list;
        synchronized (this.mLock) {
            list = this.mPadRotationForcePortList;
        }
        return list;
    }

    public List<String> getFoldStateChangeSkipActivityRelaunchList() {
        List<String> list;
        synchronized (this.mLock) {
            list = this.mFoldStateChangeSkipActivityRelaunchList;
        }
        return list;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePadRotationChangeSkipRelaunchList() {
        this.mOnlinePadRotationChangeSkipRelaunchList = this.mConfigurationManager.getStringList(getOnlineConfigDir() + "/" + WMS_CONFIG_STRING_LIST_FILE, FUN_PAD_ROTATION_CHANGE_SKIP_RELAUNCH_LIST);
        VSlog.d(TAG, "updatePadRotationChangeSkipRelaunchList mOnlinePadRotationChangeSkipRelaunchList=" + this.mOnlinePadRotationChangeSkipRelaunchList);
        synchronized (this.mLock) {
            try {
                this.mPadRotationChangeSkipRelaunchList.clear();
                if (this.mOnlinePadRotationChangeSkipRelaunchList != null && this.mOnlinePadRotationChangeSkipRelaunchList.getValues() != null && this.mOnlinePadRotationChangeSkipRelaunchList.getValues().size() > 0) {
                    this.mPadRotationChangeSkipRelaunchList = this.mOnlinePadRotationChangeSkipRelaunchList.getValues();
                } else {
                    this.mPadRotationChangeSkipRelaunchList = this.mVivoWmsConfigLoader.getLocalPadRotationChangeSkipRelaunchList();
                }
                VSlog.d(TAG, "mPadRotationChangeSkipRelaunchList:" + this.mPadRotationChangeSkipRelaunchList);
            } catch (Exception e) {
                VSlog.e(TAG, "load PadRotationChangeSkipRelaunchList  failed", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePadRotationForcePortList() {
        this.mOnlinePadRotationForcePortList = this.mConfigurationManager.getStringList(getOnlineConfigDir() + "/" + WMS_CONFIG_STRING_LIST_FILE, FUN_PAD_ROTATION_FORCE_PORT_LIST);
        VSlog.d(TAG, "updatePadRotationForcePortList mOnlinePadRotationForcePortList=" + this.mOnlinePadRotationForcePortList);
        synchronized (this.mLock) {
            try {
                this.mPadRotationForcePortList.clear();
                if (this.mOnlinePadRotationForcePortList != null && this.mOnlinePadRotationForcePortList.getValues() != null && this.mOnlinePadRotationForcePortList.getValues().size() > 0) {
                    this.mPadRotationForcePortList = this.mOnlinePadRotationForcePortList.getValues();
                } else {
                    this.mPadRotationForcePortList = this.mVivoWmsConfigLoader.getLocalPadRotationForcePortList();
                }
                VSlog.d(TAG, "mPadRotationForcePortList:" + this.mPadRotationForcePortList);
            } catch (Exception e) {
                VSlog.e(TAG, "load mPadRotationForcePortList  failed", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFoldStateChangeSkipActivityRelaunchList() {
        this.mOnlineFoldStateChangeSkipActivityRelaunchList = this.mConfigurationManager.getStringList(getOnlineConfigDir() + "/" + WMS_CONFIG_STRING_LIST_FILE, FUN_FOLD_STATE_CHANGE_SKIP_ACTIVITY_RELAUNCH_LIST);
        VSlog.d(TAG, "updateFoldStateChangeSkipActivityRelaunchList mOnlineFoldStateChangeSkipActivityRelaunchList=" + this.mOnlineFoldStateChangeSkipActivityRelaunchList);
        synchronized (this.mLock) {
            try {
                this.mFoldStateChangeSkipActivityRelaunchList.clear();
                if (this.mOnlineFoldStateChangeSkipActivityRelaunchList != null && this.mOnlineFoldStateChangeSkipActivityRelaunchList.getValues() != null && this.mOnlineFoldStateChangeSkipActivityRelaunchList.getValues().size() > 0) {
                    this.mFoldStateChangeSkipActivityRelaunchList = this.mOnlineFoldStateChangeSkipActivityRelaunchList.getValues();
                } else {
                    this.mFoldStateChangeSkipActivityRelaunchList = this.mVivoWmsConfigLoader.getLocalFoldStateChangeSkipActivityRelaunchList();
                }
                VSlog.d(TAG, "mFoldStateChangeSkipActivityRelaunchList:" + this.mFoldStateChangeSkipActivityRelaunchList);
            } catch (Exception e) {
                VSlog.e(TAG, "load mFoldStateChangeSkipActivityRelaunchList  failed", e);
            }
        }
    }
}
