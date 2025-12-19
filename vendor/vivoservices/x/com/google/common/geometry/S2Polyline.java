package vendor.vivoservices.x.com.google.common.geometry;

import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;
import vendor.vivoservices.x.com.google.common.base.Objects;
import vendor.vivoservices.x.com.google.common.base.Preconditions;
import vendor.vivoservices.x.com.google.common.geometry.S2EdgeUtil;

/* loaded from: classes2.dex */
public final class S2Polyline implements S2Region {
    private static final Logger log = Logger.getLogger(S2Polyline.class.getCanonicalName());
    private final int numVertices;
    private final S2Point[] vertices;

    public S2Polyline(List<S2Point> vertices) {
        this.numVertices = vertices.size();
        this.vertices = (S2Point[]) vertices.toArray(new S2Point[this.numVertices]);
    }

    public S2Polyline(S2Polyline src) {
        this.numVertices = src.numVertices();
        this.vertices = (S2Point[]) src.vertices.clone();
    }

    public boolean isValid(List<S2Point> vertices) {
        int n = vertices.size();
        for (int i = 0; i < n; i++) {
            if (!S2.isUnitLength(vertices.get(i))) {
                log.info("Vertex " + i + " is not unit length");
                return false;
            }
        }
        for (int i2 = 1; i2 < n; i2++) {
            if (vertices.get(i2 - 1).equals(vertices.get(i2)) || vertices.get(i2 - 1).equals(S2Point.neg(vertices.get(i2)))) {
                log.info("Vertices " + (i2 - 1) + " and " + i2 + " are identical or antipodal");
                return false;
            }
        }
        return true;
    }

    public int numVertices() {
        return this.numVertices;
    }

    public S2Point vertex(int k) {
        return this.vertices[k];
    }

    public S1Angle getArclengthAngle() {
        double lengthSum = 0.0d;
        for (int i = 1; i < numVertices(); i++) {
            lengthSum += vertex(i - 1).angle(vertex(i));
        }
        return S1Angle.radians(lengthSum);
    }

    public S2Point interpolate(double fraction) {
        if (fraction <= 0.0d) {
            return vertex(0);
        }
        double lengthSum = 0.0d;
        for (int i = 1; i < numVertices(); i++) {
            lengthSum += vertex(i - 1).angle(vertex(i));
        }
        double target = fraction * lengthSum;
        for (int i2 = 1; i2 < numVertices(); i2++) {
            double length = vertex(i2 - 1).angle(vertex(i2));
            if (target < length) {
                double f = Math.sin(target) / Math.sin(length);
                return S2Point.add(S2Point.mul(vertex(i2 - 1), Math.cos(target) - (Math.cos(length) * f)), S2Point.mul(vertex(i2), f));
            }
            target -= length;
        }
        int i3 = numVertices();
        return vertex(i3 - 1);
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public S2Cap getCapBound() {
        return getRectBound().getCapBound();
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public S2LatLngRect getRectBound() {
        S2EdgeUtil.RectBounder bounder = new S2EdgeUtil.RectBounder();
        for (int i = 0; i < numVertices(); i++) {
            bounder.addPoint(vertex(i));
        }
        return bounder.getBound();
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public boolean contains(S2Cell cell) {
        throw new UnsupportedOperationException("'containment' is not numerically well-defined except at the polyline vertices");
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public boolean mayIntersect(S2Cell cell) {
        if (numVertices() == 0) {
            return false;
        }
        for (int i = 0; i < numVertices(); i++) {
            if (cell.contains(vertex(i))) {
                return true;
            }
        }
        S2Point[] cellVertices = new S2Point[4];
        for (int i2 = 0; i2 < 4; i2++) {
            cellVertices[i2] = cell.getVertex(i2);
        }
        for (int j = 0; j < 4; j++) {
            S2EdgeUtil.EdgeCrosser crosser = new S2EdgeUtil.EdgeCrosser(cellVertices[j], cellVertices[(j + 1) & 3], vertex(0));
            for (int i3 = 1; i3 < numVertices(); i3++) {
                if (crosser.robustCrossing(vertex(i3)) >= 0) {
                    return true;
                }
            }
        }
        return false;
    }

    public int getNearestEdgeIndex(S2Point point) {
        Preconditions.checkState(numVertices() > 0, "Empty polyline");
        if (numVertices() == 1) {
            return 0;
        }
        S1Angle minDistance = S1Angle.radians(10.0d);
        int minIndex = -1;
        for (int i = 0; i < numVertices() - 1; i++) {
            S1Angle distanceToSegment = S2EdgeUtil.getDistance(point, vertex(i), vertex(i + 1));
            if (distanceToSegment.lessThan(minDistance)) {
                minDistance = distanceToSegment;
                minIndex = i;
            }
        }
        return minIndex;
    }

    public S2Point projectToEdge(S2Point point, int index) {
        Preconditions.checkState(numVertices() > 0, "Empty polyline");
        Preconditions.checkState(numVertices() == 1 || index < numVertices() - 1, "Invalid edge index");
        if (numVertices() == 1) {
            return vertex(0);
        }
        return S2EdgeUtil.getClosestPoint(point, vertex(index), vertex(index + 1));
    }

    public boolean equals(Object that) {
        if (!(that instanceof S2Polyline)) {
            return false;
        }
        S2Polyline thatPolygon = (S2Polyline) that;
        if (this.numVertices != thatPolygon.numVertices) {
            return false;
        }
        for (int i = 0; i < this.vertices.length; i++) {
            if (!this.vertices[i].equals(thatPolygon.vertices[i])) {
                return false;
            }
        }
        return true;
    }

    public int hashCode() {
        return Objects.hashCode(Integer.valueOf(this.numVertices), Integer.valueOf(Arrays.deepHashCode(this.vertices)));
    }
}
