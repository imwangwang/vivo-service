package com.vivo.services.artkeeper;

import android.util.ArrayMap;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/* loaded from: classes.dex */
public class VivoProjectsOnTheMarketTime {
    public static final ArrayMap<String, String> projects = new ArrayMap<>();

    static {
        projects.put("PD2318", "2023-11-12");
        projects.put("PD2279J", "2023-11-08");
        projects.put("PD2317", "2023-10-27");
        projects.put("PD2308", "2023-10-24");
        projects.put("PD2313", "2023-10-20");
        projects.put("PD2312", "2023-09-15");
        projects.put("PD2314", "2023-09-07");
        projects.put("DPD2305", "2023-08-15");
        projects.put("DPD2307", "2023-05-20");
        projects.put("DPD2106C", "2022-04-15");
        projects.put("PD2304", "2023-07-10");
        projects.put("PD2301", "2023-05-31");
        projects.put("PD2302", "2023-05-31");
        projects.put("PD2285", "2023-05-13");
        projects.put("DPD2106", "2022-04-15");
        projects.put("PD2282", "2023-06-01");
        projects.put("PD2283", "2023-06-08");
        projects.put("PD2284", "2023-06-30");
        projects.put("PD2279", "2023-05-25");
        projects.put("PD2278", "2023-05-12");
        projects.put("PD2230E", "2023-03-20");
        projects.put("PD2271", "2023-04-26");
        projects.put("PD2236", "2023-03-20");
        projects.put("PD2272", "2023-03-24");
        projects.put("PD2270", "2023-03-31");
        projects.put("PD2219", "2022-07-11");
        projects.put("PD2188KA", "2022-06-01");
        projects.put("PD2190", "2022-04-30");
        projects.put("DPD2220A", "2023-05-18");
        projects.put("PD2199", "2022-06-01");
        projects.put("PD2073", "2022-04-01");
        projects.put("PD2266", "2023-04-22");
        projects.put("DPD2221", "2023-04-15");
        projects.put("PD2250", "2023-01-01");
        projects.put("PD2256", "2023-04-21");
        projects.put("PD2185", "2022-04-29");
        projects.put("PD2230", "2022-12-15");
        projects.put("DPD2135A", "2022-06-01");
        projects.put("DPD2205A", "2022-11-30");
        projects.put("PD2254", "2022-12-29");
        projects.put("PD2239", "2022-12-30");
        projects.put("PD2164P", "2022-10-01");
        projects.put("PD2244", "2022-12-20");
        projects.put("PD2245", "2022-12-30");
        projects.put("PD2156FA", "2022-10-28");
        projects.put("PD2069K", "2022-09-20");
        projects.put("PD2238", "2022-12-08");
        projects.put("PD2242", "2022-12-06");
        projects.put("PD2156", "2022-10-28");
        projects.put("PD2164", "2022-09-03");
        projects.put("PD2106", "2022-04-28");
        projects.put("PD2207", "2022-05-27");
        projects.put("PD2186", "2022-05-05");
        projects.put("PD2196", "2022-04-20");
        projects.put("PD2241", "2022-11-30");
        projects.put("PD2243", "2022-11-30");
        projects.put("PD2197", "2022-09-01");
        projects.put("PD2171", "2022-01-10");
        projects.put("PD2164K", "2022-09-03");
        projects.put("PD2232", "2023-01-10");
        projects.put("PD2231", "2022-11-01");
        projects.put("PD2188KA", "2022-06-01");
        projects.put("PD2229", "2022-09-29");
        projects.put("PD2228", "2022-09-08");
        projects.put("PD2197C", "2022-06-01");
        projects.put("PD2227", "2022-11-30");
        projects.put("PD2197", "2022-06-01");
        projects.put("PD2220", "2022-09-05");
        projects.put("PD2199G", "2022-06-01");
        projects.put("PD2218", "2022-07-21");
        projects.put("PD2217", "2022-07-21");
        projects.put("TD2203", "2022-03-30");
        projects.put("PD2224", "2022-08-15");
        projects.put("PD2180D", "2022-03-31");
        projects.put("PD2203", "2022-05-31");
        projects.put("PD2202", "2022-06-10");
        projects.put("PD2031", "2022-04-15");
        projects.put("PD2102", "2022-04-30");
        projects.put("PD1963", "2022-04-15");
        projects.put("PD2191", "2022-04-20");
        projects.put("PD2194", "2022-04-10");
        projects.put("PD2188GA", "2022-04-13");
        projects.put("PD1955", "2022-04-10");
        projects.put("PD2080", "2022-03-01");
        projects.put("PD2189", "2022-04-05");
        projects.put("PD2190", "2022-04-30");
        projects.put("PD2157", "2022-03-25");
        projects.put("PD2188", "2022-06-01");
        projects.put("PD2168", "2022-01-14");
        projects.put("PD2183", "2022-04-27");
        projects.put("PD2180", "2022-03-31");
        projects.put("PD2166", "2022-02-23");
        projects.put("PD2178", "2022-04-22");
        projects.put("PD2165", "2022-01-01");
        projects.put("PD2170", "2022-04-15");
        projects.put("PD2172", "2022-01-10");
        projects.put("DPD2106", "2022-04-15");
        projects.put("PD2112", "2022-04-28");
    }

    public static long getProjectOnTheMarketTime(String projectName) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
        String dateStr = projects.get(projectName);
        if (dateStr == null) {
            return 0L;
        }
        try {
            Date date = sdf.parse(dateStr);
            long unixTime = date.getTime();
            return unixTime;
        } catch (Exception e) {
            return 0L;
        }
    }
}
