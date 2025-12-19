package com.android.server.inputmethod;

import android.R;
import android.app.ActivityManagerInternal;
import android.app.ActivityThread;
import android.app.AlertDialog;
import android.app.Notification;
import android.content.BroadcastReceiver;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.ResolveInfo;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Process;
import android.os.RemoteException;
import android.os.ResultReceiver;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.view.InputChannel;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.ImeTracker;
import android.view.inputmethod.InputMethodInfo;
import android.widget.CheckBox;
import android.widget.TextView;
import android.window.ImeOnBackInvokedDispatcher;
import com.android.internal.inputmethod.IInputMethodClient;
import com.android.internal.inputmethod.IInputMethodSession;
import com.android.internal.inputmethod.IRemoteAccessibilityInputConnection;
import com.android.internal.inputmethod.IRemoteInputConnection;
import com.android.internal.inputmethod.InputBindResult;
import com.android.server.LocalServices;
import com.android.server.SafeScreenUtil;
import com.android.server.ServiceThread;
import com.android.server.SystemService;
import com.android.server.ThreadPriorityBooster;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.inputmethod.InputMethodManagerService;
import com.android.server.inputmethod.UserDataRepository;
import com.android.server.policy.VivoPolicyConstant;
import com.android.server.wm.VivoSystemEventHelper;
import com.vivo.services.qos.QoSInjectorImpl;
import java.util.List;
import java.util.function.IntFunction;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoInputMethodManagerServiceImpl implements IVivoInputMethodManagerService {
    private static final String FLIP_DEFAULT_INPUT_METHOD = "flip_default_input_method";
    private static final int FLIP_EXPANDED_DISPLAY = 0;
    private static final int FLIP_FOLDED_DISPLAY = 1;
    private static final int HIDE_IME_TIPS_DIALOG_FOR_FLIP = 1;
    private static final String IME_TIPS_DIALOG_FOR_FLIP = "ime_tips_dialog_for_flip";
    private static final String INPUT_METHOD_SERVICE_SECURE = "input_method_secure";
    private static final String SECURE_INPUTMETHOD = "vivo_secure_input_method";
    private static final int SHOW_IME_TIPS_DIALOG_FOR_FLIP = 0;
    private boolean DEBUG;
    private String TAG;
    private boolean isFeatureSupportSec;
    private boolean isLogOpen = "yes".equals(SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private AlertDialog mAttentionDialog;
    private ClipboardManager mClipboardManager;
    private ContentResolver mContentResolver;
    private Context mContext;
    private String mCurMethodId;
    private int mFlipTopFocusedDisplay;
    private boolean mIgnoreShowTips;
    private InputMethodManagerService mImms;
    InputMethodManagerService mImmsB;
    private InputMethodManagerService mImmsNomal;
    private InputMethodManagerService mImmsSecure;
    private boolean mIsSecImms;
    public static String VIVO_SECURE_INPUTMETHOD = "com.vivo.secime.service/.SecIME";
    public static String VIVO_SECURE_INPUTMETHOD_PACKAGENAME = "com.vivo.secime.service";
    public static String VIVO_SECURE_INPUTMETHOD_SERVICE = "com.vivo.secime.service.SecIME";
    static boolean mPasswordInputType = false;
    static boolean mSecureImsOn = true;
    public static boolean mHasSecureIME = false;
    private static boolean mIsInCTSTest = "yes".equals(SystemProperties.get("persist.vivo.cts.adb.enable", LcmProperty.DEFAULT_SYS_LOG_CTRL));

    public VivoInputMethodManagerServiceImpl(InputMethodManagerService imms, Context context) {
        if (!this.isLogOpen) {
            Build.TYPE.equals("eng");
        }
        this.DEBUG = true;
        this.TAG = "InputMethodManagerService:";
        this.mIsSecImms = false;
        this.isFeatureSupportSec = FtFeature.isFeatureSupport("vivo.software.secureinput");
        this.mClipboardManager = null;
        this.mImms = imms;
        this.TAG = this.mImms.TAG;
        this.mContext = context;
        this.mContentResolver = context.getContentResolver();
        updateSecureImsOn(UserHandle.getCallingUserId());
    }

    private boolean hasSecureIME() {
        if (!this.isFeatureSupportSec || this.mContext == null || this.mContext.getPackageManager() == null) {
            return false;
        }
        List<ResolveInfo> list = this.mContext.getPackageManager().queryIntentServicesAsUser(new Intent("android.view.InputMethod"), 32896, this.mImms.mCurrentUserId);
        for (int i = 0; i < list.size(); i++) {
            ResolveInfo info = list.get(i);
            if (info != null && info.serviceInfo != null && VIVO_SECURE_INPUTMETHOD_SERVICE.equals(info.serviceInfo.name)) {
                mHasSecureIME = true;
                return true;
            }
        }
        return false;
    }

    public void setSecFlag(boolean isSecImms) {
        this.mIsSecImms = isSecImms;
        this.mImmsNomal = VivoInputMethodManagerServiceLifecycleImpl.mService;
        this.mImmsSecure = Lifecycle.mService;
        if (isSecImms) {
            this.TAG = "SecInputMethodManagerService";
            this.mImms.TAG = "SecInputMethodManagerService";
            this.mImmsB = this.mImmsNomal;
            this.mImmsNomal.mVivoImms.setSecFlag(false);
            hasSecureIME();
        } else {
            this.TAG = "InputMethodManagerService";
            this.mImms.TAG = "InputMethodManagerService";
            this.mImmsB = this.mImmsSecure;
        }
        VSlog.d(this.TAG, "setSecFlag mImms=" + this.mImms + " ,mImmsB=" + this.mImmsB + " ,mImmsNomal=" + this.mImmsNomal + " ,mImmsSecure=" + this.mImmsSecure);
    }

    public boolean isSecImms() {
        return this.mIsSecImms;
    }

    public void onUnlockUser(int userId, int curUserId) {
        String flipDefaultIME;
        VSlog.d(this.mImms.TAG, "userId=" + userId + " ,curUserId=" + curUserId);
        if (isSecImms()) {
            return;
        }
        ThreadPriorityBooster.setImmsThreadId(Process.myTid());
        QoSInjectorImpl.getInstance().setThreadQoS(Process.myTid(), 160, true);
        DefaultImeJobService.scheduleJob(this.mImmsNomal, this.mContext);
        VSlog.d(this.mImmsNomal.TAG, "mSecureImsOn=" + mSecureImsOn + " ,userId=" + userId);
        if ("flip".equals(FtDeviceInfo.getDeviceType()) && this.mImms.mWindowManagerInternal.getFocusDisplay() == 0 && (flipDefaultIME = Settings.System.getStringForUser(this.mContext.getContentResolver(), FLIP_DEFAULT_INPUT_METHOD, -2)) != null && !flipDefaultIME.isEmpty()) {
            switchToFlipInputMethod(flipDefaultIME);
        }
        Uri uri = Settings.Secure.getUriFor(SECURE_INPUTMETHOD);
        SettingsDbObs obs = new SettingsDbObs(this.mImmsNomal.mHandler);
        this.mContentResolver.registerContentObserver(uri, false, obs, -1);
    }

    public void registerLogBroadcast(Handler handler) {
        IntentFilter bbklogFilter = new IntentFilter();
        bbklogFilter.addAction(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED);
        this.mContext.registerReceiver(new BroadcastReceiver() { // from class: com.android.server.inputmethod.VivoInputMethodManagerServiceImpl.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                boolean status = "on".equals(intent.getStringExtra("adblog_status"));
                VSlog.w(VivoInputMethodManagerServiceImpl.this.TAG, "*****SWITCH LOG TO " + status);
                InputMethodUtils.DEBUG = status;
            }
        }, bbklogFilter, null, handler, 2);
    }

    public Notification.Builder changeImeSwitchDialogUI(Notification.Builder builder) {
        builder.setSmallIcon(50465057);
        return builder;
    }

    public AlertDialog.Builder changeDialogUI(int displayId) {
        AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(ActivityThread.currentActivityThread().getSystemUiContext(displayId), 51314792);
        dialogBuilder.setTitle(17042293);
        dialogBuilder.setNegativeButton(R.string.cancel, new DialogInterface.OnClickListener() { // from class: com.android.server.inputmethod.VivoInputMethodManagerServiceImpl.2
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int which) {
                VivoInputMethodManagerServiceImpl.this.mImmsNomal.mMenuController.hideInputMethodMenu();
            }
        });
        return dialogBuilder;
    }

    public void changeDialogPosition(AlertDialog switchingDialog) {
        WindowManager.LayoutParams lp = switchingDialog.getWindow().getAttributes();
        if (!"tablet".equals(FtDeviceInfo.getDeviceType())) {
            lp.gravity = 80;
        }
        lp.width = -1;
        lp.height = -2;
        switchingDialog.setCanceledOnTouchOutside(true);
    }

    public void setClientToNullLocked() {
        VSlog.d(this.mImmsB.TAG, "setClientToNullLocked-- set mCurClient to null");
        this.mImmsB.mCurClient = null;
    }

    public void unbindInputLocked() {
        if (this.mImmsB.mBoundToMethod) {
            this.mImmsB.mBoundToMethod = false;
            if (this.mImmsB.getCurMethodLocked() != null) {
                VSlog.d(this.mImmsB.TAG, "unbindInputLocked mBoundToMethod = false, MSG_UNBIND_INPUT");
                this.mImmsB.getCurMethodLocked().unbindInput();
            }
        }
    }

    public void attachNewInputLocked(int startInputReason, boolean initial) {
        if (!this.mImmsB.mBoundToMethod && this.mImmsB.getCurMethodLocked() != null && this.mImmsB.mCurClient != null) {
            this.mImmsB.getCurMethodLocked().bindInput(this.mImmsB.mCurClient.mBinding);
            this.mImmsB.mBoundToMethod = true;
            VSlog.d(this.mImmsB.TAG, "mBoundToMethod = true, MSG_BIND_INPUT");
        }
    }

    public void setCurClientLocked(IBinder client, ClientState curClient) {
        VSlog.d(this.TAG, "setCurClientLocked-- set mCurClient to " + curClient);
        this.mImmsB.mCurClient = this.mImmsB.mClientController.getClient(client);
    }

    public void setCurFocusedWindow(IBinder curFocusedWindow) {
        this.mImmsB.mImeBindingState.mFocusedWindow = curFocusedWindow;
    }

    public void setLastImeTargetWindow(IBinder targetWindow) {
        this.mImmsB.mLastImeTargetWindow = targetWindow;
    }

    public void setInteractive(boolean interactive) {
        if (!isSecImms()) {
            this.mImmsB.mIsInteractive = interactive;
            VSlog.d(this.mImmsB.TAG, "mIsInteractive = " + this.mImmsB.mIsInteractive);
        }
    }

    public void setSystemImeEnable(List<InputMethodInfo> methodList) {
        if (!isSecImms() && methodList != null) {
            for (int i = 0; i < methodList.size(); i++) {
                InputMethodInfo imi = methodList.get(i);
                if (imi.isSystem()) {
                    VSlog.d(this.mImms.TAG, "setSystemImeEnable  imi= " + imi);
                    this.mImms.setInputMethodEnabledLocked(imi.getId(), true);
                }
            }
        }
    }

    public boolean bindCurrentInputMethodServiceLocked(Intent service, ServiceConnection conn, int flags) {
        VSlog.d(this.mImms.TAG, "bindCurrentInputMethodServiceLocked  service= " + service + ", conn = " + conn + " ,flags=" + flags + " ,mIsSecImms=" + this.mIsSecImms);
        return true;
    }

    public boolean onSessionCreated(IInputMethodInvoker method, IInputMethodSession session, InputChannel channel, InputMethodManagerService.SessionState sessionState, ClientState curClient) {
        VSlog.d(this.TAG, "onSessionCreated  method=" + method + " ,session=" + session + " ,channel=" + channel + " ,mIsSecImms=" + this.mIsSecImms + " ,sessionState=" + sessionState + " ,mCurClient=" + curClient);
        return true;
    }

    public boolean onServiceConnected(ComponentName name, IBinder service) {
        VSlog.d(this.TAG, "onServiceConnected  name=" + name + " ,service=" + service + " ,mIsSecImms=" + this.mIsSecImms);
        return true;
    }

    public boolean printMethodString(String curId, String curMethodId) {
        this.mCurMethodId = curMethodId;
        VSlog.e(this.TAG, "mCurId=" + curId + " ,mCurMethodId=" + curMethodId);
        return true;
    }

    public boolean resetDefaultImeLocked(InputMethodInfo imi) {
        if (SystemProperties.get("ro.vivo.op.entry", LcmProperty.DEFAULT_SYS_LOG_CTRL).contains("CMCC_RW")) {
            return true;
        }
        if (InputMethodSettings.haveMultiEnableDefaultIme) {
            return imi != null && imi.isSystem();
        }
        return false;
    }

    public static final class Lifecycle extends SystemService {
        static InputMethodManagerService mService;

        public Lifecycle(Context context) {
            super(context);
            mService = new InputMethodManagerService(context, InputMethodManagerService.shouldEnableExperimentalConcurrentMultiUserMode(context), (ServiceThread) null, (ServiceThread) null, (IntFunction) null, true, VivoInputMethodManagerServiceLifecycleImpl.mService);
            VSlog.i("SecInputMethodManagerService", "new secure service=" + mService);
        }

        public void onStart() {
            publishBinderService(VivoInputMethodManagerServiceImpl.INPUT_METHOD_SERVICE_SECURE, IInputMethodManagerImpl.create(mService), false, 21);
        }

        public void onUserSwitching(SystemService.TargetUser from, SystemService.TargetUser to) {
            synchronized (ImfLock.class) {
                mService.scheduleSwitchUserTaskLocked(to.getUserIdentifier(), (IInputMethodClientInvoker) null);
            }
        }

        public void onBootPhase(int phase) {
            if (phase == 550) {
                mService.systemRunning();
            }
        }

        public void onUserUnlocking(SystemService.TargetUser user) {
            mService.mHandler.sendMessage(mService.mHandler.obtainMessage(5000, user.getUserIdentifier(), 0));
        }

        public InputMethodManagerService getService() {
            return mService;
        }

        public void setSecFlag(boolean secure) {
            mService.mVivoImms.setSecFlag(secure);
        }
    }

    public void switchUserOnHandlerLocked(int userId) {
        if (this.mImmsB.mCurrentUserId == userId) {
            return;
        }
        this.mImmsB.scheduleSwitchUserTaskLocked(userId, this.mImmsB.mCurClient != null ? this.mImmsB.mCurClient.mClient : null);
        updateSecureImsOn(userId);
    }

    class SettingsDbObs extends ContentObserver {
        private ContentResolver mContentResolver;
        private Uri uri;

        public SettingsDbObs(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri, int userId) {
            VivoInputMethodManagerServiceImpl.this.updateSecureImsOn(userId);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSecureImsOn(int userId) {
        String str = Settings.Secure.getStringForUser(this.mContentResolver, SECURE_INPUTMETHOD, userId);
        if ("1".equals(str)) {
            mSecureImsOn = true;
        } else if ("0".equals(str)) {
            mSecureImsOn = false;
        } else {
            mSecureImsOn = true;
            Settings.Secure.putStringForUser(this.mContext.getContentResolver(), SECURE_INPUTMETHOD, "1", userId);
        }
        VSlog.d(this.TAG, "mSecureImsOn:" + mSecureImsOn + " userId=" + userId + " ,mHasSecureIME=" + mHasSecureIME);
    }

    private boolean isPasswordInputType(EditorInfo editorInfoOut) {
        if (editorInfoOut == null) {
            return mPasswordInputType;
        }
        int variation = editorInfoOut.inputType & 4095;
        return variation == 129 || variation == 225 || variation == 18 || variation == 145;
    }

    private boolean isPasswordInputForCast(EditorInfo editorInfoOut) {
        if (editorInfoOut == null) {
            return mPasswordInputType;
        }
        int variation = editorInfoOut.inputType & 4080;
        return variation == 128 || variation == 224 || variation == 16 || variation == 144;
    }

    public void setLastInputTypeInCaseBindFail(EditorInfo editorInfoOut) {
        mPasswordInputType = isPasswordInputType(editorInfoOut);
    }

    private boolean isSecImsOn() {
        if (this.mCurMethodId == null || !this.mCurMethodId.contains("com.android.cts.mockime")) {
            return !("flip".equals(FtDeviceInfo.getDeviceType()) && this.mFlipTopFocusedDisplay == 1) && mSecureImsOn && mHasSecureIME;
        }
        return false;
    }

    public boolean showInputMethodPickerFromClient() {
        if (mSecureImsOn && mPasswordInputType) {
            return false;
        }
        return true;
    }

    public boolean setInputMethodEnabledLocked(String id, boolean enabled) {
        if (isSecImms() || !VIVO_SECURE_INPUTMETHOD.equals(id) || enabled) {
            return true;
        }
        VSlog.w(this.TAG, "can not set " + id + " to false");
        return true;
    }

    public boolean isNormalIMEShowing() {
        return this.mImmsNomal.isInputShownLocked();
    }

    public void requestClientSession(IInputMethodClient client) {
        ClientState cs = this.mImmsSecure.getClientStateLocked(client);
        if (cs != null) {
            this.mImmsSecure.requestClientSessionLocked(cs);
            this.mImmsSecure.requestClientSessionForAccessibilityLocked(cs);
        }
    }

    public InputBindResult startInputOrWindowGainedFocus(int startInputReason, IInputMethodClient client, IBinder windowToken, int startInputFlags, int softInputMode, int windowFlags, EditorInfo editorInfo, IRemoteInputConnection inputConnection, IRemoteAccessibilityInputConnection remoteAccessibilityInputConnection, int unverifiedTargetSdkVersion, InputMethodBindingController bindingController, ImeOnBackInvokedDispatcher imeDispatcher, ClientState cs) throws RemoteException {
        boolean isPassword = isPasswordInputType(editorInfo);
        boolean isPassWordAndSecImeOn = isPassword && isSecImsOn();
        InputMethodManagerService currentImms = isPassWordAndSecImeOn ? this.mImmsSecure : this.mImmsNomal;
        InputMethodManagerService otherImms = isPassWordAndSecImeOn ? this.mImmsNomal : this.mImmsSecure;
        InputBindResult res = currentImms.startInputOrWindowGainedFocusInternalLocked(startInputReason, client, windowToken, startInputFlags, softInputMode, windowFlags, editorInfo, inputConnection, remoteAccessibilityInputConnection, unverifiedTargetSdkVersion, currentImms.getInputMethodBindingController(this.mImms.mCurrentUserId), imeDispatcher, currentImms.mClientController.getClient(cs.mClient.asBinder()));
        if (isSecImsOn() && res != null && res.result < 5) {
            otherImms.hideCurrentInputLocked(windowToken, (ImeTracker.Token) null, 0, (ResultReceiver) null, 100);
        }
        if (res != null && res.result < 5) {
            isPasswordInputForCast(editorInfo);
            VSlog.d(this.TAG, "Check pwd = " + isPassword);
            VivoSystemEventHelper.getInstance().notifyPwdWindow(isPassword);
            SafeScreenUtil.getInstance().updatePasswordMode(isPassword, editorInfo);
        }
        return res;
    }

    public void addClient(IInputMethodClient client, IInputMethodClientInvoker clientInvoker, IRemoteInputConnection inputConnection, int callerUid, int callerPid, int selfReportedDisplayId) {
        this.mImmsB.mClientController.addClient(clientInvoker, inputConnection, selfReportedDisplayId, callerUid, callerPid);
    }

    public boolean calledWithValidTokenLocked(IBinder token) {
        if (!isSecImms() && token == this.mImmsB.getCurTokenLocked()) {
            return true;
        }
        return false;
    }

    public boolean hideMySoftInput(IBinder windowToken, ImeTracker.Token statsToken, IBinder token, int flags, int reason) {
        if (this.mImms.getCurTokenLocked() == token) {
            return this.mImms.hideCurrentInputLocked(windowToken, statsToken, flags, (ResultReceiver) null, reason);
        }
        VSlog.e(this.TAG, "Ignoring due to an invalid token, hideMySoftInput mImms.mCurToken=" + this.mImms.getCurTokenLocked() + " ,token=" + token + " ,flags=" + flags + " ,mIsSecImms=" + this.mIsSecImms);
        return false;
    }

    public boolean showMySoftInput(IBinder windowToken, ImeTracker.Token statsToken, IBinder token, int flags, int reason) {
        VSlog.w(this.TAG, "showMySoftInput mCurToken=" + this.mImms.getCurTokenLocked() + ",mLastImeTargetWindow=" + this.mImms.mLastImeTargetWindow + " ,token=" + token + " ,flags=" + flags);
        if (this.mImms.getCurTokenLocked() == token) {
            return this.mImms.showCurrentInputLocked(windowToken, statsToken, flags, 0, (ResultReceiver) null, reason);
        }
        VSlog.e(this.TAG, "Ignoring due to an invalid token, showMySoftInput mImms.mCurToken=" + this.mImms.getCurTokenLocked() + " ,token=" + token + " ,flags=" + flags + " ,mIsSecImms=" + this.mIsSecImms);
        return false;
    }

    public boolean hideSoftInput(IInputMethodClient client, IBinder windowToken, ImeTracker.Token statsToken, int flags, ResultReceiver resultReceiver, int reason) {
        if (reason == 101) {
            return this.mImmsSecure.hideCurrentInputLocked(windowToken, statsToken, flags, resultReceiver, reason);
        }
        if (isSecImsOn() && mPasswordInputType) {
            return this.mImmsSecure.hideCurrentInputLocked(windowToken, statsToken, flags, resultReceiver, reason);
        }
        return this.mImmsNomal.hideCurrentInputLocked(windowToken, statsToken, flags, resultReceiver, reason);
    }

    public boolean showSoftInput(IInputMethodClient client, IBinder windowToken, ImeTracker.Token statsToken, int flags, int lastClickTooType, ResultReceiver resultReceiver, int reason) {
        if (isSecImsOn() && mPasswordInputType) {
            return this.mImmsSecure.showCurrentInputLocked(windowToken, statsToken, flags, lastClickTooType, resultReceiver, reason);
        }
        return this.mImmsNomal.showCurrentInputLocked(windowToken, statsToken, flags, lastClickTooType, resultReceiver, reason);
    }

    public boolean shouldBuildInputMethodList(String strId) {
        return isSecImms() ? !VIVO_SECURE_INPUTMETHOD_PACKAGENAME.equals(strId) : VIVO_SECURE_INPUTMETHOD_PACKAGENAME.equals(strId);
    }

    public void dummy() {
    }

    public void hideClipboardDialog() {
        if (this.mClipboardManager == null) {
            this.mClipboardManager = (ClipboardManager) this.mContext.getSystemService("clipboard");
        }
        if (this.mClipboardManager != null && this.mClipboardManager.isClipboardInputShowing()) {
            VSlog.d(this.TAG, "SoftInput hide,hide the clipboard too...");
            this.mClipboardManager.hideClipboardInput(false);
        }
    }

    public void clearFlipLastIme(String id) {
        if (!"flip".equals(FtDeviceInfo.getDeviceType())) {
            return;
        }
        if (this.mFlipTopFocusedDisplay != 1) {
            Settings.System.putStringForUser(this.mContext.getContentResolver(), FLIP_DEFAULT_INPUT_METHOD, "", -2);
        }
        InputMethodInfo imi = this.mImms.InputMethodSettingsRepository.get(this.mImms.mCurrentUserId).getMethodMap().get(id);
        if (imi != null && !imi.isSystem() && this.mImms.getCurMethodLocked() != null && !this.mIgnoreShowTips && !mIsInCTSTest) {
            this.mImms.mHandler.post(new Runnable() { // from class: com.android.server.inputmethod.VivoInputMethodManagerServiceImpl$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.showIMETipsDialog();
                }
            });
        }
        this.mIgnoreShowTips = false;
    }

    public void setFlipTopFocusedDisplay(final int oldDisplay, final int newDisplay) {
        this.mImms.mHandler.post(new Runnable() { // from class: com.android.server.inputmethod.VivoInputMethodManagerServiceImpl$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$setFlipTopFocusedDisplay$0(oldDisplay, newDisplay);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: setFlipTopFocusedDisplayCore, reason: merged with bridge method [inline-methods] */
    public void lambda$setFlipTopFocusedDisplay$0(int oldDisplay, int newDisplay) {
        if (this.mIsSecImms) {
            return;
        }
        synchronized (ImfLock.class) {
            this.mFlipTopFocusedDisplay = newDisplay;
            boolean moveToInner = false;
            boolean moveToExternal = oldDisplay == 0 && newDisplay == 1;
            if (oldDisplay == 1 && newDisplay == 0) {
                moveToInner = true;
            }
            InputMethodInfo imi = this.mImms.InputMethodSettingsRepository.get(this.mImms.mCurrentUserId).getMethodMap().get(this.mImms.getSelectedMethodIdLocked());
            if (imi == null) {
                return;
            }
            String flipDefaultIME = Settings.System.getStringForUser(this.mContext.getContentResolver(), FLIP_DEFAULT_INPUT_METHOD, -2);
            VSlog.d(this.TAG, "focused display changed, oldDisplay=" + oldDisplay + " newDisplay=" + newDisplay + " flipDefaultIME=" + flipDefaultIME);
            if (moveToExternal && !imi.isSystem()) {
                Settings.System.putStringForUser(this.mContext.getContentResolver(), FLIP_DEFAULT_INPUT_METHOD, imi.getId(), -2);
                this.mImms.chooseNewDefaultIMELocked();
            }
            if (moveToInner && flipDefaultIME != null && !flipDefaultIME.isEmpty()) {
                switchToFlipInputMethod(flipDefaultIME);
            }
        }
    }

    private void switchToFlipInputMethod(String id) {
        InputMethodInfo lastImi = this.mImms.InputMethodSettingsRepository.get(this.mImms.mCurrentUserId).getMethodMap().get(id);
        if (lastImi == null) {
            VSlog.d(this.TAG, id + " is uninstalled. Choose new default IME");
            this.mImms.chooseNewDefaultIMELocked();
            return;
        }
        this.mIgnoreShowTips = true;
        long ident = Binder.clearCallingIdentity();
        try {
            this.mImms.setSelectedInputMethodAndSubtypeLocked(lastImi, -1, false);
            UserDataRepository.UserData userData = this.mImms.mUserDataRepository.getOrCreate(this.mImms.mCurrentUserId);
            userData.mBindingController.setSelectedMethodId(id);
            if (((ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class)).isSystemReady()) {
                Intent intent = new Intent("android.intent.action.INPUT_METHOD_CHANGED");
                intent.addFlags(VivoLcmBrightnessController.SCENE_GESTURE_END);
                intent.putExtra("input_method_id", id);
                this.mContext.sendBroadcastAsUser(intent, UserHandle.CURRENT);
            }
            this.mImms.unbindCurrentClientLocked(2);
        } finally {
            Binder.restoreCallingIdentity(ident);
        }
    }

    public boolean stopSetToOtherIME(InputMethodInfo info) {
        return "flip".equals(FtDeviceInfo.getDeviceType()) && this.mFlipTopFocusedDisplay == 1 && info != null && !info.isSystem();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showIMETipsDialog() {
        hideDialogLocked();
        if (Settings.System.getStringForUser(this.mContext.getContentResolver(), IME_TIPS_DIALOG_FOR_FLIP, -2) == null) {
            Settings.System.putIntForUser(this.mContext.getContentResolver(), IME_TIPS_DIALOG_FOR_FLIP, 0, -2);
        }
        try {
            if (Settings.System.getIntForUser(this.mContext.getContentResolver(), IME_TIPS_DIALOG_FOR_FLIP, -2) == 1) {
                return;
            }
        } catch (Settings.SettingNotFoundException e) {
            VSlog.e(this.TAG, "settings is not found for: ime_tips_dialog_for_flip");
        }
        View view = LayoutInflater.from(this.mContext).inflate(50528310, (ViewGroup) null);
        AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(this.mContext, 51314692);
        dialogBuilder.setOnCancelListener(new DialogInterface.OnCancelListener() { // from class: com.android.server.inputmethod.VivoInputMethodManagerServiceImpl$$ExternalSyntheticLambda1
            @Override // android.content.DialogInterface.OnCancelListener
            public final void onCancel(DialogInterface dialogInterface) {
                dialogInterface.dismiss();
            }
        });
        dialogBuilder.setView(view);
        final CheckBox cb = (CheckBox) view.findViewById(51183788);
        TextView tv = (TextView) view.findViewById(51183790);
        tv.setOnClickListener(new View.OnClickListener() { // from class: com.android.server.inputmethod.VivoInputMethodManagerServiceImpl.3
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                if (cb != null) {
                    cb.setChecked(!cb.isChecked());
                }
            }
        });
        dialogBuilder.setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() { // from class: com.android.server.inputmethod.VivoInputMethodManagerServiceImpl.4
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int which) {
                if (cb != null && cb.isChecked()) {
                    Settings.System.putIntForUser(VivoInputMethodManagerServiceImpl.this.mContext.getContentResolver(), VivoInputMethodManagerServiceImpl.IME_TIPS_DIALOG_FOR_FLIP, 1, -2);
                }
                dialog.dismiss();
            }
        });
        this.mAttentionDialog = dialogBuilder.create();
        this.mAttentionDialog.setCanceledOnTouchOutside(true);
        Window w = this.mAttentionDialog.getWindow();
        WindowManager.LayoutParams attrs = w.getAttributes();
        attrs.privateFlags |= 16;
        attrs.setTitle("IME Tips Dialog");
        w.setType(2012);
        w.setHideOverlayWindows(true);
        w.setAttributes(attrs);
        this.mAttentionDialog.show();
    }

    public void hideDialogLocked() {
        if (this.mAttentionDialog != null) {
            this.mAttentionDialog.dismiss();
            this.mAttentionDialog = null;
        }
    }

    public boolean isMotionEventFromStylus() {
        return this.mImms.mWindowManagerInternal.isMotionEventFromStylus();
    }

    public long getLastMotionEventTime() {
        return this.mImms.mWindowManagerInternal.getLastMotionEventTime();
    }

    public void reportImeNavigationClickInfo(int button_name, int click_way, int screen_type) {
        DefaultImeJobService.reportImeNavigationClickInfo(button_name, click_way, screen_type);
    }

    public void reportSelectInputMethodDialogInfo(int popSource, int turnUpWay, boolean fromNavi) {
        DefaultImeJobService.reportSelectInputMethodDialogInfo(popSource, turnUpWay, fromNavi);
    }

    public void reprotSelectInputMethodItemInfo(int popSource, String originInput, String selectInput, int selectWay) {
        DefaultImeJobService.reprotSelectInputMethodItemInfo(popSource, originInput, selectInput, selectWay);
    }
}
