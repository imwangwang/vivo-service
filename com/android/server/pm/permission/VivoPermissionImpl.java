package com.android.server.pm.permission;

import android.app.ActivityManager;
import android.app.AppGlobals;
import android.app.AppOpsManager;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.IPackageManager;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManagerInternal;
import android.content.pm.PermissionInfo;
import android.content.pm.Signature;
import android.os.Binder;
import android.os.Environment;
import android.os.FtBuild;
import android.os.Handler;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import android.util.AtomicFile;
import android.util.Xml;
import com.android.internal.pm.parsing.pkg.AndroidPackageLegacyUtils;
import com.android.internal.util.ArrayUtils;
import com.android.internal.util.XmlUtils;
import com.android.server.LocalServices;
import com.android.server.SystemConfig;
import com.android.server.audio.VivoAudioServiceImpl;
import com.android.server.pm.permission.DefaultPermissionGrantPolicy;
import com.android.server.pm.pkg.AndroidPackage;
import com.vivo.common.utils.VLog;
import com.vivo.services.proxcali.GameSdkInfoListener;
import com.vivo.services.proxy.ProxyConfigs;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.qos.scene.list.InputMethodScene;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import libcore.io.IoUtils;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlSerializer;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vgc.AbsVivoVgcManager;
import vivo.util.CloneUserUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoPermissionImpl implements IVivoPermission {
    private static final Set<String> ANDROID_LAUNCHER_PERMISSIONS;
    private static final List<String> BLUETOOTH_PERMISSION;
    public static final int DEFAULT_PACKAGE_INFO_QUERY_FLAGS = 536915968;
    static final String[] FIXED_NOTIFICATION_APPS;
    private static final Set<String> GOOGLE_DIALER_PERMISSIONS;
    private static final Set<String> READ_MEDIA_PERMISSIONS_T;
    private static final String SYSTEM_FIXED_PKG_INFO = "systemFixedPkgInfo.xml";
    static final String TAG = "VivoPermManagerImpl";
    private static final String TAG_PACKAGE = "pkg";
    private static final String TAG_RUNTIME_PERMISSIONS = "runtime-permissions";
    private static final String VGC_CBS_BROADCAST = "vivo.intent.action.CBS_UPDATE_RES";
    private static final Set<String> WHATS_APP;
    private static final StringBuilder mGoogleDialerSig;
    public static ArrayList<String> mNotWhiteListPreGrantPkg;
    public static ArrayList<String> mSpecialDeletedSysPkgs;
    private static ArrayList<String> mSpecialInputMethodPkgs;
    private AppOpsManager mAppOpsManager;
    private final Context mContext;
    private final DefaultPermissionGrantPolicy mDefaultPermissionGrantPolicy;
    private final Handler mHandler;
    private NotificationManager mNotificationManager;
    private AbsVivoVgcManager vivoVgcManager;
    private static final boolean DEBUG_GOOPER = "1".equals(SystemProperties.get("persist.debug.gooper1", "0"));
    private static final boolean DEBUG_GOOPER_LOG = "1".equals(SystemProperties.get("persist.debug.gooper2", "0"));
    private static final List<String> NEARBY_DEVICES_PERMISSIONS = new ArrayList();
    private static final List<String> NEARBY_DEVICES_APP = new ArrayList();
    public ArrayMap<String, String[]> emmPackagePermissionMap = new ArrayMap<>();
    private VivoPermissionImplReceiver mReceiver = null;
    private ArrayMap<String, AndroidPackage> mSignaturePackage = new ArrayMap<>();
    private ArrayMap<String, List<DefaultPermissionGrant>> mGrantPkgs = null;
    private Map<String, Set<String>> systemFixedPkgs = new ArrayMap();
    private ArrayMap<String, List<DefaultPermissionGrant>> mGrantPkgsFromBoot = null;
    private final PackageManagerInternal mPackageManagerInt = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);

    static {
        NEARBY_DEVICES_PERMISSIONS.add("android.permission.BLUETOOTH_ADVERTISE");
        NEARBY_DEVICES_PERMISSIONS.add("android.permission.BLUETOOTH_CONNECT");
        NEARBY_DEVICES_PERMISSIONS.add("android.permission.BLUETOOTH_SCAN");
        NEARBY_DEVICES_APP.add(PivotConstant.PKG_KING_HONOR);
        NEARBY_DEVICES_APP.add(GameSdkInfoListener.GAME_PUBG_PKG);
        NEARBY_DEVICES_APP.add("com.android.bbkmusic");
        BLUETOOTH_PERMISSION = new ArrayList();
        BLUETOOTH_PERMISSION.add("android.permission.NETWORK_FACTORY");
        BLUETOOTH_PERMISSION.add("android.permission.BLUETOOTH_MAP");
        BLUETOOTH_PERMISSION.add("android.permission.BLUETOOTH_STACK");
        BLUETOOTH_PERMISSION.add("android.permission.NET_ADMIN");
        BLUETOOTH_PERMISSION.add("android.permission.LISTEN_ALWAYS_REPORTED_SIGNAL_STRENGTH");
        BLUETOOTH_PERMISSION.add("android.permission.MANAGE_APP_OPS_MODES");
        BLUETOOTH_PERMISSION.add("android.permission.MANAGE_COMPANION_DEVICES");
        BLUETOOTH_PERMISSION.add("android.permission.DEVICE_POWER");
        BLUETOOTH_PERMISSION.add("android.permission.NET_TUNNELING");
        BLUETOOTH_PERMISSION.add("android.permission.INTERACT_ACROSS_USERS_FULL");
        BLUETOOTH_PERMISSION.add("android.permission.QUERY_AUDIO_STATE");
        FIXED_NOTIFICATION_APPS = new String[]{"com.android.dialer", QoSConstants.PKG_CALLER_UI, "com.android.server.telecom", QoSConfigConstants.TAG_PHONE, "com.volte.config", "com.vivo.numbermark", "com.android.stk", "com.android.providers.blockednumber", "com.android.providers.contacts", "com.vivo.motormode", "com.vivo.sos", "com.android.calllogbackup", "com.vivo.heduohao", QoSConstants.PKG_SMART_ANSWER, "com.vivo.third.numbermark", "com.android.wifisettings", ProxyConfigs.CTRL_MODULE_PEM, "com.vivo.abe", "com.android.nfc", VivoAudioServiceImpl.FOS_PKG_NAME, "com.android.bluetoothsettings", QoSConfigConstants.TAG_BLUETOOTH, "com.android.BBKClock", "com.vivo.daemonService", "com.bbk.updater", "com.vivo.share", "com.android.bbklog", "andriod", "com.android.systemui", "com.vivo.voicewakeup", "com.android.bips", "com.android.printspooler"};
        READ_MEDIA_PERMISSIONS_T = new ArraySet();
        WHATS_APP = new ArraySet();
        mGoogleDialerSig = new StringBuilder(2000);
        GOOGLE_DIALER_PERMISSIONS = new ArraySet();
        ANDROID_LAUNCHER_PERMISSIONS = new ArraySet();
        READ_MEDIA_PERMISSIONS_T.add("android.permission.READ_MEDIA_AUDIO");
        READ_MEDIA_PERMISSIONS_T.add("android.permission.READ_MEDIA_VIDEO");
        READ_MEDIA_PERMISSIONS_T.add("android.permission.READ_MEDIA_IMAGES");
        WHATS_APP.add("com.whatsapp.w4b");
        WHATS_APP.add("com.whatsapp");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.ALLOW_ANY_CODEC_FOR_PLAYBACK");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.CAPTURE_AUDIO_OUTPUT");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.CAPTURE_VOICE_COMMUNICATION_OUTPUT");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.CONNECTIVITY_USE_RESTRICTED_NETWORKS");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.CONTROL_INCALL_EXPERIENCE");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.GET_ACCOUNTS_PRIVILEGED");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.INTERACT_ACROSS_USERS");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.MODIFY_AUDIO_ROUTING");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.MODIFY_PHONE_STATE");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.READ_PRIVILEGED_PHONE_STATE");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.STATUS_BAR");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.STOP_APP_SWITCHES");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.WRITE_SECURE_SETTINGS");
        GOOGLE_DIALER_PERMISSIONS.add("com.android.voicemail.permission.READ_VOICEMAIL");
        GOOGLE_DIALER_PERMISSIONS.add("com.android.voicemail.permission.WRITE_VOICEMAIL");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.LOCATION_BYPASS");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.REGISTER_CONNECTION_MANAGER");
        GOOGLE_DIALER_PERMISSIONS.add("android.permission.READ_PRECISE_PHONE_STATE");
        GOOGLE_DIALER_PERMISSIONS.add("com.google.android.dialer.permission.RECEIVE_RING_STATE");
        mGoogleDialerSig.append("308203c7308202afa003020102020900a5eeba3b05faeb92300d06092a864886f70d0101050500307a310b30090603550406");
        mGoogleDialerSig.append("130255533113301106035504080c0a43616c69666f726e69613116301406035504070c0d4d6f756e7461696e205669657731");
        mGoogleDialerSig.append("143012060355040a0c0b476f6f676c6520496e632e3110300e060355040b0c07416e64726f69643116301406035504030c0d");
        mGoogleDialerSig.append("676f6f676c655f6469616c6572301e170d3134303932343033323234355a170d3432303230393033323234355a307a310b30");
        mGoogleDialerSig.append("090603550406130255533113301106035504080c0a43616c69666f726e69613116301406035504070c0d4d6f756e7461696e");
        mGoogleDialerSig.append("205669657731143012060355040a0c0b476f6f676c6520496e632e3110300e060355040b0c07416e64726f69643116301406");
        mGoogleDialerSig.append("035504030c0d676f6f676c655f6469616c657230820122300d06092a864886f70d01010105000382010f003082010a028201");
        mGoogleDialerSig.append("0100be8f551fcba379c0505cddea819049aee021188507e58476c4a2b1de96c18a4b0f69aaf6e1478101a0fd4af20d7c69e6");
        mGoogleDialerSig.append("18f5d8f626a610b1ab90fa42f69b5569a525dcd5bf98c363d82de8fff134bfbfd02c80e56984a88f28ccb3f248e50484386b");
        mGoogleDialerSig.append("54101ab19da3f84b34c3b2505f796015d544a166887236988cf819a807f1d18efa086e7eff8af75462f970128dffc9abb085");
        mGoogleDialerSig.append("ca4aa6a687bc07e2661f9f8a29ac4342e350518d1788895e2a5fbf0e7884f7a9f97515857b03cd70b1e4a3e7e9e6f2a40f03");
        mGoogleDialerSig.append("3f20e18db24beebe1f266f650253ef86665a72b517f79ccaa0db186feb431c1e5347143072657e66d34fecbcf9db7591443f");
        mGoogleDialerSig.append("ca0d76f3199a07770203010001a350304e301d0603551d0e04160414157fbd1599c8c6d9938828fb61176fabb0f681cc301f");
        mGoogleDialerSig.append("0603551d23041830168014157fbd1599c8c6d9938828fb61176fabb0f681cc300c0603551d13040530030101ff300d06092a");
        mGoogleDialerSig.append("864886f70d01010505000382010100a523719642f1d0850581a06b923c68be7bc2261ddf47c27ec5da8b743723cc01a53623");
        mGoogleDialerSig.append("845dfa33cbe22d465c7c237946a9c174da39e295516e9e457da7548ccba654f15e44dfa20c35b9fe8d4d4a879c68e5f221bb");
        mGoogleDialerSig.append("d610db1f9d0414d09f76032966f802917b9050f5bf11add89496f6b5a802db9d34168946f4def652009c7e7d3e33c7b8ae7e");
        mGoogleDialerSig.append("86b6081ab1a6a5bfd02f2351fa05dc047f59ecbeba25fc94a83a8b1f7f32a49e6df2e10a37df143ca035e08060d137fbb590");
        mGoogleDialerSig.append("7c046b39a7cda02d914980be7230543e68e21fe8b8f579397631368b2722451800c9e7aaa870869bdd20d6bca593fcc640f5");
        mGoogleDialerSig.append("7adbd1a110d496ee6c9c7b49f6d135a71a9a671886");
        ANDROID_LAUNCHER_PERMISSIONS.add("android.permission.READ_FRAME_BUFFER");
        ANDROID_LAUNCHER_PERMISSIONS.add("android.permission.ACCESS_SHORTCUTS");
        ANDROID_LAUNCHER_PERMISSIONS.add("android.permission.WAKEUP_SURFACE_FLINGER");
        ANDROID_LAUNCHER_PERMISSIONS.add("android.permission.SET_ORIENTATION");
        ANDROID_LAUNCHER_PERMISSIONS.add("android.permission.SYSTEM_APPLICATION_OVERLAY");
        ANDROID_LAUNCHER_PERMISSIONS.add("android.permission.STATUS_BAR_SERVICE");
        ANDROID_LAUNCHER_PERMISSIONS.add("android.permission.MANAGE_ACCESSIBILITY");
        ANDROID_LAUNCHER_PERMISSIONS.add("android.permission.ROTATE_SURFACE_FLINGER");
        ANDROID_LAUNCHER_PERMISSIONS.add("android.permission.REMOVE_TASKS");
        ANDROID_LAUNCHER_PERMISSIONS.add("android.permission.MANAGE_ACTIVITY_TASKS");
        ANDROID_LAUNCHER_PERMISSIONS.add("android.permission.INTERNAL_SYSTEM_WINDOW");
        ANDROID_LAUNCHER_PERMISSIONS.add("android.permission.MONITOR_INPUT");
        mSpecialDeletedSysPkgs = new ArrayList<>();
        mSpecialDeletedSysPkgs.add(QoSConstants.PKG_VIVO_GAME);
        mNotWhiteListPreGrantPkg = new ArrayList<>();
        mNotWhiteListPreGrantPkg.add("com.chaozh.iReader");
        mNotWhiteListPreGrantPkg.add("com.qualcomm.qti.simcontacts");
        mNotWhiteListPreGrantPkg.add("com.qti.confuridialer");
        mNotWhiteListPreGrantPkg.add("com.qualcomm.qti.callenhancement");
        mNotWhiteListPreGrantPkg.add("com.qualcomm.qti.callfeaturessetting");
        mNotWhiteListPreGrantPkg.add("com.android.vending");
        mNotWhiteListPreGrantPkg.add("com.google.android.marvin.talkback");
        mSpecialInputMethodPkgs = new ArrayList<>();
        mSpecialInputMethodPkgs.add(InputMethodScene.PKG_BAIDU_VIVO);
        mSpecialInputMethodPkgs.add(InputMethodScene.PKG_SOGOU_VIVO);
        mSpecialInputMethodPkgs.add("com.kikaoem.vivo.qisiemoji.inputmethod");
        mSpecialInputMethodPkgs.add("com.google.android.inputmethod.latin");
        mSpecialInputMethodPkgs.add("com.emoji.keyboard.touchpal.vivo");
        mSpecialInputMethodPkgs.add("com.baidu.input_bbk.service");
    }

    public VivoPermissionImpl(Context context, Handler handler) {
        this.mAppOpsManager = null;
        this.mNotificationManager = null;
        this.vivoVgcManager = null;
        this.mContext = context;
        this.mHandler = handler;
        if (VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
            this.vivoVgcManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoVgcManager();
        }
        this.mDefaultPermissionGrantPolicy = new DefaultPermissionGrantPolicy(this.mContext);
        this.mAppOpsManager = (AppOpsManager) this.mContext.getSystemService(AppOpsManager.class);
        this.mNotificationManager = (NotificationManager) this.mContext.getSystemService(NotificationManager.class);
    }

    class VivoPermissionImplReceiver extends BroadcastReceiver {
        public static final String SHA1 = "SHA1";

        public VivoPermissionImplReceiver() {
            IntentFilter filter = new IntentFilter();
            filter.addAction("android.intent.action.USER_STARTED");
            filter.addAction(VivoPermissionImpl.VGC_CBS_BROADCAST);
            filter.addAction("android.intent.action.PACKAGE_ADDED");
            filter.addDataScheme("package");
            filter.addAction("android.intent.action.PACKAGE_REPLACED");
            filter.addDataScheme("package");
            VivoPermissionImpl.this.mContext.registerReceiverAsUser(this, UserHandle.ALL, filter, null, VivoPermissionImpl.this.mHandler);
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String packageName;
            AndroidPackage pkg;
            int uid;
            boolean z;
            String permName;
            final VivoPermissionImplReceiver vivoPermissionImplReceiver = this;
            VSlog.i(VivoPermissionImpl.TAG, "Receive " + intent);
            String action = intent.getAction();
            AppOpsManager appOpsManager = (AppOpsManager) context.getSystemService(AppOpsManager.class);
            PackageManager packageManager = context.getPackageManager();
            if ("android.intent.action.USER_STARTED".equals(action)) {
                final int userId = intent.getIntExtra("android.intent.extra.user_handle", ProcessList.INVALID_ADJ);
                VSlog.d(VivoPermissionImpl.TAG, "receive broadcast action: " + action + ", userId: " + userId);
                VivoPermissionImpl.this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.pm.permission.VivoPermissionImpl$VivoPermissionImplReceiver$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() throws PackageManager.NameNotFoundException, FileNotFoundException {
                        this.f$0.lambda$onReceive$0(userId);
                    }
                }, 100L);
                return;
            }
            if (VivoPermissionImpl.VGC_CBS_BROADCAST.equals(action)) {
                int userId2 = ActivityManager.getCurrentUser();
                VivoPermissionImpl.this.mDefaultPermissionGrantPolicy.grantRuntimePermissionsFromVgc(userId2);
                return;
            }
            boolean z2 = false;
            if ("android.intent.action.PACKAGE_ADDED".equals(action)) {
                String packageName2 = intent.getDataString();
                if (packageName2 == null) {
                    return;
                }
                String packageName3 = packageName2.replace("package:", "");
                ArrayMap<String, Integer> appopsPermissions = SystemConfig.getInstance().getAppOpsPermissions(packageName3);
                if (appopsPermissions != null) {
                    int uid2 = intent.getIntExtra("android.intent.extra.UID", 0);
                    VivoPermissionImpl.this.grantAppOpsModesFromVgc(packageName3, uid2, appopsPermissions);
                }
                int userId3 = UserHandle.getUserId(intent.getIntExtra("android.intent.extra.UID", 0));
                PackageInfo packageInfo = null;
                try {
                    packageInfo = VivoPermissionImpl.this.mContext.getPackageManager().getPackageInfoAsUser(packageName3, 4096, userId3);
                } catch (PackageManager.NameNotFoundException e) {
                    VSlog.e(VivoPermissionImpl.TAG, "PackageNot found");
                }
                if (packageInfo != null && packageName3.contains("writeexternalstorageapp") && packageInfo.applicationInfo.targetSdkVersion < 29) {
                    try {
                        int packageUid = VivoPermissionImpl.this.mPackageManagerInt.getPackageUid(packageName3, 0L, userId3);
                        ((AppOpsManager) VivoPermissionImpl.this.mContext.getSystemService(AppOpsManager.class)).setMode(87, packageUid, packageName3, 0);
                        return;
                    } catch (Exception e2) {
                        e2.printStackTrace();
                        return;
                    }
                }
                return;
            }
            if ("android.intent.action.PACKAGE_REPLACED".equals(action)) {
                int userId4 = ActivityManager.getCurrentUser();
                String packageName4 = intent.getDataString();
                if (packageName4 != null && (pkg = ((PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class)).getPackage((packageName = packageName4.replace("package:", "")))) != null) {
                    Set<String> requestedPermissions = pkg.getRequestedPermissions();
                    requestedPermissions.size();
                    int uid3 = pkg.getUid();
                    for (String permName2 : pkg.getRequestedPermissions()) {
                        int permissionFlag = packageManager.getPermissionFlags(permName2, packageName, UserHandle.getUserHandleForUid(uid3));
                        boolean shouldRevokeWhenRequested = (permissionFlag & 128) == 0 ? true : z2;
                        if (vivoPermissionImplReceiver.isNearbyDevice(permName2, pkg)) {
                            if (shouldRevokeWhenRequested) {
                                permName = permName2;
                                uid = uid3;
                                packageManager.updatePermissionFlags(permName2, packageName, 128, 128, UserHandle.getUserHandleForUid(uid3));
                            } else {
                                permName = permName2;
                                uid = uid3;
                            }
                            if (packageManager.checkPermission(permName, packageName) == 0) {
                                z = false;
                            } else {
                                z = false;
                                appOpsManager.setUidMode(AppOpsManager.permissionToOp(permName), uid, 0);
                                packageManager.grantRuntimePermission(packageName, permName, UserHandle.of(userId4));
                            }
                        } else {
                            uid = uid3;
                            z = z2;
                        }
                        uid3 = uid;
                        z2 = z;
                        vivoPermissionImplReceiver = this;
                    }
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReceive$0(int userId) throws PackageManager.NameNotFoundException, FileNotFoundException {
            VivoPermissionImpl.this.verifySystemFixedPermission(userId);
        }

        public String getSignatureString(Signature sig, String type) throws NoSuchAlgorithmException {
            byte[] hexBytes = sig.toByteArray();
            try {
                MessageDigest digest = MessageDigest.getInstance(type);
                if (digest == null) {
                    return "error!";
                }
                byte[] digestBytes = digest.digest(hexBytes);
                StringBuilder sb = new StringBuilder();
                for (byte digestByte : digestBytes) {
                    sb.append(Integer.toHexString((digestByte & UnsignedBytes.MAX_VALUE) | 256).substring(1, 3));
                }
                String fingerprint = sb.toString();
                return fingerprint;
            } catch (NoSuchAlgorithmException e) {
                e.printStackTrace();
                return "error!";
            }
        }

        private boolean isNearbyDevice(String permission, AndroidPackage pkg) {
            PackageManagerInternal pmInternal = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
            return ArrayUtils.contains(VivoPermissionImpl.NEARBY_DEVICES_PERMISSIONS, permission) && !pmInternal.isTestApp(pkg.getPackageName()) && pkg.getTargetSdkVersion() < 31;
        }
    }

    public void grantTheRestPermissionsToApps(int userId, boolean onlySystem, DefaultPermissionGrantPolicy dpg, DefaultPermissionGrantPolicy.PackageManagerWrapper pm) throws Throwable {
        this.mContext.enforcePermission("android.permission.WRITE_SECURE_SETTINGS", Binder.getCallingPid(), Binder.getCallingUid(), "grantTheRestPermissions failed");
        VSlog.i(TAG, "Granting app permissions for user " + userId);
        long identity = Binder.clearCallingIdentity();
        try {
            List<PackageInfo> packages = this.mContext.getPackageManager().getInstalledPackagesAsUser(DEFAULT_PACKAGE_INFO_QUERY_FLAGS, userId);
            for (PackageInfo pkg : packages) {
                if (pkg != null && !"com.android.vending".equals(pkg.packageName) && !"com.google.android.dialer".equals(pkg.packageName)) {
                    if (doesPackageSupportRuntimePermissions(pkg) && !ArrayUtils.isEmpty(pkg.requestedPermissions) && !isSysComponentOrPersistentPlatformSignedPrivApp(pkg) && (!onlySystem || pkg.applicationInfo.isSystemApp())) {
                        Set<String> permissions = new ArraySet<>();
                        for (String permission : pkg.requestedPermissions) {
                            PermissionInfo permissionInfo = pm.getPermissionInfo(permission);
                            if (permissionInfo != null && ((permission == null || !permission.equals("android.permission.POST_NOTIFICATIONS")) && permissionInfo.isRuntime())) {
                                permissions.add(permission);
                            }
                        }
                        if (!permissions.isEmpty()) {
                            dpg.grantRuntimePermissionsForVivoSystemApp(pm, pkg, permissions, false, userId);
                        }
                    }
                    try {
                        if (DEBUG_GOOPER_LOG) {
                            VLog.i(TAG, "Skip package " + pkg.packageName);
                        }
                    } catch (Throwable th) {
                        th = th;
                        Binder.restoreCallingIdentity(identity);
                        throw th;
                    }
                }
            }
            Binder.restoreCallingIdentity(identity);
        } catch (Throwable th2) {
            th = th2;
        }
    }

    public void putEmmPackagePermissionMap(String packageName, String[] PackagePermissionArray) {
        this.emmPackagePermissionMap.put(packageName, PackagePermissionArray);
    }

    public boolean grantSignaturePermissionForSpecialPackage(boolean allowed, AndroidPackage pkg, String perm) {
        String[] PackagePermissionArray;
        if (!allowed && pkg.isSystem() && "com.vivo.space".equals(pkg.getPackageName())) {
            allowed = true;
        }
        if (!allowed && "android.permission.REQUEST_INSTALL_PACKAGES".equals(perm) && !FtBuild.isOverSeas() && isSpecialPackage(pkg)) {
            allowed = true;
        }
        if (!allowed && "android.permission.MANAGE_ACTIVITY_STACKS".equals(perm) && isBuildInInputMethods(pkg)) {
            allowed = true;
        }
        if (!allowed && pkg.getRequestedPermissions().contains("com.vivo.enterprise.permission.EMM") && (PackagePermissionArray = this.emmPackagePermissionMap.get(pkg.getPackageName())) != null && Arrays.asList(PackagePermissionArray).contains(perm)) {
            allowed = true;
        }
        if (pkg != null && !"com.google.android.dialer".equals(pkg.getPackageName()) && !allowed && "android.permission.CAPTURE_AUDIO_OUTPUT".equals(perm)) {
            if (FtBuild.isOverSeas() || pkg == null) {
                return false;
            }
            if ("com.hpplay.happycast".equals(pkg.getPackageName())) {
                StringBuilder sb = new StringBuilder(1400);
                sb.append("3082027b308201e4a003020102020453247df7300d06092a864886f70d0101050500308181310f300d06035");
                sb.append("504060c06e4b8ade59bbd310f300d06035504080c06e5b9bfe4b89c310f300d06035504070c06e6b7b1e59c");
                sb.append("b3310f300d060355040a0c06e5ae9de5ae8931273025060355040b0c1ee6b7b1e59cb3e4b990e692ade7a79");
                sb.append("1e68a80e69c89e99990e585ace58fb83112301006035504030c09e99988e994a1e58d8e301e170d31343033");
                sb.append("31353136323131315a170d3434303330373136323131315a308181310f300d06035504060c06e4b8ade59bb");
                sb.append("d310f300d06035504080c06e5b9bfe4b89c310f300d06035504070c06e6b7b1e59cb3310f300d060355040a");
                sb.append("0c06e5ae9de5ae8931273025060355040b0c1ee6b7b1e59cb3e4b990e692ade7a791e68a80e69c89e99990e");
                sb.append("585ace58fb83112301006035504030c09e99988e994a1e58d8e30819f300d06092a864886f70d0101010500");
                sb.append("03818d0030818902818100897f7b7f693b583d17f208f6b69a8cd5b7f8eb44e4b8a4fcb1cea671e8d2af0ec");
                sb.append("fd49625f3326aa83f7b46ff27bb0dc46a988e98281c1788ec1356818dd7ac5ee84527d80175c012c42eea4c");
                sb.append("a55a67214ee8e3fe81a21096a04bb45e58e359ab0e9bc31a1bf90d7f3b31a9fee52606349ca4e2d8b6cbe63");
                sb.append("17e8c6e78954089990203010001300d06092a864886f70d0101050500038181007046333c519f87b92f5e4c");
                sb.append("40668e10eb08ef557eef22a366e90892a666462c09932a4e517e2ae09ac275a4318142c3689f68e564b40e6");
                sb.append("01e97cb07e75e3a3ba438f36802298d2b686b9475db4074858be17f4dbaf0d0f70c9098ad51dca99ec3a110");
                sb.append("4317c75a3fcc65a29be79b1d78f2c12d0f0c0dbe874631e95bb6e6575842");
                return TextUtils.equals(pkg.getSigningDetails().getSignatures()[0].toCharsString(), sb.toString());
            }
        }
        if (!allowed && "android.permission.INTERNAL_SYSTEM_WINDOW".equals(perm) && pkg.isSystem() && ("com.vivo.iotserver".equals(pkg.getPackageName()) || "com.android.networkstack".equals(pkg.getPackageName()))) {
            allowed = true;
        }
        if (!allowed && isSpecialPackage(pkg) && (QoSConfigConstants.TAG_BLUETOOTH.equals(pkg.getPackageName()) || "com.newcall".equals(pkg.getPackageName()))) {
            allowed = true;
        }
        if (!allowed && pkg != null && "com.google.android.dialer".equals(pkg.getPackageName()) && GOOGLE_DIALER_PERMISSIONS.contains(perm) && TextUtils.equals(pkg.getSigningDetails().getSignatures()[0].toCharsString(), mGoogleDialerSig.toString())) {
            allowed = true;
        }
        if (!allowed && "com.android.launcher3".equals(pkg.getPackageName()) && ANDROID_LAUNCHER_PERMISSIONS.contains(perm)) {
            return true;
        }
        return allowed;
    }

    public boolean grantPermissionByDefault(AndroidPackage pkg, UidPermissionState origPermissions, UidPermissionState permissionsState, Permission bp, int userId) {
        if (pkg == null || origPermissions == null || permissionsState == null || bp == null || pkg == null || permissionsState == null || bp == null || permissionsState.isPermissionGranted(bp.getName()) || !isNeedGrantPermissionByDefault(pkg) || isFixedOrUserSet(origPermissions.getPermissionFlags(bp.getName()))) {
            return false;
        }
        VSlog.i(TAG, "grant by default: pkg: " + pkg.getPackageName() + ", perm: " + bp.getName() + ", userId: " + userId);
        return permissionsState.grantPermission(bp);
    }

    public boolean isNeedGrantPermissionByDefault(AndroidPackage pkg) {
        if (pkg == null || FtBuild.isOverSeas() || pkg == null || TextUtils.isEmpty(pkg.getPackageName()) || UserHandle.getAppId(pkg.getUid()) >= 10000) {
            return false;
        }
        return true;
    }

    public int updatePermissionFlags(boolean wasGrantedByDefault, boolean isSystemApp, Permission bp, int flags, int userId) {
        if ((isSystemApp || CloneUserUtils.isCloneUserId(userId)) && bp.isHardOrSoftRestricted()) {
            if ((flags & 14336) == 0) {
                flags |= 8192;
            }
            if ((flags & 16384) != 0) {
                flags &= -16385;
            }
        }
        if (wasGrantedByDefault) {
            return flags | 32;
        }
        return flags;
    }

    private boolean isFixedOrUserSet(int flags) {
        return (flags & 23) != 0;
    }

    public int handleUserIdByVivo(int uid, String pkg) {
        return uid;
    }

    public void dummy() {
    }

    private void grantRuntimePermissionsToApp(ArrayMap<String, List<DefaultPermissionGrant>> grantPkgs, int userId, DefaultPermissionGrantPolicy dgp, DefaultPermissionGrantPolicy.PackageManagerWrapper pm) {
        Set<String> permissions;
        Set<String> permissions2;
        int j;
        int size;
        ArrayMap<String, List<DefaultPermissionGrant>> arrayMap = grantPkgs;
        int pkgsCount = grantPkgs.size();
        Set<String> permissions3 = null;
        boolean isFirstBoot = isFirstBoot();
        int i = 0;
        while (i < pkgsCount) {
            String packageName = arrayMap.keyAt(i);
            PackageInfo pkg = getPackageInfo(packageName);
            if (pkg != null && !ArrayUtils.isEmpty(pkg.requestedPermissions) && (isFirstBoot || !mSpecialDeletedSysPkgs.contains(packageName))) {
                List<DefaultPermissionGrant> grantPerms = arrayMap.valueAt(i);
                int size2 = grantPerms.size();
                int j2 = 0;
                while (j2 < size2) {
                    DefaultPermissionGrant permissionGrant = grantPerms.get(j2);
                    PermissionInfo permissionInfo = pm.getPermissionInfo(permissionGrant.perm);
                    if (permissionInfo == null) {
                        j = j2;
                        size = size2;
                    } else {
                        if (permissions3 == null) {
                            permissions = new ArraySet<>();
                        } else {
                            permissions3.clear();
                            permissions = permissions3;
                        }
                        if (!permissionInfo.isRuntime() || !ArrayUtils.contains(pkg.requestedPermissions, permissionGrant.perm)) {
                            permissions2 = permissions;
                            j = j2;
                            size = size2;
                        } else {
                            permissions.add(permissionGrant.perm);
                            permissions2 = permissions;
                            j = j2;
                            size = size2;
                            dgp.grantRuntimePermissionsForVivoSystemApp(pm, pkg, permissions2, permissionGrant.fixed, userId);
                        }
                        permissions3 = permissions2;
                    }
                    j2 = j + 1;
                    size2 = size;
                }
            }
            i++;
            arrayMap = grantPkgs;
        }
        grantNearByPermissionToApp(userId);
        grantBluetoothPermissionTemp(userId);
    }

    private void grantNearByPermissionToApp(int userId) {
        PackageManager pm = this.mContext.getPackageManager();
        for (int i = 0; i < NEARBY_DEVICES_APP.size(); i++) {
            PackageInfo pkg = getPackageInfo(NEARBY_DEVICES_APP.get(i), 256);
            if (pkg != null && pm != null) {
                for (int j = 0; j < NEARBY_DEVICES_PERMISSIONS.size(); j++) {
                    String permName = NEARBY_DEVICES_PERMISSIONS.get(j);
                    if (ArrayUtils.contains(pkg.requestedPermissions, permName) && pkg.applicationInfo.targetSdkVersion < 31) {
                        pm.grantRuntimePermission(pkg.packageName, permName, UserHandle.of(userId));
                    }
                }
            }
        }
    }

    private void grantBluetoothPermissionTemp(int userId) {
        try {
            PackageManager pm = this.mContext.getPackageManager();
            PackageInfo pkg = getPackageInfo(QoSConfigConstants.TAG_BLUETOOTH, 256);
            if (pkg != null && pm != null) {
                for (int i = 0; i < BLUETOOTH_PERMISSION.size(); i++) {
                    String permName = BLUETOOTH_PERMISSION.get(i);
                    if (ArrayUtils.contains(pkg.requestedPermissions, permName)) {
                        pm.grantRuntimePermission(pkg.packageName, permName, UserHandle.of(userId));
                    }
                }
            }
        } catch (Exception e) {
            VSlog.w(TAG, "grantBluetoothPermissionTemp fail " + e);
        }
    }

    private ArrayMap<String, List<DefaultPermissionGrant>> readDefaultPermissionGrantsLocked() throws IOException {
        File dir = new File(Environment.getRootDirectory(), "etc/vivo-default-permissions/");
        File[] files = null;
        if (dir.isDirectory() && dir.canRead()) {
            files = dir.listFiles();
        }
        if (files == null) {
            return new ArrayMap<>(0);
        }
        ArrayMap<String, List<DefaultPermissionGrant>> grantPkgs = new ArrayMap<>();
        for (File file : files) {
            if (!file.getPath().endsWith(".xml")) {
                VSlog.i(TAG, "Non-xml file " + file + " in " + file.getParent() + " directory, ignoring");
            } else if (!file.canRead()) {
                VSlog.w(TAG, "Default permissions file " + file + " cannot be read");
            } else {
                try {
                    InputStream str = new BufferedInputStream(new FileInputStream(file));
                    try {
                        XmlPullParser parser = Xml.newPullParser();
                        parser.setInput(str, null);
                        parse(parser, grantPkgs);
                        str.close();
                    } catch (Throwable th) {
                        try {
                            str.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                        throw th;
                    }
                } catch (IOException | XmlPullParserException e) {
                    VSlog.w(TAG, "Error reading default permissions file " + file, e);
                }
            }
        }
        return grantPkgs;
    }

    private boolean isFirstBoot() {
        IPackageManager pm = AppGlobals.getPackageManager();
        boolean isFirstBoot = false;
        try {
            isFirstBoot = pm.isFirstBoot();
            VSlog.d(TAG, "isFirstBoot == " + isFirstBoot);
            return isFirstBoot;
        } catch (RemoteException e) {
            VSlog.e(TAG, e.getMessage(), e);
            return isFirstBoot;
        }
    }

    private static final class DefaultPermissionGrant {
        final boolean fixed;
        final boolean overrideUserChoice;
        final String perm;

        public DefaultPermissionGrant(String perm, boolean fixed, boolean overrideUserChoice) {
            this.perm = perm;
            this.fixed = fixed;
            this.overrideUserChoice = overrideUserChoice;
        }
    }

    private void parse(XmlPullParser parser, Map<String, List<DefaultPermissionGrant>> outGrantPkgs) throws XmlPullParserException, IOException {
        int outerDepth = parser.getDepth();
        while (true) {
            int type = parser.next();
            if (type != 1) {
                if (type != 3 || parser.getDepth() > outerDepth) {
                    if (type != 3 && type != 4) {
                        if (TextUtils.equals("grants", parser.getName())) {
                            parsegrants(parser, outGrantPkgs);
                        } else {
                            VSlog.e(TAG, "Unknown tag " + parser.getName());
                        }
                    }
                } else {
                    return;
                }
            } else {
                return;
            }
        }
    }

    private void parsegrants(XmlPullParser parser, Map<String, List<DefaultPermissionGrant>> outGrantPkgs) throws XmlPullParserException, IOException {
        int outerDepth = parser.getDepth();
        while (true) {
            int type = parser.next();
            if (type != 1) {
                if (type != 3 || parser.getDepth() > outerDepth) {
                    if (type != 3 && type != 4) {
                        if (TextUtils.equals("grant", parser.getName())) {
                            String packageName = parser.getAttributeValue(null, "package");
                            List<DefaultPermissionGrant> packagePerms = outGrantPkgs.get(packageName);
                            if (packagePerms == null) {
                                PackageInfo packageInfo = getSystemPackageInfo(packageName);
                                if (packageInfo == null) {
                                    VSlog.w(TAG, "No such package:" + packageName);
                                    XmlUtils.skipCurrentTag(parser);
                                } else if (!doesPackageSupportRuntimePermissions(packageInfo)) {
                                    VSlog.w(TAG, "Skipping non supporting runtime permissions package:" + packageName);
                                    XmlUtils.skipCurrentTag(parser);
                                } else {
                                    packagePerms = new ArrayList();
                                    outGrantPkgs.put(packageName, packagePerms);
                                }
                            }
                            parsePermission(parser, packagePerms);
                        } else {
                            VSlog.e(TAG, "Unknown tag " + parser.getName() + "under <grants>");
                        }
                    }
                } else {
                    return;
                }
            } else {
                return;
            }
        }
    }

    private void parsePermission(XmlPullParser parser, List<DefaultPermissionGrant> perms) throws XmlPullParserException, IOException {
        int outerDepth = parser.getDepth();
        while (true) {
            int type = parser.next();
            if (type != 1) {
                if (type != 3 || parser.getDepth() > outerDepth) {
                    if (type != 3 && type != 4) {
                        if (TextUtils.equals("permission", parser.getName())) {
                            String perm = parser.getAttributeValue(null, "name");
                            if (perm == null) {
                                VSlog.w(TAG, "Mandatory name attribute missing for permission tag");
                                XmlUtils.skipCurrentTag(parser);
                            } else {
                                boolean fixed = XmlUtils.readBooleanAttribute(parser, "fixed");
                                boolean overrideUserChoice = XmlUtils.readBooleanAttribute(parser, "overrideUserChoice");
                                DefaultPermissionGrant defaultPermissionGrant = new DefaultPermissionGrant(perm, fixed, overrideUserChoice);
                                perms.add(defaultPermissionGrant);
                            }
                        } else {
                            VSlog.e(TAG, "Unknown tag " + parser.getName() + "under <grant>");
                        }
                    }
                } else {
                    return;
                }
            } else {
                return;
            }
        }
    }

    private PackageInfo getPackageInfo(String pkg) {
        return getPackageInfo(pkg, 0);
    }

    private PackageInfo getPackageInfo(String pkg, int flags) {
        if (pkg == null) {
            return null;
        }
        try {
            return this.mContext.getPackageManager().getPackageInfo(pkg, 536915968 | flags);
        } catch (PackageManager.NameNotFoundException e) {
            VSlog.e(TAG, "PackageNot found: " + pkg);
            return null;
        }
    }

    private static boolean doesPackageSupportRuntimePermissions(PackageInfo pkg) {
        return pkg.applicationInfo != null && pkg.applicationInfo.targetSdkVersion > 22;
    }

    private String getBackgroundPermission(String permission) {
        try {
            return this.mContext.getPackageManager().getPermissionInfo(permission, 0).backgroundPermission;
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    private boolean isPermissionRestricted(String name) {
        try {
            return this.mContext.getPackageManager().getPermissionInfo(name, 0).isRestricted();
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private PackageInfo getSystemPackageInfo(String pkg) {
        return getPackageInfo(pkg, 1048576);
    }

    public List<String> getWhiteListPkg() {
        this.mContext.enforcePermission("android.permission.WRITE_SECURE_SETTINGS", Binder.getCallingPid(), Binder.getCallingUid(), "grantTheRestPermissions failed");
        if (this.mGrantPkgs == null) {
            this.mGrantPkgs = readDefaultPermissionGrantsLocked();
        }
        if (this.mGrantPkgs == null || this.mGrantPkgs.size() == 0) {
            return new ArrayList(0);
        }
        List<String> whiteListPkg = new ArrayList<>();
        whiteListPkg.addAll(this.mGrantPkgs.keySet());
        return whiteListPkg;
    }

    private boolean isBuildInInputMethods(AndroidPackage pkg) {
        if (mSpecialInputMethodPkgs.contains(pkg.getPackageName()) && AndroidPackageLegacyUtils.isPrivileged(pkg)) {
            return true;
        }
        return false;
    }

    private boolean isSpecialPackage(AndroidPackage pkg) {
        return pkg.isSystem() || AndroidPackageLegacyUtils.isPrivileged(pkg) || compareSignatures(VivoPermissionUtils.OS_PKG, pkg) || compareSignatures("com.android.providers.contacts", pkg) || compareSignatures("com.android.providers.media", pkg);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:17:0x003b  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean compareSignatures(java.lang.String r6, com.android.server.pm.pkg.AndroidPackage r7) {
        /*
            r5 = this;
            r0 = 0
            android.util.ArrayMap<java.lang.String, com.android.server.pm.pkg.AndroidPackage> r1 = r5.mSignaturePackage
            boolean r1 = r1.containsKey(r6)
            r2 = 1
            r3 = 0
            if (r1 == 0) goto L15
            android.util.ArrayMap<java.lang.String, com.android.server.pm.pkg.AndroidPackage> r1 = r5.mSignaturePackage
            java.lang.Object r1 = r1.get(r6)
            r0 = r1
            com.android.server.pm.pkg.AndroidPackage r0 = (com.android.server.pm.pkg.AndroidPackage) r0
            goto L4c
        L15:
            int r1 = r6.hashCode()
            switch(r1) {
                case -1894194004: goto L31;
                case -861391249: goto L27;
                case 1975146123: goto L1d;
                default: goto L1c;
            }
        L1c:
            goto L3b
        L1d:
            java.lang.String r1 = "com.android.providers.contacts"
            boolean r1 = r6.equals(r1)
            if (r1 == 0) goto L1c
            r1 = r2
            goto L3c
        L27:
            java.lang.String r1 = "android"
            boolean r1 = r6.equals(r1)
            if (r1 == 0) goto L1c
            r1 = r3
            goto L3c
        L31:
            java.lang.String r1 = "com.android.providers.media"
            boolean r1 = r6.equals(r1)
            if (r1 == 0) goto L1c
            r1 = 2
            goto L3c
        L3b:
            r1 = -1
        L3c:
            switch(r1) {
                case 0: goto L40;
                case 1: goto L40;
                case 2: goto L40;
                default: goto L3f;
            }
        L3f:
            goto L4c
        L40:
            android.content.pm.PackageManagerInternal r1 = r5.mPackageManagerInt
            com.android.server.pm.pkg.AndroidPackage r0 = r1.getPackage(r6)
            android.util.ArrayMap<java.lang.String, com.android.server.pm.pkg.AndroidPackage> r1 = r5.mSignaturePackage
            r1.put(r6, r0)
        L4c:
            if (r0 == 0) goto L62
            if (r7 == 0) goto L62
        L51:
            android.content.pm.SigningDetails r1 = r0.getSigningDetails()
            android.content.pm.SigningDetails r4 = r7.getSigningDetails()
            int r1 = com.android.server.pm.PackageManagerServiceUtils.compareSignatures(r1, r4)
            if (r1 != 0) goto L60
            goto L61
        L60:
            r2 = r3
        L61:
            return r2
        L62:
            return r3
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.pm.permission.VivoPermissionImpl.compareSignatures(java.lang.String, com.android.server.pm.pkg.AndroidPackage):boolean");
    }

    public Map<String, Set<String>> getSystemFixedPkgs() {
        Map<String, Set<String>> systemFixedPkgsClone = new ArrayMap<>(this.systemFixedPkgs.size());
        synchronized (this.systemFixedPkgs) {
            systemFixedPkgsClone.putAll(this.systemFixedPkgs);
        }
        return systemFixedPkgsClone;
    }

    public void addSystemFixedPermToPkg(String pkg, String systemFixedPerm) {
        VSlog.d(TAG, "add systemfixed perm: " + systemFixedPerm + " to pkg: " + pkg);
        if (pkg == null || systemFixedPerm == null) {
            return;
        }
        synchronized (this.systemFixedPkgs) {
            Set<String> systemFixedPerms = this.systemFixedPkgs.get(pkg);
            if (systemFixedPerms == null) {
                systemFixedPerms = new ArraySet();
                this.systemFixedPkgs.put(pkg, systemFixedPerms);
            }
            systemFixedPerms.add(systemFixedPerm);
        }
    }

    public void removeSystemFixedPermtoPkg(String pkg, String perm) {
        VSlog.d(TAG, "remove systemfixed perm: " + perm + " to pkg: " + pkg);
        if (pkg == null || perm == null) {
            return;
        }
        synchronized (this.systemFixedPkgs) {
            Set<String> systemFixedPerms = this.systemFixedPkgs.get(pkg);
            if (systemFixedPerms == null) {
                return;
            }
            if (systemFixedPerms.contains(perm)) {
                systemFixedPerms.remove(perm);
            }
        }
    }

    public void writeSystemFixedPermissionSync(final int userId) {
        this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.pm.permission.VivoPermissionImpl$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$writeSystemFixedPermissionSync$0(userId);
            }
        }, 100L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: writeSystemFixedPermission, reason: merged with bridge method [inline-methods] */
    public void lambda$writeSystemFixedPermissionSync$0(int userId) {
        VSlog.d(TAG, "begin to writeSystemFixedPermission, userId: " + userId);
        AtomicFile destination = new AtomicFile(getSystemFixedRuntimePermissionsFile(userId), "package-perms-" + userId);
        FileOutputStream out = null;
        Map<String, Set<String>> pkgsPerm = getSystemFixedPkgs();
        if (pkgsPerm == null) {
            return;
        }
        try {
            out = destination.startWrite();
            XmlSerializer serializer = Xml.newSerializer();
            serializer.setOutput(out, StandardCharsets.UTF_8.name());
            serializer.setFeature("http://xmlpull.org/v1/doc/features.html#indent-output", true);
            serializer.startDocument(null, true);
            serializer.startTag(null, TAG_RUNTIME_PERMISSIONS);
            for (String packageName : pkgsPerm.keySet()) {
                Set<String> systemFixedPerms = pkgsPerm.get(packageName);
                if (systemFixedPerms != null && systemFixedPerms.size() > 0) {
                    serializer.startTag(null, "pkg");
                    serializer.attribute(null, "name", packageName);
                    for (String systemFixedPerm : systemFixedPerms) {
                        serializer.startTag(null, "item");
                        serializer.attribute(null, "name", systemFixedPerm);
                        serializer.endTag(null, "item");
                    }
                    serializer.endTag(null, "pkg");
                }
            }
            serializer.endTag(null, TAG_RUNTIME_PERMISSIONS);
            serializer.endDocument();
            destination.finishWrite(out);
        } finally {
            try {
            } finally {
            }
        }
    }

    private File getSystemFixedRuntimePermissionsFile(int userId) {
        File systemDir = new File(Environment.getDataDirectory(), "system");
        File userDir = new File(new File(systemDir, "users"), Integer.toString(userId));
        return new File(userDir, SYSTEM_FIXED_PKG_INFO);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void verifySystemFixedPermission(int userId) throws PackageManager.NameNotFoundException, FileNotFoundException {
        PackageInfo pkgInfo;
        XmlPullParser parser;
        String pkg;
        XmlPullParser parser2;
        PackageInfo pkgInfo2;
        XmlPullParser parser3;
        String pkg2;
        VSlog.d(TAG, "begin verifySystemFixedPermission, userId = " + userId);
        File systemFixedPermissionsFile = getSystemFixedRuntimePermissionsFile(userId);
        UserHandle user = new UserHandle(userId);
        if (!systemFixedPermissionsFile.exists()) {
            VSlog.w(TAG, "systemFixedPermissionsFile: " + systemFixedPermissionsFile + " is not exist, then return");
            return;
        }
        try {
            FileInputStream in = new AtomicFile(systemFixedPermissionsFile).openRead();
            try {
                try {
                    XmlPullParser parser4 = Xml.newPullParser();
                    parser4.setInput(in, null);
                    Map<String, Set<String>> map = parseRuntimePermissionsLPr(parser4);
                    Context uc = this.mContext.createContextAsUser(user, 0);
                    for (Map.Entry<String, Set<String>> entry : map.entrySet()) {
                        String pkg3 = entry.getKey();
                        Set<String> perms = entry.getValue();
                        try {
                            PackageManager pm = uc.getPackageManager();
                            pkgInfo = pm.getPackageInfo(pkg3, 4096);
                        } catch (PackageManager.NameNotFoundException e) {
                            parser4 = parser4;
                        }
                        if (pkgInfo == null) {
                            parser = parser4;
                            pkg = pkg3;
                        } else if (pkgInfo.requestedPermissions == null) {
                            parser = parser4;
                            pkg = pkg3;
                        } else {
                            if (pkg3 == null || perms == null) {
                                parser2 = parser4;
                            } else {
                                for (String perm : perms) {
                                    if (!ArrayUtils.contains(pkgInfo.requestedPermissions, perm)) {
                                        VSlog.d(TAG, "pkg: " + pkg3 + " do not request the perm: " + perm);
                                    } else if (perm == null || uc.getPackageManager().checkPermission(perm, pkg3) == 0) {
                                        pkgInfo2 = pkgInfo;
                                        parser3 = parser4;
                                        pkg2 = pkg3;
                                        pkg3 = pkg2;
                                        parser4 = parser3;
                                        pkgInfo = pkgInfo2;
                                    } else {
                                        int flags = this.mContext.getPackageManager().getPermissionFlags(perm, pkg3, user);
                                        if ((flags & 4) == 0) {
                                            VSlog.d(TAG, "verifySystemFixedPermissionPwl, grant system fixed runtime permission: " + perm + " to pkg: " + pkg3);
                                            pkgInfo2 = pkgInfo;
                                            parser3 = parser4;
                                            pkg2 = pkg3;
                                            this.mContext.getPackageManager().updatePermissionFlags(perm, pkg3, flags, flags & (-17), user);
                                            this.mContext.getPackageManager().grantRuntimePermission(pkg2, perm, user);
                                            this.mContext.getPackageManager().updatePermissionFlags(perm, pkg2, flags | 16 | 32, flags | 16 | 32, user);
                                            pkg3 = pkg2;
                                            parser4 = parser3;
                                            pkgInfo = pkgInfo2;
                                        }
                                    }
                                }
                                parser2 = parser4;
                            }
                            parser4 = parser2;
                        }
                        VSlog.d(TAG, "pkg: " + pkg + " is null, then continue");
                        parser4 = parser;
                    }
                } catch (Exception e2) {
                    VSlog.e(TAG, "Failed parsing permissions file:" + systemFixedPermissionsFile, e2);
                }
            } finally {
                IoUtils.closeQuietly(in);
            }
        } catch (FileNotFoundException e3) {
            VSlog.i(TAG, "No  System fixed permissions state");
        }
    }

    private Map<String, Set<String>> parseRuntimePermissionsLPr(XmlPullParser parser) throws XmlPullParserException, IOException {
        char c;
        HashMap<String, Set<String>> pkgPermMap = new HashMap<>();
        int outerDepth = parser.getDepth();
        while (true) {
            int type = parser.next();
            if (type != 1 && (type != 3 || parser.getDepth() > outerDepth)) {
                if (type != 3 && type != 4) {
                    String name = parser.getName();
                    switch (name.hashCode()) {
                        case 111052:
                            if (name.equals("pkg")) {
                                c = 0;
                                break;
                            }
                        default:
                            c = 65535;
                            break;
                    }
                    switch (c) {
                        case 0:
                            String packageName = parser.getAttributeValue(null, "name");
                            AndroidPackage pkg = this.mPackageManagerInt.getPackage(packageName);
                            if (pkg == null) {
                                VSlog.w(TAG, "Unknown package:" + packageName);
                                XmlUtils.skipCurrentTag(parser);
                                break;
                            } else {
                                Set<String> perms = parsePermissionsLPr(parser);
                                if (perms.size() <= 0) {
                                    break;
                                } else {
                                    pkgPermMap.put(packageName, perms);
                                    break;
                                }
                            }
                    }
                }
            }
        }
        return pkgPermMap;
    }

    private Set<String> parsePermissionsLPr(XmlPullParser parser) throws XmlPullParserException, IOException {
        char c;
        ArraySet<String> arraySet = new ArraySet<>();
        int outerDepth = parser.getDepth();
        while (true) {
            int type = parser.next();
            if (type != 1 && (type != 3 || parser.getDepth() > outerDepth)) {
                if (type != 3 && type != 4) {
                    String name = parser.getName();
                    switch (name.hashCode()) {
                        case 3242771:
                            if (name.equals("item")) {
                                c = 0;
                                break;
                            }
                        default:
                            c = 65535;
                            break;
                    }
                    switch (c) {
                        case 0:
                            String perm = parser.getAttributeValue(null, "name");
                            arraySet.add(perm);
                            break;
                    }
                }
            }
        }
        return arraySet;
    }

    public void grantThePermissionsToAppFromXml(int userId, DefaultPermissionGrantPolicy dpg, DefaultPermissionGrantPolicy.PackageManagerWrapper pm) {
        VSlog.i(TAG, "Granting app permissions for user " + userId + " from xml");
        if (FtBuild.isOverSeas()) {
            return;
        }
        if (dpg == null || pm == null) {
            VSlog.i(TAG, "grantThePermissionsToAppFromXml for " + userId + ", but dpg is null and pm is null, then return");
        }
        if (this.mGrantPkgs == null) {
            this.mGrantPkgs = readDefaultPermissionGrantsLocked();
        }
        grantRuntimePermissionsToApp(this.mGrantPkgs, userId, dpg, pm);
    }

    public void grantRuntimePermissionsFromVgc(int userId, DefaultPermissionGrantPolicy dpg, DefaultPermissionGrantPolicy.PackageManagerWrapper pm) throws PackageManager.NameNotFoundException, IOException {
        if (dpg == null || pm == null) {
            VSlog.i(TAG, "grantRuntimePermissionsFromVgc for " + userId + ", but dpg is null and pm is null, then return");
        }
        VSlog.i(TAG, "Granting app permissions for user " + userId + " from vgc");
        if (this.vivoVgcManager == null || !this.vivoVgcManager.isVgcActivated()) {
            return;
        }
        ArrayMap<String, List<DefaultPermissionGrant>> grantPkgs = readDefaultPermissionGrantsLockedFromVGC();
        grantRuntimePermissionsToApp(grantPkgs, userId, dpg, pm);
        ArrayMap<String, ArrayMap<String, Integer>> grantAppOps = SystemConfig.getInstance().getAppOpsPermissionsMap();
        grantAppOpsPermissionToApp(grantAppOps);
    }

    private ArrayMap<String, List<DefaultPermissionGrant>> readDefaultPermissionGrantsLockedFromVGC() throws IOException {
        if (this.vivoVgcManager == null || !this.vivoVgcManager.isVgcActivated()) {
            return null;
        }
        List<String> vgcRuntimePermConfigsPath = this.vivoVgcManager.getFileList("runtime_perm_path", (List) null);
        if (vgcRuntimePermConfigsPath == null || vgcRuntimePermConfigsPath.isEmpty()) {
            return new ArrayMap<>(0);
        }
        ArrayMap<String, List<DefaultPermissionGrant>> grantPkgs = new ArrayMap<>();
        for (String path : vgcRuntimePermConfigsPath) {
            if (path != null && path.endsWith(".xml")) {
                File file = new File(path);
                if (!file.canRead()) {
                    VSlog.w(TAG, "Default permissions file " + file + " cannot be read");
                } else {
                    try {
                        InputStream str = new BufferedInputStream(new FileInputStream(file));
                        try {
                            XmlPullParser parser = Xml.newPullParser();
                            parser.setInput(str, null);
                            parse(parser, grantPkgs);
                            str.close();
                        } catch (Throwable th) {
                            try {
                                str.close();
                            } catch (Throwable th2) {
                                th.addSuppressed(th2);
                            }
                            throw th;
                        }
                    } catch (IOException | XmlPullParserException e) {
                        VSlog.w(TAG, "Error reading default permissions file " + file);
                    }
                }
            }
        }
        return grantPkgs;
    }

    public boolean isPermissionsReviewRequired(String pkgName, int userId) {
        return FtBuild.isOverSeas() || this.mPackageManagerInt.isTestApp(pkgName);
    }

    public void systemReady() {
        VSlog.d(TAG, "VivoPermissionImpl systemReady");
        this.mReceiver = new VivoPermissionImplReceiver();
        grantWhatsAppStoragePermission();
    }

    private boolean isSysComponentOrPersistentPlatformSignedPrivApp(PackageInfo pkg) {
        if (pkg.applicationInfo == null) {
            return false;
        }
        if (UserHandle.getAppId(pkg.applicationInfo.uid) < 10000) {
            return true;
        }
        if (!pkg.applicationInfo.isPrivilegedApp()) {
            return false;
        }
        PackageInfo disabledPkg = getSystemPackageInfo(this.mPackageManagerInt.getDisabledSystemPackageName(pkg.applicationInfo.packageName));
        if (disabledPkg != null) {
            ApplicationInfo disabledPackageAppInfo = disabledPkg.applicationInfo;
            if (disabledPackageAppInfo != null && (disabledPackageAppInfo.flags & 8) == 0) {
                return false;
            }
        } else if ((pkg.applicationInfo.flags & 8) == 0) {
            return false;
        }
        return this.mPackageManagerInt.isPlatformSigned(pkg.packageName);
    }

    public void grantAppOpsModesFromVgc(String packageName, int uid, ArrayMap<String, Integer> appOpsPermissions) {
        if (packageName == null || appOpsPermissions == null || !this.mPackageManagerInt.getPackage(packageName).isSystem()) {
            return;
        }
        for (String appop : appOpsPermissions.keySet()) {
            if ("android:access_notifications".equals(appop) && appOpsPermissions.get(appop).intValue() == 0) {
                ComponentName notificationService = new ComponentName(packageName, SystemConfig.getInstance().getAppOpsClassName(appop));
                this.mNotificationManager.setNotificationListenerAccessGranted(notificationService, true);
            }
            ((AppOpsManager) this.mContext.getSystemService(AppOpsManager.class)).setMode(appop, uid, packageName, appOpsPermissions.get(appop).intValue());
        }
    }

    private void grantAppOpsPermissionToApp(ArrayMap<String, ArrayMap<String, Integer>> grantAppOps) throws PackageManager.NameNotFoundException {
        if (grantAppOps == null || grantAppOps.isEmpty()) {
            return;
        }
        for (String packageName : grantAppOps.keySet()) {
            ArrayMap<String, Integer> appopsPermissions = grantAppOps.get(packageName);
            if (appopsPermissions != null) {
                ApplicationInfo applicationInfo = null;
                try {
                    applicationInfo = this.mContext.getPackageManager().getApplicationInfo(packageName, 1);
                } catch (PackageManager.NameNotFoundException e) {
                    VSlog.e(TAG, "PackageNot found");
                }
                if (applicationInfo != null) {
                    grantAppOpsModesFromVgc(packageName, applicationInfo.uid, appopsPermissions);
                }
            }
        }
    }

    public boolean shouldGrantFixedNotificationsPermission(PackageInfo pkg) {
        if (UserHandle.getAppId(pkg.applicationInfo.uid) < 10000) {
            return true;
        }
        if (pkg.applicationInfo.packageName != null && Arrays.asList(FIXED_NOTIFICATION_APPS).contains(pkg.applicationInfo.packageName)) {
            return true;
        }
        VSlog.e(TAG, "should not grante fixed notification pkg = " + pkg.applicationInfo.packageName);
        return false;
    }

    private ArrayMap<String, List<DefaultPermissionGrant>> readDefaultPermissionGrantsLockedFromPackage() throws IOException {
        File dir = new File(Environment.getRootDirectory(), "etc/vivo-boot-package-permissions/");
        File[] files = null;
        if (dir.isDirectory() && dir.canRead()) {
            files = dir.listFiles();
        }
        if (files == null) {
            return new ArrayMap<>(0);
        }
        ArrayMap<String, List<DefaultPermissionGrant>> grantPkgs = new ArrayMap<>();
        for (File file : files) {
            if (!file.getPath().endsWith(".xml")) {
                VSlog.i(TAG, "Non-xml file " + file + " in " + file.getParent() + " directory, ignoring");
            } else if (!file.canRead()) {
                VSlog.w(TAG, "Default permissions file " + file + " cannot be read");
            } else {
                try {
                    InputStream str = new BufferedInputStream(new FileInputStream(file));
                    try {
                        XmlPullParser parser = Xml.newPullParser();
                        parser.setInput(str, null);
                        parse(parser, grantPkgs);
                        str.close();
                    } catch (Throwable th) {
                        try {
                            str.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                        throw th;
                    }
                } catch (IOException | XmlPullParserException e) {
                    VSlog.w(TAG, "Error reading default permissions file " + file, e);
                }
            }
        }
        return grantPkgs;
    }

    public void grantRuntimePermissionsFromPackage(List<String> packageNameList, DefaultPermissionGrantPolicy dpg, DefaultPermissionGrantPolicy.PackageManagerWrapper pm) {
        int j;
        int size;
        this.mContext.enforcePermission("android.permission.WRITE_SECURE_SETTINGS", Binder.getCallingPid(), Binder.getCallingUid(), "grantRuntimePermissionsFromPackage failed");
        VSlog.i(TAG, "Granting app permissions from package");
        long identity = Binder.clearCallingIdentity();
        try {
            if (this.mGrantPkgsFromBoot == null) {
                this.mGrantPkgsFromBoot = readDefaultPermissionGrantsLockedFromPackage();
            }
            Set<String> permissions = null;
            int userId = ActivityManager.getCurrentUser();
            new UserHandle(userId);
            for (String packageName : packageNameList) {
                if (this.mGrantPkgsFromBoot.containsKey(packageName)) {
                    List<DefaultPermissionGrant> grantPerms = this.mGrantPkgsFromBoot.get(packageName);
                    PackageInfo pkg = getPackageInfo(packageName);
                    int size2 = grantPerms.size();
                    int j2 = 0;
                    while (j2 < size2) {
                        DefaultPermissionGrant permissionGrant = grantPerms.get(j2);
                        this.mContext.getPackageManager();
                        PermissionInfo permissionInfo = pm.getPermissionInfo(permissionGrant.perm);
                        if (permissionInfo == null) {
                            j = j2;
                            size = size2;
                        } else {
                            if (permissions == null) {
                                permissions = new ArraySet<>();
                            } else {
                                permissions.clear();
                            }
                            if (permissionInfo.isRuntime() && ArrayUtils.contains(pkg.requestedPermissions, permissionGrant.perm)) {
                                permissions.add(permissionGrant.perm);
                                j = j2;
                                size = size2;
                                dpg.grantRuntimePermissionsForVivoSystemApp(pm, pkg, permissions, permissionGrant.fixed, userId);
                            } else {
                                j = j2;
                                size = size2;
                            }
                        }
                        j2 = j + 1;
                        size2 = size;
                    }
                }
            }
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    private void grantWhatsAppStoragePermission() {
        PackageManager packageManager = this.mContext.getPackageManager();
        int userId = ActivityManager.getCurrentUser();
        for (String packageName : WHATS_APP) {
            PackageInfo packageInfo = getPackageInfo(packageName, 4096);
            if (packageInfo != null && packageInfo.applicationInfo.targetSdkVersion < 33 && packageManager.checkPermission("android.permission.READ_EXTERNAL_STORAGE", packageName) == 0) {
                for (String permission : READ_MEDIA_PERMISSIONS_T) {
                    if (packageManager.checkPermission(permission, packageName) != 0) {
                        VSlog.i(TAG, "userId: " + userId + ", whatsApp packageName: " + packageName + ", permission: " + permission + " recover storage permission.");
                        packageManager.grantRuntimePermission(packageName, permission, UserHandle.of(userId));
                    }
                }
            }
        }
    }
}
