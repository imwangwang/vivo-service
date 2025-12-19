package vendor.vivoservices.x.com.google.common.geometry;

/* loaded from: classes2.dex */
public final class S1Angle implements Comparable<S1Angle> {
    private final double radians;

    public double radians() {
        return this.radians;
    }

    public double degrees() {
        return this.radians * 57.29577951308232d;
    }

    public long e5() {
        return Math.round(degrees() * 100000.0d);
    }

    public long e6() {
        return Math.round(degrees() * 1000000.0d);
    }

    public long e7() {
        return Math.round(degrees() * 1.0E7d);
    }

    public S1Angle() {
        this.radians = 0.0d;
    }

    private S1Angle(double radians) {
        this.radians = radians;
    }

    public S1Angle(S2Point x, S2Point y) {
        this.radians = x.angle(y);
    }

    public boolean equals(Object that) {
        return (that instanceof S1Angle) && radians() == ((S1Angle) that).radians();
    }

    public int hashCode() {
        long value = Double.doubleToLongBits(this.radians);
        return (int) ((value >>> 32) ^ value);
    }

    public boolean lessThan(S1Angle that) {
        return radians() < that.radians();
    }

    public boolean greaterThan(S1Angle that) {
        return radians() > that.radians();
    }

    public boolean lessOrEquals(S1Angle that) {
        return radians() <= that.radians();
    }

    public boolean greaterOrEquals(S1Angle that) {
        return radians() >= that.radians();
    }

    public static S1Angle max(S1Angle left, S1Angle right) {
        return right.greaterThan(left) ? right : left;
    }

    public static S1Angle min(S1Angle left, S1Angle right) {
        return right.greaterThan(left) ? left : right;
    }

    public static S1Angle radians(double radians) {
        return new S1Angle(radians);
    }

    public static S1Angle degrees(double degrees) {
        return new S1Angle(0.017453292519943295d * degrees);
    }

    public static S1Angle e5(long e5) {
        return degrees(e5 * 1.0E-5d);
    }

    public static S1Angle e6(long e6) {
        return degrees(e6 * 1.0E-6d);
    }

    public static S1Angle e7(long e7) {
        return degrees(e7 * 1.0E-7d);
    }

    public String toString() {
        return degrees() + "d";
    }

    @Override // java.lang.Comparable
    public int compareTo(S1Angle that) {
        if (this.radians < that.radians) {
            return -1;
        }
        return this.radians > that.radians ? 1 : 0;
    }
}
