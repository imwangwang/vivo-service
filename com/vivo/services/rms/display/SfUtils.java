package com.vivo.services.rms.display;

import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public final class SfUtils {
    private static final int ENABLE_VIVO_FRAME_RATE = 110050;
    private static final int FRAME_RATE_MANAGER_BEGIN = 110050;
    private static final int GET_SF_IDLE_STATUS = 2;
    private static final int GET_SF_VSYNC_RATE = 110053;
    private static final int GET_VSYNC_PERIOD = 110052;
    private static final int IS_INTERNAL_DISPLAY = 110054;
    private static final int REFRESH_RATE_MANAGER_BEGIN = 1;
    private static final int REFRESH_RATE_MANAGER_END = 110149;
    private static final int SET_APP_FPS_INFO = 110055;
    private static final int SET_COMPOSITE_INFO = 110056;
    private static final int SET_IDLE_TIMER_CONFIG = 110058;
    private static final int SET_PROMOTION_APP_TYPES = 110062;
    private static final int SET_PROMOTION_CONFIG = 110057;
    private static final int SET_PROMOTION_PROC_STATES = 110061;
    private static final int SET_REFRESH_RATE_MANAGER_SERVER = 110060;
    private static final int SET_VIVO_FRAMERATE = 110066;
    private static final int SET_VSYNC_DFPS = 110051;
    private static final String SURFACEFLINGER_DESCRIPTOR = "android.ui.ISurfaceComposer";
    private static final String SURFACEFLINGER_NAME = "SurfaceFlinger";
    private static final String TAG = "SfUtils";

    private static class Service {
        private static final IBinder INSTANCE = ServiceManager.checkService("SurfaceFlinger");

        private Service() {
        }
    }

    public static void setDFps(int fps, IBinder token) {
        if (Service.INSTANCE == null || token == null) {
            return;
        }
        Parcel data = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken(SURFACEFLINGER_DESCRIPTOR);
                data.writeInt(fps);
                data.writeStrongBinder(token);
                Service.INSTANCE.transact(SET_VSYNC_DFPS, data, null, 0);
            } catch (Exception e) {
                VLog.e(TAG, String.format("setDFps %d error=%s", Integer.valueOf(fps), e.getMessage()));
            }
        } finally {
            data.recycle();
        }
    }

    public static void setAppFpsInfo(int pid, int appFps, int limitFps, int flags) {
        if (Service.INSTANCE == null) {
            return;
        }
        Parcel data = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken(SURFACEFLINGER_DESCRIPTOR);
                data.writeInt(pid);
                data.writeInt(appFps);
                data.writeInt(limitFps);
                data.writeInt(flags);
                Service.INSTANCE.transact(SET_APP_FPS_INFO, data, null, 1);
            } catch (Exception e) {
                VLog.e(TAG, "setAppFpsInfo error : ", e);
            }
        } finally {
            data.recycle();
        }
    }

    public static void setCompositeInfo(IBinder token, int fps, int supportPhysicalDisplay) {
        if (Service.INSTANCE == null || token == null) {
            return;
        }
        Parcel data = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken(SURFACEFLINGER_DESCRIPTOR);
                data.writeStrongBinder(token);
                data.writeInt(fps);
                data.writeInt(supportPhysicalDisplay);
                Service.INSTANCE.transact(SET_COMPOSITE_INFO, data, null, 1);
            } catch (Exception e) {
                VLog.e(TAG, "setCompositeInfo error : ", e);
            }
        } finally {
            data.recycle();
        }
    }

    public static int getVsyncPeriod() {
        return getVsyncPeriod(null);
    }

    public static int getVsyncPeriod(IBinder token) {
        if (Service.INSTANCE == null) {
            return 0;
        }
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken(SURFACEFLINGER_DESCRIPTOR);
                if (token != null) {
                    data.writeStrongBinder(token);
                }
                if (Service.INSTANCE.transact(GET_VSYNC_PERIOD, data, reply, 0)) {
                    int period = reply.readInt();
                    return period;
                }
            } catch (Exception e) {
                VLog.e(TAG, String.format("getVsyncPeriod error=%s", e.getMessage()));
            }
            return 0;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    public static int getSfVsyncRate() {
        return getSfVsyncRate(null);
    }

    public static int getSfVsyncRate(IBinder token) {
        if (Service.INSTANCE == null) {
            return 0;
        }
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken(SURFACEFLINGER_DESCRIPTOR);
                if (token != null) {
                    data.writeStrongBinder(token);
                }
                if (Service.INSTANCE.transact(GET_SF_VSYNC_RATE, data, reply, 0)) {
                    int period = reply.readInt();
                    return period;
                }
            } catch (Exception e) {
                VLog.e(TAG, String.format("getSfVsyncRate error=%s", e.getMessage()));
            }
            return 0;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    public static void enableVivoFrameRate(boolean enable) {
        if (Service.INSTANCE == null) {
            return;
        }
        Parcel data = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken(SURFACEFLINGER_DESCRIPTOR);
                data.writeInt(enable ? 1 : 0);
                Service.INSTANCE.transact(110050, data, null, 1);
            } catch (Exception e) {
                VLog.e(TAG, String.format("enableVivoFrameRate error=%s", e.getMessage()));
            }
        } finally {
            data.recycle();
        }
    }

    public static boolean isInternal(IBinder displayToken) {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken(SURFACEFLINGER_DESCRIPTOR);
                if (displayToken != null) {
                    data.writeStrongBinder(displayToken);
                }
                if (Service.INSTANCE.transact(IS_INTERNAL_DISPLAY, data, reply, 0)) {
                    return reply.readInt() > 0;
                }
            } catch (Exception e) {
                VLog.e(TAG, String.format("isInternal error=%s", e.getMessage()));
            }
            return false;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    public static void setPromotionConfig(PromotionConfig config) {
        if (Service.INSTANCE == null) {
            return;
        }
        Parcel data = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken(SURFACEFLINGER_DESCRIPTOR);
                config.writeToParcel(data);
                Service.INSTANCE.transact(SET_PROMOTION_CONFIG, data, null, 1);
            } catch (Exception e) {
                VLog.e(TAG, "setPromotionSceneFlags error : ", e);
            }
        } finally {
            data.recycle();
        }
    }

    public static void setRefreshRateManagerServer() {
        if (Service.INSTANCE == null) {
            return;
        }
        Parcel data = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken(SURFACEFLINGER_DESCRIPTOR);
                data.writeStrongBinder(new BBinder());
                Service.INSTANCE.transact(SET_REFRESH_RATE_MANAGER_SERVER, data, null, 1);
            } catch (Exception e) {
                VLog.e(TAG, String.format("setRefreshRateManagerServer error=%s", e.getMessage()));
            }
        } finally {
            data.recycle();
        }
    }

    public static void setIdleTime(int idletiem) {
        if (Service.INSTANCE == null) {
            return;
        }
        Parcel data = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken(SURFACEFLINGER_DESCRIPTOR);
                data.writeInt(idletiem);
                Service.INSTANCE.transact(SET_IDLE_TIMER_CONFIG, data, null, 1);
            } catch (Exception e) {
                VLog.e(TAG, String.format("setIdleTime error=%s", e.getMessage()));
            }
        } finally {
            data.recycle();
        }
    }

    public static void setPromotionProcStates(int pid, int states, int masks) {
        if (Service.INSTANCE == null) {
            return;
        }
        Parcel data = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken(SURFACEFLINGER_DESCRIPTOR);
                data.writeInt(pid);
                data.writeInt(states);
                data.writeInt(masks);
                Service.INSTANCE.transact(SET_PROMOTION_PROC_STATES, data, null, 1);
            } catch (Exception e) {
                VLog.e(TAG, "setPromotionProcStates error : ", e);
            }
        } finally {
            data.recycle();
        }
    }

    public static void setPromotionAppTypes(int pid, int types) {
        if (Service.INSTANCE == null) {
            return;
        }
        Parcel data = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken(SURFACEFLINGER_DESCRIPTOR);
                data.writeInt(pid);
                data.writeInt(types);
                Service.INSTANCE.transact(SET_PROMOTION_APP_TYPES, data, null, 1);
            } catch (Exception e) {
                VLog.e(TAG, "setPromotionAppTypes error : ", e);
            }
        } finally {
            data.recycle();
        }
    }

    private static class BBinder extends Binder {
        private BBinder() {
        }

        @Override // android.os.Binder
        protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            switch (code) {
                case 2:
                    int status = data.readInt();
                    if (status == 1 && GlobalConfigs.enableSfIdle()) {
                        GlobalConfigs.setSfIdleState(true, true);
                    }
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }
    }

    public static void setVivoVSyncRate(int pid, int frameRate) {
        if (Service.INSTANCE == null) {
            return;
        }
        Parcel data = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken(SURFACEFLINGER_DESCRIPTOR);
                data.writeInt(pid);
                data.writeInt(frameRate);
                Service.INSTANCE.transact(SET_VIVO_FRAMERATE, data, null, 1);
            } catch (Exception e) {
                VLog.e(TAG, "setVivoVSyncRate error : ", e);
            }
        } finally {
            data.recycle();
        }
    }
}
