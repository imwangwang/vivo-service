package com.android.server.location.vcode;

import com.android.server.wm.VivoWmsFoldUiUtil;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/* loaded from: classes.dex */
public class TaskAppWeakSig extends TaskBase {
    private static final int APP_ID_AMAP = 2;
    private static final int APP_ID_BAIDU = 1;
    private static final int APP_ID_TENCENT = 3;
    private static final int APP_ID_UNKNOWN = -1;
    public static final int ENV_GARAGE = 4;
    public static final int ENV_INDOOR = 2;
    public static final int ENV_OUTDOOR = 3;
    public static final int ENV_TUNNEL = 1;
    public static final int ENV_UNKNOWN = 0;
    private static final String EVENT_ID_10035 = "F500|10035";
    private static final String EVENT_ID_10036 = "F500|10036";
    private static final String MAP_AMAP = "com.autonavi.minimap";
    private static final String MAP_BAIDU = "com.baidu.BaiduMap";
    private static final String MAP_TENCENT = "com.tencent.map";
    public static final String TAG = "VivoLocationVCodeManager";
    private static volatile TaskAppWeakSig sInstance = null;
    private long mGnssStartTime;

    private TaskAppWeakSig() {
    }

    public static TaskAppWeakSig getInstance() {
        if (sInstance == null) {
            synchronized (TaskAppWeakSig.class) {
                if (sInstance == null) {
                    sInstance = new TaskAppWeakSig();
                }
            }
        }
        return sInstance;
    }

    public void reportStartNavigating() {
        this.mGnssStartTime = System.currentTimeMillis();
    }

    public void reportWeakSigEvents(List<AppWeakEvent> events) {
        if (events == null) {
            return;
        }
        int weakCnt = 0;
        int garageCnt = 0;
        int tunnelCnt = 0;
        int outdoorCnt = 0;
        Set<String> apps = new HashSet<>();
        for (AppWeakEvent event : events) {
            switch (event.scene) {
                case 0:
                    weakCnt++;
                    break;
                case 1:
                    weakCnt++;
                    tunnelCnt++;
                    break;
                case 3:
                    weakCnt++;
                    outdoorCnt++;
                    break;
                case 4:
                    weakCnt++;
                    garageCnt++;
                    break;
            }
            apps.add(getPackageNameByAppId(event.appId));
        }
        List<String> pks = new ArrayList<>(apps);
        HashMap<String, String> content10035 = new HashMap<>();
        content10035.put("pk", getAppListStr(pks));
        content10035.put("weak_cnt", String.valueOf(weakCnt));
        content10035.put("garage_cnt", String.valueOf(garageCnt));
        content10035.put("tunnel_cnt", String.valueOf(tunnelCnt));
        content10035.put("outdoor_cnt", String.valueOf(outdoorCnt));
        content10035.put("detail", getDetails(events, EVENT_ID_10035));
        reportVCode(EVENT_ID_10035, content10035);
        HashMap<String, String> content10036 = new HashMap<>();
        content10036.put("pk", getAppListStr(pks));
        content10036.put("weak_cnt", String.valueOf(weakCnt));
        content10036.put("garage_cnt", String.valueOf(garageCnt));
        content10036.put("tunnel_cnt", String.valueOf(tunnelCnt));
        content10036.put("outdoor_cnt", String.valueOf(outdoorCnt));
        content10036.put("gnss_dur", String.valueOf(System.currentTimeMillis() - this.mGnssStartTime));
        content10036.put("detail", getDetails(events, EVENT_ID_10036));
        reportVCode(EVENT_ID_10036, content10036);
    }

    private String getAppListStr(List<String> list) {
        if (list == null || list.isEmpty()) {
            return "";
        }
        if (list.size() == 1) {
            return list.get(0);
        }
        StringBuffer sb = new StringBuffer();
        for (String curr : list) {
            sb.append(curr).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        }
        try {
            sb.deleteCharAt(sb.length() - 1);
        } catch (StringIndexOutOfBoundsException e) {
            VLog.e("VivoLocationVCodeManager", "getAppListStr StringIndexOutOfBoundsException");
        }
        return sb.toString();
    }

