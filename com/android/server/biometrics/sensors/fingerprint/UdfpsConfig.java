package com.android.server.biometrics.sensors.fingerprint;

import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.SparseIntArray;
import com.vivo.fingerprint.Slog;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.json.JSONException;

/* loaded from: classes.dex */
public final class UdfpsConfig {
    private static final String CONF_PATH = "/system/etc/fp_config.conf";
    private static final String KEY_ANTIFAKE = "antifake";
    private static final String KEY_BACKLIGHT_MAP = "bl_mapping";
    private static final String KEY_COLOR = "color";
    private static final String KEY_DISPLAY_ID = "display_id";
    private static final String KEY_SHOOTER = "shooter";
    private static final String KEY_SIZE = "size";
    private static final String KIND_UD = "ud";
    private static final String MODULE_ERROR = "xxxx";
    static final String TAG = "UdfpsConfig";
    final List<ConfigInfo> mInfos = new ArrayList();
    private static final String KEY_PROJECT = "project";
    private static final String KEY_MODULE = "module";
    private static final String KEY_KIND = "kind";
    private static final String KEY_MATCH = "match";
    private static final String KEY_CENTER = "center";
    private static final String[] MANDATORY_KEY_LIST = {KEY_PROJECT, KEY_MODULE, KEY_KIND, KEY_MATCH, "size", KEY_CENTER};
    private static final String VAL_EQUAL = "equal";
    private static final String VAL_START = "start";
    private static final String[] SUPPORTED_MATCH = {VAL_EQUAL, VAL_START};
    private static String sActualModule = "";

    private UdfpsConfig() {
    }

    private boolean init() throws JSONException {
        if (this.mInfos != null && this.mInfos.size() > 0) {
            this.mInfos.clear();
        }
        parseConf(CONF_PATH);
        if (this.mInfos == null || this.mInfos.size() <= 0) {
            return false;
        }
        debug("sensor " + Arrays.toString(this.mInfos.toArray()), new Object[0]);
        return true;
    }

    public static UdfpsConfig get(String module) {
        sActualModule = module;
        UdfpsConfig config = new UdfpsConfig();
        if (!config.init()) {
            Slog.error(TAG, "load config failed!");
            return null;
        }
        return config;
    }

    public int size() {
        if (this.mInfos == null || this.mInfos.size() <= 0) {
            return 0;
        }
        return this.mInfos.size();
    }

    public ConfigInfo getConfig(int displayId) {
        for (ConfigInfo info : this.mInfos) {
            if (info.mDisplayId == displayId) {
                return info;
            }
        }
        return null;
    }

    public ConfigInfo getConfig() {
        return getConfig(0);
    }

    public int[] getDisplayIds() {
        SparseIntArray ids = new SparseIntArray(1);
        for (ConfigInfo info : this.mInfos) {
            ids.put(info.mDisplayId, info.mDisplayId);
        }
        return ids.copyKeys();
    }

    public boolean isInitSuccess() {
        if (isModuleValid(sActualModule) && size() > 0) {
            return true;
        }
        return false;
    }

    public static boolean isModuleValid(String module) {
        if (TextUtils.isEmpty(module) || TextUtils.equals(MODULE_ERROR, module)) {
            return false;
        }
        return true;
    }

