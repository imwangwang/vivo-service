package com.vivo.services.proxy.transact;

import android.os.BinderProxy;
import android.os.IBinder;
import android.os.ITransactProxy;
import android.os.Process;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.util.SparseArray;
import com.android.server.am.frozen.FrozenConfig;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.proxy.DualInt;
import com.vivo.services.proxy.ProxyConfigs;
import com.vivo.services.proxy.RefValue;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;

/* loaded from: classes.dex */
public class TransactProxyManager {
    public static final String TAG = "TransactProxyManager";
    public static boolean CODE_READY = true;
    private static boolean FEATURE_ENABLED = SystemProperties.getBoolean("persist.sys.proxy_transact", true);
    private static final SparseArray<HashMap<String, HashMap<String, SparseArray<DualInt>>>> TRANSACT_PROXY_OPT_COUNT = new SparseArray<>();
    private static final SparseArray<HashMap<String, RefValue>> PROXY_REFS = new SparseArray<>();
    private static final HashMap<IBinder, BpTransactProxy> BINBDERS = new HashMap<>();
    public static final int MY_PID = Process.myPid();
    private static final Object LOCK = new Object();
    private static final DeatCallback DEATH_CALLBACK = new DeatCallback();

    public static void addBinderProxy(String descriptor, IBinder bpBinder, int pid, int uid, boolean autoRemove) {
        ProcessInfo app;
        if (CODE_READY && bpBinder != null && pid != MY_PID && pid > 0 && descriptor != null && (bpBinder instanceof BinderProxy) && (app = AppManager.getInstance().getProcessInfo(pid)) != null && app.isAlive()) {
            if (app.isSystemApp() && !isWhiteList(app.mPkgName)) {
                return;
            }
            if (autoRemove && !linkToDeath(bpBinder)) {
                return;
            }
            synchronized (LOCK) {
                if (BINBDERS.containsKey(bpBinder)) {
                    return;
                }
                BpTransactProxy proxy = TransactProxyFactory.create(descriptor, bpBinder, app.mPkgName, app.mProcName, app.mUid, pid);
                proxy.mAutoRemove = autoRemove;
                BINBDERS.put(bpBinder, proxy);
                ((BinderProxy) bpBinder).setTransactProxy(proxy);
                if (hasRefsLocked(proxy.mPkgName, proxy.mUserId)) {
                    proxy.proxy(true);
                }
            }
        }
    }

    public static void removeBinderProxy(IBinder bpBinder) {
        if (!CODE_READY || bpBinder == null || !(bpBinder instanceof BinderProxy)) {
            return;
        }
        synchronized (LOCK) {
            BinderProxy binderProxy = (BinderProxy) bpBinder;
            if (binderProxy.getTransactProxy() == null) {
                return;
            }
            BpTransactProxy proxy = BINBDERS.get(bpBinder);
            if (proxy != null) {
                binderProxy.setTransactProxy((ITransactProxy) null);
                BINBDERS.remove(bpBinder);
                if (proxy.mAutoRemove) {
                    unlinkToDeath(bpBinder);
                }
            }
            if (proxy != null) {
                proxy.clearTransactions();
            }
        }
    }

    private static boolean linkToDeath(IBinder binder) throws RemoteException {
        try {
            binder.linkToDeath(DEATH_CALLBACK, 0);
            return true;
        } catch (RemoteException e) {
            return false;
        }
    }

    private static void unlinkToDeath(IBinder binder) {
        binder.unlinkToDeath(DEATH_CALLBACK, 0);
    }

    private static class DeatCallback implements IBinder.DeathRecipient {
        private DeatCallback() {
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied(IBinder binder) {
            TransactProxyManager.removeBinderProxy(binder);
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
        }
    }

    public static void proxyPackage(String pkg, int userId, boolean proxy, String module) {
        if (pkg == null) {
            return;
        }
        List<String> pkgList = new ArrayList<>();
        pkgList.add(pkg);
        proxyPackage(pkgList, userId, proxy, module);
    }

