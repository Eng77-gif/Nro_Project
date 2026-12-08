package vn.nro.panel;

import android.content.SharedPreferences;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Mật khẩu panel đã lưu: mã hoá AES-GCM bằng khoá trong kho khoá Android (không lấy ra được khỏi máy), gắn với địa chỉ máy chủ. */
final class Vault {

    private static final String ALIAS = "panel_pw";

    private Vault() {
    }

    /** Android 6+ mới có kho khoá AES; máy cũ hơn thì không lưu mật khẩu. */
    static boolean ok() {
        return Build.VERSION.SDK_INT >= 23;
    }

    private static SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(ALIAS)) {
            return (SecretKey) ks.getKey(ALIAS, null);
        }
        KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return g.generateKey();
    }

    static void save(SharedPreferences p, String server, String user, String pw) {
        if (!ok()) {
            return;
        }
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, key());
            byte[] iv = c.getIV(), ct = c.doFinal(pw.getBytes("UTF-8")), all = new byte[iv.length + ct.length];
            System.arraycopy(iv, 0, all, 0, iv.length);
            System.arraycopy(ct, 0, all, iv.length, ct.length);
            p.edit().putString("pw", Base64.encodeToString(all, Base64.NO_WRAP)).putString("pw_for", server + "|" + user).apply();
        } catch (Exception e) {
            clear(p);
        }
    }

    /** Mật khẩu đã lưu cho đúng máy chủ + tài khoản này; null nếu chưa lưu / không giải mã được. */
    static String load(SharedPreferences p, String server, String user) {
        String s = p.getString("pw", null);
        if (!ok() || s == null || !(server + "|" + user).equals(p.getString("pw_for", ""))) {
            return null;
        }
        try {
            byte[] all = Base64.decode(s, Base64.NO_WRAP);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, all, 0, 12));
            return new String(c.doFinal(all, 12, all.length - 12), "UTF-8");
        } catch (Exception e) {
            clear(p);
            return null;
        }
    }

    static void clear(SharedPreferences p) {
        p.edit().remove("pw").remove("pw_for").apply();
    }
}
