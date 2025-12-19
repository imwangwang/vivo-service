package com.vivo.services.security.server.SensorPrivacyRecord.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import com.vivo.services.security.server.VivoPermissionService;

/* loaded from: classes.dex */
public class SensorPrivacyRecordDatabase {
    private SQLiteOpenHelper helper;

    public SensorPrivacyRecordDatabase(Context context) {
        this.helper = null;
        this.helper = SensorPrivacyRecordDbHelper.getInstance(context);
    }

    public void setXspacePrivacy(String func, String enable, int userId) {
        VivoPermissionService.printfQuatitiesLog("begin to save xspace");
        SQLiteDatabase writeDb = this.helper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(SensorPrivacyRecordEntry.COLUMN_XENABLED, enable);
        long rowId = writeDb.update(SensorPrivacyRecordEntry.TABLE_NAME, values, "func = ? and userid = ?", new String[]{func, String.valueOf(userId)});
        if (rowId < 0) {
            VivoPermissionService.printfError("update xspace failed");
        } else {
            VivoPermissionService.printfQuatitiesLog("update xspace success");
        }
    }

    public void setMainSpacePrivacy(String func, String enable, int userId) {
        VivoPermissionService.printfQuatitiesLog("begin to save mainspace");
        SQLiteDatabase writeDb = this.helper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(SensorPrivacyRecordEntry.COLUMN_MAINENABLED, enable);
        long rowId = writeDb.update(SensorPrivacyRecordEntry.TABLE_NAME, values, "func = ? and userid = ?", new String[]{func, String.valueOf(userId)});
        if (rowId < 0) {
            VivoPermissionService.printfError("update mainspace failed");
        } else {
            VivoPermissionService.printfQuatitiesLog("update mainspace success");
        }
    }

    public void setUserSensorPrivacy(int userId) {
        SQLiteDatabase readDb = this.helper.getReadableDatabase();
        StringBuffer querySql = new StringBuffer();
        querySql.append("select * from ").append(SensorPrivacyRecordEntry.TABLE_NAME).append(" where ").append(SensorPrivacyRecordEntry.COLUMN_USERID).append(" = ?");
        Cursor cursor = readDb.rawQuery(querySql.toString(), new String[]{Integer.toString(userId)});
        if (!cursor.moveToFirst()) {
            VivoPermissionService.printfQuatitiesLog("begin to save User Sensor Privacy");
            SQLiteDatabase writeCameraDb = this.helper.getWritableDatabase();
            ContentValues valuesCamera = new ContentValues();
            valuesCamera.put(SensorPrivacyRecordEntry.COLUMN_XENABLED, "true");
            valuesCamera.put(SensorPrivacyRecordEntry.COLUMN_MAINENABLED, "true");
            valuesCamera.put(SensorPrivacyRecordEntry.COLUMN_FUNC, "camera");
            valuesCamera.put(SensorPrivacyRecordEntry.COLUMN_USERID, Integer.valueOf(userId));
            long rowCameraId = writeCameraDb.insert(SensorPrivacyRecordEntry.TABLE_NAME, null, valuesCamera);
            if (rowCameraId < 0) {
                VivoPermissionService.printfError("setDefault camera failed");
            } else {
                VivoPermissionService.printfQuatitiesLog("setDefault camera success");
            }
            ContentValues valuesAudio = new ContentValues();
            SQLiteDatabase writeAudioDb = this.helper.getWritableDatabase();
            valuesAudio.put(SensorPrivacyRecordEntry.COLUMN_XENABLED, "true");
            valuesAudio.put(SensorPrivacyRecordEntry.COLUMN_MAINENABLED, "true");
            valuesAudio.put(SensorPrivacyRecordEntry.COLUMN_FUNC, "audio");
            valuesAudio.put(SensorPrivacyRecordEntry.COLUMN_USERID, Integer.valueOf(userId));
            long rowAudioId = writeAudioDb.insert(SensorPrivacyRecordEntry.TABLE_NAME, null, valuesAudio);
            if (rowAudioId < 0) {
                VivoPermissionService.printfError("setDefault audio failed");
            } else {
                VivoPermissionService.printfQuatitiesLog("setDefault audio success");
            }
            ContentValues valuesLocation = new ContentValues();
            SQLiteDatabase writeLocationDb = this.helper.getWritableDatabase();
            valuesLocation.put(SensorPrivacyRecordEntry.COLUMN_XENABLED, "true");
            valuesLocation.put(SensorPrivacyRecordEntry.COLUMN_MAINENABLED, "true");
            valuesLocation.put(SensorPrivacyRecordEntry.COLUMN_FUNC, "location");
            valuesLocation.put(SensorPrivacyRecordEntry.COLUMN_USERID, Integer.valueOf(userId));
            long rowLocationId = writeLocationDb.insert(SensorPrivacyRecordEntry.TABLE_NAME, null, valuesLocation);
            if (rowLocationId < 0) {
                VivoPermissionService.printfError("setDefault location failed");
            } else {
                VivoPermissionService.printfQuatitiesLog("setDefault location success");
            }
        }
        if (!cursor.isClosed()) {
            cursor.close();
        }
    }

