package com.android.server.notification;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.service.notification.AllowedContact;
import android.telephony.PhoneNumberUtils;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.util.ArraySet;
import com.android.server.notification.ValidateNotificationPeople;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoValidateNotificationPeopleImpl implements IVivoValidateNotificationPeople {
    private static final String TAG = "ValidateNoPeople";
    private static final int URI_TYPE_EMAIL = 2;
    private static final int URI_TYPE_LOOKUP = 0;
    private static final int URI_TYPE_PHONE = 1;
    private static final String ZEN_MODE_CONTACTS_GROUP = "zen_mode_contacts_group";
    private static final String ZEN_MODE_MESSAGE_GROUP = "zen_mode_messages_group";
    private final Context mContext;
    private TelephonyManager mTelephonyManager;
    private ZenModeHelper mZenModeHelper;
    private static final String[] LOOKUP_PROJECTION = {"_id", "starred"};
    private static final String[] LOOKUP_PROJECTION_PLUS_ID = {"_id", "starred", "raw_contact_id", "lookup", "has_phone_number"};
    private static final String[] LOOKUP_PROJECTION_PLUS_ID2 = {"_id", "starred", "name_raw_contact_id", "lookup", "has_phone_number"};
    private static final String[] LOOKUP_PROJECTION_GROUP = {VivoMediaMetricsHWContent.EPM_EventData.DATA1, "title"};

    public VivoValidateNotificationPeopleImpl(Context context) {
        this.mContext = context;
    }

    public int checkGroupAffinity(Context context, ValidateNotificationPeople.LookupResult lookupResult) {
        return checkInGroup(lookupResult);
    }

    private int checkInGroup(ValidateNotificationPeople.LookupResult lookupResult) {
        int groupId = this.mZenModeHelper.mConsolidatedPolicy.allowCallsFrom();
        int messageGroupId = this.mZenModeHelper.mConsolidatedPolicy.allowMessagesFrom();
        if (groupId < 10 && messageGroupId < 10) {
            return 0;
        }
        int groupId2 = groupId > 10 ? groupId - 10 : -1;
        int messageGroupId2 = messageGroupId > 10 ? messageGroupId - 10 : -1;
        VSlog.d(TAG, "checkInGroup contactgroup = " + groupId2 + " messagegroup = " + messageGroupId2);
        ArrayList<Long> tmpAl = lookupResult.mGroupIds;
        int result = 0;
        if (tmpAl != null) {
            for (int i = 0; i < tmpAl.size(); i++) {
                if (tmpAl.get(i).longValue() == groupId2) {
                    result |= 4;
                }
                if (tmpAl.get(i).longValue() == messageGroupId2) {
                    result |= 8;
                }
            }
        }
        return result;
    }

    public Cursor searchContacts(Context context, Uri lookupUri, int uriType) {
        if (NotificationManagerService.DBG) {
            VSlog.d(TAG, "DEBUG_GROUP:searchContacts lookupUri=" + lookupUri);
        }
        RuntimeException here = new RuntimeException("here");
        here.fillInStackTrace();
        if (NotificationManagerService.DBG) {
            VSlog.d(TAG, "searchContacts", here);
        }
        switch (uriType) {
            case 0:
                Cursor c = context.getContentResolver().query(lookupUri, LOOKUP_PROJECTION_PLUS_ID2, null, null, null);
                return c;
            case 1:
                Cursor c2 = context.getContentResolver().query(lookupUri, LOOKUP_PROJECTION_PLUS_ID, null, null, null);
                return c2;
            default:
                Cursor c3 = context.getContentResolver().query(lookupUri, LOOKUP_PROJECTION, null, null, null);
                return c3;
        }
    }

    public void modifyGroupId(Context context, Uri lookupUri, ValidateNotificationPeople.LookupResult lookupResult) {
        if (lookupResult.mRawId != 0) {
            lookupResult.mGroupIds = searchGroups(context, lookupUri, lookupResult.mRawId);
        }
        if (NotificationManagerService.DBG) {
            VSlog.d(TAG, "searchContacts lookupResult.mGroupIds=" + lookupResult.mGroupIds + "mAffinity=" + lookupResult.getAffinity());
        }
    }

    private ArrayList<Long> searchGroups(Context context, Uri lookupUri, long rawId) {
        Uri groupUri = getNonEncryptUri(Uri.withAppendedPath(ContactsContract.AUTHORITY_URI, "get_groups_by_contact"));
        Cursor cursor = null;
        ArrayList<Long> groupIds = null;
        String selection = "account_type NOT NULL AND account_name NOT NULL AND auto_add=0 AND favorites=0 AND deleted=0 AND view_data.raw_contact_id=" + rawId;
        try {
            cursor = context.getContentResolver().query(groupUri, LOOKUP_PROJECTION_GROUP, selection, null, null);
        } catch (Throwable t) {
            try {
                VSlog.w(TAG, "Problem getting content resolver or performing contacts query.", t);
                if (0 != 0) {
                }
            } finally {
                if (0 != 0) {
                    cursor.close();
                }
            }
        }
        if (cursor == null) {
            VSlog.w(TAG, "Null cursor from contacts group query.");
        }
        int count = cursor.getCount();
        if (NotificationManagerService.DBG) {
            VSlog.d(TAG, "DEBUG_GROUP:cursor.count = " + cursor.getCount());
        }
        if (count > 0) {
            groupIds = new ArrayList<>();
            for (int i = 0; i < count && cursor.moveToNext(); i++) {
                Long tmp = Long.valueOf(cursor.getLong(0));
                groupIds.add(new Long(tmp.longValue()));
                if (NotificationManagerService.DBG) {
                    VSlog.d(TAG, "DEBUG_GROUP: add = " + tmp);
                }
            }
        }
        if (cursor != null) {
            cursor.close();
        }
        return groupIds;
    }

    private static Uri getNonEncryptUri(Uri uri) {
        if (uri != null) {
            return uri.buildUpon().appendQueryParameter("encrypt", " < 2").build();
        }
        return uri;
    }

    public void setZenHelper(ZenModeHelper helper) {
        this.mZenModeHelper = helper;
    }

    public int checkAllowedContactsAffinity(ArraySet<String> phoneNumbers, String handle) {
        ArraySet<String> tempPhoneNumbers = new ArraySet<>(phoneNumbers);
        if (tempPhoneNumbers.size() == 0) {
            Uri uri = Uri.parse(handle);
            if ("tel".equals(uri.getScheme())) {
                tempPhoneNumbers.add(uri.getSchemeSpecificPart());
            }
        }
        if (tempPhoneNumbers.size() == 0) {
            return 0;
        }
        List<AllowedContact> allowedContactForCalls = this.mZenModeHelper.getAllowedContacts(true);
        int result = getResult(tempPhoneNumbers, 0, allowedContactForCalls, 16);
        List<AllowedContact> allowedContactForMessage = this.mZenModeHelper.getAllowedContacts(false);
        return getResult(tempPhoneNumbers, result, allowedContactForMessage, 32);
    }

    private int getResult(ArraySet<String> phoneNumbers, int result, List<AllowedContact> allowedContacts, int designatedFlag) {
        if (allowedContacts != null && allowedContacts.size() > 0) {
            for (AllowedContact allowedContact : allowedContacts) {
                if (allowedContact.getPhoneNum() != null && allowedContact.getPhoneNum().size() > 0) {
                    Iterator<String> it = phoneNumbers.iterator();
                    while (true) {
                        if (it.hasNext()) {
                            String phoneNumber = it.next();
                            if (!TextUtils.isEmpty(phoneNumber) && areSamePhoneNumber(allowedContact.getPhoneNum(), phoneNumber)) {
                                result |= designatedFlag;
                                break;
                            }
                        }
                    }
                }
            }
        }
        return result;
    }

    private boolean areSamePhoneNumber(List<String> designatedPhoneNums, String phoneNumberToCheck) {
        if (designatedPhoneNums.contains(phoneNumberToCheck)) {
            return true;
        }
        if (this.mTelephonyManager == null) {
            this.mTelephonyManager = (TelephonyManager) this.mContext.getSystemService(TelephonyManager.class);
        }
        boolean result = false;
        if (this.mTelephonyManager != null) {
            String countryIso = this.mTelephonyManager.getNetworkCountryIso();
            for (String designatedPhoneNum : designatedPhoneNums) {
                result |= PhoneNumberUtils.areSamePhoneNumber(designatedPhoneNum, phoneNumberToCheck, countryIso);
            }
        }
        return result;
    }

    public void onContactsChanged() {
        if (this.mZenModeHelper != null) {
            this.mZenModeHelper.refreshDesignatedContacts();
        }
    }
}
