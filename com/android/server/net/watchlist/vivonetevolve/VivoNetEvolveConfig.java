package com.android.server.net.watchlist.vivonetevolve;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.FtBuild;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Xml;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeConfig;
import com.android.server.net.watchlist.vivonetevolve.netaccelerator.NetAcceleratorConfig;
import com.android.server.net.watchlist.vivonetevolve.netdiag.NetDiagConfig;
import com.android.server.net.watchlist.vivonetevolve.netproc.NetProcConfig;
import com.android.server.net.watchlist.vivonetevolve.netqoe.NetQoeConfig;
import com.android.server.net.watchlist.vivonetevolve.netqos.NetQosConfig;
import com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedConfig;
import com.android.server.net.watchlist.vivonetevolve.netsyn.NetSynConfig;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetEvolveConfig extends Handler implements VivoNetEvolveConstants {
    private static final int EVENT_LOAD_ALL_ANALYSER_CONFIG = 0;
    private static final int EVENT_PARSE_ALL_ANALYSER_CONFIG = 1;
    private static final int EVENT_UPDATE_LOCAL_ANALYSER_CONFIG = 3;
    private static final int EVENT_UPDATE_ONLINE_ANALYSER_CONFIG = 2;
    private static final String LOCAL_CONFIG_FILEPATH = "/system/etc/NetEvolveConfig.xml";
    private static final String ONLINE_CONFIG_DATABASE = "content://com.vivo.abe.unifiedconfig.provider/configs";
    private static final String ONLINE_CONFIG_UPDATE_INTENT = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_NetworkAnalyser";
    private static final String TAG = "VNE-Config";
    private Map<String, AnalyserConfig> mAllConfigs;
    private ArrayList<VivoNetEvolveConstants.AnalyserConfigListener> mConfigListeners;
    private BroadcastReceiver mConfigUpdateReceiver;
    private Context mContext;
    private List<ApplicationInfo> mInstalledAPPS;
    private BroadcastReceiver mPackageChangeReceiver;
    private PackageManager mPackageManager;
    private int mReadLocalConfigTime;
    private int mReadOnlineConfigTime;
    private VivoNetEvolve mVivoNetEvolve;

    public static class AnalyserConfig {
        public static final String CONFIG_FILE_LABEL = "network_analyser_configs";
        public static final String CONFIG_KEY_ANALYSER = "analyser_feature";
        public static final String CONFIG_KEY_ANALYSER_FEATURE_ENABLE = "feature_enable";
        public static final String CONFIG_KEY_ANALYSER_FEATURE_NAME = "feature_name";
        public static final String CONFIG_KEY_ANALYSER_FEATURE_VERSION = "feature_version";
        public static final String CONFIG_KEY_FEATURE_WORKING_MODE = "mode";
        public static final String CONFIG_KEY_PACKAGE = "package";
        public static final String CONFIG_KEY_TOAST = "toast";
        public static final String UNLIMITED_ID = "UNLIMITED_ID";
        public static final int WORK_MODE_BLACK_LIST = 1;
        public static final int WORK_MODE_WHITE_LIST = 0;
        public boolean mFeatureEnabled = false;
        public int mConfigVersion = 0;

        public void writeToLocalFile() {
        }

        public void readFromLocalFile() {
        }

        public void readFromConfigFile(XmlPullParser parser) {
        }

        public void parsePackageUids(List<ApplicationInfo> installedAPPS) {
        }

        protected static Set<String> readItemList(XmlPullParser parser, String itemKey) throws XmlPullParserException, IOException {
            if (parser == null || itemKey == null || itemKey.isEmpty()) {
                return null;
            }
            try {
                Set<String> itemList = new HashSet<>();
                int type = parser.getEventType();
                while (type != 1) {
                    if ((2 == type || 3 == type) && !itemKey.equals(parser.getName())) {
                        return itemList;
                    }
                    switch (type) {
                        case 2:
                            String itemContent = parser.nextText();
                            itemList.add(itemContent);
                            break;
                    }
                    type = parser.next();
                }
            } catch (Exception ex) {
                VivoNetEvolveConfig.log("readItemList = " + ex.toString());
            }
            return null;
        }
    }

    public static class VpnAnalyserConfig extends AnalyserConfig {
        public static final int CONFIG_DEFINED_VERSION = 1;
        public static final String CONFIG_KEY_FEATURE_ENABLE_MODE = "enable_mode";
        public static final String CONFIG_KEY_FEATURE_NOTIFY_MODE = "notify_mode";
        public static final String FEATURE_NAME = "VPN_ANALYSER";
        public int mFeatureEnableMode;
        public Set<Integer> mNotiUidsList;
        public int mNotifyMode;
        public Set<String> mVpnPacksList = new HashSet();
        public Set<String> mNotiPacksList = new HashSet();

        public VpnAnalyserConfig() {
            this.mConfigVersion = 4;
            this.mFeatureEnabled = true;
            this.mFeatureEnableMode = 1;
            this.mVpnPacksList.clear();
            this.mNotifyMode = 1;
            this.mNotiPacksList.clear();
            this.mNotiPacksList.add("com.bbk.launcher2");
            this.mNotiPacksList.add("com.android.settings");
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void writeToLocalFile() throws IOException {
            FileOutputStream fos = null;
            BufferedOutputStream bos = null;
            DataOutputStream dos = null;
            try {
                try {
                    try {
                        File directory = new File(VivoNetEvolveConstants.NETWORK_ANALYSER_BASE_DIR + File.separator + AnalyserConfig.CONFIG_FILE_LABEL + File.separator + AnalyserConfig.CONFIG_KEY_ANALYSER);
                        if (!directory.exists()) {
                            directory.mkdirs();
                        }
                        File configFile = new File(directory, FEATURE_NAME);
                        if (configFile.exists()) {
                            configFile.delete();
                        }
                        configFile.createNewFile();
                        fos = new FileOutputStream(configFile);
                        bos = new BufferedOutputStream(fos);
                        dos = new DataOutputStream(bos);
                        dos.writeInt(1);
                        dos.writeBoolean(this.mFeatureEnabled);
                        dos.writeInt(this.mConfigVersion);
                        dos.writeInt(this.mFeatureEnableMode);
                        dos.writeInt(this.mVpnPacksList.size());
                        for (String packName : this.mVpnPacksList) {
                            VivoNetEvolve.writeOptionalString(dos, packName);
                        }
                        dos.writeInt(this.mNotifyMode);
                        dos.writeInt(this.mNotiPacksList.size());
                        for (String packName2 : this.mNotiPacksList) {
                            VivoNetEvolve.writeOptionalString(dos, packName2);
                        }
                        VivoNetEvolveConfig.log("VPN_ANALYSER writeToLocalFile = " + toString());
                        try {
                            dos.close();
                        } catch (IOException e) {
                        }
                        try {
                            bos.close();
                        } catch (IOException e2) {
                        }
                        fos.close();
                    } finally {
                    }
                } catch (Exception e3) {
                    VivoNetEvolveConfig.log("VPN_ANALYSER writeToLocalFile = " + e3.toString());
                    if (dos != null) {
                        try {
                            dos.close();
                        } catch (IOException e4) {
                        }
                    }
                    if (bos != null) {
                        try {
                            bos.close();
                        } catch (IOException e5) {
                        }
                    }
                    if (fos != null) {
                        fos.close();
                    }
                }
            } catch (IOException e6) {
            }
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void readFromLocalFile() throws IOException {
            FileInputStream fis = null;
            BufferedInputStream bis = null;
            DataInputStream dis = null;
            try {
                try {
                    try {
                        File configFile = new File(VivoNetEvolveConstants.NETWORK_ANALYSER_BASE_DIR + File.separator + AnalyserConfig.CONFIG_FILE_LABEL + File.separator + AnalyserConfig.CONFIG_KEY_ANALYSER, FEATURE_NAME);
                        if (!configFile.exists()) {
                            VivoNetEvolveConfig.log("VPN_ANALYSER local file not exists");
                            if (0 != 0) {
                                try {
                                    dis.close();
                                } catch (IOException e) {
                                }
                            }
                            if (0 != 0) {
                                try {
                                    bis.close();
                                } catch (IOException e2) {
                                }
                            }
                            if (0 != 0) {
                                try {
                                    fis.close();
                                    return;
                                } catch (IOException e3) {
                                    return;
                                }
                            }
                            return;
                        }
                        FileInputStream fis2 = new FileInputStream(configFile);
                        BufferedInputStream bis2 = new BufferedInputStream(fis2);
                        DataInputStream dis2 = new DataInputStream(bis2);
                        dis2.readInt();
                        boolean localFileFeatureEnabled = dis2.readBoolean();
                        int localFileConfigVersion = dis2.readInt();
                        VivoNetEvolveConfig.log("VPN_ANALYSER read localfile version = " + localFileConfigVersion + " current version " + this.mConfigVersion);
                        if (this.mConfigVersion <= localFileConfigVersion) {
                            this.mFeatureEnabled = localFileFeatureEnabled;
                            this.mConfigVersion = localFileConfigVersion;
                            this.mFeatureEnableMode = dis2.readInt();
                            int vpnPacksListSize = dis2.readInt();
                            this.mVpnPacksList.clear();
                            for (int i = 1; i <= vpnPacksListSize; i++) {
                                this.mVpnPacksList.add(VivoNetEvolve.readOptionalString(dis2));
                            }
                            int i2 = dis2.readInt();
                            this.mNotifyMode = i2;
                            int notiPacksListSize = dis2.readInt();
                            this.mNotiPacksList.clear();
                            for (int i3 = 1; i3 <= notiPacksListSize; i3++) {
                                this.mNotiPacksList.add(VivoNetEvolve.readOptionalString(dis2));
                            }
                            VivoNetEvolveConfig.log("VPN_ANALYSER readFromLocalFile = " + toString());
                        } else {
                            writeToLocalFile();
                        }
                        try {
                            dis2.close();
                        } catch (IOException e4) {
                        }
                        try {
                            bis2.close();
                        } catch (IOException e5) {
                        }
                        fis2.close();
                    } catch (Exception e6) {
                        VivoNetEvolveConfig.log("VPN_ANALYSER readFromLocalFile = " + e6.toString());
                        if (0 != 0) {
                            try {
                                dis.close();
                            } catch (IOException e7) {
                            }
                        }
                        if (0 != 0) {
                            try {
                                bis.close();
                            } catch (IOException e8) {
                            }
                        }
                        if (0 != 0) {
                            fis.close();
                        }
                    }
                } catch (IOException e9) {
                }
            } catch (Throwable th) {
                if (0 != 0) {
                    try {
                        dis.close();
                    } catch (IOException e10) {
                    }
                }
                if (0 != 0) {
                    try {
                        bis.close();
                    } catch (IOException e11) {
                    }
                }
                if (0 == 0) {
                    throw th;
                }
                try {
                    fis.close();
                    throw th;
                } catch (IOException e12) {
                    throw th;
                }
            }
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void readFromConfigFile(XmlPullParser parser) throws XmlPullParserException, IOException {
            try {
                try {
                    int configVersion = Integer.parseInt(parser.getAttributeValue(null, AnalyserConfig.CONFIG_KEY_ANALYSER_FEATURE_VERSION));
                    if (configVersion > this.mConfigVersion) {
                        Boolean featureEnabled = Boolean.valueOf(Boolean.parseBoolean(parser.getAttributeValue(null, AnalyserConfig.CONFIG_KEY_ANALYSER_FEATURE_ENABLE)));
                        parser.next();
                        int type = parser.getEventType();
                        while (type != 1) {
                            if (type == 2) {
                                if (CONFIG_KEY_FEATURE_ENABLE_MODE.equals(parser.getName())) {
                                    this.mFeatureEnableMode = Integer.parseInt(parser.getAttributeValue(null, "mode"));
                                    parser.next();
                                    this.mVpnPacksList.clear();
                                    this.mVpnPacksList.addAll(readItemList(parser, "package"));
                                } else if (CONFIG_KEY_FEATURE_NOTIFY_MODE.equals(parser.getName())) {
                                    this.mNotifyMode = Integer.parseInt(parser.getAttributeValue(null, "mode"));
                                    parser.next();
                                    this.mNotiUidsList = null;
                                    this.mNotiPacksList.clear();
                                    this.mNotiPacksList.addAll(readItemList(parser, "package"));
                                }
                            } else if (type == 3 && AnalyserConfig.CONFIG_KEY_ANALYSER.equals(parser.getName())) {
                                break;
                            }
                            type = parser.next();
                        }
                        this.mConfigVersion = configVersion;
                        this.mFeatureEnabled = featureEnabled.booleanValue();
                        writeToLocalFile();
                        VivoNetEvolveConfig.log("VPN_ANALYSER readFromUpdateFile = " + toString());
                    } else {
                        VivoNetEvolveConfig.log("VPN_ANALYSER no need update, config version = " + configVersion + " current version " + this.mConfigVersion);
                    }
                } catch (Exception ex) {
                    VivoNetEvolveConfig.log("readFromConfigFile = " + ex.toString());
                }
            } finally {
                VivoNetEvolveConfig.jumpToNextEndofTag(parser, AnalyserConfig.CONFIG_KEY_ANALYSER);
            }
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void parsePackageUids(List<ApplicationInfo> installedAPPS) {
            if (installedAPPS == null || installedAPPS.isEmpty()) {
                return;
            }
            this.mNotiUidsList = VivoNetEvolveConfig.parsePackagesUid(this.mNotiPacksList, installedAPPS);
        }

        public String toString() {
            StringBuilder sb = new StringBuilder().append(FEATURE_NAME).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append("[FeatureEnabled = ").append(this.mFeatureEnabled).append(", ConfigVersion = ").append(this.mConfigVersion).append(", FeatureEnableMode = ").append(this.mFeatureEnableMode).append(", VpnPacksList = ").append(this.mVpnPacksList).append(", NotifyMode = ").append(this.mNotifyMode).append(", NotiPacksList = ").append(this.mNotiPacksList).append(", NotiUidsList = ").append(this.mNotiUidsList).append("]");
            return sb.toString();
        }
    }

    public static class VpnProtectorConfig extends AnalyserConfig {
        public static final int CONFIG_DEFINED_VERSION = 1;
        public static final String CONFIG_KEY_PROTECT_ITEM = "protect_item";
        public static final String CONFIG_KEY_PROTECT_VPN_NAME = "vpn_pack";
        public static final String FEATURE_NAME = "VPN_PROTECTOR";
        public static final String PROTECT_FROM_ALL_VPN = "PROTECT_FROM_ALL_VPN";
        public Map<String, Set<String>> mProtectPacksList = new HashMap();
        public Map<String, Set<Integer>> mProtectUidsList = new HashMap();

        public VpnProtectorConfig() {
            this.mConfigVersion = 0;
            this.mFeatureEnabled = true;
            this.mProtectPacksList.clear();
            this.mProtectPacksList.put("com.kuaishou.nebula", (Set) Stream.of("com.android.packageinstaller").collect(Collectors.toSet()));
            this.mProtectPacksList.put(PivotConstant.PKG_QQ_LIVE, (Set) Stream.of("com.android.packageinstaller").collect(Collectors.toSet()));
        }

        /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
            jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:28:0x00e1
            	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
            	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
            	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
            	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
            */
        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void writeToLocalFile() {
            /*
                Method dump skipped, instructions count: 297
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.VpnProtectorConfig.writeToLocalFile():void");
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void readFromLocalFile() throws IOException {
            FileInputStream fis = null;
            BufferedInputStream bis = null;
            DataInputStream dis = null;
            try {
                try {
                    try {
                        File configFile = new File(VivoNetEvolveConstants.NETWORK_ANALYSER_BASE_DIR + File.separator + AnalyserConfig.CONFIG_FILE_LABEL + File.separator + AnalyserConfig.CONFIG_KEY_ANALYSER, FEATURE_NAME);
                        if (!configFile.exists()) {
                            VivoNetEvolveConfig.log("VPN_PROTECTOR local file not exists");
                            if (0 != 0) {
                                try {
                                    dis.close();
                                } catch (IOException e) {
                                }
                            }
                            if (0 != 0) {
                                try {
                                    bis.close();
                                } catch (IOException e2) {
                                }
                            }
                            if (0 != 0) {
                                try {
                                    fis.close();
                                    return;
                                } catch (IOException e3) {
                                    return;
                                }
                            }
                            return;
                        }
                        FileInputStream fis2 = new FileInputStream(configFile);
                        BufferedInputStream bis2 = new BufferedInputStream(fis2);
                        DataInputStream dis2 = new DataInputStream(bis2);
                        dis2.readInt();
                        boolean localFileFeatureEnabled = dis2.readBoolean();
                        int localFileConfigVersion = dis2.readInt();
                        VivoNetEvolveConfig.log("VPN_PROTECTOR read localfile version = " + localFileConfigVersion + " current version " + this.mConfigVersion);
                        if (this.mConfigVersion <= localFileConfigVersion) {
                            this.mFeatureEnabled = localFileFeatureEnabled;
                            this.mConfigVersion = localFileConfigVersion;
                            int vpnPacksListSize = dis2.readInt();
                            this.mProtectPacksList.clear();
                            for (int i = 1; i <= vpnPacksListSize; i++) {
                                String vpnPackName = VivoNetEvolve.readOptionalString(dis2);
                                int proctectPacksSize = dis2.readInt();
                                Set<String> protectPacksName = new HashSet<>();
                                for (int j = 1; j <= proctectPacksSize; j++) {
                                    protectPacksName.add(VivoNetEvolve.readOptionalString(dis2));
                                }
                                this.mProtectPacksList.put(vpnPackName, protectPacksName);
                            }
                            VivoNetEvolveConfig.log("VPN_PROTECTOR readFromLocalFile = " + toString());
                        } else {
                            writeToLocalFile();
                        }
                        try {
                            dis2.close();
                        } catch (IOException e4) {
                        }
                        try {
                            bis2.close();
                        } catch (IOException e5) {
                        }
                        fis2.close();
                    } catch (Exception e6) {
                        VivoNetEvolveConfig.log("VPN_PROTECTOR readFromLocalFile = " + e6.toString());
                        if (0 != 0) {
                            try {
                                dis.close();
                            } catch (IOException e7) {
                            }
                        }
                        if (0 != 0) {
                            try {
                                bis.close();
                            } catch (IOException e8) {
                            }
                        }
                        if (0 != 0) {
                            fis.close();
                        }
                    }
                } catch (IOException e9) {
                }
            } catch (Throwable th) {
                if (0 != 0) {
                    try {
                        dis.close();
                    } catch (IOException e10) {
                    }
                }
                if (0 != 0) {
                    try {
                        bis.close();
                    } catch (IOException e11) {
                    }
                }
                if (0 == 0) {
                    throw th;
                }
                try {
                    fis.close();
                    throw th;
                } catch (IOException e12) {
                    throw th;
                }
            }
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void readFromConfigFile(XmlPullParser parser) throws XmlPullParserException, IOException {
            try {
                try {
                    int configVersion = Integer.parseInt(parser.getAttributeValue(null, AnalyserConfig.CONFIG_KEY_ANALYSER_FEATURE_VERSION));
                    if (configVersion > this.mConfigVersion) {
                        Boolean featureEnabled = Boolean.valueOf(Boolean.parseBoolean(parser.getAttributeValue(null, AnalyserConfig.CONFIG_KEY_ANALYSER_FEATURE_ENABLE)));
                        this.mProtectPacksList.clear();
                        parser.next();
                        readProtectItems(parser);
                        this.mConfigVersion = configVersion;
                        this.mFeatureEnabled = featureEnabled.booleanValue();
                        writeToLocalFile();
                        VivoNetEvolveConfig.log("VPN_PROTECTOR readFromUpdateFile = " + toString());
                    } else {
                        VivoNetEvolveConfig.log("VPN_PROTECTOR no need update, config version = " + configVersion + " current version " + this.mConfigVersion);
                    }
                } catch (Exception ex) {
                    VivoNetEvolveConfig.log("VPN_PROTECTOR readFromConfigFile = " + ex.toString());
                }
            } finally {
                VivoNetEvolveConfig.jumpToNextEndofTag(parser, AnalyserConfig.CONFIG_KEY_ANALYSER);
            }
        }

        private void readProtectItems(XmlPullParser parser) throws XmlPullParserException, IOException {
            try {
                int type = parser.getEventType();
                while (type != 1) {
                    if (type == 2) {
                        if (CONFIG_KEY_PROTECT_ITEM.equals(parser.getName())) {
                            String vpnPack = parser.getAttributeValue(null, CONFIG_KEY_PROTECT_VPN_NAME);
                            parser.next();
                            Set<String> protectPacks = readItemList(parser, "package");
                            this.mProtectPacksList.put(vpnPack, protectPacks);
                        }
                    } else if (type == 3 && AnalyserConfig.CONFIG_KEY_ANALYSER.equals(parser.getName())) {
                        return;
                    }
                    type = parser.next();
                }
            } catch (Exception ex) {
                VivoNetEvolveConfig.log("VPN_PROTECTOR readPackageList = " + ex.toString());
            }
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void parsePackageUids(List<ApplicationInfo> installedAPPS) {
            if (installedAPPS == null || installedAPPS.isEmpty()) {
                return;
            }
            for (String vpnPackName : this.mProtectPacksList.keySet()) {
                Set<String> protectPacks = this.mProtectPacksList.get(vpnPackName);
                this.mProtectUidsList.put(vpnPackName, VivoNetEvolveConfig.parsePackagesUid(protectPacks, installedAPPS));
            }
        }

        public String toString() {
            StringBuilder sb = new StringBuilder().append(FEATURE_NAME).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append("[FeatureEnabled = ").append(this.mFeatureEnabled).append(", ConfigVersion = ").append(this.mConfigVersion);
            for (String vpnPackName : this.mProtectPacksList.keySet()) {
                sb.append(", {VpnPack = ").append(vpnPackName);
                sb.append(", protectPack = (");
                Set<String> protectPacks = this.mProtectPacksList.get(vpnPackName);
                if (protectPacks != null) {
                    for (String protectPack : protectPacks) {
                        sb.append(protectPack).append("|");
                    }
                }
                sb.append(")");
                sb.append(", protectuid = (");
                Set<Integer> protectUids = this.mProtectUidsList.get(vpnPackName);
                if (protectUids != null) {
                    for (Integer protectUid : protectUids) {
                        sb.append(protectUid).append("|");
                    }
                }
                sb.append(")}");
            }
            sb.append("]");
            return sb.toString();
        }
    }

    public static class NetLimitConfig extends AnalyserConfig {
        public static final int CONFIG_DEFINED_VERSION = 1;
        public static final String FEATURE_NAME = "NET_LIMIT";

        public NetLimitConfig() {
            this.mConfigVersion = 0;
            this.mFeatureEnabled = false;
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void writeToLocalFile() throws IOException {
            FileOutputStream fos = null;
            BufferedOutputStream bos = null;
            DataOutputStream dos = null;
            try {
                try {
                    try {
                        File directory = new File(VivoNetEvolveConstants.NETWORK_ANALYSER_BASE_DIR + File.separator + AnalyserConfig.CONFIG_FILE_LABEL + File.separator + AnalyserConfig.CONFIG_KEY_ANALYSER);
                        if (!directory.exists()) {
                            directory.mkdirs();
                        }
                        File configFile = new File(directory, FEATURE_NAME);
                        if (configFile.exists()) {
                            configFile.delete();
                        }
                        configFile.createNewFile();
                        fos = new FileOutputStream(configFile);
                        bos = new BufferedOutputStream(fos);
                        dos = new DataOutputStream(bos);
                        dos.writeInt(1);
                        dos.writeBoolean(this.mFeatureEnabled);
                        dos.writeInt(this.mConfigVersion);
                        VivoNetEvolveConfig.log("writeToLocalFile = " + toString());
                        try {
                            dos.close();
                        } catch (IOException e) {
                        }
                        try {
                            bos.close();
                        } catch (IOException e2) {
                        }
                        fos.close();
                    } catch (Throwable th) {
                        if (dos != null) {
                            try {
                                dos.close();
                            } catch (IOException e3) {
                            }
                        }
                        if (bos != null) {
                            try {
                                bos.close();
                            } catch (IOException e4) {
                            }
                        }
                        if (fos == null) {
                            throw th;
                        }
                        try {
                            fos.close();
                            throw th;
                        } catch (IOException e5) {
                            throw th;
                        }
                    }
                } catch (Exception e6) {
                    VivoNetEvolveConfig.log("writeToLocalFile = " + e6.toString());
                    if (dos != null) {
                        try {
                            dos.close();
                        } catch (IOException e7) {
                        }
                    }
                    if (bos != null) {
                        try {
                            bos.close();
                        } catch (IOException e8) {
                        }
                    }
                    if (fos != null) {
                        fos.close();
                    }
                }
            } catch (IOException e9) {
            }
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void readFromLocalFile() throws IOException {
            FileInputStream fis = null;
            BufferedInputStream bis = null;
            DataInputStream dis = null;
            try {
                try {
                    try {
                        File configFile = new File(VivoNetEvolveConstants.NETWORK_ANALYSER_BASE_DIR + File.separator + AnalyserConfig.CONFIG_FILE_LABEL + File.separator + AnalyserConfig.CONFIG_KEY_ANALYSER, FEATURE_NAME);
                        if (!configFile.exists()) {
                            VivoNetEvolveConfig.log("NET_LIMIT local file not exists");
                            if (0 != 0) {
                                try {
                                    dis.close();
                                } catch (IOException e) {
                                }
                            }
                            if (0 != 0) {
                                try {
                                    bis.close();
                                } catch (IOException e2) {
                                }
                            }
                            if (0 != 0) {
                                try {
                                    fis.close();
                                    return;
                                } catch (IOException e3) {
                                    return;
                                }
                            }
                            return;
                        }
                        FileInputStream fis2 = new FileInputStream(configFile);
                        BufferedInputStream bis2 = new BufferedInputStream(fis2);
                        DataInputStream dis2 = new DataInputStream(bis2);
                        dis2.readInt();
                        boolean localFileFeatureEnabled = dis2.readBoolean();
                        int localFileConfigVersion = dis2.readInt();
                        VivoNetEvolveConfig.log("NET_LIMIT read localfile version = " + localFileConfigVersion + " current version " + this.mConfigVersion);
                        if (this.mConfigVersion <= localFileConfigVersion) {
                            this.mFeatureEnabled = localFileFeatureEnabled;
                            this.mConfigVersion = localFileConfigVersion;
                            VivoNetEvolveConfig.log("NET_LIMIT readFromLocalFile = " + toString());
                        } else {
                            writeToLocalFile();
                        }
                        try {
                            dis2.close();
                        } catch (IOException e4) {
                        }
                        try {
                            bis2.close();
                        } catch (IOException e5) {
                        }
                        fis2.close();
                    } catch (Exception e6) {
                        VivoNetEvolveConfig.log("NET_LIMIT readFromLocalFile = " + e6.toString());
                        if (0 != 0) {
                            try {
                                dis.close();
                            } catch (IOException e7) {
                            }
                        }
                        if (0 != 0) {
                            try {
                                bis.close();
                            } catch (IOException e8) {
                            }
                        }
                        if (0 != 0) {
                            fis.close();
                        }
                    }
                } catch (IOException e9) {
                }
            } catch (Throwable th) {
                if (0 != 0) {
                    try {
                        dis.close();
                    } catch (IOException e10) {
                    }
                }
                if (0 != 0) {
                    try {
                        bis.close();
                    } catch (IOException e11) {
                    }
                }
                if (0 == 0) {
                    throw th;
                }
                try {
                    fis.close();
                    throw th;
                } catch (IOException e12) {
                    throw th;
                }
            }
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void readFromConfigFile(XmlPullParser parser) throws XmlPullParserException, IOException {
            try {
                try {
                    int configVersion = Integer.parseInt(parser.getAttributeValue(null, AnalyserConfig.CONFIG_KEY_ANALYSER_FEATURE_VERSION));
                    if (configVersion > this.mConfigVersion) {
                        Boolean featureEnabled = Boolean.valueOf(Boolean.parseBoolean(parser.getAttributeValue(null, AnalyserConfig.CONFIG_KEY_ANALYSER_FEATURE_ENABLE)));
                        this.mConfigVersion = configVersion;
                        this.mFeatureEnabled = featureEnabled.booleanValue();
                        writeToLocalFile();
                        VivoNetEvolveConfig.log("NET_LIMIT readFromUpdateFile = " + toString());
                    } else {
                        VivoNetEvolveConfig.log("NET_LIMIT no need update, config version = " + configVersion + " current version " + this.mConfigVersion);
                    }
                } catch (Exception ex) {
                    VivoNetEvolveConfig.log("NET_LIMIT readFromConfigFile = " + ex.toString());
                }
            } finally {
                VivoNetEvolveConfig.jumpToNextEndofTag(parser, AnalyserConfig.CONFIG_KEY_ANALYSER);
            }
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void parsePackageUids(List<ApplicationInfo> installedAPPS) {
        }

        public String toString() {
            StringBuilder sb = new StringBuilder().append(FEATURE_NAME).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append("[FeatureEnabled = ").append(this.mFeatureEnabled).append(", ConfigVersion = ").append(this.mConfigVersion).append("]");
            return sb.toString();
        }
    }

    public static class NetToastConfig extends AnalyserConfig {
        public static final int CONFIG_DEFINED_VERSION = 1;
        public static final String CONFIG_KEY_CONCERN_ITEM = "concern_item";
        public static final String CONFIG_KEY_CONCERN_PACK = "concern_pack";
        public static final String FEATURE_NAME = "NET_TOAST";
        public Map<String, Set<String>> mConcernPacksList = new HashMap();
        public Map<Integer, Set<String>> mConcernUidsList = new HashMap();

        public NetToastConfig() {
            this.mConfigVersion = 0;
            this.mFeatureEnabled = false;
            this.mConcernPacksList.clear();
        }

        /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
            jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:30:0x00e3
            	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
            	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
            	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
            	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
            */
        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void writeToLocalFile() {
            /*
                Method dump skipped, instructions count: 304
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.NetToastConfig.writeToLocalFile():void");
        }

        /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
            jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:45:0x00fe
            	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
            	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
            	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
            	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
            */
        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void readFromLocalFile() {
            /*
                Method dump skipped, instructions count: 331
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.NetToastConfig.readFromLocalFile():void");
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void readFromConfigFile(XmlPullParser parser) throws XmlPullParserException, IOException {
            try {
                try {
                    int configVersion = Integer.parseInt(parser.getAttributeValue(null, AnalyserConfig.CONFIG_KEY_ANALYSER_FEATURE_VERSION));
                    if (configVersion > this.mConfigVersion) {
                        Boolean featureEnabled = Boolean.valueOf(Boolean.parseBoolean(parser.getAttributeValue(null, AnalyserConfig.CONFIG_KEY_ANALYSER_FEATURE_ENABLE)));
                        this.mConcernPacksList.clear();
                        parser.next();
                        readConcernItems(parser);
                        this.mConfigVersion = configVersion;
                        this.mFeatureEnabled = featureEnabled.booleanValue();
                        writeToLocalFile();
                        VivoNetEvolveConfig.log("NET_TOAST readFromUpdateFile = " + toString());
                    } else {
                        VivoNetEvolveConfig.log("NET_TOAST no need update, config version = " + configVersion + " current version " + this.mConfigVersion);
                    }
                } catch (Exception ex) {
                    VivoNetEvolveConfig.log("NET_TOAST readFromConfigFile = " + ex.toString());
                }
            } finally {
                VivoNetEvolveConfig.jumpToNextEndofTag(parser, AnalyserConfig.CONFIG_KEY_ANALYSER);
            }
        }

        private void readConcernItems(XmlPullParser parser) throws XmlPullParserException, IOException {
            try {
                int type = parser.getEventType();
                while (type != 1) {
                    if (type == 2) {
                        if (CONFIG_KEY_CONCERN_ITEM.equals(parser.getName())) {
                            String concernPack = parser.getAttributeValue(null, CONFIG_KEY_CONCERN_PACK);
                            parser.next();
                            Set<String> concernWords = readItemList(parser, AnalyserConfig.CONFIG_KEY_TOAST);
                            this.mConcernPacksList.put(concernPack, concernWords);
                        }
                    } else if (type == 3 && AnalyserConfig.CONFIG_KEY_ANALYSER.equals(parser.getName())) {
                        return;
                    }
                    type = parser.next();
                }
            } catch (Exception ex) {
                VivoNetEvolveConfig.log("NET_TOAST readConcernItems = " + ex.toString());
            }
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
        public void parsePackageUids(List<ApplicationInfo> installedAPPS) {
            if (installedAPPS == null || installedAPPS.isEmpty()) {
                return;
            }
            for (String concernPackName : this.mConcernPacksList.keySet()) {
                int concernPackUid = VivoNetEvolveConfig.parsePackageUid(concernPackName, installedAPPS);
                if (-1 != concernPackUid) {
                    Set<String> concernWords = this.mConcernPacksList.get(concernPackName);
                    this.mConcernUidsList.put(Integer.valueOf(concernPackUid), concernWords);
                }
            }
        }

        public String toString() {
            StringBuilder sb = new StringBuilder().append(FEATURE_NAME).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append("[FeatureEnabled = ").append(this.mFeatureEnabled).append(", ConfigVersion = ").append(this.mConfigVersion);
            if (this.mConcernUidsList == null || this.mConcernUidsList.isEmpty()) {
                sb.append(", {null}");
            } else {
                try {
                    int concernUid = this.mConcernUidsList.keySet().stream().findFirst().get().intValue();
                    sb.append(", {concernUid = ").append(concernUid);
                    sb.append(", concernWords = (");
                    Set<String> concernWords = this.mConcernUidsList.get(Integer.valueOf(concernUid));
                    if (concernWords != null) {
                        for (String concernWord : concernWords) {
                            sb.append(concernWord).append("|");
                        }
                    }
                    sb.append(")}");
                } catch (Exception e) {
                    VivoNetEvolveConfig.log("toString = " + e.toString());
                }
            }
            sb.append("]");
            return sb.toString();
        }
    }

    public VivoNetEvolveConfig(Context context, Looper looper, VivoNetEvolve vivoNetEvolve) {
        super(looper);
        this.mReadOnlineConfigTime = 0;
        this.mReadLocalConfigTime = 0;
        this.mAllConfigs = new HashMap();
        this.mConfigListeners = new ArrayList<>();
        this.mPackageChangeReceiver = new BroadcastReceiver() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                VivoNetEvolveConfig.this.mInstalledAPPS = null;
                VivoNetEvolveConfig.this.sendUniqueMessage(VivoNetEvolveConfig.this.obtainMessage(1), 0L);
            }
        };
        this.mConfigUpdateReceiver = new BroadcastReceiver() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                VivoNetEvolveConfig.this.sendUniqueMessage(VivoNetEvolveConfig.this.obtainMessage(2), 0L);
            }
        };
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
        this.mPackageManager = this.mContext.getPackageManager();
        this.mInstalledAPPS = this.mPackageManager.getInstalledApplications(0);
        IntentFilter packageChangefilter = new IntentFilter();
        packageChangefilter.addAction("android.intent.action.PACKAGE_ADDED");
        packageChangefilter.addAction("android.intent.action.PACKAGE_REPLACED");
        packageChangefilter.addAction("android.intent.action.PACKAGE_REMOVED");
        packageChangefilter.addDataScheme("package");
        this.mContext.registerReceiver(this.mPackageChangeReceiver, packageChangefilter, 2);
        IntentFilter configUpdatefilter = new IntentFilter();
        configUpdatefilter.addAction(ONLINE_CONFIG_UPDATE_INTENT);
        this.mContext.registerReceiver(this.mConfigUpdateReceiver, configUpdatefilter, 2);
        if (!FtBuild.isOverSeas()) {
            this.mAllConfigs.put(VpnAnalyserConfig.FEATURE_NAME, new VpnAnalyserConfig());
            this.mAllConfigs.put(NetLimitConfig.FEATURE_NAME, new NetLimitConfig());
            this.mAllConfigs.put(NetQosConfig.FEATURE_NAME, new NetQosConfig());
            this.mAllConfigs.put(NetProcConfig.FEATURE_NAME, new NetProcConfig());
            this.mAllConfigs.put(NetDiagConfig.FEATURE_NAME, new NetDiagConfig());
            this.mAllConfigs.put(NetToastConfig.FEATURE_NAME, new NetToastConfig());
            this.mAllConfigs.put(NetAcceleratorConfig.FEATURE_NAME, new NetAcceleratorConfig());
            this.mAllConfigs.put(NetSchedConfig.FEATURE_NAME, new NetSchedConfig());
            this.mAllConfigs.put(NetQoeConfig.FEATURE_NAME, new NetQoeConfig());
            this.mAllConfigs.put(NetSynConfig.FEATURE_NAME, new NetSynConfig());
            this.mAllConfigs.put(CareerModeConfig.FEATURE_NAME, new CareerModeConfig());
            sendUniqueMessage(obtainMessage(2), 180000L);
        }
        this.mAllConfigs.put(VpnProtectorConfig.FEATURE_NAME, new VpnProtectorConfig());
        sendUniqueMessage(obtainMessage(0), 0L);
        sendUniqueMessage(obtainMessage(3), 120000L);
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) throws IOException {
        switch (msg.what) {
            case 0:
                loadAllAnalyserConfig();
                break;
            case 1:
                parseAllAnalyserconfig();
                break;
            case 2:
                updateOnlineConfigFile();
                break;
            case 3:
                updateLocalConfigFile();
                break;
        }
    }

    public List<ApplicationInfo> getAllInstalledApp() {
        if (!VivoNetEvolve.isCalledFromVNE("getAllInstalledApp")) {
            return null;
        }
        if (this.mPackageManager == null) {
            this.mPackageManager = this.mContext.getPackageManager();
        }
        if (this.mInstalledAPPS == null) {
            this.mInstalledAPPS = this.mPackageManager.getInstalledApplications(0);
        }
        return this.mInstalledAPPS;
    }

    public AnalyserConfig getAnalyserConfig(String featureName) {
        if (!VivoNetEvolve.isCalledFromVNE("getAnalyserConfig")) {
            return null;
        }
        return this.mAllConfigs.get(featureName);
    }

    public void registerAnalyserConfigListener(VivoNetEvolveConstants.AnalyserConfigListener listener) {
        if (!VivoNetEvolve.isCalledFromVNE("registerAnalyserConfigListener")) {
            return;
        }
        if (!this.mConfigListeners.contains(listener)) {
            this.mConfigListeners.add(listener);
        }
        notifyAllConfigsToListener(listener);
    }

    public void unregisterAnalyserConfigListener(VivoNetEvolveConstants.AnalyserConfigListener listener) {
        if (VivoNetEvolve.isCalledFromVNE("unregisterAnalyserConfigListener") && this.mConfigListeners.contains(listener)) {
            this.mConfigListeners.remove(listener);
        }
    }

    private void notifyConfigToAllListener(AnalyserConfig config) {
        if (config == null) {
            return;
        }
        if (config instanceof VpnAnalyserConfig) {
            Iterator<VivoNetEvolveConstants.AnalyserConfigListener> it = this.mConfigListeners.iterator();
            while (it.hasNext()) {
                VivoNetEvolveConstants.AnalyserConfigListener listener = it.next();
                listener.onVpnAnalyserConfigChanged((VpnAnalyserConfig) config);
            }
        } else if (config instanceof NetLimitConfig) {
            Iterator<VivoNetEvolveConstants.AnalyserConfigListener> it2 = this.mConfigListeners.iterator();
            while (it2.hasNext()) {
                VivoNetEvolveConstants.AnalyserConfigListener listener2 = it2.next();
                listener2.onNetLimitConfigChanged((NetLimitConfig) config);
            }
        } else if (config instanceof NetQosConfig) {
            Iterator<VivoNetEvolveConstants.AnalyserConfigListener> it3 = this.mConfigListeners.iterator();
            while (it3.hasNext()) {
                VivoNetEvolveConstants.AnalyserConfigListener listener3 = it3.next();
                listener3.onNetQosConfigChanged((NetQosConfig) config);
            }
        } else if (config instanceof NetProcConfig) {
            Iterator<VivoNetEvolveConstants.AnalyserConfigListener> it4 = this.mConfigListeners.iterator();
            while (it4.hasNext()) {
                VivoNetEvolveConstants.AnalyserConfigListener listener4 = it4.next();
                listener4.onNetProcConfigChanged((NetProcConfig) config);
            }
        } else if (config instanceof NetDiagConfig) {
            Iterator<VivoNetEvolveConstants.AnalyserConfigListener> it5 = this.mConfigListeners.iterator();
            while (it5.hasNext()) {
                VivoNetEvolveConstants.AnalyserConfigListener listener5 = it5.next();
                listener5.onNetDiagConfigChanged((NetDiagConfig) config);
            }
        } else if (config instanceof NetToastConfig) {
            Iterator<VivoNetEvolveConstants.AnalyserConfigListener> it6 = this.mConfigListeners.iterator();
            while (it6.hasNext()) {
                VivoNetEvolveConstants.AnalyserConfigListener listener6 = it6.next();
                listener6.onNetToastConfigChanged((NetToastConfig) config);
            }
        } else if (config instanceof NetAcceleratorConfig) {
            Iterator<VivoNetEvolveConstants.AnalyserConfigListener> it7 = this.mConfigListeners.iterator();
            while (it7.hasNext()) {
                VivoNetEvolveConstants.AnalyserConfigListener listener7 = it7.next();
                listener7.onNetAcceleratorConfigChanged((NetAcceleratorConfig) config);
            }
        } else if (config instanceof NetSchedConfig) {
            Iterator<VivoNetEvolveConstants.AnalyserConfigListener> it8 = this.mConfigListeners.iterator();
            while (it8.hasNext()) {
                VivoNetEvolveConstants.AnalyserConfigListener listener8 = it8.next();
                listener8.onNetSchedConfigChanged((NetSchedConfig) config);
            }
        } else if (config instanceof NetQoeConfig) {
            Iterator<VivoNetEvolveConstants.AnalyserConfigListener> it9 = this.mConfigListeners.iterator();
            while (it9.hasNext()) {
                VivoNetEvolveConstants.AnalyserConfigListener listener9 = it9.next();
                listener9.onNetQoeConfigChanged((NetQoeConfig) config);
            }
        } else if (config instanceof NetSynConfig) {
            Iterator<VivoNetEvolveConstants.AnalyserConfigListener> it10 = this.mConfigListeners.iterator();
            while (it10.hasNext()) {
                VivoNetEvolveConstants.AnalyserConfigListener listener10 = it10.next();
                listener10.onNetSynConfigChanged((NetSynConfig) config);
            }
        } else if (config instanceof CareerModeConfig) {
            Iterator<VivoNetEvolveConstants.AnalyserConfigListener> it11 = this.mConfigListeners.iterator();
            while (it11.hasNext()) {
                VivoNetEvolveConstants.AnalyserConfigListener listener11 = it11.next();
                listener11.onCareerModeConfigChanged((CareerModeConfig) config);
            }
        }
        if (config instanceof VpnProtectorConfig) {
            Iterator<VivoNetEvolveConstants.AnalyserConfigListener> it12 = this.mConfigListeners.iterator();
            while (it12.hasNext()) {
                VivoNetEvolveConstants.AnalyserConfigListener listener12 = it12.next();
                listener12.onVpnProtectorConfigChanged((VpnProtectorConfig) config);
            }
        }
    }

    private void notifyAllConfigsToListener(VivoNetEvolveConstants.AnalyserConfigListener listener) {
        if (listener == null) {
            return;
        }
        for (AnalyserConfig config : this.mAllConfigs.values()) {
            if (config instanceof VpnAnalyserConfig) {
                listener.onVpnAnalyserConfigChanged((VpnAnalyserConfig) config);
            } else if (config instanceof NetLimitConfig) {
                listener.onNetLimitConfigChanged((NetLimitConfig) config);
            } else if (config instanceof NetQosConfig) {
                listener.onNetQosConfigChanged((NetQosConfig) config);
            } else if (config instanceof NetProcConfig) {
                listener.onNetProcConfigChanged((NetProcConfig) config);
            } else if (config instanceof NetDiagConfig) {
                listener.onNetDiagConfigChanged((NetDiagConfig) config);
            } else if (config instanceof NetToastConfig) {
                listener.onNetToastConfigChanged((NetToastConfig) config);
            } else if (config instanceof NetAcceleratorConfig) {
                listener.onNetAcceleratorConfigChanged((NetAcceleratorConfig) config);
            } else if (config instanceof NetSchedConfig) {
                listener.onNetSchedConfigChanged((NetSchedConfig) config);
            } else if (config instanceof NetQoeConfig) {
                listener.onNetQoeConfigChanged((NetQoeConfig) config);
            } else if (config instanceof NetSynConfig) {
                listener.onNetSynConfigChanged((NetSynConfig) config);
            } else if (config instanceof CareerModeConfig) {
                listener.onCareerModeConfigChanged((CareerModeConfig) config);
            }
            if (config instanceof VpnProtectorConfig) {
                listener.onVpnProtectorConfigChanged((VpnProtectorConfig) config);
            }
        }
    }

    private void loadAllAnalyserConfig() {
        for (AnalyserConfig config : this.mAllConfigs.values()) {
            config.readFromLocalFile();
        }
        sendUniqueMessage(obtainMessage(1), 0L);
    }

    private void parseAllAnalyserconfig() {
        if (this.mPackageManager == null) {
            this.mPackageManager = this.mContext.getPackageManager();
        }
        if (this.mInstalledAPPS == null) {
            this.mInstalledAPPS = this.mPackageManager.getInstalledApplications(0);
        }
        for (AnalyserConfig config : this.mAllConfigs.values()) {
            config.parsePackageUids(this.mInstalledAPPS);
            log("parsed config = " + config.toString());
            notifyConfigToAllListener(config);
        }
    }

    private void updateLocalConfigFile() throws IOException {
        StringBuilder sb;
        log("updateLocalConfigFile");
        InputStream is = null;
        try {
            try {
                this.mReadLocalConfigTime++;
                File localConfigFile = new File(LOCAL_CONFIG_FILEPATH);
                if (!localConfigFile.exists()) {
                    log("get local config failed " + this.mReadLocalConfigTime);
                    if (this.mReadLocalConfigTime <= 5) {
                        sendUniqueMessage(obtainMessage(3), 10000L);
                    }
                    if (0 != 0) {
                        try {
                            is.close();
                            return;
                        } catch (IOException e) {
                            log("updateLocalConfigFile close is failed = " + e.toString());
                            return;
                        }
                    }
                    return;
                }
                byte[] localConfigContent = decryptLocalConfigFile(localConfigFile);
                if (localConfigContent != null && localConfigContent.length > 0) {
                    log("try update from local config");
                    InputStream is2 = new ByteArrayInputStream(localConfigContent);
                    updateFromConfigFile(is2, "utf-8");
                    sendUniqueMessage(obtainMessage(1), 0L);
                    try {
                        is2.close();
                        return;
                    } catch (IOException e2) {
                        e = e2;
                        sb = new StringBuilder();
                        log(sb.append("updateLocalConfigFile close is failed = ").append(e.toString()).toString());
                    }
                }
                log("decrypt Local Config File failed ");
                if (0 != 0) {
                    try {
                        is.close();
                    } catch (IOException e3) {
                        log("updateLocalConfigFile close is failed = " + e3.toString());
                    }
                }
            } catch (Exception ex) {
                log("updateLocalConfigFile = " + ex.toString());
                if (0 != 0) {
                    try {
                        is.close();
                    } catch (IOException e4) {
                        e = e4;
                        sb = new StringBuilder();
                        log(sb.append("updateLocalConfigFile close is failed = ").append(e.toString()).toString());
                    }
                }
            }
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    is.close();
                } catch (IOException e5) {
                    log("updateLocalConfigFile close is failed = " + e5.toString());
                }
            }
            throw th;
        }
    }

    private void updateOnlineConfigFile() throws IOException {
        StringBuilder sb;
        log("updateOnlineConfigFile");
        InputStream is = null;
        try {
            try {
                this.mReadOnlineConfigTime++;
                byte[] onlineConfigContent = getOnlineConfigContent("content://com.vivo.abe.unifiedconfig.provider/configs", "NetworkAnalyser", "1", "1", "NetworkAnalyser");
                if (onlineConfigContent != null && onlineConfigContent.length > 0) {
                    log("try update from online config");
                    InputStream is2 = new ByteArrayInputStream(onlineConfigContent);
                    updateFromConfigFile(is2, "utf-8");
                    sendUniqueMessage(obtainMessage(1), 0L);
                    try {
                        is2.close();
                        return;
                    } catch (IOException e) {
                        e = e;
                        sb = new StringBuilder();
                        log(sb.append("updateOnlineConfigFile close is failed = ").append(e.toString()).toString());
                    }
                }
                log("get online config failed " + this.mReadOnlineConfigTime);
                if (this.mReadOnlineConfigTime <= 5) {
                    sendUniqueMessage(obtainMessage(2), 60000L);
                }
                if (0 != 0) {
                    try {
                        is.close();
                    } catch (IOException e2) {
                        log("updateOnlineConfigFile close is failed = " + e2.toString());
                    }
                }
            } catch (Exception ex) {
                log("updateOnlineConfigFile = " + ex.toString());
                if (0 != 0) {
                    try {
                        is.close();
                    } catch (IOException e3) {
                        e = e3;
                        sb = new StringBuilder();
                        log(sb.append("updateOnlineConfigFile close is failed = ").append(e.toString()).toString());
                    }
                }
            }
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    is.close();
                } catch (IOException e4) {
                    log("updateOnlineConfigFile close is failed = " + e4.toString());
                }
            }
            throw th;
        }
    }

    private void updateFromConfigFile(InputStream inputStream, String inputEncoding) throws XmlPullParserException, IOException {
        try {
            XmlPullParser parser = Xml.newPullParser();
            parser.setInput(inputStream, inputEncoding);
            int type = parser.getEventType();
            while (true) {
                if (type == 1) {
                    break;
                }
                if (type != 2) {
                    type = parser.next();
                } else {
                    if (!AnalyserConfig.CONFIG_FILE_LABEL.equals(parser.getName())) {
                        log("not network_analyser_configs type = " + type + " top_label = " + parser.getName());
                        return;
                    }
                    log("find network_analyser_configs");
                }
            }
            for (int type2 = parser.next(); type2 != 1; type2 = parser.next()) {
                switch (type2) {
                    case 2:
                        String configModule = parser.getName();
                        if (AnalyserConfig.CONFIG_KEY_ANALYSER.equals(configModule)) {
                            String featureName = parser.getAttributeValue(null, AnalyserConfig.CONFIG_KEY_ANALYSER_FEATURE_NAME);
                            AnalyserConfig config = this.mAllConfigs.get(featureName);
                            if (config != null) {
                                config.readFromConfigFile(parser);
                            } else {
                                log("updateModuleConfigFile skip unknown feature = " + featureName);
                                jumpToNextEndofTag(parser, configModule);
                            }
                            break;
                        } else {
                            log("updateModuleConfigFile skip unknown module = " + configModule);
                            jumpToNextEndofTag(parser, configModule);
                            break;
                        }
                }
            }
        } catch (Exception ex) {
            log("updateFromConfigFile = " + ex.toString());
        }
    }

    private byte[] decryptLocalConfigFile(File encryptedConfigFile) throws IOException {
        if (encryptedConfigFile == null) {
            return null;
        }
        FileInputStream fis = null;
        BufferedInputStream bis = null;
        try {
            try {
                fis = new FileInputStream(encryptedConfigFile);
                bis = new BufferedInputStream(fis);
                byte[] encryptedFileByte = new byte[(int) encryptedConfigFile.length()];
                bis.read(encryptedFileByte);
                byte[] decryptedFileByte = VivoNetEvolve.nativeDoDecrypt(encryptedFileByte);
                try {
                    bis.close();
                } catch (Exception e) {
                }
                try {
                    fis.close();
                } catch (Exception e2) {
                }
                return decryptedFileByte;
            } catch (Exception e3) {
                log("decryptLocalConfigFile e = " + e3.toString());
                if (bis != null) {
                    try {
                        bis.close();
                    } catch (Exception e4) {
                    }
                }
                if (fis != null) {
                    try {
                        fis.close();
                    } catch (Exception e5) {
                    }
                }
                return null;
            }
        } finally {
        }
    }

    private byte[] getOnlineConfigContent(String uri, String moduleName, String type, String version, String identifier) {
        ContentResolver resolver = this.mContext.getContentResolver();
        String[] selectionArgs = {moduleName, type, version, identifier};
        Cursor cursor = null;
        try {
            try {
                try {
                    cursor = resolver.query(Uri.parse(uri), null, null, selectionArgs, null);
                    if (cursor != null) {
                        cursor.moveToFirst();
                        if (cursor.getCount() > 0) {
                            int id = cursor.getInt(0);
                            String targetIdentifier = cursor.getString(1);
                            String fileVersion = cursor.getString(2);
                            byte[] filecontent = cursor.getBlob(3);
                            log("id:" + id);
                            log("targetIdentifier:" + targetIdentifier);
                            log("fileVersion:" + fileVersion);
                            return filecontent;
                        }
                        log("online network_analyser_configs not found!");
                    } else {
                        log("cursor is null, lock failed, continue checking for update!");
                    }
                } catch (Exception e) {
                    log("getConfigContent = " + e.toString());
                    if (cursor == null) {
                        return null;
                    }
                    cursor.close();
                }
                if (cursor == null) {
                    return null;
                }
                cursor.close();
                return null;
            } finally {
                if (cursor != null) {
                    try {
                        cursor.close();
                    } catch (Exception e2) {
                    }
                }
            }
        } catch (Exception e3) {
            return null;
        }
    }

    public static void jumpToNextEndofTag(XmlPullParser parser, String tagName) throws XmlPullParserException, IOException {
        if (parser == null || tagName == null || tagName.isEmpty()) {
            return;
        }
        try {
            int type = parser.getEventType();
            while (type != 1) {
                if (type == 3) {
                    if (tagName.equals(parser.getName())) {
                        return;
                    }
                }
                type = parser.next();
            }
        } catch (Exception e) {
            log("jumpToNextEndofTag = " + e.toString());
        }
    }

    public static int parsePackageUid(String packName, List<ApplicationInfo> installedAPPS) {
        if (packName == null || packName.isEmpty() || installedAPPS == null || installedAPPS.isEmpty()) {
            return -1;
        }
        try {
            for (ApplicationInfo current : installedAPPS) {
                if (current.packageName != null && current.packageName.equals(packName)) {
                    int packUid = current.uid;
                    return packUid;
                }
            }
            return -1;
        } catch (Exception e) {
            log("parsePackageUid e = " + e.toString());
            return -1;
        }
    }

    public static String parsePackageName(int packUid, List<ApplicationInfo> installedAPPS) {
        if (-1 == packUid || installedAPPS == null || installedAPPS.isEmpty()) {
            return "";
        }
        try {
            for (ApplicationInfo current : installedAPPS) {
                if (current.uid == packUid) {
                    String packName = current.packageName;
                    return packName;
                }
            }
            return "";
        } catch (Exception e) {
            log("parsePackageName e = " + e.toString());
            return "";
        }
    }

    public static Set<Integer> parsePackagesUid(Set<String> packages, List<ApplicationInfo> installedAPPS) {
        Set<Integer> uids = new HashSet<>();
        if (packages == null || packages.isEmpty() || installedAPPS == null || installedAPPS.isEmpty()) {
            return uids;
        }
        try {
            for (String target : packages) {
                int targetUid = parsePackageUid(target, installedAPPS);
                if (-1 != targetUid) {
                    uids.add(Integer.valueOf(targetUid));
                }
            }
        } catch (Exception e) {
            log("parsePackagesUid e  = " + e.toString());
        }
        return uids;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendUniqueMessage(Message message, long delay) {
        if (hasMessages(message.what)) {
            removeMessages(message.what);
        }
        if (delay > 0) {
            sendMessageDelayed(message, delay);
        } else {
            sendMessage(message);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void log(String s) {
        VSlog.d(TAG, s);
    }
}
