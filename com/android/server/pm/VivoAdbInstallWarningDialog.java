package com.android.server.pm;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.hardware.devicestate.DeviceState;
import android.hardware.devicestate.DeviceStateManager;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import android.view.ContextThemeWrapper;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.TextView;
import com.android.server.display.brightness.dc.VivoLcmDcManager;
import com.vivo.content.IconRedrawManger;
import com.vivo.content.ImageUtil;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import java.util.Timer;
import java.util.TimerTask;
import vivo.util.VSlog;
import vivo.util.VivoThemeUtil;

/* loaded from: classes.dex */
final class VivoAdbInstallWarningDialog implements DialogInterface.OnCancelListener {
    private static final long CONFIRM_PERIOD = 1000;
    private static final long CONFIRM_TIMEOUT = 10000;
    private static final int EXPANDED_STATE = 1;
    private static final int FILP_DEFAULT_DISPLAY = 0;
    private static final int FILP_SECONDARY_DISPLAY = 1;
    private static final int FLIP_STATE = 0;
    private static final float FONT_SCALE_THRESHLOD = 0.001f;
    private static final long FORBID_GET_APP_LIST_CONFIRM_TIMEOUT = 10000;
    private static final int LIMIT_LEVEL = 7;
    private static final String TAG = "VivoADBInstallWarningDialog";
    public static final int WARNING_CONFIRM_ALLOW = 2;
    public static final int WARNING_CONFIRM_CANCEL = 1;
    public static final int WARNING_CONFIRM_TIME_OUT = 3;
    public static final int WARN_DIALOG_FLAG = 268435456;
    private static float[] sSysFontLevel = null;
    protected boolean isDialogChecked;
    private AlertDialog mAlertDialog;
    private int mAppInstallFlags;
    private String mAppName;
    private DeviceStateManager.DeviceStateCallback mCallback;
    private int mCallingPid;
    protected CheckBox mCheckBox;
    private Timer mConfirmTimer;
    private Context mContext;
    private DeviceStateManager mDeviceStateManager;
    protected boolean mDialogIsChecked;
    private int mDisplayId;
    private DisplayManager mDisplayManager;
    protected boolean mIsFirstShow;
    private final Object mLock;
    private String mPackageName;
    private PackageManagerService mPms;
    protected boolean mRememberChoice;
    private Handler mUiHandler;
    public boolean mWarnDialogIsTimeOut;
    private int mWarningResult;

    public VivoAdbInstallWarningDialog(PackageManagerService pms, Context context, Handler uiHandler, String packageName, String appName) {
        this.mPms = null;
        this.mContext = null;
        this.mPackageName = null;
        this.mAppName = null;
        this.mWarningResult = 1;
        this.mAlertDialog = null;
        this.mConfirmTimer = null;
        this.mUiHandler = null;
        this.mLock = new Object();
        this.mAppInstallFlags = 0;
        this.mRememberChoice = false;
        this.isDialogChecked = false;
        this.mDialogIsChecked = false;
        this.mIsFirstShow = true;
        this.mWarnDialogIsTimeOut = false;
        this.mCallingPid = -1;
        this.mDisplayId = 0;
        this.mCallback = new DeviceStateManager.DeviceStateCallback() { // from class: com.android.server.pm.VivoAdbInstallWarningDialog.1
            public void onDeviceStateChanged(DeviceState deviceState) {
                int state = deviceState.getIdentifier();
                if (state != 1) {
                    VivoAdbInstallWarningDialog.this.mDisplayId = 1;
                } else {
                    VivoAdbInstallWarningDialog.this.mDisplayId = 0;
                }
            }
        };
        this.mPms = pms;
        this.mContext = context;
        this.mUiHandler = uiHandler;
        this.mPackageName = packageName;
        this.mAppName = appName;
        if (this.mDeviceStateManager == null) {
            this.mDeviceStateManager = (DeviceStateManager) this.mContext.getSystemService(DeviceStateManager.class);
            this.mDeviceStateManager.registerCallback(this.mContext.getMainExecutor(), this.mCallback);
        }
        this.mDisplayManager = (DisplayManager) this.mContext.getSystemService("display");
    }

