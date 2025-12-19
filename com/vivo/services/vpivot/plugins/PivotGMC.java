package com.vivo.services.vpivot.plugins;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.Trace;
import android.system.ErrnoException;
import android.system.Os;
import android.text.TextUtils;
import com.android.server.am.ActivityManagerService;
import com.vivo.common.utils.VLog;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.vpivot.utils.PivotConfigManager;
import com.vivo.services.vpivot.utils.PivotFile;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

/* loaded from: classes.dex */
public class PivotGMC extends PivotBase {
    private static final String GMC_KERNEL_ROOT_PATH = "sys/gmc";
    private static final int MSG_KGSL_COMPRESS = 1;
    private static final int MSG_KGSL_COMPRESS_FROZEN = 2;
    private static final int MSG_KGSL_COMPRESS_SCREEN_OFF = 3;
    public static final String SCREEN_ON_KEYWORD = "AT_ONCE";
    private static PivotGMC mInstance;
    private Context mContext;
    private Thread mDecompressThread;
    private LinkedList<DecompressCmd> mEventQ;
    private int mGmcPolicy;
    private Handler mHandler;
    private Looper mLooper;
    private Runnable mRunnable;
    private HandlerThread mWorkThread;
    private final String TAG = "VP_GMC";
    private final int APP_START_TYPE_NONE = 0;
    private final int APP_START_TYPE_COLD_START = 1;
    private final int APP_START_TYPE_HOT_START = 2;
    private final int APP_START_TYPE_WARM_START = 3;
    private long mDecompressTime = 0;
    private int mLastCompressedUid = 0;
    private final int KGSL_COMPRESS_DELAY_TIME = 5000;
    private final int KGSL_COMPRESS_SCREEN_OFF_DELAY_TIME = 5000;
    private final int KGSL_BETWEEN_COM_AND_DECOM_TIME = 3000;
    private final String BBK_LAUNCHER_NAME = "com.bbk.launcher2";
    private final String BBK_LAUNCHER_NAME_FOREIGN = "com.android.launcher3";
    private String mForegroundPkg = "unknown";
    private int mGMCKernelEnableStat = -1;
    private int mGMCSwitchEnableStat = 1;
    private List<String> mKGSLBlackList = new ArrayList();
    private List<String> mKGSLWhiteList = new ArrayList();

    public static final PivotGMC getInstance() {
        if (mInstance == null) {
            synchronized (PivotGMC.class) {
                if (mInstance == null) {
                    mInstance = new PivotGMC();
                }
            }
        }
        return mInstance;
    }

    private PivotGMC() {
        this.mGmcPolicy = 0;
        if (!isGMCEnable()) {
            return;
        }
        String strSoc = SystemProperties.get(ISystemPropKey.PRODUCT_PLATFORM, "");
        if (strSoc.contains("SM")) {
            this.mGmcPolicy = 1;
        } else if (strSoc.contains("MTK") || strSoc.contains("UMS")) {
            this.mGmcPolicy = 2;
        }
        if (this.mKGSLBlackList.size() == 0) {
            this.mKGSLBlackList.add("com.bbk.launcher2");
            this.mKGSLBlackList.add("com.android.launcher3");
            this.mKGSLBlackList.add("com.android.systemui");
            this.mKGSLBlackList.add("com.android.camera");
            this.mKGSLBlackList.add("com.vivo.upslide");
        }
        if (this.mKGSLWhiteList.size() == 0) {
            this.mKGSLWhiteList.add(QoSConstants.PKG_VIVO_HIBOARD);
            this.mKGSLWhiteList.add("com.vivo.videoeditor");
            this.mKGSLWhiteList.add("com.vivo.livewallpaper.orangecube");
            this.mKGSLWhiteList.add("com.vivo.systemblur.server");
        }
        this.mWorkThread = new HandlerThread("VivoPivotGMC");
        this.mWorkThread.start();
        this.mLooper = this.mWorkThread.getLooper();
        this.mHandler = new Handler(this.mLooper) { // from class: com.vivo.services.vpivot.plugins.PivotGMC.1
            @Override // android.os.Handler
            public void handleMessage(Message msg) throws NumberFormatException {
                switch (msg.what) {
                    case 1:
                        PivotGMC.this.handleMsgCompress();
                        break;
                    case 2:
                        PivotGMC.this.handleMsgCompressFrozen(((Integer) msg.obj).intValue());
                        break;
                    case 3:
                        PivotGMC.this.handleMsgCompressScreenOff();
                        break;
                }
            }
        };
    }

