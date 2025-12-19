package com.android.server.location;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.util.Base64;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.cipher.SecurityKeyCipher;
import com.vivo.services.cipher.utils.SecurityKeyException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.ProtocolException;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;
import java.security.UnrecoverableKeyException;
import java.security.cert.Certificate;
import java.security.cert.CertificateEncodingException;
import java.security.cert.CertificateException;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPublicKeySpec;
import java.security.spec.InvalidKeySpecException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.security.auth.x500.X500Principal;
import org.json.JSONException;
import org.json.JSONObject;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;

/* loaded from: classes.dex */
public class VivoLocationEncryption {
    private static final String ANDROID_KEY_STORE = "AndroidKeyStore";
    private static final boolean DEBUG = false;
    private static final int DEFAULT_KEY_SIZE = 2048;
    private static final String ECB_PKCS1_PADDING = "RSA/ECB/PKCS1Padding";
    private static final String RequestMethod = "POST";
    private static final String SAMPLE_ALIAS = "QXWZ_QCOM_AMAP_KEY";
    private static final String SIGN_METHOD = "SHA256withRSA";
    private static final String ServerKey = "999E87BCA7303156A5F277D9DCE32EBA3B526B45C29AE8A596D90D2D0C55A6F69366FE726821E473D4D798589ECC43237B1BB41267CCFA7735792F7C03470C19";
    private static final String ServerWholeKey = "04999E87BCA7303156A5F277D9DCE32EBA3B526B45C29AE8A596D90D2D0C55A6F69366FE726821E473D4D798589ECC43237B1BB41267CCFA7735792F7C03470C19";
    private static final String TAG = "VivoLocationEncryption";
    private static final int URLTimeout = 5000;
    public static VivoLocationEncryption vivoLocationEncryption;
    private String MDUrl;
    private Context context;
    private ExecutorService executorService;
    private KeyStore keystore;
    private SecurityKeyCipher securityKeyCipher = null;

    public static synchronized VivoLocationEncryption getInstance(Context context, ExecutorService executorService) {
        if (vivoLocationEncryption == null) {
            vivoLocationEncryption = new VivoLocationEncryption(context, executorService);
        }
        return vivoLocationEncryption;
    }

    public VivoLocationEncryption(final Context context, ExecutorService executorService) throws NoSuchAlgorithmException, IOException, CertificateException, NoSuchProviderException, InvalidAlgorithmParameterException {
        this.MDUrl = "";
        this.executorService = null;
        this.MDUrl = "https://sfex.vivo.com.cn/v1/location/key/process";
        VLog.d(TAG, "reset the url for non-sc project");
        init();
        this.context = context;
        this.executorService = executorService;
        executorService.submit(new Runnable() { // from class: com.android.server.location.VivoLocationEncryption.1
            @Override // java.lang.Runnable
            public void run() {
                VivoLocationEncryption.this.securityKeyCipher = SecurityKeyCipher.getInstance(context, "location");
                try {
                    SecurityKeyCipher securityKeyCipher = VivoLocationEncryption.this.securityKeyCipher;
                    SecurityKeyCipher unused = VivoLocationEncryption.this.securityKeyCipher;
                    securityKeyCipher.setCipherMode(3);
                    VLog.d(VivoLocationEncryption.TAG, "set Cipher Mode to SOFT");
                } catch (SecurityKeyException e) {
                    VLog.e(VivoLocationEncryption.TAG, "set Cipher Mode ", e);
                } catch (Exception e2) {
                    VLog.e(VivoLocationEncryption.TAG, "set Cipher Mode ", e2);
                }
            }
        });
        if (isAliasExist()) {
            VLog.d(TAG, "Alias Exist");
        } else {
            genRSAPair();
        }
    }

    public String getAccount() throws JSONException, IOException {
        String result = connectToServer();
        if (result != null && !result.isEmpty()) {
            String resultDecrypted = decryptServerResponse(result);
            String[] json = decodeJson(resultDecrypted);
            return dealHttpResponse(json);
        }
        return null;
    }

