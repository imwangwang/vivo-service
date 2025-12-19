package com.vivo.sensor.sarpower;

import vivo.app.sarpower.IVivoSarPowerState;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public abstract class VivoSarConfig extends VivoSarPowerStateController {
    private IVivoSarPowerState mSarService;

    public VivoSarConfig(IVivoSarPowerState Service) {
        this.mSarService = null;
        this.mSarService = Service;
        this.useGameMode = true;
        this.mAdaptHall = true;
        this.sarChannelNum = 0;
    }

    @Override // com.vivo.sensor.sarpower.VivoSarPowerStateController
    public void registerResource() {
        try {
            if (this.mSarService != null) {
                this.mSarService.setAudioCallBack();
                this.mSarService.monitorGameMode();
            }
        } catch (Exception e) {
            VSlog.e("SarPowerStateService", "Exception: " + e);
        }
    }
}
