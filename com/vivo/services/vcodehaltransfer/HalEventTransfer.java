package com.vivo.services.vcodehaltransfer;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.IHwBinder;
import android.os.ServiceManager;
import com.vivo.common.utils.VLog;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.ArrayList;
import vendor.vivo.hardware.vcode.IEventTransfer;
import vendor.vivo.hardware.vcode.IVcode;
import vendor.vivo.hardware.vcode.V1_0.IEventTransfer;
import vivo.app.vcodehaltransfer.IVivoVcodeHalTransferService;

/* loaded from: classes.dex */
public final class HalEventTransfer extends IVivoVcodeHalTransferService.Stub {
    private static final long MAX_WAIT_COUNT = 600;
    private static final long PERIOD_WAIT_TIME = 2000;
    private static final String TAG = "VCode/HalEventTransfer";
    private static final int VCODE_HAL_DEATH_COOKIE = 110120119;
    private static final Object mLock = new Object();
    private IVcode mAidlProxy;
    private final Runnable mConnectRunnable;
    private final Handler mHandler;
    private vendor.vivo.hardware.vcode.V1_0.IVcode mHidlProxy;
    private final HalHwCodeReceiver mHwReceiver;
    private final HalCodeReceiver mReceiver;
    private int mWaitCount;

    private HalEventTransfer() {
        this.mWaitCount = 0;
        this.mAidlProxy = null;
        this.mHidlProxy = null;
        HandlerThread ht = new HandlerThread("halCode");
        ht.start();
        this.mReceiver = new HalCodeReceiver();
        this.mHwReceiver = new HalHwCodeReceiver();
        this.mHandler = new Handler(ht.getLooper());
        this.mConnectRunnable = new Runnable() { // from class: com.vivo.services.vcodehaltransfer.HalEventTransfer.1
            @Override // java.lang.Runnable
            public void run() throws InterruptedException {
                HalEventTransfer.this.tryConnect();
            }
        };
    }

    public static HalEventTransfer getInstance() {
        return Holder.INSTANCE;
    }

    private boolean connectToProxy() {
        synchronized (mLock) {
            if (this.mAidlProxy != null || this.mHidlProxy != null) {
                return true;
            }
            try {
                this.mAidlProxy = IVcode.Stub.asInterface(ServiceManager.waitForService("vendor.vivo.hardware.vcode.IVcode/default"));
            } catch (Exception e) {
                VLog.e(TAG, "registerReceiver failed", e);
                this.mAidlProxy = null;
                this.mHidlProxy = null;
            }
            if (this.mAidlProxy != null) {
                this.mAidlProxy.asBinder().linkToDeath(new DeathRecipient(), VCODE_HAL_DEATH_COOKIE);
                this.mAidlProxy.registerReceiver(this.mReceiver);
                VLog.i(TAG, "registerReceiver mAidlProxy success");
                return true;
            }
            VLog.i(TAG, "registerReceiver failed mAidlProxy is null");
            this.mHidlProxy = vendor.vivo.hardware.vcode.V1_0.IVcode.getService();
            if (this.mHidlProxy != null) {
                this.mHidlProxy.linkToDeath(new HwDeathRecipient(), 110120119L);
                this.mHidlProxy.registerReceiver(this.mHwReceiver);
                VLog.i(TAG, "registerReceiver mHidlProxy success");
                return true;
            }
            return false;
        }
    }

    public void start() {
        if (!this.mHandler.hasCallbacks(this.mConnectRunnable)) {
            this.mHandler.postDelayed(this.mConnectRunnable, 2000L);
        }
    }

