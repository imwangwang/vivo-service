package com.android.server.display.sensor;

import com.vivo.sensor.common.DriverNodeOperate;
import com.vivo.sensor.common.ParseJsonUtil;
import com.vivo.sensor.common.SElog;
import java.util.ArrayList;
import java.util.Vector;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class RampConfig {
    private static final String TAG = "VRampAnimator";
    protected boolean isJsonExist = false;
    public Vector<Integer> downPoint = new Vector<>(20);
    public Vector<Integer> downStep = new Vector<>(20);
    public Vector<Integer> upPoint = new Vector<>(10);
    public Vector<Integer> quickUpStep = new Vector<>(10);
    public Vector<Integer> quickUpGap = new Vector<>(10);
    public Vector<Integer> quickDownStep = new Vector<>(10);
    public Vector<Integer> quickDownGap = new Vector<>(10);
    public Vector<Integer> quickPoint = new Vector<>(10);
    public Vector<Integer> pemNit = new Vector<>(10);
    public Vector<Integer> pemScale = new Vector<>(10);
    public Vector<Integer> quickDownTime = new Vector<>(10);
    public Vector<Float> quickNitPoint = new Vector<>(10);
    public Vector<Float> downNitPoint = new Vector<>(20);
    public Vector<Float> downNitStep = new Vector<>(20);
    public Vector<Integer> downNitCount = new Vector<>(20);
    public Vector<Integer> dimSmoothTime = new Vector<>();
    public Vector<Float> dimSmoothNitPoint = new Vector<>();
    public Vector<Integer> dragSmoothTime = new Vector<>();
    public Vector<Float> dragSmoothNitPoint = new Vector<>();
    public Vector<Integer> upSmoothTime = new Vector<>();
    public Vector<Float> upSmoothNitPoint = new Vector<>();
    public Integer downKeyBr = 500;
    public Integer downGap1 = 20;
    public Integer downGap2 = 80;
    public Integer lcmFlick = 1;
    public Integer upTotalTime = 2800;
    public Integer hbmTotalTime = 1000;
    public Integer upLimitCount = 25;
    public Integer pemTotalTime = 10000;
    public Integer dimGap = 20;
    public Integer useDownStep = 0;
    public Integer secondSupportDimming = 1;
    public Integer useDoFrame = 1;
    public Integer useFixedRefreshRate = 0;
    public Integer riderModeUpTotalTime = 1200;
    public Integer dragUpRadio = 600;
    public ArrayList<Vector> downSec = new ArrayList<>(20);
    public int dragRate = 1500;
    public int smoothRate = 1000;
    public int directRate = 0;
    public int dimRate = 600;
    public int dimTotalTime = 600;
    public int dimSmoothTotalTime = 1200;
    public int dragTotalTime = 1200;
    public int quickUpTotalTime = 1500;
    public int windowRate = 550;
    public int windowTotalTime = 5000;
    public int windowGap = 20;
    public int sdrRate = 300;
    public int fastRate = 200;
    public int slowRate = 40;
    public int lowPowerRate = 30;
    public int pemRate = 20;
    public long upStartTs = 0;
    public long upEndTs = 0;
    public boolean isAnimatingUp = false;

    public boolean isNormalConfig() {
        return this.isJsonExist;
    }

    public RampConfig() throws JSONException {
        parseJson();
    }

    protected void parseJson() throws JSONException {
        String id = getLcmId();
        String path = getRampPath(id);
        parseRampJson(path);
    }

    protected String getLcmId() {
        String lcmId = DriverNodeOperate.getString("/sys/lcm/lcm_id");
        if (lcmId == null) {
            return null;
        }
        return lcmId.toLowerCase().trim();
    }

    protected String getRampPath(String id) {
        String jsonPath = "/system/etc/SensorConfig/RampAnimatorParam_" + id + ".json";
        if (id != null && DriverNodeOperate.isPathExist(jsonPath)) {
            return jsonPath;
        }
        return "/system/etc/SensorConfig/RampAnimatorParam.json";
    }

    protected void parseRampJson(String path) throws JSONException {
        try {
            JSONObject jsonObj = ParseJsonUtil.parseJsonObj(path);
            if (jsonObj.has("ramperbrightness")) {
                JSONObject rampObj = jsonObj.getJSONObject("ramperbrightness");
                ParseJsonUtil.getInts(rampObj, "section_downpoint", this.downPoint);
                ParseJsonUtil.getInts(rampObj, "section_down_min_step", this.downStep);
                ParseJsonUtil.getInts(rampObj, "section_uppoint", this.upPoint);
                ParseJsonUtil.getInts(rampObj, "quickupstep", this.quickUpStep);
                ParseJsonUtil.getInts(rampObj, "quickupgap", this.quickUpGap);
                ParseJsonUtil.getInts(rampObj, "quickdownstep", this.quickDownStep);
                ParseJsonUtil.getInts(rampObj, "quickdowngap", this.quickDownGap);
                ParseJsonUtil.getInts(rampObj, "quick_sectionpoint", this.quickPoint);
                ParseJsonUtil.getVectors(rampObj, "sectiondown", this.downSec);
                this.useDownStep = Integer.valueOf(ParseJsonUtil.getKeyInt(rampObj, "isUseDownStepConfig", this.useDownStep.intValue()));
                this.lcmFlick = Integer.valueOf(ParseJsonUtil.getKeyInt(rampObj, "downlcmFlickValue", this.lcmFlick.intValue()));
                this.downKeyBr = Integer.valueOf(ParseJsonUtil.getKeyInt(rampObj, "sectiondownkeybr", this.downKeyBr.intValue()));
                this.downGap1 = Integer.valueOf(ParseJsonUtil.getKeyInt(rampObj, "sectiondowngapminone", this.downGap1.intValue()));
                this.downGap2 = Integer.valueOf(ParseJsonUtil.getKeyInt(rampObj, "sectiondowngapmintwo", this.downGap2.intValue()));
                this.upTotalTime = Integer.valueOf(ParseJsonUtil.getKeyInt(rampObj, "uptotaltime", this.upTotalTime.intValue()));
                this.riderModeUpTotalTime = Integer.valueOf(ParseJsonUtil.getKeyInt(rampObj, "riderModeUpTotalTime", this.riderModeUpTotalTime.intValue()));
                this.dragUpRadio = Integer.valueOf(ParseJsonUtil.getKeyInt(rampObj, "dragUpRadio", this.dragUpRadio.intValue()));
                this.upLimitCount = Integer.valueOf(ParseJsonUtil.getKeyInt(rampObj, "uplimmitcount", this.upLimitCount.intValue()));
                this.pemTotalTime = Integer.valueOf(ParseJsonUtil.getKeyInt(rampObj, "pemtotaltime", this.pemTotalTime.intValue()));
                this.dimGap = Integer.valueOf(ParseJsonUtil.getKeyInt(rampObj, "dimGap", this.dimGap.intValue()));
                parseNitJson(rampObj);
                SElog.i(TAG, "downPoint = " + this.downPoint + "; downStep = " + this.downStep + "; upPoint = " + this.upPoint + "; quickUpStep = " + this.quickUpStep + "; quickUpGap = " + this.quickUpGap + "; quickDownStep = " + this.quickDownStep + "; quickDownGap = " + this.quickDownGap + "; quickPoint = " + this.quickPoint + "; downSec = " + this.downSec + "; useDownStep = " + this.useDownStep + "; lcmFlick = " + this.lcmFlick + "; downKeyBr = " + this.downKeyBr + "; downGap1 = " + this.downGap1 + "; downGap2 = " + this.downGap2 + "; upTotalTime = " + this.upTotalTime + "; upLimitCount = " + this.upLimitCount + "; pemTotalTime = " + this.pemTotalTime + "; dimGap = " + this.dimGap + "; riderModeUpTotalTime = " + this.riderModeUpTotalTime + "; dragUpRadio = " + this.dragUpRadio);
                this.isJsonExist = true;
            }
        } catch (Exception e) {
            SElog.i(TAG, "parseRampJson failed: " + e);
        }
    }

    private void parseNitJson(JSONObject rampObj) {
        ParseJsonUtil.getInts(rampObj, "quickdowntime", this.quickDownTime);
        ParseJsonUtil.getFloats(rampObj, "quick_sectionnitpoint", this.quickNitPoint);
        if (this.quickNitPoint.isEmpty()) {
            this.quickNitPoint.add(Float.valueOf(380.0f));
            this.quickNitPoint.add(Float.valueOf(230.0f));
            this.quickNitPoint.add(Float.valueOf(130.0f));
            this.quickNitPoint.add(Float.valueOf(50.0f));
            this.quickDownTime.add(1000);
            this.quickDownTime.add(1000);
            this.quickDownTime.add(1000);
            this.quickDownTime.add(1000);
            this.quickDownTime.add(1000);
        }
        ParseJsonUtil.getInts(rampObj, "dimsmoothtime", this.dimSmoothTime);
        ParseJsonUtil.getFloats(rampObj, "dimsmooth_sectionnitpoint", this.dimSmoothNitPoint);
        ParseJsonUtil.getInts(rampObj, "dragsmoothtime", this.dragSmoothTime);
        ParseJsonUtil.getFloats(rampObj, "dragsmooth_sectionnitpoint", this.dragSmoothNitPoint);
        ParseJsonUtil.getInts(rampObj, "upsmoothtime", this.upSmoothTime);
        ParseJsonUtil.getFloats(rampObj, "upsmooth_sectionnitpoint", this.upSmoothNitPoint);
        ParseJsonUtil.getFloats(rampObj, "section_downnitpoint", this.downNitPoint);
        ParseJsonUtil.getFloats(rampObj, "section_downnitstep", this.downNitStep);
        ParseJsonUtil.getInts(rampObj, "section_downnitcount", this.downNitCount);
        this.secondSupportDimming = Integer.valueOf(ParseJsonUtil.getKeyInt(rampObj, "flipsecondsupportdimming", this.secondSupportDimming.intValue()));
        this.useDoFrame = Integer.valueOf(ParseJsonUtil.getKeyInt(rampObj, "useDoFrame", this.useDoFrame.intValue()));
        this.useFixedRefreshRate = Integer.valueOf(ParseJsonUtil.getKeyInt(rampObj, "useFixedRefreshRate", this.useFixedRefreshRate.intValue()));
        this.dimSmoothTotalTime = ParseJsonUtil.getKeyInt(rampObj, "dimSmoothTotalTime", this.dimSmoothTotalTime);
        this.dimTotalTime = ParseJsonUtil.getKeyInt(rampObj, "dimTotalTime", this.dimTotalTime);
        this.dragTotalTime = ParseJsonUtil.getKeyInt(rampObj, "dragTotalTime", this.dragTotalTime);
        this.quickUpTotalTime = ParseJsonUtil.getKeyInt(rampObj, "quickUpTotalTime", this.quickUpTotalTime);
        SElog.i(TAG, "quickDownTime = " + this.quickDownTime + "; quickNitPoint = " + this.quickNitPoint + "; quickUpTotalTime = " + this.quickUpTotalTime + "; downNitPoint = " + this.downNitPoint + "; downNitStep = " + this.downNitStep + "; downNitCount = " + this.downNitCount + "; dragTotalTime = " + this.dragTotalTime + "; secondSupportDimming = " + this.secondSupportDimming + "; dimSmoothTotalTime = " + this.dimSmoothTotalTime + "; useDoFrame = " + this.useDoFrame + "; useFixedRefreshRate = " + this.useFixedRefreshRate);
    }
}
