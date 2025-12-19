package com.vivo.services.freezer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.text.TextUtils;
import com.android.server.am.frozen.policy.FrozenAppRecord;
import com.android.server.am.frozen.policy.FrozenQuicker;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.ProtocolException;
import java.net.Proxy;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FreezeAppType {
    private static final String ACTION_ABE_CATEGORY_UPDATED = "com.vivo.abe.update.appcategory";
    private static final String APP_STORE_URL = "https://az.appstore.vivo.com";
    private static final String FIRST_REQUEST = "1";
    private static final String INSTALL_REQUEST = "4";
    private static final String NOT_DATA_REQUEST = "3";
    private static final String RANDOM_REQUEST = "2";
    private static final int REQUEST_APP_TYPE = 1;
    private static final String TAG = "FreezeAppType";
    private static final String URL_EX = ".cn/third-service/appinfo";
    private boolean isRequesting;
    private Context mContext;
    private FreezeAppTypeHandler mHandler;
    public static final String PLATFORM = SystemProperties.get(ISystemPropKey.PRODUCT_PLATFORM);
    public static final String MODEL = FtBuild.getProductName();
    public static final String VERSION = SystemProperties.get(LcmProperty.VIVO_PRODUCT_VERSION, "0.0.0.0");
    public static final String ROM = FtBuild.PROP_ROM_VERSION;
    static long bootMs = System.currentTimeMillis() - SystemClock.elapsedRealtime();
    static Date date = new Date(bootMs);
    public static final SimpleDateFormat mSimpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
    public static final String BOOT_TIME = mSimpleDateFormat.format(date);
    private static final Uri URI_ABE_CATEGORY_INFO = Uri.parse("content://com.vivo.abe.configlist.provider/appcategoryinfo");
    private static final String[] PROJECTION_CATEGORY_INFO = {VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, "typeSyncId", "typeName", "secondTypeSyncId", "secondTypeName"};
    private static final String[] PROJECTION_CATEGORY_INFO_OVERSEAS = {VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, "categoryId", "categoryType", "categoryName"};
    private final Object mThreadLock = new Object();
    private final ExecutorService mExecutorService = Executors.newSingleThreadExecutor();
    private final Map<String, AppCategoryInfo> mCategoryMap = new HashMap();
    private boolean mABEMeetVersion = false;

    public static FreezeAppType getInstance() {
        return Instance.INSTANCE;
    }

    private static class Instance {
        private static final FreezeAppType INSTANCE = new FreezeAppType();

        private Instance() {
        }
    }

    public void init(Context context) {
        this.mContext = context;
        this.mHandler = new FreezeAppTypeHandler(FrozenQuicker.getLooper());
        this.mHandler.sendEmptyMessageDelayed(1, VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
        registerPackageReceiver();
        registerABECategoryReceiver();
    }

    private void registerABECategoryReceiver() {
        IntentFilter intentFilter = new IntentFilter(ACTION_ABE_CATEGORY_UPDATED);
        this.mContext.registerReceiver(new ABECategoryReceiver(), intentFilter, null, this.mHandler, 2);
    }

    private void registerPackageReceiver() {
        try {
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction("android.intent.action.PACKAGE_ADDED");
            intentFilter.addDataScheme("package");
            this.mContext.registerReceiver(new PackageReceiver(), intentFilter, 2);
        } catch (Exception e) {
            VSlog.e(TAG, "register receiver failed", e);
        }
    }

    private final class PackageReceiver extends BroadcastReceiver {
        private PackageReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            if (FreezeAppType.this.mABEMeetVersion) {
                try {
                    FreezeAppType.this.mContext.unregisterReceiver(this);
                    return;
                } catch (Exception e) {
                    return;
                }
            }
            String action = intent.getAction();
            VSlog.i(FreezeAppType.TAG, "onReceive: action = " + action);
            if ("android.intent.action.PACKAGE_ADDED".equals(action)) {
                final String pkgName = intent.getData().getSchemeSpecificPart();
                if (TextUtils.isEmpty(pkgName)) {
                    return;
                }
                List<String> pkglist = new ArrayList<String>(2) { // from class: com.vivo.services.freezer.FreezeAppType.PackageReceiver.1
                    {
                        add(pkgName);
                    }
                };
                FreezeAppType.this.getAppCategoryByPackageNames(pkglist);
            }
        }
    }

    public void notifyEasyShareState(boolean pause) {
        if (!pause) {
            VSlog.d(TAG, "notifyEasyShareState: end delay to request type");
            this.mHandler.sendEmptyMessageDelayed(1, VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getAppList() {
        PackageManager pm = this.mContext.getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(131074);
        List<String> packageNames = new ArrayList<>();
        for (ApplicationInfo app : apps) {
            if (!SystemState.isTreatAsSystemApp(app) && !packageNames.contains(app.packageName)) {
                packageNames.add(app.packageName);
            }
        }
        if (!packageNames.isEmpty()) {
            getAppCategoryByPackageNames(packageNames);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getAppCategoryByPackageNames(final List<String> packageNames) {
        this.mExecutorService.execute(new Runnable() { // from class: com.vivo.services.freezer.FreezeAppType$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$getAppCategoryByPackageNames$0(packageNames);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$getAppCategoryByPackageNames$0(List packageNames) {
        boolean abeActive;
        synchronized (this.mThreadLock) {
            this.isRequesting = true;
            try {
                abeActive = getAppCategoryByAbe(packageNames);
            } catch (Exception e) {
                VSlog.e(TAG, "failed to query app category from abe, ", e);
                abeActive = false;
            }
            if (!this.mABEMeetVersion && abeActive) {
                this.mABEMeetVersion = true;
            }
            if (!abeActive && !this.mABEMeetVersion) {
                if (SystemState.DEBUG) {
                    VSlog.e(TAG, "query from abe failed or no data, try query from app store");
                }
                getAppCategoryByAppStoreServer(packageNames);
            }
            this.isRequesting = false;
        }
    }

    private boolean getAppCategoryByAbe(List<String> packageNames) {
        String[] packageNamesArray = (String[]) packageNames.toArray(new String[0]);
        int remainSize = packageNamesArray.length;
        boolean result = false;
        int i = 0;
        while (i < packageNamesArray.length) {
            int querySize = Math.min(remainSize, 20);
            String[] queryPackageNames = (String[]) Arrays.copyOfRange(packageNamesArray, i, i + querySize);
            result |= queryAbe(queryPackageNames);
            remainSize -= querySize;
            i += querySize;
        }
        return result;
    }

    private boolean queryAbe(String[] packageNames) {
        boolean result = false;
        Cursor cursor = this.mContext.getContentResolver().query(URI_ABE_CATEGORY_INFO, SystemState.IS_OVERSEAS ? PROJECTION_CATEGORY_INFO_OVERSEAS : PROJECTION_CATEGORY_INFO, VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, packageNames, null);
        if (cursor != null) {
            try {
                if (cursor.getCount() > 0) {
                    while (cursor.moveToNext()) {
                        String packageName = cursor.getString(cursor.getColumnIndex(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME));
                        if (!TextUtils.isEmpty(packageName)) {
                            AppCategoryInfo info = new AppCategoryInfo(packageName);
                            fillInfo(info, cursor);
                            if (SystemState.DEBUG) {
                                VSlog.d(TAG, "query result: " + info);
                            }
                            synchronized (this.mCategoryMap) {
                                this.mCategoryMap.put(packageName, info);
                            }
                        }
                    }
                    result = true;
                }
            } catch (Throwable th) {
                if (cursor != null) {
                    try {
                        cursor.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        }
        if (cursor != null) {
            cursor.close();
        }
        return result;
    }

    private void fillInfo(AppCategoryInfo info, Cursor cursor) {
        if (SystemState.IS_OVERSEAS) {
            info.typeId = cursor.getInt(cursor.getColumnIndex("categoryId"));
            info.typeName = cursor.getString(cursor.getColumnIndex("categoryName"));
        } else {
            info.typeId = cursor.getInt(cursor.getColumnIndex("typeSyncId"));
            info.typeName = cursor.getString(cursor.getColumnIndex("typeName"));
            parseSecondTypeId(info, cursor.getString(cursor.getColumnIndex("secondTypeSyncId")));
            parseSecondTypeName(info, cursor.getString(cursor.getColumnIndex("secondTypeName")));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void parseSecondTypeName(AppCategoryInfo info, String secondTypeName) {
        if (!TextUtils.isEmpty(secondTypeName)) {
            String[] names = secondTypeName.replace("[", "").replace("]", "").split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            List<String> secondTypeNameList = new ArrayList<>(names.length);
            for (String n : names) {
                if (!TextUtils.isEmpty(n)) {
                    secondTypeNameList.add(n);
                }
            }
            info.secondTypeName = (String[]) secondTypeNameList.toArray(new String[0]);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void parseSecondTypeId(AppCategoryInfo info, String secondTypeSyncId) {
        if (!TextUtils.isEmpty(secondTypeSyncId)) {
            String[] rawSecondIds = secondTypeSyncId.replace("[", "").replace("]", "").split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            List<Integer> secondTypeIdList = new ArrayList<>(rawSecondIds.length);
            for (String rawId : rawSecondIds) {
                if (!rawId.isEmpty()) {
                    try {
                        secondTypeIdList.add(Integer.valueOf(Integer.parseInt(rawId.trim())));
                    } catch (NumberFormatException e) {
                    }
                }
            }
            info.secondTypeId = new int[secondTypeIdList.size()];
            for (int i = 0; i < secondTypeIdList.size(); i++) {
                info.secondTypeId[i] = secondTypeIdList.get(i).intValue();
            }
        }
    }

    private void getAppCategoryByAppStoreServer(List<String> packageNames) throws JSONException, IOException {
        int count = 0;
        ArrayList<String> requestList = new ArrayList<>();
        for (int index = 0; index < packageNames.size(); index++) {
            count++;
            requestList.add(packageNames.get(index));
            if (count >= 30) {
                requestType(requestList);
                requestList.clear();
                count = 0;
            }
        }
        if (count != 0) {
            requestType(requestList);
        }
    }

    private void requestType(List<String> requestList) throws JSONException, IOException {
        StringBuilder sb = new StringBuilder(APP_STORE_URL);
        sb.append(URL_EX);
        sb.append("?").append("pkgs=");
        for (int i = 0; i < requestList.size(); i++) {
            sb.append(requestList.get(i)).append(',');
        }
        int i2 = sb.length();
        sb.deleteCharAt(i2 - 1);
        sb.append('&').append("params=packageName,typeSyncId,typeName,secondTypeSyncId,secondTypeName,cnName");
        sb.append("&channel=1");
        sb.append("&model=" + PLATFORM);
        sb.append("&productName=" + MODEL);
        sb.append("&sysver=" + VERSION);
        sb.append("&romver=" + ROM);
        sb.append("&appver=3.0");
        sb.append("&elapsedtime=" + BOOT_TIME);
        String data = sb.toString();
        VSlog.d(TAG, "getAppCategoryByPackageNames: sb.toString() = " + data);
        String responseJson = getAppCategoryByUrl(data);
        if (!TextUtils.isEmpty(responseJson)) {
            parseJson(responseJson);
        }
    }

    private String getAppCategoryByUrl(String getUrl) throws IOException {
        HttpURLConnection httpURLConnection = null;
        InputStream in = null;
        BufferedReader br = null;
        try {
            try {
                try {
                    try {
                        try {
                            URL url = new URL(getUrl);
                            HttpURLConnection httpURLConnection2 = (HttpURLConnection) url.openConnection(Proxy.NO_PROXY);
                            httpURLConnection2.setRequestMethod("GET");
                            httpURLConnection2.setConnectTimeout(30000);
                            httpURLConnection2.setReadTimeout(30000);
                            httpURLConnection2.setUseCaches(false);
                            InputStream in2 = httpURLConnection2.getInputStream();
                            BufferedReader br2 = new BufferedReader(new InputStreamReader(in2));
                            StringBuilder response = new StringBuilder();
                            int len = 0;
                            do {
                                String line = br2.readLine();
                                if (line == null) {
                                    VSlog.i(TAG, "response=" + ((Object) response));
                                    String string = response.toString();
                                    if (httpURLConnection2 != null) {
                                        httpURLConnection2.disconnect();
                                    }
                                    if (in2 != null) {
                                        try {
                                            in2.close();
                                        } catch (IOException e) {
                                            VSlog.e(TAG, "doGet IOException:", e);
                                        }
                                    }
                                    br2.close();
                                    return string;
                                }
                                response.append(line);
                                len += line.length();
                            } while (len <= 100000);
                            VSlog.e(TAG, "response is too long, mHijacked to true, and return null!");
                            if (httpURLConnection2 != null) {
                                httpURLConnection2.disconnect();
                            }
                            if (in2 != null) {
                                try {
                                    in2.close();
                                } catch (IOException e2) {
                                    VSlog.e(TAG, "doGet IOException:", e2);
                                }
                            }
                            br2.close();
                            return null;
                        } catch (ProtocolException e3) {
                            VSlog.e(TAG, "doGet ProtocolException:", e3);
                            if (0 != 0) {
                                httpURLConnection.disconnect();
                            }
                            if (0 != 0) {
                                in.close();
                            }
                            if (0 != 0) {
                                br.close();
                            }
                            return null;
                        }
                    } catch (IOException e4) {
                        VSlog.e(TAG, "doGet IOException:", e4);
                        if (0 != 0) {
                            httpURLConnection.disconnect();
                        }
                        if (0 != 0) {
                            in.close();
                        }
                        if (0 != 0) {
                            br.close();
                        }
                        return null;
                    }
                } catch (MalformedURLException e5) {
                    VSlog.e(TAG, "doGet MalformedURLException:", e5);
                    if (0 != 0) {
                        httpURLConnection.disconnect();
                    }
                    if (0 != 0) {
                        in.close();
                    }
                    if (0 != 0) {
                        br.close();
                    }
                    return null;
                }
            } catch (Throwable th) {
                if (0 != 0) {
                    httpURLConnection.disconnect();
                }
                if (0 != 0) {
                    try {
                        in.close();
                    } catch (IOException e6) {
                        VSlog.e(TAG, "doGet IOException:", e6);
                        throw th;
                    }
                }
                if (0 != 0) {
                    br.close();
                }
                throw th;
            }
        } catch (IOException e7) {
            VSlog.e(TAG, "doGet IOException:", e7);
        }
    }

    private void parseJson(String json) throws JSONException {
        try {
            JSONObject root = new JSONObject(json);
            boolean result = root.optBoolean("result", false);
            if (!result) {
                VSlog.w(TAG, "parseJson result is false");
                return;
            }
            JSONArray value = root.optJSONArray(LcmContext.LCM_JSON_VALUE_OBJ);
            if (value == null) {
                VSlog.w(TAG, "parseJson result value is null.");
                return;
            }
            for (int i = 0; i < value.length(); i++) {
                JSONObject appInfo = value.getJSONObject(i);
                String packageName = appInfo.optString(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, "null");
                AppCategoryInfo appCategoryInfo = new AppCategoryInfo(packageName);
                appCategoryInfo.appName = appInfo.optString("cnName", "null");
                appCategoryInfo.typeName = appInfo.optString("typeName", "null");
                appCategoryInfo.typeId = appInfo.optInt("typeSyncId", -1);
                JSONArray secondTypeName = appInfo.optJSONArray("secondTypeName");
                if (secondTypeName != null && secondTypeName.length() > 0) {
                    String[] secondTypeNames = new String[secondTypeName.length()];
                    for (int j = 0; j < secondTypeName.length(); j++) {
                        secondTypeNames[j] = secondTypeName.optString(j, null);
                    }
                    appCategoryInfo.secondTypeName = secondTypeNames;
                }
                JSONArray secondTypeId = appInfo.optJSONArray("secondTypeSyncId");
                if (secondTypeId != null && secondTypeId.length() > 0) {
                    int[] secondTypeIds = new int[secondTypeId.length()];
                    for (int j2 = 0; j2 < secondTypeId.length(); j2++) {
                        secondTypeIds[j2] = secondTypeId.optInt(j2, -1);
                    }
                    appCategoryInfo.secondTypeId = secondTypeIds;
                }
                if (!packageName.equals("null")) {
                    synchronized (this.mCategoryMap) {
                        this.mCategoryMap.put(appCategoryInfo.packageName, appCategoryInfo);
                    }
                    VSlog.e(TAG, "parseJson msg:" + appCategoryInfo.toString());
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "parseJson Exception:", e);
        }
    }

    public int getAppTypeId(String pkgName) {
        if (this.isRequesting) {
            return -1;
        }
        int appTypeId = -1;
        if (TextUtils.isEmpty(pkgName)) {
            return -1;
        }
        synchronized (this.mCategoryMap) {
            AppCategoryInfo categoryInfo = this.mCategoryMap.get(pkgName);
            if (categoryInfo != null) {
                appTypeId = categoryInfo.typeId;
                if (isGameType(appTypeId)) {
                    appTypeId = 1000;
                }
            }
        }
        return appTypeId;
    }

    public int[] getSubTypeId(String pkgName) {
        if (TextUtils.isEmpty(pkgName) || this.isRequesting) {
            return null;
        }
        synchronized (this.mCategoryMap) {
            AppCategoryInfo categoryInfo = this.mCategoryMap.get(pkgName);
            if (categoryInfo == null) {
                return null;
            }
            return categoryInfo.secondTypeId;
        }
    }

    private final class FreezeAppTypeHandler extends Handler {
        private FreezeAppTypeHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    FreezeAppType.this.getAppList();
                    break;
            }
        }
    }

    public static class AppCategoryInfo {
        public final String packageName;
        public String appName = null;
        public int typeId = -1;
        public String typeName = null;
        public int[] secondTypeId = null;
        public String[] secondTypeName = null;
        public int superTypeId = -1;

        public AppCategoryInfo(String name) {
            this.packageName = name == null ? "unknown" : name;
        }

        public boolean isSubType(int type) {
            if (this.secondTypeId == null) {
                return false;
            }
            for (int j : this.secondTypeId) {
                if (j == type) {
                    return true;
                }
            }
            return false;
        }

        public String toString() {
            StringBuilder sb = new StringBuilder("{");
            sb.append("packageName=").append(this.packageName).append(",appName=").append(this.appName != null ? this.appName : "null").append(",typeId=").append(this.typeId).append(",typeName=").append(this.typeName != null ? this.typeName : "null").append(",secondTypeId=").append(this.secondTypeId != null ? Arrays.toString(this.secondTypeId) : "null").append(",secondTypeName=").append(this.secondTypeName != null ? Arrays.toString(this.secondTypeName) : "null").append("}");
            return sb.toString();
        }
    }

    public boolean isPeriodBlackApp(FrozenAppRecord appRecord) {
        if (isSubType(appRecord.secondTypeId, 1) || appRecord.typeId == 31) {
            return true;
        }
        if (appRecord.typeId == 34 && isSubType(appRecord.secondTypeId, 207)) {
            return true;
        }
        return (appRecord.typeId == 6 && isSubType(appRecord.secondTypeId, 141)) || isGameApp(appRecord.typeId);
    }

    private boolean isGameType(int typeId) {
        return typeId == 17 || typeId == 20 || typeId == 16 || typeId == 19 || typeId == 25 || typeId == 22 || typeId == 36 || typeId == 18 || typeId == 21;
    }

    public boolean isGameApp(int typeId) {
        return typeId == 1000;
    }

    public boolean isBankApp(FrozenAppRecord appRecord) {
        return appRecord.typeId == 13 && isSubType(appRecord.secondTypeId, 64);
    }

    public boolean isFinance(FrozenAppRecord appRecord) {
        return isSubType(appRecord.secondTypeId, 152);
    }

    public boolean isBlackListForOffice(FrozenAppRecord appRecord) {
        return appRecord.typeId == 12 && isSubType(appRecord.secondTypeId, 60);
    }

    public boolean isBlackListForFrozen(FrozenAppRecord appRecord) {
        return isGameApp(appRecord.typeId) || isQuickOffice(appRecord) || isShortVideo(appRecord) || isBlackListForConvenientLife(appRecord) || isSocialCommunication(appRecord);
    }

    public boolean isQuickOffice(FrozenAppRecord appRecord) {
        return appRecord.typeId == 12;
    }

    public boolean isShortVideo(FrozenAppRecord appRecord) {
        return appRecord.typeId == 1 && isSubType(appRecord.secondTypeId, com.android.server.am.frozen.FrozenUtils.TYPE_SHORT_VIDEO);
    }

    public boolean isSocialCommunication(FrozenAppRecord appRecord) {
        return appRecord.typeId == 2;
    }

    public boolean isBlackListForConvenientLife(FrozenAppRecord appRecord) {
        return appRecord.typeId == 4 && (isSubType(appRecord.secondTypeId, 17) || isSubType(appRecord.secondTypeId, 126) || isSubType(appRecord.secondTypeId, 146));
    }

    public boolean isMusicOrRadioApp(int typeId, int[] secondTypeId) {
        return typeId == 31 && (isSubType(secondTypeId, 173) || isSubType(secondTypeId, 174));
    }

    public boolean isSubType(int[] subType, int type) {
        if (subType == null) {
            return false;
        }
        for (int i : subType) {
            if (i == type) {
                return true;
            }
        }
        return false;
    }

    private class ABECategoryReceiver extends BroadcastReceiver {
        private ABECategoryReceiver() {
        }

        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Removed duplicated region for block: B:25:0x0065  */
        @Override // android.content.BroadcastReceiver
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void onReceive(android.content.Context r13, android.content.Intent r14) {
            /*
                r12 = this;
                java.lang.String r0 = r14.getAction()
                java.lang.String r1 = "com.vivo.abe.update.appcategory"
                boolean r1 = r1.equals(r0)
                if (r1 == 0) goto L9c
                com.vivo.services.freezer.FreezeAppType r1 = com.vivo.services.freezer.FreezeAppType.this
                r2 = 1
                com.vivo.services.freezer.FreezeAppType.m4731$$Nest$fputmABEMeetVersion(r1, r2)
                java.lang.String r1 = "value"
                android.os.Bundle r1 = r14.getBundleExtra(r1)
                if (r1 == 0) goto L9c
                int r3 = r1.size()
                r4 = 0
            L20:
                if (r4 >= r3) goto L9c
                java.lang.String r5 = java.lang.String.valueOf(r4)
                android.os.Bundle r6 = r1.getBundle(r5)
                if (r6 == 0) goto L99
                java.lang.String r7 = "flag"
                java.lang.String r8 = "-1"
                java.lang.String r7 = r6.getString(r7, r8)
                int r8 = r7.hashCode()
                switch(r8) {
                    case 49: goto L5b;
                    case 50: goto L51;
                    case 51: goto L47;
                    case 52: goto L3d;
                    default: goto L3c;
                }
            L3c:
                goto L65
            L3d:
                java.lang.String r8 = "4"
                boolean r8 = r7.equals(r8)
                if (r8 == 0) goto L3c
                r8 = 3
                goto L66
            L47:
                java.lang.String r8 = "3"
                boolean r8 = r7.equals(r8)
                if (r8 == 0) goto L3c
                r8 = 2
                goto L66
            L51:
                java.lang.String r8 = "2"
                boolean r8 = r7.equals(r8)
                if (r8 == 0) goto L3c
                r8 = r2
                goto L66
            L5b:
                java.lang.String r8 = "1"
                boolean r8 = r7.equals(r8)
                if (r8 == 0) goto L3c
                r8 = 0
                goto L66
            L65:
                r8 = -1
            L66:
                switch(r8) {
                    case 0: goto L76;
                    case 1: goto L76;
                    case 2: goto L72;
                    case 3: goto L72;
                    default: goto L69;
                }
            L69:
                java.lang.String r8 = "FreezeAppType"
                java.lang.String r9 = "unknown flag for abe update"
                vivo.util.VSlog.w(r8, r9)
                goto L99
            L72:
                r12.parseABEBroadcastData(r6)
                goto L99
            L76:
                com.vivo.services.freezer.FreezeAppType r8 = com.vivo.services.freezer.FreezeAppType.this
                java.util.Map r8 = com.vivo.services.freezer.FreezeAppType.m4728$$Nest$fgetmCategoryMap(r8)
                monitor-enter(r8)
                com.vivo.services.freezer.FreezeAppType r9 = com.vivo.services.freezer.FreezeAppType.this     // Catch: java.lang.Throwable -> L96
                java.util.Map r9 = com.vivo.services.freezer.FreezeAppType.m4728$$Nest$fgetmCategoryMap(r9)     // Catch: java.lang.Throwable -> L96
                boolean r9 = r9.isEmpty()     // Catch: java.lang.Throwable -> L96
                if (r9 == 0) goto L94
                com.vivo.services.freezer.FreezeAppType r9 = com.vivo.services.freezer.FreezeAppType.this     // Catch: java.lang.Throwable -> L96
                com.vivo.services.freezer.FreezeAppType$FreezeAppTypeHandler r9 = com.vivo.services.freezer.FreezeAppType.m4730$$Nest$fgetmHandler(r9)     // Catch: java.lang.Throwable -> L96
                r10 = 10000(0x2710, double:4.9407E-320)
                r9.sendEmptyMessageDelayed(r2, r10)     // Catch: java.lang.Throwable -> L96
            L94:
                monitor-exit(r8)     // Catch: java.lang.Throwable -> L96
                goto L99
            L96:
                r2 = move-exception
                monitor-exit(r8)     // Catch: java.lang.Throwable -> L96
                throw r2
            L99:
                int r4 = r4 + 1
                goto L20
            L9c:
                return
            */
            throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.freezer.FreezeAppType.ABECategoryReceiver.onReceive(android.content.Context, android.content.Intent):void");
        }

        private void parseABEBroadcastData(Bundle data) {
            String pkg = data.getString(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME);
            if (!TextUtils.isEmpty(pkg)) {
                AppCategoryInfo info = new AppCategoryInfo(pkg);
                if (!SystemState.IS_OVERSEAS) {
                    info.typeId = data.getInt("typeSyncId");
                    info.typeName = data.getString("typeName");
                    FreezeAppType.parseSecondTypeId(info, data.getString("secondTypeSyncId"));
                    FreezeAppType.parseSecondTypeName(info, data.getString("secondTypeName"));
                } else {
                    info.typeId = data.getInt("categoryId");
                    info.typeName = data.getString("categoryName");
                }
                if (SystemState.DEBUG) {
                    VSlog.d(FreezeAppType.TAG, "br result: " + info);
                }
                synchronized (FreezeAppType.this.mCategoryMap) {
                    FreezeAppType.this.mCategoryMap.put(pkg, info);
                }
            }
        }
    }
}
