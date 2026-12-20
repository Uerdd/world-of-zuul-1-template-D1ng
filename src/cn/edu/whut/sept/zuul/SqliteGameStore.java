package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 该类使用 SQLite 保存地图物品、玩家进度、界面设置及账号记录。 */
final class SqliteGameStore implements GameStore {
    private final String url;

    /** 打开指定数据库，并创建缺少的数据表。 */
    SqliteGameStore(Path file) throws IOException, SQLException {
        Path absolute = file.toAbsolutePath().normalize();
        Files.createDirectories(absolute.getParent());
        url = "jdbc:sqlite:" + absolute;
        try (Connection db = open(); Statement sql = db.createStatement()) {
            sql.execute("CREATE TABLE IF NOT EXISTS world (id INTEGER PRIMARY KEY)");
            sql.execute("CREATE TABLE IF NOT EXISTS players (name TEXT PRIMARY KEY, room TEXT NOT NULL, capacity INTEGER NOT NULL)");
            sql.execute("CREATE TABLE IF NOT EXISTS history (name TEXT NOT NULL, position INTEGER NOT NULL, room TEXT NOT NULL, PRIMARY KEY(name, position))");
            sql.execute("CREATE TABLE IF NOT EXISTS items (kind TEXT NOT NULL, owner TEXT NOT NULL, position INTEGER NOT NULL, name TEXT NOT NULL, description TEXT NOT NULL, weight INTEGER NOT NULL, bonus INTEGER NOT NULL, PRIMARY KEY(kind, owner, position))");
            sql.execute("CREATE TABLE IF NOT EXISTS settings (name TEXT PRIMARY KEY, font_size INTEGER NOT NULL)");
            sql.execute("CREATE TABLE IF NOT EXISTS accounts (name TEXT PRIMARY KEY, salt BLOB NOT NULL, verifier BLOB NOT NULL)");
        }
    }

    /** 打开一个 JDBC 连接。 */
    private Connection open() throws SQLException { return DriverManager.getConnection(url); }

    /** {@inheritDoc} */
    @Override
    public void loadWorld(CampusMap map) throws SQLException {
        try (Connection db = open(); Statement sql = db.createStatement();
                ResultSet saved = sql.executeQuery("SELECT id FROM world WHERE id = 1")) {
            if (saved.next()) {
                for (String id : map.ids()) {
                    map.room(id).restoreItems(readItems(db, "room", id));
                }
            }
        }
    }

    /** {@inheritDoc} */
    @Override
    public GameState loadPlayer(String name, CampusMap map) throws SQLException {
        try (Connection db = open(); PreparedStatement query = db.prepareStatement(
                "SELECT room, capacity FROM players WHERE name = ?")) {
            query.setString(1, name);
            String roomId;
            int limit;
            try (ResultSet saved = query.executeQuery()) {
                if (!saved.next()) {
                    return new GameState(new Player(name, map.start()));
                }
                roomId = saved.getString(1);
                limit = saved.getInt(2);
            }
            Player player = new Player(name, map.room(roomId), limit, readItems(db, "player", name));
            GameState state = new GameState(player);
            List<Room> history = new ArrayList<>();
            try (PreparedStatement moves = db.prepareStatement(
                    "SELECT room FROM history WHERE name = ? ORDER BY position")) {
                moves.setString(1, name);
                try (ResultSet found = moves.executeQuery()) {
                    while (found.next()) {
                        history.add(map.room(found.getString(1)));
                    }
                }
            }
            state.restoreHistory(history);
            return state;
        }
    }

    /** {@inheritDoc} */
    @Override
    public void save(GameState state, CampusMap map) throws SQLException {
        Player player = state.player();
        try (Connection db = open()) {
            db.setAutoCommit(false);
            try (PreparedStatement record = db.prepareStatement(
                    "INSERT OR REPLACE INTO players VALUES (?, ?, ?)");
                    PreparedStatement clear = db.prepareStatement("DELETE FROM history WHERE name = ?");
                    PreparedStatement move = db.prepareStatement("INSERT INTO history VALUES (?, ?, ?)")) {
                record.setString(1, player.name());
                record.setString(2, map.id(player.room()));
                record.setInt(3, player.limit());
                record.executeUpdate();
                clear.setString(1, player.name());
                clear.executeUpdate();
                int position = 0;
                for (Room room : state.history()) {
                    move.setString(1, player.name());
                    move.setInt(2, position++);
                    move.setString(3, map.id(room));
                    move.addBatch();
                }
                move.executeBatch();
                writeItems(db, "player", player.name(), player.inventory());
                writeWorld(db, map);
                db.commit();
            } catch (SQLException | RuntimeException failure) {
                try {
                    db.rollback();
                } catch (SQLException rollbackError) {
                    failure.addSuppressed(rollbackError);
                }
                throw failure;
            }
        }
    }

