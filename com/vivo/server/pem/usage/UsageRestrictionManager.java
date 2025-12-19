package com.vivo.server.pem.usage;

import android.app.ActivityManager;
import android.app.UidObserver;
import android.app.usage.AppStandbyInfo;
import android.content.Context;
import android.os.DeadObjectException;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.util.ArrayMap;
import android.util.SparseIntArray;
import com.android.server.AppSchedulingModuleThread;
import com.android.server.LocalServices;
import com.vivo.server.pem.usage.job.JobRestrictionController;
import com.vivo.server.pem.usage.job.JobRestrictionControllerInternal;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class UsageRestrictionManager implements UsageRestrictionManagerInternal {
    public static final String TAG = "UsageRestrictionManager";
    private final Context mContext;
    private final JobRestrictionController mJobRestrictionController;
    private final ArrayMap<Integer, Integer> mUidProcState = new ArrayMap<>();
    private final SparseIntArray mIsolatedUids = new SparseIntArray();
    private final UidObserver mUidObserver = new AnonymousClass1();
    private final URMessageHandler mURMessageHandler = new URMessageHandler(AppSchedulingModuleThread.get().getLooper());
    private final Handler mHandler = new Handler(AppSchedulingModuleThread.get().getLooper());

    public UsageRestrictionManager(Context context) {
        this.mContext = context;
        this.mJobRestrictionController = new JobRestrictionController(this.mContext, this);
        LocalServices.addService(JobRestrictionControllerInternal.class, this.mJobRestrictionController);
        init();
    }

    private void init() {
        try {
            ActivityManager.getService().registerUidObserver(this.mUidObserver, 3, -1, (String) null);
        } catch (Exception e) {
            VSlog.e(TAG, "registerUidObserver", e);
        }
    }

    /* renamed from: com.vivo.server.pem.usage.UsageRestrictionManager$1, reason: invalid class name */
    class AnonymousClass1 extends UidObserver {
        AnonymousClass1() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onUidStateChanged$0(int uid, int procState) {
            UsageRestrictionManager.this.onUidProcStateChanged(uid, procState);
        }

        public void onUidStateChanged(final int uid, final int procState, long procStateSeq, int capability) {
            UsageRestrictionManager.this.mHandler.post(new Runnable() { // from class: com.vivo.server.pem.usage.UsageRestrictionManager$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onUidStateChanged$0(uid, procState);
                }
            });
        }

        public void onUidGone(int uid, boolean disabled) {
            onUidStateChanged(uid, 20, 0L, 0);
        }
    }

    public Messenger getURMessenger() {
        return this.mURMessageHandler.mURMessenger;
    }

    public void sendMessageToPEM(Message message) {
        this.mURMessageHandler.sendMessageToPEM(message);
    }

    public void setAppStandbyBucket(String packageName, int bucket, int userId, int reason) {
        VSlog.d(TAG, "setAppStandbyBucket");
    }

    public void setAppStandbyBuckets(List<AppStandbyInfo> appBuckets, int userId) {
        VSlog.d(TAG, "setAppStandbyBuckets");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onUidProcStateChanged(int uid, int procState) {
        if (procState == 20) {
            this.mUidProcState.remove(Integer.valueOf(uid));
        } else {
            this.mUidProcState.put(Integer.valueOf(uid), Integer.valueOf(procState));
        }
        this.mJobRestrictionController.noteUidProcStateChanged(uid, procState);
    }

    public void noteIsolatedUidChangedLocked(int isolatedUid, int ownerUid, boolean add) {
        if (add) {
            this.mIsolatedUids.put(isolatedUid, ownerUid);
        } else {
            this.mIsolatedUids.delete(isolatedUid);
        }
    }

    public int getOwnerUidOfIsolatedUid(int isolatedUid) {
        return this.mIsolatedUids.get(isolatedUid, isolatedUid);
    }

    public int getUidState(int uid) {
        return this.mUidProcState.getOrDefault(Integer.valueOf(uid), 20).intValue();
    }

    private class URMessageHandler extends Handler {
        private Messenger mPEMMessenger;
        private final Messenger mURMessenger;

        private URMessageHandler(Looper looper) {
            super(looper);
            this.mURMessenger = new Messenger(this);
            this.mPEMMessenger = new Messenger(new FakePEM(looper));
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int msgMain = msg.what & URMessenger.MSG_MAIN_MASK;
            switch (msgMain) {
                case 0:
                    switch (msg.what) {
                        case 1:
                            this.mPEMMessenger = msg.replyTo;
                            VSlog.d(UsageRestrictionManager.TAG, "shake hands with pem");
                            break;
                    }
                case 65536:
                    break;
                default:
                    return;
            }
            UsageRestrictionManager.this.mJobRestrictionController.handleUsageRestrictionMessage(msg);
        }

        void sendMessageToPEM(Message message) throws RemoteException {
            try {
                this.mPEMMessenger.send(message);
            } catch (DeadObjectException e) {
                this.mPEMMessenger = new Messenger(new FakePEM(getLooper()));
                VSlog.e(UsageRestrictionManager.TAG, "send message to dead PEM", e);
            } catch (Exception e2) {
                VSlog.e(UsageRestrictionManager.TAG, "sendMessageToPEM", e2);
            }
        }
    }

    private static class FakePEM extends Handler {
        private FakePEM(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            VSlog.w(UsageRestrictionManager.TAG, "PEM is offline, discard message " + msg.what);
        }
    }
}
