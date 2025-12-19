package com.android.server.net.watchlist.vivonetevolve.netqos;

import android.content.pm.ApplicationInfo;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NetQosConfig extends VivoNetEvolveConfig.AnalyserConfig implements VivoNetEvolveConstants {
    public static final int CONFIG_DEFINED_VERSION = 2;
    public static final String CONFIG_KEY_HIGH_PRIORITY_EXCEPT = "high_prio_except";
    public static final String CONFIG_KEY_LOW_PRIORITY_EXCEPT = "low_prio_except";
    public static final String CONFIG_KEY_VDC_PACK = "vdc_pack";
    public static final String FEATURE_NAME = "NET_QOS";
    private static final String TAG = "VNE-Config";
    public Set<Integer> mHighPrioExceptUids;
    public Set<Integer> mLowPrioExceptUids;
    public Set<Integer> mVDCUids;
    public Set<String> mHighPrioExceptPacks = new HashSet();
    public Set<String> mLowPrioExceptPacks = new HashSet();
    public Set<String> mVDCPacks = new HashSet();

    public NetQosConfig() {
        this.mConfigVersion = 0;
        this.mFeatureEnabled = false;
        this.mHighPrioExceptPacks.clear();
        this.mHighPrioExceptPacks.add("com.bbk.launcher2");
        this.mLowPrioExceptPacks.clear();
        this.mLowPrioExceptPacks.add("com.vivo.car.networking");
        this.mLowPrioExceptPacks.add("com.vivo.carlauncher");
        this.mLowPrioExceptPacks.add("com.baidu.carlife.vivo");
        this.mLowPrioExceptPacks.add("net.easyconn.carman.neutral.vp");
        this.mVDCPacks.clear();
        this.mVDCPacks.add("com.tencent.mm");
        this.mVDCPacks.add(PivotConstant.PKG_DOUYIN);
        this.mVDCPacks.add("com.ss.android.article.news");
        this.mVDCPacks.add(PivotConstant.PKG_WEIBO);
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
                    dos.writeInt(2);
                    dos.writeBoolean(this.mFeatureEnabled);
                    dos.writeInt(this.mConfigVersion);
                    dos.writeInt(this.mHighPrioExceptPacks.size());
                    for (String packName : this.mHighPrioExceptPacks) {
                        VivoNetEvolve.writeOptionalString(dos, packName);
                    }
                    dos.writeInt(this.mLowPrioExceptPacks.size());
                    for (String packName2 : this.mLowPrioExceptPacks) {
                        VivoNetEvolve.writeOptionalString(dos, packName2);
                    }
                    dos.writeInt(this.mVDCPacks.size());
                    for (String packName3 : this.mVDCPacks) {
                        VivoNetEvolve.writeOptionalString(dos, packName3);
                    }
                    log("NET_QOS writeToLocalFile = " + toString());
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
                log("NET_QOS writeToLocalFile = " + e6.toString());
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
                        log("NET_QOS local file not exists");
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
                    int configDefinedVersion = dis2.readInt();
                    if (configDefinedVersion < 2) {
                        log("NET_QOS outdated config defined version = " + configDefinedVersion + " current version 2");
                        configFile.delete();
                        try {
                            dis2.close();
                        } catch (IOException e4) {
                        }
                        try {
                            bis2.close();
                        } catch (IOException e5) {
                        }
                        try {
                            fis2.close();
                            return;
                        } catch (IOException e6) {
                            return;
                        }
                    }
                    boolean localFileFeatureEnabled = dis2.readBoolean();
                    int localFileConfigVersion = dis2.readInt();
                    log("NET_QOS read localfile version = " + localFileConfigVersion + " current version " + this.mConfigVersion);
                    if (this.mConfigVersion <= localFileConfigVersion) {
                        this.mFeatureEnabled = localFileFeatureEnabled;
                        this.mConfigVersion = localFileConfigVersion;
                        int highPrioPacksListSize = dis2.readInt();
                        this.mHighPrioExceptPacks.clear();
                        for (int i = 1; i <= highPrioPacksListSize; i++) {
                            this.mHighPrioExceptPacks.add(VivoNetEvolve.readOptionalString(dis2));
                        }
                        int lowPrioPacksListSize = dis2.readInt();
                        this.mLowPrioExceptPacks.clear();
                        for (int i2 = 1; i2 <= lowPrioPacksListSize; i2++) {
                            this.mLowPrioExceptPacks.add(VivoNetEvolve.readOptionalString(dis2));
                        }
                        int VDCPacksListSize = dis2.readInt();
                        this.mVDCPacks.clear();
                        for (int i3 = 1; i3 <= VDCPacksListSize; i3++) {
                            this.mVDCPacks.add(VivoNetEvolve.readOptionalString(dis2));
                        }
                        log("NET_QOS readFromLocalFile = " + toString());
                    } else {
                        writeToLocalFile();
                    }
                    try {
                        dis2.close();
                    } catch (IOException e7) {
                    }
                    try {
                        bis2.close();
                    } catch (IOException e8) {
                    }
                    fis2.close();
                } catch (Exception e9) {
                    log("NET_QOS readFromLocalFile = " + e9.toString());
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
                    if (0 != 0) {
                        fis.close();
                    }
                }
            } catch (IOException e12) {
            }
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    dis.close();
                } catch (IOException e13) {
                }
            }
            if (0 != 0) {
                try {
                    bis.close();
                } catch (IOException e14) {
                }
            }
            if (0 == 0) {
                throw th;
            }
            try {
                fis.close();
                throw th;
            } catch (IOException e15) {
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
                            if (CONFIG_KEY_HIGH_PRIORITY_EXCEPT.equals(parser.getName())) {
                                parser.next();
                                this.mHighPrioExceptUids = null;
                                this.mHighPrioExceptPacks.clear();
                                this.mHighPrioExceptPacks.addAll(readItemList(parser, "package"));
                            } else if (CONFIG_KEY_LOW_PRIORITY_EXCEPT.equals(parser.getName())) {
                                parser.next();
                                this.mLowPrioExceptUids = null;
                                this.mLowPrioExceptPacks.clear();
                                this.mLowPrioExceptPacks.addAll(readItemList(parser, "package"));
                            } else if (CONFIG_KEY_VDC_PACK.equals(parser.getName())) {
                                parser.next();
                                this.mVDCUids = null;
                                this.mVDCPacks.clear();
                                this.mVDCPacks.addAll(readItemList(parser, "package"));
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
                    log("NET_QOS readFromUpdateFile = " + toString());
                } else {
                    log("NET_QOS no need update, config version = " + configVersion + " current version " + this.mConfigVersion);
                }
            } catch (Exception ex) {
                log("NET_QOS readFromConfigFile = " + ex.toString());
            }
        } finally {
            VivoNetEvolveConfig.jumpToNextEndofTag(parser, VivoNetEvolveConfig.AnalyserConfig.CONFIG_KEY_ANALYSER);
        }
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
    public void parsePackageUids(List<ApplicationInfo> installedAPPS) {
        if (installedAPPS == null || installedAPPS.isEmpty()) {
            return;
        }
        this.mHighPrioExceptUids = VivoNetEvolveConfig.parsePackagesUid(this.mHighPrioExceptPacks, installedAPPS);
        this.mLowPrioExceptUids = VivoNetEvolveConfig.parsePackagesUid(this.mLowPrioExceptPacks, installedAPPS);
        this.mVDCUids = VivoNetEvolveConfig.parsePackagesUid(this.mVDCPacks, installedAPPS);
    }

    public String toString() {
        StringBuilder sb = new StringBuilder().append(FEATURE_NAME).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append("[FeatureEnabled = ").append(this.mFeatureEnabled).append(", ConfigVersion = ").append(this.mConfigVersion).append(", HighPrioExceptPacks = ").append(this.mHighPrioExceptPacks).append(", HighPrioExceptUids = ").append(this.mHighPrioExceptUids).append(", LowPrioExceptPacks = ").append(this.mLowPrioExceptPacks).append(", LowPrioExceptUids = ").append(this.mLowPrioExceptUids).append(", VDCPacks = ").append(this.mVDCPacks).append(", VDCUids = ").append(this.mVDCUids).append("]");
        return sb.toString();
    }

    private static void log(String s) {
        VSlog.d(TAG, s);
    }
}
