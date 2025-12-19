package com.vivo.dmgen;

import android.content.Context;
import android.os.Binder;
import com.android.server.LocalManagerRegistry;
import com.android.server.pm.PackageManagerLocal;
import java.io.File;
import java.util.Objects;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class Dmgen {
    public static final String APK_FILE_EXTENSION = ".apk";
    private static final int CREATE_FILE = 1;
    public static final String DEX_METADATA_FILE_EXTENSION = ".dm";
    public static final String DM_FOLDER = "dexmetadata";
    public static final String TAG = "Dmgen";
    private final Injector mInjector;

    private static native int createDexMetadata(String str, long j, String str2, String str3, boolean z, String str4);

    static {
        try {
            System.loadLibrary("dmgen");
        } catch (SecurityException se) {
            VSlog.e("Dmgen", "Encountered a security issue when loading dmgen library: " + se);
        } catch (UnsatisfiedLinkError ule) {
            VSlog.e("Dmgen", "Can't load dmgen library: " + ule);
        }
    }

    public Dmgen(Context context) {
        this.mInjector = new Injector(context);
    }

    /* JADX WARN: Can't wrap try/catch for region: R(20:160|8|9|(2:190|11)|16|(1:18)(1:19)|20|(3:186|22|(4:24|(1:26)|27|28)(5:184|29|30|187|31))(1:51)|180|52|53|178|54|(6:(4:169|56|57|(21:193|59|60|176|61|62|167|63|(8:64|65|(3:67|165|68)(1:205)|80|81|171|84|206)|69|70|163|71|198|72|73|170|(3:114|(1:116)|117)(2:118|(1:120)(1:121))|(2:201|123)|129|130))|170|(0)(0)|(0)|129|130)|108|109|110|173|111|112) */
    /* JADX WARN: Code restructure failed: missing block: B:12:0x0058, code lost:
    
        if (r1.isUpdatedSystemApp() != false) goto L16;
     */
    /* JADX WARN: Code restructure failed: missing block: B:133:0x0248, code lost:
    
        r0 = move-exception;
     */
    /* JADX WARN: Code restructure failed: missing block: B:134:0x0249, code lost:
    
        r1 = r0;
     */
    /* JADX WARN: Removed duplicated region for block: B:114:0x01de A[Catch: all -> 0x0244, TRY_ENTER, TryCatch #11 {all -> 0x0244, blocks: (B:114:0x01de, B:116:0x01e4, B:117:0x01e7, B:118:0x01fc, B:120:0x0202, B:121:0x021e), top: B:170:0x01dc }] */
    /* JADX WARN: Removed duplicated region for block: B:118:0x01fc A[Catch: all -> 0x0244, TryCatch #11 {all -> 0x0244, blocks: (B:114:0x01de, B:116:0x01e4, B:117:0x01e7, B:118:0x01fc, B:120:0x0202, B:121:0x021e), top: B:170:0x01dc }] */
    /* JADX WARN: Removed duplicated region for block: B:161:0x0263 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:201:0x0234 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:208:? A[Catch: Exception -> 0x026d, all -> 0x029a, SYNTHETIC, TRY_LEAVE, TryCatch #0 {Exception -> 0x026d, blocks: (B:26:0x0083, B:147:0x026c, B:146:0x0269), top: B:160:0x0034 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int createDexMetadata(java.lang.String r25) throws java.io.IOException {
        /*
            Method dump skipped, instructions count: 671
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.dmgen.Dmgen.createDexMetadata(java.lang.String):int");
    }

    private File getDmStoreDirFile() {
        return new File(this.mInjector.getContext().getCacheDir().getAbsolutePath(), DM_FOLDER);
    }

    public int removeDexMetadata(String packageName) {
        if (packageName == null) {
            return -1;
        }
        long identityToken = Binder.clearCallingIdentity();
        try {
            try {
                File dmStoreDir = getDmStoreDirFile();
                File dmFile = new File(dmStoreDir, packageName + DEX_METADATA_FILE_EXTENSION);
                if (dmFile.exists()) {
                    dmFile.delete();
                }
                Binder.restoreCallingIdentity(identityToken);
                return 0;
            } catch (Exception e) {
                VSlog.e("Dmgen", "Can't deleteDexMetadata: " + e);
                Binder.restoreCallingIdentity(identityToken);
                return -1;
            }
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(identityToken);
            throw th;
        }
    }

    public static boolean isSupportedSdkVersion(int sdkVersion) {
        switch (sdkVersion) {
            case 31:
            case 32:
            case 33:
            case 34:
            case 35:
                return true;
            default:
                return false;
        }
    }

    public static class Injector {
        private final Context mContext;
        private final PackageManagerLocal mPackageManagerLocal;

        Injector(Context context) {
            this.mContext = context;
            if (context != null) {
                this.mPackageManagerLocal = (PackageManagerLocal) Objects.requireNonNull((PackageManagerLocal) LocalManagerRegistry.getManager(PackageManagerLocal.class));
            } else {
                this.mPackageManagerLocal = null;
            }
        }

        public Context getContext() {
            return (Context) Objects.requireNonNull(this.mContext);
        }

        public PackageManagerLocal getPackageManagerLocal() {
            return (PackageManagerLocal) Objects.requireNonNull(this.mPackageManagerLocal);
        }
    }
}