    public void initialize(Context context, Looper looper) {
        if (!isGMCEnable()) {
            return;
        }
        this.mContext = context;
        this.mEventQ = new LinkedList<>();
        this.mRunnable = new Runnable() { // from class: com.vivo.services.vpivot.plugins.PivotGMC.2
            @Override // java.lang.Runnable
            public void run() {
                long t2 = Process.myTid();
                QoSInjectorImpl.getInstance().setThreadQoS((int) t2, 160, true);
                while (true) {
                    synchronized (PivotGMC.this.mEventQ) {
                        while (PivotGMC.this.mEventQ.isEmpty()) {
                            try {
                                PivotGMC.this.mEventQ.wait();
                            } catch (InterruptedException e) {
                                VLog.e("VP_GMC", "Decompress thread interrupted", e);
                            }
                        }
                        DecompressCmd cmd = (DecompressCmd) PivotGMC.this.mEventQ.remove();
                        if (cmd != null) {
                            PivotGMC.this.processEventDecompress(cmd);
                        }
                    }
                }
            }
        };
        this.mDecompressThread = new Thread(this.mRunnable, "vpivot_decompress_thread");
        this.mDecompressThread.setPriority(10);
        this.mDecompressThread.start();
    }

    private class DecompressCmd {
        public String mName;
        public int mUid;

        public DecompressCmd(int uid, String name) {
            this.mUid = uid;
            this.mName = name;
        }
    }

    private int computeStartType(ProcessInfo proc) {
        if (proc == null || proc.mPid <= 0) {
            return 1;
        }
        return proc.hasShownUi() ? 2 : 3;
    }

    private void do_stop_compress_internal() {
        PivotFile.writeFile("/sys/gmc/gmc0/compress", String.valueOf(0));
    }

    private void do_decompress_internal(String pid_str, boolean is_need_read) {
        String[] arr_line;
        HashSet<String> ret_set;
        boolean z;
        if (this.mGmcPolicy == 1) {
            PivotFile.writeFile("/sys/gmc/gmc0/decompress", pid_str);
            return;
        }
        if (this.mGmcPolicy == 2) {
            if (is_need_read) {
                HashSet<String> ret_set2 = new HashSet<>();
                String procInfo = PivotFile.readFile("/sys/gmc/gmc0/procinfo");
                if (procInfo != null && procInfo.length() > 0 && (arr_line = procInfo.split("\n")) != null && arr_line.length > 0) {
                    int length = arr_line.length;
                    int i = 0;
                    while (i < length) {
                        String line = arr_line[i];
                        String[] line_split = line.split("\\s+");
                        if (line_split == null || line_split.length != 4) {
                            ret_set = ret_set2;
                            z = true;
                        } else {
                            z = true;
                            if (line_split[1].contains(pid_str)) {
                                ret_set = ret_set2;
                                String filePath = "/sys/gmc/" + line_split[1] + "/state";
                                VLog.d("VP_GMC", "do_decompresss_internal: " + filePath + " foreground");
                                PivotFile.writeFile(filePath, "foreground");
                            } else {
                                ret_set = ret_set2;
                            }
                        }
                        i++;
                        ret_set2 = ret_set;
                    }
                    return;
                }
                return;
            }
            String filePath2 = "/sys/gmc/" + pid_str + "/state";
            VLog.d("VP_GMC", "do_decompresss_internal: " + filePath2 + " foreground");
            PivotFile.writeFile(filePath2, "foreground");
        }
    }

    private void do_compress_internal(String pid_str) {
        if (this.mGmcPolicy == 1) {
            PivotFile.writeFile("/sys/gmc/gmc0/compress", pid_str);
        } else if (this.mGmcPolicy == 2) {
            String filePath = "/sys/gmc/" + pid_str + "/state";
            VLog.d("VP_GMC", "do_compress_internal: " + filePath + " background");
            PivotFile.writeFile(filePath, "background");
        }
    }

