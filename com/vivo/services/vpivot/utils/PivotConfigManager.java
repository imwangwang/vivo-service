package com.vivo.services.vpivot.utils;

import android.content.ContentValues;
import android.os.Handler;
import android.text.TextUtils;
import com.android.server.UnifiedConfigThread;
import com.vivo.common.utils.VLog;
import com.vivo.services.vpivot.plugins.PivotActivity;
import com.vivo.services.vpivot.plugins.PivotGMC;
import com.vivo.services.vpivot.plugins.PivotGpuDriven;
import com.vivo.services.vpivot.plugins.PivotThppool;
import com.vivo.services.vpivot.plugins.PivotZcache;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class PivotConfigManager {
    private static final String MONITOR_CONFIG_FILE = "/data/bbkcore/com.vivo.vpivot_1_0.0.1.xml";
    private static final String TAG = "VP_Config";
    private static final String TAG_GAME_SCENE = "game_scene";
    private static final String TAG_PIVOT_CONFIG = "pivot_config";
    private static PivotConfigManager sInstance = null;
    private AbsConfigurationManager mConfigurationManager;
    private ContentValuesList mGameConfValueList;
    private ContentValuesList mPivotConfValueList;
    private String mScreenON = "100";
    private String mScreenOFF = "0";
    private List<String> mPackageWhiteListALL = new CopyOnWriteArrayList();
    private List<String> mPackageGameList = new CopyOnWriteArrayList();
    private List<String> mConfigGameList = new CopyOnWriteArrayList();
    private ConfigurationObserver mGameConfObserver = new ConfigurationObserver() { // from class: com.vivo.services.vpivot.utils.PivotConfigManager.2
        public void onConfigChange(String file, String name) {
            if (PivotConstant.DEBUG) {
                VLog.d(PivotConfigManager.TAG, "mGameConfObserver file:" + file + ",name = " + name);
            }
            if (PivotConfigManager.this.mConfigurationManager == null) {
                VLog.e(PivotConfigManager.TAG, "mConfigurationManager is null");
            } else {
                PivotConfigManager.this.mHandler.post(new Runnable() { // from class: com.vivo.services.vpivot.utils.PivotConfigManager.2.1
                    @Override // java.lang.Runnable
                    public void run() throws NumberFormatException {
                        PivotConfigManager.this.updateGameSceneList();
                    }
                });
            }
        }
    };
    private ConfigurationObserver mPivotConfObserver = new ConfigurationObserver() { // from class: com.vivo.services.vpivot.utils.PivotConfigManager.3
        public void onConfigChange(String file, String name) {
            if (PivotConstant.DEBUG) {
                VLog.d(PivotConfigManager.TAG, "mVMetConfObserver file:" + file + ",name = " + name);
            }
            if (PivotConfigManager.this.mConfigurationManager == null) {
                VLog.e(PivotConfigManager.TAG, "mConfigurationManager is null");
            } else {
                PivotConfigManager.this.mHandler.post(new Runnable() { // from class: com.vivo.services.vpivot.utils.PivotConfigManager.3.1
                    @Override // java.lang.Runnable
                    public void run() {
                        PivotConfigManager.this.updatePivotConfigList();
                    }
                });
            }
        }
    };
    private final Handler mHandler = new Handler(UnifiedConfigThread.getHandler().getLooper());
    private VivoFrameworkFactory mVivoFrameworkFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();

    public static synchronized PivotConfigManager getInstance() {
        if (sInstance == null) {
            sInstance = new PivotConfigManager();
        }
        return sInstance;
    }

    private PivotConfigManager() {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.vpivot.utils.PivotConfigManager.1
            @Override // java.lang.Runnable
            public void run() throws NumberFormatException {
                PivotConfigManager.this.init();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void init() throws NumberFormatException {
        if (this.mVivoFrameworkFactory == null) {
            return;
        }
        this.mConfigurationManager = this.mVivoFrameworkFactory.getConfigurationManager();
        if (this.mConfigurationManager == null) {
            return;
        }
        this.mGameConfValueList = this.mConfigurationManager.getContentValuesList(MONITOR_CONFIG_FILE, TAG_GAME_SCENE);
        this.mConfigurationManager.registerObserver(this.mGameConfValueList, this.mGameConfObserver);
        this.mPivotConfValueList = this.mConfigurationManager.getContentValuesList(MONITOR_CONFIG_FILE, TAG_PIVOT_CONFIG);
        this.mConfigurationManager.registerObserver(this.mPivotConfValueList, this.mPivotConfObserver);
        updateGameSceneList();
        updatePivotConfigList();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateGameSceneList() throws NumberFormatException {
        try {
            this.mGameConfValueList = this.mConfigurationManager.getContentValuesList(MONITOR_CONFIG_FILE, TAG_GAME_SCENE);
            if (this.mGameConfValueList == null || this.mGameConfValueList.isEmpty()) {
                synchronized (this) {
                    this.mPackageWhiteListALL.clear();
                    this.mPackageWhiteListALL.addAll(this.mPackageGameList);
                }
                return;
            }
            this.mConfigGameList.clear();
            for (Map.Entry<String, ContentValues> item : this.mGameConfValueList.getValues().entrySet()) {
                String pkg = item.getKey();
                ContentValues cv = item.getValue();
                String tmpString = cv.getAsString(pkg);
                if (tmpString != null && !TextUtils.isEmpty(tmpString)) {
                    int value = Integer.parseInt(tmpString);
                    if (value == 100) {
                        this.mConfigGameList.add(pkg);
                    }
                }
            }
            synchronized (this) {
                this.mPackageWhiteListALL.clear();
                this.mPackageWhiteListALL.addAll(this.mPackageGameList);
                this.mPackageWhiteListALL.addAll(this.mConfigGameList);
            }
            if (PivotConstant.DEBUG) {
                VLog.d(TAG, "mPackageWhiteListALL = " + this.mPackageWhiteListALL.toString());
                return;
            }
            return;
        } catch (Exception e) {
            e.printStackTrace();
        }
        e.printStackTrace();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePivotConfigList() {
        if (PivotConstant.DEBUG) {
            VLog.d(TAG, "func: updatePivotConfigList");
        }
        try {
            this.mPivotConfValueList = this.mConfigurationManager.getContentValuesList(MONITOR_CONFIG_FILE, TAG_PIVOT_CONFIG);
            if (this.mPivotConfValueList != null && !this.mPivotConfValueList.isEmpty()) {
                String strZramEnable = this.mPivotConfValueList.getValue("zram_wb_enable");
                PivotActivity.getInstance().setZramEnable(strZramEnable);
                this.mScreenON = this.mPivotConfValueList.getValue("zram_screen_on_sleep_time");
                this.mScreenOFF = this.mPivotConfValueList.getValue("zram_screen_off_sleep_time");
                String strThpsz = this.mPivotConfValueList.getValue("thppoolsz");
                if (!strThpsz.equals("-1")) {
                    PivotThppool.getInstance().processThpPoolKernelCmd(strThpsz);
                }
                if (PivotConstant.DEBUG) {
                    VLog.d(TAG, "zram_enable=" + strZramEnable + ", screen_on=" + this.mScreenON + ", screen_off=" + this.mScreenOFF + ", thppoolsz=" + strThpsz);
                }
                String strGpuDrivenEnable = this.mPivotConfValueList.getValue("gpu_driven_enable");
                PivotGpuDriven.getInstance().setGpuDrivenSwitch(strGpuDrivenEnable);
                String zcacheEnable = this.mPivotConfValueList.getValue("zcache_enable");
                PivotZcache.getInstance().setZcacheSwitch(zcacheEnable);
                String gmcSwitchEnable = this.mPivotConfValueList.getValue("gmc_enable");
                PivotGMC.getInstance().setGMCSwitchEnableStat(gmcSwitchEnable);
                if (PivotConstant.DEBUG) {
                    VLog.d(TAG, "gpu_driven=" + strGpuDrivenEnable + ", gmc=" + gmcSwitchEnable + ", zcache=" + zcacheEnable);
                }
                return;
            }
            VLog.d(TAG, "mPivotConfValueList invalid");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public List<String> getGameSceneList() {
        return this.mPackageWhiteListALL;
    }

    public String getTimeScreenON() {
        return this.mScreenON;
    }

    public String getTimeScreenOFF() {
        return this.mScreenOFF;
    }

    public void setGameList(ArrayList<String> strList) {
        synchronized (this) {
            this.mPackageGameList.clear();
            this.mPackageGameList.addAll(strList);
            this.mPackageWhiteListALL.clear();
            this.mPackageWhiteListALL.addAll(this.mPackageGameList);
            this.mPackageWhiteListALL.addAll(this.mConfigGameList);
            if (PivotConstant.DEBUG) {
                VLog.e(TAG, "mPackageGameList " + this.mPackageGameList.toString() + ", config=" + this.mConfigGameList.toString());
            }
        }
    }
}
