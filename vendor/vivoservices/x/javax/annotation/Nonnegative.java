package vendor.vivoservices.x.javax.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import vendor.vivoservices.x.javax.annotation.meta.TypeQualifier;
import vendor.vivoservices.x.javax.annotation.meta.TypeQualifierValidator;
import vendor.vivoservices.x.javax.annotation.meta.When;

@TypeQualifier(applicableTo = Number.class)
@Documented
@Retention(RetentionPolicy.RUNTIME)
/* loaded from: classes2.dex */
public @interface Nonnegative {
    When when() default When.ALWAYS;

    public static class Checker implements TypeQualifierValidator<Nonnegative> {
        @Override // vendor.vivoservices.x.javax.annotation.meta.TypeQualifierValidator
        public When forConstantValue(Nonnegative annotation, Object v) {
            boolean isNegative;
            if (!(v instanceof Number)) {
                return When.NEVER;
            }
            Number value = (Number) v;
            if (value instanceof Long) {
                isNegative = value.longValue() < 0;
            } else {
                boolean isNegative2 = value instanceof Double;
                if (isNegative2) {
                    isNegative = value.doubleValue() < 0.0d;
                } else {
                    boolean isNegative3 = value instanceof Float;
                    if (isNegative3) {
                        isNegative = value.floatValue() < 0.0f;
                    } else {
                        isNegative = value.intValue() < 0;
                    }
                }
            }
            if (isNegative) {
                return When.NEVER;
            }
            return When.ALWAYS;
        }
    }
}
