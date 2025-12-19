package vendor.vivoservices.x.com.google.common.util.concurrent;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import vendor.vivoservices.x.javax.annotation.Nonnull;
import vendor.vivoservices.x.javax.annotation.meta.TypeQualifierDefault;

@Target({ElementType.TYPE})
@TypeQualifierDefault({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})
@Nonnull
@Retention(RetentionPolicy.RUNTIME)
/* loaded from: classes2.dex */
@interface ElementTypesAreNonnullByDefault {
}
