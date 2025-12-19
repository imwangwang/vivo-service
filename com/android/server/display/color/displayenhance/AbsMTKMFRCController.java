package com.android.server.display.color.displayenhance;

import java.lang.reflect.Method;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public abstract class AbsMTKMFRCController {
    static final String TAG = "AbsMTKMFRCController";
    private static AbsMTKMFRCController sAbsMTKMFRCController = null;
    private static final Object mLock = new Object();

    public abstract int getMTKMFRCConfigure(int i, int[] iArr, int i2);

    public abstract int setMTKMFRCConfigure(int i, int[] iArr, int i2);

    public static AbsMTKMFRCController getInstance() {
        AbsMTKMFRCController absMTKMFRCController;
        VSlog.d(TAG, "sAbsVivoDisplayEnhanceManager getInstance");
        if (sAbsMTKMFRCController != null) {
            return sAbsMTKMFRCController;
        }
        synchronized (mLock) {
            if (sAbsMTKMFRCController == null) {
                try {
                    Class<?> clazz = Class.forName("com.android.server.display.color.displayenhance.MTKMFRCController");
                    Method getInstanceMethod = clazz.getMethod("getInstance", new Class[0]);
                    sAbsMTKMFRCController = (AbsMTKMFRCController) getInstanceMethod.invoke(null, new Object[0]);
                } catch (Exception e) {
                    VSlog.e(TAG, "MTKMFRCController get error!!!");
                    sAbsMTKMFRCController = null;
                }
                absMTKMFRCController = sAbsMTKMFRCController;
            } else {
                absMTKMFRCController = sAbsMTKMFRCController;
            }
        }
        return absMTKMFRCController;
    }
}
