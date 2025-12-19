package com.android.server.wm;

import android.hardware.display.DisplayManagerInternal;
import android.hardware.graphics.common.V1_0.BufferUsage;
import android.media.AudioSystem;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import android.util.SparseArray;
import android.view.WindowManager;
import android.view.animation.Animation;
import com.android.server.LocalServices;
import com.android.server.display.DisplayDevice;
import com.android.server.display.DisplayDeviceInfo;
import com.android.server.display.VirtualDisplayAdapter;
import com.android.server.display.WifiDisplayAdapter;
import com.vivo.services.rms.sdk.RmsSceneType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vivo.app.vivocast.VivoCastManager;
import vivo.app.vivocast.VivoCastUtils;
import vivo.util.CastLog;

/* loaded from: classes.dex */
public class VivoCastManagerPolicy {
    private static final int DISPLAY_CAR = 1;
    private static final int DISPLAY_CAR_MINI = 3;
    private static final int DISPLAY_CAR_MODE = 4;
    private static final int DISPLAY_FIRST_ID = 90000;
    private static final long DISPLAY_IDLE_DEFAULT_MS = 3600000;
    private static final int DISPLAY_MAX_SIZE = 10;
    private static final int DISPLAY_MIRROR = 2;
    private static final int INVALID_DISPLAY = -1;
    private static final String TAG = "CastPolicy";
    private static VivoCastManagerPolicy sInstance = null;
    private static final Object mLock = new Object();
    private static SparseArray<Integer> mDisplayFrameRate = new SparseArray<>();
    private static SparseArray<Boolean> mDisplayRunning = new SparseArray<>();
    private static SparseArray<Integer> mSpecDisplayInfo = new SparseArray<>();
    private static SparseArray<DisplayConfigRecord> mDisplayConfigRecord = new SparseArray<>();
    private final Map<Integer, Set<Integer>> mSpecFunctionDisplay = new ArrayMap();
    private List<Integer> mSpecFunctionFlagsList = new ArrayList<Integer>() { // from class: com.android.server.wm.VivoCastManagerPolicy.1
        {
            add(256);
            add(65536);
        }
    };
    DisplayManagerInternal mDisplayManagerInternal = null;
    private final SparseArray<ArraySet<WindowProcessController>> procsInDisplay = new SparseArray<>();

    public static VivoCastManagerPolicy getInstance() {
        if (sInstance == null) {
            synchronized (VivoCastManagerPolicy.class) {
                if (sInstance == null) {
                    sInstance = new VivoCastManagerPolicy();
                }
            }
        }
        return sInstance;
    }

    private VivoCastManagerPolicy() {
        CastLog.D(TAG, "VivoCastManagerPolicy.");
        VivoCastManager.setDisplayStateProvider(new DefaultProvider());
    }

    private final class DefaultProvider implements VivoCastManager.DisplayStateProvider {
        private DefaultProvider() {
        }

        public long getFlags(int displayId) {
            return VivoCastManagerPolicy.getFlags(displayId);
        }

        public boolean isAnyDisplayRunning() {
            return VivoCastManagerPolicy.isAnyDisplayRunning();
        }

        public boolean isDisplayRunning(int displayId) {
            return VivoCastManagerPolicy.isDisplayRunning(displayId);
        }
    }

    private final class DisplayConfigRecord {
        long mActiveTime = SystemClock.elapsedRealtime();
        int mDisplayId;
        String mDisplayName;
        long mFlags;
        String mPackageName;

        public DisplayConfigRecord(String packageName, String displayName, long flags) {
            this.mPackageName = packageName;
            this.mDisplayName = displayName;
            this.mFlags = flags;
            configDisplayId();
        }

