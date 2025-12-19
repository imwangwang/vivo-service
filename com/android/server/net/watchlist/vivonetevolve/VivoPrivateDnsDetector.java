package com.android.server.net.watchlist.vivonetevolve;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.net.ConnectivityDiagnosticsManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.PersistableBundle;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import com.android.server.am.firewall.VivoJumpPromptController;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoPrivateDnsDetector {
    private static final String ACTION_GO_PRIVATE_DNS_SETTINGS = "vivo.action.go.private.dns.settings";
    private static final long EVALUATING_DNS_EXPIRE_TIME = 5000;
    private static final int EVENT_CLEAR_PRIVATE_DNS_STATE = 10002;
    private static final int EVENT_EVALUAT_PRIVATE_DNS = 10001;
    private static final int EVENT_PRIVATE_DNS_SETTINGS_CHANGED = 10000;
    private static final int MAX_DNS_QUERY_FAILED_UID_COUNT = 5;
    private static final int NETWORK_STACK_UID = 1073;
    private static final String NOTIFICATION_CHANNEL_ID_PRIVATE_DNS_ABNORMAL = "private_dns_abnormal";
    private static final String PREFS_FILE = "NetworkDetector.xml";
    private static final int PRIVATE_DNS_ABNORMAL_ID = 1;
    private static final String PRIVATE_DNS_ABNORMAL_TAG = "PrivateDnsAbnormal.Notification";
    private static final String PRIVATE_DNS_DEFAULT_MODE = "private_dns_default_mode";
    private static final String PRIVATE_DNS_KEY = "private_dns";
    private static final String PRIVATE_DNS_MODE = "private_dns_mode";
    private static final int PRIVATE_DNS_MODE_OFF = 1;
    private static final String PRIVATE_DNS_MODE_OFF_STRING = "off";
    private static final int PRIVATE_DNS_MODE_OPPORTUNISTIC = 2;
    private static final String PRIVATE_DNS_MODE_OPPORTUNISTIC_STRING = "opportunistic";
    private static final int PRIVATE_DNS_MODE_PROVIDER_HOSTNAME = 3;
    private static final String PRIVATE_DNS_MODE_PROVIDER_HOSTNAME_STRING = "hostname";
    private static final String PRIVATE_DNS_SPECIFIER = "private_dns_specifier";
    private static final String TAG = "PDD";
    private static final String VDC_EVENT_ID = "F382|10040";
    private static final String VDC_EVENT_PARAMETER_CLICK = "2";
    private static final String VDC_EVENT_PARAMETER_NOTI = "1";
    private static final String VDC_MODULE_NAME = "F382";
    private static final String VDC_NOTIFICATION_TYPE = "4";
    private static final boolean sIsOversea = SystemProperties.getBoolean(ISystemPropKey.VERSION_OVERSEA, false);
    private ConnectivityDiagnosticsManager mCDM;
    private ConnectivityManager mCM;
    private Context mContext;
    private Date mDate;
    private DefaultNetworkCallback mDefaultNetworkCallback;
    private Handler mHandler;
    private Network mNetwork;
    private NetworkDiagnosticsCallback mNetworkDiagnosticsCallback;
    private String mPrivateDnsName;
    private SettingsObserver mSettingsObserver;
    private AtomicBoolean mUsePrivateDns = new AtomicBoolean(false);
    private AtomicBoolean mIsPrivateDnsBroken = new AtomicBoolean(false);
    private AtomicBoolean mIsEvaluatingDnsValidate = new AtomicBoolean(false);
    private AtomicLong mEvaluatingDnsTime = new AtomicLong(0);
    private boolean mIsPrviateDnsValidated = true;
    private int mQueryFailedCount = 0;
    private ArrayList<Integer> mQueryFailedUids = new ArrayList<>();
    private ArrayList<Integer> mQuerySuccessUids = new ArrayList<>();
    private SimpleDateFormat mSimpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    private Executor mExecutor = new Executor() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoPrivateDnsDetector.1
        @Override // java.util.concurrent.Executor
        public void execute(Runnable command) {
            VivoPrivateDnsDetector.this.mHandler.post(command);
        }
    };
    private BroadcastReceiver mBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoPrivateDnsDetector.2
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VivoPrivateDnsDetector.logd("go private dns settings");
            try {
                VivoPrivateDnsDetector.this.cancelAsUser(VivoPrivateDnsDetector.PRIVATE_DNS_ABNORMAL_TAG, 1, UserHandle.ALL);
                Intent activityIntent = new Intent("com.vivo.settings.PRIVATE_DNS_SETTINGS");
                activityIntent.setFlags(268435456);
                VivoPrivateDnsDetector.this.mContext.startActivity(activityIntent);
                VivoPrivateDnsDetector.this.updateEventVDC("2", "1");
            } catch (Exception e) {
            }
        }
    };
    private boolean mIsBoot = true;

    public VivoPrivateDnsDetector(Context context, Looper looper) throws JSONException {
        this.mContext = context;
        this.mHandler = new DetectorHandler(looper);
        this.mCM = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        this.mCDM = (ConnectivityDiagnosticsManager) this.mContext.getSystemService("connectivity_diagnostics");
        handleDnsSettingsChanged();
        this.mSettingsObserver = new SettingsObserver(this.mContext, this.mHandler);
        registerPrivateDnsSettingsCallbacks();
        IntentFilter filter = new IntentFilter(ACTION_GO_PRIVATE_DNS_SETTINGS);
        this.mContext.registerReceiver(this.mBroadcastReceiver, filter, 2);
    }

    private class DetectorHandler extends Handler {
        public DetectorHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws JSONException {
            switch (msg.what) {
                case 10000:
                    VivoPrivateDnsDetector.this.handleDnsSettingsChanged();
                    break;
                case VivoPrivateDnsDetector.EVENT_EVALUAT_PRIVATE_DNS /* 10001 */:
                    VivoPrivateDnsDetector.this.hanldeEvaluatPrivateDns(msg);
                    break;
                case VivoPrivateDnsDetector.EVENT_CLEAR_PRIVATE_DNS_STATE /* 10002 */:
                    VivoPrivateDnsDetector.this.hanldeClearPrivateDnsState();
                    break;
                default:
                    super.handleMessage(msg);
                    break;
            }
        }
    }

    private class SettingsObserver extends ContentObserver {
        private final Context mContext;
        private final Handler mHandler;
        private final HashMap<Uri, Integer> mUriEventMap;

        SettingsObserver(Context context, Handler handler) {
            super(null);
            this.mUriEventMap = new HashMap<>();
            this.mContext = context;
            this.mHandler = handler;
        }

        void observe(Uri uri, int what) {
            this.mUriEventMap.put(uri, Integer.valueOf(what));
            ContentResolver resolver = this.mContext.getContentResolver();
            resolver.registerContentObserver(uri, false, this);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            Integer what = this.mUriEventMap.get(uri);
            if (what != null) {
                this.mHandler.obtainMessage(what.intValue()).sendToTarget();
            }
        }
    }

    private class NetworkDiagnosticsCallback extends ConnectivityDiagnosticsManager.ConnectivityDiagnosticsCallback {
        private NetworkDiagnosticsCallback() {
        }

        @Override // android.net.ConnectivityDiagnosticsManager.ConnectivityDiagnosticsCallback
        public void onConnectivityReportAvailable(ConnectivityDiagnosticsManager.ConnectivityReport report) throws JSONException {
            PersistableBundle data = report.getAdditionalInfo();
            VivoPrivateDnsDetector.logd("report = " + data.toString());
            boolean validate = data.getInt("networkValidationResult") == 1;
            boolean oldPrivateDnsBroken = VivoPrivateDnsDetector.this.mIsPrivateDnsBroken.get();
            if (!validate) {
                if (!VivoPrivateDnsDetector.this.mIsPrivateDnsBroken.get() && VivoPrivateDnsDetector.this.mNetwork != null) {
                    NetworkCapabilities networkCapabilities = VivoPrivateDnsDetector.this.mCM.getNetworkCapabilities(VivoPrivateDnsDetector.this.mNetwork);
                    VivoPrivateDnsDetector.logd("onCapabilitiesChanged networkCapabilities = " + networkCapabilities);
                    VivoPrivateDnsDetector.this.mIsPrivateDnsBroken.set(networkCapabilities.isPrivateDnsBroken());
                    if (VivoPrivateDnsDetector.this.mIsPrivateDnsBroken.get()) {
                        VivoPrivateDnsDetector.this.updateNotification(false);
                        VivoPrivateDnsDetector.logd("Private Dns is broken!");
                    }
                }
            } else {
                VivoPrivateDnsDetector.this.mIsPrivateDnsBroken.set(false);
            }
            if (VivoPrivateDnsDetector.this.mIsPrivateDnsBroken.get() != oldPrivateDnsBroken) {
                VivoPrivateDnsDetector.this.updateEvent(true);
            } else {
                VivoPrivateDnsDetector.this.updateEvent(false);
            }
        }

        @Override // android.net.ConnectivityDiagnosticsManager.ConnectivityDiagnosticsCallback
        public void onDataStallSuspected(ConnectivityDiagnosticsManager.DataStallReport report) {
        }

        @Override // android.net.ConnectivityDiagnosticsManager.ConnectivityDiagnosticsCallback
        public void onNetworkConnectivityReported(Network network, boolean hasConnectivity) {
        }
    }

    private class DefaultNetworkCallback extends ConnectivityManager.NetworkCallback {
        private DefaultNetworkCallback() {
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onAvailable(Network network) {
            VivoPrivateDnsDetector.this.mNetwork = network;
            if (VivoPrivateDnsDetector.this.mNetworkDiagnosticsCallback == null) {
                NetworkRequest request = new NetworkRequest.Builder().build();
                VivoPrivateDnsDetector.this.mNetworkDiagnosticsCallback = new NetworkDiagnosticsCallback();
                VivoPrivateDnsDetector.this.mCDM.registerConnectivityDiagnosticsCallback(request, VivoPrivateDnsDetector.this.mExecutor, VivoPrivateDnsDetector.this.mNetworkDiagnosticsCallback);
            }
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onLost(Network network) {
            VivoPrivateDnsDetector.this.mIsPrivateDnsBroken.set(false);
            VivoPrivateDnsDetector.this.mIsPrviateDnsValidated = true;
            VivoPrivateDnsDetector.this.mNetwork = null;
            if (VivoPrivateDnsDetector.this.mNetworkDiagnosticsCallback != null) {
                VivoPrivateDnsDetector.this.mCDM.unregisterConnectivityDiagnosticsCallback(VivoPrivateDnsDetector.this.mNetworkDiagnosticsCallback);
                VivoPrivateDnsDetector.this.mHandler.sendMessage(VivoPrivateDnsDetector.this.mHandler.obtainMessage(VivoPrivateDnsDetector.EVENT_CLEAR_PRIVATE_DNS_STATE));
            }
        }
    }

    private void registerPrivateDnsSettingsCallbacks() {
        for (Uri uri : getPrivateDnsSettingsUris()) {
            this.mSettingsObserver.observe(uri, 10000);
        }
    }

    private static Uri[] getPrivateDnsSettingsUris() {
        return new Uri[]{Settings.Global.getUriFor(PRIVATE_DNS_DEFAULT_MODE), Settings.Global.getUriFor(PRIVATE_DNS_MODE), Settings.Global.getUriFor(PRIVATE_DNS_SPECIFIER)};
    }

    private int getPrivateDnsMode() {
        ContentResolver cr = this.mContext.getContentResolver();
        String mode = Settings.Global.getString(cr, PRIVATE_DNS_MODE);
        if (TextUtils.isEmpty(mode)) {
            mode = Settings.Global.getString(cr, PRIVATE_DNS_DEFAULT_MODE);
        }
        if (TextUtils.isEmpty(mode)) {
            return 2;
        }
        return getPrivateDnsModeAsInt(mode);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:17:0x0032  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int getPrivateDnsModeAsInt(java.lang.String r4) {
        /*
            r3 = this;
            boolean r0 = android.text.TextUtils.isEmpty(r4)
            r1 = 2
            if (r0 == 0) goto L8
            return r1
        L8:
            int r0 = r4.hashCode()
            r2 = 1
            switch(r0) {
                case -539229175: goto L27;
                case -299803597: goto L1c;
                case 109935: goto L11;
                default: goto L10;
            }
        L10:
            goto L32
        L11:
            java.lang.String r0 = "off"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L10
            r0 = 0
            goto L33
        L1c:
            java.lang.String r0 = "hostname"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L10
            r0 = r2
            goto L33
        L27:
            java.lang.String r0 = "opportunistic"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L10
            r0 = r1
            goto L33
        L32:
            r0 = -1
        L33:
            switch(r0) {
                case 0: goto L3a;
                case 1: goto L38;
                case 2: goto L37;
                default: goto L36;
            }
        L36:
            return r1
        L37:
            return r1
        L38:
            r0 = 3
            return r0
        L3a:
            return r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.VivoPrivateDnsDetector.getPrivateDnsModeAsInt(java.lang.String):int");
    }

    private String getPrivateDnsHostname() {
        return Settings.Global.getString(this.mContext.getContentResolver(), PRIVATE_DNS_SPECIFIER);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleDnsSettingsChanged() throws JSONException {
        logd("dns mode = " + getPrivateDnsMode() + ", private dns = " + getPrivateDnsHostname());
        boolean oldUsePrivateDns = this.mUsePrivateDns.get();
        if (getPrivateDnsMode() == 3 && !TextUtils.isEmpty(getPrivateDnsHostname())) {
            this.mUsePrivateDns.set(true);
        } else {
            this.mUsePrivateDns.set(false);
        }
        String oldPrivateDnsName = this.mPrivateDnsName;
        this.mPrivateDnsName = getPrivateDnsHostname();
        if (this.mUsePrivateDns.get()) {
            if (this.mDefaultNetworkCallback == null) {
                this.mDefaultNetworkCallback = new DefaultNetworkCallback();
                this.mCM.registerSystemDefaultNetworkCallback(this.mDefaultNetworkCallback, this.mHandler);
            }
            if (!TextUtils.equals(oldPrivateDnsName, this.mPrivateDnsName)) {
                this.mHandler.sendMessage(this.mHandler.obtainMessage(EVENT_CLEAR_PRIVATE_DNS_STATE));
                this.mIsPrivateDnsBroken.set(false);
                this.mIsPrviateDnsValidated = true;
                cancelAsUser(PRIVATE_DNS_ABNORMAL_TAG, 1, UserHandle.ALL);
                return;
            }
            return;
        }
        updateEvent(oldUsePrivateDns != this.mUsePrivateDns.get());
        updateNotification(false);
        if (this.mDefaultNetworkCallback != null) {
            this.mCM.unregisterNetworkCallback(this.mDefaultNetworkCallback);
        }
        if (this.mNetworkDiagnosticsCallback != null) {
            this.mCDM.unregisterConnectivityDiagnosticsCallback(this.mNetworkDiagnosticsCallback);
        }
        this.mIsPrivateDnsBroken.set(false);
        this.mIsPrviateDnsValidated = true;
        this.mHandler.sendMessage(this.mHandler.obtainMessage(EVENT_CLEAR_PRIVATE_DNS_STATE));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void hanldeEvaluatPrivateDns(Message msg) throws JSONException {
        int uid = msg.arg1;
        boolean querySuccess = ((Boolean) msg.obj).booleanValue();
        boolean oldPrviateDnsValidated = this.mIsPrviateDnsValidated;
        if (!querySuccess) {
            if (UserHandle.isApp(uid) && !this.mQueryFailedUids.contains(Integer.valueOf(uid))) {
                this.mQueryFailedUids.add(Integer.valueOf(uid));
            }
            if (this.mQueryFailedUids.size() - this.mQuerySuccessUids.size() >= 5) {
                logd("hanldeEvaluatPrivateDns:" + (SystemClock.elapsedRealtime() - this.mEvaluatingDnsTime.get()));
                if (SystemClock.elapsedRealtime() - this.mEvaluatingDnsTime.get() > 5000 && this.mIsPrviateDnsValidated) {
                    this.mCM.reportNetworkConnectivity(null, true);
                    this.mCM.reportNetworkConnectivity(null, false);
                    return;
                } else {
                    this.mIsPrviateDnsValidated = false;
                    this.mQueryFailedUids.clear();
                    this.mQuerySuccessUids.clear();
                }
            }
        } else {
            if (UserHandle.isApp(uid) && !this.mQuerySuccessUids.contains(Integer.valueOf(uid))) {
                this.mQuerySuccessUids.add(Integer.valueOf(uid));
            }
            logd("hanldeEvaluatPrivateDns size:" + this.mQueryFailedUids.size() + ", size:" + this.mQuerySuccessUids.size());
            if (this.mQuerySuccessUids.size() > 5 && this.mQueryFailedUids.size() - this.mQuerySuccessUids.size() < 5) {
                this.mIsPrviateDnsValidated = true;
                this.mQueryFailedUids.clear();
                this.mQuerySuccessUids.clear();
            }
        }
        if (oldPrviateDnsValidated != this.mIsPrviateDnsValidated) {
            logd("Private Dns valid is " + this.mIsPrviateDnsValidated);
            updateEvent(true);
            updateNotification(!this.mIsPrviateDnsValidated);
        } else if (this.mIsBoot) {
            updateEvent(false);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void hanldeClearPrivateDnsState() {
        this.mQueryFailedUids.clear();
        this.mQuerySuccessUids.clear();
        this.mEvaluatingDnsTime.set(0L);
    }

    public void onDnsEvent(int netId, int eventType, int returnCode, String hostname, String[] ipAddresses, int ipAddressesCount, long timestamp, int uid) {
        if (uid == NETWORK_STACK_UID && !TextUtils.equals(hostname, getPrivateDnsHostname())) {
            if (ipAddresses.length > 0) {
                this.mIsEvaluatingDnsValidate.set(true);
            } else {
                this.mIsEvaluatingDnsValidate.set(false);
            }
            this.mEvaluatingDnsTime.set(SystemClock.elapsedRealtime());
            this.mHandler.sendMessage(this.mHandler.obtainMessage(EVENT_EVALUAT_PRIVATE_DNS, uid, 0, false));
            return;
        }
        if (!this.mUsePrivateDns.get() || this.mIsPrivateDnsBroken.get() || TextUtils.equals(hostname, getPrivateDnsHostname())) {
            return;
        }
        if (!this.mIsEvaluatingDnsValidate.get() || ipAddresses.length != 0) {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(EVENT_EVALUAT_PRIVATE_DNS, uid, 0, true));
        } else {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(EVENT_EVALUAT_PRIVATE_DNS, uid, 0, false));
        }
    }

    private boolean inPeriod() {
        if (!this.mIsBoot) {
            return isSameDay();
        }
        this.mIsBoot = false;
        return false;
    }

    private boolean isSameDay() {
        if (this.mDate == null) {
            return false;
        }
        Date today = new Date();
        Calendar cal1 = Calendar.getInstance();
        Calendar cal2 = Calendar.getInstance();
        cal1.setTime(this.mDate);
        cal2.setTime(today);
        return cal1.get(1) == cal2.get(1) && cal1.get(2) == cal2.get(2) && cal1.get(6) == cal2.get(6);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateEvent(boolean changed) throws JSONException {
        if (inPeriod() && !changed) {
            return;
        }
        try {
            this.mDate = new Date();
            Bundle data = new Bundle();
            data.putString("eventId", "00120|012");
            data.putString("extype", VivoJumpPromptController.DeepLinkCheckStatus.REASON_NO_CERT);
            data.putString(VivoMediaMetricsHWContent.EPM_EventData.SUBTYPE, "7");
            data.putString("moduleid", "600");
            JSONObject detail = new JSONObject();
            detail.put("otime", System.currentTimeMillis());
            detail.put("private_dns_used", this.mUsePrivateDns.get());
            detail.put("private_dns_name", this.mPrivateDnsName == null ? "" : this.mPrivateDnsName);
            Object objValueOf = "false";
            detail.put("private_dns_broken", this.mUsePrivateDns.get() ? Boolean.valueOf(this.mIsPrivateDnsBroken.get()) : "false");
            if (!this.mIsPrivateDnsBroken.get()) {
                objValueOf = Boolean.valueOf(this.mIsPrviateDnsValidated);
            }
            detail.put("private_dns_validate", objValueOf);
            detail.put("exception", (this.mIsPrivateDnsBroken.get() || !this.mIsPrviateDnsValidated) ? 1 : 0);
            data.putString("data", detail.toString());
            logd("event = " + detail.toString());
            Intent intent = new Intent("vivo.intent.action.cld.data");
            intent.putExtras(data);
            intent.setPackage("com.vivo.networkimprove");
            this.mContext.sendBroadcast(intent);
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateEventVDC(String type, String action) {
        try {
            HashMap<String, String> data = new HashMap<>();
            data.put("guide_type", "4");
            data.put("type", type);
            data.put("user_action", action);
            EventTransfer vivoEventTransfer = EventTransfer.getInstance();
            vivoEventTransfer.singleEvent(VDC_MODULE_NAME, VDC_EVENT_ID, System.currentTimeMillis(), 0L, data);
        } catch (Exception e) {
            logd("updateEventVDC with exception:" + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNotification(boolean post) {
        if (sIsOversea) {
            return;
        }
        if (post) {
            SharedPreferences sp = getSharedPreferences();
            logd("showNotification pkg = " + sp.getString(PRIVATE_DNS_KEY, ""));
            if (TextUtils.isEmpty(sp.getString(PRIVATE_DNS_KEY, "")) || (!TextUtils.isEmpty(this.mPrivateDnsName) && !TextUtils.equals(this.mPrivateDnsName, sp.getString(PRIVATE_DNS_KEY, "")))) {
                Resources resources = this.mContext.getResources();
                Bundle extras = Bundle.forPair("android.substName", resources.getString(51250477));
                extras.putInt("vivo.summaryIconRes", 50465915);
                ((NotificationManager) this.mContext.getSystemService(NotificationManager.class)).createNotificationChannel(new NotificationChannel(NOTIFICATION_CHANNEL_ID_PRIVATE_DNS_ABNORMAL, "private dns abnormal", 4));
                Notification.Builder builder = new Notification.Builder(this.mContext).setContentTitle(resources.getString(51250348)).setSmallIcon(50465916).setContentText(resources.getString(51250347)).setPriority(1).setDefaults(-1).setVisibility(1).setLocalOnly(true).setWhen(System.currentTimeMillis()).setShowWhen(true).setExtras(extras).setAutoCancel(true).setChannelId(NOTIFICATION_CHANNEL_ID_PRIVATE_DNS_ABNORMAL);
                Intent notifyIntent = new Intent(ACTION_GO_PRIVATE_DNS_SETTINGS);
                PendingIntent pendingIntent = PendingIntent.getBroadcast(this.mContext, 0, notifyIntent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
                if (pendingIntent != null) {
                    builder.setContentIntent(pendingIntent);
                }
                Notification notification = builder.build();
                try {
                    ((NotificationManager) this.mContext.getSystemService(NotificationManager.class)).notify(PRIVATE_DNS_ABNORMAL_TAG, 1, notification);
                    updateEventVDC("1", "-1");
                } catch (Exception e) {
                    logd("setNotificationVisible: " + e);
                }
                sp.edit().putString(PRIVATE_DNS_KEY, this.mPrivateDnsName).apply();
                return;
            }
            return;
        }
        logd("cancelAsUser");
        cancelAsUser(PRIVATE_DNS_ABNORMAL_TAG, 1, UserHandle.ALL);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cancelAsUser(String tag, int id, UserHandle user) {
        try {
            Context contextForUser = this.mContext.createPackageContextAsUser(this.mContext.getPackageName(), 0, user);
            NotificationManager notificationManager = (NotificationManager) contextForUser.getSystemService("notification");
            notificationManager.cancel(tag, id);
        } catch (Exception e) {
            loge("unable to cancel for user " + user + ", e = " + e);
        }
    }

    private SharedPreferences getSharedPreferences() {
        try {
            File prefsFile = new File(Environment.getDataSystemDeDirectory(0), PREFS_FILE);
            return this.mContext.createDeviceProtectedStorageContext().getSharedPreferences(prefsFile, 0);
        } catch (Throwable e) {
            loge("Error loading shared preferences: " + e);
            return null;
        }
    }

    public boolean isDnsServerBroken() {
        logd("isDnsServerBroken : mUsePrivateDns = " + this.mUsePrivateDns.get() + ", mIsPrivateDnsBroken= " + this.mIsPrivateDnsBroken.get() + ", mIsPrviateDnsValidated= " + this.mIsPrviateDnsValidated);
        return this.mUsePrivateDns.get() && (this.mIsPrivateDnsBroken.get() || !this.mIsPrviateDnsValidated);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void logd(String s) {
        VSlog.d(TAG, s);
    }

    private static void loge(String s) {
        VSlog.e(TAG, s);
    }
}
