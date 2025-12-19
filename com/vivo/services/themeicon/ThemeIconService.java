package com.vivo.services.themeicon;

import android.R;
import android.app.ActivityManager;
import android.app.UserSwitchObserver;
import android.app.WallpaperManager;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.ParcelFileDescriptor;
import android.os.RemoteCallbackList;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.FtDeviceInfo;
import android.util.SparseArray;
import android.widget.IVigourTierConfig;
import com.android.server.am.firewall.VivoJumpPromptController;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoDragDropReport;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.internal.R;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import org.json.JSONException;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.StringList;
import vivo.app.themeicon.IIconColorChangeCallback;
import vivo.app.themeicon.ISystemColorChangeCallback;
import vivo.app.themeicon.ISystemColorChangeExtCallback;
import vivo.app.themeicon.ISystemColorWheelChangeCallback;
import vivo.app.themeicon.ISystemFilletChangeCallback;
import vivo.app.themeicon.ISystemFontSizeChangeCallback;
import vivo.app.themeicon.ISystemShadowChangeCallback;
import vivo.app.themeicon.IThemeIconManager;
import vivo.app.vgc.AbsVivoVgcManager;
import vivo.content.res.VivoGlobalThemeManager;
import vivo.util.VSlog;
import vivo.util.VgcUtil;

/* loaded from: classes.dex */
public class ThemeIconService extends IThemeIconManager.Stub {
    private static final String AAR_RES = "aarRes";
    private static final int BIT_THEME_CUSTOM_FILLET = 56;
    private static final int BIT_THEME_CUSTOM_MODE = 48;
    private static final int BIT_THEME_CUSTOM_PRIMARY_COLOR = 0;
    private static final int BIT_THEME_CUSTOM_SECONDARY_COLOR = 24;
    private static final int BLACK_COLOR = -16777216;
    private static final String BUNDLE_PRE_RES_ID = "id";
    private static final String BUNDLE_PRE_RES_NAME = "name";
    private static final String CURRENT_DESKTOP_TYPE = "current_desktop_type";
    private static final String DB_NIGHT_MODE = "vivo_nightmode_used";
    private static final String DB_THEME_CONFIG_ICON_RADIUS = "explore_theme_icons_radius_style";
    private static final String DB_THEME_CONFIG_ICON_SIZE = "deform_icons_size_explore";
    private static final String DB_THEME_CONFIG_ICON_STYLE = "theme_icons_style_explore";
    private static final String DB_THEME_CUSTOMIZATION_PRE_OVERLAY_PACKAGES = "theme_customization_pre_overlay_packages";
    private static final String DB_THEME_CUSTOM_BACK_COLOR = "theme_custom_back_color";
    private static final String DB_THEME_CUSTOM_FILLET = "theme_custom_fillet";
    private static final String DB_THEME_CUSTOM_FILLET_LEVEL = "theme_custom_fillet_level";
    private static final String DB_THEME_CUSTOM_FONT_SIZE = "theme_custom_font_size";
    private static final String DB_THEME_CUSTOM_FORE_COLOR = "theme_custom_fore_color";
    private static final String DB_THEME_CUSTOM_ICON_COLOR_MODE = "theme_custom_icon_color_mode";
    private static final String DB_THEME_CUSTOM_ICON_COLOR_PRE_MODE = "theme_custom_icon_pre_color_mode";
    private static final String DB_THEME_CUSTOM_IS_BACK_COLOR_BRIGHT = "theme_custom_is_back_color_bright";
    private static final String DB_THEME_CUSTOM_IS_MONO_STYLE = "theme_custom_is_mono_style";
    private static final String DB_THEME_CUSTOM_MAIN_COLOR = "theme_custom_main_color";
    private static final String DB_THEME_CUSTOM_PRIMARY_COLOR = "theme_custom_primary_color";
    private static final String DB_THEME_CUSTOM_SECONDARY_COLOR = "theme_custom_secondary_color";
    private static final String DB_THEME_CUSTOM_SHADOW = "theme_custom_shadow";
    private static final String DB_THEME_CUSTOM_SYSTEM_COLOR_MODE = "theme_custom_system_color_mode";
    private static final String DB_THEME_CUSTOM_SYSTEM_COLOR_PRE_MODE = "theme_custom_system_color_pre_mode";
    private static final String DB_Theme_Icons_Radius_Explore = "theme_icons_radius_explore";
    private static final String DB_Theme_Icons_Size_Explore = "theme_icons_size_explore";
    private static final String DB_VIVO_NIGHT_MODE_MY_THEME_STYLE = "vivo_night_mode_my_theme_style";
    private static final String DB_VIVO_UPDATE_MY_WHEN_NIGHTMODE = "vivo_update_my_when_nightmode";
    private static final String DEFAULT_CONFIG_THEME_CONFIG_FILE = "/content/config.xml";
    private static final String DEFAULT_CONFIG_THEME_PATH_SYSTEM = "/system/etc/theme";
    private static final String DEFAULT_CONFIG_THEME_PATH_VGC = "theme_dir_path";
    private static final int DEFAULT_DESKTOP_TYPE = 0;
    private static final int DEFAULT_EXPLORE_STYLE = 1;
    private static final int DEFAULT_STYLE = 1;
    private static final int EXPLORE_DESKTOP_TYPE = 1;
    private static final int FLAG_EXTRACT_LOW_VALID_COLOR = -1;
    private static final long FLAG_THEME_CUSTOM_FILLET = -72057594037927936L;
    private static final long FLAG_THEME_CUSTOM_MODE = 71776119061217280L;
    private static final long FLAG_THEME_CUSTOM_PRIMARY_COLOR = 16777215;
    private static final long FLAG_THEME_CUSTOM_SECONDAR_COLOR = 281474959933440L;
    private static final int GREY_COLOR = -6710887;
    private static final int ICON_COLOR_MODE_CUSTOM = 2;
    private static final int ICON_COLOR_MODE_OFF = 0;
    private static final int ICON_COLOR_MODE_PICK_FROM_WALLPAPER = 1;
    private static final String ICON_PATH_FLAG = "launcher/icon_mask.png";
    private static final int ICON_STYLE_EXQUISITE_AND_RECTANGLE = 1;
    private static final int ICON_STYLE_EXQUISITE_AND_SHAPE = 3;
    private static final int ICON_STYLE_MINIMALISM_AND_RECTANGLE = 5;
    private static final int ICON_STYLE_MINIMALISM_AND_SHAPE = 6;
    private static final int ICON_STYLE_SIMPLE_AND_RECTANGLE = 2;
    private static final int ICON_STYLE_SIMPLE_AND_SHAPE = 4;
    private static final boolean IS_TABLET_DEVICE;
    private static final int MASK_TYPE_0 = 0;
    private static final int MASK_TYPE_1 = 1;
    private static final int MASK_TYPE_2 = 2;
    private static final int MASK_TYPE_UNKNOWN = -1;
    private static final String MY_COLOR_SOURCE_PRESET = "preset";
    private static final int MY_DEFAULT_COLOR = -11109128;
    private static final int MY_DEFAULT_COLOR_INDEX = -1;
    private static final int MY_GOOGLE_BLUE_COLOR = -14979341;
    private static final int MY_INVALID_COLOR_BOTH = -1;
    private static final String MY_KEY_ACCENT_COLOR = "android.theme.customization.accent_color";
    private static final String MY_KEY_APPLIED_TIMESTAMP = "_applied_timestamp";
    private static final String MY_KEY_COLOR_BOTH = "android.theme.customization.color_both";
    private static final String MY_KEY_COLOR_INDEX = "android.theme.customization.color_index";
    private static final String MY_KEY_COLOR_SOURCE = "android.theme.customization.color_source";
    private static final String MY_KEY_OVERLAY_ENABLE = "material_you_overlay_enable";
    private static final String MY_KEY_SYSTEM_PALETTE = "android.theme.customization.system_palette";
    private static final String MY_KEY_THEME_STYLE = "android.theme.customization.theme_style";
    private static final int MY_SYSTEMUI_COLOR_INDEX = -2;
    private static final String MY_THEME_SPRITZ = "SPRITZ";
    private static final String MY_THEME_STYLE_TONAL_SPOT = "TONAL_SPOT";
    private static final String STR_LIST_MASK_TOAST = "toast_mask";
    private static final String STR_LIST_MASK_TYPE_0 = "theme_icon_mask_type_0";
    private static final String STR_LIST_MASK_TYPE_1 = "theme_icon_mask_type_1";
    private static final String STR_LIST_MASK_TYPE_2 = "theme_icon_mask_type_2";
    private static final String STR_THEME_CUSTOM_FILLET = "theme_custom_fillet";
    private static final String STR_THEME_CUSTOM_FONT_SIZE = "theme_custom_font_size";
    private static final String STR_THEME_CUSTOM_NEUTRAL_COLOR = "theme_custom_neutral_color";
    private static final String STR_THEME_CUSTOM_PRIMARY_COLOR = "theme_custom_primary_color";
    private static final String STR_THEME_CUSTOM_REFERENCE_TABLE = "data/bbkcore/theme_custom_reference_table_1.0.xml";
    private static final String STR_THEME_CUSTOM_SECONDARY_COLOR = "theme_custom_secondary_color";
    private static final String STR_THEME_CUSTOM_SHADOW = "theme_custom_shadow";
    private static final String STR_THEME_ICON_FILE = "data/bbkcore/theme_icon_list_1.0.xml";
    private static final String STR_TOAST_FILE = "data/bbkcore/toast_list.xml";
    private static final int SYSTEM_COLOR_MODE_CUSTOM = 2;
    private static final int SYSTEM_COLOR_MODE_MY_COLORSCHEME = 3;
    private static final int SYSTEM_COLOR_MODE_OFF = 0;
    private static final int SYSTEM_COLOR_MODE_PICK_FROM_WALLPAPER = 1;
    private static final String TAG_XML_ATTR = "attr";
    private static final String TAG_XML_ATTRIBUTE_ID = "id";
    private static final String TAG_XML_COLOR = "color";
    private static final String TAG_XML_COLOR_ID = "colorId";
    private static final String TAG_XML_COLOR_VALUE = "colorValue";
    private static final String TAG_XML_CORNER_LEVEL = "cornerLevel";
    private static final String TAG_XML_CORNER_LEVEL_CONFIG = "cornerLevelConfig";
    private static final String TAG_XML_CORNER_VALUE = "cornerValue";
    private static final String TAG_XML_CRONER_ITEM = "cornerItem";
    private static final String TAG_XML_DEFAULT_CONFIG = "defaultConfig";
    private static final String TAG_XML_ICON_COLOR = "iconColor";
    private static final String TAG_XML_ICON_CONFIG = "iconConfig";
    private static final String TAG_XML_ICON_RADIUS = "iconRadius";
    private static final String TAG_XML_ICON_SIZE = "iconSize";
    private static final String TAG_XML_ICON_STYLE = "iconStyle";
    private static final String TAG_XML_ITEM = "item";
    private static final String TAG_XML_NAME_SPACE = "http://schemas.android.com/apk/res/com.vivo.moodcube";
    private static final String TAG_XML_SIZE = "size";
    private static final String TAG_XML_SYSTEM_CONFIG = "systemConfig";
    private static final String TAG_XML_SYSTEM_STYLE = "systemStyle";
    private static final String THEME_DIR_PATH = "theme_dir_path";
    private static final String THEME_ICONS_STYLE = "theme_icons_style";
    private static final String THEME_ICONS_STYLE_EXPLORE = "theme_icons_style_explore";
    private static final String THEME_PATH_FLAG = "compatMix";
    private static final String TYPE_COLOR = "color";
    private static final String TYPE_DIMEN = "dimen";
    private static final String TYPE_ICON_COLOR_LOCAL = "local_color";
    private static final String TYPE_ICON_COLOR_SYSTEM = "color";
    private static final String TYPE_SYSTEM_COLOR_COLORFUL = "colorful_color";
    private static final String TYPE_SYSTEM_COLOR_PRESET = "preset_color_";
    private static final String TYPE_SYSTEM_COLOR_SYSTEM = "system_color_";
    private static final String TYPE_SYSTEM_COLOR_WALLPAPER = "wallpaper_color";
    private static final int TYPE_THEME_CORNER_LEVEL_CONFIG = 3;
    private static final int TYPE_THEME_DEFAULT_CONFIG = 0;
    private static final int TYPE_THEME_ICON_CONFIG = 2;
    private static final int TYPE_THEME_SYSTEM_CONFIG = 1;
    private static final int USER_SWITCH_COMPLETE_MSG = 10;
    private static final int VIVO_BLACK_COLOR = -12304834;
    private static final HashSet<String> mAarPackageSet;
    private static HashMap<String, Integer> mCombinedIconStyleValue;
    private static float mFirstOsVersion;
    private static final float mRomVersion;
    private final boolean DEBUG_GLOBAL_THEME;
    private final boolean DEBUG_THEME_CUSTOM;
    private ConfigurationObserver MaskTypeObserver0;
    private ConfigurationObserver MaskTypeObserver1;
    private ConfigurationObserver MaskTypeObserver2;
    private boolean firstOsIsFosProject;
    private boolean isOs4_0;
    private boolean isSupportThemeCustom;
    private boolean isUpgradeOs4_0;
    private boolean isUpgradeRom12To13Project;
    private boolean isUpgradeVos4Project;
    private boolean isUpgradefos15Project;
    private AbsConfigurationManager mConfigurationManager;
    private ContentResolver mContentResolver;
    private Context mContext;
    private Handler mHandler;
    private HandlerThread mHandlerThread;
    private final SparseArray<RemoteCallbackList<IIconColorChangeCallback>> mIconColorListeners;
    private final Object mIconColorLock;
    private boolean mIsUpdateFromOS2p3Frist;
    private Configuration mLastConfiguration;
    private List<String> mMaskToastList;
    private ConfigurationObserver mMaskToastObserver;
    private List<String> mMaskTypeList0;
    private List<String> mMaskTypeList1;
    private List<String> mMaskTypeList2;
    private String mMaterialYouColorSource;
    private String mMaterialYouJsonStr;
    private String mNightModeMyThemeStyle;
    private PackageManager mPackageManager;
    private PickColorForIconParam mPickColorForIconParam;
    private PickColorForSystemParam mPickColorForSystemParam;
    private String mPreMaterialYouJsonStr;
    private Resources mResources;
    private StringList mStringListMaskToast;
    private StringList mStringListMaskType0;
    private StringList mStringListMaskType1;
    private StringList mStringListMaskType2;
    private StringList mStringListThemeCustomFillet;
    private StringList mStringListThemeCustomFontSize;
    private StringList mStringListThemeCustomPrimaryColor;
    private StringList mStringListThemeCustomSecondaryColor;
    private StringList mStringListThemeCustomShadow;
    private final SparseArray<RemoteCallbackList<ISystemColorChangeExtCallback>> mSystemColorExtListeners;
    private final Object mSystemColorExtLock;
    private final SparseArray<RemoteCallbackList<ISystemColorChangeCallback>> mSystemColorListeners;
    private final Object mSystemColorLock;
    private SystemColorShadesParam mSystemColorShadesParam;
    private final SparseArray<RemoteCallbackList<ISystemColorWheelChangeCallback>> mSystemColorWheelListeners;
    private final Object mSystemColorWheelLock;
    private final SparseArray<RemoteCallbackList<ISystemFilletChangeCallback>> mSystemFilletListeners;
    private final Object mSystemFilletLock;
    private final RemoteCallbackList<ISystemFontSizeChangeCallback> mSystemFontSizeListener;
    private final Object mSystemFontSizeLock;
    private final RemoteCallbackList<ISystemShadowChangeCallback> mSystemShadowListener;
    private final Object mSystemShadowLock;
    private String mThemeConfigCornerLevelStr;
    private ArrayMap<String, String> mThemeConfigCornerlLevelMap;
    private String mThemeConfigIconColorAttrStr;
    private String mThemeConfigIconColorIdStr;
    private ArrayMap<String, ArrayList<String>> mThemeConfigIconColorMap;
    private String mThemeConfigIconColorValueStr;
    private int mThemeConfigIconRadius;
    private String mThemeConfigIconRadiusStr;
    private int mThemeConfigIconSize;
    private String mThemeConfigIconSizeStr;
    private String mThemeConfigIconStyleStr;
    private int mThemeConfigIconstyle;
    private String mThemeConfigSystemColorIdStr;
    private ArrayMap<String, String> mThemeConfigSystemColorMap;
    private String mThemeConfigSystemColorValueStr;
    private HashMap<String, HashMap<String, ArrayList<String>>> mThemeCustomAppResNameMap;
    private int mThemeCustomBackColor;
    private int[] mThemeCustomColorWheel;
    private int mThemeCustomFillet;
    private int mThemeCustomFilletLevel;
    private List<String> mThemeCustomFilletList;
    private int mThemeCustomFontSize;
    private List<String> mThemeCustomFontSizeList;
    private int mThemeCustomForeColor;
    private int mThemeCustomIconColorMode;
    private int mThemeCustomIconColorPreMode;
    private boolean mThemeCustomIsBackColorBright;
    private boolean mThemeCustomIsMonoStyle;
    private int mThemeCustomMainColor;
    private int mThemeCustomPrimaryColor;
    private List<String> mThemeCustomPrimaryColorList;
    private int mThemeCustomSecondaryColor;
    private List<String> mThemeCustomSecondaryColorList;
    private int mThemeCustomShadow;
    private List<String> mThemeCustomShadowList;
    private HashMap<String, ArrayList<Integer>> mThemeCustomSysResIdMap;
    private int mThemeCustomSystemColorMode;
    private int mThemeCustomSystemColorPreMode;
    private int mThemeCustomUserId;
    private boolean mThemeCustomisNight;
    UserSwitchObserver mThemeIconUserSwitchObserver;
    private boolean mUpdateMYWhenNightMode;
    private int mUserId;
    private VivoFrameworkFactory mVivoFrameworkFactory;
    private int preDensity;
    private ConfigurationObserver themeCustomFilletObserver;
    private ConfigurationObserver themeCustomFontSizeObserver;
    private ConfigurationObserver themeCustomPrimaryColorObserver;
    private ConfigurationObserver themeCustomSecondaryColorObserver;
    private ConfigurationObserver themeCustomShadowObserver;
    private static String defaultThemePath = "/system/etc/theme/";
    private static String oemThemePath = "/oem/etc/theme/";
    private static String onlineThemePath = "/data/bbkcore/theme/";
    private static String updateProjectThemePath = "/system/etc/custom/localtheme/";
    private static int mThemeStyle = -1;
    private static int mDesktopType = -1;
    private static boolean mIsOverSeas = FtBuild.isOverSeas();
    private static String mOsName = null;
    private static final String TAG_XML_STYLE = "style";
    private static String upgradeThemeFileFlag = TAG_XML_STYLE;
    private static final String mFirstOsVersionStr = FtBuild.getFirstOsVersion();
    private final String TAG = "ThemeIconService";
    private final boolean DEBUG = SystemProperties.getBoolean("persist.sys.debug.themeicon", false);
    private final boolean DEBUG_TOAST = SystemProperties.getBoolean("persist.sys.debug.toast", false);

    public static class PickColorForIconParam {
        public int backColor;
        public int foreColor;
        public int isBackColorBright;
        public int isMonoStyle;
        public int mainColor;
    }

    public static class PickColorForSystemParam {
        public int primaryColor;
        public int secondaryColor;
    }

    native long nativeGetSystemShadesByPrimaryColor(int i, SystemColorShadesParam systemColorShadesParam);

    native long nativePickColorForIcon(Bitmap bitmap, PickColorForIconParam pickColorForIconParam);

    native long nativePickColorForSystem(Bitmap bitmap, PickColorForSystemParam pickColorForSystemParam);

    static {
        mFirstOsVersion = mIsOverSeas ? 4.0f : 13.0f;
        mAarPackageSet = new HashSet<String>() { // from class: com.vivo.services.themeicon.ThemeIconService.1
            {
                add("com.vivo.widget.theme");
                add("com.vivo.widget.toolbar");
                add("com.vivo.widget.common");
            }
        };
        mCombinedIconStyleValue = new HashMap<>();
        mCombinedIconStyleValue.put(VivoJumpPromptController.DeepLinkCheckStatus.REASON_NO_CERT, 4);
        mCombinedIconStyleValue.put(VivoJumpPromptController.DeepLinkCheckStatus.REASON_CERT_ERROR, 2);
        mCombinedIconStyleValue.put("12", 2);
        mCombinedIconStyleValue.put(VivoJumpPromptController.DeepLinkCheckStatus.REASON_TIME_OUT, 3);
        mCombinedIconStyleValue.put(VivoJumpPromptController.DeepLinkCheckStatus.REASON_DEVICE_ID_ERROR, 1);
        mCombinedIconStyleValue.put("22", 1);
        mCombinedIconStyleValue.put("00", 6);
        mCombinedIconStyleValue.put("01", 5);
        mCombinedIconStyleValue.put("02", 5);
        IS_TABLET_DEVICE = "tablet".equalsIgnoreCase(FtDeviceInfo.getDeviceType());
        mRomVersion = FtBuild.getRomVersion();
    }

    private static int getCombinedIconStyle(int iconStyle, int iconShape) {
        String combinedIconStyleKey = String.valueOf(iconStyle) + String.valueOf(iconShape);
        return mCombinedIconStyleValue.get(combinedIconStyleKey).intValue();
    }

