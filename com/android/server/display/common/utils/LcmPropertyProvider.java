package com.android.server.display.common.utils;

import android.os.RemoteException;
import vendor.vivo.hardware.lcmctl.ILcmCtl;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class LcmPropertyProvider {
    private static final String TAG = "LcmPropertyProvider";
    private static boolean mIsDebug = false;

    public static boolean isSupport() {
        ILcmCtl aidlService = VivoLcmUtils.getAidlLcmCtl();
        if (aidlService != null) {
            try {
                return aidlService.isPropSupport();
            } catch (RemoteException e) {
                VSlog.e(TAG, "isPropSupport failed: " + e);
                return false;
            }
        }
        vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl hidlService = VivoLcmUtils.getHidlLcmCtl();
        if (hidlService != null) {
            try {
                return hidlService.isPropSupport();
            } catch (RemoteException e2) {
                VSlog.e(TAG, "isPropSupport failed: " + e2);
                return false;
            }
        }
        return false;
    }

    public static String getVersion() {
        ILcmCtl aidlService = VivoLcmUtils.getAidlLcmCtl();
        if (aidlService != null) {
            try {
                return aidlService.getPropVersion();
            } catch (RemoteException e) {
                VSlog.e(TAG, "getPropVersion failed: " + e);
                return null;
            }
        }
        vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl hidlService = VivoLcmUtils.getHidlLcmCtl();
        if (hidlService != null) {
            try {
                return hidlService.getPropVersion();
            } catch (RemoteException e2) {
                VSlog.e(TAG, "getPropVersion failed: " + e2);
                return null;
            }
        }
        return null;
    }

    public static boolean isDebug() {
        return mIsDebug;
    }

    public static boolean getBoolean(String prop) {
        return getBoolean(prop, false);
    }

    public static boolean getBoolean(String prop, boolean bDefault) {
        String value = getProp(prop, Boolean.toString(bDefault));
        if (value != null) {
            try {
                return Boolean.parseBoolean(value);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
        return bDefault;
    }

    public static int getInt(String prop) {
        return getInt(prop, -1);
    }

    public static int getInt(String prop, int iDefault) {
        String value = getProp(prop, Integer.toString(iDefault));
        if (value != null) {
            try {
                return Integer.parseInt(value);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
                return -1;
            }
        }
        return -1;
    }

    public static long getLong(String prop) {
        return getLong(prop, -1L);
    }

    public static long getLong(String prop, long lDefault) {
        String value = getProp(prop, Long.toString(lDefault));
        if (value != null) {
            try {
                return Long.parseLong(value);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
                return -1L;
            }
        }
        return -1L;
    }

    public static String getString(String prop) {
        return getString(prop, "null");
    }

    public static String getString(String prop, String sDefault) {
        return getProp(prop, sDefault);
    }

    public static boolean isPropSupport() {
        ILcmCtl aidlService = VivoLcmUtils.getAidlLcmCtl();
        if (aidlService != null) {
            try {
                return aidlService.isPropSupport();
            } catch (RemoteException e) {
                VSlog.e(TAG, "isPropSupport failed: " + e);
                return false;
            }
        }
        vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl hidlService = VivoLcmUtils.getHidlLcmCtl();
        if (hidlService != null) {
            try {
                return hidlService.isPropSupport();
            } catch (RemoteException e2) {
                VSlog.e(TAG, "isPropSupport failed: " + e2);
                return false;
            }
        }
        return false;
    }

    public static boolean hasProperty(String name) {
        ILcmCtl aidlService = VivoLcmUtils.getAidlLcmCtl();
        if (aidlService != null) {
            try {
                return aidlService.hasProperty(name);
            } catch (Exception e) {
                VSlog.e(TAG, "hasProperty failed: " + e);
                return false;
            }
        }
        vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl hidlService = VivoLcmUtils.getHidlLcmCtl();
        if (hidlService != null) {
            try {
                return hidlService.hasProperty(name);
            } catch (Exception e2) {
                VSlog.e(TAG, "hasProperty failed: " + e2);
                return false;
            }
        }
        return false;
    }

    public static String getPropVersion() {
        ILcmCtl aidlService = VivoLcmUtils.getAidlLcmCtl();
        if (aidlService != null) {
            try {
                return aidlService.getPropVersion();
            } catch (RemoteException e) {
                VSlog.e(TAG, "getPropVersion failed: " + e);
                return null;
            }
        }
        vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl hidlService = VivoLcmUtils.getHidlLcmCtl();
        if (hidlService != null) {
            try {
                return hidlService.getPropVersion();
            } catch (RemoteException e2) {
                VSlog.e(TAG, "getPropVersion failed: " + e2);
                return null;
            }
        }
        return null;
    }

    public static String getProp(String prop, String defaultValue) {
        ILcmCtl aidlService = VivoLcmUtils.getAidlLcmCtl();
        if (aidlService != null) {
            try {
                return aidlService.getProp(prop, defaultValue);
            } catch (RemoteException e) {
                VSlog.e(TAG, "getProp failed: " + e);
                return null;
            }
        }
        vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl hidlService = VivoLcmUtils.getHidlLcmCtl();
        if (hidlService != null) {
            try {
                return hidlService.getProp(prop, defaultValue);
            } catch (RemoteException e2) {
                VSlog.e(TAG, "getProp failed: " + e2);
                return null;
            }
        }
        return null;
    }

    public static boolean setProp(String prop, String value) {
        ILcmCtl aidlService = VivoLcmUtils.getAidlLcmCtl();
        if (aidlService != null) {
            try {
                return aidlService.setProp(prop, value);
            } catch (RemoteException e) {
                VSlog.e(TAG, "setProp failed: " + e);
                return false;
            }
        }
        vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl hidlService = VivoLcmUtils.getHidlLcmCtl();
        if (hidlService != null) {
            try {
                return hidlService.setProp(prop, value);
            } catch (RemoteException e2) {
                VSlog.e(TAG, "setProp failed: " + e2);
                return false;
            }
        }
        return false;
    }
}
