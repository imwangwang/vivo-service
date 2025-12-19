package com.android.server.display.brightness;

import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFrameCallbackManager {
    private static final String SURFACE_FLINGER = "SurfaceFlinger";
    private static final int SURFACE_FLINGER_TRANSACTION_SET_FRAME_CALLBACK_ENABLE = 31039;
    private static final String TAG = "VivoFrameCallbackManager";
    boolean mPrimaryAvailable = false;
    boolean mSecondaryAvailable = false;
    private static volatile VivoFrameCallbackManager mFrameCallbackManager = null;
    private static final ArrayList<VivoFrameCallback> mPrimaryFrameCallbackList = new ArrayList<>();
    private static final ArrayList<VivoFrameCallback> mSecondaryFrameCallbackList = new ArrayList<>();
    private static boolean DEBUG = SystemProperties.getBoolean("debug.edr.brightness.ctrl", false);

    public interface VivoFrameCallback {
        void doFrame(long j, int i);
    }

    public static VivoFrameCallbackManager getInstance() {
        if (mFrameCallbackManager == null) {
            synchronized (VivoFrameCallbackManager.class) {
                if (mFrameCallbackManager == null) {
                    mFrameCallbackManager = new VivoFrameCallbackManager();
                }
            }
        }
        return mFrameCallbackManager;
    }

    public void setFrameCallbackAvailable(int displayId, IBinder displayToken, boolean available) {
        if (displayId == 0 && this.mPrimaryAvailable != available) {
            if (DEBUG) {
                VSlog.i(TAG, "setPrimaryFrameCallbackAvailable " + available);
            }
            this.mPrimaryAvailable = available;
            if (!available) {
                synchronized (mPrimaryFrameCallbackList) {
                    mPrimaryFrameCallbackList.clear();
                    setFrameCallbackEnable(displayToken, false);
                }
                return;
            }
            return;
        }
        if (displayId != 0 && this.mSecondaryAvailable != available) {
            if (DEBUG) {
                VSlog.i(TAG, "setSecondaryFrameCallbackAvailable " + available);
            }
            this.mSecondaryAvailable = available;
            if (!available) {
                synchronized (mSecondaryFrameCallbackList) {
                    mSecondaryFrameCallbackList.clear();
                    setFrameCallbackEnable(displayToken, false);
                }
            }
        }
    }

    public boolean isFrameCallbackAvailable(int displayId) {
        if (displayId == 0) {
            return this.mPrimaryAvailable;
        }
        return this.mSecondaryAvailable;
    }

    public void registerFrameCallback(int displayId, IBinder displayToken, VivoFrameCallback callback) {
        if (DEBUG) {
            VSlog.i(TAG, "registerFrameCallback, displayId " + displayId + ", size " + mPrimaryFrameCallbackList.size() + ", size " + mSecondaryFrameCallbackList.size());
        }
        if (displayId == 0) {
            synchronized (mPrimaryFrameCallbackList) {
                if (!mPrimaryFrameCallbackList.contains(callback)) {
                    if (mPrimaryFrameCallbackList.size() == 0) {
                        setFrameCallbackEnable(displayToken, true);
                    }
                    mPrimaryFrameCallbackList.add(callback);
                } else {
                    VSlog.e(TAG, "registerFrameCallback, same primary callback");
                }
            }
            return;
        }
        synchronized (mSecondaryFrameCallbackList) {
            if (!mSecondaryFrameCallbackList.contains(callback)) {
                if (mSecondaryFrameCallbackList.size() == 0) {
                    setFrameCallbackEnable(displayToken, true);
                }
                mSecondaryFrameCallbackList.add(callback);
            } else {
                VSlog.e(TAG, "registerFrameCallback, same secondary callback");
            }
        }
    }

    public void deregisterFrameCallback(int displayId, IBinder displayToken, VivoFrameCallback callback) {
        if (displayId == 0) {
            synchronized (mPrimaryFrameCallbackList) {
                if (mPrimaryFrameCallbackList.contains(callback)) {
                    mPrimaryFrameCallbackList.remove(callback);
                    if (mPrimaryFrameCallbackList.size() == 0) {
                        if (DEBUG) {
                            VSlog.i(TAG, "setPrimaryFrameCallbackEnable false");
                        }
                        setFrameCallbackEnable(displayToken, false);
                    }
                }
            }
            return;
        }
        synchronized (mSecondaryFrameCallbackList) {
            if (mSecondaryFrameCallbackList.contains(callback)) {
                mSecondaryFrameCallbackList.remove(callback);
                if (mSecondaryFrameCallbackList.size() == 0) {
                    if (DEBUG) {
                        VSlog.i(TAG, "setSecondaryFrameCallbackEnable false");
                    }
                    setFrameCallbackEnable(displayToken, false);
                }
            }
        }
    }

    public void postFrameCallback(int displayId, IBinder displayToken, long frameTimeNanos, int fps) {
        if (displayId == 0) {
            synchronized (mPrimaryFrameCallbackList) {
                for (int i = mPrimaryFrameCallbackList.size() - 1; i >= 0; i--) {
                    VivoFrameCallback callback = mPrimaryFrameCallbackList.get(i);
                    if (DEBUG) {
                        VSlog.i(TAG, "postPrimaryFrameCallback " + frameTimeNanos + ", callback=" + callback);
                    }
                    mPrimaryFrameCallbackList.remove(callback);
                    callback.doFrame(frameTimeNanos, fps);
                }
                if (mPrimaryFrameCallbackList.size() == 0) {
                    if (DEBUG) {
                        VSlog.i(TAG, "setPrimaryFrameCallbackEnable false");
                    }
                    setFrameCallbackEnable(displayToken, false);
                }
            }
            return;
        }
        synchronized (mSecondaryFrameCallbackList) {
            for (int i2 = mSecondaryFrameCallbackList.size() - 1; i2 >= 0; i2--) {
                VivoFrameCallback callback2 = mSecondaryFrameCallbackList.get(i2);
                if (DEBUG) {
                    VSlog.i(TAG, "postSecondaryFrameCallback " + frameTimeNanos);
                }
                mSecondaryFrameCallbackList.remove(callback2);
                callback2.doFrame(frameTimeNanos, fps);
            }
            if (mSecondaryFrameCallbackList.size() == 0) {
                if (DEBUG) {
                    VSlog.i(TAG, "setSecondaryFrameCallbackEnable false");
                }
                setFrameCallbackEnable(displayToken, false);
            }
        }
    }

    private void setFrameCallbackEnable(IBinder iBinder, boolean z) {
        IBinder service = ServiceManager.getService("SurfaceFlinger");
        if (service != null) {
            Parcel parcelObtain = Parcel.obtain();
            parcelObtain.writeInterfaceToken("android.ui.ISurfaceComposer");
            parcelObtain.writeStrongBinder(iBinder);
            parcelObtain.writeInt(z ? 1 : 0);
            try {
                try {
                    service.transact(SURFACE_FLINGER_TRANSACTION_SET_FRAME_CALLBACK_ENABLE, parcelObtain, null, 0);
                } catch (RemoteException | SecurityException e) {
                    VSlog.e(TAG, "Failed to setFrameCallbackEnable");
                }
            } finally {
                parcelObtain.recycle();
            }
        }
    }
}
