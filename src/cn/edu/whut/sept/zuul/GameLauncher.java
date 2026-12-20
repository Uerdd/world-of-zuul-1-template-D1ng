package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.util.Arrays;
import javax.swing.SwingUtilities;

/** 该类是数据库模式的启动入口，负责选择多人服务、客户端或单机窗口。 */
public final class GameLauncher {
    /** 该启动类仅通过静态方法使用。 */
    private GameLauncher() { }

    /**
     * 启动指定模式。
     *
     * @param args 模式、地址、玩家名和可选的 TLS 标记
     */
    public static void main(String[] args) {
        try {
            launch(args);
        } catch (IOException | SQLException | IllegalArgumentException error) {
            System.err.println("Could not start or continue the game: " + error.getMessage());
            System.exit(1);
        }
    }

    /**
     * 根据命令行参数选择应用入口。
     *
     * @param args 运行模式和对应参数
     * @throws IOException 无法打开数据库目录或建立连接
     * @throws SQLException 无法读取或初始化存档
     */
    private static void launch(String[] args) throws IOException, SQLException {
        if (args.length == 0 || (args.length == 1 && "--tls".equals(args[0]))) {
            throw new IllegalArgumentException("Choose gui, server, or client.");
        }
        boolean tls = "--tls".equals(args[args.length - 1]);
        String[] options = tls ? Arrays.copyOf(args, args.length - 1) : args;
        switch (options[0]) {
            case "gui":
                if (tls || options.length != 2) {
                    throw new IllegalArgumentException("Usage: gui <name>");
                }
                String name = options[1];
                if (name.trim().isEmpty() || name.length() > 40) {
                    throw new IllegalArgumentException("Choose a nonempty name of up to 40 characters.");
                }
                SqliteGameStore store = new SqliteGameStore(profilePath(name));
                CampusMap map = new CampusMap();
                store.loadWorld(map);
                GameState state = store.loadPlayer(name, map);
                int fontSize = store.loadFontSize(name);
                SwingUtilities.invokeLater(() -> new SwingGameView(store, map, state, fontSize).show());
                break;
            case "server":
                if (options.length != 2) {
                    throw new IllegalArgumentException("Usage: server <port> [--tls]");
                }
                new OnlineServer(new SqliteGameStore(Paths.get("data", "multiplayer.db")))
                        .serve(port(options[1]), tls);
                break;
            case "client":
                if (options.length != 5 || (!"login".equals(options[4]) && !"register".equals(options[4]))) {
                    throw new IllegalArgumentException("Usage: client <host> <port> <name> <register|login> [--tls]");
                }
                OnlineClient.run(options[1], port(options[2]), options[3], "register".equals(options[4]), tls);
                break;
            default:
                throw new IllegalArgumentException("Unknown mode: " + options[0]);
        }
    }

    /**
     * 为每位本地玩家分配独立的数据库，避免不同玩家共用物品。
     *
     * @param name 本地玩家名
     * @return 只含十六进制字符的档案路径
     */
    private static Path profilePath(String name) {
        byte[] bytes = name.getBytes(StandardCharsets.UTF_8);
        StringBuilder file = new StringBuilder();
        for (byte value : bytes) {
            file.append(Character.forDigit((value & 0xff) >>> 4, 16));
            file.append(Character.forDigit(value & 0xf, 16));
        }
        return Paths.get("data", "profiles", file + ".db");
    }

    /**
     * 校验用于多人连接的 TCP 端口。
     *
     * @param value 命令行传入的端口文本
     * @return 介于 1 和 65535 之间的端口号
     * @throws IllegalArgumentException 端口文本无法解析或端口号超出范围
     */
    private static int port(String value) {
        int port = Integer.parseInt(value);
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Port must be between 1 and 65535.");
        }
        return port;
    }
}
