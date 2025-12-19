package com.vivo.services.aod.graphics;

/* loaded from: classes.dex */
public class ColorBGR extends Color {
    public ColorBGR(int bgr) {
        super(bgr, true);
    }

    @Override // com.vivo.services.aod.graphics.Color
    public int value() {
        return abgr();
    }
}
