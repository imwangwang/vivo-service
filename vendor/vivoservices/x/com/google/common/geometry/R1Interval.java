package vendor.vivoservices.x.com.google.common.geometry;

/* loaded from: classes2.dex */
public final class R1Interval {
    private final double hi;
    private final double lo;

    public R1Interval(double lo, double hi) {
        this.lo = lo;
        this.hi = hi;
    }

    public static R1Interval empty() {
        return new R1Interval(1.0d, 0.0d);
    }

    public static R1Interval fromPoint(double p) {
        return new R1Interval(p, p);
    }

    public static R1Interval fromPointPair(double p1, double p2) {
        if (p1 <= p2) {
            return new R1Interval(p1, p2);
        }
        return new R1Interval(p2, p1);
    }

    public double lo() {
        return this.lo;
    }

    public double hi() {
        return this.hi;
    }

    public boolean isEmpty() {
        return lo() > hi();
    }

    public double getCenter() {
        return (lo() + hi()) * 0.5d;
    }

    public double getLength() {
        return hi() - lo();
    }

    public boolean contains(double p) {
        return p >= lo() && p <= hi();
    }

    public boolean interiorContains(double p) {
        return p > lo() && p < hi();
    }

    public boolean contains(R1Interval y) {
        if (y.isEmpty()) {
            return true;
        }
        return y.lo() >= lo() && y.hi() <= hi();
    }

    public boolean interiorContains(R1Interval y) {
        if (y.isEmpty()) {
            return true;
        }
        return y.lo() > lo() && y.hi() < hi();
    }

    public boolean intersects(R1Interval y) {
        return lo() <= y.lo() ? y.lo() <= hi() && y.lo() <= y.hi() : lo() <= y.hi() && lo() <= hi();
    }

    public boolean interiorIntersects(R1Interval y) {
        return y.lo() < hi() && lo() < y.hi() && lo() < hi() && y.lo() <= y.hi();
    }

    public R1Interval addPoint(double p) {
        if (isEmpty()) {
            return fromPoint(p);
        }
        if (p < lo()) {
            return new R1Interval(p, hi());
        }
        if (p > hi()) {
            return new R1Interval(lo(), p);
        }
        return new R1Interval(lo(), hi());
    }

    public R1Interval expanded(double radius) {
        if (isEmpty()) {
            return this;
        }
        return new R1Interval(lo() - radius, hi() + radius);
    }

    public R1Interval union(R1Interval y) {
        if (isEmpty()) {
            return y;
        }
        if (y.isEmpty()) {
            return this;
        }
        return new R1Interval(Math.min(lo(), y.lo()), Math.max(hi(), y.hi()));
    }

    public R1Interval intersection(R1Interval y) {
        return new R1Interval(Math.max(lo(), y.lo()), Math.min(hi(), y.hi()));
    }

    public boolean equals(Object that) {
        if (!(that instanceof R1Interval)) {
            return false;
        }
        R1Interval y = (R1Interval) that;
        return (lo() == y.lo() && hi() == y.hi()) || (isEmpty() && y.isEmpty());
    }

    public int hashCode() {
        if (isEmpty()) {
            return 17;
        }
        long value = (37 * ((17 * 37) + Double.doubleToLongBits(this.lo))) + Double.doubleToLongBits(this.hi);
        return (int) ((value >>> 32) ^ value);
    }

    public boolean approxEquals(R1Interval y) {
        return approxEquals(y, 1.0E-15d);
    }

    public boolean approxEquals(R1Interval y, double maxError) {
        return isEmpty() ? y.getLength() <= maxError : y.isEmpty() ? getLength() <= maxError : Math.abs(y.lo() - lo()) + Math.abs(y.hi() - hi()) <= maxError;
    }

    public String toString() {
        return "[" + lo() + ", " + hi() + "]";
    }
}
