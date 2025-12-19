package com.android.server.pm;

import android.content.pm.SigningDetails;
import android.content.pm.parsing.result.ParseInput;
import android.content.pm.parsing.result.ParseResult;
import android.content.pm.parsing.result.ParseTypeImpl;
import android.util.FtFeature;
import com.android.internal.pm.parsing.pkg.ParsedPackage;
import com.android.internal.pm.pkg.parsing.ParsingPackageUtils;
import com.android.server.pm.pkg.AndroidPackage;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class VivoIoUtils {
    private static final String TAG = "vIoUtils";
    private static final int WARN_TIME_MS = 50;
    public static final boolean INSTALL_PREPARSE_SUPPORT = FtFeature.isFeatureSupport("vivo.software.installpreparse");
    public static boolean isDisableInstallPreparse = false;

    private VivoIoUtils() {
    }

    public static void closeQuietly(AutoCloseable closeable) throws Exception {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (RuntimeException rethrown) {
                throw rethrown;
            } catch (Exception e) {
            }
        }
    }

    public static ArrayList<String> readFileLineList(String fileName, boolean debug, String debugInfo) throws Exception {
        BufferedReader reader = null;
        ArrayList<String> list = new ArrayList<>();
        File file = new File(fileName);
        if (file.exists() && file.length() != 0) {
            try {
                try {
                    reader = new BufferedReader(new FileReader(file));
                    while (true) {
                        String line = reader.readLine();
                        if (line == null) {
                            break;
                        }
                        if (line.length() > 0) {
                            list.add(line);
                        } else {
                            VSlog.d(TAG, " pkgName length is 0:" + line);
                        }
                    }
                } catch (IOException e) {
                    VSlog.e(TAG, "Failed to read :" + fileName, e);
                }
            } finally {
                closeQuietly(reader);
            }
        } else if (debug) {
            VSlog.w(TAG, fileName + " Not exist!");
        }
        if (debug) {
            Iterator<String> it = list.iterator();
            while (it.hasNext()) {
                String name = it.next();
                VSlog.d(TAG, debugInfo + VivoWmsFoldUiUtil.COLON_SEPARATOR + name);
            }
        }
        return list;
    }

    public static boolean writePackageNameListToFile(String fileName, ArrayList<String> nameList, String changedPkg, boolean append) throws Exception {
        boolean result = false;
        File file = new File(fileName);
        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException e) {
                VSlog.e(TAG, "create new file catche exception. " + e.toString());
            }
        }
        if (PackageManagerService.DEBUG_FOR_FB_APL) {
            VSlog.d(TAG, "write file:" + fileName + ",exists:" + file.exists() + ",changed pkg:" + changedPkg);
            Iterator<String> it = nameList.iterator();
            while (it.hasNext()) {
                String pkgName = it.next();
                VSlog.d(TAG, "writeToFile pkgName:" + pkgName);
            }
        }
        if (file.exists()) {
            BufferedWriter bufferWriter = null;
            try {
                try {
                    bufferWriter = new BufferedWriter(new FileWriter(file, append));
                    if (nameList != null && nameList.size() > 0) {
                        Iterator<String> it2 = nameList.iterator();
                        while (it2.hasNext()) {
                            String packageName = it2.next();
                            bufferWriter.write(packageName);
                            bufferWriter.newLine();
                        }
                    } else {
                        bufferWriter.write("");
                    }
                    bufferWriter.flush();
                    result = true;
                } catch (IOException e2) {
                    VSlog.e(TAG, "write catch exception " + e2.toString());
                }
            } finally {
                closeQuietly(bufferWriter);
            }
        }
        return result;
    }

    public static boolean isSystemSignedLPr(PackageManagerService pms, SigningDetails signingDetails) {
        try {
            AndroidPackage systemPkg = (AndroidPackage) pms.mPackages.get(VivoPermissionUtils.OS_PKG);
            return systemPkg.getSigningDetails().signaturesMatchExactly(signingDetails);
        } catch (Exception e) {
            VSlog.e(TAG, "isSystemSigned e:" + e.getMessage());
            return false;
        }
    }

    public static boolean isSignaturesMatch(String apkPath, SigningDetails signingDetails, ParsingPackageUtils.Callback callback) {
        if (signingDetails == null) {
            return false;
        }
        try {
            ParseInput input = ParseTypeImpl.forDefaultParsing().reset();
            ParseResult<ParsedPackage> result = ParsingPackageUtils.parseDefault(input, new File(apkPath), 0, Collections.emptyList(), true, callback);
            ParsedPackage pkg = (ParsedPackage) result.getResult();
            if (pkg != null && pkg.getSigningDetails() != null) {
                return signingDetails.signaturesMatchExactly(pkg.getSigningDetails());
            }
        } catch (Exception e) {
            VSlog.e(TAG, "isSignaturesMatch error:" + e.getMessage(), e.fillInStackTrace());
        }
        return false;
    }

    static void warnIfTooLong(long duration, String operation) {
        if (duration > 50) {
            VSlog.w(TAG, operation + " took " + duration + " ms.");
        }
    }
}