        private void configDisplayId() {
            synchronized (VivoCastManagerPolicy.mLock) {
                for (int displayId = 90000; displayId < 90010; displayId++) {
                    try {
                        if (!VivoCastManagerPolicy.mDisplayConfigRecord.contains(displayId)) {
                            this.mDisplayId = displayId;
                            return;
                        }
                    } catch (Throwable th) {
                        throw th;
                    }
                }
                int maxIndex = -1;
                long maxIdleTime = 0;
                for (int i = 0; i < VivoCastManagerPolicy.mDisplayConfigRecord.size(); i++) {
                    DisplayConfigRecord record = (DisplayConfigRecord) VivoCastManagerPolicy.mDisplayConfigRecord.valueAt(i);
                    if (!VivoCastManagerPolicy.mDisplayRunning.contains(record.getDisplayId()) || !((Boolean) VivoCastManagerPolicy.mDisplayRunning.get(record.getDisplayId())).booleanValue()) {
                        long idleTime = SystemClock.elapsedRealtime() - record.getActiveTime();
                        if (idleTime > 3600000 && idleTime > maxIdleTime) {
                            maxIdleTime = idleTime;
                            maxIndex = i;
                        }
                    }
                }
                if (maxIndex >= 0) {
                    VivoCastManagerPolicy.this.dump();
                    DisplayConfigRecord record2 = (DisplayConfigRecord) VivoCastManagerPolicy.mDisplayConfigRecord.valueAt(maxIndex);
                    this.mDisplayId = record2.getDisplayId();
                    CastLog.D(VivoCastManagerPolicy.TAG, "configDisplayId replace " + record2 + "  by  " + this);
                    VivoCastManagerPolicy.recycleDisplayConfigsLocked(record2.getDisplayId());
                    return;
                }
                this.mDisplayId = -1;
            }
        }

        public int getDisplayId() {
            return this.mDisplayId;
        }

        public String getPackageName() {
            return this.mPackageName;
        }

        public String getDisplayName() {
            return this.mDisplayName;
        }

        public long getFlags() {
            return this.mFlags;
        }

        public void updateFlags(long flags) {
            this.mFlags = flags;
        }

        public void setActiveTime(long time) {
            this.mActiveTime = time;
        }

        public long getActiveTime() {
            return this.mActiveTime;
        }

        public boolean ensureDisplayId(String packagename, String displayname) {
            if (TextUtils.equals(this.mPackageName, packagename) && TextUtils.equals(this.mDisplayName, displayname)) {
                return true;
            }
            return false;
        }

