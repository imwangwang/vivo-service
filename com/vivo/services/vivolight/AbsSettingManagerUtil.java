package com.vivo.services.vivolight;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.Context;
import android.os.UserHandle;
import android.text.TextUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.vivolight.IncomingListUtil;
import com.vivo.services.vivolight.JsonParseUtil;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.function.Predicate;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public abstract class AbsSettingManagerUtil {
    public static final int EFFECT_TYPE_CUSTOM = 1;
    public static final int EFFECT_TYPE_DEFAULT = 0;
    private static final long INCOMING_ALL_PERSON = 0;
    private static final long INCOMING_CONTACT_PERSON = 1;
    private static final long INCOMING_OTHER_GROUP_OFFSET = 10;
    private static final long INCOMING_STARRED_PERSON = 2;
    public static final int MEDIA_LIGHT_TYPE_DYNAMIC = 0;
    public static final int MEDIA_LIGHT_TYPE_RHYTHM = 1;
    public static final int MEDIA_LIGHT_TYPE_SOOTHING = 2;
    public static final int MEDIA_LIST_ALL = 1;
    public static final int MEDIA_LIST_ALL_NO = 0;
    public static final int NOTIFICATION_LIST_ALL = 1;
    public static final int NOTIFICATION_LIST_ALL_NO = 1;
    public static final String TAG = "DynamicLight-FWSetting";
    public static final int TIME_LIMIT_BEGIN_HOUR = 7;
    public static final int TIME_LIMIT_BEGIN_MIN = 0;
    public static final int TIME_LIMIT_END_HOUR = 23;
    public static final int TIME_LIMIT_END_MIN = 0;
    public static final int TIME_LIMIT_MODE_ALL_DAY = 0;
    public static final int TIME_LIMIT_MODE_CUSTOM = 1;
    public final Context mContext;
    private final IncomingListUtil mIncomingListUtil;
    private NotificationManager mNotificationManager;
    public final VivoLightManagerService mService;
    public static final List<String> MUSCI_SUPPORT_APPS_LIST = new ArrayList<String>() { // from class: com.vivo.services.vivolight.AbsSettingManagerUtil.1
        {
            add("com.imusic.iting");
            add("com.changba");
            add("com.douban.radio");
            add("com.duomi.android");
            add("com.android.bbkmusic");
            add("com.kugou.android");
            add("cn.kuwo.player");
            add("cmccwm.mobilemusic");
            add("com.ting.mp3.android");
            add("com.tencent.qqmusic");
            add("com.tencent.karaoke");
            add("com.kugou.viper");
            add("com.netease.cloudmusic");
            add("com.blueocean.musicplayer");
            add("com.luna.music");
            add("com.xs.fm.lite");
            add("com.kugou.android.lite");
            add("com.kugou.android.ringtone");
            add("com.shoujiduoduo.ringtone");
            add("cn.wenyu.bodian");
            add("com.kuaiyin.player");
            add("com.shoujiduoduo.dj");
            add("com.kugou.android.ktvapp");
            add("com.rockets.chang");
            add("com.apple.android.music");
            add("com.ximalaya.ting.android");
            add("com.oaxee.ndfgychu");
            add("com.facetech.konking");
            add("com.kugou.android.elder");
        }
    };
    private static final List<String> MUSCI_SUPPORT_APPS_LIST_FX = new ArrayList<String>() { // from class: com.vivo.services.vivolight.AbsSettingManagerUtil.2
        {
            add("com.android.bbkmusic");
            add("com.spotify.music");
            add("com.zing.mp3");
            add("com.tencent.ibg.joox");
            add("com.moonvideo.android.resso");
            add("com.soundcloud.android");
            add("com.mmm.trebelmusic");
            add("com.shazam.android");
            add("com.kapp.youtube.final");
            add("com.atpc");
            add("com.google.android.apps.youtube.music");
            add("ht.nct");
            add("com.toto.jcyj.mvmix");
            add("com.tiktok.android.music");
            add("com.dywx.larkplayer");
            add("com.music.yt.download.iipuo");
            add("com.gmmstream.plern");
            add("chicmusic.freeyoutubemusic.lovemusic");
            add("com.freetunes.ringthreestudio");
            add("com.yy.musicfm.tw");
            add("com.downloaders.music.erton");
            add("com.netease.cloudmusic");
            add("com.onemusic.freeyoutubemusic.musicplayer");
            add("com.musicplayer.music.app");
            add("com.spotify.lite");
            add("cherish.androidgpmusic.free");
            add("com.tencent.qqmusic");
            add("com.bsbportal.music");
            add("com.jio.media.jiobeats");
            add("com.moonvideo.android.resso");
            add("com.gaana");
            add("musicplayer.playmusic.audioplayer");
            add("com.musicplayer.player.mp3player.white");
            add("com.amazon.mp3");
            add("media.music.musicplayer");
            add("com.apple.android.music");
        }
    };
    private static final List<String> VIDEO_SUPPORT_APPS_LIST_FX = new ArrayList<String>() { // from class: com.vivo.services.vivolight.AbsSettingManagerUtil.3
        {
            add("com.ss.android.ugc.trill");
            add("com.google.android.youtube");
        }
    };
    public final Object mLock = new Object();
    private HashMap<String, Integer> mMusicAppVol = new HashMap<>();
    public int mCurrentUserId = UserHandle.myUserId();
    public JsonParseUtil.ConfigParams mConfig = JsonParseUtil.ConfigParams.loadConfigParamsFromJsonFile(this.mCurrentUserId);
    private final CustomTimeLimtMode mCustomTimeLimit = new CustomTimeLimtMode();

    public AbsSettingManagerUtil(Context context, VivoLightManagerService service) throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
        this.mContext = context;
        this.mService = service;
        this.mIncomingListUtil = new IncomingListUtil(context);
        this.mNotificationManager = (NotificationManager) this.mContext.getSystemService("notification");
        pushAppListToNotificationManager(this.mConfig.notificationAppListMode, this.mConfig.notificationAppList);
        if (FeatureConfig.IS_EX_PROJECT) {
            for (int i = 0; i < MUSCI_SUPPORT_APPS_LIST_FX.size(); i++) {
                this.mMusicAppVol.put(MUSCI_SUPPORT_APPS_LIST_FX.get(i), 10);
            }
            return;
        }
        for (int i2 = 0; i2 < MUSCI_SUPPORT_APPS_LIST.size(); i2++) {
            this.mMusicAppVol.put(MUSCI_SUPPORT_APPS_LIST.get(i2), 10);
        }
    }

    private static boolean isBetween(int a, int b, int data) {
        return a <= data && data <= b;
    }

    private int pushAppListToNotificationManager(int flag, List<String> list) throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
        if (list == null) {
            return -1;
        }
        if (this.mNotificationManager == null) {
            this.mNotificationManager = (NotificationManager) this.mContext.getSystemService("notification");
        }
        if (this.mNotificationManager == null) {
            VSlog.e(TAG, "mNotificationManager null");
            return -1;
        }
        Class serviceCls = this.mNotificationManager.getClass();
        try {
            Method serviceMethod = serviceCls.getDeclaredMethod("setLightPackageList", Integer.TYPE, List.class);
            if (serviceMethod == null) {
                VSlog.e(TAG, "setLightPackageList serviceMethod null");
                return -1;
            }
            try {
                serviceMethod.invoke(this.mNotificationManager, Integer.valueOf(flag), list);
                return 0;
            } catch (IllegalAccessException e) {
                VSlog.e(TAG, "setLightPackageList invoke IllegalAccessException");
                return -1;
            } catch (IllegalArgumentException e2) {
                VSlog.e(TAG, "setLightPackageList invoke IllegalArgumentException");
                return -1;
            } catch (InvocationTargetException e3) {
                VSlog.e(TAG, "setLightPackageList invoke InvocationTargetException");
                return -1;
            }
        } catch (NoSuchMethodException e4) {
            VSlog.e(TAG, "setLightPackageList NoSuchMethodException");
            return -1;
        } catch (SecurityException e5) {
            VSlog.e(TAG, "setLightPackageList SecurityException");
            return -1;
        }
    }

    public int getCurrentMediaLightStyle() {
        return -1;
    }

    public void setMediaLightStyle(int level) {
    }

    public int getSceneEffectType(int id) {
        return 0;
    }

    public int getSceneEffectSubType(int id, int type) {
        return 0;
    }

    public int getSceneSelectColor(int id, int type, int subType) {
        return 0;
    }

    public int[] getSceneSupportColors(int id, int type, int subType) {
        return new int[0];
    }

    public void setEffectType(int id, int type) {
    }

    public void setEffectSubType(int id, int type, int subType) {
    }

    public int setSceneCollectColor(int id, int type, int subType, int colorIndex) {
        return -1;
    }

    public static List<String> getMediaAllSupportAppList() {
        List<String> list = new ArrayList<>();
        if (FeatureConfig.IS_EX_PROJECT) {
            list.addAll(MUSCI_SUPPORT_APPS_LIST_FX);
        } else {
            list.addAll(MUSCI_SUPPORT_APPS_LIST);
        }
        return list;
    }

    private static boolean filterMediaAppFx(final String pkg) {
        if (TextUtils.isEmpty(pkg)) {
            return false;
        }
        try {
            boolean isVideo = VIDEO_SUPPORT_APPS_LIST_FX.stream().anyMatch(new Predicate() { // from class: com.vivo.services.vivolight.AbsSettingManagerUtil$$ExternalSyntheticLambda0
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return pkg.contains((String) obj);
                }
            });
            boolean isMusic = isVideo ? false : MUSCI_SUPPORT_APPS_LIST_FX.stream().anyMatch(new Predicate() { // from class: com.vivo.services.vivolight.AbsSettingManagerUtil$$ExternalSyntheticLambda1
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return pkg.contains((String) obj);
                }
            });
            VSlog.d(TAG, "*TEMP* filterMediaAppFx, pkg=" + pkg + " vstatus=" + isVideo + " mstatus=" + isMusic);
            return isMusic || isVideo;
        } catch (Exception e) {
            VSlog.e(TAG, "filterMediaAppFx, " + e);
            return false;
        }
    }

    private static boolean filterMediaAppIn(final String pkg) {
        if (TextUtils.isEmpty(pkg)) {
            return false;
        }
        try {
            boolean isMusic = MUSCI_SUPPORT_APPS_LIST.stream().anyMatch(new Predicate() { // from class: com.vivo.services.vivolight.AbsSettingManagerUtil$$ExternalSyntheticLambda2
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return pkg.contains((String) obj);
                }
            });
            VSlog.d(TAG, "*TEMP* filterMediaApp, pkg=" + pkg + " mstatus=" + isMusic);
            return isMusic;
        } catch (Exception e) {
            VSlog.e(TAG, "filterMediaApp, " + e);
            return false;
        }
    }

    public static boolean filterMediaApp(String pkg) {
        if (FeatureConfig.IS_EX_PROJECT) {
            return filterMediaAppFx(pkg);
        }
        return filterMediaAppIn(pkg);
    }

    public boolean checkAndUpdateMusicAppSingleVol(String pkg, int vol) {
        if (pkg == null || !this.mMusicAppVol.containsKey(pkg)) {
            return false;
        }
        int vi = 10;
        Integer v = this.mMusicAppVol.get(pkg);
        if (v != null) {
            vi = v.intValue();
        }
        this.mMusicAppVol.put(pkg, Integer.valueOf(vol));
        if (vi != 0 && vol == 0) {
            return true;
        }
        if (vi != 0 || vol == 0) {
            return false;
        }
        return true;
    }

    public int getMusicAppVol(String pkg) {
        Integer v;
        if (pkg == null || (v = this.mMusicAppVol.get(pkg)) == null) {
            return 10;
        }
        int vol = v.intValue();
        return vol;
    }

    public void userChangeHandler(int userId) {
        this.mCurrentUserId = userId;
        this.mConfig = JsonParseUtil.ConfigParams.loadConfigParamsFromJsonFile(userId);
        resetTimelimitStatus();
        this.mIncomingListUtil.updateIncomingUserId(userId);
    }

    public int getBreathingLightOpenMode() {
        int i;
        synchronized (this.mLock) {
            i = this.mConfig.timeLimitMode;
        }
        return i;
    }

    public int[] getEffectiveStartTime() {
        int[] beginTimeLimit;
        synchronized (this.mLock) {
            beginTimeLimit = new int[]{this.mConfig.beginTimeHour, this.mConfig.beginTimeMin};
        }
        return beginTimeLimit;
    }

    public int[] getEffectiveEndTime() {
        int[] endTimeLimit;
        synchronized (this.mLock) {
            endTimeLimit = new int[]{this.mConfig.endTimeHour, this.mConfig.endTimeMin};
        }
        return endTimeLimit;
    }

    public void setBreathingLightOpenMode(int flag) {
        VSlog.d(TAG, "*TEMP* setBreathingLightOpenMode, mode=" + flag);
        synchronized (this.mLock) {
            int tempFlag = this.mConfig.timeLimitMode;
            this.mConfig.timeLimitMode = flag;
            if (tempFlag != this.mConfig.timeLimitMode) {
                onTimeLimitModeChange(flag);
                JsonParseUtil.ConfigParams.storeConfigParamsToJsonFile(this.mConfig, this.mCurrentUserId);
            }
        }
    }

    public void setEffectiveStartTime(int hour, int min) {
        VSlog.d(TAG, "*TEMP* setEffectiveStartTime, hour=" + hour + " min=" + min);
        synchronized (this.mLock) {
            if (isBetween(0, 23, hour) && isBetween(0, 59, min)) {
                int tempHour = this.mConfig.beginTimeHour;
                int tempMin = this.mConfig.beginTimeMin;
                this.mConfig.beginTimeHour = hour;
                this.mConfig.beginTimeMin = min;
                if (tempHour != hour || tempMin != min) {
                    onTimeLimitStartTimeChange(hour, min);
                    JsonParseUtil.ConfigParams.storeConfigParamsToJsonFile(this.mConfig, this.mCurrentUserId);
                }
            } else {
                VSlog.e(TAG, "Invalid time limit args, start_h:" + hour + " start_m:" + min);
            }
        }
    }

    public void setEffectiveEndTime(int hour, int min) {
        VSlog.d(TAG, "*TEMP* setEffectiveEndTime, hour=" + hour + " min=" + min);
        synchronized (this.mLock) {
            if (isBetween(0, 23, hour) && isBetween(0, 59, min)) {
                int tempHour = this.mConfig.endTimeHour;
                int tempMin = this.mConfig.endTimeMin;
                this.mConfig.endTimeHour = hour;
                this.mConfig.endTimeMin = min;
                if (tempHour != hour || tempMin != min) {
                    onTimeLimitEndTimeChange(hour, min);
                    JsonParseUtil.ConfigParams.storeConfigParamsToJsonFile(this.mConfig, this.mCurrentUserId);
                }
            } else {
                VSlog.e(TAG, "Invalid time limit args, end_h:" + hour + " end_m:" + min);
            }
        }
    }

    public long[] getTelecomGroupId() {
        long[] array;
        synchronized (this.mLock) {
            array = new long[this.mConfig.incomingGroupIdList.size()];
            for (int i = 0; i < this.mConfig.incomingGroupIdList.size(); i++) {
                array[i] = this.mConfig.incomingGroupIdList.get(i).longValue();
            }
        }
        return array;
    }

    public boolean shouldIgnoreIncoming(String number) {
        synchronized (this.mLock) {
            if (this.mConfig.incomingGroupIdList.size() <= 0) {
                VSlog.e(TAG, "Group id empty, ignore");
                return true;
            }
            if (this.mConfig.incomingGroupIdList.contains(0L)) {
                VSlog.d(TAG, "*TEMP* All person");
                return false;
            }
            if (this.mConfig.incomingGroupIdList.contains(1L)) {
                List<IncomingListUtil.IncomingRecord> list = this.mIncomingListUtil.queryIncomintRecord(number, false);
                if (list != null && list.size() > 0) {
                    VSlog.d(TAG, "*TEMP* Contact person going");
                    return false;
                }
                VSlog.e(TAG, "Contact person ignore");
                return true;
            }
            if (this.mConfig.incomingGroupIdList.contains(2L) && this.mConfig.incomingGroupIdList.size() == 1) {
                List<IncomingListUtil.IncomingRecord> list2 = this.mIncomingListUtil.queryIncomintRecord(number, false);
                if (list2 != null) {
                    for (int i = 0; i < list2.size(); i++) {
                        if (list2.get(i).starStatus == 1) {
                            VSlog.d(TAG, "*TEMP* star only star person going");
                            return false;
                        }
                    }
                }
                VSlog.e(TAG, "star only star person ignore, " + (list2 == null ? "null" : "no star"));
                return true;
            }
            List<IncomingListUtil.IncomingRecord> list3 = this.mIncomingListUtil.queryIncomintRecord(number, true);
            if (list3 == null) {
                VSlog.e(TAG, "list record null");
                return true;
            }
            for (int i2 = 0; i2 < this.mConfig.incomingGroupIdList.size(); i2++) {
                if (this.mConfig.incomingGroupIdList.get(i2).longValue() == 2) {
                    for (int j = 0; j < list3.size(); j++) {
                        if (list3.get(j).starStatus == 1) {
                            VSlog.d(TAG, "*TEMP* Other person star goning");
                            return false;
                        }
                    }
                } else {
                    for (int k = 0; k < list3.size(); k++) {
                        if (list3.get(k).groupIds != null && list3.get(k).groupIds.contains(Long.valueOf(this.mConfig.incomingGroupIdList.get(i2).longValue() - INCOMING_OTHER_GROUP_OFFSET))) {
                            VSlog.d(TAG, "*TEMP* Other person group goning");
                            return false;
                        }
                    }
                }
            }
            VSlog.e(TAG, "Other person ignore");
            return true;
        }
    }

    public void setTelecomGroupId(long[] data) {
        if (data == null) {
            VSlog.e(TAG, "setTelecomGroupId, data is null");
            return;
        }
        VSlog.d(TAG, "*TEMP* setTelecomGroupId, details=" + Arrays.toString(data));
        synchronized (this.mLock) {
            if (data.length == 0) {
                this.mConfig.incomingGroupIdList.clear();
            } else {
                this.mConfig.incomingGroupIdList.clear();
                for (long j : data) {
                    this.mConfig.incomingGroupIdList.add(Long.valueOf(j));
                }
            }
            JsonParseUtil.ConfigParams.storeConfigParamsToJsonFile(this.mConfig, this.mCurrentUserId);
        }
    }

    public int getNotificationAppListFlag() {
        int i;
        synchronized (this.mLock) {
            i = this.mConfig.notificationAppListMode;
        }
        return i;
    }

    public List<String> getNotificationAppList() {
        List<String> list;
        synchronized (this.mLock) {
            list = new ArrayList<>();
            list.addAll(this.mConfig.notificationAppList);
        }
        return list;
    }

    public boolean checkNotificationSupport(String tpkg) {
        synchronized (this.mLock) {
            if (this.mConfig.notificationAppListMode == 1) {
                return true;
            }
            if (tpkg == null) {
                VSlog.d(TAG, "invalid pkg");
                return false;
            }
            return this.mConfig.notificationAppList.contains(tpkg);
        }
    }

    public void setNotificationAppList(int flag, List<String> list) {
        VSlog.d(TAG, "*TEMP* setNotificationAppList flag=, " + flag + " list:" + (list == null ? "list null" : list.size() > 0 ? list.toString() : "no data"));
        synchronized (this.mLock) {
            this.mConfig.notificationAppListMode = flag;
            if (flag == 0) {
                if (list == null) {
                    this.mConfig.notificationAppList.clear();
                } else {
                    this.mConfig.notificationAppList.clear();
                    this.mConfig.notificationAppList.addAll(list);
                }
            }
            pushAppListToNotificationManager(this.mConfig.notificationAppListMode, this.mConfig.notificationAppList);
            JsonParseUtil.ConfigParams.storeConfigParamsToJsonFile(this.mConfig, this.mCurrentUserId);
        }
    }

    public int getMediaAppListFlag() {
        int i;
        synchronized (this.mLock) {
            i = this.mConfig.mediaAppListMode;
        }
        return i;
    }

    public List<String> getMediaAppList() {
        List<String> list;
        synchronized (this.mLock) {
            list = new ArrayList<>();
            list.addAll(this.mConfig.mediaAppList);
        }
        return list;
    }

    public void setMediaAppList(int flag, List<String> list) {
        VSlog.d(TAG, "*TEMP* setMediaAppList flag=, " + flag + " list:" + (list == null ? "list null" : list.size() > 0 ? list.toString() : "no data"));
        synchronized (this.mLock) {
            this.mConfig.mediaAppListMode = flag;
            if (flag == 0) {
                if (list == null) {
                    this.mConfig.mediaAppList.clear();
                } else {
                    this.mConfig.mediaAppList.clear();
                    this.mConfig.mediaAppList.addAll(list);
                }
            }
            JsonParseUtil.ConfigParams.storeConfigParamsToJsonFile(this.mConfig, this.mCurrentUserId);
        }
        this.mService.flushLightStatus(710);
    }

    public boolean checkMediaSupport(String pkg, int uid) {
        if (pkg == null) {
            return false;
        }
        synchronized (this.mLock) {
            if (this.mConfig.mediaAppListMode == 1) {
                return filterMediaApp(pkg);
            }
            String tpkg = pkg + VivoWmsFoldUiUtil.COLON_SEPARATOR + uid;
            VSlog.d(TAG, "tpkg = " + tpkg);
            for (int i = 0; i < this.mConfig.mediaAppList.size(); i++) {
                VSlog.d(TAG, "tpkg details = " + this.mConfig.mediaAppList.get(i));
                if (this.mConfig.mediaAppList.get(i).endsWith(tpkg)) {
                    return true;
                }
            }
            return false;
        }
    }

    public boolean getTimelimitStatus() {
        if (this.mConfig.timeLimitMode == 0) {
            return true;
        }
        return this.mCustomTimeLimit.getTimelimitStatus().booleanValue();
    }

    public void resetTimelimitStatus() {
        this.mCustomTimeLimit.onStop();
        if (isBetween(0, 23, this.mConfig.beginTimeHour) && isBetween(0, 59, this.mConfig.beginTimeMin) && isBetween(0, 23, this.mConfig.endTimeHour) && isBetween(0, 59, this.mConfig.endTimeMin)) {
            this.mCustomTimeLimit.onStart(LocalTime.of(this.mConfig.beginTimeHour, this.mConfig.beginTimeMin, 0), LocalTime.of(this.mConfig.endTimeHour, this.mConfig.endTimeMin, 0));
        } else {
            VSlog.e(TAG, "Invalid time limit reset params, b_hour:" + this.mConfig.beginTimeHour + " b_min:" + this.mConfig.beginTimeMin + " e_hour:" + this.mConfig.endTimeHour + " e_min:" + this.mConfig.endTimeMin);
        }
    }

    private void onTimeLimitModeChange(int mode) {
        if (mode == 1) {
            if (isBetween(0, 23, this.mConfig.beginTimeHour) && isBetween(0, 59, this.mConfig.beginTimeMin) && isBetween(0, 23, this.mConfig.endTimeHour) && isBetween(0, 59, this.mConfig.endTimeMin)) {
                this.mCustomTimeLimit.onStart(LocalTime.of(this.mConfig.beginTimeHour, this.mConfig.beginTimeMin, 0), LocalTime.of(this.mConfig.endTimeHour, this.mConfig.endTimeMin, 0));
                return;
            } else {
                VSlog.e(TAG, "Invalid time limit mode params, b_hour:" + this.mConfig.beginTimeHour + " b_min:" + this.mConfig.beginTimeMin + " e_hour:" + this.mConfig.endTimeHour + " e_min:" + this.mConfig.endTimeMin);
                return;
            }
        }
        if (mode == 0) {
            this.mCustomTimeLimit.onStop();
            this.mCustomTimeLimit.updateAllDayStatus();
            this.mService.flushLightStatus();
            return;
        }
        VSlog.e(TAG, "Invalid timelimit mode " + mode);
    }

    private void onTimeLimitStartTimeChange(int hour, int min) {
        if (isBetween(0, 23, hour) && isBetween(0, 59, min)) {
            this.mCustomTimeLimit.onCustomStartTimeChanged(LocalTime.of(hour, min, 0));
        } else {
            VSlog.e(TAG, "Invalid time limit s params, hour:" + hour + " min:" + min);
        }
    }

    private void onTimeLimitEndTimeChange(int hour, int min) {
        if (isBetween(0, 23, hour) && isBetween(0, 59, min)) {
            this.mCustomTimeLimit.onCustomEndTimeChanged(LocalTime.of(hour, min, 0));
        } else {
            VSlog.e(TAG, "Invalid time limit e params, hour:" + hour + " min:" + min);
        }
    }

    private final class CustomTimeLimtMode implements AlarmManager.OnAlarmListener {
        private Boolean isTimeLimit = false;
        private final Object mAlarmLock = new Object();
        private final AlarmManager mAlarmManager;
        private LocalTime mEndTime;
        private LocalTime mStartTime;

        CustomTimeLimtMode() {
            this.mAlarmManager = (AlarmManager) AbsSettingManagerUtil.this.mContext.getSystemService("alarm");
        }

        public void onStart(LocalTime startTime, LocalTime endTime) {
            synchronized (this.mAlarmLock) {
                this.mStartTime = startTime;
                this.mEndTime = endTime;
                updateTimeLimitStatus();
            }
        }

        public void onStop() {
            synchronized (this.mAlarmLock) {
                this.mAlarmManager.cancel(this);
            }
        }

        public void onCustomStartTimeChanged(LocalTime startTime) {
            synchronized (this.mAlarmLock) {
                this.mStartTime = startTime;
                updateTimeLimitStatus();
            }
        }

        public void onCustomEndTimeChanged(LocalTime endTime) {
            synchronized (this.mAlarmLock) {
                this.mEndTime = endTime;
                updateTimeLimitStatus();
            }
        }

        public void updateAllDayStatus() {
            synchronized (this.mAlarmLock) {
                this.isTimeLimit = true;
            }
        }

        public Boolean getTimelimitStatus() {
            Boolean bool;
            synchronized (this.mAlarmLock) {
                bool = this.isTimeLimit;
            }
            return bool;
        }

        @Override // android.app.AlarmManager.OnAlarmListener
        public void onAlarm() {
            VSlog.d(AbsSettingManagerUtil.TAG, "onAlarm");
            synchronized (this.mAlarmLock) {
                updateTimeLimitStatus();
            }
        }

        private void updateTimeLimitStatus() {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime start = getDateTimeBefore(this.mStartTime, now);
            LocalDateTime end = getDateTimeAfter(this.mEndTime, start);
            boolean activate = now.isBefore(end);
            VSlog.d(AbsSettingManagerUtil.TAG, "now-" + now + " start-" + start + " end-" + end + " activate-" + activate);
            if (this.isTimeLimit == null || this.isTimeLimit.booleanValue() != activate) {
                this.isTimeLimit = Boolean.valueOf(activate);
                AbsSettingManagerUtil.this.mService.flushLightStatus();
            }
            updateNextAlarm(Boolean.valueOf(activate), now);
        }

        /* JADX WARN: Type inference failed for: r1v1, types: [java.time.ZonedDateTime] */
        private void updateNextAlarm(Boolean activated, LocalDateTime now) {
            if (activated != null) {
                LocalDateTime next = activated.booleanValue() ? getDateTimeAfter(this.mEndTime, now) : getDateTimeAfter(this.mStartTime, now);
                long millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
                this.mAlarmManager.setExact(0, millis, VivoLightManagerService.TAG, this, null);
            }
        }

        private static LocalDateTime getDateTimeBefore(LocalTime localTime, LocalDateTime compareTime) {
            LocalDateTime ldt = LocalDateTime.of(compareTime.getYear(), compareTime.getMonth(), compareTime.getDayOfMonth(), localTime.getHour(), localTime.getMinute());
            return ldt.isAfter(compareTime) ? ldt.minusDays(1L) : ldt;
        }

        private static LocalDateTime getDateTimeAfter(LocalTime localTime, LocalDateTime compareTime) {
            LocalDateTime ldt = LocalDateTime.of(compareTime.getYear(), compareTime.getMonth(), compareTime.getDayOfMonth(), localTime.getHour(), localTime.getMinute());
            return ldt.isBefore(compareTime) ? ldt.plusDays(1L) : ldt;
        }
    }
}
