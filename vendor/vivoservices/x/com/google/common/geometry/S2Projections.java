package vendor.vivoservices.x.com.google.common.geometry;

import vendor.vivoservices.x.com.google.common.geometry.S2;

/* loaded from: classes2.dex */
public final class S2Projections {
    public static final S2.Metric AVG_ANGLE_SPAN;
    public static final S2.Metric AVG_AREA;
    public static final S2.Metric AVG_DIAG;
    public static final S2.Metric AVG_EDGE;
    public static final S2.Metric AVG_WIDTH;
    public static final S2.Metric MAX_ANGLE_SPAN;
    public static final S2.Metric MAX_AREA;
    public static final S2.Metric MAX_DIAG;
    public static final double MAX_DIAG_ASPECT;
    public static final S2.Metric MAX_EDGE;
    public static final double MAX_EDGE_ASPECT;
    public static final S2.Metric MAX_WIDTH;
    public static final S2.Metric MIN_ANGLE_SPAN;
    public static final S2.Metric MIN_AREA;
    public static final S2.Metric MIN_DIAG;
    public static final S2.Metric MIN_EDGE;
    public static final S2.Metric MIN_WIDTH;
    private static final Projections S2_PROJECTION = Projections.S2_QUADRATIC_PROJECTION;

    public enum Projections {
        S2_LINEAR_PROJECTION,
        S2_TAN_PROJECTION,
        S2_QUADRATIC_PROJECTION
    }

