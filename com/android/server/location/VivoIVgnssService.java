package com.android.server.location;

import android.content.Context;
import android.os.Binder;
import android.os.IBinder;
import android.os.IHwBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import com.android.server.location.VivoLowPowerGeofenceManager;
import com.android.server.location.vcode.TaskLowPowerEngine;
import com.vivo.common.utils.VLog;
import java.util.ArrayList;
import java.util.HashMap;
import vendor.vivo.hardware.vgnss.IVgnss;
import vendor.vivo.hardware.vgnss.IVgnssCallback;
import vendor.vivo.hardware.vgnss.V1_0.IVgnss;
import vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback;

/* loaded from: classes.dex */
public class VivoIVgnssService {
    private static final int SUPPORT_DECLARED = 1;
    private static final int SUPPORT_ERROR = 0;
    private static final int SUPPORT_NOT_DECLARED = 2;
    private static final String TAG = "VivoVgnssService";
    private static volatile VivoIVgnssService sInstance = null;
    private IVgnss mAidlGnss = null;
    private vendor.vivo.hardware.vgnss.V1_0.IVgnss mHidlGnss = null;
    private VGnssAidlCallback mVGnssAidlCallback = null;
    private VGnssHidlCallback mVGnssHidlCallback = null;
    private int mSupport = 0;
    private boolean mIsAidlSetLowPowerCallback = false;
    private boolean mIsHidlSetLowPowerCallback = false;
    private boolean mIsAidlSetLowPowerEncrypt = false;
    private boolean mIsHidlSetLowPowerEncrypt = false;
    private final IBinder.DeathRecipient mDeathRecipient = new IBinder.DeathRecipient() { // from class: com.android.server.location.VivoIVgnssService.1
        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            VLog.i(VivoIVgnssService.TAG, "binderDied");
            VivoIVgnssService.this.mAidlGnss = null;
            VivoIVgnssService.this.mIsAidlSetLowPowerCallback = false;
            VivoIVgnssService.this.mIsAidlSetLowPowerEncrypt = false;
        }
    };
    private final IHwBinder.DeathRecipient mHwDeathRecipient = new IHwBinder.DeathRecipient() { // from class: com.android.server.location.VivoIVgnssService.2
        public void serviceDied(long cookie) {
            VLog.i(VivoIVgnssService.TAG, "serviceDied: cookie = " + cookie);
            VivoIVgnssService.this.mHidlGnss = null;
            VivoIVgnssService.this.mIsHidlSetLowPowerCallback = false;
            VivoIVgnssService.this.mIsHidlSetLowPowerEncrypt = false;
        }
    };

    private VivoIVgnssService() {
    }

    public static VivoIVgnssService getInstance() {
        if (sInstance == null) {
            synchronized (VivoIVgnssService.class) {
                if (sInstance == null) {
                    sInstance = new VivoIVgnssService();
                }
            }
        }
        return sInstance;
    }

    public boolean isSupportGnssAidl() {
        int i = 1;
        if (this.mSupport == 1) {
            return true;
        }
        if (this.mSupport != 2 && this.mSupport == 0) {
            try {
                boolean isDeclared = ServiceManager.isDeclared(IVgnss.DESCRIPTOR + "/default");
                if (!isDeclared) {
                    i = 2;
                }
                this.mSupport = i;
                VLog.d(TAG, "isSupportGnssAidl:" + isDeclared);
                return isDeclared;
            } catch (Exception e) {
                this.mSupport = 0;
                VLog.d(TAG, e.toString());
            }
        }
        return false;
    }

    public boolean isEnable() {
        if (isSupportGnssAidl()) {
            return isAidlEnable();
        }
        return this.mSupport != 0 && isHidlEnable();
    }

    public boolean isAidlEnable() throws RemoteException {
        if (this.mAidlGnss == null) {
            initAidlGnss();
        }
        return this.mAidlGnss != null;
    }

    public boolean isHidlEnable() {
        if (this.mHidlGnss == null) {
            initHidlGnss();
        }
        return this.mHidlGnss != null;
    }

    public IVgnss getAidlGnss() {
        return this.mAidlGnss;
    }

    public vendor.vivo.hardware.vgnss.V1_0.IVgnss getHidlGnss() {
        return this.mHidlGnss;
    }

    private void initAidlGnss() throws RemoteException {
        if (this.mAidlGnss == null) {
            try {
                String[] descriptor = ServiceManager.getDeclaredInstances(IVgnss.DESCRIPTOR);
                if (descriptor != null && descriptor.length > 0) {
                    VLog.i(TAG, "get vivo gnss hal aidl size:" + descriptor.length);
                    int length = descriptor.length;
                    int i = 0;
                    while (true) {
                        if (i >= length) {
                            break;
                        }
                        String des = descriptor[i];
                        this.mAidlGnss = IVgnss.Stub.asInterface(Binder.allowBlocking(ServiceManager.waitForDeclaredService(IVgnss.DESCRIPTOR + "/" + des)));
                        if (this.mAidlGnss != null) {
                            VLog.i(TAG, "get vivo gnss hal aidl: des=" + IVgnss.DESCRIPTOR + "/" + des + ",suc," + this.mAidlGnss);
                            this.mAidlGnss.asBinder().linkToDeath(this.mDeathRecipient, 0);
                            break;
                        } else {
                            VLog.i(TAG, "get vivo gnss hal aidl: des=" + IVgnss.DESCRIPTOR + "/" + des + ",fail");
                            i++;
                        }
                    }
                    return;
                }
                VLog.e(TAG, "get vivo gnss hal aidl: no DESCRIPTOR");
            } catch (Exception e) {
                VLog.e(TAG, e.toString());
            }
        }
    }

    private void initHidlGnss() {
        if (this.mHidlGnss == null) {
            try {
                this.mHidlGnss = vendor.vivo.hardware.vgnss.V1_0.IVgnss.getService();
                VLog.i(TAG, "get vivo gnss hal: mGnss = " + this.mHidlGnss);
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.asBinder().linkToDeath(this.mHwDeathRecipient, 0L);
                }
            } catch (Exception e) {
                VLog.e(TAG, "initHidlGnss:" + e.toString());
            }
        }
    }

    public void setAgpsEnable(int enable) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.setAgpsEnable(enable);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.setAgpsEnable(enable);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "setAgpsEnable:" + e.toString());
        }
    }

    public void setCurrentSuplProfile(String name, String host, String port, String tls) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.setCurrentSuplProfile(name, host, port, tls);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.setCurrentSuplProfile(name, host, port, tls);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "setCurrentSuplProfile:" + e.toString());
        }
    }

    public void setSuplProfile(String name, String host, String port, String tls) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.setSuplProfile(name, host, port, tls);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.setSuplProfile(name, host, port, tls);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "setSuplProfile:" + e.toString());
        }
    }

    public void reinitAgps() {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.reinitAgps();
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.reinitAgps();
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "reinitAgps:" + e.toString());
        }
    }

    public String cors_get_decrypt_account() {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    return this.mAidlGnss.cors_get_decrypt_account();
                }
                return null;
            }
            initHidlGnss();
            if (this.mHidlGnss != null) {
                return this.mHidlGnss.cors_get_decrypt_account();
            }
            return null;
        } catch (RemoteException e) {
            VLog.e(TAG, "cors_get_decrypt_account:" + e.toString());
            return null;
        }
    }

    public void cors_dispatch_account(String account, String passwd, String hash, String accountEncrypted, String passwdEncrypt) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.cors_dispatch_account(account, passwd, hash, accountEncrypted, passwdEncrypt);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.cors_dispatch_account(account, passwd, hash, accountEncrypted, passwdEncrypt);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "cors_dispatch_account:" + e.toString());
        }
    }

    public void cors_update_account(String account, String passwd, String hash, String accountEncrypted, String passwdEncrypt) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.cors_update_account(account, passwd, hash, accountEncrypted, passwdEncrypt);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.cors_update_account(account, passwd, hash, accountEncrypted, passwdEncrypt);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "cors_update_account:" + e.toString());
        }
    }

    public String cors_get_qxwz_did() {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                return this.mAidlGnss != null ? this.mAidlGnss.cors_get_qxwz_did() : "";
            }
            initHidlGnss();
            return this.mHidlGnss != null ? this.mHidlGnss.cors_get_qxwz_did() : "";
        } catch (RemoteException e) {
            VLog.e(TAG, "cors_get_qxwz_did:" + e.toString());
            return "";
        }
    }

    public void setGeofenceCallback(Context context) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null && !this.mIsAidlSetLowPowerCallback) {
                    if (this.mVGnssAidlCallback == null) {
                        this.mVGnssAidlCallback = new VGnssAidlCallback(context);
                    }
                    this.mAidlGnss.setGeofenceCallback(this.mVGnssAidlCallback);
                    this.mIsAidlSetLowPowerCallback = true;
                    VLog.d(TAG, "setGeofenceCallback aidl");
                    return;
                }
                return;
            }
            initHidlGnss();
            if (this.mHidlGnss != null && !this.mIsHidlSetLowPowerCallback) {
                if (this.mVGnssHidlCallback == null) {
                    this.mVGnssHidlCallback = new VGnssHidlCallback(context);
                }
                this.mHidlGnss.setGeofenceCallback(this.mVGnssHidlCallback);
                this.mIsHidlSetLowPowerCallback = true;
                VLog.d(TAG, "setGeofenceCallback hidl");
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "setGeofenceCallback:" + e.toString());
            this.mIsAidlSetLowPowerCallback = false;
            this.mIsHidlSetLowPowerCallback = false;
        }
    }

    public void setReportLocEnable(int enable) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.setReportLocEnable(enable);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.setReportLocEnable(enable);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "setReportLocEnable:" + e.toString());
        }
    }

    public void requestDramUpdate() {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.requestDramUpdate();
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.requestDramUpdate();
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "requestDramUpdate:" + e.toString());
        }
    }

    public void updateDramFinish() {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.updateDramFinish();
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.updateDramFinish();
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "updateDramFinish:" + e.toString());
        }
    }

    public void setScanEnableStatus(int status) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.setScanEnableStatus(status);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.setScanEnableStatus(status);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "setScanEnableStatus:" + e.toString());
        }
    }

    public void sendApLocation(int age, double latitude, double longitude, int type) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.sendApLocation(age, latitude, longitude, type);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.sendApLocation(age, latitude, longitude, type);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "sendApLocation:" + e.toString());
        }
    }

    public void setGeofenceCycle(GeofencePoint object) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    IVgnss.GeofencePoint iObject = new IVgnss.GeofencePoint();
                    iObject.id = object.id;
                    iObject.lat = object.lat;
                    iObject.lng = object.lng;
                    iObject.radius = object.radius;
                    this.mAidlGnss.setGeofenceCycle(iObject);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    IVgnss.GeofencePoint iObject2 = new IVgnss.GeofencePoint();
                    iObject2.id = object.id;
                    iObject2.lat = object.lat;
                    iObject2.lng = object.lng;
                    iObject2.radius = object.radius;
                    this.mHidlGnss.setGeofenceCycle(iObject2);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "setGeofenceCycle:" + e.toString());
        }
    }

    public void setGeofenceWifi(GeofenceWifiList object) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    IVgnss.GeofenceWifiList iObject = new IVgnss.GeofenceWifiList();
                    iObject.id = object.id;
                    iObject.count = object.count;
                    iObject.level = object.level;
                    iObject.wifiLists = object.wifiLists;
                    this.mAidlGnss.setGeofenceWifi(iObject);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    IVgnss.GeofenceWifiList iObject2 = new IVgnss.GeofenceWifiList();
                    iObject2.id = object.id;
                    iObject2.count = object.count;
                    iObject2.level = object.level;
                    iObject2.wifiLists = object.wifiLists;
                    this.mHidlGnss.setGeofenceWifi(iObject2);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "setGeofenceWifi:" + e.toString());
        }
    }

    public void clearGeofenceCycle(int index) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.clearGeofenceCycle(index);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.clearGeofenceCycle(index);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "clearGeofenceCycle:" + e.toString());
        }
    }

    public void clearGeofencePolygon(int index) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.clearGeofencePolygon(index);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.clearGeofencePolygon(index);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "clearGeofencePolygon:" + e.toString());
        }
    }

    public void clearGeofenceWifi(int index) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.clearGeofenceWifi(index);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.clearGeofenceWifi(index);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "clearGeofenceWifi:" + e.toString());
        }
    }

    public void setDebugCmd(int cmd) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.setDebugCmd(cmd);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.setDebugCmd(cmd);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "setDebugCmd:" + e.toString());
        }
    }

    public void sendApScanWifiList(ApScanWifiResult object) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    IVgnss.ApScanWifiResult iObject = new IVgnss.ApScanWifiResult();
                    iObject.count = object.count;
                    iObject.bssid = object.bssid;
                    iObject.rssi = object.rssi;
                    iObject.age = object.age;
                    this.mAidlGnss.sendApScanWifiList(iObject);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    IVgnss.ApScanWifiResult iObject2 = new IVgnss.ApScanWifiResult();
                    iObject2.count = object.count;
                    iObject2.bssid = object.bssid;
                    iObject2.rssi = object.rssi;
                    iObject2.age = object.age;
                    this.mHidlGnss.sendApScanWifiList(iObject2);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "sendApScanWifiList:" + e.toString());
        }
    }

    public void sendUtcTimeToScp(long time) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.sendUtcTimeToScp(time);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.sendUtcTimeToScp(time);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "sendUtcTimeToScp:" + e.toString());
        }
    }

    public void requestScpUpdateVCode() {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.requestScpUpdateVCode();
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.requestScpUpdateVCode();
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "requestScpUpdateVCode:" + e.toString());
        }
    }

    public void setInitialEncryptLocation(double lat, double lng) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null && !this.mIsAidlSetLowPowerEncrypt) {
                    this.mAidlGnss.setInitialEncryptLocation(lat, lng);
                    this.mIsAidlSetLowPowerEncrypt = true;
                    VLog.d(TAG, "setInitialEncryptLocation aidl");
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null && !this.mIsHidlSetLowPowerEncrypt) {
                    this.mHidlGnss.setInitialEncryptLocation(lat, lng);
                    this.mIsHidlSetLowPowerEncrypt = true;
                    VLog.d(TAG, "setInitialEncryptLocation hidl");
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "setInitialEncryptLocation:" + e.toString());
            this.mIsAidlSetLowPowerEncrypt = false;
            this.mIsHidlSetLowPowerEncrypt = false;
        }
    }

    public void setLoopLopEnable(int support) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    this.mAidlGnss.setLoopLopEnable(support);
                }
            } else {
                initHidlGnss();
                if (this.mHidlGnss != null) {
                    this.mHidlGnss.setLoopLopEnable(support);
                }
            }
        } catch (RemoteException e) {
            VLog.e(TAG, "setLoopLopEnable:" + e.toString());
        }
    }

    public int get_garage_process(VendorGarageUtil object) {
        try {
            if (isSupportGnssAidl()) {
                initAidlGnss();
                if (this.mAidlGnss != null) {
                    IVgnss.VendorGarageUtil iObject = new IVgnss.VendorGarageUtil();
                    iObject.valid = object.valid;
                    iObject.mIsSensorRegistered = object.mIsSensorRegistered;
                    iObject.mCurrentTime = object.mCurrentTime;
                    iObject.mInGarage = object.mInGarage;
                    iObject.mInGarageTime = object.mInGarageTime;
                    iObject.mIsMapRequested = object.mIsMapRequested;
                    iObject.mGNSSIsLow = object.mGNSSIsLow;
                    iObject.mMapRequestedTime = object.mMapRequestedTime;
                    iObject.mLastGNSSLocationTime = object.mLastGNSSLocationTime;
                    iObject.mNewNetLocationTime = object.mNewNetLocationTime;
                    iObject.mLastGNSSLocation = object.mLastGNSSLocation;
                    iObject.mNewNetLocation = object.mNewNetLocation;
                    iObject.mCn0AvgEnough = object.mCn0AvgEnough;
                    iObject.mIsLowCn0 = object.mIsLowCn0;
                    iObject.mCn0AvgCount = object.mCn0AvgCount;
                    iObject.mIsNotLowCn0StopTime = object.mIsNotLowCn0StopTime;
                    iObject.mCn0Avg = object.mCn0Avg;
                    iObject.newScanCount = object.newScanCount;
                    iObject.scanCountForNew = object.scanCountForNew;
                    iObject.scanCountForOld = object.scanCountForOld;
                    iObject.startNewScan = object.startNewScan;
                    iObject.wifiScanIsSame = object.wifiScanIsSame;
                    iObject.startOldScan = object.startOldScan;
                    iObject.wifiOldScanStart = object.wifiOldScanStart;
                    iObject.wifiNewScanStart = object.wifiNewScanStart;
                    iObject.wifiSavedEnough = object.wifiSavedEnough;
                    iObject.mBluetoothConnected = object.mBluetoothConnected;
                    iObject.mBluetoothConnectedTime = object.mBluetoothConnectedTime;
                    iObject.mBluetoothType = object.mBluetoothType;
                    iObject.mBluetoothMac = object.mBluetoothMac;
                    iObject.mStepDetected = object.mStepDetected;
                    iObject.mStepDetectedTime = object.mStepDetectedTime;
                    iObject.mStepDetectArrayListSize = object.mStepDetectArrayListSize;
                    return this.mAidlGnss.get_garage_process(iObject);
                }
                return -2;
            }
            initHidlGnss();
            if (this.mHidlGnss != null) {
                IVgnss.VendorGarageUtil iObject2 = new IVgnss.VendorGarageUtil();
                iObject2.valid = object.valid;
                iObject2.mIsSensorRegistered = object.mIsSensorRegistered;
                iObject2.mCurrentTime = object.mCurrentTime;
                iObject2.mInGarage = object.mInGarage;
                iObject2.mInGarageTime = object.mInGarageTime;
                iObject2.mIsMapRequested = object.mIsMapRequested;
                iObject2.mGNSSIsLow = object.mGNSSIsLow;
                iObject2.mMapRequestedTime = object.mMapRequestedTime;
                iObject2.mLastGNSSLocationTime = object.mLastGNSSLocationTime;
                iObject2.mNewNetLocationTime = object.mNewNetLocationTime;
                iObject2.mLastGNSSLocation = object.mLastGNSSLocation;
                iObject2.mNewNetLocation = object.mNewNetLocation;
                iObject2.mCn0AvgEnough = object.mCn0AvgEnough;
                iObject2.mIsLowCn0 = object.mIsLowCn0;
                iObject2.mCn0AvgCount = object.mCn0AvgCount;
                iObject2.mIsNotLowCn0StopTime = object.mIsNotLowCn0StopTime;
                iObject2.mCn0Avg = object.mCn0Avg;
                iObject2.newScanCount = object.newScanCount;
                iObject2.scanCountForNew = object.scanCountForNew;
                iObject2.scanCountForOld = object.scanCountForOld;
                iObject2.startNewScan = object.startNewScan;
                iObject2.wifiScanIsSame = object.wifiScanIsSame;
                iObject2.startOldScan = object.startOldScan;
                iObject2.wifiOldScanStart = object.wifiOldScanStart;
                iObject2.wifiNewScanStart = object.wifiNewScanStart;
                iObject2.wifiSavedEnough = object.wifiSavedEnough;
                iObject2.mBluetoothConnected = object.mBluetoothConnected;
                iObject2.mBluetoothConnectedTime = object.mBluetoothConnectedTime;
                iObject2.mBluetoothType = object.mBluetoothType;
                iObject2.mBluetoothMac = object.mBluetoothMac;
                iObject2.mStepDetected = object.mStepDetected;
                iObject2.mStepDetectedTime = object.mStepDetectedTime;
                iObject2.mStepDetectArrayListSize = object.mStepDetectArrayListSize;
                return this.mHidlGnss.get_garage_process(iObject2);
            }
            return -2;
        } catch (Exception e) {
            VLog.e(TAG, "get_garage_process:" + e.toString());
            return -2;
        }
    }

    public class ApScanWifiResult {
        public int[] age;
        public int[][] bssid;
        public int count;
        public int[] rssi;

        public ApScanWifiResult() {
        }
    }

    public class GeofencePoint {
        public int id;
        public double lat;
        public double lng;
        public float radius;

        public GeofencePoint() {
        }
    }

    public class GeofencePolygon {
        public int id;
        public int pointCount;
        public GeofencePoint[] pointLists;

        public GeofencePolygon() {
        }
    }

    public class GeofenceWifiList {
        public int count;
        public int id;
        public int[] level;
        public int[][] wifiLists;

        public GeofenceWifiList() {
        }
    }

    public class VendorGarageUtil {
        public boolean mBluetoothConnected;
        public long mBluetoothConnectedTime;
        public String mBluetoothMac;
        public int mBluetoothType;
        public double[] mCn0Avg;
        public int mCn0AvgCount;
        public boolean mCn0AvgEnough;
        public long mCurrentTime;
        public int mGNSSIsLow;
        public int mInGarage;
        public long mInGarageTime;
        public boolean mIsLowCn0;
        public boolean mIsMapRequested;
        public long mIsNotLowCn0StopTime;
        public boolean mIsSensorRegistered;
        public String mLastGNSSLocation;
        public long mLastGNSSLocationTime;
        public long mMapRequestedTime;
        public String mNewNetLocation;
        public long mNewNetLocationTime;
        public int mStepDetectArrayListSize;
        public boolean mStepDetected;
        public long mStepDetectedTime;
        public int newScanCount;
        public int scanCountForNew;
        public int scanCountForOld;
        public int startNewScan;
        public boolean startOldScan;
        public boolean valid;
        public boolean wifiNewScanStart;
        public boolean wifiOldScanStart;
        public boolean wifiSavedEnough;
        public int wifiScanIsSame;

        public VendorGarageUtil() {
        }
    }

    public class VGnssAidlCallback extends IVgnssCallback.Stub {
        private VivoLowPowerGeofenceManager mVivoLowPowerGeofenceManager;

        public VGnssAidlCallback(Context context) {
            this.mVivoLowPowerGeofenceManager = VivoLowPowerGeofenceManager.getInstance(context);
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void geofenceRoundCb(int id, int state, double lat, double lon) {
            VLog.i(VivoIVgnssService.TAG, "geofenceRoundCb: id = " + id + " state = " + state);
            this.mVivoLowPowerGeofenceManager.reportFenceCycleFromNative(id, state, lat, lon);
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void geofencePolygonCb(int id, int state, double lat, double lon) {
            VLog.i(VivoIVgnssService.TAG, "geofencePolygonCb: id = " + id + " state = " + state);
            this.mVivoLowPowerGeofenceManager.reportFencePolygonFromNative(id, state, lat, lon);
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void geofenceWifiCb(IVgnssCallback.CallbackWifiList wifiLists) {
            VLog.i(VivoIVgnssService.TAG, "geofenceWifiCb");
            ArrayList<String> wifis = new ArrayList<>();
            for (int i = 0; i < wifiLists.count; i++) {
                String bssid = String.format("%02X:%02X:%02X:%02X:%02X:%02X", Integer.valueOf(wifiLists.wifiLists[i][0]), Integer.valueOf(wifiLists.wifiLists[i][1]), Integer.valueOf(wifiLists.wifiLists[i][2]), Integer.valueOf(wifiLists.wifiLists[i][3]), Integer.valueOf(wifiLists.wifiLists[i][4]), Integer.valueOf(wifiLists.wifiLists[i][5]));
                wifis.add(bssid);
            }
            this.mVivoLowPowerGeofenceManager.reportFenceWifiFromNative(wifiLists.id, wifis);
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void scpRequestUpdate(int row, int col, int zoom, int row2, int col2, int zoom2) {
            VLog.i(VivoIVgnssService.TAG, "scpRequestUpdate");
            this.mVivoLowPowerGeofenceManager.scpRequestUpdatesFromNative(row, col, zoom, row2, col2, zoom2);
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void scpLocFailRequestUpdate(int reason) {
            VLog.i(VivoIVgnssService.TAG, "scpLocFailRequestUpdate");
            this.mVivoLowPowerGeofenceManager.scpLocFailRequestUpdatesFromNative(reason);
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void dramReady(int ready) {
            VLog.i(VivoIVgnssService.TAG, "dramReady");
            this.mVivoLowPowerGeofenceManager.scpDramReadyFromNative(ready == 1);
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void reportScpLocation(int age, int type, double lat, double lon) {
            VLog.i(VivoIVgnssService.TAG, "reportScpLocation, age:" + age + " type:" + type);
            this.mVivoLowPowerGeofenceManager.reportScpLocationFromNative(age, type, lat, lon);
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void reportScpResetStatus(int state) {
            VLog.i(VivoIVgnssService.TAG, "reportScpResetStatus, state:" + state);
            if (this.mVivoLowPowerGeofenceManager.mCurrentScpStatus == 0 && state == 1) {
                this.mVivoLowPowerGeofenceManager.mCurrentScpStatus = state;
                VLog.d(VivoIVgnssService.TAG, "reset request to scp");
                if (this.mVivoLowPowerGeofenceManager.mCurrentScpStatus == 1) {
                    for (VivoLowPowerGeofenceManager.CycleFenceRequest request : this.mVivoLowPowerGeofenceManager.mCycleFenceRequestList) {
                        VLog.d(VivoIVgnssService.TAG, "set cycle fence" + request.index + " id " + request.id);
                        VivoIVgnssService.this.setGeofenceCycle(request.getHalObject());
                    }
                    for (VivoLowPowerGeofenceManager.PolygonFenceRequest request2 : this.mVivoLowPowerGeofenceManager.mPolygonFenceRequestList) {
                        VLog.d(VivoIVgnssService.TAG, "skip set polygon fence" + request2.index + " id " + request2.id);
                    }
                    for (VivoLowPowerGeofenceManager.WifiFenceRequest request3 : this.mVivoLowPowerGeofenceManager.mWifiFenceRequestList) {
                        VLog.d(VivoIVgnssService.TAG, "set wifi fence" + request3.index + " id " + request3.id);
                        VivoIVgnssService.this.setGeofenceWifi(request3.getHalObject());
                    }
                    return;
                }
                return;
            }
            if (this.mVivoLowPowerGeofenceManager.mCurrentScpStatus == 1 && state == 0) {
                this.mVivoLowPowerGeofenceManager.mCurrentScpStatus = state;
            }
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void scpReportVCodeException(long timestamp, int ext_type, int ext_cause) {
            VLog.d(VivoIVgnssService.TAG, "scpReportVCodeException, timestamp:" + timestamp + " ext_type:" + ext_type + " ext_cause:" + ext_cause);
            TaskLowPowerEngine.getInstance().reportException(timestamp, ext_type, ext_cause);
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void scpReportVCodeScan(IVgnssCallback.ScpVCodeScanData scan_data) {
            VLog.d(VivoIVgnssService.TAG, "scpReportVCodeScan");
            HashMap<String, String> content = new HashMap<>();
            String scan_cnt_per_hour = "" + scan_data.scan_cnt_per_hour[0];
            for (int i = 1; i < 24; i++) {
                scan_cnt_per_hour = (scan_cnt_per_hour + "*") + scan_data.scan_cnt_per_hour[i];
            }
            content.put("scan_cnt", scan_cnt_per_hour);
            content.put("scan_reuse_cnt", String.valueOf(scan_data.scan_reuse_cnt));
            content.put("scan_time_total", String.valueOf(scan_data.scan_time_total));
            content.put("scan_result_total", String.valueOf(scan_data.scan_result_total));
            content.put("scan_result_max", String.valueOf(scan_data.scan_result_max));
            String pos_cnt_per_hour = "" + scan_data.pos_cnt_per_hour[0];
            for (int i2 = 1; i2 < 24; i2++) {
                pos_cnt_per_hour = (pos_cnt_per_hour + "*") + scan_data.pos_cnt_per_hour[i2];
            }
            content.put("pos_cnt", pos_cnt_per_hour);
            String pos_suc_cnt_per_hour = "" + scan_data.pos_suc_cnt_per_hour[0];
            for (int i3 = 1; i3 < 24; i3++) {
                pos_suc_cnt_per_hour = (pos_suc_cnt_per_hour + "*") + scan_data.pos_suc_cnt_per_hour[i3];
            }
            content.put("pos_suc_cnt", pos_suc_cnt_per_hour);
            content.put("gps_pos_resue_cnt", String.valueOf(scan_data.gps_pos_resue_cnt));
            content.put("net_pos_reuse_cnt", String.valueOf(scan_data.wifi_pos_reuse_cnt));
            content.put("static_time_total", String.valueOf(scan_data.static_time_total));
            content.put("move_time_total", String.valueOf(scan_data.move_time_total));
            content.put("static_cnt", String.valueOf(scan_data.static_cnt));
            content.put("static_time_max", String.valueOf(scan_data.static_time_max));
            content.put("power_save_mode_cnt", String.valueOf(scan_data.power_save_mode_cnt));
            content.put("power_save_mode_time", String.valueOf(scan_data.power_save_mode_time));
            TaskLowPowerEngine.getInstance().reportEngineStatus(content);
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void scpReportVCodeDram(long timestamp, int op, int write_status) {
            VLog.d(VivoIVgnssService.TAG, "scpReportVCodeDram, timestamp:" + timestamp + " op:" + op + " write_status:" + write_status);
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void scpRerpotVCodeTrigger(long timestamp, int fence_type, int trigger_type, int loc_source, int wifi_source) {
            VLog.d(VivoIVgnssService.TAG, "scpRerpotVCodeTrigger, timestamp:" + timestamp + " fence_type:" + fence_type + " trigger_type:" + trigger_type + " loc_source:" + loc_source + " wifi_source:" + wifi_source);
            TaskLowPowerEngine.getInstance().recordFenceTrigger(timestamp, fence_type, trigger_type, loc_source, wifi_source);
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public final int getInterfaceVersion() {
            return 1;
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public final String getInterfaceHash() {
            return "5582f59de97f6a7eb3e2c977b3e739688d8bbf59";
        }
    }

    private class VGnssHidlCallback extends IVgnssCallback.Stub {
        private VivoLowPowerGeofenceManager mVivoLowPowerGeofenceManager;

        public VGnssHidlCallback(Context context) {
            this.mVivoLowPowerGeofenceManager = VivoLowPowerGeofenceManager.getInstance(context);
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void geofenceRoundCb(int id, int state, double lat, double lon) {
            VLog.i(VivoIVgnssService.TAG, "geofenceRoundCb: id = " + id + " state = " + state);
            this.mVivoLowPowerGeofenceManager.reportFenceCycleFromNative(id, state, lat, lon);
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void geofencePolygonCb(int id, int state, double lat, double lon) {
            VLog.i(VivoIVgnssService.TAG, "geofencePolygonCb: id = " + id + " state = " + state);
            this.mVivoLowPowerGeofenceManager.reportFencePolygonFromNative(id, state, lat, lon);
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void geofenceWifiCb(IVgnssCallback.CallbackWifiList wifiLists) {
            VLog.i(VivoIVgnssService.TAG, "geofenceWifiCb");
            ArrayList<String> wifis = new ArrayList<>();
            for (int i = 0; i < wifiLists.count; i++) {
                String bssid = String.format("%02X:%02X:%02X:%02X:%02X:%02X", Integer.valueOf(wifiLists.wifiLists[i][0]), Integer.valueOf(wifiLists.wifiLists[i][1]), Integer.valueOf(wifiLists.wifiLists[i][2]), Integer.valueOf(wifiLists.wifiLists[i][3]), Integer.valueOf(wifiLists.wifiLists[i][4]), Integer.valueOf(wifiLists.wifiLists[i][5]));
                wifis.add(bssid);
            }
            this.mVivoLowPowerGeofenceManager.reportFenceWifiFromNative(wifiLists.id, wifis);
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void scpRequestUpdate(int row, int col, int zoom, int row2, int col2, int zoom2) {
            VLog.i(VivoIVgnssService.TAG, "scpRequestUpdate");
            this.mVivoLowPowerGeofenceManager.scpRequestUpdatesFromNative(row, col, zoom, row2, col2, zoom2);
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void scpLocFailRequestUpdate(int reason) {
            VLog.i(VivoIVgnssService.TAG, "scpLocFailRequestUpdate");
            this.mVivoLowPowerGeofenceManager.scpLocFailRequestUpdatesFromNative(reason);
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void dramReady(int ready) {
            VLog.i(VivoIVgnssService.TAG, "dramReady");
            this.mVivoLowPowerGeofenceManager.scpDramReadyFromNative(ready == 1);
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void reportScpLocation(int age, int type, double lat, double lon) {
            VLog.i(VivoIVgnssService.TAG, "reportScpLocation, age:" + age + " type:" + type);
            this.mVivoLowPowerGeofenceManager.reportScpLocationFromNative(age, type, lat, lon);
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void reportScpResetStatus(int state) {
            VLog.i(VivoIVgnssService.TAG, "reportScpResetStatus, state:" + state);
            if (this.mVivoLowPowerGeofenceManager.mCurrentScpStatus == 0 && state == 1) {
                this.mVivoLowPowerGeofenceManager.mCurrentScpStatus = state;
                VLog.d(VivoIVgnssService.TAG, "reset request to scp");
                if (this.mVivoLowPowerGeofenceManager.mCurrentScpStatus == 1) {
                    for (VivoLowPowerGeofenceManager.CycleFenceRequest request : this.mVivoLowPowerGeofenceManager.mCycleFenceRequestList) {
                        VLog.d(VivoIVgnssService.TAG, "set cycle fence" + request.index + " id " + request.id);
                        VivoIVgnssService.this.setGeofenceCycle(request.getHalObject());
                    }
                    for (VivoLowPowerGeofenceManager.PolygonFenceRequest request2 : this.mVivoLowPowerGeofenceManager.mPolygonFenceRequestList) {
                        VLog.d(VivoIVgnssService.TAG, "skip set polygon fence" + request2.index + " id " + request2.id);
                    }
                    for (VivoLowPowerGeofenceManager.WifiFenceRequest request3 : this.mVivoLowPowerGeofenceManager.mWifiFenceRequestList) {
                        VLog.d(VivoIVgnssService.TAG, "set wifi fence" + request3.index + " id " + request3.id);
                        VivoIVgnssService.this.setGeofenceWifi(request3.getHalObject());
                    }
                    return;
                }
                return;
            }
            if (this.mVivoLowPowerGeofenceManager.mCurrentScpStatus == 1 && state == 0) {
                this.mVivoLowPowerGeofenceManager.mCurrentScpStatus = state;
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void scpReportVCodeException(long timestamp, int ext_type, int ext_cause) {
            VLog.d(VivoIVgnssService.TAG, "scpReportVCodeException, timestamp:" + timestamp + " ext_type:" + ext_type + " ext_cause:" + ext_cause);
            TaskLowPowerEngine.getInstance().reportException(timestamp, ext_type, ext_cause);
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void scpReportVCodeScan(IVgnssCallback.ScpVCodeScanData scan_data) {
            VLog.d(VivoIVgnssService.TAG, "scpReportVCodeScan");
            HashMap<String, String> content = new HashMap<>();
            String scan_cnt_per_hour = "" + scan_data.scan_cnt_per_hour[0];
            for (int i = 1; i < 24; i++) {
                scan_cnt_per_hour = (scan_cnt_per_hour + "*") + scan_data.scan_cnt_per_hour[i];
            }
            content.put("scan_cnt", scan_cnt_per_hour);
            content.put("scan_reuse_cnt", String.valueOf(scan_data.scan_reuse_cnt));
            content.put("scan_time_total", String.valueOf(scan_data.scan_time_total));
            content.put("scan_result_total", String.valueOf(scan_data.scan_result_total));
            content.put("scan_result_max", String.valueOf(scan_data.scan_result_max));
            String pos_cnt_per_hour = "" + scan_data.pos_cnt_per_hour[0];
            for (int i2 = 1; i2 < 24; i2++) {
                pos_cnt_per_hour = (pos_cnt_per_hour + "*") + scan_data.pos_cnt_per_hour[i2];
            }
            content.put("pos_cnt", pos_cnt_per_hour);
            String pos_suc_cnt_per_hour = "" + scan_data.pos_suc_cnt_per_hour[0];
            for (int i3 = 1; i3 < 24; i3++) {
                pos_suc_cnt_per_hour = (pos_suc_cnt_per_hour + "*") + scan_data.pos_suc_cnt_per_hour[i3];
            }
            content.put("pos_suc_cnt", pos_suc_cnt_per_hour);
            content.put("gps_pos_resue_cnt", String.valueOf(scan_data.gps_pos_resue_cnt));
            content.put("net_pos_reuse_cnt", String.valueOf(scan_data.wifi_pos_reuse_cnt));
            content.put("static_time_total", String.valueOf(scan_data.static_time_total));
            content.put("move_time_total", String.valueOf(scan_data.move_time_total));
            content.put("static_cnt", String.valueOf(scan_data.static_cnt));
            content.put("static_time_max", String.valueOf(scan_data.static_time_max));
            content.put("power_save_mode_cnt", String.valueOf(scan_data.power_save_mode_cnt));
            content.put("power_save_mode_time", String.valueOf(scan_data.power_save_mode_time));
            TaskLowPowerEngine.getInstance().reportEngineStatus(content);
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void scpReportVCodeDram(long timestamp, int op, int write_status) {
            VLog.d(VivoIVgnssService.TAG, "scpReportVCodeDram, timestamp:" + timestamp + " op:" + op + " write_status:" + write_status);
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void scpRerpotVCodeTrigger(long timestamp, int fence_type, int trigger_type, int loc_source, int wifi_source) {
            VLog.d(VivoIVgnssService.TAG, "scpRerpotVCodeTrigger, timestamp:" + timestamp + " fence_type:" + fence_type + " trigger_type:" + trigger_type + " loc_source:" + loc_source + " wifi_source:" + wifi_source);
            TaskLowPowerEngine.getInstance().recordFenceTrigger(timestamp, fence_type, trigger_type, loc_source, wifi_source);
        }
    }
}
