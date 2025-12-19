package com.android.server.net.watchlist.vivonetevolve.vpn;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.INetd;
import android.net.NetworkCapabilities;
import android.net.util.NetdService;
import android.os.FtBuild;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.ServiceManager;
import android.text.TextUtils;
import android.util.ArraySet;
import android.util.Range;
import com.android.internal.net.IOemNetd;
import com.android.server.connectivity.Vpn;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoVpnProtector extends Handler implements VivoNetEvolveConstants {
    private static final int EVENT_SET_VPN_PROTECT = 4;
    private static final int EVENT_START_FORCE_PROTECT = 1;
    private static final int EVENT_STOP_FORCE_PROTECT = 2;
    private static final int EVENT_UPDATE_FORCE_PROTECT_PACKS = 3;
    private static final String TAG = "VNE-VpnProtector";
    private VivoNetEvolveConstants.AnalyserConfigListener mConfListener;
    private ConnectivityManager mConnectivityManager;
    private Context mContext;
    private Set<Integer> mForceProtectingUids;
    private Method mMethod_setForceProtect;
    private INetd mNetdService;
    private VivoNetEvolveConstants.NetvalidListener mNetvalidlistener;
    private IOemNetd mOemNetdService;
    Set<Range<Integer>> mProtectedRanges;
    private VivoNetEvolve mVivoNetEvolve;
    private Vpn mVpn;
    private VivoNetEvolveConfig.VpnProtectorConfig mVpnProtectorConf;

    public VivoVpnProtector(Context context, Looper looper, VivoNetEvolve vivoNetEvolve) {
        super(looper);
        this.mForceProtectingUids = new HashSet();
        this.mConfListener = new VivoNetEvolveConstants.AnalyserConfigListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnProtector.1
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.AnalyserConfigListener
            public void onVpnProtectorConfigChanged(VivoNetEvolveConfig.VpnProtectorConfig newVpnProtectorConfig) {
                VivoVpnProtector.this.mVpnProtectorConf = newVpnProtectorConfig;
                VivoVpnProtector.this.sendUniqueMessage(VivoVpnProtector.this.obtainMessage(3), 0L);
            }
        };
        this.mNetvalidlistener = new VivoNetEvolveConstants.NetvalidListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnProtector.2
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onNetvalidUpdated(boolean newNetvalid) {
                if (newNetvalid) {
                    VivoVpnProtector.this.sendUniqueMessage(VivoVpnProtector.this.obtainMessage(3), 0L);
                }
            }
        };
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
        this.mVivoNetEvolve.registerAnalyserConfigListener(this.mConfListener);
        this.mForceProtectingUids.clear();
        if (!FtBuild.isOverSeas()) {
            try {
                this.mNetdService = NetdService.get();
                this.mOemNetdService = IOemNetd.Stub.asInterface(this.mNetdService.getOemNetd());
                this.mConnectivityManager = (ConnectivityManager) this.mContext.getSystemService("connectivity");
                initMethod();
            } catch (Exception e) {
                log("initForceProtectModule failed = " + e.toString());
            }
        }
    }

    private void initMethod() throws ClassNotFoundException {
        if (!FtBuild.isOverSeas()) {
            try {
                Class clazz = Class.forName("android.net.IConnectivityManager$Stub");
                this.mMethod_setForceProtect = clazz.getMethod("setForceProtect", int[].class);
                this.mMethod_setForceProtect.setAccessible(true);
            } catch (Exception e) {
                log("getMethod failed = " + e.toString());
            }
        }
    }

    private void invokeMethod(int[] uids) throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
        if (!FtBuild.isOverSeas()) {
            try {
                this.mMethod_setForceProtect.invoke(ServiceManager.getService("connectivity"), uids);
            } catch (Exception e) {
                log("invokeMethod failed = " + e.toString());
            }
        }
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        switch (msg.what) {
            case 1:
                onStartForceProtect((Vpn) msg.obj);
                break;
            case 2:
                onStopForceProtect((Vpn) msg.obj);
                break;
            case 3:
                updateForceProtectPacks();
                break;
            case 4:
                setVpnProtect();
                break;
        }
    }

    public void startForceProtect(Vpn vpn) {
        sendUniqueMessage(obtainMessage(1, vpn), 0L);
    }

    public void stopForceProtect(Vpn vpn) {
        sendUniqueMessage(obtainMessage(2, vpn), 0L);
    }

    private void onStartForceProtect(Vpn vpn) {
        if (this.mVpnProtectorConf == null || !this.mVpnProtectorConf.mFeatureEnabled) {
            log("start failed, Feature disabled");
            return;
        }
        if (vpn == null) {
            log("start failed, vpn is null");
            return;
        }
        if (-1 == vpn.getNetId() || TextUtils.isEmpty(vpn.getPackage())) {
            log("start failed, vpn not running");
            return;
        }
        String vpnPackage = vpn.getPackage();
        if (this.mVpnProtectorConf.mProtectPacksList == null || (!this.mVpnProtectorConf.mProtectPacksList.containsKey(vpnPackage) && !this.mVpnProtectorConf.mProtectPacksList.containsKey(VivoNetEvolveConfig.VpnProtectorConfig.PROTECT_FROM_ALL_VPN))) {
            log("start failed, working vpn " + vpnPackage + " is not in list");
            return;
        }
        this.mVpn = vpn;
        this.mVivoNetEvolve.registerNetvalidListener(this.mNetvalidlistener);
        sendUniqueMessage(obtainMessage(3), 0L);
    }

    private void onStopForceProtect(Vpn vpn) {
        if (this.mVpnProtectorConf == null || !this.mVpnProtectorConf.mFeatureEnabled) {
            log("stop failed, Feature disabled");
            return;
        }
        if (vpn == null) {
            log("stop failed, vpn is null");
        } else {
            if (this.mVpn != vpn) {
                log("stop failed, not same vpn");
                return;
            }
            this.mVpn = null;
            this.mVivoNetEvolve.unregisterNetvalidListener(this.mNetvalidlistener);
            sendUniqueMessage(obtainMessage(3), 0L);
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:21:0x0047  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void updateForceProtectPacks() {
        /*
            r5 = this;
            boolean r0 = android.os.FtBuild.isOverSeas()
            if (r0 != 0) goto L15
            com.android.internal.net.IOemNetd r0 = r5.mOemNetdService
            if (r0 == 0) goto Le
            java.lang.reflect.Method r0 = r5.mMethod_setForceProtect
            if (r0 != 0) goto L15
        Le:
            java.lang.String r0 = "update protect packs failed, no valid netd"
            log(r0)
            return
        L15:
            r0 = 1
            com.android.server.connectivity.Vpn r1 = r5.mVpn
            if (r1 != 0) goto L21
            java.lang.String r1 = "clear protect, no running vpn"
            log(r1)
            goto Lac
        L21:
            boolean r1 = android.os.FtBuild.isOverSeas()
            if (r1 != 0) goto L47
            boolean r1 = r5.isVpnHasUnderlyingNetwork()
            if (r1 != 0) goto L34
            java.lang.String r1 = "clear protect, vpn has no underlying network"
            log(r1)
            goto Lac
        L34:
            com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve r1 = r5.mVivoNetEvolve
            boolean r1 = r1.getDefaultNetvalid()
            if (r1 != 0) goto L47
            com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve r1 = r5.mVivoNetEvolve
            r1.startDefaultNetvalidCheck()
            java.lang.String r1 = "clear protect, default network notValid"
            log(r1)
            goto Lac
        L47:
            java.util.HashSet r1 = new java.util.HashSet
            r1.<init>()
            com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig$VpnProtectorConfig r2 = r5.mVpnProtectorConf
            java.util.Map<java.lang.String, java.util.Set<java.lang.Integer>> r2 = r2.mProtectUidsList
            com.android.server.connectivity.Vpn r3 = r5.mVpn
            java.lang.String r3 = r3.getPackage()
            java.lang.Object r2 = r2.get(r3)
            java.util.Set r2 = (java.util.Set) r2
            if (r2 == 0) goto L67
            int r3 = r2.size()
            if (r3 <= 0) goto L67
            r1.addAll(r2)
        L67:
            com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig$VpnProtectorConfig r3 = r5.mVpnProtectorConf
            java.util.Map<java.lang.String, java.util.Set<java.lang.Integer>> r3 = r3.mProtectUidsList
            java.lang.String r4 = "PROTECT_FROM_ALL_VPN"
            java.lang.Object r3 = r3.get(r4)
            java.util.Set r3 = (java.util.Set) r3
            if (r3 == 0) goto L7e
            int r4 = r3.size()
            if (r4 <= 0) goto L7e
            r1.addAll(r3)
        L7e:
            int r4 = r1.size()
            if (r4 > 0) goto L8a
            java.lang.String r4 = "clear protect, working vpn has no force protected packs"
            log(r4)
            goto Lac
        L8a:
            java.util.Set<java.lang.Integer> r4 = r5.mForceProtectingUids
            boolean r4 = r1.containsAll(r4)
            if (r4 == 0) goto La1
            java.util.Set<java.lang.Integer> r4 = r5.mForceProtectingUids
            boolean r4 = r4.containsAll(r1)
            if (r4 == 0) goto La1
            java.lang.String r4 = "working vpn force protected packs unchanged"
            log(r4)
            return
        La1:
            java.util.Set<java.lang.Integer> r4 = r5.mForceProtectingUids
            r4.clear()
            java.util.Set<java.lang.Integer> r4 = r5.mForceProtectingUids
            r4.addAll(r1)
            r0 = 0
        Lac:
            boolean r1 = android.os.FtBuild.isOverSeas()     // Catch: java.lang.Exception -> Lba
            if (r1 != 0) goto Lb6
            r5.setForceProtectbyNetd(r0)     // Catch: java.lang.Exception -> Lba
            goto Lb9
        Lb6:
            r5.setForceProtectbyRanges(r0)     // Catch: java.lang.Exception -> Lba
        Lb9:
            goto Ld6
        Lba:
            r1 = move-exception
            java.lang.StringBuilder r2 = new java.lang.StringBuilder
            r2.<init>()
            java.lang.String r3 = "updateForceProtectPacks = "
            java.lang.StringBuilder r2 = r2.append(r3)
            java.lang.String r3 = r1.toString()
            java.lang.StringBuilder r2 = r2.append(r3)
            java.lang.String r2 = r2.toString()
            log(r2)
        Ld6:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnProtector.updateForceProtectPacks():void");
    }

    private boolean isVpnHasUnderlyingNetwork() {
        try {
            if (this.mConnectivityManager == null) {
                this.mConnectivityManager = (ConnectivityManager) this.mContext.getSystemService("connectivity");
            }
            if (this.mVpn == null) {
                return false;
            }
            NetworkCapabilities nc = this.mConnectivityManager.getNetworkCapabilities(this.mVpn.getNetwork());
            if (nc == null) {
                log("get vpn capabilities failed");
                return false;
            }
            int[] transportTypes = nc.getTransportTypes();
            if (transportTypes != null && transportTypes.length != 0) {
                if (transportTypes.length != 1 || transportTypes[0] != 4) {
                    return true;
                }
                log("vpn not have physic transports = " + nc);
                return false;
            }
            log("vpn have no valid transports");
            return false;
        } catch (Exception e) {
            log("isVpnHasUnderlyingNetwork = " + e.toString());
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendUniqueMessage(Message message, long delay) {
        if (hasMessages(message.what)) {
            removeMessages(message.what);
        }
        if (delay > 0) {
            sendMessageDelayed(message, delay);
        } else {
            sendMessage(message);
        }
    }

    public Set<Range<Integer>> removeForceProtectAppids(Set<Range<Integer>> existingRanges, Set<Integer> mForceProtectingUids) {
        if (existingRanges != null) {
            try {
                if (!existingRanges.isEmpty() && !mForceProtectingUids.isEmpty()) {
                    Set<Range<Integer>> result = new ArraySet<>();
                    for (Range<Integer> range : existingRanges) {
                        int startUid = ((Integer) range.getLower()).intValue();
                        int endUid = ((Integer) range.getUpper()).intValue();
                        SortedSet<Integer> sortedUids = getAppsUids(mForceProtectingUids);
                        int firstProtectUid = sortedUids.first().intValue();
                        int lastProtectUid = sortedUids.last().intValue();
                        if (endUid < firstProtectUid || startUid > lastProtectUid) {
                            result.add(range);
                        } else {
                            Iterator<Integer> it = sortedUids.iterator();
                            while (it.hasNext()) {
                                int protectUid = it.next().intValue();
                                if (protectUid >= startUid) {
                                    if (protectUid == startUid) {
                                        startUid++;
                                    } else {
                                        if (protectUid > endUid) {
                                            result.add(new Range<>(Integer.valueOf(startUid), Integer.valueOf(endUid)));
                                        } else {
                                            result.add(new Range<>(Integer.valueOf(startUid), Integer.valueOf(protectUid - 1)));
                                        }
                                        startUid = protectUid + 1;
                                    }
                                    if (startUid > endUid) {
                                        break;
                                    }
                                }
                            }
                            if (startUid <= endUid) {
                                result.add(new Range<>(Integer.valueOf(startUid), Integer.valueOf(endUid)));
                            }
                        }
                    }
                    log("removeForceProtectAppids forceProtectApp = " + mForceProtectingUids + " origin range = " + existingRanges + " protected range = " + result);
                    return result;
                }
            } catch (Exception e) {
                log("removeForceProtectAppids failed: " + e.getMessage());
                return existingRanges;
            }
        }
        return existingRanges;
    }

    private SortedSet<Integer> getAppsUids(Set<Integer> mForceProtectingUids) {
        SortedSet<Integer> uids = new TreeSet<>();
        for (Integer mForceProtectingUid : mForceProtectingUids) {
            if (mForceProtectingUid.intValue() != -1) {
                uids.add(mForceProtectingUid);
            }
        }
        return uids;
    }

    public void requestVpnProtect() {
        sendUniqueMessage(obtainMessage(4), 0L);
    }

    public void setVpnProtect() {
        if (this.mVpn != null) {
            NetworkCapabilities mNetworkCapabilities = this.mVpn.getNetworkCapabilities();
            NetworkCapabilities protectedNetworkCapabilities = new NetworkCapabilities.Builder(mNetworkCapabilities).setUids(this.mProtectedRanges).build();
            if (this.mVpn.getNetworkAgent() != null && this.mProtectedRanges != null) {
                this.mVpn.getNetworkAgent().sendNetworkCapabilities(protectedNetworkCapabilities);
            }
        }
    }

    public void setForceProtectbyNetd(boolean doClear) {
        try {
            if (doClear) {
                if (!this.mForceProtectingUids.isEmpty()) {
                    this.mForceProtectingUids.clear();
                    this.mOemNetdService.setForceProtect(new int[0]);
                    invokeMethod(new int[0]);
                    log("clear protect packs success");
                }
            } else if (!this.mForceProtectingUids.isEmpty()) {
                this.mOemNetdService.setForceProtect(this.mForceProtectingUids.stream().mapToInt(new VivoVpnProtector$$ExternalSyntheticLambda0()).toArray());
                invokeMethod(this.mForceProtectingUids.stream().mapToInt(new VivoVpnProtector$$ExternalSyntheticLambda0()).toArray());
                log("update protect packs success = " + this.mForceProtectingUids);
            }
        } catch (Exception e) {
            log("updateForceProtectPacks = " + e.toString());
        }
    }

    public void setForceProtectbyRanges(boolean doClear) {
        try {
            if (doClear) {
                this.mForceProtectingUids.clear();
                this.mProtectedRanges = null;
                log("clear protect packs success");
            } else if (!this.mForceProtectingUids.isEmpty()) {
                NetworkCapabilities mNetworkCapabilities = this.mVpn.getNetworkCapabilities();
                Set<Range<Integer>> existingRanges = mNetworkCapabilities.getUids();
                Set<Range<Integer>> mTempRanges = removeForceProtectAppids(existingRanges, this.mForceProtectingUids);
                this.mProtectedRanges = mTempRanges;
                log("update protect packs success = " + this.mForceProtectingUids);
            }
        } catch (Exception e) {
            log("updateForceProtectPacks = " + e.toString());
        }
    }

    private static void log(String s) {
        VSlog.d(TAG, s);
    }
}
