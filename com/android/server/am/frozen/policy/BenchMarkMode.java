package com.android.server.am.frozen.policy;

import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import com.android.server.am.RMProcHelper;
import com.android.server.am.frozen.FrozenConfig;
import com.android.server.am.frozen.FrozenUtils;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.freezer.FreezeAppType;
import com.vivo.services.freezer.FreezerHandle;
import com.vivo.services.proxcali.GameSdkInfoListener;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class BenchMarkMode {
    private static final int MSG_ID_BENCH_MARK_TIME_OUT = 4;
    private static final int MSG_ID_CONTINOUS_START_TIME_OUT = 3;
    private static final int MSG_ID_DO_FROZEN = 0;
    private static final int MSG_ID_DO_THAW_BLACK_LIST = 2;
    private static final int MSG_ID_EXIT_MODEL = 1;
    public static String TAG = "BenchMarkMode";
    public static boolean inBenchmarkMode = false;
    public static boolean inContinousStart = false;
    public static boolean mInQosContinousStartScene = false;
    final ArrayList<String> BenchMarkApp;
    private boolean bHasDoThaw;
    private HashSet<FrozenAppRecord> mBlackListAppRecords;
    private HashSet<FrozenAppRecord> mConvenientLifeAppRecords;
    private FreezerHandle mFreezerHandle;
    private HashSet<FrozenAppRecord> mGameAppRecords;
    private BenchMarkModeHandler mHandler;
    private HashSet<FrozenAppRecord> mImAppRecords;
    private HashSet<FrozenAppRecord> mQuickOfficeAppRecords;
    private HashSet<FrozenAppRecord> mShortVideoAppRecords;
    private HashSet<FrozenAppRecord> mSocialCommunicationAppRecords;

    public static class Instance {
        private static final BenchMarkMode INSTANCE = new BenchMarkMode();
    }

    private BenchMarkMode() {
        this.mBlackListAppRecords = new HashSet<>();
        this.bHasDoThaw = false;
        this.BenchMarkApp = new ArrayList<String>() { // from class: com.android.server.am.frozen.policy.BenchMarkMode.1
            {
                add("com.tencent.mm");
                add("com.tencent.mobileqq");
                add(PivotConstant.PKG_WEIBO);
                add("com.eg.android.AlipayGphone");
                add(PivotConstant.PKG_TAOBAO);
                add("com.jingdong.app.mall");
                add("com.sankuai.meituan");
                add("com.upin.app");
                add("com.baidu.BaiduMap");
                add("com.Qunar");
                add("com.sdu.didi.psnger");
                add("com.mobike.mobikeapp");
                add("com.youku.phone");
                add("com.netease.cloudmusic");
                add("com.zhihu.android");
                add("com.MobileTicket");
                add(PivotConstant.PKG_DOUYIN);
                add("tv.danmaku.bili");
                add(PivotConstant.PKG_KING_HONOR);
                add(GameSdkInfoListener.GAME_PUBG_PKG);
            }
        };
        this.mFreezerHandle = FrozenQuicker.getInstance().getFreezeHandle();
        this.mHandler = new BenchMarkModeHandler(FrozenQuicker.getLooper());
    }

    public static BenchMarkMode getInstance() {
        return Instance.INSTANCE;
    }

    public void readyToFrozen(FrozenAppRecord appRecord) {
        this.mHandler.removeMessages(0, appRecord);
        this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(0, appRecord), 200L);
    }

    public void setContinousStart(boolean inContinousStart2) {
        inContinousStart = inContinousStart2;
        VSlog.i(TAG, "setContinousStart: " + inContinousStart2);
        if (inContinousStart2) {
            if (mInQosContinousStartScene) {
                setContinousStartScene(true);
            }
            this.mHandler.post(new Runnable() { // from class: com.android.server.am.frozen.policy.BenchMarkMode$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$setContinousStart$0();
                }
            });
            this.mHandler.removeMessages(3);
            return;
        }
        if (inBenchmarkMode) {
            VSlog.i(TAG, "is inBenchmarkMode ");
            return;
        }
        mInQosContinousStartScene = false;
        this.mHandler.removeMessages(3);
        this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(1), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
    }

    public void setBenchMarkMode(boolean inBenchmarkMode2) {
        inBenchmarkMode = inBenchmarkMode2;
        VSlog.i(TAG, "setBenchMarkMode: " + inBenchmarkMode2);
        if (inBenchmarkMode2) {
            this.mHandler.removeMessages(4);
        } else {
            if (inContinousStart) {
                VSlog.i(TAG, "is inContinousStart ");
                return;
            }
            mInQosContinousStartScene = false;
            this.mHandler.removeMessages(4);
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(1), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        }
    }

    public void setContinousStartScene(boolean enter) {
        VSlog.e(TAG, "setContinousStartScene enter = " + enter + " inBenchmarkMode = " + inBenchmarkMode + " inContinousStart = " + inContinousStart + " inQosContinousStartScene = " + mInQosContinousStartScene);
        if (mInQosContinousStartScene != enter) {
            mInQosContinousStartScene = enter;
        }
        if (inBenchmarkMode || inContinousStart) {
            if (enter) {
                SystemProperties.set("sys.vivo.cont_start", "1");
                if (this.bHasDoThaw) {
                    this.bHasDoThaw = false;
                    this.mHandler.post(new Runnable() { // from class: com.android.server.am.frozen.policy.BenchMarkMode$$ExternalSyntheticLambda1
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$setContinousStartScene$1();
                        }
                    });
                    return;
                }
                return;
            }
            SystemProperties.set("sys.vivo.cont_start", "0");
            this.mHandler.removeMessages(3);
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(3), 500L);
        }
    }

    public boolean isBenchMarkApp(String pkgName) {
        boolean zContains;
        synchronized (this.BenchMarkApp) {
            zContains = this.BenchMarkApp.contains(pkgName);
        }
        return zContains;
    }

    public boolean isInBenchmarkMode() {
        return (inBenchmarkMode || inContinousStart) && mInQosContinousStartScene;
    }

    public void frozenImmediately(FrozenAppRecord appRecord) {
        VSlog.i(TAG, "doFrozen: " + appRecord.pkgName + " allowFreeze " + appRecord.allowFreeze + " mWorkingState " + appRecord.mWorkingState + " virtualDisplaySize: " + appRecord.virtualDisplaySize + " isVisible " + appRecord.isVisible + " frozen " + (appRecord.frozen && (appRecord.callerFlag & 58) > 0) + " appRecord.callerFlag = " + appRecord.callerFlag + " inContinousStart " + inContinousStart + " isAllowFrozen(appRecord) " + isAllowFrozen(appRecord) + " mbenchMarkModeFrozenTimes = " + appRecord.mbenchMarkModeFrozenTimes);
        if ((!inBenchmarkMode && !inContinousStart) || (appRecord.frozen && (appRecord.callerFlag & 58) > 0)) {
            appRecord.mbenchMarkModeFrozenTimes = 0;
            return;
        }
        if (appRecord.isVisible) {
            VSlog.i(TAG, "inContinousStart but isVisible" + appRecord.pkgName);
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(0, appRecord), 500L);
            return;
        }
        if (appRecord != null && (SystemState.getInstance().isWallpaperService(appRecord.pkgName) || SystemState.getInstance().isCurrentInputMethod(appRecord.pkgName))) {
            VSlog.i(TAG, "wallpaperService or currentInputMethod " + appRecord.pkgName);
            return;
        }
        if (isAllowFrozen(appRecord)) {
            VSlog.i(TAG, "doFrozen: " + appRecord.pkgName);
            this.mFreezerHandle.freeze(appRecord.uid, appRecord.pkgName);
            this.mHandler.removeMessages(0, appRecord);
            appRecord.mbenchMarkModeFrozenTimes = 0;
            isNeedAddToBlackList(appRecord);
            return;
        }
        if (appRecord.mbenchMarkModeFrozenTimes < 10) {
            this.mHandler.removeMessages(0, appRecord);
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(0, appRecord), 500L);
            appRecord.mbenchMarkModeFrozenTimes++;
        } else if (appRecord.mbenchMarkModeFrozenTimes >= 10) {
            appRecord.mbenchMarkModeFrozenTimes = 0;
        }
    }

    public boolean isAllowFrozen(FrozenAppRecord appRecord) {
        if (appRecord.virtualDisplaySize != 0) {
            return false;
        }
        ArrayList<ProcessInfo> processList = appRecord.getAllProcesses();
        if (!isAllocFreezeInBenchMode(processList)) {
            return false;
        }
        if (!appRecord.mEverForeground && appRecord.isCreatedByRMS()) {
            VSlog.i(TAG, appRecord.pkgName + "isAllowFrozen: never open and create by rms, not allow frozen !!!");
            return false;
        }
        if (appRecord.mWorkingState == 0 || appRecord.mWorkingState == 4 || appRecord.mWorkingState == 32 || appRecord.mWorkingState == 36) {
            return true;
        }
        return appRecord.mWorkingState == 2 && FreezeAppType.getInstance().isGameApp(appRecord.typeId);
    }

    public boolean isAllocFreezeInBenchMode(ArrayList<ProcessInfo> processList) {
        Iterator<ProcessInfo> it = processList.iterator();
        while (it.hasNext()) {
            ProcessInfo r = it.next();
            int proState = RMProcHelper.getInt(r.mParent, 2);
            if (proState <= 3 || (2 & r.mParent.mFreezeFlags) != 0) {
                VSlog.d(TAG, "isAllocFreezeInBenchMode  return false ,    procName " + r.mProcName + " procState " + proState + " mFreezeFlags " + r.mParent.mFreezeFlags);
                return false;
            }
            if ("stop-activity".equals(r.mAdjType) || r.isPausing()) {
                VSlog.d(TAG, "isAllocFreezeInBenchMode  return false ," + r.mProcName + " r.isPausing() = " + r.isPausing() + " r.mAdjType = " + r.mAdjType);
                return false;
            }
        }
        return true;
    }

    public boolean isAllocFreezeInBenchMode(ProcessInfo proc) {
        if (proc.isVisible()) {
            VSlog.d(TAG, "isPerceptible isVisible,  procName " + proc.mProcName);
            return false;
        }
        if (proc.hasVirualDisplay()) {
            VSlog.d(TAG, "isPerceptible hasVirtualDisplay,  procName " + proc.mProcName);
            return false;
        }
        int proState = RMProcHelper.getInt(proc.mParent, 2);
        if (proState <= 3 || (2 & proc.mParent.mFreezeFlags) != 0) {
            VSlog.d(TAG, "finalCheck  return false, procName " + proc.mProcName + " procState " + proState + " mFreezeFlags " + proc.mParent.mFreezeFlags);
            return false;
        }
        return true;
    }

    public void removeBenchMarkMessage(FrozenAppRecord appRecord) {
        if (this.mHandler != null) {
            this.mHandler.removeMessages(0, appRecord);
        }
    }

    private void isNeedAddToBlackList(FrozenAppRecord appRecord) {
        if (appRecord.isInPemBlackList) {
            if (FreezeAppType.getInstance().isBlackListForFrozen(appRecord) || FrozenConfig.getInstance().isImApp(appRecord.pkgName)) {
                synchronized (this.mBlackListAppRecords) {
                    this.mBlackListAppRecords.add(appRecord);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: frozenApp, reason: merged with bridge method [inline-methods] and merged with bridge method [inline-methods] */
    public void lambda$setContinousStartScene$1() {
        ArrayList<FrozenAppRecord> appRecords = FrozenQuicker.getInstance().getAppList();
        Iterator<FrozenAppRecord> it = appRecords.iterator();
        while (it.hasNext()) {
            FrozenAppRecord appRecord = it.next();
            isNeedAddToBlackList(appRecord);
            if (!appRecord.frozen) {
                this.mHandler.removeMessages(0, appRecord);
                this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(0, appRecord), 500L);
            }
        }
        ArrayList<FrozenAppRecord> systemApp = SceneFreezer.getInstance().getSystemApp();
        Iterator<FrozenAppRecord> it2 = systemApp.iterator();
        while (it2.hasNext()) {
            FrozenAppRecord appRecord2 = it2.next();
            if (appRecord2 != null && (!appRecord2.frozen || (appRecord2.callerFlag & 58) <= 0)) {
                VSlog.i(TAG, "frozenApp system app = " + appRecord2.pkgName);
                this.mHandler.removeMessages(0, appRecord2);
                this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(0, appRecord2), 500L);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void exitMarkMode() {
        if ((inContinousStart || inBenchmarkMode) && mInQosContinousStartScene) {
            VSlog.i(TAG, "exitMarkMode is inMarkMode inContinousStart = " + inContinousStart + " inBenchmarkMode = " + inBenchmarkMode + " inQosContinousStartScene = " + mInQosContinousStartScene);
            return;
        }
        this.bHasDoThaw = true;
        doThawBlackListApp();
        doThawSystemApp();
    }

    private void doThawBlackListApp() {
        ArrayList<FrozenAppRecord> appRecords = new ArrayList<>();
        synchronized (this.mBlackListAppRecords) {
            appRecords.addAll(this.mBlackListAppRecords);
            this.mBlackListAppRecords.clear();
        }
        Iterator<FrozenAppRecord> it = appRecords.iterator();
        while (it.hasNext()) {
            FrozenAppRecord appRecord = it.next();
            if (FrozenConfig.getInstance().isImApp(appRecord.pkgName)) {
                if (this.mImAppRecords == null) {
                    this.mImAppRecords = new HashSet<>();
                }
                this.mImAppRecords.add(appRecord);
            } else if (FreezeAppType.getInstance().isBlackListForFrozen(appRecord)) {
                if (FreezeAppType.getInstance().isQuickOffice(appRecord)) {
                    if (this.mQuickOfficeAppRecords == null) {
                        this.mQuickOfficeAppRecords = new HashSet<>();
                    }
                    this.mQuickOfficeAppRecords.add(appRecord);
                } else if (FreezeAppType.getInstance().isSocialCommunication(appRecord)) {
                    if (this.mSocialCommunicationAppRecords == null) {
                        this.mSocialCommunicationAppRecords = new HashSet<>();
                    }
                    this.mSocialCommunicationAppRecords.add(appRecord);
                } else if (FreezeAppType.getInstance().isShortVideo(appRecord)) {
                    if (this.mShortVideoAppRecords == null) {
                        this.mShortVideoAppRecords = new HashSet<>();
                    }
                    this.mShortVideoAppRecords.add(appRecord);
                } else if (FreezeAppType.getInstance().isBlackListForConvenientLife(appRecord)) {
                    if (this.mConvenientLifeAppRecords == null) {
                        this.mConvenientLifeAppRecords = new HashSet<>();
                    }
                    this.mConvenientLifeAppRecords.add(appRecord);
                }
            }
        }
        doThawWithAppType();
    }

    private void doThawSystemApp() {
        ArrayList<FrozenAppRecord> systemApp = SceneFreezer.getInstance().getSystemApp();
        Iterator<FrozenAppRecord> it = systemApp.iterator();
        while (it.hasNext()) {
            FrozenAppRecord appRecord = it.next();
            if (appRecord != null && appRecord.frozen) {
                this.mFreezerHandle.thaw(appRecord.uid, appRecord.pkgName, FrozenUtils.UNFREEZE_REASON_EXIT_CONTINOUS_START);
            }
        }
    }

    private void doThawWithAppType() {
        if (this.mImAppRecords != null && this.mImAppRecords.size() != 0) {
            HashSet<FrozenAppRecord> records = this.mImAppRecords;
            VSlog.d(TAG, "mImAppRecords size = " + this.mImAppRecords.size() + " record size = " + (records == null ? -1 : records.size()));
            Iterator<FrozenAppRecord> it = records.iterator();
            if (it.hasNext()) {
                FrozenAppRecord record = it.next();
                this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(2, record), VivoNetEvolve.RETRY_INTERVAL_UNIT);
                this.mImAppRecords.remove(record);
                return;
            }
        }
        HashSet<FrozenAppRecord> records2 = this.mQuickOfficeAppRecords;
        if (records2 != null && this.mQuickOfficeAppRecords.size() != 0) {
            HashSet<FrozenAppRecord> records3 = this.mQuickOfficeAppRecords;
            VSlog.d(TAG, "mQuickOfficeAppRecords size = " + this.mQuickOfficeAppRecords.size() + " record size = " + (records3 == null ? -1 : records3.size()));
            Iterator<FrozenAppRecord> it2 = records3.iterator();
            if (it2.hasNext()) {
                FrozenAppRecord record2 = it2.next();
                this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(2, record2), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                this.mQuickOfficeAppRecords.remove(record2);
                return;
            }
        }
        HashSet<FrozenAppRecord> records4 = this.mConvenientLifeAppRecords;
        if (records4 != null && this.mConvenientLifeAppRecords.size() != 0) {
            HashSet<FrozenAppRecord> records5 = this.mConvenientLifeAppRecords;
            VSlog.d(TAG, "mConvenientLifeAppRecords size = " + this.mConvenientLifeAppRecords.size() + " record size = " + (records5 == null ? -1 : records5.size()));
            Iterator<FrozenAppRecord> it3 = records5.iterator();
            if (it3.hasNext()) {
                FrozenAppRecord record3 = it3.next();
                this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(2, record3), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                this.mConvenientLifeAppRecords.remove(record3);
                return;
            }
        }
        HashSet<FrozenAppRecord> records6 = this.mShortVideoAppRecords;
        if (records6 != null && this.mShortVideoAppRecords.size() != 0) {
            HashSet<FrozenAppRecord> records7 = this.mShortVideoAppRecords;
            VSlog.d(TAG, "mShortVideoAppRecords size = " + this.mShortVideoAppRecords.size() + " record size = " + (records7 == null ? -1 : records7.size()));
            Iterator<FrozenAppRecord> it4 = records7.iterator();
            if (it4.hasNext()) {
                FrozenAppRecord record4 = it4.next();
                this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(2, record4), 10000L);
                this.mShortVideoAppRecords.remove(record4);
                return;
            }
        }
        HashSet<FrozenAppRecord> records8 = this.mSocialCommunicationAppRecords;
        if (records8 != null && this.mSocialCommunicationAppRecords.size() != 0) {
            HashSet<FrozenAppRecord> records9 = this.mSocialCommunicationAppRecords;
            VSlog.d(TAG, "mSocialCommunicationAppRecords size = " + this.mSocialCommunicationAppRecords.size() + " record size = " + (records9 == null ? -1 : records9.size()));
            Iterator<FrozenAppRecord> it5 = records9.iterator();
            if (it5.hasNext()) {
                FrozenAppRecord record5 = it5.next();
                this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(2, record5), 10000L);
                this.mSocialCommunicationAppRecords.remove(record5);
                return;
            }
        }
        HashSet<FrozenAppRecord> records10 = this.mGameAppRecords;
        if (records10 != null && this.mGameAppRecords.size() != 0) {
            HashSet<FrozenAppRecord> records11 = this.mGameAppRecords;
            VSlog.d(TAG, "mGameAppRecords size = " + this.mGameAppRecords.size() + " record size = " + (records11 != null ? records11.size() : -1));
            Iterator<FrozenAppRecord> it6 = records11.iterator();
            if (it6.hasNext()) {
                FrozenAppRecord record6 = it6.next();
                this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(2, record6), 20000L);
                this.mGameAppRecords.remove(record6);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void thawBlackListApp(FrozenAppRecord appRecord) {
        if (inContinousStart && mInQosContinousStartScene) {
            return;
        }
        if (appRecord != null && appRecord.frozen) {
            VSlog.d(TAG, "thawBlackListApp pkgName " + appRecord.pkgName);
            appRecord.handleThaw(FrozenUtils.UNFREEZE_REASON_EXIT_CONTINOUS_START);
        }
        doThawWithAppType();
    }

    public HashSet<FrozenAppRecord> getmBlackListAppRecords() {
        HashSet<FrozenAppRecord> hashSet;
        synchronized (this.mBlackListAppRecords) {
            hashSet = this.mBlackListAppRecords;
        }
        return hashSet;
    }

    private class BenchMarkModeHandler extends Handler {
        private BenchMarkModeHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 0:
                    FrozenAppRecord pi = (FrozenAppRecord) msg.obj;
                    BenchMarkMode.this.frozenImmediately(pi);
                    break;
                case 1:
                    BenchMarkMode.this.exitMarkMode();
                    break;
                case 2:
                    FrozenAppRecord pi2 = (FrozenAppRecord) msg.obj;
                    BenchMarkMode.this.thawBlackListApp(pi2);
                    break;
                case 3:
                    VSlog.d(BenchMarkMode.TAG, "timeout to exit continous start model");
                    BenchMarkMode.mInQosContinousStartScene = false;
                    BenchMarkMode.this.exitMarkMode();
                    QoSInjectorImpl.getInstance().notifyExitContinousStart();
                    break;
                case 4:
                    VSlog.d(BenchMarkMode.TAG, "timeout to exit bench mark model");
                    BenchMarkMode.this.exitMarkMode();
                    break;
            }
        }
    }
}
