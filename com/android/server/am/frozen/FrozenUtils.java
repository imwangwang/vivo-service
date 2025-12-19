package com.android.server.am.frozen;

import com.android.server.am.frozen.state.SystemState;

/* loaded from: classes.dex */
public class FrozenUtils {
    public static final int FREEZE_DELAY_COMMON;
    public static final int FREEZE_DELAY_SECOND_1 = 1000;
    public static final int FREEZE_DELAY_SECOND_10 = 10000;
    public static final int FREEZE_DELAY_SECOND_15 = 15000;
    public static final int FREEZE_DELAY_SECOND_2 = 2000;
    public static final int FREEZE_DELAY_SECOND_20 = 20000;
    public static final int FREEZE_DELAY_SECOND_5 = 5000;
    public static final int FREEZE_TIMEOUT_MS_500 = 500;
    public static final long ONE_DAY = 86400000;
    public static final int ONE_MIN = 60000;
    public static final int ONE_MIN_10 = 600000;
    public static final int TYPE_CONVENIENT_LIFE = 4;
    public static final int TYPE_FINANCIAL_PLANNING = 13;
    public static final int TYPE_GAME = 1000;
    public static final int TYPE_GAME_ACT = 17;
    public static final int TYPE_GAME_CHESS_CARD = 20;
    public static final int TYPE_GAME_PUZ = 16;
    public static final int TYPE_GAME_RAC_SPORT = 19;
    public static final int TYPE_GAME_RPG = 22;
    public static final int TYPE_GAME_SLG = 36;
    public static final int TYPE_GAME_STG = 18;
    public static final int TYPE_GAME_TMG = 21;
    public static final int TYPE_MAPS = 34;
    public static final int TYPE_MUSIC_FM = 31;
    public static final int TYPE_NEWS_READING = 6;
    public static final int TYPE_OTHER_GAME = 25;
    public static final int TYPE_QUICK_OFFICE = 12;
    public static final int TYPE_SHORT_VIDEO = 182;
    public static final int TYPE_SOCIAL_COMMUNICATION = 2;
    public static final int TYPE_SUB_BANK = 64;
    public static final int TYPE_SUB_DOMESTIC_SERVICES = 126;
    public static final int TYPE_SUB_GOURMET_TAKEAWAY = 17;
    public static final int TYPE_SUB_INVESTMENT = 152;
    public static final int TYPE_SUB_JOB_HUNTING = 146;
    public static final int TYPE_SUB_MAPS = 207;
    public static final int TYPE_SUB_MUSIC = 173;
    public static final int TYPE_SUB_NOVEL = 141;
    public static final int TYPE_SUB_OFFICE_SOFTWARE = 60;
    public static final int TYPE_SUB_RADIO = 174;
    public static final int TYPE_SUB_VIDEO = 1;
    public static final int TYPE_THIRD_PRINT_SOFTWARE = 209;
    public static final int TYPE_THIRD_SCAN_SOFTWARE = 207;
    public static final int TYPE_VIDEO = 1;
    public static final String UNFREEZE_REASON_ADD_WINDOW = "add window";
    public static final String UNFREEZE_REASON_BLE_CONNECT = "ble connect";
    public static final String UNFREEZE_REASON_CHANGE_BLACK_LIST = "change black list";
    public static final String UNFREEZE_REASON_CHANGE_WHITE_LIST = "change white list";
    public static final String UNFREEZE_REASON_CONNECTIVITY_CHANGE = "connectivity change";
    public static final String UNFREEZE_REASON_EXIT_CONTINOUS_START = "exit continous start";
    public static final String UNFREEZE_REASON_HOME_VISIBLE = "home_visible";
    public static final String UNFREEZE_REASON_KEEP_ALIVE = "keepAlive";
    public static final String UNFREEZE_REASON_MEDIA_KEYCODE_CONTROL = "media KEYCODE";
    public static final String UNFREEZE_REASON_NOTIFICATION_EXPAND = "notification expand";
    public static final String UNFREEZE_REASON_NOT_ALLOW_FROZEN = "not allow frozen";
    public static final String UNFREEZE_REASON_POWER_CONNECT = "power_connect";
    public static final String UNFREEZE_REASON_SCREEN_ON = "screen on";
    public static final String UNFREEZE_REASON_THAW_REQ_BY_SYSTEM_APP = "by system app thaw request";
    public static final String UNFREEZE_REASON_UNFREEZE_SNS = "unfreeze sns";

    static {
        FREEZE_DELAY_COMMON = SystemState.IS_OVERSEAS ? 10000 : 5000;
    }
}
