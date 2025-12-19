package vendor.vivoservices.x.com.android.net.module.util.netlink.xfrm;

import java.math.BigInteger;
import vendor.vivoservices.x.com.android.net.module.util.Struct;

/* loaded from: classes2.dex */
public class StructXfrmLifetimeCfg extends Struct {
    public static final int STRUCT_SIZE = 64;

    @Struct.Field(order = 5, type = Struct.Type.U64)
    public final BigInteger hardAddExpiresSeconds;

    @Struct.Field(order = 1, type = Struct.Type.U64)
    public final BigInteger hardByteLimit;

    @Struct.Field(order = 3, type = Struct.Type.U64)
    public final BigInteger hardPacketLimit;

    @Struct.Field(order = 7, type = Struct.Type.U64)
    public final BigInteger hardUseExpiresSeconds;

    @Struct.Field(order = 4, type = Struct.Type.U64)
    public final BigInteger softAddExpiresSeconds;

    @Struct.Field(order = 0, type = Struct.Type.U64)
    public final BigInteger softByteLimit;

    @Struct.Field(order = 2, type = Struct.Type.U64)
    public final BigInteger softPacketLimit;

    @Struct.Field(order = 6, type = Struct.Type.U64)
    public final BigInteger softUseExpiresSeconds;

    public StructXfrmLifetimeCfg(BigInteger softByteLimit, BigInteger hardByteLimit, BigInteger softPacketLimit, BigInteger hardPacketLimit, BigInteger softAddExpiresSeconds, BigInteger hardAddExpiresSeconds, BigInteger softUseExpiresSeconds, BigInteger hardUseExpiresSeconds) {
        this.softByteLimit = softByteLimit;
        this.hardByteLimit = hardByteLimit;
        this.softPacketLimit = softPacketLimit;
        this.hardPacketLimit = hardPacketLimit;
        this.softAddExpiresSeconds = softAddExpiresSeconds;
        this.hardAddExpiresSeconds = hardAddExpiresSeconds;
        this.softUseExpiresSeconds = softUseExpiresSeconds;
        this.hardUseExpiresSeconds = hardUseExpiresSeconds;
    }

    public StructXfrmLifetimeCfg() {
        this(XfrmNetlinkMessage.XFRM_INF, XfrmNetlinkMessage.XFRM_INF, XfrmNetlinkMessage.XFRM_INF, XfrmNetlinkMessage.XFRM_INF, BigInteger.ZERO, BigInteger.ZERO, BigInteger.ZERO, BigInteger.ZERO);
    }
}
