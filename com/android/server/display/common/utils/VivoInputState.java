package com.android.server.display.common.utils;

import android.view.MotionEvent;
import android.view.WindowManagerPolicyConstants;
import com.android.server.display.DisplayControl;
import com.android.server.display.common.callback.IInputStateCallback;
import com.android.server.policy.WindowManagerPolicy;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoInputState {
    static final String TAG = "VivoInputState";
    private WindowManagerPolicyConstants.PointerEventListener mPointerEventListener = new WindowManagerPolicyConstants.PointerEventListener() { // from class: com.android.server.display.common.utils.VivoInputState.1
        public void onPointerEvent(MotionEvent motionEvent) {
            VivoInputState.this.notifyPointerEventState(motionEvent);
        }
    };
    private static volatile VivoInputState mVivoInputState = null;
    private static final ArrayList<IInputStateCallback> mInputStateListeners = new ArrayList<>();

    private VivoInputState() {
    }

    public static VivoInputState getInstance() {
        if (mVivoInputState == null) {
            synchronized (VivoInputState.class) {
                if (mVivoInputState == null) {
                    mVivoInputState = new VivoInputState();
                }
            }
        }
        return mVivoInputState;
    }

    public static void registerInputStateListener(IInputStateCallback listener) {
        synchronized (mInputStateListeners) {
            if (!mInputStateListeners.contains(listener)) {
                mInputStateListeners.add(listener);
                VSlog.d(TAG, "registerInputStateListener:  " + listener);
            }
        }
    }

    public static void unregisterInputStateListener(IInputStateCallback listener) {
        synchronized (mInputStateListeners) {
            if (mInputStateListeners.contains(listener)) {
                mInputStateListeners.remove(listener);
                VSlog.d(TAG, "unregisterInputStateListener:  " + listener);
            }
        }
    }

    public void initializeVivoInputState(WindowManagerPolicy.WindowManagerFuncs wmf) {
        if (wmf == null) {
            VSlog.e(TAG, "init VivoInputState fail");
            return;
        }
        long[] physicalDisplayIds = DisplayControl.getPhysicalDisplayIds();
        wmf.registerPointerEventListener(this.mPointerEventListener, 0);
        if (physicalDisplayIds != null && physicalDisplayIds.length > 1) {
            wmf.registerPointerEventListener(this.mPointerEventListener, 4096);
        }
        VSlog.d(TAG, "initialize VivoInputState physicalDisplayIds = " + (physicalDisplayIds != null ? Integer.valueOf(physicalDisplayIds.length) : null));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyPointerEventState(MotionEvent event) {
        synchronized (mInputStateListeners) {
            for (int i = mInputStateListeners.size() - 1; i >= 0; i--) {
                try {
                    IInputStateCallback listener = mInputStateListeners.get(i);
                    listener.onPointerEvent(event);
                } catch (Exception e) {
                    VSlog.e(TAG, "notify_Pointer_EventState exception");
                }
            }
        }
    }
}
