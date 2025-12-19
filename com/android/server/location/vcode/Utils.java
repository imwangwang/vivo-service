package com.android.server.location.vcode;

import com.android.server.policy.InputExceptionReport;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/* loaded from: classes.dex */
public class Utils {
    public static String getStatistic(int[] datas) {
        int total = 0;
        int max = 0;
        int min = Integer.MAX_VALUE;
        int cnt = datas.length;
        if (cnt == 0) {
            return "none";
        }
        double tempSum = 0.0d;
        for (int data : datas) {
            total += data;
            if (max < data) {
                max = data;
            }
            if (min > data && data > 0) {
                min = data;
            }
            tempSum += data * data;
        }
        int mean = total / cnt;
        double dev = cnt == 1 ? mean : Math.sqrt((tempSum - (Math.pow(total, 2.0d) / cnt)) / (cnt - 1));
        return "" + mean + "*" + max + "*" + min + "*" + dev;
    }

    public static String getStatisticInt(ArrayList<Integer> list) {
        if (list == null || list.size() == 0) {
            return "none";
        }
        int total = 0;
        int max = 0;
        int min = Integer.MAX_VALUE;
        int cnt = list.size();
        if (cnt == 0) {
            return "none";
        }
        double tempSum = 0.0d;
        Iterator<Integer> it = list.iterator();
        while (it.hasNext()) {
            int data = it.next().intValue();
            total += data;
            if (max < data) {
                max = data;
            }
            if (min > data && data > 0) {
                min = data;
            }
            tempSum += data * data;
        }
        int mean = total / cnt;
        double dev = cnt == 1 ? mean : Math.sqrt((tempSum - (Math.pow(total, 2.0d) / cnt)) / (cnt - 1));
        return "" + mean + "*" + max + "*" + min + "*" + dev;
    }

    public static String getStatisticFloat(ArrayList<Float> list) {
        if (list == null || list.size() == 0) {
            return "none";
        }
        float total = 0.0f;
        float max = 0.0f;
        float min = Float.MAX_VALUE;
        int cnt = list.size();
        if (cnt == 0) {
            return "none";
        }
        double tempSum = 0.0d;
        Iterator<Float> it = list.iterator();
        while (it.hasNext()) {
            float data = it.next().floatValue();
            total += data;
            if (max < data) {
                max = data;
            }
            if (min > data && data > 0.0f) {
                min = data;
            }
            tempSum += data * data;
        }
        float mean = total / cnt;
        double dev = cnt == 1 ? mean : Math.sqrt((tempSum - (Math.pow(total, 2.0d) / cnt)) / (cnt - 1));
        return "" + mean + "*" + max + "*" + min + "*" + dev;
    }

    public static String getSensorData(ArrayList<Float> list) {
        if (list == null || list.size() == 0) {
            return "none";
        }
        StringBuilder ret = new StringBuilder();
        Iterator<Float> it = list.iterator();
        while (it.hasNext()) {
            float data = it.next().floatValue();
            ret.append(data).append("*");
        }
        return new String(ret);
    }

    public static String getIntegerData(ArrayList<Integer> list) {
        if (list == null || list.size() == 0) {
            return "none";
        }
        StringBuilder ret = new StringBuilder();
        Iterator<Integer> it = list.iterator();
        while (it.hasNext()) {
            int data = it.next().intValue();
            ret.append(data).append("*");
        }
        return ret.toString();
    }

