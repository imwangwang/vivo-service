package com.vivo.services.qos.scene.list;

import android.content.Context;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.SparseArray;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AudioScene extends BaseScene implements IBinder.DeathRecipient {
    private static final String AUDIO_FLING_SERVICE = "media.audio_flinger";
    private static final SparseArray<ProcessRecord> sAudioOnProcessMap = new SparseArray<>();
    private static final SparseArray<ProcessRecord> sRecordOnProcessMap = new SparseArray<>();
    private IBinder mAudioFlingBinder;

    public AudioScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void active() {
        linkToDeath();
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void inactive() {
        if (this.mAudioFlingBinder != null) {
            try {
                this.mAudioFlingBinder.unlinkToDeath(this, 0);
            } catch (Exception e) {
            }
        }
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    public void onStateChanged(boolean begin, int uid, int pid, String reason) {
        linkToDeath();
        if (pid <= 0 || uid < 1000) {
            return;
        }
        synchronized (AudioScene.class) {
            SparseArray<ProcessRecord> processRecordMap = "audio".equals(reason) ? sAudioOnProcessMap : sRecordOnProcessMap;
            ProcessRecord processRecord = processRecordMap.get(pid);
            if (processRecord == null) {
                if (begin) {
                    ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(pid);
                    if (processInfo != null && processInfo.mUid == uid) {
                        processRecordMap.put(pid, new ProcessRecord(uid, pid, processInfo.mPkgName, processInfo.mProcName));
                        sendStates(true, uid, pid, processInfo.mPkgName, processInfo.mProcName, reason);
                    }
                }
            } else if (!begin && processRecord.uid == uid) {
                processRecordMap.remove(pid);
                sendStates(false, uid, pid, processRecord.pkgName, processRecord.processName, reason);
            }
        }
    }

    private void linkToDeath() {
        if (this.mAudioFlingBinder != null) {
            return;
        }
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.scene.list.AudioScene$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() throws RemoteException {
                this.f$0.lambda$linkToDeath$0();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$linkToDeath$0() throws RemoteException {
        if (this.mAudioFlingBinder != null) {
            return;
        }
        this.mAudioFlingBinder = ServiceManager.getService(AUDIO_FLING_SERVICE);
        if (this.mAudioFlingBinder != null) {
            try {
                this.mAudioFlingBinder.linkToDeath(this, 0);
                VSlog.i(this.TAG, "linkToDeath success!");
            } catch (Exception e) {
                this.mAudioFlingBinder = null;
                VSlog.e(this.TAG, "linkToDeath failed!");
            }
        }
    }

    private void sendStates(boolean begin, int uid, int pid, String pkgName, String processName, String reason) {
        onSceneChangeNotify(-1, -1, begin, uid, pid, -1, pkgName, processName, null, -1, reason, -1L);
    }

    @Override // android.os.IBinder.DeathRecipient
    public void binderDied() {
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.scene.list.AudioScene$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$binderDied$1();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$binderDied$1() {
        VSlog.e(this.TAG, "audioServer has died!!!");
        this.mAudioFlingBinder = null;
        synchronized (AudioScene.class) {
            int audioSize = sAudioOnProcessMap.size();
            for (int i = 0; i < audioSize; i++) {
                ProcessRecord processRecord = sAudioOnProcessMap.get(sAudioOnProcessMap.keyAt(i));
                if (processRecord != null) {
                    sendStates(false, processRecord.uid, processRecord.pid, processRecord.pkgName, processRecord.processName, "audio");
                }
            }
            sAudioOnProcessMap.clear();
            int recordSize = sRecordOnProcessMap.size();
            for (int i2 = 0; i2 < recordSize; i2++) {
                ProcessRecord processRecord2 = sRecordOnProcessMap.get(sRecordOnProcessMap.keyAt(i2));
                if (processRecord2 != null) {
                    sendStates(false, processRecord2.uid, processRecord2.pid, processRecord2.pkgName, processRecord2.processName, "record");
                }
            }
            sRecordOnProcessMap.clear();
        }
    }

    private static class ProcessRecord {
        private final int pid;
        private final String pkgName;
        private final String processName;
        private final int uid;

        private ProcessRecord(int uid, int pid, String pkgName, String processName) {
            this.uid = uid;
            this.pid = pid;
            this.pkgName = pkgName;
            this.processName = processName;
        }
    }
}
