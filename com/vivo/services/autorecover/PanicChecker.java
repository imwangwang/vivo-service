package com.vivo.services.autorecover;

import android.graphics.RectF;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.GestureDetector;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.WindowManagerPolicyConstants;
import com.android.server.UiThread;
import com.vivo.common.utils.VLog;
import com.vivo.sars.InteractHistory;
import com.vivo.services.autorecover.HomeKeyTracker;
import java.io.PrintWriter;
import java.util.Iterator;
import java.util.LinkedList;

/* loaded from: classes.dex */
public class PanicChecker implements WindowManagerPolicyConstants.PointerEventListener, HomeKeyTracker.OnTrackEndCallback {
    public static final int FLAG_USER_PANIC_FREQUENTLY_BACK_KEY = 8;
    public static final int FLAG_USER_PANIC_FREQUENTLY_HOME_KEY = 4;
    public static final int FLAG_USER_PANIC_FREQUENTLY_MANUAL_KILLED = 32;
    public static final int FLAG_USER_PANIC_FREQUENTLY_POWER_KEY = 2;
    public static final int FLAG_USER_PANIC_FREQUENTLY_SWIPE_UP = 16;
    public static final int FLAG_USER_PANIC_FREQUENTLY_TOUCH = 1;
    private static final String PROPERTY_BOTTOM_BAR_LANDSCAPE_SIZE = "persist.vivo.bottom.bar.landscape.size";
    private static final String PROPERTY_BOTTOM_BAR_PORTRAIT_SIZE = "persist.vivo.bottom.bar.portrait.size";
    private final float mEdgeSize;
    private final GestureDetector mGestureDetector;
    private OnImportantUserInteractiveListener mOnImportantUserInteractiveListener;
    private int mRotation;
    private final int mScreenHeight;
    private final int mScreenWidth;
    private final SystemAutoRecoverService mService;
    private final float mSwipeUpFlingMinVelocity;
    private final float mSwipeUpHeightLandscape;
    private final float mSwipeUpHeightPortrait;
    private final float mSwipeUpMinDistance;
    public static final int MAX_INPUT_HISTORY_COUNT = SystemProperties.getInt("persist.vivo.sars.inputhistory", 10);
    public static final int INPUT_WAIT_FOR_DRAW_TIME_THRESHOLD = SystemProperties.getInt("persist.vivo.sars.inputtime", 5000);
    private static final int MANUAL_KILLED_INTERVAL_THRESHOLD = SystemProperties.getInt("persist.vivo.sars.killedinterval", 30000);
    private final Object mHistoryLock = new Object();
    private final LinkedList<TouchGesture> mTouchHistory = new LinkedList<>();
    private final InteractHistory mPowerHistory = new InteractHistory(MAX_INPUT_HISTORY_COUNT / 2, INPUT_WAIT_FOR_DRAW_TIME_THRESHOLD);
    private final InteractHistory mBackKeyHistory = new InteractHistory(MAX_INPUT_HISTORY_COUNT / 2, INPUT_WAIT_FOR_DRAW_TIME_THRESHOLD);
    private final InteractHistory mSwipeUpHistory = new InteractHistory(MAX_INPUT_HISTORY_COUNT / 2, INPUT_WAIT_FOR_DRAW_TIME_THRESHOLD);
    private final ArrayMap<String, ProcessManualKilledHistory> mManualKilledHistory = new ArrayMap<>();
    private boolean mMultiFingerTouched = false;
    private boolean mHomeKeyDowned = false;

    interface OnImportantUserInteractiveListener {
        void onSwipeUp(boolean z);

        void onTouchPanic();

        void onUserKill(int i, boolean z);

        void onUserPressBack(boolean z);

        void onUserPressHome(boolean z, boolean z2, String str);

        void onUserPressPower(boolean z);
    }

