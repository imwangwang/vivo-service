package vendor.vivoservices.x.javax.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import vendor.vivoservices.x.javax.annotation.meta.TypeQualifier;
import vendor.vivoservices.x.javax.annotation.meta.When;

@Documented
@Retention(RetentionPolicy.RUNTIME)
@TypeQualifier
/* loaded from: classes2.dex */
public @interface PropertyKey {
    When when() default When.ALWAYS;
}
