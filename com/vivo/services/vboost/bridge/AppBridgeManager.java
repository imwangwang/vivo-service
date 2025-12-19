package com.vivo.services.vboost.bridge;

import android.os.Bundle;
import android.os.Handler;
import android.os.Trace;
import android.text.TextUtils;
import android.util.SparseArray;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor;
import com.vivo.services.vboost.VBoostConstants;
import com.vivo.services.vboost.VBoostManager;
import com.vivo.services.vboost.VBoostThread;
import com.vivo.services.vboost.config.VBoostConfigManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AppBridgeManager implements VBoostManager.IProcessDied {
    private static final int BRIDGE_TYPE_BEGIN = 1;
    private static final int BRIDGE_TYPE_END = 2;
    private static final String TAG = "VBoost[AppBridgeManager]";
    private final Handler mHandler = VBoostThread.getVBoostHandler();
    public static final List<Integer> sBridgeList = new ArrayList<Integer>() { // from class: com.vivo.services.vboost.bridge.AppBridgeManager.1
        {
            add(0, 3000);
            add(1, Integer.valueOf(VtsVcdMonitor.VTS_NL_K322_10028_EVENT));
            add(2, Integer.valueOf(VtsVcdMonitor.VTS_NL_AGGREGATE_EVENT));
            add(3, Integer.valueOf(VtsVcdMonitor.VTS_NL_RESET_INFO_EVENT));
            add(4, Integer.valueOf(VtsVcdMonitor.VTS_NL_DISCREEN_INTERFERENCE_ABN_EVENT));
            add(5, Integer.valueOf(VtsVcdMonitor.VTS_NL_DIFF_JITTER_ABN_EVENT));
        }
    };
    public static final int BRIDGE_ID_TEST = ((Integer) sBridgeList.getFirst()).intValue();
    public static final int BRIDGE_ID_APP_SLIDE = sBridgeList.get(1).intValue();
    public static final int BRIDGE_ID_STATE_SET_THREAD_RT = sBridgeList.get(2).intValue();
    public static final int BRIDGE_ID_APP_LAUNCH = sBridgeList.get(3).intValue();
    public static final int BRIDGE_ID_APP_BOOST_THREAD = sBridgeList.get(4).intValue();
    public static final int BRIDGE_ID_CONSECUTIVE_FRAME = sBridgeList.get(5).intValue();
    private static final SparseArray<SparseArray<Bundle>> sWillList = new SparseArray<>();

    public AppBridgeManager() {
        VBoostManager.getInstance().registerProcessDiedListeners(this);
    }

    public Bundle onBridge(int callingUid, final int callingPid, final int bridgeId, int beginType, final Bundle bundle) {
        if ((beginType != 1 && beginType != 2) || !checkHasPerMissionIfNeed(callingPid, bridgeId, bundle)) {
            VSlog.w(TAG, "don't have permission call onBridge. callingPid:" + callingPid + " bridgeId:" + bridgeId + " beginType:" + beginType);
            return null;
        }
        final boolean begin = 1 == beginType;
        final Bundle will = bundle.getBundle("will");
        bundle.remove("will");
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.vboost.bridge.AppBridgeManager$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onBridge$0(begin, callingPid, bridgeId, bundle, will);
            }
        });
        if (bridgeId == BRIDGE_ID_TEST) {
            return onBridgeTest(callingUid, callingPid, bridgeId, begin, bundle);
        }
        return QoSInjectorImpl.getInstance().onBridge(callingUid, callingPid, bridgeId, begin, bundle);
    }

    private boolean checkHasPerMissionIfNeed(int callingPid, int bridgeId, Bundle bundle) {
        ProcessInfo pi = VBoostManager.getInstance().getProcessInfoByPid(callingPid);
        if (pi == null || TextUtils.isEmpty(pi.mPkgName)) {
            VSlog.w(TAG, "ProcessInfo is null, callingPid:" + callingPid);
            return false;
        }
        if (bridgeId == BRIDGE_ID_APP_BOOST_THREAD) {
            return (bundle != null && bundle.getInt("type", -1) == 1) || VBoostConfigManager.getPermission(pi.mPkgName, bridgeId) != 1;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: checkWill, reason: merged with bridge method [inline-methods] */
    public void lambda$onBridge$0(boolean start, int pid, int bridgeId, Bundle bundle, Bundle will) {
        int key;
        if (bridgeId == BRIDGE_ID_APP_SLIDE) {
            if (will != null) {
                will.putInt(VBoostConstants.BUNDLE_KEY_BRIDGE_ID, bridgeId);
            }
            String packageName = bundle.getString(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, "");
            String viewRootTitle = bundle.getString(VBoostEventConstants.BUNDLE_KEY_VIEW_ROOT_TITLE, "");
            key = (packageName + "-" + viewRootTitle).hashCode();
        } else {
            int key2 = BRIDGE_ID_APP_BOOST_THREAD;
            if (bridgeId == key2) {
                if (will != null) {
                    will.putInt(VBoostConstants.BUNDLE_KEY_BRIDGE_ID, bridgeId);
                }
                key = (bundle.getInt("tid", -1) + "-" + bundle.getInt(VBoostEventConstants.BUNDLE_KEY_BOOST_SVP, -1) + "-" + bundle.getInt(VBoostEventConstants.BUNDLE_KEY_BOOST_RT, -1)).hashCode();
            } else {
                key = bridgeId;
            }
        }
        if (start) {
            if (will != null) {
                synchronized (sWillList) {
                    SparseArray<Bundle> willList = sWillList.get(pid, new SparseArray<>());
                    willList.put(key, will);
                    sWillList.put(pid, willList);
                }
                return;
            }
            return;
        }
        synchronized (sWillList) {
            SparseArray<Bundle> willList2 = sWillList.get(pid);
            if (willList2 != null) {
                willList2.remove(key);
                if (willList2.size() == 0) {
                    sWillList.remove(pid);
                }
            }
        }
    }

    public void dump(int bridgeId, FileDescriptor fd, PrintWriter pw, String[] args) {
        if (pw != null) {
            pw.println("----------------------------- WillList -----------------------------");
            synchronized (sWillList) {
                int size = sWillList.size();
                for (int i = 0; i < size; i++) {
                    int pid = sWillList.keyAt(i);
                    SparseArray<Bundle> willList = sWillList.get(pid);
                    if (willList != null) {
                        int willSize = willList.size();
                        for (int j = 0; j < willSize; j++) {
                            int key = willList.keyAt(j);
                            Bundle will = willList.get(key);
                            if (will != null) {
                                int bridgeId2 = will.getInt(VBoostConstants.BUNDLE_KEY_BRIDGE_ID, key);
                                pw.println("pid:" + pid + " bridgeId:" + bridgeId2 + " will:" + will);
                            }
                        }
                    }
                }
            }
        }
    }

    private Bundle onBridgeTest(int callingUid, int callingPid, int bridgeId, boolean begin, Bundle params) {
        String info = "onBridgeTest callingUid:" + callingUid + ", callingPid:" + callingPid + ", bridgeId:" + bridgeId + ", begin:" + begin + ", params:" + (params != null ? params : "");
        try {
            Trace.traceBegin(64L, info);
            VSlog.d(TAG, info);
        } catch (Exception e) {
        } catch (Throwable th) {
            Trace.traceEnd(64L);
            throw th;
        }
        Trace.traceEnd(64L);
        return params;
    }

    @Override // com.vivo.services.vboost.VBoostManager.IProcessDied
    public void onProcessDied(final int uid, final int pid, String packageName, String processName) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.vboost.bridge.AppBridgeManager$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onProcessDied$1(pid, uid);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onProcessDied$1(int findPid, int finalUid) {
        SparseArray<Bundle> willList;
        synchronized (sWillList) {
            willList = sWillList.get(findPid);
        }
        if (willList != null) {
            sWillList.remove(findPid);
            try {
                int size = willList.size();
                for (int i = 0; i < size; i++) {
                    int key = willList.keyAt(i);
                    Bundle will = willList.get(key);
                    if (will != null) {
                        int bridgeId = will.getInt(VBoostConstants.BUNDLE_KEY_BRIDGE_ID, key);
                        will.remove(VBoostConstants.BUNDLE_KEY_BRIDGE_ID);
                        if (bridgeId == BRIDGE_ID_TEST) {
                            onBridgeTest(finalUid, findPid, BRIDGE_ID_TEST, false, will);
                        } else {
                            QoSInjectorImpl.getInstance().onBridge(finalUid, findPid, bridgeId, false, will);
                        }
                    }
                }
            } catch (Exception e) {
            }
        }
    }
}
