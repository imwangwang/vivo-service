package com.vivo.services.security.server.permissionRecord.database;

import android.content.Context;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import com.vivo.services.security.server.VivoPermissionService;

/* loaded from: classes.dex */
public class PermissionRecordDbHelper extends SQLiteOpenHelper {
    private static final int COUNT = 30000;
    public static final String DATABASE_NAME = "PermissionRecord.db";
    public static final int DATABASE_VERSION = 4;
    private static final String REMOVE_TRIGGER_SQL = "DROP TRIGGER trigger_delete;";
    private static final String SQL_CREATE_ENTRIES = "CREATE TABLE permissionRecord (_id INTEGER PRIMARY KEY,uid INTEGER,package TEXT,op INTEGER,result INTEGER, start_time INTEGER, end_time INTEGER, foreground INTEGER, UNDEFINED_1 TEXT, UNDEFINED_2 TEXT, UNDEFINED_3 TEXT, icon BOOLEAN, keyguard_locked BOOLEAN)";
    private static final String SQL_DELETE_ENTRIES = "DROP TABLE IF EXISTS permissionRecord";
    private static final String SQL_TRIGGER_SQL = "CREATE TRIGGER trigger_delete AFTER INSERT ON permissionRecord BEGIN DELETE FROM permissionRecord WHERE ( _id = ( SELECT _id FROM permissionRecord ORDER BY _id DESC LIMIT 1 OFFSET 30000 ) );  END;";
    private static PermissionRecordDbHelper mInstance = null;
    private static Object mLock = new Object();

    private PermissionRecordDbHelper(Context context) {
        super(context, DATABASE_NAME, (SQLiteDatabase.CursorFactory) null, 4);
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onCreate(SQLiteDatabase db) {
        VivoPermissionService.printfQuatitiesLog("create permission record db begin");
        db.beginTransaction();
        try {
            try {
                db.execSQL(SQL_CREATE_ENTRIES);
                db.execSQL(SQL_TRIGGER_SQL);
                db.setTransactionSuccessful();
            } catch (Exception e) {
                VivoPermissionService.printfError("create permission record database throw exception, e: " + e);
            }
            VivoPermissionService.printfQuatitiesLog("create permission record db end");
        } finally {
            db.endTransaction();
        }
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("Permission record db onUpgrade: start currentVersion : " + db.getVersion() + ", oldVersion=" + oldVersion + ", newVersion=" + newVersion);
        long startWhen = System.nanoTime();
        if (oldVersion < 2) {
            upgradeToVersion2(db);
            oldVersion = 2;
        }
        if (oldVersion < 3) {
            upgradeToVersion3(db);
            oldVersion = 3;
        }
        if (oldVersion < 4) {
            upgradeToVersion4(db);
            oldVersion = 4;
        }
        if (oldVersion != newVersion) {
            throw new IllegalStateException("error upgrading the database to version " + newVersion);
        }
        long endWhen = System.nanoTime();
        VivoPermissionService.printfQuatitiesLog("Permission record db onUpgrade: end " + ((endWhen - startWhen) / 1000000) + "ms");
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) throws SQLException {
        db.execSQL(SQL_DELETE_ENTRIES);
        onCreate(db);
    }

    private void upgradeToVersion2(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("Permission record db onUpgradeVersionTo2");
        try {
            if (!isColumnExist(db, "permissionRecord", "icon")) {
                VivoPermissionService.printfQuatitiesLog("Permission record db onUpgrade2 columns_add =ALTER TABLE permissionRecord ADD icon INTEGER NOT NULL DEFAULT true");
                db.execSQL("ALTER TABLE permissionRecord ADD icon INTEGER NOT NULL DEFAULT true");
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion3(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("Permission record db onUpgradeVersionTo3");
        try {
            db.execSQL(REMOVE_TRIGGER_SQL);
            db.execSQL(SQL_TRIGGER_SQL);
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion4(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("Permission record db onUpgradeVersionTo4");
        try {
            if (!isColumnExist(db, "permissionRecord", "keyguard_locked")) {
                VivoPermissionService.printfQuatitiesLog("Permission record db onUpgrade4 columns_add =ALTER TABLE permissionRecord ADD keyguard_locked BOOLEAN NOT NULL DEFAULT false");
                db.execSQL("ALTER TABLE permissionRecord ADD keyguard_locked BOOLEAN NOT NULL DEFAULT false");
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private boolean isColumnExist(SQLiteDatabase db, String table, String column) {
        Cursor cursor;
        if (column == null || column.length() <= 0 || db == null || table == null || table.length() <= 0) {
            return false;
        }
        boolean exist = false;
        Cursor cursor2 = null;
        try {
            cursor = db.query(table, new String[]{column}, null, null, null, null, null);
        } catch (Exception e) {
            cursor = null;
            if (0 != 0) {
            }
        } catch (Throwable th) {
            if (0 != 0) {
                cursor2.close();
            }
            throw th;
        }
        if (cursor != null) {
            exist = true;
            cursor.close();
        }
        VivoPermissionService.printfQuatitiesLog("isColumnExist: exist = " + exist + ", cursor = " + cursor + ", table = " + table + ", column = " + column);
        return exist;
    }

    public static PermissionRecordDbHelper getInstance(Context context) {
        PermissionRecordDbHelper permissionRecordDbHelper;
        synchronized (mLock) {
            if (mInstance == null) {
                mInstance = new PermissionRecordDbHelper(context);
            }
            permissionRecordDbHelper = mInstance;
        }
        return permissionRecordDbHelper;
    }
}
