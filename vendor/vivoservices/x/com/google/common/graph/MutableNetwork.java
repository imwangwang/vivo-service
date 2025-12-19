package vendor.vivoservices.x.com.google.common.graph;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public interface MutableNetwork<N, E> extends Network<N, E> {
    boolean addEdge(N n, N n2, E e);

    boolean addEdge(EndpointPair<N> endpointPair, E e);

    boolean addNode(N n);

    boolean removeEdge(E e);

    boolean removeNode(N n);
}
