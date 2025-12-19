package vendor.vivoservices.x.com.google.common.geometry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import vendor.vivoservices.x.com.google.common.base.Preconditions;
import vendor.vivoservices.x.com.google.common.collect.Lists;
import vendor.vivoservices.x.com.google.common.collect.Sets;

/* loaded from: classes2.dex */
public abstract class S2EdgeIndex {
    private static final double MAX_DET_ERROR = 1.0E-14d;
    private static final double THICKENING = 0.01d;
    private long[] cells;
    private int[] edges;
    private boolean indexComputed;
    private int minimumS2LevelUsed;
    private int queryCount;

    protected abstract S2Point edgeFrom(int i);

    protected abstract S2Point edgeTo(int i);

    protected abstract int getNumEdges();

    public void reset() {
        this.minimumS2LevelUsed = 30;
        this.indexComputed = false;
        this.queryCount = 0;
        this.cells = null;
        this.edges = null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final int compare(long cell1, int edge1, long cell2, int edge2) {
        if (cell1 < cell2) {
            return -1;
        }
        if (cell1 > cell2) {
            return 1;
        }
        if (edge1 < edge2) {
            return -1;
        }
        return edge1 > edge2 ? 1 : 0;
    }

    public final void computeIndex() {
        if (this.indexComputed) {
            return;
        }
        List<Long> cellList = Lists.newArrayList();
        List<Integer> edgeList = Lists.newArrayList();
        for (int i = 0; i < getNumEdges(); i++) {
            S2Point from = edgeFrom(i);
            S2Point to = edgeTo(i);
            ArrayList<S2CellId> cover = Lists.newArrayList();
            int level = getCovering(from, to, true, cover);
            this.minimumS2LevelUsed = Math.min(this.minimumS2LevelUsed, level);
            Iterator<S2CellId> it = cover.iterator();
            while (it.hasNext()) {
                S2CellId cellId = it.next();
                cellList.add(Long.valueOf(cellId.id()));
                edgeList.add(Integer.valueOf(i));
            }
        }
        int i2 = cellList.size();
        this.cells = new long[i2];
        this.edges = new int[edgeList.size()];
        for (int i3 = 0; i3 < this.cells.length; i3++) {
            this.cells[i3] = cellList.get(i3).longValue();
            this.edges[i3] = edgeList.get(i3).intValue();
        }
        sortIndex();
        this.indexComputed = true;
    }

    private void sortIndex() {
        Integer[] indices = new Integer[this.cells.length];
        for (int i = 0; i < indices.length; i++) {
            indices[i] = Integer.valueOf(i);
        }
        Arrays.sort(indices, new Comparator<Integer>() { // from class: vendor.vivoservices.x.com.google.common.geometry.S2EdgeIndex.1
            @Override // java.util.Comparator
            public int compare(Integer index1, Integer index2) {
                return S2EdgeIndex.compare(S2EdgeIndex.this.cells[index1.intValue()], S2EdgeIndex.this.edges[index1.intValue()], S2EdgeIndex.this.cells[index2.intValue()], S2EdgeIndex.this.edges[index2.intValue()]);
            }
        });
        long[] newCells = new long[this.cells.length];
        int[] newEdges = new int[this.edges.length];
        for (int i2 = 0; i2 < indices.length; i2++) {
            newCells[i2] = this.cells[indices[i2].intValue()];
            newEdges[i2] = this.edges[indices[i2].intValue()];
        }
        this.cells = newCells;
        this.edges = newEdges;
    }

    public final boolean isIndexComputed() {
        return this.indexComputed;
    }

    protected final void incrementQueryCount() {
        this.queryCount++;
    }

    public final void predictAdditionalCalls(int n) {
        if (!this.indexComputed && getNumEdges() > 100 && this.queryCount + n > 30) {
            computeIndex();
        }
    }

    protected void findCandidateCrossings(S2Point a, S2Point b, List<Integer> candidateCrossings) {
        Preconditions.checkState(this.indexComputed);
        ArrayList<S2CellId> cover = Lists.newArrayList();
        getCovering(a, b, false, cover);
        Set<Integer> uniqueSet = new HashSet<>();
        getEdgesInParentCells(cover, uniqueSet);
        getEdgesInChildrenCells(a, b, cover, uniqueSet);
        candidateCrossings.clear();
        candidateCrossings.addAll(uniqueSet);
    }

    private static S2CellId containingCell(S2Point pa, S2Point pb, S2Point pc, S2Point pd) {
        S2CellId a = S2CellId.fromPoint(pa);
        S2CellId b = S2CellId.fromPoint(pb);
        S2CellId c = S2CellId.fromPoint(pc);
        S2CellId d = S2CellId.fromPoint(pd);
        if (a.face() != b.face() || a.face() != c.face() || a.face() != d.face()) {
            return S2CellId.sentinel();
        }
        while (true) {
            if (!a.equals(b) || !a.equals(c) || !a.equals(d)) {
                a = a.parent();
                b = b.parent();
                c = c.parent();
                d = d.parent();
            } else {
                return a;
            }
        }
    }

    private static S2CellId containingCell(S2Point pa, S2Point pb) {
        S2CellId a = S2CellId.fromPoint(pa);
        S2CellId b = S2CellId.fromPoint(pb);
        if (a.face() != b.face()) {
            return S2CellId.sentinel();
        }
        while (!a.equals(b)) {
            a = a.parent();
            b = b.parent();
        }
        return a;
    }

    private int getCovering(S2Point a, S2Point b, boolean thickenEdge, ArrayList<S2CellId> edgeCovering) {
        S2CellId containingCellId;
        edgeCovering.clear();
        double edgeLength = a.angle(b);
        int idealLevel = S2Projections.MIN_WIDTH.getMaxLevel(1.02d * edgeLength);
        if (!thickenEdge) {
            containingCellId = containingCell(a, b);
        } else if (idealLevel == 30) {
            containingCellId = new S2CellId(65520L).parent(3);
        } else {
            S2Point pq = S2Point.mul(S2Point.minus(b, a), THICKENING);
            S2Point ortho = S2Point.mul(S2Point.normalize(S2Point.crossProd(pq, a)), THICKENING * edgeLength);
            S2Point p = S2Point.minus(a, pq);
            S2Point q = S2Point.add(b, pq);
            containingCellId = containingCell(S2Point.minus(p, ortho), S2Point.add(p, ortho), S2Point.minus(q, ortho), S2Point.add(q, ortho));
        }
        if (!containingCellId.equals(S2CellId.sentinel()) && containingCellId.level() >= idealLevel - 2) {
            edgeCovering.add(containingCellId);
            return containingCellId.level();
        }
        if (idealLevel == 0) {
            for (S2CellId cellid = S2CellId.begin(0); !cellid.equals(S2CellId.end(0)); cellid = cellid.next()) {
                edgeCovering.add(cellid);
            }
            return 0;
        }
        S2Point middle = S2Point.normalize(S2Point.div(S2Point.add(a, b), 2.0d));
        int actualLevel = Math.min(idealLevel, 29);
        S2CellId.fromPoint(middle).getVertexNeighbors(actualLevel, edgeCovering);
        return actualLevel;
    }

    private int[] getEdges(long cell1, long cell2) {
        if (cell1 > cell2) {
            cell1 = cell2;
            cell2 = cell1;
        }
        return new int[]{(-1) - binarySearch(cell1, Integer.MIN_VALUE), (-1) - binarySearch(cell2, Integer.MAX_VALUE)};
    }

    private int binarySearch(long cell, int edge) {
        int low = 0;
        int high = this.cells.length - 1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            int cmp = compare(this.cells[mid], this.edges[mid], cell, edge);
            if (cmp < 0) {
                low = mid + 1;
            } else if (cmp > 0) {
                high = mid - 1;
            } else {
                return mid;
            }
        }
        return -(low + 1);
    }

