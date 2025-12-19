package com.android.server.securecheck;

import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.UserHandle;
import com.android.internal.notification.SystemNotificationChannels;
import com.android.server.servicecheck.CertificateCheckWhenYes;
import com.vivo.vcodetransbase.EventTransfer;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.Switch;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoSecureCheckServiceImpl implements IVivoSecureCheckService {
    private static final String DESCRIPTOR = "vendor.vivo.hardware.bspservice.IBSPService";
    private static final int ID = 2023;
    private static final long INTERNAL_TIME = 3600000;
    private static final int MSG_CERTIFICATE_CHECK = 0;
    private static final int MSG_FACTORYMODE = 2;
    private static final int MSG_REPORT_CERTIFICATE = 3;
    private static final int MSG_SECBOOT = 4;
    private static final int MSG_VMS_CHECK = 1;
    private static final String SWITCH_FILE = "/data/bbkcore/root_prompt_notify_switch.xml";
    private static final String SWITCH_NAME = "root_prompt_notify";
    private static final String TAG = "VivoSecureCheckServiceImpl";
    private static final int TRANSACTION = 27;
    private static final String USER_ACTION = "vivo.action.secure.USER_CLICK_NOTIFICATION";
    private static final String VIVOEM_AIDL_NAME = "vendor.factory.hardware.vivoem.IVivoEm/default";
    private static final String VMS_ACTION = "vivo.action.kmirror.OS_SEC_STATE_CHANGE";
    private static final int mSize = 7;
    private Handler mCheckHandler;
    private Context mContext;
    private IBinder mRemote;
    private HandlerThread mhandlerThread;
    private static Switch mSwitch = null;
    private static final String[] mResult = {"su_result", "root_app_result", "adbd_result", "SELinux_result", "vusbd_result", "root_key_result", "unlock_result"};
    private static final String[] mReason = {"su_reason", "root_app_reason", "adbd_reason", "SELinux_reason", "vusbd_reason", "root_key_reason", "unlock_reason"};
    private static boolean sAidlSupport = isAidlSupport();
    private String channel = SystemNotificationChannels.SYSTEM_ROOT_PROMPT;
    private AbsConfigurationManager mConfigurationManager = null;
    private NotificationManager mNotificationManager = null;
    private HashMap<String, String> mCertificateData = new HashMap<>();
    private HashMap<String, String> mVmsData = new HashMap<>();
    private HashMap<String, String> mLastVmsData = new HashMap<>();
    private HashMap<String, String> mVmsDataWithSource = new HashMap<>();
    private HashMap<String, String> mVanishData = new HashMap<>();
    private HashMap<String, String> mExpData = new HashMap<>();
    private HashMap<String, String> mClickData = new HashMap<>();
    private boolean mNeedNotifyCertificate = false;
    private boolean mNeedNotifyVms = false;
    private boolean mFactoryMode = false;
    private boolean mSecBootResult = true;
    private String mRetForEM = "error";
    private String mRetForNETENTRY = "error";
    private boolean mBootCompleted = false;
    private AlertDialog mAlertDialog = null;
    private final BroadcastReceiver mBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.securecheck.VivoSecureCheckServiceImpl.1
        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Removed duplicated region for block: B:17:0x003b  */
        @Override // android.content.BroadcastReceiver
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void onReceive(android.content.Context r9, android.content.Intent r10) {
            /*
                Method dump skipped, instructions count: 668
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.securecheck.VivoSecureCheckServiceImpl.AnonymousClass1.onReceive(android.content.Context, android.content.Intent):void");
        }
    };

    private class CheckHandler extends Handler {
        public CheckHandler(Looper l) {
            super(l);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws IllegalAccessException, NoSuchMethodException, ClassNotFoundException, SecurityException, IllegalArgumentException, InvocationTargetException {
            int what = msg.what;
            switch (what) {
                case 0:
                    VSlog.d(VivoSecureCheckServiceImpl.TAG, "receive message MSG_CERTIFICATE_CHECK. VivoBuildConfig.UPDATE_MODEL=0");
                    break;
                case 1:
                    VSlog.d(VivoSecureCheckServiceImpl.TAG, "receive message MSG_VMS_CHECK. VivoBuildConfig.ROOT_MODE=0");
                    boolean z = msg.arg1 == 1;
                    int i = msg.arg2;
                    break;
                case 2:
                    VSlog.d(VivoSecureCheckServiceImpl.TAG, "receive message MSG_FACTORYMODE");
                    VivoSecureCheckServiceImpl.this.getFactoryMode();
                    break;
                case 3:
                    VSlog.d(VivoSecureCheckServiceImpl.TAG, "receive message MSG_REPORT_CERTIFICATE");
                    VivoSecureCheckServiceImpl.this.reportCertificateData();
                    break;
                case 4:
                    VSlog.d(VivoSecureCheckServiceImpl.TAG, "receive message MSG_SECBOOT");
                    VivoSecureCheckServiceImpl.this.mSecBootResult = VivoSecureCheckServiceImpl.this.getSecbootResult();
                    break;
            }
        }
    }

    public VivoSecureCheckServiceImpl(Context context) {
        this.mContext = context;
        initSwitchInternal();
        VSlog.d(TAG, "VivoSecureCheckServiceImpl start");
        this.mhandlerThread = new HandlerThread("ServiceCheck");
        this.mhandlerThread.start();
        this.mCheckHandler = new CheckHandler(this.mhandlerThread.getLooper());
        IntentFilter bootFilter = new IntentFilter();
        bootFilter.addAction("android.intent.action.LOCKED_BOOT_COMPLETED");
        this.mContext.registerReceiverAsUser(this.mBroadcastReceiver, UserHandle.ALL, bootFilter, null, null, 2);
        IntentFilter vmsFilter = new IntentFilter();
        vmsFilter.addAction(VMS_ACTION);
        this.mContext.registerReceiverAsUser(this.mBroadcastReceiver, UserHandle.ALL, vmsFilter, null, null, 2);
        IntentFilter userFilter = new IntentFilter();
        userFilter.addAction(USER_ACTION);
        this.mContext.registerReceiverAsUser(this.mBroadcastReceiver, UserHandle.ALL, userFilter, null, null, 2);
        IntentFilter languageFilter = new IntentFilter();
        languageFilter.addAction("android.intent.action.LOCALE_CHANGED");
        this.mContext.registerReceiverAsUser(this.mBroadcastReceiver, UserHandle.ALL, languageFilter, null, null, 2);
        this.mExpData.put("exp", "1");
        this.mClickData.put("click", "1");
    }

    private void initSwitchInternal() {
        VivoFrameworkFactory vivoFrameworkFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
        if (vivoFrameworkFactory != null) {
            this.mConfigurationManager = vivoFrameworkFactory.getConfigurationManager();
            mSwitch = this.mConfigurationManager.getSwitch(SWITCH_FILE, SWITCH_NAME);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getFactoryMode() throws IllegalAccessException, NoSuchMethodException, ClassNotFoundException, SecurityException, IllegalArgumentException, InvocationTargetException {
        this.mRetForEM = "error";
        this.mRetForNETENTRY = "error";
        if (sAidlSupport) {
            sendAidlMessage("AT+BK_WRITE_RPMB=2,EM", "AT+BK_WRITE_RPMB=2,NETENTRY");
        } else {
            sendHidlMessage("AT+BK_WRITE_RPMB=2,EM", "AT+BK_WRITE_RPMB=2,NETENTRY");
        }
        if ((this.mRetForNETENTRY != null && this.mRetForNETENTRY.contains("1")) || (this.mRetForEM != null && this.mRetForEM.contains("\"1\""))) {
            this.mFactoryMode = true;
        }
        VSlog.d(TAG, "factoryMode = " + this.mFactoryMode);
    }

    private static boolean isAidlSupport() throws ClassNotFoundException {
        try {
            Class.forName("vendor.factory.hardware.vivoem.IVivoEm");
            return true;
        } catch (ClassNotFoundException e) {
            VSlog.d(TAG, "IVivoEm not exists");
            return false;
        }
    }

    private void sendHidlMessage(String msgForEM, String msgForNETENTRY) throws IllegalAccessException, NoSuchMethodException, ClassNotFoundException, SecurityException, IllegalArgumentException, InvocationTargetException {
        try {
            VSlog.d(TAG, "getService HIDL IVivoEm....");
            Class vivoEmClass = Class.forName("vendor.vivoservices.x.vendor.factory.hardware.vivoem.V1_0.IVivoEm");
            Method getService = vivoEmClass.getDeclaredMethod("getService", new Class[0]);
            Object service = getService.invoke(null, new Object[0]);
            if (service == null) {
                VSlog.d(TAG, "getService IVivoEm fail");
            }
            Method command = service.getClass().getDeclaredMethod("commandAT", String.class);
            this.mRetForEM = (String) command.invoke(service, msgForEM);
            this.mRetForNETENTRY = (String) command.invoke(service, msgForNETENTRY);
        } catch (Exception e) {
            VSlog.d(TAG, "readMethod Exception" + e);
        }
        if (this.mRetForEM == null) {
            this.mRetForEM = "error";
        }
        if (this.mRetForNETENTRY == null) {
            this.mRetForNETENTRY = "error";
        }
        VSlog.d(TAG, "readMethod mRetForEM: " + this.mRetForEM + " mRetForNETENTRY=" + this.mRetForNETENTRY);
    }

    private void sendAidlMessage(String msgForEM, String msgForNETENTRY) throws IllegalAccessException, NoSuchMethodException, ClassNotFoundException, SecurityException, IllegalArgumentException, InvocationTargetException {
        try {
            VSlog.d(TAG, "getService IVivoEm....");
            Class<?> clz = Class.forName("vendor.factory.hardware.vivoem.IVivoEm$Stub");
            Method asInterface = clz.getDeclaredMethod("asInterface", IBinder.class);
            Object IVivoEm = asInterface.invoke(null, ServiceManager.checkService(VIVOEM_AIDL_NAME));
            if (IVivoEm == null) {
                VSlog.d(TAG, "getService IVivoEm fail");
            }
            Method command = IVivoEm.getClass().getDeclaredMethod("commandAT", String.class);
            this.mRetForEM = (String) command.invoke(IVivoEm, msgForEM);
            this.mRetForNETENTRY = (String) command.invoke(IVivoEm, msgForNETENTRY);
        } catch (Exception e) {
            VSlog.d(TAG, "readMethod Exception" + e);
        }
        if (this.mRetForEM == null) {
            this.mRetForEM = "error";
        }
        if (this.mRetForNETENTRY == null) {
            this.mRetForNETENTRY = "error";
        }
        VSlog.d(TAG, "readMethod mRetForEM: " + this.mRetForEM + " mRetForNETENTRY=" + this.mRetForNETENTRY);
    }

    private void startCertificateCheckWhenBoot() {
        try {
            try {
                VSlog.d(TAG, "startCertificateCheckWhenBoot. mSecBootResult = " + this.mSecBootResult + " ,mFactoryMode = " + this.mFactoryMode);
                if (this.mSecBootResult && !this.mFactoryMode) {
                    this.mCertificateData.clear();
                    this.mNeedNotifyCertificate = CertificateCheckWhenYes.startCertificateCheck(this.mCertificateData);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "error startCertificateCheckWhenBoot, e =" + e);
                this.mNeedNotifyCertificate = true;
                this.mCertificateData.clear();
                this.mCertificateData.put("certificatet_result", "null");
                this.mCertificateData.put("certificatet_reason", "no certificate");
                if (!this.mNeedNotifyCertificate) {
                    if (this.mNeedNotifyCertificate || this.mNeedNotifyVms || this.mNotificationManager == null) {
                        return;
                    }
                }
            }
            if (!this.mNeedNotifyCertificate) {
                if (this.mNeedNotifyCertificate || this.mNeedNotifyVms || this.mNotificationManager == null) {
                    return;
                }
                this.mNotificationManager.cancel(ID);
                this.mNotificationManager = null;
                VSlog.d(TAG, "notifySystemUiSecureCheck, cancel notify because of normal");
                return;
            }
            notifySystemUiSecureCheck();
            Message msg = this.mCheckHandler.obtainMessage(3);
            this.mCheckHandler.sendMessageDelayed(msg, 120000L);
        } catch (Throwable th) {
            if (this.mNeedNotifyCertificate) {
                notifySystemUiSecureCheck();
                Message msg2 = this.mCheckHandler.obtainMessage(3);
                this.mCheckHandler.sendMessageDelayed(msg2, 120000L);
            } else if (!this.mNeedNotifyCertificate && !this.mNeedNotifyVms && this.mNotificationManager != null) {
                this.mNotificationManager.cancel(ID);
                this.mNotificationManager = null;
                VSlog.d(TAG, "notifySystemUiSecureCheck, cancel notify because of normal");
            }
            throw th;
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:39:0x00f8  */
    /* JADX WARN: Removed duplicated region for block: B:54:0x01aa  */
    /* JADX WARN: Removed duplicated region for block: B:86:0x02e9  */
    /* JADX WARN: Type inference failed for: r4v22 */
    /* JADX WARN: Type inference failed for: r4v23, types: [int] */
    /* JADX WARN: Type inference failed for: r4v43 */
    /* JADX WARN: Type inference failed for: r4v49 */
    /* JADX WARN: Type inference failed for: r4v52 */
    /* JADX WARN: Type inference failed for: r4v54 */
    /* JADX WARN: Type inference failed for: r4v70 */
    /* JADX WARN: Type inference failed for: r4v71 */
    /* JADX WARN: Type inference failed for: r4v89 */
    /* JADX WARN: Type inference failed for: r4v90 */
    /* JADX WARN: Type inference failed for: r8v4, types: [long] */
    /* JADX WARN: Type inference failed for: r8v6, types: [long] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void startVmsSecureCheckPeriodic(boolean r22, int r23) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 1165
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.securecheck.VivoSecureCheckServiceImpl.startVmsSecureCheckPeriodic(boolean, int):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean getSecbootResult() {
        this.mRemote = ServiceManager.getService("vendor.vivo.hardware.bspservice.IBSPService/default");
        boolean result = true;
        try {
            try {
                byte[] byteArray = new byte[1];
                if (this.mRemote != null) {
                    result = bspserviceDeal(2, "", byteArray);
                }
                VSlog.d(TAG, "getSecbootResult = " + result);
                return result;
            } catch (Exception e) {
                VSlog.e(TAG, "getSecbootResult failed, e = " + e);
                return result;
            }
        } catch (Throwable th) {
            return result;
        }
    }

    private boolean bspserviceDeal(int type, String inStr, byte[] outStr) throws RemoteException {
        Parcel _data = Parcel.obtain();
        Parcel _reply = Parcel.obtain();
        try {
            _data.writeInterfaceToken(DESCRIPTOR);
            _data.writeInt(type);
            _data.writeString(inStr);
            _data.writeByteArray(outStr);
            this.mRemote.transact(27, _data, _reply, 0);
            _reply.readException();
            boolean result = _reply.readBoolean();
            return result;
        } finally {
            _reply.recycle();
            _data.recycle();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reportCertificateData() {
        VSlog.d(TAG, "reportCertificatetData start!");
        try {
            EventTransfer.getInstance().singleEvent("F339", "F339|10030", System.currentTimeMillis(), 0L, this.mCertificateData);
        } catch (IllegalArgumentException e) {
            VSlog.e(TAG, "reportCertificateData failed, e = " + e);
        }
    }

    private void reportVmstData() {
        VSlog.d(TAG, "reportVmstData start!");
        try {
            EventTransfer.getInstance().singleEvent("F339", "F339|10029", System.currentTimeMillis(), 0L, this.mVmsDataWithSource);
        } catch (IllegalArgumentException e) {
            VSlog.e(TAG, "reportVMStData failed, e = " + e);
        }
    }

    private void reportVanishData() {
        VSlog.d(TAG, "reportVanishData start!");
        try {
            EventTransfer.getInstance().singleEvent("F339", "F339|10031", System.currentTimeMillis(), 0L, this.mVanishData);
        } catch (IllegalArgumentException e) {
            VSlog.e(TAG, "reportVanishData failed, e = " + e);
        }
    }

    private void reportExpData() {
        VSlog.d(TAG, "reportExpData start!");
        try {
            EventTransfer.getInstance().singleEvent("F339", "F339|10032", System.currentTimeMillis(), 0L, this.mExpData);
        } catch (IllegalArgumentException e) {
            VSlog.e(TAG, "reportExpData failed, e = " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reportClickData() {
        VSlog.d(TAG, "reportClickData start!");
        try {
            EventTransfer.getInstance().singleEvent("F339", "F339|10033", System.currentTimeMillis(), 0L, this.mClickData);
        } catch (IllegalArgumentException e) {
            VSlog.e(TAG, "reportClickData failed, e = " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifySystemUiSecureCheck() {
        VSlog.d(TAG, "notifySystemUiSecureCheck");
        if (mSwitch != null && !mSwitch.isUninitialized() && !mSwitch.isOn()) {
            if (this.mNotificationManager != null) {
                this.mNotificationManager.cancel(ID);
                this.mNotificationManager = null;
            }
            VSlog.d(TAG, "notifySystemUiSecureCheck, cancel notify because of switch");
            return;
        }
        VSlog.d(TAG, "receive message MSG_CERTIFICATE_CHECK. VivoBuildConfig.SILENCE_MODEL=0");
        Bundle bundle = new Bundle();
        bundle.putInt("vivo.summaryIconRes", 51052546);
        bundle.putInt("notification_priority_key", 0);
        bundle.putString("android.substName", this.mContext.getString(51249768));
        bundle.putBoolean("custom_force_show_notification_on_keyguard", true);
        Intent intent = new Intent(USER_ACTION);
        Notification.Builder builder = new Notification.Builder(this.mContext, this.channel).setContentTitle(this.mContext.getString(51249889)).setContentText(this.mContext.getString(51249890)).setExtras(bundle).setSmallIcon(50464083).setOngoing(true).setShowWhen(true).setContentIntent(PendingIntent.getBroadcast(this.mContext, 0, intent, 201326592));
        this.mNotificationManager = (NotificationManager) this.mContext.getSystemService(NotificationManager.class);
        this.mNotificationManager.notify(ID, builder.build());
        reportExpData();
    }
}
