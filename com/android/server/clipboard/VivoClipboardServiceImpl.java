package com.android.server.clipboard;

import android.app.ActivityManager;
import android.app.SynchronousUserSwitchObserver;
import android.app.UserSwitchObserver;
import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IUserManager;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.util.Slog;
import android.util.SparseArray;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.ExtractedText;
import android.widget.IVigourTierConfig;
import com.android.server.LocalServices;
import com.android.server.audio.VivoAudioServiceImpl;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoCastModuleImpl;
import com.android.server.wm.VivoDragDropReport;
import com.vivo.clipboard.VivoClipHistoryController;
import com.vivo.clipboard.VivoClipInterceptController;
import com.vivo.clipboard.VivoClipInterceptData;
import com.vivo.clipboard.VivoClipboardDebugConfig;
import com.vivo.clipboard.VivoSupClipData;
import com.vivo.clipboard.VivoSupClipboardCallback;
import com.vivo.clipboard.VivoSupClipboardManager;
import com.vivo.clipboard.VivoSupTextClipData;
import com.vivo.clipboard.database.VivoSupClipDbDaoWrap;
import com.vivo.clipboard.remote.VivoRemoteClipData;
import com.vivo.clipboard.remote.VivoSupClipboardRemoteCtrl;
import com.vivo.clipboard.ui.VivoClipboardInputDataAdapter;
import com.vivo.common.utils.VLog;
import com.vivo.frameworkui.vigourdialog.DialogRequestParameters;
import com.vivo.frameworkui.vigourdialog.VivoDialogCallbackDefault;
import com.vivo.frameworkui.vigourdialog.VivoDialogHelper;
import com.vivo.services.security.client.VivoPermissionManager;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.services.security.server.VivoPermissionWhitelist;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import vivo.app.clipboard.ClipBoardHistoryDataHelper;
import vivo.app.clipboard.ClipboardData;
import vivo.app.clipboard.ClipboardPrivacyPolicyHelper;
import vivo.app.clipboard.FuzzyUtils;
import vivo.app.clipboard.IVivoClipActionListener;
import vivo.app.clipboard.IVivoOnRemotePrimaryClipLoadedListener;
import vivo.app.clipboard.IVivoRemoteClipboardInput;
import vivo.app.clipboard.VcdUtils;
import vivo.app.clipboard.VivoClipboardManagerInternal;
import vivo.app.clipboard.VivoClipboardPrivacyPolicy;

/* loaded from: classes.dex */
public class VivoClipboardServiceImpl implements IVivoClipboardService, Handler.Callback {
    private static final String ALLOW_TO_SHOW_CLIPBOARD = "1";
    private static final String CLIPBOARD = "show_clipboard";
    private static final String CLIPBOARD_PRIVACY_FIRST_INIT = "CLIPBOARD_PRIVACY_FIRST_INIT";
    private static final String CLIPBOARD_PRIVACY_FIRST_TRIGER = "CLIPBOARD_PRIVACY_FIRST_TRIGER";
    private static final int MAX_HISTORY_COUNT = 20;
    private static final int MSG_INIT_CLIPBOARD_DATA = 201;
    private static final int MSG_UPDATE_CLIPBOARD_POLICY = 202;
    private static final int MSG_UPDATE_XSPACE_STATUS = 203;
    private static final int S_VOS_CLIPDATA_DEADLINE = 3600000;
    private static final String S_XSPACE_STATUS_KEY = "xspace_launcher_status";
    private static final String TAG = "VivoClipboardServiceImpl";
    private ClipBoardHistoryDataHelper mClipBoardHistoryDataHelper;
    private VivoClipboardInputDataAdapter mClipboardInputDataAdapter;
    ClipboardPrivacyPolicyHelper mClipboardPrivacyPolicyHelper;
    private ClipboardService mClipboardService;
    private DevicePolicyManager mDpm;
    private Handler mHandler;
    private String mPackageName;
    private VivoSupClipDbDaoWrap mSupClipDao;
    private Handler mUI;
    private IUserManager mUm;
    private VivoClipHistoryController mVivoClipHistoryDataCtrl;
    private VivoClipInterceptController mVivoClipInterceptController;
    private VivoClipboardInputController mVivoClipboardInputCtrl;
    private VivoClipboardPrivacyPolicy mVivoClipboardPrivacyPolicy;
    private VivoSupClipboardManager mVivoSupClipboardManager;
    private VivoSupClipboardRemoteCtrl mVivoSupClipboardRemoteCtrl;
    private Handler mWorkHandler;
    private HandlerThread privacyHandlerThread;
    private static boolean onStartShowing = false;
    private static final Object mStartLock = new Object();
    private static final Uri S_PRIVACY_SWITCH_URI = Uri.parse("content://com.iqoo.secure.provider.secureprovider/clip_privacy_switch_table");
    private static final Uri S_INTERCEPT_PRIVACY_SWITCH_URI = Settings.Global.getUriFor("vigour_clipboard_privacy_switch");
    private static final Uri S_PRIVACY_VERSION_URI = Uri.parse("content://com.iqoo.secure.provider.secureprovider/clip_privacy_rule_version_table");
    private static final String S_VOS_SWITCH_CHECKED_KEY = "clipboard_checked";
    private static final Uri S_VOS_SWITCH_CHECKED_URI = Settings.Global.getUriFor(S_VOS_SWITCH_CHECKED_KEY);
    private static final Uri S_XSPACE_STATUS_URI = Settings.Secure.getUriFor("xspace_launcher_status");
    private boolean mVivoClipboradEnable = true;
    private int MAX_CLIP_DATA_LENGTH = 100;
    boolean mVivoClipboardPrivacyEnable = IVigourTierConfig.CLIPBOARD_PRIVACY_ENABLE;
    boolean mPrivacySwitch = false;
    private String storedPkg = "";
    private String mNoteImageString = "__END_OF_PART__IMG_";
    private Context mContext = null;
    private int mUserId = -1;
    private HandlerThread mClipsThread = null;
    private Handler mClipsHandler = null;
    private boolean isSupClipboard = IVigourTierConfig.SUPER_CLIPBOARD;
    private final SparseArray<PerRemoteClipboard> mRemoteClipboards = new SparseArray<>();
    private final Object mLock = new Object();
    private boolean mClipboardInputVosChecked = false;
    private int mXSpaceStatus = 0;
    private PackageManager mPm = null;
    private final RemoteCallbackList<IVivoClipActionListener> mClipActionListener = new RemoteCallbackList<>();
    private final UserSwitchObserver mUserSwitchObserver = new SynchronousUserSwitchObserver() { // from class: com.android.server.clipboard.VivoClipboardServiceImpl.3
        public void onUserSwitching(int newUserId) {
            VLog.i(VivoClipboardServiceImpl.TAG, " user switching user id = " + newUserId);
            VivoClipboardServiceImpl.this.mUserId = newUserId;
            VivoClipboardServiceImpl.this.onUserChanged(newUserId);
        }
    };
    private List<String> mSupClipboardPackages = Arrays.asList("com.android.notes", "com.vivo.browser", "com.android.mms", "com.sie.mp", "com.vivo.smartshot", "com.vivo.gallery", "com.vivo.email", "com.android.filemanager", "com.yozo.vivo.office", "com.vivo.smartoffice", "com.tencent.mm", "com.tencent.mobileqq", VivoPermissionUtils.OS_PKG, "com.vivo.widget.ui", PivotConstant.PKG_AI_COPILOT);

