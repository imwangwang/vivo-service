package com.vivo.services.touchscreen.touchvcd.jitter;

import android.util.Pools;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.touchscreen.touchvcd.VtsVcdTouchList;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

/* loaded from: classes.dex */
public class Jitter {
    private static final int CALC_MAX = 100;
    private static final int FINGER_MAX = 10;
    private static final int POINT_COUNT = 20;
    private static final int PPI = 400;
    private static final int QUEUE_SIZE = 4;
    private static final double RATE_MAX = 0.5d;
    private static final int WINDOW = 3;
    private int[] mCalcCount;
    private int[] mDx;
    private int[] mDy;
    private int[] mJitterCount;
    private double[] mJittterRate;
    private VtsVcdTouchList<VtsVcdTouchList<Point>> mAq = new VtsVcdTouchList<>(10);
    private VtsVcdTouchList<VtsVcdTouchList<Point>> mPointQueue = new VtsVcdTouchList<>(10);
    private int mFigId = 0;
    int mBaseDx = 65535;
    int mBaseDy = 65535;

    public Jitter() {
        for (int i = 0; i < 10; i++) {
            this.mAq.add(new VtsVcdTouchList<>(4));
            this.mPointQueue.add(new VtsVcdTouchList<>(20));
        }
        this.mCalcCount = new int[10];
        this.mJitterCount = new int[10];
        this.mJittterRate = new double[10];
        this.mDx = new int[3];
        this.mDy = new int[3];
    }

    private boolean sliceJitterJudge(int index) {
        VtsVcdTouchList<Point> aq = this.mAq.get(index);
        if (!aq.isFull()) {
            return false;
        }
        for (int i = 0; i < 3; i++) {
            this.mDx[i] = aq.get((-i) - 1).mX - aq.get((-i) - 2).mX;
            this.mDy[i] = aq.get((-i) - 1).mY - aq.get((-i) - 2).mY;
        }
        if (this.mDx[0] > 0 && this.mDx[1] < 0 && this.mDx[2] > 0) {
            return true;
        }
        if (this.mDx[0] < 0 && this.mDx[1] > 0 && this.mDx[2] < 0) {
            return true;
        }
        if (this.mDy[0] <= 0 || this.mDy[1] >= 0 || this.mDy[2] <= 0) {
            return this.mDy[0] < 0 && this.mDy[1] > 0 && this.mDy[2] < 0;
        }
        return true;
    }

    public void addQueue(VtsVcdTouchList<Point> queue, long kt, int id, int x, int y, int size) {
        if (queue.isFull()) {
            queue.get(0).recycle();
            queue.remove(0);
        }
        queue.add(Point.obtain(kt, id, x, y, size));
    }

    public boolean jitterDetect(long kt, int id, int action, int x, int y, int size) {
        if (id < 0 || id >= 10) {
            return false;
        }
        if (action == 0) {
            this.mFigId = id;
            historyClear();
            return false;
        }
        addQueue(this.mAq.get(id), kt, id, x, y, size);
        addQueue(this.mPointQueue.get(id), kt, id, x, y, size);
        if (sliceJitterJudge(id)) {
            int[] iArr = this.mJitterCount;
            iArr[id] = iArr[id] + 1;
        }
        int[] iArr2 = this.mCalcCount;
        int i = iArr2[id] + 1;
        iArr2[id] = i;
        if (i == 100) {
            this.mJittterRate[id] = (this.mJitterCount[id] * 1.0d) / 100.0d;
            if (this.mJittterRate[id] > RATE_MAX) {
                this.mFigId = id;
                return true;
            }
        }
        return false;
    }

    public void historyClear() {
        this.mCalcCount[this.mFigId] = 0;
        this.mJitterCount[this.mFigId] = 0;
        for (int i = 0; i < this.mAq.get(this.mFigId).size(); i++) {
            this.mAq.get(this.mFigId).get(i).recycle();
        }
        this.mAq.get(this.mFigId).clear();
        for (int i2 = 0; i2 < this.mPointQueue.get(this.mFigId).size(); i2++) {
            this.mPointQueue.get(this.mFigId).get(i2).recycle();
        }
        this.mPointQueue.get(this.mFigId).clear();
    }

    public String getHistoryKt() {
        StringBuilder result = new StringBuilder("{");
        VtsVcdTouchList<Point> pointQueue = this.mPointQueue.get(this.mFigId);
        if (pointQueue.size() == 0) {
            return "";
        }
        for (int i = 0; i < pointQueue.size(); i++) {
            Point p = pointQueue.get(i);
            result.append(p.mKt).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        }
        result.append("}");
        return result.toString();
    }

    public String getHistoryX() {
        StringBuilder result = new StringBuilder("{");
        VtsVcdTouchList<Point> pointQueue = this.mPointQueue.get(this.mFigId);
        for (int i = 0; i < pointQueue.size(); i++) {
            Point p = pointQueue.get(i);
            result.append(p.mX).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        }
        result.append("}");
        return result.toString();
    }

