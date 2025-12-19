package vendor.vivoservices.x.com.android.net.module.util.netlink;

import java.nio.ByteBuffer;
import vendor.vivoservices.x.com.android.net.module.util.Struct;

/* loaded from: classes2.dex */
public class StructRtaCacheInfo extends Struct {
    public static final int STRUCT_SIZE = 32;

    @Struct.Field(order = 0, type = Struct.Type.U32)
    public final long clntref;

    @Struct.Field(order = 3, type = Struct.Type.U32)
    public final long error;

    @Struct.Field(order = 2, type = Struct.Type.S32)
    public final int expires;

    @Struct.Field(order = 5, type = Struct.Type.U32)
    public final long id;

    @Struct.Field(order = 1, type = Struct.Type.U32)
    public final long lastuse;

    @Struct.Field(order = 6, type = Struct.Type.U32)
    public final long ts;

    @Struct.Field(order = 7, type = Struct.Type.U32)
    public final long tsage;

    @Struct.Field(order = 4, type = Struct.Type.U32)
    public final long used;

    StructRtaCacheInfo(long clntref, long lastuse, int expires, long error, long used, long id, long ts, long tsage) {
        this.clntref = clntref;
        this.lastuse = lastuse;
        this.expires = expires;
        this.error = error;
        this.used = used;
        this.id = id;
        this.ts = ts;
        this.tsage = tsage;
    }

    public static StructRtaCacheInfo parse(ByteBuffer byteBuffer) {
        if (byteBuffer.remaining() < 32) {
            return null;
        }
        return (StructRtaCacheInfo) Struct.parse(StructRtaCacheInfo.class, byteBuffer);
    }

    public void pack(ByteBuffer byteBuffer) {
        writeToByteBuffer(byteBuffer);
    }
}
