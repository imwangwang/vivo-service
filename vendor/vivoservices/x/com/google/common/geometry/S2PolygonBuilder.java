package vendor.vivoservices.x.com.google.common.geometry;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Stack;
import java.util.logging.Logger;
import vendor.vivoservices.x.com.google.common.collect.ForwardingMultimap;
import vendor.vivoservices.x.com.google.common.collect.HashMultimap;
import vendor.vivoservices.x.com.google.common.collect.HashMultiset;
import vendor.vivoservices.x.com.google.common.collect.Lists;
import vendor.vivoservices.x.com.google.common.collect.Maps;
import vendor.vivoservices.x.com.google.common.collect.Multimap;
import vendor.vivoservices.x.com.google.common.collect.Multiset;

/* loaded from: classes2.dex */
public class S2PolygonBuilder {
    private static final Logger log = Logger.getLogger(S2PolygonBuilder.class.getCanonicalName());
    private Map<S2Point, Multiset<S2Point>> edges;
    private Options options;

    public S2PolygonBuilder() {
        this(Options.DIRECTED_XOR);
    }

    public S2PolygonBuilder(Options options) {
        this.options = options;
        this.edges = Maps.newHashMap();
    }

    public enum Options {
        DIRECTED_XOR(false, true),
        UNDIRECTED_XOR(true, true),
        UNDIRECTED_UNION(true, false),
        DIRECTED_UNION(false, false);

        private boolean undirectedEdges;
        private boolean xorEdges;
        private boolean validate = false;
        private S1Angle mergeDistance = S1Angle.radians(0.0d);

        Options(boolean undirectedEdges, boolean xorEdges) {
            this.undirectedEdges = undirectedEdges;
            this.xorEdges = xorEdges;
        }

        public boolean getUndirectedEdges() {
            return this.undirectedEdges;
        }

        public boolean getXorEdges() {
            return this.xorEdges;
        }

        public boolean getValidate() {
            return this.validate;
        }

        public S1Angle getMergeDistance() {
            return this.mergeDistance;
        }

        public void setValidate(boolean validate) {
            this.validate = validate;
        }

        public void setMergeDistance(S1Angle mergeDistance) {
            this.mergeDistance = mergeDistance;
        }

        void setUndirectedEdges(boolean undirectedEdges) {
            this.undirectedEdges = undirectedEdges;
        }

        void setXorEdges(boolean xorEdges) {
            this.xorEdges = xorEdges;
        }
    }

    public Options options() {
        return this.options;
    }

    public void addEdge(S2Point v0, S2Point v1) {
        Multiset<S2Point> candidates;
        if (v0.equals(v1)) {
            return;
        }
        if (this.options.getXorEdges() && (candidates = this.edges.get(v1)) != null && candidates.count(v0) > 0) {
            eraseEdge(v1, v0);
            return;
        }
        if (this.edges.get(v0) == null) {
            this.edges.put(v0, HashMultiset.create());
        }
        this.edges.get(v0).add(v1);
        if (this.options.getUndirectedEdges()) {
            if (this.edges.get(v1) == null) {
                this.edges.put(v1, HashMultiset.create());
            }
            this.edges.get(v1).add(v0);
        }
    }

    public void addLoop(S2Loop loop) {
        int sign = loop.sign();
        for (int i = loop.numVertices(); i > 0; i--) {
            addEdge(loop.vertex(i), loop.vertex(i + sign));
        }
    }

    public void addPolygon(S2Polygon polygon) {
        for (int i = 0; i < polygon.numLoops(); i++) {
            addLoop(polygon.loop(i));
        }
    }

    public boolean assembleLoops(List<S2Loop> loops, List<S2Edge> unusedEdges) {
        if (this.options.getMergeDistance().radians() > 0.0d) {
            mergeVertices();
        }
        List<S2Edge> dummyUnusedEdges = Lists.newArrayList();
        if (unusedEdges == null) {
            unusedEdges = dummyUnusedEdges;
        }
        unusedEdges.clear();
        while (!this.edges.isEmpty()) {
            Map.Entry<S2Point, Multiset<S2Point>> edge = this.edges.entrySet().iterator().next();
            S2Point v0 = edge.getKey();
            S2Point v1 = edge.getValue().iterator().next();
            S2Loop loop = assembleLoop(v0, v1, unusedEdges);
            if (loop != null) {
                while (this.options.getUndirectedEdges() && !loop.isNormalized()) {
                    loop = assembleLoop(loop.vertex(1), loop.vertex(0), unusedEdges);
                }
                loops.add(loop);
                eraseLoop(loop, loop.numVertices());
            }
        }
        return unusedEdges.isEmpty();
    }

