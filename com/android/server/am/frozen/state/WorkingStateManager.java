package com.android.server.am.frozen.state;

import android.content.ContentValues;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.SparseArray;
import com.android.server.IVivoWorkingState;
import com.android.server.am.frozen.policy.FrozenQuicker;
import com.android.server.location.vcode.TaskRGC;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import vivo.app.epm.ExceptionPolicyManager;

/* loaded from: classes.dex */
public class WorkingStateManager implements IVivoWorkingState {
    public static final String AUDIO_NAME = "audio";
    public static final String BG_GAME_NAME = "gb game";
    public static final String DOWNLOAD_NAME = "download";
    public static final String FLOAT_WINDOW_NAME = "floatwindow";
    private static final int FROZEN_STATE_MASK_BY_UID = -2146434781;
    private static final String KEY_MODEL = "model";
    private static final String KEY_PID = "pid";
    private static final String KEY_PKG = "pkg";
    private static final String KEY_STATE = "state";
    private static final String KEY_UID = "uid";
    public static final String NAVIGATION_NAME = "navigation";
    public static final int NONE = 0;
    public static final String NONE_NAME = "none";
    public static final String RECORD_NAME = "record";
    private static final int UNKNOWN = -1;
    private static final int WHAT_BUFFERING_DELAY_OFF = 7;
    private static final int WHAT_BUNDLE = 4;
    private static final int WHAT_PID = 2;
    private static final int WHAT_PKG = 3;
    private static final int WHAT_PLAYING_SILENTLY = 6;
    private static final int WHAT_UID = 1;
    private static final int WHAT_VPN_DELAY_OFF = 5;
    private final String TAG;
    private AssistantObserver mAssistantObserver;
    private Context mContext;
    private final BgHandler mHandler;
    private final ArrayList<StateChangeListener> mListeners;
    private final SparseArray<List<String>> mUidPkgCache;
    public static final SparseArray<String> STATES_NAMES = new SparseArray<>();
    private static final boolean IS_OVERSEA = FtBuild.isOverSeas();

    static {
        STATES_NAMES.put(1, "record");
        STATES_NAMES.put(2, "audio");
        STATES_NAMES.put(8, "download");
        STATES_NAMES.put(4, FLOAT_WINDOW_NAME);
        STATES_NAMES.put(32, "navigation");
        STATES_NAMES.put(16384, BG_GAME_NAME);
    }

    private WorkingStateManager() {
        this.mAssistantObserver = null;
        this.mUidPkgCache = new SparseArray<>(128);
        this.mListeners = new ArrayList<>();
        this.TAG = FrozenQuicker.TAG;
        this.mContext = null;
        HandlerThread ht = new HandlerThread("WorkingStateManager");
        ht.start();
        this.mHandler = new BgHandler(ht.getLooper());
    }

    public static WorkingStateManager getInstance() {
        return Holder.INSTANCE;
    }

    public void uidRunning(int uid, String pkgName) {
        if (UserHandle.isApp(uid) && !TextUtils.isEmpty(pkgName)) {
            synchronized (this.mUidPkgCache) {
                List<String> pkgs = this.mUidPkgCache.get(uid, new ArrayList(4));
                pkgs.add(pkgName);
                this.mUidPkgCache.put(uid, pkgs);
            }
            updateWorkingStateFor(uid, pkgName);
        }
    }

    private void updateWorkingStateFor(int uid, String pkgName) {
        boolean isAccessibilityServicePkg;
        if (this.mAssistantObserver != null) {
            synchronized (this.mAssistantObserver.mLock) {
                isAccessibilityServicePkg = this.mAssistantObserver.mEnabledAccessibilityService != null && this.mAssistantObserver.mEnabledAccessibilityService.contains(pkgName);
            }
            if (isAccessibilityServicePkg) {
                setState(1073741824, 1, uid, pkgName);
            }
        }
    }

    public void uidStopped(int uid, String pkgName) {
        synchronized (this.mUidPkgCache) {
            List<String> pkgs = this.mUidPkgCache.get(uid);
            if (pkgs != null) {
                pkgs.remove(pkgName);
            }
            if (pkgs == null || pkgs.isEmpty()) {
                this.mUidPkgCache.remove(uid);
            }
        }
    }

    public void init(Context context) {
        this.mContext = context;
    }

    public void registerListener(StateChangeListener l) {
        synchronized (this.mListeners) {
            if (l != null) {
                if (!this.mListeners.contains(l)) {
                    this.mListeners.add(l);
                }
            }
        }
    }

    public void unregisterListener(StateChangeListener l) {
        synchronized (this.mListeners) {
            this.mListeners.remove(l);
        }
    }