    public void show() {
        synchronized (this.mLock) {
            ConfirmDialogListener listener = new ConfirmDialogListener();
            this.mAlertDialog = new AlertDialog.Builder(this.mContext, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT)).setTitle(51250066).setMessage(String.format(this.mContext.getString(51250065), this.mAppName)).setNegativeButton(getNegativeButtonText(10L), listener).setPositiveButton(51250063, listener).setOnCancelListener(this).create();
            this.mAlertDialog.getWindow().setType(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
            this.mAlertDialog.getWindow().getAttributes().flags |= 1;
            this.mAlertDialog.show();
            startConfirmTimer(10000L, 1000L);
        }
    }

    public VivoAdbInstallWarningDialog(PackageManagerService pms, Context context, Handler uiHandler, String packageName, String appName, int installFlags) {
        this.mPms = null;
        this.mContext = null;
        this.mPackageName = null;
        this.mAppName = null;
        this.mWarningResult = 1;
        this.mAlertDialog = null;
        this.mConfirmTimer = null;
        this.mUiHandler = null;
        this.mLock = new Object();
        this.mAppInstallFlags = 0;
        this.mRememberChoice = false;
        this.isDialogChecked = false;
        this.mDialogIsChecked = false;
        this.mIsFirstShow = true;
        this.mWarnDialogIsTimeOut = false;
        this.mCallingPid = -1;
        this.mDisplayId = 0;
        this.mCallback = new DeviceStateManager.DeviceStateCallback() { // from class: com.android.server.pm.VivoAdbInstallWarningDialog.1
            public void onDeviceStateChanged(DeviceState deviceState) {
                int state = deviceState.getIdentifier();
                if (state != 1) {
                    VivoAdbInstallWarningDialog.this.mDisplayId = 1;
                } else {
                    VivoAdbInstallWarningDialog.this.mDisplayId = 0;
                }
            }
        };
        this.mPms = pms;
        this.mContext = context;
        this.mUiHandler = uiHandler;
        this.mPackageName = packageName;
        this.mAppName = appName;
        this.mAppInstallFlags = installFlags;
        if (this.mDeviceStateManager == null) {
            this.mDeviceStateManager = (DeviceStateManager) this.mContext.getSystemService(DeviceStateManager.class);
            this.mDeviceStateManager.registerCallback(this.mContext.getMainExecutor(), this.mCallback);
        }
        this.mDisplayManager = (DisplayManager) this.mContext.getSystemService("display");
    }

    public void showAppStoreWarnDialog() {
        synchronized (this.mLock) {
            ConfirmDialogListener listener = new ConfirmDialogListener();
            this.mAlertDialog = new AlertDialog.Builder(this.mContext, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT)).setTitle(51250470).setMessage(String.format(this.mContext.getString(51250469), new Object[0])).setNegativeButton(getNegativeButtonText(10L), listener).setPositiveButton(51250468, listener).setOnCancelListener(this).setCancelable(false).create();
            this.mAlertDialog.getWindow().setType(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
            this.mAlertDialog.getWindow().getAttributes().flags |= 1;
            this.mAlertDialog.show();
            startConfirmTimer(10000L, 1000L);
        }
    }

