package com.android.server.location;

import android.app.ActivityManager;
import android.content.Context;
import android.location.GnssStatus;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.os.SystemProperties;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.location.VivoLocConf;
import com.android.server.location.VivoLocationDebugPanel;
import com.android.server.location.provider.LocationProviderManager;
import com.android.server.location.vcode.TaskAppRequest;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.common.utils.VLog;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class VivoMapsDataTransManager {
    public static final int ASSIST_FLAG_REF_LOCATION = 1;
    public static final int ASSIST_FLAG_REF_TIME = 4;
    public static final int ASSIST_FLAG_REF_XTRA = 2;
    private static final String MAP_AMAP = "com.autonavi.minimap";
    private static final String MAP_BAIDU = "com.baidu.BaiduMap";
    private static final String MAP_TENCENT = "com.tencent.map";
    private static final String TAG = "VivoMapsDataTransManager";
    private static volatile VivoMapsDataTransManager sInstance = null;
    private Context mContext;
    private Handler mHandler;
    private boolean mTransEnable = false;
    private boolean mIsSupportAmap = false;
    private boolean mIsSupportBaidu = false;
    private boolean mIsSupportTencent = false;
    private ActivityManager mActivityManager = null;
    private String mPlatform = "";
    private AmapData amapData = null;
    private int mGnssStatus = 0;
    private long sendGpsTimeOutTime = 0;
    private VivoLocationManagerServiceCallback mVivoLocationManagerServiceCallback = VivoLocationManagerServiceCallback.getInstance();

    public static VivoMapsDataTransManager getInstance() {
        if (sInstance == null) {
            synchronized (VivoMapsDataTransManager.class) {
                if (sInstance == null) {
                    sInstance = new VivoMapsDataTransManager();
                }
            }
        }
        return sInstance;
    }

    private class AmapData {
        private int mAssistDataFlag;
        private long mCallLocationToAmap;
        private long mGnssLastReport;
        private int mSvCount;
        private int mSvCountOver0;
        private int mSvCountOver20;
        private long mSvLastReport;
        private int mUsedSatellites;
        private long pgaGainTime;

        private AmapData() {
            this.mSvCount = -100;
            this.mSvCountOver0 = -100;
            this.mSvCountOver20 = -100;
            this.mUsedSatellites = 0;
            this.mCallLocationToAmap = 0L;
            this.mGnssLastReport = -100L;
            this.mSvLastReport = 0L;
            this.mAssistDataFlag = 0;
            this.pgaGainTime = 0L;
        }

        public String toString() {
            return "SvCount=" + this.mSvCount + ",SvCountOver0=" + this.mSvCountOver0 + ",SvCountOver20=" + this.mSvCountOver20 + ",UsedSatellites=" + this.mUsedSatellites + ",CallLocationToAmap=" + (SystemClock.elapsedRealtime() - this.mCallLocationToAmap) + ",GnssLastReport=" + (System.currentTimeMillis() - VivoMapsDataTransManager.this.amapData.mGnssLastReport) + ",SvLastReport=" + (SystemClock.elapsedRealtime() - this.mSvLastReport) + ",AssistDataFlag=" + this.mAssistDataFlag + ",pgaGainTime=" + (SystemClock.elapsedRealtime() - this.pgaGainTime) + "\n";
        }
    }

    private VivoMapsDataTransManager() {
        VivoLocationDebugPanel.getInstance().addDebugStringCallback("地图数据交互", new VivoLocationDebugPanel.DebugStringCallback() { // from class: com.android.server.location.VivoMapsDataTransManager$$ExternalSyntheticLambda1
            @Override // com.android.server.location.VivoLocationDebugPanel.DebugStringCallback
            public final String getDebugString() {
                return this.f$0.getDebugString();
            }
        });
    }

    public void init(Context context) {
        VivoLocConf.getInstance().registerListener(VivoLocConf.MAPS_DATA_TRANS, new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.VivoMapsDataTransManager$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.updateMapsDataTransConfig(contentValuesList);
            }
        });
        this.mContext = context;
        this.mActivityManager = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        this.mPlatform = SystemProperties.get(ISystemPropKey.PRODUCT_SOLUTION, "unknow");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateMapsDataTransConfig(ContentValuesList list) {
        this.mTransEnable = "on".equals(list.getValue("switchState"));
        this.mIsSupportAmap = false;
        this.mIsSupportBaidu = false;
        this.mIsSupportTencent = false;
        String supportMaps = list.getValue("supportMaps");
        if (supportMaps != null && !supportMaps.isEmpty()) {
            if (supportMaps.contains(MAP_AMAP)) {
                this.mIsSupportAmap = true;
            }
            if (supportMaps.contains(MAP_BAIDU)) {
                this.mIsSupportBaidu = true;
            }
            if (supportMaps.contains(MAP_TENCENT)) {
                this.mIsSupportTencent = true;
            }
        }
        VLog.d(TAG, "updateMapsDataTransConfig, mTransEnable:" + this.mTransEnable + ", supportAmap:" + this.mIsSupportAmap);
    }

    public boolean isEnable() {
        return this.mTransEnable;
    }

    public synchronized void startNavigating() {
        if (this.mTransEnable) {
            if (this.amapData == null) {
                this.amapData = new AmapData();
            }
            this.mGnssStatus = 1;
            VLog.d(TAG, "startNavigating");
        }
    }

    public synchronized void stopNavigating() {
        if (this.mTransEnable) {
            this.amapData = null;
            this.mGnssStatus = 0;
            VLog.d(TAG, "stopNavigating");
        }
    }

    public synchronized void onReportLocation(Location location) {
        if (this.mTransEnable && this.amapData != null && location != null) {
            this.amapData.mGnssLastReport = location.getTime();
        }
    }

    public synchronized void onReportSvStatus(GnssStatus gnssStatus) {
        if (this.mTransEnable && this.amapData != null && gnssStatus != null) {
            this.amapData.mUsedSatellites = 0;
            this.amapData.mSvCountOver0 = 0;
            this.amapData.mSvCountOver20 = 0;
            this.amapData.mSvCount = gnssStatus.getSatelliteCount();
            for (int i = 0; i < gnssStatus.getSatelliteCount(); i++) {
                if (gnssStatus.usedInFix(i)) {
                    this.amapData.mUsedSatellites++;
                }
                if (gnssStatus.getCn0DbHz(i) > 0.0f) {
                    this.amapData.mSvCountOver0++;
                    if (gnssStatus.getCn0DbHz(i) > 20.0f) {
                        this.amapData.mSvCountOver20++;
                    }
                }
            }
            this.amapData.mSvLastReport = SystemClock.elapsedRealtime();
        }
    }

    public synchronized void onLocationSendComplete(LocationProviderManager.Registration registration) {
        if (this.mTransEnable && this.amapData != null) {
            String packageName = registration.getIdentity().getPackageName();
            if (this.mIsSupportAmap && MAP_AMAP.equals(packageName)) {
                this.amapData.mCallLocationToAmap = SystemClock.elapsedRealtime();
            }
        }
    }

    public synchronized void updatePgaGain(int pgaGainL1, int pgaGainL5) {
        if (this.mTransEnable && this.amapData != null) {
            if ("MTK".equals(this.mPlatform)) {
                if (pgaGainL1 <= 6 || pgaGainL5 <= -6) {
                    this.amapData.pgaGainTime = SystemClock.elapsedRealtime();
                    VLog.d(TAG, "updatePgaGain,L1:" + pgaGainL1 + ",L5:" + pgaGainL5);
                }
            } else if ("QCOM".equals(this.mPlatform) && (pgaGainL1 <= -8 || pgaGainL5 <= -8)) {
                this.amapData.pgaGainTime = SystemClock.elapsedRealtime();
                VLog.d(TAG, "updatePgaGain,L1:" + pgaGainL1 + ",L5:" + pgaGainL5);
            }
        }
    }

    public synchronized void injectLocation() {
        if (this.mTransEnable && this.amapData != null) {
            this.amapData.mAssistDataFlag |= 1;
            VLog.d(TAG, "flagUpdate[injectLocation]:" + this.amapData.mAssistDataFlag);
        }
    }

    public synchronized void updateXtraStatus(boolean valid) {
        if (this.mTransEnable && this.amapData != null) {
            if (valid) {
                this.amapData.mAssistDataFlag |= 2;
            } else {
                this.amapData.mAssistDataFlag &= -3;
            }
            VLog.d(TAG, "flagUpdate[updateXtraStatus]:" + this.amapData.mAssistDataFlag);
        }
    }

    public synchronized void updateRefTimeStatus(boolean valid) {
        if (this.mTransEnable && this.amapData != null) {
            if (valid) {
                this.amapData.mAssistDataFlag |= 4;
            } else {
                this.amapData.mAssistDataFlag &= -5;
            }
            VLog.d(TAG, "flagUpdate[updateRefTimeStatus]:" + this.amapData.mAssistDataFlag);
        }
    }

    public void sendExtraCommand(String[] strArr, String str, String str2, Bundle bundle, LocationProviderManager.Registration registration) {
        int i;
        VivoMapsDataTransManager vivoMapsDataTransManager = this;
        VLog.d(TAG, "sendExtraCommand:" + str2);
        if (!vivoMapsDataTransManager.mTransEnable || strArr == null || bundle == null) {
            return;
        }
        int length = strArr.length;
        int i2 = 0;
        while (i2 < length) {
            String str3 = strArr[i2];
            if (vivoMapsDataTransManager.mIsSupportAmap && MAP_AMAP.equals(str3) && "gps".equals(str) && "send_gps_timeout".equals(str2) && SystemClock.elapsedRealtime() - vivoMapsDataTransManager.sendGpsTimeOutTime >= 8000) {
                int i3 = !vivoMapsDataTransManager.mVivoLocationManagerServiceCallback.isMock(str) ? 1 : 0;
                if (vivoMapsDataTransManager.mActivityManager != null) {
                    i = !vivoMapsDataTransManager.mActivityManager.isFrozenPackage(str3) ? 1 : 0;
                } else {
                    i = 1;
                }
                if (registration == null) {
                    bundle.putInt("app_active", -100);
                    bundle.putInt("app_permission", -100);
                    bundle.putLong("app_last_report_second", -100L);
                    bundle.putInt("app_power_mode", -100);
                    bundle.putInt("app_forground", -100);
                    sendExtraCommand(strArr, str, str2, bundle, i3, i);
                } else {
                    registration.isActive();
                    registration.getPermissionLevel();
                    if (registration.getLastDeliveredLocation() != null) {
                        Math.abs(System.currentTimeMillis() - registration.getLastDeliveredLocation().getTime());
                    }
                    registration.getIsUsingHighPower();
                    registration.isForeground();
                    return;
                }
            }
            i2++;
            vivoMapsDataTransManager = this;
        }
    }

    public synchronized void sendExtraCommand(String[] packageNames, String provider, String command, Bundle extras, int isMock, int isFrozen) {
        if (this.amapData != null) {
            extras.putInt("satellite_used", this.amapData.mUsedSatellites);
            int isCalled = SystemClock.elapsedRealtime() - this.amapData.mCallLocationToAmap <= VivoNetEvolve.RETRY_INTERVAL_UNIT ? 1 : 0;
            extras.putInt("interface_ok", isCalled);
            extras.putLong("gnss_last_report_second", Math.abs(System.currentTimeMillis() - this.amapData.mGnssLastReport));
            int chipType = isCalled;
            if (SystemClock.elapsedRealtime() - this.amapData.pgaGainTime <= 10000) {
                chipType = 5;
            } else if (this.amapData.mSvCountOver0 < 4) {
                chipType = 2;
            } else if (this.amapData.mAssistDataFlag == 0) {
                chipType = 0;
            }
            extras.putInt("chip-ok", chipType);
            if (SystemClock.elapsedRealtime() - this.amapData.mSvLastReport > VivoBackupCommonUtil.RETRY_BIND_INTERVAL) {
                extras.putInt("satellite_all_count", -100);
                extras.putInt("satellite_snr_over0_count", -100);
                extras.putInt("satellist_snr_over20_count", -100);
            } else {
                extras.putInt("satellite_all_count", this.amapData.mSvCount);
                extras.putInt("satellite_snr_over0_count", this.amapData.mSvCountOver0);
                extras.putInt("satellist_snr_over20_count", this.amapData.mSvCountOver20);
            }
        } else {
            extras.putInt("satellite_used", 0);
            extras.putInt("interface_ok", 0);
            extras.putInt("app_active", -100);
            extras.putInt("app_permission", -100);
            extras.putLong("app_last_report_second", -100L);
            extras.putInt("app_power_mode", -100);
            extras.putInt("app_forground", -100);
            extras.putLong("gnss_last_report_second", -100L);
            extras.putInt("satellite_all_count", -100);
            extras.putInt("satellite_snr_over0_count", -100);
            extras.putInt("satellist_snr_over20_count", -100);
            extras.putInt("chip-ok", 0);
        }
        extras.putInt("control_ok", isFrozen);
        extras.putInt("app_control", isFrozen);
        extras.putInt("system_ok", 1);
        extras.putString("app_control_log", "");
        extras.putInt("gnss_real", isMock);
        extras.putInt(TaskAppRequest.OtherRequest.API_GNSS_STATUS, this.mGnssStatus);
        this.sendGpsTimeOutTime = SystemClock.elapsedRealtime();
        VLog.d(TAG, "send extras:" + extras.toString());
    }

    public String getDebugString() {
        StringBuffer sbf = new StringBuffer();
        sbf.append("CONFIG:").append("\n");
        sbf.append("Enable:").append(this.mTransEnable).append("\n");
        sbf.append("SupportAmap:").append(this.mIsSupportAmap).append("\n");
        sbf.append("AMAPDATA:").append("\n");
        if (this.amapData != null) {
            sbf.append(this.amapData).append("\n");
        } else {
            sbf.append("null").append("\n");
        }
        sbf.append("COMMAND:").append("\n");
        sbf.append("send_gps_timeout:").append(this.sendGpsTimeOutTime).append("\n");
        return sbf.toString();
    }
}
