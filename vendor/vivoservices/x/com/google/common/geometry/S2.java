package vendor.vivoservices.x.com.google.common.geometry;

import vendor.vivoservices.x.com.google.common.base.Preconditions;

/* loaded from: classes2.dex */
public final class S2 {
    private static final long EXPONENT_MASK = 9218868437227405312L;
    private static final int EXPONENT_SHIFT = 52;
    public static final int INVERT_MASK = 2;
    public static final double M_1_PI = 0.3183098861837907d;
    public static final double M_E = 2.718281828459045d;
    public static final double M_PI = 3.141592653589793d;
    public static final double M_PI_2 = 1.5707963267948966d;
    public static final double M_PI_4 = 0.7853981633974483d;
    public static final int SWAP_MASK = 1;
    public static final double M_SQRT2 = Math.sqrt(2.0d);
    private static final int[] POS_TO_ORIENTATION = {1, 0, 0, 3};
    private static final int[][] POS_TO_IJ = {new int[]{0, 1, 3, 2}, new int[]{0, 2, 3, 1}, new int[]{3, 2, 0, 1}, new int[]{3, 1, 0, 2}};
    private static final int[][] IJ_TO_POS = {new int[]{0, 1, 3, 2}, new int[]{0, 3, 1, 2}, new int[]{2, 3, 1, 0}, new int[]{2, 1, 3, 0}};

    static int exp(double v) {
        if (v == 0.0d) {
            return 0;
        }
        long bits = Double.doubleToLongBits(v);
        return ((int) ((EXPONENT_MASK & bits) >> 52)) - 1022;
    }

    public static int posToOrientation(int position) {
        Preconditions.checkArgument(position >= 0 && position < 4);
        return POS_TO_ORIENTATION[position];
    }

    public static int posToIJ(int orientation, int position) {
        Preconditions.checkArgument(orientation >= 0 && orientation < 4);
        Preconditions.checkArgument(position >= 0 && position < 4);
        return POS_TO_IJ[orientation][position];
    }

    public static final int ijToPos(int orientation, int ijIndex) {
        Preconditions.checkArgument(orientation >= 0 && orientation < 4);
        Preconditions.checkArgument(ijIndex >= 0 && ijIndex < 4);
        return IJ_TO_POS[orientation][ijIndex];
    }

    public static class Metric {
        private final double deriv;
        private final int dim;

        public Metric(int dim, double deriv) {
            this.deriv = deriv;
            this.dim = dim;
        }

        public double deriv() {
            return this.deriv;
        }

        public double getValue(int level) {
            return StrictMath.scalb(this.deriv, this.dim * (1 - level));
        }

        public int getClosestLevel(double value) {
            return getMinLevel(S2.M_SQRT2 * value);
        }

        public int getMinLevel(double value) {
            if (value <= 0.0d) {
                return 30;
            }
            int exponent = S2.exp(value / ((1 << this.dim) * this.deriv));
            int level = Math.max(0, Math.min(30, -((exponent - 1) >> (this.dim - 1))));
            return level;
        }

        public int getMaxLevel(double value) {
            if (value <= 0.0d) {
                return 30;
            }
            int exponent = S2.exp(((1 << this.dim) * this.deriv) / value);
            int level = Math.max(0, Math.min(30, (exponent - 1) >> (this.dim - 1)));
            return level;
        }
    }

    public static S2Point origin() {
        return new S2Point(0.0d, 1.0d, 0.0d);
    }

    public static boolean isUnitLength(S2Point p) {
        return Math.abs(p.norm2() - 1.0d) <= 1.0E-15d;
    }

    public static boolean simpleCrossing(S2Point a, S2Point b, S2Point c, S2Point d) {
        S2Point ab = S2Point.crossProd(a, b);
        S2Point cd = S2Point.crossProd(c, d);
        double acb = -ab.dotProd(c);
        double cbd = -cd.dotProd(b);
        double bda = ab.dotProd(d);
        double dac = cd.dotProd(a);
        return acb * cbd > 0.0d && cbd * bda > 0.0d && bda * dac > 0.0d;
    }

