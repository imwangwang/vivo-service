package com.android.server.location;

import android.location.Location;
import android.os.Bundle;
import com.vivo.services.qos.QoSConstants;

/* loaded from: classes.dex */
public class VivoLocationUtils {
    public static boolean isLocationValid(Location mLocation) {
        if (mLocation == null || mLocation.isMock() || !mLocation.isComplete()) {
            return false;
        }
        return true;
    }

    public static boolean isFakeGNSS(Location mLocation) {
        Bundle mBundle;
        if (mLocation == null || (mBundle = mLocation.getExtras()) == null) {
            return false;
        }
        String source = mBundle.getString(QoSConstants.BUNDLE_KEY_COMPILE_SOURCE);
        return "vivo_nlp".equals(source) || "com.amap.android.location".equals(source) || "com.baidu.map.location".equals(source);
    }

    public static boolean isCellLocation(Location mLocation) {
        Bundle mBundle;
        if (mLocation != null && (mBundle = mLocation.getExtras()) != null) {
            if ("cl".equals(mBundle.getString("netType")) || "1".equals(mBundle.getString("isC")) || "3".equals(mBundle.getString("reType"))) {
                return true;
            }
            if ("vivo_nlp".equals(mBundle.getString(QoSConstants.BUNDLE_KEY_COMPILE_SOURCE)) && ("2".equals(mBundle.getString("type")) || "3".equals(mBundle.getString("type")) || !"new".equals(mBundle.getString("fuse_type")))) {
                return true;
            }
        }
        return false;
    }
}
