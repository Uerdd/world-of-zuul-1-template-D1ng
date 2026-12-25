package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static cn.edu.whut.sept.zuul.单元测试.check;
import static cn.edu.whut.sept.zuul.单元测试.equal;

/** 该类是多人功能的回环集成测试，只使用临时数据库和测试账号。 */
public final class OnlineIntegrationTest {
    private static final String PASSWORD = "Test-only-Password";

    /** 通过静态方法注册用例。 */
    private OnlineIntegrationTest() { }

    /**
     * 子进程入口，在系统分配的空闲回环端口运行真实游戏服务。
     *
     * @param args 测试数据库路径，可追加 {@code --tls}
     * @throws Exception 无法启动游戏服务
     */
    public static void main(String[] args) throws Exception {
        new OnlineServer(new SqliteGameStore(Paths.get(args[0]))).serve(0, args.length == 2);
    }

    /**
     * 注册联机用例。
     *
     * @param suite 当前测试套件
     */
    static void run(单元测试 suite) {
        suite.run("I05 multiplayer authenticates, shares items and restores a player", OnlineIntegrationTest::playsOnline);
        suite.run("I06 TLS client verifies the game server identity", OnlineIntegrationTest::verifiesTlsIdentity);
    }

    /**
     * 验证注册、账号校验、在线名单、共享地图、终端客户端和重启存档。
     *
     * @throws Exception 本机网络或临时存档操作失败
     */
    private static void playsOnline() throws Exception {
        Path database = Files.createTempFile("zuul-network-", ".db");
        Path clientLog = Files.createTempFile("zuul-network-client-", ".log");
        Process server = null;
        try {
            server = startJava(null, OnlineIntegrationTest.class.getName(), database.toString());
            int port = awaitPort(server);
            try (Client alice = new Client(port); Client bob = new Client(port)) {
                equal(null, alice.identify("register", "Alice", PASSWORD));
                equal(null, bob.identify("register", "Bob", PASSWORD));
                try (Client attempt = new Client(port)) {
                    check(attempt.identify("login", "Alice", "Wrong-test-password").contains("Invalid"),
                            "应拒绝错误口令");
                }
                try (Client attempt = new Client(port)) {
                    check(attempt.identify("login", "Alice", PASSWORD).contains("already connected"),
                            "同一账号不能同时上线两次");
                }
                String online = alice.command("who");
                check(online.contains("Alice -") && online.contains("Bob -"), "名单应包含两个在线账号");
                check(alice.command("take campus map").contains("Taken: campus map"), "首位玩家应能拾取地图");
                check(bob.command("take campus map").contains("No such item"), "地图拾取后其他玩家视图应同步");
                alice.command("go south");
                check(bob.command("who").contains("Alice - in a computing lab"), "名单应更新玩家位置");
                alice.command("quit");
                bob.command("quit");
            }
            stop(server);
            server = startJava(null, OnlineIntegrationTest.class.getName(), database.toString());
            port = awaitPort(server);
            Process client = startJava(clientLog, GameLauncher.class.getName(), "client",
                    InetAddress.getLoopbackAddress().getHostAddress(), Integer.toString(port), "Alice", "login");
            try {
                sendClientInput(client, "items\nquit\n");
                check(client.waitFor(15, TimeUnit.SECONDS), "终端客户端应能执行命令并退出");
                String output = new String(Files.readAllBytes(clientLog), StandardCharsets.UTF_8);
                equal(0, client.exitValue());
                check(output.contains("You are in a computing lab.") && output.contains("Carried items (Alice):")
                        && output.contains("campus map") && output.contains("Good bye."), "客户端退出前应显示恢复的位置和背包");
            } finally {
                stop(client);
            }
        } finally {
            if (server != null) {
                stop(server);
            }
            Files.deleteIfExists(clientLog);
            Files.deleteIfExists(database);
        }
    }

