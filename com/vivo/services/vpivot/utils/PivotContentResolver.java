package com.vivo.services.vpivot.utils;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.common.utils.VLog;
import java.util.ArrayList;

/* loaded from: classes.dex */
public class PivotContentResolver {
    private static final String TAG = "VP_CR";
    private static PivotContentResolver instance = null;

    private PivotContentResolver() {
    }

    public static synchronized PivotContentResolver getInstance() {
        if (instance == null) {
            synchronized (PivotContentResolver.class) {
                if (instance == null) {
                    instance = new PivotContentResolver();
                }
            }
        }
        return instance;
    }

    public void updateGameListDelay(final Context context) {
        new Handler().postDelayed(new Runnable() { // from class: com.vivo.services.vpivot.utils.PivotContentResolver.1
            @Override // java.lang.Runnable
            public void run() {
                if (PivotConstant.DEBUG) {
                    VLog.e(PivotContentResolver.TAG, "updateGameListDelay");
                }
                PivotContentResolver.this.updateGameList(context);
            }
        }, VivoNetEvolve.RETRY_INTERVAL_UNIT);
    }

    public void updateGameList(Context context) {
        ArrayList<String> strList;
        Cursor cursor = null;
        try {
            try {
                strList = new ArrayList<>();
                Uri uri = Uri.parse("content://com.vivo.pem.provider/installedgames");
                ContentResolver resolver = context.getContentResolver();
                cursor = resolver.query(uri, new String[]{"package"}, null, null, null);
            } catch (Exception e) {
                VLog.e(TAG, "send pivot event exception" + e.getMessage());
                if (cursor == null) {
                    return;
                }
            }
            if (cursor == null) {
                if (cursor != null) {
                    cursor.close();
                    return;
                }
                return;
            }
            while (cursor.moveToNext()) {
                String pkg = cursor.getString(0);
                strList.add(pkg);
            }
            if (PivotConstant.DEBUG) {
                VLog.e(TAG, "next setGameList " + strList.toString());
            }
            PivotConfigManager.getInstance().setGameList(strList);
            if (cursor == null) {
                return;
            }
            cursor.close();
        } catch (Throwable th) {
            if (cursor != null) {
                cursor.close();
            }
            throw th;
        }
    }
}
