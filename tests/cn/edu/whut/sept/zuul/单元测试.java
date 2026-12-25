package cn.edu.whut.sept.zuul;

import java.util.Objects;

/** 该类是单元测试入口，逐项运行用例并在有失败时返回非零退出状态。 */
public final class 单元测试 {
    private int passed;
    private int failed;

    /** 该接口接收可以抛出受检异常的测试动作。 */
    interface Case {
        /**
         * 执行一个测试用例。
         *
         * @throws Exception 测试调用失败
         */
        void execute() throws Exception;
    }

    /**
     * 运行命令、地图与背包、探索任务和 Swing 组件的单元测试。
     *
     * @param args 命令行参数，测试无需参数
     */
    public static void main(String[] args) {
        单元测试 suite = new 单元测试();
        CommandUnitTest.run(suite);
        WorldUnitTest.run(suite);
        ExplorationUnitTest.run(suite);
        SwingComponentUnitTest.run(suite);
        suite.run("O01 registered account verifies the original password", 单元测试::verifiesAccountPassword);
        suite.finish("Unit tests");
    }

    /**
     * 显示统计并设置失败退出状态。
     *
     * @param label 测试套件名称
     */
    void finish(String label) {
        System.out.printf("%s: %d passed, %d failed.%n", label, passed, failed);
        if (failed != 0) {
            System.exit(1);
        }
    }

    /**
     * 运行并报告一个独立用例，失败后继续执行后续用例。
     *
     * @param name 结果中显示的用例名称
     * @param test 包含准备、执行及断言的测试动作
     */
    void run(String name, Case test) {
        try {
            test.execute();
            passed++;
            System.out.println("PASS " + name);
        } catch (AssertionError | Exception failure) {
            failed++;
            System.err.println("FAIL " + name);
            failure.printStackTrace(System.err);
        }
    }

    /**
     * 检查实际值是否符合预期。
     *
     * @param expected 预期结果
     * @param actual 实际结果
     */
    static void equal(Object expected, Object actual) {
        check(Objects.equals(expected, actual), "expected <" + expected + ">, got <" + actual + ">");
    }

    /**
     * 检查一个行为或状态。
     *
     * @param condition 应为真的条件
     * @param message 条件失败时显示的原因
     */
    static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /**
     * 检查一个调用是否按约定抛出异常。
     *
     * @param expected 预期的异常类型
     * @param action 要检查的调用
     */
    static void expectException(Class<? extends RuntimeException> expected, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException actual) {
            if (expected.isInstance(actual)) {
                return;
            }
            throw new AssertionError("Expected " + expected.getSimpleName(), actual);
        }
        throw new AssertionError("Expected " + expected.getSimpleName());
    }

    /**
     * 验证账号记录能用保存的数据重建，并接受正确口令、拒绝错误口令。
     *
     * @throws java.security.GeneralSecurityException JDK 无法完成账号验证
     */
    private static void verifiesAccountPassword() throws java.security.GeneralSecurityException {
        char[] password = "Test-only-Password".toCharArray();
        AccountSecret created = AccountSecret.create(password);
        AccountSecret restored = new AccountSecret(created.salt(), created.verifier());
        check(restored.matches(password), "恢复账号记录后应能用原口令登录");
        check(!restored.matches("Incorrect-test-password".toCharArray()), "应拒绝错误口令");
    }
}
