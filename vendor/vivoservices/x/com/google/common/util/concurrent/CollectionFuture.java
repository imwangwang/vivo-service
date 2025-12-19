package vendor.vivoservices.x.com.google.common.util.concurrent;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import vendor.vivoservices.x.com.google.common.collect.ImmutableCollection;
import vendor.vivoservices.x.com.google.common.collect.Lists;
import vendor.vivoservices.x.com.google.common.util.concurrent.AggregateFuture;
import vendor.vivoservices.x.javax.annotation.CheckForNull;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
abstract class CollectionFuture<V, C> extends AggregateFuture<V, C> {

    @CheckForNull
    private List<Present<V>> values;

    abstract C combine(List<Present<V>> list);

    CollectionFuture(ImmutableCollection<? extends ListenableFuture<? extends V>> futures, boolean allMustSucceed) {
        List<Present<V>> values;
        super(futures, allMustSucceed, true);
        if (futures.isEmpty()) {
            values = Collections.emptyList();
        } else {
            values = Lists.newArrayListWithCapacity(futures.size());
        }
        for (int i = 0; i < futures.size(); i++) {
            values.add(null);
        }
        this.values = values;
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.AggregateFuture
    final void collectOneValue(int index, @ParametricNullness V returnValue) {
        List<Present<V>> localValues = this.values;
        if (localValues != null) {
            localValues.set(index, new Present<>(returnValue));
        }
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.AggregateFuture
    final void handleAllCompleted() {
        List<Present<V>> localValues = this.values;
        if (localValues != null) {
            set(combine(localValues));
        }
    }

    @Override // vendor.vivoservices.x.com.google.common.util.concurrent.AggregateFuture
    void releaseResources(AggregateFuture.ReleaseResourcesReason reason) {
        super.releaseResources(reason);
        this.values = null;
    }

    static final class ListFuture<V> extends CollectionFuture<V, List<V>> {
        ListFuture(ImmutableCollection<? extends ListenableFuture<? extends V>> futures, boolean allMustSucceed) {
            super(futures, allMustSucceed);
            init();
        }

        @Override // vendor.vivoservices.x.com.google.common.util.concurrent.CollectionFuture
        public List<V> combine(List<Present<V>> values) {
            List<V> result = Lists.newArrayListWithCapacity(values.size());
            Iterator<Present<V>> it = values.iterator();
            while (it.hasNext()) {
                Present<V> element = it.next();
                result.add(element != null ? element.value : null);
            }
            return Collections.unmodifiableList(result);
        }
    }

    private static final class Present<V> {

        @ParametricNullness
        final V value;

        Present(@ParametricNullness V value) {
            this.value = value;
        }
    }
}
