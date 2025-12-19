package com.android.server.biometrics.sensors.fingerprint;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.os.SystemProperties;
import android.text.TextUtils;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.fingerprint.Slog;
import java.io.File;
import java.util.Locale;

/* loaded from: classes.dex */
public final class IconPolicy {
    private static final int ANTI_FAKE_VERSION = 3;
    private static final String BITMAP_FILE_ROOT = "/system/etc/fingerprint";
    private static final String PROP_ANTIFAKE = "persist.vivo.fingerprint_antifake";
    private static final String PROP_ILLUMINATOR = "persist.vivo.fingerprint_illuminator";
    private static final String TAG = "UdfpsConfig";
    private static final String PRODUCT = getProp(LcmProperty.VIVO_PRODUCT_MODEL_BBK);
    private static final String PRODUCT_VERSION = getProp("ro.vivo.hardware.version");
    private static final String[] sIcons = {"icon_pressed_green.png", "icon_pressed_cyan.png", "icon_pressed_cyan_small.png", "icon_pressed_cyan_shadow.png", "icon_pressed_cyan_shadow_et713.png", "icon_pressed_yellow_shadow.png", "icon_pressed_white.png", "icon_pressed_white_shadow.png", "icon_pressed_green_shadow.png", "icon_location_circle.png", "icon_pressed_yellow_shadow_et713.png", "icon_pressed_white_b70.png", "icon_pressed_white_b90.png", "icon_pressed_white_red_gsl7001.png", "icon_pressed_yellow_shadow_nvt16605.png", "icon_pressed_yellow_shadow_nvt16605_v2.png", "icon_pressed_yellow_shadow_nvt16605_v3.png", "icon_pressed_white_red_v4_jv0301.png"};
    private static final String[] sAntiIcons = {"null", "icon_white_anti_fake.png", "icon_anti_fake_3mm_b70.png", "icon_anti_fake_g3s_3_0.png"};

    private static native byte[] nDecodeData(byte[] bArr);

    private static native byte[] nDecodeFile(String str);

    private static String getProp(String key) {
        return SystemProperties.get(key, "unknown").toLowerCase(Locale.ENGLISH);
    }

    private static boolean useCyanSmallPng() {
        return isPD1820() || isPD1821();
    }

    private static boolean useCyanShadowPng(String module) {
        if ((isPD1838() || isPD1832CyanShadowSeries() || isPD1824()) && isModuleGf9518(module)) {
            return SystemProperties.getBoolean("vendor.fingerprint.illuminationmode", false);
        }
        if (isPD1913() || isPD1921()) {
            return isModuleGf9518(module);
        }
        return isPD1829() || isPD1836();
    }

    private static boolean useCyanPng() {
        return isPD1832() || isPD1824() || isPD1838();
    }

    private static boolean useGreenPng() {
        return isPD1805() || isPD1806() || isPD1809() || isPD1814() || isPD1816() || isPD1923() || isPD1924() || isPD1931();
    }

    private static String getPressedIconId(String module) {
        if (useCyanSmallPng()) {
            return "icon_pressed_cyan_small.png";
        }
        if (useCyanShadowPng(module)) {
            return "icon_pressed_cyan_shadow.png";
        }
        if (TextUtils.equals("et713", module)) {
            return "icon_pressed_cyan_shadow_et713.png";
        }
        if (useCyanPng()) {
            return "icon_pressed_cyan.png";
        }
        if (!useGreenPng()) {
            return "icon_pressed_cyan_shadow.png";
        }
        return "icon_pressed_green.png";
    }

    private static String getCalibratePressedIconId(String module) {
        if ((isPD1838() || isPD1832CyanShadowSeries()) && isModuleGf9518(module)) {
            return "icon_pressed_cyan_shadow.png";
        }
        return getPressedIconId(module);
    }

    private static Bitmap decodeBitmap(String path, int width, int height) {
        File file = new File(BITMAP_FILE_ROOT, path);
        if (!file.exists() || !file.canRead() || !file.isFile()) {
            Slog.warning(TAG, "file " + file.getPath() + " not readable");
            return null;
        }
        byte[] bitmapData = nDecodeFile(file.getAbsolutePath());
        if (bitmapData == null || bitmapData.length <= 0) {
            Slog.warning(TAG, "file " + file.getPath() + " decode failed");
            return null;
        }
        BitmapFactory.Options opt = new BitmapFactory.Options();
        opt.outWidth = width;
        opt.outHeight = height;
        Bitmap bitmap = BitmapFactory.decodeByteArray(bitmapData, 0, bitmapData.length, opt);
        Slog.debug(TAG, "decoded bitmap: " + bitmap + ", data length: " + bitmapData.length);
        return bitmap;
    }

