package com.android.server.location.vcode;

import com.android.internal.util.HexDump;
import com.android.server.display.color.displayenhance.DataReportNova;
import com.android.server.location.provider.LocationProviderManager;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;

/* loaded from: classes.dex */
public class TaskAppRequest extends TaskBase {
    private static final String EVENT_ID = "F500|10019";
    private static final String EVENT_ID_OTHER = "F500|10022";
    private static final int MAX_CACHED_LEN = 10240;
    private static final int MAX_CACHED_SIZE_IN_MEM = 500;
    private static final int MAX_OTHER_CALL_SIZE_PER_VCODE = 200;
    private static final int MAX_UPLOAD_SIZE_PER_VCODE = 50;
    private static final int MERGE_SAME_NETWORK_REQUEST_THREDSHOLD = 20;
    private static final String TAG = "TaskAppRequest";
    public static boolean D = VivoLocationVCodeManager.D;
    private static volatile TaskAppRequest sInstance = null;
    private ArrayList<LocationRequest> mCurRequests = new ArrayList<>();
    private HashMap<String, ArrayList<LocationRequest>> mGpsRequestRecords = new HashMap<>();
    private HashMap<String, ArrayList<LocationRequest>> mNetworkRequestRecords = new HashMap<>();
    private HashMap<String, ArrayList<LocationRequest>> mPassiveRequestRecords = new HashMap<>();
    private HashMap<String, ArrayList<LocationRequest>> mFusedRequestRecords = new HashMap<>();
    private OtherRequest mOtherRequest = new OtherRequest();

    class LocationRequest {
        public LocationProviderManager.Registration mRegistration;
        public String mRequestId = "";
        public String mSessionId = "";
        public String mPackageName = "";
        public String mAppVer = "";
        public String mProvider = "";
        public long mRequestTime = 0;
        public long mDuration = 0;
        public long mPreTTFF = -1;
        public long mTTFF = -1;
        public int mReqCnt = 0;
        public int mSucCnt = 0;
        public long mTotalTime = 0;
        public long mMaxTime = 0;
        public int mForeground = 0;
        public String mExceptionType = "";
        public long mExtTime = 0;
        public String mFailReason = "";

        LocationRequest() {
        }

        public void putRegistration(String str, String str2, LocationProviderManager.Registration registration) {
            TaskBase.VLog.d(TaskAppRequest.TAG, "putRegistration");
            this.mRequestId = HexDump.toHexString(registration.getIdentity().getListenerId().hashCode());
            this.mRequestTime = System.currentTimeMillis();
            this.mRegistration = registration;
            this.mPackageName = str;
            this.mProvider = str2;
            this.mAppVer = SystemInfoHelper.getInstance().getPackageVersion(str);
            this.mReqCnt = 1;
            this.mForeground = SystemInfoHelper.getInstance().isAppForeground(registration.getIdentity().getUid()) ? 1 : 0;
        }

        public void removeRegistration() {
            TaskBase.VLog.d(TaskAppRequest.TAG, "removeRegistration");
            this.mDuration = Math.abs(System.currentTimeMillis() - this.mRequestTime);
            this.mTotalTime = this.mDuration;
            this.mMaxTime = this.mDuration;
        }

        public void onReportLocation() {
            if (this.mPreTTFF == -1) {
                this.mPreTTFF = Math.abs(System.currentTimeMillis() - this.mRequestTime);
            }
        }

        public void onReportLocationFinished(boolean success) {
            if (TaskAppRequest.D) {
                TaskBase.VLog.d(TaskAppRequest.TAG, "received loc, mProvider:" + this.mProvider + " package:" + this.mPackageName);
            }
            if (!success && !this.mExceptionType.isEmpty()) {
                this.mExceptionType = "send_loc_fail";
                this.mExtTime = System.currentTimeMillis();
            } else if (this.mTTFF == -1) {
                this.mTTFF = Math.abs(System.currentTimeMillis() - this.mRequestTime);
                this.mSucCnt = 1;
            }
            if (success) {
                TaskMaps.getInstance().onReportLocationFinished(this.mPackageName);
            }
        }

        public void putFrozenRegistration() {
            this.mFailReason = "frozen";
        }

