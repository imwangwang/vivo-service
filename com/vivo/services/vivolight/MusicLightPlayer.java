package com.vivo.services.vivolight;

import android.app.IActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioFeatures;
import android.media.AudioManager;
import android.os.ServiceManager;
import android.text.TextUtils;
import android.util.SparseArray;
import com.android.server.am.firewall.VivoFirewall;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class MusicLightPlayer {
    private static final String ARG = "TrackState:";
    public static final String TAG = "DynamicLight-Music";
    private IActivityManager mAm;
    private final AudioFeatures mAudioFeatures;
    private AudioManager mAudioManager;
    private final Context mContext;
    private final MusicLightAudioFeatureCallback mMusicCallback;
    private final VivoLightManagerService mService;
    private final Object mMusicLock = new Object();
    private ArrayList<AudioFeatureRecord> mAudioFeatureRecordList = new ArrayList<>();
    private SparseArray<Boolean> mAudioStateFlag = new SparseArray<Boolean>() { // from class: com.vivo.services.vivolight.MusicLightPlayer.1
        {
            put(300, false);
            put(710, false);
        }
    };
    private BroadcastReceiver mAudioIntentReceiver = new BroadcastReceiver() { // from class: com.vivo.services.vivolight.MusicLightPlayer.2
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) throws NumberFormatException {
            String result;
            if (intent.getAction().equals("android.media.VOLUME_CHANGED_ACTION")) {
                int streamType = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE_ALIAS", 0);
                if (streamType == 3) {
                    int curVol = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", 0);
                    int lastVol = intent.getIntExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", 0);
                    MusicLightPlayer.this.mService.setMediaVol(curVol);
                    if (lastVol <= 0 && curVol > 0) {
                        MusicLightPlayer.this.mService.flushLightStatus(710);
                    } else if (lastVol > 0 && curVol <= 0) {
                        MusicLightPlayer.this.mService.flushLightStatus(710);
                    }
                    VSlog.d(MusicLightPlayer.TAG, "Media Volume Changed, type: " + streamType + " new:" + curVol + " old:" + lastVol);
                    return;
                }
                return;
            }
            if (intent.getAction().equals("VIVO_MEDIA_VOL_CHANGE") && (result = intent.getStringExtra("VIVO_MEDIA_VOL_LIST")) != null) {
                String[] parts = result.split("=");
                if (parts.length == 2) {
                    String key = parts[0];
                    String val = parts[1];
                    VSlog.d(MusicLightPlayer.TAG, "App vol list = " + result + " key=" + key + " val=" + val);
                    try {
                        int vol = Integer.parseInt(val);
                        if (MusicLightPlayer.this.mService.checkAndUpdateMusicAppSingleVol(key, vol)) {
                            MusicLightPlayer.this.mService.flushLightStatus(710);
                        }
                    } catch (Exception e) {
                        VSlog.e(MusicLightPlayer.TAG, "Number chage error, " + e);
                    }
                }
            }
        }
    };

    public MusicLightPlayer(Context ctx, VivoLightManagerService ser) {
        this.mContext = ctx;
        this.mService = ser;
        this.mAudioManager = (AudioManager) this.mContext.getSystemService("audio");
        this.mMusicCallback = new MusicLightAudioFeatureCallback(ctx, ARG, new Object());
        this.mAudioFeatures = new AudioFeatures(ctx, ARG, (Object) null);
        if (FeatureConfig.supportMusicLightType() != 0) {
            try {
                this.mAudioFeatures.registerAudioFeatureCallback(this.mMusicCallback, ARG, (Object) null);
            } catch (Exception e) {
                VSlog.e(TAG, "registerAudioFeatureCallback error, " + e);
            }
            IntentFilter filter = new IntentFilter();
            filter.addAction("android.media.VOLUME_CHANGED_ACTION");
            filter.addAction("VIVO_MEDIA_VOL_CHANGE");
            this.mContext.registerReceiver(this.mAudioIntentReceiver, filter, 2);
        }
    }

    public void startAudioParams(int lightType, boolean followAudio) {
        if (FeatureConfig.supportMusicLightType() != 2) {
            return;
        }
        if (this.mAudioManager == null) {
            this.mAudioManager = (AudioManager) this.mContext.getSystemService("audio");
            if (this.mAudioManager == null) {
                VSlog.d(TAG, "mAudioManager null");
                return;
            }
        }
        if ((lightType == 710 || lightType == 300) && followAudio) {
            if (this.mAudioStateFlag.get(710).booleanValue() || this.mAudioStateFlag.get(300).booleanValue()) {
                VSlog.d(TAG, "setParameters == music, already, music=" + this.mAudioStateFlag.get(710) + " incoming=" + this.mAudioStateFlag.get(300));
                return;
            }
            VSlog.d(TAG, "setParameters == music, begin");
            this.mAudioManager.setParameters("halo_state=1");
            this.mAudioStateFlag.put(lightType, true);
            return;
        }
        if (this.mAudioStateFlag.get(710).booleanValue() || this.mAudioStateFlag.get(300).booleanValue()) {
            VSlog.d(TAG, "setParameters == music, exit of none music type, music=" + this.mAudioStateFlag.get(710) + " incoming=" + this.mAudioStateFlag.get(300));
            this.mAudioManager.setParameters("halo_state=0");
            this.mAudioStateFlag.put(710, false);
            this.mAudioStateFlag.put(300, false);
        }
    }

    public void stopAudioParams(int curLightType, boolean followAudio) {
        if (FeatureConfig.supportMusicLightType() != 2) {
            return;
        }
        if (this.mAudioManager == null) {
            this.mAudioManager = (AudioManager) this.mContext.getSystemService("audio");
            if (this.mAudioManager == null) {
                VSlog.d(TAG, "mAudioManager null");
                return;
            }
        }
        if (this.mAudioStateFlag.get(710).booleanValue() || this.mAudioStateFlag.get(300).booleanValue()) {
            VSlog.d(TAG, "setParameters == music, exit of none stop, music=" + this.mAudioStateFlag.get(710) + " incoming=" + this.mAudioStateFlag.get(300));
            this.mAudioManager.setParameters("halo_state=0");
            this.mAudioStateFlag.put(710, false);
            this.mAudioStateFlag.put(300, false);
        }
    }

    public boolean updateMediaRecordAliveStatus(int pid, String pkg) {
        String tpkg = getPkgNameByPid(pid);
        if (pkg != null && pkg.equals(tpkg)) {
            return true;
        }
        return false;
    }

    private class MusicLightAudioFeatureCallback extends AudioFeatures.AudioFeatureCallback {
        MusicLightAudioFeatureCallback(Context context, String arg0, Object obj) {
            super(context, arg0, obj);
        }

        public String onCallback(String receiveAudioState, Object obj) throws Throwable {
            String diePkg;
            try {
                if (TextUtils.isEmpty(receiveAudioState)) {
                    VSlog.e(MusicLightPlayer.TAG, "receiveAudioState null");
                    return null;
                }
                if (!receiveAudioState.startsWith(MusicLightPlayer.ARG)) {
                    VSlog.e(MusicLightPlayer.TAG, "Invalid  receiveAudioState prefix");
                    return null;
                }
                String subStr = receiveAudioState.substring(MusicLightPlayer.ARG.length());
                String[] split = subStr.split(";");
                if (split.length >= 4) {
                    String pidStr = split[0].split("=")[1];
                    String streamTypeStr = split[1].split("=")[1];
                    String playStateStr = split[2].split("=")[1];
                    String uidStr = split[3].split("=")[1];
                    int pid = Integer.valueOf(pidStr).intValue();
                    int streamType = Integer.valueOf(streamTypeStr).intValue();
                    int playState = Integer.valueOf(playStateStr).intValue();
                    int uid = Integer.valueOf(uidStr).intValue();
                    if (!MusicLightPlayer.this.isStreamTypeMatch(streamType)) {
                        return null;
                    }
                    String pkg = MusicLightPlayer.this.getPkgNameByPid(pid);
                    VSlog.d(MusicLightPlayer.TAG, "Music callback: len=" + split.length + " pid=" + pid + " streamType=" + streamTypeStr + " playState=" + playStateStr + " uid=" + uid + " pkg=" + pkg);
                    if (playState == 1) {
                        boolean support = SettingCommonHandler.filterMediaApp(pkg);
                        if (!support) {
                            VSlog.d(MusicLightPlayer.TAG, "Current pkg not support music");
                            return null;
                        }
                    }
                    try {
                        synchronized (MusicLightPlayer.this.mMusicLock) {
                            try {
                                int size = MusicLightPlayer.this.mAudioFeatureRecordList.size();
                                if (size > 0) {
                                    try {
                                    } catch (Throwable th) {
                                        th = th;
                                    }
                                    try {
                                        VSlog.d(MusicLightPlayer.TAG, "RecordDetails=" + MusicLightPlayer.this.mAudioFeatureRecordList.toString());
                                        List<AudioFeatureRecord> toRemove = new ArrayList<>();
                                        Iterator it = MusicLightPlayer.this.mAudioFeatureRecordList.iterator();
                                        while (it.hasNext()) {
                                            AudioFeatureRecord e = (AudioFeatureRecord) it.next();
                                            Iterator it2 = it;
                                            String subStr2 = subStr;
                                            try {
                                                String packageName = MusicLightPlayer.this.getPkgNameByPid(e.pid);
                                                if (packageName == null || !packageName.equals(e.packageName)) {
                                                    toRemove.add(e);
                                                }
                                                it = it2;
                                                subStr = subStr2;
                                            } catch (Throwable th2) {
                                                th = th2;
                                                throw th;
                                            }
                                        }
                                        for (int r = 0; r < toRemove.size(); r++) {
                                            MusicLightPlayer.this.mService.stopLightById(toRemove.get(r).lightId);
                                        }
                                        VSlog.d(MusicLightPlayer.TAG, "RecordDetails toRemove=" + toRemove.toString());
                                        MusicLightPlayer.this.mAudioFeatureRecordList.removeAll(toRemove);
                                    } catch (Throwable th3) {
                                        th = th3;
                                        throw th;
                                    }
                                }
                                AudioFeatureRecord tempRecord = null;
                                try {
                                    Iterator it3 = MusicLightPlayer.this.mAudioFeatureRecordList.iterator();
                                    while (it3.hasNext()) {
                                        AudioFeatureRecord record = (AudioFeatureRecord) it3.next();
                                        if (record.pid == pid && record.streamType == streamType) {
                                            tempRecord = record;
                                        }
                                    }
                                    if (playState == 1) {
                                        if (tempRecord == null) {
                                            tempRecord = new AudioFeatureRecord();
                                            tempRecord.lightId = MusicLightPlayer.this.mService.playMusicLight(getCallback().asBinder(), pkg, uid, pid);
                                        }
                                        tempRecord.pid = pid;
                                        tempRecord.uid = uid;
                                        tempRecord.streamType = streamType;
                                        tempRecord.packageName = pkg;
                                        MusicLightPlayer.this.mAudioFeatureRecordList.add(tempRecord);
                                    } else if (tempRecord != null) {
                                        if (pkg == null) {
                                            String diePkg2 = tempRecord.packageName;
                                            if (diePkg2 != null) {
                                                VSlog.d(MusicLightPlayer.TAG, "Remove diePkg recorder, -- " + diePkg2);
                                                int k = MusicLightPlayer.this.mAudioFeatureRecordList.size() - 1;
                                                while (k >= 0) {
                                                    AudioFeatureRecord rd = (AudioFeatureRecord) MusicLightPlayer.this.mAudioFeatureRecordList.get(k);
                                                    if (!diePkg2.equals(rd.packageName)) {
                                                        diePkg = diePkg2;
                                                    } else {
                                                        int dieLightId = rd.lightId;
                                                        diePkg = diePkg2;
                                                        MusicLightPlayer.this.mAudioFeatureRecordList.remove(rd);
                                                        MusicLightPlayer.this.mService.stopLightById(dieLightId);
                                                    }
                                                    k--;
                                                    diePkg2 = diePkg;
                                                }
                                            }
                                            return null;
                                        }
                                        int lightId = tempRecord.lightId;
                                        MusicLightPlayer.this.mAudioFeatureRecordList.remove(tempRecord);
                                        if (!MusicLightPlayer.this.mAudioFeatureRecordList.contains(tempRecord)) {
                                            VSlog.d(MusicLightPlayer.TAG, "record ull, stop for lightId=" + lightId);
                                            MusicLightPlayer.this.mService.stopLightById(lightId);
                                        } else {
                                            VSlog.d(MusicLightPlayer.TAG, "record not null, lightId=" + lightId);
                                        }
                                    }
                                    return null;
                                } catch (Throwable th4) {
                                    th = th4;
                                    throw th;
                                }
                            } catch (Throwable th5) {
                                th = th5;
                            }
                        }
                    } catch (Throwable th6) {
                        th = th6;
                    }
                } else {
                    return null;
                }
            } catch (Exception e2) {
                VSlog.d(MusicLightPlayer.TAG, "AudioFeatureCallback error", e2);
                return null;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isStreamTypeMatch(int streamType) {
        switch (streamType) {
            case 3:
                return true;
            default:
                return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getPkgNameByPid(int pid) {
        if (this.mAm == null) {
            this.mAm = IActivityManager.Stub.asInterface(ServiceManager.getService(VivoFirewall.TYPE_ACTIVITY));
            if (this.mAm == null) {
                return null;
            }
        }
        try {
            String pkgName = this.mAm.getPkgNameByPid(pid);
            return pkgName;
        } catch (Exception e) {
            VSlog.e(TAG, "getPkgNameByPid fail", e);
            return null;
        }
    }

    private String getProcNameByPid(int pid) {
        if (this.mAm == null) {
            this.mAm = IActivityManager.Stub.asInterface(ServiceManager.getService(VivoFirewall.TYPE_ACTIVITY));
            if (this.mAm == null) {
                return null;
            }
        }
        try {
            String pkgName = this.mAm.getProcNameByPid(pid);
            return pkgName;
        } catch (Exception e) {
            VSlog.e(TAG, "getProcNameByPid fail", e);
            return null;
        }
    }

    private class AudioFeatureRecord {
        int lightId;
        int lightType;
        String packageName;
        int pid;
        int streamType;
        int uid;

        private AudioFeatureRecord() {
        }

        public String toString() {
            return "AudioFeatureRecord{Pid=" + this.pid + ", uid=" + this.uid + ", streamType=" + this.streamType + ", lightType=" + this.lightType + ", lightId=" + this.lightId + ", packageName=" + this.packageName + "}";
        }
    }
}