    public VivoAdbInstallWarningDialog(PackageManagerService pms, Context context, Handler uiHandler, String packageName, String appName, int installFlags, int callingPid) {
        this.mPms = null;
        this.mContext = null;
        this.mPackageName = null;
        this.mAppName = null;
        this.mWarningResult = 1;
        this.mAlertDialog = null;
        this.mConfirmTimer = null;
        this.mUiHandler = null;
        this.mLock = new Object();
        this.mAppInstallFlags = 0;
        this.mRememberChoice = false;
        this.isDialogChecked = false;
        this.mDialogIsChecked = false;
        this.mIsFirstShow = true;
        this.mWarnDialogIsTimeOut = false;
        this.mCallingPid = -1;
        this.mDisplayId = 0;
        this.mCallback = new DeviceStateManager.DeviceStateCallback() { // from class: com.android.server.pm.VivoAdbInstallWarningDialog.1
            public void onDeviceStateChanged(DeviceState deviceState) {
                int state = deviceState.getIdentifier();
                if (state != 1) {
                    VivoAdbInstallWarningDialog.this.mDisplayId = 1;
                } else {
                    VivoAdbInstallWarningDialog.this.mDisplayId = 0;
                }
            }
        };
        this.mPms = pms;
        this.mContext = context;
        this.mUiHandler = uiHandler;
        this.mPackageName = packageName;
        this.mAppName = appName;
        this.mAppInstallFlags = installFlags;
        this.mCallingPid = callingPid;
        if (this.mDeviceStateManager == null) {
            this.mDeviceStateManager = (DeviceStateManager) this.mContext.getSystemService(DeviceStateManager.class);
            this.mDeviceStateManager.registerCallback(this.mContext.getMainExecutor(), this.mCallback);
        }
        this.mDisplayManager = (DisplayManager) this.mContext.getSystemService("display");
    }

