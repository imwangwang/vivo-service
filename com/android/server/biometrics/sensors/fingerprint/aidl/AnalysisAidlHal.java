package com.android.server.biometrics.sensors.fingerprint.aidl;

import android.content.Context;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import com.android.internal.logging.MetricsLogger;
import com.android.server.biometrics.sensors.fingerprint.AnalysisService;
import com.vivo.fingerprint.Slog;
import vendor.vivo.hardware.biometrics.analysis.IAnalysis;
import vendor.vivo.hardware.biometrics.analysis.IAnalysisClientCallback;

/* loaded from: classes.dex */
public class AnalysisAidlHal implements AnalysisService.IAnalysisHal, IBinder.DeathRecipient {
    private static final String TAG = "AnalysisService";
    private AnalysisService.AnalysisHalCallback mCallback;
    private Context mContext;
    private IAnalysis mDaemon;
    private IAnalysisClientCallback mDaemonCallback = new IAnalysisClientCallback.Stub() { // from class: com.android.server.biometrics.sensors.fingerprint.aidl.AnalysisAidlHal.1
        public void onSessionFinished(String jsonData) {
            if (AnalysisAidlHal.this.mCallback != null) {
                AnalysisAidlHal.this.mCallback.onSessionFinished(jsonData);
            }
        }

        public void onSessionEvent(int action, String senssionName, String eventName, int flags) {
            if (AnalysisAidlHal.this.mCallback != null) {
                AnalysisAidlHal.this.mCallback.onSessionEvent(action, senssionName, eventName, flags);
            }
        }

        public int getInterfaceVersion() {
            return 1;
        }

        public String getInterfaceHash() {
            return toString();
        }
    };

    public AnalysisAidlHal(Context context) {
        Slog.info("AnalysisService", "aidl analysis hal");
        this.mContext = context;
    }

    private synchronized IAnalysis getAnalysisDaemon() {
        if (this.mDaemon == null) {
            Slog.info("AnalysisService", "reconnect to binder...");
            String[] instances = ServiceManager.getDeclaredInstances(IAnalysis.DESCRIPTOR);
            if (instances != null && instances.length != 0) {
                String analysisName = IAnalysis.DESCRIPTOR + "/" + instances[0];
                this.mDaemon = IAnalysis.Stub.asInterface(ServiceManager.checkService(analysisName));
                if (this.mDaemon == null) {
                    Slog.warning("AnalysisService", "analysis hal not available");
                    return null;
                }
                try {
                    this.mDaemon.asBinder().linkToDeath(this, 0);
                    int ret = this.mDaemon.setClientCallback(this.mDaemonCallback);
                    if (ret != 0) {
                        Slog.warning("AnalysisService", "Failed to connect to binder!");
                        this.mDaemon = null;
                    }
                } catch (RemoteException e) {
                    Slog.error("AnalysisService", "Failed to connect to binder!", e);
                    this.mDaemon = null;
                }
                if (this.mDaemon == null) {
                    MetricsLogger.count(this.mContext, "analysisd_connect_error", 1);
                } else {
                    Slog.info("AnalysisService", "binder connected");
                }
            }
            Slog.warning("AnalysisService", "no declared instance for " + IAnalysis.DESCRIPTOR);
            return null;
        }
        return this.mDaemon;
    }

    @Override // com.android.server.biometrics.sensors.fingerprint.AnalysisService.IAnalysisHal
    public void setSessionCallback(AnalysisService.AnalysisHalCallback callback) {
        this.mCallback = callback;
    }

    @Override // com.android.server.biometrics.sensors.fingerprint.AnalysisService.IAnalysisHal
    public void checkAnalysisHalService() {
        getAnalysisDaemon();
    }

    @Override // com.android.server.biometrics.sensors.fingerprint.AnalysisService.IAnalysisHal
    public boolean insertStub(long timeStamp, String name, String value, String target) {
        IAnalysis daemon = getAnalysisDaemon();
        if (daemon != null) {
            try {
                daemon.insertStub(timeStamp, name, value, target);
                return true;
            } catch (RemoteException | IllegalArgumentException e) {
                Slog.warning("AnalysisService", "insertStub failed : name = " + name, e);
                return false;
            }
        }
        return false;
    }

    @Override // com.android.server.biometrics.sensors.fingerprint.AnalysisService.IAnalysisHal
    public boolean isSessionEnabled(String name) {
        IAnalysis anal = getAnalysisDaemon();
        if (anal != null) {
            try {
                return anal.isSessionEnabeld(name);
            } catch (RemoteException | IllegalArgumentException e) {
                Slog.warning("AnalysisService", "isSessionEnabeld failed : name = " + name, e);
                return false;
            }
        }
        return false;
    }

    @Override // com.android.server.biometrics.sensors.fingerprint.AnalysisService.IAnalysisHal
    public boolean isSessionExist(String name) {
        IAnalysis anal = getAnalysisDaemon();
        if (anal != null) {
            try {
                return anal.isSessionExist(name);
            } catch (RemoteException | IllegalArgumentException e) {
                Slog.warning("AnalysisService", "isSessionExist failed : name = " + name, e);
                return false;
            }
        }
        return false;
    }

    @Override // com.android.server.biometrics.sensors.fingerprint.AnalysisService.IAnalysisHal
    public void registerSession(String name, String xmlData, int flags) {
        IAnalysis anal = getAnalysisDaemon();
        if (anal != null) {
            try {
                anal.registerSession(name, xmlData, flags);
            } catch (RemoteException | IllegalArgumentException e) {
                Slog.warning("AnalysisService", "registerSession failed : name = " + name, e);
            }
        }
    }

    @Override // com.android.server.biometrics.sensors.fingerprint.AnalysisService.IAnalysisHal
    public void setSessionEnabled(String name, boolean enabled) {
        IAnalysis anal = getAnalysisDaemon();
        if (anal != null) {
            try {
                anal.setSessionEnabled(name, enabled);
            } catch (RemoteException | IllegalArgumentException e) {
                Slog.warning("AnalysisService", "setSessionEnabled failed : name = " + name, e);
            }
        }
    }

    @Override // com.android.server.biometrics.sensors.fingerprint.AnalysisService.IAnalysisHal
    public void unregisterSession(String name) {
        IAnalysis anal = getAnalysisDaemon();
        if (anal != null) {
            try {
                anal.unregisterSession(name);
            } catch (RemoteException | IllegalArgumentException e) {
                Slog.warning("AnalysisService", "unregisterSession failed : name = " + name, e);
            }
        }
    }

    @Override // android.os.IBinder.DeathRecipient
    public void binderDied() {
        Slog.warning("AnalysisService", "analysis binder died");
        MetricsLogger.count(this.mContext, "analysisd_died", 1);
        synchronized (this) {
            this.mDaemon = null;
        }
    }
}