    private void delay(long ms) throws InterruptedException {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void tryConnect() throws InterruptedException {
        while (true) {
            int i = this.mWaitCount;
            this.mWaitCount = i + 1;
            if (i < MAX_WAIT_COUNT) {
                if (connectToProxy()) {
                    return;
                } else {
                    delay(2000L);
                }
            } else {
                VLog.e(TAG, "skip registerReceiver for hal vcode, try 1200000");
                return;
            }
        }
    }

    private static class Holder {
        private static final HalEventTransfer INSTANCE = new HalEventTransfer();

        private Holder() {
        }
    }

    final class HalCodeReceiver extends IEventTransfer.Stub {
        HalCodeReceiver() {
        }

        @Override // vendor.vivo.hardware.vcode.IEventTransfer
        public final int getInterfaceVersion() {
            return 1;
        }

        @Override // vendor.vivo.hardware.vcode.IEventTransfer
        public final String getInterfaceHash() {
            return "69e74343cccf5db912f3c6fd09038e29312c128b";
        }

        @Override // vendor.vivo.hardware.vcode.IEventTransfer
        public void trackEvent(final String moduleId, final String eventId, final String params) {
            if (moduleId == null || eventId == null || params == null) {
                VLog.e(HalEventTransfer.TAG, "<trackEventData> invalid parameters");
                return;
            }
            synchronized (HalEventTransfer.mLock) {
                if (HalEventTransfer.this.mAidlProxy == null) {
                    VLog.e(HalEventTransfer.TAG, "<trackEventData> is not registered");
                } else {
                    VLog.d(HalEventTransfer.TAG, "<trackEvent> moduleId:" + moduleId + ", eventId:" + eventId + ", params:" + params);
                    HalEventTransfer.this.mHandler.post(new Runnable() { // from class: com.vivo.services.vcodehaltransfer.HalEventTransfer.HalCodeReceiver.1
                        @Override // java.lang.Runnable
                        public void run() {
                            try {
                                EventTransfer.getInstance().simpleEvent(moduleId, eventId, params);
                            } catch (IllegalArgumentException e) {
                            }
                        }
                    });
                }
            }
        }

        @Override // vendor.vivo.hardware.vcode.IEventTransfer
        public void trackEventData(final String moduleId, final String eventId, final String fn, final byte[] data, final int size) {
            if (moduleId == null || eventId == null || fn == null || size < 0 || data == null || data.length != size) {
                VLog.e(HalEventTransfer.TAG, "<trackEventData> invalid parameters");
                return;
            }
            synchronized (HalEventTransfer.mLock) {
                if (HalEventTransfer.this.mAidlProxy == null) {
                    VLog.e(HalEventTransfer.TAG, "<trackEventData> is not registered");
                } else {
                    VLog.d(HalEventTransfer.TAG, "<trackEvent> moduleId: " + moduleId + ", eventId: " + eventId + ", fn: " + fn + ", size: " + size);
                    HalEventTransfer.this.mHandler.post(new Runnable() { // from class: com.vivo.services.vcodehaltransfer.HalEventTransfer.HalCodeReceiver.2
                        @Override // java.lang.Runnable
                        public void run() {
                            try {
                                EventTransfer.getInstance().dataEvent(moduleId, eventId, fn, data, size);
                            } catch (IllegalArgumentException e) {
                            }
                        }
                    });
                }
            }
        }
    }

    final class DeathRecipient implements IBinder.DeathRecipient {
        DeathRecipient() {
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            synchronized (HalEventTransfer.mLock) {
                HalEventTransfer.this.mAidlProxy = null;
                HalEventTransfer.this.start();
            }
        }
    }

    final class HalHwCodeReceiver extends IEventTransfer.Stub {
        HalHwCodeReceiver() {
        }

        @Override // vendor.vivo.hardware.vcode.V1_0.IEventTransfer
        public void trackEvent(final String moduleId, final String eventId, final String params) {
            if (moduleId == null || eventId == null || params == null) {
                VLog.e(HalEventTransfer.TAG, "<trackEventData> invalid parameters");
                return;
            }
            synchronized (HalEventTransfer.mLock) {
                if (HalEventTransfer.this.mHidlProxy == null) {
                    VLog.e(HalEventTransfer.TAG, "<trackEventData> is not registered");
                } else {
                    VLog.d(HalEventTransfer.TAG, "<trackEvent> moduleId:" + moduleId + ", eventId:" + eventId + ", params:" + params);
                    HalEventTransfer.this.mHandler.post(new Runnable() { // from class: com.vivo.services.vcodehaltransfer.HalEventTransfer.HalHwCodeReceiver.1
                        @Override // java.lang.Runnable
                        public void run() {
                            try {
                                EventTransfer.getInstance().simpleEvent(moduleId, eventId, params);
                            } catch (IllegalArgumentException e) {
                            }
                        }
                    });
                }
            }
        }

        @Override // vendor.vivo.hardware.vcode.V1_0.IEventTransfer
        public void trackEventData(final String moduleId, final String eventId, final String fn, final ArrayList<Byte> data, final int size) {
            if (moduleId == null || eventId == null || fn == null || size < 0 || data == null || data.size() != size) {
                VLog.e(HalEventTransfer.TAG, "<trackEventData> invalid parameters");
                return;
            }
            synchronized (HalEventTransfer.mLock) {
                if (HalEventTransfer.this.mHidlProxy == null) {
                    VLog.e(HalEventTransfer.TAG, "<trackEventData> is not registered");
                } else {
                    VLog.d(HalEventTransfer.TAG, "<trackEvent> moduleId: " + moduleId + ", eventId: " + eventId + ", fn: " + fn + ", size: " + size);
                    HalEventTransfer.this.mHandler.post(new Runnable() { // from class: com.vivo.services.vcodehaltransfer.HalEventTransfer.HalHwCodeReceiver.2
                        @Override // java.lang.Runnable
                        public void run() {
                            try {
                                byte[] data2 = new byte[size];
                                for (int i = 0; i < size; i++) {
                                    data2[i] = ((Byte) data.get(i)).byteValue();
                                }
                                EventTransfer.getInstance().dataEvent(moduleId, eventId, fn, data2, size);
                            } catch (IllegalArgumentException e) {
                            }
                        }
                    });
                }
            }
        }
    }

    final class HwDeathRecipient implements IHwBinder.DeathRecipient {
        HwDeathRecipient() {
        }

        public void serviceDied(long cookie) {
            if (cookie == 110120119) {
                VLog.w(HalEventTransfer.TAG, "Vcode hal service died cookie:" + cookie);
                synchronized (HalEventTransfer.mLock) {
                    HalEventTransfer.this.mHidlProxy = null;
                    HalEventTransfer.this.start();
                }
            }
        }
    }
}
