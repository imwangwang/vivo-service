package com.android.server.accessibility;

import android.R;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.os.FtBuild;
import android.os.Handler;
import android.os.ServiceManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.IAccessibilityManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import com.vivo.common.utils.VLog;
import java.util.HashSet;
import java.util.Set;

/* loaded from: classes.dex */
public class AccessibilityWaterMark {
    private static final String TAG = "AccessibilityWaterMark";
    private static final String TALKBACK_DESCRIPTOR_TEXT = "TalkBack";
    private static final String TALKBACK_SERVICE = "com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService";
    private Context mContext;
    private Handler mHandler;
    private WindowManager mWindowManager;
    private View mWaterMarkView = null;
    private boolean mIsKeyguardShowing = true;
    private String mEnabledAccessibilityService = null;
    private String mShortcutTargets = null;
    private boolean mEnabledonLockScreen = false;
    private boolean mIsShowWaterMark = true;
    private Runnable mUpdateWaterMarkRunnable = new Runnable() { // from class: com.android.server.accessibility.AccessibilityWaterMark.3
        @Override // java.lang.Runnable
        public void run() {
            boolean isTalkbackOn = AccessibilityWaterMark.this.isTalkbackOn();
            boolean isShortcutTalkbackOn = AccessibilityWaterMark.this.isShortcutTalkbackOn(AccessibilityWaterMark.this.mIsKeyguardShowing);
            boolean isTalkbackInCrashServices = AccessibilityWaterMark.this.isTalkbackInCrashServices();
            VLog.d(AccessibilityWaterMark.TAG, "isTalkbackOn:" + isTalkbackOn + " isShortcutTalkbackOn:" + isShortcutTalkbackOn + " mIsKeyguardShowing:" + AccessibilityWaterMark.this.mIsKeyguardShowing + " isTalkbackInCrashServices:" + isTalkbackInCrashServices + " mIsShowWaterMark:" + AccessibilityWaterMark.this.mIsShowWaterMark);
            if (isTalkbackOn && AccessibilityWaterMark.this.mIsShowWaterMark && !isTalkbackInCrashServices) {
                AccessibilityWaterMark.this.showWaterMark();
            } else {
                AccessibilityWaterMark.this.removeWaterMark();
            }
        }
    };

    public AccessibilityWaterMark(Context context, Handler handler) {
        this.mContext = context;
        this.mHandler = handler;
        this.mWindowManager = (WindowManager) this.mContext.getSystemService(WindowManager.class);
    }

    public void onUserSwitched() {
        VLog.d(TAG, "onUserSwitched");
        onSettingsChanged();
    }

    public void onKeyGuardChange(boolean isShowing) {
        VLog.d(TAG, "onKeyGuardChange isShowing:" + isShowing);
        this.mIsKeyguardShowing = isShowing;
        updateWaterMark();
    }

    public void screenTurnedOff(int displayId) {
        if (displayId != 0) {
            return;
        }
        VLog.d(TAG, "screenTurnedOff");
        this.mHandler.post(new Runnable() { // from class: com.android.server.accessibility.AccessibilityWaterMark.1
            @Override // java.lang.Runnable
            public void run() {
                AccessibilityWaterMark.this.removeWaterMark();
            }
        });
    }

    public void screenTurnedOn(int displayId) {
        if (displayId != 0) {
            return;
        }
        VLog.d(TAG, "screenTurnedOn");
        updateWaterMark();
    }

    public void onSystemReady() {
        ContentObserver co = new ContentObserver(this.mHandler) { // from class: com.android.server.accessibility.AccessibilityWaterMark.2
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                AccessibilityWaterMark.this.onSettingsChanged();
            }
        };
        ContentResolver contentResolver = this.mContext.getContentResolver();
        contentResolver.registerContentObserver(Settings.Secure.getUriFor("accessibility_shortcut_target_service"), false, co, -1);
        contentResolver.registerContentObserver(Settings.Secure.getUriFor("accessibility_shortcut_on_lock_screen"), false, co, -1);
        contentResolver.registerContentObserver(Settings.Secure.getUriFor("accessibility_shortcut_dialog_shown"), false, co, -1);
        contentResolver.registerContentObserver(Settings.Secure.getUriFor("enabled_accessibility_services"), false, co, -1);
        contentResolver.registerContentObserver(Settings.System.getUriFor("talkback_watermark"), false, co, -1);
        onSettingsChanged();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSettingsChanged() {
        ContentResolver cr = this.mContext.getContentResolver();
        this.mShortcutTargets = Settings.Secure.getStringForUser(cr, "accessibility_shortcut_target_service", -2);
        if (this.mShortcutTargets == null) {
            this.mShortcutTargets = this.mContext.getString(R.string.config_forceVoiceInteractionServicePackage);
        }
        int dialogAlreadyShown = Settings.Secure.getIntForUser(cr, "accessibility_shortcut_dialog_shown", 0, -2);
        this.mEnabledonLockScreen = Settings.Secure.getIntForUser(cr, "accessibility_shortcut_on_lock_screen", dialogAlreadyShown, -2) == 1;
        this.mEnabledAccessibilityService = Settings.Secure.getStringForUser(cr, "enabled_accessibility_services", -2);
        this.mIsShowWaterMark = Settings.System.getIntForUser(cr, "talkback_watermark", 1, -2) == 1;
        updateWaterMark();
    }

