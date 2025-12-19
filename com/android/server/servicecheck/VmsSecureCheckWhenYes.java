package com.android.server.servicecheck;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import java.util.HashMap;
import java.util.Iterator;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VmsSecureCheckWhenYes {
    private static final String DESCRIPTOR = "com.vivo.vms.services.IRiskMonitorService";
    static final String TAG = "VivoSecureCheckServiceImpl";
    private static final int TRANSACTION_commandInvoke = 1;
    private static final String VMS_PACKAGE_NAME = "com.vivo.vms";
    private static final String VMS_SERVICE_ACTION = "com.vivo.intent.action.VMS_RISK_MONITOR_SERVICE";
    private static IBinder mRemote;
    private static HashMap<String, String> mResult_VMS;
    private static final String[] mAttribute = {"0100", "0103", "0104", "0105", "0106", "F000", "0005"};
    private static final String[] mResult = {"su_result", "root_app_result", "adbd_result", "SELinux_result", "vusbd_result", "root_key_result", "unlock_result"};
    private static final String[] mReason = {"su_reason", "root_app_reason", "adbd_reason", "SELinux_reason", "vusbd_reason", "root_key_reason", "unlock_reason"};
    private static Object mLock = new Object();
    static final boolean DEBUG = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static ServiceConnection mServiceConnection = new ServiceConnection() { // from class: com.android.server.servicecheck.VmsSecureCheckWhenYes.1
        @Override // android.content.ServiceConnection
        public void onServiceConnected(ComponentName name, IBinder service) {
            synchronized (VmsSecureCheckWhenYes.mLock) {
                VmsSecureCheckWhenYes.mRemote = service;
                VmsSecureCheckWhenYes.mLock.notify();
                VSlog.i(VmsSecureCheckWhenYes.TAG, "Service connection successful");
            }
        }

        @Override // android.content.ServiceConnection
        public void onServiceDisconnected(ComponentName name) {
            synchronized (VmsSecureCheckWhenYes.mLock) {
                VmsSecureCheckWhenYes.mRemote = null;
                VSlog.i(VmsSecureCheckWhenYes.TAG, "Service disconnected");
            }
        }
    };

    public static boolean startVmsSecureCheck(HashMap<String, String> VmsData, Context mContext, boolean isSyncGet) throws JSONException {
        Intent intent;
        VSlog.d(TAG, "startVmsSecureCheck");
        boolean needNotify = false;
        try {
            intent = new Intent();
            intent.setAction(VMS_SERVICE_ACTION);
            intent.setComponent(new ComponentName(VMS_PACKAGE_NAME, "com.vivo.vms.services.RiskMonitorService"));
            VSlog.d(TAG, "startVmsSecureCheck, start bindService");
        } catch (Exception e) {
            VSlog.e(TAG, "error commandInvoke, e = " + e);
            for (int i = 0; i < 7; i++) {
                VmsData.put(mResult[i], "null");
                VmsData.put(mReason[i], e.toString());
            }
        }
        synchronized (mLock) {
            if (mRemote == null) {
                mContext.bindService(intent, mServiceConnection, 1);
                try {
                    mLock.wait(10000L);
                } catch (InterruptedException e2) {
                    VSlog.e(TAG, "InterruptedException, e = " + e2);
                }
                if (mRemote == null) {
                    for (int i2 = 0; i2 < 7; i2++) {
                        VmsData.put(mResult[i2], "null");
                        VmsData.put(mReason[i2], mResult_VMS.get("bindService failed"));
                    }
                    return false;
                }
            }
            VSlog.d(TAG, "startVmsSecureCheck, bindService end");
            JSONObject param = new JSONObject();
            param.put("case", "osEnvSafetyCheck");
            if (isSyncGet) {
                param.put("syncGet", "true");
            }
            String resultFromVms = null;
            if (mRemote != null) {
                resultFromVms = commandInvoke(0, param.toString(), null);
                VSlog.d(TAG, "startVmsSecureCheck, resultFromVms = " + resultFromVms);
            }
            if (resultFromVms == null) {
                for (int i3 = 0; i3 < 7; i3++) {
                    VmsData.put(mResult[i3], "null");
                    VmsData.put(mReason[i3], mResult_VMS.get("resultFromVms is null"));
                }
                return false;
            }
            JSONObject result_json = new JSONObject(resultFromVms);
            mResult_VMS = new HashMap<>();
            jsonToMap(result_json);
            if (DEBUG) {
                for (String key : mResult_VMS.keySet()) {
                    String value = mResult_VMS.get(key);
                    VSlog.d(TAG, "result_VMS:, key = " + key + " ,value = " + value);
                }
            }
            if (!mResult_VMS.containsKey("retCode")) {
                for (int i4 = 0; i4 < 7; i4++) {
                    VmsData.put(mResult[i4], "null");
                    VmsData.put(mReason[i4], "without retCode");
                }
            } else if (mResult_VMS.containsKey("errorMsg")) {
                for (int i5 = 0; i5 < 7; i5++) {
                    VmsData.put(mResult[i5], "errorMsg");
                    VmsData.put(mReason[i5], mResult_VMS.get("errorMsg"));
                }
            } else {
                for (int i6 = 0; i6 < 7; i6++) {
                    if (mResult_VMS.containsKey(mAttribute[i6])) {
                        VmsData.put(mResult[i6], mResult_VMS.get(mAttribute[i6]));
                        if (!"1".equals(mResult_VMS.get(mAttribute[i6]))) {
                            VmsData.put(mReason[i6], "success");
                        } else {
                            VmsData.put(mReason[i6], "abnormal");
                            needNotify = true;
                        }
                    } else {
                        VmsData.put(mResult[i6], "null");
                        VmsData.put(mReason[i6], "without this attribute");
                    }
                }
            }
            return needNotify;
        }
    }

    public static void jsonToMap(JSONObject json) throws JSONException {
        try {
            Iterator<String> keys = json.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                Object value = json.get(key);
                if (value instanceof JSONObject) {
                    jsonToMap((JSONObject) value);
                } else if (value instanceof String) {
                    mResult_VMS.put(key, (String) value);
                } else if (value instanceof Integer) {
                    mResult_VMS.put(key, value.toString());
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "error jsonToMap, e = " + e);
        }
    }

    private static String commandInvoke(int cmdId, String param, String token) throws RemoteException {
        Parcel _data = Parcel.obtain();
        Parcel _reply = Parcel.obtain();
        try {
            _data.writeInterfaceToken(DESCRIPTOR);
            _data.writeInt(cmdId);
            _data.writeString(param);
            _data.writeString(token);
            mRemote.transact(1, _data, _reply, 0);
            _reply.readException();
            String _result = _reply.readString();
            return _result;
        } finally {
            _reply.recycle();
            _data.recycle();
        }
    }
}
