package com.vivo.services.security.server.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.ArraySet;
import android.util.SparseArray;
import com.vivo.services.security.client.VivoPermissionManager;
import com.vivo.services.security.client.VivoPermissionType;
import com.vivo.services.security.server.VivoPermissionConfig;
import com.vivo.services.security.server.VivoPermissionService;
import java.io.File;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoSecurityDBHelper extends SQLiteOpenHelper {
    public static final String ATTR_IS_BLACKLIST = "IS_BLACKLIST";
    public static final String ATTR_IS_CONFIGURED = "IS_CONFIGURED";
    public static final String ATTR_IS_WHITELIST = "IS_WHITELIST";
    public static final String ATTR_PACKAGE = "PACKAGE";
    private static final String DATABASE_NAME = "vivo_security.db";
    private static final int DATABASE_VERSION = 22;
    public static final String TABLE_PERMISSION = "PERMISSION";
    private int userId;
    private static final byte[] mLock = new byte[0];
    private static SparseArray<VivoSecurityDBHelper> sDBHelpers = new SparseArray<>();
    private static final ArraySet<String> mBlankPermission = new ArraySet<>();

    static {
        mBlankPermission.add("android.permission.READ_CONTACTS");
        mBlankPermission.add("android.permission.READ_SMS");
        mBlankPermission.add("android.permission.READ_CALL_LOG");
        mBlankPermission.add("android.permission.READ_CALENDAR");
    }

    public static int getDatabaseVersion() {
        return 22;
    }

    public VivoSecurityDBHelper(Context context) {
        super(context, DATABASE_NAME, (SQLiteDatabase.CursorFactory) null, 22);
        this.userId = 0;
        this.userId = 0;
    }

    public VivoSecurityDBHelper(Context context, int userId) {
        super(context, userId + "__" + DATABASE_NAME, (SQLiteDatabase.CursorFactory) null, 22);
        this.userId = 0;
        this.userId = userId;
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onCreate(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onCreate START");
        createTables(db);
        VivoPermissionService.printfQuatitiesLog("VSDB onCreate END");
        VivoPermissionConfig.setDataBaseState(2, this.userId);
    }

    private void createTables(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB createTables 1");
        StringBuffer permissionSql = new StringBuffer();
        permissionSql.append("CREATE TABLE ");
        permissionSql.append(TABLE_PERMISSION).append(" (");
        permissionSql.append(ATTR_PACKAGE).append(" TEXT NOT NULL PRIMARY KEY,");
        permissionSql.append(ATTR_IS_WHITELIST).append(" BOOLEAN,");
        permissionSql.append(ATTR_IS_BLACKLIST).append(" BOOLEAN,");
        for (int index = 0; index < 51; index++) {
            if (VivoPermissionType.getVPType(index).getVPTypeId() != VivoPermissionType.LAST.getVPTypeId()) {
                permissionSql.append(VivoPermissionType.getVPType(index)).append(" INTEGER NOT NULL,");
            }
        }
        for (int ftimeIndex = 0; ftimeIndex < 51; ftimeIndex++) {
            if (VivoPermissionType.getVPType(ftimeIndex).getVPTypeId() != VivoPermissionType.LAST.getVPTypeId()) {
                permissionSql.append("FTime").append(VivoPermissionType.getVPType(ftimeIndex)).append(" INTEGER NOT NULL,");
            }
        }
        permissionSql.append(ATTR_IS_CONFIGURED).append(" BOOLEAN").append(");");
        VivoPermissionService.printfQuatitiesLog("VSDB" + permissionSql.toString());
        VivoPermissionService.printfQuatitiesLog("VSDB createTables 2");
        db.execSQL(permissionSql.toString());
        VivoPermissionService.printfQuatitiesLog("VSDB createTables 3");
    }

    public void removeDb(SQLiteDatabase db) {
        File databaseFile = new File(db.getPath());
        onBeforeDelete(db);
        db.close();
        SQLiteDatabase.deleteDatabase(databaseFile);
    }

    private void clearTables(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB clearTables START");
        db.execSQL("DROP TABLE PERMISSION");
        VivoPermissionService.printfQuatitiesLog("VSDB clearTables END");
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) throws SQLException {
        int oldVersion2 = oldVersion;
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade: start currentVersion : " + db.getVersion() + " oldVersion=" + oldVersion2 + ";newVersion=" + newVersion);
        long startWhen = System.nanoTime();
        if (1 == oldVersion2 && 2 == newVersion) {
            clearTables(db);
            createTables(db);
            oldVersion2 = 2;
        }
        if (2 == oldVersion2 && 3 == newVersion) {
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade23:1");
            for (int i = 24; i < 51; i++) {
                String columns_add1 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(i) + " INTEGER NOT NULL DEFAULT -2";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade columns_add1 =" + columns_add1);
                db.execSQL(columns_add1);
            }
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade23:2");
            for (int j = 0; j < 51; j++) {
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(j) + " INTEGER NOT NULL DEFAULT 3";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade23 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
            oldVersion2 = 3;
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade23:3");
        }
        if (2 == oldVersion2 && 4 == newVersion) {
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade24:1");
            clearTables(db);
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade24:2");
            createTables(db);
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade24:3");
            oldVersion2 = 4;
        }
        if (3 == oldVersion2 && 4 == newVersion) {
            int j2 = 0;
            for (int i2 = 51; j2 < i2; i2 = 51) {
                String columns_rename = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(j2) + "=3 WHERE " + VivoPermissionType.getVPType(j2) + "=1";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade341-1 j = " + j2 + " columns_rename =" + columns_rename);
                db.execSQL(columns_rename);
                String columns_rename2 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(j2) + "=2 WHERE " + VivoPermissionType.getVPType(j2) + "=-1";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade341-2 j = " + j2 + " columns_rename =" + columns_rename2);
                db.execSQL(columns_rename2);
                String columns_rename3 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(j2) + "=1 WHERE " + VivoPermissionType.getVPType(j2) + "=0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade341-3 j = " + j2 + " columns_rename =" + columns_rename3);
                db.execSQL(columns_rename3);
                String columns_rename4 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(j2) + "=0 WHERE " + VivoPermissionType.getVPType(j2) + "=-2";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade341-4 j = " + j2 + " columns_rename =" + columns_rename4);
                db.execSQL(columns_rename4);
                j2++;
            }
            String columns_rename5 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(4) + "=2 WHERE " + VivoPermissionType.getVPType(6) + "=2";
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade342-1  columns_rename =" + columns_rename5);
            db.execSQL(columns_rename5);
            String columns_rename6 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(6) + "=2 WHERE " + VivoPermissionType.getVPType(4) + "=2";
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade342-2  columns_rename =" + columns_rename6);
            db.execSQL(columns_rename6);
            String columns_rename7 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(4) + "=3 WHERE " + VivoPermissionType.getVPType(6) + "=3";
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade342-3  columns_rename =" + columns_rename7);
            db.execSQL(columns_rename7);
            String columns_rename8 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(5) + "=2 WHERE " + VivoPermissionType.getVPType(7) + "=2";
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade343-1  columns_rename =" + columns_rename8);
            db.execSQL(columns_rename8);
            String columns_rename9 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(7) + "=2 WHERE " + VivoPermissionType.getVPType(5) + "=2";
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade343-2  columns_rename =" + columns_rename9);
            db.execSQL(columns_rename9);
            String columns_rename10 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(5) + "=3 WHERE " + VivoPermissionType.getVPType(7) + "=3";
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade343-3  columns_rename =" + columns_rename10);
            db.execSQL(columns_rename10);
            String columns_rename11 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(14) + "=2 WHERE " + VivoPermissionType.getVPType(15) + "=2";
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade344-1  columns_rename =" + columns_rename11);
            db.execSQL(columns_rename11);
            String columns_rename12 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(15) + "=2 WHERE " + VivoPermissionType.getVPType(14) + "=2";
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade344-2  columns_rename =" + columns_rename12);
            db.execSQL(columns_rename12);
            String columns_rename13 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(14) + "=3 WHERE " + VivoPermissionType.getVPType(15) + "=3";
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade344-3  columns_rename =" + columns_rename13);
            db.execSQL(columns_rename13);
            String columns_rename14 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(6) + "=0";
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade345-1  columns_rename =" + columns_rename14);
            db.execSQL(columns_rename14);
            String columns_rename15 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(7) + "=0";
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade345-1  columns_rename =" + columns_rename15);
            db.execSQL(columns_rename15);
            String columns_rename16 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(15) + "=0";
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade345-1  columns_rename =" + columns_rename16);
            db.execSQL(columns_rename16);
            for (int k = 0; k < 51; k++) {
                String columns_rename17 = "UPDATE PERMISSION SET FTime" + VivoPermissionType.getVPType(k) + "=" + VivoPermissionType.getVPType(k);
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade346-1 k = " + k + " columns_rename =" + columns_rename17);
                db.execSQL(columns_rename17);
            }
            String columns_rename18 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(15) + "=0";
            VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade347-1  columns_rename =" + columns_rename18);
            db.execSQL(columns_rename18);
            oldVersion2 = 4;
        }
        if (oldVersion2 < 6) {
            upgradeToVersion6(db);
            oldVersion2 = 6;
        }
        if (oldVersion2 < 7) {
            upgradeToVersion7(db);
            oldVersion2 = 7;
        }
        if (oldVersion2 < 8) {
            upgradeToVersion8(db);
            oldVersion2 = 8;
        }
        if (oldVersion2 < 9) {
            upgradeToVersion9(db);
            oldVersion2 = 9;
        }
        if (oldVersion2 < 10) {
            upgradeToVersion10(db);
            oldVersion2 = 10;
        }
        if (oldVersion2 < 11) {
            upgradeToVersion11(db);
            oldVersion2 = 11;
        }
        if (oldVersion2 < 12) {
            upgradeToVersion12(db);
            oldVersion2 = 12;
        }
        if (oldVersion2 < 13) {
            upgradeToVersion13(db);
            oldVersion2 = 13;
        }
        if (oldVersion2 < 14) {
            upgradeToVersion14(db);
            oldVersion2 = 14;
        }
        if (oldVersion2 < 15) {
            upgradeToVersion15(db);
            oldVersion2 = 15;
        }
        if (oldVersion2 < 16) {
            upgradeToVersion16(db);
            oldVersion2 = 16;
        }
        if (oldVersion2 < 17) {
            upgradeToVersion17(db);
            oldVersion2 = 17;
        }
        if (oldVersion2 < 18) {
            upgradeToVersion18(db);
            oldVersion2 = 18;
        }
        if (oldVersion2 < 19) {
            upgradeToVersion19(db);
            oldVersion2 = 19;
        }
        if (oldVersion2 < 20) {
            upgradeToVersion20(db);
            oldVersion2 = 20;
        }
        if (oldVersion2 < 21) {
            oldVersion2 = 21;
        }
        if (oldVersion2 < 22) {
            upgradeToVersion22(db);
            oldVersion2 = 22;
        }
        if (oldVersion2 != newVersion) {
            throw new IllegalStateException("error upgrading the database to version " + newVersion);
        }
        long endWhen = System.nanoTime();
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade: end " + ((endWhen - startWhen) / 1000000) + "ms");
        VivoPermissionConfig.setDataBaseState(3, this.userId);
    }

    private void upgradeToVersion6(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo6");
        try {
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(30).toString())) {
                String columns_add1 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(30) + " INTEGER NOT NULL DEFAULT 3";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade45 columns_add1 =" + columns_add1);
                db.execSQL(columns_add1);
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(30) + " INTEGER NOT NULL DEFAULT 3";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade45 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(31).toString())) {
                String columns_add12 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(31) + " INTEGER NOT NULL DEFAULT 3";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade6 columns_add1 =" + columns_add12);
                db.execSQL(columns_add12);
                String columns_add22 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(31) + " INTEGER NOT NULL DEFAULT 3";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade6 columns_add2 =" + columns_add22);
                db.execSQL(columns_add22);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion7(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo7");
        try {
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(32).toString())) {
                String columns_add1 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(32) + " INTEGER NOT NULL DEFAULT 3";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade7 columns_add1 =" + columns_add1);
                db.execSQL(columns_add1);
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(32) + " INTEGER NOT NULL DEFAULT 3";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade7 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion8(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo8");
        try {
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_WRITE").toString())) {
                String columns_add1 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_WRITE") + " INTEGER NOT NULL DEFAULT 3";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade7 columns_add1 =" + columns_add1);
                db.execSQL(columns_add1);
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_WRITE") + " INTEGER NOT NULL DEFAULT 3";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade7 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_READ").toString())) {
                String columns_add12 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_READ") + " INTEGER NOT NULL DEFAULT 3";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade7 columns_add1 =" + columns_add12);
                db.execSQL(columns_add12);
                String columns_add22 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_READ") + " INTEGER NOT NULL DEFAULT 3";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade7 columns_add2 =" + columns_add22);
                db.execSQL(columns_add22);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion9(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo9");
        try {
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(35).toString())) {
                String columns_add1 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(35) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade9 columns_add1 =" + columns_add1);
                db.execSQL(columns_add1);
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(35) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade9 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion10(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo10");
        try {
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(36).toString())) {
                String columns_add1 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(36) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade10 columns_add1 =" + columns_add1);
                db.execSQL(columns_add1);
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(36) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade10 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion11(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo11");
        try {
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(36).toString())) {
                String columns_add1 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(36) + " INTEGER NOT NULL DEFAULT 1";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade11 columns_add1 =" + columns_add1);
                db.execSQL(columns_add1);
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(36) + " INTEGER NOT NULL DEFAULT 1";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade11 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(35).toString())) {
                String columns_add12 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(35) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade11 columns_add1 =" + columns_add12);
                db.execSQL(columns_add12);
                String columns_add22 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(35) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade11 columns_add2 =" + columns_add22);
                db.execSQL(columns_add22);
            }
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_WRITE").toString())) {
                String columns_add13 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_WRITE") + " INTEGER NOT NULL DEFAULT 1";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade11 columns_add1 =" + columns_add13);
                db.execSQL(columns_add13);
                String columns_add23 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_WRITE") + " INTEGER NOT NULL DEFAULT 1";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade11 columns_add2 =" + columns_add23);
                db.execSQL(columns_add23);
            }
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_READ").toString())) {
                String columns_add14 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_READ") + " INTEGER NOT NULL DEFAULT 1";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade11 columns_add1 =" + columns_add14);
                db.execSQL(columns_add14);
                String columns_add24 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_READ") + " INTEGER NOT NULL DEFAULT 1";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade11 columns_add2 =" + columns_add24);
                db.execSQL(columns_add24);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion12(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo12");
        try {
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(37).toString())) {
                String columns_add1 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(37) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade12 columns_add1 =" + columns_add1);
                db.execSQL(columns_add1);
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(37) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade12 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion13(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo13");
        try {
            if (isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(36).toString())) {
                String columns_update = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType(36) + "=1 WHERE " + VivoPermissionType.getVPType(36) + "=3";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 13 columns_update =" + columns_update);
                db.execSQL(columns_update);
            }
            if (isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_WRITE").toString())) {
                String columns_update2 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_WRITE") + "=1 WHERE " + VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_WRITE") + "=3";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 13 columns_update =" + columns_update2);
                db.execSQL(columns_update2);
            }
            if (isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_READ").toString())) {
                String columns_update3 = "UPDATE PERMISSION SET " + VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_READ") + "=1 WHERE " + VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_READ") + "=3";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 13 columns_update =" + columns_update3);
                db.execSQL(columns_update3);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion14(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo14");
        try {
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(38).toString())) {
                String columns_add1 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(38) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 14 columns_add1 =" + columns_add1);
                db.execSQL(columns_add1);
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(38) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 14 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion15(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo15");
        try {
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(39).toString())) {
                String columns_add1 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(39) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 15 columns_add1 =" + columns_add1);
                db.execSQL(columns_add1);
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(39) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 15 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(40).toString())) {
                String columns_add12 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(40) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 15 columns_add1 =" + columns_add12);
                db.execSQL(columns_add12);
                String columns_add22 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(40) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 15 columns_add2 =" + columns_add22);
                db.execSQL(columns_add22);
            }
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(41).toString())) {
                String columns_add13 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(41) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 15 columns_add1 =" + columns_add13);
                db.execSQL(columns_add13);
                String columns_add23 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(41) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 15 columns_add2 =" + columns_add23);
                db.execSQL(columns_add23);
            }
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(42).toString())) {
                String columns_add14 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(42) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 15 columns_add1 =" + columns_add14);
                db.execSQL(columns_add14);
                String columns_add24 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(42) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 15 columns_add2 =" + columns_add24);
                db.execSQL(columns_add24);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion16(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo16");
        try {
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(43).toString())) {
                String columns_add1 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(43) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 16 columns_add1 =" + columns_add1);
                db.execSQL(columns_add1);
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(43) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 16 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(44).toString())) {
                String columns_add12 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(44) + " INTEGER NOT NULL DEFAULT 1";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 16 columns_add1 =" + columns_add12);
                db.execSQL(columns_add12);
                String columns_add22 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(44) + " INTEGER NOT NULL DEFAULT 1";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade 16 columns_add2 =" + columns_add22);
                db.execSQL(columns_add22);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion17(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo17");
        try {
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(45).toString())) {
                String columns_add1 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(45) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade17 columns_add1 =" + columns_add1);
                db.execSQL(columns_add1);
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(45) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade17 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion18(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo18");
        try {
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(46).toString())) {
                String columns_add1 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(46) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade18 columns_add1 =" + columns_add1);
                db.execSQL(columns_add1);
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(46) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade18 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion19(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo19");
        try {
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(47).toString())) {
                String columns_add1 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(47) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade19 columns_add1 =" + columns_add1);
                db.execSQL(columns_add1);
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(47) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade19 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion20(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo20");
        try {
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(49).toString())) {
                String columns_add1 = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(49) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade20 columns_add1 =" + columns_add1);
                db.execSQL(columns_add1);
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(49) + " INTEGER NOT NULL DEFAULT 0";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade20 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void upgradeToVersion22(SQLiteDatabase db) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onUpgradeVersionTo22");
        try {
            if (!isColumnExist(db, TABLE_PERMISSION, VivoPermissionType.getVPType(50).toString())) {
                String columns_add = "ALTER TABLE PERMISSION ADD " + VivoPermissionType.getVPType(50) + " INTEGER NOT NULL DEFAULT 1";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade22 columns_add =" + columns_add);
                db.execSQL(columns_add);
                String columns_add2 = "ALTER TABLE PERMISSION ADD FTime" + VivoPermissionType.getVPType(50) + " INTEGER NOT NULL DEFAULT 1";
                VivoPermissionService.printfQuatitiesLog("VSDB onUpgrade22 columns_add2 =" + columns_add2);
                db.execSQL(columns_add2);
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    public boolean isColumnExist(SQLiteDatabase db, String table, String column) {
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

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) throws SQLException {
        VivoPermissionService.printfQuatitiesLog("VSDB onDowngrade:oldVersion=" + oldVersion + ";newVersion=" + newVersion);
        if (oldVersion > newVersion) {
            clearTables(db);
            createTables(db);
        }
    }

    public static VivoSecurityDBHelper getInstance(Context paramContext, int userId) {
        VivoSecurityDBHelper sDBHelper;
        synchronized (sDBHelpers) {
            if (sDBHelpers.get(userId) == null) {
                if (userId == 0) {
                    try {
                        File dbFile_0 = paramContext.getDatabasePath(userId + "__" + DATABASE_NAME);
                        VivoPermissionService.printfQuatitiesLog("dbFile_0 is exists: " + dbFile_0.exists());
                        if (dbFile_0.exists()) {
                            sDBHelper = new VivoSecurityDBHelper(paramContext, userId);
                        } else {
                            sDBHelper = new VivoSecurityDBHelper(paramContext);
                        }
                    } catch (Exception e) {
                        VSlog.e("VPS", "rename dbfile throw exception", e);
                        sDBHelper = new VivoSecurityDBHelper(paramContext);
                    }
                } else {
                    sDBHelper = new VivoSecurityDBHelper(paramContext, userId);
                }
                sDBHelpers.put(userId, sDBHelper);
                return sDBHelper;
            }
            return sDBHelpers.get(userId);
        }
    }

    protected void upgradeNewBlankPermission(SQLiteDatabase db) {
        VivoPermissionService.printfQuatitiesLog("VSDB upgradeNewBlankPermission");
        try {
            if (VivoPermissionManager.getInstance().isSupportNewBlankPermission()) {
                Iterator<String> it = mBlankPermission.iterator();
                while (it.hasNext()) {
                    String permission = it.next();
                    updateDataInColumn(db, TABLE_PERMISSION, VivoPermissionType.getVPType(permission).toString(), "NewBlankPermission");
                }
            }
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    protected void upgradeClipboardPermission(SQLiteDatabase db) {
        VivoPermissionService.printfQuatitiesLog("VSDB upgradeClipboardPermission");
        try {
            updateDataInColumn(db, TABLE_PERMISSION, VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_WRITE").toString(), "ClipboardPermission");
            updateDataInColumn(db, TABLE_PERMISSION, VivoPermissionType.getVPType("com.vivo.permission.clipboard.CLIPBOARD_READ").toString(), "ClipboardPermission");
        } catch (Exception e) {
            VivoPermissionService.printfError(e.toString());
        }
    }

    private void updateDataInColumn(SQLiteDatabase db, String table, String column, String reason) {
        Cursor cursor;
        int newValue;
        if (column == null || column.length() <= 0 || db == null || table == null || table.length() <= 0) {
            return;
        }
        ContentValues values = new ContentValues();
        String columnName = column + "=?";
        Cursor cursor2 = null;
        try {
            try {
                cursor = db.query(table, new String[]{column}, null, null, null, null, null);
                if ("NewBlankPermission".equals(reason)) {
                    if (cursor.moveToFirst()) {
                        do {
                            int currentValue = cursor.getInt(cursor.getColumnIndex(column));
                            if (currentValue != 0 && (currentValue & 15) == 7 && (currentValue & 3145728) == 0) {
                                newValue = currentValue | 1048576;
                            } else if (currentValue != 0 && (3145728 & currentValue) == 0) {
                                newValue = currentValue | 2097152;
                            }
                            values.put(column, Integer.valueOf(newValue));
                            db.update(table, values, columnName, new String[]{String.valueOf(currentValue)});
                        } while (cursor.moveToNext());
                    }
                } else if ("ClipboardPermission".equals(reason) && cursor.moveToFirst()) {
                    do {
                        int currentValue2 = cursor.getInt(cursor.getColumnIndex(column));
                        if (currentValue2 != 0 && (currentValue2 & 15) == 5) {
                            int newValue2 = (currentValue2 & (-16)) | 1;
                            values.put(column, Integer.valueOf(newValue2));
                            db.update(table, values, columnName, new String[]{String.valueOf(currentValue2)});
                        }
                    } while (cursor.moveToNext());
                }
                if (cursor == null) {
                    return;
                }
            } catch (Exception e) {
                VivoPermissionService.printfError(e.toString());
                cursor = null;
                if (0 == 0) {
                    return;
                }
            }
            cursor.close();
        } catch (Throwable th) {
            if (0 != 0) {
                cursor2.close();
            }
            throw th;
        }
    }
}
