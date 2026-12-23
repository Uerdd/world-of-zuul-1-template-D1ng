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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 该类是基于 SQLite 的存档实现，负责保存地图物品、玩家进度、界面设置及账号记录。 */
final class SqliteGameStore implements GameStore {
    private static final int SCHEMA_VERSION = 2;
    private final String url;

    /**
     * 打开指定数据库，并创建缺少的数据表。
     *
     * @param file SQLite 数据库文件路径
     * @throws IOException 无法创建数据库的父目录
     * @throws SQLException 无法打开数据库或创建数据表
     */
    SqliteGameStore(Path file) throws IOException, SQLException {
        Path absolute = file.toAbsolutePath().normalize();
        Files.createDirectories(absolute.getParent());
        url = "jdbc:sqlite:" + absolute;
        initializeSchema();
    }

    /**
     * 为新存档创建数据表，并将早期未标版本的存档升级到当前版本。
     *
     * @throws SQLException 无法初始化存档或存档版本高于程序支持的版本
     */
    private void initializeSchema() throws SQLException {
        try (Connection db = open(); Statement sql = db.createStatement()) {
            // 先取得写锁，再读取版本，避免两个游戏进程同时升级同一份存档。
            sql.execute("BEGIN IMMEDIATE");
            try {
                int version;
                try (ResultSet row = sql.executeQuery("PRAGMA user_version")) {
                    if (!row.next()) {
                        throw new SQLException("Save schema version is unavailable");
                    }
                    version = row.getInt(1);
                }
                if (version > SCHEMA_VERSION) {
                    throw new SQLException("Unsupported save schema version: " + version);
                }
                migrateSchema(sql, version);
                sql.execute("COMMIT");
            } catch (SQLException failure) {
                try {
                    sql.execute("ROLLBACK");
                } catch (SQLException rollbackError) {
                    failure.addSuppressed(rollbackError);
                }
                throw failure;
            }
        }
    }

    /**
     * 按版本补齐所需的数据表，保留早期版本已经写入的记录。
     *
     * @param sql 当前升级事务中的 SQL 语句
     * @param version 数据库原来的版本，未标版本的存档为 0
     * @throws SQLException 无法创建数据表或更新版本
     */
    private void migrateSchema(Statement sql, int version) throws SQLException {
        if (version < 1) {
            sql.execute("CREATE TABLE IF NOT EXISTS world (id INTEGER PRIMARY KEY)");
            sql.execute("CREATE TABLE IF NOT EXISTS players (name TEXT PRIMARY KEY, room TEXT NOT NULL, capacity INTEGER NOT NULL)");
            sql.execute("CREATE TABLE IF NOT EXISTS history (name TEXT NOT NULL, position INTEGER NOT NULL, room TEXT NOT NULL, PRIMARY KEY(name, position))");
            sql.execute("CREATE TABLE IF NOT EXISTS items (kind TEXT NOT NULL, owner TEXT NOT NULL, position INTEGER NOT NULL, name TEXT NOT NULL, description TEXT NOT NULL, weight INTEGER NOT NULL, bonus INTEGER NOT NULL, PRIMARY KEY(kind, owner, position))");
            sql.execute("CREATE TABLE IF NOT EXISTS settings (name TEXT PRIMARY KEY, font_size INTEGER NOT NULL)");
            sql.execute("CREATE TABLE IF NOT EXISTS accounts (name TEXT PRIMARY KEY, salt BLOB NOT NULL, verifier BLOB NOT NULL)");
        }
        if (version < 2) {
            sql.execute("CREATE TABLE IF NOT EXISTS progress (name TEXT NOT NULL, category TEXT NOT NULL, item TEXT NOT NULL, PRIMARY KEY(name, category, item))");
            sql.execute("CREATE TABLE IF NOT EXISTS completed_goals (name TEXT NOT NULL, goal TEXT NOT NULL, completed_on TEXT, PRIMARY KEY(name, goal))");
            sql.execute("PRAGMA user_version = " + SCHEMA_VERSION);
        }
    }

