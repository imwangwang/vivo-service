package com.vivo.services.rms.freezer;

import android.os.UserHandle;
import android.util.SparseArray;
import android.util.SparseIntArray;
import com.android.server.am.frozen.state.WorkingStateManager;

/* loaded from: classes.dex */
public class QfWorkingStateListener implements WorkingStateManager.StateChangeListener {
    private static final int CARE_MODELS = 65539;
    private static final int MAX_STATE_SIZE = 256;
    private final SparseArray<SparseIntArray> mAllStates;

    private QfWorkingStateListener() {
        this.mAllStates = new SparseArray<>();
    }

    private static class Instance {
        private static final QfWorkingStateListener INSTANCE = new QfWorkingStateListener();

        private Instance() {
        }
    }

    public static final QfWorkingStateListener getInstance() {
        return Instance.INSTANCE;
    }

    public void init() {
        WorkingStateManager.getInstance().registerListener(this);
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onStateChanged(int model, int state, int uid) {
        doStateChanged(model, state, uid);
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onStateChanged(int model, int state, int uid, int pid) {
        doStateChanged(model, state, uid);
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onStateChanged(int model, int state, int uid, String pkgName) {
        doStateChanged(model, state, uid);
    }

    private boolean isCareModel(int model) {
        return (CARE_MODELS & model) != 0;
    }

    private void doStateChanged(int model, int state, int uid) {
        if (UserHandle.isApp(uid) && isCareModel(model)) {
            synchronized (this.mAllStates) {
                SparseIntArray stateUid = this.mAllStates.get(model);
                if (stateUid == null) {
                    stateUid = new SparseIntArray();
                    this.mAllStates.put(model, stateUid);
                }
                stateUid.put(uid, state);
                if (stateUid.size() > 256) {
                    removeOldStateLocked(stateUid);
                }
            }
        }
    }

    private void removeOldStateLocked(SparseIntArray states) {
        int size = states.size();
        for (int i = size - 1; i >= 0; i--) {
            if (states.valueAt(i) == 0) {
                states.removeAt(i);
            }
        }
    }

    public boolean isOnState(int uid) {
        synchronized (this.mAllStates) {
            int size = this.mAllStates.size();
            for (int i = 0; i < size; i++) {
                SparseIntArray stateUid = this.mAllStates.valueAt(i);
                if (stateUid.get(uid) > 0) {
                    return true;
                }
            }
            return false;
        }
    }
}
