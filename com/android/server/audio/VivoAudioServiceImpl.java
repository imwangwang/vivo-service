package com.android.server.audio;

import android.R;
import android.app.ActivityManager;
import android.app.ActivityManagerNative;
import android.app.AppOpsManager;
import android.app.IActivityManager;
import android.app.IActivityTaskManager;
import android.app.INotificationManager;
import android.app.IVivoProcessObserver;
import android.app.NotificationManager;
import android.app.admin.DevicePolicyManager;
import android.app.admin.VivoPolicyManagerInternal;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothHeadset;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.UserInfo;
import android.database.ContentObserver;
import android.hardware.devicestate.DeviceStateManager;
import android.media.AudioAttributes;
import android.media.AudioPlaybackConfiguration;
import android.media.AudioRecordingConfiguration;
import android.media.AudioSystem;
import android.media.audiopolicy.AudioProductStrategy;
import android.os.Binder;
import android.os.Build;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.IBinder;
import android.os.Message;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.UserManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.util.Log;
import com.android.internal.telecom.ITelecomService;
import com.android.internal.telephony.VivoTelephonyApiParams;
import com.android.server.LocalServices;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.audio.AudioService;
import com.android.server.audio.IVivoAudioService;
import com.android.server.audio.earpiecehintdialog.VoipOrCallHintDialogHandler;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.common.utils.VLog;
import com.vivo.media.FeatureAudioUtils;
import com.vivo.media.FeatureService;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.vivoaudiopolicy.VivoAudioPolicyManager;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoAudioServiceImpl implements IVivoAudioService {
    private static final int AMV_SET_MUTE = 1;
    private static final int AMV_SET_RESET = 2;
    private static final int AMV_SET_UNMUTE = 0;
    private static final int EARBUD_STATUS_TWSWEARED = 12;
    private static final int EARBUD_WEAR_MONITOR_ON = 1;
    public static final String FOS_PKG_NAME = "com.android.vivo.tws.vivotws";
    private static final String MODE_RINGER = "mode_ringer_ext";
    private static final int MSG_AUDIO_SERVER_DIED = 4;
    public static final int MSG_CHECK_MODE_EVENT = 210;
    private static final int MSG_CHECK_MUSIC_ACTIVE = 11;
    public static final int MSG_CHECK_RECORDING_EVENT = 209;
    public static final int MSG_PERSIST_VIBRATE_SETTING = 201;
    private static final int MSG_POM_NEW = 208;
    private static final int MSG_SET_DEVICE_VOLUME = 0;
    private static final int PERSIST_DELAY = 500;
    private static final int SENDMSG_NOOP = 1;
    private static final int SENDMSG_QUEUE = 2;
    private static final int SENDMSG_REPLACE = 0;
    public static final String SERVICE_NAME = "com.android.vivo.tws.vivotws.service.VivoAdapterService";
    static final String TAG = "VivoAudioServiceImpl";
    public static final String VIBRATE_IN_SILENT_ENABLED = "vivo_vibrate_in_silent_enable";
    public static final String VIVO_AUDIO_TWSEARPHONE_RINGTONE_FEATURE_SWITCH = "persist.vivo.audio.feature.twsringtone.enable";
    protected static final String VIVO_VIBRATE_ON = "vivo_vibrate_on";
    protected int[] MAX_STREAM_VOLUME;
    protected int[] MIN_STREAM_VOLUME;
    protected AudioService mAS;
    private IActivityTaskManager mActivityTaskManager;
    private AppOpsManager mAppOps;
    protected AudioService.AudioHandler mAudioHandler;
    private BluetoothHeadset mBluetoothHeadset;
    private BluetoothDevice mBluetoothHeadsetDevice;
    public ChangeContentObserver mChangeContentObserver;
    protected ContentResolver mContentResolver;
    protected Context mContext;
    private DevicePolicyManager mDevicePolicManager;
    private FeatureService mFeatureService;
    private boolean mUseFixedVolume;
    private UserManager mUserManager;
    VivoAudioPolicyManager mVApm;
    private VivoPolicyManagerInternal mVivoPolicyManagerInternal;
    private VivoVolumeStreamState[] mVivoStreamStates;
    private VoipOrCallHintDialogHandler mVoipOrCallHintDialogHandler;
    private static final String[] CTS_PACKAGES = {"android.media.cts", "com.android.cts.deviceandprofileowner", "com.android.cts.deviceandprofileowner.AudioRestrictionTest"};
    private static final int[] STREAM_VOLUME_OPS = {34, 36, 35, 36, 37, 38, 39, 36, 36, 36, 64, 36};
    private static boolean mTwsEarphoneConnectedState = false;
    private static int mBtEarphoneConnectedCount = 0;
    private static boolean mTwsWearState = false;
    private List<String> mPlatformList = new ArrayList<String>() { // from class: com.android.server.audio.VivoAudioServiceImpl.1
        {
            add("MTK6762");
            add("MTK6765");
            add("MTK6771");
        }
    };
    private NotificationManager mNotificationManager = null;
    private INotificationManager mNotificationService = null;
    private final BroadcastReceiver mReceiver = new BTBroadcastReceiver();
    private ConnectionCallback mConnectionCallback = null;
    private final ArrayMap<Integer, Integer> mRingerModeExternalMap = new ArrayMap<>();
    private final ArrayMap<Integer, Integer> mVibrateSettingMap = new ArrayMap<>();
    private HashMap<String, Integer> mModeClientMap = new HashMap<>();
    private final ArrayList<SetSpeakerphoneOnDeathHandler> mSetSpeakerphoneOnDeathHandler = new ArrayList<>();
    private final HashMap<Integer, Integer> mMutePiidMap = new HashMap<>();
    private final ArrayList<PomSetModeDeathHandler> mPomSetModeRecoryHandlers = new ArrayList<>();
    private VivoAudioServiceImpCallback mVivoAudioServiceImpCallback = null;
    int mFixedVolumeDevices = 2890752;
    private long mChangeStreamVolumeTime = -1;
    private int mBluetoothType = 0;
    public final String KEY_EARBUD_STATUS_ORIGIN = "key_earbud_status_origin";
    public final String KEY_EARBUD_WEAR_MONITOR = "key_earbud_wear_monitor";
    public String isOverseaVersion = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL);
    public float osVersion = Float.parseFloat(FtBuild.getOsVersion());
    public int apiVersion = Build.VERSION.SDK_INT;
    private boolean mCarKitDevice = false;
    private BluetoothProfile.ServiceListener mBluetoothProfileServiceListener = new BluetoothProfile.ServiceListener() { // from class: com.android.server.audio.VivoAudioServiceImpl.2
        @Override // android.bluetooth.BluetoothProfile.ServiceListener
        public void onServiceConnected(int profile, BluetoothProfile proxy) {
            if (profile == 1) {
                VivoAudioServiceImpl.this.mBluetoothHeadset = (BluetoothHeadset) proxy;
                List<BluetoothDevice> mBtDevicesList = VivoAudioServiceImpl.this.mBluetoothHeadset.getConnectedDevices();
                VivoAudioServiceImpl.mBtEarphoneConnectedCount = mBtDevicesList.size();
                if (mBtDevicesList.size() > 0) {
                    VivoAudioServiceImpl.mTwsEarphoneConnectedState = true;
                } else {
                    VivoAudioServiceImpl.mTwsEarphoneConnectedState = false;
                    VLog.d(VivoAudioServiceImpl.TAG, "onServiceConnected() mBtDevicesList is empty");
                }
                VLog.d(VivoAudioServiceImpl.TAG, "onServiceConnected() mTwsEarphoneConnectedState:" + VivoAudioServiceImpl.mTwsEarphoneConnectedState + " ,mBtEarphoneConnectedCount == " + VivoAudioServiceImpl.mBtEarphoneConnectedCount);
            }
        }

        @Override // android.bluetooth.BluetoothProfile.ServiceListener
        public void onServiceDisconnected(int profile) {
            if (VivoAudioServiceImpl.this.mBluetoothHeadset != null && profile == 1) {
                List<BluetoothDevice> mBtDevicesList = VivoAudioServiceImpl.this.mBluetoothHeadset.getConnectedDevices();
                VivoAudioServiceImpl.mBtEarphoneConnectedCount = mBtDevicesList.size();
                if (mBtDevicesList.size() > 0) {
                    VivoAudioServiceImpl.mTwsEarphoneConnectedState = true;
                } else {
                    VivoAudioServiceImpl.mTwsEarphoneConnectedState = false;
                    VLog.d(VivoAudioServiceImpl.TAG, "onServiceDisconnected() mBtDevicesList is empty");
                }
                VivoAudioServiceImpl.this.mBluetoothHeadset = null;
                VLog.d(VivoAudioServiceImpl.TAG, "onServiceDisconnected() mTwsEarphoneConnectedState:" + VivoAudioServiceImpl.mTwsEarphoneConnectedState + " ,mBtEarphoneConnectedCount == " + VivoAudioServiceImpl.mBtEarphoneConnectedCount);
            }
        }
    };
    final ArrayList<String> SetSpeakerPhoneOn_WhiteList = new ArrayList<String>() { // from class: com.android.server.audio.VivoAudioServiceImpl.3
        {
            add("com.vivo.gamecube");
        }
    };
    private boolean mMuteMusicForVoip = false;
    private int mMuteMusicDevForVoip = -1;
    private int mMuteMusicVolBackup = -1;
    private IVivoProcessObserver mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.android.server.audio.VivoAudioServiceImpl.4
        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            if (VivoAudioServiceImpl.this.mAS != null && foregroundActivities) {
                List<AudioPlaybackConfiguration> currAPC = VivoAudioServiceImpl.this.mAS.getActivePlaybackConfigurations();
                int i = 0;
                while (true) {
                    if (i >= currAPC.size()) {
                        break;
                    }
                    AudioPlaybackConfiguration tempAPC = currAPC.get(i);
                    if (tempAPC == null || tempAPC.getClientPid() != pid || tempAPC.getPlayerState() != 2) {
                        i++;
                    } else {
                        int piid = tempAPC.getPlayerInterfaceId();
                        synchronized (VivoAudioServiceImpl.this.mMutePiidMap) {
                            if (VivoAudioServiceImpl.this.mMutePiidMap.get(new Integer(piid)) != null) {
                                VivoAudioServiceImpl.this.mMutePiidMap.remove(new Integer(piid));
                            }
                        }
                    }
                }
            }
            if (VivoAudioServiceImpl.this.mAS != null) {
                VivoAudioServiceImpl.this.mAS.triggerMsgForVoip();
            }
            if (VivoAudioServiceImpl.this.mVApm != null) {
                VivoAudioServiceImpl.this.mVApm.recordActivityEvent(pid, uid, foregroundActivities, packageName);
            }
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
            if (VivoAudioServiceImpl.this.mVApm != null) {
                VivoAudioServiceImpl.this.mVApm.recordForegroundServicesEvent(pid, uid, serviceTypes, packageName);
            }
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
            if (VivoAudioServiceImpl.this.mVApm != null) {
                VivoAudioServiceImpl.this.mVApm.recordProcessDiedEvent(pid, uid, packageName);
            }
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
        }
    };

    public static final class MSG {
        public static final int MSG_ON_VAPC_IDLE = 300;
        public static final int MSG_ON_VAPC_PROCESS_BTDEVICECHANGE_EVENT = 306;
        public static final int MSG_ON_VAPC_SETMODE_EVENT = 304;
        public static final int MSG_ON_VAPC_SETSPEAKERPHONE_EVENT = 303;
        public static final int MSG_ON_VAPC_STARTBTSCO_EVENT = 301;
        public static final int MSG_ON_VAPC_STOPBTSCO_EVENT = 302;
        public static final int MSG_ON_VAPC_TWS_RINGTONE_EVENT = 305;
    }

    private class ConnectionCallback implements ServiceConnection {
        private ConnectionCallback() {
        }

        @Override // android.content.ServiceConnection
        public void onServiceConnected(ComponentName name, IBinder service) {
            Log.d(VivoAudioServiceImpl.TAG, "ConnectionCallback onServiceConnected()");
            AudioSystem.setParameters("CameraWirelessRecord=1");
            VivoAudioServiceImpl.this.bindTwsService(false);
        }

        @Override // android.content.ServiceConnection
        public void onServiceDisconnected(ComponentName name) {
            Log.d(VivoAudioServiceImpl.TAG, "ConnectionCallback onServiceDisconnected()");
        }
    }

    private class BTBroadcastReceiver extends BroadcastReceiver {
        private BTBroadcastReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            VLog.d(VivoAudioServiceImpl.TAG, "onReceive() action == " + action);
            if (action.equals("android.bluetooth.headset.profile.action.CONNECTION_STATE_CHANGED")) {
                int newState = intent.getIntExtra("android.bluetooth.profile.extra.STATE", -1);
                intent.getIntExtra("android.bluetooth.profile.extra.PREVIOUS_STATE", -1);
                VivoAudioServiceImpl.this.mBluetoothHeadsetDevice = (BluetoothDevice) intent.getParcelableExtra("android.bluetooth.device.extra.DEVICE");
                BluetoothAdapter btAdapter = BluetoothAdapter.getDefaultAdapter();
                if (btAdapter != null) {
                    AudioService audioService = VivoAudioServiceImpl.this.mAS;
                    AudioService.sendMsg(VivoAudioServiceImpl.this.mAudioHandler, MSG.MSG_ON_VAPC_PROCESS_BTDEVICECHANGE_EVENT, 2, newState, 0, (Object) null, 0);
                    return;
                } else {
                    VLog.d(VivoAudioServiceImpl.TAG, "onReceive() btAdapter is null");
                    return;
                }
            }
            if (action.equals("android.bluetooth.headset.profile.action.AUDIO_STATE_CHANGED")) {
                int btState = intent.getIntExtra("android.bluetooth.profile.extra.STATE", -1);
                if (btState == 10) {
                    AudioSystem.setParameters("CameraWirelessRecord=0");
                    return;
                }
                return;
            }
            if (action.equals("android.bluetooth.adapter.action.STATE_CHANGED")) {
                int btState2 = intent.getIntExtra("android.bluetooth.adapter.extra.STATE", Integer.MIN_VALUE);
                if (btState2 == 10) {
                    AudioService audioService2 = VivoAudioServiceImpl.this.mAS;
                    AudioService.sendMsg(VivoAudioServiceImpl.this.mAudioHandler, MSG.MSG_ON_VAPC_TWS_RINGTONE_EVENT, 2, 0, 0, (Object) null, 0);
                    VivoAudioServiceImpl.mBtEarphoneConnectedCount = 0;
                    return;
                }
                return;
            }
            if (action.equals("android.bluetooth.a2dp.profile.action.CONNECTION_STATE_CHANGED")) {
                VivoAudioServiceImpl.this.mCarKitDevice = VivoAudioServiceImpl.this.isCarKitDevice();
                VLog.d(VivoAudioServiceImpl.TAG, "mCarKitDevice " + VivoAudioServiceImpl.this.mCarKitDevice);
            }
        }
    }

    public VivoAudioServiceImpl(AudioService as, Context context) {
        this.mAS = null;
        this.mContentResolver = null;
        this.mAudioHandler = null;
        this.mFeatureService = null;
        if (as == null) {
            VSlog.e(TAG, "AudioService is null ,return here!!");
            return;
        }
        VLog.d(TAG, "VivoAudioServiceImpl construct START! as:  " + as);
        this.mAS = as;
        this.mContext = context;
        this.mContentResolver = this.mContext.getContentResolver();
        this.mAudioHandler = this.mAS.getAudioHandler();
        this.MAX_STREAM_VOLUME = this.mAS.getMaxStreamVolume();
        this.MIN_STREAM_VOLUME = this.mAS.getMinStreamVolume();
        this.mAppOps = (AppOpsManager) context.getSystemService("appops");
        this.mUseFixedVolume = this.mContext.getResources().getBoolean(R.bool.config_useVideoPauseWorkaround);
        this.mFeatureService = this.mAS.getFeatureService();
        this.mUserManager = UserManager.get(this.mContext);
        this.mVivoPolicyManagerInternal = (VivoPolicyManagerInternal) LocalServices.getService(VivoPolicyManagerInternal.class);
        this.mDevicePolicManager = (DevicePolicyManager) this.mContext.getSystemService("device_policy");
        if (FtBuild.isOverSeas()) {
            SystemProperties.set("persist.vivo.karaoke.enable", "false");
        } else {
            SystemProperties.set("persist.vivo.karaoke.enable", "true");
        }
        if (isFoldable()) {
            DeviceStateManager deviceStateManager = (DeviceStateManager) this.mContext.getSystemService(DeviceStateManager.class);
            deviceStateManager.registerCallback(new HandlerExecutor(this.mAudioHandler), new DeviceStateManager.FoldStateListener(this.mContext, new Consumer() { // from class: com.android.server.audio.VivoAudioServiceImpl$$ExternalSyntheticLambda0
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$new$0((Boolean) obj);
                }
            }));
        }
        if (isFlipable()) {
            DeviceStateManager deviceStateManager2 = (DeviceStateManager) this.mContext.getSystemService(DeviceStateManager.class);
            deviceStateManager2.registerCallback(new HandlerExecutor(this.mAudioHandler), new DeviceStateManager.FoldStateListener(this.mContext, new Consumer() { // from class: com.android.server.audio.VivoAudioServiceImpl$$ExternalSyntheticLambda1
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$new$1((Boolean) obj);
                }
            }));
        }
        registerVivoProcessObserver();
        if (this.mDevicePolicManager != null) {
            int type = this.mDevicePolicManager.getCustomType();
            if (type > 0) {
                readRestrictionPolicy();
                registerVivoPolicyListener();
            }
        }
        VLog.d(TAG, "VivoAudioServiceImpl construct END! mFeatureService=" + this.mFeatureService);
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.bluetooth.headset.profile.action.CONNECTION_STATE_CHANGED");
        intentFilter.addAction("android.bluetooth.headset.profile.action.AUDIO_STATE_CHANGED");
        intentFilter.addAction("android.bluetooth.adapter.action.STATE_CHANGED");
        intentFilter.addAction("android.bluetooth.a2dp.profile.action.ACTIVE_DEVICE_CHANGED");
        intentFilter.addAction("android.bluetooth.a2dp.profile.action.PLAYING_STATE_CHANGED");
        intentFilter.addAction("android.bluetooth.a2dp.profile.action.CONNECTION_STATE_CHANGED");
        this.mContext.registerReceiverAsUser(this.mReceiver, UserHandle.ALL, intentFilter, null, null, 2);
        if (((this.isOverseaVersion.equals(LcmProperty.DEFAULT_SYS_LOG_CTRL) && this.osVersion >= 13.5d) || (this.isOverseaVersion.equals("yes") && this.osVersion >= 4.0d)) && this.apiVersion >= 33) {
            this.mChangeContentObserver = new ChangeContentObserver();
            this.mContentResolver.registerContentObserver(Settings.Global.getUriFor("key_earbud_status_origin"), true, this.mChangeContentObserver);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(Boolean folded) {
        setDeviceFolded(folded.booleanValue());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1(Boolean folded) {
        setDeviceFlip(folded.booleanValue());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void bindTwsService(boolean flag) {
        if (flag && this.mConnectionCallback == null) {
            Intent connectIntent = new Intent();
            this.mConnectionCallback = new ConnectionCallback();
            ComponentName mComponentName = new ComponentName(FOS_PKG_NAME, SERVICE_NAME);
            connectIntent.setComponent(mComponentName);
            this.mContext.bindService(connectIntent, this.mConnectionCallback, 1);
            VLog.d(TAG, "bt connected create ConnectionCallback");
        }
        if (!flag && this.mConnectionCallback != null) {
            this.mContext.unbindService(this.mConnectionCallback);
            this.mConnectionCallback = null;
            VLog.d(TAG, "bt disconnected destory ConnectionCallback");
        }
    }

    public static boolean isVivoTwsDevice(BluetoothDevice device) {
        if (device == null) {
            return false;
        }
        boolean ret = false;
        String deviceName = device.getName();
        String result = device.getParameters("isVivoTwsEarphone");
        if (!TextUtils.isEmpty(result) && result.equalsIgnoreCase("true")) {
            ret = true;
        }
        VLog.d(TAG, "isVivoTwsDevice() deviceName:" + deviceName + ",ret:" + ret);
        return ret;
    }

    private int getBtEarphoneConnectedCount(BluetoothHeadset mBluetoothHeadset) {
        if (mBluetoothHeadset == null) {
            VLog.d(TAG, "getBtEarphoneConnectedCount() mBluetoothHeadset is null");
            return 0;
        }
        List<BluetoothDevice> mBtDevicesList = mBluetoothHeadset.getConnectedDevices();
        int res = mBtDevicesList.size();
        if (mBtDevicesList.size() > 0) {
            mTwsEarphoneConnectedState = true;
        } else {
            mTwsEarphoneConnectedState = false;
            VLog.d(TAG, "getBtEarphoneConnectedCount() mBtDevicesList is empty");
        }
        VLog.d(TAG, "getBtEarphoneConnectedCount() mTwsEarphoneConnectedState:" + mTwsEarphoneConnectedState + " ,mBtEarphoneConnectedCount == " + res);
        return res;
    }

    private void setDeviceFolded(boolean folded) {
        VLog.d(TAG, "setDeviceFolded   new folded: " + folded);
        if (this.mFeatureService != null) {
            this.mFeatureService.setDeviceFolded(folded);
        }
    }

    private boolean isFoldable() {
        if ("foldable".equals(FtDeviceInfo.getDeviceType())) {
            return true;
        }
        return false;
    }

    private void setDeviceFlip(boolean folded) {
        VLog.d(TAG, "setDeviceFlip   new flip: " + folded);
        AudioSystem.setParameters(folded ? "flip_mode=off" : "flip_mode=on");
        AudioSystem.setParameters("DeviceFoldStatus=" + (folded ? "1" : "0"));
    }

    private boolean isFlipable() {
        if ("flip".equals(FtDeviceInfo.getDeviceType())) {
            return true;
        }
        return false;
    }

    public void dummy() {
    }

    public int readPersistedVibrateSettingVivoAsUser(int orPerVibSet, boolean mHasVibrator, int userId) {
        int orPerVibSet2 = AudioSystem.getValueForVibrateSetting(0, 1, mHasVibrator ? 1 : 0);
        int orPerVibSet3 = AudioSystem.getValueForVibrateSetting(orPerVibSet2, 0, mHasVibrator ? 1 : 0);
        String str = SystemProperties.get("ro.vivo.op.entry", LcmProperty.DEFAULT_SYS_LOG_CTRL);
        if (str.contains("CMCC") || str.contains("UNICOM")) {
            orPerVibSet3 = 0;
        }
        return Settings.System.getIntForUser(this.mContentResolver, VIVO_VIBRATE_ON, orPerVibSet3, userId);
    }

    public boolean readCameraSoundForcedFromVivoInt() {
        String prop = SystemProperties.get(LcmProperty.VIVO_PRODUCT_MODEL_BBK, (String) null);
        if (prop != null) {
            String str = SystemProperties.get("ro.vivo.op.entry", LcmProperty.DEFAULT_SYS_LOG_CTRL);
            if (str.contains("CMCC_RW") || str.equals("CMCC")) {
                return true;
            }
            return false;
        }
        return false;
    }

    public int getAbsVolumeIndexByVivo(int maxIdex, int index) {
        int index2;
        if (index == 0) {
            index2 = 0;
        } else {
            index2 = (maxIdex + 5) / 10;
        }
        if (index2 > 15) {
            Log.d(TAG, "bluetooth set index out out of range index = " + index2);
            return 15;
        }
        return index2;
    }

    public boolean setVibrateSettingAsUser(int vibrateType, int vibrateSetting, boolean persist, int userId) {
        Log.d(TAG, "setVibrateSettingAsUser by " + userId + " value:" + vibrateSetting);
        if (persist && this.mAS.getOriVibSetting() != vibrateSetting) {
            this.mAS.setOriVibSetting(vibrateSetting);
            this.mAS.broadcastVibrateSetting(vibrateType);
            AudioService.sendMsg(this.mAudioHandler, 201, 2, userId, vibrateSetting, (Object) null, 0);
        }
        this.mVibrateSettingMap.put(Integer.valueOf(userId), Integer.valueOf(vibrateSetting));
        return true;
    }

    public int getVibrateSettingAsUser(int vibrateType, int userId) {
        Log.d(TAG, "getVibrateSettingAsUser by " + userId + " value:" + this.mVibrateSettingMap.get(Integer.valueOf(userId)));
        if (this.mVibrateSettingMap.get(Integer.valueOf(userId)) != null) {
            return (this.mVibrateSettingMap.get(Integer.valueOf(userId)).intValue() >> (vibrateType * 2)) & 3;
        }
        if (this.mUserManager != null && this.mUserManager.isDoubleAppUserExist()) {
            return (this.mVibrateSettingMap.get(Integer.valueOf(getCurrentUserId())).intValue() >> (vibrateType * 2)) & 3;
        }
        return -1;
    }

    public int getRingerModeExternalAsUser(int userId) {
        Log.d(TAG, "getRingerModeExternalAsUser++ by " + userId + " value:" + this.mRingerModeExternalMap.get(Integer.valueOf(userId)));
        int ret = -1;
        if (this.mRingerModeExternalMap.get(Integer.valueOf(userId)) != null) {
            ret = this.mRingerModeExternalMap.get(Integer.valueOf(userId)).intValue();
        } else if (this.mUserManager != null && this.mUserManager.isDoubleAppUserExist() && this.mRingerModeExternalMap.get(Integer.valueOf(getCurrentUserId())) != null) {
            ret = this.mRingerModeExternalMap.get(Integer.valueOf(getCurrentUserId())).intValue();
        }
        Log.d(TAG, "getRingerModeExternalAsUser-- ret:" + ret);
        return ret;
    }

    public void setRingerModeExtAsUser(int ringerMode, int userId) {
        Log.d(TAG, "setRingerModeExtAsUser ringermode:" + ringerMode + " userId:" + userId);
        this.mRingerModeExternalMap.put(Integer.valueOf(userId), Integer.valueOf(ringerMode));
    }

    public int getIntForUser(String keyName, int defaultValue, int userId) {
        return Settings.System.getIntForUser(this.mContentResolver, keyName, defaultValue, userId);
    }

    public void putIntForUser(String keyName, int value, int userId) {
        Settings.System.putIntForUser(this.mContentResolver, keyName, value, userId);
    }

    public boolean createVivoStreamStates(int numStreamTypes, int[] streamVolumeAlias) {
        if (this.mAS == null) {
            return false;
        }
        VivoVolumeStreamState[] streams = new VivoVolumeStreamState[numStreamTypes];
        this.mVivoStreamStates = streams;
        for (int i = 0; i < numStreamTypes; i++) {
            streams[i] = new VivoVolumeStreamState(Settings.System.VOLUME_SETTINGS_INT[streamVolumeAlias[i]], i);
        }
        return true;
    }

    private int getCurrentUserId() {
        long ident = Binder.clearCallingIdentity();
        int i = 0;
        try {
            IActivityManager am = ActivityManager.getService();
            UserInfo currentUser = am != null ? am.getCurrentUser() : null;
            if (currentUser != null) {
                i = currentUser.id;
            }
            return i;
        } catch (RemoteException e) {
            return 0;
        } finally {
            Binder.restoreCallingIdentity(ident);
        }
    }

    private void sendBroadcastToAll(Intent intent) {
        intent.addFlags(VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        intent.addFlags(268435456);
        long ident = Binder.clearCallingIdentity();
        try {
            this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
        } finally {
            Binder.restoreCallingIdentity(ident);
        }
    }

    public boolean getVibeInSilentFromVivo() {
        return Settings.System.getIntForUser(this.mContentResolver, VIBRATE_IN_SILENT_ENABLED, 1, getCurrentUserId()) == 1;
    }

    public boolean handleMessageExt(Message msg) {
        VivoAppInfo info;
        VivoAppInfo info2;
        VivoAppInfo info3;
        VivoAppInfo info4;
        switch (msg.what) {
            case 4:
                if (this.mVApm != null) {
                    this.mVApm.setVivoAudioPolicyParameters("audioserver restart");
                    break;
                }
                break;
            case 201:
                persistVibrateSetting(msg.arg1, msg.arg2);
                break;
            case 208:
                try {
                    this.mFeatureService.onAudioModeChange(msg.arg1, msg.arg2, (IBinder) msg.obj);
                    if (msg.arg1 == 1 && this.mCarKitDevice) {
                        AudioSystem.sendParametersFromASysToApm("updateInputRouting=true");
                    }
                    Log.w(TAG, "pom_new  2 setModeint() onAudioModeChange mode:" + msg.arg1 + ",newModeOwnerPid:" + msg.arg2);
                    break;
                } catch (Exception e) {
                    e.printStackTrace();
                    return true;
                }
                break;
            case 209:
                checkRecordEventForVoip();
                break;
            case 210:
                break;
            case MSG.MSG_ON_VAPC_STARTBTSCO_EVENT /* 301 */:
                if (this.mAS != null && (info = (VivoAppInfo) msg.obj) != null) {
                    int scoAudioMode = info.getMode();
                    int pid = info.getPid();
                    int uid = info.getUid();
                    IBinder cb = info.getCb();
                    String eventSource = "startBluetoothSco()from u/pid:" + uid + "/" + pid + " by system";
                    this.mAS.startBluetoothScoIntBySystem(cb, scoAudioMode, eventSource, pid, uid);
                    break;
                }
                break;
            case MSG.MSG_ON_VAPC_STOPBTSCO_EVENT /* 302 */:
                if (this.mAS != null && (info2 = (VivoAppInfo) msg.obj) != null) {
                    int pid2 = info2.getPid();
                    int uid2 = info2.getUid();
                    IBinder cb2 = info2.getCb();
                    this.mAS.stopBluetoothScoIntBySystem(cb2, pid2, uid2);
                    break;
                }
                break;
            case MSG.MSG_ON_VAPC_SETSPEAKERPHONE_EVENT /* 303 */:
                if (this.mAS != null && (info3 = (VivoAppInfo) msg.obj) != null) {
                    int pid3 = info3.getPid();
                    IBinder cb3 = info3.getCb();
                    boolean on = info3.getSpeakerState();
                    String callingPackage = info3.getPkgName();
                    this.mAS.setSpeakerphoneOnBySystem(on, cb3, pid3, callingPackage);
                    break;
                }
                break;
            case 304:
                if (this.mAS != null && (info4 = (VivoAppInfo) msg.obj) != null) {
                    int pid4 = info4.getPid();
                    int uid3 = info4.getUid();
                    int mode = info4.getMode();
                    IBinder cb4 = info4.getCb();
                    info4.getSpeakerState();
                    String callingPackage2 = info4.getPkgName();
                    this.mAS.setModeIntBySystem(mode, cb4, pid4, uid3, callingPackage2);
                    break;
                }
                break;
            case MSG.MSG_ON_VAPC_TWS_RINGTONE_EVENT /* 305 */:
                int state = msg.arg1;
                VLog.d(TAG, "tws wear state: " + msg.arg1);
                if (state == 1) {
                    AudioSystem.setParameters("TwsWearState=true");
                    break;
                } else {
                    AudioSystem.setParameters("TwsWearState=false");
                    break;
                }
            case MSG.MSG_ON_VAPC_PROCESS_BTDEVICECHANGE_EVENT /* 306 */:
                int newState = msg.arg1;
                mBtEarphoneConnectedCount = getBtEarphoneConnectedCount(this.mBluetoothHeadset);
                if (newState == 0 && mBtEarphoneConnectedCount < 1) {
                    VLog.d(TAG, "BluetoothDisconnected, tws wear state: 0");
                    AudioSystem.setParameters("TwsWearState=false");
                    break;
                } else if (newState == 2 && mBtEarphoneConnectedCount > 0 && isTwsWeared(GetGlobalData(this.mContext, "key_earbud_status_origin")) && GetGlobalData(this.mContext, "key_earbud_wear_monitor") == 1) {
                    VLog.d(TAG, "BluetoothConnected, tws wear state: 1");
                    AudioSystem.setParameters("TwsWearState=true");
                    break;
                }
                break;
        }
        return true;
    }

    protected void persistVibrateSetting(int userId, int vibrateSetting) {
        Settings.System.putIntForUser(this.mContentResolver, VIVO_VIBRATE_ON, vibrateSetting, userId);
    }

    private void ensureValidStreamType(int streamType) {
        AudioService.VolumeStreamState[] mTotalStreamState = this.mAS.getVSSForStream();
        if (streamType < 0 || streamType >= mTotalStreamState.length) {
            throw new IllegalArgumentException("Bad stream type " + streamType);
        }
    }

    public void landFillLoudVolume() {
        AudioSystem.sendParametersFromASysToApm("loud_volume=1");
    }

    private String getAppName(int pID) {
        ActivityManager am = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        List l = am.getRunningAppProcesses();
        if (l == null) {
            return "";
        }
        this.mContext.getPackageManager();
        for (ActivityManager.RunningAppProcessInfo info : l) {
            try {
            } catch (Exception e) {
                VLog.w(TAG, "Error>> :" + e.toString());
            }
            if (info.pid == pID) {
                String processName = info.processName;
                return processName;
            }
            continue;
        }
        return "";
    }

    public void landFillNewReceiver(int mode, String caller) {
        if (mode == 0 && caller == "AudioPomService") {
            AudioSystem.sendParametersFromASysToApm("new_receiver=1");
        }
        if (mode == 2) {
            AudioSystem.sendParametersFromASysToApm("mode_owner=" + caller);
            return;
        }
        int modeOwnerPid = this.mAS.getModeOwnerPidPublic();
        if (modeOwnerPid != 0) {
            String modeOwner = getAppName(modeOwnerPid);
            AudioSystem.sendParametersFromASysToApm("mode_owner=" + modeOwner);
        }
    }

    public void getBluetoothType(BluetoothDevice device) {
        BluetoothClass btClass = device.getBluetoothClass();
        if (btClass == null) {
            Log.w(TAG, "btClass = NULL");
        } else {
            int type = btClass.getDeviceClass();
            AudioSystem.sendParametersFromASysToApm("bluetooth_type=" + type);
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:22:0x008b  */
    /* JADX WARN: Removed duplicated region for block: B:24:0x00b7  */
    /* JADX WARN: Removed duplicated region for block: B:31:0x00ef A[Catch: all -> 0x019b, TryCatch #1 {, blocks: (B:19:0x007b, B:20:0x0082, B:23:0x008d, B:29:0x00e6, B:31:0x00ef, B:32:0x00f6, B:34:0x00fd, B:36:0x0109, B:39:0x0137, B:41:0x015f, B:45:0x0183, B:44:0x0164, B:46:0x018b, B:26:0x00bb, B:27:0x00e4), top: B:55:0x007b, inners: #0 }] */
    /* JADX WARN: Removed duplicated region for block: B:48:0x018e  */
    /* JADX WARN: Removed duplicated region for block: B:58:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void setMode_Pom(int r12, int r13, java.lang.String r14, android.os.IBinder r15) {
        /*
            Method dump skipped, instructions count: 414
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.audio.VivoAudioServiceImpl.setMode_Pom(int, int, java.lang.String, android.os.IBinder):void");
    }

    public void PomModeChangeBroadcast(int mode, int newpid, int pid, IBinder cb) {
        int currentPid;
        if (this.mAS == null) {
            return;
        }
        if (newpid != 0 && mode == 3) {
            currentPid = newpid;
        } else {
            currentPid = pid;
        }
        if (this.mVApm != null) {
            this.mVApm.recordPomAudioModeChanged(mode, currentPid, cb);
        }
        AudioService.sendMsg(this.mAudioHandler, 208, 2, mode, currentPid, cb, 0);
        VLog.d(TAG, "PomModeChangeBroadcast() onAudioModeChange mode:" + mode + ",currentPid:" + currentPid);
    }

    private class PomSetModeDeathHandler implements IBinder.DeathRecipient {
        private String mCaller;
        private IBinder mCb;
        private int mMode = 0;
        private int mPid;

        PomSetModeDeathHandler(IBinder cb, int pid, String Caller) {
            this.mCb = cb;
            this.mPid = pid;
            this.mCaller = Caller;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            int oldModeOwnerPid = 0;
            int newModeOwnerPid = 0;
            Log.w(VivoAudioServiceImpl.TAG, "setMode() client died");
            if (!VivoAudioServiceImpl.this.mPomSetModeRecoryHandlers.isEmpty()) {
                oldModeOwnerPid = ((PomSetModeDeathHandler) VivoAudioServiceImpl.this.mPomSetModeRecoryHandlers.get(0)).getPid();
            }
            int index = VivoAudioServiceImpl.this.mPomSetModeRecoryHandlers.indexOf(this);
            if (index < 0) {
                Log.w(VivoAudioServiceImpl.TAG, "unregistered setMode() client died");
            } else {
                newModeOwnerPid = VivoAudioServiceImpl.this.mAS.setModeIntFromPom(0, this.mCb, this.mPid, VivoAudioServiceImpl.TAG);
                try {
                    VivoAudioServiceImpl.this.mFeatureService.onAudioModeChange(-2, this.mPid, (IBinder) null);
                    Log.w(VivoAudioServiceImpl.TAG, "pom_new onAudioModeChange binderDied mode:MODE_INVALID,pid:" + this.mPid);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            if (newModeOwnerPid != oldModeOwnerPid && newModeOwnerPid != 0) {
                Log.i(VivoAudioServiceImpl.TAG, "In binderDied(), calling disconnectBluetoothSco()");
                VivoAudioServiceImpl.this.mAS.SetModeDisconnectBluetoothSco(newModeOwnerPid, this.mMode);
            }
        }

        public int getPid() {
            return this.mPid;
        }

        public void setMode(int mode) {
            this.mMode = mode;
        }

        public int getMode() {
            return this.mMode;
        }

        public IBinder getBinder() {
            return this.mCb;
        }

        public String getCaller() {
            return this.mCaller;
        }
    }

    public void PomRemoveSetModeDeathHandler(int pid) {
        synchronized (this.mPomSetModeRecoryHandlers) {
            Iterator iter = this.mPomSetModeRecoryHandlers.iterator();
            while (iter.hasNext()) {
                PomSetModeDeathHandler hdlr = iter.next();
                if (hdlr.getPid() == pid) {
                    Log.d(TAG, "rm pid:" + Binder.getCallingPid() + "from mPomSetModeRecoryHandlers");
                    iter.remove();
                    hdlr.getBinder().unlinkToDeath(hdlr, 0);
                    return;
                }
            }
        }
    }

    public class VivoVolumeStreamState {
        private final int mStreamType;
        private final String mVivoVolumeIndexSettingName;
        private final Intent mVolumeChanged;

        private VivoVolumeStreamState(String settingName, int streamType) {
            this.mVivoVolumeIndexSettingName = settingName;
            this.mStreamType = streamType;
            this.mVolumeChanged = new Intent("android.media.VOLUME_CHANGED_ACTION");
        }
    }

    public static class VivoVolumeStreamStateImpl implements IVivoAudioService.IVivoVolumeStreamState {
        public VivoVolumeStreamStateImpl(AudioService.VolumeStreamState vss, AudioService as, String settingName, int streamType) {
        }
    }

    private void dumpSetSpeakerphoneOnStack() {
        synchronized (this.mSetSpeakerphoneOnDeathHandler) {
            if (!this.mSetSpeakerphoneOnDeathHandler.isEmpty()) {
                Iterator iter = this.mSetSpeakerphoneOnDeathHandler.iterator();
                while (iter.hasNext()) {
                    SetSpeakerphoneOnDeathHandler h = iter.next();
                    Log.d(TAG, "###### SpeakerphoneOnClient, pid:" + h.getPid() + ", caller(" + h.getCaller() + ") state : " + h.getState());
                }
            } else {
                Log.d(TAG, "###### setSpeakerphoneOnClient is Empty !");
            }
        }
    }

    private class SetSpeakerphoneOnDeathHandler implements IBinder.DeathRecipient {
        private String mCaller;
        private IBinder mCb;
        private int mPid;
        private boolean mState;

        SetSpeakerphoneOnDeathHandler(IBinder cb, int pid, String callingPackage, boolean state) {
            this.mCb = cb;
            this.mPid = pid;
            this.mCaller = callingPackage;
            this.mState = state;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            synchronized (VivoAudioServiceImpl.this.mSetSpeakerphoneOnDeathHandler) {
                Log.w(VivoAudioServiceImpl.TAG, "SetSpeakerPhoneOnHandler() client died");
                int index = VivoAudioServiceImpl.this.mSetSpeakerphoneOnDeathHandler.indexOf(this);
                if (index < 0) {
                    Log.w(VivoAudioServiceImpl.TAG, "unregistered setSpeakerPhoneOnHandler() client died");
                } else {
                    Log.d(VivoAudioServiceImpl.TAG, "setSepakerphoneOn remove " + getPid());
                    VivoAudioServiceImpl.this.mSetSpeakerphoneOnDeathHandler.remove(this);
                }
            }
        }

        public int getPid() {
            return this.mPid;
        }

        public IBinder getBinder() {
            return this.mCb;
        }

        public String getCaller() {
            return this.mCaller;
        }

        public boolean getState() {
            return this.mState;
        }

        public void setState(boolean state) {
            this.mState = state;
        }
    }

    private static ITelecomService getITelecomService() {
        return ITelecomService.Stub.asInterface(ServiceManager.getService("telecom"));
    }

    public boolean isDialingOrInCall(String callingPackage) {
        VivoTelephonyApiParams ret;
        long identity = Binder.clearCallingIdentity();
        try {
            try {
                try {
                    try {
                        VivoTelephonyApiParams param = new VivoTelephonyApiParams("API_TAG_isDialingOrInCall");
                        param.put("callingPackage", callingPackage);
                        ITelecomService service = getITelecomService();
                        Method method = service.getClass().getMethod("vivoTelephonyApi", VivoTelephonyApiParams.class);
                        ret = (VivoTelephonyApiParams) method.invoke(service, param);
                    } catch (IllegalAccessException e) {
                        e.printStackTrace();
                    } catch (Exception e2) {
                        e2.printStackTrace();
                        Log.e(TAG, "isDialingOrInCall Exception");
                    }
                } catch (InvocationTargetException e3) {
                    e3.printStackTrace();
                }
            } catch (NoSuchMethodException e4) {
                e4.printStackTrace();
            }
            if (ret != null) {
                return ret.getAsBoolean("isDialingOrInCall").booleanValue();
            }
            Log.e(TAG, "isDialingOrInCall() vivoTelephonyApi return null!");
            return false;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public boolean isVoipPackage(String callingPackage) {
        ArrayList<String> packList = new ArrayList<>();
        if (this.mFeatureService == null) {
            return false;
        }
        this.mFeatureService.getPackageList(1, packList);
        for (int i = 0; i < packList.size(); i++) {
            if (callingPackage.equals(packList.get(i))) {
                return true;
            }
        }
        return false;
    }

    public static String getTopPkgName() {
        long ident = Binder.clearCallingIdentity();
        Binder.restoreCallingIdentity(ident);
        return "";
    }

    private boolean isCtsPackages(String packageName) {
        if (packageName == null || "".equals(packageName)) {
            return false;
        }
        for (int i = 0; i < CTS_PACKAGES.length; i++) {
            if (packageName.equals(CTS_PACKAGES[i])) {
                return true;
            }
        }
        return false;
    }

    public boolean checkChangeStreamVolumeAllow(int streamType, int curVolume, int value, int flags, String callingPackage, int uid, int pid, boolean isDirection) {
        this.mChangeStreamVolumeTime = SystemClock.elapsedRealtime();
        if (isCtsPackages(callingPackage) || this.mVApm == null) {
            return true;
        }
        boolean ret = this.mVApm.checkChangeVolumeEventForApp(streamType, curVolume, value, flags, callingPackage, uid, pid, isDirection);
        return ret;
    }

    /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:118:0x0289
        	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
        	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
        */
    /* JADX WARN: Removed duplicated region for block: B:87:0x020c  */
    /* JADX WARN: Removed duplicated region for block: B:88:0x0218  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean checkSetSpeakerAllow(android.os.IBinder r26, int r27, int r28, java.lang.String r29, int r30, boolean r31) {
        /*
            Method dump skipped, instructions count: 652
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.audio.VivoAudioServiceImpl.checkSetSpeakerAllow(android.os.IBinder, int, int, java.lang.String, int, boolean):boolean");
    }

    public boolean checkSetSpeakerSpecialPack(String callingPackage) {
        if (callingPackage == null) {
            return true;
        }
        if (!callingPackage.equals("com.tencent.mm") && !callingPackage.equals("com.tencent.mobileqq")) {
            return true;
        }
        return false;
    }

    private boolean muteGameAppForCall(int mode) {
        String fgAppName = null;
        boolean callActive = mode == 2 || isChatAppActive();
        if (0 == 0 || !callActive || this.mFeatureService == null) {
            return false;
        }
        ArrayList<String> packlists = new ArrayList<>();
        this.mFeatureService.getPackageList(12, packlists);
        for (int i = 0; i < packlists.size(); i++) {
            if (fgAppName.equals(packlists.get(i))) {
                VLog.i(TAG, "fgAppName: " + ((String) null) + " need control music vol!");
                return true;
            }
        }
        return false;
    }

    public void handleMusicStreamVolForVoip(int ctl) {
        if (FtFeature.isFeatureSupport("vivo.software.audio.abandommusicforcall")) {
            if (ctl == 1 && !this.mMuteMusicForVoip) {
                int device = this.mAS.getDeviceForStream(3);
                if (device != this.mMuteMusicDevForVoip && this.mMuteMusicDevForVoip != -1) {
                    handleMusicStreamVolForVoip(0);
                }
                this.mMuteMusicVolBackup = this.mAS.getStreamVolume(3);
                this.mMuteMusicDevForVoip = device;
                VLog.i(TAG, "handleMusicStreamVolForVoip , set music mute for device " + device + ", backup volume " + this.mMuteMusicVolBackup);
                this.mMuteMusicForVoip = true;
                return;
            }
            if (ctl == 0) {
                if (this.mMuteMusicVolBackup != -1 && this.mMuteMusicDevForVoip != -1) {
                    this.mAS.updateStreamVolume(3, this.mMuteMusicVolBackup, 0, this.mMuteMusicDevForVoip);
                    VLog.i(TAG, "handleMusicStreamVolForVoip , set music unmute for device " + this.mMuteMusicDevForVoip);
                    this.mMuteMusicForVoip = false;
                    this.mMuteMusicVolBackup = -1;
                    this.mMuteMusicDevForVoip = -1;
                    return;
                }
                return;
            }
            if (ctl == 2) {
                this.mMuteMusicForVoip = false;
                this.mMuteMusicVolBackup = -1;
                this.mMuteMusicDevForVoip = -1;
            }
        }
    }

    private void checkRecordEventForVoip() {
        if (!FtFeature.isFeatureSupport("vivo.software.audio.abandommusicforcall")) {
            return;
        }
        int iMuteGameAppForCall = 0;
        int mode = this.mAS.getMode();
        if (mode == 3 || mode == 2) {
            iMuteGameAppForCall = muteGameAppForCall(mode);
        }
        handleMusicStreamVolForVoip(iMuteGameAppForCall);
    }

    public boolean isChatAppActive() {
        int modeOwnerPid = this.mAS.getModeOwnerPidPublic();
        String packName = "";
        if (this.mFeatureService != null) {
            this.mFeatureService.getFeatureAudioUtilsInstance();
            packName = FeatureAudioUtils.getPkgNameByPid(modeOwnerPid);
        }
        boolean chatAppActive = false;
        List<AudioRecordingConfiguration> arcs = this.mAS.getActiveRecordingConfigurationsExt();
        int i = 0;
        while (true) {
            if (i >= arcs.size()) {
                break;
            }
            AudioRecordingConfiguration arc = arcs.get(i);
            if (packName == null || !packName.equals(arc.getClientPackageName()) || arc.getClientAudioSource() != 7) {
                i++;
            } else {
                VLog.i(TAG, "get voip pack :" + arc.getClientPackageName());
                chatAppActive = true;
                break;
            }
        }
        if (!chatAppActive || this.mFeatureService == null) {
            return false;
        }
        ArrayList<String> packlists = new ArrayList<>();
        this.mFeatureService.getPackageList(11, packlists);
        for (int i2 = 0; i2 < packlists.size(); i2++) {
            if (packName != null && packName.equals(packlists.get(i2))) {
                VLog.i(TAG, "chat app packName: " + packName + " is active!");
                return true;
            }
        }
        return false;
    }

    public boolean isCarKitDevice() throws NoSuchMethodException, ClassNotFoundException, SecurityException {
        Set<BluetoothDevice> devices;
        BluetoothAdapter mBluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        boolean connect = mBluetoothAdapter != null && mBluetoothAdapter.isEnabled() && mBluetoothAdapter.getProfileConnectionState(2) == 2;
        if (connect && (devices = mBluetoothAdapter.getBondedDevices()) != null) {
            for (BluetoothDevice device : devices) {
                if (device != null && device.isConnected()) {
                    boolean isCar = isCarKitDevice(device);
                    if (isCar) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean isCarKitDevice(BluetoothDevice device) throws NoSuchMethodException, ClassNotFoundException, SecurityException {
        if (device != null) {
            try {
                Class cls = Class.forName("android.bluetooth.BluetoothDevice");
                Method m = cls.getMethod("isCarKitDevice", new Class[0]);
                if (m != null) {
                    boolean isCar = ((Boolean) m.invoke(device, new Object[0])).booleanValue();
                    Log.d(TAG, "isCarKitDevice" + isCar);
                    return isCar;
                }
            } catch (Exception e) {
                Log.e(TAG, "Invoke method exception:", e);
            }
        }
        return false;
    }

    public boolean displaySafeVolumeWarning() {
        if (isCarKitDevice()) {
            return false;
        }
        return true;
    }

    public void triggerMsgForVoipVas() {
        AudioService.sendMsg(this.mAudioHandler, 209, 0, 0, 0, (Object) null, 500);
    }

    public void processVolumeEventForVivoAudio(int index, int streamType) {
        if (index != 0 && streamType == 3) {
            handleMusicStreamVolForVoip(2);
        }
    }

    public void registerVivoProcessObserver() {
        try {
            VSlog.d(TAG, "registerVivoProcessObserver");
            ActivityManagerNative.getDefault().registerVivoProcessObserver(this.mProcessObserver, 1);
        } catch (Exception e) {
            VSlog.e(TAG, "error registerVivoProcessObserver " + e);
        }
    }

    public void playerEvent(int piid, int event, int spid, int suid) {
        String packName = "";
        ArrayList<String> packList = new ArrayList<>();
        if (event == 2) {
            if (this.mFeatureService != null) {
                this.mFeatureService.getFeatureAudioUtilsInstance();
                packName = FeatureAudioUtils.getPkgNameByPid(spid);
            }
            this.mFeatureService.getPackageList(3, packList);
            if (packName == null || packList.size() == 0 || this.mFeatureService.isApplicationForeground(packName)) {
                return;
            }
            synchronized (this.mMutePiidMap) {
                int idx = 0;
                while (true) {
                    if (idx >= packList.size()) {
                        break;
                    }
                    if (!packName.contains(packList.get(idx))) {
                        idx++;
                    } else {
                        this.mMutePiidMap.put(Integer.valueOf(piid), 1);
                        break;
                    }
                }
            }
            return;
        }
        synchronized (this.mMutePiidMap) {
            if (this.mMutePiidMap.get(new Integer(piid)) != null) {
                this.mMutePiidMap.remove(new Integer(piid));
            }
        }
    }

    public void setMode(int mode, IBinder cb, String callingPackage) {
        if (this.mModeClientMap.get(callingPackage) != null) {
            this.mModeClientMap.remove(callingPackage);
        }
        this.mModeClientMap.put(callingPackage, Integer.valueOf(mode));
        if (this.mPlatformList.contains(SystemProperties.get(ISystemPropKey.PRODUCT_PLATFORM, ""))) {
            ArrayList<String> packList = new ArrayList<>();
            boolean isPackageInList = false;
            this.mFeatureService.getPackageList(4, packList);
            int i = 0;
            while (true) {
                if (i >= packList.size()) {
                    break;
                }
                if (!callingPackage.equals(packList.get(i))) {
                    i++;
                } else {
                    isPackageInList = true;
                    break;
                }
            }
            if (isPackageInList && mode == 3) {
                AudioSystem.setParameters("SetAudioCustomScene=App1");
            } else if (isPackageInList && mode != 3) {
                AudioSystem.setParameters("SetAudioCustomScene=default");
            }
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:28:0x0093, code lost:
    
        return -1;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int checkGetMode(int r10) {
        /*
            r9 = this;
            r0 = -1
            java.lang.String r1 = ""
            com.vivo.media.FeatureService r2 = r9.mFeatureService
            if (r2 != 0) goto L8
            return r0
        L8:
            int r2 = android.os.Binder.getCallingPid()
            com.vivo.media.FeatureService r3 = r9.mFeatureService
            if (r3 == 0) goto L19
            com.vivo.media.FeatureService r3 = r9.mFeatureService
            r3.getFeatureAudioUtilsInstance()
            java.lang.String r1 = com.vivo.media.FeatureAudioUtils.getPkgNameByPid(r2)
        L19:
            java.util.ArrayList r3 = new java.util.ArrayList
            r3.<init>()
            com.vivo.media.FeatureService r4 = r9.mFeatureService
            r5 = 0
            r4.getPackageList(r5, r3)
            int r4 = r3.size()
            if (r4 != 0) goto L2c
            return r0
        L2c:
            boolean r4 = android.text.TextUtils.isEmpty(r1)
            if (r4 == 0) goto L33
            return r0
        L33:
            r4 = 0
        L34:
            int r5 = r3.size()
            if (r4 >= r5) goto L93
            java.lang.Object r5 = r3.get(r4)
            java.lang.CharSequence r5 = (java.lang.CharSequence) r5
            boolean r5 = r1.contains(r5)
            if (r5 == 0) goto L90
            java.util.HashMap<java.lang.String, java.lang.Integer> r5 = r9.mModeClientMap
            java.lang.Object r5 = r5.get(r1)
            java.lang.String r6 = "VivoAudioServiceImpl"
            if (r5 != 0) goto L68
            java.lang.StringBuilder r5 = new java.lang.StringBuilder
            r5.<init>()
            java.lang.String r7 = "no history setMode of pckName "
            java.lang.StringBuilder r5 = r5.append(r7)
            java.lang.StringBuilder r5 = r5.append(r1)
            java.lang.String r5 = r5.toString()
            vivo.util.VSlog.i(r6, r5)
            goto L93
        L68:
            java.util.HashMap<java.lang.String, java.lang.Integer> r5 = r9.mModeClientMap
            java.lang.Object r5 = r5.get(r1)
            java.lang.Integer r5 = (java.lang.Integer) r5
            int r5 = r5.intValue()
            r7 = 3
            if (r10 != r7) goto L90
            if (r5 != 0) goto L90
            java.lang.StringBuilder r7 = new java.lang.StringBuilder
            r7.<init>()
            java.lang.String r8 = "change mode to 0 when current is : "
            java.lang.StringBuilder r7 = r7.append(r8)
            java.lang.StringBuilder r7 = r7.append(r10)
            java.lang.String r7 = r7.toString()
            vivo.util.VSlog.i(r6, r7)
            return r5
        L90:
            int r4 = r4 + 1
            goto L34
        L93:
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.audio.VivoAudioServiceImpl.checkGetMode(int):int");
    }

    public void systemReady() {
        BluetoothAdapter btAdapter = BluetoothAdapter.getDefaultAdapter();
        if (btAdapter != null) {
            btAdapter.getProfileProxy(this.mContext, this.mBluetoothProfileServiceListener, 1);
        }
        this.mVApm = VivoAudioPolicyManager.getInstanceInit();
        VLog.i(TAG, "systemReady mVApm get: " + this.mVApm);
        if (this.mVApm != null) {
            this.mVivoAudioServiceImpCallback = new VivoAudioServiceImpCallback();
            this.mVApm.setVivoAudioServiceImplListener(this.mVivoAudioServiceImpCallback);
        }
        onSystemReady();
    }

    private void onSystemReady() {
        boolean earpieceVoipCallHintEnable = SystemProperties.getBoolean("persist.vivo.audio.feature.voip_call_hint_for_earpiece.enable", false);
        VLog.d(TAG, "onSystemReady earpieceVoipCallHintEnable: " + earpieceVoipCallHintEnable + ", mFeatureService: " + this.mFeatureService + ", mAudioHandler: " + this.mAudioHandler);
        if (earpieceVoipCallHintEnable) {
            if (this.mFeatureService == null) {
                this.mFeatureService = this.mAS.getFeatureService();
            }
            this.mVoipOrCallHintDialogHandler = new VoipOrCallHintDialogHandler(this.mContext, this.mAudioHandler, this.mContentResolver, this.mFeatureService);
        }
    }

    public void recordBluetoothScoEvent(int pid, int uid, IBinder cb, int scoAudioMode, boolean on, boolean scoStatus) {
        if (this.mVApm != null) {
            this.mVApm.recordBluetoothScoEvent(pid, uid, cb, scoAudioMode, on, scoStatus);
        }
    }

    public void recordAudioModeEvent(int actureMode, int newpid, int uid, IBinder cb) {
        int mode = this.mAS.getMode();
        int modeOwnerPid = this.mAS.getModeOwnerPidPublic();
        if (actureMode == 1 && mTwsEarphoneConnectedState) {
            VLog.d(TAG, "recordAudioModeEvent() twsWearState == " + GetGlobalData(this.mContext, "key_earbud_status_origin"));
            if (GetGlobalData(this.mContext, "key_earbud_wear_monitor") != 1) {
                VLog.d(TAG, "recordAudioModeEvent() set TwsWearState to false when ringtone start and tws wear monitor is closed");
                AudioService.sendMsg(this.mAudioHandler, MSG.MSG_ON_VAPC_TWS_RINGTONE_EVENT, 2, 0, 0, (Object) null, 0);
            } else if (isTwsWeared(GetGlobalData(this.mContext, "key_earbud_status_origin"))) {
                VLog.d(TAG, "recordAudioModeEvent() set TwsWearState to true when ringtone start and tws weared");
                AudioService.sendMsg(this.mAudioHandler, MSG.MSG_ON_VAPC_TWS_RINGTONE_EVENT, 2, 1, 0, (Object) null, 0);
            }
        }
        recordSetModeEvent(actureMode, newpid, uid, cb);
        if (mode != 0 && modeOwnerPid != newpid) {
            return;
        }
        SystemClock.elapsedRealtime();
    }

    public void readRestrictionPolicy() {
        if (this.mDevicePolicManager != null) {
            int type = this.mDevicePolicManager.getCustomType();
            if (type > 0) {
                int policy = this.mDevicePolicManager.getRestrictionPolicy(null, 15, UserHandle.getCallingUserId());
                if (policy == 1) {
                    AudioSystem.setParameters("vivo_mic_mute=true");
                } else {
                    AudioSystem.setParameters("vivo_mic_mute=false");
                }
            }
        }
    }

    private void registerVivoPolicyListener() {
        if (this.mVivoPolicyManagerInternal != null) {
            this.mVivoPolicyManagerInternal.setVivoPolicyListener(new VivoPolicyManagerInternal.VivoPolicyListener() { // from class: com.android.server.audio.VivoAudioServiceImpl.5
                public void onVivoPolicyChanged(int poId) {
                    VLog.d(VivoAudioServiceImpl.TAG, "onVivoPolicyChanged");
                    if (poId == 0 || poId == 15) {
                        int policy = VivoAudioServiceImpl.this.mDevicePolicManager.getRestrictionPolicy(null, 15, UserHandle.getCallingUserId());
                        if (policy == 1) {
                            VLog.d(VivoAudioServiceImpl.TAG, "enable mic mute");
                            AudioSystem.setParameters("vivo_mic_mute=true");
                        } else {
                            VLog.d(VivoAudioServiceImpl.TAG, "disable mic mute");
                            AudioSystem.setParameters("vivo_mic_mute=false");
                        }
                    }
                }
            });
        } else {
            VLog.e(TAG, "mVivoPolicyManagerInternal is null, set vivo policy listener fail");
        }
    }

    public void restoreStreamVolumeMaxMin() {
        VLog.d(TAG, "restoreStreamVolumeMaxMin");
        if (AudioProductStrategy.getAudioProductStrategies().size() > 0) {
            int numStreamTypes = AudioSystem.getNumStreamTypes();
            for (int streamType = numStreamTypes - 1; streamType >= 0; streamType--) {
                AudioAttributes attr = AudioProductStrategy.getAudioAttributesForStrategyWithLegacyStreamType(streamType);
                int maxVolume = AudioSystem.getMaxVolumeIndexForAttributes(attr);
                int minVolume = AudioSystem.getMinVolumeIndexForAttributes(attr);
                VLog.d(TAG, "AudioNative STREAMTYPE (" + streamType + ") MAX (" + maxVolume + ") MIN (" + minVolume + ")");
                if (maxVolume == -1 || minVolume == -1) {
                    int mIndexMax = this.MAX_STREAM_VOLUME[streamType] * 10;
                    int mIndexMin = this.MIN_STREAM_VOLUME[streamType] * 10;
                    VLog.d(TAG, "AudioNative STREAMTYPE (" + streamType + ") MAX/MIN volume error! reinit.... MAX (" + mIndexMax + ") MIN (" + mIndexMin + ")");
                    AudioSystem.initStreamVolume(streamType, mIndexMin / 10, mIndexMax / 10);
                }
            }
        }
    }

    public void playSoundEffectVolumeWithApp(int effectType, float volume, int pid, String packageName) {
        if (shouldBlockAudioForAppShare(pid, packageName)) {
            return;
        }
        this.mAS.playSoundEffectVolume(effectType, volume);
    }

    public void notifyAppSharePackageChanged(String packageName, int userId) {
    }

    public void updateAppShareInputHandle(boolean isControlledByRemote) {
    }

    private void initAppShareController() {
    }

    private boolean shouldBlockAudioForAppShare(int pid, String packageName) {
        return false;
    }

    public boolean shouldBlockSetStreamVolumeForAppShare(String packageName, int userId) {
        return false;
    }

    public void recordSetModeEvent(int mode, int newpid, int uid, IBinder cb) {
        if (this.mVApm != null) {
            this.mVApm.recordSetModeEvent(mode, newpid, uid, cb);
        }
    }

    public void setVivoAudioPolicyParameters(String keysValue) {
        if (keysValue.startsWith("startBluetoothSco=")) {
            boolean vos = "vos".equals(FtBuild.getOsName());
            this.mBluetoothType = Integer.parseInt(keysValue.substring("startBluetoothSco=".length()));
            VLog.d(TAG, "setVivoAudioPolicyParameters " + keysValue + ", vos " + vos + ", state " + mTwsEarphoneConnectedState + ", mBluetoothType " + this.mBluetoothType);
            if (mTwsEarphoneConnectedState) {
                bindTwsService(true);
                return;
            }
            return;
        }
        if (this.mVApm != null) {
            this.mVApm.setVivoAudioPolicyParameters(keysValue);
        }
    }

    public String getVivoAudioPolicyParameters(String keys) {
        if (this.mVApm == null) {
            return "";
        }
        String result = this.mVApm.getVivoAudioPolicyParameters(keys);
        return result;
    }

    public class VivoAppInfo {
        private IBinder mCb;
        private int mMode;
        private int mPid;
        private String mPkgName;
        private boolean mSpeakerState;
        private int mUid;

        public VivoAppInfo(int pid, int uid, IBinder cb) {
            this.mPid = pid;
            this.mUid = uid;
            this.mCb = cb;
        }

        public int getPid() {
            return this.mPid;
        }

        public int getUid() {
            return this.mUid;
        }

        public String getPkgName() {
            return this.mPkgName;
        }

        public void setPkgName(String pkgName) {
            this.mPkgName = pkgName;
        }

        public IBinder getCb() {
            return this.mCb;
        }

        public boolean getSpeakerState() {
            return this.mSpeakerState;
        }

        public void setSpeakerState(boolean state) {
            this.mSpeakerState = state;
        }

        public int getMode() {
            return this.mMode;
        }

        public void setMode(int mode) {
            this.mMode = mode;
        }
    }

    public class VivoAudioServiceImpCallback implements VivoAudioPolicyManager.VivoAudioServiceImplListener {
        public VivoAudioServiceImpCallback() {
        }

        public boolean onStartBluetoothScoByAudioPolicy(IBinder cb, int pid, int uid) {
            if (VivoAudioServiceImpl.this.mAS != null) {
                VivoAppInfo appInfo = VivoAudioServiceImpl.this.new VivoAppInfo(pid, uid, cb);
                appInfo.setMode(0);
                AudioService audioService = VivoAudioServiceImpl.this.mAS;
                AudioService.sendMsg(VivoAudioServiceImpl.this.mAudioHandler, MSG.MSG_ON_VAPC_STARTBTSCO_EVENT, 2, 0, 0, appInfo, 0);
            }
            return false;
        }

        public boolean onStopBluetoothScoByAudioPolicy(IBinder cb, int pid, int uid) {
            if (VivoAudioServiceImpl.this.mAS != null) {
                VivoAppInfo appInfo = VivoAudioServiceImpl.this.new VivoAppInfo(pid, uid, cb);
                AudioService audioService = VivoAudioServiceImpl.this.mAS;
                AudioService.sendMsg(VivoAudioServiceImpl.this.mAudioHandler, MSG.MSG_ON_VAPC_STOPBTSCO_EVENT, 2, 0, 0, appInfo, 0);
            }
            return false;
        }

        public boolean onSetSpeakerphoneOnByAudioPolicy(boolean on, IBinder cb, int pid, String callingPackage) {
            if (VivoAudioServiceImpl.this.mAS != null) {
                VivoAppInfo appInfo = VivoAudioServiceImpl.this.new VivoAppInfo(pid, -1, cb);
                appInfo.setSpeakerState(on);
                appInfo.setPkgName(callingPackage);
                AudioService audioService = VivoAudioServiceImpl.this.mAS;
                AudioService.sendMsg(VivoAudioServiceImpl.this.mAudioHandler, MSG.MSG_ON_VAPC_SETSPEAKERPHONE_EVENT, 2, 0, 0, appInfo, 0);
            }
            return false;
        }

        public boolean onSetModeByAudioPolicy(int mode, IBinder cb, int pid, int uid, String callingPackage) {
            if (VivoAudioServiceImpl.this.mAS != null) {
                VivoAppInfo appInfo = VivoAudioServiceImpl.this.new VivoAppInfo(pid, uid, cb);
                appInfo.setMode(mode);
                appInfo.setPkgName(callingPackage);
                AudioService audioService = VivoAudioServiceImpl.this.mAS;
                AudioService.sendMsg(VivoAudioServiceImpl.this.mAudioHandler, 304, 2, 0, 0, appInfo, 0);
            }
            return false;
        }
    }

    class ChangeContentObserver extends ContentObserver {
        public ChangeContentObserver(Handler handler) {
            super(handler);
        }

        public ChangeContentObserver() {
            super(new Handler());
            VLog.d(VivoAudioServiceImpl.TAG, "twstest ChangeContentObserver init..");
        }

        /* JADX WARN: Removed duplicated region for block: B:7:0x0023  */
        @Override // android.database.ContentObserver
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void onChange(boolean r12) {
            /*
                r11 = this;
                super.onChange(r12)
                com.android.server.audio.VivoAudioServiceImpl r0 = com.android.server.audio.VivoAudioServiceImpl.this
                android.content.Context r0 = r0.mContext
                java.lang.String r1 = "key_earbud_status_origin"
                int r0 = com.android.server.audio.VivoAudioServiceImpl.GetGlobalData(r0, r1)
                com.android.server.audio.VivoAudioServiceImpl r1 = com.android.server.audio.VivoAudioServiceImpl.this
                android.content.Context r1 = r1.mContext
                java.lang.String r2 = "key_earbud_wear_monitor"
                int r1 = com.android.server.audio.VivoAudioServiceImpl.GetGlobalData(r1, r2)
                boolean r2 = com.android.server.audio.VivoAudioServiceImpl.isTwsWeared(r0)
                if (r2 == 0) goto L23
                r2 = 1
                if (r1 != r2) goto L23
                goto L24
            L23:
                r2 = 0
            L24:
                boolean r3 = com.android.server.audio.VivoAudioServiceImpl.m469$$Nest$sfgetmTwsWearState()
                if (r3 == r2) goto L5e
                com.android.server.audio.VivoAudioServiceImpl.m472$$Nest$sfputmTwsWearState(r2)
                com.android.server.audio.VivoAudioServiceImpl r3 = com.android.server.audio.VivoAudioServiceImpl.this
                com.android.server.audio.AudioService r3 = r3.mAS
                if (r3 == 0) goto L5e
                boolean r3 = com.android.server.audio.VivoAudioServiceImpl.m469$$Nest$sfgetmTwsWearState()
                if (r3 == 0) goto L4c
                com.android.server.audio.VivoAudioServiceImpl r3 = com.android.server.audio.VivoAudioServiceImpl.this
                com.android.server.audio.AudioService r3 = r3.mAS
                com.android.server.audio.VivoAudioServiceImpl r3 = com.android.server.audio.VivoAudioServiceImpl.this
                com.android.server.audio.AudioService$AudioHandler r4 = r3.mAudioHandler
                r9 = 0
                r10 = 0
                r5 = 305(0x131, float:4.27E-43)
                r6 = 2
                r7 = 1
                r8 = 0
                com.android.server.audio.AudioService.sendMsg(r4, r5, r6, r7, r8, r9, r10)
                goto L5e
            L4c:
                com.android.server.audio.VivoAudioServiceImpl r3 = com.android.server.audio.VivoAudioServiceImpl.this
                com.android.server.audio.AudioService r3 = r3.mAS
                com.android.server.audio.VivoAudioServiceImpl r3 = com.android.server.audio.VivoAudioServiceImpl.this
                com.android.server.audio.AudioService$AudioHandler r4 = r3.mAudioHandler
                r9 = 0
                r10 = 0
                r5 = 305(0x131, float:4.27E-43)
                r6 = 2
                r7 = 0
                r8 = 0
                com.android.server.audio.AudioService.sendMsg(r4, r5, r6, r7, r8, r9, r10)
            L5e:
                return
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.audio.VivoAudioServiceImpl.ChangeContentObserver.onChange(boolean):void");
        }
    }

    public static int GetGlobalData(Context cxt, String name) {
        try {
            return Settings.Global.getInt(cxt.getContentResolver(), name, -1);
        } catch (Exception e) {
            VLog.i(TAG, "getRecorderRear(Context)> " + e.getMessage());
            return 0;
        }
    }

    public static boolean isTwsWeared(int state) {
        int leftStateBox = state & 1;
        int leftStateWear = state & 4;
        int rightStateBox = state & 2;
        int rightStateWear = state & 8;
        VLog.d(TAG, "isTwsWeared() leftStateBox: " + leftStateBox + " leftStateWear: " + leftStateWear + " rightStateBox: " + rightStateBox + " rightStateWear: " + rightStateWear + " state:" + state);
        if (leftStateWear == 0 && rightStateWear == 0) {
            return false;
        }
        VLog.d(TAG, "isTwsWeared() tws weared");
        return true;
    }
}
