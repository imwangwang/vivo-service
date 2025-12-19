package vendor.vivoservices.x.com.android.net.module.util.netlink.xfrm;

import java.net.InetAddress;
import vendor.vivoservices.x.com.android.net.module.util.Struct;

/* loaded from: classes2.dex */
public class StructXfrmId extends Struct {
    public static final int STRUCT_SIZE = 24;

    @Struct.Computed
    private final StructXfrmAddressT mDestXfrmAddressT;

    @Struct.Field(arraysize = 16, order = 0, type = Struct.Type.ByteArray)
    public final byte[] nestedStructDAddr;

    @Struct.Field(order = 2, padding = 3, type = Struct.Type.U8)
    public final short proto;

    @Struct.Field(order = 1, type = Struct.Type.UBE32)
    public final long spi;

    public StructXfrmId(byte[] nestedStructDAddr, long spi, short proto) {
        this.nestedStructDAddr = (byte[]) nestedStructDAddr.clone();
        this.spi = spi;
        this.proto = proto;
        this.mDestXfrmAddressT = new StructXfrmAddressT(this.nestedStructDAddr);
    }

    public StructXfrmId(InetAddress destAddress, long spi, short proto) {
        this(new StructXfrmAddressT(destAddress).writeToBytes(), spi, proto);
    }

    public InetAddress getDestAddress(int family) {
        return this.mDestXfrmAddressT.getAddress(family);
    }
}
