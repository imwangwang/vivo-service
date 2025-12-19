package com.vivo.services.rms.display;

import android.os.Bundle;
import android.text.TextUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/* loaded from: classes.dex */
public class ConfigBitsManager {
    private static final int FLAGS_NIGHT_MODE = 1;
    private static final int FLAGS_WIRELESS_PLUGGED = 2;
    private static final String KEY_FLAGS = "key_extra_flags";
    private static final String KEY_REQ_CONFIG_BITS = "key_req_config_bits";
    private static final String KEY_REQ_DISPLAY = "key_req_display";
    private static final String KEY_REQ_FPS = "key_req_fps";
    private static final String KEY_VERSION = "key_version";
    private static final String KEY_XML_SETTINGS = "key_xml_settings";
    private static final String TAG = "ConfigBitsManager";
    private final HashMap<String, ArrayList<SettingItem>> mCommonSettings;
    private final HashMap<String, HashMap<String, ArrayList<SettingItem>>> mPackageSettings;
    private int mVersion;

    private static class Instance {
        private static final ConfigBitsManager INSTANCE = new ConfigBitsManager();

        private Instance() {
        }
    }

    private ConfigBitsManager() {
        this.mPackageSettings = new HashMap<>();
        this.mCommonSettings = new HashMap<>();
        this.mVersion = -1;
        addSettingItem("*", "*", new SettingItem(-1, -1, 1, 0));
    }

    public static ConfigBitsManager getInstance() {
        return Instance.INSTANCE;
    }

    public void setConfigBits(Bundle data) {
        if (data == null) {
            return;
        }
        int version = 0;
        int version2 = data.getInt("key_version", 0);
        if (version2 <= this.mVersion) {
            return;
        }
        Bundle settings = data.getBundle(KEY_XML_SETTINGS);
        this.mPackageSettings.clear();
        this.mCommonSettings.clear();
        this.mVersion = version2;
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter('|');
        for (String name : settings.keySet()) {
            Bundle modesConfigBits = settings.getBundle(name);
            if (modesConfigBits == null) {
                version2 = version2;
            } else if (!modesConfigBits.isEmpty()) {
                for (String mode : modesConfigBits.keySet()) {
                    if (GlobalConfigs.isModeSupported(mode)) {
                        ArrayList<Bundle> items = modesConfigBits.getParcelableArrayList(mode);
                        if (items == null) {
                            version2 = version2;
                        } else if (!items.isEmpty()) {
                            Iterator<Bundle> it = items.iterator();
                            while (it.hasNext()) {
                                Bundle bundle = it.next();
                                if (!items.isEmpty()) {
                                    int version3 = version2;
                                    Bundle settings2 = settings;
                                    SettingItem item = new SettingItem(bundle.getInt(KEY_REQ_FPS, -1), bundle.getInt(KEY_REQ_DISPLAY, -1), bundle.getInt(KEY_FLAGS, 0), bundle.getInt(KEY_REQ_CONFIG_BITS, 0));
                                    splitter.setString(name);
                                    Iterator<String> it2 = splitter.iterator();
                                    while (it2.hasNext()) {
                                        String pkgName = it2.next();
                                        addSettingItem(pkgName.trim(), mode, item);
                                    }
                                    version = 0;
                                    settings = settings2;
                                    version2 = version3;
                                }
                            }
                        }
                    }
                    version = version;
                    settings = settings;
                    version2 = version2;
                }
                version2 = version2;
            }
        }
    }

    public int getConfigBits(PhysicalDisplay display, int resolution, int fps, boolean usePrivateFps, boolean ignoreBrightness) throws Throwable {
        String pkgName = display.getWindowPkgName();
        String mode = String.valueOf(GlobalConfigs.getUserSettingRefreshRateMode());
        int flags = getFlags();
        synchronized (this) {
            try {
                ArrayList<SettingItem> items = getItemListLocked(pkgName, mode);
                if (items == null) {
                    return 0;
                }
                Iterator<SettingItem> it = items.iterator();
                while (it.hasNext()) {
                    SettingItem item = it.next();
                    if (item.configBits >= 0) {
                        if (item.fps != -1) {
                            try {
                                if (item.fps != fps) {
                                    continue;
                                }
                            } catch (Throwable th) {
                                th = th;
                                throw th;
                            }
                        }
                        if (item.display == -1 || item.display == display.getIdx()) {
                            if (item.flags == 0 || (item.flags & flags) != 0) {
                                if (display.isConfigBitsAllowed(resolution, fps, item.configBits, usePrivateFps, ignoreBrightness)) {
                                    return item.configBits;
                                }
                            }
                        }
                    }
                }
                return 0;
            } catch (Throwable th2) {
                th = th2;
            }
        }
    }