    private void init() throws NoSuchAlgorithmException, IOException, CertificateException {
        try {
            this.keystore = KeyStore.getInstance(ANDROID_KEY_STORE);
            if (this.keystore != null) {
                this.keystore.load(null);
                VLog.d(TAG, "init the KeyStore successfully");
            } else {
                VLog.e(TAG, "cannot init the KeyStore");
            }
        } catch (IOException e) {
            VLog.e(TAG, "init ", e);
        } catch (KeyStoreException e2) {
            VLog.e(TAG, "init ", e2);
        } catch (NoSuchAlgorithmException e3) {
            VLog.e(TAG, "init ", e3);
        } catch (CertificateException e4) {
            VLog.e(TAG, "init ", e4);
        }
    }

    private boolean isAliasExist() throws KeyStoreException {
        VLog.d(TAG, "isAliasExist start");
        boolean isExist = false;
        if (this.keystore != null) {
            try {
                isExist = this.keystore.containsAlias(SAMPLE_ALIAS);
                VLog.d(TAG, "isAliasExist " + isExist);
                return isExist;
            } catch (KeyStoreException e) {
                VLog.e(TAG, "isAliasExist ", e);
                return isExist;
            }
        }
        VLog.e(TAG, "isAliasExist cannot find the KeyStore");
        return false;
    }

    private void deleteAlias() throws KeyStoreException {
        VLog.d(TAG, "deleteAlias start");
        if (this.keystore != null) {
            try {
                this.keystore.deleteEntry(SAMPLE_ALIAS);
                VLog.d(TAG, "deleteAlias done");
                return;
            } catch (KeyStoreException e) {
                VLog.e(TAG, "deleteAlias ", e);
                return;
            }
        }
        VLog.e(TAG, "deleteAlias cannot find the KeyStore");
    }

    private KeyPair genRSAPair() throws NoSuchAlgorithmException, NoSuchProviderException, InvalidAlgorithmParameterException {
        VLog.d(TAG, "gen the key pair start");
        AlgorithmParameterSpec algorithmParameterSpec = new KeyGenParameterSpec.Builder(SAMPLE_ALIAS, 7).setKeySize(2048).setCertificateSubject(new X500Principal("CN=QXWZ_QCOM_AMAP_KEY")).setDigests("SHA-256", "SHA-512").setSignaturePaddings("PKCS1").setEncryptionPaddings("PKCS1Padding").setRandomizedEncryptionRequired(false).setUserAuthenticationRequired(false).setAttestationChallenge(TAG.getBytes(StandardCharsets.UTF_8)).build();
        KeyPairGenerator generator = null;
        try {
            generator = KeyPairGenerator.getInstance("RSA", ANDROID_KEY_STORE);
            generator.initialize(algorithmParameterSpec);
        } catch (InvalidAlgorithmParameterException e) {
            VLog.e(TAG, "genRSAPair ", e);
        } catch (NoSuchAlgorithmException e2) {
            VLog.e(TAG, "genRSAPair ", e2);
        } catch (NoSuchProviderException e3) {
            VLog.e(TAG, "genRSAPair ", e3);
        }
        KeyPair keyPair = null;
        try {
            keyPair = generator.generateKeyPair();
        } catch (Exception e4) {
            VLog.e(TAG, "generateKeyPair ", e4);
        }
        VLog.d(TAG, "gen the key pair successfully");
        return keyPair;
    }

    public PublicKey getPublicKey() {
        if (this.keystore != null) {
            try {
                PublicKey publicKey = this.keystore.getCertificate(SAMPLE_ALIAS).getPublicKey();
                return publicKey;
            } catch (KeyStoreException e) {
                VLog.e(TAG, "getPublicKey ", e);
                return null;
            }
        }
        VLog.e(TAG, "encryptByPublicKey cannot find the KeyStore");
        return null;
    }

