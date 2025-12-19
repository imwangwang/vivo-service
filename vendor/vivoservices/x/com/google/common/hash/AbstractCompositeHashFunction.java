package vendor.vivoservices.x.com.google.common.hash;

import com.google.errorprone.annotations.Immutable;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import vendor.vivoservices.x.com.google.common.base.Preconditions;

@Immutable
@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
abstract class AbstractCompositeHashFunction extends AbstractHashFunction {
    private static final long serialVersionUID = 0;
    final HashFunction[] functions;

    abstract HashCode makeHash(Hasher[] hasherArr);

    AbstractCompositeHashFunction(HashFunction... functions) {
        for (HashFunction function : functions) {
            Preconditions.checkNotNull(function);
        }
        this.functions = functions;
    }

    @Override // vendor.vivoservices.x.com.google.common.hash.HashFunction
    public Hasher newHasher() {
        Hasher[] hashers = new Hasher[this.functions.length];
        for (int i = 0; i < hashers.length; i++) {
            hashers[i] = this.functions[i].newHasher();
        }
        return fromHashers(hashers);
    }

    @Override // vendor.vivoservices.x.com.google.common.hash.AbstractHashFunction, vendor.vivoservices.x.com.google.common.hash.HashFunction
    public Hasher newHasher(int expectedInputSize) {
        Preconditions.checkArgument(expectedInputSize >= 0);
        Hasher[] hashers = new Hasher[this.functions.length];
        for (int i = 0; i < hashers.length; i++) {
            hashers[i] = this.functions[i].newHasher(expectedInputSize);
        }
        return fromHashers(hashers);
    }

    private Hasher fromHashers(final Hasher[] hashers) {
        return new Hasher() { // from class: vendor.vivoservices.x.com.google.common.hash.AbstractCompositeHashFunction.1
            @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
            public Hasher putByte(byte b) {
                for (Hasher hasher : hashers) {
                    hasher.putByte(b);
                }
                return this;
            }

            @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
            public Hasher putBytes(byte[] bytes) {
                for (Hasher hasher : hashers) {
                    hasher.putBytes(bytes);
                }
                return this;
            }

            @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
            public Hasher putBytes(byte[] bytes, int off, int len) {
                for (Hasher hasher : hashers) {
                    hasher.putBytes(bytes, off, len);
                }
                return this;
            }

            @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
            public Hasher putBytes(ByteBuffer bytes) {
                int pos = bytes.position();
                for (Hasher hasher : hashers) {
                    Java8Compatibility.position(bytes, pos);
                    hasher.putBytes(bytes);
                }
                return this;
            }

            @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
            public Hasher putShort(short s) {
                for (Hasher hasher : hashers) {
                    hasher.putShort(s);
                }
                return this;
            }

            @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
            public Hasher putInt(int i) {
                for (Hasher hasher : hashers) {
                    hasher.putInt(i);
                }
                return this;
            }

            @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
            public Hasher putLong(long l) {
                for (Hasher hasher : hashers) {
                    hasher.putLong(l);
                }
                return this;
            }

            @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
            public Hasher putFloat(float f) {
                for (Hasher hasher : hashers) {
                    hasher.putFloat(f);
                }
                return this;
            }

            @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
            public Hasher putDouble(double d) {
                for (Hasher hasher : hashers) {
                    hasher.putDouble(d);
                }
                return this;
            }

            @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
            public Hasher putBoolean(boolean b) {
                for (Hasher hasher : hashers) {
                    hasher.putBoolean(b);
                }
                return this;
            }

            @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
            public Hasher putChar(char c) {
                for (Hasher hasher : hashers) {
                    hasher.putChar(c);
                }
                return this;
            }

            @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
            public Hasher putUnencodedChars(CharSequence chars) {
                for (Hasher hasher : hashers) {
                    hasher.putUnencodedChars(chars);
                }
                return this;
            }

            @Override // vendor.vivoservices.x.com.google.common.hash.Hasher, vendor.vivoservices.x.com.google.common.hash.PrimitiveSink
            public Hasher putString(CharSequence chars, Charset charset) {
                for (Hasher hasher : hashers) {
                    hasher.putString(chars, charset);
                }
                return this;
            }

            @Override // vendor.vivoservices.x.com.google.common.hash.Hasher
            public <T> Hasher putObject(@ParametricNullness T instance, Funnel<? super T> funnel) {
                for (Hasher hasher : hashers) {
                    hasher.putObject(instance, funnel);
                }
                return this;
            }

            @Override // vendor.vivoservices.x.com.google.common.hash.Hasher
            public HashCode hash() {
                return AbstractCompositeHashFunction.this.makeHash(hashers);
            }
        };
    }
}
