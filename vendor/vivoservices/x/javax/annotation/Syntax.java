package vendor.vivoservices.x.javax.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import vendor.vivoservices.x.javax.annotation.meta.TypeQualifier;
import vendor.vivoservices.x.javax.annotation.meta.When;

@Documented
@Retention(RetentionPolicy.RUNTIME)
@TypeQualifier(applicableTo = String.class)
/* loaded from: classes2.dex */
public @interface Syntax {
    String value();

    When when() default When.ALWAYS;
}