    /* JADX WARN: Code restructure failed: missing block: B:131:0x043d, code lost:
    
        r0 = e;
     */
    /* JADX WARN: Code restructure failed: missing block: B:132:0x043e, code lost:
    
        r39 = r6;
     */
    /* JADX WARN: Code restructure failed: missing block: B:32:0x009f, code lost:
    
        r13 = "parseConf missing key: " + r16;
     */
    /* JADX WARN: Code restructure failed: missing block: B:33:0x00b5, code lost:
    
        r16 = r7;
     */
    /* JADX WARN: Code restructure failed: missing block: B:34:0x00b8, code lost:
    
        debug(r13, new java.lang.Object[0]);
        r12 = true;
     */
    /* JADX WARN: Removed duplicated region for block: B:112:0x039e A[Catch: JSONException -> 0x043b, TryCatch #3 {JSONException -> 0x043b, blocks: (B:127:0x041e, B:97:0x02f5, B:98:0x031e, B:125:0x0407, B:102:0x0342, B:104:0x0349, B:106:0x035a, B:110:0x0397, B:112:0x039e, B:113:0x03a3, B:115:0x03aa, B:116:0x03af, B:118:0x03b6, B:119:0x03bc, B:121:0x03c4, B:123:0x03cf), top: B:144:0x041e }] */
    /* JADX WARN: Removed duplicated region for block: B:115:0x03aa A[Catch: JSONException -> 0x043b, TryCatch #3 {JSONException -> 0x043b, blocks: (B:127:0x041e, B:97:0x02f5, B:98:0x031e, B:125:0x0407, B:102:0x0342, B:104:0x0349, B:106:0x035a, B:110:0x0397, B:112:0x039e, B:113:0x03a3, B:115:0x03aa, B:116:0x03af, B:118:0x03b6, B:119:0x03bc, B:121:0x03c4, B:123:0x03cf), top: B:144:0x041e }] */
    /* JADX WARN: Removed duplicated region for block: B:118:0x03b6 A[Catch: JSONException -> 0x043b, TryCatch #3 {JSONException -> 0x043b, blocks: (B:127:0x041e, B:97:0x02f5, B:98:0x031e, B:125:0x0407, B:102:0x0342, B:104:0x0349, B:106:0x035a, B:110:0x0397, B:112:0x039e, B:113:0x03a3, B:115:0x03aa, B:116:0x03af, B:118:0x03b6, B:119:0x03bc, B:121:0x03c4, B:123:0x03cf), top: B:144:0x041e }] */
    /* JADX WARN: Removed duplicated region for block: B:121:0x03c4 A[Catch: JSONException -> 0x043b, TryCatch #3 {JSONException -> 0x043b, blocks: (B:127:0x041e, B:97:0x02f5, B:98:0x031e, B:125:0x0407, B:102:0x0342, B:104:0x0349, B:106:0x035a, B:110:0x0397, B:112:0x039e, B:113:0x03a3, B:115:0x03aa, B:116:0x03af, B:118:0x03b6, B:119:0x03bc, B:121:0x03c4, B:123:0x03cf), top: B:144:0x041e }] */
    /* JADX WARN: Removed duplicated region for block: B:122:0x03cd  */
    /* JADX WARN: Removed duplicated region for block: B:140:0x0048 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:14:0x003f  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void parseConf(java.lang.String r48) throws org.json.JSONException {
        /*
            Method dump skipped, instructions count: 1109
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.biometrics.sensors.fingerprint.UdfpsConfig.parseConf(java.lang.String):void");
    }

    private static void debug(String format, Object... args) {
        Slog.debug(TAG, String.format(format, args));
    }

    private static void error(String format, Object... args) {
        Slog.error(TAG, String.format(format, args));
    }

    static final class ConfigInfo {
        private final int mAntiFake;
        private final int mBackLightMapping;
        private final Dimension mCenterX;
        private final Dimension mCenterY;
        private final int mColor;
        private final int mDisplayId;
        private final Dimension mHeight;
        private final int mIlluminator;
        private final String mMatch;
        private final String mModule;
        private ArrayList<String> mProjectList;
        private final String mStrKind;
        private final Dimension mWidth;

        ConfigInfo(String[] projects, String module, String kind, String match, Dimension width, Dimension height, Dimension centerX, Dimension centerY, int color, int illuminator, int antiFake, int backLightMapping, int displayId) {
            this.mProjectList = new ArrayList<>(projects.length);
            this.mProjectList.addAll(Arrays.asList(projects));
            this.mModule = module;
            this.mStrKind = kind;
            this.mMatch = match;
            this.mWidth = width;
            this.mHeight = height;
            this.mCenterX = centerX;
            this.mCenterY = centerY;
            this.mColor = color;
            this.mIlluminator = illuminator;
            this.mAntiFake = antiFake;
            this.mBackLightMapping = backLightMapping;
            this.mDisplayId = displayId;
        }

        public float getWidthRatio(DisplayMetrics dm) {
            return this.mWidth.getWidthRatio(dm);
        }

        public float getHeightRatio(DisplayMetrics dm) {
            return this.mHeight.getHeightRatio(dm);
        }

        public int getWidth(DisplayMetrics dm) {
            return Math.round(this.mWidth.getWidthPixels(dm));
        }

        public int getHeight(DisplayMetrics dm) {
            return Math.round(this.mHeight.getHeightPixels(dm));
        }

        public float getCenterXRatio(DisplayMetrics dm) {
            return this.mCenterX.getWidthRatio(dm);
        }

        public float getCenterYRatio(DisplayMetrics dm) {
            return this.mCenterY.getHeightRatio(dm);
        }

        public int getCenterX(DisplayMetrics dm) {
            return Math.round(this.mCenterX.getWidthPixels(dm));
        }

        public int getCenterY(DisplayMetrics dm) {
            return Math.round(this.mCenterY.getHeightPixels(dm));
        }

        public int getIlluminator() {
            return this.mIlluminator;
        }

        public int getAntiFake() {
            return this.mAntiFake;
        }

        public int getBackLightMapping() {
            return this.mBackLightMapping;
        }

        public String toString() {
            return String.format(Locale.ENGLISH, "module:%s, center(%s,%s), size(%s,%s), illuminator(%d), antifake(%d)", this.mModule, this.mCenterX, this.mCenterY, this.mWidth, this.mHeight, Integer.valueOf(this.mIlluminator), Integer.valueOf(this.mAntiFake));
        }
    }
}
