package com.android.server.pm;

import android.content.Context;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.PackageParser;
import android.content.pm.parsing.ApkLite;
import android.content.pm.parsing.ApkLiteParseUtils;
import android.content.pm.parsing.PackageLite;
import android.content.pm.parsing.result.ParseResult;
import android.content.pm.parsing.result.ParseTypeImpl;
import android.os.FtBuild;
import android.os.Handler;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.ArrayMap;
import com.android.internal.util.ArrayUtils;
import com.android.server.pm.VivoPmsReportMgr;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.io.File;
import java.util.List;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoPackageInstallerSessionImpl implements IVivoPackageInstallerSession {
    static final String TAG = "VivoPackageInstallerSessionImpl";
    private Context mContext;
    private Handler mHandler;
    private AbsVivoPerfManager mPerf;
    private PackageInstallerSession mPis;
    private PackageManagerService mPms;
    private VivoPmsCommonUtils mVivoPmsCommonUtils;
    private Boolean LOGD = false;
    private long mVersionCode = -1;
    private String mVersionName = null;
    private boolean mIsPerfLockAcquired = false;
    private final int MAX_INSTALL_DURATION = 20000;
    private final ArrayMap<String, ParseResult<ApkLite>> mPreParsedMap = new ArrayMap<>();
    private final ArrayMap<String, String> mFileMap = new ArrayMap<>();
    private PackageLite mPreParsedPkgLite = null;
    private boolean isPreExtractLibDone = false;
    private boolean mPreParsed = false;

    public VivoPackageInstallerSessionImpl(PackageManagerService pms, PackageInstallerSession pis, Context context, Handler handler) {
        this.mPerf = null;
        if (pms == null) {
            VSlog.i(TAG, "container is " + pms);
        }
        this.mPms = pms;
        this.mPis = pis;
        this.mContext = context;
        this.mHandler = handler;
        if (this.mPerf == null) {
            this.mPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        }
    }

    public void reportInstallFailedException(int returnCode, String msg, String installerPackageName, String packageName, long packageVersion, int installerUid, PackageInstaller.SessionParams params, String versionName) {
        if (FtBuild.getTierLevel() != 0 || returnCode >= 0) {
            return;
        }
        if (returnCode == -115) {
            VSlog.w(TAG, "skip " + returnCode + " install_failed.");
            return;
        }
        try {
            reportInstallFailedExceptionInner(returnCode, msg, installerPackageName, packageName, packageVersion, installerUid, params, versionName);
        } catch (Exception e) {
            VSlog.w(TAG, "reportInstallFailedExp, " + e.toString());
        }
    }

    private void reportInstallFailedExceptionInner(int returnCode, String msg, String installerPackageName, String packageName, long packageVersion, int installerUid, PackageInstaller.SessionParams params, String versionName) throws PackageManager.NameNotFoundException {
        String pNVN;
        String originInstallCallerPkgName = VivoPmsCommonUtils.getOriginalInstallCallerPkgName(this.LOGD.booleanValue(), installerPackageName, installerUid, params.originatingUid, params.installFlags, this.mContext);
        String originInstallCallerPkgLabelName = VivoPmsCommonUtils.getPackageLabelName(this.LOGD.booleanValue(), originInstallCallerPkgName, this.mContext);
        String originInstallVersion = VivoPmsCommonUtils.getPackageVersionName(originInstallCallerPkgName, this.mContext);
        String pN = "unknow";
        if (!TextUtils.isEmpty(packageName)) {
            pN = packageName;
        } else if (!TextUtils.isEmpty(params.appPackageName)) {
            pN = params.appPackageName;
        } else {
            VSlog.w(TAG, "can not get app pkg name.");
        }
        if (packageVersion == -1) {
            pNVN = VivoPmsCommonUtils.getPackageVersionName(pN, this.mContext);
        } else {
            pNVN = "" + packageVersion;
        }
        if ("unknow".equals(pNVN)) {
            pNVN = this.mVersionCode + "";
        }
        int state = VivoPmsCommonUtils.getPackageInstallState(pN, this.mContext);
        if ("unknow".equals(pN) && "unknow".equals(originInstallCallerPkgName) && TextUtils.isEmpty(msg)) {
            VSlog.w(TAG, "unknow who install who, skip this record.");
            return;
        }
        VivoPmsReportMgr.InstallReportInfo rf = new VivoPmsReportMgr.InstallReportInfo(originInstallCallerPkgName, originInstallCallerPkgLabelName, originInstallVersion, pN, pNVN, state, 1, returnCode, msg);
        rf.versionName = versionName != null ? versionName : this.mVersionName;
        VivoPmsReportMgr.getInstance().scheduleReportInstallFailedException(rf);
    }

    public void parserApkNotCheckSignature(File file) {
        PackageParser.ApkLite apkLite = VivoPmsCommonUtils.parserApkNotCheckSignature(file);
        if (apkLite != null) {
            this.mVersionCode = apkLite.versionCode;
            this.mVersionName = apkLite.versionName;
        }
    }

    public void dummy() {
    }

    public void openWriteBoost() {
        if (this.mPerf != null && !this.mIsPerfLockAcquired) {
            this.mPerf.perfHint(4232, (String) null, 20000, -1);
            this.mIsPerfLockAcquired = true;
        }
    }

    public void openWriteBoostRelease() {
        if (this.mIsPerfLockAcquired && this.mPerf != null) {
            this.mPerf.perfLockRelease();
            this.mIsPerfLockAcquired = false;
        }
    }

    public void preParseApks() {
        if (!VivoIoUtils.INSTALL_PREPARSE_SUPPORT) {
            VSlog.d(TAG, "preParse not support.");
        } else if (VivoIoUtils.isDisableInstallPreparse) {
            VSlog.d(TAG, "disable preParse.");
        } else {
            VivoPmsThread.getHandler().post(new Runnable() { // from class: com.android.server.pm.VivoPackageInstallerSessionImpl$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$preParseApks$0();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$preParseApks$0() {
        List<File> apkfiles;
        ApkLite baseApk;
        long start = SystemClock.elapsedRealtime();
        VSlog.d(TAG, "preParse begin");
        try {
        } catch (Exception e) {
            VSlog.e(TAG, "preParse error:" + e.getMessage(), e.fillInStackTrace());
        }
        synchronized (this.mPis.mLock) {
            List<File> apkfiles2 = this.mPis.getAddedApksLocked();
            if (ArrayUtils.isEmpty(apkfiles2)) {
                VSlog.w(TAG, this.mPis.sessionId + " No packages staged");
                return;
            }
            if (!this.mPreParsed) {
                this.mPreParsed = true;
                boolean preParseError = false;
                ArrayMap<String, ApkLite> splitApks = new ArrayMap<>();
                ApkLite baseApk2 = null;
                for (File parseFile : apkfiles2) {
                    if (PackageManagerService.DEBUG_FOR_ALL) {
                        VSlog.d(TAG, "pre parse file:" + parseFile.getAbsolutePath());
                    }
                    ParseTypeImpl input = ParseTypeImpl.forDefaultParsing();
                    ParseResult<ApkLite> result = ApkLiteParseUtils.parseApkLite(input.reset(), parseFile, 32);
                    if (result.isError()) {
                        VSlog.e(TAG, "preParse error:" + result.getErrorCode() + VivoWmsFoldUiUtil.COMMA_SEPARATOR + result.getErrorMessage(), result.getException());
                        preParseError = true;
                        apkfiles = apkfiles2;
                    } else {
                        ApkLite apkLite = (ApkLite) result.getResult();
                        if (apkLite.getSplitName() == null) {
                            baseApk2 = apkLite;
                        } else {
                            splitApks.put(apkLite.getSplitName(), apkLite);
                        }
                        String targetName = ApkLiteParseUtils.splitNameToFileName(apkLite);
                        File targetFile = new File(this.mPis.stageDir, targetName);
                        if (parseFile.equals(targetFile)) {
                            apkfiles = apkfiles2;
                            baseApk = baseApk2;
                        } else {
                            apkfiles = apkfiles2;
                            baseApk = baseApk2;
                            this.mFileMap.put(targetFile.getAbsolutePath(), parseFile.getAbsolutePath());
                            parseFile.renameTo(targetFile);
                        }
                        baseApk2 = baseApk;
                    }
                    this.mPreParsedMap.put(parseFile.getAbsolutePath(), result);
                    apkfiles2 = apkfiles;
                }
                if (!preParseError && this.mPis.params.mode == 1) {
                    long extractLibsStart = SystemClock.elapsedRealtime();
                    ParseTypeImpl input2 = ParseTypeImpl.forDefaultParsing();
                    ParseResult<PackageLite> pkgLiteResult = ApkLiteParseUtils.composePackageLiteFromApks(input2.reset(), this.mPis.stageDir, baseApk2, splitApks, true);
                    if (PackageManagerService.DEBUG_FOR_ALL) {
                        VSlog.d(TAG, "pre PackageLite:" + (SystemClock.elapsedRealtime() - extractLibsStart));
                    }
                    if (!pkgLiteResult.isError()) {
                        long extractLibsStart2 = SystemClock.elapsedRealtime();
                        this.mPreParsedPkgLite = (PackageLite) pkgLiteResult.getResult();
                        try {
                            if (this.mPreParsedPkgLite != null) {
                                VSlog.e(TAG, "preParse lib...");
                                this.mPis.extractNativeLibraries(this.mPreParsedPkgLite);
                                this.isPreExtractLibDone = true;
                            }
                            if (PackageManagerService.DEBUG_FOR_ALL) {
                                VSlog.d(TAG, "pre extractlib:" + (SystemClock.elapsedRealtime() - extractLibsStart2));
                            }
                        } catch (Exception e2) {
                            VSlog.e(TAG, "pre extractlib err:" + e2.getMessage(), e2.fillInStackTrace());
                        }
                    } else {
                        VSlog.e(TAG, "preParse plite error:" + pkgLiteResult.getErrorCode() + VivoWmsFoldUiUtil.COMMA_SEPARATOR + pkgLiteResult.getErrorMessage(), pkgLiteResult.getException());
                    }
                }
                VSlog.d(TAG, "preParse end:" + (SystemClock.elapsedRealtime() - start));
                return;
            }
            VSlog.w(TAG, this.mPis.sessionId + " preparse has been done!");
        }
    }

    public ParseResult<ApkLite> getPreParseResult(File apkFile) {
        synchronized (this.mPis.mLock) {
            this.mPreParsed = true;
            String filePath = apkFile.getAbsolutePath();
            ParseResult<ApkLite> parseResult = this.mPreParsedMap.get(filePath);
            if (PackageManagerService.DEBUG_FOR_ALL) {
                VSlog.d(TAG, "getPreParseResult:" + filePath + ",parseResult:" + parseResult);
            }
            if (parseResult != null) {
                return parseResult;
            }
            if (PackageManagerService.DEBUG_FOR_ALL) {
                VSlog.d(TAG, "getPreParseResult origfile:" + this.mFileMap.get(filePath));
            }
            return this.mPreParsedMap.get(this.mFileMap.get(filePath));
        }
    }

    public PackageLite getPreParsedPkgLite() {
        PackageLite packageLite;
        synchronized (this.mPis.mLock) {
            packageLite = this.mPreParsedPkgLite;
        }
        return packageLite;
    }

    public boolean isPreExtractLibDone() {
        boolean z;
        synchronized (this.mPis.mLock) {
            z = this.isPreExtractLibDone;
        }
        return z;
    }
}
