package com.vivo.services.security.server.permissionRecord.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import com.vivo.services.security.server.VivoPermissionService;

/* loaded from: classes.dex */
public class PermissionConfigDbHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "PermissionConfig.db";
    public static final int DATABASE_VERSION = 1;
    private static final String SQL_CREATE_CONFG_ENTRIES = "CREATE TABLE permissionConfig (_id INTEGER PRIMARY KEY,op INTEGER,result INTEGER,userid INTEGER)";
    private static final String SQL_DELETE_CONFIG_ENTRIES = "DROP TABLE IF EXISTS permissionConfig";
    private static PermissionConfigDbHelper mInstance = null;
    private static Object mLock = new Object();

    private PermissionConfigDbHelper(Context context) {
        super(context, DATABASE_NAME, (SQLiteDatabase.CursorFactory) null, 1);
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onCreate(SQLiteDatabase db) {
        VivoPermissionService.printfQuatitiesLog("create permission config db begin");
        db.beginTransaction();
        try {
            try {
                db.execSQL(SQL_CREATE_CONFG_ENTRIES);
                db.setTransactionSuccessful();
            } catch (Exception e) {
                VivoPermissionService.printfError("create permission config database throw exception, e: " + e);
            }
            VivoPermissionService.printfQuatitiesLog("create permission config db end");
        } finally {
            db.endTransaction();
        }
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        onCreate(db);
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        onUpgrade(db, oldVersion, newVersion);
    }

    public static PermissionConfigDbHelper getInstance(Context context) {
        PermissionConfigDbHelper permissionConfigDbHelper;
        synchronized (mLock) {
            if (mInstance == null) {
                mInstance = new PermissionConfigDbHelper(context);
            }
            permissionConfigDbHelper = mInstance;
        }
        return permissionConfigDbHelper;
    }
}
