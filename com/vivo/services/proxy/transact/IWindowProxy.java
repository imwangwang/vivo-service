package com.vivo.services.proxy.transact;

import android.os.IBinder;
import android.view.IWindow;
import com.vivo.common.utils.VLog;
import java.lang.reflect.Field;

/* loaded from: classes.dex */
class IWindowProxy extends BpTransactProxy {
    private static int TRANSACTION_moved;
    private static int TRANSACTION_resized;

    static {
        TRANSACTION_resized = -1;
        TRANSACTION_moved = -1;
        try {
            Field f = IWindow.Stub.class.getDeclaredField("TRANSACTION_resized");
            f.setAccessible(true);
            TRANSACTION_resized = f.getInt(null);
        } catch (Exception e) {
            TransactProxyManager.CODE_READY = false;
            VLog.e(TransactProxyManager.TAG, "IWindowProxy init TRANSACTION_resized fail:" + e.toString());
        }
        try {
            Field f2 = IWindow.Stub.class.getDeclaredField("TRANSACTION_moved");
            f2.setAccessible(true);
            TRANSACTION_moved = f2.getInt(null);
        } catch (Exception e2) {
            TransactProxyManager.CODE_READY = false;
            VLog.e(TransactProxyManager.TAG, "IWindowProxy init TRANSACTION_moved fail:" + e2.toString());
        }
    }

    IWindowProxy(String descriptor, IBinder bpBinder, String pkg, String process, int uid, int pid) {
        super(descriptor, bpBinder, pkg, process, uid, pid);
    }

    @Override // com.vivo.services.proxy.transact.BpTransactProxy
    protected boolean isSkip(int code) {
        return (TRANSACTION_resized == code || TRANSACTION_moved == code) ? false : true;
    }
}
