package com.vivo.services.vpivot.utils;

import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import com.android.server.wm.VivoMultiWindowConfig;
import com.vivo.common.utils.VLog;
import com.vivo.services.daemon.VivoDmServiceProxy;

/* loaded from: classes.dex */
public class PivotShell {
    private static final String TAG = "VP_Shell";
    public static final String VIVO_DAEMON_VERSION_PROP = "persist.vivo.vivo_daemon";
    public static final String VIVO_DAEMON_VERSION_PROP_IS_NULL = "vivo_daemon_version_not_set";

    private static boolean isVivoDaemonEncrypted() {
        if (getVivoDaemonVersion().equals(VIVO_DAEMON_VERSION_PROP_IS_NULL)) {
            return false;
        }
        return true;
    }

    private static String getVivoDaemonVersion() {
        String version = SystemProperties.get(VIVO_DAEMON_VERSION_PROP, VIVO_DAEMON_VERSION_PROP_IS_NULL);
        return version;
    }

    private static String runShellWithRedultAndVerCheck(String cmdWithoutEncrypt, String cmdWithEncrypt) throws RemoteException {
        VivoDmServiceProxy vivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
        if (vivoDmSrvProxy == null) {
            throw new RemoteException();
        }
        try {
            if (isVivoDaemonEncrypted()) {
                return vivoDmSrvProxy.runShellWithResult(cmdWithEncrypt);
            }
            return vivoDmSrvProxy.runShellWithResult(cmdWithoutEncrypt);
        } catch (RemoteException e) {
            VLog.e(TAG, "runShell error " + e);
            return null;
        }
    }

    private static void setHugePageType(String type) {
        String cmdEncrypted = "dBnOPaTg7vHHtV04Jp4ty/ldRhLUf0W+cmxM92jEUIXoIjqXPo+JWDcPBWbsd9UjqahUrzShBuLstfN0CzRf4Ouqtzy+EaICemDKtBahr6lesY/dH1Y+4k3sWXuFvd+Uoy6hyeWqfA87EzR5YyOCGqHtmeQDuIBdTohCzGJ2xt0xpJiHa0PfljFQ4+7H8zA1B3cvyohIE5Rp7T6xt/0EFubqtlda3KkRLvKG5z94NeTB/T1cO95bLYNL6McQHWQhKA5iXIVGx2q/hJxQzb/RYXu6XJiFYS5/I1ovrgMmS8Na/ME6GP8Fs28WhdXpSVLMrQDlKIPh2JgVwdIzNmV1kw==?" + type;
        try {
            runShellWithRedultAndVerCheck("echo @@ > /sys/kernel/mm/transparent_hugepage/enabled", cmdEncrypted);
        } catch (RemoteException e) {
            VLog.e(TAG, "setHugePageType error: " + type);
        }
    }

    public static void setHugePageAlways() {
        setHugePageType("always");
    }

    public static void setHugePageDefault() {
        setHugePageType(VivoMultiWindowConfig.KEY_DEFAULT);
    }

    public static void setHugePageNever() {
        setHugePageType("never");
    }

    public static void setZcacheShrinkType() throws RemoteException {
        String result = "";
        try {
            result = runShellWithRedultAndVerCheck("echo 0_-1 > /sys/zcache/shrink", "lIO4U1CyWtd94BCf6ekWt1TKcgguIkJDFeqD0ARwYYeF3Wk2p9y4QQa4WZ4vJVl+wFvY22SaBmGzdyOwIuqXewl9L9gT6ytrtND1Gj+bcKRtqom9M81aF7ByeZLWsTs6ope1ENiMvn3UbfUgF+dqRaiU3qHGJxRCp4lLWbOTlxHqGK+dtsacvgxzl4YMP64OujT1S2WRP3CNH/U2Loi3xOU3GllV217FNaFag0mXzKfF87t+fBBjDAIgrNgZlVoRfj02mpQYew/K8GJzyKhBsIg0MUQivg3m2MHHWyBtExdz2u2LuPhHrLRTjYWY2qDBhPXsAub0gPqGbCrRy15hhw==");
        } catch (RemoteException e) {
            VLog.e(TAG, "setZcacheShrinkType error: ", e);
        }
        VLog.d(TAG, "setZcacheShrinkType result = " + result);
    }

    public static void setCoreCtlType(int type) {
        String cmdEncrypted = "GFHcTyw4DOyLJqv+7/ns57pioNh9sj77MBOp6rj1NTECircxAyxGi+OQyLciAGfZqvc11qRbPVvaXBoYOt2K2HSHKauRfgxN+2BWf0Gbp03ma3fcRKecFVBE5wywmtQu+Ba/GVtEFGeWEGs442cik2dEsvCyrKRtn00Z6usVO5uHg2cFenFHk2E+3MGzERV1ueqyVBSLu4YKbla3vJuGgLjH5mtijhoLk2eBP0XpSC1wNT8Gh+gotDWiXTfJye/Hsrgeh01EOQ/YlBqwPpL0KSXgwRv3Xtv+mbI/TeS9+jFyXGymSWjKhGhnat7tJU0QLmMsuhYabeqdBdcjRZc+/g==?" + String.valueOf(type);
        try {
            runShellWithRedultAndVerCheck("echo @@ > /sys/devices/system/cpu/cpu7/core_ctl/enable", cmdEncrypted);
        } catch (RemoteException e) {
            VLog.e(TAG, "setCoreCtlTyp error: ", e);
        }
    }
}
