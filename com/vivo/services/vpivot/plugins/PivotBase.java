package com.vivo.services.vpivot.plugins;

import android.os.Build;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.vpivot.PivotJniHandler;
import com.vivo.services.vpivot.utils.PivotData;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class PivotBase {
    public boolean DEBUG;
    public final String TAG = "VP_Base";

    public PivotBase() {
        this.DEBUG = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes") || Build.TYPE.equals("eng");
    }

    public boolean sendVivoCheckEvent(short wpID, PivotData mData, String strOperate, String buffer) {
        try {
            JSONObject jsonObject = new JSONObject();
            if (wpID > 0) {
                jsonObject.put("wpID", (int) wpID);
            }
            if (mData != null) {
                int uid = mData.getInt("uid");
                if (uid > 0) {
                    jsonObject.put("uid", uid);
                }
                int pid = mData.getInt("pid");
                if (pid > 0) {
                    jsonObject.put("pid", pid);
                }
                String procName = mData.getString(VBoostEventConstants.BUNDLE_KEY_PROCESS_NAME);
                if (procName != null) {
                    jsonObject.put(VBoostEventConstants.BUNDLE_KEY_PROCESS_NAME, procName);
                }
                String pkgName = mData.getString(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME);
                if (pkgName != null) {
                    jsonObject.put(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, pkgName);
                }
                String clsName = mData.getString("className");
                if (clsName != null) {
                    jsonObject.put("className", clsName);
                }
                String reason = mData.getString("reason");
                if (reason != null) {
                    jsonObject.put("reason", reason);
                }
            }
            if (strOperate != null) {
                jsonObject.put("operate", strOperate);
            }
            if (buffer != null) {
                jsonObject.put("buffer", buffer);
            }
            if (this.DEBUG) {
                VLog.d("VP_Base", "next event=" + jsonObject.toString());
            }
            PivotJniHandler.sendEvent(jsonObject.toString());
            return true;
        } catch (Throwable e) {
            VLog.e("VP_Base", "send monitor event exception", e);
            return false;
        }
    }
}
