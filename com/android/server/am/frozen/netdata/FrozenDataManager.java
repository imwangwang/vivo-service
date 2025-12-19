package com.android.server.am.frozen.netdata;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.SparseArray;
import com.android.server.am.frozen.policy.FrozenQuicker;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.power.stats.StoreUtils;
import com.vivo.statistics.sdk.GatherManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import vivo.app.VivoFrameworkFactory;
import vivo.app.pem.AbsVivoEventManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FrozenDataManager extends BroadcastReceiver {
    private static final int FLAG_LONG_FROZEN = 58;
    private static final int LOOPER_TIME = 3600000;
    private static final int MAX_BEAN = 10;
    private static final String TAG = "FrozenDataManager";
    private static final int WHAT_ANR_TYPE = 5;
    private static final int WHAT_BINDER_FULL = 4;
    private static final int WHAT_FROZEN = 1;
    private static final int WHAT_FROZEN_FAIL = 3;
    private static final int WHAT_TRIGGER = 0;
    private static final int WHAT_UNFROZEN = 2;
    private static AbsVivoEventManager mVivoEventManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoEventManager((Context) null);
    private BgHandler mHandler;

    private FrozenDataManager() {
    }

    public static FrozenDataManager getInstance() {
        return Holder.INSTANCE;
    }

    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        if (this.mHandler != null) {
            this.mHandler.trigger(0);
        }
    }

    public void onFreezeStateChanged(FrozenDataInfo data) {
        if (data.state == 1) {
            frozen(data);
        } else {
            unfrozen(data);
        }
    }

    public void onFreezeFail(FrozenDataInfo data) {
        if (this.mHandler != null) {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(3, data));
        }
    }

    public void onANRException(FrozenDataInfo data) {
        if (this.mHandler != null) {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(5, data));
        }
        VSlog.d(TAG, "onANRException." + data.failReason);
    }

    public void onBinderFull(FrozenDataInfo data) {
        if (this.mHandler != null) {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(4, data));
        }
    }

    public void init(Context context, Looper l) {
        this.mHandler = new BgHandler(l);
        this.mHandler.sendEmptyMessageDelayed(0, StoreUtils.MILLIS_PER_HOUR);
    }

    private void frozen(FrozenDataInfo data) {
        if (this.mHandler != null) {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(1, data));
        }
    }

    private void unfrozen(FrozenDataInfo data) {
        if (this.mHandler != null) {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(2, data));
        }
    }

    private static class Holder {
        private static final FrozenDataManager INSTANCE = new FrozenDataManager();

        private Holder() {
        }
    }

    private static class BgHandler extends Handler {
        private final SparseArray<HashMap<String, FrozenDataBean>> mDataBeansList;
        private GatherManager mGatherManager;

        public BgHandler(Looper l) {
            super(l);
            this.mDataBeansList = new SparseArray<>(4);
            this.mGatherManager = GatherManager.getInstance();
            this.mDataBeansList.put(0, new HashMap<>());
            this.mDataBeansList.put(1, new HashMap<>());
            this.mDataBeansList.put(2, new HashMap<>());
            this.mDataBeansList.put(3, new HashMap<>());
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 0:
                    VSlog.d(FrozenDataManager.TAG, "Receive msg trigger.");
                    removeMessages(0);
                    sendEmptyMessageDelayed(0, StoreUtils.MILLIS_PER_HOUR);
                    trigger(10);
                    break;
                case 1:
                    FrozenDataInfo data = (FrozenDataInfo) msg.obj;
                    int uid = data.uid;
                    int caller = data.caller;
                    String pkg = data.pkgName;
                    HashMap<String, FrozenDataBean> map = this.mDataBeansList.get(caller);
                    if (map != null) {
                        FrozenDataBean bean = map.get(pkg);
                        long bgBeginTime = FrozenQuicker.getInstance().getBeginTime(uid, pkg);
                        if (bgBeginTime == 0) {
                            bgBeginTime = SystemClock.elapsedRealtime();
                        }
                        if (bean == null) {
                            map.put(pkg, new FrozenDataBean(uid, pkg, caller, bgBeginTime));
                        } else {
                            bean.updateFrozenTime(bgBeginTime);
                        }
                    }
                    StringBuilder pieData = new StringBuilder().append("pkg=").append(data.pkgName).append(",state=").append(data.state).append(",caller=").append(FrozenDataInfo.convertCaller(data.caller));
                    if (!TextUtils.isEmpty(data.processName)) {
                        pieData.append(",process=").append(data.processName);
                    }
                    VSlog.d(FrozenDataManager.TAG, "notify frozen: " + ((Object) pieData));
                    if (FrozenDataManager.mVivoEventManager != null) {
                        FrozenDataManager.mVivoEventManager.noteEvent("POWER_ID_FROZEN_DATA", pieData.toString());
                        break;
                    }
                    break;
                case 2:
                    FrozenDataInfo data2 = (FrozenDataInfo) msg.obj;
                    HashMap<String, FrozenDataBean> map2 = this.mDataBeansList.get(data2.caller);
                    if (map2 != null) {
                        FrozenDataBean bean2 = map2.get(data2.pkgName);
                        if (bean2 == null) {
                            VSlog.d(FrozenDataManager.TAG, "Receive msg unfrozen, not send data pkgName = " + data2.pkgName);
                        } else {
                            bean2.unfrozen(data2.unfrozenReason);
                            sendEmptyMessage(0);
                        }
                    }
                    StringBuilder pieData2 = new StringBuilder().append("pkg=").append(data2.pkgName).append(",state=").append(data2.state).append(",reason=").append(data2.unfrozenReason).append(",caller=").append(FrozenDataInfo.convertCaller(data2.caller));
                    if (!TextUtils.isEmpty(data2.processName)) {
                        pieData2.append(",process=").append(data2.processName);
                    }
                    VSlog.d(FrozenDataManager.TAG, "notify thaw: " + ((Object) pieData2));
                    if (FrozenDataManager.mVivoEventManager != null) {
                        FrozenDataManager.mVivoEventManager.noteEvent("POWER_ID_FROZEN_DATA", pieData2.toString());
                        break;
                    }
                    break;
                case 3:
                    FrozenDataInfo data3 = (FrozenDataInfo) msg.obj;
                    if (data3 != null && data3.caller == 3) {
                        HashMap<String, FrozenDataBean> map3 = this.mDataBeansList.get(data3.caller);
                        if (map3 != null) {
                            FrozenDataBean bean3 = map3.get(data3.pkgName);
                            if (bean3 == null) {
                                bean3 = new FrozenDataBean(data3.uid, data3.pkgName, 3, 0L);
                                map3.put(data3.pkgName, bean3);
                            }
                            bean3.setfailFrozen(data3.failReason);
                            sendEmptyMessage(0);
                        }
                        StringBuilder pieData3 = new StringBuilder().append("pkg=").append(data3.pkgName).append(",state=2").append(",reason=").append(data3.convertFailReason()).append(",caller=").append(FrozenDataInfo.convertCaller(data3.caller));
                        VSlog.d(FrozenDataManager.TAG, "notify failed: " + ((Object) pieData3));
                        if (FrozenDataManager.mVivoEventManager != null) {
                            FrozenDataManager.mVivoEventManager.noteEvent("POWER_ID_FROZEN_DATA", pieData3.toString());
                            break;
                        }
                    }
                    break;
                case 4:
                    FrozenDataInfo data4 = (FrozenDataInfo) msg.obj;
                    if (data4 != null && data4.caller == 5) {
                        ArrayList<String> list = new ArrayList<>(1);
                        FrozenDataBean bean4 = new FrozenDataBean(data4.uid, data4.pkgName, 5);
                        bean4.setFailCnt();
                        list.add(bean4.toJSONString());
                        this.mGatherManager.gather("frozen", new Object[]{list});
                        break;
                    }
                    break;
                case 5:
                    FrozenDataInfo data5 = (FrozenDataInfo) msg.obj;
                    if (data5 != null && data5.caller == 6) {
                        ArrayList<String> list2 = new ArrayList<>(1);
                        FrozenDataBean bean5 = new FrozenDataBean(data5.uid, data5.pkgName, 6);
                        bean5.setAnrInfo(data5.state, data5.anrType, data5.frozenDuration, data5.anrToThawTime, data5.hasFgActivity);
                        list2.add(bean5.toJSONString());
                        this.mGatherManager.gather("frozen", new Object[]{list2});
                        break;
                    }
                    break;
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void trigger(int threshold) {
            for (int i = 0; i < this.mDataBeansList.size(); i++) {
                HashMap<String, FrozenDataBean> beans = this.mDataBeansList.valueAt(i);
                if (beans.size() > threshold) {
                    ArrayList<String> list = new ArrayList<>(beans.size());
                    Iterator<Map.Entry<String, FrozenDataBean>> it = beans.entrySet().iterator();
                    while (it.hasNext()) {
                        Map.Entry<String, FrozenDataBean> entry = it.next();
                        FrozenDataBean bean = entry.getValue();
                        if (bean.canUpload() || i == 3) {
                            list.add(bean.toJSONString());
                            it.remove();
                        }
                    }
                    if (list.size() > 0) {
                        this.mGatherManager.gather("frozen", new Object[]{list});
                    }
                }
            }
        }
    }

    private static class FrozenDataBean {
        private static final String TAG = "FrozenDataManager";
        private static final long UNKNOWN_TIME = -1;
        private long bgBeginTime;
        private long bgDur;
        private int caller;
        private int failCnt;
        private int[] failReason;
        private long frozenDur;
        private long frozenTime;
        private boolean isUnfrozen;
        String pkg;
        private int successCnt;
        int uid;
        private int unfrozenCnt;
        private int[] unfrozenReason;

        FrozenDataBean(int uid, String pkg, int caller) {
            this.frozenTime = SystemClock.elapsedRealtime();
            this.isUnfrozen = false;
            this.unfrozenReason = new int[FrozenDataInfo.getUnfrozenReasonSize()];
            this.failReason = new int[FrozenDataInfo.getFailReasonSize()];
            this.uid = uid;
            this.pkg = pkg;
            this.caller = caller;
        }

        public void updateFrozenTime() {
            this.frozenTime = SystemClock.uptimeMillis();
            this.isUnfrozen = false;
        }

        FrozenDataBean(int uid, String pkg, int caller, long bgBeginTime) {
            this.frozenTime = SystemClock.elapsedRealtime();
            this.isUnfrozen = false;
            this.unfrozenReason = new int[FrozenDataInfo.getUnfrozenReasonSize()];
            this.failReason = new int[FrozenDataInfo.getFailReasonSize()];
            this.uid = uid;
            this.pkg = pkg;
            this.caller = caller;
            this.bgBeginTime = bgBeginTime;
        }

        public void updateFrozenTime(long bgBeginTime) {
            this.frozenTime = SystemClock.elapsedRealtime();
            this.isUnfrozen = false;
            this.bgBeginTime = bgBeginTime;
        }

        void unfrozen(String reason) {
            int index = FrozenDataInfo.indexOfReason(reason);
            if (this.bgBeginTime == 0 || index < 0) {
                return;
            }
            int[] iArr = this.unfrozenReason;
            iArr[index] = iArr[index] + 1;
            this.unfrozenCnt++;
            this.successCnt++;
            long unfrozenTime = SystemClock.elapsedRealtime();
            if (unfrozenTime > this.bgBeginTime) {
                this.bgDur += unfrozenTime - this.bgBeginTime;
            }
            if (unfrozenTime > this.frozenTime && this.frozenTime != -1) {
                this.frozenDur += unfrozenTime - this.frozenTime;
            }
            if (SystemState.DEBUG) {
                VSlog.d(TAG, "After unfrozen: " + toString());
            }
            this.frozenTime = -1L;
            this.isUnfrozen = true;
        }

        void setfailFrozen(long reason) {
            for (int index = 0; index < FrozenDataInfo.FAIL_REASONS.size(); index++) {
                if ((FrozenDataInfo.FAIL_REASONS.keyAt(index).longValue() & reason) != 0) {
                    int[] iArr = this.failReason;
                    iArr[index] = iArr[index] + 1;
                }
            }
            int index2 = this.failCnt;
            this.failCnt = index2 + 1;
            this.frozenDur = 1L;
            this.isUnfrozen = true;
        }

        void setFailCnt() {
            this.failCnt++;
        }

        void setAnrInfo(int state, int anrType, long frozenDur, long anrToThawTime, boolean hasFgActivity) {
            this.frozenDur = frozenDur;
            this.isUnfrozen = state == 0;
            if (anrType >= 0 && anrType <= 4 && FrozenDataInfo.getFailReasonSize() >= 5) {
                this.failReason[anrType] = 1;
            }
            this.failCnt++;
            this.bgDur = anrToThawTime;
        }

        boolean canUpload() {
            return this.isUnfrozen && this.frozenDur > 0;
        }

        public String toJSONString() {
            HashMap<String, String> outVal = new HashMap<>();
            outVal.put("pkg", this.pkg);
            outVal.put("frozen_caller", Integer.toString(this.caller));
            outVal.put("frozen_total_dur", Long.toString(this.frozenDur));
            outVal.put("bg_total_dur", Long.toString(this.bgDur));
            outVal.put("success_cnt", Integer.toString(this.successCnt));
            outVal.put("unfrozen_cnt", Integer.toString(this.unfrozenCnt));
            outVal.put("unfrozen_reason", Arrays.toString(this.unfrozenReason));
            outVal.put("failure_cnt", Integer.toString(this.failCnt));
            outVal.put("failure_reason", Arrays.toString(this.failReason));
            return outVal.toString();
        }

        public String toString() {
            HashMap<String, String> outVal = new HashMap<>();
            outVal.put("uid", Integer.toString(this.uid));
            outVal.put("pkg", this.pkg);
            outVal.put("frozenTime", Long.toString(this.frozenTime));
            outVal.put("isUnfrozen", Boolean.toString(this.isUnfrozen));
            outVal.put("caller", FrozenDataInfo.convertCaller(this.caller));
            outVal.put("frozenDur", Long.toString(this.frozenDur));
            outVal.put("bgDur", Long.toString(this.bgDur));
            outVal.put("bgBeginTime", Long.toString(this.bgBeginTime));
            outVal.put("successCnt", Integer.toString(this.successCnt));
            outVal.put("unfreezeCnt", Integer.toString(this.unfrozenCnt));
            outVal.put("unfronzeReason", Arrays.toString(this.unfrozenReason));
            outVal.put("failure_cnt", Integer.toString(this.failCnt));
            outVal.put("failure_reason", Arrays.toString(this.failReason));
            return outVal.toString();
        }
    }
}
