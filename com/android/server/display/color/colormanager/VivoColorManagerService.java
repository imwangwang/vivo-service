package com.android.server.display.color.colormanager;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.database.ContentObserver;
import android.opengl.Matrix;
import android.os.Binder;
import android.os.Handler;
import android.provider.Settings;
import android.util.FtFeature;
import com.android.internal.util.DumpUtils;
import com.android.server.display.color.ColorDisplayService;
import com.android.server.display.color.DisplayTransformManager;
import com.android.server.display.color.VivoDispColor;
import com.android.server.display.color.VivoPartialUpdateController;
import com.android.server.display.common.PersonalizedBrightnessTest;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.VivoLcmThread;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.vivo.services.rms.ProcessList;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import org.xmlpull.v1.XmlPullParserException;
import vivo.common.IVivoColorManager;
import vivo.common.IWindowBrightnessCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoColorManagerService extends IVivoColorManager.Stub {
    private static final int NOT_SET = -1;
    static final String TAG = "VivoColorManagerService";
    public static final String VIVO_DEVICE_MODE = "vivo_device_mode";
    public static final String VIVO_REDUCE_DBI_FREQ = "vivo_reduce_dbi_frequency";
    private static volatile VivoColorManagerService mVivoColorManager = null;
    public static final String serviceName = "vivo_color_manager_service";
    private VivoAutoColorTempController mAutoColorTempController;
    private ColorDisplayService mColorDisplayService;
    private VivoColorModeController mColorModeController;
    private VivoColorTemperatureController mColorTemperatureController;
    private ContentObserver mContentObserver;
    private final Context mContext;
    private Handler mHandler;
    private PersonalizedBrightnessTest mPBTest;
    private VivoPartialUpdateController mPartialUpdateController;
    private VivoDispColor mVivoDispColor;
    public DisplayTransformManager mDtm = null;
    private final LayerColorTransformController mColorTransformController = new LayerColorTransformController();
    private int mCurrentUser = ProcessList.INVALID_ADJ;
    private ArrayList<String> mWideColorGamutPackageList = new ArrayList<>();

    private VivoColorManagerService(ColorDisplayService colorDisplayService, Context context) {
        this.mColorDisplayService = null;
        this.mColorModeController = null;
        this.mColorTemperatureController = null;
        this.mVivoDispColor = null;
        this.mAutoColorTempController = null;
        this.mPartialUpdateController = null;
        this.mPBTest = null;
        this.mContext = context;
        this.mColorDisplayService = colorDisplayService;
        this.mColorModeController = VivoColorModeController.getInstance(colorDisplayService, this.mContext);
        this.mColorTemperatureController = VivoColorTemperatureController.getInstance(colorDisplayService, this.mContext);
        if (LcmFeature.SUPPORT_AUTO_EYE_CCT.booleanValue()) {
            this.mAutoColorTempController = VivoAutoColorTempController.getInstance(colorDisplayService, context);
            if (LcmFeature.SUPPORT_AUTO_EYE_CCT_V2.booleanValue() && this.mAutoColorTempController.mColorModeListener != null) {
                this.mColorModeController.setOnColorModeChangedListener(this.mAutoColorTempController.mColorModeListener);
            }
        }
        this.mColorModeController.setColotTemperatureController(this.mColorTemperatureController);
        this.mColorModeController.setOnColorModeChangedListener(this.mColorTemperatureController.mColorModeListener);
        this.mVivoDispColor = VivoDispColor.getInstance(context);
        this.mHandler = VivoLcmThread.getLcmCommonHandler();
        this.mHandler.post(new Runnable() { // from class: com.android.server.display.color.colormanager.VivoColorManagerService.1
            @Override // java.lang.Runnable
            public void run() {
                if (VivoColorManagerService.this.isWideColorGamutSupport()) {
                    VivoColorManagerService.this.mWideColorGamutPackageList = VivoColorManagerService.this.parseXmlForPackageNames();
                }
            }
        });
        if (LcmFeature.mSupportAppPartialUpdate) {
            this.mPartialUpdateController = VivoPartialUpdateController.getInstance(context);
        }
        if (LcmFeature.mSupportPersonalizedBrightness) {
            this.mPBTest = PersonalizedBrightnessTest.getInstance(context, this, colorDisplayService);
        }
    }

    public static VivoColorManagerService getInstance(ColorDisplayService colorDisplayService, Context context) {
        if (mVivoColorManager == null) {
            synchronized (VivoColorManagerService.class) {
                if (mVivoColorManager == null) {
                    mVivoColorManager = new VivoColorManagerService(colorDisplayService, context);
                }
            }
        }
        return mVivoColorManager;
    }

    public VivoColorModeController getColorModeControllerInstance() {
        if (this.mColorModeController == null) {
            VivoColorModeController.getInstance(this.mColorDisplayService, this.mContext);
        }
        return this.mColorModeController;
    }

    public VivoColorTemperatureController getColorTemperatureControllerInstance() {
        if (this.mColorTemperatureController == null) {
            VivoColorTemperatureController.getInstance(this.mColorDisplayService, this.mContext);
        }
        return this.mColorTemperatureController;
    }

    public void setUp(int userHandle) {
        this.mColorModeController.setUp(userHandle);
        this.mColorTemperatureController.setUp(userHandle);
        this.mColorTransformController.setUp(this.mContext, false);
        this.mCurrentUser = userHandle;
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(this.mColorDisplayService.mHandler) { // from class: com.android.server.display.color.colormanager.VivoColorManagerService.2
                /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
                /* JADX WARN: Removed duplicated region for block: B:16:0x002d  */
                @Override // android.database.ContentObserver
                /*
                    Code decompiled incorrectly, please refer to instructions dump.
                    To view partially-correct code enable 'Show inconsistent code' option in preferences
                */
                public void onChange(boolean r7, android.net.Uri r8) {
                    /*
                        r6 = this;
                        super.onChange(r7, r8)
                        if (r8 != 0) goto L7
                        r0 = 0
                        goto Lb
                    L7:
                        java.lang.String r0 = r8.getLastPathSegment()
                    Lb:
                        if (r0 == 0) goto La0
                        int r1 = r0.hashCode()
                        r2 = 0
                        r3 = 1
                        java.lang.String r4 = "vivo_device_mode"
                        java.lang.String r5 = "vivo_reduce_dbi_frequency"
                        switch(r1) {
                            case -1044068254: goto L25;
                            case -633842983: goto L1d;
                            default: goto L1c;
                        }
                    L1c:
                        goto L2d
                    L1d:
                        boolean r1 = r0.equals(r4)
                        if (r1 == 0) goto L1c
                        r1 = r2
                        goto L2e
                    L25:
                        boolean r1 = r0.equals(r5)
                        if (r1 == 0) goto L1c
                        r1 = r3
                        goto L2e
                    L2d:
                        r1 = -1
                    L2e:
                        switch(r1) {
                            case 0: goto L6f;
                            case 1: goto L32;
                            default: goto L31;
                        }
                    L31:
                        goto La0
                    L32:
                        com.android.server.display.color.colormanager.VivoColorManagerService r1 = com.android.server.display.color.colormanager.VivoColorManagerService.this
                        com.android.server.display.color.VivoDispColor r1 = com.android.server.display.color.colormanager.VivoColorManagerService.m1232$$Nest$fgetmVivoDispColor(r1)
                        if (r1 == 0) goto La0
                        com.android.server.display.color.colormanager.VivoColorManagerService r1 = com.android.server.display.color.colormanager.VivoColorManagerService.this
                        android.content.Context r1 = com.android.server.display.color.colormanager.VivoColorManagerService.m1230$$Nest$fgetmContext(r1)
                        android.content.ContentResolver r1 = r1.getContentResolver()
                        com.android.server.display.color.colormanager.VivoColorManagerService r4 = com.android.server.display.color.colormanager.VivoColorManagerService.this
                        int r4 = com.android.server.display.color.colormanager.VivoColorManagerService.m1231$$Nest$fgetmCurrentUser(r4)
                        int r1 = android.provider.Settings.Secure.getIntForUser(r1, r5, r2, r4)
                        java.lang.Integer r1 = java.lang.Integer.valueOf(r1)
                        int r2 = r1.intValue()
                        if (r2 != r3) goto L64
                        com.android.server.display.color.colormanager.VivoColorManagerService r2 = com.android.server.display.color.colormanager.VivoColorManagerService.this
                        com.android.server.display.color.VivoDispColor r2 = com.android.server.display.color.colormanager.VivoColorManagerService.m1232$$Nest$fgetmVivoDispColor(r2)
                        r3 = 20
                        r2.reduceDbiFrequency(r3)
                        goto L6e
                    L64:
                        com.android.server.display.color.colormanager.VivoColorManagerService r2 = com.android.server.display.color.colormanager.VivoColorManagerService.this
                        com.android.server.display.color.VivoDispColor r2 = com.android.server.display.color.colormanager.VivoColorManagerService.m1232$$Nest$fgetmVivoDispColor(r2)
                        r3 = 5
                        r2.reduceDbiFrequency(r3)
                    L6e:
                        goto La0
                    L6f:
                        com.android.server.display.color.colormanager.VivoColorManagerService r1 = com.android.server.display.color.colormanager.VivoColorManagerService.this
                        com.android.server.display.color.VivoDispColor r1 = com.android.server.display.color.colormanager.VivoColorManagerService.m1232$$Nest$fgetmVivoDispColor(r1)
                        if (r1 == 0) goto La0
                        com.android.server.display.color.colormanager.VivoColorManagerService r1 = com.android.server.display.color.colormanager.VivoColorManagerService.this
                        android.content.Context r1 = com.android.server.display.color.colormanager.VivoColorManagerService.m1230$$Nest$fgetmContext(r1)
                        android.content.ContentResolver r1 = r1.getContentResolver()
                        com.android.server.display.color.colormanager.VivoColorManagerService r2 = com.android.server.display.color.colormanager.VivoColorManagerService.this
                        int r2 = com.android.server.display.color.colormanager.VivoColorManagerService.m1231$$Nest$fgetmCurrentUser(r2)
                        java.lang.String r1 = android.provider.Settings.Secure.getStringForUser(r1, r4, r2)
                        if (r1 == 0) goto L9f
                        java.lang.String r2 = "vince"
                        boolean r2 = r1.equals(r2)
                        if (r2 == 0) goto L9f
                        com.android.server.display.color.colormanager.VivoColorManagerService r2 = com.android.server.display.color.colormanager.VivoColorManagerService.this
                        com.android.server.display.color.VivoDispColor r2 = com.android.server.display.color.colormanager.VivoColorManagerService.m1232$$Nest$fgetmVivoDispColor(r2)
                        r2.stopDbi()
                    L9f:
                    La0:
                        return
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.colormanager.VivoColorManagerService.AnonymousClass2.onChange(boolean, android.net.Uri):void");
                }
            };
            if (this.mVivoDispColor != null) {
                String vivo_device_mode = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), VIVO_DEVICE_MODE, this.mCurrentUser);
                if (vivo_device_mode != null && vivo_device_mode.equals("vince")) {
                    this.mVivoDispColor.stopDbi();
                    return;
                }
                ContentResolver cr = this.mContext.getContentResolver();
                cr.registerContentObserver(Settings.Secure.getUriFor(VIVO_DEVICE_MODE), false, this.mContentObserver, this.mCurrentUser);
                cr.registerContentObserver(Settings.Secure.getUriFor(VIVO_REDUCE_DBI_FREQ), false, this.mContentObserver, this.mCurrentUser);
            }
        }
    }

    public void tearDown() {
        this.mColorModeController.tearDown();
        this.mColorTemperatureController.tearDown();
        this.mColorTransformController.endAnimator();
    }

    public void onStartUser(int userHandle, DisplayTransformManager dtm) {
        this.mDtm = dtm;
        this.mColorModeController.onStartUser(userHandle, dtm);
        this.mColorTemperatureController.onStartUser(userHandle, dtm);
    }

    public ArrayList<String> parseXmlForPackageNames() throws Resources.NotFoundException {
        ArrayList<String> packageNames = new ArrayList<>();
        Resources res = this.mContext.getResources();
        if (res == null) {
            return null;
        }
        try {
            XmlResourceParser parser = res.getXml(51576834);
            try {
                for (int eventType = parser.getEventType(); eventType != 1; eventType = parser.next()) {
                    if (eventType == 2) {
                        if ("package".equals(parser.getName())) {
                            parser.next();
                            String packageName = parser.getText();
                            packageNames.add(packageName);
                        }
                    }
                }
            } catch (XmlPullParserException e) {
                VivoLcmUtils.printStackTrace(e);
            }
        } catch (Resources.NotFoundException | IOException e2) {
            VivoLcmUtils.printStackTrace(e2);
        }
        return packageNames;
    }

    public List<String> getColorManagerWhiteList() {
        long token = Binder.clearCallingIdentity();
        try {
            if (!this.mWideColorGamutPackageList.isEmpty()) {
                return this.mWideColorGamutPackageList;
            }
            Binder.restoreCallingIdentity(token);
            return null;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public void setNightDisplayColorMatrix(int cct) {
        if (this.mColorTemperatureController != null) {
            this.mColorTemperatureController.setNightDisplayColorMatrix(cct);
        }
    }

    public float[] getNightDisplayColorMatrix() {
        if (this.mColorTemperatureController != null) {
            return this.mColorTemperatureController.getNightDisplayColorMatrix();
        }
        float[] matrix_identity = new float[16];
        Matrix.setIdentityM(matrix_identity, 0);
        return matrix_identity;
    }

    public int getNightDisplayColorTemperature() {
        if (this.mColorTemperatureController != null) {
            return this.mColorTemperatureController.getColorTemperature();
        }
        return 127;
    }

    public void setNightDisplayNotificationEnable(Boolean enable) {
        if (this.mColorTemperatureController != null) {
            this.mColorTemperatureController.setNightDisplayNotificationEnable(enable);
        }
    }

    public void onScreenStatusChanged(Context context, Intent intent) {
        this.mColorModeController.onScreenStatusChanged(context, intent);
        this.mColorTemperatureController.onScreenStatusChanged(context, intent);
    }

    public void onDemoVideoReset() {
        this.mColorModeController.updateDemoColorMode();
        this.mColorTemperatureController.updateDemoTemp();
        if (LcmFeature.SUPPORT_AUTO_EYE_CCT.booleanValue()) {
            this.mAutoColorTempController.updateDemoAutoCCT();
        }
    }

    public void onColorManageReset(int flag) {
        this.mColorModeController.onColorManageReset(flag);
        this.mColorTemperatureController.onColorManageReset(flag);
    }

    public void setAutoEyeCctEnabled(int enable) {
        if (this.mAutoColorTempController != null) {
            this.mAutoColorTempController.setAutoEyeCctEnabled(enable);
        }
    }

    public boolean isAutocctEnable() {
        if (this.mAutoColorTempController != null) {
            return this.mAutoColorTempController.isAccessiblityAutoEyeCctEnabled();
        }
        return false;
    }

    public boolean updateActivatedForAutoMode(Boolean activated) {
        if (this.mColorTemperatureController != null) {
            return this.mColorTemperatureController.updateActivatedForAutoMode(activated);
        }
        return activated.booleanValue();
    }

    public boolean setNightDisplayActivated(Boolean activated) {
        if (this.mColorTemperatureController != null) {
            return this.mColorTemperatureController.setNightDisplayActivated(activated);
        }
        return activated.booleanValue();
    }

    public boolean isNightDisplayActivated() {
        if (this.mColorTemperatureController != null) {
            return this.mColorTemperatureController.isNightDisplayActivated();
        }
        return true;
    }

    public float getReduceBrightFactor(int level) {
        if (this.mColorTemperatureController != null) {
            return this.mColorTemperatureController.mColorFactor.getReduceBrightFactor(level);
        }
        return 1.0f;
    }

    public boolean isActivatedSetting() {
        if (this.mColorTemperatureController != null) {
            return this.mColorTemperatureController.isActivatedSetting();
        }
        return false;
    }

    public void setEyeproActivatedSetting(boolean enable) {
        if (this.mColorTemperatureController != null) {
            this.mColorTemperatureController.setActivated(Boolean.valueOf(enable));
        }
    }

    public boolean setEyeProtection(int temperature) {
        if (!VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid())) {
            return false;
        }
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mColorTemperatureController != null) {
                return this.mColorTemperatureController.setEyeProtection(temperature);
            }
            return false;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public int getEyeProtection() {
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mColorTemperatureController != null) {
                return this.mColorTemperatureController.getEyeProtectionSetting();
            }
            Binder.restoreCallingIdentity(token);
            return 0;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public boolean setColorTemperature(int temperature) {
        if (!VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid())) {
            return false;
        }
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mColorTemperatureController != null) {
                return this.mColorTemperatureController.setColorTemp(temperature);
            }
            return false;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public int getColorTemperature() {
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mColorTemperatureController != null) {
                return this.mColorTemperatureController.getColorTemperatureSetting();
            }
            Binder.restoreCallingIdentity(token);
            return 0;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public boolean setEyeProtectionPreview(int temperature, boolean previewing) {
        if (!VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid())) {
            return false;
        }
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mColorTemperatureController != null) {
                return this.mColorTemperatureController.setEyeProtectionPreview(temperature, previewing);
            }
            return false;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public boolean setEyeProtectionEnabled(boolean enable) {
        if (!VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid())) {
            return false;
        }
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mColorTemperatureController != null) {
                return this.mColorTemperatureController.setEyeProtectionEnabled(enable);
            }
            return false;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public boolean setVicoSleepTempEnabled(boolean enable) {
        if (!VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid())) {
            return false;
        }
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mColorTemperatureController != null) {
                return this.mColorTemperatureController.setVicoSleepTempEnabled(enable);
            }
            return false;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public boolean setVicoTempMode(int vicomode) {
        if (!VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid())) {
            return false;
        }
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mColorTemperatureController != null) {
                return this.mColorTemperatureController.setVicoTempMode(vicomode);
            }
            return false;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public boolean isVicoSleepTempEnabled() {
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mColorTemperatureController != null) {
                return this.mColorTemperatureController.isVicoSleepTempEnabled();
            }
            Binder.restoreCallingIdentity(token);
            return false;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public boolean isVicoSleepTempEffect() {
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mColorTemperatureController != null) {
                return this.mColorTemperatureController.isVicoSleepTempEffect();
            }
            Binder.restoreCallingIdentity(token);
            return false;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public int getVicoTempMode() {
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mColorTemperatureController != null) {
                return this.mColorTemperatureController.getVicoTempMode();
            }
            Binder.restoreCallingIdentity(token);
            return 0;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public boolean setColorMode(int colorMode, int from) {
        if (!VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid())) {
            return false;
        }
        long token = Binder.clearCallingIdentity();
        try {
            return this.mColorModeController.setColorMode(colorMode, from);
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public int getColorMode() {
        long token = Binder.clearCallingIdentity();
        try {
            return this.mColorModeController.getColorMode();
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public boolean setDisplayColor(int color, int compositionColorMode) {
        if (!VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid())) {
            return false;
        }
        long token = Binder.clearCallingIdentity();
        try {
            return this.mColorModeController.setDisplayColor(color, compositionColorMode);
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public boolean isWideColorGamutSupport() {
        long token = Binder.clearCallingIdentity();
        try {
            return LcmFeature.BRIGHTNESS_POLICY_VERSION_2.equals(FtFeature.getFeatureAttribute("vivo.hardware.color.management", "version", "1.0"));
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public float getWindowBrightness(String name) {
        return 0.0f;
    }

    public void setWindowBrightness(String name, float brightness, int duration, int animationId, IWindowBrightnessCallback callback) throws PackageManager.NameNotFoundException {
        VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid());
    }

    public void cancelWindowBrightnessAnimation(String name) throws PackageManager.NameNotFoundException {
        VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid());
    }

    public void endWindowBrightnessAnimation(String name) throws PackageManager.NameNotFoundException {
        VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid());
    }

    public boolean setColorTemperatureCoordinate(float x, float y) {
        if (!VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid())) {
            return false;
        }
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mColorTemperatureController != null) {
                return this.mColorTemperatureController.setColorTemperatureCoordinate(x, y);
            }
            return false;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public float[] getColorTemperatureCoordinate() {
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mColorTemperatureController != null) {
                return this.mColorTemperatureController.getColorTemperatureCoordinate();
            }
            float[] coordinate = {-1.0f, -1.0f};
            return coordinate;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public boolean setColorTemperatureType(int type) {
        if (!VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid())) {
            return false;
        }
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mColorTemperatureController != null) {
                return this.mColorTemperatureController.setColorTemperatureType(type);
            }
            return false;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public int getColorTemperatureType() {
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mColorTemperatureController != null) {
                return this.mColorTemperatureController.getColorTemperatureType();
            }
            Binder.restoreCallingIdentity(token);
            return -1;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public boolean setPanelStateFromSDA(int state) {
        if (!VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid())) {
            return false;
        }
        long token = Binder.clearCallingIdentity();
        try {
            VSlog.d(TAG, "setPanelStateFromSDA: " + state);
            if (this.mVivoDispColor != null) {
                this.mVivoDispColor.setPanelStateFromSDA(state);
            }
            Binder.restoreCallingIdentity(token);
            return true;
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(token);
            throw th;
        }
    }

    public boolean isVdsColorManagementSupport() {
        boolean z = false;
        if (!VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid())) {
            return false;
        }
        long token = Binder.clearCallingIdentity();
        try {
            if (LcmProperty.mIsPhone) {
                if (LcmFeature.mSupportVdsColorManager && isWideColorGamutSupport()) {
                    z = true;
                }
                return z;
            }
            if (LcmFeature.mSupportVdsColorManager && !isWideColorGamutSupport()) {
                z = true;
            }
            return z;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (!DumpUtils.checkDumpPermission(this.mContext, TAG, pw)) {
            return;
        }
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mAutoColorTempController != null) {
                this.mAutoColorTempController.dump(fd, pw, args);
            }
            if (this.mPBTest != null) {
                this.mPBTest.dump(fd, pw, args);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public int[] getPersonalBrightnessTestPic(int testResult) {
        if (!VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid())) {
            int[] ret = {-1, -1};
            return ret;
        }
        long token = Binder.clearCallingIdentity();
        try {
            if (this.mPBTest != null) {
                int[] ret2 = this.mPBTest.getPersonalBrightnessTestPic(testResult);
                return ret2;
            }
            int[] ret3 = {-1, -1};
            return ret3;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }
}