    public String getPublicKeyN(PublicKey publicKey) {
        if (publicKey != null) {
            String puk = publicKey.toString();
            int start = puk.indexOf("=");
            int end = puk.indexOf(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            return puk.substring(start + 1, end);
        }
        return null;
    }

    public String getPublicKeyE(PublicKey publicKey) {
        if (publicKey != null) {
            String puk = publicKey.toString();
            int start = puk.lastIndexOf("=");
            int end = puk.indexOf("}");
            return puk.substring(start + 1, end);
        }
        return null;
    }

    private PrivateKey getPrivateKey() {
        if (this.keystore != null) {
            try {
                PrivateKey privateKey = (PrivateKey) this.keystore.getKey(SAMPLE_ALIAS, null);
                return privateKey;
            } catch (KeyStoreException e) {
                VLog.e(TAG, "getPrivateKey ", e);
            } catch (NoSuchAlgorithmException e2) {
                VLog.e(TAG, "getPrivateKey ", e2);
            } catch (UnrecoverableKeyException e3) {
                VLog.e(TAG, "getPrivateKey ", e3);
            }
        } else {
            VLog.e(TAG, "encryptByPublicKey cannot find the KeyStore");
        }
        return null;
    }

    public byte[] encryptByPublicKey(byte[] data) throws BadPaddingException, NoSuchPaddingException, IllegalBlockSizeException, NoSuchAlgorithmException, InvalidKeyException {
        VLog.d(TAG, "encrypt start");
        if (this.keystore != null) {
            try {
                PublicKey publicKey = this.keystore.getCertificate(SAMPLE_ALIAS).getPublicKey();
                Cipher cipher = Cipher.getInstance(ECB_PKCS1_PADDING);
                cipher.init(1, publicKey);
                byte[] result = cipher.doFinal(data);
                VLog.d(TAG, "encrypt the data successfully: " + byteToHex(result));
                return result;
            } catch (InvalidKeyException e) {
                VLog.e(TAG, "encryptByPublicKey ", e);
                return null;
            } catch (KeyStoreException e2) {
                VLog.e(TAG, "encryptByPublicKey ", e2);
                return null;
            } catch (NoSuchAlgorithmException e3) {
                VLog.e(TAG, "encryptByPublicKey ", e3);
                return null;
            } catch (BadPaddingException e4) {
                VLog.e(TAG, "encryptByPublicKey ", e4);
                return null;
            } catch (IllegalBlockSizeException e5) {
                VLog.e(TAG, "encryptByPublicKey ", e5);
                return null;
            } catch (NoSuchPaddingException e6) {
                VLog.e(TAG, "encryptByPublicKey ", e6);
                return null;
            }
        }
        VLog.e(TAG, "encryptByPublicKey cannot find the KeyStore");
        return null;
    }

    public byte[] decryptByPrivateKey(byte[] data) throws BadPaddingException, NoSuchPaddingException, IllegalBlockSizeException, NoSuchAlgorithmException, InvalidKeyException {
        if (this.keystore != null) {
            try {
                PrivateKey privateKey = (PrivateKey) this.keystore.getKey(SAMPLE_ALIAS, null);
                Cipher cipher = Cipher.getInstance(ECB_PKCS1_PADDING);
                cipher.init(2, privateKey);
                byte[] result = cipher.doFinal(data);
                VLog.d(TAG, "decrypt the data successfully! ");
                return result;
            } catch (InvalidKeyException e) {
                VLog.e(TAG, "decryptByPrivateKey ", e);
            } catch (KeyStoreException e2) {
                VLog.e(TAG, "decryptByPrivateKey ", e2);
            } catch (NoSuchAlgorithmException e3) {
                VLog.e(TAG, "decryptByPrivateKey ", e3);
            } catch (UnrecoverableKeyException e4) {
                VLog.e(TAG, "decryptByPrivateKey ", e4);
            } catch (BadPaddingException e5) {
                VLog.e(TAG, "decryptByPrivateKey ", e5);
            } catch (IllegalBlockSizeException e6) {
                VLog.e(TAG, "decryptByPrivateKey ", e6);
            } catch (NoSuchPaddingException e7) {
                VLog.e(TAG, "decryptByPrivateKey ", e7);
            }
        } else {
            VLog.e(TAG, "decryptByPrivateKey cannot find the KeyStore");
        }
        return null;
    }

    public byte[] toSign(byte[] data) throws NoSuchAlgorithmException, SignatureException, InvalidKeyException {
        VLog.d(TAG, "sign start");
        if (this.keystore != null) {
            try {
                PrivateKey privateKey = (PrivateKey) this.keystore.getKey(SAMPLE_ALIAS, null);
                Signature signature = Signature.getInstance(SIGN_METHOD);
                signature.initSign(privateKey);
                signature.update(data);
                byte[] result = signature.sign();
                VLog.d(TAG, "sign the data successfully");
                return result;
            } catch (InvalidKeyException e) {
                VLog.e(TAG, "toSign ", e);
            } catch (KeyStoreException e2) {
                VLog.e(TAG, "toSign ", e2);
            } catch (NoSuchAlgorithmException e3) {
                VLog.e(TAG, "toSign ", e3);
            } catch (SignatureException e4) {
                VLog.e(TAG, "toSign ", e4);
            } catch (UnrecoverableKeyException e5) {
                VLog.e(TAG, "toSign ", e5);
            }
        } else {
            VLog.e(TAG, "toSign cannot find the KeyStore");
        }
        return null;
    }

    public boolean verifySign(byte[] rawData, byte[] signData, PublicKey publicKey) throws NoSuchAlgorithmException, SignatureException, InvalidKeyException {
        VLog.d(TAG, "verifySign start");
        if (this.keystore != null) {
            try {
                Signature signature = Signature.getInstance(SIGN_METHOD);
                signature.initVerify(publicKey);
                signature.update(rawData);
                boolean valid = signature.verify(signData);
                VLog.d(TAG, "verifySign the data successfully: " + valid);
                return valid;
            } catch (InvalidKeyException e) {
                VLog.e(TAG, "verifySign ", e);
                return false;
            } catch (NoSuchAlgorithmException e2) {
                VLog.e(TAG, "verifySign ", e2);
                return false;
            } catch (SignatureException e3) {
                VLog.e(TAG, "verifySign ", e3);
                return false;
            }
        }
        VLog.e(TAG, "verifySign cannot find the KeyStore");
        return false;
    }

    private ECPublicKey decodeECPublicKey(ECParameterSpec params, byte[] publicKey) throws NoSuchAlgorithmException {
        int keySizeBytes = params.getOrder().bitLength() / 8;
        BigInteger x = new BigInteger(1, Arrays.copyOfRange(publicKey, 0, 0 + keySizeBytes));
        int offset = 0 + keySizeBytes;
        BigInteger y = new BigInteger(1, Arrays.copyOfRange(publicKey, offset, offset + keySizeBytes));
        ECPoint w = new ECPoint(x, y);
        ECPublicKeySpec otherKeySpec = new ECPublicKeySpec(w, params);
        try {
            KeyFactory keyFactory = KeyFactory.getInstance("EC");
            ECPublicKey otherKey = (ECPublicKey) keyFactory.generatePublic(otherKeySpec);
            return otherKey;
        } catch (NoSuchAlgorithmException e) {
            VLog.e(TAG, "decodeECPublicKey error", e);
            return null;
        } catch (InvalidKeySpecException e2) {
            VLog.e(TAG, "decodeECPublicKey error", e2);
            return null;
        }
    }

    public KeyPair genECCKeyPair() throws NoSuchAlgorithmException, InvalidAlgorithmParameterException {
        try {
            KeyPairGenerator kpgen = KeyPairGenerator.getInstance("EC");
            ECGenParameterSpec genspec = new ECGenParameterSpec("secp256r1");
            kpgen.initialize(genspec);
            KeyPair localKeyPair = kpgen.generateKeyPair();
            return localKeyPair;
        } catch (InvalidAlgorithmParameterException e) {
            VLog.e(TAG, "genECCKeyPair error", e);
            return null;
        } catch (NoSuchAlgorithmException e2) {
            VLog.e(TAG, "genECCKeyPair error", e2);
            return null;
        }
    }

    public boolean verifyECCP256(String pubKeyHexStr, String sign, String data) {
        byte[] signBytes = Base64.decode(sign, 10);
        String signHexStr = byteToHex(signBytes);
        byte[] pubKeyBytes = hexToByte(pubKeyHexStr);
        if (signHexStr == null || signHexStr.length() != 128) {
            VLog.e(TAG, "invalid sign: " + sign);
            return false;
        }
        if (pubKeyBytes == null) {
            VLog.e(TAG, "invalid pubKeyHexStr: " + pubKeyHexStr);
            return false;
        }
        String R = signHexStr.substring(0, 64);
        String S = signHexStr.substring(64, 128);
        try {
            KeyPair tempKeypair = genECCKeyPair();
            ECParameterSpec params = ((ECPrivateKey) tempKeypair.getPrivate()).getParams();
            PublicKey publicKey = decodeECPublicKey(params, pubKeyBytes);
            return verifyEC(data.getBytes(), R, S, publicKey);
        } catch (Exception e) {
            VLog.e(TAG, "verifyECCP256 error", e);
            return false;
        }
    }

    public boolean verifyEC(byte[] inData, String selfR, String selfS, PublicKey publicKey) throws NoSuchAlgorithmException, SignatureException, InvalidKeyException {
        BigInteger r;
        try {
            Signature signature = Signature.getInstance("SHA256withECDSA");
            signature.initVerify(publicKey);
            try {
                signature.update(inData);
            } catch (InvalidKeyException e) {
                e = e;
                VLog.e(TAG, "verifyEC error", e);
                return false;
            } catch (NoSuchAlgorithmException e2) {
                e = e2;
                VLog.e(TAG, "verifyEC error", e);
                return false;
            } catch (SignatureException e3) {
                e = e3;
                VLog.e(TAG, "verifyEC error", e);
                return false;
            }
            try {
                r = new BigInteger(selfR, 16);
            } catch (InvalidKeyException e4) {
                e = e4;
                VLog.e(TAG, "verifyEC error", e);
                return false;
            } catch (NoSuchAlgorithmException e5) {
                e = e5;
                VLog.e(TAG, "verifyEC error", e);
                return false;
            } catch (SignatureException e6) {
                e = e6;
                VLog.e(TAG, "verifyEC error", e);
                return false;
            }
            try {
                BigInteger s = new BigInteger(selfS, 16);
                byte[] rByte = r.toByteArray();
                byte[] sByte = s.toByteArray();
                int i = 1;
                byte radd = (byte) ((rByte[0] & UnsignedBytes.MAX_POWER_OF_TWO) > 0 ? 1 : 0);
                if ((sByte[0] & UnsignedBytes.MAX_POWER_OF_TWO) <= 0) {
                    i = 0;
                }
                byte sadd = (byte) i;
                int length = rByte.length + sByte.length + radd + sadd;
                ByteBuffer buffer = ByteBuffer.allocate(length + 6);
                buffer.put((byte) 48).put((byte) (length + 4)).put((byte) 2).put((byte) (rByte.length + radd));
                if (radd > 0) {
                    buffer.put((byte) 0);
                }
                buffer.put(rByte).put((byte) 2).put((byte) (sByte.length + sadd));
                if (sadd > 0) {
                    buffer.put((byte) 0);
                }
                buffer.put(sByte);
                buffer.remaining();
                byte[] signBytes = buffer.array();
                return signature.verify(signBytes);
            } catch (InvalidKeyException e7) {
                e = e7;
                VLog.e(TAG, "verifyEC error", e);
                return false;
            } catch (NoSuchAlgorithmException e8) {
                e = e8;
                VLog.e(TAG, "verifyEC error", e);
                return false;
            } catch (SignatureException e9) {
                e = e9;
                VLog.e(TAG, "verifyEC error", e);
                return false;
            }
        } catch (InvalidKeyException e10) {
            e = e10;
        } catch (NoSuchAlgorithmException e11) {
            e = e11;
        } catch (SignatureException e12) {
            e = e12;
        }
    }

    public String byteToHex(byte[] data) {
        if (data == null || data.length <= 0) {
            return null;
        }
        StringBuilder signHex = new StringBuilder();
        for (byte b : data) {
            String hex = Integer.toHexString(b & UnsignedBytes.MAX_VALUE);
            if (hex.length() < 2) {
                signHex.append(0);
            }
            signHex.append(hex);
        }
        return signHex.toString();
    }

    public byte[] hexToByte(String hexString) {
        if (hexString == null || hexString.isEmpty()) {
            return null;
        }
        String hexString2 = hexString.toLowerCase();
        byte[] byteArray = new byte[hexString2.length() >> 1];
        int index = 0;
        for (int i = 0; i < hexString2.length(); i++) {
            if (index > hexString2.length() - 1) {
                return byteArray;
            }
            byte highDit = (byte) (Character.digit(hexString2.charAt(index), 16) & 255);
            byte lowDit = (byte) (Character.digit(hexString2.charAt(index + 1), 16) & 255);
            byteArray[i] = (byte) ((highDit << 4) | lowDit);
            index += 2;
        }
        return byteArray;
    }

    private String dealHttpResponse(String[] account) throws BadPaddingException, NoSuchPaddingException, IllegalBlockSizeException, NoSuchAlgorithmException, InvalidKeyException {
        if (account != null && account.length == 2 && account[0] != null && account[1] != null) {
            byte[] akByte = decryptByPrivateKey(Base64.decode(account[0], 10));
            byte[] asByte = decryptByPrivateKey(Base64.decode(account[1], 10));
            return new String(akByte) + VivoWmsFoldUiUtil.COMMA_SEPARATOR + new String(asByte);
        }
        return null;
    }

    private String[] decodeJson(String jsonData) throws JSONException {
        String[] account = new String[2];
        try {
            JSONObject jsonObject = new JSONObject(jsonData);
            String code = jsonObject.getString("code");
            String message = jsonObject.getString("message");
            String sign = jsonObject.getString("sign");
            if (!"0".equals(code) || !"success".equals(message)) {
                VLog.d(TAG, "Response Error: code = " + code + ", message = " + message);
            } else {
                JSONObject accountJsonObject = new JSONObject(jsonObject.getString("data"));
                String as = accountJsonObject.getString("as");
                String ak = accountJsonObject.getString("ak");
                VLog.d(TAG, "decodeJson sign = " + sign);
                boolean signVerify = verifyECCP256(ServerKey, sign, ak + as);
                VLog.d(TAG, "decodeJson sign " + signVerify);
                if (!signVerify) {
                    return account;
                }
                if (as == null || as.isEmpty() || ak == null || ak.isEmpty()) {
                    VLog.d(TAG, "decodeJson as = null or  ak = null");
                } else {
                    account[0] = ak;
                    account[1] = as;
                }
            }
        } catch (JSONException e) {
            VLog.e(TAG, "decodeJson ", e);
        }
        return account;
    }

    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:8:0x0059 -> B:92:0x0081). Please report as a decompilation issue!!! */
    private String connectToServer() throws IOException {
        String str = "connectToServer outputStream close ";
        HttpURLConnection httpURLConnection = null;
        OutputStream outputStream = null;
        InputStream inputStream = null;
        ByteArrayOutputStream byteArrayOutputStream = null;
        try {
            try {
                try {
                    try {
                        try {
                            httpURLConnection = (HttpURLConnection) new URL(this.MDUrl).openConnection();
                            httpURLConnection.setRequestProperty("Content-type", "application/json");
                            httpURLConnection.setRequestMethod(RequestMethod);
                            httpURLConnection.setReadTimeout(5000);
                            httpURLConnection.setConnectTimeout(5000);
                            httpURLConnection.setDoInput(true);
                            httpURLConnection.setDoOutput(true);
                            httpURLConnection.setUseCaches(false);
                            String data = getEncryptedHttpContent(getHttpContent());
                            outputStream = httpURLConnection.getOutputStream();
                            outputStream.write(data.getBytes(StandardCharsets.UTF_8));
                            outputStream.flush();
                            if (outputStream != null) {
                                outputStream.close();
                            }
                        } catch (Throwable th) {
                            if (outputStream != null) {
                                try {
                                    outputStream.close();
                                } catch (IOException e) {
                                    VLog.e(TAG, str, e);
                                }
                            }
                            throw th;
                        }
                    } catch (IOException e2) {
                        VLog.e(TAG, "connectToServer ", e2);
                        if (outputStream != null) {
                            outputStream.close();
                        }
                    }
                } catch (ProtocolException e3) {
                    VLog.e(TAG, "connectToServer ", e3);
                    if (outputStream != null) {
                        outputStream.close();
                    }
                }
            } catch (MalformedURLException e4) {
                VLog.e(TAG, "connectToServer ", e4);
                if (outputStream != null) {
                    outputStream.close();
                }
            }
        } catch (IOException e5) {
            VLog.e(TAG, "connectToServer outputStream close ", e5);
        }
        str = "connectToServer byteArrayOutputStream close ";
        try {
            try {
                if (httpURLConnection != null) {
                    try {
                        int responseCode = httpURLConnection.getResponseCode();
                        if (responseCode == 200) {
                            InputStream inputStream2 = httpURLConnection.getInputStream();
                            ByteArrayOutputStream byteArrayOutputStream2 = new ByteArrayOutputStream();
                            byte[] buffer = new byte[4096];
                            while (true) {
                                int length = inputStream2.read(buffer, 0, 4096);
                                if (length == -1) {
                                    break;
                                }
                                byteArrayOutputStream2.write(buffer, 0, length);
                            }
                            String result = new String(byteArrayOutputStream2.toByteArray());
                            VLog.d(TAG, "Got the response: " + result + " done ");
                            if (inputStream2 != null) {
                                try {
                                    inputStream2.close();
                                } catch (IOException e6) {
                                    VLog.e(TAG, "connectToServer inputStream close ", e6);
                                }
                            }
                            try {
                                byteArrayOutputStream2.close();
                            } catch (IOException e7) {
                                VLog.e(TAG, "connectToServer byteArrayOutputStream close ", e7);
                            }
                            return result;
                        }
                        VLog.d(TAG, "Fail to get the response: " + responseCode);
                    } catch (IOException e8) {
                        VLog.e(TAG, "connectToServer ", e8);
                        if (0 != 0) {
                            try {
                                inputStream.close();
                            } catch (IOException e9) {
                                VLog.e(TAG, "connectToServer inputStream close ", e9);
                            }
                        }
                        if (0 == 0) {
                            return null;
                        }
                        byteArrayOutputStream.close();
                        return null;
                    }
                }
                if (0 != 0) {
                    try {
                        inputStream.close();
                    } catch (IOException e10) {
                        VLog.e(TAG, "connectToServer inputStream close ", e10);
                    }
                }
                if (0 == 0) {
                    return null;
                }
                byteArrayOutputStream.close();
                return null;
            } finally {
            }
        } catch (IOException e11) {
            VLog.e(TAG, "connectToServer byteArrayOutputStream close ", e11);
            return null;
        }
    }

