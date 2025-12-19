package com.vivo.services.qos.service;

import android.os.ServiceManager;
import com.vivo.services.qos.QoSInjectorImpl;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class QoSServer extends QoSNative {
    private static final String TAG = "PerfQoS[QoSServer]";

    private QoSServer() {
    }

    public static QoSServer getInstance() {
        return QosServerInstance.INSTANCE;
    }

    public void publish() {
        try {
            ServiceManager.addService(QoSNative.SERVICE_NAME, QosServerInstance.INSTANCE);
        } catch (Exception e) {
            VSlog.e(TAG, "addService fail!!!", e);
        }
    }

    @Override // android.os.Binder
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        QoSInjectorImpl.getInstance().dump(fd, pw, args);
    }

    private static class QosServerInstance {
        private static final QoSServer INSTANCE = new QoSServer();

        private QosServerInstance() {
        }
    }
}
