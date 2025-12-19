package com.android.server.policy.key;

import android.app.ActivityManager;
import android.app.KeyguardManager;
import android.app.UserSwitchObserver;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.ContentObserver;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;
import android.os.PowerManager;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.view.Display;
import android.view.KeyEvent;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.policy.AVivoInterceptKeyCallback;
import com.android.server.policy.VivoWMPHook;
import com.android.server.policy.VivoWMPHookThread;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/* loaded from: classes.dex */
public class VivoAIKeyHandler extends AVivoInterceptKeyCallback {
    static final String ACTION_KEY_GUIDE;
    public static final int BIND_MSG_DOUBLE_CLICK = 1003;
    public static final int BIND_MSG_DOWN = 1000;
    public static final int BIND_MSG_LONG_PRESS = 1002;
    public static final int BIND_MSG_UP = 1001;
    static final long DOUBLE_CLICK_DURATION = 200;
    public static final String KEY_ACTIVE = "vivo.aikey.active";
    static final long LONG_PRESS_DURATION = 500;
    private static final int MSG_DOUBLE_CLICK_TIMEOUT = 6;
    private static final int MSG_FORCE_UPDATE = 5;
    private static final int MSG_KEY_DOWN = 2;
    private static final int MSG_KEY_LONGPRESS_TIMEOUT = 4;
    private static final int MSG_KEY_MAKE_UPDATE = 3;
    private static final int MSG_KEY_UP = 1;
    private static final int MSG_KEY_VOICE_PREPOST_TIMEOUT = 8;
    private static final int MSG_UPDATE_SETTINGS = 7;
    private static final int MSG_UPDATE_SETTINGS_FOR_USER_SWITCH = 9;
    static final boolean SupportDoubleClick;
    static final boolean SupportLongPress;
    static final boolean SupportShortClick;
    static final String TAG = "VivoAIKeyHandler";
    static final long VOICE_PREPOST_DURATION = 300;
    private ContentObserver contentObserver;
    private Context mContext;
    private VivoAIKeyDoubleClick mDoubleHandler;
    private Handler mHandler;
    private boolean mHasMultiDisplay;
    private VivoAIKeyLongPress mLongHandler;
    private VivoAIKeyShortPress mShortHandler;
    private VivoAIKeyExtend mVivoAIKeyExtend;
    private VivoWMPHook mVivoWMPHook;
    private PowerManager.WakeLock mWakeLock;
    private static boolean mDebug = SystemProperties.getBoolean("per.debug.aikey", false);
    static final boolean OverSea = SystemProperties.getBoolean(ISystemPropKey.VERSION_OVERSEA, false);
    private boolean isDownPress = false;
    private long systemReadyTime = 0;
    private AtomicBoolean mNeedChange = new AtomicBoolean(true);
    private AtomicBoolean mIsFirstTime = new AtomicBoolean(true);
    private List<KeepRecord> mKeeps = new ArrayList(2);
    private final Set<Target> mNeedUpEvents = new HashSet();
    private boolean isSystemReady = false;
    private BroadcastReceiver mPackageReceiver = new BroadcastReceiver() { // from class: com.android.server.policy.key.VivoAIKeyHandler.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent != null && intent.getData() != null) {
                intent.getData().getSchemeSpecificPart();
                String action = intent.getAction();
                if (TextUtils.equals("android.intent.action.PACKAGE_ADDED", action) || TextUtils.equals("android.intent.action.PACKAGE_REMOVED", action) || TextUtils.equals("android.intent.action.PACKAGE_CHANGED", action)) {
                    VivoAIKeyHandler.this.mNeedChange.set(true);
                }
            }
        }
    };
    UserSwitchObserver mUserSwitchListener = new UserSwitchObserver() { // from class: com.android.server.policy.key.VivoAIKeyHandler.2
        public void onUserSwitching(int newUserId) {
        }

        public void onUserSwitchComplete(int newUserId) {
            VLog.d(VivoAIKeyHandler.TAG, "switch Complete " + newUserId);
            Settings.System.putIntForUser(VivoAIKeyHandler.this.mContext.getContentResolver(), VivoAIKeyExtend.AIKEY_DISABLE, 0, -2);
            VivoAIKeyHandler.this.mHandler.sendEmptyMessage(9);
        }
    };
    private KeyCallback mCallback = new KeyCallback();

    static {
        SupportShortClick = SystemProperties.getInt("ro.vivo.aikey.shortpress", 1) == 1;
        SupportLongPress = SystemProperties.getInt("ro.vivo.aikey.longpress", 1) == 1;
        SupportDoubleClick = SystemProperties.getInt("ro.vivo.aikey.doubleclick", 1) == 1;
        ACTION_KEY_GUIDE = OverSea ? "vivo.intent.action.AIKEY_FIRST_PRESS" : "vivo.intent.action.INSIDE_AIKEY_FIRST_PRESS";
    }

    private class KeyCallback implements Handler.Callback {
        private static final int KEY_TYPE_DOUBLE_CLICK = 3;
        private static final int KEY_TYPE_DOWN = 1;
        private static final int KEY_TYPE_LONG_PRESS = 2;
        private long mLastUp;
        private int status;
        private boolean waitDoubleClick;

        private KeyCallback() {
            this.status = 0;
            this.mLastUp = 0L;
            this.waitDoubleClick = false;
        }

        @Override // android.os.Handler.Callback
        public boolean handleMessage(Message msg) {
            if (!VivoAIKeyHandler.this.isSystemReady) {
                VivoAIKeyHandler.this.isSystemReady = ActivityManager.isSystemReady();
                if (!VivoAIKeyHandler.this.isSystemReady) {
                    return true;
                }
                VivoAIKeyHandler.this.mNeedChange.set(true);
                VLog.v(VivoAIKeyHandler.TAG, "***system ready");
                VivoAIKeyHandler.this.systemReadyTime = SystemClock.elapsedRealtime();
                VivoAIKeyHandler.this.mHandler.sendEmptyMessageDelayed(5, 180000L);
                if (VivoAIKeyHandler.this.mLongHandler != null) {
                    VivoAIKeyHandler.this.mLongHandler.systemReady();
                }
            }
            VivoAIKeyHandler.this.updateData();
            if (msg.what != 9 && VivoAIKeyHandler.this.mVivoAIKeyExtend.isNeedDisableAIKey()) {
                return true;
            }
            switch (msg.what) {
                case 3:
                    KeyguardManager keyguardManager = (KeyguardManager) VivoAIKeyHandler.this.mContext.getSystemService("keyguard");
                    if (keyguardManager.isKeyguardLocked() || !VivoAIKeyHandler.this.isSystemReady) {
                        VivoAIKeyHandler.this.mHandler.sendEmptyMessageDelayed(3, 60000L);
                    } else {
                        VivoAIKeyHandler.this.mHandler.sendEmptyMessage(7);
                    }
                    return true;
                case 4:
                case 6:
                default:
                    if (VivoAIKeyHandler.SupportDoubleClick) {
                        process2(msg);
                    } else {
                        process(msg);
                    }
                    return true;
                case 5:
                    VLog.d(VivoAIKeyHandler.TAG, "force update component data after system ready, prevent PKMS does not return any data");
                    VivoAIKeyHandler.this.mNeedChange.set(true);
                    VivoAIKeyHandler.this.updateData();
                    return true;
                case 7:
                case 9:
                    VivoAIKeyHandler.this.updateSettings();
                    VivoAIKeyHandler.this.mNeedChange.set(true);
                    VivoAIKeyHandler.this.updateData();
                    VivoAIKeyHandler.this.mVivoAIKeyExtend.updateSettings();
                    return true;
                case 8:
                    VivoAIKeyHandler.this.mLongHandler.sendVoicePreload(VivoAIKeyHandler.this.mContext);
                    return true;
            }
        }

        void onKeyDown(KeyEvent event) {
            if (!VivoAIKeyHandler.this.isDownPress || (event != null && event.getRepeatCount() == 0)) {
                VivoAIKeyHandler.this.isDownPress = true;
                Message message = VivoAIKeyHandler.this.mHandler.obtainMessage(2);
                message.obj = event;
                VivoAIKeyHandler.this.mHandler.sendMessage(message);
                VivoAIKeyHandler.this.setLongPressTimeout();
            }
        }

        void onkeyUp(KeyEvent event) {
            if (VivoAIKeyHandler.this.mHandler.hasMessages(4)) {
                VivoAIKeyHandler.this.mHandler.removeMessages(4);
            }
            Message message = VivoAIKeyHandler.this.mHandler.obtainMessage(1);
            message.obj = event;
            VivoAIKeyHandler.this.mHandler.sendMessage(message);
        }

        private void process(Message msg) {
            switch (msg.what) {
                case 1:
                    if (this.status == 1) {
                        VivoAIKeyHandler.this.mNeedUpEvents.addAll(VivoAIKeyHandler.this.mShortHandler.dispatchShortDown());
                        VivoAIKeyHandler.this.mShortHandler.disaptchUp(VivoAIKeyHandler.this.mNeedUpEvents);
                        if (VivoAIKeyHandler.this.mHandler.hasMessages(8)) {
                            VivoAIKeyHandler.this.mHandler.removeMessages(8);
                        }
                    } else if (this.status == 2) {
                        VivoAIKeyHandler.this.mLongHandler.disaptchUp(VivoAIKeyHandler.this.mNeedUpEvents, VivoAIKeyHandler.this);
                        VLog.v(VivoAIKeyHandler.TAG, "*long press");
                    }
                    VivoAIKeyHandler.this.mNeedUpEvents.clear();
                    if (VivoAIKeyHandler.this.mWakeLock != null && VivoAIKeyHandler.this.mWakeLock.isHeld()) {
                        VivoAIKeyHandler.this.mWakeLock.release();
                        break;
                    }
                    break;
                case 2:
                    if (msg.obj == null) {
                        VLog.e(VivoAIKeyHandler.TAG, "error! no down keyevent");
                        break;
                    } else {
                        if (!VivoAIKeyHandler.this.mWakeLock.isHeld()) {
                            VivoAIKeyHandler.this.mWakeLock.acquire(VivoNetEvolve.RETRY_INTERVAL_UNIT);
                        }
                        this.status = 1;
                        if (VivoAIKeyHandler.this.mIsFirstTime.get()) {
                            VivoAIKeyHandler.this.mKeeps.clear();
                            break;
                        }
                    }
                    break;
                case 4:
                    if (VivoAIKeyHandler.mDebug) {
                        VLog.d(VivoAIKeyHandler.TAG, "long press " + VivoAIKeyHandler.this.isDownPress + " right side key trigger = " + VivoAIKeyHandler.this.mVivoWMPHook.mVivoPolicy.isRightSideKeyTriggered() + " isAiKeyHandled = " + VivoAIKeyHandler.this.mVivoWMPHook.mVivoPolicy.isAIKeyHandled());
                    }
                    if (VivoAIKeyHandler.this.isDownPress && !VivoAIKeyHandler.this.mVivoWMPHook.mVivoPolicy.isRightSideKeyTriggered() && !VivoAIKeyHandler.this.mVivoWMPHook.mVivoPolicy.isAIKeyHandled()) {
                        VivoAIKeyHandler.this.mNeedUpEvents.addAll(VivoAIKeyHandler.this.mLongHandler.dispatchLongPress(VivoAIKeyHandler.this));
                        this.status = 2;
                        break;
                    }
                    break;
            }
        }

        void onKeyDown2(KeyEvent event) {
            if (!VivoAIKeyHandler.this.isDownPress || (event != null && event.getRepeatCount() == 0)) {
                VivoAIKeyHandler.this.isDownPress = true;
                Message message = VivoAIKeyHandler.this.mHandler.obtainMessage(2);
                message.obj = event;
                VivoAIKeyHandler.this.mHandler.sendMessage(message);
                VivoAIKeyHandler.this.setLongPressTimeout();
            }
        }

        void onKeyUp2(KeyEvent event) {
            if (VivoAIKeyHandler.this.mHandler.hasMessages(4)) {
                VivoAIKeyHandler.this.mHandler.removeMessages(4);
            }
            Message message = VivoAIKeyHandler.this.mHandler.obtainMessage(1);
            message.obj = event;
            VivoAIKeyHandler.this.mHandler.sendMessage(message);
        }

        private void process2(Message msg) {
            switch (msg.what) {
                case 1:
                    if (VivoAIKeyHandler.this.mHandler.hasMessages(6)) {
                        VivoAIKeyHandler.this.mHandler.removeMessages(6);
                    }
                    if (VivoAIKeyHandler.this.mHandler.hasMessages(4)) {
                        VivoAIKeyHandler.this.mHandler.removeMessages(4);
                    }
                    if (this.status == 1) {
                        if (VivoAIKeyHandler.this.mHandler.hasMessages(8)) {
                            VivoAIKeyHandler.this.mHandler.removeMessages(8);
                        }
                        if (!this.waitDoubleClick) {
                            this.waitDoubleClick = true;
                            this.mLastUp = SystemClock.uptimeMillis();
                            VivoAIKeyHandler.this.mHandler.sendEmptyMessageDelayed(6, VivoAIKeyHandler.DOUBLE_CLICK_DURATION);
                            VLog.d(VivoAIKeyHandler.TAG, "up at " + this.mLastUp);
                        } else {
                            this.waitDoubleClick = false;
                            VivoAIKeyHandler.this.mDoubleHandler.disaptchUp();
                            VLog.v(VivoAIKeyHandler.TAG, "*double click");
                        }
                    } else if (this.status == 2) {
                        VivoAIKeyHandler.this.mLongHandler.disaptchUp(VivoAIKeyHandler.this.mNeedUpEvents, VivoAIKeyHandler.this);
                        this.waitDoubleClick = false;
                        VLog.v(VivoAIKeyHandler.TAG, "*long press");
                    }
                    VivoAIKeyHandler.this.mNeedUpEvents.clear();
                    if (VivoAIKeyHandler.this.mWakeLock != null && VivoAIKeyHandler.this.mWakeLock.isHeld()) {
                        VivoAIKeyHandler.this.mWakeLock.release();
                        break;
                    }
                    break;
                case 2:
                    if (msg.obj == null) {
                        VLog.e(VivoAIKeyHandler.TAG, "error! no down keyevent");
                        break;
                    } else {
                        KeyEvent keyEvent = (KeyEvent) msg.obj;
                        Log.d(VivoAIKeyHandler.TAG, "down at " + keyEvent.getDownTime());
                        if (!VivoAIKeyHandler.this.mWakeLock.isHeld()) {
                            VivoAIKeyHandler.this.mWakeLock.acquire(VivoNetEvolve.RETRY_INTERVAL_UNIT);
                        }
                        this.status = 1;
                        if (VivoAIKeyHandler.this.mIsFirstTime.get()) {
                            VivoAIKeyHandler.this.mKeeps.clear();
                        }
                        if (this.waitDoubleClick) {
                            if (VivoAIKeyHandler.this.mHandler.hasMessages(6)) {
                                VivoAIKeyHandler.this.mHandler.removeMessages(6);
                            }
                            if (keyEvent.getDownTime() - this.mLastUp <= VivoAIKeyHandler.DOUBLE_CLICK_DURATION) {
                                VivoAIKeyHandler.this.setLongPressTimeout();
                                break;
                            }
                        }
                    }
                    break;
                case 4:
                    if (VivoAIKeyHandler.mDebug) {
                        VLog.d(VivoAIKeyHandler.TAG, "long press " + VivoAIKeyHandler.this.isDownPress + " right side key trigger = " + VivoAIKeyHandler.this.mVivoWMPHook.mVivoPolicy.isRightSideKeyTriggered() + " isAiKeyHandled = " + VivoAIKeyHandler.this.mVivoWMPHook.mVivoPolicy.isAIKeyHandled());
                    }
                    if (VivoAIKeyHandler.this.isDownPress && !VivoAIKeyHandler.this.mVivoWMPHook.mVivoPolicy.isRightSideKeyTriggered() && !VivoAIKeyHandler.this.mVivoWMPHook.mVivoPolicy.isAIKeyHandled()) {
                        VivoAIKeyHandler.this.mNeedUpEvents.addAll(VivoAIKeyHandler.this.mLongHandler.dispatchLongPress(VivoAIKeyHandler.this));
                        this.status = 2;
                        break;
                    }
                    break;
                case 6:
                    if (this.waitDoubleClick) {
                        this.waitDoubleClick = false;
                        VivoAIKeyHandler.this.mNeedUpEvents.addAll(VivoAIKeyHandler.this.mShortHandler.dispatchShortDown());
                        VivoAIKeyHandler.this.mShortHandler.disaptchUp(VivoAIKeyHandler.this.mNeedUpEvents);
                        this.status = 0;
                        VLog.v(VivoAIKeyHandler.TAG, "*click");
                        if (VivoAIKeyHandler.this.mHandler.hasMessages(8)) {
                            VivoAIKeyHandler.this.mHandler.removeMessages(8);
                            break;
                        }
                    }
                    break;
            }
        }
    }

    public VivoAIKeyHandler(VivoWMPHook vivoWMPHook, Context context) {
        this.contentObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.policy.key.VivoAIKeyHandler.3
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) throws InterruptedException {
                super.onChange(selfChange);
                try {
                    if (VivoAIKeyHandler.this.mContext != null) {
                        ContentResolver contentResolver = VivoAIKeyHandler.this.mContext.getContentResolver();
                        VivoAIKeyHandler.this.mShortHandler.setShortChoose(Settings.System.getStringForUser(contentResolver, VivoAIKeyShortPress.USER_SELECT_SHORT_PRESS, -2));
                        VivoAIKeyHandler.this.mLongHandler.setLongPressChoose(Settings.System.getStringForUser(contentResolver, VivoAIKeyLongPress.USER_LONG_PRESS_SELECT, -2));
                        VivoAIKeyHandler.this.mDoubleHandler.setChoose(Settings.System.getStringForUser(contentResolver, VivoAIKeyDoubleClick.USER_SELECT, -2));
                        if (VivoAIKeyHandler.OverSea && VivoAIKeyHandler.this.mIsFirstTime.get()) {
                            boolean isFirst = Settings.Secure.getIntForUser(contentResolver, "jovi_btn_first_guide", 1, -2) == 1;
                            VivoAIKeyHandler.this.mIsFirstTime.set(isFirst);
                            VLog.d(VivoAIKeyHandler.TAG, "isFirst " + isFirst + ", size = " + VivoAIKeyHandler.this.mKeeps.size());
                            if (!VivoAIKeyHandler.this.mIsFirstTime.get() && VivoAIKeyHandler.this.mKeeps.size() > 0) {
                                try {
                                    Thread.sleep(1500L);
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                                for (KeepRecord r : VivoAIKeyHandler.this.mKeeps) {
                                    VivoAIKeyHandler.this.sendToTarget(r.componentName, r.intent, r.target, r.type);
                                }
                                VivoAIKeyHandler.this.mKeeps.clear();
                            }
                        }
                    }
                    VivoAIKeyHandler.this.mNeedChange.set(true);
                    VivoAIKeyHandler.mDebug = SystemProperties.getBoolean("per.debug.aikey", false);
                    VivoAIKeyHandler.this.updateData();
                } catch (Exception e2) {
                    e2.printStackTrace();
                }
            }
        };
        try {
            this.mVivoWMPHook = vivoWMPHook;
            this.mContext = context;
            this.mHasMultiDisplay = hasMultiDisplay();
            this.mHandler = new Handler(VivoWMPHookThread.getHandlerThread().getLooper(), this.mCallback);
            this.mVivoAIKeyExtend = new VivoAIKeyExtend(context, this.mHandler);
            this.mShortHandler = new VivoAIKeyShortPress(this);
            this.mLongHandler = new VivoAIKeyLongPress(this, this.mContext);
            this.mDoubleHandler = new VivoAIKeyDoubleClick(this, this.mContext);
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction("android.intent.action.PACKAGE_ADDED");
            intentFilter.addAction("android.intent.action.PACKAGE_REMOVED");
            intentFilter.addAction("android.intent.action.PACKAGE_CHANGED");
            intentFilter.addDataScheme("package");
            context.registerReceiver(this.mPackageReceiver, intentFilter, null, this.mHandler);
            PowerManager powerManager = (PowerManager) this.mContext.getSystemService("power");
            this.mWakeLock = powerManager.newWakeLock(1, "AIKey");
            ContentResolver contentResolver = context.getContentResolver();
            VLog.d(TAG, "aikey_version set 10");
            if (10 > Settings.Global.getInt(contentResolver, "aikey_version", 0)) {
                String shortKey = Settings.Global.getString(contentResolver, VivoAIKeyShortPress.USER_SELECT_SHORT_PRESS);
                String longKey = Settings.Global.getString(contentResolver, VivoAIKeyLongPress.USER_LONG_PRESS_SELECT);
                String doubleKey = Settings.Global.getString(contentResolver, VivoAIKeyDoubleClick.USER_SELECT);
                Settings.System.putStringForUser(contentResolver, VivoAIKeyShortPress.USER_SELECT_SHORT_PRESS, shortKey, -2);
                Settings.System.putStringForUser(contentResolver, VivoAIKeyLongPress.USER_LONG_PRESS_SELECT, longKey, -2);
                Settings.System.putStringForUser(contentResolver, VivoAIKeyDoubleClick.USER_SELECT, doubleKey, -2);
            }
            Settings.Global.putInt(contentResolver, "aikey_version", 10);
            Settings.System.putIntForUser(contentResolver, VivoAIKeyExtend.AIKEY_DISABLE, 0, -2);
            updateSettings();
            Uri uri = Uri.withAppendedPath(Settings.System.CONTENT_URI, VivoAIKeyShortPress.USER_SELECT_SHORT_PRESS);
            contentResolver.registerContentObserver(uri, true, this.contentObserver, -1);
            Uri uri2 = Uri.withAppendedPath(Settings.System.CONTENT_URI, VivoAIKeyLongPress.USER_LONG_PRESS_SELECT);
            this.mContext.getContentResolver().registerContentObserver(uri2, true, this.contentObserver, -1);
            Uri uri3 = Uri.withAppendedPath(Settings.System.CONTENT_URI, VivoAIKeyDoubleClick.USER_SELECT);
            context.getContentResolver().registerContentObserver(uri3, true, this.contentObserver, -1);
            Uri uri4 = Uri.withAppendedPath(Settings.Secure.CONTENT_URI, "jovi_btn_first_guide");
            this.mIsFirstTime.set(Settings.Secure.getIntForUser(contentResolver, "jovi_btn_first_guide", 1, -2) == 1);
            if (OverSea && this.mIsFirstTime.get()) {
                contentResolver.registerContentObserver(uri4, true, this.contentObserver, -1);
            }
            ActivityManager.getService().registerUserSwitchObserver(this.mUserSwitchListener, TAG);
            this.mHandler.sendEmptyMessageDelayed(3, 120000L);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSettings() {
        ContentResolver contentResolver = this.mContext.getContentResolver();
        this.mShortHandler.setShortChoose(Settings.System.getStringForUser(contentResolver, VivoAIKeyShortPress.USER_SELECT_SHORT_PRESS, -2));
        this.mLongHandler.setLongPressChoose(Settings.System.getStringForUser(contentResolver, VivoAIKeyLongPress.USER_LONG_PRESS_SELECT, -2));
        this.mDoubleHandler.setChoose(Settings.System.getStringForUser(contentResolver, VivoAIKeyDoubleClick.USER_SELECT, -2));
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public boolean onCheckForward(int keyCode, KeyEvent event) {
        return false;
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyDown(int keyCode, KeyEvent event) {
        if (this.mHasMultiDisplay) {
            VLog.d(TAG, "onKeyDown mHasMultiDisplay return");
            return -100;
        }
        if (this.mVivoWMPHook.mVivoPolicy.isAIKeyHandled()) {
            VLog.d(TAG, "onKeyDown isAIKeyHandled return");
            return -100;
        }
        if (this.mVivoAIKeyExtend.isAlarm()) {
            return -100;
        }
        switch (this.mState) {
            case 0:
                if (SupportDoubleClick) {
                    this.mCallback.onKeyDown2(event);
                } else {
                    this.mCallback.onKeyDown(event);
                }
            case 1:
            default:
                return -100;
        }
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyUp(int keyCode, KeyEvent event) {
        if (this.mHasMultiDisplay) {
            VLog.d(TAG, "onKeyUp mHasMultiDisplay return");
            return 0;
        }
        if (this.mVivoWMPHook.mVivoPolicy.isAIKeyHandled()) {
            VLog.d(TAG, "onKeyUp isAIKeyHandled return");
            return 0;
        }
        if (this.mVivoAIKeyExtend.isAlarm()) {
            this.mVivoAIKeyExtend.stopAlarm();
            return 0;
        }
        if (this.isDownPress) {
            this.isDownPress = false;
        }
        switch (this.mState) {
            case 0:
                if (SupportDoubleClick) {
                    this.mCallback.onKeyUp2(event);
                } else {
                    this.mCallback.onkeyUp(event);
                }
            case 1:
            default:
                return 0;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:45:0x00f8 A[PHI: r1 r2 r5
      0x00f8: PHI (r1v7 java.lang.String) = (r1v19 java.lang.String), (r1v20 java.lang.String), (r1v21 java.lang.String), (r1v22 java.lang.String) binds: [B:39:0x00de, B:41:0x00e9, B:26:0x00ad, B:28:0x00b8] A[DONT_GENERATE, DONT_INLINE]
      0x00f8: PHI (r2v9 int) = (r2v6 int), (r2v6 int), (r2v12 int), (r2v12 int) binds: [B:39:0x00de, B:41:0x00e9, B:26:0x00ad, B:28:0x00b8] A[DONT_GENERATE, DONT_INLINE]
      0x00f8: PHI (r5v4 long) = (r5v9 long), (r5v19 long), (r5v12 long), (r5v20 long) binds: [B:39:0x00de, B:41:0x00e9, B:26:0x00ad, B:28:0x00b8] A[DONT_GENERATE, DONT_INLINE]] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void updateData() {
        /*
            Method dump skipped, instructions count: 308
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.policy.key.VivoAIKeyHandler.updateData():void");
    }

    public void sendToTarget(ComponentName componentName, Intent intent, Target target, final int type) {
        if (componentName == null || intent == null || target == null) {
            VLog.w(TAG, "null data : " + componentName + ", " + intent + ", " + target);
            return;
        }
        if (this.mIsFirstTime.get()) {
            this.mKeeps.add(new KeepRecord(componentName, intent, target, type));
            Intent guideIntent = new Intent(ACTION_KEY_GUIDE);
            guideIntent.addFlags(268435456);
            guideIntent.setPackage("com.vivo.aikeyguide");
            try {
                try {
                    this.mContext.startActivityAsUser(guideIntent, UserHandle.CURRENT);
                    VLog.d(TAG, "send to guideapp");
                    if (OverSea) {
                        return;
                    }
                    this.mIsFirstTime.set(false);
                    ContentResolver contentResolver = this.mContext.getContentResolver();
                    Settings.Secure.putIntForUser(contentResolver, "jovi_btn_first_guide", 0, -2);
                    return;
                } catch (Exception e) {
                    e.printStackTrace();
                    if (this.isSystemReady) {
                        this.mIsFirstTime.set(false);
                    }
                    if (!OverSea) {
                        this.mIsFirstTime.set(false);
                        ContentResolver contentResolver2 = this.mContext.getContentResolver();
                        Settings.Secure.putIntForUser(contentResolver2, "jovi_btn_first_guide", 0, -2);
                    }
                }
            } catch (Throwable th) {
                if (!OverSea) {
                    this.mIsFirstTime.set(false);
                    ContentResolver contentResolver3 = this.mContext.getContentResolver();
                    Settings.Secure.putIntForUser(contentResolver3, "jovi_btn_first_guide", 0, -2);
                }
                throw th;
            }
        }
        intent.setComponent(componentName);
        intent.setPackage(target.pkgName);
        intent.putExtra("keyTime", SystemClock.elapsedRealtime());
        VLog.v(TAG, "#sendToTarget " + componentName + " type = " + target.type + ", isSystemUID =" + target.isSharedSystemUID);
        try {
            switch (target.type) {
                case 1:
                    intent.addFlags(268435456);
                    this.mContext.startActivityAsUser(intent, UserHandle.CURRENT);
                    break;
                case 2:
                    if (!target.isSharedSystemUID && !QoSConstants.PKG_AGENT.equals(target.pkgName)) {
                        this.mContext.bindServiceAsUser(intent, new ServiceConnection() { // from class: com.android.server.policy.key.VivoAIKeyHandler.4
                            @Override // android.content.ServiceConnection
                            public void onServiceConnected(ComponentName componentName2, IBinder iBinder) {
                                try {
                                    try {
                                        try {
                                            Messenger messenger = new Messenger(iBinder);
                                            Message message = Message.obtain(VivoAIKeyHandler.this.mHandler);
                                            message.what = type;
                                            messenger.send(message);
                                            VivoAIKeyHandler.this.mContext.unbindService(this);
                                        } catch (RemoteException e2) {
                                            e2.printStackTrace();
                                            VivoAIKeyHandler.this.mContext.unbindService(this);
                                        }
                                    } catch (Exception e3) {
                                    }
                                } catch (Throwable th2) {
                                    try {
                                        VivoAIKeyHandler.this.mContext.unbindService(this);
                                    } catch (Exception e4) {
                                    }
                                    throw th2;
                                }
                            }

                            @Override // android.content.ServiceConnection
                            public void onServiceDisconnected(ComponentName componentName2) {
                            }
                        }, 1, UserHandle.CURRENT);
                        break;
                    } else {
                        this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
                        break;
                    }
                    break;
            }
        } catch (Exception e2) {
            e2.printStackTrace();
        }
    }

    static boolean isDebug() {
        return mDebug;
    }

    public static class Target {
        public static final int TYPE_ACTIVITY = 1;
        public static final int TYPE_SERVICE = 2;
        final String action;
        final String componentName;
        final boolean isSharedSystemUID;
        final Bundle metaData;
        final int order;
        final String pkgName;
        final int type;

        public Target(String pkg, String cmpName, int order, int type, Bundle meta, boolean shareSysteUID, String action) {
            this.pkgName = pkg;
            this.componentName = cmpName;
            this.order = order;
            this.type = type;
            this.metaData = meta;
            this.isSharedSystemUID = shareSysteUID;
            this.action = action;
        }

        public static int getType(ResolveInfo info) {
            if (info == null) {
                return -1;
            }
            if (info.serviceInfo != null) {
                return 2;
            }
            if (info.activityInfo == null) {
                return -1;
            }
            return 1;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:49:0x00fc  */
    /* JADX WARN: Removed duplicated region for block: B:62:0x0135 A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:90:0x018d A[ADDED_TO_REGION, REMOVE, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static void handleComponents(java.lang.String r24, java.util.List<com.android.server.policy.key.VivoAIKeyHandler.Target> r25, java.util.List<android.content.pm.ResolveInfo> r26, java.util.HashMap<java.lang.String, android.content.pm.ResolveInfo> r27, android.content.pm.PackageManager r28, java.lang.String r29, java.lang.String r30, java.lang.String r31) {
        /*
            Method dump skipped, instructions count: 479
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.policy.key.VivoAIKeyHandler.handleComponents(java.lang.String, java.util.List, java.util.List, java.util.HashMap, android.content.pm.PackageManager, java.lang.String, java.lang.String, java.lang.String):void");
    }

    public static String checkChooseData(String tag, List<Target> targets, String VALUES, String curChoose, String COMPONENT_SELECT, Context context) {
        String currentChoose = curChoose;
        int size = targets.size();
        if (size > 0 && currentChoose == null) {
            Target target = targets.get(size - 1);
            currentChoose = target.metaData.getString(VALUES);
            KeyguardManager keyguardManager = (KeyguardManager) context.getSystemService("keyguard");
            if (!keyguardManager.isKeyguardLocked()) {
                Settings.System.putStringForUser(context.getContentResolver(), COMPONENT_SELECT, currentChoose, -2);
            }
            VLog.d(tag, "set mCurrentChoose " + currentChoose);
        }
        return currentChoose;
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public void cancelPendingKeyAction() {
        if (this.mHandler.hasMessages(4)) {
            this.mHandler.removeMessages(4);
        }
    }

    private boolean hasMultiDisplay() {
        DisplayManager displayManager = (DisplayManager) this.mContext.getSystemService("display");
        Display secondDisplay = displayManager.getDisplay(4096);
        return secondDisplay != null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setLongPressTimeout() {
        if (this.mHandler.hasMessages(4)) {
            this.mHandler.removeMessages(4);
        }
        this.mHandler.sendEmptyMessageDelayed(4, 500L);
        if (this.mHandler.hasMessages(8)) {
            this.mHandler.removeMessages(8);
        }
        if (this.mLongHandler != null && "voice".equals(this.mLongHandler.getLongPressChoose())) {
            this.mHandler.sendEmptyMessageDelayed(8, 300L);
        }
    }

    public static boolean isVivoApp(PackageManager packageManager, ApplicationInfo appInfo) {
        return (packageManager == null || appInfo == null || (packageManager.checkSignatures(VivoPermissionUtils.OS_PKG, appInfo.packageName) != 0 && packageManager.checkSignatures("com.android.providers.contacts", appInfo.packageName) != 0 && packageManager.checkSignatures("com.android.providers.media", appInfo.packageName) != 0 && (appInfo.flags & 1) == 0 && (appInfo.flags & 128) == 0)) ? false : true;
    }

    public static boolean isWhiteList(String pkgName) {
        String str = SystemProperties.get("ro.aikey.whitelist");
        if (TextUtils.isEmpty(str)) {
            return false;
        }
        String[] pkgs = str.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        return Arrays.asList(pkgs).contains(pkgName);
    }

    private class KeepRecord {
        ComponentName componentName;
        Intent intent;
        Target target;
        int type;

        KeepRecord(ComponentName c, Intent i, Target ta, int t) {
            this.componentName = c;
            this.intent = i;
            this.target = ta;
            this.type = t;
        }
    }
}