    public PanicChecker(SystemAutoRecoverService service) {
        this.mService = service;
        Display defaultDisplay = this.mService.getDisplay(0);
        this.mRotation = defaultDisplay.getRotation();
        DisplayMetrics displayMetrics = new DisplayMetrics();
        defaultDisplay.getRealMetrics(displayMetrics);
        float density = displayMetrics.density;
        this.mScreenWidth = displayMetrics.widthPixels;
        this.mScreenHeight = displayMetrics.heightPixels;
        this.mSwipeUpFlingMinVelocity = 300.0f * density;
        this.mSwipeUpMinDistance = 36.0f * density;
        this.mEdgeSize = 10.0f * density;
        this.mSwipeUpHeightPortrait = getBottomGestureBarPortraitSize() * density;
        this.mSwipeUpHeightLandscape = getBottomGestureBarLandscapeSize() * density;
        this.mGestureDetector = new GestureDetector(this.mService.getContext(), new SwipeUpGestureDetector(), UiThread.getHandler());
        HomeKeyTracker.getInstance().setOnTrackEndCallback(this);
    }

    public void reportImportantKey(KeyEvent event) {
        int keycode = event.getKeyCode();
        int action = event.getAction();
        long now = SystemClock.elapsedRealtime();
        switch (keycode) {
            case 3:
                if (1 == action) {
                    if (this.mHomeKeyDowned) {
                        HomeKeyTracker.getInstance().startTrack();
                    }
                    this.mHomeKeyDowned = false;
                    break;
                } else if (action == 0) {
                    this.mHomeKeyDowned = true;
                    break;
                }
                break;
            case 4:
                if (1 == action) {
                    this.mBackKeyHistory.addHistory(now);
                    if (this.mOnImportantUserInteractiveListener != null) {
                        this.mOnImportantUserInteractiveListener.onUserPressBack(this.mBackKeyHistory.isPanic());
                        break;
                    }
                }
                break;
            case 26:
                if (action == 0) {
                    this.mPowerHistory.addHistory(now);
                    if (this.mOnImportantUserInteractiveListener != null) {
                        this.mOnImportantUserInteractiveListener.onUserPressPower(this.mPowerHistory.isPanic());
                        break;
                    }
                }
                break;
            case 500:
                if (SystemAutoRecoverService.DEBUG) {
                    VLog.d(SystemAutoRecoverService.TAG, "KEYCODE_TS_LARGE_SUPPRESSION occurred, may be mistouch");
                }
                clearHistory(this.mTouchHistory);
                break;
        }
    }

    @Override // com.vivo.services.autorecover.HomeKeyTracker.OnTrackEndCallback
    public void onHomeKeyTrackEnd(boolean panic, boolean homeKeyIntercepted, String interceptReason) {
        if (this.mOnImportantUserInteractiveListener != null) {
            this.mOnImportantUserInteractiveListener.onUserPressHome(panic, homeKeyIntercepted, interceptReason);
        }
    }

    public void reportManualKilled(int pid, String processName, String description) {
        long now = SystemClock.elapsedRealtime();
        boolean panic = false;
        synchronized (this.mHistoryLock) {
            ProcessManualKilledHistory processKillHistory = this.mManualKilledHistory.get(processName);
            if (processKillHistory != null) {
                processKillHistory.add(new ManualKilledRecord(now, processName, description));
                panic = processKillHistory.isPanic();
            } else {
                if (this.mManualKilledHistory.size() >= MAX_INPUT_HISTORY_COUNT) {
                    this.mManualKilledHistory.removeAt(findEarliestHistoryIndex());
                }
                ProcessManualKilledHistory processKillHistory2 = new ProcessManualKilledHistory(processName);
                processKillHistory2.add(new ManualKilledRecord(now, processName, description));
                this.mManualKilledHistory.put(processName, processKillHistory2);
            }
        }
        if (this.mOnImportantUserInteractiveListener != null) {
            this.mOnImportantUserInteractiveListener.onUserKill(pid, panic);
        }
    }

    public boolean reconfirmForTouchPanic(long now) {
        boolean zIsUserPanicWithTouch;
        synchronized (this.mHistoryLock) {
            zIsUserPanicWithTouch = isUserPanicWithTouch(this.mTouchHistory, INPUT_WAIT_FOR_DRAW_TIME_THRESHOLD, MAX_INPUT_HISTORY_COUNT, now, true);
        }
        return zIsUserPanicWithTouch;
    }

