package com.android.server.wm;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.FileObserver;
import android.os.Handler;
import android.os.SystemProperties;
import android.util.ArrayMap;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.notification.NotificationBadBehaviorManager;
import com.android.server.policy.VivoRatioControllerUtilsImpl;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoWindowPolicyControllerImpl implements IVivoWindowPolicyController {
    private Context mContext;
    private FileObserver mFileObserver;
    private VivoRatioControllerUtilsImpl mVivoRatioControllerUtils;
    private static ArrayMap<String, String> sNavPolicyList = new ArrayMap<>();
    private static ArrayMap<String, String> sNavFixColorList = new ArrayMap<>();
    private static ArrayMap<String, String> sNavPolicyListV2 = new ArrayMap<>();
    private static ArrayMap<String, String> sAlienScreenPolicyList = new ArrayMap<>();
    private static ArrayMap<String, String> sPaddingPolicyList = new ArrayMap<>();
    private static ArrayMap<String, String> sInternalFlagList = new ArrayMap<>();
    private static ArrayMap<String, String> sHomeIndicatorList = new ArrayMap<>();
    private static ArrayMap<String, String> sVivoRotateList = new ArrayMap<>();
    private static boolean sEnableNavImmerse = false;
    private static boolean sDisableVivoIndepentRotation = false;
    private static VivoWindowPolicyControllerImpl sInstance = null;
    private final String TAG = "VivoWindowPolicyControllerImpl";
    private boolean isSecureSurpport = false;
    private boolean overSeaProduct = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private Handler mIoHandler = new Handler();
    private final boolean DBG = SystemProperties.getBoolean("persist.vivopolicy.debug", false);
    public String defaultAlienScreenPolicy = "NOTKEEPFULL";
    private Runnable retriveFileRunnable = new Runnable() { // from class: com.android.server.wm.VivoWindowPolicyControllerImpl.1
        @Override // java.lang.Runnable
        public void run() {
            if (VivoWindowPolicyControllerImpl.this.DBG) {
                VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:retriveFileRunnable!");
            }
            File serverFile = new File("/data/bbkcore/vivo_window_policy.xml");
            VivoWindowPolicyControllerImpl.this.readXmlFileFromUnifiedConfig("WindowPolicy", "1", "1.0", "WindowPolicy", serverFile);
        }
    };
    private Runnable reObserverListRunnable = new Runnable() { // from class: com.android.server.wm.VivoWindowPolicyControllerImpl.2
        @Override // java.lang.Runnable
        public void run() throws Throwable {
            if (VivoWindowPolicyControllerImpl.this.DBG) {
                VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:reObserverListRunnable ");
            }
            VivoWindowPolicyControllerImpl.this.decryptAndReadList("/data/bbkcore/vivo_window_policy.xml");
            VivoWindowPolicyControllerImpl.this.observeFile();
        }
    };

    public VivoWindowPolicyControllerImpl(Context context) {
        this.mContext = null;
        this.mContext = context;
    }

    public static synchronized VivoWindowPolicyControllerImpl getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new VivoWindowPolicyControllerImpl(context);
        }
        return sInstance;
    }

    public void init() throws Throwable {
        if (this.DBG) {
            VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:init");
        }
        checkSecureConfig();
        sNavPolicyList.clear();
        sNavFixColorList.clear();
        sNavPolicyListV2.clear();
        sAlienScreenPolicyList.clear();
        sPaddingPolicyList.clear();
        sInternalFlagList.clear();
        sHomeIndicatorList.clear();
        sVivoRotateList.clear();
        boolean defaultRes = false;
        boolean backupRes = decryptAndReadList("/data/bbkcore/vivo_window_policy.xml");
        int versionForBackupRes = getVersion("/data/bbkcore/vivo_window_policy.xml");
        int versionForDefaultRes = getVersion("/system/etc/vivo_window_policy.xml");
        VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:versionForBackupRes=" + versionForBackupRes + " versionForDefaultRes=" + versionForDefaultRes);
        if (!backupRes || versionForBackupRes < versionForDefaultRes) {
            defaultRes = decryptAndReadList("/system/etc/vivo_window_policy.xml");
        }
        if (this.isSecureSurpport) {
            if (this.DBG) {
                VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:try to retrive from UCS on Boot");
            }
            this.mIoHandler.removeCallbacks(this.retriveFileRunnable);
            postRetriveFile();
        }
        if (this.DBG) {
            VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:defaultRes=" + defaultRes + " backupRes=" + backupRes);
        }
        observeFile();
        this.mVivoRatioControllerUtils = VivoRatioControllerUtilsImpl.getInstance();
    }

    public void postRetriveFile() {
        this.mIoHandler.postDelayed(this.retriveFileRunnable, 10000L);
    }

    private void checkSecureConfig() {
        String ucSecure = SystemProperties.get("persist.vivo.unifiedconfig.sec", LcmProperty.DEFAULT_SYS_LOG_CTRL);
        if (this.DBG) {
            VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:checkSecureConfig ucSecure=" + ucSecure);
        }
        if (ucSecure != null && !"".equals(ucSecure) && ucSecure.equals("yes")) {
            this.isSecureSurpport = true;
        }
    }

    /*  JADX ERROR: Types fix failed
        java.lang.NullPointerException: Cannot invoke "jadx.core.dex.instructions.args.InsnArg.getType()" because "changeArg" is null
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.moveListener(TypeUpdate.java:439)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.runListeners(TypeUpdate.java:232)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.requestUpdate(TypeUpdate.java:212)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.updateTypeForSsaVar(TypeUpdate.java:183)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.updateTypeChecked(TypeUpdate.java:112)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.apply(TypeUpdate.java:83)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.apply(TypeUpdate.java:56)
        	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.tryPossibleTypes(FixTypesVisitor.java:183)
        	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.deduceType(FixTypesVisitor.java:242)
        	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.tryDeduceTypes(FixTypesVisitor.java:221)
        	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.visit(FixTypesVisitor.java:91)
        */
    /* JADX WARN: Failed to apply debug info
    java.lang.NullPointerException: Cannot invoke "jadx.core.dex.instructions.args.InsnArg.getType()" because "changeArg" is null
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.moveListener(TypeUpdate.java:439)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.runListeners(TypeUpdate.java:232)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.requestUpdate(TypeUpdate.java:212)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.updateTypeForSsaVar(TypeUpdate.java:183)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.updateTypeChecked(TypeUpdate.java:112)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.apply(TypeUpdate.java:83)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.applyWithWiderIgnoreUnknown(TypeUpdate.java:74)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.applyDebugInfo(DebugInfoApplyVisitor.java:137)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.applyDebugInfo(DebugInfoApplyVisitor.java:133)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.searchAndApplyVarDebugInfo(DebugInfoApplyVisitor.java:75)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.lambda$applyDebugInfo$0(DebugInfoApplyVisitor.java:68)
    	at java.base/java.util.ArrayList.forEach(ArrayList.java:1511)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.applyDebugInfo(DebugInfoApplyVisitor.java:68)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.visit(DebugInfoApplyVisitor.java:55)
     */
    /* JADX WARN: Not initialized variable reg: 19, insn: 0x04b8: MOVE (r6 I:??[int, float, boolean, short, byte, char, OBJECT, ARRAY]) = (r19 I:??[int, float, boolean, short, byte, char, OBJECT, ARRAY] A[D('success' boolean)]), block:B:245:0x04b7 */
    private boolean readXmlFile(java.io.InputStream r26) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 1218
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoWindowPolicyControllerImpl.readXmlFile(java.io.InputStream):boolean");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readXmlFileFromUnifiedConfig(String module, String type, String version, String identifier, File file) {
        Cursor cursor;
        ContentResolver resolver = this.mContext.getContentResolver();
        String[] selectionArgs = {module, type, version, identifier};
        Cursor cursor2 = null;
        byte[] filecontent = null;
        try {
            try {
                cursor = resolver.query(Uri.parse(NotificationBadBehaviorManager.CONFIGSYSTEM_URI), null, null, selectionArgs, null);
                if (cursor != null) {
                    cursor.moveToFirst();
                    if (cursor.getCount() > 0) {
                        while (!cursor.isAfterLast()) {
                            filecontent = cursor.getBlob(cursor.getColumnIndex("filecontent"));
                            cursor.moveToNext();
                            if (this.DBG) {
                                VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:content = " + new String(filecontent));
                            }
                        }
                    } else if (this.DBG) {
                        VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:no data!");
                    }
                }
            } catch (Exception e) {
                VSlog.e("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:open database error! " + e.fillInStackTrace());
                if (0 != 0) {
                    cursor2.close();
                }
            }
            if (cursor != null) {
                cursor.close();
            }
            if (filecontent != null) {
                String result = new String(filecontent);
                writeByBufferedWriter(result, file);
            }
        } catch (Throwable th) {
            if (0 == 0) {
                throw th;
            }
            try {
                cursor2.close();
                throw th;
            } catch (Exception e2) {
                throw th;
            }
        }
    }

    /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:21:0x0053
        	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
        	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
        */
    private void writeByBufferedWriter(java.lang.String r7, java.io.File r8) {
        /*
            r6 = this;
            if (r7 != 0) goto L3
            return
        L3:
            android.util.ArrayMap<java.lang.String, java.lang.String> r0 = com.android.server.wm.VivoWindowPolicyControllerImpl.sNavPolicyList
            monitor-enter(r0)
            r1 = 0
            boolean r2 = r8.exists()     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
            if (r2 == 0) goto L16
            boolean r2 = r8.isFile()     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
            if (r2 == 0) goto L16
            r8.delete()     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
        L16:
            boolean r2 = r6.DBG     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
            if (r2 == 0) goto L21
            java.lang.String r2 = "VivoWindowPolicyControllerImpl"
            java.lang.String r3 = "DEBUG_WINDOWPOLICY:writeByBufferedWriter createNewFile"
            vivo.util.VSlog.d(r2, r3)     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
        L21:
            r8.createNewFile()     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
            java.io.BufferedWriter r2 = new java.io.BufferedWriter     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
            java.io.FileWriter r3 = new java.io.FileWriter     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
            r3.<init>(r8)     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
            r2.<init>(r3)     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
            r1 = r2
            r1.write(r7)     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
            boolean r2 = r6.DBG     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
            if (r2 == 0) goto L4e
            java.lang.String r2 = "VivoWindowPolicyControllerImpl"
            java.lang.StringBuilder r3 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
            r3.<init>()     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
            java.lang.String r4 = "DEBUG_WINDOWPOLICY:writeByBufferedWriter: "
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
            java.lang.StringBuilder r3 = r3.append(r7)     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
            java.lang.String r3 = r3.toString()     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
            vivo.util.VSlog.d(r2, r3)     // Catch: java.lang.Throwable -> L55 java.lang.Exception -> L57
        L4e:
            r1.close()     // Catch: java.lang.Exception -> L53 java.lang.Throwable -> L8a
            goto L7d
        L53:
            r2 = move-exception
            goto L7d
        L55:
            r2 = move-exception
            goto L80
        L57:
            r2 = move-exception
            boolean r3 = r6.DBG     // Catch: java.lang.Throwable -> L55
            if (r3 == 0) goto L78
            java.lang.String r3 = "VivoWindowPolicyControllerImpl"
            java.lang.StringBuilder r4 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L55
            r4.<init>()     // Catch: java.lang.Throwable -> L55
            java.lang.String r5 = "DEBUG_WINDOWPOLICY:Buffered write failed! "
            java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> L55
            java.lang.Throwable r5 = r2.fillInStackTrace()     // Catch: java.lang.Throwable -> L55
            java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> L55
            java.lang.String r4 = r4.toString()     // Catch: java.lang.Throwable -> L55
            vivo.util.VSlog.e(r3, r4)     // Catch: java.lang.Throwable -> L55
        L78:
            if (r1 == 0) goto L7e
            r1.close()     // Catch: java.lang.Exception -> L53 java.lang.Throwable -> L8a
        L7d:
        L7e:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8a
            return
        L80:
            if (r1 == 0) goto L88
            r1.close()     // Catch: java.lang.Exception -> L86 java.lang.Throwable -> L8a
        L85:
            goto L88
        L86:
            r3 = move-exception
            goto L85
        L88:
            throw r2     // Catch: java.lang.Throwable -> L8a
        L8a:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L8a
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoWindowPolicyControllerImpl.writeByBufferedWriter(java.lang.String, java.io.File):void");
    }

    private void parseAndAddContent(StringReader reader, ArrayList<String> dstList, boolean decrypt) {
        if (this.DBG) {
            VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:parseAndAddContent start");
        }
        if (dstList == null) {
            dstList = new ArrayList<>();
        } else {
            dstList.clear();
        }
        BufferedReader bufferedReader = null;
        try {
            try {
                bufferedReader = new BufferedReader(reader);
                for (String pkg = bufferedReader.readLine(); pkg != null; pkg = bufferedReader.readLine()) {
                    String decreptedPkg = pkg;
                    if (decreptedPkg != null && !dstList.contains(decreptedPkg)) {
                        dstList.add(decreptedPkg);
                    }
                }
                bufferedReader.close();
            } finally {
                if (bufferedReader != null) {
                }
            }
        } catch (Exception e) {
            if (bufferedReader != null) {
                try {
                    bufferedReader.close();
                } catch (Exception e2) {
                }
            }
        }
        if (this.DBG) {
            VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:parseAndAddContent end " + dstList);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:19:0x00b4 A[Catch: all -> 0x0112, TryCatch #0 {, blocks: (B:4:0x0004, B:6:0x0008, B:7:0x005c, B:9:0x0067, B:11:0x006b, B:12:0x0083, B:17:0x00b0, B:19:0x00b4, B:20:0x00ce, B:22:0x00d2, B:23:0x0110, B:16:0x0093), top: B:28:0x0004, inners: #1 }] */
    /* JADX WARN: Removed duplicated region for block: B:22:0x00d2 A[Catch: all -> 0x0112, TryCatch #0 {, blocks: (B:4:0x0004, B:6:0x0008, B:7:0x005c, B:9:0x0067, B:11:0x006b, B:12:0x0083, B:17:0x00b0, B:19:0x00b4, B:20:0x00ce, B:22:0x00d2, B:23:0x0110, B:16:0x0093), top: B:28:0x0004, inners: #1 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean decryptAndReadList(java.lang.String r8) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 277
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoWindowPolicyControllerImpl.decryptAndReadList(java.lang.String):boolean");
    }

    private String readByBufferedReader(File file) throws IOException {
        if (file == null || !file.exists()) {
            return null;
        }
        BufferedReader bReader = null;
        StringBuffer buffer = null;
        try {
            try {
                try {
                    bReader = new BufferedReader(new FileReader(file));
                    while (true) {
                        String line = bReader.readLine();
                        if (line == null) {
                            break;
                        }
                        if (buffer == null) {
                            buffer = new StringBuffer();
                        }
                        if (buffer != null) {
                            buffer.append(line).append("\n");
                        }
                    }
                    bReader.close();
                } catch (Throwable th) {
                    if (bReader != null) {
                        try {
                            bReader.close();
                        } catch (Exception e) {
                        }
                    }
                    throw th;
                }
            } catch (Exception e2) {
                VSlog.e("VivoWindowPolicyControllerImpl", "Buffered Reader failed! " + e2.fillInStackTrace());
                if (bReader != null) {
                    bReader.close();
                }
            }
        } catch (Exception e3) {
        }
        if (buffer != null) {
            return buffer.toString();
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void observeFile() throws IOException {
        if (this.DBG) {
            VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:observeShieldListServer set");
        }
        if (this.mFileObserver != null) {
            this.mFileObserver.stopWatching();
        }
        if (this.DBG) {
            VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:observeShieldListServer set fileToObserve:/data/bbkcore/vivo_window_policy.xml");
        }
        String str = "/data/bbkcore/vivo_window_policy.xml";
        File file = new File("/data/bbkcore/vivo_window_policy.xml");
        try {
            if (!file.exists()) {
                if (this.DBG) {
                    VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:observeShieldListServer file not exist ,create new one");
                }
                file.createNewFile();
            }
        } catch (Exception e) {
            if (this.DBG) {
                VSlog.e("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:create file error");
            }
        }
        this.mFileObserver = new FileObserver(str) { // from class: com.android.server.wm.VivoWindowPolicyControllerImpl.3
            @Override // android.os.FileObserver
            public void onEvent(int event, String path) throws Throwable {
                if (VivoWindowPolicyControllerImpl.this.DBG) {
                    VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:observeShieldListServer fired event=" + event + " path=" + path);
                }
                if (8 == event) {
                    VivoWindowPolicyControllerImpl.this.decryptAndReadList("/data/bbkcore/vivo_window_policy.xml");
                }
                if (event == 1024 || event == 512) {
                    if (VivoWindowPolicyControllerImpl.this.DBG) {
                        VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:observeShieldListServer file deleted");
                    }
                    VivoWindowPolicyControllerImpl.this.mIoHandler.removeCallbacks(VivoWindowPolicyControllerImpl.this.reObserverListRunnable);
                    VivoWindowPolicyControllerImpl.this.mIoHandler.postDelayed(VivoWindowPolicyControllerImpl.this.reObserverListRunnable, VivoNetEvolve.RETRY_INTERVAL_UNIT);
                }
            }
        };
        this.mFileObserver.startWatching();
    }

    public String getPolicyAlienScreen(String pkg) {
        String res = sAlienScreenPolicyList.get(pkg);
        String tempRes = this.mVivoRatioControllerUtils.getAlienScreenRatioPolicyForPackage(pkg);
        if (tempRes != null && !tempRes.equals("")) {
            res = tempRes;
        }
        return res != null ? res : "";
    }

    public String getPolicyPaddingColor(String pkg) {
        String res = sPaddingPolicyList.get(pkg);
        return res != null ? res : "";
    }

    public String getPolicyNavColor(String pkg) {
        String res = sNavPolicyList.get(pkg);
        return res != null ? res : "";
    }

    public String getFixNavColor(String pkg) {
        String res = sNavFixColorList.get(pkg);
        return res != null ? res : "";
    }

    public String getPolicyNavColorV2(String pkg, boolean enableRegularExpressions) {
        String res = sNavPolicyListV2.get(pkg);
        if (res == null && enableRegularExpressions) {
            Iterator<String> it = sNavPolicyListV2.keySet().iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                String packageName = it.next();
                if (pkg.contains(packageName.substring(0, packageName.length() - 1)) && packageName.contains("*")) {
                    res = sNavPolicyListV2.get(packageName);
                    break;
                }
            }
        }
        return res != null ? res : "";
    }

    public String getInternalFlag(String pkg) {
        String res = sInternalFlagList.get(pkg);
        return res != null ? res : "";
    }

    public String getPolicyHomeIndicator(String pkg) {
        String res = sHomeIndicatorList.get(pkg);
        return res != null ? res : "";
    }

    public boolean getDisableVivoIndependentRotation() {
        return sDisableVivoIndepentRotation;
    }

    public int getVivoRotatePolicy(String name) {
        String support = sVivoRotateList.get(name);
        try {
            return Integer.parseInt(support);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public String getDefaultAlienScreenPolicy() {
        return this.defaultAlienScreenPolicy;
    }

    private int getVersion(String srcPath) {
        try {
            File file = new File(srcPath);
            String result = readByBufferedReader(file);
            if (result == null) {
                return -1;
            }
            int res = readVersionXmlFile(new ByteArrayInputStream(result.getBytes()));
            return res;
        } catch (Exception e) {
            if (this.DBG) {
                VSlog.e("VivoWindowPolicyControllerImpl", "decode data error! " + e.fillInStackTrace());
                return -1;
            }
            return -1;
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:12:0x0041, code lost:
    
        r5 = r1.next();
        r5 = r1.getText();
     */
    /* JADX WARN: Code restructure failed: missing block: B:13:0x004c, code lost:
    
        if (r8.DBG == false) goto L15;
     */
    /* JADX WARN: Code restructure failed: missing block: B:14:0x004e, code lost:
    
        vivo.util.VSlog.d("VivoWindowPolicyControllerImpl", "DEBUG_WINDOWPOLICY:readVersionXmlFile version = " + r5);
     */
    /* JADX WARN: Code restructure failed: missing block: B:15:0x0064, code lost:
    
        if (r5 == null) goto L19;
     */
    /* JADX WARN: Code restructure failed: missing block: B:16:0x0066, code lost:
    
        r2 = java.lang.Integer.parseInt(r5);
        r0 = r2;
     */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r2v0, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r2v5, types: [int] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int readVersionXmlFile(java.io.InputStream r9) throws org.xmlpull.v1.XmlPullParserException, java.io.IOException {
        /*
            r8 = this;
            r0 = -1
            boolean r1 = r8.DBG
            java.lang.String r2 = "VivoWindowPolicyControllerImpl"
            if (r1 == 0) goto L1d
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r3 = "DEBUG_WINDOWPOLICY:readVersionXmlFile FROM "
            java.lang.StringBuilder r1 = r1.append(r3)
            java.lang.StringBuilder r1 = r1.append(r9)
            java.lang.String r1 = r1.toString()
            vivo.util.VSlog.d(r2, r1)
        L1d:
            org.xmlpull.v1.XmlPullParser r1 = android.util.Xml.newPullParser()     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
            r3 = 0
            r1.setInput(r9, r3)     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
            int r3 = r1.getEventType()     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
            java.lang.String r4 = r1.getName()     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
        L2d:
            r5 = 1
            if (r3 == r5) goto L72
            java.lang.String r5 = r1.getName()     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
            r4 = r5
            r5 = 2
            if (r3 != r5) goto L6c
            java.lang.String r5 = "version"
            boolean r5 = r4.equals(r5)     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
            if (r5 == 0) goto L6c
            int r5 = r1.next()     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
            r3 = r5
            java.lang.String r5 = r1.getText()     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
            boolean r6 = r8.DBG     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
            if (r6 == 0) goto L64
            java.lang.StringBuilder r6 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
            r6.<init>()     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
            java.lang.String r7 = "DEBUG_WINDOWPOLICY:readVersionXmlFile version = "
            java.lang.StringBuilder r6 = r6.append(r7)     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
            java.lang.StringBuilder r6 = r6.append(r5)     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
            java.lang.String r6 = r6.toString()     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
            vivo.util.VSlog.d(r2, r6)     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
        L64:
            if (r5 == 0) goto L72
            int r2 = java.lang.Integer.parseInt(r5)     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
            r0 = r2
            goto L72
        L6c:
            int r5 = r1.next()     // Catch: java.lang.Throwable -> L7a java.lang.NumberFormatException -> L7c java.io.IOException -> L90 org.xmlpull.v1.XmlPullParserException -> La4
            r3 = r5
            goto L2d
        L72:
            if (r9 == 0) goto Lb8
            r9.close()     // Catch: java.lang.Exception -> L78
        L77:
            goto Lb8
        L78:
            r1 = move-exception
            goto L77
        L7a:
            r1 = move-exception
            goto Lb9
        L7c:
            r1 = move-exception
            boolean r3 = r8.DBG     // Catch: java.lang.Throwable -> L7a
            if (r3 == 0) goto L87
            java.lang.String r3 = "readXmlFile NumberFormatException!"
            vivo.util.VSlog.i(r2, r3)     // Catch: java.lang.Throwable -> L7a
        L87:
            r1.printStackTrace()     // Catch: java.lang.Throwable -> L7a
            if (r9 == 0) goto Lb8
            r9.close()     // Catch: java.lang.Exception -> L78
            goto L77
        L90:
            r1 = move-exception
            boolean r3 = r8.DBG     // Catch: java.lang.Throwable -> L7a
            if (r3 == 0) goto L9b
            java.lang.String r3 = "readXmlFile IOException!"
            vivo.util.VSlog.i(r2, r3)     // Catch: java.lang.Throwable -> L7a
        L9b:
            r1.printStackTrace()     // Catch: java.lang.Throwable -> L7a
            if (r9 == 0) goto Lb8
            r9.close()     // Catch: java.lang.Exception -> L78
            goto L77
        La4:
            r1 = move-exception
            boolean r3 = r8.DBG     // Catch: java.lang.Throwable -> L7a
            if (r3 == 0) goto Laf
            java.lang.String r3 = "readXmlFile XmlPullParserException!"
            vivo.util.VSlog.i(r2, r3)     // Catch: java.lang.Throwable -> L7a
        Laf:
            r1.printStackTrace()     // Catch: java.lang.Throwable -> L7a
            if (r9 == 0) goto Lb8
            r9.close()     // Catch: java.lang.Exception -> L78
            goto L77
        Lb8:
            return r0
        Lb9:
            if (r9 == 0) goto Lc0
            r9.close()     // Catch: java.lang.Exception -> Lbf
            goto Lc0
        Lbf:
            r2 = move-exception
        Lc0:
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoWindowPolicyControllerImpl.readVersionXmlFile(java.io.InputStream):int");
    }
}
