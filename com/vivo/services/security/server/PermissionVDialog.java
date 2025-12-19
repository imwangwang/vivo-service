package com.vivo.services.security.server;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import com.android.server.display.brightness.dc.VivoLcmDcManager;
import com.android.server.wm.VivoDragDropReport;
import com.vivo.content.IconRedrawManger;
import com.vivo.content.ImageUtil;
import com.vivo.framework.security.VivoPermissionManager;
import com.vivo.frameworkui.vigourdialog.VivoDialogCallbackDefault;
import com.vivo.frameworkui.vigourdialog.VivoDialogHelper;
import com.vivo.services.security.client.IVivoPermissionCallback;
import com.vivo.services.security.client.VivoPermissionInfo;
import com.vivo.services.security.client.VivoPermissionType;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.HashMap;
import java.util.Timer;
import java.util.TimerTask;

/* loaded from: classes.dex */
public final class PermissionVDialog {
    public static final long CONFIRM_DELAY = 500;
    public static final long CONFIRM_PERIOD = 1000;
    public static final long CONFIRM_TIMEOUT = 10000;
    public static final int CONFIRM_TIMEOUT_CAMERA = 20000;
    private static final String DIALOG_PARAMS_BUTTONTEXT_NEG = "dialog_params_buttontext_neg";
    private static final String DIALOG_PARAMS_BUTTONTEXT_NEU = "dialog_params_buttontext_neu";
    private static final String DIALOG_PARAMS_BUTTONTEXT_POS = "dialog_params_buttontext_pos";
    private static final String DIALOG_PARAMS_CANCELED_TOUCH_OUTSIDE = "dialog_params_canceled_touch_outside";
    private static final String DIALOG_PARAMS_DRAWABLE_ID = "dialog_params_drawable_id";
    private static final String DIALOG_PARAMS_ICON_BITMAP = "dialog_params_icon_bitmap";
    private static final String DIALOG_PARAMS_SUB_TITLE = "dialog_params_sub_title";
    private static final String DIALOG_PARAMS_TITLE = "dialog_params_title";
    private static final String DIALOG_PARAMS_WIFI_BLUETOOTH = "dialog_params_wifi_bluetooth";
    private static final int DIALOG_TYPE_SPECIFIC = 10000;
    public static final String PROP_SUPER_SAVER = "sys.super_power_save";
    private RemoteCallbackList<IVivoPermissionCallback> mCallbacks;
    private int mCallingUid;
    private Context mContext;
    private String mPVDKey;
    private PackageManager mPackageManager;
    private String mPackageName;
    private String mPermissionName;
    private Handler mUiHandler;
    private VivoPermissionService mVPS;
    private VivoDialogHelper mVivoDialogHelper;
    private Timer mConfirmTimer = null;
    private int mPermissionResult = 0;
    private boolean mRememberChoice = false;
    private boolean isDialogChecked = false;
    private VivoPermissionInfo mVpi = null;
    private VivoPermissionType mVpt = null;
    private long startTime = 0;
    private long endTime = 0;
    private long duration = 0;
    private VivoDialogCallbackDefault mVivoDialogCallbackDefault = new VivoDialogCallbackDefault() { // from class: com.vivo.services.security.server.PermissionVDialog.1
        public void onPositiveButtonClicked() {
            VivoPermissionService.printfDebug("onPositiveButtonClicked, mPermissionName: " + PermissionVDialog.this.mPermissionName);
            PermissionVDialog.this.cancelConfirmTimer();
            PermissionVDialog.this.isDialogChecked = true;
            PermissionVDialog.this.mRememberChoice = true;
            PermissionVDialog.this.setPermissionResultSync(1);
        }

        public void onNeutralButtonClicked() {
            VivoPermissionService.printfDebug("onNeutralButtonClicked");
            PermissionVDialog.this.cancelConfirmTimer();
            PermissionVDialog.this.isDialogChecked = true;
            PermissionVDialog.this.mRememberChoice = true;
            if (PermissionVDialog.this.isClipboard(PermissionVDialog.this.mVpt) || PermissionVDialog.this.mVpt == VivoPermissionType.DEVICE_VISIT_LAN) {
                PermissionVDialog.this.setPermissionResultSync(6);
            } else {
                PermissionVDialog.this.setPermissionResultSync(5);
            }
        }

        public void onNegativeButtonClicked() {
            VivoPermissionService.printfDebug("onNegativeButtonClicked");
            PermissionVDialog.this.cancelConfirmTimer();
            PermissionVDialog.this.isDialogChecked = true;
            PermissionVDialog.this.mRememberChoice = true;
            if (PermissionVDialog.this.mVpi.getIsFirst(PermissionVDialog.this.mVpt.getVPTypeId()) || PermissionVDialog.this.BluetoothAndWifi(PermissionVDialog.this.mVpt)) {
                PermissionVDialog.this.mVpi.setIsFirst(false, PermissionVDialog.this.mVpt.getVPTypeId());
                PermissionVDialog.this.setPermissionResultSync(3);
            } else {
                PermissionVDialog.this.setPermissionResultSync(2);
            }
        }

        public void onShow() {
            VivoPermissionService.printfDebug("onShow");
            if (PermissionVDialog.this.isCamera(PermissionVDialog.this.mVpt)) {
                PermissionVDialog.this.startConfirmTimer(20000L, 1000L);
            } else {
                PermissionVDialog.this.startConfirmTimer(10000L, 1000L);
            }
        }

        public void onCancel() {
            VivoPermissionService.printfDebug("onCancel");
            PermissionVDialog.this.isDialogChecked = true;
            PermissionVDialog.this.mRememberChoice = true;
            PermissionVDialog.this.cancelConfirmTimer();
            switch (AnonymousClass4.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[PermissionVDialog.this.mVpt.ordinal()]) {
                case 1:
                case 2:
                case 3:
                    if (PermissionVDialog.this.mVpi.getPermissionResult(PermissionVDialog.this.mVpt.getVPTypeId()) == 6) {
                        PermissionVDialog.this.setPermissionResultSync(6);
                        break;
                    } else if (PermissionVDialog.this.mVpi.getPermissionResult(PermissionVDialog.this.mVpt.getVPTypeId()) == 3) {
                        PermissionVDialog.this.setPermissionResultSync(3);
                        break;
                    }
                    break;
                default:
                    PermissionVDialog.this.setPermissionResultSync(3);
                    break;
            }
        }
    };