    /**
     * 使用临时证书验证 TLS 登录成功、主机名与证书不符时连接失败。
     *
     * @throws Exception 无法生成证书、启动测试进程或进行连接
     */
    private static void verifiesTlsIdentity() throws Exception {
        Path directory = Files.createTempDirectory("zuul-tls-");
        Path keyStore = directory.resolve("localhost.jks");
        Path database = directory.resolve("game.db");
        Path log = directory.resolve("process.log");
        Process server = null;
        try {
            Process keytool = new ProcessBuilder(jdkProgram("keytool"), "-genkeypair", "-alias", "localhost",
                    "-keystore", keyStore.toString(), "-storetype", "JKS", "-storepass", "zuul-test",
                    "-keypass", "zuul-test", "-keyalg", "RSA", "-keysize", "2048", "-dname", "CN=localhost",
                    "-ext", "SAN=dns:localhost", "-validity", "2", "-noprompt")
                    .redirectErrorStream(true).redirectOutput(log.toFile()).start();
            try {
                check(keytool.waitFor(20, TimeUnit.SECONDS) && keytool.exitValue() == 0, "应生成本次测试的证书");
            } finally {
                stop(keytool);
            }
            List<String> serverOptions = Arrays.asList("-Djavax.net.ssl.keyStore=" + keyStore,
                    "-Djavax.net.ssl.keyStorePassword=zuul-test");
            List<String> clientOptions = Arrays.asList("-Djavax.net.ssl.trustStore=" + keyStore,
                    "-Djavax.net.ssl.trustStorePassword=zuul-test");
            server = startJava(null, serverOptions, OnlineIntegrationTest.class.getName(), database.toString(), "--tls");
            String port = Integer.toString(awaitPort(server));
            Process client = startJava(log, clientOptions, GameLauncher.class.getName(),
                    "client", "localhost", port, "TlsScout", "register", "--tls");
            try {
                sendClientInput(client, "quit\n");
                check(client.waitFor(15, TimeUnit.SECONDS), "TLS 客户端应能注册并退出");
                equal(0, client.exitValue());
                check(new String(Files.readAllBytes(log), StandardCharsets.UTF_8).contains("Good bye."),
                        "TLS 连接应能执行游戏命令");
            } finally {
                stop(client);
            }
            Process mismatch = startJava(log, clientOptions, GameLauncher.class.getName(),
                    "client", "127.0.0.1", port, "TlsScout", "login", "--tls");
            try {
                check(mismatch.waitFor(15, TimeUnit.SECONDS), "主机名不符时应结束连接");
                equal(1, mismatch.exitValue());
                String output = new String(Files.readAllBytes(log), StandardCharsets.UTF_8);
                check(output.contains("subject alternative") && output.contains("127.0.0.1"),
                        "应因证书主机名不符而拒绝连接");
            } finally {
                stop(mismatch);
            }
        } finally {
            if (server != null) {
                stop(server);
            }
            Files.deleteIfExists(log);
            Files.deleteIfExists(database);
            Files.deleteIfExists(keyStore);
            Files.deleteIfExists(directory);
        }
    }

    /**
     * 为无控制台的测试客户端提供账号口令和命令。
     *
     * @param client 测试客户端
     * @param commands 要按行执行的游戏命令
     * @throws IOException 无法写入客户端输入
     */
    private static void sendClientInput(Process client, String commands) throws IOException {
        try (java.io.OutputStream input = client.getOutputStream()) {
            input.write((PASSWORD + "\n" + commands).getBytes(StandardCharsets.UTF_8));
        }
    }

    /**
     * 启动隔离的 Java 子进程，不使用当前终端的账号或游戏档案。
     *
     * @param log 接收子进程输出的临时文件，为 {@code null} 时通过管道读取
     * @param main Java 入口类
     * @param args 入口参数
     * @return 已启动的子进程
     * @throws IOException 无法启动 Java
     */
    private static Process startJava(Path log, String main, String... args) throws IOException {
        return startJava(log, java.util.Collections.emptyList(), main, args);
    }

    /**
     * 用独立 JVM 选项启动子进程。
     *
     * @param log 接收子进程输出的临时文件，为 {@code null} 时通过管道读取
     * @param options JVM 选项
     * @param main Java 入口类
     * @param args 入口参数
     * @return 已启动的子进程
     * @throws IOException 无法启动 Java
     */
    private static Process startJava(Path log, List<String> options, String main, String... args) throws IOException {
        List<String> command = new ArrayList<>(Arrays.asList(jdkProgram("java"), "-Dfile.encoding=UTF-8", "-cp",
                System.getProperty("java.class.path")));
        command.addAll(options);
        command.add(main);
        command.addAll(Arrays.asList(args));
        ProcessBuilder process = new ProcessBuilder(command).redirectErrorStream(true);
        if (log != null) {
            process.redirectOutput(log.toFile());
        }
        return process.start();
    }