    public boolean assemblePolygon(S2Polygon polygon, List<S2Edge> unusedEdges) {
        List<S2Loop> loops = Lists.newArrayList();
        boolean success = assembleLoops(loops, unusedEdges);
        if (!this.options.getUndirectedEdges()) {
            for (int i = 0; i < loops.size(); i++) {
                loops.get(i).normalize();
            }
        }
        if (this.options.getValidate() && !S2Polygon.isValid(loops)) {
            if (unusedEdges != null) {
                for (S2Loop loop : loops) {
                    rejectLoop(loop, loop.numVertices(), unusedEdges);
                }
                return false;
            }
            return false;
        }
        polygon.init(loops);
        return success;
    }

    public S2Polygon assemblePolygon() {
        S2Polygon polygon = new S2Polygon();
        List<S2Edge> unusedEdges = Lists.newArrayList();
        assemblePolygon(polygon, unusedEdges);
        return polygon;
    }

    protected void dumpEdges(S2Point v0) {
        log.info(v0.toString());
        Multiset<S2Point> vset = this.edges.get(v0);
        if (vset != null) {
            for (S2Point v : vset) {
                log.info("    " + v.toString());
            }
        }
    }

    protected void dump() {
        for (S2Point v : this.edges.keySet()) {
            dumpEdges(v);
        }
    }

    private void eraseEdge(S2Point v0, S2Point v1) {
        Multiset<S2Point> vset = this.edges.get(v0);
        vset.remove(v1);
        if (vset.isEmpty()) {
            this.edges.remove(v0);
        }
        if (this.options.getUndirectedEdges()) {
            Multiset<S2Point> vset2 = this.edges.get(v1);
            vset2.remove(v0);
            if (vset2.isEmpty()) {
                this.edges.remove(v1);
            }
        }
    }

    private void eraseLoop(List<S2Point> v, int n) {
        int i = n - 1;
        for (int j = 0; j < n; j++) {
            eraseEdge(v.get(i), v.get(j));
            i = j;
        }
    }

    private void eraseLoop(S2Loop v, int n) {
        int i = n - 1;
        for (int j = 0; j < n; j++) {
            eraseEdge(v.vertex(i), v.vertex(j));
            i = j;
        }
    }

    private S2Loop assembleLoop(S2Point v0, S2Point v1, List<S2Edge> unusedEdges) {
        List<S2Point> path = Lists.newArrayList();
        Map<S2Point, Integer> index = Maps.newHashMap();
        path.add(v0);
        path.add(v1);
        index.put(v1, 1);
        while (path.size() >= 2) {
            S2Point v02 = path.get(path.size() - 2);
            S2Point v03 = v02;
            S2Point v12 = path.get(path.size() - 1);
            S2Point v2 = null;
            boolean v2Found = false;
            Multiset<S2Point> vset = this.edges.get(v12);
            if (vset != null) {
                for (S2Point v : vset) {
                    if (!v.equals(v03)) {
                        if (!v2Found || S2.orderedCCW(v03, v2, v, v12)) {
                            v2 = v;
                        }
                        v2Found = true;
                    }
                }
            }
            if (!v2Found) {
                unusedEdges.add(new S2Edge(v03, v12));
                eraseEdge(v03, v12);
                index.remove(v12);
                path.remove(path.size() - 1);
            } else if (index.get(v2) == null) {
                index.put(v2, Integer.valueOf(path.size()));
                path.add(v2);
            } else {
                List<S2Point> path2 = path.subList(index.get(v2).intValue(), path.size());
                if (this.options.getValidate() && !S2Loop.isValid(path2)) {
                    rejectLoop(path2, path2.size(), unusedEdges);
                    eraseLoop(path2, path2.size());
                    return null;
                }
                return new S2Loop(path2);
            }
        }
        return null;
    }

    private void rejectLoop(S2Loop v, int n, List<S2Edge> unusedEdges) {
        int i = n - 1;
        for (int j = 0; j < n; j++) {
            unusedEdges.add(new S2Edge(v.vertex(i), v.vertex(j)));
            i = j;
        }
    }

    private void rejectLoop(List<S2Point> v, int n, List<S2Edge> unusedEdges) {
        int i = n - 1;
        for (int j = 0; j < n; j++) {
            unusedEdges.add(new S2Edge(v.get(i), v.get(j)));
            i = j;
        }
    }

