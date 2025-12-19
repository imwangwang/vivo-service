package com.android.server;

import android.content.Context;
import android.content.pm.PackageManagerInternal;
import android.os.Binder;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IVold;
import android.os.IVoldTaskListener;
import android.os.Looper;
import android.os.Message;
import android.os.PersistableBundle;
import android.os.PowerManager;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.ServiceSpecificException;
import android.os.StatFs;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.text.TextUtils;
import com.android.server.pm.pkg.AndroidPackage;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.daemon.VivoDmServiceProxy;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.services.vpivot.utils.PivotShell;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoStorageMgrServiceImpl implements IVivoStorageMgrService {
    private static final String DATA_AVAIL_SIZE_NAME = "data_avail_size";
    private static final String DATA_TOTAL_SIZE_NAME = "data_total_size";
    private static final boolean DEBUG_FIO = false;
    private static final String F2FS_STATUS_EVENT_ID = "F343";
    private static final String F2FS_STATUS_LITE = "status_lite";
    private static final String F2FS_STATUS_LITE_NUM = "F343|10004";
    private static final String F2FS_SYSFS_PATH = "/sys/fs/f2fs/";
    private static final String FIO_TAG = "FioService";
    private static final String FS_INIT_INFO = "/data/.fs_init_info.txt";
    private static final String FS_INIT_INFO_NUM = "F343|10006";
    private static final String FUSE_STAT_NUM = "F343|10007";
    private static final int H_VCODE_SEND_DATA = 21;
    private static final int IO_CLEAR = 0;
    private static final String IO_SPEED_NUM = "F343|10001";
    private static final String IO_SUM = "/sys/ufs/io_sum";
    private static final String IO_SUM_NUM = "F343|10002";
    private static final String NAND_INFO = "/sys/ufs/nand_info_dec";
    private static final String NAND_INFO_NUM = "F343|10003";
    private static final String PAGECACHE_STAT_NUM = "F343|10008";
    private static final String PAGECACHE_STAT_PATH = "/sys/kernel/pagecache_stat/pagecache_stat";
    private static final String TAG = "StorageMgrImpl";
    private static final String TAG_FIO = "StorageMgrFio";
    private static final int datesLimit = 14;
    private static final String fioPropertyName = "persist.vivo.fio.lasttime";
    private static final String fioPropertyNameTmp = "persist.vivo.fio.lasttimeTmp";
    private static Method sCheckFileExistsFunc = null;
    private static boolean sIsCheckFileExistsFuncLoaded = false;
    private final FioServiceHandler fio_handler;
    private Context mContext;
    private Handler mHandler;
    HashMap<String, String> SpeedDataMap = new HashMap<>();
    HashMap<String, String> FuseStatMap = new HashMap<>();

    public VivoStorageMgrServiceImpl(StorageManagerService service, Context context, Handler handler) {
        this.mContext = context;
        this.mHandler = handler;
        HandlerThread fio_thread = new HandlerThread(FIO_TAG);
        fio_thread.start();
        this.fio_handler = new FioServiceHandler(fio_thread.getLooper());
    }

    public int BinderService_checkFileExists(String filePath, IVold mVold) {
        int callingUid = Binder.getCallingUid();
        int result = -1;
        if (UserHandle.getAppId(callingUid) != 1000) {
            VSlog.w(TAG, "checkFileExists permission denied.uid == " + callingUid);
        } else {
            try {
                initRefVoldFuns(mVold);
                if (sCheckFileExistsFunc != null) {
                    result = ((Integer) sCheckFileExistsFunc.invoke(mVold, filePath)).intValue();
                } else {
                    VSlog.w(TAG, "checkFileExists is null.");
                }
            } catch (Exception e) {
                VSlog.w(TAG, "catch exception in checkFileExists :" + e);
            }
        }
        VSlog.d(TAG, "checkFileExists filePath:" + filePath + ", result:" + result);
        return result;
    }

    private void initRefVoldFuns(IVold mVold) {
        synchronized (VivoStorageMgrServiceImpl.class) {
            if (!sIsCheckFileExistsFuncLoaded) {
                if (mVold == null) {
                    return;
                }
                try {
                    sCheckFileExistsFunc = mVold.getClass().getDeclaredMethod("checkFileExists", String.class);
                    sCheckFileExistsFunc.setAccessible(true);
                    sIsCheckFileExistsFuncLoaded = true;
                } catch (Exception e) {
                    VSlog.w(TAG, "init ref fun ex " + e.toString());
                }
            }
            VSlog.i(TAG, "sIsCheckFileExistsFuncLoaded:" + sIsCheckFileExistsFuncLoaded);
        }
    }

    public void BinderService_fixupDir(String path, int uid, int gid, IVold mVold) {
        if (path == null || !path.startsWith("/data/media") || uid < 0 || mVold == null) {
            return;
        }
        int callingUid = Binder.getCallingUid();
        PackageManagerInternal pmInternal = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
        AndroidPackage callingPkg = pmInternal.getPackage(callingUid);
        AndroidPackage platform = pmInternal.getPackage(VivoPermissionUtils.OS_PKG);
        if (callingPkg == null || platform == null || callingPkg.getPackageName() == null) {
            return;
        }
        if (!callingPkg.getSigningDetails().signaturesMatchExactly(platform.getSigningDetails())) {
            VSlog.d(TAG, "finxupDir failed, because the calling do not have the platform signatures");
            return;
        }
        try {
            VSlog.d(TAG, "begin to finxupDir, path: " + path + ", callingPkg: " + callingPkg.getPackageName() + ", callingUid: " + callingUid);
            mVold.fixupPermission(path + "/", uid, gid);
        } catch (RemoteException | ServiceSpecificException e) {
            VSlog.e(TAG, "Failed to fixup app dir for " + uid, e);
        }
    }

    private boolean isTimeDisallowed() throws NumberFormatException {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        long currentTime = System.currentTimeMillis();
        String currentTimeStr = String.valueOf(currentTime);
        Date today = new Date(currentTime);
        long lastTime = currentTime;
        String lastTimeStr = SystemProperties.get(fioPropertyName, "0");
        if (lastTimeStr.equals("0")) {
            SystemProperties.set(fioPropertyName, currentTimeStr);
        } else {
            lastTime = Long.parseLong(lastTimeStr);
        }
        Date lastDate = new Date(lastTime);
        Calendar cal = Calendar.getInstance();
        cal.setTime(lastDate);
        cal.add(5, 14);
        Date dateLimit = cal.getTime();
        if (today.after(dateLimit)) {
            VSlog.e(TAG_FIO, "We run fio too many days. Today: " + formatter.format(today) + ", dateLimit: " + formatter.format(dateLimit));
            return true;
        }
        return false;
    }

    private boolean isTimeToRunAgain() throws NumberFormatException {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        long currentTime = System.currentTimeMillis();
        String currentTimeStr = String.valueOf(currentTime);
        Date today = new Date(currentTime);
        String lastTimeStr = SystemProperties.get(fioPropertyNameTmp, "0");
        if (lastTimeStr.equals("0")) {
            SystemProperties.set(fioPropertyNameTmp, currentTimeStr);
            VSlog.e(TAG_FIO, "fio isTimeToRunAgain: True");
            return true;
        }
        long lastTime = Long.parseLong(lastTimeStr);
        Date lastDate = new Date(lastTime);
        Calendar cal = Calendar.getInstance();
        cal.setTime(lastDate);
        cal.add(10, 2);
        Date dateLimit = cal.getTime();
        if (today.after(dateLimit)) {
            SystemProperties.set(fioPropertyNameTmp, currentTimeStr);
            VSlog.e(TAG_FIO, "fio isTimeToRunAgain: True");
            return true;
        }
        VSlog.e(TAG_FIO, "fio isTimeToRunAgain: false, fio Today: " + formatter.format(today) + ", dateLimit: " + formatter.format(dateLimit));
        return false;
    }

    private void runSpeedtest(IVold mVold) {
        if (!EventTransfer.getInstance().isEventEnabled(F2FS_STATUS_EVENT_ID, IO_SPEED_NUM, true)) {
            VSlog.i(TAG_FIO, "F343|10001 is disabled and we will clear the property: persist.vivo.fio.lasttime");
            SystemProperties.set(fioPropertyName, "0");
        }
        PowerManager pm = (PowerManager) this.mContext.getSystemService("power");
        if (pm == null) {
            VSlog.i(TAG_FIO, "PowerManager is null.");
            return;
        }
        if (pm.isScreenOn()) {
            return;
        }
        boolean isEventEnabled = EventTransfer.getInstance().isEventEnabled(F2FS_STATUS_EVENT_ID, IO_SPEED_NUM, false);
        if (isEventEnabled) {
            VSlog.i(TAG_FIO, "F343|10001 is enabled.");
        } else {
            VSlog.i(TAG_FIO, "F343|10001 is disabled.");
        }
        if (!isEventEnabled) {
            VSlog.i(TAG_FIO, "fio will not be run because F343|10001 is disabled.");
        } else if (isTimeDisallowed()) {
            VSlog.e(TAG_FIO, "fio will not be run for it has been run too many days.");
        } else {
            speedtest(mVold, 1, null);
        }
    }

    public void FioRunAndDelay(IVold mVold) {
        runSpeedtest(mVold);
        Random random = new Random();
        int ranValue = random.nextInt((18000 - 600) + 1) + 600;
        long delayTimeMs = ranValue * 1000;
        VSlog.i(TAG_FIO, "delay " + ranValue + " seconds.");
        this.fio_handler.sendMessageDelayed(this.fio_handler.obtainMessage(21), delayTimeMs);
    }

    class FioServiceHandler extends Handler {
        public FioServiceHandler(Looper looper) {
            super(looper);
        }

        private void f2fsBigdataGet(String sub_event_num, String path) {
            File directory = new File(path);
            File[] files = directory.listFiles();
            List<String> tfileNames = new ArrayList<>();
            if (files == null) {
                return;
            }
            for (File file : files) {
                if (file.isDirectory()) {
                    String name = file.getName();
                    if (name.contains("dm-")) {
                        tfileNames.add(file.getName());
                    }
                }
            }
            if (tfileNames.size() == 0) {
                return;
            }
            Collections.sort(tfileNames);
            String fileName = path + tfileNames.get(tfileNames.size() - 1) + "/" + VivoStorageMgrServiceImpl.F2FS_STATUS_LITE;
            VivoStorageMgrServiceImpl.this.fsBigdataGet(sub_event_num, fileName);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 21:
                    VivoStorageMgrServiceImpl.this.fsBigdataGet(VivoStorageMgrServiceImpl.NAND_INFO_NUM, VivoStorageMgrServiceImpl.NAND_INFO);
                    f2fsBigdataGet(VivoStorageMgrServiceImpl.F2FS_STATUS_LITE_NUM, VivoStorageMgrServiceImpl.F2FS_SYSFS_PATH);
                    VivoStorageMgrServiceImpl.this.fsBigdataGet(VivoStorageMgrServiceImpl.FS_INIT_INFO_NUM, VivoStorageMgrServiceImpl.FS_INIT_INFO);
                    VivoStorageMgrServiceImpl.this.fsBigdataGet(VivoStorageMgrServiceImpl.IO_SUM_NUM, VivoStorageMgrServiceImpl.IO_SUM);
                    VivoStorageMgrServiceImpl.this.fsBigdataGet(VivoStorageMgrServiceImpl.PAGECACHE_STAT_NUM, VivoStorageMgrServiceImpl.PAGECACHE_STAT_PATH);
                    if (VivoStorageMgrServiceImpl.this.SpeedDataMap.size() > 0) {
                        VivoStorageMgrServiceImpl.this.fsSingleEvent(VivoStorageMgrServiceImpl.F2FS_STATUS_EVENT_ID, VivoStorageMgrServiceImpl.IO_SPEED_NUM, System.currentTimeMillis(), 0L, VivoStorageMgrServiceImpl.this.SpeedDataMap);
                        VivoStorageMgrServiceImpl.this.SpeedDataMap.clear();
                    }
                    if (VivoStorageMgrServiceImpl.this.FuseStatMap.size() > 0) {
                        VivoStorageMgrServiceImpl.this.fsSingleEvent(VivoStorageMgrServiceImpl.F2FS_STATUS_EVENT_ID, VivoStorageMgrServiceImpl.FUSE_STAT_NUM, System.currentTimeMillis(), 0L, VivoStorageMgrServiceImpl.this.FuseStatMap);
                        VivoStorageMgrServiceImpl.this.FuseStatMap.clear();
                        break;
                    }
                    break;
            }
        }
    }

    private void enforcePermission(String perm) {
        this.mContext.enforceCallingOrSelfPermission(perm, perm);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dispatchOnStatus(IVoldTaskListener listener, int status, PersistableBundle extras) {
        if (listener != null) {
            try {
                listener.onStatus(status, extras);
            } catch (RemoteException e) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dispatchOnFinished(IVoldTaskListener listener, int status, PersistableBundle extras) {
        if (listener != null) {
            try {
                listener.onFinished(status, extras);
            } catch (RemoteException e) {
            }
        }
    }

    public void speedtest(IVold mVold, int flags, final IVoldTaskListener listener) {
        VSlog.i(TAG_FIO, "enter fio speedtest");
        enforcePermission("android.permission.MOUNT_FORMAT_FILESYSTEMS");
        try {
            mVold.speedtest(flags, new IVoldTaskListener.Stub() { // from class: com.android.server.VivoStorageMgrServiceImpl.1
                public void onStatus(int status, PersistableBundle extras) {
                    VivoStorageMgrServiceImpl.this.dispatchOnStatus(listener, status, extras);
                    if (status != 0) {
                        return;
                    }
                    String[] fio_result_type = {"read", "write", "ranRead", "ranWrite", "readErrCounter", "writeErrCounter", "ranReadErrCounter", "ranWriteErrCounter"};
                    for (String t : fio_result_type) {
                        String value = extras.getString(t);
                        if (value != null) {
                            VivoStorageMgrServiceImpl.this.SpeedDataMap.put(t, value);
                        }
                    }
                    String[] fuse_stat_type = {"write_cnt", "write_time_avg", "write_time_max", "write_ocnt_1", "write_ocnt_5", "write_ocnt_10", "write_ocnt_60", "revalidate_hit_cnt", "revalidate_miss_cnt"};
                    for (String t2 : fuse_stat_type) {
                        String value2 = extras.getString(t2);
                        if (value2 != null) {
                            VivoStorageMgrServiceImpl.this.FuseStatMap.put(t2, value2);
                        }
                    }
                }

                public void onFinished(int status, PersistableBundle extras) {
                    VivoStorageMgrServiceImpl.this.dispatchOnFinished(listener, status, extras);
                }
            });
        } catch (RemoteException e) {
            throw e.rethrowAsRuntimeException();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void fsSingleEvent(String moduleId, String eventId, long startTime, long duration, Map params) {
        boolean default_ret;
        if (!eventId.equals(IO_SPEED_NUM)) {
            default_ret = true;
        } else {
            default_ret = false;
        }
        boolean isEventEnabled = EventTransfer.getInstance().isEventEnabled(moduleId, eventId, default_ret);
        if (!isEventEnabled) {
            VSlog.i(TAG_FIO, "fsSingleEvent: " + moduleId + " : " + eventId + " is DISABLED.");
            return;
        }
        VSlog.i(TAG_FIO, "fsSingleEvent: " + moduleId + " : " + eventId + " is ENABLED.");
        String dataDir = Environment.getDataDirectory().getAbsolutePath();
        StatFs fs = new StatFs(dataDir);
        long available = fs.getAvailableBytes() >> 20;
        String available_mb = String.valueOf(available);
        params.put(DATA_AVAIL_SIZE_NAME, available_mb);
        long total = fs.getTotalBytes() >> 20;
        String total_mb = String.valueOf(total);
        params.put(DATA_TOTAL_SIZE_NAME, total_mb);
        EventTransfer.getInstance().singleEvent(moduleId, eventId, startTime, duration, params);
    }

    private String getNodeValue(String node, boolean logResult) throws IOException {
        String result = "";
        if (node == null) {
            return "";
        }
        if (!new File(node).exists()) {
            VSlog.i(TAG_FIO, "getNodeValue " + node + " is not exists!");
            return "";
        }
        FileReader fr = null;
        BufferedReader br = null;
        try {
            try {
                try {
                    fr = new FileReader(node);
                    br = new BufferedReader(fr);
                    while (true) {
                        String line = br.readLine();
                        if (line == null) {
                            break;
                        }
                        result = result + line + "\n";
                    }
                    result = result.trim();
                    try {
                        br.close();
                        fr.close();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                } catch (IOException ioe) {
                    VSlog.e(TAG_FIO, node + " getNodeValue io Exception", ioe);
                    ioe.printStackTrace();
                    if (br != null) {
                        br.close();
                    }
                    if (fr != null) {
                        fr.close();
                    }
                } catch (Exception e2) {
                    VSlog.e(TAG_FIO, node + " getNodeValue Exception", e2);
                    e2.printStackTrace();
                    if (br != null) {
                        br.close();
                    }
                    if (fr != null) {
                        fr.close();
                    }
                }
            } catch (Exception e3) {
                e3.printStackTrace();
            }
            if (logResult) {
                VSlog.i(TAG_FIO, "getNodeValue " + node + " result:\n" + result);
            }
            return result;
        } catch (Throwable th) {
            if (br != null) {
                try {
                    br.close();
                } catch (Exception e4) {
                    e4.printStackTrace();
                    throw th;
                }
            }
            if (fr != null) {
                fr.close();
            }
            throw th;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void fsBigdataGet(String sub_event_num, String path) {
        String[] lines;
        VivoDmServiceProxy mVivoDmServiceProxy;
        HashMap<String, String> fsMap = new HashMap<>();
        char c = 0;
        try {
            String path_buffer = getNodeValue(path, false);
            if (!TextUtils.isEmpty(path_buffer) && (lines = path_buffer.split("\n")) != null && lines.length != 0) {
                int length = lines.length;
                int i = 0;
                int i2 = 0;
                while (i2 < length) {
                    try {
                        String line = lines[i2];
                        String[] buff = line.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                        if (buff.length == 2) {
                            String key_name = buff[c].trim();
                            String value = buff[1].trim();
                            if (path.equals(IO_SUM)) {
                                key_name = "i" + key_name;
                            }
                            fsMap.put(key_name, value);
                        }
                        i++;
                        i2++;
                        c = 0;
                    } catch (Exception e) {
                        e = e;
                        try {
                            VSlog.i(TAG_FIO, "Failed fsBigdataGet sub_event_num: " + sub_event_num + " with path: " + path);
                            e.printStackTrace();
                        } catch (Throwable th) {
                            throw th;
                        }
                    } catch (Throwable th2) {
                        throw th2;
                    }
                }
                try {
                    try {
                        fsSingleEvent(F2FS_STATUS_EVENT_ID, sub_event_num, System.currentTimeMillis(), 0L, fsMap);
                        if (path.equals(IO_SUM) && (mVivoDmServiceProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"))) != null) {
                            String cmd_echo_zero = "OU9wlbvidIiQKhuoYK2Q8GZ2QTQpOYhNXvGuapONj7z1fnXFQl0UnIk9ZEvjJHO9hG87ssjOnAjzjQzivQr4/o648ZVe341gWdOzQEb1UI8a6sfeTrAxBumBOAr8k14vudneoDY9P/JYxNqTWto4rEkBkwEPuk+iqo0QS4NMYTpkrtlzWmylEpC9CqM6IRaUDghl1pGpWc172KG9vV3srPNgCiFNjafJCJVFdCTxr7zSwPxD5rSSMDEWq/8g1hp6i4BuG9GlanyEESQGF7zBoUfUKQNu04dAhxc1MVplUh1CQFlbE6bfKzLm0r4x4+55y6NFJvig4QoSD+RP6DEaiA==?0?";
                            String str = "OU9wlbvidIiQKhuoYK2Q8GZ2QTQpOYhNXvGuapONj7z1fnXFQl0UnIk9ZEvjJHO9hG87ssjOnAjzjQzivQr4/o648ZVe341gWdOzQEb1UI8a6sfeTrAxBumBOAr8k14vudneoDY9P/JYxNqTWto4rEkBkwEPuk+iqo0QS4NMYTpkrtlzWmylEpC9CqM6IRaUDghl1pGpWc172KG9vV3srPNgCiFNjafJCJVFdCTxr7zSwPxD5rSSMDEWq/8g1hp6i4BuG9GlanyEESQGF7zBoUfUKQNu04dAhxc1MVplUh1CQFlbE6bfKzLm0r4x4+55y6NFJvig4QoSD+RP6DEaiA==?1?";
                            String cmd = SystemProperties.get(PivotShell.VIVO_DAEMON_VERSION_PROP, "") != "" ? cmd_echo_zero + path : "echo 0 > " + path;
                            mVivoDmServiceProxy.runShell(cmd);
                        }
                    } catch (Throwable th3) {
                        throw th3;
                    }
                } catch (Exception e2) {
                    e = e2;
                    VSlog.i(TAG_FIO, "Failed fsBigdataGet sub_event_num: " + sub_event_num + " with path: " + path);
                    e.printStackTrace();
                }
            }
        } catch (Exception e3) {
            e = e3;
        } catch (Throwable th4) {
        }
    }

    public void run_fs_bigdata_handle(final IVold mVold) {
        if (mVold == null) {
            VSlog.e(TAG_FIO, "mVold is NULL");
            return;
        }
        if (this.fio_handler == null) {
            VSlog.e(TAG_FIO, "fio_handler is NULL");
            return;
        }
        String PROJECT_INFO = SystemProperties.get("ro.vivo.product.model", "unknown");
        if (PROJECT_INFO.contains("unknown") || PROJECT_INFO.contains("F")) {
            VSlog.e(TAG_FIO, "It is " + PROJECT_INFO + " and we will NOT run.");
        } else {
            if (!isTimeToRunAgain()) {
                return;
            }
            this.fio_handler.postDelayed(new Runnable() { // from class: com.android.server.VivoStorageMgrServiceImpl.2
                @Override // java.lang.Runnable
                public void run() {
                    VivoStorageMgrServiceImpl.this.FioRunAndDelay(mVold);
                }
            }, 10L);
        }
    }
}
