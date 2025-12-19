package vendor.vivoservices.x.com.google.common.geometry;

/* loaded from: classes2.dex */
public final class S2Edge {
    private final S2Point end;
    private final S2Point start;

    public S2Edge(S2Point start, S2Point end) {
        this.start = start;
        this.end = end;
    }

    public S2Point getStart() {
        return this.start;
    }

    public S2Point getEnd() {
        return this.end;
    }

    public String toString() {
        return String.format("Edge: (%s -> %s)\n   or [%s -> %s]", this.start.toDegreesString(), this.end.toDegreesString(), this.start, this.end);
    }

    public int hashCode() {
        return getStart().hashCode() - getEnd().hashCode();
    }

    public boolean equals(Object o) {
        if (o == null || !(o instanceof S2Edge)) {
            return false;
        }
        S2Edge other = (S2Edge) o;
        return getStart().equals(other.getStart()) && getEnd().equals(other.getEnd());
    }
}
