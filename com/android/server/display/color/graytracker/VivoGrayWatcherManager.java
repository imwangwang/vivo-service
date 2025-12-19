package com.android.server.display.color.graytracker;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.SystemClock;
import android.provider.Settings;
import com.android.server.display.common.callback.IGrayTrackerCallBack;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoWindowGrayState;
import com.vivo.common.VivoCloudData;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.rms.ProcessList;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.PrintWriter;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.UUID;
import org.json.JSONException;
import org.json.JSONObject;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoGrayWatcherManager implements PackageActivityListener, IGrayTrackerCallBack {
    private static final int BLACK_SCREEN_ERROR_CODE = 1;
    private static final float DEFAULT_GRAY_WATCH_PERCENTAGE = 99.9f;
    private static final String DEFAULT_LOGSYSTEM_EVENT_ID = LcmFeature.mLogSystemEventId;
    private static final int DEFAULT_LOGSYSTEM_LONG_LINES = 10000;
    private static final long DEFAULT_TRIGGER_ABNORMAL_INFO_DURATION_TIME = 600000;
    private static final long DEFAULT_TRIGGER_DURATION_TIME = 5000;
    private static final String ET_EVENT_ID_BLCK_GRAY = "F497|10011";
    private static final String ET_MODULE_ID = "F497";
    private static final int GRAY_WATCH_CLOSE = 0;
    private static final int GRAY_WATCH_OPEN = 1;
    private static final int LOGSYSTEM_MODULE_ID = 5700;
    private static final String TAG = "VivoGrayWatcherManager";
    private static final String VERSION = "1.0.0";
    private static final String VIVO_GRAY_WATCH_ABNORMAL_INFO_DURATION_TIME = "vivo_gray_watch_abnormal_info_duration_time";
    private static final String VIVO_GRAY_WATCH_DURATION_TIME = "vivo_gray_watch_duration_time";
    private static final String VIVO_GRAY_WATCH_ENABLE = "vivo_gray_watch_enable";
    private static final String VIVO_GRAY_WATCH_LOGSYSTEM_EVENT_ID = "vivo_gray_watch_logsystem_event_id";
    private static final String VIVO_GRAY_WATCH_PERCENTAGE = "vivo_gray_watch_percentage";
    private static volatile VivoGrayWatcherManager mVivoGrayWatcherManager;
    private Context mContext;
    private String mCurActivity;
    private String mCurPkg;
    private long mGrayWatchDurationTime;
    private float mGrayWatchPercentage;
    private boolean mIsEnableWatch;
    private boolean mIsRigisted;
    private String mLogSystemEventId;
    private long mTriggerAbnormalInforDurationTime;
    private int mCurrentUser = ProcessList.INVALID_ADJ;
    private int mTriggerCount = 0;
    private int mCurDisplayId = 0;
    private long mNextCalculateTime = 0;
    private long mTriggeStartTime = 0;
    private long mTriggerSystemStartTime = 0;
    private long mTriggerDurationTime = 0;
    private long mNextBroadcastTime = 0;
    private ContentObserver mContentObserver = null;

    private VivoGrayWatcherManager(Context c) {
        this.mGrayWatchDurationTime = 5000L;
        this.mTriggerAbnormalInforDurationTime = 600000L;
        this.mGrayWatchPercentage = DEFAULT_GRAY_WATCH_PERCENTAGE;
        this.mIsEnableWatch = false;
        this.mIsRigisted = false;
        this.mLogSystemEventId = DEFAULT_LOGSYSTEM_EVENT_ID;
        this.mContext = c;
        this.mIsEnableWatch = accessiblityGrayWatcherEnable();
        this.mGrayWatchDurationTime = accessiblityGrayWatcherDurationTime();
        this.mGrayWatchPercentage = accessiblityGrayWatcherPercentage();
        this.mTriggerAbnormalInforDurationTime = accessiblityGrayWatcherAbnormalInfoDurationTime();
        this.mLogSystemEventId = accessiblityLogSystemEventId();
        if (this.mIsEnableWatch) {
            ApplicationPackageObserver.getInstance(this.mContext).registerListener(this);
            VivoWindowGrayState.getInstance().registerWindowGrayStateListener(this);
            this.mIsRigisted = true;
        }
        setUp(-2);
        VSlog.d(TAG, "mIsEnableWatch = " + this.mIsEnableWatch + " mGrayWatchDurationTime = " + this.mGrayWatchDurationTime + " mGrayWatchPercentage = " + this.mGrayWatchPercentage + " mTriggerAbnormalInforDurationTime = " + this.mTriggerAbnormalInforDurationTime + " mLogSystemEventId = " + this.mLogSystemEventId);
    }

    public static VivoGrayWatcherManager getInstance(Context c) {
        if (mVivoGrayWatcherManager == null) {
            synchronized (VivoGrayWatcherManager.class) {
                if (mVivoGrayWatcherManager == null) {
                    mVivoGrayWatcherManager = new VivoGrayWatcherManager(c);
                }
            }
        }
        return mVivoGrayWatcherManager;
    }

    public static VivoGrayWatcherManager getInstance() {
        return mVivoGrayWatcherManager;
    }

    private void setUp(int userHandle) {
        this.mCurrentUser = userHandle;
        VSlog.d(TAG, "setUp userHandle=" + userHandle);
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(null) { // from class: com.android.server.display.color.graytracker.VivoGrayWatcherManager.1
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange, Uri uri) {
                    super.onChange(selfChange, uri);
                    String setting = uri == null ? null : uri.getLastPathSegment();
                    VSlog.d(VivoGrayWatcherManager.TAG, "onChange: setting=" + setting);
                    if (setting != null) {
                        VivoGrayWatcherManager.this.onDbDatabasesChanged(setting);
                    }
                }
            };
        }
        ContentResolver cr = this.mContext.getContentResolver();
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_GRAY_WATCH_ENABLE), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_GRAY_WATCH_DURATION_TIME), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_GRAY_WATCH_ABNORMAL_INFO_DURATION_TIME), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_GRAY_WATCH_PERCENTAGE), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_GRAY_WATCH_LOGSYSTEM_EVENT_ID), false, this.mContentObserver, this.mCurrentUser);
    }

    private boolean accessiblityGrayWatcherEnable() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return LcmFeature.mSupportBlackGrayWatcher && Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_GRAY_WATCH_ENABLE, 1, this.mCurrentUser) == 1;
    }

    private long accessiblityGrayWatcherDurationTime() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getLongForUser(this.mContext.getContentResolver(), VIVO_GRAY_WATCH_DURATION_TIME, 5000L, this.mCurrentUser);
    }

    private long accessiblityGrayWatcherAbnormalInfoDurationTime() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getLongForUser(this.mContext.getContentResolver(), VIVO_GRAY_WATCH_ABNORMAL_INFO_DURATION_TIME, 600000L, this.mCurrentUser);
    }

    private float accessiblityGrayWatcherPercentage() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getFloatForUser(this.mContext.getContentResolver(), VIVO_GRAY_WATCH_PERCENTAGE, DEFAULT_GRAY_WATCH_PERCENTAGE, this.mCurrentUser);
    }

    private String accessiblityLogSystemEventId() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        String id = Settings.System.getStringForUser(this.mContext.getContentResolver(), VIVO_GRAY_WATCH_LOGSYSTEM_EVENT_ID, this.mCurrentUser);
        return id != null ? id : DEFAULT_LOGSYSTEM_EVENT_ID;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:21:0x0041  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void onDbDatabasesChanged(java.lang.String r3) {
        /*
            r2 = this;
            if (r3 == 0) goto L5b
            int r0 = r3.hashCode()
            switch(r0) {
                case -1602202753: goto L36;
                case -1200535867: goto L2b;
                case -715517316: goto L20;
                case -181290221: goto L15;
                case 625979557: goto La;
                default: goto L9;
            }
        L9:
            goto L41
        La:
            java.lang.String r0 = "vivo_gray_watch_logsystem_event_id"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 4
            goto L42
        L15:
            java.lang.String r0 = "vivo_gray_watch_percentage"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 3
            goto L42
        L20:
            java.lang.String r0 = "vivo_gray_watch_enable"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 0
            goto L42
        L2b:
            java.lang.String r0 = "vivo_gray_watch_abnormal_info_duration_time"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 2
            goto L42
        L36:
            java.lang.String r0 = "vivo_gray_watch_duration_time"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 1
            goto L42
        L41:
            r0 = -1
        L42:
            switch(r0) {
                case 0: goto L56;
                case 1: goto L52;
                case 2: goto L4e;
                case 3: goto L4a;
                case 4: goto L46;
                default: goto L45;
            }
        L45:
            goto L5a
        L46:
            r2.onLogSystemEventIdDataBaseChanged()
            goto L5a
        L4a:
            r2.onGrayWatchPercentageDatabaseChange()
            goto L5a
        L4e:
            r2.onGrayWatchAbnormalInfoDurationTimeDatabaseChange()
            goto L5a
        L52:
            r2.onGrayWatchDurationTimeDatabaseChange()
            goto L5a
        L56:
            r2.onGrayWatchEnableDatabaseChange()
        L5a:
            goto L63
        L5b:
            java.lang.String r0 = "VivoGrayWatcherManager"
            java.lang.String r1 = "onDbDatabasesChanged null url"
            vivo.util.VSlog.e(r0, r1)
        L63:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.graytracker.VivoGrayWatcherManager.onDbDatabasesChanged(java.lang.String):void");
    }

    private void onGrayWatchEnableDatabaseChange() {
        this.mIsEnableWatch = accessiblityGrayWatcherEnable();
        if (this.mIsEnableWatch) {
            if (!this.mIsRigisted) {
                ApplicationPackageObserver.getInstance(this.mContext).registerListener(this);
                VivoWindowGrayState.getInstance().registerWindowGrayStateListener(this);
                this.mIsRigisted = true;
                return;
            }
            return;
        }
        if (this.mIsRigisted) {
            ApplicationPackageObserver.getInstance(this.mContext).unregisterListener(this);
            VivoWindowGrayState.getInstance().unregisterWindowGrayStateListener(this);
            this.mIsRigisted = false;
        }
    }

    private void onGrayWatchDurationTimeDatabaseChange() {
        this.mGrayWatchDurationTime = accessiblityGrayWatcherDurationTime();
    }

    private void onGrayWatchAbnormalInfoDurationTimeDatabaseChange() {
        this.mTriggerAbnormalInforDurationTime = accessiblityGrayWatcherAbnormalInfoDurationTime();
    }

    private void onGrayWatchPercentageDatabaseChange() {
        this.mGrayWatchPercentage = accessiblityGrayWatcherPercentage();
    }

    private void onLogSystemEventIdDataBaseChanged() {
        this.mLogSystemEventId = accessiblityLogSystemEventId();
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundPackageChanged(String name) {
        this.mCurPkg = name;
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundActivityChanged(String name, int state) {
        this.mCurActivity = name;
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onSplitModeChanged(boolean isSplitMode) {
    }

    public boolean isEnableWatch() {
        return this.mIsEnableWatch;
    }

    public long getGrayWatchDurationTime() {
        return this.mGrayWatchDurationTime;
    }

    public long getGrayWathcerAbnormalInfoDurationTime() {
        return this.mTriggerAbnormalInforDurationTime;
    }

    public float getGrayWatchPercentage() {
        return this.mGrayWatchPercentage;
    }

    public String getNextBroadcastTime() {
        Date date = new Date(this.mNextCalculateTime);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String formattedDate = sdf.format(date);
        return this.mNextCalculateTime + " -> " + formattedDate;
    }

    private String getLogsystemEventId() {
        return this.mLogSystemEventId;
    }

    @Override // com.android.server.display.common.callback.IGrayTrackerCallBack
    public void onSampleComponentChange(int displayId, long[] sampleComponent) throws JSONException {
        if (this.mIsEnableWatch && sampleComponent != null && sampleComponent.length > 0) {
            long sum = 0;
            for (long j : sampleComponent) {
                sum += j;
            }
            if (sum > 0) {
                float percentage = (sampleComponent[0] / sum) * 100.0f;
                if (VivoGrayTrackerManager.getInstance() != null && VivoGrayTrackerManager.getInstance().isLogEnable()) {
                    VSlog.d(TAG, "onSampleContentChanged percentage == " + percentage + " sampleComponent[0] = " + sampleComponent[0] + " sum =" + sum + " mTriggerCount = " + this.mTriggerCount);
                }
                if (percentage > this.mGrayWatchPercentage) {
                    if (this.mTriggeStartTime == 0) {
                        this.mTriggeStartTime = SystemClock.elapsedRealtime();
                        this.mTriggerSystemStartTime = SystemClock.currentNetworkTimeMillis();
                    }
                    this.mTriggerCount++;
                    this.mTriggerDurationTime = SystemClock.elapsedRealtime() - this.mTriggeStartTime;
                    boolean isContinueBlackGray = this.mTriggerDurationTime >= this.mGrayWatchDurationTime;
                    VSlog.w(TAG, "Trigger black gray mTriggerCount = " + this.mTriggerCount + " mTriggerDurationTime = " + this.mTriggerDurationTime + " isContinueBlackGray = " + isContinueBlackGray + " percentage = " + percentage);
                    if (this.mTriggerCount > 1 && isContinueBlackGray) {
                        this.mCurDisplayId = displayId;
                        if (SystemClock.elapsedRealtime() >= this.mNextBroadcastTime) {
                            onBlckGrayTrigger();
                        }
                        cleanFlag(false);
                        return;
                    }
                    return;
                }
                cleanFlag(false);
            }
        }
    }

    public void cleanFlag(boolean fromScreenOff) {
        this.mTriggerCount = 0;
        this.mTriggeStartTime = 0L;
        this.mTriggerSystemStartTime = 0L;
        this.mTriggerDurationTime = 0L;
        if (VivoGrayTrackerManager.getInstance() == null || !VivoGrayTrackerManager.getInstance().isLogEnable()) {
            return;
        }
        VSlog.d(TAG, "Clean gray watcher flag =>" + (fromScreenOff ? " after all screen power off." : " normal clean."));
    }

    private void onBlckGrayTrigger() throws JSONException {
        onTriggerAbnormalInfoToVcode();
        onTriggerAbnormalInfoToLogSystem();
        this.mNextBroadcastTime = SystemClock.elapsedRealtime() + this.mTriggerAbnormalInforDurationTime;
        this.mNextCalculateTime = SystemClock.currentNetworkTimeMillis() + this.mTriggerAbnormalInforDurationTime;
    }

    private void onTriggerAbnormalInfoToVcode() {
        HashMap<String, String> messageMap = new HashMap<>();
        messageMap.put("uuid", UUID.randomUUID().toString());
        messageMap.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME, String.valueOf(this.mTriggerSystemStartTime));
        messageMap.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.ENDTIME, String.valueOf(this.mTriggerSystemStartTime + this.mTriggerDurationTime));
        messageMap.put("display_id", String.valueOf(this.mCurDisplayId));
        messageMap.put("cur_activity", this.mCurActivity);
        messageMap.put("cur_package", this.mCurPkg);
        try {
            EventTransfer.getInstance().singleEvent("F497", ET_EVENT_ID_BLCK_GRAY, this.mTriggerSystemStartTime, this.mTriggerDurationTime, messageMap);
            VSlog.i(TAG, "onTriggerAbnormalInfoToVcode messageMap = " + messageMap.toString());
        } catch (Exception e) {
            VSlog.e(TAG, "EventTransfer report error for " + e.getMessage());
        }
    }

    private void onTriggerAbnormalInfoToLogSystem() throws JSONException {
        VivoCloudData vCloudData = VivoCloudData.getInstance(this.mContext);
        if (vCloudData == null) {
            VSlog.e(TAG, "vCloudData null");
            return;
        }
        ArrayList<String> data = new ArrayList<>();
        JSONObject dt = new JSONObject();
        try {
            dt.put("extype", String.valueOf(1));
            String fullhash = computeStrSHA256(LcmProperty.mProductModel + LcmProperty.mProductVersion + LOGSYSTEM_MODULE_ID + VERSION + "11");
            String eventID = getLogsystemEventId();
            String eventData = VivoCloudData.initOneData(eventID, dt, fullhash, "empty");
            JSONObject eventDataJson = new JSONObject(eventData);
            eventDataJson.remove("logpath");
            eventDataJson.put("logcat_lines", String.valueOf(10000));
            eventDataJson.put("klog", String.valueOf(1));
            eventDataJson.put("logcat_lines", String.valueOf(10000));
            data.add(eventDataJson.toString());
            vCloudData.sendData(LOGSYSTEM_MODULE_ID, data);
            VSlog.i(TAG, "onTrigger abnormal info to LogSystem = " + data.toString());
        } catch (Exception e) {
            VSlog.e(TAG, "VivoCloudData report error for " + e.getMessage());
        }
    }

    private String computeStrSHA256(String input) throws NoSuchAlgorithmException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(input.getBytes());
            byte[] digest = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", Integer.valueOf(b & UnsignedBytes.MAX_VALUE)));
            }
            String sha256Hash = sb.toString();
            return sha256Hash;
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return "BlackGrayEvent";
        }
    }

    public void dumpGrayWatcher(PrintWriter pw) {
        pw.println("");
        pw.println(" --------- VivoGrayWatcherManager -------- ");
        pw.println("");
        pw.println(" ---- VivoGrayWatcherManager enable : " + isEnableWatch());
        pw.println("");
        pw.println(" ---- VivoGrayWatcherManager duration time : " + getGrayWatchDurationTime());
        pw.println("");
        pw.println(" ---- VivoGrayWatcherManager limit percentage : " + getGrayWatchPercentage());
        pw.println("");
        pw.println(" ---- VivoGrayWatcherManager trigger abnormal infor durationTime : " + getGrayWathcerAbnormalInfoDurationTime());
        pw.println("");
        pw.println(" ---- VivoGrayWatcherManager trigger abnormal infor next broadcast time : " + getNextBroadcastTime() + " wait: " + ((this.mNextBroadcastTime - SystemClock.elapsedRealtime()) / 1000) + "s");
        pw.println("");
        pw.println(" ---- VivoGrayWatcherManager Vcode module id : F497 event id : F497|10011");
        pw.println("");
        pw.println(" ---- VivoGrayWatcherManager LogSystem module id : 5700 event id : " + getLogsystemEventId());
        pw.println("");
        pw.println(" ---- VivoGrayWatcherManager Is attach to model : " + LcmFeature.mIsGrayWatcherAttachModel);
        pw.println("");
    }
}
