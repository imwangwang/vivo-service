package com.vivo.services.game.sr;

import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;
import com.android.server.wm.VivoMultiWindowConfig;
import com.vivo.services.game.CommonConfig;
import com.vivo.services.proxcali.GameSdkInfoListener;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorService;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VSRPackageConfig {
    private static final VSRPackageValueConfig DEFAULT_VSR_PACKAGE_VALUE_CONFIG;
    private static final String TAG = "VSRPackageConfig";
    private static final int VSR_DISABLED_VALUE = 0;
    private static final int VSR_NORMAL_ENABLED_VALUE = 7;
    private static final int VSR_NORMAL_WITH_MONSTER_PLUS_MODE_ENABLED_VALUE = 518;
    private static final int VSR_POST_PROCESSING_DISABLED_VALUE = 0;
    private static final int VSR_POST_PROCESSING_ENABLED_VALUE = 1;
    private static final int VSR_SUPER_ENABLED_VALUE = 322;
    private static final HashSet<String> SUPPORT_VSR_PACKAGES = new HashSet<>();
    private static final HashSet<String> SUPPORT_VSR_POST_PROCESSING_PACKAGES = new HashSet<>();
    private static final Map<String, VSRPackageValueConfig> OVERRIDE_VSR_PACKAGE_VALUE_CONFIGS = new HashMap();

    static {
        DEFAULT_VSR_PACKAGE_VALUE_CONFIG = new VSRPackageValueConfig(VivoMultiWindowConfig.KEY_DEFAULT, new int[]{0, 0, 1, 7, 2, VSR_SUPER_ENABLED_VALUE, 101, 518});
        Map<String, HashSet<String>> maps = new HashMap<>();
        HashSet<String> packages = new HashSet<>();
        packages.add("com.miHoYo.ys.bilibili");
        packages.add("com.miHoYo.Yuanshen");
        packages.add("com.miHoYo.yuanshencb");
        maps.put("PD2304", packages);
        HashSet<String> packages2 = new HashSet<>();
        packages2.add("com.miHoYo.GenshinImpact");
        maps.put("PD2307F_EX", packages2);
        maps.put("PD2338F_EX", packages2);
        maps.put("PD2324F_EX", packages2);
        HashSet<String> packages3 = new HashSet<>();
        packages3.add("com.miHoYo.GenshinImpact");
        packages3.add(Vivo4DGameVibratorService.BGMI_PKG);
        packages3.add(Vivo4DGameVibratorService.PUBG_PKG);
        maps.put("PD2405F_EX", packages3);
        maps.put("PD2408F_EX", packages3);
        maps.put("PD2415F_EX", packages3);
        HashSet<String> packages4 = new HashSet<>();
        packages4.add("com.miHoYo.ys.bilibili");
        packages4.add("com.miHoYo.Yuanshen");
        packages4.add("com.miHoYo.yuanshencb");
        packages4.add("com.miHoYo.GenshinImpact");
        packages4.add(GameSdkInfoListener.GAME_PUBG_PKG);
        maps.put("PD2307", packages4);
        maps.put("PD2309", packages4);
        maps.put("PD2324", packages4);
        maps.put("PD2329", packages4);
        maps.put("PD2338", packages4);
        maps.put("PD2339", packages4);
        maps.put("PD2339F", packages4);
        maps.put("PD2359", packages4);
        maps.put("PD2366", packages4);
        maps.put("PD2403", packages4);
        maps.put("PD2417", packages4);
        maps.put("PD2405", packages4);
        maps.put("PD2415", packages4);
        maps.put("PD2419", packages4);
        maps.put("DPD2329", packages4);
        maps.put("DPD2345", packages4);
        maps.put("DPD2350", packages4);
        HashSet<String> packages5 = new HashSet<>();
        packages5.add("com.miHoYo.ys.bilibili");
        packages5.add("com.miHoYo.Yuanshen");
        packages5.add("com.miHoYo.yuanshencb");
        packages5.add("com.miHoYo.GenshinImpact");
        packages5.add(GameSdkInfoListener.GAME_PUBG_PKG);
        packages5.add("com.tencent.tmgp.gnyx");
        packages5.add("com.tencent.tmgp.cf");
        maps.put("PD2408", packages5);
        maps.put("PD2425", packages5);
        maps.put("PD2426", packages5);
        HashSet<String> packages6 = maps.get(CommonConfig.MODEL);
        if (packages6 != null) {
            synchronized (SUPPORT_VSR_PACKAGES) {
                SUPPORT_VSR_PACKAGES.addAll(packages6);
            }
        }
        maps.clear();
        Map<String, HashSet<String>> maps2 = new HashMap<>();
        HashSet<String> packages7 = new HashSet<>();
        packages7.add("com.tencent.KiHan");
        packages7.add("com.tencent.lolm");
        maps2.put("PD2324", packages7);
        maps2.put("PD2307", packages7);
        maps2.put("PD2329", packages7);
        maps2.put("PD2338", packages7);
        maps2.put("PD2339", packages7);
        maps2.put("PD2339F", packages7);
        maps2.put("PD2366", packages7);
        maps2.put("PD2403", packages7);
        maps2.put("PD2417", packages7);
        maps2.put("PD2405", packages7);
        maps2.put("PD2408", packages7);
        maps2.put("PD2425", packages7);
        maps2.put("PD2426", packages7);
        HashSet<String> packages8 = new HashSet<>();
        packages8.add("com.miHoYo.ys.bilibili");
        packages8.add("com.miHoYo.Yuanshen");
        packages8.add("com.miHoYo.yuanshencb");
        packages8.add("com.miHoYo.GenshinImpact");
        packages8.add(GameSdkInfoListener.GAME_PUBG_PKG);
        packages8.add(PivotConstant.PKG_KING_HONOR);
        packages8.add("com.tencent.tmgp.cf");
        packages8.add("com.tencent.KiHan");
        packages8.add("com.hermes.h1game");
        packages8.add("com.hermes.h1game.vivo");
        packages8.add("com.tencent.tmaoe");
        packages8.add("com.tencent.wmsj");
        packages8.add("com.netease.party.vivo");
        packages8.add("com.netease.dwrg");
        packages8.add("com.netease.dwrg5.vivo");
        maps2.put("PD2309", packages8);
        maps2.put("PD2359", packages8);
        maps2.put("PD2415", packages8);
        maps2.put("PD2419", packages8);
        maps2.put("DPD2329", packages8);
        maps2.put("DPD2345", packages8);
        maps2.put("DPD2350", packages8);
        HashSet<String> packages9 = new HashSet<>();
        packages9.add("com.tencent.tmgp.cf");
        packages9.add("com.tencent.KiHan");
        packages9.add("com.hermes.h1game");
        packages9.add("com.hermes.h1game.vivo");
        packages9.add("com.tencent.tmaoe");
        packages9.add("com.tencent.wmsj");
        packages9.add("com.netease.party.vivo");
        packages9.add("com.netease.dwrg");
        packages9.add("com.netease.dwrg5.vivo");
        maps2.put("PD2227", packages9);
        maps2.put("PD2242", packages9);
        maps2.put("PD2241", packages9);
        maps2.put("PD2243", packages9);
        maps2.put("PD2254", packages9);
        maps2.put("PD2302", packages9);
        maps2.put("PD2352", packages9);
        HashSet<String> packages10 = new HashSet<>();
        packages10.add("com.miHoYo.GenshinImpact");
        packages10.add(Vivo4DGameVibratorService.BGMI_PKG);
        packages10.add(Vivo4DGameVibratorService.PUBG_PKG);
        packages10.add(PivotConstant.PKG_KING_HONOR);
        packages10.add("com.levelinfinite.sgameGlobal");
        packages10.add("com.levelinfinite.sgameGlobal.midaspay");
        packages10.add("com.levelinfinite.sgameGlobal.vivo");
        packages10.add("com.riotgames.league.wildrift");
        packages10.add("com.pubg.newstate");
        packages10.add("com.activision.callofduty.shooter");
        packages10.add("com.garena.game.codm");
        packages10.add("com.dts.freefiremax");
        packages10.add("com.carxtech.carxdr2");
        packages10.add("com.igg.android.lordsmobile");
        maps2.put("PD2415F_EX", packages10);
        HashSet<String> packages11 = maps2.get(CommonConfig.MODEL);
        if (packages11 != null) {
            synchronized (SUPPORT_VSR_POST_PROCESSING_PACKAGES) {
                SUPPORT_VSR_POST_PROCESSING_PACKAGES.addAll(packages11);
            }
        }
        maps2.clear();
        Map<String, Map<String, VSRPackageValueConfig>> modelMaps = new HashMap<>();
        Map<String, VSRPackageValueConfig> packageMaps = new HashMap<>();
        VSRPackageValueConfig config = new VSRPackageValueConfig(GameSdkInfoListener.GAME_PUBG_PKG, new int[]{0, 0, 1, 70, 2, 7, 101, 518, 102, 518});
        packageMaps.put(config.getPkgName(), config);
        modelMaps.put("DPD2329", packageMaps);
        modelMaps.put("DPD2345", packageMaps);
        modelMaps.put("DPD2350", packageMaps);
        Map<String, VSRPackageValueConfig> packageMaps2 = new HashMap<>();
        VSRPackageValueConfig config2 = new VSRPackageValueConfig("com.miHoYo.Yuanshen", new int[]{0, 0, 1, 646, 2, ProcessList.PROTECT_SERVICE_ADJ, 101, 646, 201, 135});
        packageMaps2.put(config2.getPkgName(), config2);
        VSRPackageValueConfig config3 = new VSRPackageValueConfig("com.miHoYo.ys.bilibili", new int[]{0, 0, 1, 646, 2, ProcessList.PROTECT_SERVICE_ADJ, 101, 646, 201, 135});
        packageMaps2.put(config3.getPkgName(), config3);
        VSRPackageValueConfig config4 = new VSRPackageValueConfig("com.miHoYo.yuanshencb", new int[]{0, 0, 1, 646, 2, ProcessList.PROTECT_SERVICE_ADJ, 101, 646, 201, 135});
        packageMaps2.put(config4.getPkgName(), config4);
        VSRPackageValueConfig config5 = new VSRPackageValueConfig("com.tencent.tmgp.cf", new int[]{0, 0, 1, 7, 2, 70});
        packageMaps2.put(config5.getPkgName(), config5);
        VSRPackageValueConfig config6 = new VSRPackageValueConfig(GameSdkInfoListener.GAME_PUBG_PKG, new int[]{0, 0, 1, 7, 2, 70, 101, 518, 102, 70});
        packageMaps2.put(config6.getPkgName(), config6);
        VSRPackageValueConfig config7 = new VSRPackageValueConfig("com.tencent.tmgp.gnyx", new int[]{0, 0, 1, 7, 2, 70});
        packageMaps2.put(config7.getPkgName(), config7);
        modelMaps.put("PD2408", packageMaps2);
        modelMaps.put("PD2426", packageMaps2);
        Map<String, VSRPackageValueConfig> packageMaps3 = new HashMap<>();
        VSRPackageValueConfig config8 = new VSRPackageValueConfig("com.miHoYo.Yuanshen", new int[]{0, 0, 1, 135, 2, ProcessList.PROTECT_SERVICE_ADJ, 101, 646});
        packageMaps3.put(config8.getPkgName(), config8);
        VSRPackageValueConfig config9 = new VSRPackageValueConfig("com.miHoYo.ys.bilibili", new int[]{0, 0, 1, 135, 2, ProcessList.PROTECT_SERVICE_ADJ, 101, 646});
        packageMaps3.put(config9.getPkgName(), config9);
        VSRPackageValueConfig config10 = new VSRPackageValueConfig("com.miHoYo.yuanshencb", new int[]{0, 0, 1, 135, 2, ProcessList.PROTECT_SERVICE_ADJ, 101, 646});
        packageMaps3.put(config10.getPkgName(), config10);
        VSRPackageValueConfig config11 = new VSRPackageValueConfig("com.tencent.tmgp.cf", new int[]{0, 0, 1, 7, 2, 70});
        packageMaps3.put(config11.getPkgName(), config11);
        VSRPackageValueConfig config12 = new VSRPackageValueConfig(GameSdkInfoListener.GAME_PUBG_PKG, new int[]{0, 0, 1, 7, 2, 70, 101, 518, 102, 70});
        packageMaps3.put(config12.getPkgName(), config12);
        VSRPackageValueConfig config13 = new VSRPackageValueConfig("com.tencent.tmgp.gnyx", new int[]{0, 0, 1, 7, 2, 70});
        packageMaps3.put(config13.getPkgName(), config13);
        modelMaps.put("PD2425", packageMaps3);
        Map<String, VSRPackageValueConfig> packageMaps4 = modelMaps.get(CommonConfig.MODEL);
        if (packageMaps4 != null) {
            synchronized (OVERRIDE_VSR_PACKAGE_VALUE_CONFIGS) {
                OVERRIDE_VSR_PACKAGE_VALUE_CONFIGS.putAll(packageMaps4);
            }
        }
        modelMaps.clear();
    }

    public static void systemReady(Context context) {
        HashSet<String> packages = new HashSet<>();
        synchronized (SUPPORT_VSR_PACKAGES) {
            packages.addAll(SUPPORT_VSR_PACKAGES);
        }
        if ("DPD2345".equals(CommonConfig.MODEL)) {
            packages.clear();
            packages.add(GameSdkInfoListener.GAME_PUBG_PKG);
        }
        try {
            Settings.Global.putString(context.getContentResolver(), "vsr_whitelist_apps", String.join(";", packages));
        } catch (Exception ex) {
            VSlog.e(TAG, "systemReady", ex);
        }
    }

    public static boolean supportVSR() {
        boolean z;
        synchronized (SUPPORT_VSR_PACKAGES) {
            z = SUPPORT_VSR_PACKAGES.size() > 0;
        }
        return z;
    }

    public static boolean supportVSRForCurrentModel(String pkgName) {
        boolean zContains;
        if (TextUtils.isEmpty(pkgName)) {
            return false;
        }
        synchronized (SUPPORT_VSR_PACKAGES) {
            zContains = SUPPORT_VSR_PACKAGES.contains(pkgName);
        }
        return zContains;
    }

    public static boolean supportVSRPostProcessing() {
        boolean z;
        synchronized (SUPPORT_VSR_POST_PROCESSING_PACKAGES) {
            z = SUPPORT_VSR_POST_PROCESSING_PACKAGES.size() > 0;
        }
        return z;
    }

    public static boolean supportVSRPostProcessingForCurrentModel(String pkgName) {
        boolean zContains;
        if (TextUtils.isEmpty(pkgName)) {
            return false;
        }
        synchronized (SUPPORT_VSR_POST_PROCESSING_PACKAGES) {
            zContains = SUPPORT_VSR_POST_PROCESSING_PACKAGES.contains(pkgName);
        }
        return zContains;
    }

    public static int getEnabledValue(int type, int valueFromGameCube, String pkgName, boolean useMonsterPlusMode, boolean isPromoteFrameRate) {
        int valueToVSRNative;
        if (type != 1) {
            return valueFromGameCube > 0 ? 1 : 0;
        }
        synchronized (OVERRIDE_VSR_PACKAGE_VALUE_CONFIGS) {
            VSRPackageValueConfig config = OVERRIDE_VSR_PACKAGE_VALUE_CONFIGS.get(pkgName);
            if (config == null) {
                config = DEFAULT_VSR_PACKAGE_VALUE_CONFIG;
            }
            valueToVSRNative = config.getValueToVSRNative(valueFromGameCube, useMonsterPlusMode, isPromoteFrameRate);
        }
        return valueToVSRNative;
    }

    private static final class VSRPackageValueConfig {
        private final String mPkgName;
        private final Map<Integer, Integer> mValueMap;

        private VSRPackageValueConfig(String pkgName, int... values) {
            this.mPkgName = pkgName != null ? pkgName : "";
            this.mValueMap = new HashMap();
            if (values != null && values.length > 0 && values.length % 2 == 0) {
                for (int i = 0; i < values.length / 2; i++) {
                    this.mValueMap.put(Integer.valueOf(values[i * 2]), Integer.valueOf(values[(i * 2) + 1]));
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public String getPkgName() {
            return this.mPkgName;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public int getValueToVSRNative(int valueFromGameCube, boolean useMonsterPlusMode, boolean isPromoteFrameRate) {
            Integer valueToVSRNativeInteger;
            Integer valueToVSRNativeInteger2;
            if (useMonsterPlusMode && valueFromGameCube > 0 && (valueToVSRNativeInteger2 = this.mValueMap.get(Integer.valueOf(valueFromGameCube + 100))) != null) {
                return valueToVSRNativeInteger2.intValue();
            }
            if (isPromoteFrameRate && valueFromGameCube > 0 && (valueToVSRNativeInteger = this.mValueMap.get(Integer.valueOf(valueFromGameCube + 200))) != null) {
                return valueToVSRNativeInteger.intValue();
            }
            Integer valueToVSRNativeInteger3 = this.mValueMap.get(Integer.valueOf(valueFromGameCube));
            if (valueToVSRNativeInteger3 != null) {
                return valueToVSRNativeInteger3.intValue();
            }
            return 0;
        }
    }
}
