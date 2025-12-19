package com.vivo.services.vivolight;

import android.os.SystemProperties;
import android.util.SparseArray;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.services.mediametrics.audio.buscc.VivoBusCcAnchor;
import com.vivo.services.mediametrics.audio.subsystemcc.VivoSubsystemCcAnchor;
import com.vivo.services.mediametrics.audio.subsystemcrash.VivoSubsystemCrashAnchor;
import com.vivo.services.mediametrics.audio.subsystempcm.VivoSubsystemPcmAnchor;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorMonitor;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONStringer;
import vendor.pixelworks.hardware.display.VendorConfig;
import vendor.vivoservices.x.com.google.common.net.HttpHeaders;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class JsonParseUtil {
    private static final String TAG = "DynamicLight-Json";
    private static final String VLIGHT_CONFIG_PATH = "/data/bbkcore/vlight_config_u";
    private static final String VLIGHT_CONFIG_PATH_SUffiX = ".json";
    private static final String BACK_COLOR = SystemProperties.get("persist.sys.theme.color", "null");
    private static final int BACK_COLOR_IDX = "color03".equals(BACK_COLOR) ? 1 : 0;
    public static final int LIGHT_CASE = FeatureConfig.LIGHT_CASE;
    public static final boolean IS_EX_PROJECT = FeatureConfig.IS_EX_PROJECT;

    public static final class JsonSegment {
        public int brightness;
        public int count;
        public boolean isCountPriority;
        public String lightName;
        public int periodTime;
        public int subType;
        public int totalTime;
        public String type;
        public SparseArray<Integer> color = new SparseArray<>();
        public int[] stages = new int[4];
    }

    public static final class UiConfigInfo {
        public ArrayList<Integer> array = new ArrayList<>();
        public int cycle;
        public int type;
    }

    /* JADX WARN: Removed duplicated region for block: B:28:0x0099 A[RETURN] */
    /* JADX WARN: Removed duplicated region for block: B:29:0x009a  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static java.lang.String readJson(java.lang.String r10) throws java.io.IOException {
        /*
            java.lang.String r0 = "Close conf file got exception: "
            java.io.File r1 = new java.io.File
            r1.<init>(r10)
            boolean r2 = r1.exists()
            r3 = 0
            java.lang.String r4 = "DynamicLight-Json"
            if (r2 != 0) goto L27
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            java.lang.String r2 = "Can't find file:"
            java.lang.StringBuilder r0 = r0.append(r2)
            java.lang.StringBuilder r0 = r0.append(r10)
            java.lang.String r0 = r0.toString()
            vivo.util.VSlog.e(r4, r0)
            return r3
        L27:
            long r5 = r1.length()
            int r2 = (int) r5
            r5 = 1
            if (r2 >= r5) goto L46
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            java.lang.String r5 = "Empty file:"
            java.lang.StringBuilder r0 = r0.append(r5)
            java.lang.StringBuilder r0 = r0.append(r10)
            java.lang.String r0 = r0.toString()
            vivo.util.VSlog.e(r4, r0)
            return r3
        L46:
            r5 = 0
            r6 = 0
            java.io.FileInputStream r7 = new java.io.FileInputStream     // Catch: java.lang.Throwable -> L6f java.lang.Exception -> L71
            r7.<init>(r1)     // Catch: java.lang.Throwable -> L6f java.lang.Exception -> L71
            r5 = r7
            byte[] r7 = new byte[r2]     // Catch: java.lang.Throwable -> L6f java.lang.Exception -> L71
            r6 = r7
            r5.read(r6)     // Catch: java.lang.Throwable -> L6f java.lang.Exception -> L71
            r5.close()     // Catch: java.lang.Exception -> L59
        L58:
            goto L97
        L59:
            r7 = move-exception
            java.lang.StringBuilder r8 = new java.lang.StringBuilder
            r8.<init>()
        L5f:
            java.lang.StringBuilder r0 = r8.append(r0)
            java.lang.StringBuilder r0 = r0.append(r7)
            java.lang.String r0 = r0.toString()
            vivo.util.VSlog.e(r4, r0)
            goto L58
        L6f:
            r3 = move-exception
            goto La1
        L71:
            r7 = move-exception
            r6 = 0
            java.lang.StringBuilder r8 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L6f
            r8.<init>()     // Catch: java.lang.Throwable -> L6f
            java.lang.String r9 = "New/Read conf file got exception:"
            java.lang.StringBuilder r8 = r8.append(r9)     // Catch: java.lang.Throwable -> L6f
            java.lang.StringBuilder r8 = r8.append(r7)     // Catch: java.lang.Throwable -> L6f
            java.lang.String r8 = r8.toString()     // Catch: java.lang.Throwable -> L6f
            vivo.util.VSlog.e(r4, r8)     // Catch: java.lang.Throwable -> L6f
            if (r5 == 0) goto L97
            r5.close()     // Catch: java.lang.Exception -> L90
            goto L58
        L90:
            r7 = move-exception
            java.lang.StringBuilder r8 = new java.lang.StringBuilder
            r8.<init>()
            goto L5f
        L97:
            if (r6 != 0) goto L9a
            return r3
        L9a:
            java.lang.String r0 = new java.lang.String
            r0.<init>(r6)
            r3 = 0
            return r0
        La1:
            if (r5 == 0) goto Lbc
            r5.close()     // Catch: java.lang.Exception -> La7
            goto Lbc
        La7:
            r7 = move-exception
            java.lang.StringBuilder r8 = new java.lang.StringBuilder
            r8.<init>()
            java.lang.StringBuilder r0 = r8.append(r0)
            java.lang.StringBuilder r0 = r0.append(r7)
            java.lang.String r0 = r0.toString()
            vivo.util.VSlog.e(r4, r0)
        Lbc:
            throw r3
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vivolight.JsonParseUtil.readJson(java.lang.String):java.lang.String");
    }

    public static String createUiConfigInfoJson(ArrayList<UiConfigInfo> es) throws JSONException {
        JSONArray color;
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("count", 1);
            JSONArray configs = new JSONArray();
            for (int i = 0; i < es.size(); i++) {
                JSONObject scene = new JSONObject();
                scene.put("effectType", es.get(i).type);
                scene.put("repeatCount", es.get(i).cycle);
                if (es.get(i).array.size() > 0) {
                    color = new JSONArray(es.get(i).array.toArray());
                } else {
                    color = new JSONArray();
                }
                scene.put("colors", color);
                configs.put(scene);
            }
            jSONObject.put("anima", configs);
            return jSONObject.toString();
        } catch (JSONException e) {
            e.printStackTrace();
            return null;
        }
    }

    public static final class JsonLightEffect {
        public String combineName;
        public List<JsonSegment> effects = new ArrayList();
        public boolean status;

        public JsonLightEffect(String jsonStr) throws JSONException, NumberFormatException {
            this.status = false;
            try {
            } catch (JSONException e) {
                e = e;
            }
            try {
                JSONObject object = new JSONObject(jsonStr);
                try {
                    this.combineName = object.getString("combineName");
                    JSONArray effectList = object.getJSONArray("effects");
                    for (int i = 0; i < effectList.length(); i++) {
                        JSONObject effectObject = effectList.getJSONObject(i);
                        JsonSegment seg = new JsonSegment();
                        seg.type = effectObject.getString("type");
                        seg.lightName = effectObject.getString("lightName");
                        seg.brightness = effectObject.getInt("brightness");
                        seg.periodTime = effectObject.getInt("periodTime");
                        seg.count = effectObject.getInt("count");
                        seg.totalTime = effectObject.getInt("totalTime");
                        seg.isCountPriority = effectObject.getBoolean("isCountPriority");
                        if ("breathing".equals(seg.type)) {
                            int c = Integer.parseInt(effectObject.getString("lightColor"), 16);
                            seg.color.put(-1, Integer.valueOf(c));
                            seg.stages[0] = effectObject.getInt("riseTime");
                            seg.stages[1] = effectObject.getInt("holdTime");
                            seg.stages[2] = effectObject.getInt("fallTime");
                            seg.stages[3] = effectObject.getInt("closeTime");
                        } else if ("strobe".equals(seg.type)) {
                            seg.color.put(0, Integer.valueOf(Integer.parseInt(effectObject.getString("firstLightColor"), 16)));
                            seg.color.put(1, Integer.valueOf(Integer.parseInt(effectObject.getString("secondLightColor"), 16)));
                            seg.color.put(2, Integer.valueOf(Integer.parseInt(effectObject.getString("thirdLightColor"), 16)));
                            seg.color.put(3, Integer.valueOf(Integer.parseInt(effectObject.getString("fourthLightColor"), 16)));
                        } else if ("marquee".equals(seg.type)) {
                            seg.subType = effectObject.getInt("subType");
                            seg.color.put(0, Integer.valueOf(Integer.parseInt(effectObject.getString("firstLightColor"), 16)));
                            seg.color.put(1, Integer.valueOf(Integer.parseInt(effectObject.getString("secondLightColor"), 16)));
                            seg.color.put(2, Integer.valueOf(Integer.parseInt(effectObject.getString("thirdLightColor"), 16)));
                            seg.color.put(3, Integer.valueOf(Integer.parseInt(effectObject.getString("fourthLightColor"), 16)));
                        } else {
                            this.status = false;
                        }
                        this.effects.add(seg);
                    }
                    this.status = true;
                } catch (JSONException e2) {
                    this.status = false;
                    e2.printStackTrace();
                }
            } catch (JSONException e3) {
                e = e3;
                e.printStackTrace();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static HashMap<Integer, LightEffect> configEffectInfoV6() {
        return new HashMap<Integer, LightEffect>() { // from class: com.vivo.services.vivolight.JsonParseUtil.1
            {
                put(300, new LightEffect(300, 0, 0, 0, 0, 0));
                put(400, new LightEffect(400, 0, 0, 4, 0, 0));
                put(710, new LightEffect(710, 1, 0, 0, 0, 4));
                put(Integer.valueOf(ProcessList.SERVICE_B_ADJ), new LightEffect(ProcessList.SERVICE_B_ADJ, 0, 0, 0, 0, 0));
                put(820, new LightEffect(820, 0, 0, JsonParseUtil.BACK_COLOR_IDX, 0, 0));
                put(1601, new LightEffect(1601, 0, 0, -1, 0, 0));
                put(1602, new LightEffect(1602, 0, 0, -1, 0, 0));
                put(1603, new LightEffect(1603, 0, 0, -1, 0, 0));
                put(1604, new LightEffect(1604, 0, 0, -1, 0, 0));
                put(1605, new LightEffect(1605, 0, 0, -1, 0, 0));
                put(1606, new LightEffect(1606, 0, 0, -1, 0, 0));
                put(1607, new LightEffect(1607, 0, 0, -1, 0, 0));
                put(1608, new LightEffect(1608, 0, 0, -1, 0, 0));
                put(1609, new LightEffect(1609, 0, 0, -1, 0, 0));
                put(1610, new LightEffect(1610, 0, 0, -1, 0, 0));
                put(1701, new LightEffect(1701, 0, 0, -1, 0, 0));
                put(1702, new LightEffect(1702, 0, 0, -1, 0, 0));
                put(Integer.valueOf(Vivo4DGameVibratorMonitor.SPEEDMOBILE_SWITCH_KEY), new LightEffect(Vivo4DGameVibratorMonitor.SPEEDMOBILE_SWITCH_KEY, 0, 0, -1, 0, 0));
                put(1801, new LightEffect(1801, 0, 0, -1, 0, 0));
                put(1802, new LightEffect(1802, 0, 0, -1, 0, 0));
                put(1803, new LightEffect(1803, 0, 0, -1, 0, 0));
                put(Integer.valueOf(Vivo4DGameVibratorMonitor.BGMI_SHOOT_KEY), new LightEffect(Vivo4DGameVibratorMonitor.BGMI_SHOOT_KEY, 0, 0, -1, 0, 0));
                put(1805, new LightEffect(1805, 0, 0, -1, 0, 0));
                put(1806, new LightEffect(1806, 0, 0, -1, 0, 0));
                put(1901, new LightEffect(1901, 0, 0, -1, 0, 0));
                put(1902, new LightEffect(1902, 0, 0, -1, 0, 0));
                put(1903, new LightEffect(1903, 0, 0, -1, 0, 0));
                put(1904, new LightEffect(1904, 0, 0, -1, 0, 0));
                put(1905, new LightEffect(1905, 0, 0, -1, 0, 0));
                put(1906, new LightEffect(1906, 0, 0, -1, 0, 0));
                put(1907, new LightEffect(1907, 0, 0, -1, 0, 0));
                put(2001, new LightEffect(2001, 0, 0, -1, 0, 0));
                put(Integer.valueOf(VivoSubsystemCrashAnchor.VIVO_AUDIO_MM_EVENTTYPE), new LightEffect(VivoSubsystemCrashAnchor.VIVO_AUDIO_MM_EVENTTYPE, 0, 0, -1, 0, 0));
                put(Integer.valueOf(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE), new LightEffect(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE, 0, 0, -1, 0, 0));
                put(Integer.valueOf(VivoSubsystemCcAnchor.VIVO_AUDIO_MM_EVENTTYPE), new LightEffect(VivoSubsystemCcAnchor.VIVO_AUDIO_MM_EVENTTYPE, 0, 0, -1, 0, 0));
                put(Integer.valueOf(VivoSubsystemPcmAnchor.VIVO_AUDIO_MM_EVENTTYPE), new LightEffect(VivoSubsystemPcmAnchor.VIVO_AUDIO_MM_EVENTTYPE, 0, 0, -1, 0, 0));
                put(Integer.valueOf(VivoBusCcAnchor.VIVO_AUDIO_MM_EVENTTYPE), new LightEffect(VivoBusCcAnchor.VIVO_AUDIO_MM_EVENTTYPE, 0, 0, -1, 0, 0));
            }
        };
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static HashMap<Integer, LightEffect> configEffectInfoV6Fx() {
        return new HashMap<Integer, LightEffect>() { // from class: com.vivo.services.vivolight.JsonParseUtil.2
            {
                put(300, new LightEffect(300, 0, 0, 0, 0, 0));
                put(400, new LightEffect(400, 0, 0, 4, 0, 0));
                put(502, new LightEffect(502, 1, 0, 0, 0, 0));
                put(710, new LightEffect(710, 1, 0, 0, 1, 10));
                put(820, new LightEffect(820, 0, 0, JsonParseUtil.BACK_COLOR_IDX, 0, 0));
                put(1601, new LightEffect(1601, 0, 0, -1, 0, 0));
                put(1602, new LightEffect(1602, 0, 0, -1, 0, 0));
                put(1603, new LightEffect(1603, 0, 0, -1, 0, 0));
                put(1604, new LightEffect(1604, 0, 0, -1, 0, 0));
                put(1605, new LightEffect(1605, 0, 0, -1, 0, 0));
                put(1606, new LightEffect(1606, 0, 0, -1, 0, 0));
                put(1607, new LightEffect(1607, 0, 0, -1, 0, 0));
                put(1608, new LightEffect(1608, 0, 0, -1, 0, 0));
                put(1609, new LightEffect(1609, 0, 0, -1, 0, 0));
                put(1610, new LightEffect(1610, 0, 0, -1, 0, 0));
                put(1801, new LightEffect(1801, 0, 0, -1, 0, 0));
                put(1802, new LightEffect(1802, 0, 0, -1, 0, 0));
                put(1803, new LightEffect(1803, 0, 0, -1, 0, 0));
                put(Integer.valueOf(Vivo4DGameVibratorMonitor.BGMI_SHOOT_KEY), new LightEffect(Vivo4DGameVibratorMonitor.BGMI_SHOOT_KEY, 0, 0, -1, 0, 0));
                put(1805, new LightEffect(1805, 0, 0, -1, 0, 0));
                put(1806, new LightEffect(1806, 0, 0, -1, 0, 0));
                put(Integer.valueOf(Vivo4DGameVibratorMonitor.BGMI_HURT_KEY), new LightEffect(Vivo4DGameVibratorMonitor.BGMI_HURT_KEY, 0, 0, -1, 0, 0));
                put(1808, new LightEffect(1808, 0, 0, -1, 0, 0));
                put(1809, new LightEffect(1809, 0, 0, -1, 0, 0));
                put(1901, new LightEffect(1901, 0, 0, -1, 0, 0));
                put(1902, new LightEffect(1902, 0, 0, -1, 0, 0));
                put(1903, new LightEffect(1903, 0, 0, -1, 0, 0));
                put(1904, new LightEffect(1904, 0, 0, -1, 0, 0));
                put(1905, new LightEffect(1905, 0, 0, -1, 0, 0));
                put(1906, new LightEffect(1906, 0, 0, -1, 0, 0));
                put(1907, new LightEffect(1907, 0, 0, -1, 0, 0));
            }
        };
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static HashMap<Integer, LightEffect> configEffectInfoV7() {
        return new HashMap<Integer, LightEffect>() { // from class: com.vivo.services.vivolight.JsonParseUtil.3
            {
                put(300, new LightEffect(300, 0, 0, 0, 0, 0));
                put(400, new LightEffect(400, 0, 0, 3, 0, 0));
                put(Integer.valueOf(VendorConfig.TYPE_MAX), new LightEffect(VendorConfig.TYPE_MAX, 0, 0, 5, 0, 0));
                put(710, new LightEffect(710, 1, 0, 0, 1, 6));
            }
        };
    }

    public static final class LightEffect {
        public int customColorIdx;
        public int customSubtype;
        public int defaultColorIdx;
        public int defaultSubtype;
        public int sceneIndex;
        public int type;

        public LightEffect(int sceneIndex, int type, int defaultSubtype, int defaultColorIdx, int customSubtype, int customColorIdx) {
            this.sceneIndex = sceneIndex;
            this.type = type;
            this.defaultSubtype = defaultSubtype;
            this.defaultColorIdx = defaultColorIdx;
            this.customSubtype = customSubtype;
            this.customColorIdx = customColorIdx;
        }
    }

    public static class ConfigParams {
        private HashMap<Integer, LightEffect> lightEffect;
        private JSONObject lightObject;
        public int version = 6;
        public String description = "vlight_config";
        public String date = "2024-7-28";
        public int timeLimitMode = 1;
        public int beginTimeHour = 7;
        public int beginTimeMin = 0;
        public int endTimeHour = 23;
        public int endTimeMin = 0;
        public int notificationAppListMode = 1;
        public int mediaAppListMode = 1;
        public int mediaLightType = 1;
        public List<String> notificationAppList = new ArrayList();
        public List<Long> incomingGroupIdList = new ArrayList();
        public List<String> mediaAppList = new ArrayList();

        public ConfigParams(JSONObject lightObject) {
            this.lightEffect = new HashMap<>();
            this.lightObject = lightObject;
            if (JsonParseUtil.LIGHT_CASE != 6) {
                if (JsonParseUtil.LIGHT_CASE == 7) {
                    this.lightEffect = JsonParseUtil.configEffectInfoV7();
                }
            } else if (JsonParseUtil.IS_EX_PROJECT) {
                this.lightEffect = JsonParseUtil.configEffectInfoV6Fx();
            } else {
                this.lightEffect = JsonParseUtil.configEffectInfoV6();
            }
        }

        public ConfigParams() {
            this.lightEffect = new HashMap<>();
            this.incomingGroupIdList.add(0L);
            if (JsonParseUtil.LIGHT_CASE != 6) {
                if (JsonParseUtil.LIGHT_CASE == 7) {
                    this.lightEffect = JsonParseUtil.configEffectInfoV7();
                }
            } else if (JsonParseUtil.IS_EX_PROJECT) {
                this.lightEffect = JsonParseUtil.configEffectInfoV6Fx();
            } else {
                this.lightEffect = JsonParseUtil.configEffectInfoV6();
            }
        }

        public LightEffect getLightEffect(int sceneIndex) {
            if (JsonParseUtil.LIGHT_CASE == 7 && 512 == sceneIndex) {
                sceneIndex = VendorConfig.TYPE_MAX;
            }
            return this.lightEffect.get(Integer.valueOf(sceneIndex));
        }

        private int createJsonObjectV3() {
            JSONArray notification;
            JSONArray incoming;
            JSONArray media;
            try {
                if (this.notificationAppList.size() > 0) {
                    notification = new JSONArray(this.notificationAppList.toArray());
                } else {
                    notification = new JSONArray();
                }
                if (this.incomingGroupIdList.size() > 0) {
                    incoming = new JSONArray(this.incomingGroupIdList.toArray());
                } else {
                    incoming = new JSONArray();
                }
                if (this.mediaAppList.size() > 0) {
                    media = new JSONArray(this.mediaAppList.toArray());
                } else {
                    media = new JSONArray();
                }
                String jsonString = new JSONStringer().object().key("Version").value(this.version).key("Description").value(this.description).key(HttpHeaders.DATE).value(this.date).key("TimeLimitMode").value(this.timeLimitMode).key("BeginTimeHour").value(this.beginTimeHour).key("BeginTimeMin").value(this.beginTimeMin).key("EndTimeHour").value(this.endTimeHour).key("EndTimeMin").value(this.endTimeMin).key("NotificationAppListMode").value(this.notificationAppListMode).key("MediaAppListMode").value(this.mediaAppListMode).key("MediaLightType").value(this.mediaLightType).key("NotificationAppList").value(notification).key("IncomingGroupIdList").value(incoming).key("MediaAppList").value(media).endObject().toString();
                this.lightObject = new JSONObject(jsonString);
                return 0;
            } catch (JSONException e) {
                e.printStackTrace();
                return -1;
            }
        }

        private int parseJsonObjectV3() throws JSONException {
            if (this.lightObject == null) {
                VSlog.e(JsonParseUtil.TAG, "JSONObject null");
                return -1;
            }
            try {
                this.version = this.lightObject.getInt("Version");
                this.description = this.lightObject.getString("Description");
                this.date = this.lightObject.getString(HttpHeaders.DATE);
                this.timeLimitMode = this.lightObject.getInt("TimeLimitMode");
                this.beginTimeHour = this.lightObject.getInt("BeginTimeHour");
                this.beginTimeMin = this.lightObject.getInt("BeginTimeMin");
                this.endTimeHour = this.lightObject.getInt("EndTimeHour");
                this.endTimeMin = this.lightObject.getInt("EndTimeMin");
                this.notificationAppListMode = this.lightObject.getInt("NotificationAppListMode");
                this.mediaAppListMode = this.lightObject.getInt("MediaAppListMode");
                this.mediaLightType = this.lightObject.getInt("MediaLightType");
                JSONArray appList = this.lightObject.getJSONArray("NotificationAppList");
                for (int i = 0; i < appList.length(); i++) {
                    this.notificationAppList.add(appList.getString(i));
                }
                JSONArray groupIdList = this.lightObject.getJSONArray("IncomingGroupIdList");
                for (int j = 0; j < groupIdList.length(); j++) {
                    this.incomingGroupIdList.add(Long.valueOf(groupIdList.getLong(j)));
                }
                JSONArray mediaPkgList = this.lightObject.getJSONArray("MediaAppList");
                for (int i2 = 0; i2 < mediaPkgList.length(); i2++) {
                    this.mediaAppList.add(mediaPkgList.getString(i2));
                }
                return 0;
            } catch (JSONException e) {
                VSlog.e(JsonParseUtil.TAG, "JSONObject fail");
                e.printStackTrace();
                return -1;
            }
        }

        private int createJsonObjectV6() throws JSONException {
            JSONArray notification;
            JSONArray incoming;
            JSONArray media;
            try {
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("Version", this.version);
                jSONObject.put("Description", this.description);
                jSONObject.put(HttpHeaders.DATE, this.date);
                jSONObject.put("TimeLimitMode", this.timeLimitMode);
                jSONObject.put("BeginTimeHour", this.beginTimeHour);
                jSONObject.put("BeginTimeMin", this.beginTimeMin);
                jSONObject.put("EndTimeHour", this.endTimeHour);
                jSONObject.put("EndTimeMin", this.endTimeMin);
                jSONObject.put("NotificationAppListMode", this.notificationAppListMode);
                jSONObject.put("MediaLightType", this.mediaLightType);
                jSONObject.put("MediaAppListMode", this.mediaAppListMode);
                if (this.notificationAppList.size() > 0) {
                    notification = new JSONArray(this.notificationAppList.toArray());
                } else {
                    notification = new JSONArray();
                }
                jSONObject.put("NotificationAppList", notification);
                if (this.incomingGroupIdList.size() > 0) {
                    incoming = new JSONArray(this.incomingGroupIdList.toArray());
                } else {
                    incoming = new JSONArray();
                }
                jSONObject.put("IncomingGroupIdList", incoming);
                if (this.mediaAppList.size() > 0) {
                    media = new JSONArray(this.mediaAppList.toArray());
                } else {
                    media = new JSONArray();
                }
                jSONObject.put("MediaAppList", media);
                JSONArray effects = new JSONArray();
                for (Map.Entry<Integer, LightEffect> entry : this.lightEffect.entrySet()) {
                    JSONObject scene = new JSONObject();
                    scene.put("Index", entry.getValue().sceneIndex);
                    scene.put("Type", entry.getValue().type);
                    scene.put("DefaultSubtype", entry.getValue().defaultSubtype);
                    scene.put("DefaultColorIdx", entry.getValue().defaultColorIdx);
                    scene.put("CustomSubtype", entry.getValue().customSubtype);
                    scene.put("CustomColorIdx", entry.getValue().customColorIdx);
                    JSONObject effect = new JSONObject();
                    effect.put("Scene", scene);
                    effects.put(effect);
                }
                jSONObject.put("Effects", effects);
                this.lightObject = jSONObject;
                VSlog.e(JsonParseUtil.TAG, "Store json file V6 ++++++++++++++");
                return 0;
            } catch (JSONException e) {
                e.printStackTrace();
                return -1;
            }
        }

        private int parseJsonObjectV6() throws JSONException {
            JSONArray groupIdList;
            JSONArray mediaPkgList;
            ConfigParams configParams = this;
            int ret = 0;
            if (configParams.lightObject == null) {
                VSlog.e(JsonParseUtil.TAG, "JSONObject null");
                return -1;
            }
            try {
                configParams.version = configParams.lightObject.getInt("Version");
                configParams.description = configParams.lightObject.getString("Description");
                configParams.date = configParams.lightObject.getString(HttpHeaders.DATE);
                configParams.timeLimitMode = configParams.lightObject.getInt("TimeLimitMode");
                configParams.beginTimeHour = configParams.lightObject.getInt("BeginTimeHour");
                configParams.beginTimeMin = configParams.lightObject.getInt("BeginTimeMin");
                configParams.endTimeHour = configParams.lightObject.getInt("EndTimeHour");
                configParams.endTimeMin = configParams.lightObject.getInt("EndTimeMin");
                configParams.notificationAppListMode = configParams.lightObject.getInt("NotificationAppListMode");
                configParams.mediaAppListMode = configParams.lightObject.getInt("MediaAppListMode");
                configParams.mediaLightType = configParams.lightObject.getInt("MediaLightType");
                JSONArray appList = configParams.lightObject.getJSONArray("NotificationAppList");
                for (int i = 0; i < appList.length(); i++) {
                    try {
                        configParams.notificationAppList.add(appList.getString(i));
                    } catch (JSONException e) {
                        e = e;
                        VSlog.e(JsonParseUtil.TAG, "JSONObject fail");
                        e.printStackTrace();
                        return -1;
                    }
                }
                JSONArray groupIdList2 = configParams.lightObject.getJSONArray("IncomingGroupIdList");
                for (int j = 0; j < groupIdList2.length(); j++) {
                    configParams.incomingGroupIdList.add(Long.valueOf(groupIdList2.getLong(j)));
                }
                JSONArray mediaPkgList2 = configParams.lightObject.getJSONArray("MediaAppList");
                for (int i2 = 0; i2 < mediaPkgList2.length(); i2++) {
                    configParams.mediaAppList.add(mediaPkgList2.getString(i2));
                }
                JSONArray effectList = configParams.lightObject.getJSONArray("Effects");
                int i3 = 0;
                while (i3 < effectList.length()) {
                    JSONObject effectObject = effectList.getJSONObject(i3);
                    JSONObject sceneObject = effectObject.getJSONObject("Scene");
                    int sceneIdx = sceneObject.getInt("Index");
                    int type = sceneObject.getInt("Type");
                    int defaultSubtype = sceneObject.getInt("DefaultSubtype");
                    int defaultColorIdx = sceneObject.getInt("DefaultColorIdx");
                    int customSubtype = sceneObject.getInt("CustomSubtype");
                    int customColorIdx = sceneObject.getInt("CustomColorIdx");
                    JSONArray appList2 = appList;
                    int ret2 = ret;
                    try {
                        LightEffect eff = configParams.lightEffect.get(Integer.valueOf(sceneIdx));
                        if (eff == null) {
                            groupIdList = groupIdList2;
                            VSlog.e(JsonParseUtil.TAG, "JSONObject insert +++++ " + sceneIdx);
                            mediaPkgList = mediaPkgList2;
                            configParams.lightEffect.put(Integer.valueOf(sceneIdx), new LightEffect(sceneIdx, type, defaultSubtype, defaultColorIdx, customSubtype, customColorIdx));
                        } else {
                            groupIdList = groupIdList2;
                            mediaPkgList = mediaPkgList2;
                            VSlog.e(JsonParseUtil.TAG, "JSONObject update +++++ " + sceneIdx);
                            eff.type = type;
                            eff.defaultSubtype = defaultSubtype;
                            eff.defaultColorIdx = defaultColorIdx;
                            eff.customSubtype = customSubtype;
                            eff.customColorIdx = customColorIdx;
                        }
                        i3++;
                        configParams = this;
                        appList = appList2;
                        ret = ret2;
                        groupIdList2 = groupIdList;
                        mediaPkgList2 = mediaPkgList;
                    } catch (JSONException e2) {
                        e = e2;
                        VSlog.e(JsonParseUtil.TAG, "JSONObject fail");
                        e.printStackTrace();
                        return -1;
                    }
                }
                return ret;
            } catch (JSONException e3) {
                e = e3;
            }
        }

        public String toString() {
            return "JsonResult { JsonObject:" + (this.lightObject != null) + " version=" + this.version + ", date=" + this.date + ", timeLimitMode=" + this.timeLimitMode + ", beginTimeHour=" + this.beginTimeHour + ", beginTimeMin=" + this.beginTimeMin + ", endTimeHour=" + this.endTimeHour + ", endTimeMin=" + this.endTimeMin + ", notificationAppListMode=" + this.notificationAppListMode + ", mediaAppListMode=" + this.mediaAppListMode + ", mediaLightType=" + this.mediaLightType + ", notificationAppList=" + this.notificationAppList.toString() + ", incomingGroupIdList='" + this.incomingGroupIdList.toString() + "', mediaAppList=" + this.mediaAppList.toString() + '}';
        }

        public static ConfigParams loadConfigParamsFromJsonFile(int userId) throws JSONException, IOException {
            int ret;
            String configStr = JsonParseUtil.readJson(JsonParseUtil.VLIGHT_CONFIG_PATH + userId + JsonParseUtil.VLIGHT_CONFIG_PATH_SUffiX);
            if (configStr == null) {
                VSlog.d(JsonParseUtil.TAG, "loadConfigParamsFromJsonFile, use default params, configStr: " + configStr);
                return new ConfigParams();
            }
            try {
                JSONObject object = new JSONObject(configStr);
                ConfigParams config = new ConfigParams(object);
                if (JsonParseUtil.LIGHT_CASE == 6 || JsonParseUtil.LIGHT_CASE == 7) {
                    ret = config.parseJsonObjectV6();
                } else {
                    ret = config.parseJsonObjectV3();
                }
                if (ret < 0) {
                    VSlog.e(JsonParseUtil.TAG, "load fail ret: " + ret);
                    return new ConfigParams();
                }
                return config;
            } catch (JSONException e) {
                e.printStackTrace();
                return new ConfigParams();
            }
        }

        /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:22:0x0061 -> B:45:0x007b). Please report as a decompilation issue!!! */
        public static void storeConfigParamsToJsonFile(ConfigParams config, int userId) throws IOException {
            if (config == null) {
                VSlog.d(JsonParseUtil.TAG, "config null");
                return;
            }
            int ret = (JsonParseUtil.LIGHT_CASE == 6 || JsonParseUtil.LIGHT_CASE == 7) ? config.createJsonObjectV6() : config.createJsonObjectV3();
            if (ret < 0 || config.lightObject == null) {
                VSlog.e(JsonParseUtil.TAG, "JSONObject null");
                return;
            }
            String jsonString = config.lightObject.toString();
            FileOutputStream fileOutputStream = null;
            try {
            } catch (IOException e) {
                e.printStackTrace();
            }
            try {
                try {
                    File targetFile = new File(JsonParseUtil.VLIGHT_CONFIG_PATH + userId + JsonParseUtil.VLIGHT_CONFIG_PATH_SUffiX);
                    fileOutputStream = new FileOutputStream(targetFile);
                    fileOutputStream.write(jsonString.getBytes());
                    fileOutputStream.flush();
                    fileOutputStream.close();
                } catch (FileNotFoundException e2) {
                    e2.printStackTrace();
                    if (fileOutputStream != null) {
                        fileOutputStream.close();
                    }
                } catch (IOException e3) {
                    e3.printStackTrace();
                    if (fileOutputStream != null) {
                        fileOutputStream.close();
                    }
                }
            } catch (Throwable th) {
                if (fileOutputStream != null) {
                    try {
                        fileOutputStream.close();
                    } catch (IOException e4) {
                        e4.printStackTrace();
                    }
                }
                throw th;
            }
        }
    }
}
