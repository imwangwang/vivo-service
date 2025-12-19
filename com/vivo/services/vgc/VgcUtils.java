package com.vivo.services.vgc;

import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import java.util.ArrayList;

/* loaded from: classes.dex */
public final class VgcUtils {
    public static final String AFFINITY_FILE = "affinity.txt";
    public static final int DEFAUL_LEVEL = 0;
    public static final int MSG_LOAD_CONFIG_INFO = 1000;
    public static final int MSG_UPDATE_CONFIG_INFO = 2000;
    public static final String TAG = "VGC";
    public static final String VGC_CONFIG_CUST_LIST_FILE = "vgc_custList.xml";
    public static final String VGC_CONFIG_FILE = "vgc_config.xml";
    public static final String VGC_CONFIG_LIST_FILE = "vgc_stringList.xml";
    public static final String VGC_PATH_CONFIG_PATH_FILE = "vgc_path_config.xml";
    public static final String projectCarrierPath = "cust/project_carrier/";
    public static final String projectPath = "cust/project/";
    public static final String projectRegionPath = "cust/project_region/";
    public static final String regionPath = "cust/region/";
    public static final String vivoPath = "cust/vivo/";
    public static final boolean VGC_SUPPORT = SystemProperties.getBoolean("ro.vivo.vgc.activate", false);
    public static boolean DEBUG = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    public static final boolean CHECK_UP = SystemProperties.get("persist.vgc_checkup", "yes").equals("yes");
    public static final boolean enableGoogle = SystemProperties.get("ro.vivo.os.name", "NA").equalsIgnoreCase("vos");
    public static final boolean enablePDPB = SystemProperties.get("ro.vgc.project.type", "NA").equalsIgnoreCase("PDPB");
    public static final int dpLevel = SystemProperties.getInt("ro.system.vivo.dp.level", 0);
    public static final String VGC_VERSION = SystemProperties.get("ro.vgc.software.version", "");
    public static final String CARRIER = SystemProperties.get("persist.product.carrier.name", "");
    public static final String REGION = SystemProperties.get("ro.product.country.region", "");
    public static final String VGC_DIR = SystemProperties.get("ro.vgc.config.rootdir", "/vgc/");
    public static final String VIVO_DIR = SystemProperties.get("ro.vgc.config.vivodir", "/vgc/cust/vivo/");
    public static final String CARRIER_DIR = SystemProperties.get("ro.vgc.config.carrierdir", "/vgc/cust/carrier/");
    public static final String REGION_DIR = SystemProperties.get("ro.vgc.config.regiondir", "/vgc/cust/region/");
    public static final String TIERLEVEL = SystemProperties.get("ro.system.vivo.tierlevel", "");
    public static final String PROJECT_MODEl = SystemProperties.get("ro.vivo.product.model", "");
    public static final String PROJECT = SystemProperties.get("ro.vivo.oem.model", PROJECT_MODEl);
    public static final String VGC_VIVO_ROOT = VIVO_DIR;
    public static final String VGC_CARRIER_ROOT = CARRIER_DIR + CARRIER + "/";
    public static final String VGC_REGION_ROOT = REGION_DIR + REGION + "/";
    public static final String COTA_DIR = SystemProperties.get("ro.vgc.cota.dir", VGC_DIR + "cota/");
    public static final String carrierPath = "cust/carrier/";
    public static final String COTA_CARRIER_DIR = COTA_DIR + carrierPath;
    public static final String VGC_COMMON_ROOT_DIR = SystemProperties.get("ro.vgc.common.dir", "/system/vgc-common/");
    public static final String VGC_PROJECT_ROOT_DIR = SystemProperties.get("ro.vgc.project.dir", "/system/vgc-project/");
    public static final String VGC_CONFIG_PATH_FILE = VGC_DIR + "cust/vgc_path_config.xml";
    public static final String VGC_LOAD_CONFIG_PATH_FILE = VGC_DIR + "cust/vgc_load.xml";
    public static ArrayList defConfigDirArray = new ArrayList();
    public static ArrayList defFileConfigDirArray = new ArrayList();

    static {
        defConfigDirArray.add(VGC_COMMON_ROOT_DIR + vivoPath);
        defConfigDirArray.add(VGC_COMMON_ROOT_DIR + "cust/google/");
        defConfigDirArray.add(VGC_COMMON_ROOT_DIR + "cust/google/RSA4.0/feature/");
        defConfigDirArray.add(VGC_COMMON_ROOT_DIR + "cust/google/RSA4.0/search/");
        defConfigDirArray.add(VGC_COMMON_ROOT_DIR + "cust/google/region/");
        defConfigDirArray.add(VGC_COMMON_ROOT_DIR + regionPath);
        defConfigDirArray.add(VGC_COMMON_ROOT_DIR + carrierPath);
        defConfigDirArray.add(VGC_PROJECT_ROOT_DIR + vivoPath);
        defConfigDirArray.add(VGC_PROJECT_ROOT_DIR + projectPath);
        defConfigDirArray.add(VGC_PROJECT_ROOT_DIR + "cust/google/");
        defConfigDirArray.add(VGC_PROJECT_ROOT_DIR + "cust/google/RSA4.0/feature/");
        defConfigDirArray.add(VGC_PROJECT_ROOT_DIR + "cust/google/RSA4.0/search/");
        defConfigDirArray.add(VGC_PROJECT_ROOT_DIR + regionPath);
        defConfigDirArray.add(VGC_PROJECT_ROOT_DIR + carrierPath);
        defConfigDirArray.add(VGC_DIR + vivoPath);
        defConfigDirArray.add(VGC_DIR + projectPath);
        defConfigDirArray.add(VGC_DIR + regionPath);
        defConfigDirArray.add(VGC_DIR + projectRegionPath);
        defConfigDirArray.add(VGC_DIR + carrierPath);
        defConfigDirArray.add(VGC_DIR + projectCarrierPath);
        defConfigDirArray.add(COTA_DIR + vivoPath);
        defConfigDirArray.add(COTA_DIR + projectPath);
        defConfigDirArray.add(COTA_DIR + regionPath);
        defConfigDirArray.add(COTA_DIR + projectRegionPath);
        defConfigDirArray.add(COTA_DIR + carrierPath);
        defConfigDirArray.add(COTA_DIR + projectCarrierPath);
        defFileConfigDirArray.add(VGC_COMMON_ROOT_DIR + "cust/");
        defFileConfigDirArray.add(VGC_PROJECT_ROOT_DIR + "cust/");
        defFileConfigDirArray.add(VGC_DIR + "cust/");
        defFileConfigDirArray.add(COTA_DIR + "cust/");
    }
}
