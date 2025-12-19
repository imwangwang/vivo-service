package com.vivo.services.vpivot.plugins;

import android.content.Context;
import android.media.AudioFeatures;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public class PivotMediaManager {
    private static final String ARG = "TrackState:";
    private static volatile PivotMediaManager mInstance;
    private AudioFeatures.AudioFeatureCallback mAudioFeatureCallback;
    private AudioFeatures mAudioFeatures;
    private Context mContext;
    private MusicPlayingListener mMusicPlayingListener;
    private static final String TAG = PivotMediaManager.class.getSimpleName();
    private static int MUSIC_PAYING = 1;

    public interface MusicPlayingListener {
        void onChanged(int i, boolean z);
    }

    private PivotMediaManager() {
    }

    public static PivotMediaManager getInstance() {
        if (mInstance == null) {
            synchronized (PivotMediaManager.class) {
                if (mInstance == null) {
                    mInstance = new PivotMediaManager();
                }
            }
        }
        return mInstance;
    }

    public void initialize(Context context) {
        this.mContext = context;
        start();
    }

    public void start() {
        registerAudioFeatureCallback();
    }

    public void stop() {
        if (this.mAudioFeatures != null && this.mAudioFeatureCallback != null) {
            this.mAudioFeatures.unregisterAudioFeatureCallback(this.mAudioFeatureCallback, ARG, (Object) null);
        }
    }

    private void registerAudioFeatureCallback() {
        this.mAudioFeatureCallback = new AudioFeatureCallback(this.mContext, ARG, new Object());
        this.mAudioFeatures = new AudioFeatures(this.mContext, ARG, (Object) null);
        this.mAudioFeatures.registerAudioFeatureCallback(this.mAudioFeatureCallback, ARG, (Object) null);
    }

    private class AudioFeatureCallback extends AudioFeatures.AudioFeatureCallback {
        AudioFeatureCallback(Context context, String arg0, Object obj) {
            super(context, arg0, obj);
        }

        public synchronized String onCallback(String arg0, Object obj) {
            if (arg0 != null) {
                try {
                } catch (Exception e) {
                    VLog.e(PivotMediaManager.TAG, "AudioFeatureCallback error", e);
                }
                if (arg0.length() != 0) {
                    if (!arg0.startsWith(PivotMediaManager.ARG)) {
                        return null;
                    }
                    String subStr = arg0.substring(PivotMediaManager.ARG.length());
                    String[] split = subStr.split(";");
                    String pidStr = split[0].split("=")[1];
                    int pid = Integer.valueOf(pidStr).intValue();
                    String playStateStr = split[2].split("=")[1];
                    String streamTypeStr = split[1].split("=")[1];
                    int streamType = Integer.valueOf(streamTypeStr).intValue();
                    int playState = Integer.valueOf(playStateStr).intValue();
                    if (streamType == 3) {
                        if (playState != PivotMediaManager.MUSIC_PAYING) {
                            PivotMediaManager.this.mMusicPlayingListener.onChanged(pid, false);
                        } else {
                            PivotMediaManager.this.mMusicPlayingListener.onChanged(pid, true);
                        }
                    }
                    return null;
                }
            }
            return null;
        }
    }

    public void setMusicPlayingListener(MusicPlayingListener listener) {
        this.mMusicPlayingListener = listener;
    }
}
