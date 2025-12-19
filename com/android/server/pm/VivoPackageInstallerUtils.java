package com.android.server.pm;

import android.content.IIntentReceiver;
import android.content.IIntentSender;
import android.content.Intent;
import android.content.IntentSender;
import android.content.pm.PackageInstaller;
import android.os.Bundle;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import libcore.io.IoUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
final class VivoPackageInstallerUtils {
    final String TAG = "VivoPackageInstallerUtils";
    final PackageManagerService mPms;

    public VivoPackageInstallerUtils(PackageManagerService pms) {
        this.mPms = pms;
    }

    public void runInstall(ArrayList<String> apks) {
        Iterator<String> it = apks.iterator();
        while (it.hasNext()) {
            String file = it.next();
            runInstallOneApp(file);
        }
    }

    public void runInstallOneApp(String apkFile) {
        ArrayList<String> singleApks = new ArrayList<>(1);
        singleApks.add(apkFile);
        doRunInstall(singleApks);
    }

    public int runInstallOneApkWithResult(ArrayList<String> apkFile) {
        return doRunInstall(apkFile);
    }

    private int doRunInstall(ArrayList<String> apkFiles) {
        PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(1);
        params.installFlags |= 2;
        params.installFlags |= 64;
        int sessionId = this.mPms.mInstallerService.createSession(params, VivoPermissionUtils.OS_PKG, (String) null, 0);
        if (sessionId == 0) {
            return 1;
        }
        try {
            if (doWriteSplits(sessionId, apkFiles, calculateApkFilesSize(apkFiles)) != 0) {
                return 1;
            }
            if (doCommitSession(sessionId) != 0) {
                if (1 != 0) {
                    try {
                        doAbandonSession(sessionId);
                    } catch (Exception e) {
                    }
                }
                return 1;
            }
            if (0 != 0) {
                try {
                    doAbandonSession(sessionId);
                } catch (Exception e2) {
                }
            }
            return 0;
        } finally {
            if (1 != 0) {
                try {
                    doAbandonSession(sessionId);
                } catch (Exception e3) {
                }
            }
        }
    }

    private int doAbandonSession(int sessionId) {
        PackageInstaller.Session session = null;
        try {
            session = new PackageInstaller.Session(this.mPms.mInstallerService.openSession(sessionId));
            session.abandon();
            VSlog.e("VivoPackageInstallerUtils", "doAbandonSession:" + session);
            IoUtils.closeQuietly(session);
            return 0;
        } catch (Throwable th) {
            IoUtils.closeQuietly(session);
            throw th;
        }
    }

    private long calculateApkFilesSize(ArrayList<String> inPaths) {
        long sessionSize = 0;
        Iterator<String> it = inPaths.iterator();
        while (it.hasNext()) {
            String inPath = it.next();
            sessionSize += PackageManagerServiceUtils.calculateInstalledSize(inPath, (String) null);
        }
        return sessionSize;
    }

    private int doWriteSplits(int sessionId, ArrayList<String> splitPaths, long sessionSizeBytes) {
        boolean multipleSplits = splitPaths.size() > 1;
        Iterator<String> it = splitPaths.iterator();
        while (it.hasNext()) {
            String splitPath = it.next();
            String splitName = multipleSplits ? new File(splitPath).getName() : "base.apk";
            if (doWriteSplit(sessionId, splitPath, sessionSizeBytes, splitName, false) != 0) {
                return 1;
            }
        }
        return 0;
    }

