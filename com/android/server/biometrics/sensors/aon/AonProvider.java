package com.android.server.biometrics.sensors.aon;

import android.app.ActivityManager;
import android.app.SynchronousUserSwitchObserver;
import android.app.UserSwitchObserver;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.common.NativeHandle;
import android.hardware.face.Face;
import android.hardware.face.FaceManager;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import com.android.server.LocalServices;
import com.android.server.biometrics.sensors.aon.AonTaskClient;
import com.android.server.biometrics.sensors.aon.BaseAonClient;
import com.android.server.biometrics.sensors.aon.InternalStatusMonitor;
import com.vivo.framework.aon.IAonServiceCallback;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import vendor.vivo.hardware.aon.AonFaceFrame;
import vendor.vivo.hardware.aon.AonFrame;
import vendor.vivo.hardware.aon.AonGazeFrame;
import vendor.vivo.hardware.aon.AonGestureFrame;
import vendor.vivo.hardware.aon.IAonSensor;
import vendor.vivo.hardware.aon.IAonSensorCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AonProvider implements IBinder.DeathRecipient {
    private static final String ACTION_CLOSE_CAMERA = "com.android.camera.ACTION_CLOSE_CAMERA";
    private static final String ACTION_OPEN_CAMERA = "com.android.camera.ACTION_OPEN_CAMERA";
    public static final int AON_CAMERA_STATUS = 5;
    public static final int AON_CLIENT_DIED = 3;
    public static final int AON_CLIENT_FINISHED = 2;
    public static final int AON_CLIENT_STARTED = 1;
    private static final String AON_DATA_DIR = "facedata";
    public static final int AON_FACE_FPS = 8;
    public static final int AON_FACE_NOT_ENROLLED = 9;
    private static final String AON_FEATRUE_NAME = "vendor.vivo.hardware.aon";
    public static final int AON_GAZE_COUNT = 4;
    private static final String AON_GESTURE_LEARN_PACKAGENAME = "com.vivo.motionrecognition.airgesture.view.LearnScreenshotActivity";
    private static final String AON_GESTURE_PACKAGENAME = "com.vivo.motionrecognition";
    public static final int AON_HAL_DIED = 10;
    public static final int HAL_DEVICESTATE_CHANGED = 104;
    public static final int HAL_DISPLAY_CHANGED = 105;
    public static final int HAL_DISPLAY_ROTATION = 107;
    public static final int HAL_HOVER_MODE_STATUS = 106;
    public static final int HAL_RESET_GESTURE_STATUS = 110;
    public static final int HAL_SAVE_FEATURE = 102;
    public static final int HAL_SLEEP_MODE_STATUS = 109;
    public static final int HAL_WRITE_DATA = 101;
    private static final int RECOVER_GESTURE_TIMEOUT = 1000;
    private static final int SHARE_MEMORY_SIZE = 463800;
    private static final String TAG = "AonProvider";
    private static Handler mHandler = null;
    private static final int mTimeoutCount = 3000;
    private CooperateWorkClient mAlwaysWorkClient;
    private NativeHandle mCameraPreviewHandle;
    private final Context mContext;
    private BaseAonClient mCurrentClient;
    private IAonSensor mDaemon;
    private FaceManager mFaceManager;
    private FaceUIServiceInternal mFaceUIInternal;
    private String mHalInstanceName;
    private InternalStatusMonitor mInternalStatusMonitor;
    private boolean mIsAONHardwareSupport;
    private boolean mIsHandleInited;
    private final LazyDaemon mLazyDaemon;
    private final Deque<BaseAonClient> mPendingClient;
    private boolean mSystemState;
    private int mUserId;
    private static volatile int mAonWorkGestureTime = 0;
    private static volatile int mAonWorkGazeDetectTime = 0;
    private final IAonSensorCallback mHalCallback = new AnonymousClass1();
    private final InternalStatusMonitor.InternalStatusListener mInternalStatusListener = new AnonymousClass2();
    private final UserSwitchObserver mUserSwitchObserver = new SynchronousUserSwitchObserver() { // from class: com.android.server.biometrics.sensors.aon.AonProvider.3
        public void onUserSwitching(int newUserId) {
            AonProvider.this.setActiveUser(newUserId);
        }
    };
    private boolean mIsTouching = false;
    private Runnable mCancelAuthOnScreenOff = new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda3
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.lambda$new$0();
        }
    };
    private Runnable mRecoverMotionMove = new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda4
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.lambda$new$1();
        }
    };
    public BaseAonClient.Callback mInternalCallback = new BaseAonClient.Callback() { // from class: com.android.server.biometrics.sensors.aon.AonProvider.4
        @Override // com.android.server.biometrics.sensors.aon.BaseAonClient.Callback
        public void onClientStarted(BaseAonClient clientMonitor) {
            VSlog.d(AonProvider.TAG, "[started] " + clientMonitor.toString());
        }

        @Override // com.android.server.biometrics.sensors.aon.BaseAonClient.Callback
        public void onClientFinished(BaseAonClient clientMonitor, boolean success) {
            VSlog.d(AonProvider.TAG, "[finished] " + clientMonitor.toString() + ", success: " + success);
            if (clientMonitor == AonProvider.this.mAlwaysWorkClient) {
                AonProvider.this.mAlwaysWorkClient = null;
            } else if (clientMonitor == AonProvider.this.mCurrentClient) {
                AonProvider.this.mCurrentClient = null;
                AonProvider.this.startNextOperationIfIdle();
            } else {
                VSlog.d(AonProvider.TAG, "Client finished not matched with PendingClient");
            }
        }
    };

    public interface LazyDaemon {
        IAonSensor getDaemon();
    }

    public interface SystemStateRetriever {
        boolean isSystemWorking();
    }

    public interface UserIdRetriever {
        int getCurrentUserId();
    }

    /* renamed from: com.android.server.biometrics.sensors.aon.AonProvider$1, reason: invalid class name */
    class AnonymousClass1 extends IAonSensorCallback.Stub {
        AnonymousClass1() {
        }

        public void onAonFrameResult(final AonFrame aonFrame, final String message) {
            AonProvider.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$1$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onAonFrameResult$0(aonFrame, message);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onAonFrameResult$0(AonFrame aonFrame, String message) {
            int aonWorkType = aonFrame.workType;
            String sendMessage = message;
            if (aonWorkType == 1 && (AonProvider.this.mCurrentClient instanceof AuthenticateConsumer)) {
                AonFaceFrame faceFrame = aonFrame.faceFrame;
                ((AuthenticateConsumer) AonProvider.this.mCurrentClient).onAuthenticate(faceFrame.faceCount, faceFrame.faceResult, 0);
            } else if (aonWorkType == 2 && AonProvider.this.mAlwaysWorkClient != null) {
                AonGestureFrame gestureFrame = aonFrame.gestureFrame;
                if (AonProvider.this.mIsTouching && !AonProvider.AON_GESTURE_PACKAGENAME.equals(AonProvider.this.mInternalStatusMonitor.getCurrentPackageName())) {
                    AonProvider.this.mAlwaysWorkClient.onGesture(0, 0, 0, gestureFrame.handRect, 0, 0);
                } else {
                    AonProvider.this.mAlwaysWorkClient.onGesture(gestureFrame.sGestureState, gestureFrame.dGestureState, gestureFrame.result, gestureFrame.handRect, gestureFrame.handProportion, 0);
                    AonProvider.mAonWorkGestureTime++;
                }
                StringBuilder sb = new StringBuilder(message);
                sb.append("|").append(AonProvider.this.mInternalStatusMonitor.getCurrentPackageName()).append("|").append(AonProvider.this.mIsTouching ? "1" : "0");
                sendMessage = sb.toString();
            } else if (aonWorkType == 16 && (AonProvider.this.mCurrentClient instanceof AonTaskClient.AONPreviewClient)) {
                ((AonTaskClient.AONPreviewClient) AonProvider.this.mCurrentClient).onAONFrameUpdate();
            } else if (aonWorkType == 8 && AonProvider.this.mAlwaysWorkClient != null) {
                AonGazeFrame gazeFrame = aonFrame.gazeFrame;
                sendMessage = String.valueOf(gazeFrame.gazeResult);
                if (gazeFrame != null) {
                    AonProvider.this.mAlwaysWorkClient.onGazeDetect(gazeFrame.faceNum, gazeFrame.gazeResult, 0);
                    AonProvider.mAonWorkGazeDetectTime++;
                }
            }
            if (AonProvider.this.getFaceUIInternal() != null) {
                AonProvider.this.getFaceUIInternal().onAonMessage(sendMessage, aonWorkType);
            }
        }

        public void onEnroll(final int result, final int otherMessage) {
            AonProvider.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$1$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onEnroll$1(result, otherMessage);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onEnroll$1(int result, int otherMessage) {
            if (AonProvider.this.mCurrentClient instanceof EnrollConsumer) {
                ((EnrollConsumer) AonProvider.this.mCurrentClient).onEnroll(result, otherMessage);
            }
        }

        public void onAonFrameMessage(final int cmd, final int result, final int otherMessage, final String bundle) {
            AonProvider.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onAonFrameMessage$2(cmd, result, otherMessage, bundle);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onAonFrameMessage$2(int cmd, int result, int otherMessage, String bundle) {
            if (AonProvider.this.getFaceUIInternal() != null) {
                AonProvider.this.getFaceUIInternal().onAonResult(cmd, result, otherMessage, bundle);
            }
        }

        public void onAonFaceEnumerated(final int[] aonFaceIds) {
            AonProvider.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$1$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onAonFaceEnumerated$3(aonFaceIds);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onAonFaceEnumerated$3(int[] aonFaceIds) {
            if (AonProvider.this.mCurrentClient instanceof EnumerateConsumer) {
                ((EnumerateConsumer) AonProvider.this.mCurrentClient).onFaceEumuerated(aonFaceIds);
            }
        }

        public void onError(final int error) {
            AonProvider.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$1$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onError$4(error);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onError$4(int error) {
            if (error == -8 || error == -7) {
                if (AonProvider.this.mAlwaysWorkClient != null) {
                    AonProvider.this.mAlwaysWorkClient.onError(error, 0);
                }
            } else if (AonProvider.this.mCurrentClient != null) {
                AonProvider.this.mCurrentClient.onError(error, 0);
            }
        }

        public String getInterfaceHash() {
            return "28c652dfd22e3e318cccb07eccc8e6f72740f61e";
        }

        public int getInterfaceVersion() {
            return 3;
        }
    }

    /* renamed from: com.android.server.biometrics.sensors.aon.AonProvider$2, reason: invalid class name */
    class AnonymousClass2 implements InternalStatusMonitor.InternalStatusListener {
        AnonymousClass2() {
        }

        @Override // com.android.server.biometrics.sensors.aon.InternalStatusMonitor.InternalStatusListener
        public void onDeviceStateChanged(int deviceState) {
            int state = deviceState;
            if (InternalStatusMonitor.isFold(state)) {
                state = InternalStatusMonitor.FOLD[0];
            } else if (InternalStatusMonitor.isExpand(state)) {
                state = InternalStatusMonitor.EXPAND[0];
            }
            AonProvider.this.sendCommandInternal(104, state, 0, "");
        }

        @Override // com.android.server.biometrics.sensors.aon.InternalStatusMonitor.InternalStatusListener
        public void onCameraServiceEnabled(boolean cameraEnabled) {
            if (!cameraEnabled && (AonProvider.this.mCurrentClient instanceof CooperateWorkClient)) {
                ((CooperateWorkClient) AonProvider.this.mCurrentClient).onError(-11, 0);
            }
        }

        @Override // com.android.server.biometrics.sensors.aon.InternalStatusMonitor.InternalStatusListener
        public void onDisplayRotationChanged(int rotation) {
            AonProvider.this.sendCommandInternal(107, rotation, 0, "");
        }

        @Override // com.android.server.biometrics.sensors.aon.InternalStatusMonitor.InternalStatusListener
        public void onSleepModeEnter(final boolean enterSleepMode) {
            AonProvider.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$2$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onSleepModeEnter$0(enterSleepMode);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onSleepModeEnter$0(boolean z) {
            AonProvider.this.sendCommandInternal(109, z ? 1 : 0, 0, "");
        }

        @Override // com.android.server.biometrics.sensors.aon.InternalStatusMonitor.InternalStatusListener
        public void onMotionEventDown() {
            AonProvider.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onMotionEventDown$1();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onMotionEventDown$1() {
            AonProvider.mHandler.removeCallbacks(AonProvider.this.mRecoverMotionMove);
            if (!AonProvider.this.mIsTouching && AonProvider.this.mAlwaysWorkClient != null && AonProvider.this.mAlwaysWorkClient.isGestureWorking()) {
                VSlog.d(AonProvider.TAG, "on motion event, disable gesture");
            }
            AonProvider.this.mIsTouching = true;
        }

        @Override // com.android.server.biometrics.sensors.aon.InternalStatusMonitor.InternalStatusListener
        public void onMotionEventUp() {
            AonProvider.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$2$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onMotionEventUp$2();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onMotionEventUp$2() {
            AonProvider.mHandler.removeCallbacks(AonProvider.this.mRecoverMotionMove);
            AonProvider.mHandler.postDelayed(AonProvider.this.mRecoverMotionMove, 1000L);
        }

        @Override // com.android.server.biometrics.sensors.aon.InternalStatusMonitor.InternalStatusListener
        public void onMotionEventMove() {
        }

        @Override // com.android.server.biometrics.sensors.aon.InternalStatusMonitor.InternalStatusListener
        public void onSystemScreenOff(boolean z) {
            VSlog.d(AonProvider.TAG, "onScreenOff: " + z);
            AonProvider.this.mIsTouching = false;
            if (!z) {
                AonProvider.this.sendCommandInternal(105, !z ? 1 : 0, 0, "");
                AonProvider.this.onSystemWorking(z);
            } else {
                AonProvider.this.onSystemWorking(z);
                AonProvider.this.sendCommandInternal(105, !z ? 1 : 0, 0, "");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        if (this.mSystemState && (this.mCurrentClient instanceof CooperateWorkClient)) {
            VSlog.d(TAG, "system working, cancel AonClient");
            ((CooperateWorkClient) this.mCurrentClient).cancel();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1() {
        this.mIsTouching = false;
        if (this.mAlwaysWorkClient != null && this.mAlwaysWorkClient.isGestureWorking()) {
            VSlog.d(TAG, "on motion event, enable gesture");
            sendCommandInternal(110, 0, 0, "");
        }
    }

    public AonProvider(Handler handler, Context context) {
        mHandler = handler;
        this.mCurrentClient = null;
        this.mLazyDaemon = new LazyDaemon() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda5
            @Override // com.android.server.biometrics.sensors.aon.AonProvider.LazyDaemon
            public final IAonSensor getDaemon() {
                return this.f$0.getDaemon();
            }
        };
        this.mUserId = ActivityManager.getCurrentUser();
        this.mPendingClient = new ArrayDeque();
        this.mContext = context;
        this.mInternalStatusMonitor = new InternalStatusMonitor(context, this.mInternalStatusListener, mHandler);
        PackageManager pm = this.mContext.getPackageManager();
        if (pm != null) {
            this.mIsAONHardwareSupport = pm.hasSystemFeature(AON_FEATRUE_NAME, 1);
        }
        LocalServices.addService(AonInternalSerivce.class, new LocalService());
        try {
            ActivityManager.getService().registerUserSwitchObserver(this.mUserSwitchObserver, TAG);
        } catch (RemoteException e) {
            VSlog.e(TAG, "Unable to register user switch observer");
        }
        this.mInternalStatusMonitor.initMonitorIfNeeded();
    }

    public FaceManager getFaceManager() {
        Object facemanagerObject;
        if (this.mFaceManager == null && (facemanagerObject = this.mContext.getSystemService("face")) != null) {
            this.mFaceManager = (FaceManager) facemanagerObject;
        }
        return this.mFaceManager;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public FaceUIServiceInternal getFaceUIInternal() {
        if (this.mFaceUIInternal == null) {
            this.mFaceUIInternal = (FaceUIServiceInternal) LocalServices.getService(FaceUIServiceInternal.class);
        }
        return this.mFaceUIInternal;
    }

    public void sendCommand(final int command, final int extra, final int param, final String bundle) {
        mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$sendCommand$2(command, extra, param, bundle);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendCommand$2(int command, int extra, int param, String bundle) {
        if (command == 101 && !(this.mCurrentClient instanceof CooperateWorkClient) && !(this.mCurrentClient instanceof AonEnrollClient)) {
            return;
        }
        sendCommandInternal(command, extra, param, bundle);
    }

    @Override // android.os.IBinder.DeathRecipient
    public void binderDied() {
        mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$binderDied$3();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$binderDied$3() {
        this.mDaemon = null;
        this.mIsHandleInited = false;
        if (this.mCurrentClient != null && this.mCurrentClient.mState != 5) {
            this.mCurrentClient.onError(-10, 0);
        }
        if (getFaceUIInternal() != null) {
            getFaceUIInternal().onAonResult(10, 0, 0, "");
        }
        this.mPendingClient.clear();
    }

    /* JADX INFO: Access modifiers changed from: private */
    final class LocalService extends AonInternalSerivce {
        private LocalService() {
        }

        @Override // com.android.server.biometrics.sensors.aon.AonInternalSerivce
        public void onDisplayChange(boolean isScreenOff) {
        }

        @Override // com.android.server.biometrics.sensors.aon.AonInternalSerivce
        public void onAuthenticateStart() {
        }

        @Override // com.android.server.biometrics.sensors.aon.AonInternalSerivce
        public void onAuthenticateStop() {
        }

        @Override // com.android.server.biometrics.sensors.aon.AonInternalSerivce
        public void sendMessageToAon(String msg, int extra) {
            VSlog.d(AonProvider.TAG, "received message from fui: " + msg + " ,extra: " + extra);
        }

        @Override // com.android.server.biometrics.sensors.aon.AonInternalSerivce
        public void onFaceCleanupFinished(final int userId) {
            AonProvider.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$LocalService$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onFaceCleanupFinished$0(userId);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onFaceCleanupFinished$0(int userId) {
            AonProvider.this.scheduleEnumerateFaceWithoutHandler(userId, true);
        }

        @Override // com.android.server.biometrics.sensors.aon.AonInternalSerivce
        public void onHoverModeChanged(boolean z) {
            AonProvider.this.sendCommand(106, z ? 1 : 0, 0, "");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSystemWorking(boolean working) {
        this.mSystemState = working;
        if (working) {
            mHandler.removeCallbacks(this.mCancelAuthOnScreenOff);
            mHandler.postDelayed(this.mCancelAuthOnScreenOff, 3000L);
        }
        if (this.mAlwaysWorkClient != null) {
            this.mAlwaysWorkClient.onSystemWorking(working);
        }
    }

    public boolean isHardwareDetected() {
        if (this.mHalInstanceName == null) {
            String[] instances = ServiceManager.getDeclaredInstances(IAonSensor.DESCRIPTOR);
            if (instances == null || instances.length == 0) {
                VSlog.e(TAG, "Unable to get face instance name");
                return false;
            }
            this.mHalInstanceName = instances[0];
        }
        return ServiceManager.checkService(new StringBuilder().append(IAonSensor.DESCRIPTOR).append("/").append(this.mHalInstanceName).toString()) != null;
    }

    public boolean hasEnrolledFaces(int userId) {
        FaceManager facemanager = getFaceManager();
        if (facemanager == null) {
            VSlog.d(TAG, "failed to get facemanager");
            return false;
        }
        boolean enrolledFaces = facemanager.hasEnrolledTemplates(userId);
        return enrolledFaces;
    }

    private List<Face> getSystemEnrolledFaces(int userId) {
        FaceManager facemanager = getFaceManager();
        if (facemanager == null) {
            VSlog.d(TAG, "failed to get facemanager");
            return null;
        }
        return facemanager.getEnrolledFaces(userId);
    }

    public void sendHandle(final FileDescriptor fd) {
        mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$sendHandle$4(fd);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendHandle$4(FileDescriptor fd) {
        this.mCameraPreviewHandle = getNativeHandle(fd);
        if (getDaemon() != null && this.mCameraPreviewHandle != null && !this.mIsHandleInited) {
            try {
                getDaemon().sendhandle(this.mCameraPreviewHandle);
                this.mIsHandleInited = true;
            } catch (RemoteException e) {
                VSlog.e(TAG, "Binder call sendhandle failed. ", e);
            }
        }
    }

    public int getUserId() {
        return this.mUserId;
    }

    public boolean getSystemState() {
        return this.mSystemState;
    }

    private NativeHandle getNativeHandle(FileDescriptor fd) {
        if (this.mCameraPreviewHandle == null && fd != null) {
            android.os.NativeHandle nativeHandle = new android.os.NativeHandle(fd, false);
            try {
                this.mCameraPreviewHandle = AonUtils.dup(nativeHandle);
            } catch (IOException e) {
                this.mCameraPreviewHandle = null;
                VSlog.e(TAG, "Failed to dup CameraPreviewHandle", e);
            }
        }
        return this.mCameraPreviewHandle;
    }

    public void setActiveUser(final int userId) {
        mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$setActiveUser$5(userId);
            }
        });
    }

    public void scheduleRemove(final int userId, final IAonServiceCallback callback, final String opPackageName, final IBinder token, final int[] enrollmentIds) {
        mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$scheduleRemove$6(opPackageName, userId, token, callback, enrollmentIds);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$scheduleRemove$6(String opPackageName, int userId, IBinder token, IAonServiceCallback callback, int[] enrollmentIds) {
        AonRemovalClient client = new AonRemovalClient(opPackageName, userId, token, callback, this.mLazyDaemon, new AonProvider$$ExternalSyntheticLambda0(this), enrollmentIds, mHandler);
        scheduleNextClient(client);
    }

    public void scheduleAonEnroll(final int userId, final IAonServiceCallback callback, final IBinder token, final String opPackageName) {
        mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda16
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$scheduleAonEnroll$7(opPackageName, userId, token, callback);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$scheduleAonEnroll$7(String opPackageName, int userId, IBinder token, IAonServiceCallback callback) {
        AonEnrollClient client = new AonEnrollClient(opPackageName, userId, token, callback, this.mLazyDaemon, new AonProvider$$ExternalSyntheticLambda0(this), mHandler);
        scheduleNextClient(client);
    }

    public void scheduleAuthenticateClient(final IBinder token, final IAonServiceCallback callback, final int userId, final String opPackageName) {
        mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$scheduleAuthenticateClient$8(opPackageName, userId, token, callback);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$scheduleAuthenticateClient$8(String opPackageName, int userId, IBinder token, IAonServiceCallback callback) {
        AuthenticateClient client = new AuthenticateClient(opPackageName, userId, token, callback, this.mLazyDaemon, null, new AonProvider$$ExternalSyntheticLambda0(this), mHandler);
        client.setSystemStateRetriever(new AonProvider$$ExternalSyntheticLambda2(this));
        scheduleCooperateWorkInternal(client);
    }

    public void scheduleAonGestureClient(final IBinder token, final IAonServiceCallback callback, final int userId, final String opPackageName) {
        mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$scheduleAonGestureClient$9(opPackageName, userId, token, callback);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$scheduleAonGestureClient$9(String opPackageName, int userId, IBinder token, IAonServiceCallback callback) {
        GestureClient client = new GestureClient(opPackageName, userId, token, callback, this.mLazyDaemon, null, new AonProvider$$ExternalSyntheticLambda0(this), mHandler);
        client.setSystemStateRetriever(new AonProvider$$ExternalSyntheticLambda2(this));
        scheduleAlwaysWorkClientInternal(client);
    }

    public void scheduleAonGazeClient(final IBinder token, final IAonServiceCallback callback, final String opPackageName) {
        mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda17
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$scheduleAonGazeClient$10(opPackageName, token, callback);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$scheduleAonGazeClient$10(String opPackageName, IBinder token, IAonServiceCallback callback) {
        GazeClient client = new GazeClient(opPackageName, token, callback, this.mLazyDaemon, null, new AonProvider$$ExternalSyntheticLambda0(this), mHandler);
        scheduleAlwaysWorkClientInternal(client);
    }

    private void scheduleAlwaysWorkClientInternal(AonTaskClient client) {
        int taskType = client.getType();
        VSlog.d(TAG, AonUtils.getAonTaskString(taskType) + " Client Coming: " + client.toString());
        if (this.mAlwaysWorkClient != null && this.mAlwaysWorkClient.mState != 5) {
            this.mAlwaysWorkClient.registerClient(taskType, client);
            this.mAlwaysWorkClient.mState = 1;
        } else {
            this.mAlwaysWorkClient = new CooperateWorkClient(client.getUserId(), this.mLazyDaemon, new AonProvider$$ExternalSyntheticLambda0(this), getFaceUIInternal(), mHandler, this.mIsAONHardwareSupport, this.mInternalStatusMonitor);
            this.mAlwaysWorkClient.useHandle(mHandler);
            this.mAlwaysWorkClient.registerClient(taskType, client);
        }
        this.mAlwaysWorkClient.start(this.mInternalCallback, true);
    }

    public void sheduleAonPreviewClient(final IBinder token, final IAonServiceCallback callback, final String opPackageName) {
        mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$sheduleAonPreviewClient$11(opPackageName, token, callback);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sheduleAonPreviewClient$11(String opPackageName, IBinder token, IAonServiceCallback callback) {
        FaceManager manager;
        if (!this.mIsHandleInited && (manager = getFaceManager()) != null) {
            FileDescriptor fd = manager.getShareMemoryFd(463800);
            this.mCameraPreviewHandle = getNativeHandle(fd);
            if (this.mCameraPreviewHandle == null || getDaemon() == null) {
                VSlog.e(TAG, "failed to init handle, daemon: " + (getDaemon() != null) + ", handle: " + (this.mCameraPreviewHandle != null));
            } else {
                try {
                    getDaemon().sendhandle(this.mCameraPreviewHandle);
                    this.mIsHandleInited = true;
                } catch (RemoteException e) {
                    VSlog.e(TAG, "failed to sendhandle", e);
                }
            }
        }
        AonTaskClient.AONPreviewClient client = new AonTaskClient.AONPreviewClient(opPackageName, token, callback, this.mLazyDaemon, null, new AonProvider$$ExternalSyntheticLambda0(this), mHandler);
        scheduleNextClient(client);
    }

    public void scheduleCancelCurrentClient(final IBinder token) {
        mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda15
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$scheduleCancelCurrentClient$12(token);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$scheduleCancelCurrentClient$12(IBinder token) {
        if (this.mCurrentClient instanceof Interruptable) {
            if (this.mCurrentClient.getToken() != token) {
                VSlog.d(TAG, "Unable to cancel current client, token not match");
                return;
            } else if (this.mCurrentClient.mState == 5) {
                VSlog.d(TAG, "current client is already canceled");
                return;
            } else {
                ((Interruptable) this.mCurrentClient).cancel();
                return;
            }
        }
        VSlog.d(TAG, "Unable to cancel current client, client is not interrutable");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: scheduleSetActiveUserWithoutHandlerIfNeeded, reason: merged with bridge method [inline-methods] */
    public void lambda$setActiveUser$5(int userId) {
        File storePath = new File(Environment.getDataVendorDeDirectory(userId), AON_DATA_DIR);
        if (!storePath.exists()) {
            VSlog.e(TAG, "facedata has not created the directory?");
            return;
        }
        VSlog.d(TAG, "current user = " + this.mUserId + ",update user = " + userId);
        if (getDaemon() != null) {
            try {
                getDaemon().setActivityUser(userId, storePath.getAbsolutePath());
                this.mUserId = userId;
            } catch (RemoteException e) {
                VSlog.d(TAG, "Binder call switch User: " + userId + " failed");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void scheduleEnumerateFaceWithoutHandler(int userId, boolean doCleanUp) {
        if (userId != this.mUserId) {
            VSlog.d(TAG, "unmatched userId, currentUserId is " + this.mUserId);
        } else {
            AonEnumerateClient client = new AonEnumerateClient(VivoPermissionUtils.OS_PKG, userId, null, null, this.mLazyDaemon, new AonProvider$$ExternalSyntheticLambda0(this), mHandler, getSystemEnrolledFaces(userId), doCleanUp);
            scheduleNextClient(client);
        }
    }

    public void scheduleCancelAonEnroll(final IBinder token) {
        mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$scheduleCancelAonEnroll$13(token);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$scheduleCancelAonEnroll$13(IBinder token) {
        if (this.mCurrentClient instanceof AonEnrollClient) {
            if (this.mCurrentClient.getToken() != token) {
                VSlog.d(TAG, "Unable to cancel enroll, token not match");
                return;
            } else if (this.mCurrentClient.mState == 5) {
                VSlog.d(TAG, "Enrollment is already canceled");
                return;
            } else {
                ((AonEnrollClient) this.mCurrentClient).cancel();
                return;
            }
        }
        VSlog.d(TAG, "Unable to cancel enroll, current Client is not AonEnrollClient");
    }

    private void scheduleCooperateWorkInternal(AonTaskClient client) {
        if (this.mCurrentClient != null && (this.mCurrentClient instanceof CooperateWorkClient) && this.mCurrentClient.mState != 5) {
            VSlog.d(TAG, "new AonTaskClient is coming, use current CooperateWorkClient");
            ((CooperateWorkClient) this.mCurrentClient).registerClient(client.getType(), client);
            startNextOperationIfIdle();
            return;
        }
        for (BaseAonClient c : this.mPendingClient) {
            if ((c instanceof CooperateWorkClient) && c.mState != 5) {
                ((CooperateWorkClient) c).registerClient(client.getType(), client);
                return;
            }
        }
        VSlog.d(TAG, "post a new CooperateWorkClient");
        CooperateWorkClient realClient = new CooperateWorkClient(client.getUserId(), this.mLazyDaemon, new AonProvider$$ExternalSyntheticLambda0(this), getFaceUIInternal(), mHandler, this.mIsAONHardwareSupport, this.mInternalStatusMonitor);
        realClient.useHandle(mHandler);
        realClient.registerClient(client.getType(), client);
        scheduleNextClient(realClient);
    }

    public void scheduleCancelAonWork(final IBinder token, final int aonType) {
        mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.AonProvider$$ExternalSyntheticLambda14
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$scheduleCancelAonWork$14(aonType, token);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$scheduleCancelAonWork$14(int aonType, IBinder token) {
        VSlog.d(TAG, "client request cancel " + AonUtils.getAonTaskString(aonType));
        if (aonType == 1) {
            if (this.mCurrentClient instanceof CooperateWorkClient) {
                ((CooperateWorkClient) this.mCurrentClient).unregisterClient(1, token);
                return;
            }
            for (BaseAonClient c : this.mPendingClient) {
                if (c instanceof CooperateWorkClient) {
                    VSlog.d(TAG, "cancel pending aon client");
                    ((CooperateWorkClient) c).unregisterClient(1, token);
                    return;
                }
            }
            return;
        }
        if (this.mAlwaysWorkClient != null) {
            this.mAlwaysWorkClient.unregisterClient(aonType, token);
        } else {
            VSlog.d(TAG, "no aon work remain");
        }
    }

    public void scheduleNextClient(BaseAonClient client) {
        VSlog.d(TAG, "[Added] " + client);
        if (client.canInterrupt()) {
            if ((this.mCurrentClient instanceof Interruptable) && (this.mCurrentClient.mState == 2 || this.mCurrentClient.mState == 1)) {
                VSlog.d(TAG, "[Cancelling]" + this.mCurrentClient.toString());
                ((Interruptable) this.mCurrentClient).cancel();
                if ((this.mCurrentClient instanceof CooperateWorkClient) && getFaceUIInternal() != null && !this.mIsAONHardwareSupport) {
                    this.mFaceUIInternal.onAonError(-5);
                }
            }
            for (BaseAonClient c : this.mPendingClient) {
                if (c instanceof Interruptable) {
                    c.markAsInterrupted();
                }
            }
        }
        this.mPendingClient.add(client);
        startNextOperationIfIdle();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startNextOperationIfIdle() {
        if (this.mCurrentClient != null) {
            VSlog.d(TAG, "Pending clients: " + this.mPendingClient.size());
            if (this.mCurrentClient.mState == 1) {
                this.mCurrentClient.start(this.mInternalCallback, false);
                return;
            } else if (this.mCurrentClient.mState == 5) {
                VSlog.d(TAG, "Wait currentClient to be removed");
                return;
            } else {
                VSlog.d(TAG, "Current Client exist: " + this.mCurrentClient.toString());
                return;
            }
        }
        if (this.mPendingClient.size() == 0) {
            VSlog.d(TAG, "No pendingClient");
            return;
        }
        this.mCurrentClient = this.mPendingClient.poll();
        VSlog.d(TAG, "[Polled] " + this.mCurrentClient);
        if (this.mCurrentClient.isInterrupted()) {
            VSlog.d(TAG, "Current client" + this.mCurrentClient.toString() + " is interrupted.");
            if (this.mCurrentClient instanceof Interruptable) {
                ((Interruptable) this.mCurrentClient).cancelWithoutStart();
            }
            this.mCurrentClient = null;
            startNextOperationIfIdle();
            return;
        }
        this.mCurrentClient.start(this.mInternalCallback, true);
    }

    public synchronized IAonSensor getDaemon() {
        if (this.mDaemon == null) {
            if (!isHardwareDetected()) {
                return this.mDaemon;
            }
            VSlog.d(TAG, "get aon hal service");
            this.mDaemon = IAonSensor.Stub.asInterface(ServiceManager.getService(IAonSensor.DESCRIPTOR + "/" + this.mHalInstanceName));
            if (this.mDaemon == null) {
                VSlog.e(TAG, "Unable to get daemon");
                return this.mDaemon;
            }
            try {
                this.mDaemon.asBinder().linkToDeath(this, 0);
                this.mDaemon.initAonService(this.mHalCallback);
                lambda$setActiveUser$5(this.mUserId);
                if (!this.mIsAONHardwareSupport && this.mCameraPreviewHandle != null) {
                    this.mDaemon.sendhandle(this.mCameraPreviewHandle);
                    this.mIsHandleInited = true;
                }
                this.mDaemon.sendCommand(104, this.mInternalStatusMonitor.getDeviceState(), 0, "");
                this.mDaemon.sendCommand(107, this.mInternalStatusMonitor.getCurrentRotation(), 0, "");
            } catch (RemoteException e) {
                VSlog.e(TAG, "failed to init AonService", e);
                this.mDaemon = null;
                return this.mDaemon;
            }
        }
        return this.mDaemon;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendCommandInternal(int cmd, int param, int extra, String bundle) {
        if (bundle == null) {
            VSlog.d(TAG, "sendCommand failed bundle = null");
            return;
        }
        VSlog.d(TAG, "sendCommand: " + cmd);
        try {
            if (getDaemon() != null) {
                getDaemon().sendCommand(cmd, param, extra, bundle);
            }
        } catch (RemoteException e) {
            VSlog.d(TAG, "sendCommand failed", e);
        }
    }

    public int getAonWorkGestureTime() {
        int tempNum = mAonWorkGestureTime;
        mAonWorkGestureTime = 0;
        return tempNum;
    }

    public int getAonWorkGazeDetectTime() {
        int tempNum = mAonWorkGazeDetectTime;
        mAonWorkGazeDetectTime = 0;
        return tempNum;
    }

    public void dump(PrintWriter pw, String[] args) {
        pw.println("mPending list: " + this.mPendingClient.size() + ", mCurrentClient: " + (this.mCurrentClient != null ? this.mCurrentClient.toString() : "null") + ", HAL status: " + (this.mDaemon != null));
        if (this.mCurrentClient != null) {
            this.mCurrentClient.dump(pw);
        }
    }
}