        public void onNoActive(String desc) {
            this.mFailReason = desc;
        }

        public HashMap<String, String> getDataMap() {
            return null;
        }
    }

    class PassiveLocationRequest extends LocationRequest {
        PassiveLocationRequest() {
            super();
        }

        @Override // com.android.server.location.vcode.TaskAppRequest.LocationRequest
        public HashMap<String, String> getDataMap() {
            HashMap<String, String> params = new HashMap<>();
            params.put("appVer", this.mAppVer);
            params.put("reqCnt", String.valueOf(this.mReqCnt));
            params.put("sucCnt", String.valueOf(this.mSucCnt));
            params.put("totalTime", String.valueOf(this.mTotalTime));
            params.put("maxTime", String.valueOf(this.mMaxTime));
            return params;
        }
    }

    class FusedLocationRequest extends LocationRequest {
        FusedLocationRequest() {
            super();
        }

        @Override // com.android.server.location.vcode.TaskAppRequest.LocationRequest
        public HashMap<String, String> getDataMap() {
            HashMap<String, String> params = new HashMap<>();
            params.put("appVer", this.mAppVer);
            params.put("reqCnt", String.valueOf(this.mReqCnt));
            params.put("sucCnt", String.valueOf(this.mSucCnt));
            params.put("totalTime", String.valueOf(this.mTotalTime));
            params.put("maxTime", String.valueOf(this.mMaxTime));
            return params;
        }
    }

    class NetworkLocationRequest extends LocationRequest {
        NetworkLocationRequest() {
            super();
        }

        @Override // com.android.server.location.vcode.TaskAppRequest.LocationRequest
        public HashMap<String, String> getDataMap() {
            HashMap<String, String> params = new HashMap<>();
            params.put(DataReportNova.REPORT_APP_END_TIME_KEY, String.valueOf(this.mRequestTime));
            params.put("appVer", this.mAppVer);
            params.put("reqCnt", String.valueOf(this.mReqCnt));
            params.put("sucCnt", String.valueOf(this.mSucCnt));
            params.put("totalTime", String.valueOf(this.mTotalTime));
            params.put("maxTime", String.valueOf(this.mMaxTime));
            params.put("ttff", String.valueOf(this.mTTFF));
            params.put("foreground", String.valueOf(this.mForeground));
            params.put("extType", this.mExceptionType);
            params.put("extTime", String.valueOf(this.mExtTime));
            params.put("extCause", this.mFailReason);
            return params;
        }
    }

    class GpsLocationRequest extends LocationRequest {
        GpsLocationRequest() {
            super();
        }

        @Override // com.android.server.location.vcode.TaskAppRequest.LocationRequest
        public void removeRegistration() {
            super.removeRegistration();
            if (this.mExceptionType.isEmpty() && this.mTTFF == -1) {
                this.mExceptionType = "loc_fail";
                this.mExtTime = System.currentTimeMillis();
                if (this.mDuration < 1000) {
                    this.mFailReason = "early_exit";
                } else if (this.mFailReason.isEmpty()) {
                    this.mFailReason = TaskGpsSession.getInstance().getFailReason();
                }
            }
        }

        @Override // com.android.server.location.vcode.TaskAppRequest.LocationRequest
        public HashMap<String, String> getDataMap() {
            HashMap<String, String> params = new HashMap<>();
            params.put(DataReportNova.REPORT_APP_END_TIME_KEY, String.valueOf(this.mRequestTime));
            params.put("appVer", this.mAppVer);
            params.put("reqCnt", String.valueOf(this.mReqCnt));
            params.put("sucCnt", String.valueOf(this.mSucCnt));
            params.put("totalTime", String.valueOf(this.mTotalTime));
            params.put("maxTime", String.valueOf(this.mMaxTime));
            params.put("ttff", String.valueOf(this.mTTFF));
            params.put("foreground", String.valueOf(this.mForeground));
            params.put("extType", this.mExceptionType);
            params.put("extTime", String.valueOf(this.mExtTime));
            params.put("extCause", this.mFailReason);
            return params;
        }
    }

