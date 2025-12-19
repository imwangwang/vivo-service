package com.android.server.am.firewall;

import android.app.AppGlobals;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.IPackageManager;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.text.TextUtils;
import com.android.server.pm.permission.VivoPermissionImpl;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class VivoFirewallUtils {
    public static final String EVENT_ID = "A729|10010";
    private static final int FNV_32_INIT = -2128831035;
    private static final int FNV_32_PRIME = 16777619;
    public static final String MODULE_ID = "A729";
    private static final String TAG = "VivoFirewallUtils";
    private static Pattern mUniversalPattern = Pattern.compile(".*android.*cts.*|.*android.*test.*|.*android.*gts.*|android\\..*|com\\.android.*|com.google.*");
    private static final Set<String> mSpecialCtsPkgs = new HashSet();
    private static final Set<String> mUnCtsPkgs = new HashSet();
    public static final HashSet<String> mCtsSha1Signatures = new HashSet<>();

    static {
        mSpecialCtsPkgs.add("android.tests.devicesetup");
        mSpecialCtsPkgs.add("android.voicesettings");
        mSpecialCtsPkgs.add("android.voiceinteraction");
        mSpecialCtsPkgs.add("com.google.android.font.gts.testapp");
        mSpecialCtsPkgs.add("android.appenumeration.filters");
        mSpecialCtsPkgs.add("com.android.bedstead.testapp.AccountManagementApp");
        mSpecialCtsPkgs.add("com.google.android.mobly.snippet.uiautomator");
        mSpecialCtsPkgs.add("com.android.microdroid.vmshare_app");
        mUnCtsPkgs.add("com.google.android.gms");
        mUnCtsPkgs.add("com.android.chrome");
        mUnCtsPkgs.add("com.android.documentsui");
        mCtsSha1Signatures.add("61:ED:37:7E:85:D3:86:A8:DF:EE:6B:86:4B:D8:5B:0B:FA:A5:AF:81:");
        mCtsSha1Signatures.add("38:91:8A:45:3D:07:19:93:54:F8:B1:9A:F0:5E:C6:56:2C:ED:57:88:");
        mCtsSha1Signatures.add("3B:8E:AA:F3:2B:13:A2:5A:01:13:27:3D:D9:B1:7B:D3:29:A7:D1:94:");
        mCtsSha1Signatures.add("60:D8:F9:F4:71:82:0D:2D:58:93:7D:65:9C:0A:17:7F:01:FE:46:14:");
        mCtsSha1Signatures.add("27:19:6E:38:6B:87:5E:76:AD:F7:00:E7:EA:84:E4:C6:EE:E3:3D:FA:");
        mCtsSha1Signatures.add("58:E1:C4:13:3F:74:41:EC:3D:2C:27:02:70:A1:48:02:DA:47:BA:0E:");
        mCtsSha1Signatures.add("D6:A0:60:39:C0:21:31:21:C6:31:BA:E6:19:F6:74:00:5F:29:D6:38:");
        mCtsSha1Signatures.add("DF:E6:EE:1C:7C:C3:9D:70:D1:20:12:90:14:75:C8:7E:8A:46:6D:F9:");
        mCtsSha1Signatures.add("A5:D4:EC:C0:6C:48:9C:AF:49:A6:62:CF:7B:E7:7B:E1:DE:D0:95:70:");
        mCtsSha1Signatures.add("31:73:4F:D3:A6:04:D2:1A:2B:6C:BF:C8:BF:48:C9:FA:18:F2:7F:43:");
        mCtsSha1Signatures.add("94:DC:45:99:5A:48:16:22:E1:B6:A8:D3:1A:7F:AA:16:E1:46:14:CE:");
        mCtsSha1Signatures.add("20:A1:A0:9C:B0:0D:7D:F5:26:7E:C0:65:3C:EF:EE:F5:D3:41:3E:D8:");
        mCtsSha1Signatures.add("8B:DF:54:13:4F:1E:2D:11:E7:C7:93:23:83:69:48:B1:7F:1F:2E:3B:");
        mCtsSha1Signatures.add("6E:A0:51:F2:74:4D:70:93:13:3B:96:72:80:29:5B:A3:90:CD:9F:CE:");
        mCtsSha1Signatures.add("9B:42:4C:2D:27:AD:51:A4:2A:33:7E:0B:B6:99:1C:76:EC:A4:44:61:");
        mCtsSha1Signatures.add("5B:DC:B7:4A:71:46:3A:77:B1:CC:A6:B5:DD:73:73:33:67:EA:F3:F1:");
        mCtsSha1Signatures.add("0A:C5:AB:2D:28:F9:BF:41:F4:89:8C:EF:00:3F:07:15:81:BE:69:C2:");
        mCtsSha1Signatures.add("1F:38:7C:B2:5E:00:69:EF:CA:49:0A:DE:28:C0:60:E0:9D:37:DD:45:");
        mCtsSha1Signatures.add("2D:5F:89:6E:35:90:0D:1C:44:45:2D:99:99:BB:B4:16:46:E2:EA:2C:");
        mCtsSha1Signatures.add("4A:29:6F:25:28:41:C1:26:E8:26:61:22:86:33:93:E1:A1:07:60:0D:");
        mCtsSha1Signatures.add("95:7D:8B:CA:48:A3:E9:A4:56:D3:A1:AE:FE:27:93:74:5A:9A:B9:01:");
        mCtsSha1Signatures.add("29:27:27:21:17:82:74:50:F3:CF:BF:31:5B:AB:3A:E3:FB:3B:57:27:");
        mCtsSha1Signatures.add("28:3D:60:DD:CD:20:C5:6E:A1:71:9C:E9:05:27:F1:23:5A:E8:0E:FA:");
        mCtsSha1Signatures.add("4E:BD:D0:23:80:F1:FA:0B:67:41:49:1F:0A:F3:56:25:DB:A7:6E:9F:");
        mCtsSha1Signatures.add("9C:A9:1F:9E:70:4D:63:0E:F6:7A:23:F5:2B:F1:57:7A:92:B9:CA:5D:");
        mCtsSha1Signatures.add("2D:00:67:38:35:67:81:E7:17:55:B5:E4:91:DD:48:3D:14:9B:D7:B6:");
        mCtsSha1Signatures.add("3E:6B:B9:DA:A2:73:6F:36:CD:60:94:D2:C4:18:41:6F:C2:B6:4A:76:");
        mCtsSha1Signatures.add("9F:2D:1C:60:E7:21:67:76:9D:B2:E5:5E:40:0C:98:13:CB:8B:A9:A6:");
        mCtsSha1Signatures.add("65:5B:B9:B8:69:CF:B6:82:6B:C5:63:95:CB:52:73:FA:F6:1E:40:C8:");
        mCtsSha1Signatures.add("06:97:71:39:21:E8:65:D0:1C:45:C4:A8:8D:45:7A:9D:96:F4:39:27:");
        mCtsSha1Signatures.add("B8:F6:7E:EB:DE:C3:33:A8:91:F8:02:6D:65:02:4F:07:9D:3E:80:BE:");
        mCtsSha1Signatures.add("97:91:4B:EA:8C:1A:04:3D:F1:4F:42:7A:BC:7D:A4:60:29:EC:5F:23:");
        mCtsSha1Signatures.add("67:F7:FE:2F:DD:4C:2A:4D:B6:28:2B:BC:12:EE:A8:52:11:AA:E2:75:");
        mCtsSha1Signatures.add("90:A6:9C:77:08:9B:D9:54:00:EE:75:46:4A:AB:65:95:BA:D0:29:20:");
        mCtsSha1Signatures.add("E0:CC:AA:CA:02:25:C3:B5:AB:E0:75:69:25:45:A4:B0:19:44:60:59:");
        mCtsSha1Signatures.add("F8:C9:3F:F2:0A:3F:89:8F:FB:14:65:53:03:25:8C:32:6E:5F:8A:0C:");
        mCtsSha1Signatures.add("D6:EC:A8:64:A2:EE:D6:6C:58:7C:CB:EB:5D:EC:34:41:28:18:D8:C1:");
        mCtsSha1Signatures.add("9D:2E:4F:C2:67:6E:93:F0:2B:64:ED:9A:19:12:D8:82:5A:E2:E4:BC:");
        mCtsSha1Signatures.add("B7:9D:F4:A8:2E:90:B5:7E:A7:65:25:AB:70:37:AB:23:8A:42:F5:D3:");
        mCtsSha1Signatures.add("CD:19:26:44:B2:2F:90:47:D9:4C:4A:39:B6:88:03:CC:67:DB:6F:50:");
        mCtsSha1Signatures.add("8E:B2:5F:CE:0A:64:12:DE:20:80:1E:AB:B7:7D:1B:74:1C:CD:F3:FB:");
        mCtsSha1Signatures.add("5C:C4:9E:0B:C8:39:27:48:6F:BB:3A:17:ED:37:27:6C:BB:CE:B2:90:");
        mCtsSha1Signatures.add("4B:BE:31:BE:B2:F7:53:CF:E7:1E:C6:BF:11:25:48:68:7B:B6:C3:4E:");
        mCtsSha1Signatures.add("93:B0:FF:22:60:BA:BD:4C:2A:92:C6:8A:AA:00:39:DC:51:4D:8A:33:");
        mCtsSha1Signatures.add("55:28:CA:82:6D:A4:9D:0D:73:29:F8:11:74:81:CC:B2:7B:88:33:AA:");
        mCtsSha1Signatures.add("24:B1:B4:5F:3A:19:91:67:8F:A5:72:71:91:48:2D:89:EA:4A:D9:29:");
        mCtsSha1Signatures.add("95:02:07:43:94:9E:21:FC:99:D6:04:60:C5:9F:47:85:73:A3:1C:8A:");
        mCtsSha1Signatures.add("0A:A0:7C:0F:29:7B:4A:E8:34:DC:85:A1:7E:EA:8C:2C:F9:38:0F:F7:");
        mCtsSha1Signatures.add("8A:40:58:86:69:24:3B:F9:A4:A8:18:6B:06:FD:E0:BA:D5:18:00:4D:");
        mCtsSha1Signatures.add("A7:9B:FE:BD:13:83:BE:D7:42:E7:F3:E9:17:31:14:DD:26:26:77:0D:");
        mCtsSha1Signatures.add("B8:F0:7E:7F:C7:A4:55:1C:4C:7E:7A:AE:E8:88:B1:04:44:D2:86:30:");
        mCtsSha1Signatures.add("ED:A6:41:3C:3E:3A:95:49:21:14:FE:07:CD:95:3A:D8:97:E4:0D:1A:");
        mCtsSha1Signatures.add("FC:91:E0:A4:32:9D:37:84:2F:5E:7B:6E:C8:E1:EC:BC:9F:A8:DF:F5:");
        mCtsSha1Signatures.add("2E:14:D8:10:F4:F0:24:6F:4B:66:12:A0:11:93:3E:0A:31:64:B8:D4:");
        mCtsSha1Signatures.add("C6:AE:38:2F:FB:78:36:E3:4B:4F:49:9D:11:A4:1F:E0:FE:00:3C:B8:");
        mCtsSha1Signatures.add("80:65:8A:D8:A9:87:A7:F5:68:1C:93:6E:9D:8A:E3:7C:5E:6E:B6:AC:");
    }

    private VivoFirewallUtils() {
        throw new AssertionError("No Utils instances!");
    }

    public static String getNonSystemPackageName(int uid) {
        ApplicationInfo apinfo;
        try {
            IPackageManager pm = AppGlobals.getPackageManager();
            String[] packageNames = pm.getPackagesForUid(uid);
            if (packageNames != null && (apinfo = pm.getApplicationInfo(packageNames[0], 0L, 0)) != null && (apinfo.flags & 129) == 0) {
                log("getNonSystemPackageName=" + packageNames[0]);
                return packageNames[0];
            }
            log("getNonSystemPackageName null");
            return null;
        } catch (RemoteException e) {
            log("fail to get package");
            return null;
        }
    }

    public static boolean isCtsSignature(String signature) {
        return mCtsSha1Signatures.contains(signature);
    }

    public static boolean isCtsPackage(Context context, String packageName) throws PackageManager.NameNotFoundException {
        if (mSpecialCtsPkgs.contains(packageName)) {
            return true;
        }
        if (mUniversalPattern.matcher(packageName).matches() && !mUnCtsPkgs.contains(packageName)) {
            String signature = getApkSha1Signature(context, packageName);
            if (TextUtils.isEmpty(signature) || mCtsSha1Signatures.contains(signature)) {
                log("allow cpkg:" + packageName + ", sig:" + signature);
                mSpecialCtsPkgs.add(packageName);
                return true;
            }
            log("cpkg but sig not match, pkg:" + packageName + ", sig:" + signature);
            return false;
        }
        return false;
    }

    public static String getApkSha1Signature(Context context, String pkgName) throws PackageManager.NameNotFoundException {
        StringBuilder hexString = new StringBuilder();
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(pkgName, 64);
            byte[] cert = info.signatures[0].toByteArray();
            byte[] publicKey = MessageDigest.getInstance(VivoPermissionImpl.VivoPermissionImplReceiver.SHA1).digest(cert);
            for (byte b : publicKey) {
                String appendString = Integer.toHexString(b & UnsignedBytes.MAX_VALUE).toUpperCase(Locale.US);
                if (appendString.length() == 1) {
                    hexString.append("0");
                }
                hexString.append(appendString);
                hexString.append(VivoWmsFoldUiUtil.COLON_SEPARATOR);
            }
        } catch (Exception e) {
            log("getApkSignature e is: " + e);
        }
        return hexString.toString();
    }

    public static int hashFNV_1a(String key) {
        int hash = FNV_32_INIT;
        byte[] bytes = key.getBytes();
        for (byte b : bytes) {
            hash = (hash ^ b) * FNV_32_PRIME;
        }
        return Integer.MAX_VALUE & hash;
    }

    public static boolean isHighEndDevice() throws NumberFormatException {
        String productSeries = SystemProperties.get("ro.vivo.product.series", "null");
        if ("X".equals(productSeries) || "NEX".equals(productSeries)) {
            return true;
        }
        String marketName = SystemProperties.get("ro.vivo.market.name", "null");
        if (marketName.contains("iQOO ") && marketName.length() >= 6) {
            String subType = marketName.substring(5, 6);
            int number = -1;
            if (subType != null) {
                try {
                    number = Integer.parseInt(subType);
                } catch (Exception e) {
                }
            }
            return number > 0;
        }
        return false;
    }

    private static void log(String msg) {
        VSlog.d(TAG, msg);
    }
}
