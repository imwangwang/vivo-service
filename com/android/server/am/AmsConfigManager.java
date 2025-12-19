package com.android.server.am;

import android.os.Build;
import android.os.SystemProperties;
import com.android.server.UnifiedConfigThread;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.am.frozen.FrozenUtils;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.location.vcode.TaskBase;
import com.android.server.media.VivoMediaResourceService;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.policy.VivoPolicyConstant;
import com.android.server.wm.FingerprintIconWindow;
import com.vivo.services.proxcali.GameSdkInfoListener;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.qos.scene.list.InputMethodScene;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;
import vivo.app.configuration.StringList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AmsConfigManager {
    private static final String ACTIVITYOPT = "ActivityOpt";
    private static final String ACTIVITY_NUM_CONTROL = "activity_num_control";
    private static final String AMS_CONFIG_FILE = "/data/bbkcore/AmsConfigManager_amsconfig_1.0.xml";
    private static final String AMS_FEATURE_FILE = "/data/bbkcore/AmsConfigManager_amsfeature_1.0.xml";
    private static final String ANR_MONITOR_DISABLED_PACKAGE = "anr_monitor_disabled_package";
    private static final String ANR_MONITOR_PACKAGE = "anr_monitor_package";
    private static final String APPFREEFORM_TYPE = "appfreeform_data";
    private static final String APPFREEFORM_WHITE = "appfreeform_white";
    private static final String BGSTART_ALLOWED_ACTIVITY = "bgstart_allowed_activity";
    private static final String BGSTART_ALLOWED_SERVICE = "bgstart_allowed_service";
    private static final String BINDER_STATS = "binder_stats";
    private static final String BROADCASTOPT = "BroadcastOpt";
    private static final String CNGCORE_BLACK = "cngcore_black";
    private static final String ENABLE_BINDER_STAT = "enable_binder_stat";
    private static final String ENABLE_BINDER_STAT_DELAY = "enable_binder_stat_delay";
    private static final String FORCESTOPOPT = "ForceStopOpt";
    private static final String FORCE_STOP_APP = "force_stop_app";
    private static final String IS_INCONTROL = "is_incontrol";
    private static final String MAXACTIVITIES = "maxActivitiesInTask";
    private static final String MAXSAMEACTIVITIES = "maxSameActivitiesInTask";
    private static final String NOTIFICATION_TRAMPOLINE_WHITELIST = "notification_trampoline_whitelist";
    private static final String PROCESSOPT = "ProcessOpt";
    private static final String PROVIDEROPT = "ProviderOpt";
    private static final String REPORT_NUMBER = "report_number";
    private static final String REPORT_TIME = "report_time";
    private static final String SAMPLING_NUMBER = "sampling_number";
    private static final String SERVICEOPT = "ServiceOpt";
    private static final String SIZECOMPATMODEOPT = "SizeCompatModeOpt";
    private static final String SPLASHOPT = "enable_splashOpt";
    private static final String STARTING_SURFACE_BLACK_APP_LIST = "starting_surface_disallowed_list";
    private static final String TAG = "AmsConfigManager";
    private static final String VIVO_BGSTART = "vivo_bgstart";
    private static final String VIVO_PROTECTED_BROADCAST = "vivo_protected_broadcast";
    private static final String VIVO_SPLASH_OPT_LIST = "vivo_splash_opt_component";
    private static final String VIVO_UNPROTECTED_BROADCAST = "vivo_unprotected_broadcast";
    private static final String VIVO_UNPROTECTED_BROADCAST_DL = "vivo_unprotected_broadcast_dl";
    private static AmsConfigManager sInstance = null;
    private final List<String> BGSTART_ALLOWED_APP;
    private final boolean IS_LOG_CTRL_OPEN;
    private final int ONE_MINUTE;
    private final List<String> VIVO_PROTECTED_BROADCAST_BL;
    private final List<String> VIVO_PROTECTED_BROADCAST_BL_DL;
    private final List<String> VIVO_PROTECTED_BROADCAST_WL;
    private boolean mANRMonitorFeatureDisabled;
    private ContentValuesList mActivityControlList;
    private ConfigurationObserver mActivityControlObserver;
    private boolean mActivityOpt;
    private List<String> mAnrDumpTraceDisallowedProcesses;
    private final String[] mAnrDumpTraceNativeProcesses;
    private List<String> mAnrDumpTracePersistentProcesses;
    private final List<String> mAnrMonitorDisabledPackages;
    private StringList mAnrMonitorPackageDisabledStringList;
    private List<String> mAnrMonitorPackageList;
    private ConfigurationObserver mAnrMonitorPackageObserver;
    private StringList mAnrMonitorPackageStringList;
    private HashMap<String, String> mAppFreeformDataMap;
    private ContentValuesList mAppFreeformDataValueList;
    private ConfigurationObserver mAppFreeformTypeWhiteListObserver;
    private ConfigurationObserver mAppFreeformWhiteListObserver;
    private HashMap<String, String> mAppFreeformWhiteMap;
    private ContentValuesList mAppFreeformWhiteValueList;
    private List<String> mAvoidUserLeavingComponentList;
    private List<String> mBgstartAllowedActivityList;
    private ConfigurationObserver mBgstartAllowedActivityObserver;
    private StringList mBgstartAllowedActivityStringList;
    private List<String> mBgstartAllowedServiceList;
    private ConfigurationObserver mBgstartAllowedServiceObserver;
    private StringList mBgstartAllowedServiceStringList;
    private ContentValuesList mBinderControlList;
    private ConfigurationObserver mBinderControlObserver;
    private boolean mBroadcastOpt;
    private List<String> mCngcoreBlackAppList;
    private ConfigurationObserver mCngcoreBlackAppObserver;
    private StringList mCngcoreBlackStringList;
    private AbsConfigurationManager mConfigurationManager;
    private boolean mEnableBinderSampleStats;
    private int mEnableBinderStatDelay;
    private boolean mEnableBinderStats;
    private boolean mEnableLifeCycleMonitor;
    private ArrayList<String> mExcessiveCpuFilterList;
    private List<String> mForceStopAppList;
    private ConfigurationObserver mForceStopAppObserver;
    private StringList mForceStopAppStringList;
    private boolean mForceStopOpt;
    private boolean mIs_Incontrol;
    private List<String> mLifeCycleMonitorBacklist;
    private int mMaxActivitiesInTask;
    private int mMaxSameActivitiesInTask;
    private List<String> mNotiTrampolineWhiteList;
    private ConfigurationObserver mNotiTrampolineWhiteObserver;
    private StringList mNotiTrampolineWhiteStringList;
    private boolean mProcessOpt;
    private boolean mProviderOpt;
    private int mReportNumber;
    private int mReportTime;
    private int mSampleNumber;
    private boolean mServiceOpt;
    private boolean mSizeCompatModeOpt;
    private boolean mSplashOpt;
    private List<String> mSplashOptComponentList;
    private StringList mSplashOptComponentStringList;
    private ConfigurationObserver mSplashOptObserver;
    private StringList mStartingSurfaceBlackAppComponentList;
    private List<String> mStartingSurfaceBlackAppList;
    private ConfigurationObserver mStartingSurfaceObserver;
    private List<String> mTooManyActivitiesRestrictedList;
    private boolean mVivoBgstartAllowed;
    private VivoFrameworkFactory mVivoFrameworkFactory;
    private List<String> mVivoProtectedBroadcastBlackDlList;
    private ConfigurationObserver mVivoProtectedBroadcastBlackDlObserver;
    private StringList mVivoProtectedBroadcastBlackDlStringList;
    private List<String> mVivoProtectedBroadcastBlackList;
    private ConfigurationObserver mVivoProtectedBroadcastBlackObserver;
    private StringList mVivoProtectedBroadcastBlackStringList;
    private List<String> mVivoProtectedBroadcastWhiteList;
    private ConfigurationObserver mVivoProtectedBroadcastWhiteObserver;
    private StringList mVivoProtectedBroadcastWhiteStringList;

    public HashMap<String, String> getAppFreeformWhiteMap() {
        HashMap<String, String> map;
        synchronized (this.mAppFreeformWhiteMap) {
            map = this.mAppFreeformWhiteMap;
        }
        return map;
    }

    public HashMap<String, String> getAppFreeformDataMap() {
        HashMap<String, String> map;
        synchronized (this.mAppFreeformDataMap) {
            map = this.mAppFreeformDataMap;
        }
        return map;
    }

    public String getAppFreeformType(String key) {
        String str;
        synchronized (this.mAppFreeformWhiteMap) {
            str = this.mAppFreeformWhiteMap.get(key);
        }
        return str;
    }

    public String getAppFreeformData(String key) {
        String str;
        synchronized (this.mAppFreeformDataMap) {
            str = this.mAppFreeformDataMap.get(key);
        }
        return str;
    }

    public List<String> getTooManyActivitiesRestrictedList() {
        return this.mTooManyActivitiesRestrictedList;
    }

    public ArrayList<String> getExcessiveCpuFilterList() {
        return this.mExcessiveCpuFilterList;
    }

    private AmsConfigManager() {
        this.IS_LOG_CTRL_OPEN = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes") || Build.TYPE.equals("eng");
        this.mStartingSurfaceBlackAppList = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.1
            {
                add("com.vivo.upslide");
                add("com.vivo.vivoconsole");
                add("com.google.android.apps.googleassistant");
                add("com.android.bbk.lockscreen3");
                add("com.android.stk");
                add("com.google.android.googlequicksearchbox");
                add("com.google.ar.lens");
                add("com.hanweb.android.zhejiang.activity");
                add("com.timanetworks.android.frame.audisuper.release");
                add("com.mobile.legends");
                add("com.chinalife.ehome");
                add("szhome.bbs");
                add("recorder.screenrecorder.videoeditor");
            }
        };
        this.mNotiTrampolineWhiteList = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.2
            {
                add("com.song.test");
            }
        };
        this.mAppFreeformWhiteMap = new HashMap<String, String>() { // from class: com.android.server.am.AmsConfigManager.3
            {
                put(PivotConstant.PKG_KING_HONOR, "caller");
                put(GameSdkInfoListener.GAME_PUBG_PKG, "caller");
                put("com.miHoYo.Yuanshen", "caller");
                put("com.miHoYo.ys.bilibili", "caller");
                put("com.tencent.lolm", "caller");
                put("com.tencent.jkchess", "caller");
                put("com.tencent.tmgp.cf", "caller");
                put("com.tencent.tmgp.cod", "caller");
                put(VivoFirewall.APP_FILTER_PKG, "caller");
                put("com.tencent.mobileqq/com.tencent.open.agent.AgentActivity", "login");
                put("tv.danmaku.bili/.activities.login.SSOCodeActivity", "login");
                put("com.tencent.mobileqq/.activity.JumpActivity", "share");
                put("com.tencent.mm/.ui.LauncherUI", "share");
                put("com.tencent.mm/.plugin.base.stub.WXEntryActivity", "share");
                put("com.tencent.qt.qtl/.opensdk.entry.OpenSDKEntryActivity", "share");
                put("com.tencent.weishi/com.tencent.oscar.common.IntentHandleActivity", "share");
                put("com.tencent.gamehelper.smoba/com.tencent.gamehelper.router.MediatorRouterActivity", "share");
                put("com.tencent.mobileqq/cooperation.qwallet.open.AppPayActivity", "pay");
                put("com.tencent.mm/.plugin.base.stub.WXPayEntryActivity", "pay");
                put("com.tencent.mm/.plugin.base.stub.WXCustomSchemeEntryActivity", "pay");
                put("com.unionpay/.uppay.PayActivity", "pay");
            }
        };
        this.mAppFreeformDataMap = new HashMap<String, String>() { // from class: com.android.server.am.AmsConfigManager.4
            {
                put("share", "1");
                put("pay", "2");
                put("login", "3");
                put("other", "0");
            }
        };
        this.mANRMonitorFeatureDisabled = false;
        this.mTooManyActivitiesRestrictedList = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.5
            {
                add("com.tencent.mm/.ui.NoRomSpaceDexUI");
            }
        };
        this.mCngcoreBlackAppList = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.6
            {
                add("com.google.android.googlequicksearchbox");
                add("com.google.android.gm");
                add("com.google.android.apps.maps");
                add("com.google.android.youtube");
                add("com.google.android.apps.docs");
                add("com.google.android.apps.youtube.music");
                add("com.google.android.videos");
                add("com.google.android.apps.tachyon");
                add("com.google.android.apps.photos");
                add("com.google.android.apps.magazines");
                add("com.google.android.play.games");
                add("com.google.android.calendar");
                add("com.google.android.apps.docs.editors.docs");
                add("com.google.android.apps.docs.editors.sheets");
                add("com.google.android.apps.docs.editors.slides");
                add("com.google.android.apps.books");
                add("com.google.ar.lens");
                add("com.google.android.inputmethod.latin");
                add("com.google.android.apps.walletnfcrel");
                add("com.google.android.apps.nbu.paisa.user");
                add("com.google.earth");
                add("com.google.android.apps.podcasts");
                add("com.google.android.apps.chromecast.app");
                add("com.google.android.apps.subscriptions.red");
                add("com.google.android.keep");
                add("com.android.vending");
            }
        };
        this.BGSTART_ALLOWED_APP = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.7
            {
                add("com.iqoo.secure");
                add("com.vivo.safecenter");
                add("com.bbk.cloud");
                add("com.bbk.updater");
                add("com.vivo.browser");
                add("com.mobile.cos.iroaming");
                add("com.eg.android.AlipayGphone");
                add("com.vivo.share");
                add("com.google.android.gms");
                add("com.bbk.theme");
                add("com.unionpay.tsmservice");
                add("com.vivo.customtool");
                add("com.vivo.imanager");
                add("com.vivo.weather");
                add("com.bbk.appstore");
                add("com.vivo.cota");
                add("com.vivo.widget.cleanspeed");
                add("com.vivo.video.floating");
                add("com.vivo.gamecube");
                add("com.vivo.SmartKey");
                add("com.vivo.smartshot");
                add("com.vivo.sos");
                add("com.vivo.connbase");
                add("com.vivo.custom.shell");
                add("com.vivo.ep.client");
                add("com.youku.widget.vivo");
                add(QoSConstants.PKG_AGENT);
                add("com.vivo.wallet");
                add("com.baidu.carlife.vivo");
                add("net.easyconn.carman.neutral.vp");
                add("com.vivo.base.agent");
                add("com.vivo.upnpserver");
                add("com.vivo.devicereg");
                add(PivotConstant.PKG_AI_COPILOT);
                add("com.vivo.gamespace");
                add("com.vivo.ai.base.copilot");
                add("com.vivo.familycare.local");
                add("com.vivo.appstore");
                add("com.vivo.seservice");
                add("com.tencent.qqmusic");
                add("com.vivo.translator");
                add("com.vivo.cipherchain");
                add("com.vivo.smartkeyboard");
                add("com.vivo.smartmultiwindow");
                add("com.vivo.globaldragdrop");
            }
        };
        this.mBgstartAllowedServiceList = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.8
        };
        this.mForceStopAppList = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.9
            {
                add("com.android.bbkmusic");
                add("com.android.settings");
                add("com.bbk.theme");
                add("com.vivo.appstore");
                add("com.bbk.appstore");
                add("com.android.providers.downloads");
                add("com.android.bbksoundrecorder");
                add("com.vivo.smartshot");
                add("com.vivo.browser");
                add("com.vivo.email");
                add("com.vivo.FMRadio");
                add(VivoFirewall.APP_FILTER_PKG);
                add("com.iqoo.trafficupgrade");
            }
        };
        this.mAnrMonitorPackageList = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.10
            {
                add("com.android.systemui");
                add("com.bbk.launcher2");
                add("com.android.launcher3");
                add("com.vivo.upslide");
                add("com.vivo.gallery");
                add("com.android.bbkmusic");
                add("com.vivo.daemonService");
                add("com.android.camera");
                add("com.vivo.car.networking");
                add("com.vivo.carlauncher");
                add(QoSConfigConstants.TAG_PHONE);
            }
        };
        this.mAnrMonitorDisabledPackages = new ArrayList();
        this.VIVO_PROTECTED_BROADCAST_BL = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.11
            {
                add("status.bar.update.plmn.spn");
                add("launcher.action.CHANGE_APPLICATION_NOTIFICATION_NUM");
                add("com.vivolog.controllog");
                add("com.vivo.wallet.bookkeep.action.AUTO_BILL_STATE_CHANGE");
                add("com.vivo.upslide.intent.action.GESTURE_START");
                add("com.vivo.upslide.intent.action.GESTURE_END");
                add("com.vivo.networkstate.start_cdrx_CC");
                add("com.vivo.browser.SANDBOX_ACTION");
                add("com.vivo.agent.action.APP_DATA_INIT");
                add("com.vivo.action.PHONE_ORIENTATION.TIME");
                add("com.vivo.action.KEYGUARD_STATE_CHANGED");
                add("com.android.systemui.statusbar.phone.CLOSE_CAMERA");
                add("com.android.camera.ACTION_START_PREVIEW");
                add(VivoMediaResourceService.ACTION_OPEN_CAMERA);
                add(VivoMediaResourceService.ACTION_CLOSE_CAMERA);
                add("android.vivo.smartunlock.action.DATA");
                add("action_track_event_day_regularly");
                add("com.vivo.browser_TMF_TMS-Main_action.ka.ase ");
                add("com.vivo.action.calendar.APPWIDGET_UPDATE_LOCAL");
                add("com.vivo.widget.calendar.APPWIDGET_SCHEDULED_UPDATE");
                add("vivo.intent.action.GAME_PAD_RIGHT_KEY_TEST");
                add("vivo.intent.action.GAME_PAD_LEFT_KEY_TEST");
            }
        };
        this.mVivoProtectedBroadcastBlackList = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.12
        };
        this.VIVO_PROTECTED_BROADCAST_BL_DL = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.13
            {
                add("status.bar.update.plmn.spn");
                add("launcher.action.BEGIN_DOWNLOAD");
                add("com.vivo.upslide.intent.action.GESTURE_START");
                add("com.vivo.upslide.intent.action.GESTURE_END");
                add("com.vivo.action.PHONE_ORIENTATION.TIME");
                add("com.vivo.action.KEYGUARD_STATE_CHANGED");
                add("com.bbk.appstore.ACTION_RESERVATION_AWAKE");
                add("com.bbk.appstore.action.UPDATE_NUM");
                add("com.android.systemui.statusbar.phone.CLOSE_CAMERA");
                add("android.vivo.smartunlock.action.DATA");
                add("android.vivo.bbklog.action.startMemoryLeakLogService");
                add("android.vivo.bbklog.action.export_finish");
                add(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED);
                add("android.provider.Telephony.SPN_STRINGS_UPDATED");
                add("action_track_event_day_regularly");
                add("com.vivo.browser_TMF_TMS-Main_action.ka.ase ");
                add("com.vivo.action.calendar.APPWIDGET_UPDATE_LOCAL");
                add("com.vivo.widget.calendar.APPWIDGET_SCHEDULED_UPDATE");
                add("vivo.intent.action.GAME_PAD_RIGHT_KEY_TEST");
                add("vivo.intent.action.GAME_PAD_LEFT_KEY_TEST");
            }
        };
        this.mVivoProtectedBroadcastBlackDlList = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.14
        };
        this.VIVO_PROTECTED_BROADCAST_WL = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.15
            {
                add("vivo.intent.action");
                add("vivo.app.action");
                add("vivo.action");
                add("iqoo.secure.action");
                add("gallery_widget");
                add("com.vivo");
                add("com.suntek.rcs.action");
                add("com.suntek.mway.rcs");
                add("com.cn.google.AlertClock");
                add("com.bbk");
                add("com.android.providers.contacts");
                add("com.android.provider.telephony");
                add("com.android.phone.action");
                add("com.vivo.updater.action");
                add("com.android.mms");
                add(QoSConstants.PKG_CALLER_UI);
                add("com.android.contacts");
                add("com.android.action");
                add("android.intent.action.VIVO_CONTENT_CHANGED");
                add("android.intent.action.UPDATE_FUN_DOWNLOAD_NOTIFICATION_CLICKED");
                add("android.intent.action.UPDATE_FUN_DOWNLOAD_COMPLETED");
                add("android.intent.action.START_FLASH_ACTION");
                add("android.intent.action.FINISH_FLASH_ACTION");
                add("android.intent.action.ALARM_CHANGED");
                add("vivo_android");
                add("vivo.intent.system_share_start");
                add("vivo.android.intent.action");
                add("vivo.action");
                add("new.com.vivo.updater");
                add("new.com.bbk.updater");
                add("iqoo.action");
                add("com.widget.color.changed");
                add("com.photos.update");
                add("com.globalsearch.action_upgrade");
                add("com.android.vivo.tws");
                add("com.android.settings");
                add("com.android.providers.contacts");
                add(QoSConfigConstants.TAG_PHONE);
                add("com.android.notes");
                add("com.android.music");
                add("com.android.mms");
                add("com.android.internal.action");
                add("com.android.filemanager.action");
                add("com.android.bbksoundrecorder");
                add("com.android.dialer");
                add("com.android.crontab");
                add("com.android.BBKCrontab");
                add("bbk.media.action");
                add("bbk.intent.action");
                add("android.intent.action.auto_bright");
            }
        };
        this.mVivoProtectedBroadcastWhiteList = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.16
        };
        this.mAnrDumpTraceDisallowedProcesses = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.17
            {
                add(InputMethodScene.PKG_BAIDU_VIVO);
            }
        };
        this.mAnrDumpTracePersistentProcesses = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.18
            {
                add(QoSConfigConstants.TAG_PHONE);
            }
        };
        this.mAnrDumpTraceNativeProcesses = new String[]{QoSConfigConstants.CMDLINE_AUDIO_SERVER, QoSConfigConstants.CMDLINE_CAMERA_SERVER, QoSConfigConstants.CMDLINE_PREFIX_MEDIA_SERVER, QoSConfigConstants.CMDLINE_SURFACE_FLINGER, QoSConfigConstants.TAG_MEDIA_SERVER, "mediaserver64", "/system/bin/mediaserver64", "media.vivocodec", "/system/bin/mediavivocodec", "/vendor/bin/hw/vendor.vivo.hardware.sectee@1.0-service"};
        this.mExcessiveCpuFilterList = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.19
            {
                add("com.vivo.bsptest");
                add("com.netease.my.vivo");
                add("com.netease.l10.vivo");
                add("com.netease.tx.vivo");
            }
        };
        this.mSplashOptComponentList = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.20
            {
                add("com.ss.android.article.news/com.android.bytedance.search.SearchActivity");
                add("com.ss.android.article.news/com.ss.android.detail.feature.detail2.view.NewDetailActivity");
                add("com.zhihu.android/.comment.ui.activity.CommentListActivity");
            }
        };
        this.mSplashOpt = true;
        this.mIs_Incontrol = true;
        this.mMaxActivitiesInTask = 200;
        this.mMaxSameActivitiesInTask = 150;
        this.mVivoBgstartAllowed = false;
        this.mBgstartAllowedActivityList = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.21
        };
        this.ONE_MINUTE = FrozenUtils.ONE_MIN;
        this.mEnableBinderStats = true;
        this.mEnableBinderSampleStats = true;
        this.mSampleNumber = 10;
        this.mReportTime = TaskBase.MILLILS_OF_DAY;
        this.mReportNumber = 1000;
        this.mEnableBinderStatDelay = FrozenUtils.ONE_MIN;
        this.mActivityOpt = true;
        this.mServiceOpt = true;
        this.mBroadcastOpt = true;
        this.mProviderOpt = true;
        this.mProcessOpt = true;
        this.mSizeCompatModeOpt = true;
        this.mForceStopOpt = true;
        this.mCngcoreBlackAppObserver = new ConfigurationObserver() { // from class: com.android.server.am.AmsConfigManager.23
            public void onConfigChange(String file, String name) {
                if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(AmsConfigManager.TAG, "onConfigChange file:" + file + ",name = " + name);
                }
                if (AmsConfigManager.this.mConfigurationManager == null) {
                    if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                        VSlog.e(AmsConfigManager.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.23.1
                    @Override // java.lang.Runnable
                    public void run() {
                        AmsConfigManager.this.mCngcoreBlackStringList = AmsConfigManager.this.mConfigurationManager.getStringList(AmsConfigManager.AMS_CONFIG_FILE, AmsConfigManager.CNGCORE_BLACK);
                        AmsConfigManager.this.updateCngcoreBlackAppList();
                    }
                });
            }
        };
        this.mAppFreeformWhiteListObserver = new ConfigurationObserver() { // from class: com.android.server.am.AmsConfigManager.24
            public void onConfigChange(String file, String name) {
                if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(AmsConfigManager.TAG, "onConfigChange file:" + file + ",name = " + name);
                }
                if (AmsConfigManager.this.mConfigurationManager == null) {
                    if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                        VSlog.e(AmsConfigManager.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.24.1
                    @Override // java.lang.Runnable
                    public void run() {
                        AmsConfigManager.this.mAppFreeformWhiteValueList = AmsConfigManager.this.mConfigurationManager.getContentValuesList(AmsConfigManager.AMS_CONFIG_FILE, AmsConfigManager.APPFREEFORM_WHITE);
                        AmsConfigManager.this.updateAppFreeformWhiteMap();
                    }
                });
            }
        };
        this.mAppFreeformTypeWhiteListObserver = new ConfigurationObserver() { // from class: com.android.server.am.AmsConfigManager.25
            public void onConfigChange(String file, String name) {
                if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(AmsConfigManager.TAG, "onConfigChange file:" + file + ",name = " + name);
                }
                if (AmsConfigManager.this.mConfigurationManager == null) {
                    if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                        VSlog.e(AmsConfigManager.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.25.1
                    @Override // java.lang.Runnable
                    public void run() {
                        AmsConfigManager.this.mAppFreeformDataValueList = AmsConfigManager.this.mConfigurationManager.getContentValuesList(AmsConfigManager.AMS_CONFIG_FILE, AmsConfigManager.APPFREEFORM_TYPE);
                        AmsConfigManager.this.updateAppFreeformDataMap();
                    }
                });
            }
        };
        this.mVivoProtectedBroadcastBlackObserver = new ConfigurationObserver() { // from class: com.android.server.am.AmsConfigManager.26
            public void onConfigChange(String file, String name) {
                if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(AmsConfigManager.TAG, "onConfigChange file:" + file + ",name = " + name);
                }
                if (AmsConfigManager.this.mConfigurationManager == null) {
                    if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                        VSlog.e(AmsConfigManager.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.26.1
                    @Override // java.lang.Runnable
                    public void run() {
                        AmsConfigManager.this.mVivoProtectedBroadcastBlackStringList = AmsConfigManager.this.mConfigurationManager.getStringList(AmsConfigManager.AMS_CONFIG_FILE, AmsConfigManager.VIVO_UNPROTECTED_BROADCAST);
                        AmsConfigManager.this.updateVivoProtectedBroadcastBlackList();
                    }
                });
            }
        };
        this.mVivoProtectedBroadcastBlackDlObserver = new ConfigurationObserver() { // from class: com.android.server.am.AmsConfigManager.27
            public void onConfigChange(String file, String name) {
                if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(AmsConfigManager.TAG, "onConfigChange file:" + file + ",name = " + name);
                }
                if (AmsConfigManager.this.mConfigurationManager == null) {
                    if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                        VSlog.e(AmsConfigManager.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.27.1
                    @Override // java.lang.Runnable
                    public void run() {
                        AmsConfigManager.this.mVivoProtectedBroadcastBlackDlStringList = AmsConfigManager.this.mConfigurationManager.getStringList(AmsConfigManager.AMS_CONFIG_FILE, AmsConfigManager.VIVO_UNPROTECTED_BROADCAST_DL);
                        AmsConfigManager.this.updateVivoProtectedBroadcastBlackDlList();
                    }
                });
            }
        };
        this.mVivoProtectedBroadcastWhiteObserver = new ConfigurationObserver() { // from class: com.android.server.am.AmsConfigManager.28
            public void onConfigChange(String file, String name) {
                if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(AmsConfigManager.TAG, "onConfigChange file:" + file + ",name = " + name);
                }
                if (AmsConfigManager.this.mConfigurationManager == null) {
                    if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                        VSlog.e(AmsConfigManager.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.28.1
                    @Override // java.lang.Runnable
                    public void run() {
                        AmsConfigManager.this.mVivoProtectedBroadcastWhiteStringList = AmsConfigManager.this.mConfigurationManager.getStringList(AmsConfigManager.AMS_CONFIG_FILE, AmsConfigManager.VIVO_PROTECTED_BROADCAST);
                        AmsConfigManager.this.updateVivoProtectedBroadcastWhiteList();
                    }
                });
            }
        };
        this.mBgstartAllowedActivityObserver = new ConfigurationObserver() { // from class: com.android.server.am.AmsConfigManager.29
            public void onConfigChange(String file, String name) {
                if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(AmsConfigManager.TAG, "onConfigChange file:" + file + ",name = " + name);
                }
                if (AmsConfigManager.this.mConfigurationManager == null) {
                    if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                        VSlog.e(AmsConfigManager.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.29.1
                    @Override // java.lang.Runnable
                    public void run() {
                        AmsConfigManager.this.mBgstartAllowedActivityStringList = AmsConfigManager.this.mConfigurationManager.getStringList(AmsConfigManager.AMS_CONFIG_FILE, AmsConfigManager.BGSTART_ALLOWED_ACTIVITY);
                        AmsConfigManager.this.updateBgstartAllowedActivityList();
                    }
                });
            }
        };
        this.mBgstartAllowedServiceObserver = new ConfigurationObserver() { // from class: com.android.server.am.AmsConfigManager.30
            public void onConfigChange(String file, String name) {
                if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(AmsConfigManager.TAG, "onConfigChange file:" + file + ",name = " + name);
                }
                if (AmsConfigManager.this.mConfigurationManager == null) {
                    if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                        VSlog.e(AmsConfigManager.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.30.1
                    @Override // java.lang.Runnable
                    public void run() {
                        AmsConfigManager.this.mBgstartAllowedServiceStringList = AmsConfigManager.this.mConfigurationManager.getStringList(AmsConfigManager.AMS_CONFIG_FILE, AmsConfigManager.BGSTART_ALLOWED_SERVICE);
                        AmsConfigManager.this.updateBgstartAllowedServiceList();
                    }
                });
            }
        };
        this.mForceStopAppObserver = new ConfigurationObserver() { // from class: com.android.server.am.AmsConfigManager.31
            public void onConfigChange(String file, String name) {
                if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(AmsConfigManager.TAG, "onConfigChange file:" + file + ",name =" + name);
                }
                if (AmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.e(AmsConfigManager.TAG, "mConfigurationManager is null");
                } else {
                    UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.31.1
                        @Override // java.lang.Runnable
                        public void run() {
                            AmsConfigManager.this.mForceStopAppStringList = AmsConfigManager.this.mConfigurationManager.getStringList(AmsConfigManager.AMS_CONFIG_FILE, AmsConfigManager.FORCE_STOP_APP);
                            AmsConfigManager.this.updateForceStopAppList();
                        }
                    });
                }
            }
        };
        this.mAnrMonitorPackageObserver = new ConfigurationObserver() { // from class: com.android.server.am.AmsConfigManager.32
            public void onConfigChange(String file, String name) {
                if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(AmsConfigManager.TAG, "onConfigChange file:" + file + ",name=" + name);
                }
                if (AmsConfigManager.this.mConfigurationManager == null) {
                    if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                        VSlog.e(AmsConfigManager.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.32.1
                    @Override // java.lang.Runnable
                    public void run() {
                        AmsConfigManager.this.mAnrMonitorPackageStringList = AmsConfigManager.this.mConfigurationManager.getStringList(AmsConfigManager.AMS_CONFIG_FILE, AmsConfigManager.ANR_MONITOR_PACKAGE);
                        AmsConfigManager.this.mAnrMonitorPackageDisabledStringList = AmsConfigManager.this.mConfigurationManager.getStringList(AmsConfigManager.AMS_CONFIG_FILE, AmsConfigManager.ANR_MONITOR_DISABLED_PACKAGE);
                        AmsConfigManager.this.updateAnrMonitorPackageList();
                    }
                });
            }
        };
        this.mActivityControlObserver = new ConfigurationObserver() { // from class: com.android.server.am.AmsConfigManager.33
            public void onConfigChange(String file, String name) {
                if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(AmsConfigManager.TAG, "onConfigChange file:" + file + ",name=" + name);
                }
                if (AmsConfigManager.this.mConfigurationManager == null) {
                    if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                        VSlog.i(AmsConfigManager.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.33.1
                    @Override // java.lang.Runnable
                    public void run() {
                        AmsConfigManager.this.mActivityControlList = AmsConfigManager.this.mConfigurationManager.getContentValuesList(AmsConfigManager.AMS_FEATURE_FILE, AmsConfigManager.ACTIVITY_NUM_CONTROL);
                        AmsConfigManager.this.updateActivityControlConfig();
                    }
                });
            }
        };
        this.mBinderControlObserver = new ConfigurationObserver() { // from class: com.android.server.am.AmsConfigManager.34
            public void onConfigChange(String file, String name) {
                if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(AmsConfigManager.TAG, "onConfigChange file:" + file + ",name=" + name);
                }
                if (AmsConfigManager.this.mConfigurationManager == null) {
                    if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                        VSlog.i(AmsConfigManager.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.34.1
                    @Override // java.lang.Runnable
                    public void run() {
                        AmsConfigManager.this.mBinderControlList = AmsConfigManager.this.mConfigurationManager.getContentValuesList(AmsConfigManager.AMS_FEATURE_FILE, AmsConfigManager.BINDER_STATS);
                        AmsConfigManager.this.updateBinderControlConfig();
                    }
                });
            }
        };
        this.mSplashOptObserver = new ConfigurationObserver() { // from class: com.android.server.am.AmsConfigManager.35
            public void onConfigChange(String file, String name) {
                VSlog.i(AmsConfigManager.TAG, "onConfigChange file:" + file + ",name=" + name);
                if (AmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.i(AmsConfigManager.TAG, "mConfigurationManager is null");
                } else {
                    UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.35.1
                        @Override // java.lang.Runnable
                        public void run() {
                            AmsConfigManager.this.mSplashOptComponentStringList = AmsConfigManager.this.mConfigurationManager.getStringList(AmsConfigManager.AMS_CONFIG_FILE, AmsConfigManager.VIVO_SPLASH_OPT_LIST);
                            AmsConfigManager.this.updateVivoSplashOptComponentList();
                        }
                    });
                }
            }
        };
        this.mStartingSurfaceObserver = new ConfigurationObserver() { // from class: com.android.server.am.AmsConfigManager.36
            public void onConfigChange(String file, String name) {
                VSlog.i(AmsConfigManager.TAG, "onConfigChange file:" + file + ",name=" + name);
                if (AmsConfigManager.this.mConfigurationManager == null) {
                    VSlog.i(AmsConfigManager.TAG, "mConfigurationManager is null");
                } else {
                    UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.36.1
                        @Override // java.lang.Runnable
                        public void run() {
                            AmsConfigManager.this.mStartingSurfaceBlackAppComponentList = AmsConfigManager.this.mConfigurationManager.getStringList(AmsConfigManager.AMS_CONFIG_FILE, AmsConfigManager.STARTING_SURFACE_BLACK_APP_LIST);
                            AmsConfigManager.this.updateStartingSurfaceBlackList();
                        }
                    });
                }
            }
        };
        this.mNotiTrampolineWhiteObserver = new ConfigurationObserver() { // from class: com.android.server.am.AmsConfigManager.37
            public void onConfigChange(String file, String name) {
                if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(AmsConfigManager.TAG, "onConfigChange file:" + file + ",name=" + name);
                }
                if (AmsConfigManager.this.mConfigurationManager == null) {
                    if (AmsConfigManager.this.IS_LOG_CTRL_OPEN) {
                        VSlog.i(AmsConfigManager.TAG, "mConfigurationManager is null");
                        return;
                    }
                    return;
                }
                UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.37.1
                    @Override // java.lang.Runnable
                    public void run() {
                        AmsConfigManager.this.mNotiTrampolineWhiteStringList = AmsConfigManager.this.mConfigurationManager.getStringList(AmsConfigManager.AMS_CONFIG_FILE, AmsConfigManager.NOTIFICATION_TRAMPOLINE_WHITELIST);
                        AmsConfigManager.this.updateNotiTrampolineWhiteList();
                    }
                });
            }
        };
        this.mAvoidUserLeavingComponentList = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.38
            {
                add("com.android.settings/com.vivo.settings.secret.PasswordActivity");
                add("com.android.settings/com.vivo.settings.notification.focus.VivoFocusModeMeditationSettingsActivity");
                add("com.vivo.fliplauncher/.FlipToContinue");
                add(FingerprintIconWindow.STR_APP_ENCRYPTION_MULTI);
            }
        };
        this.mEnableLifeCycleMonitor = true;
        this.mLifeCycleMonitorBacklist = new ArrayList<String>() { // from class: com.android.server.am.AmsConfigManager.39
        };
        this.mVivoFrameworkFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
        UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.AmsConfigManager.22
            @Override // java.lang.Runnable
            public void run() {
                AmsConfigManager.this.init();
                AmsConfigManager.this.update();
            }
        });
    }

    public static synchronized AmsConfigManager getInstance() {
        if (sInstance == null) {
            sInstance = new AmsConfigManager();
        }
        return sInstance;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void init() {
        if (this.mVivoFrameworkFactory != null) {
            this.mConfigurationManager = this.mVivoFrameworkFactory.getConfigurationManager();
        }
        if (this.mConfigurationManager != null) {
            this.mBgstartAllowedServiceStringList = this.mConfigurationManager.getStringList(AMS_CONFIG_FILE, BGSTART_ALLOWED_SERVICE);
            this.mForceStopAppStringList = this.mConfigurationManager.getStringList(AMS_CONFIG_FILE, FORCE_STOP_APP);
            this.mAnrMonitorPackageStringList = this.mConfigurationManager.getStringList(AMS_CONFIG_FILE, ANR_MONITOR_PACKAGE);
            this.mAnrMonitorPackageDisabledStringList = this.mConfigurationManager.getStringList(AMS_CONFIG_FILE, ANR_MONITOR_DISABLED_PACKAGE);
            this.mBgstartAllowedActivityStringList = this.mConfigurationManager.getStringList(AMS_CONFIG_FILE, BGSTART_ALLOWED_ACTIVITY);
            this.mVivoProtectedBroadcastBlackStringList = this.mConfigurationManager.getStringList(AMS_CONFIG_FILE, VIVO_UNPROTECTED_BROADCAST);
            this.mVivoProtectedBroadcastBlackDlStringList = this.mConfigurationManager.getStringList(AMS_CONFIG_FILE, VIVO_UNPROTECTED_BROADCAST_DL);
            this.mVivoProtectedBroadcastWhiteStringList = this.mConfigurationManager.getStringList(AMS_CONFIG_FILE, VIVO_PROTECTED_BROADCAST);
            this.mCngcoreBlackStringList = this.mConfigurationManager.getStringList(AMS_CONFIG_FILE, CNGCORE_BLACK);
            this.mConfigurationManager.registerObserver(this.mCngcoreBlackStringList, this.mCngcoreBlackAppObserver);
            this.mSplashOptComponentStringList = this.mConfigurationManager.getStringList(AMS_CONFIG_FILE, VIVO_SPLASH_OPT_LIST);
            this.mStartingSurfaceBlackAppComponentList = this.mConfigurationManager.getStringList(AMS_CONFIG_FILE, STARTING_SURFACE_BLACK_APP_LIST);
            this.mConfigurationManager.registerObserver(this.mStartingSurfaceBlackAppComponentList, this.mStartingSurfaceObserver);
            this.mNotiTrampolineWhiteStringList = this.mConfigurationManager.getStringList(AMS_CONFIG_FILE, NOTIFICATION_TRAMPOLINE_WHITELIST);
            this.mConfigurationManager.registerObserver(this.mNotiTrampolineWhiteStringList, this.mNotiTrampolineWhiteObserver);
            VSlog.i(TAG, "init mBgstartAllowedServiceStringList:" + this.mBgstartAllowedServiceStringList + ",mForceStopAppStringList = " + this.mForceStopAppStringList + ", mAnrMonitorPackageStringList=" + this.mAnrMonitorPackageStringList + ", mAnrMonitorPackageDisabledStringList=" + this.mAnrMonitorPackageDisabledStringList + ", mBgstartAllowedActivityStringList=" + this.mBgstartAllowedActivityStringList + ", mVivoProtectedBroadcastBlackStringList=" + this.mVivoProtectedBroadcastBlackStringList + ", mVivoProtectedBroadcastBlackDlStringList=" + this.mVivoProtectedBroadcastBlackDlStringList + ", mVivoProtectedBroadcastWhiteStringList=" + this.mVivoProtectedBroadcastWhiteStringList + ", mSplashOptComponentStringList=" + this.mSplashOptComponentStringList + ", mCngcoreBlackStringList=" + this.mCngcoreBlackStringList + ", mAppFreeformWhiteValueList=" + this.mAppFreeformWhiteValueList + ", mAppFreeformDataValueList=" + this.mAppFreeformDataValueList + ", mStartingSurfaceBlackAppComponentList=" + this.mStartingSurfaceBlackAppComponentList + ", mNotiTrampolineWhiteStringList=" + this.mNotiTrampolineWhiteStringList);
            this.mConfigurationManager.registerObserver(this.mBgstartAllowedServiceStringList, this.mBgstartAllowedServiceObserver);
            this.mConfigurationManager.registerObserver(this.mForceStopAppStringList, this.mForceStopAppObserver);
            this.mConfigurationManager.registerObserver(this.mAnrMonitorPackageStringList, this.mAnrMonitorPackageObserver);
            this.mConfigurationManager.registerObserver(this.mAnrMonitorPackageDisabledStringList, this.mAnrMonitorPackageObserver);
            this.mConfigurationManager.registerObserver(this.mBgstartAllowedActivityStringList, this.mBgstartAllowedActivityObserver);
            this.mConfigurationManager.registerObserver(this.mVivoProtectedBroadcastBlackStringList, this.mVivoProtectedBroadcastBlackObserver);
            this.mConfigurationManager.registerObserver(this.mVivoProtectedBroadcastBlackDlStringList, this.mVivoProtectedBroadcastBlackDlObserver);
            this.mConfigurationManager.registerObserver(this.mVivoProtectedBroadcastWhiteStringList, this.mVivoProtectedBroadcastWhiteObserver);
            this.mActivityControlList = this.mConfigurationManager.getContentValuesList(AMS_FEATURE_FILE, ACTIVITY_NUM_CONTROL);
            this.mConfigurationManager.registerObserver(this.mActivityControlList, this.mActivityControlObserver);
            this.mConfigurationManager.registerObserver(this.mSplashOptComponentStringList, this.mSplashOptObserver);
            this.mBinderControlList = this.mConfigurationManager.getContentValuesList(AMS_FEATURE_FILE, BINDER_STATS);
            this.mConfigurationManager.registerObserver(this.mBinderControlList, this.mBinderControlObserver);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void update() {
        updateBgstartAllowedServiceList();
        updateForceStopAppList();
        updateAnrMonitorPackageList();
        updateActivityControlConfig();
        updateBgstartAllowedActivityList();
        updateVivoProtectedBroadcastBlackList();
        updateVivoProtectedBroadcastBlackDlList();
        updateVivoProtectedBroadcastWhiteList();
        updateCngcoreBlackAppList();
        updateBinderControlConfig();
        updateAppFreeformWhiteMap();
        updateAppFreeformDataMap();
        updateStartingSurfaceBlackList();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateCngcoreBlackAppList() {
        try {
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateForceStopAppList.. mCngcoreBlackStringList=" + this.mCngcoreBlackStringList);
            }
            if (this.mCngcoreBlackStringList != null) {
                VSlog.i(TAG, "mCngcoreBlackStringList size=" + this.mCngcoreBlackStringList.getValues().size());
                this.mCngcoreBlackAppList = this.mCngcoreBlackStringList.getValues().size() > 0 ? this.mCngcoreBlackStringList.getValues() : this.mCngcoreBlackAppList;
            }
            for (String cngcoreBlackApp : this.mCngcoreBlackAppList) {
                if (this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(TAG, "cngcoreBlackApp = " + cngcoreBlackApp);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public List<String> getCngcoreBlackAppList() {
        return this.mCngcoreBlackAppList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAppFreeformWhiteMap() {
        try {
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateAppFreeformWhiteList.. mAppFreeformWhiteList=" + this.mAppFreeformWhiteValueList);
            }
            if (!this.mAppFreeformWhiteValueList.isEmpty()) {
                synchronized (this.mAppFreeformWhiteMap) {
                    this.mAppFreeformWhiteMap.clear();
                    for (String key : this.mAppFreeformWhiteValueList.getValues().keySet()) {
                        this.mAppFreeformWhiteMap.put(key, this.mAppFreeformWhiteValueList.getValue(key));
                    }
                }
            }
            VSlog.i(TAG, "mAppFreeformWhiteMap size=" + this.mAppFreeformWhiteMap.size());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAppFreeformDataMap() {
        try {
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateAppFreeformTypeWhiteMap.. mAppFreeformTypeWhiteList=" + this.mAppFreeformDataValueList);
            }
            if (!this.mAppFreeformDataValueList.isEmpty()) {
                synchronized (this.mAppFreeformDataMap) {
                    this.mAppFreeformDataMap.clear();
                    for (String key : this.mAppFreeformDataValueList.getValues().keySet()) {
                        this.mAppFreeformDataMap.put(key, this.mAppFreeformDataValueList.getValue(key));
                    }
                }
            }
            VSlog.i(TAG, "mAppFreeformDataMap size=" + this.mAppFreeformDataMap.size());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVivoProtectedBroadcastBlackList() {
        try {
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateVivoProtectedBroadcastBlackList.. mVivoProtectedBroadcastBlackStringList=" + this.mVivoProtectedBroadcastBlackStringList);
            }
            if (this.mVivoProtectedBroadcastBlackStringList != null) {
                VSlog.i(TAG, "mVivoProtectedBroadcastBlackStringList size=" + this.mVivoProtectedBroadcastBlackStringList.getValues().size());
                this.mVivoProtectedBroadcastBlackList = this.mVivoProtectedBroadcastBlackStringList.getValues().size() > 0 ? this.mVivoProtectedBroadcastBlackStringList.getValues() : this.mVivoProtectedBroadcastBlackList;
            }
            for (String unProtectedBroadcast : this.mVivoProtectedBroadcastBlackList) {
                if (this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(TAG, "unProtectedBroadcast = " + unProtectedBroadcast);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVivoProtectedBroadcastBlackDlList() {
        try {
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateVivoProtectedBroadcastBlackList.. mVivoProtectedBroadcastBlackDlStringList=" + this.mVivoProtectedBroadcastBlackDlStringList);
            }
            if (this.mVivoProtectedBroadcastBlackDlStringList != null) {
                VSlog.i(TAG, "mVivoProtectedBroadcastBlackDlStringList size=" + this.mVivoProtectedBroadcastBlackDlStringList.getValues().size());
                this.mVivoProtectedBroadcastBlackDlList = this.mVivoProtectedBroadcastBlackDlStringList.getValues().size() > 0 ? this.mVivoProtectedBroadcastBlackDlStringList.getValues() : this.mVivoProtectedBroadcastBlackDlList;
            }
            for (String unProtectedBroadcast : this.mVivoProtectedBroadcastBlackDlList) {
                if (this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(TAG, "unProtectedBroadcast = " + unProtectedBroadcast);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVivoProtectedBroadcastWhiteList() {
        try {
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateVivoProtectedBroadcastWhiteList.. mVivoProtectedBroadcastWhiteStringList=" + this.mVivoProtectedBroadcastWhiteStringList);
            }
            if (this.mVivoProtectedBroadcastWhiteStringList != null) {
                VSlog.i(TAG, "mVivoProtectedBroadcastWhiteStringList size=" + this.mVivoProtectedBroadcastWhiteStringList.getValues().size());
                this.mVivoProtectedBroadcastWhiteList = this.mVivoProtectedBroadcastWhiteStringList.getValues().size() > 0 ? this.mVivoProtectedBroadcastWhiteStringList.getValues() : this.mVivoProtectedBroadcastWhiteList;
            }
            for (String protectedBroadcast : this.mVivoProtectedBroadcastWhiteList) {
                if (this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(TAG, "protectedBroadcast = " + protectedBroadcast);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateBgstartAllowedActivityList() {
        try {
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateBgstartAllowedActivityList.. mBgstartAllowedActivityStringList=" + this.mBgstartAllowedActivityStringList);
            }
            if (this.mBgstartAllowedActivityStringList != null) {
                VSlog.i(TAG, "mBgstartAllowedServiceStringList size=" + this.mBgstartAllowedActivityStringList.getValues().size());
                this.mBgstartAllowedActivityList = this.mBgstartAllowedActivityStringList.getValues().size() > 0 ? this.mBgstartAllowedActivityStringList.getValues() : this.mBgstartAllowedActivityList;
            }
            for (String bgStartAllowedActivity : this.mBgstartAllowedActivityList) {
                if (this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(TAG, "bgStartAllowedActivity = " + bgStartAllowedActivity);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateBgstartAllowedServiceList() {
        try {
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateBgstartAllowedServiceList.. mBgstartAllowedServiceStringList=" + this.mBgstartAllowedServiceStringList);
            }
            if (this.mBgstartAllowedServiceStringList != null) {
                VSlog.i(TAG, "mBgstartAllowedServiceStringList size=" + this.mBgstartAllowedServiceStringList.getValues().size());
                this.mBgstartAllowedServiceList = this.mBgstartAllowedServiceStringList.getValues().size() > 0 ? this.mBgstartAllowedServiceStringList.getValues() : this.mBgstartAllowedServiceList;
            }
            for (String bgStartAllowedService : this.mBgstartAllowedServiceList) {
                if (this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(TAG, "bgStartAllowedService = " + bgStartAllowedService);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateForceStopAppList() {
        try {
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateForceStopAppList.. mForceStopAppStringList=" + this.mForceStopAppStringList);
            }
            if (this.mForceStopAppStringList != null) {
                VSlog.i(TAG, "mForceStopAppStringList size=" + this.mForceStopAppStringList.getValues().size());
                this.mForceStopAppList = this.mForceStopAppStringList.getValues().size() > 0 ? this.mForceStopAppStringList.getValues() : this.mForceStopAppList;
            }
            for (String forceStopApp : this.mForceStopAppList) {
                if (this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(TAG, "forceStopApp = " + forceStopApp);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAnrMonitorPackageList() {
        try {
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateAnrMonitorPackageList.. mAnrMonitorPackageStringList=" + this.mAnrMonitorPackageStringList);
            }
            if (this.mAnrMonitorPackageStringList != null) {
                VSlog.i(TAG, "mAnrMonitorPackageStringList size=" + this.mAnrMonitorPackageStringList.getValues().size());
                List<String> mAnrMonitorPackageTempList = this.mAnrMonitorPackageStringList.getValues();
                mAnrMonitorPackageTempList.removeAll(this.mAnrMonitorPackageList);
                this.mAnrMonitorPackageList.addAll(mAnrMonitorPackageTempList);
            }
            if (this.mAnrMonitorPackageDisabledStringList != null) {
                VSlog.i(TAG, "mAnrMonitorPackageDisabledStringList size=" + this.mAnrMonitorPackageDisabledStringList.getValues().size());
                List<String> mAnrMonitorPackageTempList2 = this.mAnrMonitorPackageDisabledStringList.getValues();
                mAnrMonitorPackageTempList2.removeAll(this.mAnrMonitorDisabledPackages);
                this.mAnrMonitorDisabledPackages.addAll(mAnrMonitorPackageTempList2);
                this.mANRMonitorFeatureDisabled = mAnrMonitorPackageTempList2.contains("DISABLED_ALL");
            }
            if (this.IS_LOG_CTRL_OPEN) {
                for (String anrMonitorPackage : this.mAnrMonitorPackageList) {
                    VSlog.i(TAG, "anrMonitorPackage = " + anrMonitorPackage);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateBinderControlConfig() {
        try {
            if (this.mBinderControlList != null) {
                VSlog.i(TAG, "updateBinderControlList...");
                this.mEnableBinderStats = this.mBinderControlList.getValue(ENABLE_BINDER_STAT) != null ? Boolean.parseBoolean(this.mBinderControlList.getValue(ENABLE_BINDER_STAT)) : true;
                this.mSampleNumber = this.mBinderControlList.getValue(SAMPLING_NUMBER) != null ? Integer.parseInt(this.mBinderControlList.getValue(SAMPLING_NUMBER)) : 10;
                this.mReportTime = (this.mBinderControlList.getValue(REPORT_TIME) != null ? Integer.parseInt(this.mBinderControlList.getValue(REPORT_TIME)) : 1440) * FrozenUtils.ONE_MIN;
                this.mReportNumber = this.mBinderControlList.getValue(REPORT_NUMBER) != null ? Integer.parseInt(this.mBinderControlList.getValue(REPORT_NUMBER)) : 1000;
                this.mEnableBinderStatDelay = (this.mBinderControlList.getValue(ENABLE_BINDER_STAT_DELAY) != null ? Integer.parseInt(this.mBinderControlList.getValue(ENABLE_BINDER_STAT_DELAY)) : 1) * FrozenUtils.ONE_MIN;
            }
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateBinderControlList finished. mEnableBinderStats:" + this.mEnableBinderStats + "  mSampleNumber:" + this.mSampleNumber + "  mReportTime:" + this.mReportTime + "  mReportNumber:" + this.mReportNumber);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean isEnableBinderStats() {
        return this.mEnableBinderStats && this.mEnableBinderSampleStats;
    }

    public void disableBinderSampleStats() {
        VSlog.d(TAG, "disableBinderSampleStats");
        this.mEnableBinderSampleStats = false;
    }

    public void enableBinderSampleStats() {
        VSlog.d(TAG, "enableBinderSampleStats");
        this.mEnableBinderSampleStats = true;
    }

    public int getBinderSampleNumber() {
        return this.mSampleNumber;
    }

    public int getSampleTime() {
        return this.mReportTime;
    }

    public int getSampleNumber() {
        return this.mReportNumber;
    }

    public int getEnableBinderStatDelay() {
        return this.mEnableBinderStatDelay;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateActivityControlConfig() {
        try {
            if (this.mActivityControlList != null) {
                VSlog.i(TAG, "updateActivityControlConfig...");
                this.mIs_Incontrol = this.mActivityControlList.getValue(IS_INCONTROL) != null ? Boolean.parseBoolean(this.mActivityControlList.getValue(IS_INCONTROL)) : true;
                this.mMaxActivitiesInTask = this.mActivityControlList.getValue(MAXACTIVITIES) != null ? Integer.parseInt(this.mActivityControlList.getValue(MAXACTIVITIES)) : 60;
                this.mMaxSameActivitiesInTask = this.mActivityControlList.getValue(MAXSAMEACTIVITIES) != null ? Integer.parseInt(this.mActivityControlList.getValue(MAXSAMEACTIVITIES)) : 20;
                this.mVivoBgstartAllowed = this.mActivityControlList.getValue(VIVO_BGSTART) != null ? Boolean.parseBoolean(this.mActivityControlList.getValue(VIVO_BGSTART)) : false;
                this.mActivityOpt = this.mActivityControlList.getValue(ACTIVITYOPT) != null ? Boolean.parseBoolean(this.mActivityControlList.getValue(ACTIVITYOPT)) : true;
                this.mServiceOpt = this.mActivityControlList.getValue(SERVICEOPT) != null ? Boolean.parseBoolean(this.mActivityControlList.getValue(SERVICEOPT)) : true;
                this.mBroadcastOpt = this.mActivityControlList.getValue(BROADCASTOPT) != null ? Boolean.parseBoolean(this.mActivityControlList.getValue(BROADCASTOPT)) : true;
                this.mProviderOpt = this.mActivityControlList.getValue(PROVIDEROPT) != null ? Boolean.parseBoolean(this.mActivityControlList.getValue(PROVIDEROPT)) : true;
                this.mProcessOpt = this.mActivityControlList.getValue(PROCESSOPT) != null ? Boolean.parseBoolean(this.mActivityControlList.getValue(PROCESSOPT)) : true;
                this.mSizeCompatModeOpt = this.mActivityControlList.getValue(SIZECOMPATMODEOPT) != null ? Boolean.parseBoolean(this.mActivityControlList.getValue(SIZECOMPATMODEOPT)) : true;
                this.mForceStopOpt = this.mActivityControlList.getValue(FORCESTOPOPT) != null ? Boolean.parseBoolean(this.mActivityControlList.getValue(FORCESTOPOPT)) : true;
                this.mSplashOpt = this.mActivityControlList.getValue(SPLASHOPT) != null ? Boolean.parseBoolean(this.mActivityControlList.getValue(SPLASHOPT)) : true;
            }
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateActivityControlConfig finished. mIs_Incontrol:" + this.mIs_Incontrol + "  mMaxActivitiesInTask:" + this.mMaxActivitiesInTask + "  mMaxSameActivitiesInTask:" + this.mMaxSameActivitiesInTask + "  mVivoBgstartAllowed:" + this.mVivoBgstartAllowed + "  mActivityOpt:" + this.mActivityOpt + "  mServiceOpt:" + this.mServiceOpt + "  mBroadcastOpt:" + this.mBroadcastOpt + "  mProviderOpt:" + this.mProviderOpt + "  mProcessOpt:" + this.mProcessOpt + "  mSizeCompatModeOpt:" + this.mSizeCompatModeOpt + "  mSplashOpt:" + this.mSplashOpt + "  mForceStopOpt:" + this.mForceStopOpt);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVivoSplashOptComponentList() {
        try {
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateVivoSplashOptComponentList.. mSplashOptComponentStringList=" + this.mSplashOptComponentStringList);
            }
            if (this.mSplashOptComponentStringList != null) {
                VSlog.i(TAG, "updateVivoSplashOptComponentList size=" + this.mSplashOptComponentStringList.getValues().size());
                this.mSplashOptComponentList = this.mSplashOptComponentStringList.getValues().size() > 0 ? this.mSplashOptComponentStringList.getValues() : this.mSplashOptComponentList;
            }
            for (String splashOptComponent : this.mSplashOptComponentList) {
                if (this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(TAG, "splashOptComponent = " + splashOptComponent);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateStartingSurfaceBlackList() {
        List<String> startingSurfaceBlackList;
        try {
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "updateStartingSurfaceBlackList.. " + this.mStartingSurfaceBlackAppComponentList);
            }
            synchronized (this.mStartingSurfaceBlackAppList) {
                if (this.mStartingSurfaceBlackAppComponentList != null && (startingSurfaceBlackList = this.mStartingSurfaceBlackAppComponentList.getValues()) != null && startingSurfaceBlackList.size() > 0) {
                    for (String disllowedComponent : startingSurfaceBlackList) {
                        if (!this.mStartingSurfaceBlackAppList.contains(disllowedComponent)) {
                            this.mStartingSurfaceBlackAppList.add(disllowedComponent);
                        }
                    }
                }
                if (this.IS_LOG_CTRL_OPEN) {
                    Iterator<String> it = this.mStartingSurfaceBlackAppList.iterator();
                    while (it.hasNext()) {
                        VSlog.i(TAG, "starting surface disllowedComponent = " + it.next());
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean isBgStartAllowed(String pkgName) {
        return this.BGSTART_ALLOWED_APP.contains(pkgName) || this.mBgstartAllowedServiceList.contains(pkgName);
    }

    public List<String> getForceStopAppList() {
        return this.mForceStopAppList;
    }

    public List<String> getAnrMonitorPackageList() {
        return this.mAnrMonitorPackageList;
    }

    public boolean isANRMonitorDisabled() {
        return this.mANRMonitorFeatureDisabled;
    }

    public List<String> getAnrMonitorDisabledPackages() {
        return this.mAnrMonitorDisabledPackages;
    }

    public boolean isVivoProtectedBroadcast(String actionName) {
        if (actionName != null) {
            for (String act : this.VIVO_PROTECTED_BROADCAST_BL) {
                if (actionName.equals(act)) {
                    return false;
                }
            }
            for (String act2 : this.mVivoProtectedBroadcastBlackList) {
                if (actionName.equals(act2)) {
                    return false;
                }
            }
            for (String act3 : this.VIVO_PROTECTED_BROADCAST_WL) {
                if (actionName.startsWith(act3)) {
                    return true;
                }
            }
            for (String act4 : this.mVivoProtectedBroadcastWhiteList) {
                if (actionName.startsWith(act4)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean isVivoProtectedBroadcastNotDeliver(String actionName) {
        if (actionName == null || actionName.startsWith("com.bbk.appstore.action.START_INSTALL")) {
            return false;
        }
        for (String act : this.VIVO_PROTECTED_BROADCAST_BL_DL) {
            if (actionName.equals(act)) {
                return false;
            }
        }
        for (String act2 : this.mVivoProtectedBroadcastBlackDlList) {
            if (actionName.equals(act2)) {
                return false;
            }
        }
        for (String act3 : this.VIVO_PROTECTED_BROADCAST_WL) {
            if (actionName.startsWith(act3)) {
                return true;
            }
        }
        for (String act4 : this.mVivoProtectedBroadcastWhiteList) {
            if (actionName.startsWith(act4)) {
                return true;
            }
        }
        return false;
    }

    public List<String> getAnrDumpTraceDisallowedProcesses() {
        return this.mAnrDumpTraceDisallowedProcesses;
    }

    public List<String> getAnrDumpTracePersistentProcesses() {
        return this.mAnrDumpTracePersistentProcesses;
    }

    public String[] getAnrDumpTraceNativeProcesses() {
        return this.mAnrDumpTraceNativeProcesses;
    }

    public boolean isInActivityNumControl() {
        return this.mIs_Incontrol;
    }

    public int getMaxActiviesInTask() {
        return this.mMaxActivitiesInTask;
    }

    public int getMaxSameActivitiesInTask() {
        return this.mMaxSameActivitiesInTask;
    }

    public boolean isActivityBgstartAllowed() {
        return this.mVivoBgstartAllowed;
    }

    public List<String> getBgStartAllowedActivityList() {
        return this.mBgstartAllowedActivityList;
    }

    public boolean isActivityOptEnabled() {
        return this.mActivityOpt;
    }

    public boolean isServiceOptEnabled() {
        return this.mServiceOpt;
    }

    public boolean isBroadcastOptEnabled() {
        return this.mBroadcastOpt;
    }

    public boolean isProviderOptEnabled() {
        return this.mProviderOpt;
    }

    public boolean isProcessOptEnabled() {
        return this.mProcessOpt;
    }

    public boolean isSizeCompatModeOptEnabled() {
        return this.mSizeCompatModeOpt;
    }

    public boolean isForceStopOptEnabled() {
        return this.mForceStopOpt;
    }

    public List<String> getSplashOptComponentList() {
        return this.mSplashOptComponentList;
    }

    public boolean isSplashOptEnabled() {
        return this.mSplashOpt;
    }

    public List<String> getStartingSurfaceBlackComponentList() {
        List<String> list;
        synchronized (this.mStartingSurfaceBlackAppList) {
            list = this.mStartingSurfaceBlackAppList;
        }
        return list;
    }

    public List<String> getNotiTrampolineWhiteList() {
        return this.mNotiTrampolineWhiteList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNotiTrampolineWhiteList() {
        try {
            VSlog.i(TAG, "updateStartingSurfaceBlackList.. mSplashOptComponentStringList=" + this.mNotiTrampolineWhiteStringList);
            if (this.mNotiTrampolineWhiteStringList != null) {
                VSlog.i(TAG, "updateStartingSurfaceBlackList size=" + this.mNotiTrampolineWhiteStringList.getValues().size());
                this.mNotiTrampolineWhiteList = this.mNotiTrampolineWhiteStringList.getValues().size() > 0 ? this.mNotiTrampolineWhiteStringList.getValues() : this.mNotiTrampolineWhiteList;
            }
            for (String notiTrampolineApp : this.mNotiTrampolineWhiteList) {
                if (this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(TAG, "notification trampoline white app = " + notiTrampolineApp);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void dumpConfigList(PrintWriter pw, String[] args, int opti) {
        if (args.length < 1 || args.length > 5) {
            if (pw != null) {
                pw.println("  Invalid argument!");
                return;
            }
            return;
        }
        if (args.length == 1) {
            pw.println("BgstartAllowedServiceList :");
            for (String bgStartAllowedService1 : this.BGSTART_ALLOWED_APP) {
                pw.println("  bgStartAllowedService: " + bgStartAllowedService1);
            }
            pw.println("  --------  ");
            for (String bgStartAllowedService : this.mBgstartAllowedServiceList) {
                pw.println("  bgStartAllowedService: " + bgStartAllowedService);
            }
            pw.println("ForceStopAppList :");
            for (String ForceStopApp : this.mForceStopAppList) {
                pw.println("  ForceStopApp: " + ForceStopApp);
            }
            pw.println("AnrMonitorPackageList :");
            for (String AnrMonitorPackage : this.mAnrMonitorPackageList) {
                pw.println("  AnrMonitorPackage: " + AnrMonitorPackage);
            }
            pw.println("BgstartAllowedActivityList :");
            for (String bgStartAllowedActivity : this.mBgstartAllowedActivityList) {
                pw.println("  bgStartAllowedActivity: " + bgStartAllowedActivity);
            }
            pw.println("VivoProtectedBroadcastBlackList :");
            for (String VivoProtectedBroadcast : this.mVivoProtectedBroadcastBlackList) {
                pw.println("  VivoProtectedBroadcastBacklist: " + VivoProtectedBroadcast);
            }
            pw.println("VivoProtectedBroadcastBlackDlList :");
            for (String VivoProtectedBroadcast2 : this.mVivoProtectedBroadcastBlackDlList) {
                pw.println("  VivoProtectedBroadcastBackDllist: " + VivoProtectedBroadcast2);
            }
            pw.println("VivoProtectedBroadcastList :");
            for (String VivoProtectedBroadcast3 : this.mVivoProtectedBroadcastWhiteList) {
                pw.println("  VivoProtectedBroadcast: " + VivoProtectedBroadcast3);
            }
            pw.println("mCngcoreBlackAppList :");
            for (String cngcoreBlackApp : this.mCngcoreBlackAppList) {
                pw.println("  cngcoreBlackApp: " + cngcoreBlackApp);
            }
            pw.println("mAppFreeformWhiteMap :");
            for (String key : this.mAppFreeformWhiteMap.keySet()) {
                pw.println("  appFreeformWhiteMap: (" + key + ", " + this.mAppFreeformWhiteMap.get(key) + ")");
            }
            pw.println("mAppFreeformDataMap :");
            for (String key2 : this.mAppFreeformDataMap.keySet()) {
                pw.println("  appFreeformTypeWhiteMap: (" + key2 + ", " + this.mAppFreeformDataMap.get(key2) + ")");
            }
            pw.println("ActivityNumControlConfig :");
            pw.println("  mIs_Incontrol: " + this.mIs_Incontrol);
            pw.println("  mMaxActivitiesInTask: " + this.mMaxActivitiesInTask);
            pw.println("  mMaxSameActivitiesInTask: " + this.mMaxSameActivitiesInTask);
            pw.println("  mVivoBgstartAllowed: " + this.mVivoBgstartAllowed);
            pw.println("  mActivityOpt: " + this.mActivityOpt);
            pw.println("  mServiceOpt: " + this.mServiceOpt);
            pw.println("  mBroadcastOpt: " + this.mBroadcastOpt);
            pw.println("  mProviderOpt: " + this.mProviderOpt);
            pw.println("  mProcessOpt: " + this.mProcessOpt);
            pw.println("  mSizeCompatModeOpt: " + this.mSizeCompatModeOpt);
            pw.println("  mForceStopOpt: " + this.mForceStopOpt);
            pw.println("  mSplashOpt: " + this.mSplashOpt);
            pw.println("mSplashOptComponentList :");
            for (String splashOptComponent : this.mSplashOptComponentList) {
                pw.println("  splashOptComponent: " + splashOptComponent);
            }
            pw.println("Binder Feature :");
            pw.println("  mEnableStats: " + isEnableBinderStats());
            pw.println("  mSampleNumber: " + this.mSampleNumber);
            pw.println("  mReportTime: " + this.mReportTime);
            pw.println("  mReportNumber: " + this.mReportNumber);
            pw.println("  mEnableBinderStatDelay: " + this.mEnableBinderStatDelay);
            pw.println("StartingSurface Disallowed List:");
            for (String startingSurfaceDisallowedComponent : this.mStartingSurfaceBlackAppList) {
                pw.println("  startingSurfaceDisallowedComponent: " + startingSurfaceDisallowedComponent);
            }
            return;
        }
        int opti2 = opti + 1;
        String type = args[opti];
        if ("noti".equals(type)) {
            pw.println("notiTrampolineWhiteList :");
            for (String notiTrampolineWhiteApp : this.mNotiTrampolineWhiteList) {
                pw.println("  notiTrampolineWhiteApp: " + notiTrampolineWhiteApp);
            }
            return;
        }
        if (VivoMultiLandsConstants.CLIENT_ENABLE.equals(type) || "disable".equals(type)) {
            if (args.length <= 2) {
                if (pw != null) {
                    pw.println("  Invalid argument!!");
                    return;
                }
                return;
            }
            boolean on = false;
            if ("disable".equals(type)) {
                on = false;
            } else if (VivoMultiLandsConstants.CLIENT_ENABLE.equals(type)) {
                on = true;
            }
            int i = opti2 + 1;
            String zone = args[opti2];
            if (VivoFirewall.TYPE_ACTIVITY.equals(zone)) {
                this.mActivityOpt = on;
                pw.print("mActivityOpt = ");
                pw.println(this.mActivityOpt);
            } else if ("service".equals(zone)) {
                this.mServiceOpt = on;
                pw.print("mServiceOpt = ");
                pw.println(this.mServiceOpt);
            } else if ("br".equals(zone)) {
                this.mBroadcastOpt = on;
                pw.print("mBroadcastOpt = ");
                pw.println(this.mBroadcastOpt);
            } else if (VivoFirewall.TYPE_PROVIDER.equals(zone)) {
                this.mProviderOpt = on;
                pw.print("mProviderOpt = ");
                pw.println(this.mProviderOpt);
            } else if ("process".equals(zone)) {
                this.mProcessOpt = on;
                pw.print("mProcessOpt = ");
                pw.println(this.mProcessOpt);
            } else if ("scm".equals(zone)) {
                this.mSizeCompatModeOpt = on;
                pw.print("mSizeCompatModeOpt = ");
                pw.println(this.mSizeCompatModeOpt);
            } else if ("fs".equals(zone)) {
                this.mForceStopOpt = on;
                pw.print("mForceStopOpt = ");
                pw.println(this.mForceStopOpt);
            } else if ("so".equals(zone)) {
                this.mSplashOpt = on;
                pw.print("mSplashOpt = ");
                pw.println(this.mSplashOpt);
            } else if ("binder".equals(zone)) {
                this.mEnableBinderStats = on;
                pw.print("isEnableBinderStats = ");
                pw.println(isEnableBinderStats());
            } else if (pw != null) {
                pw.println("  Invalid argument!");
            }
            return;
        }
        if ("set".equals(type)) {
            boolean error_arg = false;
            if (args.length < 5) {
                error_arg = true;
            } else {
                int opti3 = opti2 + 1;
                if (!"binder".equals(args[opti2])) {
                    error_arg = true;
                } else {
                    int opti4 = opti3 + 1;
                    String zone2 = args[opti3];
                    if ("sample_time".equals(zone2)) {
                        int i2 = opti4 + 1;
                        this.mEnableBinderStatDelay = Integer.valueOf(args[opti4]).intValue() * FrozenUtils.ONE_MIN;
                        pw.print("mEnableBinderStatDelay = ");
                        pw.print(this.mEnableBinderStatDelay);
                    } else if ("sample_number".equals(zone2)) {
                        int i3 = opti4 + 1;
                        this.mSampleNumber = Integer.valueOf(args[opti4]).intValue();
                        pw.print("mSampleNumber = ");
                        pw.print(this.mSampleNumber);
                    } else if (REPORT_TIME.equals(zone2)) {
                        int i4 = opti4 + 1;
                        this.mReportTime = Integer.valueOf(args[opti4]).intValue() * FrozenUtils.ONE_MIN;
                        pw.print("mReportTime = ");
                        pw.print(this.mReportTime);
                    } else if (REPORT_NUMBER.equals(zone2)) {
                        int i5 = opti4 + 1;
                        this.mReportNumber = Integer.valueOf(args[opti4]).intValue();
                        pw.print("mReportNumber = ");
                        pw.print(this.mReportNumber);
                    } else {
                        error_arg = true;
                    }
                }
            }
            if (error_arg && pw != null) {
                pw.println("  Invalid argument!!");
                pw.println("useage: adb shell dumpsys activity set binder:");
                pw.println("    [1] sample_number [int]");
                pw.println("    [2] sample_time [int]minutes");
                pw.println("    [3] report_number [int]");
                pw.println("    [4] report_time [int]minutes");
                return;
            }
            return;
        }
        if (pw != null) {
            pw.println("  Invalid argument!");
        }
    }

    public boolean isAvoidUserLeaving(String shortCompomentName) {
        if (this.mAvoidUserLeavingComponentList.contains(shortCompomentName)) {
            return true;
        }
        return false;
    }

    public boolean isEnableLifeCycleMonitor() {
        return this.mEnableLifeCycleMonitor;
    }

    public boolean isLifeCycleMonitorBacklist(String pkgName) {
        return this.mLifeCycleMonitorBacklist.contains(pkgName);
    }
}
