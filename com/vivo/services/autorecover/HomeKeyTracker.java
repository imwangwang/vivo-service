package com.vivo.services.autorecover;

import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.text.TextUtils;
import com.vivo.sars.InteractHistory;
import java.io.PrintWriter;
import java.util.LinkedList;

/* loaded from: classes.dex */
public class HomeKeyTracker {
    private static final int DEFAULT_MESSAGE_TIMEOUT = 1000;
    public static final String INTERCEPT_REASON_UNKNOWN = "UNKNOWN";
    private static final int MAX_HISTORY_COUNT = 3;
    private static final int MSG_CHECK_TIMEOUT = 1;
    private static final long PANIC_TIME_THRESHOLD = 3000;
    public static final int STATE_HOME_NOT_STARTED = 0;
    public static final int STATE_HOME_ON_TOP = 3;
    public static final int STATE_HOME_RESUME = 2;
    public static final int STATE_HOME_STARTED = 1;
    private static HomeKeyTracker sInstance;
    private OnTrackEndCallback mOnTrackEndCallback;
    private boolean mTracking;
    private HomeKeyResult mCurrentHomeKeyResult = null;
    private final LinkedList<HomeKeyResult> mHistory = new LinkedList<>();
    private final InteractHistory mHomeKeyHistory = new InteractHistory(PanicChecker.MAX_INPUT_HISTORY_COUNT / 2, PanicChecker.INPUT_WAIT_FOR_DRAW_TIME_THRESHOLD);
    private final HomeKeyTrackerHandler mHandler = new HomeKeyTrackerHandler(SarsThread.getHandler().getLooper());

    interface OnTrackEndCallback {
        void onHomeKeyTrackEnd(boolean z, boolean z2, String str);
    }

    private HomeKeyTracker() {
    }

    private class HomeKeyTrackerHandler extends Handler {
        public HomeKeyTrackerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            if (msg.what == 1) {
                HomeKeyTracker.this.stopTrack();
            }
        }
    }

    public static HomeKeyTracker getInstance() {
        HomeKeyTracker homeKeyTracker;
        synchronized (HomeKeyTracker.class) {
            if (sInstance == null) {
                sInstance = new HomeKeyTracker();
            }
            homeKeyTracker = sInstance;
        }
        return homeKeyTracker;
    }

    public void startTrack() {
        synchronized (HomeKeyTracker.class) {
            this.mHomeKeyHistory.addHistory(SystemClock.elapsedRealtime());
            if (!this.mTracking) {
                this.mTracking = true;
                this.mCurrentHomeKeyResult = new HomeKeyResult();
                this.mHandler.sendEmptyMessageDelayed(1, 1000L);
            }
        }
    }

    public void stopTrack() {
        synchronized (HomeKeyTracker.class) {
            this.mTracking = false;
            this.mHandler.removeMessages(1);
            if (this.mHistory.size() >= 3) {
                this.mHistory.remove(0);
            }
            this.mHistory.add(this.mCurrentHomeKeyResult);
            if (this.mOnTrackEndCallback != null) {
                this.mOnTrackEndCallback.onHomeKeyTrackEnd(this.mHomeKeyHistory.isPanic(), isPanicByIntercept(), getInterceptReason());
            }
        }
    }

    public boolean isPanicByIntercept() {
        synchronized (HomeKeyTracker.class) {
            if (this.mHistory.getLast() != null && this.mHistory.getLast().mState == 0) {
                boolean isFrequetlyEnough = this.mHistory.size() == 3 && this.mHistory.getLast().mTrackTime - this.mHistory.getFirst().mTrackTime < PANIC_TIME_THRESHOLD;
                if (!isFrequetlyEnough) {
                    return false;
                }
                boolean isSameReasonAndSameState = true;
                int state = this.mHistory.getFirst().getState();
                String interceptReason = this.mHistory.getFirst().getInterceptReason();
                for (int i = 1; i < this.mHistory.size(); i++) {
                    if (state != this.mHistory.get(i).getState() || !TextUtils.equals(interceptReason, this.mHistory.get(i).getInterceptReason())) {
                        isSameReasonAndSameState = false;
                    }
                }
                return isSameReasonAndSameState;
            }
            return false;
        }
    }

    public boolean isPanic(long now) {
        boolean zIsPanic;
        synchronized (HomeKeyTracker.class) {
            zIsPanic = this.mHomeKeyHistory.isPanic(now);
        }
        return zIsPanic;
    }

    public void setInterceptReason(String reason) {
        synchronized (HomeKeyTracker.class) {
            if (this.mTracking) {
                ensureCurrentHomeKeyResult();
                this.mCurrentHomeKeyResult.setInterceptReason(reason);
                stopTrack();
            }
        }
    }

    public void setState(int state) {
        synchronized (HomeKeyTracker.class) {
            if (this.mTracking) {
                ensureCurrentHomeKeyResult();
                this.mCurrentHomeKeyResult.setState(state);
                stopTrack();
            }
        }
    }

    public String getInterceptReason() {
        String interceptReason;
        synchronized (HomeKeyTracker.class) {
            interceptReason = this.mHistory.getLast() != null ? this.mHistory.getLast().getInterceptReason() : INTERCEPT_REASON_UNKNOWN;
        }
        return interceptReason;
    }

    public int getState() {
        int state;
        synchronized (HomeKeyTracker.class) {
            state = this.mHistory.getLast() != null ? this.mHistory.getLast().getState() : 0;
        }
        return state;
    }

    private void ensureCurrentHomeKeyResult() {
        if (this.mCurrentHomeKeyResult == null) {
            this.mCurrentHomeKeyResult = new HomeKeyResult();
        }
    }

    public void setOnTrackEndCallback(OnTrackEndCallback onTrackEndCallback) {
        synchronized (HomeKeyTracker.class) {
            this.mOnTrackEndCallback = onTrackEndCallback;
        }
    }

    static class HomeKeyResult {
        private String mInterceptReason = HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
        private int mState = 0;
        private final long mTrackTime = SystemClock.elapsedRealtime();

        public void setInterceptReason(String reason) {
            this.mInterceptReason = reason;
        }

        public void setState(int state) {
            this.mState = state;
        }

        public String getInterceptReason() {
            return this.mInterceptReason;
        }

        public int getState() {
            return this.mState;
        }

        public long getTrackTime() {
            return this.mTrackTime;
        }

        public String toString() {
            return "HomeKeyResult{mInterceptReason='" + this.mInterceptReason + "', mState=" + this.mState + ", mTrackTime=" + this.mTrackTime + '}';
        }
    }

    public void dump(String tag, String prefix, PrintWriter pw) {
        pw.println(prefix + tag);
        String newPrefix = prefix + "  ";
        synchronized (HomeKeyTracker.class) {
            pw.println(newPrefix + "mCurrentHomeKeyResult = " + this.mCurrentHomeKeyResult);
            for (int i = 0; i < this.mHistory.size(); i++) {
                pw.println(newPrefix + this.mHistory.get(i));
            }
            this.mHomeKeyHistory.dump("HomeKeyHistory:", prefix, pw);
        }
    }
}
