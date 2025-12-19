package com.vivo.services.vivolight;

import android.content.Context;
import com.vivo.services.vivolight.JsonParseUtil;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SettingManagerV3Util extends AbsSettingManagerUtil {
    public SettingManagerV3Util(Context context, VivoLightManagerService service) {
        super(context, service);
    }

    @Override // com.vivo.services.vivolight.AbsSettingManagerUtil
    public int getCurrentMediaLightStyle() {
        int i;
        synchronized (this.mLock) {
            i = this.mConfig.mediaLightType;
        }
        return i;
    }

    @Override // com.vivo.services.vivolight.AbsSettingManagerUtil
    public void setMediaLightStyle(int level) {
        VSlog.d(AbsSettingManagerUtil.TAG, "setMediaLightStyle, level=" + level);
        synchronized (this.mLock) {
            this.mConfig.mediaLightType = level;
            JsonParseUtil.ConfigParams.storeConfigParamsToJsonFile(this.mConfig, this.mCurrentUserId);
        }
        this.mService.updateMediaRecord(0);
    }
}
