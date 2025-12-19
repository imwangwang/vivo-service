package com.vivo.services.profileinstaller;

import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.os.Build;
import com.vivo.services.profileinstaller.ProfileInstaller;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.util.concurrent.Executor;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DeviceProfileWriter {
    private static final String TAG = "DeviceProfileWriter";
    private final String mApkName;
    private final AssetManager mAssetManager;
    private final ProfileInstaller.DiagnosticsCallback mDiagnostics;
    private final Executor mExecutor;
    private DexProfileData[] mProfile;
    private final String mProfileMetaSourceLocation;
    private final String mProfileSourceLocation;
    private final File mTargetProfile;
    private byte[] mTranscodedProfile;
    private boolean mDeviceSupportsAotProfile = false;
    private final byte[] mDesiredVersion = desiredVersion();

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$result$0(int code, Object data) {
        this.mDiagnostics.onResultReceived(code, data);
    }

    private void result(final int code, final Object data) {
        this.mExecutor.execute(new Runnable() { // from class: com.vivo.services.profileinstaller.DeviceProfileWriter$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$result$0(code, data);
            }
        });
    }

    public DeviceProfileWriter(AssetManager assetManager, Executor executor, ProfileInstaller.DiagnosticsCallback diagnosticsCallback, String apkName, String profileSourceLocation, String profileMetaSourceLocation, File targetProfile) {
        this.mAssetManager = assetManager;
        this.mExecutor = executor;
        this.mDiagnostics = diagnosticsCallback;
        this.mApkName = apkName;
        this.mProfileSourceLocation = profileSourceLocation;
        this.mProfileMetaSourceLocation = profileMetaSourceLocation;
        this.mTargetProfile = targetProfile;
    }

    public boolean deviceAllowsProfileInstallerAotWrites() {
        if (this.mDesiredVersion == null) {
            result(3, Integer.valueOf(Build.VERSION.SDK_INT));
            return false;
        }
        if (this.mTargetProfile.exists()) {
            if (!this.mTargetProfile.canWrite()) {
                result(4, null);
                return false;
            }
        } else {
            try {
                if (!this.mTargetProfile.createNewFile()) {
                    result(4, null);
                    return false;
                }
            } catch (IOException e) {
                result(4, null);
                return false;
            }
        }
        this.mDeviceSupportsAotProfile = true;
        return true;
    }

    private void assertDeviceAllowsProfileInstallerAotWritesCalled() {
        if (!this.mDeviceSupportsAotProfile) {
            throw new IllegalStateException("This device doesn't support aot. Did you call deviceSupportsAotProfile()?");
        }
    }

    public DeviceProfileWriter read() {
        DeviceProfileWriter profileWriter;
        assertDeviceAllowsProfileInstallerAotWritesCalled();
        if (this.mDesiredVersion == null) {
            return this;
        }
        InputStream profileStream = getProfileInputStream(this.mAssetManager);
        if (profileStream != null) {
            this.mProfile = readProfileInternal(profileStream);
        }
        if (this.mProfile != null) {
            DexProfileData[] profile = this.mProfile;
            if (requiresMetadata() && (profileWriter = addMetadata(profile, this.mDesiredVersion)) != null) {
                return profileWriter;
            }
        }
        return this;
    }

    public DeviceProfileWriter read(String apkPath, String packageName) throws IOException {
        assertDeviceAllowsProfileInstallerAotWritesCalled();
        if (this.mDesiredVersion == null) {
            return this;
        }
        InputStream profileStream = getProfileInputStream(this.mAssetManager);
        if (profileStream != null) {
            this.mProfile = readProfileInternal(profileStream);
        }
        if (this.mProfile != null) {
            DexProfileData[] profile = this.mProfile;
            if (requiresMetadata()) {
                DeviceProfileWriter profileWriter = addMetadata(profile, this.mDesiredVersion);
                VSlog.d(TAG, "profileWriter=" + profileWriter + " mProfile=" + this.mProfile);
                if (profileWriter != null) {
                    return profileWriter;
                }
            }
            if (this.mProfile != null) {
                ProfileInstallerService.inProfileVersionConvertWhiteList(packageName);
            }
            this.mProfile = null;
        }
        return this;
    }

    private InputStream openStreamFromAssets(AssetManager assetManager, String location) throws IOException {
        try {
            AssetFileDescriptor descriptor = assetManager.openFd(location);
            InputStream profileStream = descriptor.createInputStream();
            return profileStream;
        } catch (FileNotFoundException e) {
            String message = e.getMessage();
            if (message == null || !message.contains("compressed")) {
                return null;
            }
            this.mDiagnostics.onDiagnosticReceived(5, null);
            return null;
        }
    }

    private InputStream getProfileInputStream(AssetManager assetManager) {
        try {
            InputStream profileStream = openStreamFromAssets(assetManager, this.mProfileSourceLocation);
            return profileStream;
        } catch (FileNotFoundException e) {
            this.mDiagnostics.onResultReceived(6, e);
            return null;
        } catch (IOException e2) {
            this.mDiagnostics.onResultReceived(7, e2);
            return null;
        }
    }

    private DexProfileData[] readProfileInternal(InputStream profileStream) throws IOException {
        DexProfileData[] profile = null;
        try {
            try {
                try {
                    byte[] baselineVersion = ProfileTranscoder.readHeader(profileStream, ProfileTranscoder.MAGIC_PROF);
                    profile = ProfileTranscoder.readProfile(profileStream, baselineVersion, this.mApkName);
                    profileStream.close();
                } catch (IOException e) {
                    this.mDiagnostics.onResultReceived(7, e);
                    profileStream.close();
                } catch (IllegalStateException e2) {
                    this.mDiagnostics.onResultReceived(8, e2);
                    profileStream.close();
                }
            } catch (IOException e3) {
                this.mDiagnostics.onResultReceived(7, e3);
            }
            return profile;
        } catch (Throwable th) {
            try {
                profileStream.close();
            } catch (IOException e4) {
                this.mDiagnostics.onResultReceived(7, e4);
            }
            throw th;
        }
    }

    private DeviceProfileWriter addMetadata(DexProfileData[] profile, byte[] desiredVersion) throws IOException {
        try {
            InputStream is = openStreamFromAssets(this.mAssetManager, this.mProfileMetaSourceLocation);
            if (is != null) {
                try {
                    byte[] metaVersion = ProfileTranscoder.readHeader(is, ProfileTranscoder.MAGIC_PROFM);
                    this.mProfile = ProfileTranscoder.readMeta(is, metaVersion, desiredVersion, profile);
                    if (is != null) {
                        is.close();
                    }
                    return this;
                } catch (Throwable th) {
                    if (is != null) {
                        try {
                            is.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                    }
                    throw th;
                }
            }
            if (is != null) {
                is.close();
                return null;
            }
            return null;
        } catch (FileNotFoundException e) {
            this.mDiagnostics.onResultReceived(9, e);
            return null;
        } catch (IOException e2) {
            this.mDiagnostics.onResultReceived(7, e2);
            return null;
        } catch (IllegalStateException e3) {
            this.mDiagnostics.onResultReceived(8, e3);
            return null;
        }
    }

    public DeviceProfileWriter transcodeIfNeeded() throws IOException {
        ByteArrayOutputStream os;
        DexProfileData[] profile = this.mProfile;
        byte[] desiredVersion = this.mDesiredVersion;
        if (profile == null || desiredVersion == null) {
            return this;
        }
        assertDeviceAllowsProfileInstallerAotWritesCalled();
        try {
            os = new ByteArrayOutputStream();
        } catch (IOException e) {
            this.mDiagnostics.onResultReceived(7, e);
        } catch (IllegalStateException e2) {
            this.mDiagnostics.onResultReceived(8, e2);
        }
        try {
            ProfileTranscoder.writeHeader(os, desiredVersion);
            boolean success = ProfileTranscoder.transcodeAndWriteBody(os, desiredVersion, profile);
            if (!success) {
                this.mDiagnostics.onResultReceived(5, null);
                this.mProfile = null;
                os.close();
                return this;
            }
            this.mTranscodedProfile = os.toByteArray();
            os.close();
            this.mProfile = null;
            return this;
        } catch (Throwable th) {
            try {
                os.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    public boolean write() {
        byte[] bArr = this.mTranscodedProfile;
        if (bArr == null) {
            return false;
        }
        assertDeviceAllowsProfileInstallerAotWritesCalled();
        try {
            try {
                ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(bArr);
                try {
                    FileOutputStream fileOutputStream = new FileOutputStream(this.mTargetProfile);
                    try {
                        FileChannel channel = fileOutputStream.getChannel();
                        try {
                            FileLock fileLockTryLock = channel.tryLock();
                            try {
                                Encoding.writeAll(byteArrayInputStream, fileOutputStream, fileLockTryLock);
                                result(1, null);
                                if (fileLockTryLock != null) {
                                    fileLockTryLock.close();
                                }
                                if (channel != null) {
                                    channel.close();
                                }
                                fileOutputStream.close();
                                byteArrayInputStream.close();
                                return true;
                            } finally {
                            }
                        } finally {
                        }
                    } finally {
                    }
                } catch (Throwable th) {
                    try {
                        byteArrayInputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } catch (FileNotFoundException e) {
                result(6, e);
                return false;
            } catch (IOException e2) {
                result(7, e2);
                return false;
            }
        } finally {
            this.mTranscodedProfile = null;
            this.mProfile = null;
        }
    }

    private static byte[] desiredVersion() {
        return ProfileVersion.V015_S;
    }

    private static boolean requiresMetadata() {
        return true;
    }
}
