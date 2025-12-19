package vendor.vivoservices.x.com.google.common.geometry;

/* loaded from: classes2.dex */
public class S2Point implements Comparable<S2Point> {
    final double x;
    final double y;
    final double z;

    public S2Point() {
        this.z = 0.0d;
        this.y = 0.0d;
        this.x = 0.0d;
    }

    public S2Point(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static S2Point minus(S2Point p1, S2Point p2) {
        return sub(p1, p2);
    }

    public static S2Point neg(S2Point p) {
        return new S2Point(-p.x, -p.y, -p.z);
    }

    public double norm2() {
        return (this.x * this.x) + (this.y * this.y) + (this.z * this.z);
    }

    public double norm() {
        return Math.sqrt(norm2());
    }

    public static S2Point crossProd(S2Point p1, S2Point p2) {
        return new S2Point((p1.y * p2.z) - (p1.z * p2.y), (p1.z * p2.x) - (p1.x * p2.z), (p1.x * p2.y) - (p1.y * p2.x));
    }

    public static S2Point add(S2Point p1, S2Point p2) {
        return new S2Point(p1.x + p2.x, p1.y + p2.y, p1.z + p2.z);
    }

    public static S2Point sub(S2Point p1, S2Point p2) {
        return new S2Point(p1.x - p2.x, p1.y - p2.y, p1.z - p2.z);
    }

    public double dotProd(S2Point that) {
        return (this.x * that.x) + (this.y * that.y) + (this.z * that.z);
    }

    public static S2Point mul(S2Point p, double m) {
        return new S2Point(m * p.x, p.y * m, p.z * m);
    }

    public static S2Point div(S2Point p, double m) {
        return new S2Point(p.x / m, p.y / m, p.z / m);
    }

    public S2Point ortho() {
        S2Point temp;
        int k = largestAbsComponent();
        if (k == 1) {
            temp = new S2Point(1.0d, 0.0d, 0.0d);
        } else if (k == 2) {
            temp = new S2Point(0.0d, 1.0d, 0.0d);
        } else {
            temp = new S2Point(0.0d, 0.0d, 1.0d);
        }
        return normalize(crossProd(this, temp));
    }

    public int largestAbsComponent() {
        S2Point temp = fabs(this);
        return temp.x > temp.y ? temp.x > temp.z ? 0 : 2 : temp.y > temp.z ? 1 : 2;
    }

    public static S2Point fabs(S2Point p) {
        return new S2Point(Math.abs(p.x), Math.abs(p.y), Math.abs(p.z));
    }

    public static S2Point normalize(S2Point p) {
        double norm = p.norm();
        if (norm != 0.0d) {
            norm = 1.0d / norm;
        }
        return mul(p, norm);
    }

    public double get(int axis) {
        return axis == 0 ? this.x : axis == 1 ? this.y : this.z;
    }

    public double angle(S2Point va) {
        return Math.atan2(crossProd(this, va).norm(), dotProd(va));
    }

    boolean aequal(S2Point that, double margin) {
        return Math.abs(this.x - that.x) < margin && Math.abs(this.y - that.y) < margin && Math.abs(this.z - that.z) < margin;
    }

    public boolean equals(Object that) {
        if (!(that instanceof S2Point)) {
            return false;
        }
        S2Point thatPoint = (S2Point) that;
        return this.x == thatPoint.x && this.y == thatPoint.y && this.z == thatPoint.z;
    }

    public boolean lessThan(S2Point vb) {
        if (this.x < vb.x) {
            return true;
        }
        if (vb.x < this.x) {
            return false;
        }
        if (this.y < vb.y) {
            return true;
        }
        return vb.y >= this.y && this.z < vb.z;
    }

    @Override // java.lang.Comparable
    public int compareTo(S2Point other) {
        if (lessThan(other)) {
            return -1;
        }
        return equals(other) ? 0 : 1;
    }

    public String toString() {
        return "(" + this.x + ", " + this.y + ", " + this.z + ")";
    }

    public String toDegreesString() {
        S2LatLng s2LatLng = new S2LatLng(this);
        return "(" + Double.toString(s2LatLng.latDegrees()) + ", " + Double.toString(s2LatLng.lngDegrees()) + ")";
    }

    public int hashCode() {
        long value = 17 + (17 * 37) + Double.doubleToLongBits(Math.abs(this.x));
        long value2 = value + (value * 37) + Double.doubleToLongBits(Math.abs(this.y));
        long value3 = value2 + (37 * value2) + Double.doubleToLongBits(Math.abs(this.z));
        return (int) ((value3 >>> 32) ^ value3);
    }
}