    private String getDetails(List<AppWeakEvent> list, String eventId) {
        if (list == null || list.isEmpty()) {
            return "";
        }
        StringBuffer sb = new StringBuffer();
        for (AppWeakEvent event : list) {
            sb.append(event.getDetailStr(eventId)).append(";");
        }
        try {
            sb.deleteCharAt(sb.length() - 1);
        } catch (StringIndexOutOfBoundsException e) {
            VLog.e("VivoLocationVCodeManager", "getDetails StringIndexOutOfBoundsException");
        }
        return sb.toString();
    }

    public static class AppWeakEvent {
        private static SimpleDateFormat mFormat = new SimpleDateFormat("yyyy-MM-dd,HH:mm:ss");
        private int appId;
        private boolean isNetworkTrace;
        private double lat;
        private double lon;
        private long stopTime;
        private boolean hasOutdoorMove = false;
        private int scene = 0;
        private long startTime = System.currentTimeMillis();
        private long dur = 0;

        public AppWeakEvent(String pk, double lon, double lat, boolean isNetworkTrace) {
            this.isNetworkTrace = false;
            this.appId = TaskAppWeakSig.getAppIdByPackageName(pk);
            this.lon = lon;
            this.lat = lat;
            this.isNetworkTrace = isNetworkTrace;
        }

        public void setScene(int scene) {
            this.scene = scene;
        }

        public long getStartTime() {
            return this.startTime;
        }

        public long getStopTime() {
            return this.stopTime;
        }

        public int getScene() {
            return this.scene;
        }

        public double getLon() {
            return this.lon;
        }

        public double getLat() {
            return this.lat;
        }

        public void stopWeakSig() {
            this.stopTime = System.currentTimeMillis();
            this.dur = (this.stopTime - this.startTime) / 1000;
        }

        public boolean isNetworkTrace() {
            return this.isNetworkTrace;
        }

        public boolean hasOutdoorMove() {
            return this.hasOutdoorMove;
        }

        public void setNetworkTrace(boolean isNetworkTrace) {
            this.isNetworkTrace = isNetworkTrace;
        }

