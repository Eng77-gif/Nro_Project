package nro.models.server;

import java.io.File;
import java.io.InputStream;
import java.security.CodeSigner;
import java.security.MessageDigest;
import java.security.cert.Certificate;
import java.util.Enumeration;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import nro.models.utils.Logger;

/**
 * Kiểm tra chữ ký số "noxbyte" của file jar khi server khởi động.
 * Jar bị sửa, thêm file lạ, chưa ký hoặc ký bằng chứng chỉ khác thì không cho chạy.
 * Chạy từ thư mục class (đang lập trình trong NetBeans) thì chỉ cảnh báo.
 *
 * @author Việt
 */
public final class JarSignatureCheck {

    /** Vân tay SHA-256 chứng chỉ "CN=noxbyte" (tools/codesign/noxbyte-codesign.cer). */
    private static final String SIGNER_SHA256 = "E5A15F37F308895CCE5784B4AA62352B5B1E955F09A332E8A9322EDD73168D41";

    /** Trạng thái để panel hiển thị. */
    public static volatile String status = "chưa kiểm tra";

    private JarSignatureCheck() {
    }

    /** true nếu được phép chạy. */
    public static boolean verify() {
        File f;
        try {
            f = new File(ServerManager.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (Exception e) {
            Logger.error("Không xác định được file jar đang chạy: " + e.getMessage() + "\n");
            return false;
        }
        if (f.isDirectory()) {
            Logger.warning("Đang chạy từ thư mục class (không phải jar đã ký): bỏ qua kiểm tra chữ ký noxbyte\n");
            status = "chạy từ thư mục class (không kiểm tra)";
            return true;
        }
        int signed = 0;
        try (JarFile jar = new JarFile(f, true)) {
            byte[] buf = new byte[16384];
            Enumeration<JarEntry> en = jar.entries();
            while (en.hasMoreElements()) {
                JarEntry e = en.nextElement();
                String name = e.getName();
                if (e.isDirectory() || isSignatureFile(name)) {
                    continue;
                }
                try (InputStream in = jar.getInputStream(e)) {
                    while (in.read(buf) != -1) {
                        // đọc hết để Java kiểm tra mã băm; sai thì ném SecurityException
                    }
                }
                CodeSigner[] signers = e.getCodeSigners();
                if (signers == null || !signedByNoxbyte(signers)) {
                    return fail("file " + name + " chưa được ký bởi noxbyte (jar đã bị thêm / sửa file)");
                }
                signed++;
            }
        } catch (SecurityException e) {
            return fail("nội dung jar không khớp chữ ký (jar đã bị sửa): " + e.getMessage());
        } catch (Exception e) {
            return fail("không đọc được jar: " + e.getMessage());
        }
        if (signed == 0) {
            return fail("jar chưa được ký");
        }
        Logger.success("Chữ ký số hợp lệ\n");
        status = "hợp lệ · CN=noxbyte · " + signed + " file";
        return true;
    }

    private static boolean isSignatureFile(String name) {
        String n = name.toUpperCase();
        return n.equals("META-INF/MANIFEST.MF") || (n.startsWith("META-INF/") && n.indexOf('/', 9) < 0
                && (n.endsWith(".SF") || n.endsWith(".RSA") || n.endsWith(".DSA") || n.endsWith(".EC")));
    }

    private static boolean signedByNoxbyte(CodeSigner[] signers) {
        for (CodeSigner s : signers) {
            for (Certificate c : s.getSignerCertPath().getCertificates()) {
                try {
                    byte[] d = MessageDigest.getInstance("SHA-256").digest(c.getEncoded());
                    StringBuilder hex = new StringBuilder();
                    for (byte b : d) {
                        hex.append(String.format("%02X", b));
                    }
                    if (hex.toString().equals(SIGNER_SHA256)) {
                        return true;
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return false;
    }

    private static boolean fail(String why) {
        Logger.error("KIỂM TRA CHỮ KÝ NOXBYTE THẤT BẠI: " + why + "\nServer không khởi động. Hãy dùng bản 20.jar gốc đã ký.\n");
        return false;
    }
}
