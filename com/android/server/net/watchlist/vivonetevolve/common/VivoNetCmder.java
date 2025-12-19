package com.android.server.net.watchlist.vivonetevolve.common;

import android.net.INetd;
import android.net.util.NetdService;
import android.os.RemoteException;
import com.android.internal.net.CmdResultParcel;
import com.android.internal.net.IOemNetd;
import com.android.server.net.watchlist.vivonetevolve.base.VneLog;
import java.util.Arrays;

/* loaded from: classes.dex */
public class VivoNetCmder {
    public static final String TAG = "VNE-VivoNetCmder";
    private static VivoNetCmder sInstance;
    private INetd mINetd;
    private IOemNetd mOemNetd;

    private VivoNetCmder() {
        connNetd();
    }

    public static synchronized VivoNetCmder getInstance() {
        if (sInstance == null) {
            sInstance = new VivoNetCmder();
        }
        return sInstance;
    }

    private boolean connNetd() {
        this.mINetd = NetdService.get(10000L);
        if (this.mINetd == null) {
            loge("connNetd timeout");
            return false;
        }
        try {
            this.mOemNetd = IOemNetd.Stub.asInterface(this.mINetd.getOemNetd());
        } catch (Exception e) {
            loge("connNetd error:" + e);
        }
        return this.mOemNetd != null;
    }

    public boolean runCmdWithSimpleResult(String cmd) {
        boolean success = false;
        if (this.mOemNetd == null) {
            loge("runCmdWithSimpleResult error because oemNetd is null!, cmd:" + cmd);
            return false;
        }
        try {
            int errorCode = this.mOemNetd.runCommand(cmd);
            success = errorCode == 0;
            if (errorCode != 0) {
                loge("runCmdWithSimpleResult error:" + errorCode + ", cmd:" + cmd);
            }
        } catch (Exception e) {
            logd("runCmdWithSimpleResult error ex:" + e + ", cmd:" + cmd);
        }
        logd("runCmdWithSimpleResult:" + cmd + ", result:" + (!success ? "error" : "success"));
        return success;
    }

    public boolean runCmdWithSimpleResultArgs(String[] args) {
        String cmdForLog = Arrays.toString(args);
        boolean success = false;
        if (this.mOemNetd == null) {
            loge("runCmdWithSimpleResultArgs error because oemNetd is null!, cmd:" + cmdForLog);
            return false;
        }
        try {
            int errorCode = this.mOemNetd.runCommandArgs(args);
            success = errorCode == 0;
            if (errorCode != 0) {
                loge("runCmdWithSimpleResultArgs error:" + errorCode + ", cmd:" + cmdForLog);
            }
        } catch (Exception e) {
            logd("runCmdWithSimpleResultArgs error ex:" + e + ", cmd:" + cmdForLog);
        }
        logd("runCmdWithSimpleResultArgs:" + cmdForLog + ", result:" + (!success ? "error" : "success"));
        return success;
    }

    public CmdResultParcel runCmdWithResultArgs(String[] args) throws RemoteException {
        String cmdForLog = Arrays.toString(args);
        if (this.mOemNetd == null) {
            loge("runCmdWithResultArgs error because oemNetd is null!, cmd:" + cmdForLog);
            return null;
        }
        CmdResultParcel cmdResultParcel = null;
        try {
            cmdResultParcel = this.mOemNetd.executeCmdArgs(args);
        } catch (Exception e) {
            logd("runCmdWithResultArgs error ex:" + e + ", cmd:" + cmdForLog);
        }
        logd("runCmdWithResultArgs:" + cmdForLog + ", result:" + cmdResultParcel);
        return cmdResultParcel;
    }

    public CmdResultParcel runCmdWithResult(String cmd) throws RemoteException {
        if (this.mOemNetd == null) {
            loge("runCmdWithResult error because oemNetd is null!, cmd:" + cmd);
            return null;
        }
        CmdResultParcel cmdResultParcel = null;
        try {
            cmdResultParcel = this.mOemNetd.executeCmd(cmd);
        } catch (Exception e) {
            logd("runCmdWithResult error ex:" + e + ", cmd:" + cmd);
        }
        logd("runCmdWithResult:" + cmd + ", result:" + cmdResultParcel);
        return cmdResultParcel;
    }

    private static void logd(String s) {
        VneLog.d(TAG, s);
    }

    private static void logw(String s) {
        VneLog.w(TAG, s);
    }

    private static void loge(String s) {
        VneLog.e(TAG, s);
    }
}
