package com.vivo.services.touchscreen;

import android.os.Handler;
import com.vivo.common.utils.VLog;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AppInfoCollectController {
    private static final int DISPALY_ID_BACK = 4096;
    private static final int DISPALY_ID_MAIN = 0;
    private static final String TAG = "BBKTouchAppInfo";
    private static final int VCD_APP_USE_TIME_EVENT = 10043;
    private static final int VCD_GAME_CONTRL_PARA_EVENT = 10039;
    private static final int VCD_GAME_HIGH_RATE_GREAR_EVENT = 10020;
    private static final String VCD_TOUCH_MODULE_ID = "K322";
    private String mName;
    private int mVcdEventID;
    private int setParamsValue;
    private boolean needUpdate = true;
    private List<TouchTimesDataManager> mDataManagerArray = new ArrayList();
    private String mCurAppName = "";

    public int getSetParams() {
        return this.setParamsValue;
    }

    public void updateAppParmas(String pkg, int setValues) {
        this.mCurAppName = pkg;
        this.setParamsValue = setValues;
        this.needUpdate = true;
    }

    private TouchTimesDataManager getDataManager(int displayId) {
        int index = displayId == 0 ? 0 : 1;
        if (index < this.mDataManagerArray.size() && this.mDataManagerArray.get(index) != null) {
            TouchTimesDataManager dataManager = this.mDataManagerArray.get(index);
            return dataManager;
        }
        VSlog.e(TAG, "no valid TouchTimesDataManager! , display id = " + displayId);
        return null;
    }

    public AppInfoCollectController(String name, int eventID, Handler mhandle, boolean doubleScreen) {
        this.mName = name;
        this.mVcdEventID = eventID;
        VSlog.i(TAG, "need new TouchTimesDataManager ,eventID: " + this.mVcdEventID + "support double :" + doubleScreen);
        this.mDataManagerArray.add(new TouchTimesDataManager(mhandle, 0));
        if (doubleScreen) {
            this.mDataManagerArray.add(new TouchTimesDataManager(mhandle, 4096));
        }
    }

    public void triggerUpdateWhenLcdChange(int displayId, boolean reset, int msgWhat) {
        String pkg = this.mCurAppName;
        if (!this.needUpdate) {
            VSlog.i(TAG, "not suport update eventID info , eventID = " + this.mVcdEventID);
            return;
        }
        TouchTimesDataManager manager = getDataManager(displayId);
        if (manager != null) {
            manager.triggerUpdate(pkg, manager.mLastEnterHighRate, reset, msgWhat);
        }
    }

    public void triggerUpdate(int displayId, int enterHighRate, boolean reset, int msgWhat) {
        String pkg = this.mCurAppName;
        if (!this.needUpdate) {
            VSlog.i(TAG, "not suport update eventID info , eventID = " + this.mVcdEventID);
            return;
        }
        TouchTimesDataManager manager = getDataManager(displayId);
        if (manager != null) {
            manager.triggerUpdate(pkg, enterHighRate, reset, msgWhat);
        }
    }

    public void updatePannelInfo(int displayId, String fwVersion, String lcmid) {
        TouchTimesDataManager manager = getDataManager(displayId);
        if (manager != null) {
            manager.updateFwVersion(fwVersion);
            manager.updateLcmid(lcmid);
        }
    }

    public void updateMainThread(int displayId) throws ExecutionException, InterruptedException, TimeoutException {
        if (!this.needUpdate) {
            VSlog.i(TAG, "not suport update eventID info , eventID = " + this.mVcdEventID);
            return;
        }
        TouchTimesDataManager manager = getDataManager(displayId);
        if (manager != null) {
            manager.updateMainThread();
        }
    }

    public void reportToVcode(int displayId, int lcdOn, int cmdHandlerMsg) throws ExecutionException, InterruptedException, TimeoutException {
        if (displayId == 0) {
        }
        String packageName = this.mCurAppName;
        TouchTimesDataManager manager = getDataManager(displayId);
        if (manager == null) {
            return;
        }
        Map<String, String> vparams = new ConcurrentHashMap<>();
        vparams.put("uuid", UUID.randomUUID().toString());
        vparams.put("Fw", manager.getFwVersion());
        vparams.put("lcmid", manager.getLcmid());
        if (lcdOn == 1 && this.needUpdate) {
            manager.triggerUpdateBlock(packageName, manager.mLastEnterHighRate, false);
        }
        if (this.mVcdEventID == 10020) {
            String vbuf = manager.dump();
            vparams.put("gameGrearTime", vbuf);
        } else if (this.mVcdEventID == VCD_APP_USE_TIME_EVENT) {
            String vbuf2 = manager.dumpApp();
            vparams.put("AppTime", vbuf2);
        } else if (this.mVcdEventID != VCD_GAME_CONTRL_PARA_EVENT) {
            VLog.i(TAG, "unknown vcdEvent: " + this.mVcdEventID);
            return;
        } else {
            String vbuf3 = manager.dump();
            vparams.put("gameParam", vbuf3);
        }
        String vcdEventStr = "K322".concat("|").concat(Integer.toString(this.mVcdEventID));
        EventTransfer.getInstance().singleEvent("K322", vcdEventStr, System.currentTimeMillis(), 0L, vparams);
        manager.clearDataMap();
        if (lcdOn == 1 && this.needUpdate) {
            manager.triggerUpdate(packageName, manager.mLastEnterHighRate, true, cmdHandlerMsg);
        }
        this.needUpdate = true;
    }
}