    private void moveVertices(Map<S2Point, S2Point> mergeMap) {
        if (mergeMap.isEmpty()) {
            return;
        }
        List<S2Edge> edgesCopy = Lists.newArrayList();
        for (Map.Entry<S2Point, Multiset<S2Point>> edge : this.edges.entrySet()) {
            S2Point v0 = edge.getKey();
            Multiset<S2Point> vset = edge.getValue();
            for (S2Point v1 : vset) {
                if (mergeMap.get(v0) != null || mergeMap.get(v1) != null) {
                    if (!this.options.getUndirectedEdges() || v0.lessThan(v1)) {
                        edgesCopy.add(new S2Edge(v0, v1));
                    }
                }
            }
        }
        for (int i = 0; i < edgesCopy.size(); i++) {
            S2Point v02 = edgesCopy.get(i).getStart();
            S2Point v12 = edgesCopy.get(i).getEnd();
            eraseEdge(v02, v12);
            if (mergeMap.get(v02) != null) {
                v02 = mergeMap.get(v02);
            }
            if (mergeMap.get(v12) != null) {
                v12 = mergeMap.get(v12);
            }
            addEdge(v02, v12);
        }
    }

    private void mergeVertices() {
        PointIndex index = new PointIndex(this.options.getMergeDistance().radians());
        for (Map.Entry<S2Point, Multiset<S2Point>> edge : this.edges.entrySet()) {
            index.add(edge.getKey());
            Multiset<S2Point> vset = edge.getValue();
            for (S2Point v : vset) {
                index.add(v);
            }
        }
        Map<S2Point, S2Point> mergeMap = Maps.newHashMap();
        Stack<S2Point> frontier = new Stack<>();
        List<S2Point> mergeable = Lists.newArrayList();
        for (Map.Entry<S2CellId, MarkedS2Point> entry : index.entries()) {
            MarkedS2Point point = entry.getValue();
            if (!point.isMarked()) {
                point.mark();
                S2Point vstart = point.getPoint();
                frontier.push(vstart);
                while (!frontier.isEmpty()) {
                    S2Point v0 = frontier.pop();
                    index.query(v0, mergeable);
                    for (S2Point v1 : mergeable) {
                        frontier.push(v1);
                        mergeMap.put(v1, vstart);
                    }
                }
            }
        }
        moveVertices(mergeMap);
    }

    private class PointIndex extends ForwardingMultimap<S2CellId, MarkedS2Point> {
        private final Multimap<S2CellId, MarkedS2Point> delegate = HashMultimap.create();
        private int level;
        private double searchRadius;

        public PointIndex(double searchRadius) {
            this.searchRadius = searchRadius;
            this.level = Math.min(S2Projections.MIN_WIDTH.getMaxLevel(2.0d * searchRadius), 29);
        }

        /* JADX INFO: Access modifiers changed from: protected */
        @Override // vendor.vivoservices.x.com.google.common.collect.ForwardingMultimap, vendor.vivoservices.x.com.google.common.collect.ForwardingObject
        public Multimap<S2CellId, MarkedS2Point> delegate() {
            return this.delegate;
        }

        public void add(S2Point p) {
            S2CellId id = S2CellId.fromPoint(p).parent(this.level);
            Collection<MarkedS2Point> pointSet = get(id);
            for (MarkedS2Point point : pointSet) {
                if (point.getPoint().equals(p)) {
                    return;
                }
            }
            put(id, S2PolygonBuilder.this.new MarkedS2Point(p));
        }

        public void query(S2Point center, List<S2Point> output) {
            output.clear();
            List<S2CellId> neighbors = Lists.newArrayList();
            S2CellId.fromPoint(center).getVertexNeighbors(this.level, neighbors);
            for (S2CellId id : neighbors) {
                for (MarkedS2Point mp : get(id)) {
                    if (!mp.isMarked()) {
                        S2Point p = mp.getPoint();
                        if (center.angle(p) <= this.searchRadius) {
                            output.add(p);
                            mp.mark();
                        }
                    }
                }
            }
        }
    }

    private class MarkedS2Point {
        private boolean mark = false;
        private S2Point point;

        public MarkedS2Point(S2Point point) {
            this.point = point;
        }

        public boolean isMarked() {
            return this.mark;
        }

        public S2Point getPoint() {
            return this.point;
        }

        public void mark() {
            this.mark = true;
        }
    }
}
