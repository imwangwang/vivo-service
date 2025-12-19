package vendor.vivoservices.x.com.google.common.geometry;

import vendor.vivoservices.x.com.google.common.base.Preconditions;

/* loaded from: classes2.dex */
public class S2LatLngRect implements S2Region {
    private final R1Interval lat;
    private final S1Interval lng;

    public S2LatLngRect(S2LatLng lo, S2LatLng hi) {
        this.lat = new R1Interval(lo.lat().radians(), hi.lat().radians());
        this.lng = new S1Interval(lo.lng().radians(), hi.lng().radians());
    }

    public S2LatLngRect(R1Interval lat, S1Interval lng) {
        this.lat = lat;
        this.lng = lng;
    }

    public static S2LatLngRect empty() {
        return new S2LatLngRect(R1Interval.empty(), S1Interval.empty());
    }

    public static S2LatLngRect full() {
        return new S2LatLngRect(fullLat(), fullLng());
    }

    public static R1Interval fullLat() {
        return new R1Interval(-1.5707963267948966d, 1.5707963267948966d);
    }

    public static S1Interval fullLng() {
        return S1Interval.full();
    }

    public static S2LatLngRect fromCenterSize(S2LatLng center, S2LatLng size) {
        return fromPoint(center).expanded(size.mul(0.5d));
    }

    public static S2LatLngRect fromPoint(S2LatLng p) {
        return new S2LatLngRect(p, p);
    }

    public static S2LatLngRect fromPointPair(S2LatLng p1, S2LatLng p2) {
        return new S2LatLngRect(R1Interval.fromPointPair(p1.lat().radians(), p2.lat().radians()), S1Interval.fromPointPair(p1.lng().radians(), p2.lng().radians()));
    }

    public static S2LatLngRect fromEdge(S2Point a, S2Point b) {
        S2LatLngRect r = fromPointPair(new S2LatLng(a), new S2LatLng(b));
        S2Point ab = S2.robustCrossProd(a, b);
        S2Point dir = S2Point.crossProd(ab, new S2Point(0.0d, 0.0d, 1.0d));
        double da = dir.dotProd(a);
        double db = dir.dotProd(b);
        if (da * db >= 0.0d) {
            return r;
        }
        double absLat = Math.acos(Math.abs(ab.z / ab.norm()));
        if (da < 0.0d) {
            return new S2LatLngRect(new R1Interval(r.lat().lo(), absLat), r.lng());
        }
        return new S2LatLngRect(new R1Interval(-absLat, r.lat().hi()), r.lng());
    }

    public boolean isValid() {
        return Math.abs(this.lat.lo()) <= 1.5707963267948966d && Math.abs(this.lat.hi()) <= 1.5707963267948966d && this.lng.isValid() && this.lat.isEmpty() == this.lng.isEmpty();
    }

    public S1Angle latLo() {
        return S1Angle.radians(this.lat.lo());
    }

    public S1Angle latHi() {
        return S1Angle.radians(this.lat.hi());
    }

    public S1Angle lngLo() {
        return S1Angle.radians(this.lng.lo());
    }

    public S1Angle lngHi() {
        return S1Angle.radians(this.lng.hi());
    }

    public R1Interval lat() {
        return this.lat;
    }

    public S1Interval lng() {
        return this.lng;
    }

    public S2LatLng lo() {
        return new S2LatLng(latLo(), lngLo());
    }

    public S2LatLng hi() {
        return new S2LatLng(latHi(), lngHi());
    }

    public boolean isEmpty() {
        return this.lat.isEmpty();
    }

    public boolean isFull() {
        return this.lat.equals(fullLat()) && this.lng.isFull();
    }

    public boolean isInverted() {
        return this.lng.isInverted();
    }

    public S2LatLng getVertex(int k) {
        switch (k) {
            case 0:
                return S2LatLng.fromRadians(this.lat.lo(), this.lng.lo());
            case 1:
                return S2LatLng.fromRadians(this.lat.lo(), this.lng.hi());
            case 2:
                return S2LatLng.fromRadians(this.lat.hi(), this.lng.hi());
            case 3:
                return S2LatLng.fromRadians(this.lat.hi(), this.lng.lo());
            default:
                throw new IllegalArgumentException("Invalid vertex index.");
        }
    }

