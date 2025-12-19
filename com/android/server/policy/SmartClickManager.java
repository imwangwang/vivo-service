package com.android.server.policy;

import android.app.IActivityManager;
import android.content.Context;
import android.media.AudioFeatures;
import android.os.FtBuild;
import android.os.ServiceManager;
import android.text.TextUtils;
import com.android.server.am.firewall.VivoFirewall;
import com.vivo.common.utils.VLog;
import com.vivo.framework.configuration.ConfigurationManager;
import java.util.ArrayList;
import java.util.Iterator;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.StringList;

/* loaded from: classes.dex */
public class SmartClickManager {
    private static final String ARG = "TrackState:";
    private static final String FORCE_START_LIST_NAME = "force_start_when_music_active";
    private static final String POLICY_CONFIG_FILE = "/data/bbkcore/SmartClick_smart_click_force_start_2.0.xml";
    private static final String TAG = "SmartClickManager";
    private AudioFeatureCallback mAudioFeatureCallback;
    private AudioFeatures mAudioFeatures;
    private AbsConfigurationManager mConfigurationManager;
    private Context mContext;
    private StringList mStringList;
    private Object mLock = new Object();
    private ArrayList<String> mForceStartWhiteList = new ArrayList<>();
    private ArrayList<AudioFeatureRecord> mAudioFeatureRecordList = new ArrayList<>();
    private ArrayList<String> localtempList = new ArrayList<String>() { // from class: com.android.server.policy.SmartClickManager.1
        {
            add("com.sankuai.meituan.meituanwaimaibusiness:music_service");
            add("com.ludashi.benchmark");
            add("com.xyf.app.xyf:music_service");
        }
    };
    IActivityManager am = IActivityManager.Stub.asInterface(ServiceManager.getService(VivoFirewall.TYPE_ACTIVITY));

    public SmartClickManager(Context context) {
        this.mContext = context;
        this.mAudioFeatureCallback = new AudioFeatureCallback(this.mContext, ARG, new Object());
        this.mAudioFeatures = new AudioFeatures(this.mContext, ARG, (Object) null);
    }

    public void onSystemReady() {
        if (FtBuild.isOverSeas()) {
            return;
        }
        this.mConfigurationManager = ConfigurationManager.getInstance();
        updateConfig();
        registerConfigCallback();
        this.mAudioFeatures.registerAudioFeatureCallback(this.mAudioFeatureCallback, ARG, (Object) null);
    }

    public boolean isStartWhenInMusic(boolean isMusicActive) {
        if (!isMusicActive) {
            return true;
        }
        if (FtBuild.isOverSeas()) {
            return false;
        }
        boolean result = false;
        boolean hasPkgNotInList = false;
        ArrayList<String> pkgInMusicList = new ArrayList<>();
        synchronized (this.mLock) {
            Iterator<AudioFeatureRecord> it = this.mAudioFeatureRecordList.iterator();
            while (it.hasNext()) {
                AudioFeatureRecord record = it.next();
                pkgInMusicList.add(record.packageName);
            }
            if (pkgInMusicList.isEmpty()) {
                hasPkgNotInList = true;
            }
            Iterator<String> it2 = pkgInMusicList.iterator();
            while (true) {
                if (!it2.hasNext()) {
                    break;
                }
                String pkg = it2.next();
                if (!TextUtils.isEmpty(pkg) && !this.mForceStartWhiteList.contains(pkg)) {
                    hasPkgNotInList = true;
                    break;
                }
            }
        }
        if (!hasPkgNotInList) {
            result = true;
        }
        VLog.d(TAG, "play active packages:" + pkgInMusicList + " isStarted = " + result);
        return result;
    }

    final class SmartClickConfigObserver extends ConfigurationObserver {
        SmartClickConfigObserver() {
        }

        public void onConfigChange(String file, String name) {
            VLog.d(SmartClickManager.TAG, "onConfigChange file:" + file + " name=" + name);
            if (SmartClickManager.this.mConfigurationManager == null) {
                VLog.i(SmartClickManager.TAG, "mConfigurationManager is null");
            } else {
                SmartClickManager.this.updateConfig();
            }
        }
    }

