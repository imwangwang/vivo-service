package com.android.server.wm;

import android.os.Handler;
import com.android.internal.os.BackgroundThread;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.HashMap;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoDragDropReport {
    public static final String MODULE_ID = "F820";
    public static final String REPORT_APPTYPE_KEY = "app_type";
    public static final String REPORT_APP_TYPE_KEY = "app_type";
    public static final String REPORT_DRAG = "F820|10001";
    public static final String REPORT_DROP = "F820|10002";
    public static final String REPORT_FILE_NUM_KEY = "file_num";
    public static final String REPORT_FILE_TYPE_KEY = "file_type";
    public static final String REPORT_ID_KEY = "id";
    public static final String REPORT_PAGE_NAME_KEY = "page_name";
    public static final String REPORT_RECEIVE_APP_KEY = "receive_app";
    public static final String REPORT_RECEIVE_MUTIPLE_KEY = "receive_mutiple";
    public static final String REPORT_RECEIVE_PAGE_KEY = "receive_page";
    public static final String REPORT_RECEIVE_PRIVATE_KEY = "receive_private";
    public static final String REPORT_RECEIVE_SCENE_KEY = "receive_scene";
    public static final String REPORT_RESULT_KEY = "result";
    public static final String REPORT_SCENE_KEY = "scene";
    public static final String REPORT_SEND_APPTYPE_KEY = "send_apptype";
    public static final String REPORT_SEND_APP_KEY = "send_app";
    public static final String REPORT_SEND_MUTIPLE_KEY = "send_mutiple";
    public static final String REPORT_SEND_PAGE_KEY = "send_page";
    public static final String REPORT_SEND_PRIVATE_KEY = "send_private";
    public static final String REPORT_SEND_SCENE_KEY = "send_scene";
    private static final String TAG = "VivoDragDropReport";
    private static VivoDragDropReport sVivoDragDropReport;
    private Handler mHandler;
    private Object mLock = new Object();
    private boolean inBeforeCall = false;
    private boolean inAfterCall = false;
    public Map<String, String> mDragDataMap = new HashMap();
    public Map<String, String> mDropDataMap = new HashMap();

    public VivoDragDropReport() {
        this.mHandler = null;
        if (BackgroundThread.getHandler().getLooper() != null) {
            this.mHandler = new Handler(BackgroundThread.getHandler().getLooper());
        }
    }

    public static VivoDragDropReport getInstance() {
        if (sVivoDragDropReport == null) {
            synchronized (VivoDragDropReport.class) {
                if (sVivoDragDropReport == null) {
                    sVivoDragDropReport = new VivoDragDropReport();
                }
            }
        }
        return sVivoDragDropReport;
    }

    public void dragEventRun(final String scene, final String sendAppPkg, final String appAdapType, final String activityName, final String fileType) {
        if (this.mHandler != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoDragDropReport$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$dragEventRun$0(scene, sendAppPkg, appAdapType, fileType, activityName);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dragEventRun$0(String scene, String sendAppPkg, String appAdapType, String fileType, String activityName) {
        synchronized (this.mLock) {
            VSlog.d(TAG, "dragEventRun scene = " + scene + ", sendAppPkg = " + sendAppPkg + ", appAdapType = " + appAdapType + ", fileType = " + fileType + ", activityName = " + activityName + ", REPORT_APPTYPE_KEY=app_type");
            this.mDragDataMap.clear();
            this.mDragDataMap.put("scene", scene != null ? scene : "");
            this.mDragDataMap.put(REPORT_SEND_APP_KEY, sendAppPkg != null ? sendAppPkg : "");
            this.mDragDataMap.put("app_type", appAdapType != null ? appAdapType : "");
            this.mDragDataMap.put("page_name", activityName != null ? activityName : "");
            this.mDragDataMap.put(REPORT_FILE_TYPE_KEY, fileType != null ? fileType : "");
            EventTransfer.getInstance().singleEvent(MODULE_ID, REPORT_DRAG, System.currentTimeMillis(), 0L, this.mDragDataMap);
            this.mDragDataMap.clear();
        }
    }

    public void dropEventRun(final String send_app, final String send_private, final String send_mutiple, final String send_apptype, final String send_page, final String send_scene, final String receive_app, final String receive_private, final String receive_mutiple, final String receive_page, final String receive_scene, final String file_type, final String file_num, final String result, final String id) {
        if (this.mHandler != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoDragDropReport$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() throws Throwable {
                    this.f$0.lambda$dropEventRun$1(send_app, send_private, send_mutiple, send_apptype, send_page, send_scene, receive_app, receive_private, receive_mutiple, receive_page, receive_scene, file_type, file_num, result, id);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dropEventRun$1(String send_app, String send_private, String send_mutiple, String send_apptype, String send_page, String send_scene, String receive_app, String receive_private, String receive_mutiple, String receive_page, String receive_scene, String file_type, String file_num, String result, String id) throws Throwable {
        String str = send_app;
        synchronized (this.mLock) {
            try {
            } catch (Throwable th) {
                th = th;
            }
            try {
                VSlog.d(TAG, "dropEventRun send_app = " + str + ", send_private = " + send_private + ", send_mutiple = " + send_mutiple + ", send_apptype = " + send_apptype + ", send_page = " + send_page + ", send_scene = " + send_scene + ", receive_app = " + receive_app + ", receive_private = " + receive_private + ", receive_mutiple = " + receive_mutiple + ", receive_page = " + receive_page + ", receive_scene = " + receive_scene + ", file_type = " + file_type + ", file_num = " + file_num + ", result = " + result + ", id = " + id);
                this.mDropDataMap.clear();
                Map<String, String> map = this.mDropDataMap;
                if (str == null) {
                    str = "";
                }
                map.put(REPORT_SEND_APP_KEY, str);
                this.mDropDataMap.put(REPORT_SEND_PRIVATE_KEY, send_private != null ? send_private : "");
                this.mDropDataMap.put(REPORT_SEND_MUTIPLE_KEY, send_mutiple != null ? send_mutiple : "");
                this.mDropDataMap.put(REPORT_SEND_APPTYPE_KEY, send_apptype != null ? send_apptype : "");
                this.mDropDataMap.put(REPORT_SEND_PAGE_KEY, send_page != null ? send_page : "");
                this.mDropDataMap.put(REPORT_SEND_SCENE_KEY, send_scene != null ? send_scene : "");
                this.mDropDataMap.put(REPORT_RECEIVE_APP_KEY, receive_app != null ? receive_app : "");
                this.mDropDataMap.put(REPORT_RECEIVE_PRIVATE_KEY, receive_private != null ? receive_private : "");
                this.mDropDataMap.put(REPORT_RECEIVE_MUTIPLE_KEY, receive_mutiple != null ? receive_mutiple : "");
                this.mDropDataMap.put(REPORT_RECEIVE_PAGE_KEY, receive_page != null ? receive_page : "");
                this.mDropDataMap.put(REPORT_RECEIVE_SCENE_KEY, receive_scene != null ? receive_scene : "");
                this.mDropDataMap.put(REPORT_FILE_TYPE_KEY, file_type != null ? file_type : "");
                this.mDropDataMap.put(REPORT_FILE_NUM_KEY, file_num != null ? file_num : "");
                this.mDropDataMap.put("result", result != null ? result : "");
                this.mDropDataMap.put(REPORT_ID_KEY, id != null ? id : "");
                EventTransfer.getInstance().singleEvent(MODULE_ID, REPORT_DROP, System.currentTimeMillis(), 0L, this.mDropDataMap);
                this.mDropDataMap.clear();
            } catch (Throwable th2) {
                th = th2;
                throw th;
            }
        }
    }

    public void dropEventBeforeCallback(final String send_app, final String send_private, final String send_mutiple, final String send_apptype, final String send_page, final String send_scene, final String receive_app, final String receive_private, final String receive_mutiple, final String receive_page, final String receive_scene, final String file_type, final String file_num, final String id, final boolean sameApp) {
        if (this.mHandler != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoDragDropReport$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() throws Throwable {
                    this.f$0.lambda$dropEventBeforeCallback$2(send_app, send_private, send_mutiple, send_apptype, send_page, send_scene, receive_app, receive_private, receive_mutiple, receive_page, receive_scene, file_type, file_num, id, sameApp);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dropEventBeforeCallback$2(String send_app, String send_private, String send_mutiple, String send_apptype, String send_page, String send_scene, String receive_app, String receive_private, String receive_mutiple, String receive_page, String receive_scene, String file_type, String file_num, String id, boolean sameApp) throws Throwable {
        String str = send_app;
        synchronized (this.mLock) {
            try {
            } catch (Throwable th) {
                th = th;
            }
            try {
                VSlog.d(TAG, "dropEventBeforeCallback send_app = " + str + ", send_private = " + send_private + ", send_mutiple = " + send_mutiple + ", send_apptype = " + send_apptype + ", send_page = " + send_page + ", send_scene = " + send_scene + ", receive_app = " + receive_app + ", receive_private = " + receive_private + ", receive_mutiple = " + receive_mutiple + ", receive_page = " + receive_page + ", receive_scene = " + receive_scene + ", file_type = " + file_type + ", file_num = " + file_num + ", id = " + id + " inBeforeCall=" + this.inBeforeCall + " inAfterCall=" + this.inAfterCall + " sameApp=" + sameApp);
                Map<String, String> map = this.mDropDataMap;
                if (str == null) {
                    str = "";
                }
                map.put(REPORT_SEND_APP_KEY, str);
                this.mDropDataMap.put(REPORT_SEND_PRIVATE_KEY, send_private != null ? send_private : "");
                this.mDropDataMap.put(REPORT_SEND_MUTIPLE_KEY, send_mutiple != null ? send_mutiple : "");
                this.mDropDataMap.put(REPORT_SEND_APPTYPE_KEY, send_apptype != null ? send_apptype : "");
                this.mDropDataMap.put(REPORT_SEND_PAGE_KEY, send_page != null ? send_page : "");
                this.mDropDataMap.put(REPORT_SEND_SCENE_KEY, send_scene != null ? send_scene : "");
                this.mDropDataMap.put(REPORT_RECEIVE_APP_KEY, receive_app != null ? receive_app : "");
                this.mDropDataMap.put(REPORT_RECEIVE_PRIVATE_KEY, receive_private != null ? receive_private : "");
                this.mDropDataMap.put(REPORT_RECEIVE_MUTIPLE_KEY, receive_mutiple != null ? receive_mutiple : "");
                this.mDropDataMap.put(REPORT_RECEIVE_PAGE_KEY, receive_page != null ? receive_page : "");
                this.mDropDataMap.put(REPORT_RECEIVE_SCENE_KEY, receive_scene != null ? receive_scene : "");
                this.mDropDataMap.put(REPORT_FILE_TYPE_KEY, file_type != null ? file_type : "");
                this.mDropDataMap.put(REPORT_FILE_NUM_KEY, file_num != null ? file_num : "");
                this.mDropDataMap.put(REPORT_ID_KEY, id != null ? id : "");
                if (this.inAfterCall) {
                    EventTransfer.getInstance().singleEvent(MODULE_ID, REPORT_DROP, System.currentTimeMillis(), 0L, this.mDropDataMap);
                    this.mDropDataMap.clear();
                    this.inAfterCall = false;
                } else if (sameApp) {
                    this.mDropDataMap.put("result", "4");
                    EventTransfer.getInstance().singleEvent(MODULE_ID, REPORT_DROP, System.currentTimeMillis(), 0L, this.mDropDataMap);
                    this.mDropDataMap.clear();
                } else {
                    this.inBeforeCall = true;
                }
            } catch (Throwable th2) {
                th = th2;
                throw th;
            }
        }
    }

    public void dropEventAfterCallback(final String result) {
        if (this.mHandler != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoDragDropReport$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$dropEventAfterCallback$3(result);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dropEventAfterCallback$3(String result) {
        synchronized (this.mLock) {
            VSlog.d(TAG, "dropEventAfterCallback result = " + result + " inBeforeCall=" + this.inBeforeCall + " inAfterCall=" + this.inAfterCall);
            this.mDropDataMap.put("result", result != null ? result : "");
            if (this.inBeforeCall) {
                EventTransfer.getInstance().singleEvent(MODULE_ID, REPORT_DROP, System.currentTimeMillis(), 0L, this.mDropDataMap);
                this.mDropDataMap.clear();
                this.inBeforeCall = false;
            } else {
                this.inAfterCall = true;
            }
        }
    }
}
