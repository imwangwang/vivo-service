package com.android.server.net;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import com.android.internal.notification.SystemNotificationChannels;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.net.watchlist.vivonetfuse.VivoNetworkFuseTracker;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.net.VivoNetworkAssistanceService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vgc.AbsVivoVgcManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetworkPolicyManagerServiceImpl implements IVivoNetworkPolicyManagerService {
    private static final String DATA_SAVE_WHITE_LIST_EXCEPT_SYSTEM_APP = "framework_data_save_white_list_except_system_app";
    private static final int MSG_REGISTER_NETWORK_SPEED_MONITOR = 101;
    private static final int MSG_UPDATE_DATA_SAVE_WHITE_LIST = 100;
    private static final int MSG_UPDATE_NETTRAFFIC_DOWNLOAD_STATUS = 102;
    private static final int NETWORK_MOBILE = 1;
    private static final int NETWORK_WIFI = 2;
    static final String TAG = "VivoNpmsImpl";
    private static final int UPDATE_DATA_SAVE_WHITE_LIST_DELAY_TIME = 5000;
    private Context mContext;
    private List<String> mDataSaveWhiteList;
    private DefaultNetworkCallback mDefaultNetworkCallback;
    private Handler mHandler;
    private NetworkPolicyManagerService mNpms;
    private PackageManager mPM;
    private ContentResolver mResolver;
    private VivoNetworkFuseTracker mVNFT;
    private VivoAppDevStatsController mVivoAppDevStatsController;
    private VivoNetEvolve mVivoNetEvolve;
    private VivoNetworkAssistanceService mVivoNetworkAssistanceService;
    private AbsVivoVgcManager vivoVgcManager;
    private int mCurrentTransport = -1;
    private VivoNetEvolveConstants.NetTrafficListener mNetTrafficListener = new VivoNetEvolveConstants.NetTrafficListener() { // from class: com.android.server.net.VivoNetworkPolicyManagerServiceImpl.1
        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetTrafficListener
        public void onAllUidGlobalNetspeedUpdated(Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> newAllUidGlobalNetspeed) {
            if (VivoNetworkPolicyManagerServiceImpl.this.mHandler != null) {
                VivoNetworkPolicyManagerServiceImpl.this.mHandler.sendMessage(VivoNetworkPolicyManagerServiceImpl.this.mHandler.obtainMessage(102, newAllUidGlobalNetspeed));
            }
        }
    };
    private int mVneInitedCheckTime = 0;
    private Set<Integer> mDownLoadUids = new HashSet();
    private BroadcastReceiver isecureReceiver = new BroadcastReceiver() { // from class: com.android.server.net.VivoNetworkPolicyManagerServiceImpl.2
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VSlog.d(VivoNetworkPolicyManagerServiceImpl.TAG, "Receive the delete broadcast");
            boolean replacing = intent.getBooleanExtra("android.intent.extra.REPLACING", false);
            if (replacing) {
                return;
            }
            String pkg = VivoNetworkPolicyManagerServiceImpl.this.getPackageName(intent);
            if ("com.iqoo.secure".equals(pkg)) {
                VSlog.d(VivoNetworkPolicyManagerServiceImpl.TAG, "Found the com.iqoo.secure");
                VivoNetworkPolicyManagerServiceImpl.this.mNpms.setRestrictBackground(false);
                List<Integer> list = new ArrayList<>();
                VivoNetworkPolicyManagerServiceImpl.this.mVivoNetworkAssistanceService.setMobileUidFirewall(list);
                VivoNetworkPolicyManagerServiceImpl.this.mVivoNetworkAssistanceService.setWifiUidFirewall(list);
                Settings.System.putString(VivoNetworkPolicyManagerServiceImpl.this.mResolver, "firewall_reject_3g_uids", "");
                Settings.System.putString(VivoNetworkPolicyManagerServiceImpl.this.mResolver, "firewall_reject_wifi_uids", "");
            }
        }
    };

    public VivoNetworkPolicyManagerServiceImpl(NetworkPolicyManagerService npms, Context c) {
        this.vivoVgcManager = null;
        this.mVNFT = null;
        this.mResolver = null;
        this.mVivoAppDevStatsController = null;
        this.mVivoNetEvolve = null;
        if (npms == null) {
            VSlog.i(TAG, "container is " + npms);
        }
        this.mNpms = npms;
        this.mContext = c;
        if (VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
            this.vivoVgcManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoVgcManager();
        }
        if (SystemProperties.getBoolean("persist.vivo.network.fuse", false)) {
            HandlerThread networkFuseThread = new HandlerThread("networkFuseThread");
            networkFuseThread.start();
            this.mVNFT = VivoNetworkFuseTracker.make(networkFuseThread.getLooper(), this.mContext);
        }
        this.mVivoNetworkAssistanceService = VivoNetworkAssistanceService.getInstance(this.mContext);
        HandlerThread vivonpmsThread = new HandlerThread("vivonpmsThread");
        vivonpmsThread.start();
        this.mHandler = new VIVONPMSHandler(vivonpmsThread.getLooper());
        this.mPM = this.mContext.getPackageManager();
        this.mResolver = c.getContentResolver();
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.PACKAGE_REMOVED");
        intentFilter.addDataScheme("package");
        this.mContext.registerReceiver(this.isecureReceiver, intentFilter, null, npms.mHandler, 2);
        this.mVivoAppDevStatsController = new VivoAppDevStatsController(vivonpmsThread.getLooper(), this.mContext);
        this.mVivoNetEvolve = VivoNetEvolve.getInstance();
        this.mHandler.sendEmptyMessage(101);
    }

    public void showOrCancelNotify(boolean restrictBackground) {
        VSlog.d(TAG, "showOrCancelNotify,restrictBackground = " + restrictBackground);
        if ("vos".equalsIgnoreCase(FtBuild.getOsName())) {
            return;
        }
        this.mContext.getPackageName();
        try {
            if (restrictBackground) {
                String notificationTitle = this.mContext.getString(51249763);
                String notificationText = this.mContext.getString(51249765);
                Bundle bundle = new Bundle();
                bundle.putInt("vivo.summaryIconRes", 50464181);
                Notification.Builder builder1 = new Notification.Builder(this.mContext, SystemNotificationChannels.NETWORK_STATUS);
                Notification group = builder1.setSmallIcon(50464077).setContentTitle(notificationTitle).setGroup("restrict_data_mode").setOngoing(true).setExtras(bundle).setGroupSummary(true).build();
                Intent intent = new Intent("vivo.intent.action.RESTRICTEDDATAACCESS");
                PendingIntent pendingIntent = PendingIntent.getActivityAsUser(this.mContext, 0, intent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ, null, UserHandle.CURRENT);
                Notification.Builder builder2 = new Notification.Builder(this.mContext, SystemNotificationChannels.NETWORK_STATUS);
                Notification notification = builder2.setSmallIcon(50464077).setContentTitle(notificationTitle).setContentText(notificationText).setContentIntent(pendingIntent).setOngoing(true).setExtras(bundle).setGroup("restrict_data_mode").build();
                ((NotificationManager) this.mContext.getSystemService(NotificationManager.class)).notifyAsUser(null, 10211, group, UserHandle.ALL);
                ((NotificationManager) this.mContext.getSystemService(NotificationManager.class)).notifyAsUser(null, 10210, notification, UserHandle.ALL);
            } else {
                ((NotificationManager) this.mContext.getSystemService(NotificationManager.class)).cancelAsUser(null, 10210, UserHandle.ALL);
                ((NotificationManager) this.mContext.getSystemService(NotificationManager.class)).cancelAsUser(null, 10211, UserHandle.ALL);
            }
        } catch (RuntimeException e) {
            VSlog.d(TAG, "showOrCancelNotify,e = " + e);
        }
    }

    public boolean isAllowUnPrivilegedAppAddAsDefault() {
        boolean allowed = false;
        if (this.vivoVgcManager != null && this.vivoVgcManager.isVgcActivated()) {
            allowed = this.vivoVgcManager.getBool("datausage_unprivileged_add_to_default", false);
        }
        VSlog.d(TAG, "isAllowUnPrivilegedAppAddAsDefault = " + allowed);
        return allowed;
    }

    public void onUidForgroundStateChange(int i, boolean z) {
        if (this.mVNFT != null) {
            Message messageObtainMessage = this.mVNFT.obtainMessage(4001);
            messageObtainMessage.arg1 = i;
            messageObtainMessage.arg2 = z ? 1 : 0;
            messageObtainMessage.sendToTarget();
        }
    }

    private class DefaultNetworkCallback extends ConnectivityManager.NetworkCallback {
        private DefaultNetworkCallback() {
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
            VSlog.d(VivoNetworkPolicyManagerServiceImpl.TAG, "onCapabilitiesChanged networkCapabilities " + networkCapabilities);
            if (networkCapabilities.hasTransport(1) && VivoNetworkPolicyManagerServiceImpl.this.mCurrentTransport != 1) {
                VivoNetworkPolicyManagerServiceImpl.this.mVivoNetworkAssistanceService.enableVpnFirewall(2, true);
                VivoNetworkPolicyManagerServiceImpl.this.mCurrentTransport = 1;
            } else if (networkCapabilities.hasTransport(0) && VivoNetworkPolicyManagerServiceImpl.this.mCurrentTransport != 0) {
                VivoNetworkPolicyManagerServiceImpl.this.mVivoNetworkAssistanceService.enableVpnFirewall(1, true);
                VivoNetworkPolicyManagerServiceImpl.this.mCurrentTransport = 0;
            }
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onLost(Network network) {
            VivoNetworkPolicyManagerServiceImpl.this.mVivoNetworkAssistanceService.enableVpnFirewall(0, false);
            VivoNetworkPolicyManagerServiceImpl.this.mCurrentTransport = -1;
        }
    }

    public void registerDefaultNetworkCallback(ConnectivityManager cm) throws ClassNotFoundException {
        if (this.mDefaultNetworkCallback == null) {
            this.mDefaultNetworkCallback = new DefaultNetworkCallback();
            cm.registerDefaultNetworkCallback(this.mDefaultNetworkCallback);
            this.mVivoAppDevStatsController.registerDefaultNetworkCallback(cm);
        }
    }

    private class VIVONPMSHandler extends Handler {
        public VIVONPMSHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 100:
                    int userId = ((Integer) msg.obj).intValue();
                    VivoNetworkPolicyManagerServiceImpl.this.addDefaultDataSaveAllowlistUidsInner(userId);
                    break;
                case 101:
                    if (VivoNetworkPolicyManagerServiceImpl.this.mVivoNetEvolve == null) {
                        VivoNetworkPolicyManagerServiceImpl.this.mVivoNetEvolve = VivoNetEvolve.getInstance();
                    }
                    if (VivoNetworkPolicyManagerServiceImpl.this.mVivoNetEvolve != null) {
                        VivoNetEvolve unused = VivoNetworkPolicyManagerServiceImpl.this.mVivoNetEvolve;
                        if (VivoNetEvolve.isVneInitCompeleted()) {
                            VivoNetEvolve unused2 = VivoNetworkPolicyManagerServiceImpl.this.mVivoNetEvolve;
                            if (VivoNetEvolve.isVneSupportNetTrafficMonitor()) {
                                VivoNetworkPolicyManagerServiceImpl.this.mVivoNetEvolve.registerNetTrafficListener(VivoNetworkPolicyManagerServiceImpl.this.mNetTrafficListener, VivoNetworkPolicyManagerServiceImpl.this.mHandler);
                                VSlog.d(VivoNetworkPolicyManagerServiceImpl.TAG, "start VNE NetTraffic monitor");
                                break;
                            } else {
                                VSlog.d(VivoNetworkPolicyManagerServiceImpl.TAG, "VNE not supported NetTraffic monitor");
                                break;
                            }
                        }
                    }
                    if (VivoNetworkPolicyManagerServiceImpl.this.mVneInitedCheckTime < 5) {
                        VivoNetworkPolicyManagerServiceImpl.this.mVneInitedCheckTime++;
                        VivoNetworkPolicyManagerServiceImpl.this.mHandler.sendEmptyMessageDelayed(101, VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
                        break;
                    }
                    break;
                case 102:
                    VivoNetworkPolicyManagerServiceImpl.this.updateNetTrafficDownloadStatus((Map) msg.obj);
                    break;
            }
        }
    }

    private int getUid(int userId, String pkg) {
        if (TextUtils.isEmpty(pkg)) {
            return -1;
        }
        try {
            ApplicationInfo app = this.mPM.getApplicationInfoAsUser(pkg, 131072, userId);
            int uid = UserHandle.getUid(userId, app.uid);
            return uid;
        } catch (Exception e) {
            VSlog.e(TAG, "No ApplicationInfo for package " + pkg);
            return -1;
        }
    }

    public void addDefaultDataSaveAllowlistUids(int userId) {
        this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(100, Integer.valueOf(userId)), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addDefaultDataSaveAllowlistUidsInner(int userId) {
        try {
            if (this.mDataSaveWhiteList == null && this.vivoVgcManager != null && this.vivoVgcManager.isVgcActivated()) {
                this.mDataSaveWhiteList = this.vivoVgcManager.getStringList(DATA_SAVE_WHITE_LIST_EXCEPT_SYSTEM_APP, (List) null);
            }
            if (this.mDataSaveWhiteList != null && !this.mDataSaveWhiteList.isEmpty()) {
                for (String pkg : this.mDataSaveWhiteList) {
                    int uid = getUid(userId, pkg);
                    int policy = this.mNpms.getUidPolicy(uid);
                    VSlog.d(TAG, "addDefaultDataSaveAllowlistUidsInner for package " + pkg + ", uid " + uid + ", policy " + policy);
                    if (uid != -1 && policy != 4) {
                        this.mNpms.setUidPolicy(uid, 4);
                    }
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "addDefaultDataSaveAllowlistUidsInner exception " + e);
        }
    }

    String getPackageName(Intent intent) {
        Uri uri = intent.getData();
        if (uri == null) {
            return null;
        }
        String pkg = uri.getSchemeSpecificPart();
        return pkg;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:37:0x00a0 A[Catch: all -> 0x00d2, TryCatch #0 {, blocks: (B:5:0x000a, B:7:0x0010, B:8:0x0016, B:10:0x001c, B:13:0x0029, B:16:0x0032, B:18:0x0049, B:20:0x004d, B:21:0x0055, B:23:0x005b, B:26:0x0068, B:29:0x0071, B:31:0x0088, B:33:0x008c, B:35:0x0098, B:38:0x00c5, B:37:0x00a0), top: B:49:0x000a, outer: #1 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void updateNetTrafficDownloadStatus(java.util.Map<java.lang.Integer, java.util.LinkedList<com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.VneNetspeedRecord>> r10) {
        /*
            r9 = this;
            java.util.HashSet r0 = new java.util.HashSet     // Catch: java.lang.Exception -> Ld5
            r0.<init>()     // Catch: java.lang.Exception -> Ld5
            java.util.Set<java.lang.Integer> r1 = r9.mDownLoadUids     // Catch: java.lang.Exception -> Ld5
            monitor-enter(r1)     // Catch: java.lang.Exception -> Ld5
            if (r10 == 0) goto L8c
            boolean r2 = r10.isEmpty()     // Catch: java.lang.Throwable -> Ld2
            if (r2 != 0) goto L8c
            java.util.Set<java.lang.Integer> r2 = r9.mDownLoadUids     // Catch: java.lang.Throwable -> Ld2
            java.util.Iterator r2 = r2.iterator()     // Catch: java.lang.Throwable -> Ld2
        L16:
            boolean r3 = r2.hasNext()     // Catch: java.lang.Throwable -> Ld2
            if (r3 == 0) goto L4d
            java.lang.Object r3 = r2.next()     // Catch: java.lang.Throwable -> Ld2
            java.lang.Integer r3 = (java.lang.Integer) r3     // Catch: java.lang.Throwable -> Ld2
            boolean r4 = r10.containsKey(r3)     // Catch: java.lang.Throwable -> Ld2
            if (r4 != 0) goto L29
            goto L16
        L29:
            java.lang.Object r4 = r10.get(r3)     // Catch: java.lang.Throwable -> Ld2
            java.util.LinkedList r4 = (java.util.LinkedList) r4     // Catch: java.lang.Throwable -> Ld2
            if (r4 != 0) goto L32
            goto L16
        L32:
            java.util.stream.Stream r5 = r4.stream()     // Catch: java.lang.Throwable -> Ld2
            com.android.server.net.VivoNetworkPolicyManagerServiceImpl$$ExternalSyntheticLambda0 r6 = new com.android.server.net.VivoNetworkPolicyManagerServiceImpl$$ExternalSyntheticLambda0     // Catch: java.lang.Throwable -> Ld2
            r6.<init>()     // Catch: java.lang.Throwable -> Ld2
            java.util.stream.Stream r5 = r5.filter(r6)     // Catch: java.lang.Throwable -> Ld2
            long r5 = r5.count()     // Catch: java.lang.Throwable -> Ld2
            r7 = 0
            int r7 = (r5 > r7 ? 1 : (r5 == r7 ? 0 : -1))
            if (r7 <= 0) goto L4c
            r0.add(r3)     // Catch: java.lang.Throwable -> Ld2
        L4c:
            goto L16
        L4d:
            java.util.Set r2 = r10.keySet()     // Catch: java.lang.Throwable -> Ld2
            java.util.Iterator r2 = r2.iterator()     // Catch: java.lang.Throwable -> Ld2
        L55:
            boolean r3 = r2.hasNext()     // Catch: java.lang.Throwable -> Ld2
            if (r3 == 0) goto L8c
            java.lang.Object r3 = r2.next()     // Catch: java.lang.Throwable -> Ld2
            java.lang.Integer r3 = (java.lang.Integer) r3     // Catch: java.lang.Throwable -> Ld2
            boolean r4 = r0.contains(r3)     // Catch: java.lang.Throwable -> Ld2
            if (r4 == 0) goto L68
            goto L55
        L68:
            java.lang.Object r4 = r10.get(r3)     // Catch: java.lang.Throwable -> Ld2
            java.util.LinkedList r4 = (java.util.LinkedList) r4     // Catch: java.lang.Throwable -> Ld2
            if (r4 != 0) goto L71
            goto L55
        L71:
            java.util.stream.Stream r5 = r4.stream()     // Catch: java.lang.Throwable -> Ld2
            com.android.server.net.VivoNetworkPolicyManagerServiceImpl$$ExternalSyntheticLambda1 r6 = new com.android.server.net.VivoNetworkPolicyManagerServiceImpl$$ExternalSyntheticLambda1     // Catch: java.lang.Throwable -> Ld2
            r6.<init>()     // Catch: java.lang.Throwable -> Ld2
            java.util.stream.Stream r5 = r5.filter(r6)     // Catch: java.lang.Throwable -> Ld2
            long r5 = r5.count()     // Catch: java.lang.Throwable -> Ld2
            r7 = 4
            int r7 = (r5 > r7 ? 1 : (r5 == r7 ? 0 : -1))
            if (r7 < 0) goto L8b
            r0.add(r3)     // Catch: java.lang.Throwable -> Ld2
        L8b:
            goto L55
        L8c:
            java.util.Set<java.lang.Integer> r2 = r9.mDownLoadUids     // Catch: java.lang.Throwable -> Ld2
            int r2 = r2.size()     // Catch: java.lang.Throwable -> Ld2
            int r3 = r0.size()     // Catch: java.lang.Throwable -> Ld2
            if (r2 != r3) goto La0
            java.util.Set<java.lang.Integer> r2 = r9.mDownLoadUids     // Catch: java.lang.Throwable -> Ld2
            boolean r2 = r2.containsAll(r0)     // Catch: java.lang.Throwable -> Ld2
            if (r2 != 0) goto Lc5
        La0:
            java.util.Set<java.lang.Integer> r2 = r9.mDownLoadUids     // Catch: java.lang.Throwable -> Ld2
            r2.clear()     // Catch: java.lang.Throwable -> Ld2
            java.util.Set<java.lang.Integer> r2 = r9.mDownLoadUids     // Catch: java.lang.Throwable -> Ld2
            r2.addAll(r0)     // Catch: java.lang.Throwable -> Ld2
            java.lang.String r2 = "VivoNpmsImpl"
            java.lang.StringBuilder r3 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Ld2
            r3.<init>()     // Catch: java.lang.Throwable -> Ld2
            java.lang.String r4 = "new downloading uids = "
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Ld2
            java.util.Set<java.lang.Integer> r4 = r9.mDownLoadUids     // Catch: java.lang.Throwable -> Ld2
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Ld2
            java.lang.String r3 = r3.toString()     // Catch: java.lang.Throwable -> Ld2
            vivo.util.VSlog.d(r2, r3)     // Catch: java.lang.Throwable -> Ld2
        Lc5:
            monitor-exit(r1)     // Catch: java.lang.Throwable -> Ld2
            boolean r1 = r0.isEmpty()     // Catch: java.lang.Exception -> Ld5
            if (r1 != 0) goto Ld1
            com.android.server.net.NetworkPolicyManagerService r1 = r9.mNpms     // Catch: java.lang.Exception -> Ld5
            r1.updateRulesAsDownloadUidChanged(r0)     // Catch: java.lang.Exception -> Ld5
        Ld1:
            goto Lf3
        Ld2:
            r2 = move-exception
            monitor-exit(r1)     // Catch: java.lang.Throwable -> Ld2
            throw r2     // Catch: java.lang.Exception -> Ld5
        Ld5:
            r0 = move-exception
            java.lang.String r1 = "VivoNpmsImpl"
            java.lang.StringBuilder r2 = new java.lang.StringBuilder
            r2.<init>()
            java.lang.String r3 = "updateNetTrafficDownloadStatus failed = "
            java.lang.StringBuilder r2 = r2.append(r3)
            java.lang.String r3 = r0.getMessage()
            java.lang.StringBuilder r2 = r2.append(r3)
            java.lang.String r2 = r2.toString()
            vivo.util.VSlog.d(r1, r2)
        Lf3:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.VivoNetworkPolicyManagerServiceImpl.updateNetTrafficDownloadStatus(java.util.Map):void");
    }

    static /* synthetic */ boolean lambda$updateNetTrafficDownloadStatus$0(VivoNetEvolveConstants.VneNetspeedRecord netspeedRecord) {
        return netspeedRecord.isNetLimted || netspeedRecord.netspeed > 300.0d;
    }

    static /* synthetic */ boolean lambda$updateNetTrafficDownloadStatus$1(VivoNetEvolveConstants.VneNetspeedRecord netspeedRecord) {
        return netspeedRecord.isNetLimted || netspeedRecord.netspeed > 300.0d;
    }

    public void dummy() {
    }
}