    private void registerConfigCallback() {
        this.mConfigurationManager.registerObserver(this.mStringList, new SmartClickConfigObserver());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateConfig() {
        this.mStringList = this.mConfigurationManager.getStringList(POLICY_CONFIG_FILE, FORCE_START_LIST_NAME);
        ArrayList<String> tempList = this.mStringList == null ? null : (ArrayList) this.mStringList.getValues();
        if (tempList != null) {
            if (tempList.size() == 0) {
                VLog.d(TAG, "force start list name is empty");
            }
            synchronized (this.mLock) {
                this.mForceStartWhiteList.clear();
                this.mForceStartWhiteList.addAll(tempList);
                this.mForceStartWhiteList.addAll(this.localtempList);
            }
        }
        VLog.d(TAG, "updateConfig: mForceStartWhiteList=" + tempList);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getAppName(int pID) {
        try {
            String processName = this.am.getProcNameByPid(pID);
            return processName;
        } catch (Exception e) {
            VLog.e(TAG, "getProcNameByPid fail", e);
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isStreamTypeMatch(int streamType) {
        switch (streamType) {
            case 0:
            case 3:
                return true;
            default:
                return false;
        }
    }

    private class AudioFeatureCallback extends AudioFeatures.AudioFeatureCallback {
        AudioFeatureCallback(Context context, String arg0, Object obj) {
            super(context, arg0, obj);
        }

        public String onCallback(String receiveAudioState, Object obj) {
            try {
                if (TextUtils.isEmpty(receiveAudioState) || !receiveAudioState.startsWith(SmartClickManager.ARG)) {
                    return null;
                }
                String subStr = receiveAudioState.substring(SmartClickManager.ARG.length());
                String[] split = subStr.split(";");
                if (split.length >= 3) {
                    String pidStr = split[0].split("=")[1];
                    String streamTypeStr = split[1].split("=")[1];
                    String playStateStr = split[2].split("=")[1];
                    int pid = Integer.valueOf(pidStr).intValue();
                    int streamType = Integer.valueOf(streamTypeStr).intValue();
                    int playState = Integer.valueOf(playStateStr).intValue();
                    if (!SmartClickManager.this.isStreamTypeMatch(streamType)) {
                        return null;
                    }
                    synchronized (SmartClickManager.this.mLock) {
                        AudioFeatureRecord tempRecord = null;
                        Iterator it = SmartClickManager.this.mAudioFeatureRecordList.iterator();
                        while (it.hasNext()) {
                            AudioFeatureRecord record = (AudioFeatureRecord) it.next();
                            if (record.pid == pid && record.streamType == streamType) {
                                tempRecord = record;
                            }
                        }
                        if (playState == 1) {
                            if (tempRecord == null) {
                                tempRecord = SmartClickManager.this.new AudioFeatureRecord();
                            }
                            String pkg = SmartClickManager.this.getAppName(pid);
                            VLog.d(SmartClickManager.TAG, "play music pid:" + pid + " appname:" + pkg + " streamType:" + streamType);
                            if (!TextUtils.isEmpty(pkg)) {
                                tempRecord.pid = pid;
                                tempRecord.streamType = streamType;
                                tempRecord.packageName = pkg;
                                SmartClickManager.this.mAudioFeatureRecordList.add(tempRecord);
                            }
                        } else if (tempRecord != null) {
                            SmartClickManager.this.mAudioFeatureRecordList.remove(tempRecord);
                        }
                    }
                    return null;
                }
                return null;
            } catch (NumberFormatException e) {
                VLog.d(SmartClickManager.TAG, "AudioFeatureCallback error", e);
                return null;
            }
        }
    }

    class AudioFeatureRecord {
        String packageName;
        int pid;
        int streamType;

        AudioFeatureRecord() {
        }
    }
}
