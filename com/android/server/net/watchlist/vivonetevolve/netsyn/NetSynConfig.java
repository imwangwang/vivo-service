package com.android.server.net.watchlist.vivonetevolve.netsyn;

import android.content.pm.ApplicationInfo;
import android.text.TextUtils;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.qos.QoSConstants;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NetSynConfig extends VivoNetEvolveConfig.AnalyserConfig implements VivoNetEvolveConstants {
    public static final int CONFIG_DEFINED_VERSION = 1;
    public static final String CONFIG_ITEM_ATTR_PACK = "pack";
    public static final String CONFIG_ITEM_ATTR_PNAME = "pname";
    public static final String CONFIG_ITEM_ATTR_RETRY = "retry";
    public static final String CONFIG_ITEM_ATTR_RTOMS = "rtoms";
    public static final String CONFIG_ITEM_ATTR_TNAME = "tname";
    public static final String CONFIG_ITEM_ATTR_TYPE = "type";
    public static final String CONFIG_SYN_ITEM_KEY = "syn_item";
    public static final String FEATURE_NAME = "NET_SYN";
    private static final String TAG = "VNE-Config";
    public Map<Integer, String> mUidNotiRules;
    public Map<Integer, NetSynRule> mUidSynRules;
    public Set<ConfigItem> mPackSynRules = new HashSet();
    public Map<String, String> mPackNotiRules = new HashMap();

    private static class ConfigItem {
        public String mPName;
        public String mPackName;
        public int mRetry;
        public int mRtoMs;
        public String mTName;
        public int mType;

        private ConfigItem() {
        }
    }

    public NetSynConfig() {
        this.mConfigVersion = 0;
        this.mFeatureEnabled = true;
        ConfigItem item = new ConfigItem();
        item.mPackName = QoSConstants.PKG_DAMAI;
        item.mRtoMs = 150;
        item.mRetry = 0;
        item.mType = 1;
        item.mPName = QoSConstants.PKG_DAMAI;
        item.mTName = "spdy";
        this.mPackSynRules.add(item);
        this.mPackNotiRules.put(QoSConstants.PKG_DAMAI, "cn.damai.trade.newtradeorder.ui.projectdetail.ui.activity.ProjectDetailActivity");
        this.mPackNotiRules.put(QoSConstants.PKG_SANKUAI_MOVIE, QoSConstants.ACTIVITY_SANKUAI_MOVIE_WEB);
        this.mPackNotiRules.put(QoSConstants.PKG_KGBS_TICKET, "io.dcloud.PandoraEntryActivity");
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
    public void writeToLocalFile() throws IOException {
        FileOutputStream fos = null;
        BufferedOutputStream bos = null;
        DataOutputStream dos = null;
        try {
            try {
                try {
                    File directory = new File(VivoNetEvolveConstants.NETWORK_ANALYSER_BASE_DIR + File.separator + VivoNetEvolveConfig.AnalyserConfig.CONFIG_FILE_LABEL + File.separator + VivoNetEvolveConfig.AnalyserConfig.CONFIG_KEY_ANALYSER);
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
                    dos.writeInt(this.mPackSynRules.size());
                    for (ConfigItem item : this.mPackSynRules) {
                        VivoNetEvolve.writeOptionalString(dos, item.mPackName);
                        dos.writeInt(item.mRtoMs);
                        dos.writeInt(item.mRetry);
                        dos.writeInt(item.mType);
                        if (1 == item.mType) {
                            VivoNetEvolve.writeOptionalString(dos, item.mPName);
                            VivoNetEvolve.writeOptionalString(dos, item.mTName);
                        }
                    }
                    dos.writeInt(this.mPackNotiRules.size());
                    for (String notiPack : this.mPackNotiRules.keySet()) {
                        VivoNetEvolve.writeOptionalString(dos, notiPack);
                        VivoNetEvolve.writeOptionalString(dos, this.mPackNotiRules.get(notiPack));
                    }
                    log("NET_SYN writeToLocalFile = " + toString());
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
                log("NET_SYN writeToLocalFile = " + e6.toString());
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
                    File configFile = new File(VivoNetEvolveConstants.NETWORK_ANALYSER_BASE_DIR + File.separator + VivoNetEvolveConfig.AnalyserConfig.CONFIG_FILE_LABEL + File.separator + VivoNetEvolveConfig.AnalyserConfig.CONFIG_KEY_ANALYSER, FEATURE_NAME);
                    if (!configFile.exists()) {
                        log("NET_SYN local file not exists");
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
                    log("NET_SYN read localfile version = " + localFileConfigVersion + " current version " + this.mConfigVersion);
                    if (this.mConfigVersion <= localFileConfigVersion) {
                        this.mFeatureEnabled = localFileFeatureEnabled;
                        this.mConfigVersion = localFileConfigVersion;
                        int synItemSize = dis2.readInt();
                        this.mPackSynRules.clear();
                        for (int i = 1; i <= synItemSize; i++) {
                            ConfigItem item = new ConfigItem();
                            item.mPackName = VivoNetEvolve.readOptionalString(dis2);
                            item.mRtoMs = dis2.readInt();
                            item.mRetry = dis2.readInt();
                            item.mType = dis2.readInt();
                            if (1 == item.mType) {
                                item.mPName = VivoNetEvolve.readOptionalString(dis2);
                                item.mTName = VivoNetEvolve.readOptionalString(dis2);
                            }
                            this.mPackSynRules.add(item);
                        }
                        int notiRuleSize = dis2.readInt();
                        this.mPackNotiRules.clear();
                        for (int i2 = 1; i2 <= notiRuleSize; i2++) {
                            this.mPackNotiRules.put(VivoNetEvolve.readOptionalString(dis2), VivoNetEvolve.readOptionalString(dis2));
                        }
                        log("NET_SYN readFromLocalFile = " + toString());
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
                    log("NET_SYN readFromLocalFile = " + e6.toString());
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
                int configVersion = Integer.parseInt(parser.getAttributeValue(null, VivoNetEvolveConfig.AnalyserConfig.CONFIG_KEY_ANALYSER_FEATURE_VERSION));
                if (configVersion > this.mConfigVersion) {
                    Boolean featureEnabled = Boolean.valueOf(Boolean.parseBoolean(parser.getAttributeValue(null, VivoNetEvolveConfig.AnalyserConfig.CONFIG_KEY_ANALYSER_FEATURE_ENABLE)));
                    parser.next();
                    int type = parser.getEventType();
                    while (type != 1) {
                        if (type == 2) {
                            if (CONFIG_SYN_ITEM_KEY.equals(parser.getName())) {
                                readOneSynItem(parser);
                            } else {
                                VivoNetEvolveConfig.jumpToNextEndofTag(parser, parser.getName());
                            }
                        } else if (type == 3 && VivoNetEvolveConfig.AnalyserConfig.CONFIG_KEY_ANALYSER.equals(parser.getName())) {
                            break;
                        }
                        type = parser.next();
                    }
                    this.mConfigVersion = configVersion;
                    this.mFeatureEnabled = featureEnabled.booleanValue();
                    writeToLocalFile();
                    log("NET_SYN readFromUpdateFile = " + toString());
                } else {
                    log("NET_SYN no need update, config version = " + configVersion + " current version " + this.mConfigVersion);
                }
            } catch (Exception ex) {
                log("NET_SYN readFromConfigFile = " + ex.toString());
            }
        } finally {
            VivoNetEvolveConfig.jumpToNextEndofTag(parser, VivoNetEvolveConfig.AnalyserConfig.CONFIG_KEY_ANALYSER);
        }
    }

    private void readOneSynItem(XmlPullParser parser) throws XmlPullParserException, IOException {
        try {
            int type = parser.getEventType();
            while (type != 1) {
                if (type == 2) {
                    if (CONFIG_SYN_ITEM_KEY.equals(parser.getName())) {
                        ConfigItem item = new ConfigItem();
                        item.mPackName = parser.getAttributeValue(null, CONFIG_ITEM_ATTR_PACK);
                        item.mRtoMs = Integer.parseInt(parser.getAttributeValue(null, CONFIG_ITEM_ATTR_RTOMS));
                        item.mRetry = Integer.parseInt(parser.getAttributeValue(null, CONFIG_ITEM_ATTR_RETRY));
                        item.mType = Integer.parseInt(parser.getAttributeValue(null, "type"));
                        if (1 == item.mType) {
                            item.mPName = parser.getAttributeValue(null, CONFIG_ITEM_ATTR_PNAME);
                            item.mTName = parser.getAttributeValue(null, CONFIG_ITEM_ATTR_TNAME);
                        }
                        this.mPackSynRules.add(item);
                    }
                } else if (type == 3) {
                    return;
                }
                type = parser.next();
            }
        } catch (Exception ex) {
            log("NET_SYN readConcernItems = " + ex.toString());
        }
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
    public void parsePackageUids(List<ApplicationInfo> installedAPPS) {
        int itemUid;
        if (installedAPPS == null || installedAPPS.isEmpty()) {
            return;
        }
        this.mUidSynRules = new HashMap();
        for (ConfigItem item : this.mPackSynRules) {
            if (TextUtils.equals(item.mPackName, VivoNetEvolveConfig.AnalyserConfig.UNLIMITED_ID)) {
                itemUid = 268435455;
            } else {
                itemUid = VivoNetEvolveConfig.parsePackageUid(item.mPackName, installedAPPS);
            }
            if (-1 != itemUid) {
                NetSynRule rule = new NetSynRule();
                rule.setUid(itemUid);
                rule.setRtoMs(item.mRtoMs);
                rule.setRetries(item.mRetry);
                rule.setType(item.mType);
                if (1 == item.mType) {
                    rule.setCondPName(item.mPName);
                    rule.setCondTName(item.mTName);
                }
                this.mUidSynRules.put(Integer.valueOf(itemUid), rule);
            }
        }
        this.mUidNotiRules = new HashMap();
        for (String notiPack : this.mPackNotiRules.keySet()) {
            int itemUid2 = VivoNetEvolveConfig.parsePackageUid(notiPack, installedAPPS);
            if (-1 != itemUid2) {
                this.mUidNotiRules.put(Integer.valueOf(itemUid2), this.mPackNotiRules.get(notiPack));
            }
        }
    }

    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(FEATURE_NAME).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append("[FeatureEnabled = ").append(this.mFeatureEnabled).append(", ConfigVersion = ").append(this.mConfigVersion);
        sb.append(", PackSynRules = ");
        for (ConfigItem item : this.mPackSynRules) {
            sb.append("{pack = " + item.mPackName).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(" rtoMs = ").append(item.mRtoMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(" retry = ").append(item.mRetry).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(" type = ").append(item.mType).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            if (1 == item.mType) {
                sb.append(" pName = ").append(item.mPName).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(" tName = ").append(item.mTName);
            }
            sb.append("}; ");
        }
        sb.append(", PackNotiRules = ").append(this.mPackNotiRules);
        sb.append(", UidSynRules = ").append(this.mUidSynRules);
        sb.append(", UidNotiRules = ").append(this.mUidNotiRules).append("]");
        return sb.toString();
    }

    private static void log(String s) {
        VSlog.d(TAG, s);
    }
}
