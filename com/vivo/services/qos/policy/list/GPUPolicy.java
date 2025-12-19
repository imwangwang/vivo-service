package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.android.server.display.common.config.LcmContext;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneConstants;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.rms.GameOptManager;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Objects;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class GPUPolicy extends BasePolicy implements ISceneListener {
    private static final int GPU_PRIO_HIGH = 1;
    private static final int GPU_PRIO_LOW = 3;
    private static final int GPU_PRIO_MAX = 0;
    private static final int GPU_PRIO_NORMAL = 2;
    private static final String SURFACE_COMPOSER_INTERFACE_KEY = "android.ui.ISurfaceComposer";
    private static final int SURFACE_FLINGER_GAME_MULTI_WINDOW_CODE = 120058;
    private final AbsVivoPerfManager mScrollPerf;
    private IBinder mSurfaceFlinger;
    private static final int[] BOOST_GPU_MIN_FREQ = {MTKMFRCController.PERF_RES_GPU_FREQ_MIN, 10};
    private static final boolean DEFAULT_DEBUG_SWITCH = SystemProperties.getBoolean("persist.vivo.qos.gpu_policy", true);
    private static final ArrayList<String> SUPPORT_POLICY_GAME = new ArrayList<String>() { // from class: com.vivo.services.qos.policy.list.GPUPolicy.1
        {
            add("com.miHoYo.ys");
            add("com.miHoYo.Yuanshen");
            add("com.miHoYo.hkrpg");
            add("com.miHoYo.GenshinImpact");
            add("com.HoYoverse.hkrpgoversea");
        }
    };
    private static volatile int mFocusAppPid = 0;

    public GPUPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mScrollPerf = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(4, this);
        QoSManager.getInstance().registerScene(5, this);
        QoSManager.getInstance().registerScene(2, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(4, this);
        QoSManager.getInstance().unRegisterScene(5, this);
        QoSManager.getInstance().unRegisterScene(2, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        pw.println("GPU Scene Information:");
        pw.println();
        pw.println("mFocusAppPid=" + mFocusAppPid);
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) throws RemoteException {
        if (sceneId == 4 && SceneConstants.GAME_REASON_SCENE_SWITCH.equals(reason)) {
            if (!begin && mFocusAppPid > 0) {
                QoSUtils.setGPUPrio(mFocusAppPid, 2);
                mFocusAppPid = 0;
                notifySurfaceFlingerGameMultiWindow(false);
                return;
            }
            return;
        }
        if (sceneId == 2) {
            boolean isFocusSystemui = "com.android.systemui".equals(SceneStateManager.getFocusAppPkg());
            if (isFocusSystemui) {
                if (begin) {
                    this.mScrollPerf.perfLockAcquire(500, BOOST_GPU_MIN_FREQ);
                } else {
                    this.mScrollPerf.perfLockRelease();
                }
            }
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    public void onFocusChange(int pid) {
        ProcessInfo focusPi;
        if (!QoSUtils.SUPPORT_GPU_PRIO || !DEFAULT_DEBUG_SWITCH) {
            return;
        }
        if (mFocusAppPid > 0 && mFocusAppPid != pid) {
            QoSUtils.setGPUPrio(mFocusAppPid, 2);
            mFocusAppPid = 0;
            ProcessInfo pi = AppManager.getInstance().getProcessInfo(pid);
            if (pi != null && pi.isWindowInMainScreen()) {
                notifySurfaceFlingerGameMultiWindow(false);
            }
        }
        if (GameOptManager.isGamePlaying() && SUPPORT_POLICY_GAME.contains(GameOptManager.getGameName()) && mFocusAppPid != pid && (focusPi = AppManager.getInstance().getProcessInfo(pid)) != null && !"com.vivo.smartmultiwindow".equals(focusPi.mPkgName) && QoSManager.getInstance().isAppInFreeform(focusPi.mProcName, focusPi.mUid)) {
            mFocusAppPid = pid;
            QoSUtils.setGPUPrio(pid, 1);
            notifySurfaceFlingerGameMultiWindow(true);
        }
    }

    private void notifySurfaceFlingerGameMultiWindow(boolean start) throws RemoteException {
        if (this.mSurfaceFlinger == null) {
            this.mSurfaceFlinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        }
        VSlog.d(this.TAG, "notifySurfaceFlingerGameMultiWindow set sf " + start);
        try {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken(SURFACE_COMPOSER_INTERFACE_KEY);
            data.writeInt(start ? 1 : 0);
            this.mSurfaceFlinger.transact(SURFACE_FLINGER_GAME_MULTI_WINDOW_CODE, data, null, 0);
            data.recycle();
        } catch (RemoteException e) {
        }
    }
}
