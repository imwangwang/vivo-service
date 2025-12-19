package com.android.server.multilandswin.config;

import java.util.ArrayList;
import java.util.List;

/* loaded from: classes.dex */
public class VivoMultiLandsLocalConfig extends VivoMultiLandsBaseConfig {
    private List<String> localMains;
    private boolean mDefaultEnable;

    public VivoMultiLandsLocalConfig(String packageName, List<String> localMains, boolean enable, int mode, boolean videoFullscreen, boolean isDraggable, boolean isRelaunchForResizing, boolean isDoubleResume, boolean isScaleEnable) {
        super(packageName, enable, mode, videoFullscreen, isDraggable, isRelaunchForResizing, isDoubleResume, isScaleEnable);
        this.mDefaultEnable = true;
        this.mDefaultEnable = enable;
        if (localMains != null && !localMains.isEmpty()) {
            this.localMains = new ArrayList();
            this.localMains.addAll(localMains);
        }
    }

    public VivoMultiLandsLocalConfig(VivoMultiLandsBaseConfig config) {
        super(config);
        this.mDefaultEnable = true;
    }

    @Override // com.android.server.multilandswin.config.VivoMultiLandsBaseConfig
    public int getType() {
        return 1;
    }

    public void resetEnableToDefault() {
        this.enable = this.mDefaultEnable;
    }

    public List<String> getLocalMains() {
        return this.localMains;
    }

    public boolean isLocalMains(String component) {
        if (this.localMains == null || this.localMains.isEmpty()) {
            return false;
        }
        return this.localMains.contains(component);
    }

    @Override // com.android.server.multilandswin.config.VivoMultiLandsBaseConfig
    public String toString() {
        return "VivoMultiLandsLocalConfig{" + super.toString() + "}";
    }
}
