package com.android.server.biometrics.policy;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.text.TextUtils;
import com.android.server.UiThread;
import com.android.server.biometrics.policy.FaceUIStateMonitor;
import com.android.server.biometrics.sensors.face.VivoFaceLockoutCacheExtImpl;
import com.vivo.face.common.memory.FaceSharedMemory;
import com.vivo.face.common.utils.FaceUILog;
import com.vivo.face.internal.policy.IFaceUIService;
import java.io.FileDescriptor;
import java.util.ArrayList;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class FaceUIServiceDelegate {
    private static final int DELAY1_REBIND_FACEUISERVICE = 3000;
    private static final int DELAY2_REBIND_FACEUISERVICE = 1000;
    private static final String PKG_SYSTEMUI = "com.android.systemui";
    private static final String TAG = "FaceUIServiceDelegate";
    private static FaceUIServiceDelegate sInstance;
    private Context mContext;
    private int mCrashNum;
    private FaceUIServiceWrapper mFaceUIService;
    private FileDescriptor mFileDescriptor;
    private FaceSharedMemory mSharedMemory;
    private VivoFaceLockoutCacheExtImpl mVivoFaceLockoutCacheExtImpl;
    private static final Object LOCK = new Object();
    private static final boolean SPS_ENABLED = TextUtils.equals("true", SystemProperties.get("sys.sps.enable", "false"));
    private final ServiceConnection mFaceUIServiceConnection = new ServiceConnection() { // from class: com.android.server.biometrics.policy.FaceUIServiceDelegate.1
        @Override // android.content.ServiceConnection
        public void onServiceConnected(ComponentName name, IBinder service) {
            VSlog.i(FaceUIServiceDelegate.TAG, "service connected");
            FaceUIServiceDelegate.this.mFaceUIService = new FaceUIServiceWrapper(FaceUIServiceDelegate.this.mContext, IFaceUIService.Stub.asInterface(service), new FaceUIStateMonitor.MonitorCallback() { // from class: com.android.server.biometrics.policy.FaceUIServiceDelegate.1.1
                @Override // com.android.server.biometrics.policy.FaceUIStateMonitor.MonitorCallback
                public FileDescriptor getMemoryFileDescriptor(int memorySize) {
                    if (463800 != memorySize) {
                        VSlog.e(FaceUIServiceDelegate.TAG, "invalid memory size");
                        return null;
                    }
                    return FaceUIServiceDelegate.this.getMemoryFileDescriptor();
                }

                @Override // com.android.server.biometrics.policy.FaceUIStateMonitor.MonitorCallback
                public int getAuthenticationFailedTimes(int userId) {
                    return FaceUIServiceDelegate.this.getAuthenticationFailedTimes(userId);
                }

                @Override // com.android.server.biometrics.policy.FaceUIStateMonitor.MonitorCallback
                public void cacheAppLog(List<String> logList) {
                    FaceUIServiceDelegate.this.cacheAppLog(logList);
                }

                @Override // com.android.server.biometrics.policy.FaceUIStateMonitor.MonitorCallback
                public List<String> getAppBackupLog() {
                    return FaceUIServiceDelegate.this.getAppBackupLog();
                }
            });
            int size = FaceUIServiceDelegate.this.mCallbacks.size();
            for (int i = 0; i < size; i++) {
                ((DelegateCallback) FaceUIServiceDelegate.this.mCallbacks.get(i)).onServiceConnected(FaceUIServiceDelegate.this.mFaceUIService, FaceUIServiceDelegate.this.getMemoryFileDescriptor());
            }
        }

        @Override // android.content.ServiceConnection
        public void onServiceDisconnected(ComponentName name) {
            FaceUIServiceDelegate.this.mCrashNum++;
            FaceUIServiceDelegate.this.mFaceUIService = null;
            VSlog.e(FaceUIServiceDelegate.TAG, "service disconnected " + FaceUIServiceDelegate.this.mCrashNum);
            int size = FaceUIServiceDelegate.this.mCallbacks.size();
            for (int i = 0; i < size; i++) {
                ((DelegateCallback) FaceUIServiceDelegate.this.mCallbacks.get(i)).onServiceDisconnected();
            }
            FaceUIServiceDelegate.this.mContext.unbindService(FaceUIServiceDelegate.this.mFaceUIServiceConnection);
            FaceUIServiceDelegate.this.rebindFaceUIServiceIfNeeded();
        }
    };
    private Handler mHandler = UiThread.getHandler();
    private FaceUILog mFaceUILog = new FaceUILog();
    private ArrayList<DelegateCallback> mCallbacks = new ArrayList<>();

    public interface DelegateCallback {
        void onServiceConnected(FaceUIServiceWrapper faceUIServiceWrapper, FileDescriptor fileDescriptor);

        void onServiceDisconnected();
    }

    private FaceUIServiceDelegate(Context context) {
        this.mContext = context;
        this.mVivoFaceLockoutCacheExtImpl = VivoFaceLockoutCacheExtImpl.getInstance(context);
    }

    public static FaceUIServiceDelegate getInstance(Context context) {
        if (sInstance == null) {
            synchronized (LOCK) {
                if (sInstance == null) {
                    sInstance = new FaceUIServiceDelegate(context);
                }
            }
        }
        return sInstance;
    }

    public void registerCallback(DelegateCallback callback) {
        if (callback == null) {
            VSlog.e(TAG, "invalid callback");
        } else if (!this.mCallbacks.contains(callback)) {
            this.mCallbacks.add(callback);
        }
    }

    public FileDescriptor getMemoryFileDescriptor() {
        if (this.mFileDescriptor == null) {
            VSlog.i(TAG, "File descriptior is null");
            if (this.mSharedMemory == null) {
                this.mSharedMemory = new FaceSharedMemory(FaceSharedMemory.SHARED_MEMORY_NAME, FaceSharedMemory.SHARED_MEMORY_SIZE);
            }
            if (this.mSharedMemory != null) {
                this.mFileDescriptor = this.mSharedMemory.getFileDescriptor();
            }
        }
        return this.mFileDescriptor;
    }

    public int getAuthenticationFailedTimes(int userId) {
        return this.mVivoFaceLockoutCacheExtImpl.getFaceLockoutAttemptTimes(userId, "com.android.systemui");
    }

    public void cacheAppLog(List<String> logList) {
        this.mFaceUILog.cacheAppLog(logList);
    }

    public List<String> getAppBackupLog() {
        return this.mFaceUILog.getAppBackupLog();
    }

    public void rebindFaceUIServiceIfNeeded() {
        postBindFaceUIService(false);
    }

    public void bindFaceUIService() {
        getMemoryFileDescriptor();
        postBindFaceUIService(SPS_ENABLED);
    }

    private void postBindFaceUIService(boolean delay1) {
        if (!this.mContext.getPackageManager().hasSystemFeature("android.hardware.biometrics.face") && !this.mContext.getPackageManager().hasSystemFeature("vendor.vivo.hardware.biometrics.face")) {
            VSlog.w(TAG, "face feature not supported");
        } else {
            this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.biometrics.policy.FaceUIServiceDelegate$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$postBindFaceUIService$0();
                }
            }, delay1 ? 3000L : 1000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: bindFaceUIAppService, reason: merged with bridge method [inline-methods] */
    public void lambda$postBindFaceUIService$0() {
        if (this.mFaceUIService != null) {
            return;
        }
        ComponentName faceuiServiceComponent = ComponentName.unflattenFromString("com.vivo.faceui/com.vivo.faceui.FaceUIService");
        Intent intent = new Intent();
        intent.addFlags(256);
        intent.setComponent(faceuiServiceComponent);
        if (!this.mContext.bindServiceAsUser(intent, this.mFaceUIServiceConnection, 1, this.mHandler, UserHandle.SYSTEM)) {
            VSlog.w(TAG, "Failed to bind faceui service");
        } else {
            VSlog.i(TAG, "Faceui service binded");
        }
    }
}
