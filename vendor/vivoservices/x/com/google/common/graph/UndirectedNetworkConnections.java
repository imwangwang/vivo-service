package vendor.vivoservices.x.com.google.common.graph;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import vendor.vivoservices.x.com.google.common.collect.BiMap;
import vendor.vivoservices.x.com.google.common.collect.HashBiMap;
import vendor.vivoservices.x.com.google.common.collect.ImmutableBiMap;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
final class UndirectedNetworkConnections<N, E> extends AbstractUndirectedNetworkConnections<N, E> {
    UndirectedNetworkConnections(Map<E, N> incidentEdgeMap) {
        super(incidentEdgeMap);
    }

    static <N, E> UndirectedNetworkConnections<N, E> of() {
        return new UndirectedNetworkConnections<>(HashBiMap.create(2));
    }

    static <N, E> UndirectedNetworkConnections<N, E> ofImmutable(Map<E, N> incidentEdges) {
        return new UndirectedNetworkConnections<>(ImmutableBiMap.copyOf((Map) incidentEdges));
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.NetworkConnections
    public Set<N> adjacentNodes() {
        return Collections.unmodifiableSet(((BiMap) this.incidentEdgeMap).values());
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.NetworkConnections
    public Set<E> edgesConnecting(N node) {
        return new EdgesConnecting(((BiMap) this.incidentEdgeMap).inverse(), node);
    }
}
