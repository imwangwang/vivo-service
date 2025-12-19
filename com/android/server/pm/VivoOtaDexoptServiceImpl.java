package com.android.server.pm;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.BatteryManagerInternal;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import com.android.server.LocalServices;
import com.android.server.pm.IVivoOtaDexoptService;
import com.vivo.appstatistic.IAppTopUsageManager;
import com.vivo.common.utils.VLog;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

/* loaded from: classes.dex */
public class VivoOtaDexoptServiceImpl implements IVivoOtaDexoptService {
    private static final String TAG = "VivoOtaDexoptServiceImpl";
    private static VivoOtaDexoptServiceImpl sInstance = null;
    List<String> abePackageUsage;
    IAppTopUsageManager abeService;
    private BatteryManagerInternal mBatteryManagerInternal;
    private Context mContext;
    PowerManager mPowerManager;
    private long otaDexoptTimeStart;
    private int statStartBatteryLevel = 0;
    private int statEndBatteryLevel = 0;
    private boolean[] statIsInPauseStates = {false, false, false, false};
    private long[] statPauseBeginTimes = {0, 0, 0, 0};
    private long[] statPauseDurations = {0, 0, 0, 0};
    private int statPackages = 0;
    private int statImportantPackages = 0;
    private int statCompiledPackages = 0;
    private int newOptimizePeriod = 0;
    private long statDuration = 0;

    public static synchronized VivoOtaDexoptServiceImpl getInstance() {
        if (sInstance == null) {
            sInstance = new VivoOtaDexoptServiceImpl();
        }
        return sInstance;
    }

    public void writeStatToLogdata() {
        try {
            FileWriter writer = new FileWriter("/logdata/recovery/last_postinstall_optimize", false);
            writer.write("statDuration=" + this.statDuration + "\n");
            writer.write("overHeatPauseDuration=" + this.statPauseDurations[IVivoOtaDexoptService.StatPauseType.OverHeat.getIdx()] + "\n");
            writer.write("lowPowerPauseDuration=" + this.statPauseDurations[IVivoOtaDexoptService.StatPauseType.LowPower.getIdx()] + "\n");
            writer.write("screenOffPauseDuration=" + this.statPauseDurations[IVivoOtaDexoptService.StatPauseType.ScreenOff.getIdx()] + "\n");
            writer.write("otherPauseDuration=" + this.statPauseDurations[IVivoOtaDexoptService.StatPauseType.Other.getIdx()] + "\n");
            writer.write("packages=" + this.statPackages + "\n");
            writer.write("importantPackages=" + this.statImportantPackages + "\n");
            writer.write("compiledPackages=" + this.statCompiledPackages + "\n");
            writer.write("beginBattery=" + this.statStartBatteryLevel + "\n");
            writer.write("endBattery=" + this.statEndBatteryLevel);
            writer.close();
            File file = new File("/logdata/recovery/last_postinstall_optimize");
            file.setReadable(true, false);
            file.setWritable(true, false);
        } catch (IOException e) {
            VLog.w(TAG, "logdata write error: " + e.getMessage());
        }
    }

    public void writeToDetailLogdata(String info) {
        try {
            FileWriter writer = new FileWriter("/logdata/recovery/last_postinstall_optimize_detail", true);
            writer.write(info);
            writer.write("\n");
            writer.close();
        } catch (IOException e) {
            VLog.w(TAG, "logdata write error: " + e.getMessage());
        }
    }

    public void init(Context context) {
        this.mContext = context;
    }

    public void statSetPause(long time, IVivoOtaDexoptService.StatPauseType type) {
        int idx = type.getIdx();
        if (this.statIsInPauseStates[idx]) {
            long[] jArr = this.statPauseDurations;
            jArr[idx] = jArr[idx] + (time - this.statPauseBeginTimes[idx]);
        } else {
            this.statIsInPauseStates[idx] = true;
        }
        this.statPauseBeginTimes[idx] = time;
    }

    private synchronized void statUnsetPause(long time, IVivoOtaDexoptService.StatPauseType type) {
        int idx = type.getIdx();
        if (this.statIsInPauseStates[idx]) {
            this.statIsInPauseStates[idx] = false;
            long[] jArr = this.statPauseDurations;
            jArr[idx] = jArr[idx] + (time - this.statPauseBeginTimes[idx]);
        }
    }

