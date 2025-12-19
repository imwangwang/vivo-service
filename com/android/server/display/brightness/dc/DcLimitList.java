package com.android.server.display.brightness.dc;

import android.content.Context;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.util.ArrayList;
import java.util.HashMap;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DcLimitList {
    static final String TAG = "DcLimitList";
    private static volatile DcLimitList sDcLimitList = null;
    private Context mContext;
    private HashMap<String, Integer> mActivityMap = new HashMap<>();
    private ArrayList<DcLimitListUpdataeListener> mUpdataeListeners = new ArrayList<>();
    private String mFileContent = null;

    public interface DcLimitListUpdataeListener {
        void updateDcLimitList(HashMap<String, Integer> map);
    }

    private DcLimitList(Context context) {
        VSlog.d(TAG, "new DcLimitList");
        this.mContext = context;
    }

    public static DcLimitList getInstance(Context context) {
        if (sDcLimitList == null) {
            synchronized (DcLimitList.class) {
                if (sDcLimitList == null) {
                    sDcLimitList = new DcLimitList(context);
                }
            }
        }
        return sDcLimitList;
    }

    public synchronized HashMap<String, Integer> parserAppInfo() {
        JSONArray activitiesList;
        VSlog.d(TAG, "parserAppInfo");
        if (this.mActivityMap == null) {
            VSlog.e(TAG, "mActivityMap is null");
            return null;
        }
        if (this.mActivityMap.size() > 0) {
            VSlog.d(TAG, "already has parsed config list.");
            return this.mActivityMap;
        }
        String JsonData = VivoLcmUtils.readJson(LcmContext.LCM_DC_LIMIT_ACTIVITIES_FILE_PATH);
        if (JsonData == null) {
            VSlog.e(TAG, "parserAppInfo conf null, use default hard code conf.");
        } else {
            try {
                JSONArray confList = new JSONArray(JsonData);
                VSlog.d(TAG, "configlist length = " + confList.length());
                for (int i = 0; i < confList.length(); i++) {
                    JSONObject obj = confList.getJSONObject(i);
                    if (obj == null) {
                        VSlog.e(TAG, "parserAppInfo found empty object index=" + i);
                    } else if (!obj.has("dc_limit")) {
                        VSlog.e(TAG, "parseLcmConfigJson missing project");
                    } else {
                        boolean bLimit = obj.getBoolean("dc_limit");
                        if (obj.has("activities") && (activitiesList = obj.getJSONArray("activities")) != null) {
                            for (int j = 0; j < activitiesList.length(); j++) {
                                VSlog.i(TAG, "activity : " + activitiesList.getString(j));
                                if (this.mActivityMap != null) {
                                    this.mActivityMap.put(activitiesList.getString(j), Integer.valueOf(bLimit ? 1 : 0));
                                }
                            }
                        }
                    }
                }
            } catch (JSONException e) {
                VSlog.e(TAG, "Failed to parse conf file,got exception:" + e);
            }
        }
        return this.mActivityMap;
    }

    public void setDcLimitListUpdataeListener(DcLimitListUpdataeListener listener) {
        VSlog.d(TAG, "setDcLimitListUpdataeListener");
        if (this.mUpdataeListeners != null) {
            this.mUpdataeListeners.add(listener);
        }
    }
}
