package com.android.server.accessibility;

import android.R;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.ComponentInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.UserHandle;
import android.provider.Settings;
import android.view.accessibility.AccessibilityManager;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import java.util.List;

/* loaded from: classes.dex */
public class VivoAccessibilityNotificationManagerImpl {
    private static final String ACCESSIBILITY_MENU_CHANNELID = "accessibility_menu";
    private static final int ACCESSIBILITY_NOTIFICATION_ACCESSIBILITY_MEUN_ID = 1113;
    private static final int ACCESSIBILITY_NOTIFICATION_CLICK_RESPONSE_ID = 1202;
    private static final String ACCESSIBILITY_NOTIFICATION_DISPLAY_DALTONIZER_ACTION = "com.android.settings.ACCESSIBILITY_COLOR_SPACE_SETTINGS";
    private static final int ACCESSIBILITY_NOTIFICATION_DISPLAY_DALTONIZER_ID = 1117;
    private static final String ACCESSIBILITY_NOTIFICATION_DISPLAY_DARK_ACTION = "android.settings.REDUCE_BRIGHT_COLORS_SETTINGS";
    private static final int ACCESSIBILITY_NOTIFICATION_DISPLAY_DARK_ID = 1119;
    private static final String ACCESSIBILITY_NOTIFICATION_DISPLAY_INVERSION_ACTION = "vivo.settings.ACCESSIBILITY_INVERTION_SETTINGS";
    private static final int ACCESSIBILITY_NOTIFICATION_DISPLAY_INVERSION_ID = 1118;
    private static final String ACCESSIBILITY_NOTIFICATION_DISPLAY_MAGNIFICATION_ACTION = "vivo.settings.ACCESSIBILITY_MAGNIFICATION_SETTINGS";
    private static final int ACCESSIBILITY_NOTIFICATION_DISPLAY_MAGNIFICATION_ID = 1116;
    private static final int ACCESSIBILITY_NOTIFICATION_GROUP_SUMMRY = 1200;
    private static final int ACCESSIBILITY_NOTIFICATION_IGNORE_REPEATED_TOUCH_ID = 1201;
    private static final String ACCESSIBILITY_NOTIFICATION_LONG_PRESS_ACTION = "android.settings.ACCESSIBILITY_SETTINGS";
    private static final int ACCESSIBILITY_NOTIFICATION_LONG_PRESS_ID = 1114;
    private static final int ACCESSIBILITY_NOTIFICATION_SELECT_TO_SPEAK_ID = 1112;
    private static final String ACCESSIBILITY_NOTIFICATION_SRCEEN_TOUCH = "vivo.settings.ACCESSIBILITY_SCREEN_TOUCH";
    private static final String ACCESSIBILITY_NOTIFICATION_WAIT_TIME_ACTION = "vivo.settings.ACCESSIBILITY_CONTROL_TIMEOUT_SETTINGS";
    private static final int ACCESSIBILITY_NOTIFICATION_WAIT_TIME_ID = 1115;
    private static final String CLICK_RESPONSE_CHANNELID = "click_response";
    private static final int CLICK_RESPONSE_MIN_TIME = 0;
    private static final String CUSTOM_NOTIFICATION_PRIORITY_KEY = "notification_priority_key";
    private static final int CUSTOM_NOTIFICATION_PRIORITY_VALUE = 5;
    private static final String DISPLAY_DALTONZER_CHANNELID = "display_daltonzer";
    private static final String DISPLAY_DRAK_CHANNELID = "display_dark";
    private static final String DISPLAY_INVERSION_CHANNELID = "display_inversion";
    private static final String DISPLAY_MAG_CHANNELID = "display_mag";
    private static final String EXTRA_ANIMATED_IMAGE_RES = "animated_image_res";
    private static final String EXTRA_CHECKED = "checked";
    private static final String EXTRA_COMPONENT_NAME = "component_name";
    private static final String EXTRA_HTML_DESCRIPTION = "html_description";
    private static final String EXTRA_PREFERENCE_KEY = "preference_key";
    private static final String EXTRA_RESOLVE_INFO = "resolve_info";
    private static final String EXTRA_SETTINGS_COMPONENT_NAME = "settings_component_name";
    private static final String EXTRA_SETTINGS_TITLE = "settings_title";
    public static final String EXTRA_SHOW_FRAGMENT_ARGUMENTS = ":settings:show_fragment_args";
    public static final String EXTRA_SHOW_FRAGMENT_CLICk_RESPONSE = "click_response_timeout_preference";
    public static final String EXTRA_SHOW_FRAGMENT_KEY = ":settings:fragment_args_key";
    public static final String EXTRA_SHOW_FRAGMENT_PRESS_VALUE = "select_long_press_timeout_preference";
    public static final String EXTRA_SHOW_FRAGMENT_REPEAT_TOUCH = "accessibility_ignore_touches_preference";
    private static final String EXTRA_TITLE = "title";
    private static final String FUNCTION_ACCESSIBILITY_MAG = "com.android.server.accessibility.MagnificationController";
    private static final String FUNCTION_ACCESSIBILITY_MENU = "com.google.android.marvin.talkback/com.google.android.accessibility.accessibilitymenu.AccessibilityMenuService";
    private static final String FUNCTION_ACCESSIBILITY_SELECT_TO_SPEAK = "com.google.android.marvin.talkback/com.google.android.accessibility.selecttospeak.SelectToSpeakService";
    public static final String GROUP_ID = "accessibility_notification";
    private static final String LONG_PRESS_CHANNELID = "long_press";
    private static final String NOTIFICATION_DO_CLOSE = "vivo_accessibility_notification_do_close";
    private static final String NOTIFICATION_NOT_SHOW = "vivo_accessibility_notification_not_show";
    private static final String NOTIFICATION_SHOW_KEY = "vivo_accessibility_notification_show_channelid";
    public static final String REDUCE_BRIGHT_COLORS_ACTIVATED = "reduce_bright_colors_activated";
    private static final int REPEATED_TOUCH_MIN_TIME = 0;
    private static final String REPEAT_TOUCH_CHANNELID = "repeat_touch";
    private static final String SELECT_TO_SPEAK_CHANNELID = "select_to_speak";
    private static final String SUPPORT_CUSTOM_NOTIFICATION_PRIORITY = "support_custom_notification_priority";
    private static final String TAG = "VivoAccessibilityNotificationManagerImpl";
    private static final int TOUCH_PRESS_DELAY_MIN_TIME = 400;
    public static final String VIVO_CLICK_RESPONSE = "click_response_time";
    public static final String VIVO_IGNORE_REPEATED_TOUCH = "vivo_ignore_repeated_touches";
    private static final String WAIT_TIME_CHANNELID = "wait_time";
    private AccessibilityManager mAccessibilityManager;
    private AccessibilityServiceInfo mAccessibilityServiceInfo;
    private Context mContext;
    private NotificationManager mNotificationManager;
    private String mPreFounction;
    private boolean mPreMagEnabled = false;
    private int mPrePressDelayTimeValue = -1;
    private int mPreWaitTimeValue = -1;
    private boolean isGroupSummaryShow = false;
    private int mCurrentUserId = 0;
    private int mPreRepeatedTouchValue = -1;
    private int mPreClickResponseValue = -1;

