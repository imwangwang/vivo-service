package com.android.server.location;

import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.vcodetransbase.EventTransfer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public final class VivoNetworkLocationData {
    private static final int MAX_RESULT = 10;
    private static final long MAX_TIME_LIMIT = 500;
    private static final int MSG_GPS_LOCATION_CHANGED = 2;
    private static final int MSG_NETWORK_LOCATION_CHANGED = 3;
    private static final int MSG_STARTNAVIGATING = 0;
    private static final int MSG_WRITE_DATA = 1;
    private static final String TAG = "VivoNetworkLocationData";
    private Context mContext;
    private MyHandler mDCHandler;
    private Location mGpsLocation;
    private LocationManager mLocationManager;
    private Location mNetworkLocation;
    private Object mVCD;
    public static boolean DEBUG = false;
    private static boolean hasData = false;
    private static boolean navigating = false;
    private int count = 0;
    private long gpsUpdateTime = 0;
    private long nlpUpdateTime = 0;
    private NlpJsonWrapper mNlpJsonWrapper = null;
    private SimpleDateFormat mSdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
    private LocationListener mPassiveLocationListener = new LocationListener() { // from class: com.android.server.location.VivoNetworkLocationData.1
        @Override // android.location.LocationListener
        public void onLocationChanged(Location location) {
            if (VivoNetworkLocationData.this.count >= 10) {
                VivoNetworkLocationData.this.mLocationManager.removeUpdates(VivoNetworkLocationData.this.mPassiveLocationListener);
                return;
            }
            if (location.getProvider().equals("gps")) {
                long now = System.currentTimeMillis();
                Bundle bundle = new Bundle();
                bundle.putParcelable("gpsloc", location);
                bundle.putLong("gpstime", now);
                Message msg = VivoNetworkLocationData.this.mDCHandler.obtainMessage(2);
                msg.setData(bundle);
                VivoNetworkLocationData.this.mDCHandler.sendMessage(msg);
                return;
            }
            if (location.getProvider().equals("network")) {
                long now2 = System.currentTimeMillis();
                Bundle bundle2 = new Bundle();
                bundle2.putParcelable("nlploc", location);
                bundle2.putLong("nlptime", now2);
                Message msg2 = VivoNetworkLocationData.this.mDCHandler.obtainMessage(3);
                msg2.setData(bundle2);
                VivoNetworkLocationData.this.mDCHandler.sendMessage(msg2);
            }
        }

        @Override // android.location.LocationListener
        public void onStatusChanged(String provider, int status, Bundle extras) {
            if (VivoNetworkLocationData.DEBUG) {
                VLog.d(VivoNetworkLocationData.TAG, "onStatusChanged : provider" + provider + "status:" + status + "extras" + extras.toString());
            }
        }

        @Override // android.location.LocationListener
        public void onProviderEnabled(String provider) {
            if (VivoNetworkLocationData.DEBUG) {
                VLog.d(VivoNetworkLocationData.TAG, "onProviderEnabled : provider" + provider);
            }
        }

        @Override // android.location.LocationListener
        public void onProviderDisabled(String provider) {
            if (VivoNetworkLocationData.DEBUG) {
                VLog.d(VivoNetworkLocationData.TAG, "onProviderDisabled : provider" + provider);
            }
        }
    };

    public VivoNetworkLocationData(Context context) {
        this.mContext = null;
        this.mVCD = null;
        this.mDCHandler = null;
        this.mContext = context;
        this.mVCD = getVCD(context);
        this.mLocationManager = (LocationManager) context.getSystemService("location");
        this.mDCHandler = new MyHandler(VivoLocThread.getInstance().getBigdataLooper());
    }

    private Object getVCD(Context context) {
        return null;
    }

    private class MyHandler extends Handler {
        public MyHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws JSONException {
            if (msg == null) {
            }
            switch (msg.what) {
                case 0:
                    VivoNetworkLocationData.hasData = false;
                    VivoNetworkLocationData.this.count = 0;
                    VivoNetworkLocationData.this.gpsUpdateTime = 0L;
                    VivoNetworkLocationData.this.nlpUpdateTime = 0L;
                    VivoNetworkLocationData.this.mNlpJsonWrapper = VivoNetworkLocationData.this.new NlpJsonWrapper(System.currentTimeMillis());
                    VivoNetworkLocationData.navigating = true;
                    break;
                case 1:
                    VivoNetworkLocationData.this.writeData();
                    VivoNetworkLocationData.navigating = false;
                    break;
                case 2:
                    if (VivoNetworkLocationData.navigating) {
                        VivoNetworkLocationData.this.gpsUpdateTime = msg.getData().getLong("gpstime");
                        VivoNetworkLocationData.this.mGpsLocation = (Location) msg.getData().getParcelable("gpsloc");
                        if (VivoNetworkLocationData.this.nlpUpdateTime != 0 && VivoNetworkLocationData.this.gpsUpdateTime - VivoNetworkLocationData.this.nlpUpdateTime < 500 && VivoNetworkLocationData.this.gpsUpdateTime - VivoNetworkLocationData.this.nlpUpdateTime >= 0 && VivoNetworkLocationData.this.mGpsLocation.distanceTo(VivoNetworkLocationData.this.mNetworkLocation) > 0.01d && VivoNetworkLocationData.this.mNlpJsonWrapper != null) {
                            VivoNetworkLocationData.this.mNlpJsonWrapper.setLocation(VivoNetworkLocationData.this.mNetworkLocation, VivoNetworkLocationData.this.nlpUpdateTime, VivoNetworkLocationData.this.mGpsLocation, VivoNetworkLocationData.this.gpsUpdateTime);
                            VivoNetworkLocationData.this.nlpUpdateTime = 0L;
                            VivoNetworkLocationData.this.count++;
                            VivoNetworkLocationData.hasData = true;
                            break;
                        }
                    }
                    break;
                case 3:
                    if (VivoNetworkLocationData.navigating) {
                        VivoNetworkLocationData.this.nlpUpdateTime = msg.getData().getLong("nlptime");
                        VivoNetworkLocationData.this.mNetworkLocation = (Location) msg.getData().getParcelable("nlploc");
                        if (VivoNetworkLocationData.this.gpsUpdateTime != 0 && VivoNetworkLocationData.this.nlpUpdateTime - VivoNetworkLocationData.this.gpsUpdateTime < 500 && VivoNetworkLocationData.this.nlpUpdateTime - VivoNetworkLocationData.this.gpsUpdateTime >= 0 && VivoNetworkLocationData.this.mNetworkLocation.distanceTo(VivoNetworkLocationData.this.mGpsLocation) > 0.01d && VivoNetworkLocationData.this.mNlpJsonWrapper != null) {
                            VivoNetworkLocationData.this.mNlpJsonWrapper.setLocation(VivoNetworkLocationData.this.mNetworkLocation, VivoNetworkLocationData.this.nlpUpdateTime, VivoNetworkLocationData.this.mGpsLocation, VivoNetworkLocationData.this.gpsUpdateTime);
                            VivoNetworkLocationData.this.gpsUpdateTime = 0L;
                            VivoNetworkLocationData.this.count++;
                            VivoNetworkLocationData.hasData = true;
                            break;
                        }
                    }
                    break;
            }
        }
    }

    private class LocationDiff {
        private static final String KEY_DIFF = "diff";
        private static final String KEY_GPS = "gps";
        private static final String KEY_NLP = "nlp";
        private JSONArray arr = new JSONArray();

        public LocationDiff() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void addLocation(Location nlploc, long nlptime, Location gpsloc, long gpstime) throws JSONException {
            try {
                JSONObject o = new JSONObject();
                String nlp = nlploc.getAccuracy() + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoNetworkLocationData.this.mSdf.format(new Date(nlptime)) + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoNetworkLocationData.this.mSdf.format(new Date(nlploc.getTime()));
                String gps = gpsloc.getAccuracy() + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoNetworkLocationData.this.mSdf.format(new Date(gpstime)) + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoNetworkLocationData.this.mSdf.format(new Date(gpsloc.getTime()));
                String diff = nlploc.distanceTo(gpsloc) + VivoWmsFoldUiUtil.COMMA_SEPARATOR + (nlptime - gpstime);
                if (VivoNetworkLocationData.DEBUG) {
                    VLog.d(VivoNetworkLocationData.TAG, "addLocation");
                }
                o.put(KEY_NLP, nlp);
                o.put(KEY_GPS, gps);
                o.put(KEY_DIFF, diff);
                this.arr.put(o);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        public JSONArray getJsonArray() {
            return this.arr;
        }
    }

    private class NlpJsonWrapper {
        private static final String KEY_LOCATION_DIFF = "loc_diff";
        private static final String KEY_START = "start";
        private static final String KEY_STOP = "stop";
        private LocationDiff mLocationDiff;
        private long startTime;
        private long stopTime = 0;

        public NlpJsonWrapper(long startTime) {
            this.startTime = startTime;
            this.mLocationDiff = VivoNetworkLocationData.this.new LocationDiff();
        }

        public void setLocation(Location nlpLocation, long nlpTime, Location gpsLocation, long gpsTime) throws JSONException {
            this.mLocationDiff.addLocation(nlpLocation, nlpTime, gpsLocation, gpsTime);
        }

        public String toJsonString() throws JSONException {
            JSONObject obj = new JSONObject();
            try {
                obj.put(KEY_START, VivoNetworkLocationData.this.mSdf.format(Long.valueOf(this.startTime)));
                obj.put(KEY_LOCATION_DIFF, this.mLocationDiff.getJsonArray());
                obj.put(KEY_STOP, VivoNetworkLocationData.this.mSdf.format(Long.valueOf(this.stopTime)));
                return obj.toString();
            } catch (JSONException je) {
                VLog.d(VivoNetworkLocationData.TAG, "toJsonString got exception:" + je.getMessage());
                return "{}";
            }
        }

        public HashMap<String, String> getMapResult() {
            HashMap<String, String> mapResult = new HashMap<>();
            mapResult.put("uuid", UUID.randomUUID().toString());
            mapResult.put(KEY_START, VivoNetworkLocationData.this.mSdf.format(Long.valueOf(this.startTime)));
            mapResult.put(KEY_LOCATION_DIFF, this.mLocationDiff.getJsonArray().toString());
            mapResult.put(KEY_STOP, VivoNetworkLocationData.this.mSdf.format(Long.valueOf(this.stopTime)));
            return mapResult;
        }
    }

    public void startNavigating() {
        if (DEBUG) {
            VLog.d(TAG, "startNavigating");
        }
        this.mDCHandler.removeMessages(1);
        this.mLocationManager.requestLocationUpdates("passive", 0L, 0.0f, this.mPassiveLocationListener);
        this.mDCHandler.sendEmptyMessage(0);
    }

    public void stopNavigating() {
        if (DEBUG) {
            VLog.d(TAG, "stopNavigating");
        }
        this.mLocationManager.removeUpdates(this.mPassiveLocationListener);
        this.mDCHandler.sendEmptyMessage(1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void writeData() throws JSONException {
        if (hasData && this.mNlpJsonWrapper != null) {
            HashMap<String, String> params = new HashMap<>(1);
            this.mNlpJsonWrapper.stopTime = System.currentTimeMillis();
            String content = this.mNlpJsonWrapper.toJsonString();
            params.put("info", content);
            HashMap<String, String> params1 = this.mNlpJsonWrapper.getMapResult();
            EventTransfer.getInstance().singleEvent("F500", "F500|10007", System.currentTimeMillis(), 0L, params1);
            VivoLocationDebugPanel.getInstance().reportVCode("F500|10007", params1);
            if (DEBUG) {
                VLog.d(TAG, "writeData content:" + content);
            }
        } else if (DEBUG) {
            VLog.d(TAG, "writeData mNlpJsonWrapper=" + (this.mNlpJsonWrapper == null ? "Null" : "NotNull") + " hasData=" + hasData);
        }
        this.mNlpJsonWrapper = null;
    }
}
