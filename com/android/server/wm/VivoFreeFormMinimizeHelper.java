package com.android.server.wm;

import android.R;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.hardware.display.DisplayManagerGlobal;
import android.os.FtBuild;
import android.os.UserHandle;
import android.util.DisplayMetrics;
import android.util.Pair;
import android.view.Display;
import android.view.DisplayCutout;
import com.vivo.content.IconRedrawManger;
import com.vivo.content.ImageUtil;
import com.vivo.services.rms.ProcessList;
import java.lang.reflect.Field;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeFormMinimizeHelper {
    private static final String TAG = "VivoFreeFormMinimizeHelper";

    enum Position {
        LEFT,
        RIGHT,
        INVALID
    }

    protected static Context createDefaultConfigurationContext(Context baseContext) {
        Resources resources = baseContext.getResources();
        DisplayMetrics displayMetrics = resources.getDisplayMetrics();
        Configuration configuration = new Configuration();
        Point displaySize = new Point();
        baseContext.getDisplayNoVerify().getRealSize(displaySize);
        int sw = Math.min(displaySize.x, displaySize.y);
        int defaultDensity = getDefaultDensityAccordingSmallestWidth(sw);
        if (displayMetrics.densityDpi == defaultDensity) {
            return baseContext;
        }
        configuration.densityDpi = defaultDensity;
        Context newContext = baseContext.createConfigurationContext(configuration);
        return newContext;
    }

    static int getDefaultDensityAccordingSmallestWidth(int sw) {
        if (sw == 1440) {
            return 640;
        }
        if (sw == 1080 || sw == 1134) {
            return ProcessList.NORMAL_PROTECT_PROCESS_ADJ;
        }
        if (sw == 1260) {
            return 560;
        }
        int density = DisplayMetrics.DENSITY_DEVICE_STABLE;
        return density;
    }

    protected static Pair<Position, Integer> ensureVivoMinimizeFreeFormPosition(Context context, WindowManagerService wms, Rect freeFormScaledBound, Point displayFrame, int navBarPosition, boolean moveOutScreen) throws Resources.NotFoundException {
        if (wms == null || freeFormScaledBound == null || freeFormScaledBound.isEmpty()) {
            return new Pair<>(Position.INVALID, -1);
        }
        Point storedPoint = null;
        if (wms.getVivoInjectInstance() != null && !moveOutScreen) {
            storedPoint = wms.getVivoInjectInstance().getStoredMinimizeFreeformToPoint();
        }
        Position position = null;
        if (storedPoint != null && storedPoint.y > 0) {
            position = storedPoint.x > displayFrame.x / 2 ? Position.RIGHT : Position.LEFT;
        }
        if (position == null) {
            int left = freeFormScaledBound.left;
            int right = displayFrame.x - freeFormScaledBound.right;
            int min = Math.min(left, right);
            position = min == right ? Position.RIGHT : Position.LEFT;
        }
        if ((position == Position.LEFT && navBarPosition == 1) || (position == Position.RIGHT && navBarPosition == 2)) {
            int navigationBarHeight = context.getResources().getDimensionPixelSize(R.dimen.notification_badge_size);
            return new Pair<>(position, Integer.valueOf(navigationBarHeight));
        }
        return new Pair<>(position, -1);
    }

    /* JADX WARN: Removed duplicated region for block: B:100:0x028c  */
    /* JADX WARN: Removed duplicated region for block: B:101:0x028e  */
    /* JADX WARN: Removed duplicated region for block: B:104:0x0292  */
    /* JADX WARN: Removed duplicated region for block: B:105:0x0294  */
    /* JADX WARN: Removed duplicated region for block: B:110:0x02ad  */
    /* JADX WARN: Removed duplicated region for block: B:111:0x02b0  */
    /* JADX WARN: Removed duplicated region for block: B:114:0x02dd  */
    /* JADX WARN: Removed duplicated region for block: B:115:0x02e8  */
    /* JADX WARN: Removed duplicated region for block: B:118:0x0309  */
    /* JADX WARN: Removed duplicated region for block: B:127:0x034a  */
    /* JADX WARN: Removed duplicated region for block: B:130:0x0356  */
    /* JADX WARN: Removed duplicated region for block: B:131:0x036b  */
    /* JADX WARN: Removed duplicated region for block: B:138:0x039a  */
    /* JADX WARN: Removed duplicated region for block: B:139:0x03a9  */
    /* JADX WARN: Removed duplicated region for block: B:49:0x01ac  */
    /* JADX WARN: Removed duplicated region for block: B:50:0x01b4  */
    /* JADX WARN: Removed duplicated region for block: B:53:0x01c9  */
    /* JADX WARN: Removed duplicated region for block: B:54:0x01cf  */
    /* JADX WARN: Removed duplicated region for block: B:68:0x022c  */
    /* JADX WARN: Removed duplicated region for block: B:74:0x023c  */
    /* JADX WARN: Removed duplicated region for block: B:76:0x0244  */
    /* JADX WARN: Removed duplicated region for block: B:79:0x024a  */
    /* JADX WARN: Removed duplicated region for block: B:86:0x0267  */
    /* JADX WARN: Removed duplicated region for block: B:93:0x0277  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    static android.os.Bundle getMinimizeVivoFreeFormInfo(com.android.server.wm.WindowManagerService r46, android.graphics.Rect r47, android.graphics.Rect r48, float r49, boolean r50, boolean r51, boolean r52) throws android.content.res.Resources.NotFoundException {
        /*
            Method dump skipped, instructions count: 1063
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFreeFormMinimizeHelper.getMinimizeVivoFreeFormInfo(com.android.server.wm.WindowManagerService, android.graphics.Rect, android.graphics.Rect, float, boolean, boolean, boolean):android.os.Bundle");
    }

    private static Point resetIconPositionIfNeed(Point displayFrame, Point iconPosition) {
        VSlog.d(TAG, "resetIconPositionIfNeed displayFrame:" + displayFrame + ", iconPosition: " + iconPosition);
        if (iconPosition.x > displayFrame.x) {
            return new Point(-1, -1);
        }
        return iconPosition;
    }

    private static void ensureHangUpInnerScreen(Context localContext, Point toPoint, Rect out, Rect displayFrame, Position position, int navBarPosition) throws Resources.NotFoundException {
        Display display = DisplayManagerGlobal.getInstance().getRealDisplay(0);
        DisplayCutout displayCutout = display.getCutout();
        int navBarHeight = localContext.getResources().getDimensionPixelSize(R.dimen.notification_badge_size);
        if (displayCutout != null) {
            Rect[] bounds = displayCutout.getBoundingRectsAll();
            if (position == Position.LEFT && bounds[0] != null && Rect.intersects(bounds[0], out)) {
                if (out.centerY() < bounds[0].bottom) {
                    toPoint.y = bounds[0].top - out.height();
                } else {
                    toPoint.y = bounds[0].bottom;
                }
            }
            if (position == Position.RIGHT && bounds[2] != null && Rect.intersects(bounds[2], out)) {
                if (out.centerY() < bounds[2].bottom) {
                    toPoint.y = bounds[2].top - out.height();
                } else {
                    toPoint.y = bounds[2].bottom;
                }
            }
        }
        VSlog.d(TAG, "emend out: " + out + ", displayFrame: " + displayFrame);
        if (displayFrame.contains(out)) {
            if (!VivoFreeformUtils.sIsVosProduct && navBarPosition == -1 && out.bottom > displayFrame.bottom - navBarHeight) {
                toPoint.y -= navBarHeight;
                return;
            }
            return;
        }
        if (out.top < displayFrame.top) {
            toPoint.y = displayFrame.top;
            return;
        }
        if (out.bottom > displayFrame.bottom - navBarHeight) {
            if (!VivoFreeformUtils.sIsVosProduct && navBarPosition != 4) {
                toPoint.y = (displayFrame.bottom - out.height()) - navBarHeight;
            } else if (out.bottom > displayFrame.bottom) {
                toPoint.y = displayFrame.bottom - out.height();
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:42:0x00e3  */
    /* JADX WARN: Removed duplicated region for block: B:43:0x0100  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    protected static android.graphics.Bitmap createVivoFreeFormAppIconBmp(com.android.server.wm.ActivityRecord r18, android.content.Context r19) throws android.content.pm.PackageManager.NameNotFoundException {
        /*
            Method dump skipped, instructions count: 295
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFreeFormMinimizeHelper.createVivoFreeFormAppIconBmp(com.android.server.wm.ActivityRecord, android.content.Context):android.graphics.Bitmap");
    }

    private static Bitmap getAppDrawableIcon(Context context, String pkgName, boolean addBorder) throws PackageManager.NameNotFoundException {
        PackageManager packageManager;
        Bitmap appIcon;
        if (context == null || (packageManager = context.getPackageManager()) == null) {
            return null;
        }
        ApplicationInfo applicationInfo = new ApplicationInfo();
        try {
            applicationInfo = packageManager.getApplicationInfo(pkgName, 0);
        } catch (Exception e) {
            VSlog.e(TAG, "Exception occurs during get ApplicationInfo: " + e);
        }
        Drawable icon = applicationInfo.loadIcon(packageManager);
        if (FtBuild.getRomVersion() >= 9.0d || VivoFreeformUtils.isFos14()) {
            appIcon = IconRedrawManger.getInstance(context).createIconBitmap(context, icon, applicationInfo.packageName, (String) null, addBorder);
        } else {
            appIcon = ImageUtil.getInstance(context).createRedrawIconBitmap(icon);
        }
        if (appIcon == null && icon != null) {
            Bitmap appIcon2 = ((BitmapDrawable) icon).getBitmap();
            return appIcon2;
        }
        return appIcon;
    }

    public static String getAppIconThemePathIfNeeded(Context context, String pkgName) throws NoSuchFieldException {
        if (context == null || !"com.android.mms".equals(pkgName)) {
            return null;
        }
        IconRedrawManger redrawManger = IconRedrawManger.getInstance(context);
        try {
            Field field = redrawManger.getClass().getDeclaredField("mThemePtah");
            field.setAccessible(true);
            try {
                String path = (String) field.get(redrawManger);
                return path;
            } catch (IllegalAccessException e) {
                return null;
            }
        } catch (NoSuchFieldException e2) {
            return null;
        }
    }

    private static Bitmap getDoubleInstanceAppDrawableIcon(Context context, String pkgName, boolean addBorder, int doubleAppUserId) throws PackageManager.NameNotFoundException {
        PackageManager packageManager;
        Bitmap appIcon;
        if (context == null || (packageManager = context.getPackageManager()) == null) {
            return null;
        }
        ApplicationInfo applicationInfo = new ApplicationInfo();
        try {
            applicationInfo = packageManager.getApplicationInfo(pkgName, 0);
        } catch (Exception e) {
            VSlog.e(TAG, "Exception occurs during get ApplicationInfo: " + e);
        }
        Drawable icon = applicationInfo.loadIcon(packageManager);
        UserHandle uh = new UserHandle(doubleAppUserId);
        Drawable doubleAppIcon = packageManager.getUserBadgedIcon(icon, uh);
        if (FtBuild.getRomVersion() >= 9.0d || VivoFreeformUtils.isFos14()) {
            appIcon = IconRedrawManger.getInstance(context).createDoubleAppBitmap(context, icon, applicationInfo.packageName, (String) null, addBorder);
        } else {
            appIcon = ImageUtil.getInstance(context).createRedrawIconBitmap(doubleAppIcon);
        }
        if (appIcon == null) {
            Bitmap appIcon2 = ((BitmapDrawable) doubleAppIcon).getBitmap();
            return appIcon2;
        }
        return appIcon;
    }
}