        public String toString() {
            StringBuilder sb = new StringBuilder(128);
            sb.append("DisplayConfigRecord{");
            sb.append(Integer.toHexString(System.identityHashCode(this)));
            sb.append("  display:");
            sb.append(this.mDisplayId);
            sb.append("  p:");
            sb.append(this.mPackageName);
            sb.append("  n:");
            sb.append(this.mDisplayName);
            sb.append("  fl:");
            sb.append(flagsToString(this.mFlags));
            sb.append("  at:");
            sb.append((SystemClock.elapsedRealtime() - this.mActiveTime) / 1000);
            sb.append('}');
            return sb.toString();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public static String flagsToString(long flags) {
            StringBuilder result = new StringBuilder();
            if ((16 & flags) != 0) {
                result.append(" VIVO_MULTI_RESOLUTION_DISPLAY");
            }
            if ((32 & flags) != 0) {
                result.append(", VIVO_SPECIAL_CAR_DISPLAY");
            }
            if ((64 & flags) != 0) {
                result.append(", VIVO_SPECIAL_MIRROR_DISPLAY");
            }
            if ((128 & flags) != 0) {
                result.append(", VIVO_SPECIAL_UIPRELOAD_DISPLAY");
            }
            if ((256 & flags) != 0) {
                result.append(", VIVO_FIREWALL_EXEMPT_DISPLAY");
            }
            if ((512 & flags) != 0) {
                result.append(", VIVO_RECENT_TASK_HIDE_DISPLAY");
            }
            if ((RmsSceneType.TYPE_RMS_FLING & flags) != 0) {
                result.append(", VIVO_CAST_EXCLUDE_FROM_RECENT_TASK_DISPLAY");
            }
            if ((2048 & flags) != 0) {
                result.append(", VIVO_SPECIAL_PAD_DISPLAY");
            }
            if ((4096 & flags) != 0) {
                result.append(", VIVO_SPECIAL_EASYSHARE_DISPLAY");
            }
            if ((RmsSceneType.TYPE_RMS_FLOAT_WINDOW & flags) != 0) {
                result.append(", VIVO_TRANSITION_INDEPENDENT_DISPLAY");
            }
            if ((16384 & flags) != 0) {
                result.append(", VIVO_ASSIGN_APP_DPI_DISPLAY");
            }
            if ((BufferUsage.COMPOSER_CURSOR & flags) != 0) {
                result.append(", VIVO_TARGET_DEFAULT_DISPLAY");
            }
            if ((BufferUsage.VIDEO_ENCODER & flags) != 0) {
                result.append(", VIVO_FOREGROUND_REPARENT_DISPLAY");
            }
            if ((524288 & flags) != 0) {
                result.append(", VIVO_SPECIFIC_STATUS_BAR_HEIGHT_DISPLAY");
            }
            if ((BufferUsage.RENDERSCRIPT & flags) != 0) {
                result.append(", VIVO_SPECIAL_CAR_MINI_DISPLAY");
            }
            if ((2097152 & flags) != 0) {
                result.append(", VIVO_KEYGUARD_UNLOCKED_DISPLAY");
            }
            if ((BufferUsage.GPU_DATA_BUFFER & flags) != 0) {
                result.append(", VIVO_UNSIGNED_APP_INVISIBLE_DISPLAY");
            }
            if ((268435456 & flags) != 0) {
                result.append(", VIVO_SKIP_WEBVIEW_RES_DISPLAY");
            }
            if ((67108864 & flags) != 0) {
                result.append(", VIVO_PIP_FORBIDDEN_DISPLAY");
            }
            if ((134217728 & flags) != 0) {
                result.append(", VIVO_NO_DEFERRED_DISPLAY_UPDATE_DISPLAY");
            }
            if ((1073741824 & flags) != 0) {
                result.append(", VIVO_NO_ROTATION_PROJECTION_DISPLAY");
            }
            if ((536870912 & flags) != 0) {
                result.append(", VIVO_WFD_CAST_DISPLAY");
            }
            if ((8589934592L & flags) != 0) {
                result.append(", VIVO_IME_ASSIGNED_DISPLAY");
            }
            if ((17179869184L & flags) != 0) {
                result.append(", VIVO_FLOATING_WINDOW_FOLLOWING_DISPLAY");
            }
            if ((137438953472L & flags) != 0) {
                result.append(", VIVO_BAL_EXEMPT_DISPLAY");
            }
            return result.toString();
        }
    }

    public DisplayManagerInternal getDisplayManagerInternal() {
        if (this.mDisplayManagerInternal == null) {
            this.mDisplayManagerInternal = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
        }
        return this.mDisplayManagerInternal;
    }

    private int acquireVivoSpecialDisplay(String packagename, String displayname) {
        synchronized (mLock) {
            for (int i = 0; i < mDisplayConfigRecord.size(); i++) {
                DisplayConfigRecord record = mDisplayConfigRecord.valueAt(i);
                if (record.ensureDisplayId(packagename, displayname)) {
                    return record.getDisplayId();
                }
            }
            return -1;
        }
    }

    private int assignDisplsyId(String pkg, String name) {
        if (VivoCastManager.WFD_CAST_PACKAGE != null && VivoCastManager.WFD_CAST_PACKAGE.equals(pkg)) {
            name = VivoCastManager.WFD_CAST_NAME;
        }
        if (TextUtils.isEmpty(pkg) || TextUtils.isEmpty(name)) {
            return -1;
        }
        int displayId = acquireVivoSpecialDisplay(pkg, name);
        if (displayId == -1 || !getDisplayManagerInternal().isDeviceActive(displayId)) {
            CastLog.D(TAG, "assignDisplayId " + displayId + " ,of package: " + pkg + " ,display: " + name);
            return displayId;
        }
        dump();
        String msg = "Assign none display  of package: " + pkg + " ,display: " + name;
        CastLog.W(TAG, msg);
        return -1;
    }

