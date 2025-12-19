package com.android.server.net.watchlist.vivonetevolve;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import com.android.server.net.VivoNetworkStatsServiceWrapper;
import com.android.server.net.VivoNetworkStatsWrapper;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetTrafficMonitor extends Handler implements VivoNetEvolveConstants {
    private static final int MSG_UPDATE_TRAFFIC_INFO = 1;
    private static final int NET_TRAFFIC_PERIODS_RECORD = 5;
    private static final int NET_TRAFFIC_UPDATE_INTERVAL = 3000;
    private static final String TAG = "VNE-VNTM";
    private Context mContext;
    private VivoNetworkStatsWrapper mLastAllTrafficNetworkStats;
    private VivoNetworkStatsWrapper mLastGlobalTrafficNetworkStats;
    private long mLastSnapshotTime;
    private int mLogToken;
    private boolean mMoniting;
    private List<VivoNetEvolveConstants.NetTrafficListener> mNetTrafficListeners;
    private Map<VivoNetEvolveConstants.NetTrafficListener, Handler> mThirdNetTrafficListeners;
    private Map<Integer, LinkedList<Integer>> mUidAllTrafficNetquals;
    private Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> mUidAllTrafficNetspeeds;
    private Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> mUidGlobalTrafficNetspeeds;
    private VivoNetEvolve mVivoNetEvolve;

    public VivoNetTrafficMonitor(Context context, Looper looper, VivoNetEvolve vivoNetEvolve) {
        super(looper);
        this.mMoniting = false;
        this.mNetTrafficListeners = new ArrayList();
        this.mThirdNetTrafficListeners = new ConcurrentHashMap();
        this.mLogToken = 0;
        this.mLastSnapshotTime = Long.MAX_VALUE;
        this.mUidAllTrafficNetquals = new ConcurrentHashMap();
        this.mUidAllTrafficNetspeeds = new ConcurrentHashMap();
        this.mUidGlobalTrafficNetspeeds = new ConcurrentHashMap();
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        switch (msg.what) {
            case 1:
                updateAllUidTrafficInfo();
                break;
        }
    }

    public VivoNetworkStatsWrapper getCurrentNetstatsSnapshot() throws IllegalAccessException, NoSuchMethodException, InstantiationException, SecurityException, IllegalArgumentException, InvocationTargetException {
        VivoNetworkStatsWrapper curNetworkStats = VivoNetworkStatsServiceWrapper.getInstance().nativeVivoReadNetworkStatsAppUid(SystemClock.elapsedRealtime(), 40);
        return curNetworkStats;
    }

    public VivoNetworkStatsWrapper getCurrentGlobalNetstatsSnapshot() throws IllegalAccessException, NoSuchMethodException, InstantiationException, SecurityException, IllegalArgumentException, InvocationTargetException {
        VivoNetworkStatsWrapper curGlobalNetworkStats = VivoNetworkStatsServiceWrapper.getInstance().nativeVivoReadNetworkStatsAppUidGlobal(SystemClock.elapsedRealtime(), 40);
        return curGlobalNetworkStats;
    }

    public Map<Integer, LinkedList<Integer>> getAllUidNetquals() {
        if (!VivoNetEvolve.isCalledFromVNE("getAllUidNetquals")) {
            return null;
        }
        return this.mUidAllTrafficNetquals;
    }

    public LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> getUidNetspeedInfo(int uid) {
        try {
            Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> curUidAllTrafficNetSpeeds = new ConcurrentHashMap<>();
            curUidAllTrafficNetSpeeds.putAll(this.mUidAllTrafficNetspeeds);
            if (!curUidAllTrafficNetSpeeds.containsKey(Integer.valueOf(uid))) {
                return null;
            }
            LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> curUidInfo = new LinkedList<>();
            curUidInfo.addAll(curUidAllTrafficNetSpeeds.get(Integer.valueOf(uid)));
            return curUidInfo;
        } catch (Exception e) {
            return null;
        }
    }

    public LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> getUidGlobalNetspeedInfo(int uid) {
        try {
            Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> curUidGlobalTrafficNetSpeeds = new ConcurrentHashMap<>();
            curUidGlobalTrafficNetSpeeds.putAll(this.mUidGlobalTrafficNetspeeds);
            if (!curUidGlobalTrafficNetSpeeds.containsKey(Integer.valueOf(uid))) {
                return null;
            }
            LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> curUidGlobalInfo = new LinkedList<>();
            curUidGlobalInfo.addAll(curUidGlobalTrafficNetSpeeds.get(Integer.valueOf(uid)));
            return curUidGlobalInfo;
        } catch (Exception e) {
            return null;
        }
    }

    public Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> getAllUidNetspeed() {
        if (!VivoNetEvolve.isCalledFromVNE("getAllUidNetspeed")) {
            return null;
        }
        return this.mUidAllTrafficNetspeeds;
    }

    public Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> getAllUidGlobalNetspeed() {
        if (!VivoNetEvolve.isCalledFromVNE("getAllUidGlobalNetspeed")) {
            return null;
        }
        return this.mUidGlobalTrafficNetspeeds;
    }

    public void registerNetTrafficListener(VivoNetEvolveConstants.NetTrafficListener listener) {
        if (!VivoNetEvolve.isCalledFromVNE("registerNetTrafficListener")) {
            return;
        }
        if (!this.mNetTrafficListeners.contains(listener)) {
            this.mNetTrafficListeners.add(listener);
        }
        if (this.mMoniting) {
            notifyNetTrafficInfoToListener(listener);
        } else {
            tryStartTrafficMonitor();
        }
    }

    public void registerNetTrafficListener(final VivoNetEvolveConstants.NetTrafficListener listener, final Handler handler) {
        if (listener != null && handler != null) {
            post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetTrafficMonitor$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerNetTrafficListener$0(listener, handler);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerNetTrafficListener$0(VivoNetEvolveConstants.NetTrafficListener listener, Handler handler) {
        this.mThirdNetTrafficListeners.put(listener, handler);
        if (this.mMoniting) {
            notifyNetTrafficInfoToListener(listener);
        } else {
            tryStartTrafficMonitor();
        }
    }

    public void unregisterNetTrafficListener(final VivoNetEvolveConstants.NetTrafficListener listener) {
        if (listener == null) {
            return;
        }
        if (VivoNetEvolve.isCalledFromVNE("unregisterNetqualListener")) {
            if (this.mNetTrafficListeners.contains(listener)) {
                this.mNetTrafficListeners.remove(listener);
            }
            if (this.mThirdNetTrafficListeners.containsKey(listener)) {
                this.mThirdNetTrafficListeners.remove(listener);
            }
            tryStopTrafficMonitor();
            return;
        }
        post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetTrafficMonitor$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$unregisterNetTrafficListener$1(listener);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$unregisterNetTrafficListener$1(VivoNetEvolveConstants.NetTrafficListener listener) {
        if (this.mNetTrafficListeners.contains(listener)) {
            this.mNetTrafficListeners.remove(listener);
        }
        if (this.mThirdNetTrafficListeners.containsKey(listener)) {
            this.mThirdNetTrafficListeners.remove(listener);
        }
        tryStopTrafficMonitor();
    }

    private void tryStartTrafficMonitor() {
        if (this.mMoniting) {
            return;
        }
        if (this.mNetTrafficListeners.isEmpty() && this.mThirdNetTrafficListeners.isEmpty()) {
            return;
        }
        this.mMoniting = true;
        sendUniqueMessage(obtainMessage(1), 0L);
    }

    private void tryStopTrafficMonitor() {
        if (!this.mMoniting || !this.mNetTrafficListeners.isEmpty() || !this.mThirdNetTrafficListeners.isEmpty()) {
            return;
        }
        this.mMoniting = false;
        if (hasMessages(1)) {
            removeMessages(1);
        }
        this.mLastAllTrafficNetworkStats = null;
        this.mLastGlobalTrafficNetworkStats = null;
        this.mLastSnapshotTime = Long.MAX_VALUE;
        this.mUidAllTrafficNetquals.clear();
        this.mUidAllTrafficNetspeeds.clear();
        this.mUidGlobalTrafficNetspeeds.clear();
    }

    private void notifyNetTrafficInfoToListener(final VivoNetEvolveConstants.NetTrafficListener listener) {
        Handler targetHandler;
        final Map<Integer, LinkedList<Integer>> uidAllTrafficNetquals = getUidAllTrafficNetquals();
        final Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> uidAllTrafficNetspeeds = getUidAllTrafficNetspeeds();
        final Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> uidGlobalTrafficNetspeeds = getUidGlobalTrafficNetspeeds();
        if (this.mNetTrafficListeners.contains(listener)) {
            listener.onAllUidNetqualUpdated(uidAllTrafficNetquals);
            listener.onAllUidNetspeedUpdated(uidAllTrafficNetspeeds);
            listener.onAllUidGlobalNetspeedUpdated(uidGlobalTrafficNetspeeds);
        }
        if (this.mThirdNetTrafficListeners.containsKey(listener) && (targetHandler = this.mThirdNetTrafficListeners.get(listener)) != null) {
            targetHandler.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetTrafficMonitor$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    VivoNetTrafficMonitor.lambda$notifyNetTrafficInfoToListener$2(listener, uidAllTrafficNetquals, uidAllTrafficNetspeeds, uidGlobalTrafficNetspeeds);
                }
            });
        }
    }

    static /* synthetic */ void lambda$notifyNetTrafficInfoToListener$2(VivoNetEvolveConstants.NetTrafficListener listener, Map uidAllTrafficNetquals, Map uidAllTrafficNetspeeds, Map uidGlobalTrafficNetspeeds) {
        listener.onAllUidNetqualUpdated(uidAllTrafficNetquals);
        listener.onAllUidNetspeedUpdated(uidAllTrafficNetspeeds);
        listener.onAllUidGlobalNetspeedUpdated(uidGlobalTrafficNetspeeds);
    }

    private void notifyNetqualInfoToAllListener() {
        final Map<Integer, LinkedList<Integer>> uidAllTrafficNetquals = getUidAllTrafficNetquals();
        Iterator<VivoNetEvolveConstants.NetTrafficListener> it = this.mNetTrafficListeners.iterator();
        while (it.hasNext()) {
            it.next().onAllUidNetqualUpdated(uidAllTrafficNetquals);
        }
        for (final VivoNetEvolveConstants.NetTrafficListener listener : this.mThirdNetTrafficListeners.keySet()) {
            Handler targetHandler = this.mThirdNetTrafficListeners.get(listener);
            if (targetHandler != null) {
                targetHandler.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetTrafficMonitor$$ExternalSyntheticLambda6
                    @Override // java.lang.Runnable
                    public final void run() {
                        listener.onAllUidNetqualUpdated(uidAllTrafficNetquals);
                    }
                });
            }
        }
    }

    private void notifyNetspeedInfoToAllListener(boolean isGlobalType) {
        if (isGlobalType) {
            final Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> uidGlobalTrafficNetspeeds = getUidGlobalTrafficNetspeeds();
            Iterator<VivoNetEvolveConstants.NetTrafficListener> it = this.mNetTrafficListeners.iterator();
            while (it.hasNext()) {
                it.next().onAllUidGlobalNetspeedUpdated(uidGlobalTrafficNetspeeds);
            }
            for (final VivoNetEvolveConstants.NetTrafficListener listener : this.mThirdNetTrafficListeners.keySet()) {
                Handler targetHandler = this.mThirdNetTrafficListeners.get(listener);
                if (targetHandler != null) {
                    targetHandler.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetTrafficMonitor$$ExternalSyntheticLambda2
                        @Override // java.lang.Runnable
                        public final void run() {
                            listener.onAllUidGlobalNetspeedUpdated(uidGlobalTrafficNetspeeds);
                        }
                    });
                }
            }
            return;
        }
        final Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> uidAllTrafficNetspeeds = getUidAllTrafficNetspeeds();
        Iterator<VivoNetEvolveConstants.NetTrafficListener> it2 = this.mNetTrafficListeners.iterator();
        while (it2.hasNext()) {
            it2.next().onAllUidNetspeedUpdated(uidAllTrafficNetspeeds);
        }
        for (final VivoNetEvolveConstants.NetTrafficListener listener2 : this.mThirdNetTrafficListeners.keySet()) {
            Handler targetHandler2 = this.mThirdNetTrafficListeners.get(listener2);
            if (targetHandler2 != null) {
                targetHandler2.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetTrafficMonitor$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        listener2.onAllUidNetspeedUpdated(uidAllTrafficNetspeeds);
                    }
                });
            }
        }
    }

    private void updateAllUidTrafficInfo() {
        try {
            long curTime = SystemClock.elapsedRealtime();
            VivoNetworkStatsWrapper curSnapshot = getCurrentNetstatsSnapshot();
            VivoNetworkStatsWrapper curGlobalSnapshot = getCurrentGlobalNetstatsSnapshot();
            if (curSnapshot != null) {
                if (this.mLastAllTrafficNetworkStats != null) {
                    VivoNetworkStatsWrapper delta = curSnapshot.subtract(this.mLastAllTrafficNetworkStats);
                    updateAllUidNetqual(delta);
                    updateAllUidNetspeedWithType(delta, curTime, false);
                }
                this.mLastAllTrafficNetworkStats = curSnapshot;
            }
            if (curGlobalSnapshot != null) {
                if (this.mLastGlobalTrafficNetworkStats != null) {
                    updateAllUidNetspeedWithType(curGlobalSnapshot.subtract(this.mLastGlobalTrafficNetworkStats), curTime, true);
                }
                this.mLastGlobalTrafficNetworkStats = curGlobalSnapshot;
            }
            this.mLastSnapshotTime = curTime;
            this.mLogToken = (this.mLogToken + 1) % 5;
            if (this.mMoniting) {
                sendUniqueMessage(obtainMessage(1), 3000L);
            }
        } catch (Exception e) {
            log("updateAllUidTrafficInfo = " + e.toString());
        }
    }

    private void updateAllUidNetqual(VivoNetworkStatsWrapper delta) throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
        if (delta == null) {
            return;
        }
        int NetStatsDeltaSize = delta.size();
        Map<Integer, Integer> uidPeriodNetqual = new ConcurrentHashMap<>();
        int i = 0;
        while (true) {
            if (i < NetStatsDeltaSize) {
                VivoNetworkStatsWrapper.VivoEntryWrapper uidEntry = delta.getValues(i);
                int uidDataActivity = 0;
                if (uidEntry.getRxPackets() > 3) {
                    uidDataActivity = 0 | 1;
                }
                if (uidEntry.getTxPackets() > 5) {
                    uidDataActivity |= 2;
                }
                switch (uidDataActivity) {
                    case 0:
                        uidPeriodNetqual.put(Integer.valueOf(uidEntry.getUid()), 0);
                        break;
                    case 1:
                    case 3:
                        uidPeriodNetqual.put(Integer.valueOf(uidEntry.getUid()), 1);
                        break;
                    case 2:
                        uidPeriodNetqual.put(Integer.valueOf(uidEntry.getUid()), -1);
                        break;
                }
                i++;
            } else {
                Iterator<Map.Entry<Integer, LinkedList<Integer>>> it = this.mUidAllTrafficNetquals.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<Integer, LinkedList<Integer>> entry = it.next();
                    Integer entryUid = entry.getKey();
                    LinkedList<Integer> entryValue = entry.getValue();
                    if (uidPeriodNetqual.containsKey(entryUid)) {
                        if (1 == uidPeriodNetqual.get(entryUid).intValue()) {
                            entryValue.clear();
                        }
                        entryValue.offer(uidPeriodNetqual.get(entryUid));
                        uidPeriodNetqual.remove(entryUid);
                    } else {
                        entryValue.offer(0);
                    }
                    while (entryValue.size() > 5) {
                        entryValue.poll();
                    }
                    boolean anyValid = entryValue.stream().anyMatch(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetTrafficMonitor$$ExternalSyntheticLambda1
                        @Override // java.util.function.Predicate
                        public final boolean test(Object obj) {
                            return VivoNetTrafficMonitor.lambda$updateAllUidNetqual$6((Integer) obj);
                        }
                    });
                    if (!anyValid) {
                        it.remove();
                    }
                }
                Integer[] newStartUidList = (Integer[]) uidPeriodNetqual.keySet().toArray(new Integer[0]);
                int newStartUidSize = newStartUidList != null ? newStartUidList.length : 0;
                for (int i2 = 0; i2 < newStartUidSize; i2++) {
                    if (this.mUidAllTrafficNetquals.containsKey(newStartUidList[i2])) {
                        log("newStartUid already has netqual record, something wrong here");
                    } else if (uidPeriodNetqual.get(newStartUidList[i2]).intValue() != 0) {
                        LinkedList<Integer> newStartUidRecords = new LinkedList<>();
                        newStartUidRecords.offer(uidPeriodNetqual.get(newStartUidList[i2]));
                        this.mUidAllTrafficNetquals.put(newStartUidList[i2], newStartUidRecords);
                    }
                }
                int i3 = this.mLogToken;
                if (i3 == 0 && !this.mUidAllTrafficNetquals.isEmpty()) {
                    logNetqualRecords(this.mUidAllTrafficNetquals);
                }
                notifyNetqualInfoToAllListener();
                return;
            }
        }
    }

    static /* synthetic */ boolean lambda$updateAllUidNetqual$6(Integer netqual) {
        return netqual.intValue() != 0;
    }

    private void updateAllUidNetspeedWithType(VivoNetworkStatsWrapper delta, long curTime, boolean isGlobalType) throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
        Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> uidTrafficNetSpeeds;
        if (delta == null) {
            return;
        }
        int NetStatsDeltaSize = delta.size();
        Map<Integer, Double> uidPeriodNetspeed = new ConcurrentHashMap<>();
        long timeDelta = curTime - this.mLastSnapshotTime;
        for (int i = 0; i < NetStatsDeltaSize; i++) {
            VivoNetworkStatsWrapper.VivoEntryWrapper uidEntry = delta.getValues(i);
            long byteDelta = uidEntry.getRxBytes() + uidEntry.getTxBytes();
            double netspeed = (byteDelta / 1024.0d) / (timeDelta / 1000.0d);
            if (netspeed >= 1.0d) {
                uidPeriodNetspeed.put(Integer.valueOf(uidEntry.getUid()), Double.valueOf(netspeed));
            }
        }
        if (isGlobalType) {
            uidTrafficNetSpeeds = this.mUidGlobalTrafficNetspeeds;
        } else {
            uidTrafficNetSpeeds = this.mUidAllTrafficNetspeeds;
        }
        Iterator<Map.Entry<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>>> it = uidTrafficNetSpeeds.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> entry = it.next();
            Integer entryUid = entry.getKey();
            LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> entryValue = entry.getValue();
            VivoNetEvolveConstants.VneNetspeedRecord periodRecord = new VivoNetEvolveConstants.VneNetspeedRecord();
            if (uidPeriodNetspeed.containsKey(entryUid)) {
                periodRecord.netspeed = uidPeriodNetspeed.get(entryUid).doubleValue();
                uidPeriodNetspeed.remove(entryUid);
            } else {
                periodRecord.netspeed = 0.0d;
            }
            periodRecord.isNetLimted = this.mVivoNetEvolve.isUidInNetLimit(entryUid.intValue());
            periodRecord.uid = entryUid.intValue();
            entryValue.offer(periodRecord);
            while (entryValue.size() > 5) {
                entryValue.poll();
            }
            boolean anyValid = entryValue.stream().anyMatch(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetTrafficMonitor$$ExternalSyntheticLambda7
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetTrafficMonitor.lambda$updateAllUidNetspeedWithType$7((VivoNetEvolveConstants.VneNetspeedRecord) obj);
                }
            });
            if (!anyValid) {
                it.remove();
            }
        }
        Integer[] newStartUidList = (Integer[]) uidPeriodNetspeed.keySet().toArray(new Integer[0]);
        int newStartUidSize = newStartUidList != null ? newStartUidList.length : 0;
        for (int i2 = 0; i2 < newStartUidSize; i2++) {
            if (uidTrafficNetSpeeds.containsKey(newStartUidList[i2])) {
                log("newStartUid already has netspeed record, something wrong here");
            } else {
                VivoNetEvolveConstants.VneNetspeedRecord periodRecord2 = new VivoNetEvolveConstants.VneNetspeedRecord();
                periodRecord2.netspeed = uidPeriodNetspeed.get(newStartUidList[i2]).doubleValue();
                periodRecord2.isNetLimted = this.mVivoNetEvolve.isUidInNetLimit(newStartUidList[i2].intValue());
                periodRecord2.uid = newStartUidList[i2].intValue();
                LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> newStartUidRecords = new LinkedList<>();
                newStartUidRecords.offer(periodRecord2);
                uidTrafficNetSpeeds.put(newStartUidList[i2], newStartUidRecords);
            }
        }
        int i3 = this.mLogToken;
        if (i3 == 0 && !uidTrafficNetSpeeds.isEmpty()) {
            logNetspeedRecords(uidTrafficNetSpeeds, isGlobalType);
        }
        notifyNetspeedInfoToAllListener(isGlobalType);
    }

    static /* synthetic */ boolean lambda$updateAllUidNetspeedWithType$7(VivoNetEvolveConstants.VneNetspeedRecord record) {
        return record.netspeed != 0.0d;
    }

    private Map<Integer, LinkedList<Integer>> getUidAllTrafficNetquals() {
        Map<Integer, LinkedList<Integer>> uidAllTrafficNetquals = new ConcurrentHashMap<>();
        try {
            for (Integer uid : this.mUidAllTrafficNetquals.keySet()) {
                LinkedList<Integer> uidNetqual = new LinkedList<>();
                uidNetqual.addAll(this.mUidAllTrafficNetquals.get(uid));
                uidAllTrafficNetquals.put(uid, uidNetqual);
            }
        } catch (Exception e) {
        }
        return uidAllTrafficNetquals;
    }

    private Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> getUidAllTrafficNetspeeds() {
        Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> uidAllTrafficNetspeeds = new ConcurrentHashMap<>();
        try {
            for (Integer uid : this.mUidAllTrafficNetspeeds.keySet()) {
                LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> uidAllNetspeed = new LinkedList<>();
                uidAllNetspeed.addAll(this.mUidAllTrafficNetspeeds.get(uid));
                uidAllTrafficNetspeeds.put(uid, uidAllNetspeed);
            }
        } catch (Exception e) {
        }
        return uidAllTrafficNetspeeds;
    }

    private Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> getUidGlobalTrafficNetspeeds() {
        Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> uidGlobalTrafficNetspeeds = new ConcurrentHashMap<>();
        try {
            for (Integer uid : this.mUidGlobalTrafficNetspeeds.keySet()) {
                LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> uidGlobalNetspeed = new LinkedList<>();
                uidGlobalNetspeed.addAll(this.mUidGlobalTrafficNetspeeds.get(uid));
                uidGlobalTrafficNetspeeds.put(uid, uidGlobalNetspeed);
            }
        } catch (Exception e) {
        }
        return uidGlobalTrafficNetspeeds;
    }

    private void sendUniqueMessage(Message message, long delay) {
        if (hasMessages(message.what)) {
            removeMessages(message.what);
        }
        if (delay > 0) {
            sendMessageDelayed(message, delay);
        } else {
            sendMessage(message);
        }
    }

    private static void logNetqualRecords(Map<Integer, LinkedList<Integer>> records) {
        StringBuilder logSb = new StringBuilder();
        logSb.append("AllNQ: ");
        logSb.append("{");
        for (Integer uid : records.keySet()) {
            logSb.append(uid).append(":[");
            LinkedList<Integer> uidRecord = records.get(uid);
            Iterator<Integer> it = uidRecord.iterator();
            while (it.hasNext()) {
                Integer netqual = it.next();
                logSb.append(netqual).append("|");
            }
            logSb.append("]; ");
        }
        logSb.append("}");
        log(logSb.toString());
    }

    private static void logNetspeedRecords(Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> records, boolean isGlobalType) {
        StringBuilder logSb = new StringBuilder();
        logSb.append(isGlobalType ? "GloNS: " : "AllNS: ");
        logSb.append("{");
        for (Integer uid : records.keySet()) {
            logSb.append(uid).append(":[");
            LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> uidRecord = records.get(uid);
            Iterator<VivoNetEvolveConstants.VneNetspeedRecord> it = uidRecord.iterator();
            while (it.hasNext()) {
                VivoNetEvolveConstants.VneNetspeedRecord record = it.next();
                logSb.append("(").append(record.isNetLimted ? "T" : "F").append("-").append(String.format("%.2f", Double.valueOf(record.netspeed))).append(")|");
            }
            logSb.append("]; ");
        }
        logSb.append("}");
        log(logSb.toString());
    }

    private static void log(String s) {
        VSlog.d(TAG, s);
    }
}