    public static S2Point robustCrossProd(S2Point a, S2Point b) {
        S2Point x = S2Point.crossProd(S2Point.add(b, a), S2Point.sub(b, a));
        if (!x.equals(new S2Point(0.0d, 0.0d, 0.0d))) {
            return x;
        }
        return ortho(a);
    }

    public static S2Point ortho(S2Point a) {
        return a.ortho();
    }

    static double area(S2Point a, S2Point b, S2Point c) {
        double sa = b.angle(c);
        double sb = c.angle(a);
        double sc = a.angle(b);
        double s = (sa + sb + sc) * 0.5d;
        if (s >= 3.0E-4d) {
            double s2 = s * s;
            double dmin = s - Math.max(sa, Math.max(sb, sc));
            if (dmin < 0.01d * s * s2 * s2) {
                double area = girardArea(a, b, c);
                if (dmin < 0.1d * area * s) {
                    return area;
                }
            }
        }
        return Math.atan(Math.sqrt(Math.max(0.0d, Math.tan(s * 0.5d) * Math.tan((s - sa) * 0.5d) * Math.tan((s - sb) * 0.5d) * Math.tan((s - sc) * 0.5d)))) * 4.0d;
    }

    public static double girardArea(S2Point a, S2Point b, S2Point c) {
        S2Point ab = S2Point.crossProd(a, b);
        S2Point bc = S2Point.crossProd(b, c);
        S2Point ac = S2Point.crossProd(a, c);
        return Math.max(0.0d, (ab.angle(ac) - ab.angle(bc)) + bc.angle(ac));
    }

    public static double signedArea(S2Point a, S2Point b, S2Point c) {
        return area(a, b, c) * robustCCW(a, b, c);
    }

    public static S2Point planarCentroid(S2Point a, S2Point b, S2Point c) {
        return new S2Point(((a.x + b.x) + c.x) / 3.0d, ((a.y + b.y) + c.y) / 3.0d, ((a.z + b.z) + c.z) / 3.0d);
    }

    public static S2Point trueCentroid(S2Point a, S2Point b, S2Point c) {
        double sina = S2Point.crossProd(b, c).norm();
        double sinb = S2Point.crossProd(c, a).norm();
        double sinc = S2Point.crossProd(a, b).norm();
        double ra = sina == 0.0d ? 1.0d : Math.asin(sina) / sina;
        double rb = sinb == 0.0d ? 1.0d : Math.asin(sinb) / sinb;
        double rc = sinc != 0.0d ? Math.asin(sinc) / sinc : 1.0d;
        S2Point x = new S2Point(a.x, b.x, c.x);
        S2Point y = new S2Point(a.y, b.y, c.y);
        S2Point z = new S2Point(a.z, b.z, c.z);
        S2Point r = new S2Point(ra, rb, rc);
        return new S2Point(S2Point.crossProd(y, z).dotProd(r) * 0.5d, S2Point.crossProd(z, x).dotProd(r) * 0.5d, S2Point.crossProd(x, y).dotProd(r) * 0.5d);
    }

    public static boolean simpleCCW(S2Point a, S2Point b, S2Point c) {
        return S2Point.crossProd(c, a).dotProd(b) > 0.0d;
    }

    public static int robustCCW(S2Point a, S2Point b, S2Point c) {
        return robustCCW(a, b, c, S2Point.crossProd(a, b));
    }

    public static int robustCCW(S2Point a, S2Point b, S2Point c, S2Point aCrossB) {
        double det = aCrossB.dotProd(c);
        if (det > 1.6E-15d) {
            return 1;
        }
        if (det < -1.6E-15d) {
            return -1;
        }
        return expensiveCCW(a, b, c);
    }