    public int assignDisplayIdForCast(String pkg, String name, int nonDefaultDisplayId) {
        int displayId = assignDisplsyId(pkg, name);
        if (displayId == -1 && nonDefaultDisplayId == 90000) {
            displayId = 90010;
            CastLog.D(TAG, "assignDisplayId  90010 ,of package " + pkg + " ,name " + name + " for jumping vivodisplay");
        }
        if (displayId != -1) {
            VivoEasyShareManager.getInstance().setRunningProcess(displayId, pkg);
        }
        return displayId;
    }

    public void deliverDisplayEvent(int displayId, int event) {
        if (isVivoDisplay(displayId)) {
            if (event == 1) {
                updateDisplayState(displayId, true);
            } else if (event == 3) {
                updateDisplayState(displayId, false);
                notifyDisplayRemoved(displayId);
            }
            if (VivoCastManager.isMiracastDisplay(displayId)) {
                if (event == 1) {
                    SystemProperties.set("sys.vivo.mirroring", "1");
                    AudioSystem.setParameters("sys_vivo_mirroring=1");
                    SystemProperties.set("sys.vivo.bg.mirroring", "0");
                } else if (event == 3) {
                    SystemProperties.set("sys.vivo.mirroring", "0");
                    AudioSystem.setParameters("sys_vivo_mirroring=0");
                    SystemProperties.set("sys.vivo.bg.mirroring", "0");
                }
            }
            if (event == 1 || event == 3) {
                CastLog.D(TAG, "delivering display " + displayId + " with running: " + isDisplayRunning(displayId) + " of event: " + event);
            }
        }
    }

    private void updateSpecDisplay(DisplayConfigRecord record) {
        int displayId = record.getDisplayId();
        if ((record.getFlags() & 32) != 0) {
            CastLog.D(TAG, "mark cardisplay " + displayId);
            mSpecDisplayInfo.put(1, Integer.valueOf(displayId));
            return;
        }
        if ((record.getFlags() & 64) != 0) {
            CastLog.D(TAG, "mark mirrordisplay " + displayId);
            mSpecDisplayInfo.put(2, Integer.valueOf(displayId));
            return;
        }
        if ((record.getFlags() & BufferUsage.RENDERSCRIPT) != 0) {
            CastLog.D(TAG, "mark mini cardisplay " + displayId);
            mSpecDisplayInfo.put(3, Integer.valueOf(displayId));
        } else {
            if ((record.getFlags() & 33554432) != 0) {
                CastLog.D(TAG, "mark car mode display " + displayId);
                mSpecDisplayInfo.put(4, Integer.valueOf(displayId));
                return;
            }
            int index = mSpecDisplayInfo.indexOfValue(Integer.valueOf(displayId));
            if (index != -1) {
                CastLog.D(TAG, "remove specdisplay " + displayId);
                mSpecDisplayInfo.removeAt(index);
            }
        }
    }

    public Set getSpecFunctionDisplay(int functionFlag) {
        Set<Integer> set;
        synchronized (mLock) {
            set = this.mSpecFunctionDisplay.get(Integer.valueOf(functionFlag));
        }
        return set;
    }

    private void updateSpecFunctionDisplay(DisplayConfigRecord record) {
        int displayId = record.getDisplayId();
        Iterator<Integer> it = this.mSpecFunctionFlagsList.iterator();
        while (it.hasNext()) {
            int functionFlag = it.next().intValue();
            Set<Integer> displayIds = this.mSpecFunctionDisplay.get(Integer.valueOf(functionFlag));
            if ((record.getFlags() & functionFlag) != 0) {
                if (displayIds == null) {
                    displayIds = new ArraySet();
                    this.mSpecFunctionDisplay.put(Integer.valueOf(functionFlag), displayIds);
                }
                displayIds.add(Integer.valueOf(displayId));
                CastLog.D(TAG, "mark SpecFunctionDisplay displayId:" + displayId + " flag:" + Integer.toHexString(functionFlag));
            } else if (displayIds != null && displayIds.contains(Integer.valueOf(displayId))) {
                CastLog.D(TAG, "remove SpecFunctionDisplay displayId:" + displayId + " flag:" + Integer.toHexString(functionFlag));
                displayIds.remove(Integer.valueOf(displayId));
            }
        }
    }

