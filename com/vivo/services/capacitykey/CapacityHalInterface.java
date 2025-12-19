package com.vivo.services.capacitykey;

import android.os.RemoteException;
import android.os.ServiceManager;
import java.util.ArrayList;
import vendor.vivo.hardware.capacity_key.ICapacityKeyAidl;
import vendor.vivo.hardware.capacity_key.V1_0.ICapacityKey;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class CapacityHalInterface {
    private static final String TAG = "BBKCapacityService";
    private static final Object mVforceLock = new Object();
    private static ICapacityKey mVforceHal = null;
    private static ICapacityKeyAidl mVforceAidl = null;
    public static boolean isSupporAidl = false;

    CapacityHalInterface() {
    }

    private static ICapacityKeyAidl getAidlService() {
        if (mVforceAidl == null) {
            try {
                mVforceAidl = ICapacityKeyAidl.Stub.asInterface(ServiceManager.checkService("vendor.vivo.hardware.capacity_key.ICapacityKeyAidl/default"));
                if (mVforceAidl == null) {
                    VSlog.i(TAG, "capacity AIDL service not exsit");
                } else {
                    VSlog.i(TAG, "getCapacityKeyAIDL Service  success!!!");
                }
            } catch (Exception e) {
                mVforceAidl = null;
                e.printStackTrace();
            }
        }
        return mVforceAidl;
    }

    public static void Init() {
        isSupporAidl = isSupporAidlService();
    }

    private static boolean isSupporAidlService() {
        ICapacityKeyAidl aidlService = getAidlService();
        if (aidlService != null) {
            VSlog.d(TAG, "support AIDL service");
            return true;
        }
        getHidlService();
        VSlog.d(TAG, "support HIDL service");
        return false;
    }

    private static ICapacityKey getHidlService() {
        if (mVforceHal == null) {
            try {
                mVforceHal = ICapacityKey.getService();
            } catch (RemoteException e) {
                mVforceHal = null;
                e.printStackTrace();
            }
        }
        return mVforceHal;
    }

    public static String vforceSysFileRead(String node) throws RemoteException {
        String res = "";
        VSlog.i(TAG, "vforceSysFileRead  " + node);
        try {
            if (mVforceAidl != null) {
                res = mVforceAidl.vforceSysFileRead(node);
            } else if (mVforceHal != null) {
                res = mVforceHal.vforceSysFileRead(node);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return res;
    }

    public static int SetServiceState(byte[] appName) {
        VSlog.i(TAG, "called ServiceState is  " + appName);
        try {
            if (mVforceAidl != null) {
                int ret = mVforceAidl.SetServiceState(appName);
                return ret;
            }
            if (mVforceHal == null) {
                return 0;
            }
            ArrayList<Byte> byteList = new ArrayList<>();
            for (byte b : appName) {
                byteList.add(Byte.valueOf(b));
            }
            int ret2 = mVforceHal.SetServiceState(byteList);
            return ret2;
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    public static int SetSensitivity(int index, int sensitivity) throws RemoteException {
        int res = 0;
        VSlog.i(TAG, "SetSensitivity:index = " + index + " sensitivity = " + sensitivity);
        try {
            if (mVforceAidl != null) {
                res = mVforceAidl.set_sensitivity(index, sensitivity);
            } else if (mVforceHal != null) {
                res = mVforceHal.set_sensitivity(index, sensitivity);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return res;
    }
}
