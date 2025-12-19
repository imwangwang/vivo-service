package vendor.vivoservices.x.javax.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import vendor.vivoservices.x.javax.annotation.meta.TypeQualifier;
import vendor.vivoservices.x.javax.annotation.meta.TypeQualifierValidator;
import vendor.vivoservices.x.javax.annotation.meta.When;

@TypeQualifier
@Documented
@Retention(RetentionPolicy.RUNTIME)
/* loaded from: classes2.dex */
public @interface Nonnull {
    When when() default When.ALWAYS;

    public static class Checker implements TypeQualifierValidator<Nonnull> {
        @Override // vendor.vivoservices.x.javax.annotation.meta.TypeQualifierValidator
        public When forConstantValue(Nonnull qualifierqualifierArgument, Object value) {
            if (value == null) {
                return When.NEVER;
            }
            return When.ALWAYS;
        }
    }
}
