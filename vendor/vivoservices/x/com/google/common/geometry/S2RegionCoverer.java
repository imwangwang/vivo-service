package vendor.vivoservices.x.com.google.common.geometry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.PriorityQueue;
import vendor.vivoservices.x.com.google.common.base.Preconditions;

/* loaded from: classes2.dex */
public final class S2RegionCoverer {
    public static final int DEFAULT_MAX_CELLS = 8;
    private static final S2Cell[] FACE_CELLS = new S2Cell[6];
    private int candidatesCreatedCounter;
    private boolean interiorCovering;
    private int minLevel = 0;
    private int maxLevel = 30;
    private int levelMod = 1;
    private int maxCells = 8;
    S2Region region = null;
    ArrayList<S2CellId> result = new ArrayList<>();
    private PriorityQueue<QueueEntry> candidateQueue = new PriorityQueue<>(10, new QueueEntriesComparator());

    static {
        for (int face = 0; face < 6; face++) {
            FACE_CELLS[face] = S2Cell.fromFacePosLevel(face, (byte) 0, 0);
        }
    }

    static class Candidate {
        private S2Cell cell;
        private Candidate[] children;
        private boolean isTerminal;
        private int numChildren;

        Candidate() {
        }
    }

    static class QueueEntry {
        private Candidate candidate;
        private int id;

        public QueueEntry(int id, Candidate candidate) {
            this.id = id;
            this.candidate = candidate;
        }
    }

    static class QueueEntriesComparator implements Comparator<QueueEntry> {
        QueueEntriesComparator() {
        }

        @Override // java.util.Comparator
        public int compare(QueueEntry x, QueueEntry y) {
            if (x.id < y.id) {
                return 1;
            }
            return x.id > y.id ? -1 : 0;
        }
    }

    public void setMinLevel(int minLevel) {
        this.minLevel = Math.max(0, Math.min(30, minLevel));
    }

    public void setMaxLevel(int maxLevel) {
        this.maxLevel = Math.max(0, Math.min(30, maxLevel));
    }

    public int minLevel() {
        return this.minLevel;
    }

    public int maxLevel() {
        return this.maxLevel;
    }

    public int maxCells() {
        return this.maxCells;
    }

    public void setLevelMod(int levelMod) {
        this.levelMod = Math.max(1, Math.min(3, levelMod));
    }

    public int levelMod() {
        return this.levelMod;
    }

    public void setMaxCells(int maxCells) {
        this.maxCells = maxCells;
    }

    public void getCovering(S2Region region, ArrayList<S2CellId> covering) {
        S2CellUnion tmp = getCovering(region);
        tmp.denormalize(minLevel(), levelMod(), covering);
    }

    public void getInteriorCovering(S2Region region, ArrayList<S2CellId> interior) {
        S2CellUnion tmp = getInteriorCovering(region);
        tmp.denormalize(minLevel(), levelMod(), interior);
    }

    public S2CellUnion getCovering(S2Region region) {
        S2CellUnion covering = new S2CellUnion();
        getCovering(region, covering);
        return covering;
    }

    public void getCovering(S2Region region, S2CellUnion covering) {
        this.interiorCovering = false;
        getCoveringInternal(region);
        covering.initSwap(this.result);
    }

    public S2CellUnion getInteriorCovering(S2Region region) {
        S2CellUnion covering = new S2CellUnion();
        getInteriorCovering(region, covering);
        return covering;
    }

    public void getInteriorCovering(S2Region region, S2CellUnion covering) {
        this.interiorCovering = true;
        getCoveringInternal(region);
        covering.initSwap(this.result);
    }

    public static void getSimpleCovering(S2Region region, S2Point start, int level, ArrayList<S2CellId> output) {
        floodFill(region, S2CellId.fromPoint(start).parent(level), output);
    }

    private Candidate newCandidate(S2Cell cell) {
        if (!this.region.mayIntersect(cell)) {
            return null;
        }
        boolean isTerminal = false;
        if (cell.level() >= this.minLevel) {
            if (this.interiorCovering) {
                if (this.region.contains(cell)) {
                    isTerminal = true;
                } else if (cell.level() + this.levelMod > this.maxLevel) {
                    return null;
                }
            } else if (cell.level() + this.levelMod > this.maxLevel || this.region.contains(cell)) {
                isTerminal = true;
            }
        }
        Candidate candidate = new Candidate();
        candidate.cell = cell;
        candidate.isTerminal = isTerminal;
        if (!isTerminal) {
            candidate.children = new Candidate[1 << maxChildrenShift()];
        }
        this.candidatesCreatedCounter++;
        return candidate;
    }

    private int maxChildrenShift() {
        return this.levelMod * 2;
    }

