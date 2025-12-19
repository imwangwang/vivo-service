package com.android.server.net.watchlist.vivonetevolve.netqoe;

import android.content.Context;
import android.net.Network;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgDispatcher;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgHandler;
import com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer;
import com.android.server.power.stats.StoreUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetQoeServer extends Handler implements VivoNetEvolveConstants, VivoNetEvolveMsgHandler {
    private static final int EVENT_HANDLE_CONCERN_VNE_MSG = 1;
    private static final int EVENT_SEND_QOE_FILTER_TO_KERNEL = 0;
    private static final int EVENT_UPDATE_COLLECTION_NET_QOE = 2;
    public static final boolean LOG_SOCKET_DETAIL = SystemProperties.getBoolean("persist.vivo.netqoe_socket_detail", false);
    private static final int NET_QOE_COLLECTION_TYPE_DEV = 0;
    private static final int NET_QOE_COLLECTION_TYPE_NID = 2;
    private static final int NET_QOE_COLLECTION_TYPE_UID = 1;
    private static final int NET_QOE_COLLECTION_UNKNOW = -1;
    private static final int NET_QOE_RTT_RECORD_ROUND = 10;
    private static final int NET_QOE_SCORE_PROP_SOCKET_RTT = 4;
    private static final int NET_QOE_SCORE_PROP_SOCKET_TRS = 6;
    private static final int NET_QOE_SCORE_PROP_TRS_IN = 1;
    private static final int NET_QOE_SCORE_PROP_TRS_OUT = 5;
    private static final int NET_QOE_SCORE_RECORD_ROUND = 5;
    private static final int PERMANENT_ADDR_VALID_DURATION = 3600000;
    private static final String TAG = "VNE-VNQoeS";
    private Set<Integer> mConcernMsgs;
    private VivoNetEvolveConstants.AnalyserConfigListener mConfListener;
    private Context mContext;
    private CollectionInfo mDevNetQoeInfo;
    private CollectionNotifier mDevNetQoeNotifier;
    private Map<NetQoeInetAddr, Long> mEverConnectedAddrs;
    private boolean mKernelSupport;
    private NetQoeConfig mNetQoeConf;
    private VivoNetEvolveConstants.NetvalidListener mNetvalidListener;
    private Map<Integer, CollectionInfo> mNidNetQoeInfo;
    private Map<Integer, CollectionNotifier> mNidNetQoeNotifier;
    private Map<NetQoeInetAddr, LinkedList<Long>> mPermanentFailAddrs;
    private Set<Integer> mQoeDiagNet;
    private int mSystemDefaultNetId;
    private Map<Integer, CollectionInfo> mUidNetQoeInfo;
    private Map<Integer, CollectionNotifier> mUidNetQoeNotifier;
    private VivoNetEvolve mVivoNetEvolve;
    private VivoNetEvolveMsgDispatcher mVneMsgDispatcher;
    private int mVpnNetId;

    /* JADX INFO: Access modifiers changed from: private */
    static class SocketPhaseSnap {
        public long mPhaseByteIn;
        public long mPhaseByteOut;
        public long mPhaseByteRtx;
        public int mPhaseDupAck;
        public double mPhaseNetQoeScore;
        public int mPhasePackIn;
        public int mPhasePackOoo;
        public int mPhasePackOut;
        public int mPhasePackRtx;
        public int mPhaseQoeEvent;
        public int mPhaseQoeRTT;
        public NetQoeRecord mPhaseQoeRecord;
        public int mPhaseRcvWnd;
        public int mPhaseSndWnd;

        private SocketPhaseSnap() {
            this.mPhaseNetQoeScore = -1.0d;
            this.mPhaseQoeEvent = 0;
            this.mPhaseQoeRTT = 0;
            this.mPhaseSndWnd = 0;
            this.mPhaseRcvWnd = 0;
            this.mPhasePackOut = 0;
            this.mPhaseByteOut = 0L;
            this.mPhasePackRtx = 0;
            this.mPhaseByteRtx = 0L;
            this.mPhasePackIn = 0;
            this.mPhaseByteIn = 0L;
            this.mPhaseDupAck = 0;
            this.mPhasePackOoo = 0;
        }

        public void updateSocketPhaseScore() {
            double trsQoeScoreLevel;
            if (socketActiveInPhase()) {
                if (this.mPhaseQoeRTT > 0) {
                    trsQoeScoreLevel = (getRttQoeScoreLevel() * 0.4d) + (getTrsQoeScoreLevel() * 0.6d);
                } else {
                    trsQoeScoreLevel = getTrsQoeScoreLevel();
                }
                this.mPhaseNetQoeScore = trsQoeScoreLevel * 100.0d;
                return;
            }
            this.mPhaseNetQoeScore = -1.0d;
        }

        public boolean socketActiveInPhase() {
            return this.mPhaseQoeEvent != 0 || hasDataTransInPhase();
        }

        public boolean hasDataTransInPhase() {
            return getInTransPackInPhase() > 0 || getOutTransPackInPhase() > 0;
        }

        public int getInTransPackInPhase() {
            return Math.max(this.mPhasePackIn, this.mPhaseDupAck);
        }

        public int getOutTransPackInPhase() {
            return Math.max(this.mPhasePackOut, this.mPhasePackRtx);
        }

        private double getRttQoeScoreLevel() {
            double value;
            if (socketActiveInPhase()) {
                if (this.mPhaseQoeRTT <= 0) {
                    value = 0.0d;
                } else if (this.mPhaseQoeRTT <= 25000) {
                    value = 1.0d;
                } else if (this.mPhaseQoeRTT <= 50000) {
                    value = 0.9d;
                } else if (this.mPhaseQoeRTT <= 75000) {
                    value = 0.8d;
                } else if (this.mPhaseQoeRTT <= 100000) {
                    value = 0.7d;
                } else if (this.mPhaseQoeRTT <= 200000) {
                    value = 0.6d;
                } else if (this.mPhaseQoeRTT <= 300000) {
                    value = 0.5d;
                } else if (this.mPhaseQoeRTT <= 500000) {
                    value = 0.4d;
                } else if (this.mPhaseQoeRTT <= 700000) {
                    value = 0.3d;
                } else if (this.mPhaseQoeRTT <= 1000000) {
                    value = 0.2d;
                } else if (this.mPhaseQoeRTT <= 2000000) {
                    value = 0.1d;
                } else {
                    value = 0.0d;
                }
                if ((this.mPhaseQoeEvent & 4) != 0) {
                    return value * 0.8d;
                }
                return value;
            }
            return 1.0d;
        }

        private double getTrsQoeScoreLevel() {
            if (socketActiveInPhase()) {
                if (hasDataTransInPhase()) {
                    return (((getOutTransPackInPhase() * 5) * getRtxQoeScoreLevel()) + ((getInTransPackInPhase() * 1) * getOooQoeScoreLevel())) / ((getOutTransPackInPhase() * 5) + (getInTransPackInPhase() * 1));
                }
                return 0.0d;
            }
            return 1.0d;
        }

        private double getRtxQoeScoreLevel() {
            if ((this.mPhaseQoeEvent & 8) != 0) {
                return 0.0d;
            }
            if (getOutTransPackInPhase() <= 0) {
                return 1.0d;
            }
            double rtxRate = this.mPhasePackRtx / getOutTransPackInPhase();
            if (getOutTransPackInPhase() <= 5 || this.mPhaseByteIn > 153600) {
                if (rtxRate <= 0.2d) {
                    return 1.0d;
                }
                if (rtxRate <= 0.4d) {
                    return 0.8d;
                }
                if (rtxRate <= 0.6d) {
                    return 0.6d;
                }
                return rtxRate <= 0.8d ? 0.4d : 0.2d;
            }
            if (rtxRate <= 0.0d) {
                return 1.0d;
            }
            if (rtxRate <= 0.01d) {
                return 0.9d;
            }
            if (rtxRate <= 0.02d) {
                return 0.8d;
            }
            if (rtxRate <= 0.03d) {
                return 0.7d;
            }
            if (rtxRate <= 0.05d) {
                return 0.6d;
            }
            if (rtxRate <= 0.1d) {
                return 0.5d;
            }
            if (rtxRate <= 0.2d) {
                return 0.4d;
            }
            if (rtxRate <= 0.3d) {
                return 0.3d;
            }
            if (rtxRate <= 0.4d) {
                return 0.2d;
            }
            return rtxRate <= 0.5d ? 0.1d : 0.0d;
        }

        private double getOooQoeScoreLevel() {
            if ((this.mPhaseQoeEvent & 16) != 0) {
                return 0.0d;
            }
            if (getInTransPackInPhase() <= 0) {
                return 1.0d;
            }
            double oooRate = this.mPhaseDupAck / getInTransPackInPhase();
            if (getInTransPackInPhase() <= 5 || this.mPhaseByteIn > 307200) {
                if (oooRate <= 0.2d) {
                    return 1.0d;
                }
                if (oooRate <= 0.4d) {
                    return 0.8d;
                }
                if (oooRate <= 0.6d) {
                    return 0.6d;
                }
                return oooRate <= 0.8d ? 0.4d : 0.2d;
            }
            if (oooRate <= 0.0d) {
                return 1.0d;
            }
            if (oooRate <= 0.05d) {
                return 0.9d;
            }
            if (oooRate <= 0.1d) {
                return 0.8d;
            }
            if (oooRate <= 0.15d) {
                return 0.7d;
            }
            if (oooRate <= 0.2d) {
                return 0.6d;
            }
            if (oooRate <= 0.3d) {
                return 0.5d;
            }
            if (oooRate <= 0.4d) {
                return 0.4d;
            }
            if (oooRate <= 0.5d) {
                return 0.3d;
            }
            if (oooRate <= 0.7d) {
                return 0.2d;
            }
            return oooRate <= 0.9d ? 0.1d : 0.0d;
        }

        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("QS(").append((int) this.mPhaseNetQoeScore).append("),").append("QE(").append(this.mPhaseQoeEvent).append("),").append("QR(").append(this.mPhaseQoeRTT).append("),").append("SW(").append(this.mPhaseSndWnd).append("),").append("RW(").append(this.mPhaseRcvWnd).append("),").append("PO(").append(this.mPhasePackOut).append("),").append("BO(").append(this.mPhaseByteOut).append("),").append("PR(").append(this.mPhasePackRtx).append("),").append("BR(").append(this.mPhaseByteRtx).append("),").append("PI(").append(this.mPhasePackIn).append("),").append("BI(").append(this.mPhaseByteIn).append("),").append("DA(").append(this.mPhaseDupAck).append("),").append("PO(").append(this.mPhasePackOoo).append(")");
            return sb.toString();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class CollectionInfo {
        private long mCollectionLastUpdateTime;
        private VivoNetEvolveConstants.VneNetQoeScore mCollectionNetQoeScore;
        public Map<NetQoeSocket, SocketPhaseSnap> mConnectedTcpSocket;
        public Map<NetQoeSocket, SocketPhaseSnap> mDisconnectingTcpSocket;
        public Map<NetQoeSocket, SocketPhaseSnap> mDisconnectingUdpSocket;
        public Map<NetQoeSocket, SocketPhaseSnap> mExistingUdpSocket;
        public Map<NetQoeSocket, LinkedList<Integer>> mTcpSocketRTTHistory;

        private CollectionInfo() {
            this.mTcpSocketRTTHistory = new HashMap();
            this.mConnectedTcpSocket = new HashMap();
            this.mDisconnectingTcpSocket = new HashMap();
            this.mExistingUdpSocket = new HashMap();
            this.mDisconnectingUdpSocket = new HashMap();
            this.mCollectionLastUpdateTime = 0L;
            this.mCollectionNetQoeScore = new VivoNetEvolveConstants.VneNetQoeScore();
        }

        /* JADX WARN: Removed duplicated region for block: B:49:0x0196 A[Catch: Exception -> 0x01d6, TRY_LEAVE, TryCatch #1 {Exception -> 0x01d6, blocks: (B:46:0x0170, B:48:0x0176, B:49:0x0196), top: B:88:0x0170 }] */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void updateCollectionNetQoeScore() {
            /*
                Method dump skipped, instructions count: 615
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer.CollectionInfo.updateCollectionNetQoeScore():void");
        }

        public VivoNetEvolveConstants.VneNetQoeScore getCollectionNetQoeScore() {
            VivoNetEvolveConstants.VneNetQoeScore score = new VivoNetEvolveConstants.VneNetQoeScore();
            score.mScore = this.mCollectionNetQoeScore.mScore;
            score.mRTT = this.mCollectionNetQoeScore.mRTT;
            score.mEvent = this.mCollectionNetQoeScore.mEvent;
            score.mTxSpeed = this.mCollectionNetQoeScore.mTxSpeed;
            score.mRxSpeed = this.mCollectionNetQoeScore.mRxSpeed;
            score.mRtxRate = this.mCollectionNetQoeScore.mRtxRate;
            score.mOooRate = this.mCollectionNetQoeScore.mOooRate;
            return score;
        }

        private boolean isTcpTransActiveInLastPhase() {
            return this.mConnectedTcpSocket.entrySet().stream().anyMatch(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda38
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$isTcpTransActiveInLastPhase$0((Map.Entry) obj);
                }
            }) || this.mDisconnectingTcpSocket.entrySet().stream().anyMatch(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda39
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$isTcpTransActiveInLastPhase$1((Map.Entry) obj);
                }
            });
        }

        static /* synthetic */ boolean lambda$isTcpTransActiveInLastPhase$0(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).socketActiveInPhase();
        }

        static /* synthetic */ boolean lambda$isTcpTransActiveInLastPhase$1(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).socketActiveInPhase();
        }

        private long getTransActiveTcpNumInLastPhase() {
            return this.mConnectedTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda0
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getTransActiveTcpNumInLastPhase$2((Map.Entry) obj);
                }
            }).count() + this.mDisconnectingTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda1
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getTransActiveTcpNumInLastPhase$3((Map.Entry) obj);
                }
            }).count();
        }

        static /* synthetic */ boolean lambda$getTransActiveTcpNumInLastPhase$2(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).socketActiveInPhase();
        }

        static /* synthetic */ boolean lambda$getTransActiveTcpNumInLastPhase$3(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).socketActiveInPhase();
        }

        private boolean isTcpTransedDataInLastPhase() {
            return this.mConnectedTcpSocket.entrySet().stream().anyMatch(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda12
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$isTcpTransedDataInLastPhase$4((Map.Entry) obj);
                }
            }) || this.mDisconnectingTcpSocket.entrySet().stream().anyMatch(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda13
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$isTcpTransedDataInLastPhase$5((Map.Entry) obj);
                }
            });
        }

        static /* synthetic */ boolean lambda$isTcpTransedDataInLastPhase$4(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }

        static /* synthetic */ boolean lambda$isTcpTransedDataInLastPhase$5(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }

        private long getTransedDataTcpNumInLastPhase() {
            return this.mConnectedTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda10
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getTransedDataTcpNumInLastPhase$6((Map.Entry) obj);
                }
            }).count() + this.mDisconnectingTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda11
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getTransedDataTcpNumInLastPhase$7((Map.Entry) obj);
                }
            }).count();
        }

        static /* synthetic */ boolean lambda$getTransedDataTcpNumInLastPhase$6(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }

        static /* synthetic */ boolean lambda$getTransedDataTcpNumInLastPhase$7(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }

        private long getTcpTransedTxPackNumInLastPhase() {
            return this.mConnectedTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda14
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedTxPackNumInLastPhase$8((Map.Entry) obj);
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda15
                /*  JADX ERROR: JadxRuntimeException in pass: ModVisitor
                    jadx.core.utils.exceptions.JadxRuntimeException: Can't remove SSA var: r0v0 long, still in use, count: 1, list:
                      (r0v0 long) from 0x0006: RETURN (r0v0 long)
                    	at jadx.core.utils.InsnRemover.removeSsaVar(InsnRemover.java:162)
                    	at jadx.core.utils.InsnRemover.unbindResult(InsnRemover.java:127)
                    	at jadx.core.utils.InsnRemover.unbindInsn(InsnRemover.java:91)
                    	at jadx.core.utils.InsnRemover.addAndUnbind(InsnRemover.java:57)
                    	at jadx.core.dex.visitors.ModVisitor.removeStep(ModVisitor.java:468)
                    	at jadx.core.dex.visitors.ModVisitor.visit(ModVisitor.java:97)
                    */
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(java.lang.Object r3) {
                    /*
                        r2 = this;
                        java.util.Map$Entry r3 = (java.util.Map.Entry) r3
                        long r0 = com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedTxPackNumInLastPhase$9(r3)
                        return r0
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda15.applyAsLong(java.lang.Object):long");
                }
            }).sum() + this.mDisconnectingTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda16
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedTxPackNumInLastPhase$10((Map.Entry) obj);
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda17
                /*  JADX ERROR: JadxRuntimeException in pass: ModVisitor
                    jadx.core.utils.exceptions.JadxRuntimeException: Can't remove SSA var: r0v0 long, still in use, count: 1, list:
                      (r0v0 long) from 0x0006: RETURN (r0v0 long)
                    	at jadx.core.utils.InsnRemover.removeSsaVar(InsnRemover.java:162)
                    	at jadx.core.utils.InsnRemover.unbindResult(InsnRemover.java:127)
                    	at jadx.core.utils.InsnRemover.unbindInsn(InsnRemover.java:91)
                    	at jadx.core.utils.InsnRemover.addAndUnbind(InsnRemover.java:57)
                    	at jadx.core.dex.visitors.ModVisitor.removeStep(ModVisitor.java:468)
                    	at jadx.core.dex.visitors.ModVisitor.visit(ModVisitor.java:97)
                    */
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(java.lang.Object r3) {
                    /*
                        r2 = this;
                        java.util.Map$Entry r3 = (java.util.Map.Entry) r3
                        long r0 = com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedTxPackNumInLastPhase$11(r3)
                        return r0
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda17.applyAsLong(java.lang.Object):long");
                }
            }).sum();
        }

        static /* synthetic */ boolean lambda$getTcpTransedTxPackNumInLastPhase$8(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }

        static /* synthetic */ boolean lambda$getTcpTransedTxPackNumInLastPhase$10(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }

        private long getTcpTransedRtxPackNumInLastPhase() {
            return this.mConnectedTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda2
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedRtxPackNumInLastPhase$12((Map.Entry) obj);
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda3
                /*  JADX ERROR: JadxRuntimeException in pass: ModVisitor
                    jadx.core.utils.exceptions.JadxRuntimeException: Can't remove SSA var: r0v0 long, still in use, count: 1, list:
                      (r0v0 long) from 0x0006: RETURN (r0v0 long)
                    	at jadx.core.utils.InsnRemover.removeSsaVar(InsnRemover.java:162)
                    	at jadx.core.utils.InsnRemover.unbindResult(InsnRemover.java:127)
                    	at jadx.core.utils.InsnRemover.unbindInsn(InsnRemover.java:91)
                    	at jadx.core.utils.InsnRemover.addAndUnbind(InsnRemover.java:57)
                    	at jadx.core.dex.visitors.ModVisitor.removeStep(ModVisitor.java:468)
                    	at jadx.core.dex.visitors.ModVisitor.visit(ModVisitor.java:97)
                    */
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(java.lang.Object r3) {
                    /*
                        r2 = this;
                        java.util.Map$Entry r3 = (java.util.Map.Entry) r3
                        long r0 = com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedRtxPackNumInLastPhase$13(r3)
                        return r0
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda3.applyAsLong(java.lang.Object):long");
                }
            }).sum() + this.mDisconnectingTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda4
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedRtxPackNumInLastPhase$14((Map.Entry) obj);
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda5
                /*  JADX ERROR: JadxRuntimeException in pass: ModVisitor
                    jadx.core.utils.exceptions.JadxRuntimeException: Can't remove SSA var: r0v0 long, still in use, count: 1, list:
                      (r0v0 long) from 0x0006: RETURN (r0v0 long)
                    	at jadx.core.utils.InsnRemover.removeSsaVar(InsnRemover.java:162)
                    	at jadx.core.utils.InsnRemover.unbindResult(InsnRemover.java:127)
                    	at jadx.core.utils.InsnRemover.unbindInsn(InsnRemover.java:91)
                    	at jadx.core.utils.InsnRemover.addAndUnbind(InsnRemover.java:57)
                    	at jadx.core.dex.visitors.ModVisitor.removeStep(ModVisitor.java:468)
                    	at jadx.core.dex.visitors.ModVisitor.visit(ModVisitor.java:97)
                    */
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(java.lang.Object r3) {
                    /*
                        r2 = this;
                        java.util.Map$Entry r3 = (java.util.Map.Entry) r3
                        long r0 = com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedRtxPackNumInLastPhase$15(r3)
                        return r0
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda5.applyAsLong(java.lang.Object):long");
                }
            }).sum();
        }

        static /* synthetic */ boolean lambda$getTcpTransedRtxPackNumInLastPhase$12(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }

        static /* synthetic */ boolean lambda$getTcpTransedRtxPackNumInLastPhase$14(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }

        private long getTcpTransedRxPackNumInLastPhase() {
            return this.mConnectedTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda6
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedRxPackNumInLastPhase$16((Map.Entry) obj);
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda7
                /*  JADX ERROR: JadxRuntimeException in pass: ModVisitor
                    jadx.core.utils.exceptions.JadxRuntimeException: Can't remove SSA var: r0v0 long, still in use, count: 1, list:
                      (r0v0 long) from 0x0006: RETURN (r0v0 long)
                    	at jadx.core.utils.InsnRemover.removeSsaVar(InsnRemover.java:162)
                    	at jadx.core.utils.InsnRemover.unbindResult(InsnRemover.java:127)
                    	at jadx.core.utils.InsnRemover.unbindInsn(InsnRemover.java:91)
                    	at jadx.core.utils.InsnRemover.addAndUnbind(InsnRemover.java:57)
                    	at jadx.core.dex.visitors.ModVisitor.removeStep(ModVisitor.java:468)
                    	at jadx.core.dex.visitors.ModVisitor.visit(ModVisitor.java:97)
                    */
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(java.lang.Object r3) {
                    /*
                        r2 = this;
                        java.util.Map$Entry r3 = (java.util.Map.Entry) r3
                        long r0 = com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedRxPackNumInLastPhase$17(r3)
                        return r0
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda7.applyAsLong(java.lang.Object):long");
                }
            }).sum() + this.mDisconnectingTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda8
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedRxPackNumInLastPhase$18((Map.Entry) obj);
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda9
                /*  JADX ERROR: JadxRuntimeException in pass: ModVisitor
                    jadx.core.utils.exceptions.JadxRuntimeException: Can't remove SSA var: r0v0 long, still in use, count: 1, list:
                      (r0v0 long) from 0x0006: RETURN (r0v0 long)
                    	at jadx.core.utils.InsnRemover.removeSsaVar(InsnRemover.java:162)
                    	at jadx.core.utils.InsnRemover.unbindResult(InsnRemover.java:127)
                    	at jadx.core.utils.InsnRemover.unbindInsn(InsnRemover.java:91)
                    	at jadx.core.utils.InsnRemover.addAndUnbind(InsnRemover.java:57)
                    	at jadx.core.dex.visitors.ModVisitor.removeStep(ModVisitor.java:468)
                    	at jadx.core.dex.visitors.ModVisitor.visit(ModVisitor.java:97)
                    */
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(java.lang.Object r3) {
                    /*
                        r2 = this;
                        java.util.Map$Entry r3 = (java.util.Map.Entry) r3
                        long r0 = com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedRxPackNumInLastPhase$19(r3)
                        return r0
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda9.applyAsLong(java.lang.Object):long");
                }
            }).sum();
        }

        static /* synthetic */ boolean lambda$getTcpTransedRxPackNumInLastPhase$16(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }

        static /* synthetic */ boolean lambda$getTcpTransedRxPackNumInLastPhase$18(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }

        private long getTcpTransedOooPackNumInLastPhase() {
            return this.mConnectedTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda26
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedOooPackNumInLastPhase$20((Map.Entry) obj);
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda27
                /*  JADX ERROR: JadxRuntimeException in pass: ModVisitor
                    jadx.core.utils.exceptions.JadxRuntimeException: Can't remove SSA var: r0v0 long, still in use, count: 1, list:
                      (r0v0 long) from 0x0006: RETURN (r0v0 long)
                    	at jadx.core.utils.InsnRemover.removeSsaVar(InsnRemover.java:162)
                    	at jadx.core.utils.InsnRemover.unbindResult(InsnRemover.java:127)
                    	at jadx.core.utils.InsnRemover.unbindInsn(InsnRemover.java:91)
                    	at jadx.core.utils.InsnRemover.addAndUnbind(InsnRemover.java:57)
                    	at jadx.core.dex.visitors.ModVisitor.removeStep(ModVisitor.java:468)
                    	at jadx.core.dex.visitors.ModVisitor.visit(ModVisitor.java:97)
                    */
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(java.lang.Object r3) {
                    /*
                        r2 = this;
                        java.util.Map$Entry r3 = (java.util.Map.Entry) r3
                        long r0 = com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedOooPackNumInLastPhase$21(r3)
                        return r0
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda27.applyAsLong(java.lang.Object):long");
                }
            }).sum() + this.mDisconnectingTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda28
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedOooPackNumInLastPhase$22((Map.Entry) obj);
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda29
                /*  JADX ERROR: JadxRuntimeException in pass: ModVisitor
                    jadx.core.utils.exceptions.JadxRuntimeException: Can't remove SSA var: r0v0 long, still in use, count: 1, list:
                      (r0v0 long) from 0x0006: RETURN (r0v0 long)
                    	at jadx.core.utils.InsnRemover.removeSsaVar(InsnRemover.java:162)
                    	at jadx.core.utils.InsnRemover.unbindResult(InsnRemover.java:127)
                    	at jadx.core.utils.InsnRemover.unbindInsn(InsnRemover.java:91)
                    	at jadx.core.utils.InsnRemover.addAndUnbind(InsnRemover.java:57)
                    	at jadx.core.dex.visitors.ModVisitor.removeStep(ModVisitor.java:468)
                    	at jadx.core.dex.visitors.ModVisitor.visit(ModVisitor.java:97)
                    */
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(java.lang.Object r3) {
                    /*
                        r2 = this;
                        java.util.Map$Entry r3 = (java.util.Map.Entry) r3
                        long r0 = com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer.CollectionInfo.lambda$getTcpTransedOooPackNumInLastPhase$23(r3)
                        return r0
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda29.applyAsLong(java.lang.Object):long");
                }
            }).sum();
        }

        static /* synthetic */ boolean lambda$getTcpTransedOooPackNumInLastPhase$20(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }

        static /* synthetic */ boolean lambda$getTcpTransedOooPackNumInLastPhase$22(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }

        private long getAllTransedTxByteNumInLastPhase() {
            return this.mConnectedTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda18
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getAllTransedTxByteNumInLastPhase$24((Map.Entry) obj);
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda19
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(Object obj) {
                    return ((VivoNetQoeServer.SocketPhaseSnap) ((Map.Entry) obj).getValue()).mPhaseByteOut;
                }
            }).sum() + this.mDisconnectingTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda20
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getAllTransedTxByteNumInLastPhase$26((Map.Entry) obj);
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda21
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(Object obj) {
                    return ((VivoNetQoeServer.SocketPhaseSnap) ((Map.Entry) obj).getValue()).mPhaseByteOut;
                }
            }).sum() + this.mExistingUdpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda22
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return ((VivoNetQoeServer.SocketPhaseSnap) ((Map.Entry) obj).getValue()).hasDataTransInPhase();
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda23
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(Object obj) {
                    return ((VivoNetQoeServer.SocketPhaseSnap) ((Map.Entry) obj).getValue()).mPhaseByteOut;
                }
            }).sum() + this.mDisconnectingUdpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda24
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return ((VivoNetQoeServer.SocketPhaseSnap) ((Map.Entry) obj).getValue()).hasDataTransInPhase();
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda25
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(Object obj) {
                    return ((VivoNetQoeServer.SocketPhaseSnap) ((Map.Entry) obj).getValue()).mPhaseByteOut;
                }
            }).sum();
        }

        static /* synthetic */ boolean lambda$getAllTransedTxByteNumInLastPhase$24(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }

        static /* synthetic */ boolean lambda$getAllTransedTxByteNumInLastPhase$26(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }

        private long getAllTransedRxByteNumInLastPhase() {
            return this.mConnectedTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda30
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getAllTransedRxByteNumInLastPhase$32((Map.Entry) obj);
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda31
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(Object obj) {
                    return ((VivoNetQoeServer.SocketPhaseSnap) ((Map.Entry) obj).getValue()).mPhaseByteIn;
                }
            }).sum() + this.mDisconnectingTcpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda32
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoNetQoeServer.CollectionInfo.lambda$getAllTransedRxByteNumInLastPhase$34((Map.Entry) obj);
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda33
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(Object obj) {
                    return ((VivoNetQoeServer.SocketPhaseSnap) ((Map.Entry) obj).getValue()).mPhaseByteIn;
                }
            }).sum() + this.mExistingUdpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda34
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return ((VivoNetQoeServer.SocketPhaseSnap) ((Map.Entry) obj).getValue()).hasDataTransInPhase();
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda35
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(Object obj) {
                    return ((VivoNetQoeServer.SocketPhaseSnap) ((Map.Entry) obj).getValue()).mPhaseByteIn;
                }
            }).sum() + this.mDisconnectingUdpSocket.entrySet().stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda36
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return ((VivoNetQoeServer.SocketPhaseSnap) ((Map.Entry) obj).getValue()).hasDataTransInPhase();
                }
            }).mapToLong(new ToLongFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionInfo$$ExternalSyntheticLambda37
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(Object obj) {
                    return ((VivoNetQoeServer.SocketPhaseSnap) ((Map.Entry) obj).getValue()).mPhaseByteIn;
                }
            }).sum();
        }

        static /* synthetic */ boolean lambda$getAllTransedRxByteNumInLastPhase$32(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }

        static /* synthetic */ boolean lambda$getAllTransedRxByteNumInLastPhase$34(Map.Entry entry) {
            return ((NetQoeSocket) entry.getKey()).isDstGlobalAddr() && ((SocketPhaseSnap) entry.getValue()).hasDataTransInPhase();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class CollectionNotifier {
        public int mCollectionId;
        public int mCollectionType;
        private Map<VivoNetEvolveConstants.NetQoeListener, Handler> mListeners = new ConcurrentHashMap();
        public LinkedList<VivoNetEvolveConstants.VneNetQoeScore> mCollectionNetQoeScores = new LinkedList<>();

        public CollectionNotifier(int collectionType, int collectionId) {
            this.mCollectionType = -1;
            this.mCollectionId = -1;
            this.mCollectionType = collectionType;
            this.mCollectionId = collectionId;
        }

        public void onCollectionNetQoeScoreUpdated(VivoNetEvolveConstants.VneNetQoeScore newNetQoeScore) {
            this.mCollectionNetQoeScores.offer(newNetQoeScore);
            while (this.mCollectionNetQoeScores.size() > 5) {
                this.mCollectionNetQoeScores.poll();
            }
            notifyNetQoeScoreToAllListener();
        }

        public void notifyNetQoeScoreToListener(final VivoNetEvolveConstants.NetQoeListener listener) {
            if (-1 == this.mCollectionType || !this.mListeners.containsKey(listener) || this.mListeners.get(listener) == null) {
                return;
            }
            final LinkedList<VivoNetEvolveConstants.VneNetQoeScore> collectionNetQoeScores = new LinkedList<>();
            collectionNetQoeScores.addAll(this.mCollectionNetQoeScores);
            this.mListeners.get(listener).post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$CollectionNotifier$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$notifyNetQoeScoreToListener$0(listener, collectionNetQoeScores);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$notifyNetQoeScoreToListener$0(VivoNetEvolveConstants.NetQoeListener listener, LinkedList collectionNetQoeScores) {
            switch (this.mCollectionType) {
                case 0:
                    listener.onDevNetQoeScoreChanged(collectionNetQoeScores);
                    break;
                case 1:
                    listener.onUidNetQoeScoreChanged(this.mCollectionId, collectionNetQoeScores);
                    break;
                case 2:
                    listener.onNidNetQoeScoreChanged(this.mCollectionId, collectionNetQoeScores);
                    break;
            }
        }

        private void notifyNetQoeScoreToAllListener() {
            for (VivoNetEvolveConstants.NetQoeListener listener : this.mListeners.keySet()) {
                notifyNetQoeScoreToListener(listener);
            }
        }
    }

    public VivoNetQoeServer(Context context, Looper looper, VivoNetEvolve vivoNetEvolve, VivoNetEvolveMsgDispatcher vneMsgDispather) {
        super(looper);
        this.mConcernMsgs = (Set) Stream.of((Object[]) new Integer[]{0, 9}).collect(Collectors.toSet());
        this.mKernelSupport = false;
        this.mSystemDefaultNetId = -1;
        this.mVpnNetId = -1;
        this.mQoeDiagNet = new HashSet();
        this.mPermanentFailAddrs = new HashMap();
        this.mEverConnectedAddrs = new HashMap();
        this.mDevNetQoeInfo = new CollectionInfo();
        this.mDevNetQoeNotifier = new CollectionNotifier(0, -1);
        this.mUidNetQoeInfo = new HashMap();
        this.mUidNetQoeNotifier = new HashMap();
        this.mNidNetQoeInfo = new HashMap();
        this.mNidNetQoeNotifier = new HashMap();
        this.mConfListener = new VivoNetEvolveConstants.AnalyserConfigListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer.1
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.AnalyserConfigListener
            public void onNetQoeConfigChanged(NetQoeConfig newNetQoeConfig) {
                VivoNetQoeServer.this.mNetQoeConf = newNetQoeConfig;
                VivoNetQoeServer.this.sendUniqueMessage(VivoNetQoeServer.this.obtainMessage(0), 0L);
            }
        };
        this.mNetvalidListener = new VivoNetEvolveConstants.NetvalidListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer.2
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onSystemDefaultNetworkAvailable(Network network) {
                if (VivoNetQoeServer.this.mSystemDefaultNetId != network.getNetId()) {
                    VivoNetQoeServer.this.mSystemDefaultNetId = network.getNetId();
                    VivoNetQoeServer.this.sendUniqueMessage(VivoNetQoeServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onSystemDefaultNetworkLost(Network network) {
                if (VivoNetQoeServer.this.mSystemDefaultNetId == network.getNetId()) {
                    VivoNetQoeServer.this.mSystemDefaultNetId = -1;
                    VivoNetQoeServer.this.sendUniqueMessage(VivoNetQoeServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onVpnNetworkAvailable(Network network) {
                if (VivoNetQoeServer.this.mVpnNetId != network.getNetId()) {
                    VivoNetQoeServer.this.mVpnNetId = network.getNetId();
                    VivoNetQoeServer.this.sendUniqueMessage(VivoNetQoeServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onVpnNetworkLost(Network network) {
                if (VivoNetQoeServer.this.mVpnNetId == network.getNetId()) {
                    VivoNetQoeServer.this.mVpnNetId = -1;
                    VivoNetQoeServer.this.sendUniqueMessage(VivoNetQoeServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onInetNetworkAvailable(Network network) {
                if (!VivoNetQoeServer.this.mQoeDiagNet.contains(Integer.valueOf(network.getNetId()))) {
                    VivoNetQoeServer.this.mQoeDiagNet.add(Integer.valueOf(network.getNetId()));
                    VivoNetQoeServer.this.sendUniqueMessage(VivoNetQoeServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onInetNetworkLost(Network network) {
                if (VivoNetQoeServer.this.mQoeDiagNet.contains(Integer.valueOf(network.getNetId()))) {
                    VivoNetQoeServer.this.mQoeDiagNet.remove(Integer.valueOf(network.getNetId()));
                    VivoNetQoeServer.this.sendUniqueMessage(VivoNetQoeServer.this.obtainMessage(0), 0L);
                }
            }
        };
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
        this.mVneMsgDispatcher = vneMsgDispather;
        this.mVneMsgDispatcher.registerConcernMsg(this.mConcernMsgs, this);
    }

    public void registerDevNetQoeListener(final VivoNetEvolveConstants.NetQoeListener listener, final Handler handler) {
        if (listener != null && handler != null) {
            post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerDevNetQoeListener$0(listener, handler);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerDevNetQoeListener$0(VivoNetEvolveConstants.NetQoeListener listener, Handler handler) {
        this.mDevNetQoeNotifier.mListeners.put(listener, handler);
        this.mDevNetQoeNotifier.notifyNetQoeScoreToListener(listener);
    }

    public void unregisterDevNetQoeListener(final VivoNetEvolveConstants.NetQoeListener listener) {
        if (listener == null) {
            return;
        }
        post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$unregisterDevNetQoeListener$1(listener);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$unregisterDevNetQoeListener$1(VivoNetEvolveConstants.NetQoeListener listener) {
        if (this.mDevNetQoeNotifier.mListeners.containsKey(listener)) {
            this.mDevNetQoeNotifier.mListeners.remove(listener);
        }
    }

    public void registerUidNetQoeListener(final int[] uids, final VivoNetEvolveConstants.NetQoeListener listener, final Handler handler) {
        if (listener != null && handler != null && uids != null && uids.length > 0) {
            post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$$ExternalSyntheticLambda7
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerUidNetQoeListener$2(uids, listener, handler);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerUidNetQoeListener$2(int[] uids, VivoNetEvolveConstants.NetQoeListener listener, Handler handler) {
        CollectionNotifier uidCollectionNotifier;
        for (int i : uids) {
            Integer uid = Integer.valueOf(i);
            if (this.mUidNetQoeNotifier.containsKey(uid)) {
                uidCollectionNotifier = this.mUidNetQoeNotifier.get(uid);
            } else {
                uidCollectionNotifier = new CollectionNotifier(1, uid.intValue());
                this.mUidNetQoeNotifier.put(uid, uidCollectionNotifier);
            }
            uidCollectionNotifier.mListeners.put(listener, handler);
            uidCollectionNotifier.notifyNetQoeScoreToListener(listener);
        }
    }

    public void unregisterUidNetQoeListener(final int[] uids, final VivoNetEvolveConstants.NetQoeListener listener) {
        if (listener == null || uids == null || uids.length == 0) {
            return;
        }
        post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$unregisterUidNetQoeListener$3(uids, listener);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$unregisterUidNetQoeListener$3(int[] uids, VivoNetEvolveConstants.NetQoeListener listener) {
        for (int i : uids) {
            Integer uid = Integer.valueOf(i);
            if (this.mUidNetQoeNotifier.containsKey(uid)) {
                CollectionNotifier uidCollectionNotifier = this.mUidNetQoeNotifier.get(uid);
                if (uidCollectionNotifier.mListeners.containsKey(listener)) {
                    uidCollectionNotifier.mListeners.remove(listener);
                    if (uidCollectionNotifier.mListeners.isEmpty()) {
                        this.mUidNetQoeNotifier.remove(uid);
                    }
                }
            }
        }
    }

    public void registerNidNetQoeListener(final int[] nids, final VivoNetEvolveConstants.NetQoeListener listener, final Handler handler) {
        if (listener != null && handler != null && nids != null && nids.length > 0) {
            post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$$ExternalSyntheticLambda8
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerNidNetQoeListener$4(nids, listener, handler);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerNidNetQoeListener$4(int[] nids, VivoNetEvolveConstants.NetQoeListener listener, Handler handler) {
        CollectionNotifier nidCollectionNotifier;
        for (int i : nids) {
            Integer nid = Integer.valueOf(i);
            if (this.mNidNetQoeNotifier.containsKey(nid)) {
                nidCollectionNotifier = this.mNidNetQoeNotifier.get(nid);
            } else {
                nidCollectionNotifier = new CollectionNotifier(2, nid.intValue());
                this.mNidNetQoeNotifier.put(nid, nidCollectionNotifier);
            }
            nidCollectionNotifier.mListeners.put(listener, handler);
            nidCollectionNotifier.notifyNetQoeScoreToListener(listener);
        }
    }

    public void unregisterNidNetQoeListener(final int[] nids, final VivoNetEvolveConstants.NetQoeListener listener) {
        if (listener == null || nids == null || nids.length == 0) {
            return;
        }
        post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$unregisterNidNetQoeListener$5(nids, listener);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$unregisterNidNetQoeListener$5(int[] nids, VivoNetEvolveConstants.NetQoeListener listener) {
        for (int i : nids) {
            Integer nid = Integer.valueOf(i);
            if (this.mNidNetQoeNotifier.containsKey(nid)) {
                CollectionNotifier nidCollectionNotifier = this.mNidNetQoeNotifier.get(nid);
                if (nidCollectionNotifier.mListeners.containsKey(listener)) {
                    nidCollectionNotifier.mListeners.remove(listener);
                    if (nidCollectionNotifier.mListeners.isEmpty()) {
                        this.mNidNetQoeNotifier.remove(nid);
                    }
                }
            }
        }
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        switch (msg.what) {
            case 0:
                sendQoeFilterToKernel();
                break;
            case 1:
                onHandleVivoNetEvolveMsg((VivoNetEvolveMsg) msg.obj);
                break;
            case 2:
                updateCollectionNetQoeScore();
                break;
        }
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgHandler
    public void handleVivoNetEvolveMsg(VivoNetEvolveMsg msg) {
        if (this.mConcernMsgs.contains(Integer.valueOf(msg.getMsgId()))) {
            sendMessage(obtainMessage(1, msg));
        } else {
            logd("received unconcerned vne msg = " + msg.getMsgId());
        }
    }

    private void sendQoeFilterToKernel() {
        if (!this.mKernelSupport) {
            return;
        }
        NetQoeFilterMsg netQoeFilterMsg = (NetQoeFilterMsg) VivoNetEvolveMsgFactory.buildEmptyMsg(8);
        if (this.mNetQoeConf == null || !this.mNetQoeConf.mFeatureEnabled || ((!this.mNetQoeConf.mQoeDiagUnlimitedUid && (this.mNetQoeConf.mQoeDiagUids == null || this.mNetQoeConf.mQoeDiagUids.isEmpty())) || this.mSystemDefaultNetId <= 0 || this.mQoeDiagNet.isEmpty())) {
            netQoeFilterMsg.setNetQoeEnabled(false);
        } else {
            netQoeFilterMsg.setNetQoeEnabled(true);
            netQoeFilterMsg.setSystemDefaultNetId(this.mSystemDefaultNetId);
            netQoeFilterMsg.setVpnNetId(this.mVpnNetId);
            netQoeFilterMsg.setQoeDiagNetwork(this.mQoeDiagNet);
            if (this.mNetQoeConf.mQoeDiagUnlimitedUid) {
                netQoeFilterMsg.setUnlimitUid();
            } else {
                netQoeFilterMsg.setQoeDiagUid(this.mNetQoeConf.mQoeDiagUids);
            }
        }
        logd("sendDiagFilterToKernel = " + netQoeFilterMsg);
        this.mVneMsgDispatcher.dispatchVneMsg(netQoeFilterMsg);
    }

    private void onHandleVivoNetEvolveMsg(VivoNetEvolveMsg msg) {
        switch (msg.getMsgId()) {
            case 0:
                this.mKernelSupport = true;
                this.mVivoNetEvolve.registerAnalyserConfigListener(this.mConfListener);
                this.mVivoNetEvolve.registerNetvalidListener(this.mNetvalidListener);
                sendUniqueMessage(obtainMessage(0), 0L);
                break;
            case 9:
                if (msg instanceof NetQoeReportMsg) {
                    NetQoeReportMsg qoeReportMsg = (NetQoeReportMsg) msg;
                    if (1 == qoeReportMsg.getReportType()) {
                        handleNetQoeSocketDestroyMsg(qoeReportMsg);
                        break;
                    } else if (2 == qoeReportMsg.getReportType()) {
                        handleNetQoeSocketSnapShotMsg(qoeReportMsg);
                        break;
                    } else if (3 == qoeReportMsg.getReportType()) {
                        handleNetQoeSocketExceptionMsg(qoeReportMsg);
                        break;
                    }
                }
                break;
        }
    }

    private void handleNetQoeSocketDestroyMsg(NetQoeReportMsg qoeReportMsg) {
        SocketPhaseSnap destroyTcpSocketPhaseSnap;
        int medRTT;
        SocketPhaseSnap destroyUdpSocketPhaseSnap;
        Map<NetQoeSocket, NetQoeRecord> destroySocketSnapShot = qoeReportMsg.getNetQoeRecords();
        for (NetQoeSocket destroySocket : destroySocketSnapShot.keySet()) {
            if (6 == destroySocket.getProtocol()) {
                NetQoeRecord destroyTcpSocketPhaseRecord = destroySocketSnapShot.get(destroySocket);
                if (this.mDevNetQoeInfo.mConnectedTcpSocket.containsKey(destroySocket)) {
                    destroyTcpSocketPhaseSnap = this.mDevNetQoeInfo.mConnectedTcpSocket.remove(destroySocket);
                } else {
                    destroyTcpSocketPhaseSnap = new SocketPhaseSnap();
                }
                destroyTcpSocketPhaseSnap.mPhaseNetQoeScore = -1.0d;
                LinkedList<Integer> destroyTcpSocketRttHistory = null;
                if (this.mDevNetQoeInfo.mTcpSocketRTTHistory.containsKey(destroySocket)) {
                    LinkedList<Integer> destroyTcpSocketRttHistory2 = this.mDevNetQoeInfo.mTcpSocketRTTHistory.remove(destroySocket);
                    destroyTcpSocketRttHistory = destroyTcpSocketRttHistory2;
                }
                if (destroyTcpSocketPhaseRecord.getCurRtt() > 0) {
                    if (destroyTcpSocketPhaseRecord.getSmtRtt() > 0) {
                        medRTT = destroyTcpSocketPhaseRecord.getSmtRtt();
                    } else {
                        medRTT = destroyTcpSocketPhaseRecord.getMedRTT() > 0 ? destroyTcpSocketPhaseRecord.getMedRTT() : destroyTcpSocketPhaseRecord.getCurRtt();
                    }
                    destroyTcpSocketPhaseSnap.mPhaseQoeRTT = medRTT;
                } else {
                    int lastValidRtt = 0;
                    if (destroyTcpSocketRttHistory != null && !destroyTcpSocketRttHistory.isEmpty()) {
                        int i = destroyTcpSocketRttHistory.size() - 1;
                        while (true) {
                            if (i < 0) {
                                break;
                            }
                            if (destroyTcpSocketRttHistory.get(i).intValue() > 0) {
                                lastValidRtt = destroyTcpSocketRttHistory.get(i).intValue();
                                break;
                            }
                            i--;
                        }
                    }
                    destroyTcpSocketPhaseSnap.mPhaseQoeRTT = lastValidRtt;
                }
                destroyTcpSocketPhaseSnap.mPhaseQoeRecord = destroyTcpSocketPhaseRecord;
                destroyTcpSocketPhaseSnap.mPhaseQoeEvent = destroyTcpSocketPhaseRecord.getQoeEvent();
                destroyTcpSocketPhaseSnap.mPhaseSndWnd = destroyTcpSocketPhaseRecord.getSndWnd();
                destroyTcpSocketPhaseSnap.mPhaseRcvWnd = destroyTcpSocketPhaseRecord.getRcvWnd();
                destroyTcpSocketPhaseSnap.mPhasePackOut = Math.max(0, destroyTcpSocketPhaseRecord.getPackOut());
                destroyTcpSocketPhaseSnap.mPhaseByteOut = Math.max(0L, destroyTcpSocketPhaseRecord.getByteOut());
                destroyTcpSocketPhaseSnap.mPhasePackRtx = Math.max(0, destroyTcpSocketPhaseRecord.getPackRtx());
                destroyTcpSocketPhaseSnap.mPhaseByteRtx = Math.max(0L, destroyTcpSocketPhaseRecord.getByteRtx());
                destroyTcpSocketPhaseSnap.mPhasePackIn = Math.max(0, destroyTcpSocketPhaseRecord.getPackIn());
                destroyTcpSocketPhaseSnap.mPhaseByteIn = Math.max(0L, destroyTcpSocketPhaseRecord.getByteIn());
                destroyTcpSocketPhaseSnap.mPhaseDupAck = Math.max(0, destroyTcpSocketPhaseRecord.getDupAck());
                destroyTcpSocketPhaseSnap.mPhasePackOoo = Math.max(0, destroyTcpSocketPhaseRecord.getOooSeg());
                destroyTcpSocketPhaseSnap.updateSocketPhaseScore();
                this.mDevNetQoeInfo.mDisconnectingTcpSocket.put(destroySocket, destroyTcpSocketPhaseSnap);
                NetQoeInetAddr socketAddr = destroySocket.getDstAddrInfo();
                if (destroyTcpSocketPhaseSnap.mPhasePackOut <= 0 && destroyTcpSocketPhaseSnap.mPhasePackIn <= 0) {
                    if (!this.mEverConnectedAddrs.containsKey(socketAddr) && this.mPermanentFailAddrs.containsKey(socketAddr) && this.mPermanentFailAddrs.get(socketAddr).size() >= 3) {
                        if (LOG_SOCKET_DETAIL) {
                            logd("handleNetQoeSocketDestroyMsg: " + destroySocket + " HandShake FailPermanent");
                        }
                        this.mDevNetQoeInfo.mDisconnectingTcpSocket.remove(destroyTcpSocketPhaseSnap);
                    } else if (LOG_SOCKET_DETAIL) {
                        logd("handleNetQoeSocketDestroyMsg: " + destroySocket + " HandShake FailEndRetry = " + destroyTcpSocketPhaseSnap);
                    }
                } else {
                    if (LOG_SOCKET_DETAIL) {
                        logd("handleNetQoeSocketDestroyMsg: " + destroySocket + " Transaction Disconnect = " + destroyTcpSocketPhaseSnap);
                    }
                    if (this.mPermanentFailAddrs.containsKey(socketAddr)) {
                        this.mEverConnectedAddrs.put(socketAddr, Long.valueOf(System.currentTimeMillis()));
                    }
                }
            } else if (17 == destroySocket.getProtocol()) {
                NetQoeRecord destroyUdpSocketPhaseRecord = destroySocketSnapShot.get(destroySocket);
                if (this.mDevNetQoeInfo.mExistingUdpSocket.containsKey(destroySocket)) {
                    destroyUdpSocketPhaseSnap = this.mDevNetQoeInfo.mExistingUdpSocket.remove(destroySocket);
                } else {
                    destroyUdpSocketPhaseSnap = new SocketPhaseSnap();
                }
                destroyUdpSocketPhaseSnap.mPhaseQoeRecord = destroyUdpSocketPhaseRecord;
                destroyUdpSocketPhaseSnap.mPhasePackOut = Math.max(0, destroyUdpSocketPhaseRecord.getPackOut());
                destroyUdpSocketPhaseSnap.mPhaseByteOut = Math.max(0L, destroyUdpSocketPhaseRecord.getByteOut());
                destroyUdpSocketPhaseSnap.mPhasePackIn = Math.max(0, destroyUdpSocketPhaseRecord.getPackIn());
                destroyUdpSocketPhaseSnap.mPhaseByteIn = Math.max(0L, destroyUdpSocketPhaseRecord.getByteIn());
                this.mDevNetQoeInfo.mDisconnectingUdpSocket.put(destroySocket, destroyUdpSocketPhaseSnap);
                if (LOG_SOCKET_DETAIL) {
                    logd("handleNetQoeSocketDestroyMsg: " + destroySocket + " Transaction Disconnect = " + destroyUdpSocketPhaseSnap);
                }
            }
        }
    }

    private void handleNetQoeSocketSnapShotMsg(NetQoeReportMsg qoeReportMsg) {
        int i;
        String str;
        LinkedList<Integer> connectedTcpSocketRttHistory;
        int curPhaseSnapRtt;
        int medRTT;
        String str2;
        Iterator<Map.Entry<NetQoeSocket, LinkedList<Integer>>> tcpSocketRTTHistoryIt;
        Iterator<Map.Entry<NetQoeSocket, SocketPhaseSnap>> connectedTcpSocketPhaseSnapIt;
        LinkedList<Integer> connectedTcpSocketRttHistory2;
        int curPhaseSnapRtt2;
        int medRTT2;
        Map<NetQoeSocket, NetQoeRecord> allSocketSnap = qoeReportMsg.getNetQoeRecords();
        Iterator<Map.Entry<NetQoeSocket, LinkedList<Integer>>> tcpSocketRTTHistoryIt2 = this.mDevNetQoeInfo.mTcpSocketRTTHistory.entrySet().iterator();
        while (true) {
            i = 10;
            if (!tcpSocketRTTHistoryIt2.hasNext()) {
                break;
            }
            Map.Entry<NetQoeSocket, LinkedList<Integer>> tcpSocketRTTHistoryEntry = tcpSocketRTTHistoryIt2.next();
            NetQoeSocket rttHistorysocket = tcpSocketRTTHistoryEntry.getKey();
            if (!allSocketSnap.containsKey(rttHistorysocket)) {
                LinkedList<Integer> tcpSocketRTTHistory = tcpSocketRTTHistoryEntry.getValue();
                tcpSocketRTTHistory.offer(0);
                while (tcpSocketRTTHistory.size() > 10) {
                    tcpSocketRTTHistory.poll();
                }
                if (tcpSocketRTTHistory.size() == 10 && tcpSocketRTTHistory.stream().allMatch(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$$ExternalSyntheticLambda9
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return VivoNetQoeServer.lambda$handleNetQoeSocketSnapShotMsg$6((Integer) obj);
                    }
                })) {
                    tcpSocketRTTHistoryIt2.remove();
                }
            }
        }
        Iterator<Map.Entry<NetQoeSocket, SocketPhaseSnap>> connectedTcpSocketPhaseSnapIt2 = this.mDevNetQoeInfo.mConnectedTcpSocket.entrySet().iterator();
        while (true) {
            str = "handleNetQoeSocketSnapShotMsg: ";
            if (!connectedTcpSocketPhaseSnapIt2.hasNext()) {
                break;
            }
            Map.Entry<NetQoeSocket, SocketPhaseSnap> connectedTcpSocketPhaseSnapEntry = connectedTcpSocketPhaseSnapIt2.next();
            NetQoeSocket connectedTcpSocket = connectedTcpSocketPhaseSnapEntry.getKey();
            if (!allSocketSnap.containsKey(connectedTcpSocket)) {
                if (LOG_SOCKET_DETAIL) {
                    logd("handleNetQoeSocketSnapShotMsg: " + connectedTcpSocket + " Transaction Inactive");
                }
                connectedTcpSocketPhaseSnapIt2.remove();
            } else {
                NetQoeRecord connectedTcpSocketPhaseRecord = allSocketSnap.remove(connectedTcpSocket);
                SocketPhaseSnap connectedTcpSocketPhaseSnap = connectedTcpSocketPhaseSnapEntry.getValue();
                connectedTcpSocketPhaseSnap.mPhaseNetQoeScore = -1.0d;
                if (this.mDevNetQoeInfo.mTcpSocketRTTHistory.containsKey(connectedTcpSocket)) {
                    connectedTcpSocketRttHistory2 = this.mDevNetQoeInfo.mTcpSocketRTTHistory.get(connectedTcpSocket);
                } else {
                    connectedTcpSocketRttHistory2 = new LinkedList<>();
                    this.mDevNetQoeInfo.mTcpSocketRTTHistory.put(connectedTcpSocket, connectedTcpSocketRttHistory2);
                }
                if (connectedTcpSocketPhaseRecord.getCurRtt() > 0) {
                    if (connectedTcpSocketPhaseRecord.getSmtRtt() > 0) {
                        medRTT2 = connectedTcpSocketPhaseRecord.getSmtRtt();
                    } else {
                        medRTT2 = connectedTcpSocketPhaseRecord.getMedRTT() > 0 ? connectedTcpSocketPhaseRecord.getMedRTT() : connectedTcpSocketPhaseRecord.getCurRtt();
                    }
                    curPhaseSnapRtt2 = medRTT2;
                    connectedTcpSocketPhaseSnap.mPhaseQoeRTT = curPhaseSnapRtt2;
                } else {
                    curPhaseSnapRtt2 = 0;
                    int lastValidRtt = 0;
                    if (connectedTcpSocketRttHistory2 != null && !connectedTcpSocketRttHistory2.isEmpty()) {
                        int i2 = connectedTcpSocketRttHistory2.size() - 1;
                        while (true) {
                            if (i2 < 0) {
                                break;
                            }
                            if (connectedTcpSocketRttHistory2.get(i2).intValue() > 0) {
                                lastValidRtt = connectedTcpSocketRttHistory2.get(i2).intValue();
                                break;
                            }
                            i2--;
                        }
                    }
                    connectedTcpSocketPhaseSnap.mPhaseQoeRTT = lastValidRtt;
                }
                connectedTcpSocketRttHistory2.offer(Integer.valueOf(curPhaseSnapRtt2));
                while (connectedTcpSocketRttHistory2.size() > i) {
                    connectedTcpSocketRttHistory2.poll();
                }
                connectedTcpSocketPhaseSnap.mPhaseQoeRecord = connectedTcpSocketPhaseRecord;
                connectedTcpSocketPhaseSnap.mPhaseQoeEvent = connectedTcpSocketPhaseRecord.getQoeEvent();
                connectedTcpSocketPhaseSnap.mPhaseSndWnd = connectedTcpSocketPhaseRecord.getSndWnd();
                connectedTcpSocketPhaseSnap.mPhaseRcvWnd = connectedTcpSocketPhaseRecord.getRcvWnd();
                connectedTcpSocketPhaseSnap.mPhasePackOut = Math.max(0, connectedTcpSocketPhaseRecord.getPackOut());
                connectedTcpSocketPhaseSnap.mPhaseByteOut = Math.max(0L, connectedTcpSocketPhaseRecord.getByteOut());
                connectedTcpSocketPhaseSnap.mPhasePackRtx = Math.max(0, connectedTcpSocketPhaseRecord.getPackRtx());
                connectedTcpSocketPhaseSnap.mPhaseByteRtx = Math.max(0L, connectedTcpSocketPhaseRecord.getByteRtx());
                connectedTcpSocketPhaseSnap.mPhasePackIn = Math.max(0, connectedTcpSocketPhaseRecord.getPackIn());
                connectedTcpSocketPhaseSnap.mPhaseByteIn = Math.max(0L, connectedTcpSocketPhaseRecord.getByteIn());
                connectedTcpSocketPhaseSnap.mPhaseDupAck = Math.max(0, connectedTcpSocketPhaseRecord.getDupAck());
                connectedTcpSocketPhaseSnap.mPhasePackOoo = Math.max(0, connectedTcpSocketPhaseRecord.getOooSeg());
                connectedTcpSocketPhaseSnap.updateSocketPhaseScore();
                NetQoeInetAddr socketAddr = connectedTcpSocket.getDstAddrInfo();
                if (connectedTcpSocketPhaseSnap.mPhasePackOut <= 0 && connectedTcpSocketPhaseSnap.mPhasePackIn <= 0) {
                    if (this.mEverConnectedAddrs.containsKey(socketAddr) || !this.mPermanentFailAddrs.containsKey(socketAddr) || this.mPermanentFailAddrs.get(socketAddr).size() < 3) {
                        String str3 = "handleNetQoeSocketSnapShotMsg: ";
                        if (LOG_SOCKET_DETAIL) {
                            logd(str3 + connectedTcpSocket + " HandShake ContinueRetry = " + connectedTcpSocketPhaseSnap);
                        }
                    } else {
                        if (LOG_SOCKET_DETAIL) {
                            logd("handleNetQoeSocketSnapShotMsg: " + connectedTcpSocket + " HandShake FailPermanent");
                        }
                        connectedTcpSocketPhaseSnapIt2.remove();
                        this.mDevNetQoeInfo.mTcpSocketRTTHistory.remove(connectedTcpSocket);
                    }
                } else {
                    if (LOG_SOCKET_DETAIL) {
                        logd("handleNetQoeSocketSnapShotMsg: " + connectedTcpSocket + " Transaction Continue = " + connectedTcpSocketPhaseSnap);
                    }
                    if (this.mPermanentFailAddrs.containsKey(socketAddr)) {
                        this.mEverConnectedAddrs.put(socketAddr, Long.valueOf(System.currentTimeMillis()));
                    }
                }
            }
            i = 10;
        }
        Iterator<Map.Entry<NetQoeSocket, SocketPhaseSnap>> existingUdpSocketPhaseSnapIt = this.mDevNetQoeInfo.mExistingUdpSocket.entrySet().iterator();
        while (existingUdpSocketPhaseSnapIt.hasNext()) {
            Map.Entry<NetQoeSocket, SocketPhaseSnap> existingUdpSocketPhaseSnapEntry = existingUdpSocketPhaseSnapIt.next();
            NetQoeSocket existingUdpSocket = existingUdpSocketPhaseSnapEntry.getKey();
            if (!allSocketSnap.containsKey(existingUdpSocket)) {
                if (LOG_SOCKET_DETAIL) {
                    logd(str + existingUdpSocket + " Transaction Inactive");
                }
                existingUdpSocketPhaseSnapIt.remove();
                tcpSocketRTTHistoryIt = tcpSocketRTTHistoryIt2;
                connectedTcpSocketPhaseSnapIt = connectedTcpSocketPhaseSnapIt2;
                str2 = str;
            } else {
                NetQoeRecord existingUdpSocketCurPhaseRecord = allSocketSnap.remove(existingUdpSocket);
                SocketPhaseSnap existingUdpSocketPhaseSnap = existingUdpSocketPhaseSnapEntry.getValue();
                existingUdpSocketPhaseSnap.mPhaseQoeRecord = existingUdpSocketCurPhaseRecord;
                existingUdpSocketPhaseSnap.mPhasePackOut = Math.max(0, existingUdpSocketCurPhaseRecord.getPackOut());
                str2 = str;
                tcpSocketRTTHistoryIt = tcpSocketRTTHistoryIt2;
                connectedTcpSocketPhaseSnapIt = connectedTcpSocketPhaseSnapIt2;
                existingUdpSocketPhaseSnap.mPhaseByteOut = Math.max(0L, existingUdpSocketCurPhaseRecord.getByteOut());
                existingUdpSocketPhaseSnap.mPhasePackIn = Math.max(0, existingUdpSocketCurPhaseRecord.getPackIn());
                existingUdpSocketPhaseSnap.mPhaseByteIn = Math.max(0L, existingUdpSocketCurPhaseRecord.getByteIn());
                if (LOG_SOCKET_DETAIL) {
                    logd(str2 + existingUdpSocket + " Transaction Continue = " + existingUdpSocketPhaseSnap);
                }
            }
            str = str2;
            tcpSocketRTTHistoryIt2 = tcpSocketRTTHistoryIt;
            connectedTcpSocketPhaseSnapIt2 = connectedTcpSocketPhaseSnapIt;
        }
        String str4 = str;
        for (NetQoeSocket socket : allSocketSnap.keySet()) {
            if (6 == socket.getProtocol()) {
                NetQoeRecord connectedTcpSocketPhaseRecord2 = allSocketSnap.get(socket);
                SocketPhaseSnap connectedTcpSocketPhaseSnap2 = new SocketPhaseSnap();
                connectedTcpSocketPhaseSnap2.mPhaseNetQoeScore = -1.0d;
                if (this.mDevNetQoeInfo.mTcpSocketRTTHistory.containsKey(socket)) {
                    connectedTcpSocketRttHistory = this.mDevNetQoeInfo.mTcpSocketRTTHistory.get(socket);
                } else {
                    connectedTcpSocketRttHistory = new LinkedList<>();
                    this.mDevNetQoeInfo.mTcpSocketRTTHistory.put(socket, connectedTcpSocketRttHistory);
                }
                if (connectedTcpSocketPhaseRecord2.getCurRtt() > 0) {
                    if (connectedTcpSocketPhaseRecord2.getSmtRtt() > 0) {
                        medRTT = connectedTcpSocketPhaseRecord2.getSmtRtt();
                    } else {
                        medRTT = connectedTcpSocketPhaseRecord2.getMedRTT() > 0 ? connectedTcpSocketPhaseRecord2.getMedRTT() : connectedTcpSocketPhaseRecord2.getCurRtt();
                    }
                    curPhaseSnapRtt = medRTT;
                    connectedTcpSocketPhaseSnap2.mPhaseQoeRTT = curPhaseSnapRtt;
                } else {
                    curPhaseSnapRtt = 0;
                    int lastValidRtt2 = 0;
                    if (connectedTcpSocketRttHistory != null && !connectedTcpSocketRttHistory.isEmpty()) {
                        int i3 = connectedTcpSocketRttHistory.size() - 1;
                        while (true) {
                            if (i3 < 0) {
                                break;
                            }
                            if (connectedTcpSocketRttHistory.get(i3).intValue() > 0) {
                                lastValidRtt2 = connectedTcpSocketRttHistory.get(i3).intValue();
                                break;
                            }
                            i3--;
                        }
                    }
                    connectedTcpSocketPhaseSnap2.mPhaseQoeRTT = lastValidRtt2;
                }
                connectedTcpSocketRttHistory.offer(Integer.valueOf(curPhaseSnapRtt));
                while (connectedTcpSocketRttHistory.size() > 10) {
                    connectedTcpSocketRttHistory.poll();
                }
                connectedTcpSocketPhaseSnap2.mPhaseQoeRecord = connectedTcpSocketPhaseRecord2;
                connectedTcpSocketPhaseSnap2.mPhaseQoeEvent = connectedTcpSocketPhaseRecord2.getQoeEvent();
                connectedTcpSocketPhaseSnap2.mPhaseSndWnd = connectedTcpSocketPhaseRecord2.getSndWnd();
                connectedTcpSocketPhaseSnap2.mPhaseRcvWnd = connectedTcpSocketPhaseRecord2.getRcvWnd();
                connectedTcpSocketPhaseSnap2.mPhasePackOut = Math.max(0, connectedTcpSocketPhaseRecord2.getPackOut());
                connectedTcpSocketPhaseSnap2.mPhaseByteOut = Math.max(0L, connectedTcpSocketPhaseRecord2.getByteOut());
                connectedTcpSocketPhaseSnap2.mPhasePackRtx = Math.max(0, connectedTcpSocketPhaseRecord2.getPackRtx());
                connectedTcpSocketPhaseSnap2.mPhaseByteRtx = Math.max(0L, connectedTcpSocketPhaseRecord2.getByteRtx());
                connectedTcpSocketPhaseSnap2.mPhasePackIn = Math.max(0, connectedTcpSocketPhaseRecord2.getPackIn());
                connectedTcpSocketPhaseSnap2.mPhaseByteIn = Math.max(0L, connectedTcpSocketPhaseRecord2.getByteIn());
                connectedTcpSocketPhaseSnap2.mPhaseDupAck = Math.max(0, connectedTcpSocketPhaseRecord2.getDupAck());
                connectedTcpSocketPhaseSnap2.mPhasePackOoo = Math.max(0, connectedTcpSocketPhaseRecord2.getOooSeg());
                connectedTcpSocketPhaseSnap2.updateSocketPhaseScore();
                this.mDevNetQoeInfo.mConnectedTcpSocket.put(socket, connectedTcpSocketPhaseSnap2);
                NetQoeInetAddr socketAddr2 = socket.getDstAddrInfo();
                if (connectedTcpSocketPhaseSnap2.mPhasePackOut <= 0 && connectedTcpSocketPhaseSnap2.mPhasePackIn <= 0) {
                    if (!this.mEverConnectedAddrs.containsKey(socketAddr2) && this.mPermanentFailAddrs.containsKey(socketAddr2) && this.mPermanentFailAddrs.get(socketAddr2).size() >= 3) {
                        if (LOG_SOCKET_DETAIL) {
                            logd(str4 + socket + " HandShake FailPermanent");
                        }
                        this.mDevNetQoeInfo.mConnectedTcpSocket.remove(socket);
                        this.mDevNetQoeInfo.mTcpSocketRTTHistory.remove(socket);
                    } else if (LOG_SOCKET_DETAIL) {
                        logd(str4 + socket + " HandShake ContinueRetry = " + connectedTcpSocketPhaseSnap2);
                    }
                } else {
                    if (LOG_SOCKET_DETAIL) {
                        logd(str4 + socket + " Transaction Active = " + connectedTcpSocketPhaseSnap2);
                    }
                    if (this.mPermanentFailAddrs.containsKey(socketAddr2)) {
                        this.mEverConnectedAddrs.put(socketAddr2, Long.valueOf(System.currentTimeMillis()));
                    }
                }
            } else if (17 == socket.getProtocol()) {
                NetQoeRecord existingUdpSocketCurPhaseRecord2 = allSocketSnap.get(socket);
                SocketPhaseSnap existingUdpSocketPhaseSnap2 = new SocketPhaseSnap();
                existingUdpSocketPhaseSnap2.mPhaseQoeRecord = existingUdpSocketCurPhaseRecord2;
                existingUdpSocketPhaseSnap2.mPhasePackOut = Math.max(0, existingUdpSocketCurPhaseRecord2.getPackOut());
                String str5 = str4;
                existingUdpSocketPhaseSnap2.mPhaseByteOut = Math.max(0L, existingUdpSocketCurPhaseRecord2.getByteOut());
                existingUdpSocketPhaseSnap2.mPhasePackIn = Math.max(0, existingUdpSocketCurPhaseRecord2.getPackIn());
                existingUdpSocketPhaseSnap2.mPhaseByteIn = Math.max(0L, existingUdpSocketCurPhaseRecord2.getByteIn());
                this.mDevNetQoeInfo.mExistingUdpSocket.put(socket, existingUdpSocketPhaseSnap2);
                if (LOG_SOCKET_DETAIL) {
                    str4 = str5;
                    logd(str4 + socket + " Transaction Active = " + existingUdpSocketPhaseSnap2);
                } else {
                    str4 = str5;
                }
            }
        }
        sendUniqueMessage(obtainMessage(2), 0L);
    }

    static /* synthetic */ boolean lambda$handleNetQoeSocketSnapShotMsg$6(Integer phaseSnapRtt) {
        return phaseSnapRtt.intValue() <= 0;
    }

    private void handleNetQoeSocketExceptionMsg(NetQoeReportMsg qoeReportMsg) {
        LinkedList<Long> permanentFailAddrInfo;
        Map<NetQoeSocket, NetQoeRecord> exceptionSocketSnapShot = qoeReportMsg.getNetQoeRecords();
        for (NetQoeSocket exceptionSocket : exceptionSocketSnapShot.keySet()) {
            NetQoeRecord exceptionSocketPhaseRecord = exceptionSocketSnapShot.get(exceptionSocket);
            if ((exceptionSocketPhaseRecord.getQoeEvent() & 2) != 0) {
                long curTime = System.currentTimeMillis();
                Iterator<Map.Entry<NetQoeInetAddr, Long>> everConnectedAddrsIt = this.mEverConnectedAddrs.entrySet().iterator();
                while (everConnectedAddrsIt.hasNext()) {
                    Map.Entry<NetQoeInetAddr, Long> everConnectedAddrEntry = everConnectedAddrsIt.next();
                    Long lastConnectedTime = everConnectedAddrEntry.getValue();
                    if (curTime - lastConnectedTime.longValue() > StoreUtils.MILLIS_PER_HOUR) {
                        everConnectedAddrsIt.remove();
                    }
                }
                Iterator<Map.Entry<NetQoeInetAddr, LinkedList<Long>>> permanentFailAddrsIt = this.mPermanentFailAddrs.entrySet().iterator();
                while (permanentFailAddrsIt.hasNext()) {
                    Map.Entry<NetQoeInetAddr, LinkedList<Long>> permanentFailAddrEntry = permanentFailAddrsIt.next();
                    LinkedList<Long> permanentFailAddrInfo2 = permanentFailAddrEntry.getValue();
                    while (!permanentFailAddrInfo2.isEmpty() && StoreUtils.MILLIS_PER_HOUR <= curTime - permanentFailAddrInfo2.getFirst().longValue()) {
                        permanentFailAddrInfo2.poll();
                    }
                    if (permanentFailAddrInfo2.isEmpty()) {
                        permanentFailAddrsIt.remove();
                    }
                }
                NetQoeInetAddr shakeFailedAddr = exceptionSocket.getDstAddrInfo();
                if (this.mPermanentFailAddrs.containsKey(shakeFailedAddr)) {
                    permanentFailAddrInfo = this.mPermanentFailAddrs.get(shakeFailedAddr);
                } else {
                    permanentFailAddrInfo = new LinkedList<>();
                    this.mPermanentFailAddrs.put(shakeFailedAddr, permanentFailAddrInfo);
                }
                permanentFailAddrInfo.offer(Long.valueOf(curTime));
            }
        }
    }

    private void updateCollectionNetQoeScore() {
        int i;
        this.mUidNetQoeInfo.forEach(new BiConsumer() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$$ExternalSyntheticLambda0
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                VivoNetQoeServer.lambda$updateCollectionNetQoeScore$7((Integer) obj, (VivoNetQoeServer.CollectionInfo) obj2);
            }
        });
        this.mNidNetQoeInfo.forEach(new BiConsumer() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$$ExternalSyntheticLambda1
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                VivoNetQoeServer.lambda$updateCollectionNetQoeScore$8((Integer) obj, (VivoNetQoeServer.CollectionInfo) obj2);
            }
        });
        this.mDevNetQoeInfo.mExistingUdpSocket.forEach(new BiConsumer() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$$ExternalSyntheticLambda2
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                this.f$0.lambda$updateCollectionNetQoeScore$9((NetQoeSocket) obj, (VivoNetQoeServer.SocketPhaseSnap) obj2);
            }
        });
        this.mDevNetQoeInfo.mConnectedTcpSocket.forEach(new BiConsumer() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$$ExternalSyntheticLambda3
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                this.f$0.lambda$updateCollectionNetQoeScore$10((NetQoeSocket) obj, (VivoNetQoeServer.SocketPhaseSnap) obj2);
            }
        });
        this.mDevNetQoeInfo.mDisconnectingUdpSocket.forEach(new BiConsumer() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$$ExternalSyntheticLambda4
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                this.f$0.lambda$updateCollectionNetQoeScore$11((NetQoeSocket) obj, (VivoNetQoeServer.SocketPhaseSnap) obj2);
            }
        });
        this.mDevNetQoeInfo.mDisconnectingTcpSocket.forEach(new BiConsumer() { // from class: com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer$$ExternalSyntheticLambda5
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                this.f$0.lambda$updateCollectionNetQoeScore$12((NetQoeSocket) obj, (VivoNetQoeServer.SocketPhaseSnap) obj2);
            }
        });
        StringBuilder uidLogBuidler = new StringBuilder();
        uidLogBuidler.append("UidScore = {");
        Iterator<Map.Entry<Integer, CollectionInfo>> uidNetQoeIt = this.mUidNetQoeInfo.entrySet().iterator();
        while (true) {
            i = -1;
            if (!uidNetQoeIt.hasNext()) {
                break;
            }
            Map.Entry<Integer, CollectionInfo> uidNetQoeEntry = uidNetQoeIt.next();
            CollectionInfo uidCollectionInfo = uidNetQoeEntry.getValue();
            if (uidCollectionInfo.mConnectedTcpSocket.isEmpty() && uidCollectionInfo.mDisconnectingTcpSocket.isEmpty() && uidCollectionInfo.mExistingUdpSocket.isEmpty() && uidCollectionInfo.mDisconnectingUdpSocket.isEmpty()) {
                uidNetQoeIt.remove();
            } else {
                int uid = uidNetQoeEntry.getKey().intValue();
                uidCollectionInfo.updateCollectionNetQoeScore();
                if (uidCollectionInfo.mCollectionNetQoeScore.mScore > -1) {
                    uidLogBuidler.append("[").append(uid).append("=").append("(").append(getVneNetQoeScoreString(uidCollectionInfo.mCollectionNetQoeScore)).append(")]");
                    if (this.mUidNetQoeNotifier.containsKey(Integer.valueOf(uid))) {
                        this.mUidNetQoeNotifier.get(Integer.valueOf(uid)).onCollectionNetQoeScoreUpdated(uidCollectionInfo.getCollectionNetQoeScore());
                    }
                }
            }
        }
        uidLogBuidler.append("}");
        logd("updateCollectionNetQoeScore: " + uidLogBuidler.toString());
        StringBuilder nidLogBuidler = new StringBuilder();
        nidLogBuidler.append("NidScore = {");
        Iterator<Map.Entry<Integer, CollectionInfo>> nidNetQoeIt = this.mNidNetQoeInfo.entrySet().iterator();
        while (nidNetQoeIt.hasNext()) {
            Map.Entry<Integer, CollectionInfo> nidNetQoeEntry = nidNetQoeIt.next();
            CollectionInfo nidCollectionInfo = nidNetQoeEntry.getValue();
            if (nidCollectionInfo.mConnectedTcpSocket.isEmpty() && nidCollectionInfo.mDisconnectingTcpSocket.isEmpty() && nidCollectionInfo.mExistingUdpSocket.isEmpty() && nidCollectionInfo.mDisconnectingUdpSocket.isEmpty()) {
                nidNetQoeIt.remove();
            } else {
                int nid = nidNetQoeEntry.getKey().intValue();
                nidCollectionInfo.updateCollectionNetQoeScore();
                if (nidCollectionInfo.mCollectionNetQoeScore.mScore > i) {
                    nidLogBuidler.append("[").append(nid).append("=").append("(").append(getVneNetQoeScoreString(nidCollectionInfo.mCollectionNetQoeScore)).append(")]");
                    if (this.mNidNetQoeNotifier.containsKey(Integer.valueOf(nid))) {
                        this.mNidNetQoeNotifier.get(Integer.valueOf(nid)).onCollectionNetQoeScoreUpdated(nidCollectionInfo.getCollectionNetQoeScore());
                    }
                }
            }
            i = -1;
        }
        nidLogBuidler.append("}");
        logd("updateCollectionNetQoeScore: " + nidLogBuidler.toString());
        StringBuilder devLogBuidler = new StringBuilder();
        devLogBuidler.append("DevScore = {");
        if (!this.mDevNetQoeInfo.mConnectedTcpSocket.isEmpty() || !this.mDevNetQoeInfo.mDisconnectingTcpSocket.isEmpty() || !this.mDevNetQoeInfo.mExistingUdpSocket.isEmpty() || !this.mDevNetQoeInfo.mDisconnectingUdpSocket.isEmpty()) {
            this.mDevNetQoeInfo.updateCollectionNetQoeScore();
            if (this.mDevNetQoeInfo.mCollectionNetQoeScore.mScore > -1) {
                devLogBuidler.append("[(").append(getVneNetQoeScoreString(this.mDevNetQoeInfo.mCollectionNetQoeScore)).append(")]");
                this.mDevNetQoeNotifier.onCollectionNetQoeScoreUpdated(this.mDevNetQoeInfo.getCollectionNetQoeScore());
            }
        }
        devLogBuidler.append("}");
        logd("updateCollectionNetQoeScore: " + devLogBuidler.toString());
        this.mDevNetQoeInfo.mDisconnectingUdpSocket.clear();
        this.mDevNetQoeInfo.mDisconnectingTcpSocket.clear();
    }

    static /* synthetic */ void lambda$updateCollectionNetQoeScore$7(Integer uid, CollectionInfo uidCollectionInfo) {
        uidCollectionInfo.mExistingUdpSocket.clear();
        uidCollectionInfo.mConnectedTcpSocket.clear();
        uidCollectionInfo.mDisconnectingUdpSocket.clear();
        uidCollectionInfo.mDisconnectingTcpSocket.clear();
    }

    static /* synthetic */ void lambda$updateCollectionNetQoeScore$8(Integer nid, CollectionInfo nidCollectionInfo) {
        nidCollectionInfo.mExistingUdpSocket.clear();
        nidCollectionInfo.mConnectedTcpSocket.clear();
        nidCollectionInfo.mDisconnectingUdpSocket.clear();
        nidCollectionInfo.mDisconnectingTcpSocket.clear();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateCollectionNetQoeScore$9(NetQoeSocket socket, SocketPhaseSnap SocketPhaseSnap2) {
        CollectionInfo uidCollectionInfo;
        CollectionInfo nidCollectionInfo;
        if (this.mUidNetQoeInfo.containsKey(Integer.valueOf(socket.getUid()))) {
            uidCollectionInfo = this.mUidNetQoeInfo.get(Integer.valueOf(socket.getUid()));
        } else {
            uidCollectionInfo = new CollectionInfo();
            this.mUidNetQoeInfo.put(Integer.valueOf(socket.getUid()), uidCollectionInfo);
        }
        uidCollectionInfo.mExistingUdpSocket.put(socket, SocketPhaseSnap2);
        if (this.mNidNetQoeInfo.containsKey(Integer.valueOf(socket.getNid()))) {
            nidCollectionInfo = this.mNidNetQoeInfo.get(Integer.valueOf(socket.getNid()));
        } else {
            nidCollectionInfo = new CollectionInfo();
            this.mNidNetQoeInfo.put(Integer.valueOf(socket.getNid()), nidCollectionInfo);
        }
        nidCollectionInfo.mExistingUdpSocket.put(socket, SocketPhaseSnap2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateCollectionNetQoeScore$10(NetQoeSocket socket, SocketPhaseSnap SocketPhaseSnap2) {
        CollectionInfo uidCollectionInfo;
        CollectionInfo nidCollectionInfo;
        if (this.mUidNetQoeInfo.containsKey(Integer.valueOf(socket.getUid()))) {
            uidCollectionInfo = this.mUidNetQoeInfo.get(Integer.valueOf(socket.getUid()));
        } else {
            uidCollectionInfo = new CollectionInfo();
            this.mUidNetQoeInfo.put(Integer.valueOf(socket.getUid()), uidCollectionInfo);
        }
        uidCollectionInfo.mConnectedTcpSocket.put(socket, SocketPhaseSnap2);
        if (this.mNidNetQoeInfo.containsKey(Integer.valueOf(socket.getNid()))) {
            nidCollectionInfo = this.mNidNetQoeInfo.get(Integer.valueOf(socket.getNid()));
        } else {
            nidCollectionInfo = new CollectionInfo();
            this.mNidNetQoeInfo.put(Integer.valueOf(socket.getNid()), nidCollectionInfo);
        }
        nidCollectionInfo.mConnectedTcpSocket.put(socket, SocketPhaseSnap2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateCollectionNetQoeScore$11(NetQoeSocket socket, SocketPhaseSnap SocketPhaseSnap2) {
        CollectionInfo uidCollectionInfo;
        CollectionInfo nidCollectionInfo;
        if (this.mUidNetQoeInfo.containsKey(Integer.valueOf(socket.getUid()))) {
            uidCollectionInfo = this.mUidNetQoeInfo.get(Integer.valueOf(socket.getUid()));
        } else {
            uidCollectionInfo = new CollectionInfo();
            this.mUidNetQoeInfo.put(Integer.valueOf(socket.getUid()), uidCollectionInfo);
        }
        uidCollectionInfo.mDisconnectingUdpSocket.put(socket, SocketPhaseSnap2);
        if (this.mNidNetQoeInfo.containsKey(Integer.valueOf(socket.getNid()))) {
            nidCollectionInfo = this.mNidNetQoeInfo.get(Integer.valueOf(socket.getNid()));
        } else {
            nidCollectionInfo = new CollectionInfo();
            this.mNidNetQoeInfo.put(Integer.valueOf(socket.getNid()), nidCollectionInfo);
        }
        nidCollectionInfo.mDisconnectingUdpSocket.put(socket, SocketPhaseSnap2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateCollectionNetQoeScore$12(NetQoeSocket socket, SocketPhaseSnap SocketPhaseSnap2) {
        CollectionInfo uidCollectionInfo;
        CollectionInfo nidCollectionInfo;
        if (this.mUidNetQoeInfo.containsKey(Integer.valueOf(socket.getUid()))) {
            uidCollectionInfo = this.mUidNetQoeInfo.get(Integer.valueOf(socket.getUid()));
        } else {
            uidCollectionInfo = new CollectionInfo();
            this.mUidNetQoeInfo.put(Integer.valueOf(socket.getUid()), uidCollectionInfo);
        }
        uidCollectionInfo.mDisconnectingTcpSocket.put(socket, SocketPhaseSnap2);
        if (this.mNidNetQoeInfo.containsKey(Integer.valueOf(socket.getNid()))) {
            nidCollectionInfo = this.mNidNetQoeInfo.get(Integer.valueOf(socket.getNid()));
        } else {
            nidCollectionInfo = new CollectionInfo();
            this.mNidNetQoeInfo.put(Integer.valueOf(socket.getNid()), nidCollectionInfo);
        }
        nidCollectionInfo.mDisconnectingTcpSocket.put(socket, SocketPhaseSnap2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendUniqueMessage(Message message, long delay) {
        if (hasMessages(message.what)) {
            removeMessages(message.what);
        }
        if (delay > 0) {
            sendMessageDelayed(message, delay);
        } else {
            sendMessage(message);
        }
    }

    public static String getVneNetQoeScoreString(VivoNetEvolveConstants.VneNetQoeScore netQosScore) {
        StringBuilder strBuilder = new StringBuilder();
        strBuilder.append(netQosScore.mScore).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(netQosScore.mRTT).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(netQosScore.mEvent).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(String.format("%.2f", Float.valueOf(netQosScore.mTxSpeed))).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(String.format("%.2f", Float.valueOf(netQosScore.mRxSpeed))).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(String.format("%.2f", Float.valueOf(netQosScore.mRtxRate))).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(String.format("%.2f", Float.valueOf(netQosScore.mOooRate)));
        return strBuilder.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void logd(String s) {
        VSlog.d(TAG, s);
    }
}
