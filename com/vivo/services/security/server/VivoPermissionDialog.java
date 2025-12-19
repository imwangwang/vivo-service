package com.vivo.services.security.server;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.FtBuild;
import android.os.Handler;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.system.ErrnoException;
import android.system.Os;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.ImageView;
import com.android.server.display.brightness.dc.VivoLcmDcManager;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.policy.InputExceptionReport;
import com.android.server.wm.VivoDragDropReport;
import com.android.server.wm.VivoMultiWindowConfig;
import com.vivo.common.VivoCollectData;
import com.vivo.content.IconRedrawManger;
import com.vivo.content.ImageUtil;
import com.vivo.framework.security.VivoPermissionManager;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.services.mediametrics.audio.threadexp.VivoRecordThreadExpAnchor;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.security.client.IVivoPermissionCallback;
import com.vivo.services.security.client.VivoPermissionInfo;
import com.vivo.services.security.client.VivoPermissionType;
import com.vivo.vcodetransbase.EventTransfer;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.ConcurrentHashMap;

/* loaded from: classes.dex */
public final class VivoPermissionDialog {
    public static final long CONFIRM_DELAY = 500;
    public static final long CONFIRM_PERIOD = 1000;
    public static final long CONFIRM_TIMEOUT = 10000;
    public static final int CONFIRM_TIMEOUT_CAMERA = 20000;
    public static final long CONFIRM_TIMEOUT_UNIFIED = 10000;
    private static final float FONT_SCALE_THRESHLOD = 0.001f;
    private static final String HAN_YI_Hei_TTF = "system/fonts/HYLiLiangHeiJ.ttf";
    private static final String HAN_YI_TTF = "system/fonts/vivoSansSCVF.ttf";
    public static final String INTENT_KEY_CLIPBOARD = "com.vivo.permissionmanager.CLIPBOARD_NOTIFY";
    public static final String INTENT_KEY_LAN = "com.vivo.permissionmanager.LOCAL_NETWORK_NOTIFY";
    public static final String INTENT_KEY_PKGNAME = "pkgname";
    public static final String INTENT_KEY_UID = "uid";
    private static final int LIMIT_LEVEL = 7;
    public static final String PROP_SUPER_SAVER = "sys.super_power_save";
    private static final String RO_REGULAR_TTF = "system/fonts/Roboto-Regular.ttf";
    private static final boolean needChange = true;
    private static final boolean needChangeWeight = true;
    private boolean isVivoImeiPkg;
    private RemoteCallbackList<IVivoPermissionCallback> mCallbacks;
    private int mCallingUid;
    private Context mContext;
    private String mPackageName;
    private String mPermissionName;
    private Handler mUiHandler;
    private String mVPDKey;
    private VivoPermissionService mVPS;
    private boolean timeCountDownRight;
    private static final Object mLock = new Object();
    private static final ConcurrentHashMap<String, Typeface> mTypefacesCache = new ConcurrentHashMap<>();
    public static String DEFAULT_FONT = "DroidSansFallbackBBK";
    public static String FONT_PATH = "/data/vfonts/VivoFont.ttf";
    private static final boolean sOverseas = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    public static final int DEFAULT_WEIGHT = SystemProperties.getInt("persist.vivo.defaultsize", 550);
    private static float sMultiple = 0.0f;
    private static float[] sSysFontLevel = null;
    private Timer mConfirmTimer = null;
    private AlertDialog mAlertDialog = null;
    private int mPermissionResult = 0;
    private boolean mRememberChoice = false;
    private boolean isDialogChecked = false;
    private VivoPermissionInfo mVpi = null;
    private VivoPermissionType mVpt = null;
    private ImageView mPermissionIcon = null;
    private ImageView mAppIcon = null;
    private PackageManager mPackageManager = null;
    private long startTime = 0;
    private long endTime = 0;
    private long duration = 0;
    private HashMap<String, Typeface> mVivoTypefaces = new HashMap<>();

