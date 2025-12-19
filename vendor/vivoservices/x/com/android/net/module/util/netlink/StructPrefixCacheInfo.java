package vendor.vivoservices.x.com.android.net.module.util.netlink;

import java.nio.ByteBuffer;
import vendor.vivoservices.x.com.android.net.module.util.Struct;

/* loaded from: classes2.dex */
public class StructPrefixCacheInfo extends Struct {
    public static final int STRUCT_SIZE = 8;

    @Struct.Field(order = 0, type = Struct.Type.U32)
    public final long preferred_time;

    @Struct.Field(order = 1, type = Struct.Type.U32)
    public final long valid_time;

    StructPrefixCacheInfo(long preferred, long valid) {
        this.preferred_time = preferred;
        this.valid_time = valid;
    }

    public static StructPrefixCacheInfo parse(ByteBuffer byteBuffer) {
        if (byteBuffer.remaining() < 8) {
            throw new IllegalArgumentException("Invalid bytebuffer remaining size " + byteBuffer.remaining() + " for prefix_cacheinfo attribute");
        }
        return (StructPrefixCacheInfo) Struct.parse(StructPrefixCacheInfo.class, byteBuffer);
    }

    public void pack(ByteBuffer byteBuffer) {
        writeToByteBuffer(byteBuffer);
    }
}
