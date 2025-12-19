package vendor.vivoservices.x.com.android.net.module.util.netlink.xfrm;

import java.net.InetAddress;
import vendor.vivoservices.x.com.android.net.module.util.Struct;

/* loaded from: classes2.dex */
public class StructXfrmUsersaId extends Struct {
    public static final int STRUCT_SIZE = 24;

    @Struct.Field(order = 2, type = Struct.Type.U16)
    public final int family;

    @Struct.Computed
    private final StructXfrmAddressT mDestXfrmAddressT;

    @Struct.Field(arraysize = 16, order = 0, type = Struct.Type.ByteArray)
    public final byte[] nestedStructDAddr;

    @Struct.Field(order = 3, padding = 1, type = Struct.Type.U8)
    public final short proto;

    @Struct.Field(order = 1, type = Struct.Type.UBE32)
    public final long spi;

    public StructXfrmUsersaId(byte[] nestedStructDAddr, long spi, int family, short proto) {
        this.nestedStructDAddr = (byte[]) nestedStructDAddr.clone();
        this.spi = spi;
        this.family = family;
        this.proto = proto;
        this.mDestXfrmAddressT = new StructXfrmAddressT(this.nestedStructDAddr);
    }

    public StructXfrmUsersaId(InetAddress destAddress, long spi, int family, short proto) {
        this(new StructXfrmAddressT(destAddress).writeToBytes(), spi, family, proto);
    }

    public InetAddress getDestAddress() {
        return this.mDestXfrmAddressT.getAddress(this.family);
    }
}
