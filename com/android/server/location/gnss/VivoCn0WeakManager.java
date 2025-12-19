package com.android.server.location.gnss;

import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Resources;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.WorkSource;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.location.VivoLocConf;
import com.android.server.location.VivoLocThread;
import com.android.server.location.VivoLocationDebugPanel;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.UUID;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class VivoCn0WeakManager {
    private static final String ACTION_CLICK_NOTIFICATION = "com.vivo.location.ACTION_CLICK_NOTIFICATION";
    private static final String ACTION_REMOVE_NOTIFICATION = "com.vivo.location.ACTION_REMOVE_NOTIFICATION";
    private static final String CN0_WEAK_LABEL = "190604";
    private static final String DO_NOT_ALERT_ANYMORE = "persist.vivo.cn0weak.notshowagain";
    private static final String LOCTION_ID = "1906";
    private static final int MSG_CLICK_NOTIFICATION = 11;
    private static final int MSG_COLLECT_BIGDATA = 6;
    private static final int MSG_NETWORK_LOCATION_REPORT = 5;
    private static final int MSG_NEVER_SHOW_AGAIN = 8;
    private static final int MSG_REFRESH_CONFIG = 9;
    private static final int MSG_REMOVE_NOTIFICATION = 12;
    private static final int MSG_REPORT_LOCATION = 4;
    private static final int MSG_REPORT_SVSTATUS = 2;
    private static final int MSG_SET_INTENT_FILTER = 13;
    private static final int MSG_START_NAVIGATING = 1;
    private static final int MSG_START_NOTIFICATION = 10;
    private static final int MSG_STOP_NAVIGATING = 3;
    private static final int MSG_VIEW_LOCATION_HELP = 7;
    private static final String NOTIFICATION_CHANNEL_ID = "vivo_cn0weak_notify";
    private static final String TAG = "VivoCn0WeakManager";
    private String MDUrl;
    private boolean hasAppInList;
    private MyHandler mChargeHandler;
    private Context mContext;
    private LocationManager mLocationManager;
    private Notification.Builder mNotificationBuilder;
    private NotificationManager mNotificationManager;
    private Resources mResources;
    private Object mVCD;
    public static boolean DEBUG = false;
    protected static int mMaxCn0 = 0;
    protected static int mMaxSpeed = 0;
    protected static boolean mPopOut = false;
    protected static int mCountTime = 0;
    protected static boolean mMoreThanDisLimit = false;
    protected static int mDistanceSinceFist = 0;
    private static boolean DBG = true;
    private static boolean mCn0WeakManagerOn = false;
    private long mStartNaviTime = 0;
    private boolean mFirst = false;
    private Location mFirstNetLoc = null;
    private Location mLastNetLoc = null;
    private long mLastPopTime = 0;
    private int mCn0WeakDriveThreshold = 0;
    private int mCn0WeakWalkThreshold = 0;
    private boolean mIfPopAlert = false;
    private long mRequestTimeLimit = 0;
    private int mTimesLimit = 0;
    private int mAlertLimitDay = 0;
    private int mDistanceLimit = 0;
    private int mSpeedLimit = 0;
    private ArrayList<String> mCn0WeakPackageList = null;
    private boolean mCn0State = false;
    private boolean mNeverShowAgain = false;
    private int mViewHelp = 0;
    private long mStartNotification = 0;
    private long mClickNotification = 0;
    private long mRemoveNotification = 0;
    private long mStartNavigation = 0;
    private IntentReceiver mIntentReceiver = null;
    private DialogInterface.OnClickListener dialogListen = new DialogInterface.OnClickListener() { // from class: com.android.server.location.gnss.VivoCn0WeakManager.3
        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialog, int which) throws Resources.NotFoundException {
            switch (which) {
                case -2:
                    VivoCn0WeakManager.this.setNotificationVisible();
                    break;
                case -1:
                    try {
                        VivoCn0WeakManager.this.mChargeHandler.sendEmptyMessage(7);
                        Intent intent = new Intent("com.vivo.settings.action.LOCATION_HELP");
                        intent.setFlags(268435456);
                        VivoCn0WeakManager.this.mContext.startActivity(intent);
                        break;
                    } catch (Exception e) {
                        e.printStackTrace();
                        return;
                    }
                default:
                    VivoCn0WeakManager.this.setNotificationVisible();
                    break;
            }
        }
    };
    private LocationListener mPassiveLocationListener = new LocationListener() { // from class: com.android.server.location.gnss.VivoCn0WeakManager.4
        @Override // android.location.LocationListener
        public void onLocationChanged(Location location) {
            if (location.getProvider().equals("network")) {
                VivoCn0WeakManager.this.mChargeHandler.obtainMessage(5, 0, 1, location).sendToTarget();
            }
        }

        @Override // android.location.LocationListener
        public void onStatusChanged(String provider, int status, Bundle extras) {
            if (VivoCn0WeakManager.DEBUG) {
                VLog.d(VivoCn0WeakManager.TAG, "onStatusChanged : provider" + provider + "status:" + status + "extras" + extras.toString());
            }
        }

        @Override // android.location.LocationListener
        public void onProviderEnabled(String provider) {
            if (VivoCn0WeakManager.DEBUG) {
                VLog.d(VivoCn0WeakManager.TAG, "onProviderEnabled : provider" + provider);
            }
        }

        @Override // android.location.LocationListener
        public void onProviderDisabled(String provider) {
            if (VivoCn0WeakManager.DEBUG) {
                VLog.d(VivoCn0WeakManager.TAG, "onProviderDisabled : provider" + provider);
            }
        }
    };

    public VivoCn0WeakManager(Context context) {
        this.mContext = null;
        this.mChargeHandler = null;
        this.mLocationManager = null;
        this.mVCD = null;
        this.hasAppInList = false;
        this.MDUrl = "";
        this.mContext = context;
        this.mLocationManager = (LocationManager) context.getSystemService("location");
        this.mVCD = getVCD(context);
        this.mChargeHandler = new MyHandler(VivoLocThread.getInstance().getBigdataLooper());
        this.hasAppInList = false;
        this.mChargeHandler.sendEmptyMessageDelayed(13, 0L);
        this.mNotificationManager = (NotificationManager) this.mContext.getSystemService("notification");
        this.mResources = this.mContext.getResources();
        VivoLocationDebugPanel.getInstance().addDebugStringCallback("Cn0 Weak Panel", new VivoLocationDebugPanel.DebugStringCallback() { // from class: com.android.server.location.gnss.VivoCn0WeakManager$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocationDebugPanel.DebugStringCallback
            public final String getDebugString() {
                return this.f$0.getDebugString();
            }
        });
        VivoLocConf.getInstance().registerListener(VivoLocConf.CN0_WEAK, new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.gnss.VivoCn0WeakManager$$ExternalSyntheticLambda1
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.parseCn0WeakConfig(contentValuesList);
            }
        });
        this.MDUrl = "https://bbs.vivo.com.cn/newbbs/thread/37143392";
        VLog.d(TAG, "reset the url for non-sc project");
    }

    private Object getVCD(Context context) {
        return null;
    }

    private class MyHandler extends Handler {
        public MyHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws Resources.NotFoundException {
            if (msg == null) {
            }
            switch (msg.what) {
                case 1:
                    if (VivoCn0WeakManager.DEBUG) {
                        VLog.d(VivoCn0WeakManager.TAG, "MSG_START_NAVIGATING");
                    }
                    VivoCn0WeakManager.this.mStartNaviTime = ((Long) msg.obj).longValue();
                    break;
                case 2:
                    if (VivoCn0WeakManager.DEBUG) {
                        VLog.d(VivoCn0WeakManager.TAG, "MSG_REPORT_SVSTATUS " + ((Integer) msg.obj).intValue() + " Max:" + VivoCn0WeakManager.mMaxCn0);
                    }
                    if (((Integer) msg.obj).intValue() > VivoCn0WeakManager.mMaxCn0) {
                        VivoCn0WeakManager.mMaxCn0 = ((Integer) msg.obj).intValue();
                    }
                    if (VivoCn0WeakManager.mMaxCn0 > 32) {
                        VivoCn0WeakManager.mCountTime = 0;
                        break;
                    }
                    break;
                case 3:
                    VivoCn0WeakManager.this.mFirst = true;
                    if (VivoCn0WeakManager.DEBUG) {
                        VLog.d(VivoCn0WeakManager.TAG, "MSG_STOP_NAVIGATING " + VivoCn0WeakManager.this.mStartNaviTime + " " + ((Long) msg.obj).longValue() + " " + VivoCn0WeakManager.this.mRequestTimeLimit);
                    }
                    if (((Long) msg.obj).longValue() - VivoCn0WeakManager.this.mStartNaviTime > VivoCn0WeakManager.this.mRequestTimeLimit && VivoCn0WeakManager.mMoreThanDisLimit) {
                        VivoCn0WeakManager.this.chargeIfPopOut();
                    }
                    VivoCn0WeakManager.mMaxCn0 = 0;
                    VivoCn0WeakManager.mMaxSpeed = 0;
                    VivoCn0WeakManager.mMoreThanDisLimit = false;
                    VivoCn0WeakManager.mDistanceSinceFist = 0;
                    break;
                case 4:
                    if (((Integer) msg.obj).intValue() > VivoCn0WeakManager.this.mSpeedLimit) {
                        VivoCn0WeakManager.mMaxSpeed = ((Integer) msg.obj).intValue();
                        break;
                    }
                    break;
                case 5:
                    Location location = (Location) msg.obj;
                    if (VivoCn0WeakManager.this.mFirst) {
                        VivoCn0WeakManager.this.mFirstNetLoc = location;
                        VivoCn0WeakManager.this.mLastNetLoc = location;
                        VivoCn0WeakManager.this.mFirst = false;
                    } else {
                        VivoCn0WeakManager.this.mLastNetLoc = location;
                    }
                    if (!VivoCn0WeakManager.this.mFirst && VivoCn0WeakManager.this.mFirstNetLoc != null && VivoCn0WeakManager.this.mLastNetLoc != null && ((int) VivoCn0WeakManager.this.mFirstNetLoc.distanceTo(VivoCn0WeakManager.this.mLastNetLoc)) >= VivoCn0WeakManager.this.mDistanceLimit) {
                        VivoCn0WeakManager.mMoreThanDisLimit = true;
                        VivoCn0WeakManager.mDistanceSinceFist = (int) VivoCn0WeakManager.this.mFirstNetLoc.distanceTo(VivoCn0WeakManager.this.mLastNetLoc);
                        VLog.i(VivoCn0WeakManager.TAG, "MSG_NETWORK_LOCATION_REPORT" + VivoCn0WeakManager.mDistanceSinceFist);
                        break;
                    }
                    break;
                case 6:
                    String buf = VivoCn0WeakManager.mPopOut + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoCn0WeakManager.mCountTime + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoCn0WeakManager.this.mNeverShowAgain + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoCn0WeakManager.this.mViewHelp + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoCn0WeakManager.this.mStartNavigation + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoCn0WeakManager.this.mStartNotification + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoCn0WeakManager.this.mClickNotification + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoCn0WeakManager.this.mRemoveNotification + "|" + VivoCn0WeakManager.this.mCn0WeakDriveThreshold + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoCn0WeakManager.this.mCn0WeakWalkThreshold + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoCn0WeakManager.this.mIfPopAlert;
                    VivoCn0WeakManager.this.collectBD(buf);
                    HashMap<String, String> params = new HashMap<>();
                    params.put("uuid", UUID.randomUUID().toString());
                    params.put("pop", String.valueOf(VivoCn0WeakManager.mPopOut));
                    params.put("count", String.valueOf(VivoCn0WeakManager.mCountTime));
                    params.put("never", String.valueOf(VivoCn0WeakManager.this.mNeverShowAgain));
                    params.put("view", String.valueOf(VivoCn0WeakManager.this.mNeverShowAgain));
                    params.put("start", String.valueOf(VivoCn0WeakManager.this.mStartNavigation));
                    params.put("startn", String.valueOf(VivoCn0WeakManager.this.mStartNotification));
                    params.put("clickn", String.valueOf(VivoCn0WeakManager.this.mClickNotification));
                    params.put("removen", String.valueOf(VivoCn0WeakManager.this.mRemoveNotification));
                    params.put("drivet", String.valueOf(VivoCn0WeakManager.this.mCn0WeakDriveThreshold));
                    params.put("walkt", String.valueOf(VivoCn0WeakManager.this.mCn0WeakWalkThreshold));
                    params.put("ifpop", String.valueOf(VivoCn0WeakManager.this.mIfPopAlert));
                    EventTransfer.getInstance().singleEvent("F500", "F500|10009", System.currentTimeMillis(), 0L, params);
                    VivoLocationDebugPanel.getInstance().reportVCode("F500|10009", params);
                    VivoCn0WeakManager.this.mStartNavigation = 0L;
                    VivoCn0WeakManager.this.mStartNotification = 0L;
                    VivoCn0WeakManager.this.mClickNotification = 0L;
                    VivoCn0WeakManager.this.mRemoveNotification = 0L;
                    VivoCn0WeakManager.mPopOut = false;
                    VivoCn0WeakManager.mCountTime = 0;
                    VivoCn0WeakManager.this.mViewHelp = 0;
                    break;
                case 7:
                    VivoCn0WeakManager.this.mViewHelp++;
                    VivoCn0WeakManager.this.mChargeHandler.sendEmptyMessage(6);
                    break;
                case 8:
                    VivoCn0WeakManager.this.mNeverShowAgain = true;
                    break;
                case 10:
                    VivoCn0WeakManager.this.mStartNotification = ((Long) msg.obj).longValue();
                    break;
                case 11:
                    VLog.d(VivoCn0WeakManager.TAG, "MSG_CLICK_NOTIFICATION");
                    try {
                        Intent helpIntent = new Intent("android.intent.action.VIEW", Uri.parse(VivoCn0WeakManager.this.MDUrl));
                        helpIntent.setFlags(268435456);
                        VivoCn0WeakManager.this.mContext.startActivity(helpIntent);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    VivoCn0WeakManager.this.mClickNotification = ((Long) msg.obj).longValue();
                    VivoCn0WeakManager.this.mChargeHandler.sendEmptyMessage(6);
                    break;
                case 12:
                    VLog.d(VivoCn0WeakManager.TAG, "MSG_REMOVE_NOTIFICATION");
                    VivoCn0WeakManager.this.mRemoveNotification = ((Long) msg.obj).longValue();
                    VivoCn0WeakManager.this.mChargeHandler.sendEmptyMessage(6);
                    break;
                case 13:
                    VivoCn0WeakManager.this.setupReceiver();
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setupReceiver() {
        this.mIntentReceiver = new IntentReceiver();
        IntentFilter f = new IntentFilter();
        f.addAction(ACTION_CLICK_NOTIFICATION);
        f.addAction(ACTION_REMOVE_NOTIFICATION);
        this.mContext.registerReceiver(this.mIntentReceiver, f, 2);
    }

    private class IntentReceiver extends BroadcastReceiver {
        private IntentReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            try {
                String action = intent.getAction();
                if (action == null) {
                    return;
                }
                VLog.d(VivoCn0WeakManager.TAG, "IntentReceiver " + action);
                if (action.equals(VivoCn0WeakManager.ACTION_CLICK_NOTIFICATION)) {
                    long now = System.currentTimeMillis();
                    VivoCn0WeakManager.this.mChargeHandler.obtainMessage(11, 0, 1, Long.valueOf(now)).sendToTarget();
                } else if (action.equals(VivoCn0WeakManager.ACTION_REMOVE_NOTIFICATION)) {
                    long now2 = System.currentTimeMillis();
                    VivoCn0WeakManager.this.mChargeHandler.obtainMessage(12, 0, 1, Long.valueOf(now2)).sendToTarget();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private boolean isBeyondDayLimit() {
        long now = System.currentTimeMillis();
        long countDay = (now - this.mLastPopTime) / 86400000;
        if (countDay >= this.mAlertLimitDay) {
            return true;
        }
        return false;
    }

    private boolean isHasListApp(WorkSource source) {
        boolean result = false;
        if (DEBUG) {
            VLog.d(TAG, "isHasListApp " + source.size());
        }
        for (int i = 0; i < source.size(); i++) {
            if (source.getName(i) != null && (result = isCallPkgInWhiteList(source.getName(i)))) {
                return result;
            }
        }
        return result;
    }

    private boolean isCallPkgInWhiteList(String packageName) {
        ArrayList<String> wPkgList = this.mCn0WeakPackageList;
        if (wPkgList != null && wPkgList.size() > 0) {
            if (DEBUG) {
                VLog.d(TAG, "All pkg " + wPkgList);
            }
            Iterator<String> it = wPkgList.iterator();
            while (it.hasNext()) {
                String pkgTemp = it.next();
                if (pkgTemp != null && packageName.contains(pkgTemp)) {
                    return true;
                }
            }
        }
        if (DEBUG) {
            VLog.d(TAG, "pkg " + packageName + " check Failed! Not in W_List");
            return false;
        }
        return false;
    }

    public void chargeIfPopOut() throws Resources.NotFoundException {
        int cn0Threhold;
        if (mMaxSpeed > this.mSpeedLimit) {
            cn0Threhold = this.mCn0WeakDriveThreshold;
        } else {
            cn0Threhold = this.mCn0WeakWalkThreshold;
        }
        if (mMaxCn0 < cn0Threhold) {
            mCountTime++;
            VLog.d(TAG, "chargeIfPopOut " + mCountTime);
        } else {
            mCountTime = 0;
        }
        if (mCountTime >= this.mTimesLimit) {
            VLog.d(TAG, "chargeIfPopOut popOut = true");
            mPopOut = true;
        }
        if (mPopOut && this.mIfPopAlert && isBeyondDayLimit()) {
            VLog.d(TAG, "chargeIfPopOut popOutSuggestion");
            setNotificationVisible();
            this.mStartNavigation = this.mStartNaviTime;
            this.mChargeHandler.sendEmptyMessage(6);
        }
        if (mPopOut && !this.mIfPopAlert) {
            this.mChargeHandler.sendEmptyMessage(6);
        }
    }

    private void popOutSuggestion() {
        this.mLastPopTime = System.currentTimeMillis();
        LayoutInflater inflater = LayoutInflater.from(this.mContext);
        View view = inflater.inflate(50528548, (ViewGroup) null);
        CheckBox checkBox = (CheckBox) view.findViewById(51183748);
        AlertDialog tipsDialog = new AlertDialog.Builder(this.mContext, 51314692).setCancelable(false).setTitle(51249435).setView(view).setNegativeButton(51249427, this.dialogListen).setPositiveButton(51249430, this.dialogListen).setOnKeyListener(new DialogInterface.OnKeyListener() { // from class: com.android.server.location.gnss.VivoCn0WeakManager.1
            @Override // android.content.DialogInterface.OnKeyListener
            public boolean onKey(DialogInterface dialog, int keyCode, KeyEvent event) {
                if (keyCode == 4 && event.getRepeatCount() == 0) {
                    return true;
                }
                return false;
            }
        }).create();
        tipsDialog.getWindow().setType(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
        tipsDialog.show();
        checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.android.server.location.gnss.VivoCn0WeakManager.2
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    SystemProperties.set(VivoCn0WeakManager.DO_NOT_ALERT_ANYMORE, "yes");
                    VivoCn0WeakManager.this.mChargeHandler.sendEmptyMessage(8);
                } else {
                    SystemProperties.set(VivoCn0WeakManager.DO_NOT_ALERT_ANYMORE, LcmProperty.DEFAULT_SYS_LOG_CTRL);
                }
            }
        });
        checkBox.setChecked(false);
    }

    public void handleSetRequest(WorkSource source, long requestTime) {
        this.hasAppInList = isHasListApp(source);
    }

    public void startNavigating(long startTime) {
        if (this.hasAppInList) {
            this.mChargeHandler.obtainMessage(1, 0, 1, Long.valueOf(startTime)).sendToTarget();
            this.mLocationManager.requestLocationUpdates("passive", 0L, 0.0f, this.mPassiveLocationListener);
        }
    }

    public void stopNavigating(long stopTime) {
        if (this.hasAppInList) {
            this.mLocationManager.removeUpdates(this.mPassiveLocationListener);
            this.mChargeHandler.obtainMessage(3, 0, 1, Long.valueOf(stopTime)).sendToTarget();
        }
    }

    public void handleReportSvStatue(int topAverageCno) {
        if (this.hasAppInList) {
            this.mChargeHandler.obtainMessage(2, 0, 1, Integer.valueOf(topAverageCno)).sendToTarget();
        }
    }

    public void handleReportLocation(int speed) {
        if (this.hasAppInList) {
            this.mChargeHandler.obtainMessage(4, 0, 1, Integer.valueOf(speed)).sendToTarget();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void collectBD(String result) {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setNotificationVisible() throws Resources.NotFoundException {
        this.mLastPopTime = System.currentTimeMillis();
        try {
            Bundle bundle = new Bundle();
            bundle.putInt("vivo.summaryIconRes", 50465611);
            bundle.putString("android.substName", this.mResources.getText(51249433).toString());
            NotificationChannel channel = new NotificationChannel(NOTIFICATION_CHANNEL_ID, "VivoGpsCn0WeakNotify", 4);
            this.mNotificationManager.createNotificationChannel(channel);
            CharSequence title = this.mResources.getText(51249431);
            CharSequence details = this.mResources.getString(51249432);
            this.mNotificationBuilder = new Notification.Builder(this.mContext, NOTIFICATION_CHANNEL_ID).setGroupSummary(true).setGroup(NOTIFICATION_CHANNEL_ID).setSmallIcon(50465612).setExtras(bundle).setShowWhen(true).setWhen(System.currentTimeMillis()).setAutoCancel(true).setContentIntent(PendingIntent.getBroadcast(this.mContext, 0, new Intent(ACTION_CLICK_NOTIFICATION), VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ)).setDeleteIntent(PendingIntent.getBroadcast(this.mContext, 0, new Intent(ACTION_REMOVE_NOTIFICATION), VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ)).setColor(this.mResources.getColor(50856050)).setContentTitle(title).setContentText(details);
            this.mNotificationManager.notifyAsUser(null, 0, this.mNotificationBuilder.build(), UserHandle.ALL);
            long now = System.currentTimeMillis();
            this.mChargeHandler.obtainMessage(10, 0, 1, Long.valueOf(now)).sendToTarget();
        } catch (Exception e) {
            VLog.e(TAG, Log.getStackTraceString(e));
        }
    }

    public void parseCn0WeakConfig(ContentValuesList list) {
        String[] packages;
        if (DEBUG) {
            VLog.d(TAG, "parseCn0WeakConfig begin");
        }
        if (list == null) {
            return;
        }
        ArrayList<String> cn0WeakPackageList = new ArrayList<>();
        String packageList = list.getValue("packagesList");
        if (packageList != null) {
            packages = packageList.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        } else {
            packages = new String[0];
        }
        if (packageList != null && packages.length > 0) {
            for (String str : packages) {
                cn0WeakPackageList.add(str);
            }
        }
        this.mCn0State = "on".equals(list.getValue("signalState"));
        this.mCn0WeakPackageList = cn0WeakPackageList;
        this.mTimesLimit = Integer.parseInt(list.getValue("timesLimit"));
        this.mCn0WeakWalkThreshold = Integer.parseInt(list.getValue("walkThreshold"));
        this.mCn0WeakDriveThreshold = Integer.parseInt(list.getValue("driveThreshold"));
        this.mRequestTimeLimit = Long.parseLong(list.getValue("requestTimeLimit"));
        this.mAlertLimitDay = Integer.parseInt(list.getValue("alertLimitDay"));
        this.mDistanceLimit = Integer.parseInt(list.getValue("distanceLimit"));
        this.mSpeedLimit = Integer.parseInt(list.getValue("speedLimit"));
        if (this.mCn0State) {
            mCn0WeakManagerOn = this.mCn0State;
            this.mIfPopAlert = this.mCn0State;
        }
        if (DEBUG) {
            StringBuilder sb = new StringBuilder();
            sb.append("Cn0State:" + this.mCn0State).append(", packageList:" + cn0WeakPackageList).append(", timesLimit:" + this.mTimesLimit).append(", requestTimeLimit:" + this.mRequestTimeLimit).append(", alertLimitDay:" + this.mAlertLimitDay).append(", distanceLimit:" + this.mDistanceLimit).append(", speedLimit:" + this.mSpeedLimit);
            VLog.d(TAG, sb.toString());
            VLog.d(TAG, "parseCn0WeakConfig end");
        }
    }

    public static boolean isCn0WeakManagerOn() {
        return mCn0WeakManagerOn;
    }

    public String getDebugString() {
        StringBuffer sbuf = new StringBuffer();
        sbuf.append("DriveThreshold        [").append(this.mCn0WeakDriveThreshold).append("]").append("\n");
        sbuf.append("WalkThreshold  [").append(this.mCn0WeakWalkThreshold).append("]").append("\n");
        sbuf.append("IfPopAlert [").append(this.mIfPopAlert).append("]").append("\n");
        sbuf.append("RequestTimeLimit [").append(this.mRequestTimeLimit).append("]").append("\n");
        sbuf.append("TimesLimit [").append(this.mTimesLimit).append("]").append("\n");
        sbuf.append("AlertLimitDay [").append(this.mAlertLimitDay).append("]").append("\n");
        sbuf.append("DistanceLimit [").append(this.mDistanceLimit).append("]").append("\n");
        sbuf.append("SpeedLimit [").append(this.mSpeedLimit).append("]").append("\n");
        sbuf.append("MaxCn0 [").append(mMaxCn0).append("]").append("\n");
        sbuf.append("MaxSpeed [").append(mMaxSpeed).append("]").append("\n");
        sbuf.append("MoreThanDisLimit [").append(mMoreThanDisLimit).append(" " + mDistanceSinceFist).append("]").append("\n");
        sbuf.append("CountCn0Weak [").append(mCountTime).append("]").append("\n");
        sbuf.append("Ready to pop out [").append(mPopOut).append("]").append("\n");
        sbuf.append("DO_NOT_ALERT_ANYMORE [").append(SystemProperties.get(DO_NOT_ALERT_ANYMORE, LcmProperty.DEFAULT_SYS_LOG_CTRL)).append("]").append("\n");
        return sbuf.toString();
    }
}
