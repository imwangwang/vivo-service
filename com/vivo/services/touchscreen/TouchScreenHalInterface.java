package com.vivo.services.touchscreen;

import android.os.RemoteException;
import android.os.ServiceManager;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import vendor.vivo.hardware.bbkts.IBbktsAidl;
import vendor.vivo.hardware.bbkts.V1_0.IBbkts;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class TouchScreenHalInterface {
    private static final String TAG = "BBKTouchScreenServiceService";
    private static final Object mVtsLock = new Object();
    private static IBbkts mVtsHal = null;
    private static IBbktsAidl mVtsAidl = null;
    public static boolean isSupportAidl = isSupporAidlService();

    private static IBbkts getIBbktsService() {
        synchronized (mVtsLock) {
            if (mVtsHal == null) {
                try {
                    mVtsHal = IBbkts.getService();
                } catch (RemoteException e) {
                    mVtsHal = null;
                    e.printStackTrace();
                }
            }
        }
        return mVtsHal;
    }

    private static boolean isSupporAidlService() {
        IBbktsAidl aidlService = getAidlService();
        if (aidlService != null) {
            VSlog.d(TAG, "support AIDL service");
            return true;
        }
        getIBbktsService();
        VSlog.d(TAG, "support HIDL service");
        return false;
    }

    private static IBbktsAidl getAidlService() {
        if (mVtsAidl == null) {
            try {
                mVtsAidl = IBbktsAidl.Stub.asInterface(ServiceManager.checkService("vendor.vivo.hardware.bbkts.IBbktsAidl/default"));
                if (mVtsAidl == null) {
                    VSlog.i(TAG, "bbkts AIDL service not exsit");
                } else {
                    VSlog.i(TAG, "bbkts AIDL Service  exsit!!!");
                }
            } catch (Exception e) {
                mVtsAidl = null;
                e.printStackTrace();
            }
        }
        return mVtsAidl;
    }

    public static void testAidl() {
        IBbktsAidl service = getAidlService();
        if (service == null) {
            VSlog.i(TAG, "getbbktsAIDL Service  fail!!!");
            return;
        }
        VSlog.i(TAG, "getbbktsAIDL Service  success!!!");
        if (service != null) {
            try {
                service.gesture_switch(5);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
    }

    public static String touchScreenGetDevicesInfo(final int index, final String cmd) throws ExecutionException, InterruptedException, TimeoutException {
        VSlog.i(TAG, "touchScreenGetDevicesInfo index " + index + " cmd " + cmd);
        CompletableFuture<String> future = CompletableFuture.supplyAsync(new Supplier() { // from class: com.vivo.services.touchscreen.TouchScreenHalInterface$$ExternalSyntheticLambda4
            @Override // java.util.function.Supplier
            public final Object get() {
                return TouchScreenHalInterface.lambda$touchScreenGetDevicesInfo$0(index, cmd);
            }
        });
        try {
            String res = future.get(1000L, TimeUnit.MILLISECONDS);
            return res;
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            VSlog.e(TAG, "result error");
            return "result exception";
        }
    }

    static /* synthetic */ String lambda$touchScreenGetDevicesInfo$0(int index, String cmd) {
        try {
            if (mVtsAidl != null) {
                return mVtsAidl.getVtsDevicesInfo(index, cmd);
            }
            if (mVtsHal != null) {
                return mVtsHal.getVtsDevicesInfo(index, cmd);
            }
            return "get interface err";
        } catch (RemoteException e) {
            VSlog.e(TAG, "GetDevicesInfo error");
            return "GetVtsDevicesInfo error";
        }
    }

    public static String vtsSysFileRead(final int index, final String node) throws ExecutionException, InterruptedException, TimeoutException {
        VSlog.i(TAG, "touchScreenSysFileRead index " + index + " " + node);
        CompletableFuture<String> future = CompletableFuture.supplyAsync(new Supplier() { // from class: com.vivo.services.touchscreen.TouchScreenHalInterface$$ExternalSyntheticLambda1
            @Override // java.util.function.Supplier
            public final Object get() {
                return TouchScreenHalInterface.lambda$vtsSysFileRead$1(index, node);
            }
        });
        try {
            String res = future.get(1000L, TimeUnit.MILLISECONDS);
            return res;
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            VSlog.e(TAG, "result error");
            return "result exception";
        }
    }

    static /* synthetic */ String lambda$vtsSysFileRead$1(int index, String node) {
        try {
            if (mVtsAidl != null) {
                return mVtsAidl.vtsSysFileRead(index, node);
            }
            if (mVtsHal != null) {
                return mVtsHal.vtsSysFileRead(index, node);
            }
            return "get interface err";
        } catch (RemoteException e) {
            VSlog.e(TAG, "vtsSysFileRead error");
            return "vtsSysFileRead error";
        }
    }

    public static int vtsSysFileWrite(final int index, final String node, final String cmd) {
        VSlog.i(TAG, "touchScreenSysFileWrite index " + index + " " + node + " cmd " + cmd);
        CompletableFuture<Integer> future = CompletableFuture.supplyAsync(new Supplier() { // from class: com.vivo.services.touchscreen.TouchScreenHalInterface$$ExternalSyntheticLambda3
            @Override // java.util.function.Supplier
            public final Object get() {
                return TouchScreenHalInterface.lambda$vtsSysFileWrite$2(index, node, cmd);
            }
        });
        try {
            int ret = future.get(1000L, TimeUnit.MILLISECONDS).intValue();
            return ret;
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            VSlog.e(TAG, "vtsSysFileWrite error");
            return -1;
        }
    }

    static /* synthetic */ Integer lambda$vtsSysFileWrite$2(int index, String node, String cmd) {
        try {
            if (mVtsAidl != null) {
                return Integer.valueOf(mVtsAidl.vtsSysFileWrite(index, node, cmd));
            }
            if (mVtsHal != null) {
                return Integer.valueOf(mVtsHal.vtsSysFileWrite(index, node, cmd));
            }
            return -1;
        } catch (RemoteException e) {
            VSlog.e(TAG, "vtsSysFileWrite error");
            return -1;
        }
    }

    public static String touchScreenSysFileRead(final String node) throws ExecutionException, InterruptedException, TimeoutException {
        VSlog.i(TAG, "touchScreenSysFileRead " + node);
        CompletableFuture<String> future = CompletableFuture.supplyAsync(new Supplier() { // from class: com.vivo.services.touchscreen.TouchScreenHalInterface$$ExternalSyntheticLambda2
            @Override // java.util.function.Supplier
            public final Object get() {
                return TouchScreenHalInterface.lambda$touchScreenSysFileRead$3(node);
            }
        });
        try {
            String res = future.get(1000L, TimeUnit.MILLISECONDS);
            return res;
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            VSlog.e(TAG, "result error");
            return "result exception";
        }
    }

    static /* synthetic */ String lambda$touchScreenSysFileRead$3(String node) {
        try {
            if (mVtsAidl != null) {
                return mVtsAidl.touchScreenSysFileRead(node);
            }
            if (mVtsHal != null) {
                return mVtsHal.touchScreenSysFileRead(node);
            }
            return "get interface err";
        } catch (RemoteException e) {
            VSlog.e(TAG, "touchScreenSysFileRead error");
            return "touchScreenSysFileRead error";
        }
    }

    public static int touchScreenSysFileWrite(String node, String cmd) {
        VSlog.i(TAG, "touchScreenSysFileWrite " + node + " cmd " + cmd);
        try {
            if (mVtsAidl != null) {
                return mVtsAidl.touchScreenSysFileWrite(node, cmd);
            }
            if (mVtsHal != null) {
                return mVtsHal.touchScreenSysFileWrite(node, cmd);
            }
            return -201;
        } catch (RemoteException | IllegalStateException e) {
            VSlog.e(TAG, "touchScreenSysFileWrite error");
            return -202;
        }
    }

    public static void touchScreenSysFileWriteNonblocking(final String node, final String cmd) {
        CompletableFuture.supplyAsync(new Supplier() { // from class: com.vivo.services.touchscreen.TouchScreenHalInterface$$ExternalSyntheticLambda0
            @Override // java.util.function.Supplier
            public final Object get() {
                return TouchScreenHalInterface.lambda$touchScreenSysFileWriteNonblocking$4(node, cmd);
            }
        });
    }

    static /* synthetic */ Integer lambda$touchScreenSysFileWriteNonblocking$4(String node, String cmd) {
        try {
            if (mVtsAidl != null) {
                return Integer.valueOf(mVtsAidl.touchScreenSysFileWrite(node, cmd));
            }
            if (mVtsHal == null) {
                VSlog.e(TAG, "aidl or hal is error");
                return -1;
            }
            return Integer.valueOf(mVtsHal.touchScreenSysFileWrite(node, cmd));
        } catch (RemoteException e) {
            VSlog.e(TAG, "touchScreenSysFileWrite error");
            return -1;
        }
    }
}
