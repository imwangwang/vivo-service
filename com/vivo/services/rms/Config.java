package com.vivo.services.rms;

import com.vivo.services.rms.appmng.namelist.OomCommonList;
import com.vivo.services.rms.appmng.namelist.OomPreviousList;
import com.vivo.services.rms.appmng.namelist.OomProtectList;
import com.vivo.services.rms.appmng.namelist.OomStaticList;
import com.vivo.services.rms.appmng.oom.OomManager;
import java.io.File;

/* loaded from: classes.dex */
public class Config {
    private static final String ACTIVITY_RECOVER_SERVER_VERSION = "recover_server_version";
    private static final String APP_FPS_SETTINGS = "key_app_fps_settings";
    private static final String BENCHMARK = "benchmark";
    private static final String BG_ADJ_ADJUSTER_SERVER_VERSION = "bg_adj_adjuster_server_version";
    private static final String BG_HANGUP = "com.vivo.gamewatch.bg_hangup";
    private static final String BUNDLE_NAME_FOR_RMS_SERVER = "launch_mode_change";
    private static final String CGROUP_CONFIGS = "key_cgroup_configs";
    private static final String DISPLAY_CONFIG_BITS = "key_display_config_bits";
    private static final String GAME_SCENE = "com.vivo.gamewatch.game_scene";
    private static final String GAME_SDK_INFO = "com.vivo.gamewatch.game_sdk_info";
    private static final String HPROF_SERVER_VERSION = "hprof_server_version";
    private static final String IS_IN_KERNEL_LMK = "is_in_kernel_lmk";
    private static final String IS_PRELOAD_SUPPORTED = "is_preload_supported_version2";
    private static final String IS_RMS_ENABLED = "com.vivo.rms.policy.PolicyManager.isRmsEnabled";
    private static final String KEY_DISABLE_PROMOTION_SETTINGS = "key_disable_promotion_settings";
    private static final String LMK_PARA_MINFREE_PATH = "/sys/module/lowmemorykiller/parameters/minfree";
    private static final String MEMORY_DATA_VERSION = "memory_data_version";
    private static final String OOM_POLICIES = "oom_polices";
    private static final String OOM_PRELOAD_GET_LIST = "oom_preload_get_list";
    private static final String OOM_PRELOAD_LIST = "oom_preload_list";
    private static final String OOM_PREVIOUS_EXCLUDED_LIST = "previous_excluded_list";
    private static final String OOM_PREVIOUS_LIST = "oom_previous_list";
    private static final String OOM_STATIC_LIST = "oom_static_list";
    private static final String PREVIEW_CONFIGS = "key_preview_configs";
    private static final String PROMOTION_SETTINGS = "key_promotion_settings";
    private static final String PROTECT_LIST = "com.vivo.rms.policy.PolicyManager.protectlist";
    private static final String PROXY_BROADCAST_CONFIGS = "key_broadcast_configs";
    private static final String PROXY_CONFIGS = "key_bdproxy_configs";
    private static final String QF_SERVER_VERSION = "qf_server_version";
    private static final String REFRESH_RATE_ADJUSTER_SETTINGS = "key_refresh_rate_adjuster_settings";
    private static final String RESTORE_OOM_LEVELS = "restore_oom_levels";
    private static final int SERVER_VERSION_CODE_FOR_HPROF = 1;
    private static final int SERVER_VERSION_FOR_ACTIVITY_RECOVER = 10;
    private static final int SERVER_VERSION_FOR_BG_ADJ_ADJUSTER = 10;
    private static final String SET_ACTIVITY_SESSION_DURATION = "set_activity_duration";
    private static final String SET_KEEP_QUIET_TYPE = "set_keep_quiet_type";
    private static final String UPDATE_FCM_POLICY = "update_fcm_policy";
    private static final String UPDATE_OOM_LEVELS = "update_oom_levels";
    private static final int VERSION_CODE_FOR_MEMORY_DATA = 1;
    private static final String VIVO_BINDER_PROXY = "vivo_binder_proxy";
    private static final String VSPA_FLAGS_LIST = "vspa_flags_list";
    private static final String WEIXIN_SCAN_OPT = "weixin_scan_opt";

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:102:0x018d  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static boolean setBundle(java.lang.String r11, android.os.Bundle r12) {
        /*
            Method dump skipped, instructions count: 1016
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.rms.Config.setBundle(java.lang.String, android.os.Bundle):boolean");
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:34:0x006c  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static android.os.Bundle getBundle(java.lang.String r8) {
        /*
            r0 = 0
            if (r8 == 0) goto Ld2
            int r1 = r8.length()
            if (r1 > 0) goto Lb
            goto Ld2
        Lb:
            int r1 = r8.hashCode()
            r2 = 0
            java.lang.String r3 = "oom_preload_get_list"
            java.lang.String r4 = "is_preload_supported_version2"
            r5 = 1
            switch(r1) {
                case -2116989929: goto L61;
                case 960438518: goto L59;
                case 1427274959: goto L51;
                case 1610700045: goto L46;
                case 1764745581: goto L3c;
                case 2000921626: goto L31;
                case 2057043905: goto L26;
                case 2069287750: goto L1b;
                default: goto L1a;
            }
        L1a:
            goto L6c
        L1b:
            java.lang.String r1 = "qf_server_version"
            boolean r1 = r8.equals(r1)
            if (r1 == 0) goto L1a
            r1 = 3
            goto L6d
        L26:
            java.lang.String r1 = "memory_data_version"
            boolean r1 = r8.equals(r1)
            if (r1 == 0) goto L1a
            r1 = 6
            goto L6d
        L31:
            java.lang.String r1 = "hprof_server_version"
            boolean r1 = r8.equals(r1)
            if (r1 == 0) goto L1a
            r1 = 4
            goto L6d
        L3c:
            java.lang.String r1 = "bg_adj_adjuster_server_version"
            boolean r1 = r8.equals(r1)
            if (r1 == 0) goto L1a
            r1 = 7
            goto L6d
        L46:
            java.lang.String r1 = "is_in_kernel_lmk"
            boolean r1 = r8.equals(r1)
            if (r1 == 0) goto L1a
            r1 = 2
            goto L6d
        L51:
            boolean r1 = r8.equals(r3)
            if (r1 == 0) goto L1a
            r1 = r5
            goto L6d
        L59:
            boolean r1 = r8.equals(r4)
            if (r1 == 0) goto L1a
            r1 = r2
            goto L6d
        L61:
            java.lang.String r1 = "recover_server_version"
            boolean r1 = r8.equals(r1)
            if (r1 == 0) goto L1a
            r1 = 5
            goto L6d
        L6c:
            r1 = -1
        L6d:
            r6 = 10
            java.lang.String r7 = "version"
            switch(r1) {
                case 0: goto Lc9;
                case 1: goto Lb3;
                case 2: goto La3;
                case 3: goto L9a;
                case 4: goto L91;
                case 5: goto L88;
                case 6: goto L7f;
                case 7: goto L76;
                default: goto L75;
            }
        L75:
            return r0
        L76:
            android.os.Bundle r0 = new android.os.Bundle
            r0.<init>()
            r0.putInt(r7, r6)
            return r0
        L7f:
            android.os.Bundle r0 = new android.os.Bundle
            r0.<init>()
            r0.putInt(r7, r5)
            return r0
        L88:
            android.os.Bundle r0 = new android.os.Bundle
            r0.<init>()
            r0.putInt(r7, r6)
            return r0
        L91:
            android.os.Bundle r0 = new android.os.Bundle
            r0.<init>()
            r0.putInt(r7, r5)
            return r0
        L9a:
            android.os.Bundle r0 = new android.os.Bundle
            r0.<init>()
            r0.putInt(r7, r2)
            return r0
        La3:
            android.os.Bundle r0 = new android.os.Bundle
            r0.<init>()
            java.lang.String r1 = "ret"
            boolean r2 = isInKernelLmk()
            r0.putBoolean(r1, r2)
            return r0
        Lb3:
            java.util.ArrayList r1 = com.vivo.services.rms.appmng.namelist.OomPreloadList.getList()
            if (r1 == 0) goto Lc8
            int r2 = r1.size()
            if (r2 <= 0) goto Lc8
            android.os.Bundle r0 = new android.os.Bundle
            r0.<init>()
            r0.putStringArrayList(r3, r1)
            return r0
        Lc8:
            return r0
        Lc9:
            android.os.Bundle r0 = new android.os.Bundle
            r0.<init>()
            r0.putBoolean(r4, r5)
            return r0
        Ld2:
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.rms.Config.getBundle(java.lang.String):android.os.Bundle");
    }

    public static void onSystemReady() {
        OomProtectList.restore();
        OomStaticList.restore();
        OomPreviousList.restore();
        OomPreviousList.restoreExcludedList();
        OomCommonList.restore();
    }

    public static void setRmsEnable(boolean enable) {
        RMAms.getInstance().setRmsEnable(enable);
        if (!enable) {
            SysFsModifier.restore();
            OomManager.getInstance().reset();
            OomProtectList.restore();
            OomStaticList.restore();
            OomPreviousList.restore();
            OomPreviousList.restoreExcludedList();
            OomCommonList.restore();
        }
    }

    private static boolean isInKernelLmk() {
        File file = new File(LMK_PARA_MINFREE_PATH);
        try {
            if (file.exists()) {
                return file.isFile();
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }
}
