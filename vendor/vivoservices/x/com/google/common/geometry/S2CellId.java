package vendor.vivoservices.x.com.google.common.geometry;

import java.util.List;
import java.util.Locale;

/* loaded from: classes2.dex */
public final class S2CellId implements Comparable<S2CellId> {
    public static final int FACE_BITS = 3;
    private static final int INVERT_MASK = 2;
    private static final int LOOKUP_BITS = 4;
    public static final int MAX_LEVEL = 30;
    public static final int MAX_SIZE = 1073741824;
    public static final long MAX_UNSIGNED = -1;
    public static final int NUM_FACES = 6;
    public static final int POS_BITS = 61;
    private static final int SWAP_MASK = 1;
    private static final long WRAP_OFFSET = -4611686018427387904L;
    private static final long[] maxValueDivs;
    private static final int[] maxValueMods;
    private final long id;
    private static final int[] LOOKUP_POS = new int[1024];
    private static final int[] LOOKUP_IJ = new int[1024];

    static {
        initLookupCell(0, 0, 0, 0, 0, 0);
        initLookupCell(0, 0, 0, 1, 0, 1);
        initLookupCell(0, 0, 0, 2, 0, 2);
        initLookupCell(0, 0, 0, 3, 0, 3);
        maxValueDivs = new long[]{0, 0, Long.MAX_VALUE, 6148914691236517205L, 4611686018427387903L, 3689348814741910323L, 3074457345618258602L, 2635249153387078802L, 2305843009213693951L, 2049638230412172401L, 1844674407370955161L, 1676976733973595601L, 1537228672809129301L, 1418980313362273201L, 1317624576693539401L, 1229782938247303441L, 1152921504606846975L, 1085102592571150095L, 1024819115206086200L, 970881267037344821L, 922337203685477580L, 878416384462359600L, 838488366986797800L, 802032351030850070L, 768614336404564650L, 737869762948382064L, 709490156681136600L, 683212743470724133L, 658812288346769700L, 636094623231363848L, 614891469123651720L, 595056260442243600L, 576460752303423487L, 558992244657865200L, 542551296285575047L, 527049830677415760L, 512409557603043100L};
        maxValueMods = new int[]{0, 0, 1, 0, 3, 0, 3, 1, 7, 6, 5, 4, 3, 2, 1, 0, 15, 0, 15, 16, 15, 15, 15, 5, 15, 15, 15, 24, 15, 23, 15, 15, 31, 15, 17, 15, 15};
    }

    public S2CellId(long id) {
        this.id = id;
    }

    public S2CellId() {
        this.id = 0L;
    }

    public static S2CellId none() {
        return new S2CellId();
    }

    public static S2CellId sentinel() {
        return new S2CellId(-1L);
    }

    public static S2CellId fromFacePosLevel(int face, long pos, int level) {
        return new S2CellId((face << 61) + (1 | pos)).parent(level);
    }

    public static S2CellId fromPoint(S2Point p) {
        int face = S2Projections.xyzToFace(p);
        R2Vector uv = S2Projections.validFaceXyzToUv(face, p);
        int i = stToIJ(S2Projections.uvToST(uv.x()));
        int j = stToIJ(S2Projections.uvToST(uv.y()));
        return fromFaceIJ(face, i, j);
    }

    public static S2CellId fromLatLng(S2LatLng ll) {
        return fromPoint(ll.toPoint());
    }

    public S2Point toPoint() {
        return S2Point.normalize(toPointRaw());
    }

    public S2Point toPointRaw() {
        int delta = 0;
        MutableInteger i = new MutableInteger(0);
        MutableInteger j = new MutableInteger(0);
        int face = toFaceIJOrientation(i, j, null);
        if (isLeaf()) {
            delta = 1;
        } else if (((i.intValue() ^ (((int) this.id) >>> 2)) & 1) != 0) {
            delta = 2;
        }
        int si = ((i.intValue() << 1) + delta) - 1073741824;
        int ti = ((j.intValue() << 1) + delta) - 1073741824;
        return faceSiTiToXYZ(face, si, ti);
    }

    public S2LatLng toLatLng() {
        return new S2LatLng(toPointRaw());
    }

    public long id() {
        return this.id;
    }

    public boolean isValid() {
        return face() < 6 && (lowestOnBit() & 1537228672809129301L) != 0;
    }

    public int face() {
        return (int) (this.id >>> 61);
    }

    public long pos() {
        return this.id & 2305843009213693951L;
    }

