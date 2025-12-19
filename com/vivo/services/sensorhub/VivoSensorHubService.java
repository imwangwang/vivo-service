package com.vivo.services.sensorhub;

import android.content.Context;
import android.os.Binder;
import android.os.Process;
import android.os.SystemProperties;
import android.os.UEventObserver;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedConfigurator;
import com.vivo.common.utils.VLog;
import com.vivo.sensor.implement.VivoSensorImpl;
import com.vivo.sensor.proximity.ProxConfig;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import vivo.app.sensorhub.IVivoSensorHub;

/* loaded from: classes.dex */
public class VivoSensorHubService extends IVivoSensorHub.Stub {
    protected static final int MSG_NOTIFY_ENG_MODE = 1;
    protected static final int MSG_UPDATE_SENSOR_CALI = 0;
    private static final int QCOM_DELAY = 15000;
    private static final String SENSOR_SUB_UEVENT_MATCH = "DEVPATH=/devices/virtual/sensorhub/monitor";
    private static final String TAG = "VivoSensorHubService";
    private static Context mContext;
    private static final String platform = SystemProperties.get(ISystemPropKey.PRODUCT_SOLUTION, "unkown").toLowerCase();
    private static final String project = SystemProperties.get(LcmProperty.VIVO_PRODUCT_MODEL_BBK, "unkown");
    private AieAbilityListener mAieAbilityListener;
    private SensorHubRestart mHubRestart;
    private UEventObserver mSensorHubObserver;
    private VivoSensorHubController mVivoSensorHubController;

    public VivoSensorHubService() {
        this.mAieAbilityListener = null;
        this.mVivoSensorHubController = null;
        this.mHubRestart = null;
        this.mSensorHubObserver = new UEventObserver() { // from class: com.vivo.services.sensorhub.VivoSensorHubService.1
            public void onUEvent(UEventObserver.UEvent event) {
                try {
                    String state = event.get("SENSOR_HUB_STATE");
                    VLog.d(VivoSensorHubService.TAG, "onUEvent state = " + state);
                    if ((state.equals("ready") || state.equals("on")) && VivoSensorHubService.this.mVivoSensorHubController != null) {
                        if (VivoSensorHubService.platform.equals(NetSchedConfigurator.SOLUTION_QCOM)) {
                            VivoSensorHubService.this.mVivoSensorHubController.handleSensorHubMessage(0, 15000L);
                        }
                        if (VivoSensorHubService.platform.equals(NetSchedConfigurator.SOLUTION_SAMSUNG) || VivoSensorHubService.platform.equals(NetSchedConfigurator.SOLUTION_MTK)) {
                            VivoSensorHubService.this.mVivoSensorHubController.handleSensorHubMessage(0, ProxConfig.getSendNVDelay());
                            VivoSensorHubService.this.mVivoSensorHubController.handleSensorHubMessage(1, ProxConfig.getSendNVDelay());
                        }
                        VivoSensorImpl.getInstance(VivoSensorHubService.mContext).notifySensorHubRestart();
                    }
                } catch (Exception e) {
                    VLog.e(VivoSensorHubService.TAG, "onUEvent e:" + e);
                }
            }
        };
    }

    public VivoSensorHubService(Context context) throws NumberFormatException {
        this.mAieAbilityListener = null;
        this.mVivoSensorHubController = null;
        this.mHubRestart = null;
        this.mSensorHubObserver = new UEventObserver() { // from class: com.vivo.services.sensorhub.VivoSensorHubService.1
            public void onUEvent(UEventObserver.UEvent event) {
                try {
                    String state = event.get("SENSOR_HUB_STATE");
                    VLog.d(VivoSensorHubService.TAG, "onUEvent state = " + state);
                    if ((state.equals("ready") || state.equals("on")) && VivoSensorHubService.this.mVivoSensorHubController != null) {
                        if (VivoSensorHubService.platform.equals(NetSchedConfigurator.SOLUTION_QCOM)) {
                            VivoSensorHubService.this.mVivoSensorHubController.handleSensorHubMessage(0, 15000L);
                        }
                        if (VivoSensorHubService.platform.equals(NetSchedConfigurator.SOLUTION_SAMSUNG) || VivoSensorHubService.platform.equals(NetSchedConfigurator.SOLUTION_MTK)) {
                            VivoSensorHubService.this.mVivoSensorHubController.handleSensorHubMessage(0, ProxConfig.getSendNVDelay());
                            VivoSensorHubService.this.mVivoSensorHubController.handleSensorHubMessage(1, ProxConfig.getSendNVDelay());
                        }
                        VivoSensorImpl.getInstance(VivoSensorHubService.mContext).notifySensorHubRestart();
                    }
                } catch (Exception e) {
                    VLog.e(VivoSensorHubService.TAG, "onUEvent e:" + e);
                }
            }
        };
        mContext = context;
        this.mVivoSensorHubController = new VivoSensorHubController(context);
        if (this.mVivoSensorHubController == null) {
            VLog.e(TAG, "mVivoSensorHubController is null");
            return;
        }
        this.mVivoSensorHubController.handleSensorHubMessage(0, ProxConfig.getSendNVDelay());
        this.mSensorHubObserver.startObserving(SENSOR_SUB_UEVENT_MATCH);
        this.mVivoSensorHubController.notifyProxType();
        if (project.contains("PD1824")) {
            this.mHubRestart = new SensorHubRestart(mContext);
        }
        this.mAieAbilityListener = new AieAbilityListener(mContext);
    }

    public void notifySensorActiveInfo(int type, int enable) {
        if (Binder.getCallingPid() != Process.myPid()) {
            return;
        }
        VivoSensorImpl.getInstance(mContext).notifySensorActiveInfo(type, enable);
    }

    public void notifySensorRegisterInfo(String pkg, int type, int enable) {
        if (Binder.getCallingPid() != Process.myPid()) {
            return;
        }
        VivoSensorImpl.getInstance(mContext).notifySensorRegisterInfo(pkg, type, enable);
    }

    public void notifyRealHardwareBrightness(int br) {
        VivoSensorImpl.getInstance(mContext).notifyRealHardwareBrightness(br);
    }
}