    public static void proxyPackage(List<String> pkgList, int userId, boolean proxy, String module) {
        if (!isEnable() || pkgList == null || userId == -1) {
            return;
        }
        if (!ProxyConfigs.CTRL_MODULE_SET.contains(module)) {
            VLog.e(TAG, "proxyPackage from a invalid module:" + module);
            return;
        }
        if (ProxyConfigs.DEBUG_BQ) {
            VLog.i(TAG, String.format("proxyPackage proxy=%s module=%s pkgList=%s", String.valueOf(proxy), module, pkgList.toString()));
        }
        ArrayList<BpTransactProxy> proxyBinders = new ArrayList<>();
        synchronized (LOCK) {
            ArrayList<String> results = updateRefsLocked(pkgList, userId, proxy, module);
            if (results.isEmpty()) {
                return;
            }
            for (BpTransactProxy bpBinder : BINBDERS.values()) {
                if (bpBinder != null && bpBinder.mUserId == userId && results.contains(bpBinder.mPkgName)) {
                    proxyBinders.add(bpBinder);
                }
            }
            if (!proxyBinders.isEmpty()) {
                Iterator<BpTransactProxy> it = proxyBinders.iterator();
                while (it.hasNext()) {
                    BpTransactProxy bpBinder2 = it.next();
                    if (proxy) {
                        bpBinder2.proxy(true);
                        resetTransactOptCount(bpBinder2.mDescriptor, bpBinder2.mProcess, bpBinder2.mUserId);
                    } else {
                        bpBinder2.proxy(false);
                    }
                }
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:13:0x002f A[Catch: all -> 0x0040, TryCatch #0 {, blocks: (B:9:0x0015, B:10:0x001f, B:11:0x0029, B:13:0x002f, B:15:0x0039, B:17:0x003e), top: B:23:0x0015 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static void setEnable(boolean r6) {
        /*
            boolean r0 = com.vivo.services.proxy.transact.TransactProxyManager.FEATURE_ENABLED
            if (r0 == r6) goto L43
            boolean r0 = isEnable()
            com.vivo.services.proxy.transact.TransactProxyManager.FEATURE_ENABLED = r6
            boolean r1 = isEnable()
            if (r0 == r1) goto L43
            java.lang.Object r2 = com.vivo.services.proxy.transact.TransactProxyManager.LOCK
            monitor-enter(r2)
            if (r1 != 0) goto L1f
            android.util.SparseArray<java.util.HashMap<java.lang.String, com.vivo.services.proxy.RefValue>> r3 = com.vivo.services.proxy.transact.TransactProxyManager.PROXY_REFS     // Catch: java.lang.Throwable -> L40
            r3.clear()     // Catch: java.lang.Throwable -> L40
            android.util.SparseArray<java.util.HashMap<java.lang.String, java.util.HashMap<java.lang.String, android.util.SparseArray<com.vivo.services.proxy.DualInt>>>> r3 = com.vivo.services.proxy.transact.TransactProxyManager.TRANSACT_PROXY_OPT_COUNT     // Catch: java.lang.Throwable -> L40
            r3.clear()     // Catch: java.lang.Throwable -> L40
        L1f:
            java.util.HashMap<android.os.IBinder, com.vivo.services.proxy.transact.BpTransactProxy> r3 = com.vivo.services.proxy.transact.TransactProxyManager.BINBDERS     // Catch: java.lang.Throwable -> L40
            java.util.Collection r3 = r3.values()     // Catch: java.lang.Throwable -> L40
            java.util.Iterator r3 = r3.iterator()     // Catch: java.lang.Throwable -> L40
        L29:
            boolean r4 = r3.hasNext()     // Catch: java.lang.Throwable -> L40
            if (r4 == 0) goto L3e
            java.lang.Object r4 = r3.next()     // Catch: java.lang.Throwable -> L40
            com.vivo.services.proxy.transact.BpTransactProxy r4 = (com.vivo.services.proxy.transact.BpTransactProxy) r4     // Catch: java.lang.Throwable -> L40
            boolean r5 = r4.mProxy     // Catch: java.lang.Throwable -> L40
            if (r5 == 0) goto L3d
            r5 = 0
            r4.proxy(r5)     // Catch: java.lang.Throwable -> L40
        L3d:
            goto L29
        L3e:
            monitor-exit(r2)     // Catch: java.lang.Throwable -> L40
            goto L43
        L40:
            r3 = move-exception
            monitor-exit(r2)     // Catch: java.lang.Throwable -> L40
            throw r3
        L43:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.proxy.transact.TransactProxyManager.setEnable(boolean):void");
    }

    private static boolean isEnable() {
        return FEATURE_ENABLED && CODE_READY;
    }

    private static ArrayList<String> updateRefsLocked(List<String> pkgList, int userId, boolean proxy, String module) {
        HashMap<String, RefValue> refs = refsForUserIdLocked(userId);
        ArrayList<String> result = new ArrayList<>(pkgList.size());
        if (proxy) {
            for (String pkg : pkgList) {
                RefValue value = refs.get(pkg);
                if (value == null) {
                    value = new RefValue();
                    refs.put(pkg, value);
                }
                if (value.ref(module)) {
                    result.add(pkg);
                }
            }
        } else {
            for (String pkg2 : pkgList) {
                RefValue value2 = refs.get(pkg2);
                if (value2 != null) {
                    value2.unref(module);
                    if (value2.refCount() == 0) {
                        result.add(pkg2);
                    }
                }
            }
            Iterator<String> it = result.iterator();
            while (it.hasNext()) {
                refs.remove(it.next());
            }
        }
        return result;
    }

    private static HashMap<String, RefValue> refsForUserIdLocked(int userId) {
        HashMap<String, RefValue> refMap = PROXY_REFS.get(userId);
        if (refMap == null) {
            HashMap<String, RefValue> refMap2 = new HashMap<>();
            PROXY_REFS.put(userId, refMap2);
            return refMap2;
        }
        return refMap;
    }

    public static boolean hasRefsLocked(String pkg, int userId) {
        HashMap<String, RefValue> refMap = refsForUserIdLocked(userId);
        return refMap.containsKey(pkg);
    }

    public static void updateTransactOptCount(String descriptor, String process, int userId, int code, int incCount) {
        synchronized (TRANSACT_PROXY_OPT_COUNT) {
            HashMap<String, HashMap<String, SparseArray<DualInt>>> descriptorsForUserId = TRANSACT_PROXY_OPT_COUNT.get(userId);
            if (descriptorsForUserId == null) {
                descriptorsForUserId = new HashMap<>();
                TRANSACT_PROXY_OPT_COUNT.put(userId, descriptorsForUserId);
            }
            HashMap<String, SparseArray<DualInt>> procInfos = descriptorsForUserId.get(descriptor);
            if (procInfos == null) {
                procInfos = new HashMap<>();
                descriptorsForUserId.put(descriptor, procInfos);
            }
            SparseArray<DualInt> codeInfos = procInfos.get(process);
            if (codeInfos == null) {
                codeInfos = new SparseArray<>();
                procInfos.put(process, codeInfos);
            }
            DualInt dint = codeInfos.get(code);
            if (dint == null) {
                dint = new DualInt();
                codeInfos.put(code, dint);
            }
            dint.mInt1 += incCount;
            dint.mInt2++;
        }
    }

    public static void resetTransactOptCount(String descriptor, String process, int userId) {
        synchronized (TRANSACT_PROXY_OPT_COUNT) {
            HashMap<String, HashMap<String, SparseArray<DualInt>>> descriptorsForUserId = TRANSACT_PROXY_OPT_COUNT.get(userId);
            if (descriptorsForUserId == null) {
                return;
            }
            HashMap<String, SparseArray<DualInt>> procInfos = descriptorsForUserId.get(descriptor);
            if (procInfos != null) {
                procInfos.remove(process);
            }
        }
    }

    public static boolean isWhiteList(String pkg) {
        return FrozenConfig.getInstance().isInConfigList(FrozenConfig.PACKAGE_LIST_TYPE_BINDER_PROXY, pkg);
    }

    public static void dump(PrintWriter pw, String[] args, int startIndex) {
        int argsLen = args.length - startIndex;
        if (argsLen >= 1 && args[startIndex].equals("--transactions")) {
            dumpTransactions(pw);
        } else if (argsLen >= 1 && args[startIndex].equals("--binders")) {
            dumpBinders(pw);
        }
    }

    public static void dumpTransactions(PrintWriter pw) {
        synchronized (LOCK) {
            HashMap<String, ArrayList<BpTransactProxy>> dumpBinders = new HashMap<>();
            for (BpTransactProxy binder : BINBDERS.values()) {
                synchronized (binder) {
                    if (binder.mProxy && !binder.mTransactions.isEmpty()) {
                        ArrayList<BpTransactProxy> list = dumpBinders.get(binder.mDescriptor);
                        if (list == null) {
                            list = new ArrayList<>();
                            dumpBinders.put(binder.mDescriptor, list);
                        }
                        list.add(binder);
                    }
                }
            }
            if (!dumpBinders.isEmpty()) {
                for (String key : dumpBinders.keySet()) {
                    pw.print(key);
                    pw.println(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                    Iterator<BpTransactProxy> it = dumpBinders.get(key).iterator();
                    while (it.hasNext()) {
                        BpTransactProxy binder2 = it.next();
                        synchronized (binder2) {
                            if (binder2.mProxy && !binder2.mTransactions.isEmpty()) {
                                pw.print('\t');
                                pw.print(binder2.getID());
                                pw.println(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                                Iterator<Transaction> it2 = binder2.mTransactions.iterator();
                                while (it2.hasNext()) {
                                    Transaction t = it2.next();
                                    pw.print('\t');
                                    pw.print('\t');
                                    pw.println(t.toString());
                                }
                            }
                        }
                    }
                }
            }
            if (PROXY_REFS.size() > 0) {
                for (int i = 0; i < PROXY_REFS.size(); i++) {
                    int userId = PROXY_REFS.keyAt(i);
                    HashMap<String, RefValue> refs = PROXY_REFS.valueAt(i);
                    if (!refs.isEmpty()) {
                        pw.print("PROXY_REFS userId=");
                        pw.print(userId);
                        pw.println("->");
                        for (String pkg : refs.keySet()) {
                            pw.print('\t');
                            pw.print(pkg);
                            pw.print(" ");
                            pw.println(refs.get(pkg).toString());
                        }
                    }
                }
            }
        }
        synchronized (TRANSACT_PROXY_OPT_COUNT) {
            if (TRANSACT_PROXY_OPT_COUNT.size() > 0) {
                pw.println("TRANSACT_PROXY_OPT_COUNT:");
                for (int i2 = 0; i2 < TRANSACT_PROXY_OPT_COUNT.size(); i2++) {
                    int userId2 = TRANSACT_PROXY_OPT_COUNT.keyAt(i2);
                    HashMap<String, HashMap<String, SparseArray<DualInt>>> descriptors = TRANSACT_PROXY_OPT_COUNT.valueAt(i2);
                    if (!descriptors.isEmpty()) {
                        for (String descriptor : descriptors.keySet()) {
                            HashMap<String, SparseArray<DualInt>> processes = descriptors.get(descriptor);
                            if (!processes.isEmpty()) {
                                pw.print(descriptor);
                                pw.print(" userId=");
                                pw.print(userId2);
                                pw.println(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                                for (String process : processes.keySet()) {
                                    pw.print('\t');
                                    pw.println(process);
                                    SparseArray<DualInt> codeInfos = processes.get(process);
                                    for (int j = 0; j < codeInfos.size(); j++) {
                                        int code = codeInfos.keyAt(j);
                                        DualInt dint = codeInfos.valueAt(j);
                                        pw.print("\t\tcode=");
                                        pw.print(code);
                                        pw.print("->");
                                        pw.println(dint.toString());
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public static void dumpBinders(PrintWriter pw) {
        synchronized (LOCK) {
            for (BpTransactProxy binder : BINBDERS.values()) {
                pw.print('\t');
                pw.println(binder.toString());
            }
            pw.println("isEnable:" + String.valueOf(isEnable()));
            pw.println("FEATURE_ENABLED:" + String.valueOf(FEATURE_ENABLED));
            pw.println("CODE_READY:" + String.valueOf(CODE_READY));
        }
    }
}
