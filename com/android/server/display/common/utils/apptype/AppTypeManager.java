package com.android.server.display.common.utils.apptype;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.qos.event.VBoostEventConstants;
import java.util.ArrayList;
import java.util.HashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AppTypeManager {
    private static final int MSG_GET_ALL_APP_TYPE = 2;
    private static final int MSG_GET_SINGLE_APP_TYPE = 1;
    private static final String TAG = "AppTypeManager";
    private static volatile AppTypeManager mInstance = null;
    private AppTypeCallback mCallBack;
    private ConnectPemService mConnectPemService;
    private Context mContext;
    private Handler mHandler;
    private HashMap<String, AppTypeInfo> mPkgSceneInfo = new HashMap<>();

    public static synchronized AppTypeManager getInstance(Context context, Looper looper, AppTypeCallback callBack) {
        if (mInstance == null) {
            mInstance = new AppTypeManager(context, looper, callBack);
        }
        return mInstance;
    }

    private AppTypeManager(Context context, Looper looper, AppTypeCallback callBack) {
        this.mHandler = null;
        this.mCallBack = null;
        VSlog.i(TAG, "init scene AppChangeScene!");
        this.mContext = context;
        this.mCallBack = callBack;
        this.mConnectPemService = new ConnectPemService(context, looper);
        this.mHandler = new AppTypeHandler(looper);
    }

    public void getAppType(int uid, String pkgName) {
        Message msg = this.mHandler.obtainMessage(1);
        msg.obj = pkgName;
        msg.arg1 = uid;
        this.mHandler.sendMessage(msg);
    }

    public void getAllAppType() {
        VSlog.i(TAG, "getAllAppType!");
        this.mHandler.sendEmptyMessage(2);
    }

    private class AppTypeHandler extends Handler {
        public AppTypeHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws Throwable {
            switch (msg.what) {
                case 1:
                    AppTypeManager.this.handleAppType(msg);
                    break;
                case 2:
                    AppTypeManager.this.getAllTypeFromPem();
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleAppType(Message msg) {
        AppTypeInfo info;
        int uid = msg.arg1;
        String pkgName = (String) msg.obj;
        VSlog.d(TAG, "get information for pkg " + pkgName + ", uid " + uid);
        if ("com.android.permissioncontroller".equals(pkgName)) {
            return;
        }
        if (pkgSceneExist(pkgName)) {
            AppTypeInfo info2 = this.mPkgSceneInfo.get(pkgName);
            info = info2;
        } else {
            info = getPkgTypeFromPem(pkgName, uid);
        }
        if (pkgName.contains(VBoostEventConstants.SLIDE_UP_SCENE_TARGET_LAUNCHER)) {
            info.type = 105;
        }
        this.mCallBack.notifyAppType(uid, info);
    }

    private String getPkgFromUid(int uid) {
        if (uid >= 10000) {
            String[] pkgName = this.mContext.getPackageManager().getPackagesForUid(uid);
            if (pkgName == null) {
                VSlog.e(TAG, "pkg is null,rename unknown!");
                return "invalid";
            }
            return pkgName[0];
        }
        String pkgName2 = this.mContext.getPackageManager().getNameForUid(uid);
        if (pkgName2 == null) {
            VSlog.e(TAG, "pkg is null,rename unknown!");
            return "invalid";
        }
        if (pkgName2.contains(VivoWmsFoldUiUtil.COLON_SEPARATOR)) {
            return pkgName2.split(VivoWmsFoldUiUtil.COLON_SEPARATOR)[0];
        }
        return pkgName2;
    }

    private boolean pkgSceneExist(String pkgName) {
        if (!this.mPkgSceneInfo.isEmpty() && this.mPkgSceneInfo.containsKey(pkgName)) {
            return true;
        }
        return false;
    }

    private AppTypeInfo getPkgTypeFromPem(String pkgName, int uid) {
        ArrayList<Integer> tempArray = this.mConnectPemService.getSingleAppType(uid);
        int arraySize = tempArray.size();
        VSlog.d(TAG, "arraySize = " + arraySize + ",isEmpty = " + tempArray.isEmpty());
        if (arraySize >= 3) {
            AppTypeInfo info = new AppTypeInfo(arraySize - 2);
            info.type = tempArray.get(0).intValue();
            info.superType = tempArray.get(1).intValue();
            for (int i = 0; i < arraySize - 2; i++) {
                info.subType[i] = tempArray.get(i + 2).intValue();
            }
            this.mPkgSceneInfo.put(pkgName, info);
            return info;
        }
        VSlog.e(TAG, "arraySize <= 3!");
        AppTypeInfo info2 = new AppTypeInfo(1);
        info2.type = -1;
        info2.superType = -1;
        info2.subType[0] = -1;
        return info2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getAllTypeFromPem() throws Throwable {
        ArrayList<ArrayList<Integer>> array = this.mConnectPemService.getAllAppType();
        int size = array.size();
        VSlog.d(TAG, "getAllTypeFromPem arraySize = " + size + ",isEmpty = " + array.isEmpty());
        for (int i = 0; i < size; i++) {
            int len = array.get(i).size();
            if (len >= 4) {
                String pkgName = getPkgFromUid(array.get(i).get(0).intValue());
                if (!pkgSceneExist(pkgName)) {
                    AppTypeInfo info = new AppTypeInfo(len - 3);
                    info.type = array.get(i).get(1).intValue();
                    info.superType = array.get(i).get(2).intValue();
                    for (int j = 0; j < len - 3; j++) {
                        info.subType[j] = array.get(i).get(j + 3).intValue();
                    }
                    this.mPkgSceneInfo.put(pkgName, info);
                }
            } else {
                VSlog.e(TAG, "len <= 4!");
            }
        }
        VSlog.d(TAG, "getAllTypeFromPem mPkgSceneInfo Size = " + this.mPkgSceneInfo.size());
    }
}
