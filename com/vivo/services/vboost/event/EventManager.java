package com.vivo.services.vboost.event;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Trace;
import android.util.ArrayMap;
import android.util.SparseArray;
import android.util.SparseIntArray;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.services.mediametrics.audio.buscc.VivoBusCcAnchor;
import com.vivo.services.mediametrics.audio.hardware.VivoHardwareAnchor;
import com.vivo.services.mediametrics.audio.subsystemcc.VivoSubsystemCcAnchor;
import com.vivo.services.mediametrics.audio.subsystemcrash.VivoSubsystemCrashAnchor;
import com.vivo.services.mediametrics.audio.subsystempcm.VivoSubsystemPcmAnchor;
import com.vivo.services.mediametrics.audio.threadexp.VivoRecordThreadExpAnchor;
import com.vivo.services.mediametrics.audio.underrun.VivoUnderrunAnchor;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.vboost.VBoostManager;
import com.vivo.services.vboost.VBoostThread;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class EventManager implements VBoostManager.IProcessDied {
    private static final int API_ID_REPORT_EVENT = 2;
    private static final String TAG = "VBoost[EventManager]";
    private Context mContext;
    private final Handler mHandler = VBoostThread.getVBoostHandler();
    public static final List<Integer> sEventList = new ArrayList<Integer>() { // from class: com.vivo.services.vboost.event.EventManager.1
        {
            add(0, 2000);
            add(1, 2001);
            add(2, Integer.valueOf(VivoSubsystemCrashAnchor.VIVO_AUDIO_MM_EVENTTYPE));
            add(3, Integer.valueOf(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE));
            add(4, Integer.valueOf(VivoSubsystemCcAnchor.VIVO_AUDIO_MM_EVENTTYPE));
            add(5, Integer.valueOf(VivoSubsystemPcmAnchor.VIVO_AUDIO_MM_EVENTTYPE));
            add(6, Integer.valueOf(VivoBusCcAnchor.VIVO_AUDIO_MM_EVENTTYPE));
            add(7, Integer.valueOf(VivoHardwareAnchor.VIVO_AUDIO_MM_EVENTTYPE));
            add(8, Integer.valueOf(VivoUnderrunAnchor.VIVO_AUDIO_MM_EVENTTYPE));
            add(9, Integer.valueOf(VivoRecordThreadExpAnchor.VIVO_AUDIO_MM_EVENTTYPE));
            add(10, 2010);
            add(11, 2011);
            add(12, 2012);
            add(13, 2013);
            add(14, 2014);
            add(15, 2015);
            add(16, 2016);
            add(17, 2017);
            add(18, 2018);
            add(19, 2019);
            add(20, 2020);
            add(21, 2021);
        }
    };
    public static final int EVENT_ID_DEMO_TEST = sEventList.get(0).intValue();
    public static final int EVENT_ID_CAMERA_SCENE = sEventList.get(1).intValue();
    public static final int EVENT_ID_HI_BOARD_TOP = sEventList.get(2).intValue();
    public static final int EVENT_ID_NOTIFY_DOWN_ICON = sEventList.get(3).intValue();
    public static final int EVENT_ID_LIVE_WALLPAPER = sEventList.get(4).intValue();
    public static final int EVENT_ID_NOTIFY_START_ANIMATION_TO_EXIT_APP = sEventList.get(5).intValue();
    public static final int EVENT_ID_CAR_NET = sEventList.get(6).intValue();
    public static final int EVENT_ID_LAUNCHER_FLY_IN = sEventList.get(7).intValue();
    public static final int EVENT_ID_SUPER_CARD_ANIMATION = sEventList.get(8).intValue();
    public static final int EVENT_ID_SET_QOS_FOR_CAMERA = sEventList.get(9).intValue();
    public static final int EVENT_ID_SET_FREEZE_FOR_CAMERA = sEventList.get(10).intValue();
    public static final int EVENT_ID_LAUNCHER_ICON_ANIMATION = sEventList.get(11).intValue();
    public static final int EVENT_ID_SLIDE_UP_SCENE = sEventList.get(12).intValue();
    public static final int EVENT_ID_START_APP_FROM_RECENT_TASKS = sEventList.get(13).intValue();
    public static final int EVENT_ID_LAUNCHER_SWIPE_TO_HIBOARD = sEventList.get(14).intValue();
    public static final int EVENT_ID_LAUNCHER_SWIPE_DOWN_TO_GLOBAL_SEARCH = sEventList.get(15).intValue();
    public static final int EVENT_ID_UPSLIDE_START_APP = sEventList.get(16).intValue();
    public static final int EVENT_ID_SMART_MULTI_WINDOW = sEventList.get(17).intValue();
    public static final int EVENT_ID_AR = sEventList.get(18).intValue();
    public static final int EVENT_ID_DRAG_DROP_ANIMATION = sEventList.get(19).intValue();
    public static final int EVENT_ID_OCR_RUNTIME = sEventList.get(20).intValue();
    public static final int EVENT_ID_PHONE_CALL = sEventList.get(21).intValue();
    private static final ArrayMap<String, SparseIntArray> sPermissionMap = new ArrayMap<>();
    private static final SparseArray<SparseArray<Bundle>> sWillList = new SparseArray<>();

    public EventManager(Context context) {
        this.mContext = context;
        VBoostManager.getInstance().registerProcessDiedListeners(this);
    }

    /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:28:0x00aa
        	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
        	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
        */
    public int setBundle(int r17, int r18, int r19, int r20, android.os.Bundle r21) {
        /*
            r16 = this;
            r9 = r18
            r10 = r19
            r11 = r21
            r0 = -2
            if (r11 == 0) goto Lbf
            switch(r20) {
                case 1: goto Lad;
                case 2: goto L12;
                default: goto Lc;
            }
        Lc:
            r1 = r16
            r2 = r17
            goto Lc3
        L12:
            java.lang.String r1 = "pkgName"
            java.lang.String r2 = ""
            java.lang.String r12 = r11.getString(r1, r2)
            r1 = 0
            android.util.ArrayMap<java.lang.String, android.util.SparseIntArray> r2 = com.vivo.services.vboost.event.EventManager.sPermissionMap
            monitor-enter(r2)
            android.util.ArrayMap<java.lang.String, android.util.SparseIntArray> r3 = com.vivo.services.vboost.event.EventManager.sPermissionMap     // Catch: java.lang.Throwable -> Laa
            java.lang.Object r3 = r3.get(r12)     // Catch: java.lang.Throwable -> Laa
            android.util.SparseIntArray r3 = (android.util.SparseIntArray) r3     // Catch: java.lang.Throwable -> Laa
            r4 = 1
            if (r3 == 0) goto L35
            int r5 = r3.get(r10, r4)     // Catch: java.lang.Throwable -> Laa
            java.lang.Integer r5 = java.lang.Integer.valueOf(r5)     // Catch: java.lang.Throwable -> Laa
            r1 = r5
            r13 = r1
            goto L36
        L35:
            r13 = r1
        L36:
            monitor-exit(r2)     // Catch: java.lang.Throwable -> La7
            if (r13 == 0) goto L8d
            int r1 = r13.intValue()
            if (r1 != r4) goto L40
            goto L8d
        L40:
            java.lang.String r1 = "begin"
            r2 = 0
            boolean r14 = r11.getBoolean(r1, r2)
            java.lang.String r1 = "will"
            android.os.Bundle r15 = r11.getBundle(r1)
            if (r15 != 0) goto L6a
            java.lang.String r1 = "VBoost[EventManager]"
            java.lang.StringBuilder r2 = new java.lang.StringBuilder
            r2.<init>()
            java.lang.String r3 = "will is null!!!. callingPid:"
            java.lang.StringBuilder r2 = r2.append(r3)
            java.lang.StringBuilder r2 = r2.append(r9)
            java.lang.String r2 = r2.toString()
            vivo.util.VSlog.w(r1, r2)
            return r0
        L6a:
            java.lang.String r0 = "pkgName"
            r11.remove(r0)
            java.lang.String r0 = "will"
            r11.remove(r0)
            java.lang.String r0 = "begin"
            r11.remove(r0)
            r1 = r16
            r2 = r17
            r3 = r18
            r4 = r12
            r5 = r19
            r6 = r14
            r7 = r21
            r8 = r15
            int r0 = r1.reportEvent(r2, r3, r4, r5, r6, r7, r8)
            return r0
        L8d:
            java.lang.String r0 = "VBoost[EventManager]"
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r2 = "don't have permission to report event. callingPid:"
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.StringBuilder r1 = r1.append(r9)
            java.lang.String r1 = r1.toString()
            vivo.util.VSlog.w(r0, r1)
            return r4
        La7:
            r0 = move-exception
            r1 = r13
            goto Lab
        Laa:
            r0 = move-exception
        Lab:
            monitor-exit(r2)     // Catch: java.lang.Throwable -> Laa
            throw r0
        Lad:
            java.lang.String r0 = "pkgName"
            java.lang.String r1 = ""
            java.lang.String r0 = r11.getString(r0, r1)
            r1 = r16
            r2 = r17
            int r0 = r1.registerPermission(r2, r9, r10, r0)
            return r0
        Lbf:
            r1 = r16
            r2 = r17
        Lc3:
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vboost.event.EventManager.setBundle(int, int, int, int, android.os.Bundle):int");
    }

    public Bundle getBundle(int callingUid, int callingPid, int eventId, int apiId, Bundle bundle) {
        return new Bundle();
    }

    public void dump(int eventId, FileDescriptor fd, PrintWriter pw, String[] args) {
        if (pw != null) {
            pw.println("----------------------------- PermissionLists -----------------------------");
            synchronized (sPermissionMap) {
                pw.println(Arrays.toString(new HashMap(sPermissionMap).entrySet().toArray()));
            }
            pw.println("----------------------------- WillList -----------------------------");
            synchronized (sWillList) {
                int size = sWillList.size();
                for (int i = 0; i < size; i++) {
                    int pid = sWillList.keyAt(i);
                    SparseArray<Bundle> willList = sWillList.get(pid);
                    if (willList != null) {
                        int willSize = willList.size();
                        for (int j = 0; j < willSize; j++) {
                            int eventId2 = willList.keyAt(j);
                            Bundle will = willList.get(eventId2);
                            if (will != null) {
                                pw.println("pid:" + pid + " eventId:" + eventId2 + " will:" + will);
                            }
                        }
                    }
                }
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:8:0x0015 A[Catch: all -> 0x008a, TryCatch #0 {, blocks: (B:4:0x0003, B:6:0x000d, B:26:0x0063, B:8:0x0015, B:10:0x0020, B:12:0x0026, B:15:0x002f, B:17:0x0037, B:19:0x0045, B:20:0x004c, B:22:0x004e, B:24:0x0055, B:25:0x0060, B:28:0x0065, B:29:0x0088), top: B:34:0x0003 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int registerPermission(int r8, int r9, int r10, java.lang.String r11) {
        /*
            r7 = this;
            android.util.ArrayMap<java.lang.String, android.util.SparseIntArray> r0 = com.vivo.services.vboost.event.EventManager.sPermissionMap
            monitor-enter(r0)
            android.util.ArrayMap<java.lang.String, android.util.SparseIntArray> r1 = com.vivo.services.vboost.event.EventManager.sPermissionMap     // Catch: java.lang.Throwable -> L8a
            java.lang.Object r1 = r1.get(r11)     // Catch: java.lang.Throwable -> L8a
            android.util.SparseIntArray r1 = (android.util.SparseIntArray) r1     // Catch: java.lang.Throwable -> L8a
            if (r1 == 0) goto L15
            r2 = -1
            int r3 = r1.get(r10, r2)     // Catch: java.lang.Throwable -> L8a
            r4 = r3
            if (r3 != r2) goto L63
        L15:
            com.vivo.services.vboost.VBoostManager r2 = com.vivo.services.vboost.VBoostManager.getInstance()     // Catch: java.lang.Throwable -> L8a
            com.vivo.services.rms.ProcessInfo r2 = r2.getProcessInfoByPid(r9)     // Catch: java.lang.Throwable -> L8a
            r3 = -2
            if (r2 == 0) goto L65
            boolean r4 = android.text.TextUtils.isEmpty(r11)     // Catch: java.lang.Throwable -> L8a
            if (r4 != 0) goto L65
            java.lang.String r4 = r2.mPkgName     // Catch: java.lang.Throwable -> L8a
            boolean r4 = r11.equals(r4)     // Catch: java.lang.Throwable -> L8a
            if (r4 != 0) goto L2f
            goto L65
        L2f:
            java.lang.String r4 = "com.rokid.master.phone"
            boolean r4 = r4.equals(r11)     // Catch: java.lang.Throwable -> L8a
            if (r4 == 0) goto L4e
            android.content.Context r4 = r7.mContext     // Catch: java.lang.Throwable -> L8a
            android.content.pm.PackageManager r4 = r4.getPackageManager()     // Catch: java.lang.Throwable -> L8a
            java.lang.String r5 = "com.android.settings"
            int r4 = r4.checkSignatures(r5, r11)     // Catch: java.lang.Throwable -> L8a
            if (r4 == 0) goto L4e
            java.lang.String r4 = "VBoost[EventManager]"
            java.lang.String r5 = "com.rokid.master.phone is not systemSign ,return register permission failed!"
            vivo.util.VSlog.d(r4, r5)     // Catch: java.lang.Throwable -> L8a
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8a
            return r3
        L4e:
            int r3 = com.vivo.services.vboost.config.VBoostConfigManager.getPermission(r11, r10)     // Catch: java.lang.Throwable -> L8a
            r4 = r3
            if (r1 != 0) goto L60
            android.util.SparseIntArray r3 = new android.util.SparseIntArray     // Catch: java.lang.Throwable -> L8a
            r3.<init>()     // Catch: java.lang.Throwable -> L8a
            r1 = r3
            android.util.ArrayMap<java.lang.String, android.util.SparseIntArray> r3 = com.vivo.services.vboost.event.EventManager.sPermissionMap     // Catch: java.lang.Throwable -> L8a
            r3.put(r11, r1)     // Catch: java.lang.Throwable -> L8a
        L60:
            r1.put(r10, r4)     // Catch: java.lang.Throwable -> L8a
        L63:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8a
            return r4
        L65:
            java.lang.String r4 = "VBoost[EventManager]"
            java.lang.StringBuilder r5 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L8a
            r5.<init>()     // Catch: java.lang.Throwable -> L8a
            java.lang.String r6 = "registerPermission. request pkgName go wrong:"
            java.lang.StringBuilder r5 = r5.append(r6)     // Catch: java.lang.Throwable -> L8a
            java.lang.StringBuilder r5 = r5.append(r11)     // Catch: java.lang.Throwable -> L8a
            java.lang.String r6 = " callingPid:"
            java.lang.StringBuilder r5 = r5.append(r6)     // Catch: java.lang.Throwable -> L8a
            java.lang.StringBuilder r5 = r5.append(r9)     // Catch: java.lang.Throwable -> L8a
            java.lang.String r5 = r5.toString()     // Catch: java.lang.Throwable -> L8a
            vivo.util.VSlog.w(r4, r5)     // Catch: java.lang.Throwable -> L8a
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8a
            return r3
        L8a:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8a
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vboost.event.EventManager.registerPermission(int, int, int, java.lang.String):int");
    }

    private int reportEvent(int callingUid, final int callingPid, String callingPkg, final int eventId, final boolean begin, Bundle params, final Bundle will) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.vboost.event.EventManager$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$reportEvent$0(begin, callingPid, eventId, will);
            }
        });
        if (eventId == EVENT_ID_DEMO_TEST) {
            return onDemoTest(callingUid, callingPid, callingPkg, begin, params);
        }
        return QoSInjectorImpl.getInstance().reportEvent(callingUid, callingPid, callingPkg, eventId, begin, params);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: checkWill, reason: merged with bridge method [inline-methods] */
    public void lambda$reportEvent$0(boolean begin, int pid, int eventId, Bundle will) {
        if (begin) {
            synchronized (sWillList) {
                SparseArray<Bundle> willList = sWillList.get(pid);
                if (willList == null) {
                    willList = new SparseArray<>();
                    sWillList.put(pid, willList);
                }
                willList.put(eventId, will);
            }
            return;
        }
        synchronized (sWillList) {
            SparseArray<Bundle> willList2 = sWillList.get(pid);
            if (willList2 != null) {
                willList2.remove(eventId);
                if (willList2.size() == 0) {
                    sWillList.remove(pid);
                }
            }
        }
    }

    @Override // com.vivo.services.vboost.VBoostManager.IProcessDied
    public void onProcessDied(final int uid, final int pid, final String packageName, String processName) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.vboost.event.EventManager$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onProcessDied$1(pid, uid, packageName);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onProcessDied$1(int findPid, int finalUid, String pkgName) {
        SparseArray<Bundle> willList;
        synchronized (sWillList) {
            willList = sWillList.get(findPid);
        }
        if (willList != null) {
            sWillList.remove(findPid);
            try {
                int size = willList.size();
                for (int i = 0; i < size; i++) {
                    int eventId = willList.keyAt(i);
                    Bundle will = willList.get(eventId);
                    if (will != null) {
                        if (eventId == EVENT_ID_DEMO_TEST) {
                            onDemoTest(finalUid, findPid, pkgName, false, will);
                        } else {
                            QoSInjectorImpl.getInstance().reportEvent(finalUid, findPid, pkgName, eventId, false, will);
                        }
                    }
                }
            } catch (Exception e) {
            }
        }
    }

    private int onDemoTest(int callingUid, int callingPid, String callingPkg, boolean begin, Bundle params) {
        String info = "onDemoTest callingUid:" + callingUid + ", callingPid:" + callingPid + ", callingPkg:" + callingPkg + ", begin:" + begin + ", params:" + (params != null ? params : "");
        try {
            Trace.traceBegin(64L, info);
            VSlog.d(TAG, info);
        } catch (Exception e) {
        } catch (Throwable th) {
            Trace.traceEnd(64L);
            throw th;
        }
        Trace.traceEnd(64L);
        return 0;
    }
}
