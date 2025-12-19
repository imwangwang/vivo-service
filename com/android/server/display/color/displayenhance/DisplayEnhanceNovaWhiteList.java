package com.android.server.display.color.displayenhance;

import android.content.Context;
import android.os.FileObserver;
import android.os.Handler;
import android.os.SystemProperties;
import android.provider.Settings;
import com.android.server.UnifiedConfigThread;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.RawFileContent;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DisplayEnhanceNovaWhiteList {
    private static final String AISR_APPS_SWITCH_SETTING = "aisr_apps_switch_setting";
    private static final String DEFAULT_WHITE_LIST_FILE_PATH = "/system/etc/vivo_displayic_policy.xml";
    private static final String MEMC_APPS_SUPPORT_LIST = "memc_apps_support_list";
    private static final String MEMC_APPS_SWITCH_SETTING = "memc_apps_switch_setting";
    private static final String NR_APPS_SWITCH_SETTING = "nr_apps_switch_setting";
    private static final String SDR2HDR_APPS_SWITCH_SETTING = "sdr2hdr_apps_switch_setting";
    static final String TAG = "DisplayEnhanceNovaWhiteList";
    public static final String WHITE_LIST_FILE_PATH = "/data/bbkcore/vivo_displayic_policy.xml";
    private static volatile DisplayEnhanceNovaWhiteList sDisplayEnhanceNovaWhiteList = null;
    private Context mContext;
    private FileObserver mFileObserver;
    private boolean DEBUG = SystemProperties.getBoolean(LcmProperty.DISPLAY_ENHANCE_DEBUG, true);
    public final HashMap<String, HashMap<String, PackageCtrlInfo>> mPackageWhiteListMap = new HashMap<>();
    public final HashMap<String, HashMap<String, String>> mToastMap = new HashMap<>();
    private List<String> mSupportMemcPkgList = new ArrayList();
    private List<String> mSupportSdr2hdrPkgList = new ArrayList();
    private List<String> mSupportNrPkgList = new ArrayList();
    private List<String> mSupportAisrPkgList = new ArrayList();
    public Map<String, Integer> mMemcAppSwitch = new HashMap();
    public Map<String, Integer> mSdr2hdrAppSwitch = new HashMap();
    public Map<String, Integer> mNrAppSwitch = new HashMap();
    public Map<String, Integer> mAisrAppSwitch = new HashMap();
    private ArrayList<String> mMemcAppSwitchOffList = new ArrayList<>();
    private ArrayList<String> mSdr2hdrAppSwitchOffList = new ArrayList<>();
    private ArrayList<String> mNrAppSwitchOffList = new ArrayList<>();
    private ArrayList<String> mAisrAppSwitchOffList = new ArrayList<>();
    private Handler mIoHandler = UnifiedConfigThread.getHandler();
    private ArrayList<WhiteListUpdataeListener> mWhiteListUpdataeListeners = new ArrayList<>();
    private AbsConfigurationManager mCMSmanager = null;
    private RawFileContent mRawFileContent = null;
    private String mFileContent = null;
    private boolean mAppInfoPasered = false;
    private Object mSupportPkgLock = new Object();
    private Runnable reObserverListRunnable = new Runnable() { // from class: com.android.server.display.color.displayenhance.DisplayEnhanceNovaWhiteList.2
        @Override // java.lang.Runnable
        public void run() throws IOException {
            if (DisplayEnhanceNovaWhiteList.this.DEBUG) {
                VSlog.d(DisplayEnhanceNovaWhiteList.TAG, " reObserverListRunnable ");
            }
            DisplayEnhanceNovaWhiteList.this.loadXmlResource(DisplayEnhanceNovaWhiteList.WHITE_LIST_FILE_PATH);
            DisplayEnhanceNovaWhiteList.this.observeFile();
        }
    };

    public interface WhiteListUpdataeListener {
        void updateWhiteList(List<String> list);
    }

    private DisplayEnhanceNovaWhiteList(Context context) {
        this.mContext = context;
    }

    public static DisplayEnhanceNovaWhiteList getInstance(Context context) {
        if (sDisplayEnhanceNovaWhiteList == null) {
            synchronized (DisplayEnhanceNovaWhiteList.class) {
                if (sDisplayEnhanceNovaWhiteList == null) {
                    sDisplayEnhanceNovaWhiteList = new DisplayEnhanceNovaWhiteList(context);
                }
            }
        }
        return sDisplayEnhanceNovaWhiteList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void observeFile() throws IOException {
        if (this.DEBUG) {
            VSlog.d(TAG, " start observer xml file!");
        }
        if (this.mFileObserver != null) {
            this.mFileObserver.stopWatching();
        }
        String str = WHITE_LIST_FILE_PATH;
        File file = new File(WHITE_LIST_FILE_PATH);
        try {
            if (!file.exists()) {
                if (this.DEBUG) {
                    VSlog.d(TAG, "backup file not exist ,create new one!");
                }
                file.createNewFile();
            }
        } catch (Exception e) {
            if (this.DEBUG) {
                VSlog.e(TAG, "create file error!");
            }
        }
        this.mFileObserver = new FileObserver(str) { // from class: com.android.server.display.color.displayenhance.DisplayEnhanceNovaWhiteList.1
            @Override // android.os.FileObserver
            public void onEvent(int event, String path) {
                if (DisplayEnhanceNovaWhiteList.this.DEBUG) {
                    VSlog.d(DisplayEnhanceNovaWhiteList.TAG, "observer file event=" + event + " path=" + path);
                }
                if (8 == event) {
                    DisplayEnhanceNovaWhiteList.this.loadXmlResource(DisplayEnhanceNovaWhiteList.WHITE_LIST_FILE_PATH);
                }
                if (event == 1024 || event == 512) {
                    if (DisplayEnhanceNovaWhiteList.this.DEBUG) {
                        VSlog.d(DisplayEnhanceNovaWhiteList.TAG, "observer file deleted");
                    }
                    DisplayEnhanceNovaWhiteList.this.mIoHandler.removeCallbacks(DisplayEnhanceNovaWhiteList.this.reObserverListRunnable);
                    DisplayEnhanceNovaWhiteList.this.mIoHandler.postDelayed(DisplayEnhanceNovaWhiteList.this.reObserverListRunnable, VivoNetEvolve.RETRY_INTERVAL_UNIT);
                }
            }
        };
        this.mFileObserver.startWatching();
    }

    public void loadWhiteListFormDisk() throws IOException {
        loadXmlResource(DEFAULT_WHITE_LIST_FILE_PATH);
        observeFile();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Failed to find 'out' block for switch in B:28:0x00ac. Please report as an issue. */
    /* JADX WARN: Removed duplicated region for block: B:79:0x01a7  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void loadXmlResource(java.lang.String r19) {
        /*
            Method dump skipped, instructions count: 858
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.displayenhance.DisplayEnhanceNovaWhiteList.loadXmlResource(java.lang.String):void");
    }

    private void putAppSupportList(List<String> datalist, String key) {
        String list = String.join(VivoWmsFoldUiUtil.COMMA_SEPARATOR, datalist);
        VSlog.d(TAG, "putAppSupportList " + list);
        try {
            Settings.System.putStringForUser(this.mContext.getContentResolver(), key, list, -2);
        } catch (Exception e) {
            VSlog.e(TAG, "putAppSwitchSetting: json exception ");
        }
    }

    public static class PackageCtrlInfo {
        public int ui_video_split = 0;
        public int memcLevel = 0;
        public int sdr2HdrLevel = 0;
        public int aisrLevel = 0;
        public int nrLevel = 0;
        public int control_by_app = 0;
        public int isGame = 0;

        public String toString() {
            return "PackageCtrlInfo{ui_video_split=" + this.ui_video_split + ", memcLevel=" + this.memcLevel + ", sdr2HdrLevel=" + this.sdr2HdrLevel + ", aisrLevel=" + this.aisrLevel + ", nrLevel=" + this.nrLevel + ", control_by_app=" + this.control_by_app + '}';
        }
    }

    public List<String> getSupportPkgList(int type) {
        switch (type) {
            case 0:
                if (this.DEBUG) {
                    VSlog.d(TAG, "SupportPkgList memc  =======================  type = " + type);
                    for (String s : this.mSupportMemcPkgList) {
                        VSlog.d(TAG, "key  =  " + s);
                    }
                }
                return this.mSupportMemcPkgList;
            case 1:
                if (this.DEBUG) {
                    VSlog.d(TAG, "SupportPkgList sdr2hdr  =======================  type = " + type);
                    for (String s2 : this.mSupportSdr2hdrPkgList) {
                        VSlog.d(TAG, "key  =  " + s2);
                    }
                }
                return this.mSupportSdr2hdrPkgList;
            case 5:
                if (this.DEBUG) {
                    VSlog.d(TAG, "SupportPkgList nr  =======================  type = " + type);
                    for (String s3 : this.mSupportNrPkgList) {
                        VSlog.d(TAG, "key  =  " + s3);
                    }
                }
                return this.mSupportNrPkgList;
            case 8:
                if (this.DEBUG) {
                    VSlog.d(TAG, "SupportPkgList aisr  =======================  type = " + type);
                    for (String s4 : this.mSupportAisrPkgList) {
                        VSlog.d(TAG, "key  =  " + s4);
                    }
                }
                return this.mSupportAisrPkgList;
            default:
                return null;
        }
    }

    public Map<String, Integer> getAppSwitchList(int type) {
        switch (type) {
            case 0:
                if (this.DEBUG) {
                    VSlog.d(TAG, "getAppSwitchList memc  =======================  type = " + type);
                    for (String s : this.mMemcAppSwitch.keySet()) {
                        VSlog.d(TAG, "key  =  " + s + ", value = " + this.mMemcAppSwitch.get(s));
                    }
                }
                return this.mMemcAppSwitch;
            case 1:
                if (this.DEBUG) {
                    VSlog.d(TAG, "getAppSwitchList sdr2hdr  =======================  type = " + type);
                    for (String s2 : this.mSdr2hdrAppSwitch.keySet()) {
                        VSlog.d(TAG, "key  =  " + s2 + ", value = " + this.mSdr2hdrAppSwitch.get(s2));
                    }
                }
                return this.mSdr2hdrAppSwitch;
            case 5:
                if (this.DEBUG) {
                    VSlog.d(TAG, "getAppSwitchList nr  =======================  type = " + type);
                    for (String s3 : this.mNrAppSwitch.keySet()) {
                        VSlog.d(TAG, "key  =  " + s3 + ", value = " + this.mNrAppSwitch.get(s3));
                    }
                }
                return this.mNrAppSwitch;
            case 8:
                if (this.DEBUG) {
                    VSlog.d(TAG, "getAppSwitchList aisr  =======================  type = " + type);
                    for (String s4 : this.mAisrAppSwitch.keySet()) {
                        VSlog.d(TAG, "key  =  " + s4 + ", value = " + this.mAisrAppSwitch.get(s4));
                    }
                }
                return this.mAisrAppSwitch;
            default:
                return null;
        }
    }

    public void setPackageSettingState(int type, String name, int state) {
        List<String> list = null;
        switch (type) {
            case 0:
                list = this.mMemcAppSwitchOffList;
                break;
            case 1:
                list = this.mSdr2hdrAppSwitchOffList;
                break;
            case 5:
                list = this.mNrAppSwitchOffList;
                break;
            case 8:
                list = this.mAisrAppSwitchOffList;
                break;
        }
        if (list == null) {
            VSlog.d(TAG, "setPackageSettingState error! type = " + type + ", name = " + name + ", state = " + state);
            return;
        }
        if (state == 0 && !list.contains(name)) {
            list.add(name);
        } else if (state == 1 && list.contains(name)) {
            list.remove(name);
        }
        putAppSwitchSetting(type, list);
    }

    private void putAppSwitchSetting(int type, List<String> l) {
        String list = String.join(VivoWmsFoldUiUtil.COMMA_SEPARATOR, l);
        String key = null;
        switch (type) {
            case 0:
                key = MEMC_APPS_SWITCH_SETTING;
                break;
            case 1:
                key = SDR2HDR_APPS_SWITCH_SETTING;
                break;
            case 5:
                key = NR_APPS_SWITCH_SETTING;
                break;
            case 8:
                key = AISR_APPS_SWITCH_SETTING;
                break;
        }
        VSlog.d(TAG, "putAppSwitchSetting list = " + list + ", key = " + key);
        if (key == null) {
            return;
        }
        try {
            Settings.System.putStringForUser(this.mContext.getContentResolver(), key, list, -2);
        } catch (Exception e) {
            VSlog.e(TAG, "putAppSwitchSetting: json exception ");
        }
    }

    private ArrayList<String> getAppSwitchSetting(int type) {
        String key = null;
        switch (type) {
            case 0:
                key = MEMC_APPS_SWITCH_SETTING;
                break;
            case 1:
                key = SDR2HDR_APPS_SWITCH_SETTING;
                break;
            case 5:
                key = NR_APPS_SWITCH_SETTING;
                break;
            case 8:
                key = AISR_APPS_SWITCH_SETTING;
                break;
        }
        if (key == null) {
            return new ArrayList<>();
        }
        String str = Settings.System.getStringForUser(this.mContext.getContentResolver(), key, -2);
        if (str == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(str.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)));
    }
}
