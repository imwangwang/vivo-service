package com.android.server.pm.dex;

import android.os.SystemClock;
import android.os.SystemProperties;
import android.util.FtDeviceInfo;
import com.vivo.framework.configuration.ConfigurationManager;
import com.vivo.services.rms.Platform;
import com.vivo.services.vpivot.utils.PivotConstant;
import com.vivo.statistics.sdk.GatherManager;
import java.util.ArrayList;
import java.util.HashMap;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;
import vivo.app.configuration.StringList;

/* loaded from: classes.dex */
public class RMPms {
    private static final String DEX2OAT64_ENABLE = "persist.vivo.dex2oat64.enable";
    private static final String DEX_INTERCEPT_FILE = "/data/bbkcore/InterceptUnknownDex.xml";
    private static final String DEX_INTERCEPT_LIST = "dex_intercept_list";
    private static final String DEX_TO_OAT_ENABLE = "dex_to_oat_enable";
    private static final String DEX_TO_OAT_FILE = "/data/bbkcore/Dex2Oat64.xml";
    private static final String DEX_TO_OAT_LIST = "dex_to_oat_list";
    private static final String INSTALL_STATUS = "sys.vivo.is.replace";
    private static final String IS_INSTALL_COMPILATION_PLAN_A = "is_install_compilation_plan_A";
    private static final int TRON_COMPILATION_FILTER_EXTRACT = 3;
    private static final int TRON_COMPILATION_FILTER_FAKE_RUN_FROM_APK = 12;
    private static final int TRON_COMPILATION_FILTER_QUICKEN = 5;
    private static final int TRON_COMPILATION_FILTER_VERIFY = 4;
    private ConfigurationObserver dex2oat64Observer;
    private ConfigurationObserver dexInterceptObserver;
    private boolean mCompilePlanA;
    private ConfigurationManager mConfigurationManager;
    private boolean mDex2oat64Enable;
    private ContentValuesList mDex2oat64List;
    private StringList mDexBlackList;
    private final ArrayList<String> mDexInterceptList;
    private final HashMap<String, Integer> mDexoptFailMap;
    private boolean mInited;
    private static String TAG = "RMPms";
    private static final String PLATFORM = Platform.PLATFORM;
    private static final ArrayList<String> mLowPerformancePlatform = new ArrayList<String>() { // from class: com.android.server.pm.dex.RMPms.2
        {
            add("SM7250");
            add("MTK6875");
            add("MTK6877");
            add("SDM710");
            add("SM7150");
            add("SM7125");
            add("ERD9630");
            add("SM7325");
            add("SDM660");
            add("SM6375");
            add("SM6150");
            add("MTK6771");
            add("MTK6771T");
            add("MTK6785");
            add("MTK6768");
            add("MTK6765");
            add("MTK6853");
            add("SM6225");
            add("SM6125");
            add("SM4250");
            add("SM4350");
            add("SDM439");
            add("MTK6769");
            add("MTK6833");
        }
    };

    private RMPms() {
        this.mDex2oat64Enable = true;
        this.mInited = false;
        this.mCompilePlanA = Platform.isHighPerfDevice();
        this.mDexoptFailMap = new HashMap<>();
        this.mDexInterceptList = new ArrayList<String>() { // from class: com.android.server.pm.dex.RMPms.1
            {
                add(PivotConstant.PKG_DOUYIN);
                add("com.ss.android.article.news");
                add("com.smile.gifmaker");
            }
        };
        this.dexInterceptObserver = new ConfigurationObserver() { // from class: com.android.server.pm.dex.RMPms.3
            public void onConfigChange(String file, String name) {
                if (RMPms.this.mConfigurationManager != null) {
                    StringList list = RMPms.this.mConfigurationManager.getStringList(RMPms.DEX_INTERCEPT_FILE, RMPms.DEX_INTERCEPT_LIST);
                    RMPms.this.updateDexInterceptList(list);
                }
            }
        };
        this.dex2oat64Observer = new ConfigurationObserver() { // from class: com.android.server.pm.dex.RMPms.4
            public void onConfigChange(String file, String name) {
                if (RMPms.this.mConfigurationManager != null) {
                    ContentValuesList list = RMPms.this.mConfigurationManager.getContentValuesList(RMPms.DEX_TO_OAT_FILE, RMPms.DEX_TO_OAT_LIST);
                    RMPms.this.updateInstallStatus(list);
                }
            }
        };
    }

