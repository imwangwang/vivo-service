package com.vivo.services.touchscreen.touchvcd.jump;

import android.os.SystemProperties;
import android.util.Pools;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.touchscreen.touchvcd.VtsVcdTouchList;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;

/* loaded from: classes.dex */
public class AutoTouchDetection {
    private static final int DOWN = 1;
    private static final int DOWN_UP_TIME_MIN_COUNT = 5;
    private static final int DOWN_UP_TOUCH_RANGE = 50;
    private static final int FAST_DOWN_UP = 0;
    private static final int FAST_Down_UP_LIMIT = 20;
    private static final int FINGER_MAX = 10;
    private static final int FW_QUEUE_SIZE = 20;
    private static final int POINT_NUM_MIN = 20;
    private static final int SINGLE_POINT = 1;
    private static final int SINGLE_TOUCH_COUNT_MAX = 10;
    private static final int SINGLE_TOUCH_RANGE = 12;
    private static final int SIZE_MIN = 10;
    private static final int TOUCH_COUNT_MAX = 5;
    private static final int UP = 0;
    private int mFastDownUpNum;
    private int mSingleTouchCount;
    private static int mDownUpTimeMax = 60000000;
    private static int mUpDownTimeMax = 1500000000;
    private static int mAvgDownUpTime = 35000000;
    private static int mAvgUpDownTime = 450000000;
    private static int mDownUpTimeMin = 20000000;
    private boolean[] mIsMove = new boolean[10];
    private int[] mLastAction = new int[10];
    private long[] mLastKt = new long[10];
    private int[] mLastX = new int[10];
    private int[] mLastY = new int[10];
    private long mLastDownKt = 0;
    private VtsVcdTouchList<Point> mFastDownUpQueue = new VtsVcdTouchList<>(20);
    private long mAutoTouchNum = 0;
    private boolean mSmallPress = false;
    private int mTouchCount = 1;
    private boolean mContinueTouch = false;
    private int[] mSingleTouchRangeX = new int[10];
    private int[] mSingleTouchRangeY = new int[10];
    private Point mPoint = Point.obtain(-1, -1, -1, -1, -1, -1, -1, -1, -1, -1);
    private Point mSingleDownPoint = Point.obtain(-1, -1, -1, -1, -1, -1, -1, -1, -1, -1);
    private ArrayList<Point> mSinglePoints = new ArrayList<>();
    private ArrayList<Long> mDownUpTimeInterval = new ArrayList<>();
    private ArrayList<Long> mUpDownTimeInterval = new ArrayList<>();

    public AutoTouchDetection() {
        if (SystemProperties.get("sys.touch.jumppoint.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes")) {
            mDownUpTimeMax = 1000000000;
            mUpDownTimeMax = 1500000000;
            mAvgDownUpTime = 1000000000;
            mAvgUpDownTime = 1000000000;
            mDownUpTimeMin = 1000000000;
        }
    }

    private boolean inFastTouchRange(int x, int y, Point p) {
        if (x >= p.mX - 50 && x < p.mX + 50 && y >= p.mY - 50 && y < p.mY + 50) {
            return true;
        }
        return false;
    }

    private void pointBackup(int id, int action, long kt, int x, int y) {
        this.mLastAction[id] = action;
        this.mLastKt[id] = kt;
        this.mLastX[id] = x;
        this.mLastY[id] = y;
    }

    private void reportAutoTouchEvent(int event) {
    }

    void fastHistoryClear() {
        for (int i = 0; i < this.mFastDownUpQueue.size(); i++) {
            this.mFastDownUpQueue.get(i).recycle();
        }
        this.mFastDownUpQueue.clear();
        this.mFastDownUpNum = 0;
    }

    public void addQueue(VtsVcdTouchList<Point> queue, long kt, int id, int action, int x, int y, int size, int nodesNum, int frameSize, int diffMax, int touchType) {
        if (queue.isFull()) {
            queue.get(0).recycle();
            queue.remove(0);
        }
        queue.add(Point.obtain(kt, id, action, x, y, size, nodesNum, frameSize, diffMax, touchType));
    }

