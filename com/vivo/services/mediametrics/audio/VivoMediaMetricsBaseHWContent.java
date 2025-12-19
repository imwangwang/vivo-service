package com.vivo.services.mediametrics.audio;

/* loaded from: classes.dex */
public abstract class VivoMediaMetricsBaseHWContent {
    private static final String TAG = VivoMediaMetricsBaseHWContent.class.getSimpleName();
    protected final String mEventLabel;
    protected final int mEventType;

    public abstract void processCacheVivoMediaMetricsAnchorInfo(String str);

    public abstract void reportVivoMediaMetricsAnchorInfo(String str);

    public VivoMediaMetricsBaseHWContent(String eventLabel, int exType) {
        this.mEventLabel = eventLabel;
        this.mEventType = exType;
    }

    public String getEventLabel() {
        return this.mEventLabel;
    }

    public int getEventType() {
        return this.mEventType;
    }
}
