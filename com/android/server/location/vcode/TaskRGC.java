package com.android.server.location.vcode;

import android.location.Address;
import android.location.Location;
import android.location.LocationResult;
import android.os.Bundle;
import java.util.List;

/* loaded from: classes.dex */
public class TaskRGC extends TaskBase {
    public static final float DISTANCE_THREDSHOLD = 20.0f;
    public static final long FLESH_TIME_THREDSHOLD = 300000;
    private static final String TAG = "TaskRGC";
    private static volatile TaskRGC sInstance = null;
    private Location mLastLoc;
    private Scene mLastScene;

    class Scene {
        public String address;
        public Location loc;
        public String scene;
        public long updateTime;

        Scene() {
        }
    }

    public static TaskRGC getInstance() {
        if (sInstance == null) {
            synchronized (TaskRGC.class) {
                if (sInstance == null) {
                    sInstance = new TaskRGC();
                }
            }
        }
        return sInstance;
    }

    private TaskRGC() {
    }

    public String getScene() {
        return (this.mLastScene != null && Math.abs(System.currentTimeMillis() - this.mLastScene.updateTime) <= FLESH_TIME_THREDSHOLD) ? this.mLastScene.scene : "";
    }

    public void onReportLocation(String providerName, LocationResult locationResult) {
        Location loc;
        if (locationResult != null && (loc = locationResult.get(0)) != null) {
            this.mLastLoc = loc;
            if (this.mLastScene != null && this.mLastLoc.distanceTo(this.mLastScene.loc) < 20.0f) {
                this.mLastScene.updateTime = System.currentTimeMillis();
            }
        }
    }

    public void getFromLocation(String packageName, double lat, double lon, List<Address> results) {
        String scene;
        if (results == null) {
            return;
        }
        long now = System.currentTimeMillis();
        Location loc = new Location("rgc");
        loc.setLatitude(lat);
        loc.setLongitude(lon);
        Scene newScene = new Scene();
        newScene.updateTime = now;
        newScene.loc = loc;
        for (Address address : results) {
            Bundle extra = address.getExtras();
            if (extra != null && (scene = extra.getString("scene")) != null && !scene.isEmpty()) {
                if (newScene.scene == null) {
                    newScene.scene = scene;
                    newScene.address = address.getAddressLine(0);
                }
                extra.remove("scene");
                if (extra.size() == 0) {
                    address.setExtras(null);
                } else {
                    address.setExtras(extra);
                }
                address.toString();
            }
        }
        if (this.mLastLoc != null && this.mLastLoc.distanceTo(loc) < 20.0f) {
            this.mLastScene = newScene;
        }
    }
}
