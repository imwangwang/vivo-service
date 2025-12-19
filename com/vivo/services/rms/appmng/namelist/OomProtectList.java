package com.vivo.services.rms.appmng.namelist;

import com.android.server.location.vcode.TaskBase;
import com.vivo.services.proxy.game.GameSceneProxyManager;
import com.vivo.services.rms.Platform;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.rms.appmng.oom.OomManager;
import java.util.ArrayList;
import java.util.Iterator;

/* loaded from: classes.dex */
public class OomProtectList {
    private static final String ADD = "add";
    private static final String REMOVE = "remove";
    private static final String UPDATE = "update";

    public static void restore() {
        if (!Platform.isOverSeas()) {
            put("com.tencent.mm:push", ProcessList.PROTECT_SERVICE_ADJ, 43200000);
            put("com.tencent.mobileqq:MSF", ProcessList.PROTECT_SERVICE_ADJ, 43200000);
            put("com.tencent.mm", ProcessList.PROTECT_ACTIVITY_ADJ, GameSceneProxyManager.SERVICE_MAX_DELYEED_TIME);
            put("com.tencent.mm:tools", ProcessList.PROTECT_ACTIVITY_ADJ, TaskBase.MILLILS_OF_DAY);
            put("com.tencent.mobileqq", ProcessList.PROTECT_ACTIVITY_ADJ, GameSceneProxyManager.SERVICE_MAX_DELYEED_TIME);
            return;
        }
        put("com.facebook.katana", ProcessList.PROTECT_ACTIVITY_ADJ, GameSceneProxyManager.SERVICE_MAX_DELYEED_TIME);
        put("com.facebook.orca", ProcessList.PROTECT_ACTIVITY_ADJ, GameSceneProxyManager.SERVICE_MAX_DELYEED_TIME);
        put("com.whatsapp", ProcessList.PROTECT_ACTIVITY_ADJ, GameSceneProxyManager.SERVICE_MAX_DELYEED_TIME);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:14:0x0028  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static void apply(java.lang.String r1, java.util.ArrayList<java.lang.String> r2, java.util.ArrayList<java.lang.String> r3, java.util.ArrayList<java.lang.String> r4) {
        /*
            int r0 = r1.hashCode()
            switch(r0) {
                case -934610812: goto L1d;
                case -838846263: goto L12;
                case 96417: goto L8;
                default: goto L7;
            }
        L7:
            goto L28
        L8:
            java.lang.String r0 = "add"
            boolean r0 = r1.equals(r0)
            if (r0 == 0) goto L7
            r0 = 1
            goto L29
        L12:
            java.lang.String r0 = "update"
            boolean r0 = r1.equals(r0)
            if (r0 == 0) goto L7
            r0 = 0
            goto L29
        L1d:
            java.lang.String r0 = "remove"
            boolean r0 = r1.equals(r0)
            if (r0 == 0) goto L7
            r0 = 2
            goto L29
        L28:
            r0 = -1
        L29:
            switch(r0) {
                case 0: goto L35;
                case 1: goto L31;
                case 2: goto L2d;
                default: goto L2c;
            }
        L2c:
            goto L3c
        L2d:
            doRemove(r2, r3, r4)
            goto L3c
        L31:
            doUpdate(r2, r3, r4)
            goto L3c
        L35:
            clear()
            doUpdate(r2, r3, r4)
        L3c:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.rms.appmng.namelist.OomProtectList.apply(java.lang.String, java.util.ArrayList, java.util.ArrayList, java.util.ArrayList):void");
    }

    private static void doUpdate(ArrayList<String> activities, ArrayList<String> services, ArrayList<String> games) {
        if (services != null) {
            Iterator<String> it = services.iterator();
            while (it.hasNext()) {
                put(it.next(), ProcessList.PROTECT_SERVICE_ADJ, 43200000);
            }
        }
        if (activities != null) {
            Iterator<String> it2 = activities.iterator();
            while (it2.hasNext()) {
                String proc = it2.next();
                if ("com.tencent.mm:tools".equals(proc)) {
                    put(proc, ProcessList.PROTECT_ACTIVITY_ADJ, TaskBase.MILLILS_OF_DAY);
                } else {
                    put(proc, ProcessList.PROTECT_ACTIVITY_ADJ, GameSceneProxyManager.SERVICE_MAX_DELYEED_TIME);
                }
            }
        }
        if (games != null) {
            Iterator<String> it3 = games.iterator();
            while (it3.hasNext()) {
                put(it3.next(), ProcessList.PROTECT_GAME_ADJ, 1800000);
            }
        }
    }

    private static void doRemove(ArrayList<String> activities, ArrayList<String> services, ArrayList<String> games) {
        if (services != null) {
            Iterator<String> it = services.iterator();
            while (it.hasNext()) {
                String proc = it.next();
                remove(proc);
            }
        }
        if (activities != null) {
            Iterator<String> it2 = activities.iterator();
            while (it2.hasNext()) {
                String proc2 = it2.next();
                remove(proc2);
            }
        }
        if (games != null) {
            Iterator<String> it3 = games.iterator();
            while (it3.hasNext()) {
                String proc3 = it3.next();
                remove(proc3);
            }
        }
    }

    private static void put(String procName, int adj, int duration) {
        OomManager.getInstance().addPolicy(OomManager.OOM_TYPE_PROTECT, -1, null, procName, -1, adj, -1, -1, duration, true);
    }

    private static void clear() {
        OomManager.getInstance().clear(OomManager.OOM_TYPE_PROTECT, true);
    }

    private static void remove(String procName) {
        OomManager.getInstance().removePolicy(OomManager.OOM_TYPE_PROTECT, -1, null, procName, -1, true);
    }
}
