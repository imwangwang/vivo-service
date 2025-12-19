package com.vivo.services.vgc;

import android.content.ContentValues;
import android.content.Context;
import android.icu.util.ULocale;
import android.os.Build;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.provider.Settings;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.FtFeature;
import com.android.server.ServiceThread;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.vgc.cbs.CbsUtils;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.xmlpull.v1.XmlPullParserException;
import vivo.app.vgc.IVivoVgcService;
import vivo.app.vgc.VgcParcelable;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoVgcService extends IVivoVgcService.Stub {
    private static final int MAX_SIM_COUNT = 3;
    private static final String TAG = "VGC";
    private static VivoVgcService sInstance;
    private ArrayList<String> mAllConfigDirArray;
    private ArrayList<String> mCarrierConfigDirArray;
    private Context mContext;
    private ServiceThread mCustThread = new ServiceThread("VGC", -2, true);
    private ArrayMap mDebugSlot0Config;
    private ArrayMap mDebugSlot1Config;
    private ArrayMap mDebugVgcConfig;
    private ArrayList<String> mFileConfigDirArray;
    private MainHandler mHandler;
    private String[] mMapkeyList;
    private int[] mMapkeyStateList;
    private Map<String, ?> mSlot0Config;
    private Map<String, ?> mSlot1Config;
    private Map<String, ?> mVgcConfig;

    public static VivoVgcService getInstance(Context context) {
        if (sInstance == null) {
            synchronized (VivoVgcService.class) {
                if (sInstance == null) {
                    sInstance = new VivoVgcService(context);
                }
            }
        }
        return sInstance;
    }

    final class MainHandler extends Handler {
        public MainHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1000:
                    VivoVgcService.this.loadConfig();
                    Runnable finishRunnale = (Runnable) msg.obj;
                    if (finishRunnale != null) {
                        VivoVgcService.this.mHandler.post(finishRunnale);
                        break;
                    }
                    break;
                case 2000:
                    Bundle data = msg.getData();
                    int slotId = data.getInt("slotId");
                    int state = data.getInt("state");
                    String mapkey = data.getString("mapkey");
                    Runnable updatedRunnale = (Runnable) msg.obj;
                    VivoVgcService vivoVgcService = VivoVgcService.this;
                    Map config = slotId == 0 ? vivoVgcService.mSlot0Config : vivoVgcService.mSlot1Config;
                    VivoVgcService.this.mMapkeyStateList[slotId] = state;
                    if (state == 0) {
                        config.clear();
                    } else if (state == 1) {
                        VivoVgcService.this.mMapkeyList[slotId] = mapkey;
                        VivoVgcService.this.loadCarrierConfig(config, mapkey);
                    }
                    if (updatedRunnale != null) {
                        VivoVgcService.this.mHandler.post(updatedRunnale);
                        break;
                    }
                    break;
            }
        }
    }

    public VivoVgcService(Context context) throws XmlPullParserException {
        this.mContext = context;
        this.mCustThread.start();
        this.mVgcConfig = new ArrayMap();
        this.mSlot0Config = new ArrayMap();
        this.mSlot1Config = new ArrayMap();
        this.mAllConfigDirArray = new ArrayList<>();
        this.mFileConfigDirArray = new ArrayList<>();
        this.mCarrierConfigDirArray = new ArrayList<>();
        this.mMapkeyList = new String[3];
        this.mMapkeyStateList = new int[3];
        initConfigDirArray();
        this.mHandler = new MainHandler(this.mCustThread.getLooper());
        loadConfig();
    }

    private void initConfigDirArray() throws XmlPullParserException {
        File load_xml = new File(VgcUtils.VGC_LOAD_CONFIG_PATH_FILE);
        if (load_xml.exists()) {
            ArrayMap<String, ArrayList<String>> listMap = VgcXmlParserHelper.getStringListMapFromFile(load_xml.getPath());
            ArrayList<String> rootdirs = listMap.get("vgc_array");
            if (rootdirs == null) {
                VSlog.e("VGC", "vgc_array not found!");
                return;
            }
            Iterator<String> it = rootdirs.iterator();
            while (it.hasNext()) {
                String category = it.next();
                ArrayList<String> subConfigDirs = listMap.get(category);
                if (subConfigDirs == null) {
                    VSlog.w("VGC", "subConfigDirs=null, category=" + category);
                } else {
                    this.mAllConfigDirArray.addAll(subConfigDirs);
                }
            }
            if (listMap.containsKey("vgc_path_config")) {
                this.mFileConfigDirArray.addAll(listMap.get("vgc_path_config"));
            } else {
                this.mFileConfigDirArray.addAll(VgcUtils.defFileConfigDirArray);
            }
        } else {
            this.mAllConfigDirArray.addAll(VgcUtils.defConfigDirArray);
            this.mFileConfigDirArray.addAll(VgcUtils.defFileConfigDirArray);
        }
        if (isDebugMode()) {
            this.mAllConfigDirArray.add("/data/vgc/");
        }
        Iterator<String> it2 = this.mAllConfigDirArray.iterator();
        while (it2.hasNext()) {
            String dir = it2.next();
            if (dir.contains("carrier")) {
                this.mCarrierConfigDirArray.add(dir);
            }
        }
        if (VgcUtils.DEBUG) {
            VSlog.e("VGC", "finish init: mCarrierConfigDirArray=" + this.mCarrierConfigDirArray);
            VSlog.e("VGC", "finish init: mAllConfigDirArray=" + this.mAllConfigDirArray);
            VSlog.e("VGC", "finish init: mFileConfigDirArray=" + this.mFileConfigDirArray);
        }
    }

    private String getFixedDir(String directory) {
        String CARRIER = SystemProperties.get("persist.product.carrier.name", "");
        StringBuffer sb = new StringBuffer(directory);
        String vgcTierBlacklistSupport = FtFeature.getFeatureAttribute("vivo.software.vgc", "support_tier_blacklist", "0");
        vgcTierBlacklistSupport.equals("1");
        boolean isRsa4FeatureTierDir = directory.endsWith("RSA4.0/feature/");
        boolean isRsa4SearchTierDir = directory.endsWith("RSA4.0/search/");
        if (VgcUtils.enableGoogle && directory.endsWith("google/")) {
            sb.append("tier");
            if (VgcUtils.dpLevel != 0) {
                sb.append(VgcUtils.TIERLEVEL);
                File tier_region_dp = new File(sb.toString() + "_" + VgcUtils.REGION.toLowerCase(Locale.ENGLISH) + "_dp" + VgcUtils.dpLevel);
                if (tier_region_dp.exists()) {
                    sb.append("_" + VgcUtils.REGION.toLowerCase(Locale.ENGLISH) + "_dp" + VgcUtils.dpLevel);
                } else {
                    sb.append("_dp" + VgcUtils.dpLevel);
                }
            } else {
                sb.append(VgcUtils.TIERLEVEL);
                File tier_region = new File(sb.toString() + "_" + VgcUtils.REGION.toLowerCase(Locale.ENGLISH));
                if (tier_region.exists()) {
                    sb.append("_" + VgcUtils.REGION.toLowerCase(Locale.ENGLISH));
                }
            }
            sb.append("/");
        } else if (!VgcUtils.enableGoogle || (!isRsa4FeatureTierDir && !isRsa4SearchTierDir)) {
            if (!directory.equals(VgcUtils.CARRIER_DIR) && !directory.equals(VgcUtils.COTA_CARRIER_DIR)) {
                if (!directory.endsWith("project_region/")) {
                    if (!directory.endsWith("project_carrier/")) {
                        if (!directory.endsWith("project/")) {
                            if (directory.endsWith("region/")) {
                                sb.append(VgcUtils.REGION);
                                sb.append("/");
                            }
                        } else {
                            sb.append(VgcUtils.PROJECT);
                            sb.append("/");
                        }
                    } else {
                        sb.append(VgcUtils.PROJECT);
                        sb.append("/");
                        sb.append(VgcUtils.CARRIER);
                        sb.append("/");
                    }
                } else {
                    sb.append(VgcUtils.PROJECT);
                    sb.append("/");
                    sb.append(VgcUtils.REGION);
                    sb.append("/");
                }
            } else {
                sb.append(CARRIER);
                sb.append("/");
            }
        } else {
            int searchLevel = FtBuild.getSearchLevel();
            int tierLevel = FtBuild.getTierLevel();
            sb.append("tier");
            sb.append(isRsa4SearchTierDir ? searchLevel : (tierLevel - 3) + 1);
            if (new File(sb.toString() + "_" + VgcUtils.REGION.toLowerCase(Locale.ENGLISH)).exists()) {
                sb.append("_" + VgcUtils.REGION.toLowerCase(Locale.ENGLISH));
            } else if (new File(sb.toString() + "_dp" + VgcUtils.dpLevel).exists()) {
                sb.append("_dp" + VgcUtils.dpLevel);
            }
            sb.append("/");
        }
        return sb.toString();
    }

    private Bundle parseAffinityFile(File affinityFile) throws IOException {
        Bundle reply = new Bundle();
        try {
            FileInputStream inputStream = new FileInputStream(affinityFile);
            BufferedReader buffReader = new BufferedReader(new InputStreamReader(inputStream));
            while (true) {
                try {
                    try {
                        String line = buffReader.readLine();
                        if (line == null) {
                            try {
                                break;
                            } catch (IOException e) {
                            }
                        } else if (line.startsWith("root=")) {
                            reply.putString("root", line.substring("root=".length()));
                        } else if (line.startsWith("child=")) {
                            reply.putString("child", line.substring("child=".length()));
                        }
                    } catch (IOException e2) {
                        if (VgcUtils.DEBUG) {
                            VSlog.e("VGC", "parse fail of " + affinityFile.getPath() + ": e" + e2);
                        }
                        try {
                            buffReader.close();
                        } catch (IOException e3) {
                        }
                        try {
                            inputStream.close();
                        } catch (IOException e4) {
                        }
                    }
                } catch (Throwable th) {
                    try {
                        buffReader.close();
                    } catch (IOException e5) {
                    }
                    try {
                        inputStream.close();
                        throw th;
                    } catch (IOException e6) {
                        throw th;
                    }
                }
            }
            buffReader.close();
            try {
                inputStream.close();
            } catch (IOException e7) {
            }
        } catch (IOException e8) {
            if (VgcUtils.DEBUG) {
                VSlog.e("VGC", "parse fail of " + affinityFile.getPath() + ": e" + e8);
            }
        }
        return reply;
    }

    private ArrayList<String> getAffinityDirs(String directory) throws IOException {
        ArrayList<String> list = new ArrayList<>();
        File affinityFile = new File(directory, VgcUtils.AFFINITY_FILE);
        if (!directory.endsWith("/")) {
            directory = directory + "/";
        }
        if (affinityFile.exists()) {
            Bundle data = parseAffinityFile(affinityFile);
            String root = data.getString("root");
            String child = data.getString("child");
            if (!TextUtils.isEmpty(root)) {
                list.addAll(getAffinityDirs(root));
            }
            if (!list.contains(directory)) {
                list.add(directory);
                if (!TextUtils.isEmpty(child)) {
                    ArrayList<String> children = getAffinityDirs(child);
                    if (children.contains(directory)) {
                        if (VgcUtils.DEBUG) {
                            VSlog.e("VGC", "affinity.txt run into died loop children: " + children + ", currDir=" + directory);
                        }
                        return list;
                    }
                    Iterator<String> it = children.iterator();
                    while (it.hasNext()) {
                        String dir = it.next();
                        if (!list.contains(dir)) {
                            list.add(dir);
                        }
                    }
                }
            } else {
                if (VgcUtils.DEBUG) {
                    VSlog.e("VGC", "affinity.txt run into died loop roots: " + list + ", currDir=" + directory);
                }
                return list;
            }
        } else {
            list.add(directory);
        }
        return list;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public synchronized void loadConfig() {
        boolean loadCotaConfig = SystemProperties.getBoolean("sys.cota_vgc.mount", false);
        this.mVgcConfig.clear();
        Iterator<String> it = this.mAllConfigDirArray.iterator();
        while (it.hasNext()) {
            String dir = it.next();
            if (!dir.startsWith(VgcUtils.COTA_DIR) || loadCotaConfig) {
                String fixedDir = getFixedDir(dir);
                ArrayList<String> affinityDirs = getAffinityDirs(fixedDir);
                Iterator<String> it2 = affinityDirs.iterator();
                while (it2.hasNext()) {
                    String finalDir = it2.next();
                    ArrayMap map = VgcXmlParserHelper.getBaseConfigFromFile(finalDir + VgcUtils.VGC_CONFIG_FILE);
                    this.mVgcConfig.putAll(map);
                    ArrayMap map2 = VgcXmlParserHelper.getStringListMapFromFile(finalDir + VgcUtils.VGC_CONFIG_LIST_FILE);
                    this.mVgcConfig.putAll(map2);
                    ArrayMap map3 = VgcXmlParserHelper.getContentValuesMapFromFile(finalDir + VgcUtils.VGC_CONFIG_CUST_LIST_FILE);
                    this.mVgcConfig.putAll(map3);
                }
            }
        }
        Iterator<String> it3 = this.mFileConfigDirArray.iterator();
        while (it3.hasNext()) {
            ArrayMap map4 = VgcXmlParserHelper.getConfigPathFromFile(it3.next() + VgcUtils.VGC_PATH_CONFIG_PATH_FILE);
            this.mVgcConfig.putAll(map4);
        }
        if (isDebugMode() && this.mDebugVgcConfig != null) {
            this.mVgcConfig.putAll(this.mDebugVgcConfig);
        }
        boolean bootComplete = SystemProperties.get("sys.boot_completed", "0").equals("1");
        boolean haveCota = SystemProperties.get("persist.vivo.cota.status", "0").equals("1");
        if (!haveCota) {
            String dataCota = SystemProperties.get("ro.vgc.cota_cache_root", "/data/cota/");
            String imgPath = dataCota + "cota_vgc.img";
            if ("_a".equals(SystemProperties.get("ro.boot.slot_suffix", ""))) {
                imgPath = dataCota + "a/cota_vgc.img";
            } else if ("_b".equals(SystemProperties.get("ro.boot.slot_suffix", ""))) {
                imgPath = dataCota + "b/cota_vgc.img";
            }
            haveCota = new File(imgPath).exists();
        }
        if (VgcUtils.DEBUG) {
            VSlog.d("VGC", "haveCota=" + haveCota + ", bootComplete = " + bootComplete + ", loadCotaConfig=" + loadCotaConfig);
        }
        if (haveCota && !loadCotaConfig && !bootComplete && this.mHandler != null) {
            VSlog.d("VGC", "cota activated but not mount finish, reload later");
            this.mHandler.post(new Runnable() { // from class: com.vivo.services.vgc.VivoVgcService$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() throws InterruptedException {
                    this.f$0.lambda$loadConfig$0();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadConfig$0() throws InterruptedException {
        while (!SystemProperties.get("sys.boot_completed", "0").equals("1") && !SystemProperties.getBoolean("sys.cota_vgc.mount", false)) {
            try {
                Thread.currentThread();
                Thread.sleep(50L);
            } catch (InterruptedException e) {
                VSlog.e("VGC", "sleep InterruptedException");
            }
        }
        if (SystemProperties.getBoolean("sys.cota_vgc.mount", false)) {
            VSlog.d("VGC", "cota mounted, load config again");
            loadConfig();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public synchronized void loadCarrierConfig(Map outMap, String mapkey) {
        Iterator<String> it = this.mCarrierConfigDirArray.iterator();
        while (it.hasNext()) {
            String dir = it.next();
            StringBuffer fullMapkeyDir = new StringBuffer(dir);
            fullMapkeyDir.append(mapkey).append("/");
            ArrayList<String> affinityDirs = getAffinityDirs(fullMapkeyDir.toString());
            Iterator<String> it2 = affinityDirs.iterator();
            while (it2.hasNext()) {
                String affinityDir = it2.next();
                ArrayMap map = VgcXmlParserHelper.getBaseConfigFromFile(affinityDir + VgcUtils.VGC_CONFIG_FILE);
                outMap.putAll(map);
                ArrayMap map2 = VgcXmlParserHelper.getStringListMapFromFile(affinityDir + VgcUtils.VGC_CONFIG_LIST_FILE);
                outMap.putAll(map2);
                ArrayMap map3 = VgcXmlParserHelper.getContentValuesMapFromFile(affinityDir + VgcUtils.VGC_CONFIG_CUST_LIST_FILE);
                outMap.putAll(map3);
            }
        }
        if (isDebugMode()) {
            if (this.mDebugSlot0Config != null && this.mMapkeyList[0] == mapkey) {
                outMap.putAll(this.mDebugSlot0Config);
            } else if (this.mDebugSlot1Config != null && this.mMapkeyList[1] == mapkey) {
                outMap.putAll(this.mDebugSlot1Config);
            }
        }
    }

    public void updateVgcRes(Runnable runnable) {
        if (this.mHandler != null) {
            Message loadMsg = this.mHandler.obtainMessage(1000);
            if (runnable != null) {
                loadMsg.obj = runnable;
            }
            this.mHandler.sendMessage(loadMsg);
        }
    }

    public void updateVgcRes(int slotId, int state, String mapkey, Runnable runnable) {
        if (this.mHandler != null) {
            Message updateMsg = this.mHandler.obtainMessage(2000);
            Bundle data = new Bundle();
            data.putInt("slotId", slotId);
            data.putInt("state", state);
            data.putString("mapkey", mapkey);
            if (runnable != null) {
                updateMsg.obj = runnable;
            }
            updateMsg.setData(data);
            this.mHandler.sendMessage(updateMsg);
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:15:0x0044  */
    /* JADX WARN: Removed duplicated region for block: B:26:0x008b A[Catch: all -> 0x00be, PHI: r0
      0x008b: PHI (r0v2 'value' T) = (r0v1 'value' T), (r0v1 'value' T), (r0v3 'value' T), (r0v4 'value' T), (r0v5 'value' T), (r0v4 'value' T) binds: [B:7:0x0029, B:9:0x002f, B:25:0x008a, B:11:0x0036, B:15:0x0044, B:14:0x0042] A[DONT_GENERATE, DONT_INLINE], TryCatch #1 {, blocks: (B:3:0x0001, B:5:0x0005, B:8:0x002b, B:10:0x0031, B:13:0x003a, B:18:0x0047, B:20:0x004b, B:22:0x006d, B:24:0x0079, B:26:0x008b, B:28:0x008f), top: B:36:0x0001, inners: #0 }] */
    /* JADX WARN: Removed duplicated region for block: B:28:0x008f A[Catch: all -> 0x00be, TRY_LEAVE, TryCatch #1 {, blocks: (B:3:0x0001, B:5:0x0005, B:8:0x002b, B:10:0x0031, B:13:0x003a, B:18:0x0047, B:20:0x004b, B:22:0x006d, B:24:0x0079, B:26:0x008b, B:28:0x008f), top: B:36:0x0001, inners: #0 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private synchronized <T> T getValueFromMap(java.util.Map r6, java.lang.String r7, T r8, boolean r9) {
        /*
            r5 = this;
            monitor-enter(r5)
            boolean r0 = com.vivo.services.vgc.VgcUtils.DEBUG     // Catch: java.lang.Throwable -> Lbe
            if (r0 == 0) goto L28
            java.lang.String r0 = "VGC"
            java.lang.StringBuilder r1 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Lbe
            r1.<init>()     // Catch: java.lang.Throwable -> Lbe
            java.lang.String r2 = "getValueFromMap enter "
            java.lang.StringBuilder r1 = r1.append(r2)     // Catch: java.lang.Throwable -> Lbe
            java.lang.StringBuilder r1 = r1.append(r7)     // Catch: java.lang.Throwable -> Lbe
            java.lang.String r2 = "="
            java.lang.StringBuilder r1 = r1.append(r2)     // Catch: java.lang.Throwable -> Lbe
            java.lang.StringBuilder r1 = r1.append(r8)     // Catch: java.lang.Throwable -> Lbe
            java.lang.String r1 = r1.toString()     // Catch: java.lang.Throwable -> Lbe
            vivo.util.VSlog.i(r0, r1)     // Catch: java.lang.Throwable -> Lbe
        L28:
            r0 = r8
            if (r7 == 0) goto L8b
            boolean r1 = r6.containsKey(r7)     // Catch: java.lang.Throwable -> Lbe
            if (r1 == 0) goto L8b
            java.lang.Object r1 = r6.get(r7)     // Catch: java.lang.Exception -> L46 java.lang.Throwable -> Lbe
            r0 = r1
            if (r9 == 0) goto L45
            if (r8 == 0) goto L44
            java.lang.Class r1 = r8.getClass()     // Catch: java.lang.Exception -> L46 java.lang.Throwable -> Lbe
            boolean r1 = r1.isInstance(r0)     // Catch: java.lang.Exception -> L46 java.lang.Throwable -> Lbe
            if (r1 != 0) goto L45
        L44:
            r0 = r8
        L45:
            goto L8b
        L46:
            r1 = move-exception
            boolean r2 = com.vivo.services.vgc.VgcUtils.DEBUG     // Catch: java.lang.Throwable -> Lbe
            if (r2 == 0) goto L8a
            java.lang.String r2 = "VGC"
            java.lang.StringBuilder r3 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Lbe
            r3.<init>()     // Catch: java.lang.Throwable -> Lbe
            java.lang.StringBuilder r3 = r3.append(r7)     // Catch: java.lang.Throwable -> Lbe
            java.lang.String r4 = "={"
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lbe
            java.lang.Object r4 = r6.get(r7)     // Catch: java.lang.Throwable -> Lbe
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lbe
            java.lang.String r4 = "} cast to "
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lbe
            if (r8 == 0) goto L76
            java.lang.Class r4 = r8.getClass()     // Catch: java.lang.Throwable -> Lbe
            java.lang.String r4 = r4.getSimpleName()     // Catch: java.lang.Throwable -> Lbe
            goto L79
        L76:
            java.lang.String r4 = "null"
        L79:
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lbe
            java.lang.String r4 = " fail, using defaultValue"
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Lbe
            java.lang.String r3 = r3.toString()     // Catch: java.lang.Throwable -> Lbe
            vivo.util.VSlog.e(r2, r3)     // Catch: java.lang.Throwable -> Lbe
        L8a:
            r0 = r8
        L8b:
            boolean r1 = com.vivo.services.vgc.VgcUtils.DEBUG     // Catch: java.lang.Throwable -> Lbe
            if (r1 == 0) goto Lbc
            java.lang.String r1 = "VGC"
            java.lang.StringBuilder r2 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Lbe
            r2.<init>()     // Catch: java.lang.Throwable -> Lbe
            java.lang.String r3 = "getValueFromMap return "
            java.lang.StringBuilder r2 = r2.append(r3)     // Catch: java.lang.Throwable -> Lbe
            java.lang.StringBuilder r2 = r2.append(r7)     // Catch: java.lang.Throwable -> Lbe
            java.lang.String r3 = "="
            java.lang.StringBuilder r2 = r2.append(r3)     // Catch: java.lang.Throwable -> Lbe
            java.lang.StringBuilder r2 = r2.append(r0)     // Catch: java.lang.Throwable -> Lbe
            java.lang.String r3 = " defaultValue="
            java.lang.StringBuilder r2 = r2.append(r3)     // Catch: java.lang.Throwable -> Lbe
            java.lang.StringBuilder r2 = r2.append(r8)     // Catch: java.lang.Throwable -> Lbe
            java.lang.String r2 = r2.toString()     // Catch: java.lang.Throwable -> Lbe
            vivo.util.VSlog.i(r1, r2)     // Catch: java.lang.Throwable -> Lbe
        Lbc:
            monitor-exit(r5)
            return r0
        Lbe:
            r6 = move-exception
            monitor-exit(r5)
            throw r6
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vgc.VivoVgcService.getValueFromMap(java.util.Map, java.lang.String, java.lang.Object, boolean):java.lang.Object");
    }

    public VgcParcelable getValueAidl(String name, VgcParcelable defValue) {
        Object defaultValue = defValue.getValue();
        try {
            return new VgcParcelable(getValueFromMap(this.mVgcConfig, name, defaultValue, true));
        } catch (Exception e) {
            VSlog.e("VGC", "VgcParcelable getValueFromMap fail, name=" + name + ", defValue=" + defValue + ". e=" + e);
            return defValue;
        }
    }

    public VgcParcelable getValueBySubIdAidl(String name, int subId, VgcParcelable defValue) {
        if (subId == -1) {
            return getValueAidl(name, defValue);
        }
        return getValueBySlotIdAidl(name, SubscriptionManager.getSlotIndex(subId), defValue);
    }

    public VgcParcelable getValueBySlotIdAidl(String name, int slotId, VgcParcelable defValue) {
        if (!SubscriptionManager.isValidSlotIndex(slotId) || this.mMapkeyStateList[slotId] == 0) {
            return getValueAidl(name, defValue);
        }
        Map slotConfig = slotId == 0 ? this.mSlot0Config : this.mSlot1Config;
        Object defaultValue = defValue.getValue();
        try {
            return new VgcParcelable(getValueFromMap(slotConfig, name, getValueFromMap(this.mVgcConfig, name, defaultValue, true), true));
        } catch (Exception e) {
            VSlog.e("VGC", "VgcParcelable getValueFromMap fail, name=" + name + ", defValue=" + defValue + ". e=" + e);
            return defValue;
        }
    }

    public String getVgcVersion() {
        return VgcUtils.VGC_VERSION;
    }

    public boolean isVgcActivated() {
        return VgcUtils.VGC_SUPPORT;
    }

    public String getString(String name, String defaultStr) {
        String value = (String) getValueFromMap(this.mVgcConfig, name, defaultStr, false);
        return specialHandle(name, value instanceof String ? value : defaultStr);
    }

    public boolean getBool(String name, boolean defaultBool) {
        Object value = getValueFromMap(this.mVgcConfig, name, Boolean.valueOf(defaultBool), false);
        return value instanceof Boolean ? ((Boolean) value).booleanValue() : defaultBool;
    }

    public int getInt(String name, int defaultValue) {
        Object value = getValueFromMap(this.mVgcConfig, name, Integer.valueOf(defaultValue), false);
        return value instanceof Integer ? ((Integer) value).intValue() : defaultValue;
    }

    public List<String> getStringList(String name, List<String> defaultList) {
        Object value = getValueFromMap(this.mVgcConfig, name, defaultList, false);
        return value instanceof List ? new ArrayList((List) value) : defaultList;
    }

    public ContentValues getContentValues(String name, ContentValues mContentValues) {
        Object value = getValueFromMap(this.mVgcConfig, name, mContentValues, false);
        return value instanceof ContentValues ? new ContentValues((ContentValues) value) : mContentValues;
    }

    public String getFile(String name, String defaultStr) throws IOException {
        String relativePath = (String) getValueFromMap(this.mVgcConfig, name, "", true);
        if (!TextUtils.isEmpty(relativePath)) {
            for (int i = this.mAllConfigDirArray.size() - 1; i >= 0; i--) {
                String fixedDir = getFixedDir(this.mAllConfigDirArray.get(i));
                ArrayList<String> affinityDirs = getAffinityDirs(fixedDir);
                for (int j = affinityDirs.size() - 1; j >= 0; j--) {
                    File file = new File(affinityDirs.get(j), relativePath);
                    if (VgcUtils.DEBUG) {
                        VSlog.i("VGC", "getFile checking " + file.getPath());
                    }
                    if (file.exists()) {
                        return file.getPath();
                    }
                }
            }
        }
        return defaultStr;
    }

    public List<String> getFileList(String name, List<String> defaultList) throws IOException {
        ArrayList<String> list = new ArrayList<>();
        String relativePath = (String) getValueFromMap(this.mVgcConfig, name, "", true);
        if (!TextUtils.isEmpty(relativePath)) {
            for (int i = this.mAllConfigDirArray.size() - 1; i >= 0; i--) {
                String fixedDir = getFixedDir(this.mAllConfigDirArray.get(i));
                ArrayList<String> affinityDirs = getAffinityDirs(fixedDir);
                for (int j = affinityDirs.size() - 1; j >= 0; j--) {
                    File file = new File(affinityDirs.get(j), relativePath);
                    if (VgcUtils.DEBUG) {
                        VSlog.i("VGC", "getFileList checking " + file.getPath());
                    }
                    if (file.exists()) {
                        list.add(file.getPath());
                    }
                }
            }
        }
        if (list.isEmpty()) {
            return defaultList;
        }
        return filterVivoFileList(list);
    }

    public List<String> filterVivoFileList(List<String> originList) {
        String realProjectPath;
        String realVivoPath;
        String realProjectRegionPath;
        String realRegionPath;
        String realProjectCarrierPath;
        String realCarrierPath;
        if (originList != null && originList.size() > 1) {
            int vivoIndex = 0;
            int regionIndex = 0;
            boolean projectExit = false;
            boolean cotaActivated = SystemProperties.getBoolean("sys.cota_vgc.mount", false);
            boolean vivoExit = false;
            boolean projectRegionExit = false;
            boolean regionExit = false;
            boolean projectCarrierExit = false;
            boolean carrierExit = false;
            if (cotaActivated) {
                StringBuilder sb = new StringBuilder();
                String realProjectPath2 = VgcUtils.COTA_DIR;
                realProjectPath = sb.append(realProjectPath2).append(VgcUtils.projectPath).toString();
                realVivoPath = VgcUtils.COTA_DIR + VgcUtils.vivoPath;
                realProjectRegionPath = VgcUtils.COTA_DIR + VgcUtils.projectRegionPath;
                realRegionPath = VgcUtils.COTA_DIR + VgcUtils.regionPath;
                realProjectCarrierPath = VgcUtils.COTA_DIR + VgcUtils.projectCarrierPath;
                realCarrierPath = VgcUtils.COTA_DIR + VgcUtils.carrierPath;
            } else {
                realProjectPath = VgcUtils.VGC_DIR + VgcUtils.projectPath;
                realVivoPath = VgcUtils.VGC_DIR + VgcUtils.vivoPath;
                realProjectRegionPath = VgcUtils.VGC_DIR + VgcUtils.projectRegionPath;
                realRegionPath = VgcUtils.VGC_DIR + VgcUtils.regionPath;
                realProjectCarrierPath = VgcUtils.VGC_DIR + VgcUtils.projectCarrierPath;
                realCarrierPath = VgcUtils.VGC_DIR + VgcUtils.carrierPath;
            }
            int carrierIndex = 0;
            for (int i = originList.size() - 1; i >= 0; i--) {
                if (originList.get(i).toString().contains(realProjectPath)) {
                    projectExit = true;
                } else if (originList.get(i).toString().contains(realVivoPath)) {
                    vivoExit = true;
                    vivoIndex = i;
                } else if (originList.get(i).toString().contains(realProjectRegionPath)) {
                    projectRegionExit = true;
                } else if (originList.get(i).toString().contains(realRegionPath)) {
                    regionExit = true;
                    regionIndex = i;
                } else if (originList.get(i).toString().contains(realProjectCarrierPath)) {
                    projectCarrierExit = true;
                } else if (originList.get(i).toString().contains(realCarrierPath)) {
                    carrierIndex = i;
                    carrierExit = true;
                }
            }
            if (projectExit && vivoExit) {
                originList.remove(vivoIndex);
            }
            if (projectRegionExit && regionExit) {
                originList.remove(regionIndex);
            }
            if (projectCarrierExit && carrierExit) {
                originList.remove(carrierIndex);
            }
        }
        return originList;
    }

    public String getFileBySlotId(String name, int slotId, String defFilePath) throws IOException {
        if (!SubscriptionManager.isValidSlotIndex(slotId) || this.mMapkeyStateList[slotId] == 0) {
            return getFile(name, defFilePath);
        }
        String relativePath = (String) getValueFromMap(this.mVgcConfig, name, "", true);
        if (!TextUtils.isEmpty(relativePath)) {
            Iterator<String> it = this.mCarrierConfigDirArray.iterator();
            while (it.hasNext()) {
                String dir = it.next();
                String fixedDir = dir + "/" + this.mMapkeyList[slotId];
                ArrayList<String> affinityDirs = getAffinityDirs(fixedDir);
                for (int j = affinityDirs.size() - 1; j >= 0; j--) {
                    File file = new File(affinityDirs.get(j), relativePath);
                    if (VgcUtils.DEBUG) {
                        VSlog.i("VGC", "getFileBySlotId mapkey checking " + file.getPath());
                    }
                    if (file.exists()) {
                        return file.getPath();
                    }
                }
            }
            Iterator<String> it2 = this.mAllConfigDirArray.iterator();
            while (it2.hasNext()) {
                String dir2 = it2.next();
                String fixedDir2 = getFixedDir(dir2);
                ArrayList<String> affinityDirs2 = getAffinityDirs(fixedDir2);
                for (int j2 = affinityDirs2.size() - 1; j2 >= 0; j2--) {
                    File file2 = new File(affinityDirs2.get(j2), relativePath);
                    if (VgcUtils.DEBUG) {
                        VSlog.i("VGC", "getFileBySlotId checking " + file2.getPath());
                    }
                    if (file2.exists()) {
                        return file2.getPath();
                    }
                }
            }
        }
        return defFilePath;
    }

    public String getFileBySubId(String name, int subId, String defFilePath) {
        return getFileBySlotId(name, SubscriptionManager.getSlotIndex(subId), defFilePath);
    }

    public List<String> getFileListBySlotId(String name, int slotId, List<String> defaultList) throws IOException {
        if (!SubscriptionManager.isValidSlotIndex(slotId) || this.mMapkeyStateList[slotId] == 0) {
            return getFileList(name, defaultList);
        }
        ArrayList<String> list = new ArrayList<>();
        String relativePath = (String) getValueFromMap(this.mVgcConfig, name, "", true);
        if (!TextUtils.isEmpty(relativePath)) {
            for (int i = this.mCarrierConfigDirArray.size() - 1; i >= 0; i--) {
                String fixedDir = this.mCarrierConfigDirArray.get(i) + "/" + this.mMapkeyList[slotId];
                ArrayList<String> affinityDirs = getAffinityDirs(fixedDir);
                for (int j = affinityDirs.size() - 1; j >= 0; j--) {
                    File file = new File(affinityDirs.get(j), relativePath);
                    if (VgcUtils.DEBUG) {
                        VSlog.i("VGC", "getFileListBySlotId mapkey checking " + file.getPath());
                    }
                    if (file.exists()) {
                        list.add(file.getPath());
                    }
                }
            }
            for (int i2 = this.mAllConfigDirArray.size() - 1; i2 >= 0; i2--) {
                String fixedDir2 = getFixedDir(this.mAllConfigDirArray.get(i2));
                ArrayList<String> affinityDirs2 = getAffinityDirs(fixedDir2);
                for (int j2 = affinityDirs2.size() - 1; j2 >= 0; j2--) {
                    File file2 = new File(affinityDirs2.get(j2), relativePath);
                    if (VgcUtils.DEBUG) {
                        VSlog.i("VGC", "getFileListBySlotId checking " + file2.getPath());
                    }
                    if (!file2.getPath().contains(this.mMapkeyList[slotId]) && file2.exists() && !list.contains(file2.getPath())) {
                        list.add(file2.getPath());
                    }
                }
            }
        }
        if (list.isEmpty()) {
            return defaultList;
        }
        return filterVivoFileList(list);
    }

    public List<String> getFileListBySubId(String name, int subId, List<String> defaultList) {
        return getFileListBySlotId(name, SubscriptionManager.getSlotIndex(subId), defaultList);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:11:0x001f  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private java.lang.String specialHandle(java.lang.String r4, java.lang.String r5) {
        /*
            r3 = this;
            r0 = r5
            int r1 = r4.hashCode()
            switch(r1) {
                case -2105574834: goto L14;
                case -1562644275: goto L9;
                default: goto L8;
            }
        L8:
            goto L1f
        L9:
            java.lang.String r1 = "setupwizard_default_language"
            boolean r1 = r4.equals(r1)
            if (r1 == 0) goto L8
            r1 = 0
            goto L20
        L14:
            java.lang.String r1 = "settings_default_region"
            boolean r1 = r4.equals(r1)
            if (r1 == 0) goto L8
            r1 = 1
            goto L20
        L1f:
            r1 = -1
        L20:
            switch(r1) {
                case 0: goto L29;
                case 1: goto L24;
                default: goto L23;
            }
        L23:
            return r5
        L24:
            java.lang.String r0 = r3.settingsDefaultRegion(r5)
            goto L2e
        L29:
            java.lang.String r0 = r3.setupwizardDefaultLanguage(r5)
        L2e:
            boolean r1 = com.vivo.services.vgc.VgcUtils.DEBUG
            if (r1 == 0) goto L5f
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r2 = "specialHandle name="
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.StringBuilder r1 = r1.append(r4)
            java.lang.String r2 = ", return="
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.StringBuilder r1 = r1.append(r0)
            java.lang.String r2 = ", defaultStr="
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.StringBuilder r1 = r1.append(r5)
            java.lang.String r1 = r1.toString()
            java.lang.String r2 = "VGC"
            vivo.util.VSlog.i(r2, r1)
        L5f:
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vgc.VivoVgcService.specialHandle(java.lang.String, java.lang.String):java.lang.String");
    }

    private String setupwizardDefaultLanguage(String defLanguage) {
        String str;
        boolean userSetupCompleted = Settings.Secure.getInt(this.mContext.getContentResolver(), "user_setup_complete", 0) == 1;
        if (userSetupCompleted) {
            return defLanguage;
        }
        String isoLanguage = defLanguage;
        String iccid = CbsUtils.getDiscern();
        String isoCountry = SystemProperties.get("gsm.sim.operator.iso-country", SystemProperties.get("gsm.operator.iso-country", (String) null));
        if (isoCountry != null && isoCountry.length() >= 2 && getBool("VGC_enable_iso_country_language", false)) {
            int substringBeginIndex = isoCountry.startsWith(VivoWmsFoldUiUtil.COMMA_SEPARATOR) ? 1 : 0;
            isoCountry = isoCountry.substring(substringBeginIndex, substringBeginIndex + 2);
            ULocale likelyLocale = ULocale.addLikelySubtags(new ULocale("und", isoCountry));
            isoLanguage = likelyLocale.getLanguage() + "_" + isoCountry.toUpperCase();
        }
        String iccidLanguage = isoLanguage;
        ContentValues languageMap = getContentValues("VGC_iccid_language_map", null);
        if (languageMap != null && iccid != null && !iccid.trim().isEmpty() && iccid.length() >= 5) {
            String lang1 = languageMap.getAsString(iccid.substring(2, 3));
            String lang2 = languageMap.getAsString(iccid.substring(2, 4));
            String lang3 = languageMap.getAsString(iccid.substring(2, 5));
            if (lang2 != null) {
                str = lang2;
            } else {
                str = lang3 != null ? lang3 : lang1;
            }
            iccidLanguage = str;
        }
        if (VgcUtils.DEBUG) {
            VSlog.i("VGC", "isoCountry=" + isoCountry + ", isoLanguage=" + isoLanguage + ", defaultStr=" + defLanguage);
        }
        return iccidLanguage != null ? iccidLanguage : isoLanguage;
    }

    private String settingsDefaultRegion(String defRegion) {
        String str;
        String strLocal;
        String iccidCountry;
        boolean userSetupCompleted = Settings.Secure.getInt(this.mContext.getContentResolver(), "user_setup_complete", 0) == 1;
        if (userSetupCompleted) {
            return defRegion;
        }
        String region = defRegion;
        if (getBool("VGC_enable_iso_country_region", false) && (region = SystemProperties.get("gsm.sim.operator.iso-country", SystemProperties.get("gsm.operator.iso-country", defRegion))) != null && !region.trim().isEmpty() && region.length() >= 2) {
            int substringBeginIndex = region.startsWith(VivoWmsFoldUiUtil.COMMA_SEPARATOR) ? 1 : 0;
            region = region.toUpperCase().substring(substringBeginIndex, substringBeginIndex + 2);
        }
        String iccid = CbsUtils.getDiscern();
        ContentValues languageMap = getContentValues("VGC_iccid_language_map", null);
        List<String> regionMap = getStringList("vgc_region_limit_list", null);
        ContentValues regionAlisMap = getContentValues("VGC_iso_country_alias_setupwizard_map", null);
        if (languageMap != null && iccid != null && !iccid.trim().isEmpty() && iccid.length() >= 5) {
            String region1 = languageMap.getAsString(iccid.substring(2, 3));
            String region2 = languageMap.getAsString(iccid.substring(2, 4));
            String region3 = languageMap.getAsString(iccid.substring(2, 5));
            if (region2 != null) {
                str = region2;
            } else {
                str = region3 != null ? region3 : region1;
            }
            String strLocal2 = str;
            if (VgcUtils.DEBUG) {
                strLocal = strLocal2;
                VSlog.i("VGC", "strLocal=" + strLocal);
            } else {
                strLocal = strLocal2;
            }
            if (strLocal != null) {
                String[] temp = strLocal.split("_");
                if (temp.length >= 2) {
                    iccidCountry = temp[1];
                } else {
                    ULocale likelyLocale = ULocale.addLikelySubtags(new ULocale(strLocal, "und"));
                    iccidCountry = likelyLocale.getCountry().toUpperCase();
                }
                region = iccidCountry;
            }
        }
        String vivoCountryCode = region;
        if (regionAlisMap != null && regionAlisMap.containsKey(region)) {
            vivoCountryCode = regionAlisMap.getAsString(region);
        }
        if (VgcUtils.DEBUG) {
            String isoCountry = SystemProperties.get("gsm.sim.operator.iso-country", SystemProperties.get("gsm.operator.iso-country", defRegion));
            VSlog.i("VGC", "isoCountry=" + isoCountry + ", region=" + region + ", defRegion=" + defRegion);
        }
        return (regionMap == null || !regionMap.contains(vivoCountryCode)) ? defRegion : vivoCountryCode;
    }

    private boolean isDebugMode() {
        return SystemProperties.getBoolean("sys.vusbd.root", false) || Build.IS_DEBUGGABLE;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:54:0x0134  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    protected void dump(java.io.FileDescriptor r23, java.io.PrintWriter r24, java.lang.String[] r25) throws org.xmlpull.v1.XmlPullParserException, java.lang.NumberFormatException, java.io.IOException {
        /*
            Method dump skipped, instructions count: 1658
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vgc.VivoVgcService.dump(java.io.FileDescriptor, java.io.PrintWriter, java.lang.String[]):void");
    }

    /* JADX WARN: Code restructure failed: missing block: B:33:0x00d0, code lost:
    
        if (r3 <= (r15.length - 2)) goto L36;
     */
    /* JADX WARN: Code restructure failed: missing block: B:34:0x00d2, code lost:
    
        r14.println("Incorrect parameter, use -h for help");
     */
    /* JADX WARN: Code restructure failed: missing block: B:35:0x00d7, code lost:
    
        return;
     */
    /* JADX WARN: Code restructure failed: missing block: B:36:0x00d8, code lost:
    
        r4 = r3 + 1;
        r1 = r15[r3];
     */
    /* JADX WARN: Code restructure failed: missing block: B:37:0x00de, code lost:
    
        if (r4 >= (r15.length - 1)) goto L52;
     */
    /* JADX WARN: Code restructure failed: missing block: B:38:0x00e0, code lost:
    
        r3 = new android.content.ContentValues();
        r8 = new java.util.ArrayList();
        r9 = true;
     */
    /* JADX WARN: Code restructure failed: missing block: B:40:0x00ec, code lost:
    
        if (r4 >= r15.length) goto L86;
     */
    /* JADX WARN: Code restructure failed: missing block: B:41:0x00ee, code lost:
    
        r8.add(r15[r4]);
     */
    /* JADX WARN: Code restructure failed: missing block: B:42:0x00f3, code lost:
    
        if (r9 == false) goto L88;
     */
    /* JADX WARN: Code restructure failed: missing block: B:44:0x00fd, code lost:
    
        if (r15[r4].contains("=") == false) goto L46;
     */
    /* JADX WARN: Code restructure failed: missing block: B:45:0x00ff, code lost:
    
        r10 = r15[r4].split("=");
        r3.put(r10[0], r10[1]);
     */
    /* JADX WARN: Code restructure failed: missing block: B:46:0x010d, code lost:
    
        r9 = false;
        r3.clear();
     */
    /* JADX WARN: Code restructure failed: missing block: B:47:0x0111, code lost:
    
        r4 = r4 + 1;
     */
    /* JADX WARN: Code restructure failed: missing block: B:48:0x0114, code lost:
    
        if (r9 == false) goto L50;
     */
    /* JADX WARN: Code restructure failed: missing block: B:49:0x0116, code lost:
    
        r2 = r3;
     */
    /* JADX WARN: Code restructure failed: missing block: B:50:0x0118, code lost:
    
        r2 = r8;
     */
    /* JADX WARN: Code restructure failed: missing block: B:53:0x012b, code lost:
    
        if (java.util.regex.Pattern.compile("true|false", 2).matcher(r15[r4]).matches() == false) goto L55;
     */
    /* JADX WARN: Code restructure failed: missing block: B:54:0x012d, code lost:
    
        r2 = java.lang.Boolean.valueOf(r15[r4]);
     */
    /* JADX WARN: Code restructure failed: missing block: B:56:0x0144, code lost:
    
        if (java.util.regex.Pattern.compile("^[-\\+]?[\\d]*$").matcher(r15[r4]).matches() == false) goto L58;
     */
    /* JADX WARN: Code restructure failed: missing block: B:57:0x0146, code lost:
    
        r2 = java.lang.Integer.valueOf(r15[r4]);
     */
    /* JADX WARN: Code restructure failed: missing block: B:58:0x014d, code lost:
    
        r2 = r15[r4];
     */
    /* JADX WARN: Code restructure failed: missing block: B:60:0x0151, code lost:
    
        if (r13.mDebugVgcConfig != null) goto L62;
     */
    /* JADX WARN: Code restructure failed: missing block: B:61:0x0153, code lost:
    
        r13.mDebugVgcConfig = new android.util.ArrayMap();
     */
    /* JADX WARN: Code restructure failed: missing block: B:63:0x015c, code lost:
    
        if (r13.mDebugSlot0Config != null) goto L65;
     */
    /* JADX WARN: Code restructure failed: missing block: B:64:0x015e, code lost:
    
        r13.mDebugSlot0Config = new android.util.ArrayMap();
     */
    /* JADX WARN: Code restructure failed: missing block: B:66:0x0167, code lost:
    
        if (r13.mDebugSlot1Config != null) goto L68;
     */
    /* JADX WARN: Code restructure failed: missing block: B:67:0x0169, code lost:
    
        r13.mDebugSlot1Config = new android.util.ArrayMap();
     */
    /* JADX WARN: Code restructure failed: missing block: B:68:0x0170, code lost:
    
        if ((-1) != r0) goto L70;
     */
    /* JADX WARN: Code restructure failed: missing block: B:69:0x0172, code lost:
    
        r13.mDebugVgcConfig.put(r1, r2);
        r13.mVgcConfig.putAll(r13.mDebugVgcConfig);
     */
    /* JADX WARN: Code restructure failed: missing block: B:70:0x017f, code lost:
    
        if (r0 != 0) goto L72;
     */
    /* JADX WARN: Code restructure failed: missing block: B:71:0x0181, code lost:
    
        r13.mDebugSlot0Config.put(r1, r2);
        r13.mSlot0Config.putAll(r13.mDebugSlot0Config);
     */
    /* JADX WARN: Code restructure failed: missing block: B:72:0x018e, code lost:
    
        r13.mDebugSlot1Config.put(r1, r2);
        r13.mSlot1Config.putAll(r13.mDebugSlot1Config);
     */
    /* JADX WARN: Code restructure failed: missing block: B:73:0x019a, code lost:
    
        r13.mAllConfigDirArray.add("/data/vgc/");
     */
    /* JADX WARN: Code restructure failed: missing block: B:74:0x01a1, code lost:
    
        return;
     */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r2v2, types: [java.lang.Integer] */
    /* JADX WARN: Type inference failed for: r2v3, types: [java.lang.Boolean] */
    /* JADX WARN: Type inference failed for: r3v27, types: [android.content.ContentValues] */
    /* JADX WARN: Type inference failed for: r8v1, types: [java.util.ArrayList] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void updateVgcResForDebug(java.io.PrintWriter r14, java.lang.String[] r15) throws java.lang.NumberFormatException {
        /*
            Method dump skipped, instructions count: 436
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vgc.VivoVgcService.updateVgcResForDebug(java.io.PrintWriter, java.lang.String[]):void");
    }

    private void reloadAllConfig() throws XmlPullParserException {
        this.mVgcConfig.clear();
        this.mSlot0Config.clear();
        this.mSlot1Config.clear();
        this.mAllConfigDirArray.clear();
        this.mFileConfigDirArray.clear();
        this.mCarrierConfigDirArray.clear();
        initConfigDirArray();
        loadConfig();
        int simCount = TelephonyManager.getDefault().getSimCount();
        int i = 0;
        while (i < simCount) {
            if (this.mMapkeyStateList[i] == 1) {
                Map config = i == 0 ? this.mSlot0Config : this.mSlot1Config;
                loadCarrierConfig(config, this.mMapkeyList[i]);
            }
            i++;
        }
    }
}
