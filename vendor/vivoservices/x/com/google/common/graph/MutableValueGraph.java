package vendor.vivoservices.x.com.google.common.graph;

import vendor.vivoservices.x.javax.annotation.CheckForNull;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public interface MutableValueGraph<N, V> extends ValueGraph<N, V> {
    boolean addNode(N n);

    @CheckForNull
    V putEdgeValue(N n, N n2, V v);

    @CheckForNull
    V putEdgeValue(EndpointPair<N> endpointPair, V v);

    @CheckForNull
    V removeEdge(N n, N n2);

    @CheckForNull
    V removeEdge(EndpointPair<N> endpointPair);

    boolean removeNode(N n);
}
