package com.android.server.wm;

import android.app.ActivityManager;
import android.app.ActivityManagerNative;
import android.app.AlertDialog;
import android.app.IActivityManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Rect;
import android.os.Handler;
import android.os.UserHandle;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import com.android.internal.policy.PhoneWindow;
import com.android.server.wm.ActivityRecord;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFoldRebootUtilImpl implements IVivoFoldRebootUtil {
    private static final String TAG = "VivoFoldRebootUtilImpl";
    private static VivoFoldRebootUtilImpl sInstance = null;
    private ActivityRecord mActivityRecord;
    private Context mContext;
    private Handler mHandler;
    private boolean mIsDefaultDisplay;
    public boolean mLastIsLandscape;
    public View mRebootView;
    PhoneWindow mRebootWin;
    private WindowManagerService mService;
    boolean sIsRelaunching;
    private Button mRebootButton = null;
    public AlertDialog mCurrentWarningDialog = null;
    public String mCurrentPkg = "";
    public Rect mAppBounds = new Rect();
    String mPendingRestartPkg = "";

    VivoFoldRebootUtilImpl() {
    }

    public static synchronized VivoFoldRebootUtilImpl getInstance() {
        if (sInstance == null) {
            sInstance = new VivoFoldRebootUtilImpl();
        }
        return sInstance;
    }

    public void init(Context context, Handler handler, boolean isDefaultDisplay) {
        this.mContext = context;
        this.mHandler = handler;
        this.mIsDefaultDisplay = isDefaultDisplay;
    }

    public void dismissFoldRebootDialog() {
        if (this.mCurrentWarningDialog == null) {
            return;
        }
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoFoldRebootUtilImpl.1
            @Override // java.lang.Runnable
            public void run() {
                if (VivoFoldRebootUtilImpl.this.mCurrentWarningDialog != null) {
                    VivoFoldRebootUtilImpl.this.mCurrentWarningDialog.dismiss();
                    VivoFoldRebootUtilImpl.this.mCurrentWarningDialog = null;
                }
            }
        });
    }

    public void showFoldedRebootDialog(final String appName, final String packageName, final int currentState) {
        if (this.mCurrentWarningDialog != null && this.mCurrentWarningDialog.isShowing()) {
            return;
        }
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoFoldRebootUtilImpl.2
            @Override // java.lang.Runnable
            public void run() {
                if (VivoFoldRebootUtilImpl.this.mCurrentWarningDialog != null) {
                    VivoFoldRebootUtilImpl.this.mCurrentWarningDialog.dismiss();
                    VivoFoldRebootUtilImpl.this.mCurrentWarningDialog = null;
                }
                ConfirmDialogListener listener = VivoFoldRebootUtilImpl.this.new ConfirmDialogListener(VivoFoldRebootUtilImpl.this.mContext, VivoFoldRebootUtilImpl.this.mHandler);
                String message = String.format(VivoFoldRebootUtilImpl.this.mContext.getString(51249411), appName);
                if (currentState == 2) {
                    message = String.format(VivoFoldRebootUtilImpl.this.mContext.getString(51249410), appName);
                }
                VivoFoldRebootUtilImpl.this.mCurrentWarningDialog = new AlertDialog.Builder(VivoFoldRebootUtilImpl.this.mContext, 51314692).setTitle(51249412).setMessage(message).setPositiveButton(51249408, listener).setNegativeButton(51249409, listener).create();
                VivoFoldRebootUtilImpl.this.mCurrentWarningDialog.getWindow().setType(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
                VivoFoldRebootUtilImpl.this.mCurrentWarningDialog.getWindow().getAttributes().setTitle("FoldRebootAlert");
                VivoFoldRebootUtilImpl.this.mCurrentWarningDialog.getWindow().setGravity(80);
                VivoFoldRebootUtilImpl.this.mCurrentWarningDialog.getWindow().setDimAmount(0.0f);
                WindowManager.LayoutParams lp = VivoFoldRebootUtilImpl.this.mCurrentWarningDialog.getWindow().getAttributes();
                lp.privateFlags |= 16;
                VivoFoldRebootUtilImpl.this.mCurrentWarningDialog.getWindow().setFlags(8, 8);
                VivoFoldRebootUtilImpl.this.mCurrentPkg = packageName;
                VivoFoldRebootUtilImpl.this.mCurrentWarningDialog.setOnShowListener(new DialogInterface.OnShowListener() { // from class: com.android.server.wm.VivoFoldRebootUtilImpl.2.1
                    @Override // android.content.DialogInterface.OnShowListener
                    public void onShow(DialogInterface dialog) {
                        Button positiveButton = ((AlertDialog) dialog).getButton(-1);
                        positiveButton.setBackground(VivoFoldRebootUtilImpl.this.mContext.getResources().getDrawable(50464627, null));
                        Button negativeButton = ((AlertDialog) dialog).getButton(-2);
                        negativeButton.setTextColor(VivoFoldRebootUtilImpl.this.mContext.getColorStateList(50856163));
                    }
                });
                VivoFoldRebootUtilImpl.this.mCurrentWarningDialog.show();
            }
        });
    }

    public void updateRebootView(ActivityRecord r, String reason) {
        int currentState = r.mDisplayContent.getFoldState();
        int startState = r.app.mFoldStateWhenStart;
        String appName = (String) r.mAtmService.mContext.getPackageManager().getApplicationLabel(r.info.applicationInfo);
        ActivityRecord.State activityState = r.getState();
        String packageName = r.packageName;
        r.getConfiguration().windowConfiguration.getAppBounds();
        this.mActivityRecord = r;
        VSlog.i(TAG, reason + " r:" + r + " currentState=" + currentState + " startState=" + startState + " activityState = " + activityState + "  info = " + appName);
        if ((startState == currentState && activityState == ActivityRecord.State.RESUMED) || !r.foldStateChangeShouldReboot()) {
            dismissFoldRebootDialog();
            return;
        }
        if (activityState == ActivityRecord.State.RESUMED && startState != currentState && currentState == 1) {
            showFoldedRebootDialog(appName, packageName, currentState);
        } else if (activityState == ActivityRecord.State.RESUMED && startState != currentState && currentState == 2) {
            showFoldedRebootDialog(appName, packageName, currentState);
        } else {
            dismissFoldRebootDialog();
        }
    }

    private class ConfirmDialogListener implements DialogInterface.OnClickListener {
        Context listenerContext;
        Handler mHandler;

        ConfirmDialogListener(Context context, Handler handler) {
            this.listenerContext = null;
            this.mHandler = null;
            this.listenerContext = context;
            this.mHandler = handler;
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialog, int which) {
            if (which == -1) {
                IActivityManager am = ActivityManagerNative.getDefault();
                try {
                    am.forceStopPackageWithMode(VivoFoldRebootUtilImpl.this.mCurrentPkg, ActivityManager.getCurrentUser(), 1);
                } catch (Exception e) {
                }
                if (IVivoFoldRebootUtil.DEBUG) {
                    VSlog.d(VivoFoldRebootUtilImpl.TAG, "DEBUG_RATIODIALOG: forceStopPackage end");
                }
                this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.wm.VivoFoldRebootUtilImpl.ConfirmDialogListener.1
                    @Override // java.lang.Runnable
                    public void run() {
                        VivoFoldRebootUtilImpl.this.reLaunchCurrentApplication(ConfirmDialogListener.this.listenerContext, ConfirmDialogListener.this.mHandler);
                    }
                }, 100L);
                return;
            }
            if (which == -2) {
                if (VivoFoldRebootUtilImpl.this.mActivityRecord != null && VivoFoldRebootUtilImpl.this.mActivityRecord.app != null) {
                    VivoFoldRebootUtilImpl.this.mActivityRecord.app.mIgnoreFoldReboot = true;
                }
                if (IVivoFoldRebootUtil.DEBUG) {
                    VSlog.d(VivoFoldRebootUtilImpl.TAG, "DEBUG_RATIODIALOG:onClick " + dialog + " which=" + which + " mActivityRecord = " + VivoFoldRebootUtilImpl.this.mActivityRecord);
                }
            }
        }
    }

    public void reLaunchCurrentApplication(Context context, Handler handler) {
        if (DEBUG) {
            VSlog.d(TAG, "DEBUG_RATIODIALOG:reLaunchCurrentApplication mCurrentPkg=" + this.mCurrentPkg);
        }
        try {
            if (this.mCurrentPkg != null) {
                PackageManager pm = context.getPackageManager();
                int userId = ActivityManager.getCurrentUser();
                pm.getPackageInfoAsUser(this.mCurrentPkg, 0, userId);
                this.sIsRelaunching = true;
                this.mPendingRestartPkg = this.mCurrentPkg;
                Intent intent = getLaunchIntentForPackage(this.mCurrentPkg, userId, context);
                if (DEBUG) {
                    VSlog.d(TAG, "DEBUG_RATIODIALOG:reLaunchCurrentApplication intent=" + intent);
                }
                if (intent != null) {
                    intent.addFlags(268435456);
                    intent.addFlags(2097152);
                    intent.addFlags(65536);
                    context.startActivityAsUser(intent, UserHandle.CURRENT);
                }
                handler.postDelayed(new Runnable() { // from class: com.android.server.wm.VivoFoldRebootUtilImpl.3
                    @Override // java.lang.Runnable
                    public void run() {
                        VSlog.v(VivoFoldRebootUtilImpl.TAG, "DEBUG_RATIODIALOG:sIsRelaunching setting false");
                        VivoFoldRebootUtilImpl.this.sIsRelaunching = false;
                    }
                }, 1000L);
            }
        } catch (Exception e) {
        }
    }

    private static Intent getLaunchIntentForPackage(String packageName, int userId, Context context) {
        Intent intentToResolve = new Intent("android.intent.action.MAIN");
        intentToResolve.addCategory("android.intent.category.INFO");
        intentToResolve.setPackage(packageName);
        List<ResolveInfo> ris = context.getPackageManager().queryIntentActivitiesAsUser(intentToResolve, 0, userId);
        if (ris == null || ris.size() <= 0) {
            intentToResolve.removeCategory("android.intent.category.INFO");
            intentToResolve.addCategory("android.intent.category.LAUNCHER");
            intentToResolve.setPackage(packageName);
            ris = context.getPackageManager().queryIntentActivitiesAsUser(intentToResolve, 0, userId);
        }
        if (ris == null || ris.size() <= 0) {
            return null;
        }
        Intent intent = new Intent(intentToResolve);
        intent.setFlags(268435456);
        intent.setClassName(ris.get(0).activityInfo.packageName, ris.get(0).activityInfo.name);
        return intent;
    }

    public void updateCurrentWindowState(String packageName, Rect appBounds) {
        this.mCurrentPkg = packageName;
    }
}
