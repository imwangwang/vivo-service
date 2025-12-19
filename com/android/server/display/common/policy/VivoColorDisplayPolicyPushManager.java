package com.android.server.display.common.policy;

import android.app.ActivityTaskManager;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.MotionEvent;
import com.android.server.FgThread;
import com.android.server.display.common.callback.IInputStateCallback;
import com.android.server.display.common.callback.IVivoDisplayStateCallback;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.utils.VivoDisplayState;
import com.android.server.display.common.utils.VivoInputState;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.vivo.internal.R;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.rms.display.PhysicalDisplay;
import com.vivo.services.rms.display.PhysicalDisplayManager;
import java.lang.reflect.Field;
import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoColorDisplayPolicyPushManager implements IVivoDisplayStateCallback, IInputStateCallback {
    private static final String ALREADY_ENTER_SCREEN_RESOLUTION_PAGE = "already_enter_screen_resolution_page";
    private static final int DEFAULT_POLICY_DURATION = 5000;
    private static final String DEFAULT_TARGET_PKG = "com.vivo.Tips";
    private static final int MSG_UPDATE_DATABASES = 1;
    private static final int MSG_UPDATE_PUSH_EVENT = 0;
    private static final int POLICY_CLOSE = 0;
    private static final int POLICY_LOG_CLOSE = 0;
    private static final int POLICY_LOG_OPEN = 1;
    private static final int POLICY_OPEN = 1;
    private static final byte STATE_DISPLAY0_DISPLAY1_OFF = 0;
    private static final byte STATE_DISPLAY0_ON = 1;
    private static final byte STATE_DISPLAY1_ON = 2;
    private static final String TAG = "VivoColorDisplayPolicyPushManager";
    private static final String TOP_TARGET_PKG = "com.bbk.launcher2";
    private static final int USER_ALREADY_CHECKED = 1;
    private static final int USER_UNCHECKED = 0;
    private static final String VIVO_COLOR_DISPLAY_POLICY_PUSH_DELAY_TIME = "vivo_color_display_policy_push_delay_time";
    private static final String VIVO_COLOR_DISPLAY_POLICY_PUSH_ENABLE = "vivo_color_display_policy_push_enable";
    private static final String VIVO_COLOR_DISPLAY_POLICY_PUSH_LOG_ENABLE = "vivo_color_display_policy_push_log_enable";
    private static final String VIVO_COLOR_DISPLAY_POLICY_TARGET_PKG = "vivo_color_display_policy_target_pkg";
    private static final String VIVO_COLOR_DISPLAY_POLICY_TOP_PKG = "vivo_color_display_policy_top_pkg";
    private static final String VIVO_DISPLAY_POLICY_BROADCAST = "com.vivo.tips.framework.SMART_NOTIFICATION_V2";
    private static final String VIVO_DISPLAY_POLICY_PUSH_INTERVALS_BROADCAST_TIME = "vivo_display_policy_intervals_broadcast_time";
    private static final String VIVO_DISPLAY_POLICY_PUSH_NEXT_BROADCAST_TIME = "vivo_display_policy_push_next_broadcast_time";
    private static final String VIVO_SCREEN_RESOLUTION = "vivo_screen_resolution";
    private static volatile VivoColorDisplayPolicyPushManager mVivoColorDisplayPolicyPushManager;
    private Context mContext;
    private NoticePushHandler mNoticePushHandler;
    private static final int MAX_BROADCAST_COUNT = LcmFeature.mMaxBroadcastCount;
    private static final long INTERVALS_BROADCAST_TIME = (long) (((LcmFeature.mNextIntervalsBroadcastTime * 60.0f) * 60.0f) * 1000.0f);
    private static final ArrayList<ConfigPageInfo> mConfigPageInfoList = new ArrayList<>();
    private byte mScreenStatus = 0;
    private int mCurrentUser = ProcessList.INVALID_ADJ;
    private int mPolicyDelayTime = 5000;
    private int mUserAlreadyEnterSettings = 0;
    private ContentObserver mContentObserver = null;
    private boolean mPolicyEnable = false;
    private boolean mLogEnable = false;
    private boolean mPolicyQuit = false;
    private boolean mDisableOldPolicy = LcmFeature.mIsDisplayPolicyPushV2;
    private final Object mDelayLock = new Object();
    private String mTargetPackage = null;
    private String mScreenResolution = null;
    private String mTopPackage = "com.bbk.launcher2";
    private long mNextBroadcastTime = 0;
    private long mIntervalsBroadcastTime = INTERVALS_BROADCAST_TIME;

    private VivoColorDisplayPolicyPushManager(Context c) throws JSONException {
        initialize(c);
    }

    private void initialize(Context c) throws JSONException {
        this.mContext = c;
        parserConfigList();
        initDbData();
        boolean startPolicy = this.mPolicyEnable && (isDisplayResolutionUnChecked() || hasUncheckedPage());
        if (startPolicy) {
            initThread();
            setUp(-2);
            setUpPageDb();
            initalizeListenners();
            VSlog.d(TAG, "VivoColorDisplayPolicyPushManager initialized.");
        }
        VSlog.d(TAG, " start display policy push manager = " + startPolicy + " MAX_BROADCAST_COUNT = " + MAX_BROADCAST_COUNT + " INTERVALS_BROADCAST_TIME = " + INTERVALS_BROADCAST_TIME + " LcmFeature.mNextIntervalsBroadcastTime = " + LcmFeature.mNextIntervalsBroadcastTime + " mDisableOldPolicy = " + this.mDisableOldPolicy + " mIsDoubleIntervalTime = " + LcmFeature.mIsDoubleIntervalTime);
    }

    private void initThread() {
        if (this.mNoticePushHandler == null) {
            this.mNoticePushHandler = new NoticePushHandler(FgThread.get().getLooper());
        }
    }

    private void quitThreadMessage() {
        if (this.mNoticePushHandler != null && this.mNoticePushHandler.hasMessages(0)) {
            this.mNoticePushHandler.removeMessages(0);
        }
        VSlog.d(TAG, "quitThreadMessage success.");
    }

    private void stopDisplayPolicy() {
        if (!this.mPolicyQuit) {
            ContentResolver cr = this.mContext.getContentResolver();
            cr.unregisterContentObserver(this.mContentObserver);
            quitListenners();
            quitThreadMessage();
            this.mPolicyQuit = true;
            VSlog.d(TAG, "stopDisplayPolicy.");
        }
    }

    private void initDbData() {
        this.mPolicyEnable = isAccessiblityPolicyEnabled();
        this.mLogEnable = isAccessiblityPolicyLogEnabled();
        this.mPolicyDelayTime = accessiblityPolicyDelayTime();
        this.mTargetPackage = accessiblityPolicyTargetPkg();
        this.mTopPackage = accessiblityPolicyTopPkg();
        this.mScreenResolution = accessiblityScreenResolution();
        this.mIntervalsBroadcastTime = accessiblityIntervalsBroadcastTime();
        this.mNextBroadcastTime = accessiblityNextBroadcastTime();
        this.mUserAlreadyEnterSettings = accessiblityEnterSettings();
        if (this.mNextBroadcastTime > 0) {
            long time = SystemClock.elapsedRealtime();
            if (this.mNextBroadcastTime - this.mIntervalsBroadcastTime > time) {
                this.mNextBroadcastTime = 0L;
            }
        }
        VSlog.d(TAG, "initDbData mPolicyEnable = " + this.mPolicyEnable + " mLogEnable = " + this.mLogEnable + " mPolicyDelayTime = " + this.mPolicyDelayTime + " mTargetPackage = " + this.mTargetPackage + " mTopPackage = " + this.mTopPackage + " mScreenResolution = " + this.mScreenResolution + " mIntervalsBroadcastTime = " + this.mIntervalsBroadcastTime + " mNextBroadcastTime = " + this.mNextBroadcastTime + " mUserAlreadyEnterSettings = " + this.mUserAlreadyEnterSettings);
    }

    public static VivoColorDisplayPolicyPushManager getInstance(Context c) {
        if (mVivoColorDisplayPolicyPushManager == null) {
            synchronized (VivoColorDisplayPolicyPushManager.class) {
                if (mVivoColorDisplayPolicyPushManager == null) {
                    mVivoColorDisplayPolicyPushManager = new VivoColorDisplayPolicyPushManager(c);
                }
            }
        }
        return mVivoColorDisplayPolicyPushManager;
    }

    private void setUp(int userHandle) {
        this.mCurrentUser = userHandle;
        VSlog.d(TAG, "setUp userHandle=" + userHandle);
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(null) { // from class: com.android.server.display.common.policy.VivoColorDisplayPolicyPushManager.1
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange, Uri uri) {
                    super.onChange(selfChange, uri);
                    String setting = uri == null ? null : uri.getLastPathSegment();
                    VSlog.d(VivoColorDisplayPolicyPushManager.TAG, "onChange: setting=" + setting);
                    if (setting != null && VivoColorDisplayPolicyPushManager.this.mNoticePushHandler != null) {
                        Message msg = VivoColorDisplayPolicyPushManager.this.mNoticePushHandler.obtainMessage(1);
                        msg.obj = setting;
                        VivoColorDisplayPolicyPushManager.this.mNoticePushHandler.sendMessage(msg);
                    }
                }
            };
        }
        ContentResolver cr = this.mContext.getContentResolver();
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_COLOR_DISPLAY_POLICY_PUSH_ENABLE), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_COLOR_DISPLAY_POLICY_PUSH_LOG_ENABLE), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_COLOR_DISPLAY_POLICY_PUSH_DELAY_TIME), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_COLOR_DISPLAY_POLICY_TARGET_PKG), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_COLOR_DISPLAY_POLICY_TOP_PKG), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor("vivo_screen_resolution"), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_DISPLAY_POLICY_PUSH_INTERVALS_BROADCAST_TIME), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_DISPLAY_POLICY_PUSH_NEXT_BROADCAST_TIME), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.Global.getUriFor(ALREADY_ENTER_SCREEN_RESOLUTION_PAGE), false, this.mContentObserver, this.mCurrentUser);
    }

    @Override // com.android.server.display.common.callback.IVivoDisplayStateCallback
    public void onDisplayStateChanged(int displayId, int state) {
        notifyDisplayStateChange(displayId, state);
    }

    public void notifyDisplayStateChange(int displayId, int state) {
        if (displayId == 0) {
            if (state == 2) {
                this.mScreenStatus = (byte) (1 | this.mScreenStatus);
            } else if (state == 1) {
                this.mScreenStatus = (byte) (this.mScreenStatus & (-2));
            }
        } else if (displayId == 4096) {
            if (state == 2) {
                this.mScreenStatus = (byte) (this.mScreenStatus | 2);
            } else if (state == 1) {
                this.mScreenStatus = (byte) (this.mScreenStatus & (-3));
            }
        }
        if (this.mLogEnable) {
            VSlog.d(TAG, "mScreenStatus = " + ((int) this.mScreenStatus));
        }
        if (this.mScreenStatus == 0) {
            if (this.mNoticePushHandler != null && this.mNoticePushHandler.hasMessages(0)) {
                this.mNoticePushHandler.removeMessages(0);
                return;
            }
            return;
        }
        if (this.mNoticePushHandler != null) {
            if (this.mNoticePushHandler.hasMessages(0)) {
                this.mNoticePushHandler.removeMessages(0);
            }
            this.mNoticePushHandler.sendMessageDelayed(this.mNoticePushHandler.obtainMessage(0), this.mPolicyDelayTime);
        }
    }

    private void initalizeListenners() {
        VivoDisplayState.getInstance();
        VivoDisplayState.registerDisplayStateListener(this);
        VivoInputState.getInstance();
        VivoInputState.registerInputStateListener(this);
        VSlog.d(TAG, "initalizeListenners");
    }

    private void quitListenners() {
        VivoDisplayState.getInstance();
        VivoDisplayState.unregisterDisplayStateListener(this);
        VivoInputState.getInstance();
        VivoInputState.unregisterInputStateListener(this);
        VSlog.d(TAG, "quitListenners");
    }

    @Override // com.android.server.display.common.callback.IInputStateCallback
    public void onPointerEvent(MotionEvent motionEvent) {
        int action = motionEvent.getActionMasked();
        if (this.mLogEnable) {
            VSlog.d(TAG, " action : " + action);
        }
        switch (action) {
            case 0:
            case 2:
                if (this.mNoticePushHandler != null && this.mNoticePushHandler.hasMessages(0)) {
                    this.mNoticePushHandler.removeMessages(0);
                    return;
                }
                return;
            case 1:
            case 3:
                synchronized (this.mDelayLock) {
                    if (this.mNoticePushHandler != null) {
                        if (this.mNoticePushHandler.hasMessages(0)) {
                            this.mNoticePushHandler.removeMessages(0);
                        }
                        this.mNoticePushHandler.sendMessageDelayed(this.mNoticePushHandler.obtainMessage(0), this.mPolicyDelayTime);
                    }
                }
                return;
            default:
                return;
        }
    }

    private void sendBroadcastNotice(String pkg) {
        if (this.mContext != null) {
            if (!this.mDisableOldPolicy) {
                sendResolutionBroadcast(pkg);
            } else {
                sendConfigPageBroadcast(pkg);
            }
        }
    }

    private void sendConfigPageBroadcast(String pkg) {
        synchronized (mConfigPageInfoList) {
            for (int i = 0; i < mConfigPageInfoList.size(); i++) {
                boolean checked = mConfigPageInfoList.get(i).mUserChecked;
                String identify = mConfigPageInfoList.get(i).mPageIdentify;
                String str = mConfigPageInfoList.get(i).mPageDb;
                int titleReeId = mConfigPageInfoList.get(i).mTitleResId;
                int contentResId = mConfigPageInfoList.get(i).mContentResId;
                if (this.mLogEnable) {
                    VSlog.d(TAG, " i = " + i + " config = " + mConfigPageInfoList.get(i).toString());
                }
                if (titleReeId != -1 && contentResId != -1) {
                    String title = this.mContext.getString(titleReeId);
                    String content = this.mContext.getString(contentResId);
                    if (!TextUtils.isEmpty(title) && !TextUtils.isEmpty(content)) {
                        if (!checked) {
                            Intent intent = new Intent(VIVO_DISPLAY_POLICY_BROADCAST);
                            intent.putExtra("from", "screen_resolution");
                            intent.putExtra("identify", identify);
                            intent.putExtra("isMultiple", true);
                            intent.addFlags(268435456);
                            intent.putExtra("title", title);
                            intent.putExtra("content", content);
                            if (this.mTargetPackage != null) {
                                intent.setPackage(this.mTargetPackage);
                            }
                            this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
                            mConfigPageInfoList.get(i).mBroadcastCount++;
                            String countUrl = mConfigPageInfoList.get(i).mPageDb + "_count";
                            Settings.Global.putInt(this.mContext.getContentResolver(), countUrl, mConfigPageInfoList.get(i).mBroadcastCount);
                            VSlog.d(TAG, "sendConfigPageBroadcast sendBroadcastNotice to pkg = " + this.mTargetPackage + " top = " + pkg + " notice count = " + mConfigPageInfoList.get(i).mBroadcastCount);
                        }
                    }
                    VSlog.w(TAG, "sendConfigPageBroadcast invalid title = " + title + " content = " + content);
                    return;
                }
                VSlog.w(TAG, "sendConfigPageBroadcast invalid  titleReeId = " + titleReeId + " contentResId = " + contentResId);
                return;
            }
        }
    }

    private void sendResolutionBroadcast(String pkg) {
        Intent intent = new Intent(VIVO_DISPLAY_POLICY_BROADCAST);
        intent.putExtra("from", "screen_resolution");
        intent.putExtra("identify", "framework.screen.resolution.notification.v2");
        intent.addFlags(268435456);
        if (this.mTargetPackage != null) {
            intent.setPackage(this.mTargetPackage);
        }
        this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
        VSlog.d(TAG, "sendResolutionBroadcast sendBroadcastNotice to pkg = " + this.mTargetPackage + " top = " + pkg);
    }

    private String getTopActivityPackageName() {
        String topPackageName = "";
        try {
            ActivityTaskManager.RootTaskInfo info = ActivityTaskManager.getService() != null ? ActivityTaskManager.getService().getFocusedRootTaskInfo() : null;
            if (info == null) {
                VSlog.e(TAG, "getTopActivityPackageName info = " + info);
            } else {
                ComponentName cn = info.topActivity;
                topPackageName = cn.getPackageName();
            }
            if (this.mLogEnable) {
                VSlog.d(TAG, "getTopActivityPackageName topPackageName = " + topPackageName);
            }
        } catch (Exception e) {
            VSlog.i(TAG, "getTopActivityPackageName failed " + e);
        }
        return topPackageName;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlePolicyWork() {
        String pkg;
        long time = SystemClock.elapsedRealtime();
        boolean send = this.mNextBroadcastTime == 0 || this.mNextBroadcastTime - time <= 0;
        if (this.mLogEnable) {
            VSlog.i(TAG, "send = " + send + " mNextBroadcastTime = " + this.mNextBroadcastTime + " time = " + time);
        }
        if (send && (pkg = getTopActivityPackageName()) != null && this.mTopPackage != null && this.mTopPackage.equals(pkg)) {
            if (isSCreenOn()) {
                if (this.mNextBroadcastTime != 0) {
                    sendBroadcastNotice(pkg);
                    if (LcmFeature.mIsDoubleIntervalTime) {
                        this.mIntervalsBroadcastTime *= 2;
                        VSlog.d(TAG, "Next send broadcast mIntervalsBroadcastTime = " + this.mIntervalsBroadcastTime);
                    }
                }
                this.mNextBroadcastTime = this.mIntervalsBroadcastTime + time;
                if (this.mContext != null) {
                    if (this.mCurrentUser == -10000) {
                        this.mCurrentUser = -2;
                    }
                    Settings.System.putLongForUser(this.mContext.getContentResolver(), VIVO_DISPLAY_POLICY_PUSH_NEXT_BROADCAST_TIME, this.mNextBroadcastTime, this.mCurrentUser);
                    return;
                }
                return;
            }
            VSlog.d(TAG, "screen is off now wait next time");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:33:0x006d  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void onPolicyDatabasesChanged(java.lang.String r2) {
        /*
            r1 = this;
            if (r2 == 0) goto L99
            int r0 = r2.hashCode()
            switch(r0) {
                case -1975922175: goto L62;
                case -1846158105: goto L57;
                case -1074499518: goto L4c;
                case -947185761: goto L41;
                case -444255891: goto L36;
                case -244275828: goto L2b;
                case 361885711: goto L20;
                case 716876861: goto L15;
                case 1835850233: goto La;
                default: goto L9;
            }
        L9:
            goto L6d
        La:
            java.lang.String r0 = "vivo_display_policy_intervals_broadcast_time"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L9
            r0 = 6
            goto L6e
        L15:
            java.lang.String r0 = "already_enter_screen_resolution_page"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L9
            r0 = 8
            goto L6e
        L20:
            java.lang.String r0 = "vivo_display_policy_push_next_broadcast_time"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L9
            r0 = 7
            goto L6e
        L2b:
            java.lang.String r0 = "vivo_screen_resolution"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L9
            r0 = 5
            goto L6e
        L36:
            java.lang.String r0 = "vivo_color_display_policy_push_delay_time"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L9
            r0 = 2
            goto L6e
        L41:
            java.lang.String r0 = "vivo_color_display_policy_target_pkg"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L9
            r0 = 3
            goto L6e
        L4c:
            java.lang.String r0 = "vivo_color_display_policy_push_log_enable"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L9
            r0 = 1
            goto L6e
        L57:
            java.lang.String r0 = "vivo_color_display_policy_push_enable"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L9
            r0 = 0
            goto L6e
        L62:
            java.lang.String r0 = "vivo_color_display_policy_top_pkg"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L9
            r0 = 4
            goto L6e
        L6d:
            r0 = -1
        L6e:
            switch(r0) {
                case 0: goto L95;
                case 1: goto L91;
                case 2: goto L8d;
                case 3: goto L89;
                case 4: goto L85;
                case 5: goto L81;
                case 6: goto L7d;
                case 7: goto L79;
                case 8: goto L75;
                default: goto L71;
            }
        L71:
            r1.onAccessiblityPageListDbChanged(r2)
            goto L99
        L75:
            r1.onUserCheckScreenResolutionChanged()
            goto L99
        L79:
            r1.onNextBroadcastTimeChanged()
            goto L99
        L7d:
            r1.onIntervalsBroadcastTimeChanged()
            goto L99
        L81:
            r1.onVivoScreenResolutionChanged()
            goto L99
        L85:
            r1.onPolicyTopPkgChanged()
            goto L99
        L89:
            r1.onPolicyTargetPkgChanged()
            goto L99
        L8d:
            r1.onPolicyDelayTimeChanged()
            goto L99
        L91:
            r1.onPolicyLogEnableChanged()
            goto L99
        L95:
            r1.onPolicyEnableChanged()
        L99:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.common.policy.VivoColorDisplayPolicyPushManager.onPolicyDatabasesChanged(java.lang.String):void");
    }

    private boolean isAccessiblityPolicyEnabled() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_COLOR_DISPLAY_POLICY_PUSH_ENABLE, 1, this.mCurrentUser) != 0;
    }

    private boolean isAccessiblityPolicyLogEnabled() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_COLOR_DISPLAY_POLICY_PUSH_LOG_ENABLE, 0, this.mCurrentUser) == 1;
    }

    private int accessiblityPolicyDelayTime() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_COLOR_DISPLAY_POLICY_PUSH_DELAY_TIME, 5000, this.mCurrentUser);
    }

    private String accessiblityPolicyTargetPkg() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        String pkg = Settings.System.getStringForUser(this.mContext.getContentResolver(), VIVO_COLOR_DISPLAY_POLICY_TARGET_PKG, this.mCurrentUser);
        return pkg == null ? DEFAULT_TARGET_PKG : pkg;
    }

    private String accessiblityPolicyTopPkg() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        String pkg = Settings.System.getStringForUser(this.mContext.getContentResolver(), VIVO_COLOR_DISPLAY_POLICY_TOP_PKG, this.mCurrentUser);
        return pkg == null ? "com.bbk.launcher2" : pkg;
    }

    private String accessiblityScreenResolution() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getStringForUser(this.mContext.getContentResolver(), "vivo_screen_resolution", this.mCurrentUser);
    }

    private long accessiblityIntervalsBroadcastTime() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getLongForUser(this.mContext.getContentResolver(), VIVO_DISPLAY_POLICY_PUSH_INTERVALS_BROADCAST_TIME, INTERVALS_BROADCAST_TIME, this.mCurrentUser);
    }

    private long accessiblityNextBroadcastTime() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getLongForUser(this.mContext.getContentResolver(), VIVO_DISPLAY_POLICY_PUSH_NEXT_BROADCAST_TIME, 0L, this.mCurrentUser);
    }

    private int accessiblityEnterSettings() {
        return Settings.Global.getInt(this.mContext.getContentResolver(), ALREADY_ENTER_SCREEN_RESOLUTION_PAGE, 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setDisplayPolicyEnableDbClose() {
        boolean enable = isAccessiblityPolicyEnabled();
        if (enable) {
            Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_COLOR_DISPLAY_POLICY_PUSH_ENABLE, 0, this.mCurrentUser);
        }
        VSlog.d(TAG, "setDisplayPolicyEnableDbClose able = " + enable);
    }

    private void onPolicyDelayTimeChanged() {
        synchronized (this.mDelayLock) {
            this.mPolicyDelayTime = accessiblityPolicyDelayTime();
            VSlog.d(TAG, "onPolicyDelayTimeChanged mPolicyDelayTime = " + this.mPolicyDelayTime);
            if (this.mPolicyDelayTime < 5000) {
                this.mPolicyDelayTime = 5000;
            }
            if (this.mPolicyEnable && this.mNoticePushHandler != null && this.mNoticePushHandler.hasMessages(0)) {
                this.mNoticePushHandler.removeMessages(0);
                this.mNoticePushHandler.sendMessageDelayed(this.mNoticePushHandler.obtainMessage(0), this.mPolicyDelayTime);
            }
        }
    }

    private void onPolicyLogEnableChanged() {
        boolean enabled = isAccessiblityPolicyLogEnabled();
        VSlog.d(TAG, "onPolicyLogEnableChanged enabled = " + enabled);
        this.mLogEnable = enabled;
    }

    private void onPolicyEnableChanged() {
        this.mPolicyEnable = isAccessiblityPolicyEnabled();
        VSlog.d(TAG, "onPolicyEnableChanged mPolicyEnable=" + this.mPolicyEnable);
        if (!this.mPolicyEnable) {
            stopDisplayPolicy();
        }
    }

    private void onPolicyTargetPkgChanged() {
        this.mTargetPackage = accessiblityPolicyTargetPkg();
        VSlog.d(TAG, "onPolicyTargetPkgChanged mTargetPackage=" + this.mTargetPackage);
    }

    private void onPolicyTopPkgChanged() {
        this.mTopPackage = accessiblityPolicyTopPkg();
        VSlog.d(TAG, "onPolicyTopPkgChanged mTopPackage=" + this.mTopPackage);
    }

    private void onVivoScreenResolutionChanged() {
        this.mScreenResolution = accessiblityScreenResolution();
        if (this.mScreenResolution != null && !this.mDisableOldPolicy) {
            setDisplayPolicyEnableDbClose();
        }
        VSlog.d(TAG, "onVivoScreenResolutionChanged mScreenResolution=" + this.mScreenResolution);
    }

    private void onUserCheckScreenResolutionChanged() {
        this.mUserAlreadyEnterSettings = accessiblityEnterSettings();
        if (this.mUserAlreadyEnterSettings == 1 && !this.mDisableOldPolicy) {
            setDisplayPolicyEnableDbClose();
        }
        VSlog.d(TAG, "onUserCheckScreenResolutionChanged mUserAlreadyEnterSettings=" + this.mUserAlreadyEnterSettings);
    }

    private void onIntervalsBroadcastTimeChanged() {
        this.mIntervalsBroadcastTime = accessiblityIntervalsBroadcastTime();
        VSlog.d(TAG, "onIntervalsBroadcastTimeChanged mIntervalsBroadcastTime=" + this.mIntervalsBroadcastTime);
    }

    private void onNextBroadcastTimeChanged() {
        this.mNextBroadcastTime = accessiblityNextBroadcastTime();
        VSlog.d(TAG, "onNextBroadcastTimeChanged mNextBroadcastTime=" + this.mNextBroadcastTime);
    }

    private boolean isSCreenOn() {
        int i;
        byte screenStatus = 0;
        int index = 0;
        PhysicalDisplayManager mPhysicalDisplayManager = PhysicalDisplayManager.getInstance();
        if (mPhysicalDisplayManager != null) {
            ArrayList<PhysicalDisplay> physicalDisplays = mPhysicalDisplayManager.getPhysicalDisplays();
            for (int i2 = 0; i2 < physicalDisplays.size(); i2++) {
                PhysicalDisplay display = physicalDisplays.get(i2);
                IBinder displayToken = display.getDisplayToken();
                boolean on = mPhysicalDisplayManager.getPhysicalDisplay(displayToken).isScreenOn();
                if (this.mLogEnable) {
                    VSlog.d(TAG, "display displayToken = " + displayToken + " on = " + on + " index = " + index);
                }
                if (index == 0) {
                    if (on) {
                        i = screenStatus | 1;
                    } else {
                        i = screenStatus & (-2);
                    }
                } else if (on) {
                    i = screenStatus | 2;
                } else {
                    i = screenStatus & (-3);
                }
                screenStatus = (byte) i;
                index++;
            }
        }
        if (this.mLogEnable) {
            VSlog.d(TAG, "screenStatus == " + ((int) screenStatus));
        }
        return screenStatus != 0;
    }

    private class NoticePushHandler extends Handler {
        private NoticePushHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            if (VivoColorDisplayPolicyPushManager.this.mPolicyQuit) {
                VSlog.d(VivoColorDisplayPolicyPushManager.TAG, "mPolicyQuit = " + VivoColorDisplayPolicyPushManager.this.mPolicyQuit + " msg.what = " + msg.what);
            }
            switch (msg.what) {
                case 0:
                    if (VivoColorDisplayPolicyPushManager.this.mLogEnable) {
                        VSlog.d(VivoColorDisplayPolicyPushManager.TAG, " mPolicyEnable = " + VivoColorDisplayPolicyPushManager.this.mPolicyEnable + " isDisplayResolutionUnChecked = " + VivoColorDisplayPolicyPushManager.this.isDisplayResolutionUnChecked() + " hasUncheckedPage = " + VivoColorDisplayPolicyPushManager.this.hasUncheckedPage());
                    }
                    if (VivoColorDisplayPolicyPushManager.this.mPolicyEnable) {
                        if (VivoColorDisplayPolicyPushManager.this.isDisplayResolutionUnChecked() || VivoColorDisplayPolicyPushManager.this.hasUncheckedPage()) {
                            VivoColorDisplayPolicyPushManager.this.handlePolicyWork();
                            break;
                        } else {
                            VivoColorDisplayPolicyPushManager.this.setDisplayPolicyEnableDbClose();
                            break;
                        }
                    }
                    break;
                case 1:
                    String url = (String) msg.obj;
                    VivoColorDisplayPolicyPushManager.this.onPolicyDatabasesChanged(url);
                    break;
            }
        }
    }

    private void setUpPageDb() {
        ContentResolver cr = this.mContext.getContentResolver();
        for (int i = 0; i < mConfigPageInfoList.size(); i++) {
            String pageDb = mConfigPageInfoList.get(i).mPageDb;
            cr.registerContentObserver(Settings.Global.getUriFor(pageDb), false, this.mContentObserver, this.mCurrentUser);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isDisplayResolutionUnChecked() {
        return !this.mDisableOldPolicy && this.mUserAlreadyEnterSettings == 0 && this.mScreenResolution == null;
    }

    private boolean isAllPageCheckedByUser() {
        boolean checked;
        synchronized (mConfigPageInfoList) {
            checked = true;
            int i = 0;
            while (true) {
                if (i >= mConfigPageInfoList.size()) {
                    break;
                }
                boolean ck = mConfigPageInfoList.get(i).mUserChecked;
                if (ck) {
                    i++;
                } else {
                    checked = false;
                    break;
                }
            }
        }
        return checked;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean hasUncheckedPage() {
        boolean hasPage;
        synchronized (mConfigPageInfoList) {
            hasPage = false;
            int i = 0;
            while (true) {
                if (i >= mConfigPageInfoList.size()) {
                    break;
                }
                boolean checked = mConfigPageInfoList.get(i).mUserChecked;
                int count = mConfigPageInfoList.get(i).mBroadcastCount;
                if (checked || count >= MAX_BROADCAST_COUNT) {
                    i++;
                } else {
                    hasPage = true;
                    break;
                }
            }
        }
        return hasPage;
    }

    private void onAccessiblityPageListDbChanged(String url) {
        synchronized (mConfigPageInfoList) {
            int i = 0;
            while (true) {
                if (i >= mConfigPageInfoList.size()) {
                    break;
                }
                String pageDb = mConfigPageInfoList.get(i).mPageDb;
                if (pageDb == null || !url.equals(pageDb)) {
                    i++;
                } else {
                    boolean userChecked = 1 == Settings.Global.getInt(this.mContext.getContentResolver(), pageDb, 0);
                    mConfigPageInfoList.get(i).mUserChecked = userChecked;
                    VSlog.d(TAG, "url db changed = " + url + " userChecked = " + userChecked);
                }
            }
        }
        if (isAllPageCheckedByUser()) {
            setDisplayPolicyEnableDbClose();
        }
    }

    private void accessiblityPageListDb() {
        synchronized (mConfigPageInfoList) {
            for (int i = 0; i < mConfigPageInfoList.size(); i++) {
                String pageDb = mConfigPageInfoList.get(i).mPageDb;
                String pageDbCount = mConfigPageInfoList.get(i).mPageDb + "_count";
                if (pageDb != null) {
                    boolean z = true;
                    if (1 != Settings.Global.getInt(this.mContext.getContentResolver(), pageDb, 0)) {
                        z = false;
                    }
                    boolean userChecked = z;
                    mConfigPageInfoList.get(i).mUserChecked = userChecked;
                    int count = Settings.Global.getInt(this.mContext.getContentResolver(), pageDbCount, 0);
                    mConfigPageInfoList.get(i).mBroadcastCount = count;
                    VSlog.d(TAG, "i = " + i + " pageDb = " + pageDb + " userChecked = " + userChecked + " count = " + count);
                }
            }
        }
    }

    private void parserConfigList() throws JSONException {
        String jsonContent = VivoLcmUtils.readJson(LcmContext.VIVO_DISPLAY_POLICY_PUSH_CONFIG_PATH);
        if (jsonContent != null) {
            try {
                JSONObject jsonObject = new JSONObject(jsonContent);
                JSONArray jsonArray = jsonObject.getJSONArray("config_list");
                for (int i = 0; i < jsonArray.length(); i++) {
                    ConfigPageInfo info = new ConfigPageInfo();
                    JSONObject menuObject = jsonArray.getJSONObject(i);
                    info.mPageDb = menuObject.getString("page_db").trim();
                    info.mPageIdentify = menuObject.getString("page_identify").trim();
                    info.mTitleResString = menuObject.getString("page_title_res").trim();
                    info.mContentResString = menuObject.getString("page_content_res").trim();
                    info.mTitleResId = getConfigResId(info.mTitleResString);
                    info.mContentResId = getConfigResId(info.mContentResString);
                    mConfigPageInfoList.add(info);
                    VSlog.d(TAG, "parserConfigList i = " + i + " info = " + info.toString());
                }
                accessiblityPageListDb();
            } catch (Exception e) {
                VSlog.e(TAG, "parser Json list fail!");
            }
        }
    }

    private int getConfigResId(String name) throws IllegalAccessException, NoSuchFieldException, IllegalArgumentException {
        try {
            Field field = R.string.class.getField(name);
            int resId = field.getInt(null);
            return resId;
        } catch (Exception e) {
            e.printStackTrace();
            VSlog.e(TAG, "getConfigResId  fail name = " + name);
            return -1;
        }
    }

    private class ConfigPageInfo {
        public int mBroadcastCount;
        public int mContentResId;
        public String mContentResString;
        public String mPageDb;
        public String mPageIdentify;
        public int mTitleResId;
        public String mTitleResString;
        public boolean mUserChecked;

        private ConfigPageInfo() {
            this.mTitleResId = -1;
            this.mContentResId = -1;
            this.mBroadcastCount = 0;
            this.mUserChecked = false;
            this.mPageDb = null;
            this.mPageIdentify = null;
            this.mTitleResString = null;
            this.mContentResString = null;
        }

        public String toString() {
            return "ConfigPageInfo : mPageDb = " + this.mPageDb + " mPageIdentify = " + this.mPageIdentify + " mUserChecked = " + this.mUserChecked + " mTitleResString = " + this.mTitleResString + " mContentResString = " + this.mContentResString + " mTitleResId = " + this.mTitleResId + " mContentResId = " + this.mContentResId + " mBroadcastCount = " + this.mBroadcastCount;
        }
    }
}
