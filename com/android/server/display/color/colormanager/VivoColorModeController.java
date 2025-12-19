package com.android.server.display.color.colormanager;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.provider.Settings;
import com.android.server.display.color.ColorDisplayService;
import com.android.server.display.color.DisplayTransformManager;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.services.rms.ProcessList;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoColorModeController {
    private static final int FINGERPRINT_OFF = -509;
    private static final int FINGERPRINT_ON = 509;
    private static final int NOT_SET = -1;
    private static final String SURFACE_FLINGER = "SurfaceFlinger";
    static final String TAG = "VivoColorModeController";
    public static final int VIVO_COLOR_MODE_AOD = 508;
    public static final int VIVO_COLOR_MODE_FINGERPRINT = 509;
    private static final String VIVO_DISPLAY_COLOR_MODE = "vivo_display_color_mode";
    private static final String VIVO_DISPLAY_COLOR_MODE_SETTING = "vivo_display_color_mode_setting";
    private static volatile VivoColorModeController mColorModeController;
    private static String mPanelType;
    private static final boolean mSupportColorManager = LcmFeature.mSupportColorManager;
    private static final boolean mSupportSuperLcd = LcmProperty.getBoolean(LcmProperty.SUPER_LCD, false);
    private static final boolean sIsQCOMPlatform;
    private ColorDisplayService mColorDisplayService;
    private ContentObserver mContentObserver;
    private final Context mContext;
    private VivoColorTemperatureController mVivoColorTemperatureController;
    private int mColorTemp = -1;
    private int mColorEyePro = -1;
    private int mColorMode = -1;
    private int mBackupForAod = -1;
    private int mDisplayState = 0;
    private boolean mFingerprintStateOn = false;
    private boolean mAcceptJavaFingerPrintState = false;
    private int mCurrentUser = ProcessList.INVALID_ADJ;
    public DisplayTransformManager mDtm = null;
    private Binder mColorModeBinder = null;
    private final Object mModeSwitchLock = new Object();
    private final IBinder.DeathRecipient mColorModeBinderDeathRecipient = new IBinder.DeathRecipient() { // from class: com.android.server.display.color.colormanager.VivoColorModeController.2
        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            if (VivoColorModeController.this.mColorModeBinder != null) {
                VivoColorModeController.this.mColorModeBinder.unlinkToDeath(this, 0);
                VivoColorModeController.this.mColorModeBinder = null;
            }
        }
    };
    private ArrayList<OnColorModeChangedListener> mColorModeChangedListeners = new ArrayList<>();

    public interface OnColorModeChangedListener {
        void onFingerprintStateChanged(boolean z);

        void onModeChanged(int i);
    }

    static {
        mPanelType = LcmProperty.getString(LcmProperty.PANEL_TYPE) != null ? LcmProperty.getString(LcmProperty.PANEL_TYPE).toLowerCase() : "unknown";
        sIsQCOMPlatform = LcmContext.mIsQcom;
        mColorModeController = null;
    }

    private VivoColorModeController(ColorDisplayService colorDisplayService, Context context) {
        this.mColorDisplayService = null;
        this.mContext = context;
        this.mColorDisplayService = colorDisplayService;
        if (sIsQCOMPlatform) {
            initColorModeBinder();
        }
        VSlog.d(TAG, "mSupportColorManager = " + mSupportColorManager + " sIsQCOMPlatform = " + sIsQCOMPlatform);
    }

    public static VivoColorModeController getInstance(ColorDisplayService colorDisplayService, Context context) {
        if (mColorModeController == null) {
            synchronized (VivoColorModeController.class) {
                if (mColorModeController == null) {
                    mColorModeController = new VivoColorModeController(colorDisplayService, context);
                }
            }
        }
        return mColorModeController;
    }

    private void initColorModeBinder() {
        this.mColorModeBinder = new ColorModeBinder();
        if (this.mColorModeBinder != null) {
            this.mColorModeBinder.linkToDeath(this.mColorModeBinderDeathRecipient, 0);
            IBinder flinger = ServiceManager.getService("SurfaceFlinger");
            if (flinger != null) {
                Parcel data = Parcel.obtain();
                data.writeInterfaceToken("android.ui.ISurfaceComposer");
                data.writeStrongBinder(this.mColorModeBinder);
                try {
                    try {
                        flinger.transact(LcmContext.SURFACE_FLINGER_TRANSACTION_SET_COLOR_MODE_BINDER, data, null, 0);
                    } catch (Exception e) {
                        VSlog.e(TAG, "Failed to set setHdrBinderForSf");
                    }
                } finally {
                    data.recycle();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onVivoDisplayColorModeChanged(int colorMode) {
        VSlog.d(TAG, "onVivoDisplayColorModeChanged  colorMode=" + colorMode);
        for (int i = 0; i < this.mColorModeChangedListeners.size(); i++) {
            OnColorModeChangedListener listener = this.mColorModeChangedListeners.get(i);
            listener.onModeChanged(colorMode);
        }
        setColorModeNative(colorMode);
    }

    private void setColorModeNative(int colorMode) {
        IBinder flinger = ServiceManager.getService("SurfaceFlinger");
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(colorMode);
            try {
                try {
                    flinger.transact(LcmContext.SURFACE_FLINGER_TRANSACTION_SET_COLOR_MODE, data, null, 1);
                } catch (RemoteException | SecurityException e) {
                    VSlog.e(TAG, "Failed to setColorModeNative");
                }
            } finally {
                data.recycle();
            }
        }
    }

    private int getColorModeNative() {
        IBinder flinger = ServiceManager.getService("SurfaceFlinger");
        int colorMode = -1;
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            Parcel reply = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            try {
                try {
                    flinger.transact(LcmContext.SURFACE_FLINGER_TRANSACTION_GET_COLOR_MODE, data, reply, 0);
                    colorMode = reply.readInt();
                } catch (RemoteException e) {
                    VSlog.e(TAG, "Failed to setColorModeNative");
                }
            } finally {
                data.recycle();
            }
        }
        return colorMode;
    }

    private boolean setColorModeInternal(int colorMode) {
        this.mColorMode = colorMode;
        setActualColorModeSetting(this.mColorMode);
        onVivoDisplayColorModeChanged(this.mColorMode);
        return true;
    }

    public void setUp(int userHandle) {
        boolean userChanged = false;
        if (this.mCurrentUser != userHandle) {
            userChanged = true;
        }
        this.mCurrentUser = userHandle;
        VSlog.d(TAG, " mCurrentUser = " + this.mCurrentUser + "setUp: userChanged = " + userChanged);
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(this.mColorDisplayService.mHandler) { // from class: com.android.server.display.color.colormanager.VivoColorModeController.1
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange, Uri uri) {
                    char c;
                    super.onChange(selfChange, uri);
                    String setting = uri == null ? null : uri.getLastPathSegment();
                    VSlog.d(VivoColorModeController.TAG, "onChange: setting=" + setting);
                    if (setting != null) {
                        switch (setting.hashCode()) {
                            case 1286802191:
                                if (setting.equals("vivo_display_color_mode")) {
                                    c = 0;
                                    break;
                                }
                            default:
                                c = 65535;
                                break;
                        }
                        switch (c) {
                            case 0:
                                int colorMode = VivoColorModeController.this.getActualColorModeSetting();
                                if (VivoColorModeController.this.mColorMode != colorMode) {
                                    VivoColorModeController.this.mColorMode = colorMode;
                                    VivoColorModeController.this.onVivoDisplayColorModeChanged(colorMode);
                                    break;
                                }
                                break;
                        }
                    }
                }
            };
        }
        ContentResolver cr = this.mContext.getContentResolver();
        if (mSupportSuperLcd || !mPanelType.startsWith("tft")) {
            cr.registerContentObserver(Settings.System.getUriFor("vivo_display_color_mode"), false, this.mContentObserver, this.mCurrentUser);
            if (getActualColorModeSetting() <= 3 && userChanged) {
                onVivoDisplayColorModeChanged(getUserColorModeSetting());
            }
        }
    }

    public boolean setUserColorModeSetting(int colorMode) {
        boolean success = Settings.System.putIntForUser(this.mContext.getContentResolver(), "vivo_display_color_mode_setting", colorMode, -2);
        return success;
    }

    public int getUserColorModeSetting() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), "vivo_display_color_mode_setting", -1, -2);
    }

    public boolean setActualColorModeSetting(int colorMode) {
        boolean success = Settings.System.putIntForUser(this.mContext.getContentResolver(), "vivo_display_color_mode", colorMode, -2);
        return success;
    }

    public int getActualColorModeSetting() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), "vivo_display_color_mode", -1, -2);
    }

    public boolean setColorMode(int colorMode, int from) {
        synchronized (this.mModeSwitchLock) {
            int targetMode = 0;
            int settingMode = getUserColorModeSetting();
            this.mAcceptJavaFingerPrintState = false;
            if (from == 0) {
                setUserColorModeSetting(colorMode);
                targetMode = colorMode;
                setColorModeInternal(targetMode);
            } else if (from == 1) {
                if (colorMode == 4096) {
                    if (mSupportColorManager || mSupportSuperLcd) {
                        targetMode = 509;
                        if (this.mDtm != null && !this.mDtm.isDisplayColorSupport(509) && sIsQCOMPlatform) {
                            targetMode = 0;
                        }
                    } else {
                        targetMode = 0;
                    }
                    setFingerprintStateOn(true);
                } else if (colorMode == 8192) {
                    targetMode = settingMode;
                    setFingerprintStateOn(false);
                }
                if (sIsQCOMPlatform) {
                    if (colorMode == 16384) {
                        this.mAcceptJavaFingerPrintState = true;
                        targetMode = 509;
                        setFingerprintStateOn(true);
                    } else if (colorMode == 32768) {
                        this.mAcceptJavaFingerPrintState = true;
                        targetMode = FINGERPRINT_OFF;
                        setFingerprintStateOn(false);
                    }
                    if (this.mAcceptJavaFingerPrintState) {
                        setColorModeNative(targetMode);
                    }
                } else {
                    setColorModeInternal(targetMode);
                }
            }
            VSlog.d(TAG, "setColorMode: settingMode = " + settingMode + ", expectedMode = " + colorMode + ", targetMode = " + targetMode + " from = " + from + " mAcceptJavaFingerPrintState = " + this.mAcceptJavaFingerPrintState);
        }
        return true;
    }

    public boolean setColorMode(int colorMode) {
        VSlog.d(TAG, "setColorMode ---mode=" + colorMode);
        int vivoColorMode = colorMode;
        if (vivoColorMode >= 2) {
            vivoColorMode = 2;
        }
        setUserColorModeSetting(vivoColorMode);
        setColorModeInternal(vivoColorMode);
        return true;
    }

    public int getColorMode() {
        return getUserColorModeSetting();
    }

    public int getNativeColorMode() {
        return getColorModeNative();
    }

    public boolean setDisplayColor(int color, int compositionColorMode) {
        if (this.mDtm != null) {
            this.mDtm.setDisplayColor(color, compositionColorMode);
            return true;
        }
        return false;
    }

    public void tearDown() {
        VSlog.d(TAG, "tearDown: currentUser=" + this.mCurrentUser);
        if (this.mContentObserver != null) {
            this.mContext.getContentResolver().unregisterContentObserver(this.mContentObserver);
        }
    }

    public void onStartUser(int userHandle, DisplayTransformManager dtm) {
        this.mCurrentUser = userHandle;
        this.mDtm = dtm;
        if (mSupportSuperLcd || !mPanelType.startsWith("tft")) {
            int colorMode = getUserColorModeSetting();
            if (colorMode == -1) {
                colorMode = LcmProperty.getInt(LcmProperty.COLORGAMUT_MODE, 0);
                VSlog.d(TAG, "vivo display color mode first init, colorMode=" + colorMode);
                setUserColorModeSetting(colorMode);
            }
            setColorModeInternal(colorMode);
        }
    }

    public void onScreenStatusChanged(Context context, Intent intent) {
    }

    public void updateDemoColorMode() {
        if ((!LcmFeature.mIsOnlyProfessionalDemoReset || (LcmFeature.mIsOnlyProfessionalDemoReset && 1 == getUserColorModeSetting())) && getUserColorModeSetting() != LcmFeature.mDemoColorMode) {
            setColorMode(LcmFeature.mDemoColorMode, 0);
        }
    }

    public void onColorManageReset(int flag) {
        if (LcmFeature.mDemoColorMode != 0 && LcmFeature.mDemoColorMode == getUserColorModeSetting()) {
            if (flag == 1) {
                setColorModeNative(0);
            } else if (flag == 0) {
                setColorModeNative(LcmFeature.mDemoColorMode);
            }
        }
    }

    public void setColotTemperatureController(VivoColorTemperatureController c) {
        this.mVivoColorTemperatureController = c;
    }

    public boolean isFingerprintStateOn() {
        return this.mFingerprintStateOn;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setFingerprintStateOn(boolean fpstate) {
        this.mFingerprintStateOn = fpstate;
        for (int i = 0; i < this.mColorModeChangedListeners.size(); i++) {
            OnColorModeChangedListener listener = this.mColorModeChangedListeners.get(i);
            listener.onFingerprintStateChanged(fpstate);
        }
    }

    class ColorModeBinder extends Binder {
        ColorModeBinder() {
        }

        @Override // android.os.Binder
        public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            switch (code) {
                case 1000:
                    synchronized (VivoColorModeController.this.mModeSwitchLock) {
                        int targetMode = 0;
                        int settingMode = VivoColorModeController.this.getUserColorModeSetting();
                        int mode = data.readInt();
                        if (mode == 509) {
                            if (VivoColorModeController.mSupportColorManager || VivoColorModeController.mSupportSuperLcd) {
                                targetMode = 509;
                                if (VivoColorModeController.this.mDtm != null && !VivoColorModeController.this.mDtm.isDisplayColorSupport(509) && VivoColorModeController.sIsQCOMPlatform) {
                                    targetMode = 0;
                                }
                            } else {
                                targetMode = 0;
                            }
                            VivoColorModeController.this.setFingerprintStateOn(true);
                        } else if (mode == VivoColorModeController.FINGERPRINT_OFF) {
                            targetMode = settingMode;
                            VivoColorModeController.this.setFingerprintStateOn(false);
                        }
                        VSlog.d(VivoColorModeController.TAG, "ColorModeBinder: settingMode=" + settingMode + ", targetMode=" + targetMode);
                        VivoColorModeController.this.mColorMode = targetMode;
                        VivoColorModeController.this.setActualColorModeSetting(targetMode);
                    }
                    break;
                default:
                    VSlog.d(VivoColorModeController.TAG, "error code=" + code);
                    break;
            }
            return super.onTransact(code, data, reply, flags);
        }
    }

    public void setOnColorModeChangedListener(OnColorModeChangedListener listener) {
        this.mColorModeChangedListeners.add(listener);
    }
}