    static {
        double dSqrt;
        double d;
        double d2;
        double d3;
        double dSqrt2;
        double d4;
        double d5;
        double d6;
        double d7;
        double dSqrt3;
        double d8;
        double d9 = 0.0d;
        if (S2_PROJECTION == Projections.S2_LINEAR_PROJECTION) {
            dSqrt = 1.0d / (Math.sqrt(3.0d) * 3.0d);
        } else if (S2_PROJECTION == Projections.S2_TAN_PROJECTION) {
            dSqrt = 9.869604401089358d / (S2.M_SQRT2 * 16.0d);
        } else if (S2_PROJECTION == Projections.S2_QUADRATIC_PROJECTION) {
            dSqrt = (S2.M_SQRT2 * 2.0d) / 9.0d;
        } else {
            dSqrt = 0.0d;
        }
        MIN_AREA = new S2.Metric(2, dSqrt);
        if (S2_PROJECTION == Projections.S2_LINEAR_PROJECTION) {
            d = 1.0d;
        } else if (S2_PROJECTION == Projections.S2_TAN_PROJECTION) {
            d = 0.6168502750680849d;
        } else if (S2_PROJECTION == Projections.S2_QUADRATIC_PROJECTION) {
            d = 0.6589498142407904d;
        } else {
            d = 0.0d;
        }
        MAX_AREA = new S2.Metric(2, d);
        AVG_AREA = new S2.Metric(2, 0.5235987755982988d);
        if (S2_PROJECTION == Projections.S2_LINEAR_PROJECTION) {
            d2 = 0.5d;
        } else if (S2_PROJECTION == Projections.S2_TAN_PROJECTION) {
            d2 = 0.7853981633974483d;
        } else {
            d2 = S2_PROJECTION == Projections.S2_QUADRATIC_PROJECTION ? 0.6666666666666666d : 0.0d;
        }
        MIN_ANGLE_SPAN = new S2.Metric(1, d2);
        if (S2_PROJECTION == Projections.S2_LINEAR_PROJECTION) {
            d3 = 1.0d;
        } else if (S2_PROJECTION == Projections.S2_TAN_PROJECTION) {
            d3 = 0.7853981633974483d;
        } else if (S2_PROJECTION == Projections.S2_QUADRATIC_PROJECTION) {
            d3 = 0.8524485895996092d;
        } else {
            d3 = 0.0d;
        }
        MAX_ANGLE_SPAN = new S2.Metric(1, d3);
        AVG_ANGLE_SPAN = new S2.Metric(1, 0.7853981633974483d);
        if (S2_PROJECTION == Projections.S2_LINEAR_PROJECTION) {
            dSqrt2 = 1.0d / Math.sqrt(6.0d);
        } else if (S2_PROJECTION == Projections.S2_TAN_PROJECTION) {
            dSqrt2 = 3.141592653589793d / (S2.M_SQRT2 * 4.0d);
        } else {
            dSqrt2 = S2_PROJECTION == Projections.S2_QUADRATIC_PROJECTION ? S2.M_SQRT2 / 3.0d : 0.0d;
        }
        MIN_WIDTH = new S2.Metric(1, dSqrt2);
        MAX_WIDTH = new S2.Metric(1, MAX_ANGLE_SPAN.deriv());
        if (S2_PROJECTION == Projections.S2_LINEAR_PROJECTION) {
            d4 = 0.7057296729222284d;
        } else if (S2_PROJECTION == Projections.S2_TAN_PROJECTION) {
            d4 = 0.7186593194625804d;
        } else if (S2_PROJECTION == Projections.S2_QUADRATIC_PROJECTION) {
            d4 = 0.7172618364430496d;
        } else {
            d4 = 0.0d;
        }
        AVG_WIDTH = new S2.Metric(1, d4);
        if (S2_PROJECTION == Projections.S2_LINEAR_PROJECTION) {
            d5 = S2.M_SQRT2 / 3.0d;
        } else if (S2_PROJECTION == Projections.S2_TAN_PROJECTION) {
            d5 = 3.141592653589793d / (S2.M_SQRT2 * 4.0d);
        } else {
            d5 = S2_PROJECTION == Projections.S2_QUADRATIC_PROJECTION ? S2.M_SQRT2 / 3.0d : 0.0d;
        }
        MIN_EDGE = new S2.Metric(1, d5);
        MAX_EDGE = new S2.Metric(1, MAX_ANGLE_SPAN.deriv());
        if (S2_PROJECTION == Projections.S2_LINEAR_PROJECTION) {
            d6 = 0.7200170964778018d;
        } else if (S2_PROJECTION == Projections.S2_TAN_PROJECTION) {
            d6 = 0.7308335162733697d;
        } else if (S2_PROJECTION == Projections.S2_QUADRATIC_PROJECTION) {
            d6 = 0.7296068731930531d;
        } else {
            d6 = 0.0d;
        }
        AVG_EDGE = new S2.Metric(1, d6);
        if (S2_PROJECTION == Projections.S2_LINEAR_PROJECTION) {
            d7 = S2.M_SQRT2 / 3.0d;
        } else if (S2_PROJECTION == Projections.S2_TAN_PROJECTION) {
            d7 = 3.141592653589793d / (S2.M_SQRT2 * 3.0d);
        } else if (S2_PROJECTION == Projections.S2_QUADRATIC_PROJECTION) {
            d7 = (S2.M_SQRT2 * 4.0d) / 9.0d;
        } else {
            d7 = 0.0d;
        }
        MIN_DIAG = new S2.Metric(1, d7);
        if (S2_PROJECTION == Projections.S2_LINEAR_PROJECTION) {
            dSqrt3 = S2.M_SQRT2;
        } else if (S2_PROJECTION == Projections.S2_TAN_PROJECTION) {
            dSqrt3 = 3.141592653589793d / Math.sqrt(6.0d);
        } else if (S2_PROJECTION == Projections.S2_QUADRATIC_PROJECTION) {
            dSqrt3 = 1.2193272972170106d;
        } else {
            dSqrt3 = 0.0d;
        }
        MAX_DIAG = new S2.Metric(1, dSqrt3);
        if (S2_PROJECTION == Projections.S2_LINEAR_PROJECTION) {
            d8 = 1.0159089332094062d;
        } else if (S2_PROJECTION == Projections.S2_TAN_PROJECTION) {
            d8 = 1.0318115985978178d;
        } else if (S2_PROJECTION == Projections.S2_QUADRATIC_PROJECTION) {
            d8 = 1.0302113694992359d;
        } else {
            d8 = 0.0d;
        }
        AVG_DIAG = new S2.Metric(1, d8);
        if (S2_PROJECTION == Projections.S2_LINEAR_PROJECTION || S2_PROJECTION == Projections.S2_TAN_PROJECTION) {
            d9 = S2.M_SQRT2;
        } else if (S2_PROJECTION == Projections.S2_QUADRATIC_PROJECTION) {
            d9 = 1.442615274452683d;
        }
        MAX_EDGE_ASPECT = d9;
        MAX_DIAG_ASPECT = Math.sqrt(3.0d);
    }

    public static double stToUV(double s) {
        switch (S2_PROJECTION) {
            case S2_LINEAR_PROJECTION:
                return s;
            case S2_TAN_PROJECTION:
                double s2 = Math.tan(0.7853981633974483d * s);
                return (1.1102230246251565E-16d * s2) + s2;
            case S2_QUADRATIC_PROJECTION:
                if (s >= 0.0d) {
                    return (((s + 1.0d) * (s + 1.0d)) - 1.0d) * 0.3333333333333333d;
                }
                return (1.0d - ((1.0d - s) * (1.0d - s))) * 0.3333333333333333d;
            default:
                throw new IllegalStateException("Invalid value for S2_PROJECTION");
        }
    }

