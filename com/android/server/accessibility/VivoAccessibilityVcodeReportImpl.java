package com.android.server.accessibility;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.provider.Settings;
import android.text.TextUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/* loaded from: classes.dex */
public class VivoAccessibilityVcodeReportImpl {
    private static final String EVENT_ID_DALTONIZER = "F646|10005";
    private static final String EVENT_ID_ENABLED_SERVICES = "F646|10010";
    private static final String EVENT_ID_INTERACTIVE_UI_TIMEOUT_MS = "F646|10008";
    private static final String EVENT_ID_INVERSION = "F646|10006";
    private static final String EVENT_ID_LONG_PRESS_TIMEOUT = "F646|10007";
    private static final String EVENT_ID_TALKBACK_DURATION = "F646|10004";
    private static final String MODULE_ID = "F646";
    private static final String SHORCUT_COLOR_INVERSION = "com.android.server.accessibility/ColorInversion";
    private static final String SHORCUT_DALTONIZER = "com.android.server.accessibility/Daltonizer";
    private static final String TAG = "VivoAccessibilityVcodeReportImpl";
    private static final String TALKBACE_SERVICES = "TalkBackService";
    private static final String VIVO_REPORT_TALKBACK = "vivo_report_talkback";
    private AlarmManager mAlarmManager;
    private Context mContext;
    private int mCurrentUserId = 0;
    private String mPreEnableService;
    private String mPreEnableShorcut;
    private long mTalkbackStartTime;

    public VivoAccessibilityVcodeReportImpl(Context context, Handler handler) {
        this.mContext = context;
        new AccessibilityVcodeReportContentObserver(handler).register(this.mContext.getContentResolver());
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(VIVO_REPORT_TALKBACK);
        this.mContext.registerReceiver(new AccessibilityReportTalkbackReceiver(), intentFilter, 4);
        this.mAlarmManager = (AlarmManager) this.mContext.getSystemService("alarm");
        this.mAlarmManager.setRepeating(1, System.currentTimeMillis(), 43200000L, getPendingIntent(VIVO_REPORT_TALKBACK));
    }

    private final class AccessibilityVcodeReportContentObserver extends ContentObserver {
        private final Uri mAccessibilityButtonTargetsUri;
        private final Uri mAccessibilityShortTargetsUri;
        private final Uri mDisplayDaltonizer;
        private final Uri mDisplayInversion;
        private final Uri mDltonizerMode;
        private final Uri mLongPress;
        private final Uri mTalkbackService;
        private final Uri mUserInteractiveUiTimeoutUri;

        public AccessibilityVcodeReportContentObserver(Handler handler) {
            super(handler);
            this.mAccessibilityButtonTargetsUri = Settings.Secure.getUriFor("accessibility_button_targets");
            this.mAccessibilityShortTargetsUri = Settings.Secure.getUriFor("accessibility_shortcut_target_service");
            this.mUserInteractiveUiTimeoutUri = Settings.Secure.getUriFor("accessibility_interactive_ui_timeout_ms");
            this.mDisplayDaltonizer = Settings.Secure.getUriFor("accessibility_display_daltonizer_enabled");
            this.mDisplayInversion = Settings.Secure.getUriFor("accessibility_display_inversion_enabled");
            this.mLongPress = Settings.Secure.getUriFor("long_press_timeout");
            this.mDltonizerMode = Settings.Secure.getUriFor("accessibility_display_daltonizer");
            this.mTalkbackService = Settings.Secure.getUriFor("enabled_accessibility_services");
        }

