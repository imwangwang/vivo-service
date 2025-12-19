package com.android.server.display.common;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.provider.Settings;
import com.android.server.accessibility.VivoAccessibilityNotificationManagerImpl;
import com.android.server.display.color.ColorDisplayService;
import com.android.server.display.color.colormanager.VivoColorManagerService;
import com.android.server.display.color.colormanager.VivoColorTemperatureController;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.callback.ProcessStateListener;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.stream.Collectors;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class PersonalizedBrightnessTest implements ProcessStateListener, PackageActivityListener {
    private static final int HIGH_BALANCE = 1001;
    private static final int HIGH_NO_BALANCE = 1003;
    private static final int LOW_BALANCE = 1002;
    private static final int LOW_NO_BALANCE = 1004;
    private static final int MSG_HORIZONTAL = 0;
    private static final int MSG_INIT = -1;
    private static final int MSG_TEAEDOWN = -2;
    private static final int MSG_UNABLE_TO_JUDGE = 2;
    private static final int MSG_VERTICAL = 1;
    static final String TAG = "PersonalizedBrightnessTest";
    private static final int TEST_12CD = 2;
    private static final int TEST_18CD = 3;
    private static final int TEST_3CD = 0;
    private static final int TEST_6CD = 1;
    private static final int TEST_CD_SIZE = 7;
    private static final int TEST_CD_TYPE_SIZE = 4;
    private static final int TEST_STATE_HIGH = 2;
    private static final int TEST_STATE_LOW = 0;
    private static final int TEST_STATE_MIDDLE = 1;
    private static final int TEST_STATE_START = -1;
    private static final int TEST_TOTAL_MAX = 32;
    private static final String VIVO_PERSONALIZED_BRIGHTNESS_CASE = "vivo_personalized_brightness_case";
    private static final String VIVO_PERSONALIZED_BRIGHTNESS_ENABLE = "vivo_personalized_brightness_enable";
    private static final String VIVO_PERSONALIZED_BRIGHTNESS_SENSILEVEL = "vivo_personalized_brightness_sensilevel";
    private static volatile PersonalizedBrightnessTest mPersonalizedBrightnessTest = null;
    private ApplicationPackageObserver mAppObserver;
    private ColorDisplayService mColorDisplayService;
    private ContentObserver mContentObserver;
    private final Context mContext;
    private ArrayList<String> mSecureList;
    private ArrayList<String> mSystemList;
    private VivoColorManagerService mVivoColorManagerService;
    private boolean DEBUG = false;
    private boolean mBackupDisplaySetting = false;
    private boolean mIsTeardown = true;
    private int mColormode = 0;
    private boolean mInversionColorActivated = false;
    private boolean mEyeproActivated = false;
    private boolean mDaltonizerActivated = false;
    private boolean mReduceBrightActivated = false;
    private boolean mAutocctActivated = false;
    private boolean mVicoSleepActivated = false;
    private float mCTcoordinateX = 0.0f;
    private float mCTcoordinateY = 0.0f;
    private int mTestingColormode = 0;
    private boolean mTestingInversionColorActivated = false;
    private boolean mTestingEyeproActivated = false;
    private boolean mTestingDaltonizerActivated = false;
    private boolean mTestingReduceBrightActivated = false;
    private boolean mTestingAutocctActivated = false;
    private boolean mTestingVicoSleepActivated = false;
    private float mTestingCTcoordinateX = 0.0f;
    private float mTestingCTcoordinateY = 0.0f;
    private int[] m18Array = {1, 8};
    private int[] m310Array = {3, 10};
    private int[] m512Array = {5, 12};
    private int[] mRandomIDArray = new int[60];
    private int[] mRandomStartIDArray = new int[12];
    private int[] mFailStateArray = new int[4];
    private HashMap<Integer, Integer> mPicMap = new HashMap<>();
    private HashMap<Integer, Integer> mAllContrastFailMap = new HashMap<>();
    private int mCurExpectedTestResult = 0;
    private int mCurExpectedTestPicID = 1;
    private int mCurTestState = -1;
    private int mCurTestCD = 0;
    private int mCurFormalIndex = 0;
    private int mCurTestProgress = 0;
    private float[] m3cdContrastSensitivity = {1.0f, 1.15f, 1.35f, 1.46f, 1.6f, 1.82f, 2.0f, 2.3f};
    private float[] m6cdContrastSensitivity = {1.0f, 1.15f, 1.35f, 1.46f, 1.6f, 1.82f, 2.0f, 2.3f};
    private float[] m12cdContrastSensitivity = {0.7f, 0.85f, 1.0f, 1.15f, 1.35f, 1.46f, 1.6f, 1.82f};
    private float[] m18cdContrastSensitivity = {0.52f, 0.7f, 0.85f, 1.0f, 1.15f, 1.35f, 1.46f, 1.6f};
    private int[] mLowArray = {0, 1, 2, 7, 8, 9};
    private int[] mMiddleArray = {2, 3, 4, 9, 10, 11};
    private int[] mHighArray = {4, 5, 6, 11, 12, 13};

    private PersonalizedBrightnessTest(Context context, VivoColorManagerService vivoColorManagerService, ColorDisplayService colorDisplayService) {
        int i;
        Handler handler = null;
        this.mVivoColorManagerService = null;
        this.mColorDisplayService = null;
        this.mAppObserver = null;
        this.mContext = context;
        this.mVivoColorManagerService = vivoColorManagerService;
        this.mColorDisplayService = colorDisplayService;
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(handler) { // from class: com.android.server.display.common.PersonalizedBrightnessTest.1
                /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
                /* JADX WARN: Removed duplicated region for block: B:38:0x0092  */
                @Override // android.database.ContentObserver
                /*
                    Code decompiled incorrectly, please refer to instructions dump.
                    To view partially-correct code enable 'Show inconsistent code' option in preferences
                */
                public void onChange(boolean r8, android.net.Uri r9) {
                    /*
                        Method dump skipped, instructions count: 614
                        To view this dump change 'Code comments level' option to 'DEBUG'
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.common.PersonalizedBrightnessTest.AnonymousClass1.onChange(boolean, android.net.Uri):void");
                }
            };
        }
        this.mAppObserver = ApplicationPackageObserver.getInstance(this.mContext);
        for (int i2 = 0; i2 < 56; i2++) {
            HashMap<Integer, Integer> map = this.mPicMap;
            Integer numValueOf = Integer.valueOf(i2);
            if ((i2 / 7) % 2 == 0) {
                i = 0;
            } else {
                i = 1;
            }
            map.put(numValueOf, Integer.valueOf(i));
        }
        for (int i3 = 0; i3 < 28; i3++) {
            this.mAllContrastFailMap.put(Integer.valueOf(i3), 0);
        }
        if (this.DEBUG) {
            VSlog.d(TAG, this.mPicMap.toString());
            VSlog.d(TAG, this.mAllContrastFailMap.toString());
        }
        this.mSecureList = new ArrayList<>();
        this.mSystemList = new ArrayList<>();
        this.mSecureList.add(VivoColorTemperatureController.VIVO_VICO_SLEEP_COLOR_TEMPERATURE);
        this.mSecureList.add(VivoColorTemperatureController.VIVO_COLOR_TEMPERATURE_COORDINATE_X);
        this.mSecureList.add(VivoColorTemperatureController.VIVO_COLOR_TEMPERATURE_COORDINATE_Y);
        this.mSecureList.add("night_display_activated");
        this.mSecureList.add(VivoAccessibilityNotificationManagerImpl.REDUCE_BRIGHT_COLORS_ACTIVATED);
        this.mSecureList.add("accessibility_display_daltonizer_enabled");
        this.mSecureList.add("accessibility_display_inversion_enabled");
        this.mSystemList.add(VivoColorTemperatureController.VIVO_DISPLAY_COLOR_MODE_SETTING);
        this.mSystemList.add(VivoColorTemperatureController.VIVO_AUTO_EYE_CCT_ENABLE);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerDispColorContentObserver() {
        ContentResolver cr = this.mContext.getContentResolver();
        Iterator<String> it = this.mSecureList.iterator();
        while (it.hasNext()) {
            String secureName = it.next();
            cr.registerContentObserver(Settings.Secure.getUriFor(secureName), false, this.mContentObserver, -2);
        }
        Iterator<String> it2 = this.mSystemList.iterator();
        while (it2.hasNext()) {
            String sysName = it2.next();
            cr.registerContentObserver(Settings.System.getUriFor(sysName), false, this.mContentObserver, -2);
        }
    }

    public static PersonalizedBrightnessTest getInstance(Context context, VivoColorManagerService vivoColorManagerService, ColorDisplayService colorDisplayService) {
        PersonalizedBrightnessTest personalizedBrightnessTest;
        synchronized (PersonalizedBrightnessTest.class) {
            if (mPersonalizedBrightnessTest == null) {
                mPersonalizedBrightnessTest = new PersonalizedBrightnessTest(context, vivoColorManagerService, colorDisplayService);
            }
            personalizedBrightnessTest = mPersonalizedBrightnessTest;
        }
        return personalizedBrightnessTest;
    }

    public int[] getPersonalBrightnessTestPic(int testResult) {
        int[] ret = {0, 0};
        switch (testResult) {
            case -2:
                tearDown();
                ret[0] = -1;
                break;
            case -1:
                ret[0] = initPersonalBrightnessTest();
                break;
            case 0:
            case 1:
            case 2:
                ret[0] = getPersonalBrightTestPicInternal(testResult);
                break;
        }
        ret[1] = (int) Math.round((this.mCurTestProgress * 100.0d) / 32.0d);
        if (this.DEBUG) {
            VSlog.d(TAG, "mAllContrastFailMap = " + this.mAllContrastFailMap.toString());
            VSlog.d(TAG, "mFailStateArray = " + Arrays.toString(this.mFailStateArray));
        }
        VSlog.d(TAG, "mCurExpectedTestResult = " + this.mCurExpectedTestResult + ", mCurExpectedTestPicID = " + this.mCurExpectedTestPicID + ", mCurTestState = " + this.mCurTestState + ", mCurTestCD = " + this.mCurTestCD + ", mCurFormalIndex = " + this.mCurFormalIndex);
        VSlog.d(TAG, "getPersonalBrightnessTestPic ret=" + ret[0] + VivoWmsFoldUiUtil.COLON_SEPARATOR + ret[1]);
        return ret;
    }

    private int getPersonalBrightTestPicInternal(int testResult) {
        boolean isTestPass = false;
        if (this.mCurTestCD < 4) {
            if (testResult == this.mCurExpectedTestResult) {
                isTestPass = true;
            }
            if (this.mCurTestState != -1) {
                if (!isTestPass) {
                    int conIndex = (this.mCurExpectedTestPicID % 7) + (this.mCurTestCD * 7);
                    this.mAllContrastFailMap.put(Integer.valueOf(conIndex), Integer.valueOf(this.mAllContrastFailMap.get(Integer.valueOf(conIndex)).intValue() + 1));
                }
                this.mCurExpectedTestPicID = getFormalTestPicID();
                this.mCurExpectedTestResult = getPicResultFromKey(this.mCurExpectedTestPicID);
            } else if (isTestPass) {
                if (this.mCurExpectedTestPicID != this.m18Array[0] + (this.mCurTestCD * 14) && this.mCurExpectedTestPicID != this.m18Array[1] + (this.mCurTestCD * 14)) {
                    if (this.mCurExpectedTestPicID != this.m310Array[0] + (this.mCurTestCD * 14) && this.mCurExpectedTestPicID != this.m310Array[1] + (this.mCurTestCD * 14)) {
                        if (this.mCurExpectedTestPicID == this.m512Array[0] + (this.mCurTestCD * 14) || this.mCurExpectedTestPicID == this.m512Array[1] + (this.mCurTestCD * 14)) {
                            this.mCurTestState = 2;
                            this.mFailStateArray[this.mCurTestCD] = this.mCurTestState;
                            this.mCurFormalIndex = 0;
                            this.mCurExpectedTestPicID = getFormalTestPicID();
                            this.mCurExpectedTestResult = getPicResultFromKey(this.mCurExpectedTestPicID);
                            this.mCurTestProgress = (this.mCurTestCD * 8) + 3;
                        }
                    } else {
                        this.mCurExpectedTestPicID = this.mRandomStartIDArray[(this.mCurTestCD * 3) + 2];
                        this.mCurExpectedTestResult = getPicResultFromKey(this.mCurExpectedTestPicID);
                        this.mCurTestProgress = (this.mCurTestCD * 8) + 2;
                    }
                } else {
                    this.mCurExpectedTestPicID = this.mRandomStartIDArray[(this.mCurTestCD * 3) + 1];
                    this.mCurExpectedTestResult = getPicResultFromKey(this.mCurExpectedTestPicID);
                    this.mCurTestProgress = (this.mCurTestCD * 8) + 1;
                }
            } else {
                if (this.mCurExpectedTestPicID != this.m18Array[0] + (this.mCurTestCD * 14) && this.mCurExpectedTestPicID != this.m18Array[1] + (this.mCurTestCD * 14)) {
                    if (this.mCurExpectedTestPicID != this.m310Array[0] + (this.mCurTestCD * 14) && this.mCurExpectedTestPicID != this.m310Array[1] + (this.mCurTestCD * 14)) {
                        if (this.mCurExpectedTestPicID == this.m512Array[0] + (this.mCurTestCD * 14) || this.mCurExpectedTestPicID == this.m512Array[1] + (this.mCurTestCD * 14)) {
                            this.mCurTestState = 1;
                            this.mFailStateArray[this.mCurTestCD] = this.mCurTestState;
                            this.mCurFormalIndex = 0;
                            this.mAllContrastFailMap.put(Integer.valueOf((this.mCurTestCD * 7) + 5), Integer.valueOf(this.mAllContrastFailMap.get(Integer.valueOf((this.mCurTestCD * 7) + 5)).intValue() + 1));
                            this.mCurExpectedTestPicID = getFormalTestPicID();
                            this.mCurExpectedTestResult = getPicResultFromKey(this.mCurExpectedTestPicID);
                        }
                    } else {
                        this.mCurTestState = 0;
                        this.mFailStateArray[this.mCurTestCD] = this.mCurTestState;
                        this.mCurFormalIndex = 0;
                        this.mAllContrastFailMap.put(Integer.valueOf((this.mCurTestCD * 7) + 3), Integer.valueOf(this.mAllContrastFailMap.get(Integer.valueOf((this.mCurTestCD * 7) + 3)).intValue() + 1));
                        this.mCurExpectedTestPicID = getFormalTestPicID();
                        this.mCurExpectedTestResult = getPicResultFromKey(this.mCurExpectedTestPicID);
                    }
                } else {
                    this.mCurTestState = 0;
                    this.mFailStateArray[this.mCurTestCD] = this.mCurTestState;
                    this.mCurFormalIndex = 0;
                    this.mAllContrastFailMap.put(Integer.valueOf((this.mCurTestCD * 7) + 1), Integer.valueOf(this.mAllContrastFailMap.get(Integer.valueOf((this.mCurTestCD * 7) + 1)).intValue() + 1));
                    this.mCurExpectedTestPicID = getFormalTestPicID();
                    this.mCurExpectedTestResult = getPicResultFromKey(this.mCurExpectedTestPicID);
                }
                this.mCurTestProgress = (this.mCurTestCD * 8) + 3;
            }
            int picID = this.mCurExpectedTestPicID;
            return picID;
        }
        int picID2 = getPersonalBrightType();
        return picID2;
    }

    private int getFormalTestPicID() {
        int picID = 0;
        if (this.mCurFormalIndex < 5) {
            picID = this.mRandomIDArray[(this.mCurTestState * 5) + (this.mCurTestCD * 5 * 3) + this.mCurFormalIndex];
        } else if (this.mCurFormalIndex == 5) {
            if (this.mCurTestCD < 3) {
                picID = this.mRandomStartIDArray[(this.mCurTestCD + 1) * 3];
            } else {
                picID = getPersonalBrightType();
            }
        }
        this.mCurTestProgress = (this.mCurTestCD * 8) + 3 + this.mCurFormalIndex;
        this.mCurFormalIndex++;
        if (this.mCurFormalIndex > 5) {
            this.mCurTestState = -1;
            this.mCurFormalIndex = 0;
            this.mCurTestCD++;
        }
        return picID;
    }

    private int getPersonalBrightType() {
        int ret;
        int cd3Level = getContrastTestResultLevel(this.mFailStateArray[0], 0);
        int cd6Level = getContrastTestResultLevel(this.mFailStateArray[1], 1);
        int cd12Level = getContrastTestResultLevel(this.mFailStateArray[2], 2);
        int cd18Level = getContrastTestResultLevel(this.mFailStateArray[3], 3);
        VSlog.d(TAG, "cd3Level = " + cd3Level + ", cd6Level = " + cd6Level + ", cd12Level = " + cd12Level + ", cd18Level = " + cd18Level);
        float cd3Sensitivity = this.m3cdContrastSensitivity[cd3Level];
        float cd6Sensitivity = this.m6cdContrastSensitivity[cd6Level];
        float cd12Sensitivity = this.m12cdContrastSensitivity[cd12Level];
        float cd18Sensitivity = this.m18cdContrastSensitivity[cd18Level];
        float averageSensitivity = (((cd3Sensitivity + cd6Sensitivity) + cd12Sensitivity) + cd18Sensitivity) / 4.0f;
        if ((cd3Level > 3 || cd3Level < 0 || cd6Level > 3 || cd6Level < 0 || cd12Level > 3 || cd12Level < 0 || cd18Level > 3 || cd18Level < 0) && ((cd3Level > 4 || cd3Level < 1 || cd6Level > 4 || cd6Level < 1 || cd12Level > 4 || cd12Level < 1 || cd18Level > 4 || cd18Level < 1) && ((cd3Level > 5 || cd3Level < 2 || cd6Level > 5 || cd6Level < 2 || cd12Level > 5 || cd12Level < 2 || cd18Level > 5 || cd18Level < 2) && ((cd3Level > 6 || cd3Level < 3 || cd6Level > 6 || cd6Level < 3 || cd12Level > 6 || cd12Level < 3 || cd18Level > 6 || cd18Level < 3) && (cd3Level > 7 || cd3Level < 5 || cd6Level > 7 || cd6Level < 5 || cd12Level > 7 || cd12Level < 5 || cd18Level > 7 || cd18Level < 5))))) {
            if (averageSensitivity >= 1.43d) {
                ret = 1003;
            } else {
                ret = 1004;
            }
        } else if (averageSensitivity >= 1.43d) {
            ret = 1001;
        } else {
            ret = 1002;
        }
        setPersonalBrightSettingsEnable(true);
        setPersonalBrightSettingsCase(ret);
        StringBuilder levelString = new StringBuilder();
        levelString.append(cd3Level).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(cd6Level).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(cd12Level).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(cd18Level);
        setSensitivityLevel(levelString.toString());
        return ret;
    }

    private int getContrastTestResultLevel(int state, int cd) {
        int[] failCountArray = new int[3];
        int contrastResultLevel = 0;
        for (int i = 0; i < 3; i++) {
            switch (state) {
                case 0:
                    failCountArray[i] = this.mAllContrastFailMap.get(Integer.valueOf(this.mLowArray[i] + (cd * 7))).intValue();
                    break;
                case 1:
                    failCountArray[i] = this.mAllContrastFailMap.get(Integer.valueOf(this.mMiddleArray[i] + (cd * 7))).intValue();
                    break;
                case 2:
                    failCountArray[i] = this.mAllContrastFailMap.get(Integer.valueOf(this.mHighArray[i] + (cd * 7))).intValue();
                    break;
            }
        }
        if (failCountArray[0] == 2) {
            contrastResultLevel = -1;
        } else if (failCountArray[0] == 1) {
            if (failCountArray[1] == 2) {
                contrastResultLevel = -1;
            } else if (failCountArray[2] == 0) {
                contrastResultLevel = 2;
            } else if (failCountArray[1] == 1) {
                contrastResultLevel = -1;
            } else {
                contrastResultLevel = 1;
            }
        } else if (failCountArray[0] == 0) {
            if (failCountArray[1] < 2) {
                if (failCountArray[2] == 0) {
                    contrastResultLevel = 2;
                } else if (failCountArray[1] == 1) {
                    contrastResultLevel = 0;
                } else {
                    contrastResultLevel = 1;
                }
            } else {
                contrastResultLevel = 0;
            }
        }
        VSlog.d(TAG, "failCountArray = " + Arrays.toString(failCountArray));
        return (state * 2) + contrastResultLevel + 1;
    }

    private int initPersonalBrightnessTest() {
        int randomLowID;
        int randomMiddleID;
        int randomHighID;
        backupDisplaySetting();
        this.mAppObserver.registerProcessStateListener(this);
        this.mAppObserver.registerListener(this);
        this.mColorDisplayService.mHandler.postDelayed(new Runnable() { // from class: com.android.server.display.common.PersonalizedBrightnessTest.2
            @Override // java.lang.Runnable
            public void run() {
                PersonalizedBrightnessTest.this.registerDispColorContentObserver();
            }
        }, 100L);
        this.mIsTeardown = false;
        for (int i = 0; i < 4; i++) {
            ArrayList<Integer> low = new ArrayList<>((Collection<? extends Integer>) Arrays.stream(this.mLowArray).boxed().collect(Collectors.toList()));
            ArrayList<Integer> middle = new ArrayList<>((Collection<? extends Integer>) Arrays.stream(this.mMiddleArray).boxed().collect(Collectors.toList()));
            ArrayList<Integer> high = new ArrayList<>((Collection<? extends Integer>) Arrays.stream(this.mHighArray).boxed().collect(Collectors.toList()));
            if (((int) (Math.random() * 2.0d)) != 0) {
                randomLowID = this.m18Array[1];
            } else {
                randomLowID = this.m18Array[0];
            }
            this.mRandomStartIDArray[i * 3] = (i * 14) + randomLowID;
            if (this.DEBUG) {
                VSlog.d(TAG, low.toString());
            }
            low.remove(new Integer(randomLowID));
            if (this.DEBUG) {
                VSlog.d(TAG, low.toString());
            }
            Collections.shuffle(low);
            if (this.DEBUG) {
                VSlog.d(TAG, low.toString());
            }
            for (int j = 0; j < 5; j++) {
                this.mRandomIDArray[(i * 15) + j] = low.get(j).intValue() + (i * 14);
            }
            if (this.DEBUG) {
                VSlog.d(TAG, "low end randomLowID=" + randomLowID);
            }
            if (((int) (Math.random() * 2.0d)) != 0) {
                randomMiddleID = this.m310Array[1];
            } else {
                randomMiddleID = this.m310Array[0];
            }
            this.mRandomStartIDArray[(i * 3) + 1] = (i * 14) + randomMiddleID;
            if (this.DEBUG) {
                VSlog.d(TAG, middle.toString());
            }
            middle.remove(new Integer(randomMiddleID));
            if (this.DEBUG) {
                VSlog.d(TAG, middle.toString());
            }
            Collections.shuffle(middle);
            if (this.DEBUG) {
                VSlog.d(TAG, middle.toString());
            }
            for (int j2 = 0; j2 < 5; j2++) {
                this.mRandomIDArray[(i * 15) + 5 + j2] = middle.get(j2).intValue() + (i * 14);
            }
            if (this.DEBUG) {
                VSlog.d(TAG, "middle end randomMiddleID=" + randomMiddleID);
            }
            if (((int) (Math.random() * 2.0d)) != 0) {
                randomHighID = this.m512Array[1];
            } else {
                randomHighID = this.m512Array[0];
            }
            this.mRandomStartIDArray[(i * 3) + 2] = (i * 14) + randomHighID;
            if (this.DEBUG) {
                VSlog.d(TAG, high.toString());
            }
            high.remove(new Integer(randomHighID));
            if (this.DEBUG) {
                VSlog.d(TAG, high.toString());
            }
            Collections.shuffle(high);
            if (this.DEBUG) {
                VSlog.d(TAG, high.toString());
            }
            for (int j3 = 0; j3 < 5; j3++) {
                this.mRandomIDArray[(i * 15) + 10 + j3] = high.get(j3).intValue() + (i * 14);
            }
            if (this.DEBUG) {
                VSlog.d(TAG, "high end randomHighID=" + randomHighID);
            }
        }
        if (this.DEBUG) {
            VSlog.d(TAG, "all end mRandomIDArray=" + Arrays.toString(this.mRandomIDArray));
            VSlog.d(TAG, "all end mRandomStartIDArray=" + Arrays.toString(this.mRandomStartIDArray));
        }
        this.mCurExpectedTestResult = getPicResultFromKey(this.mRandomStartIDArray[0]);
        this.mCurExpectedTestPicID = this.mRandomStartIDArray[0];
        this.mCurTestState = -1;
        this.mCurTestCD = 0;
        this.mCurFormalIndex = 0;
        this.mCurTestProgress = 0;
        Arrays.fill(this.mFailStateArray, 0);
        for (int i2 = 0; i2 < 28; i2++) {
            this.mAllContrastFailMap.put(Integer.valueOf(i2), 0);
        }
        return this.mCurExpectedTestPicID;
    }

    private void tearDown() {
        if (this.mContentObserver != null) {
            this.mContext.getContentResolver().unregisterContentObserver(this.mContentObserver);
        }
        this.mAppObserver.unregisterProcessStateListener(this);
        this.mAppObserver.unregisterListener(this);
        recoverDisplaySetting();
        this.mIsTeardown = true;
    }

    private int getPicResultFromKey(int key) {
        if (key < 0 || key >= this.mPicMap.size()) {
            return 0;
        }
        int res = this.mPicMap.get(Integer.valueOf(key)).intValue();
        return res;
    }

    private String getSensitivityLevel() {
        return Settings.System.getStringForUser(this.mContext.getContentResolver(), VIVO_PERSONALIZED_BRIGHTNESS_SENSILEVEL, -2);
    }

    private boolean setSensitivityLevel(String level) {
        return Settings.System.putStringForUser(this.mContext.getContentResolver(), VIVO_PERSONALIZED_BRIGHTNESS_SENSILEVEL, level, -2);
    }

    private boolean isPersonalBrightSettingsEnabled() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_PERSONALIZED_BRIGHTNESS_ENABLE, 0, -2) != 0;
    }

    private boolean setPersonalBrightSettingsEnable(boolean z) {
        boolean zPutIntForUser = Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_PERSONALIZED_BRIGHTNESS_ENABLE, z ? 1 : 0, -2);
        VSlog.d(TAG, "setPersonalBrightSettingsEnable enable = " + z + (zPutIntForUser ? " success" : " fail"));
        return zPutIntForUser;
    }

    private int getPersonalBrightSettingsCase() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_PERSONALIZED_BRIGHTNESS_CASE, -1, -2);
    }

    private boolean setPersonalBrightSettingsCase(int caseid) {
        boolean success = Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_PERSONALIZED_BRIGHTNESS_CASE, caseid, -2);
        VSlog.d(TAG, "setPersonalBrightSettingsCase caseid = " + caseid + (success ? " success" : " fail"));
        return success;
    }

    @Override // com.android.server.display.common.callback.ProcessStateListener
    public void onProcessDied(String packageName, String processName) {
        if ("com.android.settings".equals(packageName)) {
            tearDown();
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundPackageChanged(String name) {
        if ("com.android.settings".equals(name)) {
            backupDisplaySetting();
            this.mColorDisplayService.mHandler.postDelayed(new Runnable() { // from class: com.android.server.display.common.PersonalizedBrightnessTest.3
                @Override // java.lang.Runnable
                public void run() {
                    PersonalizedBrightnessTest.this.registerDispColorContentObserver();
                }
            }, 100L);
        } else {
            if (this.mContentObserver != null) {
                this.mContext.getContentResolver().unregisterContentObserver(this.mContentObserver);
            }
            recoverDisplaySetting();
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundActivityChanged(String name, int state) {
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onSplitModeChanged(boolean isSplitMode) {
    }

    private void recoverDisplaySetting() {
        VSlog.d(TAG, "recoverDisplaySetting mBackupDisplaySetting = " + this.mBackupDisplaySetting);
        if (this.mBackupDisplaySetting) {
            this.mBackupDisplaySetting = false;
            VSlog.d(TAG, " mColormode=" + this.mColormode + " mInversionColorActivated=" + this.mInversionColorActivated + " mEyeproActivated=" + this.mEyeproActivated + " mDaltonizerActivated=" + this.mDaltonizerActivated + " mReduceBrightActivated=" + this.mReduceBrightActivated + " mAutocctActivated=" + this.mAutocctActivated + " mVicoSleepActivated=" + this.mVicoSleepActivated + " mCTcoordinateX=" + this.mCTcoordinateX + " mCTcoordinateY=" + this.mCTcoordinateY);
            this.mVivoColorManagerService.setColorMode(this.mColormode, 0);
            setInversionColorEnabled(this.mInversionColorActivated);
            this.mVivoColorManagerService.setEyeproActivatedSetting(this.mEyeproActivated);
            setAccessiblityDaltonizerEnable(this.mDaltonizerActivated);
            setReduceBrightEnable(this.mReduceBrightActivated);
            this.mVivoColorManagerService.setAutoEyeCctEnabled(this.mAutocctActivated ? 1 : 0);
            this.mVivoColorManagerService.setVicoSleepTempEnabled(this.mVicoSleepActivated);
            this.mVivoColorManagerService.setColorTemperatureCoordinate(this.mCTcoordinateX, this.mCTcoordinateY);
        }
    }

    private void backupDisplaySetting() {
        VSlog.d(TAG, "backupDisplaySetting mBackupDisplaySetting = " + this.mBackupDisplaySetting);
        if (!this.mBackupDisplaySetting) {
            this.mBackupDisplaySetting = true;
            this.mColormode = this.mVivoColorManagerService.getColorMode();
            this.mInversionColorActivated = isInversionColorEnabled();
            this.mEyeproActivated = this.mVivoColorManagerService.isActivatedSetting();
            this.mDaltonizerActivated = isAccessiblityDaltonizerEnabled();
            this.mReduceBrightActivated = isReduceBrightEnabled();
            this.mAutocctActivated = this.mVivoColorManagerService.isAutocctEnable();
            this.mVicoSleepActivated = this.mVivoColorManagerService.isVicoSleepTempEnabled();
            float[] colorTemperatureCoordinate = this.mVivoColorManagerService.getColorTemperatureCoordinate();
            this.mCTcoordinateX = colorTemperatureCoordinate[0];
            this.mCTcoordinateY = colorTemperatureCoordinate[1];
            VSlog.d(TAG, " mColormode=" + this.mColormode + " mInversionColorActivated=" + this.mInversionColorActivated + " mEyeproActivated=" + this.mEyeproActivated + " mDaltonizerActivated=" + this.mDaltonizerActivated + " mReduceBrightActivated=" + this.mReduceBrightActivated + " mAutocctActivated=" + this.mAutocctActivated + " mVicoSleepActivated=" + this.mVicoSleepActivated + " mCTcoordinateX=" + this.mCTcoordinateX + " mCTcoordinateY=" + this.mCTcoordinateY);
            VSlog.d(TAG, "backupDisplaySetting mIsTeardown = " + this.mIsTeardown);
            if (!this.mIsTeardown) {
                if (this.mColormode != 1) {
                    this.mVivoColorManagerService.setColorMode(this.mTestingColormode, 0);
                }
                if (this.mInversionColorActivated) {
                    setInversionColorEnabled(this.mTestingInversionColorActivated);
                }
                if (this.mEyeproActivated) {
                    this.mVivoColorManagerService.setEyeproActivatedSetting(this.mTestingEyeproActivated);
                }
                if (this.mDaltonizerActivated) {
                    setAccessiblityDaltonizerEnable(this.mTestingDaltonizerActivated);
                }
                if (this.mReduceBrightActivated) {
                    setReduceBrightEnable(this.mTestingReduceBrightActivated);
                }
                if (this.mAutocctActivated) {
                    this.mVivoColorManagerService.setAutoEyeCctEnabled(this.mTestingAutocctActivated ? 1 : 0);
                }
                if (this.mVicoSleepActivated) {
                    this.mVivoColorManagerService.setVicoSleepTempEnabled(this.mTestingVicoSleepActivated);
                }
                if (this.mCTcoordinateX != 0.0f || this.mCTcoordinateY != 0.0f) {
                    this.mVivoColorManagerService.setColorTemperatureCoordinate(this.mTestingCTcoordinateX, this.mTestingCTcoordinateY);
                }
            } else {
                this.mTestingColormode = 1;
                this.mTestingInversionColorActivated = false;
                this.mTestingEyeproActivated = false;
                this.mTestingDaltonizerActivated = false;
                this.mTestingReduceBrightActivated = false;
                this.mTestingAutocctActivated = false;
                this.mTestingVicoSleepActivated = false;
                this.mTestingCTcoordinateX = 0.0f;
                this.mTestingCTcoordinateY = 0.0f;
                this.mVivoColorManagerService.setColorMode(1, 0);
                setInversionColorEnabled(false);
                this.mVivoColorManagerService.setEyeproActivatedSetting(false);
                setAccessiblityDaltonizerEnable(false);
                setReduceBrightEnable(false);
                this.mVivoColorManagerService.setAutoEyeCctEnabled(0);
                this.mVivoColorManagerService.setVicoSleepTempEnabled(false);
                this.mVivoColorManagerService.setColorTemperatureCoordinate(0.0f, 0.0f);
            }
            VSlog.d(TAG, " mTestingColormode=" + this.mTestingColormode + " mTestingInversionColorActivated=" + this.mTestingInversionColorActivated + " mTestingEyeproActivated=" + this.mTestingEyeproActivated + " mTestingDaltonizerActivated=" + this.mTestingDaltonizerActivated + " mTestingReduceBrightActivated=" + this.mTestingReduceBrightActivated + " mTestingAutocctActivated=" + this.mTestingAutocctActivated + " mTestingVicoSleepActivated=" + this.mTestingVicoSleepActivated + " mTestingCTcoordinateX=" + this.mTestingCTcoordinateX + " mTestingCTcoordinateY=" + this.mTestingCTcoordinateY);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isReduceBrightEnabled() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VivoAccessibilityNotificationManagerImpl.REDUCE_BRIGHT_COLORS_ACTIVATED, 0, -2) != 0;
    }

    private void setReduceBrightEnable(boolean z) {
        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), VivoAccessibilityNotificationManagerImpl.REDUCE_BRIGHT_COLORS_ACTIVATED, z ? 1 : 0, -2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isAccessiblityDaltonizerEnabled() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "accessibility_display_daltonizer_enabled", 0, -2) != 0;
    }

    private void setAccessiblityDaltonizerEnable(boolean z) {
        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "accessibility_display_daltonizer_enabled", z ? 1 : 0, -2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isInversionColorEnabled() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "accessibility_display_inversion_enabled", 0, -2) != 0;
    }

    private void setInversionColorEnabled(boolean z) {
        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "accessibility_display_inversion_enabled", z ? 1 : 0, -2);
    }

    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (args.length >= 1 && "--pbtdebug".equals(args[0])) {
            this.DEBUG = Boolean.parseBoolean(args[1]);
        }
    }
}
