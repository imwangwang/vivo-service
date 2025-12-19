package com.vivo.services.nps.statistics;

import android.os.SystemClock;
import android.text.TextUtils;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class FwNpsLogcatHelper {
    private static final String KERNEL_LOG_DEVICE = "/dev/kmsg";
    private static final int MAX_LENGTH = 972800;
    private static final String REGEX_PATTERN_KERNEL_TIME = "\\d,\\d+,(\\d+),-.*";
    private static final String REGEX_PATTERN_LOGCAT_TIME = "(\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{3}) {1,2}\\d{3,} {1,2}\\d{3,}";
    private static final String TAG = FwNpsLogcatHelper.class.getSimpleName();
    private static volatile FwNpsLogcatHelper INSTANCE = null;
    private String mLogcat = null;
    private long mLastLogTime = 0;

    private FwNpsLogcatHelper() {
    }

    public static FwNpsLogcatHelper getInstance() {
        if (INSTANCE == null) {
            synchronized (FwNpsLogcatHelper.class) {
                if (INSTANCE == null) {
                    INSTANCE = new FwNpsLogcatHelper();
                }
            }
        }
        return INSTANCE;
    }

    public String requestLogcat(boolean needKernelLog) {
        return requestLogcat(false, 15000L);
    }

    public String requestLogcat(boolean needKernelLog, long logcatDuration) throws Throwable {
        if (SystemClock.elapsedRealtime() - this.mLastLogTime < VivoBackupCommonUtil.RETRY_BIND_INTERVAL) {
            return this.mLogcat;
        }
        StringBuilder builder = new StringBuilder();
        requestLogcat(builder, logcatDuration);
        if (needKernelLog) {
            requestKernelLog(builder, logcatDuration);
        }
        this.mLogcat = builder.toString();
        this.mLastLogTime = SystemClock.elapsedRealtime();
        return this.mLogcat;
    }

    /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:56:0x01c6
        	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
        	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
        */
    /* JADX WARN: Removed duplicated region for block: B:102:0x0185 A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:98:0x015e A[SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void requestLogcat(java.lang.StringBuilder r33, long r34) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 509
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.nps.statistics.FwNpsLogcatHelper.requestLogcat(java.lang.StringBuilder, long):void");
    }

    private void requestKernelLog(StringBuilder builder, long logcatDuration) throws Throwable {
        Throwable th;
        String packOfKernelLog;
        Pattern kernelTimePattern;
        Matcher m;
        int i;
        boolean enough;
        String[] linesOfKernelLog;
        int i2;
        int numOfBytes;
        String packOfKernelLog2;
        Pattern kernelTimePattern2 = Pattern.compile(REGEX_PATTERN_KERNEL_TIME);
        try {
            FileInputStream fis = new FileInputStream(KERNEL_LOG_DEVICE);
            try {
                try {
                    builder.append("\n-----kernel log begin-----\n");
                    int remainSize = 324266;
                    long current = SystemClock.elapsedRealtime();
                    boolean enough2 = false;
                    while (true) {
                        byte[] buffer = new byte[8192];
                        int numOfBytes2 = fis.read(buffer);
                        if (numOfBytes2 > 0) {
                            try {
                                String packOfKernelLog3 = new String(buffer, 0, numOfBytes2, StandardCharsets.UTF_8);
                                packOfKernelLog = packOfKernelLog3;
                            } catch (Throwable th2) {
                                th = th2;
                                try {
                                    fis.close();
                                    throw th;
                                } catch (Throwable th3) {
                                    th.addSuppressed(th3);
                                    throw th;
                                }
                            }
                        } else {
                            packOfKernelLog = null;
                        }
                        if (packOfKernelLog != null) {
                            String[] linesOfKernelLog2 = packOfKernelLog.split("\n");
                            int length = linesOfKernelLog2.length;
                            int i3 = 0;
                            int remainSize2 = remainSize;
                            while (true) {
                                if (i3 >= length) {
                                    kernelTimePattern = kernelTimePattern2;
                                    remainSize = remainSize2;
                                    enough2 = enough2;
                                    break;
                                }
                                String lineOfLog = linesOfKernelLog2[i3];
                                Matcher m2 = kernelTimePattern2.matcher(lineOfLog);
                                long logTime = -1;
                                if (m2.find()) {
                                    kernelTimePattern = kernelTimePattern2;
                                    m = m2;
                                    try {
                                        String rawTime = m.group(1);
                                        if (TextUtils.isEmpty(rawTime)) {
                                            remainSize2 -= appendLogToBuilder(builder, lineOfLog, remainSize2);
                                            i = i3;
                                            linesOfKernelLog = linesOfKernelLog2;
                                            i2 = length;
                                            numOfBytes = numOfBytes2;
                                            packOfKernelLog2 = packOfKernelLog;
                                            enough = enough2;
                                        } else {
                                            try {
                                                logTime = Long.parseLong(rawTime) / 1000;
                                            } catch (NumberFormatException e) {
                                                remainSize2 -= appendLogToBuilder(builder, lineOfLog, remainSize2);
                                                i = i3;
                                                linesOfKernelLog = linesOfKernelLog2;
                                                i2 = length;
                                                numOfBytes = numOfBytes2;
                                                packOfKernelLog2 = packOfKernelLog;
                                                enough = enough2;
                                            }
                                        }
                                        i3 = i + 1;
                                        kernelTimePattern2 = kernelTimePattern;
                                        enough2 = enough;
                                        linesOfKernelLog2 = linesOfKernelLog;
                                        length = i2;
                                        numOfBytes2 = numOfBytes;
                                        packOfKernelLog = packOfKernelLog2;
                                    } catch (Throwable th4) {
                                        th = th4;
                                        fis.close();
                                        throw th;
                                    }
                                } else {
                                    kernelTimePattern = kernelTimePattern2;
                                    m = m2;
                                }
                                i = i3;
                                enough = enough2;
                                int remainSize3 = remainSize2;
                                linesOfKernelLog = linesOfKernelLog2;
                                i2 = length;
                                numOfBytes = numOfBytes2;
                                packOfKernelLog2 = packOfKernelLog;
                                remainSize2 = isInterestingLog(current, logTime, logcatDuration) ? remainSize3 - appendLogToBuilder(builder, lineOfLog, remainSize3) : remainSize3;
                                if (logTime > current) {
                                    if (SystemAutoRecoverService.DEBUG) {
                                        VSlog.d(TAG, "Times up, no more kernel log");
                                    }
                                    enough2 = true;
                                    remainSize = remainSize2;
                                } else if (remainSize2 <= 0) {
                                    if (SystemAutoRecoverService.DEBUG) {
                                        VSlog.d(TAG, "no more size for kernel log");
                                    }
                                    enough2 = true;
                                    remainSize = remainSize2;
                                } else {
                                    i3 = i + 1;
                                    kernelTimePattern2 = kernelTimePattern;
                                    enough2 = enough;
                                    linesOfKernelLog2 = linesOfKernelLog;
                                    length = i2;
                                    numOfBytes2 = numOfBytes;
                                    packOfKernelLog = packOfKernelLog2;
                                }
                            }
                        } else {
                            kernelTimePattern = kernelTimePattern2;
                        }
                        if (enough2) {
                            fis.close();
                            return;
                        }
                        kernelTimePattern2 = kernelTimePattern;
                    }
                } catch (Throwable th5) {
                    th = th5;
                }
            } catch (IOException e2) {
                e = e2;
                VSlog.e(TAG, "Failed to append kernel log.", e);
            }
        } catch (IOException e3) {
            e = e3;
        }
    }

    private int appendLogToBuilder(StringBuilder builder, String log, int remainSize) {
        if (log.length() > remainSize) {
            log = log.substring(0, remainSize);
        }
        builder.append(log).append("\n");
        int consumedSize = log.length() + 2;
        return consumedSize;
    }

    private boolean isInterestingLog(long currentTime, long logTime, long logcatDuration) {
        return logTime > -1 && currentTime - logTime <= VivoBackupCommonUtil.RETRY_BIND_INTERVAL + logcatDuration && currentTime >= logTime;
    }
}
