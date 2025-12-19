package vendor.vivoservices.x.com.google.common.geometry;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import vendor.vivoservices.x.com.google.common.base.Preconditions;
import vendor.vivoservices.x.com.google.common.collect.Maps;
import vendor.vivoservices.x.com.google.common.geometry.S2EdgeIndex;
import vendor.vivoservices.x.com.google.common.geometry.S2EdgeUtil;

/* loaded from: classes2.dex */
public final class S2Loop implements S2Region, Comparable<S2Loop> {
    public static final double MAX_INTERSECTION_ERROR = 1.0E-15d;
    private static final Logger log = Logger.getLogger(S2Loop.class.getCanonicalName());
    private S2LatLngRect bound;
    private int depth;
    private int firstLogicalVertex;
    private S2EdgeIndex index;
    private final int numVertices;
    private boolean originInside;
    private Map<S2Point, Integer> vertexToIndex;
    private final S2Point[] vertices;

    public S2Loop(List<S2Point> vertices) {
        this.numVertices = vertices.size();
        this.vertices = new S2Point[this.numVertices];
        this.bound = S2LatLngRect.full();
        this.depth = 0;
        vertices.toArray(this.vertices);
        initOrigin();
        initBound();
        initFirstLogicalVertex();
    }

    public S2Loop(S2Cell cell) {
        this(cell, cell.getRectBound());
    }

    public S2Loop(S2Cell cell, S2LatLngRect bound) {
        this.bound = bound;
        this.numVertices = 4;
        this.vertices = new S2Point[this.numVertices];
        this.vertexToIndex = null;
        this.index = null;
        this.depth = 0;
        for (int i = 0; i < 4; i++) {
            this.vertices[i] = cell.getVertex(i);
        }
        initOrigin();
        initFirstLogicalVertex();
    }

    public S2Loop(S2Loop src) {
        this.numVertices = src.numVertices();
        this.vertices = (S2Point[]) src.vertices.clone();
        this.vertexToIndex = src.vertexToIndex;
        this.index = src.index;
        this.firstLogicalVertex = src.firstLogicalVertex;
        this.bound = src.getRectBound();
        this.originInside = src.originInside;
        this.depth = src.depth();
    }

    public int depth() {
        return this.depth;
    }

    public void setDepth(int depth) {
        this.depth = depth;
    }

    public boolean isHole() {
        return (this.depth & 1) != 0;
    }

    public int sign() {
        return isHole() ? -1 : 1;
    }

    public int numVertices() {
        return this.numVertices;
    }

    public S2Point vertex(int i) {
        try {
            return this.vertices[i >= this.vertices.length ? i - this.vertices.length : i];
        } catch (ArrayIndexOutOfBoundsException e) {
            throw new IllegalStateException("Invalid vertex index");
        }
    }

    @Override // java.lang.Comparable
    public int compareTo(S2Loop other) {
        if (numVertices() != other.numVertices()) {
            return numVertices() - other.numVertices();
        }
        int maxVertices = numVertices();
        int iThis = this.firstLogicalVertex;
        int iOther = other.firstLogicalVertex;
        int i = 0;
        while (i < maxVertices) {
            int compare = vertex(iThis).compareTo(other.vertex(iOther));
            if (compare == 0) {
                i++;
                iThis++;
                iOther++;
            } else {
                return compare;
            }
        }
        return 0;
    }

    private void initFirstLogicalVertex() {
        int first = 0;
        for (int i = 1; i < this.numVertices; i++) {
            if (vertex(i).compareTo(vertex(first)) < 0) {
                first = i;
            }
        }
        this.firstLogicalVertex = first;
    }

    public boolean isNormalized() {
        return getArea() <= 6.283185307179596d;
    }

    public void normalize() {
        if (!isNormalized()) {
            invert();
        }
    }

    public void invert() {
        int last = numVertices() - 1;
        for (int i = (last - 1) / 2; i >= 0; i--) {
            S2Point t = this.vertices[i];
            this.vertices[i] = this.vertices[last - i];
            this.vertices[last - i] = t;
        }
        this.vertexToIndex = null;
        this.index = null;
        this.originInside = !this.originInside;
        if (this.bound.lat().lo() > -1.5707963267948966d && this.bound.lat().hi() < 1.5707963267948966d) {
            this.bound = S2LatLngRect.full();
        } else {
            initBound();
        }
        initFirstLogicalVertex();
    }

