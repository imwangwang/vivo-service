package com.vivo.services.vgc.cbs;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.os.SystemProperties;
import android.provider.Settings;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import com.android.server.SystemService;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.policy.VivoPolicyConstant;
import com.vivo.services.vgc.VgcUtils;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoCbsService extends SystemService {
    private static final String HOTPLUG_DEBUG = "cbs_hotplug_debug";
    private static final String TAG = CbsUtils.TAG;
    private boolean inMainSystem;
    private ContentResolver mContentResolver;
    private Context mContext;
    private MiscHelper mHelper;
    private ArrayList<String> mIccState;
    private final VivoCbsServiceImpl mImpl;
    private BroadcastReceiver mLocaleChangedReceiver;
    private String[] mMapkeyArray;
    private int mMode;
    private BroadcastReceiver mReceiverSimStateChanged;
    private int[] mSubIdArray;
    private BroadcastReceiver mVivoLogReceiver;

    public VivoCbsService(Context context) {
        super(context);
        this.inMainSystem = true;
        this.mReceiverSimStateChanged = new AnonymousClass1();
        this.mLocaleChangedReceiver = new BroadcastReceiver() { // from class: com.vivo.services.vgc.cbs.VivoCbsService.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                if ("android.intent.action.LOCALE_CHANGED".equals(intent.getAction())) {
                    if (CbsUtils.DEBUG) {
                        VSlog.d(VivoCbsService.TAG, "cbs receiver Intent.ACTION_LOCALE_CHANGED, update notification");
                    }
                    VivoCbsService.this.mImpl.updateNotification();
                }
            }
        };
        this.mVivoLogReceiver = new BroadcastReceiver() { // from class: com.vivo.services.vgc.cbs.VivoCbsService.3
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                boolean logCtrl = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
                CbsUtils.DEBUG = logCtrl;
                VgcUtils.DEBUG = logCtrl;
                VSlog.d(VivoCbsService.TAG, "log status change, logCtrl = " + logCtrl);
            }
        };
        this.mContext = context;
        this.mImpl = new VivoCbsServiceImpl(context);
        this.mHelper = new MiscHelper(context, this.mImpl);
        this.mImpl.setHelperHandle(this.mHelper);
        this.mMode = 1;
        this.mIccState = new ArrayList<>();
        this.mIccState.add(0, "ABSENT");
        this.mIccState.add(1, "ABSENT");
        this.mIccState.add(2, "ABSENT");
        this.mMapkeyArray = new String[2];
        this.mSubIdArray = new int[2];
    }

    public void onStart() {
        try {
            publishBinderService("cbs_service", this.mImpl);
        } catch (Throwable e) {
            VSlog.e(TAG, "Failure starting cbs_service", e);
        }
    }

    public void onBootPhase(int phase) {
        super.onBootPhase(phase);
        if (CbsUtils.DEBUG) {
            VSlog.d(TAG, "onBootPhase phase=" + phase);
        }
        switch (phase) {
            case 550:
                registerReceiver();
                this.mContentResolver = this.mContext.getContentResolver();
                this.mContentResolver.registerContentObserver(Settings.Global.getUriFor(HOTPLUG_DEBUG), false, new HotPlugDebugObserver());
                break;
            case 1000:
                if (CbsUtils.DEBUG) {
                    VSlog.d(TAG, "onBootPhase PHASE_BOOT_COMPLETED  getTransition:" + this.mImpl.getTransition());
                    break;
                }
                break;
        }
        this.mImpl.onBootPhase(phase);
    }

    public void onUserStarting(SystemService.TargetUser user) {
        super.onUserStarting(user);
        int userHandle = user.getUserIdentifier();
        if (userHandle == 999) {
            return;
        }
        this.inMainSystem = userHandle == 0;
        if (CbsUtils.DEBUG) {
            VSlog.d(TAG, "onUserStarting userHandle=" + userHandle);
        }
    }

    public void onUserSwitching(SystemService.TargetUser from, SystemService.TargetUser to) {
        super.onUserSwitching(from, to);
        int newUserId = to.getUserIdentifier();
        if (newUserId == 999) {
            return;
        }
        this.inMainSystem = newUserId == 0;
        if (CbsUtils.DEBUG) {
            VSlog.d(TAG, "onUserSwitching to userId=" + newUserId);
        }
    }

    private class HotPlugDebugObserver extends ContentObserver {
        public HotPlugDebugObserver() {
            super(null);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            int hotPlug = Settings.Global.getInt(VivoCbsService.this.mContentResolver, VivoCbsService.HOTPLUG_DEBUG, 0);
            if (CbsUtils.DEBUG) {
                VSlog.d(VivoCbsService.TAG, "hotPlug change to:" + hotPlug);
            }
            if (hotPlug == 0) {
                VivoCbsService.this.mMode = 1;
                VivoCbsService.this.mImpl.clearUiNotify();
                return;
            }
            VivoCbsService.this.mMode = 0;
            VivoCbsService.this.checkIfNeedtoStartDialog();
            String mapkey = VivoCbsService.this.mImpl.queryMapkey(MiscHelper.getCbsSimInfo(VivoCbsService.this.mContext, 10, VivoCbsService.this.mMode));
            Handler handler = VivoCbsService.this.mImpl.getHandler();
            handler.removeMessages(7, 0);
            Message msg = handler.obtainMessage(7, 0);
            Bundle data = new Bundle();
            data.putString("mapkey", mapkey);
            data.putInt("state", 1);
            data.putInt("subId", 10);
            data.putInt("slotId", 0);
            msg.setData(data);
            handler.sendMessageDelayed(msg, 1000L);
            SystemProperties.set("sys.debug.customizedbysim", "true");
        }
    }

    private void registerReceiver() {
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.SIM_STATE_CHANGED");
        intentFilter.addAction("android.intent.action.ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED");
        intentFilter.addAction(VivoCbsServiceImpl.ACTION_NOTIF_CLICK);
        this.mContext.registerReceiver(this.mReceiverSimStateChanged, intentFilter);
        IntentFilter filter = new IntentFilter("android.intent.action.LOCALE_CHANGED");
        this.mContext.registerReceiver(this.mLocaleChangedReceiver, filter);
        IntentFilter Logfilter = new IntentFilter();
        Logfilter.addAction(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED);
        this.mContext.registerReceiver(this.mVivoLogReceiver, Logfilter, 2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkIfNeedtoStartDialog() {
        int state = this.mImpl.getCurrentState();
        boolean hasCustomized = state == 2 || state == 3 || state == 7;
        TelephonyManager telephonyManager = (TelephonyManager) this.mContext.getSystemService("phone");
        int defDataSubId = SubscriptionManager.getDefaultDataSubscriptionId();
        int defDataMainCard = SubscriptionManager.getPhoneId(defDataSubId) + 1;
        CbsSimInfo dataCbsSimInfo = MiscHelper.getCbsSimInfo(this.mContext, defDataSubId, this.mMode);
        int nonDefDataSubId = MiscHelper.getSubId(this.mContext, defDataMainCard % 2);
        int nonDefDataMainCard = (defDataMainCard % 2) + 1;
        CbsSimInfo nonDataCbsSimInfo = new CbsSimInfo();
        if (CbsUtils.isSimInsertinSlot(telephonyManager, nonDefDataMainCard - 1)) {
            nonDataCbsSimInfo = MiscHelper.getCbsSimInfo(this.mContext, nonDefDataSubId, this.mMode);
        }
        if (CbsUtils.DEBUG) {
            VSlog.d(TAG, "state:" + state + "hasCustomized:" + hasCustomized);
            VSlog.d(TAG, "dataCbsSimInfo:" + dataCbsSimInfo);
            VSlog.d(TAG, "nonDataCbsSimInfo:" + nonDataCbsSimInfo);
        }
        if (!hasCustomized && CbsUtils.SIMTRIGGER_LOCAL_CBS) {
            if (this.mImpl.isCustomizedSiminfo(dataCbsSimInfo)) {
                this.mImpl.updateSimInfoAndTransition(dataCbsSimInfo);
                this.mImpl.startCbsComponent(defDataMainCard);
                return;
            } else {
                if (CbsUtils.CONFIG_TRIGGER_STRATEGY == CbsUtils.STRATEGY_DEFAULT_DATA_CARD_PREFER && CbsUtils.isSimInsertinSlot(telephonyManager, nonDefDataMainCard - 1) && this.mImpl.isCustomizedSiminfo(nonDataCbsSimInfo)) {
                    this.mImpl.updateSimInfoAndTransition(nonDataCbsSimInfo);
                    this.mImpl.startCbsComponent(nonDefDataMainCard);
                    return;
                }
                return;
            }
        }
        if (this.mImpl.mSimTriggerRetriggerableEnabled && CbsUtils.SIMTRIGGER_LOCAL_CBS) {
            String curMapkey = SystemProperties.get("persist.product.carrier.name", "");
            String newDataMapkey = this.mImpl.queryMapkey(dataCbsSimInfo);
            String newNonDataMapkey = this.mImpl.queryMapkey(nonDataCbsSimInfo);
            if (CbsUtils.DEBUG) {
                VSlog.d(TAG, "curMapkey:" + curMapkey + ", newDataMapkey:" + newDataMapkey + ", newNonDataMapkey:" + newNonDataMapkey);
            }
            if (!curMapkey.equals(newDataMapkey) && !curMapkey.equals(newNonDataMapkey)) {
                if (this.mImpl.isCustomizedSiminfo(dataCbsSimInfo)) {
                    this.mImpl.updateSimInfoAndTransition(dataCbsSimInfo);
                    this.mImpl.startCbsComponent(defDataMainCard);
                    return;
                } else if (CbsUtils.CONFIG_TRIGGER_STRATEGY == CbsUtils.STRATEGY_DEFAULT_DATA_CARD_PREFER && CbsUtils.isSimInsertinSlot(telephonyManager, nonDefDataMainCard - 1) && this.mImpl.isCustomizedSiminfo(nonDataCbsSimInfo)) {
                    this.mImpl.updateSimInfoAndTransition(nonDataCbsSimInfo);
                    this.mImpl.startCbsComponent(nonDefDataMainCard);
                    return;
                } else {
                    this.mImpl.updateSimInfoAndTransition(dataCbsSimInfo);
                    this.mImpl.startCbsComponent(defDataMainCard);
                    return;
                }
            }
            return;
        }
        if (!hasCustomized && CbsUtils.SIMTRIGGER_COTA) {
            this.mImpl.clearUiNotify();
            this.mHelper.startCotaService();
        }
    }

    /* renamed from: com.vivo.services.vgc.cbs.VivoCbsService$1, reason: invalid class name */
    class AnonymousClass1 extends BroadcastReceiver {
        private Runnable mStartActivity = new Runnable() { // from class: com.vivo.services.vgc.cbs.VivoCbsService.1.1
            @Override // java.lang.Runnable
            public void run() {
                try {
                    if (VivoCbsService.this.mIccState.contains("LOADED")) {
                        VivoCbsService.this.checkIfNeedtoStartDialog();
                    }
                } catch (Exception e) {
                    if (CbsUtils.DEBUG) {
                        VSlog.d(VivoCbsService.TAG, "checkIfNeedtoStartDialog exception");
                    }
                }
            }
        };

        AnonymousClass1() {
        }

        private void showVgcCbsDialog(int delayMs) {
            Handler handler = VivoCbsService.this.mImpl.getHandler();
            handler.removeCallbacks(this.mStartActivity);
            handler.postDelayed(this.mStartActivity, delayMs);
        }

        private void onReceiveBroadcast(final Intent intent) {
            VivoCbsService.this.mImpl.getHandler().post(new Runnable() { // from class: com.vivo.services.vgc.cbs.VivoCbsService$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onReceiveBroadcast$0(intent);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReceiveBroadcast$0(Intent intent) {
            String action = intent.getAction();
            if (CbsUtils.DEBUG) {
                VSlog.d(VivoCbsService.TAG, "onReceive, action = " + action);
            }
            if (!VivoCbsService.this.inMainSystem) {
                return;
            }
            if (!"android.intent.action.SIM_STATE_CHANGED".equals(action)) {
                if ("android.intent.action.ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED".equals(action)) {
                    int defDataSubId = SubscriptionManager.getDefaultDataSubscriptionId();
                    int defDataPhoneId = SubscriptionManager.getPhoneId(defDataSubId);
                    if (CbsUtils.DEBUG) {
                        VSlog.d(VivoCbsService.TAG, "ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED defDataSubId:" + defDataSubId + ", defDataPhoneId:" + defDataPhoneId);
                    }
                    if (!SubscriptionManager.isValidSubscriptionId(defDataSubId) || !SubscriptionManager.isValidPhoneId(defDataPhoneId)) {
                        VivoCbsService.this.mImpl.clearUiNotify();
                        return;
                    } else {
                        if (SubscriptionManager.isValidPhoneId(defDataPhoneId) && ((String) VivoCbsService.this.mIccState.get(defDataPhoneId)).equals("LOADED")) {
                            VivoCbsService.this.mMode = 1;
                            showVgcCbsDialog(3000);
                            return;
                        }
                        return;
                    }
                }
                if (VivoCbsServiceImpl.ACTION_NOTIF_CLICK.equals(action) && SubscriptionManager.getDefaultDataSubscriptionId() != -1) {
                    VivoCbsService.this.mImpl.clearUiNotify();
                    showVgcCbsDialog(500);
                    return;
                }
                return;
            }
            String stateExtra = intent.getStringExtra("ss");
            int subId = intent.getIntExtra("android.telephony.extra.SUBSCRIPTION_INDEX", -1);
            int phoneId = intent.getIntExtra("phone", -1);
            Bundle data = new Bundle();
            if (CbsUtils.DEBUG) {
                VSlog.d(VivoCbsService.TAG, "onReceive, subid=" + subId + ", slotId=" + SubscriptionManager.getSlotIndex(subId) + ", phoneId=" + phoneId + ", stateExtra=" + stateExtra);
            }
            VivoCbsService.this.mIccState.set(phoneId == -1 ? 0 : phoneId, stateExtra);
            if ("ABSENT".equals(stateExtra)) {
                if (SubscriptionManager.isValidPhoneId(phoneId) && !TextUtils.isEmpty(VivoCbsService.this.mMapkeyArray[phoneId])) {
                    data.putInt("state", 0);
                    data.putString("mapkey", VivoCbsService.this.mMapkeyArray[phoneId]);
                    data.putInt("subId", VivoCbsService.this.mSubIdArray[phoneId]);
                    VivoCbsService.this.mMapkeyArray[phoneId] = "";
                    VivoCbsService.this.mSubIdArray[phoneId] = subId;
                }
                TelephonyManager telephonyManager = (TelephonyManager) VivoCbsService.this.mContext.getSystemService("phone");
                if (!CbsUtils.isSimInsertinSlot(telephonyManager, 0) && !CbsUtils.isSimInsertinSlot(telephonyManager, 1)) {
                    VivoCbsService.this.mImpl.clearUiNotify();
                }
            } else if ("LOADED".equals(stateExtra)) {
                String mapkey = VivoCbsService.this.mImpl.queryMapkey(MiscHelper.getCbsSimInfo(VivoCbsService.this.mContext, subId, VivoCbsService.this.mMode));
                data.putString("mapkey", mapkey);
                data.putInt("state", 1);
                data.putInt("subId", subId);
                VivoCbsService.this.mMapkeyArray[phoneId] = mapkey;
                VivoCbsService.this.mSubIdArray[phoneId] = subId;
                VivoCbsService.this.mMode = 1;
                showVgcCbsDialog(3000);
            }
            if (SubscriptionManager.isValidPhoneId(phoneId) && data.containsKey("state")) {
                data.putInt("slotId", phoneId);
                Handler handler = VivoCbsService.this.mImpl.getHandler();
                handler.removeMessages(7, Integer.valueOf(phoneId));
                Message msg = handler.obtainMessage(7, Integer.valueOf(phoneId));
                msg.setData(data);
                handler.sendMessageDelayed(msg, 3000L);
            }
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            onReceiveBroadcast(intent);
        }
    }
}