    public ThemeIconService(Context context) {
        this.DEBUG_THEME_CUSTOM = this.DEBUG || SystemProperties.getBoolean("persist.sys.debug.themeCustom", false);
        this.DEBUG_GLOBAL_THEME = IVigourTierConfig.RESOURCES_DEBUG && "yes".equals(SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL));
        this.mContext = null;
        this.mContentResolver = null;
        this.mResources = null;
        this.mHandler = null;
        this.mHandlerThread = new HandlerThread("ThemeIconService");
        this.mVivoFrameworkFactory = null;
        this.mConfigurationManager = null;
        this.mStringListMaskType0 = null;
        this.mStringListMaskType1 = null;
        this.mStringListMaskType2 = null;
        this.mMaskTypeList0 = null;
        this.mMaskTypeList1 = null;
        this.mMaskTypeList2 = null;
        this.mStringListMaskToast = null;
        this.mMaskToastList = null;
        this.mUserId = 0;
        this.isSupportThemeCustom = false;
        this.firstOsIsFosProject = false;
        this.isUpgradeRom12To13Project = false;
        this.isUpgradeOs4_0 = false;
        this.isUpgradeVos4Project = false;
        this.isUpgradefos15Project = false;
        this.mThemeCustomPrimaryColor = -1;
        this.mThemeCustomSecondaryColor = -1;
        this.mThemeCustomFillet = -1;
        this.mThemeCustomFilletLevel = -1;
        this.mThemeCustomShadow = -1;
        this.mThemeCustomFontSize = -1;
        this.mThemeCustomBackColor = -1;
        this.mThemeCustomForeColor = -1;
        this.mThemeCustomMainColor = -1;
        this.mThemeCustomIsBackColorBright = false;
        this.mThemeCustomIsMonoStyle = false;
        this.mThemeCustomSystemColorMode = -1;
        this.mThemeCustomSystemColorPreMode = -1;
        this.mThemeCustomIconColorMode = -1;
        this.mThemeCustomIconColorPreMode = -1;
        this.mThemeCustomUserId = 0;
        this.mThemeCustomisNight = false;
        this.mStringListThemeCustomPrimaryColor = null;
        this.mStringListThemeCustomSecondaryColor = null;
        this.mStringListThemeCustomFillet = null;
        this.mStringListThemeCustomShadow = null;
        this.mStringListThemeCustomFontSize = null;
        this.mThemeCustomPrimaryColorList = null;
        this.mThemeCustomSysResIdMap = new HashMap<>();
        this.mThemeCustomAppResNameMap = new HashMap<>();
        this.mThemeCustomSecondaryColorList = null;
        this.mThemeCustomFilletList = null;
        this.mThemeCustomShadowList = null;
        this.mThemeCustomFontSizeList = null;
        this.mPickColorForIconParam = new PickColorForIconParam();
        this.mPickColorForSystemParam = new PickColorForSystemParam();
        this.mSystemColorShadesParam = new SystemColorShadesParam();
        this.mSystemColorLock = new Object();
        this.mSystemColorWheelLock = new Object();
        this.mSystemColorExtLock = new Object();
        this.mIconColorLock = new Object();
        this.mSystemFilletLock = new Object();
        this.mSystemShadowLock = new Object();
        this.mSystemFontSizeLock = new Object();
        this.mSystemColorListeners = new SparseArray<>();
        this.mSystemColorWheelListeners = new SparseArray<>();
        this.mSystemColorExtListeners = new SparseArray<>();
        this.mIconColorListeners = new SparseArray<>();
        this.mSystemFilletListeners = new SparseArray<>();
        this.mSystemShadowListener = new RemoteCallbackList<>();
        this.mSystemFontSizeListener = new RemoteCallbackList<>();
        this.mLastConfiguration = new Configuration();
        this.preDensity = this.mLastConfiguration.densityDpi;
        this.mPackageManager = null;
        this.mThemeConfigSystemColorIdStr = null;
        this.mThemeConfigSystemColorValueStr = null;
        this.mThemeConfigCornerLevelStr = null;
        this.mThemeConfigIconColorIdStr = null;
        this.mThemeConfigIconColorValueStr = null;
        this.mThemeConfigIconColorAttrStr = null;
        this.mThemeConfigIconSizeStr = null;
        this.mThemeConfigIconStyleStr = null;
        this.mThemeConfigIconRadiusStr = null;
        this.mThemeConfigSystemColorMap = new ArrayMap<>();
        this.mThemeConfigIconColorMap = new ArrayMap<>();
        this.mThemeConfigCornerlLevelMap = new ArrayMap<>();
        this.mThemeConfigIconSize = -1;
        this.mThemeConfigIconstyle = -1;
        this.mThemeConfigIconRadius = -1;
        this.mMaterialYouJsonStr = null;
        this.mPreMaterialYouJsonStr = null;
        this.mNightModeMyThemeStyle = null;
        this.mMaterialYouColorSource = MY_COLOR_SOURCE_PRESET;
        this.mUpdateMYWhenNightMode = false;
        this.mIsUpdateFromOS2p3Frist = false;
        this.isOs4_0 = false;
        this.mThemeCustomColorWheel = new int[15];
        this.MaskTypeObserver0 = new ConfigurationObserver() { // from class: com.vivo.services.themeicon.ThemeIconService.3
            public void onConfigChange(String file, String name) {
                if (ThemeIconService.this.mConfigurationManager != null) {
                    ThemeIconService.this.mStringListMaskType0 = ThemeIconService.this.mConfigurationManager.getStringList(ThemeIconService.STR_THEME_ICON_FILE, ThemeIconService.STR_LIST_MASK_TYPE_0);
                    if (ThemeIconService.this.mStringListMaskType0 != null) {
                        ThemeIconService.this.mMaskTypeList0 = ThemeIconService.this.mStringListMaskType0.getValues();
                    }
                    if (ThemeIconService.this.DEBUG) {
                        VSlog.i("ThemeIconService", "getMaskTypeStringList, mStringListMaskType0 = " + ThemeIconService.this.mStringListMaskType0);
                    }
                }
            }
        };
        this.MaskTypeObserver1 = new ConfigurationObserver() { // from class: com.vivo.services.themeicon.ThemeIconService.4
            public void onConfigChange(String file, String name) {
                if (ThemeIconService.this.mConfigurationManager != null) {
                    ThemeIconService.this.mStringListMaskType1 = ThemeIconService.this.mConfigurationManager.getStringList(ThemeIconService.STR_THEME_ICON_FILE, ThemeIconService.STR_LIST_MASK_TYPE_1);
                    if (ThemeIconService.this.mStringListMaskType1 != null) {
                        ThemeIconService.this.mMaskTypeList1 = ThemeIconService.this.mStringListMaskType1.getValues();
                    }
                    if (ThemeIconService.this.DEBUG) {
                        VSlog.i("ThemeIconService", "getMaskTypeStringList, mStringListMaskType1 = " + ThemeIconService.this.mStringListMaskType1);
                    }
                }
            }
        };
        this.MaskTypeObserver2 = new ConfigurationObserver() { // from class: com.vivo.services.themeicon.ThemeIconService.5
            public void onConfigChange(String file, String name) {
                if (ThemeIconService.this.mConfigurationManager != null) {
                    ThemeIconService.this.mStringListMaskType2 = ThemeIconService.this.mConfigurationManager.getStringList(ThemeIconService.STR_THEME_ICON_FILE, ThemeIconService.STR_LIST_MASK_TYPE_2);
                    if (ThemeIconService.this.mStringListMaskType2 != null) {
                        ThemeIconService.this.mMaskTypeList2 = ThemeIconService.this.mStringListMaskType2.getValues();
                    }
                    if (ThemeIconService.this.DEBUG) {
                        VSlog.i("ThemeIconService", "getMaskTypeStringList, mStringListMaskType2 = " + ThemeIconService.this.mStringListMaskType2);
                    }
                }
            }
        };
        this.mMaskToastObserver = new ConfigurationObserver() { // from class: com.vivo.services.themeicon.ThemeIconService.6
            public void onConfigChange(String file, String name) {
                if (ThemeIconService.this.mConfigurationManager != null) {
                    ThemeIconService.this.mStringListMaskToast = ThemeIconService.this.mConfigurationManager.getStringList(ThemeIconService.STR_TOAST_FILE, ThemeIconService.STR_LIST_MASK_TOAST);
                    if (ThemeIconService.this.mStringListMaskToast != null) {
                        ThemeIconService.this.mMaskToastList = ThemeIconService.this.mStringListMaskToast.getValues();
                    }
                    if (ThemeIconService.this.DEBUG_TOAST) {
                        VSlog.i("ThemeIconService", "getMaskToastStringList, mMaskToastList = " + ThemeIconService.this.mMaskToastList);
                    }
                }
            }
        };
        this.themeCustomPrimaryColorObserver = new ConfigurationObserver() { // from class: com.vivo.services.themeicon.ThemeIconService.7
            public void onConfigChange(String file, String name) throws IllegalAccessException, IllegalArgumentException {
                if (ThemeIconService.this.mConfigurationManager != null) {
                    ThemeIconService.this.mStringListThemeCustomPrimaryColor = ThemeIconService.this.mConfigurationManager.getStringList(ThemeIconService.STR_THEME_CUSTOM_REFERENCE_TABLE, "theme_custom_primary_color");
                    if (ThemeIconService.this.mStringListThemeCustomPrimaryColor != null) {
                        ThemeIconService.this.mThemeCustomPrimaryColorList = ThemeIconService.this.mStringListThemeCustomPrimaryColor.getValues();
                    }
                    ThemeIconService.this.initCustomSysAndAppResMap(ThemeIconService.this.mThemeCustomPrimaryColorList, "color", "theme_custom_primary_color");
                    if (ThemeIconService.this.DEBUG_THEME_CUSTOM) {
                        VSlog.i("ThemeIconService", "config change, mThemeCustomPrimaryColorList = " + ThemeIconService.this.mThemeCustomPrimaryColorList);
                    }
                }
            }
        };
        this.themeCustomSecondaryColorObserver = new ConfigurationObserver() { // from class: com.vivo.services.themeicon.ThemeIconService.8
            public void onConfigChange(String file, String name) throws IllegalAccessException, IllegalArgumentException {
                if (ThemeIconService.this.mConfigurationManager != null) {
                    ThemeIconService.this.mStringListThemeCustomSecondaryColor = ThemeIconService.this.mConfigurationManager.getStringList(ThemeIconService.STR_THEME_CUSTOM_REFERENCE_TABLE, "theme_custom_secondary_color");
                    if (ThemeIconService.this.mStringListThemeCustomSecondaryColor != null) {
                        ThemeIconService.this.mThemeCustomSecondaryColorList = ThemeIconService.this.mStringListThemeCustomSecondaryColor.getValues();
                    }
                    ThemeIconService.this.initCustomSysAndAppResMap(ThemeIconService.this.mThemeCustomSecondaryColorList, "color", "theme_custom_secondary_color");
                    if (ThemeIconService.this.DEBUG_THEME_CUSTOM) {
                        VSlog.i("ThemeIconService", "config change, mThemeCustomSecondaryColorList = " + ThemeIconService.this.mThemeCustomSecondaryColorList);
                    }
                }
            }
        };
        this.themeCustomFilletObserver = new ConfigurationObserver() { // from class: com.vivo.services.themeicon.ThemeIconService.9
            public void onConfigChange(String file, String name) throws IllegalAccessException, IllegalArgumentException {
                if (ThemeIconService.this.mConfigurationManager != null) {
                    ThemeIconService.this.mStringListThemeCustomFillet = ThemeIconService.this.mConfigurationManager.getStringList(ThemeIconService.STR_THEME_CUSTOM_REFERENCE_TABLE, "theme_custom_fillet");
                    if (ThemeIconService.this.mStringListThemeCustomFillet != null) {
                        ThemeIconService.this.mThemeCustomFilletList = ThemeIconService.this.mStringListThemeCustomFillet.getValues();
                    }
                    ThemeIconService.this.initCustomSysAndAppResMap(ThemeIconService.this.mThemeCustomFilletList, ThemeIconService.TYPE_DIMEN, "theme_custom_fillet");
                    if (ThemeIconService.this.DEBUG_THEME_CUSTOM) {
                        VSlog.i("ThemeIconService", "config change, mThemeCustomFilletList = " + ThemeIconService.this.mThemeCustomFilletList);
                    }
                }
            }
        };
        this.themeCustomShadowObserver = new ConfigurationObserver() { // from class: com.vivo.services.themeicon.ThemeIconService.10
            public void onConfigChange(String file, String name) {
                if (ThemeIconService.this.mConfigurationManager != null) {
                    ThemeIconService.this.mStringListThemeCustomShadow = ThemeIconService.this.mConfigurationManager.getStringList(ThemeIconService.STR_THEME_CUSTOM_REFERENCE_TABLE, "theme_custom_shadow");
                    if (ThemeIconService.this.mStringListThemeCustomShadow != null) {
                        ThemeIconService.this.mThemeCustomShadowList = ThemeIconService.this.mStringListThemeCustomShadow.getValues();
                    }
                    if (ThemeIconService.this.DEBUG_THEME_CUSTOM) {
                        VSlog.i("ThemeIconService", "config change, mThemeCustomShadowList = " + ThemeIconService.this.mThemeCustomShadowList);
                    }
                }
            }
        };
        this.themeCustomFontSizeObserver = new ConfigurationObserver() { // from class: com.vivo.services.themeicon.ThemeIconService.11
            public void onConfigChange(String file, String name) {
                if (ThemeIconService.this.mConfigurationManager != null) {
                    ThemeIconService.this.mStringListThemeCustomFontSize = ThemeIconService.this.mConfigurationManager.getStringList(ThemeIconService.STR_THEME_CUSTOM_REFERENCE_TABLE, "theme_custom_font_size");
                    if (ThemeIconService.this.mStringListThemeCustomFontSize != null) {
                        ThemeIconService.this.mThemeCustomFontSizeList = ThemeIconService.this.mStringListThemeCustomFontSize.getValues();
                    }
                    if (ThemeIconService.this.DEBUG_THEME_CUSTOM) {
                        VSlog.i("ThemeIconService", "config change, mThemeCustomShadowList = " + ThemeIconService.this.mThemeCustomFontSizeList);
                    }
                }
            }
        };
        this.mThemeIconUserSwitchObserver = new UserSwitchObserver() { // from class: com.vivo.services.themeicon.ThemeIconService.13
            public void onUserSwitchComplete(int newUserId) {
                VSlog.i("ThemeIconService", "onUserSwitchComplete newUserId = " + String.valueOf(newUserId) + ", userId = " + String.valueOf(ThemeIconService.this.mUserId) + ", themeCustomUserId = " + String.valueOf(ThemeIconService.this.mThemeCustomUserId));
                if (ThemeIconService.this.mThemeCustomUserId != newUserId) {
                    ThemeIconService.this.mThemeCustomUserId = newUserId;
                    if (ThemeIconService.this.mHandler != null) {
                        try {
                            if (ThemeIconService.this.mHandler.hasMessages(10)) {
                                ThemeIconService.this.mHandler.removeMessages(10);
                            }
                            ThemeIconService.this.mHandler.sendMessage(ThemeIconService.this.mHandler.obtainMessage(10, newUserId, 0));
                        } catch (Exception e) {
                            VSlog.e("ThemeIconService", "onUserSwitchComplete e = " + e);
                        }
                    }
                }
            }
        };
        this.mContext = context;
        if (this.mContext != null) {
            this.mContentResolver = this.mContext.getContentResolver();
            this.mResources = this.mContext.getResources();
            this.mPackageManager = this.mContext.getPackageManager();
        }
        this.mHandlerThread.start();
        this.mHandler = new ThemeIconHandler(this.mHandlerThread.getLooper());
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.themeicon.ThemeIconService.2
            @Override // java.lang.Runnable
            public void run() throws JSONException, IllegalAccessException, Resources.NotFoundException, IllegalArgumentException {
                ThemeIconService.this.initMaskTypeList();
            }
        });
    }

    private final class ThemeIconHandler extends Handler {
        public ThemeIconHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message message) throws Resources.NotFoundException {
            VSlog.i("ThemeIconService", "handleMessage message = " + String.valueOf(message.what));
            switch (message.what) {
                case 10:
                    if (ThemeIconService.this.checkIsSupportThemeCustom()) {
                        ThemeIconService.this.initThemeCustomDb();
                        ThemeIconService.this.initMaterialYouInfoDb();
                        ThemeIconService.this.initMaterialYouInfoState();
                        break;
                    }
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initMaskTypeList() throws JSONException, IllegalAccessException, Resources.NotFoundException, IllegalArgumentException {
        this.mVivoFrameworkFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
        if (this.mVivoFrameworkFactory != null) {
            this.mConfigurationManager = this.mVivoFrameworkFactory.getConfigurationManager();
            getMaskTypeStringList();
            registerMaskTypeObserver();
            parseLocalConfigs();
            getMaskToastStringList();
            registerMaskToastObserver();
            parseLocalToastConfig();
            this.mUserId = getUserid();
            initOsInfo();
            if (checkIsSupportThemeCustom()) {
                loadThemeIconSo();
            }
            initThemeConfig();
            if (checkIsSupportThemeCustom()) {
                initThemeCustomDb();
                initThemeCustomState();
                initMaterialYouInfoDb();
                initMaterialYouInfoState();
                getThemeCustomStringList();
                registerThemeCustomObserver();
                parseLocalThemeCustomConfig();
                registerNightModeStateChanged();
                registerUserSwitched();
                registerDensityChanged();
            }
        }
    }

    private void getMaskTypeStringList() {
        if (this.mConfigurationManager != null) {
            this.mStringListMaskType0 = this.mConfigurationManager.getStringList(STR_THEME_ICON_FILE, STR_LIST_MASK_TYPE_0);
            this.mStringListMaskType1 = this.mConfigurationManager.getStringList(STR_THEME_ICON_FILE, STR_LIST_MASK_TYPE_1);
            this.mStringListMaskType2 = this.mConfigurationManager.getStringList(STR_THEME_ICON_FILE, STR_LIST_MASK_TYPE_2);
            if (this.mStringListMaskType0 != null) {
                this.mMaskTypeList0 = this.mStringListMaskType0.getValues();
            }
            if (this.mStringListMaskType1 != null) {
                this.mMaskTypeList1 = this.mStringListMaskType1.getValues();
            }
            if (this.mStringListMaskType2 != null) {
                this.mMaskTypeList2 = this.mStringListMaskType2.getValues();
            }
            if (this.DEBUG) {
                VSlog.i("ThemeIconService", "getMaskTypeStringList, mStringListMaskType0 = " + this.mStringListMaskType0 + ", mStringListMaskType1 = " + this.mStringListMaskType1 + ", mStringListMaskType2 = " + this.mStringListMaskType2);
            }
        }
    }

    private void registerMaskTypeObserver() {
    }

    private int getMaskTypeByDictionary(String packageName) {
        int maskType = -1;
        if (packageName != null) {
            char head = packageName.charAt(packageName.length() - 1);
            if ((head >= 'a' && head <= 'm') || (head >= 'A' && head <= 'M')) {
                maskType = 1;
            } else {
                maskType = 2;
            }
            if (this.DEBUG) {
                VSlog.i("ThemeIconService", "getMaskTypeByDictionary, packageName = " + packageName + ", maskType = " + maskType);
            }
        }
        return maskType;
    }

    private int getMaskTypeFromStringList(String packageName) {
        int maskType = -1;
        if (this.mMaskTypeList0 != null && this.mMaskTypeList0.contains(packageName)) {
            maskType = 1;
        } else if (this.mMaskTypeList1 != null && this.mMaskTypeList1.contains(packageName)) {
            maskType = 1;
        } else if (this.mMaskTypeList2 != null && this.mMaskTypeList2.contains(packageName)) {
            maskType = 2;
        }
        if (this.DEBUG) {
            VSlog.i("ThemeIconService", "getMaskTypeFromStringList, packageName = " + packageName + ", maskType = " + maskType);
        }
        return maskType;
    }

    public int getMaskType(String packageName) {
        int maskType = -1;
        if (packageName != null && !TextUtils.isEmpty(packageName)) {
            int maskTypeFromList = getMaskTypeFromStringList(packageName);
            if (maskTypeFromList != -1) {
                maskType = maskTypeFromList;
            } else {
                maskType = getMaskTypeByDictionary(packageName);
            }
            if (this.DEBUG) {
                VSlog.i("ThemeIconService", "getMaskType, packageName = " + packageName + ", maskType = " + maskType);
            }
        }
        return maskType;
    }

    private void parseLocalConfigs() throws Resources.NotFoundException {
        if (this.mMaskTypeList0 != null && this.mMaskTypeList0.isEmpty() && this.mMaskTypeList1 != null && this.mMaskTypeList1.isEmpty() && this.mMaskTypeList2 != null && this.mMaskTypeList2.isEmpty()) {
            try {
                XmlResourceParser xmlParser = this.mContext.getResources().getXml(51576845);
                List<String> maskTypeList = null;
                while (true) {
                    int xmlEventType = xmlParser.next();
                    if (xmlEventType == 1) {
                        break;
                    }
                    if (xmlEventType == 2) {
                        if ("list".equals(xmlParser.getName())) {
                            String list = xmlParser.getAttributeValue(0);
                            if (STR_LIST_MASK_TYPE_0.equals(list)) {
                                maskTypeList = this.mMaskTypeList0;
                            } else if (STR_LIST_MASK_TYPE_1.equals(list)) {
                                maskTypeList = this.mMaskTypeList1;
                            } else if (STR_LIST_MASK_TYPE_2.equals(list)) {
                                maskTypeList = this.mMaskTypeList2;
                            }
                        } else if (TAG_XML_ITEM.equals(xmlParser.getName())) {
                            String item = xmlParser.getAttributeValue(0);
                            if (maskTypeList != null) {
                                maskTypeList.add(item);
                            }
                        }
                    }
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "parseLocalConfigs " + e);
            }
            if (this.DEBUG) {
                VSlog.i("ThemeIconService", "parseLocalConfigs, mMaskTypeList0 = " + this.mMaskTypeList0 + ", mMaskTypeList1 = " + this.mMaskTypeList1 + ", mMaskTypeList2 = " + this.mMaskTypeList2);
            }
        }
    }

    private void getMaskToastStringList() {
        if (this.mConfigurationManager != null) {
            this.mStringListMaskToast = this.mConfigurationManager.getStringList(STR_TOAST_FILE, STR_LIST_MASK_TOAST);
            if (this.mStringListMaskToast != null) {
                this.mMaskToastList = this.mStringListMaskToast.getValues();
            }
            if (this.DEBUG_TOAST) {
                VSlog.i("ThemeIconService", "getMaskToastStringList, mMaskToastList = " + this.mMaskToastList);
            }
        }
    }

    private void registerMaskToastObserver() {
        if (this.mConfigurationManager != null) {
            this.mConfigurationManager.registerObserver(this.mStringListMaskToast, this.mMaskToastObserver);
        }
    }

    private void parseLocalToastConfig() throws Resources.NotFoundException {
        if (this.mMaskToastList == null || this.mMaskToastList.isEmpty()) {
            try {
                XmlResourceParser xmlParser = this.mContext.getResources().getXml(51576846);
                while (true) {
                    int xmlEventType = xmlParser.next();
                    if (xmlEventType == 1) {
                        break;
                    }
                    if (xmlEventType == 2 && TAG_XML_ITEM.equals(xmlParser.getName())) {
                        String item = xmlParser.getAttributeValue(0);
                        if (this.mMaskToastList != null) {
                            this.mMaskToastList.add(item);
                        }
                    }
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "parseLocalToastConfig " + e);
            }
            if (this.DEBUG_TOAST) {
                VSlog.i("ThemeIconService", "parseLocalToastConfig, mMaskToastList = " + this.mMaskToastList);
            }
        }
    }

    public boolean isMaskToastString(String packageName) {
        boolean isMaskToastString = (this.mMaskToastList == null || packageName == null || TextUtils.isEmpty(packageName) || !this.mMaskToastList.contains(packageName)) ? false : true;
        if (this.DEBUG_TOAST) {
            VSlog.i("ThemeIconService", "isMaskToastString " + isMaskToastString + "  mMaskToastList:" + this.mMaskToastList);
        }
        return isMaskToastString;
    }

    private String calculateThemePath(int mode, boolean skip, int userId) {
        StringBuilder sbAppend;
        String path;
        String path2;
        String path3;
        int userId2 = userId;
        if (userId2 == -2) {
            userId2 = this.mUserId;
        }
        String path4 = null;
        boolean isThemeResourcePath = this.isSupportThemeCustom && mode == 1;
        String pathStringFlag = isThemeResourcePath ? THEME_PATH_FLAG : ICON_PATH_FLAG;
        if (userId2 != 0) {
            sbAppend = new StringBuilder().append(onlineThemePath).append(userId2).append("/");
        } else {
            sbAppend = new StringBuilder().append(onlineThemePath);
        }
        String onlineThemeStylePath = sbAppend.append(upgradeThemeFileFlag).toString();
        if (((this.isSupportThemeCustom && this.firstOsIsFosProject && mode != 1) || ((this.isUpgradeRom12To13Project && mode != 1) || this.isUpgradeVos4Project)) && new File(onlineThemeStylePath).exists() && (path4 = calcUpdateProjThemePath(null, pathStringFlag)) != null) {
            return path4;
        }
        String onlineThemePathUser = onlineThemePath;
        if (userId2 != 0) {
            onlineThemePathUser = onlineThemePath + userId2 + "/";
        }
        boolean isSkipOnlineThemePath = this.isUpgradeRom12To13Project ? new File(onlineThemePathUser + upgradeThemeFileFlag).exists() : false;
        if (!isSkipOnlineThemePath) {
            String path5 = onlineThemePathUser + "style/" + mThemeStyle + "/";
            if (new File(path5 + pathStringFlag).exists()) {
                return path5;
            }
            String path6 = onlineThemePathUser;
            if (!new File(path6 + pathStringFlag).exists()) {
                path = path6;
            } else {
                return path6;
            }
        } else {
            path = path4;
        }
        if (!isThemeResourcePath && !skip) {
            try {
                path = VgcUtil.getFile("theme_dir_path", "");
            } catch (Exception e) {
                VSlog.w("ThemeIconService", "get theme_dir_path error");
            }
            if (this.DEBUG) {
                VSlog.d("ThemeIconService", "vgcThemePath = " + path);
            }
            if (new File(path + "/" + pathStringFlag).exists()) {
                return path + "/";
            }
        }
        if (this.isSupportThemeCustom && this.firstOsIsFosProject && mode != 1 && new File(onlineThemePath + "content/config.xml").exists() && (path3 = calcUpdateProjThemePath(path, pathStringFlag)) != null) {
            return path3;
        }
        String path7 = oemThemePath;
        if (new File(path7 + pathStringFlag).exists()) {
            return path7;
        }
        if (!skip) {
            String path8 = defaultThemePath + "style/" + mThemeStyle + "/";
            if (new File(path8 + pathStringFlag).exists()) {
                return path8;
            }
            path7 = defaultThemePath;
        }
        if (this.isSupportThemeCustom && this.firstOsIsFosProject && mode != 1 && (path2 = calcUpdateProjThemePath(path7, pathStringFlag)) != null) {
            return path2;
        }
        if (!isThemeResourcePath || (this.isOs4_0 && !this.isUpgradeOs4_0)) {
            return this.isSupportThemeCustom ? defaultThemePath + "style/" + mThemeStyle + "/" : defaultThemePath;
        }
        return calculateThemePath(0, true, userId2);
    }

    private int getSettingsProviderIntValue(ContentResolver contentResolver, String dbKey, int defaultValue, int userId) {
        if (contentResolver == null) {
            return defaultValue;
        }
        try {
            int intValue = Settings.System.getIntForUser(contentResolver, dbKey, defaultValue, userId);
            return intValue;
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "getSettingsProviderIntValue " + dbKey + ", defaultValue = " + String.valueOf(defaultValue) + ", userId = " + String.valueOf(userId) + ", e = " + e.toString());
            return defaultValue;
        }
    }

    public String getThemePath(int i, int i2) {
        this.mUserId = getUserid();
        mDesktopType = getSettingsProviderIntValue(this.mContentResolver, CURRENT_DESKTOP_TYPE, !IS_TABLET_DEVICE ? 1 : 0, this.mUserId);
        mThemeStyle = getSettingsProviderIntValue(this.mContentResolver, 1 == mDesktopType ? "theme_icons_style_explore" : THEME_ICONS_STYLE, 1, this.mUserId);
        if (this.DEBUG) {
            VSlog.d("ThemeIconService", "mDesktopType = " + mDesktopType + ", mThemeStyle = " + mThemeStyle + ", userId = " + i2 + ", mUserId = " + this.mUserId);
        }
        return calculateThemePath(i, false, i2);
    }

    private String calcUpdateProjThemePath(String path, String pathStringFlag) {
        String path2 = updateProjectThemePath + "style/" + mThemeStyle + "/";
        if (new File(path2 + pathStringFlag).exists()) {
            return path2;
        }
        return null;
    }

    private int getUserid() {
        long token = Binder.clearCallingIdentity();
        try {
            int userid = ActivityManager.getCurrentUser();
            if (this.DEBUG) {
                VSlog.d("ThemeIconService", "ThemeIconService getUserid userid = " + userid);
            }
            return userid;
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "ThemeIconService getUserid error e = " + e);
            return 0;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void loadThemeIconSo() {
        System.loadLibrary("themeicon_vivolog");
        System.loadLibrary("themeicon");
        if (this.DEBUG) {
            VSlog.d("ThemeIconService", "loadThemeIconSo");
        }
    }

    public static class SystemColorShadesParam {
        public int neutral1;
        public int neutral10;
        public int neutral2;
        public int neutral3;
        public int neutral4;
        public int neutral5;
        public int neutral6;
        public int neutral7;
        public int neutral8;
        public int neutral9;
        public int primary1;
        public int primary2;
        public int primary3;
        public int primary4;
        public int primary5;

        public int[] toIntArray() {
            int[] res = {this.primary1, this.primary2, this.primary3, this.primary4, this.primary5, this.neutral1, this.neutral2, this.neutral3, this.neutral4, this.neutral5, this.neutral6, this.neutral7, this.neutral8, this.neutral9, this.neutral10};
            return res;
        }

        public void addToIntArray(int[] intArray, int startIndex) {
            if (intArray == null || startIndex < 0 || startIndex + 15 > intArray.length) {
                return;
            }
            intArray[startIndex] = this.primary1;
            intArray[startIndex + 1] = this.primary2;
            intArray[startIndex + 2] = this.primary3;
            intArray[startIndex + 3] = this.primary4;
            intArray[startIndex + 4] = this.primary5;
            intArray[startIndex + 5] = this.neutral1;
            intArray[startIndex + 6] = this.neutral2;
            intArray[startIndex + 7] = this.neutral3;
            intArray[startIndex + 8] = this.neutral4;
            intArray[startIndex + 9] = this.neutral5;
            intArray[startIndex + 10] = this.neutral6;
            intArray[startIndex + 11] = this.neutral7;
            intArray[startIndex + 12] = this.neutral8;
            intArray[startIndex + 13] = this.neutral9;
            intArray[startIndex + 14] = this.neutral10;
        }

        public void reset() {
            setFromIntArray(new int[15]);
        }

        public void setFromIntArray(int[] intArray) {
            if (intArray == null || intArray.length != 15) {
                return;
            }
            this.primary1 = intArray[0];
            this.primary2 = intArray[1];
            this.primary3 = intArray[2];
            this.primary4 = intArray[3];
            this.primary5 = intArray[4];
            this.neutral1 = intArray[5];
            this.neutral2 = intArray[6];
            this.neutral3 = intArray[7];
            this.neutral4 = intArray[8];
            this.neutral5 = intArray[9];
            this.neutral6 = intArray[10];
            this.neutral7 = intArray[11];
            this.neutral8 = intArray[12];
            this.neutral9 = intArray[13];
            this.neutral10 = intArray[14];
        }

        public String toString() {
            return "primary1 = " + Integer.toHexString(this.primary1) + ", primary2 = " + Integer.toHexString(this.primary2) + ", primary3 = " + Integer.toHexString(this.primary3) + ", primary4 = " + Integer.toHexString(this.primary4) + ", primary5 = " + Integer.toHexString(this.primary5) + ", neutral1 = " + Integer.toHexString(this.neutral1) + ", neutral2 = " + Integer.toHexString(this.neutral2) + ", neutral3 = " + Integer.toHexString(this.neutral3) + ", neutral4 = " + Integer.toHexString(this.neutral4) + ", neutral5 = " + Integer.toHexString(this.neutral5) + ", neutral6 = " + Integer.toHexString(this.neutral6) + ", neutral7 = " + Integer.toHexString(this.neutral7) + ", neutral8 = " + Integer.toHexString(this.neutral8) + ", neutral9 = " + Integer.toHexString(this.neutral9) + ", neutral10 = " + Integer.toHexString(this.neutral10);
        }
    }

    public boolean pickColorForIcon(Bitmap srcBitmap) {
        boolean isSuccess = false;
        try {
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "pickColorForIcon exception", e);
        }
        if (!checkInvokePermission()) {
            VSlog.w("ThemeIconService", "no permission to pick icon color");
            return false;
        }
        if (srcBitmap == null) {
            VSlog.w("ThemeIconService", "null bitmap to pick icon color");
            return false;
        }
        if (checkIsSupportThemeCustom()) {
            isSuccess = nativePickColorForIcon(srcBitmap, this.mPickColorForIconParam) == 0;
            if (isSuccess) {
                updateIconColors(this.mPickColorForIconParam.backColor, this.mPickColorForIconParam.foreColor, this.mPickColorForIconParam.mainColor, this.mPickColorForIconParam.isBackColorBright == 1, this.mPickColorForIconParam.isMonoStyle == 1);
                updateIconColorDb();
                if (!setColorModeForIcon(1)) {
                    notifyIconColorChanged();
                }
            }
            VSlog.i("ThemeIconService", "pickColorForIcon, isSuccess = " + isSuccess + ", backColor = " + Integer.toHexString(this.mThemeCustomBackColor) + ", foreColor = " + Integer.toHexString(this.mThemeCustomForeColor) + ", mainColor = " + Integer.toHexString(this.mThemeCustomMainColor) + ", isBackColorBright = " + this.mThemeCustomIsBackColorBright + ", isMonoStyle = " + this.mThemeCustomIsMonoStyle);
        }
        return isSuccess;
    }

    public boolean pickColorForSystem(Bitmap srcBitmap) {
        if (this.mThemeCustomSystemColorMode == 1 || this.mThemeCustomSystemColorMode == 3 || (this.mThemeCustomSystemColorMode == 0 && (this.mThemeCustomSystemColorPreMode == 1 || this.mThemeCustomSystemColorPreMode == 3))) {
            return pickColorForSystem(srcBitmap, true);
        }
        VSlog.d("ThemeIconService", "pickColorForSystem color mode is incorrect, systemColorMode = " + String.valueOf(this.mThemeCustomSystemColorMode) + ", systemColorPreMode = " + String.valueOf(this.mThemeCustomSystemColorPreMode));
        return false;
    }

    private boolean pickColorForSystem(Bitmap srcBitmap, boolean isUpateConfig) {
        boolean isSuccess = false;
        try {
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "pickColorForSystem exception", e);
        }
        if (!checkInvokePermission()) {
            VSlog.w("ThemeIconService", "no permission to pick system color");
            return false;
        }
        if (srcBitmap == null) {
            VSlog.w("ThemeIconService", "null bitmap to pick system color");
            return false;
        }
        if (checkIsSupportThemeCustom()) {
            boolean updatePreColorOnly = false;
            if (this.mThemeCustomSystemColorMode == 0 && (this.mThemeCustomSystemColorPreMode == 1 || this.mThemeCustomSystemColorPreMode == 3)) {
                if (!this.mThemeCustomisNight) {
                    VSlog.d("ThemeIconService", "pickColorForSystem mThemeCustomisNight = " + String.valueOf(this.mThemeCustomisNight));
                    return true;
                }
                updatePreColorOnly = true;
                this.mUpdateMYWhenNightMode = true;
                updateVivoMaterialYouInfoDb("1", DB_VIVO_UPDATE_MY_WHEN_NIGHTMODE);
                updateSystemColorPreMode(1);
                updateSystemColorPreModeDb();
            }
            isSuccess = nativePickColorForSystem(srcBitmap, this.mPickColorForSystemParam) == 0;
            if (isSuccess) {
                if (isSameStateForSytemColor(this.mPickColorForSystemParam.primaryColor, this.mPickColorForSystemParam.secondaryColor)) {
                    VSlog.d("ThemeIconService", "pickColorForSystem duplicated, primaryColor = " + Integer.toHexString(this.mThemeCustomPrimaryColor) + ", secondaryColor = " + Integer.toHexString(this.mThemeCustomSecondaryColor));
                    return false;
                }
                if (isUpateConfig && !updatePreColorOnly) {
                    pickColorForMaterialYou(this.mPickColorForSystemParam.primaryColor, this.mPickColorForSystemParam.secondaryColor);
                }
                updateSystemColors(this.mPickColorForSystemParam.primaryColor, this.mPickColorForSystemParam.secondaryColor);
                updateThemeCustomSystemColorDb();
                if (!updatePreColorOnly && !setColorModeForSystem(1, isUpateConfig, false)) {
                    if (isUpateConfig) {
                        updateThemeCustomConfig();
                    }
                    notifySystemColorWheelChanged();
                    notifySystemColorChanged();
                    notifySystemColorExtChanged(false);
                }
            }
            VSlog.i("ThemeIconService", "pickColorForSystem, isSuccess = " + isSuccess + ", primaryColor = " + Integer.toHexString(this.mThemeCustomPrimaryColor) + ", secondaryColor = " + Integer.toHexString(this.mThemeCustomSecondaryColor) + ", updatePreColorOnly = " + String.valueOf(updatePreColorOnly));
        }
        return isSuccess;
    }

    public boolean setColorForIcon(int backColor, int foreColor, int mainColor, boolean isBackColorBright, boolean isMonoStyle) {
        if (!checkInvokePermission()) {
            VSlog.w("ThemeIconService", "no permission to set icon color");
            return false;
        }
        if (!checkIsSupportThemeCustom()) {
            return false;
        }
        updateIconColors(backColor, foreColor, mainColor, isBackColorBright, isMonoStyle);
        updateIconColorDb();
        if (!setColorModeForIcon(2)) {
            notifyIconColorChanged();
        }
        VSlog.i("ThemeIconService", "setColorForIcon, backColor = " + Integer.toHexString(backColor) + ", foreColor = " + Integer.toHexString(foreColor) + ", mainColor = " + Integer.toHexString(mainColor) + ", isBackColorBright = " + isBackColorBright + ", isMonoStyle = " + isMonoStyle);
        return true;
    }

    private boolean isIconColorModeValid(int mode) {
        return mode >= 0 && mode <= 2;
    }

    public boolean setColorModeForIcon(int mode) {
        if (!checkInvokePermission()) {
            VSlog.w("ThemeIconService", "no permission to set icon mode");
            return false;
        }
        if (!checkIsSupportThemeCustom()) {
            return false;
        }
        if (!isIconColorModeValid(mode)) {
            VSlog.w("ThemeIconService", "invalid icon color mode, mode = " + mode);
            return false;
        }
        updateIconColorPreMode(this.mThemeCustomIconColorMode);
        updateIconColorPreModeDb();
        if (mode == this.mThemeCustomIconColorMode) {
            VSlog.i("ThemeIconService", "duplicated icon color mode, mode = " + mode);
            return false;
        }
        updateIconColorMode(mode);
        updateIconColorModeDb();
        notifyIconColorChanged();
        VSlog.i("ThemeIconService", "setColorModeForIcon, mode = " + mode + ", premode = " + this.mThemeCustomIconColorPreMode);
        return true;
    }

    public boolean setColorForSystem(int primaryColor, int secondaryColor) {
        if (!checkInvokePermission()) {
            VSlog.w("ThemeIconService", "no permission to set system color");
            return false;
        }
        return setColorForSystem(primaryColor, secondaryColor, true);
    }

    private boolean setColorForSystem(int primaryColor, int secondaryColor, boolean isUpateConfig) {
        return setColorForSystem(primaryColor, secondaryColor, isUpateConfig, false);
    }

    private boolean setColorForSystem(int primaryColor, int secondaryColor, boolean isUpateConfig, boolean updatePreColorOnly) {
        return setColorForSystem(primaryColor, secondaryColor, isUpateConfig, updatePreColorOnly, true);
    }

    private boolean setColorForSystem(int primaryColor, int secondaryColor, boolean isUpateConfig, boolean updatePreColorOnly, boolean isUpdateColorWheel) {
        if (!checkIsSupportThemeCustom()) {
            return false;
        }
        updateSystemColors(primaryColor, secondaryColor, isUpdateColorWheel);
        updateThemeCustomSystemColorDb();
        if (!updatePreColorOnly && !setColorModeForSystem(getColorModeForSystemMY(), isUpateConfig, false)) {
            if (isUpateConfig) {
                updateThemeCustomConfig();
            }
            notifySystemColorWheelChanged();
            notifySystemColorChanged();
            notifySystemColorExtChanged(false);
        }
        VSlog.i("ThemeIconService", "setColorForSystem, primaryColor = " + Integer.toHexString(primaryColor) + ", secondaryColor = " + Integer.toHexString(secondaryColor) + ", isUpateConfig = " + String.valueOf(isUpateConfig) + ", updatePreColorOnly = " + String.valueOf(updatePreColorOnly) + ", isUpdateColorWheel = " + String.valueOf(isUpdateColorWheel));
        return true;
    }

    private boolean isSystemColorModeValid(int mode) {
        return mode >= 0 && mode <= 3;
    }

    public boolean setColorModeForSystem(int mode) {
        return setColorModeForSystem(mode, true, false);
    }

    private boolean setColorModeForSystem(int mode, boolean isUpateConfig, boolean changedByNight) throws JSONException {
        if (!checkInvokePermission()) {
            VSlog.w("ThemeIconService", "no permission to set system mode");
            return false;
        }
        if (!checkIsSupportThemeCustom()) {
            return false;
        }
        if (!isSystemColorModeValid(mode)) {
            VSlog.w("ThemeIconService", "invalid system color mode, mode = " + mode);
            return false;
        }
        updateSystemColorPreMode(this.mThemeCustomSystemColorMode);
        updateSystemColorPreModeDb();
        if (mode == this.mThemeCustomSystemColorMode) {
            VSlog.i("ThemeIconService", "duplicated system color mode, mode = " + mode);
            return false;
        }
        if (mode == 0 && !changedByNight) {
            setColorForMaterialYou(MY_DEFAULT_COLOR, MY_DEFAULT_COLOR, -1, MY_THEME_STYLE_TONAL_SPOT, MY_COLOR_SOURCE_PRESET, -1);
        }
        updateSystemColorMode(mode);
        updateSystemColorModeDb();
        if (isUpateConfig) {
            updateThemeCustomConfig();
        }
        notifySystemColorWheelChanged();
        notifySystemColorChanged();
        notifySystemColorExtChanged(changedByNight);
        VSlog.i("ThemeIconService", "setColorModeForSystem, mode = " + mode + ", premode = " + this.mThemeCustomSystemColorPreMode);
        return true;
    }

    public boolean setFilletForSystem(int level, int fillet) {
        return setFilletForSystem(level, fillet, true);
    }

    private boolean setFilletForSystem(int level, int fillet, boolean isUpateConfig) {
        if (!checkInvokePermission()) {
            VSlog.w("ThemeIconService", "no permission to set fillet");
            return false;
        }
        if (!checkIsSupportThemeCustom()) {
            return false;
        }
        updateSystemFillet(level, fillet);
        updateThemeCustomSystemFilletDb(isUpateConfig);
        notifySystemFilletChanged();
        VSlog.i("ThemeIconService", "setFilletForSystem, level = " + level + ", fillet = " + fillet);
        return true;
    }

    public boolean setShadowForSystem(int shadow) {
        if (!checkInvokePermission()) {
            VSlog.w("ThemeIconService", "no permission to set shadow");
            return false;
        }
        if (!checkIsSupportThemeCustom()) {
            return false;
        }
        updateSystemShadow(shadow);
        updateThemeCustomSystemShadowDb();
        notifySystemShadowChanged();
        if (this.DEBUG_THEME_CUSTOM) {
            VSlog.i("ThemeIconService", "setShadowForSystem, shadow = " + shadow);
            return true;
        }
        return true;
    }

    public boolean setFontSizeForSystem(int fontSize) {
        if (!checkInvokePermission()) {
            VSlog.w("ThemeIconService", "no permission to set font size");
            return false;
        }
        if (!checkIsSupportThemeCustom()) {
            return false;
        }
        updateSystemFontSize(fontSize);
        updateThemeCustomSystemFontSizeDb();
        notifySystemFontSizeChanged();
        if (this.DEBUG_THEME_CUSTOM) {
            VSlog.i("ThemeIconService", "setFontSizeForSystem, fontSize = " + fontSize);
            return true;
        }
        return true;
    }

    public int getSystemPrimaryColor() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeCustomPrimaryColor;
    }

    public int getSystemSecondaryColor() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeCustomSecondaryColor;
    }

    public int getSystemFillet() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeCustomFillet;
    }

    public int getSystemFilletLevel() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeCustomFilletLevel;
    }

    public int getSystemShadow() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeCustomShadow;
    }

    public int getSystemFontSize() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeCustomFontSize;
    }

    public int getIconBackColor() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeCustomBackColor;
    }

    public int getIconForeColor() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeCustomForeColor;
    }

    public int getIconMainColor() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeCustomMainColor;
    }

    public boolean getIconIsBackColorBright() {
        if (!checkIsSupportThemeCustom()) {
            return false;
        }
        return this.mThemeCustomIsBackColorBright;
    }

    public boolean getIconIsMonoStyle() {
        if (!checkIsSupportThemeCustom()) {
            return false;
        }
        return this.mThemeCustomIsMonoStyle;
    }

    public int getSystemColorMode() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeCustomSystemColorMode;
    }

    public int getSystemColorPreMode() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeCustomSystemColorPreMode;
    }

    public int getIconColorMode() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeCustomIconColorMode;
    }

    public int getIconColorPreMode() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeCustomIconColorPreMode;
    }

    private void updateIconColors(int backColor, int foreColor, int mainColor, boolean isBackColorBright, boolean isMonoStyle) {
        this.mThemeCustomBackColor = backColor;
        this.mThemeCustomForeColor = foreColor;
        this.mThemeCustomMainColor = mainColor;
        this.mThemeCustomIsBackColorBright = isBackColorBright;
        this.mThemeCustomIsMonoStyle = isMonoStyle;
    }

    private void updateIconColorMode(int mode) {
        this.mThemeCustomIconColorMode = mode;
    }

    private void updateIconColorPreMode(int mode) {
        this.mThemeCustomIconColorPreMode = mode;
    }

    private void updateSystemColors(int primaryColor, int secondaryColor) {
        updateSystemColors(primaryColor, secondaryColor, true);
    }

    private void updateSystemColors(int primaryColor, int secondaryColor, boolean isUpdateColorWheel) {
        this.mThemeCustomPrimaryColor = primaryColor;
        this.mThemeCustomSecondaryColor = secondaryColor;
        updateSystemColorWheel(this.mThemeCustomPrimaryColor, isUpdateColorWheel);
    }

    private void updateSystemColorMode(int mode) {
        this.mThemeCustomSystemColorMode = mode;
    }

    private void updateSystemColorPreMode(int mode) {
        this.mThemeCustomSystemColorPreMode = mode;
    }

    private void updateSystemFillet(int level, int fillet) {
        this.mThemeCustomFilletLevel = level;
        this.mThemeCustomFillet = fillet;
    }

    private void updateSystemShadow(int shadow) {
        this.mThemeCustomShadow = shadow;
    }

    private void updateSystemFontSize(int fontSize) {
        this.mThemeCustomFontSize = fontSize;
    }

    private void initOsInfo() {
        try {
            mOsName = FtBuild.getOsName();
            if (!mIsOverSeas) {
                this.isSupportThemeCustom = true;
            }
            this.isOs4_0 = "Funtouch".equalsIgnoreCase(mOsName) && mRomVersion >= 14.0f;
            if (mFirstOsVersionStr != null && !"unknown".equals(mFirstOsVersionStr)) {
                mFirstOsVersion = Float.valueOf(mFirstOsVersionStr).floatValue();
                if ("Funtouch".equals(mOsName) && mFirstOsVersion < 12.0f) {
                    this.firstOsIsFosProject = true;
                }
                if (this.isSupportThemeCustom && mFirstOsVersion == 12.0f) {
                    this.isUpgradeRom12To13Project = true;
                }
                if ((this.isSupportThemeCustom && this.firstOsIsFosProject) || this.isUpgradeRom12To13Project) {
                    upgradeThemeFileFlag = "style_big";
                }
                if (mIsOverSeas && (mFirstOsVersion == 2.0f || mFirstOsVersion == 2.1f)) {
                    this.isUpgradeVos4Project = true;
                }
                if (this.isOs4_0 && mFirstOsVersion < 14.0f) {
                    this.isUpgradeOs4_0 = true;
                }
                if (mIsOverSeas && mFirstOsVersion == 5.0f && mRomVersion == 6.0f) {
                    this.isUpgradefos15Project = true;
                }
            }
            VSlog.i("ThemeIconService", "initOsInfo, mOsName = " + mOsName + ", isSupportThemeCustom = " + this.isSupportThemeCustom + ", firstOsVersionStr = " + mFirstOsVersionStr + ", isUpgradeVos4Project = " + String.valueOf(this.isUpgradeVos4Project) + ", firstOsIsFosProject = " + this.firstOsIsFosProject + ", isOs4_0 = " + String.valueOf(this.isOs4_0) + ", isUpgradeRom12To13Project = " + String.valueOf(this.isUpgradeRom12To13Project) + ", isUpgradeOs4_0 = " + String.valueOf(this.isUpgradeOs4_0) + ", isUpgradefos15Project = " + String.valueOf(this.isUpgradefos15Project));
        } catch (Exception e) {
            VSlog.i("ThemeIconService", "init os info error, " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean checkIsSupportThemeCustom() {
        if (!this.isSupportThemeCustom) {
            VSlog.w("ThemeIconService", "Don't support theme custom !");
        }
        return this.isSupportThemeCustom;
    }

    private boolean checkIsSupportThemeCustomOS4_0() {
        if (!this.isOs4_0) {
            VSlog.w("ThemeIconService", "Don't support theme custom OS4.0!");
        }
        return this.isOs4_0;
    }

    private void initThemeCustomState() {
        this.mThemeCustomUserId = getUserid();
        this.mThemeCustomisNight = isNightModeState();
        VSlog.i("ThemeIconService", "initThemeCustomState, mThemeCustomUserId = " + this.mThemeCustomUserId + ", mThemeCustomisNight = " + this.mThemeCustomisNight);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initThemeCustomDb() throws Resources.NotFoundException {
        try {
            if (this.mContentResolver != null && this.mContext != null) {
                this.mUserId = getUserid();
                Resources res = this.mContext.getResources();
                if (res != null) {
                    int defPrimaryColor = res.getColor(50855946);
                    this.mThemeCustomPrimaryColor = Settings.System.getIntForUser(this.mContentResolver, "theme_custom_primary_color", defPrimaryColor, this.mUserId);
                    int defSecondaryColor = res.getColor(50855947);
                    this.mThemeCustomSecondaryColor = Settings.System.getIntForUser(this.mContentResolver, "theme_custom_secondary_color", defSecondaryColor, this.mUserId);
                    if (this.mThemeCustomPrimaryColor == -1 && this.mThemeCustomSecondaryColor == -1) {
                        this.mThemeCustomPrimaryColor = defPrimaryColor;
                        this.mThemeCustomSecondaryColor = defSecondaryColor;
                    }
                    boolean z = true;
                    updateSystemColorWheel(this.mThemeCustomPrimaryColor, true);
                    this.mThemeCustomFillet = Settings.System.getIntForUser(this.mContentResolver, "theme_custom_fillet", -1, this.mUserId);
                    this.mThemeCustomFilletLevel = Settings.System.getIntForUser(this.mContentResolver, DB_THEME_CUSTOM_FILLET_LEVEL, 1, this.mUserId);
                    this.mThemeCustomFilletLevel = this.mThemeCustomFilletLevel == -1 ? 1 : this.mThemeCustomFilletLevel;
                    this.mThemeCustomShadow = Settings.System.getIntForUser(this.mContentResolver, "theme_custom_shadow", -1, this.mUserId);
                    this.mThemeCustomFontSize = Settings.System.getIntForUser(this.mContentResolver, "theme_custom_font_size", -1, this.mUserId);
                    int defBackColor = res.getColor(50856141);
                    this.mThemeCustomBackColor = Settings.System.getIntForUser(this.mContentResolver, DB_THEME_CUSTOM_BACK_COLOR, defBackColor, this.mUserId);
                    int defForeColor = res.getColor(50856142);
                    this.mThemeCustomForeColor = Settings.System.getIntForUser(this.mContentResolver, DB_THEME_CUSTOM_FORE_COLOR, defForeColor, this.mUserId);
                    int defMainColor = res.getColor(50856143);
                    this.mThemeCustomMainColor = Settings.System.getIntForUser(this.mContentResolver, DB_THEME_CUSTOM_MAIN_COLOR, defMainColor, this.mUserId);
                    if (this.mThemeCustomBackColor == -1 && this.mThemeCustomForeColor == -1 && this.mThemeCustomMainColor == -1) {
                        this.mThemeCustomBackColor = defBackColor;
                        this.mThemeCustomForeColor = defForeColor;
                        this.mThemeCustomMainColor = defMainColor;
                    }
                    int i = 0;
                    this.mThemeCustomIsBackColorBright = Settings.System.getIntForUser(this.mContentResolver, DB_THEME_CUSTOM_IS_BACK_COLOR_BRIGHT, 0, this.mUserId) == 1;
                    if (Settings.System.getIntForUser(this.mContentResolver, DB_THEME_CUSTOM_IS_MONO_STYLE, 1, this.mUserId) != 1) {
                        z = false;
                    }
                    this.mThemeCustomIsMonoStyle = z;
                    this.mThemeCustomSystemColorMode = Settings.System.getIntForUser(this.mContentResolver, DB_THEME_CUSTOM_SYSTEM_COLOR_MODE, 0, this.mUserId);
                    this.mThemeCustomSystemColorMode = this.mThemeCustomSystemColorMode == -1 ? 0 : this.mThemeCustomSystemColorMode;
                    this.mThemeCustomSystemColorPreMode = Settings.System.getIntForUser(this.mContentResolver, DB_THEME_CUSTOM_SYSTEM_COLOR_PRE_MODE, 0, this.mUserId);
                    this.mThemeCustomSystemColorPreMode = this.mThemeCustomSystemColorPreMode == -1 ? 0 : this.mThemeCustomSystemColorPreMode;
                    this.mThemeCustomIconColorMode = Settings.System.getIntForUser(this.mContentResolver, DB_THEME_CUSTOM_ICON_COLOR_MODE, 0, this.mUserId);
                    this.mThemeCustomIconColorMode = this.mThemeCustomIconColorMode == -1 ? 0 : this.mThemeCustomIconColorMode;
                    this.mThemeCustomIconColorPreMode = Settings.System.getIntForUser(this.mContentResolver, DB_THEME_CUSTOM_ICON_COLOR_PRE_MODE, 0, this.mUserId);
                    if (this.mThemeCustomIconColorPreMode != -1) {
                        i = this.mThemeCustomIconColorPreMode;
                    }
                    this.mThemeCustomIconColorPreMode = i;
                }
                VSlog.i("ThemeIconService", "initThemeCustomDb, mUserId = " + this.mUserId + ", mThemeCustomPrimaryColor = " + Integer.toHexString(this.mThemeCustomPrimaryColor) + ", mThemeCustomSecondaryColor = " + Integer.toHexString(this.mThemeCustomSecondaryColor) + ", mThemeCustomFillet = " + this.mThemeCustomFillet + ", mThemeCustomFilletLevel = " + this.mThemeCustomFilletLevel + ", mThemeCustomShadow = " + this.mThemeCustomShadow + ", mThemeCustomFontSize = " + this.mThemeCustomFontSize + ", mThemeCustomBackColor = " + Integer.toHexString(this.mThemeCustomBackColor) + ", mThemeCustomForeColor = " + Integer.toHexString(this.mThemeCustomForeColor) + ", mThemeCustomMainColor = " + Integer.toHexString(this.mThemeCustomMainColor) + ", mThemeCustomIsBackColorBright = " + this.mThemeCustomIsBackColorBright + ", mThemeCustomIsMonoStyle = " + this.mThemeCustomIsMonoStyle + ", mThemeCustomSystemColorMode = " + this.mThemeCustomSystemColorMode + ", mThemeCustomSystemColorPreMode = " + this.mThemeCustomSystemColorPreMode + ", mThemeCustomIconColorMode = " + this.mThemeCustomIconColorMode + ", mThemeCustomIconColorPreMode = " + this.mThemeCustomIconColorPreMode);
            }
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "init theme custom db error " + e);
        }
    }

    private void updateIconColorDb() {
        long token = Binder.clearCallingIdentity();
        try {
            try {
                if (this.mContentResolver != null) {
                    this.mUserId = getUserid();
                    Settings.System.putIntForUser(this.mContentResolver, DB_THEME_CUSTOM_BACK_COLOR, this.mThemeCustomBackColor, this.mUserId);
                    Settings.System.putIntForUser(this.mContentResolver, DB_THEME_CUSTOM_FORE_COLOR, this.mThemeCustomForeColor, this.mUserId);
                    Settings.System.putIntForUser(this.mContentResolver, DB_THEME_CUSTOM_MAIN_COLOR, this.mThemeCustomMainColor, this.mUserId);
                    int i = 1;
                    Settings.System.putIntForUser(this.mContentResolver, DB_THEME_CUSTOM_IS_BACK_COLOR_BRIGHT, this.mThemeCustomIsBackColorBright ? 1 : 0, this.mUserId);
                    ContentResolver contentResolver = this.mContentResolver;
                    if (!this.mThemeCustomIsMonoStyle) {
                        i = 0;
                    }
                    Settings.System.putIntForUser(contentResolver, DB_THEME_CUSTOM_IS_MONO_STYLE, i, this.mUserId);
                    VSlog.i("ThemeIconService", "updateIconColorDb");
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "updateIconColorDb  error,  " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void updateIconColorModeDb() {
        long token = Binder.clearCallingIdentity();
        try {
            try {
                if (this.mContentResolver != null) {
                    this.mUserId = getUserid();
                    Settings.System.putIntForUser(this.mContentResolver, DB_THEME_CUSTOM_ICON_COLOR_MODE, this.mThemeCustomIconColorMode, this.mUserId);
                    VSlog.i("ThemeIconService", "updateIconColorModeDb, mode = " + this.mThemeCustomIconColorMode);
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "updateIconColorModeDb  error,  " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void updateIconColorPreModeDb() {
        long token = Binder.clearCallingIdentity();
        try {
            try {
                if (this.mContentResolver != null) {
                    this.mUserId = getUserid();
                    Settings.System.putIntForUser(this.mContentResolver, DB_THEME_CUSTOM_ICON_COLOR_PRE_MODE, this.mThemeCustomIconColorPreMode, this.mUserId);
                    VSlog.i("ThemeIconService", "updateIconColorPreModeDb, preMode = " + this.mThemeCustomIconColorPreMode);
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "updateIconColorPreModeDb  error,  " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void updateThemeCustomSystemColorDb() {
        long token = Binder.clearCallingIdentity();
        try {
            try {
                if (this.mContentResolver != null) {
                    this.mUserId = getUserid();
                    Settings.System.putIntForUser(this.mContentResolver, "theme_custom_primary_color", this.mThemeCustomPrimaryColor, this.mUserId);
                    Settings.System.putIntForUser(this.mContentResolver, "theme_custom_secondary_color", this.mThemeCustomSecondaryColor, this.mUserId);
                    VSlog.i("ThemeIconService", "updateThemeCustomSystemColorDb");
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "updateThemeCustomSystemColorDb  error,  " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void updateSystemColorModeDb() {
        long token = Binder.clearCallingIdentity();
        try {
            try {
                if (this.mContentResolver != null) {
                    this.mUserId = getUserid();
                    Settings.System.putIntForUser(this.mContentResolver, DB_THEME_CUSTOM_SYSTEM_COLOR_MODE, this.mThemeCustomSystemColorMode, this.mUserId);
                    VSlog.i("ThemeIconService", "updateSystemColorModeDb, mode = " + this.mThemeCustomSystemColorMode);
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "updateSystemColorModeDb  error,  " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void updateSystemColorPreModeDb() {
        long token = Binder.clearCallingIdentity();
        try {
            try {
                if (this.mContentResolver != null) {
                    this.mUserId = getUserid();
                    Settings.System.putIntForUser(this.mContentResolver, DB_THEME_CUSTOM_SYSTEM_COLOR_PRE_MODE, this.mThemeCustomSystemColorPreMode, this.mUserId);
                    VSlog.i("ThemeIconService", "updateSystemColorPreModeDb, preMode = " + this.mThemeCustomSystemColorPreMode);
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "updateSystemColorPreModeDb  error,  " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void updateThemeCustomSystemFilletDb(boolean isUpateConfig) {
        long token = Binder.clearCallingIdentity();
        try {
            try {
                if (this.mContentResolver != null) {
                    this.mUserId = getUserid();
                    Settings.System.putIntForUser(this.mContentResolver, DB_THEME_CUSTOM_FILLET_LEVEL, this.mThemeCustomFilletLevel, this.mUserId);
                    Settings.System.putIntForUser(this.mContentResolver, "theme_custom_fillet", this.mThemeCustomFillet, this.mUserId);
                    if (isUpateConfig) {
                        updateThemeCustomConfig();
                    }
                    VSlog.i("ThemeIconService", "updateThemeCustomSystemFilletDb");
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "updateThemeCustomSystemFilletDb  error,  " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void updateThemeCustomSystemShadowDb() {
        long token = Binder.clearCallingIdentity();
        try {
            try {
                if (this.mContentResolver != null) {
                    this.mUserId = getUserid();
                    Settings.System.putIntForUser(this.mContentResolver, "theme_custom_shadow", this.mThemeCustomShadow, this.mUserId);
                    if (this.DEBUG_THEME_CUSTOM) {
                        VSlog.i("ThemeIconService", "updateThemeCustomSystemShadowDb");
                    }
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "updateThemeCustomSystemShadowDb  error,  " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void updateThemeCustomSystemFontSizeDb() {
        long token = Binder.clearCallingIdentity();
        try {
            try {
                if (this.mContentResolver != null) {
                    this.mUserId = getUserid();
                    Settings.System.putIntForUser(this.mContentResolver, "theme_custom_font_size", this.mThemeCustomFontSize, this.mUserId);
                    if (this.DEBUG_THEME_CUSTOM) {
                        VSlog.i("ThemeIconService", "updateThemeCustomSystemFontSizeDb");
                    }
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "updateThemeCustomSystemFontSizeDb  error,  " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private long getPrimaryColorParam() {
        return (this.mThemeCustomPrimaryColor << 0) & FLAG_THEME_CUSTOM_PRIMARY_COLOR;
    }

    private long getSecondaryColorParam() {
        return (this.mThemeCustomSecondaryColor << 24) & FLAG_THEME_CUSTOM_SECONDAR_COLOR;
    }

    private long getModeParam() {
        return (this.mThemeCustomSystemColorMode << 48) & FLAG_THEME_CUSTOM_MODE;
    }

    private long getFilletParam() {
        return (this.mThemeCustomFillet << 56) & FLAG_THEME_CUSTOM_FILLET;
    }

    private void updateThemeCustomConfig() {
        try {
            long params = getPrimaryColorParam() | getSecondaryColorParam() | getModeParam() | getFilletParam();
            VivoGlobalThemeManager.updateThemeParameterConfiguration(params);
            VSlog.i("ThemeIconService", "updateThemeCustomConfig, params = " + Long.toHexString(params));
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "updateThemeCustomConfig error", e);
        }
    }

    private boolean isSystemColorCallbackRegistered(ISystemColorChangeCallback callback, int userId) {
        RemoteCallbackList<ISystemColorChangeCallback> systemColorListener;
        try {
            synchronized (this.mSystemColorLock) {
                if (this.mSystemColorListeners.contains(userId) && (systemColorListener = this.mSystemColorListeners.get(userId)) != null) {
                    int i = systemColorListener.beginBroadcast();
                    while (true) {
                        int i2 = i - 1;
                        if (i > 0) {
                            ISystemColorChangeCallback listener = systemColorListener.getBroadcastItem(i2);
                            if (listener != null && callback.asBinder() == listener.asBinder()) {
                                systemColorListener.finishBroadcast();
                                return true;
                            }
                            i = i2;
                        } else {
                            systemColorListener.finishBroadcast();
                            break;
                        }
                    }
                }
                return false;
            }
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "isSystemColorCallbackRegistered e = " + e);
            return false;
        }
    }

    public boolean registerSystemColorChangeListener(ISystemColorChangeCallback callback) {
        boolean zRegister;
        if (callback == null || !checkIsSupportThemeCustom()) {
            return false;
        }
        int userId = this.mUserId;
        if (isSystemColorCallbackRegistered(callback, userId)) {
            return false;
        }
        if (this.DEBUG_THEME_CUSTOM) {
            VSlog.i("ThemeIconService", "registerSystemColorChangeListener, callback = " + callback + ", userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId));
        }
        try {
            synchronized (this.mSystemColorLock) {
                if (!this.mSystemColorListeners.contains(userId)) {
                    this.mSystemColorListeners.put(userId, new RemoteCallbackList<>());
                }
                zRegister = this.mSystemColorListeners.get(userId).register(callback);
            }
            return zRegister;
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "registerSystemColorChangeListener e = " + e);
            return false;
        }
    }

    public boolean unregisterSystemColorChangeListener(ISystemColorChangeCallback callback) {
        RemoteCallbackList<ISystemColorChangeCallback> systemColorListener;
        RemoteCallbackList<ISystemColorChangeCallback> systemColorListener2;
        if (callback == null || !checkIsSupportThemeCustom()) {
            return false;
        }
        int userId = this.mUserId;
        if (this.DEBUG_THEME_CUSTOM) {
            VSlog.i("ThemeIconService", "unregisterSystemColorChangeListener, callback = " + callback + ", userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId));
        }
        try {
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "unregisterSystemColorChangeListener e = " + e);
        }
        synchronized (this.mSystemColorLock) {
            if (this.mSystemColorListeners.contains(userId) && (systemColorListener2 = this.mSystemColorListeners.get(userId)) != null && systemColorListener2.unregister(callback)) {
                return true;
            }
            for (int i = 0; i < this.mSystemColorListeners.size(); i++) {
                if (this.mSystemColorListeners.keyAt(i) != userId && (systemColorListener = this.mSystemColorListeners.valueAt(i)) != null && systemColorListener.unregister(callback)) {
                    return true;
                }
            }
            return false;
        }
    }

    private void notifySystemColorChanged() {
        RemoteCallbackList<ISystemColorChangeCallback> systemColorListener;
        int userId = this.mUserId;
        try {
            synchronized (this.mSystemColorLock) {
                if (this.mSystemColorListeners.contains(userId) && (systemColorListener = this.mSystemColorListeners.get(userId)) != null) {
                    int i = systemColorListener.beginBroadcast();
                    while (true) {
                        int i2 = i - 1;
                        if (i <= 0) {
                            break;
                        }
                        try {
                            ISystemColorChangeCallback callback = systemColorListener.getBroadcastItem(i2);
                            if (callback != null) {
                                callback.onSystemColorChanged(this.mThemeCustomSystemColorMode, this.mThemeCustomPrimaryColor, this.mThemeCustomSecondaryColor);
                                if (this.DEBUG_THEME_CUSTOM) {
                                    VSlog.i("ThemeIconService", "notifySystemColorChanged, callback = " + callback + ", mode = " + this.mThemeCustomSystemColorMode + ", primaryColor = " + this.mThemeCustomPrimaryColor + ", secondaryColor = " + this.mThemeCustomSecondaryColor + ", userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId) + ", i = " + String.valueOf(i2));
                                }
                            }
                        } catch (Exception e) {
                            VSlog.e("ThemeIconService", "notifySystemColorChanged userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId) + ", i = " + String.valueOf(i2) + ", e = " + e);
                        }
                        i = i2;
                    }
                    systemColorListener.finishBroadcast();
                }
            }
        } catch (Exception e2) {
            VSlog.e("ThemeIconService", "notifySystemColorChanged e = " + e2);
        }
    }

    private boolean isSystemColorWheelCallbackRegistered(ISystemColorWheelChangeCallback callback, int userId) {
        RemoteCallbackList<ISystemColorWheelChangeCallback> systemColorWheelListener;
        try {
            synchronized (this.mSystemColorWheelLock) {
                if (this.mSystemColorWheelListeners.contains(userId) && (systemColorWheelListener = this.mSystemColorWheelListeners.get(userId)) != null) {
                    int i = systemColorWheelListener.beginBroadcast();
                    while (true) {
                        int i2 = i - 1;
                        if (i > 0) {
                            ISystemColorWheelChangeCallback listener = systemColorWheelListener.getBroadcastItem(i2);
                            if (listener != null && callback.asBinder() == listener.asBinder()) {
                                systemColorWheelListener.finishBroadcast();
                                return true;
                            }
                            i = i2;
                        } else {
                            systemColorWheelListener.finishBroadcast();
                            break;
                        }
                    }
                }
                return false;
            }
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "isSystemColorWheelCallbackRegistered e = " + e);
            return false;
        }
    }

    public boolean registerSystemColorWheelChangeListener(ISystemColorWheelChangeCallback callback) {
        boolean zRegister;
        if (callback == null || !checkIsSupportThemeCustomOS4_0()) {
            return false;
        }
        int userId = this.mUserId;
        if (isSystemColorWheelCallbackRegistered(callback, userId)) {
            return false;
        }
        if (this.DEBUG_THEME_CUSTOM) {
            VSlog.i("ThemeIconService", "registerSystemColorWheelChangeListener, callback = " + callback + ", userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId));
        }
        try {
            synchronized (this.mSystemColorWheelLock) {
                if (!this.mSystemColorWheelListeners.contains(userId)) {
                    this.mSystemColorWheelListeners.put(userId, new RemoteCallbackList<>());
                }
                zRegister = this.mSystemColorWheelListeners.get(userId).register(callback);
            }
            return zRegister;
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "registerSystemColorWheelChangeListener e = " + e);
            return false;
        }
    }

    public boolean unregisterSystemColorWheelChangeListener(ISystemColorWheelChangeCallback callback) {
        RemoteCallbackList<ISystemColorWheelChangeCallback> systemColorWheelListener;
        RemoteCallbackList<ISystemColorWheelChangeCallback> systemColorWheelListener2;
        if (callback == null || !checkIsSupportThemeCustomOS4_0()) {
            return false;
        }
        int userId = this.mUserId;
        if (this.DEBUG_THEME_CUSTOM) {
            VSlog.i("ThemeIconService", "unregisterSystemColorWheelChangeListener, callback = " + callback + ", userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId));
        }
        try {
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "unregisterSystemColorWheelChangeListener e = " + e);
        }
        synchronized (this.mSystemColorWheelLock) {
            if (this.mSystemColorWheelListeners.contains(userId) && (systemColorWheelListener2 = this.mSystemColorWheelListeners.get(userId)) != null && systemColorWheelListener2.unregister(callback)) {
                return true;
            }
            for (int i = 0; i < this.mSystemColorWheelListeners.size(); i++) {
                if (this.mSystemColorWheelListeners.keyAt(i) != userId && (systemColorWheelListener = this.mSystemColorWheelListeners.valueAt(i)) != null && systemColorWheelListener.unregister(callback)) {
                    return true;
                }
            }
            return false;
        }
    }

    private void notifySystemColorWheelChanged() {
        RemoteCallbackList<ISystemColorWheelChangeCallback> systemColorWheelListener;
        int userId = this.mUserId;
        try {
            synchronized (this.mSystemColorWheelLock) {
                if (this.mSystemColorWheelListeners.contains(userId) && (systemColorWheelListener = this.mSystemColorWheelListeners.get(userId)) != null) {
                    int i = systemColorWheelListener.beginBroadcast();
                    while (true) {
                        int i2 = i - 1;
                        if (i <= 0) {
                            break;
                        }
                        try {
                            ISystemColorWheelChangeCallback callback = systemColorWheelListener.getBroadcastItem(i2);
                            if (callback != null) {
                                callback.onSystemColorWheelChanged(this.mThemeCustomSystemColorMode, this.mThemeCustomColorWheel);
                                if (this.DEBUG_THEME_CUSTOM) {
                                    VSlog.i("ThemeIconService", "notifySystemColorWheelChanged, callback = " + callback + ", mode = " + this.mThemeCustomSystemColorMode + ", primaryColor = " + this.mThemeCustomPrimaryColor + ", userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId) + ", i = " + String.valueOf(i2) + ", mThemeCustomColorWheel = " + (this.mThemeCustomColorWheel != null ? Arrays.toString(this.mThemeCustomColorWheel) : "null"));
                                }
                            }
                        } catch (Exception e) {
                            VSlog.e("ThemeIconService", "notifySystemColorWheelChanged userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId) + ", i = " + String.valueOf(i2) + ", e = " + e);
                        }
                        i = i2;
                    }
                    systemColorWheelListener.finishBroadcast();
                }
            }
        } catch (Exception e2) {
            VSlog.e("ThemeIconService", "notifySystemColorWheelChanged e = " + e2);
        }
    }

    private boolean isSystemColorExtCallbackRegistered(ISystemColorChangeExtCallback callback, int userId) {
        RemoteCallbackList<ISystemColorChangeExtCallback> systemColorExtListener;
        try {
            synchronized (this.mSystemColorExtLock) {
                if (this.mSystemColorExtListeners.contains(userId) && (systemColorExtListener = this.mSystemColorExtListeners.get(userId)) != null) {
                    int i = systemColorExtListener.beginBroadcast();
                    while (true) {
                        int i2 = i - 1;
                        if (i > 0) {
                            ISystemColorChangeExtCallback listener = systemColorExtListener.getBroadcastItem(i2);
                            if (listener != null && callback.asBinder() == listener.asBinder()) {
                                systemColorExtListener.finishBroadcast();
                                return true;
                            }
                            i = i2;
                        } else {
                            systemColorExtListener.finishBroadcast();
                            break;
                        }
                    }
                }
                return false;
            }
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "isSystemColorExtCallbackRegistered e = " + e);
            return false;
        }
    }

    public boolean registerSystemColorExtChangeListener(ISystemColorChangeExtCallback callback) {
        boolean zRegister;
        if (callback == null || !checkIsSupportThemeCustom()) {
            return false;
        }
        int userId = this.mUserId;
        if (isSystemColorExtCallbackRegistered(callback, userId)) {
            return false;
        }
        if (this.DEBUG_THEME_CUSTOM) {
            VSlog.i("ThemeIconService", "registerSystemColorExtChangeListener, callback = " + callback + ", userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId));
        }
        try {
            synchronized (this.mSystemColorExtLock) {
                if (!this.mSystemColorExtListeners.contains(userId)) {
                    this.mSystemColorExtListeners.put(userId, new RemoteCallbackList<>());
                }
                zRegister = this.mSystemColorExtListeners.get(userId).register(callback);
            }
            return zRegister;
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "registerSystemColorExtChangeListener e = " + e);
            return false;
        }
    }

    public boolean unregisterSystemColorExtChangeListener(ISystemColorChangeExtCallback callback) {
        RemoteCallbackList<ISystemColorChangeExtCallback> systemColorExtListener;
        RemoteCallbackList<ISystemColorChangeExtCallback> systemColorExtListener2;
        if (callback == null || !checkIsSupportThemeCustom()) {
            return false;
        }
        int userId = this.mUserId;
        if (this.DEBUG_THEME_CUSTOM) {
            VSlog.i("ThemeIconService", "unregisterSystemColorExtChangeListener, callback = " + callback + ", userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId));
        }
        try {
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "unregisterSystemColorExtChangeListener e = " + e);
        }
        synchronized (this.mSystemColorExtLock) {
            if (this.mSystemColorExtListeners.contains(userId) && (systemColorExtListener2 = this.mSystemColorExtListeners.get(userId)) != null && systemColorExtListener2.unregister(callback)) {
                return true;
            }
            for (int i = 0; i < this.mSystemColorExtListeners.size(); i++) {
                if (this.mSystemColorExtListeners.keyAt(i) != userId && (systemColorExtListener = this.mSystemColorExtListeners.valueAt(i)) != null && systemColorExtListener.unregister(callback)) {
                    return true;
                }
            }
            return false;
        }
    }

    private void notifySystemColorExtChanged(boolean changedByNight) {
        RemoteCallbackList<ISystemColorChangeExtCallback> systemColorExtListener;
        int userId = this.mUserId;
        try {
            synchronized (this.mSystemColorExtLock) {
                if (this.mSystemColorExtListeners.contains(userId) && (systemColorExtListener = this.mSystemColorExtListeners.get(userId)) != null) {
                    int i = systemColorExtListener.beginBroadcast();
                    while (true) {
                        int i2 = i - 1;
                        if (i <= 0) {
                            break;
                        }
                        try {
                            ISystemColorChangeExtCallback callback = systemColorExtListener.getBroadcastItem(i2);
                            if (callback != null) {
                                callback.onSystemColorChangedExt(this.mThemeCustomSystemColorMode, this.mThemeCustomPrimaryColor, this.mThemeCustomSecondaryColor, changedByNight);
                                if (this.DEBUG_THEME_CUSTOM) {
                                    VSlog.i("ThemeIconService", "notifySystemColorExtChanged, callback = " + callback + ", mode = " + this.mThemeCustomSystemColorMode + ", primaryColor = " + this.mThemeCustomPrimaryColor + ", secondaryColor = " + this.mThemeCustomSecondaryColor + ", notifyExt = " + changedByNight + ", userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId) + ", i = " + String.valueOf(i2));
                                }
                            }
                        } catch (Exception e) {
                            VSlog.e("ThemeIconService", "notifySystemColorExtChanged userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId) + ", i = " + String.valueOf(i2) + ", e = " + e);
                        }
                        i = i2;
                    }
                    systemColorExtListener.finishBroadcast();
                }
            }
        } catch (Exception e2) {
            VSlog.e("ThemeIconService", "notifySystemColorExtChanged e = " + e2);
        }
    }

    private boolean isIconColorCallbackRegistered(IIconColorChangeCallback callback, int userId) {
        RemoteCallbackList<IIconColorChangeCallback> iconColorListener;
        try {
            synchronized (this.mIconColorLock) {
                if (this.mIconColorListeners.contains(userId) && (iconColorListener = this.mIconColorListeners.get(userId)) != null) {
                    int i = iconColorListener.beginBroadcast();
                    while (true) {
                        int i2 = i - 1;
                        if (i > 0) {
                            IIconColorChangeCallback listener = iconColorListener.getBroadcastItem(i2);
                            if (listener != null && callback.asBinder() == listener.asBinder()) {
                                iconColorListener.finishBroadcast();
                                return true;
                            }
                            i = i2;
                        } else {
                            iconColorListener.finishBroadcast();
                            break;
                        }
                    }
                }
                return false;
            }
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "isIconColorCallbackRegistered e = " + e);
            return false;
        }
    }

    public boolean registerIconColorChangeListener(IIconColorChangeCallback callback) {
        boolean zRegister;
        if (callback == null || !checkIsSupportThemeCustom()) {
            return false;
        }
        int userId = this.mUserId;
        if (isIconColorCallbackRegistered(callback, userId)) {
            return false;
        }
        if (this.DEBUG_THEME_CUSTOM) {
            VSlog.i("ThemeIconService", "registerIconColorChangeListener, callback = " + callback + ", userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId));
        }
        try {
            synchronized (this.mIconColorLock) {
                if (!this.mIconColorListeners.contains(userId)) {
                    this.mIconColorListeners.put(userId, new RemoteCallbackList<>());
                }
                zRegister = this.mIconColorListeners.get(userId).register(callback);
            }
            return zRegister;
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "registerIconColorChangeListener e = " + e);
            return false;
        }
    }

    public boolean unregisterIconColorChangeListener(IIconColorChangeCallback callback) {
        RemoteCallbackList<IIconColorChangeCallback> iconColorListener;
        RemoteCallbackList<IIconColorChangeCallback> iconColorListener2;
        if (callback == null || !checkIsSupportThemeCustom()) {
            return false;
        }
        int userId = this.mUserId;
        if (this.DEBUG_THEME_CUSTOM) {
            VSlog.i("ThemeIconService", "unregisterIconColorChangeListener, callback = " + callback + ", userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId));
        }
        try {
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "unregisterIconColorChangeListener e = " + e);
        }
        synchronized (this.mIconColorLock) {
            if (this.mIconColorListeners.contains(userId) && (iconColorListener2 = this.mIconColorListeners.get(userId)) != null && iconColorListener2.unregister(callback)) {
                return true;
            }
            for (int i = 0; i < this.mIconColorListeners.size(); i++) {
                if (this.mIconColorListeners.keyAt(i) != userId && (iconColorListener = this.mIconColorListeners.valueAt(i)) != null && iconColorListener.unregister(callback)) {
                    return true;
                }
            }
            return false;
        }
    }

    private void notifyIconColorChanged() {
        RemoteCallbackList<IIconColorChangeCallback> iconColorListener;
        int userId = this.mUserId;
        try {
            synchronized (this.mIconColorLock) {
                if (this.mIconColorListeners.contains(userId) && (iconColorListener = this.mIconColorListeners.get(userId)) != null) {
                    int i = iconColorListener.beginBroadcast();
                    while (true) {
                        int i2 = i - 1;
                        if (i <= 0) {
                            break;
                        }
                        try {
                            IIconColorChangeCallback callback = iconColorListener.getBroadcastItem(i2);
                            if (callback != null) {
                                callback.onIconColorChanged(this.mThemeCustomIconColorMode, this.mThemeCustomBackColor, this.mThemeCustomForeColor, this.mThemeCustomMainColor, this.mThemeCustomIsBackColorBright, this.mThemeCustomIsMonoStyle);
                                if (this.DEBUG_THEME_CUSTOM) {
                                    VSlog.i("ThemeIconService", "notifyIconColorChanged, callback = " + callback + ", mode = " + this.mThemeCustomIconColorMode + ", backColor = " + this.mThemeCustomBackColor + ", foreColor = " + this.mThemeCustomForeColor + ", mainColor = " + this.mThemeCustomMainColor + ", isBackColorBright = " + this.mThemeCustomIsBackColorBright + ", isMonoStyle = " + this.mThemeCustomIsMonoStyle + ", userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId) + ", i = " + String.valueOf(i2));
                                }
                            }
                        } catch (Exception e) {
                            VSlog.e("ThemeIconService", "notifyIconColorChanged userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId) + ", i = " + String.valueOf(i2) + ", e = " + e);
                        }
                        i = i2;
                    }
                    iconColorListener.finishBroadcast();
                }
            }
        } catch (Exception e2) {
            VSlog.e("ThemeIconService", "notifyIconColorChanged e = " + e2);
        }
    }

    private boolean isSystemFilletCallbackRegistered(ISystemFilletChangeCallback callback, int userId) {
        RemoteCallbackList<ISystemFilletChangeCallback> systemFilletListener;
        try {
            synchronized (this.mSystemFilletLock) {
                if (this.mSystemFilletListeners.contains(userId) && (systemFilletListener = this.mSystemFilletListeners.get(userId)) != null) {
                    int i = systemFilletListener.beginBroadcast();
                    while (true) {
                        int i2 = i - 1;
                        if (i > 0) {
                            ISystemFilletChangeCallback listener = systemFilletListener.getBroadcastItem(i2);
                            if (listener != null && callback.asBinder() == listener.asBinder()) {
                                systemFilletListener.finishBroadcast();
                                return true;
                            }
                            i = i2;
                        } else {
                            systemFilletListener.finishBroadcast();
                            break;
                        }
                    }
                }
                return false;
            }
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "isSystemFilletCallbackRegistered e = " + e);
            return false;
        }
    }

    public boolean registerSystemFilletChangeListener(ISystemFilletChangeCallback callback) {
        boolean zRegister;
        if (callback == null || !checkIsSupportThemeCustom()) {
            return false;
        }
        int userId = this.mUserId;
        if (isSystemFilletCallbackRegistered(callback, userId)) {
            return false;
        }
        if (this.DEBUG_THEME_CUSTOM) {
            VSlog.i("ThemeIconService", "registerSystemFilletChangeListener, callback = " + callback + ", userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId));
        }
        try {
            synchronized (this.mSystemFilletLock) {
                if (!this.mSystemFilletListeners.contains(userId)) {
                    this.mSystemFilletListeners.put(userId, new RemoteCallbackList<>());
                }
                zRegister = this.mSystemFilletListeners.get(userId).register(callback);
            }
            return zRegister;
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "registerSystemFilletChangeListener e = " + e);
            return false;
        }
    }

    public boolean unregisterSystemFilletChangeListener(ISystemFilletChangeCallback callback) {
        RemoteCallbackList<ISystemFilletChangeCallback> systemFilletListener;
        RemoteCallbackList<ISystemFilletChangeCallback> systemFilletListener2;
        if (callback == null || !checkIsSupportThemeCustom()) {
            return false;
        }
        int userId = this.mUserId;
        if (this.DEBUG_THEME_CUSTOM) {
            VSlog.i("ThemeIconService", "unregisterSystemFilletChangeListener, callback = " + callback + ", userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId));
        }
        try {
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "unregisterSystemFilletChangeListener e = " + e);
        }
        synchronized (this.mSystemFilletLock) {
            if (this.mSystemFilletListeners.contains(userId) && (systemFilletListener2 = this.mSystemFilletListeners.get(userId)) != null && systemFilletListener2.unregister(callback)) {
                return true;
            }
            for (int i = 0; i < this.mSystemFilletListeners.size(); i++) {
                if (this.mSystemFilletListeners.keyAt(i) != userId && (systemFilletListener = this.mSystemFilletListeners.valueAt(i)) != null && systemFilletListener.unregister(callback)) {
                    return true;
                }
            }
            return false;
        }
    }

    private void notifySystemFilletChanged() {
        RemoteCallbackList<ISystemFilletChangeCallback> systemFilletListener;
        int userId = this.mUserId;
        try {
            synchronized (this.mSystemFilletLock) {
                if (this.mSystemFilletListeners.contains(userId) && (systemFilletListener = this.mSystemFilletListeners.get(userId)) != null) {
                    int i = systemFilletListener.beginBroadcast();
                    while (true) {
                        int i2 = i - 1;
                        if (i <= 0) {
                            break;
                        }
                        try {
                            ISystemFilletChangeCallback callback = systemFilletListener.getBroadcastItem(i2);
                            if (callback != null) {
                                callback.onSystemFilletChanged(this.mThemeCustomFilletLevel, this.mThemeCustomFillet);
                                if (this.DEBUG_THEME_CUSTOM) {
                                    VSlog.i("ThemeIconService", "notifySystemFilletChanged, callback = " + callback + ", level = " + this.mThemeCustomFilletLevel + ", fillet = " + this.mThemeCustomFillet + ", userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId) + ", i = " + String.valueOf(i2));
                                }
                            }
                        } catch (Exception e) {
                            VSlog.e("ThemeIconService", "notifySystemFilletChanged userId = " + String.valueOf(userId) + ", themeCustomUserId = " + String.valueOf(this.mThemeCustomUserId) + ", i = " + String.valueOf(i2) + ", e = " + e);
                        }
                        i = i2;
                    }
                    systemFilletListener.finishBroadcast();
                }
            }
        } catch (Exception e2) {
            VSlog.e("ThemeIconService", "notifySystemFilletChanged e = " + e2);
        }
    }

    private boolean isSystemShadowCallbackRegistered(ISystemShadowChangeCallback callback) {
        synchronized (this.mSystemShadowLock) {
            int i = this.mSystemShadowListener.beginBroadcast();
            while (true) {
                int i2 = i - 1;
                if (i > 0) {
                    ISystemShadowChangeCallback listener = this.mSystemShadowListener.getBroadcastItem(i2);
                    if (listener != null && callback.asBinder() == listener.asBinder()) {
                        this.mSystemShadowListener.finishBroadcast();
                        return true;
                    }
                    i = i2;
                } else {
                    this.mSystemShadowListener.finishBroadcast();
                    return false;
                }
            }
        }
    }

    public boolean registerSystemShadowChangeListener(ISystemShadowChangeCallback callback) {
        boolean zRegister;
        if (callback == null || !checkIsSupportThemeCustom() || isSystemShadowCallbackRegistered(callback)) {
            return false;
        }
        synchronized (this.mSystemShadowLock) {
            if (this.DEBUG_THEME_CUSTOM) {
                VSlog.i("ThemeIconService", "registerSystemShadowChangeListener, callback = " + callback);
            }
            zRegister = this.mSystemShadowListener.register(callback);
        }
        return zRegister;
    }

    public boolean unregisterSystemShadowChangeListener(ISystemShadowChangeCallback callback) {
        boolean zUnregister;
        if (callback == null || !checkIsSupportThemeCustom()) {
            return false;
        }
        synchronized (this.mSystemShadowLock) {
            if (this.DEBUG_THEME_CUSTOM) {
                VSlog.i("ThemeIconService", "unregisterSystemShadowChangeListener, callback = " + callback);
            }
            zUnregister = this.mSystemShadowListener.unregister(callback);
        }
        return zUnregister;
    }

    private void notifySystemShadowChanged() {
        synchronized (this.mSystemShadowLock) {
            int i = this.mSystemShadowListener.beginBroadcast();
            while (true) {
                int i2 = i - 1;
                if (i > 0) {
                    ISystemShadowChangeCallback callback = this.mSystemShadowListener.getBroadcastItem(i2);
                    if (callback != null) {
                        try {
                            callback.onSystemShadowChanged(this.mThemeCustomShadow);
                            if (this.DEBUG_THEME_CUSTOM) {
                                VSlog.i("ThemeIconService", "notifySystemShadowChanged, callback = " + callback + ", shadow = " + this.mThemeCustomShadow);
                            }
                        } catch (Exception e) {
                            VSlog.e("ThemeIconService", "notifySystemShadowChanged " + e);
                        }
                    }
                    i = i2;
                } else {
                    this.mSystemShadowListener.finishBroadcast();
                }
            }
        }
    }

    private boolean isSystemFontSizeCallbackRegistered(ISystemFontSizeChangeCallback callback) {
        synchronized (this.mSystemFontSizeLock) {
            int i = this.mSystemFontSizeListener.beginBroadcast();
            while (true) {
                int i2 = i - 1;
                if (i > 0) {
                    ISystemFontSizeChangeCallback listener = this.mSystemFontSizeListener.getBroadcastItem(i2);
                    if (listener != null && callback.asBinder() == listener.asBinder()) {
                        this.mSystemFontSizeListener.finishBroadcast();
                        return true;
                    }
                    i = i2;
                } else {
                    this.mSystemFontSizeListener.finishBroadcast();
                    return false;
                }
            }
        }
    }

    public boolean registerSystemFontSizeChangeListener(ISystemFontSizeChangeCallback callback) {
        boolean zRegister;
        if (callback == null || !checkIsSupportThemeCustom() || isSystemFontSizeCallbackRegistered(callback)) {
            return false;
        }
        synchronized (this.mSystemFontSizeLock) {
            if (this.DEBUG_THEME_CUSTOM) {
                VSlog.i("ThemeIconService", "registerSystemFontSizeChangeListener, callback = " + callback);
            }
            zRegister = this.mSystemFontSizeListener.register(callback);
        }
        return zRegister;
    }

    public boolean unregisterSystemFontSizeChangeListener(ISystemFontSizeChangeCallback callback) {
        boolean zUnregister;
        if (callback == null || !checkIsSupportThemeCustom()) {
            return false;
        }
        synchronized (this.mSystemFontSizeLock) {
            if (this.DEBUG_THEME_CUSTOM) {
                VSlog.i("ThemeIconService", "unregisterSystemFontSizeChangeListener, callback = " + callback);
            }
            zUnregister = this.mSystemFontSizeListener.unregister(callback);
        }
        return zUnregister;
    }

    private void notifySystemFontSizeChanged() {
        synchronized (this.mSystemFontSizeLock) {
            int i = this.mSystemFontSizeListener.beginBroadcast();
            while (true) {
                int i2 = i - 1;
                if (i > 0) {
                    ISystemFontSizeChangeCallback callback = this.mSystemFontSizeListener.getBroadcastItem(i2);
                    if (callback != null) {
                        try {
                            callback.onSystemFontSizeChanged(this.mThemeCustomFontSize);
                            if (this.DEBUG_THEME_CUSTOM) {
                                VSlog.i("ThemeIconService", "notifySystemFontSizeChanged, callback = " + callback + ", fontSize = " + this.mThemeCustomFontSize);
                            }
                        } catch (Exception e) {
                            VSlog.e("ThemeIconService", "notifySystemFontSizeChanged " + e);
                        }
                    }
                    i = i2;
                } else {
                    this.mSystemFontSizeListener.finishBroadcast();
                }
            }
        }
    }

    private void getThemeCustomStringList() throws IllegalAccessException, IllegalArgumentException {
        if (this.mConfigurationManager != null) {
            this.mStringListThemeCustomPrimaryColor = this.mConfigurationManager.getStringList(STR_THEME_CUSTOM_REFERENCE_TABLE, "theme_custom_primary_color");
            this.mStringListThemeCustomSecondaryColor = this.mConfigurationManager.getStringList(STR_THEME_CUSTOM_REFERENCE_TABLE, "theme_custom_secondary_color");
            this.mStringListThemeCustomFillet = this.mConfigurationManager.getStringList(STR_THEME_CUSTOM_REFERENCE_TABLE, "theme_custom_fillet");
            this.mStringListThemeCustomShadow = this.mConfigurationManager.getStringList(STR_THEME_CUSTOM_REFERENCE_TABLE, "theme_custom_shadow");
            this.mStringListThemeCustomFontSize = this.mConfigurationManager.getStringList(STR_THEME_CUSTOM_REFERENCE_TABLE, "theme_custom_font_size");
            if (this.mStringListThemeCustomPrimaryColor != null) {
                this.mThemeCustomPrimaryColorList = this.mStringListThemeCustomPrimaryColor.getValues();
            }
            if (this.mStringListThemeCustomSecondaryColor != null) {
                this.mThemeCustomSecondaryColorList = this.mStringListThemeCustomSecondaryColor.getValues();
            }
            if (this.mStringListThemeCustomFillet != null) {
                this.mThemeCustomFilletList = this.mStringListThemeCustomFillet.getValues();
            }
            if (this.mStringListThemeCustomShadow != null) {
                this.mThemeCustomShadowList = this.mStringListThemeCustomShadow.getValues();
            }
            if (this.mStringListThemeCustomFontSize != null) {
                this.mThemeCustomFontSizeList = this.mStringListThemeCustomFontSize.getValues();
            }
            initCustomSysAndAppResMap(this.mThemeCustomPrimaryColorList, "color", "theme_custom_primary_color");
            initCustomSysAndAppResMap(this.mThemeCustomSecondaryColorList, "color", "theme_custom_secondary_color");
            initCustomSysAndAppResMap(this.mThemeCustomFilletList, TYPE_DIMEN, "theme_custom_fillet");
            if (this.DEBUG_THEME_CUSTOM) {
                VSlog.i("ThemeIconService", "getThemeCustomStringList, mThemeCustomPrimaryColorList = " + this.mThemeCustomPrimaryColorList + ", mThemeCustomSecondaryColorList = " + this.mThemeCustomSecondaryColorList + ", mThemeCustomFilletList = " + this.mThemeCustomFilletList + ", mThemeCustomShadowList = " + this.mThemeCustomShadowList + ", mThemeCustomFontSizeList = " + this.mThemeCustomFontSizeList);
            }
        }
    }

    private void registerThemeCustomObserver() {
        if (this.mConfigurationManager != null) {
            this.mConfigurationManager.registerObserver(this.mThemeCustomPrimaryColorList, this.themeCustomPrimaryColorObserver);
            this.mConfigurationManager.registerObserver(this.mThemeCustomSecondaryColorList, this.themeCustomSecondaryColorObserver);
            this.mConfigurationManager.registerObserver(this.mThemeCustomFilletList, this.themeCustomFilletObserver);
            this.mConfigurationManager.registerObserver(this.mThemeCustomShadowList, this.themeCustomShadowObserver);
            this.mConfigurationManager.registerObserver(this.mThemeCustomFontSizeList, this.themeCustomFontSizeObserver);
        }
    }

    private boolean isInlineThemeCustomConfiExists() {
        return this.mThemeCustomPrimaryColorList == null || !this.mThemeCustomPrimaryColorList.isEmpty() || this.mThemeCustomSecondaryColorList == null || !this.mThemeCustomSecondaryColorList.isEmpty() || this.mThemeCustomFilletList == null || !this.mThemeCustomFilletList.isEmpty() || this.mThemeCustomShadowList == null || !this.mThemeCustomShadowList.isEmpty() || this.mThemeCustomFontSizeList == null || !this.mThemeCustomFontSizeList.isEmpty();
    }

    private void parseLocalThemeCustomConfig() throws Resources.NotFoundException {
        String str;
        int flag;
        String item;
        String item2 = "theme_custom_primary_color";
        if (!isInlineThemeCustomConfiExists()) {
            try {
                XmlResourceParser xmlParser = this.mContext.getResources().getXml(51576843);
                boolean isParseSuccess = false;
                String parasType = "theme_custom_fillet";
                String type = "color";
                int flag2 = 0;
                while (true) {
                    int xmlEventType = xmlParser.next();
                    if (xmlEventType == 1) {
                        break;
                    }
                    if (xmlEventType != 2) {
                        str = item2;
                        flag = flag2;
                    } else if ("list".equals(xmlParser.getName())) {
                        if (isParseSuccess) {
                            isParseSuccess = false;
                        }
                        String list = xmlParser.getAttributeValue(0);
                        if (list == null) {
                            str = item2;
                            flag = flag2;
                        } else if ("theme_custom_fillet".equals(list)) {
                            flag2 = 16;
                            type = TYPE_DIMEN;
                            parasType = list;
                            isParseSuccess = true;
                        } else if ("theme_custom_secondary_color".equals(list)) {
                            flag2 = 17;
                            type = "color";
                            parasType = list;
                            isParseSuccess = true;
                        } else {
                            flag = flag2;
                            if (list.startsWith(item2)) {
                                String flagStr = list.substring(item2.length() + 1);
                                if (flagStr != null) {
                                    try {
                                        flag2 = Integer.valueOf(flagStr).intValue();
                                        type = "color";
                                        parasType = list;
                                        isParseSuccess = true;
                                    } catch (NumberFormatException e) {
                                        String str2 = item2;
                                        VSlog.e("ThemeIconService", "parseLocalThemeCustomConfig list = " + list + ", e = " + e);
                                        flag2 = flag;
                                        item2 = str2;
                                    }
                                } else {
                                    flag2 = flag;
                                }
                            } else {
                                str = item2;
                                if (list.startsWith(STR_THEME_CUSTOM_NEUTRAL_COLOR)) {
                                    String flagStr2 = list.substring(STR_THEME_CUSTOM_NEUTRAL_COLOR.length() + 1);
                                    if (flagStr2 == null) {
                                        flag2 = flag;
                                        item2 = str;
                                    } else {
                                        try {
                                            flag2 = Integer.valueOf(flagStr2).intValue() + 5;
                                            type = "color";
                                            parasType = list;
                                            isParseSuccess = true;
                                            item2 = str;
                                        } catch (NumberFormatException e2) {
                                            VSlog.e("ThemeIconService", "parseLocalThemeCustomConfig list = " + list + ", e = " + e2);
                                            flag2 = flag;
                                            item2 = str;
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        str = item2;
                        flag = flag2;
                        if (isParseSuccess && TAG_XML_ITEM.equals(xmlParser.getName()) && (item = xmlParser.getAttributeValue(0)) != null && !item.isEmpty()) {
                            try {
                                addResIdOrNameToMap(item, type, parasType, getClassType(type));
                            } catch (Exception e3) {
                            }
                        }
                    }
                    flag2 = flag;
                    item2 = str;
                }
            } catch (Exception e4) {
                VSlog.e("ThemeIconService", "parseLocalThemeCustomConfig " + e4);
            }
            VSlog.i("ThemeIconService", "parseLocalThemeCustomConfig, mThemeCustomSysResIdMap = " + this.mThemeCustomSysResIdMap);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initCustomSysAndAppResMap(List<String> list, String type, String parasType) throws IllegalAccessException, IllegalArgumentException {
        if (list != null && !list.isEmpty()) {
            for (String resName : list) {
                if (resName != null && !resName.isEmpty()) {
                    addResIdOrNameToMap(resName, type, parasType, getClassType(type));
                }
            }
        }
    }

    private void addResIdOrNameToMap(String resFullName, String type, String parasType, Class<?> cls) throws IllegalAccessException, IllegalArgumentException {
        String[] strings = resFullName.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
        String resPackageName = null;
        String resName = null;
        if (strings.length > 1) {
            resPackageName = strings[0];
            String resNoPackageName = strings[1];
            if (resNoPackageName == null || resNoPackageName.isEmpty()) {
                return;
            }
            String[] strings2 = resNoPackageName.split("/");
            if (strings2.length > 1) {
                if (type == null || !type.equals(strings2[0])) {
                    return;
                } else {
                    resName = strings2[1];
                }
            }
        }
        if (resPackageName == null || resPackageName.isEmpty() || resName == null || resName.isEmpty()) {
            return;
        }
        if ("vivo".equals(resPackageName) || VivoPermissionUtils.OS_PKG.equals(resPackageName)) {
            int resId = getResIdFromResName(resName, type, resPackageName, cls);
            if (resId > 0) {
                if (this.mThemeCustomSysResIdMap == null) {
                    this.mThemeCustomSysResIdMap = new HashMap<>();
                }
                if (this.mThemeCustomSysResIdMap != null && !this.mThemeCustomSysResIdMap.containsKey(parasType)) {
                    ArrayList<Integer> integerList = new ArrayList<>();
                    this.mThemeCustomSysResIdMap.put(parasType, integerList);
                }
                if (this.mThemeCustomSysResIdMap != null && this.mThemeCustomSysResIdMap.get(parasType) != null) {
                    if (this.DEBUG_THEME_CUSTOM) {
                        VSlog.d("ThemeIconService", "addResIdOrNameToMap SysResIdMap resPackageName = " + resPackageName + ", type = " + type + ", resName = " + resName + ", resIdToHex = " + Integer.toHexString(resId) + ", resId = " + resId + ", parasType = " + parasType);
                    }
                    this.mThemeCustomSysResIdMap.get(parasType).add(Integer.valueOf(resId));
                    return;
                }
                return;
            }
            return;
        }
        if (this.mThemeCustomAppResNameMap == null) {
            this.mThemeCustomAppResNameMap = new HashMap<>();
        }
        if (this.mThemeCustomAppResNameMap != null && !this.mThemeCustomAppResNameMap.containsKey(parasType)) {
            HashMap<String, ArrayList<String>> hashMap = new HashMap<>();
            this.mThemeCustomAppResNameMap.put(parasType, hashMap);
        }
        if (mAarPackageSet != null && mAarPackageSet.contains(resPackageName)) {
            resPackageName = AAR_RES;
        }
        if (this.mThemeCustomAppResNameMap != null && this.mThemeCustomAppResNameMap.get(parasType) != null && !this.mThemeCustomAppResNameMap.get(parasType).containsKey(resPackageName)) {
            ArrayList<String> stringList = new ArrayList<>();
            this.mThemeCustomAppResNameMap.get(parasType).put(resPackageName, stringList);
        }
        if (this.mThemeCustomAppResNameMap != null && this.mThemeCustomAppResNameMap.get(parasType) != null && this.mThemeCustomAppResNameMap.get(parasType).get(resPackageName) != null) {
            if (this.DEBUG_THEME_CUSTOM) {
                VSlog.d("ThemeIconService", "addResIdOrNameToMap AppResNameMap resPackageName = " + resPackageName + ", type = " + type + ", resName = " + resName + ", parasType = " + parasType);
            }
            this.mThemeCustomAppResNameMap.get(parasType).get(resPackageName).add(resName);
        }
    }

    private int getResIdFromResName(String resName, String type, String resPackageName, Class<?> cls) throws IllegalAccessException, IllegalArgumentException {
        if (cls != null && "vivo".equals(resPackageName)) {
            try {
                int resId = cls.getField(resName).getInt(cls);
                return resId;
            } catch (IllegalAccessException e) {
                return -1;
            } catch (NoSuchFieldException e2) {
                return -1;
            }
        }
        if (this.mResources == null) {
            return -1;
        }
        try {
            int resId2 = this.mResources.getIdentifier(resName, type, resPackageName);
            return resId2;
        } catch (Exception e3) {
            VSlog.e("ThemeIconService", "getResIdFromResName e = " + e3);
            return -1;
        }
    }

    public boolean isInThemeCustomPrimaryColor(String color) {
        if (checkIsSupportThemeCustom() && this.mThemeCustomPrimaryColorList != null) {
            return this.mThemeCustomPrimaryColorList.contains(color);
        }
        return false;
    }

    public List<String> getThemeCustomPrimaryColorList() {
        if (!checkIsSupportThemeCustom()) {
            return null;
        }
        return this.mThemeCustomPrimaryColorList;
    }

    public boolean isInThemeCustomSecondaryColor(String color) {
        if (checkIsSupportThemeCustom() && this.mThemeCustomSecondaryColorList != null) {
            return this.mThemeCustomSecondaryColorList.contains(color);
        }
        return false;
    }

    public List<String> getThemeCustomSecondaryColorList() {
        if (!checkIsSupportThemeCustom()) {
            return null;
        }
        return this.mThemeCustomSecondaryColorList;
    }

    public boolean isInThemeCustomFillet(String fillet) {
        if (checkIsSupportThemeCustom() && this.mThemeCustomFilletList != null) {
            return this.mThemeCustomFilletList.contains(fillet);
        }
        return false;
    }

    public List<String> getThemeCustomFilletList() {
        if (!checkIsSupportThemeCustom()) {
            return null;
        }
        return this.mThemeCustomFilletList;
    }

    public boolean isInThemeCustomShadow(String shadow) {
        if (checkIsSupportThemeCustom() && this.mThemeCustomShadowList != null) {
            return this.mThemeCustomShadowList.contains(shadow);
        }
        return false;
    }

    public boolean isInThemeCustomFontSize(String fontSize) {
        if (checkIsSupportThemeCustom() && this.mThemeCustomFontSizeList != null) {
            return this.mThemeCustomFontSizeList.contains(fontSize);
        }
        return false;
    }

    public Bundle getThemeCustomParasBundle(String packageName) {
        if (!checkIsSupportThemeCustom()) {
            return null;
        }
        Bundle bundle = new Bundle();
        bundle.putInt("systemColorMode", getSystemColorMode());
        bundle.putInt("systemPrimaryColor", getSystemPrimaryColor());
        bundle.putInt("systemSecondaryColor", getSystemSecondaryColor());
        bundle.putInt("systemFillet", getSystemFillet());
        bundle.putIntArray("systemColorWheel", this.mThemeCustomColorWheel);
        for (int i = 0; i < 17; i++) {
            if (i < 5) {
                buildThemeCustomSysResIdBundle(bundle, "theme_custom_primary_color_" + String.valueOf(i + 1), VivoDragDropReport.REPORT_ID_KEY + String.valueOf(i));
                buildThemeCustomAppResNameBundle(bundle, "theme_custom_primary_color_" + String.valueOf(i + 1), packageName, "name" + String.valueOf(i));
            } else if (i > 4 && i < 15) {
                buildThemeCustomSysResIdBundle(bundle, "theme_custom_neutral_color_" + String.valueOf(i - 4), VivoDragDropReport.REPORT_ID_KEY + String.valueOf(i));
                buildThemeCustomAppResNameBundle(bundle, "theme_custom_neutral_color_" + String.valueOf(i - 4), packageName, "name" + String.valueOf(i));
            } else if (i == 15) {
                buildThemeCustomSysResIdBundle(bundle, "theme_custom_fillet", VivoDragDropReport.REPORT_ID_KEY + String.valueOf(i));
                buildThemeCustomAppResNameBundle(bundle, "theme_custom_fillet", packageName, "name" + String.valueOf(i));
            } else {
                buildThemeCustomSysResIdBundle(bundle, "theme_custom_secondary_color", VivoDragDropReport.REPORT_ID_KEY + String.valueOf(i));
                buildThemeCustomAppResNameBundle(bundle, "theme_custom_secondary_color", packageName, "name" + String.valueOf(i));
            }
        }
        return bundle;
    }

    private ArrayList<String> getAppResNameList(String parasType, String packageName) {
        ArrayList<String> appResNameList = new ArrayList<>();
        if (this.mThemeCustomAppResNameMap.get(parasType) != null && this.mThemeCustomAppResNameMap.get(parasType).containsKey(packageName) && this.mThemeCustomAppResNameMap.get(parasType).get(packageName) != null && !this.mThemeCustomAppResNameMap.get(parasType).get(packageName).isEmpty()) {
            appResNameList.addAll(this.mThemeCustomAppResNameMap.get(parasType).get(packageName));
        }
        return appResNameList;
    }

    private void registerNightModeStateChanged() {
        if (this.mContentResolver != null) {
            this.mContentResolver.registerContentObserver(Settings.System.getUriFor("vivo_nightmode_used"), false, new ContentObserver(this.mHandler) { // from class: com.vivo.services.themeicon.ThemeIconService.12
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange, Uri uri) {
                    boolean isNight = ThemeIconService.this.isNightModeState();
                    VSlog.i("ThemeIconService", "night mode changed, mThemeCustomisNight = " + ThemeIconService.this.mThemeCustomisNight + ", isNight = " + isNight);
                    if (ThemeIconService.this.mThemeCustomisNight != isNight) {
                        ThemeIconService.this.mThemeCustomisNight = isNight;
                    }
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isNightModeState() {
        if (this.mContentResolver == null) {
            return false;
        }
        boolean isNight = Settings.System.getIntForUser(this.mContentResolver, "vivo_nightmode_used", -1, this.mUserId) == 1;
        return isNight;
    }

    private void registerUserSwitched() {
        try {
            ActivityManager.getService().registerUserSwitchObserver(this.mThemeIconUserSwitchObserver, "ThemeIconService");
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "registerUserSwitched e = " + e);
        }
    }

    private void registerDensityChanged() {
        if (this.mContext != null) {
            this.mContext.registerReceiver(new BroadcastReceiver() { // from class: com.vivo.services.themeicon.ThemeIconService.14
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context context, Intent intent) {
                    if (intent != null && "android.intent.action.CONFIGURATION_CHANGED".equals(intent.getAction())) {
                        ThemeIconService.this.updateFilletForDensityChange(context);
                    }
                }
            }, new IntentFilter("android.intent.action.CONFIGURATION_CHANGED"));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFilletForDensityChange(Context context) {
        Resources res;
        int curDensity;
        if (context != null && (res = context.getResources()) != null) {
            Configuration curConfig = res.getConfiguration();
            this.preDensity = this.mLastConfiguration.densityDpi == 0 ? curConfig.densityDpi : this.mLastConfiguration.densityDpi;
            int configChanges = this.mLastConfiguration.updateFrom(curConfig);
            if ((configChanges & 4096) != 0 && this.preDensity != (curDensity = curConfig.densityDpi) && this.preDensity != 0) {
                int fillet = getSystemFillet();
                int filletLevel = getSystemFilletLevel();
                if (filletLevel != 1) {
                    int newFillet = (fillet * curDensity) / this.preDensity;
                    setFilletForSystem(filletLevel, newFillet);
                    VSlog.i("ThemeIconService", "density changed, preDensity = " + this.preDensity + ", curDensity = " + curDensity + ", fillet = " + fillet + ", filletLevel = " + filletLevel + ", newFillet = " + newFillet);
                }
            }
        }
    }

    private boolean checkInvokePermission() {
        return isSystemUid() || isSystemApp();
    }

    private boolean isSystemUid() {
        return Binder.getCallingUid() == 1000;
    }

    private boolean isSystemApp() throws PackageManager.NameNotFoundException {
        boolean isSystemApp = false;
        String pkg = null;
        if (this.mPackageManager != null) {
            try {
                pkg = this.mPackageManager.getNameForUid(Binder.getCallingUid());
                boolean z = true;
                if (!TextUtils.isEmpty(pkg) && !"null".equalsIgnoreCase(pkg) && pkg.contains("android.uid.systemui")) {
                    VSlog.d("ThemeIconService", " isSystemApp systemui invoke");
                    return true;
                }
                ApplicationInfo appInfo = this.mPackageManager.getApplicationInfo(pkg, 0);
                if (appInfo == null || ((appInfo.flags & 1) == 0 && (appInfo.flags & 128) == 0 && appInfo.uid != 1000)) {
                    z = false;
                }
                isSystemApp = z;
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "isSystemApp exception " + e);
            }
        }
        if (!isSystemApp) {
            VSlog.i("ThemeIconService", pkg + " try to invoke");
        }
        return isSystemApp;
    }

    public boolean setColorPreModeForSystem(int mode) {
        if (!checkInvokePermission()) {
            VSlog.w("ThemeIconService", "no permission to set system pre mode");
            return false;
        }
        if (!checkIsSupportThemeCustom()) {
            return false;
        }
        if (!isSystemColorModeValid(mode)) {
            VSlog.w("ThemeIconService", "invalid system color pre mode, mode = " + mode);
            return false;
        }
        if (mode == this.mThemeCustomSystemColorPreMode) {
            VSlog.i("ThemeIconService", "duplicated system color pre mode, mode = " + mode);
            return false;
        }
        updateSystemColorPreMode(mode);
        updateSystemColorPreModeDb();
        VSlog.i("ThemeIconService", "setColorPreModeForSystem, mode = " + mode);
        return true;
    }

    public boolean setColorPreModeForIcon(int mode) {
        if (!checkInvokePermission()) {
            VSlog.w("ThemeIconService", "no permission to set icon pre mode");
            return false;
        }
        if (!checkIsSupportThemeCustom()) {
            return false;
        }
        if (!isIconColorModeValid(mode)) {
            VSlog.w("ThemeIconService", "invalid icon color pre mode, mode = " + mode);
            return false;
        }
        if (mode == this.mThemeCustomIconColorPreMode) {
            VSlog.i("ThemeIconService", "duplicated icon color pre mode, mode = " + mode);
            return false;
        }
        updateIconColorPreMode(mode);
        updateIconColorPreModeDb();
        VSlog.i("ThemeIconService", "setColorPreModeForIcon, mode = " + mode);
        return true;
    }

    private boolean isNeedInitThemeConfig() {
        boolean flag = false;
        if (this.mContentResolver != null) {
            flag = Settings.System.getInt(this.mContentResolver, "theme_icons_style_explore", -100) == -100;
        }
        VSlog.d("ThemeIconService", "isNeedInitThemeConfig " + flag);
        return flag;
    }

    private void initThemeConfig() throws JSONException, NumberFormatException {
        initThemeConfigIconDb();
        if (!isNeedInitThemeConfig()) {
            return;
        }
        if (!initThemeVgcConfig()) {
            initThemeSystemConfig();
        }
        updateThemeConfig();
    }

    private boolean initThemeVgcConfig() {
        AbsVivoVgcManager vgcManager;
        String vgcThemePath;
        boolean isVgcConfig = false;
        File vgcThemeFile = null;
        try {
            if (this.mVivoFrameworkFactory != null && (vgcManager = this.mVivoFrameworkFactory.getVivoVgcManager()) != null && vgcManager.isVgcActivated() && (vgcThemePath = vgcManager.getFile("theme_dir_path", "")) != null && !TextUtils.isEmpty(vgcThemePath)) {
                vgcThemeFile = new File(vgcThemePath + DEFAULT_CONFIG_THEME_CONFIG_FILE);
                if (vgcThemeFile.exists()) {
                    isVgcConfig = true;
                    parseThemeConfig(vgcThemeFile);
                }
            }
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "initThemeVgcConfig error, " + e);
        }
        VSlog.d("ThemeIconService", "initThemeVgcConfig, isVgcConfig = " + isVgcConfig + ", vgcThemeFile = " + vgcThemeFile);
        return isVgcConfig;
    }

    private boolean initThemeSystemConfig() {
        boolean isSystemConfig = false;
        File systemThemeFile = null;
        try {
            String themeCustomStr = SystemProperties.get("ro.vivo.bbktheme.custom", "");
            systemThemeFile = new File(DEFAULT_CONFIG_THEME_PATH_SYSTEM + (TextUtils.isEmpty(themeCustomStr) ? "" : "/" + themeCustomStr) + DEFAULT_CONFIG_THEME_CONFIG_FILE);
            if (systemThemeFile.exists()) {
                isSystemConfig = true;
                parseThemeConfig(systemThemeFile);
            }
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "initThemeSystemConfig error, " + e);
        }
        VSlog.d("ThemeIconService", "initThemeSystemConfig, isSystemConfig = " + isSystemConfig + ", systemThemeFile = " + systemThemeFile);
        return isSystemConfig;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:14:0x003d  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void parseThemeConfig(java.io.File r12) {
        /*
            Method dump skipped, instructions count: 324
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.themeicon.ThemeIconService.parseThemeConfig(java.io.File):void");
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:20:0x0049  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void parseThemeDefaultConfig(org.xmlpull.v1.XmlPullParser r8) {
        /*
            Method dump skipped, instructions count: 368
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.themeicon.ThemeIconService.parseThemeDefaultConfig(org.xmlpull.v1.XmlPullParser):void");
    }

    private void parseThemeSystemConfig(XmlPullParser xmlParser) {
        String attrId = xmlParser.getAttributeValue(TAG_XML_NAME_SPACE, VivoDragDropReport.REPORT_ID_KEY);
        String systemColor = xmlParser.getAttributeValue(TAG_XML_NAME_SPACE, "color");
        if (attrId == null || systemColor == null) {
            VSlog.w("ThemeIconService", "system color config is null");
            return;
        }
        synchronized (this.mThemeConfigSystemColorMap) {
            if (!this.mThemeConfigSystemColorMap.containsKey(attrId)) {
                this.mThemeConfigSystemColorMap.put(attrId, systemColor);
                if (this.DEBUG_THEME_CUSTOM) {
                    VSlog.d("ThemeIconService", "parseThemeSystemConfig, attrId = " + attrId + ", systemColor = " + systemColor);
                }
            }
        }
    }

    private void parseThemeIconConfig(XmlPullParser xmlParser) {
        String attrId = xmlParser.getAttributeValue(TAG_XML_NAME_SPACE, VivoDragDropReport.REPORT_ID_KEY);
        String iconColor = xmlParser.getAttributeValue(TAG_XML_NAME_SPACE, "color");
        String iconAttr = xmlParser.getAttributeValue(TAG_XML_NAME_SPACE, TAG_XML_ATTR);
        if (attrId == null || iconColor == null || iconAttr == null) {
            VSlog.w("ThemeIconService", "icon color config is null");
            return;
        }
        synchronized (this.mThemeConfigIconColorMap) {
            if (!this.mThemeConfigIconColorMap.containsKey(attrId)) {
                this.mThemeConfigIconColorMap.put(attrId, new ArrayList<>(Arrays.asList(iconColor, iconAttr)));
                if (this.DEBUG_THEME_CUSTOM) {
                    VSlog.d("ThemeIconService", "parseThemeIconConfig, attrId = " + attrId + ", iconColor = " + iconColor + ", iconAttr = " + iconAttr);
                }
            }
        }
    }

    private void parseThemeCornerLevelConfig(XmlPullParser xmlParser) {
        String cornerlLevel = xmlParser.getAttributeValue(TAG_XML_NAME_SPACE, TAG_XML_CORNER_LEVEL);
        String cornerValue = xmlParser.getAttributeValue(TAG_XML_NAME_SPACE, TAG_XML_CORNER_VALUE);
        if (cornerlLevel == null || cornerValue == null) {
            VSlog.w("ThemeIconService", "corner config is null");
            return;
        }
        synchronized (this.mThemeConfigCornerlLevelMap) {
            if (!this.mThemeConfigCornerlLevelMap.containsKey(cornerlLevel)) {
                this.mThemeConfigCornerlLevelMap.put(cornerlLevel, cornerValue);
                if (this.DEBUG_THEME_CUSTOM) {
                    VSlog.d("ThemeIconService", "parseThemeCornerLevelConfig, cornerlLevel = " + cornerlLevel + ", cornerValue = " + cornerValue);
                }
            }
        }
    }

    private void updateThemeConfig() throws JSONException, NumberFormatException {
        if (!mIsOverSeas) {
            updateThemeConfigSystemColor();
            updateThemeConfigFillet();
            updateThemeConfigIconColor();
            updateThemeCustomConfig();
        }
        if (!this.isUpgradefos15Project) {
            updateThemeConfigIconSize();
        }
        updateThemeConfigIconRadius();
        updateThemeConfigIconStyle();
    }

    private void updateThemeConfigSystemColor() throws JSONException {
        if (this.mThemeConfigSystemColorIdStr == null) {
            VSlog.w("ThemeIconService", "system color from config is null");
            return;
        }
        if (TYPE_SYSTEM_COLOR_WALLPAPER.equals(this.mThemeConfigSystemColorIdStr)) {
            VSlog.d("ThemeIconService", "pick system color from config");
            pickColorForSystem(getWallpaperBitmap(), false);
            return;
        }
        if (TYPE_SYSTEM_COLOR_COLORFUL.equals(this.mThemeConfigSystemColorIdStr)) {
            VSlog.d("ThemeIconService", "set system color mode off from config");
            setColorModeForSystem(0, false, false);
        } else if (this.mThemeConfigSystemColorIdStr.contains(TYPE_SYSTEM_COLOR_SYSTEM)) {
            VSlog.d("ThemeIconService", "set system color from config");
            setSystemColorForSystem();
        } else if (this.mThemeConfigSystemColorIdStr.contains(TYPE_SYSTEM_COLOR_PRESET)) {
            VSlog.d("ThemeIconService", "set preset system color from config");
            setPresetColorForSystem();
        }
    }

    private void setSystemColorForSystem() {
        String systemColorStr;
        try {
            synchronized (this.mThemeConfigSystemColorMap) {
                if (this.mThemeConfigSystemColorMap.containsKey(this.mThemeConfigSystemColorIdStr) && (systemColorStr = this.mThemeConfigSystemColorMap.get(this.mThemeConfigSystemColorIdStr)) != null) {
                    String[] systemColorArray = systemColorStr.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    int primaryColor = this.mThemeCustomPrimaryColor;
                    int secondaryColor = this.mThemeCustomSecondaryColor;
                    for (int i = 0; i < systemColorArray.length; i++) {
                        if (systemColorArray[i] != null && systemColorArray[i].length() < 9 && systemColorArray[i].startsWith("#")) {
                            int tempColor = Color.parseColor(systemColorArray[i]);
                            if (i == 0) {
                                primaryColor = tempColor;
                            } else if (i == 1) {
                                secondaryColor = tempColor;
                            }
                        }
                    }
                    VSlog.d("ThemeIconService", "setSystemColorForSystem, primaryColor = " + Integer.toHexString(primaryColor) + ", secondaryColor = " + Integer.toHexString(secondaryColor));
                    setColorForSystem(primaryColor, secondaryColor, false);
                }
            }
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "setSystemColorForSystem error, " + e);
        }
    }

    private void setPresetColorForSystem() {
        try {
            if (this.mThemeConfigSystemColorValueStr == null) {
                VSlog.w("ThemeIconService", "preset color from config is null");
                return;
            }
            String[] presetColorArray = this.mThemeConfigSystemColorValueStr.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            int primaryColor = this.mThemeCustomPrimaryColor;
            int secondaryColor = this.mThemeCustomSecondaryColor;
            for (int i = 0; i < presetColorArray.length; i++) {
                if (presetColorArray[i] != null && presetColorArray[i].length() < 9 && presetColorArray[i].startsWith("#")) {
                    int tempColor = Color.parseColor(presetColorArray[i]);
                    if (i == 0) {
                        primaryColor = tempColor;
                    } else if (i == 1) {
                        secondaryColor = tempColor;
                    }
                }
            }
            VSlog.d("ThemeIconService", "setPresetColorForSystem, primaryColor = " + Integer.toHexString(primaryColor) + ", secondaryColor = " + Integer.toHexString(secondaryColor));
            setColorForSystem(primaryColor, secondaryColor, false);
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "setPresetColorForSystem error, " + e);
        }
    }

    private Bitmap getWallpaperBitmap() throws IOException {
        StringBuilder sb;
        WallpaperManager wm;
        Bitmap wpBitmap = null;
        ParcelFileDescriptor pd = null;
        try {
            try {
                if (this.mContext != null && (wm = WallpaperManager.getInstance(this.mContext)) != null) {
                    pd = wm.getWallpaperFile(1);
                    if (pd == null) {
                        wpBitmap = wm.getBitmap();
                        VSlog.d("ThemeIconService", "get wp from pd failed");
                    } else {
                        wpBitmap = BitmapFactory.decodeFileDescriptor(pd.getFileDescriptor(), null, new BitmapFactory.Options());
                        VSlog.d("ThemeIconService", "get wp from pd succeed");
                    }
                    if (wpBitmap == null || wpBitmap.isRecycled()) {
                        wpBitmap = BitmapFactory.decodeResource(this.mContext.getResources(), R.drawable.decor_close_button_dark);
                        VSlog.d("ThemeIconService", "wp is null or recycled.");
                    }
                }
                if (pd != null) {
                    try {
                        pd.close();
                    } catch (Exception e) {
                        e = e;
                        sb = new StringBuilder();
                        VSlog.e("ThemeIconService", sb.append("getWallpaperBitmap close pd error, ").append(e).toString());
                        return wpBitmap;
                    }
                }
            } catch (Exception e2) {
                VSlog.e("ThemeIconService", "getWallpaperBitmap error, " + e2);
                if (pd != null) {
                    try {
                        pd.close();
                    } catch (Exception e3) {
                        e = e3;
                        sb = new StringBuilder();
                        VSlog.e("ThemeIconService", sb.append("getWallpaperBitmap close pd error, ").append(e).toString());
                        return wpBitmap;
                    }
                }
            }
            return wpBitmap;
        } catch (Throwable th) {
            if (pd != null) {
                try {
                    pd.close();
                } catch (Exception e4) {
                    VSlog.e("ThemeIconService", "getWallpaperBitmap close pd error, " + e4);
                }
            }
            throw th;
        }
    }

    private int dp2px(float dp) {
        float density = Resources.getSystem().getDisplayMetrics().density;
        return (int) (dp * density);
    }

    private void updateThemeConfigFillet() throws NumberFormatException {
        if (this.mThemeConfigCornerLevelStr == null) {
            VSlog.w("ThemeIconService", "fillet level from config is null");
            return;
        }
        try {
            int filletLevel = Integer.parseInt(this.mThemeConfigCornerLevelStr);
            synchronized (this.mThemeConfigCornerlLevelMap) {
                if (this.mThemeConfigCornerlLevelMap.containsKey(this.mThemeConfigCornerLevelStr)) {
                    String cornerLevelStr = this.mThemeConfigCornerlLevelMap.get(this.mThemeConfigCornerLevelStr);
                    if (cornerLevelStr != null) {
                        float filletDp = Float.parseFloat(cornerLevelStr);
                        int filletPixel = filletDp > 0.0f ? dp2px(filletDp) : (int) filletDp;
                        setFilletForSystem(filletLevel, filletPixel, false);
                        VSlog.d("ThemeIconService", "updateThemeConfigFillet, filletLevel = " + filletLevel + ", filletDp = " + filletDp + ", filletPixel = " + filletPixel);
                    }
                } else {
                    VSlog.d("ThemeIconService", "updateThemeConfigFillet, filletLevel = " + filletLevel);
                }
            }
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "updateThemeConfigFillet error, " + e);
        }
    }

    private void updateThemeConfigIconColor() {
        if (this.mThemeConfigIconColorIdStr == null) {
            VSlog.w("ThemeIconService", "icon color from config is null");
            return;
        }
        if (TYPE_SYSTEM_COLOR_WALLPAPER.equals(this.mThemeConfigIconColorIdStr)) {
            VSlog.d("ThemeIconService", "pick icon color from config");
            pickColorForIcon(getWallpaperBitmap());
            return;
        }
        if (TYPE_SYSTEM_COLOR_COLORFUL.equals(this.mThemeConfigIconColorIdStr)) {
            VSlog.d("ThemeIconService", "set icon color mode off from config");
            setColorModeForIcon(0);
        } else if (this.mThemeConfigIconColorIdStr.contains(TYPE_ICON_COLOR_LOCAL)) {
            VSlog.d("ThemeIconService", "set local icon color from config");
            setLocalColorForIcon();
        } else if (this.mThemeConfigIconColorIdStr.contains("color")) {
            VSlog.d("ThemeIconService", "set icon color from config");
            setPresetColorForIcon();
        }
    }

    private void setPresetColorForIcon() {
        ArrayList<String> iconAttrList;
        try {
            synchronized (this.mThemeConfigIconColorMap) {
                if (this.mThemeConfigIconColorMap.containsKey(this.mThemeConfigIconColorIdStr) && (iconAttrList = this.mThemeConfigIconColorMap.get(this.mThemeConfigIconColorIdStr)) != null) {
                    int backColor = this.mThemeCustomBackColor;
                    int foreColor = this.mThemeCustomForeColor;
                    int mainColor = this.mThemeCustomMainColor;
                    boolean isBackColorBright = this.mThemeCustomIsBackColorBright;
                    boolean isMonoStyle = this.mThemeCustomIsMonoStyle;
                    String iconColorStr = iconAttrList.get(0);
                    if (iconColorStr != null) {
                        String[] iconColorArray = iconColorStr.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                        for (int i = 0; i < iconColorArray.length; i++) {
                            if (iconColorArray[i] != null && iconColorArray[i].length() < 9 && iconColorArray[i].startsWith("#")) {
                                int tmpColor = Color.parseColor(iconColorArray[i]);
                                if (i == 0) {
                                    backColor = tmpColor;
                                } else if (i == 1) {
                                    foreColor = tmpColor;
                                } else if (i == 2) {
                                    mainColor = tmpColor;
                                }
                            }
                        }
                    }
                    String iconAttrStr = iconAttrList.get(1);
                    if (iconAttrStr != null) {
                        String[] iconAttrArray = iconAttrStr.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                        for (int j = 0; j < iconAttrArray.length; j++) {
                            if (iconAttrArray[j] != null && iconAttrArray[j].length() < 6) {
                                boolean tmpAttr = Boolean.parseBoolean(iconAttrArray[j]);
                                if (j == 0) {
                                    isBackColorBright = tmpAttr;
                                } else if (j == 1) {
                                    isMonoStyle = tmpAttr;
                                }
                            }
                        }
                    }
                    VSlog.d("ThemeIconService", "setPresetColorForIcon, backColor = " + Integer.toHexString(backColor) + ", foreColor = " + Integer.toHexString(foreColor) + ", mainColor = " + Integer.toHexString(mainColor) + ", isBackColorBright = " + isBackColorBright + ", isMonoStyle = " + isMonoStyle);
                    setColorForIcon(backColor, foreColor, mainColor, isBackColorBright, isMonoStyle);
                }
            }
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "setPresetColorForIcon error, " + e);
        }
    }

    private void setLocalColorForIcon() {
        int i;
        int mainColor;
        boolean isBackColorBright;
        boolean isMonoStyle;
        if (this.mThemeConfigIconColorValueStr == null || this.mThemeConfigIconColorAttrStr == null) {
            VSlog.w("ThemeIconService", "local icon value or attr from config is null");
            return;
        }
        try {
            int backColor = this.mThemeCustomBackColor;
            int foreColor = this.mThemeCustomForeColor;
            int mainColor2 = this.mThemeCustomMainColor;
            boolean isBackColorBright2 = this.mThemeCustomIsBackColorBright;
            boolean isMonoStyle2 = this.mThemeCustomIsMonoStyle;
            if (this.mThemeConfigIconColorValueStr == null) {
                i = foreColor;
                mainColor = mainColor2;
            } else {
                String[] iconColorArray = this.mThemeConfigIconColorValueStr.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                for (int i2 = 0; i2 < iconColorArray.length; i2++) {
                    if (iconColorArray[i2] != null && iconColorArray[i2].length() < 9 && iconColorArray[i2].startsWith("#")) {
                        int tmpColor = Color.parseColor(iconColorArray[i2]);
                        if (i2 == 0) {
                            backColor = tmpColor;
                        } else if (i2 == 1) {
                            foreColor = tmpColor;
                        } else if (i2 == 2) {
                            mainColor2 = tmpColor;
                        }
                    }
                }
                i = foreColor;
                mainColor = mainColor2;
            }
            if (this.mThemeConfigIconColorAttrStr == null) {
                isBackColorBright = isBackColorBright2;
                isMonoStyle = isMonoStyle2;
            } else {
                String[] iconAttrArray = this.mThemeConfigIconColorAttrStr.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                for (int j = 0; j < iconAttrArray.length; j++) {
                    if (iconAttrArray[j] != null && iconAttrArray[j].length() < 6) {
                        boolean tmpAttr = Boolean.parseBoolean(iconAttrArray[j]);
                        if (j == 0) {
                            isBackColorBright2 = tmpAttr;
                        } else if (j == 1) {
                            isMonoStyle2 = tmpAttr;
                        }
                    }
                }
                isBackColorBright = isBackColorBright2;
                isMonoStyle = isMonoStyle2;
            }
            VSlog.d("ThemeIconService", "setLocalColorForIcon, backColor = " + Integer.toHexString(backColor) + ", foreColor = " + Integer.toHexString(i) + ", mainColor = " + Integer.toHexString(mainColor) + ", isBackColorBright = " + isBackColorBright + ", isMonoStyle = " + isMonoStyle);
            setColorForIcon(backColor, i, mainColor, isBackColorBright, isMonoStyle);
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "setLocalColorForIcon error, " + e);
        }
    }

    private void updateThemeConfigIconSize() {
        if (this.mThemeConfigIconSizeStr == null) {
            VSlog.w("ThemeIconService", "icon size from config is null");
            return;
        }
        try {
            this.mThemeConfigIconSize = Integer.parseInt(this.mThemeConfigIconSizeStr);
            updateThemeConfigIconSizeDb();
            VSlog.d("ThemeIconService", "updateThemeConfigIconSize, mThemeConfigIconSize = " + this.mThemeConfigIconSize);
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "updateThemeConfigIconSize error, " + e);
        }
    }

    private void updateThemeConfigIconSizeDb() {
        long token = Binder.clearCallingIdentity();
        try {
            try {
                if (this.mContentResolver != null) {
                    this.mUserId = getUserid();
                    if (mIsOverSeas) {
                        Settings.System.putIntForUser(this.mContentResolver, DB_Theme_Icons_Size_Explore, this.mThemeConfigIconSize, this.mUserId);
                    } else {
                        Settings.System.putIntForUser(this.mContentResolver, DB_THEME_CONFIG_ICON_SIZE, this.mThemeConfigIconSize, this.mUserId);
                    }
                    VSlog.d("ThemeIconService", "updateThemeConfigIconSizeDb");
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "updateThemeConfigIconSizeDb  error,  " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public int getThemeConfigIconSize() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeConfigIconSize;
    }

    private void updateThemeConfigIconStyle() {
        if (this.mThemeConfigIconStyleStr == null) {
            VSlog.w("ThemeIconService", "icon style from config is null");
            return;
        }
        try {
            this.mThemeConfigIconstyle = Integer.parseInt(this.mThemeConfigIconStyleStr);
            updateThemeConfigIconStyleDb();
            VSlog.d("ThemeIconService", "updateThemeConfigIconStyle, mThemeConfigIconstyle = " + this.mThemeConfigIconstyle);
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "updateThemeConfigIconStyle error, " + e);
        }
    }

    private void updateThemeConfigIconStyleDb() {
        long token = Binder.clearCallingIdentity();
        try {
            try {
                if (this.mContentResolver != null) {
                    this.mUserId = getUserid();
                    int combinedStyle = mIsOverSeas ? this.mThemeConfigIconstyle : getCombinedIconStyle(this.mThemeConfigIconstyle, this.mThemeConfigIconRadius);
                    Settings.System.putIntForUser(this.mContentResolver, "theme_icons_style_explore", combinedStyle, this.mUserId);
                    VSlog.d("ThemeIconService", "updateThemeConfigIconStyleDb, style = " + combinedStyle);
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "updateThemeConfigIconStyleDb  error,  " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public int getThemeConfigIconStyle() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeConfigIconstyle;
    }

    private void updateThemeConfigIconRadius() {
        if (this.mThemeConfigIconRadiusStr == null) {
            VSlog.w("ThemeIconService", "icon style from config is null");
            return;
        }
        try {
            this.mThemeConfigIconRadius = Integer.parseInt(this.mThemeConfigIconRadiusStr);
            updateThemeConfigIconRadiusDb();
            VSlog.d("ThemeIconService", "updateThemeConfigIconRadius, mThemeConfigIconRadius = " + this.mThemeConfigIconRadius);
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "updateThemeConfigIconRadius error, " + e);
        }
    }

    private void updateThemeConfigIconRadiusDb() {
        long token = Binder.clearCallingIdentity();
        try {
            try {
                if (this.mContentResolver != null) {
                    this.mUserId = getUserid();
                    if (mIsOverSeas) {
                        Settings.System.putIntForUser(this.mContentResolver, DB_Theme_Icons_Radius_Explore, this.mThemeConfigIconRadius, this.mUserId);
                    } else {
                        Settings.System.putIntForUser(this.mContentResolver, DB_THEME_CONFIG_ICON_RADIUS, this.mThemeConfigIconRadius, this.mUserId);
                    }
                    VSlog.d("ThemeIconService", "updateThemeConfigIconRadiusDb");
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "updateThemeConfigIconRadiusDb  error,  " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public int getThemeConfigIconRadius() {
        if (!checkIsSupportThemeCustom()) {
            return -1;
        }
        return this.mThemeConfigIconRadius;
    }

    private void initThemeConfigIconDb() {
        try {
            if (this.mContentResolver != null) {
                this.mUserId = getUserid();
                this.mThemeConfigIconSize = Settings.System.getIntForUser(this.mContentResolver, DB_THEME_CONFIG_ICON_SIZE, 0, this.mUserId);
                this.mThemeConfigIconstyle = Settings.System.getIntForUser(this.mContentResolver, "theme_icons_style_explore", 1, this.mUserId);
                this.mThemeConfigIconRadius = Settings.System.getIntForUser(this.mContentResolver, DB_THEME_CONFIG_ICON_RADIUS, 1, this.mUserId);
                if (this.DEBUG_THEME_CUSTOM) {
                    VSlog.d("ThemeIconService", "initThemeConfigIconDb, mUserId = " + this.mUserId + ", mThemeConfigIconSize = " + this.mThemeConfigIconSize + ", mThemeConfigIconstyle = " + this.mThemeConfigIconstyle + ", mThemeConfigIconRadius = " + this.mThemeConfigIconRadius);
                } else {
                    VSlog.d("ThemeIconService", "initThemeConfigIconDb, mUserId = " + this.mUserId);
                }
            }
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "initThemeConfigIconDb error, " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initMaterialYouInfoDb() {
        this.mMaterialYouJsonStr = getMaterialYouInfoDb("theme_customization_overlay_packages", null);
        this.mPreMaterialYouJsonStr = getVivoMaterialYouInfoDb(DB_THEME_CUSTOMIZATION_PRE_OVERLAY_PACKAGES, null);
        this.mNightModeMyThemeStyle = getVivoMaterialYouInfoDb(DB_VIVO_NIGHT_MODE_MY_THEME_STYLE, null);
        String updateMYWhenNightModeStr = getVivoMaterialYouInfoDb(DB_VIVO_UPDATE_MY_WHEN_NIGHTMODE, "0");
        this.mIsUpdateFromOS2p3Frist = (updateMYWhenNightModeStr != null || TextUtils.isEmpty(this.mPreMaterialYouJsonStr) || "null".equalsIgnoreCase(this.mPreMaterialYouJsonStr)) ? false : true;
        this.mUpdateMYWhenNightMode = "1".equals(updateMYWhenNightModeStr);
        VSlog.d("ThemeIconService", "initMaterialYouInfoDb mIsUpdateFromOS2p3Frist = " + String.valueOf(this.mIsUpdateFromOS2p3Frist) + ", updateMYWhenNightModeStr = " + updateMYWhenNightModeStr + ", mMaterialYouJsonStr = " + this.mMaterialYouJsonStr);
        if (this.mPreMaterialYouJsonStr != null) {
            VSlog.d("ThemeIconService", "initMaterialYouInfoDb mNightModeMyThemeStyle = " + this.mNightModeMyThemeStyle + ", mPreMaterialYouJsonStr = " + this.mPreMaterialYouJsonStr);
        }
    }

    private String getMaterialYouInfoDb(String myDbKey, String defaultValue) {
        try {
            if (this.mContentResolver == null) {
                return defaultValue;
            }
            String value = Settings.Secure.getStringForUser(this.mContentResolver, myDbKey, this.mUserId);
            return value;
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "getMaterialYouInfoDb get myDbKey(" + myDbKey + "), e = " + e.toString());
            return defaultValue;
        }
    }

    private String getVivoMaterialYouInfoDb(String myDbKey, String defaultValue) {
        try {
            if (this.mContentResolver == null) {
                return defaultValue;
            }
            String value = Settings.System.getStringForUser(this.mContentResolver, myDbKey, this.mUserId);
            return value;
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "getVivoMaterialYouInfoDb get myDbKey(" + myDbKey + "), e = " + e.toString());
            return defaultValue;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initMaterialYouInfoState() {
        this.mMaterialYouColorSource = parseMyInfoFromJsonStr(this.mMaterialYouJsonStr, MY_KEY_COLOR_SOURCE, MY_COLOR_SOURCE_PRESET);
        if (TextUtils.isEmpty(this.mMaterialYouJsonStr) || "null".equalsIgnoreCase(this.mMaterialYouJsonStr)) {
            initMaterialYouInfoFrist();
        }
        VSlog.d("ThemeIconService", "initMaterialYouInfoState mMaterialYouColorSource = " + this.mMaterialYouColorSource);
    }

    private JSONObject convSystemMYColorInfo2Json(String jsonStr) {
        if (TextUtils.isEmpty(jsonStr) || "null".equalsIgnoreCase(jsonStr)) {
            return null;
        }
        try {
            JSONObject overlaysJson = new JSONObject(jsonStr);
            return overlaysJson;
        } catch (JSONException e) {
            VSlog.e("ThemeIconService", "convSystemMYColorInfo2Json e = " + e.toString() + ", jsonStr = " + jsonStr);
            return null;
        }
    }

    private void initMaterialYouInfoFrist() {
        try {
            if (this.mThemeCustomSystemColorMode == 2) {
                if (getLowValidColor(this.mThemeCustomPrimaryColor) == VIVO_BLACK_COLOR) {
                    setColorForMaterialYou(MY_GOOGLE_BLUE_COLOR, MY_GOOGLE_BLUE_COLOR, -1, MY_THEME_SPRITZ, MY_COLOR_SOURCE_PRESET, -1);
                } else {
                    setColorForMaterialYou(this.mThemeCustomPrimaryColor, this.mThemeCustomPrimaryColor, -1, MY_THEME_STYLE_TONAL_SPOT, MY_COLOR_SOURCE_PRESET, -1);
                }
            } else if (this.mThemeCustomSystemColorMode == 1) {
                pickColorForMaterialYou(this.mThemeCustomPrimaryColor, this.mThemeCustomSecondaryColor);
            } else {
                setColorForMaterialYou(MY_DEFAULT_COLOR, MY_DEFAULT_COLOR, -1, MY_THEME_STYLE_TONAL_SPOT, MY_COLOR_SOURCE_PRESET, -1);
            }
        } catch (Exception e) {
            VSlog.e("ThemeIconService", "initMaterialYouInfoFrist e = " + e.toString());
        }
    }

    private void pickColorForMaterialYou(int primaryColor, int secondaryColor) throws JSONException {
        if (getLowValidColor(primaryColor) == -16777216 && getLowValidColor(secondaryColor) == GREY_COLOR) {
            setColorForMaterialYou(MY_GOOGLE_BLUE_COLOR, MY_GOOGLE_BLUE_COLOR, -1, MY_THEME_SPRITZ, MY_COLOR_SOURCE_PRESET, -1);
        } else {
            setColorForMaterialYou(primaryColor, primaryColor, -1, MY_THEME_STYLE_TONAL_SPOT, MY_COLOR_SOURCE_PRESET, -1);
        }
    }

    public boolean setColorInfoForSystemMY(int primaryColor, int secondaryColor, int accent_color, int system_palette, int color_index, String theme_style, String color_source, int color_both) {
        boolean updatePreColorOnly;
        VSlog.d("ThemeIconService", "setColorInfoForSystemMY primaryColor = " + Integer.toHexString(primaryColor) + ", secondaryColor = " + Integer.toHexString(secondaryColor) + ", accent_color = " + Integer.toHexString(accent_color) + ", system_palette = " + Integer.toHexString(system_palette) + ", color_index = " + String.valueOf(color_index) + ", theme_style = " + theme_style + ", color_source = " + color_source + ", color_both = " + String.valueOf(color_both));
        if (color_index == -2) {
            return false;
        }
        if (!checkInvokePermission()) {
            VSlog.d("ThemeIconService", "no permission to setColorInfoForSystemMY");
            return false;
        }
        if (!checkIsSupportThemeCustom()) {
            return false;
        }
        if (this.mThemeCustomSystemColorMode == 0 && this.mThemeCustomSystemColorPreMode == 3 && this.mThemeCustomisNight) {
            updatePreColorOnly = true;
        } else {
            updatePreColorOnly = false;
        }
        return setColorForMaterialYou(accent_color, system_palette, color_index, theme_style, color_source, color_both) && setColorForSystem(primaryColor, secondaryColor, true, updatePreColorOnly);
    }

    private boolean setColorForMaterialYou(int accent_color, int system_palette, int color_index, String theme_style, String color_source, int color_both) throws JSONException {
        try {
            JSONObject overlaysJson = new JSONObject("{}");
            overlaysJson.put(MY_KEY_COLOR_SOURCE, color_source);
            overlaysJson.put(MY_KEY_COLOR_INDEX, String.valueOf(color_index));
            overlaysJson.put(MY_KEY_THEME_STYLE, theme_style);
            overlaysJson.put(MY_KEY_OVERLAY_ENABLE, "1");
            overlaysJson.put(MY_KEY_SYSTEM_PALETTE, Integer.toHexString(getLowValidColor(system_palette)));
            overlaysJson.put(MY_KEY_ACCENT_COLOR, Integer.toHexString(getLowValidColor(accent_color)));
            if (color_both == 0 || color_both == 1) {
                overlaysJson.put(MY_KEY_COLOR_BOTH, String.valueOf(color_both));
            }
            overlaysJson.put(MY_KEY_APPLIED_TIMESTAMP, String.valueOf(System.currentTimeMillis()));
            this.mMaterialYouJsonStr = overlaysJson.toString();
            boolean res = updateMaterialYouInfoDb();
            this.mMaterialYouColorSource = color_source;
            VSlog.d("ThemeIconService", "setColorForMaterialYou mMaterialYouJsonStr = " + this.mMaterialYouJsonStr);
            return res;
        } catch (JSONException e) {
            VSlog.e("ThemeIconService", "setColorForMaterialYou overlaysJson e = " + e.toString());
            return false;
        }
    }

    private boolean updateMaterialYouInfoDb() {
        if (TextUtils.isEmpty(this.mMaterialYouJsonStr) || "null".equalsIgnoreCase(this.mMaterialYouJsonStr)) {
            return false;
        }
        long token = Binder.clearCallingIdentity();
        boolean success = false;
        try {
            try {
                if (this.mContentResolver != null) {
                    this.mUserId = getUserid();
                    success = Settings.Secure.putStringForUser(this.mContentResolver, "theme_customization_overlay_packages", this.mMaterialYouJsonStr, this.mUserId);
                    VSlog.d("ThemeIconService", "updateMaterialYouInfoDb mMaterialYouJsonStr = " + this.mMaterialYouJsonStr);
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "updateMaterialYouInfoDb e = " + e.toString());
            }
            return success;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private boolean updateVivoMaterialYouInfoDb(String materialYouInfo, String myDbKey) {
        if (TextUtils.isEmpty(materialYouInfo) || "null".equalsIgnoreCase(materialYouInfo)) {
            return false;
        }
        long token = Binder.clearCallingIdentity();
        boolean success = false;
        try {
            try {
                if (this.mContentResolver != null) {
                    this.mUserId = getUserid();
                    success = Settings.System.putStringForUser(this.mContentResolver, myDbKey, materialYouInfo, this.mUserId);
                    VSlog.d("ThemeIconService", "updateVivoMaterialYouInfoDb myDbKey = " + myDbKey + ", materialYouInfo = " + materialYouInfo);
                }
            } catch (Exception e) {
                VSlog.e("ThemeIconService", "updateVivoMaterialYouInfoDb update myDbKey(" + myDbKey + "), e = " + e.toString());
            }
            return success;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private int getLowValidColor(int color) {
        return color & (-1);
    }

    private int getColorModeForSystemMY() {
        return (this.mMaterialYouColorSource == null || MY_COLOR_SOURCE_PRESET.equalsIgnoreCase(this.mMaterialYouColorSource.trim())) ? 2 : 3;
    }

    private String parseMyInfoFromJsonStr(String materialYouJsonStr, String myKey, String defaultValue) throws JSONException {
        JSONObject materialYouJson = convSystemMYColorInfo2Json(materialYouJsonStr);
        String myInfo = defaultValue;
        if (materialYouJson != null) {
            try {
                myInfo = materialYouJson.getString(myKey);
            } catch (JSONException e) {
                VSlog.e("ThemeIconService", "parseMyInfoFromJsonStr get myKey(" + myKey + "), e = " + e.toString());
            }
        }
        VSlog.d("ThemeIconService", "parseMyInfoFromJsonStr myKey = " + myKey + ", myInfo = " + myInfo + ", materialYouJsonStr = " + materialYouJsonStr);
        return myInfo;
    }

    public String getSystemMYColorInfo() {
        if (!checkIsSupportThemeCustom()) {
            return null;
        }
        return this.mMaterialYouJsonStr;
    }

    public boolean isEnableSystemColorMode() {
        if (checkIsSupportThemeCustom()) {
            return this.mThemeCustomSystemColorMode == 1 || this.mThemeCustomSystemColorMode == 2 || this.mThemeCustomSystemColorMode == 3;
        }
        return false;
    }

    private boolean isSameStateForSytemColor(int primaryColor, int secondaryColor) {
        return primaryColor == this.mThemeCustomPrimaryColor && (this.isOs4_0 || secondaryColor == this.mThemeCustomSecondaryColor) && this.mThemeCustomSystemColorMode == 1;
    }

    public int[] getSystemColorWheelIntArray() {
        if (!checkIsSupportThemeCustomOS4_0()) {
            return null;
        }
        return this.mThemeCustomColorWheel;
    }

    public int[] getSystemShadesByPrimaryColor(int primaryColor) {
        if (!checkIsSupportThemeCustomOS4_0()) {
            return new int[15];
        }
        SystemColorShadesParam systemColorShadesParam = new SystemColorShadesParam();
        long isSuccess = nativeGetSystemShadesByPrimaryColor(primaryColor, systemColorShadesParam);
        if (isSuccess == 0) {
            int[] intArray = systemColorShadesParam.toIntArray();
            return intArray;
        }
        int[] intArray2 = new int[15];
        return intArray2;
    }

    public int[] getSystemShadesByPrimaryColors(int[] primaryColors) {
        if (!checkIsSupportThemeCustomOS4_0() || primaryColors == null || primaryColors.length < 1) {
            return null;
        }
        int[] intArray = new int[primaryColors.length * 15];
        SystemColorShadesParam systemColorShadesParam = new SystemColorShadesParam();
        for (int i = 0; i < primaryColors.length; i++) {
            long isSuccess = nativeGetSystemShadesByPrimaryColor(primaryColors[i], systemColorShadesParam);
            if (isSuccess == 0) {
                systemColorShadesParam.addToIntArray(intArray, i * 15);
            }
            systemColorShadesParam.reset();
        }
        return intArray;
    }

    private void updateSystemColorWheel(int primaryColor, boolean isUpdateColorWheel) {
        if (isUpdateColorWheel && nativeGetSystemShadesByPrimaryColor(primaryColor, this.mSystemColorShadesParam) == 0) {
            this.mThemeCustomColorWheel = this.mSystemColorShadesParam.toIntArray();
        }
    }

    public boolean setColorWheelForSystemMY(int[] colorWheel, int primaryColor, int secondaryColor, int accent_color, int system_palette, int color_index, String theme_style, String color_source, int color_both) {
        boolean updatePreColorOnly;
        VSlog.d("ThemeIconService", "setColorWheelForSystemMY primaryColor = " + Integer.toHexString(primaryColor) + ", secondaryColor = " + Integer.toHexString(secondaryColor) + ", accent_color = " + Integer.toHexString(accent_color) + ", system_palette = " + Integer.toHexString(system_palette) + ", color_index = " + String.valueOf(color_index) + ", theme_style = " + theme_style + ", color_source = " + color_source + ", color_both = " + String.valueOf(color_both) + ", colorWheel = " + (colorWheel != null ? Arrays.toString(colorWheel) : "null"));
        if (!checkInvokePermission()) {
            VSlog.d("ThemeIconService", "no permission to setColorInfoForSystemMY");
            return false;
        }
        if (!checkIsSupportThemeCustomOS4_0() || colorWheel == null || colorWheel.length < 15) {
            return false;
        }
        if (this.mThemeCustomSystemColorMode == 0 && this.mThemeCustomSystemColorPreMode == 3 && this.mThemeCustomisNight) {
            updatePreColorOnly = true;
        } else {
            updatePreColorOnly = false;
        }
        this.mThemeCustomColorWheel = colorWheel;
        this.mSystemColorShadesParam.setFromIntArray(colorWheel);
        return setColorForMaterialYou(accent_color, system_palette, color_index, theme_style, color_source, color_both) && setColorForSystem(primaryColor, secondaryColor, true, updatePreColorOnly, false);
    }

    private Class<?> getClassType(String type) {
        if (TYPE_DIMEN.equals(type)) {
            return R.dimen.class;
        }
        if ("color".equals(type)) {
            return R.color.class;
        }
        return null;
    }

    private void buildThemeCustomSysResIdBundle(Bundle bundle, String parasType, String arrayListName) {
        if (this.mThemeCustomSysResIdMap != null && this.mThemeCustomSysResIdMap.get(parasType) != null && !this.mThemeCustomSysResIdMap.get(parasType).isEmpty()) {
            bundle.putIntegerArrayList(arrayListName, this.mThemeCustomSysResIdMap.get(parasType));
        }
    }

    private void buildThemeCustomAppResNameBundle(Bundle bundle, String parasType, String packageName, String arrayListName) {
        ArrayList<String> resNameList;
        if (this.mThemeCustomAppResNameMap != null && packageName != null && !packageName.isEmpty() && !VivoPermissionUtils.OS_PKG.equals(packageName) && (resNameList = getAppResNameList(parasType, packageName)) != null && !resNameList.isEmpty()) {
            bundle.putStringArrayList(arrayListName, resNameList);
        }
    }
}
