package com.vivo.services.security.server;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import com.android.server.wm.VivoDragDropReport;
import com.vivo.framework.security.VivoPermissionManager;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.services.mediametrics.audio.threadexp.VivoRecordThreadExpAnchor;
import com.vivo.services.security.client.IVivoPermissionCallback;
import com.vivo.services.security.client.VivoPermissionType;
import java.util.Timer;
import java.util.TimerTask;
import vivo.util.VivoThemeUtil;

/* loaded from: classes.dex */
public final class VivoPermissionDeniedDialogModeThree {
    public static final long CONFIRM_PERIOD = 1000;
    public static final long CONFIRM_TIMEOUT = 20000;
    public static final String PROP_SUPER_SAVER = "sys.super_power_save";
    private RemoteCallbackList<IVivoPermissionCallback> mCallbacks;
    private int mCallingUid;
    private Context mContext;
    private String mPackageName;
    private String mPermissionName;
    private Handler mUiHandler;
    private String mVPDKey;
    private VivoPermissionService mVPS;
    private boolean timeCountDownRight;
    private Timer mConfirmTimer = null;
    private AlertDialog mAlertDialog = null;
    private int mPermissionResult = 0;
    private boolean isDialogChecked = false;

    public VivoPermissionDeniedDialogModeThree(VivoPermissionService vps, Context context, Handler uiHandler, String packageName, String permName, int uid, String key) {
        this.mVPS = null;
        this.mContext = null;
        this.mUiHandler = null;
        this.mCallingUid = 0;
        this.mVPDKey = null;
        this.mPackageName = null;
        this.mPermissionName = null;
        this.mCallbacks = null;
        this.timeCountDownRight = true;
        this.mVPS = vps;
        this.mContext = new ContextThemeWrapper(context, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT));
        this.mUiHandler = uiHandler;
        this.mPackageName = packageName;
        this.mPermissionName = permName;
        this.mCallingUid = uid;
        this.mVPDKey = key;
        this.mCallbacks = new RemoteCallbackList<>();
        if (VivoPermissionManager.getInstance().isOverSeas()) {
            this.timeCountDownRight = false;
        }
    }

    private String getContentStr() {
        String packageName = this.mPackageName;
        String permName = this.mPermissionName;
        String PermStr = getPermissionString(permName);
        float osVer = VivoPermissionManager.getInstance().getOSVersion();
        if (osVer >= 3.0f) {
            return String.format(this.mContext.getString(51249601), getAppName(packageName), PermStr);
        }
        return String.format(this.mContext.getString(51249600), getAppName(packageName), PermStr);
    }

    private String getContentTitle() {
        String permName = this.mPermissionName;
        String PermStr = getPermissionString(permName);
        return String.format(this.mContext.getString(51249573), PermStr);
    }

    public void show() {
        String str = this.mPackageName;
        String str2 = this.mPermissionName;
        ConfirmDialogListener listener = new ConfirmDialogListener();
        LayoutInflater inflater = (LayoutInflater) this.mContext.getSystemService("layout_inflater");
        View layout = inflater.inflate(50528431, (ViewGroup) null);
        TextView content = (TextView) layout.findViewById(51183803);
        String contentStr = getContentStr();
        content.setText(contentStr);
        String contentTitle = getContentTitle();
        this.mAlertDialog = new AlertDialog.Builder(this.mContext, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT)).setTitle(contentTitle).setView(layout).setPositiveButton(51249617, listener).setNegativeButton(getNegativeButtonText(20L), listener).create();
        this.mAlertDialog.getWindow().setType(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
        this.mAlertDialog.getWindow().getAttributes().type = VivoRecordThreadExpAnchor.VIVO_AUDIO_MM_EVENTTYPE;
        this.mAlertDialog.setCancelable(false);
        this.mAlertDialog.show();
        startConfirmTimer(20000L, 1000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getNegativeButtonText(long timeLeft) {
        StringBuffer sb = new StringBuffer();
        if (this.timeCountDownRight) {
            sb.append(this.mContext.getString(51249598));
            sb.append("(").append(timeLeft).append("s").append(")");
        } else {
            sb.append("(").append(timeLeft).append("s").append(")");
            sb.append(this.mContext.getString(51249598));
        }
        return sb.toString();
    }

    private String getAppName(String packageName) {
        try {
            PackageInfo pi = this.mContext.getPackageManager().getPackageInfoAsUser(packageName, 64, UserHandle.getUserId(this.mCallingUid));
            return pi.applicationInfo.loadLabel(this.mContext.getPackageManager()).toString();
        } catch (PackageManager.NameNotFoundException e) {
            VivoPermissionService.printfQuatitiesLog("Can't get calling app package info");
            e.printStackTrace();
            return packageName;
        }
    }

    private String getPermissionString(String permName) {
        VivoPermissionType vpt = VivoPermissionType.getVPType(permName);
        String result = vpt.toString();
        int stringId = -1;
        switch (AnonymousClass1.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vpt.ordinal()]) {
            case 1:
                stringId = 51249669;
                break;
            case 2:
                stringId = 51249667;
                break;
            case 3:
                stringId = 51249644;
                break;
            case 4:
                stringId = 51249654;
                break;
            case 5:
                stringId = 51249704;
                break;
            case 6:
                stringId = 51249654;
                break;
            case 7:
                stringId = 51249704;
                break;
            case 8:
                stringId = 51249649;
                break;
            case 9:
                stringId = 51249701;
                break;
            case 10:
                stringId = 51249647;
                break;
            case 11:
                stringId = 51249699;
                break;
            case 12:
                stringId = 51249579;
                break;
            case 13:
                stringId = 51249578;
                break;
            case 14:
                stringId = 51249694;
                break;
            case 15:
                stringId = 51249694;
                break;
            case 16:
                stringId = 51249630;
                break;
            case 17:
                stringId = 51249627;
                break;
            case 18:
                stringId = 51249629;
                break;
            case 19:
                stringId = 51249626;
                break;
            case 20:
                stringId = 51249628;
                break;
            case 21:
                stringId = 51249646;
                break;
        }
        if (stringId != -1) {
            result = this.mContext.getString(stringId).toLowerCase();
        }
        if (stringId == 51249669 || stringId == 51249703 || stringId == 51249653) {
            return result.replace("sms", "SMS");
        }
        if (stringId == 51249667 || stringId == 51249702 || stringId == 51249651) {
            return result.replace("mms", "MMS");
        }
        if (stringId == 51249654 || stringId == 51249704) {
            return result.replace("sms", "SMS").replace("mms", "MMS");
        }
        if (stringId == 51249578) {
            return result.replace(VivoDragDropReport.REPORT_ID_KEY, "ID");
        }
        if (stringId == 51249629) {
            if (VivoPermissionManager.getInstance().isOverSeas()) {
                return result.replace("wlan", "Wi-Fi").replace("wi-fi", "Wi-Fi");
            }
            return result.replace("wlan", "WLAN");
        }
        if (stringId == 51249628) {
            return result.replace("nfc", "NFC");
        }
        if (stringId == 51249627) {
            return result.replace("mobile", "Mobile").replace("network", "Network");
        }
        if (stringId == 51249626) {
            return result.replace("bluetooth", "Bluetooth");
        }
        return result;
    }

    /* renamed from: com.vivo.services.security.server.VivoPermissionDeniedDialogModeThree$1, reason: invalid class name */
    static /* synthetic */ class AnonymousClass1 {
        static final /* synthetic */ int[] $SwitchMap$com$vivo$services$security$client$VivoPermissionType = new int[VivoPermissionType.values().length];

        static {
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.SEND_SMS.ordinal()] = 1;
            } catch (NoSuchFieldError e) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.SEND_MMS.ordinal()] = 2;
            } catch (NoSuchFieldError e2) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.CALL_PHONE.ordinal()] = 3;
            } catch (NoSuchFieldError e3) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_SMS.ordinal()] = 4;
            } catch (NoSuchFieldError e4) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.WRITE_SMS.ordinal()] = 5;
            } catch (NoSuchFieldError e5) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_MMS.ordinal()] = 6;
            } catch (NoSuchFieldError e6) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.WRITE_MMS.ordinal()] = 7;
            } catch (NoSuchFieldError e7) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_CONTACTS.ordinal()] = 8;
            } catch (NoSuchFieldError e8) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.WRITE_CONTACTS.ordinal()] = 9;
            } catch (NoSuchFieldError e9) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_CALL_LOG.ordinal()] = 10;
            } catch (NoSuchFieldError e10) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.WRITE_CALL_LOG.ordinal()] = 11;
            } catch (NoSuchFieldError e11) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.ACCESS_LOCATION.ordinal()] = 12;
            } catch (NoSuchFieldError e12) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_PHONE_STATE.ordinal()] = 13;
            } catch (NoSuchFieldError e13) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.CAMERA_IMAGE.ordinal()] = 14;
            } catch (NoSuchFieldError e14) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.CAMERA_VIDEO.ordinal()] = 15;
            } catch (NoSuchFieldError e15) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.RECORD_AUDIO.ordinal()] = 16;
            } catch (NoSuchFieldError e16) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.CHANGE_NETWORK_STATE.ordinal()] = 17;
            } catch (NoSuchFieldError e17) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.CHANGE_WIFI_STATE.ordinal()] = 18;
            } catch (NoSuchFieldError e18) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.BLUETOOTH.ordinal()] = 19;
            } catch (NoSuchFieldError e19) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.NFC.ordinal()] = 20;
            } catch (NoSuchFieldError e20) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_CALENDAR.ordinal()] = 21;
            } catch (NoSuchFieldError e21) {
            }
        }
    }

    public void dismiss() {
        VivoPermissionService.printfQuatitiesLog("dismissing VivoPermissionDeniedDialogModeThree 3 ...");
        cancelConfirmTimer();
        setPermissionResultSync(2);
        if (this.mAlertDialog != null) {
            synchronized (this.mAlertDialog) {
                this.mAlertDialog.dismiss();
            }
            this.mAlertDialog = null;
        }
    }

    private final class ConfirmDialogListener implements DialogInterface.OnClickListener {
        ConfirmDialogListener() {
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialog, int which) {
            VivoPermissionDeniedDialogModeThree.this.cancelConfirmTimer();
            VivoPermissionDeniedDialogModeThree.this.isDialogChecked = true;
            if (which == -1) {
                VivoPermissionDeniedDialogModeThree.this.setPermissionResultSync(1);
            } else if (which == -2) {
                VivoPermissionDeniedDialogModeThree.this.setPermissionResultSync(2);
            }
            VivoPermissionType.getVPType(VivoPermissionDeniedDialogModeThree.this.mPermissionName).getVPTypeId();
            if (VivoPermissionDeniedDialogModeThree.this.mVPS.checkConfigDeniedMode(VivoPermissionDeniedDialogModeThree.this.mPackageName, VivoPermissionDeniedDialogModeThree.this.mPermissionName) == 48) {
                VivoPermissionDeniedDialogModeThree.this.mVPS.setConfigDeniedMode(VivoPermissionDeniedDialogModeThree.this.mPackageName, VivoPermissionDeniedDialogModeThree.this.mPermissionName, 80, VivoPermissionDeniedDialogModeThree.this.mCallingUid);
            }
        }
    }

    public boolean isPermissionConfirmed() {
        return this.mPermissionResult != 0;
    }

    public int getPermissionResult(String permName) {
        return this.mPermissionResult;
    }

    public int getCallingUid() {
        return this.mCallingUid;
    }

    public void handleWaitTimeOut() {
        this.mPermissionResult = 2;
    }

    public void registerCallback(IVivoPermissionCallback cb) {
        synchronized (this.mCallbacks) {
            this.mCallbacks.register(cb);
        }
    }

    public void notifyCallbacks(boolean result) {
        synchronized (this.mCallbacks) {
            int n = this.mCallbacks.beginBroadcast();
            for (int i = 0; i < n; i++) {
                try {
                    this.mCallbacks.getBroadcastItem(i).onPermissionConfirmed(result);
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            }
            this.mCallbacks.finishBroadcast();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setPermissionResultSync(int result) {
        synchronized (this) {
            this.mPermissionResult = result;
            int vpTypeId = VivoPermissionType.getVPType(this.mPermissionName).getVPTypeId();
            if (this.isDialogChecked) {
                this.mVPS.setAppPermission(this.mPackageName, vpTypeId, result);
            }
            boolean z = true;
            if (result != 1) {
                z = false;
            }
            notifyCallbacks(z);
            this.mVPS.removeVPD3(this.mVPDKey);
            notifyAll();
        }
    }

    private void startConfirmTimer(long timeout, long period) {
        if (this.mConfirmTimer == null) {
            this.mConfirmTimer = new Timer();
        }
        this.mConfirmTimer.schedule(new ConfirmTimerTask(timeout, period), period, period);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cancelConfirmTimer() {
        if (this.mConfirmTimer != null) {
            this.mConfirmTimer.cancel();
            this.mConfirmTimer = null;
        }
    }

    private final class ConfirmTimerTask extends TimerTask {
        private long mPeriod;
        private long mTimeLeft;

        ConfirmTimerTask(long timeout, long period) {
            this.mTimeLeft = 0L;
            this.mPeriod = 0L;
            this.mTimeLeft = timeout;
            this.mPeriod = period;
        }

        private boolean needDismiss() {
            boolean superSaverOn = SystemProperties.getBoolean("sys.super_power_save", false);
            return superSaverOn || VivoPermissionDeniedDialogModeThree.this.mVPS.isKeyguardLocked();
        }

        @Override // java.util.TimerTask, java.lang.Runnable
        public void run() {
            this.mTimeLeft -= this.mPeriod;
            if (this.mTimeLeft <= 0 || needDismiss()) {
                VivoPermissionDeniedDialogModeThree.this.dismiss();
            } else {
                updateDialog();
            }
        }

        private void updateDialog() {
            VivoPermissionDeniedDialogModeThree.this.mUiHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionDeniedDialogModeThree.ConfirmTimerTask.1
                @Override // java.lang.Runnable
                public void run() {
                    VivoPermissionService.printfQuatitiesLog("3 mTimeLeft=" + ConfirmTimerTask.this.mTimeLeft);
                    if (VivoPermissionDeniedDialogModeThree.this.mAlertDialog != null) {
                        synchronized (VivoPermissionDeniedDialogModeThree.this.mAlertDialog) {
                            if (VivoPermissionDeniedDialogModeThree.this.mAlertDialog != null) {
                                Button button = VivoPermissionDeniedDialogModeThree.this.mAlertDialog.getButton(-2);
                                button.setText(VivoPermissionDeniedDialogModeThree.this.getNegativeButtonText(ConfirmTimerTask.this.mTimeLeft / ConfirmTimerTask.this.mPeriod));
                            }
                        }
                    }
                }
            });
        }
    }
}