    private S2AreaCentroid getAreaCentroid(boolean doCentroid) {
        if (numVertices() >= 3) {
            S2Point origin = vertex(0);
            int axis = (origin.largestAbsComponent() + 1) % 3;
            double slightlyDisplaced = origin.get(axis) + 2.718281828459045E-10d;
            S2Point origin2 = S2Point.normalize(new S2Point(axis == 0 ? slightlyDisplaced : origin.x, axis == 1 ? slightlyDisplaced : origin.y, axis == 2 ? slightlyDisplaced : origin.z));
            double areaSum = 0.0d;
            S2Point centroidSum = new S2Point(0.0d, 0.0d, 0.0d);
            for (int i = 1; i <= numVertices(); i++) {
                areaSum += S2.signedArea(origin2, vertex(i - 1), vertex(i));
                if (doCentroid) {
                    S2Point trueCentroid = S2.trueCentroid(origin2, vertex(i - 1), vertex(i));
                    centroidSum = S2Point.add(centroidSum, trueCentroid);
                }
            }
            if (areaSum < 0.0d) {
                areaSum += 12.566370614359172d;
            }
            S2Point centroid = doCentroid ? centroidSum : null;
            return new S2AreaCentroid(areaSum, centroid);
        }
        return new S2AreaCentroid(0.0d, null);
    }

    public S2AreaCentroid getAreaAndCentroid() {
        return getAreaCentroid(true);
    }

    public double getArea() {
        return getAreaCentroid(false).getArea();
    }

    public S2Point getCentroid() {
        return getAreaCentroid(true).getCentroid();
    }

    public boolean contains(S2Loop b) {
        if (!this.bound.contains(b.getRectBound())) {
            return false;
        }
        if ((contains(b.vertex(0)) || findVertex(b.vertex(0)) >= 0) && checkEdgeCrossings(b, new S2EdgeUtil.WedgeContains()) > 0) {
            return (this.bound.union(b.getRectBound()).isFull() && b.contains(vertex(0)) && b.findVertex(vertex(0)) < 0) ? false : true;
        }
        return false;
    }

    public boolean intersects(S2Loop b) {
        if (!this.bound.intersects(b.getRectBound())) {
            return false;
        }
        if (b.getRectBound().lng().getLength() > this.bound.lng().getLength()) {
            return b.intersects(this);
        }
        if ((!contains(b.vertex(0)) || findVertex(b.vertex(0)) >= 0) && checkEdgeCrossings(b, new S2EdgeUtil.WedgeIntersects()) >= 0) {
            return b.getRectBound().contains(this.bound) && b.contains(vertex(0)) && b.findVertex(vertex(0)) < 0;
        }
        return true;
    }

    public boolean containsNested(S2Loop b) {
        if (!this.bound.contains(b.getRectBound())) {
            return false;
        }
        int m = findVertex(b.vertex(1));
        if (m < 0) {
            return contains(b.vertex(1));
        }
        return new S2EdgeUtil.WedgeContains().test(vertex(m + (-1)), vertex(m), vertex(m + 1), b.vertex(0), b.vertex(2)) > 0;
    }

    public int containsOrCrosses(S2Loop b) {
        if (!this.bound.intersects(b.getRectBound())) {
            return 0;
        }
        int result = checkEdgeCrossings(b, new S2EdgeUtil.WedgeContainsOrCrosses());
        if (result <= 0) {
            return result;
        }
        if (this.bound.contains(b.getRectBound())) {
            return (contains(b.vertex(0)) || findVertex(b.vertex(0)) >= 0) ? 1 : 0;
        }
        return 0;
    }

