package com.vivo.fuzzylocationservice;

import android.os.Parcel;
import android.os.Parcelable;

/* loaded from: classes.dex */
public class FuzzyLocationReport implements Parcelable {
    public static final Parcelable.Creator<FuzzyLocationReport> CREATOR = new Parcelable.Creator<FuzzyLocationReport>() { // from class: com.vivo.fuzzylocationservice.FuzzyLocationReport.1
        /* JADX WARN: Can't rename method to resolve collision */
        @Override // android.os.Parcelable.Creator
        public FuzzyLocationReport createFromParcel(Parcel in) {
            return new FuzzyLocationReport(in);
        }

        /* JADX WARN: Can't rename method to resolve collision */
        @Override // android.os.Parcelable.Creator
        public FuzzyLocationReport[] newArray(int size) {
            return new FuzzyLocationReport[size];
        }
    };
    public static final String DATA_KEY = "FuzzyLocationReport";
    private String distance;
    private String errorCode;
    private long fuzzyCid;
    private int fuzzyLac;
    private double fuzzyLatitude;
    private double fuzzyLongitude;
    private String fuzzyMcc;
    private String fuzzyMnc;
    private long fuzzyUpdateTime;
    private String fuzzyVersion;
    private String locationSource;
    private String networkStatus;
    private long realCid;
    private int realLac;
    private String realMcc;
    private String realMnc;
    private long realUpdateTime;
    private String requestSign;
    private String requestSuccess;
    private String responseCode;
    private String serverCode;
    private String sqliteSize;
    private String sqliteVersion;
    private String updateCellSuccess;

    public FuzzyLocationReport() {
    }

    public FuzzyLocationReport(String realMcc, String realMnc, long realCid, int realLac, long realUpdateTime, double fuzzyLatitude, double fuzzyLongitude, String fuzzyMcc, String fuzzyMnc, long fuzzyCid, int fuzzyLac, long fuzzyUpdateTime, String fuzzyVersion, String updateCellSuccess, String locationSource, String distance, String sqliteSize, String sqliteVersion, String networkStatus, String requestSign, String requestSuccess, String responseCode, String serverCode, String errorCode) {
        this.realMcc = realMcc;
        this.realMnc = realMnc;
        this.realCid = realCid;
        this.realLac = realLac;
        this.realUpdateTime = realUpdateTime;
        this.fuzzyLatitude = fuzzyLatitude;
        this.fuzzyLongitude = fuzzyLongitude;
        this.fuzzyMcc = fuzzyMcc;
        this.fuzzyMnc = fuzzyMnc;
        this.fuzzyCid = fuzzyCid;
        this.fuzzyLac = fuzzyLac;
        this.fuzzyUpdateTime = fuzzyUpdateTime;
        this.fuzzyVersion = fuzzyVersion;
        this.updateCellSuccess = updateCellSuccess;
        this.locationSource = locationSource;
        this.distance = distance;
        this.sqliteSize = sqliteSize;
        this.sqliteVersion = sqliteVersion;
        this.networkStatus = networkStatus;
        this.requestSign = requestSign;
        this.requestSuccess = requestSuccess;
        this.responseCode = responseCode;
        this.serverCode = serverCode;
        this.errorCode = errorCode;
    }

    public String toString() {
        return "FuzzyLocationReport{realMcc='" + this.realMcc + "', realMnc='" + this.realMnc + "', realCid=" + this.realCid + ", realLac=" + this.realLac + ", realUpdateTime=" + this.realUpdateTime + ", fuzzyLatitude=" + this.fuzzyLatitude + ", fuzzyLongitude=" + this.fuzzyLongitude + ", fuzzyMcc='" + this.fuzzyMcc + "', fuzzyMnc='" + this.fuzzyMnc + "', fuzzyCid=" + this.fuzzyCid + ", fuzzyLac=" + this.fuzzyLac + ", fuzzyUpdateTime=" + this.fuzzyUpdateTime + ", fuzzyVersion='" + this.fuzzyVersion + "', updateCellSuccess='" + this.updateCellSuccess + "', locationSource='" + this.locationSource + "', distance='" + this.distance + "', sqliteSize='" + this.sqliteSize + "', sqliteVersion='" + this.sqliteVersion + "', networkStatus='" + this.networkStatus + "', requestSign='" + this.requestSign + "', requestSuccess='" + this.requestSuccess + "', responseCode='" + this.responseCode + "', serverCode='" + this.serverCode + "', errorCode='" + this.errorCode + "'}";
    }

    protected FuzzyLocationReport(Parcel in) {
        this.realMcc = in.readString();
        this.realMnc = in.readString();
        this.realCid = in.readLong();
        this.realLac = in.readInt();
        this.realUpdateTime = in.readLong();
        this.fuzzyLatitude = in.readDouble();
        this.fuzzyLongitude = in.readDouble();
        this.fuzzyMcc = in.readString();
        this.fuzzyMnc = in.readString();
        this.fuzzyCid = in.readLong();
        this.fuzzyLac = in.readInt();
        this.fuzzyUpdateTime = in.readLong();
        this.fuzzyVersion = in.readString();
        this.updateCellSuccess = in.readString();
        this.locationSource = in.readString();
        this.distance = in.readString();
        this.sqliteSize = in.readString();
        this.sqliteVersion = in.readString();
        this.networkStatus = in.readString();
        this.requestSign = in.readString();
        this.requestSuccess = in.readString();
        this.responseCode = in.readString();
        this.serverCode = in.readString();
        this.errorCode = in.readString();
    }

