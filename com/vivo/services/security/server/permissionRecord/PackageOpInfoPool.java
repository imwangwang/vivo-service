package com.vivo.services.security.server.permissionRecord;

import java.util.Iterator;
import java.util.concurrent.ConcurrentLinkedQueue;

/* loaded from: classes.dex */
public class PackageOpInfoPool {
    private static PackageOpInfoPool instance;
    private ConcurrentLinkedQueue<PackageOpInfo> pool = new ConcurrentLinkedQueue<>();

    private PackageOpInfoPool() {
    }

    public static PackageOpInfoPool getInstance() {
        if (instance == null) {
            synchronized (PackageOpInfoPool.class) {
                if (instance == null) {
                    instance = new PackageOpInfoPool();
                }
            }
        }
        return instance;
    }

    public PackageOpInfo acquirePackageOpInfo(int op, int uid, String packageName) {
        Iterator<PackageOpInfo> it = this.pool.iterator();
        while (it.hasNext()) {
            PackageOpInfo pkgOpInfo = it.next();
            if (pkgOpInfo.getOp() == op && pkgOpInfo.getUid() == uid && pkgOpInfo.getPackageName().equals(packageName)) {
                return pkgOpInfo;
            }
        }
        PackageOpInfo packageOpInfo = new PackageOpInfo(op, uid, packageName);
        this.pool.add(packageOpInfo);
        return packageOpInfo;
    }
}
