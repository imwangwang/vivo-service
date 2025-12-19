package vendor.vivoservices.x.com.google.common.base;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public abstract class Ticker {
    private static final Ticker SYSTEM_TICKER = new Ticker() { // from class: vendor.vivoservices.x.com.google.common.base.Ticker.1
        @Override // vendor.vivoservices.x.com.google.common.base.Ticker
        public long read() {
            return System.nanoTime();
        }
    };

    public abstract long read();

    protected Ticker() {
    }

    public static Ticker systemTicker() {
        return SYSTEM_TICKER;
    }
}
