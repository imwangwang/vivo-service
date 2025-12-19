package com.android.server.locksettings;

import android.R;
import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.admin.PasswordMetrics;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.UserInfo;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.UserManager;
import android.os.storage.StorageManager;
import android.provider.Settings;
import android.security.keystore.KeyProtection;
import android.text.TextUtils;
import android.util.Slog;
import android.util.SparseArray;
import android.util.SparseIntArray;
import android.util.SparseLongArray;
import com.android.internal.notification.SystemNotificationChannels;
import com.android.internal.widget.ICheckCredentialProgressCallback;
import com.android.internal.widget.LockPatternUtils;
import com.android.internal.widget.LockscreenCredential;
import com.android.internal.widget.VerifyCredentialResponse;
import com.android.server.LocalServices;
import com.android.server.location.VivoNlpPowerMonitor;
import com.android.server.locksettings.LockSettingsService;
import com.android.server.locksettings.SyntheticPasswordManager;
import com.android.server.utils.Slogf;
import com.vivo.face.common.data.Constants;
import com.vivo.fingerprint.keyguard.FingerprintKeyguardInternal;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import com.vivo.services.cipher.utils.SecurityStringOperateUtil;
import com.vivo.services.nps.statistics.UserUnlockExceptionInfo;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.io.IOException;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;
import java.security.spec.InvalidParameterSpecException;
import javax.crypto.BadPaddingException;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import vivo.app.VivoFrameworkFactory;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLockSettingsServiceImpl implements IVivoLockSettingsService {
    private static final String ACTION_FBE_WARN_NOTICE = "com.vivo.fbe.intent.action.WARN_NOTICE";
    private static final int AES_KEY_LENGTH = 32;
    private static final boolean DEBUG = false;
    private static final long DEFAULT_LAST_CREDENTIAL_TIMEOUT_MS = 345600000;
    private static final int DOUBLE_APP_USER = 999;
    private static final String FBE_WARN_NF_TAG1 = "fbe_warn_notificate";
    private static final int FBE_WARN_NOTIFICATE_ID = 101021;
    private static final String LSS_LAST_CHANGED_PREFIX = "vivo_lss_last_changed_";
    private static final String LSS_LAST_CREDENTIAL = "vivo_lss_last";
    private static final String LSS_LAST_FAILED_ATTEMPTS = "vivo_lss_last_failed_attempts";
    private static final int NO_REPORT_REASON = -1;
    private static final int NPS_NO_RESPONSE_RETRY = 0;
    private static final int NPS_RESET_SUCCESS = 20998;
    private static final long REPORT_INTERVAL = 86400000;
    private static final String TAG = "VivoLockSettingsServiceImpl";
    private static final String TAG1 = "FBEWarnNotice";
    private static final String VIVO_LOCK_REBOOT_SPLOG_PROPERTY = "persist.vivo.reboot.splog";
    private static final String VP_ENCRYPT_KEY = "vp_encrypt_key";
    private static HandlerThread mDatabaseTempHandlerThread;
    private BBKUpdaterObserver mBBKUpdaterObserver;
    private Context mContext;
    private Handler mDatabaseTempHandler;
    private LockSettingsStorage mLockSettingsStorage;
    private LockSettingsService mLocksettingsservice;
    private SyntheticPasswordManager mSpManager;
    private UserManager mUsermanager;
    private VivoFrameworkFactory mVivoFactory;
    private static boolean PERFORM_ONCE_FLAG = false;
    private static int mReportReason = -1;
    private SparseArray<byte[]> mVivoSavePasswordCache = new SparseArray<>();
    private Object mLock = new Object();
    private boolean mNoticeShowed = false;
    private SparseIntArray mFailedTimesArray = new SparseIntArray();
    private SparseIntArray mContinuousFailedTimesArray = new SparseIntArray();
    private SparseLongArray mLastReportTimeArray = new SparseLongArray();
    private SystemAutoRecoverManagerInternal mSystemAutoRecoverInternal = null;

    public VivoLockSettingsServiceImpl(LockSettingsService lss, Context context, LockSettingsStorage storage, UserManager um, SyntheticPasswordManager spManager) {
        this.mLocksettingsservice = lss;
        this.mUsermanager = um;
        this.mContext = context;
        this.mLockSettingsStorage = storage;
        this.mSpManager = spManager;
    }

    public void initialization() {
        this.mDatabaseTempHandler = LockSettingsService.sHandlerThread.getThreadHandler();
        this.mBBKUpdaterObserver = new BBKUpdaterObserver();
        String countryCode = SystemProperties.get("ro.product.customize.bbk");
        VSlog.i(TAG, "CUR_MODEL:100; countryCode:" + countryCode);
    }

    /* JADX INFO: Access modifiers changed from: private */
    final class BBKUpdaterObserver extends ContentObserver {
        private final Uri isBBKUpdaterUri;

        public BBKUpdaterObserver() {
            super(VivoLockSettingsServiceImpl.this.mDatabaseTempHandler);
            this.isBBKUpdaterUri = Settings.Global.getUriFor("com.bbk.reboot.notify.lock");
            ContentResolver resolver = VivoLockSettingsServiceImpl.this.mContext.getContentResolver();
            resolver.registerContentObserver(this.isBBKUpdaterUri, false, this, -1);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onChange$0(int userId) {
            VivoLockSettingsServiceImpl.this.saveVPassword(userId);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri, final int userId) {
            VivoLockSettingsServiceImpl.this.mDatabaseTempHandler.post(new Runnable() { // from class: com.android.server.locksettings.VivoLockSettingsServiceImpl$BBKUpdaterObserver$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onChange$0(userId);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void saveVPassword(int userId) {
        int currentUserId = ActivityManager.getCurrentUser();
        VSlog.i(TAG, "BBKUpdaterObserver onChange, userId: " + userId + ", current userId: " + currentUserId);
        if (userId != 0) {
            return;
        }
        int notifyValue = getIntFromSettingsGlobal("com.bbk.reboot.notify.lock", 0);
        if (notifyValue == 0) {
            VSlog.i(TAG, "BBK_REBOOT_NOTIFY_LOCK_VALUE == 0,return");
            return;
        }
        if (StorageManager.isFileEncrypted() && !StorageManager.isCeStorageUnlocked(0)) {
            VSlog.w(TAG, "user 0 still locked, return.");
            putIntFromSettingsGlobal("com.bbk.reboot.notify.lock", 0);
            return;
        }
        String rebootReason = SystemProperties.get("persist.vivo.lock.reboot", "");
        VSlog.i(TAG, "LOCK_REBOOT_PROPERTY is " + rebootReason);
        if (!rebootReason.equals("silent") && !rebootReason.equals("silent_update")) {
            VSlog.e(TAG, "LOCK_REBOOT_PROPERTY is wrong, return.");
            putIntFromSettingsGlobal("com.bbk.reboot.notify.lock", 0);
            return;
        }
        boolean openFaceUnlock = getIntFromSettingsSecure(Constants.Setting.FACE_UNLOCK_KEYGUARD_ENABLED, 0) == 1;
        boolean openFingerprintUnlock = getIntFromSettingsSystem(VivoNlpPowerMonitor.FINGER_UNLOCK, 0) == 1;
        VSlog.i(TAG, "openFaceUnlock == " + openFaceUnlock);
        VSlog.i(TAG, "openFingerprintUnlock == " + openFingerprintUnlock);
        if (!openFaceUnlock && !openFingerprintUnlock && !StorageManager.isFileEncrypted()) {
            VSlog.i(TAG, "Conditions are not satisfied,put db 0");
            putIntFromSettingsGlobal("com.bbk.reboot.notify.lock", 0);
        } else if (notifyValue == 1) {
            boolean result = SecurityStringOperateUtil.getInstance().writeString(getVivoSavePassword(0));
            VSlog.i(TAG, "k Write == " + result);
            if (!result) {
                VSlog.e(TAG, "k write fail,put db 0");
                putIntFromSettingsGlobal("com.bbk.reboot.notify.lock", 0);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: getVPassword, reason: merged with bridge method [inline-methods] */
    public void lambda$BinderService_handleSpecialReboot$0() {
        int callingUid = Binder.getCallingUid();
        int currentUserId = UserHandle.getCallingUserId();
        if (callingUid != 1000) {
            VSlog.w(TAG, "callingUid is " + callingUid);
            resetSpecialRebootValue();
            return;
        }
        int notifyLockValue = getIntFromSettingsGlobal("com.bbk.reboot.notify.lock", -1);
        int updateSilentValue = getIntFromSettingsGlobal("com.bbk.updater.silent", 0);
        VSlog.i(TAG, "notifyLockValue:" + notifyLockValue + ", updateSilentValue: " + updateSilentValue);
        if (notifyLockValue == 0) {
            VSlog.i(TAG, "get db is 0,return");
            SecurityStringOperateUtil.getInstance().removeString();
            SystemProperties.set("persist.vivo.lock.reboot", "");
            putIntFromSettingsGlobal("com.bbk.updater.silent", 0);
            return;
        }
        if (notifyLockValue == -1 && updateSilentValue == 1) {
            VSlog.w(TAG, "silent up from old plan version.");
            saveSpecialRebootLog("silentUp_old2new");
        } else if (notifyLockValue == 1) {
            String rebootReason = SystemProperties.get("persist.vivo.lock.reboot", "");
            VSlog.i(TAG, "lock_reboot_property is " + rebootReason);
            saveSpecialRebootLog("lock_reboot_prop_" + rebootReason);
            if (rebootReason.equals("silent") || rebootReason.equals("silent_update")) {
                VSlog.i(TAG, "get db is 1, reason is " + rebootReason);
            } else {
                resetSpecialRebootValue();
                return;
            }
        } else {
            return;
        }
        String tempPwd = SecurityStringOperateUtil.getInstance().getString();
        if (TextUtils.isEmpty(tempPwd)) {
            VSlog.e(TAG, "vp empty.");
        }
        if (!TextUtils.isEmpty(tempPwd)) {
            try {
                VSlog.i(TAG, "currentUserId == " + currentUserId);
                LockscreenCredential credential = getCredential(currentUserId, tempPwd);
                VerifyCredentialResponse response = this.mLocksettingsservice.checkCredential(credential, currentUserId, (ICheckCredentialProgressCallback) null);
                if (response != null && response.getResponseCode() == 0) {
                    saveSpecialRebootLog("auLock_ok");
                    this.mLocksettingsservice.userPresent(currentUserId);
                    VSlog.i(TAG, "report unlock now.");
                    retainVivoSavePassword(tempPwd, currentUserId);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "clear failed in LSS.", e.fillInStackTrace());
            }
        }
        resetSpecialRebootValue();
        boolean result = SecurityStringOperateUtil.getInstance().removeString();
        if (!result) {
            VSlog.w(TAG, "k remove fail,try again");
            SecurityStringOperateUtil.getInstance().removeString();
        } else {
            VSlog.i(TAG, "k remove success");
        }
    }

    public void BinderService_handleSpecialReboot() {
        this.mDatabaseTempHandler.post(new Runnable() { // from class: com.android.server.locksettings.VivoLockSettingsServiceImpl$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$BinderService_handleSpecialReboot$0();
            }
        });
    }

    private void resetSpecialRebootValue() {
        putIntFromSettingsGlobal("com.bbk.reboot.notify.lock", 0);
        SystemProperties.set("persist.vivo.lock.reboot", "");
        putIntFromSettingsGlobal("com.bbk.updater.silent", 0);
        VSlog.w(TAG, "resetSpecialRebootValue");
    }

    private void saveSpecialRebootLog(String log) {
        String specialLog = System.currentTimeMillis() + "_u" + UserHandle.getCallingUserId() + "_" + log;
        SystemProperties.set(VIVO_LOCK_REBOOT_SPLOG_PROPERTY, specialLog);
    }

    private int getIntFromSettingsGlobal(String field, int def) {
        try {
            int tempValue = Settings.Global.getInt(this.mContext.getContentResolver(), field, def);
            return tempValue;
        } catch (Exception e) {
            VSlog.e(TAG, "catch exception in getIntFromSettingsGlobal: " + e.toString());
            return def;
        }
    }

    private boolean putIntFromSettingsGlobal(String field, int value) {
        try {
            boolean tempValue = Settings.Global.putInt(this.mContext.getContentResolver(), field, value);
            return tempValue;
        } catch (Exception e) {
            VSlog.e(TAG, "catch exception in putIntFromSettingsGlobal: " + e.toString());
            return false;
        }
    }

    private int getIntFromSettingsSystem(String field, int def) {
        try {
            int tempValue = Settings.System.getInt(this.mContext.getContentResolver(), field, def);
            return tempValue;
        } catch (Exception e) {
            VSlog.e(TAG, "catch exception in getIntFromSettingsSystem: " + e.toString());
            return def;
        }
    }

    private int getIntFromSettingsSecure(String field, int def) {
        try {
            int tempValue = Settings.Secure.getInt(this.mContext.getContentResolver(), field, def);
            return tempValue;
        } catch (Exception e) {
            VSlog.e(TAG, "catch exception in getIntFromSettingsSecure: " + e.toString());
            return def;
        }
    }

    private LockscreenCredential getCredential(int userId, String pwd) {
        if (TextUtils.isEmpty(pwd)) {
            VSlog.w(TAG, "getCredential, pwd is null");
            return LockscreenCredential.createNone();
        }
        int credentialType = this.mLocksettingsservice.getCredentialTypeInternal(userId);
        switch (credentialType) {
            case 1:
                LockscreenCredential credential = LockscreenCredential.createPattern(LockPatternUtils.byteArrayToPattern(pwd.getBytes()));
                return credential;
            case 2:
            default:
                VSlog.w(TAG, String.format("Failed to get credential, user: %d, credentialType: %d", Integer.valueOf(userId), Integer.valueOf(credentialType)));
                LockscreenCredential credential2 = LockscreenCredential.createNone();
                return credential2;
            case 3:
                LockscreenCredential credential3 = LockscreenCredential.createPin(pwd);
                return credential3;
            case 4:
                LockscreenCredential credential4 = LockscreenCredential.createPassword(pwd);
                return credential4;
        }
    }

    public void systemReadyJob() {
        this.mDatabaseTempHandler.post(new Runnable() { // from class: com.android.server.locksettings.VivoLockSettingsServiceImpl.1
            @Override // java.lang.Runnable
            public void run() {
                String lockSettingsReboot = SystemProperties.get("persist.vivo.LockSettings.reboot", "");
                if (!TextUtils.isEmpty(lockSettingsReboot)) {
                    VSlog.d(VivoLockSettingsServiceImpl.TAG, lockSettingsReboot + ",spblob has been recreated and rebooted before.");
                    SystemProperties.set("persist.vivo.LockSettings.reboot", "");
                }
            }
        });
    }

    public void retainVivoSavePassword(String password, int userId) throws NoSuchAlgorithmException, IOException, KeyStoreException, CertificateException {
        if (userId != 0) {
            VSlog.w(TAG, "won't retain vp, non system userId: " + userId);
            return;
        }
        SecretKey secretKey = getSecretKey();
        if (secretKey == null || TextUtils.isEmpty(password)) {
            this.mVivoSavePasswordCache.delete(userId);
            VSlog.w(TAG, String.format("won't retain vp, null secretKey: %b, null pwd: %b", Boolean.valueOf(secretKey == null), Boolean.valueOf(TextUtils.isEmpty(password))));
            return;
        }
        byte[] result = null;
        try {
            result = SyntheticPasswordCrypto.encrypt(secretKey, password.getBytes());
        } catch (IOException | InvalidKeyException | NoSuchAlgorithmException | InvalidParameterSpecException | BadPaddingException | IllegalBlockSizeException | NoSuchPaddingException e) {
            VSlog.e(TAG, "Failed to encrypt vp", e);
        }
        if (result == null) {
            VSlog.w(TAG, "retainVivoSavePassword result is null");
            this.mVivoSavePasswordCache.delete(userId);
        } else {
            this.mVivoSavePasswordCache.put(userId, result);
        }
    }

    private String getVivoSavePassword(int userId) throws NoSuchAlgorithmException, IOException, KeyStoreException, CertificateException {
        byte[] encryptedVP = this.mVivoSavePasswordCache.get(userId);
        if (encryptedVP == null) {
            VSlog.w(TAG, "encryptedVP is empty, just return.");
            return "";
        }
        SecretKey secretKey = getSecretKey();
        if (secretKey == null) {
            this.mVivoSavePasswordCache.delete(userId);
            VSlog.w(TAG, "secret key is null, just return.");
            return "";
        }
        byte[] decryptedVP = null;
        try {
            decryptedVP = SyntheticPasswordCrypto.decrypt(secretKey, encryptedVP);
        } catch (InvalidAlgorithmParameterException | InvalidKeyException | NoSuchAlgorithmException | BadPaddingException | IllegalBlockSizeException | NoSuchPaddingException e) {
            this.mVivoSavePasswordCache.delete(userId);
            VSlog.e(TAG, "Failed to decrypt VP", e);
        }
        if (decryptedVP == null) {
            this.mVivoSavePasswordCache.delete(userId);
            VSlog.e(TAG, "decryptedVP is null");
            return "";
        }
        String result = new String(decryptedVP);
        return result;
    }

    public void sanitizeVivoSavePassword(int userId) {
        this.mVivoSavePasswordCache.delete(userId);
    }

    private SecretKey getSecretKey() throws NoSuchAlgorithmException, IOException, KeyStoreException, CertificateException {
        SecretKey secretKey = null;
        KeyStore keyStore = null;
        try {
            keyStore = KeyStore.getInstance("AndroidKeyStore");
            keyStore.load(null);
            SecretKey secretKey2 = (SecretKey) keyStore.getKey(VP_ENCRYPT_KEY, null);
            if (secretKey2 != null) {
                return secretKey2;
            }
            KeyGenerator keyGenerator = KeyGenerator.getInstance("AES");
            keyGenerator.init(256, new SecureRandom());
            secretKey = keyGenerator.generateKey();
            keyStore.load(null);
            KeyProtection.Builder builder = new KeyProtection.Builder(3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").setCriticalToDeviceEncryption(true);
            keyStore.setEntry(VP_ENCRYPT_KEY, new KeyStore.SecretKeyEntry(secretKey), builder.build());
            return secretKey;
        } catch (IOException | KeyStoreException | NoSuchAlgorithmException | UnrecoverableKeyException | CertificateException e) {
            deleteSecretKey(keyStore, VP_ENCRYPT_KEY);
            VSlog.e(TAG, "Failed to get secret key", e);
            return secretKey;
        }
    }

    private void deleteSecretKey(KeyStore keyStore, String keyAlias) throws KeyStoreException {
        if (keyStore == null) {
            return;
        }
        try {
            keyStore.deleteEntry(keyAlias);
            VSlog.i(TAG, "VP key deleted: " + keyAlias);
        } catch (KeyStoreException e) {
            VSlog.e(TAG, "Failed to delete VP key", e);
        }
    }

    public void unlockManagedProfile(int userId) throws InterruptedException {
        if (!PERFORM_ONCE_FLAG && userId == 999 && this.mLocksettingsservice.hasUnifiedChallenge(userId) && !this.mUsermanager.isUserUnlockingOrUnlocked(userId)) {
            int retryTime = 0;
            while (true) {
                if (retryTime >= 3) {
                    break;
                }
                if (this.mUsermanager.isUserRunning(userId)) {
                    this.mLocksettingsservice.unlockChildProfile(userId);
                    VSlog.w(TAG, "user " + userId + " unlock retryTime ==  " + retryTime);
                    break;
                } else {
                    try {
                        VSlog.w(TAG, "user " + userId + " is not running yet, sleep for 1s. retryTime ==  " + retryTime);
                        Thread.sleep(1000L);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    retryTime++;
                }
            }
            PERFORM_ONCE_FLAG = true;
        }
    }

    private void notifyTouchService(int result) {
        if (this.mVivoFactory == null) {
            this.mVivoFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
            if (this.mVivoFactory == null) {
                VSlog.i(TAG, "mvivoFactory is null");
                return;
            }
        }
        StringBuffer sb = new StringBuffer();
        sb.append("key_authenticate:vts:");
        if (result == 0) {
            sb.append(0);
        } else {
            sb.append(1);
        }
    }

    public void retainPwdInCheckCredential(byte[] credential, VerifyCredentialResponse response, int userId, ICheckCredentialProgressCallback progressCallback) throws NoSuchAlgorithmException, IOException, KeyStoreException, CertificateException {
        if (response.getResponseCode() == 0) {
            retainVivoSavePassword(credential == null ? null : new String(credential), userId);
        }
        notifyTouchService(response.getResponseCode());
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

    public boolean isRecoverableKeystoreManagerNull(LockSettingsService.Injector mInjector) {
        if (this.mLocksettingsservice.mRecoverableKeyStoreManager == null) {
            VSlog.e(TAG, "RecoverableKeyStoreManager is null, try to get it again");
            try {
                this.mLocksettingsservice.mRecoverableKeyStoreManager = mInjector.getRecoverableKeyStoreManager();
            } catch (Exception e) {
                VSlog.e(TAG, "Failed to get RecoverableKeyStoreManager again");
            }
            if (this.mLocksettingsservice.mRecoverableKeyStoreManager == null) {
                VSlog.e(TAG, "Can not get RecoverableKeyStoreManager");
                return true;
            }
            VSlog.d(TAG, "Get RecoverableKeyStoreManager success");
            return false;
        }
        return false;
    }

    private void setFailedTimes(VerifyCredentialResponse response, int userId) {
        if (response == null) {
            VSlog.e(TAG, "response is null");
            return;
        }
        int responseCode = response.getResponseCode();
        int newFailedTimes = this.mFailedTimesArray.get(userId) + 1;
        int newContinuousFailedTimes = this.mFailedTimesArray.get(userId) + 1;
        if (responseCode == -1) {
            this.mFailedTimesArray.put(userId, newFailedTimes);
            this.mContinuousFailedTimesArray.put(userId, newContinuousFailedTimes);
        } else if (responseCode == 1) {
            this.mFailedTimesArray.put(userId, 0);
            this.mContinuousFailedTimesArray.put(userId, newContinuousFailedTimes);
        } else {
            resetStatus(userId);
        }
    }

    public void setReportExceptionInfo(int reason) {
        VSlog.d(TAG, "setReportExceptionInfo reason:" + reason);
        SystemProperties.set("persist.vivo.lock.fail", Integer.toString(reason));
    }

    public void reportUnlockExceptionIfNecessary(VerifyCredentialResponse response, boolean isSecure, int userId) {
        if (userId != 0 && userId != 999) {
            return;
        }
        setFailedTimes(response, userId);
        if (!isReportNecessary(response, userId)) {
            return;
        }
        try {
            UserUnlockExceptionInfo uue = new UserUnlockExceptionInfo();
            uue.setReason(Integer.toString(mReportReason));
            uue.setPWStatus(Boolean.toString(isSecure));
            uue.report();
            resetStatus(userId);
            long now = SystemClock.elapsedRealtime();
            this.mLastReportTimeArray.put(userId, now);
            String str = "u" + userId + "_" + mReportReason;
        } catch (Exception e) {
        }
    }

    private boolean isReportNecessary(VerifyCredentialResponse response, int userId) {
        if (response.isMatched()) {
            return false;
        }
        long lastReportTime = this.mLastReportTimeArray.get(userId);
        if (lastReportTime != 0 && SystemClock.elapsedRealtime() - lastReportTime <= 86400000) {
            return false;
        }
        int failedTimes = this.mFailedTimesArray.get(userId);
        if (failedTimes > 10) {
            mReportReason = 0;
            return true;
        }
        int ContinuousFailedTimes = this.mContinuousFailedTimesArray.get(userId);
        if (ContinuousFailedTimes > 15) {
            if (mReportReason == -1) {
                mReportReason = SystemProperties.getInt("persist.vivo.lock.fail", -1);
            }
            if (mReportReason != -1) {
                return true;
            }
        }
        return false;
    }

    private void resetStatus(int userId) {
        if (userId == 0 || userId == 999) {
            this.mContinuousFailedTimesArray.put(userId, 0);
            this.mFailedTimesArray.put(userId, 0);
        } else {
            this.mContinuousFailedTimesArray.delete(userId);
            this.mFailedTimesArray.delete(userId);
        }
        mReportReason = -1;
        SystemProperties.set("persist.vivo.lock.fail", Integer.toString(-1));
    }

    private boolean isIndia() {
        String countryCode = SystemProperties.get("ro.product.customize.bbk");
        VSlog.i(TAG, "CUR_MODEL:100; countryCode:" + countryCode);
        return "IN".equals(countryCode);
    }

    public void showFBEWarnNotification(int userId) {
        showFBEWarnNotification(true, this.mContext, userId, this.mDatabaseTempHandler);
    }

    public void cancelFBEWarnNotification(int userId) {
        cancelFBEWarnNotification(true, this.mContext, userId, this.mDatabaseTempHandler);
    }

    private void showFBEWarnNotification(final boolean chatty, final Context context, final int userId, Handler handler) {
        if (handler == null) {
            VSlog.w(TAG1, "no handler, skip.");
        } else {
            if (userId != 0) {
                if (chatty) {
                    VSlog.i(TAG1, "not show notice for " + userId);
                    return;
                }
                return;
            }
            handler.post(new Runnable() { // from class: com.android.server.locksettings.VivoLockSettingsServiceImpl.2
                @Override // java.lang.Runnable
                public void run() {
                    try {
                        if (chatty) {
                            VSlog.d(VivoLockSettingsServiceImpl.TAG1, "Go to show fbe notice..");
                        }
                        VivoLockSettingsServiceImpl.this.showFBEWarnNotificationInner(chatty, context, userId, VivoLockSettingsServiceImpl.FBE_WARN_NOTIFICATE_ID);
                    } catch (Exception e) {
                        VSlog.w(VivoLockSettingsServiceImpl.TAG1, "show notice," + e.toString());
                    }
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showFBEWarnNotificationInner(boolean chatty, Context context, int userId, int noticeId) throws Resources.NotFoundException {
        if (shouldFilter()) {
            VSlog.w(TAG1, "not allow show fbe_notice...");
            return;
        }
        if (!StorageManager.isFileEncrypted()) {
            VSlog.i(TAG1, "not fbe.");
            return;
        }
        synchronized (this.mLock) {
            if (!this.mNoticeShowed) {
                this.mNoticeShowed = true;
                UserHandle user = getUserHandle(context, userId);
                Resources r = context.getResources();
                NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
                hideEncryptionNotification(user, notificationManager);
                Intent unlockIntent = new Intent(ACTION_FBE_WARN_NOTICE);
                unlockIntent.setFlags(1073741824);
                unlockIntent.setPackage(VivoPermissionUtils.OS_PKG);
                PendingIntent pIntent = PendingIntent.getBroadcast(context, 0, unlockIntent, 201326592);
                CharSequence title = r.getText(51249961);
                CharSequence message = r.getText(51249960);
                Bundle bundle = new Bundle();
                bundle.putInt("vivo.summaryIconRes", 50464849);
                Notification.Builder builder = new Notification.Builder(context, SystemNotificationChannels.SECURITY).setSmallIcon(50464848).setExtras(bundle).setShowWhen(true).setOngoing(true).setTicker(title).setDefaults(0).setColor(context.getColor(R.color.system_notification_accent_color)).setContentTitle(title).setPriority(2).setContentText(message).setContentIntent(pIntent).setVisibility(1);
                Notification notification = builder.build();
                notificationManager.notifyAsUser(FBE_WARN_NF_TAG1, noticeId, notification, user);
                VSlog.i(TAG1, "showing fbe_notice " + noticeId + " for " + userId);
                return;
            }
            VSlog.i(TAG1, "fbe_notice " + noticeId + " was showed before..");
        }
    }

    private void hideEncryptionNotification(UserHandle userHandle, NotificationManager notificationManager) {
        VSlog.i(TAG1, "hide encryption notification, user: " + userHandle + " id:9");
        notificationManager.cancelAsUser(null, 9, userHandle);
    }

    private void cancelFBEWarnNotification(final boolean chatty, final Context context, final int userId, Handler handler) {
        if (handler == null) {
            VSlog.w(TAG1, "no handler, skip.");
        } else {
            if (userId != 0) {
                if (chatty) {
                    VSlog.i(TAG1, "no need cancel notice for " + userId);
                    return;
                }
                return;
            }
            handler.post(new Runnable() { // from class: com.android.server.locksettings.VivoLockSettingsServiceImpl.3
                @Override // java.lang.Runnable
                public void run() {
                    try {
                        if (chatty) {
                            VSlog.d(VivoLockSettingsServiceImpl.TAG1, "Go to cancel fbe_notice..");
                        }
                        VivoLockSettingsServiceImpl.this.cancelFBEWarnNotificationInner(context, userId, VivoLockSettingsServiceImpl.FBE_WARN_NOTIFICATE_ID);
                    } catch (Exception e) {
                        VSlog.w(VivoLockSettingsServiceImpl.TAG1, "cancel notice," + e.toString());
                    }
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cancelFBEWarnNotificationInner(Context context, int userId, int noticeId) {
        if (shouldFilter()) {
            VSlog.w(TAG1, "not allow cancel fbe_notice...");
        } else {
            if (!StorageManager.isFileEncrypted()) {
                return;
            }
            UserHandle user = getUserHandle(context, userId);
            NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
            notificationManager.cancelAsUser(FBE_WARN_NF_TAG1, noticeId, user);
            VSlog.i(TAG1, "cancel fbe_notice " + noticeId + " for " + userId);
        }
    }

    private boolean shouldFilter() {
        int callingUid = Binder.getCallingUid();
        if (callingUid != 1000) {
            VSlog.w(TAG1, "calling from " + callingUid);
            return true;
        }
        return false;
    }

    private UserHandle getUserHandle(Context context, int userId) {
        UserManager userMgr = (UserManager) context.getSystemService("user");
        UserInfo user = userMgr.getUserInfo(userId);
        UserHandle userHandle = user.getUserHandle();
        return userHandle;
    }

    public VerifyCredentialResponse maybeResetCredentialWithRestore(LockscreenCredential credential, int userId, ICheckCredentialProgressCallback progressCallback, int flags) throws Throwable {
        if (withoutPermission()) {
            VSlog.e(TAG, "Failed to reset credential: no permission");
            return null;
        }
        VerifyCredentialResponse newResponse = null;
        if (userId == 0) {
            try {
                if (SystemProperties.getBoolean("persist.vivo.lss.pwd_setting", false)) {
                    VSlog.i(TAG, "restore credential begin");
                    VerifyCredentialResponse responseRestore = doVerifyCredentialForRestore(credential, NPS_RESET_SUCCESS, progressCallback, flags);
                    if (responseRestore != null && responseRestore.isMatched()) {
                        newResponse = responseRestore;
                        synchronized (this.mSpManager) {
                            boolean restoreToOldPwd = setLockCredentialInternalWithRestore(credential, credential, 0, false);
                            VSlog.i(TAG, "restore credential end, result:" + restoreToOldPwd);
                            if (restoreToOldPwd) {
                                this.mSpManager.destroyAllErrorLskfBasedProtectors(userId);
                                reportResetInfo(Integer.toString(NPS_RESET_SUCCESS));
                            }
                        }
                    } else {
                        VSlog.i(TAG, "verify user restore failed");
                    }
                }
            } catch (Exception e) {
                VSlog.e(TAG, "restore credential failed", e);
            }
        }
        return newResponse;
    }

    public boolean synchronizeCredentialForRestoreLocked(LockscreenCredential credential, SyntheticPasswordManager.SyntheticPassword sp, int userId) throws Throwable {
        SyntheticPasswordManager syntheticPasswordManager;
        SyntheticPasswordManager.AuthenticationResult authResult;
        if (withoutPermission()) {
            VSlog.e(TAG, "Failed to set restore credential: no permission");
            return false;
        }
        if (userId != 0) {
            return true;
        }
        try {
            long oldHandleRestore = this.mLocksettingsservice.getCurrentLskfBasedProtectorId(NPS_RESET_SUCCESS);
            try {
                long newHandleRestore = setLockCredentialWithSpForRestoreLocked(credential, sp, NPS_RESET_SUCCESS);
                if (newHandleRestore == 0) {
                    VSlog.e(TAG, "failed to set restore credential");
                    return false;
                }
                VSlog.e(TAG, "check restore credential begin");
                SyntheticPasswordManager syntheticPasswordManager2 = this.mSpManager;
                try {
                    synchronized (syntheticPasswordManager2) {
                        try {
                            long currentLskfBasedProtectorId = this.mLocksettingsservice.getCurrentLskfBasedProtectorId(NPS_RESET_SUCCESS);
                            syntheticPasswordManager = syntheticPasswordManager2;
                            authResult = this.mSpManager.unlockLskfBasedProtector(this.mLocksettingsservice.getGateKeeperService(), currentLskfBasedProtectorId, credential, NPS_RESET_SUCCESS, (ICheckCredentialProgressCallback) null);
                        } catch (Throwable th) {
                            th = th;
                            syntheticPasswordManager = syntheticPasswordManager2;
                        }
                        try {
                            if (authResult == null) {
                                VSlog.e(TAG, "check restore credential failed, authResult is null");
                                invalidateLastCredential(NPS_RESET_SUCCESS);
                                return false;
                            }
                            VerifyCredentialResponse response = authResult.gkResponse;
                            if (response != null && response.isMatched()) {
                                VSlog.e(TAG, "check restore credential end");
                                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), LSS_LAST_FAILED_ATTEMPTS, 0, userId);
                                this.mSpManager.destroyAllErrorLskfBasedProtectors(NPS_RESET_SUCCESS);
                                VSlog.i(TAG, "newHandleRestore:" + Long.toHexString(newHandleRestore) + ", oldHandleRestore:" + Long.toHexString(oldHandleRestore));
                                return true;
                            }
                            VSlog.e(TAG, "check restore credential failed");
                            invalidateLastCredential(NPS_RESET_SUCCESS);
                            return false;
                        } catch (Throwable th2) {
                            th = th2;
                            throw th;
                        }
                    }
                } catch (Throwable th3) {
                    th = th3;
                }
            } catch (Exception e) {
                e = e;
                VSlog.i(TAG, "Failed to set restore credential", e);
                reportResetInfo("reset_prepare_failed");
                return false;
            }
        } catch (Exception e2) {
            e = e2;
        }
    }

    public void clearCredentialForRestoreIfNeededLocked(SyntheticPasswordManager.SyntheticPassword sp) {
        if (withoutPermission()) {
            return;
        }
        if (getLastRemainingTime(NPS_RESET_SUCCESS) <= 0) {
            long currentProtectorId = this.mLocksettingsservice.getCurrentLskfBasedProtectorId(NPS_RESET_SUCCESS);
            if (currentProtectorId == 0) {
                return;
            }
            VSlog.i(TAG, "clear restore begin");
            try {
                this.mSpManager.clearSidForUser(NPS_RESET_SUCCESS);
                this.mLocksettingsservice.gateKeeperClearSecureUserId(NPS_RESET_SUCCESS);
                if (sp != null) {
                    this.mLocksettingsservice.unlockKeystore(NPS_RESET_SUCCESS, sp);
                }
                this.mLocksettingsservice.setKeystorePassword((byte[]) null, NPS_RESET_SUCCESS);
                this.mLocksettingsservice.setLong("prev-sp-handle", currentProtectorId, NPS_RESET_SUCCESS);
                this.mLocksettingsservice.setLong("sp-handle-ts", System.currentTimeMillis(), NPS_RESET_SUCCESS);
                this.mLocksettingsservice.setLong("sp-handle", 0L, NPS_RESET_SUCCESS);
                this.mSpManager.destroyAllErrorLskfBasedProtectors(NPS_RESET_SUCCESS);
                invalidateLastCredential(NPS_RESET_SUCCESS);
            } catch (Exception e) {
                VSlog.e(TAG, "clear restore failed");
            }
            VSlog.i(TAG, "clear restore end");
            return;
        }
        VSlog.d(TAG, "Last is valid, don't clear now");
    }

    private long setLockCredentialWithSpForRestoreLocked(LockscreenCredential credential, SyntheticPasswordManager.SyntheticPassword sp, int userId) {
        long newProtectorId;
        VerifyCredentialResponse response;
        if (withoutPermission()) {
            VSlog.e(TAG, "Failed to set restore credential: no permission");
            return 0L;
        }
        VSlog.i(TAG, "setLockCredentialWithSpForRestoreLocked Changing lockscreen credential of user of restore");
        long oldProtectorId = this.mLocksettingsservice.getCurrentLskfBasedProtectorId(userId);
        long newProtectorId2 = this.mSpManager.createLskfBasedProtector(this.mLocksettingsservice.getGateKeeperService(), credential, sp, userId);
        VerifyCredentialResponse.fromError();
        if (!credential.isNone()) {
            if (this.mSpManager.hasSidForUser(userId)) {
                newProtectorId = newProtectorId2;
                response = this.mSpManager.verifyChallenge(this.mLocksettingsservice.getGateKeeperService(), sp, 0L, userId);
            } else {
                newProtectorId = newProtectorId2;
                this.mSpManager.newSidForUser(this.mLocksettingsservice.getGateKeeperService(), sp, userId);
                VerifyCredentialResponse response2 = this.mSpManager.verifyChallenge(this.mLocksettingsservice.getGateKeeperService(), sp, 0L, userId);
                this.mLocksettingsservice.setKeystorePassword(sp.deriveKeyStorePassword(), userId);
                response = response2;
            }
            if (response == null || !response.isMatched()) {
                return 0L;
            }
        } else {
            newProtectorId = newProtectorId2;
            VSlog.d(TAG, "setLockCredentialWithSpForRestoreLocked credential is None begin, userId: " + userId);
            this.mSpManager.clearSidForUser(userId);
            this.mLocksettingsservice.gateKeeperClearSecureUserId(userId);
            this.mLocksettingsservice.unlockKeystore(userId, sp);
            this.mLocksettingsservice.setKeystorePassword((byte[]) null, userId);
            VSlog.d(TAG, "setLockCredentialWithSpForRestoreLocked credential is None end, userId: " + userId);
        }
        long newProtectorId3 = newProtectorId;
        this.mLocksettingsservice.setCurrentLskfBasedProtectorId(newProtectorId3, userId);
        int originUserId = getOriginUser(userId);
        String lastChangedKeyName = getLastChangedKeyName(userId);
        Settings.Secure.putLongForUser(this.mContext.getContentResolver(), lastChangedKeyName, System.currentTimeMillis(), originUserId);
        LockPatternUtils.invalidateCredentialTypeCache();
        this.mLocksettingsservice.setUserPasswordMetrics(credential, userId);
        this.mSpManager.destroyLskfBasedProtector(oldProtectorId, userId);
        VSlog.i(TAG, "Successfully changed lockscreen credential of user restore");
        return newProtectorId3;
    }

    private boolean setLockCredentialInternalWithRestore(LockscreenCredential credential, LockscreenCredential savedCredential, int userId, boolean isLockTiedToParent) {
        if (withoutPermission()) {
            VSlog.e(TAG, "Failed to restore: no permission");
            return false;
        }
        synchronized (this.mSpManager) {
            long oldProtectorId = this.mLocksettingsservice.getCurrentLskfBasedProtectorId(NPS_RESET_SUCCESS);
            SyntheticPasswordManager.AuthenticationResult authResult = this.mSpManager.unlockLskfBasedProtector(this.mLocksettingsservice.getGateKeeperService(), oldProtectorId, savedCredential, NPS_RESET_SUCCESS, (ICheckCredentialProgressCallback) null);
            VerifyCredentialResponse response = authResult.gkResponse;
            SyntheticPasswordManager.SyntheticPassword sp = authResult.syntheticPassword;
            if (sp == null) {
                if (response != null && response.getResponseCode() != -1) {
                    if (response.getResponseCode() == 1) {
                        Slog.w(TAG, "Failed to restore: rate limit exceeded.");
                        return false;
                    }
                    throw new IllegalStateException("password restore failed");
                }
                Slog.w(TAG, "Failed to restore: incorrect credential.");
                return false;
            }
            this.mLocksettingsservice.onSyntheticPasswordUnlocked(userId, sp);
            try {
                this.mLocksettingsservice.setLockCredentialWithSpLocked(credential, sp, userId);
                this.mLocksettingsservice.sendCredentialsOnChangeIfRequired(credential, userId, isLockTiedToParent);
                return true;
            } catch (Exception e) {
                VSlog.e(TAG, "change password failed", e);
                throw e;
            }
        }
    }

    private VerifyCredentialResponse doVerifyCredentialForRestore(LockscreenCredential credential, int userId, ICheckCredentialProgressCallback progressCallback, int flags) throws Throwable {
        SyntheticPasswordManager syntheticPasswordManager;
        int i;
        if (withoutPermission()) {
            VSlog.e(TAG, "doVerifyCredentialForRestore failed: no permission");
            return null;
        }
        if (credential == null || credential.isNone()) {
            VSlog.e(TAG, "Credential can't be null or empty");
            return null;
        }
        VSlog.i(TAG, "Verifying lockscreen credential for user restore");
        SyntheticPasswordManager syntheticPasswordManager2 = this.mSpManager;
        synchronized (syntheticPasswordManager2) {
            try {
            } catch (Throwable th) {
                th = th;
            }
            try {
                long protectorId = this.mLocksettingsservice.getCurrentLskfBasedProtectorId(userId);
                SyntheticPasswordManager.AuthenticationResult authResult = this.mSpManager.unlockLskfBasedProtector(this.mLocksettingsservice.getGateKeeperService(), protectorId, credential, userId, progressCallback);
                VerifyCredentialResponse response = authResult.gkResponse;
                if (response.getResponseCode() != 0) {
                    syntheticPasswordManager = syntheticPasswordManager2;
                    i = userId;
                } else {
                    this.mLocksettingsservice.mBiometricDeferredQueue.addPendingLockoutResetForUser(0, authResult.syntheticPassword.deriveGkPassword());
                    syntheticPasswordManager = syntheticPasswordManager2;
                    i = userId;
                    response = this.mSpManager.verifyChallenge(this.mLocksettingsservice.getGateKeeperService(), authResult.syntheticPassword, 0L, userId);
                    if (response.getResponseCode() != 0) {
                        Slog.wtf(TAG, "verifyChallenge with SP failed.");
                        VerifyCredentialResponse verifyCredentialResponse = VerifyCredentialResponse.ERROR;
                        return verifyCredentialResponse;
                    }
                }
                if (response.getResponseCode() == 0) {
                    Slogf.i(TAG, "Successfully verified lockscreen credential for user %d", new Object[]{Integer.valueOf(userId)});
                    onCredentialVerified();
                    this.mLocksettingsservice.unlockKeystore(i, authResult.syntheticPassword);
                    this.mLocksettingsservice.onCredentialVerified(authResult.syntheticPassword, PasswordMetrics.computeForCredential(credential), 0);
                    if ((flags & 1) != 0) {
                        long gkHandle = this.mLocksettingsservice.storeGatekeeperPasswordTemporarily(authResult.syntheticPassword.deriveGkPassword());
                        response = new VerifyCredentialResponse.Builder().setGatekeeperPasswordHandle(gkHandle).build();
                    }
                    this.mLocksettingsservice.sendCredentialsOnUnlockIfRequired(credential, 0);
                }
                return response;
            } catch (Throwable th2) {
                th = th2;
                throw th;
            }
        }
        throw th;
    }

    private boolean withoutPermission() {
        return (this.mLocksettingsservice.hasPermission("android.permission.ACCESS_KEYGUARD_SECURE_STORAGE") || this.mLocksettingsservice.hasPermission("android.permission.SET_AND_VERIFY_LOCKSCREEN_CREDENTIALS")) ? false : true;
    }

    public void notifyLockscreenState(boolean disabled, int userId) {
        if (this.mSystemAutoRecoverInternal == null) {
            this.mSystemAutoRecoverInternal = (SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class);
        }
        if (this.mSystemAutoRecoverInternal != null) {
            this.mSystemAutoRecoverInternal.notifyLockscreenState(disabled, userId);
        }
    }

    public long getLastChangedTime(int userId) {
        withoutPermission();
        if (!isVirtualUserId(userId)) {
            VSlog.d(TAG, "Failed to get LastChangedTime, userId:" + userId);
            return -1L;
        }
        long lastChangedTime = this.mLocksettingsservice.getLong("sp-handle-ts", -1L, userId);
        VSlog.d(TAG, "LastRemainingTime, userId:" + userId + ", lastChangedTime:" + lastChangedTime);
        return lastChangedTime;
    }

    public long getLastRemainingTime(int userId) {
        withoutPermission();
        if (!isVirtualUserId(userId)) {
            VSlog.d(TAG, "Failed to get LastRemainingTime, userId:" + userId);
            return -1L;
        }
        String lastChangedKeyName = getLastChangedKeyName(userId);
        int originUserId = getOriginUser(userId);
        long lastChangedTime = Settings.Secure.getLongForUser(this.mContext.getContentResolver(), lastChangedKeyName, Long.MIN_VALUE, originUserId);
        if (lastChangedTime < 0) {
            return -1L;
        }
        long now = System.currentTimeMillis();
        long remainingTime = (lastChangedTime + DEFAULT_LAST_CREDENTIAL_TIMEOUT_MS) - now;
        VSlog.d(TAG, "LastRemainingTime, userId:" + userId + ", remainingTime:" + remainingTime + ", now:" + now + ", validDuration:" + DEFAULT_LAST_CREDENTIAL_TIMEOUT_MS);
        return remainingTime;
    }

    public void invalidateLastCredential(int userId) {
        withoutPermission();
        if (!isVirtualUserId(userId)) {
            VSlog.d(TAG, "Failed to invalidate: not virtual user id");
            return;
        }
        String lastChangedKeyName = getLastChangedKeyName(userId);
        int originUserId = getOriginUser(userId);
        Settings.Secure.putLongForUser(this.mContext.getContentResolver(), lastChangedKeyName, Long.MIN_VALUE, originUserId);
        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), LSS_LAST_FAILED_ATTEMPTS, 0, originUserId);
        reportResetInfo("reset_invalidate");
    }

    public int getVirtualUserId(int userId) {
        withoutPermission();
        if (userId == 0) {
            return NPS_RESET_SUCCESS;
        }
        int virtualUserId = userId + 21473 + 200000;
        VSlog.i(TAG, "Virtual user id:" + virtualUserId);
        return virtualUserId;
    }

    public boolean isVirtualUserId(int userId) {
        return userId > 21473 || userId == NPS_RESET_SUCCESS;
    }

    private int getOriginUser(int userId) {
        if (userId == NPS_RESET_SUCCESS) {
            return 0;
        }
        return (userId - 21473) - 200000;
    }

    private String getLastChangedKeyName(int userId) {
        return LSS_LAST_CHANGED_PREFIX + userId;
    }

    public boolean resetCredential(LockscreenCredential credential, LockscreenCredential lastCredential, int userId) {
        withoutPermission();
        if (getLastRemainingTime(getVirtualUserId(userId)) <= 0) {
            VSlog.i(TAG, "Failed to reset: time out");
            reportResetInfo("reset_timeout");
            return false;
        }
        if (setLockCredentialInternalWithRestore(credential, lastCredential, userId, false)) {
            VSlog.i(TAG, "Reset with the last credential success");
            Settings.Secure.putIntForUser(this.mContext.getContentResolver(), LSS_LAST_FAILED_ATTEMPTS, 0, userId);
            String lastChangedKeyName = getLastChangedKeyName(getVirtualUserId(userId));
            Settings.Secure.putLongForUser(this.mContext.getContentResolver(), lastChangedKeyName, System.currentTimeMillis(), userId);
            reportResetInfo("reset_success");
            return true;
        }
        reportResetInfo("reset_failed");
        return false;
    }

    public VerifyCredentialResponse doVerifyCredentialForVirtualUser(LockscreenCredential credential, int userId, ICheckCredentialProgressCallback progressCallback, int flags) throws Throwable {
        VerifyCredentialResponse response = doVerifyCredentialForRestore(credential, userId, progressCallback, flags);
        int originUserId = getOriginUser(userId);
        if (response == null || !response.isMatched()) {
            int currentFailedAttempts = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), LSS_LAST_FAILED_ATTEMPTS, 0, originUserId);
            if (currentFailedAttempts != Integer.MAX_VALUE) {
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), LSS_LAST_FAILED_ATTEMPTS, currentFailedAttempts + 1, originUserId);
            }
        } else {
            Settings.Secure.putIntForUser(this.mContext.getContentResolver(), LSS_LAST_FAILED_ATTEMPTS, 0, originUserId);
        }
        VSlog.i(TAG, "doVerifyCredentialForVirtualUser:" + response + ", userId:" + userId);
        return response;
    }

    public void notifyTimeChanged(long oldSystemClockTimeMillis, long newSystemClockTimeMillis) {
        VSlog.i(TAG, "Time changed, old:" + oldSystemClockTimeMillis + ", new:" + newSystemClockTimeMillis);
        String lastChangedKeyName = getLastChangedKeyName(NPS_RESET_SUCCESS);
        long lastChangedTime = Settings.Secure.getLongForUser(this.mContext.getContentResolver(), lastChangedKeyName, Long.MIN_VALUE, 0);
        if (lastChangedTime != Long.MIN_VALUE) {
            long newValue = (newSystemClockTimeMillis - oldSystemClockTimeMillis) + lastChangedTime;
            Settings.Secure.putLongForUser(this.mContext.getContentResolver(), lastChangedKeyName, newValue, 0);
            VSlog.i(TAG, "Update last-changed time, , last:" + lastChangedTime + ", new:" + newValue);
        }
    }

    public int getFailedAttempts(int userId) {
        if (!isVirtualUserId(userId)) {
            VSlog.i(TAG, "Failed to get FailedAttempts, userId:" + userId);
            return 0;
        }
        int failedAttempts = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), LSS_LAST_FAILED_ATTEMPTS, 0, getOriginUser(userId));
        VSlog.i(TAG, "Failed attempts: " + failedAttempts + ", userId:" + userId);
        return failedAttempts;
    }

    private void reportResetInfo(String reason) {
        try {
            UserUnlockExceptionInfo uue = new UserUnlockExceptionInfo();
            uue.setReason(reason);
            uue.setPWStatus(Boolean.toString(true));
            uue.report();
        } catch (Exception e) {
        }
    }
}