    /* renamed from: com.vivo.services.security.server.PermissionVDialog$4, reason: invalid class name */
    static /* synthetic */ class AnonymousClass4 {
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
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.SET_WALLPAPER.ordinal()] = 29;
            } catch (NoSuchFieldError e29) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.NEARBY_DEVICES.ordinal()] = 30;
            } catch (NoSuchFieldError e30) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.GET_ACCOUNTS.ordinal()] = 31;
            } catch (NoSuchFieldError e31) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.ACCESS_COARSE_LOCATION.ordinal()] = 32;
            } catch (NoSuchFieldError e32) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_MEDIA_IMAGES.ordinal()] = 33;
            } catch (NoSuchFieldError e33) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_MEDIA_VIDEO.ordinal()] = 34;
            } catch (NoSuchFieldError e34) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.ACTIVITY_RECOGNITION.ordinal()] = 35;
            } catch (NoSuchFieldError e35) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.CUSTOM_BODY_SENSOR.ordinal()] = 36;
            } catch (NoSuchFieldError e36) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.READ_MEDIA_AUDIO.ordinal()] = 37;
            } catch (NoSuchFieldError e37) {
            }
            try {
                $SwitchMap$com$vivo$services$security$client$VivoPermissionType[VivoPermissionType.POST_NOTIFICATIONS.ordinal()] = 38;
            } catch (NoSuchFieldError e38) {
            }
        }
    }

    public PermissionVDialog(VivoPermissionService vps, Context context, Handler uiHandler, String packageName, String permName, int uid, String key) {
        this.mVPS = null;
        this.mContext = null;
        this.mUiHandler = null;
        this.mCallingUid = 0;
        this.mPVDKey = null;
        this.mPackageName = null;
        this.mPermissionName = null;
        this.mCallbacks = null;
        this.mPackageManager = null;
        this.mVivoDialogHelper = null;
        this.mVPS = vps;
        this.mContext = context;
        this.mUiHandler = uiHandler;
        this.mPackageName = packageName;
        this.mPermissionName = permName;
        this.mCallingUid = uid;
        this.mPVDKey = key;
        this.mCallbacks = new RemoteCallbackList<>();
        this.mVivoDialogHelper = new VivoDialogHelper();
        this.mPackageManager = this.mContext.getPackageManager();
    }

    public void show() {
        String packageName = this.mPackageName;
        String permName = this.mPermissionName;
        this.mVpt = VivoPermissionType.getVPType(permName);
        this.mVpt.getVPGroup();
        this.mVpi = this.mVPS.getAppPermission(packageName, this.mCallingUid);
        if (this.mVpi == null || this.mVivoDialogHelper == null) {
            VivoPermissionService.printfDebug("Vivo Dialog Helper is null or mVpi is null");
            this.mPermissionResult = 1;
        } else {
            Bundle baseDialogBundle = initBaseDialogBundle();
            this.mVivoDialogHelper.showSpecificDialog(this.mContext, 10000, baseDialogBundle, this.mVivoDialogCallbackDefault);
        }
    }

    private Bundle initBaseDialogBundle() {
        Bundle bundle = new Bundle();
        String contentStr = getPermissionString(this.mVpt, this.mPackageName);
        if (BluetoothAndWifi(this.mVpt)) {
            bundle.putBoolean(DIALOG_PARAMS_WIFI_BLUETOOTH, true);
            bundle.putString(DIALOG_PARAMS_TITLE, contentStr);
        } else {
            bundle.putBoolean(DIALOG_PARAMS_WIFI_BLUETOOTH, false);
            bundle.putParcelable(DIALOG_PARAMS_ICON_BITMAP, getBitmap());
            bundle.putInt(DIALOG_PARAMS_DRAWABLE_ID, getDrawableId(this.mVpt));
            bundle.putString(DIALOG_PARAMS_TITLE, contentStr);
            if (showSubtitle(this.mVpt)) {
                bundle.putString(DIALOG_PARAMS_SUB_TITLE, getSubtitle(this.mVpt));
            }
        }
        bundle.putBoolean(DIALOG_PARAMS_CANCELED_TOUCH_OUTSIDE, false);
        this.mRememberChoice = true;
        if (isClipboard(this.mVpt)) {
            bundle.putString(DIALOG_PARAMS_BUTTONTEXT_POS, this.mContext.getString(51250175));
            bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEU, getNegativeButtonTextOneTime(10L));
            if (this.mVpi.getIsFirst(this.mVpt.getVPTypeId())) {
                bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEG, this.mContext.getString(51249575));
            } else {
                bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEG, this.mContext.getString(51250178));
            }
        } else if (this.mVpt == VivoPermissionType.DEVICE_VISIT_LAN) {
            bundle.putString(DIALOG_PARAMS_BUTTONTEXT_POS, this.mContext.getString(51249580));
            bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEU, getNegativeButtonTextOneTime(10L));
            if (this.mVpi.getIsFirst(this.mVpt.getVPTypeId())) {
                bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEG, this.mContext.getString(51249575));
            } else {
                bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEG, this.mContext.getString(51250178));
            }
        } else if (this.mVpt == VivoPermissionType.SET_WALLPAPER) {
            bundle.putString(DIALOG_PARAMS_BUTTONTEXT_POS, this.mContext.getString(51249580));
            bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEU, this.mContext.getString(51250175));
            if (this.mVpi.getIsFirst(this.mVpt.getVPTypeId())) {
                bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEG, getNegativeButtonText(10L));
            } else {
                bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEG, getNegativeDeniedButtonText(10L));
            }
        } else if (this.mVpt == VivoPermissionType.INSTALLED_APPS) {
            bundle.putString(DIALOG_PARAMS_BUTTONTEXT_POS, this.mContext.getString(51249580));
            if (this.mVpi.getIsFirst(this.mVpt.getVPTypeId())) {
                bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEG, getNegativeButtonText(10L));
            } else {
                bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEG, getNegativeDeniedButtonText(10L));
            }
        } else if (needRemeber(this.mVpt)) {
            if (VivoPermissionType.getVPType(this.mPermissionName).getVPTypeId() == 12) {
                bundle.putString(DIALOG_PARAMS_BUTTONTEXT_POS, this.mContext.getString(51250174));
                bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEU, this.mContext.getString(51250175));
                if (this.mVpi.getIsFirst(this.mVpt.getVPTypeId())) {
                    bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEG, getNegativeButtonText(10L));
                } else {
                    bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEG, getNegativeDeniedButtonText(10L));
                }
            } else {
                if (onlyForgroundPerm(this.mPermissionName)) {
                    bundle.putString(DIALOG_PARAMS_BUTTONTEXT_POS, this.mContext.getString(51250175));
                } else {
                    bundle.putString(DIALOG_PARAMS_BUTTONTEXT_POS, this.mContext.getString(51249580));
                }
                if (this.mVpi.getIsFirst(this.mVpt.getVPTypeId())) {
                    if (isCamera(this.mVpt)) {
                        bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEG, getNegativeButtonText(20L));
                    } else {
                        bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEG, getNegativeButtonText(10L));
                    }
                } else if (isCamera(this.mVpt)) {
                    bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEG, getNegativeDeniedButtonText(20L));
                } else {
                    bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEG, getNegativeDeniedButtonText(10L));
                }
            }
        } else {
            this.mRememberChoice = false;
            bundle.putString(DIALOG_PARAMS_BUTTONTEXT_POS, this.mContext.getString(51249580));
            bundle.putString(DIALOG_PARAMS_BUTTONTEXT_NEG, getNegativeButtonText(10L));
        }
        return bundle;
    }

    private boolean needRemeber(VivoPermissionType vpt) {
        switch (AnonymousClass4.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vpt.ordinal()]) {
            case 4:
            case 5:
                return false;
            default:
                return true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getNegativeButtonText(long timeLeft) {
        StringBuffer sb = new StringBuffer();
        sb.append(this.mContext.getString(51249575));
        sb.append(this.mContext.getString(51249619)).append(timeLeft).append(this.mContext.getString(51249666)).append(this.mContext.getString(51249665));
        return sb.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getNegativeDeniedButtonText(long timeLeft) {
        StringBuffer sb = new StringBuffer();
        sb.append(this.mContext.getString(51250178));
        sb.append(this.mContext.getString(51249619)).append(timeLeft).append(this.mContext.getString(51249666)).append(this.mContext.getString(51249665));
        return sb.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getNegativeButtonTextOneTime(long timeLeft) {
        StringBuffer sb = new StringBuffer();
        sb.append(this.mContext.getString(51250320));
        sb.append(this.mContext.getString(51249619)).append(timeLeft).append(this.mContext.getString(51249666)).append(this.mContext.getString(51249665));
        return sb.toString();
    }

    private String getAppName(String packageName) {
        try {
            PackageInfo pi = this.mContext.getPackageManager().getPackageInfoAsUser(packageName, 64, UserHandle.getUserId(this.mCallingUid));
            return pi.applicationInfo.loadLabel(this.mContext.getPackageManager()).toString();
        } catch (PackageManager.NameNotFoundException e) {
            VivoPermissionService.printfError("Can't get calling app package info");
            e.printStackTrace();
            return packageName;
        }
    }

    private String getPermissionString(VivoPermissionType vpt, String packageName) {
        String result = vpt.toString();
        int stringId = -1;
        switch (AnonymousClass4.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vpt.ordinal()]) {
            case 1:
                stringId = 51249700;
                break;
            case 2:
                stringId = 51249648;
                break;
            case 3:
                stringId = 51249657;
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
            case 29:
                stringId = 51249670;
                break;
            case 30:
                stringId = 51249624;
                break;
        }
        if (stringId != -1) {
            result = this.mContext.getString(stringId).toLowerCase();
        }
        if (stringId == 51249669 || stringId == 51249703 || stringId == 51249653) {
            result = result.replace("sms", "SMS");
        } else if (stringId == 51249667 || stringId == 51249702 || stringId == 51249651) {
            result = result.replace("mms", "MMS");
        } else if (stringId == 51249654 || stringId == 51249704 || stringId == 51249668) {
            result = result.replace("sms", "SMS").replace("mms", "MMS");
        } else if (stringId == 51249578) {
            result = result.replace(VivoDragDropReport.REPORT_ID_KEY, "ID");
        } else if (stringId == 51249629) {
            if (VivoPermissionManager.getInstance().isOverSeas()) {
                result = result.replace("wlan", "Wi-Fi").replace("wi-fi", "Wi-Fi");
            } else {
                result = result.replace("wlan", "WLAN");
            }
        } else if (stringId == 51249628) {
            result = result.replace("nfc", "NFC");
        } else if (stringId == 51249627) {
            result = result.replace("mobile", "Mobile").replace("network", "Network");
        } else if (stringId == 51249626) {
            result = result.replace("bluetooth", "Bluetooth");
        }
        return String.format(result, getAppName(packageName));
    }

    public void dismiss() {
        this.mUiHandler.post(new Runnable() { // from class: com.vivo.services.security.server.PermissionVDialog.2
            @Override // java.lang.Runnable
            public void run() {
                VivoPermissionService.printfInfo("dismissing PermissionVDialog...");
                PermissionVDialog.this.cancelConfirmTimer();
                switch (AnonymousClass4.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[PermissionVDialog.this.mVpt.ordinal()]) {
                    case 1:
                    case 2:
                    case 3:
                        PermissionVDialog.this.setPermissionResultSync(6);
                        break;
                    default:
                        PermissionVDialog.this.isDialogChecked = true;
                        if (PermissionVDialog.this.mVpi.getIsFirst(PermissionVDialog.this.mVpt.getVPTypeId())) {
                            PermissionVDialog.this.mVpi.setIsFirst(false, PermissionVDialog.this.mVpt.getVPTypeId());
                            PermissionVDialog.this.setPermissionResultSync(3);
                            break;
                        } else {
                            PermissionVDialog.this.setPermissionResultSync(2);
                            break;
                        }
                }
            }
        });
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
    /* JADX WARN: Removed duplicated region for block: B:12:0x0067 A[Catch: all -> 0x02a4, TryCatch #1 {, blocks: (B:3:0x0001, B:10:0x005d, B:12:0x0067, B:41:0x0263, B:42:0x0270, B:44:0x0274, B:48:0x0299, B:49:0x029c, B:47:0x027e, B:14:0x006c, B:15:0x008c, B:16:0x00ac, B:17:0x00cc, B:18:0x00ec, B:19:0x010c, B:21:0x0112, B:23:0x0117, B:24:0x0137, B:25:0x0157, B:26:0x0177, B:27:0x0197, B:28:0x01b7, B:30:0x01bd, B:32:0x01c2, B:33:0x01e2, B:34:0x0201, B:35:0x0220, B:36:0x023f, B:52:0x029f, B:53:0x02a3, B:5:0x0020, B:7:0x0049, B:9:0x004d), top: B:59:0x0001, inners: #0, #2 }] */
    /* JADX WARN: Removed duplicated region for block: B:19:0x010c A[Catch: all -> 0x02a4, TryCatch #1 {, blocks: (B:3:0x0001, B:10:0x005d, B:12:0x0067, B:41:0x0263, B:42:0x0270, B:44:0x0274, B:48:0x0299, B:49:0x029c, B:47:0x027e, B:14:0x006c, B:15:0x008c, B:16:0x00ac, B:17:0x00cc, B:18:0x00ec, B:19:0x010c, B:21:0x0112, B:23:0x0117, B:24:0x0137, B:25:0x0157, B:26:0x0177, B:27:0x0197, B:28:0x01b7, B:30:0x01bd, B:32:0x01c2, B:33:0x01e2, B:34:0x0201, B:35:0x0220, B:36:0x023f, B:52:0x029f, B:53:0x02a3, B:5:0x0020, B:7:0x0049, B:9:0x004d), top: B:59:0x0001, inners: #0, #2 }] */
    /* JADX WARN: Removed duplicated region for block: B:39:0x0261  */
    /* JADX WARN: Removed duplicated region for block: B:40:0x0262  */
    /* JADX WARN: Removed duplicated region for block: B:44:0x0274 A[Catch: Exception -> 0x027d, all -> 0x02a4, TRY_LEAVE, TryCatch #0 {Exception -> 0x027d, blocks: (B:42:0x0270, B:44:0x0274), top: B:57:0x0270, outer: #1 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void setPermissionResultSync(int r11) {
        /*
            Method dump skipped, instructions count: 728
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.security.server.PermissionVDialog.setPermissionResultSync(int):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startConfirmTimer(long timeout, long period) {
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
            return superSaverOn || PermissionVDialog.this.mVPS.isKeyguardLocked();
        }

        @Override // java.util.TimerTask, java.lang.Runnable
        public void run() {
            this.mTimeLeft -= this.mPeriod;
            if (this.mTimeLeft < 0 || needDismiss()) {
                PermissionVDialog.this.mRememberChoice = true;
                PermissionVDialog.this.isDialogChecked = true;
                PermissionVDialog.this.dismiss();
                return;
            }
            updateDialog();
        }

        private void updateDialog() {
            PermissionVDialog.this.mUiHandler.post(new Runnable() { // from class: com.vivo.services.security.server.PermissionVDialog.ConfirmTimerTask.1
                @Override // java.lang.Runnable
                public void run() {
                    VivoPermissionService.printfInfo("mTimeLeft=" + ConfirmTimerTask.this.mTimeLeft);
                    try {
                        if (PermissionVDialog.this.mVivoDialogHelper != null) {
                            if (PermissionVDialog.this.isClipboard(PermissionVDialog.this.mVpt) || PermissionVDialog.this.mVpt == VivoPermissionType.DEVICE_VISIT_LAN) {
                                PermissionVDialog.this.mVivoDialogHelper.updateDialogButton(-3, PermissionVDialog.this.getNegativeButtonTextOneTime(ConfirmTimerTask.this.mTimeLeft / ConfirmTimerTask.this.mPeriod));
                            } else if (!PermissionVDialog.this.BluetoothAndWifi(PermissionVDialog.this.mVpt) && !PermissionVDialog.this.mVpi.getIsFirst(PermissionVDialog.this.mVpt.getVPTypeId())) {
                                PermissionVDialog.this.mVivoDialogHelper.updateDialogButton(-2, PermissionVDialog.this.getNegativeDeniedButtonText(ConfirmTimerTask.this.mTimeLeft / ConfirmTimerTask.this.mPeriod));
                            } else {
                                PermissionVDialog.this.mVivoDialogHelper.updateDialogButton(-2, PermissionVDialog.this.getNegativeButtonText(ConfirmTimerTask.this.mTimeLeft / ConfirmTimerTask.this.mPeriod));
                            }
                        }
                    } catch (Exception e) {
                        VivoPermissionService.printfError("updateDialogButton error: " + e.getMessage());
                    }
                }
            });
        }
    }

    private void VCD_VC_3(String pkg, String pname, String pstate, String duration) {
        try {
            long curTime = System.currentTimeMillis();
            HashMap<String, String> params = new HashMap<>();
            params.put("p_n", pkg);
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
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.security.server.PermissionVDialog.onlyForgroundPerm(java.lang.String):boolean");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isClipboard(VivoPermissionType vpt) {
        switch (AnonymousClass4.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vpt.ordinal()]) {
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
            Bitmap bitmap = iconRedrawManger.createIconBitmap(this.mContext, icon, applicationInfo.packageName, (String) null, !isNightMode);
            return bitmap;
        }
        Drawable defaultIcon = this.mPackageManager.getDefaultActivityIcon();
        ImageUtil imageUtil = ImageUtil.getInstance(this.mContext);
        return imageUtil.createRedrawIconBitmap(defaultIcon);
    }

    public static boolean isNightMode(Context context) {
        return 1 == Settings.System.getInt(context.getContentResolver(), VivoLcmDcManager.VIVO_DARK_COLOR, -2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isCamera(VivoPermissionType vpt) {
        switch (AnonymousClass4.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vpt.ordinal()]) {
            case 20:
                return true;
            case 21:
                return true;
            default:
                return false;
        }
    }

    private int getDrawableId(VivoPermissionType vivoPermissionType) {
        switch (AnonymousClass4.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vivoPermissionType.ordinal()]) {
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
            case 31:
                return 50465895;
            case 16:
            case 17:
                return 50465890;
            case 18:
            case 32:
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
            case 29:
            case 33:
            case 34:
                return 50465911;
            case 30:
                return 50465887;
            case 35:
                return 50465888;
            case 36:
                return 50465889;
            case 37:
                return 50465904;
            case 38:
                return 50465906;
        }
    }

    private boolean showSubtitle(VivoPermissionType vpt) {
        switch (AnonymousClass4.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vpt.ordinal()]) {
            case 3:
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
            case 4:
            case 5:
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

    /* JADX INFO: Access modifiers changed from: private */
    public boolean BluetoothAndWifi(VivoPermissionType vpt) {
        switch (AnonymousClass4.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vpt.ordinal()]) {
            case 4:
            case 5:
                return true;
            default:
                return false;
        }
    }

    private String getSubtitle(VivoPermissionType vpt) {
        int stringId = -1;
        switch (AnonymousClass4.$SwitchMap$com$vivo$services$security$client$VivoPermissionType[vpt.ordinal()]) {
            case 3:
                stringId = 51249661;
                break;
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
