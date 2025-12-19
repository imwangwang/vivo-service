package com.android.server.multilandswin.config;

import android.content.Context;
import android.os.Bundle;
import android.provider.Settings;
import android.util.VivoMwUtils;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoMultiLandsSpecialListManager {
    public static final String ACTIVITY_EMBEDDING_ALLOW_READ_PROPERTY_LIST = "ACTIVITY_EMBEDDING_ALLOW_READ_PROPERTY_LIST";
    public static final HashSet<String> ACTIVITY_EMBEDDING_ALLOW_READ_PROPERTY_LIST_LOCAL;
    public static final int ACTIVITY_EMBEDDING_ALLOW_READ_PROPERTY_LIST_LOCAL_VERSION = 1;
    public static final String ACTIVITY_EMBEDDING_BLACKLIST = "ACTIVITY_EMBEDDING_BLACKLIST";
    public static final int ACTIVITY_EMBEDDING_BLACKLIST_LOCAL_VERSION = 1;
    public static final String ACTIVITY_EMBEDDING_WHITELIST = "ACTIVITY_EMBEDDING_WHITELIST";
    public static final int ACTIVITY_EMBEDDING_WHITELIST_LOCAL_VERSION = 1;
    public static final String AE_FREE_DRAG_WHITELIST = "AE_FREE_DRAG_WHITELIST";
    public static final HashSet<String> AE_FREE_DRAG_WHITELIST_LOCAL;
    public static final int AE_FREE_DRAG_WHITELIST_LOCAL_VERSION = 1;
    public static final String DEFAULT_FULLSCREEN_ACTIVITIES = "DEFAULT_FULLSCREEN_ACTIVITIES";
    public static final int DEFAULT_FULLSCREEN_ACTIVITIES_LOCAL_VERSION = 2;
    public static final String DRAG_BLACKLIST = "DRAG_BLACKLIST";
    public static final int DRAG_BLACKLIST_LOCAL_VERSION = 1;
    public static final String DRAG_FULL_LIST = "DRAG_FULL_LIST";
    public static final int DRAG_FULL_LIST_LOCAL_VERSION = 1;
    public static final String ENTER_EXIT_ML_NO_RELAUNCH_PKGS = "ENTER_EXIT_ML_NO_RELAUNCH_PKGS";
    public static final int ENTER_EXIT_ML_NO_RELAUNCH_PKGS_LOCAL_VERSION = 1;
    public static final String FORBID_MULTI_RESUME = "FORBID_MULTI_RESUME";
    public static final int FORBID_MULTI_RESUME_LOCAL_VERSION = 1;
    public static final String FREE_DRAG_WHITELIST = "FREE_DRAG_WHITELIST";
    public static final int FREE_DRAG_WHITELIST_LOCAL_VERSION = 1;
    private static final String KEY_CONFIG_TYPE = "configType";
    private static final String KEY_PACKAGE_LIST = "pkg_list";
    private static final String KEY_VERSION = "version";
    public static final String NOT_RELAUNCH_ACTIVITIES_FOR_FOLD = "NOT_RELAUNCH_ACTIVITIES_FOR_FOLD";
    public static final int NOT_RELAUNCH_ACTIVITIES_FOR_FOLD_LOCAL_VERSION = 1;
    public static final String NOT_ROTATE_LIST = "NOT_ROTATE_LIST";
    public static final int NOT_ROTATE_LIST_LOCAL_VERSION = 1;
    public static final String PAD_MODE_DRAG_FULL_LIST = "PAD_MODE_DRAG_FULL_LIST";
    public static final HashSet<String> PAD_MODE_DRAG_FULL_LIST_LOCAL;
    public static final int PAD_MODE_DRAG_FULL_LIST_LOCAL_VERSION = 1;
    public static final String PAD_MODE_FREE_DRAG_WHITELIST = "PAD_MODE_FREE_DRAG_WHITELIST";
    public static final HashSet<String> PAD_MODE_FREE_DRAG_WHITELIST_LOCAL;
    public static final int PAD_MODE_FREE_DRAG_WHITELIST_LOCAL_VERSION = 1;
    private static final String SETTINGS_UPDATE_MULTILANDS_SPECIALLIST = "update_multilands_speciallist";
    public static final String SKIP_RELAUNCH_ACTIVITIES = "SKIP_RELAUNCH_ACTIVITIES";
    public static final int SKIP_RELAUNCH_ACTIVITIES_LOCAL_VERSION = 1;
    public static final String SUPPORT_MULTI_RESUME_BUT_NOT_SKIP_PAUSE = "SUPPORT_MULTI_RESUME_BUT_NOT_SKIP_PAUSE";
    public static final int SUPPORT_MULTI_RESUME_BUT_NOT_SKIP_PAUSE_LOCAL_VERSION = 1;
    public static final String SUPPORT_REMOVE_MULTILANDS_ASSOCIATION = "SUPPORT_REMOVE_MULTILANDS_ASSOCIATION";
    public static final int SUPPORT_REMOVE_MULTILANDS_ASSOCIATION_LOCAL_VERSION = 1;
    private static final String TAG = "VivoMultiLandsSpecialListManager";
    public static final String TRANSITION_ACTIVITIES = "TRANSITION_ACTIVITIES";
    public static final int TRANSITION_ACTIVITIES_LOCAL_VERSION = 1;
    private static VivoMultiLandsSpecialListManager sInstance;
    private Context mContext;
    private HashMap<String, VivoMultiLandsSpecialList> mLocalConfigs = new HashMap<>();
    private HashMap<String, VivoMultiLandsSpecialList> mOnlineConfigs = new HashMap<>();
    public static final HashSet<String> FREE_DRAG_WHITELIST_LOCAL = new HashSet<>(Arrays.asList("com.tencent.mobileqq", PivotConstant.PKG_WEIBO, "com.jingdong.app.mall", "com.ss.android.article.news", "tv.danmaku.bili", "com.sankuai.meituan", "com.baidu.searchbox", "com.tencent.qqmusic", "com.xingin.xhs", "com.xunmeng.pinduoduo", "com.alibaba.android.rimet", "com.chinamworld.main", "com.icbc", "com.tencent.androidqqmail", "com.zhihu.android", "com.huawei.health", "com.sie.mp", "com.sankuai.meituan.takeoutnew", "com.wuba", "com.MobileTicket", "com.sinovatech.unicom.ui", "com.ss.android.auto", "com.cainiao.wireless", "cn.xuexi.android", "com.achievo.vipshop", "com.shizhuang.duapp", "com.coolapk.market", "com.Qunar", "com.eastmoney.android.berlin", "com.baidu.searchbox.lite", "com.pingan.paces.ccms", "com.cmcc.cmvideo", "cn.soulapp.android", "com.duowan.mobile", "cn.cj.pe", "com.cs_credit_bank", "com.sina.news", "com.taobao.live", "cn.com.cmbc.newmbank", "cn.com.weilaihui3", "com.xiachufang", "com.tencent.portfolio", "com.vmall.client", "com.zhaopin.social", "io.dushu.fandengreader", "com.chaozh.iReader.dj", "com.luojilab.player", "com.dongqiudi.news", "com.jdd.motorfans", "com.babycloud.hanju", "com.ruanmei.ithome", "com.dangdang.buy2", "com.kwai.videoeditor", "com.android.dazhihui", "com.dj.sevenRead", "com.hxb.mobile.client", "com.ssports.mobile.video", "tv.acfundanmaku.video", "com.chaoxing.mobile", "cn.youth.news", "com.wondertek.miguaikan", "com.wifi.reader", "net.huanci.hsj", "com.tencent.edu", "com.huajiao", "com.jm.android.jumei", "com.duitang.main", "com.fanli.android.apps", "com.oppo.store", "com.haodf.android", "com.mubu.app", "com.jiuyan.infashion", "com.tencent.wehear", "com.sina.mail.free", "com.liveyap.timehut", "com.qidian.QDReader", "com.wifi.reader.free", "com.esbook.reader", "cn.eeo.classin", "com.cdel.accmobile", "com.showself.ui", "com.shark.crazyword", "com.tencent.mm", "com.baidu.searchbox.tomas", "com.ss.android.article.search"));
    public static final HashSet<String> DRAG_BLACKLIST_LOCAL = new HashSet<>(Arrays.asList("com.ss.android.auto", "com.oppo.store", "com.cs_credit_bank", "com.zlketang.mm", "com.dangdang.buy2", "com.duitang.main", "com.huawei.health", "com.dongqiudi.news", "com.peopledailychina.activity", "com.tencent.news", "com.tencent.gamehelper.smoba", "com.zhaopin.social", "com.taptap", "com.sankuai.meituan", "com.wuba", "com.tencent.qt.qtl", "com.tencent.qqgame", PivotConstant.PKG_IQIYI, "com.fanli.android.apps"));
    public static final HashSet<String> SUPPORT_REMOVE_MULTILANDS_ASSOCIATION_LOCAL = new HashSet<>(Arrays.asList(PivotConstant.PKG_TAOBAO, "com.jingdong.app.mall", "com.achievo.vipshop", "com.xunmeng.pinduoduo", "com.tmall.wireless", "com.taobao.idlefish", "com.ss.android.article.news", "com.xingin.xhs", "cn.TuHu.android", "com.wudaokou.hippo", "com.hupu.shihuo", "cn.yonghui.hyd", "com.baidu.searchbox"));
    public static final HashSet<String> DRAG_FULL_LIST_LOCAL = new HashSet<>(Arrays.asList("com.ss.android.article.news", "com.zhihu.android", "com.tencent.androidqqmail", "com.baidu.searchbox.lite", "com.xingin.xhs", "cn.xuexi.android", "com.coolapk.market", "com.eastmoney.android.berlin", "com.baidu.searchbox", "com.duowan.mobile", "com.sina.news", "com.ruanmei.ithome", "com.hxb.mobile.client", "com.mubu.app", "com.sina.mail.free", "com.shark.crazyword", PivotConstant.PKG_WEIBO, "com.chaoxing.mobile", "com.tencent.wehear", "com.qidian.QDReader", "com.esbook.reader", "com.baidu.searchbox.tomas", "com.ss.android.article.search"));
    public static final HashSet<String> TRANSITION_ACTIVITIES_LOCAL = new HashSet<>(Arrays.asList("com.ganji.android.openapi.OpenApiActivity", "com.taobao.android.shop.activity.ShopUrlRouterActivity", "com.tmall.wireless.common.navigator.TMEmptyActivity", "com.sina.news.module.base.permission.PermissionActivity", "com.sina.news.components.permission.PermissionActivity", "com.baidu.homework.activity.init.InitActivity", "com.tencent.mm.plugin.appbrand.launching.AppBrandLaunchProxyUI", "com.tencent.map.QuickUriActivity", "com.cliff.ui.splash.GuideActivity", "huawei.w3.ui.guide.WeGuideActivity", "com.huawei.it.w3m.login.cloud.AuthPhoneActivity", "com.qiyi.video.qigsaw.shortvideo.ShortVideoInstaller", "com.sina.weibo.story.gallery.feed.StoryFeedCommentsActivity2", "com.sina.weibo/.account.VisitorSignUpActivity", "com.taobao.taopai.business.workflow.WorkflowLauncherActivity", "com.bytedance.ugc.ugc.thumb.view.ThumbPreviewActivity", "com.tencent.mobileqq.activity.photo.SendPhotoActivity", "com.ali.user.mobile.login.ui.UserLoginActivity", "com.tencent.videolite.android.ui.GuidePageActivity", "com.sina.weibo.video.recommend.DispatchActivity", "com.yanzhenjie.permission.PermissionActivity", "com.taobao.message.activity.WangxinActivity", "com.kmxs.reader.org.geometerplus.android.fbreader.ReaderPlaceHolder"));
    public static final HashSet<String> FORBID_MULTI_RESUME_LOCAL = new HashSet<>(Arrays.asList("com.wudaokou.hippo", "com.taobao.idlefish", "com.xunmeng.pinduoduo", "com.baidu.searchbox.lite", PivotConstant.PKG_TAOBAO, "com.tvbc.maiduidui", "com.tencent.wehear", "flipboard.cn", "cn.TuHu.android", "com.xingin.xhs", "com.douban.frodo", "com.hengye.share", "com.ss.android.article.lite", "com.ss.android.auto"));
    public static final HashSet<String> SUPPORT_MULTI_RESUME_BUT_NOT_SKIP_PAUSE_LOCAL = new HashSet<>(Arrays.asList("com.achievo.vipshop"));
    public static final HashSet<String> NOT_ROTATE_LIST_LOCAL = new HashSet<>(Arrays.asList("com.tencent.qgame", "tv.acfundanmaku.video", "com.kingpoint.gmcchh", "com.baidu.searchbox.lite", "com.jdd.motorfans", "com.jm.android.jumei", "com.sfacg", "com.duitang.main", "com.taobao.litetao", "com.suning.mobile.ebuy", "cn.yonghui.hyd", "com.wudaokou.hippo", "com.hupu.shihuo"));
    public static final HashSet<String> NOT_RELAUNCH_ACTIVITIES_FOR_FOLD_LOCAL = new HashSet<>(Arrays.asList("com.alibaba.lightapp.runtime.activity.CommonWebViewActivity", "com.etao.feimagesearch.capture.CaptureActivity", "com.jdd.motorfans.modules.detail.DetailActivity2", "com.tiantianaituse.activity.Index", "com.tmall.wireless.maintab.module.TMMainTabActivity", "tv.danmaku.bili.MainActivityV2", "com.ss.android.newmedia.activity.browser.BrowserActivity", "com.tencent.mm.plugin.textstatus.ui.TextStatusEditActivity", "com.qidian.QDReader.ui.activity.MainGroupActivity"));
    public static final HashSet<String> DEFAULT_FULLSCREEN_ACTIVITIES_LOCAL = new HashSet<>(Arrays.asList("com.android.packageinstaller.PackageInstallerActivity", "com.tencent.mm.plugin.finder.ui.FinderHomeAffinityUI", "com.tencent.mm.plugin.game.ui.GameCenterUI", "com.tencent.mobileqq.activity.GesturePWDUnlockActivity", "com.glodon.drawingexplorer.MainActivity", "com.tencent.wework.common.web.JsWebActivity", "com.tencent.wework.ilink.IlinkLiveJsWebActivity"));
    public static final HashSet<String> ENTER_EXIT_ML_NO_RELAUNCH_PKGS_LOCAL = new HashSet<>(Arrays.asList("tv.danmaku.bili", "com.dongqiudi.news"));
    public static final HashSet<String> SKIP_RELAUNCH_ACTIVITIES_LOCAL = new HashSet<>(Arrays.asList("com.tencent.mobileqq/com.tencent.open.agent.QuickLoginAuthorityActivity", "com.airbnb.android/.feat.homescreen.HomeActivity"));
    public static final HashSet<String> ACTIVITY_EMBEDDING_WHITELIST_LOCAL = new HashSet<>(Arrays.asList("com.ss.android.lark"));
    public static final HashSet<String> ACTIVITY_EMBEDDING_BLACKLIST_LOCAL = new HashSet<>(Arrays.asList("com.tencent.mm", "com.tencent.wework", PivotConstant.PKG_WEIBO));

    private VivoMultiLandsSpecialListManager(Context context) {
        this.mContext = context;
        sInstance = this;
        VSlog.d(TAG, " :init");
        initLocalList(FREE_DRAG_WHITELIST, 1, FREE_DRAG_WHITELIST_LOCAL);
        initLocalList(DRAG_BLACKLIST, 1, DRAG_BLACKLIST_LOCAL);
        initLocalList(SUPPORT_REMOVE_MULTILANDS_ASSOCIATION, 1, SUPPORT_REMOVE_MULTILANDS_ASSOCIATION_LOCAL);
        initLocalList(DRAG_FULL_LIST, 1, DRAG_FULL_LIST_LOCAL);
        initLocalList(TRANSITION_ACTIVITIES, 1, TRANSITION_ACTIVITIES_LOCAL);
        initLocalList(FORBID_MULTI_RESUME, 1, FORBID_MULTI_RESUME_LOCAL);
        initLocalList(SUPPORT_MULTI_RESUME_BUT_NOT_SKIP_PAUSE, 1, SUPPORT_MULTI_RESUME_BUT_NOT_SKIP_PAUSE_LOCAL);
        initLocalList(NOT_ROTATE_LIST, 1, NOT_ROTATE_LIST_LOCAL);
        initLocalList(NOT_RELAUNCH_ACTIVITIES_FOR_FOLD, 1, NOT_RELAUNCH_ACTIVITIES_FOR_FOLD_LOCAL);
        initLocalList(DEFAULT_FULLSCREEN_ACTIVITIES, 2, DEFAULT_FULLSCREEN_ACTIVITIES_LOCAL);
        initLocalList(ENTER_EXIT_ML_NO_RELAUNCH_PKGS, 1, ENTER_EXIT_ML_NO_RELAUNCH_PKGS_LOCAL);
        initLocalList(SKIP_RELAUNCH_ACTIVITIES, 1, SKIP_RELAUNCH_ACTIVITIES_LOCAL);
        initLocalList(ACTIVITY_EMBEDDING_WHITELIST, 1, ACTIVITY_EMBEDDING_WHITELIST_LOCAL);
        initLocalList(ACTIVITY_EMBEDDING_BLACKLIST, 1, ACTIVITY_EMBEDDING_BLACKLIST_LOCAL);
        initLocalList(ACTIVITY_EMBEDDING_ALLOW_READ_PROPERTY_LIST, 1, ACTIVITY_EMBEDDING_ALLOW_READ_PROPERTY_LIST_LOCAL);
        initLocalList(AE_FREE_DRAG_WHITELIST, 1, AE_FREE_DRAG_WHITELIST_LOCAL);
        initLocalList(PAD_MODE_FREE_DRAG_WHITELIST, 1, PAD_MODE_FREE_DRAG_WHITELIST_LOCAL);
        initLocalList(PAD_MODE_DRAG_FULL_LIST, 1, PAD_MODE_DRAG_FULL_LIST_LOCAL);
        this.mOnlineConfigs.clear();
        Settings.Global.putInt(context.getContentResolver(), SETTINGS_UPDATE_MULTILANDS_SPECIALLIST, 0);
    }

    public static VivoMultiLandsSpecialListManager getInstance(Context context) {
        if (sInstance == null) {
            synchronized (VivoMultiLandsSpecialListManager.class) {
                if (sInstance == null) {
                    sInstance = new VivoMultiLandsSpecialListManager(context);
                }
            }
        }
        return sInstance;
    }

    private void initLocalList(String configType, int version, HashSet<String> packageList) {
        if (configType == null || packageList == null) {
            return;
        }
        VSlog.d(TAG, "initLocalList, configType=" + configType + ", version=" + version);
        this.mLocalConfigs.put(configType, new VivoMultiLandsSpecialList(configType, version, packageList));
    }

    public boolean isInConfig(String key, String packageName) {
        if (!this.mOnlineConfigs.containsKey(key)) {
            if (!this.mLocalConfigs.containsKey(key)) {
                return false;
            }
            return this.mLocalConfigs.get(key).contains(packageName);
        }
        if (!this.mLocalConfigs.containsKey(key)) {
            return this.mOnlineConfigs.get(key).contains(packageName);
        }
        VivoMultiLandsSpecialList localList = this.mLocalConfigs.get(key);
        VivoMultiLandsSpecialList onlineList = this.mOnlineConfigs.get(key);
        return onlineList.compareTo(localList) > 0 ? onlineList.contains(packageName) : localList.contains(packageName);
    }

    public void updateVivoMultiLandsOnlineConfig(Bundle data) throws NumberFormatException {
        if (data == null) {
            return;
        }
        try {
            this.mOnlineConfigs.clear();
            Serializable serializable = data.getSerializable(KEY_PACKAGE_LIST);
            if (serializable != null && (serializable instanceof ArrayList)) {
                ArrayList<ArrayList<String>> onlineConfigs = (ArrayList) serializable;
                Iterator<ArrayList<String>> it = onlineConfigs.iterator();
                while (it.hasNext()) {
                    ArrayList<String> stringArrayList = it.next();
                    if (stringArrayList.size() >= 2) {
                        String configType = stringArrayList.get(0);
                        int version = 0;
                        if (stringArrayList.get(1).matches("-?\\d+")) {
                            version = Integer.parseInt(stringArrayList.get(1));
                        }
                        HashSet<String> config = new HashSet<>();
                        for (int i = 2; i < stringArrayList.size(); i++) {
                            config.add(stringArrayList.get(i));
                        }
                        VSlog.d(TAG, "updateOnlineConfig: configType=" + configType + ", version=" + version + ", config=" + config);
                        this.mOnlineConfigs.put(configType, new VivoMultiLandsSpecialList(configType, version, config));
                    }
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "updateVivoMultiLandsOnlineConfig failed: Exception=" + e);
        }
    }

    class VivoMultiLandsSpecialList implements Comparable<VivoMultiLandsSpecialList> {
        public final HashSet<String> mConfig;
        public String mConfigType;
        public int mVersion;

        VivoMultiLandsSpecialList(String configType, int version, HashSet<String> config) {
            this.mVersion = 0;
            this.mConfigType = configType;
            this.mVersion = version;
            this.mConfig = config;
        }

        @Override // java.lang.Comparable
        public int compareTo(VivoMultiLandsSpecialList other) {
            return Integer.compare(this.mVersion, other.mVersion);
        }

        public boolean contains(String pkg) {
            if (pkg == null || this.mConfig == null) {
                return false;
            }
            return this.mConfig.contains(pkg);
        }

        public String toString() {
            return "mConfigType=" + this.mConfigType + ", mVersion=" + this.mVersion + ", config=" + this.mConfig;
        }
    }

    static {
        ACTIVITY_EMBEDDING_ALLOW_READ_PROPERTY_LIST_LOCAL = new HashSet<>(Arrays.asList(VivoMwUtils.IS_FOLD_SCREEN_DEVICE ? "com.alibaba.android.rimet" : "null"));
        AE_FREE_DRAG_WHITELIST_LOCAL = new HashSet<>(Arrays.asList("com.alibaba.android.rimet", "com.ss.android.lark"));
        PAD_MODE_FREE_DRAG_WHITELIST_LOCAL = new HashSet<>(Arrays.asList("com.tencent.mobileqq", PivotConstant.PKG_WEIBO, "com.jingdong.app.mall", "com.ss.android.article.news", "tv.danmaku.bili", "com.sankuai.meituan", "com.baidu.searchbox", "com.tencent.qqmusic", "com.xingin.xhs", "com.xunmeng.pinduoduo", "com.alibaba.android.rimet", "com.chinamworld.main", "com.icbc", "com.tencent.androidqqmail", "com.zhihu.android", "com.huawei.health", "com.sie.mp", "com.sankuai.meituan.takeoutnew", "com.wuba", "com.MobileTicket", "com.sinovatech.unicom.ui", "com.ss.android.auto", "com.cainiao.wireless", "cn.xuexi.android", "com.achievo.vipshop", "com.shizhuang.duapp", "com.coolapk.market", "com.Qunar", "com.eastmoney.android.berlin", "com.baidu.searchbox.lite", "com.pingan.paces.ccms", "com.cmcc.cmvideo", "cn.soulapp.android", "com.duowan.mobile", "cn.cj.pe", "com.cs_credit_bank", "com.sina.news", "com.taobao.live", "cn.com.cmbc.newmbank", "cn.com.weilaihui3", "com.xiachufang", "com.tencent.portfolio", "com.vmall.client", "com.zhaopin.social", "io.dushu.fandengreader", "com.chaozh.iReader.dj", "com.luojilab.player", "com.dongqiudi.news", "com.jdd.motorfans", "com.babycloud.hanju", "com.ruanmei.ithome", "com.dangdang.buy2", "com.kwai.videoeditor", "com.android.dazhihui", "com.dj.sevenRead", "com.hxb.mobile.client", "com.ssports.mobile.video", "tv.acfundanmaku.video", "com.chaoxing.mobile", "cn.youth.news", "com.wondertek.miguaikan", "com.wifi.reader", "net.huanci.hsj", "com.tencent.edu", "com.huajiao", "com.jm.android.jumei", "com.duitang.main", "com.fanli.android.apps", "com.oppo.store", "com.haodf.android", "com.mubu.app", "com.jiuyan.infashion", "com.tencent.wehear", "com.sina.mail.free", "com.liveyap.timehut", "com.qidian.QDReader", "com.wifi.reader.free", "com.esbook.reader", "cn.eeo.classin", "com.cdel.accmobile", "com.showself.ui", "com.shark.crazyword", "com.tencent.mm", "com.baidu.searchbox.tomas", "com.ss.android.article.search", "com.cnki.android.cnkimobile", "com.allhistory.dls.marble", "com.uxin.kilaaudio", "com.ushaqi.zhuishushenqi.adfree"));
        PAD_MODE_DRAG_FULL_LIST_LOCAL = new HashSet<>(Arrays.asList("com.ss.android.article.news", "com.zhihu.android", "com.tencent.androidqqmail", "com.baidu.searchbox.lite", "com.xingin.xhs", "cn.xuexi.android", "com.coolapk.market", "com.eastmoney.android.berlin", "com.baidu.searchbox", "com.duowan.mobile", "com.sina.news", "com.ruanmei.ithome", "com.hxb.mobile.client", "com.mubu.app", "com.sina.mail.free", "com.shark.crazyword", PivotConstant.PKG_WEIBO, "com.chaoxing.mobile", "com.tencent.wehear", "com.qidian.QDReader", "com.esbook.reader", "com.baidu.searchbox.tomas", "com.ss.android.article.search", "com.kmxs.reader", "com.qq.reader", "com.cubic.autohome", "com.baidu.baidutranslate", "com.yiche.autoeasy", "com.anjuke.android.app", "com.netease.mail", "com.duoduo.child.story", "com.cnki.android.cnkimobile", "com.netease.mobimail", "com.hupu.games", "com.allhistory.dls.marble", "com.uxin.kilaaudio", "com.ushaqi.zhuishushenqi.adfree"));
    }
}