    private static int expensiveCCW(S2Point a, S2Point b, S2Point c) {
        double sign;
        if (a.equals(b) || b.equals(c) || c.equals(a)) {
            return 0;
        }
        double sab = a.dotProd(b) > 0.0d ? -1.0d : 1.0d;
        double sbc = b.dotProd(c) > 0.0d ? -1.0d : 1.0d;
        double sca = c.dotProd(a) <= 0.0d ? 1.0d : -1.0d;
        S2Point vab = S2Point.add(a, S2Point.mul(b, sab));
        S2Point vbc = S2Point.add(b, S2Point.mul(c, sbc));
        S2Point vca = S2Point.add(c, S2Point.mul(a, sca));
        double dab = vab.norm2();
        double dbc = vbc.norm2();
        double dca = vca.norm2();
        if (dca < dbc || (dca == dbc && a.lessThan(b))) {
            if (dab < dbc || (dab == dbc && a.lessThan(c))) {
                sign = S2Point.crossProd(vab, vca).dotProd(a) * sab;
            } else {
                sign = S2Point.crossProd(vca, vbc).dotProd(c) * sca;
            }
        } else if (dab < dca || (dab == dca && b.lessThan(c))) {
            sign = S2Point.crossProd(vbc, vab).dotProd(b) * sbc;
        } else {
            sign = S2Point.crossProd(vca, vbc).dotProd(c) * sca;
        }
        if (sign > 0.0d) {
            return 1;
        }
        if (sign < 0.0d) {
            return -1;
        }
        int ccw = planarOrderedCCW(new R2Vector(a.y, a.z), new R2Vector(b.y, b.z), new R2Vector(c.y, c.z));
        if (ccw == 0) {
            int ccw2 = planarOrderedCCW(new R2Vector(a.z, a.x), new R2Vector(b.z, b.x), new R2Vector(c.z, c.x));
            if (ccw2 == 0) {
                return planarOrderedCCW(new R2Vector(a.x, a.y), new R2Vector(b.x, b.y), new R2Vector(c.x, c.y));
            }
            return ccw2;
        }
        return ccw;
    }

    public static int planarCCW(R2Vector a, R2Vector b) {
        double sign;
        double sab = a.dotProd(b) > 0.0d ? -1.0d : 1.0d;
        R2Vector vab = R2Vector.add(a, R2Vector.mul(b, sab));
        double da = a.norm2();
        double db = b.norm2();
        if (da < db || (da == db && a.lessThan(b))) {
            double sign2 = a.crossProd(vab);
            sign = sign2 * sab;
        } else {
            sign = vab.crossProd(b);
        }
        if (sign > 0.0d) {
            return 1;
        }
        if (sign < 0.0d) {
            return -1;
        }
        return 0;
    }

    public static int planarOrderedCCW(R2Vector a, R2Vector b, R2Vector c) {
        int sum = 0 + planarCCW(a, b) + planarCCW(b, c) + planarCCW(c, a);
        if (sum > 0) {
            return 1;
        }
        if (sum < 0) {
            return -1;
        }
        return 0;
    }

    public static boolean orderedCCW(S2Point a, S2Point b, S2Point c, S2Point o) {
        int sum = 0;
        if (robustCCW(b, o, a) >= 0) {
            sum = 0 + 1;
        }
        if (robustCCW(c, o, b) >= 0) {
            sum++;
        }
        if (robustCCW(a, o, c) > 0) {
            sum++;
        }
        return sum >= 2;
    }

    public static double angle(S2Point a, S2Point b, S2Point c) {
        return S2Point.crossProd(a, b).angle(S2Point.crossProd(c, b));
    }

    public static double turnAngle(S2Point a, S2Point b, S2Point c) {
        double outAngle = S2Point.crossProd(b, a).angle(S2Point.crossProd(c, b));
        return robustCCW(a, b, c) > 0 ? outAngle : -outAngle;
    }

    public static boolean approxEquals(S2Point a, S2Point b, double maxError) {
        return a.angle(b) <= maxError;
    }

    public static boolean approxEquals(S2Point a, S2Point b) {
        return approxEquals(a, b, 1.0E-15d);
    }

    public static boolean approxEquals(double a, double b, double maxError) {
        return Math.abs(a - b) <= maxError;
    }

    public static boolean approxEquals(double a, double b) {
        return approxEquals(a, b, 1.0E-15d);
    }

    private S2() {
    }
}
