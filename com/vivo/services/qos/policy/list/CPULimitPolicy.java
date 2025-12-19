package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.SparseArray;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Objects;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CPULimitPolicy extends BasePolicy implements ISceneListener {
    private static final int CPU_LIMIT_PARAM = 88000003;
    private static final SparseArray<CPULimitRequest> sCpuLimitRequest = new SparseArray<>();
    private CPULimitRequest mCurrentRequest;
    private final AbsVivoPerfManager mPerf;
    private int mRequestCount;

    public CPULimitPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mRequestCount = 0;
        this.mCurrentRequest = null;
        this.mPerf = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager(context);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(4, this);
        QoSManager.getInstance().registerScene(13, this);
        QoSManager.getInstance().registerScene(12, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(4, this);
        QoSManager.getInstance().unRegisterScene(13, this);
        QoSManager.getInstance().unRegisterScene(12, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        if (sceneId == 4) {
            setCpuLimit(sceneId, begin, 0L);
        } else if (sceneId == 13) {
            setCpuLimit(sceneId, begin, 4000L);
        } else if (sceneId == 12) {
            setCpuLimit(sceneId, begin, VivoNetEvolve.RETRY_INTERVAL_UNIT);
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    private void onActivityStart(int sceneId, boolean begin, int startType) {
        if (startType == 1) {
            setCpuLimit(sceneId, begin, 3000L);
            return;
        }
        if (startType == 2) {
            setCpuLimit(sceneId, begin, 1000L);
        } else if (startType == 3) {
            setCpuLimit(sceneId, begin, VivoNetEvolve.RETRY_INTERVAL_UNIT);
        } else if (startType == 4) {
            setCpuLimit(sceneId, begin, 1500L);
        }
    }

    private void setCpuLimit(int sceneId, boolean set, long timeout) {
        CPULimitRequest maxRequest;
        try {
            if (set) {
                if (sCpuLimitRequest.get(sceneId) != null) {
                    VSlog.w(this.TAG, "setCpuLimit error sceneId = " + sceneId);
                    return;
                }
                CPULimitRequest newRequest = CPULimitRequest.obtain(timeout);
                sCpuLimitRequest.put(sceneId, newRequest);
                this.mRequestCount++;
                if (this.mRequestCount != 1) {
                    if (this.mCurrentRequest != null && this.mCurrentRequest.getDuration() == 0) {
                        return;
                    }
                    CPULimitRequest maxRequest2 = getMaxTimeRequest();
                    if (maxRequest2 != null && maxRequest2 != newRequest) {
                        return;
                    }
                }
                this.mCurrentRequest = newRequest;
                this.mPerf.perfLockAcquire((int) timeout, new int[]{QoSConstants.VPERF_VIVO_CPU_LIMIT_CONTROL, CPU_LIMIT_PARAM});
                return;
            }
            CPULimitRequest request = sCpuLimitRequest.get(sceneId);
            if (request == null) {
                return;
            }
            sCpuLimitRequest.remove(sceneId);
            if (this.mRequestCount > 1 && request == this.mCurrentRequest && (maxRequest = getMaxTimeRequest()) != null) {
                this.mCurrentRequest = maxRequest;
                if (maxRequest.getDuration() != 0) {
                    if (maxRequest.getDuration() == 0) {
                        this.mPerf.perfLockAcquire(0, new int[]{QoSConstants.VPERF_VIVO_CPU_LIMIT_CONTROL, CPU_LIMIT_PARAM});
                    } else {
                        long timeout2 = (maxRequest.getBeginTime() + maxRequest.getDuration()) - SystemClock.elapsedRealtime();
                        if (timeout2 > 0) {
                            this.mPerf.perfLockAcquire((int) timeout2, new int[]{QoSConstants.VPERF_VIVO_CPU_LIMIT_CONTROL, CPU_LIMIT_PARAM});
                        }
                    }
                }
            }
            request.recycle();
            if (this.mRequestCount > 0) {
                this.mRequestCount--;
            }
            if (this.mRequestCount == 0) {
                this.mPerf.perfLockRelease();
            }
        } catch (Exception e) {
        }
    }

    private CPULimitRequest getMaxTimeRequest() {
        CPULimitRequest maxDurationRequest = null;
        synchronized (this) {
            int index = 0;
            while (true) {
                if (index >= sCpuLimitRequest.size()) {
                    break;
                }
                CPULimitRequest request = sCpuLimitRequest.valueAt(index);
                if (request.getDuration() == 0) {
                    maxDurationRequest = request;
                    break;
                }
                long now = SystemClock.elapsedRealtime();
                if (request.getDuration() + request.getBeginTime() >= now) {
                    if (maxDurationRequest == null) {
                        maxDurationRequest = request;
                    } else if (request.getDuration() + request.getBeginTime() > maxDurationRequest.getDuration() + maxDurationRequest.getBeginTime()) {
                        maxDurationRequest = request;
                    }
                }
                index++;
            }
        }
        return maxDurationRequest;
    }

    private static final class CPULimitRequest {
        private static final int MAX_POOL_SIZE = 3;
        private static CPULimitRequest sPool;
        private static int sPoolSize = 0;
        private long mBeginTime = SystemClock.elapsedRealtime();
        private long mDuration;
        private CPULimitRequest next;

        private CPULimitRequest(long timeout) {
            this.mDuration = timeout;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public static CPULimitRequest obtain(long timeout) {
            if (sPool != null) {
                CPULimitRequest r = sPool;
                sPool = r.next;
                r.next = null;
                sPoolSize--;
                r.mDuration = timeout;
                r.mBeginTime = SystemClock.elapsedRealtime();
                return r;
            }
            return new CPULimitRequest(timeout);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public long getDuration() {
            return this.mDuration;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public long getBeginTime() {
            return this.mBeginTime;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void recycle() {
            if (sPoolSize < 3) {
                this.next = sPool;
                sPool = this;
                sPoolSize++;
                this.mDuration = -1L;
                this.mBeginTime = -1L;
            }
        }
    }
}
