package com.android.server.hangvivodebug;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import java.io.FileWriter;
import java.io.IOException;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class HangVivoDebugConfig {
    private static final String HANGTASK_CRITICALLIST = "hung_task_criticallist";
    private static final String HANGTASK_ENABLE = "hung_task_enable";
    private static final String HANGTASK_KEYWORD_CRITICALLIST = "hung_task_keyword_criticallist";
    private static final String HANGTASK_KEYWORD_WHITELIST = "hung_task_keyword_whitelist";
    private static final String HANGTASK_WHITELIST = "hung_task_whitelist";
    private static final String HANGVIVO_CONFIG_FILE = "/data/bbkcore/Hang_Vivo_Debug.xml";
    private static final String HANGVIVO_SWITCH = "hangvivo_switch";
    private static final String SWITCH_HANGVIVO_ON = "switch_hangvivo_on";
    private static final String TAG = "HangVivoDebugConfig";
    static Handler mHangVivoHandler;
    private static HangVivoDebugConfig sIntance;
    private final boolean IS_LOG_CTRL_OPEN;
    private AbsConfigurationManager mConfigurationManager;
    private Context mContext;
    private HandlerThread mHangVivoThread;
    private boolean mHangVivo_Switch;
    private ConfigurationObserver mSwitchObserver;
    private ContentValuesList mSwitchValuesList;
    private VivoFrameworkFactory mVivoFrameworkFactory;

    public static synchronized HangVivoDebugConfig getInstance() {
        if (sIntance == null) {
            sIntance = new HangVivoDebugConfig();
        }
        return sIntance;
    }

    private HangVivoDebugConfig() {
        this.IS_LOG_CTRL_OPEN = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes") || Build.TYPE.equals("eng");
        this.mHangVivo_Switch = true;
        this.mSwitchObserver = new ConfigurationObserver() { // from class: com.android.server.hangvivodebug.HangVivoDebugConfig.2
            public void onConfigChange(String file, String name) {
                if (HangVivoDebugConfig.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(HangVivoDebugConfig.TAG, "onConfigChange file:" + file + ",name=" + name);
                }
                if (HangVivoDebugConfig.this.mConfigurationManager == null) {
                    if (HangVivoDebugConfig.this.IS_LOG_CTRL_OPEN) {
                        VSlog.i(HangVivoDebugConfig.TAG, "mConfigurationManager is null");
                    }
                } else {
                    HangVivoDebugConfig.this.mSwitchValuesList = HangVivoDebugConfig.this.mConfigurationManager.getContentValuesList(HangVivoDebugConfig.HANGVIVO_CONFIG_FILE, HangVivoDebugConfig.HANGVIVO_SWITCH);
                    HangVivoDebugConfig.mHangVivoHandler.post(HangVivoDebugConfig.this.hangVivoRegister());
                }
            }
        };
    }

    public void init(Context context) {
        if (this.IS_LOG_CTRL_OPEN) {
            VSlog.i(TAG, "HangVivoDebugConfig inital..");
        }
        this.mContext = context;
        this.mHangVivoThread = new HandlerThread("HangVivoDebug");
        this.mHangVivoThread.start();
        mHangVivoHandler = new Handler(this.mHangVivoThread.getLooper());
        this.mVivoFrameworkFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
        if (this.mVivoFrameworkFactory != null) {
            this.mConfigurationManager = this.mVivoFrameworkFactory.getConfigurationManager();
            if (this.mConfigurationManager == null) {
                if (this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(TAG, "mConfigurationManager is null.");
                }
            } else {
                this.mSwitchValuesList = this.mConfigurationManager.getContentValuesList(HANGVIVO_CONFIG_FILE, HANGVIVO_SWITCH);
                if (this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(TAG, "HangVivoDebugConfig registerObserver..");
                }
                this.mConfigurationManager.registerObserver(this.mSwitchValuesList, this.mSwitchObserver);
                mHangVivoHandler.post(hangVivoRegister());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public Runnable hangVivoRegister() {
        return new Runnable() { // from class: com.android.server.hangvivodebug.HangVivoDebugConfig.1
            @Override // java.lang.Runnable
            public void run() {
                if (HangVivoDebugConfig.this.IS_LOG_CTRL_OPEN) {
                    VSlog.i(HangVivoDebugConfig.TAG, "start to update hangvivo_switch");
                }
                HangVivoDebugConfig.this.updateSwitchConfig();
            }
        };
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSwitchConfig() {
        try {
            if (this.mSwitchValuesList != null) {
                this.mHangVivo_Switch = this.mSwitchValuesList.getValue(SWITCH_HANGVIVO_ON) != null ? Boolean.parseBoolean(this.mSwitchValuesList.getValue(SWITCH_HANGVIVO_ON)) : true;
            }
            if (this.IS_LOG_CTRL_OPEN) {
                VSlog.i(TAG, "mHangVivo_Switch:" + this.mHangVivo_Switch);
            }
            doSysKme(this.mHangVivo_Switch);
            if (this.mSwitchValuesList != null) {
                String hung_task_enable = this.mSwitchValuesList.getValue(HANGTASK_ENABLE);
                if (hung_task_enable == null) {
                    hung_task_enable = "\n";
                }
                doSysKme2("/sys/kernel/hung_ctl/hung_task_enable", hung_task_enable);
                String hung_task_whitelist = this.mSwitchValuesList.getValue(HANGTASK_WHITELIST);
                if (hung_task_whitelist == null) {
                    hung_task_whitelist = "\n";
                }
                doSysKme2("/sys/kernel/hung_ctl/hung_task_whitelist", hung_task_whitelist);
                String hung_task_criticallist = this.mSwitchValuesList.getValue(HANGTASK_CRITICALLIST);
                if (hung_task_criticallist == null) {
                    hung_task_criticallist = "\n";
                }
                doSysKme2("/sys/kernel/hung_ctl/hung_task_criticallist", hung_task_criticallist);
                String hung_task_keyword_criticallist = this.mSwitchValuesList.getValue(HANGTASK_KEYWORD_CRITICALLIST);
                if (hung_task_keyword_criticallist == null) {
                    hung_task_keyword_criticallist = "\n";
                }
                doSysKme2("/sys/kernel/hung_ctl/hung_task_keyword_criticallist", hung_task_keyword_criticallist);
                String hung_task_keyword_whitelist = this.mSwitchValuesList.getValue(HANGTASK_KEYWORD_WHITELIST);
                if (hung_task_keyword_whitelist == null) {
                    hung_task_keyword_whitelist = "\n";
                }
                doSysKme2("/sys/kernel/hung_ctl/hung_task_keyword_whitelist", hung_task_keyword_whitelist);
                VSlog.i(TAG, "hung_task_enable:" + hung_task_enable + ",hung_task_whitelist:" + hung_task_whitelist + ",hung_task_criticallist:" + hung_task_criticallist + ",hung_task_keyword_criticallist:" + hung_task_keyword_criticallist + ",hung_task_keyword_whitelist:" + hung_task_keyword_whitelist);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void doSysKme(boolean switch_on) {
        try {
            FileWriter enable_monitor = new FileWriter("/sys/kernel/kme/wdt/enable_monitor");
            if (switch_on) {
                VSlog.i(TAG, "write: -100 to enable_monitor");
                enable_monitor.write("-100\n");
                VSlog.i(TAG, "write: -100 to end");
                enable_monitor.close();
            } else {
                VSlog.i(TAG, "write: -101 to enable_monitor");
                enable_monitor.write("-101\n");
                VSlog.i(TAG, "write: -101 to end");
                enable_monitor.close();
            }
        } catch (IOException e) {
            VSlog.i(TAG, "Failed to write to /sys/kernel/kme/wdt/enable_monitor");
        }
    }

    private void doSysKme2(String path, String value) {
        if (path == null) {
            return;
        }
        try {
            FileWriter enable_monitor = new FileWriter(path);
            if (value != null) {
                VSlog.i(TAG, "write " + value + " to " + path);
                enable_monitor.write(value);
                enable_monitor.close();
            }
        } catch (IOException e) {
            VSlog.i(TAG, "Failed to write to " + path);
        }
    }
}
