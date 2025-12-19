package com.vivo.services.engineerutile;

import android.content.Context;
import android.os.ServiceManager;
import android.util.Log;
import vendor.factory.hardware.vivoem.IEmCallback;
import vendor.factory.hardware.vivoem.IVivoEm;
import vendor.vivoservices.x.vendor.factory.hardware.vivoem.V1_0.IEmCallback;

/* loaded from: classes.dex */
public class VivoEmInit {
    private static final String TAG = "VivoEmInit";
    private BBKEngineerUtil mBBKEngineerUtil;
    private Context mContext = null;
    private IVivoEm mAidlEmService = null;
    private vendor.vivoservices.x.vendor.factory.hardware.vivoem.V1_0.IVivoEm mHidlEmService = null;

    public VivoEmInit(Context context) {
        this.mBBKEngineerUtil = null;
        this.mBBKEngineerUtil = new BBKEngineerUtil(context);
    }

    class EmAidlCallback extends IEmCallback.Stub {
        EmAidlCallback() {
        }

        @Override // vendor.factory.hardware.vivoem.IEmCallback
        public boolean callbackToClient(String data, String name, String action, String extra) {
            if (data == null) {
                return false;
            }
            try {
                Log.d(VivoEmInit.TAG, "callbackToClient:" + data);
                if ("sendBroadcastFromAtcid".equals(data)) {
                    VivoEmInit.this.mBBKEngineerUtil.sendBroadcastFromAtcid(name, action, extra);
                } else if ("startActivityFromAtcid".equals(data)) {
                    VivoEmInit.this.mBBKEngineerUtil.startActivityFromAtcid(name, action, extra);
                } else if ("stopActivityFromAtcid".equals(data)) {
                    VivoEmInit.this.mBBKEngineerUtil.stopActivityFromAtcid(name, action, extra);
                } else if ("startServiceFromAtcid".equals(data)) {
                    VivoEmInit.this.mBBKEngineerUtil.startServiceFromAtcid(name, action, extra);
                } else if ("stopServiceFromAtcid".equals(data)) {
                    VivoEmInit.this.mBBKEngineerUtil.stopServiceFromAtcid(name, action, extra);
                } else {
                    if ("isServiceWork".equals(data)) {
                        int work = VivoEmInit.this.mBBKEngineerUtil.isServiceWork(name);
                        return work == 1;
                    }
                    if ("checkFactoryApkPath".equals(data)) {
                        return VivoEmInit.this.mBBKEngineerUtil.checkFactoryApkPath(name);
                    }
                    return false;
                }
                return true;
            } catch (Exception ex) {
                Log.e(VivoEmInit.TAG, "callbackToClient Exception", ex);
                return false;
            }
        }

        @Override // vendor.factory.hardware.vivoem.IEmCallback
        public String callbackEngineerMode(String data) {
            if (data == null) {
                return null;
            }
            Log.d(VivoEmInit.TAG, "callbackEngineerMode:" + data);
            return data;
        }

        @Override // vendor.factory.hardware.vivoem.IEmCallback
        public int getInterfaceVersion() {
            Log.d(VivoEmInit.TAG, "getInterfaceVersion:");
            return 1;
        }

        @Override // vendor.factory.hardware.vivoem.IEmCallback
        public String getInterfaceHash() {
            Log.d(VivoEmInit.TAG, "getInterfaceHash:");
            return "none";
        }
    }

    class EmHidlCallback extends IEmCallback.Stub {
        EmHidlCallback() {
        }

        @Override // vendor.vivoservices.x.vendor.factory.hardware.vivoem.V1_0.IEmCallback
        public boolean callbackToClient(String data, String name, String action, String extra) {
            if (data == null) {
                return false;
            }
            try {
                Log.d(VivoEmInit.TAG, "callbackToClient:" + data);
                if ("sendBroadcastFromAtcid".equals(data)) {
                    VivoEmInit.this.mBBKEngineerUtil.sendBroadcastFromAtcid(name, action, extra);
                } else if ("startActivityFromAtcid".equals(data)) {
                    VivoEmInit.this.mBBKEngineerUtil.startActivityFromAtcid(name, action, extra);
                } else if ("stopActivityFromAtcid".equals(data)) {
                    VivoEmInit.this.mBBKEngineerUtil.stopActivityFromAtcid(name, action, extra);
                } else if ("startServiceFromAtcid".equals(data)) {
                    VivoEmInit.this.mBBKEngineerUtil.startServiceFromAtcid(name, action, extra);
                } else if ("stopServiceFromAtcid".equals(data)) {
                    VivoEmInit.this.mBBKEngineerUtil.stopServiceFromAtcid(name, action, extra);
                } else {
                    if ("isServiceWork".equals(data)) {
                        int work = VivoEmInit.this.mBBKEngineerUtil.isServiceWork(name);
                        return work == 1;
                    }
                    if ("checkFactoryApkPath".equals(data)) {
                        return VivoEmInit.this.mBBKEngineerUtil.checkFactoryApkPath(name);
                    }
                    return false;
                }
                return true;
            } catch (Exception ex) {
                Log.e(VivoEmInit.TAG, "callbackToClient Exception", ex);
                return false;
            }
        }

        @Override // vendor.vivoservices.x.vendor.factory.hardware.vivoem.V1_0.IEmCallback
        public String callbackEngineerMode(String data) {
            if (data == null) {
                return null;
            }
            Log.d(VivoEmInit.TAG, "callbackEngineerMode:" + data);
            return data;
        }

        public int getInterfaceVersion() {
            Log.d(VivoEmInit.TAG, "getInterfaceVersion:");
            return 1;
        }

        public String getInterfaceHash() {
            Log.d(VivoEmInit.TAG, "getInterfaceHash:");
            return "none";
        }
    }

    public void initIVivoEm() {
        if (this.mAidlEmService == null) {
            try {
                this.mAidlEmService = IVivoEm.Stub.asInterface(ServiceManager.getService("vendor.factory.hardware.vivoem.IVivoEm/default"));
            } catch (Exception e) {
                Log.e(TAG, "VivoEm aidl get Exception", e);
            }
            if (this.mAidlEmService == null && this.mHidlEmService == null) {
                try {
                    this.mHidlEmService = vendor.vivoservices.x.vendor.factory.hardware.vivoem.V1_0.IVivoEm.getService();
                } catch (Exception ex) {
                    Log.e(TAG, "VivoEm hidl get Exception", ex);
                }
            }
        }
        try {
            if (this.mAidlEmService != null) {
                EmAidlCallback emAidlCallback = new EmAidlCallback();
                this.mAidlEmService.setServerCallback(emAidlCallback, "BBKEngineerUtileService");
            } else if (this.mHidlEmService != null) {
                EmHidlCallback emHidlCallback = new EmHidlCallback();
                this.mHidlEmService.setServerCallback(emHidlCallback, "BBKEngineerUtileService");
            } else {
                Log.e(TAG, "AidlEmService and HidlEmService are all null!");
            }
        } catch (Exception e2) {
            Log.e(TAG, "initIVivoEm Exception", e2);
        }
    }
}
