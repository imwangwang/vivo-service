package com.android.server.power.stats.dev;

import android.net.NetworkTemplate;
import android.os.IBinder;
import android.os.ServiceManager;
import com.android.server.power.stats.CalcControl;
import com.android.server.power.stats.LogUtils;
import com.android.server.wm.VCD_FF_1;
import com.vivo.services.net.VivoGameNetworkDiagnosis;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/* loaded from: classes.dex */
public final class SysNetInfo {
    private static final SysNetInfo sInstance = new SysNetInfo();
    private long mLastTime = 0;
    private Field mUidField = null;
    private Field mRxPackField = null;
    private Field mTxPackField = null;
    private Field mPackInfoField = null;
    private Field mVivoEntryField = null;
    private Object mStatsUidSession = null;
    private Method mNetworkStatsSize = null;
    private Method mForceUpdateMethod = null;
    private Method mGetSummaryForAllPack = null;
    private Method mNetworkStatsGetValues = null;
    private Object mNetworkUidStatsService = null;
    private final String TAG = CalcControl.Calc.TAG;
    private final Map<String, NetData> mWifiData = new HashMap();
    private final Map<String, NetData> mModemData = new HashMap();

    public static class NetData {
        public final String pkgName;
        public long rx = 0;
        public long tx = 0;
        public final int uid;

        public NetData(int _uid, String _pkgName) {
            this.uid = _uid;
            this.pkgName = _pkgName;
        }
    }

    public static SysNetInfo getInstance() {
        return sInstance;
    }

    public Map<String, NetData> getModemSysNetData(long curTime) {
        return getSysNet(curTime, new NetworkTemplate.Builder(1).setMeteredness(1).build(), this.mModemData);
    }

    public Map<String, NetData> getWifiSysNetData(long curTime) {
        return getSysNet(curTime, new NetworkTemplate.Builder(4).build(), this.mWifiData);
    }

    /* JADX WARN: Removed duplicated region for block: B:61:0x0185  */
    /* JADX WARN: Removed duplicated region for block: B:79:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private java.util.Map<java.lang.String, com.android.server.power.stats.dev.SysNetInfo.NetData> getSysNet(long r23, android.net.NetworkTemplate r25, java.util.Map<java.lang.String, com.android.server.power.stats.dev.SysNetInfo.NetData> r26) throws java.lang.IllegalAccessException, java.lang.IllegalArgumentException, java.lang.reflect.InvocationTargetException {
        /*
            Method dump skipped, instructions count: 433
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.power.stats.dev.SysNetInfo.getSysNet(long, android.net.NetworkTemplate, java.util.Map):java.util.Map");
    }

    static /* synthetic */ NetData lambda$getSysNet$0(int uid, String pkg, String k) {
        return new NetData(uid, pkg);
    }

    static /* synthetic */ NetData lambda$getSysNet$1(NetData tmp, String k) {
        return new NetData(tmp.uid, tmp.pkgName);
    }

    private boolean initNetMethod() throws NoSuchMethodException, ClassNotFoundException, SecurityException {
        if (this.mGetSummaryForAllPack == null) {
            try {
                Class<?> reflectClass = Class.forName("android.net.INetworkStatsSession");
                this.mGetSummaryForAllPack = reflectClass.getMethod("getSummaryForAllPack", NetworkTemplate.class, Long.TYPE, Long.TYPE, Boolean.TYPE);
                LogUtils.d(CalcControl.Calc.TAG, "Init mGetSummaryForAllPack successfully.");
            } catch (ClassNotFoundException | NoSuchMethodException e) {
                LogUtils.e(CalcControl.Calc.TAG, "Can't find getSummaryForAllPack in INetworkStatsSession." + e, System.currentTimeMillis(), "init");
                return true;
            }
        }
        if (this.mPackInfoField == null) {
            try {
                Class<?> reflectClass2 = getClass("android.net.VivoNetworkStats$VivoNetworkStatsImpl$VivoEntryImpl");
                this.mPackInfoField = reflectClass2.getDeclaredField("packInfo");
                LogUtils.d(CalcControl.Calc.TAG, "Init mPackInfoField successfully.");
            } catch (ClassNotFoundException | NoSuchFieldException e2) {
                LogUtils.e(CalcControl.Calc.TAG, "Can't find packInfo in VivoEntryImpl." + e2, System.currentTimeMillis(), "init");
                return true;
            }
        }
        if (this.mNetworkStatsGetValues == null || this.mNetworkStatsSize == null) {
            try {
                Class<?> reflectClass3 = getClass("android.net.VivoNetworkStats");
                Class<?> entryClass = getClass("android.net.VivoNetworkStats$Entry");
                this.mNetworkStatsSize = reflectClass3.getMethod(VCD_FF_1.KEY_SIZE, new Class[0]);
                this.mNetworkStatsGetValues = reflectClass3.getMethod("getValues", Integer.TYPE, entryClass);
                LogUtils.d(CalcControl.Calc.TAG, "Init mNetworkStatsSize, mNetworkStatsGetValues successfully.");
            } catch (ClassNotFoundException | NoSuchMethodException e3) {
                LogUtils.e(CalcControl.Calc.TAG, "Can't find methods in VivoNetworkStats." + e3, System.currentTimeMillis(), "init");
                return true;
            }
        }
        if (this.mVivoEntryField == null || this.mRxPackField == null) {
            try {
                Class<?> reflectClass4 = getClass("android.net.VivoNetworkStats$Entry");
                this.mVivoEntryField = reflectClass4.getDeclaredField("mVivoEntry");
                this.mRxPackField = reflectClass4.getDeclaredField("rxPackets");
                this.mTxPackField = reflectClass4.getDeclaredField("rxPackets");
                this.mUidField = reflectClass4.getDeclaredField("uid");
                LogUtils.d(CalcControl.Calc.TAG, "Init mVivoEntryField, mTxBytesField, mRxBytesField, mUidField  successfully.");
            } catch (ClassNotFoundException | NoSuchFieldException e4) {
                LogUtils.e(CalcControl.Calc.TAG, "Can't find fields in VivoNetworkStats$Entry." + e4, System.currentTimeMillis(), "init");
                return true;
            }
        }
        if (this.mStatsUidSession == null) {
            try {
                Class<?> reflectClass5 = Class.forName(VivoGameNetworkDiagnosis.INetworkStatsService.TARGET_CLASS);
                Method method = reflectClass5.getMethod("asInterface", IBinder.class);
                Class<?> reflectClass6 = Class.forName("android.net.INetworkStatsService");
                this.mNetworkUidStatsService = method.invoke(null, ServiceManager.getService("netstats"));
                Method method2 = reflectClass6.getMethod("openSession", new Class[0]);
                this.mStatsUidSession = method2.invoke(this.mNetworkUidStatsService, new Object[0]);
                this.mForceUpdateMethod = reflectClass6.getMethod("forceUpdate", new Class[0]);
                if (this.mStatsUidSession == null) {
                    return true;
                }
            } catch (Exception e5) {
                LogUtils.e(CalcControl.Calc.TAG, "Can't find mNetworkUidStatsService" + e5, System.currentTimeMillis(), "init");
                return true;
            }
        }
        return false;
    }

    private Class<?> getClass(String name) throws ClassNotFoundException {
        try {
            return Class.forName(name);
        } catch (Exception e) {
            return Class.forName("android.net.connectivity." + name);
        }
    }
}
