package vendor.vivoservices.x.com.google.common.geometry;

import vendor.vivoservices.x.com.google.common.base.Preconditions;

/* loaded from: classes2.dex */
public class S2EdgeUtil {
    public static final S1Angle DEFAULT_INTERSECTION_TOLERANCE = S1Angle.radians(1.5E-15d);

    public interface WedgeRelation {
        int test(S2Point s2Point, S2Point s2Point2, S2Point s2Point3, S2Point s2Point4, S2Point s2Point5);
    }

    public static class EdgeCrosser {
        private final S2Point a;
        private final S2Point aCrossB;
        private int acb;
        private final S2Point b;
        private S2Point c;

        public EdgeCrosser(S2Point a, S2Point b, S2Point c) {
            this.a = a;
            this.b = b;
            this.aCrossB = S2Point.crossProd(a, b);
            restartAt(c);
        }

        public void restartAt(S2Point c) {
            this.c = c;
            this.acb = -S2.robustCCW(this.a, this.b, c, this.aCrossB);
        }

        public int robustCrossing(S2Point d) {
            int result;
            int bda = S2.robustCCW(this.a, this.b, d, this.aCrossB);
            if (bda == (-this.acb) && bda != 0) {
                result = -1;
            } else {
                int result2 = this.acb;
                if ((result2 & bda) == 0) {
                    result = 0;
                } else {
                    result = robustCrossingInternal(d);
                }
            }
            this.c = d;
            this.acb = -bda;
            return result;
        }

        public boolean edgeOrVertexCrossing(S2Point d) {
            S2Point c2 = new S2Point(this.c.get(0), this.c.get(1), this.c.get(2));
            int crossing = robustCrossing(d);
            if (crossing < 0) {
                return false;
            }
            if (crossing > 0) {
                return true;
            }
            return S2EdgeUtil.vertexCrossing(this.a, this.b, c2, d);
        }

        private int robustCrossingInternal(S2Point d) {
            S2Point cCrossD = S2Point.crossProd(this.c, d);
            int cbd = -S2.robustCCW(this.c, d, this.b, cCrossD);
            if (cbd != this.acb) {
                return -1;
            }
            int dac = S2.robustCCW(this.c, d, this.a, cCrossD);
            return dac == this.acb ? 1 : -1;
        }
    }

    public static class RectBounder {
        private S2Point a;
        private S2LatLng aLatLng;
        private S2LatLngRect bound = S2LatLngRect.empty();

        public void addPoint(S2Point b) {
            R1Interval lat;
            S2LatLng bLatLng = new S2LatLng(b);
            if (this.bound.isEmpty()) {
                this.bound = this.bound.addPoint(bLatLng);
            } else {
                this.bound = this.bound.union(S2LatLngRect.fromPointPair(this.aLatLng, bLatLng));
                S2Point aCrossB = S2.robustCrossProd(this.a, b);
                S2Point dir = S2Point.crossProd(aCrossB, new S2Point(0.0d, 0.0d, 1.0d));
                double da = dir.dotProd(this.a);
                double db = dir.dotProd(b);
                if (da * db < 0.0d) {
                    double absLat = Math.acos(Math.abs(aCrossB.get(2) / aCrossB.norm()));
                    R1Interval lat2 = this.bound.lat();
                    if (da >= 0.0d) {
                        lat = new R1Interval(Math.min(-absLat, this.bound.lat().lo()), lat2.hi());
                    } else {
                        lat = new R1Interval(lat2.lo(), Math.max(absLat, this.bound.lat().hi()));
                    }
                    this.bound = new S2LatLngRect(lat, this.bound.lng());
                }
            }
            this.a = b;
            this.aLatLng = bLatLng;
        }

        public S2LatLngRect getBound() {
            return this.bound;
        }
    }

