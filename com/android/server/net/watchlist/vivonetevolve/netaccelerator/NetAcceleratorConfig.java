package com.android.server.net.watchlist.vivonetevolve.netaccelerator;

import android.content.pm.ApplicationInfo;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NetAcceleratorConfig extends VivoNetEvolveConfig.AnalyserConfig implements VivoNetEvolveConstants {
    public static final int CONFIG_DEFINED_VERSION = 1;
    public static final String CONFIG_KEY_ACCELERATOR_PACK = "accelerator_pack";
    public static final String FEATURE_NAME = "NETWORK_ACCELERATOR";
    private static final String TAG = "VNE-Config";
    public Set<String> mAcceleratorPacks = new HashSet();
    public Set<Integer> mAcceleratorUids;

    public NetAcceleratorConfig() {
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
                    dos.writeInt(this.mAcceleratorPacks.size());
                    for (String packName : this.mAcceleratorPacks) {
                        VivoNetEvolve.writeOptionalString(dos, packName);
                    }
                    log("NETWORK_ACCELERATOR writeToLocalFile = " + toString());
                    try {
                        dos.close();
                    } catch (IOException e) {
                    }
                    try {
                        bos.close();
                    } catch (IOException e2) {
                    }
                    fos.close();
                } catch (Exception e3) {
                    log("NETWORK_ACCELERATOR writeToLocalFile = " + e3.toString());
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
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    dos.close();
                } catch (IOException e7) {
                }
            }
            if (0 != 0) {
                try {
                    bos.close();
                } catch (IOException e8) {
                }
            }
            if (0 == 0) {
                throw th;
            }
            try {
                fos.close();
                throw th;
            } catch (IOException e9) {
                throw th;
            }
        }
    }

    /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:52:0x0111
        	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
        	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
        */
    @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig.AnalyserConfig
    public void readFromLocalFile() {
        /*
            Method dump skipped, instructions count: 298
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.netaccelerator.NetAcceleratorConfig.readFromLocalFile():void");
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
                            if (CONFIG_KEY_ACCELERATOR_PACK.equals(parser.getName())) {
                                parser.next();
                                this.mAcceleratorUids = null;
                                this.mAcceleratorPacks.clear();
                                Set<String> confAcceleratorPack = new HashSet<>();
                                confAcceleratorPack.addAll(readItemList(parser, "package"));
                                this.mAcceleratorPacks.addAll(confAcceleratorPack);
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
                    log("NETWORK_ACCELERATOR readFromUpdateFile = " + toString());
                } else {
                    log("NETWORK_ACCELERATOR no need update, config version = " + configVersion + " current version " + this.mConfigVersion);
                }
            } catch (Exception ex) {
                log("NETWORK_ACCELERATOR readFromConfigFile = " + ex.toString());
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
        this.mAcceleratorUids = VivoNetEvolveConfig.parsePackagesUid(this.mAcceleratorPacks, installedAPPS);
    }

    public String toString() {
        StringBuilder sb = new StringBuilder().append(FEATURE_NAME).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append("[FeatureEnabled = ").append(this.mFeatureEnabled).append(", ConfigVersion = ").append(this.mConfigVersion).append(", AcceleratorPacks = ").append(this.mAcceleratorPacks).append(", AcceleratorUids = ").append(this.mAcceleratorUids).append("]");
        return sb.toString();
    }

    private static void log(String s) {
        VSlog.d(TAG, s);
    }
}