    @Override // android.os.Parcelable
    public int describeContents() {
        return 0;
    }

    @Override // android.os.Parcelable
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(this.realMcc);
        dest.writeString(this.realMnc);
        dest.writeLong(this.realCid);
        dest.writeInt(this.realLac);
        dest.writeLong(this.realUpdateTime);
        dest.writeDouble(this.fuzzyLatitude);
        dest.writeDouble(this.fuzzyLongitude);
        dest.writeString(this.fuzzyMcc);
        dest.writeString(this.fuzzyMnc);
        dest.writeLong(this.fuzzyCid);
        dest.writeInt(this.fuzzyLac);
        dest.writeLong(this.fuzzyUpdateTime);
        dest.writeString(this.fuzzyVersion);
        dest.writeString(this.updateCellSuccess);
        dest.writeString(this.locationSource);
        dest.writeString(this.distance);
        dest.writeString(this.sqliteSize);
        dest.writeString(this.sqliteVersion);
        dest.writeString(this.networkStatus);
        dest.writeString(this.requestSign);
        dest.writeString(this.requestSuccess);
        dest.writeString(this.responseCode);
        dest.writeString(this.serverCode);
        dest.writeString(this.errorCode);
    }

    public String getRealMcc() {
        return this.realMcc;
    }

    public void setRealMcc(String realMcc) {
        this.realMcc = realMcc;
    }

    public String getRealMnc() {
        return this.realMnc;
    }

    public void setRealMnc(String realMnc) {
        this.realMnc = realMnc;
    }

    public long getRealCid() {
        return this.realCid;
    }

    public void setRealCid(long realCid) {
        this.realCid = realCid;
    }

    public int getRealLac() {
        return this.realLac;
    }

    public void setRealLac(int realLac) {
        this.realLac = realLac;
    }

    public long getRealUpdateTime() {
        return this.realUpdateTime;
    }

    public void setRealUpdateTime(long realUpdateTime) {
        this.realUpdateTime = realUpdateTime;
    }

    public double getFuzzyLatitude() {
        return this.fuzzyLatitude;
    }

    public void setFuzzyLatitude(double fuzzyLatitude) {
        this.fuzzyLatitude = fuzzyLatitude;
    }

    public double getFuzzyLongitude() {
        return this.fuzzyLongitude;
    }

    public void setFuzzyLongitude(double fuzzyLongitude) {
        this.fuzzyLongitude = fuzzyLongitude;
    }

    public String getFuzzyMcc() {
        return this.fuzzyMcc;
    }

    public void setFuzzyMcc(String fuzzyMcc) {
        this.fuzzyMcc = fuzzyMcc;
    }

    public String getFuzzyMnc() {
        return this.fuzzyMnc;
    }

    public void setFuzzyMnc(String fuzzyMnc) {
        this.fuzzyMnc = fuzzyMnc;
    }

    public long getFuzzyCid() {
        return this.fuzzyCid;
    }

    public void setFuzzyCid(long fuzzyCid) {
        this.fuzzyCid = fuzzyCid;
    }

    public int getFuzzyLac() {
        return this.fuzzyLac;
    }

    public void setFuzzyLac(int fuzzyLac) {
        this.fuzzyLac = fuzzyLac;
    }

    public long getFuzzyUpdateTime() {
        return this.fuzzyUpdateTime;
    }

    public void setFuzzyUpdateTime(long fuzzyUpdateTime) {
        this.fuzzyUpdateTime = fuzzyUpdateTime;
    }

    public String getFuzzyVersion() {
        return this.fuzzyVersion;
    }

    public void setFuzzyVersion(String fuzzyVersion) {
        this.fuzzyVersion = fuzzyVersion;
    }

    public String getUpdateCellSuccess() {
        return this.updateCellSuccess;
    }

    public void setUpdateCellSuccess(String updateCellSuccess) {
        this.updateCellSuccess = updateCellSuccess;
    }

    public String getLocationSource() {
        return this.locationSource;
    }

    public void setLocationSource(String locationSource) {
        this.locationSource = locationSource;
    }

    public String getDistance() {
        return this.distance;
    }

    public void setDistance(String distance) {
        this.distance = distance;
    }

    public String getSqliteSize() {
        return this.sqliteSize;
    }

    public void setSqliteSize(String sqliteSize) {
        this.sqliteSize = sqliteSize;
    }

    public String getSqliteVersion() {
        return this.sqliteVersion;
    }

    public void setSqliteVersion(String sqliteVersion) {
        this.sqliteVersion = sqliteVersion;
    }

    public String getNetworkStatus() {
        return this.networkStatus;
    }

    public void setNetworkStatus(String networkStatus) {
        this.networkStatus = networkStatus;
    }

    public String getRequestSign() {
        return this.requestSign;
    }

    public void setRequestSign(String requestSign) {
        this.requestSign = requestSign;
    }

    public String getRequestSuccess() {
        return this.requestSuccess;
    }

    public void setRequestSuccess(String requestSuccess) {
        this.requestSuccess = requestSuccess;
    }

    public String getResponseCode() {
        return this.responseCode;
    }

    public void setResponseCode(String responseCode) {
        this.responseCode = responseCode;
    }

    public String getServerCode() {
        return this.serverCode;
    }

    public void setServerCode(String serverCode) {
        this.serverCode = serverCode;
    }

    public String getErrorCode() {
        return this.errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }
}
