package com.vivo.services.rms.appmng.namelist;

import com.vivo.services.rms.ProcessList;
import com.vivo.services.rms.appmng.oom.OomManager;
import java.util.ArrayList;

/* loaded from: classes.dex */
public class OomPreloadList {
    private static final String ADD = "add";
    private static final String CLEAR = "clear";
    private static final String REMOVE = "remove";
    private static final String UPDATE = "update";

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:17:0x0032  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static void apply(java.lang.String r1, java.util.ArrayList<java.lang.String> r2, java.util.ArrayList<java.lang.Integer> r3, java.util.ArrayList<java.lang.Integer> r4, java.util.ArrayList<java.lang.Integer> r5) {
        /*
            int r0 = r1.hashCode()
            switch(r0) {
                case -934610812: goto L27;
                case -838846263: goto L1c;
                case 96417: goto L12;
                case 94746189: goto L8;
                default: goto L7;
            }
        L7:
            goto L32
        L8:
            java.lang.String r0 = "clear"
            boolean r0 = r1.equals(r0)
            if (r0 == 0) goto L7
            r0 = 3
            goto L33
        L12:
            java.lang.String r0 = "add"
            boolean r0 = r1.equals(r0)
            if (r0 == 0) goto L7
            r0 = 0
            goto L33
        L1c:
            java.lang.String r0 = "update"
            boolean r0 = r1.equals(r0)
            if (r0 == 0) goto L7
            r0 = 2
            goto L33
        L27:
            java.lang.String r0 = "remove"
            boolean r0 = r1.equals(r0)
            if (r0 == 0) goto L7
            r0 = 1
            goto L33
        L32:
            r0 = -1
        L33:
            switch(r0) {
                case 0: goto L46;
                case 1: goto L42;
                case 2: goto L3b;
                case 3: goto L37;
                default: goto L36;
            }
        L36:
            goto L4a
        L37:
            clear()
            goto L4a
        L3b:
            clear()
            add(r2, r3, r4, r5)
            goto L4a
        L42:
            remove(r2)
            goto L4a
        L46:
            add(r2, r3, r4, r5)
        L4a:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.rms.appmng.namelist.OomPreloadList.apply(java.lang.String, java.util.ArrayList, java.util.ArrayList, java.util.ArrayList, java.util.ArrayList):void");
    }

    public static ArrayList<String> getList() {
        return OomManager.getInstance().getPkgNameList(OomManager.OOM_TYPE_PRELOAD, true);
    }

    private static void put(String pkg, int adj, int state, int sched) {
        if (adj == -1) {
            adj = ProcessList.LAST_AI_PRELOAD_APP_ADJ;
        }
        if (state == -1) {
            state = 15;
        }
        if (sched == -1) {
            sched = 0;
        }
        OomManager.getInstance().addPolicy(OomManager.OOM_TYPE_PRELOAD, 0, pkg, null, -1, adj, state, sched, -1, true);
    }

    private static void add(ArrayList<String> pkgs, ArrayList<Integer> adjs, ArrayList<Integer> states, ArrayList<Integer> scheds) {
        if (pkgs == null || adjs == null || states == null || scheds == null) {
            return;
        }
        for (int i = 0; i < pkgs.size(); i++) {
            put(pkgs.get(i), adjs.get(i).intValue(), states.get(i).intValue(), scheds.get(i).intValue());
        }
    }

    private static void remove(ArrayList<String> pkgs) {
        if (pkgs == null) {
            return;
        }
        for (int i = 0; i < pkgs.size(); i++) {
            OomManager.getInstance().removePolicy(OomManager.OOM_TYPE_PRELOAD, 0, pkgs.get(i), null, -1, true);
        }
    }

    private static void clear() {
        OomManager.getInstance().removePolicy(OomManager.OOM_TYPE_PRELOAD, 0, null, null, -1, true);
    }
}
