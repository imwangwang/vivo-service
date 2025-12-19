package com.vivo.services.vpivot.plugins;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.SystemProperties;
import com.vivo.common.utils.VLog;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.util.HashSet;
import java.util.List;

/* loaded from: classes.dex */
public class PivotZygoteThird {
    private static final String PROP_ZYGOTE_ANTUTU = "persist.vivo.support.zygote_bench";
    private static final String TAG = "VP_ZY";
    private static PivotZygoteThird instance = null;
    private final String[] thirdZygoteAppList = {"com.antutu", "com.primatelabs.geekbench", "com.shenghe.wzzs.vivo", "com.sy.hdqy.vivo", "com.jf.sgzdz.cc", "com.blackwings.sgzdz.vivo", "com.wmcj.zsyj.vivo", "com.tencent.tmgp.wuxia", "com.shenghe.wzcq.vivo", "com.weiqi99.www", "com.k9.game1060", "com.nasanx.jiojs.twlyx"};
    private Context mContext = null;
    private HashSet<String> mAntutuAppList = new HashSet<>();
    private boolean mAntutuValidPlatform = false;

    private PivotZygoteThird() {
    }

    public static synchronized PivotZygoteThird getInstance() {
        if (instance == null) {
            synchronized (PivotZygoteThird.class) {
                if (instance == null) {
                    instance = new PivotZygoteThird();
                }
            }
        }
        return instance;
    }

    public void initialize(Context context) {
        this.mContext = context;
        if (PivotConstant.mUseVmet == 1) {
            this.mAntutuValidPlatform = true;
            if (PivotConstant.DEBUG) {
                VLog.d(TAG, "antutu valid platform");
            }
        }
        PackageManager pm = context.getPackageManager();
        List<PackageInfo> installedPackages = pm.getInstalledPackages(0);
        for (int i = 0; i < installedPackages.size(); i++) {
            PackageInfo pkgInfo = installedPackages.get(i);
            String pkgName = pkgInfo.applicationInfo.packageName;
            for (String benchPkg : this.thirdZygoteAppList) {
                if (pkgName.contains(benchPkg)) {
                    this.mAntutuAppList.add(pkgName);
                    if (PivotConstant.DEBUG) {
                        VLog.d(TAG, "appsThird: add pkg=" + pkgName);
                    }
                }
            }
        }
        if (this.mAntutuValidPlatform) {
            if (this.mAntutuAppList.size() == 0) {
                setZygoteProperty(0);
            }
            if (this.mAntutuAppList.size() > 0) {
                setZygoteProperty(1);
                return;
            }
            return;
        }
        setZygoteProperty(0);
    }

    private void setZygoteProperty(int n) {
        if (PivotConstant.DEBUG) {
            VLog.d(TAG, "next setZygoteProperty " + n);
        }
        int zygote_antutu = SystemProperties.getInt(PROP_ZYGOTE_ANTUTU, -1);
        if (zygote_antutu != n) {
            SystemProperties.set(PROP_ZYGOTE_ANTUTU, n == 1 ? "1" : "0");
        }
    }

    public void checkPackageInstall(String pkgName) {
        if (!this.mAntutuValidPlatform) {
            return;
        }
        for (String benchPkg : this.thirdZygoteAppList) {
            if (pkgName.contains(benchPkg)) {
                this.mAntutuAppList.add(pkgName);
                if (PivotConstant.DEBUG) {
                    VLog.d(TAG, "antutu pkg install: " + pkgName);
                }
            }
        }
        if (this.mAntutuAppList.size() > 0) {
            setZygoteProperty(1);
        }
    }

    public void checkPackageUninstall(String pkgName) {
        if (!this.mAntutuValidPlatform) {
            return;
        }
        for (String benchPkg : this.thirdZygoteAppList) {
            if (pkgName.contains(benchPkg)) {
                this.mAntutuAppList.remove(pkgName);
                if (PivotConstant.DEBUG) {
                    VLog.d(TAG, "app32_pkg uninstall: " + pkgName);
                }
            }
        }
        if (this.mAntutuAppList.size() == 0) {
            setZygoteProperty(0);
        }
    }
}