    private ArrayList<String> getCertificate() throws KeyStoreException, CertificateEncodingException {
        ArrayList<String> arrayList = new ArrayList<>();
        Certificate[] certificates = null;
        try {
            certificates = this.keystore.getCertificateChain(SAMPLE_ALIAS);
        } catch (KeyStoreException e) {
            VLog.e(TAG, "getCertificate ", e);
        }
        if (certificates != null) {
            VLog.d(TAG, "getCertificate " + certificates.length);
            for (Certificate certificate : certificates) {
                byte[] data = null;
                try {
                    data = certificate.getEncoded();
                } catch (CertificateEncodingException e2) {
                    VLog.e(TAG, "getCertificate ", e2);
                }
                if (data != null) {
                    String puk = Base64.encodeToString(data, 10);
                    arrayList.add(puk);
                }
            }
        }
        return arrayList;
    }

    private String getEncryptedContent(String json) {
        if (json == null) {
            return "";
        }
        byte[] ret = null;
        try {
            if (this.securityKeyCipher != null) {
                ret = this.securityKeyCipher.aesEncrypt(json.getBytes(StandardCharsets.UTF_8));
            }
            if (ret == null) {
                return "";
            }
            String result = Base64.encodeToString(ret, 10);
            return result;
        } catch (Exception e) {
            VLog.e(TAG, "getEncryptedContent: ", e);
            return "";
        } catch (SecurityKeyException e2) {
            VLog.e(TAG, "getEncryptedContent: ", e2);
            return "";
        }
    }

