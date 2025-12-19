package com.android.server.policy;

import android.app.ActivityManager;
import android.app.ActivityTaskManager;
import android.app.IActivityTaskManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.database.ContentObserver;
import android.hardware.input.InputManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;
import android.os.PowerManager;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.inputmethod.InputMethodInfo;
import com.android.internal.policy.KeyInterceptionInfo;
import com.android.internal.policy.PhoneWindow;
import com.android.server.LocalServices;
import com.android.server.UnifiedConfigThread;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.android.server.input.InputManagerInternal;
import com.android.server.inputmethod.InputMethodManagerInternal;
import com.android.server.statusbar.StatusBarManagerInternal;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.ActivityTaskManagerInternal;
import com.android.server.wm.Task;
import com.android.server.wm.VivoFreeformWindowManager;
import com.android.server.wm.WindowState;
import com.vivo.common.utils.VLog;
import com.vivo.framework.configuration.ConfigurationManager;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.scene.list.InputMethodScene;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import vendor.pixelworks.hardware.display.Vendor2Config;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.StringList;

/* loaded from: classes.dex */
public class VivoKeyBoardControl {
    private static final String ACTION_INTENT = "action_intent";
    private static final String ACTION_SMART_SHOT = "vivo.action.ACTION_FLOAT_MAIN_WINDOW";
    private static final String CONFIG_NOT_CHANGE_KEY_IN_MAC_MODE_PATH = "/data/bbkcore/InputSystem_vivo_keyboard_1.xml";
    private static final int FN_LONG_PRESS_TIMEOUT = 1000;
    private static final String KEYBOARD_GAME_MAPPING = "keyboard_control_func_state";
    private static final String KEYBOARD_LAYOUT = "keyboard_layout";
    private static final int SCANCODE_LEFT_ALT_CMD = 56;
    private static final int SCANCODE_LEFT_CTRL = 29;
    private static final int SCANCODE_LEFT_WIN_OPTION = 125;
    private static final int SCANCODE_RIGHT_ALT_CMD = 100;
    private static final int SCANCODE_RIGHT_CTRL = 97;
    private static final String SEND_PACKAGE_NAME_INTENT = "send_package_name_intent";
    private static final String SMART_SHOT_PKG_NAME = "com.vivo.smartshot";
    private static final String SYSTEMUI_PKG = "com.android.systemui";
    private static final String TAG = "VivoKeyBoardControl";
    private static final String TAG_DISABLE_CHANGE_KEY_IN_MAC_MODE = "disable_change_key_in_mac_mode";
    private static final String TARGET_PANEL = "targetPanel";
    private static final String TARGET_PANEL_NOTIFICATION = "Notification";
    private static final String TARGET_PANEL_QSCENTER = "QSCenter";
    private static final String TOGGLE_NOTIFICATION_OR_QSCENTER = "com.vivo.action.TOGGLE_NOTIFICATION_SHADE";
    private static final String VIVO_SUPPORT_MULTITASK = "vivo.smartkeyboard.shortcut.multitask";
    private static final int WIN_CMD_LONG_PRESS_TIMEOUT = 1000;
    private String PAD_SWITCH_APP1;
    private String PAD_SWITCH_APP2;
    private String PAD_SWITCH_APP3;
    private ComponentName mActivityComponent;
    private AbsConfigurationManager mConfigurationManager;
    private Context mContext;
    private ActivityRecord mCurrentFocusActivityRecord;
    private WindowState mFocusedWindow;
    private Handler mHandler;
    private StringList mNotChangeKeyInMacModeStringList;
    private PhoneWindowManager mPhoneWindowManager;
    private PowerManager mPowerManager;
    private StatusBarManagerInternal mStatusBar;
    private WindowManagerPolicy mWindowManagerPolicy;
    private static int INSTALL = 0;
    private static int HIDEAPP = 1;
    private static int UNINSTALL = 2;
    private static int CLONE_INSTALL = 10;
    private static int CLONE_HIDEAPP = 11;
    private static int CLONE_UNINSTALL = 12;
    private static String SWITCH_APP1 = "launcher_app1";
    private static String SWITCH_APP2 = "launcher_app2";
    private static String SWITCH_APP3 = "launcher_app3";
    private String mLastTopResumePkg = null;
    private List<String> mDisableChangeKeyPkgInMacMode = new ArrayList();
    private List<String> mLocalDisableChangeKeyPkgInMacMode = new ArrayList<String>() { // from class: com.android.server.policy.VivoKeyBoardControl.1
        {
            add("net.huanci.hsjpro");
            add("com.popcap.pvz2cthdbbg");
        }
    };
    private boolean mIsCmdLeftDownForMac = false;
    private boolean mIsCmdRightDowForMac = false;
    private boolean mIsOptionLeftDownForMac = false;
    private boolean mIsCtrlLeftDownForMac = false;
    private boolean mIsCtrlRightDownForMac = false;
    private boolean mInMacMode = false;
    private boolean mShouldExchangeKeyForMacMode = false;
    private boolean mInMacModeForNative = false;
    private boolean mInKeyboardGameMapping = false;
    private boolean mIsFnDown = false;
    private boolean mHasShowInputMethodPicker = false;
    private boolean mLConsumed = false;
    private boolean mMetaKeyDownToWakeup = false;
    int mRecentAppsTriggerByKey = 0;
    private boolean mHadTriggerCtrlPgup = false;
    private FnLongPressRunnable mFnLongPressRunnable = new FnLongPressRunnable();
    private CmdLongPressRunnable mCmdLongPressRunnable = new CmdLongPressRunnable();
    private WinLongPressRunnable mWinLongPressRunnable = new WinLongPressRunnable();
    private ctrlPressunbindRunnable mCtrlunbindRunnable = new ctrlPressunbindRunnable();
    private long firstdownonleftctrl = 0;
    private long firstdownrightctrl = 0;
    private boolean isJoviVoiceServiceConnected = false;
    private Messenger mJoviInputService = null;
    private ServiceConnection mJoviVoiceServiceConnection = new ServiceConnection() { // from class: com.android.server.policy.VivoKeyBoardControl.4
        @Override // android.content.ServiceConnection
        public void onServiceConnected(ComponentName name, IBinder service) throws RemoteException {
            VivoKeyBoardControl.this.mJoviInputService = new Messenger(service);
            InputMethodManagerInternal immi = (InputMethodManagerInternal) LocalServices.getService(InputMethodManagerInternal.class);
            Bundle bundle = new Bundle();
            bundle.putString("previous_method", immi.getCurrentMethod());
            Message msg = Message.obtain((Handler) null, 1);
            msg.setData(bundle);
            if (VivoKeyBoardControl.this.mJoviInputService != null) {
                try {
                    VivoKeyBoardControl.this.mJoviInputService.send(msg);
                } catch (Exception e) {
                    VLog.d(VivoKeyBoardControl.TAG, "mJoviVoiceServiceConnection Exception is:" + e.toString());
                }
            }
        }

        @Override // android.content.ServiceConnection
        public void onServiceDisconnected(ComponentName name) {
        }
    };
    private Runnable mMayBeNeedChangeState = new Runnable() { // from class: com.android.server.policy.VivoKeyBoardControl.5
        @Override // java.lang.Runnable
        public void run() {
            String topResumePkg = VivoKeyBoardControl.this.mLastTopResumePkg;
            boolean shouldExchangeKey = VivoKeyBoardControl.this.mInMacMode;
            if (VivoKeyBoardControl.this.mInMacMode && (VivoKeyBoardControl.this.mInKeyboardGameMapping || VivoKeyBoardControl.this.isDisableChangeKeyInMacMode(topResumePkg))) {
                shouldExchangeKey = false;
            }
            if (VivoPolicyUtil.IS_LOG_OPEN) {
                VLog.d(VivoKeyBoardControl.TAG, " topResumePkg:" + topResumePkg + " mInKeyboardGameMapping:" + VivoKeyBoardControl.this.mInKeyboardGameMapping + " mShouldExchangeKeyForMacMode:" + VivoKeyBoardControl.this.mShouldExchangeKeyForMacMode + " shouldExchangeKey:" + shouldExchangeKey + " mInMacMode:" + VivoKeyBoardControl.this.mInMacMode + " mInMacModeForNative:" + VivoKeyBoardControl.this.mInMacModeForNative);
            }
            if (VivoKeyBoardControl.this.mShouldExchangeKeyForMacMode != shouldExchangeKey || VivoKeyBoardControl.this.mInMacModeForNative != VivoKeyBoardControl.this.mInMacMode) {
                VivoKeyBoardControl.this.mShouldExchangeKeyForMacMode = shouldExchangeKey;
                VivoKeyBoardControl.this.mInMacModeForNative = VivoKeyBoardControl.this.mInMacMode;
                ((InputManagerInternal) LocalServices.getService(InputManagerInternal.class)).setNeedExchangeKeyForMac(VivoKeyBoardControl.this.mInMacModeForNative, VivoKeyBoardControl.this.mShouldExchangeKeyForMacMode);
            }
        }
    };
    private Map<String, String> mAppStateMap = new HashMap();
    private BroadcastReceiver mPackageChangeReceiver = new BroadcastReceiver() { // from class: com.android.server.policy.VivoKeyBoardControl.6
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            String packageName = intent.getData().getSchemeSpecificPart();
            Bundle bundle = intent.getExtras();
            int userId = intent.getIntExtra("android.intent.extra.user_handle", 0);
            boolean isCloneApp = userId == 999;
            if ("android.intent.action.PACKAGE_ADDED".equals(action)) {
                VivoKeyBoardControl.this.updateAppSwitchSettingValue(isCloneApp ? VivoKeyBoardControl.CLONE_INSTALL : VivoKeyBoardControl.INSTALL, packageName, userId);
                return;
            }
            if ("android.intent.action.PACKAGE_REMOVED".equals(action)) {
                boolean unInstall = bundle.getBoolean("android.intent.extra.DATA_REMOVED");
                if (unInstall) {
                    VivoKeyBoardControl.this.updateAppSwitchSettingValue(isCloneApp ? VivoKeyBoardControl.CLONE_UNINSTALL : VivoKeyBoardControl.UNINSTALL, packageName, userId);
                } else {
                    VivoKeyBoardControl.this.updateAppSwitchSettingValue(isCloneApp ? VivoKeyBoardControl.CLONE_HIDEAPP : VivoKeyBoardControl.HIDEAPP, packageName, userId);
                }
            }
        }
    };
    ActivityTaskManagerInternal mActivityTaskManagerInternal = (ActivityTaskManagerInternal) LocalServices.getService(ActivityTaskManagerInternal.class);

    private final class FnLongPressRunnable implements Runnable {
        int deviceId;
        String focusPkg;

        private FnLongPressRunnable() {
            this.deviceId = 0;
            this.focusPkg = null;
        }

        @Override // java.lang.Runnable
        public void run() {
            VivoKeyBoardControl.senBroadcastToCloseShortcutsMenu(VivoKeyBoardControl.this.mContext, "long press Fn");
            VivoKeyBoardControl.this.showRecentApps("long press Fn");
            VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(VivoKeyBoardControl.this.mInMacMode ? 49 : 16, this.focusPkg, this.deviceId);
        }
    }

    private final class CmdLongPressRunnable implements Runnable {
        int deviceId;
        String focusPkg;

        private CmdLongPressRunnable() {
            this.deviceId = 0;
            this.focusPkg = null;
        }

        @Override // java.lang.Runnable
        public void run() {
            VivoKeyBoardControl.this.toggleKeyboardShortcutsMenu("long press Cmd", this.deviceId);
            VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(40, this.focusPkg, this.deviceId);
        }
    }

    private final class WinLongPressRunnable implements Runnable {
        int deviceId;
        String focusPkg;

        private WinLongPressRunnable() {
            this.deviceId = 0;
            this.focusPkg = null;
        }

        @Override // java.lang.Runnable
        public void run() {
            VivoKeyBoardControl.this.toggleKeyboardShortcutsMenu("long press win", this.deviceId);
            VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(14, this.focusPkg, this.deviceId);
        }
    }

    public VivoKeyBoardControl(Context context, Handler handler, PhoneWindowManager phoneWindowManager) {
        this.mContext = context;
        this.mHandler = handler;
        this.mPhoneWindowManager = phoneWindowManager;
        Settings.Global.putInt(context.getContentResolver(), VIVO_SUPPORT_MULTITASK, 1);
        IntentFilter intentFilter = new IntentFilter("android.intent.action.PACKAGE_ADDED");
        intentFilter.addAction("android.intent.action.PACKAGE_CHANGED");
        intentFilter.addAction("android.intent.action.PACKAGE_REMOVED");
        intentFilter.addDataScheme("package");
        this.mContext.registerReceiverAsUser(this.mPackageChangeReceiver, UserHandle.ALL, intentFilter, null, null, 2);
        new AppSwitchObserver(this.mHandler).observe();
        ContentObserver contentObserver = new ContentObserver(handler) { // from class: com.android.server.policy.VivoKeyBoardControl.2
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                VivoKeyBoardControl.this.onSettingsChange();
            }
        };
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEYBOARD_LAYOUT), false, contentObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEYBOARD_GAME_MAPPING), false, contentObserver, -1);
        onSettingsChange();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSettingsChange() {
        ContentResolver cr = this.mContext.getContentResolver();
        this.mInMacMode = Settings.Secure.getIntForUser(cr, KEYBOARD_LAYOUT, 0, -2) == 1;
        VDC_FOR_PAD_J_1.getInstance().updateIsMacMode(this.mInMacMode);
        this.mInKeyboardGameMapping = Settings.Secure.getIntForUser(cr, KEYBOARD_GAME_MAPPING, 0, -2) == 1;
        checkNeedChangeState();
        VLog.d(TAG, "mInMacMode:" + this.mInMacMode + " mInKeyboardGameMapping:" + this.mInKeyboardGameMapping);
    }

    public void onSystemReady() {
        this.mWindowManagerPolicy = (WindowManagerPolicy) LocalServices.getService(WindowManagerPolicy.class);
        this.mStatusBar = (StatusBarManagerInternal) LocalServices.getService(StatusBarManagerInternal.class);
        this.mPowerManager = (PowerManager) this.mContext.getSystemService("power");
        this.mConfigurationManager = ConfigurationManager.getInstance();
        UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.policy.VivoKeyBoardControl.3
            @Override // java.lang.Runnable
            public void run() {
                if (VivoPolicyUtil.IS_LOG_OPEN) {
                    VLog.d(VivoKeyBoardControl.TAG, "init config");
                }
                VivoKeyBoardControl.this.mNotChangeKeyInMacModeStringList = VivoKeyBoardControl.this.mConfigurationManager.getStringList(VivoKeyBoardControl.CONFIG_NOT_CHANGE_KEY_IN_MAC_MODE_PATH, VivoKeyBoardControl.TAG_DISABLE_CHANGE_KEY_IN_MAC_MODE);
                VivoKeyBoardControl.this.mConfigurationManager.registerObserver(VivoKeyBoardControl.this.mNotChangeKeyInMacModeStringList, new PolicyObserver());
                VivoKeyBoardControl.this.updateConfig();
            }
        });
    }

    public void onUserChange() {
        onSettingsChange();
        updateAppSwitchValue();
    }

    public int interceptKeyBeforeQueueing(KeyEvent event, int policyFlags, boolean isScreenOn, boolean keyguardActive) {
        int keyCode = event.getKeyCode();
        boolean down = event.getAction() == 0;
        int scanCode = event.getScanCode();
        if (this.mInMacMode && !isScreenOn && !down) {
            if (56 == scanCode) {
                this.mIsCmdLeftDownForMac = false;
            }
            if (100 == scanCode) {
                this.mIsCmdRightDowForMac = false;
            }
            if (29 == scanCode) {
                this.mIsCtrlLeftDownForMac = false;
            }
        }
        if (keyCode == 117) {
            if (down && event.getRepeatCount() == 0) {
                this.mMetaKeyDownToWakeup = !isScreenOn;
            }
            if (!down) {
                this.mMetaKeyDownToWakeup = false;
                return -100;
            }
            return -100;
        }
        return -100;
    }

    private final class ctrlPressunbindRunnable implements Runnable {
        private ctrlPressunbindRunnable() {
        }

        @Override // java.lang.Runnable
        public void run() {
            if (VivoKeyBoardControl.this.isJoviVoiceServiceConnected) {
                VivoKeyBoardControl.this.mContext.unbindService(VivoKeyBoardControl.this.mJoviVoiceServiceConnection);
                VivoKeyBoardControl.this.isJoviVoiceServiceConnected = false;
                VivoKeyBoardControl.this.mJoviInputService = null;
            }
        }
    }

    public int interceptKeyBeforeDispatching(KeyInterceptionInfo keyInterceptionInfo, KeyEvent event, int policyFlags, boolean keyguardOn) {
        int version;
        String owningPkg;
        String owningPkg2;
        String owningPkg3;
        int version2;
        int version3;
        String str;
        String targetPackage;
        int keyCode = event.getKeyCode();
        boolean down = event.getAction() == 0;
        int repeatCount = event.getRepeatCount();
        int scanCode = event.getScanCode();
        InputDevice inputDevice = InputDevice.getDevice(event.getDeviceId());
        boolean isFromVivoKeyBoard = inputDevice == null ? false : inputDevice.isVivoKeyBoardTouchPad();
        boolean isSupportMacMode = isFromVivoKeyBoard && InputDevice.CheckSupportMacMode(inputDevice.getVivoKeyboardTouchPadVersion());
        String owningPkg4 = keyInterceptionInfo != null ? keyInterceptionInfo.mOwningPackage : null;
        this.mCurrentFocusActivityRecord = this.mActivityTaskManagerInternal.getTopActivityRecord();
        this.mActivityComponent = this.mCurrentFocusActivityRecord != null ? this.mCurrentFocusActivityRecord.mActivityComponent : null;
        int version4 = inputDevice != null ? inputDevice.getVivoKeyboardTouchPadVersion() : -1;
        this.mFocusedWindow = this.mPhoneWindowManager.getFocusedWindow();
        if (521 == keyCode) {
            this.mIsFnDown = down;
        }
        if (56 == scanCode) {
            this.mIsCmdLeftDownForMac = down;
        }
        if (100 == scanCode) {
            this.mIsCmdRightDowForMac = down;
        }
        if (125 == scanCode) {
            this.mIsOptionLeftDownForMac = down;
        }
        if (29 != scanCode) {
            version = version4;
            owningPkg = owningPkg4;
            owningPkg2 = "methodcount:";
        } else {
            if (!down) {
                version = version4;
                owningPkg = owningPkg4;
                owningPkg2 = "methodcount:";
            } else {
                if (this.isJoviVoiceServiceConnected) {
                    this.mHandler.removeCallbacks(this.mCtrlunbindRunnable);
                    this.mContext.unbindService(this.mJoviVoiceServiceConnection);
                    this.isJoviVoiceServiceConnected = false;
                    this.mJoviInputService = null;
                }
                InputMethodManagerInternal immi = (InputMethodManagerInternal) LocalServices.getService(InputMethodManagerInternal.class);
                String currentmethod = immi.getCurrentMethod();
                version = version4;
                List<InputMethodInfo> list = immi.getEnabledInputMethodListAsUser(ActivityManager.getCurrentUser());
                int enableInputMethodCount = list != null ? list.size() : 0;
                String targetPackage2 = "";
                if (enableInputMethodCount > 0) {
                    owningPkg = owningPkg4;
                    int i = 0;
                    while (true) {
                        if (i < list.size()) {
                            if (!list.get(i).isSystem() || !list.get(i).getPackageName().contains(InputMethodScene.PKG_JOVI)) {
                                i++;
                            } else {
                                targetPackage2 = list.get(i).getPackageName();
                                break;
                            }
                        } else {
                            break;
                        }
                    }
                    targetPackage = targetPackage2;
                } else {
                    owningPkg = owningPkg4;
                    VLog.d(TAG, "methodcount:" + enableInputMethodCount + ", not trigger double ctrl to weak joviInput");
                    targetPackage = "";
                }
                if (Math.abs(System.currentTimeMillis() - this.firstdownonleftctrl) >= 300 || !immi.hasFocusforinput() || repeatCount != 0 || "".equals(targetPackage)) {
                    owningPkg2 = "methodcount:";
                } else {
                    VLog.d(TAG, "send a boradcast to com.vivo.ai.ime.pad----currentmethod:" + currentmethod);
                    Intent intent = new Intent(targetPackage + ".onekeyvoice");
                    intent.setPackage(targetPackage);
                    this.isJoviVoiceServiceConnected = this.mContext.bindService(intent, this.mJoviVoiceServiceConnection, 1);
                    owningPkg2 = "methodcount:";
                    this.mHandler.postDelayed(this.mCtrlunbindRunnable, 10000L);
                }
                this.firstdownonleftctrl = System.currentTimeMillis();
            }
            this.mIsCtrlLeftDownForMac = down;
            if (!down && this.mHasShowInputMethodPicker) {
                this.mHasShowInputMethodPicker = false;
                ((InputMethodManagerInternal) LocalServices.getService(InputMethodManagerInternal.class)).hideInputMethodPickerAndTriggerSwitchMethodForPAD();
                VLog.d(TAG, "hideInputMethodPicker");
            }
        }
        if (97 == scanCode) {
            if (down) {
                if (this.isJoviVoiceServiceConnected) {
                    this.mHandler.removeCallbacks(this.mCtrlunbindRunnable);
                    this.mContext.unbindService(this.mJoviVoiceServiceConnection);
                    this.isJoviVoiceServiceConnected = false;
                    this.mJoviInputService = null;
                }
                InputMethodManagerInternal immi2 = (InputMethodManagerInternal) LocalServices.getService(InputMethodManagerInternal.class);
                String currentmethod2 = immi2.getCurrentMethod();
                List<InputMethodInfo> list2 = immi2.getEnabledInputMethodListAsUser(ActivityManager.getCurrentUser());
                int enableInputMethodCount2 = list2 != null ? list2.size() : 0;
                String targetPackage3 = "";
                if (enableInputMethodCount2 > 0) {
                    int i2 = 0;
                    while (true) {
                        if (i2 < list2.size()) {
                            if (!list2.get(i2).isSystem() || !list2.get(i2).getPackageName().contains(InputMethodScene.PKG_JOVI)) {
                                i2++;
                            } else {
                                targetPackage3 = list2.get(i2).getPackageName();
                                break;
                            }
                        } else {
                            break;
                        }
                    }
                    str = owningPkg2;
                } else {
                    str = owningPkg2;
                    VLog.d(TAG, str + enableInputMethodCount2 + ", not trigger double ctrl to weak joviInput");
                }
                owningPkg2 = str;
                if (Math.abs(System.currentTimeMillis() - this.firstdownrightctrl) < 300 && immi2.hasFocusforinput() && repeatCount == 0 && !"".equals(targetPackage3)) {
                    VLog.d(TAG, "send a boradcast to com.vivo.ai.ime.----currentmethod:" + currentmethod2);
                    Intent intent2 = new Intent(targetPackage3 + ".onekeyvoice");
                    intent2.setPackage(targetPackage3);
                    this.isJoviVoiceServiceConnected = this.mContext.bindService(intent2, this.mJoviVoiceServiceConnection, 1);
                    this.mHandler.postDelayed(this.mCtrlunbindRunnable, 10000L);
                }
                this.firstdownrightctrl = System.currentTimeMillis();
            }
            this.mIsCtrlRightDownForMac = down;
            if (!down && this.mHasShowInputMethodPicker) {
                this.mHasShowInputMethodPicker = false;
                ((InputMethodManagerInternal) LocalServices.getService(InputMethodManagerInternal.class)).hideInputMethodPickerAndTriggerSwitchMethodForPAD();
                VLog.d(TAG, "hideInputMethodPicker");
            }
        }
        StringBuilder sb = new StringBuilder();
        if (this.mInMacMode) {
            sb.append(" CmdLeftDown:").append(this.mIsCmdLeftDownForMac).append("CmdRightDow:").append(this.mIsCmdRightDowForMac).append("OptionLeftDown:").append(this.mIsOptionLeftDownForMac).append("CtrlLeftDown:").append(this.mIsCtrlLeftDownForMac).append("CtrlRightDow:").append(this.mIsCtrlRightDownForMac);
        }
        VLog.d(TAG, "keycode:" + KeyEvent.keyCodeToString(keyCode) + " scanCode:" + scanCode + " down:" + down + " keyguard:" + keyguardOn + " keyboardVersion:" + (inputDevice != null ? Integer.valueOf(inputDevice.getVivoKeyboardTouchPadVersion()) : "null") + " mInMacMode:" + this.mInMacMode + " mIsFnDown:" + this.mIsFnDown + " metaState=" + KeyEvent.metaStateToString(event.getMetaState()) + sb.toString() + ", focusWindow: " + this.mFocusedWindow);
        if (keyCode == 521) {
            if (down && repeatCount == 0 && !keyguardOn) {
                this.mHandler.removeCallbacks(this.mFnLongPressRunnable);
                this.mFnLongPressRunnable.deviceId = event.getDeviceId();
                owningPkg3 = owningPkg;
                this.mFnLongPressRunnable.focusPkg = owningPkg3;
                this.mHandler.postDelayed(this.mFnLongPressRunnable, 1000L);
            } else {
                owningPkg3 = owningPkg;
            }
            if (!down) {
                this.mHandler.removeCallbacks(this.mFnLongPressRunnable);
            }
        } else {
            owningPkg3 = owningPkg;
            if (this.mHandler.hasCallbacks(this.mFnLongPressRunnable)) {
                this.mHandler.removeCallbacks(this.mFnLongPressRunnable);
            }
        }
        if (keyCode == 526 && down && repeatCount == 0 && isUserSetupComplete() && !keyguardOn) {
            triggerAreaScreenshot("KEYCODE_SIDEVU_SONAR");
            return -1;
        }
        if (keyCode == 528 && down && repeatCount == 0 && isUserSetupComplete()) {
            senBroadcastToCloseShortcutsMenu(this.mContext, "KEYCODE_GLOBAL_SEARCH");
            if (!QoSConstants.PKG_NAME_GLOBAL_SEARCH.equals(owningPkg3)) {
                sendCloseSystemWindows();
                startGlobalSearch("KEYCODE_GLOBAL_SEARCH");
            }
            return -1;
        }
        if (keyCode == 527 && down && repeatCount == 0 && isUserSetupComplete() && !keyguardOn) {
            sendCloseSystemWindows();
            triggerStartOrStopRecordScreen("KEYCODE_SCREEN_RECORD");
            return -1;
        }
        if (down && repeatCount == 0 && isUserSetupComplete()) {
            switch (keyCode) {
                case Vendor2Config.WHITE_POINT_SHIFT /* 523 */:
                    String result = checkAppSettings(this.PAD_SWITCH_APP1);
                    if (!result.equals(String.valueOf(INSTALL))) {
                        sendAppResultBroadcast(result, 1);
                        break;
                    }
                    break;
                case Vendor2Config.PANEL_OEM_ID /* 524 */:
                    String result2 = checkAppSettings(this.PAD_SWITCH_APP2);
                    if (!result2.equals(String.valueOf(INSTALL))) {
                        sendAppResultBroadcast(result2, 2);
                        break;
                    }
                    break;
                case Vendor2Config.BRIGHTNESS_BLEND_CURVE /* 525 */:
                    String result3 = checkAppSettings(this.PAD_SWITCH_APP3);
                    if (!result3.equals(String.valueOf(INSTALL))) {
                        sendAppResultBroadcast(result3, 3);
                        break;
                    }
                    break;
            }
            return -1;
        }
        if (isFromVivoKeyBoard) {
            switch (keyCode) {
                case 24:
                    if (down && event.getRepeatCount() == 0) {
                        VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(this.mInMacMode ? 65 : 32, owningPkg3, event.getDeviceId());
                        break;
                    }
                    break;
                case 25:
                    if (down && event.getRepeatCount() == 0) {
                        VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(this.mInMacMode ? 64 : 31, owningPkg3, event.getDeviceId());
                        break;
                    }
                    break;
                case 164:
                    if (down && event.getRepeatCount() == 0) {
                        VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(this.mInMacMode ? 63 : 30, owningPkg3, event.getDeviceId());
                        break;
                    }
                    break;
            }
        }
        if (!this.mInMacMode || !isSupportMacMode || (scanCode != 56 && scanCode != 100)) {
            if (this.mHandler.hasCallbacks(this.mCmdLongPressRunnable)) {
                this.mHandler.removeCallbacks(this.mCmdLongPressRunnable);
            }
        } else {
            if (down && repeatCount == 0 && !keyguardOn) {
                this.mHandler.removeCallbacks(this.mCmdLongPressRunnable);
                this.mCmdLongPressRunnable.deviceId = event.getDeviceId();
                this.mCmdLongPressRunnable.focusPkg = owningPkg3;
                this.mHandler.postDelayed(this.mCmdLongPressRunnable, 1000L);
            }
            if (!down) {
                this.mHandler.removeCallbacks(this.mCmdLongPressRunnable);
            }
        }
        if (keyCode != 117) {
            if (this.mHandler.hasCallbacks(this.mWinLongPressRunnable)) {
                this.mHandler.removeCallbacks(this.mWinLongPressRunnable);
            }
        } else {
            if (down && repeatCount == 0 && !keyguardOn) {
                this.mHandler.removeCallbacks(this.mWinLongPressRunnable);
                this.mWinLongPressRunnable.deviceId = event.getDeviceId();
                this.mWinLongPressRunnable.focusPkg = owningPkg3;
                this.mHandler.postDelayed(this.mWinLongPressRunnable, 1000L);
            }
            if (!down) {
                this.mHandler.removeCallbacks(this.mWinLongPressRunnable);
            }
        }
        if (!this.mInMacMode || !isSupportMacMode) {
            String str2 = owningPkg2;
            int version5 = version;
            if (isFromVivoKeyBoard) {
                switch (keyCode) {
                    case 19:
                        if (down && repeatCount == 0 && event.isMetaPressed()) {
                            VLog.d(TAG, "Combination Key Win + ↑");
                            exitFreeFormOrMultiWindow(this.mCurrentFocusActivityRecord);
                            return -1;
                        }
                        break;
                    case 20:
                        if (down && repeatCount == 0 && event.isMetaPressed()) {
                            VLog.d(TAG, "Combination Key Win + ↓");
                            startFreeform(owningPkg3, this.mActivityComponent);
                            return -1;
                        }
                        break;
                    case 21:
                        if (down && repeatCount == 0 && event.isMetaPressed()) {
                            VLog.d(TAG, "Combination Key Win + ←");
                            enterSplitWithFocusTask(1, this.mCurrentFocusActivityRecord);
                            return -1;
                        }
                        break;
                    case 22:
                        if (down && repeatCount == 0 && event.isMetaPressed()) {
                            VLog.d(TAG, "Combination Key Win + →");
                            enterSplitWithFocusTask(3, this.mCurrentFocusActivityRecord);
                            return -1;
                        }
                        break;
                    case 29:
                        if (down && repeatCount == 0 && event.isMetaPressed() && isUserSetupComplete()) {
                            VLog.d(TAG, "Combination Key Win + A");
                            toggleNotificationOrQScenter(TARGET_PANEL_QSCENTER, "Win+A");
                            VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(23, owningPkg3, event.getDeviceId());
                            return -1;
                        }
                        break;
                    case 32:
                        if (!down || repeatCount != 0 || !event.isMetaPressed() || event.isAltPressed()) {
                            break;
                        } else {
                            VLog.d(TAG, "version  is " + version5);
                            if (version5 < 5) {
                                startLauncherDock("win+D");
                            } else if (!keyguardOn) {
                                this.mPhoneWindowManager.launchHomeFromHotKey(0, true, true);
                            }
                            VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(11, keyInterceptionInfo != null ? keyInterceptionInfo.mOwningPackage : null, event.getDeviceId());
                            return -1;
                        }
                    case 33:
                        if (!down || repeatCount != 0 || !event.isMetaPressed()) {
                            break;
                        } else {
                            VLog.d(TAG, "Combination Key Win + E");
                            senBroadcastToCloseShortcutsMenu(this.mContext, "Win+E");
                            if (!"com.android.filemanager".equals(owningPkg3)) {
                                sendCloseSystemWindows();
                                startApp("com.android.filemanager", "win+E");
                                VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(22, owningPkg3, event.getDeviceId());
                            }
                            return -1;
                        }
                    case 35:
                        if (!down || keyguardOn || repeatCount != 0 || !event.isMetaPressed() || !isUserSetupComplete()) {
                            break;
                        } else {
                            VLog.d(TAG, "Combination Key Win + G");
                            sendCloseSystemWindows();
                            triggerStartOrStopRecordScreen("win+G");
                            VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(28, owningPkg3, event.getDeviceId());
                            return -1;
                        }
                    case 37:
                        if (!down || repeatCount != 0 || !event.isMetaPressed()) {
                            break;
                        } else {
                            VLog.d(TAG, "Combination Key Win + I");
                            senBroadcastToCloseShortcutsMenu(this.mContext, "Win+I");
                            if (!"com.android.settings".equals(owningPkg3)) {
                                sendCloseSystemWindows();
                                startApp("com.android.settings", "win+I");
                                VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(29, owningPkg3, event.getDeviceId());
                            }
                            return -1;
                        }
                    case 40:
                        if (down && repeatCount == 0 && event.isMetaPressed() && isUserSetupComplete()) {
                            if (!this.mMetaKeyDownToWakeup) {
                                this.mPhoneWindowManager.mPowerManager.goToSleep(event.getDownTime());
                            }
                            VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(6, keyInterceptionInfo != null ? keyInterceptionInfo.mOwningPackage : null, event.getDeviceId());
                            this.mLConsumed = true;
                            VLog.d(TAG, "combination key win + L trigger, lockNow");
                            return -1;
                        }
                        if (!down && this.mLConsumed) {
                            VLog.d(TAG, "key L has consumed by key combination");
                            this.mLConsumed = false;
                            return -1;
                        }
                        break;
                        break;
                    case 42:
                        if (!down || repeatCount != 0 || !event.isMetaPressed()) {
                            break;
                        } else {
                            VLog.d(TAG, "Combination Key Win + N");
                            toggleNotificationOrQScenter(TARGET_PANEL_NOTIFICATION, "Win+N");
                            VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(24, owningPkg3, event.getDeviceId());
                            return -1;
                        }
                    case 47:
                        if (down && repeatCount == 0 && event.isMetaPressed() && event.isShiftPressed() && !keyguardOn && isUserSetupComplete()) {
                            VLog.d(TAG, "Combination Key Win + Shift + S");
                            triggerAreaScreenshot("win+shift+S");
                            VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(27, owningPkg3, event.getDeviceId());
                            return -1;
                        }
                        if (!down || repeatCount != 0 || !event.isMetaPressed()) {
                            break;
                        } else {
                            VLog.d(TAG, "Combination Key Win + S");
                            senBroadcastToCloseShortcutsMenu(this.mContext, "Win+S");
                            if (!QoSConstants.PKG_NAME_GLOBAL_SEARCH.equals(owningPkg3)) {
                                sendCloseSystemWindows();
                                startGlobalSearch("win+S");
                                VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(25, owningPkg3, event.getDeviceId());
                            }
                            return -1;
                        }
                    case 61:
                        if (!down || !event.isMetaPressed() || (inputDevice != null && inputDevice.isVirtual())) {
                            break;
                        } else {
                            VLog.d(TAG, "Combination Key Win + TAB");
                            senBroadcastToCloseShortcutsMenu(this.mContext, "Win+TAB");
                            showRecentApps("Win + TAB");
                            VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(15, owningPkg3, event.getDeviceId());
                            return -1;
                        }
                    case 62:
                        if (inputDevice != null && inputDevice.isVirtual()) {
                            break;
                        } else {
                            if (down && repeatCount == 0 && event.isCtrlPressed() && !this.mHasShowInputMethodPicker) {
                                InputMethodManagerInternal immi3 = (InputMethodManagerInternal) LocalServices.getService(InputMethodManagerInternal.class);
                                List<InputMethodInfo> list3 = immi3.getEnabledInputMethodListAsUser(ActivityManager.getCurrentUser());
                                int enableInputMethodCount3 = list3 != null ? list3.size() : 0;
                                if (enableInputMethodCount3 > 1) {
                                    immi3.showInputMethodPicker(true, 0);
                                    this.mHasShowInputMethodPicker = true;
                                    VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(8, keyInterceptionInfo != null ? keyInterceptionInfo.mOwningPackage : null, event.getDeviceId());
                                    VLog.d(TAG, "combination key ctrl + SPACE, show input method picker");
                                    return -1;
                                }
                                VLog.d(TAG, str2 + enableInputMethodCount3 + ", not show input method picker");
                            }
                            if (!down && this.mHasShowInputMethodPicker) {
                                VLog.d(TAG, "mHasShowInputMethodPicker drop this up event");
                                return -1;
                            }
                            break;
                        }
                        break;
                }
            }
        } else {
            if (keyCode == 36 && this.mIsFnDown && down && repeatCount == 0) {
                VLog.d(TAG, "Combination Key Fn + H, go to home");
                if (!keyguardOn) {
                    this.mPhoneWindowManager.launchHomeFromHotKey(0, true, true);
                    VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(35, owningPkg3, event.getDeviceId());
                }
                return -1;
            }
            if (keyCode == 42 && this.mIsFnDown && down && repeatCount == 0) {
                VLog.d(TAG, "Combination Key Fn + N");
                toggleNotificationOrQScenter(TARGET_PANEL_NOTIFICATION, "Fn+N");
                VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(57, owningPkg3, event.getDeviceId());
                return -1;
            }
            if (keyCode == 31 && this.mIsFnDown && down && repeatCount == 0 && isUserSetupComplete()) {
                VLog.d(TAG, "Combination Key Fn + C");
                toggleNotificationOrQScenter(TARGET_PANEL_QSCENTER, "Fn+C");
                VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(56, owningPkg3, event.getDeviceId());
                return -1;
            }
            if (keyCode == 41 && down && repeatCount == 0 && this.mIsFnDown) {
                VLog.d(TAG, "Combination Key Fn + M");
                toggleKeyboardShortcutsMenu("Fn+M", event.getDeviceId());
                VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(39, owningPkg3, event.getDeviceId());
                return -1;
            }
            if (keyCode == 73) {
                if (this.mIsCmdLeftDownForMac || this.mIsCmdRightDowForMac) {
                    if (down) {
                        VLog.d(TAG, "Combination Key Cmd + /, trigger back");
                        VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(36, owningPkg3, event.getDeviceId());
                    } else {
                        long when = SystemClock.uptimeMillis();
                        KeyEvent backDown = new KeyEvent(when, when, 0, 4, 0, 0, event.getDeviceId(), scanCode, 8, event.getSource());
                        backDown.setDisplayId(backDown.getDisplayId());
                        InputManager.getInstance().injectInputEvent(backDown, 0);
                        KeyEvent backUp = new KeyEvent(when, when, 1, 4, 0, 0, event.getDeviceId(), scanCode, 8, event.getSource());
                        backUp.setDisplayId(backDown.getDisplayId());
                        InputManager.getInstance().injectInputEvent(backUp, 0);
                    }
                    return -1;
                }
                version2 = version;
                version3 = scanCode;
            } else {
                version2 = version;
                version3 = scanCode;
            }
            if (keyCode == 19) {
                if (down && (this.mIsCtrlLeftDownForMac || this.mIsCtrlRightDownForMac)) {
                    VLog.d(TAG, "Combination Key Ctrl + PgUP");
                    this.mHadTriggerCtrlPgup = true;
                    senBroadcastToCloseShortcutsMenu(this.mContext, "Ctrl+pgUp");
                    showRecentApps("Ctrl + PgUp");
                    VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(48, owningPkg3, event.getDeviceId());
                    return -1;
                }
                if (!down && this.mHadTriggerCtrlPgup) {
                    this.mHadTriggerCtrlPgup = false;
                    VLog.d(TAG, "had trigger Ctrl + Pgup drop it");
                    return -1;
                }
            }
            if (keyCode == 61 && down && repeatCount == 0) {
                if (this.mRecentAppsTriggerByKey == 0 && !keyguardOn && isUserSetupComplete() && (this.mIsCmdLeftDownForMac || this.mIsCmdRightDowForMac)) {
                    this.mRecentAppsTriggerByKey = this.mIsCmdLeftDownForMac ? 56 : 100;
                    VLog.d(TAG, "Combination Key Cmd + TAB, mIsCmdLeftDownForMac:" + this.mIsCmdLeftDownForMac + " mIsCmdRightDowForMac:" + this.mIsCmdRightDowForMac);
                    senBroadcastToCloseShortcutsMenu(this.mContext, "Cmd+TAB");
                    if (this.mStatusBar != null) {
                        this.mStatusBar.showRecentApps(true);
                    }
                    VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(37, owningPkg3, event.getDeviceId());
                    return -1;
                }
                if (this.mRecentAppsTriggerByKey != 0) {
                    VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(38, owningPkg3, event.getDeviceId());
                }
            }
            int scanCode2 = version3;
            if ((scanCode2 == 56 || scanCode2 == 100) && this.mRecentAppsTriggerByKey == scanCode2) {
                this.mRecentAppsTriggerByKey = 0;
                VLog.d(TAG, "hide recent because of Cmd up");
                if (this.mStatusBar != null) {
                    this.mStatusBar.hideRecentApps(true, false);
                }
            }
            if (keyCode == 32 && down && repeatCount == 0 && ((this.mIsCmdRightDowForMac || this.mIsCmdLeftDownForMac) && this.mIsOptionLeftDownForMac)) {
                VLog.d(TAG, "Combination Key Cmd + Option + D");
                startLauncherDock("Cmd+Option+D");
                VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(45, owningPkg3, event.getDeviceId());
                return -1;
            }
            if (keyCode == 45 && down && repeatCount == 0 && ((this.mIsCmdLeftDownForMac || this.mIsCmdRightDowForMac) && this.mIsCtrlLeftDownForMac && isUserSetupComplete())) {
                VLog.d(TAG, "Combination Key Ctrl+Cmd+Q, go sleep");
                this.mPowerManager.goToSleep(event.getDownTime());
                VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(41, owningPkg3, event.getDeviceId());
                return -1;
            }
            if (keyCode == 11 && down && repeatCount == 0 && event.isShiftPressed() && ((this.mIsCmdLeftDownForMac || this.mIsCmdRightDowForMac) && !keyguardOn && isUserSetupComplete())) {
                VLog.d(TAG, "Combination Key Shift+Cmd+4");
                triggerAreaScreenshot("shift+cmd+4");
                VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(60, owningPkg3, event.getDeviceId());
                return -1;
            }
            if (keyCode == 12 && down && !keyguardOn && repeatCount == 0 && event.isShiftPressed() && ((this.mIsCmdLeftDownForMac || this.mIsCmdRightDowForMac) && isUserSetupComplete())) {
                VLog.d(TAG, "Combination Key Shift+Cmd+5");
                sendCloseSystemWindows();
                triggerStartOrStopRecordScreen("shift+cmd+5");
                VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(61, owningPkg3, event.getDeviceId());
                return -1;
            }
            if (keyCode == 37 && down && repeatCount == 0 && !event.isShiftPressed() && (this.mIsCmdLeftDownForMac || this.mIsCmdRightDowForMac)) {
                VLog.d(TAG, "Combination Key Cmd+I");
                senBroadcastToCloseShortcutsMenu(this.mContext, "Cmd+I");
                if (!"com.android.settings".equals(owningPkg3)) {
                    sendCloseSystemWindows();
                    startApp("com.android.settings", "Cmd+I");
                    VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(62, owningPkg3, event.getDeviceId());
                }
                return -1;
            }
            if (keyCode == 62 && down && repeatCount == 0 && (this.mIsCmdLeftDownForMac || this.mIsCmdRightDowForMac)) {
                VLog.d(TAG, "Combination Key Cmd+Space");
                senBroadcastToCloseShortcutsMenu(this.mContext, "Cmd+Space");
                if (!QoSConstants.PKG_NAME_GLOBAL_SEARCH.equals(owningPkg3)) {
                    sendCloseSystemWindows();
                    startGlobalSearch("cmd+space");
                    VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(58, owningPkg3, event.getDeviceId());
                }
                return -1;
            }
            if (keyCode == 36 && down && repeatCount == 0 && event.isShiftPressed() && (this.mIsCmdLeftDownForMac || this.mIsCmdRightDowForMac)) {
                VLog.d(TAG, "Combination Key Shift+Cmd+H");
                senBroadcastToCloseShortcutsMenu(this.mContext, "Shift+Cmd+H");
                if (!"com.android.filemanager".equals(owningPkg3)) {
                    sendCloseSystemWindows();
                    startApp("com.android.filemanager", "Shift+Cmd+H");
                    VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(55, owningPkg3, event.getDeviceId());
                }
                return -1;
            }
            if (keyCode == 62) {
                if (down && repeatCount == 0 && ((this.mIsCtrlLeftDownForMac || this.mIsCtrlRightDownForMac) && !this.mHasShowInputMethodPicker)) {
                    VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(43, owningPkg3, event.getDeviceId());
                    InputMethodManagerInternal immi4 = (InputMethodManagerInternal) LocalServices.getService(InputMethodManagerInternal.class);
                    List<InputMethodInfo> list4 = immi4.getEnabledInputMethodListAsUser(ActivityManager.getCurrentUser());
                    int enableInputMethodCount4 = list4 != null ? list4.size() : 0;
                    if (enableInputMethodCount4 > 1) {
                        immi4.showInputMethodPicker(true, 0);
                        this.mHasShowInputMethodPicker = true;
                        VLog.d(TAG, "combination key ctrl + SPACE in mac mode, show input method picker");
                        return -1;
                    }
                    VLog.d(TAG, owningPkg2 + enableInputMethodCount4 + ", not show input method picker");
                }
                if (!down && this.mHasShowInputMethodPicker) {
                    VLog.d(TAG, "mHasShowInputMethodPicker drop this up event");
                    return -1;
                }
            }
            if (keyCode == 22 && down && repeatCount == 0 && this.mIsOptionLeftDownForMac && this.mIsFnDown) {
                VLog.d(TAG, "Combination Key Option + Fn + →");
                startFreeform(owningPkg3, this.mActivityComponent);
                return -1;
            }
            if (keyCode == 21 && down && repeatCount == 0 && ((this.mIsCtrlLeftDownForMac || this.mIsCtrlRightDownForMac) && this.mIsFnDown)) {
                VLog.d(TAG, "Combination Key ctrl + Fn + ←");
                enterSplitWithFocusTask(1, this.mCurrentFocusActivityRecord);
                return -1;
            }
            if (keyCode == 22 && down && repeatCount == 0 && ((this.mIsCtrlLeftDownForMac || this.mIsCtrlRightDownForMac) && this.mIsFnDown)) {
                VLog.d(TAG, "Combination Key ctrl + Fn + →");
                enterSplitWithFocusTask(3, this.mCurrentFocusActivityRecord);
                return -1;
            }
            if (keyCode == 34 && down && repeatCount == 0 && ((this.mIsCtrlLeftDownForMac || this.mIsCtrlRightDownForMac) && (this.mIsCmdLeftDownForMac || this.mIsCmdRightDowForMac))) {
                VLog.d(TAG, "Combination Key ctrl + cmd + F");
                exitFreeFormOrMultiWindow(this.mCurrentFocusActivityRecord);
                return -1;
            }
        }
        switch (keyCode) {
            case 120:
                if (down && repeatCount == 0 && (inputDevice == null || !inputDevice.isVirtual())) {
                    VLog.d(TAG, "SYSRQ take screen shot");
                    this.mPhoneWindowManager.takeScreenshot(2, 0L);
                    VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(this.mInMacMode ? 59 : 26, owningPkg3, event.getDeviceId());
                    return -1;
                }
                break;
        }
        if (keyCode == 521) {
            return -1;
        }
        return -100;
    }

    public void updateTopResumeInfo(String topResumePkg) {
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            VLog.d(TAG, "updateTopResumeInfo topResumePkg:" + topResumePkg + " mLastTopResumePkg:" + this.mLastTopResumePkg);
        }
        if (!TextUtils.equals(topResumePkg, this.mLastTopResumePkg)) {
            this.mLastTopResumePkg = topResumePkg;
            checkNeedChangeState();
        }
    }

    public void dump(String prefix, PrintWriter pw) {
        pw.println(prefix + "VivoKeyBoardControl:");
        pw.println(prefix + "disableListLocal:" + this.mLocalDisableChangeKeyPkgInMacMode);
        pw.println(prefix + "disableListServer:" + this.mDisableChangeKeyPkgInMacMode);
        pw.println(prefix + "InMacMode:" + this.mInMacMode + " mShouldExchangeKeyForMacMode:" + this.mShouldExchangeKeyForMacMode + " mInMacModeForNative" + this.mInMacModeForNative);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showRecentApps(String reason) {
        boolean isKeyguardLocked = this.mWindowManagerPolicy.isKeyguardLocked();
        VLog.d(TAG, "showRecent isKeyGuardLocked:" + isKeyguardLocked + " reason:" + reason);
        if (!isKeyguardLocked) {
            this.mWindowManagerPolicy.showRecentApps();
        }
    }

    private boolean isUserSetupComplete() {
        boolean isSetupComplete = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "user_setup_complete", 0, -2) != 0;
        return isSetupComplete;
    }

    private void startLauncherDock(String reason) {
        VLog.d(TAG, "startLauncherDock reason:" + reason);
        Intent intent = new Intent("com.bbk.launcher2.action.Dock");
        intent.addFlags(268435456);
        intent.putExtra(MTKMFRCController.CALLBACK_TAG_STATUS, 0);
        intent.setPackage("com.bbk.launcher2");
        this.mContext.sendBroadcastAsUser(intent, UserHandle.CURRENT);
    }

    private void triggerAreaScreenshot(String reason) {
        VLog.d(TAG, "triggerAreaScreenshot reason:" + reason);
        try {
            Intent intent = new Intent("vivo.action.ACTION_FLOAT_MAIN_WINDOW");
            intent.setPackage("com.vivo.smartshot");
            intent.putExtra("action_intent", "launch_rect_shot");
            intent.putExtra("send_package_name_intent", this.mContext.getPackageName());
            this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            VLog.e(TAG, "triggerStartOrStopRecordScreen fail", e);
        }
    }

    private void triggerStartOrStopRecordScreen(String reason) {
        boolean inRecording = Settings.System.getInt(this.mContext.getContentResolver(), "vivo_screen_record_switch_setting", 0) > 0;
        VLog.d(TAG, "triggerStartOrStopRecordScreen inRecording:" + inRecording + " reason:" + reason);
        try {
            Intent intent = new Intent("vivo.action.ACTION_FLOAT_MAIN_WINDOW");
            intent.setPackage("com.vivo.smartshot");
            intent.putExtra("action_intent", inRecording ? "stop_screen_record" : "launch_screen_record");
            intent.putExtra("send_package_name_intent", this.mContext.getPackageName());
            this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            VLog.e(TAG, "triggerStartOrStopRecordScreen fail", e);
        }
    }

    private void startApp(String pkg, String reason) {
        startApp(pkg, reason, UserHandle.CURRENT);
    }

    private void startApp(String pkg, String reason, UserHandle user) {
        VLog.d(TAG, "startApp pkg:" + pkg + " reason:" + reason + ", user = " + user);
        if (!isUserSetupComplete()) {
            VLog.d(TAG, "startApp return , is not userSetupComplete");
            return;
        }
        try {
            Intent intent = this.mContext.getPackageManager().getLaunchIntentForPackage(pkg);
            if (intent != null) {
                this.mContext.startActivityAsUser(intent, user);
            } else {
                VLog.e(TAG, "startApp fail because of not found match intent");
            }
        } catch (Exception e) {
            VLog.e(TAG, "startApp " + pkg + " fail", e);
        }
    }

    private void startGlobalSearch(String reason) {
        if (!isUserSetupComplete()) {
            VLog.d(TAG, "user setup not complete");
            return;
        }
        try {
            VLog.d(TAG, "startGlobalSearch reason:" + reason);
            Intent intent = new Intent();
            intent.addFlags(268435456);
            intent.setPackage(QoSConstants.PKG_NAME_GLOBAL_SEARCH);
            intent.setAction("com.vivo.globalsearch.ACTION_SHOW_SEARCH");
            intent.putExtra("come_from", "keyboard");
            this.mContext.startActivityAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            VLog.e(TAG, "startGlobalSearch fail", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void toggleKeyboardShortcutsMenu(String reason, int deviceId) {
        VLog.d(TAG, "toggleKeyboardShortcutsMenu reason:" + reason);
        sendCloseSystemWindows();
        this.mPhoneWindowManager.toggleKeyboardShortcutsMenuNew(reason, deviceId);
    }

    private void toggleNotificationOrQScenter(String targetPanel, String reason) {
        VLog.d(TAG, "toggleNotificationOrQSCenter target:" + targetPanel + " reason:" + reason);
        Intent intent = new Intent(TOGGLE_NOTIFICATION_OR_QSCENTER);
        intent.setPackage("com.android.systemui");
        intent.putExtra(TARGET_PANEL, targetPanel);
        this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
    }

    private final class PolicyObserver extends ConfigurationObserver {
        private PolicyObserver() {
        }

        public void onConfigChange(String file, String name) {
            VLog.d(VivoKeyBoardControl.TAG, "onConfigChange file:" + file + " name:" + name);
            UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.policy.VivoKeyBoardControl.PolicyObserver.1
                @Override // java.lang.Runnable
                public void run() {
                    VivoKeyBoardControl.this.mNotChangeKeyInMacModeStringList = VivoKeyBoardControl.this.mConfigurationManager.getStringList(VivoKeyBoardControl.CONFIG_NOT_CHANGE_KEY_IN_MAC_MODE_PATH, VivoKeyBoardControl.TAG_DISABLE_CHANGE_KEY_IN_MAC_MODE);
                    VivoKeyBoardControl.this.updateConfig();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateConfig() {
        try {
            if (VivoPolicyUtil.IS_LOG_OPEN) {
                VLog.d(TAG, "mNotChangeKeyInMacModeStringList:" + this.mNotChangeKeyInMacModeStringList);
            }
            if (this.mNotChangeKeyInMacModeStringList != null) {
                this.mDisableChangeKeyPkgInMacMode = this.mNotChangeKeyInMacModeStringList.getValues();
            }
            checkNeedChangeState();
        } catch (Exception e) {
            VLog.e(TAG, "updateConfig cause exception", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isDisableChangeKeyInMacMode(String pkg) {
        return this.mLocalDisableChangeKeyPkgInMacMode.contains(pkg) || this.mDisableChangeKeyPkgInMacMode.contains(pkg);
    }

    private void checkNeedChangeState() {
        this.mHandler.removeCallbacks(this.mMayBeNeedChangeState);
        this.mHandler.post(this.mMayBeNeedChangeState);
    }

    private void sendCloseSystemWindows() {
        PhoneWindow.sendCloseSystemWindows(this.mContext, "vivoKeyboardControl");
    }

    public static void senBroadcastToCloseShortcutsMenu(Context context, String reason) {
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            VLog.d(TAG, "senBroadcastToCloseShortcutsMenu reason:" + reason);
        }
        Intent intent = new Intent("com.vivo.smartkeyboard.permission.KEYBOARD_SHORTCUT_TIPS_CLOSE");
        intent.setPackage("com.vivo.smartkeyboard");
        context.sendBroadcastAsUser(intent, UserHandle.ALL);
    }

    private void startFreeform(String pkgName, ComponentName activityComponent) {
        if (checkFocusIsCopilot() || checkTopActivityIsCopilot()) {
            sendBroadcastToCopilot("enterFreeform", -1);
            return;
        }
        Intent intent = new Intent();
        intent.setPackage(pkgName);
        intent.setComponent(activityComponent);
        if (this.mCurrentFocusActivityRecord.inVivoFreeformWindowingMode()) {
            VLog.d(TAG, "The focus is already on the freeform window, return!");
            return;
        }
        if (isSplitMode()) {
            this.mActivityTaskManagerInternal.startFreeformFromSplitScreenForKeyBoard(this.mCurrentFocusActivityRecord);
            return;
        }
        try {
            int currentUid = getCurrentUid(this.mCurrentFocusActivityRecord);
            IActivityTaskManager atm = ActivityTaskManager.getService();
            atm.startActivityToFreeFormTask(pkgName, intent, TAG, currentUid);
            VLog.d(TAG, "start Freeform success  pkgName = " + pkgName + ", activityComponent = " + activityComponent + ", currentUid = " + currentUid);
        } catch (RemoteException e) {
            VLog.d(TAG, "startFreeform error :" + e);
            e.printStackTrace();
        }
    }

    private void exitFreeFormOrMultiWindow(ActivityRecord activityRecord) {
        if (checkFocusIsCopilot()) {
            sendBroadcastToCopilot("exit", -1);
            return;
        }
        Task rootTask = activityRecord.getRootTask();
        if (activityRecord.inVivoFreeformWindowingMode() && rootTask != null && !rootTask.isVivoFreeformMiniWindowMode()) {
            VLog.d(TAG, "in Freeform try exit freeform");
            VivoFreeformWindowManager.getInstance().toggleVivoFreeformMode(activityRecord);
        } else if (isSplitMode()) {
            VLog.d(TAG, "in SplitMode try exit MultiWindow");
            this.mActivityTaskManagerInternal.tryDismissSplitTasksByKeyBoard(activityRecord);
        }
    }

    private void enterSplitWithFocusTask(int dockside, ActivityRecord focusAr) {
        if (checkFocusIsCopilot()) {
            sendBroadcastToCopilot("enterSplit", dockside);
        } else if (focusAr != null && focusAr.getRootTask() != null && !focusAr.getRootTask().isVivoFreeformMiniWindowMode()) {
            VLog.d(TAG, "enterSplitWithFocusTask:dockside=" + dockside + ",focusAr=" + focusAr);
            this.mActivityTaskManagerInternal.enterSplitWithFocusTask(dockside, focusAr);
        }
    }

    private int getCurrentUid(ActivityRecord activityRecord) {
        return this.mActivityTaskManagerInternal.tryGetUidByKeyBoard(activityRecord);
    }

    private boolean isSplitMode() {
        return this.mActivityTaskManagerInternal.isSplitScreenModeActivatedForKeyboard();
    }

    public boolean isShowingInputMethodPicker() {
        return this.mHasShowInputMethodPicker;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAppSwitchSettingValue(final int state, final String packageName, final int userId) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.policy.VivoKeyBoardControl.7
            @Override // java.lang.Runnable
            public void run() {
                boolean isCloneApp = userId == 999;
                Map<Integer, String> appKeyValue = new HashMap<>();
                appKeyValue.put(1, VivoKeyBoardControl.this.PAD_SWITCH_APP1);
                appKeyValue.put(2, VivoKeyBoardControl.this.PAD_SWITCH_APP2);
                appKeyValue.put(3, VivoKeyBoardControl.this.PAD_SWITCH_APP3);
                for (int i = 1; i <= appKeyValue.size(); i++) {
                    if (VivoKeyBoardControl.this.splitStr(appKeyValue.get(Integer.valueOf(i))).equals(packageName)) {
                        if (isCloneApp) {
                            if (VivoKeyBoardControl.this.splitState(appKeyValue.get(Integer.valueOf(i))) >= VivoKeyBoardControl.CLONE_INSTALL) {
                                updateSystemSetting(packageName, Integer.valueOf(i), state);
                            }
                        } else if (VivoKeyBoardControl.this.splitState(appKeyValue.get(Integer.valueOf(i))) >= VivoKeyBoardControl.CLONE_INSTALL) {
                            if (state == VivoKeyBoardControl.INSTALL) {
                                VLog.d(VivoKeyBoardControl.TAG, "clone app break because main app install not affect clone app");
                                return;
                            } else {
                                updateSystemSetting(packageName, Integer.valueOf(i), state + VivoKeyBoardControl.CLONE_INSTALL);
                                VLog.d(VivoKeyBoardControl.TAG, "clone app will update settings  packageName = " + packageName + ", i = " + i + ", state = " + state);
                            }
                        } else {
                            VLog.d(VivoKeyBoardControl.TAG, "main app  packageName = " + packageName + ", i = " + i + ", state = " + state);
                            updateSystemSetting(packageName, Integer.valueOf(i), state);
                        }
                    }
                }
            }

            private void updateSystemSetting(String packageName2, Integer index, int state2) {
                String nameOfSetting;
                String desNameAndState = packageName2 + "_" + state2;
                switch (index.intValue()) {
                    case 1:
                        nameOfSetting = VivoKeyBoardControl.SWITCH_APP1;
                        break;
                    case 2:
                        nameOfSetting = VivoKeyBoardControl.SWITCH_APP2;
                        break;
                    default:
                        nameOfSetting = VivoKeyBoardControl.SWITCH_APP3;
                        break;
                }
                Settings.Secure.putStringForUser(VivoKeyBoardControl.this.mContext.getContentResolver(), nameOfSetting, desNameAndState, -2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String splitStr(String str) {
        if ("".equals(str) || str == null) {
            return "";
        }
        String[] parts = str.split("_");
        if (parts.length > 1) {
            String pkgName = str.replace(parts[parts.length - 1], "");
            return pkgName.substring(0, pkgName.length() - 1);
        }
        return "";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int splitState(String str) {
        if ("".equals(str) || str == null) {
            return -1;
        }
        String[] parts = str.split("_");
        if (parts.length > 1) {
            return Integer.parseInt(parts[parts.length - 1]);
        }
        return -1;
    }

    private final class AppSwitchObserver extends ContentObserver {
        public AppSwitchObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = VivoKeyBoardControl.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.Secure.getUriFor(VivoKeyBoardControl.SWITCH_APP1), false, this, -1);
            resolver.registerContentObserver(Settings.Secure.getUriFor(VivoKeyBoardControl.SWITCH_APP2), false, this, -1);
            resolver.registerContentObserver(Settings.Secure.getUriFor(VivoKeyBoardControl.SWITCH_APP3), false, this, -1);
            VivoKeyBoardControl.this.updateAppSwitchValue();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoKeyBoardControl.this.updateAppSwitchValue();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAppSwitchValue() {
        this.PAD_SWITCH_APP1 = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), SWITCH_APP1, -2);
        this.PAD_SWITCH_APP2 = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), SWITCH_APP2, -2);
        this.PAD_SWITCH_APP3 = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), SWITCH_APP3, -2);
        VLog.d(TAG, "will update settings  app1 = " + this.PAD_SWITCH_APP1 + ", app2 = " + this.PAD_SWITCH_APP2 + ", app3 = " + this.PAD_SWITCH_APP3);
    }

    private void sendAppResultBroadcast(String result, int which) {
        Intent intent = new Intent("com.vivo.intent.action.START_APP_RESULT");
        intent.setPackage("com.vivo.smartkeyboard");
        intent.putExtra("result", result);
        intent.putExtra("which", which);
        this.mContext.sendBroadcastAsUser(intent, UserHandle.CURRENT);
    }

    private String checkAppSettings(String pad_switch_app) {
        if ("".equals(pad_switch_app) || pad_switch_app == null) {
            return "-1";
        }
        String[] parts = pad_switch_app.split("_");
        if (parts[parts.length - 1].equals(String.valueOf(INSTALL)) || parts[parts.length - 1].equals(String.valueOf(CLONE_INSTALL))) {
            UserHandle targetId = splitState(pad_switch_app) >= CLONE_INSTALL ? new UserHandle(999) : UserHandle.CURRENT;
            startApp(splitStr(pad_switch_app), "pad3_switch_app", targetId);
            return String.valueOf(INSTALL);
        }
        return pad_switch_app;
    }

    private boolean checkFocusIsCopilot() {
        if (this.mFocusedWindow != null) {
            return this.mFocusedWindow.toString().contains("com.vivo.ai.copilot.floating.dialog.AbstractDialog");
        }
        return false;
    }

    private boolean checkTopActivityIsCopilot() {
        if (this.mCurrentFocusActivityRecord != null) {
            return this.mCurrentFocusActivityRecord.toString().contains(PivotConstant.PKG_AI_COPILOT);
        }
        return false;
    }

    private void sendBroadcastToCopilot(String state, int dockside) {
        Intent intent = new Intent();
        intent.setPackage(PivotConstant.PKG_AI_COPILOT);
        intent.setAction("com.vivo.ai.copilot.freeform");
        intent.putExtra("state", state);
        intent.putExtra("dockside", dockside);
        VLog.d(TAG, state + " copilot");
        this.mContext.sendBroadcastAsUser(intent, UserHandle.CURRENT);
    }
}