    private boolean fastDownUpTouchJudge() {
        int i;
        int id;
        Point point0;
        int y;
        int x;
        Point point02;
        long kt = this.mPoint.mKt;
        int id2 = this.mPoint.mId;
        int action = this.mPoint.mAction;
        int x2 = this.mPoint.mX;
        int y2 = this.mPoint.mY;
        int size = this.mPoint.mSize;
        int diffMax = this.mPoint.mDiffMax;
        int touchType = this.mPoint.mTouchType;
        boolean trigger = false;
        Point point03 = this.mPoint;
        switch (action) {
            case 0:
                int id3 = id2;
                if (this.mFastDownUpQueue.size() == 0) {
                    return false;
                }
                i = 0;
                int i2 = 0;
                Point point04 = point03;
                while (true) {
                    if (i2 < this.mFastDownUpQueue.size()) {
                        point04 = this.mFastDownUpQueue.get((-i2) - 1);
                        id = id3;
                        if (point04.mId != id || point04.mAction != 1) {
                            i2++;
                            id3 = id;
                        } else {
                            point0 = point04;
                        }
                    } else {
                        id = id3;
                        point0 = point04;
                    }
                }
                if (i2 != this.mFastDownUpQueue.size()) {
                    if (kt - point0.mKt < mDownUpTimeMax) {
                        addQueue(this.mFastDownUpQueue, kt, id, action, x2, y2, size, 0, 0, diffMax, touchType);
                        this.mFastDownUpNum++;
                    } else {
                        fastHistoryClear();
                    }
                    break;
                } else {
                    return false;
                }
                break;
            case 1:
                if (this.mFastDownUpQueue.size() != 0) {
                    int y3 = y2;
                    int x3 = x2;
                    int i3 = 0;
                    while (true) {
                        if (i3 < this.mFastDownUpQueue.size()) {
                            point03 = this.mFastDownUpQueue.get((-i3) - 1);
                            if (point03.mKt == kt) {
                                y = y3;
                                x = x3;
                            } else {
                                y = y3;
                                x = x3;
                                if (inFastTouchRange(x, y, point03) && point03.mAction == 0) {
                                    point02 = point03;
                                }
                            }
                            i3++;
                            y3 = y;
                            x3 = x;
                        } else {
                            y = y3;
                            x = x3;
                            point02 = point03;
                        }
                    }
                    if (i3 != this.mFastDownUpQueue.size()) {
                        if (kt - point02.mKt < mUpDownTimeMax) {
                            addQueue(this.mFastDownUpQueue, kt, id2, action, x, y, size, 0, 0, diffMax, touchType);
                            this.mFastDownUpNum++;
                        } else {
                            fastHistoryClear();
                        }
                        i = 0;
                        break;
                    } else {
                        return false;
                    }
                } else {
                    if (kt - this.mLastKt[id2] < mUpDownTimeMax) {
                        addQueue(this.mFastDownUpQueue, kt, id2, action, x2, y2, size, 0, 0, diffMax, touchType);
                        this.mFastDownUpNum++;
                        return false;
                    }
                    return false;
                }
                break;
            default:
                i = 0;
                break;
        }
        if (this.mFastDownUpNum >= 20) {
            if (checkFastDownUpTimeInterval()) {
                trigger = true;
            }
            this.mFastDownUpNum = i;
        }
        return trigger;
    }

    private boolean checkFastDownUpTimeInterval() {
        long totalDownUpInterval = 0;
        long totalUpDownInterval = 0;
        int DownUpIntervalMinCount = 0;
        for (int i = 1; i < this.mFastDownUpQueue.size(); i++) {
            long diffkt = this.mFastDownUpQueue.get(i).mKt - this.mFastDownUpQueue.get(i - 1).mKt;
            if (i % 2 == 0) {
                this.mUpDownTimeInterval.add(Long.valueOf(diffkt));
            } else {
                this.mDownUpTimeInterval.add(Long.valueOf(diffkt));
            }
        }
        Iterator<Long> it = this.mDownUpTimeInterval.iterator();
        while (it.hasNext()) {
            long interval = it.next().longValue();
            totalDownUpInterval += interval;
            if (interval < mDownUpTimeMin) {
                DownUpIntervalMinCount++;
            }
        }
        Iterator<Long> it2 = this.mUpDownTimeInterval.iterator();
        while (it2.hasNext()) {
            totalUpDownInterval += it2.next().longValue();
        }
        long avgDownUpInterval = totalDownUpInterval / this.mDownUpTimeInterval.size();
        long avgUpDownInterval = totalUpDownInterval / this.mUpDownTimeInterval.size();
        this.mDownUpTimeInterval.clear();
        this.mUpDownTimeInterval.clear();
        return avgDownUpInterval <= ((long) mAvgDownUpTime) && avgUpDownInterval <= ((long) mAvgUpDownTime) && DownUpIntervalMinCount >= 5;
    }