    public void notifyRotationChange(int rotation) {
        if (rotation != this.mRotation) {
            this.mRotation = rotation;
        }
    }

    public String getUserPanicToString() {
        return userPanicFlagToString(getUserPanicFlag(null));
    }

    public int getUserPanicFlag(String packageName) {
        int userPanicFlag = 0;
        long now = SystemClock.elapsedRealtime();
        synchronized (this.mHistoryLock) {
            if (isUserPanicWithTouch(this.mTouchHistory, INPUT_WAIT_FOR_DRAW_TIME_THRESHOLD, MAX_INPUT_HISTORY_COUNT - 1, now)) {
                userPanicFlag = 0 | 1;
            }
            if (this.mPowerHistory.isPanic(now)) {
                userPanicFlag |= 2;
            }
            if (HomeKeyTracker.getInstance().isPanic(now)) {
                userPanicFlag |= 4;
            }
            if (this.mBackKeyHistory.isPanic(now)) {
                userPanicFlag |= 8;
            }
            if (this.mSwipeUpHistory.isPanic(now)) {
                userPanicFlag |= 16;
            }
            if (!TextUtils.isEmpty(packageName) && isUserPanicWithKilled(packageName, now)) {
                userPanicFlag |= 32;
            }
        }
        return userPanicFlag;
    }

