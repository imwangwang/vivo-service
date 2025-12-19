package com.android.server.net.watchlist.vivonetevolve.netdiag;

import android.content.pm.ApplicationInfo;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NetDiagConfig extends VivoNetEvolveConfig.AnalyserConfig implements VivoNetEvolveConstants {
    public static final int CONFIG_DEFINED_VERSION = 1;
    public static final String CONFIG_KEY_DIAG_PACK = "diag_pack";
    public static final String FEATURE_NAME = "NET_DIAG";
    private static final String TAG = "VNE-Config";
    public Set<Integer> mDiagUids;
    public boolean mDiagUnlimitedUid = false;
    public Set<String> mDiagPacks = new HashSet();

    public NetDiagConfig() {
        this.mConfigVersion = 0;
        this.mFeatureEnabled = false;
        this.mDiagPacks.clear();
        this.mDiagPacks.add("com.tencent.mm");
        this.mDiagPacks.add(PivotConstant.PKG_DOUYIN);
        this.mDiagPacks.add("com.ss.android.article.news");
    }

    /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:28:0x00c1
        	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
        	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
        */
    @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
    public void writeToLocalFile() {
        /*
            Method dump skipped, instructions count: 270
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.netdiag.NetDiagConfig.writeToLocalFile():void");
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
                        log("NET_DIAG local file not exists");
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
                    log("NET_DIAG read localfile version = " + localFileConfigVersion + " current version " + this.mConfigVersion);
                    if (this.mConfigVersion <= localFileConfigVersion) {
                        this.mFeatureEnabled = localFileFeatureEnabled;
                        this.mConfigVersion = localFileConfigVersion;
                        this.mDiagUnlimitedUid = dis2.readBoolean();
                        if (!this.mDiagUnlimitedUid) {
                            int diagPacksListSize = dis2.readInt();
                            this.mDiagPacks.clear();
                            for (int i = 1; i <= diagPacksListSize; i++) {
                                this.mDiagPacks.add(VivoNetEvolve.readOptionalString(dis2));
                            }
                        }
                        log("NET_DIAG readFromLocalFile = " + toString());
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
                    log("NET_DIAG readFromLocalFile = " + e6.toString());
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
                            if (CONFIG_KEY_DIAG_PACK.equals(parser.getName())) {
                                parser.next();
                                this.mDiagUnlimitedUid = false;
                                this.mDiagUids = null;
                                this.mDiagPacks.clear();
                                Set<String> confDiagPack = new HashSet<>();
                                confDiagPack.addAll(readItemList(parser, "package"));
                                if (1 == confDiagPack.size() && confDiagPack.contains(VivoNetEvolveConfig.AnalyserConfig.UNLIMITED_ID)) {
                                    this.mDiagUnlimitedUid = true;
                                } else {
                                    this.mDiagPacks.addAll(confDiagPack);
                                }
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
                    log("NET_DIAG readFromUpdateFile = " + toString());
                } else {
                    log("NET_DIAG no need update, config version = " + configVersion + " current version " + this.mConfigVersion);
                }
            } catch (Exception ex) {
                log("NET_DIAG readFromConfigFile = " + ex.toString());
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
        if (this.mDiagUnlimitedUid) {
            this.mDiagUids = null;
        } else {
            this.mDiagUids = VivoNetEvolveConfig.parsePackagesUid(this.mDiagPacks, installedAPPS);
        }
    }

    public String toString() {
        StringBuilder sb = new StringBuilder().append(FEATURE_NAME).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append("[FeatureEnabled = ").append(this.mFeatureEnabled).append(", ConfigVersion = ").append(this.mConfigVersion).append(", DiagUnlimitedUid = ").append(this.mDiagUnlimitedUid).append(", DiagPacks = ").append(this.mDiagPacks).append(", DiagUids = ").append(this.mDiagUids).append("]");
        return sb.toString();
    }

    private static void log(String s) {
        VSlog.d(TAG, s);
    }
}
