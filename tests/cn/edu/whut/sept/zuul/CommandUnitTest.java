package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static cn.edu.whut.sept.zuul.单元测试.check;
import static cn.edu.whut.sept.zuul.单元测试.equal;
import static cn.edu.whut.sept.zuul.单元测试.expectException;

/** 该类是命令解析、注册和处理器的单元测试。 */
final class CommandUnitTest {
    /** 测试用例通过静态方法注册。 */
    private CommandUnitTest() {
    }

    /**
     * 注册直接调用解析器、注册表和各处理器的用例。
     *
     * @param suite 当前测试套件
     */
    static void run(单元测试 suite) {
        suite.run("C01 parser preserves multiword item arguments", CommandUnitTest::parsesMultiwordItem);
        suite.run("C02 parser accepts blank input", CommandUnitTest::parsesBlankInput);
        suite.run("C03 command protects its argument list", CommandUnitTest::protectsArguments);
        suite.run("C04 registry preserves handler and registration order", CommandUnitTest::findsRegisteredHandlers);
        suite.run("C05 registry rejects duplicate registration", CommandUnitTest::rejectsDuplicate);
        suite.run("C06 invalid go leaves location and history intact", CommandUnitTest::rejectsInvalidMove);
        suite.run("C07 look and items show correct weights", CommandUnitTest::displaysItemWeights);
        suite.run("C08 talk rejects a person in another room", CommandUnitTest::rejectsAbsentPerson);
        suite.run("C09 give rejects incorrect arguments", CommandUnitTest::rejectsWrongDeliveryItem);
        suite.run("C10 session dispatches through an injected handler", CommandUnitTest::dispatchesRegisteredAction);
        suite.run("C11 game stops at end of injected input", CommandUnitTest::stopsAtEndOfInput);
        suite.run("C12 game propagates a read failure", CommandUnitTest::propagatesReadFailure);
        suite.run("C13 quests and give agree when delivery is blocked", CommandUnitTest::matchesBlockedDeliveryHints);
    }

    /** 使用空白分隔的多词物品名验证原有参数顺序。 */
    private static void parsesMultiwordItem() {
        Command command = new Parser().parse("  take\t campus  map  ");
        equal("take", command.getCommandWord());
        equal(Arrays.asList("campus", "map"), command.getArguments());
    }

    /** 空白输入应产生空命令及空参数列表。 */
    private static void parsesBlankInput() {
        Command command = new Parser().parse(" \t ");
        equal(null, command.getCommandWord());
        equal(Collections.emptyList(), command.getArguments());
    }

    /** 构造后改变原列表和尝试改变公开列表都不能改写命令。 */
    private static void protectsArguments() {
        List<String> words = new ArrayList<>(Arrays.asList("east"));
        Command command = new Command("go", words);
        words.set(0, "west");
        equal(Collections.singletonList("east"), command.getArguments());
        expectException(UnsupportedOperationException.class, () -> command.getArguments().add("extra"));
    }

    /** 查找应返回同一个处理器，帮助列表的顺序以注册顺序为准。 */
    private static void findsRegisteredHandlers() {
        CommandWords words = new CommandWords();
        GameAction inspect = command -> false;
        words.register("inspect", inspect);
        words.register("leave", command -> true);
        check(words.find("inspect") == inspect, "查找到的应是原处理器");
        equal(Arrays.asList("inspect", "leave"), new ArrayList<>(words.words()));
        equal(null, words.find("unknown"));
    }

    /** 重复命令被拒绝后，原注册对象仍可查到。 */
    private static void rejectsDuplicate() {
        CommandWords words = new CommandWords();
        GameAction handler = command -> false;
        words.register("go", handler);
        expectException(IllegalArgumentException.class, () -> words.register("go", command -> true));
        check(words.find("go") == handler, "重复注册不应替换原处理器");
    }

