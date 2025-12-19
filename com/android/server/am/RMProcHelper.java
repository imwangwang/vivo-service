package com.android.server.am;

import android.util.ArrayMap;
import android.util.ArraySet;

/* loaded from: classes.dex */
public class RMProcHelper {
    public static final int ID_arrayset_services = 9;
    public static final int ID_boolean_cached = 7;
    public static final int ID_boolean_foregroundActivities = 5;
    public static final int ID_boolean_foregroundServices = 6;
    public static final int ID_boolean_hasActivities = 8;
    public static final int ID_boolean_hasShownUi = 4;
    public static final int ID_int_adjSource = 3;
    public static final int ID_int_appInfo_Flag = 16;
    public static final int ID_int_curAdj = 0;
    public static final int ID_int_curProcState = 2;
    public static final int ID_int_curRawAdj = 13;
    public static final int ID_int_curSchedGroup = 1;
    public static final int ID_int_freezeFlag = 15;
    public static final int ID_int_setSchedGroup = 14;
    public static final int ID_int_trimMemoryLevel = 11;
    public static final int ID_long_lastProviderTime = 12;
    public static final int ID_string_adjType = 10;
    public static final String TAG = "rms";

    public static void initialize() {
    }

    public static int getInt(Object pr, int id) {
        ProcessRecord app = (ProcessRecord) pr;
        switch (id) {
            case 0:
                return app.mState.getCurAdj();
            case 1:
                return app.mState.getCurrentSchedulingGroup();
            case 2:
                return app.mState.getCurProcState();
            case 3:
                return getAdjSourcePid(app.mState.getAdjSource());
            case 4:
            case 5:
            case 6:
            case 7:
            case 8:
            case 9:
            case 10:
            case 12:
            default:
                return 0;
            case 11:
                return app.mProfile.getTrimMemoryLevel();
            case 13:
                return app.mState.getCurRawAdj();
            case 14:
                return app.mState.getSetSchedGroup();
            case 15:
                return app.mFreezeFlags;
            case 16:
                if (app.info != null) {
                    return app.info.flags;
                }
                return 0;
        }
    }

    public static void setInt(Object pr, int id, int value) {
        ProcessRecord app = (ProcessRecord) pr;
        switch (id) {
            case 0:
                app.mState.setCurAdj(value);
                break;
            case 1:
                app.mState.setCurrentSchedulingGroup(value);
                break;
            case 2:
                app.mState.setCurProcState(value);
                break;
            case 11:
                app.mProfile.setTrimMemoryLevel(value);
                break;
            case 13:
                app.mState.setCurRawAdj(value);
                break;
        }
    }

    public static long getLong(Object pr, int id) {
        ProcessRecord app = (ProcessRecord) pr;
        switch (id) {
            case 12:
                return app.mProviders.getLastProviderTime();
            default:
                return 0L;
        }
    }

    public static void setBoolean(Object pr, int id, boolean value) {
    }

    public static boolean getBoolean(Object pr, int id) {
        ProcessRecord app = (ProcessRecord) pr;
        switch (id) {
            case 4:
                return app.mState.hasShownUi();
            case 5:
                return app.mState.hasForegroundActivities();
            case 6:
                return app.mServices.hasForegroundServices();
            case 7:
                return app.mState.isCached();
            case 8:
                return app.getActivitySizeLockFree() > 0;
            default:
                return false;
        }
    }

    public static void setString(Object pr, int id, String value) {
        ProcessRecord app = (ProcessRecord) pr;
        switch (id) {
            case 10:
                app.mState.setAdjType(value);
                break;
        }
    }

    public static String getString(Object pr, int id) {
        ProcessRecord app = (ProcessRecord) pr;
        switch (id) {
            case 10:
                return app.mState.getAdjType();
            default:
                return null;
        }
    }

    public static ArraySet<?> getArraySet(Object pr, int id) {
        ProcessRecord app = (ProcessRecord) pr;
        switch (id) {
            case 9:
                return app.mServices.getServices();
            default:
                return null;
        }
    }

    public static boolean isRunningRemoteAnimation(ProcessRecord app) {
        return app.mState.isRunningRemoteAnimation();
    }

    public static RMProcInfo getInfo(ProcessRecord app) {
        return (RMProcInfo) app.getVivoInjectInstance().getRMProcInfo();
    }

    private static int getAdjSourcePid(Object adjSource) {
        if (adjSource == null || !(adjSource instanceof ProcessRecord)) {
            return 0;
        }
        return ((ProcessRecord) adjSource).getPid();
    }

    public static void setLong(Object pr, int id, long value) {
    }

    public static ArrayMap<String, ?> getArrayMap(Object pr, int id) {
        return null;
    }

    public static Object getObject(Object pr, int id) {
        return null;
    }

    public static void setOject(Object pr, int id, Object value) {
    }
}