    private void addCandidate(Candidate candidate) {
        if (candidate == null) {
            return;
        }
        if (candidate.isTerminal) {
            this.result.add(candidate.cell.id());
            return;
        }
        int numLevels = candidate.cell.level() < this.minLevel ? 1 : this.levelMod;
        int numTerminals = expandChildren(candidate, candidate.cell, numLevels);
        if (candidate.numChildren != 0) {
            if (!this.interiorCovering && numTerminals == (1 << maxChildrenShift()) && candidate.cell.level() >= this.minLevel) {
                candidate.isTerminal = true;
                addCandidate(candidate);
            } else {
                int priority = -((((candidate.cell.level() << maxChildrenShift()) + candidate.numChildren) << maxChildrenShift()) + numTerminals);
                this.candidateQueue.add(new QueueEntry(priority, candidate));
            }
        }
    }

    private int expandChildren(Candidate candidate, S2Cell cell, int numLevels) {
        int numLevels2 = numLevels - 1;
        S2Cell[] childCells = new S2Cell[4];
        for (int i = 0; i < 4; i++) {
            childCells[i] = new S2Cell();
        }
        cell.subdivide(childCells);
        int numTerminals = 0;
        for (int i2 = 0; i2 < 4; i2++) {
            if (numLevels2 > 0) {
                if (this.region.mayIntersect(childCells[i2])) {
                    numTerminals += expandChildren(candidate, childCells[i2], numLevels2);
                }
            } else {
                Candidate child = newCandidate(childCells[i2]);
                if (child != null) {
                    Candidate[] candidateArr = candidate.children;
                    int i3 = candidate.numChildren;
                    candidate.numChildren = i3 + 1;
                    candidateArr[i3] = child;
                    if (child.isTerminal) {
                        numTerminals++;
                    }
                }
            }
        }
        return numTerminals;
    }

    private void getInitialCandidates() {
        if (this.maxCells >= 4) {
            S2Cap cap = this.region.getCapBound();
            int level = Math.min(S2Projections.MIN_WIDTH.getMaxLevel(cap.angle().radians() * 2.0d), Math.min(maxLevel(), 29));
            if (levelMod() > 1 && level > minLevel()) {
                level -= (level - minLevel()) % levelMod();
            }
            if (level > 0) {
                ArrayList<S2CellId> base = new ArrayList<>(4);
                S2CellId id = S2CellId.fromPoint(cap.axis());
                id.getVertexNeighbors(level, base);
                for (int i = 0; i < base.size(); i++) {
                    addCandidate(newCandidate(new S2Cell(base.get(i))));
                }
                return;
            }
        }
        for (int face = 0; face < 6; face++) {
            addCandidate(newCandidate(FACE_CELLS[face]));
        }
    }

    private void getCoveringInternal(S2Region region) {
        Preconditions.checkState(this.candidateQueue.isEmpty() && this.result.isEmpty());
        this.region = region;
        this.candidatesCreatedCounter = 0;
        getInitialCandidates();
        while (!this.candidateQueue.isEmpty() && (!this.interiorCovering || this.result.size() < this.maxCells)) {
            Candidate candidate = this.candidateQueue.poll().candidate;
            if (candidate.cell.level() >= this.minLevel && candidate.numChildren != 1) {
                if (this.result.size() + (this.interiorCovering ? 0 : this.candidateQueue.size()) + candidate.numChildren > this.maxCells) {
                    if (!this.interiorCovering) {
                        candidate.isTerminal = true;
                        addCandidate(candidate);
                    }
                }
            }
            for (int i = 0; i < candidate.numChildren; i++) {
                addCandidate(candidate.children[i]);
            }
        }
        this.candidateQueue.clear();
        this.region = null;
    }

    private static void floodFill(S2Region region, S2CellId start, ArrayList<S2CellId> output) {
        HashSet<S2CellId> all = new HashSet<>();
        ArrayList<S2CellId> frontier = new ArrayList<>();
        output.clear();
        all.add(start);
        frontier.add(start);
        while (!frontier.isEmpty()) {
            S2CellId id = frontier.get(frontier.size() - 1);
            frontier.remove(frontier.size() - 1);
            if (region.mayIntersect(new S2Cell(id))) {
                output.add(id);
                S2CellId[] neighbors = new S2CellId[4];
                id.getEdgeNeighbors(neighbors);
                for (int edge = 0; edge < 4; edge++) {
                    S2CellId nbr = neighbors[edge];
                    all.contains(nbr);
                    if (!all.contains(nbr)) {
                        frontier.add(nbr);
                        all.add(nbr);
                    }
                }
            }
        }
    }
}