    public static class XYZPruner {
        private boolean boundSet = false;
        private S2Point lastVertex;
        private double maxDeformation;
        private double xmax;
        private double xmin;
        private double ymax;
        private double ymin;
        private double zmax;
        private double zmin;

        public void addEdgeToBounds(S2Point from, S2Point to) {
            if (!this.boundSet) {
                this.boundSet = true;
                double d = from.x;
                this.xmax = d;
                this.xmin = d;
                double d2 = from.y;
                this.ymax = d2;
                this.ymin = d2;
                double d3 = from.z;
                this.zmax = d3;
                this.zmin = d3;
            }
            this.xmin = Math.min(this.xmin, Math.min(to.x, from.x));
            this.ymin = Math.min(this.ymin, Math.min(to.y, from.y));
            this.zmin = Math.min(this.zmin, Math.min(to.z, from.z));
            this.xmax = Math.max(this.xmax, Math.max(to.x, from.x));
            this.ymax = Math.max(this.ymax, Math.max(to.y, from.y));
            this.zmax = Math.max(this.zmax, Math.max(to.z, from.z));
            double approxArcLen = Math.abs(from.x - to.x) + Math.abs(from.y - to.y) + Math.abs(from.z - to.z);
            if (approxArcLen < 0.025d) {
                this.maxDeformation = Math.max(this.maxDeformation, 0.0025d * approxArcLen);
            } else if (approxArcLen < 1.0d) {
                this.maxDeformation = Math.max(this.maxDeformation, 0.11d * approxArcLen);
            } else {
                this.maxDeformation = 0.5d * approxArcLen;
            }
        }

        public void setFirstIntersectPoint(S2Point v0) {
            this.xmin -= this.maxDeformation;
            this.ymin -= this.maxDeformation;
            this.zmin -= this.maxDeformation;
            this.xmax += this.maxDeformation;
            this.ymax += this.maxDeformation;
            this.zmax += this.maxDeformation;
            this.lastVertex = v0;
        }

        public boolean intersects(S2Point v1) {
            boolean result = true;
            if ((v1.x < this.xmin && this.lastVertex.x < this.xmin) || (v1.x > this.xmax && this.lastVertex.x > this.xmax)) {
                result = false;
            } else if ((v1.y < this.ymin && this.lastVertex.y < this.ymin) || (v1.y > this.ymax && this.lastVertex.y > this.ymax)) {
                result = false;
            } else if ((v1.z < this.zmin && this.lastVertex.z < this.zmin) || (v1.z > this.zmax && this.lastVertex.z > this.zmax)) {
                result = false;
            }
            this.lastVertex = v1;
            return result;
        }
    }

    public static class LongitudePruner {
        private S1Interval interval;
        private double lng0;

        public LongitudePruner(S1Interval interval, S2Point v0) {
            this.interval = interval;
            this.lng0 = S2LatLng.longitude(v0).radians();
        }

        public boolean intersects(S2Point v1) {
            double lng1 = S2LatLng.longitude(v1).radians();
            boolean result = this.interval.intersects(S1Interval.fromPointPair(this.lng0, lng1));
            this.lng0 = lng1;
            return result;
        }
    }

    public static class WedgeContains implements WedgeRelation {
        @Override // vendor.vivoservices.x.com.google.common.geometry.S2EdgeUtil.WedgeRelation
        public int test(S2Point a0, S2Point ab1, S2Point a2, S2Point b0, S2Point b2) {
            return (S2.orderedCCW(a2, b2, b0, ab1) && S2.orderedCCW(b0, a0, a2, ab1)) ? 1 : 0;
        }
    }

    public static class WedgeIntersects implements WedgeRelation {
        @Override // vendor.vivoservices.x.com.google.common.geometry.S2EdgeUtil.WedgeRelation
        public int test(S2Point a0, S2Point ab1, S2Point a2, S2Point b0, S2Point b2) {
            return (S2.orderedCCW(a0, b2, b0, ab1) && S2.orderedCCW(b0, a2, a0, ab1)) ? 0 : -1;
        }
    }