        public void setHasOutdoorMove(boolean hasOutdoorMove) {
            this.hasOutdoorMove = hasOutdoorMove;
        }

        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Removed duplicated region for block: B:11:0x0021  */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public java.lang.String getDetailStr(java.lang.String r8) {
            /*
                r7 = this;
                java.lang.StringBuffer r0 = new java.lang.StringBuffer
                r0.<init>()
                int r1 = r8.hashCode()
                switch(r1) {
                    case -1174050618: goto L17;
                    case -1174050617: goto Ld;
                    default: goto Lc;
                }
            Lc:
                goto L21
            Ld:
                java.lang.String r1 = "F500|10036"
                boolean r1 = r8.equals(r1)
                if (r1 == 0) goto Lc
                r1 = 1
                goto L22
            L17:
                java.lang.String r1 = "F500|10035"
                boolean r1 = r8.equals(r1)
                if (r1 == 0) goto Lc
                r1 = 0
                goto L22
            L21:
                r1 = -1
            L22:
                java.lang.String r2 = ","
                switch(r1) {
                    case 0: goto Lc0;
                    case 1: goto L92;
                    default: goto L27;
                }
            L27:
                int r1 = r7.appId
                java.lang.StringBuffer r1 = r0.append(r1)
                java.lang.StringBuffer r1 = r1.append(r2)
                int r3 = r7.scene
                java.lang.StringBuffer r1 = r1.append(r3)
                java.lang.StringBuffer r1 = r1.append(r2)
                java.text.SimpleDateFormat r3 = com.android.server.location.vcode.TaskAppWeakSig.AppWeakEvent.mFormat
                java.util.Date r4 = new java.util.Date
                long r5 = r7.startTime
                r4.<init>(r5)
                java.lang.String r3 = r3.format(r4)
                java.lang.StringBuffer r1 = r1.append(r3)
                java.lang.StringBuffer r1 = r1.append(r2)
                long r3 = r7.startTime
                java.lang.StringBuffer r1 = r1.append(r3)
                java.lang.StringBuffer r1 = r1.append(r2)
                long r3 = r7.stopTime
                java.lang.StringBuffer r1 = r1.append(r3)
                java.lang.StringBuffer r1 = r1.append(r2)
                long r3 = r7.dur
                java.lang.StringBuffer r1 = r1.append(r3)
                java.lang.StringBuffer r1 = r1.append(r2)
                double r3 = r7.lon
                java.lang.StringBuffer r1 = r1.append(r3)
                java.lang.StringBuffer r1 = r1.append(r2)
                double r3 = r7.lat
                java.lang.StringBuffer r1 = r1.append(r3)
                java.lang.StringBuffer r1 = r1.append(r2)
                boolean r3 = r7.isNetworkTrace
                java.lang.StringBuffer r1 = r1.append(r3)
                java.lang.StringBuffer r1 = r1.append(r2)
                boolean r2 = r7.hasOutdoorMove
                r1.append(r2)
                goto Lf8
            L92:
                int r1 = r7.appId
                java.lang.StringBuffer r1 = r0.append(r1)
                java.lang.StringBuffer r1 = r1.append(r2)
                int r3 = r7.scene
                java.lang.StringBuffer r1 = r1.append(r3)
                java.lang.StringBuffer r1 = r1.append(r2)
                long r3 = r7.startTime
                java.lang.StringBuffer r1 = r1.append(r3)
                java.lang.StringBuffer r1 = r1.append(r2)
                long r3 = r7.stopTime
                java.lang.StringBuffer r1 = r1.append(r3)
                java.lang.StringBuffer r1 = r1.append(r2)
                long r2 = r7.dur
                r1.append(r2)
                goto Lf8
            Lc0:
                int r1 = r7.appId
                java.lang.StringBuffer r1 = r0.append(r1)
                java.lang.StringBuffer r1 = r1.append(r2)
                int r3 = r7.scene
                java.lang.StringBuffer r1 = r1.append(r3)
                java.lang.StringBuffer r1 = r1.append(r2)
                long r3 = r7.startTime
                java.lang.StringBuffer r1 = r1.append(r3)
                java.lang.StringBuffer r1 = r1.append(r2)
                long r3 = r7.dur
                java.lang.StringBuffer r1 = r1.append(r3)
                java.lang.StringBuffer r1 = r1.append(r2)
                double r3 = r7.lon
                java.lang.StringBuffer r1 = r1.append(r3)
                java.lang.StringBuffer r1 = r1.append(r2)
                double r2 = r7.lat
                r1.append(r2)
            Lf8:
                java.lang.String r1 = r0.toString()
                return r1
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.location.vcode.TaskAppWeakSig.AppWeakEvent.getDetailStr(java.lang.String):java.lang.String");
        }

        public String getDetailStr() {
            return getDetailStr("");
        }

        public String toString() {
            StringBuffer sb = new StringBuffer();
            sb.append("[AppWeakEvent]").append(getDetailStr());
            return sb.toString();
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:14:0x0029  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    protected static int getAppIdByPackageName(java.lang.String r4) {
        /*
            int r0 = r4.hashCode()
            r1 = 1
            r2 = 2
            r3 = -1
            switch(r0) {
                case -103524794: goto L1f;
                case 744792033: goto L15;
                case 1254578009: goto Lb;
                default: goto La;
            }
        La:
            goto L29
        Lb:
            java.lang.String r0 = "com.autonavi.minimap"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto La
            r0 = 0
            goto L2a
        L15:
            java.lang.String r0 = "com.baidu.BaiduMap"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto La
            r0 = r1
            goto L2a
        L1f:
            java.lang.String r0 = "com.tencent.map"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto La
            r0 = r2
            goto L2a
        L29:
            r0 = r3
        L2a:
            switch(r0) {
                case 0: goto L31;
                case 1: goto L30;
                case 2: goto L2e;
                default: goto L2d;
            }
        L2d:
            return r3
        L2e:
            r0 = 3
            return r0
        L30:
            return r1
        L31:
            return r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.location.vcode.TaskAppWeakSig.getAppIdByPackageName(java.lang.String):int");
    }

    protected static String getPackageNameByAppId(int appId) {
        switch (appId) {
            case 1:
                return MAP_BAIDU;
            case 2:
                return MAP_AMAP;
            case 3:
                return MAP_TENCENT;
            default:
                return "unknwon";
        }
    }
}
