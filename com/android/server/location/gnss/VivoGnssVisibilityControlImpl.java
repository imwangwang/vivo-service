package com.android.server.location.gnss;

import com.android.server.location.vcode.VivoLocationVCodeManager;

/* loaded from: classes.dex */
public class VivoGnssVisibilityControlImpl implements IVivoGnssVisibilityControl {
    private static volatile VivoGnssVisibilityControlImpl sInstance = null;

    public static VivoGnssVisibilityControlImpl getInstance() {
        if (sInstance == null) {
            synchronized (VivoGnssVisibilityControlImpl.class) {
                if (sInstance == null) {
                    sInstance = new VivoGnssVisibilityControlImpl();
                }
            }
        }
        return sInstance;
    }

    private VivoGnssVisibilityControlImpl() {
    }

    public void reportNfwNotification(String proxyAppPackageName, byte protocolStack, String otherProtocolStackName, byte requestor, String requestorId, byte responseType, boolean inEmergencyMode, boolean isCachedLocation) {
        VivoLocationVCodeManager.getInstance().reportNfwNotification(proxyAppPackageName, protocolStack, otherProtocolStackName, requestor, requestorId, responseType, inEmergencyMode, isCachedLocation);
    }
}