    public S2LatLng getCenter() {
        return S2LatLng.fromRadians(this.lat.getCenter(), this.lng.getCenter());
    }

    public S1Angle getDistance(S2LatLng p) {
        Preconditions.checkState(!isEmpty());
        Preconditions.checkArgument(p.isValid());
        if (lng().contains(p.lng().radians())) {
            return S1Angle.radians(Math.max(0.0d, Math.max(p.lat().radians() - lat().hi(), lat().lo() - p.lat().radians())));
        }
        S1Interval interval = new S1Interval(lng().hi(), lng().complement().getCenter());
        double aLng = lng().lo();
        if (interval.contains(p.lng().radians())) {
            aLng = lng().hi();
        }
        S2Point lo = S2LatLng.fromRadians(lat().lo(), aLng).toPoint();
        S2Point hi = S2LatLng.fromRadians(lat().hi(), aLng).toPoint();
        S2Point loCrossHi = S2LatLng.fromRadians(0.0d, aLng - 1.5707963267948966d).normalized().toPoint();
        return S2EdgeUtil.getDistance(p.toPoint(), lo, hi, loCrossHi);
    }

    public S1Angle getDistance(S2LatLngRect other) {
        S1Angle aLng;
        S1Angle bLng;
        S1Angle lo;
        S1Angle hi;
        Preconditions.checkState(!isEmpty());
        Preconditions.checkArgument(!other.isEmpty());
        if (lng().intersects(other.lng())) {
            if (lat().intersects(other.lat())) {
                return S1Angle.radians(0.0d);
            }
            if (lat().lo() > other.lat().hi()) {
                lo = other.latHi();
                hi = latLo();
            } else {
                lo = latHi();
                hi = other.latLo();
            }
            return S1Angle.radians(hi.radians() - lo.radians());
        }
        S1Interval loHi = S1Interval.fromPointPair(lng().lo(), other.lng().hi());
        S1Interval hiLo = S1Interval.fromPointPair(lng().hi(), other.lng().lo());
        if (loHi.getLength() < hiLo.getLength()) {
            aLng = lngLo();
            bLng = other.lngHi();
        } else {
            aLng = lngHi();
            bLng = other.lngLo();
        }
        S2Point aLo = new S2LatLng(latLo(), aLng).toPoint();
        S2Point aHi = new S2LatLng(latHi(), aLng).toPoint();
        S2Point aLoCrossHi = S2LatLng.fromRadians(0.0d, aLng.radians() - 1.5707963267948966d).normalized().toPoint();
        S2Point bLo = new S2LatLng(other.latLo(), bLng).toPoint();
        S2Point bHi = new S2LatLng(other.latHi(), bLng).toPoint();
        S2Point bLoCrossHi = S2LatLng.fromRadians(0.0d, bLng.radians() - 1.5707963267948966d).normalized().toPoint();
        return S1Angle.min(S2EdgeUtil.getDistance(aLo, bLo, bHi, bLoCrossHi), S1Angle.min(S2EdgeUtil.getDistance(aHi, bLo, bHi, bLoCrossHi), S1Angle.min(S2EdgeUtil.getDistance(bLo, aLo, aHi, aLoCrossHi), S2EdgeUtil.getDistance(bHi, aLo, aHi, aLoCrossHi))));
    }

    public S2LatLng getSize() {
        return S2LatLng.fromRadians(this.lat.getLength(), this.lng.getLength());
    }

    public boolean contains(S2LatLng ll) {
        return this.lat.contains(ll.lat().radians()) && this.lng.contains(ll.lng().radians());
    }

    public boolean interiorContains(S2Point p) {
        return interiorContains(new S2LatLng(p));
    }

    public boolean interiorContains(S2LatLng ll) {
        return this.lat.interiorContains(ll.lat().radians()) && this.lng.interiorContains(ll.lng().radians());
    }