        public void register(ContentResolver contentResolver) {
            contentResolver.registerContentObserver(this.mAccessibilityButtonTargetsUri, false, this, -1);
            contentResolver.registerContentObserver(this.mAccessibilityShortTargetsUri, false, this, -1);
            contentResolver.registerContentObserver(this.mUserInteractiveUiTimeoutUri, false, this, -1);
            contentResolver.registerContentObserver(this.mDisplayDaltonizer, false, this, -1);
            contentResolver.registerContentObserver(this.mDisplayInversion, false, this, -1);
            contentResolver.registerContentObserver(this.mLongPress, false, this, -1);
            contentResolver.registerContentObserver(this.mTalkbackService, false, this, -1);
            contentResolver.registerContentObserver(this.mDltonizerMode, false, this, -1);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (this.mAccessibilityButtonTargetsUri.equals(uri)) {
                if (VivoAccessibilityVcodeReportImpl.this.needReportShorcutStatus(VivoAccessibilityVcodeReportImpl.SHORCUT_DALTONIZER)) {
                    VivoAccessibilityVcodeReportImpl.this.reportDisplayDaltonizer("accessibility_button_targets");
                } else if (VivoAccessibilityVcodeReportImpl.this.needReportShorcutStatus(VivoAccessibilityVcodeReportImpl.SHORCUT_COLOR_INVERSION)) {
                    VivoAccessibilityVcodeReportImpl.this.reportDisplayInversion("accessibility_button_targets");
                }
                VivoAccessibilityVcodeReportImpl.this.mPreEnableShorcut = VivoAccessibilityVcodeReportImpl.this.getShortCutAndButtonValue();
                return;
            }
            if (this.mAccessibilityShortTargetsUri.equals(uri)) {
                if (VivoAccessibilityVcodeReportImpl.this.needReportShorcutStatus(VivoAccessibilityVcodeReportImpl.SHORCUT_DALTONIZER)) {
                    VivoAccessibilityVcodeReportImpl.this.reportDisplayDaltonizer("accessibility_shortcut_target_service");
                } else if (VivoAccessibilityVcodeReportImpl.this.needReportShorcutStatus(VivoAccessibilityVcodeReportImpl.SHORCUT_COLOR_INVERSION)) {
                    VivoAccessibilityVcodeReportImpl.this.reportDisplayInversion("accessibility_shortcut_target_service");
                }
                VivoAccessibilityVcodeReportImpl.this.mPreEnableShorcut = VivoAccessibilityVcodeReportImpl.this.getShortCutAndButtonValue();
                return;
            }
            if (this.mUserInteractiveUiTimeoutUri.equals(uri)) {
                VivoAccessibilityVcodeReportImpl.this.reportInteractiveUiTimeout();
                return;
            }
            if (this.mDisplayDaltonizer.equals(uri)) {
                VivoAccessibilityVcodeReportImpl.this.reportDisplayDaltonizer("accessibility_display_daltonizer_enabled");
                return;
            }
            if (this.mDltonizerMode.equals(uri)) {
                VivoAccessibilityVcodeReportImpl.this.reportDisplayDaltonizer("accessibility_display_daltonizer");
                return;
            }
            if (this.mDisplayInversion.equals(uri)) {
                VivoAccessibilityVcodeReportImpl.this.reportDisplayInversion("accessibility_display_inversion_enabled");
            } else if (this.mLongPress.equals(uri)) {
                VivoAccessibilityVcodeReportImpl.this.reportLongPressTimeout();
            } else if (this.mTalkbackService.equals(uri)) {
                VivoAccessibilityVcodeReportImpl.this.reportTalkback();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reportDisplayDaltonizer(String keyName) {
        int colorValue;
        Map params = getCommomHashMap(keyName);
        int value = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "accessibility_display_daltonizer_enabled", 0, this.mCurrentUserId);
        int colorValue2 = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "accessibility_display_daltonizer", 12, this.mCurrentUserId);
        if (colorValue2 == 11) {
            colorValue = 2;
        } else if (colorValue2 == 12) {
            colorValue = 1;
        } else if (colorValue2 == 13) {
            colorValue = 3;
        } else if (colorValue2 == 0) {
            colorValue = 4;
        } else if (colorValue2 != 14) {
            colorValue = colorValue2;
        } else {
            colorValue = 5;
        }
        params.put("calibration_mode", "" + colorValue);
        params.put("calibration_sw", "" + value);
        params.put("shortcut_sw", getShotcutStatusByName(SHORCUT_DALTONIZER));
        VLog.d(TAG, "params =" + params);
        EventTransfer.getInstance().singleEvent(MODULE_ID, EVENT_ID_DALTONIZER, System.currentTimeMillis(), 0L, params);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reportDisplayInversion(String keyName) {
        Map params = getCommomHashMap(keyName);
        int value = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "accessibility_display_inversion_enabled", 0, this.mCurrentUserId);
        params.put("color_flip_sw", "" + value);
        params.put("shortcut_sw", getShotcutStatusByName(SHORCUT_COLOR_INVERSION));
        VLog.d(TAG, "params =" + params);
        EventTransfer.getInstance().singleEvent(MODULE_ID, EVENT_ID_INVERSION, System.currentTimeMillis(), 0L, params);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reportInteractiveUiTimeout() {
        String clickValue;
        Map params = getCommomHashMap("accessibility_non_interactive_ui_timeout_ms");
        int value = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "accessibility_non_interactive_ui_timeout_ms", 0, this.mCurrentUserId);
        if (value == 0) {
            clickValue = "0";
        } else if (value == 10000) {
            clickValue = "1";
        } else if (value == 30000) {
            clickValue = "2";
        } else if (value == 60000) {
            clickValue = "3";
        } else if (value != 120000) {
            clickValue = null;
        } else {
            clickValue = "4";
        }
        params.put("click_is", clickValue);
        VLog.d(TAG, "params =" + params);
        EventTransfer.getInstance().singleEvent(MODULE_ID, EVENT_ID_INTERACTIVE_UI_TIMEOUT_MS, System.currentTimeMillis(), 0L, params);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reportLongPressTimeout() {
        String clickValue;
        Map params = getCommomHashMap("long_press_timeout");
        int value = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "long_press_timeout", 0, this.mCurrentUserId);
        if (value == 400) {
            clickValue = "1";
        } else if (value == 1000) {
            clickValue = "2";
        } else if (value != 1500) {
            clickValue = null;
        } else {
            clickValue = "3";
        }
        params.put("click_is", clickValue);
        VLog.d(TAG, "params =" + params);
        EventTransfer.getInstance().singleEvent(MODULE_ID, EVENT_ID_LONG_PRESS_TIMEOUT, System.currentTimeMillis(), 0L, params);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reportTalkback() {
        if (getTalkbackReportStatus() == 1) {
            this.mTalkbackStartTime = System.currentTimeMillis();
            VLog.d(TAG, "mTalkbackStartTime =" + this.mTalkbackStartTime);
        } else if (getTalkbackReportStatus() == 0) {
            upLoadTalkback();
        }
        this.mPreEnableService = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "enabled_accessibility_services", this.mCurrentUserId);
    }

