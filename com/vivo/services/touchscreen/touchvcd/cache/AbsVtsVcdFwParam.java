package com.vivo.services.touchscreen.touchvcd.cache;

import java.nio.ByteBuffer;

/* loaded from: classes.dex */
public abstract class AbsVtsVcdFwParam {
    public void recycle() {
    }

    public void clear() {
    }

    public void fillFwParam(ByteBuffer response) {
    }

    public void initialize(AbsVtsVcdFwParam fwParam) {
    }

    public boolean checkBorder(ByteBuffer response, int maxLen, int len, int count) {
        if (count >= len) {
            for (int i = 0; i < maxLen - len; i++) {
                response.get();
            }
            return true;
        }
        return false;
    }
}
