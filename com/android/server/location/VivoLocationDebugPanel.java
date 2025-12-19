package com.android.server.location;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Message;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.TextView;
import com.vivo.common.utils.VLog;
import com.vivo.server.pem.usage.URMessenger;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;

/* loaded from: classes.dex */
public class VivoLocationDebugPanel {
    private static final int MAX_VCODE_CACHED_NUM = 10;
    private static final String TAG = "VivoLocationDebugPanel";
    private BroadcastReceiver mVivoBroadcastReceiver;
    private IntentFilter mVivoIntentFilter;
    public static boolean DBG = false;
    private static VivoLocationDebugPanel sInstance = null;
    private Context mContext = null;
    private View mDebugPanelView = null;
    private TextView mTextView = null;
    private TextView mTitleTextView = null;
    private WindowManager mWindowManager = null;
    private WindowManager.LayoutParams layoutParams = null;
    private ArrayList<DebugStringCallback> mCallbacks = new ArrayList<>();
    private ArrayList<String> mKeys = new ArrayList<>();
    private int mCurrentPage = 0;
    private ArrayList<String> mDebugStringList = new ArrayList<>();
    private boolean mDebugPanelSwitch = false;
    private ArrayList<String> mVCodeIds = new ArrayList<>();
    private ArrayList<HashMap<String, String>> mVCodeParams = new ArrayList<>();
    private int mVCodeCounts = 0;
    private SimpleDateFormat dateformat = new SimpleDateFormat("MM-dd HH:mm:ss");
    private Object mLock = new Object();
    private Handler mHandler = new Handler(VivoLocThread.getInstance().getDebugPanelLooper()) { // from class: com.android.server.location.VivoLocationDebugPanel.1
        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 0:
                    try {
                        if (VivoLocationDebugPanel.this.mDebugPanelSwitch) {
                            VivoLocationDebugPanel.this.mHandler.removeCallbacks(VivoLocationDebugPanel.this.mDRProfilingInfo);
                            VivoLocationDebugPanel.this.hideDebugPanel();
                            VivoLocationDebugPanel.this.mDebugPanelSwitch = false;
                            break;
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                    break;
                case 1:
                    try {
                        if (!VivoLocationDebugPanel.this.mDebugPanelSwitch) {
                            VivoLocationDebugPanel.this.mHandler.removeCallbacks(VivoLocationDebugPanel.this.mDRProfilingInfo);
                            VivoLocationDebugPanel.this.mHandler.postDelayed(VivoLocationDebugPanel.this.mDRProfilingInfo, 1000L);
                            VivoLocationDebugPanel.this.showDebugPanel();
                            VivoLocationDebugPanel.this.mDebugPanelSwitch = true;
                            break;
                        }
                    } catch (Exception ex2) {
                        ex2.printStackTrace();
                        return;
                    }
                    break;
            }
        }
    };
    public final Runnable mDRProfilingInfo = new Runnable() { // from class: com.android.server.location.VivoLocationDebugPanel.4
        @Override // java.lang.Runnable
        public void run() {
            if (VivoLocationDebugPanel.DBG) {
                VLog.d(VivoLocationDebugPanel.TAG, "update panel.");
            }
            System.currentTimeMillis();
            VivoLocationDebugPanel.this.mTextView.setTextColor(-1);
            VivoLocationDebugPanel.this.mTextView.setText(VivoLocationDebugPanel.this.getDebugString());
            VivoLocationDebugPanel.this.mTitleTextView.setTextColor(URMessenger.MSG_MAIN_MASK);
            VivoLocationDebugPanel.this.mTitleTextView.setTextSize(15.0f);
            VivoLocationDebugPanel.this.mTitleTextView.setText(VivoLocationDebugPanel.this.getTitleString());
            VivoLocationDebugPanel.this.mHandler.postDelayed(VivoLocationDebugPanel.this.mDRProfilingInfo, 1000L);
        }
    };

    public interface DebugStringCallback {
        String getDebugString();
    }

    public static synchronized VivoLocationDebugPanel getInstance() {
        if (sInstance == null) {
            sInstance = new VivoLocationDebugPanel();
        }
        return sInstance;
    }

