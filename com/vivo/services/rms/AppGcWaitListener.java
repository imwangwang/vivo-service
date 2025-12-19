package com.vivo.services.rms;

import android.content.Context;
import android.net.Credentials;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.os.Bundle;
import android.os.Process;
import android.os.SystemProperties;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.sdk.RmsSceneType;
import com.vivo.statistics.sdk.perf.PerfDataReporter;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AppGcWaitListener extends Thread {
    private static final long BLOCK_GC_THRESHOLD = 500;
    private static final int CLIENT_REPORT_ITEM_CNT = 42;
    private static final int DATA_VERSION = 2;
    private static final int FAILED_MAX_RETRY_TIMES = 20;
    private static final int ITEM_CUR_SIZE = 3;
    private static final int ITEM_GC_CAUSE = 32;
    private static final int ITEM_GROW_LIMIT = 16;
    private static final String REPORT_TAG = "gc_data";
    private static final String TAG = "AppGcWaitListener";
    private static final String mServerName = "app_gc_wait_listener";
    private Map<String, String> mAppVersionMap;
    private Context mContext;
    private int mCreateRetryTimes;
    private byte[] mDataBuffer;
    private int mFailedRetryTimes;
    private LocalServerSocket mServer;
    private String mSystemServerVersion;

    private static class Instance {
        private static final AppGcWaitListener INSTANCE = new AppGcWaitListener(AppGcWaitListener.mServerName);

        private Instance() {
        }
    }

    public static AppGcWaitListener getInstance() {
        return Instance.INSTANCE;
    }

    private AppGcWaitListener(String name) {
        super(TAG);
        this.mFailedRetryTimes = 0;
        this.mCreateRetryTimes = 0;
        this.mSystemServerVersion = "0";
        this.mDataBuffer = new byte[1024];
        this.mAppVersionMap = new HashMap();
        try {
            this.mServer = new LocalServerSocket(mServerName);
        } catch (IOException e) {
            VSlog.e(TAG, "failed to new local server first time :" + e.fillInStackTrace());
        }
    }

    public void initialize(Context context) {
        this.mContext = context;
        this.mSystemServerVersion = SystemProperties.get("ro.vivo.os.version", "0");
        start();
    }

    @Override // java.lang.Thread, java.lang.Runnable
    public void run() throws InterruptedException, IOException {
        if (this.mServer == null) {
            while (this.mCreateRetryTimes < 20) {
                VSlog.e(TAG, "create local socket failed, recreate, retry times:" + this.mCreateRetryTimes);
                try {
                    this.mServer = new LocalServerSocket(mServerName);
                    this.mCreateRetryTimes = 0;
                    break;
                } catch (IOException e) {
                    this.mCreateRetryTimes++;
                    try {
                        Thread.sleep(1000L);
                    } catch (InterruptedException e1) {
                        e1.printStackTrace();
                    }
                }
            }
        }
        if (this.mServer != null) {
            LocalSocket receiver = null;
            while (this.mFailedRetryTimes < 20) {
                try {
                    try {
                        receiver = this.mServer.accept();
                        if (receiver != null) {
                            receiver.setSoTimeout(100);
                            Credentials pc = receiver.getPeerCredentials();
                            int pid = pc.getPid();
                            int uid = pc.getUid();
                            if (Process.myPid() == pid) {
                                processClient(uid, pid, "system_server", receiver);
                                this.mFailedRetryTimes = 0;
                            } else {
                                ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(pid);
                                if (processInfo != null && processInfo.isVisible()) {
                                    processClient(uid, pid, processInfo.mPkgName, receiver);
                                    this.mFailedRetryTimes = 0;
                                }
                            }
                        }
                        if (receiver != null) {
                            try {
                                receiver.close();
                            } catch (IOException e2) {
                            }
                        }
                    } catch (Exception e3) {
                        this.mFailedRetryTimes++;
                        VSlog.e(TAG, "failed , retried " + this.mFailedRetryTimes + " times " + e3.fillInStackTrace());
                        try {
                            Thread.sleep(10L);
                        } catch (InterruptedException e12) {
                            e12.printStackTrace();
                        }
                        if (receiver != null) {
                            receiver.close();
                        }
                    }
                } catch (Throwable th) {
                    if (receiver != null) {
                        try {
                            receiver.close();
                        } catch (IOException e4) {
                        }
                    }
                    throw th;
                }
            }
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:12:0x0028, code lost:
    
        vivo.util.VSlog.d(com.vivo.services.rms.AppGcWaitListener.TAG, "message too long: truncating");
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void processClient(int r11, int r12, java.lang.String r13, android.net.LocalSocket r14) throws java.io.IOException {
        /*
            r10 = this;
            java.lang.String r0 = "read failed "
            java.lang.String r1 = "AppGcWaitListener"
            r2 = 1024(0x400, float:1.435E-42)
            r3 = 1024(0x400, float:1.435E-42)
            byte[] r4 = new byte[r3]
            r5 = 0
            r6 = 0
            java.io.InputStream r7 = r14.getInputStream()     // Catch: java.lang.Throwable -> L5d java.lang.Exception -> L5f
            r6 = r7
            r7 = 0
        L13:
            int r8 = r6.available()     // Catch: java.lang.Exception -> L30 java.lang.Throwable -> L5d
            if (r8 > 0) goto L1b
            if (r7 != 0) goto L2f
        L1b:
            if (r7 >= r3) goto L28
            int r8 = 1024 - r7
            int r8 = r6.read(r4, r7, r8)     // Catch: java.lang.Exception -> L30 java.lang.Throwable -> L5d
            r5 = r8
            if (r5 <= 0) goto L2f
            int r7 = r7 + r5
            goto L13
        L28:
            java.lang.String r3 = "message too long: truncating"
            vivo.util.VSlog.d(r1, r3)     // Catch: java.lang.Exception -> L30 java.lang.Throwable -> L5d
        L2f:
            goto L49
        L30:
            r3 = move-exception
            java.lang.StringBuilder r8 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L5d java.lang.Exception -> L5f
            r8.<init>()     // Catch: java.lang.Throwable -> L5d java.lang.Exception -> L5f
            java.lang.StringBuilder r8 = r8.append(r0)     // Catch: java.lang.Throwable -> L5d java.lang.Exception -> L5f
            java.lang.Throwable r9 = r3.fillInStackTrace()     // Catch: java.lang.Throwable -> L5d java.lang.Exception -> L5f
            java.lang.StringBuilder r8 = r8.append(r9)     // Catch: java.lang.Throwable -> L5d java.lang.Exception -> L5f
            java.lang.String r8 = r8.toString()     // Catch: java.lang.Throwable -> L5d java.lang.Exception -> L5f
            vivo.util.VSlog.e(r1, r8)     // Catch: java.lang.Throwable -> L5d java.lang.Exception -> L5f
        L49:
            java.lang.String r3 = new java.lang.String     // Catch: java.lang.Throwable -> L5d java.lang.Exception -> L5f
            java.nio.charset.Charset r8 = java.nio.charset.StandardCharsets.UTF_8     // Catch: java.lang.Throwable -> L5d java.lang.Exception -> L5f
            r9 = 0
            r3.<init>(r4, r9, r7, r8)     // Catch: java.lang.Throwable -> L5d java.lang.Exception -> L5f
            r10.doReport(r11, r12, r3, r13)     // Catch: java.lang.Throwable -> L5d java.lang.Exception -> L5f
            if (r6 == 0) goto L5c
            r6.close()     // Catch: java.io.IOException -> L5a
            goto L5c
        L5a:
            r0 = move-exception
            goto L7e
        L5c:
            goto L7e
        L5d:
            r0 = move-exception
            goto L7f
        L5f:
            r3 = move-exception
            java.lang.StringBuilder r7 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L5d
            r7.<init>()     // Catch: java.lang.Throwable -> L5d
            java.lang.StringBuilder r0 = r7.append(r0)     // Catch: java.lang.Throwable -> L5d
            java.lang.Throwable r7 = r3.fillInStackTrace()     // Catch: java.lang.Throwable -> L5d
            java.lang.StringBuilder r0 = r0.append(r7)     // Catch: java.lang.Throwable -> L5d
            java.lang.String r0 = r0.toString()     // Catch: java.lang.Throwable -> L5d
            vivo.util.VSlog.e(r1, r0)     // Catch: java.lang.Throwable -> L5d
            if (r6 == 0) goto L5c
            r6.close()     // Catch: java.io.IOException -> L5a
            goto L5c
        L7e:
            return
        L7f:
            if (r6 == 0) goto L87
            r6.close()     // Catch: java.io.IOException -> L85
            goto L87
        L85:
            r1 = move-exception
            goto L88
        L87:
        L88:
            throw r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.rms.AppGcWaitListener.processClient(int, int, java.lang.String, android.net.LocalSocket):void");
    }

    private String getVersionName(String pkgName) {
        if (this.mAppVersionMap.containsKey(pkgName)) {
            return this.mAppVersionMap.get(pkgName);
        }
        try {
            String version = this.mContext.getPackageManager().getPackageInfo(pkgName, 0).versionName;
            this.mAppVersionMap.put(pkgName, version);
            return version;
        } catch (Exception e) {
            return "";
        }
    }

    public boolean doReport(int uid, int pid, String strRaw, String pkgName) throws NumberFormatException {
        String report_name;
        String report_version;
        String[] strArr = strRaw.split("\t");
        if (strRaw == null || strRaw.isEmpty()) {
            VSlog.d(TAG, "invalid string");
            return false;
        }
        if (strArr.length != 42) {
            VSlog.d(TAG, "error: len=" + strArr.length + ", exp=42");
            return false;
        }
        long maxBlockTime = 0;
        try {
            if (Long.parseLong(strArr[32]) == 1) {
                maxBlockTime = Long.parseLong(strArr[16]);
            }
            if (maxBlockTime >= 500) {
                Bundle data = new Bundle();
                data.putInt(RmsSceneType.KEY_RMS_GC_ALLOC, Integer.parseInt(strArr[3]));
                data.putInt(RmsSceneType.KEY_RMS_GC_HEAP, Integer.parseInt(strArr[16]));
                data.putLong("time", maxBlockTime);
                data.putString("pkg", pkgName);
                try {
                    RmsInjectorImpl.getInstance().onProcessExceptionOccurred(1, uid, pid, data);
                } catch (Exception e) {
                    e = e;
                    VSlog.e(TAG, "parse error " + e);
                    return true;
                }
            }
            if (Process.myPid() == pid) {
                report_version = this.mSystemServerVersion;
                report_name = "system_server";
            } else {
                String report_version2 = getVersionName(pkgName);
                report_name = pkgName;
                report_version = report_version2;
            }
            PerfDataReporter.getInstance().reportOnce(REPORT_TAG, 2, new Object[]{report_name, report_version, Long.valueOf(Long.parseLong(strArr[1])), Long.valueOf(Long.parseLong(strArr[2])), Long.valueOf(Long.parseLong(strArr[3])), Long.valueOf(Long.parseLong(strArr[4])), Long.valueOf(Long.parseLong(strArr[5])), Long.valueOf(Long.parseLong(strArr[6])), Long.valueOf(Long.parseLong(strArr[7])), Long.valueOf(Long.parseLong(strArr[8])), Long.valueOf(Long.parseLong(strArr[9])), Long.valueOf(Long.parseLong(strArr[10])), Long.valueOf(Long.parseLong(strArr[11])), Long.valueOf(Long.parseLong(strArr[12])), Long.valueOf(Long.parseLong(strArr[13])), Long.valueOf(Long.parseLong(strArr[14])), Long.valueOf(Long.parseLong(strArr[15])), Long.valueOf(Long.parseLong(strArr[16])), Long.valueOf(Long.parseLong(strArr[17])), Long.valueOf(Long.parseLong(strArr[18])), Long.valueOf(Long.parseLong(strArr[19])), Long.valueOf(Long.parseLong(strArr[20])), Long.valueOf(Long.parseLong(strArr[21])), Integer.valueOf(Integer.parseInt(strArr[22])), Integer.valueOf(Integer.parseInt(strArr[23])), Integer.valueOf(Integer.parseInt(strArr[24])), Integer.valueOf(Integer.parseInt(strArr[25])), Integer.valueOf(Integer.parseInt(strArr[26])), Integer.valueOf(Integer.parseInt(strArr[27])), Integer.valueOf(Integer.parseInt(strArr[28])), Integer.valueOf(Integer.parseInt(strArr[29])), Integer.valueOf(Integer.parseInt(strArr[30])), Integer.valueOf(Integer.parseInt(strArr[31])), Integer.valueOf(Integer.parseInt(strArr[32])), Long.valueOf(Long.parseLong(strArr[33])), Long.valueOf(Long.parseLong(strArr[34])), Long.valueOf(Long.parseLong(strArr[35])), Long.valueOf(Long.parseLong(strArr[36])), Long.valueOf(Long.parseLong(strArr[37])), Long.valueOf(Long.parseLong(strArr[38])), Long.valueOf(Long.parseLong(strArr[39])), Long.valueOf(Long.parseLong(strArr[40])), Long.valueOf(Long.parseLong(strArr[41]))});
            VSlog.d(TAG, "report=" + strRaw);
            return true;
        } catch (Exception e2) {
            e = e2;
        }
    }
}