    private int do_parse_pid_str(String pid_str) throws NumberFormatException {
        int pid = 0;
        try {
            if (this.mGmcPolicy == 1) {
                pid = Integer.parseInt(pid_str);
            } else if (this.mGmcPolicy == 2) {
                pid = Integer.parseInt(pid_str.split("_")[0]);
            }
        } catch (Exception e) {
            VLog.e("VP_GMC", "do_parse_pid_str error: " + e.toString());
        }
        return pid;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void processEventDecompress(DecompressCmd cmd) {
        int uid = cmd.mUid;
        String procName = cmd.mName;
        this.mDecompressTime = SystemClock.uptimeMillis();
        if (uid == 0 && SCREEN_ON_KEYWORD.equals(procName)) {
            VLog.d("VP_GMC", "stop compress: reason screen_on");
            do_stop_compress_internal();
            this.mHandler.removeCallbacksAndMessages(null);
            return;
        }
        if (this.mContext == null || procName == null || isLauncher(procName)) {
            return;
        }
        if (uid == this.mLastCompressedUid) {
            VLog.d("VP_GMC", "Decompress doNothing: same uid=" + this.mLastCompressedUid);
            return;
        }
        this.mLastCompressedUid = uid;
        VLog.d("VP_GMC", "stop compress: reason app start");
        do_stop_compress_internal();
        this.mHandler.removeCallbacksAndMessages(null);
        List<ProcessInfo> procList = AppManager.getInstance().getProcessInfoList(uid, procName);
        if (procList.size() == 1) {
            int type = computeStartType(procList.get(0));
            if (type == 1) {
                return;
            }
        }
        Trace.traceBegin(64L, "do_decompress_" + procName + "(" + uid + ")");
        for (ProcessInfo processInfo : procList) {
            if (processInfo.mProcName == null || !processInfo.mProcName.contains("com.google.android.webview")) {
                VLog.d("VP_GMC", "Decompress procName=" + processInfo.mProcName + " pid=" + processInfo.mPid + " uid=" + processInfo.mUid);
                Trace.traceBegin(64L, "do_decompress_" + processInfo.mProcName + "_pid_" + processInfo.mPid);
                do_decompress_internal(String.valueOf(processInfo.mPid), true);
                Trace.traceEnd(64L);
            }
        }
        Trace.traceEnd(64L);
    }

    public void notifyEventDecompress(int uid, String procName) {
        if (!isGMCEnable() || this.mRunnable == null || this.mDecompressThread == null || !this.mDecompressThread.isAlive() || procName == null || isLauncher(procName)) {
            return;
        }
        VLog.d("VP_GMC", "notifyEventDecompress: uid=" + uid + ", procName=" + procName);
        try {
            DecompressCmd cmd = new DecompressCmd(uid, procName);
            synchronized (this.mEventQ) {
                this.mEventQ.add(cmd);
                this.mEventQ.notify();
            }
        } catch (Exception e) {
            VLog.e("VP_GMC", "Error parsing command " + e.toString());
        }
    }

    private HashSet<String> getGmcProcessId() throws NumberFormatException {
        String[] arr_line;
        HashSet<String> ret_set = new HashSet<>();
        String procInfo = PivotFile.readFile("/sys/gmc/gmc0/procinfo");
        if (procInfo == null || procInfo.length() <= 0 || (arr_line = procInfo.split("\n")) == null || arr_line.length <= 0) {
            return ret_set;
        }
        for (String line : arr_line) {
            String[] line_split = line.split("\\s+");
            if (line_split != null && line_split.length == 4) {
                try {
                    int already_compressed = Integer.parseInt(line_split[2]);
                    int need_compressed = Integer.parseInt(line_split[3]);
                    int diff = need_compressed - already_compressed;
                    if (already_compressed == 0) {
                        ret_set.add(line_split[1]);
                    }
                    if (diff > 0 && already_compressed / need_compressed < 0.7d) {
                        ret_set.add(line_split[1]);
                    }
                } catch (Exception e) {
                    VLog.e("VP_GMC", "getGmcProcessId error: " + line);
                }
            }
        }
        return ret_set;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleMsgCompress() throws NumberFormatException {
        if (!isLauncher(this.mForegroundPkg)) {
            VLog.d("VP_GMC", "Compress doNothing: reason not in launcher");
            return;
        }
        HashSet<String> pid_set = getGmcProcessId();
        Iterator<String> it = pid_set.iterator();
        while (it.hasNext()) {
            String pid_str = it.next();
            long now = SystemClock.uptimeMillis();
            if (now - this.mDecompressTime < 3000) {
                return;
            }
            int pid = do_parse_pid_str(pid_str);
            ProcessInfo procInfo = AppManager.getInstance().getProcessInfo(pid);
            if (procInfo != null && pid != ActivityManagerService.MY_PID && !this.mKGSLBlackList.contains(procInfo.mPkgName)) {
                if (this.mKGSLWhiteList.contains(procInfo.mPkgName)) {
                    VLog.d("VP_GMC", "Compress pid=" + pid + " procInfo=" + procInfo.mPkgName);
                    do_compress_internal(pid_str);
                } else if (!procInfo.isVisible() && !procInfo.isFgActivity()) {
                    if (!procInfo.hasShownUi()) {
                        VLog.d("VP_GMC", "skip app_not_showUi pid=" + pid + " procInfo=" + procInfo.mPkgName);
                    } else {
                        VLog.d("VP_GMC", "Compress pid=" + pid + " procInfo=" + procInfo.mPkgName);
                        do_compress_internal(pid_str);
                        VLog.d("VP_GMC", "Compress over pid=" + pid + " procInfo=" + procInfo.mPkgName);
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleMsgCompressFrozen(int uid) throws NumberFormatException {
        List<String> strGamePkgList = PivotConfigManager.getInstance().getGameSceneList();
        if (this.mForegroundPkg != null && strGamePkgList.contains(this.mForegroundPkg)) {
            if (this.DEBUG) {
                VLog.d("VP_GMC", "CompressFrozen doNothing: reason in game");
                return;
            }
            return;
        }
        HashSet<String> pid_set = getGmcProcessId();
        Iterator<String> it = pid_set.iterator();
        while (it.hasNext()) {
            String pid_str = it.next();
            int pid = do_parse_pid_str(pid_str);
            ProcessInfo procInfo = AppManager.getInstance().getProcessInfo(pid);
            if (procInfo != null && pid != ActivityManagerService.MY_PID && !procInfo.isVisible() && !procInfo.isFgActivity() && procInfo.mUid == uid) {
                VLog.d("VP_GMC", "CompressFrozen pid=" + pid + " procInfo=" + procInfo.mPkgName);
                do_compress_internal(pid_str);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleMsgCompressScreenOff() throws NumberFormatException {
        HashSet<String> pid_set = getGmcProcessId();
        Iterator<String> it = pid_set.iterator();
        while (it.hasNext()) {
            String pid_str = it.next();
            long now = SystemClock.uptimeMillis();
            if (now - this.mDecompressTime < 3000) {
                return;
            }
            int pid = do_parse_pid_str(pid_str);
            ProcessInfo procInfo = AppManager.getInstance().getProcessInfo(pid);
            if (procInfo != null && pid != ActivityManagerService.MY_PID && !this.mKGSLBlackList.contains(procInfo.mPkgName)) {
                if (this.mKGSLWhiteList.contains(procInfo.mPkgName)) {
                    VLog.d("VP_GMC", "CompressScreenOff pid=" + pid + " procInfo=" + procInfo.mPkgName);
                    do_compress_internal(pid_str);
                } else if (!procInfo.isVisible() && !this.mForegroundPkg.equals(procInfo.mPkgName)) {
                    VLog.d("VP_GMC", "CompressScreenOff pid=" + pid + " procInfo=" + procInfo.mPkgName);
                    do_compress_internal(pid_str);
                }
            }
        }
    }

    public void sendMessageCompress(int uid, String pkgName, boolean fore) {
        if (!isGMCEnable() || this.mContext == null || pkgName == null || !fore || this.mHandler == null) {
            return;
        }
        this.mForegroundPkg = pkgName;
        this.mLastCompressedUid = uid;
        if (isLauncher(pkgName)) {
            VLog.d("VP_GMC", "CompressDelay uid=" + uid + " pkg=" + pkgName);
            this.mHandler.removeMessages(1);
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(1), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
            return;
        }
        this.mHandler.removeCallbacksAndMessages(null);
    }

    public void sendMessageCompressFrozen(int uid, String pkgName) {
        if (!isGMCEnable() || this.mHandler == null) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (now - this.mDecompressTime < 3000) {
            VLog.d("VP_GMC", "CompressFrozen_msg_delay uid=" + uid + " pkg=" + pkgName);
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(2, Integer.valueOf(uid)), 3000L);
        } else {
            VLog.d("VP_GMC", "CompressFrozen_msg_atonce uid=" + uid + " pkg=" + pkgName);
            this.mHandler.sendMessage(this.mHandler.obtainMessage(2, Integer.valueOf(uid)));
        }
    }

    public void sendMessageCompressScreenOff() {
        if (isGMCEnable() && this.mHandler != null) {
            VLog.d("VP_GMC", "CompressScrennOff ");
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(3), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        }
    }

    private boolean isLauncher(String pkgName) {
        return TextUtils.equals(pkgName, "com.bbk.launcher2") || TextUtils.equals(pkgName, "com.android.launcher3");
    }

    private boolean isGMCEnable() throws ErrnoException {
        if (this.mGMCKernelEnableStat == -1) {
            try {
                Os.stat(GMC_KERNEL_ROOT_PATH);
                this.mGMCKernelEnableStat = 1;
            } catch (Exception e) {
                this.mGMCKernelEnableStat = 0;
                VLog.e("VP_GMC", "isGMCEnable error: ", e);
            }
        }
        if (this.DEBUG) {
            VLog.d("VP_GMC", "mGMCKernelEnableStat = " + this.mGMCKernelEnableStat + " , mGMCSwitchEnableStat = " + this.mGMCSwitchEnableStat);
        }
        return this.mGMCKernelEnableStat == 1 && this.mGMCSwitchEnableStat == 1;
    }

    public void setGMCSwitchEnableStat(String str) {
        if (TextUtils.isEmpty(str)) {
            return;
        }
        if (TextUtils.equals("0", str)) {
            this.mGMCSwitchEnableStat = 0;
        } else {
            this.mGMCSwitchEnableStat = 1;
        }
    }
}
