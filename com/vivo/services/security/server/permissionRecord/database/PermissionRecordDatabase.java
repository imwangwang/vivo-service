package com.vivo.services.security.server.permissionRecord.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Binder;
import android.os.FtBuild;
import android.os.UserHandle;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.proxy.ProxyConfigs;
import com.vivo.services.security.client.permissionRecord.PermissionRecordInfo;
import com.vivo.services.security.server.SensorPrivacyRecord.db.SensorPrivacyRecordEntry;
import com.vivo.services.security.server.VivoPermissionService;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes.dex */
public class PermissionRecordDatabase {
    private SQLiteOpenHelper helper;

    public PermissionRecordDatabase(Context context) {
        this.helper = null;
        this.helper = PermissionRecordDbHelper.getInstance(context);
    }

    void save(PermissionRecordInfo info) {
        VivoPermissionService.printfQuatitiesLog("begin to save info");
        SQLiteDatabase writeDb = this.helper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("uid", Integer.valueOf(info.getUid()));
        values.put("package", info.getPackageName());
        values.put(ProxyConfigs.CONFIG_OP_KEY, Integer.valueOf(info.getOp()));
        values.put("result", Integer.valueOf(info.getResult()));
        values.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME, Long.valueOf(info.getStartTime()));
        values.put(SensorPrivacyRecordEntry.COLUMN_NAME_UNDEDFINED1, Integer.valueOf(info.getTimes()));
        values.put(SensorPrivacyRecordEntry.COLUMN_NAME_UNDEDFINED2, Integer.valueOf(info.getUserId()));
        values.put("foreground", Integer.valueOf(info.getUidState()));
        values.put(SensorPrivacyRecordEntry.COLUMN_NAME_UNDEDFINED3, Integer.valueOf(info.getVivoPermissionId()));
        values.put("icon", Boolean.valueOf(info.checkHaveIcon()));
        values.put("keyguard_locked", Boolean.valueOf(info.isKeyguardLocked()));
        long rowId = writeDb.insert("permissionRecord", null, values);
        if (rowId < 0) {
            VivoPermissionService.printfError("save info failed uid: " + info.getUid() + ", packageName: " + info.getPackageName() + ", op: " + info.getOp());
        } else {
            VivoPermissionService.printfQuatitiesLog("save info success");
        }
    }

    int delete(int uid) {
        VivoPermissionService.printfDebug("begin to delete info for uid: " + uid);
        SQLiteDatabase writeDb = this.helper.getWritableDatabase();
        StringBuffer deleteSql = new StringBuffer();
        deleteSql.append("uid").append(" = '").append(uid).append("'");
        int result = writeDb.delete("permissionRecord", deleteSql.toString(), null);
        if (result < 0) {
            VivoPermissionService.printfError("delete info failed");
        } else {
            VivoPermissionService.printfDebug("delete info success");
        }
        return result;
    }

    void deleteRecord(int op, String packageName, int userId) {
        SQLiteDatabase writeDb = this.helper.getWritableDatabase();
        StringBuffer deleteSql = new StringBuffer();
        if (op == -1 && packageName == null) {
            return;
        }
        if (packageName != null) {
            if (op != -1) {
                deleteSql.append("package").append(" = '").append(packageName).append("' and ").append(SensorPrivacyRecordEntry.COLUMN_NAME_UNDEDFINED2).append(" = '").append(userId).append("' and ").append(ProxyConfigs.CONFIG_OP_KEY).append(" = '").append(op).append("'");
            } else {
                deleteSql.append("package").append(" = '").append(packageName).append("' and ").append(SensorPrivacyRecordEntry.COLUMN_NAME_UNDEDFINED2).append(" = '").append(userId).append("'");
            }
        } else {
            deleteSql.append(ProxyConfigs.CONFIG_OP_KEY).append(" = '").append(op).append("' and ").append(SensorPrivacyRecordEntry.COLUMN_NAME_UNDEDFINED2).append(" = '").append(userId).append("'");
        }
        int result = writeDb.delete("permissionRecord", deleteSql.toString(), null);
        if (result < 0) {
            VivoPermissionService.printfError("delete info failed");
        } else {
            VivoPermissionService.printfDebug("delete info success");
        }
    }

    int delete(String packageName) {
        VivoPermissionService.printfDebug("begin to delete");
        SQLiteDatabase writeDb = this.helper.getWritableDatabase();
        StringBuffer deleteSql = new StringBuffer();
        deleteSql.append("package").append(" = '").append(packageName).append("'");
        int result = writeDb.delete("permissionRecord", deleteSql.toString(), null);
        if (result < 0) {
            VivoPermissionService.printfError("delete info failed");
        } else {
            VivoPermissionService.printfDebug("delete info success");
        }
        return result;
    }

    int deleteForOldData() {
        VivoPermissionService.printfDebug("begin to delete old data");
        SQLiteDatabase writeDb = this.helper.getWritableDatabase();
        StringBuffer deleteSql = new StringBuffer();
        if (!FtBuild.isOverSeas()) {
            deleteSql.append("date(").append(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME).append("/1000").append(",'unixepoch'").append(")").append(" < date('now','-30 day')");
        } else {
            deleteSql.append("date(").append(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME).append("/1000").append(",'unixepoch'").append(")").append(" < date('now','-7 day')");
        }
        int result = writeDb.delete("permissionRecord", deleteSql.toString(), null);
        if (result < 0) {
            VivoPermissionService.printfError("delete info failed");
        } else {
            VivoPermissionService.printfDebug("delete info success");
        }
        return result;
    }

    List<PermissionRecordInfo> queryByUid(int uid, String pkgName, long startTime, int limit, int offset) {
        ArrayList<PermissionRecordInfo> recordInfos = null;
        StringBuffer querySql = new StringBuffer();
        SQLiteDatabase readDb = this.helper.getReadableDatabase();
        int userId = UserHandle.getUserId(uid);
        querySql.append("select * from ").append("permissionRecord").append(" where ").append(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME).append(" < ?").append(" and ").append("uid").append(" = ?").append(" and ").append("package").append(" = ?").append(" and ").append(SensorPrivacyRecordEntry.COLUMN_NAME_UNDEDFINED2).append(" = ?").append(" order by ").append("_id").append(" desc").append(" limit " + limit).append(" offset ").append(offset);
        Cursor cursor = readDb.rawQuery(querySql.toString(), new String[]{Long.toString(startTime), Integer.toString(uid), pkgName, Integer.toString(userId)});
        if (cursor.moveToFirst()) {
            ArrayList<PermissionRecordInfo> recordInfos2 = new ArrayList<>();
            do {
                PermissionRecordInfo recordInfo = parseCursor(cursor);
                recordInfos2.add(recordInfo);
            } while (cursor.moveToNext());
            recordInfos = recordInfos2;
        }
        if (!cursor.isClosed()) {
            cursor.close();
        }
        if (recordInfos == null) {
            ArrayList<PermissionRecordInfo> recordInfos3 = new ArrayList<>(0);
            return recordInfos3;
        }
        return recordInfos;
    }

    SQLiteDatabase getReadDatabase() {
        return this.helper.getReadableDatabase();
    }

    List<PermissionRecordInfo> queryLimit(long startTime, int limit, int offset) {
        ArrayList<PermissionRecordInfo> recordInfos = null;
        StringBuffer querySql = new StringBuffer();
        SQLiteDatabase readDb = this.helper.getReadableDatabase();
        int userId = UserHandle.getUserId(Binder.getCallingUid());
        querySql.append("select * from ").append("permissionRecord").append(" where ").append(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME).append(" < ?").append(" and ").append(SensorPrivacyRecordEntry.COLUMN_NAME_UNDEDFINED2).append(" = ?").append(" order by ").append("_id").append(" desc").append(" limit " + limit).append(" offset ").append(offset);
        Cursor cursor = readDb.rawQuery(querySql.toString(), new String[]{Long.toString(startTime), Integer.toString(userId)});
        if (cursor.moveToFirst()) {
            ArrayList<PermissionRecordInfo> recordInfos2 = new ArrayList<>();
            do {
                PermissionRecordInfo recordInfo = parseCursor(cursor);
                recordInfos2.add(recordInfo);
            } while (cursor.moveToNext());
            recordInfos = recordInfos2;
        }
        if (!cursor.isClosed()) {
            cursor.close();
        }
        if (recordInfos == null) {
            ArrayList<PermissionRecordInfo> recordInfos3 = new ArrayList<>(0);
            return recordInfos3;
        }
        return recordInfos;
    }

    List<PermissionRecordInfo> queryByOps(int[] ops, long startTime, int limit, int offset) {
        ArrayList<PermissionRecordInfo> recordInfos = null;
        StringBuffer querySql = new StringBuffer();
        SQLiteDatabase readDb = this.helper.getReadableDatabase();
        String strOp = "(";
        for (int i : ops) {
            strOp = strOp + "'" + i + "',";
        }
        int idx = strOp.lastIndexOf(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        String str1 = strOp.substring(0, idx);
        String str2 = strOp.substring(idx + 1, strOp.length());
        String strOp2 = str1 + str2 + ")";
        querySql.append("select * from ").append("permissionRecord").append(" where ").append(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME).append(" < ?").append(" and ").append(ProxyConfigs.CONFIG_OP_KEY).append(" in ").append(strOp2).append(" order by ").append("_id").append(" desc").append(" limit " + limit).append(" offset ").append(offset);
        Cursor cursor = readDb.rawQuery(querySql.toString(), new String[]{Long.toString(startTime)});
        if (cursor.moveToFirst()) {
            ArrayList<PermissionRecordInfo> recordInfos2 = new ArrayList<>();
            do {
                PermissionRecordInfo recordInfo = parseCursor(cursor);
                recordInfos2.add(recordInfo);
            } while (cursor.moveToNext());
            recordInfos = recordInfos2;
        }
        if (!cursor.isClosed()) {
            cursor.close();
        }
        if (recordInfos == null) {
            ArrayList<PermissionRecordInfo> recordInfos3 = new ArrayList<>(0);
            return recordInfos3;
        }
        return recordInfos;
    }

    private PermissionRecordInfo parseCursor(Cursor cursor) {
        PermissionRecordInfo recordInfo = new PermissionRecordInfo();
        int uidIndex = cursor.getColumnIndex("uid");
        int pkgIndex = cursor.getColumnIndex("package");
        int opIndex = cursor.getColumnIndex(ProxyConfigs.CONFIG_OP_KEY);
        int resultIndex = cursor.getColumnIndex("result");
        int startTimeIndex = cursor.getColumnIndex(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME);
        int timesIndex = cursor.getColumnIndex(SensorPrivacyRecordEntry.COLUMN_NAME_UNDEDFINED1);
        int uid = cursor.getInt(uidIndex);
        recordInfo.setUid(uid);
        String name = cursor.getString(pkgIndex);
        recordInfo.setPackageName(name);
        int op = cursor.getInt(opIndex);
        recordInfo.setOp(op);
        int result = cursor.getInt(resultIndex);
        recordInfo.setResult(result);
        long startTime = cursor.getLong(startTimeIndex);
        recordInfo.setStartTime(startTime);
        int times = cursor.getInt(timesIndex);
        recordInfo.setTimes(times);
        return recordInfo;
    }

    int countByUid(int uid, String pkgName, long startTime) {
        StringBuffer querySql = new StringBuffer();
        SQLiteDatabase readDb = this.helper.getReadableDatabase();
        int userId = UserHandle.getUserId(Binder.getCallingUid());
        querySql.append("select count(").append("_id").append(")").append(" from ").append("permissionRecord").append(" where ").append("uid").append(" = ?").append(" and ").append("package").append(" = ?").append(" and ").append(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME).append(" < ?").append(" and ").append(SensorPrivacyRecordEntry.COLUMN_NAME_UNDEDFINED2).append(" = ?");
        Cursor cursor = readDb.rawQuery(querySql.toString(), new String[]{Integer.toString(uid), pkgName, Long.toString(startTime), Integer.toString(userId)});
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        if (!cursor.isClosed()) {
            cursor.close();
        }
        return count;
    }
}