    class OtherRequest {
        public static final String API_GEOFENCE = "geofence";
        public static final String API_GET_CUR = "get_cur";
        public static final String API_GET_LAST = "get_last";
        public static final String API_GNSS_ANT = "gnss_ant";
        public static final String API_GNSS_BATCH = "gnss_bat";
        public static final String API_GNSS_MEASUREMENT = "gnss_meas";
        public static final String API_GNSS_NAV = "gnss_nav";
        public static final String API_GNSS_NMEA = "gnss_nmea";
        public static final String API_GNSS_STATUS = "gnss_status";
        private ArrayList<String> mOperatorHistory = new ArrayList<>();
        private HashMap<String, String> mRecords = new HashMap<>();

        OtherRequest() {
        }

        public void recordRequest(String packageName, String type, String desc) {
            StringBuffer sb = new StringBuffer();
            sb.append("type:").append(type).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            sb.append("time:").append(String.valueOf(System.currentTimeMillis())).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            sb.append("desc:").append(desc).append(";");
            String temp = this.mRecords.get(packageName);
            if (temp == null) {
                temp = "";
            }
            String temp2 = temp + sb.toString();
            this.mRecords.put(packageName, temp2);
            TaskBase.VLog.d(TaskAppRequest.TAG, "recordRequest tempLength = : " + temp2.length());
            if (this.mRecords.size() > 200 || temp2.length() > TaskAppRequest.MAX_CACHED_LEN) {
                TaskAppRequest.this.reportOtherIntf();
            }
        }

        public String getData() {
            String temp = this.mRecords.toString();
            this.mRecords.clear();
            return temp;
        }
    }

    public static TaskAppRequest getInstance() {
        if (sInstance == null) {
            synchronized (TaskAppRequest.class) {
                if (sInstance == null) {
                    sInstance = new TaskAppRequest();
                }
            }
        }
        return sInstance;
    }

    private TaskAppRequest() {
    }

    public synchronized void putRegistration(LocationProviderManager.Registration registration, String provider) {
        LocationRequest request;
        String packageName = registration.getIdentity().getPackageName();
        if (registration.getIdentity().getAttributionTag() != null) {
            packageName = packageName + "\\" + registration.getIdentity().getAttributionTag();
        }
        if (D) {
            VLog.d(TAG, "putRegistration pkg:" + packageName + " provider:" + provider + " request:" + registration.getRequest());
        }
        LocationRequest request2 = null;
        Iterator<LocationRequest> it = this.mCurRequests.iterator();
        while (it.hasNext()) {
            LocationRequest r = it.next();
            if (registration == r.mRegistration && provider.equals(r.mProvider)) {
                request2 = r;
            }
        }
        if (request2 == null) {
            if ("gps".equals(provider)) {
                request = new GpsLocationRequest();
            } else if ("network".equals(provider)) {
                request = new NetworkLocationRequest();
            } else if ("passive".equals(provider)) {
                request = new PassiveLocationRequest();
            } else if ("fused".equals(provider)) {
                request = new FusedLocationRequest();
            } else {
                request = new LocationRequest();
            }
            request.putRegistration(packageName, provider, registration);
            this.mCurRequests.add(request);
        }
        VLog.d(TAG, "current request size:" + this.mCurRequests.size());
    }

    public synchronized void removeRegistration(LocationProviderManager.Registration registration) {
        Iterator iterator = this.mCurRequests.iterator();
        while (iterator.hasNext()) {
            LocationRequest request = iterator.next();
            if (registration == request.mRegistration) {
                request.removeRegistration();
                iterator.remove();
                HashMap<String, ArrayList<LocationRequest>> records = null;
                if ("gps".equals(request.mProvider)) {
                    records = this.mGpsRequestRecords;
                } else if ("network".equals(request.mProvider)) {
                    records = this.mNetworkRequestRecords;
                } else if ("passive".equals(request.mProvider)) {
                    records = this.mPassiveRequestRecords;
                } else if ("fused".equals(request.mProvider)) {
                    records = this.mFusedRequestRecords;
                }
                if (records != null) {
                    if (records.get(request.mPackageName) == null) {
                        records.put(request.mPackageName, new ArrayList<>());
                    }
                    records.get(request.mPackageName).add(request);
                    if (records.get(request.mPackageName).size() > 500) {
                        reportAppRequest();
                    }
                }
            }
        }
        if (D) {
            VLog.d(TAG, "removeRegistration " + registration + ", current request size:" + this.mCurRequests.size());
        }
    }

