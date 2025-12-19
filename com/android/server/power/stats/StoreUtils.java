package com.android.server.power.stats;

import android.os.BatteryManager;
import android.os.FileUtils;
import android.os.Parcel;
import android.os.SystemClock;
import android.util.AtomicFile;
import android.util.Pair;
import com.android.server.power.stats.LogUtils;
import com.android.server.power.stats.PowerUtils;
import com.android.server.power.stats.VivoPkgHelper;
import com.android.server.power.stats.dev.BatteryLevelInfo;
import com.android.server.power.stats.dev.ScreenCalc;
import com.android.server.power.stats.dev.SpecialCalc;
import com.android.server.wm.VivoMultiWindowConfig;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;

/* loaded from: classes.dex */
public final class StoreUtils {
    public static final String BIN_FILE_SUFFIX = ".bin";
    public static final String DATE_STATS_DIR = "/data/system/vivo_battery_stats/datestats/";
    public static final String ERRORS_RECORD_DIR = "/data/system/vivo_battery_stats/errors/";
    public static final String JOURNAL_ACTIVE_TIME_FILEPATH = "/data/system/vivo_battery_stats/journalactivetime.bin";
    public static final String JOURNAL_APP_POWER_DIR = "/data/system/vivo_battery_stats/journalapppower/";
    public static final String JOURNAL_BATTERY_LEVEL_FILEPATH = "/data/system/vivo_battery_stats/journalbatterylevel.bin";
    public static final String JOURNAL_SHUTDOWN_FILEPATH = "/data/system/vivo_battery_stats/shutdown.bin";
    public static final String LAST_BATTERY_FULL_TIME = "/data/system/vivo_battery_stats/lastbatteryfulltime.bin";
    public static final String LAST_BOOT_UP_TIME = "/data/system/vivo_battery_stats/lastbootuptime.bin";
    public static final String LAST_SHUTDOWN_LEVEL = "/data/system/vivo_battery_stats/lastshutdownlevel.bin";
    public static final String LAST_SHUTDOWN_TIME = "/data/system/vivo_battery_stats/lastshutdowntime.bin";
    public static final long MILLIS_PER_DAY = 86400000;
    public static final long MILLIS_PER_HOUR = 3600000;
    public static final long MILLIS_PER_MINUTE = 60000;
    public static final long MILLIS_PER_SECOND = 1000;
    public static final int POWER_CONSUMPTION_TYPE_APP = 10;
    public static final int POWER_CONSUMPTION_TYPE_DYNAMIC_COMPENSATION = 14;
    public static final int POWER_CONSUMPTION_TYPE_ENHANCED_DISPLAY = 16;
    public static final int POWER_CONSUMPTION_TYPE_ULTRA_HD = 13;
    public static final int POWER_CONSUMPTION_TYPE_VIDEO_FRAME_HARDWARE = 15;
    public static final String POWER_DIR = "/data/system/vivo_battery_stats/";
    public static final String POWER_DIR_OLD = "/data/system/powerdata/";
    private static final String TAG = "VivoBatteryStats";
    public static final String TOTAL_USED_TIME_BEFORE_BATTERY_FULL = "/data/system/vivo_battery_stats/totalusedtimebeforebatteryfull.bin";
    private long curLevel;
    private AtomicFile mJournalActiveTimeFile;
    private AtomicFile mJournalBatteryLevelFile;
    private final List<ShutdownInfo> mShutdown = new ArrayList();
    private ReentrantLock mWriteFileLock;
    private static final StoreUtils sInstance = new StoreUtils();
    private static final DateTimeFormatter TIME_FORMATTER_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US);
    private static final DateTimeFormatter TIME_FORMATTER_SECOND = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US);

    public void init() {
        File powerDir = new File(POWER_DIR);
        if (!powerDir.exists()) {
            if (!powerDir.mkdir()) {
                LogUtils.e("VivoBatteryStats", "mkdir POWER_DIR error", System.currentTimeMillis(), "init");
            }
            FileUtils.setPermissions(powerDir, 493, -1, -1);
        }
        this.mWriteFileLock = new ReentrantLock();
        File batteryLevelStatsFile = new File(JOURNAL_BATTERY_LEVEL_FILEPATH);
        if (!batteryLevelStatsFile.exists()) {
            try {
                if (!batteryLevelStatsFile.createNewFile()) {
                    LogUtils.e("VivoBatteryStats", "createNewFile failed: /data/system/vivo_battery_stats/journalbatterylevel.bin", System.currentTimeMillis(), "init");
                    return;
                }
                this.mJournalBatteryLevelFile = new AtomicFile(batteryLevelStatsFile);
            } catch (IOException e) {
                LogUtils.e("VivoBatteryStats", e.toString() + " createNewFile failed: " + JOURNAL_BATTERY_LEVEL_FILEPATH, System.currentTimeMillis(), "init");
                return;
            }
        } else {
            this.mJournalBatteryLevelFile = new AtomicFile(batteryLevelStatsFile);
            LogUtils.i("VivoBatteryStats", "/data/system/vivo_battery_stats/journalbatterylevel.bin already exists");
        }
        File activeTimeFile = new File(JOURNAL_ACTIVE_TIME_FILEPATH);
        if (!activeTimeFile.exists()) {
            try {
                if (!activeTimeFile.createNewFile()) {
                    LogUtils.e("VivoBatteryStats", "createNewFile failed: /data/system/vivo_battery_stats/journalactivetime.bin", System.currentTimeMillis(), "init");
                    return;
                }
                this.mJournalActiveTimeFile = new AtomicFile(activeTimeFile);
            } catch (IOException e2) {
                LogUtils.e("VivoBatteryStats", e2 + " createNewFile failed: " + JOURNAL_ACTIVE_TIME_FILEPATH, System.currentTimeMillis(), "init");
                return;
            }
        } else {
            this.mJournalActiveTimeFile = new AtomicFile(activeTimeFile);
            LogUtils.i("VivoBatteryStats", "/data/system/vivo_battery_stats/journalactivetime.bin already exists");
        }
        File journalAppPowerDir = new File(JOURNAL_APP_POWER_DIR);
        if (!journalAppPowerDir.exists()) {
            if (!journalAppPowerDir.mkdir()) {
                LogUtils.e("VivoBatteryStats", "mkdir failed: /data/system/vivo_battery_stats/journalapppower/", System.currentTimeMillis(), "init");
            }
            FileUtils.setPermissions(journalAppPowerDir, 488, -1, -1);
        } else {
            LogUtils.i("VivoBatteryStats", "/data/system/vivo_battery_stats/journalapppower/ already exists");
        }
        File dateStatsDir = new File(DATE_STATS_DIR);
        if (!dateStatsDir.exists()) {
            if (!dateStatsDir.mkdir()) {
                LogUtils.e("VivoBatteryStats", "mkdir failed: /data/system/vivo_battery_stats/datestats/", System.currentTimeMillis(), "init");
            }
            FileUtils.setPermissions(dateStatsDir, 488, -1, -1);
        } else {
            LogUtils.i("VivoBatteryStats", "/data/system/vivo_battery_stats/datestats/ already exists");
        }
        File errorsDir = new File(ERRORS_RECORD_DIR);
        if (!errorsDir.exists()) {
            if (!errorsDir.mkdir()) {
                LogUtils.e("VivoBatteryStats", "mkdir failed: /data/system/vivo_battery_stats/errors/", System.currentTimeMillis(), "init");
            }
            FileUtils.setPermissions(errorsDir, 488, -1, -1);
        } else {
            LogUtils.i("VivoBatteryStats", "/data/system/vivo_battery_stats/errors/ already exists");
        }
        File old = new File(POWER_DIR_OLD);
        if (old.exists()) {
            deleteFile(old);
            deleteDir(old);
        }
    }

    public void checkDateDataBeforeShutdown(long now) {
        Map<String, String> paths = getAllDateFile();
        LogUtils.d("VivoBatteryStats", "checkDateDataBeforeShutdown paths = " + paths);
        long oneDayAlgo = now - 86400000;
        if (paths.containsKey(getFormattedDate(oneDayAlgo))) {
            return;
        }
        long todayZero = getTimeFromFormattedSecond(getFormattedDate(now) + " 00:00:00");
        try {
            List<Long> lists = getAllBinFile();
            LogUtils.d("VivoBatteryStats", "checkDateDataBeforeShutdown lists = " + lists);
            int i = 0;
            while (i < lists.size()) {
                if (lists.get(i).longValue() >= todayZero) {
                    lists.remove(i);
                    i--;
                }
                i++;
            }
            int i2 = lists.size();
            if (i2 > 0) {
                doCalcDateData(now, todayZero, lists, paths, 0);
            }
        } catch (Exception e) {
        }
    }

    private void doCalcDateData(long now, long todayZero, List<Long> lists, Map<String, String> paths, int depth) {
        if (lists.size() > 0) {
            long yesterdayTime = now - 86400000;
            String yesterday = getFormattedDate(yesterdayTime);
            if (paths.containsKey(yesterday)) {
                return;
            }
            long yesterdayZero = getTimeFromFormattedSecond(yesterday + " 00:00:00");
            int i = 0;
            boolean doCalc = false;
            while (i < lists.size()) {
                long time = lists.get(i).longValue();
                if (time < todayZero && time >= yesterdayZero) {
                    lists.remove(i);
                    doCalc = true;
                    i--;
                }
                i++;
            }
            if (doCalc) {
                StoreControl.getInstance().writeDateData(yesterdayTime);
            }
            if (lists.size() > 0) {
                int depth2 = depth + 1;
                if (depth2 < 8) {
                    doCalcDateData(yesterdayTime, yesterdayZero, lists, paths, depth2);
                }
            }
        }
    }

    private Map<String, String> getAllDateFile() {
        File[] files;
        Map<String, String> paths = new HashMap<>();
        File datesDir = new File(DATE_STATS_DIR);
        if (datesDir.exists() && (files = datesDir.listFiles()) != null) {
            for (File f : files) {
                String filename = f.getName();
                int index = filename.lastIndexOf("_apppower.bin");
                if (index > 0) {
                    paths.put(filename.substring(0, index), filename);
                }
            }
        }
        return paths;
    }

    private List<Long> getAllBinFile() throws NumberFormatException {
        File[] files;
        List<Long> list = new ArrayList<>();
        File datesDir = new File(JOURNAL_APP_POWER_DIR);
        if (datesDir.exists() && (files = datesDir.listFiles()) != null) {
            for (File f : files) {
                String filename = f.getName();
                int index = filename.lastIndexOf(BIN_FILE_SUFFIX);
                if (index > 0) {
                    try {
                        long time = Long.parseLong(filename.substring(0, index));
                        list.add(Long.valueOf(time));
                    } catch (Exception e) {
                    }
                }
            }
        }
        return list;
    }

    public void writeDateAppPowerToBin(long startTime, long endTime, String path) {
        Map<String, WritePkg> pkgMap = getOneDayData(startTime, endTime);
        if (pkgMap != null) {
            Parcel out = Parcel.obtain();
            writePkgPowerToParcel(out, pkgMap);
            writeBinFile(out, new AtomicFile(new File(DATE_STATS_DIR, path)));
            out.recycle();
        }
    }

    private Map<String, WritePkg> getOneDayData(long startTime, long endTime) throws NumberFormatException {
        int i;
        Map<String, WritePkg> pkgMap = new HashMap<>();
        File journalBatteryStatsDir = new File(JOURNAL_APP_POWER_DIR);
        if (!journalBatteryStatsDir.exists()) {
            LogUtils.e("VivoBatteryStats", "getOneDayData: journalapppower dir not exists!", System.currentTimeMillis(), "write");
            return null;
        }
        File[] files = journalBatteryStatsDir.listFiles();
        if (files == null) {
            LogUtils.i("VivoBatteryStats", "getOneDayData: no files in journalapppower!");
            return null;
        }
        int length = files.length;
        int i2 = 0;
        int i3 = 0;
        while (i3 < length) {
            File f = files[i3];
            String filename = f.getName();
            int index = filename.lastIndexOf(BIN_FILE_SUFFIX);
            if (index <= 0) {
                i = i3;
            } else {
                try {
                    long time = Long.parseLong(filename.substring(i2, index));
                    if (time >= startTime && time < endTime) {
                        AtomicFile journalFile = new AtomicFile(new File(JOURNAL_APP_POWER_DIR, filename));
                        try {
                            readJournalAppPowerFromBinFile(journalFile, pkgMap);
                        } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
                            e = e;
                            i = i3;
                            LogUtils.e("VivoBatteryStats", "parseLong time = " + filename.substring(i2, index) + ", error: " + e, System.currentTimeMillis(), "write");
                            i3 = i + 1;
                            i2 = 0;
                        }
                    }
                    i = i3;
                } catch (NumberFormatException | StringIndexOutOfBoundsException e2) {
                    e = e2;
                }
            }
            i3 = i + 1;
            i2 = 0;
        }
        return pkgMap;
    }

    private ScreenCalc.ActiveTime getOneWeekActiveTime(long startTime, long endTime) {
        int i;
        File datesDir = new File(DATE_STATS_DIR);
        if (!datesDir.exists()) {
            LogUtils.e("VivoBatteryStats", "getOneWeekActiveTime: datestats dir not exists!", System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
            return null;
        }
        File[] files = datesDir.listFiles();
        if (files == null) {
            LogUtils.i("VivoBatteryStats", "getOneWeekActiveTime: no files in datestats!");
            return null;
        }
        ScreenCalc.ActiveTime activeTime = new ScreenCalc.ActiveTime(0L, 0L, 0L);
        int length = files.length;
        int i2 = 0;
        int i3 = 0;
        while (i3 < length) {
            File f = files[i3];
            String filename = f.getName();
            int index = filename.lastIndexOf("_activetime.bin");
            if (index <= 0) {
                i = i3;
            } else {
                try {
                    long time = getTimeFromFormattedSecond(filename.substring(i2, index) + " 00:00:00");
                    if (time >= startTime && time <= endTime) {
                        AtomicFile journalFile = new AtomicFile(new File(DATE_STATS_DIR, filename));
                        try {
                            readActiveTimeFromBinFile(journalFile, activeTime);
                        } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
                            e = e;
                            i = i3;
                            LogUtils.e("VivoBatteryStats", "parseLong time = " + filename.substring(i2, index) + ", error: " + e, System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
                            i3 = i + 1;
                            i2 = 0;
                        }
                    }
                    i = i3;
                } catch (NumberFormatException | StringIndexOutOfBoundsException e2) {
                    e = e2;
                }
            }
            i3 = i + 1;
            i2 = 0;
        }
        return activeTime;
    }

    private int getOneWeekLevel(long startTime, long endTime) {
        int level;
        File datesDir = new File(DATE_STATS_DIR);
        if (!datesDir.exists()) {
            LogUtils.e("VivoBatteryStats", "getOneWeekLevel: datestats dir not exists!", System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
            return -1;
        }
        File[] files = datesDir.listFiles();
        if (files == null) {
            LogUtils.i("VivoBatteryStats", "getOneWeekLevel: no files in datestats!");
            return -1;
        }
        int length = files.length;
        int i = 0;
        int level2 = 0;
        int i2 = 0;
        while (i2 < length) {
            File f = files[i2];
            String filename = f.getName();
            int index = filename.lastIndexOf("_batteryconsume.bin");
            if (index <= 0) {
                level = level2;
            } else {
                try {
                    long time = getTimeFromFormattedSecond(filename.substring(i, index) + " 00:00:00");
                    if (time >= startTime && time <= endTime) {
                        AtomicFile journalFile = new AtomicFile(new File(DATE_STATS_DIR, filename));
                        try {
                            level2 += readUiLevelFromBinFile(journalFile);
                        } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
                            e = e;
                            level = level2;
                            LogUtils.e("VivoBatteryStats", "parseLong time = " + filename.substring(i, index) + ", error: " + e, System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
                            level2 = level;
                            i2++;
                            i = 0;
                        }
                    }
                } catch (NumberFormatException | StringIndexOutOfBoundsException e2) {
                    e = e2;
                }
                i2++;
                i = 0;
            }
            level2 = level;
            i2++;
            i = 0;
        }
        return level2;
    }

    private Map<String, WritePkg> getOneWeekData(long startTime, long endTime) {
        int i;
        Map<String, WritePkg> pkgMap = new HashMap<>();
        File datesDir = new File(DATE_STATS_DIR);
        if (!datesDir.exists()) {
            LogUtils.e("VivoBatteryStats", "getOneWeekData: datestats dir not exists!", System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
            return null;
        }
        File[] files = datesDir.listFiles();
        if (files == null) {
            LogUtils.i("VivoBatteryStats", "getOneWeekData: no files in datestats!");
            return null;
        }
        int length = files.length;
        int i2 = 0;
        int i3 = 0;
        while (i3 < length) {
            File f = files[i3];
            String filename = f.getName();
            int index = filename.lastIndexOf("_apppower.bin");
            if (index <= 0) {
                i = i3;
            } else {
                try {
                    long time = getTimeFromFormattedSecond(filename.substring(i2, index) + " 00:00:00");
                    if (time >= startTime && time <= endTime) {
                        AtomicFile journalFile = new AtomicFile(new File(DATE_STATS_DIR, filename));
                        try {
                            readJournalAppPowerFromBinFile(journalFile, pkgMap);
                        } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
                            e = e;
                            i = i3;
                            LogUtils.e("VivoBatteryStats", "parseLong time = " + filename.substring(i2, index) + ", error: " + e, System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
                            i3 = i + 1;
                            i2 = 0;
                        }
                    }
                    i = i3;
                } catch (NumberFormatException | StringIndexOutOfBoundsException e2) {
                    e = e2;
                }
            }
            i3 = i + 1;
            i2 = 0;
        }
        return pkgMap;
    }

    public void dumpOneWeekData(PrintWriter pw) {
        long endTime = System.currentTimeMillis();
        String strTime = getFormattedDate(endTime);
        long startTime = getTimeFromFormattedSecond(strTime + " 00:00:00");
        long startDate = endTime - 604800000;
        int level = getOneWeekLevel(startDate, endTime);
        pw.println("ONE WEEK FOR UI LEVEL: " + (level + getOneDayLevelSum(startTime, endTime)));
        ScreenCalc.ActiveTime dayActiveTime = getOneDayActiveTime(startTime, endTime);
        ScreenCalc.ActiveTime weekActiveTime = getOneWeekActiveTime(startDate, endTime);
        if (weekActiveTime != null) {
            dayActiveTime.screenOnActiveTime += weekActiveTime.screenOnActiveTime;
            dayActiveTime.screenOffActiveTime += weekActiveTime.screenOffActiveTime;
        }
        pw.println("ONE WEEK FOR ACTIVE TIME: on = " + dayActiveTime.screenOnActiveTime + ", off = " + dayActiveTime.screenOffActiveTime);
        Map<String, WritePkg> pkgMap = getOneDayData(startTime, endTime);
        Map<String, WritePkg> weekMap = getOneWeekData(startDate, endTime);
        if (weekMap != null) {
            if (pkgMap == null) {
                pkgMap = weekMap;
            } else {
                for (Map.Entry<String, WritePkg> ent : weekMap.entrySet()) {
                    long endTime2 = endTime;
                    WritePkg writePkg = pkgMap.get(ent.getKey());
                    if (writePkg == null) {
                        pkgMap.put(ent.getKey(), ent.getValue());
                        endTime = endTime2;
                        strTime = strTime;
                    } else {
                        String strTime2 = strTime;
                        WritePkg value = ent.getValue();
                        if (value == null) {
                            endTime = endTime2;
                            strTime = strTime2;
                        } else {
                            writePkg.foreTime += value.foreTime;
                            writePkg.usageTime += value.usageTime;
                            writePkg.power.power += value.power.power;
                            writePkg.power.forePower += value.power.forePower;
                            writePkg.power.cpuPower += value.power.cpuPower;
                            writePkg.power.gpuPower += value.power.gpuPower;
                            writePkg.power.gpsPower += value.power.gpsPower;
                            writePkg.power.wifiPower += value.power.wifiPower;
                            writePkg.power.modemPower += value.power.modemPower;
                            writePkg.power.audioPower += value.power.audioPower;
                            writePkg.power.cameraPower += value.power.cameraPower;
                            writePkg.power.screenPower += value.power.screenPower;
                            writePkg.power.bluetoothPower += value.power.bluetoothPower;
                            endTime = endTime2;
                            strTime = strTime2;
                            startTime = startTime;
                            startDate = startDate;
                        }
                    }
                }
            }
        }
        if (pkgMap != null) {
            pw.println("ONE WEEK FOR APP POWER:");
            dumpPkgMap(pw, pkgMap);
        }
    }

    private void dealForRankPkgInfo(Map<String, WritePkg> map, Map<String, WritePkg> pkgMap) {
        for (WritePkg writePkg : pkgMap.values()) {
            if (writePkg.foreTime > 0 && writePkg.pkgName != null) {
                WritePkg write = map.get(writePkg.pkgName);
                if (write == null) {
                    map.put(writePkg.pkgName, writePkg);
                } else {
                    write.foreTime += writePkg.foreTime;
                }
            }
        }
    }

    public List<Pair<String, Long>> getOneWeekPkgInfo() throws NumberFormatException {
        String strTime;
        long endTime = System.currentTimeMillis();
        String strTime2 = getFormattedDate(endTime);
        long startTime = getTimeFromFormattedSecond(strTime2 + " 00:00:00");
        long startDate = endTime - 604800000;
        Map<String, WritePkg> pkgMap = getOneDayData(startTime, endTime);
        Map<String, WritePkg> weekMap = getOneWeekData(startDate, endTime);
        Map<String, WritePkg> map = new HashMap<>();
        if (pkgMap != null) {
            dealForRankPkgInfo(map, pkgMap);
        }
        if (weekMap != null) {
            dealForRankPkgInfo(map, weekMap);
        }
        List<Pair<String, Long>> list = new ArrayList<>();
        if (map.size() > 0) {
            WritePkg mm = map.remove("com.tencent.mm");
            for (WritePkg write : map.values()) {
                long endTime2 = endTime;
                if (write.foreTime > 0) {
                    strTime = strTime2;
                    list.add(new Pair<>(write.pkgName, Long.valueOf(write.foreTime)));
                } else {
                    strTime = strTime2;
                }
                endTime = endTime2;
                strTime2 = strTime;
            }
            if (list.size() > 0) {
                list.sort(new Comparator() { // from class: com.android.server.power.stats.StoreUtils$$ExternalSyntheticLambda1
                    @Override // java.util.Comparator
                    public final int compare(Object obj, Object obj2) {
                        return Long.compare(((Long) ((Pair) obj2).second).longValue(), ((Long) ((Pair) obj).second).longValue());
                    }
                });
            }
            if (mm != null) {
                list.add(0, new Pair<>(mm.pkgName, Long.valueOf(mm.foreTime)));
            }
            if (list.size() > 100) {
                list.subList(100, list.size()).clear();
            }
        }
        return list;
    }

    public void dumpOneWeekPkgInfo(PrintWriter pw) {
        List<Pair<String, Long>> list = getOneWeekPkgInfo();
        if (list != null) {
            for (Pair<String, Long> pair : list) {
                pw.println("dumpOneWeekPkgInfo: " + ((String) pair.first) + " = " + pair.second);
            }
        }
    }

    public void dumpOneDayData(PrintWriter pw) {
        long end = System.currentTimeMillis();
        long start = end - 86400000;
        pw.println("ONE DAY FOR UI LEVEL: " + getOneDayLevelSum(start, end));
        ScreenCalc.ActiveTime info = getOneDayActiveTime(start, end);
        pw.println("ONE DAY FOR ACTIVE TIME: on = " + info.screenOnActiveTime + ", off = " + info.screenOffActiveTime);
        Map<String, WritePkg> pkgMap = getOneDayData(start, end);
        if (pkgMap != null) {
            pw.println("ONE DAY FOR APP POWER:");
            dumpPkgMap(pw, pkgMap);
        }
    }

    private void dumpPkgMap(PrintWriter pw, Map<String, WritePkg> pkgMap) {
        if (pkgMap != null) {
            for (WritePkg pkg : pkgMap.values()) {
                StringBuilder sb = new StringBuilder();
                sb.append(pkg.pkgName).append(",uid=").append(pkg.uid);
                if (pkg.power.cpuPower > 0.0d) {
                    sb.append(",cpu=").append(pkg.power.cpuPower);
                }
                if (pkg.power.screenPower > 0.0d) {
                    sb.append(",screen=").append(pkg.power.screenPower);
                }
                if (pkg.power.gpuPower > 0.0d) {
                    sb.append(",gpu=").append(pkg.power.gpuPower);
                }
                if (pkg.power.modemPower > 0.0d) {
                    sb.append(",modem=").append(pkg.power.modemPower);
                }
                if (pkg.power.wifiPower > 0.0d) {
                    sb.append(",wifi=").append(pkg.power.wifiPower);
                }
                if (pkg.power.cameraPower > 0.0d) {
                    sb.append(",camera=").append(pkg.power.cameraPower);
                }
                if (pkg.power.bluetoothPower > 0.0d) {
                    sb.append(",bt=").append(pkg.power.bluetoothPower);
                }
                if (pkg.power.gpsPower > 0.0d) {
                    sb.append(",gps=").append(pkg.power.gpsPower);
                }
                if (pkg.power.power > 0.0d) {
                    sb.append(",totalPower=").append(pkg.power.power);
                }
                if (pkg.power.forePower > 0.0d) {
                    sb.append(",forePower=").append(pkg.power.forePower);
                }
                if (pkg.power.power - pkg.power.forePower > 0.0d) {
                    sb.append(",backPower=").append(pkg.power.power - pkg.power.forePower);
                }
                if (pkg.foreTime > 0) {
                    sb.append(",foreTime=").append(pkg.foreTime);
                }
                if (pkg.usageTime - pkg.foreTime > 0) {
                    sb.append(",backTime=").append(pkg.usageTime - pkg.foreTime);
                }
                pw.println(sb);
            }
        }
    }

    public void dumpDateUiLevel(PrintWriter pw) {
        String str;
        String str2 = DATE_STATS_DIR;
        File datesDir = new File(DATE_STATS_DIR);
        if (!datesDir.exists()) {
            LogUtils.e("VivoBatteryStats", "dumpDateUiLevel: datestats dir not exists!", System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
            return;
        }
        File[] files = datesDir.listFiles();
        if (files == null) {
            LogUtils.i("VivoBatteryStats", "dumpDateUiLevel: no files in datestats!");
            return;
        }
        pw.println("Date UI Level:");
        int length = files.length;
        int i = 0;
        while (i < length) {
            File f = files[i];
            String filename = f.getName();
            int index = filename.lastIndexOf("_batteryconsume.bin");
            if (index <= 0) {
                str = str2;
            } else {
                try {
                    AtomicFile journalFile = new AtomicFile(new File(str2, filename));
                    str = str2;
                    try {
                        pw.println(filename.substring(0, index) + ": level = " + readUiLevelFromBinFile(journalFile));
                    } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
                        e = e;
                        LogUtils.e("VivoBatteryStats", "parseLong time = " + filename.substring(0, index) + ", error: " + e, System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
                        i++;
                        str2 = str;
                    }
                } catch (NumberFormatException | StringIndexOutOfBoundsException e2) {
                    e = e2;
                    str = str2;
                }
            }
            i++;
            str2 = str;
        }
        long now = System.currentTimeMillis();
        String strTime = getFormattedDate(now);
        long start = getTimeFromFormattedSecond(strTime + " 00:00:00");
        pw.println(strTime + ": level = " + getOneDayLevelSum(start, now));
    }

    public void dumpDateActiveTime(PrintWriter pw) {
        String str;
        File datesDir;
        File[] files;
        int i;
        String str2 = DATE_STATS_DIR;
        File datesDir2 = new File(DATE_STATS_DIR);
        if (!datesDir2.exists()) {
            LogUtils.e("VivoBatteryStats", "dumpDateActiveTime: datestats dir not exists!", System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
            return;
        }
        File[] files2 = datesDir2.listFiles();
        if (files2 == null) {
            LogUtils.i("VivoBatteryStats", "dumpDateActiveTime: no files in datestats!");
            return;
        }
        pw.println("Date Active Time:");
        int length = files2.length;
        int i2 = 0;
        while (i2 < length) {
            File f = files2[i2];
            String filename = f.getName();
            int index = filename.lastIndexOf("_activetime.bin");
            if (index <= 0) {
                str = str2;
                datesDir = datesDir2;
                files = files2;
                i = length;
            } else {
                try {
                    ScreenCalc.ActiveTime activeTime = new ScreenCalc.ActiveTime(0L, 0L, 0L);
                    datesDir = datesDir2;
                    try {
                        AtomicFile journalFile = new AtomicFile(new File(str2, filename));
                        readActiveTimeFromBinFile(journalFile, activeTime);
                        str = str2;
                        try {
                            files = files2;
                            i = length;
                            try {
                                pw.println(filename.substring(0, index) + ": on = " + activeTime.screenOnActiveTime + ", off = " + activeTime.screenOffActiveTime);
                            } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
                                e = e;
                                LogUtils.e("VivoBatteryStats", "parseLong time = " + filename.substring(0, index) + ", error: " + e, System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
                                i2++;
                                files2 = files;
                                length = i;
                                datesDir2 = datesDir;
                                str2 = str;
                            }
                        } catch (NumberFormatException | StringIndexOutOfBoundsException e2) {
                            e = e2;
                            files = files2;
                            i = length;
                            LogUtils.e("VivoBatteryStats", "parseLong time = " + filename.substring(0, index) + ", error: " + e, System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
                            i2++;
                            files2 = files;
                            length = i;
                            datesDir2 = datesDir;
                            str2 = str;
                        }
                    } catch (NumberFormatException | StringIndexOutOfBoundsException e3) {
                        e = e3;
                        str = str2;
                    }
                } catch (NumberFormatException | StringIndexOutOfBoundsException e4) {
                    e = e4;
                    str = str2;
                    datesDir = datesDir2;
                    files = files2;
                    i = length;
                }
            }
            i2++;
            files2 = files;
            length = i;
            datesDir2 = datesDir;
            str2 = str;
        }
        long now = System.currentTimeMillis();
        String strTime = getFormattedDate(now);
        long start = getTimeFromFormattedSecond(strTime + " 00:00:00");
        ScreenCalc.ActiveTime activeTime2 = getOneDayActiveTime(start, now);
        pw.println(strTime + ": on = " + activeTime2.screenOnActiveTime + ", off = " + activeTime2.screenOffActiveTime);
    }

    public void dumpAppPower(PrintWriter pw, boolean isApp) {
        String path = DATE_STATS_DIR;
        if (isApp) {
            path = JOURNAL_APP_POWER_DIR;
        }
        String path2 = path;
        File journalBatteryStatsDir = new File(path2);
        if (!journalBatteryStatsDir.exists()) {
            pw.println("no app power!");
            return;
        }
        File[] files = journalBatteryStatsDir.listFiles();
        if (files == null) {
            pw.println("no app power!");
            return;
        }
        int length = files.length;
        int i = 0;
        int i2 = 0;
        while (i2 < length) {
            File f = files[i2];
            String filename = f.getName();
            int index = filename.lastIndexOf(BIN_FILE_SUFFIX);
            if (index > 0) {
                if (isApp) {
                    try {
                        long time = Long.parseLong(filename.substring(i, index));
                        pw.println("PKG FOR " + getFormattedDateSecond(time) + VivoWmsFoldUiUtil.COLON_SEPARATOR);
                    } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
                        e = e;
                        LogUtils.e("VivoBatteryStats", "parseLong time = " + filename.substring(i, index) + ", error: " + e, System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
                        i2++;
                        i = 0;
                    }
                } else if (filename.contains("_apppower")) {
                    pw.println("DATE FOR " + filename.substring(i, filename.lastIndexOf("_apppower.bin")) + VivoWmsFoldUiUtil.COLON_SEPARATOR);
                }
                AtomicFile journalFile = new AtomicFile(new File(path2, filename));
                try {
                    dumpJournalAppPowerFromBinFile(journalFile, pw);
                } catch (NumberFormatException | StringIndexOutOfBoundsException e2) {
                    e = e2;
                    LogUtils.e("VivoBatteryStats", "parseLong time = " + filename.substring(i, index) + ", error: " + e, System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
                    i2++;
                    i = 0;
                }
            }
            i2++;
            i = 0;
        }
    }

    public void dumpErrorsPower(PrintWriter pw) {
        File errorsDir = new File(ERRORS_RECORD_DIR);
        if (!errorsDir.exists()) {
            pw.println("no error info!");
            return;
        }
        File[] files = errorsDir.listFiles();
        if (files == null) {
            pw.println("no error info!");
            return;
        }
        int length = files.length;
        int i = 0;
        int i2 = 0;
        while (i2 < length) {
            File f = files[i2];
            String filename = f.getName();
            int index = filename.lastIndexOf(BIN_FILE_SUFFIX);
            if (index > 0) {
                try {
                    long time = Long.parseLong(filename.substring(i, index));
                    AtomicFile journalFile = new AtomicFile(new File(ERRORS_RECORD_DIR, filename));
                    try {
                        dumpErrorsFromBinFile(journalFile, pw, time);
                    } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
                        e = e;
                        LogUtils.e("VivoBatteryStats", "parseLong time = " + filename.substring(i, index) + ", error: " + e, System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
                        i2++;
                        i = 0;
                    }
                } catch (NumberFormatException | StringIndexOutOfBoundsException e2) {
                    e = e2;
                }
            }
            i2++;
            i = 0;
        }
    }

    private void dumpErrorsFromBinFile(AtomicFile journalFile, PrintWriter pw, long time) {
        Parcel parcel = Parcel.obtain();
        try {
            try {
                byte[] raw = journalFile.readFully();
                parcel.unmarshall(raw, 0, raw.length);
                parcel.setDataPosition(0);
                int num = parcel.readInt();
                pw.println("ERRORS FOR " + getFormattedDateSecond(time) + ", SIZE = " + num + VivoWmsFoldUiUtil.COLON_SEPARATOR);
                for (int i = 0; i < num; i++) {
                    pw.println(getFormattedDateSecond(parcel.readLong()) + " : " + parcel.readString() + ", " + parcel.readString());
                }
            } catch (Exception e) {
                LogUtils.e("VivoBatteryStats", "dumpErrorsFromBinFile: " + e, System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
            }
        } finally {
            parcel.recycle();
        }
    }

    public void writeDateBatteryLevelToBin(String dateStr, long startTime, long endTime, String path) {
        LogUtils.i("VivoBatteryStats", "writeDateStatsBatteryConsumeToParcel: dateStr = " + dateStr + ", startTime = " + startTime + ", endTime = " + endTime);
        int levelUiSum = getOneDayLevelSum(startTime, endTime);
        Parcel out = Parcel.obtain();
        out.writeInt(4);
        out.writeString(dateStr);
        out.writeInt(levelUiSum);
        writeBinFile(out, new AtomicFile(new File(DATE_STATS_DIR, path)));
        out.recycle();
    }

    private int getOneDayLevelSum(long startTime, long endTime) {
        List<BatteryLevelInfo.LevelInfo> infoList = BatteryLevelInfo.getInstance().getLevelInfo();
        int levelUiSum = 0;
        BatteryLevelInfo.LevelInfo lastInfo = null;
        int size = infoList.size();
        for (int i = 0; i < size; i++) {
            BatteryLevelInfo.LevelInfo info = infoList.get(i);
            if (info.time >= startTime && info.time < endTime && lastInfo != null && lastInfo.levelUi > info.levelUi) {
                levelUiSum += lastInfo.levelUi - info.levelUi;
            }
            lastInfo = info;
        }
        LogUtils.i("VivoBatteryStats", "levelUiSum = " + levelUiSum);
        return levelUiSum;
    }

    public void writeDateActiveTimeToBin(String dateStr, long startTime, long endTime, String path) {
        LogUtils.i("VivoBatteryStats", "writeDateStatsActiveTimeInfoToParcel: dateStr = " + dateStr + ", startTime = " + startTime + ", endTime = " + endTime);
        ScreenCalc.ActiveTime info = getOneDayActiveTime(startTime, endTime);
        Parcel out = Parcel.obtain();
        out.writeInt(4);
        out.writeString(dateStr);
        out.writeLong(info.screenOnActiveTime);
        out.writeLong(info.screenOffActiveTime);
        writeBinFile(out, new AtomicFile(new File(DATE_STATS_DIR, path)));
        out.recycle();
    }

    private ScreenCalc.ActiveTime getOneDayActiveTime(long startTime, long endTime) {
        List<ScreenCalc.ActiveTime> infoList = ScreenCalc.getInstance().getActiveTimeList();
        ScreenCalc.ActiveTime total = new ScreenCalc.ActiveTime(0L, 0L, 0L);
        int size = infoList.size();
        for (int i = 0; i < size; i++) {
            ScreenCalc.ActiveTime info = infoList.get(i);
            if (info.writeTime >= startTime && info.writeTime < endTime) {
                total.screenOnActiveTime += info.screenOnActiveTime;
                total.screenOffActiveTime += info.screenOffActiveTime;
            }
        }
        LogUtils.i("VivoBatteryStats", "getOneDayActiveTime screenOnTimeSum = " + total.screenOnActiveTime + ", screenOffActiveTimeSum = " + total.screenOffActiveTime);
        return total;
    }

    public void writeBatteryFullTimeToBin(long time) {
        Parcel out = Parcel.obtain();
        out.writeLong(time);
        writeBinFile(out, new AtomicFile(new File(LAST_BATTERY_FULL_TIME)));
        out.recycle();
    }

    public void writeShutdownTimeToBin(long time, int level) {
        Parcel out1 = Parcel.obtain();
        out1.writeLong(level);
        writeBinFile(out1, new AtomicFile(new File(LAST_SHUTDOWN_LEVEL)));
        out1.recycle();
        Parcel out = Parcel.obtain();
        out.writeLong(time);
        writeBinFile(out, new AtomicFile(new File(LAST_SHUTDOWN_TIME)));
        out.recycle();
    }

    public void writeBootUpTimeToBin(long time) {
        long lastShutdownLevel;
        Parcel out = Parcel.obtain();
        out.writeLong(time);
        writeBinFile(out, new AtomicFile(new File(LAST_BOOT_UP_TIME)));
        out.recycle();
        BatteryManager batteryManager = (BatteryManager) VivoBatteryStats.getInstance().getContext().getSystemService(BatteryManager.class);
        this.curLevel = batteryManager.getIntProperty(4);
        try {
            AtomicFile fileLastShutdownLevel = new AtomicFile(new File(LAST_SHUTDOWN_LEVEL));
            lastShutdownLevel = getLastBinTime(fileLastShutdownLevel);
        } catch (Exception e) {
            LogUtils.e("VivoBatteryStats", "AtomicFile lastshutdownlevel.bin error " + e);
            lastShutdownLevel = 0;
        }
        if (this.curLevel == 100 && lastShutdownLevel < 100) {
            Parcel out2 = Parcel.obtain();
            out2.writeLong(0L);
            writeBinFile(out2, new AtomicFile(new File(TOTAL_USED_TIME_BEFORE_BATTERY_FULL)));
            out2.recycle();
        }
    }

    public void writeTotalUsedTimeBeforeBatteryFull(long shutdownTime) {
        long time;
        long totalUsedTimeBeforeBatteryFull;
        long lastBatteryFullTime;
        Parcel out = Parcel.obtain();
        if (shutdownTime > 0) {
            AtomicFile fileLastBootUpTime = new AtomicFile(new File(LAST_BOOT_UP_TIME));
            long lastBootUpTime = getLastBinTime(fileLastBootUpTime);
            LogUtils.e("VivoBatteryStats", "haodianpaihang, lastBootUpTime = " + lastBootUpTime);
            try {
                AtomicFile fileTotalUsedTimeBeforeBatteryFull = new AtomicFile(new File(TOTAL_USED_TIME_BEFORE_BATTERY_FULL));
                totalUsedTimeBeforeBatteryFull = getLastBinTime(fileTotalUsedTimeBeforeBatteryFull);
            } catch (Exception e) {
                LogUtils.e("VivoBatteryStats", "AtomicFile fileTotalUsedTimeBeforeBatteryFull error " + e);
                totalUsedTimeBeforeBatteryFull = 0;
            }
            LogUtils.e("VivoBatteryStats", "haodianpaihang, totalUsedTimeBeforeBatteryFull = " + totalUsedTimeBeforeBatteryFull);
            try {
                AtomicFile fileLastBatteryFullTime = new AtomicFile(new File(LAST_BATTERY_FULL_TIME));
                lastBatteryFullTime = getLastBinTime(fileLastBatteryFullTime);
            } catch (Exception e2) {
                LogUtils.e("VivoBatteryStats", "AtomicFile fileLastBatteryFullTime error " + e2);
                lastBatteryFullTime = 0;
            }
            LogUtils.e("VivoBatteryStats", "haodianpaihang, lastBatteryFullTime = " + lastBatteryFullTime);
            time = (totalUsedTimeBeforeBatteryFull + shutdownTime) - Math.max(lastBatteryFullTime, lastBootUpTime);
            if (time < 1) {
                time = 0;
            }
            if (time > 2592000000L) {
                time = 0;
            }
        } else {
            time = 0;
        }
        out.writeLong(time);
        writeBinFile(out, new AtomicFile(new File(TOTAL_USED_TIME_BEFORE_BATTERY_FULL)));
        out.recycle();
    }

    private long getLastBinTime(AtomicFile journalFile) {
        Parcel parcel = Parcel.obtain();
        try {
            try {
                byte[] raw = journalFile.readFully();
                parcel.unmarshall(raw, 0, raw.length);
                parcel.setDataPosition(0);
                long time = parcel.readLong();
                LogUtils.e("VivoBatteryStats", "haodianpaihang, getLastBinTime = " + time);
                return time;
            } catch (IOException e) {
                LogUtils.e("VivoBatteryStats", "get last bin time error " + e);
                parcel.recycle();
                return -1L;
            }
        } finally {
            parcel.recycle();
        }
    }

    public void writeBatteryLevelToBin(List<BatteryLevelInfo.LevelInfo> infoList) {
        Parcel out = Parcel.obtain();
        out.writeInt(infoList.size());
        for (BatteryLevelInfo.LevelInfo info : infoList) {
            out.writeLong(info.time);
            out.writeInt(info.levelUi);
            out.writeInt(info.charge);
        }
        writeBinFile(out, this.mJournalBatteryLevelFile);
        out.recycle();
    }

    public void writeAppPowerToBin(long now, long upTime) {
        Parcel out = Parcel.obtain();
        Map<String, WritePkg> pkgMap = new HashMap<>();
        PowerUtils.DevPower total = new PowerUtils.DevPower();
        for (VivoPkgHelper.UidState uidState : VivoPkgHelper.getInstance().getAllUidState().values()) {
            if (uidState.multiPkg && uidState.pkgList != null) {
                for (VivoPkgHelper.PkgState pkgState : uidState.pkgList.values()) {
                    calcWritePkg(pkgMap, pkgState, upTime, total);
                }
            } else {
                calcWritePkg(pkgMap, uidState.curPkg, upTime, total);
            }
        }
        checkTotalDevPower(total, pkgMap, now, upTime);
        checkPkgStateTotalPower(pkgMap, now, upTime);
        SpecialCalc.getInstance().calcSpecialWritePkg(pkgMap);
        writePkgPowerToParcel(out, pkgMap);
        writeBinFile(out, new AtomicFile(new File(JOURNAL_APP_POWER_DIR, now + BIN_FILE_SUFFIX)));
        out.recycle();
    }

    public void writeErrorsToBin(long now, List<LogUtils.ERROR> list) {
        Parcel out = Parcel.obtain();
        out.writeInt(list.size());
        for (LogUtils.ERROR error : list) {
            out.writeLong(error.now);
            out.writeString(error.tag);
            out.writeString(error.info);
        }
        writeBinFile(out, new AtomicFile(new File(ERRORS_RECORD_DIR, now + BIN_FILE_SUFFIX)));
        out.recycle();
    }

    public void clearPkgPower() {
        long upTime = SystemClock.uptimeMillis();
        for (VivoPkgHelper.UidState uidState : VivoPkgHelper.getInstance().getAllUidState().values()) {
            if (uidState.multiPkg && uidState.pkgList != null) {
                for (VivoPkgHelper.PkgState pkgState : uidState.pkgList.values()) {
                    pkgState.power = null;
                    pkgState.mState.readDeltaForeTime(upTime);
                    pkgState.mState.readDeltaBackTime(upTime);
                }
            } else {
                uidState.curPkg.power = null;
                uidState.curPkg.mState.readDeltaForeTime(upTime);
                uidState.curPkg.mState.readDeltaBackTime(upTime);
            }
        }
    }

    private void calcWritePkg(Map<String, WritePkg> pkgMap, VivoPkgHelper.PkgState pkgState, long upTime, PowerUtils.DevPower total) {
        pkgState.calcTotalPower();
        if (pkgState.power != null && pkgState.power.power > 0.0d) {
            WritePkg write = new WritePkg(pkgState.uid, pkgState.pkgName, pkgState.power);
            pkgMap.put(pkgState.pkgName + pkgState.uid, write);
            write.foreTime = pkgState.mState.readDeltaForeTime(upTime);
            write.usageTime = write.foreTime + pkgState.mState.readDeltaBackTime(upTime);
            if (write.foreTime > 900030) {
                write.foreTime = 900030L;
            }
            if (write.usageTime > 900030) {
                write.usageTime = 900030L;
            }
            addWritePkgPower(total, write.power);
            pkgState.power = null;
        }
    }

    private void addWritePkgPower(PowerUtils.DevPower total, PowerUtils.DevPower power) {
        if (power.cpuPower > 0.0d) {
            total.cpuPower += power.cpuPower;
        }
        if (power.gpsPower > 0.0d) {
            total.gpsPower += power.gpsPower;
        }
        if (power.gpuPower > 0.0d) {
            total.gpuPower += power.gpuPower;
        }
        if (power.wifiPower > 0.0d) {
            total.wifiPower += power.wifiPower;
        }
        if (power.modemPower > 0.0d) {
            total.modemPower += power.modemPower;
        }
        if (power.audioPower > 0.0d) {
            total.audioPower += power.audioPower;
        }
        if (power.screenPower > 0.0d) {
            total.screenPower += power.screenPower;
        }
        if (power.cameraPower > 0.0d) {
            total.cameraPower += power.cameraPower;
        }
    }

    private void checkTotalDevPower(PowerUtils.DevPower total, Map<String, WritePkg> pkgMap, long now, long upTime) {
        double reduceScale;
        Iterator<WritePkg> it;
        double reduceScale2;
        Iterator<WritePkg> it2;
        double reduceScale3;
        Iterator<WritePkg> it3;
        double reduceScale4;
        Iterator<WritePkg> it4;
        double reduceScale5;
        Iterator<WritePkg> it5;
        double reduceScale6;
        Iterator<WritePkg> it6;
        double reduceScale7;
        Iterator<WritePkg> it7;
        double max = 583200.0d;
        if (total.screenPower > 583200.0d) {
            double reduceScale8 = 1.0d - (583200.0d / total.screenPower);
            LogUtils.e("VivoBatteryStats", "checkTotalDevPower screen power too big will reduce, screenPower = " + total.screenPower + ", max = 583200.0, upTime = " + upTime, now, "data");
            Iterator<WritePkg> it8 = pkgMap.values().iterator();
            while (it8.hasNext()) {
                WritePkg write = it8.next();
                double max2 = max;
                double max3 = write.power.screenPower;
                if (max3 <= 0.0d) {
                    reduceScale7 = reduceScale8;
                    it7 = it8;
                } else {
                    double reduce = write.power.screenPower * reduceScale8;
                    PowerUtils.DevPower devPower = write.power;
                    reduceScale7 = reduceScale8;
                    double reduceScale9 = devPower.power;
                    devPower.power = reduceScale9 - reduce;
                    if (write.power.forePower >= reduce) {
                        it7 = it8;
                        write.power.forePower -= reduce;
                    } else {
                        it7 = it8;
                    }
                    write.power.screenPower -= reduce;
                }
                it8 = it7;
                max = max2;
                reduceScale8 = reduceScale7;
            }
        }
        double max4 = 1541700.0d;
        if (total.gpuPower > 1541700.0d) {
            double reduceScale10 = 1.0d - (1541700.0d / total.gpuPower);
            LogUtils.e("VivoBatteryStats", "checkTotalDevPower gps power too big will reduce, gpuPower = " + total.gpuPower + ", max = 1541700.0, upTime = " + upTime, now, "data");
            Iterator<WritePkg> it9 = pkgMap.values().iterator();
            while (it9.hasNext()) {
                WritePkg write2 = it9.next();
                double max5 = max4;
                double max6 = write2.power.gpuPower;
                if (max6 <= 0.0d) {
                    reduceScale6 = reduceScale10;
                    it6 = it9;
                } else {
                    double reduce2 = write2.power.gpuPower * reduceScale10;
                    PowerUtils.DevPower devPower2 = write2.power;
                    reduceScale6 = reduceScale10;
                    double reduceScale11 = devPower2.power;
                    devPower2.power = reduceScale11 - reduce2;
                    if (write2.power.forePower >= reduce2) {
                        it6 = it9;
                        write2.power.forePower -= reduce2;
                    } else {
                        it6 = it9;
                    }
                    write2.power.gpuPower -= reduce2;
                }
                it9 = it6;
                max4 = max5;
                reduceScale10 = reduceScale6;
            }
        }
        double max7 = 135000.0d;
        if (total.audioPower > 135000.0d) {
            double reduceScale12 = 1.0d - (135000.0d / total.audioPower);
            LogUtils.e("VivoBatteryStats", "checkTotalDevPower audio power too big will reduce, audioPower = " + total.audioPower + ", max = 135000.0, upTime = " + upTime, now, "data");
            Iterator<WritePkg> it10 = pkgMap.values().iterator();
            while (it10.hasNext()) {
                WritePkg write3 = it10.next();
                double max8 = max7;
                double max9 = write3.power.audioPower;
                if (max9 <= 0.0d) {
                    reduceScale5 = reduceScale12;
                    it5 = it10;
                } else {
                    double reduce3 = write3.power.audioPower * reduceScale12;
                    PowerUtils.DevPower devPower3 = write3.power;
                    reduceScale5 = reduceScale12;
                    double reduceScale13 = devPower3.power;
                    devPower3.power = reduceScale13 - reduce3;
                    if (write3.power.forePower > reduce3) {
                        it5 = it10;
                        write3.power.forePower -= reduce3;
                    } else {
                        it5 = it10;
                    }
                    write3.power.audioPower -= reduce3;
                }
                it10 = it5;
                max7 = max8;
                reduceScale12 = reduceScale5;
            }
        }
        double max10 = 1062900.0d;
        if (total.cpuPower > 1062900.0d) {
            double reduceScale14 = 1.0d - (1062900.0d / total.cpuPower);
            LogUtils.e("VivoBatteryStats", "checkTotalDevPower cpu power too big will reduce, cpuPower = " + total.cpuPower + ", max = 1062900.0, upTime = " + upTime, now, "data");
            Iterator<WritePkg> it11 = pkgMap.values().iterator();
            while (it11.hasNext()) {
                WritePkg write4 = it11.next();
                double max11 = max10;
                double max12 = write4.power.cpuPower;
                if (max12 <= 0.0d) {
                    reduceScale4 = reduceScale14;
                    it4 = it11;
                } else {
                    double reduce4 = write4.power.cpuPower * reduceScale14;
                    PowerUtils.DevPower devPower4 = write4.power;
                    reduceScale4 = reduceScale14;
                    double reduceScale15 = devPower4.power;
                    devPower4.power = reduceScale15 - reduce4;
                    if (write4.power.forePower > reduce4) {
                        it4 = it11;
                        write4.power.forePower -= reduce4;
                    } else {
                        it4 = it11;
                    }
                    write4.power.cpuPower -= reduce4;
                }
                it11 = it4;
                max10 = max11;
                reduceScale14 = reduceScale4;
            }
        }
        double max13 = 360000.0d;
        if (total.cameraPower > 360000.0d) {
            double reduceScale16 = 1.0d - (360000.0d / total.cameraPower);
            LogUtils.e("VivoBatteryStats", "checkTotalDevPower camera power too big will reduce, cameraPower = " + total.cameraPower + ", max = 360000.0, upTime = " + upTime, now, "data");
            Iterator<WritePkg> it12 = pkgMap.values().iterator();
            while (it12.hasNext()) {
                WritePkg write5 = it12.next();
                double max14 = max13;
                double max15 = write5.power.cameraPower;
                if (max15 <= 0.0d) {
                    reduceScale3 = reduceScale16;
                    it3 = it12;
                } else {
                    double reduce5 = write5.power.cameraPower * reduceScale16;
                    PowerUtils.DevPower devPower5 = write5.power;
                    reduceScale3 = reduceScale16;
                    double reduceScale17 = devPower5.power;
                    devPower5.power = reduceScale17 - reduce5;
                    if (write5.power.forePower > reduce5) {
                        it3 = it12;
                        write5.power.forePower -= reduce5;
                    } else {
                        it3 = it12;
                    }
                    write5.power.cameraPower -= reduce5;
                }
                it12 = it3;
                max13 = max14;
                reduceScale16 = reduceScale3;
            }
        }
        double max16 = 54000.0d;
        if (total.gpsPower > 54000.0d) {
            double reduceScale18 = 1.0d - (54000.0d / total.gpsPower);
            LogUtils.e("VivoBatteryStats", "checkTotalDevPower gps power too big will reduce, gpsPower = " + total.gpsPower + ", max = 54000.0, upTime = " + upTime, now, "data");
            Iterator<WritePkg> it13 = pkgMap.values().iterator();
            while (it13.hasNext()) {
                WritePkg write6 = it13.next();
                double max17 = max16;
                double max18 = write6.power.gpsPower;
                if (max18 <= 0.0d) {
                    reduceScale2 = reduceScale18;
                    it2 = it13;
                } else {
                    double reduce6 = write6.power.gpsPower * reduceScale18;
                    PowerUtils.DevPower devPower6 = write6.power;
                    reduceScale2 = reduceScale18;
                    double reduceScale19 = devPower6.power;
                    devPower6.power = reduceScale19 - reduce6;
                    if (write6.power.forePower > reduce6) {
                        it2 = it13;
                        write6.power.forePower -= reduce6;
                    } else {
                        it2 = it13;
                    }
                    write6.power.gpsPower -= reduce6;
                }
                it13 = it2;
                max16 = max17;
                reduceScale18 = reduceScale2;
            }
        }
        double max19 = 270000.0d;
        if (total.modemPower > 270000.0d) {
            double reduceScale20 = 1.0d - (270000.0d / total.modemPower);
            LogUtils.e("VivoBatteryStats", "checkTotalDevPower modem power too big will reduce, modemPower = " + total.modemPower + ", max = 270000.0, upTime = " + upTime, now, "data");
            Iterator<WritePkg> it14 = pkgMap.values().iterator();
            while (it14.hasNext()) {
                WritePkg write7 = it14.next();
                double max20 = max19;
                double max21 = write7.power.modemPower;
                if (max21 <= 0.0d) {
                    reduceScale = reduceScale20;
                    it = it14;
                } else {
                    double reduce7 = write7.power.modemPower * reduceScale20;
                    PowerUtils.DevPower devPower7 = write7.power;
                    reduceScale = reduceScale20;
                    double reduceScale21 = devPower7.power;
                    devPower7.power = reduceScale21 - reduce7;
                    if (write7.power.forePower > reduce7) {
                        it = it14;
                        write7.power.forePower -= reduce7;
                    } else {
                        it = it14;
                    }
                    write7.power.modemPower -= reduce7;
                }
                it14 = it;
                max19 = max20;
                reduceScale20 = reduceScale;
            }
        }
        if (total.wifiPower > 450000.0d) {
            double reduceScale22 = 1.0d - (450000.0d / total.wifiPower);
            LogUtils.e("VivoBatteryStats", "checkTotalDevPower wifi power too big will reduce, wifiPower = " + total.wifiPower + ", max = 450000.0, upTime = " + upTime, now, "data");
            for (WritePkg write8 : pkgMap.values()) {
                if (write8.power.wifiPower > 0.0d) {
                    double reduce8 = write8.power.wifiPower * reduceScale22;
                    write8.power.power -= reduce8;
                    if (write8.power.forePower > reduce8) {
                        write8.power.forePower -= reduce8;
                    }
                    write8.power.wifiPower -= reduce8;
                }
            }
        }
    }

    private void checkPkgStateTotalPower(Map<String, WritePkg> pkgMap, long now, long upTime) {
        double max = 1620000.0d;
        Iterator<Map.Entry<String, WritePkg>> it = pkgMap.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, WritePkg> entry = it.next();
            WritePkg write = entry.getValue();
            if (write.power.power > max) {
                double scale = max / write.power.power;
                LogUtils.e("VivoBatteryStats", "checkPkgStateTotalPower pkg power too big will reduce, pkg = " + write.pkgName + ", uid = " + write.uid + ", power = " + write.power.power + ", max = " + max + ", upTime = " + upTime, now, "data");
                write.scale(scale);
            }
            double max2 = max;
            long backTime = write.usageTime - write.foreTime;
            if (backTime > 0) {
                double backPower = write.power.power - write.power.forePower;
                if (backPower <= 0.0d) {
                    write.usageTime = write.foreTime;
                    if (write.foreTime == 0) {
                        it.remove();
                    }
                } else {
                    long maxTime = (long) (442.0d * backPower);
                    if (backTime > maxTime) {
                        write.usageTime = write.foreTime + maxTime;
                    }
                }
            } else if (write.power.power - write.power.forePower > 0.0d) {
                LogUtils.w("VivoBatteryStats", "checkPkgStateTotalPower " + write.pkgName + ", uid = " + write.uid + " back time is 0, and back power = " + (write.power.power - write.power.forePower));
                if (write.power.forePower == 0.0d) {
                    it.remove();
                } else {
                    write.scale(write.power.forePower / write.power.power);
                    write.power.forePower = write.power.power;
                }
            }
            max = max2;
        }
    }

    public void writeActiveTimeToBin(List<ScreenCalc.ActiveTime> infoList) {
        Parcel out = Parcel.obtain();
        out.writeInt(infoList.size());
        for (ScreenCalc.ActiveTime info : infoList) {
            out.writeLong(info.writeTime);
            out.writeLong(info.screenOnActiveTime);
            out.writeLong(info.screenOffActiveTime);
        }
        writeBinFile(out, this.mJournalActiveTimeFile);
        out.recycle();
    }

    private static final class ShutdownInfo {
        public boolean isShutdown;
        public long writeTime;

        public ShutdownInfo(long _writeTime, boolean _shutdown) {
            this.writeTime = _writeTime;
            this.isShutdown = _shutdown;
        }

        public String toString() {
            return StoreUtils.getFormattedDateSecond(this.writeTime) + VivoWmsFoldUiUtil.COMMA_SEPARATOR + (this.isShutdown ? "shut-down" : "power-on");
        }
    }

    public void shutdown(long now) {
        this.mShutdown.add(new ShutdownInfo(now, true));
        writeShutdownToBin(getShutdownFile());
    }

    public void dumpShutdown(PrintWriter pw) {
        pw.println("Shutdown In Memory: " + this.mShutdown);
    }

    public void initShutdownInfo(long now) {
        AtomicFile shutDownFile = getShutdownFile();
        if (shutDownFile == null) {
            return;
        }
        Parcel parcel = Parcel.obtain();
        long startTime = now - 604800000;
        try {
            try {
                byte[] raw = shutDownFile.readFully();
                parcel.unmarshall(raw, 0, raw.length);
                parcel.setDataPosition(0);
                int num = parcel.readInt();
                for (int i = 0; i < num; i++) {
                    long time = parcel.readLong();
                    boolean shutdown = parcel.readBoolean();
                    if (time >= startTime && time <= now) {
                        this.mShutdown.add(new ShutdownInfo(time, shutdown));
                    }
                }
                LogUtils.d("VivoBatteryStats", "initShutdownInfo: num = " + num);
            } catch (IOException e) {
                LogUtils.e("VivoBatteryStats", "initShutdownInfo: " + e, now, "read");
            }
            parcel.recycle();
            this.mShutdown.add(new ShutdownInfo(now, false));
            writeShutdownToBin(shutDownFile);
        } catch (Throwable th) {
            parcel.recycle();
            throw th;
        }
    }

    private void writeShutdownToBin(AtomicFile shutDownFile) {
        if (shutDownFile != null) {
            Parcel out = Parcel.obtain();
            out.writeInt(this.mShutdown.size());
            for (ShutdownInfo info : this.mShutdown) {
                out.writeLong(info.writeTime);
                out.writeBoolean(info.isShutdown);
            }
            writeBinFile(out, shutDownFile);
            out.recycle();
        }
    }

    private AtomicFile getShutdownFile() {
        File shutdownFile = new File(JOURNAL_SHUTDOWN_FILEPATH);
        if (!shutdownFile.exists()) {
            try {
                if (!shutdownFile.createNewFile()) {
                    LogUtils.e("VivoBatteryStats", "createNewFile failed: /data/system/vivo_battery_stats/shutdown.bin", System.currentTimeMillis(), "init");
                    return null;
                }
                AtomicFile shutDownFile = new AtomicFile(shutdownFile);
                return shutDownFile;
            } catch (IOException e) {
                LogUtils.e("VivoBatteryStats", e + " createNewFile failed: " + JOURNAL_SHUTDOWN_FILEPATH, System.currentTimeMillis(), "init");
                return null;
            }
        }
        AtomicFile shutDownFile2 = new AtomicFile(shutdownFile);
        LogUtils.i("VivoBatteryStats", "/data/system/vivo_battery_stats/shutdown.bin already exists");
        return shutDownFile2;
    }

    public void removeOldJournalAppPowerFiles(long now) {
        File journalAppPowerDir = new File(JOURNAL_APP_POWER_DIR);
        if (!journalAppPowerDir.exists()) {
            LogUtils.e("VivoBatteryStats", "removeOldJournalAppPowerFiles: journalapppower dir not exists!", now, "remove");
            return;
        }
        File[] files = journalAppPowerDir.listFiles();
        if (files == null) {
            LogUtils.i("VivoBatteryStats", "removeOldJournalBatteryStatsFiles: no files in journalbatterystats!");
            return;
        }
        for (File f : files) {
            String filename = f.getName();
            int index = filename.lastIndexOf(BIN_FILE_SUFFIX);
            if (index > 0) {
                try {
                    long time = Long.parseLong(filename.substring(0, index));
                    if (time > 0 && now - time >= 172800000 && !f.delete()) {
                        LogUtils.e("VivoBatteryStats", "filename " + filename + " delete failed!", now, "remove");
                    }
                } catch (Exception e) {
                    LogUtils.e("VivoBatteryStats", "parseLong time = " + filename.substring(0, index) + ", error: " + e, now, "remove");
                }
            }
        }
    }

    public void removeOldErrorsFiles(long now) {
        File errorsDir = new File(ERRORS_RECORD_DIR);
        if (!errorsDir.exists()) {
            LogUtils.e("VivoBatteryStats", "removeOldErrorsFiles: journalapppower dir not exists!", now, "remove");
            return;
        }
        File[] files = errorsDir.listFiles();
        if (files == null) {
            LogUtils.i("VivoBatteryStats", "removeOldErrorsFiles: no files in journalbatterystats!");
            return;
        }
        for (File f : files) {
            String filename = f.getName();
            int index = filename.lastIndexOf(BIN_FILE_SUFFIX);
            if (index > 0) {
                try {
                    long time = Long.parseLong(filename.substring(0, index));
                    if (time > 0 && now - time >= 172800000 && !f.delete()) {
                        LogUtils.e("VivoBatteryStats", "filename " + filename + " delete failed!", now, "remove");
                    }
                } catch (Exception e) {
                    LogUtils.e("VivoBatteryStats", "parseLong time = " + filename.substring(0, index) + ", error: " + e, now, "remove");
                }
            }
        }
    }

    public void removeOldDateStatsFiles(long now) {
        File dateStatsDir = new File(DATE_STATS_DIR);
        if (!dateStatsDir.exists()) {
            LogUtils.e("VivoBatteryStats", "removeOldDateStatsFiles: datestats dir not exists!", now, "remove");
            return;
        }
        File[] files = dateStatsDir.listFiles();
        if (files == null) {
            LogUtils.i("VivoBatteryStats", "removeOldDateStatsFiles: no files in datestats!");
            return;
        }
        int length = files.length;
        int i = 0;
        int i2 = 0;
        while (i2 < length) {
            File f = files[i2];
            String filename = f.getName();
            int index = filename.lastIndexOf(95);
            if (index > 0) {
                String timeStr = filename.substring(i, index) + " 00:00:00";
                long time = getTimeFromFormattedSecond(timeStr);
                if (now - time >= 604800000 && !f.delete()) {
                    LogUtils.e("VivoBatteryStats", "filename " + filename + " delete failed!", now, "remove");
                }
            }
            i2++;
            i = 0;
        }
    }

    public void readBatteryLevelInfoFromBinFile(List<BatteryLevelInfo.LevelInfo> list, long startTime, long endTime) {
        Parcel parcel = Parcel.obtain();
        try {
            try {
                byte[] raw = this.mJournalBatteryLevelFile.readFully();
                parcel.unmarshall(raw, 0, raw.length);
                parcel.setDataPosition(0);
                readBatteryLevelFromParcel(parcel, list, startTime, endTime);
            } catch (Exception e) {
                LogUtils.e("VivoBatteryStats", "readBatteryLevelFromBinFile: " + e, System.currentTimeMillis(), "read");
            }
        } finally {
            parcel.recycle();
        }
    }

    private void readBatteryLevelFromParcel(Parcel parcel, List<BatteryLevelInfo.LevelInfo> batteryInfoList, long startTime, long endTime) {
        int num = parcel.readInt();
        for (int i = 0; i < num; i++) {
            long time = parcel.readLong();
            int levelUi = parcel.readInt();
            int charge = parcel.readInt();
            if (time <= endTime && time >= startTime) {
                batteryInfoList.add(new BatteryLevelInfo.LevelInfo(time, levelUi, charge));
            }
        }
        LogUtils.d("VivoBatteryStats", "readBatteryLevelFromParcel: num = " + num);
    }

    private void readJournalAppPowerFromBinFile(AtomicFile journalFile, Map<String, WritePkg> pkgMap) {
        Parcel parcel = Parcel.obtain();
        try {
            try {
                byte[] raw = journalFile.readFully();
                parcel.unmarshall(raw, 0, raw.length);
                parcel.setDataPosition(0);
                readJournalAppPowerFromParcel(parcel, pkgMap);
            } catch (IOException e) {
                LogUtils.e("VivoBatteryStats", "readJournalAppPowerFromBinFile: " + e, System.currentTimeMillis(), "read");
            }
        } finally {
            parcel.recycle();
        }
    }

    private void readActiveTimeFromBinFile(AtomicFile journalFile, ScreenCalc.ActiveTime activeTime) {
        Parcel parcel = Parcel.obtain();
        try {
            try {
                byte[] raw = journalFile.readFully();
                parcel.unmarshall(raw, 0, raw.length);
                parcel.setDataPosition(0);
                parcel.readInt();
                parcel.readString();
                activeTime.screenOnActiveTime += parcel.readLong();
                activeTime.screenOffActiveTime += parcel.readLong();
            } catch (IOException e) {
                LogUtils.e("VivoBatteryStats", "readActiveTimeFromBinFile: " + e, System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
            }
        } finally {
            parcel.recycle();
        }
    }

    private int readUiLevelFromBinFile(AtomicFile journalFile) {
        Parcel parcel = Parcel.obtain();
        try {
            try {
                byte[] raw = journalFile.readFully();
                parcel.unmarshall(raw, 0, raw.length);
                parcel.setDataPosition(0);
                parcel.readInt();
                parcel.readString();
                return parcel.readInt();
            } catch (IOException e) {
                LogUtils.e("VivoBatteryStats", "readUiLevelFromBinFile: " + e, System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
                parcel.recycle();
                return -1;
            }
        } finally {
            parcel.recycle();
        }
    }

    private void dumpJournalAppPowerFromBinFile(AtomicFile journalFile, PrintWriter pw) {
        Parcel parcel = Parcel.obtain();
        try {
            try {
                byte[] raw = journalFile.readFully();
                parcel.unmarshall(raw, 0, raw.length);
                parcel.setDataPosition(0);
                dumpJournalAppPowerFromParcel(parcel, pw);
            } catch (IOException e) {
                LogUtils.e("VivoBatteryStats", "readJournalAppPowerFromBinFile: " + e, System.currentTimeMillis(), VivoMultiWindowConfig.ADB_DEBUG_DUMP);
            }
        } finally {
            parcel.recycle();
        }
    }

    private void dumpJournalAppPowerFromParcel(Parcel parcel, PrintWriter pw) {
        parcel.readInt();
        int num = parcel.readInt();
        for (int i = 0; i < num; i++) {
            parcel.readInt();
            long usageTime = parcel.readLong();
            int uid = parcel.readInt();
            StringBuilder sb = new StringBuilder();
            sb.append(parcel.readString()).append(",uid=").append(uid);
            long power = (long) parcel.readDouble();
            if (power > 0) {
                sb.append(",cpu=").append(power);
            }
            long power2 = (long) parcel.readDouble();
            if (power2 > 0) {
                sb.append(",screen=").append(power2);
            }
            long power3 = (long) parcel.readDouble();
            if (power3 > 0) {
                sb.append(",gpu=").append(power3);
            }
            long power4 = (long) parcel.readDouble();
            if (power4 > 0) {
                sb.append(",modem=").append(power4);
            }
            long power5 = (long) parcel.readDouble();
            if (power5 > 0) {
                sb.append(",wifi=").append(power5);
            }
            long power6 = (long) parcel.readDouble();
            if (power6 > 0) {
                sb.append(",camera=").append(power6);
            }
            long power7 = (long) parcel.readDouble();
            if (power7 > 0) {
                sb.append(",bt=").append(power7);
            }
            long power8 = (long) parcel.readDouble();
            if (power8 > 0) {
                sb.append(",gps=").append(power8);
            }
            long power9 = (long) parcel.readDouble();
            if (power9 > 0) {
                sb.append(",totalPower=").append(power9);
            }
            long foreTime = parcel.readLong();
            long power10 = (long) parcel.readDouble();
            if (power10 > 0) {
                sb.append(",forePower=").append(power10);
            }
            if (foreTime > 0) {
                sb.append(",foreTime=").append(foreTime);
            }
            long usageTime2 = usageTime - foreTime;
            if (usageTime2 > 0) {
                sb.append(",backTime=").append(usageTime2);
            }
            pw.println(sb);
        }
    }

    private void readJournalAppPowerFromParcel(Parcel parcel, Map<String, WritePkg> pkgMap) {
        parcel.readInt();
        int num = parcel.readInt();
        for (int i = 0; i < num; i++) {
            parcel.readInt();
            long usageTime = parcel.readLong();
            final int uid = parcel.readInt();
            final String pkgName = parcel.readString();
            WritePkg pkg = pkgMap.computeIfAbsent(pkgName + uid, new Function() { // from class: com.android.server.power.stats.StoreUtils$$ExternalSyntheticLambda0
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return StoreUtils.lambda$readJournalAppPowerFromParcel$1(uid, pkgName, (String) obj);
                }
            });
            pkg.usageTime += usageTime;
            pkg.power.cpuPower += parcel.readDouble();
            pkg.power.screenPower += parcel.readDouble();
            pkg.power.gpuPower += parcel.readDouble();
            pkg.power.modemPower += parcel.readDouble();
            pkg.power.wifiPower += parcel.readDouble();
            pkg.power.cameraPower += parcel.readDouble();
            pkg.power.bluetoothPower += parcel.readDouble();
            pkg.power.gpsPower += parcel.readDouble();
            pkg.power.power += parcel.readDouble();
            pkg.foreTime += parcel.readLong();
            pkg.power.forePower += parcel.readDouble();
        }
    }

    static /* synthetic */ WritePkg lambda$readJournalAppPowerFromParcel$1(int uid, String pkgName, String k) {
        return new WritePkg(uid, pkgName, null);
    }

    public void readActiveTimeFromBinFile(List<ScreenCalc.ActiveTime> activeTimeList, long startTime, long endTime) throws Throwable {
        Parcel parcel = Parcel.obtain();
        try {
            byte[] raw = this.mJournalActiveTimeFile.readFully();
            parcel.unmarshall(raw, 0, raw.length);
            parcel.setDataPosition(0);
            int num = parcel.readInt();
            for (int i = 0; i < num; i++) {
                long time = parcel.readLong();
                long screenOnTime = parcel.readLong();
                long screenOffActiveTime = parcel.readLong();
                if (time <= endTime && time >= startTime) {
                    try {
                        try {
                            activeTimeList.add(new ScreenCalc.ActiveTime(time, screenOnTime, screenOffActiveTime));
                        } catch (Throwable th) {
                            th = th;
                            parcel.recycle();
                            throw th;
                        }
                    } catch (IOException e) {
                        e = e;
                        LogUtils.e("VivoBatteryStats", "readActiveTimeInfoFromBinFile: " + e, System.currentTimeMillis(), "read");
                        parcel.recycle();
                    }
                }
            }
            LogUtils.d("VivoBatteryStats", "readActiveTimeInfoFromParcel: num = " + num);
        } catch (IOException e2) {
            e = e2;
        } catch (Throwable th2) {
            th = th2;
            parcel.recycle();
            throw th;
        }
        parcel.recycle();
    }

    private void writePkgPowerToParcel(Parcel out, Map<String, WritePkg> pkgMap) {
        out.writeInt(4);
        out.writeInt(pkgMap.size());
        for (WritePkg pkg : pkgMap.values()) {
            out.writeInt(pkg.drainType);
            out.writeLong(pkg.usageTime);
            out.writeInt(pkg.uid);
            out.writeString(pkg.pkgName);
            out.writeDouble(pkg.power.cpuPower);
            out.writeDouble(pkg.power.screenPower);
            out.writeDouble(pkg.power.gpuPower);
            out.writeDouble(pkg.power.modemPower);
            out.writeDouble(pkg.power.wifiPower);
            out.writeDouble(pkg.power.cameraPower);
            out.writeDouble(pkg.power.bluetoothPower);
            out.writeDouble(pkg.power.gpsPower);
            out.writeDouble(pkg.power.power);
            out.writeLong(pkg.foreTime);
            out.writeDouble(pkg.power.forePower);
        }
    }

    private void writeBinFile(Parcel parcel, AtomicFile file) {
        this.mWriteFileLock.lock();
        try {
            FileOutputStream fos = file.startWrite();
            fos.write(parcel.marshall());
            fos.flush();
            file.finishWrite(fos);
            FileUtils.setPermissions(file.getBaseFile(), 488, -1, -1);
            LogUtils.i("VivoBatteryStats", "writeBinFile: " + file.getBaseFile().getPath() + ", bytes: " + parcel.dataSize());
        } catch (Exception e) {
            LogUtils.e("VivoBatteryStats", "writeBinFile error: " + e, System.currentTimeMillis(), "write");
        } finally {
            this.mWriteFileLock.unlock();
        }
    }

    public void deleteJournalAppPowerSubFiles() {
        deleteFile(new File(JOURNAL_APP_POWER_DIR));
    }

    public void deleteErrorsSubFiles() {
        deleteFile(new File(ERRORS_RECORD_DIR));
    }

    public void deleteDateStatsSubFiles() {
        deleteFile(new File(DATE_STATS_DIR));
    }

    private void deleteFile(File file) {
        if (file.exists()) {
            if (file.isDirectory()) {
                File[] files = file.listFiles();
                for (File f : files) {
                    deleteFile(f);
                }
                return;
            }
            try {
                if (!file.delete()) {
                    LogUtils.e("VivoBatteryStats", "deleteFile fail, name = " + file.getName(), System.currentTimeMillis(), "remove");
                }
            } catch (Exception e) {
                LogUtils.e("VivoBatteryStats", "deleteFile fail, name = " + file.getName() + ", error:" + e, System.currentTimeMillis(), "remove");
            }
        }
    }

    private void deleteDir(File file) {
        if (file.exists() && file.isDirectory()) {
            File[] files = file.listFiles();
            for (File f : files) {
                deleteDir(f);
            }
            if (!file.delete()) {
                LogUtils.e("VivoBatteryStats", "deleteDir fail, name = " + file.getName(), System.currentTimeMillis(), "remove");
            }
        }
    }

    public static StoreUtils getInstance() {
        return sInstance;
    }

    public static final class WritePkg {
        public final int drainType;
        public final String pkgName;
        public final PowerUtils.DevPower power;
        public final int uid;
        public long foreTime = 0;
        public long usageTime = 0;

        public WritePkg(int _uid, String _pkgName, PowerUtils.DevPower _power) {
            this.uid = _uid;
            this.pkgName = _pkgName;
            this.power = _power == null ? new PowerUtils.DevPower() : _power;
            this.drainType = 10;
        }

        public WritePkg(int _uid, String _pkgName, PowerUtils.DevPower _power, int _drainType) {
            this.uid = _uid;
            this.pkgName = _pkgName;
            this.power = _power == null ? new PowerUtils.DevPower() : _power;
            this.drainType = _drainType;
        }

        public void scale(double scale) {
            this.power.power *= scale;
            if (this.power.forePower > 0.0d) {
                this.power.forePower *= scale;
            }
            if (this.power.cpuPower > 0.0d) {
                this.power.cpuPower *= scale;
            }
            if (this.power.gpuPower > 0.0d) {
                this.power.gpuPower *= scale;
            }
            if (this.power.gpsPower > 0.0d) {
                this.power.gpsPower *= scale;
            }
            if (this.power.wifiPower > 0.0d) {
                this.power.wifiPower *= scale;
            }
            if (this.power.modemPower > 0.0d) {
                this.power.modemPower *= scale;
            }
            if (this.power.audioPower > 0.0d) {
                this.power.audioPower *= scale;
            }
            if (this.power.cameraPower > 0.0d) {
                this.power.cameraPower *= scale;
            }
            if (this.power.screenPower > 0.0d) {
                this.power.screenPower *= scale;
            }
            if (this.power.bluetoothPower > 0.0d) {
                this.power.bluetoothPower *= scale;
            }
        }
    }

    /* JADX WARN: Type inference failed for: r3v6, types: [java.time.ZonedDateTime] */
    public static long getTimeFromFormattedSecond(String formattedSecond) {
        try {
            LocalDateTime localParser = LocalDateTime.parse(formattedSecond, TIME_FORMATTER_SECOND);
            long timestamp = LocalDateTime.from((TemporalAccessor) localParser).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            return timestamp;
        } catch (ArithmeticException | DateTimeException e) {
            LogUtils.e("VivoBatteryStats", e + "; formattedSecond = " + formattedSecond, System.currentTimeMillis(), "info");
            return -1L;
        }
    }

    public static String getFormattedDate(long time) {
        return TIME_FORMATTER_DATE.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(time), ZoneId.systemDefault()));
    }

    public static String getFormattedDateSecond(long time) {
        return TIME_FORMATTER_SECOND.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(time), ZoneId.systemDefault()));
    }

    public static boolean checkYesterdayFileExist(String appPath, String levelPath, String activePath) {
        File appfile = new File(DATE_STATS_DIR, appPath);
        File levelfile = new File(DATE_STATS_DIR, levelPath);
        File activefile = new File(DATE_STATS_DIR, activePath);
        if (appfile.exists() && levelfile.exists() && activefile.exists()) {
            LogUtils.e("VivoBatteryStats", "yesterdayFileExist true, app = " + appfile.getName() + ", battery = " + levelfile.getName() + ", active = " + activefile.getName(), System.currentTimeMillis(), "info");
            return true;
        }
        return false;
    }
}
