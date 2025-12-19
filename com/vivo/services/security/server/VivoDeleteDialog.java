package com.vivo.services.security.server;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.TextView;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.services.mediametrics.audio.threadexp.VivoRecordThreadExpAnchor;
import java.io.File;
import java.util.Timer;
import java.util.TimerTask;
import vivo.util.VivoThemeUtil;

/* loaded from: classes.dex */
public final class VivoDeleteDialog {
    public static final long CONFIRM_PERIOD = 1000;
    public static final long CONFIRM_TIMEOUT = 20000;
    public static final String PROP_SUPER_SAVER = "sys.super_power_save";
    private int mCallingUid;
    private Context mContext;
    private String mPackageName;
    private String mPathName;
    private String mPathPkg;
    private String mType;
    private Handler mUiHandler;
    private String mVPDKey;
    private VivoPermissionService mVPS;
    private long timeLeft;
    private Timer mConfirmTimer = null;
    private final Object mLock = new Object();
    private AlertDialog mAlertDialog = null;
    private int mPermissionResult = 0;
    private boolean isUserClicked = false;

    public VivoDeleteDialog(VivoPermissionService vps, Context context, Handler uiHandler, String packageName, String pathName, String pathPkg, String type, int uid, String key) {
        this.mVPS = null;
        this.mContext = null;
        this.mUiHandler = null;
        this.mCallingUid = -1;
        this.mVPDKey = null;
        this.mPackageName = null;
        this.mPathName = null;
        this.mPathPkg = "";
        this.mType = "";
        this.mVPS = vps;
        this.mContext = new ContextThemeWrapper(context, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT));
        this.mUiHandler = uiHandler;
        this.mPackageName = packageName;
        this.mPathName = pathName;
        this.mCallingUid = uid;
        this.mVPDKey = key;
        this.mPathPkg = pathPkg;
        this.mType = type;
    }

    public void show() {
        String packageName = this.mPackageName;
        String pathName = this.mPathName;
        new File(this.mPathName);
        ConfirmDialogListener listener = new ConfirmDialogListener();
        LayoutInflater inflater = (LayoutInflater) this.mContext.getSystemService("layout_inflater");
        View layout = inflater.inflate(50528308, (ViewGroup) null);
        TextView content = (TextView) layout.findViewById(51183750);
        TextView contentHint = (TextView) layout.findViewById(51183803);
        String contentStr = String.format(this.mContext.getString(51250138), getAppName(packageName), pathName);
        content.setText(contentStr);
        contentHint.setText(getHintText(this.mPathPkg, this.mType));
        this.mAlertDialog = new AlertDialog.Builder(this.mContext, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT)).setTitle(51249776).setView(layout).setNegativeButton(getNegativeButtonText(20L), listener).setPositiveButton(51249580, listener).create();
        this.mAlertDialog.getWindow().setType(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
        this.mAlertDialog.getWindow().getAttributes().type = VivoRecordThreadExpAnchor.VIVO_AUDIO_MM_EVENTTYPE;
        this.mAlertDialog.setCancelable(false);
        this.mAlertDialog.show();
        startConfirmTimer(20000L, 1000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getNegativeButtonText(long timeLeft) {
        StringBuffer sb = new StringBuffer();
        sb.append("(").append(timeLeft).append("s").append(")");
        sb.append(this.mContext.getString(51249575));
        return sb.toString();
    }

    private String getAppName(String packageName) throws PackageManager.NameNotFoundException {
        try {
            PackageInfo pi = this.mContext.getPackageManager().getPackageInfo(packageName, 64);
            return pi.applicationInfo.loadLabel(this.mContext.getPackageManager()).toString();
        } catch (PackageManager.NameNotFoundException e) {
            VivoPermissionService.printfInfo("Can't get calling app package info");
            e.printStackTrace();
            return packageName;
        }
    }

    private String getHintText(String pkg, String types) {
        StringBuffer result = new StringBuffer("");
        if (TextUtils.isEmpty(pkg)) {
            if (TextUtils.isEmpty(types)) {
                return result.toString();
            }
            String[] splitTypes = types.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            for (int i = 0; i < splitTypes.length; i++) {
                result.append(getTypeText(splitTypes[i]));
                if (i < splitTypes.length - 1) {
                    result.append((char) 12289);
                }
            }
            return String.format(this.mContext.getString(51250171), result.toString());
        }
        String[] splitTypes2 = types.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        for (int i2 = 0; i2 < splitTypes2.length; i2++) {
            result.append(getTypeText(splitTypes2[i2]));
            if (i2 < splitTypes2.length - 1) {
                result.append((char) 12289);
            }
        }
        return String.format(this.mContext.getString(51250172), getAppName(pkg), result.toString());
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:101:0x0177  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private java.lang.String getTypeText(java.lang.String r3) {
        /*
            Method dump skipped, instructions count: 900
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.security.server.VivoDeleteDialog.getTypeText(java.lang.String):java.lang.String");
    }

    public void dismiss() {
        VivoPermissionService.printfInfo("dismissing VivoDeleteDialog...");
        cancelConfirmTimer();
        setPermissionResultSync(2);
        synchronized (this.mLock) {
            if (this.mAlertDialog != null) {
                this.mAlertDialog.dismiss();
                this.mAlertDialog = null;
            }
        }
    }

    private final class ConfirmDialogListener implements DialogInterface.OnClickListener, CompoundButton.OnCheckedChangeListener {
        ConfirmDialogListener() {
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialog, int which) {
            VivoDeleteDialog.this.cancelConfirmTimer();
            VivoDeleteDialog.this.isUserClicked = true;
            if (which == -1) {
                VivoDeleteDialog.this.setPermissionResultSync(1);
            } else if (which == -2) {
                VivoDeleteDialog.this.setPermissionResultSync(2);
            }
        }

        @Override // android.widget.CompoundButton.OnCheckedChangeListener
        public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
        }
    }

    public boolean isPermissionConfirmed() {
        return this.mPermissionResult != 0;
    }

    public boolean isUserClicked() {
        return this.isUserClicked;
    }

    public int getPermissionResult(String pathName) {
        return this.mPermissionResult;
    }

    public int getCallingUid() {
        return this.mCallingUid;
    }

    public void handleWaitTimeOut() {
        this.mPermissionResult = 2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setPermissionResultSync(int result) {
        synchronized (this) {
            this.mPermissionResult = result;
            this.mVPS.removeVDD(this.mVPDKey);
            int click = -1;
            if (this.isUserClicked) {
                if (result == 1) {
                    click = 1;
                } else if (result == 2) {
                    click = 2;
                }
            } else {
                click = 3;
            }
            VCD_VC(click, 20 - ((int) this.timeLeft));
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
            return superSaverOn || VivoDeleteDialog.this.mVPS.isKeyguardLocked();
        }

        @Override // java.util.TimerTask, java.lang.Runnable
        public void run() {
            synchronized (this) {
                this.mTimeLeft -= this.mPeriod;
                VivoDeleteDialog.this.setTimeLeft(this.mTimeLeft / this.mPeriod);
            }
            if (this.mTimeLeft <= 0 || needDismiss()) {
                VivoDeleteDialog.this.dismiss();
            } else {
                updateDialog();
            }
        }

        private void updateDialog() {
            VivoDeleteDialog.this.mUiHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoDeleteDialog.ConfirmTimerTask.1
                @Override // java.lang.Runnable
                public void run() {
                    VivoPermissionService.printfInfo("mTimeLeft=" + ConfirmTimerTask.this.mTimeLeft);
                    if (VivoDeleteDialog.this.mAlertDialog != null) {
                        synchronized (VivoDeleteDialog.this.mLock) {
                            if (VivoDeleteDialog.this.mAlertDialog != null) {
                                Button button = VivoDeleteDialog.this.mAlertDialog.getButton(-2);
                                button.setText(VivoDeleteDialog.this.getNegativeButtonText(ConfirmTimerTask.this.mTimeLeft / ConfirmTimerTask.this.mPeriod));
                            }
                        }
                    }
                }
            });
        }
    }

    private void VCD_VC(int click, int delay) {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setTimeLeft(long timeLeft) {
        this.timeLeft = timeLeft;
    }
}
