package vendor.vivoservices.x.com.android.net.module.util.netlink;

import java.nio.ByteBuffer;
import vendor.vivoservices.x.com.android.net.module.util.Struct;

/* loaded from: classes2.dex */
public class StructPrefixMsg extends Struct {
    public static final int STRUCT_SIZE = 12;

    @Struct.Field(order = 0, padding = 3, type = Struct.Type.U8)
    public final short prefix_family;

    @Struct.Field(order = 4, padding = 1, type = Struct.Type.U8)
    public final short prefix_flags;

    @Struct.Field(order = 1, type = Struct.Type.S32)
    public final int prefix_ifindex;

    @Struct.Field(order = 3, type = Struct.Type.U8)
    public final short prefix_len;

    @Struct.Field(order = 2, type = Struct.Type.U8)
    public final short prefix_type;

    public StructPrefixMsg(short family, int ifindex, short type, short len, short flags) {
        this.prefix_family = family;
        this.prefix_ifindex = ifindex;
        this.prefix_type = type;
        this.prefix_len = len;
        this.prefix_flags = flags;
    }

    public static StructPrefixMsg parse(ByteBuffer byteBuffer) {
        if (byteBuffer.remaining() < 12) {
            throw new IllegalArgumentException("Invalid bytebuffer remaining size " + byteBuffer.remaining() + "for prefix_msg struct.");
        }
        return (StructPrefixMsg) Struct.parse(StructPrefixMsg.class, byteBuffer);
    }

    public void pack(ByteBuffer byteBuffer) {
        writeToByteBuffer(byteBuffer);
    }
}
