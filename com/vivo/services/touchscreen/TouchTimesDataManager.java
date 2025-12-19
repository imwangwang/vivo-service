package com.vivo.services.touchscreen;

import android.os.Handler;
import android.os.SystemClock;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import org.json.JSONArray;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class TouchTimesDataManager {
    private static final boolean DBG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final int DISPALY_ID_BACK = 4096;
    private static final int DISPALY_ID_MAIN = 0;
    private static final int MAP_SIZE_MAX = 40;
    private long mAppValidTimesDelta;
    private Handler mHandler;
    private int mIndex;
    private String mLcmid;
    private Map<String, GameTouchTimesData> sDataMap = new ConcurrentHashMap();
    private String mFwVersion = "";
    private TouchTimesBaseClass mCurTimes = new TouchTimesBaseClass();
    private TouchTimesBaseClass mLastTimes = new TouchTimesBaseClass();
    private boolean mTrigerFirst = true;
    private String mLastGamePackageName = "";
    public int mLastEnterHighRate = 0;
    private int mCurEnterHighRate = 0;
    public long mLastEnterTimes = 0;
    private long mCurEnterTimes = 0;
    private String mCurGamePackageName = "";
    private boolean mReset = false;
    private String TAG = "BBKTouchGameinfo";
    private long mEnterTimesReal = 0;

    public TouchTimesDataManager(Handler handler, int displayid) {
        this.mHandler = handler;
        this.mIndex = displayid == 0 ? 0 : 1;
        this.TAG += "_index_" + Integer.toString(this.mIndex);
        VSlog.i(this.TAG, "TouchTimesDataManager create! mIndex = " + this.mIndex);
    }

    public GameTouchTimesData getDataObjFromMap(String pkg, int gear) {
        StringBuffer sb = new StringBuffer();
        sb.append(pkg).append("_").append(gear);
        String name = sb.toString();
        VSlog.i(this.TAG, "name = " + name);
        if (this.sDataMap.size() > 40) {
            VSlog.i(this.TAG, "map over size: " + this.sDataMap.size());
            return null;
        }
        if (!this.sDataMap.containsKey(name)) {
            VSlog.i(this.TAG, "need create GameTouchTimesData, pkg = " + pkg + " grear =" + gear);
            this.sDataMap.put(name, new GameTouchTimesData(pkg, gear));
        }
        return this.sDataMap.get(name);
    }

    public void updateFwVersion(String fw) {
        this.mFwVersion = fw;
    }

    public void updateLcmid(String lcmId) {
        this.mLcmid = lcmId;
    }

    public String getFwVersion() {
        return this.mFwVersion;
    }

    public String getLcmid() {
        return this.mLcmid;
    }

    public void updateMainThread() throws ExecutionException, InterruptedException, TimeoutException {
        this.mCurTimes.updateTimeValues(this.mIndex);
        this.mCurEnterTimes = SystemClock.elapsedRealtime();
        this.mEnterTimesReal = System.currentTimeMillis();
        if (this.mTrigerFirst) {
            this.mLastGamePackageName = this.mCurGamePackageName;
            this.mLastEnterHighRate = this.mCurEnterHighRate;
        }
        addTimesDeltaToDataMap(this.mLastGamePackageName, this.mLastEnterHighRate, this.mTrigerFirst || this.mReset);
        this.mCurTimes.copyTo(this.mLastTimes);
        this.mLastGamePackageName = this.mCurGamePackageName;
        this.mLastEnterHighRate = this.mCurEnterHighRate;
        this.mLastEnterTimes = this.mCurEnterTimes;
        this.mTrigerFirst = false;
    }

    private void updateGameGrearValues(String pkg, int enterHighRate) {
        this.mCurGamePackageName = pkg;
        if (this.mCurGamePackageName.isEmpty()) {
            this.mCurGamePackageName = "null";
        }
        this.mCurEnterHighRate = enterHighRate;
    }

    public void triggerUpdate(String pkg, int enterHighRate, boolean reset, int msgWhat) {
        if (pkg == null) {
            return;
        }
        updateGameGrearValues(pkg, enterHighRate);
        this.mReset = reset;
        VSlog.i(this.TAG, "triggerUpdate: " + this.mCurGamePackageName + " rate grear: " + this.mCurEnterHighRate + " index " + this.mIndex);
        sendMessage(msgWhat);
    }

    public void triggerUpdateBlock(String pkg, int enterHighRate, boolean reset) throws ExecutionException, InterruptedException, TimeoutException {
        if (pkg == null) {
            return;
        }
        updateGameGrearValues(pkg, enterHighRate);
        this.mReset = reset;
        VSlog.i(this.TAG, "triggerUpdateBlock: " + this.mCurGamePackageName + "rate grear: " + this.mCurEnterHighRate + " index " + this.mIndex);
        updateMainThread();
    }

    private void addTimesDeltaToDataMap(String pkg, int grear, boolean reset) {
        GameTouchTimesData data = getDataObjFromMap(pkg, grear);
        VSlog.i(this.TAG, "addTimesDeltaToDataMap pkg: " + pkg + " grear: " + grear);
        TouchTimesBaseClass timesDelta = this.mCurTimes.subTract(this.mLastTimes);
        long appValidTimesDelta = this.mCurEnterTimes - this.mLastEnterTimes;
        if (data != null) {
            if (reset) {
                data.increaseTimesValue(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L);
            } else {
                data.increaseTimesValue(appValidTimesDelta, timesDelta);
                data.updateAppUseDuration(this.mEnterTimesReal, appValidTimesDelta);
            }
        }
    }

    public void clearDataMap() {
        this.sDataMap.clear();
    }

    private void sendMessage(int what) {
        this.mHandler.sendMessage(this.mHandler.obtainMessage(what, this.mIndex, 0));
    }

    public String dump() {
        JSONArray jsonArray = new JSONArray();
        for (Map.Entry<String, GameTouchTimesData> entry : this.sDataMap.entrySet()) {
            GameTouchTimesData data = entry.getValue();
            entry.getKey();
            Map<String, String> dataMap = data.dumpMap();
            JSONObject jsonObject = new JSONObject(dataMap);
            jsonArray.put(jsonObject);
        }
        String dumpResult = jsonArray.toString();
        VSlog.i(this.TAG, dumpResult);
        return dumpResult;
    }

    public String dumpApp() {
        JSONArray jsonArray = new JSONArray();
        for (Map.Entry<String, GameTouchTimesData> entry : this.sDataMap.entrySet()) {
            GameTouchTimesData data = entry.getValue();
            entry.getKey();
            Map<String, String> dataMap = data.dumpMapApp();
            JSONObject jsonObject = new JSONObject(dataMap);
            jsonArray.put(jsonObject);
        }
        String dumpResult = jsonArray.toString();
        VSlog.i(this.TAG, dumpResult);
        return dumpResult;
    }
}