    boolean boundaryApproxEquals(S2Loop b, double maxError) {
        if (numVertices() != b.numVertices()) {
            return false;
        }
        int maxVertices = numVertices();
        int iThis = this.firstLogicalVertex;
        int iOther = b.firstLogicalVertex;
        int i = 0;
        while (i < maxVertices) {
            if (!S2.approxEquals(vertex(iThis), b.vertex(iOther), maxError)) {
                return false;
            }
            i++;
            iThis++;
            iOther++;
        }
        return true;
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public S2Cap getCapBound() {
        return this.bound.getCapBound();
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public S2LatLngRect getRectBound() {
        return this.bound;
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public boolean contains(S2Cell cell) {
        S2LatLngRect cellBound = cell.getRectBound();
        if (!this.bound.contains(cellBound)) {
            return false;
        }
        S2Loop cellLoop = new S2Loop(cell, cellBound);
        return contains(cellLoop);
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public boolean mayIntersect(S2Cell cell) {
        S2LatLngRect cellBound = cell.getRectBound();
        if (!this.bound.intersects(cellBound)) {
            return false;
        }
        return new S2Loop(cell, cellBound).intersects(this);
    }

    public boolean contains(S2Point p) {
        if (!this.bound.contains(p)) {
            return false;
        }
        boolean inside = this.originInside;
        S2Point origin = S2.origin();
        S2EdgeUtil.EdgeCrosser crosser = new S2EdgeUtil.EdgeCrosser(origin, p, this.vertices[this.numVertices - 1]);
        if (this.numVertices < 2000) {
            for (int i = 0; i < this.numVertices; i++) {
                inside ^= crosser.edgeOrVertexCrossing(this.vertices[i]);
            }
        } else {
            S2EdgeIndex.DataEdgeIterator it = getEdgeIterator(this.numVertices);
            int previousIndex = -2;
            it.getCandidates(origin, p);
            while (it.hasNext()) {
                int ai = it.index();
                if (previousIndex != ai - 1) {
                    crosser.restartAt(this.vertices[ai]);
                }
                previousIndex = ai;
                inside ^= crosser.edgeOrVertexCrossing(vertex(ai + 1));
                it.next();
            }
        }
        return inside;
    }

    public S1Angle getDistance(S2Point p) {
        S2Point normalized = S2Point.normalize(p);
        S1Angle minDistance = S1Angle.radians(3.141592653589793d);
        for (int i = 0; i < numVertices(); i++) {
            minDistance = S1Angle.min(minDistance, S2EdgeUtil.getDistance(normalized, vertex(i), vertex(i + 1)));
        }
        return minDistance;
    }

    private final S2EdgeIndex.DataEdgeIterator getEdgeIterator(int expectedQueries) {
        if (this.index == null) {
            this.index = new S2EdgeIndex() { // from class: vendor.vivoservices.x.com.google.common.geometry.S2Loop.1
                @Override // vendor.vivoservices.x.com.google.common.geometry.S2EdgeIndex
                protected int getNumEdges() {
                    return S2Loop.this.numVertices;
                }

                @Override // vendor.vivoservices.x.com.google.common.geometry.S2EdgeIndex
                protected S2Point edgeFrom(int index) {
                    return S2Loop.this.vertex(index);
                }

                @Override // vendor.vivoservices.x.com.google.common.geometry.S2EdgeIndex
                protected S2Point edgeTo(int index) {
                    return S2Loop.this.vertex(index + 1);
                }
            };
        }
        this.index.predictAdditionalCalls(expectedQueries);
        return new S2EdgeIndex.DataEdgeIterator(this.index);
    }

    public boolean isValid() {
        HashMap<S2Point, Integer> vmap;
        int i;
        int i2 = 0;
        if (this.numVertices < 3) {
            log.info("Degenerate loop");
            return false;
        }
        for (int i3 = 0; i3 < this.numVertices; i3++) {
            if (!S2.isUnitLength(vertex(i3))) {
                log.info("Vertex " + i3 + " is not unit length");
                return false;
            }
        }
        HashMap<S2Point, Integer> vmap2 = Maps.newHashMap();
        for (int i4 = 0; i4 < this.numVertices; i4++) {
            Integer previousVertexIndex = vmap2.put(vertex(i4), Integer.valueOf(i4));
            if (previousVertexIndex != null) {
                log.info("Duplicate vertices: " + previousVertexIndex + " and " + i4);
                return false;
            }
        }
        S2EdgeIndex.DataEdgeIterator it = getEdgeIterator(this.numVertices);
        int a1 = 0;
        while (a1 < this.numVertices) {
            int a2 = (a1 + 1) % this.numVertices;
            S2EdgeUtil.EdgeCrosser crosser = new S2EdgeUtil.EdgeCrosser(vertex(a1), vertex(a2), vertex(i2));
            int previousIndex = -2;
            it.getCandidates(vertex(a1), vertex(a2));
            while (it.hasNext()) {
                int b1 = it.index();
                int b2 = (b1 + 1) % this.numVertices;
                if (a1 != b2 && a2 != b1 && a1 != b1) {
                    double abc = S2.angle(vertex(a1), vertex(a2), vertex(b1));
                    int i5 = (S2.approxEquals(abc, 0.0d, 1.0E-15d) || S2.approxEquals(abc, 3.141592653589793d, 1.0E-15d)) ? 1 : i2;
                    vmap = vmap2;
                    double abd = S2.angle(vertex(a1), vertex(a2), vertex(b2));
                    boolean abdNearlyLinear = S2.approxEquals(abd, 0.0d, 1.0E-15d) || S2.approxEquals(abd, 3.141592653589793d, 1.0E-15d);
                    if (i5 != 0 && abdNearlyLinear) {
                        i = 0;
                    } else {
                        if (previousIndex != b1) {
                            crosser.restartAt(vertex(b1));
                        }
                        boolean crosses = crosser.robustCrossing(vertex(b2)) > 0;
                        if (!crosses) {
                            i = 0;
                            previousIndex = b2;
                        } else {
                            log.info("Edges " + a1 + " and " + b1 + " cross");
                            log.info(String.format("Edge locations in degrees: %s-%s and %s-%s", new S2LatLng(vertex(a1)).toStringDegrees(), new S2LatLng(vertex(a2)).toStringDegrees(), new S2LatLng(vertex(b1)).toStringDegrees(), new S2LatLng(vertex(b2)).toStringDegrees()));
                            return false;
                        }
                    }
                } else {
                    vmap = vmap2;
                    i = i2;
                }
                it.next();
                i2 = i;
                vmap2 = vmap;
            }
            a1++;
            vmap2 = vmap2;
        }
        return true;
    }

    public static boolean isValid(List<S2Point> vertices) {
        return new S2Loop(vertices).isValid();
    }

    public String toString() {
        StringBuilder builder = new StringBuilder("S2Loop, ");
        builder.append(this.vertices.length).append(" points. [");
        for (S2Point v : this.vertices) {
            builder.append(v.toString()).append(" ");
        }
        builder.append("]");
        return builder.toString();
    }

    private void initOrigin() {
        Preconditions.checkState(this.bound.contains(vertex(1)));
        this.originInside = false;
        boolean v1Inside = S2.orderedCCW(S2.ortho(vertex(1)), vertex(0), vertex(2), vertex(1));
        if (v1Inside != contains(vertex(1))) {
            this.originInside = true;
        }
    }

    private void initBound() {
        S2EdgeUtil.RectBounder bounder = new S2EdgeUtil.RectBounder();
        for (int i = 0; i <= numVertices(); i++) {
            bounder.addPoint(vertex(i));
        }
        S2LatLngRect b = bounder.getBound();
        this.bound = S2LatLngRect.full();
        if (contains(new S2Point(0.0d, 0.0d, 1.0d))) {
            b = new S2LatLngRect(new R1Interval(b.lat().lo(), 1.5707963267948966d), S1Interval.full());
        }
        if (b.lng().isFull() && contains(new S2Point(0.0d, 0.0d, -1.0d))) {
            b = new S2LatLngRect(new R1Interval(-1.5707963267948966d, b.lat().hi()), b.lng());
        }
        this.bound = b;
    }

    private int findVertex(S2Point p) {
        if (this.vertexToIndex == null) {
            this.vertexToIndex = new HashMap();
            for (int i = 1; i <= this.numVertices; i++) {
                this.vertexToIndex.put(vertex(i), Integer.valueOf(i));
            }
        }
        Integer index = this.vertexToIndex.get(p);
        if (index == null) {
            return -1;
        }
        return index.intValue();
    }

    private int checkEdgeCrossings(S2Loop b, S2EdgeUtil.WedgeRelation relation) {
        S2EdgeIndex.DataEdgeIterator it = getEdgeIterator(b.numVertices);
        int result = 1;
        for (int j = 0; j < b.numVertices(); j++) {
            S2EdgeUtil.EdgeCrosser crosser = new S2EdgeUtil.EdgeCrosser(b.vertex(j), b.vertex(j + 1), vertex(0));
            int previousIndex = -2;
            it.getCandidates(b.vertex(j), b.vertex(j + 1));
            while (it.hasNext()) {
                int i = it.index();
                if (previousIndex != i - 1) {
                    crosser.restartAt(vertex(i));
                }
                previousIndex = i;
                int crossing = crosser.robustCrossing(vertex(i + 1));
                if (crossing >= 0) {
                    if (crossing <= 0) {
                        if (vertex(i + 1).equals(b.vertex(j + 1)) && (result = Math.min(result, relation.test(vertex(i), vertex(i + 1), vertex(i + 2), b.vertex(j), b.vertex(j + 2)))) < 0) {
                            return result;
                        }
                    } else {
                        return -1;
                    }
                }
                it.next();
            }
        }
        return result;
    }
}
