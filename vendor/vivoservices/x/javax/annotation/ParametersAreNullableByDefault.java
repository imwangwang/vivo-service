package vendor.vivoservices.x.javax.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import vendor.vivoservices.x.javax.annotation.meta.TypeQualifierDefault;

@Nullable
@TypeQualifierDefault({ElementType.PARAMETER})
@Documented
@Retention(RetentionPolicy.RUNTIME)
/* loaded from: classes2.dex */
public @interface ParametersAreNullableByDefault {
}
