package com.vivo.services.vivolight;

import android.content.ContentProvider;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.UserHandle;
import android.provider.ContactsContract;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import java.util.ArrayList;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class IncomingListUtil {
    public static final String TAG = "DynamicLight-Incoming";
    private final Context mContext;
    private int mCurrentUserId;

    public static class IncomingRecord {
        public String contactId;
        public String displayName;
        public List<Long> groupIds;
        public int starStatus;

        public String toString() {
            return "IncomingRecord { contactId=" + this.contactId + ", displayName=" + this.displayName + ", starStatus=" + this.starStatus + ", groupIds=" + (this.groupIds != null ? this.groupIds.toString() : "NoNeed") + '}';
        }
    }

    IncomingListUtil(Context context) {
        this.mCurrentUserId = 0;
        this.mContext = context;
        this.mCurrentUserId = UserHandle.myUserId();
    }

    public void updateIncomingUserId(int userId) {
        this.mCurrentUserId = userId;
    }

    /* JADX WARN: Removed duplicated region for block: B:23:0x00d8 A[PHI: r6
      0x00d8: PHI (r6v4 'cursor' android.database.Cursor) = (r6v3 'cursor' android.database.Cursor), (r6v5 'cursor' android.database.Cursor) binds: [B:31:0x00e8, B:22:0x00d6] A[DONT_GENERATE, DONT_INLINE]] */
    /* JADX WARN: Removed duplicated region for block: B:36:0x00ef  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public java.util.List<com.vivo.services.vivolight.IncomingListUtil.IncomingRecord> queryIncomintRecord(java.lang.String r18, boolean r19) throws java.lang.Throwable {
        /*
            r17 = this;
            r1 = r17
            java.lang.String r0 = "starred"
            java.lang.String r2 = "_id"
            java.lang.String r3 = "display_name"
            java.util.ArrayList r4 = new java.util.ArrayList
            r4.<init>()
            java.util.ArrayList r5 = new java.util.ArrayList
            r5.<init>()
            r6 = 0
            java.lang.String[] r9 = new java.lang.String[]{r3, r2, r0}     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            android.net.Uri r7 = android.provider.ContactsContract.PhoneLookup.CONTENT_FILTER_URI     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            java.lang.String r8 = android.net.Uri.encode(r18)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            android.net.Uri r7 = android.net.Uri.withAppendedPath(r7, r8)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            r13 = r7
            int r7 = r1.mCurrentUserId     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            android.net.Uri r8 = android.content.ContentProvider.maybeAddUserId(r13, r7)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            android.content.Context r7 = r1.mContext     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            android.content.ContentResolver r7 = r7.getContentResolver()     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            r11 = 0
            r12 = 0
            r10 = 0
            android.database.Cursor r7 = r7.query(r8, r9, r10, r11, r12)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            r6 = r7
            java.lang.String r7 = "DynamicLight-Incoming"
            if (r6 == 0) goto Lb0
            boolean r10 = r6.moveToFirst()     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            if (r10 == 0) goto Lb0
        L42:
            int r10 = r6.getColumnIndexOrThrow(r3)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            java.lang.String r10 = r6.getString(r10)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            int r11 = r6.getColumnIndexOrThrow(r2)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            java.lang.String r11 = r6.getString(r11)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            int r12 = r6.getColumnIndexOrThrow(r0)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            int r12 = r6.getInt(r12)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            boolean r14 = r5.contains(r11)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            if (r14 != 0) goto La2
            r5.add(r11)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            com.vivo.services.vivolight.IncomingListUtil$IncomingRecord r14 = new com.vivo.services.vivolight.IncomingListUtil$IncomingRecord     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            r14.<init>()     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            r14.contactId = r11     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            r14.displayName = r10     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            r14.starStatus = r12     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            if (r19 == 0) goto L78
            java.lang.String r15 = r14.contactId     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            java.util.List r15 = r1.queryGroupIdByContactId(r15)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            r14.groupIds = r15     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
        L78:
            r4.add(r14)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            java.lang.StringBuilder r15 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            r15.<init>()     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            r16 = r0
            java.lang.String r0 = "checkIncomingPhoneNumberGroupSupport, "
            java.lang.StringBuilder r0 = r15.append(r0)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            java.lang.StringBuilder r0 = r0.append(r14)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            java.lang.String r15 = " cursor:"
            java.lang.StringBuilder r0 = r0.append(r15)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            int r15 = r6.getCount()     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            java.lang.StringBuilder r0 = r0.append(r15)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            java.lang.String r0 = r0.toString()     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            vivo.util.VSlog.d(r7, r0)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            goto La4
        La2:
            r16 = r0
        La4:
            boolean r0 = r6.moveToNext()     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            if (r0 != 0) goto Lad
            r2 = r18
            goto Ld6
        Lad:
            r0 = r16
            goto L42
        Lb0:
            java.lang.StringBuilder r0 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            r0.<init>()     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            java.lang.String r2 = "checkIncomingPhoneNumberGroupSupport error, number:"
            java.lang.StringBuilder r0 = r0.append(r2)     // Catch: java.lang.Throwable -> Lde java.lang.Exception -> Le2
            r2 = r18
            java.lang.StringBuilder r0 = r0.append(r2)     // Catch: java.lang.Exception -> Ldc java.lang.Throwable -> Lec
            java.lang.String r3 = " size:"
            java.lang.StringBuilder r0 = r0.append(r3)     // Catch: java.lang.Exception -> Ldc java.lang.Throwable -> Lec
            int r3 = r5.size()     // Catch: java.lang.Exception -> Ldc java.lang.Throwable -> Lec
            java.lang.StringBuilder r0 = r0.append(r3)     // Catch: java.lang.Exception -> Ldc java.lang.Throwable -> Lec
            java.lang.String r0 = r0.toString()     // Catch: java.lang.Exception -> Ldc java.lang.Throwable -> Lec
            vivo.util.VSlog.d(r7, r0)     // Catch: java.lang.Exception -> Ldc java.lang.Throwable -> Lec
        Ld6:
            if (r6 == 0) goto Leb
        Ld8:
            r6.close()
            goto Leb
        Ldc:
            r0 = move-exception
            goto Le5
        Lde:
            r0 = move-exception
            r2 = r18
            goto Led
        Le2:
            r0 = move-exception
            r2 = r18
        Le5:
            r0.printStackTrace()     // Catch: java.lang.Throwable -> Lec
            if (r6 == 0) goto Leb
            goto Ld8
        Leb:
            return r4
        Lec:
            r0 = move-exception
        Led:
            if (r6 == 0) goto Lf2
            r6.close()
        Lf2:
            throw r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vivolight.IncomingListUtil.queryIncomintRecord(java.lang.String, boolean):java.util.List");
    }

    private List<Long> queryGroupIdByContactId(String contactId) {
        List<Long> groupIds = new ArrayList<>();
        Cursor groupCursor = null;
        try {
            try {
                Uri gUri = ContactsContract.Data.CONTENT_URI;
                Uri groupUri = ContentProvider.maybeAddUserId(gUri, this.mCurrentUserId);
                String[] groupProjection = {"contact_id", VivoMediaMetricsHWContent.EPM_EventData.DATA1};
                String[] groupSelectionArgs = {"vnd.android.cursor.item/group_membership", contactId};
                groupCursor = this.mContext.getContentResolver().query(groupUri, groupProjection, "mimetype = ? AND contact_id = ?", groupSelectionArgs, null);
                while (groupCursor != null) {
                    if (!groupCursor.moveToNext()) {
                        break;
                    }
                    String groupId = groupCursor.getString(groupCursor.getColumnIndexOrThrow(VivoMediaMetricsHWContent.EPM_EventData.DATA1));
                    groupIds.add(Long.valueOf(Long.parseLong(groupId)));
                }
            } catch (Exception e) {
                e.printStackTrace();
                if (groupCursor != null) {
                }
            }
            VSlog.d(TAG, "queryGroupIdByContactId, details: " + groupIds.toString());
            return groupIds;
        } finally {
            if (groupCursor != null) {
                groupCursor.close();
            }
        }
    }
}
