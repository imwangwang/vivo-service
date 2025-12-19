package vendor.vivoservices.x.com.google.common.graph;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public interface MutableGraph<N> extends Graph<N> {
    boolean addNode(N n);

    boolean putEdge(N n, N n2);

    boolean putEdge(EndpointPair<N> endpointPair);

    boolean removeEdge(N n, N n2);

    boolean removeEdge(EndpointPair<N> endpointPair);

    boolean removeNode(N n);
}