    public int level() {
        if (isLeaf()) {
            return 30;
        }
        int x = (int) this.id;
        int level = -1;
        if (x != 0) {
            level = (-1) + 16;
        } else {
            x = (int) (this.id >>> 32);
        }
        int x2 = x & (-x);
        if ((x2 & 21845) != 0) {
            level += 8;
        }
        if ((5570645 & x2) != 0) {
            level += 4;
        }
        if ((84215045 & x2) != 0) {
            level += 2;
        }
        if ((286331153 & x2) != 0) {
            return level + 1;
        }
        return level;
    }

    public boolean isLeaf() {
        return (((int) this.id) & 1) != 0;
    }

    public boolean isFace() {
        return (this.id & (lowestOnBitForLevel(0) - 1)) == 0;
    }

    public int childPosition(int level) {
        return ((int) (this.id >>> (((30 - level) * 2) + 1))) & 3;
    }

    public S2CellId rangeMin() {
        return new S2CellId(this.id - (lowestOnBit() - 1));
    }

    public S2CellId rangeMax() {
        return new S2CellId(this.id + (lowestOnBit() - 1));
    }

    public boolean contains(S2CellId other) {
        return other.greaterOrEquals(rangeMin()) && other.lessOrEquals(rangeMax());
    }

    public boolean intersects(S2CellId other) {
        return other.rangeMin().lessOrEquals(rangeMax()) && other.rangeMax().greaterOrEquals(rangeMin());
    }

    public S2CellId parent() {
        long newLsb = lowestOnBit() << 2;
        return new S2CellId((this.id & (-newLsb)) | newLsb);
    }

    public S2CellId parent(int level) {
        long newLsb = lowestOnBitForLevel(level);
        return new S2CellId((this.id & (-newLsb)) | newLsb);
    }

    public S2CellId childBegin() {
        long oldLsb = lowestOnBit();
        return new S2CellId((this.id - oldLsb) + (oldLsb >>> 2));
    }

    public S2CellId childBegin(int level) {
        return new S2CellId((this.id - lowestOnBit()) + lowestOnBitForLevel(level));
    }

    public S2CellId childEnd() {
        long oldLsb = lowestOnBit();
        return new S2CellId(this.id + oldLsb + (oldLsb >>> 2));
    }

    public S2CellId childEnd(int level) {
        return new S2CellId(this.id + lowestOnBit() + lowestOnBitForLevel(level));
    }

    public S2CellId next() {
        return new S2CellId(this.id + (lowestOnBit() << 1));
    }

    public S2CellId prev() {
        return new S2CellId(this.id - (lowestOnBit() << 1));
    }

    public S2CellId nextWrap() {
        S2CellId n = next();
        if (unsignedLongLessThan(n.id, WRAP_OFFSET)) {
            return n;
        }
        return new S2CellId(n.id - WRAP_OFFSET);
    }

    public S2CellId prevWrap() {
        S2CellId p = prev();
        if (p.id < WRAP_OFFSET) {
            return p;
        }
        return new S2CellId(p.id + WRAP_OFFSET);
    }

    public static S2CellId begin(int level) {
        return fromFacePosLevel(0, 0L, 0).childBegin(level);
    }

    public static S2CellId end(int level) {
        return fromFacePosLevel(5, 0L, 0).childEnd(level);
    }

    public static S2CellId fromToken(String token) {
        if (token == null) {
            throw new NumberFormatException("Null string in S2CellId.fromToken");
        }
        if (token.length() == 0) {
            throw new NumberFormatException("Empty string in S2CellId.fromToken");
        }
        if (token.length() > 16 || "X".equals(token)) {
            return none();
        }
        long value = 0;
        for (int pos = 0; pos < 16; pos++) {
            int digit = 0;
            if (pos < token.length()) {
                digit = Character.digit(token.charAt(pos), 16);
                if (digit == -1) {
                    throw new NumberFormatException(token);
                }
                if (overflowInParse(value, digit)) {
                    throw new NumberFormatException("Too large for unsigned long: " + token);
                }
            }
            value = (16 * value) + digit;
        }
        return new S2CellId(value);
    }

    public String toToken() {
        if (this.id == 0) {
            return "X";
        }
        String hex = Long.toHexString(this.id).toLowerCase(Locale.ENGLISH);
        StringBuilder sb = new StringBuilder(16);
        for (int i = hex.length(); i < 16; i++) {
            sb.append('0');
        }
        sb.append(hex);
        for (int len = 16; len > 0; len--) {
            if (sb.charAt(len - 1) != '0') {
                return sb.substring(0, len);
            }
        }
        throw new RuntimeException("Shouldn't make it here");
    }

    private static boolean overflowInParse(long current, int digit) {
        return overflowInParse(current, digit, 10);
    }

    private static boolean overflowInParse(long current, int digit, int radix) {
        if (current < 0) {
            return true;
        }
        if (current < maxValueDivs[radix]) {
            return false;
        }
        return current > maxValueDivs[radix] || digit > maxValueMods[radix];
    }

