package com.vivo.services.qos.scene.list;

import android.content.Context;
import android.hardware.ICameraService;
import android.hardware.ICameraServiceListener;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.ArrayMap;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CameraScene extends BaseScene {
    private static final String CAMERA_SERVICE_BINDER_NAME = "media.camera";
    private static final int MAX_BIND_COUNT = 50;
    private static final long MAX_GOTO_GALLERY_TIME = 5000;
    private static final ArrayMap<String, CameraInfo> sCameraOpenInfo = new ArrayMap<>(5);
    private static final ArrayList<String> sCameraOpenList = new ArrayList<>();
    private int mBindServiceTimes;
    private ICameraService mCameraService;
    private boolean mIsGotoGallery;
    private long mLastCaptureTime;
    private String mLastModule;
    private int mSystemCameraUid;

    public CameraScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
        this.mSystemCameraUid = -1;
        this.mLastCaptureTime = -1L;
        setScheduler(new H(QoSCoreThread.getInstance().getLooper()));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$active$0() {
        bindServiceIfNeeded(0L);
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void active() {
        this.mScheduler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.scene.list.CameraScene$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$active$0();
            }
        }, 5000L);
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        pw.println("Camera Scene Information:");
        pw.println("CameraOpenList:" + Arrays.toString(sCameraOpenList.toArray()));
        pw.println("SystemCameraUid:" + this.mSystemCameraUid);
        pw.println("LastCaptureTime:" + this.mLastCaptureTime);
        pw.println("LastModule:" + this.mLastModule);
    }

    public void onCameraStateChange(boolean begin, int uid, int pid, String pkgName, int actionType, String actionReason) {
        VSlog.i(this.TAG, "onCameraStateChange begin:" + begin + " uid:" + uid + " pid:" + pid + " pkgName:" + pkgName + " actionType:" + actionType + " actionReason:" + actionReason);
        if (begin && actionType == 1) {
            this.mSystemCameraUid = uid;
            this.mLastCaptureTime = SystemClock.elapsedRealtime();
        } else if (begin && (actionType == 5 || actionType == 4)) {
            this.mLastModule = actionReason;
        }
        sendCameraStates(begin, uid, pid, pkgName, pkgName, actionType, actionReason);
    }

    public void onActivityStart(String pkgName, int uid, int pid) {
        VSlog.i(this.TAG, "onActivityStart pkgName:" + pkgName + " uid:" + uid + " pid:" + pid);
        if (TextUtils.isEmpty(pkgName)) {
            return;
        }
        if ("com.android.camera".equals(pkgName) && !sCameraOpenList.contains(pkgName)) {
            CameraInfo cameraInfo = new CameraInfo();
            cameraInfo.uid = uid;
            cameraInfo.pid = pid;
            cameraInfo.clientPackageName = pkgName;
            cameraInfo.processName = pkgName;
            sCameraOpenInfo.put("com.android.camera", cameraInfo);
            onCameraOpened(true, cameraInfo);
        }
        checkGotoGallery(pkgName);
    }

    public void notifyStartHomeActivity() {
        if (sCameraOpenList.contains("com.android.camera")) {
            CameraInfo cameraInfo = sCameraOpenInfo.get("com.android.camera");
            if (cameraInfo != null) {
                sCameraOpenInfo.remove("com.android.camera");
                onCameraOpened(false, cameraInfo);
            } else {
                sCameraOpenList.remove("com.android.camera");
            }
        }
        if (this.mIsGotoGallery) {
            checkGotoGallery("gotoGalleryEnd");
        }
    }

    private void bindServiceIfNeeded(long delay) {
        if (this.mCameraService == null) {
            int i = this.mBindServiceTimes + 1;
            this.mBindServiceTimes = i;
            if (i < 50) {
                this.mScheduler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.scene.list.CameraScene$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() throws RemoteException {
                        this.f$0.registerCameraListener();
                    }
                }, delay);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerCameraListener() throws RemoteException {
        IBinder cameraServiceBinder;
        try {
            if (this.mCameraService == null && (cameraServiceBinder = ServiceManager.getService(CAMERA_SERVICE_BINDER_NAME)) != null) {
                CameraListener listener = new CameraListener();
                cameraServiceBinder.linkToDeath(listener, 0);
                this.mCameraService = ICameraService.Stub.asInterface(cameraServiceBinder);
                if (this.mCameraService != null) {
                    this.mCameraService.addListener(listener);
                    this.mBindServiceTimes = 0;
                    VSlog.i(this.TAG, "registerCameraListener: success.");
                    return;
                }
            }
            bindServiceIfNeeded(1000L);
        } catch (Exception e) {
            VSlog.e(this.TAG, "registerCameraListener: failed!", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkGotoGallery(String pkgName) {
        if (this.mLastCaptureTime == -1 || this.mSystemCameraUid == -1) {
            return;
        }
        if ("com.vivo.gallery".equals(pkgName) && !this.mIsGotoGallery) {
            long elapsedCaptureTime = SystemClock.elapsedRealtime() - this.mLastCaptureTime;
            if (elapsedCaptureTime < 5000) {
                this.mIsGotoGallery = true;
                sendCameraStates(true, this.mSystemCameraUid, -1, "", "", 99, this.mLastModule);
                this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(1), 5000 - elapsedCaptureTime);
                return;
            }
            return;
        }
        this.mScheduler.removeMessages(1);
        if (this.mIsGotoGallery) {
            this.mIsGotoGallery = false;
            sendCameraStates(false, this.mSystemCameraUid, -1, "", "", 99, "gotoGalleryEnd");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onCameraOpenedFromListener(String cameraId, String clientPackageName) {
        CameraInfo cameraInfo;
        VSlog.i(this.TAG, String.format(Locale.US, "onCameraOpenedFromListener: cameraId[%s], clientPackageName[%s]", cameraId, clientPackageName));
        if ("com.android.camera".equals(clientPackageName) && (cameraInfo = sCameraOpenInfo.get("com.android.camera")) != null) {
            sCameraOpenInfo.put(cameraId, cameraInfo);
            return;
        }
        CameraInfo cameraInfo2 = sCameraOpenInfo.get(cameraId);
        CameraInfo cameraInfo3 = cameraInfo2;
        if (cameraInfo2 != null) {
            if (cameraInfo3.clientPackageName.equals(clientPackageName)) {
                return;
            }
            onCameraOpened(false, cameraInfo3);
            cameraInfo3.clientPackageName = clientPackageName;
        } else {
            cameraInfo3 = new CameraInfo();
            cameraInfo3.clientPackageName = clientPackageName;
            sCameraOpenInfo.put(cameraId, cameraInfo3);
        }
        cameraInfo3.processName = null;
        List<ProcessInfo> processInfoList = AppManager.getInstance().getProcessInfoListForPkgName(clientPackageName);
        for (ProcessInfo processInfo : processInfoList) {
            if (processInfo.isVisible() || processInfo.isFgActivity()) {
                cameraInfo3.uid = processInfo.mUid;
                cameraInfo3.pid = processInfo.mPid;
                cameraInfo3.processName = processInfo.mProcName;
                break;
            } else if (TextUtils.equals(processInfo.mProcName, clientPackageName) && UserHandle.getUserId(processInfo.mUid) == 0) {
                cameraInfo3.uid = processInfo.mUid;
                cameraInfo3.pid = processInfo.mPid;
                cameraInfo3.processName = processInfo.mProcName;
            }
        }
        if (TextUtils.isEmpty(cameraInfo3.processName)) {
            sCameraOpenInfo.remove(cameraId);
            return;
        }
        if ("com.android.camera".equals(clientPackageName)) {
            sCameraOpenInfo.put("com.android.camera", cameraInfo3);
        }
        onCameraOpened(true, cameraInfo3);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onCameraClosedFromListener(String cameraId) {
        VSlog.i(this.TAG, String.format(Locale.US, "onCameraClosedFromListener: cameraId[%s]", cameraId));
        CameraInfo cameraInfo = sCameraOpenInfo.get(cameraId);
        if (cameraInfo != null) {
            sCameraOpenInfo.remove(cameraId);
            if ("com.android.camera".equals(cameraInfo.clientPackageName)) {
                sCameraOpenInfo.remove("com.android.camera");
            }
            onCameraOpened(false, cameraInfo);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void binderDiedFromListener() {
        VSlog.w(this.TAG, "binderDiedFromListener");
        if (!sCameraOpenInfo.isEmpty()) {
            Iterator<Map.Entry<String, CameraInfo>> it = sCameraOpenInfo.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, CameraInfo> item = it.next();
                CameraInfo cameraInfo = item.getValue();
                onCameraOpened(false, cameraInfo);
                it.remove();
            }
        }
        bindServiceIfNeeded(VivoNetEvolve.RETRY_INTERVAL_UNIT);
    }

    private void onCameraOpened(boolean open, CameraInfo cameraInfo) {
        if (cameraInfo == null) {
            return;
        }
        String processName = cameraInfo.processName;
        if (open) {
            if (sCameraOpenList.contains(processName)) {
                return;
            } else {
                sCameraOpenList.add(processName);
            }
        } else if (!sCameraOpenList.contains(processName)) {
            return;
        } else {
            sCameraOpenList.remove(processName);
        }
        sendCameraStates(open, cameraInfo.uid, cameraInfo.pid, cameraInfo.clientPackageName, processName, 0, "");
    }

    private void sendCameraStates(boolean begin, int uid, int pid, String pkgName, String processName, int actionType, String actionReason) {
        onSceneChangeNotify(-1, -1, begin, uid, pid, -1, pkgName, processName, null, actionType, actionReason, -1L);
    }

    private static class CameraInfo {
        private String clientPackageName;
        private int pid;
        private String processName;
        private int uid;

        private CameraInfo() {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    class CameraListener extends ICameraServiceListener.Stub implements IBinder.DeathRecipient {
        private CameraListener() {
        }

        public void onCameraOpened(final String cameraId, final String clientPackageName, int deviceId) {
            if (TextUtils.isEmpty(clientPackageName)) {
                return;
            }
            CameraScene.this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.scene.list.CameraScene$CameraListener$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onCameraOpened$0(cameraId, clientPackageName);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onCameraOpened$0(String finalCameraId, String finalPkg) {
            CameraScene.this.onCameraOpenedFromListener(finalCameraId, finalPkg);
        }

        public void onCameraClosed(final String cameraId, int deviceId) {
            CameraScene.this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.scene.list.CameraScene$CameraListener$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onCameraClosed$1(cameraId);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onCameraClosed$1(String finalCameraId) {
            CameraScene.this.onCameraClosedFromListener(finalCameraId);
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            Handler handler = CameraScene.this.mScheduler;
            final CameraScene cameraScene = CameraScene.this;
            handler.post(new Runnable() { // from class: com.vivo.services.qos.scene.list.CameraScene$CameraListener$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    cameraScene.binderDiedFromListener();
                }
            });
        }

        public void onStatusChanged(int status, String cameraId, int deviceId) throws RemoteException {
        }

        public void onTorchStatusChanged(int status, String cameraId, int deviceId) throws RemoteException {
        }

        public void onPhysicalCameraStatusChanged(int status, String cameraId, String physicalCameraId, int deviceId) throws RemoteException {
        }

        public void onCameraAccessPrioritiesChanged() {
        }

        public void onTorchStrengthLevelChanged(String cameraId, int newTorchStrength, int deviceId) {
        }
    }

    private class H extends Handler {
        private static final int MSG_GOTO_GALLERY_END = 1;

        public H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            if (msg.what == 1) {
                CameraScene.this.checkGotoGallery("gotoGalleryEnd");
            }
        }
    }
}