    public static class WedgeContainsOrIntersects implements WedgeRelation {
        @Override // vendor.vivoservices.x.com.google.common.geometry.S2EdgeUtil.WedgeRelation
        public int test(S2Point a0, S2Point ab1, S2Point a2, S2Point b0, S2Point b2) {
            return S2.orderedCCW(a0, a2, b2, ab1) ? S2.orderedCCW(b2, b0, a0, ab1) ? 1 : -1 : (S2.orderedCCW(a2, b0, b2, ab1) && !a2.equals(b0)) ? -1 : 0;
        }
    }

    public static class WedgeContainsOrCrosses implements WedgeRelation {
        @Override // vendor.vivoservices.x.com.google.common.geometry.S2EdgeUtil.WedgeRelation
        public int test(S2Point a0, S2Point ab1, S2Point a2, S2Point b0, S2Point b2) {
            if (!S2.orderedCCW(a0, a2, b2, ab1)) {
                return S2.orderedCCW(a0, b0, a2, ab1) ? 0 : -1;
            }
            if (S2.orderedCCW(b2, b0, a0, ab1)) {
                return 1;
            }
            return a2.equals(b2) ? 0 : -1;
        }
    }

    public static boolean simpleCrossing(S2Point a, S2Point b, S2Point c, S2Point d) {
        S2Point ab = S2Point.crossProd(a, b);
        double acb = -ab.dotProd(c);
        double bda = ab.dotProd(d);
        if (acb * bda <= 0.0d) {
            return false;
        }
        S2Point cd = S2Point.crossProd(c, d);
        double cbd = -cd.dotProd(b);
        double dac = cd.dotProd(a);
        return acb * cbd > 0.0d && acb * dac > 0.0d;
    }

    public static int robustCrossing(S2Point a, S2Point b, S2Point c, S2Point d) {
        S2Point aCrossB = S2Point.crossProd(a, b);
        int acb = -S2.robustCCW(a, b, c, aCrossB);
        int bda = S2.robustCCW(a, b, d, aCrossB);
        if ((bda & acb) == 0) {
            return 0;
        }
        if (bda != acb) {
            return -1;
        }
        S2Point cCrossD = S2Point.crossProd(c, d);
        int cbd = -S2.robustCCW(c, d, b, cCrossD);
        if (cbd != acb) {
            return -1;
        }
        int dac = S2.robustCCW(c, d, a, cCrossD);
        return dac == acb ? 1 : -1;
    }

    public static boolean vertexCrossing(S2Point a, S2Point b, S2Point c, S2Point d) {
        if (a.equals(b) || c.equals(d)) {
            return false;
        }
        if (a.equals(d)) {
            return S2.orderedCCW(S2.ortho(a), c, b, a);
        }
        if (b.equals(c)) {
            return S2.orderedCCW(S2.ortho(b), d, a, b);
        }
        if (a.equals(c)) {
            return S2.orderedCCW(S2.ortho(a), d, b, a);
        }
        if (b.equals(d)) {
            return S2.orderedCCW(S2.ortho(b), c, a, b);
        }
        return false;
    }

    public static boolean edgeOrVertexCrossing(S2Point a, S2Point b, S2Point c, S2Point d) {
        int crossing = robustCrossing(a, b, c, d);
        if (crossing < 0) {
            return false;
        }
        if (crossing > 0) {
            return true;
        }
        return vertexCrossing(a, b, c, d);
    }

    static class CloserResult {
        private double dmin2;
        private S2Point vmin;

        public double getDmin2() {
            return this.dmin2;
        }

        public S2Point getVmin() {
            return this.vmin;
        }

        public CloserResult(double dmin2, S2Point vmin) {
            this.dmin2 = dmin2;
            this.vmin = vmin;
        }