    public synchronized void onReportLocation(String providerName) {
        Iterator iterator = this.mCurRequests.iterator();
        while (iterator.hasNext()) {
            LocationRequest request = iterator.next();
            if (request.mProvider.equals(providerName)) {
                request.onReportLocation();
            }
        }
    }

    public synchronized void onLocationSendComplete(boolean success, LocationProviderManager.Registration registration) {
        Iterator iterator = this.mCurRequests.iterator();
        while (iterator.hasNext()) {
            LocationRequest request = iterator.next();
            if (request.mRegistration == registration) {
                request.onReportLocationFinished(success);
            }
        }
    }

    public synchronized void logLocationIntfCall(String packageName, String type, String desc) {
        this.mOtherRequest.recordRequest(packageName, type, desc);
    }

    public void putFrozenRegistration(String provider, LocationProviderManager.Registration registration) {
        Iterator iterator = this.mCurRequests.iterator();
        while (iterator.hasNext()) {
            LocationRequest request = iterator.next();
            if (request.mRegistration == registration) {
                request.putFrozenRegistration();
            }
        }
    }

    public synchronized void removeFrozenRegistration(String provider, LocationProviderManager.Registration registration) {
    }

    public synchronized void onNoActive(String provider, LocationProviderManager.Registration registration, String desc) {
        Iterator iterator = this.mCurRequests.iterator();
        while (iterator.hasNext()) {
            LocationRequest request = iterator.next();
            if (request.mRegistration == registration) {
                request.onNoActive(desc);
            }
        }
    }

    public synchronized String getWorkSource(String provider) {
        String workSource;
        workSource = "";
        Iterator<LocationRequest> it = this.mCurRequests.iterator();
        while (it.hasNext()) {
            LocationRequest request = it.next();
            if (request.mProvider.equals(provider)) {
                workSource = workSource + request.mPackageName;
            }
        }
        return workSource;
    }

    class VCodeRecord {
        public String detail;
        public String packageName;
        public String provider;

        public VCodeRecord(String pvd, String pkg, String data) {
            this.provider = pvd;
            this.packageName = pkg;
            this.detail = data;
        }
    }

