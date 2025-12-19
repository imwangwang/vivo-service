package com.vivo.services.game.touch;

import android.content.Context;
import android.os.Binder;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.ArraySet;
import android.util.SparseArray;
import com.vivo.services.game.GameManagerService;
import com.vivo.services.proxcali.GameSdkInfoListener;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.PrintWriter;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class TouchOptimizer {
    private static final String ENABLE_GAME_TOUCH_OPT = "sys.game.touch.opt.enable";
    private static final float[] NO_REGION;
    private static final int ONE_REGION_LENGTH = 4;
    private static final String REGION_FORMAT = "%f,%f,%f,%f";
    public static final boolean SUPPORT_TOUCH_OPT = TouchOptPackageConfig.supportTouchOpt();
    private static final String TAG = "TouchOptimizer";
    private final Context mContext;
    private final H mH;
    private final GameManagerService mService;
    private final ArraySet<String> mTouchOptWhitelistApp = new ArraySet<>();
    private final SparseArray<ProcessRegionRecord> mRecords = new SparseArray<>();
    private final HashMap<String, String> mCurActiveRegions = new HashMap<>();
    private final HashMap<String, String> mNoActiveRegions = new HashMap<>();
    private final Runnable mUpdateRegionsRunnable = new Runnable() { // from class: com.vivo.services.game.touch.TouchOptimizer$$ExternalSyntheticLambda0
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.lambda$new$0();
        }
    };

    static {
        enableOrDisableGameTouchOpt(SUPPORT_TOUCH_OPT);
        NO_REGION = new float[4];
    }

    public TouchOptimizer(GameManagerService service, Context context, Looper looper) {
        this.mService = service;
        this.mContext = context;
        this.mH = new H(looper);
    }

    public void systemReady() {
        if (SUPPORT_TOUCH_OPT) {
            initialize();
            updateRegionsAsync();
        }
    }

    private void initialize() {
        HashMap<String, String> packagesToSettingsNames = TouchOptPackageConfig.getPackagesToSettingsNames();
        for (Map.Entry<String, String> entry : packagesToSettingsNames.entrySet()) {
            if (entry != null) {
                String pkg = entry.getKey();
                String settingsName = entry.getValue();
                if (!TextUtils.isEmpty(pkg) && !TextUtils.isEmpty(settingsName) && TouchOptPackageConfig.supportTouchOptForCurrentModel(pkg)) {
                    String noRegions = getNoRegionsForPackage(pkg);
                    if (TextUtils.isEmpty(noRegions)) {
                        continue;
                    } else {
                        synchronized (this.mCurActiveRegions) {
                            this.mCurActiveRegions.put(settingsName, noRegions);
                            this.mNoActiveRegions.put(settingsName, noRegions);
                        }
                    }
                }
            }
        }
    }

    private String getNoRegionsForPackage(String pkg) {
        if (PivotConstant.PKG_KING_HONOR.equals(pkg)) {
            return getFormattedRegion(NO_REGION);
        }
        if (GameSdkInfoListener.GAME_PUBG_PKG.equals(pkg)) {
            return String.format(Locale.US, "%d,%s;%d,%s;%d,%s", 0, getFormattedRegion(NO_REGION), 1, getFormattedRegion(NO_REGION), 2, getFormattedRegion(NO_REGION));
        }
        return null;
    }

    private String getActiveRegionsForPackage(ProcessRegionRecord r, String pkg) {
        String activeRegions = "";
        if (PivotConstant.PKG_KING_HONOR.equals(pkg)) {
            float[] region = r.getRegion(0);
            if (region == null || region.length != 4) {
                return "";
            }
            String activeRegions2 = getFormattedRegion(region);
            return activeRegions2;
        }
        if (!GameSdkInfoListener.GAME_PUBG_PKG.equals(pkg)) {
            return "";
        }
        SparseArray<float[]> regions = r.getRegions();
        for (int index = 0; index < regions.size(); index++) {
            if (index > 0) {
                activeRegions = activeRegions + ";";
            }
            activeRegions = activeRegions + String.format("%d,%s", Integer.valueOf(regions.keyAt(index)), getFormattedRegion(regions.valueAt(index)));
        }
        return activeRegions;
    }

    private static void enableOrDisableGameTouchOpt(boolean enable) {
        try {
            SystemProperties.set(ENABLE_GAME_TOUCH_OPT, enable ? "1" : "0");
        } catch (Exception e) {
        }
    }

    public void updateTouchOptWhitelistApp(Collection<String> c) {
        synchronized (this.mTouchOptWhitelistApp) {
            this.mTouchOptWhitelistApp.clear();
            if (c != null) {
                this.mTouchOptWhitelistApp.addAll(c);
            }
        }
    }

    public boolean isTouchOptWhitelistApp(String pkgName) {
        boolean zContains;
        if (TextUtils.isEmpty(pkgName)) {
            return false;
        }
        synchronized (this.mTouchOptWhitelistApp) {
            zContains = this.mTouchOptWhitelistApp.contains(pkgName);
        }
        return zContains;
    }

    public void reportRegions(int[] ids, float[] regions) {
        int pid;
        ProcessInfo proc;
        if (checkRegions(ids, regions) && (proc = AppManager.getInstance().getProcessInfo((pid = Binder.getCallingPid()))) != null) {
            synchronized (this.mRecords) {
                ProcessRegionRecord r = this.mRecords.get(pid);
                if (r == null) {
                    r = new ProcessRegionRecord(proc);
                    this.mRecords.put(pid, r);
                }
                for (int i = 0; i < ids.length; i++) {
                    float[] oneRegion = new float[4];
                    for (int j = 0; j < oneRegion.length; j++) {
                        oneRegion[j] = regions[(i * 4) + j];
                    }
                    int j2 = ids[i];
                    r.updateRegion(j2, oneRegion);
                    VSlog.i(TAG, String.format("updateRegion[%s, %d] id=%d, region=%s", proc.mProcName, Integer.valueOf(proc.mUid), Integer.valueOf(ids[i]), getFormattedRegion(oneRegion)));
                }
            }
            updateRegionsAsync();
        }
    }

    private boolean checkRegions(int[] ids, float[] regions) {
        return ids != null && ids.length > 0 && regions != null && regions.length > 0 && regions.length == ids.length * 4;
    }

    public void onMultiWindowStateChanged() {
        if (SUPPORT_TOUCH_OPT) {
            updateRegionsAsync();
        }
    }

    public void onFreeformStateChanged() {
        if (SUPPORT_TOUCH_OPT) {
            updateRegionsAsync();
        }
    }

    public void onOverlayUiStateChanged() {
        if (SUPPORT_TOUCH_OPT) {
            updateRegionsAsync();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateRegionsAsync() {
        this.mH.removeCallbacks(this.mUpdateRegionsRunnable);
        this.mH.postDelayed(this.mUpdateRegionsRunnable, 200L);
    }

    public void onProcessDied(final int pid, int uid, String packageName, String processName) {
        if (SUPPORT_TOUCH_OPT) {
            this.mH.post(new Runnable() { // from class: com.vivo.services.game.touch.TouchOptimizer$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onProcessDied$1(pid);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: removeRecord, reason: merged with bridge method [inline-methods] */
    public void lambda$onProcessDied$1(int pid) {
        synchronized (this.mRecords) {
            ProcessRegionRecord r = (ProcessRegionRecord) this.mRecords.removeReturnOld(pid);
            if (r != null) {
                r.mProc.removeStateChangedListener(r);
                updateRegionsAsync();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code restructure failed: missing block: B:23:0x0056, code lost:
    
        r4 = com.vivo.services.game.touch.TouchOptPackageConfig.getSettingsNameForPackage(r3);
        r5 = getActiveRegionsForPackage(r2, r3);
     */
    /* JADX WARN: Code restructure failed: missing block: B:24:0x0062, code lost:
    
        if (android.text.TextUtils.isEmpty(r4) != false) goto L36;
     */
    /* JADX WARN: Code restructure failed: missing block: B:26:0x0068, code lost:
    
        if (android.text.TextUtils.isEmpty(r5) != false) goto L36;
     */
    /* JADX WARN: Code restructure failed: missing block: B:27:0x006a, code lost:
    
        r6 = r10.mCurActiveRegions;
     */
    /* JADX WARN: Code restructure failed: missing block: B:28:0x006c, code lost:
    
        monitor-enter(r6);
     */
    /* JADX WARN: Code restructure failed: missing block: B:29:0x006d, code lost:
    
        r10.mCurActiveRegions.put(r4, r5);
     */
    /* JADX WARN: Code restructure failed: missing block: B:30:0x0072, code lost:
    
        monitor-exit(r6);
     */
    /* renamed from: updateRegions, reason: merged with bridge method [inline-methods] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void lambda$new$0() {
        /*
            Method dump skipped, instructions count: 252
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.game.touch.TouchOptimizer.lambda$new$0():void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String getFormattedRegion(float[] region) {
        return String.format(Locale.US, REGION_FORMAT, Float.valueOf(region[0]), Float.valueOf(region[1]), Float.valueOf(region[2]), Float.valueOf(region[3]));
    }

    public void dump(PrintWriter pw, String[] args) {
        pw.println("TOUCH OPTIMIZER (dumpsys game_manager touch)");
        pw.println();
        pw.println("SUPPORT_TOUCH_OPT=" + SUPPORT_TOUCH_OPT);
        pw.println();
        pw.println("mInMultiWindow=" + this.mService.mInMultiWindow);
        pw.println("mInFreeform=" + this.mService.mInFreeform);
        pw.println("mHasOverlayUi=" + this.mService.mHasOverlayUi);
        pw.println();
        pw.println("Current Active Regions:");
        pw.println();
        synchronized (this.mCurActiveRegions) {
            if (this.mCurActiveRegions.size() > 0) {
                for (String settingsName : this.mCurActiveRegions.keySet()) {
                    pw.println(settingsName + "=" + this.mCurActiveRegions.get(settingsName));
                }
            } else {
                pw.println("Nothing.");
            }
        }
        pw.println();
        pw.println("Touch Opt Whitelist App:");
        pw.println();
        synchronized (this.mTouchOptWhitelistApp) {
            if (this.mTouchOptWhitelistApp.size() > 0) {
                Iterator<String> it = this.mTouchOptWhitelistApp.iterator();
                while (it.hasNext()) {
                    String pkgName = it.next();
                    pw.println("[" + pkgName + "]");
                }
            } else {
                pw.println("Nothing.");
            }
        }
        pw.println();
        pw.println("Process Region Records:");
        pw.println();
        synchronized (this.mRecords) {
            if (this.mRecords.size() > 0) {
                for (int index = 0; index < this.mRecords.size(); index++) {
                    pw.println(String.format("(%d) %s", Integer.valueOf(index + 1), this.mRecords.valueAt(index)));
                }
            } else {
                pw.println("Nothing.");
            }
        }
        pw.println();
    }

    private final class ProcessRegionRecord implements ProcessInfo.StateChangeListener {
        private static final int ACTIVE_MASKS = 9;
        private final ProcessInfo mProc;
        private final SparseArray<float[]> mRegions;

        private ProcessRegionRecord(ProcessInfo proc) {
            this.mProc = proc;
            this.mProc.addStateChangedListener(this);
            this.mRegions = new SparseArray<>();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void updateRegion(int id, float[] region) {
            if (checkRegion(region)) {
                this.mRegions.put(id, region);
            }
        }

        private boolean checkRegion(float[] region) {
            if (region == null || region.length != 4) {
                return false;
            }
            for (int i = 0; i < region.length; i++) {
                if (region[i] < -1.0f || region[i] > 1.0f) {
                    return false;
                }
            }
            if (region[0] > region[2] || region[1] > region[3]) {
                return false;
            }
            return true;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public float[] getRegion(int id) {
            return this.mRegions.get(id);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public SparseArray<float[]> getRegions() {
            return this.mRegions;
        }

        public String toString() {
            return "ProcessRegionRecord{procName='" + this.mProc.mProcName + "', uid=" + this.mProc.mUid + ", pid=" + this.mProc.mPid + ", hasFgActivity=" + this.mProc.isFgActivity() + ", isVisible=" + this.mProc.isVisible() + ", mRegions=" + regionsToString() + '}';
        }

        private String regionsToString() {
            if (this.mRegions.size() <= 0) {
                return "{}";
            }
            StringBuilder sb = new StringBuilder(64);
            sb.append('{');
            for (int i = 0; i < this.mRegions.size(); i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                int id = this.mRegions.keyAt(i);
                float[] region = this.mRegions.valueAt(i);
                sb.append(id);
                sb.append('=');
                sb.append('[');
                sb.append(TouchOptimizer.getFormattedRegion(region));
                sb.append(']');
            }
            sb.append('}');
            return sb.toString();
        }

        @Override // com.vivo.services.rms.ProcessInfo.StateChangeListener
        public void onStateChanged(int state, boolean hasState, ProcessInfo proc) {
            if ((state & 9) != 0) {
                TouchOptimizer.this.updateRegionsAsync();
            }
        }
    }

    private final class H extends Handler {
        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int i = msg.what;
        }
    }
}
