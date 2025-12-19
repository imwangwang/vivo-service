package com.android.server.devicepolicy.utils;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.provider.Telephony;
import android.telephony.SubscriptionManager;
import android.telephony.data.ApnSetting;
import android.text.TextUtils;
import com.vivo.common.utils.VLog;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes.dex */
public class ApnHelper {
    public static final String APN_ID = "apn_id";
    private static final int ID_INDEX = 0;
    private static final String TAG = "ApnHelper";
    private static final int UNSPECIFIED_INT = -1;
    private ContentValues contentValues;
    private ContentResolver mContentResolver;
    private Uri newUri;
    public static final String PREFERRED_APN_URI = "content://telephony/carriers/preferapn";
    private static final Uri PREFERAPN_URI = Uri.parse(PREFERRED_APN_URI);

    public ApnHelper(ContentResolver cr) {
        this.mContentResolver = cr;
    }

    public int addApn(ApnSetting apn, int userId) {
        if (apn == null) {
            VLog.d(TAG, "addApn fail!");
            return -1;
        }
        VLog.d(TAG, "addApn : " + apn.toString());
        int apnId = -1;
        this.contentValues = new ContentValues();
        this.contentValues.put("name", apn.getEntryName());
        this.contentValues.put("apn", apn.getApnName());
        this.contentValues.put("type", ApnSetting.getApnTypesStringFromBitmask(apn.getApnTypeBitmask()));
        this.contentValues.put("numeric", apn.getOperatorNumeric());
        if (apn.getOperatorNumeric() != null && apn.getOperatorNumeric().length() > 3) {
            this.contentValues.put("mcc", apn.getOperatorNumeric().substring(0, 3));
            this.contentValues.put("mnc", apn.getOperatorNumeric().substring(3, apn.getOperatorNumeric().length()));
        }
        this.contentValues.put("proxy", apn.getProxyAddressAsString());
        this.contentValues.put("port", portToString(apn.getProxyPort()));
        this.contentValues.put("mmsproxy", apn.getMmsProxyAddressAsString());
        this.contentValues.put("mmsport", portToString(apn.getMmsProxyPort()));
        this.contentValues.put("user", apn.getUser());
        this.contentValues.put("password", apn.getPassword());
        this.contentValues.put("mmsc", UriToString(apn.getMmsc()));
        Cursor cr = null;
        try {
            this.newUri = this.mContentResolver.insert(Telephony.Carriers.CONTENT_URI, this.contentValues);
            VLog.d(TAG, "addApn uri : " + this.newUri);
            if (this.newUri != null) {
                VLog.d(TAG, "addApn uri string: " + this.newUri.toString());
                cr = this.mContentResolver.query(this.newUri, null, null, null, null);
                int idindex = cr.getColumnIndex("_id");
                cr.moveToFirst();
                apnId = cr.getShort(idindex);
                VLog.d(TAG, "add APN id : " + apnId);
            }
        } catch (Exception e) {
            VLog.d(TAG, "addApn Exception : " + e);
            e.printStackTrace();
        }
        if (cr != null) {
            cr.close();
        }
        return apnId;
    }

