package com.android.server.am.frozen.state;

import android.content.Context;
import android.media.AudioFeatures;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.text.TextUtils;
import com.android.server.am.frozen.FrozenConfig;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.freezer.FreezeAppType;
import java.util.ArrayList;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AudioState {
    private static final String ARG_MUTE = "updateAppMuteState";
    public static final int AUDIO_NOT_PLAYING = -1;
    private static final long AUDIO_OFF_DELAY = 30000;
    public static final int AUDIO_PLAYING_MUTE = 1;
    public static final int AUDIO_PLAYING_NORMALLY = 0;
    private static final long DURATION_DEFAULT_MUTE_CHECK = 30000;
    private static final long DURATION_EXTEND_FOR_MUSIC = 60000;
    private static final long DURATION_MAX_MUTE_CHECK = 900000;
    private static final long DURATION_MUSIC_APP_MUTE_CHECK = 180000;
    private static final long MAX_DELAYED_TIME = 60000;
    private static final long RECYCLE_DEFERRED_STATES_TIME = 2000;
    private static final String TAG = "quickfrozen";
    private final AudioStateHandler mAudioStateHandler;
    private final List<AppAudioState> mCurrentStates = new ArrayList();
    private final List<AppAudioState> mDeferredStates = new ArrayList();
    private final int mState = 2;
    private final String mName = WorkingStateManager.STATES_NAMES.get(2);

    public AudioState(Looper looper, Context context) {
        this.mAudioStateHandler = new AudioStateHandler(looper);
        registerAudioFeature(context);
    }

    private boolean isAllowFrozenMuteAudio(AppAudioState state) {
        VSlog.d("quickfrozen", "isAllowFrozenMuteAudio uid " + state.mUid + " bMuteAudioApp:" + state.mMuteAudioApp + " mCheckMuteAudioCount = " + state.mCheckMuteAudioCount + " mAbnormalPlayingBeginTime = " + state.mAbnormalPlayingBeginTime + " this.bMuteAudioLastTime = " + state.mMuteAudioLastTime + " this.currentTimeMillis = " + SystemClock.elapsedRealtime());
        return (state.mMuteAudioApp && state.mCheckMuteAudioCount >= 5 && SystemClock.elapsedRealtime() - state.mAbnormalPlayingBeginTime > state.mShortSilentAudioCheckDelay) || (state.mMuteAudioApp && state.mMuteAudioLastTime != 0 && SystemClock.elapsedRealtime() - state.mMuteAudioLastTime >= state.mMuteAudioCheckDelay);
    }

    private AppAudioState obtainNewState(int uid, int muteCheckRes) {
        String pkg = WorkingStateManager.getInstance().findPackageByUid(uid);
        int appType = -1;
        int[] subAppType = null;
        if (!TextUtils.isEmpty(pkg)) {
            appType = FreezeAppType.getInstance().getAppTypeId(pkg);
            subAppType = FreezeAppType.getInstance().getSubTypeId(pkg);
        }
        return new AppAudioState(uid, muteCheckRes, appType, subAppType);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyPlayingSilentlyState(AppAudioState state) {
        state.mPlayingSilently = isAllowFrozenMuteAudio(state);
        WorkingStateManager.getInstance().onPlayingSilentlyStateChanged(state.mUid, state.mPlayingSilently);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onStateActive(int uid, int playingState) {
        this.mAudioStateHandler.obtainMessage(0, uid, playingState).sendToTarget();
    }

    public void removeUid(int uid) {
        if (findState(uid) != null) {
            this.mAudioStateHandler.obtainMessage(2, uid, 0).sendToTarget();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void deferStateToStop(int uid) {
        if (findState(uid) != null) {
            this.mAudioStateHandler.obtainMessage(1, uid, 0).sendToTarget();
        }
    }

    private AppAudioState findState(int uid) {
        synchronized (this) {
            for (AppAudioState u : this.mCurrentStates) {
                if (u.mUid == uid) {
                    return u;
                }
            }
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleStateActive(int uid, int playingState) {
        recycleDeferredStates();
        synchronized (this) {
            AppAudioState state = findState(uid);
            if (state != null) {
                this.mDeferredStates.remove(state);
                state.updatePlayingState(playingState);
                if (SystemState.DEBUG) {
                    VSlog.e("quickfrozen", String.format("survive %s %d", this.mName, Integer.valueOf(uid)));
                }
            } else if (SystemState.DEBUG) {
                VSlog.e("quickfrozen", String.format("add %s %d", this.mName, Integer.valueOf(uid)));
            }
            if (state == null) {
                state = obtainNewState(uid, playingState);
            }
            if (!this.mCurrentStates.contains(state)) {
                this.mCurrentStates.add(state);
            }
            WorkingStateManager.getInstance().setState(2, 1, state.mUid);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void remove(int uid) {
        recycleDeferredStates();
        synchronized (this) {
            AppAudioState u = findState(uid);
            if (u != null) {
                onStateRemovedLocked(u);
                this.mDeferredStates.remove(u);
                if (SystemState.DEBUG) {
                    VSlog.e("quickfrozen", String.format("remove %s %d", this.mName, Integer.valueOf(uid)));
                }
            }
        }
    }

    private void onStateRemovedLocked(AppAudioState u) {
        this.mCurrentStates.remove(u);
        WorkingStateManager.getInstance().setState(2, 0, u.mUid);
        this.mAudioStateHandler.removeMessages(4, u);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleDeferStateToStop(int uid) {
        recycleDeferredStates();
        synchronized (this) {
            AppAudioState state = findState(uid);
            if (state != null) {
                long now = SystemClock.uptimeMillis();
                long delayed = Math.min(VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL, 60000L);
                state.mDeferredTime = now + delayed;
                if (!this.mDeferredStates.contains(state)) {
                    VSlog.d("quickfrozen", String.format("add deferredState %s %d", this.mName, Integer.valueOf(uid)));
                    this.mDeferredStates.add(state);
                }
                this.mAudioStateHandler.sendEmptyMessageDelayed(3, delayed);
                if (SystemState.DEBUG) {
                    VSlog.e("quickfrozen", String.format("defer %s %d in %d ms", this.mName, Integer.valueOf(uid), Long.valueOf(delayed)));
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void recycleDeferredStates() {
        synchronized (this) {
            if (this.mDeferredStates.isEmpty()) {
                return;
            }
            this.mAudioStateHandler.removeMessages(3);
            long now = SystemClock.uptimeMillis();
            int index = 0;
            while (index < this.mDeferredStates.size()) {
                if (this.mDeferredStates.get(index).mDeferredTime < now) {
                    onStateRemovedLocked(this.mDeferredStates.get(index));
                    if (SystemState.DEBUG) {
                        VSlog.e("quickfrozen", String.format("recycle %s %d", this.mName, Integer.valueOf(this.mDeferredStates.get(index).mUid)));
                    }
                    this.mDeferredStates.remove(index);
                    index--;
                }
                index++;
            }
            if (!this.mDeferredStates.isEmpty()) {
                this.mAudioStateHandler.sendEmptyMessageDelayed(3, 2000L);
            }
        }
    }

    private final class AppAudioState {
        private long mAbnormalPlayingBeginTime;
        long mDeferredTime;
        private final boolean mIsGameApp;
        public long mMuteAudioCheckDelay;
        int mPlayingState;
        private long mShortSilentAudioCheckDelay;
        long mStartTime;
        int mUid;
        public int mCheckMuteAudioCount = 0;
        public long mMuteAudioLastTime = 0;
        public boolean mMuteAudioApp = false;
        public boolean mPlayingSilently = false;
        public long mLastPlayingTime = 0;

        AppAudioState(int uid, int muteCheckResult, int appType, int[] subAppType) {
            long j = VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL;
            this.mShortSilentAudioCheckDelay = VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL;
            this.mAbnormalPlayingBeginTime = 0L;
            this.mUid = uid;
            this.mStartTime = SystemClock.uptimeMillis();
            this.mPlayingState = muteCheckResult;
            this.mMuteAudioCheckDelay = FreezeAppType.getInstance().isMusicOrRadioApp(appType, subAppType) ? AudioState.DURATION_MUSIC_APP_MUTE_CHECK : j;
            this.mIsGameApp = FreezeAppType.getInstance().isGameApp(appType);
            handleMuteAudioChange();
        }

        public void updatePlayingState(int playingState) {
            this.mPlayingState = playingState;
            handleMuteAudioChange();
        }

        public void handleMuteAudioChange() {
            if (!FrozenConfig.isMuteCheckSupport) {
                VSlog.e("quickfrozen", "Mute check not enabled");
                return;
            }
            if (this.mPlayingState == 1) {
                this.mMuteAudioApp = true;
                this.mMuteAudioLastTime = SystemClock.elapsedRealtime();
                this.mCheckMuteAudioCount++;
                if (this.mAbnormalPlayingBeginTime == 0) {
                    this.mAbnormalPlayingBeginTime = this.mMuteAudioLastTime;
                }
                AudioState.this.mAudioStateHandler.removeMessages(4, this);
                AudioState.this.mAudioStateHandler.sendMessageDelayed(AudioState.this.mAudioStateHandler.obtainMessage(4, this), getMuteCheckDelay());
            } else if (this.mPlayingState == 0) {
                this.mMuteAudioApp = false;
                this.mCheckMuteAudioCount = 0;
                this.mMuteAudioLastTime = 0L;
                this.mLastPlayingTime = SystemClock.elapsedRealtime();
                this.mAbnormalPlayingBeginTime = 0L;
                this.mShortSilentAudioCheckDelay = 90000L;
                AudioState.this.mAudioStateHandler.removeMessages(4, this);
            }
            AudioState.this.notifyPlayingSilentlyState(this);
        }

        private long getMuteCheckDelay() {
            if (!this.mIsGameApp) {
                long delay = this.mMuteAudioCheckDelay;
                if (this.mLastPlayingTime != 0) {
                    delay += Math.max(SystemClock.elapsedRealtime() - this.mLastPlayingTime, 60000L);
                    this.mLastPlayingTime = 0L;
                }
                this.mMuteAudioCheckDelay = Math.min(delay, AudioState.DURATION_MAX_MUTE_CHECK);
            }
            return this.mMuteAudioCheckDelay + 10;
        }

        public boolean equals(Object obj) {
            return (obj instanceof AppAudioState) && this.mUid == ((AppAudioState) obj).mUid;
        }
    }

    private void registerAudioFeature(Context context) {
        AudioFeatureCallback audioFeatureCallback = new AudioFeatureCallback(context, ARG_MUTE, new Object());
        AudioFeatures audioFeatures = new AudioFeatures(context, ARG_MUTE, (Object) null);
        audioFeatures.registerAudioFeatureCallback(audioFeatureCallback, ARG_MUTE, (Object) null);
    }

    private class AudioFeatureCallback extends AudioFeatures.AudioFeatureCallback {
        AudioFeatureCallback(Context context, String arg0, Object obj) {
            super(context, arg0, obj);
        }

        public String onCallback(String arg0, Object obj) throws NumberFormatException {
            int uid;
            int uid2;
            if (!TextUtils.isEmpty(arg0)) {
                String[] parts = arg0.split(";");
                String uidString = parts[0].split("=")[1];
                String resultString = parts[1].split("=")[1];
                try {
                    uid = Integer.parseInt(uidString);
                    uid2 = Integer.parseInt(resultString);
                } catch (NumberFormatException e) {
                    uid = 0;
                    uid2 = -1;
                }
                if (uid > 0) {
                    if (SystemState.DEBUG) {
                        VSlog.d("quickfrozen", "Audio state for uid: " + uid + " is " + uid2);
                    }
                    if (uid2 == -1) {
                        AudioState.this.deferStateToStop(uid);
                        return null;
                    }
                    AudioState.this.onStateActive(uid, uid2);
                    return null;
                }
                return null;
            }
            return null;
        }
    }

    private final class AudioStateHandler extends Handler {
        private static final int MSG_DEFER_STATE_TO_STOP = 1;
        private static final int MSG_HANDLE_MUTE_AUDIO = 4;
        private static final int MSG_HANDLE_STATE_ACTIVE = 0;
        private static final int MSG_RECYCLE_DEFERRED_STATES = 3;
        private static final int MSG_REMOVE_STATE = 2;

        AudioStateHandler(Looper l) {
            super(l);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int uid = msg.arg1;
            switch (msg.what) {
                case 0:
                    AudioState.this.handleStateActive(uid, msg.arg2);
                    return;
                case 1:
                    AudioState.this.handleDeferStateToStop(uid);
                    return;
                case 2:
                    AudioState.this.remove(uid);
                    return;
                case 3:
                    AudioState.this.recycleDeferredStates();
                    return;
                case 4:
                    synchronized (AudioState.this) {
                        AudioState.this.notifyPlayingSilentlyState((AppAudioState) msg.obj);
                    }
                    return;
                default:
                    return;
            }
        }
    }
}
