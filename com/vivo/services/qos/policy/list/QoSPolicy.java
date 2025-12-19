package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Trace;
import android.text.TextUtils;
import android.util.ArraySet;
import com.android.server.ThreadPriorityBooster;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneConstants;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.qos.util.ProcessUtils;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.rms.GameOptManager;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class QoSPolicy extends BasePolicy implements ISceneListener {
    private static final int CALL_STATE_ACTIVE = 3;
    private static final int CALL_STATE_ANSWER = 2;
    private static final int CALL_STATE_IDLE = 0;
    private static final int CALL_STATE_RINGING = 1;
    private static final long CANCEL_AUDIO_PROCESSES_QOS_DELAY_MILLIS = 5000;
    private static final long CANCEL_CANCEL_SMART_WINDOW_ANIM_QOS_DELAY_MILLIS = 2000;
    private static final long CANCEL_GPS_PROCESSES_QOS_DELAY_MILLIS = 5000;
    private static final long CANCEL_VIDEO_PROCESSES_QOS_DELAY_MILLIS = 5000;
    private static final long DEFAULT_CANCEL_PROCESSES_QOS_DELAY_MILLIS = 5000;
    private int mAgentPid;
    int mAppInFreeformPid;
    private int mAudioCount;
    private int mGPSCount;
    boolean mHasDoPortraitPolicy;
    boolean mHasSpeedFreeform;
    private int mImsPid;
    private int mLiveWallpaperPid;
    private int mMediaCodeCount;
    private boolean mPhoneCallScene;
    private int mPhonePid;
    private int mRildPid;
    private int mRildPidC2;
    private int mSmartAnswerPid;
    boolean mSystemCameraOpen;
    private int mVideoCount;

    public QoSPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mAppInFreeformPid = 0;
        this.mHasSpeedFreeform = false;
        this.mHasDoPortraitPolicy = false;
        this.mSystemCameraOpen = false;
        this.mSmartAnswerPid = -1;
        this.mAgentPid = -1;
        this.mRildPid = -1;
        this.mRildPidC2 = -1;
        this.mPhonePid = -1;
        this.mImsPid = -1;
        setScheduler(new H(QoSCoreThread.getInstance().getLooper()));
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(7, this);
        QoSManager.getInstance().registerScene(6, this);
        QoSManager.getInstance().registerScene(10, this);
        QoSManager.getInstance().registerScene(4, this);
        QoSManager.getInstance().registerScene(11, this);
        QoSManager.getInstance().registerScene(3, this);
        QoSManager.getInstance().registerScene(13, this);
        QoSManager.getInstance().registerScene(12, this);
        QoSManager.getInstance().registerScene(8, this);
        QoSManager.getInstance().registerScene(5, this);
        QoSManager.getInstance().registerScene(9, this);
        QoSManager.getInstance().registerScene(17, this);
        QoSManager.getInstance().registerScene(2, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(7, this);
        QoSManager.getInstance().unRegisterScene(6, this);
        QoSManager.getInstance().unRegisterScene(10, this);
        QoSManager.getInstance().unRegisterScene(4, this);
        QoSManager.getInstance().unRegisterScene(11, this);
        QoSManager.getInstance().unRegisterScene(3, this);
        QoSManager.getInstance().unRegisterScene(13, this);
        QoSManager.getInstance().unRegisterScene(12, this);
        QoSManager.getInstance().unRegisterScene(8, this);
        QoSManager.getInstance().unRegisterScene(5, this);
        QoSManager.getInstance().unRegisterScene(9, this);
        QoSManager.getInstance().unRegisterScene(17, this);
        QoSManager.getInstance().unRegisterScene(2, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        if (sceneId == 3) {
            onAnimationScene(begin, type);
            return;
        }
        if (sceneId == 5) {
            onSmartWindowScene(begin, uid, pid, pkgName, type);
            return;
        }
        if (sceneId == 13) {
            onFaceUnlockScene(begin, type, pid);
            return;
        }
        if (sceneId == 12) {
            onFingerUnlockScene(begin);
            return;
        }
        if (sceneId == 9) {
            onScanScene(begin, reason);
            return;
        }
        if (sceneId == 8) {
            onCameraScene(begin, uid, pkgName, reason, type);
            return;
        }
        if (sceneId == 4) {
            onGameScene(begin);
            return;
        }
        if (sceneId == 6) {
            onAudioScene(begin, pid);
            if ("record".equals(reason)) {
                setMediaCodeQos(begin);
                return;
            }
            return;
        }
        if (sceneId == 10) {
            onBluetoothScene(begin, reason);
            return;
        }
        if (sceneId == 7) {
            onVideoScene(begin, uid, -1);
            return;
        }
        if (sceneId == 11) {
            onGPSScene(begin);
            return;
        }
        if (sceneId == 2) {
            if (type == 1) {
                if (GameOptManager.isGamePlaying() && GameOptManager.getGamePid() != pid && QoSManager.getInstance().isAppInFreeform(pkgName, uid)) {
                    VSlog.d(this.TAG, " game mode and scroll freezeform app " + pkgName + (begin ? " set qos 3" : "cacel qos 3"));
                    this.mAppInFreeformPid = begin ? pid : 0;
                    this.mHasSpeedFreeform = begin;
                    QoSUtils.setProcessQoS(pid, 32, begin);
                    return;
                }
                return;
            }
            if (type == 0 && this.mHasSpeedFreeform && this.mAppInFreeformPid != 0 && this.mAppInFreeformPid != pid) {
                VSlog.d(this.TAG, " game mode change focus and cacel app freezefrom app qos mAppInFreeformPid " + this.mAppInFreeformPid);
                QoSUtils.setProcessQoS(this.mAppInFreeformPid, 32, false);
                this.mHasSpeedFreeform = false;
                this.mAppInFreeformPid = 0;
            }
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
        if (data != null && sceneId == 17) {
            onInputMethodScene(data);
        }
    }

    public void onMediaCodecScene(boolean begin) {
        int lastMediaCodeCount = this.mMediaCodeCount;
        if (begin) {
            this.mMediaCodeCount++;
        } else {
            this.mMediaCodeCount--;
            if (this.mMediaCodeCount < 0) {
                this.mMediaCodeCount = 0;
            }
        }
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "onMediaCodec mMediaCodeCount=" + this.mMediaCodeCount);
        }
        if (lastMediaCodeCount == 0 && this.mMediaCodeCount > 0) {
            setMediaCodeQos(begin);
        } else if (lastMediaCodeCount > 0 && this.mMediaCodeCount == 0) {
            setMediaCodeQos(begin);
        }
    }

    public void setQoSForCamera(boolean set, Bundle qosLists) {
        if (qosLists != null) {
            Set<String> pidList = qosLists.keySet();
            for (String pid : pidList) {
                if (!TextUtils.isEmpty(pid)) {
                    try {
                        int qos = QoSUtils.getQoSFromIndex(qosLists.getInt(pid));
                        QoSUtils.setThreadQoS(Integer.parseInt(pid), qos, set);
                    } catch (Exception e) {
                    }
                }
            }
        }
    }

    public void onVideoScene(boolean begin, int uid, int pid) {
        int lastVideoCount = this.mVideoCount;
        if (begin) {
            this.mVideoCount++;
        } else {
            this.mVideoCount--;
            if (this.mVideoCount < 0) {
                this.mVideoCount = 0;
            }
        }
        if (pid > 0) {
            QoSUtils.setProcessQoS(pid, 32, begin);
        } else {
            setLiveWallpaperToQoSIfNeeded(begin, uid);
        }
        if (lastVideoCount == 0 && this.mVideoCount > 0) {
            if (QoSConfigManager.DEBUG) {
                VSlog.d(this.TAG, "Video On.");
            }
            if (!this.mScheduler.hasMessages(3)) {
                setSceneQoS(true, 7, null);
                return;
            } else {
                this.mScheduler.removeMessages(3);
                return;
            }
        }
        if (lastVideoCount > 0 && this.mVideoCount == 0) {
            if (QoSConfigManager.DEBUG) {
                VSlog.d(this.TAG, "Video Off.");
            }
            this.mScheduler.removeMessages(3);
            this.mScheduler.sendEmptyMessageDelayed(3, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        }
    }

    public void setSmartWindowAnimQoS(boolean begin, int tid, int windowMode, int qosLevel) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "setSmartWindowAnimQoS begin = " + begin + " tid = " + tid + " qosLevel = " + qosLevel);
        }
        if (!SceneStateManager.getInstance().hasState(4) && tid != 0 && windowMode == 106) {
            if (qosLevel > 0) {
                QoSUtils.setProcessQoS(tid, QoSUtils.getQoSFromIndex(qosLevel), begin);
            } else {
                ThreadPriorityBooster.setSvpThread(tid, 1, begin);
            }
            int what = qosLevel > 0 ? 5 : 7;
            if (begin) {
                this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(what, Integer.valueOf(tid)), 2000L);
            } else {
                this.mScheduler.removeMessages(what);
            }
        }
    }

    public void onVirtualDisplayDeviceChanged(String pkgName, int uid, boolean start) {
        ProcessInfo pi = AppManager.getInstance().getProcessInfo(uid, pkgName);
        if (pi != null && !"com.vivo.sps".equals(pi.mPkgName)) {
            QoSUtils.setProcessQoS(pi.mPid, 32, start);
        }
    }

    private void onAnimationScene(boolean begin, int type) {
        if (type == 0) {
            if (begin) {
                QoSUtils.setRscResumeCpus();
            }
            QoSUtils.setProcessQoS(SceneStateManager.getHiBoardPid(), 32, begin);
        } else if (type == 1) {
            QoSUtils.setProcessQoS(SceneStateManager.getSystemUiPid(), 32, begin);
        }
    }

    private void onInputMethodScene(Bundle data) {
        int type = data.getInt(QoSConstants.BUNDLE_KEY_START_TYPE);
        boolean begin = data.getBoolean("begin");
        if (type == 0) {
            int pid = data.getInt("pid");
            QoSUtils.setProcessQoS(pid, 64, begin);
            return;
        }
        if (type == 1) {
            boolean isGaming = SceneStateManager.getInstance().hasState(4);
            int qosLevel = isGaming ? 16 : 32;
            ArrayList<Integer> list = data.getIntegerArrayList(QoSConstants.BUNDLE_KEY_THREADS);
            if (list != null) {
                Iterator<Integer> it = list.iterator();
                while (it.hasNext()) {
                    Integer tid = it.next();
                    QoSUtils.setProcessQoS(tid.intValue(), qosLevel, begin);
                }
            }
        }
    }

    private void onSmartWindowScene(boolean begin, int uid, int pid, String pkgName, int type) {
        boolean isGaming = SceneStateManager.getInstance().hasState(4);
        if (!begin && type == 6 && !this.mScheduler.hasMessages(6)) {
            QoSUtils.setProcessQoS(SceneStateManager.getSystemUiPid(), 1, true);
            this.mScheduler.sendEmptyMessageDelayed(6, 750L);
        }
        if (isGaming) {
            if (!begin) {
                boolean hasMessage = this.mScheduler.hasMessages(1);
                if (hasMessage) {
                    this.mScheduler.removeMessages(1);
                }
                QoSUtils.setProcessQoS(pid, hasMessage ? 32 : 16, false);
                return;
            }
            QoSUtils.setProcessQoS(pid, 32, true);
            this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(1, uid, pid, pkgName), 2000L);
        }
    }

    private void onFaceUnlockScene(boolean begin, int type, int pid) {
        if (type == 1) {
            QoSUtils.setProcessQoS(pid, 32, begin);
        } else {
            setSceneQoS(begin, 13, null);
        }
    }

    private void onFingerUnlockScene(boolean begin) {
        setSceneQoS(begin, 12, null);
    }

    private void onScanScene(boolean begin, String reason) {
        if (SceneConstants.SCAN_REASON_SCENE_SWITCH.equals(reason)) {
            setSceneQoS(begin, 9, null);
        }
    }

    private void onCameraScene(boolean begin, int uid, String pkgName, String reason, int actionType) {
        VSlog.i(this.TAG, "onCameraScene begin:" + begin + " uid:" + uid + " pkgName:" + pkgName + " reason:" + reason + " actionType:" + actionType);
        boolean z = false;
        if (actionType == 0) {
            if ("com.android.camera".equals(pkgName)) {
                this.mSystemCameraOpen = begin;
                setSceneQoS(begin, 8, null);
                QoSUtils.enableRscDepList(!begin);
                if (!begin) {
                    doPortraitPolicy(false, 0);
                    return;
                }
                return;
            }
            if (!"com.vivo.faceui".equals(pkgName)) {
                setSceneQoS(begin, 9, null);
                QoSUtils.enableRscDepList(!begin);
                return;
            }
            return;
        }
        if (actionType == 1) {
            QoSConfigManager.QoSProcess mediaModulePro = QoSConfigManager.getInstance().getQoSProcess(QoSConfigConstants.TAG_ANDROID_MEDIA_MODULE);
            if (mediaModulePro != null) {
                int pid = QoSConfigManager.getInstance().getPidForQoSProcess(mediaModulePro);
                QoSUtils.setProcessQoS(pid, 32, begin);
                return;
            }
            return;
        }
        if (actionType == 3) {
            onVideoScene(begin, uid, -1);
            return;
        }
        if (actionType == 99) {
            QoSConfigManager.QoSProcess camera3rdPro = QoSConfigManager.getInstance().getQoSProcess(QoSConfigConstants.TAG_CAMERA_3RD);
            if (camera3rdPro != null) {
                if (this.mSystemCameraOpen && (SceneConstants.CameraModuleId.PORTRAIT_ID.equals(reason) || (SceneConstants.CameraModuleId.PHOTO_ID.equals(reason) && ("PD2429".equals(DeviceUtils.getModel()) || "PD2437F_EX".equals(DeviceUtils.getModel()))))) {
                    QoSUtils.setProcessQoS(camera3rdPro.mPid, 32, begin);
                }
                QoSUtils.setProcessQoS(camera3rdPro.mPid, 32, begin);
                return;
            }
            return;
        }
        if (actionType == 5 && begin && this.mSystemCameraOpen) {
            if (SceneConstants.CameraModuleId.PORTRAIT_ID.equals(reason) || (SceneConstants.CameraModuleId.PHOTO_ID.equals(reason) && ("PD2429".equals(DeviceUtils.getModel()) || "PD2437F_EX".equals(DeviceUtils.getModel())))) {
                z = true;
            }
            doPortraitPolicy(z, 5);
        }
    }

    private void onGameScene(boolean begin) {
        setSceneQoS(begin, 4, null);
    }

    private void onAudioScene(boolean begin, int pid) {
        if (SceneStateManager.getSystemUiPid() != pid) {
            QoSUtils.setProcessQoS(pid, 32, begin);
        }
        int lastAudioCount = this.mAudioCount;
        if (begin) {
            this.mAudioCount++;
        } else {
            this.mAudioCount--;
            if (this.mAudioCount < 0) {
                this.mAudioCount = 0;
            }
        }
        if (lastAudioCount == 0 && this.mAudioCount > 0) {
            if (QoSConfigManager.DEBUG) {
                VSlog.d(this.TAG, "Audio On.");
            }
            if (!this.mScheduler.hasMessages(2)) {
                setSceneQoS(true, 6, null);
                return;
            } else {
                this.mScheduler.removeMessages(2);
                return;
            }
        }
        if (lastAudioCount > 0 && this.mAudioCount == 0) {
            if (QoSConfigManager.DEBUG) {
                VSlog.d(this.TAG, "Audio Off.");
            }
            this.mScheduler.removeMessages(2);
            this.mScheduler.sendEmptyMessageDelayed(2, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        }
    }

    private void onBluetoothScene(boolean begin, String reason) {
        if (reason == null) {
            setSceneQoS(begin, 10, null);
            QoSConfigManager.QoSProcess blueToothPro = QoSConfigManager.getInstance().getQoSProcess(QoSConfigConstants.TAG_BLUETOOTH);
            String boostBlueToothThread = DeviceUtils.isMTK() ? QoSConstants.PROCESS_NAME_BLUETOOTH_A2DP : QoSConstants.PROCESS_NAME_BLUETOOTH_MEDIA;
            int boostBlueToothTid = ProcessUtils.getTidForComm(blueToothPro.mPid, boostBlueToothThread);
            if (boostBlueToothTid < 0) {
                return;
            }
            QoSUtils.setThreadQoS(boostBlueToothTid, 1, begin);
            return;
        }
        ArrayList<QoSConfigManager.SceneQoSTag> blueToothTags = QoSConfigManager.getSceneQoSTagList(10);
        Iterator<QoSConfigManager.SceneQoSTag> it = blueToothTags.iterator();
        while (it.hasNext()) {
            QoSConfigManager.SceneQoSTag tag = it.next();
            if (tag.mPid > 0) {
                QoSUtils.setProcessQoS(tag.mPid, 64, begin);
            }
        }
    }

    private void doPortraitPolicy(boolean begin, int actionType) {
        VSlog.i(this.TAG, "doPortraitPolicy begin:" + begin + " actionType:" + actionType);
        if (begin && !this.mHasDoPortraitPolicy) {
            this.mHasDoPortraitPolicy = true;
            QoSConfigManager.QoSProcess camera3rd = QoSConfigManager.getInstance().getQoSProcess(QoSConfigConstants.TAG_CAMERA_3RD);
            if (camera3rd != null && actionType == 5) {
                VSlog.i(this.TAG, "camera3rd from 3 to 2 pid:" + camera3rd.mPid);
                QoSUtils.setProcessQoS(camera3rd.mPid, 32, false);
                QoSUtils.setProcessQoS(camera3rd.mPid, 16, true);
                return;
            }
            return;
        }
        if (!begin && this.mHasDoPortraitPolicy) {
            this.mHasDoPortraitPolicy = false;
            QoSConfigManager.QoSProcess camera3rd2 = QoSConfigManager.getInstance().getQoSProcess(QoSConfigConstants.TAG_CAMERA_3RD);
            if (camera3rd2 != null) {
                if (actionType == 5) {
                    VSlog.i(this.TAG, "camera3rd from 2 to 3 pid:" + camera3rd2.mPid);
                    QoSUtils.setProcessQoS(camera3rd2.mPid, 16, false);
                    QoSUtils.setProcessQoS(camera3rd2.mPid, 32, true);
                } else if (actionType == 0) {
                    VSlog.i(this.TAG, "camera3rd from 2 to 0 pid:" + camera3rd2.mPid);
                    QoSUtils.setProcessQoS(camera3rd2.mPid, 16, false);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void clearMediaCodecCount() {
        if (this.mMediaCodeCount > 0 && !SceneStateManager.getInstance().hasState(6) && !SceneStateManager.getInstance().hasState(7) && !SceneStateManager.getInstance().hasState(16)) {
            VSlog.i(this.TAG, "clearMediaCodecCount");
            this.mMediaCodeCount = 0;
            setMediaCodeQos(false);
        }
    }

    private void setMediaCodeQos(boolean begin) {
        QoSConfigManager.QoSProcess mediaCodePro = QoSConfigManager.getInstance().getQoSProcess("media.swcodec");
        if (mediaCodePro != null && QoSUtils.SUPPORT_RSC_DEPLIST) {
            QoSUtils.setProcessQoS(mediaCodePro.mPid, 1, begin);
        }
    }

    private void setLiveWallpaperToQoSIfNeeded(boolean begin, int uid) {
        if (uid < 1000) {
            return;
        }
        if (begin) {
            if (this.mLiveWallpaperPid > 0) {
                return;
            }
            List<ProcessInfo> info = AppManager.getInstance().getProcessInfoListForUid(uid);
            int pid = -1;
            String procName = null;
            if (info != null) {
                Iterator<ProcessInfo> it = info.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        break;
                    }
                    ProcessInfo process = it.next();
                    if (process != null && process.isVisible() && !process.isFgActivity()) {
                        pid = process.mPid;
                        procName = process.mProcName;
                        break;
                    }
                }
            }
            if (pid > 0 && procName != null && procName.startsWith(QoSConstants.PKG_LIVEWALLPAPER)) {
                this.mLiveWallpaperPid = pid;
                QoSUtils.setProcessQoS(pid, 32, true);
                return;
            }
            return;
        }
        if (this.mLiveWallpaperPid > 0) {
            ProcessInfo info2 = AppManager.getInstance().getProcessInfo(this.mLiveWallpaperPid);
            if (info2 != null) {
                if (info2.mUid == uid) {
                    QoSUtils.setProcessQoS(this.mLiveWallpaperPid, 32, false);
                    this.mLiveWallpaperPid = -1;
                    return;
                }
                return;
            }
            this.mLiveWallpaperPid = -1;
        }
    }

    private void onGPSScene(boolean begin) {
        int lastGpsCount = this.mGPSCount;
        if (begin) {
            this.mGPSCount++;
        } else {
            this.mGPSCount--;
            if (this.mGPSCount < 0) {
                this.mGPSCount = 0;
            }
        }
        if (lastGpsCount == 0 && this.mGPSCount > 0) {
            if (QoSConfigManager.DEBUG) {
                VSlog.d(this.TAG, "Gps On.");
            }
            if (!this.mScheduler.hasMessages(4)) {
                setSceneQoS(true, 11, null);
                return;
            } else {
                this.mScheduler.removeMessages(4);
                return;
            }
        }
        if (lastGpsCount > 0 && this.mGPSCount == 0) {
            if (QoSConfigManager.DEBUG) {
                VSlog.d(this.TAG, "Gps Off.");
            }
            this.mScheduler.removeMessages(4);
            this.mScheduler.sendEmptyMessageDelayed(4, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        }
    }

    public void setQoSForHiboard(boolean set, int tid) {
        if (tid <= 0) {
            VSlog.d(this.TAG, "return! if hiboard tid=" + tid);
        } else {
            QoSUtils.setThreadQoS(tid, 32, set);
        }
    }

    private void notifyCallAnswerScene() {
        Trace.traceBegin(64L, "notifyCallAnswerScene");
        String imsTag = "";
        String rildTag = "";
        if (DeviceUtils.isQCOM()) {
            imsTag = QoSConfigConstants.TAG_QC_IMS;
            rildTag = QoSConfigConstants.TAG_QCRILNRD;
        } else if (DeviceUtils.isMTK()) {
            imsTag = QoSConfigConstants.TAG_MTK_IMS;
            rildTag = QoSConfigConstants.TAG_MTKFUSIONRILD;
        }
        notifyCallAnswerSceneSub(rildTag, this.mRildPid);
        notifyCallAnswerSceneSub(imsTag, this.mImsPid);
        notifyCallAnswerSceneSub(QoSConfigConstants.TAG_PHONE, this.mPhonePid);
        Trace.traceEnd(64L);
    }

    private void notifyCallAnswerSceneSub(String tag, int pidField) {
        if (!TextUtils.isEmpty(tag) && pidField < 0) {
            if (tag.equals(QoSConfigConstants.TAG_QCRILNRD)) {
                ArraySet<Integer> qcRilPids = QoSConfigManager.getInstance().getQcrilNrdList();
                if (qcRilPids.size() > 0) {
                    this.mRildPid = qcRilPids.valueAt(0).intValue();
                    QoSUtils.setProcessQoS(this.mRildPid, 1, true);
                }
                if (qcRilPids.size() > 1) {
                    this.mRildPidC2 = qcRilPids.valueAt(1).intValue();
                    QoSUtils.setProcessQoS(this.mRildPidC2, 1, true);
                    return;
                }
                return;
            }
            QoSConfigManager.QoSProcess process = QoSConfigManager.getInstance().getQoSProcess(tag);
            if (process != null) {
                int pid = QoSConfigManager.getInstance().getPidForQoSProcess(process);
                QoSUtils.setProcessQoS(pid, 1, true);
                if (tag.equals(QoSConfigConstants.TAG_QC_IMS) || tag.equals(QoSConfigConstants.TAG_MTK_IMS)) {
                    this.mImsPid = pid;
                } else if (tag.equals(QoSConfigConstants.TAG_MTKFUSIONRILD)) {
                    this.mRildPid = pid;
                } else if (tag.equals(QoSConfigConstants.TAG_PHONE)) {
                    this.mPhonePid = pid;
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyCallCancelUIScene() {
        Trace.traceBegin(64L, "notifyCallingUIScene");
        if (this.mSmartAnswerPid > 0) {
            QoSUtils.setProcessQoS(this.mSmartAnswerPid, 1, false);
            this.mSmartAnswerPid = -1;
        }
        if (this.mAgentPid > 0) {
            QoSUtils.setProcessQoS(this.mAgentPid, 1, false);
            this.mAgentPid = -1;
        }
        if (this.mRildPid > 0) {
            QoSUtils.setProcessQoS(this.mRildPid, 1, false);
            this.mRildPid = -1;
        }
        if (this.mRildPidC2 > 0) {
            QoSUtils.setProcessQoS(this.mRildPidC2, 1, false);
            this.mRildPidC2 = -1;
        }
        if (this.mPhonePid > 0) {
            QoSUtils.setProcessQoS(this.mPhonePid, 1, false);
            this.mPhonePid = -1;
        }
        if (this.mImsPid > 0) {
            QoSUtils.setProcessQoS(this.mImsPid, 1, false);
            this.mImsPid = -1;
        }
        Trace.traceEnd(64L);
    }

    public void notifyCallingUIScene(int pid, String processName) {
        if (this.mPhoneCallScene && pid > 0) {
            VSlog.i(this.TAG, "notifyCallingUIScene pid:" + pid);
            if (processName.equals(QoSConstants.PKG_SMART_ANSWER)) {
                this.mSmartAnswerPid = pid;
            } else if (processName.equals(QoSConstants.PKG_AGENT)) {
                this.mAgentPid = pid;
            }
            QoSUtils.setProcessQoS(pid, 1, true);
        }
    }

    public void notifyMmsScene(int pid) {
        if (pid > 0) {
            VSlog.d(this.TAG, "notifyMmsScene  pid = " + pid);
            QoSUtils.setProcessQoS(pid, 32, true);
            this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(8, Integer.valueOf(pid)), 1000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setSceneQoS(boolean begin, int sceneId, List<String> skipTag) {
        VSlog.i(this.TAG, "setSceneQoS begin:" + begin + " sceneId:" + sceneId);
        ArrayList<QoSConfigManager.SceneQoSTag> tags = QoSConfigManager.getSceneQoSTagList(sceneId);
        Iterator<QoSConfigManager.SceneQoSTag> it = tags.iterator();
        while (it.hasNext()) {
            QoSConfigManager.SceneQoSTag tag = it.next();
            if (tag.mPid > 0 && tag.mQoSLevel > 0 && (skipTag == null || (tag.mTagName != null && !skipTag.contains(tag.mTagName)))) {
                QoSUtils.setProcessQoS(tag.mPid, tag.mQoSLevel, begin);
            }
        }
    }

    private final class H extends Handler {
        private static final int MSG_CANCEL_AUDIO_PROCESSES_QOS = 2;
        private static final int MSG_CANCEL_CALLER_SCENE_QOS = 10;
        private static final int MSG_CANCEL_GPS_PROCESSES_QOS = 4;
        private static final int MSG_CANCEL_MMS_THREAD_QOS = 8;
        private static final int MSG_CANCEL_MULTI_WINDOW_ANIM_QOS = 6;
        private static final int MSG_CANCEL_SMART_WINDOW_ANIM_PROCESS_QOS = 5;
        private static final int MSG_CANCEL_SMART_WINDOW_ANIM_THREAD_QOS = 7;
        private static final int MSG_CANCEL_VIDEO_PROCESSES_QOS = 3;
        private static final int MSG_HANDLE_SET_QOS = 1;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int what = msg.what;
            switch (what) {
                case 1:
                    QoSUtils.setProcessQoS(msg.arg2, 32, false);
                    QoSUtils.setProcessQoS(msg.arg2, 16, true);
                    break;
                case 2:
                    QoSPolicy.this.setSceneQoS(false, 6, null);
                    QoSPolicy.this.clearMediaCodecCount();
                    break;
                case 3:
                    QoSPolicy.this.setSceneQoS(false, 7, null);
                    QoSPolicy.this.clearMediaCodecCount();
                    break;
                case 4:
                    QoSPolicy.this.setSceneQoS(false, 11, null);
                    break;
                case 5:
                    QoSUtils.setProcessQoS(((Integer) msg.obj).intValue(), 16, false);
                    break;
                case 6:
                    QoSUtils.setProcessQoS(SceneStateManager.getSystemUiPid(), 1, false);
                    break;
                case 7:
                    ThreadPriorityBooster.setSvpThread(((Integer) msg.obj).intValue(), 1, false);
                    break;
                case 8:
                    VSlog.i(QoSPolicy.this.TAG, "cancel mms qos:" + ((Integer) msg.obj).intValue());
                    QoSUtils.setProcessQoS(((Integer) msg.obj).intValue(), 32, false);
                    break;
                case 10:
                    QoSPolicy.this.notifyCallCancelUIScene();
                    break;
            }
        }
    }

    public void notifyCallStateChanged(int callState) {
        VSlog.i(this.TAG, "notifyCallStateChanged callState:" + callState);
        switch (callState) {
            case 0:
            case 3:
                if (this.mPhoneCallScene) {
                    this.mPhoneCallScene = false;
                    this.mScheduler.sendMessage(this.mScheduler.obtainMessage(10));
                    break;
                }
                break;
            case 1:
                this.mPhoneCallScene = true;
                break;
            case 2:
                if (this.mPhoneCallScene) {
                    notifyCallAnswerScene();
                    break;
                }
                break;
        }
    }
}
