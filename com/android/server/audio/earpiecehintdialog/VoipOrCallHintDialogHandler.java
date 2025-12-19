package com.android.server.audio.earpiecehintdialog;

import android.R;
import android.app.ActivityThread;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.drawable.AnimationDrawable;
import android.hardware.devicestate.DeviceState;
import android.hardware.devicestate.DeviceStateManager;
import android.hardware.display.DisplayManager;
import android.media.AudioFeatures;
import android.media.AudioSystem;
import android.media.IAudioFeatureCallback;
import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.Log;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.TextView;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.common.utils.VLog;
import com.vivo.media.AudioUtils;
import com.vivo.media.FeatureService;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.services.mediametrics.audio.threadexp.VivoRecordThreadExpAnchor;
import com.vivo.vivoaudiopolicy.VivoAudioPolicyManager;
import java.lang.reflect.Field;
import java.util.function.Consumer;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class VoipOrCallHintDialogHandler {
    private static final int MSG_NOTIFY_ANIM_VOIP_CALL_HINT_DIALOG_WIFI_EVENT = 11;
    private static final int MSG_NOTIFY_CREATE_VOIP_CALL_HINT_DIALOG_EVENT = 1001;
    private static final int MSG_NOTIFY_HANDLE_VOIP_CALL_HINT_DIALOG_EVENT = 1000;
    private static final int MSG_NOTIFY_SHOW_VOIP_CALL_HINT_DIALOG_EVENT = 10;
    private static final int SHOW_VOIP_CALL_HINT_DIALOG_EVENT_DELAY_TIME_MS = 2000;
    private static final String TAG = "VoipOrCallHintDialogHandler";
    private static final String TAG_DEVICE_CHANGE = "ReceiveAudioState";
    private static final long TIME_24H_IN_MS = 86400000;
    private static final String VIVO_PERSIST_VOIP_CALL_HINT_COUNT_FOR_EARPIECE = "persist.vivo.audio.feature.voip_call_hint_count_for_earpiece";
    private static final String VIVO_PERSIST_VOIP_CALL_HINT_INTERVAL_FOR_EARPIECE = "persist.vivo.audio.feature.voip_call_hint_interval_for_earpiece";
    private static final String VIVO_VOIP_OR_CALL_HINT_COUNT_FOR_EARPIECE = "vivo_voip_or_call_hint_count_for_earpiece";
    private static final String VIVO_VOIP_OR_CALL_HINT_INTERVAL_FOR_EARPIECE = "vivo_voip_or_call_hint_interval_for_earpiece";
    private static final boolean V_DEBUG = false;
    private static final boolean V_ENABLE_LOCAL_CACHE_DIALOG = false;
    private static final boolean V_ENABLE_LOCAL_FEATURE_SYSTEM_HANDLER = true;
    private static final boolean V_ENABLE_LOCAL_MAIN_HANDLER = true;
    private static final boolean V_ENABLE_UNREGISTER_DSM_FSL = false;
    private AnimationDrawable mAnimVoipOrCallHintPhone;
    private AnimationDrawable mAnimVoipOrCallHintWifi;
    private final ContentResolver mContentResolver;
    private final Context mContext;
    private DeviceStateManager mDSManager;
    private DeviceChangeCallback mDeviceChangeCallback;
    private Handler mEventHandler;
    private final FeatureService mFS;
    private FeatureSystemThread mFeatureSystemThread;
    private DeviceStateManager.DeviceStateCallback mFoldStateListener;
    private Boolean mFolded;
    private TextView mTvVoipCallHint;
    private AlertDialog mVoipOrCallHintDialog;
    private int mDevTypes = -1;
    private int mDevState = -1;
    private boolean mDialogNotShowedOnSystemReady = false;
    private VivoAudioPolicyManager mVAPM = VivoAudioPolicyManager.getInstance();

    public VoipOrCallHintDialogHandler(Context con, Handler h, ContentResolver cr, FeatureService fs) {
        this.mContext = con;
        this.mContentResolver = cr;
        this.mFS = fs;
        if (!allowShowWithConditionCntShowed()) {
            onSystemReadyForNotShow(h);
        } else {
            VLog.d(TAG, "VoipOrCallHintDialogHandler constructor , create looper thread START");
            createFeatureSystemThread();
        }
    }

    private class DeviceChangeCallback extends IAudioFeatureCallback.Stub {
        private DeviceChangeCallback() {
        }

        public void onFeatureChanged(String params) {
            AudioFeatures.TagParameters tp = new AudioFeatures.TagParameters(params);
            if (!VoipOrCallHintDialogHandler.TAG_DEVICE_CHANGE.equals(tp.tag())) {
                return;
            }
            int devTypes = tp.getInt(VivoMultiLandsConstants.WINDOWS_RATIO_DEVICE, -1);
            int devState = tp.getInt("state", -1);
            if (devTypes == -1 || devState == -1) {
                return;
            }
            VoipOrCallHintDialogHandler.this.onDeviceChangeEvent(devTypes, devState);
        }

        public int getClientPid() {
            return 0;
        }

        public int getClientTid() {
            return 0;
        }
    }

    private void registerDeviceChangeCallback() {
        if (this.mFS == null) {
            VLog.e(TAG, "registerDeviceChangeCallback mFeatureService is NULL");
            return;
        }
        VLog.d(TAG, "registerDeviceChangeCallback mDeviceChangeCallback: " + this.mDeviceChangeCallback);
        if (this.mDeviceChangeCallback != null) {
            return;
        }
        this.mDeviceChangeCallback = new DeviceChangeCallback();
        this.mFS.registerAudioFeatureCallback(this.mDeviceChangeCallback, TAG_DEVICE_CHANGE, (IBinder) null);
    }

    private void unregisterDeviceChangeCallback() {
        if (this.mFS == null) {
            VLog.e(TAG, "unregisterDeviceChangeCallback mFeatureService is NULL");
            return;
        }
        VLog.d(TAG, "unregisterAudioFeatureCallback mDeviceChangeCallback: " + this.mDeviceChangeCallback);
        if (this.mDeviceChangeCallback == null) {
            return;
        }
        this.mFS.unregisterAudioFeatureCallback(this.mDeviceChangeCallback, TAG_DEVICE_CHANGE);
        this.mDeviceChangeCallback = null;
    }

    private void onSystemReadyForNotShow(Handler h) {
        VLog.d(TAG, "onSystemReadyForNotShow called");
        this.mDialogNotShowedOnSystemReady = true;
        createMainThreadHandler(h);
        registerDSMFoldStateListenerForVideoVolume();
    }

    private void registerDSMFoldStateListenerForVideoVolume() {
        registerDSMFoldStateListenerOnUiThread(this.mEventHandler);
    }

    private void createMainThreadHandler(Handler h) {
        Looper minLooper = Looper.getMainLooper();
        VLog.d(TAG, "createMainThreadHandler minLooper: " + minLooper);
        if (h != null && h.getLooper() == minLooper) {
            VLog.d(TAG, "createMainThreadHandler h is minLooper Handler");
            this.mEventHandler = h;
        } else {
            this.mEventHandler = minLooper == null ? h : new EventHandler(minLooper);
        }
    }

    private void createFeatureSystemThread() {
        this.mFeatureSystemThread = new FeatureSystemThread();
        this.mFeatureSystemThread.start();
        waitForAudioHandlerCreation();
        registerDSMFoldStateListenerOnUiThread(this.mEventHandler);
        registerDeviceChangeCallback();
    }

    private void waitForAudioHandlerCreation() {
        synchronized (this) {
            while (this.mEventHandler == null) {
                try {
                    wait();
                } catch (InterruptedException e) {
                    Log.e(TAG, "Interrupted while waiting on voip call dialog handler.");
                }
            }
        }
    }

    private class FeatureSystemThread extends Thread {
        FeatureSystemThread() {
            super("FeatureService");
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            Looper.prepare();
            synchronized (VoipOrCallHintDialogHandler.this) {
                VoipOrCallHintDialogHandler.this.mEventHandler = VoipOrCallHintDialogHandler.this.new EventHandler();
                VoipOrCallHintDialogHandler.this.notify();
                VLog.d(VoipOrCallHintDialogHandler.TAG, "the handler of mEventHandler has been created");
            }
            Looper.loop();
        }
    }

    private class EventHandler extends Handler {
        public EventHandler() {
        }

        public EventHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            VLog.d(VoipOrCallHintDialogHandler.TAG, ", handleMessage msg.what = " + msg.what);
            switch (msg.what) {
                case 10:
                    VoipOrCallHintDialogHandler.this.showVoipOrCallHintDialogOnUiThread_1();
                    break;
                case 11:
                    VoipOrCallHintDialogHandler.this.startWifiAnimVoipOrCallHintOnUiThread();
                    break;
                case 1000:
                    VoipOrCallHintDialogHandler.this.onDeviceChangeEventOnUiThread(msg.arg1, msg.arg2);
                    break;
                case 1001:
                    VoipOrCallHintDialogHandler.this.createVoipOrCallHintDialogOnUiThread();
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removePendingShowEventOrDismissOfVoipOrCallHintDialog(String reason) {
        removePendingShowEventOrDismissOfVoipOrCallHintDialog(reason, false);
    }

    private void removePendingShowEventOrDismissOfVoipOrCallHintDialog(String reason, boolean destroy) {
        VLog.d(TAG, "remove or dismiss of dialog, destroy: true, reason: " + reason);
        dismissVoipOrCallHintDialog(true);
        if (1 == 0 || !destroy) {
            return;
        }
        this.mDevTypes = -1;
        this.mDevState = -1;
        unregisterDeviceChangeCallback();
        unregisterDSMFoldStateListener();
    }

    public void onDeviceChangeEvent(int devTypes, int devState) {
        this.mDevTypes = devTypes;
        this.mDevState = devState;
        if (!allowShowWithConditionCntShowed()) {
            if (this.mEventHandler == null || this.mVoipOrCallHintDialog == null) {
                return;
            }
            removePendingShowEventOrDismissOfVoipOrCallHintDialog("showed count > showedCountLimit, destroy dialog", true);
            return;
        }
        if (this.mEventHandler == null) {
            VLog.e(TAG, "the handler of mEventHandler has not been created");
        } else {
            this.mEventHandler.sendMessage(this.mEventHandler.obtainMessage(1000, devTypes, devState));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onDeviceChangeEventOnUiThread(int devTypes, int devState) {
        VLog.d(TAG, "onDeviceChangeEvent devTypes: " + AudioSystem.getOutputDeviceName(devTypes) + ", devState: " + devState);
        if (devTypes != 1) {
            removePendingShowEventOrDismissOfVoipOrCallHintDialog("device is not only earpiece");
            return;
        }
        if (devState != 1) {
            removePendingShowEventOrDismissOfVoipOrCallHintDialog("device is not opened");
        } else if (!isPadOfDevFold()) {
            removePendingShowEventOrDismissOfVoipOrCallHintDialog("isPadOfDevFold=false");
        } else {
            handleVoipOrCallHintDialogOnUiThread();
        }
    }

    private boolean isPadOfDevFold() {
        boolean isPadOfDevFold = DeviceInfoUtils.isDeviceFoldAndScreenAsPad(this.mContext);
        if (this.mFolded == null) {
            return isPadOfDevFold;
        }
        return !this.mFolded.booleanValue();
    }

    private boolean isInVoipOrCall() {
        if (this.mVAPM == null) {
            this.mVAPM = VivoAudioPolicyManager.getInstance();
        }
        return "true".equals(this.mVAPM.getVivoAudioPolicyParameters("isPhoneCallState")) || "true".equals(this.mVAPM.getVivoAudioPolicyParameters("isVoipState"));
    }

    private void setDeviceFolded(boolean folded) {
        VLog.d(TAG, "setDeviceFolded cached mFolded: " + this.mFolded + ", new folded: " + folded + ", mDevTypes: " + this.mDevTypes + ", mDevState: " + this.mDevState);
        if (this.mFolded != null && this.mFolded.booleanValue() == folded) {
            return;
        }
        this.mFolded = Boolean.valueOf(folded);
        AudioSystem.setParameters(this.mFolded.booleanValue() ? "FoldStatus=1" : "FoldStatus=0");
        if (!this.mFolded.booleanValue()) {
            if (this.mDevTypes != -1 && !isDialogShowing()) {
                onDeviceChangeEvent(this.mDevTypes, this.mDevState);
                return;
            }
            return;
        }
        if (isDialogShowing()) {
            updateAllowingConditions();
        }
        removePendingShowEventOrDismissOfVoipOrCallHintDialog("device is folded now");
    }

    private /* synthetic */ void lambda$setDeviceFolded$0() {
        VLog.d(TAG, "isPadOfDevFold: " + isPadOfDevFold() + ", mFolded: " + this.mFolded);
    }

    private void registerDSMFoldStateListenerOnUiThread(final Handler h) {
        if (h == null) {
            VLog.e(TAG, "registerDSM, mEventHandler is null");
        } else {
            h.post(new Runnable() { // from class: com.android.server.audio.earpiecehintdialog.VoipOrCallHintDialogHandler$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerDSMFoldStateListenerOnUiThread$1(h);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: registerDSMFoldStateListener, reason: merged with bridge method [inline-methods] */
    public void lambda$registerDSMFoldStateListenerOnUiThread$1(Handler h) {
        if (this.mDSManager == null) {
            this.mDSManager = (DeviceStateManager) this.mContext.getSystemService(DeviceStateManager.class);
        }
        if (this.mDSManager != null && this.mFoldStateListener == null) {
            this.mFoldStateListener = new VoipCallFoldStateListener(new Consumer() { // from class: com.android.server.audio.earpiecehintdialog.VoipOrCallHintDialogHandler$$ExternalSyntheticLambda1
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$registerDSMFoldStateListener$2((Boolean) obj);
                }
            });
            this.mDSManager.registerCallback(new HandlerExecutor(h), this.mFoldStateListener);
            VLog.d(TAG, "registerDSMFoldStateListener successfully");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerDSMFoldStateListener$2(Boolean folded) {
        setDeviceFolded(folded.booleanValue());
    }

    private void unregisterDSMFoldStateListener() {
    }

    private static class VoipCallFoldStateListener implements DeviceStateManager.DeviceStateCallback {
        private final Consumer<Boolean> mDelegate;
        private Boolean mFolded;

        public VoipCallFoldStateListener(Consumer<Boolean> listener) {
            this.mDelegate = listener;
        }

        public void onDeviceStateChanged(DeviceState deviceState) {
            onStateChanged(deviceState.getIdentifier());
        }

        public void onStateChanged(int state) {
            if (!DeviceInfoUtils.isDeviceTypeFold()) {
                return;
            }
            boolean folded = (state == 1 || state == 100) ? false : true;
            VLog.d(VoipOrCallHintDialogHandler.TAG, "onStateChanged cached old mFolded: " + this.mFolded + ", new folded: " + folded + ", new state: " + state);
            if (this.mFolded != null && this.mFolded.booleanValue() == folded) {
                return;
            }
            this.mFolded = Boolean.valueOf(folded);
            this.mDelegate.accept(this.mFolded);
        }
    }

    private boolean isFolderState() throws IllegalAccessException, NoSuchFieldException, ClassNotFoundException, IllegalArgumentException {
        DisplayManager dm = (DisplayManager) this.mContext.getSystemService("display");
        Display defaultDisplay = dm.getDisplay(0);
        try {
            Field mDisplayInfo = Display.class.getDeclaredField("mDisplayInfo");
            mDisplayInfo.setAccessible(true);
            Object info = mDisplayInfo.get(defaultDisplay);
            Class clazz = Class.forName("android.view.DisplayInfo");
            Field uniqueId = clazz.getDeclaredField("uniqueId");
            uniqueId.setAccessible(true);
            String uniqueID = (String) uniqueId.get(info);
            VLog.d(TAG, "isFolderState display info uniqueID: " + uniqueID);
            return "local:secondary".equals(uniqueID);
        } catch (Exception e) {
            e.printStackTrace();
            Log.e(TAG, "isFolderState exception:" + e.getMessage());
            return false;
        }
    }

    private boolean allowShowWithConditionCntShowed() {
        int prevCntShowed = Settings.Global.getInt(this.mContentResolver, VIVO_VOIP_OR_CALL_HINT_COUNT_FOR_EARPIECE, 0);
        int showedCountLimit = SystemProperties.getInt(VIVO_PERSIST_VOIP_CALL_HINT_COUNT_FOR_EARPIECE, 2);
        if (prevCntShowed >= showedCountLimit) {
            VLog.d(TAG, "allowShowDialog, not allowed for prevCntShowed: " + prevCntShowed + ", showedCountLimit: " + showedCountLimit);
            return false;
        }
        return true;
    }

    private boolean allowShowDialogWithConditions() {
        if (!allowShowWithConditionCntShowed()) {
            return false;
        }
        long intervalShowed = Settings.Global.getLong(this.mContentResolver, VIVO_VOIP_OR_CALL_HINT_INTERVAL_FOR_EARPIECE, 0L);
        long curOsTimeInMs = System.currentTimeMillis();
        long showedTimeMsLimit = SystemProperties.getLong(VIVO_PERSIST_VOIP_CALL_HINT_INTERVAL_FOR_EARPIECE, 86400000L);
        if (intervalShowed > 0 && curOsTimeInMs - intervalShowed < showedTimeMsLimit) {
            VLog.d(TAG, "allowShowDialog, not allowed for intervalShowed: " + intervalShowed + ", curOsTimeInMs: " + curOsTimeInMs + ", showedTimeMsLimit: " + showedTimeMsLimit);
            return false;
        }
        if (isDialogShowing()) {
            VLog.d(TAG, "allowShowDialog, not allowed for : dialog is showing now, do nothing");
            return false;
        }
        return true;
    }

    private void handleVoipOrCallHintDialogOnUiThread() {
        if (!allowShowDialogWithConditions()) {
            return;
        }
        removePendingShowEventOrDismissOfVoipOrCallHintDialog("show a new dialog");
        showVoipOrCallHintDialogOnUiThread();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAllowingConditions() {
        int prevCntShowed = Settings.Global.getInt(this.mContentResolver, VIVO_VOIP_OR_CALL_HINT_COUNT_FOR_EARPIECE, 0);
        long intervalShowed = Settings.Global.getLong(this.mContentResolver, VIVO_VOIP_OR_CALL_HINT_INTERVAL_FOR_EARPIECE, 0L);
        long curOsTimeInMs = System.currentTimeMillis();
        boolean intervalSaved = Settings.Global.putLong(this.mContentResolver, VIVO_VOIP_OR_CALL_HINT_INTERVAL_FOR_EARPIECE, curOsTimeInMs);
        boolean cntSaved = Settings.Global.putInt(this.mContentResolver, VIVO_VOIP_OR_CALL_HINT_COUNT_FOR_EARPIECE, prevCntShowed + 1);
        VLog.d(TAG, "updateAllowingConditions prevCntShowed: " + prevCntShowed + ", cntSaved: " + cntSaved + ", intervalShowed: " + intervalShowed + ", intervalSaved: " + intervalSaved + ", curOsTimeInMs: " + curOsTimeInMs);
    }

    private void showVoipOrCallHintDialogOnUiThread() {
        this.mEventHandler.sendEmptyMessageDelayed(10, VivoNetEvolve.RETRY_INTERVAL_UNIT);
    }

    private boolean isDialogShowing() {
        return this.mVoipOrCallHintDialog != null && this.mVoipOrCallHintDialog.isShowing();
    }

    private void dismissVoipOrCallHintDialog(boolean destroy) {
        VLog.d(TAG, "dismissVoipOrCallHintDialog destroy: " + destroy + ", dialog: " + this.mVoipOrCallHintDialog);
        if (!isDialogShowing()) {
            this.mEventHandler.removeMessages(10);
            stopAnimForVoipOrCallHint(destroy);
            if (destroy) {
                this.mVoipOrCallHintDialog = null;
                this.mTvVoipCallHint = null;
                return;
            }
            return;
        }
        VLog.d(TAG, "dismissVoipOrCallHintDialog dismiss dialog NOW");
        stopAnimForVoipOrCallHint(destroy);
        this.mVoipOrCallHintDialog.dismiss();
        if (destroy) {
            this.mVoipOrCallHintDialog = null;
            this.mTvVoipCallHint = null;
        }
    }

    private void stopAnimForVoipOrCallHint(boolean destroy) {
        if (this.mAnimVoipOrCallHintPhone != null) {
            this.mEventHandler.removeMessages(11);
            this.mAnimVoipOrCallHintPhone.stop();
            if (destroy) {
                this.mAnimVoipOrCallHintPhone = null;
            }
        }
        if (this.mAnimVoipOrCallHintWifi != null) {
            this.mAnimVoipOrCallHintWifi.stop();
            if (destroy) {
                this.mAnimVoipOrCallHintWifi = null;
            }
        }
    }

    public void startWifiAnimVoipOrCallHint() {
        Log.e(TAG, "Need use our local handler implementation!");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startWifiAnimVoipOrCallHintOnUiThread() {
        if (this.mAnimVoipOrCallHintWifi == null) {
            return;
        }
        this.mAnimVoipOrCallHintWifi.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startPhoneAnimVoipOrCallHint() {
        if (this.mAnimVoipOrCallHintPhone == null || this.mAnimVoipOrCallHintWifi == null) {
            return;
        }
        int durationTime = 0;
        for (int i = 0; i < this.mAnimVoipOrCallHintPhone.getNumberOfFrames(); i++) {
            durationTime += this.mAnimVoipOrCallHintPhone.getDuration(i);
        }
        this.mAnimVoipOrCallHintPhone.start();
        this.mEventHandler.sendEmptyMessageDelayed(11, durationTime);
    }

    public void showVoipOrCallHintDialog() {
        Log.e(TAG, "Need use our local handler implementation!");
    }

    private void createVoipOrCallHintDialog() {
        if (this.mEventHandler == null) {
            VLog.e(TAG, "the handler of mEventHandler has not been created");
        } else {
            this.mEventHandler.sendEmptyMessage(1001);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void adapteUiNightModeIfNeed() throws Resources.NotFoundException {
        TextView tvHint = this.mTvVoipCallHint;
        AlertDialog dialog = this.mVoipOrCallHintDialog;
        if (dialog == null) {
            return;
        }
        Context ctx = getSystemUiContext(0);
        int currentNightMode = ctx.getResources().getConfiguration().uiMode & 48;
        VLog.d(TAG, "adapteUiNightModeIfNeed, currentNightMode(0x20 opened): " + currentNightMode);
        if (currentNightMode != 32) {
            changeBtnColorNightIfNeed(ctx, dialog);
            return;
        }
        if (tvHint != null) {
            tvHint.setTextColor(Color.parseColor("#E6E6E6"));
        }
        changeBtnColorNightIfNeed(ctx, dialog);
    }

    protected void changeBtnColorNightIfNeed(Context ctx, AlertDialog dialog) throws Resources.NotFoundException {
        if (!checkMaterialYouOverlayEnable(ctx)) {
            return;
        }
        int color = ctx.getResources().getColor(R.color.system_accent1_600);
        VLog.d(TAG, "changeBtnColorNightIfNeed, dialog BUTTON set color: " + color);
        changeBtnColorNight(dialog, -3, color);
    }

    protected void changeBtnColorNight(AlertDialog dialog, int identifier, int color) {
        dialog.getButton(identifier).setTextColor(color);
    }

    public static boolean checkMaterialYouOverlayEnable(Context ctx) {
        if (!AudioUtils.isOverSeas()) {
            return false;
        }
        try {
            String overlayPackageJson = Settings.Secure.getString(ctx.getContentResolver(), "theme_customization_overlay_packages");
            JSONObject jsonObject = overlayPackageJson == null ? new JSONObject() : new JSONObject(overlayPackageJson);
            return "1".equals(jsonObject.optString("material_you_overlay_enable"));
        } catch (Exception e) {
            Log.e(TAG, "Failed to parse THEME_CUSTOMIZATION_OVERLAY_PACKAGES.", e);
            return false;
        }
    }

    private Context getSystemUiContext(int displayId) {
        return ActivityThread.currentActivityThread().getSystemUiContext(displayId);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void createVoipOrCallHintDialogOnUiThread() {
        try {
            createVoipOrCallHintDialogOnUiThread_1();
        } catch (Exception e) {
            e.printStackTrace();
            VLog.e(TAG, "createVoipOrCallHintDialogOnUiThread, error msg: " + e.getMessage());
        }
    }

    private void createVoipOrCallHintDialogOnUiThread_1() {
        VLog.d(TAG, "createVoipOrCallHintDialogOnUiThread START dialog: " + this.mVoipOrCallHintDialog);
        Context ctx = getSystemUiContext(0);
        View view = LayoutInflater.from(ctx).inflate(50528259, (ViewGroup) null, false);
        ImageView ivDialogWifi = (ImageView) view.findViewById(51183852);
        ImageView ivDialogPhone = (ImageView) view.findViewById(51183851);
        this.mTvVoipCallHint = (TextView) view.findViewById(51184058);
        this.mAnimVoipOrCallHintWifi = (AnimationDrawable) ivDialogWifi.getDrawable();
        this.mAnimVoipOrCallHintPhone = (AnimationDrawable) ivDialogPhone.getDrawable();
        AlertDialog.Builder builder = new AlertDialog.Builder(ctx, 51314692).setView(view).setNeutralButton(ctx.getString(51249426), new DialogInterface.OnClickListener() { // from class: com.android.server.audio.earpiecehintdialog.VoipOrCallHintDialogHandler.1
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                VoipOrCallHintDialogHandler.this.updateAllowingConditions();
            }
        });
        this.mVoipOrCallHintDialog = builder.create();
        this.mVoipOrCallHintDialog.setCancelable(false);
        this.mVoipOrCallHintDialog.setCanceledOnTouchOutside(false);
        this.mVoipOrCallHintDialog.setOnShowListener(new DialogInterface.OnShowListener() { // from class: com.android.server.audio.earpiecehintdialog.VoipOrCallHintDialogHandler.2
            @Override // android.content.DialogInterface.OnShowListener
            public void onShow(DialogInterface dialog) throws Resources.NotFoundException {
                VoipOrCallHintDialogHandler.this.adapteUiNightModeIfNeed();
                VoipOrCallHintDialogHandler.this.startPhoneAnimVoipOrCallHint();
            }
        });
        this.mVoipOrCallHintDialog.setOnDismissListener(new DialogInterface.OnDismissListener() { // from class: com.android.server.audio.earpiecehintdialog.VoipOrCallHintDialogHandler.3
            @Override // android.content.DialogInterface.OnDismissListener
            public void onDismiss(DialogInterface dialog) {
                VoipOrCallHintDialogHandler.this.removePendingShowEventOrDismissOfVoipOrCallHintDialog("dialog onDismiss called");
            }
        });
        Window w = this.mVoipOrCallHintDialog.getWindow();
        if (w == null) {
            removePendingShowEventOrDismissOfVoipOrCallHintDialog("window of dialog is null", true);
            VLog.e(TAG, "createVoipOrCallHintDialogOnUiThread ERROR, window of dialog is null");
        } else {
            w.setType(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
            w.setType(2038);
            w.setType(VivoRecordThreadExpAnchor.VIVO_AUDIO_MM_EVENTTYPE);
            VLog.d(TAG, "createVoipOrCallHintDialogOnUiThread END dialog: " + this.mVoipOrCallHintDialog);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showVoipOrCallHintDialogOnUiThread_1() {
        if (this.mVoipOrCallHintDialog == null) {
            createVoipOrCallHintDialogOnUiThread();
        }
        if (!isInVoipOrCall()) {
            removePendingShowEventOrDismissOfVoipOrCallHintDialog("isInVoipOrCall=false for showing event");
            return;
        }
        VLog.d(TAG, "showVoipOrCallHintDialogOnUiThread_1 show dialog: " + this.mVoipOrCallHintDialog);
        if (this.mVoipOrCallHintDialog != null) {
            this.mVoipOrCallHintDialog.show();
        }
    }
}
