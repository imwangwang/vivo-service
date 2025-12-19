package com.android.server.display.color.graytracker;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.hardware.display.DisplayedContentSample;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import android.view.DisplayEventReceiver;
import com.android.server.display.DisplayControl;
import com.android.server.display.color.VivoPartialUpdateController;
import com.android.server.display.color.dither.VivoDitherManager;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoDisplayState;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.rms.display.SfUtils;
import java.io.PrintWriter;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoGrayTrackerManager {
    private static final int DEFAULT_ALLOW_MODEL_TRACK_OFF = 0;
    private static final int DEFAULT_ALLOW_MODEL_TRACK_ON = 1;
    private static final long DEFAULT_DURATION = 1500;
    private static final int DEFAULT_ENERGY_SAVING_MODE_OFF = 0;
    private static final int DEFAULT_ENERGY_SAVING_MODE_ON = 1;
    private static final int DEFAULT_MAX_FRAMES = 60;
    private static final int DEFAULT_MAX_VSYNC_COUNT = 120;
    private static final int DEFAULT_MAX_VSYNC_RATE = 120;
    private static final int DEFAULT_SAMPLE_CHANNEL = 2;
    private static final int DEFAULT_SAMPLE_FRAMES = 10;
    private static final int GRAY_TRACKER_CLOSE = 0;
    private static final ArrayList<VivoGrayTrackerInfo> GRAY_TRACKER_LIST = new ArrayList<>();
    private static final int GRAY_TRACKER_LOG_CLOSE = 0;
    private static final int GRAY_TRACKER_LOG_OPEN = 1;
    private static final int GRAY_TRACKER_OPEN = 1;
    private static final int MSG_GRAY_TRACKING_FPS_CHANGED = 4;
    private static final int MSG_GRAY_TRACKING_POLICY_CHANGE = 2;
    private static final int MSG_GRAY_TRACKING_POLICY_STATUS_UPDATE = 3;
    private static final int MSG_GRAY_TRACKING_START = 0;
    private static final int MSG_GRAY_TRAKER_DATABASE_UPDATE = 1;
    private static final String TAG = "VivoGrayTrackerManager";
    private static final String VIVO_GLOBAL_GRAY_TRACKER_ALLOW_MODEL_TRACK = "vivo_global_gray_tracker_allow_model_track";
    private static final String VIVO_GLOBAL_GRAY_TRACKER_DELAY_TIME = "vivo_global_gray_tracker_delay_time";
    private static final String VIVO_GLOBAL_GRAY_TRACKER_ENERGY_SAVING_MODE = "vivo_global_gray_tracker_energy_saving_mode";
    private static final String VIVO_GLOBAL_GRAY_TRACKER_LOG_ENABLE = "vivo_global_gray_tracker_log_enable";
    private static final String VIVO_GLOBAL_GRAY_TRACKER_MAX_FRAMES = "vivo_global_gray_tracker_max_frames";
    private static final String VIVO_GLOBAL_GRAY_TRACKER_MAX_VSYNC_COUNT = "vivo_global_gray_tracker_max_vsync_count";
    private static final String VIVO_GLOBAL_GRAY_TRACKER_MAX_VSYNC_RATE = "vivo_global_gray_tracker_max_vsync_rate";
    private static final String VIVO_GLOBAL_GRAY_TRACKER_SAMPLE_CHANNEL = "vivo_global_gray_tracker_sample_channel";
    private static final String VIVO_GLOBAL_GRAY_TRACKER_SAMPLE_ENABLE = "vivo_global_gray_tracker_sample_enable";
    private static final String VIVO_GLOBAL_GRAY_TRACKER_SAMPLE_FRAMES = "vivo_global_gray_tracker_sample_frames";
    private static volatile VivoGrayTrackerManager mVivoGrayTrackerManager;
    private Context mContext;
    private DisplayFpsObserver mDisplayFpsObserver;
    private int mMaxVsyncRate = 120;
    private int mMaxVsyncCount = 120;
    private int mMaxFrames = 60;
    private int mSampleFrames = 10;
    private int mSampleChannel = 2;
    private int mCurrentUser = ProcessList.INVALID_ADJ;
    private int mDisplayCount = 0;
    private long mGrayTrackerDelayTime = DEFAULT_DURATION;
    private boolean mIsInitialized = false;
    private boolean mGlobalGrayTrackerEnable = false;
    private boolean mLogEnable = false;
    private boolean mIsPolicyRegisted = false;
    private boolean mIsEnergySavingMode = false;
    private boolean mAllowModelTrack = true;
    private HandlerThread mGrayTrackerThread = null;
    private GlobalGrayTrackerHandler mHandler = null;
    private ContentObserver mContentObserver = null;
    private VivoGrayTrackerPolicy mGrayTrackerPolicy = null;

    private VivoGrayTrackerManager(Context c) {
        this.mContext = null;
        this.mContext = c;
        initGrayTracker();
        VivoPartialUpdateController puController = VivoPartialUpdateController.getInstance(c);
        if (puController != null) {
            puController.setPartialUpdateListener(new PUListener());
        }
    }

    public static VivoGrayTrackerManager getInstance(Context c, int phase) {
        if (mVivoGrayTrackerManager == null) {
            synchronized (VivoGrayTrackerManager.class) {
                if (mVivoGrayTrackerManager == null) {
                    if (phase < 1000) {
                        return null;
                    }
                    mVivoGrayTrackerManager = new VivoGrayTrackerManager(c);
                }
            }
        }
        return mVivoGrayTrackerManager;
    }

    public static VivoGrayTrackerManager getInstance() {
        return mVivoGrayTrackerManager;
    }

    private void initGrayTracker() {
        initDbSettings();
        initThread();
        this.mGrayTrackerPolicy = new VivoGrayTrackerPolicy(this, this.mContext);
        this.mIsInitialized = initializeDisplay();
        setUp(-2);
        if (this.mGlobalGrayTrackerEnable) {
            VivoDisplayState.getInstance();
            VivoDisplayState.registerDisplayStateListener(this.mGrayTrackerPolicy, true);
            ApplicationPackageObserver.getInstance(this.mContext).registerListener(this.mGrayTrackerPolicy);
            this.mGrayTrackerPolicy.registerKeyGuardDissMissBroadCast();
            this.mIsPolicyRegisted = true;
        }
        this.mDisplayFpsObserver = new DisplayFpsObserver(this.mHandler);
        VSlog.d(TAG, "systemReady mIsInitialized = " + (this.mIsInitialized ? "success" : "fail") + " mGlobalGrayTrackerEnable = " + this.mGlobalGrayTrackerEnable);
    }

    private boolean initializeDisplay() {
        long[] physicalDisplayIds = DisplayControl.getPhysicalDisplayIds();
        if (physicalDisplayIds == null) {
            return false;
        }
        int mDisplayCount = physicalDisplayIds.length;
        VSlog.d(TAG, "get physical display conut = " + mDisplayCount);
        if (mDisplayCount <= 0) {
            return false;
        }
        for (int i = 0; i < physicalDisplayIds.length; i++) {
            IBinder displayToken = DisplayControl.getPhysicalDisplayToken(physicalDisplayIds[i]);
            boolean isInternal = SfUtils.isInternal(displayToken);
            VSlog.d(TAG, String.format("init PhysicalDisplay=%d isInternal=%s", Long.valueOf(physicalDisplayIds[i]), Boolean.valueOf(isInternal)));
            if (isInternal) {
                VivoGrayTrackerInfo grayTracker = new VivoGrayTrackerInfo(this, displayToken, physicalDisplayIds[i]);
                grayTracker.setMaxTrackerFrames(this.mMaxFrames);
                grayTracker.setSampleFps(this.mSampleFrames);
                grayTracker.setSampleChannel(this.mSampleChannel);
                GRAY_TRACKER_LIST.add(grayTracker);
            }
        }
        return true;
    }

    private void setUp(int userHandle) {
        this.mCurrentUser = userHandle;
        VSlog.d(TAG, "setUp userHandle=" + userHandle);
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(null) { // from class: com.android.server.display.color.graytracker.VivoGrayTrackerManager.1
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange, Uri uri) {
                    super.onChange(selfChange, uri);
                    String setting = uri == null ? null : uri.getLastPathSegment();
                    VSlog.d(VivoGrayTrackerManager.TAG, "onChange: setting=" + setting);
                    if (setting != null && VivoGrayTrackerManager.this.mHandler != null) {
                        Message msg = VivoGrayTrackerManager.this.mHandler.obtainMessage(1);
                        msg.obj = setting;
                        VivoGrayTrackerManager.this.mHandler.sendMessage(msg);
                    }
                }
            };
        }
        ContentResolver cr = this.mContext.getContentResolver();
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_GLOBAL_GRAY_TRACKER_SAMPLE_ENABLE), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_GLOBAL_GRAY_TRACKER_LOG_ENABLE), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_GLOBAL_GRAY_TRACKER_DELAY_TIME), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_GLOBAL_GRAY_TRACKER_MAX_FRAMES), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_GLOBAL_GRAY_TRACKER_SAMPLE_FRAMES), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_GLOBAL_GRAY_TRACKER_SAMPLE_CHANNEL), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_GLOBAL_GRAY_TRACKER_ENERGY_SAVING_MODE), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_GLOBAL_GRAY_TRACKER_MAX_VSYNC_RATE), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_GLOBAL_GRAY_TRACKER_MAX_VSYNC_COUNT), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_GLOBAL_GRAY_TRACKER_ALLOW_MODEL_TRACK), false, this.mContentObserver, this.mCurrentUser);
    }

    private void initDbSettings() {
        this.mGlobalGrayTrackerEnable = isAccessiblityGlobalGrayTrackerEnabled();
        this.mLogEnable = isAccessiblityGrayTrackerLogEnabled();
        this.mGrayTrackerDelayTime = accessiblityGrayTrackerDelayTime();
        this.mMaxFrames = accessiblityGrayTrackerMaxFrames();
        this.mSampleFrames = accessiblityGrayTrackerSampleFrames();
        this.mSampleChannel = accessiblityGrayTrackerSampleChannel();
        this.mIsEnergySavingMode = isAccessiblityGrayTrackerEnergySavingModeEnabled();
        this.mMaxVsyncRate = accessiblityGrayTrackerMaxVsyncRate();
        this.mMaxVsyncCount = accessiblityGrayTrackerMaxVsyncCount();
        this.mAllowModelTrack = accessiblityAllowModelTrack();
    }

    private void initThread() {
        if (this.mGrayTrackerThread == null) {
            this.mGrayTrackerThread = new HandlerThread("VivoGrayTrackerThread");
            this.mGrayTrackerThread.start();
        }
        if (this.mHandler == null) {
            this.mHandler = new GlobalGrayTrackerHandler(this.mGrayTrackerThread.getLooper());
        }
    }

    private class GlobalGrayTrackerHandler extends Handler {
        private GlobalGrayTrackerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws NumberFormatException {
            switch (msg.what) {
                case 0:
                    if (VivoGrayTrackerManager.this.mGlobalGrayTrackerEnable) {
                        VivoGrayTrackerManager.this.starGrayTracking();
                        break;
                    }
                    break;
                case 1:
                    String url = (String) msg.obj;
                    VivoGrayTrackerManager.this.onDbDatabasesChanged(url);
                    break;
                case 2:
                    if (VivoGrayTrackerManager.this.mGlobalGrayTrackerEnable) {
                        VivoGrayTrackerManager.this.onGrayTrackerPolicyChange();
                        break;
                    }
                    break;
                case 3:
                    if (VivoGrayTrackerManager.this.mGlobalGrayTrackerEnable) {
                        byte policy = (byte) msg.arg1;
                        boolean bitOn = msg.arg2 == 1;
                        VivoGrayTrackerManager.this.mGrayTrackerPolicy.updateGrayTrackingPolicy(bitOn, policy);
                        break;
                    }
                    break;
                case 4:
                    int configId = msg.arg1;
                    String displayId = (String) msg.obj;
                    long physicalDisplayId = Long.parseLong(displayId);
                    for (int i = VivoGrayTrackerManager.GRAY_TRACKER_LIST.size() - 1; i >= 0; i--) {
                        VivoGrayTrackerInfo grayTracker = (VivoGrayTrackerInfo) VivoGrayTrackerManager.GRAY_TRACKER_LIST.get(i);
                        if (grayTracker.getPhysicalDisplayId() == physicalDisplayId) {
                            grayTracker.setCurrentFpsConfigId(configId);
                            if (VivoGrayTrackerManager.this.mLogEnable) {
                                VSlog.i(VivoGrayTrackerManager.TAG, "onModeChanged physicalDisplayId = " + physicalDisplayId + " configId = " + configId + " curFps = " + grayTracker.getCurrentDisplayFps());
                            }
                        }
                    }
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void starGrayTracking() {
        boolean isPolicyEnergySaving;
        if (this.mHandler != null) {
            int i = 0;
            if (this.mHandler.hasMessages(0)) {
                return;
            }
            boolean isPolicyStop = this.mGrayTrackerPolicy.isPolicyStopTracking();
            boolean isPolicyEnergySaving2 = this.mGrayTrackerPolicy.isEnergySavingMode();
            boolean energySavingMode = this.mGlobalGrayTrackerEnable && !isPolicyStop && isPolicyEnergySaving2;
            boolean isExistContentNotReady = false;
            if (energySavingMode) {
                enableColorSampling();
            }
            int i2 = GRAY_TRACKER_LIST.size() - 1;
            while (i2 >= 0) {
                VivoGrayTrackerInfo grayTracker = GRAY_TRACKER_LIST.get(i2);
                int displayId = grayTracker.getDisplayId();
                if (!this.mGrayTrackerPolicy.isScreenOn(displayId) || !grayTracker.isGrayTrackerEnabled()) {
                    isPolicyEnergySaving = isPolicyEnergySaving2;
                } else {
                    boolean sampleContentReady = grayTracker.isSampleContentReady();
                    if (!sampleContentReady) {
                        long waitVsyncTime = grayTracker.getCurrentDisplayFps() != 0.0f ? (long) (1000.0f / grayTracker.getCurrentDisplayFps()) : 1000 / this.mMaxVsyncRate;
                        if (this.mHandler != null && this.mGlobalGrayTrackerEnable && !isPolicyStop) {
                            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(i), waitVsyncTime);
                            grayTracker.addDelayTime(waitVsyncTime);
                            if (this.mLogEnable) {
                                VSlog.i(TAG, "sampleContent not Ready get sample content next delay tiem :" + waitVsyncTime + " name = " + grayTracker.getName() + " curFps = " + grayTracker.getCurrentDisplayFps() + " WaitContentDelayTime = " + grayTracker.getWaitContentDelayTime());
                            }
                        }
                        isPolicyEnergySaving = isPolicyEnergySaving2;
                        if (grayTracker.getWaitContentDelayTime() < this.mGrayTrackerDelayTime) {
                            isExistContentNotReady = true;
                        } else {
                            boolean isExistContentNotReady2 = this.mLogEnable;
                            if (isExistContentNotReady2) {
                                VSlog.w(TAG, "WaitContentDelayTime  name = " + grayTracker.getName() + " time out will reset 0, time:" + grayTracker.getWaitContentDelayTime());
                            }
                            grayTracker.setWaitContentDelayTime(0L);
                            isExistContentNotReady = false;
                        }
                    } else {
                        grayTracker.startColorGrayTracker();
                        isPolicyEnergySaving = isPolicyEnergySaving2;
                    }
                }
                if (this.mLogEnable) {
                    VSlog.d(TAG, (displayId == 0 ? " primary display " : " secondary display ") + "isGrayTrackerEnabled = " + grayTracker.isGrayTrackerEnabled() + " isScreenOn = " + this.mGrayTrackerPolicy.isScreenOn(displayId) + " grayTracker WaitContentDelayTime = " + grayTracker.getWaitContentDelayTime() + " Global Tracker DelayTime = " + this.mGrayTrackerDelayTime + " isExistContentNotReady = " + isExistContentNotReady);
                }
                i2--;
                isPolicyEnergySaving2 = isPolicyEnergySaving;
                i = 0;
            }
            boolean isPolicyEnergySaving3 = isPolicyEnergySaving2;
            if (isExistContentNotReady) {
                return;
            }
            if (energySavingMode) {
                disableColorSampling();
            }
            if (this.mLogEnable) {
                VSlog.d(TAG, " mGlobalGrayTrackerEnable = " + this.mGlobalGrayTrackerEnable + " isPolicyStop = " + isPolicyStop + " isPolicyEnergySaving = " + isPolicyEnergySaving3);
            }
            if (this.mHandler != null && this.mGlobalGrayTrackerEnable && !isPolicyStop) {
                this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(0), this.mGrayTrackerDelayTime);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:36:0x007b  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void onDbDatabasesChanged(java.lang.String r3) {
        /*
            r2 = this;
            if (r3 == 0) goto La9
            int r0 = r3.hashCode()
            switch(r0) {
                case -2004465928: goto L70;
                case -1374222301: goto L65;
                case -960500088: goto L5a;
                case -130499739: goto L4e;
                case 1223884795: goto L43;
                case 1417277278: goto L38;
                case 1449610881: goto L2d;
                case 1493099820: goto L21;
                case 1572618531: goto L16;
                case 1857082027: goto Lb;
                default: goto L9;
            }
        L9:
            goto L7b
        Lb:
            java.lang.String r0 = "vivo_global_gray_tracker_energy_saving_mode"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 6
            goto L7c
        L16:
            java.lang.String r0 = "vivo_global_gray_tracker_max_vsync_rate"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 7
            goto L7c
        L21:
            java.lang.String r0 = "vivo_global_gray_tracker_max_vsync_count"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 8
            goto L7c
        L2d:
            java.lang.String r0 = "vivo_global_gray_tracker_sample_frames"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 4
            goto L7c
        L38:
            java.lang.String r0 = "vivo_global_gray_tracker_sample_enable"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 0
            goto L7c
        L43:
            java.lang.String r0 = "vivo_global_gray_tracker_max_frames"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 3
            goto L7c
        L4e:
            java.lang.String r0 = "vivo_global_gray_tracker_allow_model_track"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 9
            goto L7c
        L5a:
            java.lang.String r0 = "vivo_global_gray_tracker_sample_channel"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 5
            goto L7c
        L65:
            java.lang.String r0 = "vivo_global_gray_tracker_delay_time"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 2
            goto L7c
        L70:
            java.lang.String r0 = "vivo_global_gray_tracker_log_enable"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 1
            goto L7c
        L7b:
            r0 = -1
        L7c:
            switch(r0) {
                case 0: goto La4;
                case 1: goto La0;
                case 2: goto L9c;
                case 3: goto L98;
                case 4: goto L94;
                case 5: goto L90;
                case 6: goto L8c;
                case 7: goto L88;
                case 8: goto L84;
                case 9: goto L80;
                default: goto L7f;
            }
        L7f:
            goto La8
        L80:
            r2.onAllowModelTrackDatabaseChange()
            goto La8
        L84:
            r2.onGrayTrackerMaxVsyncCountDatabaseChange()
            goto La8
        L88:
            r2.onGrayTrackerMaxVsyncRateDatabaseChange()
            goto La8
        L8c:
            r2.onGrayTrackerEnergySavingModeDatabaseChange()
            goto La8
        L90:
            r2.onGrayTrackerSampleChannelDatabaseChange()
            goto La8
        L94:
            r2.onGrayTrackerSampleFramesDatabaseChange()
            goto La8
        L98:
            r2.onGrayTrackerMaxFramesDatabaseChange()
            goto La8
        L9c:
            r2.onGrayTrackerDelayTimeDatabaseChange()
            goto La8
        La0:
            r2.onGrayTrackerLogEnabledDatabaseChange()
            goto La8
        La4:
            r2.onGlobalGrayTrackerEnabledDatabaseChange()
        La8:
            goto Lb1
        La9:
            java.lang.String r0 = "VivoGrayTrackerManager"
            java.lang.String r1 = "onDbDatabasesChanged null url"
            vivo.util.VSlog.e(r0, r1)
        Lb1:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.graytracker.VivoGrayTrackerManager.onDbDatabasesChanged(java.lang.String):void");
    }

    private void onGlobalGrayTrackerEnabledDatabaseChange() {
        this.mGlobalGrayTrackerEnable = isAccessiblityGlobalGrayTrackerEnabled();
        VSlog.d(TAG, "mGlobalGrayTrackerEnable = " + this.mGlobalGrayTrackerEnable);
        if (this.mGlobalGrayTrackerEnable) {
            if (!this.mIsPolicyRegisted) {
                VivoDisplayState.getInstance();
                VivoDisplayState.registerDisplayStateListener(this.mGrayTrackerPolicy, true);
                ApplicationPackageObserver.getInstance(this.mContext).registerListener(this.mGrayTrackerPolicy);
                this.mGrayTrackerPolicy.registerKeyGuardDissMissBroadCast();
                this.mIsPolicyRegisted = true;
            }
        } else if (this.mIsPolicyRegisted) {
            VivoDisplayState.getInstance();
            VivoDisplayState.unregisterDisplayStateListener(this.mGrayTrackerPolicy);
            ApplicationPackageObserver.getInstance(this.mContext).unregisterListener(this.mGrayTrackerPolicy);
            this.mGrayTrackerPolicy.unRegisterKeyGuardDissMissBroadCast();
            this.mIsPolicyRegisted = false;
        }
        setGrayTrackerEnable(this.mGlobalGrayTrackerEnable);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onGrayTrackerPolicyChange() {
        if (this.mGrayTrackerPolicy.isPolicyStopTracking()) {
            if (isGrayTrackingEnable()) {
                setGrayTrackerEnable(false);
            }
        } else if (!isGrayTrackingEnable()) {
            setGrayTrackerEnable(true);
        }
    }

    private void onGrayTrackerLogEnabledDatabaseChange() {
        this.mLogEnable = isAccessiblityGrayTrackerLogEnabled();
        VSlog.d(TAG, "mLogEnable = " + this.mLogEnable);
    }

    private void onGrayTrackerDelayTimeDatabaseChange() {
        this.mGrayTrackerDelayTime = accessiblityGrayTrackerDelayTime();
        VSlog.d(TAG, "mGrayTrackerDelayTime = " + this.mGrayTrackerDelayTime);
    }

    private void onGrayTrackerMaxFramesDatabaseChange() {
        this.mMaxFrames = accessiblityGrayTrackerMaxFrames();
        setGrayTrackerEnable(false);
        for (int i = GRAY_TRACKER_LIST.size() - 1; i >= 0; i--) {
            VivoGrayTrackerInfo grayTracker = GRAY_TRACKER_LIST.get(i);
            grayTracker.setMaxTrackerFrames(this.mMaxFrames);
        }
        setGrayTrackerEnable(true);
        VSlog.d(TAG, "mMaxFrames = " + this.mMaxFrames);
    }

    private void onGrayTrackerSampleFramesDatabaseChange() {
        this.mSampleFrames = accessiblityGrayTrackerSampleFrames();
        setGrayTrackerEnable(false);
        for (int i = GRAY_TRACKER_LIST.size() - 1; i >= 0; i--) {
            VivoGrayTrackerInfo grayTracker = GRAY_TRACKER_LIST.get(i);
            grayTracker.setSampleFps(this.mSampleFrames);
        }
        setGrayTrackerEnable(true);
        VSlog.d(TAG, "mSampleFrames = " + this.mSampleFrames);
    }

    private void onGrayTrackerSampleChannelDatabaseChange() {
        this.mSampleChannel = accessiblityGrayTrackerSampleChannel();
        setGrayTrackerEnable(false);
        for (int i = GRAY_TRACKER_LIST.size() - 1; i >= 0; i--) {
            VivoGrayTrackerInfo grayTracker = GRAY_TRACKER_LIST.get(i);
            grayTracker.setSampleChannel(this.mSampleChannel);
        }
        setGrayTrackerEnable(true);
        VSlog.d(TAG, "mSampleChannel = " + this.mSampleChannel);
    }

    private void onGrayTrackerEnergySavingModeDatabaseChange() {
        this.mIsEnergySavingMode = isAccessiblityGrayTrackerEnergySavingModeEnabled();
        updatePolicyStatus(this.mIsEnergySavingMode, (byte) 32);
        VSlog.d(TAG, "mIsEnergySavingMode = " + this.mIsEnergySavingMode);
    }

    private void onGrayTrackerMaxVsyncRateDatabaseChange() {
        this.mMaxVsyncRate = accessiblityGrayTrackerMaxVsyncRate();
        VSlog.d(TAG, "mMaxVsyncRate = " + this.mMaxVsyncRate);
    }

    private void onGrayTrackerMaxVsyncCountDatabaseChange() {
        this.mMaxVsyncCount = accessiblityGrayTrackerMaxVsyncCount();
        VSlog.d(TAG, "mMaxVsyncCount = " + this.mMaxVsyncCount);
    }

    private void onAllowModelTrackDatabaseChange() {
        this.mAllowModelTrack = accessiblityAllowModelTrack();
        VSlog.d(TAG, "mAllowModelTrack = " + this.mAllowModelTrack);
    }

    private void enableColorSampling() {
        for (int i = GRAY_TRACKER_LIST.size() - 1; i >= 0; i--) {
            VivoGrayTrackerInfo grayTracker = GRAY_TRACKER_LIST.get(i);
            if (!grayTracker.isGrayTrackerEnabled()) {
                grayTracker.enableGrayTracker();
            }
        }
    }

    private void disableColorSampling() {
        for (int i = GRAY_TRACKER_LIST.size() - 1; i >= 0; i--) {
            VivoGrayTrackerInfo grayTracker = GRAY_TRACKER_LIST.get(i);
            if (grayTracker.isGrayTrackerEnabled()) {
                grayTracker.disableGrayTracker();
            }
        }
    }

    private boolean isAccessiblityGlobalGrayTrackerEnabled() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_SAMPLE_ENABLE, 1, this.mCurrentUser) != 0;
    }

    private boolean isAccessiblityGrayTrackerLogEnabled() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_LOG_ENABLE, 0, this.mCurrentUser) == 1;
    }

    private long accessiblityGrayTrackerDelayTime() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getLongForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_DELAY_TIME, DEFAULT_DURATION, this.mCurrentUser);
    }

    private int accessiblityGrayTrackerMaxFrames() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_MAX_FRAMES, 60, this.mCurrentUser);
    }

    private int accessiblityGrayTrackerSampleFrames() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_SAMPLE_FRAMES, 10, this.mCurrentUser);
    }

    private int accessiblityGrayTrackerSampleChannel() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_SAMPLE_CHANNEL, 2, this.mCurrentUser);
    }

    private boolean isAccessiblityGrayTrackerEnergySavingModeEnabled() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_ENERGY_SAVING_MODE, 0, this.mCurrentUser) == 1;
    }

    private int accessiblityGrayTrackerMaxVsyncRate() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_MAX_VSYNC_RATE, 120, this.mCurrentUser);
    }

    private int accessiblityGrayTrackerMaxVsyncCount() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_MAX_VSYNC_COUNT, 120, this.mCurrentUser);
    }

    private boolean accessiblityAllowModelTrack() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_ALLOW_MODEL_TRACK, 1, this.mCurrentUser) == 1;
    }

    public boolean isGrayTrackingEnable() {
        for (int i = GRAY_TRACKER_LIST.size() - 1; i >= 0; i--) {
            VivoGrayTrackerInfo grayTracker = GRAY_TRACKER_LIST.get(i);
            if (grayTracker.isGrayTrackerEnabled()) {
                return true;
            }
        }
        return false;
    }

    public boolean allowModelTracking() {
        return this.mAllowModelTrack;
    }

    public void updatePolicyStatus(boolean z, byte b) {
        if (this.mHandler != null) {
            Message messageObtainMessage = this.mHandler.obtainMessage();
            messageObtainMessage.what = 3;
            messageObtainMessage.arg1 = b;
            messageObtainMessage.arg2 = z ? 1 : 0;
            this.mHandler.sendMessage(messageObtainMessage);
        }
    }

    public boolean setEnergySavingMode(boolean z) {
        boolean zPutIntForUser = Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_ENERGY_SAVING_MODE, z ? 1 : 0, -2);
        VSlog.d(TAG, "setEnergySavingMode db on = " + z + (zPutIntForUser ? " success" : " fail"));
        return zPutIntForUser;
    }

    public boolean isEnergySavingMode() {
        return this.mIsEnergySavingMode;
    }

    public byte getCurrentGrayTrackerPolicy() {
        return this.mGrayTrackerPolicy.getGrayTrackingPolicy();
    }

    public VivoGrayTrackerPolicy getCurrentPolicy() {
        return this.mGrayTrackerPolicy;
    }

    public void notifyPolicyChange() {
        if (this.mHandler != null) {
            if (this.mHandler.hasMessages(2)) {
                this.mHandler.removeMessages(2);
            }
            this.mHandler.sendMessage(this.mHandler.obtainMessage(2));
        }
    }

    public long[] getGraySampleComponent(int display) {
        for (int i = GRAY_TRACKER_LIST.size() - 1; i >= 0; i--) {
            VivoGrayTrackerInfo grayTracker = GRAY_TRACKER_LIST.get(i);
            if (display == i) {
                long[] content = grayTracker.getGraySampleComponent();
                return content;
            }
        }
        return null;
    }

    public void setGrayTrackerEnable(boolean enable) {
        if (this.mLogEnable) {
            VSlog.d(TAG, "set setGrayTrackerEnable enable = " + enable);
        }
        if (enable) {
            if (!this.mGrayTrackerPolicy.isPolicyStopTracking()) {
                enableColorSampling();
                starGrayTracking();
                return;
            } else {
                VSlog.e(TAG, "set Gray Tracker enable fail policy is not intercepted!!");
                return;
            }
        }
        disableColorSampling();
        if (this.mHandler != null && this.mHandler.hasMessages(0)) {
            this.mHandler.removeMessages(0);
            if (this.mLogEnable) {
                VSlog.d(TAG, "stop GrayTracker");
            }
        }
    }

    public boolean setGlobalGrayTrackerDbEnable(boolean z) {
        boolean zPutIntForUser = Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_SAMPLE_ENABLE, z ? 1 : 0, -2);
        VSlog.d(TAG, "setGrayTrackerEnable db enable = " + z + (zPutIntForUser ? "success" : "fail"));
        return zPutIntForUser;
    }

    public boolean isGlobalGrayTrackerEnable() {
        return this.mGlobalGrayTrackerEnable;
    }

    public boolean setGrayTrackerDelayTime(long time) {
        if (time < 0) {
            VSlog.e(TAG, "fail set illegally time = " + time);
            return false;
        }
        boolean success = Settings.System.putLongForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_DELAY_TIME, time, -2);
        VSlog.d(TAG, "setGrayTrackerDelayTime db time = " + time + (success ? "success" : "fail"));
        return success;
    }

    public long getGrayTrackerDeleayTime() {
        return this.mGrayTrackerDelayTime;
    }

    public boolean setGrayTrackerSampleFrames(int frames) {
        if (frames <= 0) {
            VSlog.e(TAG, "fail set sample frames = " + frames);
            return false;
        }
        boolean success = Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_SAMPLE_FRAMES, frames, -2);
        VSlog.d(TAG, "setGrayTrackerSampleFrames frames = " + frames + (success ? "success" : "fail"));
        return success;
    }

    public int getSampleFrames() {
        return this.mSampleFrames;
    }

    public boolean setGrayTrackerMaxFrames(int frames) {
        if (frames <= 0) {
            VSlog.e(TAG, "fail set frames = " + frames);
            return false;
        }
        boolean success = Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_MAX_FRAMES, frames, -2);
        VSlog.d(TAG, "setGrayTrackerMaxFrames mMaxFrames = " + frames + (success ? "success" : "fail"));
        return success;
    }

    public int getMaxFrames() {
        return this.mMaxFrames;
    }

    public boolean setGrayTrackerSampleChannel(int channel) {
        if (channel < 0 || channel > DisplayedContentSample.ColorComponent.CHANNEL3.ordinal()) {
            VSlog.e(TAG, "fail set channel = " + channel);
            return false;
        }
        boolean success = Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_SAMPLE_CHANNEL, channel, -2);
        VSlog.d(TAG, "setGrayTrackerSampleChannel channel = " + channel + (success ? "success" : "fail"));
        return success;
    }

    public int getSampleChannel() {
        return this.mSampleChannel;
    }

    public boolean isLogEnable() {
        return this.mLogEnable;
    }

    public int getDisplayCount() {
        return this.mDisplayCount;
    }

    public boolean setGrayTrackerMaxVsyncRate(int rate) {
        if (rate <= 0) {
            VSlog.e(TAG, "fail set rate = " + rate);
            return false;
        }
        boolean success = Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_MAX_VSYNC_RATE, rate, -2);
        VSlog.d(TAG, "setGrayTrackerMaxVsyncRate rate = " + rate + (success ? "success" : "fail"));
        return success;
    }

    public int getMaxVsyncRate() {
        return this.mMaxVsyncRate;
    }

    public boolean setGrayTrackerMaxVsyncCount(int count) {
        if (count <= 0) {
            VSlog.e(TAG, "fail set count = " + count);
            return false;
        }
        boolean success = Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_GLOBAL_GRAY_TRACKER_MAX_VSYNC_COUNT, count, -2);
        VSlog.d(TAG, "setGrayTrackerMaxVsyncCount count = " + count + (success ? "success" : "fail"));
        return success;
    }

    public int getMaxVsyncCount() {
        return this.mMaxVsyncCount;
    }

    public void dumpAll(PrintWriter pw) {
        dumpGrayTracker(pw);
        dumpDither(pw);
    }

    public void dumpGrayTracker(PrintWriter pw) {
        pw.println("");
        pw.println("################### VIVO GRAY TRACKER MANAGER DUMPSYS ##################");
        pw.println("");
        pw.println(" --------- VivoGrayTrackerManager -------- ");
        pw.println("");
        pw.println("  Display conut  :  " + GRAY_TRACKER_LIST.size());
        pw.println("");
        pw.println(" ---- VivoGrayTrackerManager mIsInitialized : " + this.mIsInitialized);
        pw.println("");
        pw.println(" ---- VivoGrayTrackerManager mGlobalGrayTrackerEnable : " + this.mGlobalGrayTrackerEnable);
        pw.println("");
        pw.println(" ---- VivoGrayTrackerManager allow model use : " + this.mAllowModelTrack);
        pw.println("");
        pw.println(" ---- VivoGrayTrackerManager mLogEnable : " + this.mLogEnable);
        pw.println("");
        pw.println(" ---- VivoGrayTrackerManager mGrayTrackerDelayTime : " + this.mGrayTrackerDelayTime);
        pw.println("");
        pw.println(" ---- VivoGrayTrackerManager mIsPolicyRegisted : " + this.mIsPolicyRegisted);
        pw.println("");
        pw.println(" ---- VivoGrayTrackerManager getGrayTrackingPolicy : " + ((int) this.mGrayTrackerPolicy.getGrayTrackingPolicy()));
        pw.println("");
        pw.println(" ---- VivoGrayTrackerManager mIsEnergySavingMode : " + this.mIsEnergySavingMode);
        pw.println("");
        if (LcmFeature.mSupportBlackGrayWatcher && VivoGrayWatcherManager.getInstance() != null) {
            VivoGrayWatcherManager.getInstance().dumpGrayWatcher(pw);
        }
        this.mGrayTrackerPolicy.dump(pw);
        for (int i = 0; i < GRAY_TRACKER_LIST.size(); i++) {
            VivoGrayTrackerInfo info = GRAY_TRACKER_LIST.get(i);
            info.dump(pw);
        }
    }

    public void dumpDither(PrintWriter pw) {
        if (LcmFeature.mSupportDitherTracker) {
            VivoDitherManager.getInstance(this.mContext).dump(pw);
        } else {
            pw.println("Current project Dither feature is not support!!");
        }
    }

    private class PUListener implements VivoPartialUpdateController.PartialUpdateListener {
        private PUListener() {
        }

        @Override // com.android.server.display.color.VivoPartialUpdateController.PartialUpdateListener
        public void onPUEnableChange(boolean enable) {
            VivoGrayTrackerManager.this.updatePolicyStatus(enable, (byte) 32);
        }
    }

    private final class DisplayFpsObserver extends DisplayEventReceiver {
        public DisplayFpsObserver(Handler handler) {
            super(handler.getLooper(), 0, 3);
        }

        public void onModeChanged(long timestampNanos, long physicalDisplayId, int configId, long renderPeriod) {
            if (VivoGrayTrackerManager.this.mHandler != null) {
                if (VivoGrayTrackerManager.this.mHandler.hasMessages(4)) {
                    VivoGrayTrackerManager.this.mHandler.removeMessages(4);
                }
                Message msg = VivoGrayTrackerManager.this.mHandler.obtainMessage();
                msg.what = 4;
                msg.arg1 = configId;
                msg.obj = physicalDisplayId + "";
                VivoGrayTrackerManager.this.mHandler.sendMessage(msg);
            }
        }
    }
}