    public void switchUser(int userId) {
        this.mCurrentUserId = userId;
    }

    public void bootCompleted() {
        initAfterBootcomplete();
    }

    private void initAfterBootcomplete() {
        this.mPreEnableShorcut = getShortCutAndButtonValue();
        this.mPreEnableService = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "enabled_accessibility_services", this.mCurrentUserId);
        VLog.d(TAG, "mPreEnableService =" + this.mPreEnableService);
        if (this.mPreEnableService != null && this.mPreEnableService.contains(TALKBACE_SERVICES)) {
            this.mTalkbackStartTime = System.currentTimeMillis();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getShortCutAndButtonValue() {
        String buttonValue = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "accessibility_button_targets", this.mCurrentUserId);
        String ShortCutValue = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "accessibility_shortcut_target_service", this.mCurrentUserId);
        VLog.d(TAG, "buttonValue =" + buttonValue + " ShortCutValue =" + ShortCutValue);
        if (buttonValue == null && ShortCutValue == null) {
            return null;
        }
        if (buttonValue == null) {
            return ShortCutValue;
        }
        if (ShortCutValue == null) {
            return buttonValue;
        }
        return buttonValue + ShortCutValue;
    }

    private String getShotcutStatusByName(String shorcutName) {
        String value = getShortCutAndButtonValue();
        if (value == null || !value.contains(shorcutName)) {
            return "0";
        }
        return "1";
    }

