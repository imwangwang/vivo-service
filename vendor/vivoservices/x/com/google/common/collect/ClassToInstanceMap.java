package vendor.vivoservices.x.com.google.common.collect;

import com.google.errorprone.annotations.DoNotMock;
import java.util.Map;
import vendor.vivoservices.x.javax.annotation.CheckForNull;

@DoNotMock("Use ImmutableClassToInstanceMap or MutableClassToInstanceMap")
@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public interface ClassToInstanceMap<B> extends Map<Class<? extends B>, B> {
    @CheckForNull
    <T extends B> T getInstance(Class<T> cls);

    @CheckForNull
    <T extends B> T putInstance(Class<T> cls, @ParametricNullness T t);
}
