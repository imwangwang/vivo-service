package com.android.server.power.stats;

import java.util.Arrays;

/* loaded from: classes.dex */
public final class PowerUtils {

    public static class DevData {
        public StopWatchPower audioWatch;
        public StopWatchPower cameraWatch;
        public CountWatchTime gpsWatch;
        public SharedNetActive sharedNetActive;
    }

    public static class SharedNetActive {
        public long totalCpuTime = 0;
        public long wifiActiveTime = 0;
        public long modemActiveTime = 0;
    }

    public static class DevPower {
        public double power = 0.0d;
        public double forePower = 0.0d;
        public double cpuPower = 0.0d;
        public double gpuPower = 0.0d;
        public double gpsPower = 0.0d;
        public double wifiPower = 0.0d;
        public double modemPower = 0.0d;
        public double audioPower = 0.0d;
        public double cameraPower = 0.0d;
        public double screenPower = 0.0d;
        public double bluetoothPower = 0.0d;

        public void calcTotalPower() {
            this.power = this.cpuPower + this.gpuPower + this.gpsPower + this.wifiPower + this.modemPower + this.audioPower + this.cameraPower + this.screenPower;
        }
    }

    public static class StopWatchPower {
        private long lastTime = 0;
        private long totalTime = 0;
        private double readPower = 0.0d;
        private boolean run = false;

        public boolean isRun() {
            return this.run;
        }

        public void start(long curTime) {
            if (this.run) {
                return;
            }
            this.run = true;
            this.lastTime = curTime;
        }

        public void stop(long curTime) {
            if (this.run) {
                this.run = false;
                this.totalTime += curTime - this.lastTime;
            }
        }

        public long getTotalTime(long curTime) {
            return this.run ? (this.totalTime + curTime) - this.lastTime : this.totalTime;
        }

        public double readDeltaPower(long curTime, double weight) {
            double power = (getTotalTime(curTime) * weight) / 1000.0d;
            if (power > this.readPower) {
                double oldPower = this.readPower;
                this.readPower = power;
                return power - oldPower;
            }
            return 0.0d;
        }

        public void init(long curTime, boolean _run) {
            this.run = _run;
            this.lastTime = curTime;
        }
    }

    public static class StopWatchTimer {
        private long readTime = 0;
        private long lastTime = 0;
        private long totalTime = 0;
        private boolean run = false;

        public void start(long curTime) {
            if (this.run) {
                return;
            }
            this.run = true;
            this.lastTime = curTime;
        }

        public void stop(long curTime) {
            if (this.run) {
                this.run = false;
                this.totalTime += curTime - this.lastTime;
            }
        }

        public long getTotalTime(long curTime) {
            return this.run ? (this.totalTime + curTime) - this.lastTime : this.totalTime;
        }

        public long readDeltaTime(long curTime) {
            long total = getTotalTime(curTime);
            if (total > this.readTime) {
                long diff = total - this.readTime;
                this.readTime = total;
                return diff;
            }
            return 0L;
        }

        public void init(long curTime, boolean _run) {
            this.run = _run;
            this.lastTime = curTime;
        }
    }

    public static class CountWatchTime {
        private int cnt = 0;
        private long lastTime = 0;
        private long readTime = 0;
        private long totalTime = 0;

        public void increase(long curTime) {
            int i = this.cnt;
            this.cnt = i + 1;
            if (i == 0) {
                this.lastTime = curTime;
            }
        }

        public void reduce(long curTime) {
            if (this.cnt <= 0) {
                return;
            }
            int i = this.cnt;
            this.cnt = i - 1;
            if (1 == i) {
                this.totalTime += curTime - this.lastTime;
            }
        }

        public long getTotalTime(long curTime) {
            return this.cnt > 0 ? (this.totalTime + curTime) - this.lastTime : this.totalTime;
        }

        public long readDeltaTime(long curTime) {
            long total = getTotalTime(curTime);
            if (total > this.readTime) {
                long diff = total - this.readTime;
                this.readTime = total;
                return diff;
            }
            return 0L;
        }

        public long readDeltaTimeTmp(long curTime) {
            long total = getTotalTime(curTime);
            if (total > this.readTime) {
                return total - this.readTime;
            }
            return 0L;
        }

        public void init(long curTime, int _cnt) {
            this.cnt = _cnt;
            this.lastTime = curTime;
        }
    }

    public static class MultiStopWatchTimer {
        private final long[] lastReadTime;
        private final long[] totalTime;
        private int state = -1;
        private long lastTime = 0;

        public void noteState(int idx, long curTime) {
            if (idx == this.state) {
                return;
            }
            if (idx >= this.totalTime.length) {
                idx = -1;
            }
            if (this.state >= 0) {
                long[] jArr = this.totalTime;
                int i = this.state;
                jArr[i] = jArr[i] + (curTime - this.lastTime);
            }
            this.state = idx;
            this.lastTime = curTime;
        }

        public long readDeltaTime(int idx, long curTime) {
            if (idx < 0 || idx >= this.totalTime.length) {
                return 0L;
            }
            if (this.state == idx && curTime > this.lastTime) {
                long[] jArr = this.totalTime;
                int i = this.state;
                jArr[i] = jArr[i] + (curTime - this.lastTime);
                this.lastTime = curTime;
            }
            if (this.totalTime[idx] <= this.lastReadTime[idx]) {
                return 0L;
            }
            long curTime2 = this.totalTime[idx] - this.lastReadTime[idx];
            this.lastReadTime[idx] = this.totalTime[idx];
            return curTime2;
        }

        public void init(long curTime, int _state) {
            this.state = _state;
            this.lastTime = curTime;
        }

        public MultiStopWatchTimer(int len) {
            len = len < 0 ? 0 : len;
            this.totalTime = new long[len];
            this.lastReadTime = new long[len];
        }
    }

    public static class MultiStopWatchPower {
        private final long[] stateTime;
        private long lastTime = 0;
        private int lastState = -1;
        private double readPower = 0.0d;

        public void noteState(int state, long curTime) {
            if (state == this.lastState) {
                return;
            }
            if (state >= this.stateTime.length) {
                state = -1;
            }
            if (this.lastState >= 0) {
                long[] jArr = this.stateTime;
                int i = this.lastState;
                jArr[i] = jArr[i] + (curTime - this.lastTime);
            }
            this.lastState = state;
            this.lastTime = curTime;
        }

        public double readDeltaPower(long curTime, double[] weight) {
            if (weight == null || weight.length < this.stateTime.length || curTime < this.lastTime) {
                return 0.0d;
            }
            if (this.lastState >= 0) {
                long[] jArr = this.stateTime;
                int i = this.lastState;
                jArr[i] = jArr[i] + (curTime - this.lastTime);
                this.lastTime = curTime;
            }
            double power = 0.0d;
            for (int i2 = 0; i2 < this.stateTime.length; i2++) {
                power += weight[i2] * this.stateTime[i2];
            }
            double power2 = power / 1000.0d;
            if (power2 <= this.readPower) {
                return 0.0d;
            }
            double oldPower = this.readPower;
            this.readPower = power2;
            return power2 - oldPower;
        }

        public void init(long curTime, int state) {
            if (state >= this.stateTime.length) {
                state = -1;
            }
            this.lastState = state;
            this.lastTime = curTime;
        }

        public MultiStopWatchPower(int len) {
            this.stateTime = new long[len < 0 ? 0 : len];
            Arrays.fill(this.stateTime, 0L);
        }
    }
}