    public void getEdgeNeighbors(S2CellId[] neighbors) {
        MutableInteger i = new MutableInteger(0);
        MutableInteger j = new MutableInteger(0);
        int level = level();
        int size = 1 << (30 - level);
        int face = toFaceIJOrientation(i, j, null);
        neighbors[0] = fromFaceIJSame(face, i.intValue(), j.intValue() - size, j.intValue() - size >= 0).parent(level);
        neighbors[1] = fromFaceIJSame(face, i.intValue() + size, j.intValue(), i.intValue() + size < 1073741824).parent(level);
        neighbors[2] = fromFaceIJSame(face, i.intValue(), j.intValue() + size, j.intValue() + size < 1073741824).parent(level);
        neighbors[3] = fromFaceIJSame(face, i.intValue() - size, j.intValue(), i.intValue() - size >= 0).parent(level);
    }

    public void getVertexNeighbors(int level, List<S2CellId> output) {
        int ioffset;
        boolean isame;
        int joffset;
        boolean jsame;
        boolean z = false;
        MutableInteger i = new MutableInteger(0);
        MutableInteger j = new MutableInteger(0);
        int face = toFaceIJOrientation(i, j, null);
        int halfsize = 1 << (30 - (level + 1));
        int size = halfsize << 1;
        if ((i.intValue() & halfsize) != 0) {
            ioffset = size;
            isame = i.intValue() + size < 1073741824;
        } else {
            ioffset = -size;
            isame = i.intValue() - size >= 0;
        }
        if ((j.intValue() & halfsize) != 0) {
            joffset = size;
            jsame = j.intValue() + size < 1073741824;
        } else {
            joffset = -size;
            jsame = j.intValue() - size >= 0;
        }
        output.add(parent(level));
        output.add(fromFaceIJSame(face, i.intValue() + ioffset, j.intValue(), isame).parent(level));
        output.add(fromFaceIJSame(face, i.intValue(), j.intValue() + joffset, jsame).parent(level));
        if (isame || jsame) {
            int iIntValue = i.intValue() + ioffset;
            int iIntValue2 = j.intValue() + joffset;
            if (isame && jsame) {
                z = true;
            }
            output.add(fromFaceIJSame(face, iIntValue, iIntValue2, z).parent(level));
        }
    }

    public void getAllNeighbors(int nbrLevel, List<S2CellId> output) {
        boolean sameFace;
        MutableInteger i = new MutableInteger(0);
        MutableInteger j = new MutableInteger(0);
        int face = toFaceIJOrientation(i, j, null);
        int size = 1 << (30 - level());
        i.setValue(i.intValue() & (-size));
        j.setValue(j.intValue() & (-size));
        int nbrSize = 1 << (30 - nbrLevel);
        int k = -nbrSize;
        while (true) {
            if (k < 0) {
                sameFace = j.intValue() + k >= 0;
            } else if (k >= size) {
                sameFace = j.intValue() + k < 1073741824;
            } else {
                sameFace = true;
                output.add(fromFaceIJSame(face, i.intValue() + k, j.intValue() - nbrSize, j.intValue() - size >= 0).parent(nbrLevel));
                output.add(fromFaceIJSame(face, i.intValue() + k, j.intValue() + size, j.intValue() + size < 1073741824).parent(nbrLevel));
            }
            output.add(fromFaceIJSame(face, i.intValue() - nbrSize, j.intValue() + k, sameFace && i.intValue() - size >= 0).parent(nbrLevel));
            output.add(fromFaceIJSame(face, i.intValue() + size, j.intValue() + k, sameFace && i.intValue() + size < 1073741824).parent(nbrLevel));
            if (k < size) {
                k += nbrSize;
            } else {
                return;
            }
        }
    }

    public static S2CellId fromFaceIJ(int face, int i, int j) {
        long[] n = {0, face << 28};
        int bits = face & 1;
        for (int k = 7; k >= 0; k--) {
            bits = getBits(n, i, j, k, bits);
        }
        S2CellId s = new S2CellId((((n[1] << 32) + n[0]) << 1) + 1);
        return s;
    }

    private static int getBits(long[] n, int i, int j, int k, int bits) {
        int bits2 = LOOKUP_POS[bits + (((i >> (k * 4)) & 15) << 6) + (((j >> (k * 4)) & 15) << 2)];
        int i2 = k >> 2;
        n[i2] = n[i2] | ((bits2 >> 2) << (((k & 3) * 2) * 4));
        return bits2 & 3;
    }

