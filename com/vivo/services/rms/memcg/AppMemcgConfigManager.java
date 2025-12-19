package com.vivo.services.rms.memcg;

import android.content.Context;
import android.os.FileObserver;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.Xml;
import com.android.server.display.common.config.LcmContext;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.io.File;
import java.io.FileReader;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import libcore.io.IoUtils;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AppMemcgConfigManager {
    private static final String CONFIG_BBKCORE_FILE_PATH = "/data/bbkcore/app_memcg_default_config.xml";
    public static final int CONFIG_CHANGED_REASON_INIT = 1;
    public static final int CONFIG_CHANGED_REASON_PUSH = 2;
    private static final String CONFIG_DEFAULT_FILE_PATH = "/system/etc/app_memcg_default_config.xml";
    private static final String TAG = "AppMemcgConfMgr";
    private static FileObserver mConfigFileObserver = null;
    private AppMemcgConfigChangedCallback mConfigChangedCallback;
    private final ArrayList<String> mGroupConfigs;
    private Handler mHandler;
    private final Object mLock;
    private Context mSystemContext;
    private final Runnable reloadRunnable;
    private final Runnable rewatchRunnable;

    public interface AppMemcgConfigChangedCallback {
        void callback(int i);
    }

    private static class AppMemcgConfigManagerHandler extends Handler {
        private AppMemcgConfigManagerHandler(Looper looper) {
            super(looper);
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
        private static final AppMemcgConfigManager INSTANCE = new AppMemcgConfigManager();

        private Instance() {
        }
    }

    public static AppMemcgConfigManager getInstance() {
        return Instance.INSTANCE;
    }

    private AppMemcgConfigManager() {
        this.mLock = new Object();
        this.mGroupConfigs = new ArrayList<>();
        this.mConfigChangedCallback = null;
        this.reloadRunnable = new Runnable() { // from class: com.vivo.services.rms.memcg.AppMemcgConfigManager.1
            @Override // java.lang.Runnable
            public void run() throws XmlPullParserException {
                AppMemcgConfigManager.this.loadList(2);
            }
        };
        this.rewatchRunnable = new Runnable() { // from class: com.vivo.services.rms.memcg.AppMemcgConfigManager.2
            @Override // java.lang.Runnable
            public void run() throws XmlPullParserException {
                AppMemcgConfigManager.this.loadList(2);
                AppMemcgConfigManager.this.startWatching();
            }
        };
        this.mSystemContext = null;
    }

    public void setConfigChangedCallback(AppMemcgConfigChangedCallback callback) {
        this.mConfigChangedCallback = callback;
    }

    private void handleConfigChangedChange(int reason) {
        if (this.mConfigChangedCallback != null) {
            this.mConfigChangedCallback.callback(reason);
        }
    }

    public void initialize(Context context) throws XmlPullParserException {
        this.mSystemContext = context;
        loadList(1);
        startWatching();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startLoadingThreadIfNeeded() {
        if (this.mHandler != null) {
            return;
        }
        synchronized (AppMemcgConfigManager.class) {
            HandlerThread handlerThread = new HandlerThread("sp_config");
            handlerThread.start();
            this.mHandler = new AppMemcgConfigManagerHandler(handlerThread.getLooper());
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
                    VSlog.e(TAG, "create watching file failed.");
                    return;
                }
            } catch (Exception e) {
                VSlog.e(TAG, "create watching file failed.", e);
                return;
            }
        }
        mConfigFileObserver = new FileObserver(listFile, 1544) { // from class: com.vivo.services.rms.memcg.AppMemcgConfigManager.3
            @Override // android.os.FileObserver
            public void onEvent(int event, String path) {
                VSlog.d(AppMemcgConfigManager.TAG, "event:" + event + " path:" + path);
                AppMemcgConfigManager.this.startLoadingThreadIfNeeded();
                switch (event) {
                    case 8:
                        AppMemcgConfigManager.this.mHandler.removeCallbacks(AppMemcgConfigManager.this.reloadRunnable);
                        AppMemcgConfigManager.this.mHandler.removeCallbacks(AppMemcgConfigManager.this.rewatchRunnable);
                        AppMemcgConfigManager.this.mHandler.post(AppMemcgConfigManager.this.reloadRunnable);
                        break;
                    case 512:
                    case 1024:
                        AppMemcgConfigManager.this.mHandler.removeCallbacks(AppMemcgConfigManager.this.reloadRunnable);
                        AppMemcgConfigManager.this.mHandler.removeCallbacks(AppMemcgConfigManager.this.rewatchRunnable);
                        AppMemcgConfigManager.this.mHandler.postDelayed(AppMemcgConfigManager.this.rewatchRunnable, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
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
                    VSlog.e(TAG, "Parse config failed.", e);
                    return -1;
                } finally {
                    IoUtils.closeQuietly(inFile);
                }
            }
            return -1;
        } catch (Exception e2) {
            VSlog.e(TAG, "Setup input stream failed.", e2);
            return -1;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadList(int reason) throws XmlPullParserException {
        String fileToUse = CONFIG_DEFAULT_FILE_PATH;
        int defConfVersion = parseVersion(CONFIG_DEFAULT_FILE_PATH);
        int bbkConfVersion = parseVersion(CONFIG_BBKCORE_FILE_PATH);
        if (defConfVersion < bbkConfVersion) {
            fileToUse = CONFIG_BBKCORE_FILE_PATH;
            VSlog.e(TAG, "def=" + defConfVersion + " bbkV=" + bbkConfVersion + " use bbk config");
        }
        XmlPullParser parser = Xml.newPullParser();
        FileReader inFile = null;
        try {
            inFile = new FileReader(new File(fileToUse));
            parser.setInput(inFile);
            List<String> groupConfigs = new ArrayList<>();
            try {
                XmlPath path = new XmlPath();
                while (parser.getEventType() != 1) {
                    if (parser.getEventType() == 2) {
                        path.forward(parser.getName());
                        if ("config.cgroups.filter".equals(path.toString())) {
                            String filter = parser.getAttributeValue(null, "name");
                            groupConfigs.add(filter);
                        }
                    } else if (parser.getEventType() == 3) {
                        path.backward();
                    }
                    parser.next();
                }
                IoUtils.closeQuietly(inFile);
                synchronized (this.mLock) {
                    this.mGroupConfigs.clear();
                    this.mGroupConfigs.addAll(groupConfigs);
                }
                handleConfigChangedChange(reason);
            } catch (Exception e) {
                VSlog.e(TAG, "Parse config failed.", e);
            } finally {
                IoUtils.closeQuietly(inFile);
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "Setup input stream failed.", e2);
        }
    }

    public HashSet<String> copyAppGroupList() {
        HashSet<String> ret = new HashSet<>();
        synchronized (this.mLock) {
            Iterator<String> it = this.mGroupConfigs.iterator();
            while (it.hasNext()) {
                String p = it.next();
                ret.add(p);
            }
        }
        return ret;
    }

    public void dump(PrintWriter pw) {
        pw.append("Current memcg configs:\n");
        synchronized (this.mLock) {
            Iterator<String> it = this.mGroupConfigs.iterator();
            while (it.hasNext()) {
                String row = it.next();
                pw.append((CharSequence) row).append("\n");
            }
        }
    }
}
