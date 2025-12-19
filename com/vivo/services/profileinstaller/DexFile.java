package com.vivo.services.profileinstaller;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/* loaded from: classes.dex */
public class DexFile {
    public static final int kDexMagicSize = 4;
    public static final int kDexVersionLen = 4;
    public static final int kSignatureLen = 20;
    private final Map<String, Header> mDexFileHeaders = new HashMap();

    public DexFile(String apkPath) throws IOException {
        File file = new File(apkPath);
        if (!file.exists()) {
            throw new FileNotFoundException("apk path is not valid: " + apkPath);
        }
        final Pattern dexRegex = Pattern.compile("classes.*\\.dex");
        final ZipFile apkFile = new ZipFile(file);
        try {
            apkFile.stream().filter(new Predicate() { // from class: com.vivo.services.profileinstaller.DexFile$$ExternalSyntheticLambda0
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return dexRegex.matcher(((ZipEntry) obj).getName()).matches();
                }
            }).forEach(new Consumer() { // from class: com.vivo.services.profileinstaller.DexFile$$ExternalSyntheticLambda1
                @Override // java.util.function.Consumer
                public final void accept(Object obj) throws IOException {
                    this.f$0.lambda$new$1(apkFile, (ZipEntry) obj);
                }
            });
            apkFile.close();
        } catch (Throwable th) {
            try {
                apkFile.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1(ZipFile apkFile, ZipEntry dexFileEntry) throws IOException {
        CRC32 crc = new CRC32();
        try {
            ByteArrayInputStream is = new ByteArrayInputStream(apkFile.getInputStream(dexFileEntry).readAllBytes());
            try {
                byte[] buffer = new byte[524288];
                while (true) {
                    int bytesRead = is.read(buffer);
                    if (bytesRead > 0) {
                        crc.update(buffer, 0, bytesRead);
                    } else {
                        is.close();
                        try {
                            is = new ByteArrayInputStream(apkFile.getInputStream(dexFileEntry).readAllBytes());
                            try {
                                Header header = new Header(is);
                                header.crc32Checksum = crc.getValue();
                                this.mDexFileHeaders.put(dexFileEntry.getName(), header);
                                is.close();
                                return;
                            } finally {
                            }
                        } catch (IOException e) {
                            return;
                        }
                    }
                }
            } finally {
                try {
                    is.close();
                } catch (Throwable th) {
                    th.addSuppressed(th);
                }
            }
        } catch (IOException e2) {
        }
    }

    public Map<String, Header> getDexFileHeaders() {
        return this.mDexFileHeaders;
    }

    public static class Header {
        long checksum;
        int classDefsOff;
        int classDefsSize;
        long crc32Checksum;
        int dataOff;
        int dataSize;
        int endianTag;
        int fieldIdsOff;
        int fieldIdsSize;
        int fileSize;
        int headerSize;
        int linkOff;
        int linkSize;
        byte[] magic;
        int mapOff;
        int methodIdsOff;
        int methodIdsSize;
        int protoIdsOff;
        int protoIdsSize;
        byte[] signature;
        int stringIdsOff;
        int stringIdsSize;
        int typeIdsOff;
        long typeIdsSize;
        byte[] version;

        Header(InputStream is) throws IOException {
            this.magic = Encoding.read(is, 4);
            this.version = Encoding.read(is, 4);
            this.checksum = Encoding.readUInt32(is);
            this.signature = Encoding.read(is, 20);
            this.fileSize = (int) Encoding.readUInt32(is);
            this.headerSize = (int) Encoding.readUInt32(is);
            this.endianTag = (int) Encoding.readUInt32(is);
            this.linkSize = (int) Encoding.readUInt32(is);
            this.linkOff = (int) Encoding.readUInt32(is);
            this.mapOff = (int) Encoding.readUInt32(is);
            this.stringIdsSize = (int) Encoding.readUInt32(is);
            this.stringIdsOff = (int) Encoding.readUInt32(is);
            this.typeIdsSize = Encoding.readUInt32(is);
            this.typeIdsOff = (int) Encoding.readUInt32(is);
            this.protoIdsSize = (int) Encoding.readUInt32(is);
            this.protoIdsOff = (int) Encoding.readUInt32(is);
            this.fieldIdsSize = (int) Encoding.readUInt32(is);
            this.fieldIdsOff = (int) Encoding.readUInt32(is);
            this.methodIdsSize = (int) Encoding.readUInt32(is);
            this.methodIdsOff = (int) Encoding.readUInt32(is);
            this.classDefsSize = (int) Encoding.readUInt32(is);
            this.classDefsOff = (int) Encoding.readUInt32(is);
            this.dataSize = (int) Encoding.readUInt32(is);
            this.dataOff = (int) Encoding.readUInt32(is);
        }

        public String toString() {
            return "DexFileHeader{magic=" + toHex(this.magic) + ", version=" + toHex(this.version) + ", checksum=" + Long.toHexString(this.checksum) + ", signature=" + toHex(this.signature) + ", fileSize=" + this.fileSize + ", headerSize=" + this.headerSize + ", endianTag=" + this.endianTag + ", linkSize=" + this.linkSize + ", linkOff=" + this.linkOff + ", mapOff=" + this.mapOff + ", stringIdsSize=" + this.stringIdsSize + ", stringIdsOff=" + this.stringIdsOff + ", typeIdsSize=" + this.typeIdsSize + ", typeIdsOff=" + this.typeIdsOff + ", protoIdsSize=" + this.protoIdsSize + ", protoIdsOff=" + this.protoIdsOff + ", fieldIdsSize=" + this.fieldIdsSize + ", fieldIdsOff=" + this.fieldIdsOff + ", methodIdsSize=" + this.methodIdsSize + ", methodIdsOff=" + this.methodIdsOff + ", classDefsSize=" + this.classDefsSize + ", classDefsOff=" + this.classDefsOff + ", dataSize=" + this.dataSize + ", dataOff=" + this.dataOff + ", crc32Checksum=" + Long.toHexString(this.crc32Checksum) + '}';
        }

        private static String toHex(byte[] bytes) {
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", Byte.valueOf(b)));
            }
            return sb.toString();
        }
    }
}
