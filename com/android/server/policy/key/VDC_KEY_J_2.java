package com.android.server.policy.key;

import android.os.Handler;
import android.os.SystemClock;
import android.util.SparseLongArray;
import android.view.KeyEvent;
import com.android.server.UiThread;
import com.vivo.common.utils.VLog;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.HashMap;

/* loaded from: classes.dex */
public class VDC_KEY_J_2 {
    private static final String EVENT_ID_COMBINATION = "F721|10005";
    private static final String EVENT_ID_DOUBLE_POWER = "F721|10003";
    private static final String EVENT_ID_SINGLE_PRESS_POWER = "F721|10002";
    private static final String EVENT_ID_SINGLE_PRESS_VOLUME = "F721|10004";
    private static final String EVENT_ID_TRIGGER_FUNCTION = "F721|10006";
    private static final String INPUT_MANAGER_MODULE_NAME = "F721";
    private static final String TAG = "VDC_KEY_J_2";
    private static VDC_KEY_J_2 sInstance;
    private SingleKeyOp mSingleKeyOp = new SingleKeyOp();
    private DoubleKeyOp mPowerDoubleKeyOp = new DoubleKeyOp(26, 200);
    private CombinationKeyOp mCombinationKeyOp = new CombinationKeyOp();
    private Handler mHandler = new Handler(UiThread.get().getLooper());

    public static VDC_KEY_J_2 getInstance() {
        VDC_KEY_J_2 vdc_key_j_2;
        synchronized (VDC_KEY_J_2.class) {
            if (sInstance == null) {
                sInstance = new VDC_KEY_J_2();
            }
            vdc_key_j_2 = sInstance;
        }
        return vdc_key_j_2;
    }

    private VDC_KEY_J_2() {
    }

    public void interceptKey(KeyEvent keyEvent, boolean isScreenOn, String currentPkg) {
        int keyCode = keyEvent.getKeyCode();
        if (keyCode != 24 && keyCode != 25 && keyCode != 26) {
            return;
        }
        this.mPowerDoubleKeyOp.interceptKey(keyEvent, isScreenOn, currentPkg);
        this.mSingleKeyOp.interceptKey(keyEvent, isScreenOn, currentPkg);
        this.mCombinationKeyOp.interceptKey(keyEvent, isScreenOn, currentPkg);
    }

    private class SingleKeyOp {
        private String mCurrentPkg;
        private boolean mIsScreenOn;
        private boolean mKeyPowerPress;
        private boolean mKeyVolumeDownPress;
        private boolean mKeyVolumeUpPress;
        private boolean mStartRecord;

        private SingleKeyOp() {
            this.mKeyPowerPress = false;
            this.mKeyVolumeDownPress = false;
            this.mKeyVolumeUpPress = false;
            this.mStartRecord = false;
        }

        public void interceptKey(KeyEvent keyEvent, boolean isScreenOn, String currentPkg) {
            boolean down = keyEvent.getAction() == 0;
            int keyCode = keyEvent.getKeyCode();
            if (down) {
                if (!this.mKeyPowerPress && !this.mKeyVolumeDownPress && !this.mKeyVolumeUpPress) {
                    this.mIsScreenOn = isScreenOn;
                    this.mCurrentPkg = currentPkg;
                    this.mStartRecord = true;
                } else {
                    this.mStartRecord = false;
                }
                if (keyCode == 26) {
                    this.mKeyPowerPress = true;
                    return;
                } else if (keyCode == 25) {
                    this.mKeyVolumeDownPress = true;
                    return;
                } else {
                    if (keyCode == 24) {
                        this.mKeyVolumeUpPress = true;
                        return;
                    }
                    return;
                }
            }
            if (this.mStartRecord) {
                shouldReportWhenUp(keyEvent);
                this.mStartRecord = false;
            }
            if (keyCode == 26) {
                this.mKeyPowerPress = false;
            } else if (keyCode == 25) {
                this.mKeyVolumeDownPress = false;
            } else if (keyCode == 24) {
                this.mKeyVolumeUpPress = false;
            }
        }

