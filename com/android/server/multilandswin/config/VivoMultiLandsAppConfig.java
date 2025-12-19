package com.android.server.multilandswin.config;

import android.os.Bundle;
import android.text.TextUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/* loaded from: classes.dex */
public class VivoMultiLandsAppConfig extends VivoMultiLandsBaseConfig {
    public static final int DEFAULT_SPLIT_BAR_COLOR = -16777216;
    public static final int DEFAULT_SPLIT_BAR_COLOR_VIRTUAL = 12895428;
    public static final int LOCK_SIDE_PRIMARY = 0;
    public static final int LOCK_SIDE_SECONDARY = 1;
    public static final int LOCK_SIDE_UNDEFINE = -1;
    private Map<String, Set<String>> activityPairs;
    private Bundle attachPageBundle;
    private String attachedPage;
    private int backgroundDimColor;
    private int backgroundLineColor;
    List<String> destroyActlist;
    private List<String> fullscreenActivities;
    boolean isRelaunchForResizing;
    boolean isSupportAppTaskSplitScreen;
    private Map<String, Integer> lockSideActivityMap;
    private List<String> mainPages;
    private String replaceAttachPage;
    private int splitBarColor;
    private boolean statusBarVisible;
    private boolean supportLock;
    List<String> taskSplitActList;
    private List<String> transActivities;
    private Map<String, String> windowsGravity;

    public VivoMultiLandsAppConfig(String packageName, boolean enable, int mode, List<String> mainPages, String attachedPage, List<String> transActivities, Map<String, Set<String>> activityPairs, List<String> fullscreenActivities, List<String> taskSplitActList, List<String> destroyActlist, Map<String, Integer> lockSideActivityMap, Map<String, String> windowsGravity, boolean isDraggable, boolean videoAutoFullScreen, boolean statusBarVisible, boolean isRelaunchForResizing, boolean isSupportAppTaskSplitScreen, int splitBarColor, int backgroundDimColor, int backgroundLineColor, boolean isDoubleResume, boolean isScaleEnable) {
        super(packageName, enable, mode, videoAutoFullScreen, isDraggable, false, isDoubleResume, isScaleEnable);
        this.supportLock = false;
        this.statusBarVisible = false;
        this.taskSplitActList = new ArrayList();
        this.destroyActlist = new ArrayList();
        if (this.mainPages == null) {
            this.mainPages = new ArrayList();
        }
        this.mainPages.clear();
        if (mainPages != null) {
            this.mainPages.addAll(mainPages);
        }
        this.attachedPage = attachedPage;
        if ("com.cctv.yangshipin.app.androidp".equals(packageName)) {
            this.mainPages.clear();
            this.attachedPage = null;
        }
        if (this.transActivities == null) {
            this.transActivities = new ArrayList();
        }
        this.transActivities.clear();
        if (transActivities != null) {
            this.transActivities.addAll(transActivities);
        }
        if (this.activityPairs == null) {
            this.activityPairs = new HashMap();
        }
        this.activityPairs.clear();
        if (activityPairs != null) {
            for (Map.Entry<String, Set<String>> entry : activityPairs.entrySet()) {
                String from = entry.getKey();
                Set<String> to = new HashSet<>(entry.getValue());
                this.activityPairs.put(from, to);
            }
        }
        if (this.fullscreenActivities == null) {
            this.fullscreenActivities = new ArrayList();
        }
        this.fullscreenActivities.clear();
        if (fullscreenActivities != null) {
            this.fullscreenActivities.addAll(fullscreenActivities);
        }
        if (this.taskSplitActList == null) {
            this.taskSplitActList = new ArrayList();
        }
        this.taskSplitActList.clear();
        if (taskSplitActList != null) {
            this.taskSplitActList.addAll(taskSplitActList);
        }
        if (this.destroyActlist == null) {
            this.destroyActlist = new ArrayList();
        }
        this.destroyActlist.clear();
        if (destroyActlist != null) {
            this.destroyActlist.addAll(destroyActlist);
        }
        if (this.lockSideActivityMap == null) {
            this.lockSideActivityMap = new HashMap();
        }
        this.lockSideActivityMap.clear();
        if (lockSideActivityMap != null) {
            this.lockSideActivityMap.putAll(lockSideActivityMap);
        }
        if (this.windowsGravity == null) {
            this.windowsGravity = new HashMap();
        }
        this.windowsGravity.clear();
        if (windowsGravity != null) {
            this.windowsGravity.putAll(windowsGravity);
        }
        this.statusBarVisible = statusBarVisible;
        this.splitBarColor = splitBarColor;
        this.backgroundDimColor = backgroundDimColor;
        this.backgroundLineColor = backgroundLineColor;
        this.isRelaunchForResizing = isRelaunchForResizing;
        this.isSupportAppTaskSplitScreen = isSupportAppTaskSplitScreen;
    }