    public boolean contains(S2LatLngRect other) {
        return this.lat.contains(other.lat) && this.lng.contains(other.lng);
    }

    public boolean interiorContains(S2LatLngRect other) {
        return this.lat.interiorContains(other.lat) && this.lng.interiorContains(other.lng);
    }

    public boolean intersects(S2LatLngRect other) {
        return this.lat.intersects(other.lat) && this.lng.intersects(other.lng);
    }

    public boolean intersects(S2Cell cell) {
        if (isEmpty()) {
            return false;
        }
        if (contains(cell.getCenter()) || cell.contains(getCenter().toPoint())) {
            return true;
        }
        if (!intersects(cell.getRectBound())) {
            return false;
        }
        S2Point[] cellV = new S2Point[4];
        S2LatLng[] cellLl = new S2LatLng[4];
        for (int i = 0; i < 4; i++) {
            cellV[i] = cell.getVertex(i);
            cellLl[i] = new S2LatLng(cellV[i]);
            if (contains(cellLl[i])) {
                return true;
            }
        }
        for (int i2 = 0; i2 < 4; i2++) {
            S1Interval edgeLng = S1Interval.fromPointPair(cellLl[i2].lng().radians(), cellLl[(i2 + 1) & 3].lng().radians());
            if (this.lng.intersects(edgeLng)) {
                S2Point a = cellV[i2];
                S2Point b = cellV[(i2 + 1) & 3];
                if (edgeLng.contains(this.lng.lo()) && intersectsLngEdge(a, b, this.lat, this.lng.lo())) {
                    return true;
                }
                if ((edgeLng.contains(this.lng.hi()) && intersectsLngEdge(a, b, this.lat, this.lng.hi())) || intersectsLatEdge(a, b, this.lat.lo(), this.lng) || intersectsLatEdge(a, b, this.lat.hi(), this.lng)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean interiorIntersects(S2LatLngRect other) {
        return this.lat.interiorIntersects(other.lat) && this.lng.interiorIntersects(other.lng);
    }

    public S2LatLngRect addPoint(S2Point p) {
        return addPoint(new S2LatLng(p));
    }

    public S2LatLngRect addPoint(S2LatLng ll) {
        R1Interval newLat = this.lat.addPoint(ll.lat().radians());
        S1Interval newLng = this.lng.addPoint(ll.lng().radians());
        return new S2LatLngRect(newLat, newLng);
    }

    public S2LatLngRect expanded(S2LatLng margin) {
        if (isEmpty()) {
            return this;
        }
        return new S2LatLngRect(this.lat.expanded(margin.lat().radians()).intersection(fullLat()), this.lng.expanded(margin.lng().radians()));
    }

    public S2LatLngRect union(S2LatLngRect other) {
        return new S2LatLngRect(this.lat.union(other.lat), this.lng.union(other.lng));
    }

    public S2LatLngRect intersection(S2LatLngRect other) {
        R1Interval intersectLat = this.lat.intersection(other.lat);
        S1Interval intersectLng = this.lng.intersection(other.lng);
        if (intersectLat.isEmpty() || intersectLng.isEmpty()) {
            return empty();
        }
        return new S2LatLngRect(intersectLat, intersectLng);
    }

    public S2LatLngRect convolveWithCap(S1Angle angle) {
        S2Cap cap = S2Cap.fromAxisAngle(new S2Point(1.0d, 0.0d, 0.0d), angle);
        S2LatLngRect r = this;
        for (int k = 0; k < 4; k++) {
            S2Cap vertexCap = S2Cap.fromAxisHeight(getVertex(k).toPoint(), cap.height());
            r = r.union(vertexCap.getRectBound());
        }
        return r;
    }

    public double area() {
        if (isEmpty()) {
            return 0.0d;
        }
        return lng().getLength() * Math.abs(Math.sin(latHi().radians()) - Math.sin(latLo().radians()));
    }

    public boolean equals(Object that) {
        if (!(that instanceof S2LatLngRect)) {
            return false;
        }
        S2LatLngRect otherRect = (S2LatLngRect) that;
        return lat().equals(otherRect.lat()) && lng().equals(otherRect.lng());
    }

    public boolean approxEquals(S2LatLngRect other, double maxError) {
        return this.lat.approxEquals(other.lat, maxError) && this.lng.approxEquals(other.lng, maxError);
    }

    public boolean approxEquals(S2LatLngRect other) {
        return approxEquals(other, 1.0E-15d);
    }

    public int hashCode() {
        int value = (17 * 37) + this.lat.hashCode();
        return (value * 37) + this.lng.hashCode();
    }

    public S2Region clone() {
        return new S2LatLngRect(lo(), hi());
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public S2Cap getCapBound() {
        double poleZ;
        double poleAngle;
        if (isEmpty()) {
            return S2Cap.empty();
        }
        if (this.lat.lo() + this.lat.hi() < 0.0d) {
            poleZ = -1.0d;
            poleAngle = this.lat.hi() + 1.5707963267948966d;
        } else {
            poleZ = 1.0d;
            poleAngle = 1.5707963267948966d - this.lat.lo();
        }
        S2Cap poleCap = S2Cap.fromAxisAngle(new S2Point(0.0d, 0.0d, poleZ), S1Angle.radians(poleAngle));
        double lngSpan = this.lng.hi() - this.lng.lo();
        if (Math.IEEEremainder(lngSpan, 6.283185307179586d) >= 0.0d && lngSpan < 6.283185307179586d) {
            S2Cap midCap = S2Cap.fromAxisAngle(getCenter().toPoint(), S1Angle.radians(0.0d));
            for (int k = 0; k < 4; k++) {
                midCap = midCap.addPoint(getVertex(k).toPoint());
            }
            if (midCap.height() < poleCap.height()) {
                return midCap;
            }
        }
        return poleCap;
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public S2LatLngRect getRectBound() {
        return this;
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public boolean contains(S2Cell cell) {
        return contains(cell.getRectBound());
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public boolean mayIntersect(S2Cell cell) {
        return intersects(cell.getRectBound());
    }

    public boolean contains(S2Point p) {
        return contains(new S2LatLng(p));
    }

    private static boolean intersectsLngEdge(S2Point a, S2Point b, R1Interval lat, double lng) {
        return S2.simpleCrossing(a, b, S2LatLng.fromRadians(lat.lo(), lng).toPoint(), S2LatLng.fromRadians(lat.hi(), lng).toPoint());
    }

    private static boolean intersectsLatEdge(S2Point a, S2Point b, double lat, S1Interval lng) {
        S1Interval s1Interval;
        S2Point z = S2Point.normalize(S2.robustCrossProd(a, b));
        if (z.z < 0.0d) {
            z = S2Point.neg(z);
        }
        S2Point y = S2Point.normalize(S2.robustCrossProd(z, new S2Point(0.0d, 0.0d, 1.0d)));
        S2Point x = S2Point.crossProd(y, z);
        double sinLat = Math.sin(lat);
        if (Math.abs(sinLat) >= x.z) {
            return false;
        }
        double cosTheta = sinLat / x.z;
        double sinTheta = Math.sqrt(1.0d - (cosTheta * cosTheta));
        double theta = Math.atan2(sinTheta, cosTheta);
        S1Interval abTheta = S1Interval.fromPointPair(Math.atan2(a.dotProd(y), a.dotProd(x)), Math.atan2(b.dotProd(y), b.dotProd(x)));
        if (!abTheta.contains(theta)) {
            s1Interval = lng;
        } else {
            S2Point isect = S2Point.add(S2Point.mul(x, cosTheta), S2Point.mul(y, sinTheta));
            s1Interval = lng;
            if (s1Interval.contains(Math.atan2(isect.y, isect.x))) {
                return true;
            }
        }
        if (abTheta.contains(-theta)) {
            S2Point intersection = S2Point.sub(S2Point.mul(x, cosTheta), S2Point.mul(y, sinTheta));
            if (s1Interval.contains(Math.atan2(intersection.y, intersection.x))) {
                return true;
            }
            return false;
        }
        return false;
    }

    public String toString() {
        return "[Lo=" + lo() + ", Hi=" + hi() + "]";
    }
}
