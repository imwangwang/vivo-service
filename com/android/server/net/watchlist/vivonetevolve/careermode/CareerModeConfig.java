package com.android.server.net.watchlist.vivonetevolve.careermode;

import android.content.pm.ApplicationInfo;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedLog;
import com.android.server.wm.VivoWmsFoldUiUtil;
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
import java.util.Objects;
import java.util.Set;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

/* loaded from: classes.dex */
public class CareerModeConfig extends VivoNetEvolveConfig.AnalyserConfig {
    public static final String CONFIG_KEY_PACK_NAME = "pack_name";
    public static final String FEATURE_NAME = "NET_CAREER_MODE";
    public static final int LOCAL_CONFIG_FILE_FORMAT_VERSION = 1;
    private static final String TAG = "VNE-CareerModeConfig";
    public Set<String> mPacks = new HashSet();
    public Set<Integer> mUids = new HashSet();

    public CareerModeConfig() {
        this.mConfigVersion = 0;
        this.mFeatureEnabled = false;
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
                            if (CONFIG_KEY_PACK_NAME.equals(parser.getName())) {
                                parser.next();
                                Set<String> confPacks = new HashSet<>(readItemList(parser, "package"));
                                this.mPacks.clear();
                                this.mPacks.addAll(confPacks);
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
                    log("readFromUpdateFile config:" + toString());
                } else {
                    logw("readFromConfigFile no need update, config version = " + configVersion + ", current version " + this.mConfigVersion);
                }
            } catch (Exception ex) {
                loge("readFromConfigFile failedNET_CAREER_MODE, ex:" + ex.toString());
            }
        } finally {
            VivoNetEvolveConfig.jumpToNextEndofTag(parser, VivoNetEvolveConfig.AnalyserConfig.CONFIG_KEY_ANALYSER);
        }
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
                    dos.writeInt(this.mPacks.size());
                    for (String packName : this.mPacks) {
                        VivoNetEvolve.writeOptionalString(dos, packName);
                    }
                    log("writeToLocalFile:" + toString());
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
                loge("writeToLocalFile failed, ex:" + e6.toString());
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
                        log(" local file not exists");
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
                    int localFileFormatVersion = dis2.readInt();
                    boolean localFileFeatureEnabled = dis2.readBoolean();
                    int localFileConfigVersion = dis2.readInt();
                    log("readFromLocalFile format version = " + localFileFormatVersion + " config version = " + localFileConfigVersion + " current version " + this.mConfigVersion);
                    if (this.mConfigVersion <= localFileConfigVersion) {
                        this.mFeatureEnabled = localFileFeatureEnabled;
                        this.mConfigVersion = localFileConfigVersion;
                        int PacksListSize = dis2.readInt();
                        this.mPacks.clear();
                        for (int i = 1; i <= PacksListSize; i++) {
                            this.mPacks.add(VivoNetEvolve.readOptionalString(dis2));
                        }
                        log("readFromLocalFile, config:" + toString());
                    } else {
                        logw("readFromLocalFile update local config file, , config version = " + localFileConfigVersion + ", current version " + this.mConfigVersion);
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
                    loge("readFromLocalFile failed ex:" + e6.toString());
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
    public void parsePackageUids(List<ApplicationInfo> installedAPPS) {
        if (installedAPPS == null || installedAPPS.isEmpty()) {
            return;
        }
        this.mUids = VivoNetEvolveConfig.parsePackagesUid(this.mPacks, installedAPPS);
    }

    public boolean isFeatureEnabled() {
        return this.mFeatureEnabled;
    }

    public String toString() {
        StringBuilder sb = new StringBuilder().append(FEATURE_NAME).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append("[FeatureEnabled = ").append(this.mFeatureEnabled).append(", ConfigVersion = ").append(this.mConfigVersion).append(", Packs = ").append(this.mPacks).append(", Uids = ").append(this.mUids).append("]");
        return sb.toString();
    }

    public int hashCode() {
        return Objects.hash(Integer.valueOf(this.mConfigVersion), Boolean.valueOf(this.mFeatureEnabled), this.mPacks, this.mUids);
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        CareerModeConfig that = (CareerModeConfig) o;
        if (this.mFeatureEnabled == that.mFeatureEnabled && Objects.equals(this.mPacks, that.mPacks) && Objects.equals(this.mUids, that.mUids)) {
            return true;
        }
        return false;
    }

    private static void log(String s) {
        NetSchedLog.d(TAG, s);
    }

    private static void logw(String s) {
        NetSchedLog.w(TAG, s);
    }

    private static void loge(String s) {
        NetSchedLog.e(TAG, s);
    }
}
