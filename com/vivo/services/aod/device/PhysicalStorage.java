package com.vivo.services.aod.device;

import android.system.OsConstants;
import android.text.TextUtils;
import android.util.Log;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.DirectByteBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.ClosedChannelException;
import java.nio.channels.FileChannel;
import java.nio.channels.NonWritableChannelException;

/* loaded from: classes.dex */
public class PhysicalStorage {
    static final /* synthetic */ boolean $assertionsDisabled = false;
    private static final int MAP_PV = 2;
    private static final int MAP_RO = 0;
    private static final int MAP_RW = 1;
    private static final int MODE = 432;
    private static final String TAG = "AOD#PhysicalStorage";
    private int buf;
    private int fd;
    private final int mode;
    private final String path;
    private boolean rw;
    private int size;

    /* JADX INFO: Access modifiers changed from: private */
    public native void close0() throws IOException;

    private static native void initIDs();

    private native long map0(int i, long j, long j2) throws IOException, OutOfMemoryError;

    private native int open0(String str, int i, int i2) throws IOException;

    private static native String read0(String str);

    /* JADX INFO: Access modifiers changed from: private */
    public static native int unmap0(long j, long j2) throws IOException;

    private static native int write0(String str, String str2);

    static {
        initIDs();
    }

    public PhysicalStorage(String path, String mode) throws IOException {
        this(path != null ? new File(path) : null, mode);
    }

    public PhysicalStorage(File file, String mode) throws IOException {
        this.fd = -1;
        this.buf = -1;
        this.size = 0;
        String name = file != null ? file.getPath() : null;
        int imode = mode.equals("r") ? OsConstants.O_RDONLY : -1;
        if (mode.equals("rw")) {
            imode = OsConstants.O_RDWR | OsConstants.O_CREAT;
            this.rw = true;
        }
        if (imode < 0) {
            throw new IllegalArgumentException("Illegal mode \"" + mode + "\" must be one of r, rw");
        }
        if (name == null) {
            throw new NullPointerException("file == null");
        }
        if (TextUtils.isEmpty(name)) {
            throw new FileNotFoundException("Invalid file path");
        }
        this.path = name;
        this.mode = imode;
        try {
            open0(this.path, imode, MODE);
            Log.d(TAG, "device fd = " + this.fd);
        } catch (IOException e) {
            throw e;
        }
    }

    public int getSize() {
        return this.size;
    }

    public String readNode(String node) {
        try {
            return read0(node);
        } catch (Exception e) {
            e.printStackTrace();
            return "unknown";
        }
    }

    public boolean writeNode(String node, String value) {
        try {
            write0(node, value);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public MappedByteBuffer map(FileChannel.MapMode mode, long position, long size) throws IOException {
        int imode;
        if (this.fd == -1) {
            throw new ClosedChannelException();
        }
        if (mode == null) {
            throw new NullPointerException("Mode is null");
        }
        if (position < 0) {
            throw new IllegalArgumentException("Negative position");
        }
        if (size < 0) {
            throw new IllegalArgumentException("Negative size");
        }
        if (position + size < 0) {
            throw new IllegalArgumentException("Position + size overflow");
        }
        if (size > 2147483647L) {
            throw new IllegalArgumentException("Size exceeds Integer.MAX_VALUE");
        }
        if (mode == FileChannel.MapMode.READ_ONLY) {
            imode = 0;
        } else if (mode == FileChannel.MapMode.READ_WRITE) {
            imode = 1;
        } else if (mode != FileChannel.MapMode.PRIVATE) {
            imode = -1;
        } else {
            imode = 2;
        }
        if (mode != FileChannel.MapMode.READ_ONLY && !this.rw) {
            throw new NonWritableChannelException();
        }
        try {
            long address = map0(imode, position, size);
            try {
                Log.d(TAG, "map0 address = " + address);
                int isize = (int) size;
                Unmapper um = new Unmapper(address, isize, getSize());
                return new DirectByteBuffer(isize, address + position, (FileDescriptor) null, um, !this.rw && this.mode == 0);
            } catch (OutOfMemoryError e) {
                throw e;
            }
        } catch (OutOfMemoryError e2) {
            throw e2;
        }
    }

    private class Unmapper implements Runnable {
        static final /* synthetic */ boolean $assertionsDisabled = false;
        private volatile long address;
        private final int cap;
        volatile int count;
        private final long size;
        volatile long totalCapacity;
        volatile long totalSize;

        private Unmapper(long address, long size, int cap) {
            this.address = address;
            this.size = size;
            this.cap = cap;
            synchronized (Unmapper.class) {
                this.count++;
                this.totalSize += size;
                this.totalCapacity += cap;
            }
        }

        @Override // java.lang.Runnable
        public void run() {
            if (this.address != 0) {
                try {
                    this.address = 0L;
                    PhysicalStorage.unmap0(this.address, this.size);
                    PhysicalStorage.this.close0();
                    PhysicalStorage.this.fd = -1;
                } catch (Exception e) {
                    e.printStackTrace();
                }
                synchronized (Unmapper.class) {
                    this.count--;
                    this.totalSize -= this.size;
                    this.totalCapacity -= this.cap;
                }
            }
        }
    }
}
