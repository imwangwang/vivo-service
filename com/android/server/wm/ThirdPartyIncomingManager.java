package com.android.server.wm;

import android.R;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ValueAnimator;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Outline;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.drawable.Drawable;
import android.hardware.display.DisplayManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.FileObserver;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.Vibrator;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.util.Xml;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.android.server.LocalServices;
import com.android.server.UiThread;
import com.android.server.UnifiedConfigThread;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.notification.NotificationManagerInternal;
import com.android.server.policy.VivoRatioControllerUtilsImpl;
import com.vivo.common.utils.VLog;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Timer;
import java.util.TimerTask;
import java.util.function.Predicate;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ThirdPartyIncomingManager {
    private static final String ACTION_UNIFIED_CONFIG_UPDATE = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_ThirdPartyIncomingPolicy";
    private static final String ATTR_HOLD_POLICY = "HOLD";
    private static final String ATTR_IGNORE_POLICY = "IGNORE";
    private static final String ATTR_ITEM_ACT = "act";
    private static final String ATTR_ITEM_CLS = "cls";
    private static final String ATTR_ITEM_PKG = "pkg";
    private static final String ATTR_ITEM_THIRD_PARTY_INCOMING_POLICY = "policy";
    private static final String ATTR_NOTICE_POLICY = "NOTICE";
    private static final String BACKUP_THIRD_PARTY_INCOMING_POLICY_FILE_PATH = "/data/bbkcore/third_party_incoming_policy.xml";
    private static final String DEFAULT_WINDOW_POLICY_FILE_PATH = "/system/etc/third_party_incoming_policy.xml";
    private static final String DEFAULT_WINDOW_POLICY_FILE_PATH_DOMESTIC = "/system/etc/third_party_incoming_policy_domestic.xml";
    private static final long DUPLICATE_INCOMING_TIME = 3000;
    private static final String EVENT_NOTIFICATION_ANSWER = "notification_answer";
    private static final String EVENT_NOTIFICATION_CLICK = "notification_click";
    private static final String EVENT_NOTIFICATION_EXPOSURE = "notification_expose";
    private static final String EVENT_NOTIFICATION_REJECT = "notification_reject";
    private static final String EVENT_NOTIFICATION_SLIDE = "notification_slide";
    private static final String FILEDIR = "/system/etc/";
    private static final long NOTIFICATION_MIN_GAP = 500;
    private static final int REMOVE_FLOAT_WINDOW = 2;
    private static final int SEND_BROADCASE_TOAPP = 5;
    private static final int SHOW_FLOAT_WINDOW = 1;
    private static final int START_PENIDNG_INTENT = 4;
    public static final String TAG = "ThirdPartyIncoming";
    private static final String TAG_ITEM = "item";
    private static final String TAG_ITEM_EX = "item_ex";
    private static final int UPDATE_FLOAT_WINDOW = 3;
    private static final String URI = "content://com.vivo.abe.unifiedconfig.provider/configs";
    private static final int WINDOW_CORNER = 17;
    private static final long mWaitForChange = 200;
    private Timer eventTimer;
    private TimerTask eventTimerTask;
    private FloatWindow floatWindow;
    private ActivityTaskManagerService mActivityTaskManagerService;
    private Context mContext;
    private DisplayManager mDisplayManager;
    private FileObserver mFileObserver;
    private ThirdPartyIncomingHandler mHandler;
    private Intent mIntent;
    private NotificationManagerInternal mInternal;
    private boolean mIsSupportSmallWindow;
    private long mLastShowWindowTime;
    private int mPendingStartUserId;
    private ThirdPartyIncomingObserver mThirdPartyIncomingObserver;
    private Timer timer;
    private TimerTask timerTask;
    private static ArrayList<ComponentName> sNoticeList = new ArrayList<>();
    private static ArrayList<String> sNoticeActList = new ArrayList<>();
    private static ArrayList<ComponentName> sIgnoreList = new ArrayList<>();
    private static ArrayList<ComponentName> sHoldList = new ArrayList<>();
    private static final String mProductName = SystemProperties.get(LcmProperty.VIVO_PRODUCT_MODEL_BBK, "unknown");
    private static final boolean IS_FLIP = "flip".equals(FtDeviceInfo.getDeviceType());
    private final boolean DBG = SystemProperties.getBoolean("persist.vivopolicy.debug", false);
    private final String WEIXIN = "com.tencent.mm";
    private final String QQ = "com.tencent.mobileqq";
    private final String LINE = "jp.naver.line.android";
    private final String WHATSAPP = "com.whatsapp";
    private final String MESSENGER = "com.facebook.orca";
    private HashMap<String, StatusBarNotification> mNotifications = new HashMap<>();
    private boolean isFold = "foldable".equals(FtDeviceInfo.getDeviceType());
    private Handler mIoHandler = UnifiedConfigThread.getHandler();
    private ArrayList<Intent> mPendingStartIntents = new ArrayList<>();
    private HashMap<String, String> mLastNotificationInfoMap = new HashMap<>();
    private HashMap<String, Integer> mNotificationEventDatas = new HashMap<>();
    private HashSet<String> mEventDatasApp = new HashSet<>();
    private boolean mIsOverseasProduct = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private boolean mIsHighTemperature = false;
    private String LITTLE_WINDOW_HIGH_TEMP_PROTECT = "pem_little_window_high_temp_protect";
    private boolean mIsInGame = false;
    private boolean mIsFullScreen = false;
    private boolean mIsInDriveGuide = false;
    private boolean mIsInDriveMode = false;
    private final BroadcastReceiver mIntentReceiver = new BroadcastReceiver() { // from class: com.android.server.wm.ThirdPartyIncomingManager.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if ("android.intent.action.CONFIGURATION_CHANGED".equals(action)) {
                ThirdPartyIncomingManager.this.updateFloatWindow();
            } else if (ThirdPartyIncomingManager.ACTION_UNIFIED_CONFIG_UPDATE.equals(action)) {
                ThirdPartyIncomingManager.this.postRetriveFile();
            }
        }
    };
    private Runnable retriveFileRunnable = new Runnable() { // from class: com.android.server.wm.ThirdPartyIncomingManager.2
        @Override // java.lang.Runnable
        public void run() {
            if (ThirdPartyIncomingManager.this.DBG) {
                VSlog.d(ThirdPartyIncomingManager.TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY:retriveFileRunnable!");
            }
            File serverFile = new File(ThirdPartyIncomingManager.BACKUP_THIRD_PARTY_INCOMING_POLICY_FILE_PATH);
            ThirdPartyIncomingManager.this.readXmlFileFromUnifiedConfig("ThirdPartyIncomingPolicy", "1", "1.0", "ThirdPartyIncomingPolicy", serverFile);
        }
    };
    private Runnable reObserverListRunnable = new Runnable() { // from class: com.android.server.wm.ThirdPartyIncomingManager.3
        @Override // java.lang.Runnable
        public void run() throws XmlPullParserException, IOException {
            if (ThirdPartyIncomingManager.this.DBG) {
                VSlog.d(ThirdPartyIncomingManager.TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY:reObserverListRunnable ");
            }
            ThirdPartyIncomingManager.this.readList(ThirdPartyIncomingManager.BACKUP_THIRD_PARTY_INCOMING_POLICY_FILE_PATH);
            ThirdPartyIncomingManager.this.observeFile();
        }
    };
    private final DisplayManager.DisplayListener mDisplayListener = new DisplayManager.DisplayListener() { // from class: com.android.server.wm.ThirdPartyIncomingManager.6
        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayChanged(int displayId) {
            if (displayId == 0) {
                ThirdPartyIncomingManager.this.updateFloatWindow();
            }
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayRemoved(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayAdded(int displayId) {
        }
    };
    private NotificationListenerService mNotificationListener = new NotificationListenerService() { // from class: com.android.server.wm.ThirdPartyIncomingManager.7
        @Override // android.service.notification.NotificationListenerService
        public void onNotificationPosted(StatusBarNotification sbn) {
            UserHandle user = sbn.getUser();
            boolean isSeparation = user.isSystem();
            String packageName = sbn.getPackageName();
            VLog.i(ThirdPartyIncomingManager.TAG, "onNotification1  add pkn=" + packageName + "------category =" + sbn.getNotification().category + "------isCancel -" + (sbn.getNotification().flags & 16) + "------key-" + sbn.getKey() + "---------isSeparation->" + isSeparation);
            if (ThirdPartyIncomingManager.this.isShouldHandleNoti(sbn) && ThirdPartyIncomingManager.this.floatWindow != null && "call".equals(sbn.getNotification().category)) {
                ThirdPartyIncomingManager.this.mNotifications.put(packageName, sbn);
                if (ThirdPartyIncomingManager.this.floatWindow.rootView != null && !TextUtils.isEmpty(ThirdPartyIncomingManager.this.floatWindow.appName) && ThirdPartyIncomingManager.this.floatWindow.appName.equals(packageName) && "call".equals(sbn.getNotification().category) && SystemClock.uptimeMillis() - ThirdPartyIncomingManager.this.mLastShowWindowTime > 500) {
                    ThirdPartyIncomingManager.this.mHandler.removeMessages(2);
                    ThirdPartyIncomingManager.this.mHandler.sendEmptyMessage(2);
                }
                if ("com.tencent.mobileqq".equals(packageName) && "call".equals(sbn.getNotification().category) && !ThirdPartyIncomingManager.this.isCallWhenVisible(packageName, ThirdPartyIncomingManager.this.mPendingStartUserId) && !TextUtils.isEmpty(sbn.getNotification().extras.getCharSequence("android.title", "")) && SystemClock.uptimeMillis() - ThirdPartyIncomingManager.this.mLastShowWindowTime > 500) {
                    ThirdPartyIncomingManager.this.addFloatWindow(ThirdPartyIncomingManager.this.mIntent);
                }
            }
        }

        @Override // android.service.notification.NotificationListenerService
        public void onNotificationRemoved(StatusBarNotification sbn) {
            if (ThirdPartyIncomingManager.this.isShouldHandleNoti(sbn) && ThirdPartyIncomingManager.this.floatWindow != null && !TextUtils.isEmpty(ThirdPartyIncomingManager.this.floatWindow.appName) && ThirdPartyIncomingManager.this.floatWindow.appName.equals(sbn.getPackageName()) && "call".equals(sbn.getNotification().category) && SystemClock.uptimeMillis() - ThirdPartyIncomingManager.this.mLastShowWindowTime > 500) {
                ThirdPartyIncomingManager.this.mHandler.removeMessages(2);
                ThirdPartyIncomingManager.this.mHandler.sendEmptyMessage(2);
            }
        }
    };
    private boolean mIsProductSupport = FtFeature.isFeatureSupport("vivo.software.tpincomingfloat");

    public enum SwipeDirection {
        NULL,
        X,
        Y
    }

    private final class ThirdPartyIncomingObserver extends ContentObserver {
        private final Uri isFullscreenUri;
        private final Uri isGameStateUri;
        private final Uri isInDriveGuideUri;
        private final Uri isInDriveModeUri;

        public ThirdPartyIncomingObserver() {
            super(ThirdPartyIncomingManager.this.mHandler);
            this.isGameStateUri = Settings.System.getUriFor("is_game_mode");
            this.isFullscreenUri = Settings.System.getUriFor("vivo_fullscreen_flag");
            this.isInDriveGuideUri = Settings.System.getUriFor("drive_mode_ringing_intercepted");
            this.isInDriveModeUri = Settings.System.getUriFor("drive_mode_enabled");
            ContentResolver resolver = ThirdPartyIncomingManager.this.mContext.getContentResolver();
            resolver.registerContentObserver(this.isGameStateUri, false, this, -1);
            resolver.registerContentObserver(this.isFullscreenUri, false, this, -1);
            resolver.registerContentObserver(this.isInDriveGuideUri, false, this, -1);
            resolver.registerContentObserver(this.isInDriveModeUri, false, this, -1);
            ThirdPartyIncomingManager.this.mIsInGame = "1".equals(Settings.System.getString(ThirdPartyIncomingManager.this.mContext.getContentResolver(), "is_game_mode"));
            ThirdPartyIncomingManager.this.mIsFullScreen = Settings.System.getInt(ThirdPartyIncomingManager.this.mContext.getContentResolver(), "vivo_fullscreen_flag", 0) == 1;
            ThirdPartyIncomingManager.this.mIsInDriveGuide = "1".equals(Settings.System.getString(ThirdPartyIncomingManager.this.mContext.getContentResolver(), "drive_mode_ringing_intercepted"));
            ThirdPartyIncomingManager.this.mIsInDriveMode = "1".equals(Settings.System.getString(ThirdPartyIncomingManager.this.mContext.getContentResolver(), "drive_mode_enabled"));
            ThirdPartyIncomingManager.this.mInternal = (NotificationManagerInternal) LocalServices.getService(NotificationManagerInternal.class);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri, int userId) {
            if (this.isGameStateUri.equals(uri)) {
                ThirdPartyIncomingManager.this.mIsInGame = "1".equals(Settings.System.getString(ThirdPartyIncomingManager.this.mContext.getContentResolver(), "is_game_mode"));
                return;
            }
            if (this.isFullscreenUri.equals(uri)) {
                ThirdPartyIncomingManager.this.mIsFullScreen = Settings.System.getInt(ThirdPartyIncomingManager.this.mContext.getContentResolver(), "vivo_fullscreen_flag", 0) == 1;
                ThirdPartyIncomingManager.this.updateFloatWindow();
            } else if (this.isInDriveGuideUri.equals(uri)) {
                ThirdPartyIncomingManager.this.mIsInDriveGuide = "1".equals(Settings.System.getString(ThirdPartyIncomingManager.this.mContext.getContentResolver(), "drive_mode_ringing_intercepted"));
            } else if (this.isInDriveModeUri.equals(uri)) {
                ThirdPartyIncomingManager.this.mIsInDriveMode = "1".equals(Settings.System.getString(ThirdPartyIncomingManager.this.mContext.getContentResolver(), "drive_mode_enabled"));
            }
        }
    }

    public ThirdPartyIncomingManager(ActivityTaskManagerService atms) {
        this.mIsSupportSmallWindow = false;
        this.mActivityTaskManagerService = atms;
        this.mContext = atms.mContext;
        this.mIsSupportSmallWindow = true;
        VSlog.d(TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY: support = " + this.mIsProductSupport);
    }

    private void init() throws XmlPullParserException, IOException {
        VSlog.d(TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY:init");
        sNoticeList.clear();
        sNoticeActList.clear();
        sIgnoreList.clear();
        sHoldList.clear();
        this.mNotifications.clear();
        boolean backupRes = readList(BACKUP_THIRD_PARTY_INCOMING_POLICY_FILE_PATH);
        if (!backupRes) {
            if (this.mIsOverseasProduct) {
                readList(DEFAULT_WINDOW_POLICY_FILE_PATH);
            } else {
                readList(DEFAULT_WINDOW_POLICY_FILE_PATH_DOMESTIC);
            }
        }
        if (this.DBG) {
            VSlog.d(TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY: backupRes=" + backupRes);
        }
        observeFile();
        Settings.System.putString(this.mContext.getContentResolver(), "vivo_accessibility_im", "1");
    }

    public void systemReady(Looper looper) throws XmlPullParserException, IOException {
        if (!this.mIsProductSupport) {
            return;
        }
        VSlog.d(TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY: systemReady");
        this.mHandler = new ThirdPartyIncomingHandler(looper);
        this.floatWindow = new FloatWindow();
        init();
        postRetriveFile();
        this.mThirdPartyIncomingObserver = new ThirdPartyIncomingObserver();
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.intent.action.CONFIGURATION_CHANGED");
        filter.addAction(ACTION_UNIFIED_CONFIG_UPDATE);
        this.mContext.registerReceiver(this.mIntentReceiver, filter, 2);
        if (this.isFold) {
            this.mDisplayManager = (DisplayManager) this.mContext.getSystemService(DisplayManager.class);
            this.mDisplayManager.registerDisplayListener(this.mDisplayListener, this.mHandler);
        }
        registerNotification();
        startEventTimer();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void postRetriveFile() {
        if (this.DBG) {
            VSlog.d(TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY:postRetriveFile");
        }
        this.mIoHandler.removeCallbacks(this.retriveFileRunnable);
        this.mIoHandler.postDelayed(this.retriveFileRunnable, 10000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:16:0x008c A[Catch: all -> 0x00cc, TryCatch #1 {, blocks: (B:4:0x0004, B:6:0x0008, B:7:0x0050, B:9:0x005b, B:14:0x0088, B:16:0x008c, B:17:0x00ca, B:13:0x006b), top: B:24:0x0004, inners: #0 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean readList(java.lang.String r7) throws org.xmlpull.v1.XmlPullParserException, java.io.IOException {
        /*
            r6 = this;
            r0 = 0
            java.util.ArrayList<android.content.ComponentName> r1 = com.android.server.wm.ThirdPartyIncomingManager.sNoticeList
            monitor-enter(r1)
            boolean r2 = r6.DBG     // Catch: java.lang.Throwable -> Lcc
            if (r2 == 0) goto L50
            java.lang.String r2 = "ThirdPartyIncoming"
            java.lang.StringBuilder r3 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Lcc
            r3.<init>()     // Catch: java.lang.Throwable -> Lcc
            java.lang.String r4 = "DEBUG_THIRD_PARTY_INCOMING_POLICY: start readList  from "
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.lang.StringBuilder r3 = r3.append(r7)     // Catch: java.lang.Throwable -> Lcc
            java.lang.String r4 = " before sNoticeList="
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.util.ArrayList<android.content.ComponentName> r4 = com.android.server.wm.ThirdPartyIncomingManager.sNoticeList     // Catch: java.lang.Throwable -> Lcc
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.lang.String r4 = " sNoticeActList="
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.util.ArrayList<java.lang.String> r4 = com.android.server.wm.ThirdPartyIncomingManager.sNoticeActList     // Catch: java.lang.Throwable -> Lcc
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.lang.String r4 = " sIgnoreList="
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.util.ArrayList<android.content.ComponentName> r4 = com.android.server.wm.ThirdPartyIncomingManager.sIgnoreList     // Catch: java.lang.Throwable -> Lcc
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.lang.String r4 = " sHoldList="
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.util.ArrayList<android.content.ComponentName> r4 = com.android.server.wm.ThirdPartyIncomingManager.sHoldList     // Catch: java.lang.Throwable -> Lcc
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.lang.String r3 = r3.toString()     // Catch: java.lang.Throwable -> Lcc
            vivo.util.VSlog.d(r2, r3)     // Catch: java.lang.Throwable -> Lcc
        L50:
            java.io.File r2 = new java.io.File     // Catch: java.lang.Exception -> L6a java.lang.Throwable -> Lcc
            r2.<init>(r7)     // Catch: java.lang.Exception -> L6a java.lang.Throwable -> Lcc
            java.lang.String r3 = r6.readByBufferedReader(r2)     // Catch: java.lang.Exception -> L6a java.lang.Throwable -> Lcc
            if (r3 == 0) goto L69
            java.io.ByteArrayInputStream r4 = new java.io.ByteArrayInputStream     // Catch: java.lang.Exception -> L6a java.lang.Throwable -> Lcc
            byte[] r5 = r3.getBytes()     // Catch: java.lang.Exception -> L6a java.lang.Throwable -> Lcc
            r4.<init>(r5)     // Catch: java.lang.Exception -> L6a java.lang.Throwable -> Lcc
            boolean r4 = r6.readXmlFile(r4)     // Catch: java.lang.Exception -> L6a java.lang.Throwable -> Lcc
            r0 = r4
        L69:
            goto L88
        L6a:
            r2 = move-exception
            java.lang.String r3 = "ThirdPartyIncoming"
            java.lang.StringBuilder r4 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Lcc
            r4.<init>()     // Catch: java.lang.Throwable -> Lcc
            java.lang.String r5 = "read list error! "
            java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> Lcc
            java.lang.Throwable r5 = r2.fillInStackTrace()     // Catch: java.lang.Throwable -> Lcc
            java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> Lcc
            java.lang.String r4 = r4.toString()     // Catch: java.lang.Throwable -> Lcc
            vivo.util.VSlog.e(r3, r4)     // Catch: java.lang.Throwable -> Lcc
        L88:
            boolean r2 = r6.DBG     // Catch: java.lang.Throwable -> Lcc
            if (r2 == 0) goto Lca
            java.lang.String r2 = "ThirdPartyIncoming"
            java.lang.StringBuilder r3 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Lcc
            r3.<init>()     // Catch: java.lang.Throwable -> Lcc
            java.lang.String r4 = "DEBUG_THIRD_PARTY_INCOMING_POLICY: after readList sNoticeList="
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.util.ArrayList<android.content.ComponentName> r4 = com.android.server.wm.ThirdPartyIncomingManager.sNoticeList     // Catch: java.lang.Throwable -> Lcc
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.lang.String r4 = " sNoticeActList="
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.util.ArrayList<java.lang.String> r4 = com.android.server.wm.ThirdPartyIncomingManager.sNoticeActList     // Catch: java.lang.Throwable -> Lcc
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.lang.String r4 = " sIgnoreList="
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.util.ArrayList<android.content.ComponentName> r4 = com.android.server.wm.ThirdPartyIncomingManager.sIgnoreList     // Catch: java.lang.Throwable -> Lcc
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.lang.String r4 = " sHoldList="
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.util.ArrayList<android.content.ComponentName> r4 = com.android.server.wm.ThirdPartyIncomingManager.sHoldList     // Catch: java.lang.Throwable -> Lcc
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lcc
            java.lang.String r3 = r3.toString()     // Catch: java.lang.Throwable -> Lcc
            vivo.util.VSlog.d(r2, r3)     // Catch: java.lang.Throwable -> Lcc
        Lca:
            monitor-exit(r1)     // Catch: java.lang.Throwable -> Lcc
            return r0
        Lcc:
            r2 = move-exception
            monitor-exit(r1)     // Catch: java.lang.Throwable -> Lcc
            throw r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.ThirdPartyIncomingManager.readList(java.lang.String):boolean");
    }

    private String readByBufferedReader(File file) throws IOException {
        if (file == null || !file.exists()) {
            return null;
        }
        BufferedReader bReader = null;
        StringBuffer buffer = null;
        try {
            try {
                try {
                    bReader = new BufferedReader(new FileReader(file));
                    while (true) {
                        String line = bReader.readLine();
                        if (line == null) {
                            break;
                        }
                        if (buffer == null) {
                            buffer = new StringBuffer();
                        }
                        if (buffer != null) {
                            buffer.append(line).append("\n");
                        }
                    }
                    bReader.close();
                } catch (Throwable th) {
                    if (bReader != null) {
                        try {
                            bReader.close();
                        } catch (Exception e) {
                        }
                    }
                    throw th;
                }
            } catch (Exception e2) {
                VSlog.e(TAG, "Buffered Reader failed! " + e2.fillInStackTrace());
                if (bReader != null) {
                    bReader.close();
                }
            }
        } catch (Exception e3) {
        }
        if (buffer != null) {
            return buffer.toString();
        }
        return null;
    }

    private boolean readXmlFile(InputStream inputStream) throws XmlPullParserException, IOException {
        if (this.DBG) {
            VSlog.d(TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY:readXmlFile FROM " + inputStream);
        }
        boolean result = true;
        sNoticeList.clear();
        sNoticeActList.clear();
        sIgnoreList.clear();
        sHoldList.clear();
        try {
            try {
                try {
                    XmlPullParser parser = Xml.newPullParser();
                    parser.setInput(inputStream, null);
                    parser.getName();
                    for (int eventType = parser.getEventType(); eventType != 1; eventType = parser.next()) {
                        String tag = parser.getName();
                        if (eventType == 2 && ((!this.mIsOverseasProduct && tag.equals(TAG_ITEM)) || (this.mIsOverseasProduct && tag.equals(TAG_ITEM_EX)))) {
                            String itemPkg = parser.getAttributeValue(null, "pkg");
                            String itemCls = parser.getAttributeValue(null, ATTR_ITEM_CLS);
                            String itemAct = parser.getAttributeValue(null, ATTR_ITEM_ACT);
                            String policy = parser.getAttributeValue(null, ATTR_ITEM_THIRD_PARTY_INCOMING_POLICY);
                            if (this.DBG) {
                                VSlog.d(TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY:readXmlFile applySettings itemPkg =" + itemPkg + " itemCls=" + itemCls + " policy=" + policy);
                            }
                            if (itemPkg != null && !itemPkg.equals("") && itemCls != null && !itemCls.equals("") && policy != null && !policy.equals("")) {
                                if (policy.equals(ATTR_NOTICE_POLICY)) {
                                    sNoticeList.add(new ComponentName(itemPkg, itemCls));
                                } else if (policy.equals(ATTR_IGNORE_POLICY)) {
                                    sIgnoreList.add(new ComponentName(itemPkg, itemCls));
                                } else if (policy.equals(ATTR_HOLD_POLICY)) {
                                    sHoldList.add(new ComponentName(itemPkg, itemCls));
                                }
                            }
                            if (itemPkg != null && !itemPkg.equals("") && itemAct != null && !itemAct.equals("") && policy != null && !policy.equals("") && policy.equals(ATTR_NOTICE_POLICY)) {
                                sNoticeActList.add(itemAct);
                            }
                        }
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    if (inputStream != null) {
                        inputStream.close();
                    }
                }
            } catch (XmlPullParserException e) {
                e.printStackTrace();
                result = false;
                if (inputStream != null) {
                    inputStream.close();
                }
            }
            if (inputStream != null) {
                inputStream.close();
            }
            return result;
        } catch (Throwable th) {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (Exception e2) {
                }
            }
            throw th;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readXmlFileFromUnifiedConfig(String module, String type, String version, String identifier, File file) {
        Cursor cursor;
        ContentResolver resolver = this.mContext.getContentResolver();
        String[] selectionArgs = {module, type, version, identifier};
        Cursor cursor2 = null;
        byte[] filecontent = null;
        try {
            try {
                cursor = resolver.query(Uri.parse("content://com.vivo.abe.unifiedconfig.provider/configs"), null, null, selectionArgs, null);
                if (cursor != null) {
                    cursor.moveToFirst();
                    if (cursor.getCount() > 0) {
                        while (!cursor.isAfterLast()) {
                            filecontent = cursor.getBlob(cursor.getColumnIndex("filecontent"));
                            cursor.moveToNext();
                            if (this.DBG) {
                                VSlog.d(TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY:content = " + new String(filecontent));
                            }
                        }
                    } else if (this.DBG) {
                        VSlog.d(TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY:no data!");
                    }
                }
            } catch (Exception e) {
                VSlog.e(TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY:open database error! " + e.fillInStackTrace());
                if (0 != 0) {
                    cursor2.close();
                }
            }
            if (cursor != null) {
                cursor.close();
            }
            if (filecontent != null) {
                String result = new String(filecontent);
                writeByBufferedWriter(result, file);
            }
        } finally {
        }
    }

    /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:30:0x007c
        	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
        	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
        */
    private void writeByBufferedWriter(java.lang.String r7, java.io.File r8) {
        /*
            r6 = this;
            if (r7 != 0) goto L3
            return
        L3:
            java.util.ArrayList<android.content.ComponentName> r0 = com.android.server.wm.ThirdPartyIncomingManager.sNoticeList
            monitor-enter(r0)
            r1 = 0
            boolean r2 = r8.exists()     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
            if (r2 == 0) goto L16
            boolean r2 = r8.isFile()     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
            if (r2 == 0) goto L16
            r8.delete()     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
        L16:
            boolean r2 = r6.DBG     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
            if (r2 == 0) goto L21
            java.lang.String r2 = "ThirdPartyIncoming"
            java.lang.String r3 = "DEBUG_THIRD_PARTY_INCOMING_POLICY:writeByBufferedWriter createNewFile"
            vivo.util.VSlog.d(r2, r3)     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
        L21:
            r8.createNewFile()     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
            java.io.BufferedWriter r2 = new java.io.BufferedWriter     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
            java.io.FileWriter r3 = new java.io.FileWriter     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
            r3.<init>(r8)     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
            r2.<init>(r3)     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
            r1 = r2
            r1.write(r7)     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
            boolean r2 = r6.DBG     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
            if (r2 == 0) goto L4e
            java.lang.String r2 = "ThirdPartyIncoming"
            java.lang.StringBuilder r3 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
            r3.<init>()     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
            java.lang.String r4 = "DEBUG_THIRD_PARTY_INCOMING_POLICY:writeByBufferedWriter: "
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
            java.lang.StringBuilder r3 = r3.append(r7)     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
            java.lang.String r3 = r3.toString()     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
            vivo.util.VSlog.d(r2, r3)     // Catch: java.lang.Throwable -> L53 java.lang.Exception -> L55
        L4e:
            r1.close()     // Catch: java.lang.Exception -> L7c java.lang.Throwable -> L89
            goto L7b
        L53:
            r2 = move-exception
            goto L80
        L55:
            r2 = move-exception
            boolean r3 = r6.DBG     // Catch: java.lang.Throwable -> L53
            if (r3 == 0) goto L76
            java.lang.String r3 = "ThirdPartyIncoming"
            java.lang.StringBuilder r4 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L53
            r4.<init>()     // Catch: java.lang.Throwable -> L53
            java.lang.String r5 = "DEBUG_THIRD_PARTY_INCOMING_POLICY:Buffered write failed! "
            java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> L53
            java.lang.Throwable r5 = r2.fillInStackTrace()     // Catch: java.lang.Throwable -> L53
            java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> L53
            java.lang.String r4 = r4.toString()     // Catch: java.lang.Throwable -> L53
            vivo.util.VSlog.e(r3, r4)     // Catch: java.lang.Throwable -> L53
        L76:
            if (r1 == 0) goto L7e
            r1.close()     // Catch: java.lang.Exception -> L7c java.lang.Throwable -> L89
        L7b:
            goto L7e
        L7c:
            r2 = move-exception
            goto L7b
        L7e:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L89
            return
        L80:
            if (r1 == 0) goto L87
            r1.close()     // Catch: java.lang.Exception -> L86 java.lang.Throwable -> L89
            goto L87
        L86:
            r3 = move-exception
        L87:
            throw r2     // Catch: java.lang.Throwable -> L89
        L89:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L89
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.ThirdPartyIncomingManager.writeByBufferedWriter(java.lang.String, java.io.File):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void observeFile() throws IOException {
        if (this.DBG) {
            VSlog.d(TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY:observeShieldListServer set");
        }
        if (this.mFileObserver != null) {
            this.mFileObserver.stopWatching();
        }
        if (this.DBG) {
            VSlog.d(TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY:observeShieldListServer set fileToObserve:/data/bbkcore/third_party_incoming_policy.xml");
        }
        String str = BACKUP_THIRD_PARTY_INCOMING_POLICY_FILE_PATH;
        File file = new File(BACKUP_THIRD_PARTY_INCOMING_POLICY_FILE_PATH);
        try {
            if (!file.exists()) {
                if (this.DBG) {
                    VSlog.d(TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY:observeShieldListServer file not exist ,create new one");
                }
                file.createNewFile();
            }
        } catch (Exception e) {
            if (this.DBG) {
                VSlog.e(TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY:create file error");
            }
        }
        this.mFileObserver = new FileObserver(str) { // from class: com.android.server.wm.ThirdPartyIncomingManager.4
            @Override // android.os.FileObserver
            public void onEvent(int event, String path) throws XmlPullParserException, IOException {
                if (ThirdPartyIncomingManager.this.DBG) {
                    VSlog.d(ThirdPartyIncomingManager.TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY:observeShieldListServer fired event=" + event + " path=" + path);
                }
                if (8 == event) {
                    ThirdPartyIncomingManager.this.readList(ThirdPartyIncomingManager.BACKUP_THIRD_PARTY_INCOMING_POLICY_FILE_PATH);
                }
                if (event == 1024 || event == 512) {
                    if (ThirdPartyIncomingManager.this.DBG) {
                        VSlog.d(ThirdPartyIncomingManager.TAG, "DEBUG_THIRD_PARTY_INCOMING_POLICY:observeShieldListServer file deleted");
                    }
                    ThirdPartyIncomingManager.this.mIoHandler.removeCallbacks(ThirdPartyIncomingManager.this.reObserverListRunnable);
                    ThirdPartyIncomingManager.this.mIoHandler.postDelayed(ThirdPartyIncomingManager.this.reObserverListRunnable, VivoNetEvolve.RETRY_INTERVAL_UNIT);
                }
            }
        };
        this.mFileObserver.startWatching();
    }

    private boolean isKeyGuardLocked() {
        KeyguardManager mKeyguardManager = (KeyguardManager) this.mContext.getSystemService("keyguard");
        if (mKeyguardManager == null) {
            return false;
        }
        boolean isKeyGuardLocked = mKeyguardManager.isKeyguardLocked();
        return isKeyGuardLocked;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isSilentOrAntiDisturbMode() {
        AudioManager mAudioManager = (AudioManager) this.mContext.getSystemService("audio");
        NotificationManager mNotificationManager = (NotificationManager) this.mContext.getSystemService("notification");
        try {
            boolean isSilent = mAudioManager.getRingerMode() == 0;
            boolean isAntiDisturbMode = mNotificationManager.getZenMode() != 0;
            return isSilent || isAntiDisturbMode;
        } catch (Exception e) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isCallWhenVisible(final String pkgName, final int userId) {
        DisplayContent display = this.mActivityTaskManagerService.mWindowManager.mRoot.getDisplayContent(0);
        if (display == null) {
            return false;
        }
        final ArrayList<ActivityRecord> visibleCallerApps = new ArrayList<>();
        display.forAllRootTasks(new Predicate() { // from class: com.android.server.wm.ThirdPartyIncomingManager$$ExternalSyntheticLambda0
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return ThirdPartyIncomingManager.lambda$isCallWhenVisible$0(pkgName, userId, visibleCallerApps, (Task) obj);
            }
        });
        return !visibleCallerApps.isEmpty();
    }

    static /* synthetic */ boolean lambda$isCallWhenVisible$0(String pkgName, int userId, ArrayList visibleCallerApps, Task task) {
        ActivityRecord top = task.getTopVisibleActivity();
        if (top != null && pkgName != null && pkgName.equals(top.packageName) && top.mUserId == userId) {
            visibleCallerApps.add(top);
            return true;
        }
        return false;
    }

    private boolean fromNotiClick(Intent intent) throws NoSuchMethodException, SecurityException {
        Class intent_class = intent.getClass();
        try {
            Method method = intent_class.getDeclaredMethod("getVivoNotificationKey", new Class[0]);
            if (method == null) {
                return false;
            }
            String str = (String) method.invoke(intent, new Object[0]);
            if (str == null) {
                return false;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean shouldStartIncoming(Intent intent, int userId, ActivityRecord sourceRecord, int realCallingPid) {
        if (this.mIsProductSupport && intent.getComponent() != null) {
            if (!Notification.IS_VOS || isSmallWindowSwitchOpen()) {
                if (intent != null) {
                    String calling_from = intent.getIntentFrom();
                    VSlog.d(TAG, "The intent from " + (calling_from == null ? "another" : calling_from));
                    if ("gamecube_superx_message".equals(calling_from)) {
                        return true;
                    }
                }
                VSlog.d(TAG, "shouldStartIncoming, sourceRecord : " + (sourceRecord == null ? "" : sourceRecord.packageName) + " mIsGame =" + this.mIsInGame);
                if (intent.getIsForceStart()) {
                    VSlog.d(TAG, "shouldStartIncoming, force start : " + intent);
                    return true;
                }
                boolean isSpecial = false;
                boolean shouldIgnore = false;
                boolean shouldHold = false;
                int i = 0;
                while (true) {
                    if (i >= sNoticeList.size()) {
                        break;
                    }
                    if (!sNoticeList.get(i).equals(intent.getComponent())) {
                        i++;
                    } else {
                        isSpecial = true;
                        break;
                    }
                }
                if (!isSpecial) {
                    int i2 = 0;
                    while (true) {
                        if (i2 >= sNoticeActList.size()) {
                            break;
                        }
                        if (!sNoticeActList.get(i2).equals(intent.getAction())) {
                            i2++;
                        } else {
                            isSpecial = true;
                            break;
                        }
                    }
                }
                if (!isSpecial) {
                    int i3 = 0;
                    while (true) {
                        if (i3 >= sIgnoreList.size()) {
                            break;
                        }
                        if (!sIgnoreList.get(i3).equals(intent.getComponent())) {
                            i3++;
                        } else {
                            isSpecial = true;
                            shouldIgnore = true;
                            break;
                        }
                    }
                }
                if (!isSpecial) {
                    int i4 = 0;
                    while (true) {
                        if (i4 >= sHoldList.size()) {
                            break;
                        }
                        if (!sHoldList.get(i4).equals(intent.getComponent())) {
                            i4++;
                        } else {
                            isSpecial = true;
                            shouldHold = true;
                            break;
                        }
                    }
                }
                if (!isSpecial) {
                    if (!this.mPendingStartIntents.isEmpty() && this.mPendingStartIntents.get(0) != null) {
                        String piPackageName = this.mPendingStartIntents.get(0).getComponent() != null ? this.mPendingStartIntents.get(0).getComponent().getPackageName() : null;
                        String intentPackageName = intent.getComponent() != null ? intent.getComponent().getPackageName() : null;
                        if (this.mHandler != null && intentPackageName != null && piPackageName != null && intentPackageName.equals(piPackageName)) {
                            this.mHandler.removeMessages(2);
                            this.mHandler.sendEmptyMessage(2);
                            VSlog.d(TAG, "shouldStartIncoming, start intent with same package name of pending intent, remove float window");
                        }
                    }
                    return true;
                }
                VSlog.d(TAG, "shouldStartIncoming, special intent = " + intent + " isGameModeOpen = " + this.mActivityTaskManagerService.isGameModeOpen() + " mIsInGame = " + this.mIsInGame + " mIsInDriveMode = " + this.mIsInDriveMode + " mIsInDriveGuide = " + this.mIsInDriveGuide + " isKeyGuardLocked = " + isKeyGuardLocked() + " isFeatureSupport = " + FtFeature.isFeatureSupport("vivo.software.tpincomingfloat") + " userId = " + userId + " vivoKey =" + intent.getVivoNotificationKey());
                if ("com.tencent.mm".equals(intent.getComponent().getPackageName())) {
                    this.mHandler.sendEmptyMessage(5);
                }
                if (isCallWhenVisible(intent.getComponent().getPackageName(), userId)) {
                    VSlog.d(TAG, "start as caller is visible");
                    return true;
                }
                if (!((this.mActivityTaskManagerService.isGameModeOpen() && this.mIsInGame) || (this.mIsInDriveMode && this.mIsInDriveGuide)) || isKeyGuardLocked()) {
                    return true;
                }
                if (shouldIgnore) {
                    VSlog.d(TAG, "ignore one: " + intent);
                    return false;
                }
                if (shouldHold) {
                    this.mPendingStartIntents.add(intent);
                    VSlog.d(TAG, "add hold activity in pendingSatrt " + intent);
                    return false;
                }
                boolean shouldUpdateWindow = true;
                long curIncomingTime = SystemClock.uptimeMillis();
                VSlog.d(TAG, "curIncomingTime = " + curIncomingTime);
                if (!this.mPendingStartIntents.isEmpty() && curIncomingTime - this.mLastShowWindowTime <= DUPLICATE_INCOMING_TIME) {
                    Intent oldIntent = this.mPendingStartIntents.get(0);
                    if (intent.getComponent().equals(oldIntent.getComponent())) {
                        VSlog.d(TAG, "should not update float window");
                        shouldUpdateWindow = false;
                    }
                }
                this.mPendingStartIntents.clear();
                this.mPendingStartIntents.add(intent);
                this.mPendingStartUserId = userId;
                if (fromNotiClick(intent)) {
                    this.mHandler.sendEmptyMessage(4);
                    return false;
                }
                WindowProcessController wpc = this.mActivityTaskManagerService.mProcessMap.getProcess(realCallingPid);
                if (this.floatWindow != null && this.floatWindow.appName != null && this.floatWindow.appName.equals(intent.getComponent().getPackageName()) && wpc != null && wpc.mName != null && !wpc.mName.equals(this.mActivityTaskManagerService.getSysUiServiceComponentLocked().getPackageName())) {
                    VSlog.d(TAG, "wpc " + wpc.mName + " floatWindow " + this.floatWindow.appName + " intent " + intent.getComponent().getPackageName());
                    if (("com.tencent.mobileqq".equals(this.floatWindow.appName) && !this.floatWindow.mIsAddToWindow) || "com.vivo.smartmultiwindow".equals(wpc.mName)) {
                        shouldUpdateWindow = true;
                    } else {
                        this.mHandler.sendEmptyMessage(4);
                        shouldUpdateWindow = false;
                    }
                } else if (wpc != null && wpc.mName != null && wpc.mName.equals(this.mActivityTaskManagerService.getSysUiServiceComponentLocked().getPackageName()) && !TextUtils.isEmpty(intent.getVivoNotificationKey())) {
                    this.mHandler.sendEmptyMessage(4);
                    shouldUpdateWindow = false;
                    if (this.floatWindow != null) {
                        this.floatWindow.removeView(false, false);
                    }
                }
                if ("com.tencent.mobileqq".equals(intent.getComponent().getPackageName())) {
                    shouldUpdateWindow = false;
                    this.mIntent = intent;
                }
                if (shouldUpdateWindow) {
                    addFloatWindow(intent);
                    return false;
                }
                return false;
            }
        }
        return true;
    }

    void startPendingStartActivity() {
        for (int i = 0; i < this.mPendingStartIntents.size(); i++) {
            Intent ti = this.mPendingStartIntents.get(i);
            if (ti == null) {
                VSlog.w(TAG, "pending start Intent is null");
            } else {
                VSlog.d(TAG, "startPendingStartActivity " + ti + " userId=" + this.mPendingStartUserId);
                ti.setForceStart(true);
                if (IS_FLIP) {
                    this.mIsHighTemperature = 1 == Settings.System.getInt(this.mContext.getContentResolver(), this.LITTLE_WINDOW_HIGH_TEMP_PROTECT, 0);
                    if (this.mIsHighTemperature) {
                        this.mIsSupportSmallWindow = false;
                    } else {
                        this.mIsSupportSmallWindow = true;
                    }
                }
                if (this.mIsSupportSmallWindow) {
                    startInSmallWindow(this.mContext, ti);
                } else {
                    this.mContext.startActivityAsUser(ti, new UserHandle(this.mPendingStartUserId));
                    Timer toastTimer = new Timer();
                    TimerTask toastTimerTask = new AnonymousClass5();
                    toastTimer.schedule(toastTimerTask, mWaitForChange);
                }
            }
        }
        this.mPendingStartIntents.clear();
    }

    /* renamed from: com.android.server.wm.ThirdPartyIncomingManager$5, reason: invalid class name */
    class AnonymousClass5 extends TimerTask {
        AnonymousClass5() {
        }

        @Override // java.util.TimerTask, java.lang.Runnable
        public void run() {
            final int contentRes = 51249442;
            UiThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.ThirdPartyIncomingManager$5$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$run$0(contentRes);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$run$0(int contentRes) {
            Toast.makeText(ThirdPartyIncomingManager.this.mContext, ThirdPartyIncomingManager.this.mContext.getResources().getString(contentRes), 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFloatWindow() {
        this.mHandler.removeMessages(3);
        this.mHandler.sendEmptyMessage(3);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addFloatWindow(Intent intent) {
        if (intent == null) {
            return;
        }
        this.mLastShowWindowTime = SystemClock.uptimeMillis();
        this.mHandler.removeMessages(1);
        this.mHandler.sendMessage(this.mHandler.obtainMessage(1, new Intent(intent)));
        this.mIntent = null;
        this.floatWindow.appName = intent.getComponent() != null ? intent.getComponent().getPackageName() : null;
        VSlog.d(TAG, "show float window for third-party incoming: " + intent);
        updateEventData(EVENT_NOTIFICATION_EXPOSURE, this.floatWindow.appName);
    }

    final class ThirdPartyIncomingHandler extends Handler {
        public ThirdPartyIncomingHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message message) throws PackageManager.NameNotFoundException {
            switch (message.what) {
                case 1:
                    Intent intent = (Intent) message.obj;
                    ThirdPartyIncomingManager.this.floatWindow.addView(intent);
                    break;
                case 2:
                    ThirdPartyIncomingManager.this.floatWindow.removeView(false, false);
                    break;
                case 3:
                    ThirdPartyIncomingManager.this.floatWindow.updateWindowParams();
                    break;
                case 4:
                    ThirdPartyIncomingManager.this.startPendingStartActivity();
                    break;
                case 5:
                    ThirdPartyIncomingManager.this.sendBroadcaseToapp();
                    break;
            }
        }
    }

    class FloatWindow implements View.OnClickListener, View.OnTouchListener {
        private static final float ADD_ANIM_FLOAT_HEIGHT_VLAUE = 0.15686f;
        private static final int FLOAT_WINDOW_SHOW_TIME = 60000;
        private static final float MIN_SWIP_DISTANCE = 10.0f;
        private static final float SWIPE_PROGRESS_FADE_END = 0.5f;
        private static final int TOP_OFFSET = 20;
        static final int WIDTH_OFFSET = 100;
        private Intent addAfterRemoveIntent;
        private boolean addAfterRemoveView;
        ImageView answer;
        ImageView appImage;
        String appName;
        TextView callName;
        ImageView cancel;
        RelativeLayout contentWindow;
        LinearLayout defaultLayout;
        TextView incoming_text;
        WindowManager.LayoutParams layoutParams;
        private ValueAnimator mBackAnimator;
        private float mDownPosX;
        private float mDownPosY;
        private AnimatorSet mEnterAnimator;
        private ValueAnimator mExitAnimator;
        int mHoleRadius;
        int mHoleX;
        int mHoleY;
        Intent mInent;
        boolean mIsHoleScreen;
        private boolean mIsWindowAdding;
        private boolean mIsWindowBacking;
        private boolean mIsWindowRemoving;
        WindowManager mWM;
        int mWindowHeight;
        int mWindowWidthForLandscape;
        int mWindowWidthForPortrait;
        int mWindowY;
        LinearLayout mainWindow;
        TextView notice;
        View rootView;
        ImageView userImage;
        Vibrator vibrator;
        private float mVelocity = -1.0f;
        private int MAX_DISMISS_VELOCITY = 200;
        private float SWIPE_ESCAPE_VELOCITY = 3.0f;
        private int DEFAULT_ESCAPE_ANIMATION_DURATION = 150;
        private SwipeDirection mSwipeDirection = SwipeDirection.NULL;
        private int mWidthPixels = -1;
        private int mHeightPixels = -1;
        private int mScreenWidth = -1;
        private boolean mIsAddToWindow = false;
        DisplayMetrics dm = new DisplayMetrics();
        long[] pattern = {1000, 1000, 1000, 1000};
        int mStatusBarHeight = -1;
        int mEarHeight = -1;
        boolean mHasInitHoleConfig = false;
        private VelocityTracker mVelocityTracker = VelocityTracker.obtain();
        private VivoRatioControllerUtilsImpl mVivoRatioControllerUtils = VivoRatioControllerUtilsImpl.getInstance();

        FloatWindow() {
        }

        private Vibrator getVibrator() {
            return (Vibrator) ThirdPartyIncomingManager.this.mContext.getSystemService("vibrator");
        }

        private WindowManager getmWM() {
            return (WindowManager) ThirdPartyIncomingManager.this.mContext.getSystemService("window");
        }

        private boolean isScreenOrientationPortrait() {
            return ThirdPartyIncomingManager.this.mContext.getResources().getConfiguration().orientation == 1;
        }

        private int getEarWithStatusBarHeight() {
            int top;
            if (this.mStatusBarHeight == -1) {
                try {
                    this.mStatusBarHeight = ThirdPartyIncomingManager.this.mContext.getResources().getDimensionPixelSize(R.dimen.text_size_body_2_material);
                } catch (Exception e) {
                    VLog.e(ThirdPartyIncomingManager.TAG, "get status bar height error");
                    this.mStatusBarHeight = -1;
                }
            }
            if (this.mEarHeight == -1) {
                if (FtFeature.isFeatureSupport(32)) {
                    this.mEarHeight = this.mVivoRatioControllerUtils.alienScreenCoverInsetTop;
                    this.mEarHeight = 0;
                } else {
                    this.mEarHeight = 0;
                }
            }
            if (!this.mHasInitHoleConfig) {
                this.mIsHoleScreen = FtFeature.isFeatureSupport(VivoMultiWindowSwitcherUtil.FEATURE_HOLE_SCREEN);
                this.mHoleX = Integer.parseInt(FtFeature.getFeatureAttribute(VivoMultiWindowSwitcherUtil.FEATURE_HOLE_SCREEN, "hole_x", "0"));
                this.mHoleY = Integer.parseInt(FtFeature.getFeatureAttribute(VivoMultiWindowSwitcherUtil.FEATURE_HOLE_SCREEN, "hole_y", "0"));
                this.mHoleRadius = Integer.parseInt(FtFeature.getFeatureAttribute(VivoMultiWindowSwitcherUtil.FEATURE_HOLE_SCREEN, "hole_radius", "0"));
                this.mHasInitHoleConfig = true;
            }
            boolean isFullScreen = ThirdPartyIncomingManager.this.mIsFullScreen;
            boolean isPortrait = isScreenOrientationPortrait();
            if (ThirdPartyIncomingManager.this.DBG) {
                VLog.i(ThirdPartyIncomingManager.TAG, "getEarWithStatusBarHeight mStatusBarHeight = " + this.mStatusBarHeight + " mEarHeight =" + this.mEarHeight + " mHoleX = " + this.mHoleX + " mHoleY = " + this.mHoleY + " mHoleRadius = " + this.mHoleRadius + " isFullScreen = " + isFullScreen + " isProtrait =" + isPortrait);
            }
            if (isPortrait) {
                top = this.mStatusBarHeight;
            } else {
                top = isFullScreen ? 0 : this.mStatusBarHeight;
            }
            return top + 20;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void updateWindowParams() {
            if (this.rootView != null && this.layoutParams != null && this.mWM != null) {
                Display display = ThirdPartyIncomingManager.this.floatWindow.mWM.getDefaultDisplay();
                if (display != null) {
                    display.getMetrics(ThirdPartyIncomingManager.this.floatWindow.dm);
                }
                int widthPixels = ThirdPartyIncomingManager.this.floatWindow.dm.widthPixels;
                int heightPixels = ThirdPartyIncomingManager.this.floatWindow.dm.heightPixels;
                FloatWindow floatWindow = ThirdPartyIncomingManager.this.floatWindow;
                int windowWidth = heightPixels > widthPixels ? floatWindow.mWindowWidthForPortrait : floatWindow.mWindowWidthForLandscape;
                if (ThirdPartyIncomingManager.this.DBG) {
                    VLog.i(ThirdPartyIncomingManager.TAG, "updateWindowParams get windowWidth = " + windowWidth);
                }
                if (this.layoutParams.width != windowWidth) {
                    this.layoutParams.width = windowWidth;
                    updateViewLayoutCatchExecption(this.rootView, this.layoutParams);
                }
            }
        }

        private void updateView(Intent intent) throws PackageManager.NameNotFoundException {
            this.mInent = intent;
            boolean isfirst = false;
            if (this.rootView == null) {
                isfirst = true;
                this.rootView = LayoutInflater.from(ThirdPartyIncomingManager.this.mContext).inflate(50528540, (ViewGroup) null);
                this.mainWindow = (LinearLayout) this.rootView.findViewById(51183887);
                this.contentWindow = (RelativeLayout) this.rootView.findViewById(51183754);
                this.cancel = (ImageView) this.rootView.findViewById(51183827);
                this.answer = (ImageView) this.rootView.findViewById(51183825);
                this.userImage = (ImageView) this.rootView.findViewById(51183678);
                this.appImage = (ImageView) this.rootView.findViewById(51183635);
                this.callName = (TextView) this.rootView.findViewById(51183679);
                this.notice = (TextView) this.rootView.findViewById(51183826);
                this.incoming_text = (TextView) this.rootView.findViewById(51183828);
                this.defaultLayout = (LinearLayout) this.rootView.findViewById(51183765);
                this.cancel.setOnClickListener(this);
                this.answer.setOnClickListener(this);
                this.rootView.setOnTouchListener(this);
                this.rootView.setNightMode(0);
                this.mainWindow.setClipToOutline(true);
            }
            if (intent.getComponent().getPackageName().equals("com.tencent.mobileqq")) {
                this.defaultLayout.setVisibility(0);
                this.incoming_text.setVisibility(8);
                this.callName.setText(51249907);
                this.notice.setText(51249912);
            } else if (intent.getComponent().getPackageName().equals("com.tencent.mm")) {
                this.defaultLayout.setVisibility(0);
                this.incoming_text.setVisibility(8);
                this.callName.setText(51249908);
                this.notice.setText(51249913);
            } else if (intent.getComponent().getPackageName().equals("jp.naver.line.android")) {
                this.callName.setText(51249905);
                this.notice.setText(51249910);
            } else if (intent.getComponent().getPackageName().equals("com.whatsapp")) {
                this.callName.setText(51249909);
                this.notice.setText(51249914);
            } else if (intent.getComponent().getPackageName().equals("com.facebook.orca")) {
                this.callName.setText(51249906);
                this.notice.setText(51249911);
            }
            Drawable appDrawable = ThirdPartyIncomingManager.this.loadAppIcon(ThirdPartyIncomingManager.this.mContext, intent);
            if (appDrawable != null && this.userImage != null) {
                this.userImage.setImageDrawable(appDrawable);
            }
            String intentPackageName = intent.getComponent() != null ? intent.getComponent().getPackageName() : null;
            if (!TextUtils.isEmpty(intentPackageName) && intentPackageName.equals(this.appName)) {
                if ("com.tencent.mm".equals(intentPackageName) || "jp.naver.line.android".equals(intentPackageName) || "com.whatsapp".equals(intentPackageName) || "com.facebook.orca".equals(intentPackageName) || "com.tencent.mobileqq".equals(intentPackageName)) {
                    StatusBarNotification sbn = (StatusBarNotification) ThirdPartyIncomingManager.this.mNotifications.get(intentPackageName);
                    if (sbn == null || sbn.getNotification() == null) {
                        if (ThirdPartyIncomingManager.this.mLastNotificationInfoMap.containsKey(intentPackageName)) {
                            this.incoming_text.setText((CharSequence) ThirdPartyIncomingManager.this.mLastNotificationInfoMap.get(intentPackageName));
                            this.incoming_text.setVisibility(0);
                            this.defaultLayout.setVisibility(8);
                            return;
                        }
                        return;
                    }
                    if (!TextUtils.isEmpty(sbn.getNotification().extras.getString("android.text"))) {
                        String text = sbn.getNotification().extras.getString("android.text");
                        if ("com.tencent.mobileqq".equals(intentPackageName) || "jp.naver.line.android".equals(intentPackageName) || "com.facebook.orca".equals(intentPackageName) || "com.whatsapp".equals(intentPackageName)) {
                            if (TextUtils.isEmpty(sbn.getNotification().extras.getCharSequence("android.title", ""))) {
                                return;
                            } else {
                                text = ((Object) sbn.getNotification().extras.getCharSequence("android.title", "")) + sbn.getNotification().extras.getString("android.text");
                            }
                        }
                        if (isfirst) {
                            ThirdPartyIncomingManager.this.mLastNotificationInfoMap.clear();
                            ThirdPartyIncomingManager.this.mLastNotificationInfoMap.put(intentPackageName, text);
                        }
                        this.incoming_text.setText(text);
                        this.incoming_text.setVisibility(0);
                        this.defaultLayout.setVisibility(8);
                    }
                    ThirdPartyIncomingManager.this.mNotifications.remove(intentPackageName);
                }
            }
        }

        private void initWindowParams() {
            this.layoutParams = new WindowManager.LayoutParams();
            this.layoutParams.type = VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE;
            this.layoutParams.format = 1;
            this.layoutParams.flags = 8389416;
            this.layoutParams.privateFlags |= 16;
            this.layoutParams.privateFlags |= VivoLcmBrightnessController.SCENE_GESTURE_END;
            this.mWindowY = ThirdPartyIncomingManager.this.mContext.getResources().getDimensionPixelSize(51119180);
            this.mWindowHeight = ThirdPartyIncomingManager.this.mContext.getResources().getDimensionPixelSize(51119177);
            this.mWindowWidthForPortrait = ThirdPartyIncomingManager.this.mContext.getResources().getDimensionPixelSize(51119179);
            this.mWindowWidthForLandscape = ThirdPartyIncomingManager.this.mContext.getResources().getDimensionPixelSize(51119178);
            Display display = this.mWM.getDefaultDisplay();
            if (display != null) {
                display.getMetrics(this.dm);
            }
            this.mWidthPixels = this.dm.widthPixels;
            this.mHeightPixels = this.dm.heightPixels;
            int windowWidth = this.mHeightPixels > this.mWidthPixels ? this.mWindowWidthForPortrait : this.mWindowWidthForLandscape;
            this.layoutParams.y = this.mWindowY;
            this.layoutParams.width = windowWidth;
            this.layoutParams.height = this.mWindowHeight;
            this.layoutParams.gravity = 49;
            this.layoutParams.setTitle("ThirdPartyIncomingFloat");
            this.layoutParams.windowAnimations = 51315047;
        }

        void addView(Intent intent) throws PackageManager.NameNotFoundException {
            if (this.rootView != null) {
                this.addAfterRemoveView = true;
                this.addAfterRemoveIntent = intent;
                removeView(false, false);
                return;
            }
            if (this.mWM == null) {
                this.mWM = getmWM();
            }
            if (this.mWM != null) {
                updateView(intent);
                this.mInent = intent;
                initWindowParams();
                if (this.layoutParams.width == 0 || this.layoutParams.height == 0) {
                    VLog.w(ThirdPartyIncomingManager.TAG, "Get wrong pixels from default display, give up adding window");
                    return;
                }
                this.mWM.addView(this.rootView, this.layoutParams);
                doVibrate();
                this.mIsAddToWindow = true;
                startTimer();
            }
        }

        void removeView(boolean isAnswer, boolean isAnimate) {
            if (this.rootView == null) {
                return;
            }
            stopTimer();
            if (this.vibrator == null) {
                this.vibrator = getVibrator();
            }
            if (this.vibrator != null) {
                this.vibrator.cancel();
            }
            this.mIsAddToWindow = false;
            if (this.mIsWindowBacking) {
                this.mBackAnimator.cancel();
            }
            if (isAnimate) {
                doDispearAnimation(isAnswer);
            } else {
                tearDown(isAnswer);
            }
            ThirdPartyIncomingManager.this.mInternal.stopNotiSoundFromFloatWindow();
        }

        private void startTimer() {
            ThirdPartyIncomingManager.this.timer = new Timer();
            ThirdPartyIncomingManager.this.timerTask = new TimerTask() { // from class: com.android.server.wm.ThirdPartyIncomingManager.FloatWindow.1
                @Override // java.util.TimerTask, java.lang.Runnable
                public void run() {
                    ThirdPartyIncomingManager.this.mHandler.sendEmptyMessage(2);
                    ThirdPartyIncomingManager.this.mLastNotificationInfoMap.clear();
                }
            };
            ThirdPartyIncomingManager.this.timer.schedule(ThirdPartyIncomingManager.this.timerTask, 60000L);
        }

        private void stopTimer() {
            if (ThirdPartyIncomingManager.this.timer != null) {
                ThirdPartyIncomingManager.this.timer.cancel();
                ThirdPartyIncomingManager.this.timer = null;
            }
            if (ThirdPartyIncomingManager.this.timerTask != null) {
                ThirdPartyIncomingManager.this.timerTask.cancel();
                ThirdPartyIncomingManager.this.timerTask = null;
            }
        }

        private boolean isSwipFarOrFastEnough() {
            float maxVelocity = this.MAX_DISMISS_VELOCITY * this.dm.densityDpi;
            float escapeVelocity = this.SWIPE_ESCAPE_VELOCITY * this.dm.densityDpi;
            this.mVelocityTracker.computeCurrentVelocity(1000, maxVelocity);
            this.mVelocity = getVelocity(this.mVelocityTracker);
            float perpendicularVelocity = getPerpendicularVelocity(this.mVelocityTracker);
            VLog.i(ThirdPartyIncomingManager.TAG, "mVelocity = " + this.mVelocity + "escapeVelocity:" + escapeVelocity);
            boolean z = false;
            if (Math.abs(this.mVelocity) > escapeVelocity && Math.abs(this.mVelocity) > Math.abs(perpendicularVelocity)) {
                if ((this.mVelocity > 0.0f) == (getWindowTranslation(this.layoutParams) > 0.0f)) {
                    z = true;
                }
            }
            boolean swipedFastEnough = z;
            return swipedFastEnough;
        }

        private void doAddAnimation() {
            int from = -this.layoutParams.height;
            int middle = (int) (this.layoutParams.height * ADD_ANIM_FLOAT_HEIGHT_VLAUE);
            this.layoutParams.height += middle;
            updateViewLayoutCatchExecption(this.rootView, this.layoutParams);
            ValueAnimator ani1 = ValueAnimator.ofInt(from, middle);
            Path bPath1 = VivoBezierUtil.buildPath(new PointF(0.1f, 0.0f), new PointF(0.1f, 1.0f));
            PathInterpolator interPolator1 = new PathInterpolator(bPath1);
            ani1.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.wm.ThirdPartyIncomingManager.FloatWindow.2
                @Override // android.animation.ValueAnimator.AnimatorUpdateListener
                public void onAnimationUpdate(ValueAnimator animation) {
                    if (FloatWindow.this.mIsAddToWindow) {
                        FloatWindow.this.rootView.setTranslationY(((Integer) animation.getAnimatedValue()).intValue());
                    }
                }
            });
            ani1.setInterpolator(interPolator1);
            ani1.setDuration(150L);
            ValueAnimator ani2 = ValueAnimator.ofInt(middle, 0);
            Path bPath2 = VivoBezierUtil.buildPath(new PointF(0.3f, 0.0f), new PointF(0.3f, 1.0f));
            PathInterpolator interPolator2 = new PathInterpolator(bPath2);
            ani2.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.wm.ThirdPartyIncomingManager.FloatWindow.3
                @Override // android.animation.ValueAnimator.AnimatorUpdateListener
                public void onAnimationUpdate(ValueAnimator animation) {
                    if (FloatWindow.this.mIsAddToWindow) {
                        FloatWindow.this.rootView.setTranslationY(((Integer) animation.getAnimatedValue()).intValue());
                    }
                }
            });
            ani2.addListener(new AnimatorListenerAdapter() { // from class: com.android.server.wm.ThirdPartyIncomingManager.FloatWindow.4
                @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
                public void onAnimationEnd(Animator animation) {
                    FloatWindow.this.mIsWindowAdding = false;
                }
            });
            ani2.setInterpolator(interPolator2);
            ani2.setDuration(250L);
            AnimatorSet animatorSet = new AnimatorSet();
            animatorSet.playSequentially(ani1, ani2);
            animatorSet.start();
            this.mEnterAnimator = animatorSet;
            this.mIsWindowAdding = true;
        }

        private void doDispearAnimation(boolean isAnswer) {
            Path bPath;
            final float startPos = getWindowTranslation(this.layoutParams);
            ValueAnimator ani = ValueAnimator.ofFloat(0.0f, 1.0f);
            if (isAnswer) {
                bPath = VivoBezierUtil.buildPath(new PointF(0.15f, 0.0f), new PointF(0.3f, 0.07f), new PointF(0.4f, 0.14f), new PointF(0.7f, 0.6f), new PointF(0.82f, 1.0f));
            } else {
                bPath = VivoBezierUtil.buildPath(new PointF(0.2f, 0.0f), new PointF(0.33f, 0.04f), new PointF(0.47f, 0.14f), new PointF(0.8f, 0.67f), new PointF(0.87f, 1.0f));
            }
            long duration = this.DEFAULT_ESCAPE_ANIMATION_DURATION;
            if (this.mVelocity != 0.0f) {
                duration = Math.min(duration, (int) ((Math.abs(getWindowSize(this.layoutParams) - getWindowTranslation(this.layoutParams)) * 1000.0f) / Math.abs(this.mVelocity)));
            }
            this.rootView.setLayerType(2, null);
            ani.addListener(new AnimatorListenerAdapter() { // from class: com.android.server.wm.ThirdPartyIncomingManager.FloatWindow.5
                @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
                public void onAnimationEnd(Animator animation) throws PackageManager.NameNotFoundException {
                    if (!FloatWindow.this.mIsAddToWindow) {
                        FloatWindow.this.rootView.setVisibility(8);
                        FloatWindow.this.rootView.setLayerType(0, null);
                        FloatWindow.this.tearDown();
                    }
                }
            });
            ani.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.wm.ThirdPartyIncomingManager.FloatWindow.6
                @Override // android.animation.ValueAnimator.AnimatorUpdateListener
                public void onAnimationUpdate(ValueAnimator animation) {
                    if (!FloatWindow.this.mIsAddToWindow) {
                        float f = ((Float) animation.getAnimatedValue()).floatValue();
                        if (FloatWindow.this.mSwipeDirection == SwipeDirection.X) {
                            if (FloatWindow.this.getWindowTranslation(FloatWindow.this.layoutParams) > 0.0f) {
                                FloatWindow.this.layoutParams.x = (int) (((FloatWindow.this.layoutParams.width - startPos) * f) + startPos);
                            } else {
                                FloatWindow.this.layoutParams.x = (int) ((((-FloatWindow.this.layoutParams.width) - startPos) * f) + startPos);
                            }
                            FloatWindow.this.rootView.setAlpha((FloatWindow.this.getWindowFadeSize(FloatWindow.this.layoutParams) - Math.abs(FloatWindow.this.getWindowTranslation(FloatWindow.this.layoutParams))) / FloatWindow.this.getWindowFadeSize(FloatWindow.this.layoutParams));
                            FloatWindow.this.updateViewLayoutCatchExecption(FloatWindow.this.rootView, FloatWindow.this.layoutParams);
                            return;
                        }
                        if (FloatWindow.this.mSwipeDirection == SwipeDirection.Y) {
                            FloatWindow.this.rootView.setTranslationY((-FloatWindow.this.getViewSize(FloatWindow.this.rootView)) * f);
                        }
                    }
                }
            });
            PathInterpolator interPolator = new PathInterpolator(bPath);
            ani.setInterpolator(interPolator);
            ani.setDuration(duration);
            ani.start();
            this.mExitAnimator = ani;
            this.mIsWindowRemoving = true;
        }

        private void doBackAnimation() {
            ValueAnimator ani = ValueAnimator.ofFloat(this.mSwipeDirection == SwipeDirection.X ? this.layoutParams.x : this.mSwipeDirection == SwipeDirection.Y ? this.layoutParams.y : 0, 0.0f);
            ani.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.wm.ThirdPartyIncomingManager.FloatWindow.7
                @Override // android.animation.ValueAnimator.AnimatorUpdateListener
                public void onAnimationUpdate(ValueAnimator animation) {
                    if (FloatWindow.this.mIsAddToWindow) {
                        float f = ((Float) animation.getAnimatedValue()).floatValue();
                        if (FloatWindow.this.mSwipeDirection == SwipeDirection.X) {
                            FloatWindow.this.layoutParams.x = (int) f;
                            FloatWindow.this.mainWindow.setOutlineProvider(new ViewOutlineProvider() { // from class: com.android.server.wm.ThirdPartyIncomingManager.FloatWindow.7.1
                                @Override // android.view.ViewOutlineProvider
                                public void getOutline(View view, Outline outline) {
                                    int left;
                                    int translation = FloatWindow.this.layoutParams.x;
                                    int right = view.getWidth();
                                    if (translation < 0) {
                                        left = 0 - translation;
                                    } else {
                                        left = 0;
                                        right -= translation;
                                    }
                                    outline.setRoundRect(left, 0, right, view.getHeight(), ThirdPartyIncomingManager.dipToPx(ThirdPartyIncomingManager.this.mContext, 17));
                                }
                            });
                        } else if (FloatWindow.this.mSwipeDirection == SwipeDirection.Y) {
                            FloatWindow.this.layoutParams.y = ((int) f) + FloatWindow.this.mWindowY;
                        }
                        FloatWindow.this.updateViewLayoutCatchExecption(FloatWindow.this.rootView, FloatWindow.this.layoutParams);
                    }
                }
            });
            ani.addListener(new AnimatorListenerAdapter() { // from class: com.android.server.wm.ThirdPartyIncomingManager.FloatWindow.8
                @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
                public void onAnimationEnd(Animator animation) {
                    FloatWindow.this.mSwipeDirection = SwipeDirection.NULL;
                    FloatWindow.this.mIsWindowBacking = false;
                }
            });
            ani.setInterpolator(new DecelerateInterpolator());
            ani.setDuration(150L);
            ani.start();
            this.mBackAnimator = ani;
            this.mIsWindowBacking = true;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void tearDown() throws PackageManager.NameNotFoundException {
            tearDown(false);
        }

        private void tearDown(boolean isAnswer) throws PackageManager.NameNotFoundException {
            VLog.d(ThirdPartyIncomingManager.TAG, "tearDown");
            this.rootView.animate().setListener(null);
            try {
                this.mWM.removeView(this.rootView);
            } catch (Exception e) {
            }
            if (isAnswer) {
                this.rootView.post(new Runnable() { // from class: com.android.server.wm.ThirdPartyIncomingManager.FloatWindow.9
                    @Override // java.lang.Runnable
                    public void run() {
                        ThirdPartyIncomingManager.this.startPendingStartActivity();
                    }
                });
            }
            removeAnimations();
            this.mWM = null;
            this.rootView = null;
            this.mSwipeDirection = SwipeDirection.NULL;
            this.mIsWindowRemoving = false;
            if (this.addAfterRemoveView) {
                addView(this.addAfterRemoveIntent);
                this.addAfterRemoveView = false;
            }
        }

        private void removeAnimations() {
            if (this.mEnterAnimator != null) {
                this.mEnterAnimator.cancel();
            }
            if (this.mExitAnimator != null) {
                this.mExitAnimator.cancel();
            }
            if (this.mBackAnimator != null) {
                this.mBackAnimator.cancel();
            }
        }

        private void doVibrate() {
            if (!ThirdPartyIncomingManager.this.isSilentOrAntiDisturbMode()) {
                if (this.vibrator == null) {
                    this.vibrator = getVibrator();
                }
                if (this.vibrator != null) {
                    this.vibrator.vibrate(this.pattern, -1);
                }
            }
        }

        private float getPerpendicularVelocity(VelocityTracker vt) {
            return this.mSwipeDirection == SwipeDirection.X ? vt.getYVelocity() : vt.getXVelocity();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public float getWindowTranslation(WindowManager.LayoutParams wmParams) {
            return this.mSwipeDirection == SwipeDirection.X ? wmParams.x : wmParams.y;
        }

        private float getVelocity(VelocityTracker vt) {
            return this.mSwipeDirection == SwipeDirection.X ? vt.getXVelocity() : vt.getYVelocity();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public float getWindowFadeSize(WindowManager.LayoutParams wmParams) {
            return getWindowSize(wmParams) * 0.5f;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public float getViewSize(View v) {
            return this.mSwipeDirection == SwipeDirection.X ? v.getMeasuredWidth() : v.getMeasuredHeight();
        }

        private float getWindowSize(WindowManager.LayoutParams wmParams) {
            return this.mSwipeDirection == SwipeDirection.X ? wmParams.width : wmParams.height;
        }

        @Override // android.view.View.OnClickListener
        public void onClick(View v) {
            if (this.mIsWindowAdding || this.mIsWindowRemoving || this.mIsWindowBacking) {
                return;
            }
            switch (v.getId()) {
                case 51183825:
                    removeView(true, false);
                    ThirdPartyIncomingManager.this.updateEventData(ThirdPartyIncomingManager.EVENT_NOTIFICATION_ANSWER, ThirdPartyIncomingManager.this.floatWindow.appName);
                    break;
                case 51183827:
                    removeView(false, false);
                    ThirdPartyIncomingManager.this.updateEventData(ThirdPartyIncomingManager.EVENT_NOTIFICATION_REJECT, ThirdPartyIncomingManager.this.floatWindow.appName);
                    break;
            }
        }

        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        @Override // android.view.View.OnTouchListener
        public boolean onTouch(View v, MotionEvent event) {
            if (this.rootView == null || this.mIsWindowAdding || this.mIsWindowRemoving || this.mIsWindowBacking) {
                return false;
            }
            this.mVelocityTracker.addMovement(event);
            int eventType = event.getAction();
            switch (eventType) {
                case 0:
                    this.mDownPosX = event.getRawX();
                    this.mDownPosY = event.getRawY();
                    return false;
                case 1:
                case 3:
                    if (this.rootView != null) {
                        boolean canSwiped = this.mSwipeDirection == SwipeDirection.X && isSwipFarOrFastEnough() && (event.getRawY() - this.mDownPosY <= 0.0f || this.mSwipeDirection == SwipeDirection.X) && event.getActionMasked() == 1;
                        if (canSwiped || (this.mSwipeDirection == SwipeDirection.Y && isSwipFarOrFastEnough())) {
                            ThirdPartyIncomingManager.this.updateEventData(ThirdPartyIncomingManager.EVENT_NOTIFICATION_SLIDE, ThirdPartyIncomingManager.this.floatWindow.appName);
                            removeView(false, true);
                        } else {
                            doBackAnimation();
                        }
                    }
                    return false;
                case 2:
                    float diffX = event.getRawX() - this.mDownPosX;
                    float diffY = event.getRawY() - this.mDownPosY;
                    if (this.mSwipeDirection == SwipeDirection.NULL) {
                        if (Math.abs(diffX) > Math.abs(diffY) && Math.abs(diffX) > MIN_SWIP_DISTANCE) {
                            this.mSwipeDirection = SwipeDirection.X;
                        } else if (Math.abs(diffY) > Math.abs(diffX) && Math.abs(diffY) > getWindowSize(this.layoutParams) * 0.4d && diffY < 0.0f) {
                            this.mSwipeDirection = SwipeDirection.Y;
                            return false;
                        }
                    }
                    if (Math.abs(diffX) > 0.0f && this.mSwipeDirection == SwipeDirection.X) {
                        this.layoutParams.x = (int) diffX;
                        this.mainWindow.setOutlineProvider(new ViewOutlineProvider() { // from class: com.android.server.wm.ThirdPartyIncomingManager.FloatWindow.10
                            @Override // android.view.ViewOutlineProvider
                            public void getOutline(View view, Outline outline) {
                                int left;
                                int translation = FloatWindow.this.layoutParams.x;
                                int right = view.getWidth();
                                if (translation < 0) {
                                    left = 0 - translation;
                                } else {
                                    left = 0;
                                    right -= translation;
                                }
                                outline.setRoundRect(left, 0, right, view.getHeight(), ThirdPartyIncomingManager.dipToPx(ThirdPartyIncomingManager.this.mContext, 17));
                            }
                        });
                        updateViewLayoutCatchExecption(this.rootView, this.layoutParams);
                    } else if (Math.abs(diffY) > 0.0f && this.mSwipeDirection == SwipeDirection.Y && diffY < 0.0f) {
                        this.layoutParams.y = (int) diffY;
                        updateViewLayoutCatchExecption(this.rootView, this.layoutParams);
                    }
                    return false;
                default:
                    return false;
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void updateViewLayoutCatchExecption(View view, WindowManager.LayoutParams layoutParams) {
            try {
                this.mWM.updateViewLayout(view, layoutParams);
            } catch (Exception e) {
                VLog.e(ThirdPartyIncomingManager.TAG, "updateViewLayout error", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isShouldHandleNoti(StatusBarNotification sbn) {
        String packageName = sbn.getPackageName();
        return !TextUtils.isEmpty(sbn.getNotification().extras.getString("android.text")) && ("com.tencent.mm".equals(packageName) || "jp.naver.line.android".equals(packageName) || "com.facebook.orca".equals(packageName) || "com.whatsapp".equals(packageName) || "com.tencent.mobileqq".equals(packageName));
    }

    public void registerNotification() {
        try {
            this.mNotificationListener.registerAsSystemService(this.mContext, new ComponentName(this.mContext.getPackageName(), getClass().getCanonicalName()), -1);
        } catch (RemoteException e) {
            VLog.e(TAG, "Unable to register notification listener", e);
        }
    }

    public Drawable loadAppIcon(Context context, Intent intent) throws PackageManager.NameNotFoundException {
        String intentPackageName = intent.getComponent() != null ? intent.getComponent().getPackageName() : null;
        if (TextUtils.isEmpty(intentPackageName) || context == null || TextUtils.isEmpty(intentPackageName)) {
            return null;
        }
        try {
            ApplicationInfo appInfo = context.getPackageManager().getApplicationInfo(intentPackageName, 0);
            Drawable icon = appInfo.loadIcon(context.getPackageManager());
            if (this.mPendingStartUserId != 0) {
                return context.getPackageManager().getUserBadgedIcon(icon, new UserHandle(this.mPendingStartUserId));
            }
            return icon;
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    private void startInSmallWindow(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }
        VLog.d(TAG, "startInSmallWindow");
        Intent tempIntent = new Intent();
        ComponentName cmp = intent.getComponent();
        Bundle bundle = new Bundle();
        bundle.putString("source_package_name", VivoPermissionUtils.OS_PKG);
        bundle.putParcelable("component_name", cmp);
        if (this.mPendingStartUserId == 999) {
            VLog.d(TAG, "startInSmallWindow mirror_type =1");
            bundle.putInt("mirror_type", 1);
        } else {
            bundle.putInt("mirror_type", 0);
        }
        tempIntent.putExtras(bundle);
        tempIntent.putExtra("calling_module", "thirdCalling");
        tempIntent.putExtra("intent", intent);
        tempIntent.setAction("com.vivo.smartmultiwindow.manager_smartmultiwindow_state");
        tempIntent.setPackage("com.vivo.smartmultiwindow");
        try {
            context.startService(tempIntent);
        } catch (Exception exception) {
            VLog.e(TAG, "Unable to start in SmallWindow", exception);
        }
    }

    private void startEventTimer() {
        this.eventTimer = new Timer();
        this.eventTimerTask = new TimerTask() { // from class: com.android.server.wm.ThirdPartyIncomingManager.8
            @Override // java.util.TimerTask, java.lang.Runnable
            public void run() {
                ThirdPartyIncomingManager.this.pushEventData();
                ThirdPartyIncomingManager.this.mNotificationEventDatas.clear();
            }
        };
        this.eventTimer.schedule(this.eventTimerTask, 60000L, 86400000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateEventData(String key, String appName) {
        if (TextUtils.isEmpty(appName)) {
            return;
        }
        if (!this.mEventDatasApp.contains(appName)) {
            this.mEventDatasApp.add(appName);
        }
        String key2 = appName + key;
        if (!this.mNotificationEventDatas.containsKey(key2)) {
            this.mNotificationEventDatas.put(key2, 1);
        } else {
            int value = this.mNotificationEventDatas.get(key2).intValue();
            this.mNotificationEventDatas.put(key2, Integer.valueOf(value + 1));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void pushEventData() {
        Iterator<String> it = this.mEventDatasApp.iterator();
        while (it.hasNext()) {
            String appName = it.next();
            VLog.i(TAG, "EventData  app =" + appName + "exposure = " + this.mNotificationEventDatas.get(appName + EVENT_NOTIFICATION_EXPOSURE) + " reject = " + this.mNotificationEventDatas.get(appName + EVENT_NOTIFICATION_REJECT) + " answer = " + this.mNotificationEventDatas.get(appName + EVENT_NOTIFICATION_ANSWER) + " click = " + this.mNotificationEventDatas.get(appName + EVENT_NOTIFICATION_CLICK) + " slide = " + this.mNotificationEventDatas.get(appName + EVENT_NOTIFICATION_SLIDE));
            pushEventDataToPlatform("F735", "F735|10001", appName, String.valueOf(this.mNotificationEventDatas.get(appName + EVENT_NOTIFICATION_EXPOSURE)));
            pushEventDataToPlatform("F735", "F735|10004", appName, String.valueOf(this.mNotificationEventDatas.get(appName + EVENT_NOTIFICATION_SLIDE)));
            HashMap<String, String> params = new HashMap<>();
            if (TextUtils.isEmpty(appName)) {
                return;
            }
            params.put("appName", appName);
            String rejectStr = String.valueOf(this.mNotificationEventDatas.get(appName + EVENT_NOTIFICATION_REJECT));
            if (!TextUtils.isEmpty(rejectStr)) {
                params.put("reject", rejectStr);
            }
            String answerStr = String.valueOf(this.mNotificationEventDatas.get(appName + EVENT_NOTIFICATION_ANSWER));
            if (!TextUtils.isEmpty(answerStr)) {
                params.put("answer", answerStr);
            }
            try {
                EventTransfer.getInstance().singleEvent("F735", "F735|10003", System.currentTimeMillis(), 0L, params);
            } catch (Exception e) {
                VSlog.w(TAG, "catch exception when transfer event.", e);
            }
        }
    }

    private void pushEventDataToPlatform(String moduleId, String eventId, String appName, String num) {
        if (TextUtils.isEmpty(num) || TextUtils.isEmpty(appName)) {
            return;
        }
        HashMap<String, String> params = new HashMap<>();
        params.put("appName", appName);
        params.put("number", num);
        try {
            EventTransfer.getInstance().singleEvent(moduleId, eventId, System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            VSlog.w(TAG, "catch exception when transfer event.", e);
        }
    }

    static int dipToPx(Context c, int dip) {
        return (int) ((c.getResources().getDisplayMetrics().density * dip) + 0.5f);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendBroadcaseToapp() {
        Intent vivoIntent = new Intent("vivo.intent.action.QQCOMMING");
        VSlog.d(TAG, "send broadcast QQCOMMING");
        vivoIntent.setFlags(16777216);
        this.mContext.sendBroadcastAsUser(vivoIntent, new UserHandle(this.mPendingStartUserId));
    }

    private boolean isSmallWindowSwitchOpen() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), "freeform_float_message_enable", 1, -2) == 1;
    }
}
