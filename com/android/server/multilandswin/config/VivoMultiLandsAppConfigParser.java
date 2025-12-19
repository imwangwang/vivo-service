package com.android.server.multilandswin.config;

import android.graphics.Color;
import android.text.TextUtils;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoMultiLandsAppConfigParser {
    private static final String TAG = "VivoMultiLandsAppConfig";

    public VivoMultiLandsAppConfig parseAppConfig(String name, boolean enable, String content, boolean isvirtual) throws Exception {
        int mode;
        boolean videoAutoFullscreen;
        boolean isDraggable;
        String attachedPage;
        Map<String, String> windowGravity;
        Map<String, Set<String>> activityPairs;
        boolean isSupportAppTaskSplitScreen;
        boolean isScaleEnable;
        boolean isDoubleResume;
        int splitBarColor;
        int backgroundDimColor;
        int backgroundLineColor;
        boolean statusBarVisible;
        boolean isRelaunchForResizing;
        int mode2;
        JSONArray lockSideActs;
        JSONObject activities;
        int side;
        boolean isDraggable2;
        int mode3;
        JSONArray actions;
        String[] pages;
        int i;
        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(content)) {
            return null;
        }
        ArrayList<String> mainPages = new ArrayList<>();
        ArrayList<String> transActList = new ArrayList<>();
        ArrayList<String> fullscreenActList = new ArrayList<>();
        ArrayList<String> taskSplitActList = new ArrayList<>();
        ArrayList<String> destroyActlist = new ArrayList<>();
        Map<String, Integer> lockSideActivityMap = new HashMap<>();
        Map<String, Set<String>> activityPairs2 = new HashMap<>();
        Map<String, String> windowGravity2 = new HashMap<>();
        boolean videoAutoFullscreen2 = false;
        boolean isDraggable3 = true;
        int splitBarColor2 = VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR;
        int backgroundDimColor2 = VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR;
        int backgroundLineColor2 = VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR;
        if (isvirtual) {
            splitBarColor2 = VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR_VIRTUAL;
            backgroundDimColor2 = VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR_VIRTUAL;
            backgroundLineColor2 = VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR_VIRTUAL;
        }
        JSONObject origin = new JSONObject(content);
        String attachedPage2 = null;
        int mode4 = verifyMode(origin.optInt("mode", 1));
        JSONArray actions2 = origin.optJSONArray(VivoMultiLandsConstants.ACTION);
        if (actions2 == null || actions2.length() <= 0) {
            mode = mode4;
            videoAutoFullscreen = false;
            isDraggable = true;
            attachedPage = null;
        } else {
            int i2 = 0;
            while (true) {
                videoAutoFullscreen = videoAutoFullscreen2;
                if (i2 >= actions2.length()) {
                    break;
                }
                JSONObject action = actions2.optJSONObject(i2);
                if (action == null) {
                    mode3 = mode4;
                    isDraggable2 = isDraggable3;
                    actions = actions2;
                } else {
                    isDraggable2 = isDraggable3;
                    if (action.has(VivoMultiLandsConstants.ACTIVITY_PAGES)) {
                        String main = action.optString(VivoMultiLandsConstants.ACTIVITY_PAGES);
                        actions = actions2;
                        String attachedPage3 = action.optString(VivoMultiLandsConstants.ACTIVITY_ATTACHED_PAGE);
                        if (TextUtils.isEmpty(main) || TextUtils.isEmpty(attachedPage3)) {
                            mode3 = mode4;
                            attachedPage2 = attachedPage3;
                        } else {
                            attachedPage2 = attachedPage3;
                            String[] pages2 = main.split(";");
                            if (!main.contains(VivoWmsFoldUiUtil.COMMA_SEPARATOR)) {
                                pages = pages2;
                            } else {
                                pages = main.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                            }
                            if (pages != null) {
                                int length = pages.length;
                                mode3 = mode4;
                                int mode5 = 0;
                                while (mode5 < length) {
                                    String page = pages[mode5];
                                    if (TextUtils.isEmpty(page)) {
                                        i = length;
                                    } else {
                                        i = length;
                                        mainPages.add(page.trim());
                                    }
                                    mode5++;
                                    length = i;
                                }
                            } else {
                                mode3 = mode4;
                            }
                        }
                    } else {
                        mode3 = mode4;
                        actions = actions2;
                        String from = action.optString("from");
                        String to = action.optString("to");
                        if (!TextUtils.isEmpty(from) && !TextUtils.isEmpty(to)) {
                            Set<String> toSet = activityPairs2.get(from);
                            if (toSet == null) {
                                toSet = new HashSet<>();
                                activityPairs2.put(from, toSet);
                            }
                            toSet.add(to);
                        }
                    }
                }
                i2++;
                videoAutoFullscreen2 = videoAutoFullscreen;
                isDraggable3 = isDraggable2;
                actions2 = actions;
                mode4 = mode3;
            }
            mode = mode4;
            isDraggable = isDraggable3;
            attachedPage = attachedPage2;
        }
        JSONObject activities2 = origin.optJSONObject("Activities");
        if (activities2 != null) {
            JSONArray trans = activities2.optJSONArray(VivoMultiLandsConstants.TRANS_ACTIVITIES);
            if (trans != null) {
                for (int i3 = 0; i3 < trans.length(); i3++) {
                    String tr = trans.optString(i3);
                    if (!TextUtils.isEmpty(tr)) {
                        transActList.add(tr);
                    }
                }
            }
            JSONArray fullscreen = activities2.optJSONArray(VivoMultiLandsConstants.FULL_SCREEN_ACTIVITIES);
            if (fullscreen != null) {
                int i4 = 0;
                while (true) {
                    JSONArray trans2 = trans;
                    if (i4 >= fullscreen.length()) {
                        break;
                    }
                    String fs = fullscreen.optString(i4);
                    if (!TextUtils.isEmpty(fs)) {
                        fullscreenActList.add(fs);
                    }
                    i4++;
                    trans = trans2;
                }
            }
            JSONArray tasksplit = activities2.optJSONArray("taskSplitActivities");
            if (tasksplit != null) {
                int i5 = 0;
                while (true) {
                    JSONArray fullscreen2 = fullscreen;
                    if (i5 >= tasksplit.length()) {
                        break;
                    }
                    String ts = tasksplit.optString(i5);
                    if (!TextUtils.isEmpty(ts)) {
                        taskSplitActList.add(ts);
                    }
                    i5++;
                    fullscreen = fullscreen2;
                }
            }
            JSONArray destroyActs = activities2.optJSONArray("destroyActivities");
            if (destroyActs != null) {
                int i6 = 0;
                while (true) {
                    JSONArray tasksplit2 = tasksplit;
                    if (i6 >= destroyActs.length()) {
                        break;
                    }
                    String da = destroyActs.optString(i6);
                    if (!TextUtils.isEmpty(da)) {
                        destroyActlist.add(da);
                    }
                    i6++;
                    tasksplit = tasksplit2;
                }
            }
            JSONArray lockSideActs2 = activities2.optJSONArray(VivoMultiLandsConstants.LOCK_SIDE_ACTIVITIES);
            if (lockSideActs2 != null) {
                int i7 = 0;
                while (true) {
                    JSONArray destroyActs2 = destroyActs;
                    if (i7 >= lockSideActs2.length()) {
                        break;
                    }
                    JSONObject item = lockSideActs2.getJSONObject(i7);
                    if (item == null) {
                        lockSideActs = lockSideActs2;
                        activities = activities2;
                    } else {
                        lockSideActs = lockSideActs2;
                        String itemName = item.optString("name");
                        activities = activities2;
                        String lockSide = item.optString(VivoMultiLandsConstants.LOCK_SIDE);
                        if (!TextUtils.isEmpty(itemName) && !TextUtils.isEmpty(lockSide)) {
                            if (VivoMultiLandsConstants.LOCK_SIDE_PRIMARY.equals(lockSide)) {
                                side = 0;
                            } else if (!VivoMultiLandsConstants.LOCK_SIDE_SECONDARY.equals(lockSide)) {
                                side = -1;
                            } else {
                                side = 1;
                            }
                            if (side != -1) {
                                lockSideActivityMap.put(itemName, Integer.valueOf(side));
                            }
                        }
                    }
                    i7++;
                    destroyActs = destroyActs2;
                    lockSideActs2 = lockSideActs;
                    activities2 = activities;
                }
            }
        }
        JSONObject ex = origin.optJSONObject(VivoMultiLandsConstants.EX);
        readWindowsGravity(windowGravity2, ex);
        if (ex == null) {
            windowGravity = windowGravity2;
            activityPairs = activityPairs2;
            isSupportAppTaskSplitScreen = false;
            isScaleEnable = false;
            isDoubleResume = false;
            splitBarColor = splitBarColor2;
            backgroundDimColor = backgroundDimColor2;
            backgroundLineColor = backgroundLineColor2;
            statusBarVisible = false;
            isRelaunchForResizing = false;
        } else {
            boolean isDraggable4 = Boolean.valueOf(ex.optString(VivoMultiLandsConstants.DRAGGABLE, "true")).booleanValue();
            boolean statusBarVisible2 = Boolean.valueOf(ex.optString(VivoMultiLandsConstants.STATUS_BAR_VISIBLE, "false")).booleanValue();
            boolean videoAutoFullscreen3 = Boolean.valueOf(ex.optString(VivoMultiLandsConstants.VIDEO_AUTO_FULLSCREEN, "false")).booleanValue();
            boolean isRelaunchForResizing2 = Boolean.valueOf(ex.optString(VivoMultiLandsConstants.IS_RELAUNCH_FOR_RESIZING, "false")).booleanValue();
            boolean isSupportAppTaskSplitScreen2 = Boolean.valueOf(ex.optString(VivoMultiLandsConstants.IS_SUPPORT_TASK_SPLIT_SCREEN, "false")).booleanValue();
            boolean isScaleEnable2 = Boolean.valueOf(ex.optString(VivoMultiLandsConstants.ROTATE_SCALE, "false")).booleanValue();
            boolean isDoubleResume2 = Boolean.valueOf(ex.optString(VivoMultiLandsConstants.DOUBLE_RESUME, "false")).booleanValue();
            String hexColor = ex.optString(VivoMultiLandsConstants.SPLIT_BAR_COLOR);
            isDraggable = isDraggable4;
            windowGravity = windowGravity2;
            activityPairs = activityPairs2;
            if (!TextUtils.isEmpty(hexColor)) {
                try {
                    splitBarColor2 = Color.parseColor(hexColor.replace("0x", "#"));
                } catch (Exception e) {
                    VSlog.w(TAG, "parse split color fail, package: " + name + ", color: " + hexColor);
                }
            }
            String hexColor2 = ex.optString(VivoMultiLandsConstants.BACKGROUND_DIM_COLOR);
            if (!TextUtils.isEmpty(hexColor2)) {
                try {
                    backgroundDimColor2 = Color.parseColor(hexColor2.replace("0x", "#"));
                } catch (Exception e2) {
                    VSlog.w(TAG, "parse split color fail, package: " + name + ", color: " + hexColor2);
                }
            }
            String hexColor3 = ex.optString(VivoMultiLandsConstants.BACKGROUND_LINE_DIM_COLOR);
            if (!TextUtils.isEmpty(hexColor3)) {
                try {
                    int backgroundLineColor3 = Color.parseColor(hexColor3.replace("0x", "#"));
                    isSupportAppTaskSplitScreen = isSupportAppTaskSplitScreen2;
                    isScaleEnable = isScaleEnable2;
                    isDoubleResume = isDoubleResume2;
                    splitBarColor = splitBarColor2;
                    backgroundDimColor = backgroundDimColor2;
                    backgroundLineColor = backgroundLineColor3;
                    statusBarVisible = statusBarVisible2;
                    isRelaunchForResizing = isRelaunchForResizing2;
                    videoAutoFullscreen = videoAutoFullscreen3;
                } catch (Exception e3) {
                    VSlog.w(TAG, "parse split color fail, package: " + name + ", color: " + hexColor3);
                }
            } else {
                isSupportAppTaskSplitScreen = isSupportAppTaskSplitScreen2;
                isScaleEnable = isScaleEnable2;
                isDoubleResume = isDoubleResume2;
                splitBarColor = splitBarColor2;
                backgroundDimColor = backgroundDimColor2;
                backgroundLineColor = backgroundLineColor2;
                statusBarVisible = statusBarVisible2;
                isRelaunchForResizing = isRelaunchForResizing2;
                videoAutoFullscreen = videoAutoFullscreen3;
            }
        }
        if (mode == 0) {
            mode2 = 2;
        } else {
            int mode6 = mode;
            if (mode6 != 1) {
                mode2 = mode6;
            } else {
                mode2 = 3;
            }
        }
        if (isScaleEnable) {
            isDraggable = false;
        }
        mainPages.remove(attachedPage);
        return new VivoMultiLandsAppConfig(name, enable, mode2, mainPages, attachedPage, transActList, activityPairs, fullscreenActList, taskSplitActList, destroyActlist, lockSideActivityMap, windowGravity, isDraggable, videoAutoFullscreen, statusBarVisible, isRelaunchForResizing, isSupportAppTaskSplitScreen, splitBarColor, backgroundDimColor, backgroundLineColor, isDoubleResume, isScaleEnable);
    }

    private int verifyMode(int mode) {
        if (mode == 0) {
            return mode;
        }
        return 1;
    }

    private void readWindowsGravity(Map<String, String> windowGravity, JSONObject ex) {
        JSONArray windows;
        if (ex == null || (windows = ex.optJSONArray(VivoMultiLandsConstants.WINDOWS_GRAVITY)) == null || windows.length() <= 0) {
            return;
        }
        for (int i = 0; i < windows.length(); i++) {
            JSONObject window = windows.optJSONObject(i);
            if (window != null) {
                String device = window.optString(VivoMultiLandsConstants.DEVICE_TYPE);
                String gravity = window.optString(VivoMultiLandsConstants.GRAVITY);
                if (TextUtils.isEmpty(device) || TextUtils.isEmpty(gravity)) {
                    return;
                } else {
                    windowGravity.put(device, gravity);
                }
            }
        }
    }
}