    private String decryptServerResponse(String data) throws JSONException {
        String jvq_response = "";
        try {
            JSONObject jsonObject = new JSONObject(data);
            jvq_response = jsonObject.getString("jvq_response");
            VLog.d(TAG, "decryptServerResponse jvq_response success");
        } catch (JSONException e) {
            VLog.e(TAG, "decryptServerResponse ", e);
        }
        String result = "";
        if (jvq_response != null && !jvq_response.isEmpty()) {
            byte[] ret = null;
            try {
                if (this.securityKeyCipher != null) {
                    byte[] byteData = this.securityKeyCipher.vivoBase64Decode(jvq_response);
                    if (byteData != null) {
                        ret = this.securityKeyCipher.aesDecrypt(byteData);
                    } else {
                        VLog.e(TAG, "decryptServerResponse: base64 decode error");
                    }
                }
                if (ret == null) {
                    return "";
                }
                result = new String(ret, "utf-8");
                VLog.d(TAG, "decryptServerResponse success");
                return result;
            } catch (SecurityKeyException e2) {
                VLog.e(TAG, "decryptServerResponse: ", e2);
                return result;
            } catch (Exception e3) {
                VLog.e(TAG, "decryptServerResponse: ", e3);
                return result;
            }
        }
        VLog.e(TAG, "decryptServerResponse: Empty");
        return "";
    }

