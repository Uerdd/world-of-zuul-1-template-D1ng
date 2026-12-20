package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.PrintStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLServerSocketFactory;

/** 该类是多人游戏服务端，管理连接、登录及共享校园地图。 */
final class OnlineServer {
    private final SqliteGameStore store;
    private final CampusMap world = new CampusMap();
    private final Map<String, GameState> online = new TreeMap<>();
    private final ThreadPoolExecutor clients = new ThreadPoolExecutor(0, 16, 30, TimeUnit.SECONDS,
            new SynchronousQueue<>());
    private boolean storageFailed;

    /**
     * 加载持久化的校园地图并保存初始物品分布。
     *
     * @param store 多人游戏的存档和账号存储
     * @throws SQLException 无法加载或保存校园地图
     */
    OnlineServer(SqliteGameStore store) throws SQLException {
        this.store = store;
        store.loadWorld(world);
        // 即使第一位玩家未执行命令，重启也会使用同一份初始物品分布。
        store.saveWorld(world);
    }

    /**
     * 同时接受多个连接，普通连接只在回环地址上监听。
     *
     * @param port 服务端监听的 TCP 端口
     * @param tls 是否使用 TLS 接受连接
     * @throws IOException 无法监听端口、接受或关闭连接
     */
    void serve(int port, boolean tls) throws IOException {
        try (ServerSocket server = tls ? SSLServerSocketFactory.getDefault().createServerSocket()
                : new ServerSocket()) {
            server.bind(tls ? new InetSocketAddress(port)
                    : new InetSocketAddress(InetAddress.getLoopbackAddress(), port));
            System.out.println("World of Zuul server listening on " + server.getLocalSocketAddress());
            while (true) {
                Socket client = server.accept();
                try {
                    clients.execute(() -> handle(client));
                } catch (RejectedExecutionException full) {
                    client.close();
                }
            }
        } finally {
            clients.shutdown();
        }
    }

    /**
     * 登录后运行该客户端的命令会话。
     *
     * @param client 服务器接受的客户端套接字
     */
    private void handle(Socket client) {
        String name = null;
        try (Socket connection = client;
                DataInputStream input = new DataInputStream(connection.getInputStream());
                DataOutputStream output = new DataOutputStream(connection.getOutputStream())) {
            connection.setSoTimeout(30_000);
            String operation = input.readUTF();
            String requestedName = input.readUTF();
            char[] password = input.readUTF().toCharArray();
            String result;
            try {
                result = authenticate(operation, requestedName, password);
            } finally {
                Arrays.fill(password, '\0');
            }
            if (!result.isEmpty()) {
                output.writeBoolean(false);
                output.writeUTF(result);
                return;
            }

            GameState state = join(requestedName);
            if (state == null) {
                output.writeBoolean(false);
                output.writeUTF("This player is already connected or storage is unavailable.");
                return;
            }
            name = requestedName;
            connection.setSoTimeout(15 * 60_000);
            output.writeBoolean(true);
            play(state, input, output);
        } catch (EOFException ignored) {
            // 客户端关闭连接，已完成的命令此前已保存。
        } catch (IOException | SQLException | GeneralSecurityException error) {
            System.err.println("Game connection ended: " + error.getMessage());
        } finally {
            if (name != null) {
                leave(name);
            }
        }
    }

    /**
     * 验证账号或者为新玩家注册账号。
     *
     * @param operation 客户端请求的操作，可为 {@code register} 或 {@code login}
     * @param name 玩家账号名
     * @param password 玩家输入的口令
     * @return 验证通过时返回空字符串，否则返回发送给玩家的错误提示
     * @throws SQLException 无法查询或写入账号记录
     * @throws GeneralSecurityException 无法生成或验证口令记录
     */
    private String authenticate(String operation, String name, char[] password)
            throws SQLException, GeneralSecurityException {
        if (!name.matches("[A-Za-z0-9_-]{1,24}") || password.length < 8 || password.length > 128) {
            return "Use a 1-24 character username and an 8-128 character password.";
        }
        if ("register".equals(operation)) {
            AccountSecret secret = AccountSecret.create(password);
            return store.addAccount(name, secret.salt(), secret.verifier()) ? "" : "Name is already in use.";
        }
        if ("login".equals(operation)) {
            Optional<AccountSecret> secret = store.account(name);
            return secret.isPresent() && secret.get().matches(password) ? "" : "Invalid username or password.";
        }
        return "Unsupported login operation.";
    }