    private boolean inSingleTouchRange(int x, int y) {
        for (int i = 0; i < this.mSingleTouchCount; i++) {
            if (x >= this.mSingleTouchRangeX[i] - 12 && x < this.mSingleTouchRangeX[i] + 12 && y >= this.mSingleTouchRangeY[i] - 12 && y < this.mSingleTouchRangeY[i] + 12) {
                return true;
            }
        }
        return false;
    }

    void singleHistoryClear() {
        for (int i = 0; i < this.mSinglePoints.size(); i++) {
            this.mSinglePoints.get(i).recycle();
        }
        this.mSingleTouchCount = 0;
        this.mSinglePoints.clear();
    }

    public boolean singlePointTouchJudge() {
        boolean z;
        boolean z2;
        int i;
        long kt = this.mPoint.mKt;
        int id = this.mPoint.mId;
        int action = this.mPoint.mAction;
        int x = this.mPoint.mX;
        int y = this.mPoint.mY;
        int size = this.mPoint.mSize;
        int nodesNum = this.mPoint.mNodesNum;
        int frameSize = this.mPoint.mFrameSize;
        int diffMax = this.mPoint.mDiffMax;
        int touchType = this.mPoint.mTouchType;
        if (size == 0) {
            return false;
        }
        switch (action) {
            case 0:
                z = true;
                z2 = false;
                if (this.mSmallPress && this.mContinueTouch) {
                    i = 10;
                    if (this.mSingleTouchCount < 10) {
                        this.mSingleTouchRangeX[this.mSingleTouchCount] = x;
                        this.mSingleTouchRangeY[this.mSingleTouchCount] = y;
                        this.mSingleTouchCount++;
                        this.mSmallPress = false;
                        this.mContinueTouch = false;
                        this.mSinglePoints.add(this.mSingleDownPoint);
                        break;
                    }
                } else {
                    i = 10;
                    break;
                }
                break;
            case 1:
                if (size >= 10) {
                    z = true;
                    if (!inSingleTouchRange(x, y)) {
                        z2 = false;
                        i = 10;
                        break;
                    } else {
                        z2 = false;
                        this.mSmallPress = false;
                        this.mTouchCount = 1;
                        this.mContinueTouch = false;
                        i = 10;
                        break;
                    }
                } else {
                    this.mSmallPress = true;
                    int i2 = 0;
                    while (true) {
                        if (i2 < 10) {
                            if (this.mLastX[i2] == x && this.mLastY[i2] == y) {
                                this.mTouchCount++;
                            } else {
                                i2++;
                            }
                        }
                    }
                    if (i2 == 10) {
                        this.mTouchCount = 1;
                        z = true;
                        i = 10;
                        z2 = false;
                        break;
                    } else if (this.mTouchCount < 5) {
                        z = true;
                        z2 = false;
                        i = 10;
                        break;
                    } else {
                        z = true;
                        this.mSingleDownPoint = Point.obtain(kt, id, action, x, y, size, nodesNum, frameSize, diffMax, touchType);
                        this.mContinueTouch = true;
                        this.mTouchCount = 1;
                        z2 = false;
                        i = 10;
                        break;
                    }
                }
                break;
            default:
                z = true;
                i = 10;
                z2 = false;
                break;
        }
        if (this.mSingleTouchCount >= i) {
            return z;
        }
        return z2;
    }

