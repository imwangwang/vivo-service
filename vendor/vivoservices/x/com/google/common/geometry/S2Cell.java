package vendor.vivoservices.x.com.google.common.geometry;

import java.lang.reflect.Array;

/* loaded from: classes2.dex */
public final class S2Cell implements S2Region {
    private static final int MAX_CELL_SIZE = 1073741824;
    private static final double MAX_ERROR = 4.440892098500626E-16d;
    private static final double POLE_MIN_LAT = Math.asin(Math.sqrt(0.3333333333333333d)) - MAX_ERROR;
    S2CellId cellId;
    byte face;
    byte level;
    byte orientation;
    double[][] uv = (double[][]) Array.newInstance((Class<?>) Double.TYPE, 2, 2);

    S2Cell() {
    }

    public S2Cell(S2CellId id) {
        init(id);
    }

    public static S2Cell fromFacePosLevel(int face, byte pos, int level) {
        return new S2Cell(S2CellId.fromFacePosLevel(face, pos, level));
    }

    public S2Cell(S2Point p) {
        init(S2CellId.fromPoint(p));
    }

    public S2Cell(S2LatLng ll) {
        init(S2CellId.fromLatLng(ll));
    }

    public S2CellId id() {
        return this.cellId;
    }

    public int face() {
        return this.face;
    }

    public byte level() {
        return this.level;
    }

    public byte orientation() {
        return this.orientation;
    }

    public boolean isLeaf() {
        return this.level == 30;
    }

    public S2Point getVertex(int k) {
        return S2Point.normalize(getVertexRaw(k));
    }

    public S2Point getVertexRaw(int k) {
        return S2Projections.faceUvToXyz(this.face, this.uv[0][(k >> 1) ^ (k & 1)], this.uv[1][k >> 1]);
    }

    public S2Point getEdge(int k) {
        return S2Point.normalize(getEdgeRaw(k));
    }

    public S2Point getEdgeRaw(int k) {
        switch (k) {
            case 0:
                return S2Projections.getVNorm(this.face, this.uv[1][0]);
            case 1:
                return S2Projections.getUNorm(this.face, this.uv[0][1]);
            case 2:
                return S2Point.neg(S2Projections.getVNorm(this.face, this.uv[1][1]));
            default:
                return S2Point.neg(S2Projections.getUNorm(this.face, this.uv[0][0]));
        }
    }

    public boolean subdivide(S2Cell[] children) {
        if (this.cellId.isLeaf()) {
            return false;
        }
        R2Vector uvMid = getCenterUV();
        S2CellId id = this.cellId.childBegin();
        int pos = 0;
        while (pos < 4) {
            S2Cell child = children[pos];
            child.face = this.face;
            child.level = (byte) (this.level + 1);
            child.orientation = (byte) (this.orientation ^ S2.posToOrientation(pos));
            child.cellId = id;
            int ij = S2.posToIJ(this.orientation, pos);
            for (int d = 0; d < 2; d++) {
                int m = 1 - ((ij >> (1 - d)) & 1);
                child.uv[d][m] = uvMid.get(d);
                child.uv[d][1 - m] = this.uv[d][1 - m];
            }
            pos++;
            id = id.next();
        }
        return true;
    }

    public S2Point getCenter() {
        return S2Point.normalize(getCenterRaw());
    }

    public S2Point getCenterRaw() {
        return this.cellId.toPointRaw();
    }

    public R2Vector getCenterUV() {
        MutableInteger i = new MutableInteger(0);
        MutableInteger j = new MutableInteger(0);
        this.cellId.toFaceIJOrientation(i, j, null);
        int cellSize = 1 << (30 - this.level);
        int si = (((i.intValue() & (-cellSize)) * 2) + cellSize) - 1073741824;
        double x = S2Projections.stToUV(si * 9.313225746154785E-10d);
        int sj = (((j.intValue() & (-cellSize)) * 2) + cellSize) - 1073741824;
        double y = S2Projections.stToUV(sj * 9.313225746154785E-10d);
        return new R2Vector(x, y);
    }

    public static double averageArea(int level) {
        return S2Projections.AVG_AREA.getValue(level);
    }

    public double averageArea() {
        return averageArea(this.level);
    }

    public double approxArea() {
        if (this.level < 2) {
            return averageArea(this.level);
        }
        double flatArea = S2Point.crossProd(S2Point.sub(getVertex(2), getVertex(0)), S2Point.sub(getVertex(3), getVertex(1))).norm() * 0.5d;
        return (2.0d * flatArea) / (Math.sqrt(1.0d - Math.min(0.3183098861837907d * flatArea, 1.0d)) + 1.0d);
    }

    public double exactArea() {
        S2Point v0 = getVertex(0);
        S2Point v1 = getVertex(1);
        S2Point v2 = getVertex(2);
        S2Point v3 = getVertex(3);
        return S2.area(v0, v1, v2) + S2.area(v0, v2, v3);
    }