    public void setState(int model, int state, int uid) {
        if ((FROZEN_STATE_MASK_BY_UID & model) != 0 || (IS_OVERSEA && (788529152 & model) != 0)) {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(1, model, state, Integer.valueOf(uid)));
        }
    }

    public void setState(int model, int state, int uid, int pid) {
        if ((FROZEN_STATE_MASK & model) != 0) {
            Message msg = this.mHandler.obtainMessage(2);
            Bundle b = new Bundle();
            b.putInt(KEY_MODEL, model);
            b.putInt(KEY_STATE, state);
            b.putInt("uid", uid);
            b.putInt("pid", pid);
            msg.setData(b);
            this.mHandler.sendMessage(msg);
        }
    }

    public void setState(int model, int state, int uid, String pkgName) {
        if ((FROZEN_STATE_MASK & model) != 0) {
            Message msg = this.mHandler.obtainMessage(3);
            Bundle b = new Bundle();
            b.putInt(KEY_MODEL, model);
            b.putInt(KEY_STATE, state);
            b.putInt("uid", uid);
            b.putString("pkg", pkgName);
            msg.setData(b);
            this.mHandler.sendMessageDelayed(msg, (262144 & model) != 0 ? 500L : 0L);
        }
    }

    public void setState(int model, Bundle b) {
        Message msg = this.mHandler.obtainMessage(4);
        b.putInt(KEY_MODEL, model);
        msg.setData(b);
        this.mHandler.sendMessage(msg);
    }

    private String getPackageName(int uid, int pid) {
        return null;
    }

    public void onSpecialServiceStateChanged(String str, String str2, int i, boolean z) {
        if ("android.net.VpnService".equals(str2)) {
            if (z) {
                setVPNState(str, i, true, true);
            }
        } else if ("android.intent.action.TTS_SERVICE".equals(str2)) {
            setState(268435456, z ? 1 : 0, i, str);
        }
    }

    public void setVPNState(String str, int i, boolean z, boolean z2) {
        this.mHandler.removeEqualMessages(5, str);
        if (z2 && z && !SystemState.getInstance().isVpnPackage(str)) {
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(5, i, 0, str), VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
        }
        setState(8388608, z ? 1 : 0, i, str);
    }

    public void setAudioBufferingState(String str, int i, boolean z) {
        this.mHandler.removeEqualMessages(7, str);
        if (z) {
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(7, i, 0, str), TaskRGC.FLESH_TIME_THREDSHOLD);
        }
        setState(4096, z ? 1 : 0, i, str);
    }

    public void systemReady() {
        this.mAssistantObserver = new AssistantObserver(this.mHandler, this.mContext);
    }

    public String findPackageByUid(int uid) {
        synchronized (this.mUidPkgCache) {
            List<String> pkgs = this.mUidPkgCache.get(uid, new ArrayList(0));
            if (pkgs.isEmpty()) {
                return null;
            }
            return (String) pkgs.getFirst();
        }
    }

    public void onPlayingSilentlyStateChanged(int i, boolean z) {
        this.mHandler.obtainMessage(6, i, z ? 1 : 0).sendToTarget();
    }

    private class AssistantObserver extends ContentObserver {
        private final Context mContext;
        private List<String> mEnabledAccessibilityService;
        private final Object mLock;

        public AssistantObserver(Handler handler, Context context) {
            super(handler);
            this.mEnabledAccessibilityService = null;
            this.mLock = new Object();
            this.mContext = context;
            synchronized (this.mLock) {
                loadLastData();
            }
            registerSelf();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            synchronized (this.mLock) {
                loadLastData();
            }
        }

        private void loadLastData() {
            String enabledServices = Settings.Secure.getString(this.mContext.getContentResolver(), "enabled_accessibility_services");
            String[] components = enabledServices != null ? enabledServices.split(VivoWmsFoldUiUtil.COLON_SEPARATOR) : new String[0];
            if (this.mEnabledAccessibilityService == null) {
                this.mEnabledAccessibilityService = new ArrayList(components.length);
            }
            List<String> enabledServicesLastTime = new ArrayList<>(this.mEnabledAccessibilityService);
            this.mEnabledAccessibilityService.clear();
            for (String component : components) {
                String pkg = component.split("/")[0];
                if (!TextUtils.isEmpty(pkg)) {
                    this.mEnabledAccessibilityService.add(pkg);
                    enabledServicesLastTime.remove(pkg);
                }
            }
            if (!enabledServicesLastTime.isEmpty()) {
                applyAccessibilityState(enabledServicesLastTime, 0);
            }
            if (!this.mEnabledAccessibilityService.isEmpty()) {
                applyAccessibilityState(this.mEnabledAccessibilityService, 1);
            }
        }

        private void applyAccessibilityState(List<String> enabledServicesLastTime, int state) {
            for (String pkg : enabledServicesLastTime) {
                synchronized (WorkingStateManager.this.mUidPkgCache) {
                    int size = WorkingStateManager.this.mUidPkgCache.size();
                    int i = 0;
                    while (true) {
                        if (i >= size) {
                            break;
                        }
                        int uid = WorkingStateManager.this.mUidPkgCache.keyAt(i);
                        List<String> pkgs = (List) WorkingStateManager.this.mUidPkgCache.get(uid);
                        if (!pkgs.contains(pkg)) {
                            i++;
                        } else {
                            WorkingStateManager.this.setState(1073741824, state, uid, pkg);
                            break;
                        }
                    }
                }
            }
        }

        private void registerSelf() {
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("enabled_accessibility_services"), false, this);
        }
    }

    public interface StateChangeListener {
        void onStateChanged(int i, int i2, int i3);

        void onStateChanged(int i, int i2, int i3, int i4);

        void onStateChanged(int i, int i2, int i3, String str);

        default void onPlayingSilentlyStateChanged(int uid, boolean playingSilently) {
        }
    }

    private static class Holder {
        private static final WorkingStateManager INSTANCE = new WorkingStateManager();

        private Holder() {
        }
    }

    private class BgHandler extends Handler {
        public BgHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    int model = msg.arg1;
                    int state = msg.arg2;
                    int uid = ((Integer) msg.obj).intValue();
                    notifyStateChanged(model, state, uid);
                    return;
                case 2:
                    Bundle b = msg.getData();
                    notifyStateChanged(b.getInt(WorkingStateManager.KEY_MODEL), b.getInt(WorkingStateManager.KEY_STATE), b.getInt("uid"), b.getInt("pid"));
                    return;
                case 3:
                    Bundle b2 = msg.getData();
                    notifyStateChanged(b2.getInt(WorkingStateManager.KEY_MODEL), b2.getInt(WorkingStateManager.KEY_STATE), b2.getInt("uid"), b2.getString("pkg"));
                    return;
                case 4:
                    Bundle b3 = msg.getData();
                    notifyStateChanged(b3.getInt(WorkingStateManager.KEY_MODEL), b3.getInt(WorkingStateManager.KEY_STATE), -1, b3.getInt("pid"));
                    return;
                case 5:
                    int uid2 = IVivoWorkingState.FROZEN_STATE_MASK;
                    if ((uid2 & 8388608) != 0 && !SystemState.getInstance().isVpnPackage((String) msg.obj)) {
                        notifyStateChanged(8388608, 0, msg.arg1, (String) msg.obj);
                        return;
                    }
                    return;
                case 6:
                    int uid3 = msg.arg1;
                    boolean playingSilently = msg.arg2 == 1;
                    synchronized (WorkingStateManager.this.mListeners) {
                        Iterator it = WorkingStateManager.this.mListeners.iterator();
                        while (it.hasNext()) {
                            StateChangeListener listener = (StateChangeListener) it.next();
                            listener.onPlayingSilentlyStateChanged(uid3, playingSilently);
                        }
                    }
                    return;
                case 7:
                    if ((IVivoWorkingState.FROZEN_STATE_MASK & 4096) != 0) {
                        notifyStateChanged(4096, 0, msg.arg1, (String) msg.obj);
                        return;
                    }
                    return;
                default:
                    return;
            }
        }

        private void notifyStateChanged(int model, int state, int uid) {
            synchronized (WorkingStateManager.this.mListeners) {
                Iterator it = WorkingStateManager.this.mListeners.iterator();
                while (it.hasNext()) {
                    StateChangeListener listener = (StateChangeListener) it.next();
                    listener.onStateChanged(model, state, uid);
                }
            }
        }

        private void notifyStateChanged(int model, int state, int uid, int pid) {
            synchronized (WorkingStateManager.this.mListeners) {
                Iterator it = WorkingStateManager.this.mListeners.iterator();
                while (it.hasNext()) {
                    StateChangeListener listener = (StateChangeListener) it.next();
                    listener.onStateChanged(model, state, uid, pid);
                }
            }
        }

        private void notifyStateChanged(int model, int state, int uid, String pkgName) {
            synchronized (WorkingStateManager.this.mListeners) {
                Iterator it = WorkingStateManager.this.mListeners.iterator();
                while (it.hasNext()) {
                    StateChangeListener listener = (StateChangeListener) it.next();
                    listener.onStateChanged(model, state, uid, pkgName);
                }
            }
        }
    }

    private boolean isPerceptible(int uid) {
        return FrozenQuicker.getInstance().isPerceptible(uid);
    }

    public void setCheckMuteAudioBigData(String packageName) {
        ContentValues cv = new ContentValues();
        cv.put("expsrc", packageName);
        cv.put(VivoMediaMetricsHWContent.EPM_EventData.SUBTYPE, "20_20");
        cv.put("level", "3");
        cv.put("trouble", "1");
        ExceptionPolicyManager.getInstance().recordEvent(20, System.currentTimeMillis(), cv);
    }
}