    private void getEdgesInParentCells(List<S2CellId> cover, Set<Integer> candidateCrossings) {
        Set<S2CellId> parentCells = Sets.newHashSet();
        for (S2CellId coverCell : cover) {
            for (int parentLevel = coverCell.level() - 1; parentLevel >= this.minimumS2LevelUsed && parentCells.add(coverCell.parent(parentLevel)); parentLevel--) {
            }
        }
        for (S2CellId parentCell : parentCells) {
            int[] bounds = getEdges(parentCell.id(), parentCell.id());
            for (int i = bounds[0]; i < bounds[1]; i++) {
                candidateCrossings.add(Integer.valueOf(this.edges[i]));
            }
        }
    }

    private static boolean lenientCrossing(S2Point a, S2Point b, S2Point c, S2Point d) {
        double acb = S2Point.crossProd(a, c).dotProd(b);
        double bda = S2Point.crossProd(b, d).dotProd(a);
        if (Math.abs(acb) < MAX_DET_ERROR || Math.abs(bda) < MAX_DET_ERROR) {
            return true;
        }
        if (acb * bda < 0.0d) {
            return false;
        }
        double cbd = S2Point.crossProd(c, b).dotProd(d);
        double dac = S2Point.crossProd(c, a).dotProd(c);
        if (Math.abs(cbd) < MAX_DET_ERROR || Math.abs(dac) < MAX_DET_ERROR) {
            return true;
        }
        return acb * cbd >= 0.0d && acb * dac >= 0.0d;
    }

