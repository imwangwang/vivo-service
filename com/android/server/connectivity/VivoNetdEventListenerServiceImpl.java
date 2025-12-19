package com.android.server.connectivity;

import android.os.Handler;
import android.os.Message;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetdEventListenerServiceImpl implements IVivoNetdEventListenerService {
    private static final String TAG = "VivoNelsImpl";
    private EventHandler mEventHandler = new EventHandler();
    private NetdEventListenerService mNels;
    private VivoNetEvolve mVNE;

    private class EventHandler extends Handler {
        private EventHandler() {
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int i = msg.what;
        }
    }

    public VivoNetdEventListenerServiceImpl(NetdEventListenerService nels) {
        this.mNels = nels;
    }

    public void onDnsEvent(final int netId, final int eventType, final int returnCode, final int latencyMs, final String hostname, final String[] ipAddresses, final int ipAddressesCount, final int uid) {
        this.mEventHandler.post(new Runnable() { // from class: com.android.server.connectivity.VivoNetdEventListenerServiceImpl$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onDnsEvent$0(netId, eventType, returnCode, latencyMs, hostname, ipAddresses, ipAddressesCount, uid);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: handleDnsEvent, reason: merged with bridge method [inline-methods] */
    public void lambda$onDnsEvent$0(int netId, int eventType, int returnCode, int latencyMs, String hostname, String[] ipAddresses, int ipAddressesCount, int uid) {
        if (checkVNEInstance()) {
            this.mVNE.recordDnsEvent(netId, eventType, returnCode, hostname, ipAddresses, ipAddressesCount, latencyMs, uid);
        }
    }

    private boolean checkVNEInstance() {
        if (this.mVNE == null) {
            this.mVNE = VivoNetEvolve.getInstance();
        }
        return this.mVNE != null;
    }

    private static void log(String s) {
        VSlog.d(TAG, s);
    }
}
