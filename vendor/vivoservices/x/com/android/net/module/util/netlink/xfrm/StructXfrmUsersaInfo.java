package vendor.vivoservices.x.com.android.net.module.util.netlink.xfrm;

import android.system.OsConstants;
import java.math.BigInteger;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import vendor.vivoservices.x.com.android.net.module.util.Struct;

/* loaded from: classes2.dex */
public class StructXfrmUsersaInfo extends Struct {
    private static final int NESTED_STRUCTS_SIZE = 204;
    public static final int STRUCT_SIZE = 224;

    @Struct.Field(order = 3, type = Struct.Type.U16)
    public final int family;

    @Struct.Field(order = 6, padding = 7, type = Struct.Type.U8)
    public final short flags;

    @Struct.Computed
    private final StructXfrmAddressT mSourceXfrmAddressT;

    @Struct.Computed
    private final StructXfrmLifetimeCur mXfrmCurrentLifetime;

    @Struct.Computed
    private final StructXfrmId mXfrmId;

    @Struct.Computed
    private final StructXfrmLifetimeCfg mXfrmLifetime;

    @Struct.Computed
    private final StructXfrmSelector mXfrmSelector;

    @Struct.Computed
    private final StructXfrmStats mXfrmStats;

    @Struct.Field(order = 4, type = Struct.Type.U8)
    public final short mode;

    @Struct.Field(arraysize = 204, order = 0, type = Struct.Type.ByteArray)
    public final byte[] nestedStructs;

    @Struct.Field(order = 5, type = Struct.Type.U8)
    public final short replayWindowLegacy;

    @Struct.Field(order = 2, type = Struct.Type.U32)
    public final long reqId;

    @Struct.Field(order = 1, type = Struct.Type.U32)
    public final long seq;

    public StructXfrmUsersaInfo(byte[] nestedStructs, long seq, long reqId, int family, short mode, short replayWindowLegacy, short flags) {
        this.nestedStructs = (byte[]) nestedStructs.clone();
        this.seq = seq;
        this.reqId = reqId;
        this.family = family;
        this.mode = mode;
        this.replayWindowLegacy = replayWindowLegacy;
        this.flags = flags;
        ByteBuffer nestedStructsBuff = ByteBuffer.wrap(nestedStructs);
        nestedStructsBuff.order(ByteOrder.nativeOrder());
        this.mXfrmSelector = (StructXfrmSelector) Struct.parse(StructXfrmSelector.class, nestedStructsBuff);
        this.mXfrmId = (StructXfrmId) Struct.parse(StructXfrmId.class, nestedStructsBuff);
        this.mSourceXfrmAddressT = (StructXfrmAddressT) Struct.parse(StructXfrmAddressT.class, nestedStructsBuff);
        this.mXfrmLifetime = (StructXfrmLifetimeCfg) Struct.parse(StructXfrmLifetimeCfg.class, nestedStructsBuff);
        this.mXfrmCurrentLifetime = (StructXfrmLifetimeCur) Struct.parse(StructXfrmLifetimeCur.class, nestedStructsBuff);
        this.mXfrmStats = (StructXfrmStats) Struct.parse(StructXfrmStats.class, nestedStructsBuff);
    }

    StructXfrmUsersaInfo(InetAddress dAddr, InetAddress sAddr, BigInteger addTime, int selectorFamily, long spi, long seq, long reqId, short proto, short mode, short replayWindowLegacy, short flags) {
        this.seq = seq;
        this.reqId = reqId;
        this.family = dAddr instanceof Inet4Address ? OsConstants.AF_INET : OsConstants.AF_INET6;
        this.mode = mode;
        this.replayWindowLegacy = replayWindowLegacy;
        this.flags = flags;
        this.mXfrmSelector = new StructXfrmSelector(selectorFamily);
        this.mXfrmId = new StructXfrmId(dAddr, spi, proto);
        this.mSourceXfrmAddressT = new StructXfrmAddressT(sAddr);
        this.mXfrmLifetime = new StructXfrmLifetimeCfg();
        this.mXfrmCurrentLifetime = new StructXfrmLifetimeCur(BigInteger.ZERO, BigInteger.ZERO, addTime, BigInteger.ZERO);
        this.mXfrmStats = new StructXfrmStats();
        ByteBuffer nestedStructsBuff = ByteBuffer.allocate(204);
        nestedStructsBuff.order(ByteOrder.nativeOrder());
        this.mXfrmSelector.writeToByteBuffer(nestedStructsBuff);
        this.mXfrmId.writeToByteBuffer(nestedStructsBuff);
        this.mSourceXfrmAddressT.writeToByteBuffer(nestedStructsBuff);
        this.mXfrmLifetime.writeToByteBuffer(nestedStructsBuff);
        this.mXfrmCurrentLifetime.writeToByteBuffer(nestedStructsBuff);
        this.mXfrmStats.writeToByteBuffer(nestedStructsBuff);
        this.nestedStructs = nestedStructsBuff.array();
    }

    public StructXfrmUsersaInfo(InetAddress dAddr, InetAddress sAddr, long spi, long seq, long reqId, short proto, short mode, short replayWindowLegacy, short flags) {
        this(dAddr, sAddr, BigInteger.ZERO, OsConstants.AF_UNSPEC, spi, seq, reqId, proto, mode, replayWindowLegacy, flags);
    }

    public InetAddress getDestAddress() {
        return this.mXfrmId.getDestAddress(this.family);
    }

    public InetAddress getSrcAddress() {
        return this.mSourceXfrmAddressT.getAddress(this.family);
    }

    public long getSpi() {
        return this.mXfrmId.spi;
    }

    public StructXfrmLifetimeCur getCurrentLifetime() {
        return this.mXfrmCurrentLifetime;
    }
}
