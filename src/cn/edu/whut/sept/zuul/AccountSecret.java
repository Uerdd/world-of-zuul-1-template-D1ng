package cn.edu.whut.sept.zuul;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** 该类是账号口令的验证记录，负责保存盐和验证值并验证登录口令。 */
final class AccountSecret {
    private static final int ITERATIONS = 600_000;
    private final byte[] salt;
    private final byte[] verifier;

    /**
     * 根据已保存的账号数据创建验证记录。
     *
     * @param salt 账号的盐值
     * @param verifier 账号的口令验证值
     */
    AccountSecret(byte[] salt, byte[] verifier) {
        this.salt = salt.clone();
        this.verifier = verifier.clone();
    }

    /**
     * 生成新账号的盐和口令验证值。
     *
     * @param password 新账号的口令
     * @return 新账号的口令验证记录
     * @throws GeneralSecurityException 无法生成口令验证值
     */
    static AccountSecret create(char[] password) throws GeneralSecurityException {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return new AccountSecret(salt, derive(password, salt));
    }

    /**
     * 使用恒定时间的字节比较来验证口令。
     *
     * @param password 玩家输入的口令
     * @return 输入的口令与账号记录匹配时返回 {@code true}
     * @throws GeneralSecurityException 无法派生待比较的验证值
     */
    boolean matches(char[] password) throws GeneralSecurityException {
        return MessageDigest.isEqual(verifier, derive(password, salt));
    }

    /** @return 盐值的副本 */
    byte[] salt() { return salt.clone(); }
    /** @return 口令验证值的副本 */
    byte[] verifier() { return verifier.clone(); }

    /**
     * 用 JDK 提供的 PBKDF2 派生验证值。
     *
     * @param password 用于生成验证值的口令
     * @param salt 账号的盐值
     * @return 派生出的口令验证值
     * @throws GeneralSecurityException JDK 无法执行口令派生
     */
    private static byte[] derive(char[] password, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}
