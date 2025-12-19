package com.android.server.am.frozen.policy;

/* loaded from: classes.dex */
public class TcpInfo {
    private long bornStamp;
    private int dport;
    private String dstAddress;
    private int family;
    private int ifIndex;
    private int pid;
    private int sport;
    private String srcAddress;
    private long tcpMstamp;
    private int uid;

    public TcpInfo(int uid, int pid, int family, int sport, int dport, String srcAddress, String dstAddress, int ifIndex, long tcpMstamp, long bornStamp) {
        this.uid = uid;
        this.pid = pid;
        this.family = family;
        this.sport = sport;
        this.dport = dport;
        this.srcAddress = srcAddress;
        this.dstAddress = dstAddress;
        this.ifIndex = ifIndex;
        this.tcpMstamp = tcpMstamp;
        this.bornStamp = bornStamp;
    }

    public TcpInfo(int uid, int pid, int family, int sport, int dport, String srcAddress, String dstAddress, int ifIndex) {
        this(uid, pid, family, sport, dport, srcAddress, dstAddress, ifIndex, 0L, 0L);
    }

    public int getUid() {
        return this.uid;
    }

    public void setUid(int uid) {
        this.uid = uid;
    }

    public int getPid() {
        return this.pid;
    }

    public void setPid(int pid) {
        this.pid = pid;
    }

    public int getFamily() {
        return this.family;
    }

    public void setFamily(int family) {
        this.family = family;
    }

    public int getSport() {
        return this.sport;
    }

    public void setSport(int sport) {
        this.sport = sport;
    }

    public int getDport() {
        return this.dport;
    }

    public void setDport(int dport) {
        this.dport = dport;
    }

    public String getSrcAddress() {
        return this.srcAddress;
    }

    public void setSrcAddress(String srcAddress) {
        this.srcAddress = srcAddress;
    }

    public String getDstAddress() {
        return this.dstAddress;
    }

    public void setDstAddress(String dstAddress) {
        this.dstAddress = dstAddress;
    }

    public int getIfIndex() {
        return this.ifIndex;
    }

    public void setIfIndex(int ifIndex) {
        this.ifIndex = ifIndex;
    }

    public long getTcpMstamp() {
        return this.tcpMstamp;
    }

    public void setTcpMstamp(long tcpMstamp) {
        this.tcpMstamp = tcpMstamp;
    }

    public long getBornStamp() {
        return this.bornStamp;
    }

    public void setBornStamp(long bornStamp) {
        this.bornStamp = bornStamp;
    }
}
