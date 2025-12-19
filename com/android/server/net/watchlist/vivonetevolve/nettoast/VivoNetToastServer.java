package com.android.server.net.watchlist.vivonetevolve.nettoast;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.os.ServiceManager;
import com.android.internal.telephony.ITelephony;
import com.android.internal.telephony.VivoTelephonyApiParams;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import java.time.LocalDate;
import java.time.Period;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetToastServer extends Handler implements VivoNetEvolveConstants {
    private static String TAG = "VNE-VNTS";
    private Map<Integer, LinkedList<Integer>> mAllUidNetqual;
    private Context mContext;
    private LocalDate mFirstPublishDay;
    private ITelephony mITelephony;
    private int mLimitSum;
    private VivoNetEvolveConfig.NetToastConfig mNetToastConf;
    private VivoNetEvolveConstants.AnalyserConfigListener mNetToastConfListener;
    private VivoNetEvolveConstants.NetTrafficListener mNetTrafficListener;
    private boolean mNetvalid;
    private VivoNetEvolveConstants.NetvalidListener mNetvalidlistener;
    private Boolean mPublish;
    private int mPublishSum;
    private ToastRecord mToastRecord;
    private VivoNetEvolve mVivoNetEvolve;

    public VivoNetToastServer(Context context, Looper looper, VivoNetEvolve vivoNetEvolve) {
        super(looper);
        this.mNetvalid = false;
        this.mAllUidNetqual = new HashMap();
        this.mPublishSum = 0;
        this.mPublish = true;
        this.mLimitSum = 29;
        this.mNetToastConfListener = new VivoNetEvolveConstants.AnalyserConfigListener() { // from class: com.android.server.net.watchlist.vivonetevolve.nettoast.VivoNetToastServer.1
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.AnalyserConfigListener
            public void onNetToastConfigChanged(VivoNetEvolveConfig.NetToastConfig newNetToastConfig) {
                VivoNetToastServer.this.mNetToastConf = newNetToastConfig;
            }
        };
        this.mNetvalidlistener = new VivoNetEvolveConstants.NetvalidListener() { // from class: com.android.server.net.watchlist.vivonetevolve.nettoast.VivoNetToastServer.2
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onNetvalidUpdated(boolean newNetvalid) {
                if (VivoNetToastServer.this.mNetvalid == newNetvalid) {
                    return;
                }
                VivoNetToastServer.this.mNetvalid = newNetvalid;
            }
        };
        this.mNetTrafficListener = new VivoNetEvolveConstants.NetTrafficListener() { // from class: com.android.server.net.watchlist.vivonetevolve.nettoast.VivoNetToastServer.3
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetTrafficListener
            public void onAllUidNetqualUpdated(Map<Integer, LinkedList<Integer>> newAllUidNetqual) {
                VivoNetToastServer.this.mAllUidNetqual.clear();
                VivoNetToastServer.this.mAllUidNetqual.putAll(newAllUidNetqual);
            }
        };
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
        this.mVivoNetEvolve.registerAnalyserConfigListener(this.mNetToastConfListener);
        this.mVivoNetEvolve.registerNetvalidListener(this.mNetvalidlistener);
        this.mVivoNetEvolve.registerNetTrafficListener(this.mNetTrafficListener);
    }

    public boolean isNetToastConcern(int uid, String toastString) {
        boolean isConcerned = false;
        buildToastRecord(uid, toastString);
        try {
            try {
            } catch (Exception e) {
                e = e;
                logd("isNetToastConcern exception = " + e.getMessage());
                VDCRunningToastRecord();
                return isConcerned;
            }
        } catch (Exception e2) {
            e = e2;
        }
        if (this.mNetToastConf == null || !this.mNetToastConf.mFeatureEnabled || this.mNetToastConf.mConcernUidsList == null || !this.mNetToastConf.mConcernUidsList.containsKey(Integer.valueOf(uid))) {
            logd("isNetToastConcern: uid = " + uid + " not in list");
            if (this.mToastRecord != null) {
                this.mToastRecord.mNotifyReason = 1;
            }
            VDCRunningToastRecord();
            return isConcerned;
        }
        if (!this.mNetvalid) {
            this.mVivoNetEvolve.startDefaultNetvalidCheck();
            logd("isNetToastConcern: current network invalid");
            if (this.mToastRecord != null) {
                this.mToastRecord.mNotifyReason = 1;
            }
        } else if (this.mAllUidNetqual == null || this.mAllUidNetqual.isEmpty()) {
            logd("isNetToastConcern: get uid netqual failed");
            if (this.mToastRecord != null) {
                this.mToastRecord.mNotifyReason = 1;
            }
        } else {
            boolean isNetqualHarsh = true;
            int i = 5;
            if (this.mAllUidNetqual.containsKey(Integer.valueOf(uid))) {
                LinkedList<Integer> uidNetqual = this.mAllUidNetqual.get(Integer.valueOf(uid));
                if (uidNetqual.size() < 5) {
                    logd("isNetToastConcern: get uid netqual failed");
                } else {
                    long netPoorPeriod = uidNetqual.stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.nettoast.VivoNetToastServer$$ExternalSyntheticLambda0
                        @Override // java.util.function.Predicate
                        public final boolean test(Object obj) {
                            return VivoNetToastServer.lambda$isNetToastConcern$0((Integer) obj);
                        }
                    }).count();
                    if (0 == netPoorPeriod) {
                        logd("isNetToastConcern: uid = " + uid + " netPoorPeriod=" + netPoorPeriod);
                        isNetqualHarsh = false;
                    }
                }
            } else {
                boolean allOtherUidGood = true;
                Iterator<Integer> it = this.mAllUidNetqual.keySet().iterator();
                while (true) {
                    if (!it.hasNext()) {
                        break;
                    }
                    Integer otherUid = it.next();
                    LinkedList<Integer> otherUidNetqual = this.mAllUidNetqual.get(otherUid);
                    if (otherUidNetqual.size() >= i) {
                        long netPoorPeriod2 = otherUidNetqual.stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.nettoast.VivoNetToastServer$$ExternalSyntheticLambda1
                            @Override // java.util.function.Predicate
                            public final boolean test(Object obj) {
                                return VivoNetToastServer.lambda$isNetToastConcern$1((Integer) obj);
                            }
                        }).count();
                        boolean allOtherUidGood2 = allOtherUidGood;
                        if (0 != netPoorPeriod2) {
                            logd("isNetToastConcern: otherUid = " + otherUid + " netPoorPeriod=" + netPoorPeriod2);
                            allOtherUidGood = false;
                            break;
                        }
                        allOtherUidGood = allOtherUidGood2;
                        i = 5;
                    }
                }
                isNetqualHarsh = !allOtherUidGood;
            }
            if (this.mToastRecord != null) {
                this.mToastRecord.mNetworkQuality = isNetqualHarsh ? 4 : 0;
            }
            if (isNetqualHarsh) {
                if (this.mToastRecord != null) {
                    this.mToastRecord.mNotifyReason = 1;
                }
            } else {
                Set<String> uidConcernWords = this.mNetToastConf.mConcernUidsList.get(Integer.valueOf(uid));
                if (uidConcernWords == null || uidConcernWords.isEmpty()) {
                    logd("isNetToastConcern: uid = " + uid + " concerned null");
                    if (this.mToastRecord != null) {
                        this.mToastRecord.mNotifyReason = 1;
                    }
                } else {
                    for (String concernWord : uidConcernWords) {
                        if (toastString.contains(concernWord)) {
                            isConcerned = true;
                            logd("isNetToastConcern: uid = " + uid + " concernd=" + concernWord + " when netqual is good");
                            if (this.mToastRecord != null) {
                                this.mToastRecord.mNotifyReason = 0;
                            }
                        }
                    }
                }
            }
        }
        VDCRunningToastRecord();
        return isConcerned;
    }

    static /* synthetic */ boolean lambda$isNetToastConcern$0(Integer netqual) {
        return netqual.intValue() == -1;
    }

    static /* synthetic */ boolean lambda$isNetToastConcern$1(Integer netqual) {
        return netqual.intValue() == -1;
    }

    private static class ToastRecord {
        public static final int TOAST_CHARGED = 0;
        public static final int TOAST_DISCHARGED = 1;
        public int mNetworkQuality;
        public int mNotifyReason;
        public String mPackage;
        public long mToastTime;

        private ToastRecord() {
            this.mPackage = "";
        }

        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("Package=").append(this.mPackage).append(", ").append("ToastTime=").append(this.mToastTime).append(", ").append("NotifyReason=").append(this.mNotifyReason).append(", ").append("NetworkQuality=").append(this.mNetworkQuality).append(". ");
            return sb.toString();
        }
    }

    private void VDCRunningToastRecord() {
        if (this.mToastRecord == null) {
            return;
        }
        VDCLimitedOperate();
        if (this.mPublish.booleanValue()) {
            VDCToastRecord(this.mToastRecord);
            this.mPublishSum++;
            this.mToastRecord = null;
            return;
        }
        this.mToastRecord = null;
    }

    private void VDCLimitedOperate() {
        if (this.mPublishSum == 0) {
            this.mFirstPublishDay = LocalDate.now();
        }
        if (this.mLimitSum == this.mPublishSum) {
            Period period = Period.between(this.mFirstPublishDay, LocalDate.now());
            if (period.getDays() >= 1 || period.getMonths() != 0) {
                this.mPublishSum = 0;
                this.mPublish = true;
            } else {
                this.mPublish = false;
            }
        }
    }

    private void VDCToastRecord(ToastRecord record) {
        try {
            if (this.mITelephony == null) {
                this.mITelephony = ITelephony.Stub.asInterface(ServiceManager.getService("phone"));
            }
            if (record != null && this.mITelephony != null) {
                logd("VDCToastRecord: " + record.toString());
                VivoTelephonyApiParams param = new VivoTelephonyApiParams("API_TAG_setDataParam");
                param.put("eventId", 38210019);
                param.put("VpnPackage", record.mPackage);
                param.put("ToastTime", String.valueOf(record.mToastTime));
                param.put("NotifyReason", String.valueOf(record.mNotifyReason));
                param.put("NetworkQuality", String.valueOf(record.mNetworkQuality));
                this.mITelephony.vivoTelephonyApi(param);
            }
        } catch (Exception e) {
            logd("e = " + e.toString());
        }
    }

    private void buildToastRecord(int uid, String toastString) {
        PackageManager pm;
        String[] packages;
        this.mToastRecord = new ToastRecord();
        if (this.mContext != null && (pm = this.mContext.getPackageManager()) != null && (packages = pm.getPackagesForUid(uid)) != null && packages.length >= 1 && this.mToastRecord != null) {
            this.mToastRecord.mPackage = packages[0];
        }
        if (this.mToastRecord != null) {
            this.mToastRecord.mToastTime = System.currentTimeMillis();
        }
    }

    private static void logd(String s) {
        VSlog.d(TAG, s);
    }
}
