package com.vivo.server.pem.usage;

import android.os.Bundle;
import android.util.ArrayMap;
import android.util.Pair;
import com.vivo.server.pem.VptConstraints;
import java.util.concurrent.Executor;

/* loaded from: classes.dex */
public class VptConstraintsServer extends VptConstraints {
    private static final ArrayMap<VptConstraints.ConstantsChangedListener, Pair<String, Executor>> mConstantsChangedListeners = new ArrayMap<>();

    public static VptConstraintsServer getInstance() {
        return InstanceHolder.mInstance;
    }

    private static class InstanceHolder {
        private static final VptConstraintsServer mInstance = new VptConstraintsServer();

        private InstanceHolder() {
        }
    }

    protected void addConstantsChangedListenerInternal(String namespace, Executor executor, VptConstraints.ConstantsChangedListener constantsChangedListener) {
        synchronized (mConstantsChangedListeners) {
            mConstantsChangedListeners.put(constantsChangedListener, new Pair<>(namespace, executor));
        }
    }

    protected void removeConstantsChangedListenerInternal(VptConstraints.ConstantsChangedListener constantsChangedListener) {
        synchronized (mConstantsChangedListeners) {
            mConstantsChangedListeners.remove(constantsChangedListener);
        }
    }

    public void updateConstants(String namespace, Bundle constants) {
        handleConstantsChanged(namespace, constants, false);
    }

    public void removeConstants(String namespace, Bundle constants) {
        handleConstantsChanged(namespace, constants, true);
    }

    private static void handleConstantsChanged(String namespace, final Bundle constants, final boolean remove) {
        synchronized (mConstantsChangedListeners) {
            for (int i = 0; i < mConstantsChangedListeners.size(); i++) {
                Pair<String, Executor> p = mConstantsChangedListeners.valueAt(i);
                if (namespace.equals(p.first)) {
                    final VptConstraints.ConstantsChangedListener listener = mConstantsChangedListeners.keyAt(i);
                    ((Executor) p.second).execute(new Runnable() { // from class: com.vivo.server.pem.usage.VptConstraintsServer$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            VptConstraintsServer.lambda$handleConstantsChanged$0(remove, listener, constants);
                        }
                    });
                }
            }
        }
    }

    static /* synthetic */ void lambda$handleConstantsChanged$0(boolean remove, VptConstraints.ConstantsChangedListener listener, Bundle constants) {
        if (remove) {
            listener.onConstantsRemoved((Bundle) constants.clone());
        } else {
            listener.onConstantsUpdated((Bundle) constants.clone());
        }
    }
}
