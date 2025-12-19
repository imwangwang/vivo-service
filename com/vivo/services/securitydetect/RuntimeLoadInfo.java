package com.vivo.services.securitydetect;

import android.os.ParcelFileDescriptor;
import java.util.Map;
import java.util.Objects;

/* loaded from: classes.dex */
public class RuntimeLoadInfo {
    public static final int TYPE_LOAD_CMD = 3;
    public static final int TYPE_LOAD_DEX = 1;
    public static final int TYPE_LOAD_ELF = 2;
    private ParcelFileDescriptor fd;
    private String packagename;
    private Map paramMap;
    private String path;
    private int type;
    private int uid;

    public RuntimeLoadInfo(int type, String packagename, int uid, ParcelFileDescriptor fd, String path, Map paramMap) {
        this.type = type;
        this.packagename = packagename;
        this.uid = uid;
        this.fd = fd;
        this.path = path;
        this.paramMap = paramMap;
    }

    public String getPackagename() {
        return this.packagename;
    }

    public void setPackagename(String packagename) {
        this.packagename = packagename;
    }

    public int getUid() {
        return this.uid;
    }

    public void setUid(int uid) {
        this.uid = uid;
    }

    public ParcelFileDescriptor getFd() {
        return this.fd;
    }

    public void setFd(ParcelFileDescriptor fd) {
        this.fd = fd;
    }

    public String getPath() {
        return this.path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public Map getParamMap() {
        return this.paramMap;
    }

    public void setParamMap(Map paramMap) {
        this.paramMap = paramMap;
    }

    public int getType() {
        return this.type;
    }

    public void setType(int type) {
        this.type = type;
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        RuntimeLoadInfo that = (RuntimeLoadInfo) o;
        if (this.type == that.type && Objects.equals(this.packagename, that.packagename) && this.uid == that.uid) {
            if ((this.type == 1 || this.type == 2) && Objects.equals(this.path, that.path) && this.path != null) {
                return true;
            }
            if (this.type == 3 && Objects.equals(DetectUtils.createSubExtInfo(this.paramMap), DetectUtils.createSubExtInfo(that.paramMap))) {
                return true;
            }
        }
        return false;
    }

    public int hashCode() {
        return Objects.hash(Integer.valueOf(this.type), this.packagename, Integer.valueOf(this.uid), this.path, DetectUtils.createSubExtInfo(this.paramMap));
    }
}
