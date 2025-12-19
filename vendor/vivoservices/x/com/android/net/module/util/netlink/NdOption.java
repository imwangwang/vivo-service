package vendor.vivoservices.x.com.android.net.module.util.netlink;

import java.nio.ByteBuffer;

/* loaded from: classes2.dex */
public class NdOption {
    public static final int STRUCT_SIZE = 2;
    public static final NdOption UNKNOWN = new NdOption((byte) 0, 0);
    public final int length;
    public final byte type;

    NdOption(byte type, int length) {
        this.type = type;
        this.length = length;
    }

    public static NdOption parse(ByteBuffer buf) {
        if (buf.remaining() < 2) {
            return null;
        }
        byte type = buf.get(buf.position());
        int length = Byte.toUnsignedInt(buf.get(buf.position() + 1));
        if (length == 0) {
            return null;
        }
        switch (type) {
            case 3:
                break;
            case 25:
                break;
            case 38:
                break;
            default:
                int newPosition = Math.min(buf.limit(), buf.position() + (length * 8));
                buf.position(newPosition);
                break;
        }
        return null;
    }

    void writeToByteBuffer(ByteBuffer buf) {
        buf.put(this.type);
        buf.put((byte) this.length);
    }

    public String toString() {
        return String.format("NdOption(%d, %d)", Integer.valueOf(Byte.toUnsignedInt(this.type)), Integer.valueOf(this.length));
    }
}
