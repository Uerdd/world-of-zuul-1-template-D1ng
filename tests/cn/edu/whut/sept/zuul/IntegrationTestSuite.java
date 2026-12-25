package cn.edu.whut.sept.zuul;

/** 该类运行需要真实 SQLite、回环连接或 Swing 窗口的集成测试。 */
public final class IntegrationTestSuite {
    /** 通过命令行入口执行测试。 */
    private IntegrationTestSuite() {
    }

    /**
     * 执行存档、联机及弹窗集成测试。
     *
     * @param args 命令行参数，测试无需参数
     */
    public static void main(String[] args) {
        单元测试 suite = new 单元测试();
        SqliteIntegrationTest.run(suite);
        OnlineIntegrationTest.run(suite);
        CelebrationIntegrationTest.run(suite);
        suite.finish("Integration tests");
    }
}