    private synchronized void statUnsetAllPause(long time) {
        for (IVivoOtaDexoptService.StatPauseType type : IVivoOtaDexoptService.StatPauseType.values()) {
            statUnsetPause(time, type);
        }
    }

    private synchronized boolean isPowerSaveType() {
        int type;
        type = Settings.System.getInt(this.mContext.getContentResolver(), "power_save_type", 1);
        return type == 2;
    }

    private void initStartTime() {
        this.otaDexoptTimeStart = System.nanoTime();
    }

    public void prepare(int pkgSize, int importantPkgSize) throws IOException {
        this.mPowerManager = (PowerManager) this.mContext.getSystemService("power");
        this.mBatteryManagerInternal = (BatteryManagerInternal) LocalServices.getService(BatteryManagerInternal.class);
        initLogdata(false);
        initStartTime();
        setStartBatteryLevel();
        setEndBatteryLevel();
        this.statPackages = pkgSize;
        this.statImportantPackages = importantPkgSize;
        writeStatToLogdata();
        this.newOptimizePeriod = SystemProperties.getInt("persist.sys.vivo.otaPostinstallMaxDuration", 600) - 60;
    }

    private void initBatteryManager() {
        this.mBatteryManagerInternal = (BatteryManagerInternal) LocalServices.getService(BatteryManagerInternal.class);
    }

    private int getBatteryLevel() {
        if (this.mBatteryManagerInternal != null) {
            return this.mBatteryManagerInternal.getBatteryLevel();
        }
        return 0;
    }

    private void setStartBatteryLevel() {
        this.statStartBatteryLevel = getBatteryLevel();
    }

    public void setEndBatteryLevel() {
        this.statEndBatteryLevel = getBatteryLevel();
    }

    private synchronized void connectAbeService() {
        ServiceConnection abeConnection = new ServiceConnection() { // from class: com.android.server.pm.VivoOtaDexoptServiceImpl.1
            @Override // android.content.ServiceConnection
            public void onServiceConnected(ComponentName name, IBinder service) {
                if (service != null) {
                    VivoOtaDexoptServiceImpl.this.abeService = IAppTopUsageManager.Stub.asInterface(service);
                    VLog.d(VivoOtaDexoptServiceImpl.TAG, "bind appstatistic manager success");
                }
            }

            @Override // android.content.ServiceConnection
            public void onServiceDisconnected(ComponentName name) {
                VLog.d(VivoOtaDexoptServiceImpl.TAG, "AppStatisticService disconnected");
            }
        };
        Intent intent = new Intent();
        intent.setAction("com.vivo.appstatistic.AppTopUsageService");
        intent.setPackage("com.vivo.abe");
        this.mContext.bindService(intent, abeConnection, 1);
    }

    public boolean checkOptimizingTimeout() {
        boolean isPowered = this.mBatteryManagerInternal.isPowered(15);
        boolean isScreenOn = this.mPowerManager.isScreenOn();
        long finalTime = System.nanoTime();
        if ("".equals(SystemProperties.get("persist.sys.vivo.otaPostinstallMaxDuration"))) {
            VLog.i(TAG, "persist.sys.vivo.otaPostinstallMaxDuration is not exist");
        }
        int optimizePeriod = Math.max(0, SystemProperties.getInt("persist.sys.vivo.otaPostinstallMaxDuration", 600) - 60);
        long elapsedTimeSeconds = TimeUnit.NANOSECONDS.toSeconds(finalTime - this.otaDexoptTimeStart);
        this.statDuration = elapsedTimeSeconds;
        if (!isPowered || isScreenOn || optimizePeriod <= 0) {
            this.newOptimizePeriod = Math.min(1740, optimizePeriod);
        } else if (elapsedTimeSeconds >= this.newOptimizePeriod) {
            this.newOptimizePeriod += 60;
            this.newOptimizePeriod = Math.min(10800, this.newOptimizePeriod);
            writeToDetailLogdata("Due to Powered and ScreenOff newOptimizePeriod is" + this.newOptimizePeriod);
        }
        return elapsedTimeSeconds >= ((long) this.newOptimizePeriod);
    }

