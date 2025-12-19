package com.android.server.wm;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemProperties;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.WindowManagerPolicyConstants;
import com.android.server.am.ActivityManagerService;
import com.android.server.am.ProcessRecord;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.util.Arrays;
import java.util.List;
import vivo.app.vivocast.VivoCastManager;
import vivo.util.CastLog;

/* loaded from: classes.dex */
public class VivoEasyShareManager {
    private static final String ANYWHERE_CONTROL_SWITCH_STATUS = "anywhere_control_sharing";
    private static final String EASY_SHARE_FORCE_BRIGHTNESS_OFF = "easy_share_force_brightness_off";
    private static final String EASY_SHARE_PC_REJECT_STATE = "vivo_cast_pc_state";
    private static final String EASY_SHARE_PC_SHARING = "easy_share_pc_sharing";
    private static final String EASY_SHARE_REJECT_STATE = "vivo_cast_state";
    private static final String EASY_SHARE_SINK_SHARING = "easy_share_sink_sharing";
    private static final String KEY_SCREEN_SHARE_PACKAGES = "key_screen_share_protection_support_package_info";
    private static final String MEETING_CAST_SWITCH_STATUS = "screen_sharing_small_window_more_switch";
    private static final String TAG = "EasyShareManager";
    private Context mContext;
    private Handler mHandler;
    private static final boolean IS_OVERSEA = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private static VivoEasyShareManager sInstance = null;
    private ActivityManagerService mAms = null;
    private boolean mIsInPhoneSharing = false;
    private boolean mIsInPadSharing = false;
    private WindowManagerPolicyConstants.PointerEventListener mPointerEventListener = new WindowManagerPolicyConstants.PointerEventListener() { // from class: com.android.server.wm.VivoEasyShareManager.1
        public void onPointerEvent(MotionEvent motionEvent) {
            switch (motionEvent.getActionMasked()) {
                case 0:
                    VivoEasyShareManager.this.notifyTouchDeviceChanged(motionEvent);
                    break;
                case 1:
                    VivoEasyShareManager.this.notifyTouchDeviceChanged(motionEvent);
                    break;
            }
        }
    };
    boolean mAlreadyRegisterListener = false;
    private String mRunningProcess = null;
    private int mRunningDisplayId = -1;
    private int mScreenShareFlags = 0;
    private boolean mFreeformSkipSharedEnabled = false;
    private SceenShareFlagsChangedCallback mMeetingFlagsChangedCallback = null;
    private int mCastEventFlags = 0;
    private boolean mIsAWCDragMode = false;
    private boolean mIsInAwcSharing = false;
    boolean mIsInPadDragMode = false;
    int mPadCastRegistedListenerId = -1;

    public interface SceenShareFlagsChangedCallback {
        void notifyScreenShareFlagsChanged(boolean z);
    }

    public static VivoEasyShareManager getInstance() {
        if (sInstance == null) {
            synchronized (VivoEasyShareManager.class) {
                if (sInstance == null) {
                    sInstance = new VivoEasyShareManager();
                }
            }
        }
        return sInstance;
    }

    private VivoEasyShareManager() {
    }

