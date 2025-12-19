package com.vivo.services.proxy;

import android.os.Bundle;
import android.os.SystemProperties;
import com.vivo.services.proxy.game.GameSceneProxyManager;
import com.vivo.services.proxy.transact.TransactProxyManager;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;

/* loaded from: classes.dex */
public class ProxyConfigs {
    private static final String ALLOW_DUMP_PROPERTY = "persist.rms.allow_dump";
    public static final int CONFIG_OP_ADD = 1;
    public static final String CONFIG_OP_KEY = "op";
    public static final int CONFIG_OP_REMOVE = 2;
    public static final int CONFIG_OP_REPLACE = 0;
    private static final String CONFIG_PROXY_CTRL_MODULE_SET_NAME = "proxy_ctrl_module_set";
    private static final String CONFIG_PROXY_FEATURE_ENABLE = "proxy_feature_enable";
    public static final String CONFIG_VALUES_KEY = "values";
    public static final String CTRL_MODULE_APPSTART = "AppStart";
    public static final String CTRL_MODULE_FROZEN = "system_frozen";
    public static final String CTRL_MODULE_GAME = "system_game";
    public static final String CTRL_MODULE_GAMEWATCH = "com.vivo.gamewatch";
    public static final String CTRL_MODULE_PEM = "com.vivo.pem";
    public static final String CTRL_MODULE_QUICKFREEZER = "QuickFreezer";
    public static final String CTRL_MODULE_RMS = "com.vivo.rms";
    public static final String CTRL_MODULE_SCENEFREEZER = "SceneFreezer";
    public static final String CTRL_MODULE_SHELL = "system_shell";
    public static final int PROXY_FLAGS_BINDER_TRANSACT = 4;
    public static final int PROXY_FLAGS_BQ_PACKAGE = 1;
    public static final int PROXY_FLAGS_BQ_PROCESS = 2;
    public static final HashSet<String> CTRL_MODULE_SET = new HashSet<>();
    public static boolean DEBUG_BQ = false;

    static {
        CTRL_MODULE_SET.add(CTRL_MODULE_FROZEN);
        CTRL_MODULE_SET.add(CTRL_MODULE_GAME);
        CTRL_MODULE_SET.add(CTRL_MODULE_SHELL);
        CTRL_MODULE_SET.add("com.vivo.gamewatch");
        CTRL_MODULE_SET.add(CTRL_MODULE_RMS);
        CTRL_MODULE_SET.add(CTRL_MODULE_PEM);
        CTRL_MODULE_SET.add(CTRL_MODULE_QUICKFREEZER);
        CTRL_MODULE_SET.add("SceneFreezer");
        CTRL_MODULE_SET.add(CTRL_MODULE_APPSTART);
    }

    public static void proxyApp(String pkg, int userId, int flags, boolean proxy, String module) {
        List<String> pkgList = new ArrayList<>(1);
        pkgList.add(pkg);
        proxyApp(pkgList, userId, flags, proxy, module);
    }

    public static void proxyApp(List<String> pkgList, int userId, int flags, boolean proxy, String module) {
        if ((flags & 4) != 0) {
            TransactProxyManager.proxyPackage(pkgList, userId, proxy, module);
        }
    }

    public static void setEnable(int masks, int flags) {
        if ((flags & 4) != 0) {
            TransactProxyManager.setEnable((flags & 4) != 0);
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:20:0x003e  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static boolean setBundle(android.os.Bundle r6) {
        /*
            r0 = 0
            if (r6 != 0) goto L4
            return r0
        L4:
            java.util.Set r1 = r6.keySet()
            java.util.Iterator r1 = r1.iterator()
        Lc:
            boolean r2 = r1.hasNext()
            r3 = 1
            if (r2 == 0) goto L5b
            java.lang.Object r2 = r1.next()
            java.lang.String r2 = (java.lang.String) r2
            android.os.Bundle r4 = r6.getBundle(r2)
            if (r4 != 0) goto L20
            goto Lc
        L20:
            int r5 = r2.hashCode()
            switch(r5) {
                case 1674789085: goto L33;
                case 1783919250: goto L28;
                default: goto L27;
            }
        L27:
            goto L3e
        L28:
            java.lang.String r5 = "proxy_ctrl_module_set"
            boolean r5 = r2.equals(r5)
            if (r5 == 0) goto L27
            r5 = r0
            goto L3f
        L33:
            java.lang.String r5 = "proxy_feature_enable"
            boolean r5 = r2.equals(r5)
            if (r5 == 0) goto L27
            r5 = r3
            goto L3f
        L3e:
            r5 = -1
        L3f:
            switch(r5) {
                case 0: goto L55;
                case 1: goto L43;
                default: goto L42;
            }
        L42:
            goto Lc
        L43:
            java.lang.String r1 = "masks"
            int r1 = r4.getInt(r1, r0)
            java.lang.String r5 = "flags"
            int r0 = r4.getInt(r5, r0)
            setEnable(r1, r0)
            return r3
        L55:
            java.util.HashSet<java.lang.String> r0 = com.vivo.services.proxy.ProxyConfigs.CTRL_MODULE_SET
            updateCollectionLocked(r0, r4)
            return r3
        L5b:
            return r3
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.proxy.ProxyConfigs.setBundle(android.os.Bundle):boolean");
    }

    public static void updateCollectionLocked(Collection<String> collection, Bundle bundle) {
        int op = bundle.getInt(CONFIG_OP_KEY, 0);
        ArrayList<String> values = bundle.getStringArrayList(CONFIG_VALUES_KEY);
        if (op == 0) {
            collection.clear();
        }
        if (values != null) {
            if (op == 2) {
                collection.removeAll(values);
            } else {
                collection.addAll(values);
            }
        }
    }

    public static void dump(PrintWriter pw, String[] args) {
        if (!isDumpAllowed()) {
            return;
        }
        pw.println("-------------------------------------------");
        if (args.length >= 2 && args[0].equals("--debug")) {
            DEBUG_BQ = Boolean.valueOf(args[1]).booleanValue();
            pw.print("DEBUG_BQ = ");
            pw.println(String.valueOf(DEBUG_BQ));
            return;
        }
        if (args.length >= 1 && "--transact".equals(args[0])) {
            TransactProxyManager.dump(pw, args, 1);
            return;
        }
        if (args.length >= 1 && "--gameScene".equals(args[0])) {
            GameSceneProxyManager.dump(pw);
            return;
        }
        if (args.length >= 5 && args[0].equals("--proxy")) {
            String target = args[1];
            int userId = Integer.valueOf(args[2]).intValue();
            int flags = Integer.valueOf(args[3]).intValue();
            String proxy = args[4];
            proxyApp(target, userId, flags, Boolean.valueOf(proxy).booleanValue(), CTRL_MODULE_SHELL);
            pw.println(String.format("proxyApp target=%s userId=%d flags=0x%x proxy=%s", target, Integer.valueOf(userId), Integer.valueOf(flags), proxy));
            return;
        }
        if (args.length >= 3 && args[0].equals("--setEnable")) {
            int masks = Integer.valueOf(args[1]).intValue();
            int flags2 = Integer.valueOf(args[2]).intValue();
            setEnable(masks, flags2);
            pw.println(String.format("setEnable enable=%s masks=0x%x flags=0x%x", args[1], Integer.valueOf(masks), Integer.valueOf(flags2)));
        }
    }

    public static boolean isDumpAllowed() {
        return SystemProperties.getBoolean(ALLOW_DUMP_PROPERTY, false);
    }
}
