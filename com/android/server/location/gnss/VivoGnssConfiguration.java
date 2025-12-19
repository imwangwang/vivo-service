package com.android.server.location.gnss;

import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.location.VivoIVgnssService;
import com.android.server.location.VivoLocConf;
import com.android.server.location.VivoLocationLogger;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.ContentValuesList;
import vivo.app.vgc.AbsVivoVgcManager;

/* loaded from: classes.dex */
public class VivoGnssConfiguration implements IVivoGnssConfiguration {
    private static final String KEY_LPP_PROFILE = "LPP_PROFILE";
    private static final String KEY_SUPL_HOST = "SUPL_HOST";
    private static final String KEY_SUPL_MODE = "SUPL_MODE";
    private static final String KEY_SUPL_PORT = "SUPL_PORT";
    private static final String KEY_SUPL_VER = "SUPL_VER";
    private static final String TAG = "VivoGnssConfiguration";
    private VivoIVgnssService mGnss;
    private AbsVivoVgcManager mVivoVgcManager;
    public static boolean DBG = false;
    private static VivoLocationLogger VLog = VivoLocationLogger.getInstance();
    private static final String sSolution = SystemProperties.get(ISystemPropKey.PRODUCT_SOLUTION, "unknow");
    private static final boolean isOversea = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private static volatile VivoGnssConfiguration sInstance = null;
    private String mSuplHost = "";
    private String mSuplPort = "";
    private String mSuplMode = "";
    private String mLppProfile = "";
    private String mSuplVer = "";
    private int mReloadTimes = 0;

    public static VivoGnssConfiguration getInstance() {
        if (sInstance == null) {
            synchronized (VivoGnssConfiguration.class) {
                if (sInstance == null) {
                    sInstance = new VivoGnssConfiguration();
                }
            }
        }
        return sInstance;
    }

    private VivoGnssConfiguration() {
        this.mVivoVgcManager = null;
        VivoLocConf.getInstance().registerListener(VivoLocConf.AGPS_CONFIG, new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.gnss.VivoGnssConfiguration$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.updateGnssConfig(contentValuesList);
            }
        });
        if (VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
            this.mVivoVgcManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoVgcManager();
        }
        this.mGnss = VivoIVgnssService.getInstance();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateGnssConfig(ContentValuesList list) {
        if ("QCOM".equals(sSolution)) {
            VLog.d(TAG, "update qcom gnss configuration: " + list);
            this.mSuplHost = list.getValue(KEY_SUPL_HOST);
            this.mSuplPort = list.getValue(KEY_SUPL_PORT);
            this.mSuplMode = list.getValue(KEY_SUPL_MODE);
            this.mLppProfile = list.getValue(KEY_LPP_PROFILE);
            this.mSuplVer = list.getValue(KEY_SUPL_VER);
            reloadGpsProperties();
            return;
        }
        if (!"MTK".equals(sSolution)) {
            if ("SAMSUNG".equals(sSolution)) {
                VLog.d(TAG, "update samsung gnss configuration: " + list);
                return;
            } else {
                VLog.d(TAG, "update unknow gnss configuration: " + list);
                return;
            }
        }
        VLog.d(TAG, "update mtk gnss configuration: " + list);
        String agpsSettings = list.getValue("agps_setting");
        if (agpsSettings != null && !agpsSettings.isEmpty()) {
            setAgpsSetting(agpsSettings);
        }
        String curSuplProfile = list.getValue("cur_supl_profile");
        if (curSuplProfile != null && !curSuplProfile.isEmpty()) {
            setCurrentAGPSProfile(curSuplProfile);
        }
        String suplProfile = list.getValue("supl_profile");
        if (suplProfile != null && !suplProfile.isEmpty()) {
            setAGPSProfile(suplProfile);
        }
        restartAgps();
    }

    /* JADX WARN: Removed duplicated region for block: B:19:0x00bc  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void loadGnssPropertiesFromAbe(java.util.Properties r11) {
        /*
            Method dump skipped, instructions count: 388
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.location.gnss.VivoGnssConfiguration.loadGnssPropertiesFromAbe(java.util.Properties):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reloadGpsProperties() {
        VivoGnssLocationProviderImpl.getInstance().reloadGpsProperties();
    }

    public void setAgpsSetting(String str) {
        String str2 = "";
        String[] strArrSplit = str.split(";");
        for (int i = 0; i < strArrSplit.length; i++) {
            String strSubstring = strArrSplit[i].substring(strArrSplit[i].indexOf("=") + 1, strArrSplit[i].length());
            if (strArrSplit[i].contains("agps_enable")) {
                str2 = strSubstring;
            }
        }
        VLog.d(TAG, "setAgpsEnable: " + str2);
        if (this.mGnss.isEnable()) {
            this.mGnss.setAgpsEnable(str2.equals("true") ? 1 : 0);
        }
    }

    public void setCurrentAGPSProfile(String curSuplProfile) {
        String name = "";
        String host = "";
        String port = "";
        String tls = "";
        String[] contentList = curSuplProfile.split(";");
        for (int i = 0; i < contentList.length; i++) {
            String value = contentList[i].substring(contentList[i].indexOf("=") + 1, contentList[i].length());
            if (contentList[i].contains("name")) {
                name = value;
            } else if (contentList[i].contains("addr")) {
                host = value;
            } else if (contentList[i].contains("port")) {
                port = value;
            } else if (contentList[i].contains("tls")) {
                tls = value;
            }
        }
        VLog.d(TAG, "setCurrentAGPSProfile: name-" + name + " host-" + host + " port-" + port + " tls-" + tls);
        if (this.mGnss.isEnable()) {
            this.mGnss.setCurrentSuplProfile(name, host, port, tls);
        }
    }

    public void setAGPSProfile(String suplProfile) {
        String name = "";
        String host = "";
        String port = "";
        String tls = "";
        String[] contentList = suplProfile.split(";");
        for (int i = 0; i < contentList.length; i++) {
            String value = contentList[i].substring(contentList[i].indexOf("=") + 1, contentList[i].length());
            if (contentList[i].contains("name")) {
                name = value;
            } else if (contentList[i].contains("addr")) {
                host = value;
            } else if (contentList[i].contains("port")) {
                port = value;
            } else if (contentList[i].contains("tls")) {
                tls = value;
            }
        }
        VLog.d(TAG, "setAGPSProfile: name-" + name + " host-" + host + " port-" + port + " tls-" + tls);
        if (this.mGnss.isEnable()) {
            this.mGnss.setSuplProfile(name, host, port, tls);
        }
    }

    public void restartAgps() {
        if (this.mGnss.isEnable()) {
            this.mGnss.reinitAgps();
        }
    }
}
