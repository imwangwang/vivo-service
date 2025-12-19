package com.vivo.services.aod;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Binder;
import android.os.SystemProperties;
import android.os.Trace;
import android.util.Log;
import com.android.server.am.firewall.VivoFirewall;
import com.vivo.services.aod.Constants;

/* loaded from: classes.dex */
public final class DebugConfig {
    public static final String CACHE_PATH = "data/vivo-common/aod_cache";
    public static final String TAG_AOD = "AOD#";
    public static final boolean LOGGABLE = SystemProperties.getBoolean(Constants.Property.DEBUG, false);
    public static final boolean CACHE_BITMAP = SystemProperties.getBoolean(Constants.Property.CACHE_BMP, false);

    public static final class Tracer {
        public Tracer(String tag, String msg, Runnable task) {
            Trace.traceBegin(2L, msg);
            long timeBefore = System.nanoTime();
            task.run();
            long timeAfter = System.nanoTime();
            Trace.endSection();
            if (DebugConfig.LOGGABLE) {
                Log.d(tag, msg + ", take " + ((float) ((timeAfter - timeBefore) / 1000000.0d)) + " ms");
            }
        }
    }

    public static String getCallingProcessName(Context context) {
        ActivityManager am = (ActivityManager) context.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        int callingUid = Binder.getCallingUid();
        int callingPid = Binder.getCallingPid();
        for (ActivityManager.RunningAppProcessInfo info : am.getRunningAppProcesses()) {
            if (info.uid == callingUid && info.pid == callingPid) {
                return info.processName;
            }
        }
        return "unknown";
    }
}
