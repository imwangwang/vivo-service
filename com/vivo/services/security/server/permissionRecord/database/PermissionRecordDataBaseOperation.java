package com.vivo.services.security.server.permissionRecord.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.os.Handler;
import com.vivo.services.security.client.permissionRecord.PermissionRecordInfo;
import com.vivo.services.security.server.VivoPermissionService;
import java.util.List;

/* loaded from: classes.dex */
public class PermissionRecordDataBaseOperation {
    private static Object mLock = new Object();
    private static PermissionRecordDataBaseOperation mOperation;
    private Context mContext;
    private PermissionRecordDatabase mDb;
    private Handler mPermHandler;

    private PermissionRecordDataBaseOperation(Context context, Handler permHandler) {
        this.mContext = context;
        this.mDb = new PermissionRecordDatabase(context);
        this.mPermHandler = permHandler;
    }

    public void save(final PermissionRecordInfo info) {
        this.mPermHandler.post(new Runnable() { // from class: com.vivo.services.security.server.permissionRecord.database.PermissionRecordDataBaseOperation.1
            @Override // java.lang.Runnable
            public void run() {
                PermissionRecordDataBaseOperation.this.mDb.save(info);
            }
        });
    }

    public void delete(final int uid) {
        this.mPermHandler.post(new Runnable() { // from class: com.vivo.services.security.server.permissionRecord.database.PermissionRecordDataBaseOperation.2
            @Override // java.lang.Runnable
            public void run() {
                try {
                    PermissionRecordDataBaseOperation.this.mDb.delete(uid);
                } catch (SQLiteException e) {
                    VivoPermissionService.printfError("delete failed uid: " + uid);
                    e.printStackTrace();
                }
            }
        });
    }

    public void delete(final String packageName) {
        this.mPermHandler.post(new Runnable() { // from class: com.vivo.services.security.server.permissionRecord.database.PermissionRecordDataBaseOperation.3
            @Override // java.lang.Runnable
            public void run() {
                try {
                    PermissionRecordDataBaseOperation.this.mDb.delete(packageName);
                } catch (SQLiteException e) {
                    VivoPermissionService.printfError("delete failed packageName: " + packageName);
                    e.printStackTrace();
                }
            }
        });
    }

    public void deleteRecord(final int op, final String packageName, final int userId) {
        this.mPermHandler.post(new Runnable() { // from class: com.vivo.services.security.server.permissionRecord.database.PermissionRecordDataBaseOperation.4
            @Override // java.lang.Runnable
            public void run() {
                try {
                    PermissionRecordDataBaseOperation.this.mDb.deleteRecord(op, packageName, userId);
                } catch (SQLiteException e) {
                    VivoPermissionService.printfError("delete failed op: " + op + ", packageName: " + packageName + ", userId: " + userId);
                    e.printStackTrace();
                }
            }
        });
    }

    public void deleteForOldData() {
        this.mPermHandler.post(new Runnable() { // from class: com.vivo.services.security.server.permissionRecord.database.PermissionRecordDataBaseOperation.5
            @Override // java.lang.Runnable
            public void run() {
                try {
                    PermissionRecordDataBaseOperation.this.mDb.deleteForOldData();
                } catch (SQLiteException e) {
                    VivoPermissionService.printfError("delete failed old data");
                    e.printStackTrace();
                }
            }
        });
    }

    public SQLiteDatabase getReadDatabase() {
        return this.mDb.getReadDatabase();
    }

    public List<PermissionRecordInfo> queryByUid(int uid, String pkgName, long startTime, int limit, int offset) {
        return this.mDb.queryByUid(uid, pkgName, startTime, limit, offset);
    }

    public static PermissionRecordDataBaseOperation getInstance(Context context, Handler handler) {
        if (mOperation == null) {
            synchronized (mLock) {
                if (mOperation == null) {
                    try {
                        mOperation = new PermissionRecordDataBaseOperation(context, handler);
                    } catch (Exception e) {
                        VivoPermissionService.printfError("init PermissionRecordDataBaseOperation throws exception" + e.toString());
                    }
                }
            }
        }
        return mOperation;
    }

    public List<PermissionRecordInfo> queryLimit(long startTime, int limit, int offset) {
        return this.mDb.queryLimit(startTime, limit, offset);
    }

    public int countByUid(int uid, String pkgName, long startTime) {
        return this.mDb.countByUid(uid, pkgName, startTime);
    }

    public List<PermissionRecordInfo> queryByOps(int[] ops, long startTime, int limit, int offset) {
        return this.mDb.queryByOps(ops, startTime, limit, offset);
    }
}
