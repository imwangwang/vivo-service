package vendor.vivoservices.x.com.android.net.module.util.netlink;

import java.nio.ByteBuffer;

/* loaded from: classes2.dex */
public class StructNdaCacheInfo {
    public static final int STRUCT_SIZE = 16;
    public int ndm_confirmed;
    public int ndm_refcnt;
    public int ndm_updated;
    public int ndm_used;

    private static boolean hasAvailableSpace(ByteBuffer byteBuffer) {
        return byteBuffer != null && byteBuffer.remaining() >= 16;
    }

    public static StructNdaCacheInfo parse(ByteBuffer byteBuffer) {
        if (!hasAvailableSpace(byteBuffer)) {
            return null;
        }
        StructNdaCacheInfo struct = new StructNdaCacheInfo();
        struct.ndm_used = byteBuffer.getInt();
        struct.ndm_confirmed = byteBuffer.getInt();
        struct.ndm_updated = byteBuffer.getInt();
        struct.ndm_refcnt = byteBuffer.getInt();
        return struct;
    }

    public long lastUsed() {
        return NetlinkUtils.ticksToMilliSeconds(this.ndm_used);
    }

    public long lastConfirmed() {
        return NetlinkUtils.ticksToMilliSeconds(this.ndm_confirmed);
    }

    public long lastUpdated() {
        return NetlinkUtils.ticksToMilliSeconds(this.ndm_updated);
    }

    public String toString() {
        return "NdaCacheInfo{ ndm_used{" + lastUsed() + "}, ndm_confirmed{" + lastConfirmed() + "}, ndm_updated{" + lastUpdated() + "}, ndm_refcnt{" + this.ndm_refcnt + "} }";
    }
}
