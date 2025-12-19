package vendor.vivoservices.x.com.google.common.geometry;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import vendor.vivoservices.x.com.google.common.base.Preconditions;
import vendor.vivoservices.x.com.google.common.collect.HashMultiset;
import vendor.vivoservices.x.com.google.common.collect.Lists;
import vendor.vivoservices.x.com.google.common.collect.Maps;
import vendor.vivoservices.x.com.google.common.collect.Multiset;
import vendor.vivoservices.x.com.google.common.collect.TreeMultimap;
import vendor.vivoservices.x.com.google.common.geometry.S2EdgeIndex;
import vendor.vivoservices.x.com.google.common.geometry.S2EdgeUtil;
import vendor.vivoservices.x.com.google.common.geometry.S2PolygonBuilder;

/* loaded from: classes2.dex */
public final class S2Polygon implements S2Region, Comparable<S2Polygon> {
    private static final Logger log = Logger.getLogger(S2Polygon.class.getCanonicalName());
    private S2LatLngRect bound;
    private boolean hasHoles;
    private List<S2Loop> loops;
    private int numVertices;

    public S2Polygon() {
        this.loops = Lists.newArrayList();
        this.bound = S2LatLngRect.empty();
        this.hasHoles = false;
        this.numVertices = 0;
    }

    public S2Polygon(List<S2Loop> loops) {
        this.loops = Lists.newArrayList();
        this.bound = S2LatLngRect.empty();
        init(loops);
    }

    public S2Polygon(S2Loop loop) {
        this.loops = Lists.newArrayList();
        this.bound = loop.getRectBound();
        this.hasHoles = false;
        this.numVertices = loop.numVertices();
        this.loops.add(loop);
    }

    public S2Polygon(S2Polygon src) {
        this.loops = Lists.newArrayList();
        this.bound = src.getRectBound();
        this.hasHoles = src.hasHoles;
        this.numVertices = src.numVertices;
        for (int i = 0; i < src.numLoops(); i++) {
            this.loops.add(new S2Loop(src.loop(i)));
        }
    }

    @Override // java.lang.Comparable
    public int compareTo(S2Polygon other) {
        if (numLoops() != other.numLoops()) {
            return numLoops() - other.numLoops();
        }
        for (int i = 0; i < numLoops(); i++) {
            int compare = this.loops.get(i).compareTo(other.loops.get(i));
            if (compare != 0) {
                return compare;
            }
        }
        return 0;
    }

    public void init(List<S2Loop> loops) {
        Map<S2Loop, List<S2Loop>> loopMap = Maps.newHashMap();
        loopMap.put(null, Lists.newArrayList());
        for (S2Loop loop : loops) {
            insertLoop(loop, null, loopMap);
            this.numVertices += loop.numVertices();
        }
        loops.clear();
        sortValueLoops(loopMap);
        initLoop(null, -1, loopMap);
        this.hasHoles = false;
        this.bound = S2LatLngRect.empty();
        for (int i = 0; i < numLoops(); i++) {
            if (loop(i).sign() < 0) {
                this.hasHoles = true;
            } else {
                this.bound = this.bound.union(loop(i).getRectBound());
            }
        }
    }

    public void release(List<S2Loop> loops) {
        loops.addAll(this.loops);
        this.loops.clear();
        this.bound = S2LatLngRect.empty();
        this.hasHoles = false;
        this.numVertices = 0;
    }

    public static boolean isValid(List<S2Loop> loops) {
        if (loops.size() > 1) {
            Map<UndirectedEdge, LoopVertexIndexPair> edges = Maps.newHashMap();
            for (int i = 0; i < loops.size(); i++) {
                S2Loop lp = loops.get(i);
                for (int j = 0; j < lp.numVertices(); j++) {
                    UndirectedEdge key = new UndirectedEdge(lp.vertex(j), lp.vertex(j + 1));
                    LoopVertexIndexPair value = new LoopVertexIndexPair(i, j);
                    if (edges.containsKey(key)) {
                        LoopVertexIndexPair other = edges.get(key);
                        log.info("Duplicate edge: loop " + i + ", edge " + j + " and loop " + other.getLoopIndex() + ", edge " + other.getVertexIndex());
                        return false;
                    }
                    edges.put(key, value);
                }
            }
        }
        for (int i2 = 0; i2 < loops.size(); i2++) {
            if (!loops.get(i2).isNormalized()) {
                log.info("Loop " + i2 + " encloses more than half the sphere");
                return false;
            }
            for (int j2 = i2 + 1; j2 < loops.size(); j2++) {
                if (loops.get(i2).containsOrCrosses(loops.get(j2)) < 0) {
                    log.info("Loop " + i2 + " crosses loop " + j2);
                    return false;
                }
            }
        }
        return true;
    }

