package com.android.server.location;

import com.vivo.common.utils.VLog;
import java.time.format.DateTimeFormatter;

/* loaded from: classes.dex */
public class VivoLocationLogger {
    public static final int ASSERT = 7;
    public static final int DEBUG = 3;
    public static final int ERROR = 6;
    public static final int INFO = 4;
    public static final int VERBOSE = 2;
    public static final int WARN = 5;
    private static VivoLocationLogger sInstance;
    private DateTimeFormatter mDateFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss.SSS ");
    private VivoLocationDiagnosticManager mDiagnoster = VivoLocationDiagnosticManager.getInstance();

    public static synchronized VivoLocationLogger getInstance() {
        if (sInstance == null) {
            sInstance = new VivoLocationLogger();
        }
        return sInstance;
    }

    private VivoLocationLogger() {
    }

    public void loopLog(String tag, String log) {
        loopLog(tag, log, "I");
    }

    public void loopLog(String tag, String log, String level) {
        this.mDiagnoster.Log(tag, log, level);
    }

    public int v(String tag, String msg, boolean looplog) {
        if (looplog) {
            loopLog(tag, msg, "V");
        }
        return VLog.v(tag, msg);
    }

    public int d(String tag, String msg, boolean looplog) {
        if (looplog) {
            loopLog(tag, msg, "D");
        }
        return VLog.v(tag, msg);
    }

    public int i(String tag, String msg, boolean looplog) {
        if (looplog) {
            loopLog(tag, msg, "I");
        }
        return VLog.v(tag, msg);
    }

    public int w(String tag, String msg, boolean looplog) {
        if (looplog) {
            loopLog(tag, msg, "W");
        }
        return VLog.v(tag, msg);
    }

    public int e(String tag, String msg, boolean looplog) {
        if (looplog) {
            loopLog(tag, msg, "E");
        }
        return VLog.v(tag, msg);
    }

    public int v(String tag, String msg) {
        return VLog.v(tag, msg);
    }

    public int d(String tag, String msg) {
        return VLog.d(tag, msg);
    }

    public int i(String tag, String msg) {
        return VLog.i(tag, msg);
    }

    public int w(String tag, String msg) {
        return VLog.w(tag, msg);
    }

    public int e(String tag, String msg) {
        return VLog.e(tag, msg);
    }

    public int v(String tag, String msg, Throwable tr) {
        return VLog.v(tag, msg, tr);
    }

    public int d(String tag, String msg, Throwable tr) {
        return VLog.d(tag, msg, tr);
    }

    public int i(String tag, String msg, Throwable tr) {
        return VLog.i(tag, msg, tr);
    }

    public int w(String tag, String msg, Throwable tr) {
        return VLog.w(tag, msg, tr);
    }

    public int e(String tag, String msg, Throwable tr) {
        return VLog.e(tag, msg, tr);
    }

    public boolean isLoggable(String tag, int level) {
        return VLog.isLoggable(tag, level);
    }

    public String getStackTraceString(Throwable tr) {
        return VLog.getStackTraceString(tr);
    }
}