    public S2Region clone() {
        S2Cell clone = new S2Cell();
        clone.face = this.face;
        clone.level = this.level;
        clone.orientation = this.orientation;
        clone.uv = (double[][]) this.uv.clone();
        return clone;
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public S2Cap getCapBound() {
        double u = (this.uv[0][0] + this.uv[0][1]) * 0.5d;
        double v = (this.uv[1][0] + this.uv[1][1]) * 0.5d;
        S2Cap cap = S2Cap.fromAxisHeight(S2Point.normalize(S2Projections.faceUvToXyz(this.face, u, v)), 0.0d);
        for (int k = 0; k < 4; k++) {
            cap = cap.addPoint(getVertex(k));
        }
        return cap;
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public S2LatLngRect getRectBound() {
        if (this.level > 0) {
            int j = 0;
            double u = this.uv[0][0] + this.uv[0][1];
            double v = this.uv[1][0] + this.uv[1][1];
            int i = (S2Projections.getUAxis(this.face).z != 0.0d ? u <= 0.0d : u >= 0.0d) ? 0 : 1;
            if (S2Projections.getVAxis(this.face).z != 0.0d ? v > 0.0d : v < 0.0d) {
                j = 1;
            }
            R1Interval lat = R1Interval.fromPointPair(getLatitude(i, j), getLatitude(1 - i, 1 - j)).expanded(MAX_ERROR).intersection(S2LatLngRect.fullLat());
            if (lat.lo() != -1.5707963267948966d && lat.hi() != 1.5707963267948966d) {
                S1Interval lng = S1Interval.fromPointPair(getLongitude(i, 1 - j), getLongitude(1 - i, j));
                return new S2LatLngRect(lat, lng.expanded(MAX_ERROR));
            }
            return new S2LatLngRect(lat, S1Interval.full());
        }
        switch (this.face) {
            case 0:
                return new S2LatLngRect(new R1Interval(-0.7853981633974483d, 0.7853981633974483d), new S1Interval(-0.7853981633974483d, 0.7853981633974483d));
            case 1:
                return new S2LatLngRect(new R1Interval(-0.7853981633974483d, 0.7853981633974483d), new S1Interval(0.7853981633974483d, 2.356194490192345d));
            case 2:
                return new S2LatLngRect(new R1Interval(POLE_MIN_LAT, 1.5707963267948966d), new S1Interval(-3.141592653589793d, 3.141592653589793d));
            case 3:
                return new S2LatLngRect(new R1Interval(-0.7853981633974483d, 0.7853981633974483d), new S1Interval(2.356194490192345d, -2.356194490192345d));
            case 4:
                return new S2LatLngRect(new R1Interval(-0.7853981633974483d, 0.7853981633974483d), new S1Interval(-2.356194490192345d, -0.7853981633974483d));
            default:
                return new S2LatLngRect(new R1Interval(-1.5707963267948966d, -POLE_MIN_LAT), new S1Interval(-3.141592653589793d, 3.141592653589793d));
        }
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public boolean mayIntersect(S2Cell cell) {
        return this.cellId.intersects(cell.cellId);
    }

    public boolean contains(S2Point p) {
        R2Vector uvPoint = S2Projections.faceXyzToUv(this.face, p);
        return uvPoint != null && uvPoint.x() >= this.uv[0][0] && uvPoint.x() <= this.uv[0][1] && uvPoint.y() >= this.uv[1][0] && uvPoint.y() <= this.uv[1][1];
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public boolean contains(S2Cell cell) {
        return this.cellId.contains(cell.cellId);
    }

    private void init(S2CellId id) {
        this.cellId = id;
        MutableInteger[] ij = new MutableInteger[2];
        MutableInteger mOrientation = new MutableInteger(0);
        for (int d = 0; d < 2; d++) {
            ij[d] = new MutableInteger(0);
        }
        this.face = (byte) id.toFaceIJOrientation(ij[0], ij[1], mOrientation);
        this.orientation = (byte) mOrientation.intValue();
        this.level = (byte) id.level();
        int cellSize = 1 << (30 - this.level);
        for (int d2 = 0; d2 < 2; d2++) {
            int sijLo = ((ij[d2].intValue() & (-cellSize)) * 2) - 1073741824;
            int sijHi = (cellSize * 2) + sijLo;
            this.uv[d2][0] = S2Projections.stToUV(sijLo * 9.313225746154785E-10d);
            this.uv[d2][1] = S2Projections.stToUV(sijHi * 9.313225746154785E-10d);
        }
    }

    private double getLatitude(int i, int j) {
        S2Point p = S2Projections.faceUvToXyz(this.face, this.uv[0][i], this.uv[1][j]);
        return Math.atan2(p.z, Math.sqrt((p.x * p.x) + (p.y * p.y)));
    }

    private double getLongitude(int i, int j) {
        S2Point p = S2Projections.faceUvToXyz(this.face, this.uv[0][i], this.uv[1][j]);
        return Math.atan2(p.y, p.x);
    }

    public String toString() {
        return "[" + ((int) this.face) + ", " + ((int) this.level) + ", " + ((int) this.orientation) + ", " + this.cellId + "]";
    }

    public int hashCode() {
        int value = (((((17 * 37) + this.face) * 37) + this.orientation) * 37) + this.level;
        return (value * 37) + id().hashCode();
    }

    public boolean equals(Object that) {
        if (!(that instanceof S2Cell)) {
            return false;
        }
        S2Cell thatCell = (S2Cell) that;
        return this.face == thatCell.face && this.level == thatCell.level && this.orientation == thatCell.orientation && this.cellId.equals(thatCell.cellId);
    }
}
