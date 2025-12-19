package com.android.server.net.watchlist.vivonetevolve.netsched;

import android.content.Context;
import android.net.ConnectivityManager;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.telephony.VivoAvCallManager;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor;
import com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher;
import com.android.server.net.watchlist.vivonetevolve.common.VivoNetCmder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.ToIntFunction;

/* loaded from: classes.dex */
public class NetSchedSceneManager extends Handler {
    public static final int EVENT_INIT_INTERNAL = 1;
    public static final String TAG = "VNE-NetSchedSceneManager";
    private static volatile NetSchedSceneManager sInstance;
    private final VivoAvCallManager mAvCallManager;
    private HashSet<Integer> mAvCallUids;
    private final ConnectivityManager mCM;
    private final CareerModeMonitor mCareerModeMonitor;
    private HashSet<Integer> mCareerModeUids;
    private final Context mContext;
    private HashSet<Integer> mFgActUids;
    private HashSet<Integer> mFgSvcUids;
    private ArrayList<Integer> mFirstPrioUids;
    private HashSet<Integer> mGameUids;
    private final NetSchedConfigurator mNetSchedConfigurator;
    private final NetSchedQdiscTracker mNetSchedQdiscTracker;
    private final ProcessStateWatcher mProcessStateWatcher;
    private ArrayList<Integer> mSecondPrioUids;
    private ArrayList<Integer> mThirdPrioUids;
    private final VivoNetCmder mVivoNetCmder;
    private final VivoNetEvolve mVivoNetEvolve;

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        super.handleMessage(msg);
        logd("handleMessage msg:" + msg.what);
        switch (msg.what) {
            case 1:
                initInternal();
                break;
            default:
                loge("unsupported message:" + msg);
                break;
        }
    }

    public static NetSchedSceneManager create(Context context, Looper looper, NetSchedQdiscTracker qdiscTracker) {
        synchronized (NetSchedSceneManager.class) {
            if (sInstance == null) {
                sInstance = new NetSchedSceneManager(context, looper, qdiscTracker);
            } else {
                loge("NetSchedSceneManager already created!");
            }
        }
        return sInstance;
    }

    public static NetSchedSceneManager getInstance() {
        if (sInstance == null) {
            synchronized (NetSchedSceneManager.class) {
                if (sInstance == null) {
                    loge("NetSchedSceneManager was not yet created.");
                }
            }
        }
        return sInstance;
    }

    private NetSchedSceneManager(Context context, Looper looper, NetSchedQdiscTracker qdiscTracker) {
        super(looper);
        this.mGameUids = new HashSet<>();
        this.mCareerModeUids = new HashSet<>();
        this.mAvCallUids = new HashSet<>();
        this.mFgActUids = new HashSet<>();
        this.mFgSvcUids = new HashSet<>();
        this.mFirstPrioUids = new ArrayList<>();
        this.mSecondPrioUids = new ArrayList<>();
        this.mThirdPrioUids = new ArrayList<>();
        logd("NetSchedSceneManager construct");
        this.mContext = context;
        this.mNetSchedQdiscTracker = qdiscTracker;
        this.mProcessStateWatcher = ProcessStateWatcher.getInstance();
        this.mCareerModeMonitor = CareerModeMonitor.getInstance();
        this.mVivoNetCmder = VivoNetCmder.getInstance();
        this.mAvCallManager = VivoAvCallManager.getInstance(context);
        this.mNetSchedConfigurator = NetSchedConfigurator.getInstance();
        this.mCM = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        this.mVivoNetEvolve = NetSchedInitializer.getInstance().getVivoNetEvolve();
        sendEmptyMessage(1);
    }

    private void initInternal() {
        this.mProcessStateWatcher.registerProcessCallback(new ProcessStateWatcher.ProcessStateCallback(new NetSchedSceneManager$$ExternalSyntheticLambda0(this)) { // from class: com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedSceneManager.1
            @Override // com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher.ProcessStateCallback
            public void onFgActChanged(Set<Integer> fgActUids) {
                super.onFgActChanged(fgActUids);
                NetSchedSceneManager.this.mFgActUids.clear();
                NetSchedSceneManager.this.mFgActUids.addAll(fgActUids);
                NetSchedSceneManager.this.mGameUids.clear();
                Iterator it = NetSchedSceneManager.this.mFgActUids.iterator();
                while (it.hasNext()) {
                    int uid = ((Integer) it.next()).intValue();
                    if (NetSchedSceneManager.this.mNetSchedConfigurator.isNetSchedGameUid(uid)) {
                        NetSchedSceneManager.this.mGameUids.add(Integer.valueOf(uid));
                    }
                }
                NetSchedSceneManager.this.updateNetSchedScene();
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher.ProcessStateCallback
            public void onFgSvcChanged(Set<Integer> fgSvcUids) {
                super.onFgSvcChanged(fgSvcUids);
                NetSchedSceneManager.this.mFgSvcUids.clear();
                NetSchedSceneManager.this.mFgSvcUids.addAll(fgSvcUids);
                NetSchedSceneManager.this.updateNetSchedScene();
            }
        });
        this.mCareerModeMonitor.registerProcessCallback(new CareerModeMonitor.CareerModeCallback(new NetSchedSceneManager$$ExternalSyntheticLambda0(this)) { // from class: com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedSceneManager.2
            @Override // com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor.CareerModeCallback
            public void onCareerModeAppChanged(Set<Integer> careerUids) {
                super.onCareerModeAppChanged(careerUids);
                NetSchedSceneManager.this.mCareerModeUids.clear();
                NetSchedSceneManager.this.mCareerModeUids.addAll(careerUids);
                NetSchedSceneManager.this.updateNetSchedScene();
            }
        });
        this.mAvCallManager.registerPhoneProcessListen(new VivoAvCallManager.PhoneProcessListen(new NetSchedSceneManager$$ExternalSyntheticLambda0(this)) { // from class: com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedSceneManager.3
            public void onPhoneStateChanged(boolean live) {
                super.onPhoneStateChanged(live);
                if (live) {
                    NetSchedSceneManager.this.startAvCallStateListen();
                } else {
                    NetSchedSceneManager.this.mAvCallUids.clear();
                    NetSchedSceneManager.this.updateNetSchedScene();
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startAvCallStateListen() {
        this.mAvCallManager.registerAvCallSceneCallback(new VivoAvCallManager.AvCallLifeListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedSceneManager.4
            public void onSceneBegin(VivoAvCallManager.SceneInfo sceneInfo) {
                super.onSceneBegin(sceneInfo);
                NetSchedSceneManager.this.mAvCallUids.add(Integer.valueOf(sceneInfo.getUid()));
                NetSchedSceneManager.this.updateNetSchedScene();
            }

            public void onSceneEnd(VivoAvCallManager.SceneInfo rawSceneInfo) {
                super.onSceneEnd(rawSceneInfo);
                NetSchedSceneManager.this.mAvCallUids.remove(Integer.valueOf(rawSceneInfo.getUid()));
                NetSchedSceneManager.this.updateNetSchedScene();
            }
        }, new NetSchedSceneManager$$ExternalSyntheticLambda0(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNetSchedScene() {
        ArrayList<Integer> firstPrioUids = new ArrayList<>();
        ArrayList<Integer> secondPrioUids = new ArrayList<>();
        ArrayList<Integer> thirdPrioUids = new ArrayList<>();
        boolean inGame = false;
        if (this.mGameUids.size() > 0) {
            inGame = true;
            firstPrioUids.addAll(this.mGameUids);
        }
        if (this.mAvCallUids.size() > 0) {
            if (inGame) {
                secondPrioUids.addAll(this.mAvCallUids);
            } else {
                firstPrioUids.addAll(this.mAvCallUids);
            }
        }
        if (this.mCareerModeUids.size() > 0) {
            thirdPrioUids.addAll(this.mCareerModeUids);
        }
        firstPrioUids.sort(Comparator.comparingInt(new ToIntFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedSceneManager$$ExternalSyntheticLambda1
            @Override // java.util.function.ToIntFunction
            public final int applyAsInt(Object obj) {
                return ((Integer) obj).intValue();
            }
        }));
        secondPrioUids.sort(Comparator.comparingInt(new ToIntFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedSceneManager$$ExternalSyntheticLambda2
            @Override // java.util.function.ToIntFunction
            public final int applyAsInt(Object obj) {
                return ((Integer) obj).intValue();
            }
        }));
        thirdPrioUids.sort(Comparator.comparingInt(new ToIntFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedSceneManager$$ExternalSyntheticLambda3
            @Override // java.util.function.ToIntFunction
            public final int applyAsInt(Object obj) {
                return ((Integer) obj).intValue();
            }
        }));
        List<Integer> subFirstPrioUids = firstPrioUids.subList(0, Math.min(firstPrioUids.size(), 10));
        ArrayList<Integer> curFirstPrioUids = new ArrayList<>(subFirstPrioUids);
        List<Integer> subSecondPrioUids = secondPrioUids.subList(0, Math.min(secondPrioUids.size(), 10));
        ArrayList<Integer> curSecondPrioUids = new ArrayList<>(subSecondPrioUids);
        List<Integer> subThirdPrioUids = thirdPrioUids.subList(0, Math.min(thirdPrioUids.size(), 10));
        ArrayList<Integer> curThirdPrioUids = new ArrayList<>(subThirdPrioUids);
        if (this.mFirstPrioUids.equals(curFirstPrioUids) && this.mSecondPrioUids.equals(curSecondPrioUids) && this.mThirdPrioUids.equals(curThirdPrioUids)) {
            return;
        }
        logd("updatePrioConfig, first:" + this.mFirstPrioUids + "->" + curFirstPrioUids + ", second:" + this.mSecondPrioUids + "->" + curSecondPrioUids + ", third:" + this.mThirdPrioUids + "->" + curThirdPrioUids);
        this.mFirstPrioUids = curFirstPrioUids;
        this.mSecondPrioUids = curSecondPrioUids;
        this.mThirdPrioUids = curThirdPrioUids;
        updatePrioConfigInternal(curFirstPrioUids, curSecondPrioUids, curThirdPrioUids);
    }

    private void updatePrioConfigInternal(ArrayList<Integer> curFirstPrioUids, ArrayList<Integer> curSecondPrioUids, ArrayList<Integer> curThirdPrioUids) {
        boolean curPrioEnabled = false;
        if (!curFirstPrioUids.isEmpty() || !curSecondPrioUids.isEmpty() || !curThirdPrioUids.isEmpty()) {
            curPrioEnabled = true;
        }
        if (!curPrioEnabled) {
            disableNetSchedPrio();
            return;
        }
        if (curFirstPrioUids.size() > 10 || curSecondPrioUids.size() > 10 || curThirdPrioUids.size() > 10) {
            loge("each prio band supports up to 10 applications!");
            return;
        }
        StringBuilder cmd = new StringBuilder("echo ");
        cmd.append("\"");
        cmd.append("1").append(" ");
        cmd.append(curFirstPrioUids.size()).append(" ");
        cmd.append(curSecondPrioUids.size()).append(" ");
        cmd.append(curThirdPrioUids.size()).append(" ");
        cmd.append(";");
        Iterator<Integer> it = curFirstPrioUids.iterator();
        while (it.hasNext()) {
            int firstPrioUid = it.next().intValue();
            cmd.append(firstPrioUid).append(" ");
        }
        Iterator<Integer> it2 = curSecondPrioUids.iterator();
        while (it2.hasNext()) {
            int secondPrioUid = it2.next().intValue();
            cmd.append(secondPrioUid).append(" ");
        }
        Iterator<Integer> it3 = curThirdPrioUids.iterator();
        while (it3.hasNext()) {
            int thirdPrioUid = it3.next().intValue();
            cmd.append(thirdPrioUid).append(" ");
        }
        cmd.append("\"");
        cmd.append(" > /proc/net/proc_vsch/prio");
        this.mVivoNetCmder.runCmdWithSimpleResultArgs(new String[]{"/system/bin/sh", "-c", cmd.toString()});
    }

    private void disableNetSchedPrio() {
        this.mVivoNetCmder.runCmdWithSimpleResultArgs(new String[]{"/system/bin/sh", "-c", "echo \"0 0 0 0; \" > /proc/net/proc_vsch/prio"});
    }

    private static void logd(String s) {
        NetSchedLog.d(TAG, s);
    }

    private static void logi(String s) {
        NetSchedLog.i(TAG, s);
    }

    private static void logw(String s) {
        NetSchedLog.w(TAG, s);
    }

    private static void loge(String s) {
        NetSchedLog.e(TAG, s);
    }
}