    /** 保存地图的初始分布，供多人服务在重启时恢复。 */
    void saveWorld(CampusMap map) throws SQLException {
        try (Connection db = open()) {
            db.setAutoCommit(false);
            try {
                writeWorld(db, map);
                db.commit();
            } catch (SQLException failure) {
                try {
                    db.rollback();
                } catch (SQLException rollbackError) {
                    failure.addSuppressed(rollbackError);
                }
                throw failure;
            }
        }
    }

    /** 在当前事务中保存各房间的物品。 */
    private void writeWorld(Connection db, CampusMap map) throws SQLException {
        try (Statement sql = db.createStatement()) {
            sql.executeUpdate("INSERT OR IGNORE INTO world VALUES (1)");
        }
        for (String id : map.ids()) {
            writeItems(db, "room", id, map.room(id).getItems());
        }
    }

    /** {@inheritDoc} */
    @Override
    public int loadFontSize(String name) throws SQLException {
        try (Connection db = open(); PreparedStatement query = db.prepareStatement(
                "SELECT font_size FROM settings WHERE name = ?")) {
            query.setString(1, name);
            try (ResultSet saved = query.executeQuery()) {
                return saved.next() ? saved.getInt(1) : DEFAULT_FONT_SIZE;
            }
        }
    }

    /** {@inheritDoc} */
    @Override
    public void saveFontSize(String name, int size) throws SQLException {
        try (Connection db = open(); PreparedStatement update = db.prepareStatement(
                "INSERT OR REPLACE INTO settings VALUES (?, ?)")) {
            update.setString(1, name);
            update.setInt(2, size);
            update.executeUpdate();
        }
    }

    /** 保存首次注册的账号，名称已被使用时返回 false。 */
    boolean addAccount(String name, byte[] salt, byte[] verifier) throws SQLException {
        try (Connection db = open(); PreparedStatement insert = db.prepareStatement(
                "INSERT OR IGNORE INTO accounts VALUES (?, ?, ?)")) {
            insert.setString(1, name);
            insert.setBytes(2, salt);
            insert.setBytes(3, verifier);
            return insert.executeUpdate() == 1;
        }
    }

    /** 读取用于验证密码的账号记录。 */
    Optional<AccountSecret> account(String name) throws SQLException {
        try (Connection db = open(); PreparedStatement query = db.prepareStatement(
                "SELECT salt, verifier FROM accounts WHERE name = ?")) {
            query.setString(1, name);
            try (ResultSet row = query.executeQuery()) {
                return row.next() ? Optional.of(new AccountSecret(row.getBytes(1), row.getBytes(2)))
                        : Optional.empty();
            }
        }
    }

    /** 读取房间或背包的物品。 */
    private List<Item> readItems(Connection db, String kind, String owner) throws SQLException {
        List<Item> items = new ArrayList<>();
        try (PreparedStatement query = db.prepareStatement(
                "SELECT name, description, weight, bonus FROM items WHERE kind = ? AND owner = ? ORDER BY position")) {
            query.setString(1, kind);
            query.setString(2, owner);
            try (ResultSet row = query.executeQuery()) {
                while (row.next()) {
                    items.add(new Item(row.getString(1), row.getString(2), row.getInt(3), row.getInt(4)));
                }
            }
        }
        return items;
    }

    /** 在当前事务中替换容器的物品清单。 */
    private void writeItems(Connection db, String kind, String owner, List<Item> items) throws SQLException {
        try (PreparedStatement clear = db.prepareStatement("DELETE FROM items WHERE kind = ? AND owner = ?");
                PreparedStatement insert = db.prepareStatement("INSERT INTO items VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            clear.setString(1, kind);
            clear.setString(2, owner);
            clear.executeUpdate();
            int position = 0;
            for (Item item : items) {
                insert.setString(1, kind);
                insert.setString(2, owner);
                insert.setInt(3, position++);
                insert.setString(4, item.getName());
                insert.setString(5, item.getDescription());
                insert.setInt(6, item.getWeightGrams());
                insert.setInt(7, item.capacityBonus());
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }
}
