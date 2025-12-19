package com.android.server.wm;

import android.R;
import android.content.Context;
import android.graphics.ColorSpace;
import android.hardware.HardwareBuffer;
import android.media.Image;
import android.media.ImageReader;
import android.text.TextUtils;
import android.window.TaskSnapshot;
import com.vivo.fastunlock.SnapshotConfig;
import com.vivo.services.qos.QoSConstants;
import java.nio.ByteBuffer;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class SnapshotWindowLauncher {
    public static final int CHECK_FULLOPAQUEWIN_ALPHA = 1;
    public static final int CHECK_LAUNCH_DRAWER_ALPHA = 2;
    private static final int MINUS_SCREEN_X = 8;
    private static final String TAG = "SnapshotWindowLauncher";
    private Context mContext;
    private boolean mIsHomePage;
    private boolean mIsLeftPage;
    private boolean mLauncherAnimEnable;
    private int mStatusbarHeight = 0;
    private WindowState mUsedWin;

    public SnapshotWindowLauncher(Context context) {
        this.mContext = context;
    }

    public void onSystemReady() {
        this.mStatusbarHeight = this.mContext.getResources().getDimensionPixelSize(R.dimen.text_size_body_2_material);
    }

    public void SetIconAnimEnable(boolean opened) {
        this.mLauncherAnimEnable = opened;
    }

    public boolean IconAnimIsEnable() {
        return this.mLauncherAnimEnable;
    }

    public void checkLauncherLeftPage(WindowState w) {
        this.mIsHomePage = false;
        this.mIsLeftPage = false;
        this.mUsedWin = w;
        if (w == null) {
            return;
        }
        if (isHiBoard(w)) {
            debug("is HiBoard", new Object[0]);
            this.mIsLeftPage = true;
            return;
        }
        if (!winPkgIsLauncher(w)) {
            this.mIsLeftPage = false;
            return;
        }
        WindowState mainWin = null;
        try {
            ActivityRecord r = w.mActivityRecord;
            mainWin = r.findMainWindow();
        } catch (Exception ex) {
            warning("isLauncherLeftPage Exception: ", ex);
        }
        this.mIsLeftPage = mainWin != w;
        this.mIsHomePage = true ^ this.mIsLeftPage;
        if (this.mIsHomePage && isSettingsLauncherPage(w)) {
            this.mIsHomePage = false;
        }
        debug("-1 launch : " + this.mIsLeftPage, new Object[0]);
    }

    public boolean isSettingsLauncherPage(WindowState win) {
        if (win != null && win.mAttrs != null) {
            CharSequence activityName = win.mAttrs.getTitle();
            for (String item : SnapshotConfig.UNLOCK_ANIM_SETTINGS_ACTIVITY_LIST) {
                if (TextUtils.equals(activityName, item)) {
                    debug("isSettingsLauncherPage", new Object[0]);
                    return true;
                }
            }
        }
        return false;
    }

    public boolean isLeftPage() {
        return this.mIsLeftPage;
    }

    public boolean isHomePage() {
        return this.mIsHomePage;
    }

    public boolean isHomePageWithAnim() {
        return this.mLauncherAnimEnable && this.mIsHomePage;
    }

    public boolean isHiBoardOrHome(WindowState w) {
        return isHiBoard(w) || winPkgIsLauncher(w);
    }

    public boolean isLaunchDrawer(TaskSnapshot taskSnapshot) {
        if (taskSnapshot == null || !this.mIsHomePage) {
            return false;
        }
        int alpha = getGraphicBufferAlpha(taskSnapshot.getHardwareBuffer(), taskSnapshot.getColorSpace(), 2);
        if (alpha >= 0) {
            return alpha > 96;
        }
        warning("launch alpha " + alpha, new Object[0]);
        return false;
    }

    public boolean isLauncherPkg(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        return str.startsWith("com.bbk.launcher") || str.startsWith("com.android.launcher") || str.startsWith(QoSConstants.PKG_FLIP_LAUNCHER);
    }

    private boolean winPkgIsLauncher(WindowState win) {
        if (win == null) {
            return false;
        }
        return isLauncherPkg(win.getOwningPackage());
    }

    public boolean isHiBoard(WindowState win) {
        if (win != null && win.mAttrs != null && TextUtils.equals(win.mAttrs.getTitle(), "HiBoard")) {
            return true;
        }
        return false;
    }

    private int checkXline0Alpha(ByteBuffer buffer, int width, int y, int pixelStride, int rowStride) {
        int x = 1;
        int alpha = -1;
        int offset = (y * rowStride) + (1 * pixelStride);
        while (true) {
            if (x >= width - 1) {
                break;
            }
            alpha = buffer.get(offset + 3) & UnsignedBytes.MAX_VALUE;
            if (alpha < 255) {
                debug("(" + x + ", " + y + ") alpha=" + alpha + " (0,0)=" + (255 & buffer.get(3)), new Object[0]);
                break;
            }
            offset += pixelStride;
            x++;
        }
        return alpha;
    }

    public int getGraphicBufferAlpha(HardwareBuffer hardwareBuffer, ColorSpace colorSpace, int checkType) {
        if (hardwareBuffer != null && hardwareBuffer.getFormat() == 1) {
            ImageReader ir = ImageReader.newInstance(hardwareBuffer.getWidth(), hardwareBuffer.getHeight(), hardwareBuffer.getFormat(), 1);
            ir.getSurface().attachAndQueueBufferWithColorSpace(hardwareBuffer, colorSpace);
            Image image = ir.acquireLatestImage();
            if (image == null || image.getPlanes().length == 0) {
                ir.close();
                return -2;
            }
            Image.Plane plane = image.getPlanes()[0];
            ByteBuffer buffer = plane.getBuffer();
            int width = image.getWidth();
            int height = image.getHeight();
            int pixelStride = plane.getPixelStride();
            int rowStride = plane.getRowStride();
            int alpha = -1;
            if (checkType == 2) {
                int y = height / 2;
                int offset = (y * rowStride) + (8 * pixelStride);
                int alpha2 = buffer.get(offset + 3) & UnsignedBytes.MAX_VALUE;
                debug("(8, h/2)  alpha=" + alpha2 + "  (0,0)=" + (255 & buffer.get(3)), new Object[0]);
                alpha = alpha2;
            } else if (checkType == 1) {
                int y2 = this.mStatusbarHeight + (this.mStatusbarHeight >> 1);
                int alpha3 = checkXline0Alpha(buffer, width, y2, pixelStride, rowStride);
                if (alpha3 != 255) {
                    alpha = alpha3;
                } else {
                    int y3 = height - (this.mStatusbarHeight << 1);
                    alpha = alpha3;
                    checkXline0Alpha(buffer, width, y3, pixelStride, rowStride);
                }
            }
            ir.close();
            return alpha;
        }
        return -1;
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