    public int autoTouchDetect(long kt, int id, int action, int x, int y, int size, int nodesNum, int frameSize, int diffMax, int touchType) {
        if (id >= 10 || id < 0) {
            return -1;
        }
        if (this.mLastKt[id] == 0) {
            pointBackup(id, action, kt, x, y);
            return -1;
        }
        if (this.mLastAction[id] == 1 && action == 1) {
            this.mIsMove[id] = true;
            return -1;
        }
        if (this.mIsMove[id] && action == 0) {
            this.mIsMove[id] = false;
            this.mLastKt[id] = 0;
            return -1;
        }
        this.mPoint.mKt = kt;
        if (action == 1) {
            this.mLastDownKt = kt;
        }
        this.mPoint.mId = id;
        this.mPoint.mAction = action;
        this.mPoint.mX = x;
        this.mPoint.mY = y;
        this.mPoint.mSize = size;
        this.mPoint.mNodesNum = nodesNum;
        this.mPoint.mFrameSize = frameSize;
        this.mPoint.mDiffMax = diffMax;
        this.mPoint.mTouchType = touchType;
        int type = fastDownUpTouchJudge() ? 0 : -1;
        if (singlePointTouchJudge()) {
            type = 1;
        }
        pointBackup(id, action, kt, x, y);
        return type;
    }

    static class Point {
        private static final Pools.SynchronizedPool<Point> sPool = new Pools.SynchronizedPool<>(5);
        private int mAction;
        private int mDiffMax;
        private int mFrameSize;
        private int mId;
        private long mKt;
        private int mNodesNum;
        private int mSize;
        private int mTouchType;
        private int mX;
        private int mY;

        private Point() {
        }

        public void initlize(long kt, int id, int action, int x, int y, int size, int nodesNum, int frameSize, int diffMax, int touchType) {
            this.mKt = kt;
            this.mId = id;
            this.mAction = action;
            this.mX = x;
            this.mY = y;
            this.mSize = size;
            this.mNodesNum = nodesNum;
            this.mFrameSize = frameSize;
            this.mDiffMax = diffMax;
            this.mTouchType = touchType;
        }

        public static Point obtain(long kt, int id, int action, int x, int y, int size, int nodesNum, int frameSize, int diffMax, int touchType) {
            Point cache = (Point) sPool.acquire();
            if (cache == null) {
                cache = new Point();
            }
            cache.initlize(kt, id, action, x, y, size, nodesNum, frameSize, diffMax, touchType);
            return cache;
        }

        public void recycle() {
            clear();
            sPool.release(this);
        }

        private void clear() {
            this.mKt = -1L;
            this.mId = -1;
            this.mAction = -1;
            this.mX = -1;
            this.mY = -1;
            this.mSize = -1;
            this.mNodesNum = -1;
            this.mFrameSize = -1;
            this.mDiffMax = -1;
            this.mTouchType = -1;
        }
    }

    public long getLastDownKt() {
        return this.mLastDownKt;
    }

