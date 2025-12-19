package com.android.server.display.common.utils;

import android.content.Context;
import com.android.server.display.common.callback.IDemoStateCallback;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoMultiWindowConfig;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoDemoState implements PackageActivityListener {
    public static final String CAMERA_PKG_NAME = "com.android.camera";
    public static final String DEMO_VIDEO_FEX_RESET = "com.vivo.demovideo.VideoActivity";
    public static final String DEMO_VIDEO_RESET = "com.vivo.demovideo.activity.DemoVideoPreActivity";
    public static final String DEMO_VIDEO_STORE_RESET = "com.vivo.demovideo.store.activity.DemoVideoPreActivity";
    public static final String GALLERY_PKG_NAME = "com.vivo.gallery";
    static final String TAG = "VivoDemoState";
    private final Context mContext;
    private boolean mDemoEnable;
    private boolean mFactoryMode;
    private String mPrePackage;
    private static volatile VivoDemoState mVivoDemoState = null;
    private static final ArrayList<IDemoStateCallback> mDemoStateListeners = new ArrayList<>();

    private VivoDemoState(Context context) {
        this.mDemoEnable = LcmProperty.getInt(LcmProperty.VIVO_DEMO_MODEL, 0) == 1;
        this.mFactoryMode = LcmProperty.getBoolean(LcmProperty.FACTORY_MODE);
        this.mPrePackage = VivoMultiWindowConfig.KEY_DEFAULT;
        this.mContext = context;
        if (isDemoEnable() && ApplicationPackageObserver.getInstance(context) != null) {
            ApplicationPackageObserver.getInstance(context).registerListener(this);
        }
    }

    public static VivoDemoState getInstance(Context context) {
        VivoDemoState vivoDemoState;
        synchronized (VivoDemoState.class) {
            if (mVivoDemoState == null) {
                mVivoDemoState = new VivoDemoState(context);
            }
            vivoDemoState = mVivoDemoState;
        }
        return vivoDemoState;
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundPackageChanged(String name) {
        if (isDemoEnable()) {
            int flag = -1;
            if (name.equals("com.android.camera") || name.equals("com.vivo.gallery")) {
                flag = 1;
            } else if (this.mPrePackage.equals("com.android.camera") || this.mPrePackage.equals("com.vivo.gallery")) {
                flag = 0;
            }
            if (flag >= 0) {
                synchronized (mDemoStateListeners) {
                    for (int i = mDemoStateListeners.size() - 1; i >= 0; i--) {
                        IDemoStateCallback listener = mDemoStateListeners.get(i);
                        listener.onColorManageReset(flag);
                    }
                }
            }
            this.mPrePackage = name;
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundActivityChanged(String name, int state) {
        if (isDemoEnable()) {
            if ((DEMO_VIDEO_RESET.equals(name) || DEMO_VIDEO_FEX_RESET.equals(name) || DEMO_VIDEO_STORE_RESET.equals(name)) && state == 1) {
                synchronized (mDemoStateListeners) {
                    for (int i = mDemoStateListeners.size() - 1; i >= 0; i--) {
                        IDemoStateCallback listener = mDemoStateListeners.get(i);
                        listener.onDemoVideoReset();
                    }
                }
            }
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onSplitModeChanged(boolean isSplitMode) {
    }

    public boolean isDemoEnable() {
        return this.mDemoEnable && !this.mFactoryMode;
    }

    public static void registerDemoListener(IDemoStateCallback listener) {
        synchronized (mDemoStateListeners) {
            if (!mDemoStateListeners.contains(listener)) {
                mDemoStateListeners.add(listener);
                VSlog.d(TAG, "registerDemoListener:  " + listener);
            }
        }
    }

    public static void unregisterDemoListener(IDemoStateCallback listener) {
        synchronized (mDemoStateListeners) {
            if (mDemoStateListeners.contains(listener)) {
                mDemoStateListeners.remove(listener);
                VSlog.d(TAG, "unregisterDemoListener:  " + listener);
            }
        }
    }
}
