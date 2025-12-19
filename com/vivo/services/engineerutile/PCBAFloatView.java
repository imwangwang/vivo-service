package com.vivo.services.engineerutile;

import android.app.ActivityManager;
import android.app.ActivityManagerNative;
import android.app.IProcessObserver;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Message;
import android.os.SystemProperties;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.WindowManager;
import android.widget.TextView;
import com.android.server.SystemService;
import com.android.server.am.firewall.VivoFirewall;
import com.vivo.server.pem.usage.URMessenger;
import com.vivo.services.mediametrics.audio.subsystemcrash.VivoSubsystemCrashAnchor;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.util.List;

/* loaded from: classes.dex */
public class PCBAFloatView extends SystemService {
    private static final int MSG_HILE = 0;
    private static final int MSG_SHOW = 1;
    private static final String TAG = "PCBAFloatView";
    private Context mContext;
    private Handler mHandler;
    private PcbaProcessObserver mProcessObserver;
    private boolean mShow;
    private TextView mTextView;
    private WindowManager mWindowManager;
    private WindowManager.LayoutParams wmParams;

    public PCBAFloatView(Context context) {
        super(context);
        this.mContext = null;
        this.mTextView = null;
        this.wmParams = null;
        this.mWindowManager = null;
        this.mShow = false;
        this.mProcessObserver = null;
        this.mHandler = null;
        Log.d(TAG, TAG);
        this.mContext = context;
    }

    public void onStart() {
        Log.d(TAG, "onStart");
    }

    public void onBootPhase(int phase) {
        if (phase == 550) {
            Log.d(TAG, "onBootPhase: createFloatView");
            createFloatView();
            registerLocaleChange();
            try {
                this.mHandler = new ViewHandler();
                this.mProcessObserver = new PcbaProcessObserver(this.mHandler);
                ActivityManagerNative.getDefault().registerProcessObserver(this.mProcessObserver);
            } catch (Exception e) {
                Log.e(TAG, "registerPcbaProcessObserver failed", e);
            }
        }
    }

    private void createFloatView() {
        this.mTextView = new TextView(this.mContext);
        this.mWindowManager = (WindowManager) this.mContext.getSystemService("window");
        DisplayMetrics metric = new DisplayMetrics();
        this.mWindowManager.getDefaultDisplay().getRealMetrics(metric);
        this.wmParams = new WindowManager.LayoutParams(-2, -2, VivoSubsystemCrashAnchor.VIVO_AUDIO_MM_EVENTTYPE, 40, -2);
        this.wmParams.gravity = 51;
        this.wmParams.x = metric.widthPixels;
        this.wmParams.y = getStatusBarHeight();
        String mLock = SystemProperties.get("ro.pcba.control", "1");
        if ("0".equals(mLock)) {
            this.mTextView.setText(51250317);
        }
        this.mTextView.setTextColor(URMessenger.MSG_MAIN_MASK);
        this.mTextView.setTypeface(Typeface.defaultFromStyle(1));
        this.mWindowManager.addView(this.mTextView, this.wmParams);
        this.mShow = true;
    }

    private int getStatusBarHeight() {
        int resourceId = this.mContext.getResources().getIdentifier("status_bar_height", "dimen", VivoPermissionUtils.OS_PKG);
        if (resourceId <= 0) {
            return 50;
        }
        int statusBarHeight = this.mContext.getResources().getDimensionPixelSize(resourceId) / 2;
        return statusBarHeight;
    }

    private void registerLocaleChange() {
        IntentFilter filter = new IntentFilter("android.intent.action.LOCALE_CHANGED");
        this.mContext.registerReceiver(new LocaleChangeReceiver(), filter, 2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isHomeByUid(Context context, int uid, boolean foregroundActivities) throws SecurityException {
        String pkgName;
        List<ResolveInfo> resolveInfo;
        try {
            if (foregroundActivities) {
                pkgName = context.getPackageManager().getNameForUid(uid);
            } else {
                ActivityManager activityManager = (ActivityManager) context.getSystemService(VivoFirewall.TYPE_ACTIVITY);
                List<ActivityManager.RunningTaskInfo> rti = activityManager.getRunningTasks(1);
                if (rti != null && rti.size() >= 1) {
                    pkgName = rti.get(0).topActivity.getPackageName();
                }
                Log.i(TAG, "getRunningTasks fail!");
                return false;
            }
            PackageManager packageManager = context.getPackageManager();
            Intent intent = new Intent("android.intent.action.MAIN");
            intent.addCategory("android.intent.category.HOME");
            resolveInfo = packageManager.queryIntentActivities(intent, 65536);
        } catch (Exception ex) {
            Log.e(TAG, "isHomeByUid fail:", ex);
        }
        if (resolveInfo != null && resolveInfo.size() >= 1) {
            for (ResolveInfo ri : resolveInfo) {
                if (ri.activityInfo.packageName.equals(pkgName)) {
                    return true;
                }
            }
            return false;
        }
        Log.e(TAG, "queryIntentActivities is invalid");
        return false;
    }

    private class PcbaProcessObserver extends IProcessObserver.Stub {
        private final Handler mHandler;

        public PcbaProcessObserver(Handler handler) {
            this.mHandler = handler;
        }

        public void onForegroundActivitiesChanged(int pid, int uid, boolean hasForegroundActivities) {
            try {
                boolean home = PCBAFloatView.this.isHomeByUid(PCBAFloatView.this.mContext, uid, hasForegroundActivities);
                this.mHandler.obtainMessage(home ? 1 : 0).sendToTarget();
            } catch (Exception ex) {
                Log.e(PCBAFloatView.TAG, "onForegroundActivitiesChanged fail", ex);
            }
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes) {
        }

        public void onProcessStarted(int pid, int processUid, int packageUid, String packageName, String processName) {
        }

        public void onProcessDied(int pid, int uid) {
        }
    }

    private class LocaleChangeReceiver extends BroadcastReceiver {
        private LocaleChangeReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null || PCBAFloatView.this.mTextView == null || !intent.getAction().equals("android.intent.action.LOCALE_CHANGED")) {
                return;
            }
            String mLock = SystemProperties.get("ro.pcba.control", "1");
            if ("0".equals(mLock)) {
                PCBAFloatView.this.mTextView.setText(51250317);
            }
        }
    }

    private class ViewHandler extends Handler {
        private ViewHandler() {
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            if (msg.what == 0) {
                if (PCBAFloatView.this.mShow) {
                    PCBAFloatView.this.mShow = false;
                    PCBAFloatView.this.mWindowManager.removeView(PCBAFloatView.this.mTextView);
                    return;
                }
                return;
            }
            if (msg.what == 1 && !PCBAFloatView.this.mShow) {
                PCBAFloatView.this.mShow = true;
                PCBAFloatView.this.mWindowManager.addView(PCBAFloatView.this.mTextView, PCBAFloatView.this.wmParams);
            }
        }
    }
}
