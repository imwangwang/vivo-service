package com.vivo.services.engineerutile;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Handler;
import android.os.SystemProperties;
import android.util.Log;
import com.android.server.LocalServices;
import com.android.server.SystemServiceManager;
import com.android.server.am.firewall.VivoFirewall;
import java.util.List;
import vivo.app.engineerutile.IBBKEngineerUtileService;

/* loaded from: classes.dex */
public class BBKEngineerUtileService extends IBBKEngineerUtileService.Stub {
    private static final String TAG = "BBKEngineerUtileService";
    private Context mContext;
    private Handler mHandler = new Handler();

    public BBKEngineerUtileService(Context context) {
        this.mContext = null;
        Log.d(TAG, "BBKEngineerUtileService service start");
        this.mContext = context;
        new BBKEngineerPowerSave(this.mContext);
        startPcbaService();
        new VivoEmInit(context).initIVivoEm();
    }

    public int isServiceWork(String serviceName) throws SecurityException {
        ActivityManager mAM = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        List<ActivityManager.RunningServiceInfo> mList = mAM.getRunningServices(200);
        if (mList == null) {
            Log.v(TAG, "service list null");
            return 0;
        }
        Log.v(TAG, "List.size():" + mList.size());
        for (int i = mList.size() - 1; i >= 0; i--) {
            if (serviceName.equals(mList.get(i).service.getClassName())) {
                Log.v(TAG, "position:" + i);
                return 1;
            }
        }
        return 0;
    }

    public void sendBroadcastFromAtcid(String name, String action, String extra) {
        new BBKEngineerUtil(this.mContext).sendBroadcastFromAtcid(name, action, extra);
    }

    private void startPcbaService() {
        String mLock = SystemProperties.get("ro.pcba.control", "1");
        if ("1".equals(mLock)) {
            return;
        }
        Log.v(TAG, "start PCBAFloatView");
        SystemServiceManager ssm = (SystemServiceManager) LocalServices.getService(SystemServiceManager.class);
        if (ssm != null) {
            ssm.startService(PCBAFloatView.class);
        }
    }
}
