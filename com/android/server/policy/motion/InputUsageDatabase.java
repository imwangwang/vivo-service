package com.android.server.policy.motion;

import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.Pair;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.io.File;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class InputUsageDatabase {
    private static final String COL_ACTION = "action";
    private static final String COL_DISPLAY_ID = "display_id";
    private static final String COL_TIME_MS = "time_ms";
    private static final String DB_NAME = "input_usagestats.db";
    private static final int DB_VERSION = 1;
    private static final String DELETE_DATA_OUT_OF_TIME = "DELETE FROM %s WHERE time_ms<%d";
    private static final String DROP_TABLE = "DROP TABLE IF EXISTS %s";
    private static final int IDLE_CONNECTION_TIMEOUT_MS = 30000;
    private static final String INSERT_OR_REPLACE = "INSERT OR REPLACE INTO %s (action,display_id,time_ms) VALUES (?,?,?)";
    private static final String QUERY_ALL_TABLES = "SELECT name FROM sqlite_master WHERE TYPE='table' ORDER BY name";
    private static final String QUERY_COUNT_BETWEEN_TIME = "time_ms>? AND time_ms<? AND action=? AND display_id=?";
    private static final String TAB_USAGE_STATS = "usagestats_";
    private static final String TAB_USAGE_STATS_USER = "usagestats_%d";
    private static final String TAG = "InputUsageDatabase";
    SQLiteOpenHelper mHelper;

    public InputUsageDatabase(Context context) {
        this.mHelper = new SQLiteOpenHelper(context, DB_NAME, null, 1) { // from class: com.android.server.policy.motion.InputUsageDatabase.1
            @Override // android.database.sqlite.SQLiteOpenHelper
            public void onCreate(SQLiteDatabase db) throws SQLException {
                InputUsageDatabase.this.createTableForUserIfNotExist(db, 0);
            }

            @Override // android.database.sqlite.SQLiteOpenHelper
            public void onConfigure(SQLiteDatabase db) {
                setIdleConnectionTimeout(VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
            }

            @Override // android.database.sqlite.SQLiteOpenHelper
            public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            }
        };
    }

    /* JADX WARN: Removed duplicated region for block: B:35:0x0091  */
    /* JADX WARN: Removed duplicated region for block: B:36:0x00c1  */
    /* JADX WARN: Removed duplicated region for block: B:54:0x00c8 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:64:? A[SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void writeEventList(java.util.ArrayList<com.android.server.policy.motion.VivoInputUsageStatsListener.EventEntry> r18, int r19) throws java.lang.Throwable {
        /*
            r17 = this;
            r1 = r17
            java.lang.String r2 = "cause exception, delte database"
            java.lang.String r3 = "InputUsageDatabase"
            int r4 = r18.size()
            if (r4 > 0) goto Ld
            return
        Ld:
            long r5 = android.os.SystemClock.elapsedRealtime()
            android.database.sqlite.SQLiteOpenHelper r0 = r1.mHelper     // Catch: java.lang.Exception -> Ld6
            android.database.sqlite.SQLiteDatabase r0 = r0.getWritableDatabase()     // Catch: java.lang.Exception -> Ld6
            r7 = r0
            java.lang.String r0 = getUserTableName(r19)
            java.lang.Object[] r0 = new java.lang.Object[]{r0}
            java.lang.String r8 = "INSERT OR REPLACE INTO %s (action,display_id,time_ms) VALUES (?,?,?)"
            java.lang.String r8 = java.lang.String.format(r8, r0)
            r9 = 0
            r7.beginTransaction()     // Catch: java.lang.Throwable -> L6b android.database.sqlite.SQLiteException -> L72
            r0 = 0
        L2c:
            if (r0 >= r4) goto L54
            r10 = r18
            java.lang.Object r11 = r10.get(r0)     // Catch: android.database.sqlite.SQLiteException -> L69 java.lang.Throwable -> Lc4
            com.android.server.policy.motion.VivoInputUsageStatsListener$EventEntry r11 = (com.android.server.policy.motion.VivoInputUsageStatsListener.EventEntry) r11     // Catch: android.database.sqlite.SQLiteException -> L69 java.lang.Throwable -> Lc4
            if (r11 == 0) goto L51
            int r12 = r11.action     // Catch: android.database.sqlite.SQLiteException -> L69 java.lang.Throwable -> Lc4
            java.lang.Integer r12 = java.lang.Integer.valueOf(r12)     // Catch: android.database.sqlite.SQLiteException -> L69 java.lang.Throwable -> Lc4
            int r13 = r11.displayId     // Catch: android.database.sqlite.SQLiteException -> L69 java.lang.Throwable -> Lc4
            java.lang.Integer r13 = java.lang.Integer.valueOf(r13)     // Catch: android.database.sqlite.SQLiteException -> L69 java.lang.Throwable -> Lc4
            long r14 = r11.timeMs     // Catch: android.database.sqlite.SQLiteException -> L69 java.lang.Throwable -> Lc4
            java.lang.Long r14 = java.lang.Long.valueOf(r14)     // Catch: android.database.sqlite.SQLiteException -> L69 java.lang.Throwable -> Lc4
            java.lang.Object[] r12 = new java.lang.Object[]{r12, r13, r14}     // Catch: android.database.sqlite.SQLiteException -> L69 java.lang.Throwable -> Lc4
            r7.execSQL(r8, r12)     // Catch: android.database.sqlite.SQLiteException -> L69 java.lang.Throwable -> Lc4
        L51:
            int r0 = r0 + 1
            goto L2c
        L54:
            r10 = r18
            r7.setTransactionSuccessful()     // Catch: android.database.sqlite.SQLiteException -> L69 java.lang.Throwable -> Lc4
            if (r9 != 0) goto L85
            r7.endTransaction()     // Catch: java.lang.Exception -> L5f
        L5e:
            goto L85
        L5f:
            r0 = move-exception
            r11 = r0
            r0 = r11
            vivo.util.VSlog.e(r3, r2, r0)
            r1.deleteDatabase(r7)
            goto L5e
        L69:
            r0 = move-exception
            goto L75
        L6b:
            r0 = move-exception
            r10 = r18
        L6e:
            r13 = r19
            r11 = r0
            goto Lc6
        L72:
            r0 = move-exception
            r10 = r18
        L75:
            java.lang.String r11 = "save to database fail, delete db"
            vivo.util.VSlog.e(r3, r11, r0)     // Catch: java.lang.Throwable -> Lc4
            r9 = 1
            r1.deleteDatabase(r7)     // Catch: java.lang.Throwable -> Lc4
            if (r9 != 0) goto L85
            r7.endTransaction()     // Catch: java.lang.Exception -> L5f
            goto L5e
        L85:
            long r11 = android.os.SystemClock.elapsedRealtime()
            long r13 = r11 - r5
            r15 = 200(0xc8, double:9.9E-322)
            int r0 = (r13 > r15 ? 1 : (r13 == r15 ? 0 : -1))
            if (r0 <= 0) goto Lc1
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            java.lang.String r2 = "insert "
            java.lang.StringBuilder r0 = r0.append(r2)
            java.lang.StringBuilder r0 = r0.append(r4)
            java.lang.String r2 = " entries, cost "
            java.lang.StringBuilder r0 = r0.append(r2)
            long r13 = r11 - r5
            java.lang.StringBuilder r0 = r0.append(r13)
            java.lang.String r2 = " ms for user "
            java.lang.StringBuilder r0 = r0.append(r2)
            r13 = r19
            java.lang.StringBuilder r0 = r0.append(r13)
            java.lang.String r0 = r0.toString()
            vivo.util.VSlog.d(r3, r0)
            goto Lc3
        Lc1:
            r13 = r19
        Lc3:
            return
        Lc4:
            r0 = move-exception
            goto L6e
        Lc6:
            if (r9 != 0) goto Ld5
            r7.endTransaction()     // Catch: java.lang.Exception -> Lcc
            goto Ld5
        Lcc:
            r0 = move-exception
            r12 = r0
            r0 = r12
            vivo.util.VSlog.e(r3, r2, r0)
            r1.deleteDatabase(r7)
        Ld5:
            throw r11
        Ld6:
            r0 = move-exception
            r10 = r18
            r13 = r19
            java.lang.String r2 = "open db fail, return"
            vivo.util.VSlog.e(r3, r2, r0)
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.policy.motion.InputUsageDatabase.writeEventList(java.util.ArrayList, int):void");
    }

    public void deleteDataOfUser(int userId) throws SQLException {
        try {
            SQLiteDatabase db = this.mHelper.getWritableDatabase();
            String sql = String.format(DROP_TABLE, getUserTableName(userId));
            db.execSQL(sql);
        } catch (Exception e) {
            VSlog.e(TAG, "delete user data fail user:" + userId, e);
        }
    }

    public void deleteDataOutOfTimeForAllUsers(long minTime) {
        Cursor cursor = null;
        try {
            try {
                SQLiteDatabase db = this.mHelper.getWritableDatabase();
                cursor = db.rawQuery(QUERY_ALL_TABLES, null);
                while (cursor.moveToNext()) {
                    String table_name = cursor.getString(0);
                    if (checkTableNameIsUserData(table_name)) {
                        String sql = String.format(DELETE_DATA_OUT_OF_TIME, table_name, Long.valueOf(minTime));
                        db.execSQL(sql);
                    }
                }
                if (cursor == null) {
                    return;
                }
            } catch (Exception e) {
                VSlog.e(TAG, "delete user data fail", e);
                if (cursor == null) {
                    return;
                }
            }
            cursor.close();
        } catch (Throwable th) {
            if (cursor != null) {
                cursor.close();
            }
            throw th;
        }
    }

    public int queryEvents(int action, int displayId, int userId, long beginTime, long endTime) {
        int count;
        long begin = SystemClock.elapsedRealtime();
        SQLiteDatabase db = this.mHelper.getReadableDatabase();
        try {
            String[] selectArgs = {String.valueOf(beginTime), String.valueOf(endTime), String.valueOf(action), String.valueOf(displayId)};
            String tableName = getUserTableName(userId);
            count = (int) DatabaseUtils.queryNumEntries(db, tableName, QUERY_COUNT_BETWEEN_TIME, selectArgs);
        } catch (Exception e) {
            VSlog.e(TAG, "query table is not exist:" + e.fillInStackTrace());
            count = 0;
        }
        long end = SystemClock.elapsedRealtime();
        if (end - begin > 200) {
            VSlog.d(TAG, "query cost " + (end - begin) + " ms");
        }
        return count;
    }

    public void createTableForUserIfNotExist(int userId) {
        try {
            SQLiteDatabase db = this.mHelper.getWritableDatabase();
            createTableForUserIfNotExist(db, userId);
        } catch (Exception e) {
            VSlog.e(TAG, "createTableForUserIfNotExist:" + e.fillInStackTrace());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void createTableForUserIfNotExist(SQLiteDatabase db, int userId) throws SQLException {
        String tableName = getUserTableName(userId);
        db.execSQL("CREATE TABLE IF NOT EXISTS " + tableName + " (_id INTEGER PRIMARY KEY AUTOINCREMENT,action INT," + COL_DISPLAY_ID + " INT," + COL_TIME_MS + " INT UNIQUE)");
    }

    private static String getUserTableName(int userId) {
        return String.format(TAB_USAGE_STATS_USER, Integer.valueOf(userId));
    }

    private static boolean checkTableNameIsUserData(String tableName) {
        return !TextUtils.isEmpty(tableName) && tableName.contains(TAB_USAGE_STATS);
    }

    private void deleteDatabase(SQLiteDatabase dbObj) {
        if (!dbObj.isOpen()) {
            deleteDatabaseFile(dbObj.getPath());
            return;
        }
        List<Pair<String, String>> attachedDbs = null;
        try {
            try {
                attachedDbs = dbObj.getAttachedDbs();
            } finally {
                if (attachedDbs != null) {
                    for (Pair<String, String> p : attachedDbs) {
                        deleteDatabaseFile((String) p.second);
                    }
                } else {
                    deleteDatabaseFile(dbObj.getPath());
                }
            }
        } catch (SQLiteException e) {
        }
        try {
            dbObj.close();
        } catch (SQLiteException e2) {
        }
    }

    private void deleteDatabaseFile(String fileName) {
        if (fileName.equalsIgnoreCase(":memory:") || fileName.trim().length() == 0) {
            return;
        }
        VSlog.e(TAG, "deleting the database file: " + fileName);
        try {
            SQLiteDatabase.deleteDatabase(new File(fileName));
        } catch (Exception e) {
            VSlog.w(TAG, "delete failed: " + e.getMessage());
        }
    }
}