    public static String getMapData(ArrayList<String> data) {
        if (data == null || data.size() == 0) {
            return "0*0*0*0*0*0*0*0*0*0*0*0";
        }
        long noOriSum = 0;
        long oriSum = 0;
        long noOri0To15 = 0;
        long noOri15To30 = 0;
        long noOri30To60 = 0;
        long noOri60To90 = 0;
        long noOri90 = 0;
        Iterator<String> it = data.iterator();
        long ori0To15 = 0;
        long ori90 = 0;
        long ori60To90 = 0;
        long ori30To60 = 0;
        long ori15To30 = 0;
        while (it.hasNext()) {
            long ori902 = ori0To15;
            String temp_data = it.next();
            String[] temp_string = temp_data.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            long oriSum2 = oriSum;
            long noOri0To152 = noOri0To15;
            long noOri15To302 = noOri15To30;
            long noOri30To602 = noOri30To60;
            long noOri60To902 = noOri60To90;
            if ("false".equals(temp_string[2])) {
                noOriSum++;
                if ("-1".equals(temp_string[1]) || "1".equals(temp_string[1])) {
                    noOri0To15 = noOri0To152 + 1;
                    ori0To15 = ori902;
                    oriSum = oriSum2;
                    noOri15To30 = noOri15To302;
                    noOri30To60 = noOri30To602;
                    noOri60To90 = noOri60To902;
                } else if ("-2".equals(temp_string[1]) || "2".equals(temp_string[1])) {
                    noOri15To30 = noOri15To302 + 1;
                    ori0To15 = ori902;
                    oriSum = oriSum2;
                    noOri0To15 = noOri0To152;
                    noOri30To60 = noOri30To602;
                    noOri60To90 = noOri60To902;
                } else if ("-3".equals(temp_string[1]) || "3".equals(temp_string[1])) {
                    noOri30To60 = noOri30To602 + 1;
                    ori0To15 = ori902;
                    oriSum = oriSum2;
                    noOri0To15 = noOri0To152;
                    noOri15To30 = noOri15To302;
                    noOri60To90 = noOri60To902;
                } else if ("-4".equals(temp_string[1]) || "4".equals(temp_string[1])) {
                    noOri60To90 = noOri60To902 + 1;
                    ori0To15 = ori902;
                    oriSum = oriSum2;
                    noOri0To15 = noOri0To152;
                    noOri15To30 = noOri15To302;
                    noOri30To60 = noOri30To602;
                } else if ("-5".equals(temp_string[1]) || InputExceptionReport.LEVEL_VERY_LOW.equals(temp_string[1])) {
                    noOri90++;
                    ori0To15 = ori902;
                    oriSum = oriSum2;
                    noOri0To15 = noOri0To152;
                    noOri15To30 = noOri15To302;
                    noOri30To60 = noOri30To602;
                    noOri60To90 = noOri60To902;
                } else {
                    ori0To15 = ori902;
                    oriSum = oriSum2;
                    noOri0To15 = noOri0To152;
                    noOri15To30 = noOri15To302;
                    noOri30To60 = noOri30To602;
                    noOri60To90 = noOri60To902;
                }
            } else {
                long noOri902 = noOri90;
                if (!"true".equals(temp_string[2])) {
                    ori0To15 = ori902;
                    oriSum = oriSum2;
                    noOri0To15 = noOri0To152;
                    noOri15To30 = noOri15To302;
                    noOri30To60 = noOri30To602;
                    noOri60To90 = noOri60To902;
                    noOri90 = noOri902;
                } else {
                    long oriSum3 = oriSum2 + 1;
                    if ("-1".equals(temp_string[1]) || "1".equals(temp_string[1])) {
                        ori15To30++;
                        oriSum = oriSum3;
                        ori0To15 = ori902;
                        noOri0To15 = noOri0To152;
                        noOri15To30 = noOri15To302;
                        noOri30To60 = noOri30To602;
                        noOri60To90 = noOri60To902;
                        noOri90 = noOri902;
                    } else if ("-2".equals(temp_string[1]) || "2".equals(temp_string[1])) {
                        ori30To60++;
                        oriSum = oriSum3;
                        ori0To15 = ori902;
                        noOri0To15 = noOri0To152;
                        noOri15To30 = noOri15To302;
                        noOri30To60 = noOri30To602;
                        noOri60To90 = noOri60To902;
                        noOri90 = noOri902;
                    } else if ("-3".equals(temp_string[1]) || "3".equals(temp_string[1])) {
                        ori60To90++;
                        oriSum = oriSum3;
                        ori0To15 = ori902;
                        noOri0To15 = noOri0To152;
                        noOri15To30 = noOri15To302;
                        noOri30To60 = noOri30To602;
                        noOri60To90 = noOri60To902;
                        noOri90 = noOri902;
                    } else if ("-4".equals(temp_string[1]) || "4".equals(temp_string[1])) {
                        ori90++;
                        oriSum = oriSum3;
                        ori0To15 = ori902;
                        noOri0To15 = noOri0To152;
                        noOri15To30 = noOri15To302;
                        noOri30To60 = noOri30To602;
                        noOri60To90 = noOri60To902;
                        noOri90 = noOri902;
                    } else if ("-5".equals(temp_string[1]) || InputExceptionReport.LEVEL_VERY_LOW.equals(temp_string[1])) {
                        ori0To15 = ori902 + 1;
                        oriSum = oriSum3;
                        noOri0To15 = noOri0To152;
                        noOri15To30 = noOri15To302;
                        noOri30To60 = noOri30To602;
                        noOri60To90 = noOri60To902;
                        noOri90 = noOri902;
                    } else {
                        oriSum = oriSum3;
                        ori0To15 = ori902;
                        noOri0To15 = noOri0To152;
                        noOri15To30 = noOri15To302;
                        noOri30To60 = noOri30To602;
                        noOri60To90 = noOri60To902;
                        noOri90 = noOri902;
                    }
                }
            }
        }
        long ori903 = ori0To15;
        StringBuilder sbAppend = new StringBuilder().append("").append(noOriSum).append("*").append(noOri0To15).append("*").append(noOri15To30).append("*").append(noOri30To60).append("*").append(noOri60To90).append("*").append(noOri90).append("*").append(oriSum).append("*");
        long noOriSum2 = ori15To30;
        StringBuilder sbAppend2 = sbAppend.append(noOriSum2).append("*");
        long ori0To152 = ori30To60;
        StringBuilder sbAppend3 = sbAppend2.append(ori0To152).append("*");
        long ori15To302 = ori60To90;
        StringBuilder sbAppend4 = sbAppend3.append(ori15To302).append("*");
        long ori30To602 = ori90;
        return sbAppend4.append(ori30To602).append("*").append(ori903).toString();
    }

