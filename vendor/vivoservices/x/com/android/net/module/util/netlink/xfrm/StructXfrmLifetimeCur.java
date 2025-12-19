package vendor.vivoservices.x.com.android.net.module.util.netlink.xfrm;

import java.math.BigInteger;
import vendor.vivoservices.x.com.android.net.module.util.Struct;

/* loaded from: classes2.dex */
public class StructXfrmLifetimeCur extends Struct {
    public static final int STRUCT_SIZE = 32;

    @Struct.Field(order = 2, type = Struct.Type.U64)
    public final BigInteger addTime;

    @Struct.Field(order = 0, type = Struct.Type.U64)
    public final BigInteger bytes;

    @Struct.Field(order = 1, type = Struct.Type.U64)
    public final BigInteger packets;

    @Struct.Field(order = 3, type = Struct.Type.U64)
    public final BigInteger useTime;

    public StructXfrmLifetimeCur(BigInteger bytes, BigInteger packets, BigInteger addTime, BigInteger useTime) {
        this.bytes = bytes;
        this.packets = packets;
        this.addTime = addTime;
        this.useTime = useTime;
    }
}
