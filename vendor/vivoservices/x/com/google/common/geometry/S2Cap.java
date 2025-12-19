package vendor.vivoservices.x.com.google.common.geometry;

/* loaded from: classes2.dex */
public final class S2Cap implements S2Region {
    private static final double ROUND_UP = 1.0000000000000002d;
    private final S2Point axis;
    private final double height;

    private S2Cap() {
        this.axis = new S2Point();
        this.height = 0.0d;
    }

    private S2Cap(S2Point axis, double height) {
        this.axis = axis;
        this.height = height;
    }

    public static S2Cap fromAxisHeight(S2Point axis, double height) {
        return new S2Cap(axis, height);
    }

    public static S2Cap fromAxisAngle(S2Point axis, S1Angle angle) {
        double d = Math.sin(angle.radians() * 0.5d);
        return new S2Cap(axis, 2.0d * d * d);
    }

    public static S2Cap fromAxisArea(S2Point axis, double area) {
        return new S2Cap(axis, area / 6.283185307179586d);
    }

    public static S2Cap empty() {
        return new S2Cap(new S2Point(1.0d, 0.0d, 0.0d), -1.0d);
    }

    public static S2Cap full() {
        return new S2Cap(new S2Point(1.0d, 0.0d, 0.0d), 2.0d);
    }

    public S2Point axis() {
        return this.axis;
    }

    public double height() {
        return this.height;
    }

    public double area() {
        return Math.max(0.0d, this.height) * 6.283185307179586d;
    }

    public S1Angle angle() {
        if (isEmpty()) {
            return S1Angle.radians(-1.0d);
        }
        return S1Angle.radians(Math.asin(Math.sqrt(this.height * 0.5d)) * 2.0d);
    }

    public boolean isValid() {
        return S2.isUnitLength(this.axis) && this.height <= 2.0d;
    }

    public boolean isEmpty() {
        return this.height < 0.0d;
    }

    public boolean isFull() {
        return this.height >= 2.0d;
    }

    public S2Cap complement() {
        double cHeight = isFull() ? -1.0d : 2.0d - Math.max(this.height, 0.0d);
        return fromAxisHeight(S2Point.neg(this.axis), cHeight);
    }

    public boolean contains(S2Cap other) {
        return isFull() || other.isEmpty() || angle().radians() >= this.axis.angle(other.axis) + other.angle().radians();
    }

    public boolean interiorIntersects(S2Cap other) {
        return !complement().contains(other);
    }

    public boolean interiorContains(S2Point p) {
        return isFull() || S2Point.sub(this.axis, p).norm2() < this.height * 2.0d;
    }

    public S2Cap addPoint(S2Point p) {
        if (isEmpty()) {
            return new S2Cap(p, 0.0d);
        }
        double dist2 = S2Point.sub(this.axis, p).norm2();
        double newHeight = Math.max(this.height, 0.5000000000000001d * dist2);
        return new S2Cap(this.axis, newHeight);
    }

    public S2Cap addCap(S2Cap other) {
        if (isEmpty()) {
            return new S2Cap(other.axis, other.height);
        }
        double angle = this.axis.angle(other.axis) + other.angle().radians();
        if (angle >= 3.141592653589793d) {
            return new S2Cap(this.axis, 2.0d);
        }
        double d = Math.sin(0.5d * angle);
        double newHeight = Math.max(this.height, 2.0000000000000004d * d * d);
        return new S2Cap(this.axis, newHeight);
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public S2Cap getCapBound() {
        return this;
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public S2LatLngRect getRectBound() {
        if (isEmpty()) {
            return S2LatLngRect.empty();
        }
        S2LatLng axisLatLng = new S2LatLng(this.axis);
        double capAngle = angle().radians();
        boolean allLongitudes = false;
        double[] lat = new double[2];
        char c = 1;
        double[] lng = {-3.141592653589793d, 3.141592653589793d};
        lat[0] = axisLatLng.lat().radians() - capAngle;
        if (lat[0] <= -1.5707963267948966d) {
            lat[0] = -1.5707963267948966d;
            allLongitudes = true;
        }
        lat[1] = axisLatLng.lat().radians() + capAngle;
        if (lat[1] >= 1.5707963267948966d) {
            lat[1] = 1.5707963267948966d;
            allLongitudes = true;
        }
        if (!allLongitudes) {
            double sinA = Math.sqrt(this.height * (2.0d - this.height));
            double sinC = Math.cos(axisLatLng.lat().radians());
            if (sinA <= sinC) {
                double angleA = Math.asin(sinA / sinC);
                lng[0] = Math.IEEEremainder(axisLatLng.lng().radians() - angleA, 6.283185307179586d);
                c = 1;
                lng[1] = Math.IEEEremainder(axisLatLng.lng().radians() + angleA, 6.283185307179586d);
            }
        }
        return new S2LatLngRect(new R1Interval(lat[0], lat[c]), new S1Interval(lng[0], lng[c]));
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public boolean contains(S2Cell cell) {
        S2Point[] vertices = new S2Point[4];
        for (int k = 0; k < 4; k++) {
            vertices[k] = cell.getVertex(k);
            if (!contains(vertices[k])) {
                return false;
            }
        }
        return !complement().intersects(cell, vertices);
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public boolean mayIntersect(S2Cell cell) {
        S2Point[] vertices = new S2Point[4];
        for (int k = 0; k < 4; k++) {
            vertices[k] = cell.getVertex(k);
            if (contains(vertices[k])) {
                return true;
            }
        }
        return intersects(cell, vertices);
    }

    public boolean intersects(S2Cell cell, S2Point[] vertices) {
        if (this.height >= 1.0d || isEmpty()) {
            return false;
        }
        if (cell.contains(this.axis)) {
            return true;
        }
        double sin2Angle = this.height * (2.0d - this.height);
        for (int k = 0; k < 4; k++) {
            S2Point edge = cell.getEdgeRaw(k);
            double dot = this.axis.dotProd(edge);
            if (dot <= 0.0d) {
                if (dot * dot > edge.norm2() * sin2Angle) {
                    return false;
                }
                S2Point dir = S2Point.crossProd(edge, this.axis);
                if (dir.dotProd(vertices[k]) < 0.0d && dir.dotProd(vertices[(k + 1) & 3]) > 0.0d) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean contains(S2Point p) {
        return S2Point.sub(this.axis, p).norm2() <= this.height * 2.0d;
    }

    public boolean equals(Object that) {
        if (!(that instanceof S2Cap)) {
            return false;
        }
        S2Cap other = (S2Cap) that;
        return (this.axis.equals(other.axis) && this.height == other.height) || (isEmpty() && other.isEmpty()) || (isFull() && other.isFull());
    }

    public int hashCode() {
        if (isFull()) {
            return 17;
        }
        if (isEmpty()) {
            return 37;
        }
        int result = (17 * 37) + this.axis.hashCode();
        long heightBits = Double.doubleToLongBits(this.height);
        return (result * 37) + ((int) ((heightBits >>> 32) ^ heightBits));
    }

    boolean approxEquals(S2Cap other, double maxError) {
        return (this.axis.aequal(other.axis, maxError) && Math.abs(this.height - other.height) <= maxError) || (isEmpty() && other.height <= maxError) || ((other.isEmpty() && this.height <= maxError) || ((isFull() && other.height >= 2.0d - maxError) || (other.isFull() && this.height >= 2.0d - maxError)));
    }

    boolean approxEquals(S2Cap other) {
        return approxEquals(other, 1.0E-14d);
    }

    public String toString() {
        return "[Point = " + this.axis.toString() + " Height = " + this.height + "]";
    }
}
