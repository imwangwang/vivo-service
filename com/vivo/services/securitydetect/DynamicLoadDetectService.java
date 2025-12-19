package com.vivo.services.securitydetect;

import android.content.Context;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.ParcelFileDescriptor;
import android.os.RemoteCallbackList;
import android.os.Trace;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import vivo.app.securitydetect.IDynamicLoadDetectManager;
import vivo.app.securitydetect.IDynamicLoadListener;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DynamicLoadDetectService extends IDynamicLoadDetectManager.Stub {
    private static final int MAX_TASK_COUNT = 20;
    private static final String PERMISSION_IMANAGER_SECURITY_DETECT = "com.iqoo.secure.permission.SECURITY_DETECT";
    private static final String TAG = "DynamicLoadDetectService";
    private static boolean isRunning = false;
    private static DynamicLoadDetectService sInstance;
    private Context mContext;
    private Handler mHandler;
    private HandlerThread mHandlerThread;
    private List<String> readyToDetectPacakgeList;
    private BlockingQueue<RuntimeLoadInfo> runtimeLoadInfoQueue;
    private RemoteCallbackList<IDynamicLoadListener> mCallbacks = new RemoteCallbackList<>();
    private final Object mLock = new Object();

    private DynamicLoadDetectService(Context context) {
        VSlog.i(TAG, "DynamicLoadDetectService constructor");
        this.mContext = context;
    }

    public static synchronized DynamicLoadDetectService getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new DynamicLoadDetectService(context);
        }
        return sInstance;
    }

    private class DetectHandler extends Handler {
        public static final int MSG_START_DETECT = 1;
        public static final int MSG_STOP_DETECT = 2;

        DetectHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws IOException {
            switch (msg.what) {
                case 1:
                    break;
                case 2:
                    if (DynamicLoadDetectService.this.runtimeLoadInfoQueue != null) {
                        DynamicLoadDetectService.this.runtimeLoadInfoQueue.clear();
                        DynamicLoadDetectService.this.runtimeLoadInfoQueue = null;
                        return;
                    }
                    return;
                default:
                    return;
            }
            while (DynamicLoadDetectService.this.runtimeLoadInfoQueue != null && DynamicLoadDetectService.isRunning) {
                try {
                    RuntimeLoadInfo runtimeLoadInfo = (RuntimeLoadInfo) DynamicLoadDetectService.this.runtimeLoadInfoQueue.take();
                    DynamicLoadDetectService.this.notifyIManagerRuntimeLoadInfo(runtimeLoadInfo);
                    if (runtimeLoadInfo.getFd() != null) {
                        runtimeLoadInfo.getFd().close();
                    }
                } catch (Exception e) {
                    VSlog.e(DynamicLoadDetectService.TAG, "MSG_START_DETECT exception " + e.fillInStackTrace());
                }
            }
        }
    }

    public boolean startDetect() {
        VSlog.d(TAG, "startDetect");
        if (isRunning) {
            VSlog.d(TAG, "already start detect");
            return true;
        }
        try {
            this.mHandlerThread = new HandlerThread(TAG);
            this.readyToDetectPacakgeList = new ArrayList();
            this.runtimeLoadInfoQueue = new LinkedBlockingQueue(20);
            this.mHandlerThread.start();
            this.mHandler = new DetectHandler(this.mHandlerThread.getLooper());
            this.mHandler.obtainMessage(1).sendToTarget();
            isRunning = true;
            return true;
        } catch (Exception e) {
            VSlog.e(TAG, "startDetect exception " + e.fillInStackTrace());
            return false;
        }
    }

    public void updateDetectAppList(List<String> appList) {
        if (this.mContext.checkCallingPermission(PERMISSION_IMANAGER_SECURITY_DETECT) != 0) {
            throw new SecurityException("Permission Denial: updateDetectAppList from pid=" + Binder.getCallingPid() + ", uid=" + Binder.getCallingUid() + " expected caller to hold com.iqoo.secure.permission.SECURITY_DETECT permission");
        }
        VSlog.d(TAG, "updateDetectAppList=" + appList);
        synchronized (this.mLock) {
            this.readyToDetectPacakgeList.clear();
            if (appList != null && appList.size() > 0) {
                this.readyToDetectPacakgeList.addAll(appList);
            }
        }
    }

    public void registerDynamicLoadCallback(IDynamicLoadListener listener) {
        if (this.mContext.checkCallingPermission(PERMISSION_IMANAGER_SECURITY_DETECT) != 0) {
            throw new SecurityException("Permission Denial: registerDynamicLoadCallback from pid=" + Binder.getCallingPid() + ", uid=" + Binder.getCallingUid() + " expected caller to hold com.iqoo.secure.permission.SECURITY_DETECT permission");
        }
        VSlog.d(TAG, "registerDynamicLoadCallback");
        this.mCallbacks.register(listener);
    }

    public void reportDexLoaded(String packagename, ParcelFileDescriptor dexFileDescriptor, String dexPath) {
        Trace.beginSection("DynamicLoadDetectService#reportDexLoaded");
        if (isRunning && this.readyToDetectPacakgeList.contains(packagename)) {
            VSlog.d(TAG, "reportDexLoaded, packagename=" + packagename + ", dexFileDescriptor=" + dexFileDescriptor + ", dexPath=" + dexPath);
            RuntimeLoadInfo runtimeLoadInfo = new RuntimeLoadInfo(1, packagename, Binder.getCallingUid(), dexFileDescriptor, dexPath, null);
            addToQueueAndSubmit(runtimeLoadInfo);
        }
        Trace.endSection();
    }

    public void reportDexMemoryLoaded(String packagename, List<String> dexHashArray) {
    }

    public void reportElfLoaded(String packagename, ParcelFileDescriptor elfFileDescriptor, String elfPath) {
        Trace.beginSection("DynamicLoadDetectService#reportElfLoaded");
        if (isRunning && this.readyToDetectPacakgeList.contains(packagename)) {
            VSlog.d(TAG, "reportElfLoaded, packagename=" + packagename + ", elfFileDescriptor=" + elfFileDescriptor + ", elfPath=" + elfPath);
            RuntimeLoadInfo runtimeLoadInfo = new RuntimeLoadInfo(2, packagename, Binder.getCallingUid(), elfFileDescriptor, elfPath, null);
            addToQueueAndSubmit(runtimeLoadInfo);
        }
        Trace.endSection();
    }

    public void reportCommondExec(String packagename, Map paramMap) {
        Trace.beginSection("DynamicLoadDetectService#reportCommondExec");
        if (isRunning && this.readyToDetectPacakgeList.contains(packagename)) {
            VSlog.d(TAG, "reportCommondExec, packagename=" + packagename + ", paramMap=" + paramMap);
            RuntimeLoadInfo runtimeLoadInfo = new RuntimeLoadInfo(3, packagename, Binder.getCallingUid(), null, null, paramMap);
            addToQueueAndSubmit(runtimeLoadInfo);
        }
        Trace.endSection();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyIManagerRuntimeLoadInfo(RuntimeLoadInfo runtimeLoadInfo) throws IOException {
        Trace.beginSection("DynamicLoadDetectService#notifyIManagerRuntimeLoadInfo");
        switch (runtimeLoadInfo.getType()) {
            case 1:
                String dexHash = DetectUtils.getFileHashFromInputStream(new ParcelFileDescriptor.AutoCloseInputStream(runtimeLoadInfo.getFd()));
                notifyDexHash(runtimeLoadInfo.getPackagename(), runtimeLoadInfo.getUid(), dexHash, runtimeLoadInfo.getPath());
                break;
            case 2:
                String elfHash = DetectUtils.getFileHashFromInputStream(new ParcelFileDescriptor.AutoCloseInputStream(runtimeLoadInfo.getFd()));
                notifyElfHash(runtimeLoadInfo.getPackagename(), runtimeLoadInfo.getUid(), elfHash, runtimeLoadInfo.getPath());
                break;
            case 3:
                notifyExec(runtimeLoadInfo.getPackagename(), runtimeLoadInfo.getUid(), runtimeLoadInfo.getParamMap());
                break;
        }
        Trace.endSection();
    }

    private void addToQueueAndSubmit(RuntimeLoadInfo runtimeLoadInfo) {
        try {
            if (this.runtimeLoadInfoQueue != null && !this.runtimeLoadInfoQueue.contains(runtimeLoadInfo) && !this.runtimeLoadInfoQueue.offer(runtimeLoadInfo)) {
                VSlog.d(TAG, "offer error");
                this.runtimeLoadInfoQueue.clear();
            }
            VSlog.d(TAG, "runtimeLoadInfoQueue size=" + (this.runtimeLoadInfoQueue == null ? "null" : Integer.valueOf(this.runtimeLoadInfoQueue.size())));
        } catch (Exception e) {
            VSlog.e(TAG, "addToQueueAndSubmit exception " + e.fillInStackTrace());
        }
    }

    public boolean shutdown() {
        if (this.mContext.checkCallingPermission(PERMISSION_IMANAGER_SECURITY_DETECT) != 0) {
            throw new SecurityException("Permission Denial: shutdown from pid=" + Binder.getCallingPid() + ", uid=" + Binder.getCallingUid() + " expected caller to hold com.iqoo.secure.permission.SECURITY_DETECT permission");
        }
        VSlog.d(TAG, "shutdown");
        this.mHandler.obtainMessage(2).sendToTarget();
        if (this.mHandlerThread != null) {
            this.mHandlerThread.quit();
        }
        isRunning = false;
        return true;
    }

    private void notifyDexHash(String packagename, int uid, String dexHash, String dexPath) {
        VSlog.d(TAG, "notifyDexHash");
        int N = this.mCallbacks.beginBroadcast();
        for (int i = 0; i < N; i++) {
            try {
                this.mCallbacks.getBroadcastItem(i).onDexLoaded(packagename, uid, dexHash, dexPath);
            } catch (Exception e) {
                VSlog.e(TAG, "notifyDexHash exception " + e.fillInStackTrace());
            }
        }
        this.mCallbacks.finishBroadcast();
    }

    private void notifyElfHash(String packagename, int uid, String elfHash, String elfPath) {
        VSlog.d(TAG, "notifyElfHash");
        int N = this.mCallbacks.beginBroadcast();
        for (int i = 0; i < N; i++) {
            try {
                this.mCallbacks.getBroadcastItem(i).onElfLoaded(packagename, uid, elfHash, elfPath);
            } catch (Exception e) {
                VSlog.e(TAG, "notifyElfHash exception " + e.fillInStackTrace());
            }
        }
        this.mCallbacks.finishBroadcast();
    }

    private void notifyExec(String packagename, int uid, Map paramMap) {
        VSlog.d(TAG, "notifyExec");
        int N = this.mCallbacks.beginBroadcast();
        for (int i = 0; i < N; i++) {
            try {
                this.mCallbacks.getBroadcastItem(i).onCommondExec(packagename, uid, paramMap);
            } catch (Exception e) {
                VSlog.e(TAG, "notifyExec exception " + e.fillInStackTrace());
            }
        }
        this.mCallbacks.finishBroadcast();
    }
}
