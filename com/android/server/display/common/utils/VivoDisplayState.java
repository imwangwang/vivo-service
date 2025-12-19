package com.android.server.display.common.utils;

import com.android.server.display.common.callback.IVivoDisplayStateCallback;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoDisplayState {
    static final String TAG = "VivoDisplayState";
    private static volatile VivoDisplayState mVivoDisplayState = null;
    private static final ArrayList<IVivoDisplayStateCallback> mDisplayStateListeners = new ArrayList<>();
    private static final Map<Integer, Integer> mDisplayStateMap = new HashMap();

    private VivoDisplayState() {
    }

    public static VivoDisplayState getInstance() {
        VivoDisplayState vivoDisplayState;
        synchronized (VivoDisplayState.class) {
            if (mVivoDisplayState == null) {
                mVivoDisplayState = new VivoDisplayState();
            }
            vivoDisplayState = mVivoDisplayState;
        }
        return vivoDisplayState;
    }

    public static int getDisplayState(int displayId) {
        synchronized (mDisplayStateMap) {
            if (mDisplayStateMap.containsKey(Integer.valueOf(displayId))) {
                return mDisplayStateMap.get(Integer.valueOf(displayId)).intValue();
            }
            return displayId == 0 ? 2 : 1;
        }
    }

    public void notifyDisplayState(int displayId, int state) {
        synchronized (mDisplayStateMap) {
            mDisplayStateMap.put(Integer.valueOf(displayId), Integer.valueOf(state));
        }
        synchronized (mDisplayStateListeners) {
            for (int i = mDisplayStateListeners.size() - 1; i >= 0; i--) {
                IVivoDisplayStateCallback listener = mDisplayStateListeners.get(i);
                listener.onDisplayStateChanged(displayId, state);
            }
        }
    }

    public static void registerDisplayStateListener(IVivoDisplayStateCallback listener) {
        synchronized (mDisplayStateListeners) {
            if (!mDisplayStateListeners.contains(listener)) {
                mDisplayStateListeners.add(listener);
                VSlog.d(TAG, "registerDisplayStateListener:  " + listener);
            }
        }
    }

    public static void registerDisplayStateListener(IVivoDisplayStateCallback listener, boolean needSyncState) {
        synchronized (mDisplayStateListeners) {
            if (!mDisplayStateListeners.contains(listener)) {
                mDisplayStateListeners.add(listener);
                VSlog.d(TAG, "registerDisplayStateListener:  " + listener + " needSyncState = " + needSyncState);
            }
            if (needSyncState) {
                for (Map.Entry<Integer, Integer> entry : mDisplayStateMap.entrySet()) {
                    Integer displayId = entry.getKey();
                    Integer state = entry.getValue();
                    VSlog.d(TAG, "register displaystate sync displayId = " + displayId + " state = " + state + (state.intValue() == 2 ? " ON " : " OFF "));
                    listener.onDisplayStateChanged(displayId.intValue(), state.intValue());
                }
            }
        }
    }

    public static void unregisterDisplayStateListener(IVivoDisplayStateCallback listener) {
        synchronized (mDisplayStateListeners) {
            if (mDisplayStateListeners.contains(listener)) {
                mDisplayStateListeners.remove(listener);
                VSlog.d(TAG, "unregisterDisplayStateListener:  " + listener);
            }
        }
    }
}