    public int registerVirtualDisplayInfo(String pkg, String name, int flags) {
        return registerDisplayInfo(pkg, name, flags);
    }

    public int registerDisplayInfo(String pkg, String name, long flags) {
        CastLog.D(TAG, "registerDisplayInfo pkg = " + pkg + " ,name = " + name + " ,flags = " + DisplayConfigRecord.flagsToString(flags));
        if (TextUtils.isEmpty(pkg) || TextUtils.isEmpty(name)) {
            dump();
            String msg = "Unable allocate display, none of package: " + pkg + " or display: " + name;
            CastLog.W(TAG, msg);
            throw new IllegalArgumentException(msg);
        }
        if ((536870912 & flags) != 0) {
            VivoCastManager.WFD_CAST_PACKAGE = pkg;
            VivoCastManager.WFD_CAST_NAME = name;
        }
        synchronized (mLock) {
            for (int i = 0; i < mDisplayConfigRecord.size(); i++) {
                DisplayConfigRecord record = mDisplayConfigRecord.valueAt(i);
                if (record.ensureDisplayId(pkg, name)) {
                    CastLog.D(TAG, "alreadyRegisterDisplayId " + record.getDisplayId() + " ,of package: " + pkg + " ,display: " + name);
                    record.updateFlags(flags);
                    updateSpecDisplay(record);
                    updateSpecFunctionDisplay(record);
                    dump();
                    return record.getDisplayId();
                }
            }
            DisplayConfigRecord record2 = new DisplayConfigRecord(pkg, name, flags);
            int displayId = record2.getDisplayId();
            if (displayId != -1) {
                mDisplayRunning.put(displayId, false);
                mDisplayConfigRecord.put(displayId, record2);
                updateSpecDisplay(record2);
                updateSpecFunctionDisplay(record2);
                CastLog.D(TAG, "registerDisplayId " + displayId + " ,of package: " + pkg + " ,display: " + name);
                dump();
                return displayId;
            }
            dump();
            String msg2 = "Unable allocate display of package: " + pkg + " ,display: " + name + " with flags: " + Long.toHexString(flags);
            CastLog.W(TAG, msg2);
            throw new IllegalArgumentException(msg2);
        }
    }

    public void setFrameRate(int displayId, int rate) {
        if (!isVivoDisplay(displayId)) {
            return;
        }
        synchronized (mLock) {
            mDisplayFrameRate.put(displayId, Integer.valueOf(rate));
            notifyFrameRateUpdated(displayId, rate);
        }
    }

    public static int getFrameRate(int displayId) {
        synchronized (mLock) {
            if (!mDisplayFrameRate.contains(displayId)) {
                return -1;
            }
            return mDisplayFrameRate.get(displayId).intValue();
        }
    }

    private String transitTypeToString(int type) {
        switch (type) {
            case 1:
                return "CAR_DISPLAY";
            case 2:
                return "MIRROR_DISPLAY";
            case 3:
                return "DISPLAY_CAR_MINI";
            default:
                return "UNKNOWN(" + type + ")";
        }
    }

    public void dump() {
        synchronized (mLock) {
            dumpDisplayConfigsLocked();
            VivoCastConfigManager.getInstance().dumpConfig();
            dumpProcsInDisplayLocked();
        }
    }

