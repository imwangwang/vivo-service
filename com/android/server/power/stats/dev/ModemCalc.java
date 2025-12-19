package com.android.server.power.stats.dev;

import android.app.usage.NetworkStatsManager;
import android.net.NetworkStats;
import com.android.internal.os.PowerProfile;
import com.android.server.power.stats.CalcControl;
import com.android.server.power.stats.LogUtils;
import com.android.server.power.stats.PowerUtils;
import com.android.server.power.stats.VivoBatteryStats;
import com.android.server.power.stats.VivoPkgHelper;
import com.android.server.power.stats.dev.SysNetInfo;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Map;

/* loaded from: classes.dex */
public final class ModemCalc implements CalcControl.Calc {
    private static final double MAX_POWER = 270000.0d;
    private static final ModemCalc sInstance = new ModemCalc();
    private long mLastUpdate = 0;
    private NetworkStats mLastNetworkStats = null;
    private NetworkStatsManager mNetworkStatsManager = null;
    private final double[] MODEM_RX_WEIGHTS = {5.0d, 15.0d, 30.0d, 40.0d, 50.0d, 60.0d, 80.0d, 100.0d};
    private final double[] MODEM_TX_WEIGHTS = {8.0d, 20.0d, 45.0d, 60.0d, 75.0d, 90.0d, 120.0d, 150.0d};

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(long curTime, long upTime, long period) {
        updatePower(curTime, upTime);
    }

    private void addPowerToPkg(VivoPkgHelper.PkgState pkg, double power, long rx, long tx) {
        if (pkg.power == null) {
            pkg.power = new PowerUtils.DevPower();
        }
        pkg.power.modemPower += power;
        if (pkg.mState.isFg) {
            pkg.power.forePower += power;
        }
        LogUtils.d(CalcControl.Calc.TAG, "add modem power pkgName = " + pkg.pkgName + ", uid = " + pkg.uid + ", power = " + power + ", is Fg = " + pkg.mState.isFg + ", rx = " + rx + ", tx = " + tx);
    }

