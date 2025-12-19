package vendor.vivoservices.x.com.google.common.base;

import java.util.Collections;
import java.util.Set;
import vendor.vivoservices.x.javax.annotation.CheckForNull;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
final class Absent<T> extends Optional<T> {
    static final Absent<Object> INSTANCE = new Absent<>();
    private static final long serialVersionUID = 0;

    static <T> Optional<T> withType() {
        return INSTANCE;
    }

    private Absent() {
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public boolean isPresent() {
        return false;
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public T get() {
        throw new IllegalStateException("Optional.get() cannot be called on an absent value");
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public T or(T t) {
        return (T) Preconditions.checkNotNull(t, "use Optional.orNull() instead of Optional.or(null)");
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public Optional<T> or(Optional<? extends T> secondChoice) {
        return (Optional) Preconditions.checkNotNull(secondChoice);
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public T or(Supplier<? extends T> supplier) {
        return (T) Preconditions.checkNotNull(supplier.get(), "use Optional.orNull() instead of a Supplier that returns null");
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    @CheckForNull
    public T orNull() {
        return null;
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public Set<T> asSet() {
        return Collections.emptySet();
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public <V> Optional<V> transform(Function<? super T, V> function) {
        Preconditions.checkNotNull(function);
        return Optional.absent();
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public boolean equals(@CheckForNull Object object) {
        return object == this;
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public int hashCode() {
        return 2040732332;
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public String toString() {
        return "Optional.absent()";
    }

    private Object readResolve() {
        return INSTANCE;
    }
}
