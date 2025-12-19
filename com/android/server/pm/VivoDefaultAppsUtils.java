package com.android.server.pm;

import android.content.Intent;
import android.content.IntentFilter;
import android.os.SystemProperties;
import android.util.LogPrinter;
import com.android.server.display.common.config.LcmProperty;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class VivoDefaultAppsUtils {
    static boolean FEATURE_DISABLE = "yes".equals(SystemProperties.get("persist.vivo.cts.adb.enable", LcmProperty.DEFAULT_SYS_LOG_CTRL));
    static final String SCHEME_CONTENT = "content";
    static final String SCHEME_FILE = "file";
    static final String TAG = "VDefaultAppsUtils";
    static final String TYPE_AI = "application/ai";
    static final String TYPE_AUDIO = "audio/*";
    static final String TYPE_CAD = "application/x-dwg";
    static final String TYPE_EXCEL_COMMA = "text/comma-separated-values";
    static final String TYPE_IMAGE = "image/*";
    static final String TYPE_KEYNOTE = "application/vnd.apple.keynote";
    static final String TYPE_MARKDOWN = "text/markdown";
    static final String TYPE_MSEXCEL = "application/vnd.ms-excel";
    static final String TYPE_MSPPT = "application/mspowerpoint";
    static final String TYPE_MSWORD = "application/msword";
    static final String TYPE_NUMBERS = "application/numbers";
    static final String TYPE_PAGES = "application/pages";
    static final String TYPE_PDF = "application/pdf";
    static final String TYPE_PHOTOSHOP = "application/photoshop";
    static final String TYPE_POSTSCRIPT = "application/postscript";
    static final String TYPE_TEXT = "text/plain";
    static final String TYPE_VIEDO = "video/*";
    static final String TYPE_VISIO = "application/vnd.visio";
    static final String TYPE_VNDEXCEL_DOC = "application/vnd.openxmlformats-officedocument.spreadsheetml.template";
    static final String TYPE_VNDEXCEL_MACR = "application/vnd.ms-excel.sheet.macroenabled.12";
    static final String TYPE_VNDEXECL = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    static final String TYPE_VNDMSPPT = "application/vnd.ms-powerpoint";
    static final String TYPE_VNDMSWORD = "application/vnd.ms-works";
    static final String TYPE_VNDNUMBERS = "application/vnd.apple.numbers";
    static final String TYPE_VNDPAGES = "application/vnd.apple.pages";
    static final String TYPE_VNDPPT = "application/vnd.openxmlformats-officedocument.presentationml.presentation";
    static final String TYPE_VNDPPT_MACR12 = "application/vnd.ms-powerpoint.presentation.macroenabled.12";
    static final String TYPE_VNDPPT_SLIDE = "application/vnd.openxmlformats-officedocument.presentationml.slideshow";
    static final String TYPE_VNDPPT_SLIDE12 = " application/vnd.ms-powerpoint.slideshow.macroenabled.12";
    static final String TYPE_VNDPPT_TEMP = "application/vnd.openxmlformats-officedocument.presentationml.template";
    static final String TYPE_VNDPPT_TEMP12 = "application/vnd.ms-powerpoint.template.macroenabled.12";
    static final String TYPE_VNDWORD = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    static final String TYPE_VNDWORD_DOC = "application/vnd.openxmlformats-officedocument.wordprocessingml.template";
    static final String TYPE_VNDWORD_DOC12 = "application/vnd.ms-word.document.macroenabled.12";
    static final String TYPE_VNDWORD_TEMP12 = "application/vnd.ms-word.template.macroenabled.12";
    static final String TYPE_VSDX = "application/vsdx";
    static final String TYPE_WORD_GRAPHVIZ = "text/vnd.graphviz";
    static final String TYPE_WORD_RTF = "text/rtf";
    static final String TYPE_XMIND = "application/x-xmind";
    static final String TYPE_X_FREEMIND = "application/x-freemind";
    static final String TYPE_X_XMIND = "application/xmind";

    VivoDefaultAppsUtils() {
    }

    static boolean matchDefaultFilter(IntentFilter filter) {
        if (filter.hasAction("android.intent.action.VIEW") && (filter.hasDataScheme(SCHEME_CONTENT) || filter.hasDataScheme(SCHEME_FILE))) {
            return filter.hasDataType(TYPE_IMAGE) || filter.hasDataType(TYPE_AUDIO) || filter.hasDataType(TYPE_MSEXCEL) || filter.hasDataType(TYPE_MSPPT) || filter.hasDataType(TYPE_MSWORD) || filter.hasDataType(TYPE_PDF) || filter.hasDataType(TYPE_TEXT) || filter.hasDataType(TYPE_VIEDO) || filter.hasDataType(TYPE_VNDEXECL) || filter.hasDataType(TYPE_VNDMSPPT) || filter.hasDataType(TYPE_VNDPPT) || filter.hasDataType(TYPE_VNDWORD) || filter.hasDataType(TYPE_VNDMSWORD) || filter.hasDataType(TYPE_VNDWORD_DOC) || filter.hasDataType(TYPE_VNDWORD_DOC12) || filter.hasDataType(TYPE_VNDWORD_TEMP12) || filter.hasDataType(TYPE_WORD_GRAPHVIZ) || filter.hasDataType(TYPE_WORD_RTF) || filter.hasDataType(TYPE_EXCEL_COMMA) || filter.hasDataType(TYPE_VNDEXCEL_DOC) || filter.hasDataType(TYPE_VNDEXCEL_MACR) || filter.hasDataType(TYPE_VNDPPT_TEMP) || filter.hasDataType(TYPE_VNDPPT_TEMP12) || filter.hasDataType(TYPE_VNDPPT_SLIDE) || filter.hasDataType(TYPE_VNDPPT_SLIDE12) || filter.hasDataType(TYPE_VNDPPT_MACR12) || filter.hasDataType(TYPE_CAD) || filter.hasDataType(TYPE_XMIND) || filter.hasDataType(TYPE_X_XMIND) || filter.hasDataType(TYPE_X_FREEMIND) || filter.hasDataType(TYPE_PHOTOSHOP) || filter.hasDataType(TYPE_MARKDOWN) || filter.hasDataType(TYPE_VNDPAGES) || filter.hasDataType(TYPE_PAGES) || filter.hasDataType(TYPE_KEYNOTE) || filter.hasDataType(TYPE_VNDNUMBERS) || filter.hasDataType(TYPE_NUMBERS) || filter.hasDataType(TYPE_POSTSCRIPT) || filter.hasDataType(TYPE_AI) || filter.hasDataType(TYPE_VSDX) || filter.hasDataType(TYPE_VISIO);
        }
        return false;
    }

    static boolean skipDroppingPreferredActivity(IntentFilter defaultFilter, Intent queryIntent) {
        if (FEATURE_DISABLE || defaultFilter == null) {
            if (PackageManagerService.DEBUG) {
                VSlog.d(TAG, "defaultFilter:" + defaultFilter + ",disable:" + FEATURE_DISABLE);
            }
            return false;
        }
        if (PackageManagerService.DEBUG_PREFERRED) {
            VSlog.d(TAG, "queryIntent:" + queryIntent);
            VSlog.d(TAG, "defaultFilter:");
            defaultFilter.dump(new LogPrinter(2, TAG, 3), "  ");
        }
        if ("android.intent.action.VIEW".equals(queryIntent.getAction()) && "*/*".equals(queryIntent.getType())) {
            if (PackageManagerService.DEBUG) {
                VSlog.d(TAG, "ignore */*");
            }
            return false;
        }
        if (matchDefaultFilter(defaultFilter)) {
            if (PackageManagerService.DEBUG) {
                VSlog.d(TAG, "skipDroppingPreferredActivity:");
                if (PackageManagerService.DEBUG_PREFERRED) {
                    defaultFilter.dump(new LogPrinter(2, TAG, 3), "  ");
                }
            }
            return true;
        }
        if (!isHomeIntent(queryIntent)) {
            return false;
        }
        if (PackageManagerService.DEBUG) {
            VSlog.d(TAG, "skipDroppingHome:");
            if (PackageManagerService.DEBUG_PREFERRED) {
                defaultFilter.dump(new LogPrinter(2, TAG, 3), "  ");
            }
        }
        return true;
    }

    static boolean isHomeIntent(Intent intent) {
        return "android.intent.action.MAIN".equals(intent.getAction()) && intent.hasCategory("android.intent.category.HOME");
    }
}
