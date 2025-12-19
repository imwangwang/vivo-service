package com.android.server.wm;

/* loaded from: classes.dex */
public class VivoEnsureActivitiesVisibleHelperImpl implements IVivoEnsureActivitiesVisibleHelper {
    public boolean updateVisibilityForMultiLandscape(ActivityRecord topToken, ActivityRecord token, boolean visible, EnsureActivitiesVisibleHelper visibleHelper) {
        if (token != null && VivoMultiLandsWindowService.getInstance(token.getDisplayId()) != null) {
            return VivoMultiLandsWindowService.getInstance(token.getDisplayId()).updateVisibilityForMultiLandscape(topToken, token, visible, visibleHelper);
        }
        return visible;
    }

    public boolean updateVisibilityForDragFull(ActivityRecord topToken, ActivityRecord token, boolean visible) {
        if (token != null && VivoMultiLandsWindowService.getInstance(token.getDisplayId()) != null) {
            return VivoMultiLandsWindowService.getInstance(token.getDisplayId()).updateVisibilityForDragFull(topToken, token, visible);
        }
        return visible;
    }
}
