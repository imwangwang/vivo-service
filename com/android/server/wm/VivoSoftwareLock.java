package com.android.server.wm;

import android.app.IActivityController;
import android.os.Binder;
import android.os.IBinder;
import com.android.server.uri.NeededUriGrants;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoSoftwareLock {
    private static final String TAG = "VivoSoftwareLock";
    public static IBinder mInterceptedResultTo = null;
    public static String mInterceptedResultWho = null;
    public static int mInterceptedRequestCode = 0;
    public static ActivityRecord mInterceptedResultRecord = null;
    public static ActivityRecord mInterceptedSourceRecord = null;
    public static int mInterceptedCallingUid = -1;
    public static NeededUriGrants mNeededUriGrants = null;
    public static String mInterceptedCallingPackage = null;
    public static boolean isSecureController = false;
    public static boolean isInDaemon = false;
    private static int sControllerPid = 0;
    private static int sVivoControllerPid = 0;
    private static int sControllerUid = 0;
    private static int sVivoControllerUid = 0;
    private static boolean interceptedRecordEnable = false;

    public static boolean isInterceptedRecordEnable() {
        return interceptedRecordEnable;
    }

    public static void setInterceptedRecord(boolean enable) {
        interceptedRecordEnable = enable;
    }

    public static ActivityRecord getInterceptedResultRecord() {
        return mInterceptedResultRecord;
    }

    public static ActivityRecord getInterceptedSourceRecord() {
        return mInterceptedSourceRecord;
    }

    public static void setInterceptedSourceRecord(ActivityRecord a) {
        mInterceptedSourceRecord = a;
    }

    public static String getInterceptedResultWho() {
        return mInterceptedResultWho;
    }

    public static IBinder getInterceptedResultTo() {
        return mInterceptedResultTo;
    }

    public static int getInterceptedRequestCode() {
        return mInterceptedRequestCode;
    }

    public static int getInterceptedCallingUid() {
        return mInterceptedCallingUid;
    }

    public NeededUriGrants getInterceptedNeededUriGrants() {
        return mNeededUriGrants;
    }

    public static void setInterceptedCallingUid(int uid) {
        mInterceptedCallingUid = uid;
    }

    public String getInterceptedCallingPackage() {
        return mInterceptedCallingPackage;
    }

    public static void setInterceptedCallingPackage(String callingPackage) {
        mInterceptedCallingPackage = callingPackage;
    }

    public static void setInterceptedNeededUriGrants(NeededUriGrants neededUriGrants) {
        mNeededUriGrants = neededUriGrants;
    }

    public static void setInterceptedResultValue(ActivityRecord resultRecord, IBinder resultTo, String resultWho, int requestcode) {
        mInterceptedResultRecord = resultRecord;
        mInterceptedResultTo = resultTo;
        mInterceptedResultWho = resultWho;
        mInterceptedRequestCode = requestcode;
    }

    public static void restoreControllerValue() {
        sControllerPid = 0;
        sControllerUid = 0;
    }

    public static int getControllerPid() {
        return sControllerPid;
    }

    public static int getControllerUid() {
        return sControllerUid;
    }

    public static void restoreVivoControllerValue() {
        sVivoControllerPid = 0;
        sVivoControllerUid = 0;
    }

    public static int getVivoControllerPid() {
        return sVivoControllerPid;
    }

    public static int getVivoControllerUid() {
        return sVivoControllerUid;
    }

    public static void setVivoControllerPid(int pid) {
        sVivoControllerPid = pid;
    }

    public static void setVivoControllerUid(int uid) {
        sVivoControllerUid = uid;
    }

    public static void setSecureController(IActivityController controller, boolean imAMonkey, WindowProcessControllerMap mProcessMap) {
        sControllerPid = controller != null ? Binder.getCallingPid() : 0;
        sControllerUid = controller != null ? Binder.getCallingUid() : 0;
        VSlog.i(TAG, "Controller Pid : " + sControllerPid + " amonkey:" + imAMonkey);
        WindowProcessController processController = mProcessMap.getProcess(sControllerPid);
        isInDaemon = false;
        isSecureController = false;
        if (processController != null && (processController.mName.startsWith("com.iqoo.secure") || processController.mName.startsWith("com.vivo.daemonService"))) {
            isSecureController = true;
            if (processController.mName.startsWith("com.vivo.daemonService")) {
                isInDaemon = true;
            }
        } else {
            isSecureController = false;
        }
        VSlog.i(TAG, "isSecureController : " + isSecureController + "isInDaemon:" + isInDaemon);
    }
}
