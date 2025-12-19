package com.vivo.services.game.db;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ShaderFileZipUtils {
    private static final byte[] End_Dir = {80, 75, 5, 6};
    private static final int End_Dir_Length = 4;
    private static final String TAG = "ShaderFileZipUtils";
    private static final int Zip_End_Offset = 22;
    private final Context myContext;

    public ShaderFileZipUtils(Context context) {
        this.myContext = context;
    }

    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:43:0x0108 -> B:97:0x0155). Please report as a decompilation issue!!! */
    public static boolean unZipShaderDatabase(String zipPath, String descDir) throws Throwable {
        int i = 0;
        if (!isZipFile(zipPath)) {
            return false;
        }
        VSlog.d(TAG, "zip file is a  intact zip");
        boolean flag = false;
        File pathFile = new File(descDir);
        if (!pathFile.exists()) {
            VSlog.d(TAG, "unzip pathFile no exists!");
            pathFile.mkdirs();
        }
        ZipFile zip = null;
        InputStream in = null;
        OutputStream out = null;
        try {
            try {
                try {
                    VSlog.d(TAG, "try unzip unZipShaderDatabase!");
                } catch (IOException e) {
                    e = e;
                } catch (Throwable th) {
                    th = th;
                    Throwable th2 = th;
                    if (0 != 0) {
                        try {
                            in.close();
                        } catch (IOException e2) {
                            e2.printStackTrace();
                        }
                    }
                    if (0 != 0) {
                        try {
                            out.close();
                        } catch (IOException e3) {
                            e3.printStackTrace();
                        }
                    }
                    if (0 != 0) {
                        try {
                            zip.close();
                            throw th2;
                        } catch (IOException e4) {
                            e4.printStackTrace();
                            throw th2;
                        }
                    }
                    throw th2;
                }
                try {
                    File zipFile = new File(zipPath);
                    zip = new ZipFile(zipFile);
                    Enumeration entries = zip.entries();
                    while (entries.hasMoreElements()) {
                        ZipEntry entry = entries.nextElement();
                        String zipEntryName = entry.getName();
                        in = zip.getInputStream(entry);
                        String outPath = (descDir + zipEntryName).replace("/", File.separator);
                        VSlog.d(TAG, "unzip outPath file!");
                        File file = new File(outPath.substring(i, outPath.lastIndexOf(File.separator)));
                        VSlog.d(TAG, "unzip outPath.substring file!");
                        if (!file.exists()) {
                            VSlog.d(TAG, "unzip outPath no exists!");
                            file.mkdirs();
                        }
                        if (new File(outPath).isDirectory()) {
                            VSlog.d(TAG, "unzip isDirectory file!");
                        } else {
                            VSlog.d(TAG, "unzip FileOutputStream file!");
                            out = new FileOutputStream(outPath);
                            VSlog.d(TAG, "unzip FileOutputStream sucess!");
                            byte[] buf1 = new byte[2048];
                            while (true) {
                                int len = in.read(buf1);
                                if (len <= 0) {
                                    break;
                                }
                                out.write(buf1, i, len);
                                zipFile = zipFile;
                            }
                            File zipFile2 = zipFile;
                            VSlog.d(TAG, "unzip write file sucess!");
                            zipFile = zipFile2;
                            i = 0;
                        }
                    }
                    flag = true;
                    if (in != null) {
                        try {
                            in.close();
                        } catch (IOException e5) {
                            e5.printStackTrace();
                        }
                    }
                    if (out != null) {
                        try {
                            out.close();
                        } catch (IOException e6) {
                            e6.printStackTrace();
                        }
                    }
                    zip.close();
                } catch (IOException e7) {
                    e = e7;
                    VSlog.d(TAG, "unZipShaderDatabase error: " + e.getMessage());
                    if (in != null) {
                        try {
                            in.close();
                        } catch (IOException e8) {
                            e8.printStackTrace();
                        }
                    }
                    if (out != null) {
                        try {
                            out.close();
                        } catch (IOException e9) {
                            e9.printStackTrace();
                        }
                    }
                    if (zip != null) {
                        zip.close();
                    }
                    return flag;
                }
            } catch (IOException e10) {
                e10.printStackTrace();
            }
            return flag;
        } catch (Throwable th3) {
            th = th3;
        }
    }

    public static boolean isZipFile(String path) throws IOException {
        RandomAccessFile randomAccessFile = null;
        try {
            try {
                File file = new File(path);
                if (!file.exists() || !file.isFile()) {
                    VSlog.d(TAG, "zip file is not exist :" + path + "  ; file.isFile() :" + file.isFile());
                    if (0 != 0) {
                        try {
                            randomAccessFile.close();
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    }
                    return false;
                }
                if (file.length() <= 26) {
                    VSlog.d(TAG, "zip file error: file length =" + file.length());
                    if (0 != 0) {
                        try {
                            randomAccessFile.close();
                        } catch (IOException e2) {
                            e2.printStackTrace();
                        }
                    }
                    return false;
                }
                long fileLength = file.length();
                RandomAccessFile randomAccessFile2 = new RandomAccessFile(file, "r");
                randomAccessFile2.seek(fileLength - 22);
                byte[] end = new byte[4];
                randomAccessFile2.read(end);
                boolean zIsEndOfDir = isEndOfDir(end);
                try {
                    randomAccessFile2.close();
                } catch (IOException e3) {
                    e3.printStackTrace();
                }
                return zIsEndOfDir;
            } catch (IOException e4) {
                VSlog.d(TAG, "zip file occur exception: " + e4.getMessage());
                if (0 != 0) {
                    try {
                        randomAccessFile.close();
                    } catch (IOException e5) {
                        e5.printStackTrace();
                    }
                }
                return false;
            }
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    randomAccessFile.close();
                } catch (IOException e6) {
                    e6.printStackTrace();
                }
            }
            throw th;
        }
    }

    private static boolean isEndOfDir(byte[] src) {
        if (src.length != 4) {
            return false;
        }
        for (int i = 0; i < src.length; i++) {
            if (src[i] != End_Dir[i]) {
                VSlog.d(TAG, "zip file error: file is not end with zip standard");
                return false;
            }
        }
        return true;
    }
}
