package com.android.server.am.frozen.netdata;

import android.hardware.graphics.common.V1_0.BufferUsage;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.SparseArray;
import com.android.server.am.frozen.FrozenUtils;
import com.android.server.am.frozen.policy.FrozenQuicker;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.rms.sdk.Consts;
import com.vivo.services.rms.sdk.RmsSceneType;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FrozenDataInfo implements Cloneable {
    private static final String TAG = "FrozenDataManager";
    public long anrToThawTime;
    public int anrType;
    public int caller;
    public long failReason;
    public long frozenDuration;
    public boolean hasFgActivity;
    public final String pkgName;
    public String processName;
    public int state;
    public final int uid;
    public String unfrozenReason = "unknown";
    public String workingState;
    private static final SparseArray<String> UNFROZEN_REASONS = new SparseArray<String>() { // from class: com.android.server.am.frozen.netdata.FrozenDataInfo.1
        {
            put(0, "audio focus");
            put(1, "Start activity");
            put(2, "add widget");
            put(3, "media resource");
            put(4, "package died");
            put(5, "bind service");
            put(6, "phone state");
            put(7, FrozenUtils.UNFREEZE_REASON_MEDIA_KEYCODE_CONTROL);
            put(8, "push service");
            put(9, "notification");
            put(10, "dump anr");
            put(11, "window drawn timeout");
            put(12, "sync binder");
            put(14, "stop bg service");
            put(13, "kill service");
            put(15, "unbind service");
            put(16, "binder full");
            put(17, "NetBoosterd died");
            put(18, "net im");
            put(19, "net im(not tcp)");
            put(20, "pending intent broadcast");
            put(21, "resume top activity");
            put(22, "pending intent activity");
            put(23, "activity started");
            put(24, "state changed");
            put(26, "sync-binder call");
            put(28, "broadcast deliver");
            put(29, "unfreeze all");
            put(30, "executing sync-binder");
            put(31, FrozenUtils.UNFREEZE_REASON_ADD_WINDOW);
            put(32, FrozenUtils.UNFREEZE_REASON_THAW_REQ_BY_SYSTEM_APP);
            put(33, "ble communication");
            put(99, "unknown reason");
        }
    };
    public static final ArrayMap<Long, String> FAIL_REASONS = new ArrayMap<>(64);

    static {
        FAIL_REASONS.put(1L, "import foreground");
        FAIL_REASONS.put(2L, "exec service");
        FAIL_REASONS.put(4L, "provider publishing");
        FAIL_REASONS.put(8L, "working state");
        FAIL_REASONS.put(16L, "freeze not support");
        FAIL_REASONS.put(32L, "shared uid");
        FAIL_REASONS.put(64L, "special role");
        FAIL_REASONS.put(Long.valueOf(RmsSceneType.TYPE_RMS_FLING), "black list");
        FAIL_REASONS.put(2048L, "not in white list");
        FAIL_REASONS.put(4096L, "customized list");
        FAIL_REASONS.put(Long.valueOf(RmsSceneType.TYPE_RMS_FLOAT_WINDOW), "system app");
        FAIL_REASONS.put(16384L, "cts");
        FAIL_REASONS.put(Long.valueOf(BufferUsage.COMPOSER_CURSOR), "screen off fg activity");
        FAIL_REASONS.put(Long.valueOf(BufferUsage.VIDEO_ENCODER), "screen on fg activity");
        FAIL_REASONS.put(Long.valueOf(BufferUsage.CAMERA_OUTPUT), "recent notification");
        FAIL_REASONS.put(Long.valueOf(BufferUsage.CAMERA_INPUT), "widget on home");
        FAIL_REASONS.put(524288L, "keep alive");
        FAIL_REASONS.put(Long.valueOf(BufferUsage.RENDERSCRIPT), "im freeze not support");
        FAIL_REASONS.put(2097152L, "im nb not alive");
        FAIL_REASONS.put(Long.valueOf(BufferUsage.VIDEO_DECODER), "im no app record");
        FAIL_REASONS.put(Long.valueOf(BufferUsage.SENSOR_DIRECT_DATA), "im not single tcp");
        FAIL_REASONS.put(Long.valueOf(BufferUsage.GPU_DATA_BUFFER), "im executing alarm");
        FAIL_REASONS.put(33554432L, "im rx changed");
        FAIL_REASONS.put(67108864L, "continuous start");
        FAIL_REASONS.put(134217728L, "no process");
        FAIL_REASONS.put(268435456L, Consts.ProcessStates.PAUSING_NAME);
        FAIL_REASONS.put(536870912L, "not allow in benchmark");
        FAIL_REASONS.put(1073741824L, Consts.ProcessStates.VISIBLE_NAME);
        FAIL_REASONS.put(2147483648L, "job binding");
        FAIL_REASONS.put(4294967296L, "full backup");
        FAIL_REASONS.put(8589934592L, "persistent");
        FAIL_REASONS.put(17179869184L, "proc not allow");
        FAIL_REASONS.put(34359738368L, "recently thaw");
        FAIL_REASONS.put(68719476736L, "job running");
        FAIL_REASONS.put(137438953472L, "in call");
    }

    public FrozenDataInfo(int uid, String pkgName, int caller, int frozen) {
        this.uid = uid;
        this.pkgName = pkgName;
        this.caller = caller;
        this.state = frozen;
    }

    public static String convertCaller(int caller) {
        if (caller == 0) {
            return "pem";
        }
        if (caller == 1) {
            return "rms";
        }
        if (caller == 2) {
            return FrozenQuicker.TAG;
        }
        if (caller == 3) {
            return "frozenfail";
        }
        if (caller == 5) {
            return "binder full";
        }
        if (caller == 6) {
            return "anr exception";
        }
        if (caller == 7) {
            return "am_freeze";
        }
        return "unknown";
    }

    public static int indexOfReason(String reason) {
        return UNFROZEN_REASONS.indexOfValue(reason);
    }

    public static String convertUnfrozenReason(int reason) {
        return UNFROZEN_REASONS.get(reason, "unknown");
    }

    public static int getUnfrozenReasonSize() {
        return UNFROZEN_REASONS.size();
    }

    public static int getFailReasonSize() {
        return FAIL_REASONS.size();
    }

    public static String convertState(int state) {
        return state == 1 ? "frozen" : "unfrozen";
    }

    public void setUnfrozenReason(int unfrozenReason) {
        this.unfrozenReason = UNFROZEN_REASONS.get(unfrozenReason);
    }

    public void setUnfrozenReason(String reason) {
        if (reason == null) {
            this.unfrozenReason = UNFROZEN_REASONS.get(99);
            return;
        }
        if (this.caller != 7) {
            boolean validReason = false;
            for (int index = 0; index < UNFROZEN_REASONS.size(); index++) {
                if (reason.equals(UNFROZEN_REASONS.valueAt(index)) || ("sync-binder call".equals(UNFROZEN_REASONS.valueAt(index)) && reason.startsWith("sync-binder call"))) {
                    validReason = true;
                    this.unfrozenReason = reason;
                    break;
                }
            }
            if (!validReason) {
                VSlog.d(TAG, "invalid reason: " + reason + ", reset to unknown");
                this.unfrozenReason = UNFROZEN_REASONS.get(99);
                return;
            }
            return;
        }
        this.unfrozenReason = reason;
    }

    public void setFailReason(int failReason) {
        this.failReason = failReason;
    }

    public void setAnrInfo(int anrType, boolean fgActivity, long anrToThawTime, long frozenTime) {
        this.anrType = anrType;
        this.anrToThawTime = anrToThawTime;
        this.hasFgActivity = fgActivity;
        this.frozenDuration = frozenTime;
    }

    public String toString() {
        StringBuilder outVal = new StringBuilder();
        outVal.append("uid=").append(this.uid).append(" ");
        outVal.append("pkg=").append(this.pkgName).append(" ");
        outVal.append("caller=").append(convertCaller(this.caller)).append(" ");
        outVal.append("state=").append(convertState(this.state)).append(" ");
        if (this.state == 1) {
            outVal.append("failReason=").append(this.failReason);
        } else {
            outVal.append("unfrozenReason=").append(this.unfrozenReason);
        }
        return outVal.toString();
    }

    public void updateFrozenFailedReason(long reason, String workingState) {
        boolean needReport = reason != this.failReason;
        if (reason == 8) {
            if (TextUtils.isEmpty(workingState)) {
                VSlog.e(TAG, "unable to freeze because of working state while state is null");
                this.failReason = reason;
            } else {
                needReport = true ^ TextUtils.equals(workingState, this.workingState);
                this.failReason = reason;
                this.workingState = workingState;
            }
        } else {
            this.failReason = reason;
            this.workingState = null;
        }
        this.caller = 3;
        if (needReport) {
            FrozenDataManager.getInstance().onFreezeFail(m325clone());
        }
    }

    public void resetFrozenFailedReason() {
        if (this.caller == 3) {
            this.caller = -1;
        }
        this.failReason = 0L;
        this.workingState = null;
    }

    public void onFreezeStateChanged(int caller, boolean freeze, String thawReason) {
        this.failReason = 0L;
        this.workingState = null;
        if (freeze) {
            this.state = 1;
        } else {
            this.state = 0;
            setUnfrozenReason(thawReason);
        }
        this.caller = caller;
        FrozenDataManager.getInstance().onFreezeStateChanged(m325clone());
    }

    public String convertFailReason() {
        StringBuilder failedReasonBuilder = new StringBuilder();
        for (int i = 0; i < FAIL_REASONS.size(); i++) {
            long failedReasonKey = FAIL_REASONS.keyAt(i).longValue();
            if ((this.failReason & failedReasonKey) != 0) {
                failedReasonBuilder.append(FAIL_REASONS.valueAt(i));
                if (FAIL_REASONS.keyAt(i).longValue() == 8) {
                    failedReasonBuilder.append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(this.workingState);
                }
                failedReasonBuilder.append("|");
            }
        }
        if (!failedReasonBuilder.isEmpty() && failedReasonBuilder.lastIndexOf("|") == failedReasonBuilder.length() - 1) {
            failedReasonBuilder.deleteCharAt(failedReasonBuilder.length() - 1);
        }
        return failedReasonBuilder.toString();
    }

    public void setProcessName(String processName) {
        this.processName = processName;
    }

    /* renamed from: clone, reason: merged with bridge method [inline-methods] */
    public FrozenDataInfo m325clone() throws CloneNotSupportedException {
        try {
            super.clone();
        } catch (CloneNotSupportedException e) {
        }
        FrozenDataInfo info = new FrozenDataInfo(this.uid, this.pkgName, this.caller, this.state);
        info.unfrozenReason = this.unfrozenReason;
        info.failReason = this.failReason;
        info.workingState = this.workingState;
        info.setAnrInfo(this.anrType, this.hasFgActivity, this.anrToThawTime, this.frozenDuration);
        info.processName = this.processName;
        return info;
    }
}
