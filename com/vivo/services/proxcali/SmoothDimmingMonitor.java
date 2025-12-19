package com.vivo.services.proxcali;

import android.content.Context;
import android.os.Process;
import android.os.RemoteException;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.sensor.implement.VivoSensorImpl;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.NoSuchElementException;
import vendor.pixelworks.hardware.display.V1_0.IIris;
import vendor.pixelworks.hardware.display.V1_0.IIrisCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SmoothDimmingMonitor {
    private static final String TAG = "SmoothDimmingMonitor";
    private final Context mContext;
    private IrisCallback mIrisCallback = new IrisCallback();
    private IIris mIrisService = null;
    private Method mapLcm2IrisLevel = null;

    public SmoothDimmingMonitor(Context context) {
        this.mContext = context;
        if (SensorConfig.useSmoothDimming()) {
            registerIrisCallback();
        }
    }

    private void registerIrisCallback() {
        int mCookie = (Process.myPid() << 16) + Process.myUid();
        IIris iris = getIrisService();
        if (iris == null) {
            VSlog.e(TAG, "can't get IIris");
            return;
        }
        try {
            iris.registerCallback2(mCookie, this.mIrisCallback);
        } catch (Exception e) {
            VSlog.e(TAG, "Access IIris failed", e);
        }
    }

    private synchronized IIris getIrisService() {
        if (this.mIrisService == null) {
            try {
                this.mIrisService = IIris.getService();
            } catch (NoSuchElementException e) {
                VSlog.e(TAG, "IIris service is not available");
                return null;
            } catch (Exception e2) {
                VSlog.e(TAG, "Access IIris failed", e2);
                return null;
            }
        }
        return this.mIrisService;
    }

    class IrisCallback extends IIrisCallback.Stub {
        IrisCallback() {
        }

        @Override // vendor.pixelworks.hardware.display.V1_0.IIrisCallback
        public void onFeatureChanged(int type, ArrayList<Integer> values) throws RemoteException {
            int level = 0;
            if (type == 82 || type == 514) {
                try {
                    try {
                        if (values.size() > 2) {
                            level = values.get(1).intValue();
                            values.get(2).intValue();
                        }
                    } catch (Exception e) {
                        VSlog.e(SmoothDimmingMonitor.TAG, "onBrightnessChanged level error occurs");
                    }
                } finally {
                    VivoSensorImpl.getInstance(SmoothDimmingMonitor.this.mContext).setSmoothBrightness(level);
                }
            }
        }
    }
}
