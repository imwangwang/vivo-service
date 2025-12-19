package com.vivo.services.autorecover;

import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.os.SystemProperties;
import com.vivo.common.utils.VLog;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;

/* loaded from: classes.dex */
public class ColorSpaceChecker {
    private static final String PROP_SARS_BITMAP_SCALE = "persist.vivo.sars.bitmapscale";
    private static int sBitmapScale = SystemProperties.getInt(PROP_SARS_BITMAP_SCALE, 32);
    private static final String PROP_SARS_BLACK_RGB = "persist.vivo.sars.blackrgb";
    private static int sBlackRGBThreshold = SystemProperties.getInt(PROP_SARS_BLACK_RGB, 20);
    private static final String PROP_SARS_DEBUG_SCREENSHOT = "persist.vivo.sars.debugscreenshot";
    public static boolean sDebugScreenshot = SystemProperties.getBoolean(PROP_SARS_DEBUG_SCREENSHOT, false);
    private static int sBitmapPixelCount = sBitmapScale * sBitmapScale;

    public static void reloadThreshold() {
        sBitmapScale = SystemProperties.getInt(PROP_SARS_BITMAP_SCALE, 32);
        sBlackRGBThreshold = SystemProperties.getInt(PROP_SARS_BLACK_RGB, 20);
        sDebugScreenshot = SystemProperties.getBoolean(PROP_SARS_DEBUG_SCREENSHOT, false);
        sBitmapPixelCount = sBitmapScale * sBitmapScale;
    }

    public static ColorSpaceStatus checkBitmap(Bitmap bitmap, boolean isOpaque) throws IOException {
        boolean hasAlpha;
        Bitmap newbmp;
        ColorSpaceStatus colorSpaceStatus = new ColorSpaceStatus();
        boolean hasAlpha2 = bitmap.hasAlpha();
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        float widthScale = sBitmapScale / width;
        float heightScale = sBitmapScale / height;
        Matrix matrix = new Matrix();
        matrix.postScale(widthScale, heightScale);
        Bitmap newbmp2 = Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, true);
        debugScaledScreenShot(newbmp2);
        int scaledWidth = newbmp2.getWidth();
        int scaledHeight = newbmp2.getHeight();
        int[] pixels = new int[scaledWidth * scaledHeight];
        newbmp2.getPixels(pixels, 0, scaledWidth, 0, 0, scaledWidth, scaledHeight);
        if (!isOpaque && !hasAlpha2) {
            colorSpaceStatus.mColorSpaceResult = 0;
            colorSpaceStatus.mPixels = pixels;
            return colorSpaceStatus;
        }
        int invalidPixel = 0;
        for (int i = 0; i < scaledHeight; i++) {
            int j = 0;
            while (j < scaledWidth) {
                int argb = pixels[(scaledWidth * i) + j];
                if (isOpaque) {
                    if (!isBlack(argb, hasAlpha2)) {
                        hasAlpha = hasAlpha2;
                        newbmp = newbmp2;
                    } else {
                        invalidPixel++;
                        hasAlpha = hasAlpha2;
                        newbmp = newbmp2;
                    }
                } else {
                    hasAlpha = hasAlpha2;
                    newbmp = newbmp2;
                    long alpha = (argb & 4278190080L) >> 24;
                    if (alpha == 0) {
                        invalidPixel++;
                    }
                }
                j++;
                hasAlpha2 = hasAlpha;
                newbmp2 = newbmp;
            }
        }
        VLog.d(SystemAutoRecoverService.TAG, "invalidPixel pixel = " + invalidPixel);
        if (invalidPixel >= sBitmapPixelCount) {
            if (isOpaque) {
                colorSpaceStatus.mColorSpaceResult = 1;
            } else {
                colorSpaceStatus.mColorSpaceResult = 2;
            }
        }
        if (colorSpaceStatus.mColorSpaceResult == 0) {
            colorSpaceStatus.mPixels = pixels;
        }
        return colorSpaceStatus;
    }

    private static boolean isBlack(int argb, boolean hasAlpha) {
        long alpha = 255;
        if (hasAlpha) {
            alpha = (argb & 4278190080L) >> 24;
        }
        int red = (16711680 & argb) >> 16;
        int green = (65280 & argb) >> 8;
        int blue = argb & 255;
        return alpha == 255 && ((red + green) + blue) / 3 <= sBlackRGBThreshold;
    }

    public static void debugScreenShot(String fileName, Bitmap bitmap) throws IOException {
        File drectory = new File("/data/bbkcore/transparent");
        try {
            if (!drectory.exists() && drectory.mkdir()) {
                drectory.setReadable(true, false);
                drectory.setExecutable(true, false);
                drectory.setWritable(true, false);
            }
            File file = new File(drectory, fileName);
            try {
                FileOutputStream out = new FileOutputStream(file);
                try {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 60, out);
                    VLog.d(SystemAutoRecoverService.TAG, "screenshot saved success. name = " + fileName);
                    out.flush();
                    file.setReadable(true, false);
                    file.setExecutable(true, false);
                    file.setWritable(true, false);
                    out.close();
                } finally {
                }
            } catch (Exception e) {
                VLog.e(SystemAutoRecoverService.TAG, "Save pic error:" + e);
            }
        } catch (Exception e2) {
            VLog.e(SystemAutoRecoverService.TAG, "mkdir cause exception:" + e2);
        }
    }

    private static void debugScaledScreenShot(Bitmap bitmap) throws IOException {
        if (sDebugScreenshot) {
            Date stamp = new Date(System.currentTimeMillis());
            String currentTime = new SimpleDateFormat("yyyyMMdd-HHmmss").format(stamp);
            debugScreenShot("scaled_" + currentTime + ".png", bitmap);
        }
    }

    public static void dump(String prefix, PrintWriter pw) {
        pw.println(prefix + "ColorSpaceCheckerConfig");
        String prefix2 = prefix + "    ";
        pw.println(prefix2 + "sBitmapScale = " + sBitmapScale);
        pw.println(prefix2 + "sBlackRGBThreshold = " + sBlackRGBThreshold);
        pw.println(prefix2 + "sDebugScreenshot = " + sDebugScreenshot);
    }
}
