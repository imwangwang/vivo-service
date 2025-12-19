package com.vivo.services.touchscreen;

import android.content.Context;
import android.os.AsyncTask;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.NoSuchAlgorithmException;
import java.util.function.Consumer;
import org.json.JSONException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VtsTgpaLog {
    private static final Object mLogcatLock = new Object();
    private VtsCloudData mCloudDate;
    private Context mContext;
    private Handler mHandler;
    private final String TAG = "VtsTgpaLog";
    private final String VTS_TGPA_LOG_PATH = "/data/vendor/touchscreen/TGPA/";
    private final boolean DBG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private final String TGPA_EVENT_ID = "00135|012";
    private final int TGPA_MODULE_ID = 5101;
    private final int TGPA_EXTYPE = 1;
    private Process mLogcatProcess = null;
    private int mTgpaLogState = 0;
    private String mPkg = null;
    private String mSdkUserKey = null;
    private Runnable mDelayedTask = new Runnable() { // from class: com.vivo.services.touchscreen.VtsTgpaLog.1
        @Override // java.lang.Runnable
        public void run() {
            VSlog.i("VtsTgpaLog", "mDelayedTask run...");
            synchronized (VtsTgpaLog.mLogcatLock) {
                if (VtsTgpaLog.this.mHandler.hasCallbacks(VtsTgpaLog.this.mDelayedTask)) {
                    VtsTgpaLog.this.mHandler.removeCallbacks(VtsTgpaLog.this.mDelayedTask);
                }
                if (VtsTgpaLog.this.mLogcatProcess != null) {
                    VtsTgpaLog.this.mLogcatProcess.destroy();
                    VtsTgpaLog.this.mLogcatProcess = null;
                    VSlog.i("VtsTgpaLog", "Logcat capture stopped..");
                }
            }
        }
    };

    public VtsTgpaLog(Context context) {
        this.mHandler = null;
        this.mCloudDate = null;
        this.mContext = null;
        this.mContext = context;
        if (this.mHandler == null && Looper.myLooper() == Looper.getMainLooper()) {
            this.mHandler = new Handler();
        } else if (this.mHandler == null) {
            this.mHandler = new Handler(Looper.getMainLooper());
        }
        this.mCloudDate = new VtsCloudData(context);
    }

    private void deleteFilesAndSubDirs(File directory) {
        File[] files;
        if (directory.exists() && (files = directory.listFiles()) != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteFilesAndSubDirs(file);
                } else {
                    file.delete();
                }
            }
        }
        directory.delete();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startLogcatCapture() {
        VSlog.i("VtsTgpaLog", "VtsTgpaLog, tgpatest startLogcatCapture, Logcat capture start");
        if (this.mLogcatProcess != null) {
            VSlog.i("VtsTgpaLog", "error! Repetitive start of TGPA log saving");
            return;
        }
        File tgpaPathDir = new File("/data/vendor/touchscreen/TGPA/");
        if (!tgpaPathDir.exists()) {
            tgpaPathDir.mkdirs();
        } else {
            deleteFilesAndSubDirs(tgpaPathDir);
            tgpaPathDir.mkdirs();
        }
        String fileName_logcat = "logcat_tgpa_" + this.mPkg + "_" + this.mSdkUserKey + ".log";
        String cmd_logcat = "logcat _V_libvtsthp:V InputTransport:V _V_InputEventReceiver:V InputDispatcher:V InputReader:V _V_BBKTouchScreenServiceService:V *:S -v threadtime -f /data/vendor/touchscreen/TGPA/" + fileName_logcat + " -n 3 -r 20000";
        VSlog.i("VtsTgpaLog", "VtsTgpaLog, startLogcatCapture, cmd_logcat:" + cmd_logcat);
        try {
            this.mLogcatProcess = Runtime.getRuntime().exec(cmd_logcat);
        } catch (IOException e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopLogcatCapture() throws JSONException, NoSuchAlgorithmException {
        VSlog.i("VtsTgpaLog", "stopLogcatCapture...");
        synchronized (mLogcatLock) {
            if (this.mHandler.hasCallbacks(this.mDelayedTask)) {
                this.mHandler.removeCallbacks(this.mDelayedTask);
            }
            if (this.mLogcatProcess != null) {
                this.mLogcatProcess.destroy();
                this.mLogcatProcess = null;
                this.mTgpaLogState = 0;
                VSlog.i("VtsTgpaLog", "Logcat capture stopped..");
            }
        }
        File sourceDir = new File("/dev/touchscreen/");
        File destDir = new File("/data/vendor/touchscreen/TGPA/touchscreen/");
        if (!destDir.exists()) {
            destDir.mkdirs();
        }
        if (sourceDir.exists() && sourceDir.isDirectory() && destDir.exists() && destDir.isDirectory()) {
            try {
                final Path sourcePath = sourceDir.toPath();
                final Path destPath = destDir.toPath();
                Files.walk(sourcePath, new FileVisitOption[0]).forEach(new Consumer() { // from class: com.vivo.services.touchscreen.VtsTgpaLog$$ExternalSyntheticLambda0
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) throws IOException {
                        this.f$0.lambda$stopLogcatCapture$0(destPath, sourcePath, (Path) obj);
                    }
                });
            } catch (IOException e) {
            }
        }
        this.mCloudDate.VtsCloudDataSend(5101, "00135|012", 1, "/data/vendor/touchscreen/TGPA/", null, this.mPkg, this.mSdkUserKey);
        File tgpaPathDir = new File("/data/vendor/touchscreen/TGPA/");
        if (tgpaPathDir.exists()) {
            deleteFilesAndSubDirs(tgpaPathDir);
            VSlog.i("VtsTgpaLog", "delete " + tgpaPathDir.getAbsolutePath());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$stopLogcatCapture$0(Path destPath, Path sourcePath, Path source) throws IOException {
        Path dest = destPath.resolve(sourcePath.relativize(source));
        VSlog.i("VtsTgpaLog", "start copy " + source.toString() + " to " + dest.toString() + "...");
        try {
            Files.copy(source, dest, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            VSlog.i("VtsTgpaLog", "error copying file: " + e.getMessage() + "");
        }
        VSlog.i("VtsTgpaLog", "end copy");
    }

    public class TgpaLogTask extends AsyncTask<Void, Void, Void> {
        private static final Object lock = new Object();
        private final boolean isStartTask;

        public TgpaLogTask(boolean isStartTask) {
            this.isStartTask = isStartTask;
        }

        /* JADX INFO: Access modifiers changed from: protected */
        @Override // android.os.AsyncTask
        public Void doInBackground(Void... voids) {
            synchronized (lock) {
                if (this.isStartTask) {
                    VtsTgpaLog.this.startLogcatCapture();
                } else {
                    VtsTgpaLog.this.stopLogcatCapture();
                }
            }
            return null;
        }

        /* JADX INFO: Access modifiers changed from: protected */
        @Override // android.os.AsyncTask
        public void onPostExecute(Void result) {
            if (this.isStartTask) {
                VtsTgpaLog.this.mHandler.postDelayed(VtsTgpaLog.this.mDelayedTask, 900000L);
            }
        }
    }

    public void startTgpaLog(String pkg, String sdkUserKey) {
        VSlog.i("VtsTgpaLog", "startTgpaLog mTgpaLogState:" + this.mTgpaLogState);
        if (this.mTgpaLogState == 0) {
            this.mPkg = pkg;
            this.mSdkUserKey = sdkUserKey;
            new TgpaLogTask(true).execute(new Void[0]);
            this.mTgpaLogState = 1;
        }
    }

    public void stopTgpaLog(String pkg, String sdkUserKey) {
        VSlog.i("VtsTgpaLog", "stopTgpaLog mTgpaLogState:" + this.mTgpaLogState);
        if (this.mTgpaLogState == 1) {
            this.mTgpaLogState = 0;
            new TgpaLogTask(false).execute(new Void[0]);
        }
    }
}
