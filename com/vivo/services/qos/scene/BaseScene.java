package com.vivo.services.qos.scene;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import com.vivo.services.qos.QoSCoreThread;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public abstract class BaseScene {
    protected final String TAG;
    protected final Context mContext;
    protected final int mSceneId;
    public final String mSceneName;
    private final ArrayList<ISceneListener> mListenerLists = new ArrayList<>();
    private final AtomicBoolean mActive = new AtomicBoolean();
    protected Handler mScheduler = QoSCoreThread.getInstance().getHandler();

    protected abstract void active();

    protected abstract void dump(FileDescriptor fileDescriptor, PrintWriter printWriter, String[] strArr);

    protected abstract void inactive();

    public BaseScene(int sceneId, String sceneName, Context context) {
        this.TAG = "PerfQoS[" + sceneName + "]";
        this.mSceneId = sceneId;
        this.mSceneName = sceneName;
        this.mContext = context;
    }

    public boolean isActive() {
        return this.mActive.get();
    }

    public void registerScene(ISceneListener listener) {
        if (listener != null) {
            synchronized (this.mListenerLists) {
                if (!this.mListenerLists.contains(listener)) {
                    this.mListenerLists.add(listener);
                }
                if (!this.mActive.get()) {
                    active();
                    this.mActive.set(true);
                }
            }
        }
    }

    public void unRegisterScene(ISceneListener listener) {
        if (listener != null) {
            synchronized (this.mListenerLists) {
                if (!this.mListenerLists.isEmpty()) {
                    this.mListenerLists.remove(listener);
                }
                if (this.mListenerLists.isEmpty() && this.mActive.get()) {
                    inactive();
                    this.mActive.set(false);
                }
            }
        }
    }

    public void post(Runnable runnable) {
        if (runnable == null) {
            return;
        }
        this.mScheduler.post(runnable);
    }

    protected void setScheduler(Handler scheduler) {
        if (scheduler != null) {
            this.mScheduler = scheduler;
        }
    }

    protected void onSceneChangeNotify(int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        VSlog.i(this.TAG, String.format(Locale.US, "onSceneChangeNotify:[callingUid:%d, callingPid:%d, begin:%b, uid:%d, pid:%d, tid:%d, pkgName:%s, processName:%s, className:%s, type:%d, reason:%s, timeout:%d]", Integer.valueOf(callingUid), Integer.valueOf(callingPid), Boolean.valueOf(begin), Integer.valueOf(uid), Integer.valueOf(pid), Integer.valueOf(tid), pkgName, processName, className, Integer.valueOf(type), reason, Long.valueOf(timeout)));
        synchronized (this.mListenerLists) {
            if (!this.mListenerLists.isEmpty()) {
                Iterator<ISceneListener> it = this.mListenerLists.iterator();
                while (it.hasNext()) {
                    ISceneListener listener = it.next();
                    try {
                        listener.onSceneStateChange(this.mSceneId, callingUid, callingPid, begin, uid, pid, tid, pkgName, processName, className, type, reason, timeout);
                    } catch (Exception e) {
                    }
                }
            }
        }
    }

    protected void onSceneChangeNotify(Bundle data) {
        if (data != null && !data.keySet().isEmpty()) {
            VSlog.i(this.TAG, String.format(Locale.US, "onSceneChangeNotify:%s", data));
            synchronized (this.mListenerLists) {
                if (!this.mListenerLists.isEmpty()) {
                    Iterator<ISceneListener> it = this.mListenerLists.iterator();
                    while (it.hasNext()) {
                        ISceneListener listener = it.next();
                        try {
                            listener.onSceneStateChange(this.mSceneId, data);
                        } catch (Exception e) {
                        }
                    }
                }
            }
        }
    }
}