    public String getHistoryY() {
        StringBuilder result = new StringBuilder("{");
        VtsVcdTouchList<Point> pointQueue = this.mPointQueue.get(this.mFigId);
        for (int i = 0; i < pointQueue.size(); i++) {
            Point p = pointQueue.get(i);
            result.append(p.mY).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        }
        result.append("}");
        return result.toString();
    }

    public String getVelocity() {
        double vel;
        double vel2 = 0.0d;
        long lastKt = 0;
        double x = 0.0d;
        double y = 0.0d;
        double lastX = 0.0d;
        double lastY = 0.0d;
        VtsVcdTouchList<Point> pointQueue = this.mPointQueue.get(this.mFigId);
        for (int i = 0; i < pointQueue.size(); i++) {
            try {
                Point p = pointQueue.get(i);
                double x2 = p.mX;
                x = (x2 * 25.4d) / 400.0d;
                try {
                    double y2 = p.mY;
                    y = (y2 * 25.4d) / 400.0d;
                    if (i > 0) {
                        try {
                            double dis = Math.sqrt(((x - lastX) * (x - lastX)) + ((y - lastY) * (y - lastY)));
                            vel2 += (1.0E9d * dis) / (p.mKt - lastKt);
                        } catch (Exception e) {
                            vel = 0.0d;
                            String result = String.format("%.2f", Double.valueOf(vel));
                            return result;
                        }
                    }
                    try {
                        lastKt = p.mKt;
                        lastX = x;
                        lastY = y;
                    } catch (Exception e2) {
                        vel = 0.0d;
                        String result2 = String.format("%.2f", Double.valueOf(vel));
                        return result2;
                    }
                } catch (Exception e3) {
                }
            } catch (Exception e4) {
            }
        }
        try {
            vel = vel2 / (pointQueue.size() - 1);
        } catch (Exception e5) {
            vel = 0.0d;
            String result22 = String.format("%.2f", Double.valueOf(vel));
            return result22;
        }
        String result222 = String.format("%.2f", Double.valueOf(vel));
        return result222;
    }

    public String getHistorySize() {
        StringBuilder result = new StringBuilder("{");
        VtsVcdTouchList<Point> pointQueue = this.mPointQueue.get(this.mFigId);
        for (int i = 0; i < pointQueue.size(); i++) {
            Point p = pointQueue.get(i);
            result.append(p.mSize).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        }
        result.append("}");
        return result.toString();
    }

    public String getHistoryJitterRate() {
        return this.mJittterRate[this.mFigId] + "";
    }

    static class Point {
        private static final Pools.SynchronizedPool<Point> sPool = new Pools.SynchronizedPool<>(4);
        private int mId;
        private long mKt;
        private int mSize;
        private int mX;
        private int mY;

        private Point() {
        }

        public void initlize(long kt, int id, int x, int y, int size) {
            this.mKt = kt;
            this.mId = id;
            this.mX = x;
            this.mY = y;
            this.mSize = size;
        }

        public static Point obtain(long kt, int id, int x, int y, int size) {
            Point cache = (Point) sPool.acquire();
            if (cache == null) {
                cache = new Point();
            }
            cache.initlize(kt, id, x, y, size);
            return cache;
        }

        public void recycle() {
            clear();
            sPool.release(this);
        }

        private void clear() {
            this.mKt = -1L;
            this.mId = -1;
            this.mX = -1;
            this.mY = -1;
            this.mSize = -1;
        }
    }

    public static void main(String[] args) throws IOException, NumberFormatException {
        BufferedReader in;
        try {
            BufferedReader in2 = new BufferedReader(new FileReader("logfile/log_source/user2_out"));
            Jitter jt = new Jitter();
            while (true) {
                String str = in2.readLine();
                if (str != null) {
                    String[] nums = str.split(", ");
                    long kt = Long.parseLong(nums[0]);
                    int id = Integer.parseInt(nums[1]);
                    int action = Integer.parseInt(nums[2]);
                    int x = Integer.parseInt(nums[3]);
                    int y = Integer.parseInt(nums[4]);
                    if (!jt.jitterDetect(kt, id, action, x, y, 0)) {
                        in = in2;
                    } else {
                        String rate = jt.getHistoryJitterRate();
                        String velStr = jt.getVelocity();
                        String ktList = jt.getHistoryKt();
                        String xx = jt.getHistoryX();
                        String yy = jt.getHistoryY();
                        in = in2;
                        System.out.println("rate : " + rate);
                        System.out.println("velocity : " + velStr);
                        System.out.println("kt list : " + ktList);
                        System.out.println("x list : " + xx);
                        System.out.println("y list : " + yy);
                        jt.historyClear();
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