    private void updatePower(long curTime, long upTime) {
        long txPacketSum;
        String str;
        NetworkStats delta;
        long txPacketSum2;
        String str2;
        long rxByteSum;
        double rxPowerSum;
        double ratio;
        double rxPowerSum2;
        long j;
        long systemRxPackets;
        VivoPkgHelper.PkgState pkgState;
        long systemRxPackets2;
        long systemTxPackets;
        long systemTxPackets2;
        long txPacketSum3;
        long rxPacketSum;
        double rxPowerSum3;
        String str3;
        String str4;
        long systemTxPackets3;
        VivoPkgHelper.UidState uidState;
        long totalActiveTime;
        String str5;
        long systemTxPackets4;
        long txPacketSum4;
        double rxPowerSum4;
        long systemRxPackets3;
        if (this.mNetworkStatsManager == null) {
            return;
        }
        long period = upTime - this.mLastUpdate;
        if (period < 300) {
            LogUtils.w(CalcControl.Calc.TAG, "modem updatePower too soon! < 300, period = " + period);
            return;
        }
        this.mLastUpdate = upTime;
        NetworkStats networkStats = this.mNetworkStatsManager.getMobileUidStats();
        if (networkStats == null) {
            return;
        }
        NetworkStats delta2 = networkStats.subtract(this.mLastNetworkStats);
        this.mLastNetworkStats = networkStats;
        Map<String, SysNetInfo.NetData> netData = SysNetInfo.getInstance().getModemSysNetData(curTime);
        Iterator it = delta2.iterator();
        long rxPacketSum2 = 0;
        long txPacketSum5 = 0;
        long rxByteSum2 = 0;
        long txByteSum = 0;
        while (it.hasNext()) {
            NetworkStats.Entry entry = (NetworkStats.Entry) it.next();
            long rxPackets = entry.getRxPackets();
            long txPackets = entry.getTxPackets();
            long rxBytes = entry.getRxBytes();
            long txBytes = entry.getTxBytes();
            if (rxPackets > 0) {
                rxPacketSum2 += rxPackets;
            }
            if (txPackets > 0) {
                txPacketSum5 += txPackets;
            }
            if (rxBytes > 0) {
                rxByteSum2 += rxBytes;
            }
            if (txBytes > 0) {
                txByteSum += txBytes;
            }
        }
        if (rxByteSum2 <= 0 && txByteSum <= 0) {
            LogUtils.i(CalcControl.Calc.TAG, "modem no need to distribute power! rxByteSum = " + rxByteSum2 + ", txByteSum = " + txByteSum);
            return;
        }
        double rxPowerSum5 = 0.0d;
        double txPowerSum = 0.0d;
        if (rxByteSum2 > 0) {
            double[] dArr = this.MODEM_RX_WEIGHTS;
            txPacketSum = txPacketSum5;
            txPacketSum2 = txByteSum;
            long txByteSum2 = rxByteSum2;
            delta = delta2;
            str2 = ", txByteSum = ";
            str = CalcControl.Calc.TAG;
            rxByteSum = rxByteSum2;
            rxPowerSum5 = calculateModemPowerByRate(txByteSum2, dArr, period);
        } else {
            txPacketSum = txPacketSum5;
            str = CalcControl.Calc.TAG;
            delta = delta2;
            txPacketSum2 = txByteSum;
            str2 = ", txByteSum = ";
            rxByteSum = rxByteSum2;
        }
        double rxPowerSum6 = rxPowerSum5;
        if (txPacketSum2 > 0) {
            rxPowerSum = rxPowerSum6;
            txPowerSum = calculateModemPowerByRate(txPacketSum2, this.MODEM_TX_WEIGHTS, period);
        } else {
            rxPowerSum = rxPowerSum6;
        }
        double txPowerSum2 = txPowerSum;
        long txPacketSum6 = txPacketSum;
        StringBuilder sbAppend = new StringBuilder().append("modem updatePower rxByteSum = ").append(rxByteSum).append(str2).append(txPacketSum2).append(", rxPacketSum = ").append(rxPacketSum2).append(", txPacketSum = ").append(txPacketSum6).append(", rxPowerSum = ");
        double rxPowerSum7 = rxPowerSum;
        String str6 = str;
        LogUtils.i(str6, sbAppend.append(rxPowerSum7).append(", txPowerSum = ").append(txPowerSum2).append(", period = ").append(period).toString());
        double modemPower = rxPowerSum7 + txPowerSum2;
        String str7 = "data";
        if (modemPower <= MAX_POWER) {
            ratio = rxPowerSum7;
            rxPowerSum2 = txPowerSum2;
        } else {
            LogUtils.e(str6, "modem modemPower = " + modemPower + " > MAX_POWER = " + MAX_POWER, System.currentTimeMillis(), "data");
            double ratio2 = MAX_POWER / modemPower;
            double txPowerSum3 = txPowerSum2 * ratio2;
            ratio = rxPowerSum7 * ratio2;
            rxPowerSum2 = txPowerSum3;
        }
        Iterator it2 = delta.iterator();
        long systemRxPackets4 = 0;
        long systemTxPackets5 = 0;
        double systemTxPower = 0.0d;
        double systemTxPower2 = 0.0d;
        while (it2.hasNext()) {
            NetworkStats.Entry entry2 = (NetworkStats.Entry) it2.next();
            double txPowerSum4 = rxPowerSum2;
            long rxPackets2 = entry2.getRxPackets();
            long systemRxPackets5 = systemRxPackets4;
            long txPackets2 = entry2.getTxPackets();
            if (rxPackets2 <= 0 && txPackets2 <= 0) {
                systemTxPackets2 = systemTxPackets5;
                txPacketSum3 = txPacketSum6;
                rxPacketSum = rxPacketSum2;
                rxPowerSum3 = ratio;
                str3 = str6;
                str4 = str7;
            } else if (rxPackets2 > rxPacketSum2) {
                systemTxPackets2 = systemTxPackets5;
                txPacketSum3 = txPacketSum6;
                rxPacketSum = rxPacketSum2;
                rxPowerSum3 = ratio;
                str3 = str6;
                str4 = str7;
            } else if (txPackets2 > txPacketSum6) {
                systemTxPackets2 = systemTxPackets5;
                txPacketSum3 = txPacketSum6;
                rxPacketSum = rxPacketSum2;
                rxPowerSum3 = ratio;
                str3 = str6;
                str4 = str7;
            } else {
                int uid = VivoPkgHelper.mapUid(entry2.getUid());
                if (uid < 1000) {
                    systemTxPackets2 = systemTxPackets5;
                    txPacketSum3 = txPacketSum6;
                    rxPacketSum = rxPacketSum2;
                    rxPowerSum3 = ratio;
                    str3 = str6;
                    str4 = str7;
                } else {
                    VivoPkgHelper.UidState uidState2 = VivoPkgHelper.getInstance().getUidState(uid);
                    if (uidState2 == null) {
                        systemTxPackets2 = systemTxPackets5;
                        txPacketSum3 = txPacketSum6;
                        rxPacketSum = rxPacketSum2;
                        rxPowerSum3 = ratio;
                        str3 = str6;
                        str4 = str7;
                    } else {
                        String str8 = str7;
                        if (uidState2.appId == 1000) {
                            if (rxPackets2 <= 0) {
                                txPacketSum4 = txPacketSum6;
                                rxPowerSum4 = ratio;
                                systemRxPackets3 = systemRxPackets5;
                            } else {
                                systemRxPackets3 = systemRxPackets5 + rxPackets2;
                                txPacketSum4 = txPacketSum6;
                                rxPowerSum4 = ratio;
                                systemTxPower2 += (rxPackets2 * ratio) / rxPacketSum2;
                            }
                            if (txPackets2 <= 0) {
                                txPacketSum6 = txPacketSum4;
                                systemRxPackets4 = systemRxPackets3;
                                rxPowerSum2 = txPowerSum4;
                                str7 = str8;
                                ratio = rxPowerSum4;
                            } else {
                                long txPacketSum7 = txPacketSum4;
                                systemTxPower += (txPackets2 * txPowerSum4) / txPacketSum7;
                                txPacketSum6 = txPacketSum7;
                                systemRxPackets4 = systemRxPackets3;
                                rxPowerSum2 = txPowerSum4;
                                systemTxPackets5 += txPackets2;
                                str7 = str8;
                                ratio = rxPowerSum4;
                            }
                        } else {
                            rxPowerSum3 = ratio;
                            long txPacketSum8 = txPacketSum6;
                            double power = 0.0d;
                            if (rxPackets2 > 0) {
                                systemTxPackets3 = systemTxPackets5;
                                str3 = str6;
                                power = 0.0d + ((rxPackets2 * rxPowerSum3) / rxPacketSum2);
                            } else {
                                systemTxPackets3 = systemTxPackets5;
                                str3 = str6;
                            }
                            if (txPackets2 > 0) {
                                power += (txPackets2 * txPowerSum4) / txPacketSum8;
                            }
                            double power2 = power;
                            if (power2 <= 0.0d) {
                                rxPacketSum = rxPacketSum2;
                                txPacketSum3 = txPacketSum8;
                                str4 = str8;
                                systemTxPackets2 = systemTxPackets3;
                            } else if (uidState2.multiPkg) {
                                if (uidState2.pkgList == null) {
                                    rxPacketSum = rxPacketSum2;
                                    txPacketSum3 = txPacketSum8;
                                    str4 = str8;
                                    systemTxPackets2 = systemTxPackets3;
                                } else {
                                    long totalActiveTime2 = 0;
                                    for (VivoPkgHelper.PkgState pkg : uidState2.pkgList.values()) {
                                        if (pkg == null || pkg.dev == null) {
                                            txPacketSum8 = txPacketSum8;
                                        } else if (pkg.dev.sharedNetActive == null) {
                                            txPacketSum8 = txPacketSum8;
                                        } else {
                                            totalActiveTime2 += pkg.mState.getTotalActiveTime(upTime) - pkg.dev.sharedNetActive.modemActiveTime;
                                            txPacketSum8 = txPacketSum8;
                                        }
                                    }
                                    txPacketSum3 = txPacketSum8;
                                    long txPacketSum9 = upTime;
                                    if (totalActiveTime2 > 0) {
                                        for (VivoPkgHelper.PkgState pkg2 : uidState2.pkgList.values()) {
                                            if (pkg2 == null || pkg2.dev == null) {
                                                systemTxPackets3 = systemTxPackets3;
                                                txPacketSum9 = upTime;
                                            } else if (pkg2.dev.sharedNetActive != null) {
                                                VivoPkgHelper.UidState uidState3 = uidState2;
                                                long rxPacketSum3 = rxPacketSum2;
                                                double curPower = ((pkg2.mState.getTotalActiveTime(txPacketSum9) - pkg2.dev.sharedNetActive.modemActiveTime) * power2) / totalActiveTime2;
                                                if (curPower > 0.0d) {
                                                    totalActiveTime = totalActiveTime2;
                                                    systemTxPackets4 = systemTxPackets3;
                                                    uidState = uidState3;
                                                    str5 = str8;
                                                    addPowerToPkg(pkg2, curPower, rxPackets2, txPackets2);
                                                } else {
                                                    uidState = uidState3;
                                                    totalActiveTime = totalActiveTime2;
                                                    str5 = str8;
                                                    systemTxPackets4 = systemTxPackets3;
                                                }
                                                uidState2 = uidState;
                                                str8 = str5;
                                                rxPacketSum2 = rxPacketSum3;
                                                totalActiveTime2 = totalActiveTime;
                                                systemTxPackets3 = systemTxPackets4;
                                                txPacketSum9 = upTime;
                                            }
                                        }
                                        rxPacketSum = rxPacketSum2;
                                        str4 = str8;
                                        systemTxPackets2 = systemTxPackets3;
                                    } else {
                                        rxPacketSum = rxPacketSum2;
                                        str4 = str8;
                                        systemTxPackets2 = systemTxPackets3;
                                    }
                                }
                            } else {
                                rxPacketSum = rxPacketSum2;
                                txPacketSum3 = txPacketSum8;
                                str4 = str8;
                                systemTxPackets2 = systemTxPackets3;
                                addPowerToPkg(uidState2.curPkg, power2, rxPackets2, txPackets2);
                            }
                        }
                    }
                }
            }
            str7 = str4;
            rxPowerSum2 = txPowerSum4;
            systemRxPackets4 = systemRxPackets5;
            str6 = str3;
            ratio = rxPowerSum3;
            txPacketSum6 = txPacketSum3;
            rxPacketSum2 = rxPacketSum;
            systemTxPackets5 = systemTxPackets2;
        }
        long systemTxPackets6 = systemTxPackets5;
        long systemRxPackets6 = systemRxPackets4;
        String str9 = str6;
        String str10 = str7;
        if (netData == null) {
            j = upTime;
        } else if (systemTxPower2 > 0.0d || systemTxPower > 0.0d) {
            for (SysNetInfo.NetData data : netData.values()) {
                if (data != null) {
                    if (data.rx > systemRxPackets6) {
                        systemRxPackets = systemRxPackets6;
                    } else if (data.tx > systemTxPackets6) {
                        systemRxPackets = systemRxPackets6;
                    } else {
                        VivoPkgHelper.UidState uidState4 = VivoPkgHelper.getInstance().getUidState(data.uid);
                        if (uidState4 != null && uidState4.appId == 1000 && (pkgState = uidState4.getPkgState(data.pkgName)) != null) {
                            double power3 = 0.0d;
                            if (data.rx > 0) {
                                systemRxPackets2 = systemRxPackets6;
                                power3 = 0.0d + ((data.rx * systemTxPower2) / systemRxPackets2);
                            } else {
                                systemRxPackets2 = systemRxPackets6;
                            }
                            if (data.tx > 0) {
                                systemTxPackets = systemTxPackets6;
                                power3 += (data.tx * systemTxPower) / systemTxPackets;
                            } else {
                                systemTxPackets = systemTxPackets6;
                            }
                            double power4 = power3;
                            if (power4 > 0.0d) {
                                systemTxPackets6 = systemTxPackets;
                                addPowerToPkg(pkgState, power4, data.rx, data.tx);
                            } else {
                                systemTxPackets6 = systemTxPackets;
                            }
                            systemRxPackets6 = systemRxPackets2;
                        }
                    }
                    long systemTxPackets7 = systemTxPackets6;
                    if (upTime > 60000) {
                        LogUtils.e(str9, data.pkgName + ", uid = " + data.uid + ", modem data.rx = " + data.rx + ", systemRxPackets = " + systemRxPackets + ", data.tx = " + data.tx + ", systemTxPackets = " + systemTxPackets7 + ", upTime = " + upTime, System.currentTimeMillis(), str10);
                    }
                    systemTxPackets6 = systemTxPackets7;
                    systemRxPackets6 = systemRxPackets;
                }
            }
            j = upTime;
        } else {
            j = upTime;
        }
        stashNetActiveTime(j);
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
                        pkgState.dev.sharedNetActive.modemActiveTime = pkgState.mState.getTotalActiveTime(upTime);
                    }
                }
            }
        }
    }

    private double calculateModemPowerByRate(long bytes, double[] weights, long period) {
        double weight = 0.0d;
        double byteRate = bytes / (1000 * period);
        if (byteRate < 102.4d) {
            weight = weights[0];
        } else if (byteRate >= 102.4d && byteRate < 1024.0d) {
            weight = weights[1];
        } else if (byteRate >= 1024.0d && byteRate < 10240.0d) {
            weight = weights[2];
        } else if (byteRate >= 10240.0d && byteRate < 102400.0d) {
            weight = weights[3];
        } else if (byteRate >= 102400.0d && byteRate < 1048576.0d) {
            weight = weights[4];
        } else if (byteRate >= 1048576.0d && byteRate < 1.048576E7d) {
            weight = weights[5];
        } else if (byteRate >= 1.048576E7d && byteRate < 5.24288E7d) {
            weight = weights[6];
        } else if (byteRate >= 5.24288E7d) {
            weight = weights[7];
        }
        return (period * weight) / 1000.0d;
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(VivoPkgHelper.PkgState forePkg, long curTime, long upTime, boolean change) {
        if (change) {
            updatePower(curTime, upTime);
        }
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void init(long curTime, long upTime, PowerProfile profile) {
        for (int i = 0; i < this.MODEM_RX_WEIGHTS.length; i++) {
            double power = profile.getAveragePowerOrDefault("modem.rx" + i, -1.0d);
            if (power > 0.0d) {
                this.MODEM_RX_WEIGHTS[i] = power;
            }
            double power2 = profile.getAveragePowerOrDefault("modem.tx" + i, -1.0d);
            if (power2 > 0.0d) {
                this.MODEM_TX_WEIGHTS[i] = power2;
            }
        }
        this.mNetworkStatsManager = VivoBatteryStats.getInstance().getNetworkStatsManager();
        if (this.mNetworkStatsManager != null) {
            this.mLastNetworkStats = this.mNetworkStatsManager.getMobileUidStats();
        }
        SysNetInfo.getInstance().getModemSysNetData(curTime);
        stashNetActiveTime(upTime);
        LogUtils.w(CalcControl.Calc.TAG, "ModemCalc init curTime = " + curTime + ", upTime = " + upTime + ", RX = " + Arrays.toString(this.MODEM_RX_WEIGHTS) + ", TX = " + Arrays.toString(this.MODEM_TX_WEIGHTS));
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void dump(PrintWriter pw) {
        pw.println("MODEM: MODEM_RX_WEIGHTS = " + Arrays.toString(this.MODEM_RX_WEIGHTS) + ", MODEM_TX_WEIGHTS = " + Arrays.toString(this.MODEM_TX_WEIGHTS));
    }

    public static ModemCalc getInstance() {
        return sInstance;
    }
}
