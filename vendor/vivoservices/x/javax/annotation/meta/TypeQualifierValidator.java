package vendor.vivoservices.x.javax.annotation.meta;

import java.lang.annotation.Annotation;
import vendor.vivoservices.x.javax.annotation.Nonnull;

/* loaded from: classes2.dex */
public interface TypeQualifierValidator<A extends Annotation> {
    @Nonnull
    When forConstantValue(@Nonnull A a, Object obj);
}