    public String getHistoryKt(int type) {
        StringBuilder result = new StringBuilder("{");
        if (type == 0) {
            for (int i = 0; i < this.mFastDownUpQueue.size(); i++) {
                Point p = this.mFastDownUpQueue.get(i);
                result.append(p.mKt).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        } else if (type == 1) {
            for (int i2 = 0; i2 < this.mSingleTouchCount; i2++) {
                Point p2 = this.mSinglePoints.get(i2);
                result.append(p2.mKt).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        }
        result.append("}");
        return result.toString();
    }

    public String getHistoryAction(int type) {
        StringBuilder result = new StringBuilder("{");
        if (type == 0) {
            for (int i = 0; i < this.mFastDownUpQueue.size(); i++) {
                Point p = this.mFastDownUpQueue.get(i);
                result.append(p.mAction).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        } else if (type == 1) {
            for (int i2 = 0; i2 < this.mSingleTouchCount; i2++) {
                Point p2 = this.mSinglePoints.get(i2);
                result.append(p2.mAction).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        }
        result.append("}");
        return result.toString();
    }

    public String getHistoryId(int type) {
        StringBuilder result = new StringBuilder("{");
        if (type == 0) {
            for (int i = 0; i < this.mFastDownUpQueue.size(); i++) {
                Point p = this.mFastDownUpQueue.get(i);
                result.append(p.mId).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        } else if (type == 1) {
            for (int i2 = 0; i2 < this.mSingleTouchCount; i2++) {
                Point p2 = this.mSinglePoints.get(i2);
                result.append(p2.mId).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        }
        result.append("}");
        return result.toString();
    }

    public int getEdgeJumpPointCount(int type) {
        int count = 0;
        if (type == 0) {
            for (int i = 0; i < this.mFastDownUpQueue.size(); i++) {
                Point p = this.mFastDownUpQueue.get(i);
                if (p.mTouchType == 1) {
                    count++;
                }
            }
        } else if (type == 1) {
            for (int i2 = 0; i2 < this.mSingleTouchCount; i2++) {
                Point p2 = this.mSinglePoints.get(i2);
                if (p2.mTouchType == 1) {
                    count++;
                }
            }
        }
        return count;
    }

    public String getHistoryX(int type) {
        StringBuilder result = new StringBuilder("{");
        if (type == 0) {
            for (int i = 0; i < this.mFastDownUpQueue.size(); i++) {
                Point p = this.mFastDownUpQueue.get(i);
                result.append(p.mX).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        } else if (type == 1) {
            for (int i2 = 0; i2 < this.mSingleTouchCount; i2++) {
                Point p2 = this.mSinglePoints.get(i2);
                result.append(p2.mX).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        }
        result.append("}");
        return result.toString();
    }

    public String getHistoryY(int type) {
        StringBuilder result = new StringBuilder("{");
        if (type == 0) {
            for (int i = 0; i < this.mFastDownUpQueue.size(); i++) {
                Point p = this.mFastDownUpQueue.get(i);
                result.append(p.mY).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        } else if (type == 1) {
            for (int i2 = 0; i2 < this.mSingleTouchCount; i2++) {
                Point p2 = this.mSinglePoints.get(i2);
                result.append(p2.mY).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        }
        result.append("}");
        return result.toString();
    }

    public String getHistorySize(int type) {
        StringBuilder result = new StringBuilder("{");
        if (type == 0) {
            for (int i = 0; i < this.mFastDownUpQueue.size(); i++) {
                Point p = this.mFastDownUpQueue.get(i);
                result.append(p.mSize).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        } else if (type == 1) {
            for (int i2 = 0; i2 < this.mSingleTouchCount; i2++) {
                Point p2 = this.mSinglePoints.get(i2);
                result.append(p2.mSize).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        }
        result.append("}");
        return result.toString();
    }

    public String getHistoryAutoTouchNum(int type) {
        return this.mAutoTouchNum + "";
    }

    public void historyDataClear(int type) {
        if (type == 0) {
            fastHistoryClear();
        } else {
            singleHistoryClear();
        }
    }

    public String getHistoryDiffMax(int type) {
        StringBuilder result = new StringBuilder("{");
        if (type == 0) {
            for (int i = 0; i < this.mFastDownUpQueue.size(); i++) {
                Point p = this.mFastDownUpQueue.get(i);
                result.append(p.mDiffMax).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        } else if (type == 1) {
            for (int i2 = 0; i2 < this.mSingleTouchCount; i2++) {
                Point p2 = this.mSinglePoints.get(i2);
                result.append(p2.mDiffMax).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        }
        result.append("}");
        return result.toString();
    }

    public static void main(String[] args) throws IOException, NumberFormatException {
        BufferedReader in;
        try {
            BufferedReader in2 = new BufferedReader(new FileReader("log_file/auto_touch/down_up/auto_touch_log_down_up_TSXXFK-2021073000114_X60"));
            AutoTouchDetection atd = new AutoTouchDetection();
            while (true) {
                String str = in2.readLine();
                if (str != null) {
                    String[] nums = str.split(", ");
                    long kt = Long.parseLong(nums[0]);
                    int id = Integer.parseInt(nums[1]);
                    int action = Integer.parseInt(nums[2]);
                    int x = Integer.parseInt(nums[3]);
                    int y = Integer.parseInt(nums[4]);
                    int size = Integer.parseInt(nums[5]);
                    int result = atd.autoTouchDetect(kt, id, action, x, y, size, 0, 0, 0, -1);
                    if (result == -1) {
                        in = in2;
                    } else {
                        atd.reportAutoTouchEvent(result);
                        String skt = atd.getHistoryKt(result);
                        System.out.println(skt);
                        String ac = atd.getHistoryAction(result);
                        System.out.println(ac);
                        String xx = atd.getHistoryX(result);
                        System.out.println(xx);
                        String yy = atd.getHistoryY(result);
                        in = in2;
                        System.out.println(yy);
                        String sizes = atd.getHistorySize(result);
                        System.out.println(sizes);
                        atd.historyDataClear(result);
                    }
                    in2 = in;
                } else {
                    return;
                }
            }
        } catch (IOException e) {
        }
    }
}
