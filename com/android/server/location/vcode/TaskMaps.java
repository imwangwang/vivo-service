package com.android.server.location.vcode;

import android.content.ComponentName;
import android.location.GnssStatus;
import android.location.Location;
import android.location.LocationResult;
import android.os.Bundle;
import com.android.server.display.color.displayenhance.DataReportNova;
import com.android.server.location.vcode.SystemInfoHelper;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/* loaded from: classes.dex */
public class TaskMaps extends TaskBase {
    private static final String EVENT_ID = "F500|10026";
    private static final String MAP_AMAP = "com.autonavi.minimap";
    private static final String MAP_BAIDU = "com.baidu.BaiduMap";
    private static final String MAP_TENCENT = "com.tencent.map";
    public static final String TAG = "VivoLocationVCodeManager";
    private static volatile TaskMaps sInstance = null;
    private MapSession mAmapSession;
    private MapSession mBaiduMapSession;
    private String mOrientationData;
    private int mOrientationEvent;
    private long mOrientationTime;
    private int mOrientationType;
    private MapSession mTencentMapSession;
    private boolean mLocationUpdate = false;
    private boolean mSvUpdate = false;
    public boolean mSensorFlag = true;
    public SystemInfoHelper.ForeGroundListener mProcessListener = new SystemInfoHelper.ForeGroundListener() { // from class: com.android.server.location.vcode.TaskMaps.1
        @Override // com.android.server.location.vcode.SystemInfoHelper.ForeGroundListener
        public int getFlag() {
            return 13;
        }

        @Override // com.android.server.location.vcode.SystemInfoHelper.ForeGroundListener
        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            TaskBase.VLog.d("VivoLocationVCodeManager", "onForegroundActivitiesChanged:" + packageName);
            if (foregroundActivities) {
                if (TaskMaps.this.mMapPointerEnable && TaskMaps.MAP_AMAP.equals(packageName) && TaskMaps.this.mAmapSession != null) {
                    SystemInfoHelper.getInstance().addListener(TaskMaps.this.mAmapSession.mOrientationListener);
                    SystemInfoHelper.getInstance().addListener(TaskMaps.this.mAmapSession.mMagneticListener);
                    TaskMaps.this.mSensorFlag = true;
                } else if (!TaskMaps.MAP_AMAP.equals(packageName) && TaskMaps.this.mAmapSession != null) {
                    TaskMaps.this.mSensorFlag = false;
                    SystemInfoHelper.getInstance().removeListener(TaskMaps.this.mAmapSession.mOrientationListener);
                    SystemInfoHelper.getInstance().removeListener(TaskMaps.this.mAmapSession.mMagneticListener);
                }
            }
        }

        @Override // com.android.server.location.vcode.SystemInfoHelper.ForeGroundListener
        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        @Override // com.android.server.location.vcode.SystemInfoHelper.ForeGroundListener
        public void onProcessDied(int pid, int uid, String packageName, String processName) {
            TaskBase.VLog.d("VivoLocationVCodeManager", "onProcessDied:" + TaskMaps.this.mSensorFlag + VivoWmsFoldUiUtil.COMMA_SEPARATOR + packageName);
            if (packageName == null) {
                return;
            }
            if (packageName.equals(TaskMaps.MAP_BAIDU) && TaskMaps.this.mBaiduMapSession != null) {
                TaskMaps.this.mBaiduMapSession.stop();
                TaskMaps.this.mBaiduMapSession = null;
                return;
            }
            if (packageName.equals(TaskMaps.MAP_AMAP) && TaskMaps.this.mAmapSession != null) {
                if (TaskMaps.this.mSensorFlag) {
                    SystemInfoHelper.getInstance().removeListener(TaskMaps.this.mAmapSession.mOrientationListener);
                    SystemInfoHelper.getInstance().removeListener(TaskMaps.this.mAmapSession.mMagneticListener);
                }
                TaskMaps.this.mAmapSession.stop();
                TaskMaps.this.mAmapSession = null;
                return;
            }
            if (packageName.equals(TaskMaps.MAP_TENCENT) && TaskMaps.this.mTencentMapSession != null) {
                TaskMaps.this.mTencentMapSession.stop();
                TaskMaps.this.mTencentMapSession = null;
            }
        }

