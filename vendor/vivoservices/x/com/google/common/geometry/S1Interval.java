package vendor.vivoservices.x.com.google.common.geometry;

/* loaded from: classes2.dex */
public final class S1Interval implements Cloneable {
    private final double hi;
    private final double lo;

    public S1Interval(double lo, double hi) {
        this(lo, hi, false);
    }

    public S1Interval(S1Interval interval) {
        this.lo = interval.lo;
        this.hi = interval.hi;
    }

    private S1Interval(double lo, double hi, boolean checked) {
        double newLo = lo;
        double newHi = hi;
        if (!checked) {
            if (lo == -3.141592653589793d && hi != 3.141592653589793d) {
                newLo = 3.141592653589793d;
            }
            if (hi == -3.141592653589793d && lo != 3.141592653589793d) {
                newHi = 3.141592653589793d;
            }
        }
        this.lo = newLo;
        this.hi = newHi;
    }

    public static S1Interval empty() {
        return new S1Interval(3.141592653589793d, -3.141592653589793d, true);
    }

    public static S1Interval full() {
        return new S1Interval(-3.141592653589793d, 3.141592653589793d, true);
    }

    public static S1Interval fromPoint(double p) {
        if (p == -3.141592653589793d) {
            p = 3.141592653589793d;
        }
        return new S1Interval(p, p, true);
    }

    public static S1Interval fromPointPair(double p1, double p2) {
        if (p1 == -3.141592653589793d) {
            p1 = 3.141592653589793d;
        }
        if (p2 == -3.141592653589793d) {
            p2 = 3.141592653589793d;
        }
        if (positiveDistance(p1, p2) <= 3.141592653589793d) {
            return new S1Interval(p1, p2, true);
        }
        return new S1Interval(p2, p1, true);
    }

    public double lo() {
        return this.lo;
    }

    public double hi() {
        return this.hi;
    }

    public boolean isValid() {
        return Math.abs(lo()) <= 3.141592653589793d && Math.abs(hi()) <= 3.141592653589793d && (lo() != -3.141592653589793d || hi() == 3.141592653589793d) && (hi() != -3.141592653589793d || lo() == 3.141592653589793d);
    }

    public boolean isFull() {
        return hi() - lo() == 6.283185307179586d;
    }

    public boolean isEmpty() {
        return lo() - hi() == 6.283185307179586d;
    }

    public boolean isInverted() {
        return lo() > hi();
    }

    public double getCenter() {
        double center = (lo() + hi()) * 0.5d;
        if (isInverted()) {
            return center <= 0.0d ? 3.141592653589793d + center : center - 3.141592653589793d;
        }
        return center;
    }

    public double getLength() {
        double length = hi() - lo();
        if (length >= 0.0d) {
            return length;
        }
        double length2 = length + 6.283185307179586d;
        if (length2 > 0.0d) {
            return length2;
        }
        return -1.0d;
    }

    public S1Interval complement() {
        if (lo() == hi()) {
            return full();
        }
        return new S1Interval(hi(), lo(), true);
    }

    public boolean contains(double p) {
        if (p == -3.141592653589793d) {
            p = 3.141592653589793d;
        }
        return fastContains(p);
    }

    public boolean fastContains(double p) {
        return isInverted() ? (p >= lo() || p <= hi()) && !isEmpty() : p >= lo() && p <= hi();
    }

    public boolean interiorContains(double p) {
        if (p == -3.141592653589793d) {
            p = 3.141592653589793d;
        }
        return isInverted() ? p > lo() || p < hi() : (p > lo() && p < hi()) || isFull();
    }

    public boolean contains(S1Interval y) {
        return isInverted() ? y.isInverted() ? y.lo() >= lo() && y.hi() <= hi() : (y.lo() >= lo() || y.hi() <= hi()) && !isEmpty() : y.isInverted() ? isFull() || y.isEmpty() : y.lo() >= lo() && y.hi() <= hi();
    }

    public boolean interiorContains(S1Interval y) {
        return isInverted() ? !y.isInverted() ? y.lo() > lo() || y.hi() < hi() : (y.lo() > lo() && y.hi() < hi()) || y.isEmpty() : y.isInverted() ? isFull() || y.isEmpty() : (y.lo() > lo() && y.hi() < hi()) || isFull();
    }

