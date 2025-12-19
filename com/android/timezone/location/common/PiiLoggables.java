package com.android.timezone.location.common;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.Function;

/* loaded from: classes.dex */
public final class PiiLoggables {
    static final String NULL_STRING = "null";
    static final String REDACTED_STRING = "<redacted>";

    public interface PiiLoggableValue<V> extends PiiLoggable {
        V get();
    }

    private PiiLoggables() {
    }

    public static <V extends PiiLoggable> Function<V, String> toPiiStringFunction() {
        return new Function() { // from class: com.android.timezone.location.common.PiiLoggables$$ExternalSyntheticLambda0
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return PiiLoggable.toPiiString((PiiLoggable) obj);
            }
        };
    }

    public static <V> PiiLoggableValue<V> fromPiiValue(V value) {
        return new PiiLoggableValue<V>(value) { // from class: com.android.timezone.location.common.PiiLoggables.1PiiLoggableValueImpl
            private final V mValue;

            {
                this.mValue = value;
            }

            @Override // com.android.timezone.location.common.PiiLoggables.PiiLoggableValue
            public V get() {
                return this.mValue;
            }

            @Override // com.android.timezone.location.common.PiiLoggable
            public String toPiiString() {
                return String.valueOf(this.mValue);
            }

            @Override // com.android.timezone.location.common.PiiLoggable
            public String toString() {
                return this.mValue == null ? "null" : PiiLoggables.REDACTED_STRING;
            }

            public boolean equals(Object o) {
                if (this == o) {
                    return true;
                }
                if (o == null || getClass() != o.getClass()) {
                    return false;
                }
                C1PiiLoggableValueImpl<?> that = (C1PiiLoggableValueImpl) o;
                return Objects.equals(this.mValue, that.mValue);
            }

            public int hashCode() {
                return Objects.hash(this.mValue);
            }
        };
    }

    public static PiiLoggable fromString(String s) {
        return new PiiLoggable(s) { // from class: com.android.timezone.location.common.PiiLoggables.1PiiLoggableString
            private final String mString;

            {
                this.mString = s;
            }

            @Override // com.android.timezone.location.common.PiiLoggable
            public String toPiiString() {
                return toString();
            }

            @Override // com.android.timezone.location.common.PiiLoggable
            public String toString() {
                return String.valueOf(this.mString);
            }

            public boolean equals(Object o) {
                if (this == o) {
                    return true;
                }
                if (o == null || getClass() != o.getClass()) {
                    return false;
                }
                C1PiiLoggableString that = (C1PiiLoggableString) o;
                return Objects.equals(this.mString, that.mString);
            }

            public int hashCode() {
                return Objects.hash(this.mString);
            }
        };
    }

    public static PiiLoggable fromTemplate(String template, PiiLoggable... piiLoggables) {
        return new PiiLoggable(template, piiLoggables) { // from class: com.android.timezone.location.common.PiiLoggables.1TemplatedPiiLoggable
            private final PiiLoggable[] mLoggables;
            private final String mTemplate;

            {
                this.mTemplate = (String) Objects.requireNonNull(template);
                this.mLoggables = (PiiLoggable[]) Objects.requireNonNull(piiLoggables);
            }

            @Override // com.android.timezone.location.common.PiiLoggable
            public String toString() {
                return String.format(this.mTemplate, this.mLoggables);
            }

            @Override // com.android.timezone.location.common.PiiLoggable
            public String toPiiString() {
                return PiiLoggables.formatPiiString(this.mTemplate, this.mLoggables);
            }

            public boolean equals(Object o) {
                if (this == o) {
                    return true;
                }
                if (o == null || getClass() != o.getClass()) {
                    return false;
                }
                C1TemplatedPiiLoggable that = (C1TemplatedPiiLoggable) o;
                if (this.mTemplate.equals(that.mTemplate) && Arrays.equals(this.mLoggables, that.mLoggables)) {
                    return true;
                }
                return false;
            }

            public int hashCode() {
                int result = Objects.hash(this.mTemplate);
                return (result * 31) + Arrays.hashCode(this.mLoggables);
            }
        };
    }

    public static String formatPiiString(String format, PiiLoggable... piiLoggables) {
        String[] strings = new String[piiLoggables.length];
        for (int i = 0; i < strings.length; i++) {
            PiiLoggable piiLoggable = piiLoggables[i];
            strings[i] = PiiLoggable.toPiiString(piiLoggable);
        }
        return String.format(format, strings);
    }
}
