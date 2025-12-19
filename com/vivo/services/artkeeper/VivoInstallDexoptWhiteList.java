package com.vivo.services.artkeeper;

import com.vivo.services.rms.Platform;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorService;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes.dex */
public class VivoInstallDexoptWhiteList {
    public static final List<String> InstallDexoptWhiteListHighPerf = new ArrayList<String>() { // from class: com.vivo.services.artkeeper.VivoInstallDexoptWhiteList.1
        {
            add("com.tencent.mm");
            add("com.xunmeng.pinduoduo");
            add(PivotConstant.PKG_DOUYIN);
            add("com.tencent.mobileqq");
            add("com.eg.android.AlipayGphone");
            add("com.smile.gifmaker");
            add("com.kuaishou.nebula");
            add("com.ss.android.ugc.aweme.lite");
            add(PivotConstant.PKG_TAOBAO);
            add("com.alibaba.android.rimet");
            add("com.kugou.android");
            add("com.xingin.xhs");
            add("com.ss.android.ugc.live");
            add("com.netease.cloudmusic");
            add("com.ximalaya.ting.android");
            add("com.tencent.karaoke");
            add("com.icbc");
            add("com.zhihu.android");
            add("com.kwai.videoeditor");
            add("com.tencent.wework");
            add("com.moji.mjweather");
            add("com.duowan.kiwi");
            add("com.immomo.momo");
            add("com.lingan.seeyou");
            add("com.videogo");
            add("air.tv.douyu.android");
            add("com.duowan.mobile");
            add("cn.soulapp.android");
            add("com.luna.music");
            add("com.netease.mc.vivo");
            add("com.wepie.snake.vivo");
            add("com.tencent.tmgp.cf");
            add("com.outfit7.talkingtomgoldrun.vivo");
            add(Vivo4DGameVibratorService.EXCLUDE_AWI_SUPPORT_QQ_SPEED_PKG);
            add("com.miHoYo.Yuanshen");
        }
    };
    public static final List<String> InstallDexoptWhiteListNormalPerf = new ArrayList<String>() { // from class: com.vivo.services.artkeeper.VivoInstallDexoptWhiteList.2
        {
            add("com.tencent.mm");
            add("com.xunmeng.pinduoduo");
            add(PivotConstant.PKG_DOUYIN);
            add("com.tencent.mobileqq");
            add("com.eg.android.AlipayGphone");
            add("com.smile.gifmaker");
            add("com.kuaishou.nebula");
            add("com.ss.android.ugc.aweme.lite");
            add(PivotConstant.PKG_TAOBAO);
            add("com.alibaba.android.rimet");
            add("com.dragon.read");
            add("com.ss.android.article.news");
            add("com.ss.android.article.video");
            add("tv.danmaku.bili");
            add("com.kugou.android");
            add("com.xingin.xhs");
            add("com.ss.android.ugc.live");
            add("com.netease.cloudmusic");
            add("com.ximalaya.ting.android");
            add("com.tencent.karaoke");
            add("com.icbc");
            add("com.zhihu.android");
            add("com.kwai.videoeditor");
            add("com.tencent.wework");
            add("com.moji.mjweather");
            add("com.duowan.kiwi");
            add("com.immomo.momo");
            add("com.lingan.seeyou");
            add("com.videogo");
            add("air.tv.douyu.android");
            add("com.duowan.mobile");
            add("cn.soulapp.android");
            add("com.luna.music");
            add("com.netease.mc.vivo");
            add("com.wepie.snake.vivo");
            add("com.tencent.tmgp.cf");
            add("com.outfit7.talkingtomgoldrun.vivo");
            add(Vivo4DGameVibratorService.EXCLUDE_AWI_SUPPORT_QQ_SPEED_PKG);
            add("com.miHoYo.Yuanshen");
            add("cn.hsa.app");
            add("com.kuaikan.comic");
            add("com.wuba.zhuanzhuan");
            add("com.chaoxing.mobile");
            add("com.sina.news");
            add("com.wuba");
            add("com.jingyao.easybike");
            add("com.shizhuang.duapp");
            add("com.tencent.token");
            add("com.ss.android.article.lite");
            add(PivotConstant.PKG_QQ_LIVE);
            add("com.example.businesshall");
            add("com.snda.wifilocating");
            add("com.shoujiduoduo.ringtone");
            add(PivotConstant.PKG_WEIBO);
            add("com.tencent.qqmusic");
            add("com.sgcc.wsgw.cn");
            add("com.sdu.didi.psnger");
            add("com.sankuai.meituan");
            add("com.tencent.gamehelper.smoba");
            add("com.chinamobile.mcloud");
        }
    };

    public static boolean pkgInInstallDexoptWhiteList(String packageName) {
        if (packageName == null) {
            return false;
        }
        if (Platform.isHighPerfDevice()) {
            return InstallDexoptWhiteListHighPerf.contains(packageName);
        }
        return InstallDexoptWhiteListNormalPerf.contains(packageName);
    }
}