    private void logForTooLong(String tag, String data) {
        if (data == null || data.length() <= 4000) {
            VLog.d(TAG, tag + " : " + data);
            return;
        }
        int i = 1;
        for (int startLength = 0; startLength < data.length(); startLength += 4000) {
            if (startLength + 4000 <= data.length()) {
                VLog.d(TAG, tag + " " + i + " : " + data.substring(startLength, startLength + 4000));
            } else {
                VLog.d(TAG, tag + " " + i + " : " + data.substring(startLength, data.length()));
            }
            i++;
        }
    }

    private String getEncryptedHttpContent(String data) {
        String encrypted = getEncryptedContent(data);
        String result = "{\"jvq_param\":\"" + encrypted + "\"}";
        VLog.d(TAG, "getEncryptedHttpContent done");
        return result;
    }

    private String getHttpContent() throws NoSuchAlgorithmException, SignatureException, InvalidKeyException, KeyStoreException, CertificateEncodingException {
        ArrayList<String> arrayList = getCertificate();
        if (arrayList == null) {
            return "";
        }
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("{");
        String cert = "";
        for (int index = 0; index < arrayList.size(); index++) {
            if (index == arrayList.size() - 1) {
                cert = cert + "\"" + arrayList.get(index) + "\"";
            } else {
                cert = cert + "\"" + arrayList.get(index) + "\",";
            }
        }
        stringBuilder.append("\"certChain\":[" + cert + "],");
        stringBuilder.append("\"customerKey\":{\"n\":\"" + getPublicKeyN(getPublicKey()) + "\",");
        stringBuilder.append("\"e\":\"" + getPublicKeyE(getPublicKey()) + "\"},");
        String uuid = UUID.randomUUID().toString().replaceAll("-", "").toUpperCase();
        stringBuilder.append("\"challenge\":\"" + uuid + "\",");
        byte[] signedData = toSign((getPublicKeyN(getPublicKey()) + getPublicKeyE(getPublicKey()) + uuid).getBytes());
        byteToHex(signedData);
        String signed = Base64.encodeToString(signedData, 10);
        stringBuilder.append("\"sign\":\"" + signed + "\"");
        stringBuilder.append("}");
        try {
            PublicKey publicKey123 = this.keystore.getCertificate(SAMPLE_ALIAS).getPublicKey();
            VLog.d(TAG, "VERIFY SIGN: " + verifySign((getPublicKeyN(getPublicKey()) + getPublicKeyE(getPublicKey()) + uuid).getBytes(), Base64.decode(signed, 10), publicKey123));
        } catch (KeyStoreException e) {
            VLog.e(TAG, "Content Data: ", e);
        }
        String result = stringBuilder.toString();
        VLog.d(TAG, "Content Data done");
        return result;
    }
}
