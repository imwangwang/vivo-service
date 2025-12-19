package com.vivo.services.autorecover;

import java.util.Arrays;
import java.util.Objects;

/* loaded from: classes.dex */
public final class ColorSpaceStatus {
    public static final int BLACK = 1;
    public static final int NORMAL = 0;
    public static final int TRANSPARENT = 2;
    int mColorSpaceResult = 0;
    int[] mPixels;

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ColorSpaceStatus that = (ColorSpaceStatus) o;
        if (this.mColorSpaceResult == that.mColorSpaceResult && Arrays.equals(this.mPixels, that.mPixels)) {
            return true;
        }
        return false;
    }

    public int hashCode() {
        int result = Objects.hash(Integer.valueOf(this.mColorSpaceResult));
        return (result * 31) + Arrays.hashCode(this.mPixels);
    }
}
