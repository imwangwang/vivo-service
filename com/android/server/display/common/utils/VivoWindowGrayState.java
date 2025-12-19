package com.android.server.display.common.utils;

import android.content.Context;
import com.android.server.display.color.graytracker.VivoGrayTrackerManager;
import com.android.server.display.color.graytracker.VivoGrayWatcherManager;
import com.android.server.display.common.callback.IGrayTrackerCallBack;
import com.android.server.display.common.config.LcmFeature;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoWindowGrayState {
    private static final String TAG = "VivoWindowGrayState";
    private static volatile VivoWindowGrayState mVivoWindowGrayState = null;
    private static final ArrayList<IGrayTrackerCallBack> mWindowGrayStateListeners = new ArrayList<>();
    private Context mContext;
    private GrayStateRegisterChangeLinstener mRegisterCallback;
    private boolean mBootCompleted = false;
    private boolean mHasGrayWatcherListener = false;
    private int mRegisterCount = 0;

    public interface GrayStateRegisterChangeLinstener {
        void onGrayStateRegisterChanged();
    }

    private VivoWindowGrayState() {
    }

    private synchronized void initGrayTrackerManager() {
        if (VivoGrayTrackerManager.getInstance() == null) {
            VivoGrayTrackerManager.getInstance(this.mContext, 1000);
            VSlog.d(TAG, "Init Gray Tracker success!");
        } else {
            VSlog.d(TAG, "Gray Tracker already init!");
        }
    }

    public static VivoWindowGrayState getInstance() {
        if (mVivoWindowGrayState == null) {
            synchronized (VivoWindowGrayState.class) {
                if (mVivoWindowGrayState == null) {
                    mVivoWindowGrayState = new VivoWindowGrayState();
                }
            }
        }
        return mVivoWindowGrayState;
    }

    public void setBootCompleted(Context c, boolean completed) {
        this.mContext = c;
        this.mBootCompleted = completed;
        if (this.mContext != null && this.mBootCompleted && getGrayTrackerListCount() > 0) {
            VSlog.d(TAG, "Init Gray Tracker after BootCompleted some one had registed!");
            initGrayTrackerManager();
        }
    }

    public boolean isBootCompleted() {
        return this.mBootCompleted;
    }

    public void setRegisterCallback(GrayStateRegisterChangeLinstener r) {
        this.mRegisterCallback = r;
    }

    public synchronized void registerWindowGrayStateListener(IGrayTrackerCallBack listener) {
        synchronized (mWindowGrayStateListeners) {
            try {
                if (!mWindowGrayStateListeners.contains(listener)) {
                    try {
                        mWindowGrayStateListeners.add(listener);
                        if (listener.toString().startsWith(VivoGrayWatcherManager.class.getName())) {
                            this.mHasGrayWatcherListener = true;
                            if (LcmFeature.mIsGrayWatcherAttachModel) {
                                return;
                            }
                        }
                        this.mRegisterCount++;
                        VSlog.d(TAG, "registerWindowGrayStateListener:  " + listener.toString() + " mRegisterCount = " + this.mRegisterCount + " is gray watcher attach to model : " + LcmFeature.mIsGrayWatcherAttachModel);
                    } catch (Throwable th) {
                        th = th;
                        throw th;
                    }
                }
                VivoGrayTrackerManager grayTrackerManager = VivoGrayTrackerManager.getInstance();
                if (isBootCompleted() && grayTrackerManager == null) {
                    VSlog.d(TAG, "Init gray tracker by register = " + listener);
                    initGrayTrackerManager();
                }
                if (this.mRegisterCallback != null) {
                    this.mRegisterCallback.onGrayStateRegisterChanged();
                    if (LcmFeature.mSupportBlackGrayWatcher && !LcmFeature.mIsGrayWatcherAttachModel) {
                        updateEnergyPolicy();
                    }
                }
            } catch (Throwable th2) {
                th = th2;
            }
        }
    }

    public synchronized void unregisterWindowGrayStateListener(IGrayTrackerCallBack listener) {
        synchronized (mWindowGrayStateListeners) {
            try {
                if (mWindowGrayStateListeners.contains(listener)) {
                    try {
                        mWindowGrayStateListeners.remove(listener);
                        if (listener.toString().startsWith(VivoGrayWatcherManager.class.getName())) {
                            this.mHasGrayWatcherListener = false;
                            if (LcmFeature.mIsGrayWatcherAttachModel) {
                                return;
                            }
                        }
                        this.mRegisterCount--;
                        VSlog.d(TAG, "unregisterWindowGrayStateListener:  " + listener.toString() + " mRegisterCount = " + this.mRegisterCount + " is gray watcher attach to model : " + LcmFeature.mIsGrayWatcherAttachModel);
                    } catch (Throwable th) {
                        th = th;
                        throw th;
                    }
                }
                if (this.mRegisterCallback != null) {
                    this.mRegisterCallback.onGrayStateRegisterChanged();
                    if (LcmFeature.mSupportBlackGrayWatcher && !LcmFeature.mIsGrayWatcherAttachModel) {
                        updateEnergyPolicy();
                    }
                }
            } catch (Throwable th2) {
                th = th2;
            }
        }
    }

    public void notifySampleComponentChange(int displayId, long[] sampleComponent) {
        synchronized (mWindowGrayStateListeners) {
            for (int i = mWindowGrayStateListeners.size() - 1; i >= 0; i--) {
                try {
                    IGrayTrackerCallBack listener = mWindowGrayStateListeners.get(i);
                    listener.onSampleComponentChange(displayId, sampleComponent);
                } catch (Exception e) {
                    VSlog.e(TAG, "notifySampleComponentChange exception");
                }
            }
        }
    }

    public int getGrayTrackerListCount() {
        return this.mRegisterCount;
    }

    public boolean isContainsGrayWatcherListener() {
        return this.mHasGrayWatcherListener;
    }

    public boolean isContainsListener(IGrayTrackerCallBack listener) {
        return mWindowGrayStateListeners.contains(listener);
    }

    public ArrayList<IGrayTrackerCallBack> getRegisterList() {
        return mWindowGrayStateListeners;
    }

    private void updateEnergyPolicy() {
        VivoGrayTrackerManager grayTrackerManager = VivoGrayTrackerManager.getInstance();
        if (grayTrackerManager != null && isContainsGrayWatcherListener()) {
            if (getGrayTrackerListCount() > 1) {
                grayTrackerManager.updatePolicyStatus(false, (byte) 64);
            } else {
                grayTrackerManager.updatePolicyStatus(true, (byte) 64);
            }
        }
    }
}
