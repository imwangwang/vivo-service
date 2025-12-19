package vendor.vivoservices.x.com.google.common.graph;

import java.util.Set;
import vendor.vivoservices.x.javax.annotation.CheckForNull;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
abstract class ForwardingValueGraph<N, V> extends AbstractValueGraph<N, V> {
    abstract ValueGraph<N, V> delegate();

    /* JADX WARN: Multi-variable type inference failed */
    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.PredecessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
    public /* bridge */ /* synthetic */ Iterable predecessors(Object obj) {
        return predecessors((ForwardingValueGraph<N, V>) obj);
    }

    /* JADX WARN: Multi-variable type inference failed */
    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.SuccessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
    public /* bridge */ /* synthetic */ Iterable successors(Object obj) {
        return successors((ForwardingValueGraph<N, V>) obj);
    }

    ForwardingValueGraph() {
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.Graph
    public Set<N> nodes() {
        return delegate().nodes();
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph
    protected long edgeCount() {
        return delegate().edges().size();
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.Graph
    public boolean isDirected() {
        return delegate().isDirected();
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.Graph
    public boolean allowsSelfLoops() {
        return delegate().allowsSelfLoops();
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.Graph
    public ElementOrder<N> nodeOrder() {
        return delegate().nodeOrder();
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractValueGraph, vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph
    public ElementOrder<N> incidentEdgeOrder() {
        return delegate().incidentEdgeOrder();
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.Graph
    public Set<N> adjacentNodes(N node) {
        return delegate().adjacentNodes(node);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.PredecessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
    public Set<N> predecessors(N node) {
        return delegate().predecessors((ValueGraph<N, V>) node);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.SuccessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
    public Set<N> successors(N node) {
        return delegate().successors((ValueGraph<N, V>) node);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractValueGraph, vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph
    public int degree(N node) {
        return delegate().degree(node);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractValueGraph, vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph
    public int inDegree(N node) {
        return delegate().inDegree(node);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractValueGraph, vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph
    public int outDegree(N node) {
        return delegate().outDegree(node);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractValueGraph, vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph
    public boolean hasEdgeConnecting(N nodeU, N nodeV) {
        return delegate().hasEdgeConnecting(nodeU, nodeV);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractValueGraph, vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph
    public boolean hasEdgeConnecting(EndpointPair<N> endpoints) {
        return delegate().hasEdgeConnecting(endpoints);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.ValueGraph
    @CheckForNull
    public V edgeValueOrDefault(N nodeU, N nodeV, @CheckForNull V defaultValue) {
        return delegate().edgeValueOrDefault(nodeU, nodeV, defaultValue);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.ValueGraph
    @CheckForNull
    public V edgeValueOrDefault(EndpointPair<N> endpoints, @CheckForNull V defaultValue) {
        return delegate().edgeValueOrDefault(endpoints, defaultValue);
    }
}