    public int toFaceIJOrientation(MutableInteger pi, MutableInteger pj, MutableInteger orientation) {
        int face = face();
        int bits = face & 1;
        for (int k = 7; k >= 0; k--) {
            bits = getBits1(pi, pj, k, bits);
        }
        if (orientation != null) {
            if ((lowestOnBit() & 1229782938247303440L) != 0) {
                bits ^= 1;
            }
            orientation.setValue(bits);
        }
        return face;
    }

    private int getBits1(MutableInteger i, MutableInteger j, int k, int bits) {
        int nbits = k == 7 ? 2 : 4;
        int bits2 = LOOKUP_IJ[bits + ((((int) (this.id >>> (((k * 2) * 4) + 1))) & ((1 << (nbits * 2)) - 1)) << 2)];
        i.setValue(i.intValue() + ((bits2 >> 6) << (k * 4)));
        j.setValue(j.intValue() + (((bits2 >> 2) & 15) << (k * 4)));
        return bits2 & 3;
    }

    public long lowestOnBit() {
        return this.id & (-this.id);
    }

    public static long lowestOnBitForLevel(int level) {
        return 1 << ((30 - level) * 2);
    }

    private static int stToIJ(double s) {
        return (int) Math.max(0L, Math.min(1073741823L, Math.round((5.36870912E8d * s) + 5.368709115E8d)));
    }

    private static S2Point faceSiTiToXYZ(int face, int si, int ti) {
        double u = S2Projections.stToUV(si * 9.313225746154785E-10d);
        double v = S2Projections.stToUV(ti * 9.313225746154785E-10d);
        return S2Projections.faceUvToXyz(face, u, v);
    }

    private static S2CellId fromFaceIJWrap(int face, int i, int j) {
        int i2 = Math.max(-1, Math.min(1073741824, i));
        double s = (((i2 << 1) + 1) - 1073741824) * 9.313225746154785E-10d;
        double t = (((Math.max(-1, Math.min(1073741824, j)) << 1) + 1) - 1073741824) * 9.313225746154785E-10d;
        S2Point p = S2Projections.faceUvToXyz(face, s, t);
        int face2 = S2Projections.xyzToFace(p);
        R2Vector st = S2Projections.validFaceXyzToUv(face2, p);
        return fromFaceIJ(face2, stToIJ(st.x()), stToIJ(st.y()));
    }

    public static S2CellId fromFaceIJSame(int face, int i, int j, boolean sameFace) {
        if (sameFace) {
            return fromFaceIJ(face, i, j);
        }
        return fromFaceIJWrap(face, i, j);
    }

    public boolean equals(Object that) {
        if (!(that instanceof S2CellId)) {
            return false;
        }
        S2CellId x = (S2CellId) that;
        return id() == x.id();
    }

    public static boolean unsignedLongLessThan(long x1, long x2) {
        return x1 + Long.MIN_VALUE < Long.MIN_VALUE + x2;
    }

    public static boolean unsignedLongGreaterThan(long x1, long x2) {
        return x1 + Long.MIN_VALUE > Long.MIN_VALUE + x2;
    }

    public boolean lessThan(S2CellId x) {
        return unsignedLongLessThan(this.id, x.id);
    }

    public boolean greaterThan(S2CellId x) {
        return unsignedLongGreaterThan(this.id, x.id);
    }

    public boolean lessOrEquals(S2CellId x) {
        return unsignedLongLessThan(this.id, x.id) || this.id == x.id;
    }

    public boolean greaterOrEquals(S2CellId x) {
        return unsignedLongGreaterThan(this.id, x.id) || this.id == x.id;
    }

    public int hashCode() {
        return (int) ((this.id >>> 32) + this.id);
    }

    public String toString() {
        return "(face=" + face() + ", pos=" + Long.toHexString(pos()) + ", level=" + level() + ")";
    }

    private static void initLookupCell(int level, int i, int j, int origOrientation, int pos, int orientation) {
        if (level == 4) {
            int ij = (i << 4) + j;
            LOOKUP_POS[(ij << 2) + origOrientation] = (pos << 2) + orientation;
            LOOKUP_IJ[(pos << 2) + origOrientation] = (ij << 2) + orientation;
            return;
        }
        int level2 = level + 1;
        int i2 = i << 1;
        int j2 = j << 1;
        int pos2 = pos << 2;
        for (int subPos = 0; subPos < 4; subPos++) {
            int ij2 = S2.posToIJ(orientation, subPos);
            int orientationMask = S2.posToOrientation(subPos);
            initLookupCell(level2, i2 + (ij2 >>> 1), j2 + (ij2 & 1), origOrientation, pos2 + subPos, orientation ^ orientationMask);
        }
    }

    @Override // java.lang.Comparable
    public int compareTo(S2CellId that) {
        if (unsignedLongLessThan(this.id, that.id)) {
            return -1;
        }
        return unsignedLongGreaterThan(this.id, that.id) ? 1 : 0;
    }
}
