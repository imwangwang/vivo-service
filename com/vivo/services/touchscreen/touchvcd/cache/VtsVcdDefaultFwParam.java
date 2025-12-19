package com.vivo.services.touchscreen.touchvcd.cache;

import android.util.Pools;
import java.nio.ByteBuffer;

/* loaded from: classes.dex */
public class VtsVcdDefaultFwParam extends AbsVtsVcdFwParam {
    private static final Pools.SynchronizedPool<VtsVcdDefaultFwParam> sPool = new Pools.SynchronizedPool<>(20);

    private VtsVcdDefaultFwParam() {
    }

    public static AbsVtsVcdFwParam obtain() {
        VtsVcdDefaultFwParam cache = (VtsVcdDefaultFwParam) sPool.acquire();
        return cache != null ? cache : new VtsVcdDefaultFwParam();
    }

    @Override // com.vivo.services.touchscreen.touchvcd.cache.AbsVtsVcdFwParam
    public void recycle() {
        clear();
        sPool.release(this);
    }

    @Override // com.vivo.services.touchscreen.touchvcd.cache.AbsVtsVcdFwParam
    public void fillFwParam(ByteBuffer response) {
        int maxLen = response.getInt();
        response.getInt();
        checkBorder(response, maxLen, 0, 0);
    }

    @Override // com.vivo.services.touchscreen.touchvcd.cache.AbsVtsVcdFwParam
    public void initialize(AbsVtsVcdFwParam absFwParam) {
    }
}