    private Map getCommomHashMap(String keyName) {
        Map hashMap = new HashMap();
        if (keyName != null) {
            hashMap.put("pkg", getPackagerName(keyName));
        }
        return hashMap;
    }

    private Map getCommomHashMap() {
        return getCommomHashMap(null);
    }

    private int getReportStatusByName(String name, String preValue, String curValue) {
        boolean needReportDisEnable = true;
        boolean needReportEnable = (!(preValue == null || preValue.contains(name)) || preValue == null) && curValue != null && curValue.contains(name);
        VLog.d(TAG, "preValue =" + preValue + " curValue =" + curValue);
        if (needReportEnable) {
            return 1;
        }
        if (preValue == null || !preValue.contains(name) || ((curValue == null || curValue.contains(name)) && curValue != null)) {
            needReportDisEnable = false;
        }
        return needReportDisEnable ? 0 : -1;
    }

    private int getTalkbackReportStatus() {
        String enabledServicesSetting = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "enabled_accessibility_services", this.mCurrentUserId);
        int status = getReportStatusByName(TALKBACE_SERVICES, this.mPreEnableService, enabledServicesSetting);
        return status;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean needReportShorcutStatus(String name) {
        String value = getShortCutAndButtonValue();
        int status = getReportStatusByName(name, this.mPreEnableShorcut, value);
        return status != -1;
    }

    private String getPackagerName(String name) {
        List<String> packageNames = Settings.getRecordTracking(this.mContext, name);
        if (packageNames != null && packageNames.size() > 0) {
            VLog.d(TAG, "packageNames =" + packageNames);
            String singleData = packageNames.get(packageNames.size() - 1).replace(VivoWmsFoldUiUtil.COMMA_SEPARATOR, "");
            int indexEnd = singleData.lastIndexOf("userId");
            int indexBegin = singleData.lastIndexOf("pkg");
            String needPkg = singleData.substring(indexBegin + 5, indexEnd);
            VLog.d(TAG, "needPkg =" + needPkg);
            return needPkg.trim();
        }
        return null;
    }

    private PendingIntent getPendingIntent(String action) {
        Intent intent = new Intent();
        intent.setAction(action);
        return PendingIntent.getBroadcast(this.mContext, 0, intent, 486539264);
    }

    private class AccessibilityReportTalkbackReceiver extends BroadcastReceiver {
        private AccessibilityReportTalkbackReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String enabledServicesSetting = Settings.Secure.getStringForUser(VivoAccessibilityVcodeReportImpl.this.mContext.getContentResolver(), "enabled_accessibility_services", VivoAccessibilityVcodeReportImpl.this.mCurrentUserId);
            if (TextUtils.isEmpty(enabledServicesSetting)) {
                return;
            }
            VivoAccessibilityVcodeReportImpl.this.reportEnableServices(enabledServicesSetting);
            if (enabledServicesSetting.contains(VivoAccessibilityVcodeReportImpl.TALKBACE_SERVICES)) {
                VivoAccessibilityVcodeReportImpl.this.upLoadTalkback();
                VivoAccessibilityVcodeReportImpl.this.mTalkbackStartTime = System.currentTimeMillis();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void upLoadTalkback() {
        Map params = getCommomHashMap();
        int desTime = (int) ((System.currentTimeMillis() - this.mTalkbackStartTime) / 60000);
        if (desTime == 0) {
            return;
        }
        params.put("TalkBack_duration", desTime + "");
        VLog.d(TAG, "params =" + params);
        EventTransfer.getInstance().singleEvent(MODULE_ID, EVENT_ID_TALKBACK_DURATION, System.currentTimeMillis(), 0L, params);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reportEnableServices(String enableServices) {
        Map params = getCommomHashMap();
        params.put("enabled_services", enableServices);
        VLog.d(TAG, "params =" + params);
        EventTransfer.getInstance().singleEvent(MODULE_ID, EVENT_ID_ENABLED_SERVICES, System.currentTimeMillis(), 0L, params);
    }
}