    public VivoAccessibilityNotificationManagerImpl(Context context, Handler handler) {
        this.mContext = context;
        this.mNotificationManager = (NotificationManager) this.mContext.getSystemService("notification");
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.LOCALE_CHANGED");
        intentFilter.addAction(NOTIFICATION_NOT_SHOW);
        intentFilter.addAction(NOTIFICATION_DO_CLOSE);
        this.mContext.registerReceiver(new AccessibilityNotificationReceiver(), intentFilter, 4);
        this.mAccessibilityManager = (AccessibilityManager) context.getSystemService("accessibility");
        new AccessibilityNotificationContentObserver(handler).register(this.mContext.getContentResolver());
    }

    private String getShortCutAndButtonValue() {
        String buttonValue = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "accessibility_button_targets", this.mCurrentUserId);
        String ShortCutValue = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "accessibility_shortcut_target_service", this.mCurrentUserId);
        if (buttonValue == null && ShortCutValue == null) {
            return null;
        }
        if (buttonValue == null) {
            return ShortCutValue;
        }
        if (ShortCutValue == null) {
            return buttonValue;
        }
        return buttonValue + ShortCutValue;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateShortCutNotification(boolean isUserDone) throws Resources.NotFoundException {
        String value = getShortCutAndButtonValue();
        boolean isNeedHideAccesssibilityMenu = false;
        boolean isMagEnabled = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "accessibility_display_magnification_enabled", -1, this.mCurrentUserId) == 1;
        boolean isNeedShowMag = (!isUserDone || ((!(this.mPreFounction == null || this.mPreFounction.contains(FUNCTION_ACCESSIBILITY_MAG)) || this.mPreFounction == null) && !this.mPreMagEnabled)) && ((value != null && value.contains(FUNCTION_ACCESSIBILITY_MAG)) || isMagEnabled);
        boolean isNeedHideMag = (value == null || !(value == null || value.contains(FUNCTION_ACCESSIBILITY_MAG))) && !isMagEnabled;
        boolean isNeedShowSelectToSpeak = (!isUserDone || (!(this.mPreFounction == null || this.mPreFounction.contains(FUNCTION_ACCESSIBILITY_SELECT_TO_SPEAK)) || this.mPreFounction == null)) && value != null && value.contains(FUNCTION_ACCESSIBILITY_SELECT_TO_SPEAK);
        boolean isNeedHideSelectToSpeak = value == null || !(value == null || value.contains(FUNCTION_ACCESSIBILITY_SELECT_TO_SPEAK));
        boolean isNeedShowAccesssibilityMenu = (!isUserDone || (!(this.mPreFounction == null || this.mPreFounction.contains(FUNCTION_ACCESSIBILITY_MENU)) || this.mPreFounction == null)) && value != null && value.contains(FUNCTION_ACCESSIBILITY_MENU);
        if (value == null || (value != null && !value.contains(FUNCTION_ACCESSIBILITY_MENU))) {
            isNeedHideAccesssibilityMenu = true;
        }
        this.mPreFounction = value;
        this.mPreMagEnabled = isMagEnabled;
        updateAccessibilityMenuNotification(isNeedShowAccesssibilityMenu, isNeedHideAccesssibilityMenu, isUserDone);
        updateMagNotification(isNeedShowMag, isNeedHideMag, isUserDone);
        updateSelectToSpeakNotification(isNeedShowSelectToSpeak, isNeedHideSelectToSpeak, isUserDone);
    }

    private void updateMagNotification(boolean isNeedShowMag, boolean isNeedHideMag, boolean isUserDone) throws Resources.NotFoundException {
        if (isNeedShowMag && isNeedShowNotificationForDelete(isUserDone, DISPLAY_MAG_CHANNELID)) {
            Resources resources = this.mContext.getResources();
            String title = resources.getString(51249190);
            String content = resources.getString(51249189);
            String commonTitle = resources.getString(51249182);
            String lastTitle = String.format(commonTitle, title);
            createNotificationChannel(DISPLAY_MAG_CHANNELID, title);
            PendingIntent pendingIntent = getPendingIntentByAction(ACCESSIBILITY_NOTIFICATION_DISPLAY_MAGNIFICATION_ACTION);
            showAccessibilityNotification(lastTitle, content, ACCESSIBILITY_NOTIFICATION_DISPLAY_MAGNIFICATION_ID, DISPLAY_MAG_CHANNELID, pendingIntent);
            return;
        }
        if (isNeedHideMag) {
            hideAccessibilityNotification(ACCESSIBILITY_NOTIFICATION_DISPLAY_MAGNIFICATION_ID, DISPLAY_MAG_CHANNELID);
        }
    }

    public void updateSelectToSpeakNotification(boolean isNeedShowSelectToSpeak, boolean isNeedHideSelectToSpeak, boolean isUserDone) throws Resources.NotFoundException {
        if (isNeedShowSelectToSpeak && isNeedShowNotificationForDelete(isUserDone, SELECT_TO_SPEAK_CHANNELID)) {
            Resources resources = this.mContext.getResources();
            String title = resources.getString(51249186);
            String content = resources.getString(51249185);
            String commonTitle = resources.getString(51249182);
            String lastTitle = String.format(commonTitle, title);
            createNotificationChannel(SELECT_TO_SPEAK_CHANNELID, title);
            PendingIntent pendingIntent = getPendingIntentByServiceInfo(getTargetAccessibilityServiceInfo(FUNCTION_ACCESSIBILITY_SELECT_TO_SPEAK), 1000);
            showAccessibilityNotification(lastTitle, content, ACCESSIBILITY_NOTIFICATION_SELECT_TO_SPEAK_ID, SELECT_TO_SPEAK_CHANNELID, pendingIntent);
            return;
        }
        if (isNeedHideSelectToSpeak) {
            hideAccessibilityNotification(ACCESSIBILITY_NOTIFICATION_SELECT_TO_SPEAK_ID, SELECT_TO_SPEAK_CHANNELID);
        }
    }

    public void updateAccessibilityMenuNotification(boolean isNeedShowAccesssibilityMenu, boolean isNeedHideAccesssibilityMenu, boolean isUserDone) throws Resources.NotFoundException {
        if (isNeedShowAccesssibilityMenu && isNeedShowNotificationForDelete(isUserDone, ACCESSIBILITY_MENU_CHANNELID)) {
            Resources resources = this.mContext.getResources();
            String title = resources.getString(51249179);
            String content = resources.getString(51249178);
            String commonTitle = resources.getString(51249182);
            String lastTitle = String.format(commonTitle, title);
            createNotificationChannel(ACCESSIBILITY_MENU_CHANNELID, title);
            PendingIntent pendingIntent = getPendingIntentByServiceInfo(getTargetAccessibilityServiceInfo(FUNCTION_ACCESSIBILITY_MENU), 0);
            showAccessibilityNotification(lastTitle, content, ACCESSIBILITY_NOTIFICATION_ACCESSIBILITY_MEUN_ID, ACCESSIBILITY_MENU_CHANNELID, pendingIntent);
            return;
        }
        if (isNeedHideAccesssibilityMenu) {
            hideAccessibilityNotification(ACCESSIBILITY_NOTIFICATION_ACCESSIBILITY_MEUN_ID, ACCESSIBILITY_MENU_CHANNELID);
        }
    }

    public void updateDisplayDarkNotification(boolean isUserDone) throws Resources.NotFoundException {
        boolean isNeedShow = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), REDUCE_BRIGHT_COLORS_ACTIVATED, -1, this.mCurrentUserId) == 1 && isNeedShowNotificationForDelete(isUserDone, DISPLAY_DRAK_CHANNELID);
        if (isNeedShow) {
            Resources resources = this.mContext.getResources();
            String title = resources.getString(51249177);
            String content = resources.getString(51249174);
            String commonTitle = resources.getString(51249182);
            String lastTitle = String.format(commonTitle, title);
            createNotificationChannel(DISPLAY_DRAK_CHANNELID, title);
            PendingIntent pendingIntent = getPendingIntentByAction(ACCESSIBILITY_NOTIFICATION_DISPLAY_DARK_ACTION);
            showAccessibilityNotification(lastTitle, content, ACCESSIBILITY_NOTIFICATION_DISPLAY_DARK_ID, DISPLAY_DRAK_CHANNELID, pendingIntent);
            return;
        }
        hideAccessibilityNotification(ACCESSIBILITY_NOTIFICATION_DISPLAY_DARK_ID, DISPLAY_DRAK_CHANNELID);
    }

    public void updateDisplayInversionNotification(boolean isUserDone) throws Resources.NotFoundException {
        boolean isNeedShow = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "accessibility_display_inversion_enabled", -1, this.mCurrentUserId) == 1 && isNeedShowNotificationForDelete(isUserDone, DISPLAY_INVERSION_CHANNELID);
        if (isNeedShow) {
            Resources resources = this.mContext.getResources();
            String title = resources.getString(51249176);
            String content = resources.getString(51249174);
            String commonTitle = resources.getString(51249182);
            String lastTitle = String.format(commonTitle, title);
            createNotificationChannel(DISPLAY_INVERSION_CHANNELID, title);
            PendingIntent pendingIntent = getPendingIntentByAction(ACCESSIBILITY_NOTIFICATION_DISPLAY_INVERSION_ACTION);
            showAccessibilityNotification(lastTitle, content, ACCESSIBILITY_NOTIFICATION_DISPLAY_INVERSION_ID, DISPLAY_INVERSION_CHANNELID, pendingIntent);
            return;
        }
        hideAccessibilityNotification(ACCESSIBILITY_NOTIFICATION_DISPLAY_INVERSION_ID, DISPLAY_INVERSION_CHANNELID);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateDisplayDaltonizerNotification(boolean isUserDone) throws Resources.NotFoundException {
        boolean isNeedShow = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "accessibility_display_daltonizer_enabled", -1, this.mCurrentUserId) == 1 && isNeedShowNotificationForDelete(isUserDone, DISPLAY_DALTONZER_CHANNELID);
        if (isNeedShow) {
            Resources resources = this.mContext.getResources();
            String title = resources.getString(51249175);
            String content = resources.getString(51249174);
            String commonTitle = resources.getString(51249182);
            String lastTitle = String.format(commonTitle, title);
            createNotificationChannel(DISPLAY_DALTONZER_CHANNELID, title);
            PendingIntent pendingIntent = getPendingIntentByAction(ACCESSIBILITY_NOTIFICATION_DISPLAY_DALTONIZER_ACTION);
            showAccessibilityNotification(lastTitle, content, ACCESSIBILITY_NOTIFICATION_DISPLAY_DALTONIZER_ID, DISPLAY_DALTONZER_CHANNELID, pendingIntent);
            return;
        }
        hideAccessibilityNotification(ACCESSIBILITY_NOTIFICATION_DISPLAY_DALTONIZER_ID, DISPLAY_DALTONZER_CHANNELID);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePressDelayNotification(boolean isUserDone) throws Resources.NotFoundException {
        int value = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "long_press_timeout", -1, this.mCurrentUserId);
        boolean isNeedShow = (!isUserDone && value > 400 && isNeedShowNotificationForDelete(isUserDone, LONG_PRESS_CHANNELID)) || (isUserDone && value > 400 && (!(this.mPrePressDelayTimeValue == value || isKeyContainsNotificationId(LONG_PRESS_CHANNELID)) || this.mPrePressDelayTimeValue <= 400));
        boolean isNeedHide = value == 400;
        this.mPrePressDelayTimeValue = value;
        if (isNeedShow) {
            Resources resources = this.mContext.getResources();
            String title = resources.getString(51249184);
            String content = resources.getString(51249183);
            String commonTitle = resources.getString(51249182);
            String lastTitle = String.format(commonTitle, title);
            createNotificationChannel(LONG_PRESS_CHANNELID, title);
            PendingIntent pendingIntent = getPendingIntentByAction(ACCESSIBILITY_NOTIFICATION_SRCEEN_TOUCH, EXTRA_SHOW_FRAGMENT_PRESS_VALUE, ACCESSIBILITY_NOTIFICATION_LONG_PRESS_ID);
            showAccessibilityNotification(lastTitle, content, ACCESSIBILITY_NOTIFICATION_LONG_PRESS_ID, LONG_PRESS_CHANNELID, pendingIntent);
            return;
        }
        if (isNeedHide) {
            hideAccessibilityNotification(ACCESSIBILITY_NOTIFICATION_LONG_PRESS_ID, LONG_PRESS_CHANNELID);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateRepeatTouchNotification(boolean isUserDone) throws Resources.NotFoundException {
        int value = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VIVO_IGNORE_REPEATED_TOUCH, -1, this.mCurrentUserId);
        boolean isNeedShow = (!isUserDone && value > 0 && isNeedShowNotificationForDelete(isUserDone, REPEAT_TOUCH_CHANNELID)) || (isUserDone && value > 0 && (!(this.mPreRepeatedTouchValue == value || isKeyContainsNotificationId(REPEAT_TOUCH_CHANNELID)) || this.mPreRepeatedTouchValue <= 0));
        boolean isNeedHide = value == 0;
        this.mPreRepeatedTouchValue = value;
        VLog.d(TAG, "value =" + value);
        if (isNeedShow) {
            Resources resources = this.mContext.getResources();
            String title = resources.getString(51249188);
            String content = resources.getString(51249187);
            String commonTitle = resources.getString(51249182);
            String lastTitle = String.format(commonTitle, title);
            createNotificationChannel(REPEAT_TOUCH_CHANNELID, title);
            PendingIntent pendingIntent = getPendingIntentByAction(ACCESSIBILITY_NOTIFICATION_SRCEEN_TOUCH, EXTRA_SHOW_FRAGMENT_REPEAT_TOUCH, ACCESSIBILITY_NOTIFICATION_IGNORE_REPEATED_TOUCH_ID);
            showAccessibilityNotification(lastTitle, content, ACCESSIBILITY_NOTIFICATION_IGNORE_REPEATED_TOUCH_ID, REPEAT_TOUCH_CHANNELID, pendingIntent);
            return;
        }
        if (isNeedHide) {
            hideAccessibilityNotification(ACCESSIBILITY_NOTIFICATION_IGNORE_REPEATED_TOUCH_ID, REPEAT_TOUCH_CHANNELID);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateWaitTimeNotification(boolean isUserDone) throws Resources.NotFoundException {
        int value = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "accessibility_interactive_ui_timeout_ms", -1, this.mCurrentUserId);
        boolean isNeedShow = (!isUserDone && value > 0 && isNeedShowNotificationForDelete(isUserDone, WAIT_TIME_CHANNELID)) || (isUserDone && value > 0 && (!(this.mPreWaitTimeValue == value || isKeyContainsNotificationId(WAIT_TIME_CHANNELID)) || this.mPreWaitTimeValue <= 0));
        boolean isNeedHide = value == 0;
        this.mPreWaitTimeValue = value;
        if (isNeedShow) {
            Resources resources = this.mContext.getResources();
            String title = resources.getString(51249173);
            String content = resources.getString(51249172);
            String commonTitle = resources.getString(51249182);
            String lastTitle = String.format(commonTitle, title);
            createNotificationChannel(WAIT_TIME_CHANNELID, title);
            PendingIntent pendingIntent = getPendingIntentByAction(ACCESSIBILITY_NOTIFICATION_WAIT_TIME_ACTION);
            showAccessibilityNotification(lastTitle, content, ACCESSIBILITY_NOTIFICATION_WAIT_TIME_ID, WAIT_TIME_CHANNELID, pendingIntent);
            return;
        }
        if (isNeedHide) {
            hideAccessibilityNotification(ACCESSIBILITY_NOTIFICATION_WAIT_TIME_ID, WAIT_TIME_CHANNELID);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateClickResponseNotification(boolean isUserDone) throws Resources.NotFoundException {
        int value = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VIVO_CLICK_RESPONSE, -1, this.mCurrentUserId);
        boolean isNeedShow = (!isUserDone && value > 0 && isNeedShowNotificationForDelete(isUserDone, CLICK_RESPONSE_CHANNELID)) || (isUserDone && value > 0 && (!(this.mPreClickResponseValue == value || isKeyContainsNotificationId(CLICK_RESPONSE_CHANNELID)) || this.mPreClickResponseValue <= 0));
        boolean isNeedHide = value == 0;
        this.mPreClickResponseValue = value;
        VLog.d(TAG, "value =" + value);
        if (isNeedShow) {
            Resources resources = this.mContext.getResources();
            String title = resources.getString(51249198);
            String content = resources.getString(51249197);
            String commonTitle = resources.getString(51249182);
            String lastTitle = String.format(commonTitle, title);
            createNotificationChannel(CLICK_RESPONSE_CHANNELID, title);
            PendingIntent pendingIntent = getPendingIntentByAction(ACCESSIBILITY_NOTIFICATION_SRCEEN_TOUCH, EXTRA_SHOW_FRAGMENT_CLICk_RESPONSE, ACCESSIBILITY_NOTIFICATION_CLICK_RESPONSE_ID);
            showAccessibilityNotification(lastTitle, content, ACCESSIBILITY_NOTIFICATION_CLICK_RESPONSE_ID, CLICK_RESPONSE_CHANNELID, pendingIntent);
            return;
        }
        if (isNeedHide) {
            hideAccessibilityNotification(ACCESSIBILITY_NOTIFICATION_CLICK_RESPONSE_ID, CLICK_RESPONSE_CHANNELID);
        }
    }

    private Notification.Builder getSettingsNotificationBuild(String title, String content, String channelId, PendingIntent intent, int id) {
        Bundle bundle = new Bundle();
        bundle.putString("android.substName", this.mContext.getResources().getString(51249485));
        if (isSupportCustomNotificationPriority()) {
            bundle.putInt(CUSTOM_NOTIFICATION_PRIORITY_KEY, 5);
        }
        bundle.putParcelable("vivo.summaryIconResBitmap", drawableToBitamp(getAppIcon("com.android.settings")));
        Notification.Builder builder = new Notification.Builder(this.mContext, channelId).setSmallIcon(50464188).setWhen(System.currentTimeMillis()).setShowWhen(true).setOngoing(true).setDefaults(0).setColor(this.mContext.getColor(R.color.system_notification_accent_color)).setContentTitle(title).setContentText(content).addExtras(bundle).setGroup(GROUP_ID).setVisibility(1);
        if (intent != null) {
            builder.setContentIntent(intent);
            builder.addAction(new Notification.Action.Builder((Icon) null, this.mContext.getString(51249181), createButtonActionPendingIntent(channelId, id, NOTIFICATION_NOT_SHOW)).build());
            builder.addAction(new Notification.Action.Builder((Icon) null, this.mContext.getString(51249180), createButtonActionPendingIntent(channelId, id, NOTIFICATION_DO_CLOSE)).build());
        }
        return builder;
    }

    private void showGroupSummaryNotification() {
        if (this.isGroupSummaryShow) {
            return;
        }
        this.mNotificationManager.cancelAsUser(null, ACCESSIBILITY_NOTIFICATION_GROUP_SUMMRY, UserHandle.ALL);
        this.isGroupSummaryShow = true;
        createNotificationChannel("group_summary", "group_summary");
        Notification.Builder builder = getSettingsNotificationBuild("", "", "group_summary", null, ACCESSIBILITY_NOTIFICATION_GROUP_SUMMRY);
        builder.setGroupSummary(true);
        Notification notification = builder.build();
        this.mNotificationManager.notifyAsUser(null, ACCESSIBILITY_NOTIFICATION_GROUP_SUMMRY, notification, UserHandle.ALL);
    }

    private void showAccessibilityNotification(String title, String content, int id, String channelId, PendingIntent intent) {
        showGroupSummaryNotification();
        Notification.Builder builder = getSettingsNotificationBuild(title, content, channelId, intent, id);
        Notification notification = builder.build();
        this.mNotificationManager.notifyAsUser(null, id, notification, UserHandle.ALL);
        addChannelId(NOTIFICATION_SHOW_KEY, channelId);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void hideAccessibilityNotification(int id, String channelId) {
        removeChannelId(NOTIFICATION_SHOW_KEY, channelId);
        this.mNotificationManager.cancelAsUser(null, id, UserHandle.ALL);
        if (isNeedHideGroupSummaryNotification()) {
            this.mNotificationManager.cancelAsUser(null, ACCESSIBILITY_NOTIFICATION_GROUP_SUMMRY, UserHandle.ALL);
            this.isGroupSummaryShow = false;
        }
    }

    private boolean isNeedHideGroupSummaryNotification() {
        String showValue = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), NOTIFICATION_SHOW_KEY, this.mCurrentUserId);
        if (isNotificationShow(showValue, DISPLAY_DALTONZER_CHANNELID) || isNotificationShow(showValue, DISPLAY_INVERSION_CHANNELID) || isNotificationShow(showValue, DISPLAY_DRAK_CHANNELID) || isNotificationShow(showValue, WAIT_TIME_CHANNELID) || isNotificationShow(showValue, LONG_PRESS_CHANNELID) || isNotificationShow(showValue, SELECT_TO_SPEAK_CHANNELID) || isNotificationShow(showValue, DISPLAY_MAG_CHANNELID) || isNotificationShow(showValue, ACCESSIBILITY_MENU_CHANNELID) || isNotificationShow(showValue, REPEAT_TOUCH_CHANNELID) || isNotificationShow(showValue, CLICK_RESPONSE_CHANNELID)) {
            return false;
        }
        return true;
    }

    private void createNotificationChannel(String channelId, String title) {
        NotificationChannel notificationChannel = new NotificationChannel(channelId, title, 3);
        notificationChannel.setSound(null, null);
        this.mNotificationManager.createNotificationChannel(notificationChannel);
    }

    private PendingIntent getPendingIntentByAction(String action) {
        Intent intent = getCommonIntent(action);
        return PendingIntent.getActivityAsUser(this.mContext, 0, intent, 201326592, null, UserHandle.CURRENT);
    }

    private PendingIntent getPendingIntentByAction(String action, String fragmentKey, int requestCode) {
        Intent intent = getCommonIntent(action);
        Bundle bundle = new Bundle();
        bundle.putString(EXTRA_SHOW_FRAGMENT_KEY, fragmentKey);
        intent.putExtra(EXTRA_SHOW_FRAGMENT_ARGUMENTS, bundle);
        return PendingIntent.getActivityAsUser(this.mContext, requestCode, intent, 201326592, null, UserHandle.CURRENT);
    }

    private Intent getCommonIntent(String action) {
        Intent intent = new Intent();
        intent.setAction(action);
        intent.addFlags(268435456);
        return intent;
    }

    private PendingIntent getPendingIntentByServiceInfo(AccessibilityServiceInfo accessibilityServiceInfo, int id) {
        Intent intent = new Intent();
        intent.addFlags(VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        intent.addFlags(268435456);
        if (accessibilityServiceInfo != null) {
            intent.setAction("vivo.settings.TOGGLE_ACCESSIBILITY_SERVICE");
            ComponentInfo componentInfo = null;
            ComponentName componentName = null;
            ResolveInfo resolveInfo = accessibilityServiceInfo.getResolveInfo();
            Bundle bundle = new Bundle();
            bundle.putString(EXTRA_HTML_DESCRIPTION, accessibilityServiceInfo.loadHtmlDescription(this.mContext.getPackageManager()));
            if (resolveInfo != null) {
                componentInfo = resolveInfo.getComponentInfo();
            }
            if (componentInfo != null) {
                componentName = componentInfo.getComponentName();
            }
            if (componentName != null) {
                bundle.putString(EXTRA_PREFERENCE_KEY, componentName.flattenToString());
            }
            bundle.putParcelable(EXTRA_RESOLVE_INFO, accessibilityServiceInfo.getResolveInfo());
            bundle.putBoolean(EXTRA_CHECKED, true);
            bundle.putString(EXTRA_SETTINGS_COMPONENT_NAME, accessibilityServiceInfo.getSettingsActivityName());
            bundle.putParcelable(EXTRA_COMPONENT_NAME, accessibilityServiceInfo.getComponentName());
            bundle.putInt(EXTRA_ANIMATED_IMAGE_RES, accessibilityServiceInfo.getAnimatedImageRes());
            intent.putExtras(bundle);
        }
        return PendingIntent.getActivityAsUser(this.mContext, id, intent, 201326592, null, UserHandle.CURRENT);
    }

    private final class AccessibilityNotificationContentObserver extends ContentObserver {
        private final Uri mAccessibilityButtonTargetsUri;
        private final Uri mAccessibilityDisplayMagEnabledUri;
        private final Uri mAccessibilityShortTargetsUri;
        private final Uri mClickResponse;
        private final Uri mDisplayDaltonizer;
        private final Uri mDisplayDark;
        private final Uri mDisplayInversion;
        private final Uri mIgnoreRepeatTouch;
        private final Uri mLongPress;
        private final Uri mUserInteractiveUiTimeoutUri;

        public AccessibilityNotificationContentObserver(Handler handler) {
            super(handler);
            this.mAccessibilityButtonTargetsUri = Settings.Secure.getUriFor("accessibility_button_targets");
            this.mAccessibilityShortTargetsUri = Settings.Secure.getUriFor("accessibility_shortcut_target_service");
            this.mAccessibilityDisplayMagEnabledUri = Settings.Secure.getUriFor("accessibility_display_magnification_enabled");
            this.mUserInteractiveUiTimeoutUri = Settings.Secure.getUriFor("accessibility_interactive_ui_timeout_ms");
            this.mDisplayDark = Settings.Secure.getUriFor(VivoAccessibilityNotificationManagerImpl.REDUCE_BRIGHT_COLORS_ACTIVATED);
            this.mDisplayDaltonizer = Settings.Secure.getUriFor("accessibility_display_daltonizer_enabled");
            this.mDisplayInversion = Settings.Secure.getUriFor("accessibility_display_inversion_enabled");
            this.mLongPress = Settings.Secure.getUriFor("long_press_timeout");
            this.mIgnoreRepeatTouch = Settings.Secure.getUriFor(VivoAccessibilityNotificationManagerImpl.VIVO_IGNORE_REPEATED_TOUCH);
            this.mClickResponse = Settings.Secure.getUriFor(VivoAccessibilityNotificationManagerImpl.VIVO_CLICK_RESPONSE);
        }

        public void register(ContentResolver contentResolver) {
            contentResolver.registerContentObserver(this.mAccessibilityButtonTargetsUri, false, this, -1);
            contentResolver.registerContentObserver(this.mAccessibilityShortTargetsUri, false, this, -1);
            contentResolver.registerContentObserver(this.mAccessibilityDisplayMagEnabledUri, false, this, -1);
            contentResolver.registerContentObserver(this.mUserInteractiveUiTimeoutUri, false, this, -1);
            contentResolver.registerContentObserver(this.mDisplayDark, false, this, -1);
            contentResolver.registerContentObserver(this.mDisplayDaltonizer, false, this, -1);
            contentResolver.registerContentObserver(this.mDisplayInversion, false, this, -1);
            contentResolver.registerContentObserver(this.mLongPress, false, this, -1);
            contentResolver.registerContentObserver(this.mIgnoreRepeatTouch, false, this, -1);
            contentResolver.registerContentObserver(this.mClickResponse, false, this, -1);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) throws Resources.NotFoundException {
            VLog.d(VivoAccessibilityNotificationManagerImpl.TAG, "uri = " + uri);
            if (FtBuild.isOverSeas()) {
                return;
            }
            if (this.mAccessibilityButtonTargetsUri.equals(uri) || this.mAccessibilityShortTargetsUri.equals(uri) || this.mAccessibilityDisplayMagEnabledUri.equals(uri)) {
                VivoAccessibilityNotificationManagerImpl.this.updateShortCutNotification(true);
                return;
            }
            if (this.mUserInteractiveUiTimeoutUri.equals(uri)) {
                VivoAccessibilityNotificationManagerImpl.this.updateWaitTimeNotification(true);
                return;
            }
            if (this.mDisplayDaltonizer.equals(uri)) {
                VivoAccessibilityNotificationManagerImpl.this.updateDisplayDaltonizerNotification(true);
                return;
            }
            if (this.mDisplayInversion.equals(uri)) {
                VivoAccessibilityNotificationManagerImpl.this.updateDisplayInversionNotification(true);
                return;
            }
            if (this.mLongPress.equals(uri)) {
                VivoAccessibilityNotificationManagerImpl.this.updatePressDelayNotification(true);
                return;
            }
            if (this.mDisplayDark.equals(uri)) {
                VivoAccessibilityNotificationManagerImpl.this.updateDisplayDarkNotification(true);
            } else if (this.mIgnoreRepeatTouch.equals(uri)) {
                VivoAccessibilityNotificationManagerImpl.this.updateRepeatTouchNotification(true);
            } else if (this.mClickResponse.equals(uri)) {
                VivoAccessibilityNotificationManagerImpl.this.updateClickResponseNotification(true);
            }
        }
    }

    private class AccessibilityNotificationReceiver extends BroadcastReceiver {
        private AccessibilityNotificationReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) throws Resources.NotFoundException {
            String action = intent.getAction();
            int id = intent.getIntExtra("notificationId", -1);
            String channelId = intent.getStringExtra("channelId");
            VLog.d(VivoAccessibilityNotificationManagerImpl.TAG, "notificationId = " + id + "channelId = " + channelId + "action = " + action);
            if (id != -1) {
                if (VivoAccessibilityNotificationManagerImpl.NOTIFICATION_NOT_SHOW.equals(action)) {
                    VivoAccessibilityNotificationManagerImpl.this.hideAccessibilityNotification(id, channelId);
                    return;
                } else {
                    VivoAccessibilityNotificationManagerImpl.this.closeAccessibilityFouction(id);
                    return;
                }
            }
            VivoAccessibilityNotificationManagerImpl.this.updateAllAccessibilityNotificaiton();
        }
    }

    public void switchUser(int userId) throws Resources.NotFoundException {
        this.mCurrentUserId = userId;
        updateAllAccessibilityNotificaiton();
    }

    public void bootCompleted() throws Resources.NotFoundException {
        VLog.d(TAG, "bootCompleted ");
        updateAllAccessibilityNotificaiton();
    }

    private Drawable getAppIcon(String pkgName) throws PackageManager.NameNotFoundException {
        if (pkgName != null) {
            try {
                PackageManager pm = this.mContext.getPackageManager();
                ApplicationInfo info = pm.getApplicationInfo(pkgName, 0);
                return info.loadIcon(pm);
            } catch (Exception e) {
                VLog.e(TAG, "getAppIcon " + e);
            }
        }
        return this.mContext.getResources().getDrawable(50465295, this.mContext.getTheme());
    }

    private Bitmap drawableToBitamp(Drawable drawable) {
        int height = drawable.getIntrinsicHeight();
        int width = drawable.getIntrinsicWidth();
        Bitmap.Config config = drawable.getOpacity() != -1 ? Bitmap.Config.ARGB_8888 : Bitmap.Config.RGB_565;
        Bitmap bitmap = Bitmap.createBitmap(width, height, config);
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, width, height);
        drawable.draw(canvas);
        return bitmap;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAllAccessibilityNotificaiton() throws Resources.NotFoundException {
        if (FtBuild.isOverSeas()) {
            return;
        }
        this.isGroupSummaryShow = false;
        updateDisplayDaltonizerNotification(false);
        updateDisplayDarkNotification(false);
        updateDisplayInversionNotification(false);
        updatePressDelayNotification(false);
        updateWaitTimeNotification(false);
        updateShortCutNotification(false);
        updateRepeatTouchNotification(false);
        updateClickResponseNotification(false);
    }

    private AccessibilityServiceInfo getTargetAccessibilityServiceInfo(String key) {
        ComponentInfo componentInfo;
        ComponentName componentName;
        List<AccessibilityServiceInfo> list = this.mAccessibilityManager.getInstalledAccessibilityServiceList();
        for (AccessibilityServiceInfo info : list) {
            ResolveInfo resolveInfo = info.getResolveInfo();
            if (resolveInfo != null && (componentInfo = resolveInfo.getComponentInfo()) != null && (componentName = componentInfo.getComponentName()) != null && componentName.flattenToString().contains(key)) {
                return info;
            }
        }
        return null;
    }

    private boolean isSupportCustomNotificationPriority() {
        int value = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), SUPPORT_CUSTOM_NOTIFICATION_PRIORITY, -1, this.mCurrentUserId);
        return value == 1;
    }

    private void addChannelId(String key, String channelId) {
        String value;
        String value2 = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), key, this.mCurrentUserId);
        if (value2 == null) {
            value = channelId;
        } else if (!value2.contains(channelId)) {
            value = value2 + channelId;
        } else {
            return;
        }
        Settings.Secure.putStringForUser(this.mContext.getContentResolver(), key, value, this.mCurrentUserId);
    }

    private PendingIntent createButtonActionPendingIntent(String channelId, int id, String key) {
        Intent intent = new Intent();
        intent.setAction(key);
        intent.putExtra("notificationId", id);
        intent.putExtra("channelId", channelId);
        return PendingIntent.getBroadcast(this.mContext, id, intent, 486539264);
    }

    private void removeChannelId(String key, String channelId) {
        String value = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), key, this.mCurrentUserId);
        if (value == null || !value.contains(channelId)) {
            return;
        }
        Settings.Secure.putStringForUser(this.mContext.getContentResolver(), key, value.replace(channelId, ""), this.mCurrentUserId);
    }

    private boolean isNotificationShow(String showValue, String channelId) {
        return isContainsChannelId(showValue, channelId);
    }

    private boolean isContainsChannelId(String vuale, String channelId) {
        if (vuale == null || channelId == null) {
            return false;
        }
        return vuale.contains(channelId);
    }

    private boolean isNeedShowNotificationForDelete(boolean isUserDone, String channelId) {
        if (isUserDone) {
            return true;
        }
        return isKeyContainsNotificationId(channelId);
    }

    private boolean isKeyContainsNotificationId(String channelId) {
        String value = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), NOTIFICATION_SHOW_KEY, this.mCurrentUserId);
        return isContainsChannelId(value, channelId);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeAccessibilityFouction(int notificationId) {
        switch (notificationId) {
            case ACCESSIBILITY_NOTIFICATION_SELECT_TO_SPEAK_ID /* 1112 */:
                removeFouctionTarget(FUNCTION_ACCESSIBILITY_SELECT_TO_SPEAK);
                break;
            case ACCESSIBILITY_NOTIFICATION_ACCESSIBILITY_MEUN_ID /* 1113 */:
                removeFouctionTarget(FUNCTION_ACCESSIBILITY_MENU);
                break;
            case ACCESSIBILITY_NOTIFICATION_LONG_PRESS_ID /* 1114 */:
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "long_press_timeout", 400, this.mCurrentUserId);
                break;
            case ACCESSIBILITY_NOTIFICATION_WAIT_TIME_ID /* 1115 */:
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "accessibility_interactive_ui_timeout_ms", 0, this.mCurrentUserId);
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "accessibility_non_interactive_ui_timeout_ms", 0, this.mCurrentUserId);
                break;
            case ACCESSIBILITY_NOTIFICATION_DISPLAY_MAGNIFICATION_ID /* 1116 */:
                removeFouctionTarget(FUNCTION_ACCESSIBILITY_MAG);
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "accessibility_display_magnification_enabled", 0, this.mCurrentUserId);
                break;
            case ACCESSIBILITY_NOTIFICATION_DISPLAY_DALTONIZER_ID /* 1117 */:
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "accessibility_display_daltonizer_enabled", 0, this.mCurrentUserId);
                break;
            case ACCESSIBILITY_NOTIFICATION_DISPLAY_INVERSION_ID /* 1118 */:
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "accessibility_display_inversion_enabled", 0, this.mCurrentUserId);
                break;
            case ACCESSIBILITY_NOTIFICATION_DISPLAY_DARK_ID /* 1119 */:
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), REDUCE_BRIGHT_COLORS_ACTIVATED, 0, this.mCurrentUserId);
                break;
            case ACCESSIBILITY_NOTIFICATION_IGNORE_REPEATED_TOUCH_ID /* 1201 */:
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), VIVO_IGNORE_REPEATED_TOUCH, 0, this.mCurrentUserId);
                break;
            case ACCESSIBILITY_NOTIFICATION_CLICK_RESPONSE_ID /* 1202 */:
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), VIVO_CLICK_RESPONSE, 0, this.mCurrentUserId);
                break;
        }
    }

    private void removeFouctionTarget(String targetName) {
        removeFouctionTargetByType("accessibility_button_targets", targetName);
        removeFouctionTargetByType("accessibility_shortcut_target_service", targetName);
        removeFouctionTargetByType("enabled_accessibility_services", targetName);
    }

    private void removeFouctionTargetByType(String type, String targetName) {
        if (targetName == null) {
            return;
        }
        String value = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), type, this.mCurrentUserId);
        String preName = VivoWmsFoldUiUtil.COLON_SEPARATOR + targetName;
        String nextName = targetName + VivoWmsFoldUiUtil.COLON_SEPARATOR;
        if (value != null) {
            String value2 = value.replace(preName, "").replace(nextName, "").replace(targetName, "");
            VLog.d(TAG, "value = " + value2 + "type = " + type + "preName =" + preName + "nextName =" + nextName + "targetName =" + targetName);
            Settings.Secure.putStringForUser(this.mContext.getContentResolver(), type, value2, this.mCurrentUserId);
        }
    }
}
