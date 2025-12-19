package com.android.server.am.firewall;

import android.app.ActivityOptions;
import android.content.Context;
import android.content.IIntentSender;
import android.content.Intent;
import android.content.IntentSender;
import android.content.pm.ActivityInfo;
import android.net.Uri;
import android.os.Bundle;
import android.os.IBinder;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.FtFeature;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.UnsupportedEncodingException;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.net.URLDecoder;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.AlgorithmParameterSpec;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoJumpPromptController {
    public static final String APP_FILTER_PROMPT_ACTION = "com.vivo.appfilter.ACTION_APP_JUMP_PROMPT";
    public static final String APP_JUMP_AD_TOKEN_KEY = "app_jump_ad_token";
    public static final int APP_JUMP_BLACK_POLICY = 2;
    public static final int APP_JUMP_WHITE_POLICY = 1;
    public static final String DEEPLINK_PARAM_BUSINESS_KEY = "businessKey";
    public static final String DEEPLINK_PARAM_DEVICE_ID = "deviceId";
    public static final String DEEPLINK_PARAM_FLAG = "flag";
    public static final String DEEPLINK_PARAM_TIMESTAMP = "timestamp";
    public static final String DEEPLINK_PARAM_VALIDITY = "validity";
    public static final String DEEPLINK_SIGNATURE_VERIFICATION_KEY = "A7F3B8C9D2";
    private static final int IV_LENGTH = 12;
    private static final String TAG = "VivoFirewallJPController";
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();
    private Context mContext;
    private VivoIqooSecureConnector mIqooSecureConnector;
    private VivoFirewall mVivoFirewall;
    private VivoWidgetAppController mWidgetAppController;
    private int mAppJumpPromptClientStatus = -1;
    private int mConfigFeatureAppJumpPromptPolicy = -1;
    private String mLastJumpPkgs = "";
    private boolean mIsHighEndDevice = false;

    @Retention(RetentionPolicy.SOURCE)
    public @interface DeepLinkCheckStatus {
        public static final String DP_DECRYPTION_FAILED = "1";
        public static final String DP_VERIFICATION_FAILED = "3";
        public static final String DP_VERIFICATION_SUCCESSFUL = "2";
        public static final String REASON_CERT_ERROR = "11";
        public static final String REASON_DEVICE_ID_ERROR = "21";
        public static final String REASON_NO_CERT = "10";
        public static final String REASON_TIME_OUT = "20";
    }

    public VivoJumpPromptController(Context context, VivoFirewall vivoFirewall) {
        this.mContext = context;
        this.mVivoFirewall = vivoFirewall;
        this.mIqooSecureConnector = vivoFirewall.getAppBringupController().mIqooSecureConnector;
        this.mWidgetAppController = vivoFirewall.getWidgetAppController();
    }

    public void start() {
        this.mIsHighEndDevice = VivoFirewallUtils.isHighEndDevice();
        this.mConfigFeatureAppJumpPromptPolicy = Integer.parseInt(FtFeature.getFeatureAttribute("vivo.software.appjumpprompt", "jump_policy", "-1"));
    }

    /* JADX WARN: Removed duplicated region for block: B:90:0x022e A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:91:0x0230 A[ORIG_RETURN, RETURN] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int appStartJumpCheck(android.content.pm.ApplicationInfo r17, android.content.Intent r18, java.lang.String r19, java.lang.String r20, android.content.pm.ActivityInfo r21, int r22, int r23, int r24) {
        /*
            Method dump skipped, instructions count: 563
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.firewall.VivoJumpPromptController.appStartJumpCheck(android.content.pm.ApplicationInfo, android.content.Intent, java.lang.String, java.lang.String, android.content.pm.ActivityInfo, int, int, int):int");
    }

    private boolean jumpDeepLinkCheck(Intent intent, String callingPackage, String calledPackage) throws BadPaddingException, NoSuchPaddingException, IllegalBlockSizeException, NoSuchAlgorithmException, InvalidKeyException, InvalidAlgorithmParameterException {
        if (!this.mIqooSecureConnector.getJumpDeepLinkControlSwitch()) {
            log("jumpDeepLinkControlSwitch is closed");
            return false;
        }
        Uri originalUri = intent.getData();
        if (originalUri == null) {
            log("jumpDeepLinkCheck intent originalUri is null");
            return false;
        }
        String cipherText = originalUri.getQueryParameter(DEEPLINK_SIGNATURE_VERIFICATION_KEY);
        if (TextUtils.isEmpty(cipherText)) {
            log("jumpDeepLinkCheck cipherText is null");
            return false;
        }
        String deepLinkdecryptText = deepLinkdecrypt(this.mIqooSecureConnector.getJumpPromptUnencryptedKey(), cipherText, callingPackage, calledPackage);
        if (TextUtils.isEmpty(deepLinkdecryptText)) {
            log("jumpDeepLinkCheck deepLinkdecryptText is null");
            return false;
        }
        try {
            Map<String, String> decryptParamsMap = extractQueryParams(deepLinkdecryptText);
            Uri targetUri = buildTargetUri(originalUri, deepLinkdecryptText);
            String adToken = decryptParamsMap.get("ad_token");
            intent.putExtra(APP_JUMP_AD_TOKEN_KEY, TextUtils.isEmpty(adToken) ? "null" : adToken);
            intent.setData(targetUri);
            String adId = decryptParamsMap.get("ad_id");
            String adPosition = decryptParamsMap.get("ad_position");
            String timeStamp = decryptParamsMap.get(DEEPLINK_PARAM_TIMESTAMP);
            String validity = decryptParamsMap.get(DEEPLINK_PARAM_VALIDITY);
            if (!validateTimestamp(validity, timeStamp)) {
                try {
                    reportDeepLinkEvent("3", DeepLinkCheckStatus.REASON_TIME_OUT, timeStamp, callingPackage, calledPackage, adToken, adId, adPosition);
                    log("jumpDeepLinkCheck validateTimestamp failed");
                    return false;
                } catch (Exception e) {
                    e = e;
                }
            } else {
                String businessKey = decryptParamsMap.get(DEEPLINK_PARAM_BUSINESS_KEY);
                String deviceId = decryptParamsMap.get(DEEPLINK_PARAM_DEVICE_ID);
                try {
                    if (!validateHash(businessKey, deviceId, adToken, callingPackage, calledPackage)) {
                        reportDeepLinkEvent("3", DeepLinkCheckStatus.REASON_DEVICE_ID_ERROR, deviceId, callingPackage, calledPackage, adToken, adId, adPosition);
                        log("jumpDeepLinkCheck validateHash failed");
                        return false;
                    }
                    reportDeepLinkEvent("2", null, null, callingPackage, calledPackage, adToken, adId, adPosition);
                    log("jumpDeepLinkCheck deepLink validation passed");
                    return true;
                } catch (Exception e2) {
                    e = e2;
                }
            }
        } catch (Exception e3) {
            e = e3;
        }
        log("jumpDeepLinkCheck exception:" + e.getMessage());
        return false;
    }

    public boolean appJumpPromptClientSupport() {
        if (this.mAppJumpPromptClientStatus < 0) {
            try {
                Intent intent = new Intent(APP_FILTER_PROMPT_ACTION);
                intent.setPackage(VivoFirewall.APP_FILTER_PKG);
                this.mAppJumpPromptClientStatus = this.mContext.getPackageManager().queryIntentActivities(intent, 0).isEmpty() ? 0 : 1;
            } catch (Exception e) {
                log("appJumpPromptClientSupport e " + e);
            }
        }
        return this.mAppJumpPromptClientStatus == 1;
    }

    public void appStartJumpPrompt(IBinder token, int taskId, IIntentSender allowSender, IIntentSender denySender, String callingPackage, ActivityInfo calledInfo, int userId, int requestCode) {
        Intent intent = new Intent(APP_FILTER_PROMPT_ACTION);
        intent.setPackage(VivoFirewall.APP_FILTER_PKG);
        intent.addFlags(268435456);
        intent.putExtra("allowSender", new IntentSender(allowSender));
        if (denySender != null) {
            intent.putExtra("denySender", new IntentSender(denySender));
        }
        intent.putExtra("callingPackage", callingPackage);
        intent.putExtra("calledPackage", calledInfo.packageName);
        intent.putExtra("userId", userId);
        ActivityOptions options = new ActivityOptions(new Bundle());
        if (taskId > 0) {
            options.setLaunchTaskId(taskId);
        }
        log("appStartJumpPage callPkg:" + callingPackage + ", calledPkg:" + calledInfo.packageName + ", userId:" + userId + ", requestCode:" + requestCode + ", taskId:" + taskId + ", token:" + token);
        try {
            this.mContext.startActivityAsUser(intent, options.toBundle(), UserHandle.of(userId));
        } catch (Exception e) {
            log("appStartJumpPrompt e " + e);
        }
    }

    private int getCurrentJumpPolicy() {
        int policy = this.mIqooSecureConnector.getRemoteAppJumpPromptPolicy();
        if (policy == 2 || policy == 1) {
            return policy;
        }
        int policy2 = this.mConfigFeatureAppJumpPromptPolicy;
        if (policy2 == 2 || policy2 == 1) {
            return policy2;
        }
        return this.mIsHighEndDevice ? 1 : 2;
    }

    private static Uri buildTargetUri(Uri originalUri, String deepLinkdecryptText) {
        Uri.Builder builder = originalUri.buildUpon().clearQuery();
        for (String paramName : originalUri.getQueryParameterNames()) {
            if (!paramName.equals(DEEPLINK_SIGNATURE_VERIFICATION_KEY)) {
                builder.appendQueryParameter(paramName, originalUri.getQueryParameter(paramName));
            }
        }
        int flagIndex = deepLinkdecryptText.indexOf("&flag=rm");
        if (flagIndex != -1) {
            deepLinkdecryptText = deepLinkdecryptText.substring(0, flagIndex);
        }
        return Uri.parse(builder.toString() + deepLinkdecryptText);
    }

    private static Map<String, String> extractQueryParams(String query) throws UnsupportedEncodingException {
        Map<String, String> paramsMap = new HashMap<>();
        String decodedQuery = URLDecoder.decode(query, "UTF-8");
        String[] params = decodedQuery.split("&");
        for (String param : params) {
            String[] keyValue = param.split("=");
            if (keyValue.length == 2) {
                paramsMap.put(keyValue[0], keyValue[1]);
            }
        }
        return paramsMap;
    }

    private static Uri removeUriParams(Uri originalUri, Uri decryptUri) {
        Uri.Builder builder = originalUri.buildUpon().clearQuery();
        for (String paramName : originalUri.getQueryParameterNames()) {
            if (!paramName.equals(DEEPLINK_SIGNATURE_VERIFICATION_KEY)) {
                builder.appendQueryParameter(paramName, originalUri.getQueryParameter(paramName));
            }
        }
        String paramDecryptValue = decryptUri.getQueryParameter("pid");
        if (paramDecryptValue != null) {
            builder.appendQueryParameter("pid", paramDecryptValue);
        }
        return builder.build();
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:19:0x0046  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean validateHash(java.lang.String r8, java.lang.String r9, java.lang.String r10, java.lang.String r11, java.lang.String r12) {
        /*
            r7 = this;
            java.lang.String r0 = "\\|"
            java.lang.String[] r0 = r8.split(r0)
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            int r2 = r0.length
            r3 = 0
            r4 = r3
        Le:
            if (r4 >= r2) goto L64
            r5 = r0[r4]
            int r6 = r5.hashCode()
            switch(r6) {
                case -1059672868: goto L3b;
                case 3403373: goto L30;
                case 110541305: goto L25;
                case 808719334: goto L1a;
                default: goto L19;
            }
        L19:
            goto L46
        L1a:
            java.lang.String r6 = "sourceAppPkg"
            boolean r6 = r5.equals(r6)
            if (r6 == 0) goto L19
            r6 = 2
            goto L47
        L25:
            java.lang.String r6 = "token"
            boolean r6 = r5.equals(r6)
            if (r6 == 0) goto L19
            r6 = 1
            goto L47
        L30:
            java.lang.String r6 = "oaid"
            boolean r6 = r5.equals(r6)
            if (r6 == 0) goto L19
            r6 = r3
            goto L47
        L3b:
            java.lang.String r6 = "targetAppPkg"
            boolean r6 = r5.equals(r6)
            if (r6 == 0) goto L19
            r6 = 3
            goto L47
        L46:
            r6 = -1
        L47:
            switch(r6) {
                case 0: goto L57;
                case 1: goto L53;
                case 2: goto L4f;
                case 3: goto L4b;
                default: goto L4a;
            }
        L4a:
            return r3
        L4b:
            r1.append(r12)
            goto L61
        L4f:
            r1.append(r11)
            goto L61
        L53:
            r1.append(r10)
            goto L61
        L57:
            com.android.server.am.firewall.VivoIqooSecureConnector r6 = r7.mIqooSecureConnector
            java.lang.String r6 = r6.getJumpPrompOAID()
            r1.append(r6)
        L61:
            int r4 = r4 + 1
            goto Le
        L64:
            java.lang.String r2 = r1.toString()
            int r2 = com.android.server.am.firewall.VivoFirewallUtils.hashFNV_1a(r2)
            java.lang.String r2 = java.lang.Integer.toString(r2)
            boolean r2 = r9.equals(r2)
            return r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.firewall.VivoJumpPromptController.validateHash(java.lang.String, java.lang.String, java.lang.String, java.lang.String, java.lang.String):boolean");
    }

    public boolean validateTimestamp(String validityStr, String timestampStr) throws NumberFormatException {
        try {
            long validity = Long.parseLong(validityStr);
            long timestamp = Long.parseLong(timestampStr);
            long currentTime = System.currentTimeMillis();
            if (currentTime - timestamp < validity) {
                return true;
            }
            log("validateTimestamp timestamp is expired");
            return false;
        } catch (Exception e) {
            log("validateTimestamp e " + e.toString());
            return false;
        }
    }

    private String deepLinkdecrypt(String cert, String sign, String callingPackage, String calledPackage) throws BadPaddingException, NoSuchPaddingException, IllegalBlockSizeException, NoSuchAlgorithmException, InvalidKeyException, InvalidAlgorithmParameterException {
        if (TextUtils.isEmpty(sign) || TextUtils.isEmpty(cert)) {
            reportDeepLinkEvent("1", DeepLinkCheckStatus.REASON_NO_CERT, null, callingPackage, calledPackage, null, null, null);
            return null;
        }
        byte[] cipherTextWithIvByte = URL_DECODER.decode(sign);
        byte[] decodedKey = Base64.getDecoder().decode(cert);
        byte[] iv = new byte[12];
        try {
            SecretKeySpec secretKeySpec = new SecretKeySpec(decodedKey, "AES");
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(2, secretKeySpec, getParameterSpec(iv));
            byte[] decryptedBytes = cipher.doFinal(cipherTextWithIvByte);
            return new String(decryptedBytes);
        } catch (Exception e) {
            log("deepLinkdecrypt e " + e);
            this.mIqooSecureConnector.notifySCUpdateKey();
            reportDeepLinkEvent("1", DeepLinkCheckStatus.REASON_CERT_ERROR, null, callingPackage, calledPackage, null, null, null);
            return null;
        }
    }

    public static AlgorithmParameterSpec getParameterSpec(byte[] iv) {
        return new GCMParameterSpec(128, iv);
    }

    public static void reportDeepLinkEvent(String status, String errorCode, String errorDetail, String callerPkg, String calledPkg, String token, String adId, String adPosition) {
        Map<String, String> eventData = new HashMap<>();
        if (status != null) {
            eventData.put(MTKMFRCController.CALLBACK_TAG_STATUS, status);
        }
        if (errorCode != null) {
            eventData.put("errorcode", errorCode);
        }
        if (errorDetail != null) {
            eventData.put("error_detail", errorDetail);
        }
        if (callerPkg != null) {
            eventData.put("caller_pkg", callerPkg);
        }
        if (calledPkg != null) {
            eventData.put("called_pkg", calledPkg);
        }
        if (token != null) {
            eventData.put("token", token);
        }
        if (adId != null) {
            eventData.put("ad_id", adId);
        }
        if (adPosition != null) {
            eventData.put("ad_position", adPosition);
        }
        EventTransfer.getInstance().singleEvent(VivoFirewallUtils.MODULE_ID, VivoFirewallUtils.EVENT_ID, System.currentTimeMillis(), 0L, eventData);
    }

    private void log(String info) {
        VSlog.d(TAG, info);
    }
}
