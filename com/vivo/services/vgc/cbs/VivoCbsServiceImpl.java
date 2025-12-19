package com.vivo.services.vgc.cbs;

import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationChannelGroup;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManagerInternal;
import android.content.res.Resources;
import android.os.Build;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;
import com.android.internal.app.LocalePicker;
import com.android.internal.util.DumpUtils;
import com.android.server.LocalServices;
import com.android.server.ServiceThread;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.common.config.LcmContext;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.vgc.VivoVgcService;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.xmlpull.v1.XmlPullParserException;
import vivo.app.vgc.IVgcBootPhaseListener;
import vivo.app.vgc.IVivoCbsService;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoCbsServiceImpl extends IVivoCbsService.Stub {
    public static final String ACTION_NOTIF_CLICK = "vgc_cbs_notif_click";
    private static final String CHANNEL_GROUP_ID = "com.vivo.services.vgc";
    private static final String CHANNEL_ID = "cbs_cust_res_notify";
    public static final int MSG_ACTION_HANDLE_CUSTOMIZE = 8;
    public static final int MSG_ACTION_MAPKEY_CHANGED = 7;
    public static final int MSG_ACTION_REBOOT = 6;
    public static final int MSG_UI_DISMISS_DIALOG = 3;
    public static final int MSG_UI_INIT_VIEW = 1;
    public static final int MSG_UI_REMOVE_NOTIFICATION = 5;
    public static final int MSG_UI_SHOW_DIALOG = 2;
    public static final int MSG_UI_SHOW_NOTIFICATION = 4;
    private static final int NOTIFICATION_ID = 1;
    private static final int SET_BOOTPHASE_LISTENER_FAIL = -1;
    private static final int SIM_TRIGGER_DIALOG_STYLE_DEFAULT = 0;
    private static final int SIM_TRIGGER_DIALOG_STYLE_REBOOT_LATER = 1;
    private static final int SIM_TRIGGER_DIALOG_STYLE_REBOOT_ONLY = 2;
    private static final String TAG = CbsUtils.TAG;
    AlertDialog mCbsDialog;
    private CbsSettings mCbsSettings;
    private Context mContext;
    private CbsSimInfo mCurrentSimInfo;
    View mDlgLayout;
    ExecutorService mExeService;
    private Handler mHandler;
    MiscHelper mHelper;
    private ServiceThread mMainThread;
    TextView mMsgTextView;
    Notification mNotification;
    NotificationManager mNotificationManager;
    boolean mNotificationShowing;
    CheckBox mRebootChkbox;
    private int mSimTriggerDialogStyle;
    private boolean mSimTriggerInstallApkEnable;
    private List<String> mSimTriggerMapkeys;
    protected boolean mSimTriggerRetriggerableEnabled;
    private boolean mSimTriggerWithDialog;
    private VivoVgcService mVgcService;
    private int mTransition = 0;
    private List<String> mTempChangeModule = new ArrayList();
    private String mDisplayCustomizedSimSlot = "";
    private boolean isVos = "vos".equals(FtBuild.getOsName());
    private List<IVgcBootPhaseListener> mBootPhaseList = new ArrayList();

    public VivoCbsServiceImpl(Context context) throws XmlPullParserException, IOException {
        this.mSimTriggerDialogStyle = 0;
        if (CbsUtils.DEBUG) {
            VSlog.i(TAG, "VivoCbsServiceImpl create");
        }
        this.mContext = context;
        this.mMainThread = new ServiceThread(TAG, -2, true);
        this.mMainThread.start();
        this.mHandler = new CbsHandler(this.mMainThread.getLooper());
        this.mVgcService = VivoVgcService.getInstance(this.mContext);
        this.mNotificationManager = (NotificationManager) this.mContext.getSystemService("notification");
        this.mNotificationShowing = false;
        this.mCbsSettings = new CbsSettings(this.mHandler);
        this.mCurrentSimInfo = new CbsSimInfo();
        this.mExeService = Executors.newCachedThreadPool();
        List<String> simInfoList = this.mVgcService.getFileList("vgc_cbs_carrier_siminfo_path", CbsUtils.defSimInfoList);
        this.mCbsSettings.loadSettings(simInfoList);
        initTransition();
        this.mSimTriggerRetriggerableEnabled = this.mVgcService.getBool("vgc_sim_trigger_retrigger_enable", false);
        this.mSimTriggerWithDialog = this.mVgcService.getBool("vgc_sim_trigger_with_dialog", true);
        this.mSimTriggerDialogStyle = this.mVgcService.getInt("vgc_sim_trigger_dialog_style", 0);
        this.mSimTriggerInstallApkEnable = this.mVgcService.getBool("vgc_sim_trigger_preinstallapk_enable", true);
        this.mSimTriggerMapkeys = this.mVgcService.getStringList("vgc_cbs_sim_trigger_mapkeys", null);
        if (this.mSimTriggerMapkeys == null) {
            this.mSimTriggerMapkeys = this.mCbsSettings.getSimTriggerMapkeys();
        }
    }

    public void setHelperHandle(MiscHelper helper) {
        this.mHelper = helper;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getNewState() {
        int cardType = this.mCurrentSimInfo != null ? this.mCurrentSimInfo.getCardType() : CbsSimInfo.CARDTYPE_NO_CARD;
        if (cardType == CbsSimInfo.CARDTYPE_MAIN_OP) {
            return 2;
        }
        if (cardType == CbsSimInfo.CARDTYPE_SUB_OP) {
            return 3;
        }
        return 1;
    }

    private synchronized void initTransition() {
        if (CbsUtils.DEBUG) {
            VSlog.d(TAG, "...init transition...");
        }
        this.mTransition = 0;
        int currentState = this.mCbsSettings.getCurrentState();
        int newState = getNewState();
        if (CbsUtils.DEBUG) {
            VSlog.d(TAG, "currentState=" + currentState + ", newState=" + newState);
        }
        switch (currentState) {
            case 0:
            case 4:
            case 5:
                if (newState == 1) {
                    this.mTransition = 1;
                    break;
                } else if (newState == 2) {
                    this.mTransition = 2;
                    break;
                } else if (newState == 3) {
                    this.mTransition = 6;
                    break;
                }
                break;
            case 1:
                if (newState == 2) {
                    this.mTransition = 3;
                    break;
                } else if (newState == 3) {
                    this.mTransition = 7;
                    break;
                } else if (newState == 1) {
                    this.mTransition = 1;
                    break;
                }
                break;
            case 2:
            case 3:
                if (this.mSimTriggerRetriggerableEnabled) {
                    if (newState == 2 || newState == 3) {
                        this.mTransition = 4;
                        break;
                    } else if (newState == 1) {
                        this.mTransition = 5;
                        break;
                    }
                }
                break;
        }
        if (CbsUtils.DEBUG) {
            VSlog.d(TAG, "...transition=" + this.mTransition);
        }
    }

    private void initView() {
        this.mHandler.sendEmptyMessage(1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initNotificationLocked() throws Resources.NotFoundException {
        String title = this.mContext.getResources().getString(51250489);
        String message = this.mContext.getResources().getString(51250487);
        if (this.mSimTriggerDialogStyle == 1) {
            title = String.format(this.mContext.getResources().getString(51250490), this.mCurrentSimInfo.getCarrierName());
            message = String.format(this.mContext.getResources().getString(51250488), this.mDisplayCustomizedSimSlot);
        }
        Intent intentClick = new Intent();
        intentClick.setAction(ACTION_NOTIF_CLICK);
        intentClick.putExtra(CHANNEL_ID, 1);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this.mContext, 0, intentClick, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        Notification.Builder builder = new Notification.Builder(this.mContext, CHANNEL_ID).setSmallIcon(50464084).setContentTitle(title).setContentText(message).setPriority(1000).setAutoCancel(true).setContentIntent(pendingIntent).setDefaults(0).setOngoing(true);
        this.mNotification = builder.build();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initDialogLocked() {
        LayoutInflater inflater = LayoutInflater.from(this.mContext);
        this.mDlgLayout = inflater.inflate(this.isVos ? 50528585 : 50528584, (ViewGroup) null);
        this.mRebootChkbox = (CheckBox) this.mDlgLayout.findViewById(51184139);
        this.mMsgTextView = (TextView) this.mDlgLayout.findViewById(51184140);
        this.mCbsDialog = new AlertDialog.Builder(this.mContext, this.isVos ? -1 : 51314792).setTitle(51250489).setView(this.mDlgLayout).setCancelable(false).setPositiveButton(51250480, new DialogInterface.OnClickListener() { // from class: com.vivo.services.vgc.cbs.VivoCbsServiceImpl.2
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int which) {
                VivoCbsServiceImpl.this.writeUpdatedSettings(true);
                VivoCbsServiceImpl.this.setCurrentState(VivoCbsServiceImpl.this.getNewState());
                if (VivoCbsServiceImpl.this.mRebootChkbox.isChecked()) {
                    VivoCbsServiceImpl.this.mHandler.sendEmptyMessageDelayed(6, 1500L);
                } else {
                    VivoCbsServiceImpl.this.sendUpdatedBroadcast();
                }
            }
        }).setNegativeButton(51250482, new DialogInterface.OnClickListener() { // from class: com.vivo.services.vgc.cbs.VivoCbsServiceImpl.1
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int which) {
                if (!VivoCbsServiceImpl.this.mSimTriggerRetriggerableEnabled) {
                    VivoCbsServiceImpl.this.setCurrentState(1);
                }
                VivoCbsServiceImpl.this.mHandler.sendEmptyMessage(4);
            }
        }).create();
        this.mCbsDialog.getWindow().setType(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
    }

    @Deprecated
    public boolean isModuleNeedChange(String moduleId) {
        return true;
    }

    @Deprecated
    public void moduleChangeComplete(String moduleId) {
    }

    public String getRemotePostCustVersion() {
        String RPCV = SystemProperties.get("persist.product.carrier.name", "");
        return RPCV;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:17:0x0048  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void setParam(java.lang.String r4, android.os.Bundle r5) {
        /*
            r3 = this;
            boolean r0 = com.vivo.services.vgc.cbs.CbsUtils.DEBUG
            if (r0 == 0) goto L27
            java.lang.String r0 = com.vivo.services.vgc.cbs.VivoCbsServiceImpl.TAG
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r2 = "setParam name="
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.StringBuilder r1 = r1.append(r4)
            java.lang.String r2 = ", param="
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.StringBuilder r1 = r1.append(r5)
            java.lang.String r1 = r1.toString()
            vivo.util.VSlog.d(r0, r1)
        L27:
            if (r4 == 0) goto L7a
            if (r5 != 0) goto L2c
            goto L7a
        L2c:
            int r0 = r4.hashCode()
            switch(r0) {
                case 79350: goto L3e;
                case 2074585: goto L34;
                default: goto L33;
            }
        L33:
            goto L48
        L34:
            java.lang.String r0 = "COTA"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L33
            r0 = 0
            goto L49
        L3e:
            java.lang.String r0 = "PMS"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L33
            r0 = 1
            goto L49
        L48:
            r0 = -1
        L49:
            switch(r0) {
                case 0: goto L70;
                case 1: goto L6a;
                default: goto L4c;
            }
        L4c:
            boolean r0 = com.vivo.services.vgc.cbs.CbsUtils.DEBUG
            if (r0 == 0) goto L79
            java.lang.String r0 = com.vivo.services.vgc.cbs.VivoCbsServiceImpl.TAG
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r2 = "setParam, unknow name="
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.StringBuilder r1 = r1.append(r4)
            java.lang.String r1 = r1.toString()
            vivo.util.VSlog.v(r0, r1)
            goto L79
        L6a:
            com.vivo.services.vgc.cbs.MiscHelper r0 = r3.mHelper
            r0.handlePMSSetParam(r5)
            goto L79
        L70:
            boolean r0 = com.vivo.services.vgc.cbs.CbsUtils.SIMTRIGGER_LOCAL_CBS
            if (r0 != 0) goto L79
            com.vivo.services.vgc.cbs.MiscHelper r0 = r3.mHelper
            r0.handleCotaSetParam(r5)
        L79:
            return
        L7a:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vgc.cbs.VivoCbsServiceImpl.setParam(java.lang.String, android.os.Bundle):void");
    }

    public Bundle getParam(String name, Bundle extParam) {
        char c;
        if (CbsUtils.DEBUG) {
            VSlog.d(TAG, "getParam name=" + name + ", param=" + extParam);
        }
        Bundle reply = new Bundle();
        if (name == null || extParam == null) {
            return reply;
        }
        switch (name.hashCode()) {
            case 2074585:
                if (name.equals("COTA")) {
                    c = 0;
                    break;
                }
            default:
                c = 65535;
                break;
        }
        switch (c) {
            case 0:
                return this.mHelper.handleCotaGetParam(extParam);
            default:
                if (CbsUtils.DEBUG) {
                    VSlog.v(TAG, "getParam, unknow name=" + name);
                    return reply;
                }
                return reply;
        }
    }

    public boolean hasParam(String name, Bundle extParam) {
        return false;
    }

    public Handler getHandler() {
        return this.mHandler;
    }

    public int getSimCardFlag() {
        return this.mCbsSettings.getSimCardFlag();
    }

    public synchronized int getTransition() {
        return this.mTransition;
    }

    public void updateResourceByMainCard(boolean isUpdate) {
        if (CbsUtils.DEBUG) {
            VSlog.v(TAG, "updateResourceByMainCard isUpdate:" + isUpdate);
        }
        if (isUpdate) {
            writeUpdatedSettings(true);
            sendUpdatedBroadcast();
        }
    }

    public void writeUpdatedSettings(boolean writeCBSProp) {
        if (this.mCurrentSimInfo != null) {
            this.mCbsSettings.setPropValue(CbsSettings.KEY_PREV_MCCMNC, this.mCurrentSimInfo.getMccMnc());
            this.mCbsSettings.setPropValue(CbsSettings.KEY_PREV_GID1, this.mCurrentSimInfo.getGid1());
            this.mCbsSettings.setPropValue(CbsSettings.KEY_PREV_GID2, this.mCurrentSimInfo.getGid2());
            this.mCbsSettings.setPropValue(CbsSettings.KEY_PREV_SPN, this.mCurrentSimInfo.getSpn());
            this.mCbsSettings.setPropValue(CbsSettings.KEY_PREV_ICCID, this.mCurrentSimInfo.getIccid());
            this.mCbsSettings.setPropValue(CbsSettings.KEY_PREV_IMSI, this.mCurrentSimInfo.getImsi());
            this.mCbsSettings.setPropValue("map_key", this.mCurrentSimInfo.getMapKey());
            if (writeCBSProp) {
                SystemProperties.set("persist.product.carrier.name", this.mCurrentSimInfo.getMapKey());
            }
        }
    }

    public void vgcUpdate() {
        VivoVgcService.getInstance(this.mContext).updateVgcRes(null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendUpdatedBroadcast() {
        VivoVgcService.getInstance(this.mContext).updateVgcRes(new Runnable() { // from class: com.vivo.services.vgc.cbs.VivoCbsServiceImpl.3
            @Override // java.lang.Runnable
            public void run() throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
                VivoCbsServiceImpl.this.handleAppInstallBySim();
                VivoCbsServiceImpl.this.sendCBSBroadcast();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleAppInstallBySim() throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
        if (!this.mSimTriggerInstallApkEnable) {
            if (CbsUtils.DEBUG) {
                VSlog.d(TAG, "handleAppInstallBySim is not run");
                return;
            }
            return;
        }
        PackageManagerInternal packageManagerInt = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
        try {
            Method installVgcSimApps = PackageManagerInternal.class.getDeclaredMethod("installVgcSimApps", new Class[0]);
            installVgcSimApps.setAccessible(true);
            installVgcSimApps.invoke(packageManagerInt, new Object[0]);
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (CbsUtils.DEBUG) {
            VSlog.d(TAG, "handleAppInstallBySim Has run to completion");
        }
    }

    public void sendCBSBroadcast() {
        Intent intent = new Intent("vivo.intent.action.CBS_UPDATE_RES");
        intent.addFlags(285212672);
        this.mContext.sendBroadcastAsUser(intent, UserHandle.CURRENT, null);
        if (CbsUtils.DEBUG) {
            VSlog.e(TAG, "sendBroadcast intent:" + intent.getAction());
        }
    }

    public void saveImmediately() throws IOException {
        this.mCbsSettings.saveImmediately();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateMapkeyResource(final int slotId, final int subId, final int state, final String mapkey) {
        if (!TextUtils.isEmpty(mapkey)) {
            this.mVgcService.updateVgcRes(slotId, state, mapkey, new Runnable() { // from class: com.vivo.services.vgc.cbs.VivoCbsServiceImpl.4
                @Override // java.lang.Runnable
                public void run() {
                    Intent intent = new Intent("vivo.intent.action.MAPKEY_CHANGED");
                    intent.putExtra("slotId", slotId);
                    intent.putExtra("subId", subId);
                    intent.putExtra("state", state);
                    intent.putExtra("mapkey", mapkey);
                    intent.addFlags(285212672);
                    VivoCbsServiceImpl.this.mContext.sendBroadcastAsUser(intent, UserHandle.CURRENT);
                    if (CbsUtils.DEBUG) {
                        VSlog.i(VivoCbsServiceImpl.TAG, "updateMapkeyResource intent:" + intent);
                        VSlog.d(VivoCbsServiceImpl.TAG, "updateMapkeyResource mapkey=" + mapkey + ", slotId=" + slotId + ", subId=" + subId + ", state=" + state);
                    }
                }
            });
        }
    }

    void onBootPhase(int phase) {
        switch (phase) {
            case 100:
            case ProcessList.NORMAL_PROTECT_PROCESS_ADJ /* 480 */:
            case 500:
            case 520:
            default:
                return;
            case 550:
                setDefLanguage();
                break;
            case 600:
            case 1000:
                break;
        }
        callbackBootPhase(phase);
    }

    public synchronized int setOnBootPhaseListener(IVgcBootPhaseListener listener) {
        if (listener == null) {
            return -1;
        }
        this.mBootPhaseList.add(listener);
        return this.mBootPhaseList.size();
    }

    private synchronized void callbackBootPhase(final int phase) {
        final Iterator it = this.mBootPhaseList.iterator();
        while (it.hasNext()) {
            final IVgcBootPhaseListener listener = it.next();
            this.mExeService.execute(new Runnable() { // from class: com.vivo.services.vgc.cbs.VivoCbsServiceImpl.5
                @Override // java.lang.Runnable
                public void run() {
                    try {
                        listener.onBootPhase(phase);
                        if (phase == 1000) {
                            it.remove();
                        }
                    } catch (Throwable e) {
                        VSlog.e(VivoCbsServiceImpl.TAG, "listener.onBootPhase error, phase=" + phase);
                        e.printStackTrace();
                    }
                }
            });
        }
    }

    private void setDefLanguage() {
        boolean userSetupCompleted = Settings.Secure.getInt(this.mContext.getContentResolver(), "user_setup_complete", 0) == 1;
        String strLocal = VivoVgcService.getInstance(this.mContext).getString("setupwizard_default_language", null);
        String strRegion = VivoVgcService.getInstance(this.mContext).getString("settings_default_region", null);
        boolean vgcChangeLanguage = false;
        String iccid = CbsUtils.getDiscern();
        ContentValues languageMap = VivoVgcService.getInstance(this.mContext).getContentValues("VGC_iccid_language_map", null);
        if (languageMap != null && iccid != null && !iccid.trim().isEmpty() && iccid.length() >= 5) {
            vgcChangeLanguage = languageMap.containsKey(iccid.substring(2, 3)) || languageMap.containsKey(iccid.substring(2, 4)) || languageMap.containsKey(iccid.substring(2, 5));
        }
        if (strRegion != null && vgcChangeLanguage) {
            vgcChangeLanguage = VivoVgcService.getInstance(this.mContext).getStringList("vgc_region_limit_list", new ArrayList()).contains(strRegion);
        }
        if (!userSetupCompleted && strLocal != null && vgcChangeLanguage) {
            String[] temp = strLocal.split("_");
            String str = "";
            String language = (temp.length < 1 || temp[0] == null) ? "" : temp[0];
            if (temp.length >= 2 && temp[1] != null) {
                str = temp[1];
            }
            String country = str;
            if (CbsUtils.DEBUG) {
                VSlog.i(TAG, "setDefLanguage to " + strLocal);
            }
            Locale simCardlanguage = new Locale(language, country);
            LocalePicker.updateLocale(simCardlanguage);
        }
    }

    public void setCurrentState(int state) {
        if (CbsUtils.DEBUG) {
            VSlog.v(TAG, "setCurrentState(): " + state);
        }
        this.mCbsSettings.setCurrentState(state);
    }

    protected void setSettingPropValue(String name, String value) {
        this.mCbsSettings.setPropValue(name, value);
    }

    protected void setSettingPropValue(String name, int value) {
        this.mCbsSettings.setPropValue(name, value);
    }

    protected String getSettingPropValue(String name, String value) {
        return this.mCbsSettings.getPropValue(name, value);
    }

    protected int getSettingPropValue(String name, int value) {
        return this.mCbsSettings.getPropValue(name, value);
    }

    public int getCurrentState() {
        return this.mCbsSettings.getCurrentState();
    }

    public boolean isCustomizedSiminfo(CbsSimInfo simInfo) {
        String mapkey = queryMapkey(simInfo);
        File mapkeyDir = new File(CbsUtils.CARRIER_DIR, mapkey);
        File projectMapkeyDir = new File(CbsUtils.CARRIER_PROJECT_DIR, mapkey);
        boolean exist = (mapkeyDir.isDirectory() && mapkeyDir.exists()) || (projectMapkeyDir.isDirectory() && projectMapkeyDir.exists());
        return !TextUtils.isEmpty(mapkey) && this.mSimTriggerMapkeys.contains(mapkey) && exist;
    }

    public String queryMapkey(CbsSimInfo simInfo) {
        CbsSimInfo mapSimInfo = this.mCbsSettings.getMapSimInfo(simInfo);
        return mapSimInfo.getMapKey();
    }

    public CbsSimInfo getMapSimInfo(CbsSimInfo simInfo) {
        return this.mCbsSettings.getMapSimInfo(simInfo);
    }

    public void updateSimInfo(CbsSimInfo simInfo) {
        this.mCurrentSimInfo = simInfo;
    }

    public void updateSimInfoAndTransition(CbsSimInfo originalSimInfo) {
        CbsSimInfo mapSimInfo = this.mCbsSettings.getMapSimInfo(originalSimInfo);
        if (CbsUtils.DEBUG) {
            VSlog.i(TAG, "mCurrentSimInfo change from " + this.mCurrentSimInfo + " to " + mapSimInfo);
        }
        this.mCurrentSimInfo = mapSimInfo;
        initTransition();
    }

    public void startCbsComponent(int maincard) {
        synchronized (this) {
            if (CbsUtils.DEBUG) {
                VSlog.d(TAG, "startCbsComponent maincard = " + maincard + " getTransition()==" + getTransition());
            }
            if (getTransition() > 1 && !notifyUiExist()) {
                if (this.mSimTriggerWithDialog) {
                    Message msg = this.mHandler.obtainMessage(2, maincard, 0);
                    this.mHandler.sendMessage(msg);
                } else {
                    this.mHandler.sendEmptyMessage(8);
                }
            } else if (getTransition() == 1) {
                setCurrentState(1);
                clearUiNotify();
            }
        }
    }

    public synchronized void clearUiNotify() {
        if (this.mCbsDialog != null && this.mCbsDialog.isShowing()) {
            this.mHandler.sendEmptyMessage(3);
        }
        if (this.mNotificationShowing) {
            this.mHandler.sendEmptyMessage(5);
        }
    }

    public boolean notifyUiExist() {
        return (this.mCbsDialog != null && this.mCbsDialog.isShowing()) || this.mNotificationShowing;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showNotification() throws Resources.NotFoundException {
        this.mNotificationShowing = true;
        String title = this.mContext.getResources().getString(51250489);
        if (this.mSimTriggerDialogStyle == 1) {
            title = String.format(this.mContext.getResources().getString(51250490), this.mCurrentSimInfo.getCarrierName());
        }
        this.mNotificationManager.createNotificationChannelGroup(new NotificationChannelGroup(CHANNEL_GROUP_ID, title));
        NotificationChannel notifChannel = new NotificationChannel(CHANNEL_ID, title, 4);
        notifChannel.setGroup(CHANNEL_GROUP_ID);
        this.mNotificationManager.createNotificationChannel(notifChannel);
        this.mNotificationManager.notify(1, this.mNotification);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeNotification() {
        this.mNotificationShowing = false;
        this.mNotificationManager.deleteNotificationChannel(CHANNEL_ID);
        this.mNotificationManager.deleteNotificationChannelGroup(CHANNEL_GROUP_ID);
        this.mNotificationManager.cancel(1);
    }

    public void updateNotification() {
        if (this.mNotificationShowing) {
            removeNotification();
            initNotificationLocked();
            showNotification();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    class CbsHandler extends Handler {
        public CbsHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            if (CbsUtils.DEBUG) {
                VSlog.d(VivoCbsServiceImpl.TAG, "handleMessage msg.what=" + msg.what);
            }
            synchronized (this) {
                switch (msg.what) {
                    case 1:
                        VivoCbsServiceImpl.this.initDialogLocked();
                        VivoCbsServiceImpl.this.initNotificationLocked();
                        break;
                    case 2:
                        if (!VivoCbsServiceImpl.this.notifyUiExist()) {
                            VivoCbsServiceImpl.this.initDialogLocked();
                            int maincard = msg.arg1;
                            TelephonyManager telephonyManager = (TelephonyManager) VivoCbsServiceImpl.this.mContext.getSystemService("phone");
                            boolean dualSimCardsInsert = telephonyManager.getPhoneCount() == 2 && CbsUtils.isSimInsertinSlot(telephonyManager, 0) && CbsUtils.isSimInsertinSlot(telephonyManager, 1);
                            VivoCbsServiceImpl.this.mMsgTextView.setText(String.format(VivoCbsServiceImpl.this.mContext.getResources().getString(51250484), dualSimCardsInsert ? String.valueOf(maincard) : ""));
                            if (VivoCbsServiceImpl.this.mSimTriggerDialogStyle == 1) {
                                VivoCbsServiceImpl.this.mDisplayCustomizedSimSlot = dualSimCardsInsert ? String.valueOf(maincard) : "";
                                VivoCbsServiceImpl.this.mMsgTextView.setText(String.format(VivoCbsServiceImpl.this.mContext.getResources().getString(51250485), VivoCbsServiceImpl.this.mDisplayCustomizedSimSlot, VivoCbsServiceImpl.this.mDisplayCustomizedSimSlot));
                                VivoCbsServiceImpl.this.mRebootChkbox.setVisibility(8);
                                VivoCbsServiceImpl.this.mCbsDialog.setTitle(String.format(VivoCbsServiceImpl.this.mContext.getResources().getString(51250490), VivoCbsServiceImpl.this.mCurrentSimInfo.getCarrierName()));
                                VivoCbsServiceImpl.this.mCbsDialog.setButton(-1, VivoCbsServiceImpl.this.mContext.getText(51250481), new DialogInterface.OnClickListener() { // from class: com.vivo.services.vgc.cbs.VivoCbsServiceImpl.CbsHandler.1
                                    @Override // android.content.DialogInterface.OnClickListener
                                    public void onClick(DialogInterface dialog, int which) {
                                        VivoCbsServiceImpl.this.writeUpdatedSettings(true);
                                        VivoCbsServiceImpl.this.setCurrentState(VivoCbsServiceImpl.this.getNewState());
                                        VivoCbsServiceImpl.this.mHandler.sendEmptyMessageDelayed(6, 1500L);
                                    }
                                });
                                VivoCbsServiceImpl.this.mCbsDialog.setButton(-2, VivoCbsServiceImpl.this.mContext.getText(51250483), new DialogInterface.OnClickListener() { // from class: com.vivo.services.vgc.cbs.VivoCbsServiceImpl.CbsHandler.2
                                    @Override // android.content.DialogInterface.OnClickListener
                                    public void onClick(DialogInterface dialog, int which) {
                                        if (!VivoCbsServiceImpl.this.mSimTriggerRetriggerableEnabled) {
                                            VivoCbsServiceImpl.this.setCurrentState(1);
                                        }
                                        VivoCbsServiceImpl.this.mHandler.sendEmptyMessage(4);
                                    }
                                });
                            } else if (VivoCbsServiceImpl.this.mSimTriggerDialogStyle == 2) {
                                VivoCbsServiceImpl.this.mMsgTextView.setText(51250486);
                                VivoCbsServiceImpl.this.mRebootChkbox.setVisibility(8);
                                VivoCbsServiceImpl.this.mCbsDialog.setTitle(51250491);
                                VivoCbsServiceImpl.this.mCbsDialog.setButton(-1, VivoCbsServiceImpl.this.mContext.getText(51250480), new DialogInterface.OnClickListener() { // from class: com.vivo.services.vgc.cbs.VivoCbsServiceImpl$CbsHandler$$ExternalSyntheticLambda0
                                    @Override // android.content.DialogInterface.OnClickListener
                                    public final void onClick(DialogInterface dialogInterface, int i) {
                                        this.f$0.lambda$handleMessage$0(dialogInterface, i);
                                    }
                                });
                            }
                            VivoCbsServiceImpl.this.mCbsDialog.show();
                            if (VivoCbsServiceImpl.this.mSimTriggerDialogStyle == 2) {
                                VivoCbsServiceImpl.this.mCbsDialog.getButton(-1).setAllCaps(true);
                                VivoCbsServiceImpl.this.mCbsDialog.getButton(-2).setVisibility(8);
                                break;
                            } else {
                                VivoCbsServiceImpl.this.mCbsDialog.getButton(-1).setAllCaps(false);
                                VivoCbsServiceImpl.this.mCbsDialog.getButton(-2).setAllCaps(false);
                                break;
                            }
                        } else {
                            return;
                        }
                        break;
                    case 3:
                        VivoCbsServiceImpl.this.mCbsDialog.dismiss();
                        break;
                    case 4:
                        VivoCbsServiceImpl.this.initNotificationLocked();
                        VivoCbsServiceImpl.this.showNotification();
                        break;
                    case 5:
                        VivoCbsServiceImpl.this.removeNotification();
                        break;
                    case 6:
                        Intent rebootIntent = new Intent("android.intent.action.REBOOT");
                        rebootIntent.putExtra("nowait", 1);
                        rebootIntent.putExtra("interval", 1);
                        rebootIntent.putExtra("window", 0);
                        VivoCbsServiceImpl.this.mContext.sendBroadcast(rebootIntent);
                        break;
                    case 7:
                        Bundle data = msg.getData();
                        int slotId = data.getInt("slotId");
                        int subId = data.getInt("subId");
                        int state = data.getInt("state");
                        String mapkey = data.getString("mapkey", null);
                        VivoCbsServiceImpl.this.updateMapkeyResource(slotId, subId, state, mapkey);
                        break;
                    case 8:
                        VivoCbsServiceImpl.this.writeUpdatedSettings(true);
                        VivoCbsServiceImpl.this.setCurrentState(VivoCbsServiceImpl.this.getNewState());
                        VivoCbsServiceImpl.this.sendUpdatedBroadcast();
                        break;
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$handleMessage$0(DialogInterface dialog, int which) {
            VivoCbsServiceImpl.this.writeUpdatedSettings(true);
            VivoCbsServiceImpl.this.setCurrentState(VivoCbsServiceImpl.this.getNewState());
            VivoCbsServiceImpl.this.mHandler.sendEmptyMessageDelayed(6, 500L);
        }
    }

    private boolean isDebugMode() {
        return SystemProperties.getBoolean("sys.vusbd.root", false) || Build.IS_DEBUGGABLE;
    }

    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        boolean z;
        String mapKey;
        String mccmnc;
        String opt;
        if (!DumpUtils.checkDumpAndUsageStatsPermission(this.mContext, TAG, pw) || !isDebugMode()) {
            return;
        }
        if (0 < args.length && (opt = args[0]) != null && opt.length() > 0 && opt.charAt(0) == '-') {
            int i = 0 + 1;
            if ("-h".equals(opt)) {
                pw.println("vgc cbs service dump options:");
                pw.println("  [-h] [cmd] ...");
                pw.println("    -h: print this help");
                pw.println("  cmd may be one of:");
                pw.println("    debug state:print cbs sim info and settings info");
                pw.println("    debug sim_trigger [MAPKEY]: emulate sim trigger for debug");
                pw.println("           if MAPKEY not set, default is one of 26201V01 and 26201V02");
                pw.println("           eg: dumpsys cbs_service debug sim_trigger 26201V02");
                return;
            }
            pw.println("Unknown argument: " + opt + "; use \"dumpsys cbs_service -h\" for help");
            return;
        }
        if (args.length >= 2) {
            if (0 < args.length) {
                int opti = 0 + 1;
                String cmd = args[0];
                char c = 65535;
                switch (cmd.hashCode()) {
                    case 95458899:
                        if (cmd.equals(LcmContext.LCM_JSON_DEBUG_OBJ)) {
                            z = false;
                            break;
                        }
                    default:
                        z = -1;
                        break;
                }
                switch (z) {
                    case false:
                        int opti2 = opti + 1;
                        String subCmd = args[opti];
                        String cmdPara = null;
                        switch (subCmd.hashCode()) {
                            case -2090732976:
                                if (subCmd.equals("sim_trigger")) {
                                    c = 0;
                                    break;
                                }
                                break;
                            case 109757585:
                                if (subCmd.equals("state")) {
                                    c = 1;
                                    break;
                                }
                                break;
                        }
                        switch (c) {
                            case 0:
                                pw.println("start emulate sim-trigger, and update res, please wait");
                                if (opti2 < args.length) {
                                    cmdPara = args[opti2];
                                }
                                int cardType = CbsSimInfo.CARDTYPE_MAIN_OP;
                                String orig = SystemProperties.get("persist.product.carrier.name", "");
                                if (cmdPara != null) {
                                    mapKey = cmdPara;
                                    mccmnc = cmdPara.split("V")[0];
                                    if (orig.equals(mapKey)) {
                                        pw.println("WARNING:The mapKey is same as last one, you'd better set another one for debug. User -h for help");
                                    }
                                } else {
                                    mapKey = "26201V01";
                                    mccmnc = "26201";
                                    if (orig.equals("26201V01")) {
                                        mapKey = "26201V02";
                                    }
                                }
                                CbsSimInfo simInfo = new CbsSimInfo(mccmnc, "01", "", "Debug_Operator", "01234567890123456789", "012345678901234");
                                simInfo.setMapKey(mapKey);
                                simInfo.setCardType(cardType);
                                this.mCurrentSimInfo = simInfo;
                                boolean origSimTrigger = this.mSimTriggerWithDialog;
                                this.mSimTriggerWithDialog = true;
                                setCurrentState(1);
                                if (this.mNotificationShowing) {
                                    removeNotification();
                                }
                                initTransition();
                                startCbsComponent(1);
                                this.mSimTriggerWithDialog = origSimTrigger;
                                pw.println("finish sim-trigger");
                                break;
                            case 1:
                                StringBuilder sb = new StringBuilder(1024);
                                if (CbsUtils.DEBUG) {
                                    if (this.mCurrentSimInfo != null) {
                                        sb.append("mCurrentSimInfo: ").append(this.mCurrentSimInfo).append("\n");
                                    }
                                    sb.append("mTransition: ").append(getTransition()).append(", currentState=").append(getCurrentState()).append("\n");
                                    String prevMccMnc = this.mCbsSettings.getPropValue(CbsSettings.KEY_PREV_MCCMNC, "");
                                    String prevGid1 = this.mCbsSettings.getPropValue(CbsSettings.KEY_PREV_GID1, "");
                                    String prevGid2 = this.mCbsSettings.getPropValue(CbsSettings.KEY_PREV_GID2, "");
                                    String prevSpn = this.mCbsSettings.getPropValue(CbsSettings.KEY_PREV_SPN, "");
                                    String prevIccid = this.mCbsSettings.getPropValue(CbsSettings.KEY_PREV_ICCID, "");
                                    String prevImsi = this.mCbsSettings.getPropValue(CbsSettings.KEY_PREV_IMSI, "");
                                    CbsSimInfo cbsSimInfo = new CbsSimInfo(prevMccMnc, prevGid1, prevGid2, prevSpn, prevIccid, prevImsi);
                                    CbsSimInfo prevSimInfo = this.mCbsSettings.getMapSimInfo(cbsSimInfo);
                                    sb.append("mPrevSimInfo: ").append(prevSimInfo).append("\n");
                                    sb.append("SimCardFlag: ").append(getSimCardFlag()).append("\n");
                                    List<CbsSimInfo> carrierSimInfos = this.mCbsSettings.getCarrierSimInfos().getSimInfoList();
                                    if (carrierSimInfos != null) {
                                        sb.append("carrierSimInfos: ").append("\n");
                                        int i2 = 0;
                                        while (true) {
                                            String cmd2 = cmd;
                                            if (i2 < carrierSimInfos.size()) {
                                                sb.append("carrierSimInfos[" + i2 + "]:").append("\n").append(carrierSimInfos.get(i2)).append("\n");
                                                i2++;
                                                cmd = cmd2;
                                                subCmd = subCmd;
                                            }
                                        }
                                    }
                                }
                                pw.println(sb);
                                break;
                            default:
                                pw.println("Invalid arguments, use \"dumpsys cbs_service -h\" for help");
                                break;
                        }
                        break;
                    default:
                        pw.println("Invalid arguments, use \"dumpsys cbs_service -h\" for help");
                        break;
                }
                return;
            }
            return;
        }
        pw.println("Invalid arguments, use \"dumpsys cbs_service -h\" for help");
    }
}