    public synchronized void reportAppRequest() {
        VLog.d(TAG, "reportAppRequest");
        new HashMap();
        ArrayList<VCodeRecord> recordList = new ArrayList<>();
        for (String key : this.mGpsRequestRecords.keySet()) {
            ArrayList<LocationRequest> requests = this.mGpsRequestRecords.get(key);
            Iterator<LocationRequest> it = requests.iterator();
            while (it.hasNext()) {
                LocationRequest request = it.next();
                recordList.add(new VCodeRecord(request.mProvider, key, request.getDataMap().toString()));
            }
        }
        this.mGpsRequestRecords.clear();
        for (String key2 : this.mNetworkRequestRecords.keySet()) {
            ArrayList<LocationRequest> requests2 = this.mNetworkRequestRecords.get(key2);
            int i = 20;
            if (requests2.size() > 20) {
                NetworkLocationRequest networkRequest = new NetworkLocationRequest();
                int recordDetailCnt = 0;
                Iterator<LocationRequest> it2 = requests2.iterator();
                while (it2.hasNext()) {
                    LocationRequest request2 = it2.next();
                    int recordDetailCnt2 = recordDetailCnt + 1;
                    if (recordDetailCnt < i) {
                        recordList.add(new VCodeRecord(request2.mProvider, key2, request2.getDataMap().toString()));
                    } else {
                        networkRequest.mReqCnt++;
                        if (request2.mTTFF != -1) {
                            networkRequest.mSucCnt++;
                        }
                        networkRequest.mTotalTime += request2.mDuration;
                        if (networkRequest.mMaxTime < request2.mDuration) {
                            networkRequest.mMaxTime = request2.mDuration;
                        }
                        networkRequest.mProvider = request2.mProvider;
                        networkRequest.mForeground += request2.mForeground;
                    }
                    recordDetailCnt = recordDetailCnt2;
                    i = 20;
                }
                recordList.add(new VCodeRecord(networkRequest.mProvider, key2, networkRequest.getDataMap().toString()));
            } else {
                Iterator<LocationRequest> it3 = requests2.iterator();
                while (it3.hasNext()) {
                    LocationRequest request3 = it3.next();
                    recordList.add(new VCodeRecord(request3.mProvider, key2, request3.getDataMap().toString()));
                }
            }
        }
        this.mNetworkRequestRecords.clear();
        for (String key3 : this.mPassiveRequestRecords.keySet()) {
            ArrayList<LocationRequest> requests3 = this.mPassiveRequestRecords.get(key3);
            PassiveLocationRequest passiveRequest = new PassiveLocationRequest();
            passiveRequest.mPackageName = key3;
            passiveRequest.mProvider = "passive";
            Iterator<LocationRequest> it4 = requests3.iterator();
            while (it4.hasNext()) {
                LocationRequest request4 = it4.next();
                passiveRequest.mReqCnt++;
                if (request4.mTTFF != -1) {
                    passiveRequest.mSucCnt++;
                }
                passiveRequest.mTotalTime += request4.mDuration;
                if (passiveRequest.mMaxTime < request4.mDuration) {
                    passiveRequest.mMaxTime = request4.mDuration;
                }
            }
            recordList.add(new VCodeRecord(passiveRequest.mProvider, key3, passiveRequest.getDataMap().toString()));
        }
        this.mPassiveRequestRecords.clear();
        for (String key4 : this.mFusedRequestRecords.keySet()) {
            ArrayList<LocationRequest> requests4 = this.mFusedRequestRecords.get(key4);
            FusedLocationRequest fusedRequest = new FusedLocationRequest();
            fusedRequest.mPackageName = key4;
            fusedRequest.mProvider = "fused";
            Iterator<LocationRequest> it5 = requests4.iterator();
            while (it5.hasNext()) {
                LocationRequest request5 = it5.next();
                fusedRequest.mReqCnt++;
                if (request5.mTTFF != -1) {
                    fusedRequest.mSucCnt++;
                }
                fusedRequest.mTotalTime += request5.mDuration;
                if (fusedRequest.mMaxTime < request5.mDuration) {
                    fusedRequest.mMaxTime = request5.mDuration;
                }
            }
            recordList.add(new VCodeRecord(fusedRequest.mProvider, key4, fusedRequest.getDataMap().toString()));
        }
        this.mFusedRequestRecords.clear();
        HashMap<String, String> content = new HashMap<>();
        HashMap<String, HashMap<String, ArrayList<String>>> params = new HashMap<>();
        int count = 0;
        Iterator<VCodeRecord> it6 = recordList.iterator();
        while (it6.hasNext()) {
            VCodeRecord record = it6.next();
            HashMap<String, ArrayList<String>> providerList = params.get(record.provider);
            if (providerList == null) {
                providerList = new HashMap<>();
            }
            ArrayList<String> packageList = providerList.get(record.packageName);
            if (packageList == null) {
                packageList = new ArrayList<>();
            }
            packageList.add(record.detail);
            providerList.put(record.packageName, packageList);
            params.put(record.provider, providerList);
            int count2 = count + 1;
            if (count <= 50) {
                count = count2;
            } else {
                content.put("info", params.toString());
                reportVCode(EVENT_ID, content);
                params.clear();
                content.clear();
                count = 0;
            }
        }
        if (params.size() > 0) {
            content.put("info", params.toString());
            reportVCode(EVENT_ID, content);
        }
    }

    public synchronized void reportOtherIntf() {
        VLog.d(TAG, "reportOtherIntf");
        HashMap<String, String> content = new HashMap<>();
        content.put("info", this.mOtherRequest.getData());
        reportVCode(EVENT_ID_OTHER, content);
    }

    public void debugReportEvent(String eventId) {
        if (EVENT_ID.contains(eventId)) {
            reportAppRequest();
        } else if (EVENT_ID_OTHER.contains(eventId)) {
            reportOtherIntf();
        }
    }
}
