package com.vivo.services.game.db;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.text.TextUtils;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.game.GameManagerService;
import com.vivo.services.game.memc.MEMCController;
import com.vivo.services.game.memc.MEMCPackageConfig;
import com.vivo.services.game.sr.VSRController;
import com.vivo.services.game.sr.VSRPackageConfig;
import com.vivo.services.game.touch.TouchOptPackageConfig;
import com.vivo.services.game.touch.TouchOptimizer;
import com.vivo.services.game.vaa.VAAController;
import com.vivo.services.game.vaa.VAAPackageConfig;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class DbManager {
    private static final String CONFIG_UPDATE_ACTION = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_ShaderManager";
    private static final String DECRYPTED_ZIP_PATH = "/data/bbkcore/com_vivo_shadermanager_ShaderCode_decrypted.zip";
    private static final String DEFAULT_SHADER_DB_PATH = "/system/res/game/ShaderCode.db";
    private static final String SERVER_SHADER_DB_PATH = "/data/vivo-common/game/ShaderCode.db";
    private static final String SQL_SELECT_ALL_DEBUG_DATA = "select * from debug_data";
    private static final String SQL_SELECT_ALL_GAMES = "select * from games";
    private static final String SQL_SELECT_ALL_GAMES_EXT_INFO = "select * from games_ext_info";
    private static final String SQL_SELECT_ALL_GAMES_MEMC_GLES = "select * from games_memc_gles";
    private static final String SQL_SELECT_ALL_GAMES_MEMC_VULKAN = "select * from games_memc_vulkan";
    private static final String SQL_SELECT_ALL_GAMES_PP = "select * from games_pp";
    private static final String SQL_SELECT_ALL_GAMES_SIGNATURE = "select * from games_signature";
    private static final String SQL_SELECT_ALL_GAMES_TOUCH_OPT = "select * from games_touch_opt";
    private static final String SQL_SELECT_ALL_GAMES_VAA_GLES = "select * from games_vaa_gles";
    private static final String SQL_SELECT_ALL_GAMES_VAA_VULKAN = "select * from games_vaa_vulkan";
    private static final String SQL_SELECT_LABEL_SET_TABLE = "select * from %s";
    private static final String SQL_SELECT_LABEL_TABLE = "select * from %s";
    private static final String SQL_SELECT_MEMC_CONFIG_TABLE = "select * from %s";
    private static final String SQL_SELECT_SHADER_TABLE = "select * from %s";
    private static final boolean SUPPORT_SOME;
    private static final String TAG = "DbManager";
    private static final String UNZIP_DEST_PATH = "/data/vivo-common/game/";
    private final Context mContext;
    private final Handler mDBHandler;
    private final ShaderFileZipUtils mFileZipUtils;
    private final MEMCController mMEMCController;
    private final GameManagerService mService;
    private final TouchOptimizer mTouchOptimizer;
    private final VAAController mVAAController;
    private final VSRController mVSRController;
    private final Object mLock = new Object();
    private final Map<String, GameVSRGLESRecord> mVSRGLESRecords = new HashMap();
    private final Map<String, GameExtInfoRecord> mExtInfoRecords = new HashMap();
    private final Map<String, GameDebugDataRecord> mDebugDataRecords = new HashMap();
    private final Map<String, GameSignatureRecord> mSignatureRecords = new HashMap();
    private final Map<String, Map<String, GameShaderRecord>> mPkgShaderRecords = new HashMap();
    private final Map<String, Map<String, GameLabelRecord>> mPkgLabelRecords = new HashMap();
    private final Map<String, Map<String, GameMemcConfigRecord>> mPkgMemcConfigRecords = new HashMap();
    private final Map<String, Map<String, GameLabelSetRecord>> mPkgLabelSetRecords = new HashMap();
    private SQLiteDatabase mActiveDatabase = null;
    private final BroadcastReceiver mUnifiedConfigReceiver = new BroadcastReceiver() { // from class: com.vivo.services.game.db.DbManager.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) throws Throwable {
            VSlog.i(DbManager.TAG, "Unified Config Update!");
            DbManager.this.lambda$systemReady$1();
        }
    };

    static {
        SUPPORT_SOME = VSRController.SUPPORT_VSR || VSRController.SUPPORT_VSR_POST_PROCESSING || TouchOptimizer.SUPPORT_TOUCH_OPT || MEMCController.SUPPORT_MEMC_GLES || MEMCController.SUPPORT_MEMC_VULKAN || VAAController.SUPPORT_VAA_GLES || VAAController.SUPPORT_VAA_VULKAN;
    }

    public DbManager(GameManagerService service, Context context, Looper looper, VSRController vsrController, TouchOptimizer touchOptimizer, MEMCController memcController, VAAController vaaController) {
        this.mService = service;
        this.mContext = context;
        HandlerThread thread = new HandlerThread(TAG);
        thread.start();
        this.mDBHandler = new Handler(thread.getLooper());
        this.mFileZipUtils = new ShaderFileZipUtils(context);
        this.mVSRController = vsrController;
        this.mTouchOptimizer = touchOptimizer;
        this.mMEMCController = memcController;
        this.mVAAController = vaaController;
    }

    public void systemReady() {
        this.mVSRController.resetAllKindsOfVSRWhitelistAppsSettings();
        if (!SUPPORT_SOME) {
            return;
        }
        this.mContext.registerReceiver(this.mUnifiedConfigReceiver, new IntentFilter(CONFIG_UPDATE_ACTION), null, this.mDBHandler, 2);
        this.mDBHandler.post(new Runnable() { // from class: com.vivo.services.game.db.DbManager$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() throws Throwable {
                this.f$0.lambda$systemReady$0();
            }
        });
        this.mDBHandler.postDelayed(new Runnable() { // from class: com.vivo.services.game.db.DbManager$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() throws Throwable {
                this.f$0.lambda$systemReady$1();
            }
        }, VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$systemReady$0() throws Throwable {
        updateData(false);
    }

    private void updateData(boolean unZip) throws Throwable {
        if (unZip) {
            unZipShaderCodeZipIfExists();
        }
        activateDatabase();
        readAllData();
    }

    private boolean unZipShaderCodeZipIfExists() throws Throwable {
        boolean success = false;
        File shaderCodeZip = new File(DECRYPTED_ZIP_PATH);
        if (shaderCodeZip.exists()) {
            try {
                success = ShaderFileZipUtils.unZipShaderDatabase(DECRYPTED_ZIP_PATH, UNZIP_DEST_PATH);
            } catch (Exception e) {
                VSlog.e(TAG, "unZipShaderDatabase: msg=" + e.getMessage());
            }
            shaderCodeZip.delete();
        }
        return success;
    }

    private void activateDatabase() {
        if (this.mActiveDatabase != null) {
            closeDatabase(this.mActiveDatabase);
            this.mActiveDatabase = null;
        }
        SQLiteDatabase defaultDb = null;
        SQLiteDatabase serverDb = null;
        int defaultDbVersion = -1;
        int serverDbVersion = -1;
        if (new File(DEFAULT_SHADER_DB_PATH).exists() && (defaultDb = openDatabase(DEFAULT_SHADER_DB_PATH)) != null) {
            defaultDbVersion = getVersion(defaultDb);
        }
        if (new File(SERVER_SHADER_DB_PATH).exists() && (serverDb = openDatabase(SERVER_SHADER_DB_PATH)) != null) {
            serverDbVersion = getVersion(serverDb);
        }
        if (serverDbVersion > defaultDbVersion) {
            this.mActiveDatabase = serverDb;
            closeDatabase(defaultDb);
        } else {
            this.mActiveDatabase = defaultDb;
            closeDatabase(serverDb);
        }
    }

    private SQLiteDatabase openDatabase(String path) {
        try {
            return SQLiteDatabase.openDatabase(path, null, 1);
        } catch (Exception e) {
            VSlog.e(TAG, "openDatabase: path=" + path + ", msg=" + e.getMessage());
            return null;
        }
    }

    private int getVersion(SQLiteDatabase db) {
        if (db != null) {
            try {
                return db.getVersion();
            } catch (Exception e) {
                VSlog.e(TAG, "getVersion: path=" + db.getPath() + ", msg=" + e.getMessage());
                return -1;
            }
        }
        return -1;
    }

    private void closeDatabase(SQLiteDatabase db) {
        if (db != null && db.isOpen()) {
            try {
                db.close();
            } catch (Exception e) {
                VSlog.e(TAG, "closeDatabase: path=" + db.getPath() + ", msg=" + e.getMessage());
            }
        }
    }

    private void readAllData() {
        if (VSRController.SUPPORT_VSR) {
            this.mVSRController.updateVSRWhitelistApp(readFromGamesTable());
        }
        if (VSRController.SUPPORT_VSR_POST_PROCESSING) {
            this.mVSRController.updateVSRPostProcessingWhitelistApp(readFromGamesPPTable());
        }
        if (TouchOptimizer.SUPPORT_TOUCH_OPT) {
            this.mTouchOptimizer.updateTouchOptWhitelistApp(readFromGamesTouchOptTable());
        }
        if (MEMCController.SUPPORT_MEMC_GLES) {
            this.mMEMCController.updateMEMCGlesWhitelistApp(readFromGamesMEMCGlesTable());
        }
        if (MEMCController.SUPPORT_MEMC_VULKAN) {
            this.mMEMCController.updateMEMCVulkanWhitelistApp(readFromGamesMEMCVulkanTable());
        }
        if (VAAController.SUPPORT_VAA_GLES) {
            this.mVAAController.updateVAAGlesWhitelistApp(readFromGamesVAAGlesTable());
        }
        if (VAAController.SUPPORT_VAA_VULKAN) {
            this.mVAAController.updateVAAVulkanWhitelistApp(readFromGamesVAAVulkanTable());
        }
        if (SUPPORT_SOME) {
            readAllGamesExtInfo();
            readFromDebugDataTable();
            readFromGamesSignatureTable();
        }
    }

    private Set<String> readFromGamesTable() {
        Set<String> setKeySet;
        Map<String, GameVSRGLESRecord> records = new HashMap<>();
        if (this.mActiveDatabase != null && this.mActiveDatabase.isOpen()) {
            try {
                Cursor cursor = this.mActiveDatabase.rawQuery(SQL_SELECT_ALL_GAMES, null);
                while (cursor != null) {
                    try {
                        if (!cursor.moveToNext()) {
                            break;
                        }
                        int columnIndex = cursor.getColumnIndex("game_package");
                        String pkg = columnIndex >= 0 ? cursor.getString(columnIndex) : null;
                        int columnIndex2 = cursor.getColumnIndex("game_switch");
                        short enable = columnIndex2 >= 0 ? cursor.getShort(columnIndex2) : (short) 0;
                        int columnIndex3 = cursor.getColumnIndex("shader_version");
                        int shaderVersion = columnIndex3 >= 0 ? cursor.getInt(columnIndex3) : -1;
                        VSlog.i(TAG, "readFromGamesTable: pkg=" + pkg + ", enable=" + ((int) enable) + ", shaderVersion=" + shaderVersion);
                        if (!TextUtils.isEmpty(pkg) && enable == 1 && VSRPackageConfig.supportVSRForCurrentModel(pkg)) {
                            records.put(pkg, new GameVSRGLESRecord(pkg, shaderVersion));
                        }
                    } finally {
                    }
                }
                if (cursor != null) {
                    cursor.close();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "readFromGamesTable: msg=" + e.getMessage());
            }
        }
        synchronized (this.mLock) {
            this.mVSRGLESRecords.clear();
            this.mVSRGLESRecords.putAll(records);
            setKeySet = this.mVSRGLESRecords.keySet();
        }
        return setKeySet;
    }

    private HashSet<String> readFromGamesPPTable() {
        HashSet<String> packages = new HashSet<>();
        if (this.mActiveDatabase != null && this.mActiveDatabase.isOpen()) {
            try {
                Cursor cursor = this.mActiveDatabase.rawQuery(SQL_SELECT_ALL_GAMES_PP, null);
                while (cursor != null) {
                    try {
                        if (!cursor.moveToNext()) {
                            break;
                        }
                        int columnIndex = cursor.getColumnIndex("game_package");
                        String pkg = columnIndex >= 0 ? cursor.getString(columnIndex) : null;
                        int columnIndex2 = cursor.getColumnIndex("game_switch");
                        short enable = columnIndex2 >= 0 ? cursor.getShort(columnIndex2) : (short) 0;
                        VSlog.i(TAG, "readFromGamesPPTable: pkg=" + pkg + ", enable=" + ((int) enable));
                        if (!TextUtils.isEmpty(pkg) && enable == 1 && VSRPackageConfig.supportVSRPostProcessingForCurrentModel(pkg)) {
                            packages.add(pkg);
                        }
                    } finally {
                    }
                }
                if (cursor != null) {
                    cursor.close();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "readFromGamesPPTable: msg=" + e.getMessage());
            }
        }
        return packages;
    }

    private HashSet<String> readFromGamesTouchOptTable() {
        HashSet<String> packages = new HashSet<>();
        if (this.mActiveDatabase != null && this.mActiveDatabase.isOpen()) {
            try {
                Cursor cursor = this.mActiveDatabase.rawQuery(SQL_SELECT_ALL_GAMES_TOUCH_OPT, null);
                while (cursor != null) {
                    try {
                        if (!cursor.moveToNext()) {
                            break;
                        }
                        int columnIndex = cursor.getColumnIndex("game_package");
                        String pkg = columnIndex >= 0 ? cursor.getString(columnIndex) : null;
                        int columnIndex2 = cursor.getColumnIndex("game_switch");
                        short enable = columnIndex2 >= 0 ? cursor.getShort(columnIndex2) : (short) 0;
                        VSlog.i(TAG, "readFromGamesTouchOptTable: pkg=" + pkg + ", enable=" + ((int) enable));
                        if (!TextUtils.isEmpty(pkg) && enable == 1 && TouchOptPackageConfig.supportTouchOptForCurrentModel(pkg)) {
                            packages.add(pkg);
                        }
                    } finally {
                    }
                }
                if (cursor != null) {
                    cursor.close();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "readFromGamesTouchOptTable: msg=" + e.getMessage());
            }
        }
        return packages;
    }

    private HashSet<String> readFromGamesMEMCGlesTable() {
        HashSet<String> packages = new HashSet<>();
        if (this.mActiveDatabase != null && this.mActiveDatabase.isOpen()) {
            try {
                Cursor cursor = this.mActiveDatabase.rawQuery(SQL_SELECT_ALL_GAMES_MEMC_GLES, null);
                while (cursor != null) {
                    try {
                        if (!cursor.moveToNext()) {
                            break;
                        }
                        int columnIndex = cursor.getColumnIndex("game_package");
                        String pkg = columnIndex >= 0 ? cursor.getString(columnIndex) : null;
                        int columnIndex2 = cursor.getColumnIndex("game_switch");
                        short enable = columnIndex2 >= 0 ? cursor.getShort(columnIndex2) : (short) 0;
                        VSlog.i(TAG, "readFromGamesMEMCGlesTable: pkg=" + pkg + ", enable=" + ((int) enable));
                        if (!TextUtils.isEmpty(pkg) && enable == 1 && MEMCPackageConfig.supportMEMCGlesForCurrentModel(pkg)) {
                            packages.add(pkg);
                        }
                    } finally {
                    }
                }
                if (cursor != null) {
                    cursor.close();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "readFromGamesMEMCGlesTable: msg=" + e.getMessage());
            }
        }
        return packages;
    }

    private HashSet<String> readFromGamesMEMCVulkanTable() {
        HashSet<String> packages = new HashSet<>();
        if (this.mActiveDatabase != null && this.mActiveDatabase.isOpen()) {
            try {
                Cursor cursor = this.mActiveDatabase.rawQuery(SQL_SELECT_ALL_GAMES_MEMC_VULKAN, null);
                while (cursor != null) {
                    try {
                        if (!cursor.moveToNext()) {
                            break;
                        }
                        int columnIndex = cursor.getColumnIndex("game_package");
                        String pkg = columnIndex >= 0 ? cursor.getString(columnIndex) : null;
                        int columnIndex2 = cursor.getColumnIndex("game_switch");
                        short enable = columnIndex2 >= 0 ? cursor.getShort(columnIndex2) : (short) 0;
                        VSlog.i(TAG, "readFromGamesMEMCVulkanTable: pkg=" + pkg + ", enable=" + ((int) enable));
                        if (!TextUtils.isEmpty(pkg) && enable == 1 && MEMCPackageConfig.supportMEMCVulkanForCurrentModel(pkg)) {
                            packages.add(pkg);
                        }
                    } finally {
                    }
                }
                if (cursor != null) {
                    cursor.close();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "readFromGamesMEMCVulkanTable: msg=" + e.getMessage());
            }
        }
        return packages;
    }

    private HashSet<String> readFromGamesVAAGlesTable() {
        HashSet<String> packages = new HashSet<>();
        if (this.mActiveDatabase != null && this.mActiveDatabase.isOpen()) {
            try {
                Cursor cursor = this.mActiveDatabase.rawQuery(SQL_SELECT_ALL_GAMES_VAA_GLES, null);
                while (cursor != null) {
                    try {
                        if (!cursor.moveToNext()) {
                            break;
                        }
                        int columnIndex = cursor.getColumnIndex("game_package");
                        String pkg = columnIndex >= 0 ? cursor.getString(columnIndex) : null;
                        int columnIndex2 = cursor.getColumnIndex("game_switch");
                        short enable = columnIndex2 >= 0 ? cursor.getShort(columnIndex2) : (short) 0;
                        VSlog.i(TAG, "readFromGamesVAAGlesTable: pkg=" + pkg + ", enable=" + ((int) enable));
                        if (!TextUtils.isEmpty(pkg) && enable == 1 && VAAPackageConfig.supportVAAGlesForCurrentModel(pkg)) {
                            packages.add(pkg);
                        }
                    } finally {
                    }
                }
                if (cursor != null) {
                    cursor.close();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "readFromGamesVAAGlesTable: msg=" + e.getMessage());
            }
        }
        return packages;
    }

    private HashSet<String> readFromGamesVAAVulkanTable() {
        HashSet<String> packages = new HashSet<>();
        if (this.mActiveDatabase != null && this.mActiveDatabase.isOpen()) {
            try {
                Cursor cursor = this.mActiveDatabase.rawQuery(SQL_SELECT_ALL_GAMES_VAA_VULKAN, null);
                while (cursor != null) {
                    try {
                        if (!cursor.moveToNext()) {
                            break;
                        }
                        int columnIndex = cursor.getColumnIndex("game_package");
                        String pkg = columnIndex >= 0 ? cursor.getString(columnIndex) : null;
                        int columnIndex2 = cursor.getColumnIndex("game_switch");
                        short enable = columnIndex2 >= 0 ? cursor.getShort(columnIndex2) : (short) 0;
                        VSlog.i(TAG, "readFromGamesVAAVulkanTable: pkg=" + pkg + ", enable=" + ((int) enable));
                        if (!TextUtils.isEmpty(pkg) && enable == 1 && VAAPackageConfig.supportVAAVulkanForCurrentModel(pkg)) {
                            packages.add(pkg);
                        }
                    } finally {
                    }
                }
                if (cursor != null) {
                    cursor.close();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "readFromGamesVAAVulkanTable: msg=" + e.getMessage());
            }
        }
        return packages;
    }

    private void readAllGamesExtInfo() {
        readFromGamesExtInfoTable();
        readAllGamesShader();
        readAllGamesLabel();
        readAllGamesMemcConfig();
        readAllGamesLabelSet();
    }

    private void readFromGamesExtInfoTable() {
        Map<String, GameExtInfoRecord> extInfoRecords = new HashMap<>();
        if (this.mActiveDatabase != null && this.mActiveDatabase.isOpen()) {
            try {
                String str = null;
                Cursor cursor = this.mActiveDatabase.rawQuery(SQL_SELECT_ALL_GAMES_EXT_INFO, null);
                while (cursor != null) {
                    try {
                        if (!cursor.moveToNext()) {
                            break;
                        }
                        int columnIndex = cursor.getColumnIndex("game_package");
                        String pkg = columnIndex >= 0 ? cursor.getString(columnIndex) : str;
                        int columnIndex2 = cursor.getColumnIndex("shader_table");
                        String shaderTable = columnIndex2 >= 0 ? cursor.getString(columnIndex2) : str;
                        int columnIndex3 = cursor.getColumnIndex("label_table");
                        String labelTable = columnIndex3 >= 0 ? cursor.getString(columnIndex3) : str;
                        int columnIndex4 = cursor.getColumnIndex("memc_config_table");
                        String memcConfigTable = columnIndex4 >= 0 ? cursor.getString(columnIndex4) : str;
                        int columnIndex5 = cursor.getColumnIndex("label_set_table");
                        String labelSetTable = columnIndex5 >= 0 ? cursor.getString(columnIndex5) : str;
                        VSlog.i(TAG, "readFromGamesExtInfoTable: pkg=" + pkg + ", shaderTable=" + shaderTable + ", labelTable=" + labelTable + ", memcConfigTable=" + memcConfigTable + ", labelSetTable=" + labelSetTable);
                        if (!TextUtils.isEmpty(pkg)) {
                            extInfoRecords.put(pkg, new GameExtInfoRecord(pkg, shaderTable, labelTable, memcConfigTable, labelSetTable));
                        }
                        str = null;
                    } finally {
                    }
                }
                if (cursor != null) {
                    cursor.close();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "readFromGamesExtInfoTable: msg=" + e.getMessage());
            }
        }
        synchronized (this.mLock) {
            this.mExtInfoRecords.clear();
            this.mExtInfoRecords.putAll(extInfoRecords);
        }
    }

    private void readAllGamesShader() {
        HashSet<String> shaderTables = new HashSet<>();
        synchronized (this.mLock) {
            for (GameExtInfoRecord r : this.mExtInfoRecords.values()) {
                if (!TextUtils.isEmpty(r.mShaderTable)) {
                    shaderTables.add(r.mShaderTable);
                }
            }
        }
        Map<String, Map<String, GameShaderRecord>> pkgShaderRecords = new HashMap<>();
        Iterator<String> it = shaderTables.iterator();
        while (it.hasNext()) {
            String shaderTable = it.next();
            if (!TextUtils.isEmpty(shaderTable)) {
                Map<String, GameShaderRecord> shaderRecords = readFromShaderTable(shaderTable);
                if (!shaderRecords.isEmpty()) {
                    pkgShaderRecords.put(shaderTable, shaderRecords);
                }
            }
        }
        synchronized (this.mLock) {
            this.mPkgShaderRecords.clear();
            this.mPkgShaderRecords.putAll(pkgShaderRecords);
        }
    }

    private void readAllGamesLabel() {
        HashSet<String> labelTables = new HashSet<>();
        synchronized (this.mLock) {
            for (GameExtInfoRecord r : this.mExtInfoRecords.values()) {
                if (!TextUtils.isEmpty(r.mLabelTable)) {
                    labelTables.add(r.mLabelTable);
                }
            }
        }
        Map<String, Map<String, GameLabelRecord>> pkgLabelRecords = new HashMap<>();
        Iterator<String> it = labelTables.iterator();
        while (it.hasNext()) {
            String labelTable = it.next();
            if (!TextUtils.isEmpty(labelTable)) {
                Map<String, GameLabelRecord> labelRecords = readFromLabelTable(labelTable);
                if (!labelRecords.isEmpty()) {
                    pkgLabelRecords.put(labelTable, labelRecords);
                }
            }
        }
        synchronized (this.mLock) {
            this.mPkgLabelRecords.clear();
            this.mPkgLabelRecords.putAll(pkgLabelRecords);
        }
    }

    private void readAllGamesMemcConfig() {
        HashSet<String> memcConfigTables = new HashSet<>();
        synchronized (this.mLock) {
            for (GameExtInfoRecord r : this.mExtInfoRecords.values()) {
                if (!TextUtils.isEmpty(r.mMemcConfigTable)) {
                    memcConfigTables.add(r.mMemcConfigTable);
                }
            }
        }
        Map<String, Map<String, GameMemcConfigRecord>> pkgMemcConfigRecords = new HashMap<>();
        Iterator<String> it = memcConfigTables.iterator();
        while (it.hasNext()) {
            String memcConfigTable = it.next();
            if (!TextUtils.isEmpty(memcConfigTable)) {
                Map<String, GameMemcConfigRecord> memcConfigRecords = readFromMemcConfigTable(memcConfigTable);
                if (!memcConfigRecords.isEmpty()) {
                    pkgMemcConfigRecords.put(memcConfigTable, memcConfigRecords);
                }
            }
        }
        synchronized (this.mLock) {
            this.mPkgMemcConfigRecords.clear();
            this.mPkgMemcConfigRecords.putAll(pkgMemcConfigRecords);
        }
    }

    private void readAllGamesLabelSet() {
        HashSet<String> labelSetTables = new HashSet<>();
        synchronized (this.mLock) {
            for (GameExtInfoRecord r : this.mExtInfoRecords.values()) {
                if (!TextUtils.isEmpty(r.mLabelSetTable)) {
                    labelSetTables.add(r.mLabelSetTable);
                }
            }
        }
        Map<String, Map<String, GameLabelSetRecord>> pkgLabelSetRecords = new HashMap<>();
        Iterator<String> it = labelSetTables.iterator();
        while (it.hasNext()) {
            String labelSetTable = it.next();
            if (!TextUtils.isEmpty(labelSetTable)) {
                Map<String, GameLabelSetRecord> labelSetRecords = readFromLabelSetTable(labelSetTable);
                if (!labelSetRecords.isEmpty()) {
                    pkgLabelSetRecords.put(labelSetTable, labelSetRecords);
                }
            }
        }
        synchronized (this.mLock) {
            this.mPkgLabelSetRecords.clear();
            this.mPkgLabelSetRecords.putAll(pkgLabelSetRecords);
        }
    }

    private Map<String, GameShaderRecord> readFromShaderTable(String table) {
        Map<String, GameShaderRecord> shaderRecords = new HashMap<>();
        if (!TextUtils.isEmpty(table) && this.mActiveDatabase != null && this.mActiveDatabase.isOpen()) {
            String sql = String.format("select * from %s", table);
            try {
                Cursor cursor = this.mActiveDatabase.rawQuery(sql, null);
                while (cursor != null) {
                    try {
                        if (!cursor.moveToNext()) {
                            break;
                        }
                        int columnIndex = cursor.getColumnIndex("shader_id");
                        String shaderName = columnIndex >= 0 ? cursor.getString(columnIndex) : null;
                        int columnIndex2 = cursor.getColumnIndex("shader_code");
                        byte[] data = columnIndex2 >= 0 ? cursor.getBlob(columnIndex2) : null;
                        if (!TextUtils.isEmpty(shaderName) && data != null && data.length > 0) {
                            shaderRecords.put(shaderName, new GameShaderRecord(shaderName, data));
                        }
                    } finally {
                    }
                }
                if (cursor != null) {
                    cursor.close();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "readFromShaderTable: msg=" + e.getMessage());
            }
        }
        return shaderRecords;
    }

    private Map<String, GameLabelRecord> readFromLabelTable(String table) {
        Map<String, GameLabelRecord> labelRecords = new HashMap<>();
        if (!TextUtils.isEmpty(table) && this.mActiveDatabase != null && this.mActiveDatabase.isOpen()) {
            String sql = String.format("select * from %s", table);
            try {
                Cursor cursor = this.mActiveDatabase.rawQuery(sql, null);
                while (cursor != null) {
                    try {
                        if (!cursor.moveToNext()) {
                            break;
                        }
                        int columnIndex = cursor.getColumnIndex("label_name");
                        String labelName = columnIndex >= 0 ? cursor.getString(columnIndex) : null;
                        int columnIndex2 = cursor.getColumnIndex("label_value");
                        String labelValue = columnIndex2 >= 0 ? cursor.getString(columnIndex2) : null;
                        if (!TextUtils.isEmpty(labelName) && !TextUtils.isEmpty(labelValue)) {
                            labelRecords.put(labelName, new GameLabelRecord(labelName, labelValue));
                        }
                    } finally {
                    }
                }
                if (cursor != null) {
                    cursor.close();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "readFromLabelTable: msg=" + e.getMessage());
            }
        }
        return labelRecords;
    }

    private Map<String, GameMemcConfigRecord> readFromMemcConfigTable(String table) {
        Map<String, GameMemcConfigRecord> memcConfigRecords = new HashMap<>();
        if (!TextUtils.isEmpty(table) && this.mActiveDatabase != null && this.mActiveDatabase.isOpen()) {
            String sql = String.format("select * from %s", table);
            try {
                Cursor cursor = this.mActiveDatabase.rawQuery(sql, null);
                while (cursor != null) {
                    try {
                        if (!cursor.moveToNext()) {
                            break;
                        }
                        int columnIndex = cursor.getColumnIndex("memc_config_name");
                        String memcConfigName = columnIndex >= 0 ? cursor.getString(columnIndex) : null;
                        int columnIndex2 = cursor.getColumnIndex("memc_config_data");
                        byte[] memcConfigData = columnIndex2 >= 0 ? cursor.getBlob(columnIndex2) : null;
                        if (!TextUtils.isEmpty(memcConfigName) && memcConfigData != null && memcConfigData.length > 0) {
                            memcConfigRecords.put(memcConfigName, new GameMemcConfigRecord(memcConfigName, memcConfigData));
                        }
                    } finally {
                    }
                }
                if (cursor != null) {
                    cursor.close();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "readFromMemcConfigTable: msg=" + e.getMessage());
            }
        }
        return memcConfigRecords;
    }

    private Map<String, GameLabelSetRecord> readFromLabelSetTable(String table) {
        Map<String, GameLabelSetRecord> labelSetRecords = new HashMap<>();
        if (!TextUtils.isEmpty(table) && this.mActiveDatabase != null && this.mActiveDatabase.isOpen()) {
            String sql = String.format("select * from %s", table);
            try {
                Cursor cursor = this.mActiveDatabase.rawQuery(sql, null);
                while (cursor != null) {
                    try {
                        if (!cursor.moveToNext()) {
                            break;
                        }
                        int columnIndex = cursor.getColumnIndex("label_set_name");
                        String labelSetName = columnIndex >= 0 ? cursor.getString(columnIndex) : null;
                        int columnIndex2 = cursor.getColumnIndex("label_set_value");
                        String labelSetValue = columnIndex2 >= 0 ? cursor.getString(columnIndex2) : null;
                        if (!TextUtils.isEmpty(labelSetName) && !TextUtils.isEmpty(labelSetValue)) {
                            labelSetRecords.put(labelSetName, new GameLabelSetRecord(labelSetName, labelSetValue));
                        }
                    } finally {
                    }
                }
                if (cursor != null) {
                    cursor.close();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "readFromLabelSetTable: msg=" + e.getMessage());
            }
        }
        return labelSetRecords;
    }

    private void readFromDebugDataTable() {
        Map<String, GameDebugDataRecord> debugDataRecords = new HashMap<>();
        if (this.mActiveDatabase != null && this.mActiveDatabase.isOpen()) {
            try {
                Cursor cursor = this.mActiveDatabase.rawQuery(SQL_SELECT_ALL_DEBUG_DATA, null);
                while (cursor != null) {
                    try {
                        if (!cursor.moveToNext()) {
                            break;
                        }
                        int columnIndex = cursor.getColumnIndex("data_id");
                        String dataId = columnIndex >= 0 ? cursor.getString(columnIndex) : null;
                        int columnIndex2 = cursor.getColumnIndex("data");
                        byte[] data = columnIndex2 >= 0 ? cursor.getBlob(columnIndex2) : null;
                        if (!TextUtils.isEmpty(dataId) && data != null && data.length > 0) {
                            debugDataRecords.put(dataId, new GameDebugDataRecord(dataId, data));
                        }
                    } finally {
                    }
                }
                if (cursor != null) {
                    cursor.close();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "readFromDebugDataTable: msg=" + e.getMessage());
            }
        }
        synchronized (this.mLock) {
            this.mDebugDataRecords.clear();
            this.mDebugDataRecords.putAll(debugDataRecords);
        }
    }

    private void readFromGamesSignatureTable() {
        Map<String, GameSignatureRecord> signatureRecords = new HashMap<>();
        if (this.mActiveDatabase != null && this.mActiveDatabase.isOpen()) {
            try {
                Cursor cursor = this.mActiveDatabase.rawQuery(SQL_SELECT_ALL_GAMES_SIGNATURE, null);
                while (cursor != null) {
                    try {
                        if (!cursor.moveToNext()) {
                            break;
                        }
                        int columnIndex = cursor.getColumnIndex("game_package");
                        String pkg = columnIndex >= 0 ? cursor.getString(columnIndex) : null;
                        int columnIndex2 = cursor.getColumnIndex("signature_digest");
                        String signatureDigest = columnIndex2 >= 0 ? cursor.getString(columnIndex2) : null;
                        if (!TextUtils.isEmpty(pkg) && !TextUtils.isEmpty(signatureDigest)) {
                            signatureRecords.put(pkg, new GameSignatureRecord(pkg, signatureDigest));
                        }
                    } finally {
                    }
                }
                if (cursor != null) {
                    cursor.close();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "readFromGamesSignatureTable: msg=" + e.getMessage());
            }
        }
        synchronized (this.mLock) {
            this.mSignatureRecords.clear();
            this.mSignatureRecords.putAll(signatureRecords);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:73:0x00e8 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:79:0x00ef A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:94:? A[SYNTHETIC] */
    /* renamed from: updateDataFromUnifiedConfig, reason: merged with bridge method [inline-methods] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void lambda$systemReady$1() throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 245
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.game.db.DbManager.lambda$systemReady$1():void");
    }

    private static boolean saveDecryptedZip(byte[] fileContent, String name) throws IOException {
        if (fileContent == null || TextUtils.isEmpty(name)) {
            return false;
        }
        FileOutputStream fos = null;
        try {
            try {
                fos = new FileOutputStream(name);
                fos.write(fileContent);
                fos.flush();
                try {
                    fos.close();
                    return true;
                } catch (Exception e) {
                    VSlog.e(TAG, "saveDecryptedZip: msg=" + e.getMessage());
                    return true;
                }
            } catch (Throwable th) {
                if (fos != null) {
                    try {
                        fos.close();
                    } catch (Exception e2) {
                        VSlog.e(TAG, "saveDecryptedZip: msg=" + e2.getMessage());
                    }
                }
                throw th;
            }
        } catch (Exception e3) {
            VSlog.e(TAG, "saveDecryptedZip: msg=" + e3.getMessage());
            if (fos != null) {
                try {
                    fos.close();
                } catch (Exception e4) {
                    VSlog.e(TAG, "saveDecryptedZip: msg=" + e4.getMessage());
                }
            }
            return false;
        }
    }

    public void onPackageAddedOrRemoved(String action, String pkgName) {
    }

    public byte[] readShaderContent(String pkgName, String shaderName) {
        synchronized (this.mLock) {
            GameExtInfoRecord r = this.mExtInfoRecords.get(pkgName);
            if (r == null) {
                return null;
            }
            String table = r.mShaderTable;
            if (TextUtils.isEmpty(table)) {
                return null;
            }
            Map<String, GameShaderRecord> shaderRecords = this.mPkgShaderRecords.get(table);
            if (shaderRecords == null) {
                return null;
            }
            GameShaderRecord sr = shaderRecords.get(shaderName);
            if (sr == null) {
                return null;
            }
            return sr.mShaderData;
        }
    }

    public int getShaderVersion(String pkgName) {
        int i;
        synchronized (this.mLock) {
            GameVSRGLESRecord r = this.mVSRGLESRecords.get(pkgName);
            i = r != null ? r.mShaderVersion : -1;
        }
        return i;
    }

    public String getResourceLabel(String pkgName, String labelName) {
        synchronized (this.mLock) {
            GameExtInfoRecord r = this.mExtInfoRecords.get(pkgName);
            if (r == null) {
                return null;
            }
            String table = r.mLabelTable;
            if (TextUtils.isEmpty(table)) {
                return null;
            }
            Map<String, GameLabelRecord> labelRecords = this.mPkgLabelRecords.get(table);
            if (labelRecords == null) {
                return null;
            }
            GameLabelRecord lr = labelRecords.get(labelName);
            if (lr == null) {
                return null;
            }
            return lr.mLabelValue;
        }
    }

    public byte[] getMemcConfig(String pkgName, String memcConfigName) {
        synchronized (this.mLock) {
            GameExtInfoRecord r = this.mExtInfoRecords.get(pkgName);
            if (r == null) {
                return null;
            }
            String table = r.mMemcConfigTable;
            if (TextUtils.isEmpty(table)) {
                return null;
            }
            Map<String, GameMemcConfigRecord> memcConfigRecords = this.mPkgMemcConfigRecords.get(table);
            if (memcConfigRecords == null) {
                return null;
            }
            GameMemcConfigRecord mcr = memcConfigRecords.get(memcConfigName);
            if (mcr == null) {
                return null;
            }
            return mcr.mMemcConfigData;
        }
    }

    public String getResourceLabelSet(String pkgName, String labelSetName) {
        synchronized (this.mLock) {
            GameExtInfoRecord r = this.mExtInfoRecords.get(pkgName);
            if (r == null) {
                return null;
            }
            String table = r.mLabelSetTable;
            if (TextUtils.isEmpty(table)) {
                return null;
            }
            Map<String, GameLabelSetRecord> labelSetRecords = this.mPkgLabelSetRecords.get(table);
            if (labelSetRecords == null) {
                return null;
            }
            GameLabelSetRecord lsr = labelSetRecords.get(labelSetName);
            if (lsr == null) {
                return null;
            }
            return lsr.mLabelSetValue;
        }
    }

    public byte[] getDebugData(String pkgName, String dataId) {
        if (!checkCallingSignatureDigest(pkgName, dataId)) {
            return null;
        }
        synchronized (this.mLock) {
            GameDebugDataRecord r = this.mDebugDataRecords.get(dataId);
            if (r == null) {
                return null;
            }
            return r.mData;
        }
    }

    private boolean checkCallingSignatureDigest(String pkgName, String dataId) throws PackageManager.NameNotFoundException {
        String targetSignatureDigest;
        if (!"debug001".equals(dataId)) {
            return true;
        }
        String callingSignatureDigest = this.mService.getCallingSignatureDigest(pkgName);
        synchronized (this.mLock) {
            GameSignatureRecord r = this.mSignatureRecords.get(pkgName);
            targetSignatureDigest = r != null ? r.mSignatureDigest : null;
        }
        if (TextUtils.isEmpty(targetSignatureDigest)) {
            return true;
        }
        return targetSignatureDigest.equals(callingSignatureDigest);
    }

    public void dump(PrintWriter pw, String[] args) {
        pw.println("DB MANAGER (dumpsys game_manager db)");
        pw.println();
        if (args.length == 0) {
            dumpActiveDbInfo(pw);
            dumpGamesExtInfo(pw, null);
            dumpDebugData(pw);
            dumpGamesSignature(pw);
            return;
        }
        String cmd = args[0];
        if ("basic".equals(cmd)) {
            dumpActiveDbInfo(pw);
            return;
        }
        if ("ext_info".equals(cmd)) {
            dumpActiveDbInfo(pw);
            String pkgName = args.length >= 2 ? args[1] : null;
            dumpGamesExtInfo(pw, pkgName);
            return;
        }
        if ("debug_data".equals(cmd)) {
            dumpActiveDbInfo(pw);
            dumpDebugData(pw);
            return;
        }
        if ("sign".equals(cmd)) {
            dumpActiveDbInfo(pw);
            dumpGamesSignature(pw);
        } else {
            if ("update_data".equals(cmd)) {
                final Object lock = new Object();
                this.mDBHandler.post(new Runnable() { // from class: com.vivo.services.game.db.DbManager$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() throws Throwable {
                        this.f$0.lambda$dump$2(lock);
                    }
                });
                synchronized (lock) {
                    try {
                        lock.wait(1000L);
                    } catch (Exception e) {
                    }
                }
                dumpActiveDbInfo(pw);
                return;
            }
            pw.println("Unknown cmd: " + cmd);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dump$2(Object lock) throws Throwable {
        updateData(false);
        synchronized (lock) {
            lock.notify();
        }
    }

    private void dumpActiveDbInfo(PrintWriter pw) {
        if (this.mActiveDatabase != null) {
            pw.println("Active Database Info:");
            pw.println();
            pw.println("path=" + this.mActiveDatabase.getPath());
            pw.println("version=" + getVersion(this.mActiveDatabase));
            pw.println("isOpen=" + this.mActiveDatabase.isOpen());
            pw.println("isReadOnly=" + this.mActiveDatabase.isReadOnly());
        } else {
            pw.println("No Active Database.");
        }
        pw.println();
    }

    private void dumpGamesExtInfo(PrintWriter pw, String pkgName) throws Throwable {
        String space;
        Iterator<GameExtInfoRecord> it;
        DbManager dbManager = this;
        pw.println();
        synchronized (dbManager.mLock) {
            try {
                try {
                    if (dbManager.mExtInfoRecords.size() > 0) {
                        pw.println("Game Ext Info:");
                        pw.println();
                        int extInfoCount = 1;
                        String space2 = "  ";
                        Iterator<GameExtInfoRecord> it2 = dbManager.mExtInfoRecords.values().iterator();
                        while (it2.hasNext()) {
                            GameExtInfoRecord r = it2.next();
                            if (TextUtils.isEmpty(pkgName) || pkgName.equals(r.mPkgName)) {
                                String shaderTable = r.mShaderTable;
                                String labelTable = r.mLabelTable;
                                String memcConfigTable = r.mMemcConfigTable;
                                String labelSetTable = r.mLabelSetTable;
                                int extInfoCount2 = extInfoCount + 1;
                                pw.println(String.format("%d [%s]", Integer.valueOf(extInfoCount), r.mPkgName));
                                pw.println();
                                pw.println("  shaderTable=" + shaderTable);
                                pw.println();
                                if (TextUtils.isEmpty(shaderTable)) {
                                    space = space2;
                                } else {
                                    Map<String, GameShaderRecord> shaderRecords = dbManager.mPkgShaderRecords.get(shaderTable);
                                    if (shaderRecords != null && !shaderRecords.isEmpty()) {
                                        int shaderCount = 1;
                                        for (GameShaderRecord sr : shaderRecords.values()) {
                                            int shaderCount2 = shaderCount + 1;
                                            Integer numValueOf = Integer.valueOf(shaderCount);
                                            String space3 = space2;
                                            String space4 = sr.mShaderName;
                                            pw.println(String.format("  - (%d) %s", numValueOf, space4));
                                            shaderRecords = shaderRecords;
                                            shaderCount = shaderCount2;
                                            space2 = space3;
                                        }
                                        space = space2;
                                    } else {
                                        space = space2;
                                        pw.println("  No Shader.");
                                    }
                                    pw.println();
                                }
                                pw.println("  labelTable=" + labelTable);
                                pw.println();
                                if (TextUtils.isEmpty(labelTable)) {
                                    it = it2;
                                } else {
                                    Map<String, GameLabelRecord> labelRecords = dbManager.mPkgLabelRecords.get(labelTable);
                                    if (labelRecords != null && !labelRecords.isEmpty()) {
                                        int labelCount = 1;
                                        for (GameLabelRecord lr : labelRecords.values()) {
                                            pw.println(String.format("  - (%d) %s => %s", Integer.valueOf(labelCount), lr.mLabelName, lr.mLabelValue));
                                            labelCount++;
                                            labelRecords = labelRecords;
                                            it2 = it2;
                                        }
                                        it = it2;
                                    } else {
                                        it = it2;
                                        pw.println("  No Label.");
                                    }
                                    pw.println();
                                }
                                pw.println("  memcConfigTable=" + memcConfigTable);
                                pw.println();
                                if (!TextUtils.isEmpty(memcConfigTable)) {
                                    Map<String, GameMemcConfigRecord> memcConfigRecords = dbManager.mPkgMemcConfigRecords.get(memcConfigTable);
                                    if (memcConfigRecords != null && !memcConfigRecords.isEmpty()) {
                                        int memcConfigCount = 1;
                                        for (Iterator<GameMemcConfigRecord> it3 = memcConfigRecords.values().iterator(); it3.hasNext(); it3 = it3) {
                                            GameMemcConfigRecord mcr = it3.next();
                                            int size = mcr.mMemcConfigData != null ? mcr.mMemcConfigData.length : -1;
                                            pw.println(String.format("  - (%d) %s => %d Bytes", Integer.valueOf(memcConfigCount), mcr.mMemcConfigName, Integer.valueOf(size)));
                                            memcConfigCount++;
                                            memcConfigRecords = memcConfigRecords;
                                        }
                                    } else {
                                        pw.println("  No Memc Config.");
                                    }
                                    pw.println();
                                }
                                pw.println("  labelSetTable=" + labelSetTable);
                                pw.println();
                                if (!TextUtils.isEmpty(labelSetTable)) {
                                    Map<String, GameLabelSetRecord> labelSetRecords = dbManager.mPkgLabelSetRecords.get(labelSetTable);
                                    if (labelSetRecords != null && !labelSetRecords.isEmpty()) {
                                        int labelSetCount = 1;
                                        for (GameLabelSetRecord lsr : labelSetRecords.values()) {
                                            pw.println(String.format("  - (%d) %s => %s", Integer.valueOf(labelSetCount), lsr.mLabelSetName, lsr.mLabelSetValue));
                                            labelSetCount++;
                                            labelSetRecords = labelSetRecords;
                                        }
                                    } else {
                                        pw.println("  No Label Set.");
                                    }
                                    pw.println();
                                }
                                dbManager = this;
                                extInfoCount = extInfoCount2;
                                space2 = space;
                                it2 = it;
                            }
                        }
                        if (extInfoCount == 1) {
                            pw.println(String.format("No Game Ext Info found for [%s]", pkgName));
                        }
                    } else {
                        pw.println("No Game Ext Info.");
                    }
                    pw.println();
                } catch (Throwable th) {
                    th = th;
                    throw th;
                }
            } catch (Throwable th2) {
                th = th2;
                throw th;
            }
        }
    }

    private void dumpDebugData(PrintWriter pw) {
        pw.println();
        synchronized (this.mLock) {
            if (this.mDebugDataRecords.size() > 0) {
                pw.println("Debug Data:");
                pw.println();
                int debugDataCount = 1;
                for (GameDebugDataRecord r : this.mDebugDataRecords.values()) {
                    int dataSize = r.mData != null ? r.mData.length : -1;
                    pw.println(String.format("(%d) %s => %d Bytes", Integer.valueOf(debugDataCount), r.mDataId, Integer.valueOf(dataSize)));
                    debugDataCount++;
                }
            } else {
                pw.println("No Debug Data.");
            }
        }
        pw.println();
    }

    private void dumpGamesSignature(PrintWriter pw) {
        pw.println();
        synchronized (this.mLock) {
            if (this.mSignatureRecords.size() > 0) {
                pw.println("Game Signature:");
                pw.println();
                int signatureCount = 1;
                for (GameSignatureRecord r : this.mSignatureRecords.values()) {
                    pw.println(String.format("(%d) %s => %s", Integer.valueOf(signatureCount), r.mPkgName, r.mSignatureDigest));
                    signatureCount++;
                }
            } else {
                pw.println("No Game Signature.");
            }
        }
        pw.println();
    }

    private static final class GameVSRGLESRecord {
        private final String mPkgName;
        private final int mShaderVersion;

        private GameVSRGLESRecord(String pkgName, int shaderVersion) {
            this.mPkgName = pkgName;
            this.mShaderVersion = shaderVersion;
        }
    }

    private static final class GameExtInfoRecord {
        private final String mLabelSetTable;
        private final String mLabelTable;
        private final String mMemcConfigTable;
        private final String mPkgName;
        private final String mShaderTable;

        private GameExtInfoRecord(String pkgName, String shaderTable, String labelTable, String memcConfigTable, String labelSetTable) {
            this.mPkgName = pkgName;
            this.mShaderTable = shaderTable;
            this.mLabelTable = labelTable;
            this.mMemcConfigTable = memcConfigTable;
            this.mLabelSetTable = labelSetTable;
        }
    }

    private static final class GameShaderRecord {
        private final byte[] mShaderData;
        private final String mShaderName;

        private GameShaderRecord(String shaderName, byte[] data) {
            this.mShaderName = shaderName;
            this.mShaderData = data;
        }
    }

    private static final class GameLabelRecord {
        private final String mLabelName;
        private final String mLabelValue;

        private GameLabelRecord(String labelName, String labelValue) {
            this.mLabelName = labelName;
            this.mLabelValue = labelValue;
        }
    }

    private static final class GameMemcConfigRecord {
        private final byte[] mMemcConfigData;
        private final String mMemcConfigName;

        private GameMemcConfigRecord(String memcConfigName, byte[] memcConfigData) {
            this.mMemcConfigName = memcConfigName;
            this.mMemcConfigData = memcConfigData;
        }
    }

    private static final class GameLabelSetRecord {
        private final String mLabelSetName;
        private final String mLabelSetValue;

        private GameLabelSetRecord(String labelSetName, String labelSetValue) {
            this.mLabelSetName = labelSetName;
            this.mLabelSetValue = labelSetValue;
        }
    }

    private static final class GameDebugDataRecord {
        private final byte[] mData;
        private final String mDataId;

        private GameDebugDataRecord(String dataId, byte[] data) {
            this.mDataId = dataId;
            this.mData = data;
        }
    }

    private static final class GameSignatureRecord {
        private final String mPkgName;
        private final String mSignatureDigest;

        private GameSignatureRecord(String pkgName, String signatureDigest) {
            this.mPkgName = pkgName;
            this.mSignatureDigest = signatureDigest;
        }
    }
}