    private long getTime() {
        return TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - this.otaDexoptTimeStart);
    }

    public void performNext(String pkg) {
        long time = getTime();
        this.statDuration = time;
        this.statCompiledPackages++;
        writeStatToLogdata();
        writeToDetailLogdata("duration: " + time + "; next; " + pkg + ", compiled: " + this.statCompiledPackages);
    }

    public void performComplete() {
        statUnsetAllPause(this.statDuration);
        writeStatToLogdata();
        writeToDetailLogdata("Compile finished, duration: " + this.statDuration + ", compiled: " + this.statCompiledPackages);
    }

    public boolean canRun() throws InterruptedException {
        int timeOnline = SystemProperties.getInt("persist.sys.vivo.otaPostinstallMaxDuration", 600);
        int maxConsumption = timeOnline / 300;
        int maxConsumption2 = Math.min(6, Math.max(2, maxConsumption));
        boolean needSleep = false;
        int MAX_TEMPE = 40;
        while (true) {
            if (needSleep) {
                try {
                    Thread.sleep(VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                } catch (InterruptedException e) {
                }
            }
            if (!checkOptimizingTimeout()) {
                TimeZone timeZone = TimeZone.getDefault();
                Calendar calendar = Calendar.getInstance(timeZone);
                int hour = calendar.get(11);
                int minute = calendar.get(12);
                int second = calendar.get(13);
                int seconds = (hour * 3600) + (minute * 60) + second;
                if (seconds >= 0 && seconds <= 18000) {
                    MAX_TEMPE = 42;
                }
                int batteryLevel = this.mBatteryManagerInternal.getBatteryLevel();
                boolean isPowered = this.mBatteryManagerInternal.isPowered(15);
                boolean isScreenOn = this.mPowerManager.isScreenOn();
                Long time = Long.valueOf(TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - this.otaDexoptTimeStart));
                this.statDuration = time.longValue();
                this.statEndBatteryLevel = batteryLevel;
                int temp = FtDeviceInfo.getBoardTempure();
                int consumption = this.statStartBatteryLevel - this.statEndBatteryLevel;
                int timeOnline2 = timeOnline;
                writeToDetailLogdata("duration: " + time + ", battery: " + batteryLevel + ", temperature: " + temp + ", consumption: " + consumption + ", maxConsumptionLimit: " + maxConsumption2);
                if (isPowerSaveType()) {
                    VLog.i(TAG, "Power save mode defer.");
                    statSetPause(time.longValue(), IVivoOtaDexoptService.StatPauseType.Other);
                    writeStatToLogdata();
                    writeToDetailLogdata("duration: " + time + ", powerSaveMode");
                    needSleep = true;
                    timeOnline = timeOnline2;
                } else if (consumption >= maxConsumption2 && !isScreenOn && !isPowered) {
                    VLog.i(TAG, "Consumption exceeds " + maxConsumption2 + ", defer.");
                    statSetPause(time.longValue(), IVivoOtaDexoptService.StatPauseType.ScreenOff);
                    writeStatToLogdata();
                    writeToDetailLogdata("Consumption exceeds " + maxConsumption2 + " ,is: " + consumption);
                    writeToDetailLogdata("duration: " + time + ", consumption ");
                    needSleep = true;
                    timeOnline = timeOnline2;
                } else if (batteryLevel < 20) {
                    statSetPause(time.longValue(), IVivoOtaDexoptService.StatPauseType.LowPower);
                    writeStatToLogdata();
                    writeToDetailLogdata("duration: " + time + ", lowpower");
                    VLog.i(TAG, "batteryLevel < 20, defer.");
                    needSleep = true;
                    timeOnline = timeOnline2;
                } else if (temp >= MAX_TEMPE) {
                    statSetPause(time.longValue(), IVivoOtaDexoptService.StatPauseType.OverHeat);
                    writeStatToLogdata();
                    writeToDetailLogdata("duration: " + time + ", overheat");
                    VLog.i(TAG, "temperature > " + MAX_TEMPE + ", defer.");
                    needSleep = true;
                    timeOnline = timeOnline2;
                    maxConsumption2 = maxConsumption2;
                } else {
                    statUnsetAllPause(time.longValue());
                    writeStatToLogdata();
                    return true;
                }
            } else {
                return true;
            }
        }
    }

    public void loadAbePackageUsage() throws InterruptedException, IOException {
        this.abePackageUsage = null;
        if (this.abeService == null) {
            try {
                connectAbeService();
                Thread.sleep(1000L);
            } catch (Exception e) {
                VLog.w(TAG, "Failed to connect ABE service.", e.fillInStackTrace());
            }
        }
        if (this.abeService == null) {
            return;
        }
        BufferedWriter writer = null;
        try {
            try {
                try {
                    List<String> packageUsageSort = getTopFgTimeList(100, this.abeService);
                    if (packageUsageSort != null) {
                        VLog.i(TAG, "packageUsageSort:" + packageUsageSort.size());
                    } else {
                        VLog.i(TAG, "packageUsageSort: null");
                    }
                    this.abePackageUsage = packageUsageSort;
                    if (packageUsageSort != null && !packageUsageSort.isEmpty()) {
                        VLog.w(TAG, "write packageUsageSort begin");
                        writer = new BufferedWriter(new FileWriter("/data/system/package-usage-sort-for-vab.list"));
                        for (String pkg : packageUsageSort) {
                            if (pkg != null) {
                                writer.write(pkg);
                                writer.newLine();
                                writer.flush();
                            }
                        }
                        VLog.w(TAG, "write packageUsageSort end");
                    }
                    if (writer != null) {
                        writer.close();
                    }
                } catch (Throwable th) {
                    if (writer != null) {
                        try {
                            writer.close();
                        } catch (IOException e2) {
                            VLog.w(TAG, "close packageUsageSort file error");
                        }
                    }
                    throw th;
                }
            } catch (IOException e3) {
                VLog.w(TAG, "close packageUsageSort file error");
            }
        } catch (Exception e4) {
            VLog.w(TAG, "write packageUsageSort failure", e4.fillInStackTrace());
            if (writer != null) {
                writer.close();
            }
        }
    }

    public List<String> getAbePackageUsage() {
        return this.abePackageUsage;
    }

    private List<String> getTopFgTimeList(int n, IAppTopUsageManager aIService) {
        if (aIService == null) {
            return null;
        }
        try {
            List<String> topFgTimeList = aIService.getTopFgTimeList(n);
            return topFgTimeList;
        } catch (RemoteException e) {
            VLog.e(TAG, "Failed to connect to IAppTopUsageManager:" + e);
            return null;
        }
    }

    public void initLogdata(boolean reserveExists) throws IOException {
        this.statStartBatteryLevel = 0;
        this.statEndBatteryLevel = 0;
        for (int i = 0; i < 4; i++) {
            this.statIsInPauseStates[i] = false;
            this.statPauseBeginTimes[i] = 0;
            this.statPauseDurations[i] = 0;
        }
        this.statPackages = 0;
        this.statImportantPackages = 0;
        this.statCompiledPackages = 0;
        this.statDuration = 0L;
        try {
            File file = new File("/logdata/recovery/last_postinstall_optimize");
            if (file.exists()) {
                if (!reserveExists) {
                    RandomAccessFile rFile = new RandomAccessFile(file, "rw");
                    rFile.setLength(0L);
                    rFile.close();
                    writeStatToLogdata();
                }
            } else {
                file.createNewFile();
                writeStatToLogdata();
            }
        } catch (IOException e) {
            VLog.w(TAG, "logdata file create error.");
            e.printStackTrace();
        }
        try {
            File file2 = new File("/logdata/recovery/last_postinstall_optimize_detail");
            if (file2.exists()) {
                if (!reserveExists) {
                    RandomAccessFile rFile2 = new RandomAccessFile(file2, "rw");
                    rFile2.setLength(0L);
                    rFile2.close();
                }
            } else {
                file2.createNewFile();
            }
            file2.setReadable(true, false);
            file2.setWritable(true, false);
        } catch (IOException e2) {
            VLog.w(TAG, "logdata file create error.");
            e2.printStackTrace();
        }
    }
}