    public void showGetInstallPackageWarnDialog(boolean isFirstShow) {
        int i;
        View layout;
        View layout2;
        Button warningButton;
        String msg;
        Object allowButton;
        ConfirmDialogListener listener = new ConfirmDialogListener();
        this.mContext = new ContextThemeWrapper(this.mContext, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT));
        boolean z = (this.mContext.getResources() == null || this.mContext.getResources().getConfiguration() == null || this.mContext.getResources().getConfiguration().orientation != 2) ? false : true;
        boolean isLandscape = z;
        if (PackageManagerService.DEBUG_FOR_FB_APL) {
            VSlog.d(TAG, "showGetInstallPackageWarnDialog isLandscape=" + isLandscape);
        }
        LayoutInflater inflater = (LayoutInflater) this.mContext.getSystemService("layout_inflater");
        int i2 = 50528429;
        if (isLandscape) {
            i = 50528429;
        } else {
            i = 50528426;
        }
        inflater.inflate(i, (ViewGroup) null);
        int limitLevelFontScale = getCurFontLevel(this.mContext);
        if (limitLevelFontScale >= 7) {
            layout = inflater.inflate(50528428, (ViewGroup) null);
        } else {
            if (!isLandscape) {
                i2 = 50528426;
            }
            layout = inflater.inflate(i2, (ViewGroup) null);
        }
        if ("flip".equals(FtDeviceInfo.getDeviceType()) && this.mDisplayId == 1) {
            this.mContext = this.mContext.createDisplayContext(this.mDisplayManager.getDisplay(this.mDisplayId));
            this.mContext = new ContextThemeWrapper(this.mContext, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT));
            View layout3 = ((LayoutInflater) this.mContext.getSystemService("layout_inflater")).inflate(50528427, (ViewGroup) null);
            layout2 = layout3;
        } else {
            layout2 = layout;
        }
        TextView content = (TextView) layout2.findViewById(51183750);
        ImageView appIcon = (ImageView) layout2.findViewById(51183636);
        ImageView permissionIcon = (ImageView) layout2.findViewById(51183923);
        appIcon.setImageBitmap(getBitmap());
        permissionIcon.setImageDrawable(this.mContext.getResources().getDrawable(50465885));
        Button allowButton2 = (Button) layout2.findViewById(51183631);
        Button allowForgroundButton = (Button) layout2.findViewById(51183632);
        Button warningButton2 = (Button) layout2.findViewById(51184162);
        Button deniedButton = (Button) layout2.findViewById(51183767);
        Button ontime_button = (Button) layout2.findViewById(51183918);
        allowButton2.setOnClickListener(listener);
        allowForgroundButton.setOnClickListener(listener);
        warningButton2.setOnClickListener(listener);
        deniedButton.setOnClickListener(listener);
        ontime_button.setOnClickListener(listener);
        this.mIsFirstShow = isFirstShow;
        warningButton2.setText(getNegativeButtonText(10L));
        String contentStr = String.format(this.mContext.getString(51250338), this.mAppName);
        content.setText(contentStr);
        TextView contentHint = (TextView) layout2.findViewById(51183803);
        if (VivoPmsDatabaseUtils.isRomVersionIsLow_30()) {
            warningButton = warningButton2;
            msg = this.mContext.getString(51250332);
        } else {
            warningButton = warningButton2;
            msg = this.mContext.getString(51249660);
        }
        if (PackageManagerService.DEBUG_FOR_FB_APL) {
            allowButton = allowButton2;
            VSlog.d(TAG, "showGetInstallPackageWarnDialog msg " + msg + " isFirstShow : " + isFirstShow);
        } else {
            allowButton = allowButton2;
        }
        contentHint.setText(msg);
        Object obj = this.mLock;
        synchronized (obj) {
            try {
                try {
                    try {
                        this.mAlertDialog = new AlertDialog.Builder(this.mContext, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT)).setView(layout2).setCancelable(false).create();
                        WindowManager.LayoutParams attrs = this.mAlertDialog.getWindow().getAttributes();
                        attrs.type = VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE;
                        attrs.flags |= 1;
                        if ("flip".equals(FtDeviceInfo.getDeviceType())) {
                            try {
                                if (this.mDisplayId == 1) {
                                    attrs.gravity = 17;
                                    attrs.width = -1;
                                    attrs.height = -2;
                                    attrs.setTrustedOverlay();
                                }
                            } catch (Throwable th) {
                                th = th;
                                allowButton = obj;
                                throw th;
                            }
                        }
                        this.mAlertDialog.getWindow().setAttributes(attrs);
                        this.mAlertDialog.getWindow().setFlags(262144, 262144);
                        this.mAlertDialog.getWindow().setFlags(32, 32);
                        this.mAlertDialog.getWindow().getDecorView().setOnTouchListener(listener);
                        this.mAlertDialog.setOnKeyListener(new DialogInterface.OnKeyListener() { // from class: com.android.server.pm.VivoAdbInstallWarningDialog.2
                            @Override // android.content.DialogInterface.OnKeyListener
                            public boolean onKey(DialogInterface dialog, int keyCode, KeyEvent event) {
                                if (keyCode == 4 && event.getAction() == 0) {
                                    VivoAdbInstallWarningDialog.this.mRememberChoice = false;
                                    VivoAdbInstallWarningDialog.this.mDialogIsChecked = false;
                                    VivoAdbInstallWarningDialog.this.setWarningConfirmResultSync(1);
                                    VivoAdbInstallWarningDialog.this.dismiss();
                                }
                                return true;
                            }
                        });
                        this.mAlertDialog.show();
                        startConfirmTimer(10000L, 1000L, warningButton);
                    } catch (Throwable th2) {
                        th = th2;
                        allowButton = obj;
                    }
                } catch (Throwable th3) {
                    th = th3;
                    allowButton = obj;
                }
            } catch (Throwable th4) {
                th = th4;
            }
        }
    }

    public Bitmap getBitmap() throws PackageManager.NameNotFoundException {
        ApplicationInfo applicationInfo;
        Drawable icon = null;
        PackageManager mPackageManager = this.mContext.getPackageManager();
        IconRedrawManger iconRedrawManger = IconRedrawManger.getInstance(this.mContext);
        try {
            applicationInfo = mPackageManager.getApplicationInfo(this.mPackageName, 0);
            icon = applicationInfo.loadIcon(mPackageManager);
        } catch (PackageManager.NameNotFoundException e) {
            applicationInfo = null;
        }
        if (applicationInfo != null) {
            boolean isNightMode = isNightMode(this.mContext);
            Bitmap bitmap = iconRedrawManger.createIconBitmap(this.mContext, icon, applicationInfo.packageName, (String) null, !isNightMode);
            return bitmap;
        }
        Drawable defaultIcon = mPackageManager.getDefaultActivityIcon();
        ImageUtil imageUtil = ImageUtil.getInstance(this.mContext);
        return imageUtil.createRedrawIconBitmap(defaultIcon);
    }

    public boolean isNightMode(Context context) {
        return 1 == Settings.System.getInt(context.getContentResolver(), VivoLcmDcManager.VIVO_DARK_COLOR, -2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dismiss() {
        synchronized (this.mLock) {
            cancelConfirmTimer();
            if (this.mAlertDialog != null) {
                this.mAlertDialog.dismiss();
                this.mAlertDialog = null;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setWarningConfirmResultSync(int result) {
        synchronized (this) {
            this.mWarningResult = result;
            notifyAll();
        }
    }

    public int getWarningConfirmResult() {
        if (this.mCheckBox != null) {
            this.mDialogIsChecked = this.mCheckBox.isChecked();
        }
        if (PackageManagerService.DEBUG_FOR_FB_APL) {
            VSlog.d(TAG, "mDialogIsChecked " + this.mDialogIsChecked + " mRememberChoice:" + this.mRememberChoice + " isDialogChecked:" + this.isDialogChecked + " mWarningResult:" + this.mWarningResult);
        }
        return this.mWarningResult;
    }

    private void setPermissionResultSync(int result) {
        dismiss();
    }

    private final class ConfirmDialogListener implements DialogInterface.OnClickListener, CompoundButton.OnCheckedChangeListener, View.OnClickListener, View.OnTouchListener {
        ConfirmDialogListener() {
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialog, int which) {
        }

        @Override // android.widget.CompoundButton.OnCheckedChangeListener
        public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
            VivoAdbInstallWarningDialog.this.mRememberChoice = isChecked;
        }

        @Override // android.view.View.OnClickListener
        public void onClick(View view) {
            switch (view.getId()) {
                case 51183631:
                    VivoAdbInstallWarningDialog.this.mRememberChoice = true;
                    VivoAdbInstallWarningDialog.this.setWarningConfirmResultSync(2);
                    VivoAdbInstallWarningDialog.this.dismiss();
                    break;
                case 51183767:
                    VivoAdbInstallWarningDialog.this.mRememberChoice = true;
                    VivoAdbInstallWarningDialog.this.mDialogIsChecked = true;
                    VivoAdbInstallWarningDialog.this.setWarningConfirmResultSync(1);
                    VivoAdbInstallWarningDialog.this.dismiss();
                    break;
                case 51184162:
                    VivoAdbInstallWarningDialog.this.mRememberChoice = true;
                    VivoAdbInstallWarningDialog.this.mDialogIsChecked = false;
                    VivoAdbInstallWarningDialog.this.setWarningConfirmResultSync(1);
                    VivoAdbInstallWarningDialog.this.dismiss();
                    break;
            }
        }

        @Override // android.view.View.OnTouchListener
        public boolean onTouch(View view, MotionEvent event) {
            if (event.getAction() == 4) {
                VivoAdbInstallWarningDialog.this.mRememberChoice = false;
                VivoAdbInstallWarningDialog.this.mDialogIsChecked = false;
                VivoAdbInstallWarningDialog.this.setWarningConfirmResultSync(1);
                VivoAdbInstallWarningDialog.this.dismiss();
            }
            return true;
        }
    }

    @Override // android.content.DialogInterface.OnCancelListener
    public void onCancel(DialogInterface dialog) {
        setWarningConfirmResultSync(1);
    }

    private void startConfirmTimer(long timeout, long period) {
        if (this.mConfirmTimer == null) {
            this.mConfirmTimer = new Timer();
        }
        this.mConfirmTimer.schedule(new ConfirmTimerTask(timeout, period), period, period);
    }

    private void startConfirmTimer(long timeout, long period, Button button) {
        if (this.mConfirmTimer == null) {
            this.mConfirmTimer = new Timer();
        }
        this.mConfirmTimer.schedule(new ConfirmTimerTask(timeout, period, button), period, period);
    }

    private void cancelConfirmTimer() {
        if (this.mConfirmTimer != null) {
            this.mConfirmTimer.cancel();
            this.mConfirmTimer = null;
        }
    }

    private final class ConfirmTimerTask extends TimerTask {
        private Button mButton;
        private long mPeriod;
        private long mTimeLeft;

        ConfirmTimerTask(long timeout, long period) {
            this.mTimeLeft = 0L;
            this.mPeriod = 0L;
            this.mTimeLeft = timeout;
            this.mPeriod = period;
        }

        ConfirmTimerTask(long timeout, long period, Button button) {
            this.mTimeLeft = 0L;
            this.mPeriod = 0L;
            this.mTimeLeft = timeout;
            this.mPeriod = period;
            this.mButton = button;
        }

        @Override // java.util.TimerTask, java.lang.Runnable
        public void run() {
            this.mTimeLeft -= this.mPeriod;
            if (this.mTimeLeft <= 0) {
                if ((VivoAdbInstallWarningDialog.this.mAppInstallFlags & 268435456) != 0) {
                    VivoAdbInstallWarningDialog.this.setWarningConfirmResultSync(3);
                } else {
                    VivoAdbInstallWarningDialog.this.setWarningConfirmResultSync(1);
                }
                VivoAdbInstallWarningDialog.this.dismiss();
                return;
            }
            updateDialog();
        }

        private void updateDialog() {
            VivoAdbInstallWarningDialog.this.mUiHandler.post(new Runnable() { // from class: com.android.server.pm.VivoAdbInstallWarningDialog.ConfirmTimerTask.1
                @Override // java.lang.Runnable
                public void run() {
                    synchronized (VivoAdbInstallWarningDialog.this.mLock) {
                        if (VivoAdbInstallWarningDialog.this.mAlertDialog != null) {
                            if (VivoAdbInstallWarningDialog.this.mAlertDialog.getButton(-2) != null) {
                                VivoAdbInstallWarningDialog.this.mAlertDialog.getButton(-2).setText(VivoAdbInstallWarningDialog.this.getNegativeButtonText(ConfirmTimerTask.this.mTimeLeft / ConfirmTimerTask.this.mPeriod));
                            }
                            if (ConfirmTimerTask.this.mButton != null) {
                                ConfirmTimerTask.this.mButton.setText(VivoAdbInstallWarningDialog.this.getNegativeButtonText(ConfirmTimerTask.this.mTimeLeft / ConfirmTimerTask.this.mPeriod));
                            }
                        }
                    }
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getNegativeButtonText(long timeLeft) {
        StringBuffer sb = new StringBuffer();
        if ((this.mAppInstallFlags & 4194304) != 0) {
            sb.append(this.mContext.getString(51250467));
        } else if ((this.mAppInstallFlags & 268435456) != 0) {
            if (this.mIsFirstShow) {
                sb.append(this.mContext.getString(51249575));
            } else {
                sb.append(this.mContext.getString(51250178));
            }
        } else {
            sb.append(this.mContext.getString(51250064));
        }
        sb.append(" (").append(timeLeft).append("s").append(")");
        return sb.toString();
    }

    public int getCallingPid() {
        return this.mCallingPid;
    }

    public static float[] getSysLevel() {
        if (sSysFontLevel != null) {
            return sSysFontLevel;
        }
        try {
            String fontSizeLevelStr = SystemProperties.get("persist.vivo.font_size_level");
            VSlog.d(TAG, "getSysLevel: " + fontSizeLevelStr);
            if (fontSizeLevelStr != null) {
                String[] fontSizeLevel = fontSizeLevelStr.split(";");
                sSysFontLevel = new float[fontSizeLevel.length];
                for (int i = 0; i < fontSizeLevel.length; i++) {
                    sSysFontLevel[i] = Float.parseFloat(fontSizeLevel[i]);
                }
                return sSysFontLevel;
            }
        } catch (Exception e) {
            VSlog.e(TAG, "getSysLevel error=" + e.getMessage());
            e.printStackTrace();
        }
        sSysFontLevel = new float[]{0.8f, 0.9f, 1.0f, 1.12f, 1.25f, 1.54f, 1.88f};
        return sSysFontLevel;
    }

    private static int getCurFontLevel(Context context) {
        float fontScale = context.getResources().getConfiguration().fontScale;
        float[] sysFontLevel = getSysLevel();
        for (int i = 0; i < sysFontLevel.length; i++) {
            if (fontScale < sysFontLevel[i] + FONT_SCALE_THRESHLOD) {
                int fontLevel = i + 1;
                return fontLevel;
            }
        }
        return 3;
    }
}
