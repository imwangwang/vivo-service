package com.android.server.servicewatcher;

import android.os.Handler;
import com.android.server.location.VivoLocThread;
import com.android.server.location.VivoLocationDebugPanel;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import java.util.HashMap;
import java.util.Map;

/* loaded from: classes.dex */
public class VivoServiceWatcherImpl implements IVivoServiceWatcher {
    public static final String TAG = "VivoServiceWatcher";
    private static VivoServiceWatcherImpl sInstance;
    private Handler mHandler = new Handler(VivoLocThread.getInstance().getLocationServiceLooper());
    private final Object mLock = new Object();
    public Map<String, String> mBoundComponent = new HashMap();

    public static synchronized VivoServiceWatcherImpl getInstance() {
        if (sInstance == null) {
            sInstance = new VivoServiceWatcherImpl();
        }
        return sInstance;
    }

    private VivoServiceWatcherImpl() {
        VivoLocationDebugPanel.getInstance().addDebugStringCallback("VivoServiceWatcher", new VivoLocationDebugPanel.DebugStringCallback() { // from class: com.android.server.servicewatcher.VivoServiceWatcherImpl$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocationDebugPanel.DebugStringCallback
            public final String getDebugString() {
                return this.f$0.getDebugString();
            }
        });
    }

    public int updateCurrentUserIdForFixMode(int moldCurrentUserId, int mUserId) {
        if (moldCurrentUserId == 888) {
            VLog.d("VivoServiceWatcher", "In Fix Mode");
            return 888;
        }
        return mUserId;
    }

    public Handler getVivoHandler() {
        return this.mHandler;
    }

    public void addBoundComponent(String service, String boundComponent) {
        synchronized (this.mLock) {
            this.mBoundComponent.remove(service);
            this.mBoundComponent.put(service, boundComponent);
        }
    }

    public void removeBoundComponent(String service) {
        synchronized (this.mLock) {
            this.mBoundComponent.remove(service);
        }
    }

    public String getDebugString() {
        StringBuffer sbuf = new StringBuffer();
        sbuf.append("目前使用网络位置服务:").append("\n");
        for (String key : this.mBoundComponent.keySet()) {
            sbuf.append(key).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(this.mBoundComponent.get(key)).append("\n");
        }
        return sbuf.toString();
    }
}
