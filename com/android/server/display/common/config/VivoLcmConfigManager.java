package com.android.server.display.common.config;

import android.content.Context;
import android.os.Binder;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import com.android.server.display.common.utils.LcmFeatureProvider;
import com.android.server.display.common.utils.LcmPropertyProvider;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.location.vcode.TaskGpsSession;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import vendor.vivo.hardware.lcmctl.ILcmCtl;
import vivo.common.ILcmConfigManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLcmConfigManager {
    static final String TAG = "VivoLcmConfigManager";
    private static volatile VivoLcmConfigManager mLcmConfigManager = null;
    private Context mContext;
    private final Object mLcmLock = new Object();

    private VivoLcmConfigManager(Context context) {
        this.mContext = context;
    }

    public static VivoLcmConfigManager getInstance(Context context) {
        if (mLcmConfigManager == null) {
            synchronized (VivoLcmConfigManager.class) {
                if (mLcmConfigManager == null) {
                    mLcmConfigManager = new VivoLcmConfigManager(context);
                }
            }
        }
        return mLcmConfigManager;
    }

    private void registerBinderService(String name, IBinder service) {
        if (service != null) {
            try {
                ServiceManager.addService(name, service);
                VSlog.d(TAG, "register " + name + " service ok");
            } catch (Throwable e) {
                VSlog.e(TAG, "Failure add " + name + " service" + e);
            }
        }
    }

    public void systemReady() {
        registerBinderService(LcmContext.VIVO_LCM_CONFIG_SERVICE, new BinderService());
    }

    private void testAbsLcmConfigManager() throws IllegalAccessException, NoSuchMethodException, ClassNotFoundException, SecurityException, IllegalArgumentException, InvocationTargetException {
        try {
            Class<?> absLcmConfigManagerCls = Class.forName("vivo.common.AbsLcmConfigManager");
            Method method = absLcmConfigManagerCls.getDeclaredMethod("getInstance", new Class[0]);
            method.setAccessible(true);
            Object absLcmConfigManagerInstance = method.invoke(null, new Object[0]);
            Method absIsFeatureSupport = absLcmConfigManagerCls.getDeclaredMethod("isFeatureSupport", new Class[0]);
            absIsFeatureSupport.setAccessible(true);
            boolean isFeatureSupport = ((Boolean) absIsFeatureSupport.invoke(absLcmConfigManagerInstance, new Object[0])).booleanValue();
            VSlog.d(TAG, "testAbsLcmConfigManager: isFeatureSupport " + isFeatureSupport);
            if (isFeatureSupport) {
                Method absGetFeatureVersion = absLcmConfigManagerCls.getDeclaredMethod("getFeatureVersion", new Class[0]);
                absGetFeatureVersion.setAccessible(true);
                String featureVersion = (String) absGetFeatureVersion.invoke(absLcmConfigManagerInstance, new Object[0]);
                VSlog.d(TAG, "testAbsLcmConfigManager: featureVersion = " + featureVersion);
                Method absHasFeature = absLcmConfigManagerCls.getDeclaredMethod("hasFeature", String.class);
                absHasFeature.setAccessible(true);
                boolean bAutoCctEnable = ((Boolean) absHasFeature.invoke(absLcmConfigManagerInstance, "vivo.hardware.autoeyecct")).booleanValue();
                VSlog.d(TAG, "testAbsLcmConfigManager: bAutoCctEnable = " + bAutoCctEnable);
                Method absGetFeatureAttribute = absLcmConfigManagerCls.getDeclaredMethod("getFeatureAttribute", String.class, String.class, String.class);
                absGetFeatureAttribute.setAccessible(true);
                String cct_max_value = (String) absGetFeatureAttribute.invoke(absLcmConfigManagerInstance, "autoeyecct", "cct_max_value", TaskGpsSession.OUTDOOR);
                VSlog.d(TAG, "testAbsLcmConfigManager: cct_max_value = " + cct_max_value);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "testAbsLcmConfigManager failed: " + e);
        }
    }

    private void testProp() {
        String prop = LcmPropertyProvider.getProp("persist.vivo.phone.panel_gray_limit", "0");
        VSlog.d(TAG, "testProp: panel_gray_limit=" + prop);
        boolean bRet = LcmPropertyProvider.setProp("persist.vivo.phone.panel_gray_limit", "8");
        VSlog.d(TAG, "testProp: setProp bRet=" + bRet);
    }

    private void testLcmCtlFeature() {
        ILcmCtl lcmCtlService = VivoLcmUtils.getAidlLcmCtl();
        if (lcmCtlService != null) {
            try {
                boolean bCct = lcmCtlService.hasFeature("vivo.hardware.autoeyecct");
                String cct_max_value = lcmCtlService.getFeatureAttribute("vivo.hardware.autoeyecct", "cct_max_value", TaskGpsSession.OUTDOOR);
                VSlog.d(TAG, "testLcmCtlFeature: bCct=" + bCct + " cct_max_value=" + cct_max_value);
                String panel_type = lcmCtlService.getProp(LcmProperty.PANEL_TYPE, "null");
                boolean bUpdate = lcmCtlService.setProp("persist.vivo.phone.panel_gray_limit", "7");
                VSlog.d(TAG, "testLcmCtlFeature: panel_type=" + panel_type + " bUpdate=" + bUpdate);
                String context = lcmCtlService.readStringFromFile("/odm/etc/LcmConfig/LcmFeature.json");
                VSlog.d(TAG, "testLcmCtlFeature: readStringFromFile=" + context);
            } catch (RemoteException e) {
                VSlog.e(TAG, "Failed to call getAidlLcmCtl", e);
            }
        }
    }

    public class BinderService extends ILcmConfigManager.Stub {
        public BinderService() {
        }

        public boolean isFeatureSupport() {
            long token = Binder.clearCallingIdentity();
            try {
                return LcmFeatureProvider.isFeatureSupport();
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public String getFeatureVersion() {
            long token = Binder.clearCallingIdentity();
            try {
                return LcmFeatureProvider.getFeatureVersion();
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public boolean hasFeature(String feature) {
            long token = Binder.clearCallingIdentity();
            try {
                return LcmFeatureProvider.hasFeature(feature);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public String getFeatureAttribute(String feature, String attr, String defaultValue) {
            long token = Binder.clearCallingIdentity();
            try {
                return LcmFeatureProvider.getFeatureAttribute(feature, attr, defaultValue);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public boolean isPropSupport() {
            long token = Binder.clearCallingIdentity();
            try {
                return LcmPropertyProvider.isPropSupport();
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public boolean hasProperty(String prop) {
            long token = Binder.clearCallingIdentity();
            try {
                return LcmPropertyProvider.hasProperty(prop);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public String getPropVersion() {
            long token = Binder.clearCallingIdentity();
            try {
                return LcmPropertyProvider.getPropVersion();
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public String getProp(String prop, String defaultValue) {
            long token = Binder.clearCallingIdentity();
            try {
                return LcmPropertyProvider.getProp(prop, defaultValue);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public boolean setProp(String prop, String value) {
            long token = Binder.clearCallingIdentity();
            try {
                return LcmPropertyProvider.setProp(prop, value);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }
    }
}
