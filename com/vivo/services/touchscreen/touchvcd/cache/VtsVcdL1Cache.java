package com.vivo.services.touchscreen.touchvcd.cache;

import android.os.SystemProperties;
import android.util.Pools;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import java.lang.reflect.Array;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HashMap;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;

/* loaded from: classes.dex */
public class VtsVcdL1Cache {
    public static final int MAX_DIFF_DATA = 8192;
    public static final int MAX_REJECTION_EVENT = 17;
    public static final int MAX_RESET_INFO = 8;
    public static final int MAX_SCENE = 8;
    public static final int VTS_DIFF_DATA_FRAME_DATA = 187;
    public static final int VTS_DIFF_DATA_FRAME_END = 204;
    public static final int VTS_DIFF_DATA_FRAME_HEAD = 170;
    public static final int VTS_DIFF_DATA_FRAME_NONE = 0;
    public static final int VTS_MAP_CHIPONE = 10;
    public static final int VTS_MAP_CYPRESS = 5;
    public static final int VTS_MAP_FOCAL = 3;
    public static final int VTS_MAP_GOODIX = 4;
    public static final int VTS_MAP_HIMAX = 9;
    public static final int VTS_MAP_ILI = 8;
    public static final int VTS_MAP_INVALID = 0;
    public static final int VTS_MAP_NT = 6;
    public static final int VTS_MAP_OVT = 11;
    public static final int VTS_MAP_SEC = 7;
    public static final int VTS_MAP_ST = 1;
    public static final int VTS_MAP_SYNA = 2;
    private int mAbnormalChannel;
    private int mAbnormalCommu;
    private int mAbnormalReset;
    private int mCacheEvent;
    private boolean mDiffJitterState;
    private byte[] mDiffdata;
    private byte[] mDiffstatedata;
    private boolean mDiscreenInterferenceState;
    private boolean mElectricityState;
    private int mFingers_10028;
    private AbsVtsVcdFwParam mFwParam;
    private int mFwUpdAbn;
    private long mFwVer;
    private int mIcType;
    private long mKt;
    private long mKtBottom;
    private long mKtInputSync;
    private long mKtThpEnd;
    private long mKtVendorThp;
    private long mKtVtsThp;
    private long mKtWakeThp;
    private long mLcmId;
    private byte[] mLgmData;
    private int mMoveLatency;
    private byte mNum;
    private byte mScreenCount;
    private int mScreenType;
    private byte mStateId;
    private byte mStateVal;
    private byte[] mThpDataTypeError;
    private byte[] mThpNormalData;
    private byte[] mVendorCfgtData;
    private byte[] mWaterDiffdata;
    private static String TAG = "VtsVcdL1Cache";
    private static final boolean DEBUG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final Pools.SynchronizedPool<VtsVcdL1Cache> sPool = new Pools.SynchronizedPool<>(20);
    private int[] mX = {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1};
    private int[] mY = {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1};
    private int[] mWx = {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1};
    private int[] mWy = {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1};
    private int[] mId = {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1};
    private int[] mState = {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1};
    private int[] mTouchType = {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1};
    private byte[] mWorkState = new byte[8];
    private int[][] mRjData = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, 17, 8);
    private int[] mResetInfo = new int[8];
    public HashMap<String, String> mVcodeParams = new HashMap<>();
    private int mDiffdataTotalLen = 0;
    private int mDiffdataTotalPackages = 0;
    private int mDiffdataCrc = 0;
    private int mDiffdataCount = 0;
    private int is_enter_water_mode = 0;
    private int game_battle = 0;
    private long interval_time = 0;
    private int mDiffstatedataTotalLen = 0;
    private int mDiffstatedataTotalPackages = 0;
    private int mDiffstatedataCrc = 0;
    private int mDiffstatedataCount = 0;
    private int mVendorCfgtDataLen = 0;
    private int mVendorCfgtDataPkgNum = 0;
    private int mVendorCfgtDataCrc = 0;
    private int mVendorCfgtDataCount = 0;
    private int mLgmDataLen = 0;
    private int mLgmDataPkgNum = 0;
    private int mLgmDataCrc = 0;
    private int mLgmDataCount = 0;
    private long mLgmDataFrameCount = 0;
    private long mLgmDataFrameState = 0;
    private long mLgmDataFristFrameTime = 0;
    private int mThpNormalDataLen = 0;
    private int mThpNormalDataPkgNum = 0;
    private int mThpNormalDataCrc = 0;
    private int mThpNormalDataCount = 0;
    private int mThpDataTypeErrorLen = 0;
    private int mThpDataTypeErrorPkgNum = 0;
    private int mThpDataTypeErrorCrc = 0;
    private int mThpDataTypeErrorCount = 0;

    private VtsVcdL1Cache() {
    }

    public static VtsVcdL1Cache obtain() {
        VtsVcdL1Cache cache = (VtsVcdL1Cache) sPool.acquire();
        return cache != null ? cache : new VtsVcdL1Cache();
    }

    public void recycle() {
        clear();
        sPool.release(this);
    }

    public void clear() {
        Arrays.fill(this.mX, -1);
        Arrays.fill(this.mY, -1);
        Arrays.fill(this.mWx, -1);
        Arrays.fill(this.mWy, -1);
        Arrays.fill(this.mId, -1);
        Arrays.fill(this.mState, -1);
        Arrays.fill(this.mTouchType, -1);
        this.mNum = (byte) 0;
        this.mKt = 0L;
        this.mKtBottom = 0L;
        this.mKtWakeThp = 0L;
        this.mKtVendorThp = 0L;
        this.mKtVtsThp = 0L;
        this.mKtThpEnd = 0L;
        this.mKtInputSync = 0L;
        if (this.mFwParam != null) {
            this.mFwParam.clear();
            this.mFwParam.recycle();
            this.mFwParam = null;
        }
        this.mDiscreenInterferenceState = false;
        this.mDiffJitterState = false;
        this.mElectricityState = false;
        this.mVcodeParams.clear();
        this.mCacheEvent = 0;
    }

    public AbsVtsVcdFwParam getVendorFwParam(int key) {
        switch (key) {
            case 1:
                return VtsVcdStFwParam.obtain();
            case 2:
                return VtsVcdSynaFwParam.obtain();
            case 3:
            default:
                return VtsVcdDefaultFwParam.obtain();
            case 4:
                return VtsVcdGoodixFwParam.obtain();
        }
    }

    public void initialize(VtsVcdL1Cache cache) {
        this.mIcType = cache.mIcType;
        this.mScreenType = cache.mScreenType;
        this.mLcmId = cache.mLcmId;
        this.mFwVer = cache.mFwVer;
        this.mVcodeParams.putAll(cache.getVcodeParams());
        for (int i = 0; i < 10; i++) {
            this.mX[i] = cache.mX[i];
            this.mY[i] = cache.mY[i];
            this.mWx[i] = cache.mWx[i];
            this.mWy[i] = cache.mWy[i];
            this.mId[i] = cache.mId[i];
            this.mState[i] = cache.mState[i];
            this.mTouchType[i] = cache.mTouchType[i];
        }
        this.mNum = cache.mNum;
        this.mKt = cache.mKt;
        this.mKtBottom = cache.mKtBottom;
        this.mKtWakeThp = cache.mKtWakeThp;
        this.mKtVendorThp = cache.mKtVendorThp;
        this.mKtVtsThp = cache.mKtVtsThp;
        this.mKtThpEnd = cache.mKtThpEnd;
        this.mKtInputSync = cache.mKtInputSync;
        initializeFwParam(cache);
        for (int i2 = 0; i2 < 17; i2++) {
            for (int j = 0; j < 8; j++) {
                this.mRjData[i2][j] = cache.mRjData[i2][j];
            }
        }
        int i3 = cache.mMoveLatency;
        this.mMoveLatency = i3;
        this.mFingers_10028 = cache.mFingers_10028;
        this.mDiscreenInterferenceState = cache.mDiscreenInterferenceState;
        this.mDiffJitterState = cache.mDiffJitterState;
        this.mElectricityState = cache.mElectricityState;
        if (cache.mCacheEvent == 3007) {
            this.mCacheEvent = cache.mCacheEvent;
            if (cache.mDiffdata != null) {
                this.mDiffdata = new byte[8192];
                for (int i4 = 0; i4 < cache.mDiffdata.length; i4++) {
                    this.mDiffdata[i4] = cache.mDiffdata[i4];
                }
            }
            int i5 = cache.mDiffdataTotalLen;
            this.mDiffdataTotalLen = i5;
            this.mDiffdataTotalPackages = cache.mDiffdataTotalPackages;
            this.mDiffdataCrc = cache.mDiffdataCrc;
            this.mDiffdataCount = cache.mDiffdataCount;
        }
        if (cache.mCacheEvent == 3008) {
            this.mCacheEvent = cache.mCacheEvent;
            if (cache.mDiffstatedata != null) {
                this.mDiffstatedata = new byte[8192];
                for (int i6 = 0; i6 < cache.mDiffstatedata.length; i6++) {
                    this.mDiffstatedata[i6] = cache.mDiffstatedata[i6];
                }
            }
            for (int i7 = 0; i7 < 8; i7++) {
                if (this.mDiffstatedata[i7 + 2] < 0) {
                    byte[] bArr = this.mDiffstatedata;
                    int i8 = i7 + 2;
                    bArr[i8] = (byte) (bArr[i8] + 256);
                }
                this.interval_time |= (this.mDiffstatedata[i7 + 2] & UnsignedBytes.MAX_VALUE) << (i7 * 8);
            }
            VLogi("interval_time:" + this.interval_time);
            VLogi("mDiffstatedata[10]:" + ((int) this.mDiffstatedata[10]));
            VLogi("mDiffstatedata[11]:" + ((int) this.mDiffstatedata[11]));
            this.is_enter_water_mode = this.mDiffstatedata[10];
            this.game_battle = this.mDiffstatedata[11];
            this.mDiffstatedataTotalLen = cache.mDiffstatedataTotalLen;
            this.mDiffstatedataTotalPackages = cache.mDiffstatedataTotalPackages;
            this.mDiffstatedataCrc = cache.mDiffstatedataCrc;
            this.mDiffstatedataCount = cache.mDiffstatedataCount;
        }
        if (cache.mCacheEvent == 3009) {
            this.mCacheEvent = cache.mCacheEvent;
            if (cache.mVendorCfgtData != null && cache.mVendorCfgtDataLen > 0) {
                this.mVendorCfgtDataLen = cache.mVendorCfgtDataLen;
                this.mVendorCfgtData = new byte[this.mVendorCfgtDataLen];
                for (int i9 = 0; i9 < this.mVendorCfgtDataLen; i9++) {
                    this.mVendorCfgtData[i9] = cache.mVendorCfgtData[i9];
                }
            }
            VLogi("init mVendorCfgtDataLen:" + this.mVendorCfgtDataLen);
        }
        if (cache.mCacheEvent == 3010) {
            this.mCacheEvent = cache.mCacheEvent;
            if (cache.mLgmData != null && cache.mLgmDataLen > 0) {
                this.mLgmDataLen = cache.mLgmDataLen;
                this.mLgmData = new byte[8192];
                for (int i10 = 0; i10 < cache.mLgmData.length; i10++) {
                    this.mLgmData[i10] = cache.mLgmData[i10];
                }
                VLogi("init LGM_DATA:" + this.mLgmDataLen);
            }
            VLogi("mLgmData[0]:" + ((int) this.mLgmData[0]));
            VLogi("mLgmData[1]:" + ((int) this.mLgmData[1]));
            VLogi("mLgmData[2]:" + ((int) this.mLgmData[2]));
            VLogi("mLgmData[3]:" + ((int) this.mLgmData[3]));
            this.mLgmDataFrameState = ((this.mLgmData[1] & 255) << 8) | (255 & this.mLgmData[0]);
            for (int i11 = 0; i11 < 8; i11++) {
                if (this.mLgmData[i11 + 2] < 0) {
                    byte[] bArr2 = this.mLgmData;
                    int i12 = i11 + 2;
                    bArr2[i12] = (byte) (bArr2[i12] + 256);
                }
                this.mLgmDataFrameCount |= (this.mLgmData[i11 + 2] & UnsignedBytes.MAX_VALUE) << (i11 * 8);
            }
            for (int i13 = 0; i13 < 8; i13++) {
                if (this.mLgmData[i13 + 10] < 0) {
                    byte[] bArr3 = this.mLgmData;
                    int i14 = i13 + 10;
                    bArr3[i14] = (byte) (bArr3[i14] + 256);
                }
                this.mLgmDataFristFrameTime |= (this.mLgmData[i13 + 10] & UnsignedBytes.MAX_VALUE) << (i13 * 8);
            }
            VLogi("mLgmDataFrameState:" + this.mLgmDataFrameState);
            VLogi("mLgmDataFrameCount:" + this.mLgmDataFrameCount);
            VLogi("mLgmDataFristFrameTime:" + this.mLgmDataFristFrameTime);
        }
        if (cache.mCacheEvent == 3012) {
            this.mCacheEvent = cache.mCacheEvent;
            if (cache.mThpNormalData != null && cache.mThpNormalDataLen > 0) {
                this.mThpNormalDataLen = cache.mThpNormalDataLen;
                this.mThpNormalData = new byte[this.mThpNormalDataLen];
                for (int i15 = 0; i15 < this.mThpNormalDataLen; i15++) {
                    this.mThpNormalData[i15] = cache.mThpNormalData[i15];
                }
            }
            VLogi("init mThpNormalDataLen:" + this.mThpNormalDataLen);
        }
        if (cache.mCacheEvent == 3013) {
            this.mCacheEvent = cache.mCacheEvent;
            if (cache.mThpDataTypeError != null && cache.mThpDataTypeErrorLen > 0) {
                this.mThpDataTypeErrorLen = cache.mThpDataTypeErrorLen;
                this.mThpDataTypeError = new byte[this.mThpDataTypeErrorLen];
                for (int i16 = 0; i16 < this.mThpDataTypeErrorLen; i16++) {
                    this.mThpDataTypeError[i16] = cache.mThpDataTypeError[i16];
                }
            }
            VLogi("init mThpDataTypeErrorLen:" + this.mThpDataTypeErrorLen);
        }
    }

    public void initializeFwParam(VtsVcdL1Cache cache) {
        this.mFwParam = getVendorFwParam(this.mIcType);
        if (this.mFwParam != null && cache.mFwParam != null) {
            this.mFwParam.initialize(cache.mFwParam);
        }
    }

    public void fillPointFrame(ByteBuffer response) {
        for (int i = 0; i < 10; i++) {
            this.mX[i] = response.getInt();
            this.mY[i] = response.getInt();
            this.mWx[i] = response.getInt();
            this.mWy[i] = response.getInt();
            this.mId[i] = response.getInt();
            this.mState[i] = response.getInt();
            this.mTouchType[i] = response.getInt();
        }
        fillFwParam(response);
        this.mNum = response.get();
        this.mKt = response.getLong();
        this.mKtBottom = response.getLong();
        this.mKtWakeThp = response.getLong();
        this.mKtVendorThp = response.getLong();
        this.mKtVtsThp = response.getLong();
        this.mKtThpEnd = response.getLong();
        this.mKtInputSync = response.getLong();
    }

    public void fillFwParam(ByteBuffer response) {
        this.mFwParam = getVendorFwParam(this.mIcType);
        if (this.mFwParam != null) {
            this.mFwParam.fillFwParam(response);
        }
    }

    public void fill_k322_10028_Data(ByteBuffer response) {
        this.mMoveLatency = response.getInt();
        this.mFingers_10028 = response.getChar();
    }

    public void fillAggregateData(ByteBuffer response) {
        for (int i = 0; i < 17; i++) {
            for (int j = 0; j < 8; j++) {
                this.mRjData[i][j] = response.getInt();
            }
        }
    }

    public void fillResetInfo(ByteBuffer response) {
        int len = response.getShort();
        if (len > 8) {
            len = 8;
        }
        for (int i = 0; i < len; i++) {
            this.mResetInfo[i] = response.get() & UnsignedBytes.MAX_VALUE;
        }
    }

    public void fillVcodeParams(String response) {
        this.mVcodeParams.clear();
        String[] res = response.split("&");
        if (res.length <= 0) {
            return;
        }
        for (String string : res) {
            String[] info = string.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
            if (info.length != 2) {
                VLogi("err response");
                return;
            } else {
                VLogd("key:" + info[0] + " value:" + info[1]);
                this.mVcodeParams.put(info[0], info[1]);
            }
        }
    }

    public HashMap<String, String> getVcodeParams() {
        return this.mVcodeParams;
    }

    public void fillDiscreenInterferenceInfo(ByteBuffer response) {
        int i = response.get() & UnsignedBytes.MAX_VALUE;
        this.mDiscreenInterferenceState = true;
    }

    public boolean getDiscreenInterferenceState() {
        return this.mDiscreenInterferenceState;
    }

    public void fillDiffJitterInfo(ByteBuffer response) {
        int i = response.get() & UnsignedBytes.MAX_VALUE;
        this.mDiffJitterState = true;
    }

    public boolean getDiffJitterState() {
        return this.mDiffJitterState;
    }

    public void fillElectricityInfo(ByteBuffer response) {
        int i = response.get() & UnsignedBytes.MAX_VALUE;
        this.mElectricityState = true;
    }

    public boolean getElectricityState() {
        return this.mElectricityState;
    }

    public int fillDiffdata(int event, ByteBuffer response) {
        int head = response.get() & UnsignedBytes.MAX_VALUE;
        this.mCacheEvent = event;
        if (head == 170) {
            this.mDiffdataTotalLen = response.getShort();
            this.mDiffdataTotalPackages = response.getShort();
            this.mDiffdataCrc = response.getShort();
            this.mDiffdataCount = 0;
            this.mDiffdata = new byte[8192];
        } else if (head == 187) {
            response.getShort();
            int len = response.getShort();
            for (int i = 0; i < len; i++) {
                if (this.mDiffdataCount < this.mDiffdataTotalLen) {
                    byte[] bArr = this.mDiffdata;
                    int i2 = this.mDiffdataCount;
                    this.mDiffdataCount = i2 + 1;
                    bArr[i2] = response.get();
                }
            }
        } else if (head == 204) {
            this.mDiffdataCrc = response.getShort();
        }
        return head;
    }

    public byte[] getDiffdata() {
        return this.mDiffdata;
    }

    public void diffDataClear() {
        this.mCacheEvent = 0;
        this.mDiffdataTotalLen = 0;
        this.mDiffdataTotalPackages = 0;
        this.mDiffdataCrc = 0;
        this.mDiffdataCount = 0;
        this.mDiffdata = null;
    }

    public int[] getResetInfo() {
        return this.mResetInfo;
    }

    public int fillWaterDiffStateData(int event, ByteBuffer response) {
        int head = response.get() & UnsignedBytes.MAX_VALUE;
        this.mCacheEvent = event;
        if (head == 170) {
            this.mDiffstatedataTotalLen = response.getShort();
            this.mDiffstatedataTotalPackages = response.getShort();
            this.mDiffstatedataCrc = response.getShort();
            this.mDiffstatedataCount = 0;
            this.mDiffstatedata = new byte[8192];
        } else if (head == 187) {
            response.getShort();
            int len = response.getShort();
            for (int i = 0; i < len; i++) {
                if (this.mDiffstatedataCount < this.mDiffstatedataTotalLen) {
                    byte[] bArr = this.mDiffstatedata;
                    int i2 = this.mDiffstatedataCount;
                    this.mDiffstatedataCount = i2 + 1;
                    bArr[i2] = response.get();
                }
            }
        } else if (head == 204) {
            this.mDiffstatedataCrc = response.getShort();
        }
        return head;
    }

    public byte[] getWaterDiffData() {
        byte[] newData = new byte[this.mDiffstatedataCount - 12];
        for (int i = 0; i < this.mDiffstatedataCount - 12; i++) {
            newData[i] = this.mDiffstatedata[i + 12];
        }
        return newData;
    }

    public void diffWaterDataStateClear() {
        this.mCacheEvent = 0;
        this.mDiffstatedataTotalLen = 0;
        this.mDiffstatedataTotalPackages = 0;
        this.mDiffstatedataCrc = 0;
        this.mDiffstatedataCount = 0;
        this.mDiffdata = null;
    }

    public int fillVendorCfgtData(int event, ByteBuffer response) {
        int head = response.get() & UnsignedBytes.MAX_VALUE;
        this.mCacheEvent = event;
        if (head == 170) {
            this.mVendorCfgtDataLen = response.getShort() & 65535;
            this.mVendorCfgtDataPkgNum = response.getShort() & 65535;
            this.mVendorCfgtDataCrc = response.getShort();
            this.mVendorCfgtData = new byte[this.mVendorCfgtDataLen];
            this.mVendorCfgtDataCount = 0;
        } else if (head == 187) {
            int index = response.getShort() & 65535;
            int len = response.getShort() & 65535;
            for (int i = 0; i < len; i++) {
                if (this.mVendorCfgtDataCount < this.mVendorCfgtDataLen) {
                    this.mVendorCfgtData[this.mVendorCfgtDataCount] = response.get();
                    this.mVendorCfgtDataCount++;
                }
            }
        } else if (head == 204) {
            this.mVendorCfgtDataCrc = response.getShort();
        }
        return head;
    }

    public int fillLgmData(int event, ByteBuffer response) {
        int head = response.get() & UnsignedBytes.MAX_VALUE;
        this.mCacheEvent = event;
        if (head == 170) {
            this.mLgmDataLen = response.getShort();
            this.mLgmDataPkgNum = response.getShort();
            this.mLgmDataCrc = response.getShort();
            this.mLgmDataCount = 0;
            this.mLgmData = new byte[8192];
        } else if (head == 187) {
            response.getShort();
            int len = response.getShort();
            for (int i = 0; i < len; i++) {
                if (this.mLgmDataCount < this.mLgmDataLen) {
                    byte[] bArr = this.mLgmData;
                    int i2 = this.mLgmDataCount;
                    this.mLgmDataCount = i2 + 1;
                    bArr[i2] = response.get();
                }
            }
        } else if (head == 204) {
            this.mLgmDataCrc = response.getShort();
        }
        return head;
    }

    public void lgmDataClear() {
        this.mCacheEvent = 0;
        this.mLgmDataLen = 0;
        this.mLgmDataPkgNum = 0;
        this.mLgmDataCrc = 0;
        this.mLgmDataCount = 0;
        this.mLgmDataFrameCount = 0L;
        this.mLgmDataFrameState = 0L;
        this.mLgmDataFristFrameTime = 0L;
        this.mLgmData = null;
    }

    public byte[] getLgmData() {
        byte[] tempData = new byte[this.mLgmDataLen - 18];
        for (int i = 0; i < this.mLgmDataLen - 18; i++) {
            tempData[i] = this.mLgmData[i + 18];
        }
        return tempData;
    }

    public int getLgmDataLen() {
        return this.mLgmDataLen;
    }

    public long getLgmDataFrameCount() {
        return this.mLgmDataFrameCount;
    }

    public long getLgmDataFrameState() {
        return this.mLgmDataFrameState;
    }

    public long getLgmDataFristFrameTime() {
        return this.mLgmDataFristFrameTime;
    }

    public void vendorCfgtDataClear() {
        this.mCacheEvent = 0;
        this.mVendorCfgtDataLen = 0;
        this.mVendorCfgtDataPkgNum = 0;
        this.mVendorCfgtDataCrc = 0;
        this.mVendorCfgtDataCount = 0;
        this.mVendorCfgtData = null;
    }

    public byte[] getVendorCfgData() {
        return this.mVendorCfgtData;
    }

    public int getVednorCfgDataLen() {
        return this.mVendorCfgtDataLen;
    }

    public int fillThpNormalData(int event, ByteBuffer response) {
        int head = response.get() & UnsignedBytes.MAX_VALUE;
        this.mCacheEvent = event;
        if (head == 170) {
            this.mThpNormalDataLen = response.getShort() & 65535;
            this.mThpNormalDataPkgNum = response.getShort() & 65535;
            this.mThpNormalDataCrc = response.getShort();
            this.mThpNormalData = new byte[this.mThpNormalDataLen];
            this.mThpNormalDataCount = 0;
        } else if (head == 187) {
            int index = response.getShort() & 65535;
            int len = response.getShort() & 65535;
            for (int i = 0; i < len; i++) {
                if (this.mThpNormalDataCount < this.mThpNormalDataLen) {
                    this.mThpNormalData[this.mThpNormalDataCount] = response.get();
                    this.mThpNormalDataCount++;
                }
            }
        } else if (head == 204) {
            this.mThpNormalDataCrc = response.getShort();
        }
        return head;
    }

    public int fillThpDateTypeErrorData(int event, ByteBuffer response) {
        int head = response.get() & UnsignedBytes.MAX_VALUE;
        this.mCacheEvent = event;
        if (head == 170) {
            this.mThpDataTypeErrorLen = response.getShort() & 65535;
            this.mThpDataTypeErrorPkgNum = response.getShort() & 65535;
            this.mThpDataTypeErrorCrc = response.getShort();
            this.mThpDataTypeError = new byte[this.mThpDataTypeErrorLen];
            this.mThpDataTypeErrorCount = 0;
        } else if (head == 187) {
            int index = response.getShort() & 65535;
            int len = response.getShort() & 65535;
            for (int i = 0; i < len; i++) {
                if (this.mThpDataTypeErrorCount < this.mThpDataTypeErrorLen) {
                    this.mThpDataTypeError[this.mThpDataTypeErrorCount] = response.get();
                    this.mThpDataTypeErrorCount++;
                }
            }
        } else if (head == 204) {
            this.mThpDataTypeErrorCrc = response.getShort();
        }
        return head;
    }

    public byte[] getThpDateTypeErrorData() {
        return this.mThpDataTypeError;
    }

    public byte[] getThpNormalData() {
        return this.mThpNormalData;
    }

    public int getThpNormalDataLen() {
        return this.mThpNormalDataLen;
    }

    public int[][] getRejectionData() {
        return this.mRjData;
    }

    public void setScreenType(int type) {
        this.mScreenType = type;
    }

    public void setDriverStatus(ByteBuffer response) {
        this.mIcType = response.getInt();
        this.mLcmId = response.getLong();
        this.mFwVer = response.getLong();
        this.mScreenCount = response.get();
    }

    public void setWorkState(ByteBuffer response) {
        this.mStateId = response.get();
        this.mStateVal = response.get();
        if (this.mStateId < 8) {
            this.mWorkState[this.mStateId] = this.mStateVal;
        }
    }

    public void setFirmwareUpdateAbnormal(ByteBuffer response) {
        response.getInt();
        this.mFwUpdAbn++;
    }

    public void setResetAbnormal(ByteBuffer response) {
        response.getInt();
        this.mAbnormalReset++;
    }

    public void setCommunicateAbnormal(ByteBuffer response) {
        response.getInt();
        this.mAbnormalCommu++;
    }

    public void setChannelAbnormal(ByteBuffer response) {
        response.getInt();
        this.mAbnormalChannel++;
    }

    public int getScreenType() {
        return this.mScreenType;
    }

    public AbsVtsVcdFwParam getFwParam() {
        return this.mFwParam;
    }

    public byte getScreenCount() {
        return this.mScreenCount;
    }

    public int[] getX() {
        return this.mX;
    }

    public int[] getY() {
        return this.mY;
    }

    public int[] getId() {
        return this.mId;
    }

    public int[] getWx() {
        return this.mWx;
    }

    public int[] getWy() {
        return this.mWy;
    }

    public int[] getTouchState() {
        return this.mState;
    }

    public int[] getTouchType() {
        return this.mTouchType;
    }

    public byte getPointNum() {
        return this.mNum;
    }

    public long getKt() {
        return this.mKt;
    }

    public int getIcType() {
        return this.mIcType;
    }

    public int getFirmUpdateAbnormal() {
        return this.mFwUpdAbn;
    }

    public long getLcmId() {
        return this.mLcmId;
    }

    public long getFirmVersion() {
        return this.mFwVer;
    }

    public int getAbnormalReset() {
        return this.mAbnormalReset;
    }

    public int getAbnormalCommu() {
        return this.mAbnormalCommu;
    }

    public int getAbnormalChannel() {
        return this.mAbnormalChannel;
    }

    public int getTopToBottom() {
        return (int) (this.mKtBottom - this.mKt);
    }

    public int getBottomToReport() {
        return (int) (this.mKtInputSync - this.mKtBottom);
    }

    public int getTotalLatency() {
        return (int) (this.mKtInputSync - this.mKt);
    }

    public int getTotalLatencyUs() {
        return ((int) (this.mKtInputSync - this.mKt)) / 1000;
    }

    public long[] getEachStateLatency() {
        long[] arr = {this.mKtBottom - this.mKt, this.mKtWakeThp - this.mKtBottom, this.mKtVendorThp - this.mKtWakeThp, this.mKtVtsThp - this.mKtVendorThp, this.mKtThpEnd - this.mKtVtsThp, this.mKtInputSync - this.mKtThpEnd};
        return arr;
    }

    public int[] getEachStateLatencyUs() {
        int[] arr = {((int) (this.mKtBottom - this.mKt)) / 1000, ((int) (this.mKtWakeThp - this.mKtBottom)) / 1000, ((int) (this.mKtVendorThp - this.mKtWakeThp)) / 1000, ((int) (this.mKtVtsThp - this.mKtVendorThp)) / 1000, ((int) (this.mKtThpEnd - this.mKtVtsThp)) / 1000, ((int) (this.mKtInputSync - this.mKtThpEnd)) / 1000};
        return arr;
    }

    public byte getStateId() {
        return this.mStateId;
    }

    public byte getStateVal() {
        return this.mStateVal;
    }

    public int getChargingMode() {
        return this.mWorkState[0];
    }

    public int getGameBattle() {
        return this.mWorkState[7];
    }

    public int getWaterMode() {
        if (this.mIcType == 4) {
            return ((VtsVcdGoodixFwParam) this.mFwParam).getWaterMode();
        }
        return 0;
    }

    public int getNoiseValue() {
        if (this.mIcType == 4) {
            return ((VtsVcdGoodixFwParam) this.mFwParam).getNoiseValue();
        }
        return 0;
    }

    public int getBaseError() {
        if (this.mIcType == 4) {
            return ((VtsVcdGoodixFwParam) this.mFwParam).getBaseError();
        }
        return 0;
    }

    public int getLowTemperature() {
        if (this.mIcType == 4) {
            return ((VtsVcdGoodixFwParam) this.mFwParam).getLowTemperature();
        }
        return 0;
    }

    public int getFrequency() {
        if (this.mIcType == 4) {
            return ((VtsVcdGoodixFwParam) this.mFwParam).getFrequency();
        }
        return 0;
    }

    public int getCharging() {
        if (this.mIcType == 4) {
            return ((VtsVcdGoodixFwParam) this.mFwParam).getCharging();
        }
        return 0;
    }

    public int getFilterBox() {
        if (this.mIcType == 4) {
            return ((VtsVcdGoodixFwParam) this.mFwParam).getFilterBox();
        }
        return 0;
    }

    public int getBaseUpdateType() {
        if (this.mIcType == 4) {
            return ((VtsVcdGoodixFwParam) this.mFwParam).getBaseUpdateType();
        }
        return 0;
    }

    public int getBaseUpdateTimes() {
        if (this.mIcType == 4) {
            return ((VtsVcdGoodixFwParam) this.mFwParam).getBaseUpdateTimes();
        }
        return 0;
    }

    public int getNodeNums() {
        return 0;
    }

    public int getFrameSize() {
        return 0;
    }

    public int getDiffMax() {
        if (this.mIcType == 4) {
            return ((VtsVcdGoodixFwParam) this.mFwParam).getDiffMax();
        }
        return 0;
    }

    public int getDiffMin() {
        return 0;
    }

    public int getMoveLatency() {
        return this.mMoveLatency;
    }

    public int getFingers_10028() {
        return this.mFingers_10028;
    }

    public int getWaterModeCommon() {
        VLogi("getWaterModeCommon is_enter_water_mode: " + this.is_enter_water_mode);
        return this.is_enter_water_mode;
    }

    public int getGameBattleCommon() {
        VLogi("getGameBattleCommon game_battle: " + this.game_battle);
        return this.game_battle;
    }

    public long getIntervalTime() {
        VLogi("getIntervalTime(): " + this.interval_time);
        return this.interval_time;
    }

    public int getDiffstatedataCount() {
        return this.mDiffstatedataCount;
    }

    protected void VLogi(String s) {
        VLog.i(TAG, s);
    }

    protected void VLoge(String s) {
        VLog.e(TAG, s);
    }

    protected void VLogd(String s) {
        if (DEBUG) {
            VLog.d(TAG, s);
        }
    }
}