        @Override // com.android.server.location.vcode.SystemInfoHelper.ForeGroundListener
        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
            if (packageName == null) {
                return;
            }
            if (packageName.equals(TaskMaps.MAP_BAIDU) && TaskMaps.this.mBaiduMapSession == null) {
                TaskMaps.this.mBaiduMapSession = TaskMaps.this.new MapSession(packageName, uid);
            } else if (packageName.equals(TaskMaps.MAP_AMAP) && TaskMaps.this.mAmapSession == null) {
                TaskMaps.this.mAmapSession = TaskMaps.this.new MapSession(packageName, uid);
            } else if (packageName.equals(TaskMaps.MAP_TENCENT) && TaskMaps.this.mTencentMapSession == null) {
                TaskMaps.this.mTencentMapSession = TaskMaps.this.new MapSession(packageName, uid);
            }
        }
    };
    private HashMap<String, List<HashMap<String, String>>> mMapSessions = new HashMap<>();
    private boolean mMapPointerEnable = false;

    class MapSession {
        public long mDuration;
        public boolean mForeGround;
        public boolean mNav;
        public String mPkg;
        public int mScene;
        public boolean mScreenOn;
        public int mStartBat;
        public long mStartTime;
        public int mStopBat;
        public int mUid;
        public int mWeakSigCnt;
        public long mWeakSigDuration;
        public long mWeakSigTime;
        public String mStartType = "";
        public HashMap<Long, String> mOriMapData = new HashMap<>();
        public String mOriMapString = "";
        public long mNavStartTime = 0;
        public long mLastDataTime = 0;
        public int mCount = 0;
        public ArrayList<Long> mNavStartTimeList = new ArrayList<>();
        public ArrayList<Long> mLastDataTimeList = new ArrayList<>();
        public Location lastLocation = null;
        public float[] mLast3RateOfCn0AndOthers = new float[3];
        public int[] mLast3GpsScore = new int[3];
        public int mGpsReportCount = 0;
        public int tempGpsScore = 0;
        public float tempRateOfCn0AndOthers = 0.0f;
        public float temp2pointsAngle = 0.0f;
        public float tempBearing = 0.0f;
        public float tempSpeed = 0.0f;
        public ArrayList<CollectData> cdList = new ArrayList<>();
        public Map<Long, Double> magMap = new HashMap();
        public ArrayList<CollectData> finalList = new ArrayList<>();
        public ArrayList<Long> magList = new ArrayList<>();
        SystemInfoHelper.ScreenListener mScreenListener = new SystemInfoHelper.ScreenListener() { // from class: com.android.server.location.vcode.TaskMaps.MapSession.1
            @Override // com.android.server.location.vcode.SystemInfoHelper.ScreenListener
            public void onScreenActiveChanged(boolean active) {
                if (!active) {
                    MapSession.this.mScreenOn = false;
                }
            }
        };
        SystemInfoHelper.OrientationListener mOrientationListener = new SystemInfoHelper.OrientationListener() { // from class: com.android.server.location.vcode.TaskMaps.MapSession.2
            @Override // com.android.server.location.vcode.SystemInfoHelper.OrientationListener
            public void onOrientationChanged(float x, float y, float z) {
                float bear;
                float speed;
                float pointsBear;
                int score;
                float rate;
                CollectData cd = MapSession.this.new CollectData();
                cd.time = System.currentTimeMillis() / 1000;
                cd.yaw = x;
                cd.pitch = y;
                cd.roll = z;
                if (TaskMaps.this.mLocationUpdate) {
                    bear = MapSession.this.tempBearing;
                    speed = MapSession.this.tempSpeed;
                    pointsBear = MapSession.this.temp2pointsAngle;
                    TaskMaps.this.mLocationUpdate = false;
                } else {
                    bear = -2.0f;
                    speed = -1.0f;
                    pointsBear = -2.0f;
                }
                if (TaskMaps.this.mSvUpdate) {
                    score = MapSession.this.tempGpsScore;
                    rate = MapSession.this.tempRateOfCn0AndOthers;
                    TaskMaps.this.mSvUpdate = false;
                } else {
                    score = -1;
                    rate = -1.0f;
                }
                cd.ori = bear;
                cd.curSpeed = speed;
                cd.pointsBear = pointsBear;
                cd.gpsScore = score;
                cd.rate = rate;
                if (bear != -2.0f) {
                    cd.bearingsDiff = Math.abs(bear - pointsBear) > 180.0f ? 360.0f - Math.abs(bear - pointsBear) : Math.abs(bear - pointsBear);
                    cd.bearingYawDiff = Math.abs(bear - x) > 180.0f ? 360.0f - Math.abs(bear - x) : Math.abs(bear - x);
                } else {
                    cd.bearingsDiff = -2.0d;
                    cd.bearingYawDiff = -2.0d;
                }
                MapSession.this.cdList.add(cd);
                TaskBase.VLog.d("VivoLocationVCodeManager", "raw data:" + cd.toString());
            }
        };
        SystemInfoHelper.MagneticListener mMagneticListener = new SystemInfoHelper.MagneticListener() { // from class: com.android.server.location.vcode.TaskMaps.MapSession.3
            @Override // com.android.server.location.vcode.SystemInfoHelper.MagneticListener
            public void onMagneticChanged(float x, float y, float z) {
                double mag = Math.sqrt(Math.pow(x, 2.0d) + Math.pow(y, 2.0d) + Math.pow(z, 2.0d));
                long time = System.currentTimeMillis() / 1000;
                MapSession.this.magMap.put(Long.valueOf(time), Double.valueOf(mag));
                TaskBase.VLog.d("VivoLocationVCodeManager", "sensor mag:" + time + VivoWmsFoldUiUtil.COMMA_SEPARATOR + mag);
            }
        };

        class CollectData {
            float curSpeed = 0.0f;
            float ori = 0.0f;
            float yaw = 0.0f;
            float pitch = 0.0f;
            float roll = 0.0f;
            double mag = 0.0d;
            int gpsScore = 0;
            float rate = 0.0f;
            float pointsBear = 0.0f;
            long time = 0;
            double bearingsDiff = 0.0d;
            double bearingYawDiff = 0.0d;
            double speedVar = 100.0d;

            CollectData() {
            }

            public String toString() {
                return "CollectData{curSpeed=" + this.curSpeed + ", ori=" + this.ori + ", yaw=" + this.yaw + ", pitch=" + this.pitch + ", roll=" + this.roll + ", mag=" + this.mag + ", gpsScore=" + this.gpsScore + ", rate=" + this.rate + ", pointsBear=" + this.pointsBear + ", time=" + this.time + ", bearingsDiff=" + this.bearingsDiff + ", bearingYawDiff=" + this.bearingYawDiff + ", speedVar=" + this.speedVar + '}';
            }
        }

        public MapSession(String packageName, int uid) {
            this.mPkg = "";
            TaskBase.VLog.d("VivoLocationVCodeManager", "map session begin, package:" + packageName);
            this.mStartTime = System.currentTimeMillis();
            this.mPkg = packageName;
            this.mUid = uid;
            this.mForeGround = SystemInfoHelper.getInstance().isAppForeground(uid);
            SystemInfoHelper.getInstance().addListener(new SystemInfoHelper.BatteryListener() { // from class: com.android.server.location.vcode.TaskMaps.MapSession.4
                @Override // com.android.server.location.vcode.SystemInfoHelper.BatteryListener
                public void onBatteryStatusChanged(int level, int scale, int status, int plugged, int temp) {
                    if (scale == 0) {
                        return;
                    }
                    MapSession.this.mStartBat = (level * 100) / scale;
                    SystemInfoHelper.getInstance().removeListener(this);
                }
            });
            this.mScreenOn = true;
            SystemInfoHelper.getInstance().addListener(this.mScreenListener);
        }

        public void stop() {
            TaskBase.VLog.d("VivoLocationVCodeManager", "map session end, package:" + this.mPkg);
            this.mDuration = System.currentTimeMillis();
            SystemInfoHelper.getInstance().addListener(new SystemInfoHelper.BatteryListener() { // from class: com.android.server.location.vcode.TaskMaps.MapSession.5
                @Override // com.android.server.location.vcode.SystemInfoHelper.BatteryListener
                public void onBatteryStatusChanged(int level, int scale, int status, int plugged, int temp) {
                    if (scale == 0) {
                        return;
                    }
                    MapSession.this.mStopBat = (level * 100) / scale;
                    SystemInfoHelper.getInstance().removeListener(this);
                }
            });
            SystemInfoHelper.getInstance().removeListener(this.mScreenListener);
            List<HashMap<String, String>> sessionList = (List) TaskMaps.this.mMapSessions.get(this.mPkg);
            if (sessionList == null) {
                sessionList = new ArrayList<>();
            }
            sessionList.add(getData());
            TaskMaps.this.mMapSessions.put(this.mPkg, sessionList);
        }

        public void reportWeakSignal() {
            if (this.mWeakSigTime == 0) {
                this.mWeakSigTime = System.currentTimeMillis();
            }
            this.mWeakSigCnt++;
        }

        public void onReportLocationFinished() {
            if (this.mWeakSigTime != 0 && this.mWeakSigDuration == 0) {
                this.mWeakSigDuration = System.currentTimeMillis() - this.mWeakSigTime;
            }
        }

        public ArrayList<CollectData> duelPointerData(ArrayList<CollectData> arrayList, Map<Long, Double> hashMap) {
            Map<Long, Double> map;
            ArrayList<CollectData> list = new ArrayList<>(arrayList);
            Map<Long, Double> map2 = new HashMap<>(hashMap);
            int size = list.size();
            if (size < 3) {
                return null;
            }
            int i = 0;
            while (i < size) {
                for (Map.Entry<Long, Double> entry : map2.entrySet()) {
                    if (entry.getKey().longValue() == list.get(i).time) {
                        list.get(i).mag = entry.getValue().doubleValue();
                    }
                }
                if (i == 0 || i == size - 1) {
                    map = map2;
                } else {
                    float a = list.get(i - 1).curSpeed;
                    float b = list.get(i).curSpeed;
                    float c = list.get(i + 1).curSpeed;
                    if (a < 0.0f || b < 0.0f) {
                        map = map2;
                    } else if (c < 0.0f) {
                        map = map2;
                    } else {
                        double mean = ((a + b) + c) / 3.0f;
                        map = map2;
                        list.get(i).speedVar = ((Math.pow(a - mean, 2.0d) + Math.pow(b - mean, 2.0d)) + Math.pow(c - mean, 2.0d)) / 3.0d;
                    }
                }
                i++;
                map2 = map;
            }
            Iterator<CollectData> it = list.iterator();
            while (it.hasNext()) {
                CollectData cd = it.next();
                TaskBase.VLog.d("VivoLocationVCodeManager", cd.toString());
            }
            return list;
        }

        public String getMagDist() {
            if (this.finalList == null || this.finalList.size() == 0) {
                return "none";
            }
            int modelNormalCount = 0;
            int model100count = 0;
            int model500count = 0;
            Iterator<CollectData> it = this.finalList.iterator();
            while (it.hasNext()) {
                CollectData cd = it.next();
                double mag = cd.mag;
                long time = cd.time;
                if (this.magList != null && this.magList.contains(Long.valueOf(time))) {
                    if (mag > 0.0d && mag < 100.0d) {
                        modelNormalCount++;
                    } else if (mag >= 100.0d && mag < 500.0d) {
                        model100count++;
                    } else if (mag >= 500.0d) {
                        model500count++;
                    }
                }
            }
            int modelCount = modelNormalCount + model100count + model500count;
            TaskBase.VLog.d("VivoLocationVCodeManager", "getMagDist:" + modelCount + "*" + modelNormalCount + "*" + model100count + "*" + model500count);
            return "*" + modelCount + "*" + modelNormalCount + "*" + model100count + "*" + model500count;
        }

        public String getModelDiff(ArrayList<CollectData> list) {
            if (list == null || this.mOriMapData == null || this.mOriMapData.size() == 0) {
                return "none";
            }
            ArrayList<CollectData> tempList = new ArrayList<>();
            int size = list.size();
            int i = 3;
            if (size < 3) {
                return "none";
            }
            int navTime = this.mNavStartTimeList.size();
            int i2 = 0;
            while (i2 < size) {
                CollectData cd = list.get(i2);
                int i3 = 75;
                float f = -10.0f;
                int i4 = 80;
                float f2 = 10.0f;
                if (cd.ori < 0.0f || cd.curSpeed < 0.0f || cd.pointsBear < 0.0f || cd.gpsScore < 0 || cd.rate < 0.0f) {
                    if (tempList.size() >= 3) {
                        Iterator<CollectData> it = tempList.iterator();
                        while (it.hasNext()) {
                            CollectData tempCd = it.next();
                            if (tempCd.pitch >= -100.0f && tempCd.pitch <= f2) {
                                if (tempCd.roll >= -10.0f && tempCd.roll <= f2) {
                                    if (tempCd.gpsScore > i4 || (tempCd.gpsScore > 75 && tempCd.gpsScore < i4 && tempCd.rate > 0.55f)) {
                                        if (tempCd.curSpeed >= 0.5f && tempCd.curSpeed <= 1.5f && tempCd.speedVar <= 0.01d && tempCd.bearingYawDiff > 0.0d && tempCd.bearingsDiff > 0.0d && tempCd.bearingsDiff <= 30.0d) {
                                            this.finalList.add(tempCd);
                                        }
                                    }
                                }
                            }
                            i4 = 80;
                            f2 = 10.0f;
                        }
                    }
                    tempList.clear();
                } else {
                    tempList.add(cd);
                    if (i2 == size - 1 && tempList.size() >= i) {
                        Iterator<CollectData> it2 = tempList.iterator();
                        while (it2.hasNext()) {
                            CollectData tempCd2 = it2.next();
                            if (tempCd2.pitch >= -100.0f && tempCd2.pitch <= 10.0f && tempCd2.roll >= f && tempCd2.roll <= 10.0f && ((tempCd2.gpsScore > 80 || (tempCd2.gpsScore > i3 && tempCd2.gpsScore < 80 && tempCd2.rate > 0.55d)) && tempCd2.curSpeed >= 0.5d && tempCd2.curSpeed <= 1.5d && tempCd2.speedVar <= 0.01d && tempCd2.bearingYawDiff > 0.0d && tempCd2.bearingsDiff > 0.0d && tempCd2.bearingsDiff <= 30.0d)) {
                                this.finalList.add(tempCd2);
                            }
                            i3 = 75;
                            f = -10.0f;
                        }
                        tempList.clear();
                    }
                }
                i2++;
                i = 3;
            }
            int count0and15 = 0;
            int count15and30 = 0;
            int count30and60 = 0;
            int count60and90 = 0;
            int count90and180 = 0;
            ArrayList<Long> timeList = new ArrayList<>();
            ArrayList<String> mapData = new ArrayList<>();
            Iterator<CollectData> it3 = this.finalList.iterator();
            while (it3.hasNext()) {
                CollectData cd2 = it3.next();
                ArrayList<CollectData> tempList2 = tempList;
                int size2 = size;
                long time = cd2.time;
                int count60and902 = count60and90;
                int count90and1802 = count90and180;
                double tempDiff = cd2.bearingYawDiff;
                int i5 = 0;
                while (i5 < navTime) {
                    int navTime2 = navTime;
                    long startTime = this.mNavStartTimeList.get(i5).longValue();
                    long lastEndTime = this.mLastDataTimeList.get(i5).longValue();
                    if (tempDiff != -2.0d) {
                        if (tempDiff < 0.0d || tempDiff >= 15.0d) {
                            if (tempDiff < 15.0d || tempDiff >= 30.0d) {
                                if (tempDiff < 30.0d || tempDiff >= 60.0d) {
                                    if (tempDiff < 60.0d || tempDiff >= 90.0d) {
                                        if (tempDiff >= 90.0d && tempDiff < 180.0d && time > startTime && time < lastEndTime && lastEndTime != 0) {
                                            count90and1802++;
                                            timeList.add(Long.valueOf(time));
                                        }
                                    } else if (time > startTime && time < lastEndTime && lastEndTime != 0) {
                                        count60and902++;
                                        timeList.add(Long.valueOf(time));
                                    }
                                } else if (time > startTime && time < lastEndTime && lastEndTime != 0) {
                                    count30and60++;
                                    timeList.add(Long.valueOf(time));
                                }
                            } else if (time > startTime && time < lastEndTime && lastEndTime != 0) {
                                count15and30++;
                                timeList.add(Long.valueOf(time));
                            }
                        } else if (time > startTime && time < lastEndTime && lastEndTime != 0) {
                            count0and15++;
                            timeList.add(Long.valueOf(time));
                        }
                    }
                    i5++;
                    navTime = navTime2;
                }
                tempList = tempList2;
                size = size2;
                count60and90 = count60and902;
                count90and180 = count90and1802;
            }
            int count60and903 = count60and90;
            int count90and1803 = count90and180;
            Map<Long, String> map = new HashMap<>(this.mOriMapData);
            Iterator<Long> it4 = timeList.iterator();
            while (it4.hasNext()) {
                long t = it4.next().longValue();
                for (Map.Entry<Long, String> entry : map.entrySet()) {
                    if (entry.getKey().longValue() == t) {
                        mapData.add(entry.getValue());
                        this.magList.add(Long.valueOf(t));
                    }
                }
            }
            int sysCount = count0and15 + count15and30 + count30and60 + count60and903 + count90and1803;
            TaskBase.VLog.d("VivoLocationVCodeManager", "getModelDiff:sys*" + count0and15 + "*" + count15and30 + "*" + count30and60 + "*" + count60and903 + "*" + count90and1803 + "*" + sysCount + "*map*" + Utils.getMapData(mapData));
            return "sys*" + count0and15 + "*" + count15and30 + "*" + count30and60 + "*" + count60and903 + "*" + count90and1803 + "*" + sysCount + "*map*" + Utils.getMapData(mapData);
        }

        public HashMap<String, String> getData() {
            HashMap<String, String> params = new HashMap<>();
            params.put(DataReportNova.REPORT_APP_END_TIME_KEY, String.valueOf(this.mStartTime));
            params.put("dur", String.valueOf(this.mDuration));
            params.put("type", this.mStartType);
            params.put("pkg", this.mPkg);
            params.put("nav", String.valueOf(this.mNav));
            params.put("start_bat", String.valueOf(this.mStartBat));
            params.put("stop_bat", String.valueOf(this.mStopBat));
            params.put("fore", String.valueOf(this.mForeGround));
            params.put("screen", String.valueOf(this.mScreenOn));
            params.put("weak_t", String.valueOf(this.mWeakSigTime));
            params.put("weak_dur", String.valueOf(this.mWeakSigDuration));
            params.put("weak_cnt", String.valueOf(this.mWeakSigCnt));
            params.put("scene", String.valueOf(this.mScene));
            if (TaskMaps.this.mMapPointerEnable && TaskMaps.MAP_AMAP.equals(this.mPkg)) {
                this.mNavStartTimeList.add(Long.valueOf(this.mNavStartTime));
                this.mLastDataTimeList.add(Long.valueOf(this.mLastDataTime));
                ArrayList<CollectData> collectData = duelPointerData(this.cdList, this.magMap);
                params.put("model_diff", getModelDiff(collectData));
                params.put("mag_dist", getMagDist());
            }
            return params;
        }

        public void updateSvScore(int svCount, float[] mCn0s, float[] mSvElevations, float[] mSvAzimuths) {
            int mCn0Score;
            int mAziScore;
            List<Integer> mTopCn0List = new ArrayList<>();
            List<Integer> mTopAziList = new ArrayList<>();
            this.mGpsReportCount++;
            int countOfEleScore = 0;
            for (int countOfEleScore2 = 0; countOfEleScore2 < svCount; countOfEleScore2++) {
                if (mSvElevations[countOfEleScore2] >= 30.0d) {
                    if (mCn0s[countOfEleScore2] > 0.0f) {
                        mTopCn0List.add(Integer.valueOf((int) mCn0s[countOfEleScore2]));
                    }
                    if (mCn0s[countOfEleScore2] > 10.0f) {
                        mTopAziList.add(Integer.valueOf((int) mSvAzimuths[countOfEleScore2]));
                        if (mSvElevations[countOfEleScore2] > 40.0d) {
                            countOfEleScore++;
                        }
                    }
                }
            }
            try {
                Comparator comparator = new Comparator<Integer>() { // from class: com.android.server.location.vcode.TaskMaps.MapSession.6
                    @Override // java.util.Comparator
                    public int compare(Integer o1, Integer o2) {
                        return o2.compareTo(o1);
                    }
                };
                mTopCn0List.sort(comparator);
                mTopAziList.sort(comparator);
            } catch (Exception e) {
                TaskBase.VLog.e("VivoLocationVCodeManager", "sort failed", e);
            }
            int mCn0Score2 = 0;
            if (mTopCn0List.size() >= 8) {
                for (int i = 2; i < 8; i++) {
                    mCn0Score2 += mTopCn0List.get(i).intValue();
                }
            }
            int mAziScore2 = 0;
            if (mTopAziList.size() >= 2) {
                for (int i2 = 0; i2 < mTopAziList.size(); i2++) {
                    if (i2 < mTopAziList.size() - 1) {
                        int tempDiffAzi = mTopAziList.get(i2).intValue() - mTopAziList.get(i2 + 1).intValue();
                        if (tempDiffAzi > mAziScore2) {
                            mAziScore2 = tempDiffAzi;
                        }
                    } else {
                        int tempDiffAzi2 = (360 - mTopAziList.get(0).intValue()) + mTopAziList.get(i2).intValue();
                        if (tempDiffAzi2 > mAziScore2) {
                            mAziScore2 = tempDiffAzi2;
                        }
                    }
                }
            }
            TaskBase.VLog.d("VivoLocationVCodeManager", "calculateOriginalScore Cn0Score: " + mCn0Score2 + " EleScore: " + countOfEleScore + " AziScore: " + mAziScore2);
            int countOfEleScore3 = countOfEleScore <= 10 ? countOfEleScore : 10;
            int mCn0Score3 = mCn0Score2 / 6;
            if (mCn0Score3 >= 15) {
                int mCn0Score4 = (mCn0Score3 * 4) - 60;
                mCn0Score = mCn0Score4 <= 60 ? mCn0Score4 : 60;
            } else {
                mCn0Score = 0;
            }
            if (mAziScore2 <= 0 || mAziScore2 > 120) {
                mAziScore = 0;
            } else if (mAziScore2 > 40) {
                mAziScore = (int) (((mAziScore2 - 40) * (-0.375d)) + 30.0d);
            } else {
                mAziScore = 30;
            }
            TaskBase.VLog.d("VivoLocationVCodeManager", "calculateGpsScore Cn0Score: " + mCn0Score + " EleScore: " + countOfEleScore3 + " AziScore: " + mAziScore);
            if (mCn0Score > 0) {
                this.tempRateOfCn0AndOthers = Utils.calculateAverageRate(((countOfEleScore3 + mAziScore) * 1.0f) / mCn0Score, this.mGpsReportCount, this.mLast3RateOfCn0AndOthers);
            } else {
                this.tempRateOfCn0AndOthers = 0.0f;
            }
            this.tempGpsScore = Utils.calculateAverageGpsScore(mCn0Score + countOfEleScore3 + mAziScore, this.mGpsReportCount, this.mLast3GpsScore);
        }
    }

    public static TaskMaps getInstance() {
        if (sInstance == null) {
            synchronized (TaskMaps.class) {
                if (sInstance == null) {
                    sInstance = new TaskMaps();
                }
            }
        }
        return sInstance;
    }

    public void updateConfig(boolean enable) {
        this.mMapPointerEnable = enable;
    }

    private TaskMaps() {
        SystemInfoHelper.getInstance().addListener(this.mProcessListener);
    }

    public synchronized void onReportSvStatus(GnssStatus gnssStatus) {
        if (gnssStatus != null) {
            if (this.mMapPointerEnable && this.mAmapSession != null) {
                int svCount = gnssStatus.getSatelliteCount();
                float[] cn0s = new float[svCount];
                float[] svElevations = new float[svCount];
                float[] svAzimuths = new float[svCount];
                for (int i = 0; i < svCount; i++) {
                    cn0s[i] = gnssStatus.getCn0DbHz(i);
                    svElevations[i] = gnssStatus.getElevationDegrees(i);
                    svAzimuths[i] = gnssStatus.getAzimuthDegrees(i);
                }
                this.mAmapSession.updateSvScore(svCount, cn0s, svElevations, svAzimuths);
                this.mSvUpdate = true;
            }
        }
    }

    public synchronized void onReportLocation(LocationResult locationResult) {
        if (this.mMapPointerEnable && this.mAmapSession != null && locationResult != null) {
            Location location = locationResult.get(0);
            this.mLocationUpdate = true;
            this.mAmapSession.tempBearing = location.getBearing();
            this.mAmapSession.tempSpeed = location.getSpeed();
            if (this.mAmapSession.lastLocation == null) {
                this.mAmapSession.temp2pointsAngle = -1.0f;
            } else {
                float pb = this.mAmapSession.lastLocation.bearingTo(location);
                this.mAmapSession.temp2pointsAngle = pb < 0.0f ? 360.0f + pb : pb;
            }
            this.mAmapSession.lastLocation = location;
        }
    }

    public synchronized void sendExtraCommand(String[] packageNames, String provider, String command, Bundle extras) {
        int i;
        int i2;
        StringBuffer sb;
        if (extras == null) {
            return;
        }
        int length = packageNames.length;
        char c = 0;
        int i3 = 0;
        while (i3 < length) {
            String packageName = packageNames[i3];
            if (!MAP_AMAP.equals(packageName) || !"gps".equals(provider)) {
                i = length;
            } else {
                StringBuffer sb2 = new StringBuffer("CMD ");
                sb2.append("pkg:").append(packageNames[c]).append(";");
                sb2.append("provider:").append(provider).append(";");
                sb2.append("cmd:").append(command).append(";");
                if (extras != null) {
                    sb2.append("extras ");
                    for (String key : extras.keySet()) {
                        sb2.append(key).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(extras.get(key)).append(";");
                    }
                }
                VLog.d("VivoLocationVCodeManager", sb2.toString());
                if ("send_gps_timeout".equals(command)) {
                    if (this.mAmapSession == null) {
                        i = length;
                    } else {
                        this.mAmapSession.reportWeakSignal();
                        if (!extras.containsKey("scene")) {
                            i = length;
                        } else {
                            this.mAmapSession.mScene = extras.getInt("scene");
                            i = length;
                        }
                    }
                } else if ("send_navi_start".equals(command)) {
                    if (this.mAmapSession == null) {
                        i = length;
                    } else {
                        this.mAmapSession.mNav = true;
                        this.mAmapSession.mCount++;
                        if (this.mAmapSession.mCount > 1) {
                            this.mAmapSession.mNavStartTimeList.add(Long.valueOf(this.mAmapSession.mNavStartTime));
                            this.mAmapSession.mLastDataTimeList.add(Long.valueOf(this.mAmapSession.mLastDataTime));
                        }
                        this.mAmapSession.mNavStartTime = System.currentTimeMillis() / 1000;
                        i = length;
                    }
                } else if ("send_navi_stop".equals(command)) {
                    i = length;
                } else if ("orientation_use_status".equals(command)) {
                    if (extras.containsKey("type")) {
                        this.mOrientationType = extras.getInt("type");
                    }
                    if (extras.containsKey("event")) {
                        this.mOrientationEvent = extras.getInt("event");
                    }
                    VLog.d("VivoLocationVCodeManager", "orientation_use_status, type:" + this.mOrientationType + " event:" + this.mOrientationEvent);
                    i = length;
                } else if ("send_scene_changed".equals(command) || "send_scene_indoor".equals(command)) {
                    i = length;
                    if (this.mAmapSession != null && extras.containsKey("scene")) {
                        this.mAmapSession.mScene = extras.getInt("scene");
                    }
                } else if (!"orientation_feedback".equals(command) || this.mAmapSession == null) {
                    i = length;
                } else {
                    if (extras.containsKey("orientation_data")) {
                        this.mOrientationData = extras.getString("orientation_data");
                        StringBuilder sb3 = new StringBuilder();
                        MapSession mapSession = this.mAmapSession;
                        mapSession.mOriMapString = sb3.append(mapSession.mOriMapString).append(this.mOrientationData).toString();
                    }
                    if (extras.containsKey("orientation_time")) {
                        this.mOrientationTime = extras.getLong("orientation_time");
                        this.mAmapSession.mLastDataTime = this.mOrientationTime + this.mOrientationData.split("&").length;
                    }
                    String[] temp_data = this.mOrientationData.split("&");
                    int i4 = 0;
                    while (i4 < temp_data.length) {
                        String[] temp_string = temp_data[i4].split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                        long temp_out = 0;
                        try {
                            temp_out = Long.parseLong(temp_string[c]);
                            i2 = length;
                            sb = sb2;
                        } catch (NumberFormatException e) {
                            i2 = length;
                            sb = sb2;
                            VLog.e("VivoLocationVCodeManager", "orientation_feedback data:", e);
                        }
                        long curTime = this.mOrientationTime + temp_out;
                        this.mAmapSession.mOriMapData.put(Long.valueOf(curTime), temp_data[i4]);
                        i4++;
                        length = i2;
                        sb2 = sb;
                        c = 0;
                    }
                    i = length;
                    VLog.d("VivoLocationVCodeManager", "orientation_feedback orientation_time:" + this.mOrientationTime);
                    VLog.d("VivoLocationVCodeManager", "orientation_feedback orientation_data:" + this.mOrientationData);
                }
            }
            if (!MAP_BAIDU.equals(packageName) || !"gps".equals(provider)) {
                c = 0;
            } else {
                StringBuffer sb4 = new StringBuffer("CMD ");
                c = 0;
                sb4.append("pkg:").append(packageNames[0]).append(";");
                sb4.append("provider:").append(provider).append(";");
                sb4.append("cmd:").append(command).append(";");
                if (extras != null) {
                    sb4.append("extras ");
                    for (String key2 : extras.keySet()) {
                        sb4.append(key2).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(extras.get(key2)).append(";");
                    }
                }
                VLog.d("VivoLocationVCodeManager", sb4.toString());
            }
            i3++;
            length = i;
        }
    }

    public void onReportLocationFinished(String packageName) {
        if (packageName == null) {
            return;
        }
        if (packageName.equals(MAP_BAIDU) && this.mBaiduMapSession != null) {
            this.mBaiduMapSession.onReportLocationFinished();
            return;
        }
        if (packageName.equals(MAP_AMAP) && this.mAmapSession != null) {
            this.mAmapSession.onReportLocationFinished();
        } else if (packageName.equals(MAP_TENCENT) && this.mTencentMapSession != null) {
            this.mTencentMapSession.onReportLocationFinished();
        }
    }

    public synchronized void reportMapsData() {
        if (this.mMapSessions.isEmpty()) {
            return;
        }
        HashMap<String, String> content = new HashMap<>();
        content.put("info", this.mMapSessions.toString());
        reportVCode(EVENT_ID, content);
        this.mMapSessions.clear();
    }

    public void debugReportEvent(String eventId) {
        if (EVENT_ID.contains(eventId)) {
            reportMapsData();
        }
    }
}
