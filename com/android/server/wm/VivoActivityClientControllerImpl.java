package com.android.server.wm;

import android.content.Intent;
import android.os.IBinder;
import android.util.VivoMwUtils;
import com.android.server.uri.NeededUriGrants;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoActivityClientControllerImpl implements IVivoActivityClientController {
    static final String TAG = "VivoActivityClientControllerImpl";
    private ActivityClientController mActivityClientController;
    private long mHandle = -1;
    private ActivityTaskManagerService mService;

    public VivoActivityClientControllerImpl(ActivityClientController activityClientController, ActivityTaskManagerService activityTaskManagerService) {
        if (activityClientController == null) {
            VSlog.i(TAG, "activity client controller is " + activityClientController);
        }
        if (activityTaskManagerService == null) {
            VSlog.i(TAG, "activity task manager service is " + activityTaskManagerService);
        }
        this.mActivityClientController = activityClientController;
        this.mService = activityTaskManagerService;
    }

    public void dummy() {
        VSlog.i(TAG, "dummy, this=" + this);
    }

    public boolean onBackPressedForMultiLandscape(ActivityRecord r, Task tr, IBinder token) {
        if (tr != null && tr.inVivoMagicWindowingMode()) {
            if (VivoMwUtils.LOG_SWITCH) {
                VSlog.i(TAG, "magic meddle with BACK_PRESSED for " + r);
            }
            if (VivoMultiLandsWindowService.getInstance(r.getDisplayId()) != null && VivoMultiLandsWindowService.getInstance(r.getDisplayId()).onBackPressedForMultiLandscape(token)) {
                return true;
            }
            return false;
        }
        return false;
    }

    public void dispatchActivityLifeStateForMultiLandscape(ActivityRecord record, String state) {
        if (record == null || !"onResume".equals(state)) {
            VSlog.d(TAG, "dispatchActivityLifeStateForMultiLandscape error, reord is null or state is not onResume");
        } else if (VivoMultiLandsWindowService.getInstance(record.getDisplayId()) != null) {
            VivoMultiLandsWindowService.getInstance(record.getDisplayId()).dispatchActivityLifeStateForMultiLandscape(record, state);
        }
    }

    public boolean redirectFinishForAe(ActivityRecord r) {
        ActivityRecord topAdjacentAr;
        if (r != null && r.mIsMenuBreak && r.getTaskFragment() != null && r.getTaskFragment().isEmbedded() && r.getTaskFragment().getAdjacentTaskFragment() != null && r.getTaskFragment().getAdjacentTaskFragment().getChildCount() > 1 && (topAdjacentAr = r.getTaskFragment().getAdjacentTaskFragment().getTopNonFinishingActivity()) != null) {
            topAdjacentAr.finishIfPossible(0, (Intent) null, (NeededUriGrants) null, "redirect-app-request", true);
            return true;
        }
        return false;
    }

    public boolean moveTaskToBackForAeIfPossible(ActivityRecord r) {
        if (r != null && r.getTask() != null && r.getTaskFragment() != null && r.getTaskFragment().isEmbedded() && r.getTaskFragment().getAdjacentTaskFragment() != null && r.getTaskFragment().getAdjacentTaskFragment().mIsMenuTf && r.getTaskFragment().getChildCount() == 1) {
            ActivityRecord bot = r.getTask().getBottomMostActivity();
            if (bot == r || bot == r.getTaskFragment().getAdjacentTaskFragment().getTopNonFinishingActivity()) {
                r.getTask().moveTaskToBack(r.getTask());
                return true;
            }
            return false;
        }
        return false;
    }

    public boolean redirectFinishForMlands(ActivityRecord ar) {
        VivoMultiLandsWindowService mlandsService;
        if (ar == null || (mlandsService = VivoMultiLandsWindowService.getInstance(ar.getDisplayId())) == null || !mlandsService.isUnAssociation(ar) || ar.finishing || !mlandsService.isSlave(ar) || mlandsService.getActvityByPosition(ar, 2, 1) != null || mlandsService.getActvityByPosition(ar, 1, 1) == null) {
            return false;
        }
        VSlog.i(TAG, "redirect finish for ar = " + ar);
        ar.finishIfPossible(0, (Intent) null, (NeededUriGrants) null, "ml-redirect-app-request", true);
        return true;
    }

    public boolean interceptFinishForMlands(ActivityRecord r) {
        VivoMultiLandsWindowService mlandsService;
        if (r == null || (mlandsService = VivoMultiLandsWindowService.getInstance(r.getDisplayId())) == null || !mlandsService.isUnAssociation(r)) {
            return false;
        }
        return mlandsService.interceptFinishForMlands(r);
    }
}