    private static String tryGetPathFromProp() throws NumberFormatException {
        String v = SystemProperties.get(PROP_ILLUMINATOR);
        if (TextUtils.isEmpty(v)) {
            return null;
        }
        try {
            int illuminator = Integer.parseInt(v);
            if (illuminator >= 0 && illuminator < sIcons.length) {
                return sIcons[illuminator];
            }
        } catch (NumberFormatException e) {
        }
        return v;
    }

    private static String getIlluminatorPath(int illuminator, String module) throws NumberFormatException {
        String path = tryGetPathFromProp();
        if (TextUtils.isEmpty(path)) {
            if (illuminator >= 0 && illuminator < sIcons.length) {
                return sIcons[illuminator];
            }
            return getPressedIconId(module);
        }
        return path;
    }

    public static Bitmap getIlluminatorBitmap(int illuminator, int width, int height, String module) throws NumberFormatException {
        String path = getIlluminatorPath(illuminator, module);
        if (TextUtils.isEmpty(path)) {
            return null;
        }
        return decodeBitmap(path, width, height);
    }

    private static String getAntiFakePath(int illuminator) {
        if (isPD2049()) {
            return "icon_anti_fake_3mm_b70.png";
        }
        if (illuminator != 12) {
            return "icon_anti_fake_g3s_3_0.png";
        }
        return "icon_white_anti_fake.png";
    }

    public static Bitmap getAntiFakeBitmap(int illuminator, int antifake, int width, int height) {
        if (antifake < 3) {
            return null;
        }
        String path = getAntiFakePath(illuminator);
        return decodeBitmap(path, width, height);
    }

    private static Bitmap decodeScaleResource(Bitmap origin, int newWidth, int newHeight) {
        int width = origin.getWidth();
        int height = origin.getHeight();
        if (width == newWidth && height == newHeight) {
            return origin;
        }
        float scaleWidth = newWidth / width;
        float scaleHeight = newHeight / height;
        Matrix matrix = new Matrix();
        matrix.postScale(scaleWidth, scaleHeight);
        return Bitmap.createBitmap(origin, 0, 0, width, height, matrix, true);
    }

    private static Bitmap createCircleBitmap(int width, int height, int color) {
        Paint paint = new Paint(1);
        paint.setColor(color);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawCircle(width / 2.0f, height / 2.0f, Math.min(width, height) / 2.0f, paint);
        return bitmap;
    }

    public static boolean isModuleGf9518(String module) {
        return TextUtils.equals("gf9518", module);
    }

    public static boolean isPD1820() {
        return PRODUCT.startsWith("pd1820");
    }

    public static boolean isPD1821() {
        return PRODUCT.startsWith("pd1821");
    }

    public static boolean isPD1824() {
        return PRODUCT.startsWith("pd1824");
    }

    public static boolean isPD1829() {
        return PRODUCT.startsWith("pd1829");
    }

    public static boolean isPD1836() {
        return PRODUCT.startsWith("pd1836");
    }

    public static boolean isPD1838() {
        return PRODUCT.startsWith("pd1838");
    }

    public static boolean isPD1832CyanShadowSeries() {
        return isPD1832MA() || isPD1832ME();
    }

    public static boolean isPD1832MA() {
        return PRODUCT_VERSION.startsWith("pd1832ma");
    }

    public static boolean isPD1832ME() {
        return PRODUCT_VERSION.startsWith("pd1832me");
    }

    public static boolean isPD1913() {
        return PRODUCT.startsWith("pd1913");
    }

    public static boolean isPD1921() {
        return PRODUCT.startsWith("pd1921");
    }

    public static boolean isPD1832() {
        return PRODUCT.startsWith("pd1832");
    }

    public static boolean isPD1805() {
        return PRODUCT.startsWith("pd1805");
    }

    public static boolean isPD1806() {
        return PRODUCT.startsWith("pd1806");
    }

    public static boolean isPD1809() {
        return PRODUCT.startsWith("pd1809");
    }

    public static boolean isPD1814() {
        return PRODUCT.startsWith("pd1814");
    }

    public static boolean isPD1816() {
        return PRODUCT.startsWith("pd1816");
    }

    public static boolean isPD1924() {
        return PRODUCT.startsWith("pd1924");
    }

    public static boolean isPD1923() {
        return PRODUCT.startsWith("pd1923");
    }

    public static boolean isPD1931() {
        return PRODUCT.startsWith("pd1931");
    }

    public static boolean isPD2049() {
        return PRODUCT.startsWith("pd2049");
    }
}
