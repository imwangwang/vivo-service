package com.vivo.services.profileinstaller;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.SystemProperties;
import com.android.server.pm.pkg.AndroidPackage;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ProfileInstallerService {
    private static final String TAG = "ProfileInstallerService";
    public static final int WRITE_PROFILE_TIMEOUT_IN_MILLIS = 5000;
    private static final boolean ENABLE = SystemProperties.getBoolean("persist.vivo.profileinstaller.enable", false);
    private static final boolean DEBUG = SystemProperties.getBoolean("persist.vivo.profileinstaller.debug", false);
    private static final ThreadPoolExecutor sExecutor = new ThreadPoolExecutor(0, 1, 0, TimeUnit.MILLISECONDS, new LinkedBlockingQueue());
    private static List<String> profileVersionConvertWhiteList = new ArrayList();

    static {
        profileVersionConvertWhiteList.add("com.smile.gifmaker");
    }

    public static void writeProfile(Context context, AndroidPackage pkg) throws ExecutionException, InterruptedException, TimeoutException {
        writeProfile(context, pkg, true);
    }

    public static void writeProfile(final Context context, final AndroidPackage pkg, boolean block) throws ExecutionException, InterruptedException, TimeoutException {
        if (!ENABLE) {
            return;
        }
        Future<?> future = sExecutor.submit(new Runnable() { // from class: com.vivo.services.profileinstaller.ProfileInstallerService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() throws PackageManager.NameNotFoundException {
                ProfileInstaller.writeProfile(context, pkg);
            }
        });
        if (!block) {
            return;
        }
        try {
            future.get(VivoBackupCommonUtil.RETRY_BIND_INTERVAL, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            VSlog.e(TAG, "failed to write profile" + e);
        } catch (CancellationException e2) {
            VSlog.e(TAG, "failed to write profile" + e2);
        } catch (ExecutionException e3) {
            VSlog.e(TAG, "failed to write profile" + e3);
        } catch (TimeoutException e4) {
            future.cancel(true);
            VSlog.e(TAG, "failed to write profile" + e4);
        }
    }

    public static boolean inProfileVersionConvertWhiteList(String packageName) {
        return profileVersionConvertWhiteList.contains(packageName);
    }
}
