package com.vivo.services.security.server.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.provider.Settings;
import com.vivo.services.security.client.VivoPermissionInfo;
import com.vivo.services.security.client.VivoPermissionType;
import com.vivo.services.security.server.VivoPermissionService;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/* loaded from: classes.dex */
public class VivoPermissionDataBase extends ASecurityDataBase<VivoPermissionInfo> {
    public static final int GET_DENIED = 2;
    public static final int GET_GRANTED = 4;
    public static final int GET_MASK = 15;
    public static final int GET_UNKNOWN = 1;
    public static final int GET_WARNING = 8;
    private static final String UPDATE_DATABASE_DATA = "update_database_data";
    private Set<Integer> mNotColumnExist;

    public VivoPermissionDataBase(Context context, int userId) {
        super(context, userId);
        this.mNotColumnExist = ConcurrentHashMap.newKeySet();
        init(userId);
    }

    private void init(int userId) {
        SQLiteDatabase localSQLiteDatabase = this.mDBHelper.getWritableDatabase();
        if (localSQLiteDatabase == null) {
            return;
        }
        for (int index = 0; index < 51; index++) {
            if (VivoPermissionType.getVPType(index).getVPTypeId() != VivoPermissionType.LAST.getVPTypeId()) {
                VivoSecurityDBHelper vivoSecurityDBHelper = this.mDBHelper;
                VivoSecurityDBHelper vivoSecurityDBHelper2 = this.mDBHelper;
                if (!vivoSecurityDBHelper.isColumnExist(localSQLiteDatabase, VivoSecurityDBHelper.TABLE_PERMISSION, VivoPermissionType.getVPType(index).toString())) {
                    this.mNotColumnExist.add(Integer.valueOf(index));
                }
            }
        }
        int state = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), UPDATE_DATABASE_DATA, 0, userId);
        if (state == 0) {
            this.mDBHelper.upgradeNewBlankPermission(localSQLiteDatabase);
            Settings.Secure.putIntForUser(this.mContext.getContentResolver(), UPDATE_DATABASE_DATA, 1, userId);
        }
        if (state == 1) {
            this.mDBHelper.upgradeClipboardPermission(localSQLiteDatabase);
            Settings.Secure.putIntForUser(this.mContext.getContentResolver(), UPDATE_DATABASE_DATA, 2, userId);
        }
    }

    @Override // com.vivo.services.security.server.db.ICursorDataExtractor
    public VivoPermissionInfo extractData(SQLiteDatabase sqlDatabase, Cursor cursor) {
        int columnIndex;
        int columnIndex2;
        String packageName = cursor.getString(cursor.getColumnIndex(VivoSecurityDBHelper.ATTR_PACKAGE));
        VivoPermissionInfo vpi = new VivoPermissionInfo(packageName);
        int columnIndex3 = cursor.getColumnIndex(VivoSecurityDBHelper.ATTR_IS_WHITELIST);
        if (columnIndex3 != -1) {
            int value = cursor.getInt(columnIndex3);
            vpi.setWhiteListApp(value == 1);
        }
        int columnIndex4 = cursor.getColumnIndex(VivoSecurityDBHelper.ATTR_IS_BLACKLIST);
        if (columnIndex4 != -1) {
            int value2 = cursor.getInt(columnIndex4);
            vpi.setBlackListApp(value2 == 1);
        }
        for (int index = 0; index < 51; index++) {
            if (VivoPermissionType.getVPType(index).getVPTypeId() != VivoPermissionType.LAST.getVPTypeId() && (columnIndex2 = cursor.getColumnIndex(VivoPermissionType.getVPType(index).toString())) != -1) {
                int value3 = cursor.getInt(columnIndex2);
                vpi.setAllPermission(index, value3);
            }
        }
        for (int ftimeIndex = 0; ftimeIndex < 51; ftimeIndex++) {
            if (VivoPermissionType.getVPType(ftimeIndex).getVPTypeId() != VivoPermissionType.LAST.getVPTypeId() && (columnIndex = cursor.getColumnIndex("FTime" + VivoPermissionType.getVPType(ftimeIndex).toString())) != -1) {
                int value4 = cursor.getInt(columnIndex);
                vpi.setAllPermissionBackup(ftimeIndex, value4);
            }
        }
        int columnIndex5 = cursor.getColumnIndex(VivoSecurityDBHelper.ATTR_IS_CONFIGURED);
        if (columnIndex5 != -1) {
            int value5 = cursor.getInt(columnIndex5);
            vpi.setConfigured(value5 == 1);
        }
        return vpi;
    }

    public void batchSave(List<VivoPermissionInfo> paramList) {
        if (isNull(paramList)) {
            return;
        }
        SQLiteDatabase localSQLiteDatabase = this.mDBHelper.getWritableDatabase();
        localSQLiteDatabase.beginTransaction();
        try {
            for (VivoPermissionInfo localUser : paramList) {
                save(localSQLiteDatabase, localUser);
            }
            localSQLiteDatabase.setTransactionSuccessful();
        } finally {
            localSQLiteDatabase.endTransaction();
        }
    }

    public int delete(String pkg) {
        if (pkg == null || pkg.length() == 0) {
            return -1;
        }
        StringBuffer deleteSql = new StringBuffer();
        deleteSql.append(VivoSecurityDBHelper.ATTR_PACKAGE).append(" = '").append(pkg).append("'");
        SQLiteDatabase localSQLiteDatabase = this.mDBHelper.getWritableDatabase();
        int result = localSQLiteDatabase.delete(VivoSecurityDBHelper.TABLE_PERMISSION, deleteSql.toString(), null);
        return result;
    }

    public int delete(VivoPermissionInfo vpi) {
        if (vpi == null) {
            return -1;
        }
        return delete(vpi.getPackageName());
    }

    protected VivoPermissionInfo findById(SQLiteDatabase sd, String pkg) {
        StringBuffer findSql = new StringBuffer();
        findSql.append("select * from ");
        findSql.append(VivoSecurityDBHelper.TABLE_PERMISSION);
        findSql.append(" where ");
        findSql.append(VivoSecurityDBHelper.ATTR_PACKAGE).append(" = '").append(pkg).append("'");
        return query(sd, findSql.toString());
    }

    public VivoPermissionInfo findById(String pkg) {
        if (pkg == null || pkg.length() == 0) {
            return null;
        }
        SQLiteDatabase localSQLiteDatabase = this.mDBHelper.getWritableDatabase();
        return findById(localSQLiteDatabase, pkg);
    }

    public List<VivoPermissionInfo> findVPIsByWhiteList(boolean z) {
        StringBuffer stringBuffer = new StringBuffer();
        stringBuffer.append("select * from ");
        stringBuffer.append(VivoSecurityDBHelper.TABLE_PERMISSION);
        stringBuffer.append(" where ");
        stringBuffer.append(VivoSecurityDBHelper.ATTR_IS_WHITELIST).append(" = ").append(z ? 1 : 0);
        return find(stringBuffer.toString());
    }

    public List<VivoPermissionInfo> findVPIsByBlackList(boolean z) {
        StringBuffer stringBuffer = new StringBuffer();
        stringBuffer.append("select * from ");
        stringBuffer.append(VivoSecurityDBHelper.TABLE_PERMISSION);
        stringBuffer.append(" where ");
        stringBuffer.append(VivoSecurityDBHelper.ATTR_IS_BLACKLIST).append(" = ").append(z ? 1 : 0);
        return find(stringBuffer.toString());
    }

    public List<VivoPermissionInfo> findAllVPIs() {
        StringBuffer findSql = new StringBuffer();
        findSql.append("select * from ");
        findSql.append(VivoSecurityDBHelper.TABLE_PERMISSION);
        String sql = findSql.toString();
        VivoPermissionService.printfQuatitiesLog("findAllVPIs:sql=" + sql);
        return find(sql);
    }

    protected void save(SQLiteDatabase paramSQLiteDatabase, VivoPermissionInfo vpi) {
        if (vpi == null) {
            return;
        }
        ContentValues localContentValues = new ContentValues();
        localContentValues.put(VivoSecurityDBHelper.ATTR_PACKAGE, vpi.getPackageName());
        localContentValues.put(VivoSecurityDBHelper.ATTR_IS_WHITELIST, Boolean.valueOf(vpi.isWhiteListApp()));
        localContentValues.put(VivoSecurityDBHelper.ATTR_IS_BLACKLIST, Boolean.valueOf(vpi.isBlackListApp()));
        for (int index = 0; index < 51; index++) {
            if (VivoPermissionType.getVPType(index).getVPTypeId() != VivoPermissionType.LAST.getVPTypeId() && !this.mNotColumnExist.contains(Integer.valueOf(index))) {
                localContentValues.put(VivoPermissionType.getVPType(index).toString(), Integer.valueOf(vpi.getAllPermission(index)));
            }
        }
        for (int ftimeIndex = 0; ftimeIndex < 51; ftimeIndex++) {
            if (VivoPermissionType.getVPType(ftimeIndex).getVPTypeId() != VivoPermissionType.LAST.getVPTypeId() && !this.mNotColumnExist.contains(Integer.valueOf(ftimeIndex))) {
                localContentValues.put("FTime" + VivoPermissionType.getVPType(ftimeIndex).toString(), Integer.valueOf(vpi.getAllPermissionBackup(ftimeIndex)));
            }
        }
        VivoSecurityDBHelper vivoSecurityDBHelper = this.mDBHelper;
        VivoSecurityDBHelper vivoSecurityDBHelper2 = this.mDBHelper;
        if (vivoSecurityDBHelper.isColumnExist(paramSQLiteDatabase, VivoSecurityDBHelper.TABLE_PERMISSION, "MONITOR_CALL")) {
            localContentValues.put("MONITOR_CALL", (Integer) 0);
        }
        VivoSecurityDBHelper vivoSecurityDBHelper3 = this.mDBHelper;
        VivoSecurityDBHelper vivoSecurityDBHelper4 = this.mDBHelper;
        if (vivoSecurityDBHelper3.isColumnExist(paramSQLiteDatabase, VivoSecurityDBHelper.TABLE_PERMISSION, "FTimeMONITOR_CALL")) {
            localContentValues.put("FTimeMONITOR_CALL", (Integer) 0);
        }
        localContentValues.put(VivoSecurityDBHelper.ATTR_IS_CONFIGURED, Boolean.valueOf(vpi.isConfigured()));
        paramSQLiteDatabase.replace(VivoSecurityDBHelper.TABLE_PERMISSION, null, localContentValues);
    }

    public void save(VivoPermissionInfo vpi) {
        if (vpi == null) {
            return;
        }
        SQLiteDatabase localSQLiteDatabase = this.mDBHelper.getWritableDatabase();
        save(localSQLiteDatabase, vpi);
    }

    public void save(String packageName, int permTypeId, int result) {
        if (packageName == null || packageName.length() == 0 || VivoPermissionType.getVPType(permTypeId).getVPTypeId() == VivoPermissionType.LAST.getVPTypeId()) {
            return;
        }
        SQLiteDatabase localSQLiteDatabase = this.mDBHelper.getWritableDatabase();
        ContentValues localContentValues = new ContentValues();
        localContentValues.put(VivoSecurityDBHelper.ATTR_PACKAGE, packageName);
        if (this.mNotColumnExist.contains(Integer.valueOf(VivoPermissionType.getVPType(permTypeId).getVPTypeId()))) {
            return;
        }
        localContentValues.put(VivoPermissionType.getVPType(permTypeId).toString(), Integer.valueOf(result));
        localSQLiteDatabase.replace(VivoSecurityDBHelper.TABLE_PERMISSION, null, localContentValues);
    }

    public void save(String packageName, boolean isWhiteList, boolean isBlackList) {
        if (packageName == null || packageName.length() == 0) {
            return;
        }
        SQLiteDatabase localSQLiteDatabase = this.mDBHelper.getWritableDatabase();
        ContentValues localContentValues = new ContentValues();
        localContentValues.put(VivoSecurityDBHelper.ATTR_PACKAGE, packageName);
        localContentValues.put(VivoSecurityDBHelper.ATTR_IS_WHITELIST, Boolean.valueOf(isWhiteList));
        localContentValues.put(VivoSecurityDBHelper.ATTR_IS_BLACKLIST, Boolean.valueOf(isBlackList));
        localSQLiteDatabase.replace(VivoSecurityDBHelper.TABLE_PERMISSION, null, localContentValues);
    }

    public void removeDb() {
        this.mDBHelper.removeDb(this.mDBHelper.getWritableDatabase());
    }
}