    public static float calculateAverageRate(float rate, int count, float[] arrRate) {
        if (count == 1) {
            arrRate[0] = rate;
            return rate;
        }
        if (count == 2) {
            arrRate[1] = rate;
            return (arrRate[0] + arrRate[1]) / 2.0f;
        }
        if (count == 3) {
            arrRate[2] = rate;
            return ((arrRate[0] + arrRate[1]) + arrRate[2]) / 3.0f;
        }
        if (count > 3) {
            arrRate[0] = arrRate[1];
            arrRate[1] = arrRate[2];
            arrRate[2] = rate;
            return ((arrRate[0] + arrRate[1]) + arrRate[2]) / 3.0f;
        }
        return rate;
    }

    public static int calculateAverageGpsScore(int gpsScore, int count, int[] last3GpsScore) {
        if (count == 1) {
            last3GpsScore[0] = gpsScore;
            return gpsScore;
        }
        if (count == 2) {
            last3GpsScore[1] = gpsScore;
            return (last3GpsScore[0] + last3GpsScore[1]) / 2;
        }
        if (count == 3) {
            last3GpsScore[2] = gpsScore;
            return ((last3GpsScore[0] + last3GpsScore[1]) + last3GpsScore[2]) / 3;
        }
        if (count > 3) {
            last3GpsScore[0] = last3GpsScore[1];
            last3GpsScore[1] = last3GpsScore[2];
            last3GpsScore[2] = gpsScore;
            return ((last3GpsScore[0] + last3GpsScore[1]) + last3GpsScore[2]) / 3;
        }
        return gpsScore;
    }

    public static String getAllPga(Map<Long, Long> map, String platForm, int jammingMask) {
        if (map == null || map.size() == 0) {
            return "none";
        }
        int normal = 0;
        int abNormal = 0;
        int midNormal = 0;
        if (jammingMask == 1) {
            for (Map.Entry<Long, Long> entry : map.entrySet()) {
                if (entry.getValue().longValue() == 0) {
                    normal++;
                } else {
                    abNormal++;
                }
            }
        } else if ("QCOM".equals(platForm)) {
            for (Map.Entry<Long, Long> entry2 : map.entrySet()) {
                long value = entry2.getValue().longValue();
                if (value >= 0) {
                    normal++;
                } else if (value < 0 && value > -12) {
                    midNormal++;
                } else if (value <= -12) {
                    abNormal++;
                }
            }
        } else if ("MTK".equals(platForm)) {
            for (Map.Entry<Long, Long> entry3 : map.entrySet()) {
                long value2 = entry3.getValue().longValue();
                if (value2 >= 14) {
                    normal++;
                } else if (value2 < 14 && value2 > 6) {
                    midNormal++;
                } else if (value2 <= 6) {
                    abNormal++;
                }
            }
        }
        return normal + "*" + midNormal + "*" + abNormal;
    }

    public static String getPgaType(ArrayList<Long> list) {
        if (list == null || list.size() == 0) {
            return "none";
        }
        Map<Long, Integer> pgaCnt = new HashMap<>();
        StringBuilder ret = new StringBuilder();
        Iterator<Long> it = list.iterator();
        while (it.hasNext()) {
            long data = it.next().longValue();
            if (pgaCnt.containsKey(Long.valueOf(data))) {
                pgaCnt.put(Long.valueOf(data), Integer.valueOf(pgaCnt.get(Long.valueOf(data)).intValue() + 1));
            } else {
                pgaCnt.put(Long.valueOf(data), 1);
            }
        }
        for (Map.Entry<Long, Integer> entry : pgaCnt.entrySet()) {
            ret.append(entry.getKey()).append("*").append(entry.getValue()).append("*");
        }
        return ret.toString();
    }
}
