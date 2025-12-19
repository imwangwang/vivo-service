package com.android.server.notification;

import android.R;
import android.app.ActivityManagerInternal;
import android.app.AlarmManager;
import android.app.AppGlobals;
import android.app.AutomaticZenRule;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentProviderClient;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.ComponentInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManagerInternal;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.content.res.XmlResourceParser;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.Icon;
import android.hardware.graphics.common.V1_0.BufferUsage;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.ServiceManager;
import android.os.UserHandle;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.service.notification.AllowedContact;
import android.service.notification.ScheduleCalendar;
import android.service.notification.ZenModeConfig;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.util.ArrayMap;
import android.util.ArraySet;
import android.util.FtFeature;
import android.util.Log;
import android.util.Pair;
import android.util.SparseArray;
import android.widget.Toast;
import com.android.internal.notification.SystemNotificationChannels;
import com.android.internal.telecom.ITelecomService;
import com.android.internal.telephony.VivoTelephonyApiParams;
import com.android.internal.util.XmlUtils;
import com.android.modules.utils.TypedXmlPullParser;
import com.android.modules.utils.TypedXmlSerializer;
import com.android.server.IoThread;
import com.android.server.LocalServices;
import com.android.server.UiThread;
import com.android.server.am.firewall.VivoXspaceBgStartController;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.display.common.config.LcmContext;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.policy.InputExceptionReport;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.services.mediametrics.audio.subsystemcrash.VivoSubsystemCrashAnchor;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import libcore.io.IoUtils;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoZenModeHelperImpl implements IVivoZenModeHelper {
    private static final String ACTION_START_UPDATE_ESSENTIAL_DAYS = "com.vivo.internal.ACTION_START_UPDATE_ESSENTIAL_DAYS";
    private static final int ALLOW_GROUP_OFFSETS = 10;
    private static final String CURRENT_FOCUS_MODE = "current_focus_mode";
    private static final String FOCUS_MODE_CLOSE_EVENT_LABEL = "1023|10002";
    private static final String FOCUS_MODE_EVENT_ID = "1023";
    private static final String FOCUS_MODE_NOTIFICATION_CLICK_EVENT_LABEL = "1023|10005";
    private static final String FOCUS_MODE_NOTIFICATION_EXPOSURE_EVENT_LABEL = "1023|10004";
    private static final String FOCUS_MODE_OPEN_EVENT_LABEL = "1023|10003";
    private static final String FOCUS_MODE_SETTINGS_EVENT_LABEL = "1023|10001";
    private static final String FOCUS_SCENE = "FOCUSMODE";
    private static final String FREE_DAYS = "free_days";
    private static final String KEY_BLOCK_NOTIFICATION_FOR_GAME_MODE = "block_notification_sound_vibration";
    private static final String KEY_BLOCK_NOTIFICATION_ON = "gamecube_block_notification_on";
    private static final String KEY_CURRENT_GAME_PACKAGE = "current_game_package";
    private static final String KEY_GAMECUBE_BLOCK_NOTIFICATION_SOUND_VIBRATE = "gamecube_block_notification_sound_vibrate_on";
    private static final int MSG_REQUEST_CLOCK_DATA = 103;
    private static final int MSG_REQUEST_REFRESH_CONTACTS = 101;
    private static final int MSG_REQUEST_REFRESH_ZENMODECONFIG = 102;
    private static final int MSG_TOP_APP_UPDATE = 100;
    static final int NOTE_ISLAND_NOTI = 1007;
    static final int NOTE_ZEN_MODE_ON = 1006;
    private static final long ONE_WEEK_TIME = 604800000;
    private static final String SUPERX_TAG = "VIVO_SUPERX_TAG";
    private static final int SUPPRESSED_EFFECT_NOTIFICATION_SAVE_POWER = 1024;
    private static final int SUPPRESSED_EFFECT_NOTIFICATION_SECRET_SYSTEM = 512;
    static final String TAG = "ZenModeHelper";
    private static final String TIME_UPDATE_ESSENTIAL_DAYS = "time_update_essential_days";
    private static final String WORK_DAYS = "work_days";
    private static final String YEAR = "year";
    private static final int ZEN_MODE_NOTIFICATION_ID = 999;
    private static final String ZEN_MODE_SWITCH_EVENT_ID = "1023";
    private static final String ZEN_MODE_SWITCH_EVENT_LABEL = "102370";
    private static final String groupKey = "ZEN_GROUP";
    private final String HOLIDAY_FORM_CALENDAR_URI;
    private ApplicationInfo healthGrantedApp;
    private ITelecomService iTelephony;
    private ConnectivityManager mCM;
    private boolean mChangeFocusModeValue;
    private boolean mChangeFromActionButton;
    private BroadcastReceiver mClockDataReceiver;
    private final ConditionProviders mConditionProviders;
    private Context mContext;
    public int mCurrentFocusMode;
    private ZenModeConfig mDefaultCtsConfig;
    private BroadcastReceiver mDisableFocusReceiver;
    private BroadcastReceiver mFocusModeWithHealthReceiver;
    private ArrayList<String> mFreeDays;
    private boolean mInNightMode;
    private Intent mIntent;
    public ActivityManagerInternal mInternal;
    boolean mIsCtsVInstalled;
    private final boolean mIsOS3;
    private boolean mIsOS5;
    private boolean mIsSupportGameMode_8_1;
    private long mLastUpdateHolidayInformsTime;
    H mMainHandler;
    protected NotificationManager mNotificationManager;
    private final BroadcastReceiver mPackageReceiver;
    private boolean mReadyToLoadClockData;
    PendingIntent mShareToWechatPi;
    private boolean mSuperXNotificationOn;
    private final boolean mSupportFocusMode;
    private boolean mSupport_island;
    private boolean mSystemStartUp;
    private BroadcastReceiver mUpLoadDataReceiver;
    private ArrayList<String> mWorkDays;
    private int mYear;
    private ZenModeHelper mZenModeHelper;
    private boolean mZenNotificationShown;
    private String recordReasonOfEvaluateZenMode;
    private ApplicationInfo systemGrantedApp;
    private static final String KEY_ALLOW_INTERCEPTION = "priority_interruptions_state";
    private static final Uri ALLOW_INTERCEPTION = Settings.System.getUriFor(KEY_ALLOW_INTERCEPTION);
    private static boolean IS_VOS = "vos".equals(FtBuild.getOsName());
    private static String ACTION_START_UPLOAD = "com.vivo.internal.ACTION_START_UPLOAD";
    private boolean mAlreadyReady = false;
    List<ZenModeConfig.ZenRule> mWatchAutomaticZenRules = new ArrayList();
    List<Integer> mWatchAutoSwitchChange = new ArrayList();
    private final Uri ZEN_GROUP = Settings.Global.getUriFor("zen_mode_contacts_group");
    private final Uri DRIVE_MODE = Settings.System.getUriFor("drive_mode_enabled");
    private final Uri SHIELD_NOTIFICATION = Settings.System.getUriFor("shield_notification_reminder_enabled");
    private final Uri ZEN_MESSAGE_GROUP = Settings.Global.getUriFor("zen_mode_messages_group");
    private final Uri CURRENT_GAME_PACKAGE = Settings.System.getUriFor("current_game_package");
    private final Uri BLOCK_NOTIFICATION_FOR_GAME_MODE = Settings.System.getUriFor(KEY_BLOCK_NOTIFICATION_FOR_GAME_MODE);
    private final Uri BLOCK_NOTIFICATION_ON = Settings.System.getUriFor(KEY_BLOCK_NOTIFICATION_ON);
    private final Uri BLOCK_NOTIFICATION_SOUND_VIBRATE = Settings.System.getUriFor(KEY_GAMECUBE_BLOCK_NOTIFICATION_SOUND_VIBRATE);
    private boolean mNotInterruptDuringDrive = false;
    private boolean mNotInterruptDuringGame = false;
    private boolean mZenModeEnabled = false;
    private boolean mKeyguardShowing = true;
    private boolean mDeleted = false;
    private boolean mAutomaticDriving = false;
    private boolean mDriveStateChanged = false;
    SparseArray<SparseArray<ZenModeConfig>> mFocusModeConfigsForUsers = new SparseArray<>();
    private SparseArray<ZenModeConfig> mFocusModeConfigs = new SparseArray<>();
    private final List<ZenModeConfig> mDefaultFocusModeConfigs = new ArrayList(4);
    private H mIOHandler = null;
    private String mPendingUpdateRuleId = null;
    private PackageManagerInternal mPackageManagerInternal = null;
    private String SUPERX_FOCUS_MODE_STATUS = "superx_focus_mode_status";
    private long mUploadTime = 0;
    private long mFocusModeStartTime = System.currentTimeMillis();
    private boolean mFocusModeFromSleep = false;
    private int FROM_SETTING = 1000;
    private int FROM_TIME_AUTO = 2001;
    private int FROM_APP_AUTO = VivoSubsystemCrashAnchor.VIVO_AUDIO_MM_EVENTTYPE;
    private int FROM_EXCERISE = VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE;
    private int FROM_CONTROL = 3000;
    private int FROM_HEALTH = 4000;
    private int FROM_ANOTHER = 5000;
    private ZenModeConfig.ZenRule mPreviousCloestZenRule = new ZenModeConfig.ZenRule();
    private boolean mIsSwitchDirect = true;
    private String mPkg = VivoPermissionUtils.OS_PKG;
    private int mReason = 1;
    private int mChangeAction = 1;
    private int mFocusModeFrom = -1;
    private long mWatchManualTimeStamp = -1;
    private String AUTOTIME = "auto_time_";
    private ArraySet<String> mHideNotiPkgs = new ArraySet<>();
    private ArraySet<String> mHideNotiUids = new ArraySet<>();
    private ArrayList<String> mPartialVHiddenApp = new ArrayList<>();
    private String mTopPkgName = null;
    private ArraySet<String> mSavePowerList = new ArraySet<>();
    private boolean mInSavePower = false;
    private String[] mSavePowerDefaultList = {QoSConstants.PKG_CALLER_UI, "com.android.dialer", "com.google.android.dialer", QoSConfigConstants.TAG_PHONE, "com.android.bbklog", "com.bbk.SuperPowerSave", VivoPermissionUtils.OS_PKG, "com.trustonic.telecoms.standard.dlc", "com.trustonic.telecoms.client.standard.dlc.playground", "com.google.android.apps.devicelock", "com.payjoy.status.df", "com.payjoy.access", "com.payjoy.status"};
    private float ROM_VERSION = FtBuild.getRomVersion();

    public VivoZenModeHelperImpl(ZenModeHelper zenModeHelper, Context context, ConditionProviders conditionProviders) {
        boolean z;
        boolean z2;
        boolean z3;
        boolean z4;
        this.mIsSupportGameMode_8_1 = false;
        this.mSuperXNotificationOn = false;
        if (FtFeature.isFeatureSupport("vivo.software.disable_island") || FtBuild.getRomVersion() < 14.0f) {
            z = false;
        } else {
            z = true;
        }
        this.mSupport_island = z;
        this.mChangeFocusModeValue = false;
        this.mIsOS5 = false;
        this.mInNightMode = false;
        this.mReadyToLoadClockData = true;
        this.HOLIDAY_FORM_CALENDAR_URI = "https://subscribe.vivo.com.cn/workday/getInfo";
        this.mYear = 0;
        this.mWorkDays = new ArrayList<>();
        this.mFreeDays = new ArrayList<>();
        this.mLastUpdateHolidayInformsTime = 0L;
        this.mChangeFromActionButton = false;
        this.mMainHandler = new H(Looper.getMainLooper());
        this.mPackageReceiver = new BroadcastReceiver() { // from class: com.android.server.notification.VivoZenModeHelperImpl.5
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                boolean isSupport;
                String action = intent.getAction();
                if (action != null && action.equals("android.intent.action.PACKAGE_ADDED")) {
                    String pkgName = intent.getData().getSchemeSpecificPart();
                    if ("com.vivo.gamecube".equals(pkgName) && (isSupport = VivoZenModeHelperImpl.this.isSupportGameMode_8_1(VivoZenModeHelperImpl.this.mContext)) != VivoZenModeHelperImpl.this.mIsSupportGameMode_8_1) {
                        VivoZenModeHelperImpl.this.mIsSupportGameMode_8_1 = isSupport;
                        VSlog.d(VivoZenModeHelperImpl.TAG, "game mode is support 8.1 " + VivoZenModeHelperImpl.this.mIsSupportGameMode_8_1);
                    }
                }
            }
        };
        this.mIsCtsVInstalled = false;
        this.mZenModeHelper = zenModeHelper;
        this.mContext = context;
        this.mIsSupportGameMode_8_1 = isSupportGameMode_8_1(this.mContext);
        this.mNotificationManager = (NotificationManager) this.mContext.getSystemService(NotificationManager.class);
        this.mIntent = new Intent();
        if (Settings.Global.getInt(this.mContext.getContentResolver(), CURRENT_FOCUS_MODE, -1) == -1) {
            Settings.Global.putInt(this.mContext.getContentResolver(), CURRENT_FOCUS_MODE, 0);
        }
        this.mCurrentFocusMode = Settings.Global.getInt(this.mContext.getContentResolver(), CURRENT_FOCUS_MODE, 0);
        this.mConditionProviders = conditionProviders;
        registerBroadcastReceiver();
        String isSupportFocusMode = FtFeature.getFeatureAttribute("vivo.opt.notification.focusmode", VivoMultiLandsConstants.CLIENT_ENABLE, "true");
        if (!FtFeature.isFeatureSupport("vivo.opt.notification.focusmode") || FtBuild.isOverSeas() || !"true".equals(isSupportFocusMode)) {
            z2 = false;
        } else {
            z2 = true;
        }
        this.mSupportFocusMode = z2;
        this.mSystemStartUp = true;
        if (FtBuild.getRomVersion() < 13.5f) {
            z3 = false;
        } else {
            z3 = true;
        }
        this.mIsOS3 = z3;
        if (FtBuild.getRomVersion() < 15.0f) {
            z4 = false;
        } else {
            z4 = true;
        }
        this.mIsOS5 = z4;
        if (!this.mIsOS5 && this.mIsOS3) {
            this.mSuperXNotificationOn = Settings.System.getIntForUser(this.mContext.getContentResolver(), "superx_notification_com_vivo_assistant_focusmode", 1, -2) == 1 && Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "vivo.assistant.jovi.switch", 0, -2) == 1;
        }
        this.mInternal = (ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class);
        setPartialApplications();
        Settings.System.putIntForUser(this.mContext.getContentResolver(), "superx_focus_mode_show_toast_switch", 0, -2);
    }

    public void setPartialApplications() {
        this.mPartialVHiddenApp.clear();
        List<ApplicationInfo> hiddenApps = this.mContext.getPackageManager().getPartialVHiddenApplications(UserHandle.myUserId());
        for (ApplicationInfo info : hiddenApps) {
            if (info != null) {
                this.mPartialVHiddenApp.add(info.packageName);
            }
        }
    }

    public void notificationExposure() {
        ArrayMap<String, String> params = new ArrayMap<>();
        params.put("type", String.valueOf(this.mCurrentFocusMode));
        try {
            EventTransfer.getInstance().singleEvent("1023", FOCUS_MODE_NOTIFICATION_EXPOSURE_EVENT_LABEL, System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            VSlog.d(TAG, "Upload Data Wrong");
        }
    }

    public void notificationClick(String reason) {
        ArrayMap<String, String> params = new ArrayMap<>();
        params.put("type", String.valueOf(this.mCurrentFocusMode));
        if ("vivo.intent.action.focus.share".equals(reason)) {
            params.put("click", "1");
        } else if ("vivo.intent.action.zen.disabled".equals(reason)) {
            params.put("click", "0");
        }
        try {
            EventTransfer.getInstance().singleEvent("1023", FOCUS_MODE_NOTIFICATION_CLICK_EVENT_LABEL, System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            VSlog.d(TAG, "Upload Data Wrong");
        }
    }

    private void collectZenmodeData(boolean zenModeEnabled, int focusMode, int oldFocusMode, ZenModeConfig.ZenRule closestRule, boolean manually, int changeWay) {
        int fromWhere;
        String str;
        ArrayMap<String, String> params;
        if (zenModeEnabled && closestRule != null) {
            if (closestRule.equals(this.mPreviousCloestZenRule) && !manually) {
                this.mPreviousCloestZenRule = new ZenModeConfig.ZenRule();
                return;
            }
            this.mPreviousCloestZenRule = closestRule;
        }
        if (zenModeEnabled && this.mChangeAction == 1 && changeWay == 0) {
            return;
        }
        ZenModeConfig zenModeConfig = this.mFocusModeConfigs.get(oldFocusMode);
        List<String> focusModeApp = getFocusModePolicyById(oldFocusMode).getAutomaticZenPkgWithUid();
        String eventLabel = FOCUS_MODE_OPEN_EVENT_LABEL;
        int callingUid = Binder.getCallingUid();
        int fromWhere2 = -1;
        try {
            if (this.systemGrantedApp == null || this.healthGrantedApp == null) {
                this.systemGrantedApp = AppGlobals.getPackageManager().getApplicationInfo("com.android.systemui", 0L, UserHandle.getCallingUserId());
                this.healthGrantedApp = AppGlobals.getPackageManager().getApplicationInfo("com.vivo.health", 0L, UserHandle.getCallingUserId());
            }
            if (callingUid == 1000) {
                fromWhere2 = this.FROM_SETTING;
            }
            if (!manually) {
                if (changeWay == 5) {
                    fromWhere2 = this.FROM_APP_AUTO;
                } else {
                    fromWhere2 = this.FROM_TIME_AUTO;
                }
            }
            if (this.systemGrantedApp != null && this.systemGrantedApp.uid == callingUid) {
                fromWhere2 = this.FROM_CONTROL;
            }
            if (this.mFocusModeFromSleep) {
                fromWhere2 = this.FROM_HEALTH;
            }
            if (changeWay == 2) {
                fromWhere2 = this.FROM_EXCERISE;
            }
            this.mFocusModeFromSleep = false;
            fromWhere = fromWhere2;
        } catch (Exception e) {
            VSlog.d(TAG, "Granted Wrong");
            fromWhere = fromWhere2;
        }
        if (fromWhere == -1) {
            return;
        }
        ArrayMap<String, String> params2 = new ArrayMap<>();
        if ((closestRule == null || !zenModeEnabled || !this.mIsSwitchDirect) && (closestRule != null || oldFocusMode == focusMode || !zenModeEnabled)) {
            str = "Upload Data Wrong";
            int fromWhere3 = fromWhere;
            if (!zenModeEnabled || !this.mIsSwitchDirect) {
                this.mFocusModeStartTime = System.currentTimeMillis();
                this.mFocusModeFrom = fromWhere3;
                params2.put("open_from", String.valueOf(fromWhere3));
                params2.put("type", String.valueOf(focusMode));
                params2.put("eventtime_s", String.valueOf(this.mFocusModeStartTime));
                this.mIsSwitchDirect = true;
                eventLabel = FOCUS_MODE_OPEN_EVENT_LABEL;
                params = params2;
            } else if (closestRule == null && zenModeEnabled) {
                ArrayMap<String, String> params3 = getFocusModeCloseData(fromWhere3, focusMode, oldFocusMode, focusModeApp, zenModeConfig, manually);
                eventLabel = FOCUS_MODE_CLOSE_EVENT_LABEL;
                params = params3;
            } else {
                params = params2;
            }
        } else {
            if (!this.mIsSwitchDirect) {
                this.mIsSwitchDirect = true;
            }
            str = "Upload Data Wrong";
            int fromWhere4 = fromWhere;
            try {
                EventTransfer.getInstance().singleEvent("1023", FOCUS_MODE_CLOSE_EVENT_LABEL, System.currentTimeMillis(), 0L, getFocusModeCloseData(fromWhere, focusMode, oldFocusMode, focusModeApp, zenModeConfig, manually));
            } catch (Exception e2) {
                VSlog.d(TAG, str);
            }
            if (closestRule == null || !"com.vivo.health".equals(closestRule.pkg) || closestRule.name != null) {
                this.mFocusModeStartTime = System.currentTimeMillis();
                this.mFocusModeFrom = fromWhere4;
                ArrayMap<String, String> params4 = new ArrayMap<>();
                params4.put("open_from", String.valueOf(fromWhere4));
                params4.put("type", String.valueOf(focusMode));
                params4.put("eventtime_s", String.valueOf(this.mFocusModeStartTime));
                eventLabel = FOCUS_MODE_OPEN_EVENT_LABEL;
                params = params4;
            } else {
                return;
            }
        }
        try {
            EventTransfer.getInstance().singleEvent("1023", eventLabel, System.currentTimeMillis(), 0L, params);
        } catch (Exception e3) {
            VSlog.d(TAG, str);
        }
    }

    private ArrayMap<String, String> getFocusModeCloseData(int fromWhere, int focusMode, int oldFocusMode, List<String> focusModeApp, ZenModeConfig zenModeConfig, boolean manually) {
        ArrayMap<String, String> params = new ArrayMap<>();
        params.put("close_from", String.valueOf(fromWhere));
        if (fromWhere == this.FROM_APP_AUTO) {
            params.put("auto_pkg", this.mPkg);
        }
        params.put("type", String.valueOf(oldFocusMode));
        params.put("is_other_mode", oldFocusMode == focusMode ? "0" : "1");
        params.put("open_from", String.valueOf(this.mFocusModeFrom));
        params.put("eventtime_s", String.valueOf(this.mFocusModeStartTime));
        params.put("eventtime_e", String.valueOf(System.currentTimeMillis()));
        if (this.mZenModeEnabled && this.mCurrentFocusMode == focusMode && manually) {
            params.put("scene_st", "1");
        } else {
            params.put("scene_st", "0");
        }
        params.put("auto_st", zenModeConfig.getVivoInjectInstance().isAutoFocus() ? "1" : "0");
        if (oldFocusMode == 4) {
            params.put("sprot_st", String.valueOf(zenModeConfig.getVivoInjectInstance().getAutomaticallyFocusFlags()));
        } else {
            params.put("sprot_st", "null");
        }
        params.put("disturb_st", !zenModeConfig.getVivoInjectInstance().isNotAllowInterception() ? "1" : "0");
        params.put("re_call_st", zenModeConfig.allowRepeatCallers ? "1" : "0");
        if (oldFocusMode == 2) {
            params.put("sleep_st", String.valueOf(zenModeConfig.getVivoInjectInstance().getAutomaticallyFocusFlags()));
        } else {
            params.put("sleep_st", "null");
        }
        params.put("media_mute_st", zenModeConfig.getVivoInjectInstance().isShouldMediaMute() ? "1" : "0");
        params.put("noti_st", (zenModeConfig.suppressedVisualEffects & 16) == 0 ? "1" : "0");
        params.put("tel_choose", getTelAndMessageData(zenModeConfig.allowCallsFrom, zenModeConfig.allowCalls));
        params.put("mesg_choose", getTelAndMessageData(zenModeConfig.allowMessagesFrom, zenModeConfig.allowMessages));
        params.put("duration", String.valueOf((System.currentTimeMillis() - this.mFocusModeStartTime) / 60000));
        return params;
    }

    public void collectWeeklyData() {
        int num;
        synchronized (this.mZenModeHelper.mConfigLock) {
            ZenModeConfig zc = this.mZenModeHelper.mConfig.copy();
            int num2 = 1;
            StringBuilder result = new StringBuilder();
            int index = 0;
            while (index < this.mFocusModeConfigs.size()) {
                ArrayMap<String, String> params = new ArrayMap<>();
                int focusKey = this.mFocusModeConfigs.keyAt(index);
                ZenModeConfig zmc = this.mFocusModeConfigs.get(focusKey);
                params.put("page_type", String.valueOf(index));
                if (this.mZenModeEnabled && this.mCurrentFocusMode == index) {
                    params.put("scene_st", "1");
                } else {
                    params.put("scene_st", "0");
                }
                params.put("auto_st", zmc.getVivoInjectInstance().isAutoFocus() ? "1" : "0");
                if (index == 4) {
                    params.put("sprot_st", String.valueOf(zmc.getVivoInjectInstance().getAutomaticallyFocusFlags()));
                } else {
                    params.put("sprot_st", "null");
                }
                params.put("disturb_st", !zmc.getVivoInjectInstance().isNotAllowInterception() ? "1" : "0");
                params.put("re_call_st", zmc.allowRepeatCallers ? "1" : "0");
                if (index == 2) {
                    params.put("sleep_st", String.valueOf(zmc.getVivoInjectInstance().getAutomaticallyFocusFlags()));
                } else {
                    params.put("sleep_st", "null");
                }
                params.put("media_mute_st", zmc.getVivoInjectInstance().isShouldMediaMute() ? "1" : "0");
                params.put("noti_st", (zmc.suppressedVisualEffects & 16) == 0 ? "1" : "0");
                params.put("tel_choose", getTelAndMessageData(zmc.allowCallsFrom, zmc.allowCalls));
                params.put("mesg_choose", getTelAndMessageData(zmc.allowMessagesFrom, zmc.allowMessages));
                params.put("app_list", getAllowPackagesData(index));
                params.put("app_use_list", getFocusApps(zmc.getVivoInjectInstance().getAutomaticZenUidWithPkgs()));
                int num3 = num2;
                for (ZenModeConfig.ZenRule zr : zc.automaticRules.values()) {
                    if (zr.focusModeId == index && num3 <= 10 && ZenModeConfig.isValidScheduleConditionId(zr.conditionId)) {
                        Pair<Integer, Integer> startTime = tryParseHourAndMinuteToPair(zr.conditionId.getQueryParameter("start"));
                        Pair<Integer, Integer> endTime = tryParseHourAndMinuteToPair(zr.conditionId.getQueryParameter("end"));
                        result.append(startTime.first + VivoWmsFoldUiUtil.COLON_SEPARATOR + startTime.second);
                        result.append("&");
                        result.append(endTime.first + VivoWmsFoldUiUtil.COLON_SEPARATOR + endTime.second);
                        result.append("&");
                        result.append(zr.conditionId.getQueryParameter("days").replace(LcmContext.LCM_JSON_DELIMITER_OBJ, "#"));
                        params.put("time_set_" + num3, result.toString());
                        num3++;
                        result.delete(0, result.length());
                    }
                }
                try {
                    num = num3;
                    try {
                        EventTransfer.getInstance().singleEvent("1023", FOCUS_MODE_SETTINGS_EVENT_LABEL, System.currentTimeMillis(), 0L, params);
                    } catch (Exception e) {
                        VSlog.d(TAG, "Upload Data Wrong");
                        index++;
                        num2 = num;
                    }
                } catch (Exception e2) {
                    num = num3;
                }
                index++;
                num2 = num;
            }
        }
    }

    private String getFocusApps(List<String> focusModeApp) {
        StringBuilder resultPackage = new StringBuilder();
        if (focusModeApp == null) {
            return "";
        }
        try {
        } catch (Exception e) {
            VSlog.d(TAG, "AllowPackage Data Wrong");
        }
        if (focusModeApp.size() == 0) {
            return "";
        }
        for (String str : focusModeApp) {
            resultPackage.append(str.split("::")[1]);
            if (focusModeApp.indexOf(str) != focusModeApp.size() - 1) {
                resultPackage.append("#");
            }
        }
        return resultPackage.toString();
    }

    private String getTelAndMessageData(int allowFrom, boolean allowFlag) {
        int result = 0;
        if (allowFrom >= 0 && allowFrom <= 2) {
            result = allowFrom;
        } else if (allowFrom > 3) {
            result = 4;
        }
        if (!allowFlag) {
            result = 3;
        }
        return result + "";
    }

    private String getAllowPackagesData(int index) {
        List<String> allowPackages;
        StringBuilder resultPackage = new StringBuilder();
        try {
            allowPackages = NotificationManager.getService().getPackagesAllowedInFocusMode(index);
        } catch (Exception e) {
            VSlog.d(TAG, "AllowPackage Data Wrong");
        }
        if (allowPackages.size() == 0) {
            return "";
        }
        for (String str : allowPackages) {
            resultPackage.append(str.split("::")[1]);
            if (allowPackages.indexOf(str) != allowPackages.size() - 1) {
                resultPackage.append("#");
            }
        }
        return resultPackage.toString();
    }

    public void onUserSwitched() {
        this.mNotInterruptDuringDrive = computeDriveMode();
    }

    private boolean isShowLand(String reason, boolean oldZenModeEnabled, boolean newZenModeEnabled) {
        if (this.mChangeFromActionButton) {
            return true;
        }
        int changeValue = Settings.Global.getInt(this.mContext.getContentResolver(), "vivo_focus_changed_manually", 0);
        if (changeValue != 1 || "auto_focus_request".equals(reason) || "conditionChanged".equals(reason)) {
            return oldZenModeEnabled != newZenModeEnabled || this.mChangeFocusModeValue;
        }
        return false;
    }

    public void evaluateZenMode(final String str, boolean z, int i, int i2) {
        this.mNotInterruptDuringDrive = computeDriveMode();
        this.mNotInterruptDuringGame = computeGameMode();
        if (ZenModeHelper.DEBUG) {
            VSlog.d(TAG, "DEBUG_ZENMODE: new zen=" + i + " old zen=" + i2 + ", drive mode = " + this.mNotInterruptDuringDrive + ", game mode = " + this.mNotInterruptDuringGame);
        }
        final boolean z2 = i != 0;
        VSlog.d(TAG, "reason = " + str + " zenModeEnabled = " + z2 + " mZenModeEnabled = " + this.mZenModeEnabled);
        final boolean z3 = this.mZenModeEnabled;
        if (this.mAlreadyReady && ((IS_VOS && this.mZenModeEnabled != z2) || this.mSupportFocusMode || this.mDriveStateChanged)) {
            this.mMainHandler.post(new Runnable() { // from class: com.android.server.notification.VivoZenModeHelperImpl$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$evaluateZenMode$0(z2, str, z3);
                }
            });
        }
        this.mZenModeEnabled = z2;
        this.recordReasonOfEvaluateZenMode = str;
        if (this.mSupportFocusMode) {
            if ("init".equals(str)) {
                synchronized (this.mZenModeHelper.mConfigLock) {
                    switchFocusModeIfNeedLocked(this.mZenModeHelper.mConfig, 1);
                }
            }
            Settings.System.putInt(this.mContext.getContentResolver(), "vivo_auto_mute_media_enable", this.mZenModeHelper.mConfig.isShouldMediaMute() ? 1 : 0);
            if (!TextUtils.equals(str, "conditionChanged") && !TextUtils.equals(str, "auto_focus_request")) {
                Settings.Global.putInt(this.mContext.getContentResolver(), "vivo_focus_changed_manually", 1);
            }
        }
        if ("enable_focus_mode".equals(str) || "synchronize watch focus mode".equals(str)) {
            startMeditationActivityIfNeed(false, str);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$evaluateZenMode$0(boolean zenModeEnabled, String reason, boolean currentZenModeEnabled) {
        updateZenModeNotification(zenModeEnabled, this.mKeyguardShowing, isShowLand(reason, currentZenModeEnabled, zenModeEnabled));
    }

    private void updateZenModeNotification(boolean zenModeEnabled, boolean showing, boolean isShowIsland) {
        this.mChangeFocusModeValue = false;
        boolean isShowWeChatIcon = isWechatInstalled();
        if (this.mNotificationManager == null) {
            VSlog.e(TAG, "Unable to setup notifications");
            return;
        }
        if (zenModeEnabled) {
            if (!this.mDeleted) {
                if (this.mSupportFocusMode && this.mSuperXNotificationOn && this.mIsOS3) {
                    this.mNotificationManager.cancelAsUser(TAG, 1006, UserHandle.of(this.mZenModeHelper.mUser));
                    this.mNotificationManager.notifyAsUser(SUPERX_TAG, 1006, createSuperXNotification(zenModeEnabled, isShowIsland, isShowWeChatIcon), UserHandle.of(this.mZenModeHelper.mUser));
                    return;
                }
                this.mNotificationManager.cancelAsUser(SUPERX_TAG, 1006, UserHandle.of(this.mZenModeHelper.mUser));
                this.mNotificationManager.notifyAsUser(TAG, 1006, createNormalFocusNoti(isShowIsland, isShowWeChatIcon).build(), UserHandle.of(this.mZenModeHelper.mUser));
                if (isShowIsland) {
                    this.mNotificationManager.notifyAsUser(TAG, 1007, createSuperXNotification(zenModeEnabled, isShowIsland, isShowWeChatIcon), UserHandle.of(this.mZenModeHelper.mUser));
                    return;
                }
                return;
            }
            return;
        }
        if (this.mSuperXNotificationOn) {
            this.mNotificationManager.notifyAsUser(SUPERX_TAG, 1006, createSuperXNotification(zenModeEnabled, isShowIsland, isShowWeChatIcon), UserHandle.of(this.mZenModeHelper.mUser));
            this.mNotificationManager.cancelAsUser(TAG, 1006, UserHandle.of(this.mZenModeHelper.mUser));
        } else {
            this.mNotificationManager.cancelAsUser(TAG, 1006, UserHandle.of(this.mZenModeHelper.mUser));
            this.mNotificationManager.cancelAsUser(SUPERX_TAG, 1006, UserHandle.of(this.mZenModeHelper.mUser));
            if (isShowIsland) {
                this.mNotificationManager.notifyAsUser(TAG, 1007, createSuperXNotification(zenModeEnabled, isShowIsland, isShowWeChatIcon), UserHandle.of(this.mZenModeHelper.mUser));
            }
        }
        this.mDeleted = false;
    }

    public void setComponent(ZenModeConfig.ZenRule rule) throws PackageManager.NameNotFoundException {
        if (isDriveRule(rule)) {
            if (rule.isAutomaticActive()) {
                isAutomaticDriving(true);
                updateIntent(rule.component, rule.pkg);
            } else {
                isAutomaticDriving(false);
            }
        }
    }

    public void isAutomaticDriving(boolean isAutomaticDriving) {
        if (isAutomaticDriving != this.mAutomaticDriving) {
            this.mDriveStateChanged = true;
            this.mAutomaticDriving = isAutomaticDriving;
        } else {
            this.mDriveStateChanged = false;
        }
        this.mAutomaticDriving = isAutomaticDriving;
        VSlog.d(TAG, "isAutomaticDriving = " + isAutomaticDriving);
    }

    private void updateIntent(ComponentName component, String pkg) throws PackageManager.NameNotFoundException {
        PackageManager pm = this.mContext.getPackageManager();
        ComponentInfo ci = this.mZenModeHelper.getServiceInfo(component);
        ComponentName settingsActivity = getSettingsActivity(pm, pkg, ci);
        if (settingsActivity != null && this.mIntent.resolveActivity(pm) == null) {
            this.mIntent.setComponent(settingsActivity);
        }
    }

    private static ComponentName getSettingsActivity(PackageManager pm, String pkg, ComponentInfo ci) throws PackageManager.NameNotFoundException {
        String configurationActivity;
        ComponentName settingsActivity = null;
        if (ci == null) {
            settingsActivity = null;
        } else if (ci.metaData != null && (configurationActivity = ci.metaData.getString("android.service.zen.automatic.configurationActivity")) != null) {
            settingsActivity = ComponentName.unflattenFromString(configurationActivity);
        }
        if (settingsActivity != null) {
            try {
                int ownerUid = pm.getPackageUid(pkg, 0);
                int configActivityOwnerUid = pm.getPackageUid(settingsActivity.getPackageName(), 0);
                if (ownerUid != configActivityOwnerUid) {
                    return null;
                }
                return settingsActivity;
            } catch (PackageManager.NameNotFoundException e) {
                VSlog.e(TAG, "Failed to find config activity");
                return null;
            }
        }
        return settingsActivity;
    }

    public void setDeleted() {
        this.mDeleted = true;
    }

    public void onKeyguardShow(boolean showing) {
        this.mKeyguardShowing = showing;
        if (ZenModeHelper.DEBUG) {
            VSlog.d(TAG, "onKeyguardShow showing = " + showing + " recordReasonOfEvaluateZenMode = " + this.recordReasonOfEvaluateZenMode);
        }
        if (showing && this.mSystemStartUp) {
            startMeditationActivityIfNeed(true, null);
            this.mSystemStartUp = false;
        }
    }

    private String showEndTime() {
        long endTime = -1;
        synchronized (this.mZenModeHelper.mConfigLock) {
            ZenModeConfig zenModeConfig = this.mZenModeHelper.mConfig.copy();
            if (zenModeConfig.manualRule != null && zenModeConfig.manualRule.conditionId != null && ZenModeConfig.isValidCountdownConditionId(zenModeConfig.manualRule.conditionId)) {
                long manualRuleCloseTime = ZenModeConfig.tryParseCountdownConditionId(zenModeConfig.manualRule.conditionId);
                if (-1 < manualRuleCloseTime) {
                    endTime = manualRuleCloseTime;
                }
            }
            for (ZenModeConfig.ZenRule rule : zenModeConfig.automaticRules.values()) {
                if (rule.isAutomaticActive()) {
                    long mlatestEndTime = parseAutomaticRuleEndTime(this.mContext, rule.conditionId);
                    if (endTime < mlatestEndTime) {
                        endTime = mlatestEndTime;
                    }
                }
            }
            if (endTime != -1) {
                return ZenModeConfig.getFormattedTime(this.mContext, endTime, ZenModeConfig.isToday(endTime), this.mContext.getUserId()).toString().toUpperCase();
            }
            return "-1";
        }
    }

    private long parseAutomaticRuleEndTime(Context context, Uri id) {
        if (ZenModeConfig.isValidEventConditionId(id)) {
            return Long.MAX_VALUE;
        }
        if (ZenModeConfig.isValidScheduleConditionId(id)) {
            ScheduleCalendar schedule = ZenModeConfig.toScheduleCalendar(id);
            long endTimeMs = schedule.getNextChangeTime(System.currentTimeMillis());
            if (schedule.exitAtAlarm()) {
                long nextAlarm = getNextAlarm(context);
                schedule.maybeSetNextAlarm(System.currentTimeMillis(), nextAlarm);
                if (schedule.shouldExitForAlarm(endTimeMs)) {
                    return nextAlarm;
                }
            }
            return endTimeMs;
        }
        return -1L;
    }

    private long getNextAlarm(Context context) {
        AlarmManager alarms = (AlarmManager) context.getSystemService("alarm");
        AlarmManager.AlarmClockInfo info = alarms.getNextAlarmClock(this.mZenModeHelper.mUser);
        if (info != null) {
            return info.getTriggerTime();
        }
        return 0L;
    }

    private Notification createSuperXNotification(boolean showing, boolean isShowIsland, boolean isShowWeChatIcon) throws Resources.NotFoundException {
        Notification.Builder builder = createNormalFocusNoti(isShowIsland, isShowWeChatIcon);
        Bundle bundle = builder.build().extras;
        Intent intent = new Intent("android.settings.ZEN_MODE_SETTINGS");
        intent.putExtra("FocusMode", this.mCurrentFocusMode);
        PendingIntent pi = PendingIntent.getActivity(this.mContext, 0, this.mAutomaticDriving ? this.mIntent : intent, 201326592);
        String[] superXTitle = this.mContext.getResources().getStringArray(50725007);
        TypedArray superXNotiArray = this.mContext.getResources().obtainTypedArray(50725011);
        int superXIconRes = superXNotiArray.getResourceId(this.mCurrentFocusMode, 50465699);
        String superXContent = this.mContext.getResources().getString(showing ? R.string.accessibility_system_action_dpad_center_label : R.string.accessibility_system_action_dismiss_notification_shade);
        if (this.mSuperXNotificationOn) {
            bundle = createFocusModeBundle(bundle, superXTitle[this.mCurrentFocusMode], superXContent, showing, pi, 50465314, isShowIsland, isShowWeChatIcon, superXIconRes);
        } else {
            bundle.putBoolean("notification.superx.sound", false);
            bundle.putInt("notification.superx.operation", 0);
            bundle.putString("notification.superx.scene", "FOCUSMODE");
            bundle.putBoolean("notification.superx.islandNotify", true);
        }
        createSuperXIsland(bundle, showing, isShowIsland, superXTitle[this.mCurrentFocusMode], superXContent, pi, 50465314, isShowWeChatIcon, superXIconRes);
        if (!this.mSuperXNotificationOn) {
            builder.setTimeoutAfter(VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        }
        builder.setExtras(bundle);
        return builder.build();
    }

    private Notification.Builder createNormalFocusNoti(boolean isShowIsland, boolean isShowWeChatIcon) throws Resources.NotFoundException {
        String channel;
        int titleRes;
        int contentRes;
        int smallIcon;
        String title;
        if (this.mKeyguardShowing) {
            channel = SystemNotificationChannels.ZEN_MODE_CHANNEL_LOCK;
        } else {
            channel = SystemNotificationChannels.ZEN_MODE_CHANNEL_UNLOCK;
        }
        Bundle bundle = new Bundle();
        bundle.putInt("notification_priority_key", 10);
        Intent disabledIntent = new Intent("vivo.intent.action.zen.disabled");
        Intent intent = new Intent("android.settings.ZEN_MODE_SETTINGS");
        intent.putExtra("FocusMode", this.mCurrentFocusMode);
        PendingIntent pi = PendingIntent.getActivity(this.mContext, 0, this.mAutomaticDriving ? this.mIntent : intent, 201326592);
        String contentText = "";
        if (this.mSupportFocusMode) {
            TypedArray smallIconRes = this.mContext.getResources().obtainTypedArray(50725008);
            String[] notificationTitles = this.mContext.getResources().getStringArray(50725009);
            if (this.mCurrentFocusMode >= 0 && this.mCurrentFocusMode <= 6) {
                smallIcon = smallIconRes.getResourceId(this.mCurrentFocusMode, 50465315);
                bundle.putInt("vivo.summaryIconRes", smallIcon);
                title = notificationTitles[this.mCurrentFocusMode];
            } else {
                smallIcon = 50465315;
                bundle.putInt("vivo.summaryIconRes", 50465315);
                title = notificationTitles[0];
            }
            contentRes = 51249405;
            bundle.putString("android.substName", this.mContext.getResources().getString(51249400));
            bundle.putBoolean("custom_always_expand", true);
        } else {
            if (this.mAutomaticDriving) {
                titleRes = 51249366;
                contentRes = 51249365;
            } else {
                titleRes = 51250602;
                contentRes = 51250601;
            }
            bundle.putString("android.substName", this.mContext.getResources().getString(51250599));
            if (IS_VOS) {
                smallIcon = 50465305;
            } else {
                bundle.putInt("vivo.summaryIconRes", 50465316);
                smallIcon = 50465304;
            }
            title = this.mContext.getResources().getString(titleRes);
            if (IS_VOS) {
                String contentStr = this.mContext.getResources().getString(contentRes);
                String zen_notification_end_time = this.mContext.getResources().getString(51250603);
                String endTime = showEndTime();
                contentText = "-1".equals(endTime) ? contentStr : contentStr + "\n" + zen_notification_end_time + endTime;
            }
        }
        Notification.Builder builder = new Notification.Builder(this.mContext, channel).addExtras(bundle).setContentTitle(title).setContentText(IS_VOS ? contentText : this.mContext.getResources().getString(contentRes)).setStyle(new Notification.BigTextStyle()).setSmallIcon(smallIcon).setContentIntent(pi).setDefaults(0).setGroup(groupKey);
        if (this.mSupportFocusMode || IS_VOS) {
            builder.addAction(50465289, this.mContext.getResources().getString(51249549), PendingIntent.getBroadcast(this.mContext, this.mCurrentFocusMode, disabledIntent, 201326592)).setOngoing(true);
        }
        addShareToWechatActionIfNeed(builder, isShowWeChatIcon);
        return builder;
    }

    private Bundle createFocusModeBundle(Bundle bundle, String title, String content, boolean showing, PendingIntent pi, int subIconRes, boolean isShowIsland, boolean isShowWeChatIcon, int superXIconRes) {
        bundle.putInt("notification.superx.operation", showing ? 0 : 2);
        bundle.putString("notification.superx.scene", "FOCUSMODE");
        bundle.putBoolean("notification.superx.islandNotify", false);
        bundle.putInt("notification.superx.template", 4);
        bundle.putBoolean("notification.superx.showNotify", false);
        bundle.putBoolean("notification.superx.sound", false);
        if (!showing) {
            bundle.putInt("notification.superx.keepDuration", 5);
        }
        bundle.putParcelable("notification.superx.clickResp", pi);
        Bundle baseInfos = createBaseBundle(superXIconRes, title, content);
        if (isShowWeChatIcon && showing) {
            Resources res = this.mContext.getResources();
            if (res.getBoolean(R.bool.config_enableSafetyCenter)) {
                Configuration currentConfig = res.getConfiguration();
                this.mInNightMode = (currentConfig.uiMode & 48) == 32;
            }
            baseInfos.putParcelable("notification.superx.baseInfos.subImage", Icon.createWithResource(this.mContext, subIconRes));
            baseInfos.putParcelable("notification.superx.baseInfos.subInfoClickResp", this.mShareToWechatPi);
        }
        bundle.putBundle("notification.superx.baseInfos", baseInfos);
        return bundle;
    }

    private void createSuperXIsland(Bundle bundle, boolean showing, boolean isShowIsland, String title, String content, PendingIntent pi, int subIconRes, boolean isShowWeChatIcon, int superXIconRes) throws Resources.NotFoundException {
        if (isShowIsland) {
            TypedArray expandIslandArray = this.mContext.getResources().obtainTypedArray(50725010);
            int expandIslandIcon = expandIslandArray.getResourceId(this.mCurrentFocusMode, 50465700);
            TypedArray smallIslandArray = this.mContext.getResources().obtainTypedArray(50725012);
            int smallIslandIcon = smallIslandArray.getResourceId(this.mCurrentFocusMode, 50465701);
            Bundle islandBundle = new Bundle();
            islandBundle.putInt("island.superx.leftTemplate", 1);
            islandBundle.putInt("island.superx.rightTemplate", 4);
            Bundle leftBundle = new Bundle();
            leftBundle.putParcelable("island.superx.leftInfo.icon", Icon.createWithResource(this.mContext, smallIslandIcon));
            SpannableString spannableString = new SpannableString(title);
            int leftTitleColor = Color.argb(204, 255, 255, 255);
            ForegroundColorSpan colorSpan = new ForegroundColorSpan(leftTitleColor);
            spannableString.setSpan(colorSpan, 0, title.length(), 33);
            leftBundle.putCharSequence("island.superx.leftInfo.content", spannableString);
            Bundle rightBundle = new Bundle();
            rightBundle.putCharSequence("island.superx.rightInfo.content", content);
            islandBundle.putBundle("island.superx.leftInfo", leftBundle);
            islandBundle.putBundle("island.superx.rightInfo", rightBundle);
            islandBundle.putString("island.superx.scene", "FOCUSMODE");
            islandBundle.putParcelable("island.superx.clickResp", pi);
            islandBundle.putInt("island.superx.showTime", 5);
            islandBundle.putInt("island.superx.islandClick", 0);
            islandBundle.putInt("island.superx.template", 4);
            islandBundle.putBoolean("island.superx.forceShow", true);
            Bundle expandIslandBundle = createBaseBundle(expandIslandIcon, title, content);
            if (isShowWeChatIcon && showing) {
                expandIslandBundle.putParcelable("notification.superx.baseInfos.subImage", Icon.createWithResource(this.mContext, subIconRes));
                expandIslandBundle.putParcelable("notification.superx.baseInfos.subInfoClickResp", this.mShareToWechatPi);
            }
            islandBundle.putBundle("island.superx.baseInfos", expandIslandBundle);
            islandBundle.putString("island.superx.business", "BUSINESS_SYSTEM_ICON");
            Bundle capsuleInfos = new Bundle();
            capsuleInfos.putInt("notification.superx.capsule.state", 1);
            capsuleInfos.putParcelable("notification.superx.capsule.icon", Icon.createWithResource(this.mContext, superXIconRes));
            capsuleInfos.putString("notification.superx.capsule.content", content);
            capsuleInfos.putInt("notification.superx.capsule.showTime", 5);
            bundle.putBundle("notification.superx.island", islandBundle);
            bundle.putBundle("notification.superx.capsule", capsuleInfos);
        }
    }

    public Bundle createBaseBundle(int iconRes, String title, String content) {
        Bundle result = new Bundle();
        result.putParcelable("notification.superx.baseInfos.icon", Icon.createWithResource(this.mContext, iconRes));
        result.putString("notification.superx.baseInfos.title", title);
        result.putString("notification.superx.baseInfos.content", content);
        result.putInt("notification.superx.baseInfos.subInfo", 3);
        return result;
    }

    private boolean isWechatInstalled() {
        try {
            if (this.mPackageManagerInternal == null) {
                this.mPackageManagerInternal = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
            }
            if (this.mPackageManagerInternal == null) {
                return false;
            }
            boolean result = this.mPackageManagerInternal.getPackageInfo("com.tencent.mm", BufferUsage.SENSOR_DIRECT_DATA, 1000, this.mZenModeHelper.mUser) != null;
            return result;
        } catch (Exception e) {
            return false;
        }
    }

    private void addShareToWechatActionIfNeed(Notification.Builder builder, boolean isShowWeChatIcon) {
        if (this.mSupportFocusMode && this.mIsOS3 && isShowWeChatIcon) {
            builder.addAction(new Notification.Action.Builder((Icon) null, this.mContext.getResources().getString(51249404), this.mShareToWechatPi).build());
        }
    }

    public void observe(ContentResolver resolver, ContentObserver contentObserver) {
        resolver.registerContentObserver(this.ZEN_GROUP, false, contentObserver);
        resolver.registerContentObserver(this.DRIVE_MODE, false, contentObserver, -1);
        resolver.registerContentObserver(this.SHIELD_NOTIFICATION, false, contentObserver, -1);
        resolver.registerContentObserver(this.ZEN_MESSAGE_GROUP, false, contentObserver);
        resolver.registerContentObserver(this.CURRENT_GAME_PACKAGE, false, contentObserver, -1);
        resolver.registerContentObserver(this.BLOCK_NOTIFICATION_FOR_GAME_MODE, false, contentObserver, -1);
        resolver.registerContentObserver(ALLOW_INTERCEPTION, false, contentObserver, -1);
        resolver.registerContentObserver(URI_SUPERX_NOTIFICATION_SWITCH, false, contentObserver, -1);
        resolver.registerContentObserver(URI_ASSISTANT_SWITCH, false, contentObserver, -1);
        resolver.registerContentObserver(this.BLOCK_NOTIFICATION_ON, false, contentObserver, -1);
        resolver.registerContentObserver(this.BLOCK_NOTIFICATION_SOUND_VIBRATE, false, contentObserver, -1);
    }

    public void update(Uri uri, ZenModeConfig mConfig, SparseArray<ZenModeConfig> mConfigs) {
        updatePriorityGroups(uri, mConfig);
        if (this.DRIVE_MODE.equals(uri) || this.SHIELD_NOTIFICATION.equals(uri)) {
            this.mNotInterruptDuringDrive = computeDriveMode();
        }
        if (this.CURRENT_GAME_PACKAGE.equals(uri) || this.BLOCK_NOTIFICATION_FOR_GAME_MODE.equals(uri) || this.BLOCK_NOTIFICATION_ON.equals(uri) || this.BLOCK_NOTIFICATION_SOUND_VIBRATE.equals(uri)) {
            this.mNotInterruptDuringGame = computeGameMode();
        }
        if (ALLOW_INTERCEPTION.equals(uri)) {
            ZenModeConfig newConfig = mConfig.copy();
            int interceptionState = Settings.System.getIntForUser(this.mContext.getContentResolver(), KEY_ALLOW_INTERCEPTION, 1, -2);
            VSlog.d(TAG, "interception_state_changed " + interceptionState);
            newConfig.setNotAllowInterception(interceptionState == 0);
            this.mZenModeHelper.setConfig(newConfig, (ComponentName) null, 3, "interception_state_changed", Binder.getCallingUid());
        }
        if (this.mIsOS5) {
            return;
        }
        if (URI_SUPERX_NOTIFICATION_SWITCH.equals(uri) || URI_ASSISTANT_SWITCH.equals(uri)) {
            this.mSuperXNotificationOn = Settings.System.getIntForUser(this.mContext.getContentResolver(), "superx_notification_com_vivo_assistant_focusmode", 1, -2) == 1 && Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "vivo.assistant.jovi.switch", 0, -2) == 1;
            maybeReSendZenNoti(false);
            VSlog.d(TAG, "URI_SUPERX_NOTIFICATION_SWITCH change = " + this.mSuperXNotificationOn);
        }
    }

    private void updatePriorityGroups(Uri uri, ZenModeConfig originConfig) {
        ZenModeConfig originConfig2;
        boolean callsGroupUpdate = false;
        boolean messagesGroupUpdate = false;
        String targetSettingsName = "zen_mode_contacts_group";
        if (this.ZEN_GROUP.equals(uri)) {
            callsGroupUpdate = true;
        } else if (this.ZEN_MESSAGE_GROUP.equals(uri)) {
            messagesGroupUpdate = true;
            targetSettingsName = "zen_mode_messages_group";
        }
        if (!this.mSupportFocusMode) {
            originConfig2 = originConfig;
        } else {
            originConfig2 = this.mFocusModeConfigs.get(0);
        }
        if (callsGroupUpdate || messagesGroupUpdate) {
            long targetGroupId = Settings.Global.getLong(this.mContext.getContentResolver(), targetSettingsName, -1L);
            long originId = callsGroupUpdate ? originConfig2.groupid : originConfig2.messageGroupId;
            if (originId != targetGroupId) {
                VSlog.d(TAG, "update group id from " + originConfig2.groupid + " to " + targetGroupId);
                ZenModeConfig newConfig = originConfig2.copy();
                int fixedId = (int) (targetGroupId == -1 ? targetGroupId : 10 + targetGroupId);
                if (callsGroupUpdate) {
                    newConfig.groupid = fixedId;
                    if (fixedId != -1) {
                        newConfig.allowCallsFrom = fixedId;
                    }
                } else {
                    newConfig.messageGroupId = fixedId;
                    if (fixedId != -1) {
                        newConfig.allowMessagesFrom = fixedId;
                    }
                }
                if (!this.mSupportFocusMode || this.mCurrentFocusMode <= 0) {
                    this.mFocusModeConfigs.put(0, newConfig);
                    this.mZenModeHelper.setConfig(newConfig, (ComponentName) null, 3, "group_changed", Binder.getCallingUid());
                }
            }
        }
    }

    public boolean populateZenRule(AutomaticZenRule automaticZenRule, ZenModeConfig.ZenRule rule) {
        boolean result = false;
        if (automaticZenRule.getFocusMode() == -1) {
            rule.focusModeId = 0;
        } else {
            rule.focusModeId = automaticZenRule.getFocusMode();
        }
        if (isSystemUICalling(Binder.getCallingUid())) {
            rule.temporary = true;
        }
        if (rule.mFocusModeCategory != automaticZenRule.getCategoryType()) {
            if (rule.snoozing) {
                rule.snoozing = false;
            }
            result = true;
        }
        rule.mFocusModeCategory = automaticZenRule.getCategoryType();
        return result;
    }

    private boolean isSystemUICalling(int uid) {
        int systemuiUid = 0;
        try {
            systemuiUid = AppGlobals.getPackageManager().getApplicationInfo("com.android.systemui", 0L, UserHandle.getCallingUserId()).uid;
        } catch (Exception e) {
            VSlog.e(TAG, "failed to get systemui uid");
        }
        return uid == systemuiUid;
    }

    public boolean shouldIntercept() {
        if (this.mNotInterruptDuringDrive) {
            VSlog.d(TAG, "Do not intercept during drive ");
            return true;
        }
        return false;
    }

    public boolean shouldInterceptByGameMode() {
        if (this.mNotInterruptDuringGame) {
            VSlog.d(TAG, "Do not intercept during game mode");
            return true;
        }
        return false;
    }

    private boolean computeDriveMode() {
        boolean driveModeEnabled = Settings.System.getIntForUser(this.mContext.getContentResolver(), "drive_mode_enabled", 0, -2) == 1;
        boolean shieldNotificationEnabled = Settings.System.getIntForUser(this.mContext.getContentResolver(), "shield_notification_reminder_enabled", 0, -2) == 1;
        return driveModeEnabled && shieldNotificationEnabled;
    }

    private void registerBroadcastReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.intent.action.PACKAGE_ADDED");
        filter.addDataScheme("package");
        this.mContext.registerReceiverAsUser(this.mPackageReceiver, UserHandle.ALL, filter, null, null, 4);
        this.mFocusModeWithHealthReceiver = new BroadcastReceiver() { // from class: com.android.server.notification.VivoZenModeHelperImpl.1
            /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
            /* JADX WARN: Removed duplicated region for block: B:6:0x0018  */
            @Override // android.content.BroadcastReceiver
            /*
                Code decompiled incorrectly, please refer to instructions dump.
                To view partially-correct code enable 'Show inconsistent code' option in preferences
            */
            public void onReceive(android.content.Context r10, android.content.Intent r11) {
                /*
                    r9 = this;
                    com.android.server.notification.VivoZenModeHelperImpl r0 = com.android.server.notification.VivoZenModeHelperImpl.this
                    com.android.server.notification.ZenModeHelper r0 = com.android.server.notification.VivoZenModeHelperImpl.m3117$$Nest$fgetmZenModeHelper(r0)
                    java.lang.Object r0 = r0.mConfigLock
                    monitor-enter(r0)
                    java.lang.String r1 = r11.getAction()     // Catch: java.lang.Throwable -> La1
                    r2 = -1
                    r3 = 0
                    int r4 = r1.hashCode()     // Catch: java.lang.Throwable -> La1
                    r5 = 0
                    r6 = 1
                    switch(r4) {
                        case -1634375449: goto L37;
                        case -1270741105: goto L2d;
                        case -738281867: goto L23;
                        case 1051836885: goto L19;
                        default: goto L18;
                    }     // Catch: java.lang.Throwable -> La1
                L18:
                    goto L41
                L19:
                    java.lang.String r4 = "com.vivo.health.sport.state.begin"
                    boolean r4 = r1.equals(r4)     // Catch: java.lang.Throwable -> La1
                    if (r4 == 0) goto L18
                    r4 = 2
                    goto L42
                L23:
                    java.lang.String r4 = "com.vivo.healthwidget.sleepdetect.start"
                    boolean r4 = r1.equals(r4)     // Catch: java.lang.Throwable -> La1
                    if (r4 == 0) goto L18
                    r4 = r5
                    goto L42
                L2d:
                    java.lang.String r4 = "com.vivo.healthwidget.sleepdetect.stop"
                    boolean r4 = r1.equals(r4)     // Catch: java.lang.Throwable -> La1
                    if (r4 == 0) goto L18
                    r4 = r6
                    goto L42
                L37:
                    java.lang.String r4 = "com.vivo.health.sport.state.finish"
                    boolean r4 = r1.equals(r4)     // Catch: java.lang.Throwable -> La1
                    if (r4 == 0) goto L18
                    r4 = 3
                    goto L42
                L41:
                    r4 = -1
                L42:
                    switch(r4) {
                        case 0: goto L49;
                        case 1: goto L4f;
                        case 2: goto L46;
                        case 3: goto L47;
                        default: goto L45;
                    }     // Catch: java.lang.Throwable -> La1
                L45:
                    goto L56
                L46:
                    r3 = 1
                L47:
                    r2 = 4
                    goto L56
                L49:
                    r3 = 1
                    com.android.server.notification.VivoZenModeHelperImpl r4 = com.android.server.notification.VivoZenModeHelperImpl.this     // Catch: java.lang.Throwable -> La1
                    com.android.server.notification.VivoZenModeHelperImpl.m3119$$Nest$fputmFocusModeFromSleep(r4, r6)     // Catch: java.lang.Throwable -> La1
                L4f:
                    r2 = 2
                    com.android.server.notification.VivoZenModeHelperImpl r4 = com.android.server.notification.VivoZenModeHelperImpl.this     // Catch: java.lang.Throwable -> La1
                    com.android.server.notification.VivoZenModeHelperImpl.m3119$$Nest$fputmFocusModeFromSleep(r4, r6)     // Catch: java.lang.Throwable -> La1
                L56:
                    java.lang.String r4 = "ZenModeHelper"
                    java.lang.StringBuilder r7 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> La1
                    r7.<init>()     // Catch: java.lang.Throwable -> La1
                    java.lang.String r8 = "mFocusModeWithHealthReceived, action = "
                    java.lang.StringBuilder r7 = r7.append(r8)     // Catch: java.lang.Throwable -> La1
                    java.lang.StringBuilder r7 = r7.append(r1)     // Catch: java.lang.Throwable -> La1
                    java.lang.String r8 = " targetFocusMode = "
                    java.lang.StringBuilder r7 = r7.append(r8)     // Catch: java.lang.Throwable -> La1
                    java.lang.StringBuilder r7 = r7.append(r2)     // Catch: java.lang.Throwable -> La1
                    java.lang.String r8 = " startAction = "
                    java.lang.StringBuilder r7 = r7.append(r8)     // Catch: java.lang.Throwable -> La1
                    java.lang.StringBuilder r7 = r7.append(r3)     // Catch: java.lang.Throwable -> La1
                    java.lang.String r7 = r7.toString()     // Catch: java.lang.Throwable -> La1
                    vivo.util.VSlog.d(r4, r7)     // Catch: java.lang.Throwable -> La1
                    if (r3 == 0) goto L97
                    com.android.server.notification.VivoZenModeHelperImpl r4 = com.android.server.notification.VivoZenModeHelperImpl.this     // Catch: java.lang.Throwable -> La1
                    java.lang.String r7 = "com.vivo.health"
                    android.service.notification.ZenModeConfig$ZenRule r4 = com.android.server.notification.VivoZenModeHelperImpl.m3126$$Nest$mgenerateAutoFocusRequestLocked(r4, r2, r7, r6, r5)     // Catch: java.lang.Throwable -> La1
                    if (r4 == 0) goto L96
                    com.android.server.notification.VivoZenModeHelperImpl r5 = com.android.server.notification.VivoZenModeHelperImpl.this     // Catch: java.lang.Throwable -> La1
                    java.lang.String r6 = "com.vivo.health"
                    com.android.server.notification.VivoZenModeHelperImpl.m3124$$Nest$mapplyNewAutoFocusRequestLocked(r5, r4, r2, r6)     // Catch: java.lang.Throwable -> La1
                L96:
                    goto L9f
                L97:
                    com.android.server.notification.VivoZenModeHelperImpl r4 = com.android.server.notification.VivoZenModeHelperImpl.this     // Catch: java.lang.Throwable -> La1
                    java.lang.String r5 = "com.vivo.health"
                    r6 = 0
                    com.android.server.notification.VivoZenModeHelperImpl.m3124$$Nest$mapplyNewAutoFocusRequestLocked(r4, r6, r2, r5)     // Catch: java.lang.Throwable -> La1
                L9f:
                    monitor-exit(r0)     // Catch: java.lang.Throwable -> La1
                    return
                La1:
                    r1 = move-exception
                    monitor-exit(r0)     // Catch: java.lang.Throwable -> La1
                    throw r1
                */
                throw new UnsupportedOperationException("Method not decompiled: com.android.server.notification.VivoZenModeHelperImpl.AnonymousClass1.onReceive(android.content.Context, android.content.Intent):void");
            }
        };
        IntentFilter filter2 = new IntentFilter();
        filter2.addAction("com.vivo.healthwidget.sleepdetect.start");
        filter2.addAction("com.vivo.healthwidget.sleepdetect.stop");
        filter2.addAction("com.vivo.health.sport.state.begin");
        filter2.addAction("com.vivo.health.sport.state.finish");
        this.mContext.registerReceiverAsUser(this.mFocusModeWithHealthReceiver, UserHandle.ALL, filter2, null, null, 2);
        this.mDisableFocusReceiver = new BroadcastReceiver() { // from class: com.android.server.notification.VivoZenModeHelperImpl.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                if ("vivo.intent.action.zen.disabled".equals(intent.getAction())) {
                    VivoZenModeHelperImpl.this.notificationClick("vivo.intent.action.zen.disabled");
                    VivoZenModeHelperImpl.this.mZenModeHelper.setManualZenMode(0, (Uri) null, 5, "disableFocus", VivoPermissionUtils.OS_PKG, Binder.getCallingUid());
                    Settings.Global.putInt(VivoZenModeHelperImpl.this.mContext.getContentResolver(), "vivo_focus_changed_manually", 1);
                }
            }
        };
        this.mContext.registerReceiverAsUser(this.mDisableFocusReceiver, UserHandle.ALL, new IntentFilter("vivo.intent.action.zen.disabled"), null, null, 2);
        this.mUpLoadDataReceiver = new BroadcastReceiver() { // from class: com.android.server.notification.VivoZenModeHelperImpl.3
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                if (VivoZenModeHelperImpl.ACTION_START_UPLOAD.equals(intent.getAction())) {
                    VivoZenModeHelperImpl.this.collectWeeklyData();
                    VivoZenModeHelperImpl.this.mUploadTime = VivoZenModeHelperImpl.this.getNextSundayTime();
                    VivoZenModeHelperImpl.this.registerAlarm(VivoZenModeHelperImpl.this.mUploadTime, VivoZenModeHelperImpl.ACTION_START_UPLOAD);
                }
            }
        };
        this.mContext.registerReceiverAsUser(this.mUpLoadDataReceiver, UserHandle.ALL, new IntentFilter(ACTION_START_UPLOAD), "com.vivo.notification.MANAGE_ZEN_POLICY", null, 4);
        IntentFilter netFilter = new IntentFilter();
        netFilter.addAction("android.net.conn.CONNECTIVITY_CHANGE");
        netFilter.addAction(ACTION_START_UPDATE_ESSENTIAL_DAYS);
        this.mClockDataReceiver = new BroadcastReceiver() { // from class: com.android.server.notification.VivoZenModeHelperImpl.4
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                VSlog.d(VivoZenModeHelperImpl.TAG, "get Holiday Info receiver action " + intent.getAction());
                if (VivoZenModeHelperImpl.this.mPackageManagerInternal == null) {
                    VivoZenModeHelperImpl.this.mPackageManagerInternal = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
                }
                if (VivoZenModeHelperImpl.this.mPackageManagerInternal.getPackageInfo("com.android.BBKClock", BufferUsage.SENSOR_DIRECT_DATA, 1000, VivoZenModeHelperImpl.this.mZenModeHelper.mUser) != null) {
                    VSlog.d(VivoZenModeHelperImpl.TAG, "BBKClock have been exist");
                    return;
                }
                boolean directUpdateEssentialDays = VivoZenModeHelperImpl.ACTION_START_UPDATE_ESSENTIAL_DAYS.equals(intent.getAction());
                if (directUpdateEssentialDays) {
                    VivoZenModeHelperImpl.this.readEssentialDays();
                    VivoZenModeHelperImpl.this.mLastUpdateHolidayInformsTime = VivoZenModeHelperImpl.this.getNextSundayTime();
                    VivoZenModeHelperImpl.this.registerAlarm(VivoZenModeHelperImpl.this.mLastUpdateHolidayInformsTime, VivoZenModeHelperImpl.ACTION_START_UPDATE_ESSENTIAL_DAYS);
                    return;
                }
                if (VivoZenModeHelperImpl.this.mCM == null) {
                    VivoZenModeHelperImpl.this.mCM = (ConnectivityManager) VivoZenModeHelperImpl.this.mContext.getSystemService("connectivity");
                }
                NetworkInfo activeNetworkInfo = VivoZenModeHelperImpl.this.mCM.getActiveNetworkInfo();
                VSlog.d(VivoZenModeHelperImpl.TAG, "The network is connect " + (activeNetworkInfo != null && activeNetworkInfo.isConnected()));
                if ("android.net.conn.CONNECTIVITY_CHANGE".equals(intent.getAction()) && activeNetworkInfo != null && activeNetworkInfo.isConnected()) {
                    if (VivoZenModeHelperImpl.this.mWorkDays.size() == 0 || System.currentTimeMillis() - VivoZenModeHelperImpl.this.mLastUpdateHolidayInformsTime > VivoZenModeHelperImpl.ONE_WEEK_TIME) {
                        VivoZenModeHelperImpl.this.mLastUpdateHolidayInformsTime = VivoZenModeHelperImpl.this.getNextSundayTime();
                        VSlog.d(VivoZenModeHelperImpl.TAG, "StartReadEssentialDays from ClockServer");
                        VivoZenModeHelperImpl.this.readEssentialDays();
                        VivoZenModeHelperImpl.this.registerAlarm(VivoZenModeHelperImpl.this.mLastUpdateHolidayInformsTime, VivoZenModeHelperImpl.ACTION_START_UPDATE_ESSENTIAL_DAYS);
                    }
                }
            }
        };
        this.mContext.registerReceiverAsUser(this.mClockDataReceiver, UserHandle.ALL, netFilter, "com.vivo.notification.MANAGE_ZEN_POLICY", null, 4);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void applyNewAutoFocusRequestLocked(final ZenModeConfig.ZenRule autoFocusRequest, int focusId, String requestPkg) {
        ZenModeConfig config = this.mZenModeHelper.mConfig.copy();
        List<ZenModeConfig.ZenRule> autoFocusRequests = config.getAutoFocusRequests();
        if (autoFocusRequest != null) {
            if (autoFocusRequests.stream().noneMatch(new Predicate() { // from class: com.android.server.notification.VivoZenModeHelperImpl$$ExternalSyntheticLambda2
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoZenModeHelperImpl.lambda$applyNewAutoFocusRequestLocked$1(autoFocusRequest, (ZenModeConfig.ZenRule) obj);
                }
            })) {
                autoFocusRequests.add(autoFocusRequest);
                config.setAutoFocusRequests(autoFocusRequests);
            }
            switchFocusModeIfNeedLocked(config, autoFocusRequest.enabled ? 2 : 1);
            boolean changed = autoFocusRequest.enabled;
        } else {
            int size = autoFocusRequests.size();
            int index = size - 1;
            while (true) {
                if (index < 0) {
                    break;
                }
                ZenModeConfig.ZenRule rule = autoFocusRequests.get(index);
                if (rule.focusModeId != focusId || !TextUtils.equals(rule.pkg, requestPkg) || !TextUtils.equals(rule.enabler, requestPkg) || rule.mIsFromWatch) {
                    index--;
                } else {
                    autoFocusRequests.remove(rule);
                    config.setAutoFocusRequests(autoFocusRequests);
                    boolean removeManualRule = rule.enabled;
                    switchFocusModeIfNeedLocked(config, 2);
                    break;
                }
            }
        }
        this.mZenModeHelper.setConfig(config, (ComponentName) null, 5, "auto_focus_request", Binder.getCallingUid());
    }

    static /* synthetic */ boolean lambda$applyNewAutoFocusRequestLocked$1(ZenModeConfig.ZenRule autoFocusRequest, ZenModeConfig.ZenRule zenRule) {
        return zenRule.focusModeId == autoFocusRequest.focusModeId && TextUtils.equals(zenRule.pkg, autoFocusRequest.pkg) && TextUtils.equals(zenRule.enabler, autoFocusRequest.enabler);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public ZenModeConfig.ZenRule generateAutoFocusRequestLocked(int focusId, String requestPkg, int type, boolean isFromWatch) {
        if (this.mFocusModeConfigs.contains(focusId) && !TextUtils.isEmpty(requestPkg)) {
            ZenModeConfig.ZenRule autoFocusRequest = new ZenModeConfig.ZenRule();
            autoFocusRequest.focusModeId = focusId;
            autoFocusRequest.pkg = requestPkg;
            autoFocusRequest.enabler = requestPkg;
            autoFocusRequest.enabled = autoFocusEnabledLocked(focusId, type);
            autoFocusRequest.creationTime = System.currentTimeMillis();
            autoFocusRequest.id = ZenModeConfig.newRuleId();
            autoFocusRequest.modifiedTime = autoFocusRequest.creationTime;
            autoFocusRequest.mIsFromWatch = isFromWatch;
            return autoFocusRequest;
        }
        return null;
    }

    private boolean autoFocusEnabledLocked(int focusId, int type) {
        if (!this.mFocusModeConfigs.contains(focusId)) {
            return false;
        }
        boolean result = this.mFocusModeConfigs.get(focusId).isAutoFocus() && (type == -2 || (this.mFocusModeConfigs.get(focusId).getAutomaticallyFocusFlags() & type) != 0);
        return result;
    }

    public List<NotificationManager.Policy> getAllFocusMode() {
        SparseArray<ZenModeConfig> clonedConfigs;
        List<NotificationManager.Policy> tempPolicies = new ArrayList<>();
        synchronized (this.mZenModeHelper.mConfigLock) {
            clonedConfigs = this.mFocusModeConfigs.clone();
        }
        int size = clonedConfigs.size();
        for (int i = 0; i < size; i++) {
            int key = clonedConfigs.keyAt(i);
            tempPolicies.add(clonedConfigs.get(key).toNotificationPolicy());
        }
        return tempPolicies;
    }

    public NotificationManager.Policy getFocusModePolicyById(int focusId) {
        synchronized (this.mZenModeHelper.mConfigLock) {
            if (!this.mFocusModeConfigs.contains(focusId)) {
                return null;
            }
            return this.mFocusModeConfigs.get(focusId).toNotificationPolicy();
        }
    }

    public List<AllowedContact> getAllowedContacts(boolean isCall) {
        if (this.mSupportFocusMode) {
            if (isCall) {
                return this.mFocusModeConfigs.get(this.mCurrentFocusMode).getAllowedContactsForCall();
            }
            return this.mFocusModeConfigs.get(this.mCurrentFocusMode).getAllowedContactsForMessage();
        }
        return null;
    }

    public void refreshDesignatedContacts() {
        if (this.mIOHandler == null) {
            this.mIOHandler = new H(IoThread.getHandler().getLooper());
        }
        if (!this.mIOHandler.hasMessages(101)) {
            this.mIOHandler.sendEmptyMessageDelayed(101, 3000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshDesignatedContactsInternal() {
        SparseArray<List<AllowedContact>> currentDesignatedCalls;
        SparseArray<List<AllowedContact>> currentDesignatedMessages;
        ArraySet<Long> allIdSet = new ArraySet<>();
        synchronized (this.mZenModeHelper.mConfigLock) {
            int configsSize = this.mFocusModeConfigs.size();
            currentDesignatedCalls = new SparseArray<>(configsSize);
            currentDesignatedMessages = new SparseArray<>(configsSize);
            for (int i = 0; i < configsSize; i++) {
                int focusKey = this.mFocusModeConfigs.keyAt(i);
                ZenModeConfig config = this.mFocusModeConfigs.get(focusKey);
                if (config != null) {
                    stashContacts(currentDesignatedCalls, allIdSet, config.getAllowedContactsForCall(), config.getFocusMode());
                    stashContacts(currentDesignatedMessages, allIdSet, config.getAllowedContactsForMessage(), config.getFocusMode());
                }
            }
        }
        Iterator<Long> it = allIdSet.iterator();
        while (it.hasNext()) {
            long id = it.next().longValue();
            Cursor nameCursor = this.mContext.getContentResolver().query(ContactsContract.Contacts.CONTENT_URI, new String[]{"_id", "display_name"}, "_id=?", new String[]{String.valueOf(id)}, null);
            Cursor phoneNumberCursor = this.mContext.getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, new String[]{"contact_id", VivoMediaMetricsHWContent.EPM_EventData.DATA1}, "contact_id=?", new String[]{String.valueOf(id)}, null);
            if (nameCursor != null) {
                if (nameCursor.getCount() == 0) {
                    if (ZenModeHelper.DEBUG) {
                        VSlog.d(TAG, "no contact data for " + id + ", try remove it");
                    }
                    removeContactsFromList(currentDesignatedCalls, id);
                    removeContactsFromList(currentDesignatedMessages, id);
                    nameCursor.close();
                    if (phoneNumberCursor != null) {
                        phoneNumberCursor.close();
                    }
                } else {
                    while (nameCursor.moveToNext()) {
                        long contactId = nameCursor.getLong(nameCursor.getColumnIndex("_id"));
                        String name = nameCursor.getString(nameCursor.getColumnIndex("display_name"));
                        refreshContactsName(currentDesignatedCalls, contactId, name);
                        refreshContactsName(currentDesignatedMessages, contactId, name);
                    }
                    nameCursor.close();
                }
            }
            if (phoneNumberCursor != null) {
                long tempId = -1000;
                List<String> phoneNumbers = new ArrayList<>();
                while (phoneNumberCursor.moveToNext()) {
                    long contactId2 = phoneNumberCursor.getLong(phoneNumberCursor.getColumnIndex("contact_id"));
                    String number = phoneNumberCursor.getString(phoneNumberCursor.getColumnIndex(VivoMediaMetricsHWContent.EPM_EventData.DATA1));
                    tempId = contactId2;
                    phoneNumbers.add(number);
                }
                refreshPhoneNumbers(currentDesignatedCalls, tempId, phoneNumbers);
                refreshPhoneNumbers(currentDesignatedMessages, tempId, phoneNumbers);
                phoneNumberCursor.close();
            }
        }
        applyContactsChange(currentDesignatedCalls, true);
        applyContactsChange(currentDesignatedMessages, false);
        if (this.mSupportFocusMode) {
            Message message = this.mMainHandler.obtainMessage(102);
            if (this.mMainHandler.hasMessages(102)) {
                this.mMainHandler.removeMessages(102);
            }
            this.mMainHandler.sendMessageDelayed(message, 0L);
        }
    }

    private void removeContactsFromList(SparseArray<List<AllowedContact>> currentDesignatedContacts, long id) {
        int arraySize = currentDesignatedContacts.size();
        for (int i = 0; i < arraySize; i++) {
            int focusKey = currentDesignatedContacts.keyAt(i);
            List<AllowedContact> contacts = currentDesignatedContacts.get(focusKey);
            int contactsSize = contacts.size();
            for (int j = contactsSize - 1; j >= 0; j--) {
                if (contacts.get(j).getContactID() == id && "0".equals(contacts.get(j).getDataSource())) {
                    contacts.remove(j);
                }
            }
        }
    }

    private void applyContactsChange(SparseArray<List<AllowedContact>> currentDesignatedContacts, boolean isCall) {
        int callsSize = currentDesignatedContacts.size();
        for (int i = 0; i < callsSize; i++) {
            int focusKey = currentDesignatedContacts.keyAt(i);
            List<AllowedContact> contacts = currentDesignatedContacts.get(focusKey);
            synchronized (this.mZenModeHelper.mConfigLock) {
                if (isCall) {
                    this.mFocusModeConfigs.get(focusKey).setAllowedContactsForCall(contacts);
                } else {
                    this.mFocusModeConfigs.get(focusKey).setAllowedContactsForMessage(contacts);
                }
            }
        }
    }

    private void refreshPhoneNumbers(SparseArray<List<AllowedContact>> currentDesignatedContacts, long tempId, List<String> phoneNumbers) {
        int callsSize = currentDesignatedContacts.size();
        for (int i = 0; i < callsSize; i++) {
            int focusKey = currentDesignatedContacts.keyAt(i);
            List<AllowedContact> contacts = currentDesignatedContacts.get(focusKey);
            Iterator<AllowedContact> it = contacts.iterator();
            while (true) {
                if (it.hasNext()) {
                    AllowedContact contact = it.next();
                    if (contact.getContactID() == tempId) {
                        contact.setPhoneNum(phoneNumbers);
                        break;
                    }
                }
            }
        }
    }

    private void refreshContactsName(SparseArray<List<AllowedContact>> currentDesignatedContacts, long contactId, String name) {
        int callsSize = currentDesignatedContacts.size();
        for (int i = 0; i < callsSize; i++) {
            int focusKey = currentDesignatedContacts.keyAt(i);
            List<AllowedContact> contacts = currentDesignatedContacts.get(focusKey);
            Iterator<AllowedContact> it = contacts.iterator();
            while (true) {
                if (it.hasNext()) {
                    AllowedContact contact = it.next();
                    if (contact.getContactID() == contactId) {
                        contact.setContactName(name);
                        break;
                    }
                }
            }
        }
    }

    private void stashContacts(SparseArray<List<AllowedContact>> currentDesignatedContact, ArraySet<Long> allIdSet, List<AllowedContact> configContacts, int focusMode) {
        if (configContacts != null) {
            currentDesignatedContact.put(focusMode, configContacts);
            for (AllowedContact contact : configContacts) {
                if (contact != null) {
                    allIdSet.add(Long.valueOf(contact.getContactID()));
                }
            }
        }
    }

    public boolean setFocusModePolicy(NotificationManager.Policy policy, int focusMode) {
        boolean z;
        if (!isValidPolicy(policy)) {
            return false;
        }
        synchronized (this.mZenModeHelper.mConfigLock) {
            int action = 1;
            if (this.mFocusModeConfigs.contains(focusMode)) {
                ZenModeConfig currentConfig = this.mFocusModeConfigs.get(focusMode);
                ZenModeConfig modifiedConfig = currentConfig.copy();
                modifiedConfig.applyNotificationPolicy(policy);
                if (currentConfig.getFocusMode() != 0) {
                    z = currentConfig.getAllowedPackages().size() > 0;
                } else {
                    z = currentConfig.areChannelsBypassingDnd;
                }
                modifiedConfig.areChannelsBypassingDnd = z;
                if (modifiedConfig.equals(currentConfig)) {
                    VSlog.d(TAG, "no changes");
                    return false;
                }
                if (ZenModeHelper.DEBUG) {
                    VSlog.d(TAG, "setFocusModePolicy, policy = " + policy);
                }
                if (focusMode == 0 && currentConfig.isAutoFocus() != modifiedConfig.isAutoFocus()) {
                    Settings.Global.putInt(this.mContext.getContentResolver(), "zen_mode_shecdul_", modifiedConfig.isAutoFocus() ? 1 : 0);
                }
                if (currentConfig.getStatus() != 2) {
                    action = 2;
                }
                this.mFocusModeConfigs.put(focusMode, modifiedConfig);
                ensureAutomaticPkgAppearOnce(this.mFocusModeConfigs, modifiedConfig);
                updateAutomaticRuleTime(focusMode, System.currentTimeMillis());
                if (modifiedConfig.getFocusMode() == 2) {
                    Settings.Global.putInt(this.mContext.getContentResolver(), "vivo_automacally_focus_flag", modifiedConfig.isAutoFocus() ? modifiedConfig.getAutomaticallyFocusFlags() : 0);
                }
                if (focusMode == 2 || focusMode == 4) {
                    NotificationManager.Policy currentPolicy = currentConfig.toNotificationPolicy();
                    if (focusMode == 2 && policy.getAutoFocus() != currentPolicy.getAutoFocus()) {
                        notifySleepAutoSwitchChanged(policy.getAutoFocus(), focusMode);
                    }
                }
                if (refreshAutoFocusStateLocked(focusMode, this.mZenModeHelper.mConfig, modifiedConfig.getAutomaticallyFocusFlags())) {
                    switchFocusModeIfNeedLocked(this.mZenModeHelper.mConfig, 1);
                    if (modifiedConfig.getFocusMode() != this.mZenModeHelper.mConfig.getFocusMode()) {
                        this.mZenModeHelper.setConfigLocked(this.mZenModeHelper.mConfig, (ComponentName) null, 5, "focus_config_changed", Binder.getCallingUid());
                    }
                }
                onFocusConfigChanged(modifiedConfig);
            } else {
                ZenModeConfig config = new ZenModeConfig();
                config.applyNotificationPolicy(policy);
                this.mFocusModeConfigs.put(focusMode, config);
                action = 2;
                updateAutomaticRuleTime(focusMode, System.currentTimeMillis());
            }
            notifyPolicyChanged(focusMode, action, -1);
            this.mFocusModeConfigsForUsers.put(this.mZenModeHelper.mUser, this.mFocusModeConfigs);
            return true;
        }
    }

    private void ensureAutomaticPkgAppearOnce(SparseArray<ZenModeConfig> focusModeConfigs, ZenModeConfig modifiedConfig) {
        ZenModeConfig config;
        List<String> uidWithPkgsToCheck;
        int size = focusModeConfigs.size();
        if (modifiedConfig.getAutomaticZenUidWithPkgs() != null && modifiedConfig.getAutomaticZenUidWithPkgs().size() > 0) {
            List<String> effectiveUidWithPkgs = modifiedConfig.getAutomaticZenUidWithPkgs();
            for (int keyIndex = 0; keyIndex < size; keyIndex++) {
                int key = focusModeConfigs.keyAt(keyIndex);
                if (key != modifiedConfig.getFocusMode() && (uidWithPkgsToCheck = (config = focusModeConfigs.get(key)).getAutomaticZenUidWithPkgs()) != null && uidWithPkgsToCheck.size() > 0) {
                    config.getAutomaticZenUidWithPkgs().removeAll(effectiveUidWithPkgs);
                }
            }
        }
    }

    private void notifySleepAutoSwitchChanged(boolean z, int i) {
        if (this.mFocusModeConfigs.contains(i)) {
            Settings.Global.putInt(this.mContext.getContentResolver(), "vivo_sleep_mode_auto_switch_changed", z ? 1 : 0);
        }
    }

    private void notifyPolicyChanged(int focusMode, int focusModeAction, int foregroundAppRuleChanged) {
        if (this.mFocusModeConfigs.contains(focusMode)) {
            Intent focusChangedIntent = new Intent("com.vivo.internal.focus_mode_policy_changed");
            focusChangedIntent.putExtra("changed_focus_mode", focusMode);
            focusChangedIntent.putExtra("changed_focus_action", focusModeAction);
            if (foregroundAppRuleChanged != -1) {
                focusChangedIntent.putExtra("changed_focus_foreground_app_rule", foregroundAppRuleChanged);
            }
            this.mContext.sendBroadcast(focusChangedIntent, "com.vivo.notification.MANAGE_ZEN_POLICY");
            VSlog.d(TAG, "notifying policy changed, mode = " + focusMode);
        }
    }

    private boolean refreshAutoFocusStateLocked(int focusMode, ZenModeConfig oldConfig, int flag) {
        boolean changed = false;
        if (!oldConfig.getAutoFocusRequests().isEmpty()) {
            List<ZenModeConfig.ZenRule> autoFocusRequests = oldConfig.getAutoFocusRequests();
            int size = autoFocusRequests.size();
            for (int i = size - 1; i >= 0; i--) {
                ZenModeConfig.ZenRule rule = autoFocusRequests.get(i);
                if (rule.focusModeId == focusMode) {
                    boolean enabled = rule.enabled;
                    rule.enabled = autoFocusEnabledLocked(focusMode, flag);
                    rule.modifiedTime = System.currentTimeMillis();
                    changed = changed || enabled != rule.enabled;
                }
            }
            oldConfig.setAutoFocusRequests(autoFocusRequests);
        }
        return changed;
    }

    private boolean isValidPolicy(NotificationManager.Policy policy) {
        return (TextUtils.isEmpty(policy.getName()) || policy.getFocusMode() == -1) ? false : true;
    }

    public boolean deleteFocusMode(int focusMode) {
        synchronized (this.mZenModeHelper.mConfigLock) {
            if (!this.mFocusModeConfigs.contains(focusMode)) {
                return false;
            }
            if (focusMode <= 6) {
                ZenModeConfig toReplace = this.mDefaultFocusModeConfigs.get(focusMode).copy();
                toReplace.setStatus(0);
                this.mFocusModeConfigs.put(focusMode, toReplace);
                VSlog.d(TAG, "delete focus mode " + focusMode);
            } else {
                this.mFocusModeConfigs.delete(focusMode);
            }
            ZenModeConfig newConfig = this.mZenModeHelper.mConfig.copy();
            if (newConfig.manualRule != null && newConfig.manualRule.focusModeId == focusMode) {
                handleManualRuleRemove(newConfig);
            }
            if (!newConfig.automaticRules.isEmpty()) {
                int size = newConfig.automaticRules.size();
                for (int i = size - 1; i >= 0; i--) {
                    ZenModeConfig.ZenRule rule = (ZenModeConfig.ZenRule) newConfig.automaticRules.get(newConfig.automaticRules.keyAt(i));
                    if (rule != null && rule.focusModeId == focusMode) {
                        if (rule.focusModeId == 2) {
                            rule.enabled = false;
                            newConfig.automaticRules.put(rule.id, rule);
                        } else {
                            newConfig.automaticRules.remove(newConfig.automaticRules.keyAt(i));
                        }
                    }
                }
            }
            int size2 = this.mCurrentFocusMode;
            if (size2 == focusMode) {
                this.mCurrentFocusMode = 0;
                switchFocusModeLocked();
                switchFocusModeIfNeedLocked(newConfig, 1);
            }
            this.mZenModeHelper.setConfigLocked(newConfig, (ComponentName) null, 5, "delete_focus_mode", Binder.getCallingUid());
            notifyPolicyChanged(focusMode, 0, -1);
            return true;
        }
    }

    public int onComputeZenMode(int zen) {
        if (this.mSupportFocusMode && zen == 0) {
            List<ZenModeConfig.ZenRule> autoFocusRequests = this.mZenModeHelper.mConfig.getAutoFocusRequests();
            int size = autoFocusRequests.size();
            for (int i = 0; i < size; i++) {
                ZenModeConfig.ZenRule r = autoFocusRequests.get(i);
                if (r.enabled) {
                    if (ZenModeHelper.DEBUG) {
                        VSlog.d(TAG, "contains enabled auto focus request");
                        return 1;
                    }
                    return 1;
                }
            }
        }
        return zen;
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r14v0 */
    /* JADX WARN: Type inference failed for: r14v1 */
    /* JADX WARN: Type inference failed for: r14v4 */
    /* JADX WARN: Type inference failed for: r14v7 */
    /* JADX WARN: Type inference failed for: r14v8 */
    /* JADX WARN: Type inference failed for: r14v9 */
    public boolean setInterruptionFilterForFocusMode(String str, int i, int i2, boolean z) throws Throwable {
        ?? r14;
        Object obj;
        boolean z2 = false;
        int iZenModeFromInterruptionFilter = NotificationManager.zenModeFromInterruptionFilter(i, -1);
        int i3 = this.mCurrentFocusMode;
        this.mChangeFromActionButton = z;
        Object obj2 = this.mZenModeHelper.mConfigLock;
        synchronized (obj2) {
            try {
            } catch (Throwable th) {
                th = th;
                r14 = obj2;
            }
            if (this.mFocusModeConfigs.contains(i2) && iZenModeFromInterruptionFilter != -1) {
                long jClearCallingIdentity = Binder.clearCallingIdentity();
                if (checkFocusModeForEmergency(iZenModeFromInterruptionFilter, i2)) {
                    try {
                        UiThread.getHandler().post(new Runnable() { // from class: com.android.server.notification.VivoZenModeHelperImpl$$ExternalSyntheticLambda0
                            @Override // java.lang.Runnable
                            public final void run() {
                                this.f$0.lambda$setInterruptionFilterForFocusMode$2();
                            }
                        });
                    } catch (Throwable th2) {
                        th = th2;
                        r14 = obj2;
                    }
                } else {
                    try {
                        try {
                            Settings.Global.putInt(this.mContext.getContentResolver(), "vivo_focus_changed_manually", 1);
                            this.mCurrentFocusMode = i2;
                            r14 = 5;
                            this.mZenModeHelper.setManualZenMode(iZenModeFromInterruptionFilter, (Uri) null, 5, str, "enable_focus_mode", Binder.getCallingUid());
                            switchFocusModeLocked();
                            Binder.restoreCallingIdentity(jClearCallingIdentity);
                            try {
                                r14 = obj2;
                                try {
                                    collectZenmodeData(this.mZenModeEnabled, i2, i3, null, true, 1);
                                    z2 = true;
                                    obj = r14;
                                } catch (Throwable th3) {
                                    th = th3;
                                }
                            } catch (Throwable th4) {
                                th = th4;
                                r14 = obj2;
                            }
                        } catch (Throwable th5) {
                            Binder.restoreCallingIdentity(jClearCallingIdentity);
                            throw th5;
                        }
                    } catch (Throwable th6) {
                        th = th6;
                    }
                }
                throw th;
            }
            obj = obj2;
            return z2;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setInterruptionFilterForFocusMode$2() {
        Toast.makeText(this.mContext, this.mContext.getResources().getString(51249401), 0).show();
    }

    private boolean checkFocusModeForEmergency(int zen, int focusMode) {
        boolean hasEmergencyOrSosCall = false;
        if (zen <= 0 || focusMode != 6) {
            return false;
        }
        try {
            VivoTelephonyApiParams params = new VivoTelephonyApiParams("API_TAG_hasEmergencyOrSosCall");
            VivoTelephonyApiParams ret = getiTelephony().vivoTelephonyApi(params);
            if (ret == null) {
                return false;
            }
            hasEmergencyOrSosCall = ret.getAsBoolean("hasEmergencyOrSosCall").booleanValue();
            VSlog.d(TAG, "hasEmergencyOrSosCall = " + hasEmergencyOrSosCall);
            return hasEmergencyOrSosCall;
        } catch (Exception e) {
            VSlog.e(TAG, "check emergency error " + e.getMessage());
            return hasEmergencyOrSosCall;
        }
    }

    private ITelecomService getiTelephony() {
        if (this.iTelephony == null) {
            this.iTelephony = ITelecomService.Stub.asInterface(ServiceManager.checkService("telecom"));
        }
        return this.iTelephony;
    }

    private void startMeditationActivityIfNeed(boolean continueCount, String reason) {
        if (this.mZenModeEnabled && this.mCurrentFocusMode == 6) {
            Intent intent = new Intent("com.vivo.settings.FOCUS_MODE_MEDITATION_SETTINGS");
            if (continueCount) {
                intent.putExtra("IsContinueCount", true);
            }
            if (reason == null || !"synchronize watch focus mode".equals(reason)) {
                intent.putExtra("MeditationStartTime", -1);
            } else {
                intent.putExtra("MeditationStartTime", this.mWatchManualTimeStamp);
            }
            intent.addFlags(268435456);
            this.mContext.startActivityAsUser(intent, UserHandle.SYSTEM);
        }
    }

    public void onUpdateZenRule(ZenModeConfig newConfig, ZenModeConfig.ZenRule rule, boolean enabledStateChanged, boolean wasActive, boolean conditionChanged, boolean oldRuleEnabled) {
        if (this.mSupportFocusMode) {
            long identity = Binder.clearCallingIdentity();
            try {
                boolean isFocusModeCategoryEnabledChanged = (rule.mFocusModeCategory == 0 || !rule.enabled || oldRuleEnabled) ? false : true;
                if (rule.component != null && rule.condition == null && ((rule.mFocusModeCategory == 0 || isFocusModeCategoryEnabledChanged) && (!isFocusModeCategoryEnabledChanged || !shouldSnnozing(rule, Calendar.getInstance(), rule.mFocusModeCategory)))) {
                    rule.condition = this.mConditionProviders.findCondition(rule.component, rule.conditionId);
                }
                if (conditionChanged && rule.snoozing) {
                    rule.snoozing = false;
                }
                if (ZenModeHelper.DEBUG) {
                    VSlog.d(TAG, "rule update, rule = " + rule + " wasActive = " + wasActive + " conditionChanged = " + conditionChanged);
                }
                if (enabledStateChanged || ((wasActive != rule.isAutomaticActive() && rule.condition != null) || conditionChanged)) {
                    rule.modifiedTime = System.currentTimeMillis();
                    updateAutomaticRuleTime(rule.focusModeId, rule.modifiedTime);
                    switchFocusModeIfNeedLocked(newConfig, 1);
                }
                if (rule.condition == null && conditionChanged) {
                    this.mPendingUpdateRuleId = rule.id;
                }
                if (conditionChanged) {
                    notifyPolicyChanged(rule.focusModeId, 1, -1);
                }
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }
    }

    private ArraySet<Integer> getRuleDays(ZenModeConfig.ZenRule zenRule) {
        ArraySet<Integer> result = new ArraySet<>();
        String dayList = zenRule.conditionId.getQueryParameter("days");
        if (dayList == null) {
            return result;
        }
        String[] tokens = dayList.split("\\.");
        if (tokens.length == 0) {
            return result;
        }
        for (String str : tokens) {
            int day = tryParseInt(str);
            if (day != -1) {
                result.add(Integer.valueOf(day));
            }
        }
        return result;
    }

    private ArraySet<Integer> getCrossRuleDays(ArraySet<Integer> beforeDays, boolean containToday) {
        ArraySet<Integer> result = new ArraySet<>();
        for (int i = 0; i < beforeDays.size(); i++) {
            Integer day = beforeDays.valueAt(i);
            if (day.intValue() <= 0 || day.intValue() >= 7) {
                if (day.intValue() == 7) {
                    if (containToday) {
                        result.add(day);
                    }
                    result.add(1);
                }
            } else {
                if (containToday) {
                    result.add(day);
                }
                result.add(Integer.valueOf(day.intValue() + 1));
            }
        }
        return result;
    }

    private boolean isDayInRule(ZenModeConfig.ZenRule zenRule) {
        int dayOfWeek = Calendar.getInstance().get(7);
        ArraySet<Integer> beforeDays = getRuleDays(zenRule);
        ArraySet<Integer> afterDays = new ArraySet<>();
        boolean crossDay = isCrossDay(tryParseRuleActiveTime(zenRule), tryParseHourAndMinuteToPair(zenRule.conditionId.getQueryParameter("end")));
        if (crossDay) {
            afterDays = getCrossRuleDays(beforeDays, true);
        }
        Integer numValueOf = Integer.valueOf(dayOfWeek);
        return crossDay ? afterDays.contains(numValueOf) : beforeDays.contains(numValueOf);
    }

    private String resolveEndTimeInMode(ZenModeConfig config, ZenModeConfig.ZenRule currentActiveRule) {
        Pair<Integer, Integer> currentActiveRuleStart;
        Pair<Integer, Integer> currentActiveRuleEnd;
        int minute;
        boolean crossDay;
        int currentActiveFocusId;
        boolean crossDay2;
        String str;
        ZenModeConfig zenModeConfig = config;
        ZenModeConfig.ZenRule zenRule = currentActiveRule;
        int currentActiveFocusId2 = zenRule.focusModeId;
        if (zenModeConfig.automaticRules.size() > 0) {
            boolean crossDay3 = false;
            String str2 = "end";
            if (zenModeConfig.manualRule != null && zenModeConfig.manualRule == zenRule) {
                currentActiveRuleStart = timeToHourAndMinute(zenRule.modifiedTime);
                currentActiveRuleEnd = null;
                if (currentActiveRuleStart == null) {
                    return "-1";
                }
            } else {
                if (!ZenModeConfig.isValidScheduleConditionId(zenRule.conditionId)) {
                    return "-1";
                }
                currentActiveRuleStart = tryParseHourAndMinuteToPair(zenRule.conditionId.getQueryParameter("start"));
                currentActiveRuleEnd = tryParseHourAndMinuteToPair(zenRule.conditionId.getQueryParameter("end"));
                if (currentActiveRuleStart == null || currentActiveRuleEnd == null) {
                    return "-1";
                }
                crossDay3 = isCrossDay(currentActiveRuleStart, currentActiveRuleEnd);
            }
            ArrayList arrayList = new ArrayList(zenModeConfig.automaticRules.size());
            List<Pair<Pair<Integer, Integer>, Pair<Integer, Integer>>> timeListAfter = new ArrayList<>(zenModeConfig.automaticRules.size());
            Comparator<Pair<Pair<Integer, Integer>, Pair<Integer, Integer>>> timeComparator = new Comparator() { // from class: com.android.server.notification.VivoZenModeHelperImpl$$ExternalSyntheticLambda4
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return this.f$0.lambda$resolveEndTimeInMode$3((Pair) obj, (Pair) obj2);
                }
            };
            for (ZenModeConfig.ZenRule rule : zenModeConfig.automaticRules.values()) {
                if (rule == null || rule.focusModeId != currentActiveFocusId2 || Objects.equals(zenRule, rule) || !rule.enabled || rule.snoozing) {
                    currentActiveFocusId = currentActiveFocusId2;
                    crossDay2 = crossDay3;
                    str = str2;
                } else if (!ZenModeConfig.isValidScheduleConditionId(rule.conditionId) || !isDayInRule(rule)) {
                    currentActiveFocusId = currentActiveFocusId2;
                    crossDay2 = crossDay3;
                    str = str2;
                } else {
                    Pair<Integer, Integer> startTime = tryParseHourAndMinuteToPair(rule.conditionId.getQueryParameter("start"));
                    currentActiveFocusId = currentActiveFocusId2;
                    Pair<Integer, Integer> endTime = tryParseHourAndMinuteToPair(rule.conditionId.getQueryParameter(str2));
                    boolean isCurrentZenRuleCrossDay = isCrossDay(startTime, endTime);
                    if (startTime == null || endTime == null) {
                        crossDay2 = crossDay3;
                        str = str2;
                    } else {
                        crossDay2 = crossDay3;
                        if (zenRule != zenModeConfig.manualRule) {
                            boolean isStartTimeBeforeCurrentRule = isLatter(startTime, currentActiveRuleStart);
                            boolean isEndTimeBeforeCurrentRule = isLatter(endTime, currentActiveRuleStart);
                            if (isStartTimeBeforeCurrentRule && isEndTimeBeforeCurrentRule) {
                                arrayList.add(new Pair(startTime, endTime));
                            } else {
                                timeListAfter.add(new Pair<>(startTime, endTime));
                            }
                            str = str2;
                        } else {
                            Calendar calendar = Calendar.getInstance();
                            ArraySet<Integer> daysList = getRuleDays(rule);
                            int dayOfWeek = calendar.get(7);
                            str = str2;
                            calendar.add(6, 1);
                            int dayOfTomorrow = calendar.get(7);
                            ArraySet<Integer> afteDaysList = getCrossRuleDays(daysList, true);
                            if (isCurrentZenRuleCrossDay) {
                                if (afteDaysList.contains(Integer.valueOf(dayOfTomorrow)) || isLatter(currentActiveRuleStart, endTime)) {
                                    timeListAfter.add(new Pair<>(startTime, endTime));
                                } else {
                                    arrayList.add(new Pair(startTime, endTime));
                                }
                            } else if (daysList.contains(Integer.valueOf(dayOfWeek)) && !daysList.contains(Integer.valueOf(dayOfTomorrow)) && isLatter(endTime, currentActiveRuleStart)) {
                                arrayList.add(new Pair(startTime, endTime));
                            } else {
                                timeListAfter.add(new Pair<>(startTime, endTime));
                            }
                        }
                    }
                }
                zenModeConfig = config;
                zenRule = currentActiveRule;
                currentActiveFocusId2 = currentActiveFocusId;
                crossDay3 = crossDay2;
                str2 = str;
            }
            boolean crossDay4 = crossDay3;
            if (!arrayList.isEmpty()) {
                arrayList.sort(timeComparator);
            }
            if (!timeListAfter.isEmpty()) {
                timeListAfter.sort(timeComparator);
            }
            if (!arrayList.isEmpty() && !timeListAfter.isEmpty() && isCrossDay((Pair) timeListAfter.get(timeListAfter.size() - 1).first, (Pair) timeListAfter.get(timeListAfter.size() - 1).second) && (isLatter((Pair<Integer, Integer>) ((Pair) arrayList.get(0)).first, (Pair<Integer, Integer>) timeListAfter.get(timeListAfter.size() - 1).second) || isSameTime((Pair) ((Pair) arrayList.get(0)).first, (Pair) timeListAfter.get(timeListAfter.size() - 1).second))) {
                timeListAfter.addAll(arrayList);
            }
            int hour = currentActiveRuleEnd != null ? ((Integer) currentActiveRuleEnd.first).intValue() : -1;
            int minute2 = currentActiveRuleEnd != null ? ((Integer) currentActiveRuleEnd.second).intValue() : -1;
            if (timeListAfter.isEmpty()) {
                minute = minute2;
            } else {
                if (currentActiveRuleEnd != null) {
                    minute = minute2;
                    crossDay = crossDay4;
                } else {
                    Pair<Pair<Integer, Integer>, Pair<Integer, Integer>> origin = timeListAfter.remove(0);
                    hour = ((Integer) ((Pair) origin.second).first).intValue();
                    int minute3 = ((Integer) ((Pair) origin.second).second).intValue();
                    boolean zIsCrossDay = isCrossDay((Pair) origin.first, (Pair) origin.second);
                    minute = minute3;
                    crossDay = zIsCrossDay;
                }
                for (Pair<Pair<Integer, Integer>, Pair<Integer, Integer>> time : timeListAfter) {
                    Pair<Integer, Integer> startTime2 = (Pair) time.first;
                    Pair<Integer, Integer> endTime2 = (Pair) time.second;
                    boolean isCrossDay = isCrossDay(startTime2, endTime2);
                    if (((Integer) startTime2.first).intValue() < hour || (((Integer) startTime2.first).intValue() == hour && ((Integer) startTime2.second).intValue() <= minute)) {
                        if ((!crossDay && isCrossDay) || ((Integer) endTime2.first).intValue() > hour || (((Integer) endTime2.first).intValue() == hour && ((Integer) endTime2.second).intValue() >= minute)) {
                            hour = ((Integer) endTime2.first).intValue();
                            minute = ((Integer) endTime2.second).intValue();
                            crossDay = isCrossDay;
                        }
                    }
                }
            }
            if (hour != -1 && minute != -1) {
                return wrappingTime(hour) + VivoWmsFoldUiUtil.COLON_SEPARATOR + wrappingTime(minute);
            }
        }
        return "-1";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ int lambda$resolveEndTimeInMode$3(Pair former, Pair latter) {
        if (isLatter((Pair<Integer, Integer>) former.first, (Pair<Integer, Integer>) latter.first)) {
            return -1;
        }
        if (!isSameTime((Pair) former.first, (Pair) latter.first)) {
            return 1;
        }
        if (isSameTime((Pair) former.second, (Pair) latter.second)) {
            return 0;
        }
        boolean formerOneCrossDay = isCrossDay((Pair) former.first, (Pair) former.second);
        boolean latterOneCrossDay = isCrossDay((Pair) latter.first, (Pair) latter.second);
        return formerOneCrossDay != latterOneCrossDay ? formerOneCrossDay ? 1 : -1 : isLatter((Pair<Integer, Integer>) former.second, (Pair<Integer, Integer>) latter.second) ? -1 : 1;
    }

    private boolean isCrossDay(Pair<Integer, Integer> currentActiveRuleStart, Pair<Integer, Integer> endTime) {
        return ((Integer) currentActiveRuleStart.first).intValue() > ((Integer) endTime.first).intValue() || (currentActiveRuleStart.first == endTime.first && ((Integer) currentActiveRuleStart.second).intValue() > ((Integer) endTime.second).intValue());
    }

    public void onRemoveZenRule(ZenModeConfig newConfig, ZenModeConfig.ZenRule ruleToRemove) {
        long identity = Binder.clearCallingIdentity();
        try {
            if (this.mSupportFocusMode) {
                if (ruleToRemove.isAutomaticActive() && ruleToRemove.focusModeId == this.mCurrentFocusMode) {
                    switchFocusModeIfNeedLocked(newConfig, 1);
                } else if (ruleToRemove.focusModeId == this.mCurrentFocusMode && this.mZenModeEnabled) {
                    if (newConfig.manualRule != null) {
                        if (!newConfig.getAutoFocusRequests().isEmpty()) {
                            for (ZenModeConfig.ZenRule request : newConfig.getAutoFocusRequests()) {
                                if (request.focusModeId == this.mCurrentFocusMode) {
                                    if (ZenModeHelper.DEBUG) {
                                        VSlog.d(TAG, "got a focus request, no need to change any thing");
                                    }
                                    return;
                                }
                            }
                        }
                        applyNewEndTime(resolveEndTimeInMode(newConfig, newConfig.manualRule));
                    } else {
                        ZenModeConfig.ZenRule latestRule = resolveLatestActiveRuleLocked(newConfig, null);
                        applyNewEndTime(latestRule != null ? resolveEndTimeInMode(newConfig, latestRule) : "-1");
                    }
                }
            }
            Binder.restoreCallingIdentity(identity);
            notifyPolicyChanged(ruleToRemove.focusModeId, 1, -1);
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    private void switchFocusModeIfNeedLocked(ZenModeConfig newConfig, int changeAction) {
        switchFocusModeIfNeedLocked(newConfig, changeAction, null, false, false);
    }

    private void switchFocusModeIfNeedLocked(ZenModeConfig newConfig, int changeAction, ZenModeConfig.ZenRule changedAutomaticRule, boolean fromWatch, boolean oldZenModeEnabled) {
        if (this.mCurrentFocusMode == 6 && this.mZenModeEnabled && changeAction != 1) {
            return;
        }
        int oldFocusMode = this.mCurrentFocusMode;
        ZenModeConfig.ZenRule closestRule = resolveLatestActiveRuleLocked(newConfig, changedAutomaticRule);
        long identity = Binder.clearCallingIdentity();
        try {
            boolean mightChanged = (this.mZenModeEnabled && closestRule == null) || !(this.mZenModeEnabled || closestRule == null);
            if (fromWatch) {
                mightChanged |= (closestRule == null || oldZenModeEnabled) ? false : true;
            }
            if (closestRule != null) {
                applyNewEndTime(resolveEndTimeInMode(newConfig, closestRule));
                if (closestRule.focusModeId != this.mCurrentFocusMode && this.mFocusModeConfigs.contains(closestRule.focusModeId)) {
                    mightChanged = true;
                    this.mChangeFocusModeValue = true;
                    this.mCurrentFocusMode = closestRule.focusModeId;
                    applyNewFocusMode(newConfig, this.mFocusModeConfigs.get(closestRule.focusModeId));
                    switchFocusModeLocked();
                }
            } else {
                applyNewEndTime("-1");
            }
            if (mightChanged) {
                int reason = 0;
                if (closestRule != null) {
                    if (closestRule.temporary) {
                        reason = 4;
                    } else if (closestRule.id == null && closestRule.equals(newConfig.manualRule)) {
                        reason = 1;
                    } else if (closestRule.conditionId == null && newConfig.getAutoFocusRequests().contains(closestRule)) {
                        if (closestRule.pkg.equals(VivoPermissionUtils.OS_PKG)) {
                            reason = 5;
                        } else {
                            reason = closestRule.focusModeId == 4 ? 2 : 3;
                        }
                    }
                    setEnterZenManually(reason);
                    this.mReason = reason;
                }
                Settings.Global.putInt(this.mContext.getContentResolver(), "vivo_focus_changed_manually", closestRule != null ? reason : changeAction);
            }
            Binder.restoreCallingIdentity(identity);
            this.mChangeAction = changeAction;
            if (closestRule != null) {
                collectZenmodeData(this.mZenModeEnabled, closestRule.focusModeId, oldFocusMode, closestRule, this.mChangeAction == 1 && this.mReason == 1, this.mReason);
            } else if (this.mZenModeEnabled && changeAction != 1 && closestRule == null) {
                collectZenmodeData(this.mZenModeEnabled, oldFocusMode, oldFocusMode, null, this.mChangeAction == 1 && this.mReason == 1, this.mReason);
            }
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(identity);
            throw th;
        }
    }

    private long getFormerActiveTime(ZenModeConfig.ZenRule zenRule, boolean isGetLatestEndTime) {
        ZenModeConfig.ScheduleInfo schedule = ZenModeConfig.tryParseScheduleConditionId(zenRule.conditionId);
        ScheduleCalendar scheduleCalendar = ZenModeConfig.toScheduleCalendar(zenRule.conditionId);
        if (scheduleCalendar == null) {
            return 0L;
        }
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(System.currentTimeMillis());
        if (!isGetLatestEndTime) {
            calendar.add(5, -1);
        }
        long nextStart = scheduleCalendar.getNextTime(calendar.getTimeInMillis(), schedule.startHour, schedule.startMinute, true);
        long nextEnd = scheduleCalendar.getNextTime(calendar.getTimeInMillis(), schedule.endHour, schedule.endMinute, false);
        return isGetLatestEndTime ? nextEnd : Math.max(nextStart, nextEnd);
    }

    private ZenModeConfig.ZenRule resolveLatestActiveRuleLocked(ZenModeConfig newConfig, ZenModeConfig.ZenRule changedAutomaticRule) {
        ZenModeConfig.ZenRule anotherActiveRule = null;
        long latestAutoFocusStartTime = -1;
        boolean hasAutoFocus = false;
        if (newConfig.getAutoFocusRequests().size() > 0) {
            for (ZenModeConfig.ZenRule rule : newConfig.getAutoFocusRequests()) {
                if (rule.enabled) {
                    if (anotherActiveRule == null) {
                        anotherActiveRule = rule;
                        hasAutoFocus = true;
                        latestAutoFocusStartTime = rule.modifiedTime;
                    } else if (rule.modifiedTime > latestAutoFocusStartTime) {
                        latestAutoFocusStartTime = rule.modifiedTime;
                        anotherActiveRule = rule;
                    }
                }
            }
        }
        if (!hasAutoFocus) {
            for (ZenModeConfig.ZenRule rule2 : newConfig.automaticRules.values()) {
                if (rule2.isAutomaticActive() && hasDifferentEndTime(rule2, changedAutomaticRule)) {
                    if (anotherActiveRule == null) {
                        anotherActiveRule = rule2;
                    } else if (isLatter(anotherActiveRule, rule2)) {
                        anotherActiveRule = rule2;
                    }
                }
            }
        }
        if (newConfig.manualRule != null) {
            if (newConfig.manualRule.focusModeId == 6) {
                return newConfig.manualRule;
            }
            if (anotherActiveRule == null) {
                anotherActiveRule = newConfig.manualRule;
            } else {
                ZenModeConfig originConfig = this.mZenModeHelper.mConfig.copy();
                long formerActive = Math.max(getFormerActiveTime(anotherActiveRule, false), anotherActiveRule.modifiedTime);
                if (newConfig.manualRule.modifiedTime > formerActive || System.currentTimeMillis() < originConfig.getLatestManualTimeStamp()) {
                    anotherActiveRule = newConfig.manualRule;
                }
            }
        }
        if (ZenModeHelper.DEBUG) {
            VSlog.d(TAG, "got an active rule = " + anotherActiveRule);
        }
        return anotherActiveRule;
    }

    private boolean hasDifferentEndTime(ZenModeConfig.ZenRule rule, ZenModeConfig.ZenRule changedAutomaticRule) {
        if (changedAutomaticRule == null) {
            return true;
        }
        if (ZenModeConfig.isValidScheduleConditionId(rule.conditionId) && ZenModeConfig.isValidScheduleConditionId(changedAutomaticRule.conditionId)) {
            String ruleEndTime = rule.conditionId.getQueryParameter("end");
            String changedEndTime = changedAutomaticRule.conditionId.getQueryParameter("end");
            return true ^ ruleEndTime.equals(changedEndTime);
        }
        return false;
    }

    private static Pair<Integer, Integer> timeToHourAndMinute(long creationTime) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(creationTime);
        int hour = c.get(11);
        int minute = c.get(12);
        if (ZenModeConfig.isValidHour(hour) && ZenModeConfig.isValidMinute(minute)) {
            return new Pair<>(Integer.valueOf(hour), Integer.valueOf(minute));
        }
        return null;
    }

    private boolean isLatter(ZenModeConfig.ZenRule originOne, ZenModeConfig.ZenRule newOne) {
        if (!ZenModeConfig.isValidScheduleConditionId(originOne.conditionId) || !ZenModeConfig.isValidScheduleConditionId(newOne.conditionId)) {
            return false;
        }
        Pair<Integer, Integer> originStartTime = tryParseRuleActiveTime(originOne);
        Pair<Integer, Integer> newStartTime = tryParseRuleActiveTime(newOne);
        if (originStartTime == null) {
            return newStartTime != null;
        }
        if (newStartTime == null) {
            return false;
        }
        if (Objects.equals(originStartTime.first, newStartTime.first) && Objects.equals(originStartTime.second, newStartTime.second)) {
            return newOne.focusModeId < originOne.focusModeId;
        }
        long nowTime = System.currentTimeMillis();
        long originOneModifiedTime = nowTime < originOne.modifiedTime ? 0L : originOne.modifiedTime;
        long newOneModifiedTime = nowTime >= newOne.modifiedTime ? newOne.modifiedTime : 0L;
        long originTime = Math.max(getFormerActiveTime(originOne, false), originOneModifiedTime);
        long newOneTime = Math.max(getFormerActiveTime(newOne, false), newOneModifiedTime);
        return originTime < newOneTime;
    }

    private static boolean isLatter(Pair<Integer, Integer> originTime, Pair<Integer, Integer> newTime) {
        return ((Integer) originTime.first).intValue() < ((Integer) newTime.first).intValue() || (Objects.equals(originTime.first, newTime.first) && ((Integer) originTime.second).intValue() < ((Integer) newTime.second).intValue());
    }

    private boolean isSameTime(Pair<Integer, Integer> originTime, Pair<Integer, Integer> newTime) {
        return Objects.equals(originTime.first, newTime.first) && Objects.equals(originTime.second, newTime.second);
    }

    public void onZenRuleStateChanged(ZenModeConfig config, ZenModeConfig.ZenRule zenRule, boolean wasActive) {
        if (wasActive && !zenRule.isAutomaticActive() && ((!this.mSupportFocusMode || (config.manualRule != null && zenRule.focusModeId == config.manualRule.focusModeId)) && ((!IS_VOS || (IS_VOS && config.manualRule != null && config.manualRule.conditionId == null)) && !isDriveRule(zenRule)))) {
            handleManualRuleRemove(config);
        }
        zenRule.stateChangedTime = System.currentTimeMillis();
        if (this.mSupportFocusMode && zenRule.enabled) {
            if (wasActive && !zenRule.isAutomaticActive()) {
                zenRule.mNotModifySnoozing = false;
            }
            if (ZenModeHelper.DEBUG) {
                VSlog.d(TAG, "state changed, was active = " + wasActive + " current active = " + zenRule.isAutomaticActive() + " rule = " + zenRule);
            }
            if (!zenRule.isAutomaticActive() && zenRule.temporary && deleteAnotherTemporaryRule(config, null)) {
                notifyPolicyChanged(zenRule.focusModeId, 1, 2);
            }
            if (!ZenModeConfig.isValidScheduleConditionId(zenRule.conditionId)) {
                zenRule.modifiedTime = System.currentTimeMillis();
            }
            boolean manualChange = false;
            if (zenRule.id != null && TextUtils.equals(zenRule.id, this.mPendingUpdateRuleId)) {
                manualChange = true;
                this.mPendingUpdateRuleId = null;
            }
            if (wasActive != zenRule.isAutomaticActive() || zenRule.temporary) {
                switchFocusModeIfNeedLocked(config, (manualChange || (zenRule.temporary && zenRule.isAutomaticActive())) ? 1 : 0, (!wasActive || zenRule.isAutomaticActive()) ? null : zenRule, false, false);
            }
        }
    }

    public void onSetManualZenMode(ZenModeConfig config, boolean zenOn) {
        Settings.Global.putInt(this.mContext.getContentResolver(), "vivo_enter_zen_manually", 1);
        if (this.mSupportFocusMode) {
            config.setWatchLatestFocusManualFlag(1);
            if (zenOn) {
                ZenModeConfig targetConfig = this.mFocusModeConfigs.get(this.mCurrentFocusMode);
                if (config.getFocusMode() != this.mCurrentFocusMode) {
                    applyNewFocusMode(config, targetConfig);
                }
                config.manualRule.focusModeId = this.mCurrentFocusMode;
                config.setLatestManualRuleId(this.mCurrentFocusMode);
                applyNewEndTime(resolveEndTimeInMode(config, config.manualRule));
                return;
            }
            applyNewEndTime("-1");
            removeTargetAutoFocusRequest(config);
            if (deleteAnotherTemporaryRule(config, null)) {
                notifyPolicyChanged(this.mCurrentFocusMode, 1, 2);
            }
            switchFocusModeIfNeedLocked(config, 1);
        }
    }

    public void onAddZenRule(ZenModeConfig newConfig, ZenModeConfig.ZenRule rule) {
        if (this.mSupportFocusMode) {
            boolean temporaryRuleStateChanged = false;
            if (rule.temporary) {
                temporaryRuleStateChanged = deleteAnotherTemporaryRule(newConfig, rule);
            }
            if (this.mCurrentFocusMode != rule.focusModeId) {
                switchFocusModeIfNeedLocked(newConfig, 1);
            } else if (this.mZenModeEnabled || rule.isAutomaticActive()) {
                ZenModeConfig.ZenRule latestRule = resolveLatestActiveRuleLocked(newConfig, null);
                if (latestRule != null && latestRule.focusModeId == this.mCurrentFocusMode) {
                    applyNewEndTime(resolveEndTimeInMode(newConfig, latestRule));
                } else {
                    applyNewEndTime(resolveEndTimeInMode(newConfig, rule));
                }
            }
            notifyPolicyChanged(rule.focusModeId, 1, !rule.temporary ? -1 : temporaryRuleStateChanged ? 1 : 0);
        }
    }

    public void onReadZenXml(ZenModeConfig config) {
        if (this.mSupportFocusMode) {
            if (config != null && config.getFocusMode() == 2 && !config.allowAlarms) {
                config.allowAlarms = true;
            }
            switchFocusModeIfNeedLocked(config, 1);
        }
    }

    private boolean deleteAnotherTemporaryRule(ZenModeConfig newConfig, ZenModeConfig.ZenRule currentRule) {
        ZenModeConfig.ZenRule ruleToDelete = null;
        String currentRuleId = currentRule == null ? null : currentRule.id;
        Iterator it = newConfig.automaticRules.entrySet().iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            Map.Entry<String, ZenModeConfig.ZenRule> r = (Map.Entry) it.next();
            if (!TextUtils.equals(r.getKey(), currentRuleId) && r.getValue().temporary) {
                ZenModeConfig.ZenRule ruleToDelete2 = r.getValue();
                ruleToDelete = ruleToDelete2;
                break;
            }
        }
        if (ruleToDelete != null) {
            newConfig.automaticRules.remove(ruleToDelete.id);
        }
        return ruleToDelete != null;
    }

    private void removeTargetAutoFocusRequest(ZenModeConfig config) {
        if (!config.getAutoFocusRequests().isEmpty()) {
            List<ZenModeConfig.ZenRule> autoFocusRequests = config.getAutoFocusRequests();
            autoFocusRequests.clear();
            config.setAutoFocusRequests(autoFocusRequests);
        }
    }

    private void switchFocusModeLocked() {
        Settings.Global.putInt(this.mContext.getContentResolver(), CURRENT_FOCUS_MODE, this.mCurrentFocusMode);
    }

    public void updateAutomaticRuleTime(int focusMode, long updateTime) {
        long identity = Binder.clearCallingIdentity();
        try {
            Settings.Global.putLong(this.mContext.getContentResolver(), this.AUTOTIME + focusMode, updateTime);
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public long getAutomaticRuleTime(int focusMode) {
        return Settings.Global.getLong(this.mContext.getContentResolver(), this.AUTOTIME + focusMode, 0L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void applyNewFocusMode(ZenModeConfig originConfig, ZenModeConfig targetConfig) {
        originConfig.applyNotificationPolicy(targetConfig.toNotificationPolicy());
        originConfig.getAllowedPackages().clear();
        originConfig.getAllowedPackages().addAll(targetConfig.getAllowedPackages());
    }

    private static String wrappingTime(int time) {
        return time < 10 ? "0" + time : String.valueOf(time);
    }

    private static Pair<Integer, Integer> tryParseRuleActiveTime(ZenModeConfig.ZenRule rule) {
        Pair<Integer, Integer> modifyTime = timeToHourAndMinute(rule.modifiedTime);
        if (ZenModeConfig.isValidScheduleConditionId(rule.conditionId)) {
            Pair<Integer, Integer> startTime = tryParseHourAndMinuteToPair(rule.conditionId.getQueryParameter("start"));
            if (modifyTime != null && startTime == null) {
                return modifyTime;
            }
            return startTime;
        }
        return modifyTime;
    }

    private static boolean inCurrentDay(long modifiedTime) {
        Calendar cl = Calendar.getInstance();
        cl.set(12, 0);
        cl.set(13, 0);
        cl.set(14, 0);
        return cl.getTimeInMillis() < modifiedTime;
    }

    private static Pair<Integer, Integer> tryParseHourAndMinuteToPair(String value) {
        int i;
        if (TextUtils.isEmpty(value) || (i = value.indexOf(46)) < 1 || i >= value.length() - 1) {
            return null;
        }
        int hour = tryParseInt(value.substring(0, i));
        int minute = tryParseInt(value.substring(i + 1));
        if (ZenModeConfig.isValidHour(hour) && ZenModeConfig.isValidMinute(minute)) {
            return new Pair<>(Integer.valueOf(hour), Integer.valueOf(minute));
        }
        return null;
    }

    private static int tryParseInt(String value) {
        if (TextUtils.isEmpty(value)) {
            return -1;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void applyNewEndTime(String endTime) {
        long identity = Binder.clearCallingIdentity();
        try {
            Settings.Global.putString(this.mContext.getContentResolver(), "focus_mode_end_time", endTime);
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:38:0x00ae  */
    /* JADX WARN: Removed duplicated region for block: B:41:0x00f9  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public android.app.NotificationManager.Policy fixNotificationPolicy(android.app.NotificationManager.Policy r18) {
        /*
            Method dump skipped, instructions count: 262
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.notification.VivoZenModeHelperImpl.fixNotificationPolicy(android.app.NotificationManager$Policy):android.app.NotificationManager$Policy");
    }

    public boolean addPackagesAllowInFocusMode(List<String> pkgs, int[] uids, int focusMode) {
        int pkgSize;
        synchronized (this.mZenModeHelper.mConfigLock) {
            if (pkgs == null) {
                pkgSize = 0;
            } else {
                try {
                    pkgSize = pkgs.size();
                } catch (Throwable th) {
                    throw th;
                }
            }
            if (pkgSize != uids.length) {
                VSlog.e(TAG, "size not matched, ignore update");
                return false;
            }
            if (!this.mFocusModeConfigs.contains(focusMode)) {
                return false;
            }
            ZenModeConfig targetConfig = this.mFocusModeConfigs.get(focusMode);
            List<String> allowedPackages = targetConfig.getAllowedPackages();
            allowedPackages.clear();
            for (int i = 0; i < pkgSize; i++) {
                String pkg = pkgs.get(i);
                int uid = uids[i];
                String key = generateKey(pkg, uid);
                if (!allowedPackages.contains(key)) {
                    allowedPackages.add(key);
                }
            }
            targetConfig.setAllowedPackages(allowedPackages);
            targetConfig.areChannelsBypassingDnd = targetConfig.getAllowedPackages().size() > 0;
            onFocusConfigChanged(targetConfig);
            return true;
        }
    }

    private void onFocusConfigChanged(ZenModeConfig targetConfig) {
        if (targetConfig.getFocusMode() == this.mZenModeHelper.mConfig.getFocusMode()) {
            ZenModeConfig cloned = this.mZenModeHelper.mConfig.copy();
            applyNewFocusMode(cloned, targetConfig);
            this.mZenModeHelper.setConfigLocked(cloned, (ComponentName) null, 5, "focus_config_changed", Binder.getCallingUid());
        }
    }

    public List<String> getPackagesAllowedInFocusMode(int focusMode) {
        synchronized (this.mZenModeHelper.mConfigLock) {
            if (this.mFocusModeConfigs.contains(focusMode)) {
                ZenModeConfig targetConfig = this.mFocusModeConfigs.get(focusMode);
                return targetConfig.getAllowedPackages();
            }
            return null;
        }
    }

    public boolean removePackageInFocusMode(String pkg, int uid, int focusMode) {
        synchronized (this.mZenModeHelper.mConfigLock) {
            if (this.mFocusModeConfigs.contains(focusMode)) {
                ZenModeConfig targetConfig = this.mFocusModeConfigs.get(focusMode);
                String key = generateKey(pkg, uid);
                if (targetConfig.getAllowedPackages().remove(key)) {
                    targetConfig.areChannelsBypassingDnd = targetConfig.getAllowedPackages().size() > 0;
                    onFocusConfigChanged(targetConfig);
                    return true;
                }
            }
            return false;
        }
    }

    public void onRemovingPackage(int changedUserId, String[] pkgs, int[] uids) {
        SparseArray<ZenModeConfig> targetConfigs;
        if (this.mSupportFocusMode) {
            synchronized (this.mZenModeHelper.mConfigLock) {
                List<String> keys = new ArrayList<>(pkgs.length);
                int length = pkgs.length;
                for (int index = 0; index < length; index++) {
                    keys.add(generateKey(pkgs[index], uids[index]));
                }
                if (changedUserId == 999) {
                    changedUserId = 0;
                }
                if (this.mFocusModeConfigsForUsers.contains(changedUserId)) {
                    if (changedUserId == this.mZenModeHelper.mUser) {
                        targetConfigs = this.mFocusModeConfigs;
                    } else {
                        targetConfigs = this.mFocusModeConfigsForUsers.get(changedUserId);
                    }
                    if (targetConfigs != null) {
                        int size = targetConfigs.size();
                        for (int i = 0; i < size; i++) {
                            ZenModeConfig currentConfig = targetConfigs.valueAt(i);
                            for (String key : keys) {
                                currentConfig.getAllowedPackages().remove(key);
                            }
                            if (currentConfig.getFocusMode() != 0) {
                                currentConfig.areChannelsBypassingDnd = currentConfig.getAllowedPackages().size() > 0;
                            }
                        }
                    }
                    this.mFocusModeConfigsForUsers.put(changedUserId, targetConfigs);
                }
            }
        }
    }

    private String generateKey(String pkg, int uid) {
        return uid + "::" + pkg;
    }

    public void readFocusModeLists(TypedXmlPullParser parser, boolean forRestore, int userId) {
        if (this.mSupportFocusMode) {
            try {
                if (parser.getEventType() != 2) {
                    return;
                }
                String tag = parser.getName();
                if (!"focus_mode_list".equals(tag)) {
                    return;
                }
                this.mSuperXNotificationOn = parser.getAttributeBoolean((String) null, this.SUPERX_FOCUS_MODE_STATUS, false);
                this.mUploadTime = parser.getAttributeLong((String) null, "TIME_UPLOAD", 0L);
                registerAlarm(this.mUploadTime, ACTION_START_UPLOAD);
                synchronized (this.mZenModeHelper.mConfigLock) {
                    this.mYear = parser.getAttributeInt((String) null, YEAR, 0);
                    this.mLastUpdateHolidayInformsTime = parser.getAttributeLong((String) null, TIME_UPDATE_ESSENTIAL_DAYS, 0L);
                    String tempWorkDays = parser.getAttributeValue((String) null, WORK_DAYS);
                    if (tempWorkDays != null) {
                        this.mWorkDays = new ArrayList<>(Arrays.asList(tempWorkDays.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)));
                    }
                    String tempFreeDays = parser.getAttributeValue((String) null, FREE_DAYS);
                    if (tempFreeDays != null) {
                        this.mFreeDays = new ArrayList<>(Arrays.asList(tempFreeDays.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)));
                    }
                    registerAlarm(this.mLastUpdateHolidayInformsTime, ACTION_START_UPDATE_ESSENTIAL_DAYS);
                    while (true) {
                        int type = parser.next();
                        if (type != 1) {
                            String tag2 = parser.getName();
                            if (type == 3 && "focus_mode_list".equals(tag2)) {
                                return;
                            }
                            ZenModeConfig tempConfig = ZenModeConfig.readXml(parser);
                            if (tempConfig != null) {
                                SparseArray<ZenModeConfig> tempConfigs = this.mFocusModeConfigsForUsers.get(tempConfig.user);
                                if (tempConfigs == null) {
                                    tempConfigs = new SparseArray<>(this.mDefaultFocusModeConfigs.size());
                                    for (int i = 0; i < this.mDefaultFocusModeConfigs.size(); i++) {
                                        ZenModeConfig config = this.mDefaultFocusModeConfigs.get(i).copy();
                                        config.user = tempConfig.user;
                                        tempConfigs.put(config.getFocusMode(), config);
                                    }
                                }
                                int i2 = tempConfig.getFocusMode();
                                if (i2 == 2 && !tempConfig.allowAlarms) {
                                    tempConfig.allowAlarms = true;
                                }
                                tempConfigs.put(tempConfig.getFocusMode(), tempConfig);
                                this.mFocusModeConfigsForUsers.put(tempConfig.user, tempConfigs);
                            }
                        } else {
                            if (this.mFocusModeConfigsForUsers.contains(this.mZenModeHelper.mUser)) {
                                this.mFocusModeConfigs = this.mFocusModeConfigsForUsers.get(this.mZenModeHelper.mUser);
                            }
                            return;
                        }
                    }
                }
            } catch (IOException | XmlPullParserException e) {
                VSlog.e(TAG, "error while parsing focus mode ", e);
            }
        } else {
            VSlog.d(TAG, "not support focus mode");
        }
    }

    private void applyDefaultFocusModeConfigs() {
        for (ZenModeConfig config : this.mDefaultFocusModeConfigs) {
            ZenModeConfig config1 = config.copy();
            config1.user = this.mZenModeHelper.mUser;
            this.mFocusModeConfigs.put(config1.getFocusMode(), config1);
        }
        this.mFocusModeConfigsForUsers.put(this.mZenModeHelper.mUser, this.mFocusModeConfigs);
    }

    public void migrateConfig(ZenModeConfig config) {
        if (this.mContext.getPackageManager().isUpgrade()) {
            if (config.groupid != -1) {
                config.allowCallsFrom = ((int) config.groupid) + 10;
            }
            if (config.messageGroupId != -1) {
                config.allowMessagesFrom = ((int) config.messageGroupId) + 10;
            }
            if (this.mSupportFocusMode && TextUtils.isEmpty(config.getName())) {
                config.setFocusMode(this.mDefaultFocusModeConfigs.get(0).getFocusMode());
                config.setName(this.mDefaultFocusModeConfigs.get(0).getName());
                config.setIcon(this.mDefaultFocusModeConfigs.get(0).getIcon());
                config.setColor(this.mDefaultFocusModeConfigs.get(0).getColor());
                config.setNotAllowInterception(Settings.System.getIntForUser(this.mContext.getContentResolver(), KEY_ALLOW_INTERCEPTION, 1, 0) == 0);
                config.setAutoFocus(Settings.Global.getInt(this.mContext.getContentResolver(), "zen_mode_shecdul_", 0) == 1);
                config.suppressedVisualEffects &= -17;
                config.setShouldMediaMute(Settings.System.getInt(this.mContext.getContentResolver(), "vivo_auto_mute_media_enable", 0) == 1);
                synchronized (this.mZenModeHelper.mConfigLock) {
                    this.mFocusModeConfigs.get(0).applyNotificationPolicy(config.toNotificationPolicy());
                }
            }
        }
    }

    public void writeFocusModeList(TypedXmlSerializer out, boolean forBackup, Integer version, int userId) throws Throwable {
        if (this.mSupportFocusMode) {
            synchronized (this.mZenModeHelper.mConfigLock) {
                try {
                    try {
                        out.startTag((String) null, "focus_mode_list");
                        out.attributeBoolean((String) null, this.SUPERX_FOCUS_MODE_STATUS, this.mSuperXNotificationOn);
                        if (this.mUploadTime != 0) {
                            out.attributeLong((String) null, "TIME_UPLOAD", this.mUploadTime);
                        } else {
                            out.attributeLong((String) null, "TIME_UPLOAD", getNextSundayTime());
                        }
                        out.attributeInt((String) null, YEAR, this.mYear);
                        out.attributeLong((String) null, TIME_UPDATE_ESSENTIAL_DAYS, this.mLastUpdateHolidayInformsTime);
                        String joinWorkDays = String.join(VivoWmsFoldUiUtil.COMMA_SEPARATOR, this.mWorkDays);
                        String joinFreeDays = String.join(VivoWmsFoldUiUtil.COMMA_SEPARATOR, this.mFreeDays);
                        out.attribute((String) null, WORK_DAYS, joinWorkDays);
                        out.attribute((String) null, FREE_DAYS, joinFreeDays);
                        int userSize = this.mFocusModeConfigsForUsers.size();
                        for (int i = 0; i < userSize; i++) {
                            try {
                                if (forBackup) {
                                    try {
                                        if (this.mFocusModeConfigsForUsers.keyAt(i) != userId) {
                                        }
                                    } catch (Throwable th) {
                                        th = th;
                                        throw th;
                                    }
                                }
                                int userKey = this.mFocusModeConfigsForUsers.keyAt(i);
                                SparseArray<ZenModeConfig> configsToSave = this.mFocusModeConfigsForUsers.get(userKey);
                                if (configsToSave != null && configsToSave.size() > 0) {
                                    int size = configsToSave.size();
                                    for (int j = 0; j < size; j++) {
                                        int key = configsToSave.keyAt(j);
                                        ZenModeConfig targetConfig = configsToSave.get(key);
                                        targetConfig.writeXml(out, version, false);
                                    }
                                }
                            } catch (Throwable th2) {
                                th = th2;
                                throw th;
                            }
                        }
                        out.endTag((String) null, "focus_mode_list");
                    } catch (Throwable th3) {
                        th = th3;
                    }
                } catch (Throwable th4) {
                    th = th4;
                }
            }
        }
    }

    public void loadFocusModeForUser(ZenModeConfig configToTakeEffect, int user) {
        if (this.mSupportFocusMode) {
            synchronized (this.mZenModeHelper.mConfigLock) {
                SparseArray<ZenModeConfig> configs = this.mFocusModeConfigsForUsers.get(user);
                if (configs == null) {
                    configs = new SparseArray<>();
                    for (ZenModeConfig config : this.mDefaultFocusModeConfigs) {
                        ZenModeConfig config1 = config.copy();
                        config1.user = user;
                        configs.put(config1.getFocusMode(), config1);
                    }
                    this.mFocusModeConfigsForUsers.put(user, configs);
                }
                this.mFocusModeConfigs = configs;
                updateFocusNames();
                switchFocusModeIfNeedLocked(configToTakeEffect, 1);
            }
        }
    }

    public ZenModeConfig getConfigForPolicy(ZenModeConfig config) {
        if (!this.mSupportFocusMode || config.getFocusMode() == 0) {
            return config;
        }
        return this.mFocusModeConfigs.get(0);
    }

    public String[] getExemptPackages(String[] priorityOnlyDndExemptPackages) {
        String[] exemptPackages = priorityOnlyDndExemptPackages;
        if (this.mSupportFocusMode) {
            List<String> allowedPackages = null;
            if (this.mCurrentFocusMode == 0) {
                try {
                    allowedPackages = NotificationManager.getService().getPackagesAllowedInFocusMode(0);
                } catch (Exception e) {
                    VSlog.e(TAG, "failed to get bypass dnd packages");
                }
            } else {
                ZenModeConfig currentConfig = this.mFocusModeConfigs.get(this.mCurrentFocusMode);
                if (currentConfig != null) {
                    allowedPackages = currentConfig.getAllowedPackages();
                }
            }
            if (allowedPackages != null && allowedPackages.size() > 0) {
                int allowedPackagesSize = allowedPackages.size();
                int originExemptSize = priorityOnlyDndExemptPackages != null ? priorityOnlyDndExemptPackages.length : 0;
                exemptPackages = new String[allowedPackagesSize + originExemptSize];
                if (originExemptSize > 0) {
                    System.arraycopy(priorityOnlyDndExemptPackages, 0, exemptPackages, 0, originExemptSize);
                }
                for (int i = 0; i < allowedPackagesSize; i++) {
                    String uidWithPkg = allowedPackages.get(i);
                    if (!TextUtils.isEmpty(uidWithPkg)) {
                        String[] splitUidWhitPkg = uidWithPkg.split("::");
                        if (splitUidWhitPkg.length == 2 && !TextUtils.isEmpty(splitUidWhitPkg[1])) {
                            exemptPackages[i + originExemptSize] = splitUidWhitPkg[1];
                        }
                    }
                }
            }
        }
        return exemptPackages;
    }

    public boolean isMeditationMode() {
        return this.mZenModeEnabled && this.mCurrentFocusMode == 6;
    }

    private class H extends Handler {
        public H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            switch (msg.what) {
                case 100:
                    String pkg = msg.obj == null ? null : (String) msg.obj;
                    int uid = msg.arg1;
                    VivoZenModeHelperImpl.this.updateTopAppInternal(pkg, uid);
                    return;
                case 101:
                    VivoZenModeHelperImpl.this.refreshDesignatedContactsInternal();
                    return;
                case 102:
                    synchronized (VivoZenModeHelperImpl.this.mZenModeHelper.mConfigLock) {
                        ZenModeConfig modifiedConfig = (ZenModeConfig) VivoZenModeHelperImpl.this.mFocusModeConfigs.get(VivoZenModeHelperImpl.this.mCurrentFocusMode);
                        ZenModeConfig cloned = VivoZenModeHelperImpl.this.mZenModeHelper.mConfig.copy();
                        if (modifiedConfig != null) {
                            VivoZenModeHelperImpl.this.applyNewFocusMode(cloned, modifiedConfig);
                        }
                        VivoZenModeHelperImpl.this.mZenModeHelper.setConfigLocked(cloned, (ComponentName) null, 5, "focus_config_changed", Binder.getCallingUid());
                    }
                    return;
                default:
                    return;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateTopAppInternal(String pkg, int uid) {
        List<String> pkgs;
        int targetFocusMode = -1;
        if ("com.android.permissioncontroller".equals(pkg)) {
            return;
        }
        if (!TextUtils.isEmpty(pkg)) {
            String key = generateKey(pkg, uid);
            int size = this.mFocusModeConfigs.size();
            for (int i = 0; i < size; i++) {
                int focusId = this.mFocusModeConfigs.keyAt(i);
                ZenModeConfig config = this.mFocusModeConfigs.get(focusId);
                if (config.getStatus() == 2 && (pkgs = config.getAutomaticZenUidWithPkgs()) != null && pkgs.contains(key)) {
                    targetFocusMode = focusId;
                    this.mPkg = pkg;
                }
            }
        }
        synchronized (this.mZenModeHelper.mConfigLock) {
            List<ZenModeConfig.ZenRule> rules = this.mZenModeHelper.mConfig.getAutoFocusRequests();
            ZenModeConfig.ZenRule lastAppActiveRule = null;
            if (rules != null && !rules.isEmpty()) {
                Iterator<ZenModeConfig.ZenRule> it = rules.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        break;
                    }
                    ZenModeConfig.ZenRule rule = it.next();
                    if (TextUtils.equals(rule.pkg, VivoPermissionUtils.OS_PKG) && TextUtils.equals(rule.enabler, VivoPermissionUtils.OS_PKG)) {
                        lastAppActiveRule = rule;
                        break;
                    }
                }
            }
            VSlog.d(TAG, "top app changed pkg " + pkg + " uid " + uid + " targetFocusMode " + targetFocusMode);
            if (targetFocusMode != -1) {
                if (lastAppActiveRule == null) {
                    applyNewAutoFocusRequestLocked(generateAutoFocusRequestLocked(targetFocusMode, VivoPermissionUtils.OS_PKG, -2, false), targetFocusMode, VivoPermissionUtils.OS_PKG);
                } else {
                    lastAppActiveRule.focusModeId = targetFocusMode;
                    lastAppActiveRule.modifiedTime = System.currentTimeMillis();
                    switchFocusModeIfNeedLocked(this.mZenModeHelper.mConfig, 0);
                }
            } else if (lastAppActiveRule != null) {
                applyNewAutoFocusRequestLocked(null, lastAppActiveRule.focusModeId, VivoPermissionUtils.OS_PKG);
            }
        }
    }

    public void onUpdateTopApp(ActivityRecord topResumedActivity) {
        String currentPkg = null;
        int currentUid = -1;
        if (topResumedActivity != null) {
            currentPkg = topResumedActivity.packageName;
            currentUid = topResumedActivity.info.applicationInfo.uid;
        }
        Message message = this.mMainHandler.obtainMessage(100);
        message.obj = currentPkg;
        message.arg1 = currentUid;
        if (this.mMainHandler.hasMessages(100)) {
            this.mMainHandler.removeMessages(100);
        }
        this.mMainHandler.sendMessageDelayed(message, VivoNetEvolve.RETRY_INTERVAL_UNIT);
    }

    public void dump(PrintWriter pw, String prefix) {
        SparseArray<ZenModeConfig> configsToDump;
        pw.print(prefix);
        pw.print("mNotInterruptDuringDrive=");
        pw.print(this.mNotInterruptDuringDrive + "\n");
        if (this.mSupportFocusMode) {
            pw.print(prefix);
            pw.println("current focus mode is :");
            synchronized (this.mZenModeHelper.mConfigLock) {
                configsToDump = this.mFocusModeConfigs.clone();
            }
            int size = configsToDump.size();
            for (int i = 0; i < size; i++) {
                int focusModeId = configsToDump.keyAt(i);
                pw.print(prefix);
                pw.println("focus mode id: " + focusModeId);
                pw.print(prefix);
                pw.println(configsToDump.get(focusModeId));
                if (configsToDump.get(focusModeId).getAllowedPackages().size() > 0) {
                    pw.print(prefix);
                    pw.println("allowed packages :");
                    for (String key : configsToDump.get(focusModeId).getAllowedPackages()) {
                        pw.print(prefix);
                        pw.println(key);
                    }
                }
            }
            pw.println("holiday Info: ");
            pw.print("workDays " + this.mWorkDays + " freeDays " + this.mFreeDays + " years " + this.mYear);
        }
    }

    public boolean isAlarmAndMusicAffectedByRingerMode() {
        return this.recordReasonOfEvaluateZenMode != null && this.recordReasonOfEvaluateZenMode.equals("setInterruptionFilterC");
    }

    private boolean computeGameMode() {
        ContentResolver resolver = this.mContext.getContentResolver();
        String gameName = Settings.System.getStringForUser(resolver, "current_game_package", -2);
        int BlockNotificationOn = Settings.System.getIntForUser(resolver, KEY_BLOCK_NOTIFICATION_ON, 0, -2);
        int BlockSoundAndVibrate = Settings.System.getIntForUser(resolver, KEY_GAMECUBE_BLOCK_NOTIFICATION_SOUND_VIBRATE, 0, -2);
        return !TextUtils.isEmpty(gameName) && BlockNotificationOn == 1 && (IS_VOS || BlockSoundAndVibrate == 1);
    }

    private static List<String> getArrayListFromLongString(String longString) {
        String[] strTemp;
        List<String> result = new ArrayList<>();
        if (longString != null && (strTemp = longString.split(VivoWmsFoldUiUtil.COLON_SEPARATOR)) != null && strTemp.length > 0) {
            for (String str : strTemp) {
                if (!result.contains(str)) {
                    result.add(str);
                }
            }
        }
        return result;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isSupportGameMode_8_1(Context context) throws PackageManager.NameNotFoundException {
        PackageManager pm = context.getPackageManager();
        try {
            ApplicationInfo applicationInfo = pm.getApplicationInfo("com.vivo.gamecube", 128);
            if (applicationInfo == null || applicationInfo.metaData == null) {
                return false;
            }
            boolean isSupport = applicationInfo.metaData.getBoolean("is_support_gamecube_8.1", false);
            return isSupport;
        } catch (Exception e) {
            VSlog.d(TAG, e.toString());
            return false;
        }
    }

    public boolean hasCtsVInstall() {
        return this.mIsCtsVInstalled;
    }

    public void updateCtsVInstallState(boolean installed) {
        this.mIsCtsVInstalled = installed;
    }

    public void resetOsFlag() {
        ZenModeHelper.IS_NOT_TIER_VOS = FtBuild.getTierLevel() == 0 || !FtBuild.getOsName().equalsIgnoreCase("vos");
    }

    public void onDestroy() {
        this.mContext.unregisterReceiver(this.mPackageReceiver);
        this.mContext.unregisterReceiver(this.mFocusModeWithHealthReceiver);
        this.mContext.unregisterReceiver(this.mDisableFocusReceiver);
    }

    public ZenModeConfig readFocusConfig(Resources resources) {
        XmlResourceParser parser = null;
        try {
            try {
                parser = resources.getXml(51576847);
                XmlUtils.beginDocument(parser, "focus_mode_list");
                while (parser.next() != 1) {
                    ZenModeConfig tempConfig = ZenModeConfig.readXml(XmlUtils.makeTyped(parser));
                    if (tempConfig != null) {
                        migrateDefaultAllowPackages(tempConfig);
                        tempConfig.setIcon(0);
                        tempConfig.setColor(0);
                        if (tempConfig.getFocusMode() <= 3 || this.mIsOS3) {
                            this.mDefaultFocusModeConfigs.add(tempConfig);
                        }
                    }
                }
                String[] notificationTitles = this.mContext.getResources().getStringArray(50725007);
                int i = 0;
                while (true) {
                    if (i > (this.mIsOS3 ? 6 : 3)) {
                        break;
                    }
                    this.mDefaultFocusModeConfigs.get(i).setName(notificationTitles[i]);
                    i++;
                }
            } catch (Exception e) {
                VSlog.w(TAG, "Error reading default focus mode config from resource, try load default zen mode config", e);
                readDefaultConfig(resources);
            }
            IoUtils.closeQuietly(parser);
            applyDefaultFocusModeConfigs();
            return this.mDefaultFocusModeConfigs.get(0);
        } catch (Throwable th) {
            IoUtils.closeQuietly(parser);
            throw th;
        }
    }

    private void migrateDefaultAllowPackages(ZenModeConfig config) throws PackageManager.NameNotFoundException {
        if (config.getAllowedPackages().size() == 1) {
            config.setDefaultPackages((String) config.getAllowedPackages().get(0));
            config.getAllowedPackages().clear();
        }
        if (!TextUtils.isEmpty(config.getDefaultPackages())) {
            String[] allowedPackages = config.getDefaultPackages().split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
            List<String> result = new ArrayList<>(allowedPackages.length);
            for (String allowedPackage : allowedPackages) {
                try {
                    int uid = this.mContext.getPackageManager().getPackageUid(allowedPackage, 0);
                    String key = generateKey(allowedPackage, uid);
                    result.add(key);
                } catch (PackageManager.NameNotFoundException e) {
                }
            }
            config.setAllowedPackages(result);
        }
    }

    public void onPackageAdd(Intent intent) {
        Uri uri;
        String pkgName;
        int uid;
        Iterator<ZenModeConfig> it;
        Iterator<ZenModeConfig> it2;
        String action = intent.getAction();
        if ("android.intent.action.PACKAGE_ADDED".equals(action)) {
            int i = 0;
            if (intent.getBooleanExtra("android.intent.extra.REPLACING", false) || (uri = intent.getData()) == null || (pkgName = uri.getSchemeSpecificPart()) == null || (uid = intent.getIntExtra("android.intent.extra.UID", -1)) == -1) {
                return;
            }
            synchronized (this.mZenModeHelper.mConfigLock) {
                Iterator<ZenModeConfig> it3 = this.mDefaultFocusModeConfigs.iterator();
                while (it3.hasNext()) {
                    ZenModeConfig defaultConfigs = it3.next();
                    if (TextUtils.isEmpty(defaultConfigs.getDefaultPackages())) {
                        it = it3;
                    } else {
                        String[] defaultAllowedPackage = defaultConfigs.getDefaultPackages().split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                        int length = defaultAllowedPackage.length;
                        int i2 = i;
                        while (i2 < length) {
                            String packageAllowed = defaultAllowedPackage[i2];
                            if (!pkgName.equals(packageAllowed)) {
                                it2 = it3;
                            } else {
                                List<String> currentAllowedPackages = this.mFocusModeConfigs.get(defaultConfigs.getFocusMode()).getAllowedPackages();
                                String key = generateKey(pkgName, uid);
                                if (currentAllowedPackages.contains(key)) {
                                    it2 = it3;
                                } else {
                                    currentAllowedPackages.add(key);
                                    it2 = it3;
                                    ZenModeConfig config = this.mFocusModeConfigs.get(defaultConfigs.getFocusMode());
                                    config.setAllowedPackages(currentAllowedPackages);
                                    onFocusConfigChanged(config);
                                }
                            }
                            i2++;
                            it3 = it2;
                        }
                        it = it3;
                    }
                    it3 = it;
                    i = 0;
                }
            }
        }
    }

    private void readDefaultConfig(Resources resources) throws Resources.NotFoundException {
        this.mDefaultFocusModeConfigs.clear();
        ZenModeConfig defaultZenConfig = null;
        XmlResourceParser parser = null;
        try {
            try {
                parser = resources.getXml(51576848);
                while (parser.next() != 1) {
                    ZenModeConfig config = ZenModeConfig.readXml(XmlUtils.makeTyped(parser));
                    if (config != null) {
                        defaultZenConfig = config;
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "Error reading default zen mode config from resource", e);
            }
            if (defaultZenConfig == null) {
                defaultZenConfig = new ZenModeConfig();
            }
            String[] notificationTitles = this.mContext.getResources().getStringArray(50725007);
            int i = 0;
            while (true) {
                if (i > (this.mIsOS3 ? 6 : 3)) {
                    return;
                }
                ZenModeConfig configToAdd = defaultZenConfig.copy();
                if (i == 6) {
                    configToAdd.allowMessages = false;
                    configToAdd.allowCalls = false;
                    configToAdd.setNotAllowInterception(true);
                    configToAdd.setShouldMediaMute(true);
                    configToAdd.suppressedVisualEffects = 223;
                    configToAdd.allowRepeatCallers = true;
                    configToAdd.allowSystem = false;
                    configToAdd.allowConversations = false;
                }
                configToAdd.setFocusMode(i);
                configToAdd.setName(notificationTitles[i]);
                this.mDefaultFocusModeConfigs.add(configToAdd);
                i++;
            }
        } finally {
            IoUtils.closeQuietly(parser);
        }
    }

    public void updateFocusNames() throws Resources.NotFoundException {
        if (this.mSupportFocusMode) {
            String[] notificationTitles = this.mContext.getResources().getStringArray(50725007);
            synchronized (this.mZenModeHelper.mConfigLock) {
                for (int i = 0; i < this.mFocusModeConfigs.size(); i++) {
                    if (i < notificationTitles.length) {
                        this.mFocusModeConfigs.get(i).setName(notificationTitles[i]);
                    }
                }
                for (ZenModeConfig config : this.mDefaultFocusModeConfigs) {
                    if (config.getFocusMode() >= 0 && config.getFocusMode() < notificationTitles.length) {
                        config.setName(notificationTitles[config.getFocusMode()]);
                    }
                }
            }
        }
    }

    private void setEnterZenManually(int enterZenManually) {
        long identity = Binder.clearCallingIdentity();
        try {
            Settings.Global.putInt(this.mContext.getContentResolver(), "vivo_enter_zen_manually", enterZenManually);
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public String convertData(int time, String name) {
        StringBuilder stb = new StringBuilder();
        if ("Name".equals(name)) {
            stb.append((time / 60) + VivoWmsFoldUiUtil.COLON_SEPARATOR + (time % 60 >= 10 ? Integer.valueOf(time % 60) : "0" + (time % 60)));
        }
        return stb.toString();
    }

    public ZenModeConfig.ScheduleInfo setInfo(int start, int end, int rep) {
        ZenModeConfig.ScheduleInfo info = new ZenModeConfig.ScheduleInfo();
        info.startHour = start / 60;
        info.startMinute = start % 60;
        info.endHour = end / 60;
        info.endMinute = end % 60;
        info.days = new int[7];
        String[] Days = {"1", "2", "3", "4", InputExceptionReport.LEVEL_VERY_LOW, "6", "7"};
        String[] index = {"1", "2", "3", "4", InputExceptionReport.LEVEL_VERY_LOW, "6", "0"};
        int index_j = 0;
        for (int i = 0; i < Days.length; i++) {
            if (((1 << Integer.valueOf(index[i]).intValue()) & rep) != 0) {
                info.days[index_j] = Integer.valueOf(Days[Integer.valueOf(index[i]).intValue()]).intValue();
                index_j++;
            }
        }
        return info;
    }

    /* JADX WARN: Removed duplicated region for block: B:57:0x027f  */
    /* JADX WARN: Removed duplicated region for block: B:64:0x02ad A[LOOP:3: B:62:0x02a7->B:64:0x02ad, LOOP_END] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean setWatchAutoData(android.os.Bundle r29, android.service.notification.ZenModeConfig r30) throws org.json.JSONException, java.lang.NumberFormatException {
        /*
            Method dump skipped, instructions count: 700
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.notification.VivoZenModeHelperImpl.setWatchAutoData(android.os.Bundle, android.service.notification.ZenModeConfig):boolean");
    }

    public boolean setWatchFocusMode(Bundle data) {
        int watchManualStatus;
        boolean z;
        int watchManualFocusMode;
        boolean changed = false;
        synchronized (this.mZenModeHelper.mConfigLock) {
            ZenModeConfig newConfig = this.mZenModeHelper.mConfig.copy();
            int watchManualFocusMode2 = data.getInt("watch_latest_focus_manual_mode", -1);
            int watchLatestFocusManualFlag = data.getInt("watch_latest_focus_manual_flag", 0);
            int watchManualStatus2 = data.getInt("watch_latest_focus_manual_status", 0);
            this.mWatchManualTimeStamp = data.getLong("watch_latest_focus_manual_timestamp", System.currentTimeMillis());
            if (watchManualFocusMode2 == -1) {
                watchManualStatus = watchManualStatus2;
            } else {
                if (ZenModeHelper.DEBUG) {
                    VSlog.d(TAG, "watchManualFocusMode mode = " + watchManualFocusMode2 + " status = " + watchManualStatus2 + "time stamp = " + this.mWatchManualTimeStamp);
                }
                watchManualStatus = watchManualStatus2;
                changed = applyWatchManualState(newConfig, watchManualFocusMode2, watchManualStatus2, this.mWatchManualTimeStamp, watchLatestFocusManualFlag);
            }
            int watchExerciseFocusMode = data.getInt("watch_latest_focus_auto_start_mode", -1);
            if (watchExerciseFocusMode == -1) {
                z = true;
                watchManualFocusMode = watchManualFocusMode2;
            } else {
                if (!ZenModeHelper.DEBUG) {
                    watchManualFocusMode = watchManualFocusMode2;
                } else {
                    watchManualFocusMode = watchManualFocusMode2;
                    VSlog.d(TAG, "watchExerciseFocusMode mode = " + watchExerciseFocusMode + " status = " + data.getInt("watch_latest_focus_auto_start_status", 0) + "time stamp = " + data.getLong("watch_latest_focus_auto_start_timestamp", System.currentTimeMillis()));
                }
                z = true;
                changed = appleWatchDetectState(newConfig, watchExerciseFocusMode, data.getInt("watch_latest_focus_auto_start_status", 0) == 1, data.getLong("watch_latest_focus_auto_start_timestamp", System.currentTimeMillis())) || changed;
            }
            boolean autoDataResult = setWatchAutoData(data, newConfig);
            boolean changed2 = changed | autoDataResult;
            if (!autoDataResult && watchManualFocusMode != -1 && newConfig.manualRule == null && watchManualStatus == 0) {
                for (ZenModeConfig.ZenRule automaticRule : newConfig.automaticRules.values()) {
                    if (automaticRule.isAutomaticActive() && automaticRule.stateChangedTime < this.mWatchManualTimeStamp) {
                        automaticRule.snoozing = z;
                    }
                }
            }
            if (changed2) {
                switchFocusModeIfNeedLocked(newConfig, 1, null, true, this.mZenModeEnabled);
                this.mZenModeHelper.setConfigLocked(newConfig, (ComponentName) null, 5, "synchronize watch focus mode", 1000);
            }
        }
        for (ZenModeConfig.ZenRule zenRule : this.mWatchAutomaticZenRules) {
            if (this.mWatchAutoSwitchChange.contains(Integer.valueOf(zenRule.focusModeId))) {
                this.mZenModeHelper.updateAutomaticZenRule(zenRule.id, createAutomaticZenRule(zenRule), 5, "watchChange", Binder.getCallingUid());
            }
        }
        this.mWatchAutomaticZenRules.clear();
        this.mWatchAutoSwitchChange.clear();
        return false;
    }

    private AutomaticZenRule createAutomaticZenRule(ZenModeConfig.ZenRule rule) {
        AutomaticZenRule azr = new AutomaticZenRule(rule.name, rule.component, rule.configurationActivity, rule.conditionId, rule.zenPolicy, NotificationManager.zenModeToInterruptionFilter(rule.zenMode), rule.enabled, rule.creationTime);
        azr.setPackageName(rule.pkg);
        azr.setFocusMode(rule.focusModeId);
        azr.setTemporary(rule.temporary);
        azr.setModifiedTime(rule.modifiedTime);
        azr.setCategoryType(rule.mFocusModeCategory);
        return azr;
    }

    private boolean appleWatchDetectState(ZenModeConfig newConfig, int watchAutoDetectFocusMode, boolean on, long timeStamp) {
        boolean changed = false;
        if (this.mFocusModeConfigs.contains(watchAutoDetectFocusMode) && this.mFocusModeConfigs.get(watchAutoDetectFocusMode).getStatus() == 2) {
            List<ZenModeConfig.ZenRule> autoFocusRequest = newConfig.getAutoFocusRequests();
            int size = autoFocusRequest.size();
            boolean removeManualRule = false;
            int i = size - 1;
            while (true) {
                if (i < 0) {
                    break;
                }
                ZenModeConfig.ZenRule request = autoFocusRequest.get(i);
                VSlog.d(TAG, "request rule is " + request.toString());
                if (request.focusModeId == watchAutoDetectFocusMode && TextUtils.equals(request.enabler, "com.vivo.health") && TextUtils.equals(request.pkg, "com.vivo.health")) {
                    changed = true;
                    if (request.modifiedTime < timeStamp) {
                        if (on) {
                            request.modifiedTime = timeStamp;
                            request.mIsFromWatch = true;
                            autoFocusRequest.set(i, request);
                        } else {
                            removeManualRule = true;
                            autoFocusRequest.remove(request);
                        }
                    }
                }
                i--;
            }
            if (!changed && on) {
                ZenModeConfig.ZenRule rule = generateAutoFocusRequestLocked(watchAutoDetectFocusMode, "com.vivo.health", 1, true);
                rule.modifiedTime = timeStamp;
                autoFocusRequest.add(rule);
                changed = true;
            }
            if (removeManualRule && newConfig.manualRule != null && newConfig.manualRule.focusModeId == watchAutoDetectFocusMode) {
                handleManualRuleRemove(newConfig);
            }
            newConfig.setAutoFocusRequests(autoFocusRequest);
        }
        return changed;
    }

    private boolean applyWatchManualState(ZenModeConfig newConfig, int watchFocusMode, int manualSw, long watchTimeStamp, int watchLatestFocusManualFlag) {
        if (watchFocusMode == 255) {
            return true;
        }
        if (ZenModeHelper.DEBUG) {
            VSlog.d(TAG, "before handle watch Data ID, Cofig Manual Data: focusModeId " + newConfig.getLatestManualRuleId() + " timeStamp " + newConfig.getLatestManualTimeStamp() + " sw " + newConfig.getLatestFocusModeSwitch());
        }
        if (newConfig.manualRule != null) {
            if (newConfig.manualRule.creationTime >= watchTimeStamp && System.currentTimeMillis() >= newConfig.manualRule.creationTime) {
                return false;
            }
            newConfig.setWatchLatestFocusManualFlag(watchLatestFocusManualFlag);
            if (manualSw == 1) {
                if (watchFocusMode >= 0 && watchFocusMode < this.mFocusModeConfigs.size()) {
                    newConfig.manualRule.focusModeId = watchFocusMode;
                    newConfig.manualRule.creationTime = watchTimeStamp;
                    newConfig.manualRule.modifiedTime = watchTimeStamp;
                    newConfig.manualRule.enabler = "watch";
                    newConfig.manualRule.pkg = "watch";
                    newConfig.manualRule.mIsFromWatch = true;
                    setLatestOperation(newConfig, manualSw, watchTimeStamp, watchFocusMode);
                } else {
                    newConfig.manualRule = null;
                }
            } else if (manualSw == 0) {
                if (watchFocusMode >= 0 && watchFocusMode < this.mFocusModeConfigs.size()) {
                    setLatestOperation(newConfig, manualSw, watchTimeStamp, watchFocusMode);
                }
                newConfig.manualRule = null;
                removeTargetAutoFocusRequest(newConfig);
            }
            return true;
        }
        if (newConfig.getLatestManualTimeStamp() >= watchTimeStamp && System.currentTimeMillis() >= newConfig.getLatestManualTimeStamp()) {
            return false;
        }
        newConfig.setWatchLatestFocusManualFlag(watchLatestFocusManualFlag);
        if (manualSw == 1) {
            if (watchFocusMode >= 0 && watchFocusMode < this.mFocusModeConfigs.size()) {
                ZenModeConfig.ZenRule newRule = new ZenModeConfig.ZenRule();
                newRule.enabled = true;
                newRule.zenMode = 1;
                newRule.conditionId = null;
                newRule.enabler = "watch";
                newRule.pkg = "watch";
                newRule.creationTime = watchTimeStamp;
                newRule.focusModeId = watchFocusMode;
                newRule.modifiedTime = watchTimeStamp;
                newRule.mIsFromWatch = true;
                newConfig.manualRule = newRule;
                setLatestOperation(newConfig, manualSw, watchTimeStamp, watchFocusMode);
            }
        } else {
            if (watchFocusMode >= 0 && watchFocusMode < this.mFocusModeConfigs.size()) {
                setLatestOperation(newConfig, manualSw, watchTimeStamp, watchFocusMode);
            }
            removeTargetAutoFocusRequest(newConfig);
        }
        return true;
    }

    public int getCurrentUserId() {
        if (this.mInternal != null) {
            return this.mInternal.getCurrentUserId();
        }
        return 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerAlarm(long collectDataTime, String action) {
        long tempTime = collectDataTime;
        if (collectDataTime < System.currentTimeMillis() || collectDataTime > getNextSundayTime()) {
            tempTime = System.currentTimeMillis();
            this.mUploadTime = getNextSundayTime();
        }
        Intent tempIntent = new Intent(action);
        tempIntent.setPackage(VivoPermissionUtils.OS_PKG);
        PendingIntent tempPendingIntent = PendingIntent.getBroadcast(this.mContext, 0, tempIntent, 201326592);
        AlarmManager alarms = (AlarmManager) this.mContext.getSystemService("alarm");
        alarms.set(0, tempTime, tempPendingIntent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public long getNextSundayTime() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(7, 1);
        calendar.set(11, 0);
        calendar.set(12, 0);
        calendar.set(13, 0);
        calendar.set(14, 0);
        calendar.add(5, 7);
        return calendar.getTimeInMillis();
    }

    public boolean isDriveRule(ZenModeConfig.ZenRule rule) {
        return TextUtils.equals(rule.getPkg(), "com.google.android.gms") && rule.component != null && rule.component.toString().contains("Driving");
    }

    public void setAlreadyReady() {
        this.mAlreadyReady = true;
        Intent assistantIntent = new Intent();
        assistantIntent.setPackage(VivoSuperXNotificationManager.ASSIST_PKG);
        assistantIntent.setData(Uri.parse("assistant://vivo.com/guide?from=framework&to=focusmode"));
        this.mShareToWechatPi = PendingIntent.getActivity(this.mContext, 100, assistantIntent, 201326592);
    }

    public void updateSecretSystemList(Uri uri) {
        String hiddenStr;
        Uri XSPACE_PROCESS_KEEP_LIST = Settings.Secure.getUriFor(VivoXspaceBgStartController.SETTINGS_XSPACE_PKGS_KEY);
        Uri SAVE_POWER_SAVE_TYPE = Settings.Secure.getUriFor(SystemState.POWER_SAVE_STATE_TYPE);
        Uri SAVE_POWER_LAUNCHER_APP = Settings.Secure.getUriFor("sps_launcher_apps");
        Uri SAVE_POWER_RECOMMEND_APP = Settings.Secure.getUriFor("sps_recommend_apps");
        Uri SAVE_POWER_DEFAULT_APP = Settings.Secure.getUriFor("sps_default_white_apps");
        if (uri == null || XSPACE_PROCESS_KEEP_LIST.equals(uri)) {
            String hiddenStr2 = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), VivoXspaceBgStartController.SETTINGS_XSPACE_PKGS_KEY, 0);
            this.mHideNotiPkgs.clear();
            this.mHideNotiUids.clear();
            if (!TextUtils.isEmpty(hiddenStr2)) {
                String[] hiddenList = hiddenStr2.split(";");
                int i = 0;
                while (i < hiddenList.length) {
                    String[] splitArray = hiddenList[i].split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    if (splitArray.length < 2) {
                        hiddenStr = hiddenStr2;
                    } else {
                        hiddenStr = hiddenStr2;
                        this.mHideNotiPkgs.add(splitArray[0]);
                        this.mHideNotiUids.add(splitArray[1]);
                    }
                    i++;
                    hiddenStr2 = hiddenStr;
                }
            }
        }
        if (uri == null || SAVE_POWER_SAVE_TYPE.equals(uri) || SAVE_POWER_LAUNCHER_APP.equals(uri) || SAVE_POWER_RECOMMEND_APP.equals(uri) || SAVE_POWER_DEFAULT_APP.equals(uri)) {
            this.mInSavePower = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), SystemState.POWER_SAVE_STATE_TYPE, 0, -2) == 1;
            this.mSavePowerList.clear();
            if (this.mInSavePower) {
                String current_apps = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "sps_launcher_apps", 0);
                String recommend_apps = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "sps_recommend_apps", 0);
                String[] spsList = null;
                if (!TextUtils.isEmpty(current_apps)) {
                    spsList = current_apps.split("#");
                    for (String str : spsList) {
                        this.mSavePowerList.add(str);
                    }
                }
                if (!TextUtils.isEmpty(recommend_apps)) {
                    spsList = recommend_apps.split("#");
                    for (String str2 : spsList) {
                        this.mSavePowerList.add(str2);
                    }
                }
                handleDefaultSavePowerList(this.mSavePowerList, spsList);
            }
        }
    }

    public void mayHideInSpecialSystem(NotificationRecord r) {
        if (r == null) {
            return;
        }
        String pkg = r.getSbn().getPackageName();
        int uid = r.getUid();
        int originState = r.getSuppressedVisualEffects();
        if (isNotShowInSpecialStatus(pkg, uid)) {
            r.setSuppressedVisualEffects(originState | 512);
        } else {
            r.setSuppressedVisualEffects(originState & (-513));
        }
        mayHideInSavePower(r);
    }

    private boolean inSecretSystem(String pkg, int callingUid) {
        return this.mHideNotiPkgs.contains(pkg) && this.mHideNotiUids.contains(String.valueOf(callingUid));
    }

    public void mayHideInPartial(NotificationRecord r) {
        if (r != null && this.mPartialVHiddenApp.size() != 0) {
            String pkg = r.getSbn().getPackageName();
            int originState = r.getSuppressedVisualEffects();
            if (this.mPartialVHiddenApp.contains(pkg) && !TextUtils.equals(pkg, this.mTopPkgName)) {
                r.setSuppressedVisualEffects(originState | 256);
            } else {
                r.setSuppressedVisualEffects(originState & (-257));
            }
        }
    }

    public boolean isPackageInPartialSystem(String pkgName) {
        return this.mPartialVHiddenApp.contains(pkgName) && !TextUtils.equals(this.mTopPkgName, pkgName);
    }

    public boolean changeTopApp(String pkgName) {
        this.mTopPkgName = pkgName;
        if (this.mPartialVHiddenApp.contains(pkgName)) {
            return true;
        }
        return false;
    }

    public boolean isNotShowInSpecialStatus(String pkg, int callingUid) {
        if (IS_VOS) {
            if (this.mInSavePower) {
                return !this.mSavePowerList.contains(pkg);
            }
            return false;
        }
        return inSecretSystem(pkg, callingUid);
    }

    private void mayHideInSavePower(NotificationRecord r) {
        if (r != null && this.mSavePowerList.size() != 0) {
            String pkg = r.getSbn().getPackageName();
            int originState = r.getSuppressedVisualEffects();
            if (isNotShowInSpecialStatus(pkg, r.getUid())) {
                r.setSuppressedVisualEffects(originState | 1024);
            } else {
                r.setSuppressedVisualEffects(originState & (-1025));
            }
        }
    }

    private void handleManualRuleRemove(ZenModeConfig zenModeConfig) {
        zenModeConfig.manualRule = null;
        zenModeConfig.setLatestFocusModeSwitch(0);
    }

    private void setLatestOperation(ZenModeConfig zenModeConfig, int manualSw, long watchTimeStamp, int watchFocusMode) {
        zenModeConfig.setLatestFocusModeSwitch(manualSw);
        zenModeConfig.setLatestManualTimeStamp(watchTimeStamp);
        zenModeConfig.setLatestManualRuleId(watchFocusMode);
    }

    private void handleDefaultSavePowerList(ArraySet<String> savePowerList, String[] spsList) {
        String default_white_apps = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "sps_default_white_apps", 0);
        if (!TextUtils.isEmpty(default_white_apps)) {
            String[] spsList2 = default_white_apps.split("#");
            for (String str : spsList2) {
                this.mSavePowerList.add(str);
            }
        }
        for (int i = 0; i < this.mSavePowerDefaultList.length; i++) {
            this.mSavePowerList.add(this.mSavePowerDefaultList[i]);
        }
    }

    public void setSuperXSwitchStatus(boolean status) {
        this.mSuperXNotificationOn = status;
        this.mZenModeHelper.onFocusModeSwitchChanged();
        maybeReSendZenNoti(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$maybeReSendZenNoti$4(boolean isShowIsland) {
        updateZenModeNotification(this.mZenModeEnabled, this.mKeyguardShowing, isShowIsland);
    }

    public void maybeReSendZenNoti(final boolean isShowIsland) {
        this.mMainHandler.post(new Runnable() { // from class: com.android.server.notification.VivoZenModeHelperImpl$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$maybeReSendZenNoti$4(isShowIsland);
            }
        });
    }

    public ZenModeConfig getDefaultCtsConfig() {
        if (this.mDefaultCtsConfig == null) {
            this.mDefaultCtsConfig = this.mZenModeHelper.readDefaultConfig(this.mContext.getResources(), true);
        }
        return this.mDefaultCtsConfig;
    }

    public boolean isConditionIdChanged(Uri oldConditionId, Uri newConditionId) {
        ZenModeConfig.ScheduleInfo oldSchedule = ZenModeConfig.tryParseScheduleConditionId(oldConditionId);
        ZenModeConfig.ScheduleInfo newSchedule = ZenModeConfig.tryParseScheduleConditionId(newConditionId);
        if (oldSchedule == null || newSchedule == null) {
            return false;
        }
        return !oldSchedule.equals(newSchedule);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readEssentialDays() {
        String[] selectionArgs;
        Uri uriStr;
        ContentProviderClient client;
        Cursor cursor = null;
        try {
            try {
                selectionArgs = new String[]{"Calendar", "1", "10.0", "calendar"};
                Class[] parameterTypes = {Uri.class, Integer.TYPE};
                Object[] parameters = {Uri.parse(NotificationBadBehaviorManager.CONFIGSYSTEM_URI), 0};
                Class<?> ownerClass = Class.forName("android.content.ContentProvider");
                Method method = ownerClass.getMethod("maybeAddUserId", parameterTypes);
                method.setAccessible(true);
                uriStr = (Uri) method.invoke(null, parameters);
                client = this.mContext.getContentResolver().acquireUnstableContentProviderClient(uriStr);
            } catch (Exception e) {
                VSlog.d(TAG, "Something wrong when load ClockData " + e.toString());
                if (0 == 0) {
                    return;
                }
            }
            if (client == null) {
                VSlog.d(TAG, "getHolidayInfoFromUnifiedConfig = client is null");
                if (0 != 0) {
                    cursor.close();
                    return;
                }
                return;
            }
            cursor = client.query(uriStr, null, null, selectionArgs, null);
            if (cursor != null) {
                VSlog.d(TAG, "getHolidayInfoFromUnifiedConfig = the cursor count is " + cursor.getCount());
                if (cursor.getCount() > 0 && cursor.moveToFirst()) {
                    byte[] fileContent = cursor.getBlob(cursor.getColumnIndexOrThrow("filecontent"));
                    parseHolidayData(fileContent);
                    VSlog.d(TAG, "Start print holidayInfo mWorkDays " + this.mWorkDays.toString() + " mFreeDays " + this.mFreeDays.toString() + " mYear " + this.mYear);
                }
            } else {
                VSlog.d(TAG, "getHolidayInfoFromUnifiedConfig = cursor is null, lock failed, next checking for update!");
            }
            if (cursor == null) {
                return;
            }
            cursor.close();
        } catch (Throwable th) {
            if (0 != 0) {
                cursor.close();
            }
            throw th;
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:14:0x0049  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void parseHolidayData(byte[] r15) throws org.xmlpull.v1.XmlPullParserException, java.io.IOException {
        /*
            Method dump skipped, instructions count: 500
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.notification.VivoZenModeHelperImpl.parseHolidayData(byte[]):void");
    }

    public void setHolidayInfo(int year, String workDay, String freeDay) {
        synchronized (this.mZenModeHelper.mConfigLock) {
            this.mYear = year;
            String[] workDay_list = workDay.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            String[] freeDay_list = freeDay.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            this.mWorkDays = new ArrayList<>();
            this.mFreeDays = new ArrayList<>();
            for (int index = 0; index < workDay_list.length; index++) {
                this.mWorkDays.add(workDay_list[index].substring(workDay_list[index].indexOf(LcmContext.LCM_JSON_DELIMITER_OBJ) + 1));
            }
            for (int index2 = 0; index2 < freeDay_list.length; index2++) {
                this.mFreeDays.add(freeDay_list[index2].substring(freeDay_list[index2].indexOf(LcmContext.LCM_JSON_DELIMITER_OBJ) + 1));
            }
            this.mLastUpdateHolidayInformsTime = System.currentTimeMillis();
            VSlog.d(TAG, "year " + year + " workDays " + this.mWorkDays + " freeDays " + this.mFreeDays);
        }
    }

    public boolean shouldSnnozing(ZenModeConfig.ZenRule zenRule, Calendar calendar, int categoryType) {
        if (categoryType == 0) {
            return false;
        }
        if (isCrossDay(tryParseRuleActiveTime(zenRule), tryParseHourAndMinuteToPair(zenRule.conditionId.getQueryParameter("end")))) {
            long latestEndTime = getFormerActiveTime(zenRule, true);
            Pair<Integer, Integer> modifyTime = timeToHourAndMinute(latestEndTime);
            VSlog.d(TAG, "The rule foreActiveTime is " + modifyTime.first + VivoWmsFoldUiUtil.COLON_SEPARATOR + modifyTime.second);
            calendar.setTimeInMillis(latestEndTime);
        }
        int daysOfWeek = calendar.get(7);
        int currentDay = calendar.get(6);
        int currenYear = calendar.get(1);
        if (this.mYear == 0) {
            this.mYear = currenYear;
        } else if (currenYear != this.mYear) {
            return false;
        }
        boolean isWorkDay = daysOfWeek >= 2 && daysOfWeek <= 6;
        VSlog.d(TAG, "daysOfWeek " + daysOfWeek + " currentDay " + currentDay + " categoryType " + categoryType);
        if (categoryType == 1) {
            if ((!isWorkDay || this.mFreeDays.contains(String.valueOf(currentDay))) && !this.mWorkDays.contains(String.valueOf(currentDay))) {
                return true;
            }
        } else if (categoryType == 2 && !this.mFreeDays.contains(String.valueOf(currentDay)) && (isWorkDay || this.mWorkDays.contains(String.valueOf(currentDay)))) {
            return true;
        }
        return false;
    }
}
