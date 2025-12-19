package com.vivo.services.rms;

import android.os.Bundle;
import com.android.server.am.frozen.policy.BenchMarkMode;
import com.android.server.pm.DexOptHelper;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.vboost.VBoostConstants;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class BenchMarkModeManager {
    public static final int BENCHMARK_MODE_0 = 1;
    public static final int BENCHMARK_MODE_1 = 2;
    public static final int BENCHMARK_MODE_2 = 4;
    public static final int BENCHMARK_MODE_3 = 8;
    private static final String TAG = "BenchMarkModeMgr";
    public static final Object mStateLock = new Object();
    private int mBenchMarkMode = -1;

    private static class Instance {
        private static final BenchMarkModeManager INSTANCE = new BenchMarkModeManager();

        private Instance() {
        }
    }

    public static BenchMarkModeManager getInstance() {
        return Instance.INSTANCE;
    }

    public boolean inAnyBenchMarkMode() {
        boolean z;
        synchronized (mStateLock) {
            z = true;
            if ((this.mBenchMarkMode & 1) == 0 && (this.mBenchMarkMode & 2) == 0 && (this.mBenchMarkMode & 4) == 0 && (this.mBenchMarkMode & 8) == 0) {
                z = false;
            }
        }
        return z;
    }

    public boolean inBenchMarkMode(int mode) {
        boolean z;
        synchronized (mStateLock) {
            z = (this.mBenchMarkMode & mode) != 0;
        }
        return z;
    }

    public void setBenchMarkMode(Bundle bundle) {
        synchronized (mStateLock) {
            int mode = bundle.getInt("mode");
            boolean state = bundle.getBoolean("state");
            if (state) {
                this.mBenchMarkMode |= mode;
            } else {
                this.mBenchMarkMode &= ~mode;
            }
            VSlog.d(TAG, "set bench mark mode: " + mode + ", state: " + state + ", cur mode: " + this.mBenchMarkMode);
            if ((mode & 1) != 0) {
                BenchMarkMode.getInstance().setBenchMarkMode(state);
            } else if ((mode & 2) != 0 || (mode & 4) != 0 || (mode & 8) != 0) {
                BenchMarkMode.getInstance().setContinousStart(state);
            }
        }
    }

    public Bundle getDexFilterInfo(String[] pkgNames) {
        if (pkgNames == null || pkgNames.length == 0) {
            VSlog.e(TAG, "Get dex filter failed, pkgArrays is empty.");
            return null;
        }
        int size = pkgNames.length;
        String[] filterArrays = new String[size];
        String[] reasonArrays = new String[size];
        for (int i = 0; i < size; i++) {
            String pkgName = pkgNames[i];
            String[] dexoptInfo = DexOptHelper.getPkgPrimaryCpuAbiOptimizationInfo(pkgName);
            if (dexoptInfo != null && dexoptInfo.length >= 2) {
                filterArrays[i] = dexoptInfo[0];
                reasonArrays[i] = dexoptInfo[1];
            }
        }
        Bundle dexoptBundle = new Bundle();
        dexoptBundle.putStringArray(VBoostConstants.BUNDLE_KEY_PKG_NAME, pkgNames);
        dexoptBundle.putStringArray(QoSConstants.BUNDLE_KEY_COMPILE_FILTER, filterArrays);
        dexoptBundle.putStringArray("reason", reasonArrays);
        return dexoptBundle;
    }
}
