package com.android.server.locksettings;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemProperties;
import android.os.UserManager;
import android.os.storage.StorageManager;
import android.service.gatekeeper.IGateKeeperService;
import com.android.internal.util.ArrayUtils;
import com.android.internal.widget.VerifyCredentialResponse;
import com.android.server.LocalServices;
import com.android.server.locksettings.SyntheticPasswordManager;
import com.vivo.fingerprint.keyguard.FingerprintKeyguardInternal;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.secp.SecpManager;
import com.vivo.services.secp.SecpManagerFactory;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.File;
import java.util.Arrays;
import java.util.HashMap;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.Switch;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoSyntheticPasswordManagerImpl implements IVivoSyntheticPasswordManager {
    private static final String SWITCH_FILE = "/data/bbkcore/LockSettings_spblob_1.0.xml";
    private static final String SWITCH_NAME = "spblob_swtich";
    private static final String TAG = "VivoSyntheticPasswordManagerImpl";
    private AbsConfigurationManager mConfigurationManager;
    private Handler mHandler;
    private LockSettingsStorage mLockSettingsStorage;
    SecpManager mSecpManager;
    private SyntheticPasswordManager mSpManager;
    private Switch mSwitch;
    private UserManager mUserManager;
    private static final String SP_BLOB_NAME = "spblob";
    private static final String SECDISCARDABLE_NAME = "secdis";
    private static final String PASSWORD_DATA_NAME = "pwd";
    private static final String PASSWORD_METRICS_NAME = "metrics";
    private static final String SP_HANDLE_NAME = "handle";
    private static final String SP_BLOB_NAME_ENCRYPTED = "spblob_encrypted";
    static final String[] STATE_NAMES = {SP_BLOB_NAME, SECDISCARDABLE_NAME, PASSWORD_DATA_NAME, PASSWORD_METRICS_NAME, SP_HANDLE_NAME, SP_BLOB_NAME_ENCRYPTED};
    private static final byte[] SECP_TOKEN = {1, 2, 3};
    private HandlerThread mThread = new HandlerThread("SpManager_Thread");
    private ConfigurationObserver onConfigChangeListener = new ConfigurationObserver() { // from class: com.android.server.locksettings.VivoSyntheticPasswordManagerImpl.1
        public void onConfigChange(String file, String name) {
            try {
                if (VivoSyntheticPasswordManagerImpl.this.mConfigurationManager == null) {
                    VSlog.i(VivoSyntheticPasswordManagerImpl.TAG, "ConfigurationManager is null");
                } else {
                    VivoSyntheticPasswordManagerImpl.this.mHandler.post(new Runnable() { // from class: com.android.server.locksettings.VivoSyntheticPasswordManagerImpl.1.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoSyntheticPasswordManagerImpl.this.mSwitch = VivoSyntheticPasswordManagerImpl.this.mConfigurationManager.getSwitch(VivoSyntheticPasswordManagerImpl.SWITCH_FILE, VivoSyntheticPasswordManagerImpl.SWITCH_NAME);
                            VivoSyntheticPasswordManagerImpl.this.setSpblobProperty(VivoSyntheticPasswordManagerImpl.this.mSwitch);
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };

    public VivoSyntheticPasswordManagerImpl(LockSettingsStorage storage, UserManager um, SyntheticPasswordManager spManager) {
        this.mLockSettingsStorage = storage;
        this.mUserManager = um;
        this.mSpManager = spManager;
        this.mThread.start();
        this.mHandler = new Handler(this.mThread.getLooper());
        initBackupSpblob();
        initSwitch();
        reportCorruptedFiles();
    }

    public void beginUnwrapSpBlob(int userId, long handle) {
        VSlog.d(TAG, "begin unwrapSyntheticPasswordBlob. userId: " + userId + ", handle: " + handle);
    }

    public VerifyCredentialResponse handleAuthTokenResult(SyntheticPasswordManager.AuthenticationResult result, IGateKeeperService gatekeeper, int userId) {
        if (result.syntheticPassword == null) {
            VSlog.w(TAG, "result.authToken == null");
            return VerifyCredentialResponse.ERROR;
        }
        return this.mSpManager.verifyChallenge(gatekeeper, result.syntheticPassword, 0L, userId);
    }

    public void onCredentialVerified() {
        String rebootReason = SystemProperties.get("persist.vivo.lock.reboot", "");
        if (rebootReason.equals("silent") || rebootReason.equals("silent_update")) {
            VSlog.d(TAG, "Don't send onCredentialVerified to fp, cause LOCK_REBOOT_PROPERTY is " + rebootReason);
            return;
        }
        FingerprintKeyguardInternal fingerprintKeyguard = (FingerprintKeyguardInternal) LocalServices.getService(FingerprintKeyguardInternal.class);
        if (fingerprintKeyguard != null) {
            fingerprintKeyguard.onCredentialVerified(1);
        }
    }

    private boolean isIndia() {
        String countryCode = SystemProperties.get("ro.product.customize.bbk");
        VSlog.i(TAG, "CUR_MODEL:100; countryCode:" + countryCode);
        return "IN".equals(countryCode);
    }

    public void saveBackupAndHash(final String stateName, final byte[] data, final long handle, final int userId) {
        if (userId != 0 && userId != 999) {
            return;
        }
        this.mHandler.post(new Runnable() { // from class: com.android.server.locksettings.VivoSyntheticPasswordManagerImpl$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$saveBackupAndHash$0(stateName, data, handle, userId);
            }
        });
    }

    public void destroyBackupAndHash(final String stateName, final long handle, final int userId) {
        if (userId != 0 && userId != 999) {
            return;
        }
        this.mHandler.post(new Runnable() { // from class: com.android.server.locksettings.VivoSyntheticPasswordManagerImpl$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$destroyBackupAndHash$1(stateName, handle, userId);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: saveBackupAndHashInternal, reason: merged with bridge method [inline-methods] */
    public void lambda$saveBackupAndHash$0(String stateName, byte[] data, long handle, int userId) {
        try {
            String fileName = String.format("%016x.%s", Long.valueOf(handle), stateName);
            File hashDir = LockSettingsStorage.getSpblobHashDir(userId);
            hashDir.mkdir();
            File stateHash = new File(hashDir, fileName);
            if (!stateHash.exists()) {
                byte[] hashContent = SyntheticPasswordCrypto.personalizedHash(SyntheticPasswordManager.PERSONALISATION_SPBLOBHASH, new byte[][]{data});
                LockSettingsStorage.writeNoBufferedFile(stateHash, hashContent);
                if (!Arrays.equals(LockSettingsStorage.readNoBufferedFile(stateHash), hashContent)) {
                    LockSettingsStorage.writeNoBufferedFile(stateHash, hashContent);
                }
            }
            File backupDir = LockSettingsStorage.getSpblobBackupDir(userId);
            backupDir.mkdir();
            File stateBackup = new File(backupDir, fileName);
            if (!stateBackup.exists()) {
                LockSettingsStorage.writeNoBufferedFile(stateBackup, data);
                if (!Arrays.equals(LockSettingsStorage.readNoBufferedFile(stateBackup), data)) {
                    LockSettingsStorage.writeNoBufferedFile(stateBackup, data);
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "Catch exception when saveStateHash", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: destroyBackupAndHashInternal, reason: merged with bridge method [inline-methods] */
    public void lambda$destroyBackupAndHash$1(String stateName, long handle, int userId) {
        File hashDir = LockSettingsStorage.getSpblobHashDir(userId);
        File backupDir = LockSettingsStorage.getSpblobBackupDir(userId);
        String fileName = String.format("%016x.%s", Long.valueOf(handle), stateName);
        File hashFile = new File(hashDir, fileName);
        File backupFile = new File(backupDir, fileName);
        try {
            hashFile.delete();
        } catch (Exception e) {
            VSlog.e(TAG, "Catch exception when delete: " + hashFile.getAbsolutePath());
        }
        try {
            backupFile.delete();
        } catch (Exception e2) {
            VSlog.e(TAG, "Catch exception when delete: " + backupFile.getAbsolutePath());
        }
    }

    private void initBackupSpblob() {
        this.mHandler.post(new Runnable() { // from class: com.android.server.locksettings.VivoSyntheticPasswordManagerImpl$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() throws NumberFormatException {
                this.f$0.lambda$initBackupSpblob$2();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: initBackupSpblobInternal, reason: merged with bridge method [inline-methods] */
    public void lambda$initBackupSpblob$2() throws NumberFormatException {
        initBackupSpblobPerUser(0);
        initBackupSpblobPerUser(999);
    }

    private void initBackupSpblobPerUser(int userId) throws NumberFormatException {
        long handle;
        int i;
        int i2;
        VSlog.d(TAG, "Begin to initBackupSpblob, userId: " + userId);
        File spblobDir = LockSettingsStorage.getSpblobDir(userId);
        File hashDir = LockSettingsStorage.getSpblobHashDir(userId);
        File backupDir = LockSettingsStorage.getSpblobBackupDir(userId);
        try {
            handle = Long.parseLong(this.mLockSettingsStorage.readKeyValue("sp-handle", "0", userId));
        } catch (Exception e) {
            VSlog.e(TAG, "Catch exception when initializing hash file.", e);
        }
        if (!spblobDir.exists()) {
            return;
        }
        long j = 0;
        if (handle == 0) {
            VSlog.w(TAG, "spblob dir exists, but handle is 0.");
            return;
        }
        backupDir.mkdir();
        hashDir.mkdir();
        String[] strArr = STATE_NAMES;
        int length = strArr.length;
        int i3 = 0;
        while (i3 < length) {
            String stateName = strArr[i3];
            long tempHandle = SP_HANDLE_NAME.equals(stateName) ? j : handle;
            String fileName = String.format("%016x.%s", Long.valueOf(tempHandle), stateName);
            String[] strArr2 = strArr;
            File oldHash = new File(spblobDir, fileName + "hash");
            if (oldHash.exists()) {
                oldHash.delete();
            }
            File stateFile = new File(spblobDir, fileName);
            if (!stateFile.exists()) {
                i = i3;
                i2 = length;
            } else {
                i = i3;
                i2 = length;
                lambda$saveBackupAndHash$0(stateName, LockSettingsStorage.readNoBufferedFile(stateFile), tempHandle, userId);
            }
            i3 = i + 1;
            strArr = strArr2;
            length = i2;
            j = 0;
        }
        VSlog.d(TAG, "End to initBackupSpblob, userId:" + userId);
    }

    private void initSwitch() {
        this.mHandler.post(new Runnable() { // from class: com.android.server.locksettings.VivoSyntheticPasswordManagerImpl$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$initSwitch$3();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: initSwitchInternal, reason: merged with bridge method [inline-methods] */
    public void lambda$initSwitch$3() {
        VivoFrameworkFactory vivoFrameworkFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
        if (vivoFrameworkFactory != null) {
            this.mConfigurationManager = vivoFrameworkFactory.getConfigurationManager();
            this.mSwitch = this.mConfigurationManager.getSwitch(SWITCH_FILE, SWITCH_NAME);
            setSpblobProperty(this.mSwitch);
            this.mConfigurationManager.registerObserver(this.mSwitch, this.onConfigChangeListener);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setSpblobProperty(Switch s) {
        if (s != null && !s.isUninitialized() && s.isOn()) {
            SystemProperties.set("persist.vivo.spblobrestore.enable", "true");
        } else if (s != null && !s.isUninitialized() && !s.isOn()) {
            SystemProperties.set("persist.vivo.spblobrestore.enable", "false");
        }
    }

    private void reportCorruptedFiles() {
        this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.locksettings.VivoSyntheticPasswordManagerImpl$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$reportCorruptedFiles$4();
            }
        }, VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: reportCorruptedFilesInternal, reason: merged with bridge method [inline-methods] */
    public void lambda$reportCorruptedFiles$4() {
        if (LockSettingsService.sCorruptedFiles.isEmpty()) {
            return;
        }
        HashMap<String, String> params = new HashMap<>();
        params.put("verify_result", LockSettingsService.sCorruptedFiles.toString());
        try {
            EventTransfer.getInstance().singleEvent("F323", "F323|10001", System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            VSlog.w(TAG, "catch exception when transfer event.", e);
        }
    }

    public void perfBoost(int userId) {
        if (userId == 0 && StorageManager.isFileEncrypted()) {
            StorageManager.isCeStorageUnlocked(0);
        }
    }

    public byte[] secpRequest(Context context, int operate, int group, byte[] data) {
        byte[] result = null;
        try {
            if (ArrayUtils.isEmpty(data) || !(operate == 0 || operate == 1)) {
                return null;
            }
            if (this.mSecpManager == null) {
                this.mSecpManager = SecpManagerFactory.getSecpManager(context);
            }
            if (this.mSecpManager == null) {
                return null;
            }
            byte[] result2 = null;
            for (int i = 1; i <= 3; i++) {
                try {
                    try {
                        result2 = this.mSecpManager.secpRequest(context, operate, 0, SECP_TOKEN, SECP_TOKEN.length, data, data.length);
                        VSlog.i(TAG, "secpRequest operate:" + operate + ", result:" + (result2 != null) + ", time:" + i);
                        if (result2 != null) {
                            return result2;
                        }
                    } catch (Exception e) {
                        e = e;
                        result = result2;
                        VSlog.e(TAG, "secpRequest failed", e);
                        return result;
                    }
                } catch (Exception e2) {
                    e = e2;
                }
            }
            return result2;
        } catch (Exception e3) {
            e = e3;
        }
    }
}