    public VivoPermissionDialog(VivoPermissionService vps, Context context, Handler uiHandler, String packageName, String permName, int uid, String key) {
        this.mVPS = null;
        this.mContext = null;
        this.mUiHandler = null;
        this.mCallingUid = 0;
        this.mVPDKey = null;
        this.mPackageName = null;
        this.mPermissionName = null;
        this.mCallbacks = null;
        this.isVivoImeiPkg = false;
        this.timeCountDownRight = true;
        this.mVPS = vps;
        this.mContext = context;
        this.mUiHandler = uiHandler;
        this.mPackageName = packageName;
        this.mPermissionName = permName;
        this.mCallingUid = uid;
        this.mVPDKey = key;
        this.mCallbacks = new RemoteCallbackList<>();
        this.isVivoImeiPkg = this.mVPS.isVivoImeiPkg(packageName);
        if (VivoPermissionManager.getInstance().isOverSeas()) {
            this.timeCountDownRight = false;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:128:0x06b8  */
    /* JADX WARN: Removed duplicated region for block: B:129:0x06ce  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void show() {
        /*
            Method dump skipped, instructions count: 1949
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.security.server.VivoPermissionDialog.show():void");
    }

    /* renamed from: com.vivo.services.security.server.VivoPermissionDialog$6, reason: invalid class name */
    static /* synthetic */ class AnonymousClass6 {
        static final /* synthetic */ int[] $SwitchMap$com$vivo$services$security$client$VivoPermissionType = new int[VivoPermissionType.values().length];

        static {
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.CUSTOM_WRITE_CLIPBOARD.ordinal()] = 1;
            } catch (NoSuchFieldError e) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.CUSTOM_READ_CLIPBOARD.ordinal()] = 2;
            } catch (NoSuchFieldError e2) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.DEVICE_VISIT_LAN.ordinal()] = 3;
            } catch (NoSuchFieldError e3) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.BLUETOOTH.ordinal()] = 4;
            } catch (NoSuchFieldError e4) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.CHANGE_WIFI_STATE.ordinal()] = 5;
            } catch (NoSuchFieldError e5) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.SEND_SMS.ordinal()] = 6;
            } catch (NoSuchFieldError e6) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.SEND_MMS.ordinal()] = 7;
            } catch (NoSuchFieldError e7) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_SMS.ordinal()] = 8;
            } catch (NoSuchFieldError e8) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_MMS.ordinal()] = 9;
            } catch (NoSuchFieldError e9) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.WRITE_SMS.ordinal()] = 10;
            } catch (NoSuchFieldError e10) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.WRITE_MMS.ordinal()] = 11;
            } catch (NoSuchFieldError e11) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.RECEIVE_SMS.ordinal()] = 12;
            } catch (NoSuchFieldError e12) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.CALL_PHONE.ordinal()] = 13;
            } catch (NoSuchFieldError e13) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_CONTACTS.ordinal()] = 14;
            } catch (NoSuchFieldError e14) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.WRITE_CONTACTS.ordinal()] = 15;
            } catch (NoSuchFieldError e15) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_CALL_LOG.ordinal()] = 16;
            } catch (NoSuchFieldError e16) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.WRITE_CALL_LOG.ordinal()] = 17;
            } catch (NoSuchFieldError e17) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.ACCESS_LOCATION.ordinal()] = 18;
            } catch (NoSuchFieldError e18) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_PHONE_STATE.ordinal()] = 19;
            } catch (NoSuchFieldError e19) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.CAMERA_IMAGE.ordinal()] = 20;
            } catch (NoSuchFieldError e20) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.CAMERA_VIDEO.ordinal()] = 21;
            } catch (NoSuchFieldError e21) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.RECORD_AUDIO.ordinal()] = 22;
            } catch (NoSuchFieldError e22) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.CHANGE_NETWORK_STATE.ordinal()] = 23;
            } catch (NoSuchFieldError e23) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.NFC.ordinal()] = 24;
            } catch (NoSuchFieldError e24) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_CALENDAR.ordinal()] = 25;
            } catch (NoSuchFieldError e25) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.WRITE_CALENDAR.ordinal()] = 26;
            } catch (NoSuchFieldError e26) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.RW_FILE.ordinal()] = 27;
            } catch (NoSuchFieldError e27) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.INSTALLED_APPS.ordinal()] = 28;
            } catch (NoSuchFieldError e28) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.GET_ACCOUNTS.ordinal()] = 29;
            } catch (NoSuchFieldError e29) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.ACCESS_COARSE_LOCATION.ordinal()] = 30;
            } catch (NoSuchFieldError e30) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.SET_WALLPAPER.ordinal()] = 31;
            } catch (NoSuchFieldError e31) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_MEDIA_IMAGES.ordinal()] = 32;
            } catch (NoSuchFieldError e32) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_MEDIA_VIDEO.ordinal()] = 33;
            } catch (NoSuchFieldError e33) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.ACTIVITY_RECOGNITION.ordinal()] = 34;
            } catch (NoSuchFieldError e34) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.CUSTOM_BODY_SENSOR.ordinal()] = 35;
            } catch (NoSuchFieldError e35) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_MEDIA_AUDIO.ordinal()] = 36;
            } catch (NoSuchFieldError e36) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.POST_NOTIFICATIONS.ordinal()] = 37;
            } catch (NoSuchFieldError e37) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.NEARBY_DEVICES.ordinal()] = 38;
            } catch (NoSuchFieldError e38) {
            }
        }
    }

    private void setWindow(AlertDialog alertDialog, String packageName) {
        Window window = alertDialog.getWindow();
        WindowManager.LayoutParams params = window.getAttributes();
        window.setType(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
        params.privateFlags |= 17;
        params.type = VivoRecordThreadExpAnchor.VIVO_AUDIO_MM_EVENTTYPE;
        alertDialog.setCancelable(false);
        window.setFlags(32, 32);
        window.setFlags(262144, 262144);
    }

    private boolean needRemeber(VivoPermissionType vpt) {
        switch (AnonymousClass6.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vpt.ordinal()]) {
            case 4:
                return false;
            case 5:
                return false;
            default:
                return true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getNegativeButtonText(long timeLeft) {
        StringBuffer sb = new StringBuffer();
        if (this.timeCountDownRight) {
            if (needRemeber(this.mVpt) || this.mVpt == VivoPermissionType.BLUETOOTH || this.mVpt == VivoPermissionType.CHANGE_WIFI_STATE) {
                sb.append(this.mContext.getString(51249575));
            } else {
                sb.append(this.mContext.getString(51249576));
            }
            sb.append(this.mContext.getString(51249619)).append(timeLeft).append(this.mContext.getString(51249666)).append(this.mContext.getString(51249665));
        } else {
            sb.append(this.mContext.getString(51249619)).append(timeLeft).append(this.mContext.getString(51249666)).append(this.mContext.getString(51249665));
            if (needRemeber(this.mVpt) || this.mVpt == VivoPermissionType.BLUETOOTH || this.mVpt == VivoPermissionType.CHANGE_WIFI_STATE) {
                sb.append(this.mContext.getString(51249575));
            } else {
                sb.append(this.mContext.getString(51249576));
            }
        }
        return sb.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getNegativeDeniedButtonText(long timeLeft) {
        StringBuffer sb = new StringBuffer();
        if (this.timeCountDownRight) {
            if (needRemeber(this.mVpt)) {
                sb.append(this.mContext.getString(51250178));
            } else {
                sb.append(this.mContext.getString(51249576));
            }
            sb.append(this.mContext.getString(51249619)).append(timeLeft).append(this.mContext.getString(51249666)).append(this.mContext.getString(51249665));
        } else {
            sb.append(this.mContext.getString(51249619)).append(timeLeft).append(this.mContext.getString(51249666)).append(this.mContext.getString(51249665));
            if (needRemeber(this.mVpt)) {
                sb.append(this.mContext.getString(51250178));
            } else {
                sb.append(this.mContext.getString(51249576));
            }
        }
        return sb.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getNegativeButtonTextOneTime(long timeLeft) {
        StringBuffer sb = new StringBuffer();
        if (this.timeCountDownRight) {
            sb.append(this.mContext.getString(51250320));
            sb.append(this.mContext.getString(51249619)).append(timeLeft).append(this.mContext.getString(51249666)).append(this.mContext.getString(51249665));
        } else {
            sb.append(this.mContext.getString(51249619)).append(timeLeft).append(this.mContext.getString(51249666)).append(this.mContext.getString(51249665));
            sb.append(this.mContext.getString(51250320));
        }
        return sb.toString();
    }

    private String getAppName(String packageName) {
        try {
            PackageInfo pi = this.mContext.getPackageManager().getPackageInfoAsUser(packageName, 64, UserHandle.getUserId(this.mCallingUid));
            String label = pi.applicationInfo.loadLabel(this.mContext.getPackageManager()).toString();
            if (UserHandle.getUserId(this.mCallingUid) == 999) {
                return this.mContext.getPackageManager().getUserBadgedLabel(label, UserHandle.getUserHandleForUid(this.mCallingUid)).toString();
            }
            return label;
        } catch (PackageManager.NameNotFoundException e) {
            VivoPermissionService.printfError("Can't get calling app package info");
            e.printStackTrace();
            return packageName;
        }
    }

    private String getPermissionString(VivoPermissionType vpt) {
        String result = vpt.toString();
        int stringId = -1;
        switch (AnonymousClass6.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vpt.ordinal()]) {
            case 1:
                stringId = 51249700;
                break;
            case 2:
                stringId = 51249648;
                break;
            case 4:
                stringId = 51249626;
                break;
            case 5:
                stringId = 51249629;
                break;
            case 6:
            case 7:
            case 8:
            case 9:
            case 10:
            case 11:
            case 12:
                stringId = 51249668;
                break;
            case 13:
                stringId = 51249644;
                break;
            case 14:
            case 15:
                stringId = 51249695;
                break;
            case 16:
            case 17:
                stringId = 51249693;
                break;
            case 18:
                stringId = 51249650;
                break;
            case 19:
                stringId = 51249652;
                break;
            case 20:
                stringId = 51249694;
                break;
            case 21:
                stringId = 51249694;
                break;
            case 22:
                stringId = 51249696;
                break;
            case 23:
                stringId = 51249627;
                break;
            case 24:
                stringId = 51249628;
                break;
            case 25:
            case 26:
                stringId = 51249692;
                break;
            case 27:
                stringId = 51249655;
                break;
            case 28:
                stringId = 51250338;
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
        if (stringId == 51249654 || stringId == 51249704 || stringId == 51249668) {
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

    public void dismiss() {
        VivoPermissionService.printfInfo("dismissing VivoPermissionDialog...");
        cancelConfirmTimer();
        switch (AnonymousClass6.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[this.mVpt.ordinal()]) {
            case 1:
            case 2:
            case 3:
                setPermissionResultSync(6);
                break;
            case 28:
                if (this.mVpi.getIsFirst(this.mVpt.getVPTypeId())) {
                    this.mVpi.setIsFirst(false, this.mVpt.getVPTypeId());
                    setPermissionResultSync(3);
                    break;
                } else {
                    setPermissionResultSync(2);
                    break;
                }
            default:
                this.isDialogChecked = true;
                if (this.mVpi.getIsFirst(this.mVpt.getVPTypeId())) {
                    this.mVpi.setIsFirst(false, this.mVpt.getVPTypeId());
                    setPermissionResultSync(3);
                    break;
                } else {
                    setPermissionResultSync(2);
                    break;
                }
        }
        synchronized (mLock) {
            if (this.mAlertDialog != null) {
                this.mAlertDialog.dismiss();
                this.mAlertDialog = null;
            }
        }
    }

    private final class ConfirmDialogListener implements DialogInterface.OnClickListener, CompoundButton.OnCheckedChangeListener, View.OnClickListener {
        ConfirmDialogListener() {
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialog, int which) {
            VivoPermissionDialog.this.cancelConfirmTimer();
            VivoPermissionDialog.this.isDialogChecked = true;
            if (which == -1) {
                VivoPermissionDialog.this.mRememberChoice = true;
                VivoPermissionDialog.this.setPermissionResultSync(1);
            } else if (which == -2) {
                VivoPermissionDialog.this.setPermissionResultSync(2);
            } else if (which == -3) {
                VivoPermissionDialog.this.mRememberChoice = true;
                VivoPermissionDialog.this.setPermissionResultSync(5);
            }
        }

        @Override // android.widget.CompoundButton.OnCheckedChangeListener
        public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
            VivoPermissionDialog.this.mRememberChoice = isChecked;
        }

        @Override // android.view.View.OnClickListener
        public void onClick(View view) {
            VivoPermissionDialog.this.cancelConfirmTimer();
            VivoPermissionDialog.this.isDialogChecked = true;
            switch (view.getId()) {
                case 51183631:
                    VivoPermissionDialog.this.mRememberChoice = true;
                    VivoPermissionDialog.this.setPermissionResultSync(1);
                    break;
                case 51183632:
                    VivoPermissionDialog.this.mRememberChoice = true;
                    if (VivoPermissionDialog.this.isClipboard(VivoPermissionDialog.this.mVpt)) {
                        VivoPermissionDialog.this.setPermissionResultSync(1);
                        break;
                    } else {
                        VivoPermissionDialog.this.setPermissionResultSync(5);
                        break;
                    }
                case 51183767:
                    VivoPermissionDialog.this.mRememberChoice = true;
                    VivoPermissionDialog.this.setPermissionResultSync(2);
                    break;
                case 51183918:
                    VivoPermissionDialog.this.mRememberChoice = true;
                    VivoPermissionDialog.this.setPermissionResultSync(6);
                    break;
                case 51184162:
                    VivoPermissionDialog.this.mRememberChoice = true;
                    VivoPermissionDialog.this.mVpi.setIsFirst(false, VivoPermissionDialog.this.mVpt.getVPTypeId());
                    VivoPermissionDialog.this.setPermissionResultSync(3);
                    break;
            }
        }
    }

    public boolean isPermissionConfirmed() {
        return this.mPermissionResult != 0;
    }

    public boolean isRememberChoice() {
        return this.mRememberChoice;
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
            this.endTime = System.currentTimeMillis();
            this.duration = this.endTime - this.startTime;
            final Timer removeVPDTimer = new Timer();
            this.mPermissionResult = result;
            int vpTypeId = this.mVpt.getVPTypeId();
            boolean z = true;
            if (this.mVpt == VivoPermissionType.READ_PHONE_STATE && this.isDialogChecked && this.isVivoImeiPkg) {
                if (result == 1) {
                    if (this.mVPS.needShowImeiTipsDialogOne(this.mVpi, vpTypeId)) {
                        VCD_VC_1(this.mPackageName, "0", (this.mVpi.getTipsDialogOneMode(vpTypeId) + 1) + "");
                    } else if (this.mVPS.needShowImeiTipsDialogTwo(this.mVpi, vpTypeId)) {
                        VCD_VC_1(this.mPackageName, "0", (this.mVpi.getTipsDialogOneMode(vpTypeId) + this.mVpi.getTipsDialogTwoMode(vpTypeId) + 1) + "");
                    }
                } else if (this.mVPS.needShowImeiTipsDialogOne(this.mVpi, vpTypeId)) {
                    int count = this.mVpi.getTipsDialogOneMode(vpTypeId) + 1;
                    this.mVpi.setTipsDialogOneMode(vpTypeId, count);
                    VCD_VC_1(this.mPackageName, "1", count + "");
                    this.mVPS.setAppPermissionExt(this.mVpi);
                } else if (this.mVPS.needShowImeiTipsDialogTwo(this.mVpi, vpTypeId)) {
                    int count2 = this.mVpi.getTipsDialogOneMode(vpTypeId) + this.mVpi.getTipsDialogTwoMode(vpTypeId) + 1;
                    if (this.mRememberChoice) {
                        this.mVpi.setTipsDialogTwoMode(vpTypeId, this.mVpi.getTipsDialogTwoMode(vpTypeId) + 1);
                        VCD_VC_1(this.mPackageName, "2", count2 + "");
                    } else {
                        VCD_VC_1(this.mPackageName, "1", count2 + "");
                    }
                }
            }
            if (this.mRememberChoice && this.isDialogChecked) {
                this.mVPS.setAppPermission(this.mPackageName, vpTypeId, result, this.mCallingUid, needRemeber(this.mVpt));
            }
            if (this.mVpt == VivoPermissionType.SET_WALLPAPER && this.isDialogChecked) {
                if (!this.mRememberChoice && result == 2) {
                    VCD_VC_2(this.mPackageName, 3);
                } else {
                    VCD_VC_2(this.mPackageName, result);
                }
            }
            if (this.mVpt == VivoPermissionType.CUSTOM_READ_CLIPBOARD) {
                switch (result) {
                    case 1:
                        VCD_VC_3(this.mPackageName, "1", "1", this.duration + "");
                        break;
                    case 2:
                        VCD_VC_3(this.mPackageName, "1", "7", this.duration + "");
                        break;
                    case 3:
                        VCD_VC_3(this.mPackageName, "1", InputExceptionReport.LEVEL_VERY_LOW, this.duration + "");
                        break;
                    case 5:
                        VCD_VC_3(this.mPackageName, "1", "3", this.duration + "");
                        break;
                    case 6:
                        VCD_VC_3(this.mPackageName, "1", "4", this.duration + "");
                        break;
                }
            } else if (this.mVpt == VivoPermissionType.CUSTOM_WRITE_CLIPBOARD) {
                switch (result) {
                    case 1:
                        VCD_VC_3(this.mPackageName, "2", "1", this.duration + "");
                        break;
                    case 2:
                        VCD_VC_3(this.mPackageName, "2", "7", this.duration + "");
                        break;
                    case 3:
                        VCD_VC_3(this.mPackageName, "2", InputExceptionReport.LEVEL_VERY_LOW, this.duration + "");
                        break;
                    case 5:
                        VCD_VC_3(this.mPackageName, "2", "3", this.duration + "");
                        break;
                    case 6:
                        VCD_VC_3(this.mPackageName, "2", "4", this.duration + "");
                        break;
                }
            } else if (this.mVpt == VivoPermissionType.DEVICE_VISIT_LAN) {
                switch (result) {
                    case 1:
                        VCD_VC_3(this.mPackageName, "3", "1", this.duration + "");
                        break;
                    case 2:
                        VCD_VC_3(this.mPackageName, "3", "7", this.duration + "");
                        break;
                    case 3:
                        VCD_VC_3(this.mPackageName, "3", InputExceptionReport.LEVEL_VERY_LOW, this.duration + "");
                        break;
                    case 5:
                        VCD_VC_3(this.mPackageName, "3", "3", this.duration + "");
                        break;
                    case 6:
                        VCD_VC_3(this.mPackageName, "3", "4", this.duration + "");
                        break;
                }
            }
            if (result != 1) {
                z = false;
            }
            notifyCallbacks(z);
            removeVPDTimer.schedule(new TimerTask() { // from class: com.vivo.services.security.server.VivoPermissionDialog.5
                @Override // java.util.TimerTask, java.lang.Runnable
                public void run() {
                    VivoPermissionDialog.this.mVPS.removeVPD(VivoPermissionDialog.this.mVPDKey);
                    removeVPDTimer.cancel();
                }
            }, 500L);
            notifyAll();
            synchronized (mLock) {
                if (this.mAlertDialog != null) {
                    this.mAlertDialog.dismiss();
                    this.mAlertDialog = null;
                }
            }
        }
    }

    private void startConfirmTimer(long timeout, long period, Button button) {
        if (this.mConfirmTimer == null) {
            this.mConfirmTimer = new Timer();
        }
        this.mConfirmTimer.schedule(new ConfirmTimerTask(timeout, period, button), period, period);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cancelConfirmTimer() {
        if (this.mConfirmTimer != null) {
            this.mConfirmTimer.cancel();
            this.mConfirmTimer = null;
        }
    }

    private final class ConfirmTimerTask extends TimerTask {
        private Button mButton;
        private long mPeriod;
        private long mTimeLeft;

        ConfirmTimerTask(long timeout, long period, Button button) {
            this.mTimeLeft = 0L;
            this.mPeriod = 0L;
            this.mTimeLeft = timeout;
            this.mPeriod = period;
            this.mButton = button;
        }

        private boolean needDismiss() {
            boolean superSaverOn = SystemProperties.getBoolean("sys.super_power_save", false);
            return superSaverOn || VivoPermissionDialog.this.mVPS.isKeyguardLocked();
        }

        @Override // java.util.TimerTask, java.lang.Runnable
        public void run() {
            this.mTimeLeft -= this.mPeriod;
            if (this.mTimeLeft <= 0 || needDismiss()) {
                switch (AnonymousClass6.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionDialog.this.mVpt.ordinal()]) {
                    case 1:
                    case 2:
                    case 3:
                    case 28:
                        VivoPermissionDialog.this.mRememberChoice = true;
                        VivoPermissionDialog.this.isDialogChecked = true;
                        break;
                }
                VivoPermissionDialog.this.dismiss();
                return;
            }
            updateDialog();
        }

        private void updateDialog() {
            VivoPermissionDialog.this.mUiHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionDialog.ConfirmTimerTask.1
                @Override // java.lang.Runnable
                public void run() {
                    VivoPermissionService.printfInfo("mTimeLeft=" + ConfirmTimerTask.this.mTimeLeft);
                    if (ConfirmTimerTask.this.mButton != null) {
                        if (VivoPermissionDialog.this.isClipboard(VivoPermissionDialog.this.mVpt) || VivoPermissionDialog.this.mVpt == VivoPermissionType.DEVICE_VISIT_LAN) {
                            ConfirmTimerTask.this.mButton.setText(VivoPermissionDialog.this.getNegativeButtonTextOneTime(ConfirmTimerTask.this.mTimeLeft / ConfirmTimerTask.this.mPeriod));
                            return;
                        }
                        if (VivoPermissionDialog.this.mVpt == VivoPermissionType.BLUETOOTH || VivoPermissionDialog.this.mVpt == VivoPermissionType.CHANGE_WIFI_STATE) {
                            ConfirmTimerTask.this.mButton.setText(VivoPermissionDialog.this.getNegativeButtonText(ConfirmTimerTask.this.mTimeLeft / ConfirmTimerTask.this.mPeriod));
                        } else if (!VivoPermissionDialog.this.mVpi.getIsFirst(VivoPermissionDialog.this.mVpt.getVPTypeId())) {
                            ConfirmTimerTask.this.mButton.setText(VivoPermissionDialog.this.getNegativeDeniedButtonText(ConfirmTimerTask.this.mTimeLeft / ConfirmTimerTask.this.mPeriod));
                        } else {
                            ConfirmTimerTask.this.mButton.setText(VivoPermissionDialog.this.getNegativeButtonText(ConfirmTimerTask.this.mTimeLeft / ConfirmTimerTask.this.mPeriod));
                        }
                    }
                }
            });
        }
    }

    private void VCD_VC_1(String pkg, String mode, String type) {
        try {
            VivoCollectData mVCD = VivoCollectData.getInstance(this.mContext);
            long curTime = System.currentTimeMillis();
            HashMap<String, String> params = new HashMap<>();
            params.put("pkg", pkg);
            params.put("mode", mode);
            params.put("type", type);
            if (mVCD != null && mVCD.getControlInfo("243")) {
                mVCD.writeData("243", "2433", curTime, curTime, 0L, 1, params);
            }
            EventTransfer mVcode = EventTransfer.getInstance();
            if (mVcode != null) {
                mVcode.singleEvent("243", "2433", curTime, 1L, params);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void VCD_VC_2(String pkg, int type) {
        try {
            VivoCollectData mVCD = VivoCollectData.getInstance(this.mContext);
            long curTime = System.currentTimeMillis();
            HashMap<String, String> params = new HashMap<>();
            params.put("app", pkg);
            params.put("choose", type + "");
            if (mVCD != null && mVCD.getControlInfo("243")) {
                mVCD.writeData("243", "24331", curTime, curTime, 0L, 1, params);
            }
            EventTransfer mVcode = EventTransfer.getInstance();
            if (mVcode != null) {
                mVcode.singleEvent("243", "24331", curTime, 1L, params);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void VCD_VC_3(String pkg, String pname, String pstate, String duration) {
        try {
            long curTime = System.currentTimeMillis();
            HashMap<String, String> params = new HashMap<>();
            params.put("p_n", pkg);
            params.put("user_id", Integer.toString(UserHandle.getUserId(this.mCallingUid)));
            params.put("permission_name", pname);
            params.put("permission_state", pstate);
            params.put("empermission_duration", duration);
            EventTransfer mVcode = EventTransfer.getInstance();
            if (mVcode != null) {
                mVcode.singleEvent("F691", "F691|10001", curTime, 0L, params);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:11:0x001e  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private static boolean onlyForgroundPerm(java.lang.String r3) {
        /*
            int r0 = r3.hashCode()
            r1 = 0
            r2 = 1
            switch(r0) {
                case 463403621: goto L14;
                case 1831139720: goto La;
                default: goto L9;
            }
        L9:
            goto L1e
        La:
            java.lang.String r0 = "android.permission.RECORD_AUDIO"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = r2
            goto L1f
        L14:
            java.lang.String r0 = "android.permission.CAMERA"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = r1
            goto L1f
        L1e:
            r0 = -1
        L1f:
            switch(r0) {
                case 0: goto L23;
                case 1: goto L23;
                default: goto L22;
            }
        L22:
            return r1
        L23:
            return r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.security.server.VivoPermissionDialog.onlyForgroundPerm(java.lang.String):boolean");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isClipboard(VivoPermissionType vpt) {
        switch (AnonymousClass6.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vpt.ordinal()]) {
            case 1:
                return true;
            case 2:
                return true;
            default:
                return false;
        }
    }

    public Bitmap getBitmap() throws PackageManager.NameNotFoundException {
        ApplicationInfo applicationInfo;
        Drawable icon = null;
        IconRedrawManger iconRedrawManger = IconRedrawManger.getInstance(this.mContext);
        try {
            applicationInfo = this.mPackageManager.getApplicationInfo(this.mPackageName, 0);
            icon = applicationInfo.loadIcon(this.mPackageManager);
        } catch (PackageManager.NameNotFoundException e) {
            applicationInfo = null;
        }
        if (applicationInfo != null) {
            boolean isNightMode = isNightMode(this.mContext);
            if (UserHandle.getUserId(this.mCallingUid) == 999) {
                Bitmap bitmap = iconRedrawManger.createDoubleAppBitmap(this.mContext, icon, applicationInfo.packageName, (String) null, !isNightMode);
                return bitmap;
            }
            Bitmap bitmap2 = iconRedrawManger.createIconBitmap(this.mContext, icon, applicationInfo.packageName, (String) null, !isNightMode);
            return bitmap2;
        }
        Drawable defaultIcon = this.mPackageManager.getDefaultActivityIcon();
        ImageUtil imageUtil = ImageUtil.getInstance(this.mContext);
        return imageUtil.createRedrawIconBitmap(defaultIcon);
    }

    public static boolean isNightMode(Context context) {
        return 1 == Settings.System.getInt(context.getContentResolver(), VivoLcmDcManager.VIVO_DARK_COLOR, -2);
    }

    private boolean isCamera(VivoPermissionType vpt) {
        switch (AnonymousClass6.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vpt.ordinal()]) {
            case 20:
                return true;
            case 21:
                return true;
            default:
                return false;
        }
    }

    private boolean verifyDefaultFont() throws ErrnoException {
        String path = "";
        if (!sOverseas) {
            try {
                path = Os.readlink(FONT_PATH);
                VivoPermissionService.printfQuatitiesLog("Font Path: " + path);
            } catch (ErrnoException e) {
                e.printStackTrace();
            }
            return path.contains(DEFAULT_FONT);
        }
        return false;
    }

    private Typeface setHanYiTypeface(int wght, int wdth, boolean needChange2, boolean needChangeWeight2) {
        if (FtBuild.getRomVersion() >= 14.0f) {
            if (verifyDefaultFont()) {
                return getVivoTypeface(wght, VivoMultiWindowConfig.KEY_DEFAULT);
            }
            if (Settings.Global.getInt(this.mContext.getContentResolver(), "cur_old_def_font_type", 0) == 1) {
                return getVivoTypeface(wght, "vivoqihei");
            }
            return Typeface.DEFAULT;
        }
        if (needChange2) {
            if (verifyDefaultFont()) {
                if (needChangeWeight2) {
                    int fontWeight = SystemProperties.getInt("persist.system.vivo.fontsize", DEFAULT_WEIGHT);
                    sMultiple = (fontWeight * 1.0f) / DEFAULT_WEIGHT;
                    wght = (int) (wght * sMultiple);
                }
                return setHanYiTypeface(wght, wdth);
            }
            return Typeface.DEFAULT;
        }
        return setHanYiTypeface(wght, wdth);
    }

    private Typeface setHanYiTypeface(int wght, int wdth) {
        if (wght == 0 && wdth == 0) {
            return setHanYiTypeface("");
        }
        if (wdth == 0) {
            return setHanYiTypeface("'wght' " + (wght * 10));
        }
        return wght == 0 ? setHanYiTypeface("'wght' " + (wdth * 100)) : setHanYiTypeface("'wght' " + (wght * 10) + ",'wdth' " + (wdth * 100));
    }

    private Typeface setHanYiTypeface(String fontVariationSettings) {
        if (fontVariationSettings.isEmpty()) {
            return setTypeface(HAN_YI_Hei_TTF, "");
        }
        return setTypeface(HAN_YI_TTF, fontVariationSettings);
    }

    private Typeface setTypeface(String path, String fontVariationSettings) {
        Typeface typeface;
        String key = path + fontVariationSettings;
        if (mTypefacesCache.containsKey(key)) {
            return mTypefacesCache.get(key);
        }
        try {
            if (!fontVariationSettings.isEmpty()) {
                typeface = new Typeface.Builder(path).setFontVariationSettings(fontVariationSettings).build();
            } else {
                typeface = new Typeface.Builder(path).build();
            }
            mTypefacesCache.put(key, typeface);
            return typeface;
        } catch (Exception e) {
            VivoPermissionService.printfError("getTypeface exception: " + e.getMessage());
            return null;
        }
    }

    private Typeface getVivoTypeface(int wght, String type) throws IllegalAccessException, ClassNotFoundException, IllegalArgumentException, InvocationTargetException {
        Method method;
        String key = type + wght;
        if (this.mVivoTypefaces.containsKey(key)) {
            VivoPermissionService.printfQuatitiesLog("mVivoTypefaces containsKey key:" + key + ", mVivoTypefaces size:" + this.mVivoTypefaces.size());
            return this.mVivoTypefaces.get(key);
        }
        try {
            Class cls = Class.forName("android.graphics.Typeface");
            if (cls != null && (method = cls.getDeclaredMethod("getVivoTypeface", Integer.TYPE)) != null) {
                method.setAccessible(true);
                Object obj = method.invoke(cls, Integer.valueOf(wght));
                if (obj instanceof Typeface) {
                    Typeface typeface = (Typeface) obj;
                    this.mVivoTypefaces.put(key, typeface);
                    return typeface;
                }
            }
        } catch (Exception e) {
            VivoPermissionService.printfError("getVivoTypeface error :" + e.getMessage());
        }
        return Typeface.DEFAULT;
    }

    private float[] getSysLevel() {
        if (sSysFontLevel != null) {
            return sSysFontLevel;
        }
        try {
            String fontSizeLevelStr = SystemProperties.get("persist.vivo.font_size_level");
            if (fontSizeLevelStr != null) {
                String[] fontSizeLevel = fontSizeLevelStr.split(";");
                sSysFontLevel = new float[fontSizeLevel.length];
                for (int i = 0; i < fontSizeLevel.length; i++) {
                    sSysFontLevel[i] = Float.parseFloat(fontSizeLevel[i]);
                }
                return sSysFontLevel;
            }
        } catch (Exception e) {
            VivoPermissionService.printfError("getSysLevel error=" + e.getMessage());
            e.printStackTrace();
        }
        sSysFontLevel = new float[]{0.8f, 0.9f, 1.0f, 1.12f, 1.25f, 1.54f, 1.88f};
        return sSysFontLevel;
    }

    private int getCurFontLevel(Context context) {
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

    private int getDrawableId(VivoPermissionType vivoPermissionType) {
        switch (AnonymousClass6.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vivoPermissionType.ordinal()]) {
            case 1:
            case 2:
                return 50465894;
            case 3:
                return 50465900;
            case 4:
            case 5:
            case 21:
            case 23:
            case 24:
            default:
                return 50465910;
            case 6:
            case 7:
            case 8:
            case 9:
            case 10:
            case 11:
            case 12:
                return 50465908;
            case 13:
                return 50465907;
            case 14:
            case 15:
            case 29:
                return 50465895;
            case 16:
            case 17:
                return 50465890;
            case 18:
            case 30:
                return 50465901;
            case 19:
                return 50465897;
            case 20:
                return 50465892;
            case 22:
                return 50465903;
            case 25:
            case 26:
                return 50465893;
            case 27:
                return 50465909;
            case 28:
                return 50465885;
            case 31:
            case 32:
            case 33:
                return 50465911;
            case 34:
                return 50465888;
            case 35:
                return 50465889;
            case 36:
                return 50465904;
            case 37:
                return 50465906;
            case 38:
                return 50465887;
        }
    }

    private boolean showSubtitle(VivoPermissionType vpt) {
        switch (AnonymousClass6.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vpt.ordinal()]) {
            case 6:
            case 7:
            case 8:
            case 9:
            case 10:
            case 11:
            case 12:
            case 14:
            case 15:
            case 16:
            case 17:
            case 25:
            case 26:
                return true;
            case 13:
            case 18:
            case 19:
            case 20:
            case 21:
            case 22:
            case 23:
            case 24:
            default:
                return false;
        }
    }

    private String getSubtitle(VivoPermissionType vpt) {
        int stringId = -1;
        switch (AnonymousClass6.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vpt.ordinal()]) {
            case 6:
                stringId = 51249638;
                break;
            case 7:
                stringId = 51249637;
                break;
            case 8:
            case 9:
                stringId = 51249635;
                break;
            case 10:
                stringId = 51249643;
                break;
            case 11:
                stringId = 51249642;
                break;
            case 12:
                stringId = 51249636;
                break;
            case 14:
                stringId = 51249634;
                break;
            case 15:
                stringId = 51249641;
                break;
            case 16:
                stringId = 51249633;
                break;
            case 17:
                stringId = 51249640;
                break;
            case 25:
                stringId = 51249632;
                break;
            case 26:
                stringId = 51249639;
                break;
        }
        if (stringId == -1) {
            return "";
        }
        String result = this.mContext.getString(stringId);
        return result;
    }
}