    private void updateWaterMark() {
        this.mHandler.post(this.mUpdateWaterMarkRunnable);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isShortcutTalkbackOn(boolean phoneLocked) {
        if (TextUtils.isEmpty(this.mShortcutTargets)) {
            return false;
        }
        if (!phoneLocked || this.mEnabledonLockScreen) {
            Set<ComponentName> cnSets = parseComponentFromString(this.mShortcutTargets);
            ComponentName talkbackCN = ComponentName.unflattenFromString(TALKBACK_SERVICE);
            return cnSets.contains(talkbackCN);
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isTalkbackOn() {
        Set<ComponentName> cnSets = parseComponentFromString(this.mEnabledAccessibilityService);
        ComponentName talkbackCN = ComponentName.unflattenFromString(TALKBACK_SERVICE);
        if (cnSets.contains(talkbackCN)) {
            return true;
        }
        return false;
    }

    private Set<ComponentName> parseComponentFromString(String services) {
        Set<ComponentName> sets = new HashSet<>();
        if (TextUtils.isEmpty(services)) {
            return sets;
        }
        TextUtils.SimpleStringSplitter colonSplitter = new TextUtils.SimpleStringSplitter(':');
        colonSplitter.setString(services);
        while (colonSplitter.hasNext()) {
            ComponentName cn = ComponentName.unflattenFromString(colonSplitter.next());
            if (cn != null) {
                sets.add(cn);
            }
        }
        return sets;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showWaterMark() {
        if (!FtBuild.isOverSeas()) {
            return;
        }
        if (this.mWaterMarkView != null) {
            updateWaterMarkText();
            VLog.d(TAG, "updateWaterMarkText");
            return;
        }
        VLog.d(TAG, "showWaterMark");
        this.mWaterMarkView = new WaterMarkView(this, this.mContext);
        TextView titleView = (TextView) this.mWaterMarkView.findViewById(51184104);
        String titleText = this.mContext.getString(51249208);
        titleView.setText(titleText);
        updateWaterMarkText();
        this.mWaterMarkView.setNightMode(0);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
        lp.type = 2015;
        lp.width = -2;
        lp.height = -2;
        lp.flags = 24;
        lp.setFitInsetsTypes(0);
        lp.layoutInDisplayCutoutMode = 1;
        lp.format = -3;
        lp.setTitle(TAG);
        lp.inputFeatures |= 1;
        lp.privateFlags |= 16;
        lp.gravity = 49;
        this.mWindowManager.addView(this.mWaterMarkView, lp);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeWaterMark() {
        if (this.mWaterMarkView == null) {
            return;
        }
        VLog.d(TAG, "removeWaterMark");
        this.mWindowManager.removeView(this.mWaterMarkView);
        this.mWaterMarkView = null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isTalkbackInCrashServices() {
        boolean inCrashServices = false;
        try {
            AccessibilityManagerService a11ms = IAccessibilityManager.Stub.asInterface(ServiceManager.getServiceOrThrow("accessibility"));
            inCrashServices = a11ms.isTalkbackInCrashServices(ComponentName.unflattenFromString(TALKBACK_SERVICE));
        } catch (Exception e) {
            VLog.e(TAG, "isTalkbackInCrashServices", e);
        }
        VLog.d(TAG, "is talkback in crash services:" + inCrashServices);
        return inCrashServices;
    }

    private class WaterMarkView extends FrameLayout {
        public WaterMarkView(AccessibilityWaterMark accessibilityWaterMark, Context context) {
            this(accessibilityWaterMark, context, null);
        }

        public WaterMarkView(AccessibilityWaterMark accessibilityWaterMark, Context context, AttributeSet attrs) {
            this(context, attrs, 0);
        }

        public WaterMarkView(Context context, AttributeSet attrs, int defStyle) {
            super(context, attrs, defStyle);
            LayoutInflater.from(this.mContext).inflate(50528272, this);
        }

        @Override // android.widget.FrameLayout, android.view.ViewGroup, android.view.View
        protected void onLayout(boolean changed, int left, int top, int right, int bottom) throws Resources.NotFoundException {
            int paddingtop;
            int paddingLeft;
            super.onLayout(changed, left, top, right, bottom);
            boolean isLandscape = getResources().getConfiguration().orientation == 2;
            if (isLandscape) {
                paddingtop = getResources().getDimensionPixelSize(51118471);
                paddingLeft = getResources().getDimensionPixelSize(51118469);
            } else {
                paddingtop = getResources().getDimensionPixelSize(51118470);
                paddingLeft = getResources().getDimensionPixelSize(51118468);
            }
            setPadding(paddingLeft, paddingtop, paddingLeft, 0);
        }
    }

    private void updateWaterMarkText() {
        if (this.mContext == null && this.mWaterMarkView == null) {
            return;
        }
        boolean isShortcutTalkbackOn = isShortcutTalkbackOn(this.mIsKeyguardShowing);
        TextView textView = (TextView) this.mWaterMarkView.findViewById(51184103);
        String showText = this.mContext.getString(51249201);
        textView.setText(showText);
        if (isShortcutTalkbackOn) {
            String shotcutText = this.mContext.getString(51249202);
            textView.setText(shotcutText);
        }
    }
}
