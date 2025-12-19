package com.android.server.multilandswin.config;

import android.content.ContentValues;
import android.content.Context;
import android.os.IBinder;
import android.os.ServiceManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArraySet;
import android.util.FtFeature;
import android.util.VivoMwUtils;
import android.util.Xml;
import com.android.server.multilandswin.config.VivoMultiLandsConfigManager;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.ByteArrayInputStream;
import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.app.adaptiveui.manager.IAdaptiveUiService;
import vivo.app.configuration.ContentValuesList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoMultiLandsSysConfigLoader {
    private static final String FILE_APPLICATION_LIST = "multi_lands_app_list.xml";
    private static final String FILE_APPLICATION_LIST_VIRTUAL = "multi_lands_app_list_virtualdisplay.xml";
    private static final String FILE_SYSTEM_CONFIG = "multi_lands_system_config.xml";
    private static final String FIRST_SCAN_ALLPACKAGES_KEY = "first_scan_allpackages_key";
    private static final String XML_ATTRIBUTE_ATTR = "op";
    private static final String XML_ATTRIBUTE_BOTTOM_PADDING = "bottom_padding";
    private static final String XML_ATTRIBUTE_DOUBLE_RESUME = "double_resume";
    private static final String XML_ATTRIBUTE_DRAGGABLE = "draggable";
    private static final String XML_ATTRIBUTE_DRAG_MID_PADDING = "mid_drag_padding";
    private static final String XML_ATTRIBUTE_ENABLE = "enable";
    private static final String XML_ATTRIBUTE_FUN_SWITCH = "fun_switch";
    private static final String XML_ATTRIBUTE_IS_SCALE = "is_scale";
    private static final String XML_ATTRIBUTE_LEFT_PADDING = "left_padding";
    private static final String XML_ATTRIBUTE_MAIN = "main";
    private static final String XML_ATTRIBUTE_MID_PADDING = "mid_padding";
    private static final String XML_ATTRIBUTE_MODE = "mode";
    private static final String XML_ATTRIBUTE_NAME = "name";
    private static final String XML_ATTRIBUTE_NEED_RELAUNCH = "need_relaunch";
    private static final String XML_ATTRIBUTE_RIGHT_PADDING = "right_padding";
    private static final String XML_ATTRIBUTE_TOP_PADDING = "top_padding";
    private static final String XML_ATTRIBUTE_VIDEO_FULLSCREEN = "video_auto_fullscreen";
    private static final String XML_TAG_APPLICATION_CONFIG = "application_config";
    private static final String XML_TAG_PACKAGE = "package";
    private static final String XML_TAG_SYSTEM = "system";
    private static final String XML_TAG_SYSTEM_CONFIG = "system_config";
    private String TAG = "MultiLandsSysConfigLoader";
    private IAdaptiveUiService mAdaptiveUiService = null;
    private Context mContext;
    public Map<String, Boolean> mDisplayedAdaptiveMap;
    private boolean mFirstScanPakages;
    public boolean mIsVirtualDevice;
    public static boolean IS_VIVO_SUPPORT_ADAPTIVE_UI = FtFeature.isFeatureSupport("vivo.software.adaptiveui");
    private static final ArraySet<String> mDefaultDisplay = new ArraySet<>(Arrays.asList("com.xunmeng.pinduoduo", PivotConstant.PKG_TAOBAO, "com.jingdong.app.mall", "com.taobao.litetao", "com.achievo.vipshop", "com.vivo.minigamecenter"));

    public VivoMultiLandsSysConfigLoader(Context context, boolean isVirtualDevice) {
        this.mFirstScanPakages = true;
        this.mIsVirtualDevice = false;
        this.mDisplayedAdaptiveMap = new HashMap();
        this.TAG += VivoWmsFoldUiUtil.COLON_SEPARATOR + (isVirtualDevice ? "V" : "L");
        this.mContext = context;
        this.mFirstScanPakages = Settings.Global.getInt(this.mContext.getContentResolver(), FIRST_SCAN_ALLPACKAGES_KEY, 1) == 1;
        this.mIsVirtualDevice = isVirtualDevice;
        if (VivoMwUtils.IS_TABLET && IS_VIVO_SUPPORT_ADAPTIVE_UI) {
            initAdaptiveUiService();
            if (this.mAdaptiveUiService != null) {
                try {
                    this.mDisplayedAdaptiveMap = this.mAdaptiveUiService.getDisplayedAdaptiveMap();
                    VSlog.d(this.TAG, "getDisplayedAdaptiveMap map = " + (this.mDisplayedAdaptiveMap != null ? this.mDisplayedAdaptiveMap.toString() : null));
                } catch (Exception e) {
                    VSlog.e(this.TAG, "getDisplayedAdaptiveMap error, " + e);
                }
            }
        }
    }

    private void initAdaptiveUiService() {
        if (this.mAdaptiveUiService == null) {
            IBinder b = ServiceManager.getService("adaptive_ui_service");
            if (b == null) {
                VSlog.e(this.TAG, "can't get AdaptiveUiService ");
            } else {
                this.mAdaptiveUiService = IAdaptiveUiService.Stub.asInterface(b);
            }
        }
    }

    public void loadSystemConfig(VivoMultiLandsConfigManager configManager) {
        VSlog.d(this.TAG, "loadSystemConfig.");
        File file = new File(getBaseConfigDir() + "/" + FILE_SYSTEM_CONFIG);
        if (!file.exists()) {
            VSlog.e(this.TAG, "multi_lands_system_config.xml is not exist!!!");
            return;
        }
        InputStream inputStream = null;
        try {
            try {
                inputStream = new FileInputStream(file);
                XmlPullParser parser = Xml.newPullParser();
                parser.setInput(inputStream, null);
                for (int eventType = parser.getEventType(); eventType != 1; eventType = parser.next()) {
                    if (eventType == 2) {
                        if (XML_TAG_SYSTEM.equals(parser.getName())) {
                            parseSystemConfig(configManager, parser);
                        }
                    }
                }
            } catch (FileNotFoundException e) {
                VSlog.e(this.TAG, "load system config fail", e);
            } catch (IOException e2) {
                VSlog.e(this.TAG, "load system config fail", e2);
            } catch (XmlPullParserException e3) {
                VSlog.e(this.TAG, "load system config fail", e3);
            }
        } finally {
            closeStream(inputStream);
        }
    }

    private void parseSystemConfig(VivoMultiLandsConfigManager configManager, XmlPullParser parser) {
        String leftPadding = parser.getAttributeValue(null, XML_ATTRIBUTE_LEFT_PADDING);
        String topPadding = parser.getAttributeValue(null, XML_ATTRIBUTE_TOP_PADDING);
        String rightPadding = parser.getAttributeValue(null, XML_ATTRIBUTE_RIGHT_PADDING);
        String bottomPadding = parser.getAttributeValue(null, XML_ATTRIBUTE_BOTTOM_PADDING);
        String midPadding = parser.getAttributeValue(null, XML_ATTRIBUTE_MID_PADDING);
        String dragMidPadding = parser.getAttributeValue(null, XML_ATTRIBUTE_DRAG_MID_PADDING);
        String funswitch = parser.getAttributeValue(null, XML_ATTRIBUTE_FUN_SWITCH);
        if (this.mIsVirtualDevice) {
            midPadding = "2";
        }
        VSlog.d(this.TAG, "parseSystemConfig leftPadding: " + leftPadding + ", topPadding:" + topPadding + ", rightPadding:" + rightPadding + ", bottomPadding:" + bottomPadding + ", midPadding:" + midPadding + ", dragMidPadding:" + dragMidPadding + ", funswitch:" + funswitch);
        if (TextUtils.isEmpty(leftPadding) || TextUtils.isEmpty(topPadding) || TextUtils.isEmpty(rightPadding) || TextUtils.isEmpty(bottomPadding) || TextUtils.isEmpty(midPadding) || TextUtils.isEmpty(dragMidPadding)) {
            VSlog.e(this.TAG, "padding not init, do nothing.");
            return;
        }
        if (TextUtils.isEmpty(funswitch)) {
            funswitch = "on";
        }
        int leftPaddingPx = dp2px(string2Float(leftPadding, 0.0f));
        int topPaddingPx = dp2px(string2Float(topPadding, 0.0f));
        int rightPaddingPx = dp2px(string2Float(rightPadding, 0.0f));
        int bottomPaddingPx = dp2px(string2Float(bottomPadding, 0.0f));
        int midPaddingPx = dp2px(string2Float(midPadding, 0.0f));
        boolean funSwitchBool = "on".equals(funswitch);
        VivoMultiLandsConfigManager.SystemConfig systemConfig = new VivoMultiLandsConfigManager.SystemConfig(leftPaddingPx, topPaddingPx, rightPaddingPx, bottomPaddingPx, midPaddingPx, funSwitchBool);
        configManager.setSystemConfig(systemConfig);
    }

    boolean loadLocalAppListFromOverrideString(VivoMultiLandsConfigManager configManager, String appListString, Map<String, VivoMultiLandsLocalConfig> overrideMap) {
        if (!this.mIsVirtualDevice || TextUtils.isEmpty(appListString)) {
            return false;
        }
        InputStream inputStream = null;
        try {
            try {
                inputStream = new ByteArrayInputStream(appListString.getBytes(StandardCharsets.UTF_8));
                XmlPullParser parser = Xml.newPullParser();
                parser.setInput(inputStream, null);
                for (int eventType = parser.getEventType(); eventType != 1; eventType = parser.next()) {
                    if (eventType == 2) {
                        if ("package".equals(parser.getName())) {
                            VivoMultiLandsLocalConfig localApp = parseLocalAppConfig(configManager, parser, false);
                            overrideMap.put(localApp.getPackageName(), localApp);
                        }
                    }
                }
            } catch (IOException e) {
                VSlog.e(this.TAG, "load local app config fail", e);
            } catch (XmlPullParserException e2) {
                VSlog.e(this.TAG, "load local app config fail", e2);
            }
            return true;
        } finally {
            closeStream(inputStream);
        }
    }

    public void loadLocalAppListConfig(VivoMultiLandsConfigManager configManager) {
        VSlog.d(this.TAG, "loadAppListConfig. mIsVirtualDevice = " + this.mIsVirtualDevice);
        File file = this.mIsVirtualDevice ? new File(getBaseConfigDir() + "/" + FILE_APPLICATION_LIST_VIRTUAL) : new File(getBaseConfigDir() + "/" + FILE_APPLICATION_LIST);
        if (!file.exists()) {
            VSlog.e(this.TAG, "multi_lands_app_list.xml or multi_lands_app_list_virtualdisplay.xml is not exist!!!");
            return;
        }
        InputStream inputStream = null;
        try {
            try {
                try {
                    try {
                        inputStream = new FileInputStream(file);
                        XmlPullParser parser = Xml.newPullParser();
                        parser.setInput(inputStream, null);
                        for (int eventType = parser.getEventType(); eventType != 1; eventType = parser.next()) {
                            if (eventType == 2 && "package".equals(parser.getName())) {
                                parseLocalAppConfig(configManager, parser, true);
                            }
                        }
                        if (this.mFirstScanPakages && !this.mIsVirtualDevice) {
                            Settings.Global.putInt(this.mContext.getContentResolver(), FIRST_SCAN_ALLPACKAGES_KEY, 0);
                            this.mFirstScanPakages = false;
                        }
                    } catch (FileNotFoundException e) {
                        VSlog.e(this.TAG, "load local app config fail", e);
                    }
                } catch (IOException e2) {
                    VSlog.e(this.TAG, "load local app config fail", e2);
                }
            } catch (XmlPullParserException e3) {
                VSlog.e(this.TAG, "load local app config fail", e3);
            }
        } finally {
            closeStream(inputStream);
        }
    }

    public void loadOnlineLocalAppList(VivoMultiLandsConfigManager configManager, ContentValuesList onlinelocalAppLists) {
        ContentValues cv;
        HashMap<String, ContentValues> onlinelocalAppMap;
        List<String> mains;
        if (onlinelocalAppLists != null) {
            try {
                HashMap<String, ContentValues> onlinelocalAppMap2 = onlinelocalAppLists.getValues();
                for (Map.Entry<String, ContentValues> entry : onlinelocalAppMap2.entrySet()) {
                    String pkgName = entry.getKey();
                    ContentValues cv2 = entry.getValue();
                    if (cv2 != null) {
                        String _mains = cv2.getAsString(XML_ATTRIBUTE_MAIN);
                        String _enable = cv2.getAsString("enable");
                        String _mode = cv2.getAsString("mode");
                        String _doubleResume = cv2.getAsString(XML_ATTRIBUTE_DOUBLE_RESUME);
                        String _videoFullscreen = cv2.getAsString(XML_ATTRIBUTE_VIDEO_FULLSCREEN);
                        String _isScale = cv2.getAsString(XML_ATTRIBUTE_IS_SCALE);
                        String _needRelaunch = cv2.getAsString(XML_ATTRIBUTE_NEED_RELAUNCH);
                        String _draggable = cv2.getAsString("draggable");
                        String _attr = cv2.getAsString("op");
                        cv = cv2;
                        VSlog.d(this.TAG, "parseLocalAppConfig name:" + pkgName + ", _main:" + _mains + ", _enable:" + _enable + ", _mode:" + _mode + ", _doubleResume:" + _doubleResume + ", _isScale:" + _isScale + ", _needRelaunch:" + _needRelaunch + ", _draggable:" + _draggable);
                        String str = "true";
                        String _enable2 = TextUtils.isEmpty(_enable) ? "true" : _enable;
                        if (!TextUtils.isEmpty(_draggable)) {
                            str = _draggable;
                        }
                        String _draggable2 = str;
                        boolean enable = Boolean.valueOf(_enable2).booleanValue();
                        int mode = string2Int(_mode, 1);
                        boolean doubleResume = Boolean.valueOf(_doubleResume).booleanValue();
                        boolean videoFullscreen = Boolean.valueOf(_videoFullscreen).booleanValue();
                        boolean isScale = Boolean.valueOf(_isScale).booleanValue();
                        boolean needRelaunch = Boolean.valueOf(_needRelaunch).booleanValue();
                        boolean draggable = Boolean.valueOf(_draggable2).booleanValue();
                        if (TextUtils.isEmpty(_mains)) {
                            onlinelocalAppMap = onlinelocalAppMap2;
                            mains = null;
                        } else {
                            onlinelocalAppMap = onlinelocalAppMap2;
                            mains = Arrays.asList(_mains.split(";"));
                        }
                        VivoMultiLandsLocalConfig localAppConfig = new VivoMultiLandsLocalConfig(pkgName, mains, enable, mode, videoFullscreen, draggable, needRelaunch, doubleResume, isScale);
                        try {
                            configManager.updateLocalAppConfigByOnline(localAppConfig, _attr);
                        } catch (Exception e) {
                            e = e;
                            VSlog.e(this.TAG, "load unified local app config fail", e);
                            return;
                        }
                    } else {
                        cv = cv2;
                        onlinelocalAppMap = onlinelocalAppMap2;
                    }
                    onlinelocalAppMap2 = onlinelocalAppMap;
                }
            } catch (Exception e2) {
                e = e2;
            }
        }
    }

    private VivoMultiLandsLocalConfig parseLocalAppConfig(VivoMultiLandsConfigManager configManager, XmlPullParser parser, boolean insetToConfig) {
        List<String> mains;
        boolean enable;
        String name = parser.getAttributeValue(null, "name");
        String _mains = parser.getAttributeValue(null, XML_ATTRIBUTE_MAIN);
        String _enable = parser.getAttributeValue(null, "enable");
        String _mode = parser.getAttributeValue(null, "mode");
        String _doubleResume = parser.getAttributeValue(null, XML_ATTRIBUTE_DOUBLE_RESUME);
        String _videoFullscreen = parser.getAttributeValue(null, XML_ATTRIBUTE_VIDEO_FULLSCREEN);
        String _isScale = parser.getAttributeValue(null, XML_ATTRIBUTE_IS_SCALE);
        String _needRelaunch = parser.getAttributeValue(null, XML_ATTRIBUTE_NEED_RELAUNCH);
        String _draggable = parser.getAttributeValue(null, "draggable");
        VSlog.d(this.TAG, "parseLocalAppConfig name:" + name + ", _main:" + _mains + ", _enable:" + _enable + ", _mode:" + _mode + ", _doubleResume:" + _doubleResume + ", _isScale:" + _isScale + ", _needRelaunch:" + _needRelaunch + ", _draggable:" + _draggable);
        String _enable2 = TextUtils.isEmpty(_enable) ? "true" : _enable;
        String _draggable2 = TextUtils.isEmpty(_draggable) ? "true" : _draggable;
        boolean enable2 = Boolean.valueOf(_enable2).booleanValue();
        int mode = string2Int(_mode, 1);
        boolean doubleResume = Boolean.valueOf(_doubleResume).booleanValue();
        boolean videoFullscreen = Boolean.valueOf(_videoFullscreen).booleanValue();
        boolean isScale = Boolean.valueOf(_isScale).booleanValue();
        boolean needRelaunch = Boolean.valueOf(_needRelaunch).booleanValue();
        boolean draggable = Boolean.valueOf(_draggable2).booleanValue();
        if (TextUtils.isEmpty(_mains)) {
            mains = null;
        } else {
            List<String> mains2 = Arrays.asList(_mains.split(";"));
            mains = mains2;
        }
        if (this.mFirstScanPakages && configManager.mService.isFoldableDevice() && !configManager.mService.isVirtualDevice() && !mDefaultDisplay.contains(name)) {
            enable2 = false;
        }
        if (VivoMwUtils.IS_TABLET && IS_VIVO_SUPPORT_ADAPTIVE_UI && this.mDisplayedAdaptiveMap != null && this.mDisplayedAdaptiveMap.containsKey(name) && this.mDisplayedAdaptiveMap.get(name).booleanValue()) {
            VSlog.d(this.TAG, name + " is support displayedadaptive .");
            enable = false;
        } else {
            enable = enable2;
        }
        VivoMultiLandsLocalConfig localAppConfig = new VivoMultiLandsLocalConfig(name, mains, enable, mode, videoFullscreen, draggable, needRelaunch, doubleResume, isScale);
        if (insetToConfig) {
            configManager.addLocalAppConfig(localAppConfig);
        }
        return localAppConfig;
    }

    private String getBaseConfigDir() {
        return "/system/etc";
    }

    private int string2Int(String s, int defaultValue) {
        if (TextUtils.isEmpty(s)) {
            return defaultValue;
        }
        try {
            return Integer.valueOf(s).intValue();
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private float string2Float(String s, float defaultValue) {
        if (TextUtils.isEmpty(s)) {
            return defaultValue;
        }
        try {
            return Float.valueOf(s).floatValue();
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private int dp2px(float dp) {
        return (int) Math.ceil(this.mContext.getResources().getDisplayMetrics().density * dp);
    }

    private void closeStream(Closeable stream) throws IOException {
        if (stream != null) {
            try {
                stream.close();
            } catch (IOException e) {
            }
        }
    }
}