    public static String userPanicFlagToString(int flag) {
        StringBuilder result = new StringBuilder();
        if ((flag & 1) != 0) {
            result.append("FREQUENTLY_TOUCH").append("|");
        }
        if ((flag & 2) != 0) {
            result.append("FREQUENTLY_POWER_KEY").append("|");
        }
        if ((flag & 4) != 0) {
            result.append("FREQUENTLY_HOME_KEY").append("|");
        }
        if ((flag & 8) != 0) {
            result.append("FREQUENTLY_BACK_KEY").append("|");
        }
        if ((flag & 16) != 0) {
            result.append("FREQUENTLY_SWIPE_UP").append("|");
        }
        if ((flag & 32) != 0) {
            result.append("FREQUENTLY_MANUAL_KILLED").append("|");
        }
        if (result.length() > 0) {
            result.deleteCharAt(result.length() - 1);
        }
        if (flag == 0) {
            result.append("NO_PANIC");
        }
        return result.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isUserPanicWithTouch(LinkedList<TouchGesture> history, long timeInterval, int historyCount, long now) {
        return isUserPanicWithTouch(history, timeInterval, historyCount, now, false);
    }

    private boolean isUserPanicWithTouch(LinkedList<TouchGesture> history, long timeInterval, int historyCount, long now, boolean strict) {
        boolean frequencyEnough = history.size() >= historyCount && history.getLast().mTime - history.get(history.size() - historyCount).mTime < timeInterval && now - history.getLast().mTime < timeInterval;
        if (strict) {
            boolean containFling = false;
            if (frequencyEnough) {
                Iterator<TouchGesture> it = history.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        break;
                    }
                    TouchGesture touchGesture = it.next();
                    if (touchGesture.mGesture == 2) {
                        containFling = true;
                        break;
                    }
                }
            }
            return frequencyEnough && containFling;
        }
        return frequencyEnough;
    }

    private boolean isUserPanicWithKilled(String packageName, long now) {
        for (int i = 0; i < this.mManualKilledHistory.size(); i++) {
            ProcessManualKilledHistory history = this.mManualKilledHistory.valueAt(i);
            if (history.mProcessName.contains(packageName) && history.mManualKilledHistory.size() >= 2 && now - history.mManualKilledHistory.getLast().mKilledTime < MANUAL_KILLED_INTERVAL_THRESHOLD && history.mManualKilledHistory.getLast().mKilledTime - history.mManualKilledHistory.getFirst().mKilledTime < MANUAL_KILLED_INTERVAL_THRESHOLD) {
                return true;
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public RectF getSwipeTouchRegion() {
        if (this.mRotation == 0 || this.mRotation == 2) {
            return new RectF(0.0f, this.mScreenHeight - this.mSwipeUpHeightPortrait, this.mScreenWidth, this.mScreenHeight);
        }
        return new RectF(0.0f, this.mScreenWidth - this.mSwipeUpHeightLandscape, this.mScreenHeight, this.mScreenWidth);
    }

    public void onPointerEvent(MotionEvent motionEvent) {
        int action = motionEvent.getAction();
        if (action == 0) {
            this.mMultiFingerTouched = false;
        }
        boolean pointerDown = (action & 255) == 5;
        int pointerCount = motionEvent.getPointerCount();
        if (pointerDown && pointerCount > 1) {
            this.mMultiFingerTouched = true;
        }
        this.mGestureDetector.onTouchEvent(motionEvent);
        if (pointerDown && pointerCount > 2) {
            clearHistory(this.mTouchHistory);
            if (SystemAutoRecoverService.DEBUG) {
                VLog.d(SystemAutoRecoverService.TAG, "There are " + pointerCount + " pointers, may be mistouch");
            }
        }
    }

    public void setOnSwipeUpListener(OnImportantUserInteractiveListener onImportantUserInteractiveListener) {
        this.mOnImportantUserInteractiveListener = onImportantUserInteractiveListener;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void insertTouchHistory(LinkedList<TouchGesture> history, TouchGesture touchGesture) {
        if (history.size() >= MAX_INPUT_HISTORY_COUNT) {
            history.remove(0);
        }
        history.add(touchGesture);
    }

    private void clearHistory(LinkedList<?> history) {
        synchronized (this.mHistoryLock) {
            history.clear();
        }
    }

    private static int getBottomGestureBarLandscapeSize() {
        return SystemProperties.getInt(PROPERTY_BOTTOM_BAR_LANDSCAPE_SIZE, 18);
    }

    private static int getBottomGestureBarPortraitSize() {
        return SystemProperties.getInt(PROPERTY_BOTTOM_BAR_PORTRAIT_SIZE, 14);
    }

    class SwipeUpGestureDetector extends GestureDetector.SimpleOnGestureListener {
        SwipeUpGestureDetector() {
        }

        @Override // android.view.GestureDetector.SimpleOnGestureListener, android.view.GestureDetector.OnGestureListener
        public boolean onFling(MotionEvent down, MotionEvent current, float velocityX, float velocityY) {
            boolean panic;
            if (down != null && current != null && !PanicChecker.this.mMultiFingerTouched) {
                boolean isFarEnough = Math.abs(current.getY() - down.getY()) > PanicChecker.this.mSwipeUpMinDistance || Math.abs(current.getX() - down.getX()) > PanicChecker.this.mSwipeUpMinDistance;
                long now = SystemClock.elapsedRealtime();
                if (isFarEnough) {
                    if (SystemAutoRecoverService.DEBUG) {
                        VLog.d(SystemAutoRecoverService.TAG, "Gesture: FLING");
                    }
                    synchronized (PanicChecker.this.mHistoryLock) {
                        PanicChecker.this.insertTouchHistory(PanicChecker.this.mTouchHistory, new TouchGesture(now, 2));
                        panic = PanicChecker.this.isUserPanicWithTouch(PanicChecker.this.mTouchHistory, PanicChecker.INPUT_WAIT_FOR_DRAW_TIME_THRESHOLD, PanicChecker.MAX_INPUT_HISTORY_COUNT, now);
                    }
                    if (panic && PanicChecker.this.mOnImportantUserInteractiveListener != null) {
                        PanicChecker.this.mOnImportantUserInteractiveListener.onTouchPanic();
                    }
                }
                if (PanicChecker.this.mService.isGestureMode() && PanicChecker.this.getSwipeTouchRegion().contains(down.getX(), down.getY()) && velocityY < 0.0f && Math.abs(velocityX) < Math.abs(velocityY) && Math.abs(velocityY) > PanicChecker.this.mSwipeUpFlingMinVelocity && Math.abs(current.getY() - down.getY()) > PanicChecker.this.mSwipeUpMinDistance) {
                    PanicChecker.this.mSwipeUpHistory.addHistory(now);
                    if (PanicChecker.this.mOnImportantUserInteractiveListener != null) {
                        PanicChecker.this.mOnImportantUserInteractiveListener.onSwipeUp(PanicChecker.this.mSwipeUpHistory.isPanic());
                    }
                }
            }
            return false;
        }

        @Override // android.view.GestureDetector.SimpleOnGestureListener, android.view.GestureDetector.OnGestureListener
        public boolean onSingleTapUp(MotionEvent e) {
            boolean panic;
            if (!PanicChecker.this.mMultiFingerTouched) {
                if (!isOnTheEdge(e)) {
                    if (SystemAutoRecoverService.DEBUG) {
                        VLog.d(SystemAutoRecoverService.TAG, "Gesture: TAP");
                    }
                    long now = SystemClock.elapsedRealtime();
                    synchronized (PanicChecker.this.mHistoryLock) {
                        PanicChecker.this.insertTouchHistory(PanicChecker.this.mTouchHistory, new TouchGesture(now, 1));
                        panic = PanicChecker.this.isUserPanicWithTouch(PanicChecker.this.mTouchHistory, PanicChecker.INPUT_WAIT_FOR_DRAW_TIME_THRESHOLD, PanicChecker.MAX_INPUT_HISTORY_COUNT, now);
                    }
                    if (panic && PanicChecker.this.mOnImportantUserInteractiveListener != null) {
                        PanicChecker.this.mOnImportantUserInteractiveListener.onTouchPanic();
                    }
                } else if (SystemAutoRecoverService.DEBUG) {
                    VLog.d(SystemAutoRecoverService.TAG, "Gesture: TAP on the edge!");
                }
            }
            return super.onSingleTapUp(e);
        }

        private boolean isOnTheEdge(MotionEvent event) {
            boolean isOnTheEdge = false;
            if (event.getX() < PanicChecker.this.mEdgeSize || event.getY() < PanicChecker.this.mEdgeSize) {
                isOnTheEdge = true;
            }
            if (PanicChecker.this.mRotation == 0 || PanicChecker.this.mRotation == 2) {
                if (event.getX() > PanicChecker.this.mScreenWidth - PanicChecker.this.mEdgeSize || event.getY() > PanicChecker.this.mScreenHeight - PanicChecker.this.mEdgeSize) {
                    return true;
                }
                return isOnTheEdge;
            }
            if (event.getX() > PanicChecker.this.mScreenHeight - PanicChecker.this.mEdgeSize || event.getY() > PanicChecker.this.mScreenWidth - PanicChecker.this.mEdgeSize) {
                return true;
            }
            return isOnTheEdge;
        }
    }

    public void dump(String prefix, PrintWriter pw) {
        pw.println(prefix + "PanicChecker");
        pw.println(prefix + "PanicState: " + getUserPanicToString());
        synchronized (this.mHistoryLock) {
            dumpHistory("TouchHistory:", prefix, pw, this.mTouchHistory);
            dumpManualKilledHistory(prefix, pw);
        }
        this.mPowerHistory.dump("PowerHistory:", prefix, pw);
        this.mBackKeyHistory.dump("BackKeyHistory:", prefix, pw);
        this.mSwipeUpHistory.dump("SwipeUpHistory:", prefix, pw);
        HomeKeyTracker.getInstance().dump("HomeKeyTracker:", prefix, pw);
    }

    private void dumpHistory(String tag, String prefix, PrintWriter pw, LinkedList<?> history) {
        if (!history.isEmpty()) {
            pw.println(prefix + tag);
            String prefix2 = prefix + "  ";
            for (int i = 0; i < history.size(); i++) {
                pw.println(prefix2 + history.get(i));
            }
        }
    }

    private void dumpManualKilledHistory(String prefix, PrintWriter pw) {
        if (!this.mManualKilledHistory.isEmpty()) {
            pw.println(prefix + "ManualKilledHistory:");
            for (int i = 0; i < this.mManualKilledHistory.size(); i++) {
                LinkedList<ManualKilledRecord> historyForProcess = this.mManualKilledHistory.valueAt(i).mManualKilledHistory;
                Iterator<ManualKilledRecord> it = historyForProcess.iterator();
                while (it.hasNext()) {
                    ManualKilledRecord record = it.next();
                    pw.println(prefix + record.toString());
                }
            }
        }
    }

    static final class ManualKilledRecord {
        String mDescription;
        long mKilledTime;
        String mProcessName;

        public ManualKilledRecord(long killedTime, String processName, String description) {
            this.mKilledTime = killedTime;
            this.mProcessName = processName;
            this.mDescription = description;
        }

        public String toString() {
            return "ManualKilledRecord{mKilledTime=" + this.mKilledTime + ", mProcessName='" + this.mProcessName + "', mDescription='" + this.mDescription + "'}";
        }
    }

    static final class ProcessManualKilledHistory {
        long mFirstKilledTIme;
        LinkedList<ManualKilledRecord> mManualKilledHistory = new LinkedList<>();
        String mProcessName;

        public ProcessManualKilledHistory(String processName) {
            this.mProcessName = processName;
        }

        public void add(ManualKilledRecord manualKilledRecord) {
            if (this.mManualKilledHistory.size() >= 2) {
                this.mManualKilledHistory.removeFirst();
            }
            this.mManualKilledHistory.add(manualKilledRecord);
            this.mFirstKilledTIme = this.mManualKilledHistory.getFirst().mKilledTime;
        }

        public boolean isPanic() {
            if (this.mManualKilledHistory.size() < 2 || this.mManualKilledHistory.getLast().mKilledTime - this.mManualKilledHistory.getFirst().mKilledTime > PanicChecker.MANUAL_KILLED_INTERVAL_THRESHOLD) {
                return false;
            }
            return true;
        }
    }

    private int findEarliestHistoryIndex() {
        int earliestHistoryIndex = 0;
        for (int i = 1; i < this.mManualKilledHistory.size(); i++) {
            ProcessManualKilledHistory history = this.mManualKilledHistory.valueAt(i);
            if (history.mFirstKilledTIme < this.mManualKilledHistory.valueAt(earliestHistoryIndex).mFirstKilledTIme) {
                earliestHistoryIndex = i;
            }
        }
        return earliestHistoryIndex;
    }

    public static final class ImportantUserInteractive {
        boolean mKeyIntercepted;
        String mKeyInterceptedReason;
        boolean mPanic;
        int mPid;
        int mType;

        public ImportantUserInteractive(int type, int pid, boolean panic) {
            this(type, pid, panic, false, null);
        }

        public ImportantUserInteractive(int type, int pid, boolean panic, boolean keyIntercepted, String interceptKeyReason) {
            this.mType = type;
            this.mPid = pid;
            this.mPanic = panic;
            this.mKeyIntercepted = keyIntercepted;
            this.mKeyInterceptedReason = interceptKeyReason;
        }

        public String toString() {
            return "ImportantUserInteractive{mType=" + this.mType + ", mPid=" + this.mPid + ", mPanic=" + this.mPanic + '}';
        }
    }

    public static final class TouchGesture {
        public static final int GESTURE_FLING = 2;
        public static final int GESTURE_TAP = 1;
        int mGesture;
        long mTime;

        public TouchGesture(long time, int gestureType) {
            this.mTime = time;
            this.mGesture = gestureType;
        }

        public static String gestureToString(int type) {
            switch (type) {
                case 1:
                    return "TAP";
                case 2:
                    return "FLING";
                default:
                    return "UNKOWN";
            }
        }

        public String toString() {
            return "TouchGesture{mTime=" + this.mTime + ", mGesture=" + gestureToString(this.mGesture) + '}';
        }
    }
}