    private VivoLocationDebugPanel() {
        this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.location.VivoLocationDebugPanel.2
            @Override // java.lang.Runnable
            public void run() {
                VivoLocationDebugPanel.this.mContext = VivoLocThread.getInstance().getLocationMainContext();
                if (SystemProperties.get("persist.sys.location.panel", "").equals("true")) {
                    VivoLocationDebugPanel.this.mHandler.sendEmptyMessage(1);
                }
                VivoLocationDebugPanel.this.setupDebugReceiver();
            }
        }, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        addDebugStringCallback("埋点触发", new DebugStringCallback() { // from class: com.android.server.location.VivoLocationDebugPanel$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocationDebugPanel.DebugStringCallback
            public final String getDebugString() {
                return this.f$0.getVCodeString();
            }
        });
    }

    public void addDebugStringCallback(String key, DebugStringCallback callback) {
        if (key == null || callback == null) {
            VLog.d(TAG, "arg null, fail addDebugStringCallback.");
        }
        this.mCallbacks.add(callback);
        this.mKeys.add(key);
    }

    public void reportVCode(String id, HashMap<String, String> params) {
        synchronized (this.mLock) {
            if (this.mVCodeIds.size() >= 10) {
                this.mVCodeIds.remove(0);
            }
            this.mVCodeIds.add(id);
            if (this.mVCodeParams.size() >= 10) {
                this.mVCodeParams.remove(0);
            }
            HashMap<String, String> paramsCopy = (HashMap) params.clone();
            paramsCopy.put("vcodeTime", String.valueOf(System.currentTimeMillis()));
            this.mVCodeParams.add(paramsCopy);
            this.mVCodeCounts++;
        }
    }

    public String getVCodeString() {
        StringBuffer sbuf = new StringBuffer();
        synchronized (this.mLock) {
            for (int i = 0; i < this.mVCodeIds.size(); i++) {
                sbuf.append(this.dateformat.format(Long.valueOf(this.mVCodeParams.get(i).get("vcodeTime")))).append(" ").append(this.mVCodeIds.get(i)).append("\n");
                VLog.d(TAG, "VCode:" + this.mVCodeIds.get(i) + " " + this.mVCodeParams.get(i));
            }
        }
        return sbuf.toString();
    }

    public void showDebugPanel() {
        if (DBG) {
            VLog.d(TAG, "showDebugPanel:" + Thread.currentThread().getStackTrace()[2].getMethodName());
        }
        LayoutInflater adbInflater = LayoutInflater.from(this.mContext);
        this.mDebugPanelView = adbInflater.inflate(50528538, (ViewGroup) null);
        if (DBG) {
            VLog.d(TAG, "showDebugPanel mDebugPanelView " + this.mDebugPanelView);
        }
        if (this.mDebugPanelView != null) {
            this.mTextView = (TextView) this.mDebugPanelView.findViewById(51183661);
            this.mTitleTextView = (TextView) this.mDebugPanelView.findViewById(51183768);
            this.mTextView.setTextColor(-1);
            String debugString = getDebugString();
            this.mTextView.setText(debugString);
            this.mTitleTextView.setTextColor(URMessenger.MSG_MAIN_MASK);
            this.mTitleTextView.setTextSize(15.0f);
            String title = getTitleString();
            this.mTitleTextView.setText(title);
            if (DBG) {
                VLog.d(TAG, "showDebugPanel title: " + title + " string:" + debugString);
            }
            this.layoutParams = new WindowManager.LayoutParams();
            this.layoutParams.type = VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE;
            this.layoutParams.flags = 8;
            this.layoutParams.width = -2;
            this.layoutParams.height = -2;
            this.layoutParams.alpha = 0.5f;
            this.mWindowManager = (WindowManager) this.mContext.getSystemService("window");
            this.mWindowManager.addView(this.mDebugPanelView, this.layoutParams);
            if (this.mDebugPanelView != null) {
                this.mDebugPanelView.setOnTouchListener(new View.OnTouchListener() { // from class: com.android.server.location.VivoLocationDebugPanel.3
                    private float lastX;
                    private float lastY;
                    private float nowX;
                    private float nowY;
                    private float tranX;
                    private float tranY;
                    private int count = 0;
                    private long firClick = 0;
                    private long secClick = 0;
                    private final int interval = 1000;

                    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
                    @Override // android.view.View.OnTouchListener
                    public boolean onTouch(View view, MotionEvent motionEvent) {
                        switch (motionEvent.getAction()) {
                            case 0:
                                this.lastX = motionEvent.getRawX();
                                this.lastY = motionEvent.getRawY();
                                this.count++;
                                if (1 == this.count) {
                                    this.firClick = System.currentTimeMillis();
                                } else if (2 == this.count) {
                                    this.secClick = System.currentTimeMillis();
                                    if (this.secClick - this.firClick < 1000) {
                                        VivoLocationDebugPanel.this.mCurrentPage++;
                                        this.count = 0;
                                        this.firClick = 0L;
                                    } else {
                                        this.firClick = this.secClick;
                                        this.count = 1;
                                    }
                                    this.secClick = 0L;
                                }
                                return false;
                            case 1:
                            default:
                                return false;
                            case 2:
                                this.nowX = motionEvent.getRawX();
                                this.nowY = motionEvent.getRawY();
                                this.tranX = this.nowX - this.lastX;
                                this.tranY = this.nowY - this.lastY;
                                VivoLocationDebugPanel.this.layoutParams.x = (int) (r0.x + this.tranX);
                                VivoLocationDebugPanel.this.layoutParams.y = (int) (r0.y + this.tranY);
                                VivoLocationDebugPanel.this.mWindowManager.updateViewLayout(VivoLocationDebugPanel.this.mDebugPanelView, VivoLocationDebugPanel.this.layoutParams);
                                this.lastX = this.nowX;
                                this.lastY = this.nowY;
                                return false;
                        }
                    }
                });
            }
        }
    }

    public void hideDebugPanel() {
        try {
            if (DBG) {
                VLog.d(TAG, "hideDebugPanel:" + Thread.currentThread().getStackTrace()[2].getMethodName());
            }
            if (DBG) {
                VLog.d(TAG, "hideDebugPanel mDebugPanelView " + this.mDebugPanelView);
            }
            if (this.mWindowManager != null && this.mDebugPanelView != null) {
                this.mWindowManager.removeView(this.mDebugPanelView);
                this.mDebugPanelView = null;
            }
            this.mTextView = null;
            this.mTitleTextView = null;
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getDebugString() {
        this.mDebugStringList.clear();
        Iterator<DebugStringCallback> it = this.mCallbacks.iterator();
        while (it.hasNext()) {
            DebugStringCallback callback = it.next();
            this.mDebugStringList.add(callback.getDebugString());
        }
        if (this.mDebugStringList.size() == 0) {
            return "have no debug string for panel.";
        }
        return this.mDebugStringList.get(this.mCurrentPage % this.mDebugStringList.size());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getTitleString() {
        if (this.mKeys.size() == 0) {
            return "null";
        }
        return this.mKeys.get(this.mCurrentPage % this.mKeys.size());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setupDebugReceiver() {
        this.mVivoBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.location.VivoLocationDebugPanel.5
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                try {
                    String action = intent.getAction();
                    if (action.equals("vivo.intent.action.LOCATION_DEBUG_PANEL")) {
                        VivoLocationDebugPanel.this.mCurrentPage = intent.getIntExtra("page", 0);
                        boolean enabled = intent.getBooleanExtra("show_panel", false);
                        if (enabled) {
                            SystemProperties.set("persist.sys.location.panel", "true");
                            VivoLocationDebugPanel.this.mHandler.sendEmptyMessage(1);
                            VivoLocationDebugPanel.DBG = true;
                        } else {
                            SystemProperties.set("persist.sys.location.panel", "false");
                            VivoLocationDebugPanel.this.mHandler.sendEmptyMessage(0);
                        }
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        };
        this.mHandler.post(new Runnable() { // from class: com.android.server.location.VivoLocationDebugPanel.6
            @Override // java.lang.Runnable
            public void run() {
                VivoLocationDebugPanel.this.mVivoIntentFilter = new IntentFilter();
                VivoLocationDebugPanel.this.mVivoIntentFilter.addAction("vivo.intent.action.LOCATION_DEBUG_PANEL");
                if (VivoLocationDebugPanel.this.mContext != null) {
                    VivoLocationDebugPanel.this.mContext.registerReceiverAsUser(VivoLocationDebugPanel.this.mVivoBroadcastReceiver, UserHandle.ALL, VivoLocationDebugPanel.this.mVivoIntentFilter, null, VivoLocationDebugPanel.this.mHandler, 2);
                }
            }
        });
    }
}
