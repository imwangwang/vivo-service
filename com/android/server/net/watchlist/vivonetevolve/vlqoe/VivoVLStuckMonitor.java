package com.android.server.net.watchlist.vivonetevolve.vlqoe;

import android.os.Handler;

/* loaded from: classes.dex */
public interface VivoVLStuckMonitor {
    public static final int STUCK_TYPE_AUDIO = 0;
    public static final int STUCK_TYPE_NETQOE = 2;
    public static final int STUCK_TYPE_VIEW = 1;

    public interface VivoVLStuckListener {
        void onVLStuckEnd(int i, int i2, String str);

        void onVLStuckStart(int i, int i2, String str);
    }

    void registerVLStuckListener(VivoVLStuckListener vivoVLStuckListener, Handler handler);

    void unregisterVLStuckListener(VivoVLStuckListener vivoVLStuckListener);
}