    private void dumpDisplayConfigsLocked() {
        StringBuilder sb = new StringBuilder(128);
        sb.append("---------------DUMP DISPLAY CONFIGS----------------\n");
        sb.append("All Display:\n");
        for (int i = 0; i < mDisplayRunning.size(); i++) {
            sb.append("display#" + mDisplayRunning.keyAt(i) + " --> " + mDisplayRunning.valueAt(i));
            sb.append('\n');
        }
        sb.append("All Record:\n");
        for (int i2 = 0; i2 < mDisplayConfigRecord.size(); i2++) {
            sb.append("display#" + mDisplayConfigRecord.keyAt(i2) + " --> " + mDisplayConfigRecord.valueAt(i2));
            sb.append('\n');
        }
        sb.append("Special Display:\n");
        for (int i3 = 0; i3 < mSpecDisplayInfo.size(); i3++) {
            sb.append(transitTypeToString(mSpecDisplayInfo.keyAt(i3)) + " --> " + mSpecDisplayInfo.valueAt(i3));
            sb.append('\n');
        }
        sb.append("---------------DUMP DISPLAY ENDS----------------\n");
        CastLog.D(TAG, sb.toString());
    }

    private void dumpProcsInDisplayLocked() {
        StringBuilder sb = new StringBuilder(128);
        sb.append("---------------DUMP Procs ----------------\n");
        if (this.procsInDisplay != null && this.procsInDisplay.size() > 0) {
            for (int i = 0; i < this.procsInDisplay.size(); i++) {
                int displayId = this.procsInDisplay.keyAt(i);
                sb.append(" Display# " + displayId + ":\n");
                ArraySet<WindowProcessController> procs = this.procsInDisplay.valueAt(i);
                if (procs != null && procs.size() > 0) {
                    for (int j = 0; j < procs.size(); j++) {
                        sb.append("     proc: " + procs.valueAt(j) + "\n");
                    }
                }
            }
        }
        sb.append("---------------DUMP Procs ENDS------------\n");
        CastLog.D(TAG, sb.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void recycleDisplayConfigsLocked(int displayId) {
        mDisplayRunning.remove(displayId);
        mDisplayConfigRecord.remove(displayId);
        int index = mSpecDisplayInfo.indexOfValue(Integer.valueOf(displayId));
        if (index != -1) {
            CastLog.D(TAG, "remove specdisplay " + displayId);
            mSpecDisplayInfo.removeAt(index);
        }
    }

    private void updateDisplayState(int displayId, boolean running) {
        if (!isVivoDisplay(displayId)) {
            return;
        }
        synchronized (mLock) {
            mDisplayRunning.put(displayId, Boolean.valueOf(running));
            if (mDisplayConfigRecord.contains(displayId)) {
                mDisplayConfigRecord.get(displayId).setActiveTime(SystemClock.elapsedRealtime());
            }
        }
    }

    public static int getMirrcastDisplayId() {
        int iIntValue;
        synchronized (mLock) {
            Integer displayId = mSpecDisplayInfo.get(2);
            iIntValue = (displayId == null || !isDisplayRunning(displayId.intValue())) ? -1 : displayId.intValue();
        }
        return iIntValue;
    }

    public static int getCarDisplayId() {
        int iIntValue;
        synchronized (mLock) {
            Integer displayId = mSpecDisplayInfo.get(1);
            iIntValue = (displayId == null || !isDisplayRunning(displayId.intValue())) ? -1 : displayId.intValue();
        }
        return iIntValue;
    }

    public static int getMiniCarDisplayId() {
        int iIntValue;
        synchronized (mLock) {
            Integer displayId = mSpecDisplayInfo.get(3);
            iIntValue = (displayId == null || !isDisplayRunning(displayId.intValue())) ? -1 : displayId.intValue();
        }
        return iIntValue;
    }

    public static int getCarModeDisplayId() {
        int iIntValue;
        synchronized (mLock) {
            Integer displayId = mSpecDisplayInfo.get(4);
            iIntValue = (displayId == null || !isDisplayRunning(displayId.intValue())) ? -1 : displayId.intValue();
        }
        return iIntValue;
    }

    public static boolean isCarDisplay(int displayId) {
        return isVivoDisplay(displayId) && (getFlags(displayId) & 32) != 0;
    }

    public static boolean isCarMiniDisplay(int displayId) {
        return isVivoDisplay(displayId) && (getFlags(displayId) & BufferUsage.RENDERSCRIPT) != 0;
    }

    public static boolean isCarMapDisplay(int displayId) {
        if (!isVivoDisplay(displayId)) {
            return false;
        }
        long flags = getFlags(displayId);
        return (((long) 1048608) & flags) != 0;
    }

    public static boolean isUIPreloadDisplay(int displayId) {
        return isVivoDisplay(displayId) && (getFlags(displayId) & 128) != 0;
    }

    public static boolean isMirrocastDisplay(int displayId) {
        return isVivoDisplay(displayId) && (getFlags(displayId) & 64) != 0;
    }

    public static boolean isCarDisplayRunning() {
        synchronized (mLock) {
            Integer displayId = mSpecDisplayInfo.get(1);
            if (displayId != null && mDisplayRunning.contains(displayId.intValue())) {
                return mDisplayRunning.get(displayId.intValue()).booleanValue();
            }
            return false;
        }
    }

    public static boolean isCarModeDisplayRunning() {
        synchronized (mLock) {
            Integer displayId = mSpecDisplayInfo.get(4);
            if (displayId != null && mDisplayRunning.contains(displayId.intValue())) {
                return mDisplayRunning.get(displayId.intValue()).booleanValue();
            }
            return false;
        }
    }

    public static boolean isMirrorDisplayRunning() {
        synchronized (mLock) {
            Integer displayId = mSpecDisplayInfo.get(2);
            if (displayId != null && mDisplayRunning.contains(displayId.intValue())) {
                return mDisplayRunning.get(displayId.intValue()).booleanValue();
            }
            return false;
        }
    }

    public boolean isSpecificDisplayDevice(DisplayDevice device, int flag) {
        DisplayDeviceInfo deviceInfo;
        String packageName = null;
        String displayName = null;
        if (device != null) {
            if (device instanceof VirtualDisplayAdapter.VirtualDisplayDevice) {
                VirtualDisplayAdapter.VirtualDisplayDevice vd = (VirtualDisplayAdapter.VirtualDisplayDevice) device;
                packageName = vd.mOwnerPackageName;
                displayName = vd.mName;
            } else if ((device instanceof WifiDisplayAdapter.WifiDisplayDevice) && (deviceInfo = device.getDisplayDeviceInfoLocked()) != null && VivoCastManager.WFD_CAST_PACKAGE != null && VivoCastManager.WFD_CAST_PACKAGE.equals(deviceInfo.ownerPackageName)) {
                packageName = VivoCastManager.WFD_CAST_PACKAGE;
                displayName = VivoCastManager.WFD_CAST_NAME;
            }
        }
        if (packageName != null && displayName != null) {
            synchronized (mLock) {
                for (int i = 0; i < mDisplayConfigRecord.size(); i++) {
                    DisplayConfigRecord record = mDisplayConfigRecord.valueAt(i);
                    if (record.ensureDisplayId(packageName, displayName)) {
                        return (record.getFlags() & ((long) flag)) != 0;
                    }
                }
            }
        }
        return false;
    }

    public static boolean shouldRevisedContext(int displayId) {
        return isVivoDisplay(displayId) && (getFlags(displayId) & 16) != 0;
    }

    public static long getFlags(int displayId) {
        synchronized (mLock) {
            if (!mDisplayConfigRecord.contains(displayId)) {
                return -1L;
            }
            return mDisplayConfigRecord.get(displayId).getFlags();
        }
    }

    public int getCastDisplayId(int type) {
        switch (type) {
            case 0:
                return getCarDisplayId();
            case 1:
                return getMirrcastDisplayId();
            case 2:
                return getMiniCarDisplayId();
            case 3:
                return getCarModeDisplayId();
            default:
                return -1;
        }
    }

    public static int[] getRunningDisplayIds() {
        synchronized (mLock) {
            int count = mDisplayRunning.size();
            int[] displayIds = new int[count];
            int n = 0;
            for (int i = 0; i < count; i++) {
                if (mDisplayRunning.valueAt(i).booleanValue()) {
                    displayIds[n] = mDisplayRunning.keyAt(i);
                    n++;
                }
            }
            if (n == 0) {
                return null;
            }
            if (n != count) {
                displayIds = Arrays.copyOfRange(displayIds, 0, n);
            }
            return displayIds;
        }
    }

    public static boolean isDisplayRunning(int displayId) {
        synchronized (mLock) {
            if (!mDisplayRunning.contains(displayId)) {
                return false;
            }
            return mDisplayRunning.get(displayId).booleanValue();
        }
    }

    public static boolean isAnyDisplayRunning() {
        synchronized (mLock) {
            for (int i = 0; i < mDisplayRunning.size(); i++) {
                if (mDisplayRunning.valueAt(i).booleanValue()) {
                    return true;
                }
            }
            return false;
        }
    }

    public static boolean isVivoDisplay(int displayId) {
        return VivoCastManager.isVivoDisplay(displayId);
    }

    public Animation loadAnimationAttr(WindowManager.LayoutParams lp, int animAttr, int transit, DisplayContent displayContent) {
        int carAnimStyleResId;
        if (animAttr != 0 && VivoCastUtils.supportAnim() && isCarMapDisplay(displayContent.getDisplayId()) && (carAnimStyleResId = VivoCastUtils.getCarActivityAnimResId(displayContent.mWmService.mContext)) > 0) {
            return displayContent.mAppTransition.loadAnimationAttr(lp, animAttr, transit, carAnimStyleResId, "com.vivo.carlauncher");
        }
        return null;
    }

    public Animation loadAnimation(WindowState win, Animation a) {
        DisplayContent displayContent;
        if (VivoCastUtils.supportAnim() && (displayContent = win.getDisplayContent()) != null && isCarMapDisplay(displayContent.getDisplayId()) && win.mAttrs.type == 3) {
            return null;
        }
        return a;
    }

    private void setFrameRateToApp(WindowProcessController wpc, int frameRate) {
        try {
            CastLog.D(TAG, "setFrameRateToApp wpc:" + wpc + " frameRate= " + frameRate);
            wpc.getThread().setFrameRate(frameRate);
        } catch (Exception e) {
            CastLog.E(TAG, "Exception thrown setFrameRateToApp ", e);
        }
    }

    public void addProcInDisplay(int displayId, WindowProcessController wpc) {
        synchronized (mLock) {
            ArraySet<WindowProcessController> procs = this.procsInDisplay.get(displayId);
            if (procs == null) {
                procs = new ArraySet<>();
                this.procsInDisplay.put(displayId, procs);
            }
            procs.add(wpc);
        }
        int frameRate = getFrameRate(displayId);
        if (frameRate > 0) {
            setFrameRateToApp(wpc, frameRate);
        }
    }

    public void removeProcInDisplay(int displayId, WindowProcessController wpc, boolean appDied) {
        synchronized (mLock) {
            ArraySet<WindowProcessController> procs = this.procsInDisplay.get(displayId);
            if (procs != null) {
                procs.remove(wpc);
                if (procs.size() <= 0) {
                    this.procsInDisplay.remove(displayId);
                }
            }
        }
        int frameRate = getFrameRate(displayId);
        if (frameRate > 0 && !appDied) {
            setFrameRateToApp(wpc, 0);
        }
    }

    private void notifyFrameRateUpdated(int displayId, int frameRate) {
        synchronized (mLock) {
            ArraySet<WindowProcessController> procs = this.procsInDisplay.get(displayId);
            if (procs != null && procs.size() > 0) {
                for (int i = procs.size() - 1; i >= 0; i--) {
                    WindowProcessController wpc = procs.valueAt(i);
                    setFrameRateToApp(wpc, frameRate);
                }
            }
        }
    }

    private void notifyDisplayRemoved(int displayId) {
        synchronized (mLock) {
            ArraySet<WindowProcessController> procs = this.procsInDisplay.get(displayId);
            if (procs != null && procs.size() > 0) {
                for (int i = procs.size() - 1; i >= 0; i--) {
                    WindowProcessController wpc = procs.valueAt(i);
                    removeProcInDisplay(displayId, wpc, false);
                }
            }
            mDisplayFrameRate.delete(displayId);
        }
    }
}
