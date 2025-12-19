package com.android.server.location;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import com.vivo.vcodetransbase.EventTransfer;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Locale;
import java.util.UUID;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class VivoRequestRecordData {
    private static final int MSG_GET_FROM_LOCATION = 2003;
    private static final int MSG_GET_FROM_LOCATION_CACHE = 2006;
    private static final int MSG_GET_FROM_LOCATION_NAME = 2004;
    private static final int MSG_HANDLE_LOCATION_CHANGED = 2002;
    private static final int MSG_OVER_TEN_SECOND = 2005;
    private static final int MSG_REPORT_REQ_LOCATION_BIG_DATA_COLLECT_TO_DATABASE = 2000;
    private static final int MSG_REQUEST_LOCATION_UPDATES = 2001;
    private static final String TAG = "VivoRequestRecordData";
    private static VivoRequestRecordData sInstance;
    private ConnectivityManager connMgr;
    private Context mContext;
    private MyHandler mDCHandler;
    private LinkedList<String> mRequestDataList;
    private Object mVCD;
    public static boolean DEBUG = true;
    static boolean NLP_LOCATION_REPORT_SWITCH = true;
    private SimpleDateFormat mSdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ENGLISH);
    private int countRequest = 0;
    private int RECORD_MAX_LIMIT = 10;
    private int OVER_TIME = 10;
    private RequestRecord requestRecord = null;

    public static synchronized VivoRequestRecordData getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new VivoRequestRecordData(context);
        }
        return sInstance;
    }

    private VivoRequestRecordData(Context context) {
        this.mContext = null;
        this.mVCD = null;
        this.mDCHandler = null;
        this.mRequestDataList = null;
        this.mContext = context;
        this.connMgr = (ConnectivityManager) context.getSystemService("connectivity");
        this.mVCD = getVCD(context);
        this.mRequestDataList = new LinkedList<>();
        this.mDCHandler = new MyHandler(VivoLocThread.getInstance().getBigdataLooper());
    }

    private Object getVCD(Context context) {
        return null;
    }

    public class GeoRecord {
        private String locationName;
        private String packageName;
        private boolean succ;
        private long time;
        private String type;

        public GeoRecord(String pkgName, boolean succ, String type, long time, String loc) {
            this.packageName = "";
            this.succ = false;
            this.type = "unknow";
            this.time = 0L;
            this.locationName = "";
            this.packageName = pkgName;
            this.succ = succ;
            this.type = type;
            this.time = time;
            this.locationName = loc;
        }

        public String toString() {
            String result = "geo pkg:" + this.packageName + " succ:" + this.succ + " ty:" + this.type + " time:" + VivoRequestRecordData.this.mSdf.format(Long.valueOf(this.time)) + " loc:" + this.locationName;
            return result;
        }
    }

    private class RequestRecord {
        private String packageName;
        private long requestTime;
        private boolean success = false;
        private long succTime = 0;
        private int netType = 5;

        public RequestRecord(String pkgName, long reqTime) {
            this.packageName = pkgName;
            this.requestTime = reqTime;
        }

        public void setSuccess(long succ) {
            this.succTime = succ;
            this.success = true;
        }

        public void setNetType(int type) {
            this.netType = type;
        }

        public String toString() {
            StringBuffer sb = new StringBuffer();
            sb.append("Req pk:" + this.packageName);
            sb.append(" rt:" + this.requestTime);
            sb.append(" s:" + this.success);
            sb.append(" st:" + this.succTime);
            sb.append(" net:" + this.netType);
            return sb.toString();
        }
    }

    private class MyHandler extends Handler {
        public MyHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            if (msg == null) {
                return;
            }
            switch (msg.what) {
                case 2001:
                    String packageName = (String) msg.obj;
                    long now = System.currentTimeMillis();
                    VivoRequestRecordData.this.requestRecord = VivoRequestRecordData.this.new RequestRecord(packageName, now);
                    Message msg1 = VivoRequestRecordData.this.mDCHandler.obtainMessage(2005);
                    VivoRequestRecordData.this.mDCHandler.sendMessageDelayed(msg1, 10000L);
                    break;
                case 2002:
                    if (VivoRequestRecordData.this.requestRecord != null) {
                        long succ = System.currentTimeMillis();
                        VivoRequestRecordData.this.requestRecord.setSuccess(succ);
                        VivoRequestRecordData.this.mRequestDataList.add(VivoRequestRecordData.this.requestRecord.toString());
                        VivoRequestRecordData.this.countRequest++;
                        VivoRequestRecordData.this.requestRecord = null;
                        break;
                    }
                    break;
                case 2003:
                case 2004:
                case 2006:
                    GeoRecord geoRecord2 = (GeoRecord) msg.obj;
                    VivoRequestRecordData.this.mRequestDataList.add(geoRecord2.toString());
                    VivoRequestRecordData.this.countRequest++;
                    break;
                case 2005:
                    if (VivoRequestRecordData.this.requestRecord != null) {
                        int netType = VivoRequestRecordData.this.getAPNType(VivoRequestRecordData.this.mContext);
                        VivoRequestRecordData.this.requestRecord.setNetType(netType);
                        VivoRequestRecordData.this.mRequestDataList.add(VivoRequestRecordData.this.requestRecord.toString());
                        VivoRequestRecordData.this.countRequest++;
                        VivoRequestRecordData.this.requestRecord = null;
                        break;
                    }
                    break;
            }
            if (VivoRequestRecordData.this.countRequest == VivoRequestRecordData.this.RECORD_MAX_LIMIT) {
                VivoRequestRecordData.this.countRequest = 0;
                VivoRequestRecordData.this.handleReportAppRequestLocationToBigDataDatabase();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleReportAppRequestLocationToBigDataDatabase() {
        String content = "";
        for (int i = 0; i < this.RECORD_MAX_LIMIT; i++) {
            content = content + this.mRequestDataList.removeFirst() + ";";
        }
        try {
            HashMap<String, String> params1 = new HashMap<>(3);
            params1.put("uuid", UUID.randomUUID().toString());
            params1.put("info", content);
            params1.put("ver", "3");
            EventTransfer.getInstance().singleEvent("F500", "F500|10006", System.currentTimeMillis(), 0L, params1);
            VivoLocationDebugPanel.getInstance().reportVCode("F500|10006", params1);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void requestLocationUpdatesLocked(String packName) {
        if (DEBUG) {
            VSlog.e(TAG, "test requestLocationUpdatesLocked " + packName);
        }
        Message msg = this.mDCHandler.obtainMessage(2001);
        msg.obj = packName;
        this.mDCHandler.sendMessage(msg);
    }

    public void handleLocationChangedLocked() {
        if (this.requestRecord == null) {
            return;
        }
        if (DEBUG) {
            VSlog.e(TAG, "test handleLocationChangedLocked");
        }
        this.mDCHandler.removeMessages(2005);
        Message msg = this.mDCHandler.obtainMessage(2002);
        this.mDCHandler.sendMessage(msg);
    }

    protected void getFromLocationFromCache(String pkgName, boolean success) {
        GeoRecord geoRecord;
        if (DEBUG) {
            VSlog.i(TAG, "test getFromLocation" + pkgName);
        }
        long now = System.currentTimeMillis();
        if (success) {
            geoRecord = new GeoRecord(pkgName, true, "rgc2", now, "");
        } else {
            geoRecord = new GeoRecord(pkgName, false, "rgc2", now, "");
        }
        Message msg = this.mDCHandler.obtainMessage(2006);
        msg.obj = geoRecord;
        this.mDCHandler.sendMessage(msg);
    }

    protected void getFromLocation(String pkgName, boolean success) {
        GeoRecord geoRecord;
        if (DEBUG) {
            VSlog.i(TAG, "test getFromLocation" + pkgName);
        }
        long now = System.currentTimeMillis();
        if (success) {
            geoRecord = new GeoRecord(pkgName, true, "rgc", now, "");
        } else {
            geoRecord = new GeoRecord(pkgName, false, "rgc", now, "");
        }
        Message msg = this.mDCHandler.obtainMessage(2003);
        msg.obj = geoRecord;
        this.mDCHandler.sendMessage(msg);
    }

    protected void getFromLocationName(String pkgName, boolean success, String location) {
        GeoRecord geoRecord;
        if (DEBUG) {
            VSlog.i(TAG, "test getFromLocationName" + pkgName);
        }
        long now = System.currentTimeMillis();
        if (success) {
            geoRecord = new GeoRecord(pkgName, true, "gc", now, location);
        } else {
            geoRecord = new GeoRecord(pkgName, false, "gc", now, location);
        }
        Message msg = this.mDCHandler.obtainMessage(2004);
        msg.obj = geoRecord;
        this.mDCHandler.sendMessage(msg);
    }

    private void tryCheckIfNeedWriteToDB() {
        if (DEBUG) {
            VSlog.i(TAG, "tryCheckIfNeedWriteToDB");
        }
        this.mDCHandler.removeMessages(2000);
        Message msg = this.mDCHandler.obtainMessage(2000);
        this.mDCHandler.sendMessage(msg);
    }

    public int getAPNType(Context context) {
        try {
            NetworkInfo networkInfo = this.connMgr.getActiveNetworkInfo();
            if (networkInfo == null) {
                return 0;
            }
            int nType = networkInfo.getType();
            if (nType == 1) {
                return 1;
            }
            if (nType != 0) {
                return 0;
            }
            return 2;
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }
}
