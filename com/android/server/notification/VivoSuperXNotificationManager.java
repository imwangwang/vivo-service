package com.android.server.notification;

import android.app.AppGlobals;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.database.ContentObserver;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.Parcelable;
import android.os.Process;
import android.os.UserHandle;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import android.util.FtFeature;
import android.util.Xml;
import com.android.internal.util.FastXmlSerializer;
import com.android.server.display.common.config.LcmContext;
import com.android.server.power.stats.StoreUtils;
import com.android.server.utils.quota.MultiRateLimiter;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.services.vboost.VBoostConstants;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.AESUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoSuperXNotificationManager {
    private static final String ACTION_SUPERX_NOTI_STATE = "android.app.action.SUPERX_STATE";
    private static final String ALL_ASSISTANT_SWITCH = "superx_notification_selector";
    public static final String ASSIST_PKG = "com.vivo.assistant";
    private static final int BASE_TEMPLATE = 4;
    public static final int CHANGERECORD_ERROR_REASON = 2216;
    private static final int CREATE_OPERATION = 0;
    private static final int CUSTOM_TEMPLATE = 7;
    public static final String DELIVERY_SCENE = "DELIVERY";
    public static final int DIRECT_SEND_SMARTAPP = 1024;
    private static final int EMPHASIS_TEMPLATE = 1;
    public static final String FILM_SCENE = "MOVIE";
    public static final int FINISH_DIRECT_FLAG = 65536;
    private static final int FINISH_OPERATION = 2;
    public static final String FLIGHT_SCENE = "FLIGHT";
    public static final String FOCUS_SCENE = "FOCUSMODE";
    public static final int HAVE_END_PHASE_REASON = 2215;
    public static final String HEALTH_SCENE = "HEALTH_REGISTER";
    public static final int INITIALIZATION_REASON = -1;
    public static final int INVALIDAPP_REASON = 2210;
    private static final String ISLAND_NOTIFICATION_EVENTINFO = "island.superx.eventInfo";
    private static final String ISLAND_NOTIFICATION_INFO = "notification.superx.island";
    private static final String ISLAND_NOTIFICATION_INFO_LEFTINFO = "island.superx.leftInfo";
    private static final String ISLAND_NOTIFICATION_INFO_LEFTINFO_INCO = "island.superx.leftInfo.icon";
    private static final String ISLAND_NOTIFICATION_INFO_LEFTTEMPLATE = "island.superx.leftTemplate";
    private static final String ISLAND_NOTIFICATION_INFO_RIGHTINFO = "island.superx.rightInfo";
    private static final String ISLAND_NOTIFICATION_INFO_RIGHTTEMPLATE = "island.superx.rightTemplate";
    public static final String NAVIGATION_SCENE = "NAVIGATION";
    private static final int NAVIGATION_TEMPLATE = 5;
    private static final int NONE = 0;
    public static final int NOTINLIST_REASON = 2208;
    public static final int NOT_ALLOW_ISLAND = 1016;
    public static final int NOT_HAVE_BASEINFO_CONTENT_REASON = 2222;
    public static final int NOT_HAVE_BASEINFO_REASON = 2220;
    public static final int NOT_HAVE_BASEINFO_SUBINFO = 2223;
    public static final int NOT_HAVE_BASEINFO_TITLE_REASON = 2221;
    public static final int NOT_HAVE_INFO_COREINFO_REASON = 2232;
    public static final int NOT_HAVE_INFO_DESCRIBE_REASON = 2231;
    public static final int NOT_HAVE_INFO_IMAGE_REASON = 2233;
    public static final int NOT_HAVE_INFO_REASON = 2230;
    public static final int NOT_HAVE_ISLAND_BUNDLE_REASON = 2218;
    public static final int NOT_HAVE_ISLAND_LEFT_BUNDLE_REASON = 2249;
    public static final int NOT_HAVE_ISLAND_LEFT_ICON_REASON = 2253;
    public static final int NOT_HAVE_ISLAND_LEFT_TEMPLATE_REASON = 2250;
    public static final int NOT_HAVE_ISLAND_RIGHT_BUNDLE_REASON = 2252;
    public static final int NOT_HAVE_ISLAND_RIGHT_TEMPLATE_REASON = 2251;
    public static final int NOT_HAVE_NAVIGATION_ICON_REASON = 2254;
    public static final int NOT_HAVE_NAVIGATION_MESSAGE_REASON = 2255;
    public static final int NOT_HAVE_NUM_NODE_ICON = 2234;
    public static final int NOT_HAVE_OPERATION_REASON = 2214;
    public static final int NOT_HAVE_PROGRESS = 2235;
    public static final int NOT_HAVE_SCENE_REASON = 2212;
    public static final int NOT_HAVE_SHORTINFO_COREINFO_REASON = 2242;
    public static final int NOT_HAVE_SHORTINFO_DESCRIBE_REASON = 2243;
    public static final int NOT_HAVE_SHORTINFO_IMAGECLICK_REASON = 2239;
    public static final int NOT_HAVE_SHORTINFO_IMAGE_REASON = 2241;
    public static final int NOT_HAVE_SHORTINFO_REASON = 2240;
    public static final int NOT_HAVE_SYMMETRIC_LEFTMAIN_REASON = 2244;
    public static final int NOT_HAVE_SYMMETRIC_LEFTSUB_REASON = 2246;
    public static final int NOT_HAVE_SYMMETRIC_MIDMAINTYPE_REASON = 2248;
    public static final int NOT_HAVE_SYMMETRIC_RIGHTMAIN_REASON = 2245;
    public static final int NOT_HAVE_SYMMETRIC_RIGHTSUB_REASON = 2247;
    public static final int NOT_HAVE_TEMPLATE_REASON = 2213;
    public static final int OVERSPEED_REASON = 2207;
    private static final String PREFIX_SCENE = "superx_scene_";
    private static final int PROGRESS_TEMPLATE = 2;
    public static final int SCENE_CLOSE_REASON = 2211;
    public static final int SUCCESS_REASON = 0;
    private static final String SUPERX_NOTIFICATION_BASE_INFO = "notification.superx.baseInfos";
    private static final String SUPERX_NOTIFICATION_BASE_INFO_CLICKRESP = "notification.superx.baseInfos.subInfoClickResp";
    private static final String SUPERX_NOTIFICATION_BASE_INFO_CLICKRESPLIST = "notification.superx.baseInfos.subInfoClickRespList";
    private static final String SUPERX_NOTIFICATION_BASE_INFO_CONTENT = "notification.superx.baseInfos.content";
    private static final String SUPERX_NOTIFICATION_BASE_INFO_ICON = "notification.superx.baseInfos.icon";
    private static final String SUPERX_NOTIFICATION_BASE_INFO_SUBIMAGE = "notification.superx.baseInfos.subImage";
    private static final String SUPERX_NOTIFICATION_BASE_INFO_SUBIMAGELIST = "notification.superx.baseInfos.subImageList";
    private static final String SUPERX_NOTIFICATION_BASE_INFO_SUBINFO = "notification.superx.baseInfos.subInfo";
    private static final String SUPERX_NOTIFICATION_BASE_INFO_TITLE = "notification.superx.baseInfos.title";
    private static final String SUPERX_NOTIFICATION_CAPSULE = "notification.superx.capsule";
    private static final String SUPERX_NOTIFICATION_CAPSULE_ICON = "notification.superx.capsule.icon";
    private static final String SUPERX_NOTIFICATION_CHANGEDRECORD = "notification.superx.changedRecord";
    private static final String SUPERX_NOTIFICATION_CLICKRESP = "notification.superx.clickResp";
    private static final String SUPERX_NOTIFICATION_INDICATORICON = "notification.superx.infos.indicatorIcon";
    private static final String SUPERX_NOTIFICATION_INFO = "notification.superx.infos";
    private static final String SUPERX_NOTIFICATION_INFO_CLICKRESP = "notification.superx.infos.imageClickResp";
    private static final String SUPERX_NOTIFICATION_INFO_COREINFO = "notification.superx.infos.coreInfo";
    private static final String SUPERX_NOTIFICATION_INFO_DESCRIBE = "notification.superx.infos.describe";
    private static final String SUPERX_NOTIFICATION_INFO_IMAGE = "notification.superx.infos.image";
    private static final String SUPERX_NOTIFICATION_KEEPDURATION = "notification.superx.keepDuration";
    private static final String SUPERX_NOTIFICATION_LEFTMAIN = "notification.superx.infos.leftMain";
    private static final String SUPERX_NOTIFICATION_LEFTSUB = "notification.superx.infos.leftSub";
    private static final String SUPERX_NOTIFICATION_MIDMAINTYPE = "notification.superx.infos.midMainType";
    private static final String SUPERX_NOTIFICATION_NAVICON = "notification.superx.infos.navIcon";
    private static final String SUPERX_NOTIFICATION_NAVMSG = "notification.superx.infos.navMsg";
    private static final String SUPERX_NOTIFICATION_NODE_ICON = "notification.superx.infos.nodeIcon";
    private static final String SUPERX_NOTIFICATION_OPERATION = "notification.superx.operation";
    private static final String SUPERX_NOTIFICATION_PROGRESS = "notification.superx.infos.progress";
    private static final String SUPERX_NOTIFICATION_RIGHTMAIN = "notification.superx.infos.rightMain";
    private static final String SUPERX_NOTIFICATION_RIGHTSUB = "notification.superx.infos.rightSub";
    private static final String SUPERX_NOTIFICATION_SCENE = "notification.superx.scene";
    private static final String SUPERX_NOTIFICATION_SHORTINFO_CLICKRESP = "notification.superx.shortInfos.imageClickResp";
    private static final String SUPERX_NOTIFICATION_SHORTINFO_COREINFO = "notification.superx.shortInfos.coreInfoShort";
    private static final String SUPERX_NOTIFICATION_SHORTINFO_DESCRIBE = "notification.superx.shortInfos.describeShort";
    private static final String SUPERX_NOTIFICATION_SHORTINFO_ICON = "notification.superx.shortInfos.icon";
    private static final String SUPERX_NOTIFICATION_SHORTINFO_IMAGE = "notification.superx.shortInfos.image";
    private static final String SUPERX_NOTIFICATION_SHORTINFO_ORIGINIMAGE = "notification.superx.shortInfos.OriginBImage";
    private static final String SUPERX_NOTIFICATION_SHORT_INFO = "notification.superx.shortInfos";
    private static final String SUPERX_NOTIFICATION_SHOWNOTIFY = "notification.superx.showNotify";
    private static final String SUPERX_NOTIFICATION_TEMPLATE = "notification.superx.template";
    private static final String SUPERX_STATE = "SUPERX_STATE";
    public static final int SUPPORT_SUPERX_SETTINGS_VERSION = 2;
    private static final int SYMMETRIC_TEMPLATE = 3;
    public static final String TAG = "superx_notification_tag";
    private static final String TAG_ITEM_TEXT = "text";
    private static final String TAG_SUPERX_POLICY = "superx-policy";
    public static final String TAKEOUT_SCENE = "TAKEOUT";
    public static final String TAXI_SCENE = "TAXI";
    public static final String TRAIN_SCENE = "TRAIN";
    private static final int UNKNOWN = -1;
    private static final int UPDATE_OPERATION = 1;
    public static final int USERREMOVE_REASON = 2209;
    private static final String filePath = "/data/bbkcore/vivo_superx_info_list.xml";
    private final int FLAG_DISPLAY;
    private String SETTINGS_ASSISTANT_PROVIDER;
    private final int SUPPORT_LOAD_VERSION;
    private int SWITCH_ALL;
    private int SWITCH_ASSISTANT;
    private int SWITCH_SUPERX;
    private Context mContext;
    private Handler mHandler;
    private List<String> mIslandPkgs;
    private Runnable mSaveSuperXInfoRunnable;
    private Uri mSuperXSoundUri;
    private boolean mSupportSuperX;
    int mVersionCode;
    private IVivoNotificationManagerService mVivoNotificationManagerService;
    private XmlHelper mXmlHelper;
    private MultiRateLimiter multiRateLimiter;
    private static final MultiRateLimiter.RateLimit[] OriginNotificationLimiter = {MultiRateLimiter.RateLimit.create(10, Duration.ofMinutes(5)), MultiRateLimiter.RateLimit.create(60, Duration.ofMinutes(60))};
    private static String TAG_ITEM = "item";
    private static String ATTR_SCENE_NAME = "scene_name";
    private static String ATTR_SCENE_SWITCH = "scene_switch";
    private static String ATTR_PKGS_NAME = "pkgs_name";
    private static String ATTR_PKGS_SWITCH = "pkgs_switch";
    final Object mSuperXNotiLock = new Object();
    private String SUPERX_STATUS_CHANGED = "vivo.intent.action.SUPERX_STATUS_CHANGED";
    private final String[] mDefault_scene = {HEALTH_SCENE, TRAIN_SCENE, DELIVERY_SCENE, FLIGHT_SCENE, NAVIGATION_SCENE, FILM_SCENE, TAXI_SCENE, TAKEOUT_SCENE, FOCUS_SCENE};
    private final ArrayList<Integer> mDefaultTemplateList = new ArrayList<>();
    private ArrayMap<String, Boolean> mDefault_map = new ArrayMap<>();
    private final String[] mCoreTemplateList = {SUPERX_NOTIFICATION_OPERATION, SUPERX_NOTIFICATION_SCENE, SUPERX_NOTIFICATION_TEMPLATE, SUPERX_NOTIFICATION_BASE_INFO, SUPERX_NOTIFICATION_CLICKRESP, SUPERX_NOTIFICATION_SHORT_INFO, SUPERX_NOTIFICATION_INFO, SUPERX_NOTIFICATION_CAPSULE, SUPERX_NOTIFICATION_SHOWNOTIFY, SUPERX_NOTIFICATION_KEEPDURATION, SUPERX_NOTIFICATION_CHANGEDRECORD, ISLAND_NOTIFICATION_INFO};
    String[] mAllowPackages = {ASSIST_PKG, "com.eg.android.AlipayGphone", "com.vivo.pushservice"};
    int[] mTemplates = {1, 2, 3, 4, 5, 7};
    public long ONE_HOUR_MILLIS = StoreUtils.MILLIS_PER_HOUR;
    public long SUPERX_NEXT_REMOVE_TIME = (long) (this.ONE_HOUR_MILLIS * 2.5d);
    public long SUPERX_LONGEST_REMOVE_TIME = this.ONE_HOUR_MILLIS * 8;
    private ArrayMap<String, SceneInfo> mDefaultStatus = new ArrayMap<>();
    private ArrayMap<String, SceneInfo> mSceneStatus = new ArrayMap<>();
    private ArrayMap<String, ArrayMap<String, Boolean>> mAllowAppSupportSuperXNoti = new ArrayMap<>();
    private ArrayMap<String, SuperXRecord> mCurrentNotiStatus = new ArrayMap<>();
    private ArraySet<String> mManualDeleteList = new ArraySet<>();
    private boolean mSuperXSoundSwitch = true;
    private int mSuperXVersion = -1;
    private boolean IS_VOS = "vos".equals(FtBuild.getOsName());

    public VivoSuperXNotificationManager(IVivoNotificationManagerService vivoNotificationManagerService, Context context, Handler handler) {
        this.mSupportSuperX = FtFeature.isFeatureSupport("vivo.opt.notification.superx") && !this.IS_VOS;
        this.SUPPORT_LOAD_VERSION = 9;
        this.mVersionCode = 9;
        this.mIslandPkgs = new ArrayList();
        this.FLAG_DISPLAY = 16777216;
        this.SETTINGS_ASSISTANT_PROVIDER = "com.vivo.assistant.switchstateprovider";
        this.mSaveSuperXInfoRunnable = new Runnable() { // from class: com.android.server.notification.VivoSuperXNotificationManager.1
            @Override // java.lang.Runnable
            public void run() throws IllegalStateException, IOException, IllegalArgumentException {
                if (VivoSuperXNotificationManager.this.IS_VOS || VivoSuperXNotificationManager.this.mXmlHelper == null) {
                    return;
                }
                ArrayMap<String, List<ContentValues>> infosMap = VivoSuperXNotificationManager.this.convertMapToContentValue(VivoSuperXNotificationManager.this.mSceneStatus);
                VivoSuperXNotificationManager.this.mXmlHelper.storeXml(VivoSuperXNotificationManager.TAG_SUPERX_POLICY, infosMap);
            }
        };
        this.SWITCH_SUPERX = 0;
        this.SWITCH_ASSISTANT = 1;
        this.SWITCH_ALL = 2;
        if (!this.IS_VOS) {
            for (String scene : this.mDefault_scene) {
                this.mDefault_map.put(scene, true);
            }
            for (int template : this.mTemplates) {
                this.mDefaultTemplateList.add(Integer.valueOf(template));
            }
            this.mVivoNotificationManagerService = vivoNotificationManagerService;
            this.multiRateLimiter = new MultiRateLimiter.Builder(context).addRateLimits(OriginNotificationLimiter).build();
            this.mContext = context;
            this.mHandler = handler;
            this.mXmlHelper = new XmlHelper(filePath);
            init();
        }
    }

    private void init() {
        try {
            ApplicationInfo appInfo = AppGlobals.getPackageManager().getApplicationInfo(ASSIST_PKG, 128L, UserHandle.getCallingUserId());
            Bundle metaData = appInfo.metaData;
            this.mVersionCode = metaData.getInt("vivo.assistant.support.vcorent.code");
        } catch (Exception e) {
            VSlog.d(TAG, "init VersionCode error ", e);
        }
        SettingsObserver observer = new SettingsObserver(this.mHandler);
        observer.observe();
        synchronized (this.mSuperXNotiLock) {
            ArrayMap<String, Boolean> assist_map = new ArrayMap<>();
            for (String scene : this.mDefault_scene) {
                SceneInfo iniInfo = new SceneInfo();
                iniInfo.mSceneName = scene;
                iniInfo.mSceneSwitch = true;
                this.mDefaultStatus.put(scene, iniInfo);
            }
            for (String pkg : this.mAllowPackages) {
                if (pkg.equals(ASSIST_PKG)) {
                    assist_map.put(FILM_SCENE, true);
                    this.mAllowAppSupportSuperXNoti.put(pkg, assist_map);
                } else {
                    this.mAllowAppSupportSuperXNoti.put(pkg, this.mDefault_map);
                }
            }
        }
        String uri = Settings.System.getString(this.mContext.getContentResolver(), "vivo_superx_a_sound");
        if (!TextUtils.isEmpty(uri)) {
            this.mSuperXSoundUri = Uri.parse(uri);
        }
        if (this.mVersionCode >= 9) {
            initSuperXData();
        }
        VSlog.d(TAG, "init VersionCode " + this.mVersionCode);
    }

    public boolean isRemoveDirect(Bundle extras, int result) {
        int operation = extras.getInt(SUPERX_NOTIFICATION_OPERATION, -1);
        if (result == 2211 || result == 65536) {
            return true;
        }
        if (operation != 0 || extras.getBoolean(SUPERX_NOTIFICATION_SHOWNOTIFY, true)) {
            return result != 0 && (operation == 1 || operation == 2);
        }
        return true;
    }

    public void noteEvent(int userId, String packageName, String key) {
        this.multiRateLimiter.noteEvent(userId, packageName, key);
    }

    public boolean isWithinSet(int userId, String packageName, String key) {
        return this.multiRateLimiter.isWithinQuota(userId, packageName, key);
    }

    public boolean isSuperXNotification(NotificationRecord record) {
        if (record == null) {
            return false;
        }
        StatusBarNotification sbn = record.getSbn();
        return isSuperXNotification(sbn);
    }

    public boolean isSuperXNotification(StatusBarNotification sbn) {
        if (this.IS_VOS || sbn == null) {
            return false;
        }
        Notification notification = sbn.getNotification();
        Bundle extras = notification.extras;
        return (extras.getInt(SUPERX_NOTIFICATION_OPERATION, -1) == -1 && extras.getBundle(SUPERX_NOTIFICATION_INFO) == null) ? false : true;
    }

    /* JADX WARN: Removed duplicated region for block: B:148:0x02da  */
    /* JADX WARN: Removed duplicated region for block: B:183:0x03d0  */
    /* JADX WARN: Removed duplicated region for block: B:299:0x0332 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:32:0x00ec  */
    /* JADX WARN: Unreachable blocks removed: 2, instructions: 14 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int isValidSuperXNotification(com.android.server.notification.NotificationRecord r43, boolean r44) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 1545
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.notification.VivoSuperXNotificationManager.isValidSuperXNotification(com.android.server.notification.NotificationRecord, boolean):int");
    }

    private long getActualRemoveTime(long longestRemoveTime, long currentTime, boolean isSystemApp) {
        if (isSystemApp || longestRemoveTime <= currentTime) {
            return 0L;
        }
        return longestRemoveTime - currentTime;
    }

    private Notification setSuperDuration(Notification notification, long afterTimeout, boolean isSystemApp, boolean isFinishPhase) {
        Notification.Builder builder = Notification.Builder.recoverBuilder(this.mContext, notification);
        if (isSystemApp && !isFinishPhase) {
            return builder.setFlag(32, true).build();
        }
        long actualTimeout = afterTimeout;
        long oldTimeOutAfter = notification.getTimeoutAfter();
        if (oldTimeOutAfter > 0 && oldTimeOutAfter < afterTimeout) {
            actualTimeout = oldTimeOutAfter;
        }
        if (actualTimeout > 0 && actualTimeout != oldTimeOutAfter) {
            builder.setTimeoutAfter(actualTimeout);
        }
        return builder.setFlag(32, true).build();
    }

    public void handleRemove(int userId, String packageName, NotificationRecord notificationRecord, int reason) throws Throwable {
        if (!this.IS_VOS && isSuperXNotification(notificationRecord)) {
            Notification notification = notificationRecord.getSbn().getNotification();
            Bundle extras = notification.extras;
            long removTime = (notificationRecord.getLongestRemoveTime() + this.ONE_HOUR_MILLIS) - System.currentTimeMillis();
            long shouldRemovTime = removTime > 0 ? removTime : this.ONE_HOUR_MILLIS;
            String tag = notificationRecord.getSbn().getTag() == null ? "null" : notificationRecord.getSbn().getTag();
            boolean islandNotify = extras.getBoolean("notification.superx.islandNotify", false);
            final String key = Key(packageName, notificationRecord.getSbn().getId(), tag, islandNotify ? "LANDSCENE" : extras.getString(SUPERX_NOTIFICATION_SCENE, "NONE"));
            synchronized (this.mSuperXNotiLock) {
                try {
                    try {
                    } catch (Throwable th) {
                        th = th;
                    }
                    try {
                        this.multiRateLimiter.removeTargetTag(userId, packageName, notificationRecord.getKey());
                        if (reason == 2) {
                            this.mManualDeleteList.add(key);
                            this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.notification.VivoSuperXNotificationManager$$ExternalSyntheticLambda0
                                @Override // java.lang.Runnable
                                public final void run() {
                                    this.f$0.lambda$handleRemove$0(key);
                                }
                            }, shouldRemovTime);
                        }
                        this.mCurrentNotiStatus.remove(key);
                    } catch (Throwable th2) {
                        th = th2;
                        throw th;
                    }
                } catch (Throwable th3) {
                    th = th3;
                    throw th;
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleRemove$0(String key) {
        synchronized (this.mSuperXNotiLock) {
            this.mManualDeleteList.remove(key);
        }
    }

    public String Key(String pkg, int id, String tag, String Screen) {
        return pkg + "|" + id + "|" + tag + "|" + Screen;
    }

    public void onClearInfo(StatusBarNotification sbn) {
        Notification n = sbn.getNotification();
        Bundle modifiedExtras = n.extras;
        for (String coreTemplate : this.mCoreTemplateList) {
            modifiedExtras.remove(coreTemplate);
        }
        n.extras = modifiedExtras;
    }

    public boolean isRemoveDueTimeout(NotificationRecord record, long currentTime) {
        StatusBarNotification sbn = record.getSbn();
        Notification notification = record.getNotification();
        Bundle extras = notification.extras;
        String tag = sbn.getTag() == null ? "null" : sbn.getTag();
        boolean result = true;
        String key = Key(sbn.getPackageName(), sbn.getId(), tag, extras.getString(SUPERX_NOTIFICATION_SCENE, "NONE"));
        synchronized (this.mSuperXNotiLock) {
            for (Map.Entry<String, SuperXRecord> entry : this.mCurrentNotiStatus.entrySet()) {
                if (entry.getKey().equals(key) && record.getSbn().getPostTime() + notification.getTimeoutAfter() > currentTime) {
                    result = false;
                }
            }
        }
        return result;
    }

    class SuperXRecord {
        int changedRecord;
        String key;
        long longestRemoveTime;
        NotificationRecord notificationRecord;
        int status;

        SuperXRecord(NotificationRecord notificationRecord, int changedRecord) {
            this.longestRemoveTime = 0L;
            this.notificationRecord = notificationRecord;
            this.longestRemoveTime = notificationRecord.getSbn().getPostTime() + VivoSuperXNotificationManager.this.SUPERX_LONGEST_REMOVE_TIME;
            this.changedRecord = changedRecord;
        }

        public void setChangedRecord(int changedRecord) {
            this.changedRecord = changedRecord;
        }

        public int getChangedRecord() {
            return this.changedRecord;
        }

        public long getLongestRemoveTime() {
            return this.longestRemoveTime;
        }

        public void setStatus(int status) {
            this.status = status;
        }

        public int getStatus() {
            return this.status;
        }

        public void setKey(String key) {
            this.key = key;
        }

        public String getKey() {
            return this.key;
        }

        public void setRecord(NotificationRecord notificationRecord) {
            this.notificationRecord = notificationRecord;
        }

        public NotificationRecord getRecord() {
            return this.notificationRecord;
        }

        public boolean equals(SuperXRecord superXRecord) {
            if (superXRecord.getKey() == null && getKey() == null) {
                return true;
            }
            return getKey() != null && getKey().equals(superXRecord.getKey());
        }
    }

    private final class SettingsObserver extends ContentObserver {
        String STRING_SCENE_SWITCH;
        Uri URI_ASSIST_THREAD;
        Uri URI_SCENE_SWITCH;
        private final Uri URI_SUPERX_SOUND_SWITCH;
        boolean threadStart;

        SettingsObserver(Handler handler) {
            super(handler);
            this.URI_ASSIST_THREAD = Uri.parse("content://com.vivo.assistant.switchstateprovider/switchstate/service");
            this.URI_SCENE_SWITCH = Uri.parse("content://com.vivo.assistant.switchstateprovider/switchstate/coreNt/scene");
            this.URI_SUPERX_SOUND_SWITCH = Settings.System.getUriFor("superx_sound_selector");
            this.STRING_SCENE_SWITCH = this.URI_SCENE_SWITCH.toString();
            this.threadStart = false;
        }

        void observe() {
            ContentResolver resolver = VivoSuperXNotificationManager.this.mContext.getContentResolver();
            if (VivoSuperXNotificationManager.this.mVersionCode < 9) {
                resolver.registerContentObserver(this.URI_ASSIST_THREAD, false, this, -1);
                resolver.registerContentObserver(this.URI_SCENE_SWITCH, true, this, -1);
            }
            resolver.registerContentObserver(this.URI_SUPERX_SOUND_SWITCH, false, this, -1);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri, int userId) {
            update(uri);
        }

        public void update(Uri uri) {
            String jsonString;
            String uri_string = uri.toString();
            synchronized (VivoSuperXNotificationManager.this.mSuperXNotiLock) {
                ContentResolver resolver = VivoSuperXNotificationManager.this.mContext.getContentResolver();
                boolean z = true;
                if (this.URI_ASSIST_THREAD.equals(uri)) {
                    ArrayMap<String, ArrayMap<String, Boolean>> pkgInfosList = new ArrayMap<>();
                    this.threadStart = true;
                    Bundle data = null;
                    try {
                        Bundle bundle_version = resolver.call(VivoSuperXNotificationManager.this.SETTINGS_ASSISTANT_PROVIDER, "queryVersion", (String) null, (Bundle) null);
                        if (bundle_version != null) {
                            VivoSuperXNotificationManager.this.mSuperXVersion = bundle_version.getInt("version");
                        }
                        data = resolver.call(VivoSuperXNotificationManager.this.SETTINGS_ASSISTANT_PROVIDER, "queryCoreNt", String.valueOf(VivoSuperXNotificationManager.this.mSuperXVersion), (Bundle) null);
                    } catch (Exception e) {
                        VSlog.d(VivoSuperXNotificationManager.TAG, "ContentResolver call have error, still execute after 100ms");
                    }
                    VSlog.d(VivoSuperXNotificationManager.TAG, "Assist package mVersion " + VivoSuperXNotificationManager.this.mSuperXVersion);
                    if (data != null) {
                        try {
                            String jsonString2 = data.getString("switchState");
                            VivoSuperXNotificationManager.this.mSceneStatus = new ArrayMap();
                            if (jsonString2 != null) {
                                JSONArray jsonArray = new JSONArray(jsonString2);
                                for (int i = 0; i < jsonArray.length(); i++) {
                                    JSONObject jsonObject = jsonArray.getJSONObject(i);
                                    String key = jsonObject.getString("key");
                                    boolean value = "true".equals(jsonObject.getString(LcmContext.LCM_JSON_VALUE_OBJ));
                                    VivoSuperXNotificationManager.this.handlePkgInfos(VivoSuperXNotificationManager.this.handleSceneState(key, value), jsonObject, pkgInfosList);
                                }
                            }
                        } catch (JSONException e2) {
                            VSlog.e(VivoSuperXNotificationManager.TAG, "From AssistThread Data Exception", e2);
                        }
                    }
                    if (pkgInfosList.size() != 0) {
                        for (Map.Entry<String, ArrayMap<String, Boolean>> entry : pkgInfosList.entrySet()) {
                            VivoSuperXNotificationManager.this.mAllowAppSupportSuperXNoti.put(entry.getKey(), entry.getValue());
                        }
                    }
                } else if (uri_string.contains(this.STRING_SCENE_SWITCH) && this.threadStart) {
                    Bundle bundle = new Bundle();
                    String keyName = uri.toString().replace("content://com.vivo.assistant.switchstateprovider/switchstate/coreNt/scene/", "");
                    String[] keyNames = {keyName};
                    bundle.putStringArray("keyNames", keyNames);
                    Bundle data2 = null;
                    try {
                        data2 = resolver.call(VivoSuperXNotificationManager.this.SETTINGS_ASSISTANT_PROVIDER, "queryCoreNtItems", (String) null, bundle);
                    } catch (Exception e3) {
                        VSlog.e(VivoSuperXNotificationManager.TAG, "ASSIST_THREAD have some question", e3);
                    }
                    if (data2 != null && (jsonString = data2.getString("switchState")) != null) {
                        try {
                            JSONObject jsonObject2 = new JSONArray(jsonString).getJSONObject(0);
                            String key2 = jsonObject2.getString("key");
                            boolean value2 = "true".equals(jsonObject2.getString(LcmContext.LCM_JSON_VALUE_OBJ));
                            VivoSuperXNotificationManager.this.handleSceneState(key2, value2);
                        } catch (JSONException e4) {
                            VSlog.d(VivoSuperXNotificationManager.TAG, "From Watch Data Exception " + e4.toString());
                        }
                    }
                } else if (this.URI_SUPERX_SOUND_SWITCH.equals(uri)) {
                    VivoSuperXNotificationManager vivoSuperXNotificationManager = VivoSuperXNotificationManager.this;
                    if (Settings.System.getIntForUser(VivoSuperXNotificationManager.this.mContext.getContentResolver(), "superx_sound_selector", 0, -2) == 0) {
                        z = false;
                    }
                    vivoSuperXNotificationManager.mSuperXSoundSwitch = z;
                }
            }
            VivoSuperXNotificationManager.this.removeSuperXNotiIfNeedLocked();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlePkgInfos(String scene, JSONObject jsonObject, ArrayMap<String, ArrayMap<String, Boolean>> pkgMap) throws JSONException {
        try {
            if (this.mSuperXVersion < 2) {
                return;
            }
            String pkgInfos = jsonObject.getString("pkgInfos");
            JSONArray jsonArray = new JSONArray(pkgInfos);
            ArrayMap<String, Boolean> scenes = new ArrayMap<>();
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject jsonInfos = jsonArray.getJSONObject(i);
                String pkgName = jsonInfos.getString(VBoostConstants.BUNDLE_KEY_PKG_NAME);
                boolean value = "true".equals(jsonInfos.getString(LcmContext.LCM_JSON_VALUE_OBJ));
                VSlog.d(TAG, "handle PkgInfos pkgName " + pkgName + " scene " + scene);
                if (pkgMap.containsKey(pkgName)) {
                    scenes = pkgMap.get(pkgName);
                }
                scenes.put(scene, Boolean.valueOf(value));
                pkgMap.put(pkgName, scenes);
            }
        } catch (JSONException e) {
            VSlog.d(TAG, "handle jsonInfos have wrong " + e.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String handleSceneState(String scene, boolean value) {
        String result = scene;
        SceneInfo si = new SceneInfo();
        si.mSceneName = scene;
        si.mSceneSwitch = Boolean.valueOf(value);
        synchronized (this.mSuperXNotiLock) {
            if (scene.equals("superx_train_notification")) {
                this.mSceneStatus.put(TRAIN_SCENE, si);
            } else if (scene.equals("superx_flight_notification")) {
                this.mSceneStatus.put(FLIGHT_SCENE, si);
            } else if (scene.equals("superx_express_notification")) {
                this.mSceneStatus.put(DELIVERY_SCENE, si);
            } else if (scene.equals("superx_bdwc_notification")) {
                this.mSceneStatus.put(NAVIGATION_SCENE, si);
            } else if (scene.equals("superx_notification_com_eg_android_alipaygphone")) {
                this.mSceneStatus.put(HEALTH_SCENE, si);
            } else if (scene.equals("superx_film_notification")) {
                this.mSceneStatus.put(FILM_SCENE, si);
            } else if (scene.startsWith(PREFIX_SCENE)) {
                String[] scene_split = scene.split(PREFIX_SCENE);
                result = scene_split[scene_split.length - 1];
                this.mSceneStatus.put(result, si);
            }
        }
        return result;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeSuperXNotiIfNeedLocked() {
        synchronized (this.mSuperXNotiLock) {
            for (int i = this.mCurrentNotiStatus.size() - 1; i >= 0; i--) {
                SuperXRecord superXRecord = this.mCurrentNotiStatus.valueAt(i);
                NotificationRecord r = superXRecord.getRecord();
                if (r != null) {
                    StatusBarNotification sbn = r.getSbn();
                    Notification notification = r.getNotification();
                    Bundle extras = notification.extras;
                    String scene = extras.getString(SUPERX_NOTIFICATION_SCENE, "NONE");
                    String tag = sbn.getTag() == null ? "null" : sbn.getTag();
                    boolean isSceneClose = false;
                    if (this.mSceneStatus.containsKey(scene)) {
                        SceneInfo sceneInfo = this.mSceneStatus.get(scene);
                        isSceneClose = !sceneInfo.mSceneSwitch.booleanValue();
                    }
                    boolean isAllSceneClose = false;
                    if (this.mSceneStatus.containsKey(ALL_ASSISTANT_SWITCH)) {
                        SceneInfo allInfo = this.mSceneStatus.get(ALL_ASSISTANT_SWITCH);
                        isAllSceneClose = !allInfo.mSceneSwitch.booleanValue();
                    }
                    if (isSceneClose || isAllSceneClose) {
                        this.mCurrentNotiStatus.remove(Key(sbn.getPackageName(), sbn.getId(), tag, scene));
                        this.mVivoNotificationManagerService.cancelNotificationInternal(r, 8);
                    }
                }
            }
        }
    }

    public ArrayList<String> getActiveSuperXKeys() {
        ArrayList<String> result = new ArrayList<>();
        synchronized (this.mSuperXNotiLock) {
            for (Map.Entry<String, SuperXRecord> entry : this.mCurrentNotiStatus.entrySet()) {
                NotificationRecord nr = entry.getValue().getRecord();
                result.add(nr.getSbn().getKey());
            }
        }
        return result;
    }

    private boolean shouldCopyInfo(Bundle origin, Bundle after, String key) {
        if (origin == null || after == null) {
            return false;
        }
        if (!key.equals(SUPERX_NOTIFICATION_NODE_ICON) && !key.equals(SUPERX_NOTIFICATION_BASE_INFO_SUBIMAGELIST) && !key.equals(SUPERX_NOTIFICATION_BASE_INFO_CLICKRESPLIST)) {
            return origin.getParcelable(key) != null && after.getParcelable(key) == null;
        }
        ArrayList<Parcelable> originList = origin.getParcelableArrayList(key);
        ArrayList<Parcelable> afterList = after.getParcelableArrayList(key);
        if (originList == null || originList.size() < 0) {
            return false;
        }
        return afterList == null || (afterList != null && afterList.size() == 0);
    }

    private Bundle handleSuperXNotiImage(Bundle extras, String superXKey, int template) throws Throwable {
        Bundle ORIGIN_SHORT_INFO;
        Bundle afterBundle;
        Bundle ORIGIN_CAPSULT_INFO;
        Bundle UPDATE_SHORT_INFO;
        Bundle UPDATE_NOTI_INFO;
        Bundle UPDATE_CAPSULT_INFO;
        boolean isSubInfoInherited;
        Bundle afterBundle2;
        ArrayList<Bundle> ORIGININFOS;
        boolean shouldReplace;
        boolean shouldReplace2;
        if (template != 1 && template != 2) {
            return extras;
        }
        boolean isSubInfoInherited2 = true;
        synchronized (this.mSuperXNotiLock) {
            try {
                NotificationRecord nr = this.mCurrentNotiStatus.get(superXKey).getRecord();
                if (nr != null) {
                    Notification notification = nr.getNotification();
                    Bundle ORIGIN_EXTRAS = notification.extras;
                    if (ORIGIN_EXTRAS.getInt(SUPERX_NOTIFICATION_TEMPLATE, -1) != template) {
                        return extras;
                    }
                    Bundle ORIGIN_BASE_INFO = ORIGIN_EXTRAS.getBundle(SUPERX_NOTIFICATION_BASE_INFO);
                    Bundle UPDATE_BASE_INFO = extras.getBundle(SUPERX_NOTIFICATION_BASE_INFO);
                    int ORIGIN_SUBINFO = ORIGIN_BASE_INFO.getInt(SUPERX_NOTIFICATION_BASE_INFO_SUBINFO, 0);
                    int UPDATE_SUBINFO = UPDATE_BASE_INFO.getInt(SUPERX_NOTIFICATION_BASE_INFO_SUBINFO, 0);
                    if (ORIGIN_SUBINFO != UPDATE_SUBINFO) {
                        isSubInfoInherited2 = false;
                    } else if (UPDATE_SUBINFO != 3 && UPDATE_SUBINFO != 4) {
                        isSubInfoInherited2 = false;
                    }
                    try {
                        ORIGIN_SHORT_INFO = ORIGIN_EXTRAS.getBundle(SUPERX_NOTIFICATION_SHORT_INFO);
                        afterBundle = ORIGIN_EXTRAS.getBundle(SUPERX_NOTIFICATION_INFO);
                        ORIGIN_CAPSULT_INFO = ORIGIN_EXTRAS.getBundle(SUPERX_NOTIFICATION_CAPSULE);
                        UPDATE_SHORT_INFO = extras.getBundle(SUPERX_NOTIFICATION_SHORT_INFO);
                        UPDATE_NOTI_INFO = extras.getBundle(SUPERX_NOTIFICATION_INFO);
                        UPDATE_CAPSULT_INFO = extras.getBundle(SUPERX_NOTIFICATION_CAPSULE);
                        isSubInfoInherited = isSubInfoInherited2;
                    } catch (Throwable th) {
                        th = th;
                    }
                    try {
                        ArrayList<Bundle> ORIGININFOS2 = new ArrayList<>(Arrays.asList(ORIGIN_BASE_INFO, ORIGIN_SHORT_INFO, afterBundle, ORIGIN_CAPSULT_INFO, ORIGIN_EXTRAS));
                        ArrayList<Bundle> UPDATEINFOS = new ArrayList<>(Arrays.asList(UPDATE_BASE_INFO, UPDATE_SHORT_INFO, UPDATE_NOTI_INFO, UPDATE_CAPSULT_INFO, extras));
                        ArrayMap<String, Integer> KEY_PI = new ArrayMap<>();
                        ArrayMap<String, Integer> KEY_IMG = new ArrayMap<>();
                        KEY_PI.put(SUPERX_NOTIFICATION_BASE_INFO_CLICKRESP, Integer.valueOf(ORIGININFOS2.indexOf(ORIGIN_BASE_INFO)));
                        KEY_PI.put(SUPERX_NOTIFICATION_BASE_INFO_CLICKRESPLIST, Integer.valueOf(ORIGININFOS2.indexOf(ORIGIN_BASE_INFO)));
                        KEY_PI.put(SUPERX_NOTIFICATION_SHORTINFO_CLICKRESP, Integer.valueOf(ORIGININFOS2.indexOf(ORIGIN_SHORT_INFO)));
                        KEY_PI.put(SUPERX_NOTIFICATION_CLICKRESP, Integer.valueOf(ORIGININFOS2.indexOf(ORIGIN_EXTRAS)));
                        KEY_IMG.put(SUPERX_NOTIFICATION_BASE_INFO_SUBIMAGE, Integer.valueOf(ORIGININFOS2.indexOf(ORIGIN_BASE_INFO)));
                        KEY_IMG.put(SUPERX_NOTIFICATION_BASE_INFO_ICON, Integer.valueOf(ORIGININFOS2.indexOf(ORIGIN_BASE_INFO)));
                        KEY_IMG.put(SUPERX_NOTIFICATION_BASE_INFO_SUBIMAGELIST, Integer.valueOf(ORIGININFOS2.indexOf(ORIGIN_BASE_INFO)));
                        KEY_IMG.put(SUPERX_NOTIFICATION_SHORTINFO_IMAGE, Integer.valueOf(ORIGININFOS2.indexOf(ORIGIN_SHORT_INFO)));
                        KEY_IMG.put(SUPERX_NOTIFICATION_SHORTINFO_ICON, Integer.valueOf(ORIGININFOS2.indexOf(ORIGIN_SHORT_INFO)));
                        KEY_IMG.put(SUPERX_NOTIFICATION_SHORTINFO_ORIGINIMAGE, Integer.valueOf(ORIGININFOS2.indexOf(ORIGIN_SHORT_INFO)));
                        KEY_IMG.put(SUPERX_NOTIFICATION_CAPSULE_ICON, Integer.valueOf(ORIGININFOS2.indexOf(ORIGIN_CAPSULT_INFO)));
                        if (template == 1) {
                            KEY_PI.put(SUPERX_NOTIFICATION_INFO_CLICKRESP, Integer.valueOf(ORIGININFOS2.indexOf(afterBundle)));
                            KEY_IMG.put(SUPERX_NOTIFICATION_INFO_IMAGE, Integer.valueOf(ORIGININFOS2.indexOf(afterBundle)));
                        } else if (template == 2) {
                            KEY_IMG.put(SUPERX_NOTIFICATION_INDICATORICON, Integer.valueOf(ORIGININFOS2.indexOf(afterBundle)));
                            KEY_IMG.put(SUPERX_NOTIFICATION_NODE_ICON, Integer.valueOf(ORIGININFOS2.indexOf(afterBundle)));
                        }
                        boolean shouldReplace3 = false;
                        int index = 0;
                        while (true) {
                            Bundle ORIGIN_SHORT_INFO2 = ORIGIN_SHORT_INFO;
                            if (index >= ORIGININFOS2.size()) {
                                break;
                            }
                            Bundle originBundle = ORIGININFOS2.get(index);
                            Bundle afterBundle3 = UPDATEINFOS.get(index);
                            for (Map.Entry<String, Integer> entry : KEY_PI.entrySet()) {
                                Bundle ORIGIN_NOTI_INFO = afterBundle;
                                if (!entry.getValue().equals(Integer.valueOf(index))) {
                                    afterBundle2 = afterBundle3;
                                    ORIGININFOS = ORIGININFOS2;
                                    shouldReplace = shouldReplace3;
                                } else {
                                    String key = entry.getKey();
                                    afterBundle2 = afterBundle3;
                                    if (!shouldCopyInfo(originBundle, afterBundle2, key)) {
                                        ORIGININFOS = ORIGININFOS2;
                                        shouldReplace = shouldReplace3;
                                    } else {
                                        ORIGININFOS = ORIGININFOS2;
                                        if (key.equals(SUPERX_NOTIFICATION_BASE_INFO_CLICKRESPLIST)) {
                                            shouldReplace2 = true;
                                            handleParceableList(afterBundle2, originBundle, SUPERX_NOTIFICATION_BASE_INFO_CLICKRESPLIST, false);
                                        } else {
                                            shouldReplace2 = true;
                                            afterBundle2.putParcelable(key, (Parcelable) originBundle.getParcelable(key, PendingIntent.class));
                                        }
                                        ORIGININFOS2 = ORIGININFOS;
                                        shouldReplace3 = shouldReplace2;
                                        afterBundle3 = afterBundle2;
                                        afterBundle = ORIGIN_NOTI_INFO;
                                    }
                                }
                                shouldReplace2 = shouldReplace;
                                ORIGININFOS2 = ORIGININFOS;
                                shouldReplace3 = shouldReplace2;
                                afterBundle3 = afterBundle2;
                                afterBundle = ORIGIN_NOTI_INFO;
                            }
                            Bundle ORIGIN_NOTI_INFO2 = afterBundle;
                            Bundle ORIGIN_NOTI_INFO3 = afterBundle3;
                            ArrayList<Bundle> ORIGININFOS3 = ORIGININFOS2;
                            boolean shouldReplace4 = shouldReplace3;
                            Iterator<Map.Entry<String, Integer>> it = KEY_IMG.entrySet().iterator();
                            while (it.hasNext()) {
                                Map.Entry<String, Integer> entry2 = it.next();
                                Iterator<Map.Entry<String, Integer>> it2 = it;
                                if (entry2.getValue().equals(Integer.valueOf(index))) {
                                    String key2 = entry2.getKey();
                                    if (shouldCopyInfo(originBundle, ORIGIN_NOTI_INFO3, key2)) {
                                        if (!shouldReplace4) {
                                            shouldReplace4 = true;
                                        }
                                        if (key2.equals(SUPERX_NOTIFICATION_NODE_ICON) || key2.equals(SUPERX_NOTIFICATION_BASE_INFO_SUBIMAGELIST)) {
                                            handleParceableList(ORIGIN_NOTI_INFO3, originBundle, key2, true);
                                        } else {
                                            ORIGIN_NOTI_INFO3.putParcelable(key2, (Parcelable) originBundle.getParcelable(key2, Icon.class));
                                        }
                                    }
                                }
                                it = it2;
                            }
                            index++;
                            shouldReplace3 = shouldReplace4;
                            ORIGIN_SHORT_INFO = ORIGIN_SHORT_INFO2;
                            ORIGININFOS2 = ORIGININFOS3;
                            afterBundle = ORIGIN_NOTI_INFO2;
                        }
                        if (shouldReplace3) {
                            if (isSubInfoInherited) {
                                extras.putBundle(SUPERX_NOTIFICATION_BASE_INFO, UPDATE_BASE_INFO);
                            }
                            extras.putBundle(SUPERX_NOTIFICATION_SHORT_INFO, UPDATE_SHORT_INFO);
                            extras.putBundle(SUPERX_NOTIFICATION_BASE_INFO, UPDATE_BASE_INFO);
                            extras.putBundle(SUPERX_NOTIFICATION_INFO, UPDATE_NOTI_INFO);
                            extras.putBundle(SUPERX_NOTIFICATION_CAPSULE, UPDATE_CAPSULT_INFO);
                        }
                    } catch (Throwable th2) {
                        th = th2;
                        throw th;
                    }
                }
                return extras;
            } catch (Throwable th3) {
                th = th3;
            }
        }
    }

    private void handleParceableList(Bundle afterBundle, Bundle originBundle, String key, boolean isIcon) {
        ArrayList<Parcelable> parceableList;
        if (afterBundle == null || originBundle == null) {
            return;
        }
        if (isIcon) {
            parceableList = originBundle.getParcelableArrayList(key, Icon.class);
        } else {
            parceableList = originBundle.getParcelableArrayList(key, PendingIntent.class);
        }
        afterBundle.putParcelableArrayList(key, parceableList);
    }

    public void maySendSuperXResultBroadcast(final String pkg, final int uid, Bundle extras, final boolean success) {
        if (extras.getInt(SUPERX_NOTIFICATION_OPERATION, -1) == 0) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.notification.VivoSuperXNotificationManager$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$maySendSuperXResultBroadcast$1(success, pkg, uid);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$maySendSuperXResultBroadcast$1(boolean success, String pkg, int uid) {
        try {
            this.mContext.sendBroadcastAsUser(new Intent(ACTION_SUPERX_NOTI_STATE).putExtra(SUPERX_STATE, success).setPackage(pkg), UserHandle.of(UserHandle.getUserId(uid)), null);
        } catch (SecurityException e) {
            VSlog.w(TAG, "Can't notify app about SuperXResult");
        }
    }

    private int checkTemplateDataValid(int templateType, Bundle templateData, boolean isLand, Bundle landBundle) {
        int result = 0;
        try {
            if (isLand) {
                return validLandData(landBundle);
            }
            if (isLand) {
                return 0;
            }
            if (landBundle != null) {
                result = validLandData(landBundle);
            }
            if (result != 0) {
                return result;
            }
            if (this.mDefaultTemplateList.contains(Integer.valueOf(templateType))) {
                return validTemplate(templateData, templateType);
            }
            VSlog.d(TAG, " error template : " + templateType);
            return NOT_HAVE_TEMPLATE_REASON;
        } catch (Exception e) {
            VSlog.e(TAG, "check template data valid error ==" + e);
            return NOT_HAVE_TEMPLATE_REASON;
        }
    }

    private int validLandData(Bundle landBundle) {
        if (landBundle == null) {
            return NOT_HAVE_ISLAND_BUNDLE_REASON;
        }
        Bundle leftData = landBundle.getBundle(ISLAND_NOTIFICATION_INFO_LEFTINFO);
        Bundle rightData = landBundle.getBundle(ISLAND_NOTIFICATION_INFO_RIGHTINFO);
        if (leftData == null) {
            return NOT_HAVE_ISLAND_LEFT_BUNDLE_REASON;
        }
        if (rightData == null) {
            return NOT_HAVE_ISLAND_RIGHT_BUNDLE_REASON;
        }
        if (landBundle.getInt(ISLAND_NOTIFICATION_INFO_LEFTTEMPLATE, -1) == -1) {
            return NOT_HAVE_ISLAND_LEFT_TEMPLATE_REASON;
        }
        if (landBundle.getInt(ISLAND_NOTIFICATION_INFO_RIGHTTEMPLATE, -1) == -1) {
            return NOT_HAVE_ISLAND_RIGHT_TEMPLATE_REASON;
        }
        if (leftData.getParcelable(ISLAND_NOTIFICATION_INFO_LEFTINFO_INCO) == null) {
            return NOT_HAVE_ISLAND_LEFT_ICON_REASON;
        }
        return 0;
    }

    private int validTemplate(Bundle templateData, int templateType) {
        int result = validTemplateBase(templateData, templateType);
        if ((result == 0 && templateType == 7) || result != 0) {
            return result;
        }
        Bundle infos = templateData.getBundle(SUPERX_NOTIFICATION_INFO);
        if (infos == null && templateType != 4) {
            VSlog.d(TAG, "error MajorInfoSuperXTemplate info is null");
            return NOT_HAVE_INFO_REASON;
        }
        if (templateType == 1) {
            String describe = infos.getString(SUPERX_NOTIFICATION_INFO_DESCRIBE);
            String coreInfo = infos.getString(SUPERX_NOTIFICATION_INFO_COREINFO);
            if (!isTextContentValid(describe)) {
                VSlog.d(TAG, "error describe : " + describe);
                return NOT_HAVE_INFO_DESCRIBE_REASON;
            }
            if (!isTextContentValid(coreInfo)) {
                VSlog.d(TAG, "error coreInfo : " + coreInfo);
                return NOT_HAVE_INFO_COREINFO_REASON;
            }
            Icon icon = (Icon) infos.getParcelable(SUPERX_NOTIFICATION_INFO_IMAGE);
            if (icon == null) {
                VSlog.d(TAG, " error icon is null");
                return NOT_HAVE_INFO_IMAGE_REASON;
            }
        } else if (templateType == 2) {
            boolean flag = false;
            ArrayList<Icon> iconList = new ArrayList<>();
            ArrayList<Parcelable> parcelableArrayList = infos.getParcelableArrayList(SUPERX_NOTIFICATION_NODE_ICON);
            if (parcelableArrayList == null) {
                return NOT_HAVE_NUM_NODE_ICON;
            }
            Iterator<Parcelable> it = parcelableArrayList.iterator();
            while (it.hasNext()) {
                Parcelable parcelable = it.next();
                if (parcelable == null) {
                    flag = true;
                }
                iconList.add((Icon) parcelable);
            }
            if (flag || iconList.size() < 2 || iconList.size() > 5) {
                return NOT_HAVE_NUM_NODE_ICON;
            }
            int progress = infos.getInt(SUPERX_NOTIFICATION_PROGRESS, -1);
            if (progress < 0 || progress > 100) {
                return NOT_HAVE_PROGRESS;
            }
        } else if (templateType == 5) {
            if (infos.getParcelable(SUPERX_NOTIFICATION_NAVICON) != null) {
                if (infos.getString(SUPERX_NOTIFICATION_NAVMSG, "NONE").equals("NONE")) {
                    return NOT_HAVE_NAVIGATION_MESSAGE_REASON;
                }
            } else {
                return NOT_HAVE_NAVIGATION_ICON_REASON;
            }
        } else if (templateType == 3) {
            if (!infos.getString(SUPERX_NOTIFICATION_LEFTMAIN, "NONE").equals("NONE")) {
                if (!infos.getString(SUPERX_NOTIFICATION_LEFTSUB, "NONE").equals("NONE")) {
                    int midType = infos.getInt(SUPERX_NOTIFICATION_MIDMAINTYPE, 0);
                    if (midType == 1 || midType == 2) {
                        if (!infos.getString(SUPERX_NOTIFICATION_RIGHTMAIN, "NONE").equals("NONE")) {
                            if (infos.getString(SUPERX_NOTIFICATION_RIGHTSUB, "NONE").equals("NONE")) {
                                return NOT_HAVE_SYMMETRIC_RIGHTSUB_REASON;
                            }
                        } else {
                            return NOT_HAVE_SYMMETRIC_RIGHTMAIN_REASON;
                        }
                    } else {
                        return NOT_HAVE_SYMMETRIC_MIDMAINTYPE_REASON;
                    }
                } else {
                    return NOT_HAVE_SYMMETRIC_LEFTSUB_REASON;
                }
            } else {
                return NOT_HAVE_SYMMETRIC_LEFTMAIN_REASON;
            }
        }
        return 0;
    }

    private int validTemplateBase(Bundle templateData, int templateType) {
        if (templateData == null) {
            VSlog.d(TAG, "error sbn extra info is null");
            return -1;
        }
        if (templateType == 5 || templateType == 7) {
            return 0;
        }
        Bundle baseInfos = templateData.getBundle(SUPERX_NOTIFICATION_BASE_INFO);
        if (baseInfos == null) {
            VSlog.d(TAG, "error MajorInfoSuperXTemplate info is null");
            return NOT_HAVE_BASEINFO_REASON;
        }
        PendingIntent clickResp = (PendingIntent) templateData.getParcelable(SUPERX_NOTIFICATION_CLICKRESP, PendingIntent.class);
        if (clickResp != null) {
            int subInfo = baseInfos.getInt(SUPERX_NOTIFICATION_BASE_INFO_SUBINFO, -1);
            if (templateType == 4 && subInfo == -1) {
                VSlog.d(TAG, "subInfo value error ");
                return NOT_HAVE_BASEINFO_SUBINFO;
            }
            CharSequence title = baseInfos.getCharSequence(SUPERX_NOTIFICATION_BASE_INFO_TITLE);
            CharSequence content = baseInfos.getCharSequence(SUPERX_NOTIFICATION_BASE_INFO_CONTENT);
            if (title == null || !isTextContentValid(title)) {
                VSlog.d(TAG, "error title : " + ((Object) title));
                return NOT_HAVE_BASEINFO_TITLE_REASON;
            }
            if (content == null || !isTextContentValid(content)) {
                VSlog.d(TAG, "error content : " + ((Object) content));
                return NOT_HAVE_BASEINFO_CONTENT_REASON;
            }
            Bundle shortInfos = templateData.getBundle(SUPERX_NOTIFICATION_SHORT_INFO);
            if (shortInfos == null) {
                return NOT_HAVE_SHORTINFO_REASON;
            }
            Icon shortInfo_image = (Icon) shortInfos.getParcelable(SUPERX_NOTIFICATION_SHORTINFO_IMAGE);
            if (shortInfo_image == null) {
                return NOT_HAVE_SHORTINFO_IMAGE_REASON;
            }
            if (shortInfos.getString(SUPERX_NOTIFICATION_SHORTINFO_DESCRIBE, "NONE").equals("NONE")) {
                return NOT_HAVE_SHORTINFO_DESCRIBE_REASON;
            }
            if (shortInfos.getString(SUPERX_NOTIFICATION_SHORTINFO_COREINFO, "NONE").equals("NONE")) {
                return NOT_HAVE_SHORTINFO_COREINFO_REASON;
            }
            return 0;
        }
        VSlog.d(TAG, "error template, clickResp is null");
        return -1;
    }

    public static boolean isTextContentValid(CharSequence charSequence) {
        return isTextContentValid(charSequence.toString());
    }

    public static boolean isTextContentValid(String content) {
        return (TextUtils.isEmpty(content) || content.trim().length() == 0) ? false : true;
    }

    public boolean shouldSuperxMakeSound(NotificationRecord r) {
        Notification notification = r.getSbn().getNotification();
        Bundle extras = notification.extras;
        return this.mSuperXSoundSwitch && r.getSuperXStatus() == 0 && isInValidTime(r.getSbn().getPostTime()) && extras.getBoolean("notification.superx.sound", true);
    }

    public Uri getSuperXSoundUri() {
        return this.mSuperXSoundUri;
    }

    public void setSuperXInfosSceneStatus(String scene, String value) {
        boolean isFocusSceneChanged = false;
        synchronized (this.mSuperXNotiLock) {
            SceneInfo sc = this.mSceneStatus.get(scene);
            if (sc == null) {
                return;
            }
            boolean oldSceneSwitch = sc.mSceneSwitch.booleanValue();
            sc.mSceneSwitch = Boolean.valueOf("true".equals(value));
            if ((FOCUS_SCENE.equals(scene) || ALL_ASSISTANT_SWITCH.equals(scene)) && sc.mSceneSwitch.booleanValue() != oldSceneSwitch) {
                isFocusSceneChanged = true;
            }
            this.mSceneStatus.put(scene, sc);
            this.mHandler.removeCallbacks(this.mSaveSuperXInfoRunnable);
            this.mHandler.postDelayed(this.mSaveSuperXInfoRunnable, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
            if (isFocusSceneChanged) {
                convertFocusNotiIfNeedLocked();
            }
        }
    }

    private void convertFocusNotiIfNeedLocked() {
        if (this.mSceneStatus.get(ALL_ASSISTANT_SWITCH) != null && this.mSceneStatus.get(FOCUS_SCENE) != null) {
            SceneInfo allSceneInfo = this.mSceneStatus.get(ALL_ASSISTANT_SWITCH);
            SceneInfo focusSceneInfo = this.mSceneStatus.get(FOCUS_SCENE);
            if (allSceneInfo != null && focusSceneInfo != null) {
                this.mVivoNotificationManagerService.setSuperXSwitchStatus(allSceneInfo.mSceneSwitch.booleanValue() && focusSceneInfo.mSceneSwitch.booleanValue());
            }
        }
    }

    private ArrayMap<String, ArrayMap<String, Boolean>> getAllowedAppInfo(String scene, boolean sceneSwitch, String pkgsName, String pkgsSwitch, ArrayMap<String, ArrayMap<String, Boolean>> res) {
        ArrayMap<String, Boolean> scenes;
        String[] pkgNameArray = pkgsName.split("-");
        String[] pkgSwitchArray = pkgsSwitch.split("-");
        new ArrayMap();
        if (!TextUtils.isEmpty(scene) && !TextUtils.isEmpty(pkgsName) && (pkgNameArray.length > 1 || pkgNameArray[0] == pkgsName)) {
            for (int pkg_index = 0; pkg_index < pkgNameArray.length; pkg_index++) {
                String pkgName = pkgNameArray[pkg_index];
                String pkgSwitch = pkgSwitchArray[pkg_index];
                if (res.containsKey(pkgName)) {
                    ArrayMap<String, Boolean> scenes2 = res.get(pkgName);
                    scenes = scenes2;
                } else {
                    scenes = new ArrayMap<>();
                }
                scenes.put(scene, Boolean.valueOf("true".equals(pkgSwitch) && sceneSwitch));
                res.put(pkgName, scenes);
            }
        }
        return res;
    }

    public void setSuperXInfosSceneList(List<String> sceneList, List<String> switchList, List<String> pkgNameList, List<String> pkgSwitchList) {
        VSlog.d(TAG, "Start setSuperXInfosSceneList");
        boolean isFocusSwitchChanged = false;
        synchronized (this.mSuperXNotiLock) {
            if (sceneList != null) {
                if (sceneList.size() != 0) {
                    new ArrayMap();
                    for (int index = 0; index < sceneList.size(); index++) {
                        String sceneName = sceneList.get(index);
                        pkgNameList.get(index);
                        pkgSwitchList.get(index);
                        if (ALL_ASSISTANT_SWITCH.equals(sceneName)) {
                            SceneInfo oldAllAssistant = this.mSceneStatus.get(ALL_ASSISTANT_SWITCH);
                            SceneInfo newAllAssistant = new SceneInfo();
                            newAllAssistant.mSceneName = ALL_ASSISTANT_SWITCH;
                            newAllAssistant.mSceneSwitch = Boolean.valueOf("true".equals(switchList.get(index)));
                            newAllAssistant.mPkgsName = "";
                            newAllAssistant.mPkgsSwitch = "";
                            this.mSceneStatus.put(ALL_ASSISTANT_SWITCH, newAllAssistant);
                            if (oldAllAssistant == null || oldAllAssistant.mSceneSwitch != newAllAssistant.mSceneSwitch) {
                                isFocusSwitchChanged = true;
                            }
                        } else {
                            SceneInfo oldSceneInfo = this.mSceneStatus.get(sceneName);
                            SceneInfo newSceneInfo = new SceneInfo();
                            newSceneInfo.mSceneName = sceneName;
                            newSceneInfo.mSceneSwitch = Boolean.valueOf("true".equals(switchList.get(index)));
                            newSceneInfo.mPkgsName = pkgNameList.get(index) != null ? pkgNameList.get(index) : "";
                            newSceneInfo.mPkgsSwitch = pkgSwitchList.get(index) != null ? pkgSwitchList.get(index) : "";
                            this.mSceneStatus.put(sceneName, newSceneInfo);
                            if (FOCUS_SCENE.equals(sceneName) && (oldSceneInfo == null || oldSceneInfo.mSceneSwitch != newSceneInfo.mSceneSwitch)) {
                                isFocusSwitchChanged = true;
                            }
                        }
                    }
                    this.mAllowAppSupportSuperXNoti = initAllowPackageMap(this.mSceneStatus);
                    this.mHandler.removeCallbacks(this.mSaveSuperXInfoRunnable);
                    this.mHandler.postDelayed(this.mSaveSuperXInfoRunnable, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                    sendSuperXStatusChangedBroadcast();
                    removeSuperXNotiIfNeedLocked();
                    if (isFocusSwitchChanged) {
                        convertFocusNotiIfNeedLocked();
                    }
                }
            }
        }
    }

    private void initSuperXData() {
        synchronized (this.mSuperXNotiLock) {
            this.mSceneStatus = convertContentValueToMap(this.mXmlHelper.loadXml());
            this.mAllowAppSupportSuperXNoti = initAllowPackageMap(this.mSceneStatus);
        }
    }

    private ArrayMap<String, ArrayMap<String, Boolean>> initAllowPackageMap(ArrayMap<String, SceneInfo> originMap) {
        ArrayMap<String, ArrayMap<String, Boolean>> res = new ArrayMap<>();
        for (Map.Entry<String, SceneInfo> entry : originMap.entrySet()) {
            SceneInfo sceneInfo = entry.getValue();
            String scene = entry.getKey();
            if (!TextUtils.isEmpty(scene) && sceneInfo != null) {
                res = getAllowedAppInfo(scene, sceneInfo.mSceneSwitch.booleanValue(), sceneInfo.mPkgsName, sceneInfo.mPkgsSwitch, res);
            }
        }
        return res;
    }

    private class SceneInfo {
        public String mPkgsName;
        public String mPkgsSwitch;
        public String mSceneName;
        public Boolean mSceneSwitch;

        private SceneInfo() {
        }
    }

    private ArrayMap<String, SceneInfo> convertContentValueToMap(ArrayList<ContentValues> contentValuesList) {
        ArrayMap<String, SceneInfo> result = new ArrayMap<>();
        Iterator<ContentValues> it = contentValuesList.iterator();
        while (it.hasNext()) {
            ContentValues cv = it.next();
            SceneInfo sceneInfo = new SceneInfo();
            if (cv != null) {
                if (!TextUtils.isEmpty(getSafeString(cv, ATTR_SCENE_NAME, ""))) {
                    sceneInfo.mSceneName = getSafeString(cv, ATTR_SCENE_NAME, "");
                    sceneInfo.mSceneSwitch = Boolean.valueOf(getSafeBoolean(cv, ATTR_SCENE_SWITCH, false));
                    sceneInfo.mPkgsName = getSafeString(cv, ATTR_PKGS_NAME, "");
                    sceneInfo.mPkgsSwitch = getSafeString(cv, ATTR_PKGS_SWITCH, "");
                    result.put(sceneInfo.mSceneName, sceneInfo);
                }
            } else {
                return this.mDefaultStatus;
            }
        }
        return result;
    }

    private String getSafeString(ContentValues contentValues, String key, String defValue) {
        String res = contentValues.getAsString(key);
        return res != null ? res : defValue;
    }

    private boolean getSafeBoolean(ContentValues contentValues, String key, boolean defValue) {
        Boolean res = contentValues.getAsBoolean(key);
        return res != null ? res.booleanValue() : defValue;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public ArrayMap<String, List<ContentValues>> convertMapToContentValue(ArrayMap<String, SceneInfo> sceneList) {
        List<ContentValues> attributes = new ArrayList<>(sceneList.size());
        for (Map.Entry<String, SceneInfo> entry : sceneList.entrySet()) {
            ContentValues cv = new ContentValues();
            SceneInfo sceneInfo = entry.getValue();
            String sceneName = entry.getKey();
            cv.put(ATTR_SCENE_NAME, sceneName);
            if (sceneName != "") {
                if (sceneInfo != null) {
                    cv.put(ATTR_SCENE_SWITCH, sceneInfo.mSceneSwitch);
                    updateSceneInfo(cv, sceneInfo.mPkgsName, sceneInfo.mPkgsSwitch);
                } else {
                    cv.put(ATTR_SCENE_SWITCH, (Boolean) false);
                    updateSceneInfo(cv, null, null);
                }
                attributes.add(cv);
            }
        }
        ArrayMap<String, List<ContentValues>> result = new ArrayMap<>(1);
        result.put(TAG_ITEM, attributes);
        return result;
    }

    private void updateSceneInfo(ContentValues cv, String pkgsName, String pkgsSwitch) {
        if (pkgsName == null || pkgsSwitch == null) {
            cv.put(ATTR_PKGS_NAME, "");
            cv.put(ATTR_PKGS_SWITCH, "");
        } else {
            cv.put(ATTR_PKGS_NAME, pkgsName);
            cv.put(ATTR_PKGS_SWITCH, pkgsSwitch);
        }
    }

    private static final class XmlHelper {
        private String filePath;

        XmlHelper(String filePath) {
            this.filePath = filePath;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public ArrayList<ContentValues> loadXml() throws XmlPullParserException, IOException {
            String xmlString = readByBufferedReader(this.filePath);
            ArrayList<ContentValues> cv_list = new ArrayList<>();
            if (!TextUtils.isEmpty(xmlString)) {
                try {
                    ByteArrayInputStream inputStream = new ByteArrayInputStream(xmlString.getBytes());
                    try {
                        XmlPullParser parser = Xml.newPullParser();
                        parser.setInput(inputStream, null);
                        parser.getName();
                        ContentValues cv = new ContentValues();
                        for (int eventType = parser.getEventType(); eventType != 1; eventType = parser.next()) {
                            parser.getName();
                            if (eventType == 2) {
                                int attrCount = parser.getAttributeCount();
                                cv = new ContentValues(attrCount);
                                for (int i = 0; i < attrCount; i++) {
                                    cv.put(parser.getAttributeName(i), parser.getAttributeValue(i));
                                }
                            } else if (eventType == 4) {
                                cv.put(VivoSuperXNotificationManager.TAG_ITEM_TEXT, parser.getText());
                            } else if (eventType == 3) {
                                cv_list.add(cv);
                            }
                        }
                        inputStream.close();
                    } catch (Throwable th) {
                        try {
                            inputStream.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                        throw th;
                    }
                } catch (IOException | XmlPullParserException e) {
                }
            }
            return cv_list;
        }

        private String readByBufferedReader(String filePath) throws IOException {
            File file = new File(filePath);
            if (!file.exists()) {
                return null;
            }
            StringBuffer buffer = null;
            boolean errorHappened = false;
            try {
                BufferedReader bufferedReader = new BufferedReader(new FileReader(file));
                while (true) {
                    try {
                        String line = bufferedReader.readLine();
                        if (line == null) {
                            break;
                        }
                        if (buffer == null) {
                            buffer = new StringBuffer();
                        }
                        buffer.append(line).append("\n");
                    } finally {
                    }
                }
                bufferedReader.close();
            } catch (Exception e) {
                VSlog.e(VivoSuperXNotificationManager.TAG, "Buffered Reader failed! " + e.getMessage());
                errorHappened = true;
            }
            if (errorHappened || buffer == null || TextUtils.isEmpty(buffer.toString())) {
                return null;
            }
            String result = buffer.toString();
            String decryptedResult = AESUtils.aesDecryptForP(result);
            if (!TextUtils.isEmpty(decryptedResult)) {
                return decryptedResult;
            }
            return result;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void storeXml(String rootTag, Map<String, List<ContentValues>> xmlItems) throws IllegalStateException, IOException, IllegalArgumentException {
            Iterator<Map.Entry<String, List<ContentValues>>> it;
            if (TextUtils.isEmpty(rootTag) || xmlItems == null || xmlItems.isEmpty()) {
                VSlog.d(VivoSuperXNotificationManager.TAG, "superX store data with empty tag or empty values");
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            File dstFile = new File(this.filePath);
            if (!dstFile.exists()) {
                try {
                    dstFile.createNewFile();
                } catch (IOException e) {
                    VSlog.d(VivoSuperXNotificationManager.TAG, "createNewFile failed " + this.filePath);
                }
            }
            FastXmlSerializer fastXmlSerializer = new FastXmlSerializer();
            try {
                fastXmlSerializer.setOutput(baos, StandardCharsets.UTF_8.name());
                String str = null;
                fastXmlSerializer.startDocument(null, true);
                fastXmlSerializer.startTag(null, rootTag);
                Iterator<Map.Entry<String, List<ContentValues>>> it2 = xmlItems.entrySet().iterator();
                while (it2.hasNext()) {
                    Map.Entry<String, List<ContentValues>> entry = it2.next();
                    if (entry.getValue() == null) {
                        it = it2;
                    } else {
                        List<ContentValues> attributes = entry.getValue();
                        String itemTag = entry.getKey();
                        int itemCount = attributes.size();
                        int i = 0;
                        while (i < itemCount) {
                            ContentValues itemAttr = attributes.get(i);
                            fastXmlSerializer.startTag(str, itemTag);
                            for (String key : itemAttr.keySet()) {
                                fastXmlSerializer.attribute(null, key, itemAttr.getAsString(key));
                                it2 = it2;
                            }
                            fastXmlSerializer.endTag(null, itemTag);
                            i++;
                            it2 = it2;
                            str = null;
                        }
                        it = it2;
                    }
                    it2 = it;
                    str = null;
                }
                fastXmlSerializer.endTag(null, rootTag);
                fastXmlSerializer.endDocument();
            } catch (IOException e2) {
            }
            try {
                BufferedWriter bufferedWriter = new BufferedWriter(new FileWriter(dstFile));
                try {
                    VSlog.d(VivoSuperXNotificationManager.TAG, "superX createNewFile " + this.filePath);
                    baos.toString();
                    String content = AESUtils.aesEncryptForP(baos.toString());
                    bufferedWriter.write(content);
                    bufferedWriter.close();
                } finally {
                }
            } catch (Exception e3) {
                VSlog.d(VivoSuperXNotificationManager.TAG, "saveSuperXNoti cause exception: " + e3.fillInStackTrace());
            }
        }
    }

    public boolean getSceneStatus(String pkgName, String scene, int switch_type) {
        if (switch_type == this.SWITCH_SUPERX) {
            boolean result = getStatusFromSuperX(pkgName, scene);
            return result;
        }
        if (switch_type == this.SWITCH_ASSISTANT) {
            boolean result2 = getStatusFromAssistant(pkgName, scene);
            return result2;
        }
        if (switch_type != this.SWITCH_ALL) {
            return false;
        }
        boolean result3 = getStatusFromSuperX(pkgName, scene) && getStatusFromAssistant(pkgName, scene);
        return result3;
    }

    private boolean getStatusFromSuperX(String pkgName, String scene) {
        ArrayMap<String, Boolean> pkgInfos;
        synchronized (this.mSuperXNotiLock) {
            if (this.mSceneStatus.get(ALL_ASSISTANT_SWITCH) != null) {
                SceneInfo allSceneInfo = this.mSceneStatus.get(ALL_ASSISTANT_SWITCH);
                if (!allSceneInfo.mSceneSwitch.booleanValue()) {
                    return false;
                }
            }
            if (this.mAllowAppSupportSuperXNoti.containsKey(pkgName) && (pkgInfos = this.mAllowAppSupportSuperXNoti.get(pkgName)) != null && pkgInfos.containsKey(scene)) {
                return pkgInfos.get(scene).booleanValue();
            }
            return false;
        }
    }

    private boolean getStatusFromAssistant(String pkgName, String scene) {
        ContentResolver resolver = this.mContext.getContentResolver();
        Bundle bundle = new Bundle();
        bundle.putString(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, pkgName);
        bundle.putString("keyNames", scene);
        Bundle data = null;
        long identity = Binder.clearCallingIdentity();
        try {
            try {
                data = resolver.call(this.SETTINGS_ASSISTANT_PROVIDER, "querySuggestionWithAuthStatus", (String) null, bundle);
            } catch (Exception e) {
                VSlog.e(TAG, "ASSIST_THREAD have some question", e);
            }
            if (data != null) {
                return data.getBoolean("switchState");
            }
            return false;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public void setIslandInform(List<String> islandPkgs) {
        this.mIslandPkgs = islandPkgs;
    }

    private boolean isInValidTime(long postTime) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(postTime);
        int hour = c.get(11);
        return hour >= 7 && hour < 23;
    }

    public void dump(PrintWriter pw) {
        synchronized (this.mSuperXNotiLock) {
            pw.println("SuperXNoti Inform ");
            for (Map.Entry<String, ArrayMap<String, Boolean>> entry : this.mAllowAppSupportSuperXNoti.entrySet()) {
                pw.println("appInfo " + entry.getKey());
                ArrayMap<String, Boolean> appInfos = entry.getValue();
                for (Map.Entry<String, Boolean> appEntry : appInfos.entrySet()) {
                    pw.println("scene " + appEntry.getKey() + " switch " + appEntry.getValue());
                }
            }
            pw.println("Island Info ");
            for (String islandpkg : this.mIslandPkgs) {
                pw.println(islandpkg);
            }
        }
    }

    private boolean enforceHasIslandPermission(String pkgName, int callingUid) {
        if (callingUid == Process.myUid() || VivoPermissionUtils.OS_PKG.equals(pkgName) || "com.android.systemui".equals(pkgName) || "com.vivo.systemuiplugin".equals(pkgName)) {
            return true;
        }
        int res = this.mContext.checkPermission("com.vivo.notification.ISLAND_NOTI_SUPPORT", Binder.getCallingPid(), callingUid);
        return res == 0;
    }

    private void sendSuperXStatusChangedBroadcast() {
        try {
            Intent intent = new Intent(this.SUPERX_STATUS_CHANGED);
            for (Map.Entry<String, SceneInfo> entry : this.mSceneStatus.entrySet()) {
                SceneInfo sceneInfo = entry.getValue();
                intent.putExtra(entry.getKey(), sceneInfo.mSceneSwitch);
            }
            this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL, null);
        } catch (Exception e) {
            VSlog.e(TAG, "notify badge state change error");
        }
    }

    public void handleSuperXNotiList(NotificationRecord nr) {
        String key;
        if (!nr.isSuperXNoti()) {
            return;
        }
        synchronized (this.mSuperXNotiLock) {
            SuperXRecord tempRecord = (SuperXRecord) nr.getSuperXRecord();
            if (tempRecord != null && (key = tempRecord.getKey()) != null) {
                this.mCurrentNotiStatus.put(key, tempRecord);
            }
        }
    }
}
