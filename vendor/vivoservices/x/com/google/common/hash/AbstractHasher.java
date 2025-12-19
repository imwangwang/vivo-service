package vendor.vivoservices.x.com.google.common.hash;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import vendor.vivoservices.x.com.google.common.base.Preconditions;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
abstract class AbstractHasher implements Hasher {
    AbstractHasher() {
    }

    @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    public final Hasher putBoolean(boolean z) {
        return putByte(z ? (byte) 1 : (byte) 0);
    }

    @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    public final Hasher putDouble(double d) {
        return putLong(Double.doubleToRawLongBits(d));
    }

    @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    public final Hasher putFloat(float f) {
        return putInt(Float.floatToRawIntBits(f));
    }

    @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    public Hasher putUnencodedChars(CharSequence charSequence) {
        int len = charSequence.length();
        for (int i = 0; i < len; i++) {
            putChar(charSequence.charAt(i));
        }
        return this;
    }

    @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    public Hasher putString(CharSequence charSequence, Charset charset) {
        return putBytes(charSequence.toString().getBytes(charset));
    }

    @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    public Hasher putBytes(byte[] bytes) {
        return putBytes(bytes, 0, bytes.length);
    }

    @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    public Hasher putBytes(byte[] bytes, int off, int len) {
        Preconditions.checkPositionIndexes(off, off + len, bytes.length);
        for (int i = 0; i < len; i++) {
            putByte(bytes[off + i]);
        }
        return this;
    }

    @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    public Hasher putBytes(ByteBuffer b) {
        if (b.hasArray()) {
            putBytes(b.array(), b.arrayOffset() + b.position(), b.remaining());
            Java8Compatibility.position(b, b.limit());
        } else {
            for (int remaining = b.remaining(); remaining > 0; remaining--) {
                putByte(b.get());
            }
        }
        return this;
    }

    @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    public Hasher putShort(short s) {
        putByte((byte) s);
        putByte((byte) (s >>> 8));
        return this;
    }

    @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    public Hasher putInt(int i) {
        putByte((byte) i);
        putByte((byte) (i >>> 8));
        putByte((byte) (i >>> 16));
        putByte((byte) (i >>> 24));
        return this;
    }

    @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    public Hasher putLong(long l) {
        for (int i = 0; i < 64; i += 8) {
            putByte((byte) (l >>> i));
        }
        return this;
    }

    @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    public Hasher putChar(char c) {
        putByte((byte) c);
        putByte((byte) (c >>> '\b'));
        return this;
    }

    @Override // vendor.vivoservices.x.com.google.common.hash.Hasher
    public <T> Hasher putObject(@ParametricNullness T instance, Funnel<? super T> funnel) {
        funnel.funnel(instance, this);
        return this;
    }
}
