package com.vivo.services.rms.appmng.namelist;

import com.vivo.services.proxy.ProxyConfigs;
import com.vivo.services.rms.appmng.oom.OomManager;
import com.vivo.services.security.server.VivoPermissionService;
import java.util.ArrayList;

/* loaded from: classes.dex */
public class OomStaticList {
    private static final String ADD = "add";
    private static final String REMOVE = "remove";
    private static final String RESTORE = "restore";
    private static final String UPDATE = "update";

    public static void restore() {
        put(ProxyConfigs.CTRL_MODULE_RMS, 0, 10, 2);
        put("com.vivo.sps:rms", 0, 10, 2);
        put(VivoPermissionService.INTENT_PERMISSION_MANAGER, 100, 2, 2);
        put("com.iqoo.secure:remote", 300, 10, 0);
        put("com.vivo.safecenter", 300, 10, 0);
        put("com.bbk.updater:remote", 300, 10, 0);
        put("com.vivo.sim.contacts", 300, 10, 0);
        put("com.android.vendors.bridge.softsim", 300, 10, 0);
        put("com.redteamobile.virtual.softsim", 300, 10, 0);
        put("com.android.providers.calendar", 300, 10, 0);
        put("com.vivo.weather.provider", 300, 10, 0);
        put("android.process.media", 300, 10, 0);
        put("android.process.acore", 300, 10, 0);
        put("com.vivo.doubletimezoneclock", 300, 10, 0);
        put("com.vivo.bsptest", 0, 10, 2);
        put("com.vivo.devicereg", 300, 10, 0);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:17:0x0033  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static void apply(java.lang.String r1, java.util.ArrayList<java.lang.String> r2, java.util.ArrayList<java.lang.Integer> r3, java.util.ArrayList<java.lang.Integer> r4, java.util.ArrayList<java.lang.Integer> r5) {
        /*
            int r0 = r1.hashCode()
            switch(r0) {
                case -934610812: goto L28;
                case -838846263: goto L1d;
                case 96417: goto L13;
                case 1097519758: goto L8;
                default: goto L7;
            }
        L7:
            goto L33
        L8:
            java.lang.String r0 = "restore"
            boolean r0 = r1.equals(r0)
            if (r0 == 0) goto L7
            r0 = 3
            goto L34
        L13:
            java.lang.String r0 = "add"
            boolean r0 = r1.equals(r0)
            if (r0 == 0) goto L7
            r0 = 0
            goto L34
        L1d:
            java.lang.String r0 = "update"
            boolean r0 = r1.equals(r0)
            if (r0 == 0) goto L7
            r0 = 2
            goto L34
        L28:
            java.lang.String r0 = "remove"
            boolean r0 = r1.equals(r0)
            if (r0 == 0) goto L7
            r0 = 1
            goto L34
        L33:
            r0 = -1
        L34:
            switch(r0) {
                case 0: goto L4a;
                case 1: goto L46;
                case 2: goto L3f;
                case 3: goto L38;
                default: goto L37;
            }
        L37:
            goto L4e
        L38:
            clear()
            restore()
            goto L4e
        L3f:
            clear()
            add(r2, r3, r4, r5)
            goto L4e
        L46:
            remove(r2)
            goto L4e
        L4a:
            add(r2, r3, r4, r5)
        L4e:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.rms.appmng.namelist.OomStaticList.apply(java.lang.String, java.util.ArrayList, java.util.ArrayList, java.util.ArrayList, java.util.ArrayList):void");
    }

    private static void put(String procName, int adj, int state, int sched) {
        OomManager.getInstance().addPolicy(OomManager.OOM_TYPE_STATIC, -1, null, procName, -1, adj, state, sched, -1, true);
    }

    private static void clear() {
        OomManager.getInstance().clear(OomManager.OOM_TYPE_STATIC, true);
    }

    private static void add(ArrayList<String> procs, ArrayList<Integer> adjs, ArrayList<Integer> states, ArrayList<Integer> scheds) {
        if (procs == null || adjs == null || states == null || scheds == null) {
            return;
        }
        for (int i = 0; i < procs.size(); i++) {
            put(procs.get(i), adjs.get(i).intValue(), states.get(i).intValue(), scheds.get(i).intValue());
        }
    }

    private static void remove(ArrayList<String> procs) {
        if (procs == null) {
            return;
        }
        for (int i = 0; i < procs.size(); i++) {
            OomManager.getInstance().removePolicy(OomManager.OOM_TYPE_STATIC, -1, null, procs.get(i), -1, true);
        }
    }
}
