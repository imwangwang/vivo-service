package com.android.server.power.stats;

import android.os.SystemProperties;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class LogUtils {
    private static boolean INFO = true;
    private static boolean DEBUG = true;
    private static boolean VERBOSE = false;
    private static List<ERROR> mErrors = new ArrayList();

    public static final class ERROR {
        public String info;
        public long now;
        public String tag;

        public ERROR(long _now, String _tag, String _info) {
            this.now = _now;
            this.tag = _tag;
            this.info = _info;
        }
    }

    public static void v(String tag, String msg) {
        if (VERBOSE) {
            VSlog.v(tag, msg);
        }
    }

    public static void d(String tag, String msg) {
        if (DEBUG) {
            VSlog.d(tag, msg);
        }
    }

    public static void i(String tag, String msg) {
        if (INFO) {
            VSlog.i(tag, msg);
        }
    }

    public static void w(String tag, String msg) {
        VSlog.w(tag, msg);
    }

    public static void w(String tag, String msg, Throwable t) {
        VSlog.w(tag, msg, t);
    }

    public static void e(String tag, String msg) {
        VSlog.e(tag, msg);
    }

    public static void e(String tag, String msg, long now, String model) {
        synchronized (LogUtils.class) {
            mErrors.add(new ERROR(now, model, msg));
        }
        VSlog.e(tag, msg);
        if (mErrors.size() > 100) {
            writeErrors(now);
        }
    }

    public static void tryWriteErrors(long now) {
        if (mErrors.size() > 10) {
            writeErrors(now);
        }
    }

    public static void writeErrors(long now) {
        List<ERROR> errors;
        if (mErrors.size() > 0) {
            synchronized (LogUtils.class) {
                errors = mErrors;
                mErrors = new ArrayList();
            }
            StoreUtils.getInstance().writeErrorsToBin(now, errors);
        }
    }

    public static void dump(PrintWriter pw) {
        if (mErrors.size() > 0) {
            pw.println("ERRORS SIZE = " + mErrors.size() + VivoWmsFoldUiUtil.COLON_SEPARATOR);
            synchronized (LogUtils.class) {
                for (ERROR error : mErrors) {
                    pw.println(StoreUtils.getFormattedDateSecond(error.now) + " : " + error.tag + ", " + error.info);
                }
            }
        }
    }

    public static void e(String tag, String msg, Throwable t) {
        VSlog.e(tag, msg, t);
    }

    public static void init() {
        String prop = SystemProperties.get("persist.sys.pem.log", "null");
        if ("i".equals(prop) || "I".equals(prop)) {
            setI();
            return;
        }
        if ("d".equals(prop) || "D".equals(prop)) {
            setD();
            return;
        }
        if ("v".equals(prop) || "V".equals(prop)) {
            setV();
        } else if (SystemAutoRecoverService.VALUE_SWITCH_OFF.equals(prop) || "OFF".equals(prop)) {
            setOff();
        }
    }

    public static void setI() {
        INFO = true;
        DEBUG = false;
        VERBOSE = false;
    }

    public static void setD() {
        INFO = true;
        DEBUG = true;
        VERBOSE = false;
    }

    public static void setV() {
        INFO = true;
        DEBUG = true;
        VERBOSE = true;
    }

    public static void setOff() {
        INFO = false;
        DEBUG = false;
        VERBOSE = false;
    }
}
