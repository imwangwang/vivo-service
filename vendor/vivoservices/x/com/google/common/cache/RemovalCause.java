package vendor.vivoservices.x.com.google.common.cache;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public enum RemovalCause {
    EXPLICIT { // from class: vendor.vivoservices.x.com.google.common.cache.RemovalCause.1
        @Override // vendor.vivoservices.x.com.google.common.cache.RemovalCause
        boolean wasEvicted() {
            return false;
        }
    },
    REPLACED { // from class: vendor.vivoservices.x.com.google.common.cache.RemovalCause.2
        @Override // vendor.vivoservices.x.com.google.common.cache.RemovalCause
        boolean wasEvicted() {
            return false;
        }
    },
    COLLECTED { // from class: vendor.vivoservices.x.com.google.common.cache.RemovalCause.3
        @Override // vendor.vivoservices.x.com.google.common.cache.RemovalCause
        boolean wasEvicted() {
            return true;
        }
    },
    EXPIRED { // from class: vendor.vivoservices.x.com.google.common.cache.RemovalCause.4
        @Override // vendor.vivoservices.x.com.google.common.cache.RemovalCause
        boolean wasEvicted() {
            return true;
        }
    },
    SIZE { // from class: vendor.vivoservices.x.com.google.common.cache.RemovalCause.5
        @Override // vendor.vivoservices.x.com.google.common.cache.RemovalCause
        boolean wasEvicted() {
            return true;
        }
    };

    abstract boolean wasEvicted();
}