    public void removeUserSensorPrivacy(int userId) {
        SQLiteDatabase writeDb = this.helper.getWritableDatabase();
        StringBuffer deleteSql = new StringBuffer();
        deleteSql.append(SensorPrivacyRecordEntry.COLUMN_USERID).append(" = '").append(userId).append("'");
        int result = writeDb.delete(SensorPrivacyRecordEntry.TABLE_NAME, deleteSql.toString(), null);
        if (result < 0) {
            VivoPermissionService.printfError("delete info failed");
        } else {
            VivoPermissionService.printfQuatitiesLog("delete info success");
        }
    }

    SQLiteDatabase getReadDatabase() {
        return this.helper.getReadableDatabase();
    }

    public boolean isXspaceSensorPrivacyEnabled(String func, int userId) {
        StringBuffer querySql = new StringBuffer();
        SQLiteDatabase readDb = this.helper.getReadableDatabase();
        boolean enabled = true;
        querySql.append("select * from ").append(SensorPrivacyRecordEntry.TABLE_NAME).append(" where ").append(SensorPrivacyRecordEntry.COLUMN_FUNC).append(" = ?").append(" and ").append(SensorPrivacyRecordEntry.COLUMN_USERID).append(" = ?");
        Cursor cursor = readDb.rawQuery(querySql.toString(), new String[]{func, Integer.toString(userId)});
        while (cursor.moveToNext()) {
            int xIndex = cursor.getColumnIndex(SensorPrivacyRecordEntry.COLUMN_XENABLED);
            int testdex = cursor.getColumnIndex("_id");
            cursor.getInt(testdex);
            int testFunc = cursor.getColumnIndex(SensorPrivacyRecordEntry.COLUMN_FUNC);
            cursor.getString(testFunc);
            String xEnabled = cursor.getString(xIndex);
            enabled = xEnabled.equals("true");
        }
        if (!cursor.isClosed()) {
            cursor.close();
        }
        return enabled;
    }

    public boolean isMainSpaceSensorPrivacyEnabled(String func, int userId) {
        StringBuffer querySql = new StringBuffer();
        SQLiteDatabase readDb = this.helper.getReadableDatabase();
        boolean enabled = true;
        querySql.append("select * from ").append(SensorPrivacyRecordEntry.TABLE_NAME).append(" where ").append(SensorPrivacyRecordEntry.COLUMN_FUNC).append(" = ?").append(" and ").append(SensorPrivacyRecordEntry.COLUMN_USERID).append(" = ?");
        Cursor cursor = readDb.rawQuery(querySql.toString(), new String[]{func, Integer.toString(userId)});
        while (cursor.moveToNext()) {
            int mainIndex = cursor.getColumnIndex(SensorPrivacyRecordEntry.COLUMN_MAINENABLED);
            String mainEnabled = cursor.getString(mainIndex);
            enabled = mainEnabled.equals("true");
        }
        if (!cursor.isClosed()) {
            cursor.close();
        }
        return enabled;
    }
}
