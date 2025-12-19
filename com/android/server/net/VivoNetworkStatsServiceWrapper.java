package com.android.server.net;

import android.content.Context;
import android.net.NetworkTemplate;
import android.os.SystemProperties;
import com.android.internal.os.SystemServerClassLoaderFactory;
import com.android.server.SystemService;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import dalvik.system.PathClassLoader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetworkStatsServiceWrapper implements IVivoNetworkStatsServiceWrapper {
    private static final String CLASS_NETWORKSTATS = "android.net.NetworkStats";
    private static final String CLASS_NETWORKSTATSFACTORY = "android.net.connectivity.com.android.server.net.NetworkStatsFactory";
    private static final String CONNECTIVITY_SERVICE_APEX_PATH = "/apex/com.android.tethering/javalib/service-connectivity.jar";
    private static final String STATS_SERVICE = "android.net.connectivity.com.android.server.net.NetworkStatsService";
    private static final String STATS_SERVICE_INITIALIZER = "com.android.server.NetworkStatsServiceInitializer";
    private static final String TAG = "VivoNetworkStatsServiceWrapper";
    private static VivoNetworkStatsServiceWrapper sInstance;
    private Context mContext;
    private SystemService mInitializer;
    private Method mMethod_getIfaceStats;
    private PathClassLoader mPathClassLoader;
    private Class mStatsClazz;
    private Class mStatsFactoryClazz;
    private Object mStatsService;
    private Class mStatsServiceClazz;

    private VivoNetworkStatsServiceWrapper(Context context, SystemService systemService) throws NoSuchFieldException {
        this.mContext = context;
        this.mInitializer = systemService;
        initStatsService();
    }

    public static VivoNetworkStatsServiceWrapper init(Context context, SystemService systemService) {
        sInstance = new VivoNetworkStatsServiceWrapper(context, systemService);
        return sInstance;
    }

    public static VivoNetworkStatsServiceWrapper getInstance() {
        return sInstance;
    }

    private void initStatsService() throws NoSuchFieldException {
        if (SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals(LcmProperty.DEFAULT_SYS_LOG_CTRL)) {
            try {
                this.mPathClassLoader = SystemServerClassLoaderFactory.getOrCreateClassLoader(CONNECTIVITY_SERVICE_APEX_PATH, getClass().getClassLoader(), false);
                Class initializer = loadClassFromLoader(STATS_SERVICE_INITIALIZER, this.mPathClassLoader);
                Field statsServiceField = initializer.getDeclaredField("mStatsService");
                statsServiceField.setAccessible(true);
                this.mStatsService = statsServiceField.get(this.mInitializer);
                this.mStatsServiceClazz = loadClassFromLoader(STATS_SERVICE, this.mPathClassLoader);
                this.mStatsFactoryClazz = loadClassFromLoader(CLASS_NETWORKSTATSFACTORY, this.mPathClassLoader);
                this.mStatsClazz = loadClassFromLoader(CLASS_NETWORKSTATS, this.mPathClassLoader);
                this.mMethod_getIfaceStats = this.mStatsServiceClazz.getMethod("getIfaceStats", String.class, Integer.TYPE);
                this.mMethod_getIfaceStats.setAccessible(true);
                VSlog.d(TAG, "VivoNetworkStatsServiceWrapper init success.");
            } catch (Exception e) {
                VSlog.e(TAG, e.toString());
            }
        }
    }

    private Class<SystemService> loadClassFromLoader(String className, ClassLoader classLoader) {
        try {
            return Class.forName(className, true, classLoader);
        } catch (Exception e) {
            VSlog.e(TAG, e.toString());
            return null;
        }
    }

    public VivoNetworkStatsWrapper getSummaryForAllUid(NetworkTemplate template, long start, long end, boolean includeTags) throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
        VivoNetworkStatsWrapper networkStatsWrapper = new VivoNetworkStatsWrapper(null, null);
        if (this.mStatsService != null && this.mStatsServiceClazz != null) {
            try {
                Method method_getSummaryForAllUid = this.mStatsServiceClazz.getMethod("getSummaryForAllUid", NetworkTemplate.class, Long.TYPE, Long.TYPE, Boolean.TYPE);
                method_getSummaryForAllUid.setAccessible(true);
                Object netStats = method_getSummaryForAllUid.invoke(this.mStatsService, template, Long.valueOf(start), Long.valueOf(end), Boolean.valueOf(includeTags));
                return new VivoNetworkStatsWrapper(netStats, this.mPathClassLoader);
            } catch (Exception e) {
                VSlog.e(TAG, e.toString());
                return networkStatsWrapper;
            }
        }
        return networkStatsWrapper;
    }

    public VivoNetworkStatsWrapper nativeVivoReadNetworkStatsAppUid(long elapsedRealtime, int initialSize) throws IllegalAccessException, NoSuchMethodException, InstantiationException, SecurityException, IllegalArgumentException, InvocationTargetException {
        VivoNetworkStatsWrapper networkStatsWrapper = new VivoNetworkStatsWrapper(null, null);
        if (this.mStatsFactoryClazz != null && this.mStatsClazz != null) {
            try {
                Constructor constructor = this.mStatsClazz.getConstructor(Long.TYPE, Integer.TYPE);
                Object networkStats = constructor.newInstance(Long.valueOf(elapsedRealtime), Integer.valueOf(initialSize));
                Method nativeVivoReadNetworkStatsAppUid = this.mStatsFactoryClazz.getMethod("nativeVivoReadNetworkStatsAppUid", this.mStatsClazz);
                nativeVivoReadNetworkStatsAppUid.setAccessible(true);
                nativeVivoReadNetworkStatsAppUid.invoke(null, networkStats);
                return new VivoNetworkStatsWrapper(networkStats, this.mPathClassLoader);
            } catch (Exception e) {
                VSlog.e(TAG, e.toString());
                return networkStatsWrapper;
            }
        }
        return networkStatsWrapper;
    }

    public VivoNetworkStatsWrapper nativeVivoReadNetworkStatsAppUidGlobal(long elapsedRealtime, int initialSize) throws IllegalAccessException, NoSuchMethodException, InstantiationException, SecurityException, IllegalArgumentException, InvocationTargetException {
        VivoNetworkStatsWrapper networkStatsWrapper = new VivoNetworkStatsWrapper(null, null);
        if (this.mStatsFactoryClazz != null && this.mStatsClazz != null) {
            try {
                Constructor constructor = this.mStatsClazz.getConstructor(Long.TYPE, Integer.TYPE);
                Object networkStats = constructor.newInstance(Long.valueOf(elapsedRealtime), Integer.valueOf(initialSize));
                Method nativeVivoReadNetworkStatsAppUidGlobal = this.mStatsFactoryClazz.getMethod("nativeVivoReadNetworkStatsAppUidGlobal", this.mStatsClazz);
                nativeVivoReadNetworkStatsAppUidGlobal.setAccessible(true);
                nativeVivoReadNetworkStatsAppUidGlobal.invoke(null, networkStats);
                return new VivoNetworkStatsWrapper(networkStats, this.mPathClassLoader);
            } catch (Exception e) {
                VSlog.e(TAG, e.toString());
                return networkStatsWrapper;
            }
        }
        return networkStatsWrapper;
    }

    public long getIfaceStats(String iface, int type) {
        if (this.mStatsService == null || this.mMethod_getIfaceStats == null) {
            return 0L;
        }
        try {
            long stats = ((Long) this.mMethod_getIfaceStats.invoke(this.mStatsService, iface, Integer.valueOf(type))).longValue();
            return stats;
        } catch (Exception e) {
            VSlog.e(TAG, e.toString());
            return 0L;
        }
    }
}
