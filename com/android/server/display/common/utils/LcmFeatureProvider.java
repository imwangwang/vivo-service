package com.android.server.display.common.utils;

import vendor.vivo.hardware.lcmctl.ILcmCtl;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class LcmFeatureProvider {
    private static final String TAG = "LcmFeatureProvider";
    private static boolean mIsDebug = false;

    public static boolean isSupport() {
        ILcmCtl aidlService = VivoLcmUtils.getAidlLcmCtl();
        if (aidlService != null) {
            try {
                return aidlService.isFeatureSupport();
            } catch (Exception e) {
                VSlog.e(TAG, "isFeatureSupport failed: " + e);
                return false;
            }
        }
        vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl hidlService = VivoLcmUtils.getHidlLcmCtl();
        if (hidlService != null) {
            try {
                return hidlService.isFeatureSupport();
            } catch (Exception e2) {
                VSlog.e(TAG, "isFeatureSupport failed: " + e2);
                return false;
            }
        }
        return false;
    }

    public static String getVersion() {
        ILcmCtl aidlService = VivoLcmUtils.getAidlLcmCtl();
        if (aidlService != null) {
            try {
                return aidlService.getFeatureVersion();
            } catch (Exception e) {
                VSlog.e(TAG, "getFeatureVersion failed: " + e);
                return null;
            }
        }
        vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl hidlService = VivoLcmUtils.getHidlLcmCtl();
        if (hidlService != null) {
            try {
                return hidlService.getFeatureVersion();
            } catch (Exception e2) {
                VSlog.e(TAG, "getFeatureVersion failed: " + e2);
                return null;
            }
        }
        return null;
    }

    public static boolean isDebug() {
        return mIsDebug;
    }

    public static boolean isFeatureSupport() {
        ILcmCtl aidlService = VivoLcmUtils.getAidlLcmCtl();
        if (aidlService != null) {
            try {
                return aidlService.isFeatureSupport();
            } catch (Exception e) {
                VSlog.e(TAG, "isFeatureSupport failed: " + e);
                return false;
            }
        }
        vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl hidlService = VivoLcmUtils.getHidlLcmCtl();
        if (hidlService != null) {
            try {
                return hidlService.isFeatureSupport();
            } catch (Exception e2) {
                VSlog.e(TAG, "isFeatureSupport failed: " + e2);
                return false;
            }
        }
        return false;
    }

    public static String getFeatureVersion() {
        ILcmCtl aidlService = VivoLcmUtils.getAidlLcmCtl();
        if (aidlService != null) {
            try {
                return aidlService.getFeatureVersion();
            } catch (Exception e) {
                VSlog.e(TAG, "getFeatureVersion failed: " + e);
                return null;
            }
        }
        vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl hidlService = VivoLcmUtils.getHidlLcmCtl();
        if (hidlService != null) {
            try {
                return hidlService.getFeatureVersion();
            } catch (Exception e2) {
                VSlog.e(TAG, "getFeatureVersion failed: " + e2);
                return null;
            }
        }
        return null;
    }

    public static boolean hasFeature(String name) {
        ILcmCtl aidlService = VivoLcmUtils.getAidlLcmCtl();
        if (aidlService != null) {
            try {
                return aidlService.hasFeature(name);
            } catch (Exception e) {
                VSlog.e(TAG, "hasFeature failed: " + e);
                return false;
            }
        }
        vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl hidlService = VivoLcmUtils.getHidlLcmCtl();
        if (hidlService != null) {
            try {
                return hidlService.hasFeature(name);
            } catch (Exception e2) {
                VSlog.e(TAG, "hasFeature failed: " + e2);
                return false;
            }
        }
        return false;
    }

    public static String getFeatureAttribute(String feature, String attr, String defaultValue) {
        ILcmCtl aidlService = VivoLcmUtils.getAidlLcmCtl();
        if (aidlService != null) {
            try {
                return aidlService.getFeatureAttribute(feature, attr, defaultValue);
            } catch (Exception e) {
                VSlog.e(TAG, "getFeatureAttribute failed: " + e);
                return null;
            }
        }
        vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl hidlService = VivoLcmUtils.getHidlLcmCtl();
        if (hidlService != null) {
            try {
                return hidlService.getFeatureAttribute(feature, attr, defaultValue);
            } catch (Exception e2) {
                VSlog.e(TAG, "getFeatureAttribute failed: " + e2);
                return null;
            }
        }
        return null;
    }
}