    /**
     * 查找与当前测试 JVM 对应的 JDK 程序。
     *
     * @param name 程序名称
     * @return Java 或 keytool 的可执行路径
     */
    private static String jdkProgram(String name) {
        boolean windows = System.getProperty("os.name").startsWith("Windows");
        return Paths.get(System.getProperty("java.home"), "bin", name + (windows ? ".exe" : "")).toString();
    }

    /**
     * 等待服务输出已绑定端口。
     *
     * @param server 测试服务的子进程
     * @return 系统分配的端口号
     * @throws Exception 无法读取日志或等待被中断
     */
    private static int awaitPort(Process server) throws Exception {
        Pattern listening = Pattern.compile("^World of Zuul server listening on .+:(\\d+)\\r?\\n", Pattern.MULTILINE);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        ByteArrayOutputStream message = new ByteArrayOutputStream();
        java.io.InputStream output = server.getInputStream();
        byte[] buffer = new byte[1024];
        String text;
        do {
            int available = output.available();
            while (available > 0) {
                int count = output.read(buffer, 0, Math.min(available, buffer.length));
                if (count < 0) {
                    break;
                }
                message.write(buffer, 0, count);
                available = output.available();
            }
            text = message.toString("UTF-8");
            Matcher line = listening.matcher(text);
            if (line.find()) {
                return Integer.parseInt(line.group(1));
            }
            Thread.sleep(25);
        } while (server.isAlive() && System.nanoTime() < deadline);
        throw new AssertionError("Test server did not announce a port: " + text);
    }

    /**
     * 停止用例启动的子进程，等待文件句柄释放。
     *
     * @param process 测试所用的 Java 进程
     * @throws InterruptedException 等待结束时线程被中断
     */
    private static void stop(Process process) throws InterruptedException {
        if (process.isAlive()) {
            process.destroyForcibly();
            check(process.waitFor(5, TimeUnit.SECONDS), "测试进程应在清理时结束");
        }
    }

    /** 该类是只连接本机测试服务的协议客户端，便于并行控制两个玩家。 */
    private static final class Client implements AutoCloseable {
        private final Socket socket = new Socket();
        private final DataInputStream input;
        private final DataOutputStream output;

        /**
         * 连接测试服务。
         *
         * @param port 本机测试端口
         * @throws IOException 无法连接或设置读写流
         */
        Client(int port) throws IOException {
            try {
                socket.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 3000);
                socket.setSoTimeout(10000);
                input = new DataInputStream(socket.getInputStream());
                output = new DataOutputStream(socket.getOutputStream());
            } catch (IOException failure) {
                socket.close();
                throw failure;
            }
        }

        /**
         * 使用测试账号注册或登录。
         *
         * @param operation 注册或登录
         * @param name 测试账号名称
         * @param password 测试口令
         * @return 失败消息，成功时返回 {@code null}
         * @throws IOException 网络读写失败
         */
        String identify(String operation, String name, String password) throws IOException {
            output.writeUTF(operation);
            output.writeUTF(name);
            output.writeUTF(password);
            output.flush();
            if (!input.readBoolean()) {
                return input.readUTF();
            }
            check(response(false).contains("Welcome"), "连接成功后应收到欢迎信息");
            return null;
        }

        /**
         * 发送普通游戏命令并返回文本结果。
         *
         * @param command 一行游戏命令
         * @return 服务响应文本
         * @throws IOException 网络读写失败
         */
        String command(String command) throws IOException {
            output.writeUTF(command);
            output.flush();
            return response("quit".equals(command));
        }

        /**
         * 读取一帧来自测试服务器的结果。
         *
         * @param ending 预期是否结束会话
         * @return 响应文本
         * @throws IOException 无法读取响应
         */
        private String response(boolean ending) throws IOException {
            equal(ending, input.readBoolean());
            byte[] message = new byte[input.readInt()];
            input.readFully(message);
            return new String(message, StandardCharsets.UTF_8);
        }

        /** {@inheritDoc} */
        @Override
        public void close() throws IOException {
            socket.close();
        }
    }
}
