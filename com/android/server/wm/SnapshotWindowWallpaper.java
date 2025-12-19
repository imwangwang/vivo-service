package com.android.server.wm;

import android.app.WallpaperManager;
import android.content.Context;
import android.view.IWallpaperVisibilityListener;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class SnapshotWindowWallpaper {
    private static final String COMMAND_OFF_FINGERPRINT_UNLOCK = "offFingerprintUnlock";
    private static final String COMMAND_ON_FINGERPRINT_UNLOCK = "onFingerprintUnlock";
    private static final int DYNAMIC_WALLPAPER = 2;
    private static final int NO_WALLPAPER = 0;
    public static final String PHASE_UNLOCK_START = "UNLOCK_START";
    public static final String PHASE_UNLOCK_STOP = "UNLOCK_STOP";
    public static final String PHASE_UNLOCK_SUCCESS = "UNLOCK_SUCCESS";
    private static final int STATIC_WALLPAPER = 1;
    private static final String TAG = "WallpaperState";
    private Context mContext;
    private boolean mNeedSendCmd;
    private WindowManagerService mWMS;
    private WallpaperVisibility mWallpaper;
    private WallpaperManager mWallpaperManager;
    private int mWallpaperType = 0;
    private boolean mWallpaperVisible;
    private WindowState mWin;

    public SnapshotWindowWallpaper(Context context) {
        this.mContext = context;
    }

    public void checkLauncherWallpaperType() {
        if (this.mWallpaperType != 0) {
            return;
        }
        if (getWallpaperManager().getWallpaperInfo() == null) {
            this.mWallpaperType = 1;
        } else {
            this.mWallpaperType = 2;
        }
    }

    public void checkWallpaperType(WindowState snapshotUsedWindow) {
        this.mNeedSendCmd = false;
        if (!this.mWallpaperVisible) {
            if (snapshotUsedWindow != null && snapshotUsedWindow.mAttrs != null && (snapshotUsedWindow.mAttrs.flags & 1048576) != 0) {
                if (getWallpaperManager().getWallpaperInfo() == null) {
                    this.mWallpaperType = 1;
                    return;
                } else {
                    this.mWallpaperType = 2;
                    return;
                }
            }
            this.mWallpaperType = 0;
            if (getWallpaperManager().getWallpaperInfo() != null) {
                String wallpaperPkg = getWallpaperManager().getWallpaperInfo().getPackageName();
                debug("wallpaperPkg = " + wallpaperPkg, new Object[0]);
                if ("com.vivo.livewallpaper.behaviorskylight".equals(wallpaperPkg)) {
                    this.mNeedSendCmd = true;
                    return;
                }
                return;
            }
            return;
        }
        if (getWallpaperManager().getWallpaperInfo() == null) {
            this.mWallpaperType = 1;
        } else {
            this.mWallpaperType = 2;
        }
    }

    public void setWindowState(WindowState win) {
        this.mWin = win;
    }

    public void registerWallpaperVisibilityListener(WindowManagerService wms) {
        this.mWMS = wms;
        if (this.mWMS == null || this.mWallpaper != null) {
            return;
        }
        this.mWallpaper = new WallpaperVisibility();
        this.mWMS.registerWallpaperVisibilityListener(this.mWallpaper, 0);
        info("registerWallpaperVisibilityListener.", new Object[0]);
    }

    public void notifyWallpaper(String phase, boolean deviceInteractive) {
        notifyWallpaper(this.mWin, phase, deviceInteractive);
    }

    public void notifyWallpaper(WindowState win, String phase, boolean deviceInteractive) {
        if ((this.mWallpaperType == 2 || this.mNeedSendCmd) && win != null) {
            try {
                debug("notifyWallpaper " + phase, new Object[0]);
                String commandTag = COMMAND_OFF_FINGERPRINT_UNLOCK;
                if (deviceInteractive) {
                    commandTag = COMMAND_ON_FINGERPRINT_UNLOCK;
                }
                win.notifyWallpaperClientUnlockPhase(commandTag, phase);
            } catch (Exception e) {
                warning("notifyWallpaper ", e);
            }
        }
    }

    public boolean isPicture() {
        return this.mWallpaperType == 1;
    }

    public boolean isLive() {
        return this.mWallpaperType == 2;
    }

    public boolean noWallpaper() {
        return this.mWallpaperType == 0;
    }

    public int getType() {
        return this.mWallpaperType;
    }

    public String getTypeStr() {
        return typeToStr(this.mWallpaperType);
    }

    private String typeToStr(int type) {
        switch (type) {
            case 0:
                return "no wallpaper";
            case 1:
                return "static wallpaper";
            case 2:
                return "dynamic wallpaper";
            default:
                String str = Integer.toString(type);
                return str;
        }
    }

    private WallpaperManager getWallpaperManager() {
        if (this.mWallpaperManager == null) {
            this.mWallpaperManager = (WallpaperManager) this.mContext.getSystemService("wallpaper");
        }
        return this.mWallpaperManager;
    }

    private final class WallpaperVisibility extends IWallpaperVisibilityListener.Stub {
        private WallpaperVisibility() {
        }

        public void onWallpaperVisibilityChanged(boolean visible, int displayId) {
            SnapshotWindowWallpaper.this.mWallpaperVisible = visible;
        }
    }

    private static void debug(String format, Object... args) {
        VSlog.d(TAG, String.format(format, args));
    }

    private static void info(String format, Object... args) {
        VSlog.i(TAG, String.format(format, args));
    }

    private static void warning(String format, Object... args) {
        VSlog.w(TAG, String.format(format, args));
    }
}