    public boolean intersects(S1Interval y) {
        if (isEmpty() || y.isEmpty()) {
            return false;
        }
        return isInverted() ? y.isInverted() || y.lo() <= hi() || y.hi() >= lo() : y.isInverted() ? y.lo() <= hi() || y.hi() >= lo() : y.lo() <= hi() && y.hi() >= lo();
    }

    public boolean interiorIntersects(S1Interval y) {
        if (isEmpty() || y.isEmpty() || lo() == hi()) {
            return false;
        }
        return isInverted() ? y.isInverted() || y.lo() < hi() || y.hi() > lo() : y.isInverted() ? y.lo() < hi() || y.hi() > lo() : (y.lo() < hi() && y.hi() > lo()) || isFull();
    }

    public S1Interval addPoint(double p) {
        if (p == -3.141592653589793d) {
            p = 3.141592653589793d;
        }
        if (fastContains(p)) {
            return new S1Interval(this);
        }
        if (isEmpty()) {
            return fromPoint(p);
        }
        double dlo = positiveDistance(p, lo());
        double dhi = positiveDistance(hi(), p);
        if (dlo < dhi) {
            return new S1Interval(p, hi());
        }
        return new S1Interval(lo(), p);
    }

    public S1Interval expanded(double radius) {
        if (isEmpty()) {
            return this;
        }
        if (getLength() + (2.0d * radius) >= 6.283185307179585d) {
            return full();
        }
        double lo = Math.IEEEremainder(lo() - radius, 6.283185307179586d);
        double hi = Math.IEEEremainder(hi() + radius, 6.283185307179586d);
        if (lo == -3.141592653589793d) {
            lo = 3.141592653589793d;
        }
        return new S1Interval(lo, hi);
    }

    public S1Interval union(S1Interval y) {
        if (y.isEmpty()) {
            return this;
        }
        if (fastContains(y.lo())) {
            if (fastContains(y.hi())) {
                if (contains(y)) {
                    return this;
                }
                return full();
            }
            return new S1Interval(lo(), y.hi(), true);
        }
        if (fastContains(y.hi())) {
            return new S1Interval(y.lo(), hi(), true);
        }
        if (isEmpty() || y.fastContains(lo())) {
            return y;
        }
        double dlo = positiveDistance(y.hi(), lo());
        double dhi = positiveDistance(hi(), y.lo());
        if (dlo < dhi) {
            return new S1Interval(y.lo(), hi(), true);
        }
        return new S1Interval(lo(), y.hi(), true);
    }

    public S1Interval intersection(S1Interval y) {
        if (y.isEmpty()) {
            return empty();
        }
        if (fastContains(y.lo())) {
            if (!fastContains(y.hi())) {
                return new S1Interval(y.lo(), hi(), true);
            }
            if (y.getLength() < getLength()) {
                return y;
            }
            return this;
        }
        if (fastContains(y.hi())) {
            return new S1Interval(lo(), y.hi(), true);
        }
        if (y.fastContains(lo())) {
            return this;
        }
        return empty();
    }

    public boolean approxEquals(S1Interval y, double maxError) {
        return isEmpty() ? y.getLength() <= maxError : y.isEmpty() ? getLength() <= maxError : Math.abs(Math.IEEEremainder(y.lo() - lo(), 6.283185307179586d)) + Math.abs(Math.IEEEremainder(y.hi() - hi(), 6.283185307179586d)) <= maxError;
    }

    public boolean approxEquals(S1Interval y) {
        return approxEquals(y, 1.0E-9d);
    }

    public boolean equals(Object that) {
        if (!(that instanceof S1Interval)) {
            return false;
        }
        S1Interval thatInterval = (S1Interval) that;
        return lo() == thatInterval.lo() && hi() == thatInterval.hi();
    }

    public int hashCode() {
        long value = (37 * ((17 * 37) + Double.doubleToLongBits(lo()))) + Double.doubleToLongBits(hi());
        return (int) ((value >>> 32) ^ value);
    }

    public String toString() {
        return "[" + lo() + ", " + hi() + "]";
    }

    public static double positiveDistance(double a, double b) {
        double d = b - a;
        if (d >= 0.0d) {
            return d;
        }
        return (b + 3.141592653589793d) - (a - 3.141592653589793d);
    }
}
