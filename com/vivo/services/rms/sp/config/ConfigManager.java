package com.vivo.services.rms.sp.config;

import android.content.Context;
import android.os.FileObserver;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Xml;
import com.android.server.display.common.config.LcmContext;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.rms.sp.SpManagerImpl;
import java.io.File;
import java.io.FileReader;
import java.io.PrintWriter;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import libcore.io.IoUtils;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ConfigManager {
    private static final String CONFIG_BBKCORE_FILE_PATH = "/data/bbkcore/super_process_config.new.xml";
    public static final int CONFIG_CHANGED_REASON_INIT = 1;
    public static final int CONFIG_CHANGED_REASON_PUSH = 2;
    private static final String CONFIG_DEFAULT_FILE_PATH = "/system/etc/super_process_config.new.xml";
    private static final String TAG = "SpManager";
    private static FileObserver mConfigFileObserver = null;
    private ConfigChangedCallback mConfigChangedCallback;
    private Handler mHandler;
    private boolean mIsEnabled;
    private final Object mLock;
    private final ArrayList<PackageConfig> mParsedConfigs;
    private Context mSystemContext;
    private final Runnable reloadRunnable;
    private final Runnable rewatchRunnable;

    public interface ConfigChangedCallback {
        void callback(int i);
    }

    private interface IVersion {
        boolean isIn(long j);
    }

    private static class ConfigManagerHandler extends Handler {
        private ConfigManagerHandler(Looper looper) {
            super(looper);
        }
    }

    private static class SingleVersion implements IVersion {
        private final long mInternalVersion;

        private SingleVersion(long version) {
            this.mInternalVersion = version;
        }

        @Override // com.vivo.services.rms.sp.config.ConfigManager.IVersion
        public boolean isIn(long version) {
            return this.mInternalVersion == version;
        }

        public String toString() {
            return "[" + this.mInternalVersion + "]";
        }
    }

    private static class VersionRange implements IVersion {
        private final long mMax;
        private final long mMin;

        private VersionRange(long min, long max) {
            this.mMin = min;
            this.mMax = max;
        }

        @Override // com.vivo.services.rms.sp.config.ConfigManager.IVersion
        public boolean isIn(long version) {
            return version <= this.mMax && version >= this.mMin;
        }

        public String toString() {
            if (this.mMax == Long.MAX_VALUE) {
                return "[>=" + this.mMin + "]";
            }
            return "[" + this.mMin + ", " + this.mMax + "]";
        }
    }

    private static class AttrList<T> {
        boolean allList;
        List<T> list;

        private AttrList(boolean all, List<T> list) {
            this.allList = all;
            this.list = list;
        }

        public String toString() {
            if (this.allList) {
                return "[ALL]";
            }
            if (this.list == null || this.list.size() <= 0) {
                return "[ERROR]";
            }
            StringBuilder sb = new StringBuilder();
            sb.append("[");
            for (int i = 0; i < this.list.size() - 1; i++) {
                sb.append(this.list.get(i)).append("|");
            }
            sb.append(this.list.get(this.list.size() - 1));
            sb.append("]");
            return sb.toString();
        }
    }

    private static class DeviceList extends AttrList<String> {
        private DeviceList(boolean all, List<String> list) {
            super(all, list);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public boolean inList(String deviceName) {
            return this.allList || this.list.contains(deviceName);
        }
    }

    private static class VersionList extends AttrList<IVersion> {
        private VersionList(boolean all, List<IVersion> list) {
            super(all, list);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public boolean inList(long versionCode) {
            if (this.allList) {
                return true;
            }
            for (T v : this.list) {
                if (v.isIn(versionCode)) {
                    return true;
                }
            }
            return false;
        }
    }

    private static class PackageConfig {
        private DeviceList disableList;
        private DeviceList enableList;
        private VersionList fwkVersions;
        private boolean needPermission;
        private String pkgName;
        private VersionList pkgVersions;

        private PackageConfig() {
            this.needPermission = false;
        }

        public String toString() {
            return String.format("-- %s:\n\tpackage version:%s\n\tframework version:%s\n\tenable list:%s\n\tdisbale list:%s\n\tneed permission:%s", this.pkgName, this.pkgVersions == null ? "NOT DEFINED" : this.pkgVersions.toString(), this.fwkVersions == null ? "NOT DEFINED" : this.fwkVersions.toString(), this.enableList == null ? "NOT DEFINED" : this.enableList.toString(), this.disableList != null ? this.disableList.toString() : "NOT DEFINED", Boolean.valueOf(this.needPermission));
        }
    }

    private static class XmlPath extends ArrayList<String> {
        private XmlPath() {
        }

        public void backward() {
            remove(size() - 1);
        }

        public void forward(String tagName) {
            add(tagName);
        }

        @Override // java.util.AbstractCollection
        public String toString() {
            String prefix = "";
            StringBuilder builder = new StringBuilder();
            Iterator<String> it = iterator();
            while (it.hasNext()) {
                String tag = it.next();
                builder.append(prefix);
                prefix = LcmContext.LCM_JSON_DELIMITER_OBJ;
                builder.append(tag);
            }
            return builder.toString();
        }
    }

    private static class Instance {
        private static final ConfigManager INSTANCE = new ConfigManager();

        private Instance() {
        }
    }

    public static ConfigManager getInstance() {
        return Instance.INSTANCE;
    }

    private ConfigManager() {
        this.mLock = new Object();
        this.mParsedConfigs = new ArrayList<>();
        this.mIsEnabled = false;
        this.mConfigChangedCallback = null;
        this.reloadRunnable = new Runnable() { // from class: com.vivo.services.rms.sp.config.ConfigManager.1
            @Override // java.lang.Runnable
            public void run() throws Throwable {
                ConfigManager.this.loadList(2);
            }
        };
        this.rewatchRunnable = new Runnable() { // from class: com.vivo.services.rms.sp.config.ConfigManager.2
            @Override // java.lang.Runnable
            public void run() throws Throwable {
                ConfigManager.this.loadList(2);
                ConfigManager.this.startWatching();
            }
        };
        this.mSystemContext = null;
    }

    public void setConfigChangedCallback(ConfigChangedCallback callback) {
        this.mConfigChangedCallback = callback;
    }

    private void handleConfigChangedChange(int reason) {
        if (this.mConfigChangedCallback != null) {
            this.mConfigChangedCallback.callback(reason);
        }
    }

    public void initialize(Context context) throws Throwable {
        this.mSystemContext = context;
        loadList(1);
        startWatching();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startLoadingThreadIfNeeded() {
        if (this.mHandler != null) {
            return;
        }
        synchronized (ConfigManager.class) {
            HandlerThread handlerThread = new HandlerThread("sp_config");
            handlerThread.start();
            this.mHandler = new ConfigManagerHandler(handlerThread.getLooper());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startWatching() {
        if (mConfigFileObserver != null) {
            mConfigFileObserver.stopWatching();
        }
        File listFile = new File(CONFIG_BBKCORE_FILE_PATH);
        if (!listFile.exists()) {
            try {
                if (!listFile.createNewFile()) {
                    VSlog.e("SpManager", "create watching file failed.");
                    return;
                }
            } catch (Exception e) {
                VSlog.e("SpManager", "create watching file failed.", e);
                return;
            }
        }
        mConfigFileObserver = new FileObserver(listFile, 1544) { // from class: com.vivo.services.rms.sp.config.ConfigManager.3
            @Override // android.os.FileObserver
            public void onEvent(int event, String path) {
                VSlog.d("SpManager", "event:" + event + " path:" + path);
                ConfigManager.this.startLoadingThreadIfNeeded();
                switch (event) {
                    case 8:
                        ConfigManager.this.mHandler.removeCallbacks(ConfigManager.this.reloadRunnable);
                        ConfigManager.this.mHandler.removeCallbacks(ConfigManager.this.rewatchRunnable);
                        ConfigManager.this.mHandler.post(ConfigManager.this.reloadRunnable);
                        break;
                    case 512:
                    case 1024:
                        ConfigManager.this.mHandler.removeCallbacks(ConfigManager.this.reloadRunnable);
                        ConfigManager.this.mHandler.removeCallbacks(ConfigManager.this.rewatchRunnable);
                        ConfigManager.this.mHandler.postDelayed(ConfigManager.this.rewatchRunnable, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                        break;
                }
            }
        };
        mConfigFileObserver.startWatching();
    }

    private static int parseVersion(String filename) throws XmlPullParserException {
        File listFile = new File(filename);
        if (!listFile.exists()) {
            return -1;
        }
        XmlPullParser parser = Xml.newPullParser();
        FileReader inFile = null;
        try {
            inFile = new FileReader(listFile);
            parser.setInput(inFile);
            while (parser.getEventType() != 1) {
                try {
                    if (parser.getEventType() == 2 && VivoMultiLandsConstants.CLIENT_CONFIG.equals(parser.getName())) {
                        return Integer.parseInt(parser.getAttributeValue(null, "version"));
                    }
                    parser.next();
                } catch (Exception e) {
                    VSlog.e("SpManager", "Parse config failed.", e);
                    return -1;
                } finally {
                    IoUtils.closeQuietly(inFile);
                }
            }
            return -1;
        } catch (Exception e2) {
            VSlog.e("SpManager", "Setup input stream failed.", e2);
            return -1;
        }
    }

    private static VersionList parseVersionString(String str) throws NumberFormatException {
        long j;
        List list = null;
        byte b = 0;
        byte b2 = 0;
        byte b3 = 0;
        if (str == null) {
            return null;
        }
        boolean z = true;
        if (str.trim().equals("*")) {
            return new VersionList(z, list);
        }
        ArrayList arrayList = new ArrayList();
        try {
            String[] strArrSplit = str.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            int length = strArrSplit.length;
            char c = 0;
            int i = 0;
            while (i < length) {
                String str2 = strArrSplit[i];
                if (str2.contains("-")) {
                    String[] strArrSplit2 = str2.split("-");
                    long j2 = Long.parseLong(strArrSplit2[c]);
                    if (strArrSplit2.length < 2) {
                        j = Long.MAX_VALUE;
                    } else {
                        j = Long.parseLong(strArrSplit2[1]);
                    }
                    if (j2 <= j) {
                        arrayList.add(new VersionRange(j2, j));
                    }
                } else {
                    arrayList.add(new SingleVersion(Long.parseLong(str2)));
                }
                i++;
                c = 0;
            }
            return new VersionList(false, arrayList);
        } catch (Exception e) {
            return null;
        }
    }

    private DeviceList parseDeviceList(String str) {
        List list = null;
        byte b = 0;
        byte b2 = 0;
        if (str == null) {
            return null;
        }
        String strTrim = str.replaceAll("[^\\p{ASCII}]", "").replace("\n", "").replace("\t", "").trim();
        if (strTrim.equals("*")) {
            return new DeviceList(true, list);
        }
        String[] strArrSplit = strTrim.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        ArrayList arrayList = new ArrayList();
        boolean z = false;
        for (String str2 : strArrSplit) {
            if (str2 != null && !TextUtils.isEmpty(str2.trim())) {
                arrayList.add(str2.trim());
            }
        }
        return new DeviceList(z, arrayList);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Unreachable blocks removed: 2, instructions: 3 */
    public void loadList(int i) throws Throwable {
        int i2;
        int i3;
        String str;
        DeviceList deviceList;
        int version = parseVersion(CONFIG_BBKCORE_FILE_PATH);
        int version2 = parseVersion(CONFIG_DEFAULT_FILE_PATH);
        if (version < 0 && version2 < 0) {
            return;
        }
        String str2 = version > version2 ? CONFIG_BBKCORE_FILE_PATH : CONFIG_DEFAULT_FILE_PATH;
        XmlPullParser xmlPullParserNewPullParser = Xml.newPullParser();
        Reader fileReader = null;
        try {
            fileReader = new FileReader(new File(str2));
            xmlPullParserNewPullParser.setInput(fileReader);
            boolean z = false;
            ArrayList arrayList = new ArrayList();
            try {
                String str3 = null;
                XmlPath xmlPath = new XmlPath();
                while (xmlPullParserNewPullParser.getEventType() != 1) {
                    if (xmlPullParserNewPullParser.getEventType() == 2) {
                        xmlPath.forward(xmlPullParserNewPullParser.getName());
                        if ("config.sps".equals(xmlPath.toString())) {
                            try {
                                z = !SystemAutoRecoverService.VALUE_SWITCH_OFF.equals(xmlPullParserNewPullParser.getAttributeValue(str3, "switch"));
                                i2 = version;
                                i3 = version2;
                                str = str2;
                            } catch (Exception e) {
                                e = e;
                                VSlog.e("SpManager", "Parse config failed.", e);
                                IoUtils.closeQuietly(fileReader);
                                return;
                            } catch (Throwable th) {
                                th = th;
                                IoUtils.closeQuietly(fileReader);
                                throw th;
                            }
                        } else if ("config.packages.package".equals(xmlPath.toString())) {
                            String attributeValue = xmlPullParserNewPullParser.getAttributeValue(str3, "name");
                            VersionList versionString = parseVersionString(xmlPullParserNewPullParser.getAttributeValue(str3, "pkg-version"));
                            VersionList versionString2 = parseVersionString(xmlPullParserNewPullParser.getAttributeValue(str3, "fwk-version"));
                            DeviceList deviceList2 = parseDeviceList(xmlPullParserNewPullParser.getAttributeValue(str3, "enable-on"));
                            i2 = version;
                            try {
                                deviceList = parseDeviceList(xmlPullParserNewPullParser.getAttributeValue(null, "disable-on"));
                                i3 = version2;
                                str = str2;
                            } catch (Exception e2) {
                                e = e2;
                                VSlog.e("SpManager", "Parse config failed.", e);
                                IoUtils.closeQuietly(fileReader);
                                return;
                            } catch (Throwable th2) {
                                th = th2;
                                IoUtils.closeQuietly(fileReader);
                                throw th;
                            }
                            try {
                                try {
                                    boolean zEquals = "true".equals(xmlPullParserNewPullParser.getAttributeValue(null, "need-permission"));
                                    PackageConfig packageConfig = new PackageConfig();
                                    packageConfig.pkgName = attributeValue;
                                    packageConfig.pkgVersions = versionString;
                                    packageConfig.fwkVersions = versionString2;
                                    packageConfig.enableList = deviceList2;
                                    packageConfig.disableList = deviceList;
                                    packageConfig.needPermission = zEquals;
                                    arrayList.add(packageConfig);
                                } catch (Throwable th3) {
                                    th = th3;
                                    IoUtils.closeQuietly(fileReader);
                                    throw th;
                                }
                            } catch (Exception e3) {
                                e = e3;
                                VSlog.e("SpManager", "Parse config failed.", e);
                                IoUtils.closeQuietly(fileReader);
                                return;
                            }
                        } else {
                            i2 = version;
                            i3 = version2;
                            str = str2;
                        }
                    } else {
                        i2 = version;
                        i3 = version2;
                        str = str2;
                        if (xmlPullParserNewPullParser.getEventType() == 3) {
                            xmlPath.backward();
                        }
                    }
                    xmlPullParserNewPullParser.next();
                    version = i2;
                    version2 = i3;
                    str2 = str;
                    str3 = null;
                }
                IoUtils.closeQuietly(fileReader);
                synchronized (this.mLock) {
                    this.mParsedConfigs.clear();
                    this.mParsedConfigs.addAll(arrayList);
                    this.mIsEnabled = z;
                }
                handleConfigChangedChange(i);
            } catch (Exception e4) {
                e = e4;
            } catch (Throwable th4) {
                th = th4;
                IoUtils.closeQuietly(fileReader);
                throw th;
            }
        } catch (Exception e5) {
            VSlog.e("SpManager", "Setup input stream failed.", e5);
            IoUtils.closeQuietly(fileReader);
        }
    }

    public boolean getIsEnabled() {
        boolean z;
        synchronized (this.mLock) {
            z = this.mIsEnabled;
        }
        return z;
    }

    public boolean isPackageEnabled(String pkgName, long versionCode) {
        synchronized (this.mLock) {
            Iterator<PackageConfig> it = this.mParsedConfigs.iterator();
            while (it.hasNext()) {
                PackageConfig p = it.next();
                if (p.pkgName.equals(pkgName)) {
                    if (p.disableList != null && p.disableList.inList(SpManagerImpl.DEVICE_NAME)) {
                        return false;
                    }
                    if (p.enableList != null && !p.enableList.inList(SpManagerImpl.DEVICE_NAME)) {
                        return false;
                    }
                    if (p.fwkVersions == null || p.fwkVersions.inList(SpManagerImpl.SUPER_PROCESS_FRAMEWORK_VERSION)) {
                        return p.pkgVersions == null || p.pkgVersions.inList(versionCode);
                    }
                    return false;
                }
            }
            return false;
        }
    }

    public boolean isPackageNeedPermission(String pkgName) {
        synchronized (this.mLock) {
            Iterator<PackageConfig> it = this.mParsedConfigs.iterator();
            while (it.hasNext()) {
                PackageConfig p = it.next();
                if (p.pkgName.equals(pkgName)) {
                    return p.needPermission;
                }
            }
            return false;
        }
    }

    public HashSet<String> copyPackageList() {
        HashSet<String> ret = new HashSet<>();
        synchronized (this.mLock) {
            Iterator<PackageConfig> it = this.mParsedConfigs.iterator();
            while (it.hasNext()) {
                PackageConfig p = it.next();
                ret.add(p.pkgName);
            }
        }
        return ret;
    }

    public void dump(PrintWriter pw) {
        pw.append("Current switch state: ").append((CharSequence) String.valueOf(getIsEnabled())).append("\n");
        pw.append("Current package configs:\n");
        synchronized (this.mLock) {
            Iterator<PackageConfig> it = this.mParsedConfigs.iterator();
            while (it.hasNext()) {
                PackageConfig row = it.next();
                pw.append((CharSequence) row.toString()).append("\n");
                pw.append((CharSequence) ("\tEnabled on this device:" + isPackageEnabled(row.pkgName, Helpers.getVersion(row.pkgName, this.mSystemContext)))).append("\n");
            }
        }
    }
}
