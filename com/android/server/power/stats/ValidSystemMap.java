package com.android.server.power.stats;

import java.util.HashMap;
import java.util.Map;

/* loaded from: classes.dex */
public final class ValidSystemMap {
    private static final ValidSystemMap sInstance = new ValidSystemMap();
    private final Map<String, Integer> mSystemMap = new HashMap();

    public static ValidSystemMap getInstance() {
        return sInstance;
    }

    public boolean containsKey(String key) {
        return this.mSystemMap.containsKey(key);
    }

    public String toString() {
        return this.mSystemMap.keySet().toString();
    }

    private ValidSystemMap() {
        this.mSystemMap.put("com.vivo.gamecube", 1000);
        this.mSystemMap.put("com.vivo.smartshot", 1000);
        this.mSystemMap.put("com.mobile.cos.iroaming", 1000);
        this.mSystemMap.put("com.android.server.telecom", 1000);
        this.mSystemMap.put("com.android.bbklog", 1000);
        this.mSystemMap.put("com.vivo.vibrator4d", 1000);
        this.mSystemMap.put("com.vivo.vtouch", 1000);
        this.mSystemMap.put("com.iqoo.powersaving", 1000);
        this.mSystemMap.put("com.vivo.audiofx", 1000);
        this.mSystemMap.put("com.android.settings", 1000);
        this.mSystemMap.put("com.vivo.upslide", 1000);
        this.mSystemMap.put("com.vivo.car.networking", 1000);
        this.mSystemMap.put("com.vivo.card", 1000);
    }
}
