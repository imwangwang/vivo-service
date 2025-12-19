package vendor.vivoservices.x.com.google.common.geometry;

import vendor.vivoservices.x.javax.annotation.Nullable;

/* loaded from: classes2.dex */
public final class S2AreaCentroid {
    private final double area;
    private final S2Point centroid;

    public S2AreaCentroid(double area, @Nullable S2Point centroid) {
        this.area = area;
        this.centroid = centroid;
    }

    public double getArea() {
        return this.area;
    }

    @Nullable
    public S2Point getCentroid() {
        return this.centroid;
    }
}