    public VivoClipboardServiceImpl(ClipboardService service) {
        this.mHandler = null;
        this.mClipboardService = service;
        HandlerThread workerThread = new HandlerThread(TAG);
        workerThread.start();
        this.mWorkHandler = workerThread.getThreadHandler();
        this.mHandler = new Handler(this.mWorkHandler.getLooper(), this);
        this.mUI = new Handler(Looper.getMainLooper());
    }

    public void clipboardInit(Context context, int userId) {
        this.mContext = context;
        this.mUm = ServiceManager.getService("user");
        this.mUserId = userId;
        VLog.d(TAG, "clipboardInit mUserId: " + this.mUserId);
        initClipsWriteThread();
        this.mDpm = (DevicePolicyManager) this.mContext.getSystemService("device_policy");
        this.mPm = this.mContext.getPackageManager();
        initClipboardPolicy();
        initClipboardInput();
        initMultiClipboard();
        initClipboardDebug();
    }

    private class VivoClipboardManagerLocal extends VivoClipboardManagerInternal {
        private VivoClipboardManagerLocal() {
        }

        public void unLockUser(int userId) {
            VivoClipboardServiceImpl.this.handleUserUnlocked(userId);
        }
    }

    @Override // android.os.Handler.Callback
    public boolean handleMessage(Message msg) {
        switch (msg.what) {
            case 201:
                initClipboardData();
                break;
            case MSG_UPDATE_CLIPBOARD_POLICY /* 202 */:
                updateClipboardPolicy();
                break;
            case 203:
                refreshXSpaceStatus();
                break;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleUserUnlocked(int userId) {
        VLog.d(TAG, "handleUserUnlocked userId:" + userId + " mUserId:" + this.mUserId);
        if (this.mVivoClipboardPrivacyEnable) {
            this.mHandler.removeMessages(MSG_UPDATE_CLIPBOARD_POLICY);
            this.mHandler.sendMessage(this.mHandler.obtainMessage(MSG_UPDATE_CLIPBOARD_POLICY, userId, 0));
        }
        this.mHandler.removeMessages(203);
        this.mHandler.sendMessage(this.mHandler.obtainMessage(203, userId, 0));
        this.mHandler.removeMessages(201);
        this.mHandler.sendMessage(this.mHandler.obtainMessage(201, userId, 0));
    }

    private void initClipboardData() {
        initSupClipboard();
    }

    private void initClipboardPolicy() {
        this.mClipboardPrivacyPolicyHelper = new ClipboardPrivacyPolicyHelper(this.mContext);
        this.mVivoClipboardPrivacyPolicy = new VivoClipboardPrivacyPolicy();
        if (this.mVivoClipboardPrivacyEnable) {
            writePrivacySupport("vivo_clipboard_privacy_supported", "1");
            writePrivacySupport("vivo_clipboard_privacy_intercept_supported", "1");
            registerClipboardPolicyObserver();
            if (this.mVivoClipInterceptController == null) {
                this.mVivoClipInterceptController = VivoClipInterceptController.getInstance(this.mContext, this.mWorkHandler);
            }
        }
        setDefaultValueForAccessNotificationIfNeed();
    }

    private void updateClipboardPolicy() {
        refreshClipboardPrivacySwitch();
    }

    private void initMultiClipboard() {
        this.mVivoSupClipboardManager = VivoSupClipboardManager.getInstance(this.mContext, this.mWorkHandler);
        this.mVivoSupClipboardRemoteCtrl = new VivoSupClipboardRemoteCtrl(this.mContext, this.mWorkHandler);
        this.mVivoSupClipboardRemoteCtrl.registerClipboardRemoteObserver(this.mVivoSupClipboardManager);
    }

    private void initClipboardInput() {
        this.mClipBoardHistoryDataHelper = new ClipBoardHistoryDataHelper(this.mContext, this.mUserId);
        this.mSupClipDao = new VivoSupClipDbDaoWrap(this.mContext);
        this.mVivoClipHistoryDataCtrl = VivoClipHistoryController.getInstance(this.mContext, this.mWorkHandler);
        registerUserSwitchObserver();
        LocalServices.addService(VivoClipboardManagerInternal.class, new VivoClipboardManagerLocal());
        updateSwitchChecked();
        registerClipboardObserver();
    }

    private void initClipboardDebug() {
        VivoClipboardDebugConfig.updateDebugConfig("yes".equals(SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL)));
        VivoClipboardDebugConfig.registerBbkLogReceiver(this.mContext);
    }

    private void registerClipboardPolicyObserver() {
        this.mContext.getContentResolver().registerContentObserver(S_PRIVACY_SWITCH_URI, true, new PrivacySwitchObserver(this.mHandler));
        this.mContext.getContentResolver().registerContentObserver(S_INTERCEPT_PRIVACY_SWITCH_URI, true, new PrivacySwitchObserver(this.mHandler));
        this.mContext.getContentResolver().registerContentObserver(S_PRIVACY_VERSION_URI, true, new PrivacyContentObserver(this.mHandler));
    }

    private void registerClipboardObserver() {
        this.mContext.getContentResolver().registerContentObserver(S_XSPACE_STATUS_URI, true, new XSpaceStatusObserver(this.mHandler));
        if (IVigourTierConfig.CLIPBOARD_VOS_2_1) {
            this.mContext.getContentResolver().registerContentObserver(S_VOS_SWITCH_CHECKED_URI, true, new SwitchCheckedBoserver(this.mHandler));
            IntentFilter filter = new IntentFilter();
            filter.addAction("android.intent.action.TIME_SET");
            TimeChangedReceiver timeChangedReceiver = new TimeChangedReceiver();
            this.mContext.registerReceiver(timeChangedReceiver, filter);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshClipboardPrivacyPolicy() {
        if (!this.mVivoClipboardPrivacyEnable) {
            return;
        }
        VivoClipboardPrivacyPolicy temp = this.mClipboardPrivacyPolicyHelper.queryPrivacyPolicy();
        if (temp == null) {
            VLog.d(TAG, "refreshClipboardPrivacyPolicy temp == null");
        } else {
            this.mVivoClipboardPrivacyPolicy = temp;
            this.mVivoClipboardPrivacyPolicy.setVersion(this.mClipboardPrivacyPolicyHelper.queryPrivacyVersion());
            this.MAX_CLIP_DATA_LENGTH = this.mVivoClipboardPrivacyPolicy.getMaxlength();
        }
        VLog.d(TAG, "after refreshClipboardPrivacyPolicy" + this.mVivoClipboardPrivacyPolicy);
        VLog.d(TAG, "after refreshClipboardPrivacyPolicy MAX_CLIP_DATA_LENGTH:" + this.MAX_CLIP_DATA_LENGTH);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshClipboardPrivacySwitch() {
        if (!this.mVivoClipboardPrivacyEnable) {
            return;
        }
        this.mPrivacySwitch = this.mClipboardPrivacyPolicyHelper.queryPrivacySwitch();
        this.mPrivacySwitch |= "1".equals(Settings.Global.getString(this.mContext.getContentResolver(), "vigour_clipboard_privacy_switch"));
        writeDataToSetting("CLIPBOARD_PRIVACY_SWITCH", String.valueOf(this.mPrivacySwitch));
        if (this.mPrivacySwitch) {
            writeDataToSetting(CLIPBOARD_PRIVACY_FIRST_TRIGER, CLIPBOARD_PRIVACY_FIRST_TRIGER);
            refreshClipboardPrivacyPolicy();
        }
    }

    public void setPrimaryClip(ClipData clip, String callingPackage, int userId) {
        VivoCastModuleImpl.getInstance().notifyPrimaryClip(clip);
        setStoredPackage(callingPackage);
        VLog.d(TAG, "VivoSupClip setPrimaryClip mUserId: " + this.mUserId + " xSapce:" + this.mXSpaceStatus);
        if (isNoteImageString(callingPackage, clip) || clip.isXSpaceClip()) {
            return;
        }
        VivoRemoteClipData remoteClipData = new VivoRemoteClipData(clip);
        VLog.d(TAG, " clip is remote:" + remoteClipData.isRemote());
        if (remoteClipData.isRemote()) {
            return;
        }
        this.mVivoSupClipboardManager.setPrimaryClip(clip, this.mUserId, new VivoSupClipboardCallback() { // from class: com.android.server.clipboard.VivoClipboardServiceImpl.1
            public void onResult(List<VivoSupClipData> clipData) {
                VivoClipboardServiceImpl.this.setSuperHistoryClipsInternal(clipData);
            }

            public void onProgress(int progress) {
            }
        });
    }

    public void writePropertyToSetting() {
        long identity = Binder.clearCallingIdentity();
        Settings.Global.putString(this.mContext.getContentResolver(), CLIPBOARD, "1");
        Binder.restoreCallingIdentity(identity);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:18:0x0035  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void writeDataToSetting(java.lang.String r4, java.lang.String r5) {
        /*
            r3 = this;
            if (r5 == 0) goto L47
            int r0 = r5.length()
            r1 = 50
            if (r0 < r1) goto Lb
            goto L47
        Lb:
            long r0 = android.os.Binder.clearCallingIdentity()
            int r2 = r4.hashCode()
            switch(r2) {
                case -2108269058: goto L2b;
                case -795444780: goto L21;
                case -584428296: goto L17;
                default: goto L16;
            }
        L16:
            goto L35
        L17:
            java.lang.String r2 = "CLIPBOARD_PRIVACY_FIRST_TRIGER"
            boolean r2 = r4.equals(r2)
            if (r2 == 0) goto L16
            r2 = 1
            goto L36
        L21:
            java.lang.String r2 = "CLIPBOARD_PRIVACY_SWITCH"
            boolean r2 = r4.equals(r2)
            if (r2 == 0) goto L16
            r2 = 0
            goto L36
        L2b:
            java.lang.String r2 = "clipboard_checked"
            boolean r2 = r4.equals(r2)
            if (r2 == 0) goto L16
            r2 = 2
            goto L36
        L35:
            r2 = -1
        L36:
            switch(r2) {
                case 0: goto L3a;
                case 1: goto L3a;
                case 2: goto L3a;
                default: goto L39;
            }
        L39:
            goto L43
        L3a:
            android.content.Context r2 = r3.mContext
            android.content.ContentResolver r2 = r2.getContentResolver()
            android.provider.Settings.Global.putString(r2, r4, r5)
        L43:
            android.os.Binder.restoreCallingIdentity(r0)
            return
        L47:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.clipboard.VivoClipboardServiceImpl.writeDataToSetting(java.lang.String, java.lang.String):void");
    }

    private void writePrivacySupport(String key, String value) {
        long identity = Binder.clearCallingIdentity();
        Settings.Secure.putString(this.mContext.getContentResolver(), key, value);
        Binder.restoreCallingIdentity(identity);
    }

    private void updateClipboardConfigInfo() {
    }

    private boolean isLaunncherIconApp(String packageName) {
        long identity = Binder.clearCallingIdentity();
        try {
            if (VivoPermissionManager.getInstance() != null) {
                return VivoPermissionManager.getInstance().isLauncherIconApp(packageName);
            }
            Binder.restoreCallingIdentity(identity);
            return false;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public void showClipboardInput(final IVivoRemoteClipboardInput remote, final EditorInfo editorInfo) {
        deleteDeadLineData();
        this.mUI.post(new Runnable() { // from class: com.android.server.clipboard.VivoClipboardServiceImpl$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$showClipboardInput$0(remote, editorInfo);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showClipboardInput$0(IVivoRemoteClipboardInput remote, EditorInfo editorInfo) {
        VLog.d(TAG, "show clipboard input");
        synchronized (VivoClipboardInputController.class) {
            this.mVivoClipboardInputCtrl = new VivoClipboardInputController(this.mContext, remote, editorInfo, this.mUserId);
            this.mVivoClipboardInputCtrl.setWorkHandler(this.mWorkHandler);
            this.mVivoClipboardInputCtrl.setVivoClipboardService(this);
            this.mClipboardInputDataAdapter = this.mVivoClipboardInputCtrl.createInputAdapter(this.mContext, this.mUserId);
            this.mClipboardInputDataAdapter.setClipHistoryData(this.mVivoClipHistoryDataCtrl);
            this.mVivoClipboardInputCtrl.setClipboardDataAdapter(this.mClipboardInputDataAdapter);
            VLog.d(TAG, "start clipboard input " + this.mClipboardInputDataAdapter);
            this.mVivoClipboardInputCtrl.showWindow();
        }
    }

    public void viewClicked(IVivoRemoteClipboardInput remote, EditorInfo editorInfo) {
        VLog.d(TAG, "clipboard view clicked:" + this.mVivoClipboardInputCtrl);
        synchronized (VivoClipboardInputController.class) {
            if (this.mVivoClipboardInputCtrl != null) {
                this.mVivoClipboardInputCtrl.setRemoteClipboardInput(remote);
                this.mVivoClipboardInputCtrl.setEditorInfo(editorInfo);
            }
        }
    }

    public void updateExtractedText(final ExtractedText extractedText) {
        this.mUI.post(new Runnable() { // from class: com.android.server.clipboard.VivoClipboardServiceImpl$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$updateExtractedText$1(extractedText);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateExtractedText$1(ExtractedText extractedText) {
        VLog.d(TAG, "update extracted text");
        synchronized (VivoClipboardInputController.class) {
            if (this.mVivoClipboardInputCtrl != null) {
                this.mVivoClipboardInputCtrl.updateExtractedText(extractedText);
            }
        }
    }

    public void hideClipboardInput(final boolean animateExit) {
        this.mUI.post(new Runnable() { // from class: com.android.server.clipboard.VivoClipboardServiceImpl$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$hideClipboardInput$2(animateExit);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$hideClipboardInput$2(boolean animateExit) {
        VLog.d(TAG, "hide clipboard input");
        synchronized (VivoClipboardInputController.class) {
            if (this.mVivoClipboardInputCtrl != null) {
                this.mVivoClipboardInputCtrl.dismissWindow(animateExit);
            }
            this.mVivoClipboardInputCtrl = null;
            this.mClipboardInputDataAdapter = null;
        }
    }

    public boolean isClipboardInputShowing() {
        synchronized (VivoClipboardInputController.class) {
            if (this.mVivoClipboardInputCtrl != null && this.mVivoClipboardInputCtrl.isInputShowing()) {
                VLog.d(TAG, "clipboard input shown");
                return true;
            }
            VLog.d(TAG, "clipboard input hidden");
            return false;
        }
    }

    public boolean canShowClipboardInput() {
        synchronized (VivoClipboardInputController.class) {
            VLog.d(TAG, "clipboard input data empty:" + this.mVivoClipHistoryDataCtrl.isEmpty());
            if (!this.mVivoClipHistoryDataCtrl.isEmpty() && !isClipboardInputShowing()) {
                return true;
            }
            return false;
        }
    }

    public void showRemoteStatementDialog(final IVivoRemoteClipboardInput remote) {
        this.mUI.post(new Runnable() { // from class: com.android.server.clipboard.VivoClipboardServiceImpl$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$showRemoteStatementDialog$3(remote);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showRemoteStatementDialog$3(final IVivoRemoteClipboardInput remote) {
        synchronized (VivoClipboardInputController.class) {
            try {
                VivoDialogHelper statementDialogHelper = new VivoDialogHelper();
                DialogRequestParameters parameters = new DialogRequestParameters(1, -1);
                parameters.setTitle(this.mContext.getString(51250113));
                parameters.setPostiveButtonText(this.mContext.getString(51250123));
                parameters.setCanceledOnTouchOutside(true);
                statementDialogHelper.showCustomDialog(this.mContext, parameters, new VivoDialogCallbackDefault() { // from class: com.android.server.clipboard.VivoClipboardServiceImpl.2
                    public void onPositiveButtonClicked() {
                        VivoClipboardServiceImpl.this.writePropertyToSetting();
                        try {
                            remote.showClipboardInputAfterVerify();
                        } catch (RemoteException e) {
                            VLog.d(VivoClipboardServiceImpl.TAG, "vivoRemoteStatementCallBack RemoteException " + e.getMessage());
                        }
                    }

                    public void onNegativeButtonClicked() {
                    }

                    public void onResult(String reslult) {
                        if ("dialog_id_error".equals(reslult)) {
                            VLog.d(VivoClipboardServiceImpl.TAG, "showRemoteStatementDialog-result " + reslult);
                            VivoClipboardServiceImpl.this.writePropertyToSetting();
                        }
                    }

                    public WindowManager.LayoutParams modifyWindowParams(WindowManager.LayoutParams params) {
                        params.privateFlags |= 16;
                        return params;
                    }
                });
            } catch (Exception e) {
                VLog.d(TAG, "showRemoteStatementDialog " + e.getMessage());
                writePropertyToSetting();
            }
        }
    }

    public void writeClipdataToFile() {
    }

    public String getPackageName() {
        return this.mPackageName;
    }

    public void setPackageName(String packageName) {
        this.mPackageName = packageName;
    }

    private void generateFuzzyText(ClipboardData hisClipData) {
        String temp = hisClipData.getClipDataText().toString();
        String fuzzyText = FuzzyUtils.middleReplaceStar(temp);
        hisClipData.setFuzzyText(fuzzyText);
    }

    public void onUserChanged(int userId) {
        VLog.d(TAG, "onUserChanged userId: " + userId);
        this.mHandler.removeMessages(201);
        this.mHandler.sendMessage(this.mHandler.obtainMessage(201, userId, 0));
    }

    private void registerUserSwitchObserver() {
        try {
            ActivityManager.getService().registerUserSwitchObserver(this.mUserSwitchObserver, TAG);
        } catch (RemoteException e) {
            VLog.e(TAG, "Unable to register user switch observer");
        }
    }

    private void initClipsWriteThread() {
        this.mClipsHandler = new Handler(this.mWorkHandler.getLooper()) { // from class: com.android.server.clipboard.VivoClipboardServiceImpl.4
            @Override // android.os.Handler
            public void handleMessage(Message msg) {
                super.handleMessage(msg);
                VivoClipboardServiceImpl.this.handleClipsWriteMessage(msg);
            }
        };
        VLog.d(TAG, "initClipsWriteThread");
    }

    private void sendClipsWriteMessage(ClipBoardHistoryDataHelper clip, LinkedList<ClipboardData> data, int userId, int version) {
        VLog.d(TAG, "sendClipsWriteMessage userId: " + userId);
        this.mClipsHandler.removeMessages(userId);
        ClipsWriteBean clips = new ClipsWriteBean(clip, data);
        Message msg = this.mClipsHandler.obtainMessage();
        msg.what = userId;
        msg.obj = clips;
        msg.arg1 = version;
        this.mClipsHandler.sendMessage(msg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleClipsWriteMessage(Message msg) {
        int userId = msg.what;
        ClipsWriteBean clips = (ClipsWriteBean) msg.obj;
        VLog.d(TAG, "handleClipsWriteMessage userId: " + userId);
        clips.getClip().writeDataToFile(clips.getData(), msg.arg1);
    }

    private class ClipsWriteBean {
        private ClipBoardHistoryDataHelper mClip;
        private LinkedList<ClipboardData> mData;

        public ClipsWriteBean(ClipBoardHistoryDataHelper clip, LinkedList<ClipboardData> data) {
            this.mClip = null;
            this.mData = null;
            this.mClip = clip;
            this.mData = new LinkedList<>();
            this.mData.addAll(data);
        }

        public ClipBoardHistoryDataHelper getClip() {
            return this.mClip;
        }

        public LinkedList<ClipboardData> getData() {
            return this.mData;
        }
    }

    private class PrivacyContentObserver extends ContentObserver {
        public PrivacyContentObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            super.onChange(selfChange);
            VivoClipboardServiceImpl.this.refreshClipboardPrivacyPolicy();
        }
    }

    private class PrivacySwitchObserver extends ContentObserver {
        public PrivacySwitchObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            super.onChange(selfChange);
            VivoClipboardServiceImpl.this.refreshClipboardPrivacySwitch();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshXSpaceStatus() {
        try {
            this.mXSpaceStatus = Settings.Secure.getInt(this.mContext.getContentResolver(), "xspace_launcher_status");
        } catch (Exception e) {
            VLog.d(TAG, "Update XSpace status error:" + e.getMessage());
        }
        VLog.d(TAG, "Update XSpace status Status:" + this.mXSpaceStatus);
    }

    private class XSpaceStatusObserver extends ContentObserver {
        public XSpaceStatusObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            super.onChange(selfChange);
            VivoClipboardServiceImpl.this.refreshXSpaceStatus();
        }
    }

    public boolean isXSpaceApk(String pkgName, int userId) {
        VLog.d(TAG, "is xspace pkgName:" + pkgName + " userId:" + userId);
        if (userId == 666) {
            return true;
        }
        if (this.mPm != null && pkgName != null) {
            long callingId = Binder.clearCallingIdentity();
            try {
                int type = this.mPm.getVHiddenApplicaiton(pkgName, userId);
                Binder.restoreCallingIdentity(callingId);
                VLog.d(TAG, "is xspace type:" + type);
                return type != 1;
            } catch (Throwable th) {
                Binder.restoreCallingIdentity(callingId);
                throw th;
            }
        }
        return false;
    }

    private class SwitchCheckedBoserver extends ContentObserver {
        public SwitchCheckedBoserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            super.onChange(selfChange);
            VivoClipboardServiceImpl.this.updateSwitchChecked();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSwitchChecked() {
        if (IVigourTierConfig.CLIPBOARD_VOS_2_1) {
            String switch_checked = Settings.Global.getString(this.mContext.getContentResolver(), S_VOS_SWITCH_CHECKED_KEY);
            if (S_VOS_SWITCH_CHECKED_KEY.equals(switch_checked)) {
                this.mClipboardInputVosChecked = true;
            } else {
                this.mClipboardInputVosChecked = false;
            }
        }
    }

    public boolean checkPrivacyAccessAllowed(String pkg, String appName, String stack, int userId, ClipData clipData, boolean userFlag) {
        if (VivoClipboardDebugConfig.DEBUG) {
            VLog.d(TAG, "VivoClipboardService check Privacy mPrivacySwitch:" + this.mPrivacySwitch + " mVivoClipboardPrivacyEnable:" + this.mVivoClipboardPrivacyEnable + " pkg:" + pkg + " appName:" + appName + " userId:" + userId + " userFlag:" + userFlag);
        }
        if (!this.mPrivacySwitch || !this.mVivoClipboardPrivacyEnable || userFlag) {
            return true;
        }
        if (isApplicationSelf(pkg)) {
            if (VivoClipboardDebugConfig.DEBUG) {
                VLog.d(TAG, "checkPrivacyAccessAllowed isAppSelf");
            }
            return true;
        }
        if (isDefaultIme(pkg, userId)) {
            if (VivoClipboardDebugConfig.DEBUG) {
                VLog.d(TAG, "checkPrivacyAccessAllowed isDefault Ime");
            }
            return true;
        }
        if (isTokenOfApplication(pkg, clipData)) {
            if (VivoClipboardDebugConfig.DEBUG) {
                VLog.d(TAG, "checkPrivacyAccessAllowed isToken");
            }
            return true;
        }
        if (!isLaunncherIconApp(pkg)) {
            if (VivoClipboardDebugConfig.DEBUG) {
                VLog.d(TAG, "checkPrivacyAccessAllowed isSystem app Without Launcher Icon");
            }
            return true;
        }
        if (VivoPermissionWhitelist.mClipboardWhitePkgs.contains(pkg) || Binder.getCallingUid() < 10000) {
            if (VivoClipboardDebugConfig.DEBUG) {
                VLog.d(TAG, "checkPrivacyAccessAllowed isSystem app wl and uid:" + Binder.getCallingUid());
            }
            return true;
        }
        if (!isPrivateData(clipData)) {
            if (VivoClipboardDebugConfig.DEBUG) {
                VLog.d(TAG, "checkPrivacyAccessAllowed none policy is fitted,allowed to getPrimary");
            }
            return true;
        }
        HashMap<String, String> data = new HashMap<>();
        data.put("app_pak", pkg);
        data.put("app_name", appName);
        data.put("warehouse", stack);
        VcdUtils.vcd_lc_1(this.mContext, "F302", "F302|10012", data);
        if (this.mVivoClipInterceptController == null) {
            this.mVivoClipInterceptController = VivoClipInterceptController.getInstance(this.mContext, this.mWorkHandler);
        }
        int uid = Binder.getCallingUid();
        this.mVivoClipInterceptController.addClipInterceptData(new VivoClipInterceptData(pkg, appName, 1, uid, userId), userId);
        return false;
    }

    public void setStoredPackage(String pkg) {
        this.storedPkg = pkg;
    }

    private boolean isApplicationSelf(String pkg) {
        if (pkg != null && this.storedPkg != null && this.storedPkg.equals(pkg)) {
            if (VivoClipboardDebugConfig.DEBUG) {
                VLog.d(TAG, "isApplicationSelf");
                return true;
            }
            return true;
        }
        return false;
    }

    private boolean isTokenOfApplication(String pkg, ClipData clipData) {
        if (clipData == null || pkg == null) {
            return false;
        }
        Map<String, String> tokenRules = this.mVivoClipboardPrivacyPolicy.getTokenRules();
        String text = getClipDataText(clipData);
        String patternStr = tokenRules.get(pkg);
        if (text == null || patternStr == null || text.length() > this.MAX_CLIP_DATA_LENGTH || !text.matches(patternStr)) {
            return false;
        }
        if (VivoClipboardDebugConfig.DEBUG) {
            VLog.d(TAG, "isTokenOfApplication patternStr:" + patternStr);
            return true;
        }
        return true;
    }

    private boolean isPrivateData(ClipData clipData) {
        String text = getClipDataText(clipData);
        List<String> regexRules = this.mVivoClipboardPrivacyPolicy.getRegexRules();
        if (VivoClipboardDebugConfig.DEBUG) {
            VLog.d(TAG, "check private text:" + (text != null ? Integer.valueOf(text.length()) : " null ") + " regexRules: " + (regexRules != null ? Integer.valueOf(regexRules.size()) : " null "));
        }
        if (text == null || regexRules == null || text.length() > this.MAX_CLIP_DATA_LENGTH) {
            return false;
        }
        for (int i = 0; i < regexRules.size(); i++) {
            String patternStr = regexRules.get(i);
            if (patternStr != null && text.matches(patternStr)) {
                if (VivoClipboardDebugConfig.DEBUG) {
                    VLog.d(TAG, "isPrivateData patternStr:" + patternStr);
                    return true;
                }
                return true;
            }
        }
        return false;
    }

    private boolean isDefaultIme(String callingPackage, int userId) {
        String defaultIme = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "default_input_method", userId);
        if (!TextUtils.isEmpty(defaultIme)) {
            String imePkg = ComponentName.unflattenFromString(defaultIme).getPackageName();
            if (imePkg.equals(callingPackage)) {
                if (VivoClipboardDebugConfig.DEBUG) {
                    VLog.d(TAG, "isDefaultIme callingPackage:" + callingPackage + " userId:" + userId + " defaultIme:" + defaultIme + " imePkg:" + imePkg);
                    return true;
                }
                return true;
            }
            return false;
        }
        return false;
    }

    private String getClipDataText(ClipData clipData) {
        ClipData.Item item;
        if (clipData == null) {
            return null;
        }
        boolean isTextPlain = clipData.getDescription().hasMimeType(new String[]{"text/plain", "text/html"});
        CharSequence text = null;
        if (isTextPlain && clipData.getItemCount() > 0 && (item = clipData.getItemAt(0)) != null) {
            text = item.getText();
            String htmlText = item.getHtmlText();
            if (TextUtils.isEmpty(text) && htmlText != null) {
                text = htmlText;
            }
        }
        if (text == null) {
            return null;
        }
        return text.toString();
    }

    public VivoClipboardPrivacyPolicy getPrivacyPolicy() {
        return this.mVivoClipboardPrivacyPolicy;
    }

    public void sendFirstPrivacySwitch(String pkg, int userID) {
        if (!this.mVivoClipboardPrivacyEnable) {
            return;
        }
        String trigger = Settings.Global.getString(this.mContext.getContentResolver(), CLIPBOARD_PRIVACY_FIRST_TRIGER);
        boolean launcherIconApp = isLaunncherIconApp(pkg);
        boolean shouldSendBoradcast = (CLIPBOARD_PRIVACY_FIRST_TRIGER.equals(trigger) || this.mPrivacySwitch || !launcherIconApp) ? false : true;
        if (shouldSendBoradcast) {
            writeDataToSetting(CLIPBOARD_PRIVACY_FIRST_TRIGER, CLIPBOARD_PRIVACY_FIRST_TRIGER);
            long identity = Binder.clearCallingIdentity();
            try {
                Intent mIntent = new Intent("com.vivo.clipboard.privacy.FIRST.GETCLIP.TRIGGER");
                mIntent.putExtra("callingPackage", pkg);
                mIntent.setPackage("com.iqoo.secure");
                this.mContext.sendBroadcastAsUser(mIntent, UserHandle.SYSTEM);
                VLog.d(TAG, "sendFirstPrivacySwitch callingPackage:" + pkg + "userID:" + userID);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }
    }

    public boolean checkPolicyPermisson(int callingUid) {
        int userId = UserHandle.getUserId(callingUid);
        long origId = Binder.clearCallingIdentity();
        if (this.mDpm == null) {
            return true;
        }
        try {
            try {
                int type = this.mDpm.getCustomType();
                if (type > 0) {
                    int policy = this.mDpm.getRestrictionPolicy(null, VivoAudioServiceImpl.MSG.MSG_ON_VAPC_PROCESS_BTDEVICECHANGE_EVENT, userId);
                    if (policy == 1) {
                        Binder.restoreCallingIdentity(origId);
                        return false;
                    }
                }
            } catch (Exception e) {
                Slog.i(TAG, "clipboardAccessAllowed Remote Exception calling dpm: " + e);
            }
            return true;
        } finally {
            Binder.restoreCallingIdentity(origId);
        }
    }

    private void initSupClipboard() {
        recreateHistoryDataHelperIfNeed();
        saveOldVersionHistoryClipDataIfNeed();
        this.mVivoClipHistoryDataCtrl.initialize(this.mUserId);
        deleteDeadLineData();
    }

    private void recreateHistoryDataHelperIfNeed() {
        if (this.mClipBoardHistoryDataHelper == null) {
            this.mClipBoardHistoryDataHelper = new ClipBoardHistoryDataHelper(this.mContext, this.mUserId);
        } else if (this.mUserId != this.mClipBoardHistoryDataHelper.getUserId()) {
            this.mClipBoardHistoryDataHelper = new ClipBoardHistoryDataHelper(this.mContext, this.mUserId);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setSuperHistoryClipsInternal(List<VivoSupClipData> clips) {
        deleteDeadLineData();
        if (clips != null && clips.size() > 0) {
            VivoSupClipData clipData = clips.get(0);
            if (IVigourTierConfig.CLIPBOARD_VOS_2_1) {
                if (this.mClipboardInputVosChecked) {
                    if (clipData.getType() != 1 && clipData.getType() != 2) {
                        return;
                    }
                } else {
                    return;
                }
            }
            this.mVivoClipHistoryDataCtrl.addClipData(clipData);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void deleteDeadLineData() {
        if (IVigourTierConfig.CLIPBOARD_VOS_2_1 && this.mVivoClipHistoryDataCtrl != null) {
            this.mVivoClipHistoryDataCtrl.deleteDeadlineData();
        }
    }

    private void setDefaultValueForAccessNotificationIfNeed() {
        if (IVigourTierConfig.S_FOS) {
            int access = Settings.Secure.getInt(this.mContext.getContentResolver(), "clipboard_show_access_notifications", Integer.MAX_VALUE);
            if (access == Integer.MAX_VALUE) {
                VLog.d(TAG, "SET access notification default value");
                try {
                    Settings.Secure.putInt(this.mContext.getContentResolver(), "clipboard_show_access_notifications", 0);
                } catch (Exception e) {
                    VLog.d(TAG, "SET access notification default value error:" + e.getMessage());
                }
            }
        }
    }

    private class TimeChangedReceiver extends BroadcastReceiver {
        private TimeChangedReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action.equals("android.intent.action.TIME_SET")) {
                VivoClipboardServiceImpl.this.deleteDeadLineData();
            }
        }
    }

    private void saveOldVersionHistoryClipDataIfNeed() {
        if (this.mClipBoardHistoryDataHelper != null) {
            try {
                LinkedList<ClipboardData> clipboardDatas = this.mClipBoardHistoryDataHelper.readDataFromFile();
                Log.d(TAG, "saveOldVersionHistoryClipDataIfNeed clipboardDatas:" + clipboardDatas.size());
                if (clipboardDatas != null && clipboardDatas.size() > 0) {
                    for (int i = 0; i < clipboardDatas.size(); i++) {
                        VivoSupTextClipData textClip = new VivoSupTextClipData(1);
                        ClipboardData dataClip = clipboardDatas.get(i);
                        textClip.setUserId(this.mUserId);
                        textClip.setText(dataClip.getClipDataText());
                        textClip.setTimestamp(dataClip.getStartAgedTime());
                        textClip.setIsLocked(dataClip.getClipDataLockState());
                        this.mSupClipDao.save(textClip);
                    }
                    sendClipsWriteMessage(this.mClipBoardHistoryDataHelper, clipboardDatas, this.mUserId, 101);
                }
            } catch (Exception e) {
                VLog.d(TAG, "save old history clip error:" + e.getMessage());
            }
        }
    }

    public boolean checkSupClipboardUri(int callingUid, String cpiAuth) {
        VLog.d(TAG, "checkSupClipboardUri callingUid:" + callingUid + " cpiAuth:" + cpiAuth);
        if (!this.isSupClipboard) {
            return false;
        }
        long origId = Binder.clearCallingIdentity();
        String pkgName = "";
        try {
            pkgName = VivoPermissionManager.getInstance().getCallingPackageInfo(this.mContext, callingUid).packageName;
        } catch (Exception e) {
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(origId);
            throw th;
        }
        Binder.restoreCallingIdentity(origId);
        if (VivoClipboardDebugConfig.DEBUG) {
            VLog.d(TAG, "check supclip:  pkgName:" + pkgName + " cpiAuth:" + cpiAuth + " callingUid:" + callingUid);
        }
        if (pkgName == null || cpiAuth == null) {
            return false;
        }
        boolean isCallingPackageInWhiteList = false;
        Iterator<String> it = this.mSupClipboardPackages.iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            String packgeName = it.next();
            if (pkgName.equals(packgeName)) {
                isCallingPackageInWhiteList = true;
                break;
            }
        }
        if (!isCallingPackageInWhiteList && callingUid > 1000) {
            if (VivoClipboardDebugConfig.DEBUG) {
                VLog.d(TAG, "check supclip Package list false");
            }
            return false;
        }
        if (this.mVivoClipHistoryDataCtrl.contiansSpecialUri(cpiAuth)) {
            return true;
        }
        if (VivoClipboardDebugConfig.DEBUG) {
            VLog.d(TAG, "check supclip ret false");
        }
        return false;
    }

    public class PerRemoteClipboard {
        ClipData mClipData;
        ClipData mRemoteClipData;
        final int mUserId;
        final RemoteCallbackList<IVivoOnRemotePrimaryClipLoadedListener> primaryClipLoadedListeners = new RemoteCallbackList<>();

        public PerRemoteClipboard(int userId) {
            this.mUserId = userId;
        }
    }

    private class RemoteListenerInfo {
        final ClipData mClipData;
        final String mPackageName;
        final int mUid;

        RemoteListenerInfo(int uid, String packageName, ClipData clipData) {
            this.mUid = uid;
            this.mPackageName = packageName;
            this.mClipData = clipData;
        }
    }

    public PerRemoteClipboard getClipboardLocked(int userId) {
        PerRemoteClipboard puc = this.mRemoteClipboards.get(userId);
        if (puc == null) {
            PerRemoteClipboard puc2 = new PerRemoteClipboard(userId);
            this.mRemoteClipboards.put(userId, puc2);
            return puc2;
        }
        return puc;
    }

    public ClipData loadPrimaryClipIfNeed(final IVivoOnRemotePrimaryClipLoadedListener listener, final ClipData origin, final String pkg, int userId) {
        final PerRemoteClipboard remoteClipboard = getClipboardLocked(userId);
        VivoRemoteClipData remoteClipData = new VivoRemoteClipData(origin);
        VLog.d(TAG, "Clipboard serviceimpl loadedPrimaryClipIfNeed remote clipData:" + remoteClipData.toString());
        vcd_load(remoteClipData);
        if (remoteClipData.isRemote() && remoteClipData.containUris()) {
            if (remoteClipboard.mClipData == origin && remoteClipboard.mRemoteClipData != null) {
                vcd_success(remoteClipData);
                return remoteClipboard.mRemoteClipData;
            }
            remoteClipboard.primaryClipLoadedListeners.register(listener, new RemoteListenerInfo(userId, pkg, origin));
            if (VivoClipboardDebugConfig.DEBUG) {
                VLog.d(TAG, "Clipboard serviceimpl loadRemoteClipData");
            }
            this.mVivoSupClipboardManager.loadRemoteClipData(origin, userId, new VivoSupClipboardCallback() { // from class: com.android.server.clipboard.VivoClipboardServiceImpl.5
                public void onLoadClipDataFailed(int errorCode, String errorMsg) {
                    if (VivoClipboardDebugConfig.DEBUG) {
                        VLog.d(VivoClipboardServiceImpl.TAG, "loadPrimaryClip onLoadClipDataFailed errorCode:" + errorCode + " errorMsg:" + errorMsg);
                    }
                    remoteClipboard.mClipData = null;
                    remoteClipboard.mRemoteClipData = null;
                    VivoClipboardServiceImpl.this.sendClipLoadedFailedBroadcast(remoteClipboard, pkg, origin, errorCode, errorMsg);
                    remoteClipboard.primaryClipLoadedListeners.unregister(listener);
                }

                public void onLoadClipDataSuccess(ClipData remote) {
                    if (VivoClipboardDebugConfig.DEBUG) {
                        VLog.d(VivoClipboardServiceImpl.TAG, "loadPrimaryClip onLoadClipDataSuccess remote:" + remote.toString());
                    }
                    remoteClipboard.mClipData = origin;
                    remoteClipboard.mRemoteClipData = remote;
                    VivoClipboardServiceImpl.this.vcd_success(new VivoRemoteClipData(remote));
                    VivoClipboardServiceImpl.this.sendClipLoadedSuccessBroadcast(remoteClipboard, pkg, remote, origin);
                    remoteClipboard.primaryClipLoadedListeners.unregister(listener);
                }

                public void onProgress(int progress) {
                    boolean z = VivoClipboardDebugConfig.DEBUG;
                    VivoClipboardServiceImpl.this.sendProgressBroadcast(remoteClipboard, pkg, progress, origin);
                }

                public void showProgressDialog(String deviceName, String nickName) {
                    if (VivoClipboardDebugConfig.DEBUG) {
                        VLog.d(VivoClipboardServiceImpl.TAG, "loadPrimaryClip showProgressDialog");
                    }
                    VivoClipboardServiceImpl.this.vcd_progress(pkg);
                    VivoClipboardServiceImpl.this.sendShowProgressDialogBroadcast(remoteClipboard, pkg, deviceName, nickName, origin);
                }
            });
            return null;
        }
        if (remoteClipData.isRemote()) {
            vcd_success(remoteClipData);
        }
        return origin;
    }

    public void cancelLoadRemotePrimaryClip(int type, int userId) {
        vcd_click(type);
        if (type == 0) {
            return;
        }
        this.mVivoSupClipboardManager.cancelLoadRemotePrimaryClip(userId);
    }

    private void vcd_click(int type) {
        HashMap<String, String> vcd_send = new HashMap<>();
        vcd_send.put("is_click", String.valueOf(type ^ 1));
        VcdUtils.vcd_lc_1(this.mContext, "F302", "F302|10018", vcd_send);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void vcd_progress(String pkg) {
        HashMap<String, String> vcd_send = new HashMap<>();
        vcd_send.put("pkg", pkg);
        VcdUtils.vcd_lc_1(this.mContext, "F302", "F302|10017", vcd_send);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void vcd_success(VivoRemoteClipData remoteClipData) {
        if (remoteClipData != null) {
            HashMap<String, String> vcd_send = new HashMap<>();
            vcd_send.put("original_equ", resetDeviceType(remoteClipData.getDeviceType()));
            vcd_send.put("target_equ", resetDeviceType(remoteClipData.getLocalDeviceType()));
            vcd_send.put(VivoDragDropReport.REPORT_FILE_TYPE_KEY, resetFileType(remoteClipData.getType()));
            VcdUtils.vcd_lc_1(this.mContext, "F302", "F302|10019", vcd_send);
        }
    }

    private void vcd_load(VivoRemoteClipData remoteClipData) {
        if (remoteClipData != null) {
            HashMap<String, String> vcd_send = new HashMap<>();
            vcd_send.put("original_equ", resetDeviceType(remoteClipData.getDeviceType()));
            vcd_send.put("target_equ", resetDeviceType(remoteClipData.getLocalDeviceType()));
            vcd_send.put(VivoDragDropReport.REPORT_FILE_TYPE_KEY, resetFileType(remoteClipData.getType()));
            VcdUtils.vcd_lc_1(this.mContext, "F302", "F302|10016", vcd_send);
        }
    }

    private String resetDeviceType(int type) {
        switch (type) {
            case 32:
                return "1";
            case 64:
                return "3";
            case 256:
                return "2";
            default:
                return "0";
        }
    }

    private String resetFileType(int type) {
        switch (type) {
            case 1:
                return "1";
            case 2:
            case 3:
                return "2";
            case 4:
                return "3";
            case 5:
            case 6:
            case 7:
            default:
                return "0";
            case 8:
                return "4";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendClipLoadedFailedBroadcast(PerRemoteClipboard clipboard, String pkg, ClipData origin, int errorCode, String errorMsg) {
        long ident = Binder.clearCallingIdentity();
        int n = clipboard.primaryClipLoadedListeners.beginBroadcast();
        for (int i = 0; i < n; i++) {
            try {
                try {
                    RemoteListenerInfo li = (RemoteListenerInfo) clipboard.primaryClipLoadedListeners.getBroadcastCookie(i);
                    if (VivoClipboardDebugConfig.DEBUG) {
                        VLog.d(TAG, "sendClipLoadedFailedBroadcast li.mClipData == origin: " + (li.mClipData == origin) + " li.mClipData: " + li.mClipData.toString() + " origin: " + origin.toString() + " li.mPackageName:" + li.mPackageName + " pkg:" + pkg);
                    }
                    if (li.mClipData == origin && li.mPackageName == pkg) {
                        clipboard.primaryClipLoadedListeners.getBroadcastItem(i).onClipDataLoadFailed(errorCode, errorMsg);
                    }
                } catch (RemoteException | SecurityException e) {
                    if (VivoClipboardDebugConfig.DEBUG) {
                        VLog.d(TAG, "sendClipLoadedFailedBroadcast error: " + e.getMessage());
                    }
                }
            } finally {
                clipboard.primaryClipLoadedListeners.finishBroadcast();
                Binder.restoreCallingIdentity(ident);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendClipLoadedSuccessBroadcast(PerRemoteClipboard clipboard, String pkg, ClipData remote, ClipData origin) {
        long ident = Binder.clearCallingIdentity();
        int n = clipboard.primaryClipLoadedListeners.beginBroadcast();
        for (int i = 0; i < n; i++) {
            try {
                try {
                    RemoteListenerInfo li = (RemoteListenerInfo) clipboard.primaryClipLoadedListeners.getBroadcastCookie(i);
                    if (VivoClipboardDebugConfig.DEBUG) {
                        VLog.d(TAG, "sendClipLoadedSuccessBroadcast li.mClipData == origin: " + (li.mClipData == origin) + " li.mClipData: " + li.mClipData.toString() + " origin: " + origin.toString() + " li.mPackageName:" + li.mPackageName + " pkg:" + pkg);
                    }
                    if (li.mClipData == origin && li.mPackageName == pkg) {
                        clipboard.primaryClipLoadedListeners.getBroadcastItem(i).onClipDataLoadSuccess(remote);
                    }
                } catch (RemoteException | SecurityException e) {
                    if (VivoClipboardDebugConfig.DEBUG) {
                        VLog.d(TAG, "sendClipLoadedSuccessBroadcast error: " + e.getMessage());
                    }
                }
            } finally {
                clipboard.primaryClipLoadedListeners.finishBroadcast();
                Binder.restoreCallingIdentity(ident);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendProgressBroadcast(PerRemoteClipboard clipboard, String pkg, int progress, ClipData origin) {
        long ident = Binder.clearCallingIdentity();
        int n = clipboard.primaryClipLoadedListeners.beginBroadcast();
        for (int i = 0; i < n; i++) {
            try {
                try {
                    RemoteListenerInfo li = (RemoteListenerInfo) clipboard.primaryClipLoadedListeners.getBroadcastCookie(i);
                    if (VivoClipboardDebugConfig.DEBUG) {
                        VLog.d(TAG, "sendClipLoadedSuccessBroadcast li.mClipData == origin: " + (li.mClipData == origin) + " li.mClipData: " + li.mClipData.toString() + " origin: " + origin.toString() + " li.mPackageName:" + li.mPackageName + " pkg:" + pkg);
                    }
                    if (li.mClipData == origin && li.mPackageName == pkg) {
                        clipboard.primaryClipLoadedListeners.getBroadcastItem(i).onUpdataProgress(progress);
                    }
                } catch (RemoteException | SecurityException e) {
                    if (VivoClipboardDebugConfig.DEBUG) {
                        VLog.d(TAG, "sendClipLoadedSuccessBroadcast error: " + e.getMessage());
                    }
                }
            } finally {
                clipboard.primaryClipLoadedListeners.finishBroadcast();
                Binder.restoreCallingIdentity(ident);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendShowProgressDialogBroadcast(PerRemoteClipboard clipboard, String pkg, String deviceName, String nickName, ClipData origin) {
        long ident = Binder.clearCallingIdentity();
        int n = clipboard.primaryClipLoadedListeners.beginBroadcast();
        for (int i = 0; i < n; i++) {
            try {
                try {
                    RemoteListenerInfo li = (RemoteListenerInfo) clipboard.primaryClipLoadedListeners.getBroadcastCookie(i);
                    if (VivoClipboardDebugConfig.DEBUG) {
                        VLog.d(TAG, "sendClipLoadedSuccessBroadcast li.mClipData == origin: " + (li.mClipData == origin) + " li.mClipData: " + li.mClipData.toString() + " origin: " + origin.toString() + " li.mPackageName:" + li.mPackageName + " pkg:" + pkg);
                    }
                    if (li.mClipData == origin && li.mPackageName == pkg) {
                        clipboard.primaryClipLoadedListeners.getBroadcastItem(i).showProgressDialog(deviceName, nickName);
                    }
                } catch (RemoteException | SecurityException e) {
                    if (VivoClipboardDebugConfig.DEBUG) {
                        VLog.d(TAG, "sendClipLoadedSuccessBroadcast error: " + e.getMessage());
                    }
                }
            } finally {
                clipboard.primaryClipLoadedListeners.finishBroadcast();
                Binder.restoreCallingIdentity(ident);
            }
        }
    }

    private boolean isNoteImageString(String callingPackage, ClipData clip) {
        try {
            boolean isNote = "com.android.notes".equals(callingPackage);
            String data = clip.getItemAt(0).getText().toString();
            if (!isNote) {
                return false;
            }
            if (data.indexOf(this.mNoteImageString) == -1) {
                return false;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void addClipActionListener(IVivoClipActionListener vivoClipActionListener) {
        if (vivoClipActionListener == null || isClipActionRegistered(vivoClipActionListener)) {
            return;
        }
        synchronized (this.mClipActionListener) {
            this.mClipActionListener.register(vivoClipActionListener);
        }
    }

    public void removeClipActionListener(IVivoClipActionListener vivoClipActionListener) {
        synchronized (this.mClipActionListener) {
            if (vivoClipActionListener != null) {
                this.mClipActionListener.unregister(vivoClipActionListener);
            }
        }
    }

    private boolean isClipActionRegistered(IVivoClipActionListener vivoClipActionListener) {
        synchronized (this.mClipActionListener) {
            int size = this.mClipActionListener.beginBroadcast();
            for (int i = 0; i < size; i++) {
                IVivoClipActionListener listener = this.mClipActionListener.getBroadcastItem(i);
                if (listener != null && vivoClipActionListener.asBinder() == listener.asBinder()) {
                    this.mClipActionListener.finishBroadcast();
                    return true;
                }
            }
            this.mClipActionListener.finishBroadcast();
            return false;
        }
    }

    public void dispatchClipAction(String callingPackage, ClipData clipData, int action) {
        synchronized (this.mClipActionListener) {
            int size = this.mClipActionListener.beginBroadcast();
            for (int i = 0; i < size; i++) {
                try {
                    try {
                        VLog.d(TAG, "dispatchClipAction:callingPackage:" + callingPackage + ",clipData:" + clipData);
                        this.mClipActionListener.getBroadcastItem(i).dispatchClipAction(callingPackage, clipData, action);
                    } catch (RemoteException | SecurityException e) {
                        VLog.d(TAG, ",dispatchClipAction:" + e);
                    }
                } finally {
                    this.mClipActionListener.finishBroadcast();
                }
            }
        }
    }
}
