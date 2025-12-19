package com.android.server.net.watchlist.vivonetfuse;

import android.content.Context;
import android.net.INetd;
import android.net.util.NetdService;
import android.os.INetworkManagementService;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.Log;
import com.android.internal.net.IOemNetd;
import com.android.internal.telephony.ITelephony;
import com.android.internal.telephony.VivoTelephonyApiParams;
import com.android.server.net.watchlist.vivonetfuse.VivoAppStrategyJudger1;
import com.android.server.net.watchlist.vivonetfuse.VivoAppStrategyJudgerBase;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetworkFuseExecutor {
    private static final boolean DBG = true;
    private static final int EVENT_NET_FUSE_COLLECT = 38210007;
    static final String FUSE_FW_NAME = "networkfuse";
    static final int NETWORK_TYPE_MOBILE = 1;
    private static final int OP_CLEAR = 2;
    private static final int OP_FUSE = 0;
    private static final int OP_RECOVERY = 1;
    private ITelephony iTelephony;
    private Context mContext;
    private INetworkManagementService mNMService;
    private INetd mNetdService;
    private IOemNetd mOemNetdService;
    private static final String TAG = "VivoNetworkFuseExecutor";
    private static final boolean VDBG = Log.isLoggable(TAG, 2);
    private static final int[] CLEAR_UID = {0};
    public boolean mIsInTest = false;
    HashMap<Integer, VivoAppStrategyJudgerBase.ApplicationStrategy> mFuseUids = new HashMap<>();
    ArrayList<Integer> mForgroundUids = new ArrayList<>();

    public VivoNetworkFuseExecutor(Context mContext) {
        this.mContext = mContext;
    }

    public void execute(VivoAppStrategyJudgerBase.ApplicationStrategy applicationStrategy, int uid) {
        if (applicationStrategy instanceof VivoAppStrategyJudger1.ApplicationStrategy1) {
            VSlog.d(TAG, "execute fuse! UID:" + uid);
            this.mFuseUids.put(Integer.valueOf(uid), applicationStrategy);
            setFirewalltoNetd();
            vdc(applicationStrategy, uid, 0);
        }
    }

    private void setFirewalltoNetd() {
        if (VDBG) {
            VSlog.d(TAG, "my Fuse uids:" + this.mFuseUids.keySet());
        }
        if (VDBG) {
            VSlog.d(TAG, "my forground uids:" + this.mForgroundUids);
        }
        HashMap<Integer, VivoAppStrategyJudgerBase.ApplicationStrategy> finaluids = new HashMap<>();
        finaluids.putAll(this.mFuseUids);
        finaluids.keySet().removeAll(this.mForgroundUids);
        if (VDBG) {
            VSlog.d(TAG, "final fuse uids:" + finaluids.keySet());
        }
        int finalsize = finaluids.keySet().size();
        if (finalsize > 0) {
            int[] uids = new int[finalsize];
            int i = 0;
            Iterator<Integer> it = finaluids.keySet().iterator();
            while (it.hasNext()) {
                int uid = it.next().intValue();
                uids[i] = uid;
                i++;
            }
            try {
                getmOemNetdService().setNetfuseUids(uids);
                return;
            } catch (NullPointerException e) {
                VSlog.d(TAG, "setFirewalltoNetd NullPointerException: " + e.getMessage());
                return;
            } catch (Exception e2) {
                VSlog.d(TAG, "setFirewalltoNetd Exception: " + e2.getMessage());
                return;
            }
        }
        try {
            getmOemNetdService().setNetfuseUids(CLEAR_UID);
        } catch (NullPointerException e3) {
            VSlog.d(TAG, "setFirewalltoNetd NullPointerException: " + e3.getMessage());
        } catch (Exception e4) {
            VSlog.d(TAG, "setFirewalltoNetd Exception: " + e4.getMessage());
        }
    }

    public void uidToForground(int uid, boolean forground) {
        if (forground) {
            if (this.mForgroundUids.contains(Integer.valueOf(uid))) {
                return;
            }
            this.mForgroundUids.add(Integer.valueOf(uid));
            if (this.mFuseUids.containsKey(Integer.valueOf(uid))) {
                VSlog.d(TAG, "uid to forground:" + uid);
                setFirewalltoNetd();
            }
        } else {
            this.mForgroundUids.remove(Integer.valueOf(uid));
            if (this.mFuseUids.containsKey(Integer.valueOf(uid))) {
                VSlog.d(TAG, "uid to background:" + uid);
                setFirewalltoNetd();
            }
        }
        if (VDBG) {
            VSlog.d(TAG, "now forground uids :" + this.mForgroundUids.toString());
        }
    }

    public void clearFuseUid() {
        if (this.mFuseUids.size() > 0) {
            this.mFuseUids.clear();
            setFirewalltoNetd();
        }
    }

    public void removeFuseUid(VivoAppStrategyJudgerBase.ApplicationStrategy applicationStrategy, int uid) {
        VivoAppStrategyJudgerBase.ApplicationStrategy ret = this.mFuseUids.remove(Integer.valueOf(uid));
        if (ret == null) {
            return;
        }
        setFirewalltoNetd();
        vdc(applicationStrategy, uid, 1);
    }

    public void setWhiteList(List<String> whiteList) {
        int addrsize = whiteList.size();
        if (addrsize > 0) {
            try {
                getmOemNetdService().setNetfuseWhiteList((String[]) whiteList.toArray(new String[whiteList.size()]));
            } catch (RemoteException e) {
                VSlog.d(TAG, "setNetfuseWhiteList RemoteException: " + e.getMessage());
            } catch (Exception e2) {
                VSlog.d(TAG, "setNetfuseWhiteList exception: " + e2.getMessage());
            }
        }
    }

    private IOemNetd getmOemNetdService() {
        if (this.mOemNetdService == null) {
            try {
                this.mNetdService = NetdService.get();
                this.mOemNetdService = IOemNetd.Stub.asInterface(this.mNetdService.getOemNetd());
            } catch (Exception e) {
                VSlog.d(TAG, "getOemNetd fail: " + e.getMessage());
            }
        }
        return this.mOemNetdService;
    }

    void vdc(VivoAppStrategyJudgerBase.ApplicationStrategy applicationStrategy, int uid, int operate) {
        try {
            VivoTelephonyApiParams params = new VivoTelephonyApiParams("API_TAG_setDataParam");
            params.put("eventId", Integer.valueOf(EVENT_NET_FUSE_COLLECT));
            switch (operate) {
                case 0:
                case 1:
                    params.put("uid", String.valueOf(uid));
                    params.put("operate", String.valueOf(operate));
                    params.put("package", applicationStrategy.packagename);
                    params.put("strategyIndex", String.valueOf(applicationStrategy.strategyIndex));
                    params.put("strategydetail", applicationStrategy.strategydetail);
                    params.put("fuseDuration", String.valueOf(applicationStrategy.fuseDuration));
                    break;
                case 2:
                    params.put("operate", String.valueOf(operate));
                    break;
                default:
                    return;
            }
            VSlog.d(TAG, params.toString());
            getiTelephony().vivoTelephonyApi(params);
        } catch (Exception e) {
            VSlog.d(TAG, "vdc error: " + e.getMessage());
        }
    }

    public int getFuseUidsSize() {
        return this.mFuseUids.size();
    }

    private ITelephony getiTelephony() {
        if (this.iTelephony == null) {
            this.iTelephony = ITelephony.Stub.asInterface(ServiceManager.checkService("phone"));
        }
        return this.iTelephony;
    }

    public boolean ismIsInTest() {
        return this.mIsInTest;
    }

    public void setmIsInTest(boolean mIsInTest) {
        this.mIsInTest = mIsInTest;
    }
}