        private void shouldReportWhenUp(KeyEvent keyEvent) {
            String str;
            long eventTime = keyEvent.getEventTime() - keyEvent.getDownTime();
            HashMap map = new HashMap();
            map.put("screen_state", String.valueOf(this.mIsScreenOn ? 1 : 0));
            map.put("apk", this.mCurrentPkg);
            map.put("trigger_time", String.valueOf(eventTime));
            if (this.mKeyVolumeDownPress || this.mKeyVolumeUpPress) {
                map.put("button", String.valueOf(!this.mKeyVolumeDownPress ? 1 : 0));
            }
            if (this.mKeyPowerPress) {
                str = VDC_KEY_J_2.EVENT_ID_SINGLE_PRESS_POWER;
            } else if (!this.mKeyVolumeUpPress && !this.mKeyVolumeDownPress) {
                str = "";
            } else {
                str = VDC_KEY_J_2.EVENT_ID_SINGLE_PRESS_VOLUME;
            }
            try {
                EventTransfer.getInstance().singleEvent(VDC_KEY_J_2.INPUT_MANAGER_MODULE_NAME, str, System.currentTimeMillis(), 0L, map);
            } catch (Exception e) {
                VLog.e(VDC_KEY_J_2.TAG, "report event exception", e);
            }
        }
    }

    private class DoubleKeyOp {
        private String mCurrentPkg;
        final int mDetectKeyCode;
        private long mFirstDownTime;
        private boolean mIsScreenOn;
        private int mKeyPressCount;
        final long mMultiPressTimeOut;
        private long mSecondDownTime;
        private Runnable mTimeoutRunnable = new Runnable() { // from class: com.android.server.policy.key.VDC_KEY_J_2.DoubleKeyOp.1
            @Override // java.lang.Runnable
            public void run() {
                if (DoubleKeyOp.this.mKeyPressCount == 2) {
                    DoubleKeyOp.this.reportEvent();
                }
                DoubleKeyOp.this.reset();
            }
        };

        public DoubleKeyOp(int detectKeyCode, long multiPressTimeOut) {
            this.mKeyPressCount = 0;
            this.mDetectKeyCode = detectKeyCode;
            this.mMultiPressTimeOut = multiPressTimeOut;
            this.mKeyPressCount = 0;
        }

