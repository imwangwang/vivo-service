package com.vivo.services.aod;

import android.os.IBinder;
import android.os.IInterface;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.Slog;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.aod.IAodListener;
import com.vivo.services.aod.ListenerMonitor;
import java.io.PrintWriter;
import java.util.Map;
import java.util.function.BiConsumer;

/* loaded from: classes.dex */
public final class ListenerMonitor {
    private static final Map<Class<?>, CallbackListener<?>> CALLBACK_LISTENERS;
    private static final String TAG = "AOD#ListenerMonitor";
    private static final CallbackListener<?> EMPTY_CALLBACK = new CallbackListener<IInterface>() { // from class: com.vivo.services.aod.ListenerMonitor.1
        @Override // com.vivo.services.aod.ListenerMonitor.CallbackListener
        protected void broadcast(IInterface callback, Object cookie, Object... objects) {
            Slog.e(ListenerMonitor.TAG, "empty listener, do nothing");
        }
    };
    private static final Map<Class<?>, String> CALLBACK_LISTENER_NAMES = new ArrayMap();

    static {
        CALLBACK_LISTENER_NAMES.put(IAodListener.class, IAodListener.class.getCanonicalName());
        CALLBACK_LISTENERS = new ArrayMap();
    }

    private static Class<?> getCallbackClass(IInterface listener) {
        for (Class<?> clazz : CALLBACK_LISTENER_NAMES.keySet()) {
            if (clazz.isInstance(listener)) {
                return clazz;
            }
        }
        return IInterface.class;
    }

    public static void register(IBinder listener, String alias) throws RemoteException {
        if (alias == null) {
            alias = "unnamed";
        }
        IInterface iListener = asInterface(listener);
        getCallbackListener(getCallbackClass(iListener)).register(iListener, alias);
    }

    public static void unregister(IBinder listener) throws RemoteException {
        IInterface iListener = asInterface(listener);
        getCallbackListener(getCallbackClass(iListener)).unregister(iListener);
    }

    public static IInterface asInterface(IBinder binder) throws RemoteException {
        if (binder != null) {
            try {
                String descriptor = binder.getInterfaceDescriptor();
                if (TextUtils.equals(descriptor, IAodListener.class.getCanonicalName())) {
                    return IAodListener.Stub.asInterface(binder);
                }
                return null;
            } catch (RemoteException e) {
                Slog.e(TAG, "asInterface failed:", e);
                return null;
            }
        }
        return null;
    }

    private static CallbackListener<?> getCallbackListener(Class<?> clazz) {
        CallbackListener<?> listener = CALLBACK_LISTENERS.get(clazz);
        if (listener == null) {
            return addCallbackListener(clazz);
        }
        return listener;
    }

    private static CallbackListener<?> addCallbackListener(Class<?> clazz) {
        CallbackListener<?> listener = null;
        String name = CALLBACK_LISTENER_NAMES.get(clazz);
        if (TextUtils.equals(name, IAodListener.class.getCanonicalName())) {
            listener = new CallbackListener<IAodListener>() { // from class: com.vivo.services.aod.ListenerMonitor.2
                /* JADX INFO: Access modifiers changed from: protected */
                @Override // com.vivo.services.aod.ListenerMonitor.CallbackListener
                public void broadcast(IAodListener callback, Object cookie, Object... objects) {
                    if (objects != null) {
                        try {
                            if (objects.length == 2) {
                                callback.onChanged(((Integer) objects[0]).intValue(), (String) objects[1]);
                            }
                        } catch (RemoteException e) {
                            Slog.e(ListenerMonitor.TAG, "Unable to call onChange() on callback #" + cookie, e);
                        }
                    }
                }
            };
        }
        if (listener != null) {
            CALLBACK_LISTENERS.put(clazz, listener);
            return listener;
        }
        return EMPTY_CALLBACK;
    }

    public static void notify(Class<? extends IInterface> clazz, Object... objects) {
        getCallbackListener(clazz).notify(objects);
    }

    /* JADX INFO: Access modifiers changed from: private */
    static abstract class CallbackListener<T extends IInterface> {
        private RemoteCallbackList<T> mCallbacks;

        protected abstract void broadcast(T t, Object obj, Object... objArr);

        private CallbackListener() {
            this.mCallbacks = new RemoteCallbackList<>();
        }

        public void register(IInterface listener, Object cookie) {
            if (listener == null) {
                Slog.w(ListenerMonitor.TAG, "register listener is null");
            } else {
                this.mCallbacks.register(listener, cookie);
                Slog.d(ListenerMonitor.TAG, listener + " register success, cookie = " + cookie);
            }
        }

        public void unregister(IInterface listener) {
            if (listener == null) {
                Slog.w(ListenerMonitor.TAG, "unregister listener is null");
            } else {
                this.mCallbacks.unregister(listener);
                Slog.d(ListenerMonitor.TAG, listener + " unregister success");
            }
        }

        public void notify(Object... objects) {
            try {
                int n = this.mCallbacks.beginBroadcast();
                for (int i = 0; i < n; i++) {
                    broadcast(this.mCallbacks.getBroadcastItem(i), this.mCallbacks.getBroadcastCookie(i), objects);
                }
            } finally {
                this.mCallbacks.finishBroadcast();
            }
        }

        void dump(PrintWriter pw) {
            try {
                int n = this.mCallbacks.beginBroadcast();
                for (int i = 0; i < n; i++) {
                    pw.println(String.format("  ->RemoteCallback_%d:%s", Integer.valueOf(i), this.mCallbacks.getBroadcastCookie(i)));
                }
            } finally {
                this.mCallbacks.finishBroadcast();
            }
        }
    }

    static void dump(final PrintWriter pw) {
        pw.println("All Listeners:");
        CALLBACK_LISTENERS.forEach(new BiConsumer() { // from class: com.vivo.services.aod.ListenerMonitor$$ExternalSyntheticLambda0
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                ListenerMonitor.lambda$dump$0(pw, (Class) obj, (ListenerMonitor.CallbackListener) obj2);
            }
        });
        pw.println();
    }

    static /* synthetic */ void lambda$dump$0(PrintWriter pw, Class k, CallbackListener v) {
        pw.println("  " + k.getCanonicalName() + VivoWmsFoldUiUtil.COLON_SEPARATOR);
        v.dump(pw);
    }
}
