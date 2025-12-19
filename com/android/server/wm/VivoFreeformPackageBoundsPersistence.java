package com.android.server.wm;

import android.graphics.Rect;
import android.os.Bundle;
import android.util.ArrayMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeformPackageBoundsPersistence {
    public static final String FREEFORM_BOUNDS_BOTTOM = "freeform_bounds_bottom";
    public static final String FREEFORM_BOUNDS_LEFT = "freeform_bounds_eft";
    public static final String FREEFORM_BOUNDS_RIGHT = "freeform_bounds_right";
    public static final String FREEFORM_BOUNDS_TOP = "freeform_bounds_top";
    public static final String FREEFORM_DENSITY = "freeform_density";
    public static final String FREEFORM_DISPLAY_ID = "freeform_display_id";
    public static final String FREEFORM_LANDSCAPE_MODE = "freeform_landscape_mode";
    public static final String FREEFORM_MINIMIZED_STATE = "freeform_minimized_state";
    public static final String FREEFORM_PACKAGE_NAME = "freeform_package_name";
    public static final String FREEFORM_USER_ID = "freeform_user_id";
    private static final String TAG = "VivoFreeformPackageBoundsPersistence";
    private static VivoFreeformPackageBoundsPersistence sVivoFreeformPackageBoundsPersistence;
    private final Map<PkgBoundsKey, PkgBoundsInfo> mPkgInfoMap = new ConcurrentHashMap();
    private final WindowManagerService mWMService;

    public static VivoFreeformPackageBoundsPersistence getInstance(WindowManagerService windowManagerService) {
        if (sVivoFreeformPackageBoundsPersistence == null) {
            synchronized (VivoFreeformPackageBoundsPersistence.class) {
                if (sVivoFreeformPackageBoundsPersistence == null) {
                    sVivoFreeformPackageBoundsPersistence = new VivoFreeformPackageBoundsPersistence(windowManagerService);
                }
            }
        }
        return sVivoFreeformPackageBoundsPersistence;
    }

    private VivoFreeformPackageBoundsPersistence(WindowManagerService windowManagerService) {
        this.mWMService = windowManagerService;
        this.mPkgInfoMap.clear();
    }

    public void buildPackageBoundsPersistenceMap(List<Bundle> packageBoundsList) {
        if (packageBoundsList == null || packageBoundsList.isEmpty()) {
            return;
        }
        this.mPkgInfoMap.clear();
        for (Bundle packageBoundsBundle : packageBoundsList) {
            String pkgName = packageBoundsBundle.getString(FREEFORM_PACKAGE_NAME, "defaultPkg");
            int userId = packageBoundsBundle.getInt(FREEFORM_USER_ID, -1);
            int displayId = packageBoundsBundle.getInt(FREEFORM_DISPLAY_ID, -1);
            if ("defaultPkg".equals(pkgName) || userId == -1 || displayId == -1) {
                VSlog.d(TAG, "buildPackageBoundsPersistenceMap skip element: " + packageBoundsBundle);
            } else {
                int left = packageBoundsBundle.getInt(FREEFORM_BOUNDS_LEFT);
                int right = packageBoundsBundle.getInt(FREEFORM_BOUNDS_RIGHT);
                int top = packageBoundsBundle.getInt(FREEFORM_BOUNDS_TOP);
                int bottom = packageBoundsBundle.getInt(FREEFORM_BOUNDS_BOTTOM);
                boolean isLandscapeMode = packageBoundsBundle.getBoolean(FREEFORM_LANDSCAPE_MODE);
                int density = packageBoundsBundle.getInt(FREEFORM_DENSITY);
                PkgBoundsKey pkgBoundsKey = new PkgBoundsKey(pkgName, userId, displayId);
                PkgBoundsInfo pkgBoundsInfo = new PkgBoundsInfo(new Rect(left, top, right, bottom), isLandscapeMode, density);
                this.mPkgInfoMap.put(pkgBoundsKey, pkgBoundsInfo);
            }
        }
        VSlog.d(TAG, "buildPackageBoundsPersistenceMap: " + this.mPkgInfoMap);
    }

    public PkgBoundsInfo getPersistencePackageBoundsInfo(PkgBoundsKey pkgBoundsKey) {
        if (this.mPkgInfoMap.containsKey(pkgBoundsKey)) {
            return this.mPkgInfoMap.get(pkgBoundsKey);
        }
        return null;
    }

    public void updatePersistencePackageBoundsInfo(PkgBoundsKey pkgBoundsKey, PkgBoundsInfo pkgBoundsInfo) {
        Map<PkgBoundsKey, PkgBoundsInfo> mayChangMap = new ArrayMap<>();
        mayChangMap.put(pkgBoundsKey, pkgBoundsInfo);
        updatePersistencePackageBoundsInfo(mayChangMap);
    }

    public void updatePersistencePackageBoundsInfo(Map<PkgBoundsKey, PkgBoundsInfo> mayChangMap) {
        VSlog.d(TAG, "updatePersistencePackageBoundsInfo may change:" + mayChangMap);
        Map<PkgBoundsKey, PkgBoundsInfo> changedMap = new ArrayMap<>();
        for (Map.Entry<PkgBoundsKey, PkgBoundsInfo> entry : mayChangMap.entrySet()) {
            PkgBoundsKey pkgBoundsKey = entry.getKey();
            PkgBoundsInfo pkgBoundsInfo = entry.getValue();
            if (pkgBoundsKey == null || pkgBoundsKey.mPkgName == null || pkgBoundsKey.mUserId < 0 || pkgBoundsKey.mDisplayId < 0) {
                VSlog.d(TAG, "updatePersistencePackageBoundsInfo skip : pkgBoundsKey = " + pkgBoundsKey + ", pkgBoundsInfo = " + pkgBoundsInfo);
            } else {
                PkgBoundsInfo storedPkgBoundsInfo = this.mPkgInfoMap.get(pkgBoundsKey);
                if (storedPkgBoundsInfo != null && storedPkgBoundsInfo.equals(pkgBoundsInfo)) {
                    VSlog.d(TAG, "updatePersistencePackageBoundsInfo skip no change: pkgBoundsKey = " + pkgBoundsKey + ", pkgBoundsInfo = " + pkgBoundsInfo);
                } else {
                    this.mPkgInfoMap.put(pkgBoundsKey, pkgBoundsInfo);
                    changedMap.put(pkgBoundsKey, pkgBoundsInfo);
                }
            }
        }
        if (!changedMap.isEmpty()) {
            VSlog.d(TAG, "updatePersistencePackageBoundsInfo changed: " + changedMap);
            onVivoFreeformPersistenceMapChanged(changedMap);
        }
    }

    public void onVivoFreeformPersistenceMapChanged(Map<PkgBoundsKey, PkgBoundsInfo> changedMap) {
        Map<PkgBoundsKey, PkgBoundsInfo> syncMap;
        List<Bundle> bundleList = new ArrayList<>();
        if (changedMap != null) {
            syncMap = changedMap;
        } else {
            syncMap = this.mPkgInfoMap;
        }
        for (Map.Entry<PkgBoundsKey, PkgBoundsInfo> entry : syncMap.entrySet()) {
            PkgBoundsKey pkgBoundsKey = entry.getKey();
            PkgBoundsInfo pkgBoundsInfo = entry.getValue();
            Bundle bundle = new Bundle();
            bundle.putString(FREEFORM_PACKAGE_NAME, pkgBoundsKey.mPkgName);
            bundle.putInt(FREEFORM_USER_ID, pkgBoundsKey.mUserId);
            bundle.putInt(FREEFORM_DISPLAY_ID, pkgBoundsKey.mDisplayId);
            bundle.putInt(FREEFORM_BOUNDS_LEFT, pkgBoundsInfo.mBounds.left);
            bundle.putInt(FREEFORM_BOUNDS_TOP, pkgBoundsInfo.mBounds.top);
            bundle.putInt(FREEFORM_BOUNDS_RIGHT, pkgBoundsInfo.mBounds.right);
            bundle.putInt(FREEFORM_BOUNDS_BOTTOM, pkgBoundsInfo.mBounds.bottom);
            bundle.putBoolean(FREEFORM_LANDSCAPE_MODE, pkgBoundsInfo.mIsLandscapeFreeformMode);
            bundle.putInt(FREEFORM_DENSITY, pkgBoundsInfo.mDensity);
            bundleList.add(bundle);
        }
        if (!bundleList.isEmpty()) {
            this.mWMService.onVivoFreeformPersistenceMapChanged(bundleList);
        }
    }

    public static class PkgBoundsKey {
        public int mDisplayId;
        public String mPkgName;
        public int mUserId;

        public PkgBoundsKey(String pkgName, int userId, int displayId) {
            this.mPkgName = pkgName;
            this.mUserId = userId;
            this.mDisplayId = displayId;
        }

        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (obj == null || getClass() != obj.getClass()) {
                return false;
            }
            PkgBoundsKey that = (PkgBoundsKey) obj;
            if (this.mUserId == that.mUserId && this.mPkgName != null && this.mPkgName.equals(that.mPkgName) && this.mDisplayId == that.mDisplayId) {
                return true;
            }
            return false;
        }

        public int hashCode() {
            return Objects.hash(this.mPkgName, Integer.valueOf(this.mUserId), Integer.valueOf(this.mDisplayId));
        }

        public String toString() {
            return "PkgBoundsKey{pkgName = " + this.mPkgName + ", userId = " + this.mUserId + ", displayId = " + this.mDisplayId + "}";
        }
    }

    public static class PkgBoundsInfo {
        public Rect mBounds;
        public int mDensity;
        public boolean mIsLandscapeFreeformMode;

        public PkgBoundsInfo(Rect bounds, boolean isLandscapeFreeformMode, int density) {
            this.mBounds = bounds;
            this.mIsLandscapeFreeformMode = isLandscapeFreeformMode;
            this.mDensity = density;
        }

        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (obj == null || getClass() != obj.getClass()) {
                return false;
            }
            PkgBoundsInfo that = (PkgBoundsInfo) obj;
            if (this.mBounds.equals(that.mBounds) && this.mIsLandscapeFreeformMode == that.mIsLandscapeFreeformMode && this.mDensity == that.mDensity) {
                return true;
            }
            return false;
        }

        public int hashCode() {
            return Objects.hash(this.mBounds, Boolean.valueOf(this.mIsLandscapeFreeformMode), Integer.valueOf(this.mDensity));
        }

        public String toString() {
            return "PkgBoundsInfo{bounds = " + this.mBounds + ", isLandscapeFreeformMode = " + this.mIsLandscapeFreeformMode + ", density = " + this.mDensity + "}";
        }
    }
}
