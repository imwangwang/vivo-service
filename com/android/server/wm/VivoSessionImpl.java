package com.android.server.wm;

import android.view.IWindow;
import vivo.app.vivoscreenshot.IVivoScreenshotManager;

/* loaded from: classes.dex */
public class VivoSessionImpl implements IVivoSession {
    static final String TAG = "VivoSessionImpl";
    private Session mSession;
    IVivoScreenshotManager mVivoScreenshotManager = null;

    public void setSession(Session session) {
        this.mSession = session;
    }

    public void updateHasSurfaceView(IWindow window, boolean visible) {
        if (this.mSession != null && this.mSession.mService != null) {
            this.mSession.mService.updateHasSurfaceView(this.mSession, window, visible);
        }
    }

    public void setVivoScreenshotManager(IVivoScreenshotManager manager) {
        this.mVivoScreenshotManager = manager;
    }

    public IVivoScreenshotManager getVivoScreenshotManager() {
        return this.mVivoScreenshotManager;
    }
}
