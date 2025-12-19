package com.android.server.net;

import com.android.server.SystemService;
import dalvik.system.PathClassLoader;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class VivoNetworkStatsWrapper {
    private static final String CLASS_NETWORKSTATS = "android.net.NetworkStats";
    private static final String METHOD_GETVALUES = "getValues";
    private static final String METHOD_SIZE = "size";
    private static final String METHOD_SUBTRACT = "subtract";
    public static final int SET_DEFAULT = 0;
    private static final String TAG = "VivoNetworkStatsWrapper";
    private static Method mMethod_getValues;
    private static Method mMethod_size;
    private static Method mMethod_subtract;
    public Object mNetworkStats;
    private PathClassLoader mPathClassLoader;

    public VivoNetworkStatsWrapper(Object networkStats, PathClassLoader pathClassLoader) {
        this.mNetworkStats = networkStats;
        this.mPathClassLoader = pathClassLoader;
        init();
    }

    private synchronized void init() {
        try {
        } catch (Exception e) {
            VSlog.e(TAG, e.toString());
        }
        if (this.mNetworkStats != null && mMethod_subtract == null) {
            Class clazz = loadClassFromLoader(CLASS_NETWORKSTATS, this.mPathClassLoader);
            mMethod_getValues = clazz.getMethod(METHOD_GETVALUES, Integer.TYPE, Class.forName(VivoEntryWrapper.CLASS_ENTRY));
            mMethod_getValues.setAccessible(true);
            mMethod_size = clazz.getMethod("size", new Class[0]);
            mMethod_subtract = clazz.getMethod(METHOD_SUBTRACT, Class.forName(CLASS_NETWORKSTATS));
            mMethod_subtract.setAccessible(true);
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

    public int size() {
        if (this.mNetworkStats == null || mMethod_size == null) {
            return 0;
        }
        try {
            int size = ((Integer) mMethod_size.invoke(this.mNetworkStats, new Object[0])).intValue();
            return size;
        } catch (Exception e) {
            VSlog.e(TAG, e.toString());
            return 0;
        }
    }

    public VivoEntryWrapper getValues(int i) throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
        if (this.mNetworkStats == null || mMethod_getValues == null) {
            return null;
        }
        try {
            Object object = mMethod_getValues.invoke(this.mNetworkStats, Integer.valueOf(i), null);
            VivoEntryWrapper entryWrapper = new VivoEntryWrapper(object, this.mPathClassLoader);
            return entryWrapper;
        } catch (Exception e) {
            VSlog.e(TAG, e.toString());
            return null;
        }
    }

    public VivoNetworkStatsWrapper subtract(VivoNetworkStatsWrapper networkstats) throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
        if (this.mNetworkStats == null || mMethod_subtract == null) {
            return null;
        }
        try {
            Object object = mMethod_subtract.invoke(this.mNetworkStats, networkstats.mNetworkStats);
            VivoNetworkStatsWrapper networkStatsWrapper = new VivoNetworkStatsWrapper(object, this.mPathClassLoader);
            return networkStatsWrapper;
        } catch (Exception e) {
            VSlog.e(TAG, e.toString());
            return null;
        }
    }

    public static class VivoEntryWrapper {
        public static final String CLASS_ENTRY = "android.net.NetworkStats$Entry";
        private static final String FIELD_IFACE = "iface";
        private static final String FIELD_RXBYTES = "rxBytes";
        private static final String FIELD_RXPACKETS = "rxPackets";
        private static final String FIELD_SET = "set";
        private static final String FIELD_TXBYTES = "txBytes";
        private static final String FIELD_TXPACKETS = "txPackets";
        private static final String FIELD_UID = "uid";
        private static Field mField_iface;
        private static Field mField_rxBytes;
        private static Field mField_rxPackets;
        private static Field mField_set;
        private static Field mField_txBytes;
        private static Field mField_txPackets;
        private static Field mField_uid;
        private Object mEntry;
        private PathClassLoader mPathClassLoader;

        public VivoEntryWrapper(Object entry, PathClassLoader pathClassLoader) {
            this.mEntry = entry;
            this.mPathClassLoader = pathClassLoader;
            init();
        }

        private synchronized void init() {
            try {
            } catch (Exception e) {
                VSlog.e(VivoNetworkStatsWrapper.TAG, e.toString());
            }
            if (this.mEntry != null && mField_txPackets == null) {
                Class clazz = loadClassFromLoader(CLASS_ENTRY, this.mPathClassLoader);
                mField_rxBytes = clazz.getField(FIELD_RXBYTES);
                mField_rxBytes.setAccessible(true);
                mField_txBytes = clazz.getField(FIELD_TXBYTES);
                mField_txBytes.setAccessible(true);
                mField_uid = clazz.getField("uid");
                mField_uid.setAccessible(true);
                mField_set = clazz.getField(FIELD_SET);
                mField_set.setAccessible(true);
                mField_iface = clazz.getField(FIELD_IFACE);
                mField_iface.setAccessible(true);
                mField_rxPackets = clazz.getField(FIELD_RXPACKETS);
                mField_rxPackets.setAccessible(true);
                mField_txPackets = clazz.getField(FIELD_TXPACKETS);
                mField_txPackets.setAccessible(true);
            }
        }

        private Class<SystemService> loadClassFromLoader(String className, ClassLoader classLoader) {
            try {
                return Class.forName(className, true, classLoader);
            } catch (Exception e) {
                VSlog.e(VivoNetworkStatsWrapper.TAG, e.toString());
                return null;
            }
        }

        public long getRxBytes() {
            if (this.mEntry != null && mField_rxBytes != null) {
                try {
                    return ((Long) mField_rxBytes.get(this.mEntry)).longValue();
                } catch (Exception e) {
                    VSlog.e(VivoNetworkStatsWrapper.TAG, e.toString());
                    return 0L;
                }
            }
            return 0L;
        }

        public long getTxBytes() {
            if (this.mEntry != null && mField_txBytes != null) {
                try {
                    return ((Long) mField_txBytes.get(this.mEntry)).longValue();
                } catch (Exception e) {
                    VSlog.e(VivoNetworkStatsWrapper.TAG, e.toString());
                    return 0L;
                }
            }
            return 0L;
        }

        public int getUid() {
            if (this.mEntry != null && mField_uid != null) {
                try {
                    return ((Integer) mField_uid.get(this.mEntry)).intValue();
                } catch (Exception e) {
                    VSlog.e(VivoNetworkStatsWrapper.TAG, e.toString());
                    return 0;
                }
            }
            return 0;
        }

        public int getSet() {
            if (this.mEntry != null && mField_set != null) {
                try {
                    return ((Integer) mField_set.get(this.mEntry)).intValue();
                } catch (Exception e) {
                    VSlog.e(VivoNetworkStatsWrapper.TAG, e.toString());
                    return 0;
                }
            }
            return 0;
        }

        public String getIface() {
            if (this.mEntry != null && mField_iface != null) {
                try {
                    return (String) mField_iface.get(this.mEntry);
                } catch (Exception e) {
                    VSlog.e(VivoNetworkStatsWrapper.TAG, e.toString());
                    return "";
                }
            }
            return "";
        }

        public long getRxPackets() {
            if (this.mEntry != null && mField_rxPackets != null) {
                try {
                    return ((Long) mField_rxPackets.get(this.mEntry)).longValue();
                } catch (Exception e) {
                    VSlog.e(VivoNetworkStatsWrapper.TAG, e.toString());
                    return 0L;
                }
            }
            return 0L;
        }

        public long getTxPackets() {
            if (this.mEntry != null && mField_txPackets != null) {
                try {
                    return ((Long) mField_txPackets.get(this.mEntry)).longValue();
                } catch (Exception e) {
                    VSlog.e(VivoNetworkStatsWrapper.TAG, e.toString());
                    return 0L;
                }
            }
            return 0L;
        }
    }
}
