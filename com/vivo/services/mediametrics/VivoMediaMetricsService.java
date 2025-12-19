package com.vivo.services.mediametrics;

import android.content.Context;
import com.vivo.common.utils.VLog;
import com.vivo.mediametrics.IVivoAudioFeatureListener;
import com.vivo.mediametrics.IVivoMediaMetricsService;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsServiceImp;

/* loaded from: classes.dex */
public class VivoMediaMetricsService extends IVivoMediaMetricsService.Stub {
    private static final String TAG = VivoMediaMetricsService.class.getSimpleName();
    private static VivoMediaMetricsServiceImp mVivoMediaMetricsServiceImp = null;
    private Context mContext;

    public VivoMediaMetricsService(Context context) {
        VLog.d(TAG, "VivoMediaMetricsService()");
        this.mContext = context;
        mVivoMediaMetricsServiceImp = VivoMediaMetricsServiceImp.getInstance(this.mContext);
    }

    public void registerMediaMetricsCallback() {
        VLog.d(TAG, "registerMediaMetricsCallback()");
        if (mVivoMediaMetricsServiceImp != null) {
            mVivoMediaMetricsServiceImp.registerMediaMetricsCallback();
        }
    }

    public void unregisterMediaMetricsCallback() {
        VLog.d(TAG, "unregisterMediaMetricsCallback()");
        if (mVivoMediaMetricsServiceImp != null) {
            mVivoMediaMetricsServiceImp.unregisterMediaMetricsCallback();
        }
    }

    public void registerVivoAudioFeatureListener(IVivoAudioFeatureListener listener) {
        if (mVivoMediaMetricsServiceImp != null) {
            mVivoMediaMetricsServiceImp.registerVivoAudioFeatureListener(listener);
        }
    }

    public void unregisterVivoAudioFeatureListener(IVivoAudioFeatureListener listener) {
        if (mVivoMediaMetricsServiceImp != null) {
            mVivoMediaMetricsServiceImp.unregisterVivoAudioFeatureListener(listener);
        }
    }
}
