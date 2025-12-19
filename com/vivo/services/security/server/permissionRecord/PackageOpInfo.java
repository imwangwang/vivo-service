package com.vivo.services.security.server.permissionRecord;

/* loaded from: classes.dex */
public class PackageOpInfo {
    int op;
    final String packageName;
    int uid;

    public PackageOpInfo(int op, int uid, String packageName) {
        this.op = op;
        this.uid = uid;
        this.packageName = packageName;
    }

    public int getOp() {
        return this.op;
    }

    public int getUid() {
        return this.uid;
    }

    public String getPackageName() {
        return this.packageName;
    }
}
