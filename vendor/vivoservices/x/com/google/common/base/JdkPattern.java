package vendor.vivoservices.x.com.google.common.base;

import java.io.Serializable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
final class JdkPattern extends CommonPattern implements Serializable {
    private static final long serialVersionUID = 0;
    private final Pattern pattern;

    JdkPattern(Pattern pattern) {
        this.pattern = (Pattern) Preconditions.checkNotNull(pattern);
    }

    @Override // vendor.vivoservices.x.com.google.common.base.CommonPattern
    public CommonMatcher matcher(CharSequence t) {
        return new JdkMatcher(this.pattern.matcher(t));
    }

    @Override // vendor.vivoservices.x.com.google.common.base.CommonPattern
    public String pattern() {
        return this.pattern.pattern();
    }

    @Override // vendor.vivoservices.x.com.google.common.base.CommonPattern
    public int flags() {
        return this.pattern.flags();
    }

    @Override // vendor.vivoservices.x.com.google.common.base.CommonPattern
    public String toString() {
        return this.pattern.toString();
    }

    private static final class JdkMatcher extends CommonMatcher {
        final Matcher matcher;

        JdkMatcher(Matcher matcher) {
            this.matcher = (Matcher) Preconditions.checkNotNull(matcher);
        }

        @Override // vendor.vivoservices.x.com.google.common.base.CommonMatcher
        public boolean matches() {
            return this.matcher.matches();
        }

        @Override // vendor.vivoservices.x.com.google.common.base.CommonMatcher
        public boolean find() {
            return this.matcher.find();
        }

        @Override // vendor.vivoservices.x.com.google.common.base.CommonMatcher
        public boolean find(int index) {
            return this.matcher.find(index);
        }

        @Override // vendor.vivoservices.x.com.google.common.base.CommonMatcher
        public String replaceAll(String replacement) {
            return this.matcher.replaceAll(replacement);
        }

        @Override // vendor.vivoservices.x.com.google.common.base.CommonMatcher
        public int end() {
            return this.matcher.end();
        }

        @Override // vendor.vivoservices.x.com.google.common.base.CommonMatcher
        public int start() {
            return this.matcher.start();
        }
    }
}