    private static boolean edgeIntersectsCellBoundary(S2Point a, S2Point b, S2Cell cell) {
        S2Point[] vertices = new S2Point[4];
        for (int i = 0; i < 4; i++) {
            vertices[i] = cell.getVertex(i);
        }
        for (int i2 = 0; i2 < 4; i2++) {
            S2Point fromPoint = vertices[i2];
            S2Point toPoint = vertices[(i2 + 1) % 4];
            if (lenientCrossing(a, b, fromPoint, toPoint)) {
                return true;
            }
        }
        return false;
    }

    private void getEdgesInChildrenCells(S2Point a, S2Point b, List<S2CellId> cover, Set<Integer> candidateCrossings) {
        S2Cell[] children = null;
        while (!cover.isEmpty()) {
            S2CellId cell = cover.remove(cover.size() - 1);
            int[] bounds = getEdges(cell.rangeMin().id(), cell.rangeMax().id());
            if (bounds[1] - bounds[0] <= 16) {
                for (int i = bounds[0]; i < bounds[1]; i++) {
                    candidateCrossings.add(Integer.valueOf(this.edges[i]));
                }
            } else {
                int[] bounds2 = getEdges(cell.id(), cell.id());
                for (int i2 = bounds2[0]; i2 < bounds2[1]; i2++) {
                    candidateCrossings.add(Integer.valueOf(this.edges[i2]));
                }
                if (children == null) {
                    children = new S2Cell[4];
                    for (int i3 = 0; i3 < 4; i3++) {
                        children[i3] = new S2Cell();
                    }
                }
                new S2Cell(cell).subdivide(children);
                for (S2Cell child : children) {
                    if (edgeIntersectsCellBoundary(a, b, child)) {
                        cover.add(child.id());
                    }
                }
            }
        }
    }

    public static class DataEdgeIterator {
        ArrayList<Integer> candidates = Lists.newArrayList();
        private int currentIndex;
        private int currentIndexInCandidates;
        private final S2EdgeIndex edgeIndex;
        private boolean isBruteForce;
        private int numEdges;

        public DataEdgeIterator(S2EdgeIndex edgeIndex) {
            this.edgeIndex = edgeIndex;
        }

        public void getCandidates(S2Point a, S2Point b) {
            this.edgeIndex.predictAdditionalCalls(1);
            this.isBruteForce = !this.edgeIndex.isIndexComputed();
            if (this.isBruteForce) {
                this.edgeIndex.incrementQueryCount();
                this.currentIndex = 0;
                this.numEdges = this.edgeIndex.getNumEdges();
            } else {
                this.candidates.clear();
                this.edgeIndex.findCandidateCrossings(a, b, this.candidates);
                this.currentIndexInCandidates = 0;
                if (!this.candidates.isEmpty()) {
                    this.currentIndex = this.candidates.get(0).intValue();
                }
            }
        }

        public int index() {
            Preconditions.checkState(hasNext());
            return this.currentIndex;
        }

        public boolean hasNext() {
            return this.isBruteForce ? this.currentIndex < this.numEdges : this.currentIndexInCandidates < this.candidates.size();
        }

        public void next() {
            Preconditions.checkState(hasNext());
            if (this.isBruteForce) {
                this.currentIndex++;
                return;
            }
            this.currentIndexInCandidates++;
            if (this.currentIndexInCandidates < this.candidates.size()) {
                this.currentIndex = this.candidates.get(this.currentIndexInCandidates).intValue();
            }
        }
    }
}
