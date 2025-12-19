package com.vivo.services.phonelock;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Binder;
import android.os.Environment;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.Base64;
import android.util.Xml;
import com.android.internal.util.FastXmlSerializer;
import com.android.internal.util.JournaledFile;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.framework.phonelock.VivoPhoneLockUtils;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.SyncFailedException;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlSerializer;
import vivo.app.phonelock.IVivoPhoneLockService;

/* loaded from: classes.dex */
public class VivoPhoneLockService extends IVivoPhoneLockService.Stub {
    private static final String COMMERCIAL = "commercial";
    private static final String COMPLETED = "2";
    private static final int COMPLETED_INT = 2;
    private static final int COUNTRY_CODE_LENGTH = 2;
    private static final String COUNTRY_INFO_BACKUP = "/mnt/saleinfo/countryinfo.txt";
    private static final String COUNTRY_INFO_FILE = "/data/vivo-common/saleinfo/countryinfo.txt";
    private static final String COUNTRY_INFO_SET_HISTORY = "/mnt/saleinfo/countryinfo_history.txt";
    private static final String CUSTOMIZE = "customize";
    private static final String CUSTOMLOCK = "customlock";
    private static final String CUSTOM_LOCK_PERMISSION = "com.vivo.permission.MODIFY_CUSTOM_LOCK_PERMISSION";
    private static final String DIGI_COMMERCIAL = "DIGI";
    private static final String DIGI_COMMERCIAL_FOR_SHOW = "CelcomDigi";
    private static final String DISABLE = "0";
    private static final String ENABLE = "1";
    private static final String ERROR_CODE = "-1";
    private static final String GET_COUNTRY_INFO_PERMISSION = "com.vivo.permission.GET_COUNTRY_INFO";
    private static final String IS_ACTIVE = "isActive";
    private static final String IS_IN_FACTORY_MODE = "isInFactoryMode";
    private static final String IS_SIM_LOCK_ENABLE = "isSimlockEnable";
    private static final String IS_SIM_LOCK_NEED_PW = "isSimlockNeedPassword";
    private static final int LOCKED = 1;
    private static final int MAX_COUNTRY_INFO_LENGTH = 10;
    private static final int MAX_HISTORY_SIZE = 100;
    private static final String MAX_LOCK_NUM = "maxLockNum";
    private static final String OLD_COMERCIAL_PROP = "ro.product.customize.comercial";
    private static final String OLD_CUSTOMIZE_PROP = "ro.product.customize.bbk";
    private static final String OLD_IS_SIM_LOCK_NEED_PW = "ro.vivo.sim_lock.needpw";
    private static final String OLD_PHONE_LOCK_ENABLE_PROP = "ro.vivo.phonelock.enabled";
    private static final String OLD_PHONE_LOCK_STATUS_PROP = "persist.vivo.custom.phonelock";
    private static final String OLD_SIM_LOCK_ENABLE_PROP = "ro.vivo.sim_lock";
    private static final String PHONE_LOCK_ENABLE = "phoneLockEnable";
    private static final String PHONE_LOCK_PERMISSION = "com.vivo.permission.PHONE_LOCK_PERMISSION";
    private static final String PHONE_LOCK_PW = "phoneLockPasswd";
    private static final String PINKEY = "pinKey";
    private static final String RAW = "RAW";
    private static final String SET_COUNTRY_INFO_PERMISSION = "com.vivo.permission.SET_COUNTRY_INFO";
    private static final String SIM_LOCK_NEED_PW = "1";
    private static final int SIM_LOCK_NEED_PW_FLAG = 1;
    private static final String SIM_LOCK_NO_NEED_PW = "0";
    private static final int SIM_LOCK_NO_NEED_PW_FLAG = 0;
    private static final String SIM_PW = "simpass";
    private static final String TAG = "VivoPhoneLockService";
    private static final String TRY_UNLOCK_NUM = "tryUnlockNum";
    private static final int UNLOCKED = 0;
    private static final int VERIFY_ERROR = -1;
    private static final int VERIFY_FAIL = 1;
    private static final int VERIFY_SUCCESS = 0;
    private static final String VGC_COMERCIAL_PROP = "ro.vgc.customize.comercial";
    public static final String VIVO_POLICIES_PATH = "/data/system/";
    private static final String VTRUST = "VTRUST:";
    private static List<String> fieldList;
    private static volatile VivoPhoneLockService sInstance;
    private Context mContext;
    private VivoPhoneLockUtils mPhoneLockFieldUtil;
    private static int sPhoneLockServiceCallNum = 0;
    private static final boolean isOverseas = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final boolean SECUREBOOT_ENABLE = SystemProperties.getBoolean("ro.boot.secureboot_enable", true);
    private static final String[] SET_COUNTRY_WHITELIST = {"com.bbk.updater", "com.iqoo.aftersale.engineermode", "com.vos.as.vit", "com.iqoo.engineermode"};
    private volatile byte[] mCustomlockCache = null;
    private RpData mRpData = new RpData();
    private final Object mCustomlockCacheLock = new Object();
    private final Object mCustomlockBackupLock = new Object();
    private final Object mFutureResultLock = new Object();
    private ExecutorService mExecutor = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS, new SynchronousQueue());
    private Future<byte[]> mFutureResult = null;
    private long mLastCustomlockFailedTime = -1;
    private final Object mLock = new Object();
    private String mCountryInfo = null;

    public static VivoPhoneLockService getInstance(Context context) {
        if (sInstance == null) {
            synchronized (VivoPhoneLockService.class) {
                if (sInstance == null) {
                    sInstance = new VivoPhoneLockService(context);
                }
            }
        }
        return sInstance;
    }

    public VivoPhoneLockService(Context context) throws IOException {
        this.mContext = context;
        this.mPhoneLockFieldUtil = VivoPhoneLockUtils.getInstance(this.mContext);
        initFieldList();
        loadCountryinfo();
        setSetupWizardProp();
        loadRpDataBackup(0);
    }

    private void setSetupWizardProp() {
        byte[] value = getPhoneLockByte("setupWizardRequireNetwork", new byte[2]);
        if (value == null || value.length != 2) {
            return;
        }
        if (value[0] != 0 || value[1] != 0) {
            VLog.d(TAG, "setting setupwizard force_network prop");
            SystemProperties.set("sys.vtrust.setupwizard.force_network", "1");
        }
    }

    public int setPhoneLockFieldWithToken(String field, String value, String token) throws RemoteException, UnsupportedEncodingException {
        VLog.d(TAG, "set Phone Lock Field With Tok");
        checkPermission(CUSTOM_LOCK_PERMISSION);
        int rpRet = 1;
        byte[] bArr = new byte[0];
        try {
            String data = VTRUST + field + VivoWmsFoldUiUtil.COLON_SEPARATOR + value;
            byte[] decodeData = data.getBytes("utf-8");
            rpRet = this.mPhoneLockFieldUtil.setField(CUSTOMLOCK, token, decodeData);
        } catch (Exception e) {
            VLog.e(TAG, "Error:setPhoneLockFieldWithToken");
        }
        int backupRet = setRpDataBackupValue(field, value);
        if (rpRet == 0) {
            VLog.d(TAG, "setPhoneLockFieldWithToken: when field update,clear customlock cache");
            clearCustomlockCache();
        }
        return getWriteResult(rpRet, backupRet);
    }

    private int getWriteResult(int rpRet, int backupRet) {
        int ret = 0;
        if (rpRet != 0) {
            ret = 0 + 1;
        }
        if (backupRet != 0) {
            return ret + 2;
        }
        return ret;
    }

    public String getPhoneLockField(String field, String defaultValue) throws RemoteException {
        VLog.d(TAG, "get Phone Lock Field");
        checkSignature();
        try {
            byte[] retByte = readFromCustomlockCache(field);
            if (retByte != null) {
                return getStrFromByte(retByte);
            }
            return defaultValue;
        } catch (Exception e) {
            VLog.e(TAG, "Error:getPhoneLockField, e = " + e.getMessage());
            return getRpDataBackupValue(field, ERROR_CODE);
        }
    }

    public String getPhoneLockFieldForShow(String field, String defaultValue) throws RemoteException {
        char c;
        VLog.d(TAG, "get PhoneLock Field For Show");
        switch (field.hashCode()) {
            case 902347594:
                if (field.equals(COMMERCIAL)) {
                    c = 0;
                    break;
                }
            default:
                c = 65535;
                break;
        }
        switch (c) {
            case 0:
                if (isPhoneLockedEnable() != 1 && isSimLockedEnable() != 1) {
                    VLog.d(TAG, "get PhoneLock Field For Show, phone and sim none, return default value");
                    break;
                } else {
                    String commercial = getPhoneLockField(field, defaultValue);
                    if (DIGI_COMMERCIAL.equals(commercial)) {
                    }
                }
                break;
            default:
                VLog.d(TAG, "get PhoneLock Field For Show, not support field");
                break;
        }
        return defaultValue;
    }

    private byte[] getCustomlockCache() {
        try {
            sPhoneLockServiceCallNum++;
            VLog.i(TAG, "getCustomlockCache: callNum: " + sPhoneLockServiceCallNum);
            byte[] customlockCache = this.mCustomlockCache;
            if (customlockCache != null && customlockCache.length > 0) {
                VLog.d(TAG, "mCustomlockCache != null, return mCustomlockCache");
                return customlockCache;
            }
            synchronized (this.mFutureResultLock) {
                if (this.mFutureResult == null || this.mFutureResult.isDone()) {
                    this.mFutureResult = this.mExecutor.submit(new Callable() { // from class: com.vivo.services.phonelock.VivoPhoneLockService$$ExternalSyntheticLambda0
                        @Override // java.util.concurrent.Callable
                        public final Object call() {
                            return this.f$0.lambda$getCustomlockCache$0();
                        }
                    });
                }
            }
            int futureWaitTimeMilliseconds = SECUREBOOT_ENABLE ? 750 : 100;
            VLog.d(TAG, "getCustomlockCache wait on mExecutor for " + futureWaitTimeMilliseconds + "ms");
            return this.mFutureResult.get(futureWaitTimeMilliseconds, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            VLog.e(TAG, "getCustomlockCache: " + e);
            return this.mCustomlockCache;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ byte[] lambda$getCustomlockCache$0() throws Exception {
        synchronized (this.mCustomlockCacheLock) {
            byte[] cache = this.mCustomlockCache;
            if (cache != null && cache.length > 0) {
                VLog.d(TAG, "[mExecutor] mCustomlockCache != null, return mCustomlockCache");
                return cache;
            }
            long startTimeMillis = SystemClock.uptimeMillis();
            if (!SECUREBOOT_ENABLE && this.mLastCustomlockFailedTime > 0 && startTimeMillis - this.mLastCustomlockFailedTime < 45000) {
                VLog.d(TAG, "[mExecutor] getCustomlockCache don't retry. lastFailed: " + this.mLastCustomlockFailedTime + " now: " + startTimeMillis);
                return cache;
            }
            VLog.d(TAG, "[mExecutor] mCustomlockCache = null, need to getField.");
            int retryTimes = SECUREBOOT_ENABLE ? 3 : 1;
            for (int i = 0; i < retryTimes; i++) {
                if (cache != null) {
                    try {
                        if (cache.length != 0) {
                            break;
                        }
                    } catch (Exception e) {
                        VLog.e(TAG, "[mExecutor] " + e);
                    }
                }
                VLog.d(TAG, "[mExecutor] reading customlock #" + i);
                cache = this.mPhoneLockFieldUtil.getField(CUSTOMLOCK);
            }
            VLog.d(TAG, "[mExecutor] getCustomlockCache, length: " + (cache == null ? 0 : cache.length));
            if (cache == null || cache.length == 0) {
                this.mLastCustomlockFailedTime = SystemClock.uptimeMillis();
                VLog.d(TAG, "[mExecutor] reading customlock failed. FailedTime: " + this.mLastCustomlockFailedTime);
            }
            this.mCustomlockCache = cache;
            return cache;
        }
    }

    private void clearCustomlockCache() {
        synchronized (this.mCustomlockCacheLock) {
            VLog.d(TAG, "clearCustomlockCache, set mCustomlockCache = null");
            this.mCustomlockCache = null;
            this.mLastCustomlockFailedTime = -1L;
        }
    }

    private byte[] readFromCustomlockCache(String field) throws Exception {
        byte[] cache = getCustomlockCache();
        if (cache == null || cache.length == 0) {
            throw new RuntimeException("null customlock");
        }
        VLog.d(TAG, "readFromCustomlockCache, get " + field + " from mCustomlockCache");
        byte[] retByte = this.mPhoneLockFieldUtil.getFieldFromData(field, cache);
        return retByte;
    }

    private String getRpDataBackupValue(String key, String defaultValue) {
        VLog.d(TAG, "getRpDataBackupValue , start");
        checkRpBackupStatus();
        if (this.mRpData != null && this.mRpData.isContainKey(key)) {
            String value = this.mRpData.getValue(key, defaultValue);
            VLog.d(TAG, "getRpDataBackupValue , mRpData != null && mRpData.isContainKey(key), key = " + key + ", value = " + value);
            return value;
        }
        VLog.d(TAG, "getRpDataBackupValue , mRpData == null || !mRpData.isContainKey(key), key = " + key + ", return  defaultValue = " + defaultValue);
        return defaultValue;
    }

    private byte[] getRpDataBackupByte(String key, byte[] defaultByte) {
        VLog.d(TAG, "getRpDataBackupByte , start");
        checkRpBackupStatus();
        if (this.mRpData != null && this.mRpData.isContainKey(key)) {
            byte[] value = this.mRpData.getValue(key, defaultByte);
            VLog.d(TAG, "getRpDataBackupByte , key = " + key + ", return  defaultValue = " + Arrays.toString(value));
            return value;
        }
        VLog.d(TAG, "getRpDataBackupByte , mRpData == null || !mRpData.isContainKey(key), key = " + key + ", return  defaultValue = " + Arrays.toString(defaultByte));
        return defaultByte;
    }

    private void checkRpBackupStatus() {
        VLog.d(TAG, "checkRpBackupStatus , start");
        if (this.mRpData == null || this.mRpData.size() == 0) {
            VLog.d(TAG, "getRpDataBackupValue , mRpData == null || mRpData.size() == 0,  need load rp data");
            synchronized (this.mCustomlockBackupLock) {
                if (this.mRpData == null || this.mRpData.size() == 0) {
                    loadRpDataBackup(0);
                }
            }
        }
        VLog.d(TAG, "checkRpBackupStatus , end");
    }

    private int setRpDataBackupValue(String key, String value) {
        VLog.d(TAG, "VivoPhoneLockService setRpDataBackupValue");
        synchronized (this.mCustomlockBackupLock) {
            if (this.mRpData == null || this.mRpData.size() == 0) {
                VLog.d(TAG, "setRpDataBackupValue , mRpData == null || mRpData.size() == 0,  need load rp data");
                loadRpDataBackup(0);
            }
            if (this.mRpData != null && this.mRpData.isContainKey(key)) {
                VLog.d(TAG, "setRpDataBackupValue , need set " + key + ", value = " + value);
                if ("".equals(value)) {
                    value = "0";
                }
                this.mRpData.setValue(key, value);
                return saveRpDataBackup();
            }
            VLog.d(TAG, "setRpDataBackupValue , mRpData == null || !isContainKey " + key + ", return");
            return 0;
        }
    }

    private int setRpDataBackupByte(String key, byte[] value) {
        VLog.d(TAG, "VivoPhoneLockService setRpDataBackupByte");
        synchronized (this.mCustomlockBackupLock) {
            if (this.mRpData == null || this.mRpData.size() == 0) {
                VLog.d(TAG, "setRpDataBackupValue , mRpData == null || mRpData.size() == 0,  need load rp data");
                loadRpDataBackup(0);
            }
            if (this.mRpData != null && this.mRpData.isContainKey(key)) {
                if (PINKEY.equals(key)) {
                    VLog.d(TAG, "setRpDataBackupValue , mRpData need set " + key + ", value = 1");
                    this.mRpData.setValue(key, "1");
                } else {
                    VLog.d(TAG, "setRpDataBackupValue , mRpData need set " + key + ", value = " + Arrays.toString(value));
                    this.mRpData.setValue(key, value);
                }
                return saveRpDataBackup();
            }
            VLog.d(TAG, "setRpDataBackupByte , mRpData == null || !isContainKey " + key + ", return");
            return 0;
        }
    }

    public int setPhoneLockByteWithToken(String field, byte[] value, String token) throws RemoteException {
        VLog.d(TAG, "set Phone Lock Byte With Tok");
        checkPermission(CUSTOM_LOCK_PERMISSION);
        int rpRet = 1;
        try {
            byte[] fullValue = concat((VTRUST + field + VivoWmsFoldUiUtil.COLON_SEPARATOR).getBytes("utf-8"), value);
            rpRet = this.mPhoneLockFieldUtil.setField(CUSTOMLOCK, token, fullValue);
        } catch (Exception e) {
            VLog.e(TAG, "Error:setPhoneLockByteWithToken");
        }
        int backupRet = setRpDataBackupByte(field, value);
        if (rpRet == 0) {
            VLog.d(TAG, "setPhoneLockByteWithToken: when field update,clear customlock cache");
            clearCustomlockCache();
        }
        return getWriteResult(rpRet, backupRet);
    }

    private static byte[] concat(byte[] array1, byte[] array2) {
        byte[] result = new byte[array1.length + array2.length];
        System.arraycopy(array1, 0, result, 0, array1.length);
        System.arraycopy(array2, 0, result, array1.length, array2.length);
        return result;
    }

    public byte[] getPhoneLockByte(String field, byte[] defaultValue) {
        VLog.d(TAG, "get Phone Lock Byte");
        checkSignature();
        try {
            byte[] retByte = readFromCustomlockCache(field);
            return retByte != null ? retByte : defaultValue;
        } catch (Exception e) {
            VLog.e(TAG, "Error:getPhoneLockByte");
            VLog.d(TAG, "getPhoneLockByte: need set backup data, field byte = " + field);
            return getRpDataBackupByte(field, defaultValue);
        }
    }

    public int setPhoneLockEnable(String enable, String token) throws RemoteException {
        VLog.d(TAG, "setPhoneLockEnable");
        checkPermission(CUSTOM_LOCK_PERMISSION);
        try {
            int ret = setPhoneLockFieldWithToken(PHONE_LOCK_ENABLE, enable, token);
            return ret;
        } catch (Exception e) {
            VLog.e(TAG, "Error:setPhoneLockEnable");
            return -1;
        }
    }

    public int isPhoneLockedEnable() throws RemoteException {
        VLog.d(TAG, "isPhoneLockedEnable");
        checkSignature();
        if (!isOverseas) {
            VLog.d(TAG, "Phone Locked Enable Only Support Overseas Device");
            return 0;
        }
        VLog.d(TAG, "Overseas Device");
        String oldEnableStatus = SystemProperties.get(OLD_PHONE_LOCK_ENABLE_PROP, "0");
        if ("1".equals(oldEnableStatus)) {
            return 1;
        }
        try {
            String phoneLockEnable = getPhoneLockField(PHONE_LOCK_ENABLE, "0");
            if ("1".equals(phoneLockEnable)) {
                VLog.d(TAG, "isPhoneLockedEnable === 1");
                return 1;
            }
            VLog.d(TAG, "isPhoneLockedEnable === 0");
            return 0;
        } catch (Exception e) {
            VLog.e(TAG, "Error:read isPhoneLockEnable");
            return -1;
        }
    }

    public int isPhoneLocked() throws RemoteException {
        VLog.d(TAG, "isPhoneLocked");
        checkSignature();
        try {
            return getPhoneLockFlag();
        } catch (Exception e) {
            VLog.e(TAG, "Error:isPhoneLocked");
            return -1;
        }
    }

    public int setPhoneLockPwWithAuth(String password, String token) throws RemoteException {
        VLog.d(TAG, "setPhoneLockPwWithAuth");
        checkPermission(CUSTOM_LOCK_PERMISSION);
        int rpRet = -1;
        try {
            byte[] decodeData = Base64.decode(password, 11);
            rpRet = this.mPhoneLockFieldUtil.setFieldWithCipher(PHONE_LOCK_PW, token, decodeData);
        } catch (Exception e) {
            VLog.e(TAG, "Error:setPhoneLockPwWithAuth");
        }
        int backupRet = setRpDataBackupValue(PHONE_LOCK_PW, "1");
        return getWriteResult(rpRet, backupRet);
    }

    public int verifyPhoneLockPwWithAuth(String password, String token) throws RemoteException {
        boolean isUnlocked;
        VLog.d(TAG, "verifyPhoneLockPwWithAuth");
        checkPermission(CUSTOM_LOCK_PERMISSION);
        int rpRet = 1;
        int backupRet = 1;
        try {
            byte[] decodeData = Base64.decode(password, 11);
            rpRet = this.mPhoneLockFieldUtil.setFieldWithCipher(PHONE_LOCK_PW, token, decodeData);
            VLog.d(TAG, "verifyPhoneLockPwWithAuth, rpRet = " + rpRet);
        } catch (Exception e) {
            VLog.e(TAG, "Error:verifyPhoneLockPwWithAuth");
        }
        if (rpRet != 0) {
            try {
                isUnlocked = !this.mPhoneLockFieldUtil.hasSet(PHONE_LOCK_PW);
            } catch (Exception e2) {
                VLog.d(TAG, "verifyPhoneLockPwWithAuth, catch mPhoneLockFieldUtil.hasSet(PHONE_LOCK_PW) exception");
                isUnlocked = true;
            }
            if (isUnlocked) {
                VLog.d(TAG, "verifyPhoneLockPwWithAuth, is unlocked, clear phonelockpass backup");
                backupRet = setRpDataBackupValue(PHONE_LOCK_PW, "0");
            }
        } else {
            VLog.d(TAG, "verifyPhoneLockPwWithAuth, rpRet = VERIFY_SUCCESS, need clear phonelockpass backup");
            backupRet = setRpDataBackupValue(PHONE_LOCK_PW, "0");
        }
        return getWriteResult(rpRet, backupRet);
    }

    public int verifyPhoneLockPw(String password) throws RemoteException {
        VLog.d(TAG, "verifyPhoneLockPw");
        checkPermission(PHONE_LOCK_PERMISSION);
        try {
            int ret = this.mPhoneLockFieldUtil.setField(PHONE_LOCK_PW, password);
            if (ret == 0) {
                VLog.d(TAG, "verifyPhoneLockPw, success, update backup phonelockpw = 0");
                setRpDataBackupValue(PHONE_LOCK_PW, "0");
            }
            return ret;
        } catch (Exception e) {
            VLog.e(TAG, "Error:verifyPhoneLockPw");
            return -1;
        }
    }

    public int setSimLockedEnable(String enable, String token) throws RemoteException {
        checkPermission(CUSTOM_LOCK_PERMISSION);
        VLog.d(TAG, "setSimLockedEnable");
        try {
            int ret = setPhoneLockFieldWithToken(IS_SIM_LOCK_ENABLE, enable, token);
            return ret;
        } catch (Exception e) {
            VLog.e(TAG, "Error:setSimLockedEnable");
            return -1;
        }
    }

    public int isSimLockedEnable() throws RemoteException {
        VLog.d(TAG, "isSimLockedEnable");
        checkSignature();
        if (!isOverseas) {
            VLog.d(TAG, "Sim Locked Enable Only Support Overseas Device");
            return 0;
        }
        VLog.d(TAG, "Overseas Device");
        String oldSimLockStatus = SystemProperties.get(OLD_SIM_LOCK_ENABLE_PROP, "0");
        if ("1".equals(oldSimLockStatus)) {
            return 1;
        }
        try {
            String simLockEnable = getPhoneLockField(IS_SIM_LOCK_ENABLE, "0");
            return "1".equals(simLockEnable) ? 1 : 0;
        } catch (Exception e) {
            VLog.e(TAG, "Error:read isSimLockedEnable");
            return -1;
        }
    }

    public int isSimLocked() throws RemoteException {
        VLog.d(TAG, "isSimLocked");
        checkSignature();
        int hasSet = 1;
        if (isSimLockNeedPassword() != 1) {
            return 1;
        }
        boolean rpRet = false;
        try {
            rpRet = this.mPhoneLockFieldUtil.hasSet(SIM_PW);
        } catch (Exception e) {
            VLog.e(TAG, "Error:isSimLocked");
        }
        boolean backupRet = "1".equals(getRpDataBackupValue(SIM_PW, "0"));
        VLog.d(TAG, "isSimLocked, rpRet = " + rpRet + ", backupRet = " + backupRet);
        if (!rpRet && !backupRet) {
            hasSet = 0;
        }
        VLog.d(TAG, "isSimLocked, hasSet = " + hasSet);
        return hasSet;
    }

    public int setSimLockPwWithAuth(String hck, String token) throws RemoteException, UnsupportedEncodingException {
        VLog.d(TAG, "setSimLockPwWithAuth");
        if (!hck.contains("hck") && !hck.contains("gen")) {
            VLog.d(TAG, "setSimLockPwWithAuth, miss prefix, try verify sim lock");
            return cloudVerifySimLock(hck, token);
        }
        checkPermission(CUSTOM_LOCK_PERMISSION);
        int rpRet = 1;
        try {
            byte[] decodeData = hck.getBytes("utf-8");
            rpRet = this.mPhoneLockFieldUtil.setField(SIM_PW, token, decodeData);
        } catch (Exception e) {
            VLog.e(TAG, "pin toBytes occur error");
        }
        int backupRet = setRpDataBackupValue(SIM_PW, "1");
        return getWriteResult(rpRet, backupRet);
    }

    private int cloudVerifySimLock(String pin, String token) throws RemoteException, UnsupportedEncodingException {
        boolean isUnlocked;
        VLog.d(TAG, "cloudVerifySimLock");
        checkPermission(CUSTOM_LOCK_PERMISSION);
        int rpRet = 1;
        int backupRet = 1;
        try {
            byte[] decodeData = pin.getBytes("utf-8");
            rpRet = this.mPhoneLockFieldUtil.setField(SIM_PW, token, decodeData);
            VLog.d(TAG, "cloudVerifySimLock, rpRet = " + rpRet);
        } catch (Exception e) {
            VLog.e(TAG, "Error:cloudVerifySimLock");
        }
        if (rpRet == 0) {
            VLog.d(TAG, "cloudVerifySimLock, rpRet = VERIFY_SUCCESS, need clear simpass backup");
            backupRet = setRpDataBackupValue(SIM_PW, "0");
        } else {
            try {
                isUnlocked = !this.mPhoneLockFieldUtil.hasSet(SIM_PW);
            } catch (Exception e2) {
                VLog.d(TAG, "cloudVerifySimLock, catch mPhoneLockFieldUtil.hasSet(SIM_PW) exception");
                isUnlocked = true;
            }
            if (isUnlocked) {
                VLog.d(TAG, "cloudVerifySimLock, is unlocked, clear simpass backup");
                backupRet = setRpDataBackupValue(SIM_PW, "0");
            }
        }
        VLog.d(TAG, "cloudVerifySimLock, rpRet = " + rpRet + ", backupRet = " + backupRet);
        return getWriteResult(rpRet, backupRet);
    }

    public int verifySimLock(String pin) throws RemoteException {
        VLog.d(TAG, "verifySimLock");
        checkPermission(PHONE_LOCK_PERMISSION);
        try {
            int ret = this.mPhoneLockFieldUtil.setField(SIM_PW, pin);
            if (ret == 0) {
                VLog.d(TAG, "verifySimLock, success , need update backup simpw = 0");
                setRpDataBackupValue(SIM_PW, "0");
            }
            return ret;
        } catch (Exception e) {
            VLog.e(TAG, "Error:verifySimLock");
            return -1;
        }
    }

    public String getTokenForAuth(String key) throws RemoteException {
        VLog.d(TAG, "get tok for auth");
        checkPermission(PHONE_LOCK_PERMISSION);
        try {
            return this.mPhoneLockFieldUtil.getTokenForAuth(key);
        } catch (Exception e) {
            VLog.e(TAG, "Error:getTokenForAuth");
            return ERROR_CODE;
        }
    }

    public int isPhoneActivated() throws RemoteException {
        VLog.d(TAG, "isPhoneActivated");
        try {
            String ret = getPhoneLockField(IS_ACTIVE, "1");
            if ("1".equals(ret)) {
                return 1;
            }
            if ("2".equals(ret)) {
                return 2;
            }
            return 0;
        } catch (Exception e) {
            VLog.e(TAG, "Error:isPhoneActivated");
            return -1;
        }
    }

    public int setPhoneActivate(String isActivate, String token) throws RemoteException {
        VLog.d(TAG, "setPhoneActivate");
        checkPermission(CUSTOM_LOCK_PERMISSION);
        try {
            return setPhoneLockFieldWithToken(IS_ACTIVE, isActivate, token);
        } catch (Exception e) {
            VLog.e(TAG, "Error:setPhoneActivate");
            return -1;
        }
    }

    public String getCustomize() throws RemoteException {
        VLog.d(TAG, "getCustomize");
        return getFieldFromProp(OLD_CUSTOMIZE_PROP);
    }

    public String getCommercial() throws RemoteException {
        VLog.d(TAG, "getCommercial");
        String result = getPhoneLockField(COMMERCIAL, "");
        if (TextUtils.isEmpty(result)) {
            String vgcCommercial = getFieldFromProp(VGC_COMERCIAL_PROP);
            String oldCommercial = getFieldFromProp(OLD_COMERCIAL_PROP);
            return TextUtils.isEmpty(vgcCommercial) ? oldCommercial : vgcCommercial;
        }
        return result;
    }

    public int setCommercial(String value, String token) throws RemoteException {
        VLog.d(TAG, "setCommercial");
        checkPermission(CUSTOM_LOCK_PERMISSION);
        try {
            return setPhoneLockFieldWithToken(COMMERCIAL, value, token);
        } catch (Exception e) {
            VLog.e(TAG, "Error:setCommercial");
            return -1;
        }
    }

    public int isSimLockNeedPassword() throws RemoteException {
        VLog.d(TAG, "is Sim Lock Need PW");
        String result = getPhoneLockField(IS_SIM_LOCK_NEED_PW, "");
        if (TextUtils.isEmpty(result)) {
            String oldStatus = getFieldFromProp(OLD_IS_SIM_LOCK_NEED_PW);
            if ("0".equals(oldStatus)) {
                return 0;
            }
            return "1".equals(oldStatus) ? 1 : -1;
        }
        if ("0".equals(result)) {
            return 0;
        }
        return "1".equals(result) ? 1 : -1;
    }

    public int setSimLockNeedPassword(String isNeed, String token) throws RemoteException {
        VLog.d(TAG, "set Sim Lock Need PW");
        checkPermission(CUSTOM_LOCK_PERMISSION);
        try {
            return setPhoneLockFieldWithToken(IS_SIM_LOCK_NEED_PW, isNeed, token);
        } catch (Exception e) {
            VLog.e(TAG, "Error:setSimLockNeedPassword");
            return -1;
        }
    }

    private static void initFieldList() {
        fieldList = new ArrayList();
        fieldList.add(IS_ACTIVE);
        fieldList.add(PHONE_LOCK_PW);
        fieldList.add(SIM_PW);
        fieldList.add(TRY_UNLOCK_NUM);
        fieldList.add(IS_SIM_LOCK_NEED_PW);
        fieldList.add(PHONE_LOCK_ENABLE);
        fieldList.add(IS_SIM_LOCK_ENABLE);
        fieldList.add(COMMERCIAL);
        fieldList.add(MAX_LOCK_NUM);
        fieldList.add(IS_IN_FACTORY_MODE);
        fieldList.add(CUSTOMIZE);
    }

    private static boolean isContainedInFieldList(String key) {
        if (fieldList == null) {
            return false;
        }
        if (fieldList.contains(key)) {
            return true;
        }
        VLog.d(TAG, key + " is not Contained In FieldList");
        return false;
    }

    private String getStrFromByte(byte[] buffer) {
        if (buffer == null) {
            return null;
        }
        try {
            int length = buffer.length;
            int i = 0;
            while (true) {
                if (i >= buffer.length) {
                    break;
                }
                if (buffer[i] != 0) {
                    i++;
                } else {
                    length = i;
                    break;
                }
            }
            return new String(buffer, 0, length, "UTF-8");
        } catch (Exception e) {
            VLog.e(TAG, "Error:getStrFromByte");
            return null;
        }
    }

    private byte[] removeNullCharFromByte(byte[] buffer) {
        if (buffer == null) {
            return null;
        }
        int length = 0;
        int i = 0;
        while (true) {
            try {
                if (i >= buffer.length) {
                    break;
                }
                if (buffer[i] != 0) {
                    i++;
                } else {
                    length = i;
                    break;
                }
            } catch (Exception e) {
                VLog.e(TAG, "Error:removeNullCharFromByte");
                return null;
            }
        }
        return Arrays.copyOf(buffer, length);
    }

    private int getPhoneLockFlag() {
        VLog.d(TAG, "getPhoneLockFlag");
        boolean rpRet = false;
        try {
        } catch (Exception e) {
            VLog.e(TAG, "Error:getPhoneLockFlag");
        }
        if (isPhoneLockedEnable() == 1) {
            rpRet = this.mPhoneLockFieldUtil.hasSet(PHONE_LOCK_PW);
            boolean backupRet = "1".equals(getRpDataBackupValue(PHONE_LOCK_PW, "0"));
            VLog.d(TAG, "getPhoneLockFlag, rpRet = " + rpRet + ", backupRet = " + backupRet);
            int hasSet = (rpRet || backupRet) ? 1 : 0;
            return hasSet;
        }
        VLog.d(TAG, "getPhoneLockFlag , but isPhoneLockedEnable = UNLOCKED");
        return 0;
    }

    private String getFieldFromProp(String field) {
        return SystemProperties.get(field, "");
    }

    private void checkPermission(String permission) {
        this.mContext.enforceCallingOrSelfPermission(permission, "Must have " + permission + " permission.");
    }

    private void checkSignature() {
        int callingUid = Binder.getCallingUid();
        if (callingUid == 2000) {
            throw new SecurityException("Shell access is not allowed.");
        }
        if (this.mContext.getPackageManager().checkSignatures(callingUid, 1000) != 0) {
            throw new SecurityException("Must have system signature permission.");
        }
    }

    public byte[] getPhoneLockBuffer() throws RemoteException {
        VLog.d(TAG, "get Phone Lock buffer");
        checkSignature();
        try {
            byte[] value = getCustomlockCache();
            return value;
        } catch (Exception e) {
            VLog.e(TAG, "Error:getPhoneLockBuffer");
            return null;
        }
    }

    public String getPhoneLockFieldFromBuffer(byte[] buffer, String field) throws RemoteException {
        VLog.d(TAG, "getPhoneLockFieldFromBuffer");
        checkSignature();
        if (buffer == null || buffer.length == 0) {
            VLog.d(TAG, "getPhoneLockFieldFromBuffer,buffer is null");
            return null;
        }
        byte[] retByte = null;
        try {
            retByte = this.mPhoneLockFieldUtil.getFieldFromData(field, buffer);
        } catch (Exception e) {
            VLog.e(TAG, "Error:getPhoneLockFieldFromBuffer");
        }
        if (retByte == null) {
            return null;
        }
        return getStrFromByte(retByte);
    }

    public String getDeviceInfo(String field, String defaultValue) throws RemoteException {
        VLog.d(TAG, "get Device Info");
        checkSignature();
        if (field == null) {
            VLog.d(TAG, "get Device Info == null");
            return defaultValue;
        }
        String value = null;
        try {
            value = this.mPhoneLockFieldUtil.getInfo(field);
        } catch (Exception e) {
            VLog.e(TAG, "Error:getDeviceInfo");
        }
        if (TextUtils.isEmpty(value)) {
            return defaultValue;
        }
        return value;
    }

    public int setCommonFieldWithToken(String field, String value, String token) throws RemoteException, UnsupportedEncodingException {
        VLog.d(TAG, "set Common Field With Tok");
        if (CUSTOMLOCK.equals(field)) {
            checkPermission(CUSTOM_LOCK_PERMISSION);
        } else {
            checkPermission(PHONE_LOCK_PERMISSION);
        }
        byte[] bArr = new byte[0];
        try {
            byte[] decodeData = value.getBytes("utf-8");
            int ret = this.mPhoneLockFieldUtil.setField(field, token, decodeData);
            if (CUSTOMLOCK.equals(field) && ret == 0) {
                VLog.d(TAG, "setCommonFieldWithToken: when field update,clear customlock cache");
                clearCustomlockCache();
            }
            return ret;
        } catch (Exception e) {
            VLog.e(TAG, "Error:setCommonFieldWithToken");
            return -1;
        }
    }

    public String getCommonField(String field, String defaultValue) throws RemoteException {
        VLog.d(TAG, "get Common Field");
        checkSignature();
        try {
            String value = this.mPhoneLockFieldUtil.readField(field);
            return value;
        } catch (Exception e) {
            VLog.e(TAG, "Error:getCommonField");
            return ERROR_CODE;
        }
    }

    public int setCommonByteWithToken(String field, byte[] value, String token) throws RemoteException {
        VLog.d(TAG, "set Common Byte With Tok");
        if (CUSTOMLOCK.equals(field)) {
            checkPermission(CUSTOM_LOCK_PERMISSION);
        } else {
            checkPermission(PHONE_LOCK_PERMISSION);
        }
        try {
            int ret = this.mPhoneLockFieldUtil.setField(field, token, value);
            if (CUSTOMLOCK.equals(field) && ret == 0) {
                VLog.d(TAG, "setCommonByteWithToken: when field update,clear customlock cache");
                clearCustomlockCache();
            }
            return ret;
        } catch (Exception e) {
            VLog.e(TAG, "Error:setCommonByteWithToken");
            return -1;
        }
    }

    public String getFieldOperateError() {
        VLog.d(TAG, "get field operate error ");
        try {
            String value = this.mPhoneLockFieldUtil.getFieldOperateError();
            return value;
        } catch (Exception e) {
            VLog.e(TAG, "Error:getFieldOperateError");
            return null;
        }
    }

    public byte[] getCommonByte(String field, byte[] defaultValue) throws RemoteException {
        VLog.d(TAG, "get Common Byte");
        checkSignature();
        try {
            byte[] value = this.mPhoneLockFieldUtil.getField(field);
            return value;
        } catch (Exception e) {
            VLog.e(TAG, "Error:getCommonByte");
            return defaultValue;
        }
    }

    private boolean writeFile(String fileName, String content) {
        return writeFile(fileName, content, false);
    }

    private boolean writeFile(String fileName, String content, boolean append) {
        return writeFile(fileName, content, append, 100);
    }

    /* JADX WARN: Code restructure failed: missing block: B:26:0x007e, code lost:
    
        r6.close();
     */
    /* JADX WARN: Code restructure failed: missing block: B:28:0x0082, code lost:
    
        r0 = move-exception;
     */
    /* JADX WARN: Code restructure failed: missing block: B:29:0x0083, code lost:
    
        com.vivo.common.utils.VLog.e(com.vivo.services.phonelock.VivoPhoneLockService.TAG, "close file br exception:" + r0);
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean writeFile(java.lang.String r17, java.lang.String r18, boolean r19, int r20) throws java.lang.Exception {
        /*
            Method dump skipped, instructions count: 455
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.phonelock.VivoPhoneLockService.writeFile(java.lang.String, java.lang.String, boolean, int):boolean");
    }

    private void loadCountryinfo() {
        BufferedReader reader;
        String line;
        String tmp;
        String str;
        String str2;
        String line2;
        File infoFile = new File(COUNTRY_INFO_FILE);
        File backup = new File(COUNTRY_INFO_BACKUP);
        BufferedReader reader2 = null;
        BufferedReader br = null;
        synchronized (this.mLock) {
            try {
                if (!infoFile.exists()) {
                    if (backup.exists()) {
                        try {
                            try {
                                reader2 = new BufferedReader(new FileReader(backup));
                                line2 = reader2.readLine();
                            } finally {
                            }
                        } catch (Exception e) {
                            VLog.e(TAG, "update info exception:" + e);
                            if (reader2 != null) {
                                try {
                                    reader2.close();
                                } catch (Exception e2) {
                                    str = TAG;
                                    str2 = "close file reader exception:" + e2;
                                    VLog.e(str, str2);
                                    return;
                                }
                            }
                        }
                        if (line2 == null || line2.trim() == "") {
                            try {
                                reader2.close();
                            } catch (Exception e3) {
                                str = TAG;
                                str2 = "close file reader exception:" + e3;
                                VLog.e(str, str2);
                                return;
                            }
                            return;
                        }
                        String[] info = line2.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)[0].split("=");
                        tmp = info.length >= 2 ? info[1].trim() : null;
                        this.mCountryInfo = tmp;
                        writeFile(COUNTRY_INFO_FILE, line2);
                        try {
                            reader2.close();
                        } catch (Exception e4) {
                            VLog.e(TAG, "close file reader exception:" + e4);
                        }
                        return;
                    }
                    return;
                }
                try {
                    reader = new BufferedReader(new FileReader(infoFile));
                    line = reader.readLine();
                } catch (Exception e5) {
                    VLog.e(TAG, "load info exception:" + e5);
                    if (0 != 0) {
                        try {
                            reader2.close();
                        } catch (Exception e6) {
                            VLog.e(TAG, "close file exception:" + e6);
                        }
                    }
                    if (0 != 0) {
                        br.close();
                    }
                }
                if (line == null || line.trim() == "") {
                    try {
                        reader.close();
                    } catch (Exception e7) {
                        VLog.e(TAG, "close file exception:" + e7);
                    }
                    if (0 != 0) {
                        br.close();
                    }
                    return;
                }
                String[] info2 = line.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)[0].split("=");
                this.mCountryInfo = info2.length < 2 ? null : info2[1].trim();
                if (backup.exists()) {
                    br = new BufferedReader(new FileReader(backup));
                    String backupLine = reader.readLine();
                    if (backupLine != null && backupLine.trim() != "") {
                        String[] tmps = backupLine.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)[0].split("=");
                        tmp = tmps.length >= 2 ? tmps[1].trim() : null;
                        boolean infoIsValid = isValidCountryInfo(this.mCountryInfo);
                        boolean backupIsValid = isValidCountryInfo(tmp);
                        if (infoIsValid && !this.mCountryInfo.equals(tmp)) {
                            writeFile(COUNTRY_INFO_BACKUP, line);
                        } else if (!infoIsValid && backupIsValid) {
                            this.mCountryInfo = tmp;
                            writeFile(COUNTRY_INFO_FILE, backupLine);
                        }
                        try {
                            reader.close();
                        } catch (Exception e8) {
                            VLog.e(TAG, "close file exception:" + e8);
                        }
                        try {
                            br.close();
                        } catch (Exception e9) {
                        }
                        return;
                    }
                } else {
                    writeFile(COUNTRY_INFO_BACKUP, line);
                }
                try {
                    reader.close();
                } catch (Exception e10) {
                    VLog.e(TAG, "close file exception:" + e10);
                }
                if (br != null) {
                    try {
                        br.close();
                    } catch (Exception e11) {
                    }
                }
                return;
            } finally {
            }
        }
    }

    public String getCountryInfo() {
        String str;
        VLog.d(TAG, "get info");
        this.mContext.enforceCallingPermission(GET_COUNTRY_INFO_PERMISSION, "Must have com.vivo.permission.GET_COUNTRY_INFO permission.");
        synchronized (this.mLock) {
            str = this.mCountryInfo;
        }
        return str;
    }

    public boolean setCountryInfo(String info) {
        boolean ret;
        VLog.d(TAG, "set info: " + info);
        this.mContext.enforceCallingPermission(SET_COUNTRY_INFO_PERMISSION, "Must have com.vivo.permission.SET_COUNTRY_INFO permission.");
        synchronized (this.mLock) {
            String reason = null;
            String pkg = getCallerProcessName();
            if (!isWhitelistPackage(pkg)) {
                VLog.d(TAG, "pkg " + pkg + " is not in whitelist for info set");
                ret = false;
            } else if (!isValidCountryInfo(info)) {
                VLog.d(TAG, "info " + info + " is not a valid info");
                ret = false;
            } else {
                String infos = "code=" + info.substring(0, 2) + ",pkg=" + pkg;
                boolean zWriteFile = writeFile(COUNTRY_INFO_FILE, infos);
                ret = zWriteFile;
                if (!zWriteFile) {
                    VLog.d(TAG, "write info failed");
                    reason = "WRITE_FILE_FAIL";
                } else {
                    this.mCountryInfo = info.substring(0, 2);
                    boolean zWriteFile2 = writeFile(COUNTRY_INFO_BACKUP, infos);
                    ret = zWriteFile2;
                    if (!zWriteFile2) {
                        VLog.d(TAG, "write info backup failed");
                        reason = "WRITE_BACKUP_FAIL";
                    }
                }
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                String history = "pkg \"" + pkg + "\" set country info \"" + info + "\" + on " + sdf.format(new Date()) + (ret ? ": SUCCESS" : "FAIL");
                if (reason != null) {
                    history = ", reason:" + reason;
                }
                writeFile(COUNTRY_INFO_SET_HISTORY, history, true);
            }
        }
        return ret;
    }

    private boolean isValidCountryInfo(String info) {
        int len;
        if (info == null || (len = info.length()) < 2 || len > 10) {
            return false;
        }
        for (int i = 1; i >= 0; i--) {
            if (!Character.isLetter(info.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private boolean isWhitelistPackage(String pkg) {
        for (int i = 0; i < SET_COUNTRY_WHITELIST.length; i++) {
            if (SET_COUNTRY_WHITELIST[i].equals(pkg)) {
                return true;
            }
        }
        return false;
    }

    private String getCallerProcessName() {
        int pid = Binder.getCallingPid();
        ActivityManager activityManager = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        if (activityManager == null) {
            return "";
        }
        List<ActivityManager.RunningAppProcessInfo> list = activityManager.getRunningAppProcesses();
        for (ActivityManager.RunningAppProcessInfo info : list) {
            if (info.pid == pid) {
                String processName = info.processName;
                return processName;
            }
        }
        return "";
    }

    private int saveRpDataBackup() {
        VLog.d(TAG, "saveLockDataBackup, start, content = " + this.mRpData.getString());
        JournaledFile journal = getVivoJournaledFile(0);
        FileOutputStream stream = null;
        long token = Binder.clearCallingIdentity();
        try {
            try {
                stream = new FileOutputStream(journal.chooseForWrite(), false);
                XmlSerializer out = new FastXmlSerializer();
                out.setOutput(stream, StandardCharsets.UTF_8.name());
                out.startDocument(null, true);
                out.startTag(null, "policies");
                this.mRpData.writeToXml(out);
                out.endTag(null, "policies");
                out.endDocument();
                stream.flush();
                sync(stream);
                stream.close();
                journal.commit();
                VLog.d(TAG, "saveLockDataBackup, finally");
                Binder.restoreCallingIdentity(token);
                VLog.d(TAG, "saveLockDataBackup, end");
                return 0;
            } catch (Throwable th) {
                VLog.d(TAG, "saveLockDataBackup, finally");
                Binder.restoreCallingIdentity(token);
                throw th;
            }
        } catch (IOException e) {
            VLog.e(TAG, "failed writing file", e);
            if (stream != null) {
                try {
                    stream.close();
                } catch (IOException e2) {
                }
            }
            journal.rollback();
            this.mRpData = null;
            VLog.d(TAG, "saveLockDataBackup, rollback journal");
            VLog.d(TAG, "saveLockDataBackup, finally");
            Binder.restoreCallingIdentity(token);
            return -1;
        }
    }

    private void loadRpDataBackup(int userHandle) throws IOException {
        FileInputStream stream;
        XmlPullParser parser;
        String tag;
        VLog.d(TAG, "loadRpDataBackup, start");
        JournaledFile journal = getVivoJournaledFile(userHandle);
        FileInputStream stream2 = null;
        File file = journal.chooseForRead();
        if (this.mRpData == null) {
            this.mRpData = new RpData();
        }
        try {
            try {
                try {
                    try {
                        stream = new FileInputStream(file);
                        parser = Xml.newPullParser();
                        parser.setInput(stream, StandardCharsets.UTF_8.name());
                        while (true) {
                            int type = parser.next();
                            if (type == 1 || type == 2) {
                                break;
                            } else {
                                VLog.d(TAG, "loadRpDataBackup, try order check tag 1 , type = " + type);
                            }
                        }
                        tag = parser.getName();
                    } catch (Throwable th) {
                        if (0 != 0) {
                            try {
                                stream2.close();
                            } catch (IOException e) {
                            }
                        }
                        throw th;
                    }
                } catch (IOException | IndexOutOfBoundsException | NullPointerException | NumberFormatException | XmlPullParserException e2) {
                    VLog.e(TAG, "loadRpDataBackup, failed parsing " + file, e2);
                    if (0 != 0) {
                        stream2.close();
                    }
                }
            } catch (IOException e3) {
            }
        } catch (FileNotFoundException e4) {
            VLog.e(TAG, "loadRpDataBackup, file not found " + file);
            if (0 != 0) {
                stream2.close();
            }
        }
        if (!"policies".equals(tag)) {
            throw new XmlPullParserException("Settings do not start with policies tag: found " + tag);
        }
        parser.next();
        int outerDepth = parser.getDepth();
        while (true) {
            int type2 = parser.next();
            if (type2 == 1 || (type2 == 3 && parser.getDepth() <= outerDepth)) {
                break;
            }
            parser.getName();
            if (type2 != 3 && type2 != 4) {
                try {
                    this.mRpData.readFromXml(parser);
                } catch (RuntimeException e5) {
                    VLog.e(TAG, "Failed loading data failed ", e5);
                }
            }
        }
        stream.close();
        VLog.d(TAG, "loadRpDataBackup, end, result = " + this.mRpData.getString());
    }

    private static boolean sync(FileOutputStream stream) throws SyncFailedException {
        if (stream != null) {
            try {
                stream.getFD().sync();
                return true;
            } catch (IOException e) {
                return false;
            }
        }
        return true;
    }

    private static class RpData {
        private ArrayMap<String, String> stringPolicyMap = new ArrayMap<>();
        private Set<String> allowField = new HashSet();

        public RpData() {
            initAllowField();
        }

        public void initAllowField() {
            this.allowField.add(VivoPhoneLockService.PINKEY);
            this.allowField.add(VivoPhoneLockService.PHONE_LOCK_PW);
            this.allowField.add(VivoPhoneLockService.SIM_PW);
            this.allowField.add("timeReference");
            this.allowField.add("lockTime");
            this.allowField.add("pinCounter");
            this.allowField.add("lockTimeDelayPeriod");
            this.allowField.add("setupWizardRequireNetwork");
            this.allowField.add(VivoPhoneLockService.IS_ACTIVE);
            this.allowField.add(VivoPhoneLockService.PHONE_LOCK_ENABLE);
            this.allowField.add(VivoPhoneLockService.IS_SIM_LOCK_ENABLE);
            this.allowField.add(VivoPhoneLockService.IS_SIM_LOCK_NEED_PW);
            this.allowField.add(VivoPhoneLockService.TRY_UNLOCK_NUM);
            this.allowField.add(VivoPhoneLockService.MAX_LOCK_NUM);
            this.allowField.add(VivoPhoneLockService.COMMERCIAL);
            this.allowField.add("antiFlashLevel");
            this.allowField.add(VivoPhoneLockService.RAW);
        }

        public void clear() {
            VLog.d(VivoPhoneLockService.TAG, "RpData, init stringPolicyMap");
            for (int i = 0; i < this.stringPolicyMap.size(); i++) {
                String key = this.stringPolicyMap.keyAt(i);
                this.stringPolicyMap.put(key, "0");
            }
        }

        int size() {
            VLog.d(VivoPhoneLockService.TAG, "RpData, get size  result = " + this.stringPolicyMap.size());
            return this.stringPolicyMap.size();
        }

        String getString() {
            StringBuilder res = new StringBuilder();
            for (int i = 0; i < this.stringPolicyMap.size(); i++) {
                String key = this.stringPolicyMap.keyAt(i);
                String value = this.stringPolicyMap.valueAt(i);
                res.append(key).append(" = " + value).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
            return res.toString();
        }

        boolean isContainKey(String key) {
            return this.allowField.contains(key);
        }

        String getValue(String key, String defaultValue) {
            if (this.stringPolicyMap.containsKey(key)) {
                String value = this.stringPolicyMap.get(key);
                return value;
            }
            return defaultValue;
        }

        byte[] getValue(String key, byte[] defaultByte) {
            if (this.stringPolicyMap.containsKey(key)) {
                String value = this.stringPolicyMap.get(key);
                return VivoPhoneLockService.stringToByteArray(value, defaultByte.length);
            }
            return defaultByte;
        }

        void setValue(String key, String value) {
            this.stringPolicyMap.put(key, value);
        }

        void setValue(String key, byte[] value) {
            if (VivoPhoneLockService.RAW.equals(key)) {
                clear();
            } else {
                String strValue = VivoPhoneLockService.byteArrayToString(value);
                this.stringPolicyMap.put(key, strValue);
            }
        }

        void writeToXml(XmlSerializer out) throws IllegalStateException, IOException, IllegalArgumentException {
            VLog.d(VivoPhoneLockService.TAG, "RpData, writeToXml content");
            if (!this.stringPolicyMap.isEmpty()) {
                for (Map.Entry<String, String> entry : this.stringPolicyMap.entrySet()) {
                    out.startTag(null, entry.getKey());
                    out.text(entry.getValue());
                    out.endTag(null, entry.getKey());
                }
            }
        }

        void readFromXml(XmlPullParser parser) throws XmlPullParserException, IOException {
            VLog.d(VivoPhoneLockService.TAG, "RpData, readFromXml content");
            parser.getDepth();
            String tag = parser.getName();
            if (this.allowField.contains(tag)) {
                parser.next();
                this.stringPolicyMap.put(tag, parser.getText());
            }
        }
    }

    public static String byteArrayToString(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(((int) b) + VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        }
        return sb.toString();
    }

    public static byte[] stringToByteArray(String str, int length) {
        String[] strArray = str.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        byte[] value = new byte[length];
        for (int i = 0; i < strArray.length; i++) {
            try {
                value[i] = Byte.parseByte(strArray[i]);
            } catch (Exception e) {
                VLog.d(TAG, "getRpdataBackupByte Byte.parseByte(strArray[i]) error, i = " + i + ", array" + strArray[i]);
            }
        }
        return value;
    }

    private JournaledFile getVivoJournaledFile(int userId) {
        String base = new File(getVivoPolicyFileDirectory(userId), "vtrust_policies.xml").getAbsolutePath();
        return new JournaledFile(new File(base), new File(base + ".tmp"));
    }

    private File getVivoPolicyFileDirectory(int userId) {
        if (userId == 0) {
            return new File("/data/system/");
        }
        return Environment.getUserSystemDirectory(userId);
    }
}
