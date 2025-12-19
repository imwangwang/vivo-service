package vendor.vivoservices.x.com.google.common.cache;

import java.util.concurrent.atomic.AtomicLong;
import vendor.vivoservices.x.com.google.common.base.Supplier;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
final class LongAddables {
    private static final Supplier<LongAddable> SUPPLIER;

    LongAddables() {
    }

    static {
        Supplier<LongAddable> supplier;
        try {
            new LongAdder();
            supplier = new Supplier<LongAddable>() { // from class: vendor.vivoservices.x.com.google.common.cache.LongAddables.1
                @Override // vendor.vivoservices.x.com.google.common.base.Supplier
                public LongAddable get() {
                    return new LongAdder();
                }
            };
        } catch (Throwable th) {
            supplier = new Supplier<LongAddable>() { // from class: vendor.vivoservices.x.com.google.common.cache.LongAddables.2
                @Override // vendor.vivoservices.x.com.google.common.base.Supplier
                public LongAddable get() {
                    return new PureJavaLongAddable();
                }
            };
        }
        SUPPLIER = supplier;
    }

    public static LongAddable create() {
        return SUPPLIER.get();
    }

    private static final class PureJavaLongAddable extends AtomicLong implements LongAddable {
        private PureJavaLongAddable() {
        }

        @Override // vendor.vivoservices.x.com.google.common.cache.LongAddable
        public void increment() {
            getAndIncrement();
        }

        @Override // vendor.vivoservices.x.com.google.common.cache.LongAddable
        public void add(long x) {
            getAndAdd(x);
        }

        @Override // vendor.vivoservices.x.com.google.common.cache.LongAddable
        public long sum() {
            return get();
        }
    }
}
