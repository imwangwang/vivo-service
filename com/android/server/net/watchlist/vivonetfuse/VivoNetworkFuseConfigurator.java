package com.android.server.net.watchlist.vivonetfuse;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Message;
import android.util.Xml;
import com.android.internal.util.XmlUtils;
import com.android.server.net.watchlist.vivonetfuse.VivoAppStrategyJudger1;
import com.android.server.net.watchlist.vivonetfuse.VivoAppStrategyJudgerBase;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetworkFuseConfigurator extends Handler {
    static final boolean DBG = true;
    private static final int EVENT_LOAD_CONFIG = 0;
    private static final int EVENT_LOAD_ONLINE_CONFIG = 1;
    private static final int EVENT_LOAD_ONLINE_CONFIG_RETRY = 2;
    private static final int EVENT_SAVE_CONFIG = 3;
    private static final String NET_FUSE_CACHE_CONFIG_DIR = "/data/system/net_fuse_cache_configs";
    private static final String NET_FUSE_CACHE_CONFIG_FILE = "net_fuse_cache_configs.xml";
    private static final String NET_FUSE_DEFAULT_CONFIG_DIR = "/system/etc";
    private static final String NET_FUSE_DEFAULT_CONFIG_FILE = "net_fuse_default_configs.xml";
    private static final String ONLINE_CONFIG_DATABASE = "content://com.vivo.abe.unifiedconfig.provider/configs";
    private static final int ONLINE_CONFIG_MAX_RETRY = 4;
    private static final long ONLINE_CONFIG_RETRY_TIME = 10000;
    private static final long ONLINE_CONFIG_START_TIME = 5000;
    private static final String ONLINE_CONFIG_UPDATE_INTENT = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_NetworkFuse";
    private static final int STRATEGY_INDEX_DEFAULT = 0;
    private static final List<Integer> SUPPORTED_STRATEGY_INDEX = new ArrayList(Arrays.asList(0));
    static final String TAG = "VivoNetworkFuseConfigurator";
    static final boolean VDBG = false;
    private static final String XML_ATTR_NAME_ENABLE = "enable";
    private static final String XML_ATTR_NAME_ENABLE_GLOBAL = "enable_global";
    private static final String XML_ATTR_NAME_FUSE_DURATION = "fuse_duration";
    private static final String XML_ATTR_NAME_PACKAGE = "package_name";
    private static final String XML_ATTR_NAME_PRIORITY = "priority";
    private static final String XML_ATTR_NAME_STRATEGY_DETAILS = "strategy_details";
    private static final String XML_ATTR_NAME_STRATEGY_INDEX = "strategy_index";
    private static final String XML_ATTR_NAME_UPGRADE_DOMAINS = "upgrade_domains";
    private static final String XML_ATTR_NAME_VERSION = "version";
    private static final String XML_TAG_APP_CONFIG = "app_config";
    private static final String XML_TAG_CONFIGS = "network_fuse_app_configs";
    private static final String XML_TAG_STRATEGY = "strategy";
    private List<ApplicationConfig> mAppRawConfigList;
    private List<VivoAppStrategyJudgerBase.ApplicationStrategy> mAppStrategyList;
    private List<String> mAppUpgradeDomainList;
    private final Context mContext;
    private boolean mEnable;
    private final Handler mNetFuseTracker;
    private int mOnlineConfigRetryCount;
    private boolean mReady;
    private double mVersion;

    public VivoNetworkFuseConfigurator(Context context, Handler handler) {
        super(handler.getLooper());
        this.mOnlineConfigRetryCount = 0;
        this.mAppStrategyList = new ArrayList();
        this.mAppRawConfigList = new ArrayList();
        this.mAppUpgradeDomainList = new ArrayList();
        log("VivoNetworkFuseConfigurator init");
        this.mContext = context;
        this.mNetFuseTracker = handler;
        sendUniqueMessage(obtainMessage(0), 5000L);
        IntentFilter cfgFilter = new IntentFilter(ONLINE_CONFIG_UPDATE_INTENT);
        BroadcastReceiver mConfigUpdateReceiver = new BroadcastReceiver() { // from class: com.android.server.net.watchlist.vivonetfuse.VivoNetworkFuseConfigurator.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                VivoNetworkFuseConfigurator.this.sendUniqueMessage(VivoNetworkFuseConfigurator.this.obtainMessage(1), 0L);
            }
        };
        this.mContext.registerReceiver(mConfigUpdateReceiver, cfgFilter, 2);
    }

    public boolean getEnable() {
        return this.mEnable;
    }

    private void notifyConfigUpdate() {
        this.mNetFuseTracker.sendEmptyMessage(3000);
    }

    public List<VivoAppStrategyJudgerBase.ApplicationStrategy> getConfigList() {
        if (!this.mReady) {
            return new ArrayList();
        }
        return this.mAppStrategyList;
    }

    public List<String> getAppUpgradeDomainList() {
        return this.mAppUpgradeDomainList;
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) throws IOException, NumberFormatException {
        switch (msg.what) {
            case 0:
                loadConfig();
                break;
            case 1:
                loadOnlineConfig(false);
                break;
            case 2:
                loadOnlineConfig(true);
                break;
            case 3:
                if (msg.obj != null) {
                    byte[] configContent = (byte[]) msg.obj;
                    saveToLocalFile(configContent);
                    break;
                }
                break;
        }
    }

    private void loadConfig() throws IOException, NumberFormatException {
        byte[] configContent;
        boolean sucess = false;
        byte[] configContent2 = readByteFromFile(NET_FUSE_CACHE_CONFIG_DIR, NET_FUSE_CACHE_CONFIG_FILE);
        if (configContent2 != null && configContent2.length > 0) {
            sucess = loadAppStrategyConfigList(configContent2);
        }
        if (!sucess && (configContent = readByteFromFile(NET_FUSE_DEFAULT_CONFIG_DIR, NET_FUSE_DEFAULT_CONFIG_FILE)) != null && configContent.length > 0) {
            loadAppStrategyConfigList(configContent);
        }
        loadOnlineConfig(true);
    }

    private void loadOnlineConfig(boolean retryIfNeed) {
        log("loadOnlineConfig retryIfNeed:" + retryIfNeed);
        byte[] configContent = getOnlineConfigContent();
        boolean retry = false;
        if (configContent != null && configContent.length > 0) {
            if (loadAppStrategyConfigList(configContent)) {
                this.mOnlineConfigRetryCount = 0;
                sendUniqueMessage(obtainMessage(3, configContent), 0L);
                return;
            }
            return;
        }
        if (retryIfNeed) {
            if (this.mOnlineConfigRetryCount >= 0 && this.mOnlineConfigRetryCount <= 4) {
                retry = true;
            }
            log("loadOnlineConfig retryCount:" + this.mOnlineConfigRetryCount + ", need retry:" + retry);
            if (retry) {
                this.mOnlineConfigRetryCount++;
                sendUniqueMessage(obtainMessage(2), this.mOnlineConfigRetryCount * 10000);
            }
        }
    }

    private boolean loadAppStrategyConfigList(byte[] data) throws NumberFormatException, IOException {
        if (data == null || data.length <= 0) {
            loge("loadAppStrategyConfigList config data is empty!");
            return false;
        }
        boolean success = false;
        try {
            InputStream inputStream = new ByteArrayInputStream(data);
            try {
                XmlPullParser xpp = Xml.newPullParser();
                xpp.setInput(inputStream, "utf-8");
                success = loadAppStrategyConfigList(xpp);
                inputStream.close();
            } finally {
            }
        } catch (Exception e) {
            loge("loadAppStrategyConfigList failed Exception: " + e.getMessage());
        }
        log("loadAppStrategyConfigList done, success:" + success);
        return success;
    }

    private boolean loadAppStrategyConfigList(XmlPullParser xpp) throws NumberFormatException {
        boolean success = false;
        List<ApplicationConfig> appConfigList = null;
        try {
            XmlUtils.beginDocument(xpp, XML_TAG_CONFIGS);
            boolean configEnable = Boolean.parseBoolean(xpp.getAttributeValue(null, XML_ATTR_NAME_ENABLE_GLOBAL));
            double confVersion = Double.parseDouble(xpp.getAttributeValue(null, "version"));
            String upgradeDomains = xpp.getAttributeValue(null, XML_ATTR_NAME_UPGRADE_DOMAINS);
            if (confVersion > this.mVersion) {
                appConfigList = getAppConfigList(xpp);
            } else {
                loge("config version:" + confVersion + ", current version:" + this.mVersion + ", not update!");
            }
            if (appConfigList == null || appConfigList.size() <= 0) {
                return false;
            }
            log("loadAppStrategyConfigList enable_global:" + configEnable + ", version:" + confVersion);
            success = true;
            this.mEnable = configEnable;
            this.mVersion = confVersion;
            this.mAppRawConfigList.clear();
            this.mAppRawConfigList.addAll(appConfigList);
            parseAppUpgradeDomainList(upgradeDomains);
            parseRawConfigToAppStrategyList();
            return true;
        } catch (IOException e) {
            loge("Got IOException while loading appConfig." + e.toString());
            return success;
        } catch (NumberFormatException e2) {
            loge("Got NumberFormatException while loading appConfig." + e2.toString());
            return success;
        } catch (XmlPullParserException e3) {
            loge("Got XmlPullParserException while loading appConfig." + e3.toString());
            return success;
        } catch (Exception e4) {
            loge("Got Exception while loading appConfig." + e4.toString());
            return success;
        }
    }

    private void parseAppUpgradeDomainList(String upgradeDomains) {
        log("parseAppUpgradeDomainList start upgradeDomains:" + upgradeDomains);
        this.mAppUpgradeDomainList.clear();
        if (upgradeDomains == null || upgradeDomains.length() == 0) {
            return;
        }
        String[] upgradeDomainList = upgradeDomains.split(Pattern.quote("|"));
        if (upgradeDomainList != null && upgradeDomainList.length > 0) {
            for (String str : upgradeDomainList) {
                String upgradeDomain = str.trim();
                this.mAppUpgradeDomainList.add(upgradeDomain);
            }
        }
        log("parseAppUpgradeDomainList done mAppUpgradeDomainList: " + this.mAppUpgradeDomainList.toString());
    }

    private List<ApplicationConfig> getAppConfigList(XmlPullParser xpp) throws XmlPullParserException, IOException {
        ArrayList<ApplicationConfig> resultList = new ArrayList<>();
        nextTag(xpp, XML_TAG_APP_CONFIG);
        while (xpp.getEventType() != 1) {
            ApplicationConfig applicationConfig = getAppConfig(xpp);
            if (applicationConfig != null) {
                resultList.add(applicationConfig);
            }
            nextTag(xpp, XML_TAG_APP_CONFIG);
        }
        return resultList;
    }

    private ApplicationConfig getAppConfig(XmlPullParser xpp) {
        if (!XML_TAG_APP_CONFIG.equals(xpp.getName())) {
            loge("Expected app_config tag, current tag:" + xpp.getName());
            return null;
        }
        ApplicationConfig applicationConfig = null;
        try {
            String packageName = xpp.getAttributeValue(null, XML_ATTR_NAME_PACKAGE).trim();
            boolean enable = Boolean.parseBoolean(xpp.getAttributeValue(null, "enable").trim());
            List<Strategy> strategyList = getStrategyList(xpp);
            if (strategyList != null && strategyList.size() > 0) {
                applicationConfig = new ApplicationConfig(packageName, enable, strategyList);
            } else {
                loge("getAppConfig strategyList size is 0!");
            }
        } catch (Exception e) {
            loge("getAppConfig Got Exception while get appConfig: " + e.getMessage());
        }
        return applicationConfig;
    }

    private List<Strategy> getStrategyList(XmlPullParser xpp) throws XmlPullParserException, NumberFormatException, IOException {
        ArrayList<Strategy> resultList = new ArrayList<>();
        int eventType = xpp.getEventType();
        do {
            if (eventType == 2 && !XML_TAG_APP_CONFIG.equals(xpp.getName())) {
                Strategy strategy = getStrategy(xpp);
                if (strategy != null) {
                    resultList.add(strategy);
                }
            } else if (eventType == 3 && xpp.getName().equals(XML_TAG_APP_CONFIG)) {
                break;
            }
            eventType = xpp.next();
        } while (eventType != 1);
        if (eventType == 1) {
            throw new XmlPullParserException("Document ended before app_config end tag");
        }
        if (resultList.size() >= 2) {
            resultList.sort(new Comparator<Strategy>() { // from class: com.android.server.net.watchlist.vivonetfuse.VivoNetworkFuseConfigurator.2
                @Override // java.util.Comparator
                public int compare(Strategy o1, Strategy o2) {
                    return o2.priority - o1.priority;
                }
            });
        }
        return resultList;
    }

    private Strategy getStrategy(XmlPullParser xpp) throws NumberFormatException {
        if (!XML_TAG_STRATEGY.equals(xpp.getName())) {
            loge("Expected strategy tag, current tag:" + xpp.getName());
            return null;
        }
        Strategy strategy = null;
        try {
            int strategyIndex = Integer.parseInt(xpp.getAttributeValue(null, XML_ATTR_NAME_STRATEGY_INDEX).trim());
            int fuseDuration = Integer.parseInt(xpp.getAttributeValue(null, XML_ATTR_NAME_FUSE_DURATION).trim());
            int priority = Integer.parseInt(xpp.getAttributeValue(null, XML_ATTR_NAME_PRIORITY).trim());
            String strategyDetails = xpp.getAttributeValue(null, XML_ATTR_NAME_STRATEGY_DETAILS);
            if (SUPPORTED_STRATEGY_INDEX.contains(Integer.valueOf(strategyIndex))) {
                strategy = new Strategy(strategyIndex, fuseDuration, priority, strategyDetails);
            } else {
                loge("getStrategy failed, invalid strategy index: " + strategyIndex);
            }
        } catch (Exception e) {
            loge("getStrategy failed Exception: " + e.getMessage());
        }
        return strategy;
    }

    private byte[] readByteFromFile(String dir, String fileName) throws IOException {
        StringBuilder sb;
        File configFile;
        log("readByteFromFile:" + dir + File.separator + fileName);
        FileInputStream fis = null;
        byte[] bytes = null;
        try {
            try {
                configFile = new File(dir, fileName);
            } catch (Exception e) {
                loge("readByteFromFile failed! Exception: " + e.getMessage());
                if (0 != 0) {
                    try {
                        fis.close();
                    } catch (IOException e2) {
                        e = e2;
                        sb = new StringBuilder();
                        loge(sb.append("readByteFromFile close failed! Exception: ").append(e.getMessage()).toString());
                        return bytes;
                    }
                }
            }
            if (!configFile.exists()) {
                log("file:" + dir + File.separator + fileName + " not exists");
                if (0 == 0) {
                    return null;
                }
                try {
                    fis.close();
                    return null;
                } catch (IOException e3) {
                    loge("readByteFromFile close failed! Exception: " + e3.getMessage());
                    return null;
                }
            }
            FileInputStream fis2 = new FileInputStream(configFile);
            bytes = new byte[fis2.available()];
            int bytesNumber = fis2.read(bytes);
            if (bytesNumber == -1) {
                bytes = null;
            }
            try {
                fis2.close();
            } catch (IOException e4) {
                e = e4;
                sb = new StringBuilder();
                loge(sb.append("readByteFromFile close failed! Exception: ").append(e.getMessage()).toString());
                return bytes;
            }
            return bytes;
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    fis.close();
                } catch (IOException e5) {
                    loge("readByteFromFile close failed! Exception: " + e5.getMessage());
                }
            }
            throw th;
        }
    }

    private void writeByteToFile(String dir, String fileName, byte[] configContent) throws IOException {
        StringBuilder sb;
        log("saveToLocalFile");
        FileOutputStream fos = null;
        try {
            try {
                File directory = new File(dir);
                if (!directory.exists()) {
                    directory.mkdirs();
                }
                File configFile = new File(directory, fileName);
                if (configFile.exists()) {
                    configFile.delete();
                }
                configFile.createNewFile();
                fos = new FileOutputStream(configFile);
                fos.write(configContent);
                try {
                    fos.close();
                } catch (IOException e) {
                    e = e;
                    sb = new StringBuilder();
                    loge(sb.append("writeByteToFile fos close failed! Exception: ").append(e.getMessage()).toString());
                }
            } catch (Exception e2) {
                loge("saveToLocalFile failed! Exception: " + e2.getMessage());
                if (fos != null) {
                    try {
                        fos.close();
                    } catch (IOException e3) {
                        e = e3;
                        sb = new StringBuilder();
                        loge(sb.append("writeByteToFile fos close failed! Exception: ").append(e.getMessage()).toString());
                    }
                }
            }
        } catch (Throwable th) {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException e4) {
                    loge("writeByteToFile fos close failed! Exception: " + e4.getMessage());
                }
            }
            throw th;
        }
    }

    private void saveToLocalFile(byte[] configContent) throws IOException {
        StringBuilder sb;
        log("saveToLocalFile");
        FileOutputStream fos = null;
        BufferedOutputStream bos = null;
        DataOutputStream dos = null;
        try {
            try {
                File directory = new File(NET_FUSE_CACHE_CONFIG_DIR);
                if (!directory.exists()) {
                    directory.mkdirs();
                }
                File configFile = new File(directory, NET_FUSE_CACHE_CONFIG_FILE);
                if (configFile.exists()) {
                    configFile.delete();
                }
                configFile.createNewFile();
                fos = new FileOutputStream(configFile);
                bos = new BufferedOutputStream(fos);
                dos = new DataOutputStream(bos);
                dos.write(configContent);
                try {
                    dos.close();
                } catch (IOException e) {
                    loge("saveToLocalFile dos close failed! Exception: " + e.getMessage());
                }
                try {
                    bos.close();
                } catch (IOException e2) {
                    loge("saveToLocalFile bos close failed! Exception: " + e2.getMessage());
                }
                try {
                    fos.close();
                } catch (IOException e3) {
                    e = e3;
                    sb = new StringBuilder();
                    loge(sb.append("saveToLocalFile fos close failed! Exception: ").append(e.getMessage()).toString());
                }
            } catch (Exception e4) {
                loge("saveToLocalFile failed! Exception: " + e4.getMessage());
                if (dos != null) {
                    try {
                        dos.close();
                    } catch (IOException e5) {
                        loge("saveToLocalFile dos close failed! Exception: " + e5.getMessage());
                    }
                }
                if (bos != null) {
                    try {
                        bos.close();
                    } catch (IOException e6) {
                        loge("saveToLocalFile bos close failed! Exception: " + e6.getMessage());
                    }
                }
                if (fos != null) {
                    try {
                        fos.close();
                    } catch (IOException e7) {
                        e = e7;
                        sb = new StringBuilder();
                        loge(sb.append("saveToLocalFile fos close failed! Exception: ").append(e.getMessage()).toString());
                    }
                }
            }
        } finally {
        }
    }

    private void parseRawConfigToAppStrategyList() {
        if (this.mAppRawConfigList == null || this.mAppRawConfigList.size() == 0) {
            loge("parseRawConfigToAppStrategyList fail: RawConfigList is null or size is 0!");
            return;
        }
        this.mAppStrategyList.clear();
        for (ApplicationConfig config : this.mAppRawConfigList) {
            if (config.strategyList == null || config.strategyList.size() <= 0) {
                loge("strategyList is null or size <= 0, continue.");
            } else {
                VivoAppStrategyJudgerBase.ApplicationStrategy applicationStrategy = null;
                Strategy strategy = config.strategyList.get(0);
                switch (strategy.strategyIndex) {
                    case 0:
                        try {
                            applicationStrategy = new VivoAppStrategyJudger1.ApplicationStrategy1(config.packageName, config.enable, strategy.strategyIndex, strategy.strategyDetails, strategy.fuseDuration, Integer.parseInt(strategy.strategyDetails.trim()));
                            break;
                        } catch (Exception e) {
                            loge("parse STRATEGY_INDEX_DEFAULT failed! Exception: " + e.getMessage());
                            break;
                        }
                    default:
                        loge("parseRawConfigToAppStrategyList Unexpected strategyIndex: " + strategy);
                        break;
                }
                if (applicationStrategy != null) {
                    this.mAppStrategyList.add(applicationStrategy);
                }
            }
        }
        this.mReady = true;
        notifyConfigUpdate();
    }

    private static class ApplicationConfig {
        boolean enable;
        String packageName;
        List<Strategy> strategyList;

        public ApplicationConfig() {
            this.packageName = "";
            this.strategyList = new ArrayList(0);
        }

        public ApplicationConfig(String packageName, boolean enable, List<Strategy> strategyList) {
            this.packageName = "";
            this.strategyList = new ArrayList(0);
            this.packageName = packageName;
            this.enable = enable;
            this.strategyList = strategyList;
        }

        public String toString() {
            return "ApplicationConfig{packageName='" + this.packageName + "', enable=" + this.enable + ", strategyList=" + this.strategyList + '}';
        }
    }

    private static class Strategy {
        public static final int INVALID_STRATEGY_INDEX = -1;
        int fuseDuration;
        int priority;
        String strategyDetails;
        int strategyIndex;

        public Strategy() {
            this.strategyIndex = -1;
            this.strategyDetails = "";
        }

        public Strategy(int strategyIndex, int fuseDuration, int priority, String strategyDetails) {
            this.strategyIndex = -1;
            this.strategyDetails = "";
            this.strategyIndex = strategyIndex;
            this.fuseDuration = fuseDuration;
            this.priority = priority;
            this.strategyDetails = strategyDetails;
        }

        public String toString() {
            return "Strategy{strategyIndex=" + this.strategyIndex + ", fuseDuration=" + this.fuseDuration + ", priority=" + this.priority + ", strategyDetails='" + this.strategyDetails + "'}";
        }
    }

    private byte[] getOnlineConfigContent() {
        return getOnlineConfigContent("content://com.vivo.abe.unifiedconfig.provider/configs", "NetworkFuse", "1", "1", "NetworkFuse");
    }

    private byte[] getOnlineConfigContent(String uri, String moduleName, String type, String version, String identifier) {
        ContentResolver resolver = this.mContext.getContentResolver();
        String[] selectionArgs = {moduleName, type, version, identifier};
        Cursor cursor = null;
        try {
            try {
                cursor = resolver.query(Uri.parse(uri), null, null, selectionArgs, null);
                if (cursor != null) {
                    cursor.moveToFirst();
                    if (cursor.getCount() > 0) {
                        int id = cursor.getInt(0);
                        String targetIdentifier = cursor.getString(1);
                        String fileVersion = cursor.getString(2);
                        byte[] fileContent = cursor.getBlob(3);
                        log("getOnlineConfigContent id:" + id + ", targetIdentifier:" + targetIdentifier + ", fileVersion:" + fileVersion);
                        if (cursor != null) {
                            cursor.close();
                        }
                        return fileContent;
                    }
                    loge("getOnlineConfigContent online network fuse configs not found!");
                } else {
                    loge("getOnlineConfigContent cursor is null, lock failed, continue checking for update!");
                }
                if (cursor == null) {
                    return null;
                }
            } catch (Exception e) {
                loge("getOnlineConfigContent failed! Exception: " + e.getMessage());
                if (0 == 0) {
                    return null;
                }
            }
            cursor.close();
            return null;
        } catch (Throwable th) {
            if (0 != 0) {
                cursor.close();
            }
            throw th;
        }
    }

    private static void nextTag(XmlPullParser xpp, String tagName) throws XmlPullParserException, IOException {
        XmlUtils.nextElement(xpp);
        int type = xpp.getEventType();
        while (type != 1 && !xpp.getName().equals(tagName)) {
            XmlUtils.nextElement(xpp);
            type = xpp.getEventType();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendUniqueMessage(Message message, long delay) {
        if (hasMessages(message.what)) {
            removeMessages(message.what);
        }
        if (delay > 0) {
            sendMessageDelayed(message, delay);
        } else {
            sendMessage(message);
        }
    }

    private static void log(String s) {
        VSlog.d(TAG, s);
    }

    private static void loge(String s) {
        VSlog.e(TAG, s);
    }
}
