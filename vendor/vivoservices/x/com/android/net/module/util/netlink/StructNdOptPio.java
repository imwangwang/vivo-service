package vendor.vivoservices.x.com.android.net.module.util.netlink;

import android.net.IpPrefix;
import android.util.Log;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.util.Objects;
import vendor.vivoservices.x.com.android.net.module.util.HexDump;
import vendor.vivoservices.x.com.android.net.module.util.Struct;
import vendor.vivoservices.x.com.android.net.module.util.structs.PrefixInformationOption;

/* loaded from: classes2.dex */
public class StructNdOptPio extends NdOption {
    public static final byte LENGTH = 4;
    private static final String TAG = StructNdOptPio.class.getSimpleName();
    public static final int TYPE = 3;
    public final byte flags;
    public final long preferred;
    public final IpPrefix prefix;
    public final long valid;

    public StructNdOptPio(byte flags, long preferred, long valid, IpPrefix prefix) {
        super((byte) 3, 4);
        this.prefix = (IpPrefix) Objects.requireNonNull(prefix, "prefix must not be null");
        this.flags = flags;
        this.preferred = preferred;
        this.valid = valid;
    }

    public static StructNdOptPio parse(ByteBuffer buf) {
        if (buf == null || buf.remaining() < 32) {
            return null;
        }
        try {
            PrefixInformationOption pio = (PrefixInformationOption) Struct.parse(PrefixInformationOption.class, buf);
            if (pio.type != 3) {
                throw new IllegalArgumentException("Invalid type " + ((int) pio.type));
            }
            if (pio.length != 4) {
                throw new IllegalArgumentException("Invalid length " + ((int) pio.length));
            }
            return new StructNdOptPio(pio.flags, pio.preferredLifetime, pio.validLifetime, pio.getIpPrefix());
        } catch (IllegalArgumentException | BufferUnderflowException e) {
            Log.d(TAG, "Invalid PIO option: " + e);
            return null;
        }
    }

    @Override // vendor.vivoservices.x.com.android.net.module.util.netlink.NdOption
    protected void writeToByteBuffer(ByteBuffer buf) {
        buf.put(PrefixInformationOption.build(this.prefix, this.flags, this.valid, this.preferred));
    }

    public ByteBuffer toByteBuffer() {
        ByteBuffer buf = ByteBuffer.allocate(Struct.getSize(PrefixInformationOption.class));
        writeToByteBuffer(buf);
        buf.flip();
        return buf;
    }

    @Override // vendor.vivoservices.x.com.android.net.module.util.netlink.NdOption
    public String toString() {
        return String.format("NdOptPio(flags:%s, preferred lft:%s, valid lft:%s, prefix:%s)", HexDump.toHexString(this.flags), Long.valueOf(this.preferred), Long.valueOf(this.valid), this.prefix);
    }
}