    /** 对有出口的房间传入多余参数，检查命令既不移动也不产生回退记录。 */
    private static void rejectsInvalidMove() {
        CampusMap map = new CampusMap();
        GameState state = new GameState(map.start());
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(text)) {
            GoCommand go = new GoCommand(state, out);
            equal(false, go.execute(new Command("go", Arrays.asList("east", "extra"))));
            check(text.toString().contains("Usage: go <direction>"), "应提示正确的移动用法");
            text.reset();
            equal(false, go.execute(new Command("go", Collections.singletonList("north"))));
        }
        check(text.toString().contains("There is no door!"), "应提示方向无出口");
        equal(map.start(), state.getCurrentRoom());
        check(state.history().isEmpty(), "无效移动不应写入历史");
    }

    /** 用已知重量的物品检查房间、背包和总重的显示。 */
    private static void displaysItemWeights() {
        Room room = new Room("a test room");
        room.addItem(new Item("campus map", "Folded guide map.", 30));
        GameState state = new GameState(room);
        check(state.player().carry(new Item("notebook", "Notes.", 250)), "测试背包应能放入笔记");
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(text)) {
            new LookCommand(state, out).execute(new Command("look", Collections.emptyList()));
            check(text.toString().contains("campus map: Folded guide map. (30 g)"), "查看应显示物品详情");
            text.reset();
            new ItemsCommand(state, out).execute(new Command("items", Collections.emptyList()));
        }
        check(text.toString().contains("Total: 30 g."), "应显示房间总重");
        check(text.toString().contains("Total: 250 g."), "应显示背包总重");
        check(text.toString().contains("Carrying: 250 / 400 g."), "应显示玩家负重");
    }

    /** 在校门处指名实验室老师时，交谈记录与任务状态保持原值。 */
    private static void rejectsAbsentPerson() {
        GameState state = new GameState(new CampusMap().start());
        try (PrintStream out = new PrintStream(new ByteArrayOutputStream())) {
            new TalkCommand(state, out).execute(new Command("talk", Collections.singletonList("professor")));
        }
        check(state.progress().records(ExplorationProgress.Activity.TALK).isEmpty(), "不应记录远程交谈");
        equal(LabQuest.Stage.NOT_STARTED, state.labQuest().stage());
    }

    /** 处于可交付位置且持有笔记时，错误参数仍应保留笔记。 */
    private static void rejectsWrongDeliveryItem() {
        GameState state = new GameState(new CampusMap().room("lab"));
        state.labQuest().dialogue(CampusPeople.at(state.getCurrentRoom()));
        check(state.player().carry(new Item("notebook", "Notes.", 250)), "测试背包应能放入笔记");
        try (PrintStream out = new PrintStream(new ByteArrayOutputStream())) {
            equal(false, new GiveCommand(state.labQuest(), out)
                    .execute(new Command("give", Collections.singletonList("leaflet"))));
        }
        check(state.player().carries("notebook"), "命令参数错误时笔记应保留");
        equal(LabQuest.Stage.RETURNING, state.labQuest().stage());
    }

    /** 用测试处理器验证会话按注册表分派、完整传参，并传回处理器的退出结果。 */
    private static void dispatchesRegisteredAction() {
        GameState state = new GameState(new Room("a test room"));
        CommandWords words = new CommandWords();
        List<Command> received = new ArrayList<>();
        words.register("inspect", command -> {
            received.add(command);
            return true;
        });
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(text)) {
            GameSession game = new GameSession(state, words, out);
            equal(false, game.execute("unknown"));
            check(received.isEmpty(), "未知命令不应调用已注册的处理器");
            check(text.toString().contains("I don't know what you mean"), "未知命令应给出提示");
            equal(true, game.execute("inspect campus map"));
        }
        equal(1, received.size());
        equal(Arrays.asList("campus", "map"), received.get(0).getArguments());
    }

    /**
     * 以一个输入行和测试处理器验证输入结束后停止读取。
     *
     * @throws IOException 游戏输入意外读取失败
     */
    private static void stopsAtEndOfInput() throws IOException {
        GameState state = new GameState(new Room("a test room"));
        CommandWords words = new CommandWords();
        List<Command> received = new ArrayList<>();
        words.register("inspect", command -> {
            received.add(command);
            return false;
        });
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(text)) {
            new Game(new StringReader("inspect"), out, state, words).play();
        }
        equal(1, received.size());
        check(text.toString().contains("Good bye."), "输入结束应正常退出");
    }

    /** 输入源抛出的异常应由游戏原样传出。 */
    private static void propagatesReadFailure() {
        IOException expected = new IOException("test reader failed");
        Reader broken = new Reader() {
            @Override
            public int read(char[] buffer, int offset, int length) throws IOException {
                throw expected;
            }

            @Override
            public void close() { }
        };
        try (PrintStream out = new PrintStream(new ByteArrayOutputStream())) {
            Game game = new Game(broken, out, new GameState(new Room("test room")), new CommandWords());
            try {
                game.play();
            } catch (IOException actual) {
                equal(expected, actual);
                return;
            }
            throw new AssertionError("应传出读取异常");
        }
    }

    /**
     * 验证缺少笔记和地点错误时，任务列表与实际交付命令给出相同的提示。
     *
     * @throws IOException 无法使用 UTF-8 捕获命令输出
     */
    private static void matchesBlockedDeliveryHints() throws IOException {
        CampusMap map = new CampusMap();
        GameState state = new GameState(map.room("lab"));
        state.labQuest().dialogue(CampusPeople.at(state.getCurrentRoom()));
        int initialLimit = state.player().limit();

        checkBlockedDeliveryHint(state, "你的背包里没有笔记");
        equal(LabQuest.Stage.SEARCHING, state.labQuest().stage());
        equal(initialLimit, state.player().limit());

        check(state.player().carry(new Item("notebook", "Notes.", 250)), "测试背包应能放入笔记");
        state.moveTo(map.start());
        checkBlockedDeliveryHint(state, "请到计算机实验室交付");
        check(state.player().carries("notebook"), "在错误地点交付应保留笔记");
        equal(LabQuest.Stage.RETURNING, state.labQuest().stage());
        equal(initialLimit, state.player().limit());
    }

    /**
     * 捕获两个命令的输出，比较任务列表中的当前目标与交付失败时的提示。
     *
     * @param state 包含当前交付条件的游戏状态
     * @param expectedText 预期提示中的关键信息
     * @throws IOException 无法使用 UTF-8 捕获命令输出
     */
    private static void checkBlockedDeliveryHint(GameState state, String expectedText) throws IOException {
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(text, true, StandardCharsets.UTF_8.name())) {
            new QuestsCommand(state, out).execute(new Command("quests", Collections.emptyList()));
            String objective = new String(text.toByteArray(), StandardCharsets.UTF_8).trim();
            text.reset();
            new GiveCommand(state.labQuest(), out).execute(new Command("give", Collections.singletonList("notebook")));
            String hint = new String(text.toByteArray(), StandardCharsets.UTF_8).trim();
            check(hint.contains(expectedText), "交付命令应提示受阻原因：" + expectedText);
            check(objective.endsWith("当前目标：" + hint), "任务列表中的当前目标应与交付提示一致");
        }
    }
}
