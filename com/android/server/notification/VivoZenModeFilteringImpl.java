package com.android.server.notification;

import android.app.NotificationManager;
import android.content.Context;
import android.os.FtBuild;
import android.util.FtFeature;
import com.android.server.multilandswin.VivoMultiLandsConstants;

/* loaded from: classes.dex */
public class VivoZenModeFilteringImpl implements IVivoZenModeFiltering {
    private static final String TAG = "ZenModeHelper";
    private final Context mContext;
    private final boolean mSupportFocusMode;
    private final ZenModeFiltering mZenModeFiltering;
    private ZenModeHelper mZenModeHelper;

    public VivoZenModeFilteringImpl(ZenModeFiltering filtering, Context context) {
        this.mZenModeFiltering = filtering;
        this.mContext = context;
        String isSupportFocusMode = FtFeature.getFeatureAttribute("vivo.opt.notification.focusmode", VivoMultiLandsConstants.CLIENT_ENABLE, "true");
        this.mSupportFocusMode = FtFeature.isFeatureSupport("vivo.opt.notification.focusmode") && !FtBuild.isOverSeas() && "true".equals(isSupportFocusMode);
    }

    public void setZenModeHelper(ZenModeHelper helper) {
        this.mZenModeHelper = helper;
    }

    public boolean isPriorityApp(NotificationRecord r, NotificationManager.Policy policy) {
        return policy.allowPriorityChannels() && ((r.getPackagePriority() == 2 && IVivoZenModeFiltering.IS_TIER_VOS) || isPkgPriority(r, policy));
    }

    private boolean isPkgPriority(NotificationRecord r, NotificationManager.Policy policy) {
        if (this.mSupportFocusMode) {
            boolean priorityInZenMode = r.getPackagePriority() == 2 && policy.getFocusMode() == 0 && !policy.mNotAllowInterception;
            boolean priorityInOtherFocusMode = !policy.mNotAllowInterception && this.mZenModeHelper.mConfig.getAllowedPackages().contains(new StringBuilder().append(r.getSbn().getUid()).append("::").append(r.getSbn().getPackageName()).toString());
            return priorityInZenMode || priorityInOtherFocusMode;
        }
        boolean priorityInZenMode2 = policy.mNotAllowInterception;
        return !priorityInZenMode2 && r.getPackagePriority() == 2;
    }

    public boolean shouldIntercept(NotificationManager.Policy policy, NotificationRecord r) {
        return (policy.mNotAllowInterception && !IVivoZenModeFiltering.IS_TIER_VOS) || "com.tencent.mm".equals(r.getSbn().getPackageName());
    }

    public boolean containsDesignatedContacts(boolean isCall) {
        return this.mZenModeHelper.getAllowedContacts(isCall) != null && this.mZenModeHelper.getAllowedContacts(isCall).size() > 0;
    }
}