    private ArrayList<SettingItem> getItemListLocked(String pkgName, String mode) {
        HashMap<String, ArrayList<SettingItem>> modesConfigBits;
        ArrayList<SettingItem> items = null;
        if (pkgName != null && (modesConfigBits = this.mPackageSettings.get(pkgName)) != null && (items = modesConfigBits.get(mode)) == null) {
            items = modesConfigBits.get("*");
        }
        if (items == null && !this.mCommonSettings.isEmpty()) {
            ArrayList<SettingItem> items2 = this.mCommonSettings.get(mode);
            if (items2 == null) {
                return this.mCommonSettings.get("*");
            }
            return items2;
        }
        return items;
    }

    private void addSettingItem(String pkgName, String mode, SettingItem item) {
        HashMap<String, ArrayList<SettingItem>> modesConfigBits;
        synchronized (this) {
            if (pkgName.equals("*")) {
                modesConfigBits = this.mCommonSettings;
            } else {
                modesConfigBits = this.mPackageSettings.get(pkgName);
                if (modesConfigBits == null) {
                    modesConfigBits = new HashMap<>();
                    this.mPackageSettings.put(pkgName, modesConfigBits);
                }
            }
            ArrayList<SettingItem> items = modesConfigBits.get(mode);
            if (items == null) {
                items = new ArrayList<>();
                modesConfigBits.put(mode, items);
            }
            items.add(item);
        }
    }

    private void dumpSettingsLocked(PrintWriter pw, HashMap<String, ArrayList<SettingItem>> settings, String prefix) {
        if (!settings.isEmpty()) {
            for (String mode : settings.keySet()) {
                pw.print(prefix);
                pw.print("  mode_");
                pw.print(mode);
                pw.println(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                Iterator<SettingItem> it = settings.get(mode).iterator();
                while (it.hasNext()) {
                    SettingItem item = it.next();
                    pw.print(prefix);
                    pw.print("    ");
                    pw.println(item.toString());
                }
            }
        }
    }

    public void dump(PrintWriter pw, String prefix) {
        pw.print(prefix);
        pw.println("Version:" + this.mVersion);
        synchronized (this) {
            for (Map.Entry<String, HashMap<String, ArrayList<SettingItem>>> entry : this.mPackageSettings.entrySet()) {
                pw.print(prefix);
                pw.print("#");
                pw.println(entry.getKey());
                dumpSettingsLocked(pw, entry.getValue(), prefix);
            }
            if (!this.mCommonSettings.isEmpty()) {
                pw.print(prefix);
                pw.println("#*");
                dumpSettingsLocked(pw, this.mCommonSettings, prefix);
            }
        }
    }

    public int getFlags() {
        int flags = 0;
        if (GlobalConfigs.isNightMode()) {
            flags = 0 | 1;
        }
        if (GlobalConfigs.isWirelessCharged()) {
            return flags | 2;
        }
        return flags;
    }

    public static class SettingItem {
        public int configBits;
        public int display;
        public int flags;
        public int fps;

        public SettingItem(int inFps, int inDisplay, int inFlags, int inConfigBits) {
            this.fps = -1;
            this.display = -1;
            this.flags = 0;
            this.configBits = 0;
            this.fps = inFps;
            this.display = inDisplay;
            this.flags = inFlags;
            this.configBits = inConfigBits;
        }

        public String toString() {
            return String.format("fps=%d display=%d,flags=0x%x configBits=0x%x", Integer.valueOf(this.fps), Integer.valueOf(this.display), Integer.valueOf(this.flags), Integer.valueOf(this.configBits));
        }
    }
}
