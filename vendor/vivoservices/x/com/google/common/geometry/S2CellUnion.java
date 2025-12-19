package vendor.vivoservices.x.com.google.common.geometry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import vendor.vivoservices.x.com.google.common.collect.Lists;

/* loaded from: classes2.dex */
public class S2CellUnion implements S2Region, Iterable<S2CellId> {
    private ArrayList<S2CellId> cellIds = new ArrayList<>();

    public void initFromCellIds(ArrayList<S2CellId> cellIds) {
        initRawCellIds(cellIds);
        normalize();
    }

    public void initFromIds(ArrayList<Long> cellIds) {
        initRawIds(cellIds);
        normalize();
    }

    public void initSwap(ArrayList<S2CellId> cellIds) {
        initRawSwap(cellIds);
        normalize();
    }

    public void initRawCellIds(ArrayList<S2CellId> cellIds) {
        this.cellIds = cellIds;
    }

    public void initRawIds(ArrayList<Long> cellIds) {
        int size = cellIds.size();
        this.cellIds = new ArrayList<>(size);
        Iterator<Long> it = cellIds.iterator();
        while (it.hasNext()) {
            Long id = it.next();
            this.cellIds.add(new S2CellId(id.longValue()));
        }
    }

    public void initRawSwap(ArrayList<S2CellId> cellIds) {
        this.cellIds = new ArrayList<>(cellIds);
        cellIds.clear();
    }

    public int size() {
        return this.cellIds.size();
    }

    public S2CellId cellId(int i) {
        return this.cellIds.get(i);
    }

    @Override // java.lang.Iterable
    public Iterator<S2CellId> iterator() {
        return this.cellIds.iterator();
    }

    public ArrayList<S2CellId> cellIds() {
        return this.cellIds;
    }

    public void denormalize(int minLevel, int levelMod, ArrayList<S2CellId> output) {
        output.clear();
        output.ensureCapacity(size());
        Iterator<S2CellId> it = iterator();
        while (it.hasNext()) {
            S2CellId id = it.next();
            int level = id.level();
            int newLevel = Math.max(minLevel, level);
            if (levelMod > 1) {
                newLevel = Math.min(30, newLevel + ((30 - (newLevel - minLevel)) % levelMod));
            }
            if (newLevel == level) {
                output.add(id);
            } else {
                S2CellId end = id.childEnd(newLevel);
                for (S2CellId id2 = id.childBegin(newLevel); !id2.equals(end); id2 = id2.next()) {
                    output.add(id2);
                }
            }
        }
    }

    public void pack() {
        this.cellIds.trimToSize();
    }

    public boolean contains(S2CellId id) {
        int pos = Collections.binarySearch(this.cellIds, id);
        if (pos < 0) {
            pos = (-pos) - 1;
        }
        if (pos >= this.cellIds.size() || !this.cellIds.get(pos).rangeMin().lessOrEquals(id)) {
            return pos != 0 && this.cellIds.get(pos + (-1)).rangeMax().greaterOrEquals(id);
        }
        return true;
    }

    public boolean intersects(S2CellId id) {
        int pos = Collections.binarySearch(this.cellIds, id);
        if (pos < 0) {
            pos = (-pos) - 1;
        }
        if (pos >= this.cellIds.size() || !this.cellIds.get(pos).rangeMin().lessOrEquals(id.rangeMax())) {
            return pos != 0 && this.cellIds.get(pos + (-1)).rangeMax().greaterOrEquals(id.rangeMin());
        }
        return true;
    }

