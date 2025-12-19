package com.vivo.services.qos.scene.list;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.text.TextUtils;
import android.util.SparseArray;
import com.vivo.services.qos.scene.BaseScene;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VideoScene extends BaseScene implements IBinder.DeathRecipient {
    private static final String ACTION_PACKAGE_FREEZE = "vivo.intent.action.PACKAGE_FREEZE";
    private static final String MEDIA_PLAYER_SERVICE = "media.player";
    private static final SparseArray<String[]> sVideoOnUidMap = new SparseArray<>();
    private IBinder mMediaPlayerBinder;
    private final FrozenReceiver mReceiver;

    public VideoScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
        this.mReceiver = new FrozenReceiver();
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void active() {
        registerReceiver();
        linkToDeath();
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void inactive() {
        unRegisterReceiver();
        if (this.mMediaPlayerBinder != null) {
            try {
                this.mMediaPlayerBinder.unlinkToDeath(this, 0);
            } catch (Exception e) {
            }
        }
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    public void onStateChanged(boolean begin, int uid) {
        if (this.mContext == null) {
            return;
        }
        linkToDeath();
        synchronized (sVideoOnUidMap) {
            if (begin) {
                if (!sVideoOnUidMap.contains(uid)) {
                    String[] packages = this.mContext.getPackageManager().getPackagesForUid(uid);
                    if (packages != null && packages.length > 0) {
                        String pkgName = packages[0];
                        if (!TextUtils.isEmpty(pkgName)) {
                            sVideoOnUidMap.put(uid, packages);
                            sendStates(true, uid, pkgName);
                        }
                    }
                }
            } else if (sVideoOnUidMap.contains(uid)) {
                String[] packages2 = sVideoOnUidMap.get(uid);
                sVideoOnUidMap.remove(uid);
                if (packages2 != null && packages2.length > 0) {
                    String pkgName2 = packages2[0];
                    if (!TextUtils.isEmpty(pkgName2)) {
                        sendStates(false, uid, pkgName2);
                    }
                }
            }
        }
    }

    private void linkToDeath() {
        if (this.mMediaPlayerBinder != null) {
            return;
        }
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.scene.list.VideoScene$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() throws RemoteException {
                this.f$0.lambda$linkToDeath$0();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$linkToDeath$0() throws RemoteException {
        this.mMediaPlayerBinder = ServiceManager.getService(MEDIA_PLAYER_SERVICE);
        if (this.mMediaPlayerBinder != null) {
            try {
                this.mMediaPlayerBinder.linkToDeath(this, 0);
                VSlog.i(this.TAG, "linkToDeath success!");
            } catch (Exception e) {
                this.mMediaPlayerBinder = null;
                VSlog.e(this.TAG, "linkToDeath failed!");
            }
        }
    }

    private void registerReceiver() {
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(ACTION_PACKAGE_FREEZE);
        this.mContext.registerReceiver(this.mReceiver, intentFilter, 2);
    }

    private void unRegisterReceiver() {
        this.mContext.unregisterReceiver(this.mReceiver);
    }

    private void sendStates(boolean begin, int uid, String pkgName) {
        onSceneChangeNotify(-1, -1, begin, uid, -1, -1, pkgName, null, null, -1, null, -1L);
    }

    @Override // android.os.IBinder.DeathRecipient
    public void binderDied() {
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.scene.list.VideoScene$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$binderDied$1();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$binderDied$1() {
        VSlog.w(this.TAG, "mediaServer has died!!!");
        this.mMediaPlayerBinder = null;
        synchronized (sVideoOnUidMap) {
            int videoSize = sVideoOnUidMap.size();
            for (int i = 0; i < videoSize; i++) {
                int uid = sVideoOnUidMap.keyAt(i);
                String[] pkgNameList = sVideoOnUidMap.get(uid);
                if (pkgNameList != null) {
                    for (String pkgName : pkgNameList) {
                        if (!TextUtils.isEmpty(pkgName)) {
                            sendStates(false, uid, pkgName);
                        }
                    }
                }
            }
            sVideoOnUidMap.clear();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    final class FrozenReceiver extends BroadcastReceiver {
        private FrozenReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, final Intent intent) {
            if (intent == null) {
                return;
            }
            VideoScene.this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.scene.list.VideoScene$FrozenReceiver$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onReceive$0(intent);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReceive$0(Intent finalIntent) {
            int uid = finalIntent.getIntExtra("android.intent.extra.UID", -1);
            synchronized (VideoScene.sVideoOnUidMap) {
                if (uid > 0) {
                    if (VideoScene.sVideoOnUidMap.contains(uid)) {
                        String action = finalIntent.getAction();
                        String pkgName = finalIntent.getStringExtra("android.intent.extra.PACKAGE_NAME");
                        VSlog.i(VideoScene.this.TAG, "FrozenReceiver action:" + action + " uid:" + uid + " pkgName:" + pkgName);
                        if (VideoScene.ACTION_PACKAGE_FREEZE.equals(action) && !TextUtils.isEmpty(pkgName)) {
                            VideoScene.this.onStateChanged(false, uid);
                        }
                    }
                }
            }
        }
    }
}
