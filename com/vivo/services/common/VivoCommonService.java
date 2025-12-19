package com.vivo.services.common;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.PackageManagerInternal;
import android.graphics.Point;
import android.os.Binder;
import android.os.FileObserver;
import android.os.FileUtils;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.ServiceManager;
import android.text.TextUtils;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.util.Log;
import com.android.internal.util.DumpUtils;
import com.android.server.LocalServices;
import com.android.server.display.common.config.LcmContext;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;
import vendor.vivo.hardware.omnipotentservice.IOmnipotentService;
import vivo.app.common.IVivoCommon;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoCommonService extends IVivoCommon.Stub {
    private static final String COMMAND_ARGS_DEMILITER = "####";
    private static final String COMMAND_GET_EMMC_ID = "get_emmc_id";
    private static final String COMMAND_GET_EMMC_NAME = "get_emmc_name";
    private static final String COMMAND_GET_FEATURE_ATTRIBUTE = "getFeatureAttribute";
    private static final String COMMAND_GET_FEATURE_Content = "getFeatureContent";
    private static final String COMMAND_GET_ST_LIFE_A = "get_st_life_a";
    private static final String COMMAND_GET_ST_LIFE_B = "get_st_life_b";
    private static final String COMMAND_GET_UFS_ID = "get_ufs_id";
    private static final String COMMAND_GET_UFS_MODEL = "get_ufs_model";
    private static final String COMMAND_GET_WECHAT_COMPAT_DISABLED = "COMMAND_GET_WECHAT_COMPAT_DISABLED";
    private static final String COMMAND_IS_FEATURE_SUPPORT = "isFeatureSupport";
    private static final boolean DBG = false;
    private static final String TAG = "VivoCommonService";
    private static final String WECHAT_COMPAT_DISABLE_CONFIG_FILE_PATH = "/data/bbkcore/CompatDisable.xml";
    private static IOmnipotentService aidlService = null;
    private static vendor.vivo.hardware.omnipotentservice.V1_0.IOmnipotentService hidlService = null;
    private static VivoCommonService sInstance;
    private String emmcId;
    private String emmcName;
    private Context mContext;
    private FileObserver mFileObserver;
    private Handler mHandler;
    private String mStLifeA;
    private String mStLifeB;
    private String ufsId;
    private String ufsModel;
    private Object mWeChatCompatLock = new Object();
    private boolean isWeChatCompatDisabled = true;
    private Runnable wechatConfigFileObserverRunnable = new Runnable() { // from class: com.vivo.services.common.VivoCommonService.1
        @Override // java.lang.Runnable
        public void run() throws IOException {
            VivoCommonService.this.parseWeChatCompatConfig(VivoCommonService.WECHAT_COMPAT_DISABLE_CONFIG_FILE_PATH);
            VivoCommonService.this.observeWeChatCompatDisableConfigFile();
        }
    };
    private boolean mHasRTBlur = false;
    private boolean mRTBlurChecked = false;

    private static native String doCommonJobByNative(String str);

    public static void getservice() {
        if (aidlService == null) {
            try {
                aidlService = IOmnipotentService.Stub.asInterface(ServiceManager.getService("vendor.vivo.hardware.omnipotentservice.IOmnipotentService/default"));
            } catch (Exception e) {
                Log.e(TAG, "omnipotentservice aidl get exception");
                e.printStackTrace();
            }
            if (aidlService == null && hidlService == null) {
                try {
                    hidlService = vendor.vivo.hardware.omnipotentservice.V1_0.IOmnipotentService.getService();
                } catch (Exception e2) {
                    Log.e(TAG, "omnipotentservice hidl get exception");
                    e2.printStackTrace();
                }
            }
        }
    }

    private VivoCommonService(Context context) throws IOException {
        VSlog.i(TAG, "Vivo Common Service");
        this.mContext = context;
        HandlerThread thread = new HandlerThread(TAG);
        thread.start();
        this.mHandler = new CommonServiceHandler(thread.getLooper());
        initWechatCompatDisable();
        getservice();
        try {
            if (aidlService != null) {
                this.ufsId = aidlService.doOmnipotentTask(COMMAND_GET_UFS_ID);
                if (TextUtils.isEmpty(this.ufsId)) {
                    this.emmcId = aidlService.doOmnipotentTask(COMMAND_GET_EMMC_ID);
                } else {
                    this.emmcId = "";
                }
                this.emmcName = aidlService.doOmnipotentTask(COMMAND_GET_EMMC_NAME);
                this.ufsModel = aidlService.doOmnipotentTask(COMMAND_GET_UFS_MODEL);
                this.mStLifeA = aidlService.doOmnipotentTask(COMMAND_GET_ST_LIFE_A);
                this.mStLifeB = aidlService.doOmnipotentTask(COMMAND_GET_ST_LIFE_B);
                return;
            }
            if (hidlService != null) {
                this.ufsId = hidlService.doOmnipotentTask(COMMAND_GET_UFS_ID);
                if (TextUtils.isEmpty(this.ufsId)) {
                    this.emmcId = hidlService.doOmnipotentTask(COMMAND_GET_EMMC_ID);
                } else {
                    this.emmcId = "";
                }
                this.emmcName = hidlService.doOmnipotentTask(COMMAND_GET_EMMC_NAME);
                this.ufsModel = hidlService.doOmnipotentTask(COMMAND_GET_UFS_MODEL);
                this.mStLifeA = hidlService.doOmnipotentTask(COMMAND_GET_ST_LIFE_A);
                this.mStLifeB = hidlService.doOmnipotentTask(COMMAND_GET_ST_LIFE_B);
                return;
            }
            this.ufsId = "";
            this.emmcId = "";
            this.emmcName = "";
            this.ufsModel = "";
            this.mStLifeA = "";
            this.mStLifeB = "";
        } catch (Exception e) {
            Log.e(TAG, "VivoCommonService init exception");
            e.printStackTrace();
        }
    }

    private void initWechatCompatDisable() throws IOException {
        parseWeChatCompatConfig(WECHAT_COMPAT_DISABLE_CONFIG_FILE_PATH);
        observeWeChatCompatDisableConfigFile();
    }

    private boolean getWeChatCompatConfigDisabled() {
        boolean z;
        synchronized (this.mWeChatCompatLock) {
            z = this.isWeChatCompatDisabled;
        }
        return z;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean parseWeChatCompatConfig(String filePath) {
        String str;
        StringBuilder sb;
        String result;
        try {
            try {
                File file = new File(filePath);
                result = FileUtils.readTextFile(file, 0, null);
            } catch (Exception e) {
                this.isWeChatCompatDisabled = false;
                VSlog.e(TAG, "parseCompatConfig error! " + e.fillInStackTrace());
                str = TAG;
                sb = new StringBuilder();
            }
            if (result == null) {
                str = TAG;
                sb = new StringBuilder();
                VSlog.d(str, sb.append("CompatConfigDisabled=").append(this.isWeChatCompatDisabled).toString());
                return false;
            }
            synchronized (this.mWeChatCompatLock) {
                this.isWeChatCompatDisabled = parseWeChatDisableStateFromXml(new ByteArrayInputStream(result.getBytes()));
            }
            VSlog.d(TAG, "CompatConfigDisabled=" + this.isWeChatCompatDisabled);
            return true;
        } catch (Throwable th) {
            VSlog.d(TAG, "CompatConfigDisabled=" + this.isWeChatCompatDisabled);
            throw th;
        }
    }

    private boolean parseWeChatDisableStateFromXml(InputStream is) throws XmlPullParserException, IOException {
        boolean zEqualsIgnoreCase = false;
        try {
            XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
            XmlPullParser parser = factory.newPullParser();
            try {
                parser.setInput(new InputStreamReader(is));
                while (parser.getEventType() != 1) {
                    try {
                        if (parser.getEventType() == 2 && "item".equalsIgnoreCase(parser.getName()) && "name".equalsIgnoreCase(parser.getAttributeName(0)) && "disable_wechat_compat".equalsIgnoreCase(parser.getAttributeValue(0)) && LcmContext.LCM_JSON_VALUE_OBJ.equalsIgnoreCase(parser.getAttributeName(1))) {
                            zEqualsIgnoreCase = "1".equalsIgnoreCase(parser.getAttributeValue(1));
                            return zEqualsIgnoreCase;
                        }
                        parser.next();
                    } catch (Exception e) {
                        e.printStackTrace();
                        return zEqualsIgnoreCase;
                    }
                }
                return false;
            } catch (Exception e2) {
                e2.printStackTrace();
                return false;
            }
        } catch (Exception e3) {
            e3.printStackTrace();
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void observeWeChatCompatDisableConfigFile() throws IOException {
        if (this.mFileObserver != null) {
            this.mFileObserver.stopWatching();
        }
        String str = WECHAT_COMPAT_DISABLE_CONFIG_FILE_PATH;
        File file = new File(WECHAT_COMPAT_DISABLE_CONFIG_FILE_PATH);
        try {
            if (!file.exists()) {
                file.createNewFile();
            }
        } catch (Exception e) {
            VSlog.e(TAG, "observeWeChatCompatDisableConfigFile create file error");
        }
        this.mFileObserver = new FileObserver(str, 1544) { // from class: com.vivo.services.common.VivoCommonService.2
            @Override // android.os.FileObserver
            public void onEvent(int event, String path) {
                if (8 == event) {
                    VivoCommonService.this.parseWeChatCompatConfig(VivoCommonService.WECHAT_COMPAT_DISABLE_CONFIG_FILE_PATH);
                }
                if (event == 1024 || event == 512) {
                    VivoCommonService.this.mHandler.removeCallbacks(VivoCommonService.this.wechatConfigFileObserverRunnable);
                    VivoCommonService.this.mHandler.postDelayed(VivoCommonService.this.wechatConfigFileObserverRunnable, VivoNetEvolve.RETRY_INTERVAL_UNIT);
                }
            }
        };
        this.mFileObserver.startWatching();
    }

    public static synchronized VivoCommonService getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new VivoCommonService(context);
        }
        return sInstance;
    }

    final class CommonServiceHandler extends Handler {
        public CommonServiceHandler(Looper looper) {
            super(looper);
        }
    }

    public void ping(String msg) {
        VSlog.d(TAG, "ping msg = " + msg);
    }

    public String doCommonJob(String msg) {
        if (msg != null && msg.startsWith(COMMAND_IS_FEATURE_SUPPORT)) {
            if (isFeatureSupport(msg)) {
                VSlog.d(TAG, "doCommonJob isFeatureSupportmsg is true");
            } else {
                VSlog.d(TAG, "doCommonJob isFeatureSupportmsg is false");
            }
            return "" + isFeatureSupport(msg);
        }
        if (msg != null && msg.startsWith(COMMAND_GET_FEATURE_ATTRIBUTE)) {
            return getFeatureAttribute(msg);
        }
        if (msg != null && msg.startsWith(COMMAND_GET_FEATURE_Content)) {
            return getFeatureContent();
        }
        if (COMMAND_GET_WECHAT_COMPAT_DISABLED.equals(msg)) {
            return "" + getWeChatCompatConfigDisabled();
        }
        if (COMMAND_GET_EMMC_ID.equals(msg)) {
            if (isPlatformSignedForPid()) {
                return this.emmcId;
            }
            VSlog.i(TAG, "get emmc id binder uid is not platfromsigned");
            return null;
        }
        if (COMMAND_GET_UFS_ID.equals(msg)) {
            if (isPlatformSignedForPid()) {
                return this.ufsId;
            }
            VSlog.i(TAG, "get ufs id binder uid is not platfromsigned");
            return null;
        }
        if (COMMAND_GET_EMMC_NAME.equals(msg)) {
            if (isPlatformSignedForPid()) {
                return this.emmcName;
            }
            VSlog.i(TAG, "get emmc name binder uid is not platfromsigned");
            return null;
        }
        if (COMMAND_GET_UFS_MODEL.equals(msg)) {
            if (isPlatformSignedForPid()) {
                return this.ufsModel;
            }
            VSlog.i(TAG, "get ufs model binder uid is not platfromsigned");
            return null;
        }
        if (COMMAND_GET_ST_LIFE_A.equals(msg)) {
            return this.mStLifeA;
        }
        if (COMMAND_GET_ST_LIFE_B.equals(msg)) {
            return this.mStLifeB;
        }
        return null;
    }

    public boolean isPlatformSignedForPid() {
        int pid = Binder.getCallingPid();
        VSlog.i(TAG, "get info binder pid is :" + pid);
        String packageName = "";
        long ident = Binder.clearCallingIdentity();
        try {
            packageName = ActivityManager.getService().getPkgNameByPid(pid);
        } catch (Exception e) {
            e.printStackTrace();
        }
        PackageManagerInternal mServiceInternal = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
        Binder.restoreCallingIdentity(ident);
        return mServiceInternal.isPlatformSigned(packageName);
    }

    private boolean isFeatureSupport(String msg) {
        if (msg == null) {
            VSlog.d(TAG, "isFeatureSupport msg is null");
            return false;
        }
        String[] args = msg.split(COMMAND_ARGS_DEMILITER);
        if (args == null || args.length != 2) {
            VSlog.d(TAG, "isFeatureSupport args is null or args.length = " + args.length);
            return false;
        }
        String feature = args[1];
        if ("vivo.software.rtblur".equals(feature)) {
            VSlog.d(TAG, "isFeatureSupport hasRTBlur");
            return hasRTBlur();
        }
        return FtFeature.isFeatureSupport(args[1]);
    }

    private boolean hasRTBlur() {
        if (this.mRTBlurChecked) {
            return this.mHasRTBlur;
        }
        PackageManager pm = this.mContext.getPackageManager();
        if (pm != null) {
            try {
                this.mHasRTBlur = pm.isPackageAvailable("com.vivo.systemblur.server");
                this.mRTBlurChecked = true;
                return this.mHasRTBlur;
            } catch (Exception e) {
                return false;
            }
        }
        return false;
    }

    private String getFeatureAttribute(String msg) {
        String[] args;
        if (msg == null || (args = msg.split(COMMAND_ARGS_DEMILITER)) == null || args.length != 4) {
            return "";
        }
        String feature = args[1];
        String attr = args[2];
        String defaultValue = args[3];
        return FtFeature.getFeatureAttribute(feature, attr, defaultValue);
    }

    private String getFeatureContent() {
        return FtFeature.getFeatureContent();
    }

    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (DumpUtils.checkDumpPermission(this.mContext, TAG, pw)) {
            pw.println("isWeChatCompatDisabled=" + this.isWeChatCompatDisabled);
            String emmcId = null;
            String ufsId = null;
            getservice();
            try {
                if (aidlService != null) {
                    ufsId = aidlService.doOmnipotentTask(COMMAND_GET_UFS_ID);
                    emmcId = aidlService.doOmnipotentTask(COMMAND_GET_EMMC_ID);
                    this.emmcName = aidlService.doOmnipotentTask(COMMAND_GET_EMMC_NAME);
                    this.ufsModel = aidlService.doOmnipotentTask(COMMAND_GET_UFS_MODEL);
                    this.mStLifeA = aidlService.doOmnipotentTask(COMMAND_GET_ST_LIFE_A);
                    this.mStLifeB = aidlService.doOmnipotentTask(COMMAND_GET_ST_LIFE_B);
                } else if (hidlService != null) {
                    ufsId = hidlService.doOmnipotentTask(COMMAND_GET_UFS_ID);
                    emmcId = hidlService.doOmnipotentTask(COMMAND_GET_EMMC_ID);
                    this.emmcName = hidlService.doOmnipotentTask(COMMAND_GET_EMMC_NAME);
                    this.ufsModel = hidlService.doOmnipotentTask(COMMAND_GET_UFS_MODEL);
                    this.mStLifeA = hidlService.doOmnipotentTask(COMMAND_GET_ST_LIFE_A);
                    this.mStLifeB = hidlService.doOmnipotentTask(COMMAND_GET_ST_LIFE_B);
                } else {
                    ufsId = "";
                    emmcId = "";
                    this.emmcName = "";
                    this.ufsModel = "";
                    this.mStLifeA = "";
                    this.mStLifeB = "";
                }
            } catch (Exception e) {
                Log.e(TAG, "VivoCommonService dump exception");
                e.printStackTrace();
            }
            pw.println("emmcId=" + emmcId);
            pw.println("ufsId=" + ufsId);
            pw.println("emmcName=" + this.emmcName);
            pw.println("ufsModel=" + this.ufsModel);
            pw.println("stlifeA=" + this.mStLifeA);
            pw.println("stLifeB=" + this.mStLifeB);
            boolean isRoundPhone = FtFeature.isFeatureSupport(8);
            int upRoundRadius = FtDeviceInfo.getUpRoundRaidus(this.mContext);
            int downRoundRadius = FtDeviceInfo.getDnRoundRaidus(this.mContext);
            pw.println("isRoundPhone=" + isRoundPhone);
            if (isRoundPhone) {
                pw.println("upRoundRadius=" + upRoundRadius);
                pw.println("downRoundRadius=" + downRoundRadius);
            }
            boolean isEarPhone = FtFeature.isFeatureSupport(32);
            int earUpWidth = FtDeviceInfo.getEarUpWidth(this.mContext);
            int earDownWidth = FtDeviceInfo.getEarDnWidth(this.mContext);
            Point leftPoint = FtDeviceInfo.getPortraitEarPosition(this.mContext);
            pw.println("isEarPhone=" + isEarPhone);
            if (isEarPhone) {
                pw.println("earUpWidth=" + earUpWidth);
                pw.println("earDownWidth=" + earDownWidth);
                pw.println("earLeftUpPoint=" + leftPoint.toString());
            }
            int opti = 0;
            boolean dumpFeature = false;
            String feature = null;
            while (opti < args.length) {
                String opt = args[opti];
                if (opt == null || opt.length() <= 0) {
                    break;
                }
                boolean isRoundPhone2 = isRoundPhone;
                if (opt.charAt(0) != '-') {
                    break;
                }
                opti++;
                if ("--feature".equals(opt) && opti < args.length) {
                    String feature2 = args[opti];
                    opti++;
                    dumpFeature = true;
                    feature = feature2;
                }
                isRoundPhone = isRoundPhone2;
            }
            if (dumpFeature && !TextUtils.isEmpty(feature)) {
                if (FtFeature.isFeatureSupport(feature)) {
                    pw.println("feature {" + feature + "} is supported");
                } else {
                    pw.println("feature {" + feature + "} is not supported");
                }
            }
        }
    }
}
