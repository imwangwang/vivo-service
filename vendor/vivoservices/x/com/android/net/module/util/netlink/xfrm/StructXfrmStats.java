package vendor.vivoservices.x.com.android.net.module.util.netlink.xfrm;

import vendor.vivoservices.x.com.android.net.module.util.Struct;

/* loaded from: classes2.dex */
public class StructXfrmStats extends Struct {
    public static final int STRUCT_SIZE = 12;

    @Struct.Field(order = 2, type = Struct.Type.U32)
    public final long integrityFailed;

    @Struct.Field(order = 1, type = Struct.Type.U32)
    public final long replay;

    @Struct.Field(order = 0, type = Struct.Type.U32)
    public final long replayWindow;

    public StructXfrmStats(long replayWindow, long replay, long integrityFailed) {
        this.replayWindow = replayWindow;
        this.replay = replay;
        this.integrityFailed = integrityFailed;
    }

    public StructXfrmStats() {
        this(0L, 0L, 0L);
    }
}
