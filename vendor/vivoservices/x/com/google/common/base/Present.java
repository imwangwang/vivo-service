package vendor.vivoservices.x.com.google.common.base;

import java.util.Collections;
import java.util.Set;
import vendor.vivoservices.x.javax.annotation.CheckForNull;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
final class Present<T> extends Optional<T> {
    private static final long serialVersionUID = 0;
    private final T reference;

    Present(T reference) {
        this.reference = reference;
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public boolean isPresent() {
        return true;
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public T get() {
        return this.reference;
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public T or(T defaultValue) {
        Preconditions.checkNotNull(defaultValue, "use Optional.orNull() instead of Optional.or(null)");
        return this.reference;
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public Optional<T> or(Optional<? extends T> secondChoice) {
        Preconditions.checkNotNull(secondChoice);
        return this;
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public T or(Supplier<? extends T> supplier) {
        Preconditions.checkNotNull(supplier);
        return this.reference;
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public T orNull() {
        return this.reference;
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public Set<T> asSet() {
        return Collections.singleton(this.reference);
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public <V> Optional<V> transform(Function<? super T, V> function) {
        return new Present(Preconditions.checkNotNull(function.apply(this.reference), "the Function passed to Optional.transform() must not return null."));
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public boolean equals(@CheckForNull Object object) {
        if (object instanceof Present) {
            Present<?> other = (Present) object;
            return this.reference.equals(other.reference);
        }
        return false;
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public int hashCode() {
        return this.reference.hashCode() + 1502476572;
    }

    @Override // vendor.vivoservices.x.com.google.common.base.Optional
    public String toString() {
        return "Optional.of(" + this.reference + ")";
    }
}
