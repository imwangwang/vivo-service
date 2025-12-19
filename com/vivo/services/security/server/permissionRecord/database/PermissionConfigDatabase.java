package com.vivo.services.security.server.permissionRecord.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import com.vivo.services.proxy.ProxyConfigs;
import com.vivo.services.security.server.SensorPrivacyRecord.db.SensorPrivacyRecordEntry;
import com.vivo.services.security.server.VivoPermissionService;
import java.util.HashMap;
import java.util.Iterator;

/* loaded from: classes.dex */
public class PermissionConfigDatabase {
    private SQLiteOpenHelper helper;

    public PermissionConfigDatabase(Context context) {
        this.helper = null;
        this.helper = PermissionConfigDbHelper.getInstance(context);
    }

    public void setUserPermissionConfig(int userId) {
        SQLiteDatabase readDb = this.helper.getReadableDatabase();
        StringBuffer querySql = new StringBuffer();
        querySql.append("select * from ").append("permissionConfig").append(" where ").append(SensorPrivacyRecordEntry.COLUMN_USERID).append(" = ?");
        Cursor cursor = readDb.rawQuery(querySql.toString(), new String[]{Integer.toString(userId)});
        VivoPermissionService.printfQuatitiesLog("begin to save User Permission Config");
        try {
            try {
                if (!cursor.moveToFirst()) {
                    SQLiteDatabase writeCameraDb = this.helper.getWritableDatabase();
                    ContentValues values = new ContentValues();
                    Iterator<Integer> it = PermissionConfigType.PERMISSION_RECORD_CONFIGS.iterator();
                    while (it.hasNext()) {
                        int PERMISSION_RECORD_CONFIG = it.next().intValue();
                        values.clear();
                        values.put(ProxyConfigs.CONFIG_OP_KEY, Integer.valueOf(PERMISSION_RECORD_CONFIG));
                        values.put("result", (Integer) 0);
                        values.put(SensorPrivacyRecordEntry.COLUMN_USERID, Integer.valueOf(userId));
                        long rowCameraId = writeCameraDb.insert("permissionConfig", null, values);
                        if (rowCameraId < 0) {
                            VivoPermissionService.printfQuatitiesLog("setDefault permission config failed");
                        } else {
                            VivoPermissionService.printfError("setDefault permission config success");
                        }
                    }
                }
                if (cursor.isClosed()) {
                    return;
                }
            } catch (Exception e) {
                VivoPermissionService.printfError("save User Permission Config error " + e);
                if (cursor.isClosed()) {
                    return;
                }
            }
            cursor.close();
        } catch (Throwable th) {
            if (!cursor.isClosed()) {
                cursor.close();
            }
            throw th;
        }
    }

    public void removeUserPermissionConfig(int userId) {
        SQLiteDatabase writeDb = this.helper.getWritableDatabase();
        StringBuffer deleteSql = new StringBuffer();
        deleteSql.append(SensorPrivacyRecordEntry.COLUMN_USERID).append(" = '").append(userId).append("'");
        int result = writeDb.delete("permissionConfig", deleteSql.toString(), null);
        if (result < 0) {
            VivoPermissionService.printfError("delete info failed");
        } else {
            VivoPermissionService.printfQuatitiesLog("delete info success");
        }
    }

    public void savePermissionConfig(int op, int result, int userId) {
        VivoPermissionService.printfQuatitiesLog("begin to save Permission Config");
        SQLiteDatabase writeDb = this.helper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("result", Integer.valueOf(result));
        long rowId = writeDb.update("permissionConfig", values, "op = ? and userid = ?", new String[]{Integer.toString(op), Integer.toString(userId)});
        if (rowId < 0) {
            VivoPermissionService.printfError("update PermissionConfig failed");
        } else {
            VivoPermissionService.printfQuatitiesLog("update PermissionConfig success");
        }
    }

    public HashMap<Integer, Integer> getUserPermissionConfig(int userId) {
        VivoPermissionService.printfQuatitiesLog("begin to getUserPermissionConfig");
        StringBuffer querySql = new StringBuffer();
        HashMap<Integer, Integer> permissionConfigMap = new HashMap<>();
        SQLiteDatabase readDb = this.helper.getReadableDatabase();
        querySql.append("select * from ").append("permissionConfig").append(" where ").append(SensorPrivacyRecordEntry.COLUMN_USERID).append(" = ?");
        Cursor cursor = readDb.rawQuery(querySql.toString(), new String[]{Integer.toString(userId)});
        while (cursor.moveToNext()) {
            try {
                try {
                    int opIndex = cursor.getColumnIndex(ProxyConfigs.CONFIG_OP_KEY);
                    int resultIndex = cursor.getColumnIndex("result");
                    int op = cursor.getInt(opIndex);
                    int result = cursor.getInt(resultIndex);
                    permissionConfigMap.put(Integer.valueOf(op), Integer.valueOf(result));
                } catch (Exception e) {
                    VivoPermissionService.printfError("get User Permission Config error " + e);
                    if (!cursor.isClosed()) {
                    }
                }
            } finally {
                if (!cursor.isClosed()) {
                    cursor.close();
                }
            }
        }
        return permissionConfigMap;
    }
}
