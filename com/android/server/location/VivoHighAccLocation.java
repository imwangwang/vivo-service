package com.android.server.location;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.location.Address;
import android.location.Geocoder;
import android.location.GnssStatus;
import android.location.Location;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import com.android.server.location.VivoLocConf;
import com.android.server.location.VivoLocationNetworkMonitor;
import com.android.server.policy.VivoPolicyConstant;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.server.adapter.location.AbsIZatDCControllerAdapter;
import com.vivo.server.adapter.location.HighAccCallBack;
import com.vivo.services.aod.Constants;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONException;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class VivoHighAccLocation {
    private static final int CONSTELLATION_TYPE_MASK = 15;
    private static final int CONSTELLATION_TYPE_SHIFT_WIDTH = 8;
    private static final int GNSS_STATUS_MAX_INTERTAL = 2115098112;
    private static final String GaodeAMS = "com.amap.ams";
    private static final String HIGH_FIX_KEY = "vivo_high_fix";
    private static final String INTENT_START_RTK = "com.vivo.rtklocation_started";
    private static final String INTENT_STOP_RTK = "com.vivo.rtklocation_stopped";
    private static final int MESSAGE_ACCOUNT_COMPLETED = 8;
    private static final int MESSAGE_BOOT_COMPLETED = 6;
    private static final int MESSAGE_ENTER_HIGH = 3;
    private static final int MESSAGE_EXIT_HIGH = 4;
    private static final int MESSAGE_GNSS_UPDATED = 5;
    private static final int MESSAGE_IN_GRANTED_CIRY = 7;
    private static final int MESSAGE_START_RECORD = 1;
    private static final int MESSAGE_STOP_RECORD = 2;
    private static final int STATUS_OFF = 0;
    private static final int STATUS_ON = 1;
    private static final int SVID_FLAGS_USED_IN_FIX = 4;
    private static final String TAG = "VivoHighAccLocation";
    private static final String bootCompleted = "android.intent.action.BOOT_COMPLETED";
    private static final String rtkDefault = "persist.vivo.rtk.default";
    private static final String rtkSupported = "persist.vivo.rtk.support";
    private static final String rtkTestAddCity = "AddCity";
    private static final String rtkTestBroadcast = "com.vivo.QXWZ_DEBUG";
    private static final String rtkTestUpdatePasswd = "UpdateAccount";
    private static final String securityMoudle = "LOCATION_SERVICE_QXWZ";
    private static final String vCodeHighAcc = "F500|10018";
    private static final String vCodeModel = "F500";
    private static VivoHighAccLocation vivoHighAccLocation;
    private HashMap<String, String> RtkConfiguration;
    private ContentObserver contentObserver;
    private Context context;
    private ExecutorService executorService;
    private Geocoder geocoder;
    private VivoHighAccLocationHandler handler;
    private HighAccLocationAllData highAccLocationAllData;
    private HighAccLocationSingleData highAccLocationSingleData;
    private boolean isRTKSwitchEnabled;
    private Looper looper;
    private VivoIVgnssService mGnss;
    private VivoLocationEncryption vivoLocationEncryption;
    private VivoLocationNetworkMonitor vivoLocationNetworkMonitor;
    private static long ACCOUNT_CHECK_INTERVAL = 86400000;
    private static ArrayList<String> grantedCities = new ArrayList<>();
    private static final String[] CITY_SUPPORTED = {"苏州", "杭州", "重庆", "广州", "深圳", "东莞", "天津", "成都"};
    private boolean isRTKTest = false;
    private boolean isRTKSupported = true;
    private boolean isRTKSupportCity = false;
    private boolean isRTKRequested = false;
    private boolean isGotFirstLocation = false;
    private boolean isDelayByNetwork = false;
    private long simpleTimer = SystemClock.elapsedRealtimeNanos();
    private String savedAccount = "";
    private String savedPasswd = "";
    private String currentCity = "";
    private String qxwzDid = "";
    private AbsIZatDCControllerAdapter mIZatAdapter = null;
    public boolean mIsNetworkAvailable = true;
    private Intent rtkStartedIntent = new Intent(INTENT_START_RTK);
    private Intent rtkStoppedIntent = new Intent(INTENT_STOP_RTK);
    private final BroadcastReceiver mBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.location.VivoHighAccLocation.5
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            VLog.d(VivoHighAccLocation.TAG, "receive broadcast intent, action: " + action);
            if (action == null) {
                return;
            }
            if (action.equals(VivoHighAccLocation.bootCompleted)) {
                VivoHighAccLocation.this.handler.postDelayed(new Runnable() { // from class: com.android.server.location.VivoHighAccLocation.5.1
                    @Override // java.lang.Runnable
                    public void run() {
                        VivoHighAccLocation.this.mGnss.isEnable();
                        VLog.d(VivoHighAccLocation.TAG, "BOOT_COMPLETED getGnss");
                        VivoHighAccLocation.this.handler.sendEmptyMessage(6);
                    }
                }, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                return;
            }
            if (action.equals(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED)) {
                VLog.d(VivoHighAccLocation.TAG, "bbklog cors_get_qxwz_did " + VivoHighAccLocation.this.getQxwzId());
                return;
            }
            if (action.equals(VivoHighAccLocation.rtkTestBroadcast)) {
                VivoHighAccLocation.ACCOUNT_CHECK_INTERVAL = 60000L;
                if (VivoHighAccLocation.this.handler.hasMessages(8)) {
                    VivoHighAccLocation.this.handler.removeMessages(8);
                    VivoHighAccLocation.this.handler.sendEmptyMessageDelayed(8, VivoHighAccLocation.ACCOUNT_CHECK_INTERVAL);
                }
                String command = intent.getStringExtra(VivoHighAccLocation.rtkTestAddCity);
                VLog.d(VivoHighAccLocation.TAG, "RTK Test, add " + command);
                if (command != null && !command.isEmpty()) {
                    VivoHighAccLocation.grantedCities.add(command);
                    VLog.d(VivoHighAccLocation.TAG, "RTK Test, add " + command);
                }
                VLog.d(VivoHighAccLocation.TAG, "RTK Test, update " + intent.getStringExtra(VivoHighAccLocation.rtkTestUpdatePasswd));
                if (VivoHighAccLocation.this.mGnss.isEnable()) {
                    VivoHighAccLocation.this.mGnss.cors_update_account("FAKEACCOUNT", "FAKEPASSWD", "", "1234", "4567");
                    VLog.e(VivoHighAccLocation.TAG, "RTK Test, cors_update_account");
                }
            }
        }
    };

    public static VivoHighAccLocation getInstance() {
        if (vivoHighAccLocation != null) {
            return vivoHighAccLocation;
        }
        return null;
    }

    public VivoHighAccLocation(final Context context, Looper looper) {
        this.isRTKSwitchEnabled = false;
        this.context = context;
        this.looper = looper;
        this.handler = new VivoHighAccLocationHandler(looper);
        vivoHighAccLocation = this;
        initConfiguration();
        SystemProperties.set(rtkSupported, "yes");
        SystemProperties.set(rtkDefault, "1");
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(bootCompleted);
        intentFilter.addAction(rtkTestBroadcast);
        intentFilter.addAction(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED);
        this.context.registerReceiverAsUser(this.mBroadcastReceiver, UserHandle.ALL, intentFilter, null, this.handler, 2);
        initListener(context);
        this.executorService = Executors.newFixedThreadPool(1);
        if (this.vivoLocationEncryption == null) {
            this.vivoLocationEncryption = VivoLocationEncryption.getInstance(context, this.executorService);
        }
        this.isRTKSwitchEnabled = Settings.Global.getInt(context.getContentResolver(), HIGH_FIX_KEY, getDefaultSwitch()) == 1;
        VLog.d(TAG, "Switch Status INIT : " + this.isRTKSwitchEnabled);
        if (this.mIZatAdapter != null) {
            this.mIZatAdapter.setHighAccSwitch(getSwitchStatus());
        }
        for (String city : CITY_SUPPORTED) {
            grantedCities.add(city);
        }
        this.contentObserver = new ContentObserver(this.handler) { // from class: com.android.server.location.VivoHighAccLocation.1
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                if (Settings.Global.getInt(context.getContentResolver(), VivoHighAccLocation.HIGH_FIX_KEY, 0) == 1) {
                    VLog.d(VivoHighAccLocation.TAG, "Switch Status Changed to ON");
                    VivoHighAccLocation.this.isRTKSwitchEnabled = true;
                } else {
                    VLog.d(VivoHighAccLocation.TAG, "Switch Status Changed to OFF");
                    VivoHighAccLocation.this.isRTKSwitchEnabled = false;
                }
                if (VivoHighAccLocation.this.mIZatAdapter != null) {
                    VivoHighAccLocation.this.mIZatAdapter.setHighAccSwitch(VivoHighAccLocation.this.getSwitchStatus());
                }
            }
        };
        Uri HIGH_FIX_URI = Settings.Global.getUriFor(HIGH_FIX_KEY);
        context.getContentResolver().registerContentObserver(HIGH_FIX_URI, false, this.contentObserver);
        this.mGnss = VivoIVgnssService.getInstance();
    }

    public void setIzatDC(final AbsIZatDCControllerAdapter mIZatAdapter) {
        this.mIZatAdapter = mIZatAdapter;
        if (mIZatAdapter != null) {
            mIZatAdapter.setHighAccSwitch(getSwitchStatus());
            mIZatAdapter.setPreciseLocationCallBack(new HighAccCallBack() { // from class: com.android.server.location.VivoHighAccLocation.2
                public void preciseLocationEnabled() {
                    VLog.d(VivoHighAccLocation.TAG, "preciseLocation callback Enabled");
                    VivoHighAccLocation.this.requestHighAcc();
                }

                public void preciseLocationDisabled() {
                    VLog.d(VivoHighAccLocation.TAG, "preciseLocation callback Disabled");
                    VivoHighAccLocation.this.removeHighAcc();
                }

                public void preciseLocationInited() {
                    VLog.d(VivoHighAccLocation.TAG, "preciseLocation callback Inited");
                    mIZatAdapter.setHighAccSwitch(VivoHighAccLocation.this.getSwitchStatus());
                }
            });
        }
    }

    private int getDefaultSwitch() {
        int state = SystemProperties.getInt(rtkDefault, 1);
        VLog.d(TAG, "get Default Switch " + state);
        return state;
    }

    private void initListener(Context context) {
        if (this.vivoLocationNetworkMonitor == null) {
            this.vivoLocationNetworkMonitor = VivoLocationNetworkMonitor.getInstance(context);
        }
        if (this.vivoLocationNetworkMonitor != null) {
            this.vivoLocationNetworkMonitor.addListener(TAG, new VivoLocationNetworkMonitor.NetworkMonitorListener() { // from class: com.android.server.location.VivoHighAccLocation$$ExternalSyntheticLambda1
                @Override // com.android.server.location.VivoLocationNetworkMonitor.NetworkMonitorListener
                public final void onNetworkChanged(boolean z) {
                    this.f$0.NetworkMonitorCallback(z);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void NetworkMonitorCallback(boolean available) {
        this.mIsNetworkAvailable = available;
        VLog.d(TAG, "netowrk is " + available);
        if (available && this.isDelayByNetwork) {
            this.isDelayByNetwork = false;
            dealWithAccount();
            VLog.d(TAG, "deal With Account when network recovery");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void requestHighAcc() {
        if (!this.isRTKRequested) {
            this.isRTKRequested = true;
            this.isGotFirstLocation = false;
            this.context.sendBroadcast(this.rtkStartedIntent);
            VLog.d(TAG, "enabled for request");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeHighAcc() {
        if (this.isRTKRequested) {
            this.isRTKRequested = false;
            this.isGotFirstLocation = false;
            this.context.sendBroadcast(this.rtkStoppedIntent);
            VLog.d(TAG, "disabled for request");
            if (this.handler.hasMessages(1)) {
                this.handler.removeMessages(1);
            }
            this.handler.obtainMessage(2, Long.valueOf(System.currentTimeMillis())).sendToTarget();
        }
    }

    public boolean getRTKenabled() {
        return this.isRTKRequested;
    }

    public void onReportNmea(String message) throws NumberFormatException {
        if (this.isRTKRequested && this.isGotFirstLocation) {
            if (message.contains("$GPGGA") || message.contains("$BDGGA") || message.contains("$GLGGA") || message.contains("$GNGGA")) {
                String[] tokens = message.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                if (tokens.length > 6) {
                    int qualityIndicator = Integer.parseInt(tokens[6]);
                    VLog.d(TAG, "GNSS Quality Indicator = " + qualityIndicator);
                    if (qualityIndicator == 2 || qualityIndicator == 4 || qualityIndicator == 5) {
                        if (this.isRTKRequested) {
                            this.handler.obtainMessage(3, qualityIndicator, 0, Long.valueOf(System.currentTimeMillis())).sendToTarget();
                        }
                    } else if (this.isRTKRequested) {
                        this.handler.obtainMessage(4, qualityIndicator, 0, Long.valueOf(System.currentTimeMillis())).sendToTarget();
                    }
                }
            }
        }
    }

    public void onReportGpsLocation(Location location) {
        if (this.isRTKRequested && !this.isGotFirstLocation) {
            VLog.d(TAG, "Got the first fix");
            this.isGotFirstLocation = true;
            Message message = new Message();
            message.what = 1;
            message.obj = Long.valueOf(System.currentTimeMillis());
            this.handler.sendMessage(message);
            if (location != null) {
                checkCity(location);
            }
        }
    }

    public void onSatelliteStatusChanged(GnssStatus gnssStatus) {
        int type;
        if (this.isRTKRequested && this.isGotFirstLocation) {
            ArrayList<Float> usedList = new ArrayList<>();
            int count = gnssStatus.getSatelliteCount();
            for (int i = 0; i < count; i++) {
                if (gnssStatus.usedInFix(i) && ((type = gnssStatus.getConstellationType(i)) == 1 || type == 5 || type == 3 || type == 6)) {
                    usedList.add(Float.valueOf(gnssStatus.getCn0DbHz(i)));
                }
            }
            usedList.sort(Comparator.reverseOrder());
            float top8 = 0.0f;
            int num = 0;
            Iterator<Float> it = usedList.iterator();
            while (it.hasNext()) {
                float cnr = it.next().floatValue();
                if (num == 8) {
                    break;
                }
                top8 += cnr;
                num++;
            }
            if (num != 0) {
                float avgTop8 = top8 / num;
                VLog.d(TAG, "Got TOP" + num + " CNR : " + avgTop8);
                if (SystemClock.elapsedRealtimeNanos() - this.simpleTimer >= 2115098112 && this.isRTKRequested) {
                    this.handler.obtainMessage(5, String.format(" %.2f", Float.valueOf(avgTop8))).sendToTarget();
                    this.simpleTimer = SystemClock.elapsedRealtimeNanos();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void uploadVCode(HighAccLocationAllData data) {
        HashMap<String, String> params = new HashMap<>();
        params.put("startTime", String.valueOf(data.startTime));
        params.put("stopTime", String.valueOf(data.stopTime));
        params.put("isValid", data.isValid ? "1" : "2");
        params.put("citySupported", data.citySupported ? "true" : "false");
        params.put("city", data.city);
        params.put("info", data.getDataList());
        params.put("qxid", getQxwzId());
        EventTransfer.getInstance().singleEvent(vCodeModel, vCodeHighAcc, System.currentTimeMillis(), 0L, params);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean getSwitchStatus() {
        VLog.d(TAG, "Switch Status : " + this.isRTKSwitchEnabled + ", RTK Supported : " + this.isRTKSupported);
        return this.isRTKSwitchEnabled && this.isRTKSupported;
    }

    private void initConfiguration() {
        VLog.d(TAG, "initConfiguration");
        this.RtkConfiguration = new HashMap<>();
        VivoLocConf config = VivoLocConf.getInstance();
        config.registerListener(VivoLocConf.RTK_CONFIG, new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.VivoHighAccLocation$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.updateRTK_CONFIG(contentValuesList);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateRTK_CONFIG(ContentValuesList list) {
        String enabled = list.getValue(Constants.Metadata.ENABLED);
        this.isRTKSupported = "true".equals(enabled);
        String forTest = list.getValue("forTest");
        this.isRTKTest = "true".equals(enabled);
        VLog.d(TAG, "rtk configuration enabled : " + enabled + " , forTest : " + forTest);
        int i = 0;
        if (this.isRTKTest) {
            String citiesTest = list.getValue("cities_test");
            String[] citys = citiesTest.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            if (citys != null && citys.length > 0) {
                grantedCities.clear();
                int length = citys.length;
                while (i < length) {
                    String city = citys[i];
                    grantedCities.add(city);
                    i++;
                }
                VLog.d(TAG, "city configuration : " + citiesTest);
                return;
            }
            VLog.d(TAG, "city configuration error");
            return;
        }
        String citiesOfficial = list.getValue("cities_official");
        String[] citys2 = citiesOfficial.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        if (citys2 != null && citys2.length > 0) {
            grantedCities.clear();
            int length2 = citys2.length;
            while (i < length2) {
                String city2 = citys2[i];
                grantedCities.add(city2);
                i++;
            }
            VLog.d(TAG, "city configuration : " + citiesOfficial);
            return;
        }
        VLog.d(TAG, "city configuration error");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getSavedAccount() {
        String oldPasswd = "";
        if (this.mGnss.isEnable()) {
            try {
                String decryptAccount = this.mGnss.cors_get_decrypt_account();
                VLog.d(TAG, "cors_get_decrypt_account " + decryptAccount);
                if (decryptAccount != null && decryptAccount.contains("\n")) {
                    String[] decryptAccountArray = decryptAccount.split("\n");
                    if (decryptAccountArray.length >= 2 && this.vivoLocationEncryption != null && decryptAccountArray[0] != null && decryptAccountArray[1] != null) {
                        if (decryptAccountArray[0].length() > 0 && decryptAccountArray[1].length() > 0) {
                            byte[] oldAccountArray = this.vivoLocationEncryption.hexToByte(decryptAccountArray[0]);
                            byte[] oldPasswdArray = this.vivoLocationEncryption.hexToByte(decryptAccountArray[1]);
                            byte[] oldAccountPlain = this.vivoLocationEncryption.decryptByPrivateKey(oldAccountArray);
                            byte[] oldPasswdPlain = this.vivoLocationEncryption.decryptByPrivateKey(oldPasswdArray);
                            String oldAccount = "";
                            if (oldAccountPlain != null && oldPasswdPlain != null) {
                                oldAccount = new String(oldAccountPlain);
                                oldPasswd = new String(oldPasswdPlain);
                            }
                            this.savedAccount = oldAccount;
                            this.savedPasswd = oldPasswd;
                            this.mGnss.cors_dispatch_account(this.savedAccount, this.savedPasswd, "", decryptAccountArray[0], decryptAccountArray[1]);
                            VLog.d(TAG, "get Saved Account to cors_dispatch_account");
                        } else {
                            VLog.d(TAG, "old data check empty");
                        }
                    } else {
                        VLog.d(TAG, "old data parse error");
                    }
                    return;
                }
                VLog.d(TAG, "old data error");
            } catch (Exception e) {
                VLog.e(TAG, "Exception ", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dealWithAccount() {
        VLog.d(TAG, "deal with account start");
        this.handler.sendEmptyMessageDelayed(8, ACCOUNT_CHECK_INTERVAL);
        this.executorService.submit(new Runnable() { // from class: com.android.server.location.VivoHighAccLocation.3
            @Override // java.lang.Runnable
            public void run() throws JSONException, IOException {
                boolean acountUpdated;
                boolean acountUpdated2;
                VivoHighAccLocation.this.getSavedAccount();
                if (VivoHighAccLocation.this.vivoLocationEncryption != null) {
                    String result = VivoHighAccLocation.this.vivoLocationEncryption.getAccount();
                    if (result == null || result.length() == 0 || !result.contains(VivoWmsFoldUiUtil.COMMA_SEPARATOR)) {
                        VLog.d(VivoHighAccLocation.TAG, "server error");
                        return;
                    }
                    String[] account = result.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    if (account == null || account.length != 2 || account[0] == null || account[1] == null) {
                        VLog.d(VivoHighAccLocation.TAG, "server decode error");
                        return;
                    }
                    if (!VivoHighAccLocation.this.savedAccount.isEmpty() && !VivoHighAccLocation.this.savedPasswd.isEmpty()) {
                        if (!account[0].equals(VivoHighAccLocation.this.savedAccount) || !account[1].equals(VivoHighAccLocation.this.savedPasswd)) {
                            VLog.d(VivoHighAccLocation.TAG, "old data is not OK!");
                            acountUpdated = true;
                            acountUpdated2 = true;
                        } else {
                            VLog.d(VivoHighAccLocation.TAG, "old data OK!");
                            acountUpdated = false;
                            acountUpdated2 = false;
                        }
                    } else {
                        VLog.d(VivoHighAccLocation.TAG, "old data is empty!");
                        acountUpdated = false;
                        acountUpdated2 = true;
                    }
                    if (VivoHighAccLocation.this.mGnss.isEnable() && acountUpdated2) {
                        try {
                            if (VivoHighAccLocation.this.vivoLocationEncryption != null) {
                                byte[] newAccountArray = VivoHighAccLocation.this.vivoLocationEncryption.encryptByPublicKey(account[0].getBytes());
                                byte[] newPasswdArray = VivoHighAccLocation.this.vivoLocationEncryption.encryptByPublicKey(account[1].getBytes());
                                if (newAccountArray == null || newPasswdArray == null) {
                                    VLog.d(VivoHighAccLocation.TAG, "cors_dispatch_account encrypt error");
                                } else if (!acountUpdated) {
                                    VivoHighAccLocation.this.mGnss.cors_dispatch_account(account[0], account[1], "", VivoHighAccLocation.this.vivoLocationEncryption.byteToHex(newAccountArray), VivoHighAccLocation.this.vivoLocationEncryption.byteToHex(newPasswdArray));
                                    VLog.d(VivoHighAccLocation.TAG, "cors_dispatch_account");
                                } else {
                                    VivoHighAccLocation.this.mGnss.cors_update_account(account[0], account[1], "", VivoHighAccLocation.this.vivoLocationEncryption.byteToHex(newAccountArray), VivoHighAccLocation.this.vivoLocationEncryption.byteToHex(newPasswdArray));
                                    VLog.d(VivoHighAccLocation.TAG, "cors_update_account");
                                }
                            }
                        } catch (Exception e) {
                            VLog.e(VivoHighAccLocation.TAG, "Exception ", e);
                        }
                    }
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String messageToString(int id) {
        switch (id) {
            case 1:
                return "MESSAGE_START_RECORD";
            case 2:
                return "MESSAGE_STOP_RECORD";
            case 3:
                return "MESSAGE_ENTER_HIGH";
            case 4:
                return "MESSAGE_EXIT_HIGH";
            case 5:
                return "MESSAGE_GNSS_UPDATED";
            case 6:
                return "MESSAGE_BOOT_COMPLETED";
            case 7:
                return "MESSAGE_IN_GRANTED_CIRY";
            case 8:
                return "MESSAGE_ACCOUNT_COMPLETED";
            default:
                return "NULL";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getQxwzId() {
        if (this.qxwzDid != null && !this.qxwzDid.isEmpty()) {
            VLog.d(TAG, "getQxwzId " + this.qxwzDid);
            return this.qxwzDid;
        }
        if (this.mGnss.isEnable()) {
            this.qxwzDid = this.mGnss.cors_get_qxwz_did();
            VLog.d(TAG, "cors_get_qxwz_did " + this.qxwzDid);
            return this.qxwzDid;
        }
        return "";
    }

    private void checkCity(final Location location) {
        this.executorService.submit(new Runnable() { // from class: com.android.server.location.VivoHighAccLocation.4
            @Override // java.lang.Runnable
            public void run() throws IOException {
                if (VivoHighAccLocation.this.geocoder == null) {
                    VivoHighAccLocation.this.geocoder = new Geocoder(VivoHighAccLocation.this.context);
                }
                try {
                    List<Address> addr = VivoHighAccLocation.this.geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1);
                    if (addr != null && addr.size() > 0) {
                        boolean supportCity = false;
                        for (int i = 0; i < addr.size(); i++) {
                            String locality = addr.get(i).getAdminArea() + addr.get(i).getLocality();
                            VLog.d(VivoHighAccLocation.TAG, "DEBUG: current city " + locality);
                            VivoHighAccLocation.this.currentCity = locality;
                            Iterator it = VivoHighAccLocation.grantedCities.iterator();
                            while (true) {
                                if (!it.hasNext()) {
                                    break;
                                }
                                String city = (String) it.next();
                                if (locality.contains(city)) {
                                    supportCity = true;
                                    VLog.d(VivoHighAccLocation.TAG, "In the " + city + " that supports the high acc");
                                    break;
                                }
                            }
                            if (supportCity) {
                                break;
                            }
                        }
                        VivoHighAccLocation.this.isRTKSupportCity = supportCity;
                    }
                } catch (IOException e) {
                    VLog.e(VivoHighAccLocation.TAG, "geocoder: " + e.toString());
                }
            }
        });
    }

    class VivoHighAccLocationHandler extends Handler {
        public VivoHighAccLocationHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            String cnr;
            VLog.d(VivoHighAccLocation.TAG, "Got Message: " + VivoHighAccLocation.this.messageToString(msg.what));
            int qualityIndicator = msg.arg1;
            switch (msg.what) {
                case 1:
                    VivoHighAccLocation.this.highAccLocationAllData = new HighAccLocationAllData(((Long) msg.obj).longValue());
                    VivoHighAccLocation.this.highAccLocationSingleData = new HighAccLocationSingleData(((Long) msg.obj).longValue(), false, 1);
                    break;
                case 2:
                    if (VivoHighAccLocation.this.highAccLocationAllData != null && VivoHighAccLocation.this.highAccLocationSingleData != null) {
                        VivoHighAccLocation.this.highAccLocationSingleData.stopTime = ((Long) msg.obj).longValue();
                        VivoHighAccLocation.this.highAccLocationAllData.stopTime = ((Long) msg.obj).longValue();
                        VivoHighAccLocation.this.highAccLocationAllData.citySupported = VivoHighAccLocation.this.isRTKSupportCity;
                        VivoHighAccLocation.this.highAccLocationAllData.city = VivoHighAccLocation.this.currentCity;
                        VivoHighAccLocation.this.isRTKSupportCity = false;
                        VivoHighAccLocation.this.currentCity = "";
                        VivoHighAccLocation.this.highAccLocationAllData.dataList.add(VivoHighAccLocation.this.highAccLocationSingleData.toString());
                        VLog.d(VivoHighAccLocation.TAG, "Stop and record : " + VivoHighAccLocation.this.highAccLocationAllData.toString());
                        if (VivoHighAccLocation.this.highAccLocationAllData != null) {
                            VivoHighAccLocation.this.uploadVCode(VivoHighAccLocation.this.highAccLocationAllData);
                        }
                        VivoHighAccLocation.this.highAccLocationSingleData = null;
                        VivoHighAccLocation.this.highAccLocationAllData = null;
                        break;
                    }
                    break;
                case 3:
                    if (VivoHighAccLocation.this.highAccLocationAllData != null) {
                        if (VivoHighAccLocation.this.highAccLocationSingleData != null && VivoHighAccLocation.this.highAccLocationSingleData.flag != qualityIndicator) {
                            VivoHighAccLocation.this.highAccLocationSingleData.stopTime = ((Long) msg.obj).longValue();
                            VivoHighAccLocation.this.highAccLocationAllData.dataList.add(VivoHighAccLocation.this.highAccLocationSingleData.toString());
                            VLog.d(VivoHighAccLocation.TAG, "Change and record : " + VivoHighAccLocation.this.highAccLocationSingleData.toString());
                        }
                        VivoHighAccLocation.this.highAccLocationAllData.isValid = true;
                        VivoHighAccLocation.this.highAccLocationSingleData = new HighAccLocationSingleData(((Long) msg.obj).longValue(), true, qualityIndicator);
                        break;
                    }
                    break;
                case 4:
                    if (VivoHighAccLocation.this.highAccLocationAllData != null && VivoHighAccLocation.this.highAccLocationSingleData != null && VivoHighAccLocation.this.highAccLocationSingleData.flag != qualityIndicator) {
                        VivoHighAccLocation.this.highAccLocationSingleData.stopTime = ((Long) msg.obj).longValue();
                        VivoHighAccLocation.this.highAccLocationAllData.dataList.add(VivoHighAccLocation.this.highAccLocationSingleData.toString());
                        VLog.d(VivoHighAccLocation.TAG, "Change and record : " + VivoHighAccLocation.this.highAccLocationSingleData.toString());
                        VivoHighAccLocation.this.highAccLocationSingleData = new HighAccLocationSingleData(((Long) msg.obj).longValue(), false, qualityIndicator);
                        break;
                    }
                    break;
                case 5:
                    if (VivoHighAccLocation.this.highAccLocationAllData != null && VivoHighAccLocation.this.highAccLocationSingleData != null && (cnr = (String) msg.obj) != null) {
                        if ("NaN".equals(cnr)) {
                            VivoHighAccLocation.this.highAccLocationSingleData.CnrList.add("0");
                            break;
                        } else {
                            VivoHighAccLocation.this.highAccLocationSingleData.CnrList.add(cnr);
                            break;
                        }
                    }
                    break;
                case 6:
                    VivoHighAccLocation.this.getSavedAccount();
                    if (VivoHighAccLocation.this.mIsNetworkAvailable) {
                        VivoHighAccLocation.this.dealWithAccount();
                        break;
                    } else {
                        VivoHighAccLocation.this.isDelayByNetwork = true;
                        VLog.d(VivoHighAccLocation.TAG, "Network Available : False");
                        break;
                    }
                case 7:
                default:
                    VLog.d(VivoHighAccLocation.TAG, "error message " + msg.what);
                    break;
                case 8:
                    if (VivoHighAccLocation.this.mIsNetworkAvailable) {
                        VivoHighAccLocation.this.dealWithAccount();
                        break;
                    } else {
                        VivoHighAccLocation.this.isDelayByNetwork = true;
                        VLog.d(VivoHighAccLocation.TAG, "Network Available : False");
                        break;
                    }
            }
        }
    }

    class HighAccLocationAllData {
        private String city;
        private boolean citySupported;
        private ArrayList<String> dataList;
        private boolean isValid;
        private long startTime;
        private long stopTime;

        private HighAccLocationAllData(long startTime) {
            this.isValid = false;
            this.citySupported = false;
            this.city = "";
            this.dataList = new ArrayList<>();
            this.startTime = startTime;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public String getDataList() {
            StringBuilder stringBuilder = new StringBuilder();
            stringBuilder.append("{");
            Iterator<String> it = this.dataList.iterator();
            while (it.hasNext()) {
                String s = it.next();
                stringBuilder.append(s);
            }
            stringBuilder.append("}");
            return stringBuilder.toString();
        }

        public String toString() {
            StringBuilder stringBuilder = new StringBuilder();
            stringBuilder.append("{");
            Iterator<String> it = this.dataList.iterator();
            while (it.hasNext()) {
                String s = it.next();
                stringBuilder.append(s);
            }
            stringBuilder.append("}");
            String result = "AllData{citySupported=" + this.citySupported + ",city=" + this.city + ",startTime=" + this.startTime + ", stopTime=" + this.stopTime + ", isValid=" + this.isValid + ", dataList=" + stringBuilder.toString() + "},";
            return result;
        }
    }

    class HighAccLocationSingleData {
        private ArrayList<String> CnrList;
        private int flag;
        private boolean isValid;
        private long startTime;
        private long stopTime;

        private HighAccLocationSingleData(long startTime, boolean isValid, int flag) {
            this.isValid = false;
            this.CnrList = new ArrayList<>();
            this.startTime = startTime;
            this.isValid = isValid;
            this.flag = flag;
        }

        public String toString() {
            StringBuilder stringBuilder = new StringBuilder();
            stringBuilder.append("{");
            Iterator<String> it = this.CnrList.iterator();
            while (it.hasNext()) {
                String cnr = it.next();
                stringBuilder.append(cnr + VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
            stringBuilder.append("}");
            String result = "SingleData{startTime=" + this.startTime + ", stopTime=" + this.stopTime + ", isValid=" + this.isValid + ", flag=" + this.flag + ", CnrList=" + stringBuilder.toString() + "},";
            return result;
        }
    }
}
