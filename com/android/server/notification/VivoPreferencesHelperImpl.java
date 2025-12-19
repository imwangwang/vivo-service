package com.android.server.notification;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.PackageManagerInternal;
import android.database.Cursor;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Handler;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.ArrayMap;
import com.android.internal.os.BackgroundThread;
import com.android.server.LocalServices;
import com.android.server.notification.PreferencesHelper;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vgc.AbsVivoVgcManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoPreferencesHelperImpl implements IVivoPreferencesHelper {
    private static final String NOTIFICATION_SOUND_VGC_ID = "notification_default_sound_for_apps";
    private static final String NOTIFY_CHILD_CHANNEL_CHANGED_ACTION = "vivo.intent.action.CHILD_CHANNEL_CHANGE";
    private static final String TAG = "NotificationPrefHelper";
    Context mContext;
    private final PackageManager mPm;
    PreferencesHelper mPreferencesHelper;
    private final RingtoneManager mRingtoneManager;
    private ArrayMap<String, Uri> mVGCConfigs = null;
    private boolean mNotCustomDevice = false;
    private ArrayMap<String, Object> mVGCData = null;
    private int mCurrentMaxTimes = -1;
    private PreferencesHelper.PackagePreferences mTempPreferences = null;
    private String[] HAVE_DEFAULT_CHANNEL_PKG = {"me.ele"};
    private ArrayList<String> mDefaultChannelPkgList = new ArrayList<>();

    public VivoPreferencesHelperImpl(Context context, PreferencesHelper preferencesHelper) {
        this.mContext = context;
        this.mPreferencesHelper = preferencesHelper;
        this.mPm = context.getPackageManager();
        this.mRingtoneManager = new RingtoneManager(this.mContext);
        this.mRingtoneManager.setType(2);
        initVGCState();
        for (String pkgInform : this.HAVE_DEFAULT_CHANNEL_PKG) {
            this.mDefaultChannelPkgList.add(pkgInform);
        }
    }

    private void initVGCState() {
        AbsVivoVgcManager vgcManager = null;
        if (VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
            vgcManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoVgcManager();
        }
        if (vgcManager != null) {
            ContentValues cv = vgcManager.getContentValues(NOTIFICATION_SOUND_VGC_ID, (ContentValues) null);
            if (cv == null || cv.isEmpty()) {
                this.mNotCustomDevice = true;
            } else {
                this.mVGCData = cv.getValues();
                BackgroundThread.getHandler().postDelayed(new VivoPreferencesHelperImpl$$ExternalSyntheticLambda0(this), 15000L);
            }
        }
    }

    public boolean setMoreNotificationEnabled(String packageName, int uid, boolean enabled, boolean effectChannel) {
        boolean wasEnabled = areMoreNotificationsEnabled(packageName, uid);
        if (!effectChannel && wasEnabled == enabled) {
            return false;
        }
        PreferencesHelper.PackagePreferences r = this.mPreferencesHelper.getOrCreatePackagePreferencesLocked(packageName, uid);
        r.moreNotificationsEnabled = enabled;
        if (effectChannel) {
            for (Map.Entry<String, NotificationChannel> entry : r.channels.entrySet()) {
                NotificationChannel channel = entry.getValue();
                if (!channel.isCreatedByPushService() && !"miscellaneous".equals(channel.getId()) && (channel.getUserLockedFields() & 4) == 0 && (!enabled || channel.getImportance() == 0)) {
                    if (!enabled) {
                        channel.setAppCreateImportance(channel.getImportance());
                    }
                    channel.setImportance(enabled ? channel.getAppCreateImportance() : 0);
                }
            }
            return true;
        }
        return true;
    }

    public boolean areMoreNotificationsEnabled(String packageName, int uid) {
        return this.mPreferencesHelper.getOrCreatePackagePreferencesLocked(packageName, uid).moreNotificationsEnabled;
    }

    public void createPushChannelIfNeeded(PreferencesHelper.PackagePreferences r, boolean isOverrideNotification) {
        if (!isOverrideNotification || r == null) {
            return;
        }
        if (r.channels.containsKey("vivo_push_channel")) {
            ((NotificationChannel) r.channels.get("vivo_push_channel")).setName(this.mContext.getString(51250349));
        } else {
            NotificationChannel channel = new NotificationChannel("vivo_push_channel", this.mContext.getString(51250349), 4);
            r.channels.put(channel.getId(), channel);
        }
    }

    public boolean onlyHasDefaultChannels(PreferencesHelper.PackagePreferences r) {
        if (r.channels.size() == 2 && r.channels.containsKey("miscellaneous") && r.channels.containsKey("vivo_push_channel") && !r.hasChannelCreatedByPush) {
            return true;
        }
        if (r.channels.isEmpty() || !r.channels.containsKey("miscellaneous")) {
            return false;
        }
        for (NotificationChannel channel : r.channels.values()) {
            if (!channel.getId().equals("miscellaneous") && !channel.getId().equals("vivo_push_channel") && !channel.isCreatedByPushService()) {
                return false;
            }
        }
        return true;
    }

    public boolean shouldHaveDefaultChannel(String packageName, boolean isFromSuperX) {
        PackageManagerInternal pmi = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
        return pmi.getPackageTargetSdkVersion(packageName) < 26 || (this.mDefaultChannelPkgList.contains(packageName) && isFromSuperX);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadVGCConfig() {
        ArrayMap<String, Object> tempData = new ArrayMap<>(this.mVGCData);
        Collection<Object> titles = tempData.values();
        this.mVGCConfigs = new ArrayMap<>(tempData.size());
        Cursor cursor = null;
        try {
            cursor = this.mRingtoneManager.getCursor();
        } catch (Exception e) {
            VSlog.e(TAG, "query ringtone error", e);
        }
        if (cursor == null || !cursor.moveToNext()) {
            this.mVGCConfigs = null;
            BackgroundThread.getHandler().postDelayed(new VivoPreferencesHelperImpl$$ExternalSyntheticLambda0(this), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
            return;
        }
        do {
            Uri ringtoneUri = this.mRingtoneManager.getRingtoneUri(cursor.getPosition());
            String title = ringtoneUri.getQueryParameter("title");
            if (!TextUtils.isEmpty(title) && titles.contains(title)) {
                while (true) {
                    int index = tempData.indexOfValue(title);
                    if (index == -1) {
                        break;
                    }
                    String pkg = tempData.keyAt(index);
                    this.mVGCConfigs.put(pkg, ringtoneUri);
                    tryUpdateChannels(pkg, ringtoneUri);
                    tempData.remove(pkg);
                }
            }
        } while (cursor.moveToNext());
        boolean mIsConfigValid = this.mVGCData.size() == this.mVGCConfigs.size();
        if (!mIsConfigValid) {
            BackgroundThread.getHandler().postDelayed(new VivoPreferencesHelperImpl$$ExternalSyntheticLambda0(this), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        }
    }

    private void tryUpdateChannels(String pkg, Uri ringtoneUri) {
        synchronized (this.mPreferencesHelper.mLock) {
            try {
                PreferencesHelper.PackagePreferences preferences = this.mPreferencesHelper.getOrCreatePackagePreferencesLocked(pkg, this.mPm.getPackageUid(pkg, 0));
                if (preferences.channels != null && !preferences.channels.isEmpty()) {
                    for (NotificationChannel c : preferences.channels.values()) {
                        if (!"miscellaneous".equals(c.getId()) && (c.getUserLockedFields() & 32) == 0 && (c.getSound() == null || !c.getSound().equals(ringtoneUri))) {
                            c.setSound(ringtoneUri, Notification.AUDIO_ATTRIBUTES_DEFAULT);
                        }
                    }
                }
            } catch (PackageManager.NameNotFoundException e) {
            }
        }
    }

    private void mayChangeDefaultSound(String pkg, NotificationChannel channel) {
        if (!this.mNotCustomDevice && this.mVGCConfigs != null && this.mVGCConfigs.containsKey(pkg) && channel.getSound() != null) {
            channel.setSound(this.mVGCConfigs.get(pkg), channel.getAudioAttributes());
        }
    }

    public void createNotificationChannel(PreferencesHelper.PackagePreferences r, String pkg, NotificationChannel channel, boolean disabledByDefault, boolean createdByPushService, boolean fromTargetApp) {
        boolean originLowImportance;
        boolean lowPackagePriority;
        if (disabledByDefault) {
            channel.setImportance(0);
        }
        boolean z = true;
        if (createdByPushService) {
            channel.setCreatedByPushService(true);
            r.hasChannelCreatedByPush = true;
        }
        mayChangeDefaultSound(pkg, channel);
        channel.setAppCreateImportance(channel.getImportance());
        if (r.applicationInterruptibleState != -1) {
            if (channel.getImportance() >= 3) {
                originLowImportance = false;
            } else {
                originLowImportance = true;
            }
            if (r.applicationInterruptibleState != 0) {
                lowPackagePriority = false;
            } else {
                lowPackagePriority = true;
            }
            VSlog.d(TAG, "createNotificationChannel originLowImportance ? =" + originLowImportance + " lowPackagePriority = " + lowPackagePriority);
            if (originLowImportance != lowPackagePriority && lowPackagePriority) {
                channel.setImportance(2);
            }
        }
        if (r.priority != 0) {
            if (r.priority != 2) {
                z = false;
            }
            channel.setBypassDnd(z);
        }
        setSpecialImportance(channel, channel, false);
    }

    public void mayCopyStateForDoubleApp(PreferencesHelper.PackagePreferences r) {
        if (UserHandle.getUserId(r.uid) == 999) {
            int baseUid = UserHandle.getAppId(r.uid);
            PreferencesHelper.PackagePreferences basePackagePreferences = this.mPreferencesHelper.getOrCreatePackagePreferencesLocked(r.pkg, baseUid);
            r.moreNotificationsEnabled = basePackagePreferences.moreNotificationsEnabled;
        }
    }

    public boolean setApplicationPriorityFromShadeLocked(String packageName, int uid, boolean lowPriority, boolean isSystemUse) {
        PreferencesHelper.PackagePreferences target = this.mPreferencesHelper.getOrCreatePackagePreferencesLocked(packageName, uid);
        return setPriorityInternalLocked(target, lowPriority, true, isSystemUse);
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r2v4 */
    /* JADX WARN: Type inference failed for: r2v5, types: [int] */
    /* JADX WARN: Type inference failed for: r2v6 */
    private boolean setPriorityInternalLocked(PreferencesHelper.PackagePreferences r, boolean lowPriority, boolean effectChannels, boolean isSystemUse) {
        boolean z = !lowPriority;
        boolean needChange = false;
        if (r.applicationInterruptibleState != z) {
            r.applicationInterruptibleState = effectChannels ? z : -1;
            needChange = true;
        }
        if (effectChannels) {
            for (NotificationChannel c : r.channels.values()) {
                int importance = lowPriority ? 2 : 3;
                if (!c.hasUserSetImportance() || isSystemUse) {
                    int preImportance = c.getImportance();
                    if (!lowPriority ? preImportance < importance : preImportance > importance) {
                        c.setImportance(lowPriority ? importance : c.getAppCreateImportance());
                        c.lockFields(4);
                    }
                    setSpecialImportance(c, c, !lowPriority);
                    if (preImportance != c.getImportance()) {
                        notifyChildChannelChanged(r.pkg, c, r.uid);
                    }
                }
            }
        }
        return needChange;
    }

    public void updateNotificationChannelLocked(PreferencesHelper.PackagePreferences r, NotificationChannel channel, NotificationChannel updatedChannel, boolean fromUser, boolean fromPush) {
        if (!fromUser && !fromPush) {
            updatedChannel.unlockFields(updatedChannel.getUserLockedFields());
        }
        if (fromPush) {
            updatedChannel.lockFields(channel.getUserLockedFields());
        }
        if (fromUser && !fromPush && r.applicationInterruptibleState != -1) {
            boolean lowPackagePriority = r.applicationInterruptibleState == 0;
            boolean lowChannelImportance = updatedChannel.getImportance() < 3;
            if (lowPackagePriority && !lowChannelImportance) {
                setPriorityInternalLocked(r, false, false, false);
            }
        }
        boolean lowPackagePriority2 = updatedChannel.canBypassDnd();
        if (!lowPackagePriority2 && channel.canBypassDnd() && r.priority == 2) {
            boolean stillContainsChannelBypassDnd = false;
            Iterator it = r.channels.values().iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                NotificationChannel c = (NotificationChannel) it.next();
                if (!c.isDeleted() && c != channel && c.canBypassDnd()) {
                    stillContainsChannelBypassDnd = true;
                    break;
                }
            }
            if (!stillContainsChannelBypassDnd) {
                r.priority = 0;
            }
        }
    }

    public boolean isApplicationMutedLocked(String packageName, int uid) {
        PreferencesHelper.PackagePreferences r = this.mPreferencesHelper.getOrCreatePackagePreferencesLocked(packageName, uid);
        return r.applicationInterruptibleState == 0;
    }

    public boolean setPackagesAllowedInZenMode(List<String> pkgs, int[] uids) {
        int size = pkgs != null ? pkgs.size() : 0;
        if (size == 0 && uids.length == 0) {
            removeAllPackagesAllowedInZenMode();
            return true;
        }
        if (size != uids.length) {
            VSlog.e(TAG, "size not matched, ignore update");
            return false;
        }
        synchronized (this.mPreferencesHelper.mLock) {
            List<String> keys = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                String pkg = pkgs.get(i);
                int uid = uids[i];
                PreferencesHelper.PackagePreferences r = this.mPreferencesHelper.getOrCreatePackagePreferencesLocked(pkg, uid);
                for (NotificationChannel c : r.channels.values()) {
                    c.setBypassDnd(true);
                }
                r.priority = 2;
                keys.add(pkg + "|" + uid);
            }
            int preferencesSize = this.mPreferencesHelper.mPackagePreferences.size();
            for (int i2 = 0; i2 < preferencesSize; i2++) {
                String key = (String) this.mPreferencesHelper.mPackagePreferences.keyAt(i2);
                PreferencesHelper.PackagePreferences p = (PreferencesHelper.PackagePreferences) this.mPreferencesHelper.mPackagePreferences.get(key);
                if (p != null && p.priority == 2 && !keys.contains(key)) {
                    p.priority = 0;
                    for (NotificationChannel c2 : p.channels.values()) {
                        c2.setBypassDnd(false);
                    }
                }
            }
        }
        this.mPreferencesHelper.updateCurrentUserHasChannelsBypassingDnd(1000, true);
        return true;
    }

    private void removeAllPackagesAllowedInZenMode() {
        synchronized (this.mPreferencesHelper.mLock) {
            int size = this.mPreferencesHelper.mPackagePreferences.size();
            for (int i = 0; i < size; i++) {
                String key = (String) this.mPreferencesHelper.mPackagePreferences.keyAt(i);
                PreferencesHelper.PackagePreferences p = (PreferencesHelper.PackagePreferences) this.mPreferencesHelper.mPackagePreferences.get(key);
                if (p != null && p.priority == 2) {
                    p.priority = 0;
                    for (NotificationChannel c : p.channels.values()) {
                        c.setBypassDnd(false);
                    }
                }
            }
        }
        this.mPreferencesHelper.updateCurrentUserHasChannelsBypassingDnd(1000, true);
    }

    public boolean removePackageAllowedInZenMode(String pkg, int uid) {
        boolean changed = false;
        synchronized (this.mPreferencesHelper.mLock) {
            PreferencesHelper.PackagePreferences r = this.mPreferencesHelper.getOrCreatePackagePreferencesLocked(pkg, uid);
            if (r.priority == 2) {
                r.priority = 0;
                changed = true;
            }
            for (NotificationChannel c : r.channels.values()) {
                if (c.canBypassDnd()) {
                    c.setBypassDnd(false);
                    changed = true;
                }
            }
        }
        this.mPreferencesHelper.updateCurrentUserHasChannelsBypassingDnd(1000, true);
        return changed;
    }

    public List<String> getPackagesAllowedInFocusMode() {
        List<String> packagesAllowedInFocusMode = new ArrayList<>();
        synchronized (this.mPreferencesHelper.mLock) {
            for (PreferencesHelper.PackagePreferences p : this.mPreferencesHelper.mPackagePreferences.values()) {
                if (p != null && p.priority == 2) {
                    packagesAllowedInFocusMode.add(p.uid + "::" + p.pkg);
                }
            }
        }
        return packagesAllowedInFocusMode;
    }

    public void populatePolicy(NotificationManager.Policy policy, NotificationManager.Policy newPolicy) {
        newPolicy.setName(policy.getName());
        newPolicy.setAutoFocus(policy.getAutoFocus());
        newPolicy.setAutomaticallyFocusFlags(policy.getAutomaticallyFocusFlags());
        newPolicy.setFocusMode(0);
        newPolicy.setColor(policy.getColor());
        newPolicy.setIcon(policy.getIcon());
        newPolicy.setNotAllowInterception(policy.isNotAllowInterception());
        newPolicy.setMediaMute(policy.shouldMediaMute());
        newPolicy.policyStatus = policy.policyStatus;
        newPolicy.allowedContactsForMessage = policy.allowedContactsForMessage;
        newPolicy.allowedContactsForCall = policy.allowedContactsForCall;
    }

    public boolean markApplicationRequestSecondlyInquiry(String pkg, int uid, int timesToAdd) {
        boolean z;
        synchronized (this.mPreferencesHelper.mLock) {
            checkTempPreferencesLocked(pkg, uid);
            this.mTempPreferences.inquiryTimes += timesToAdd;
            z = this.mTempPreferences.inquiryTimes < 3;
        }
        return z;
    }

    public boolean reachedMaxTimes(String pkg, int uid) {
        synchronized (this.mPreferencesHelper.mLock) {
            checkTempPreferencesLocked(pkg, uid);
            int times = this.mTempPreferences.inquiryTimes;
            boolean z = true;
            if (this.mCurrentMaxTimes != -1) {
                if (times < this.mCurrentMaxTimes) {
                    z = false;
                }
                return z;
            }
            if (times < 3) {
                z = false;
            }
            return z;
        }
    }

    private void checkTempPreferencesLocked(String pkg, int uid) {
        if (this.mTempPreferences == null || !this.mTempPreferences.pkg.equals(pkg) || this.mTempPreferences.uid != uid) {
            this.mTempPreferences = this.mPreferencesHelper.getOrCreatePackagePreferencesLocked(pkg, uid);
        }
    }

    public void setSpecialImportance(NotificationChannel existing, NotificationChannel updated) {
        setSpecialImportance(existing, updated, true);
    }

    public void setSpecialImportance(NotificationChannel existing, NotificationChannel updated, boolean isUpdate) {
        if ("ZEN_MODE_CHANNEL_UNLOCK".equals(existing.getId())) {
            existing.setImportance(1);
            existing.setImportanceLockedByCriticalDeviceFunction(IS_VOS);
        } else if ("ZEN_MODE_CHANNEL_LOCK".equals(existing.getId())) {
            existing.setImportance(IS_VOS ? 3 : 1);
            existing.setImportanceLockedByCriticalDeviceFunction(IS_VOS);
        } else if (isUpdate) {
            existing.setAppCreateImportance(updated.getImportance());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendBroadcastMainThread(String pkg, NotificationChannel channel, int uid) {
        Intent intent = new Intent(NOTIFY_CHILD_CHANNEL_CHANGED_ACTION);
        boolean hasValidSound = (channel.getSound() == null || Uri.EMPTY.equals(channel.getSound())) ? false : true;
        long importance = channel.getImportance();
        boolean isEnabled = importance > 0;
        boolean floatshow = importance >= 4;
        intent.putExtra("app_package", pkg);
        intent.putExtra("uid", uid);
        intent.putExtra("ci", channel.getId());
        intent.putExtra("cn", channel.getName());
        intent.putExtra("ci_value", isEnabled);
        intent.putExtra("cn_pre", importance);
        intent.putExtra("float_value", floatshow);
        intent.putExtra("voice_value", hasValidSound);
        intent.putExtra("shock_value", channel.shouldVibrate());
        VSlog.d(TAG, "notifyChildChannelChanged app_package = " + pkg + "ci = " + channel.getId() + "cn = " + ((Object) channel.getName()) + "ci_value = " + isEnabled + "cn_pre = " + importance + "float_value = " + floatshow + "voice_value = " + hasValidSound + "shock_value = " + channel.shouldVibrate());
        intent.setPackage("com.vivo.pushservice");
        this.mContext.sendBroadcast(intent, "com.vivo.push.permission.updatechannel");
    }

    public void notifyChildChannelChanged(final String pkg, final NotificationChannel channel, final int uid) {
        Handler.getMain().post(new Runnable() { // from class: com.android.server.notification.VivoPreferencesHelperImpl.1
            @Override // java.lang.Runnable
            public void run() {
                VivoPreferencesHelperImpl.this.sendBroadcastMainThread(pkg, channel, uid);
            }
        });
    }

    public boolean needNotifyChildChannelChanged(NotificationChannel old, NotificationChannel update) {
        if (old == null || update == null) {
            return false;
        }
        if (old.getImportance() != update.getImportance()) {
            return true;
        }
        boolean oldHasValidSound = (old.getSound() == null || Uri.EMPTY.equals(old.getSound())) ? false : true;
        boolean updateHasValidSound = (update.getSound() == null || Uri.EMPTY.equals(update.getSound())) ? false : true;
        return (oldHasValidSound == updateHasValidSound && old.shouldVibrate() == update.shouldVibrate()) ? false : true;
    }
}
