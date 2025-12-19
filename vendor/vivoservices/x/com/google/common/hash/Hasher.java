package vendor.vivoservices.x.com.google.common.hash;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public interface Hasher extends PrimitiveSink {
    HashCode hash();

    @Deprecated
    int hashCode();

    @Override // vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    Hasher putBoolean(boolean z);

    @Override // vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    Hasher putByte(byte b);

    @Override // vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    Hasher putBytes(ByteBuffer byteBuffer);

    @Override // vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    Hasher putBytes(byte[] bArr);

    @Override // vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    Hasher putBytes(byte[] bArr, int i, int i2);

    @Override // vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    Hasher putChar(char c);

    @Override // vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    Hasher putDouble(double d);

    @Override // vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    Hasher putFloat(float f);

    @Override // vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    Hasher putInt(int i);

    @Override // vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    Hasher putLong(long j);

    <T> Hasher putObject(@ParametricNullness T t, Funnel<? super T> funnel);

    @Override // vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    Hasher putShort(short s);

    @Override // vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    Hasher putString(CharSequence charSequence, Charset charset);

    @Override // vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
    Hasher putUnencodedChars(CharSequence charSequence);
}
