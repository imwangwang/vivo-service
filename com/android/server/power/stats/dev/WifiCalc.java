package com.android.server.power.stats.dev;

import android.app.usage.NetworkStatsManager;
import android.net.NetworkStats;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Parcelable;
import android.os.SynchronousResultReceiver;
import android.os.connectivity.WifiActivityEnergyInfo;
import com.android.internal.os.PowerProfile;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.power.stats.CalcControl;
import com.android.server.power.stats.LogUtils;
import com.android.server.power.stats.PowerUtils;
import com.android.server.power.stats.VivoBatteryStats;
import com.android.server.power.stats.VivoPkgHelper;
import com.android.server.power.stats.dev.SysNetInfo;
import java.io.PrintWriter;
import java.util.Iterator;
import java.util.Map;

/* loaded from: classes.dex */
public final class WifiCalc implements CalcControl.Calc {
    private static final double MAX_POWER = 450000.0d;
    private static final WifiCalc sInstance = new WifiCalc();
    private WifiManager mWifiManager = null;
    private double POWER_WIFI_CONTROLLER_RX = 80.0d;
    private double POWER_WIFI_CONTROLLER_TX = 160.0d;
    private NetworkStats mLastNetworkStats = null;
    private NetworkStatsManager mNetworkStatsManager = null;
    private WifiActivityEnergyInfo mLastWifiInfo = new WifiActivityEnergyInfo(0, 0, 0, 0, 0, 0);

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(long curTime, long upTime, long period) {
        updatePower(curTime, upTime);
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(VivoPkgHelper.PkgState forePkg, long curTime, long upTime, boolean change) {
        if (change) {
            updatePower(curTime, upTime);
        }
    }

    private void updatePower(long curTime, long upTime) {
        WifiCalc wifiCalc;
        long j;
        long idleTimeMs;
        double rxPower;
        double total;
        long systemRxPackets;
        long systemRxPackets2;
        long totalTxPackets;
        String str;
        long systemRxPackets3;
        NetworkStats networkStats;
        long rx;
        long systemTxPackets;
        WifiActivityEnergyInfo deltaWifiInfo = getDeltaWifiInfo();
        String str2 = CalcControl.Calc.TAG;
        if (deltaWifiInfo != null) {
            long txTimeMs = deltaWifiInfo.getControllerTxDurationMillis();
            long rxTimeMs = deltaWifiInfo.getControllerRxDurationMillis();
            long idleTimeMs2 = deltaWifiInfo.getControllerIdleDurationMillis();
            NetworkStats networkStats2 = this.mNetworkStatsManager.getWifiUidStats();
            if (networkStats2 == null) {
                return;
            }
            NetworkStats delta = networkStats2.subtract(this.mLastNetworkStats);
            this.mLastNetworkStats = networkStats2;
            double rxPower2 = (rxTimeMs * this.POWER_WIFI_CONTROLLER_RX) / 1000.0d;
            double txPower = (txTimeMs * this.POWER_WIFI_CONTROLLER_TX) / 1000.0d;
            if (rxPower2 <= 0.0d && txPower <= 0.0d) {
                return;
            }
            String str3 = "data";
            if (rxPower2 + txPower <= MAX_POWER) {
                idleTimeMs = idleTimeMs2;
                rxPower = rxPower2;
                total = txPower;
            } else {
                double total2 = rxPower2 + txPower;
                idleTimeMs = idleTimeMs2;
                LogUtils.e(CalcControl.Calc.TAG, "add wifi power too big, so rxPower = " + rxPower2 + ", txPower = " + txPower + " will to " + MAX_POWER, System.currentTimeMillis(), "data");
                rxPower = (rxPower2 * MAX_POWER) / total2;
                total = (MAX_POWER * txPower) / total2;
            }
            Iterator it = delta.iterator();
            long totalTxPackets2 = 0;
            long totalRxPackets = 0;
            while (it.hasNext()) {
                NetworkStats.Entry entry = (NetworkStats.Entry) it.next();
                totalTxPackets2 += entry.getTxPackets();
                totalRxPackets += entry.getRxPackets();
            }
            double systemTxPower = 0.0d;
            double systemRxPower = 0.0d;
            LogUtils.i(CalcControl.Calc.TAG, "wifi updatePower totalRxBytes = " + totalRxPackets + ", totalTxPackets = " + totalTxPackets2 + ", rxTimeMs = " + rxTimeMs + ", txTimeMs = " + txTimeMs + ", idleTimeMs = " + idleTimeMs);
            Map<String, SysNetInfo.NetData> deltaNet = SysNetInfo.getInstance().getWifiSysNetData(curTime);
            Iterator it2 = delta.iterator();
            long tx = 0;
            long systemRxPackets4 = 0;
            while (true) {
                long rxTimeMs2 = rxTimeMs;
                if (!it2.hasNext()) {
                    break;
                }
                NetworkStats.Entry entry2 = (NetworkStats.Entry) it2.next();
                String str4 = str3;
                long rx2 = entry2.getRxPackets();
                long systemTxPackets2 = tx;
                long tx2 = entry2.getTxPackets();
                if (rx2 <= 0 && tx2 <= 0) {
                    totalTxPackets = totalTxPackets2;
                    str = str2;
                    systemRxPackets3 = systemRxPackets4;
                    networkStats = networkStats2;
                    rx = systemTxPackets2;
                    systemTxPackets = totalRxPackets;
                } else if (rx2 > totalRxPackets) {
                    totalTxPackets = totalTxPackets2;
                    str = str2;
                    systemRxPackets3 = systemRxPackets4;
                    networkStats = networkStats2;
                    rx = systemTxPackets2;
                    systemTxPackets = totalRxPackets;
                } else if (tx2 > totalTxPackets2) {
                    totalTxPackets = totalTxPackets2;
                    str = str2;
                    systemRxPackets3 = systemRxPackets4;
                    networkStats = networkStats2;
                    rx = systemTxPackets2;
                    systemTxPackets = totalRxPackets;
                } else {
                    int uid = VivoPkgHelper.mapUid(entry2.getUid());
                    if (uid < 1000) {
                        totalTxPackets = totalTxPackets2;
                        str = str2;
                        systemRxPackets3 = systemRxPackets4;
                        networkStats = networkStats2;
                        rx = systemTxPackets2;
                        systemTxPackets = totalRxPackets;
                    } else {
                        VivoPkgHelper.UidState uidState = VivoPkgHelper.getInstance().getUidState(uid);
                        if (uidState == null) {
                            totalTxPackets = totalTxPackets2;
                            str = str2;
                            systemRxPackets3 = systemRxPackets4;
                            networkStats = networkStats2;
                            rx = systemTxPackets2;
                            systemTxPackets = totalRxPackets;
                        } else {
                            networkStats = networkStats2;
                            if (uidState.appId == 1000) {
                                if (rx2 > 0) {
                                    systemRxPower += (rx2 * rxPower) / totalRxPackets;
                                    systemRxPackets4 += rx2;
                                }
                                if (tx2 > 0) {
                                    systemTxPower += (tx2 * total) / totalTxPackets2;
                                    str3 = str4;
                                    rxTimeMs = rxTimeMs2;
                                    tx = systemTxPackets2 + tx2;
                                    networkStats2 = networkStats;
                                    systemRxPackets4 = systemRxPackets4;
                                } else {
                                    str3 = str4;
                                    rxTimeMs = rxTimeMs2;
                                    tx = systemTxPackets2;
                                    networkStats2 = networkStats;
                                }
                            } else {
                                double power = 0.0d;
                                if (rx2 > 0) {
                                    str = str2;
                                    systemRxPackets3 = systemRxPackets4;
                                    power = 0.0d + ((rx2 * rxPower) / totalRxPackets);
                                } else {
                                    str = str2;
                                    systemRxPackets3 = systemRxPackets4;
                                }
                                if (tx2 > 0) {
                                    power += (tx2 * total) / totalTxPackets2;
                                }
                                if (power <= 0.0d) {
                                    totalTxPackets = totalTxPackets2;
                                    rx = systemTxPackets2;
                                    systemTxPackets = totalRxPackets;
                                } else {
                                    rx = systemTxPackets2;
                                    systemTxPackets = totalRxPackets;
                                    totalTxPackets = totalTxPackets2;
                                    addPowerToUid(uidState, power, upTime);
                                }
                            }
                        }
                    }
                }
                tx = rx;
                str3 = str4;
                rxTimeMs = rxTimeMs2;
                totalRxPackets = systemTxPackets;
                networkStats2 = networkStats;
                str2 = str;
                systemRxPackets4 = systemRxPackets3;
                totalTxPackets2 = totalTxPackets;
            }
            String str5 = str3;
            String str6 = str2;
            long systemRxPackets5 = systemRxPackets4;
            long systemTxPackets3 = tx;
            if (deltaNet == null) {
                wifiCalc = this;
                j = upTime;
            } else if (systemRxPower > 0.0d || systemTxPower > 0.0d) {
                for (SysNetInfo.NetData net : deltaNet.values()) {
                    if (net != null) {
                        if (net.rx > systemRxPackets5) {
                            systemRxPackets = systemRxPackets5;
                        } else if (net.tx > systemTxPackets3) {
                            systemRxPackets = systemRxPackets5;
                        } else {
                            double power2 = 0.0d;
                            if (net.rx > 0) {
                                systemRxPackets2 = systemRxPackets5;
                                power2 = 0.0d + ((net.rx * systemRxPower) / systemRxPackets2);
                            } else {
                                systemRxPackets2 = systemRxPackets5;
                            }
                            if (net.tx > 0) {
                                power2 += (net.tx * systemTxPower) / systemTxPackets3;
                            }
                            if (power2 <= 0.0d) {
                                systemRxPackets5 = systemRxPackets2;
                            } else {
                                VivoPkgHelper.UidState uidState2 = VivoPkgHelper.getInstance().getUidState(net.uid);
                                if (uidState2 == null || uidState2.appId != 1000) {
                                    systemRxPackets5 = systemRxPackets2;
                                } else {
                                    VivoPkgHelper.PkgState pkgState = uidState2.getPkgState(net.pkgName);
                                    if (pkgState != null) {
                                        addPowerToPkg(pkgState, power2);
                                    }
                                    systemRxPackets5 = systemRxPackets2;
                                }
                            }
                        }
                        if (upTime > 60000) {
                            LogUtils.e(str6, net.pkgName + ", uid = " + net.uid + ", wifi net.rx = " + net.rx + ", systemRxPackets = " + systemRxPackets + ", net.tx = " + net.tx + ", systemTxPackets = " + systemTxPackets3 + ", upTime = " + upTime, System.currentTimeMillis(), str5);
                        }
                        systemRxPackets5 = systemRxPackets;
                    }
                }
                wifiCalc = this;
                j = upTime;
            } else {
                wifiCalc = this;
                j = upTime;
            }
        } else {
            wifiCalc = this;
            j = upTime;
            LogUtils.w(CalcControl.Calc.TAG, "deltaWifiInfo is null or no valid");
        }
        wifiCalc.stashNetActiveTime(j);
    }

    private WifiActivityEnergyInfo getDeltaWifiInfo() {
        if (this.mWifiManager == null) {
            return null;
        }
        final SynchronousResultReceiver wifiReceiver = new SynchronousResultReceiver("wifi");
        this.mWifiManager.getWifiActivityEnergyInfoAsync(new WifiCalc$$ExternalSyntheticLambda0(), new WifiManager.OnWifiActivityEnergyInfoListener() { // from class: com.android.server.power.stats.dev.WifiCalc$$ExternalSyntheticLambda1
            public final void onWifiActivityEnergyInfo(WifiActivityEnergyInfo wifiActivityEnergyInfo) {
                WifiCalc.lambda$getDeltaWifiInfo$0(wifiReceiver, wifiActivityEnergyInfo);
            }
        });
        WifiActivityEnergyInfo latestWifiInfo = (WifiActivityEnergyInfo) awaitControllerInfo(wifiReceiver);
        if (latestWifiInfo == null || !latestWifiInfo.isValid()) {
            return null;
        }
        return extractDelta(latestWifiInfo);
    }

    static /* synthetic */ void lambda$getDeltaWifiInfo$0(SynchronousResultReceiver wifiReceiver, WifiActivityEnergyInfo info) {
        Bundle bundle = new Bundle();
        bundle.putParcelable("controller_activity", info);
        wifiReceiver.send(0, bundle);
    }

    private void addPowerToUid(VivoPkgHelper.UidState uidState, double power, long upTime) {
        if (uidState.multiPkg) {
            if (uidState.pkgList != null) {
                long totalActiveTime = 0;
                for (VivoPkgHelper.PkgState pkg : uidState.pkgList.values()) {
                    if (pkg != null && pkg.dev != null && pkg.dev.sharedNetActive != null) {
                        totalActiveTime += pkg.mState.getTotalActiveTime(upTime) - pkg.dev.sharedNetActive.wifiActiveTime;
                    }
                }
                if (totalActiveTime <= 0) {
                    return;
                }
                for (VivoPkgHelper.PkgState pkg2 : uidState.pkgList.values()) {
                    if (pkg2 != null && pkg2.dev != null && pkg2.dev.sharedNetActive != null) {
                        double curPower = ((pkg2.mState.getTotalActiveTime(upTime) - pkg2.dev.sharedNetActive.wifiActiveTime) * power) / totalActiveTime;
                        if (curPower > 0.0d) {
                            addPowerToPkg(pkg2, curPower);
                        }
                    }
                }
                return;
            }
            return;
        }
        addPowerToPkg(uidState.curPkg, power);
    }

    private void stashNetActiveTime(long upTime) {
        for (VivoPkgHelper.UidState uidState : VivoPkgHelper.getInstance().getAllUidState().values()) {
            if (uidState != null && uidState.appId != 1000 && uidState.multiPkg && uidState.pkgList != null) {
                for (VivoPkgHelper.PkgState pkgState : uidState.pkgList.values()) {
                    if (pkgState != null) {
                        if (pkgState.dev == null) {
                            pkgState.dev = new PowerUtils.DevData();
                        }
                        if (pkgState.dev.sharedNetActive == null) {
                            pkgState.dev.sharedNetActive = new PowerUtils.SharedNetActive();
                        }
                        pkgState.dev.sharedNetActive.wifiActiveTime = pkgState.mState.getTotalActiveTime(upTime);
                    }
                }
            }
        }
    }

    private void addPowerToPkg(VivoPkgHelper.PkgState pkg, double power) {
        if (pkg.power == null) {
            pkg.power = new PowerUtils.DevPower();
        }
        pkg.power.wifiPower += power;
        if (pkg.mState.isFg) {
            pkg.power.forePower += power;
        }
        LogUtils.d(CalcControl.Calc.TAG, "add wifi power pkgName = " + pkg.pkgName + ", uid = " + pkg.uid + ", power = " + power + ", fg = " + pkg.mState.isFg);
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void init(long curTime, long upTime, PowerProfile profile) {
        this.POWER_WIFI_CONTROLLER_RX = profile.getAveragePowerOrDefault("wifi.controller.rx", 200.0d);
        this.POWER_WIFI_CONTROLLER_TX = profile.getAveragePowerOrDefault("wifi.controller.tx", 300.0d);
        this.mWifiManager = (WifiManager) VivoBatteryStats.getInstance().getContext().getSystemService("wifi");
        this.mNetworkStatsManager = VivoBatteryStats.getInstance().getNetworkStatsManager();
        if (this.mNetworkStatsManager != null) {
            this.mLastNetworkStats = this.mNetworkStatsManager.getWifiUidStats();
        }
        getDeltaWifiInfo();
        stashNetActiveTime(upTime);
        SysNetInfo.getInstance().getWifiSysNetData(curTime);
        LogUtils.w(CalcControl.Calc.TAG, "WifiCalc init curTime = " + curTime + ", POWER_RX = " + this.POWER_WIFI_CONTROLLER_RX + ", POWER_TX = " + this.POWER_WIFI_CONTROLLER_TX);
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void dump(PrintWriter pw) {
        pw.println("WIFI: RX_WEIGHT = " + this.POWER_WIFI_CONTROLLER_RX + ", TX_WEIGHT = " + this.POWER_WIFI_CONTROLLER_TX);
    }

    public static WifiCalc getInstance() {
        return sInstance;
    }

    private static <T extends Parcelable> T awaitControllerInfo(SynchronousResultReceiver synchronousResultReceiver) {
        if (synchronousResultReceiver == null) {
            return null;
        }
        try {
            SynchronousResultReceiver.Result resultAwaitResult = synchronousResultReceiver.awaitResult(VivoNetEvolve.RETRY_INTERVAL_UNIT);
            if (resultAwaitResult.bundle != null) {
                resultAwaitResult.bundle.setDefusable(true);
                T t = (T) resultAwaitResult.bundle.getParcelable("controller_activity");
                if (t != null) {
                    return t;
                }
            }
        } catch (Exception e) {
            LogUtils.e(CalcControl.Calc.TAG, "timeout reading " + synchronousResultReceiver.getName() + " stats", System.currentTimeMillis(), "info");
        }
        return null;
    }

    private WifiActivityEnergyInfo extractDelta(WifiActivityEnergyInfo latestInfo) {
        long deltaControllerTxDurationMillis;
        long deltaControllerRxDurationMillis;
        long deltaControllerIdleDurationMillis;
        boolean wasReset;
        long deltaControllerTxDurationMillis2;
        long deltaControllerTxDurationMillis3;
        long deltaControllerRxDurationMillis2;
        long timePeriodMs = latestInfo.getTimeSinceBootMillis() - this.mLastWifiInfo.getTimeSinceBootMillis();
        long lastIdleMs = this.mLastWifiInfo.getControllerIdleDurationMillis();
        long lastTxMs = this.mLastWifiInfo.getControllerTxDurationMillis();
        long lastRxMs = this.mLastWifiInfo.getControllerRxDurationMillis();
        long latestTxMs = latestInfo.getControllerTxDurationMillis();
        long latestRxMs = latestInfo.getControllerRxDurationMillis();
        long latestIdleMs = latestInfo.getControllerIdleDurationMillis();
        long txTimeMs = latestTxMs - lastTxMs;
        long rxTimeMs = latestRxMs - lastRxMs;
        long idleTimeMs = latestIdleMs - lastIdleMs;
        if (txTimeMs < 0 || rxTimeMs < 0 || idleTimeMs < 0) {
            long deltaControllerTxDurationMillis4 = latestTxMs + latestRxMs;
            long latestTotalTimePeriodMs = deltaControllerTxDurationMillis4 + latestIdleMs;
            if (latestTotalTimePeriodMs <= timePeriodMs + 750) {
                deltaControllerTxDurationMillis = latestRxMs;
                deltaControllerRxDurationMillis = latestTxMs;
                deltaControllerIdleDurationMillis = latestIdleMs;
            } else {
                deltaControllerTxDurationMillis = 0;
                deltaControllerRxDurationMillis = 0;
                deltaControllerIdleDurationMillis = 0;
            }
            long j = deltaControllerIdleDurationMillis;
            wasReset = true;
            deltaControllerTxDurationMillis2 = deltaControllerTxDurationMillis;
            deltaControllerTxDurationMillis3 = deltaControllerRxDurationMillis;
            deltaControllerRxDurationMillis2 = j;
        } else {
            deltaControllerTxDurationMillis2 = txTimeMs;
            deltaControllerTxDurationMillis3 = rxTimeMs;
            deltaControllerRxDurationMillis2 = idleTimeMs;
            wasReset = false;
        }
        this.mLastWifiInfo = latestInfo;
        WifiActivityEnergyInfo delta = new WifiActivityEnergyInfo(0L, 0, deltaControllerTxDurationMillis2, deltaControllerTxDurationMillis3, 0L, deltaControllerRxDurationMillis2, 0L);
        if (wasReset) {
            LogUtils.w(CalcControl.Calc.TAG, "WiFi energy data was reset, new WiFi energy data is " + delta);
        }
        return delta;
    }
}