    public boolean contains(S2CellUnion that) {
        Iterator<S2CellId> it = that.iterator();
        while (it.hasNext()) {
            S2CellId id = it.next();
            if (!contains(id)) {
                return false;
            }
        }
        return true;
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public boolean contains(S2Cell cell) {
        return contains(cell.id());
    }

    public boolean intersects(S2CellUnion union) {
        Iterator<S2CellId> it = union.iterator();
        while (it.hasNext()) {
            S2CellId id = it.next();
            if (intersects(id)) {
                return true;
            }
        }
        return false;
    }

    public void getUnion(S2CellUnion x, S2CellUnion y) {
        this.cellIds.clear();
        this.cellIds.ensureCapacity(x.size() + y.size());
        this.cellIds.addAll(x.cellIds);
        this.cellIds.addAll(y.cellIds);
        normalize();
    }

    public void getIntersection(S2CellUnion x, S2CellId id) {
        this.cellIds.clear();
        if (x.contains(id)) {
            this.cellIds.add(id);
            return;
        }
        int pos = Collections.binarySearch(x.cellIds, id.rangeMin());
        if (pos < 0) {
            pos = (-pos) - 1;
        }
        S2CellId idmax = id.rangeMax();
        int size = x.cellIds.size();
        while (pos < size && x.cellIds.get(pos).lessOrEquals(idmax)) {
            this.cellIds.add(x.cellIds.get(pos));
            pos++;
        }
    }

    public void getIntersection(S2CellUnion x, S2CellUnion y) {
        this.cellIds.clear();
        int i = 0;
        int j = 0;
        while (i < x.cellIds.size() && j < y.cellIds.size()) {
            S2CellId imin = x.cellId(i).rangeMin();
            S2CellId jmin = y.cellId(j).rangeMin();
            if (imin.greaterThan(jmin)) {
                if (x.cellId(i).lessOrEquals(y.cellId(j).rangeMax())) {
                    this.cellIds.add(x.cellId(i));
                    i++;
                } else {
                    j = indexedBinarySearch(y.cellIds, imin, j + 1);
                    if (x.cellId(i).lessOrEquals(y.cellId(j - 1).rangeMax())) {
                        j--;
                    }
                }
            } else if (jmin.greaterThan(imin)) {
                if (y.cellId(j).lessOrEquals(x.cellId(i).rangeMax())) {
                    this.cellIds.add(y.cellId(j));
                    j++;
                } else {
                    i = indexedBinarySearch(x.cellIds, jmin, i + 1);
                    if (y.cellId(j).lessOrEquals(x.cellId(i - 1).rangeMax())) {
                        i--;
                    }
                }
            } else if (x.cellId(i).lessThan(y.cellId(j))) {
                this.cellIds.add(x.cellId(i));
                i++;
            } else {
                this.cellIds.add(y.cellId(j));
                j++;
            }
        }
    }

    private int indexedBinarySearch(List<S2CellId> l, S2CellId key, int low) {
        int high = l.size() - 1;
        while (low <= high) {
            int mid = (low + high) >> 1;
            S2CellId midVal = l.get(mid);
            int cmp = midVal.compareTo(key);
            if (cmp < 0) {
                low = mid + 1;
            } else if (cmp > 0) {
                high = mid - 1;
            } else {
                return mid;
            }
        }
        return low;
    }

    public void expand(int level) {
        ArrayList<S2CellId> output = new ArrayList<>();
        long levelLsb = S2CellId.lowestOnBitForLevel(level);
        int i = size() - 1;
        do {
            S2CellId id = cellId(i);
            if (id.lowestOnBit() < levelLsb) {
                id = id.parent(level);
                while (i > 0 && id.contains(cellId(i - 1))) {
                    i--;
                }
            }
            output.add(id);
            id.getAllNeighbors(level, output);
            i--;
        } while (i >= 0);
        initSwap(output);
    }

    public void expand(S1Angle minRadius, int maxLevelDiff) {
        int minLevel = 30;
        Iterator<S2CellId> it = iterator();
        while (it.hasNext()) {
            S2CellId id = it.next();
            minLevel = Math.min(minLevel, id.level());
        }
        int radiusLevel = S2Projections.MIN_WIDTH.getMaxLevel(minRadius.radians());
        if (radiusLevel == 0 && minRadius.radians() > S2Projections.MIN_WIDTH.getValue(0)) {
            expand(0);
        }
        expand(Math.min(minLevel + maxLevelDiff, radiusLevel));
    }

    public S2Region clone() {
        S2CellUnion copy = new S2CellUnion();
        copy.initRawCellIds(Lists.newArrayList(this.cellIds));
        return copy;
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public S2Cap getCapBound() {
        S2Point centroid;
        if (this.cellIds.isEmpty()) {
            return S2Cap.empty();
        }
        S2Point centroid2 = new S2Point(0.0d, 0.0d, 0.0d);
        Iterator<S2CellId> it = iterator();
        while (it.hasNext()) {
            S2CellId id = it.next();
            double area = S2Cell.averageArea(id.level());
            centroid2 = S2Point.add(centroid2, S2Point.mul(id.toPoint(), area));
        }
        if (centroid2.equals(new S2Point(0.0d, 0.0d, 0.0d))) {
            centroid = new S2Point(1.0d, 0.0d, 0.0d);
        } else {
            centroid = S2Point.normalize(centroid2);
        }
        S2Cap cap = S2Cap.fromAxisHeight(centroid, 0.0d);
        Iterator<S2CellId> it2 = iterator();
        while (it2.hasNext()) {
            cap = cap.addCap(new S2Cell(it2.next()).getCapBound());
        }
        return cap;
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public S2LatLngRect getRectBound() {
        S2LatLngRect bound = S2LatLngRect.empty();
        Iterator<S2CellId> it = iterator();
        while (it.hasNext()) {
            S2CellId id = it.next();
            bound = bound.union(new S2Cell(id).getRectBound());
        }
        return bound;
    }

    @Override // vendor.vivoservices.x.com.google.common.geometry.S2Region
    public boolean mayIntersect(S2Cell cell) {
        return intersects(cell.id());
    }

    public boolean contains(S2Point p) {
        return contains(S2CellId.fromPoint(p));
    }

    public long leafCellsCovered() {
        long numLeaves = 0;
        Iterator<S2CellId> it = this.cellIds.iterator();
        while (it.hasNext()) {
            S2CellId cellId = it.next();
            int invertedLevel = 30 - cellId.level();
            numLeaves += 1 << (invertedLevel << 1);
        }
        return numLeaves;
    }

    public double averageBasedArea() {
        return S2Cell.averageArea(30) * leafCellsCovered();
    }

    public double approxArea() {
        double area = 0.0d;
        Iterator<S2CellId> it = this.cellIds.iterator();
        while (it.hasNext()) {
            S2CellId cellId = it.next();
            area += new S2Cell(cellId).approxArea();
        }
        return area;
    }

    public double exactArea() {
        double area = 0.0d;
        Iterator<S2CellId> it = this.cellIds.iterator();
        while (it.hasNext()) {
            S2CellId cellId = it.next();
            area += new S2Cell(cellId).exactArea();
        }
        return area;
    }

    public boolean equals(Object that) {
        if (!(that instanceof S2CellUnion)) {
            return false;
        }
        S2CellUnion union = (S2CellUnion) that;
        return this.cellIds.equals(union.cellIds);
    }

    public int hashCode() {
        int value = 17;
        Iterator<S2CellId> it = iterator();
        while (it.hasNext()) {
            S2CellId id = it.next();
            value = (value * 37) + id.hashCode();
        }
        return value;
    }

    public boolean normalize() {
        ArrayList<S2CellId> output = new ArrayList<>(this.cellIds.size());
        output.ensureCapacity(this.cellIds.size());
        Collections.sort(this.cellIds);
        Iterator<S2CellId> it = iterator();
        while (it.hasNext()) {
            S2CellId id = it.next();
            int size = output.size();
            if (output.isEmpty() || !output.get(size - 1).contains(id)) {
                while (!output.isEmpty() && id.contains(output.get(output.size() - 1))) {
                    output.remove(output.size() - 1);
                }
                while (output.size() >= 3) {
                    int size2 = output.size();
                    if (((output.get(size2 - 3).id() ^ output.get(size2 - 2).id()) ^ output.get(size2 - 1).id()) != id.id()) {
                        break;
                    }
                    long mask = id.lowestOnBit() << 1;
                    long mask2 = ~((mask << 1) + mask);
                    long idMasked = id.id() & mask2;
                    if ((output.get(size2 - 3).id() & mask2) != idMasked || (output.get(size2 - 2).id() & mask2) != idMasked || (output.get(size2 - 1).id() & mask2) != idMasked || id.isFace()) {
                        break;
                    }
                    output.remove(size2 - 1);
                    output.remove(size2 - 2);
                    output.remove(size2 - 3);
                    id = id.parent();
                }
                output.add(id);
            }
        }
        if (output.size() < size()) {
            initRawSwap(output);
            return true;
        }
        return false;
    }
}