        public void replaceIfCloser(S2Point x, S2Point y) {
            double d2 = S2Point.minus(x, y).norm2();
            if (d2 < this.dmin2 || (d2 == this.dmin2 && y.lessThan(this.vmin))) {
                this.dmin2 = d2;
                this.vmin = y;
            }
        }
    }

    public static S2Point getIntersection(S2Point a0, S2Point a1, S2Point b0, S2Point b1) {
        Preconditions.checkArgument(robustCrossing(a0, a1, b0, b1) > 0, "Input edges a0a1 and b0b1 muct have a true robustCrossing.");
        S2Point aNorm = S2Point.normalize(S2.robustCrossProd(a0, a1));
        S2Point bNorm = S2Point.normalize(S2.robustCrossProd(b0, b1));
        S2Point x = S2Point.normalize(S2.robustCrossProd(aNorm, bNorm));
        if (x.dotProd(S2Point.add(S2Point.add(a0, a1), S2Point.add(b0, b1))) < 0.0d) {
            x = S2Point.neg(x);
        }
        if (S2.orderedCCW(a0, x, a1, aNorm) && S2.orderedCCW(b0, x, b1, bNorm)) {
            return x;
        }
        CloserResult r = new CloserResult(10.0d, x);
        if (S2.orderedCCW(b0, a0, b1, bNorm)) {
            r.replaceIfCloser(x, a0);
        }
        if (S2.orderedCCW(b0, a1, b1, bNorm)) {
            r.replaceIfCloser(x, a1);
        }
        if (S2.orderedCCW(a0, b0, a1, aNorm)) {
            r.replaceIfCloser(x, b0);
        }
        if (S2.orderedCCW(a0, b1, a1, aNorm)) {
            r.replaceIfCloser(x, b1);
        }
        return r.getVmin();
    }

    public static double getDistanceFraction(S2Point x, S2Point a0, S2Point a1) {
        Preconditions.checkArgument(!a0.equals(a1));
        double d0 = x.angle(a0);
        double d1 = x.angle(a1);
        return d0 / (d0 + d1);
    }

    public static S1Angle getDistance(S2Point x, S2Point a, S2Point b) {
        return getDistance(x, a, b, S2.robustCrossProd(a, b));
    }

    public static S1Angle getDistance(S2Point x, S2Point a, S2Point b, S2Point aCrossB) {
        Preconditions.checkArgument(S2.isUnitLength(x));
        Preconditions.checkArgument(S2.isUnitLength(a));
        Preconditions.checkArgument(S2.isUnitLength(b));
        if (S2.simpleCCW(aCrossB, a, x) && S2.simpleCCW(x, b, aCrossB)) {
            double sinDist = Math.abs(x.dotProd(aCrossB)) / aCrossB.norm();
            return S1Angle.radians(Math.asin(Math.min(1.0d, sinDist)));
        }
        double linearDist2 = Math.min(S2Point.minus(x, a).norm2(), S2Point.minus(x, b).norm2());
        return S1Angle.radians(Math.asin(Math.min(1.0d, Math.sqrt(linearDist2) * 0.5d)) * 2.0d);
    }

    public static S2Point getClosestPoint(S2Point x, S2Point a, S2Point b) {
        Preconditions.checkArgument(S2.isUnitLength(x));
        Preconditions.checkArgument(S2.isUnitLength(a));
        Preconditions.checkArgument(S2.isUnitLength(b));
        S2Point crossProd = S2.robustCrossProd(a, b);
        S2Point p = S2Point.minus(x, S2Point.mul(crossProd, x.dotProd(crossProd) / crossProd.norm2()));
        if (S2.simpleCCW(crossProd, a, p) && S2.simpleCCW(p, b, crossProd)) {
            return S2Point.normalize(p);
        }
        return S2Point.minus(x, a).norm2() <= S2Point.minus(x, b).norm2() ? a : b;
    }

    private S2EdgeUtil() {
    }
}
