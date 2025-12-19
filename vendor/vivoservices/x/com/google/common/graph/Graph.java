package vendor.vivoservices.x.com.google.common.graph;

import com.google.errorprone.annotations.DoNotMock;
import java.util.Set;
import vendor.vivoservices.x.javax.annotation.CheckForNull;

@DoNotMock("Use GraphBuilder to create a real instance")
@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public interface Graph<N> extends BaseGraph<N> {
    Set<N> adjacentNodes(N n);

    boolean allowsSelfLoops();

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph
    int degree(N n);

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph
    Set<EndpointPair<N>> edges();

    boolean equals(@CheckForNull Object obj);

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph
    boolean hasEdgeConnecting(N n, N n2);

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph
    boolean hasEdgeConnecting(EndpointPair<N> endpointPair);

    int hashCode();

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph
    int inDegree(N n);

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph
    ElementOrder<N> incidentEdgeOrder();

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph
    Set<EndpointPair<N>> incidentEdges(N n);

    boolean isDirected();

    ElementOrder<N> nodeOrder();

    Set<N> nodes();

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph
    int outDegree(N n);

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.PredecessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
    Set<N> predecessors(N n);

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.SuccessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
    Set<N> successors(N n);

    /* JADX WARN: Multi-variable type inference failed */
    /* bridge */ /* synthetic */ default Iterable predecessors(Object obj) {
        return predecessors((Graph<N>) obj);
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* bridge */ /* synthetic */ default Iterable successors(Object obj) {
        return successors((Graph<N>) obj);
    }
}
