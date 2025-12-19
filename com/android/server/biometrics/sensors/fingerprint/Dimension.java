package com.android.server.biometrics.sensors.fingerprint;

import android.text.TextUtils;
import android.util.DisplayMetrics;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* loaded from: classes.dex */
public final class Dimension {
    public static final int UNIT_TYPE_DP = 3;
    public static final int UNIT_TYPE_MM = 2;
    public static final int UNIT_TYPE_PIXEL = 1;
    public static final int UNIT_TYPE_RATIO = 5;
    public static final int UNIT_TYPE_SP = 4;
    public static final int UNIT_TYPE_UNKNOWN = 0;
    public final float pitch;
    public final int unit;

    public @interface UnitType {
    }

    private Dimension(String p, String u) throws NumberFormatException {
        float value = 0.0f;
        try {
            value = Float.parseFloat(p);
        } catch (NumberFormatException e) {
        }
        if (TextUtils.equals(u, "dp")) {
            this.unit = 3;
        } else if (TextUtils.equals(u, "px")) {
            this.unit = 1;
        } else if (TextUtils.equals(u, "sp")) {
            this.unit = 4;
        } else if (TextUtils.equals(u, "mm")) {
            this.unit = 2;
        } else if (TextUtils.equals(u, "in")) {
            this.unit = 2;
            value *= 25.4f;
        } else if (TextUtils.equals(u, "pt")) {
            this.unit = 2;
            value *= 0.34324324f;
        } else if (TextUtils.equals(u, "cm")) {
            this.unit = 2;
            value *= 10.0f;
        } else if (TextUtils.equals(u, "m")) {
            this.unit = 2;
            value *= 1000.0f;
        } else if (TextUtils.equals(u, "km")) {
            this.unit = 2;
            value *= 1000000.0f;
        } else if (TextUtils.equals(u, "f")) {
            this.unit = 5;
        } else if (TextUtils.isEmpty(u)) {
            int tmpUnit = 1;
            try {
                Integer.parseInt(p);
            } catch (NumberFormatException e2) {
                tmpUnit = 5;
            }
            this.unit = tmpUnit;
        } else {
            this.unit = 0;
            throw new NumberFormatException("Invalid Unit \"" + u + "\"");
        }
        this.pitch = value;
    }

    public Dimension(float p, int u) {
        this.pitch = p;
        this.unit = u;
    }

    private static float getWidthAtPortrait(DisplayMetrics dm) {
        return dm.widthPixels < dm.heightPixels ? dm.widthPixels : dm.heightPixels;
    }

    private static float getHeightAtPortrait(DisplayMetrics dm) {
        return dm.widthPixels < dm.heightPixels ? dm.heightPixels : dm.widthPixels;
    }

    public float getWidthRatio(DisplayMetrics dm) {
        switch (this.unit) {
            case 5:
                return this.pitch;
            default:
                return getWidthPixels(dm) / getWidthAtPortrait(dm);
        }
    }

    public float getHeightRatio(DisplayMetrics dm) {
        switch (this.unit) {
            case 5:
                return this.pitch;
            default:
                return getHeightPixels(dm) / getHeightAtPortrait(dm);
        }
    }

    public float getWidthPixels(DisplayMetrics dm) {
        switch (this.unit) {
            case 1:
                return this.pitch;
            case 2:
                return mmToPixel(this.pitch, Math.min(dm.xdpi, dm.ydpi));
            case 3:
                return this.pitch * dm.density;
            case 4:
                return this.pitch * dm.scaledDensity;
            case 5:
                return this.pitch * getWidthAtPortrait(dm);
            default:
                return this.pitch;
        }
    }

    public float getHeightPixels(DisplayMetrics dm) {
        switch (this.unit) {
            case 1:
                return this.pitch;
            case 2:
                return mmToPixel(this.pitch, Math.max(dm.xdpi, dm.ydpi));
            case 3:
                return this.pitch * dm.density;
            case 4:
                return this.pitch * dm.scaledDensity;
            case 5:
                return this.pitch * getHeightAtPortrait(dm);
            default:
                return this.pitch;
        }
    }

    private static int mmToPixel(float mm, float dpi) {
        return Math.round((mm * dpi) / 25.4f);
    }

    public String toString() {
        return this.pitch + unitToString(this.unit);
    }

    public static Dimension parseDimension(String string) {
        if (TextUtils.isEmpty(string)) {
            return null;
        }
        Pattern pattern = Pattern.compile("^([\\+\\-0-9\\.]+)([a-z]*)$");
        Matcher matcher = pattern.matcher(string);
        if (matcher.find()) {
            String pitch = matcher.group(1);
            String unit = matcher.group(2);
            try {
                return new Dimension(pitch, unit);
            } catch (NumberFormatException e) {
            }
        }
        return null;
    }

    public static String unitToString(int unit) {
        switch (unit) {
            case 1:
                return "px";
            case 2:
                return "mm";
            case 3:
                return "dp";
            case 4:
                return "sp";
            case 5:
                return "f";
            default:
                return "";
        }
    }
}
