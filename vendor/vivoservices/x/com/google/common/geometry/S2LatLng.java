package vendor.vivoservices.x.com.google.common.geometry;

/* loaded from: classes2.dex */
public class S2LatLng {
    public static final S2LatLng CENTER = new S2LatLng(0.0d, 0.0d);
    public static final double EARTH_RADIUS_METERS = 6367000.0d;
    private final double latRadians;
    private final double lngRadians;

    public static S2LatLng fromRadians(double latRadians, double lngRadians) {
        return new S2LatLng(latRadians, lngRadians);
    }

    public static S2LatLng fromDegrees(double latDegrees, double lngDegrees) {
        return new S2LatLng(S1Angle.degrees(latDegrees), S1Angle.degrees(lngDegrees));
    }

    public static S2LatLng fromE5(long latE5, long lngE5) {
        return new S2LatLng(S1Angle.e5(latE5), S1Angle.e5(lngE5));
    }

    public static S2LatLng fromE6(long latE6, long lngE6) {
        return new S2LatLng(S1Angle.e6(latE6), S1Angle.e6(lngE6));
    }

    public static S2LatLng fromE7(long latE7, long lngE7) {
        return new S2LatLng(S1Angle.e7(latE7), S1Angle.e7(lngE7));
    }

    public static S1Angle latitude(S2Point p) {
        return S1Angle.radians(Math.atan2(p.get(2), Math.sqrt((p.get(0) * p.get(0)) + (p.get(1) * p.get(1)))));
    }

    public static S1Angle longitude(S2Point p) {
        return S1Angle.radians(Math.atan2(p.get(1), p.get(0)));
    }

    private S2LatLng(double latRadians, double lngRadians) {
        this.latRadians = latRadians;
        this.lngRadians = lngRadians;
    }

    public S2LatLng(S1Angle lat, S1Angle lng) {
        this(lat.radians(), lng.radians());
    }

    public S2LatLng() {
        this(0.0d, 0.0d);
    }

    public S2LatLng(S2Point p) {
        this(Math.atan2(p.z, Math.sqrt((p.x * p.x) + (p.y * p.y))), Math.atan2(p.y, p.x));
    }

    public S1Angle lat() {
        return S1Angle.radians(this.latRadians);
    }

    public double latRadians() {
        return this.latRadians;
    }

    public double latDegrees() {
        return this.latRadians * 57.29577951308232d;
    }

    public S1Angle lng() {
        return S1Angle.radians(this.lngRadians);
    }

    public double lngRadians() {
        return this.lngRadians;
    }

    public double lngDegrees() {
        return this.lngRadians * 57.29577951308232d;
    }

    public boolean isValid() {
        return Math.abs(lat().radians()) <= 1.5707963267948966d && Math.abs(lng().radians()) <= 3.141592653589793d;
    }

    public S2LatLng normalized() {
        return new S2LatLng(Math.max(-1.5707963267948966d, Math.min(1.5707963267948966d, lat().radians())), Math.IEEEremainder(lng().radians(), 6.283185307179586d));
    }

    public S2Point toPoint() {
        double phi = lat().radians();
        double theta = lng().radians();
        double cosphi = Math.cos(phi);
        return new S2Point(Math.cos(theta) * cosphi, Math.sin(theta) * cosphi, Math.sin(phi));
    }

    public S1Angle getDistance(S2LatLng o) {
        double lat1 = lat().radians();
        double lat2 = o.lat().radians();
        double lng1 = lng().radians();
        double lng2 = o.lng().radians();
        double dlat = Math.sin((lat2 - lat1) * 0.5d);
        double dlng = Math.sin((lng2 - lng1) * 0.5d);
        double x = (dlat * dlat) + (dlng * dlng * Math.cos(lat1) * Math.cos(lat2));
        return S1Angle.radians(Math.atan2(Math.sqrt(x), Math.sqrt(Math.max(0.0d, 1.0d - x))) * 2.0d);
    }

    public double getDistance(S2LatLng o, double radius) {
        return getDistance(o).radians() * radius;
    }

    public double getEarthDistance(S2LatLng o) {
        return getDistance(o, 6367000.0d);
    }

    public S2LatLng add(S2LatLng o) {
        return new S2LatLng(this.latRadians + o.latRadians, this.lngRadians + o.lngRadians);
    }

    public S2LatLng sub(S2LatLng o) {
        return new S2LatLng(this.latRadians - o.latRadians, this.lngRadians - o.lngRadians);
    }

    public S2LatLng mul(double m) {
        return new S2LatLng(this.latRadians * m, this.lngRadians * m);
    }

    public boolean equals(Object that) {
        if (!(that instanceof S2LatLng)) {
            return false;
        }
        S2LatLng o = (S2LatLng) that;
        return this.latRadians == o.latRadians && this.lngRadians == o.lngRadians;
    }

    public int hashCode() {
        long value = 17 + (17 * 37) + Double.doubleToLongBits(this.latRadians);
        long value2 = value + (37 * value) + Double.doubleToLongBits(this.lngRadians);
        return (int) ((value2 >>> 32) ^ value2);
    }

    public boolean approxEquals(S2LatLng o, double maxError) {
        return Math.abs(this.latRadians - o.latRadians) < maxError && Math.abs(this.lngRadians - o.lngRadians) < maxError;
    }

    public boolean approxEquals(S2LatLng o) {
        return approxEquals(o, 1.0E-9d);
    }

    public String toString() {
        return "(" + this.latRadians + ", " + this.lngRadians + ")";
    }

    public String toStringDegrees() {
        return "(" + latDegrees() + ", " + lngDegrees() + ")";
    }
}
