package cn.edu.whut.sept.zuul;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** 该类封装账号口令的加盐派生和验证。 */
final class AccountSecret {
    private static final int ITERATIONS = 600_000;
    private final byte[] salt;
    private final byte[] verifier;

    AccountSecret(byte[] salt, byte[] verifier) {
        this.salt = salt.clone();
        this.verifier = verifier.clone();
    }

    /** 生成新账号的盐和口令验证值。 */
    static AccountSecret create(char[] password) throws GeneralSecurityException {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return new AccountSecret(salt, derive(password, salt));
    }

    /** 使用恒定时间的字节比较来验证口令。 */
    boolean matches(char[] password) throws GeneralSecurityException {
        return MessageDigest.isEqual(verifier, derive(password, salt));
    }

    byte[] salt() { return salt.clone(); }
    byte[] verifier() { return verifier.clone(); }

    /** 用 JDK 提供的 PBKDF2 派生验证值。 */
    private static byte[] derive(char[] password, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}
