package cn.edu.whut.sept.zuul;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

import cn.edu.whut.sept.zuul.ExplorationProgress.Goal;

import static cn.edu.whut.sept.zuul.单元测试.check;
import static cn.edu.whut.sept.zuul.单元测试.equal;

/** 该类使用临时 SQLite 文件验证旧档迁移、奖励与进度的实际读写。 */
final class SqliteIntegrationTest {
    private static final LocalDate TEST_DATE = LocalDate.of(2026, 1, 15);

    /** 测试用例通过静态方法注册。 */
    private SqliteIntegrationTest() {
    }

    /**
     * 注册存档用例。
     *
     * @param suite 当前测试套件
     */
    static void run(单元测试 suite) {
        suite.run("I01 SQLite recreates world and player state", SqliteIntegrationTest::restoresWorldAndPlayer);
        suite.run("I02 SQLite upgrades a save without progress tables", SqliteIntegrationTest::upgradesOldSave);
        suite.run("I03 SQLite restores lab quest stages and achievement order", SqliteIntegrationTest::restoresLabQuest);
        suite.run("I04 SQLite rolls back a failed save", SqliteIntegrationTest::rollsBackSaveFailure);
    }

    /**
     * 重建存档服务和地图后核对房间、背包、负重、回退记录和字号。
     *
     * @throws Exception 创建或操作测试数据库失败
     */
    private static void restoresWorldAndPlayer() throws Exception {
        Path file = Files.createTempFile("zuul-round-trip-", ".db");
        try {
            SqliteGameStore store = new SqliteGameStore(file);
            CampusMap map = new CampusMap();
            GameState state = store.loadPlayer("Scout", map);
            equal(26, store.loadFontSize("Scout"));
            equal(Player.TransferResult.SUCCESS, state.player().take("campus map"));
            state.progress().collect("campus map");
            state.moveTo(map.room("lab"));
            state.player().increaseLimit(250);
            state.completeNewGoals(TEST_DATE, goal -> { });
            store.save(state, map);
            store.saveFontSize("Scout", 34);

            CampusMap reopenedMap = new CampusMap();
            SqliteGameStore reopened = new SqliteGameStore(file);
            reopened.loadWorld(reopenedMap);
            GameState saved = reopened.loadPlayer("Scout", reopenedMap);
            equal(reopenedMap.room("lab"), saved.getCurrentRoom());
            equal(Collections.singletonList(reopenedMap.start()), saved.history());
            equal(700, saved.player().limit());
            equal(30L, saved.player().weight());
            check(saved.player().carries("campus map"), "拾取的地图应恢复到背包");
            equal(null, reopenedMap.start().findItem("campus map"));
            equal(34, reopened.loadFontSize("Scout"));
            equal(26, reopened.loadFontSize("Other"));
            check(reopened.loadPlayer("Other", reopenedMap).player().inventory().isEmpty(), "背包数据按玩家区分");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    /**
     * 模拟无进度表的旧档，确认推定的旧任务只补发一次且日期保持未知。
     *
     * @throws Exception 创建或迁移测试数据库失败
     */
    private static void upgradesOldSave() throws Exception {
        Path file = Files.createTempFile("zuul-legacy-", ".db");
        try {
            executeSql(file, "CREATE TABLE players (name TEXT PRIMARY KEY, room TEXT NOT NULL, capacity INTEGER NOT NULL)",
                    "INSERT INTO players VALUES ('Legacy', 'lab', 650)");
            CampusMap map = new CampusMap();
            SqliteGameStore store = new SqliteGameStore(file);
            GameState state = store.loadPlayer("Legacy", map);
            equal(map.room("lab"), state.getCurrentRoom());
            equal(675, state.player().limit());
            check(state.progress().isComplete(Goal.VISIT_LAB), "旧存档中的当前位置应认定为已访问");
            equal(null, state.progress().completionDate(Goal.VISIT_LAB));
            store.save(state, map);
            // 上一版没有设置版本号，但可能已写入结算数据。
            executeSql(file, "PRAGMA user_version = 0");
            GameState reopened = new SqliteGameStore(file).loadPlayer("Legacy", map);
            equal(675, reopened.player().limit());
            equal(null, reopened.progress().completionDate(Goal.VISIT_LAB));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    /**
     * 核对接取、携带笔记和完成三个阶段都能恢复，成就顺序和日期随档案保存。
     *
     * @throws Exception 操作任务测试数据库失败
     */
    private static void restoresLabQuest() throws Exception {
        Path file = Files.createTempFile("zuul-lab-", ".db");
        try {
            CampusMap map = new CampusMap();
            SqliteGameStore store = new SqliteGameStore(file);
            GameState state = store.loadPlayer("Scout", map);
            state.moveTo(map.room("lab"));
            state.labQuest().dialogue(CampusPeople.at(state.getCurrentRoom()));
            state.completeNewGoals(TEST_DATE, goal -> { });
            store.save(state, map);
            state = new SqliteGameStore(file).loadPlayer("Scout", map);
            equal(LabQuest.Stage.SEARCHING, state.labQuest().stage());
            state.moveTo(map.room("theater"));
            equal(Player.TransferResult.SUCCESS, state.player().take("notebook"));
            store.save(state, map);

            state = new SqliteGameStore(file).loadPlayer("Scout", map);
            equal(LabQuest.Stage.RETURNING, state.labQuest().stage());
            state.moveTo(map.room("lab"));
            state.labQuest().deliver();
            state.moveTo(state.exit("south"));
            state.completeNewGoals(TEST_DATE, goal -> { });
            store.save(state, map);

            CampusMap reopenedMap = new CampusMap();
            SqliteGameStore reopened = new SqliteGameStore(file);
            reopened.loadWorld(reopenedMap);
            GameState saved = reopened.loadPlayer("Scout", reopenedMap);
            equal(LabQuest.Stage.COMPLETED, saved.labQuest().stage());
            equal(reopenedMap.room("exhibit"), saved.getCurrentRoom());
            equal(450, saved.player().limit());
            check(!saved.player().carries("notebook"), "交付后不应恢复到背包");
            equal(Arrays.asList(Goal.VISIT_LAB, Goal.FIRST_STEP, Goal.LAB_VISIT, Goal.EXHIBIT_VISITOR),
                    new ArrayList<>(saved.progress().completedGoals()));
            equal(TEST_DATE, saved.progress().completionDate(Goal.EXHIBIT_VISITOR));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    /**
     * 模拟目标结算表写入失败，验证已经写入的玩家和世界状态一并回滚。
     *
     * @throws Exception 操作测试数据库失败
     */
    private static void rollsBackSaveFailure() throws Exception {
        Path file = Files.createTempFile("zuul-save-rollback-", ".db");
        try {
            CampusMap map = new CampusMap();
            SqliteGameStore store = new SqliteGameStore(file);
            GameState state = store.loadPlayer("Scout", map);
            store.save(state, map);
            executeSql(file, "CREATE TRIGGER test_save_failure BEFORE INSERT ON completed_goals "
                    + "BEGIN SELECT RAISE(ABORT, 'test save failure'); END");
            equal(Player.TransferResult.SUCCESS, state.player().take("campus map"));
            state.progress().collect("campus map");
            state.moveTo(map.room("lab"));
            state.completeNewGoals(TEST_DATE, goal -> { });
            try {
                store.save(state, map);
                throw new AssertionError("应报告已模拟的写入失败");
            } catch (SQLException expected) {
                check(expected.getMessage().contains("test save failure"), "应报告失败的实际原因");
            }
            CampusMap reopenedMap = new CampusMap();
            store.loadWorld(reopenedMap);
            GameState saved = store.loadPlayer("Scout", reopenedMap);
            equal(reopenedMap.start(), saved.getCurrentRoom());
            equal(400, saved.player().limit());
            check(saved.player().inventory().isEmpty(), "事务失败后背包应保留旧内容");
            check(reopenedMap.start().findItem("campus map") != null, "地图物品也应一并回滚");
            check(saved.progress().completedGoals().isEmpty(), "已结算目标也应一并回滚");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    /**
     * 在用例的临时数据库中搭建测试场景。
     *
     * @param file 临时数据库
     * @param statements 要顺序执行的测试 SQL
     * @throws SQLException 无法执行测试 SQL
     */
    private static void executeSql(Path file, String... statements) throws SQLException {
        try (Connection db = DriverManager.getConnection("jdbc:sqlite:" + file);
                Statement sql = db.createStatement()) {
            for (String statement : statements) {
                sql.execute(statement);
            }
        }
    }
}
