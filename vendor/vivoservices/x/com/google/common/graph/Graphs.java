package vendor.vivoservices.x.com.google.common.graph;

import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import vendor.vivoservices.x.com.google.common.base.Function;
import vendor.vivoservices.x.com.google.common.base.Objects;
import vendor.vivoservices.x.com.google.common.base.Preconditions;
import vendor.vivoservices.x.com.google.common.collect.ImmutableSet;
import vendor.vivoservices.x.com.google.common.collect.Iterables;
import vendor.vivoservices.x.com.google.common.collect.Iterators;
import vendor.vivoservices.x.com.google.common.collect.Maps;
import vendor.vivoservices.x.javax.annotation.CheckForNull;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public final class Graphs {

    private enum NodeVisitState {
        PENDING,
        COMPLETE
    }

    private Graphs() {
    }

    public static <N> boolean hasCycle(Graph<N> graph) {
        int numEdges = graph.edges().size();
        if (numEdges == 0) {
            return false;
        }
        if (!graph.isDirected() && numEdges >= graph.nodes().size()) {
            return true;
        }
        Map<Object, NodeVisitState> visitedNodes = Maps.newHashMapWithExpectedSize(graph.nodes().size());
        for (N node : graph.nodes()) {
            if (subgraphHasCycle(graph, visitedNodes, node, null)) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasCycle(Network<?, ?> network) {
        if (!network.isDirected() && network.allowsParallelEdges() && network.edges().size() > network.asGraph().edges().size()) {
            return true;
        }
        return hasCycle(network.asGraph());
    }

    private static <N> boolean subgraphHasCycle(Graph<N> graph, Map<Object, NodeVisitState> visitedNodes, N node, @CheckForNull N previousNode) {
        NodeVisitState state = visitedNodes.get(node);
        if (state == NodeVisitState.COMPLETE) {
            return false;
        }
        if (state == NodeVisitState.PENDING) {
            return true;
        }
        visitedNodes.put(node, NodeVisitState.PENDING);
        for (N nextNode : graph.successors((Graph<N>) node)) {
            if (canTraverseWithoutReusingEdge(graph, nextNode, previousNode) && subgraphHasCycle(graph, visitedNodes, nextNode, node)) {
                return true;
            }
        }
        visitedNodes.put(node, NodeVisitState.COMPLETE);
        return false;
    }

    private static boolean canTraverseWithoutReusingEdge(Graph<?> graph, Object nextNode, @CheckForNull Object previousNode) {
        if (graph.isDirected() || !Objects.equal(previousNode, nextNode)) {
            return true;
        }
        return false;
    }

    /* JADX WARN: Multi-variable type inference failed */
    public static <N> Graph<N> transitiveClosure(Graph<N> graph) {
        StandardMutableGraph standardMutableGraphBuild = GraphBuilder.from(graph).allowsSelfLoops(true).build();
        if (graph.isDirected()) {
            for (N n : graph.nodes()) {
                Iterator it = reachableNodes(graph, n).iterator();
                while (it.hasNext()) {
                    standardMutableGraphBuild.putEdge(n, it.next());
                }
            }
        } else {
            HashSet hashSet = new HashSet();
            for (N n2 : graph.nodes()) {
                if (!hashSet.contains(n2)) {
                    Set setReachableNodes = reachableNodes(graph, n2);
                    hashSet.addAll(setReachableNodes);
                    int i = 1;
                    for (Object obj : setReachableNodes) {
                        int i2 = i + 1;
                        Iterator it2 = Iterables.limit(setReachableNodes, i).iterator();
                        while (it2.hasNext()) {
                            standardMutableGraphBuild.putEdge(obj, it2.next());
                        }
                        i = i2;
                    }
                }
            }
        }
        return standardMutableGraphBuild;
    }

    public static <N> Set<N> reachableNodes(Graph<N> graph, N node) {
        Preconditions.checkArgument(graph.nodes().contains(node), "Node %s is not an element of this graph.", node);
        return ImmutableSet.copyOf(Traverser.forGraph(graph).breadthFirst((Traverser) node));
    }

    public static <N> Graph<N> transpose(Graph<N> graph) {
        if (!graph.isDirected()) {
            return graph;
        }
        if (!(graph instanceof TransposedGraph)) {
            return new TransposedGraph(graph);
        }
        return ((TransposedGraph) graph).graph;
    }

    public static <N, V> ValueGraph<N, V> transpose(ValueGraph<N, V> graph) {
        if (!graph.isDirected()) {
            return graph;
        }
        if (!(graph instanceof TransposedValueGraph)) {
            return new TransposedValueGraph(graph);
        }
        return ((TransposedValueGraph) graph).graph;
    }

    public static <N, E> Network<N, E> transpose(Network<N, E> network) {
        if (!network.isDirected()) {
            return network;
        }
        if (!(network instanceof TransposedNetwork)) {
            return new TransposedNetwork(network);
        }
        return ((TransposedNetwork) network).network;
    }

    static <N> EndpointPair<N> transpose(EndpointPair<N> endpoints) {
        if (endpoints.isOrdered()) {
            return EndpointPair.ordered(endpoints.target(), endpoints.source());
        }
        return endpoints;
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class TransposedGraph<N> extends ForwardingGraph<N> {
        private final Graph<N> graph;

        /* JADX WARN: Multi-variable type inference failed */
        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.PredecessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
        public /* bridge */ /* synthetic */ Iterable predecessors(Object obj) {
            return predecessors((TransposedGraph<N>) obj);
        }

        /* JADX WARN: Multi-variable type inference failed */
        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.SuccessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
        public /* bridge */ /* synthetic */ Iterable successors(Object obj) {
            return successors((TransposedGraph<N>) obj);
        }

        TransposedGraph(Graph<N> graph) {
            this.graph = graph;
        }

        /* JADX INFO: Access modifiers changed from: package-private */
        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingGraph
        public Graph<N> delegate() {
            return this.graph;
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.PredecessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
        public Set<N> predecessors(N node) {
            return delegate().successors((Graph<N>) node);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.SuccessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
        public Set<N> successors(N node) {
            return delegate().predecessors((Graph<N>) node);
        }

        /* renamed from: vendor.vivoservices.x.com.google.common.graph.Graphs$TransposedGraph$1, reason: invalid class name */
        class AnonymousClass1 extends IncidentEdgeSet<N> {
            AnonymousClass1(BaseGraph baseGraph, Object obj) {
                super(baseGraph, obj);
            }

            @Override // java.util.AbstractCollection, java.util.Collection, java.lang.Iterable, java.util.Set
            public Iterator<EndpointPair<N>> iterator() {
                return Iterators.transform(TransposedGraph.this.delegate().incidentEdges(this.node).iterator(), new Function() { // from class: vendor.vivoservices.x.com.google.common.graph.Graphs$TransposedGraph$1$$ExternalSyntheticLambda0
                    @Override // vendor.vivoservices.x.com.google.common.base.Function
                    public final Object apply(Object obj) {
                        return this.f$0.m6436x77e5922a((EndpointPair) obj);
                    }
                });
            }

            /* renamed from: lambda$iterator$0$vendor-vivoservices-x-com-google-common-graph-Graphs$TransposedGraph$1, reason: not valid java name */
            /* synthetic */ EndpointPair m6436x77e5922a(EndpointPair edge) {
                return EndpointPair.of((Graph<?>) TransposedGraph.this.delegate(), edge.nodeV(), edge.nodeU());
            }
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingGraph, vendor.vivoservices.x.com.google.common.graph.AbstractGraph, vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph
        public Set<EndpointPair<N>> incidentEdges(N node) {
            return new AnonymousClass1(this, node);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingGraph, vendor.vivoservices.x.com.google.common.graph.AbstractGraph, vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph
        public int inDegree(N node) {
            return delegate().outDegree(node);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingGraph, vendor.vivoservices.x.com.google.common.graph.AbstractGraph, vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph
        public int outDegree(N node) {
            return delegate().inDegree(node);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingGraph, vendor.vivoservices.x.com.google.common.graph.AbstractGraph, vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph
        public boolean hasEdgeConnecting(N nodeU, N nodeV) {
            return delegate().hasEdgeConnecting(nodeV, nodeU);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingGraph, vendor.vivoservices.x.com.google.common.graph.AbstractGraph, vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph
        public boolean hasEdgeConnecting(EndpointPair<N> endpoints) {
            return delegate().hasEdgeConnecting(Graphs.transpose(endpoints));
        }
    }

    private static class TransposedValueGraph<N, V> extends ForwardingValueGraph<N, V> {
        private final ValueGraph<N, V> graph;

        /* JADX WARN: Multi-variable type inference failed */
        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingValueGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.PredecessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
        public /* bridge */ /* synthetic */ Iterable predecessors(Object obj) {
            return predecessors((TransposedValueGraph<N, V>) obj);
        }

        /* JADX WARN: Multi-variable type inference failed */
        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingValueGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.SuccessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
        public /* bridge */ /* synthetic */ Iterable successors(Object obj) {
            return successors((TransposedValueGraph<N, V>) obj);
        }

        TransposedValueGraph(ValueGraph<N, V> graph) {
            this.graph = graph;
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingValueGraph
        ValueGraph<N, V> delegate() {
            return this.graph;
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingValueGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.PredecessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
        public Set<N> predecessors(N node) {
            return delegate().successors((ValueGraph<N, V>) node);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingValueGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph, vendor.vivoservices.x.com.google.common.graph.SuccessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
        public Set<N> successors(N node) {
            return delegate().predecessors((ValueGraph<N, V>) node);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingValueGraph, vendor.vivoservices.x.com.google.common.graph.AbstractValueGraph, vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph
        public int inDegree(N node) {
            return delegate().outDegree(node);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingValueGraph, vendor.vivoservices.x.com.google.common.graph.AbstractValueGraph, vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph
        public int outDegree(N node) {
            return delegate().inDegree(node);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingValueGraph, vendor.vivoservices.x.com.google.common.graph.AbstractValueGraph, vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph
        public boolean hasEdgeConnecting(N nodeU, N nodeV) {
            return delegate().hasEdgeConnecting(nodeV, nodeU);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingValueGraph, vendor.vivoservices.x.com.google.common.graph.AbstractValueGraph, vendor.vivoservices.x.com.google.common.graph.AbstractBaseGraph, vendor.vivoservices.x.com.google.common.graph.BaseGraph
        public boolean hasEdgeConnecting(EndpointPair<N> endpoints) {
            return delegate().hasEdgeConnecting(Graphs.transpose(endpoints));
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingValueGraph, vendor.vivoservices.x.com.google.common.graph.ValueGraph
        @CheckForNull
        public V edgeValueOrDefault(N nodeU, N nodeV, @CheckForNull V defaultValue) {
            return delegate().edgeValueOrDefault(nodeV, nodeU, defaultValue);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingValueGraph, vendor.vivoservices.x.com.google.common.graph.ValueGraph
        @CheckForNull
        public V edgeValueOrDefault(EndpointPair<N> endpoints, @CheckForNull V defaultValue) {
            return delegate().edgeValueOrDefault(Graphs.transpose(endpoints), defaultValue);
        }
    }

    private static class TransposedNetwork<N, E> extends ForwardingNetwork<N, E> {
        private final Network<N, E> network;

        /* JADX WARN: Multi-variable type inference failed */
        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork, vendor.vivoservices.x.com.google.common.graph.Network, vendor.vivoservices.x.com.google.common.graph.PredecessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
        public /* bridge */ /* synthetic */ Iterable predecessors(Object obj) {
            return predecessors((TransposedNetwork<N, E>) obj);
        }

        /* JADX WARN: Multi-variable type inference failed */
        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork, vendor.vivoservices.x.com.google.common.graph.Network, vendor.vivoservices.x.com.google.common.graph.SuccessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
        public /* bridge */ /* synthetic */ Iterable successors(Object obj) {
            return successors((TransposedNetwork<N, E>) obj);
        }

        TransposedNetwork(Network<N, E> network) {
            this.network = network;
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork
        Network<N, E> delegate() {
            return this.network;
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork, vendor.vivoservices.x.com.google.common.graph.Network, vendor.vivoservices.x.com.google.common.graph.PredecessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
        public Set<N> predecessors(N node) {
            return delegate().successors((Network<N, E>) node);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork, vendor.vivoservices.x.com.google.common.graph.Network, vendor.vivoservices.x.com.google.common.graph.SuccessorsFunction, vendor.vivoservices.x.com.google.common.graph.Graph
        public Set<N> successors(N node) {
            return delegate().predecessors((Network<N, E>) node);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork, vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
        public int inDegree(N node) {
            return delegate().outDegree(node);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork, vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
        public int outDegree(N node) {
            return delegate().inDegree(node);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork, vendor.vivoservices.x.com.google.common.graph.Network
        public Set<E> inEdges(N node) {
            return delegate().outEdges(node);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork, vendor.vivoservices.x.com.google.common.graph.Network
        public Set<E> outEdges(N node) {
            return delegate().inEdges(node);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork, vendor.vivoservices.x.com.google.common.graph.Network
        public EndpointPair<N> incidentNodes(E edge) {
            EndpointPair<N> endpointPair = delegate().incidentNodes(edge);
            return EndpointPair.of((Network<?, ?>) this.network, (Object) endpointPair.nodeV(), (Object) endpointPair.nodeU());
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork, vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
        public Set<E> edgesConnecting(N nodeU, N nodeV) {
            return delegate().edgesConnecting(nodeV, nodeU);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork, vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
        public Set<E> edgesConnecting(EndpointPair<N> endpoints) {
            return delegate().edgesConnecting(Graphs.transpose(endpoints));
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork, vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
        @CheckForNull
        public E edgeConnectingOrNull(N nodeU, N nodeV) {
            return delegate().edgeConnectingOrNull(nodeV, nodeU);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork, vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
        @CheckForNull
        public E edgeConnectingOrNull(EndpointPair<N> endpoints) {
            return delegate().edgeConnectingOrNull(Graphs.transpose(endpoints));
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork, vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
        public boolean hasEdgeConnecting(N nodeU, N nodeV) {
            return delegate().hasEdgeConnecting(nodeV, nodeU);
        }

        @Override // vendor.vivoservices.x.com.google.common.graph.ForwardingNetwork, vendor.vivoservices.x.com.google.common.graph.AbstractNetwork, vendor.vivoservices.x.com.google.common.graph.Network
        public boolean hasEdgeConnecting(EndpointPair<N> endpoints) {
            return delegate().hasEdgeConnecting(Graphs.transpose(endpoints));
        }
    }

    public static <N> MutableGraph<N> inducedSubgraph(Graph<N> graph, Iterable<? extends N> iterable) {
        StandardMutableGraph standardMutableGraph;
        if (iterable instanceof Collection) {
            standardMutableGraph = (MutableGraph<N>) GraphBuilder.from(graph).expectedNodeCount(((Collection) iterable).size()).build();
        } else {
            standardMutableGraph = (MutableGraph<N>) GraphBuilder.from(graph).build();
        }
        Iterator<? extends N> it = iterable.iterator();
        while (it.hasNext()) {
            standardMutableGraph.addNode(it.next());
        }
        for (N n : standardMutableGraph.nodes()) {
            for (N n2 : graph.successors((Graph<N>) n)) {
                if (standardMutableGraph.nodes().contains(n2)) {
                    standardMutableGraph.putEdge(n, n2);
                }
            }
        }
        return standardMutableGraph;
    }

    /* JADX WARN: Multi-variable type inference failed */
    public static <N, V> MutableValueGraph<N, V> inducedSubgraph(ValueGraph<N, V> valueGraph, Iterable<? extends N> iterable) {
        MutableValueGraph mutableValueGraph;
        if (iterable instanceof Collection) {
            mutableValueGraph = (MutableValueGraph<N, V>) ValueGraphBuilder.from(valueGraph).expectedNodeCount(((Collection) iterable).size()).build();
        } else {
            mutableValueGraph = (MutableValueGraph<N, V>) ValueGraphBuilder.from(valueGraph).build();
        }
        Iterator<? extends N> it = iterable.iterator();
        while (it.hasNext()) {
            mutableValueGraph.addNode(it.next());
        }
        for (N n : mutableValueGraph.nodes()) {
            for (N n2 : valueGraph.successors((ValueGraph<N, V>) n)) {
                if (mutableValueGraph.nodes().contains(n2)) {
                    mutableValueGraph.putEdgeValue(n, n2, java.util.Objects.requireNonNull(valueGraph.edgeValueOrDefault(n, n2, null)));
                }
            }
        }
        return (MutableValueGraph<N, V>) mutableValueGraph;
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r2v2, types: [java.lang.Object] */
    public static <N, E> MutableNetwork<N, E> inducedSubgraph(Network<N, E> network, Iterable<? extends N> iterable) {
        MutableNetwork mutableNetwork;
        if (iterable instanceof Collection) {
            mutableNetwork = (MutableNetwork<N, E>) NetworkBuilder.from(network).expectedNodeCount(((Collection) iterable).size()).build();
        } else {
            mutableNetwork = (MutableNetwork<N, E>) NetworkBuilder.from(network).build();
        }
        Iterator<? extends N> it = iterable.iterator();
        while (it.hasNext()) {
            mutableNetwork.addNode(it.next());
        }
        for (?? r2 : mutableNetwork.nodes()) {
            for (E e : network.outEdges(r2)) {
                Object objAdjacentNode = network.incidentNodes(e).adjacentNode(r2);
                if (mutableNetwork.nodes().contains(objAdjacentNode)) {
                    mutableNetwork.addEdge(r2, objAdjacentNode, e);
                }
            }
        }
        return (MutableNetwork<N, E>) mutableNetwork;
    }

    public static <N> MutableGraph<N> copyOf(Graph<N> graph) {
        MutableGraph<N> mutableGraph = (MutableGraph<N>) GraphBuilder.from(graph).expectedNodeCount(graph.nodes().size()).build();
        Iterator<N> it = graph.nodes().iterator();
        while (it.hasNext()) {
            mutableGraph.addNode(it.next());
        }
        for (EndpointPair<N> endpointPair : graph.edges()) {
            mutableGraph.putEdge(endpointPair.nodeU(), endpointPair.nodeV());
        }
        return mutableGraph;
    }

    /* JADX WARN: Multi-variable type inference failed */
    public static <N, V> MutableValueGraph<N, V> copyOf(ValueGraph<N, V> valueGraph) {
        StandardMutableValueGraph standardMutableValueGraph = (MutableValueGraph<N, V>) ValueGraphBuilder.from(valueGraph).expectedNodeCount(valueGraph.nodes().size()).build();
        Iterator<N> it = valueGraph.nodes().iterator();
        while (it.hasNext()) {
            standardMutableValueGraph.addNode(it.next());
        }
        for (EndpointPair<N> endpointPair : valueGraph.edges()) {
            standardMutableValueGraph.putEdgeValue(endpointPair.nodeU(), endpointPair.nodeV(), java.util.Objects.requireNonNull(valueGraph.edgeValueOrDefault(endpointPair.nodeU(), endpointPair.nodeV(), null)));
        }
        return standardMutableValueGraph;
    }

    public static <N, E> MutableNetwork<N, E> copyOf(Network<N, E> network) {
        MutableNetwork<N, E> mutableNetwork = (MutableNetwork<N, E>) NetworkBuilder.from(network).expectedNodeCount(network.nodes().size()).expectedEdgeCount(network.edges().size()).build();
        Iterator<N> it = network.nodes().iterator();
        while (it.hasNext()) {
            mutableNetwork.addNode(it.next());
        }
        for (E e : network.edges()) {
            EndpointPair<N> endpointPairIncidentNodes = network.incidentNodes(e);
            mutableNetwork.addEdge(endpointPairIncidentNodes.nodeU(), endpointPairIncidentNodes.nodeV(), e);
        }
        return mutableNetwork;
    }

    static int checkNonNegative(int value) {
        Preconditions.checkArgument(value >= 0, "Not true that %s is non-negative.", value);
        return value;
    }

    static long checkNonNegative(long value) {
        Preconditions.checkArgument(value >= 0, "Not true that %s is non-negative.", value);
        return value;
    }

    static int checkPositive(int value) {
        Preconditions.checkArgument(value > 0, "Not true that %s is positive.", value);
        return value;
    }

    static long checkPositive(long value) {
        Preconditions.checkArgument(value > 0, "Not true that %s is positive.", value);
        return value;
    }
}
