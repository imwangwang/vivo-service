package com.vivo.services.pem;

import android.content.Context;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import com.android.internal.util.DumpUtils;
import com.android.server.IVivoStats;
import com.android.server.LocalServices;
import com.android.server.VivoSystemServiceFactory;
import com.android.server.display.common.config.LcmContext;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.pm.DexOptHelper;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.security.server.VivoPermissionUtils;
import dalvik.system.VMRuntime;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.function.BiConsumer;
import vivo.app.pem.IVivoEventCallback;
import vivo.app.pem.IVivoEventService;
import vivo.app.pem.VivoEventManagerInternal;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoEventService extends IVivoEventService.Stub {
    private static final String TAG = "VivoEventService";
    private static Handler sHandler;
    private static VivoEventService sInstance;
    private int mClickCount;
    private final Context mContext;
    private int mLastEvent;
    private Handler mNetWorkHandler;
    private int mSlideCount;
    private IVivoStats mVivoStats;
    private static boolean DBG = false;
    private static boolean sPieReady = false;
    private static final ConcurrentLinkedDeque<AppStartCompileInfo> mAppStartCompileInfoListToReport = new ConcurrentLinkedDeque<>();
    private static long lastNetdCountTime = 0;
    private static long nowNetdCountTime = 0;
    private static Map<Integer, Integer> netCountMap = new HashMap();
    private final Object mListLock = new Object();
    private final ArrayMap<IBinder, DeathListener> mDeathListenerMap = new ArrayMap<>();
    private final ArrayMap<String, ArrayList<IVivoEventCallback>> mListenedEvents = new ArrayMap<>();
    private final ArraySet<Integer> mNetDownLoadUidSet = new ArraySet<>();

    private VivoEventService(Context context) {
        VSlog.i(TAG, "Vivo Event Service");
        this.mContext = context;
        HandlerThread thread = new HandlerThread(TAG);
        thread.start();
        sHandler = new EventServiceHandler(thread.getLooper());
        LocalServices.addService(VivoEventManagerInternal.class, new LocalService());
        sHandler.postDelayed(new Runnable() { // from class: com.vivo.services.pem.VivoEventService$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$0();
            }
        }, 90000L);
        VivoSystemServiceFactory vivoSystemServiceFactory = VivoSystemServiceFactory.getSystemServiceFactoryImpl();
        if (vivoSystemServiceFactory != null) {
            this.mVivoStats = vivoSystemServiceFactory.createVivoStats();
        } else {
            VSlog.d(TAG, "vivoSystemServiceFactory is null");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        lambda$registerNetState$2(0);
    }

    public static synchronized VivoEventService getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new VivoEventService(context);
        }
        return sInstance;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: registerNetState, reason: merged with bridge method [inline-methods] */
    public void lambda$registerNetState$2(int retryCount) {
        if (VivoNetEvolve.isVneInitCompeleted() && VivoNetEvolve.isVneSupportNetTrafficMonitor() && VivoNetEvolve.getInstance().getRunningLooper() != null) {
            if (this.mNetWorkHandler == null) {
                this.mNetWorkHandler = new Handler(VivoNetEvolve.getInstance().getRunningLooper());
            }
            this.mNetWorkHandler.post(new Runnable() { // from class: com.vivo.services.pem.VivoEventService$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerNetState$1();
                }
            });
        } else {
            final int retryCount2 = retryCount + 1;
            if (retryCount2 < 5) {
                sHandler.postDelayed(new Runnable() { // from class: com.vivo.services.pem.VivoEventService$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$registerNetState$2(retryCount2);
                    }
                }, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
            }
        }
    }

    /* renamed from: com.vivo.services.pem.VivoEventService$1, reason: invalid class name */
    class AnonymousClass1 extends VivoNetEvolveConstants.NetTrafficListener {
        AnonymousClass1() {
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetTrafficListener
        public void onAllUidGlobalNetspeedUpdated(Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> newAllUidNetspeed) {
            if (newAllUidNetspeed.size() > 0) {
                newAllUidNetspeed.forEach(new BiConsumer() { // from class: com.vivo.services.pem.VivoEventService$1$$ExternalSyntheticLambda0
                    @Override // java.util.function.BiConsumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$onAllUidGlobalNetspeedUpdated$0((Integer) obj, (LinkedList) obj2);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onAllUidGlobalNetspeedUpdated$0(Integer uid, LinkedList linkedLists) {
            int netListSize = linkedLists.size();
            if (netListSize >= 3) {
                StringBuilder sb = new StringBuilder();
                int isNetLimitedCount = 0;
                List<VivoNetEvolveConstants.VneNetspeedRecord> vneNetSpeedRecords = linkedLists.subList(netListSize - 3, netListSize);
                for (VivoNetEvolveConstants.VneNetspeedRecord record : vneNetSpeedRecords) {
                    StringBuilder sb2 = sb;
                    String netSpeed = String.format(Locale.US, "%.2f", Double.valueOf(record.netspeed));
                    int netListSize2 = netListSize;
                    List<VivoNetEvolveConstants.VneNetspeedRecord> vneNetSpeedRecords2 = vneNetSpeedRecords;
                    if (record.isNetLimted) {
                        isNetLimitedCount++;
                        if (isNetLimitedCount != 3) {
                            vneNetSpeedRecords = vneNetSpeedRecords2;
                            sb = sb2;
                            netListSize = netListSize2;
                        } else {
                            sb2.append("uid=").append(uid).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("isDownload=").append(true).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("netSpeed=").append(netSpeed);
                            if (VivoEventService.DBG) {
                                VSlog.i(VivoEventService.TAG, "NetLimited download uid:" + uid + " , netSpeed: " + netSpeed);
                            }
                            VivoEventService.this.mNetDownLoadUidSet.add(uid);
                            VivoEventService.this.noteEvent("POWER_ID_DOWNLOAD_STATE", sb2.toString());
                            return;
                        }
                    } else {
                        sb = sb2;
                        if (record.netspeed != 0.0d && record.netspeed > 100.0d) {
                            sb.append("uid=").append(uid).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("isDownload=").append(true).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("netSpeed=").append(netSpeed);
                            if (VivoEventService.DBG) {
                                VSlog.i(VivoEventService.TAG, "download uid:" + uid + " , netSpeed: " + netSpeed);
                            }
                            VivoEventService.this.mNetDownLoadUidSet.add(uid);
                            VivoEventService.this.noteEvent("POWER_ID_DOWNLOAD_STATE", sb.toString());
                            return;
                        }
                        netListSize = netListSize2;
                        vneNetSpeedRecords = vneNetSpeedRecords2;
                    }
                }
                if (VivoEventService.this.mNetDownLoadUidSet.contains(uid)) {
                    if (VivoEventService.DBG) {
                        VSlog.i(VivoEventService.TAG, "not in download uid:" + uid);
                    }
                    sb.append("uid=").append(uid).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("isDownload=").append(false);
                    VivoEventService.this.mNetDownLoadUidSet.remove(uid);
                    VivoEventService.this.noteEvent("POWER_ID_DOWNLOAD_STATE", sb.toString());
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: realRegisterNetState, reason: merged with bridge method [inline-methods] */
    public void lambda$registerNetState$1() {
        VSlog.i(TAG, "realRegisterNetState");
        VivoNetEvolve.getInstance().registerNetTrafficListener(new AnonymousClass1());
    }

    private static class EventServiceHandler extends Handler {
        public EventServiceHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    class DeathListener implements IBinder.DeathRecipient {
        private final IVivoEventCallback callback;
        private final int callingPid;
        private final String[] events;
        private boolean mLinkedToDeath = false;
        private final String tag;

        DeathListener(String tag, String[] events, IVivoEventCallback callback, int callingPid) {
            this.tag = tag;
            this.events = events;
            this.callback = callback;
            this.callingPid = callingPid;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            VivoEventService.this.unregister(this.callback, "binder died");
        }

        public String toString() {
            return "tag:" + this.tag + " callingPid:" + this.callingPid + " events:" + Arrays.toString(this.events);
        }
    }

    public void registerEventsListener(String tag, String[] events, IVivoEventCallback callback) throws IllegalArgumentException {
        if (TextUtils.isEmpty(tag)) {
            throw new IllegalArgumentException("tag is null");
        }
        if (callback == null) {
            throw new IllegalArgumentException("callback is null");
        }
        if (events == null || events.length == 0) {
            throw new IllegalArgumentException("events is null");
        }
        if (UserHandle.getAppId(Binder.getCallingUid()) >= 10000) {
            throw new IllegalArgumentException("calling uid not allow");
        }
        final DeathListener dl = new DeathListener(tag, events, callback, Binder.getCallingPid());
        sHandler.post(new Runnable() { // from class: com.vivo.services.pem.VivoEventService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$registerEventsListener$3(dl);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: register, reason: merged with bridge method [inline-methods] */
    public void lambda$registerEventsListener$3(DeathListener dl) {
        synchronized (this.mListLock) {
            IBinder binder = dl.callback.asBinder();
            try {
                unregister(dl.callback, "before register");
                binder.linkToDeath(dl, 0);
                dl.mLinkedToDeath = true;
                updateListenedEvents(dl.events, dl.callback, false);
                this.mDeathListenerMap.put(binder, dl);
            } catch (RemoteException e) {
                if (DBG) {
                    VSlog.e(TAG, "registerEvent exception tag:" + dl.tag + ", " + e);
                }
            }
            if (DBG) {
                VSlog.i(TAG, "registerEvent tag:" + dl.tag + ", callingPid:" + dl.callingPid);
            }
        }
    }

    public void unregisterEventsListener(final IVivoEventCallback callback) {
        if (callback == null) {
            throw new IllegalArgumentException("callback is null");
        }
        sHandler.post(new Runnable() { // from class: com.vivo.services.pem.VivoEventService$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$unregisterEventsListener$4(callback);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$unregisterEventsListener$4(IVivoEventCallback callback) {
        unregister(callback, "call unregister");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unregister(IVivoEventCallback callback, String reason) {
        synchronized (this.mListLock) {
            DeathListener dl = this.mDeathListenerMap.remove(callback.asBinder());
            if (dl != null && dl.mLinkedToDeath) {
                updateListenedEvents(dl.events, dl.callback, true);
                dl.mLinkedToDeath = false;
                dl.callback.asBinder().unlinkToDeath(dl, 0);
                if (DBG) {
                    VSlog.i(TAG, "unregisterEvent reason:" + reason + ", tag:" + dl.tag + ", callingPid:" + dl.callingPid);
                }
            }
        }
    }

    private void updateListenedEvents(String[] events, IVivoEventCallback callback, boolean remove) {
        int i = 0;
        if (remove) {
            int length = events.length;
            while (i < length) {
                ArrayList<IVivoEventCallback> eventListener = this.mListenedEvents.get(events[i]);
                if (eventListener != null) {
                    eventListener.remove(callback);
                }
                i++;
            }
            return;
        }
        int length2 = events.length;
        while (i < length2) {
            String event = events[i];
            if (!TextUtils.isEmpty(event)) {
                ArrayList<IVivoEventCallback> eventListener2 = this.mListenedEvents.get(event);
                if (eventListener2 == null) {
                    eventListener2 = new ArrayList<>();
                    this.mListenedEvents.put(event, eventListener2);
                }
                eventListener2.add(callback);
            }
            i++;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: dispatchEvent, reason: merged with bridge method [inline-methods] */
    public void lambda$noteEvent$5(String event, String content) {
        synchronized (this.mListLock) {
            ArrayList<IVivoEventCallback> callBacks = this.mListenedEvents.get(event);
            if (callBacks == null) {
                return;
            }
            Iterator<IVivoEventCallback> it = callBacks.iterator();
            while (it.hasNext()) {
                IVivoEventCallback listener = it.next();
                try {
                    listener.onEvent(event, event + VivoWmsFoldUiUtil.COLON_SEPARATOR + content);
                } catch (RemoteException e) {
                    if (DBG) {
                        VSlog.e(TAG, "dispatchEvent exception event:" + event + ", " + e);
                    }
                }
            }
        }
    }

    public void getAllStats() {
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:20:0x0040  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public java.lang.String getStats(java.lang.String r5) {
        /*
            r4 = this;
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            int r1 = r5.hashCode()
            r2 = 0
            switch(r1) {
                case -1503274663: goto L36;
                case -989717802: goto L2c;
                case 753297839: goto L22;
                case 1366395878: goto L18;
                case 1972157595: goto Le;
                default: goto Ld;
            }
        Ld:
            goto L40
        Le:
            java.lang.String r1 = "POWER_ID_NETD_TIME"
            boolean r1 = r5.equals(r1)
            if (r1 == 0) goto Ld
            r1 = 3
            goto L41
        L18:
            java.lang.String r1 = "POWER_ID_PIE_READY"
            boolean r1 = r5.equals(r1)
            if (r1 == 0) goto Ld
            r1 = r2
            goto L41
        L22:
            java.lang.String r1 = "POWER_ID_ACTIVITY_SERVICE"
            boolean r1 = r5.equals(r1)
            if (r1 == 0) goto Ld
            r1 = 2
            goto L41
        L2c:
            java.lang.String r1 = "POWER_ID_TOUCH_SCREEN"
            boolean r1 = r5.equals(r1)
            if (r1 == 0) goto Ld
            r1 = 4
            goto L41
        L36:
            java.lang.String r1 = "POWER_ID_ACTIVITY"
            boolean r1 = r5.equals(r1)
            if (r1 == 0) goto Ld
            r1 = 1
            goto L41
        L40:
            r1 = -1
        L41:
            switch(r1) {
                case 0: goto L75;
                case 1: goto L6f;
                case 2: goto L69;
                case 3: goto L61;
                case 4: goto L45;
                default: goto L44;
            }
        L44:
            goto L82
        L45:
            java.lang.String r1 = "clickCount="
            java.lang.StringBuilder r1 = r0.append(r1)
            int r3 = r4.mClickCount
            java.lang.StringBuilder r1 = r1.append(r3)
            java.lang.String r3 = ",slideCount="
            java.lang.StringBuilder r1 = r1.append(r3)
            int r3 = r4.mSlideCount
            r1.append(r3)
            r4.mClickCount = r2
            r4.mSlideCount = r2
            goto L82
        L61:
            java.lang.String r1 = r4.getNetdCount()
            r0.append(r1)
            goto L82
        L69:
            java.lang.String r1 = "active_service=null"
            r0.append(r1)
            goto L82
        L6f:
            java.lang.String r1 = "activity=null"
            r0.append(r1)
            goto L82
        L75:
            java.lang.String r1 = "isReady="
            java.lang.StringBuilder r1 = r0.append(r1)
            boolean r2 = com.vivo.services.pem.VivoEventService.sPieReady
            r1.append(r2)
        L82:
            java.lang.String r1 = r0.toString()
            return r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.pem.VivoEventService.getStats(java.lang.String):java.lang.String");
    }

    public void noteEvent(final String event, final String content) {
        if (DBG) {
            VSlog.i(TAG, "event: " + event);
        }
        sHandler.post(new Runnable() { // from class: com.vivo.services.pem.VivoEventService$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$noteEvent$5(event, content);
            }
        });
    }

    public void updateConfig(final String module, final Bundle bundle) {
        if (DBG) {
            VSlog.i(TAG, "module: " + module);
        }
        sHandler.post(new Runnable() { // from class: com.vivo.services.pem.VivoEventService$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$updateConfig$6(module, bundle);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: updateEventConfig, reason: merged with bridge method [inline-methods] */
    public void lambda$updateConfig$6(String module, Bundle bundle) {
        if (LcmContext.LCM_JSON_DEBUG_OBJ.equals(module)) {
            DBG = bundle.getBoolean(LcmContext.LCM_JSON_DEBUG_OBJ, false);
            VSlog.i(TAG, "update dbg: " + DBG);
        } else if ("pie".equals(module)) {
            boolean pieReady = bundle.getBoolean("pie_ready", false);
            VSlog.i(TAG, "update pie: pie_ready " + pieReady);
            if (pieReady) {
                reportSavedAppStartCompileInfo();
            }
            sPieReady = pieReady;
        }
    }

    public void noteInputEvent(int event) {
        if (DBG) {
            VSlog.i(TAG, "event: " + event);
        }
        if (event == 1 || event == 3) {
            if (this.mLastEvent == 0) {
                this.mClickCount++;
            }
        } else if (event == 2 && this.mLastEvent != event) {
            this.mSlideCount++;
        }
        this.mLastEvent = event;
    }

    static final class LocalService extends VivoEventManagerInternal {
        LocalService() {
        }

        public void noteEvent(String event, String content) {
            if (VivoEventService.DBG) {
                VSlog.i(VivoEventService.TAG, "event: " + event + ", local");
            }
            VivoEventService.sInstance.noteEvent(event, content);
        }

        public void noteInputEvent(int event) {
            if (VivoEventService.DBG) {
                VSlog.i(VivoEventService.TAG, "event: " + event + ", local");
            }
            VivoEventService.sInstance.noteInputEvent(event);
        }
    }

    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (DumpUtils.checkDumpPermission(this.mContext, TAG, pw)) {
            if (SystemProperties.getBoolean("persist.vivo.pem.debuggable", false)) {
                if (args != null && args.length == 2 && LcmContext.LCM_JSON_DEBUG_OBJ.equals(args[0])) {
                    DBG = "true".equals(args[1]) || "1".equals(args[1]);
                }
                synchronized (this.mListLock) {
                    pw.append("DeathListenerMap:").append((CharSequence) String.valueOf(this.mDeathListenerMap.size())).append("\n");
                    for (int i = 0; i < this.mDeathListenerMap.size(); i++) {
                        pw.append("\t").append((CharSequence) String.valueOf(i)).append("# ").append((CharSequence) this.mDeathListenerMap.valueAt(i).toString()).append("\n");
                    }
                }
            }
        }
    }

    public void notifyProcessStart(final int pid, final int uid, final String processName, final String packageName, final String baseCodePath, final String abi) {
        sHandler.post(new Runnable() { // from class: com.vivo.services.pem.VivoEventService$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyProcessStart$7(pid, uid, processName, packageName, baseCodePath, abi);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: onProcessStart, reason: merged with bridge method [inline-methods] */
    public void lambda$notifyProcessStart$7(int pid, int uid, String processName, String packageName, String baseCodePath, String abi) {
        String compilationReason;
        String compilationFilter;
        String compilationFilter2;
        if (pid <= 0 || uid < 1000 || TextUtils.isEmpty(processName) || TextUtils.isEmpty(packageName) || TextUtils.isEmpty(baseCodePath) || TextUtils.isEmpty(abi)) {
            return;
        }
        VSlog.i(TAG, String.format("onProcessStart: [%s, %s, %s, %s, %s, %s]", processName, Integer.valueOf(pid), Integer.valueOf(uid), packageName, baseCodePath, abi));
        if (packageName.equals(VivoPermissionUtils.OS_PKG)) {
            return;
        }
        try {
            compilationFilter2 = VMRuntime.getInstructionSet(abi);
            DexOptHelper.DexoptStatus dexoptStatus = DexOptHelper.getPrimaryDexDexoptStatusForAbi(packageName, abi);
            if (dexoptStatus == null) {
                compilationReason = "error";
                compilationFilter = "error";
            } else {
                compilationFilter = dexoptStatus.getStatus();
                compilationReason = dexoptStatus.getReason();
            }
        } catch (Exception e) {
            VSlog.wtf(TAG, "Requested optimization status for " + baseCodePath + " due to an invalid abi " + abi, e);
            compilationReason = "error";
            compilationFilter = "error";
            compilationFilter2 = "error";
        }
        if (!sPieReady) {
            mAppStartCompileInfoListToReport.addLast(new AppStartCompileInfo(packageName, compilationFilter2, compilationFilter, compilationReason));
            return;
        }
        String eventValue = "pkg=" + packageName + ",isa=" + compilationFilter2 + ",flt=" + compilationFilter + ",rsn=" + compilationReason;
        VSlog.d(TAG, "pie noteEvent value: " + eventValue);
        noteEvent("POWER_ID_APP_COMPILE_STAT", eventValue);
    }

    private void reportSavedAppStartCompileInfo() {
        if (mAppStartCompileInfoListToReport.isEmpty()) {
            return;
        }
        StringBuilder eventValue = new StringBuilder();
        int i = 0;
        Iterator<AppStartCompileInfo> it = mAppStartCompileInfoListToReport.iterator();
        while (it.hasNext()) {
            AppStartCompileInfo info = it.next();
            int i2 = i + 1;
            if (i > 0) {
                eventValue.append(";");
            }
            eventValue.append("pkg=").append(info.pkg).append(",isa=").append(info.isa).append(",flt=").append(info.flt).append(",rsn=").append(info.rsn);
            i = i2;
        }
        VSlog.d(TAG, "pie noteEvent value: " + ((Object) eventValue));
        noteEvent("POWER_ID_APP_COMPILE_STAT_READY", eventValue.toString());
        mAppStartCompileInfoListToReport.clear();
    }

    private static class AppStartCompileInfo {
        String flt;
        String isa;
        String pkg;
        String rsn;

        public AppStartCompileInfo(String pkg, String isa, String flt, String rsn) {
            this.pkg = pkg;
            this.isa = isa;
            this.flt = flt;
            this.rsn = rsn;
        }
    }

    public String getNetdCount() {
        if (this.mVivoStats != null) {
            String json = this.mVivoStats.getNetdCountForPie();
            VSlog.d(TAG, "pie netd count value: " + json);
            return json;
        }
        VSlog.d(TAG, "pie netd count  .  getNetdCount is null");
        return "0";
    }
}
