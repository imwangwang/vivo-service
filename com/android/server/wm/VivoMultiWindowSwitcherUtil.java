package com.android.server.wm;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.os.FtBuild;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.view.View;
import com.android.server.display.brightness.dc.VivoLcmDcManager;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.common.widget.BlurRenderView;

/* loaded from: classes.dex */
public class VivoMultiWindowSwitcherUtil {
    public static boolean DEBUG = false;
    public static final String FEATURE_HOLE_SCREEN = "vivo.hardware.holescreen";
    public static final boolean HOLE_SCREEN_SUPPORT;
    public static final String MINILAUNCHER_ACTIVITY = "com.vivo.smartmultiwindow.minilauncher2.Launcher";
    public static final boolean OS_ROM_13;
    private static final String TAG = "BlurUtil";
    public static final boolean sIsFoldableDevice;
    public static final boolean sIsPadDevice = FtDeviceInfo.getDeviceType().equals("tablet");

    public enum HalfType {
        LEFT,
        RIGHT,
        TOP,
        BOTTOM,
        ALL
    }

    static {
        OS_ROM_13 = FtBuild.getRomVersion() >= 13.0f;
        HOLE_SCREEN_SUPPORT = FtFeature.isFeatureSupport(FEATURE_HOLE_SCREEN);
        sIsFoldableDevice = "foldable".equals(FtDeviceInfo.getDeviceType());
        DEBUG = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    }

    public static Bitmap scaleBitmap(Bitmap image, float scale) {
        Matrix matrix = new Matrix();
        matrix.setScale(scale, scale);
        return Bitmap.createBitmap(image, 0, 0, image.getWidth(), image.getHeight(), matrix, true);
    }

    public static Bitmap blurBitmap(Bitmap bitmap, float scale, float radius, int color) {
        if (bitmap == null) {
            return null;
        }
        Bitmap bitmap2 = bitmap.copy(Bitmap.Config.ARGB_8888, true);
        Bitmap scaleBitmap = scaleBitmap(bitmap2, scale);
        bitmap2.recycle();
        Canvas canvas = new Canvas(scaleBitmap);
        canvas.drawColor(color);
        BlurRenderView.doStackBlur(scaleBitmap, scaleBitmap.getWidth(), scaleBitmap.getHeight(), (int) radius, 1.0f);
        Matrix matrix = new Matrix();
        matrix.setScale(1.0f / scale, 1.0f / scale);
        Bitmap output = Bitmap.createBitmap(scaleBitmap, 0, 0, scaleBitmap.getWidth(), scaleBitmap.getHeight(), matrix, true);
        scaleBitmap.recycle();
        return output;
    }

    public static Bitmap getBitmapFromView(View view) {
        if (view == null) {
            return null;
        }
        int height = view.getHeight();
        int width = view.getWidth();
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        view.draw(canvas);
        return bitmap;
    }

    public static void scaleRect(Rect rect, float ratio) {
        if (rect == null) {
            return;
        }
        int insetX = (int) ((rect.width() * (1.0f - ratio)) / 2.0f);
        int insetY = (int) ((rect.height() * (1.0f - ratio)) / 2.0f);
        rect.inset(insetX, insetY);
    }

    public static void scaleRectLeftTop(Rect rect, float scale) {
        if (rect == null) {
            return;
        }
        rect.right -= (int) (rect.width() * (1.0f - scale));
        rect.bottom -= (int) (rect.height() * (1.0f - scale));
    }

    public static boolean isInNightMode(Context context) {
        if (!VivoMultiWindowFeature.IS_VIVO_SUPPORT_NIGHTMODE_PROPERTY) {
            return false;
        }
        int mode = Settings.System.getInt(context.getContentResolver(), VivoLcmDcManager.VIVO_DARK_COLOR, 0);
        return 1 == mode;
    }

    public static Rect getViewRectInScreen(View view) {
        Rect rect = new Rect();
        if (view.getVisibility() == 8) {
            return rect;
        }
        int[] pos = new int[2];
        view.getLocationOnScreen(pos);
        rect.set(pos[0], pos[1], pos[0] + view.getWidth(), pos[1] + view.getHeight());
        return rect;
    }

    public static int reverseDockSide(int dockside) {
        switch (dockside) {
            case 1:
                return 3;
            case 2:
                return 4;
            case 3:
                return 1;
            case 4:
                return 2;
            default:
                return -1;
        }
    }
}
