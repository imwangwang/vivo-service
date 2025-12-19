package com.android.server.display.common.utils;

import org.json.JSONArray;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class PanelJsonInfo {
    private JSONObject mPanelObj;
    private int mPanelIndex = -1;
    private JSONArray mPanelArrayObj = null;

    public PanelJsonInfo(JSONObject obj) {
        this.mPanelObj = null;
        this.mPanelObj = obj;
    }

    public void setPanelArrayObj(JSONArray panelArrayObj) {
        this.mPanelArrayObj = panelArrayObj;
    }

    public JSONArray getPanelArrayObj() {
        return this.mPanelArrayObj;
    }

    public void setPanelObject(JSONObject obj) {
        this.mPanelObj = obj;
    }

    public JSONObject getPanelObject() {
        return this.mPanelObj;
    }

    public void setPanelIndex(int index) {
        this.mPanelIndex = index;
    }

    public int getPanelIndex() {
        return this.mPanelIndex;
    }
}