    private int doWriteSplit(int sessionId, String inPath, long sizeBytes, String splitName, boolean logSuccess) throws IOException {
        ParcelFileDescriptor fd;
        long sizeBytes2;
        PackageInstaller.Session session = null;
        ParcelFileDescriptor fd2 = null;
        try {
        } catch (IOException e) {
            e = e;
        } catch (Throwable th) {
            e = th;
        }
        try {
            PackageInstaller.Session session2 = new PackageInstaller.Session(this.mPms.mInstallerService.openSession(sessionId));
            if (inPath != null) {
                try {
                    fd2 = openFileForSystem(inPath);
                    if (fd2 == null) {
                        IoUtils.closeQuietly(session2);
                        IoUtils.closeQuietly(fd2);
                        return -1;
                    }
                    long sizeBytes3 = fd2.getStatSize();
                    try {
                        if (sizeBytes3 < 0) {
                            VSlog.e("VivoPackageInstallerUtils", "Unable to get size of: " + inPath);
                            IoUtils.closeQuietly(session2);
                            IoUtils.closeQuietly(fd2);
                            return -1;
                        }
                        if (sizeBytes3 <= 0) {
                            VSlog.e("VivoPackageInstallerUtils", "Error: must specify a APK size");
                            IoUtils.closeQuietly(session2);
                            IoUtils.closeQuietly(fd2);
                            return 1;
                        }
                        session2.write(splitName, 0L, sizeBytes3, fd2);
                        fd = fd2;
                        sizeBytes2 = sizeBytes3;
                    } catch (IOException e2) {
                        e = e2;
                        session = session2;
                        try {
                            VSlog.e("VivoPackageInstallerUtils", "Error: failed to write; " + e.getMessage());
                            IoUtils.closeQuietly(session);
                            IoUtils.closeQuietly(fd2);
                            return 1;
                        } catch (Throwable th2) {
                            e = th2;
                            IoUtils.closeQuietly(session);
                            IoUtils.closeQuietly(fd2);
                            throw e;
                        }
                    } catch (Throwable th3) {
                        e = th3;
                        session = session2;
                        IoUtils.closeQuietly(session);
                        IoUtils.closeQuietly(fd2);
                        throw e;
                    }
                } catch (IOException e3) {
                    e = e3;
                    session = session2;
                } catch (Throwable th4) {
                    e = th4;
                    session = session2;
                }
            } else {
                fd = null;
                sizeBytes2 = sizeBytes;
            }
            if (logSuccess) {
                try {
                    VSlog.e("VivoPackageInstallerUtils", "Success: streamed " + sizeBytes2 + " bytes");
                } catch (IOException e4) {
                    e = e4;
                    session = session2;
                    fd2 = fd;
                    VSlog.e("VivoPackageInstallerUtils", "Error: failed to write; " + e.getMessage());
                    IoUtils.closeQuietly(session);
                    IoUtils.closeQuietly(fd2);
                    return 1;
                } catch (Throwable th5) {
                    e = th5;
                    session = session2;
                    fd2 = fd;
                    IoUtils.closeQuietly(session);
                    IoUtils.closeQuietly(fd2);
                    throw e;
                }
            }
            IoUtils.closeQuietly(session2);
            IoUtils.closeQuietly(fd);
            return 0;
        } catch (IOException e5) {
            e = e5;
            VSlog.e("VivoPackageInstallerUtils", "Error: failed to write; " + e.getMessage());
            IoUtils.closeQuietly(session);
            IoUtils.closeQuietly(fd2);
            return 1;
        } catch (Throwable th6) {
            e = th6;
            IoUtils.closeQuietly(session);
            IoUtils.closeQuietly(fd2);
            throw e;
        }
    }

    private ParcelFileDescriptor openFileForSystem(String inPath) throws FileNotFoundException {
        try {
            ParcelFileDescriptor fd = ParcelFileDescriptor.open(new File(inPath), 268435456);
            return fd;
        } catch (FileNotFoundException e) {
            VSlog.e("VivoPackageInstallerUtils", "Unable to open file " + inPath + ": " + e);
            return null;
        }
    }

    private int doCommitSession(int sessionId) {
        PackageInstaller.Session session = null;
        try {
            session = new PackageInstaller.Session(this.mPms.mInstallerService.openSession(sessionId));
            LocalIntentReceiver receiver = new LocalIntentReceiver();
            session.commit(receiver.getIntentSender());
            Intent result = receiver.getResult();
            int status = result.getIntExtra("android.content.pm.extra.STATUS", 1);
            if (status == 0) {
                VSlog.i("VivoPackageInstallerUtils", "install success");
            } else {
                VSlog.e("VivoPackageInstallerUtils", "Failure [" + result.getStringExtra("android.content.pm.extra.STATUS_MESSAGE") + "]");
            }
            return status;
        } finally {
            IoUtils.closeQuietly(session);
        }
    }

    private static class LocalIntentReceiver {
        private IIntentSender.Stub mLocalSender;
        private final LinkedBlockingQueue<Intent> mResult;

        private LocalIntentReceiver() {
            this.mResult = new LinkedBlockingQueue<>();
            this.mLocalSender = new IIntentSender.Stub() { // from class: com.android.server.pm.VivoPackageInstallerUtils.LocalIntentReceiver.1
                public void send(int code, Intent intent, String resolvedType, IBinder whitelistToken, IIntentReceiver finishedReceiver, String requiredPermission, Bundle options) throws InterruptedException {
                    try {
                        LocalIntentReceiver.this.mResult.offer(intent, 5L, TimeUnit.SECONDS);
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                }
            };
        }

        public IntentSender getIntentSender() {
            return new IntentSender(this.mLocalSender);
        }

        public Intent getResult() {
            try {
                return this.mResult.take();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
    }
}