    public boolean deleteApn(int apnId, int userId) {
        try {
            int row = this.mContentResolver.delete(Telephony.Carriers.CONTENT_URI, "_id=?", new String[]{"" + apnId});
            boolean result = -1 != row;
            VLog.d(TAG, "Delete APN id : " + apnId + " result:" + result + " row:" + row);
            return result;
        } catch (Exception e) {
            VLog.d(TAG, "deleteApn Exception!");
            e.printStackTrace();
            return false;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:13:0x014d A[PHI: r1 r2
      0x014d: PHI (r1v2 'cr' android.database.Cursor) = (r1v1 'cr' android.database.Cursor), (r1v4 'cr' android.database.Cursor) binds: [B:21:0x015d, B:12:0x014b] A[DONT_GENERATE, DONT_INLINE]
      0x014d: PHI (r2v3 'apn' android.telephony.data.ApnSetting) = (r2v1 'apn' android.telephony.data.ApnSetting), (r2v5 'apn' android.telephony.data.ApnSetting) binds: [B:21:0x015d, B:12:0x014b] A[DONT_GENERATE, DONT_INLINE]] */
    /* JADX WARN: Removed duplicated region for block: B:26:0x0164  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public android.telephony.data.ApnSetting getApn(int r22, int r23) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 360
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.utils.ApnHelper.getApn(int, int):android.telephony.data.ApnSetting");
    }

    public List<Integer> getApnList(String numeric, int userId) {
        List<Integer> apnList = new ArrayList<>();
        Cursor cr = null;
        try {
            cr = this.mContentResolver.query(Telephony.Carriers.CONTENT_URI, null, numeric, null, null);
            while (cr != null) {
                if (!cr.moveToNext()) {
                    break;
                }
                if (cr.getInt(cr.getColumnIndex("edited")) != 2) {
                    ApnSetting apn = new ApnSetting.Builder().setId(cr.getInt(cr.getColumnIndex("_id"))).setEntryName(cr.getString(cr.getColumnIndex("name"))).setApnName(cr.getString(cr.getColumnIndex("apn"))).setApnTypeBitmask(ApnSetting.getApnTypesBitmaskFromString(cr.getString(cr.getColumnIndex("type")))).setOperatorNumeric(cr.getString(cr.getColumnIndex("numeric"))).setProxyAddress(cr.getString(cr.getColumnIndex("proxy"))).setProxyPort(portFromString(cr.getString(cr.getColumnIndex("port")))).setMmsProxyAddress(cr.getString(cr.getColumnIndex("mmsproxy"))).setMmsProxyPort(portFromString(cr.getString(cr.getColumnIndex("mmsport")))).setUser(cr.getString(cr.getColumnIndex("user"))).setPassword(cr.getString(cr.getColumnIndex("password"))).setMmsc(UriFromString(cr.getString(cr.getColumnIndex("mmsc")))).buildWithoutCheck();
                    VLog.d(TAG, "getApnList : " + apn.toString());
                    apnList.add(Integer.valueOf(apn.getId()));
                }
            }
        } catch (Exception e) {
            VLog.d(TAG, "getApnList Exception!");
            e.printStackTrace();
        }
        if (cr != null) {
            cr.close();
        }
        VLog.d(TAG, "getApnList size:" + apnList.size());
        return apnList;
    }

    public boolean setCurrentApn(int apnId, int userId) {
        Cursor cr = null;
        VLog.d(TAG, "setCurrentApn apnId:" + apnId);
        this.contentValues = new ContentValues();
        this.contentValues.put(APN_ID, Integer.valueOf(apnId));
        try {
            try {
                this.mContentResolver.update(getUriForCurrSubId(PREFERAPN_URI), this.contentValues, null, null);
                cr = this.mContentResolver.query(getUriForCurrSubId(PREFERAPN_URI), new String[]{"name", "apn"}, "_id=" + apnId, null, null);
                if (cr == null) {
                    return false;
                }
            } catch (Exception e) {
                VLog.d(TAG, "setCurrentApn Exception!");
                e.printStackTrace();
                if (0 == 0) {
                    return false;
                }
            }
            cr.close();
            return true;
        } catch (Throwable th) {
            if (0 != 0) {
                cr.close();
            }
            throw th;
        }
    }

    public int getCurrentApn(int userId) {
        int apnId = -1;
        try {
            Cursor cr = this.mContentResolver.query(getUriForCurrSubId(PREFERAPN_URI), new String[]{"_id"}, null, null, "name ASC");
            if (cr.getCount() > 0) {
                cr.moveToFirst();
                apnId = portFromString(cr.getString(0));
            }
            if (cr != null) {
                cr.close();
            }
        } catch (Exception e) {
            VLog.d(TAG, "getCurrentApn Exception!");
            e.printStackTrace();
        }
        return apnId;
    }

    private static Uri UriFromString(String uri) {
        if (TextUtils.isEmpty(uri)) {
            return null;
        }
        return Uri.parse(uri);
    }

    private static String UriToString(Uri uri) {
        if (uri == null) {
            return null;
        }
        return uri.toString();
    }

    private static int portFromString(String strPort) throws NumberFormatException {
        if (TextUtils.isEmpty(strPort)) {
            return -1;
        }
        try {
            int port = Integer.parseInt(strPort);
            return port;
        } catch (NumberFormatException e) {
            VLog.e(TAG, "Can't parse port from String");
            return -1;
        }
    }

    private static String portToString(int port) {
        if (port == -1) {
            return null;
        }
        return Integer.toString(port);
    }

    private Uri getUriForCurrSubId(Uri uri) {
        int subId = SubscriptionManager.getDefaultDataSubscriptionId();
        if (SubscriptionManager.isValidSubscriptionId(subId)) {
            return Uri.withAppendedPath(uri, "subId/" + String.valueOf(subId));
        }
        return uri;
    }
}
