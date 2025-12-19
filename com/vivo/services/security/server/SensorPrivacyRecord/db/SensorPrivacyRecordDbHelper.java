package com.vivo.services.security.server.SensorPrivacyRecord.db;

import android.content.Context;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import com.vivo.services.security.server.VivoPermissionService;

/* loaded from: classes.dex */
public class SensorPrivacyRecordDbHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "SensorPrivacyRecord.db";
    public static final int DATABASE_VERSION = 1;
    private static final String SQL_CREATE_ENTRIES = "CREATE TABLE SensorPrivacyRecord (_id INTEGER PRIMARY KEY,func TEXT,xenabled TEXT,mainenabled TEXT,userid INTEGER, UNDEFINED_1 TEXT, UNDEFINED_2 TEXT, UNDEFINED_3 INTEGER)";
    private static final String SQL_DELETE_ENTRIES = "DROP TABLE IF EXISTS SensorPrivacyRecord";
    private static SensorPrivacyRecordDbHelper mInstance = null;
    private static Object mLock = new Object();

    private SensorPrivacyRecordDbHelper(Context context) {
        super(context, DATABASE_NAME, (SQLiteDatabase.CursorFactory) null, 1);
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onCreate(SQLiteDatabase db) {
        VivoPermissionService.printfQuatitiesLog("create sensor privacy record db begin");
        db.beginTransaction();
        try {
            try {
                db.execSQL(SQL_CREATE_ENTRIES);
                db.setTransactionSuccessful();
            } catch (Exception e) {
                VivoPermissionService.printfError("create sensor privacy record database throw exception, e: " + e);
            }
            VivoPermissionService.printfQuatitiesLog("create sensor privacy record db end");
        } finally {
            db.endTransaction();
        }
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) throws SQLException {
        db.execSQL(SQL_DELETE_ENTRIES);
        onCreate(db);
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) throws SQLException {
        onUpgrade(db, oldVersion, newVersion);
    }

    public static SensorPrivacyRecordDbHelper getInstance(Context context) {
        SensorPrivacyRecordDbHelper sensorPrivacyRecordDbHelper;
        synchronized (mLock) {
            if (mInstance == null) {
                mInstance = new SensorPrivacyRecordDbHelper(context);
            }
            sensorPrivacyRecordDbHelper = mInstance;
        }
        return sensorPrivacyRecordDbHelper;
    }
}