    public VivoMultiLandsAppConfig(VivoMultiLandsBaseConfig config) {
        super(config);
        this.supportLock = false;
        this.statusBarVisible = false;
        this.taskSplitActList = new ArrayList();
        this.destroyActlist = new ArrayList();
        if (this.mainPages == null) {
            this.mainPages = new ArrayList();
        }
        this.mainPages.clear();
        if (this.transActivities == null) {
            this.transActivities = new ArrayList();
        }
        this.transActivities.clear();
        if (this.activityPairs == null) {
            this.activityPairs = new HashMap();
        }
        this.activityPairs.clear();
        if (this.fullscreenActivities == null) {
            this.fullscreenActivities = new ArrayList();
        }
        this.fullscreenActivities.clear();
        if (this.lockSideActivityMap == null) {
            this.lockSideActivityMap = new HashMap();
        }
        this.lockSideActivityMap.clear();
        if (this.windowsGravity == null) {
            this.windowsGravity = new HashMap();
        }
        this.windowsGravity.clear();
        if (this.taskSplitActList == null) {
            this.taskSplitActList = new ArrayList();
        }
        this.taskSplitActList.clear();
        if (this.destroyActlist == null) {
            this.destroyActlist = new ArrayList();
        }
        this.destroyActlist.clear();
    }

    @Override // com.android.server.multilandswin.config.VivoMultiLandsBaseConfig
    public int getType() {
        return 2;
    }

    @Override // com.android.server.multilandswin.config.VivoMultiLandsBaseConfig
    public boolean isEnable() {
        return this.enable;
    }

    public boolean isRelaunchingForResizing() {
        return this.isRelaunchForResizing;
    }

    public boolean isSupportAppTaskSplitScreen() {
        return this.isSupportAppTaskSplitScreen;
    }

    public boolean isNeedStartByNewTaskActivity(String curActivity) {
        return this.taskSplitActList.contains(curActivity);
    }

    public boolean isNeedDestroyWhenReplaceOnRight(String curActivity) {
        return this.destroyActlist.contains(curActivity);
    }

    public boolean isActivityPair(String from, String to) {
        Set<String> toSet;
        if (this.mode == 0 || TextUtils.isEmpty(from) || TextUtils.isEmpty(to) || (toSet = this.activityPairs.get(from)) == null) {
            return false;
        }
        return toSet.contains(to) || toSet.contains("*");
    }

    public boolean isActivityPairFrom(String from) {
        Set<String> toSet;
        return (this.mode == 0 || TextUtils.isEmpty(from) || (toSet = this.activityPairs.get(from)) == null || !toSet.contains("*")) ? false : true;
    }

    public boolean isMainPage(String cls) {
        return (TextUtils.isEmpty(cls) || TextUtils.isEmpty(this.attachedPage) || !this.mainPages.contains(cls)) ? false : true;
    }

    public List<String> getMainPages() {
        return this.mainPages;
    }

    public String getAttachedPage() {
        if (!TextUtils.isEmpty(this.replaceAttachPage)) {
            return this.replaceAttachPage;
        }
        return this.attachedPage;
    }

    public void replaceAttachPage(String replaceAttachPages, Bundle bundle) {
        this.replaceAttachPage = replaceAttachPages;
        this.attachPageBundle = bundle;
    }

    public Bundle getAttachedBundle() {
        return this.attachPageBundle;
    }

    public boolean isTransitActivity(String cls) {
        if (TextUtils.isEmpty(cls)) {
            return false;
        }
        return this.transActivities.contains(cls);
    }

    public boolean isFullScreenActivity(String cls) {
        if (TextUtils.isEmpty(cls)) {
            return false;
        }
        return this.fullscreenActivities.contains(cls);
    }

    public boolean isLockPrimary(String cls) {
        return !TextUtils.isEmpty(cls) && this.lockSideActivityMap.get(cls).intValue() == 0;
    }

    public boolean isSupportLock() {
        return this.supportLock;
    }

    public boolean isStatusBarVisible() {
        return this.statusBarVisible;
    }

    public int getSplitBarColor() {
        return this.splitBarColor;
    }

    public int getBackgroundDimColor() {
        return this.backgroundDimColor;
    }

    public int getBackgroundLineColor() {
        return this.backgroundLineColor;
    }

    public Map<String, String> getWindowsGravity() {
        return this.windowsGravity;
    }

    public int getWindowMode() {
        return this.mode;
    }

    @Override // com.android.server.multilandswin.config.VivoMultiLandsBaseConfig
    public String toString() {
        return "MultiLandsAppConfig{" + super.toString() + ", activityPairs=" + this.activityPairs + ", mainPages=" + this.mainPages + ", attachedPage='" + this.attachedPage + "', transActivities=" + this.transActivities + ", fullscreenActivities=" + this.fullscreenActivities + ", supportTaskSplitScreenActivities=" + this.taskSplitActList + ", destroyWhenReplacedOnRightActivities=" + this.destroyActlist + ", lockSideActivityMap=" + this.lockSideActivityMap + ", windowsGravity=" + this.windowsGravity + ", supportLock=" + this.supportLock + ", statusBarVisible=" + this.statusBarVisible + ", splitBarColor=" + Integer.toHexString(this.splitBarColor) + ", backgroundDimColor=" + Integer.toHexString(this.backgroundDimColor) + ", backgroundLineColor=" + Integer.toHexString(this.backgroundLineColor) + '}';
    }
}