    public void init(ActivityManagerService ams, Context context) {
        this.mAms = ams;
        this.mContext = context;
        this.mHandler = VivoCastServiceThread.getHandler();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void monitorPointerEvents() {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoEasyShareManager.2
            @Override // java.lang.Runnable
            public void run() {
                boolean monitor = VivoEasyShareManager.this.mIsInPhoneSharing || VivoEasyShareManager.this.mIsInPadSharing || VivoEasyShareManager.this.mIsInAwcSharing;
                CastLog.D(VivoEasyShareManager.TAG, "monitorPointerEvents monitor = " + monitor + " ,alreadyListener = " + VivoEasyShareManager.this.mAlreadyRegisterListener + " ,phoneSharing = " + VivoEasyShareManager.this.mIsInPhoneSharing + " ,padSharing = " + VivoEasyShareManager.this.mIsInPadSharing);
                if (monitor && !VivoEasyShareManager.this.mAlreadyRegisterListener) {
                    VivoEasyShareManager.this.mAlreadyRegisterListener = true;
                    VivoEasyShareManager.this.mAms.mWindowManager.registerPointerEventListener(VivoEasyShareManager.this.mPointerEventListener, 0);
                } else if (!monitor && VivoEasyShareManager.this.mAlreadyRegisterListener) {
                    VivoEasyShareManager.this.mAlreadyRegisterListener = false;
                    VivoEasyShareManager.this.mAms.mWindowManager.unregisterPointerEventListener(VivoEasyShareManager.this.mPointerEventListener, 0);
                }
            }
        });
    }

    private void resetEasyShareState() {
        Settings.Secure.putInt(this.mContext.getContentResolver(), EASY_SHARE_PC_SHARING, 0);
        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), EASY_SHARE_PC_SHARING, 0, 999);
        Settings.Secure.putInt(this.mContext.getContentResolver(), EASY_SHARE_SINK_SHARING, 0);
        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), EASY_SHARE_SINK_SHARING, 0, 999);
        Settings.Secure.putInt(this.mContext.getContentResolver(), EASY_SHARE_REJECT_STATE, 0);
        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), EASY_SHARE_REJECT_STATE, 0, 999);
        Settings.Secure.putInt(this.mContext.getContentResolver(), EASY_SHARE_PC_REJECT_STATE, 0);
        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), EASY_SHARE_PC_REJECT_STATE, 0, 999);
    }

    private void resetAwcShareState() {
        Settings.System.putInt(this.mContext.getContentResolver(), ANYWHERE_CONTROL_SWITCH_STATUS, 0);
        Settings.System.putIntForUser(this.mContext.getContentResolver(), ANYWHERE_CONTROL_SWITCH_STATUS, 0, 999);
    }

    public boolean isInPhoneSharing() {
        return this.mIsInPhoneSharing;
    }

    public boolean isInPadSharing() {
        return this.mIsInPadSharing;
    }

    public void installProviders() {
        CastLog.D(TAG, "installProviders.");
        resetEasyShareState();
        resetAwcShareState();
        this.mIsInPhoneSharing = false;
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(EASY_SHARE_PC_SHARING), false, new ContentObserver(VivoCastServiceThread.getHandler()) { // from class: com.android.server.wm.VivoEasyShareManager.3
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                super.onChange(selfChange);
                VivoEasyShareManager.this.mIsInPhoneSharing = Settings.Secure.getInt(VivoEasyShareManager.this.mContext.getContentResolver(), VivoEasyShareManager.EASY_SHARE_PC_SHARING, 0) == 1;
                CastLog.D(VivoEasyShareManager.TAG, "installProviders mIsInPhoneSharing = " + VivoEasyShareManager.this.mIsInPhoneSharing);
                VivoEasyShareManager.this.monitorPointerEvents();
                VivoCastModuleImpl.getInstance().notifyEasyShareWork(VivoEasyShareManager.this.mIsInPhoneSharing);
            }
        });
        this.mIsInPadSharing = false;
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(EASY_SHARE_SINK_SHARING), false, new ContentObserver(VivoCastServiceThread.getHandler()) { // from class: com.android.server.wm.VivoEasyShareManager.4
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                super.onChange(selfChange);
                VivoEasyShareManager.this.mIsInPadSharing = Settings.Secure.getInt(VivoEasyShareManager.this.mContext.getContentResolver(), VivoEasyShareManager.EASY_SHARE_SINK_SHARING, 0) == 1;
                CastLog.D(VivoEasyShareManager.TAG, "installProviders mIsInPadSharing = " + VivoEasyShareManager.this.mIsInPadSharing);
                VivoEasyShareManager.this.monitorPointerEvents();
            }
        });
        this.mIsInAwcSharing = false;
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(ANYWHERE_CONTROL_SWITCH_STATUS), false, new ContentObserver(VivoCastServiceThread.getHandler()) { // from class: com.android.server.wm.VivoEasyShareManager.5
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                super.onChange(selfChange);
                VivoEasyShareManager.this.mIsInAwcSharing = Settings.System.getInt(VivoEasyShareManager.this.mContext.getContentResolver(), VivoEasyShareManager.ANYWHERE_CONTROL_SWITCH_STATUS, 0) == 1;
                CastLog.D(VivoEasyShareManager.TAG, "installProviders isInAwcSharing = " + VivoEasyShareManager.this.mIsInAwcSharing);
                VivoEasyShareManager.this.monitorPointerEvents();
            }
        });
        if (IS_OVERSEA) {
            updateScreenShareFlagsForUsers();
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(MEETING_CAST_SWITCH_STATUS), false, new ContentObserver(VivoCastServiceThread.getHandler()) { // from class: com.android.server.wm.VivoEasyShareManager.6
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange) {
                    super.onChange(selfChange);
                    VivoEasyShareManager.this.updateScreenShareFlagsForUsers();
                }
            });
        } else {
            updateScreenShareFlags();
            this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor(MEETING_CAST_SWITCH_STATUS), false, new ContentObserver(VivoCastServiceThread.getHandler()) { // from class: com.android.server.wm.VivoEasyShareManager.7
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange) {
                    super.onChange(selfChange);
                    VivoEasyShareManager.this.updateScreenShareFlags();
                }
            });
        }
        updateScreenSharedPackages();
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY_SCREEN_SHARE_PACKAGES), false, new ContentObserver(VivoCastServiceThread.getHandler()) { // from class: com.android.server.wm.VivoEasyShareManager.8
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                super.onChange(selfChange);
                VivoEasyShareManager.this.updateScreenSharedPackages();
            }
        });
    }

    public void setRunningProcess(int displayId, String proc) {
        if (displayId == this.mRunningDisplayId && proc == null) {
            this.mRunningDisplayId = -1;
            this.mRunningProcess = null;
        } else if (proc != null) {
            if ("com.vivo.upnpserver".equals(proc) || "com.vivo.easyshare".equals(proc) || "com.vivo.pcsuite".equals(proc)) {
                CastLog.D(TAG, displayId + " setRunningProcess: " + proc);
                this.mRunningDisplayId = displayId;
                this.mRunningProcess = proc;
            }
        }
    }

    public void setDisplayStateProvider(SceenShareFlagsChangedCallback callback) {
        this.mMeetingFlagsChangedCallback = callback;
    }

    public boolean skipScreenShareForFreeform() {
        return this.mFreeformSkipSharedEnabled;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateScreenShareFlags() {
        this.mScreenShareFlags = Settings.Global.getInt(this.mContext.getContentResolver(), MEETING_CAST_SWITCH_STATUS, 0);
        this.mFreeformSkipSharedEnabled = (this.mScreenShareFlags & 1) != 0;
        VivoCastModuleImpl.getInstance().notifyScreenShareFlagsChanged(this.mFreeformSkipSharedEnabled);
        CastLog.D(TAG, "updateScreenShareFlags screenShareFlags = " + Integer.toHexString(this.mScreenShareFlags) + " ,skipSharing? " + this.mFreeformSkipSharedEnabled);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateScreenShareFlagsForUsers() {
        this.mScreenShareFlags = Settings.Secure.getInt(this.mContext.getContentResolver(), MEETING_CAST_SWITCH_STATUS, 0);
        this.mFreeformSkipSharedEnabled = (this.mScreenShareFlags & 1) != 0;
        VivoCastModuleImpl.getInstance().notifyScreenShareFlagsChanged(this.mFreeformSkipSharedEnabled);
        CastLog.D(TAG, "updateScreenShareFlagsForUsers screenShareFlags = " + Integer.toHexString(this.mScreenShareFlags) + " ,skipSharing? " + this.mFreeformSkipSharedEnabled);
    }

    public void updateScreenSharedPackages() {
        String screenShareSupportData = Settings.Secure.getString(this.mContext.getContentResolver(), KEY_SCREEN_SHARE_PACKAGES);
        CastLog.D(TAG, "updateScreenSharedPackages screenShareSupportData = " + screenShareSupportData);
        if (screenShareSupportData != null) {
            String[] packages = screenShareSupportData.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            List<String> packageList = Arrays.asList(packages);
            if (packageList.size() > 0) {
                VivoCastConfigManager.getInstance().updateConfigs(9, packageList);
            } else {
                CastLog.D(TAG, "updateScreenSharedPackages reset.");
                VivoCastConfigManager.getInstance().updateConfigs(9, null);
            }
        }
    }

    public void notifyTouchDeviceChanged(MotionEvent motionEvent) {
        if (this.mIsInAwcSharing && motionEvent.isFromSource(8194)) {
            if (motionEvent.getActionMasked() == 0) {
                this.mIsAWCDragMode = true;
                CastLog.D(TAG, "notifyMouseDeviceChanged down mark!");
            } else if (motionEvent.getActionMasked() == 1) {
                this.mIsAWCDragMode = false;
                CastLog.D(TAG, "notifyMouseDeviceChanged up mark!");
            }
        } else {
            this.mIsAWCDragMode = false;
        }
        if (!this.mIsInPhoneSharing && !this.mIsInPadSharing) {
            return;
        }
        int flags = motionEvent.getFlags();
        if ((flags & 524288) != (524288 & this.mCastEventFlags) || (flags & 131072) != (131072 & this.mCastEventFlags)) {
            this.mCastEventFlags = flags;
            CastLog.D(TAG, "notifyTouchDeviceChanged to " + Integer.toHexString(flags));
        }
    }

    public boolean isInPadDragMode() {
        if (!this.mIsInPhoneSharing && !this.mIsInPadSharing) {
            return false;
        }
        return this.mIsInPadDragMode;
    }

    public boolean isAWCDragMode() {
        return this.mIsAWCDragMode;
    }

    public boolean isMotionEventFromRemote() {
        return (this.mIsInPhoneSharing || this.mIsInPadSharing) && (this.mCastEventFlags & 524288) == 524288 && (this.mCastEventFlags & 131072) != 131072;
    }

    public boolean isDragDropFromRemote() {
        return (this.mIsInPhoneSharing || this.mIsInPadSharing) && (this.mCastEventFlags & 524288) == 524288;
    }

    public void sendDisplayEvent(int displayId, int event) {
        if (!VivoCastManager.isMiracastDisplay(displayId)) {
            return;
        }
        CastLog.D(TAG, "Display " + displayId + " sendDisplayEvent event: " + event + " ,RegistedListenerId = " + this.mPadCastRegistedListenerId);
        if (event == 1 && this.mPadCastRegistedListenerId == -1) {
            this.mPadCastRegistedListenerId = displayId;
            this.mAms.mWindowManager.registerPointerEventListener(this.mPointerEventListener, displayId);
        } else if (event == 3 && this.mPadCastRegistedListenerId == displayId) {
            this.mPadCastRegistedListenerId = -1;
            this.mAms.mWindowManager.unregisterPointerEventListener(this.mPointerEventListener, displayId);
        }
    }

    public void noteProcessExit(ProcessRecord proc) {
        if (this.mIsInPhoneSharing && this.mRunningProcess != null && this.mRunningProcess.equals(proc.processName)) {
            resetEasyShareState();
        } else if (this.mIsInPadSharing && "com.vivo.upnpserver".equals(proc.processName)) {
            resetEasyShareState();
        }
        if (this.mIsInAwcSharing && "com.vivo.anywherecontrol".equals(proc.processName)) {
            resetAwcShareState();
        }
    }

    public void notifyDragResult(int action, boolean result, String packageName) {
        if (this.mIsInPhoneSharing || this.mIsInPadSharing) {
            if (CastLog.DEBUG || action != 2) {
                CastLog.D(TAG, "notifyDragResult: " + action + " ,result = " + result + " ,pkg = " + packageName);
            }
            VivoSystemEventHelper.getInstance().notifyDragResult(action, result, packageName);
            return;
        }
        if (this.mIsInAwcSharing) {
            if (CastLog.DEBUG || action != 2) {
                CastLog.D(TAG, "AWC notifyDragResult: " + action + " ,result = " + result + " ,pkg = " + packageName);
            }
            VivoSystemEventHelper.getInstance().notifyDragResult(action, result, packageName);
        }
    }

    public boolean notifyDragStartedFromRemote(float x, float y, ClipData data) {
        this.mIsInPadDragMode = false;
        if (data != null) {
            try {
                ClipDescription clipDescription = data.getDescription();
                if (clipDescription != null && clipDescription.getLabel() != null && clipDescription.getLabel().equals("vpctophone")) {
                    CastLog.D(TAG, "notifyDragStartedFromRemote markPadDragMode.");
                    this.mIsInPadDragMode = true;
                }
            } catch (Exception e) {
            }
        }
        if (isDragDropFromRemote()) {
            CastLog.D(TAG, "notifyDragStartedFromRemote: " + x + " ,y = " + y + " ,data = " + data);
            VivoSystemEventHelper.getInstance().notifyDragStartedFromRemote(x, y, data);
            return true;
        }
        if (isAWCDragMode()) {
            CastLog.D(TAG, "awc notifyDragStartedFromRemote: " + x + " ,y = " + y + " ,data = " + data);
            VivoSystemEventHelper.getInstance().notifyDragStartedFromRemote(x, y, data);
        }
        return false;
    }

    public IBinder reportDropWindow(float x, float y, float rawX, float rawY, ClipData data, WindowState touchedWin) {
        if (data == null || touchedWin == null) {
            return null;
        }
        try {
            ClipDescription clipDescription = data.getDescription();
            if (clipDescription != null && clipDescription.getLabel() != null && (clipDescription.getLabel().equals("vpctophone") || clipDescription.getLabel().equals("vawcdrag"))) {
                CastLog.D(TAG, "notifyDropStartedFromRemote x=" + x + " y=" + y + ",data=" + data + ",touchedWin=" + touchedWin);
                float px = isInPadSharing() ? rawX : x;
                float py = isInPadSharing() ? rawY : y;
                VivoSystemEventHelper.getInstance().notifyDropStartedFromRemote((int) px, (int) py, data);
                IBinder clientToken = touchedWin.mClient.asBinder();
                return clientToken;
            }
        } catch (Exception e) {
            CastLog.W(TAG, "Exception thrown reportDropWindow ", e);
        }
        return null;
    }
}
