package vendor.vivoservices.x.com.google.common.graph;

import vendor.vivoservices.x.com.google.common.base.Optional;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
abstract class AbstractGraphBuilder<N> {
    final boolean directed;
    boolean allowsSelfLoops = false;
    ElementOrder<N> nodeOrder = ElementOrder.insertion();
    ElementOrder<N> incidentEdgeOrder = ElementOrder.unordered();
    Optional<Integer> expectedNodeCount = Optional.absent();

    AbstractGraphBuilder(boolean directed) {
        this.directed = directed;
    }
}