    public static double uvToST(double u) {
        switch (S2_PROJECTION) {
            case S2_LINEAR_PROJECTION:
                return u;
            case S2_TAN_PROJECTION:
                return Math.atan(u) * 1.2732395447351628d;
            case S2_QUADRATIC_PROJECTION:
                if (u >= 0.0d) {
                    return Math.sqrt((3.0d * u) + 1.0d) - 1.0d;
                }
                return 1.0d - Math.sqrt(1.0d - (3.0d * u));
            default:
                throw new IllegalStateException("Invalid value for S2_PROJECTION");
        }
    }

    public static S2Point faceUvToXyz(int face, double u, double v) {
        switch (face) {
            case 0:
                return new S2Point(1.0d, u, v);
            case 1:
                return new S2Point(-u, 1.0d, v);
            case 2:
                return new S2Point(-u, -v, 1.0d);
            case 3:
                return new S2Point(-1.0d, -v, -u);
            case 4:
                return new S2Point(v, -1.0d, -u);
            default:
                return new S2Point(v, u, -1.0d);
        }
    }

    public static R2Vector validFaceXyzToUv(int face, S2Point p) {
        double pu;
        double pv;
        switch (face) {
            case 0:
                double pu2 = p.y;
                pu = pu2 / p.x;
                pv = p.z / p.x;
                break;
            case 1:
                double pu3 = p.x;
                pu = (-pu3) / p.y;
                pv = p.z / p.y;
                break;
            case 2:
                double pu4 = p.x;
                pu = (-pu4) / p.z;
                pv = (-p.y) / p.z;
                break;
            case 3:
                double pu5 = p.z;
                pu = pu5 / p.x;
                pv = p.y / p.x;
                break;
            case 4:
                double pu6 = p.z;
                pu = pu6 / p.y;
                pv = (-p.x) / p.y;
                break;
            default:
                pu = (-p.y) / p.z;
                pv = (-p.x) / p.z;
                break;
        }
        return new R2Vector(pu, pv);
    }

    public static int xyzToFace(S2Point p) {
        int face = p.largestAbsComponent();
        if (p.get(face) < 0.0d) {
            return face + 3;
        }
        return face;
    }

    public static R2Vector faceXyzToUv(int face, S2Point p) {
        if (face < 3) {
            if (p.get(face) <= 0.0d) {
                return null;
            }
        } else if (p.get(face - 3) >= 0.0d) {
            return null;
        }
        return validFaceXyzToUv(face, p);
    }

    public static S2Point getUNorm(int face, double u) {
        switch (face) {
            case 0:
                return new S2Point(u, -1.0d, 0.0d);
            case 1:
                return new S2Point(1.0d, u, 0.0d);
            case 2:
                return new S2Point(1.0d, 0.0d, u);
            case 3:
                return new S2Point(-u, 0.0d, 1.0d);
            case 4:
                return new S2Point(0.0d, -u, 1.0d);
            default:
                return new S2Point(0.0d, -1.0d, -u);
        }
    }

    public static S2Point getVNorm(int face, double v) {
        switch (face) {
            case 0:
                return new S2Point(-v, 0.0d, 1.0d);
            case 1:
                return new S2Point(0.0d, -v, 1.0d);
            case 2:
                return new S2Point(0.0d, -1.0d, -v);
            case 3:
                return new S2Point(v, -1.0d, 0.0d);
            case 4:
                return new S2Point(1.0d, v, 0.0d);
            default:
                return new S2Point(1.0d, 0.0d, v);
        }
    }

    public static S2Point getNorm(int face) {
        return faceUvToXyz(face, 0.0d, 0.0d);
    }

    public static S2Point getUAxis(int face) {
        switch (face) {
            case 0:
                return new S2Point(0.0d, 1.0d, 0.0d);
            case 1:
                return new S2Point(-1.0d, 0.0d, 0.0d);
            case 2:
                return new S2Point(-1.0d, 0.0d, 0.0d);
            case 3:
                return new S2Point(0.0d, 0.0d, -1.0d);
            case 4:
                return new S2Point(0.0d, 0.0d, -1.0d);
            default:
                return new S2Point(0.0d, 1.0d, 0.0d);
        }
    }

    public static S2Point getVAxis(int face) {
        switch (face) {
        }
        return new S2Point(1.0d, 0.0d, 0.0d);
    }

    private S2Projections() {
    }
}