    /**
     * 登记在线玩家并读取其独立状态。
     *
     * @param name 已通过账号验证的玩家名
     * @return 玩家状态，已在线或存储不可用时返回 {@code null}
     * @throws SQLException 无法读取玩家进度
     */
    private synchronized GameState join(String name) throws SQLException {
        if (storageFailed || online.containsKey(name)) {
            return null;
        }
        GameState state = store.loadPlayer(name, world);
        online.put(name, state);
        return state;
    }

    /**
     * 释放玩家的在线会话。
     *
     * @param name 要从在线名单中移除的玩家名
     */
    private synchronized void leave(String name) { online.remove(name); }

    /**
     * 使用同一套命令注册表，附加多人模式的在线玩家指令。
     *
     * @param state 当前客户端对应的玩家状态
     * @param input 用于读取客户端命令的输入流
     * @param output 用于发送游戏消息的输出流
     * @throws IOException 无法读写游戏消息
     */
    private void play(GameState state, DataInputStream input, DataOutputStream output) throws IOException {
        ByteArrayOutputStream messages = new ByteArrayOutputStream();
        try (PrintStream view = new PrintStream(messages, true, "UTF-8")) {
            CommandWords registry = Main.createCommands(state, view);
            registry.register("who", command -> {
                if (!command.getArguments().isEmpty()) {
                    view.println("Usage: who");
                } else {
                    online.forEach((name, other) ->
                            view.println(name + " - " + other.getCurrentRoom().getShortDescription()));
                }
                return false;
            });
            GameSession game = new GameSession(state, registry, view);
            synchronized (this) {
                game.welcome();
            }
            send(output, false, messages);
            while (true) {
                String line = input.readUTF();
                boolean finished = executeAndSave(state, game, view, line);
                send(output, finished, messages);
                if (finished) {
                    return;
                }
            }
        }
    }

    /**
     * 按顺序执行命令，再以同一事务保存玩家和共享物品。
     *
     * @param state 待保存的玩家状态
     * @param game 用于处理命令的会话
     * @param view 当前会话的消息输出流
     * @param line 客户端发送的一行命令
     * @return 玩家退出或存储故障要求结束会话时返回 {@code true}
     */
    private synchronized boolean executeAndSave(GameState state, GameSession game, PrintStream view, String line) {
        if (storageFailed) {
            view.println("The server storage is unavailable. Reconnect after the server restarts.");
            return true;
        }
        boolean finished = game.execute(line);
        try {
            store.save(state, world);
        } catch (SQLException error) {
            storageFailed = true;
            view.println("The command could not be saved. The server must restart.");
            System.err.println("Failed to save multiplayer state: " + error.getMessage());
            return true;
        }
        if (finished) {
            game.goodbye();
        }
        return finished;
    }

    /**
     * 使用长度标记传送一次命令的完整 UTF-8 输出。
     *
     * @param output 用于向客户端发送消息的输出流
     * @param finished 该消息是否标记会话结束
     * @param messages 待发送的消息缓冲区，发送成功后清空
     * @throws IOException 无法向客户端写出完整消息
     */
    private void send(DataOutputStream output, boolean finished, ByteArrayOutputStream messages) throws IOException {
        byte[] content = messages.toByteArray();
        output.writeBoolean(finished);
        output.writeInt(content.length);
        output.write(content);
        output.flush();
        messages.reset();
    }
}
