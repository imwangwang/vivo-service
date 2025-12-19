package vendor.vivoservices.x.com.google.common.escape;

import com.google.errorprone.annotations.DoNotMock;
import vendor.vivoservices.x.com.google.common.base.Function;

@DoNotMock("Use Escapers.nullEscaper() or another methods from the *Escapers classes")
@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public abstract class Escaper {
    private final Function<String, String> asFunction = new Function() { // from class: vendor.vivoservices.x.com.google.common.escape.Escaper$$ExternalSyntheticLambda0
        @Override // vendor.vivoservices.x.com.google.common.base.Function
        public final Object apply(Object obj) {
            return this.f$0.escape((String) obj);
        }
    };

    public abstract String escape(String str);

    protected Escaper() {
    }

    public final Function<String, String> asFunction() {
        return this.asFunction;
    }
}
