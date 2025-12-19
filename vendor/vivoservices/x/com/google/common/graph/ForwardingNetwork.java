package vendor.vivoservices.x.com.google.common.graph;

import java.util.Set;
import vendor.vivoservices.x.javax.annotation.CheckForNull;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
abstract class ForwardingNetwork<N, E> extends AbstractNetwork<N, E> {
    abstract Network<N, E> delegate();

    /* JADX WARN: Multi-variable type inference failed */
    @Override // vendor.vivoservices.x.com.google.common.graph.Network, vendor.vivoservices.x.com.google.common.graph.PredecessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
    public /* bridge */ /* synthetic */ Iterable predecessors(Object obj) {
        return predecessors((ForwardingNetwork<N, E>) obj);
    }

    /* JADX WARN: Multi-variable type inference failed */
    @Override // vendor.vivoservices.x.com.google.common.graph.Network, vendor.vivoservices.x.com.google.common.graph.SuccessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
    public /* bridge */ /* synthetic */ Iterable successors(Object obj) {
        return successors((ForwardingNetwork<N, E>) obj);
    }

    ForwardingNetwork() {
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.Network
    public Set<N> nodes() {
        return delegate().nodes();
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.Network
    public Set<E> edges() {
        return delegate().edges();
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.Network
    public boolean isDirected() {
        return delegate().isDirected();
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.Network
    public boolean allowsParallelEdges() {
        return delegate().allowsParallelEdges();
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.Network
    public boolean allowsSelfLoops() {
        return delegate().allowsSelfLoops();
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.Network
    public ElementOrder<N> nodeOrder() {
        return delegate().nodeOrder();
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.Network
    public ElementOrder<E> edgeOrder() {
        return delegate().edgeOrder();
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.Network
    public Set<N> adjacentNodes(N node) {
        return delegate().adjacentNodes(node);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.Network, vendor.vivoservices.x.com.google.common.graph.PredecessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
    public Set<N> predecessors(N node) {
        return delegate().predecessors((Network<N, E>) node);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.Network, vendor.vivoservices.x.com.google.common.graph.SuccessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
    public Set<N> successors(N node) {
        return delegate().successors((Network<N, E>) node);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.Network
    public Set<E> incidentEdges(N node) {
        return delegate().incidentEdges(node);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.Network
    public Set<E> inEdges(N node) {
        return delegate().inEdges(node);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.Network
    public Set<E> outEdges(N node) {
        return delegate().outEdges(node);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.Network
    public EndpointPair<N> incidentNodes(E edge) {
        return delegate().incidentNodes(edge);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
    public Set<E> adjacentEdges(E edge) {
        return delegate().adjacentEdges(edge);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
    public int degree(N node) {
        return delegate().degree(node);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
    public int inDegree(N node) {
        return delegate().inDegree(node);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
    public int outDegree(N node) {
        return delegate().outDegree(node);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
    public Set<E> edgesConnecting(N nodeU, N nodeV) {
        return delegate().edgesConnecting(nodeU, nodeV);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
    public Set<E> edgesConnecting(EndpointPair<N> endpoints) {
        return delegate().edgesConnecting(endpoints);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
    @CheckForNull
    public E edgeConnectingOrNull(N nodeU, N nodeV) {
        return delegate().edgeConnectingOrNull(nodeU, nodeV);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
    @CheckForNull
    public E edgeConnectingOrNull(EndpointPair<N> endpoints) {
        return delegate().edgeConnectingOrNull(endpoints);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
    public boolean hasEdgeConnecting(N nodeU, N nodeV) {
        return delegate().hasEdgeConnecting(nodeU, nodeV);
    }

    @Override // vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
    public boolean hasEdgeConnecting(EndpointPair<N> endpoints) {
        return delegate().hasEdgeConnecting(endpoints);
    }
}
