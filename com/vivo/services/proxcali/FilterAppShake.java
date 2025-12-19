package com.vivo.services.proxcali;

import android.app.ActivityManagerNative;
import android.app.IActivityManager;
import android.app.IVivoProcessObserver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.SystemClock;
import com.vivo.common.utils.VLog;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/* loaded from: classes.dex */
class FilterAppShake {
    private static final String TAG = "FilterAppShake";
    private static boolean mUseWhiteList = false;
    private Context mContext;
    private Intent mIntent = null;
    private IActivityManager mActivityManager = ActivityManagerNative.getDefault();
    private String mClassName = null;
    private long mStartTime = 0;
    private HashMap<String, String> mActivityMap = new HashMap<>();
    private int mVersion = 0;
    private float mNormalFilterValue = 0.9f;
    private int mAccFilterDuration = 5000;
    private List<String> mAccWhiteList = new ArrayList();
    private Map<String, String> mAccBlackMap = new HashMap<String, String>() { // from class: com.vivo.services.proxcali.FilterAppShake.1
        {
            put("com.ximalaya.ting.android", "0.9");
            put(PivotConstant.PKG_IQIYI, "0.9");
            put("com.kmxs.reader", "0.9");
            put("com.hunantv.imgo.activity", "0.9");
            put("com.le123.ysdq", "0.6");
            put("com.sohu.sohuvideo", "0.9");
            put("com.xs.fm", "0.7");
            put("com.lingan.seeyou", "0.9");
            put("com.shuqi.controller", "0.9");
            put("com.tencent.wifimanager", "0.5");
            put("com.jxedt", "0.9");
            put("com.mampod.ergedd", "0.9");
            put("com.jifen.qukan", "0.9");
            put("com.snda.lantern.wifilocating", "0.8");
            put("com.benqu.wuta", "0.8");
            put("com.jsmcc", "0.9");
            put("com.didapinche.booking", "0.9");
            put("com.kuaiyin.player", "0.9");
            put("com.youloft.calendar", "0.8");
            put("com.letv.android.client", "0.9");
            put("com.cootek.crazyreader", "0.9");
            put("com.sinyee.babybus.chants", "0.9");
            put("cn.etouch.ecalendar", "0.8");
            put("com.all.video", "0.9");
            put("com.alibaba.ailabs.tg", "0.9");
            put("com.chaozh.iReader.dj", "0.9");
            put("com.lechuan.mdxs", "0.8");
            put("com.martian.ttbook", "0.8");
            put("com.zhongduomei.rrmj.society", "0.9");
            put("com.yueyou.adreader", "0.9");
            put("com.ximalaya.ting.lite", "0.9");
            put("com.yoosee", "0.7");
            put("com.mygolbs.mybus", "0.7");
            put("com.storm.smart", "0.9");
            put("com.qsmy.walkmonkey", "0.7");
            put("com.dou_pai.DouPai", "0.8");
            put("fm.qingting.qtradio", "0.8");
            put("com.calendar2345", "0.9");
            put("im.weshine.keyboard", "0.9");
            put("com.meitu.wheecam", "0.8");
            put("com.lechuan.midunovel", "0.8");
            put("com.xingluo.molitt", "0.9");
            put("com.tianqi2345", "0.9");
            put("com.laidian.xiu", "0.9");
            put("com.tencent.tgclub", "0.9");
            put("sina.mobile.tianqitong", "0.7");
            put("com.ihaozhuo.youjiankang", "0.7");
            put("com.lianaibiji.dev", "0.7");
            put("com.jdd.motorfans", "0.9");
            put("com.mampod.song", "0.9");
            put("com.yunyi.smartcamera", "0.8");
            put("com.bestmind.antifraud", "0.9");
            put("com.geek.jk.weather.fission", "0.9");
            put("com.duitang.main", "0.8");
            put("com.youqi.miaomiao", "0.8");
            put("com.maiya.weather", "0.9");
            put("com.ld.ring", "0.9");
            put("com.nipai", "0.9");
            put("com.xunrui.duokai_box", "0.8");
            put("com.yjqlds.clean", "0.9");
            put("com.idiom.king", "0.9");
            put("com.macrovideo.v380pro", "0.9");
            put("com.Kingdee.Express", "0.8");
            put("com.geek.zwweather", "0.9");
            put("com.dianshijia.tvlive", "0.8");
            put("com.enqualcomm.kids.cyp", "0.9");
            put("com.sesame.video", "0.9");
            put("com.geek.luck.calendar.app", "0.99");
            put("com.tianqiyubao2345", "0.9");
            put("com.wanxiangsiwei.beisu", "0.7");
            put("com.soft.blued", "0.99");
            put("com.cashtoutiao", "0.9");
            put("com.mendon.riza", "0.7");
            put("com.xiangha", "0.9");
            put("com.Demenci.game.vivo", "0.9");
            put("com.kuaiyuhudong.djshow", "0.8");
            put("com.gamestar.perfectpiano", "0.9");
            put("com.ycc365plus.ali", "0.8");
            put("com.zs.clean", "0.9");
            put("com.xiaoshi.tuse", "0.8");
            put("com.nowcasting.activity", "0.9");
            put("com.macrovideo.v380", "0.99");
            put("com.xingluo.mpa", "0.8");
            put("com.dmzj.manhua", "0.8");
            put("cc.quanben.novel", "0.7");
            put(PivotConstant.PKG_DOUYIN, "0.9");
            put("com.smile.gifmaker", "0.9");
            put("com.baidu.searchbox", "0.9");
            put(PivotConstant.PKG_WEIBO, "0.9");
            put("com.ximalaya.ting.android", "0.9");
            put("com.UCMobile", "0.9");
            put("com.zhihu.android", "0.9");
            put("com.duowan.kiwi", "0.9");
            put("com.jco.aiview", "0.9");
            put("com.happy.brush", "0.9");
            put("com.agg.picent", "0.9");
            put("com.shangfang.gylm", "0.9");
            put("com.bankcomm.maidanba", "0.9");
            put("android.zhibo8", "0.9");
            put("com.taou.maimai", "0.9");
            put("tv.danmaku.bili", "0.8");
            put(PivotConstant.PKG_QQ_LIVE, "0.8");
            put("com.dragon.read", "0.8");
            put("com.youku.phone", "0.8");
            put("com.hunantv.imgo.activity", "0.8");
            put(PivotConstant.PKG_IQIYI, "0.8");
            put("com.netease.cloudmusic", "0.8");
            put("com.tencent.mobileqq", "0.8");
            put("com.tencent.qqmusic", "0.8");
        }
    };
    private IVivoProcessObserver mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.vivo.services.proxcali.FilterAppShake.2
        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            ResolveInfo info;
            if (cpn == null) {
                return;
            }
            FilterAppShake.this.mClassName = cpn.getClassName();
            String topName = cpn.getPackageName();
            FilterAppShake.this.mStartTime = SystemClock.elapsedRealtime();
            try {
                if (!topName.equals("com.bbk.launcher2") && !FilterAppShake.this.mActivityMap.containsKey(topName)) {
                    FilterAppShake.this.mIntent.setPackage(topName);
                    List<ResolveInfo> infos = FilterAppShake.this.mContext.getPackageManager().queryIntentActivities(FilterAppShake.this.mIntent, 0);
                    if (infos.size() > 0 && (info = infos.get(0)) != null) {
                        FilterAppShake.this.mActivityMap.put(info.activityInfo.packageName, info.activityInfo.name);
                        VLog.d(FilterAppShake.TAG, "acc filter: add pkg = " + info.activityInfo.packageName + " , launcher activity name = " + info.activityInfo.name);
                    }
                }
            } catch (Exception e) {
                VLog.d(FilterAppShake.TAG, "get launcher activity name failed = " + e + " , pkg = " + topName);
            }
            VLog.d(FilterAppShake.TAG, "onForegroundActivitiesChanged cpn = " + cpn);
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
        }
    };

    FilterAppShake(Context context) {
        this.mContext = null;
        this.mContext = context;
    }

    void handleBootComplete() {
        registerProcessObserver();
        getLauncherActivityNames();
    }

    void registerProcessObserver() {
        try {
            this.mActivityManager.registerVivoProcessObserver(this.mProcessObserver, 1);
        } catch (Exception e) {
            VLog.d(TAG, "registerVivoProcessObserver failed");
        }
    }

    private void getLauncherActivityNames() {
        try {
            this.mIntent = new Intent("android.intent.action.MAIN", (Uri) null);
            this.mIntent.addCategory("android.intent.category.LAUNCHER");
            PackageManager packageManager = this.mContext.getPackageManager();
            List<ResolveInfo> packageInfos = packageManager.queryIntentActivities(this.mIntent, 0);
            for (int i = 0; i < packageInfos.size(); i++) {
                String launcherActivityName = packageInfos.get(i).activityInfo.name;
                String name = packageInfos.get(i).activityInfo.packageName;
                this.mActivityMap.put(name, launcherActivityName);
            }
        } catch (Exception e) {
            VLog.d(TAG, "get launcher activity names failed = " + e);
        }
    }

    int getAccFilterDuration() {
        return this.mAccFilterDuration;
    }

    void setVersion(int version) {
        this.mVersion = version;
        VLog.d(TAG, "setVersion: " + this.mVersion);
    }

    void setNormalFilterValue(float filterValue) {
        this.mNormalFilterValue = filterValue;
        VLog.d(TAG, "setNormalFilterValue: " + this.mNormalFilterValue);
    }

    void setAccFilterDuration(int filterDuration) {
        this.mAccFilterDuration = filterDuration;
        VLog.d(TAG, "setAccFilterDuration: " + this.mAccFilterDuration);
    }

    void setAccWhiteList(List<String> list) {
        this.mAccWhiteList.clear();
        this.mAccWhiteList = list;
        VLog.d(TAG, "setAccWhiteList: " + this.mAccWhiteList.toString());
    }

    void setAccBlackMap(Map<String, String> map) {
        this.mAccBlackMap.clear();
        this.mAccBlackMap = map;
        VLog.d(TAG, "setAccBlackMap: " + this.mAccBlackMap.toString());
    }

    float getFilterCoef(String pkg) {
        if (mUseWhiteList && this.mAccWhiteList.size() > 0) {
            if (this.mAccWhiteList.contains(pkg)) {
                return 0.0f;
            }
            return this.mNormalFilterValue;
        }
        if (this.mAccBlackMap.size() <= 0 || !this.mAccBlackMap.containsKey(pkg)) {
            return 0.0f;
        }
        return Float.valueOf(this.mAccBlackMap.get(pkg)).floatValue();
    }

    boolean getIsNeedFilter(String pkg) {
        if (mUseWhiteList && this.mAccWhiteList.size() > 0) {
            if (this.mAccWhiteList.contains(pkg)) {
                VLog.d(TAG, "acc filter: pkg = " + pkg + " in white list");
                return false;
            }
        } else {
            if (this.mAccBlackMap.size() <= 0) {
                return false;
            }
            if (!this.mAccBlackMap.containsKey(pkg)) {
                VLog.d(TAG, "acc filter: pkg = " + pkg + " not in black list");
                return false;
            }
        }
        if (SystemClock.elapsedRealtime() - this.mStartTime >= this.mAccFilterDuration) {
            VLog.d(TAG, "acc filter: pkg = " + pkg + " register acc is overtime");
            return false;
        }
        if (!this.mClassName.equals(this.mActivityMap.get(pkg))) {
            VLog.d(TAG, "acc filter: pkg = " + pkg + " top activity name is not launcher activity name");
            return false;
        }
        return true;
    }
}
