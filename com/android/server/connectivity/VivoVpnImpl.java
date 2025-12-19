package com.android.server.connectivity;

import android.content.Context;
import android.content.pm.UserInfo;
import android.os.UserManager;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import vivo.util.CloneUserUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoVpnImpl implements IVivoVpn {
    private static final String TAG = "VivoVpnImpl";
    private Context mContext;
    private UserManager mUserManager;
    private VivoNetEvolve mVNE;
    private Vpn mVpn;

    public VivoVpnImpl(Context context, Vpn vpn) {
        this.mContext = context;
        this.mVpn = vpn;
        this.mUserManager = UserManager.get(this.mContext);
        this.mVNE = VivoNetEvolve.getInstance(this.mContext);
    }

    public boolean isUserRestricted(UserInfo user) {
        if (this.mUserManager != null && this.mUserManager.isDoubleAppUserExist() && CloneUserUtils.isCloneUser(user)) {
            return true;
        }
        return false;
    }

    public void startVpnQualityTracking() {
        if (this.mVNE != null) {
            this.mVNE.startVpnqualTracking(this.mVpn);
        }
    }

    public void stopVpnQualityTracking() {
        if (this.mVNE != null) {
            this.mVNE.stopVpnqualTracking(this.mVpn);
        }
    }

    private static void log(String s) {
        VSlog.d(TAG, s);
    }
}