        public void interceptKey(KeyEvent keyEvent, boolean isScreenOn, String currentPkg) {
            boolean down = keyEvent.getAction() == 0;
            int keyCode = keyEvent.getKeyCode();
            if (down) {
                if (keyCode == this.mDetectKeyCode) {
                    this.mKeyPressCount++;
                    if (this.mKeyPressCount == 1) {
                        this.mIsScreenOn = isScreenOn;
                        this.mCurrentPkg = currentPkg;
                        this.mFirstDownTime = keyEvent.getDownTime();
                        return;
                    } else {
                        if (this.mKeyPressCount == 2) {
                            this.mSecondDownTime = keyEvent.getDownTime();
                            return;
                        }
                        return;
                    }
                }
                reset();
                return;
            }
            VDC_KEY_J_2.this.mHandler.removeCallbacks(this.mTimeoutRunnable);
            VDC_KEY_J_2.this.mHandler.postDelayed(this.mTimeoutRunnable, this.mMultiPressTimeOut);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void reset() {
            this.mKeyPressCount = 0;
            VDC_KEY_J_2.this.mHandler.removeCallbacks(this.mTimeoutRunnable);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void reportEvent() {
            HashMap map = new HashMap();
            map.put("screen_state", String.valueOf(this.mIsScreenOn ? 1 : 0));
            map.put("apk", this.mCurrentPkg);
            map.put("interval", String.valueOf(this.mSecondDownTime - this.mFirstDownTime));
            try {
                EventTransfer.getInstance().singleEvent(VDC_KEY_J_2.INPUT_MANAGER_MODULE_NAME, VDC_KEY_J_2.EVENT_ID_DOUBLE_POWER, System.currentTimeMillis(), 0L, map);
            } catch (Exception e) {
                VLog.e(VDC_KEY_J_2.TAG, "report event exception", e);
            }
        }
    }

    private class CombinationKeyOp {
        private static final long CHECK_FORCE_REBOOT_TIMEOUT = 8000;
        private String mCurrentPkg;
        private boolean mIsScreenOn;
        private SparseLongArray mDownTimes = new SparseLongArray(3);
        private Runnable mCheckForceRebootRunnable = new Runnable() { // from class: com.android.server.policy.key.VDC_KEY_J_2.CombinationKeyOp.1
            @Override // java.lang.Runnable
            public void run() {
                synchronized (CombinationKeyOp.this) {
                    if (CombinationKeyOp.this.containsCombinationKey(26, 25)) {
                        CombinationKeyOp.this.reportEvent(SystemClock.uptimeMillis(), 2);
                        CombinationKeyOp.this.mDownTimes.clear();
                    }
                }
            }
        };

        public CombinationKeyOp() {
        }

        public synchronized void interceptKey(KeyEvent keyEvent, boolean isScreenOn, String currentPkg) {
            boolean down = keyEvent.getAction() == 0;
            int keyCode = keyEvent.getKeyCode();
            if (down) {
                if (this.mDownTimes.size() == 0) {
                    this.mIsScreenOn = isScreenOn;
                    this.mCurrentPkg = currentPkg;
                }
                this.mDownTimes.put(keyCode, keyEvent.getDownTime());
                if (containsCombinationKey(26, 25)) {
                    VDC_KEY_J_2.this.mHandler.removeCallbacks(this.mCheckForceRebootRunnable);
                    VDC_KEY_J_2.this.mHandler.postDelayed(this.mCheckForceRebootRunnable, CHECK_FORCE_REBOOT_TIMEOUT);
                }
            } else {
                if (this.mDownTimes.size() == 2 || this.mDownTimes.size() == 3) {
                    reportEvent(keyEvent.getEventTime(), -1);
                    this.mDownTimes.clear();
                }
                this.mDownTimes.delete(keyCode);
                if (keyCode == 26 || keyCode == 24) {
                    VDC_KEY_J_2.this.mHandler.removeCallbacks(this.mCheckForceRebootRunnable);
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void reportEvent(long j, int i) {
            long maxDownTime = j - getMaxDownTime();
            if (i < 0) {
                if (this.mDownTimes.size() == 2) {
                    if (!containsCombinationKey(26, 24)) {
                        if (containsCombinationKey(26, 25)) {
                            i = 2;
                        } else if (containsCombinationKey(25, 24)) {
                            i = 4;
                        }
                    } else {
                        i = 1;
                    }
                } else if (this.mDownTimes.size() == 3) {
                    i = 3;
                }
            }
            HashMap map = new HashMap();
            map.put("screen_state", String.valueOf(this.mIsScreenOn ? 1 : 0));
            map.put("apk", this.mCurrentPkg);
            map.put("trigger_time", String.valueOf(maxDownTime));
            map.put("compound", String.valueOf(i));
            try {
                EventTransfer.getInstance().singleEvent(VDC_KEY_J_2.INPUT_MANAGER_MODULE_NAME, VDC_KEY_J_2.EVENT_ID_COMBINATION, System.currentTimeMillis(), 0L, map);
            } catch (Exception e) {
                VLog.e(VDC_KEY_J_2.TAG, "report event exception", e);
            }
        }

        private long getMaxDownTime() {
            long max = 0;
            for (int i = 0; i < this.mDownTimes.size(); i++) {
                max = Math.max(max, this.mDownTimes.valueAt(i));
            }
            return max;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public boolean containsCombinationKey(int expectKeyCode1, int expectKeyCode2) {
            return (this.mDownTimes.get(expectKeyCode1) == 0 || this.mDownTimes.get(expectKeyCode2) == 0) ? false : true;
        }
    }

    public static void VDC_KEY_FUNCTION(int function) {
        HashMap<String, String> params = new HashMap<>();
        params.put("function", String.valueOf(function));
        try {
            EventTransfer.getInstance().singleEvent(INPUT_MANAGER_MODULE_NAME, EVENT_ID_TRIGGER_FUNCTION, System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            VLog.e(TAG, "report event exception", e);
        }
    }
}
