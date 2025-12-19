package com.vivo.services.touchscreen.touchvcd.statistics;

import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import com.vivo.services.touchscreen.TouchScreenPanelInfo;
import com.vivo.services.touchscreen.VtsVcdWaterModeTime;
import com.vivo.services.touchscreen.touchvcd.AbsVtsVcdEvent;
import com.vivo.services.touchscreen.touchvcd.VtsVcdInjector;
import com.vivo.services.touchscreen.touchvcd.VtsVcdLabel;
import com.vivo.services.touchscreen.touchvcd.VtsVcdManager;
import com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL1Cache;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL2Cache;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VtsVcdWaterMode {
    private static final int FINGER_MAX = 10;
    private static final int MSG_START_GAME_REPORT = 2;
    private static final int MSG_START_NORMAL_REPORT = 1;
    private static final String TAG = "BBKTouchScreenServiceServiceWaterMode";
    private String mFwVer;
    private Handler mHandler;
    private int mIndex;
    private String mLcmid;
    private int mRxNum;
    private int mTxNum;
    private VtsVcdManager mVtsVcdManager;
    private VtsVcdWaterModeTime mVtsVcdWaterModeTimeGame;
    private VtsVcdWaterModeTime mVtsVcdWaterModeTimeNormal;
    private boolean is_inter_water_mode = false;
    private boolean is_inter_game_state = false;
    int inter_water_mode = 0;
    int last_inter_water_mode = 0;
    int inter_game_battle = 0;
    int last_inter_game_battle = 0;
    long interval_time = 0;
    private HashMap<String, String> mWaterModeStatistics = new HashMap<>();
    private HashMap<String, String> mGameModeStatistics = new HashMap<>();
    private VtsVcdMonitor.DispatchCache mListener = new VtsVcdMonitor.DispatchCache() { // from class: com.vivo.services.touchscreen.touchvcd.statistics.VtsVcdWaterMode.1
        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.DispatchCache
        public void ReceiveMessage(int event, int screen, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            if (event != 3008) {
                return;
            }
            VtsVcdL1Cache cache = VtsVcdL1Cache.obtain();
            cache.initialize(vcdL1Cache);
            VtsVcdInjector.getInstance().getVtsVcdMonitor().dumpFrameData(event, screen, cache, false);
            Message msg = Message.obtain();
            msg.what = event;
            msg.obj = cache;
            msg.arg1 = screen;
            VtsVcdWaterMode.this.mHandler.sendMessage(msg);
        }
    };

    public VtsVcdWaterMode(Looper looper, VtsVcdManager manager, int screen) {
        this.mVtsVcdManager = null;
        this.mVtsVcdManager = manager;
        this.mHandler = new WorkerHandler(looper);
        screenInfoInit(screen);
        VtsVcdInjector.getInstance().getVtsVcdMonitor().registerCacheListener(this.mListener, screen);
        this.mVtsVcdWaterModeTimeNormal = new VtsVcdWaterModeTime();
        this.mVtsVcdWaterModeTimeGame = new VtsVcdWaterModeTime();
    }

    private void screenInfoInit(int screen) {
        TouchScreenPanelInfo mTouchScreenPanelInfo = TouchScreenPanelInfo.getInstance(screen);
        if (mTouchScreenPanelInfo != null) {
            this.mIndex = screen;
            this.mLcmid = mTouchScreenPanelInfo.getLcmid();
            this.mFwVer = mTouchScreenPanelInfo.getFwVer();
            this.mTxNum = mTouchScreenPanelInfo.getTxNum();
            this.mRxNum = mTouchScreenPanelInfo.getRxNum();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reportWaterModeInfo(VtsVcdL1Cache cache) throws ExecutionException, InterruptedException, TimeoutException {
        boolean z;
        long j;
        byte[] newData;
        long j2;
        boolean z2;
        try {
            this.inter_water_mode = cache.getWaterModeCommon();
            this.inter_game_battle = cache.getGameBattleCommon();
            this.interval_time = cache.getIntervalTime();
            byte[] newData2 = cache.getWaterDiffData();
            VSlog.e(TAG, "inter_water_mode is: " + this.inter_water_mode);
            VSlog.e(TAG, "inter_game_battle is: " + this.inter_game_battle);
            String pkg = this.mVtsVcdManager.getCurrentPkg();
            VSlog.e(TAG, "CurrentPkg is: " + pkg);
            long mEnterTimes = SystemClock.elapsedRealtime();
            long mEnterTimesReal = System.currentTimeMillis();
            VSlog.e(TAG, "mEnterTimesReal:" + mEnterTimesReal);
            if (this.inter_game_battle == 1 && this.last_inter_game_battle == 0) {
                if (1 != 0) {
                    this.is_inter_game_state = true;
                    this.mVtsVcdWaterModeTimeGame.setEnterInfo(pkg, mEnterTimes, mEnterTimesReal);
                    if (!this.is_inter_water_mode) {
                        newData2 = newData2;
                        z2 = true;
                    } else {
                        this.mVtsVcdWaterModeTimeGame.updateInterWaterModeCounts(1L);
                        this.mVtsVcdWaterModeTimeGame.startRecordTime(mEnterTimes, this.mIndex);
                        if (this.mVtsVcdWaterModeTimeGame.getInterWaterModeCounts() <= 10) {
                            z2 = true;
                            newData2 = newData2;
                            this.mVtsVcdWaterModeTimeGame.addDiffData(newData2, this.mVtsVcdWaterModeTimeGame.getInterWaterModeCounts(), mEnterTimesReal, pkg);
                        } else {
                            newData2 = newData2;
                            z2 = true;
                        }
                    }
                } else {
                    z2 = true;
                    this.is_inter_game_state = false;
                }
                z = z2;
                j = 0;
            } else if (this.inter_game_battle != 0 || this.last_inter_game_battle != 1 || !this.is_inter_game_state) {
                z = true;
                j = 0;
            } else {
                this.mVtsVcdWaterModeTimeGame.setOutInfo(mEnterTimes);
                if (this.is_inter_water_mode) {
                    z = true;
                    this.mVtsVcdWaterModeTimeGame.endRecordTime(mEnterTimes, this.mIndex, this.interval_time);
                    this.mVtsVcdWaterModeTimeGame.updateTimeValues();
                } else {
                    z = true;
                }
                j = 0;
                if (this.mVtsVcdWaterModeTimeGame.getInterWaterModeCounts() > 0) {
                    VSlog.e(TAG, "game report:" + this.mVtsVcdWaterModeTimeGame.getInterWaterModeCounts());
                    sendMessageReportGame();
                } else {
                    this.mVtsVcdWaterModeTimeGame.cleanInfo();
                    VSlog.e(TAG, "game no report:" + this.mVtsVcdWaterModeTimeGame.getInterWaterModeCounts());
                }
                this.is_inter_game_state = false;
            }
            if (this.inter_water_mode == z && this.last_inter_water_mode == 0) {
                VSlog.e(TAG, "inter of water_mode");
                this.is_inter_water_mode = z;
                this.interval_time = j;
                this.mVtsVcdWaterModeTimeNormal.updateInterWaterModeCounts(1L);
                this.mVtsVcdWaterModeTimeNormal.startRecordTime(mEnterTimes, this.mIndex);
                if (this.mVtsVcdWaterModeTimeNormal.getInterWaterModeCounts() > 10) {
                    newData = newData2;
                    j2 = 1;
                } else {
                    newData = newData2;
                    j2 = 1;
                    this.mVtsVcdWaterModeTimeNormal.addDiffData(newData2, this.mVtsVcdWaterModeTimeNormal.getInterWaterModeCounts(), mEnterTimesReal, pkg);
                }
                if (this.is_inter_game_state) {
                    this.mVtsVcdWaterModeTimeGame.updateInterWaterModeCounts(j2);
                    this.mVtsVcdWaterModeTimeGame.startRecordTime(mEnterTimes, this.mIndex);
                    if (this.mVtsVcdWaterModeTimeGame.getInterWaterModeCounts() <= 10) {
                        this.mVtsVcdWaterModeTimeGame.addDiffData(newData, this.mVtsVcdWaterModeTimeGame.getInterWaterModeCounts(), mEnterTimesReal, pkg);
                    }
                }
            } else if (this.inter_water_mode == 0 && this.last_inter_water_mode == z) {
                VSlog.e(TAG, "out of water_mode");
                this.is_inter_water_mode = false;
                this.mVtsVcdWaterModeTimeNormal.endRecordTime(mEnterTimes, this.mIndex, this.interval_time);
                this.mVtsVcdWaterModeTimeNormal.updateTimeValues();
                if (this.is_inter_game_state) {
                    this.mVtsVcdWaterModeTimeGame.endRecordTime(mEnterTimes, this.mIndex, this.interval_time);
                    this.mVtsVcdWaterModeTimeGame.updateTimeValues();
                }
            }
            this.last_inter_water_mode = this.inter_water_mode;
            this.last_inter_game_battle = this.inter_game_battle;
            this.mVtsVcdWaterModeTimeNormal.dumpValues();
            this.mVtsVcdWaterModeTimeGame.dumpValues();
        } catch (ArrayIndexOutOfBoundsException e) {
            VSlog.e(TAG, "reportWaterModeInfo is ArrayIndexOutOfBoundsException");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void triggerWaterModeReport(VtsVcdWaterModeTime mVtsVcdWaterModeTime, Map<String, String> vcodeParams, int isGameReport) throws ExecutionException, InterruptedException, TimeoutException {
        long mEnterTimes = SystemClock.elapsedRealtime();
        if (mVtsVcdWaterModeTime.getIsRecording()) {
            mVtsVcdWaterModeTime.endRecordTime(mEnterTimes, this.mIndex, this.interval_time);
            mVtsVcdWaterModeTime.updateTimeValues();
            mVtsVcdWaterModeTime.setIsRecording(true);
        }
        vcodeParams.put("uuid", UUID.randomUUID().toString());
        vcodeParams.put("Fw", this.mFwVer);
        vcodeParams.put("lcmid", this.mLcmid);
        vcodeParams.put("index", String.valueOf(this.mIndex));
        vcodeParams.put("isGameReport", String.valueOf(isGameReport));
        vcodeParams.put("InterFirstTime", String.valueOf(mVtsVcdWaterModeTime.getInterFirstTime()));
        vcodeParams.put("InterWaterModeTimes", String.valueOf(mVtsVcdWaterModeTime.getInterWaterModeTimes()));
        vcodeParams.put("InterWaterModeCounts", String.valueOf(mVtsVcdWaterModeTime.getInterWaterModeCounts()));
        vcodeParams.put("GameBattleTimes", String.valueOf(mVtsVcdWaterModeTime.getIntervalTime()));
        Map<String, String> dataMap = mVtsVcdWaterModeTime.dumpMapApp();
        JSONObject jsonObject = new JSONObject(dataMap);
        String dumpResult = jsonObject.toString();
        vcodeParams.put("WaterTouchTimes", dumpResult);
        vcodeParams.put("WaterDiffData", mVtsVcdWaterModeTime.getDiffData());
        vcodeParams.put("Version", "1.1");
        mVtsVcdWaterModeTime.cleanInfo();
        if (mVtsVcdWaterModeTime.getIsRecording()) {
            mVtsVcdWaterModeTime.setLastEnterTimes(mEnterTimes);
            mVtsVcdWaterModeTime.setInterWaterModeCounts(1L);
        }
    }

    private class VtsWaterModeEvent extends AbsVtsVcdEvent {
        public VtsWaterModeEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.EventNameWaterModeToReport, VtsVcdLabel.LabelVcodeWaterModeToReport);
            putHashMap(info);
        }
    }

    public void sendMessageReport() {
        Message msg = Message.obtain();
        msg.what = 1;
        msg.obj = null;
        this.mHandler.sendMessage(msg);
    }

    public void sendMessageReportGame() {
        Message msg = Message.obtain();
        msg.what = 2;
        msg.obj = null;
        this.mHandler.sendMessage(msg);
    }

    private class WorkerHandler extends Handler {
        public WorkerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws ExecutionException, InterruptedException, TimeoutException {
            int id = msg.what;
            VtsVcdL1Cache cache = (VtsVcdL1Cache) msg.obj;
            switch (id) {
                case 1:
                    try {
                        VtsVcdWaterMode.this.triggerWaterModeReport(VtsVcdWaterMode.this.mVtsVcdWaterModeTimeNormal, VtsVcdWaterMode.this.mWaterModeStatistics, 0);
                        if (VtsVcdWaterMode.this.mVtsVcdManager != null) {
                            VtsVcdWaterMode.this.mVtsVcdManager.triggerVtsEvent(VtsVcdWaterMode.this.new VtsWaterModeEvent(System.currentTimeMillis(), 0L, VtsVcdWaterMode.this.mWaterModeStatistics));
                            break;
                        }
                    } catch (NullPointerException e) {
                        VSlog.e(VtsVcdWaterMode.TAG, "touchWaterModeVcodeReport is NullPointerException");
                    }
                    break;
                case 2:
                    try {
                        VSlog.e(VtsVcdWaterMode.TAG, "report water_mode !");
                        VtsVcdWaterMode.this.triggerWaterModeReport(VtsVcdWaterMode.this.mVtsVcdWaterModeTimeGame, VtsVcdWaterMode.this.mGameModeStatistics, 1);
                        if (VtsVcdWaterMode.this.mVtsVcdManager != null) {
                            VtsVcdWaterMode.this.mVtsVcdManager.triggerVtsEvent(VtsVcdWaterMode.this.new VtsWaterModeEvent(System.currentTimeMillis(), 0L, VtsVcdWaterMode.this.mGameModeStatistics));
                            break;
                        }
                    } catch (NullPointerException e2) {
                        VSlog.e(VtsVcdWaterMode.TAG, "touchWaterModeVcodeReport is NullPointerException");
                        return;
                    }
                    break;
                case VtsVcdMonitor.VTS_NL_WATER_DATA_STATE /* 3008 */:
                    if (cache != null) {
                        VtsVcdWaterMode.this.reportWaterModeInfo(cache);
                        cache.recycle();
                        break;
                    }
                    break;
            }
        }
    }
}