    public void initialize() {
        this.mInited = true;
        this.mConfigurationManager = ConfigurationManager.getInstance();
        if (this.mConfigurationManager != null) {
            this.mDexBlackList = this.mConfigurationManager.getStringList(DEX_INTERCEPT_FILE, DEX_INTERCEPT_LIST);
            this.mDex2oat64List = this.mConfigurationManager.getContentValuesList(DEX_TO_OAT_FILE, DEX_TO_OAT_LIST);
            updateDexInterceptList(this.mDexBlackList);
            updateInstallStatus(this.mDex2oat64List);
            this.mConfigurationManager.registerObserver(this.mDexBlackList, this.dexInterceptObserver);
            this.mConfigurationManager.registerObserver(this.mDex2oat64List, this.dex2oat64Observer);
        }
    }

    private static class Instance {
        private static final RMPms INSTANCE = new RMPms();

        private Instance() {
        }
    }

    public static RMPms getInstance() {
        return Instance.INSTANCE;
    }

    /* JADX WARN: Removed duplicated region for block: B:22:0x003f A[Catch: all -> 0x0041, DONT_GENERATE, TryCatch #0 {, blocks: (B:8:0x000a, B:10:0x0010, B:12:0x0018, B:14:0x001e, B:15:0x0027, B:17:0x002d, B:21:0x003c, B:22:0x003f), top: B:27:0x000a, inners: #1 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void updateDexInterceptList(vivo.app.configuration.StringList r6) {
        /*
            r5 = this;
            boolean r0 = r5.mInited
            if (r0 != 0) goto L5
            return
        L5:
            java.util.ArrayList<java.lang.String> r0 = r5.mDexInterceptList
            monitor-enter(r0)
            if (r6 == 0) goto L3f
            boolean r1 = r6.isEmpty()     // Catch: java.lang.Throwable -> L41
            if (r1 != 0) goto L3f
            java.util.List r1 = r6.getValues()     // Catch: java.lang.Exception -> L3b java.lang.Throwable -> L41
            java.util.ArrayList r1 = (java.util.ArrayList) r1     // Catch: java.lang.Exception -> L3b java.lang.Throwable -> L41
            if (r1 == 0) goto L3a
            boolean r2 = r1.isEmpty()     // Catch: java.lang.Exception -> L3b java.lang.Throwable -> L41
            if (r2 != 0) goto L3a
            java.util.ArrayList<java.lang.String> r2 = r5.mDexInterceptList     // Catch: java.lang.Exception -> L3b java.lang.Throwable -> L41
            r2.clear()     // Catch: java.lang.Exception -> L3b java.lang.Throwable -> L41
            java.util.Iterator r2 = r1.iterator()     // Catch: java.lang.Exception -> L3b java.lang.Throwable -> L41
        L27:
            boolean r3 = r2.hasNext()     // Catch: java.lang.Exception -> L3b java.lang.Throwable -> L41
            if (r3 == 0) goto L3a
            java.lang.Object r3 = r2.next()     // Catch: java.lang.Exception -> L3b java.lang.Throwable -> L41
            java.lang.String r3 = (java.lang.String) r3     // Catch: java.lang.Exception -> L3b java.lang.Throwable -> L41
            java.util.ArrayList<java.lang.String> r4 = r5.mDexInterceptList     // Catch: java.lang.Exception -> L3b java.lang.Throwable -> L41
            r4.add(r3)     // Catch: java.lang.Exception -> L3b java.lang.Throwable -> L41
            goto L27
        L3a:
            goto L3f
        L3b:
            r1 = move-exception
            r1.printStackTrace()     // Catch: java.lang.Throwable -> L41
        L3f:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L41
            return
        L41:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L41
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.pm.dex.RMPms.updateDexInterceptList(vivo.app.configuration.StringList):void");
    }

    public void updateInstallStatus(ContentValuesList list) {
        if (!this.mInited) {
            return;
        }
        if (list != null) {
            try {
                if (!list.isEmpty()) {
                    if (list.getValue(DEX_TO_OAT_ENABLE) != null) {
                        this.mDex2oat64Enable = Boolean.parseBoolean(list.getValue(DEX_TO_OAT_ENABLE));
                    }
                    String compilePlan = list.getValue(IS_INSTALL_COMPILATION_PLAN_A);
                    if (compilePlan != null && compilePlan.equals("true")) {
                        this.mCompilePlanA = true;
                    } else if (compilePlan != null && compilePlan.equals("false")) {
                        this.mCompilePlanA = false;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (this.mDex2oat64Enable) {
            SystemProperties.set(DEX2OAT64_ENABLE, "true");
        } else {
            SystemProperties.set(DEX2OAT64_ENABLE, "false");
        }
    }

    public boolean isNeedIntercept(String pkgName, int uid) {
        if (uid < 10000 || !this.mInited) {
            return false;
        }
        DexInterceptHelper dexInterceptHelper = new DexInterceptHelper();
        synchronized (this.mDexInterceptList) {
            if (this.mDexInterceptList.contains(pkgName)) {
                dexInterceptHelper.send(pkgName, 1);
                return true;
            }
            dexInterceptHelper.send(pkgName, 0);
            return false;
        }
    }

    public boolean isPlanA() {
        return this.mCompilePlanA;
    }

    public boolean isDexoptFailLessThreshold(String pkgName) {
        if (pkgName == null) {
            return false;
        }
        synchronized (this.mDexoptFailMap) {
            if (this.mDexoptFailMap.containsKey(pkgName)) {
                int times = this.mDexoptFailMap.get(pkgName).intValue();
                if (times >= 2) {
                    return false;
                }
                this.mDexoptFailMap.remove(pkgName);
                this.mDexoptFailMap.put(pkgName, Integer.valueOf(times + 1));
                return true;
            }
            this.mDexoptFailMap.put(pkgName, 1);
            return true;
        }
    }

    public void deleteDexoptFail(String pkgName) {
        if (pkgName == null) {
            return;
        }
        synchronized (this.mDexoptFailMap) {
            this.mDexoptFailMap.remove(pkgName);
        }
    }

    public void gatherDexOptInformation(String pkgName, int compilerFilter, boolean result, long startTime, int startTemperature) {
        String compilerLastStatus = getCompilerFilter(compilerFilter);
        String compilerNowStatus = result ? "speed-profile" : compilerLastStatus;
        int dexOptDur = (int) (SystemClock.uptimeMillis() - startTime);
        GatherManager.getInstance().gather("dexopt_supplement", new Object[]{pkgName, compilerLastStatus, compilerNowStatus, Integer.valueOf(dexOptDur), Integer.valueOf(startTemperature), Integer.valueOf(FtDeviceInfo.getBoardTempure())});
    }

    public String getCompilerFilter(int compilerFilter) {
        switch (compilerFilter) {
            case 3:
                return "extract";
            case 4:
                return "verify";
            case 5:
                return "quicken";
            case 12:
                return "run-from-apk";
            default:
                return "unknown";
        }
    }

    public boolean isLowPermanceDevice() {
        if (mLowPerformancePlatform.contains(Platform.PLATFORM)) {
            return true;
        }
        return false;
    }
}
