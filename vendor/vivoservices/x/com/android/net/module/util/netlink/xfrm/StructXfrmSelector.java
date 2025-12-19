package vendor.vivoservices.x.com.android.net.module.util.netlink.xfrm;

import vendor.vivoservices.x.com.android.net.module.util.Struct;

/* loaded from: classes2.dex */
public class StructXfrmSelector extends Struct {
    public static final int STRUCT_SIZE = 56;

    @Struct.Field(order = 2, type = Struct.Type.UBE16)
    public final int dPort;

    @Struct.Field(order = 3, type = Struct.Type.UBE16)
    public final int dPortMask;

    @Struct.Field(order = 10, type = Struct.Type.S32)
    public final int ifIndex;

    @Struct.Field(arraysize = 16, order = 0, type = Struct.Type.ByteArray)
    public final byte[] nestedStructDAddr;

    @Struct.Field(arraysize = 16, order = 1, type = Struct.Type.ByteArray)
    public final byte[] nestedStructSAddr;

    @Struct.Field(order = 7, padding = 1, type = Struct.Type.U8)
    public final short prefixlenD;

    @Struct.Field(order = 8, padding = 1, type = Struct.Type.U8)
    public final short prefixlenS;

    @Struct.Field(order = 9, padding = 1, type = Struct.Type.U8)
    public final short proto;

    @Struct.Field(order = 4, type = Struct.Type.UBE16)
    public final int sPort;

    @Struct.Field(order = 5, type = Struct.Type.UBE16)
    public final int sPortMask;

    @Struct.Field(order = 6, type = Struct.Type.U16)
    public final int selectorFamily;

    @Struct.Field(order = 11, type = Struct.Type.S32)
    public final int user;

    public StructXfrmSelector(byte[] nestedStructDAddr, byte[] nestedStructSAddr, int dPort, int dPortMask, int sPort, int sPortMask, int selectorFamily, short prefixlenD, short prefixlenS, short proto, int ifIndex, int user) {
        this.nestedStructDAddr = (byte[]) nestedStructDAddr.clone();
        this.nestedStructSAddr = (byte[]) nestedStructSAddr.clone();
        this.dPort = dPort;
        this.dPortMask = dPortMask;
        this.sPort = sPort;
        this.sPortMask = sPortMask;
        this.selectorFamily = selectorFamily;
        this.prefixlenD = prefixlenD;
        this.prefixlenS = prefixlenS;
        this.proto = proto;
        this.ifIndex = ifIndex;
        this.user = user;
    }

    public StructXfrmSelector(int selectorFamily) {
        this(new byte[16], new byte[16], 0, 0, 0, 0, selectorFamily, (short) 0, (short) 0, (short) 0, 0, 0);
    }
}