    /**
     * 打开一个 JDBC 连接。
     *
     * @return 由调用方负责关闭的数据库连接
     * @throws SQLException 无法连接到数据库
     */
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
            // 在同一次读取中取得负重和已结算目标，避免读到不同次保存的数据。
            db.setAutoCommit(false);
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
            // 旧存档已有房间、回退历史及背包，可以据此恢复确定发生过的探索行为。
            ExplorationProgress progress = state.progress();
            progress.visit(map.start());
            history.forEach(progress::visit);
            player.inventory().forEach(item -> progress.collect(item.getName()));
            readProgress(db, name, progress);
            readCompletedGoals(db, name, progress);
            // 旧存档可认定已达成的目标会补发奖励，但不能推定原始解锁日期。
            state.completeNewGoals(null, goal -> { });
            return state;
        }
    }

    /** {@inheritDoc} */
    @Override
    public void save(GameState state, CampusMap map) throws SQLException {
        Player player = state.player();
        try (Connection db = open()) {
            // 玩家与地图的物品一起提交，避免一次拾取在存档里只更新其中一处。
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
                writeProgress(db, player.name(), state.progress());
                writeCompletedGoals(db, player.name(), state.progress());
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

    /**
     * 保存地图的物品分布，供多人服务在重启时恢复。
     *
     * @param map 待保存的校园地图
     * @throws SQLException 无法保存地图物品
     */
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

    /**
     * 在当前事务中保存各房间的物品。
     *
     * @param db 当前事务使用的数据库连接
     * @param map 待保存的校园地图
     * @throws SQLException 无法写入地图存档标记或物品
     */
    private void writeWorld(Connection db, CampusMap map) throws SQLException {
        try (Statement sql = db.createStatement()) {
            sql.executeUpdate("INSERT OR IGNORE INTO world VALUES (1)");
        }
        for (String id : map.ids()) {
            writeItems(db, "room", id, map.room(id).getItems());
        }
    }

    /**
     * 读取用于恢复任务和成就的探索记录。
     *
     * @param db 玩家存档使用的数据库连接
     * @param name 玩家账号名
     * @param progress 接收存档记录的探索进度
     * @throws SQLException 无法读取探索进度
     */
    private void readProgress(Connection db, String name, ExplorationProgress progress) throws SQLException {
        try (PreparedStatement query = db.prepareStatement(
                "SELECT category, item FROM progress WHERE name = ?")) {
            query.setString(1, name);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    ExplorationProgress.Activity activity = ExplorationProgress.Activity.valueOf(rows.getString(1));
                    progress.record(activity, rows.getString(2));
                }
            }
        }
    }

    /**
     * 在当前事务中保存玩家的探索记录，重复保存同一条记录时自动跳过。
     *
     * @param db 当前事务使用的数据库连接
     * @param name 玩家账号名
     * @param progress 当前探索记录
     * @throws SQLException 无法保存探索进度记录
     */
    private void writeProgress(Connection db, String name, ExplorationProgress progress)
            throws SQLException {
        try (PreparedStatement insert = db.prepareStatement("INSERT OR IGNORE INTO progress VALUES (?, ?, ?)")) {
            insert.setString(1, name);
            for (ExplorationProgress.Activity activity : ExplorationProgress.Activity.values()) {
                insert.setString(2, activity.name());
                for (String item : progress.records(activity)) {
                    insert.setString(3, item);
                    insert.addBatch();
                }
            }
            insert.executeBatch();
        }
    }

    /**
     * 读取已结算的目标和记录日期。
     *
     * @param db 当前读取事务的数据库连接
     * @param name 玩家名
     * @param progress 接收目标记录的探索进度
     * @throws SQLException 无法读取目标记录
     */
    private void readCompletedGoals(Connection db, String name, ExplorationProgress progress) throws SQLException {
        try (PreparedStatement query = db.prepareStatement(
                "SELECT goal, completed_on FROM completed_goals WHERE name = ? ORDER BY rowid")) {
            query.setString(1, name);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    ExplorationProgress.Goal goal = ExplorationProgress.Goal.valueOf(rows.getString(1));
                    String date = rows.getString(2);
                    progress.restoreCompleted(goal, date == null ? null : LocalDate.parse(date));
                }
            }
        }
    }

    /**
     * 在更新玩家负重的同一事务中保存已结算目标，保留首次达成日期。
     *
     * @param db 当前保存事务的数据库连接
     * @param name 玩家名
     * @param progress 待保存的探索进度
     * @throws SQLException 无法写入目标记录
     */
    private void writeCompletedGoals(Connection db, String name, ExplorationProgress progress) throws SQLException {
        try (PreparedStatement insert = db.prepareStatement(
                "INSERT OR IGNORE INTO completed_goals (name, goal, completed_on) VALUES (?, ?, ?)")) {
            insert.setString(1, name);
            for (ExplorationProgress.Goal goal : progress.completedGoals()) {
                LocalDate date = progress.completionDate(goal);
                insert.setString(2, goal.name());
                insert.setString(3, date == null ? null : date.toString());
                insert.addBatch();
            }
            insert.executeBatch();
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

    /**
     * 保存首次注册的账号。
     *
     * @param name 待注册的账号名
     * @param salt 该账号的盐值
     * @param verifier 该账号的口令验证值
     * @return 注册成功时返回 {@code true}，名称已被使用时返回 {@code false}
     * @throws SQLException 无法写入账号记录
     */
    boolean addAccount(String name, byte[] salt, byte[] verifier) throws SQLException {
        try (Connection db = open(); PreparedStatement insert = db.prepareStatement(
                "INSERT OR IGNORE INTO accounts VALUES (?, ?, ?)")) {
            insert.setString(1, name);
            insert.setBytes(2, salt);
            insert.setBytes(3, verifier);
            return insert.executeUpdate() == 1;
        }
    }

    /**
     * 读取用于验证密码的账号记录。
     *
     * @param name 要查询的账号名
     * @return 账号存在时返回其验证记录，否则返回空的 {@link Optional}
     * @throws SQLException 无法查询账号记录
     */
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

    /**
     * 读取房间或背包的物品。
     *
     * @param db 用于查询存档的数据库连接
     * @param kind 容器类型，{@code room} 表示房间，{@code player} 表示背包
     * @param owner 房间编号或玩家名
     * @return 按原顺序读取的物品清单
     * @throws SQLException 无法读取物品存档
     */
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

    /**
     * 在当前事务中替换容器的物品清单。
     *
     * @param db 当前事务使用的数据库连接
     * @param kind 容器类型，{@code room} 表示房间，{@code player} 表示背包
     * @param owner 房间编号或玩家名
     * @param items 按保存顺序排列的物品
     * @throws SQLException 无法删除旧物品记录或写入新记录
     */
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