    public int numLoops() {
        return this.loops.size();
    }

    public S2Loop loop(int k) {
        return this.loops.get(k);
    }

    public int getParent(int k) {
        int depth = loop(k).depth();
        if (depth == 0) {
            return -1;
        }
        do {
            k--;
            if (k < 0) {
                break;
            }
        } while (loop(k).depth() >= depth);
        return k;
    }

    public int getLastDescendant(int k) {
        if (k < 0) {
            return numLoops() - 1;
        }
        int depth = loop(k).depth();
        do {
            k++;
            if (k >= numLoops()) {
                break;
            }
        } while (loop(k).depth() > depth);
        return k - 1;
    }

    private S2AreaCentroid getAreaCentroid(boolean z) {
        double d;
        S2Polygon s2Polygon = this;
        double d2 = 0.0d;
        S2Point s2Point = new S2Point(0.0d, 0.0d, 0.0d);
        int i = 0;
        while (true) {
            if (i >= numLoops()) {
                break;
            }
            S2AreaCentroid areaAndCentroid = z ? s2Polygon.loop(i).getAreaAndCentroid() : null;
            double area = z ? areaAndCentroid.getArea() : s2Polygon.loop(i).getArea();
            int iSign = s2Polygon.loop(i).sign();
            double d3 = d2 + (iSign * area);
            if (!z) {
                d = d3;
            } else {
                S2Point centroid = areaAndCentroid.getCentroid();
                d = d3;
                s2Point = new S2Point(s2Point.x + (iSign * centroid.x), s2Point.y + (iSign * centroid.y), s2Point.z + (iSign * centroid.z));
            }
            i++;
            s2Polygon = this;
            d2 = d;
        }
        return new S2AreaCentroid(d2, z ? s2Point : null);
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

    public S1Angle getDistance(S2Point p) {
        if (contains(p)) {
            return S1Angle.radians(0.0d);
        }
        S1Angle minDistance = S1Angle.radians(3.141592653589793d);
        for (int i = 0; i < numLoops(); i++) {
            minDistance = S1Angle.min(minDistance, loop(i).getDistance(p));
        }
        return minDistance;
    }

    public boolean contains(S2Polygon b) {
        if (numLoops() == 1 && b.numLoops() == 1) {
            return loop(0).contains(b.loop(0));
        }
        if (!this.bound.contains(b.getRectBound()) && !this.bound.lng().union(b.getRectBound().lng()).isFull()) {
            return false;
        }
        if (this.hasHoles || b.hasHoles) {
            return containsAllShells(b) && b.excludesAllHoles(this);
        }
        for (int j = 0; j < b.numLoops(); j++) {
            if (!anyLoopContains(b.loop(j))) {
                return false;
            }
        }
        return true;
    }

    public boolean intersects(S2Polygon b) {
        if (numLoops() == 1 && b.numLoops() == 1) {
            return loop(0).intersects(b.loop(0));
        }
        if (!this.bound.intersects(b.getRectBound())) {
            return false;
        }
        if (this.hasHoles || b.hasHoles) {
            return intersectsAnyShell(b) || b.intersectsAnyShell(this);
        }
        for (int i = 0; i < numLoops(); i++) {
            for (int j = 0; j < b.numLoops(); j++) {
                if (loop(i).intersects(b.loop(j))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static abstract class S2LoopSequenceIndex extends S2EdgeIndex {
        private final int[] indexToLoop;
        private final int[] loopToFirstIndex;

        public abstract S2Edge edgeFromTo(int i);

        public S2LoopSequenceIndex(int[] numVertices) {
            int totalEdges = 0;
            for (int edges : numVertices) {
                totalEdges += edges;
            }
            this.indexToLoop = new int[totalEdges];
            this.loopToFirstIndex = new int[numVertices.length];
            int totalEdges2 = 0;
            for (int j = 0; j < numVertices.length; j++) {
                this.loopToFirstIndex[j] = totalEdges2;
                for (int i = 0; i < numVertices[j]; i++) {
                    this.indexToLoop[totalEdges2] = j;
                    totalEdges2++;
                }
            }
        }

        public final LoopVertexIndexPair decodeIndex(int index) {
            int loopIndex = this.indexToLoop[index];
            int vertexInLoop = index - this.loopToFirstIndex[loopIndex];
            return new LoopVertexIndexPair(loopIndex, vertexInLoop);
        }

        @Override // vendor.vivoservices.x.com.google.common.geometry.S2EdgeIndex
        public final int getNumEdges() {
            return this.indexToLoop.length;
        }

        @Override // vendor.vivoservices.x.com.google.common.geometry.S2EdgeIndex
        public S2Point edgeFrom(int index) {
            S2Edge fromTo = edgeFromTo(index);
            S2Point from = fromTo.getStart();
            return from;
        }

        @Override // vendor.vivoservices.x.com.google.common.geometry.S2EdgeIndex
        protected S2Point edgeTo(int index) {
            S2Edge fromTo = edgeFromTo(index);
            S2Point to = fromTo.getEnd();
            return to;
        }
    }

    private static final class S2PolygonIndex extends S2LoopSequenceIndex {
        private final S2Polygon poly;
        private final boolean reverse;

        private static int[] getVertices(S2Polygon poly) {
            int[] vertices = new int[poly.numLoops()];
            for (int i = 0; i < vertices.length; i++) {
                vertices[i] = poly.loop(i).numVertices();
            }
            return vertices;
        }

        public S2PolygonIndex(S2Polygon poly, boolean reverse) {
            super(getVertices(poly));
            this.poly = poly;
            this.reverse = reverse;
        }

        @Override // vendor.vivoservices.x.com.google.common.geometry.S2Polygon.S2LoopSequenceIndex
        public S2Edge edgeFromTo(int index) {
            int fromIndex;
            int toIndex;
            LoopVertexIndexPair indices = decodeIndex(index);
            int loopIndex = indices.getLoopIndex();
            int vertexInLoop = indices.getVertexIndex();
            S2Loop loop = this.poly.loop(loopIndex);
            if (loop.isHole() ^ this.reverse) {
                fromIndex = (loop.numVertices() - 1) - vertexInLoop;
                toIndex = ((loop.numVertices() * 2) - 2) - vertexInLoop;
            } else {
                fromIndex = vertexInLoop;
                toIndex = vertexInLoop + 1;
            }
            S2Point from = loop.vertex(fromIndex);
            S2Point to = loop.vertex(toIndex);
            return new S2Edge(from, to);
        }
    }

    private static void addIntersection(S2Point a0, S2Point a1, S2Point b0, S2Point b1, boolean addSharedEdges, int crossing, List<ParametrizedS2Point> intersections) {
        if (crossing > 0) {
            S2Point x = S2EdgeUtil.getIntersection(a0, a1, b0, b1);
            intersections.add(new ParametrizedS2Point(S2EdgeUtil.getDistanceFraction(x, a0, a1), x));
        } else if (S2EdgeUtil.vertexCrossing(a0, a1, b0, b1)) {
            double t = (a0 == b0 || a0 == b1) ? 0.0d : 1.0d;
            if (!addSharedEdges && a1 == b1) {
                t = 1.0d;
            }
            intersections.add(new ParametrizedS2Point(t, t == 0.0d ? a0 : a1));
        }
    }

    private static void clipEdge(S2Point a0, S2Point a1, S2LoopSequenceIndex bIndex, boolean addSharedEdges, List<ParametrizedS2Point> intersections) {
        S2EdgeIndex.DataEdgeIterator it = new S2EdgeIndex.DataEdgeIterator(bIndex);
        it.getCandidates(a0, a1);
        S2EdgeUtil.EdgeCrosser crosser = new S2EdgeUtil.EdgeCrosser(a0, a1, a0);
        S2Point to = null;
        while (it.hasNext()) {
            S2Point previousTo = to;
            S2Edge fromTo = bIndex.edgeFromTo(it.index());
            S2Point from = fromTo.getStart();
            S2Point to2 = fromTo.getEnd();
            if (previousTo != from) {
                crosser.restartAt(from);
            }
            int crossing = crosser.robustCrossing(to2);
            if (crossing >= 0) {
                addIntersection(a0, a1, from, to2, addSharedEdges, crossing, intersections);
            }
            it.next();
            to = to2;
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    private static void clipBoundary(S2Polygon a, boolean reverseA, S2Polygon b, boolean reverseB, boolean invertB, boolean addSharedEdges, S2PolygonBuilder builder) {
        S2PolygonIndex bIndex;
        S2Polygon s2Polygon = b;
        S2PolygonIndex bIndex2 = new S2PolygonIndex(s2Polygon, reverseB);
        bIndex2.predictAdditionalCalls(a.getNumVertices());
        List<ParametrizedS2Point> intersections = Lists.newArrayList();
        for (S2Loop aLoop : a.loops) {
            int n = aLoop.numVertices();
            boolean z = 1;
            int dir = aLoop.isHole() ^ reverseA ? -1 : 1;
            boolean inside = s2Polygon.contains(aLoop.vertex(0)) ^ invertB;
            int j = dir > 0 ? 0 : n;
            while (n > 0) {
                S2Point a0 = aLoop.vertex(j);
                S2Point a1 = aLoop.vertex(j + dir);
                intersections.clear();
                clipEdge(a0, a1, bIndex2, addSharedEdges, intersections);
                if (!inside) {
                    bIndex = bIndex2;
                } else {
                    bIndex = bIndex2;
                    intersections.add(new ParametrizedS2Point(0.0d, a0));
                }
                inside = (intersections.size() & z) == z ? z : false;
                if (inside) {
                    intersections.add(new ParametrizedS2Point(1.0d, a1));
                }
                Collections.sort(intersections);
                int i = 1;
                for (int size = intersections.size(); i < size; size = size) {
                    builder.addEdge(intersections.get(i - 1).getPoint(), intersections.get(i).getPoint());
                    i += 2;
                }
                n--;
                j += dir;
                bIndex2 = bIndex;
                z = 1;
            }
            s2Polygon = b;
        }
    }

    public int getNumVertices() {
        return this.numVertices;
    }

    public void initToIntersection(S2Polygon a, S2Polygon b) {
        initToIntersectionSloppy(a, b, S2EdgeUtil.DEFAULT_INTERSECTION_TOLERANCE);
    }

    public void initToIntersectionSloppy(S2Polygon a, S2Polygon b, S1Angle vertexMergeRadius) {
        Preconditions.checkState(numLoops() == 0);
        if (!a.bound.intersects(b.bound)) {
            return;
        }
        S2PolygonBuilder.Options options = S2PolygonBuilder.Options.DIRECTED_XOR;
        options.setMergeDistance(vertexMergeRadius);
        S2PolygonBuilder builder = new S2PolygonBuilder(options);
        clipBoundary(a, false, b, false, false, true, builder);
        clipBoundary(b, false, a, false, false, false, builder);
        if (!builder.assemblePolygon(this, null)) {
            log.severe("Bad directed edges");
        }
    }

    public void initToUnion(S2Polygon a, S2Polygon b) {
        initToUnionSloppy(a, b, S2EdgeUtil.DEFAULT_INTERSECTION_TOLERANCE);
    }

    public void initToUnionSloppy(S2Polygon a, S2Polygon b, S1Angle vertexMergeRadius) {
        Preconditions.checkState(numLoops() == 0);
        S2PolygonBuilder.Options options = S2PolygonBuilder.Options.DIRECTED_XOR;
        options.setMergeDistance(vertexMergeRadius);
        S2PolygonBuilder builder = new S2PolygonBuilder(options);
        clipBoundary(a, false, b, false, true, true, builder);
        clipBoundary(b, false, a, false, true, false, builder);
        if (!builder.assemblePolygon(this, null)) {
            log.severe("Bad directed edges");
        }
    }

    public static S2Polygon destructiveUnion(List<S2Polygon> polygons) {
        return destructiveUnionSloppy(polygons, S2EdgeUtil.DEFAULT_INTERSECTION_TOLERANCE);
    }

    public static S2Polygon destructiveUnionSloppy(List<S2Polygon> polygons, S1Angle vertexMergeRadius) {
        TreeMultimap<Integer, S2Polygon> queue = TreeMultimap.create();
        for (S2Polygon polygon : polygons) {
            queue.put(Integer.valueOf(polygon.getNumVertices()), polygon);
        }
        polygons.clear();
        Set<Map.Entry<Integer, S2Polygon>> queueSet = queue.entries();
        while (queueSet.size() > 1) {
            queueSet = queue.entries();
            Iterator<Map.Entry<Integer, S2Polygon>> smallestIter = queueSet.iterator();
            Map.Entry<Integer, S2Polygon> smallest = smallestIter.next();
            int aSize = smallest.getKey().intValue();
            S2Polygon aPolygon = smallest.getValue();
            smallestIter.remove();
            Map.Entry<Integer, S2Polygon> smallest2 = smallestIter.next();
            int bSize = smallest2.getKey().intValue();
            S2Polygon bPolygon = smallest2.getValue();
            smallestIter.remove();
            S2Polygon unionPolygon = new S2Polygon();
            unionPolygon.initToUnionSloppy(aPolygon, bPolygon, vertexMergeRadius);
            int unionSize = aSize + bSize;
            queue.put(Integer.valueOf(unionSize), unionPolygon);
        }
        if (queue.isEmpty()) {
            return new S2Polygon();
        }
        return queue.get((TreeMultimap<Integer, S2Polygon>) queue.asMap().firstKey()).first();
    }

    public boolean isNormalized() {
        Multiset<S2Point> vertices = HashMultiset.create();
        S2Loop lastParent = null;
        for (int i = 0; i < numLoops(); i++) {
            S2Loop child = loop(i);
            if (child.depth() != 0) {
                S2Loop parent = loop(getParent(i));
                if (parent != lastParent) {
                    vertices.clear();
                    for (int j = 0; j < parent.numVertices(); j++) {
                        vertices.add(parent.vertex(j));
                    }
                    lastParent = parent;
                }
                int count = 0;
                for (int j2 = 0; j2 < child.numVertices(); j2++) {
                    if (vertices.count(child.vertex(j2)) > 0) {
                        count++;
                    }
                }
                if (count > 1) {
                    return false;
                }
            }
        }
        return true;
    }

    boolean boundaryApproxEquals(S2Polygon b, double maxError) {
        if (numLoops() != b.numLoops()) {
            log.severe("!= loops: " + Integer.toString(numLoops()) + " vs. " + Integer.toString(b.numLoops()));
            return false;
        }
        for (int i = 0; i < numLoops(); i++) {
            S2Loop aLoop = loop(i);
            boolean success = false;
            int j = 0;
            while (true) {
                if (j >= numLoops()) {
                    break;
                }
                S2Loop bLoop = b.loop(j);
                if (bLoop.depth() != aLoop.depth() || !bLoop.boundaryApproxEquals(aLoop, maxError)) {
                    j++;
                } else {
                    success = true;
                    break;
                }
            }
            if (!success) {
                return false;
            }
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
        if (numLoops() == 1) {
            return loop(0).contains(cell);
        }
        S2LatLngRect cellBound = cell.getRectBound();
        if (!this.bound.contains(cellBound)) {
            return false;
        }
        S2Loop cellLoop = new S2Loop(cell, cellBound);
        S2Polygon cellPoly = new S2Polygon(cellLoop);
        return contains(cellPoly);
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public boolean mayIntersect(S2Cell cell) {
        if (numLoops() == 1) {
            return loop(0).mayIntersect(cell);
        }
        S2LatLngRect cellBound = cell.getRectBound();
        if (!this.bound.intersects(cellBound)) {
            return false;
        }
        S2Loop cellLoop = new S2Loop(cell, cellBound);
        S2Polygon cellPoly = new S2Polygon(cellLoop);
        return intersects(cellPoly);
    }

    public boolean contains(S2Point p) {
        if (numLoops() == 1) {
            return loop(0).contains(p);
        }
        if (!this.bound.contains(p)) {
            return false;
        }
        boolean inside = false;
        for (int i = 0; i < numLoops() && (!((inside = inside ^ loop(i).contains(p))) || this.hasHoles); i++) {
        }
        return inside;
    }

    private static void sortValueLoops(Map<S2Loop, List<S2Loop>> loopMap) {
        for (S2Loop key : loopMap.keySet()) {
            Collections.sort(loopMap.get(key));
        }
    }

    private static void insertLoop(S2Loop newLoop, S2Loop parent, Map<S2Loop, List<S2Loop>> loopMap) {
        List<S2Loop> children = loopMap.get(parent);
        if (children == null) {
            children = Lists.newArrayList();
            loopMap.put(parent, children);
        }
        for (S2Loop child : children) {
            if (child.containsNested(newLoop)) {
                insertLoop(newLoop, child, loopMap);
                return;
            }
        }
        List<S2Loop> newChildren = loopMap.get(newLoop);
        int i = 0;
        while (i < children.size()) {
            S2Loop child2 = children.get(i);
            if (newLoop.containsNested(child2)) {
                if (newChildren == null) {
                    newChildren = Lists.newArrayList();
                    loopMap.put(newLoop, newChildren);
                }
                newChildren.add(child2);
                children.remove(i);
            } else {
                i++;
            }
        }
        children.add(newLoop);
    }

    private void initLoop(S2Loop loop, int depth, Map<S2Loop, List<S2Loop>> loopMap) {
        if (loop != null) {
            loop.setDepth(depth);
            this.loops.add(loop);
        }
        List<S2Loop> children = loopMap.get(loop);
        if (children != null) {
            for (S2Loop child : children) {
                initLoop(child, depth + 1, loopMap);
            }
        }
    }

    private int containsOrCrosses(S2Loop b) {
        int i = 0;
        for (int i2 = 0; i2 < numLoops(); i2++) {
            int result = loop(i2).containsOrCrosses(b);
            if (result < 0) {
                return -1;
            }
            if (result > 0) {
                i ^= 1;
            }
        }
        return i;
    }

    private boolean anyLoopContains(S2Loop b) {
        for (int i = 0; i < numLoops(); i++) {
            if (loop(i).contains(b)) {
                return true;
            }
        }
        return false;
    }

    private boolean containsAllShells(S2Polygon b) {
        for (int j = 0; j < b.numLoops(); j++) {
            if (b.loop(j).sign() >= 0 && containsOrCrosses(b.loop(j)) <= 0) {
                return false;
            }
        }
        return true;
    }

    private boolean excludesAllHoles(S2Polygon b) {
        for (int j = 0; j < b.numLoops(); j++) {
            if (b.loop(j).sign() <= 0 && containsOrCrosses(b.loop(j)) != 0) {
                return false;
            }
        }
        return true;
    }

    private boolean intersectsAnyShell(S2Polygon b) {
        for (int j = 0; j < b.numLoops(); j++) {
            if (b.loop(j).sign() >= 0 && containsOrCrosses(b.loop(j)) != 0) {
                return true;
            }
        }
        return false;
    }

    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Polygon: (").append(numLoops()).append(") loops:\n");
        for (int i = 0; i < numLoops(); i++) {
            S2Loop s2Loop = loop(i);
            sb.append("loop <\n");
            for (int v = 0; v < s2Loop.numVertices(); v++) {
                S2Point s2Point = s2Loop.vertex(v);
                sb.append(s2Point.toDegreesString());
                sb.append("\n");
            }
            sb.append(">\n");
        }
        return sb.toString();
    }

    private static final class UndirectedEdge {
        private final S2Point a;
        private final S2Point b;

        public UndirectedEdge(S2Point start, S2Point end) {
            this.a = start;
            this.b = end;
        }

        public S2Point getStart() {
            return this.a;
        }

        public S2Point getEnd() {
            return this.b;
        }

        public String toString() {
            return String.format("Edge: (%s <-> %s)\n   or [%s <-> %s]", this.a.toDegreesString(), this.b.toDegreesString(), this.a, this.b);
        }

        public boolean equals(Object o) {
            if (o == null || !(o instanceof UndirectedEdge)) {
                return false;
            }
            UndirectedEdge other = (UndirectedEdge) o;
            return (getStart().equals(other.getStart()) && getEnd().equals(other.getEnd())) || (getStart().equals(other.getEnd()) && getEnd().equals(other.getStart()));
        }

        public int hashCode() {
            return getStart().hashCode() + getEnd().hashCode();
        }
    }

    private static final class LoopVertexIndexPair {
        private final int loopIndex;
        private final int vertexIndex;

        public LoopVertexIndexPair(int loopIndex, int vertexIndex) {
            this.loopIndex = loopIndex;
            this.vertexIndex = vertexIndex;
        }

        public int getLoopIndex() {
            return this.loopIndex;
        }

        public int getVertexIndex() {
            return this.vertexIndex;
        }
    }

    private static final class ParametrizedS2Point implements Comparable<ParametrizedS2Point> {
        private final S2Point point;
        private final double time;

        public ParametrizedS2Point(double time, S2Point point) {
            this.time = time;
            this.point = point;
        }

        public double getTime() {
            return this.time;
        }

        public S2Point getPoint() {
            return this.point;
        }

        @Override // java.lang.Comparable
        public int compareTo(ParametrizedS2Point o) {
            int compareTime = Double.compare(this.time, o.time);
            if (compareTime != 0) {
                return compareTime;
            }
            return this.point.compareTo(o.point);
        }
    }
}
