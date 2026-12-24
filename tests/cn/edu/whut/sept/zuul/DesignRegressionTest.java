package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.Reader;
import java.io.StringReader;
import java.util.Arrays;

/**
 * 该类是设计改进的回归测试，可使用 JDK 直接运行。
 */
public final class DesignRegressionTest
{
    /** 该测试类仅通过静态入口运行。 */
    private DesignRegressionTest()
    {
    }

    /**
     * 运行解析、命令、地图和输入边界测试。
     *
     * @param args 命令行参数，测试不使用这些参数
     * @throws IOException 扩展命令测试的输入读取失败
     */
    public static void main(String[] args) throws IOException
    {
        parsesAllArguments();
        validatesCommandArguments();
        traversesCampus();
        runsAddedCommandAndListsItInHelp();
        exitsAtEndOfInput();
        reportsReadFailure();
        System.out.println("6 design regression tests passed.");
    }

    /** 用字符串直接测试解析器，包括空白行和多参数。 */
    private static void parsesAllArguments()
    {
        Parser parser = new Parser();
        Command command = parser.parse("  go\teast  extra ");
        check("go".equals(command.getCommandWord()), "The first word is the command");
        check(command.getArguments().equals(Arrays.asList("east", "extra")),
                "The parser preserves all arguments in order");
        Command blank = parser.parse(" \t ");
        check(blank.getCommandWord() == null && blank.getArguments().isEmpty(),
                "A blank line has no command or arguments");
    }

    /** 检查错误参数不会移动玩家或提前结束游戏。 */
    private static void validatesCommandArguments()
    {
        ByteArrayOutputStream messages = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(messages)) {
            int status = Main.run(new StringReader(
                    "go east extra\ngo\ngo north\nhelp now\nquit now extra\nunknown\ngo east\nquit\ngo west\n"),
                    output, output);
            check(status == 0, "The game should continue until plain quit");
        }
        String text = messages.toString();
        checkInOrder(text, "Usage: go <direction>", "Go where?", "There is no door!",
                "Usage: help", "Quit what?", "I don't know what you mean...",
                "You are in a lecture theater.", "Good bye.");
        check(text.indexOf("You are in a lecture theater.")
                        == text.lastIndexOf("You are in a lecture theater."),
                "Only the valid east command should move into the theater");
        check(!text.contains("Your command words are:"),
                "Help with an argument should print usage only");
        check(text.indexOf("You are outside the main entrance of the university.")
                        == text.lastIndexOf("You are outside the main entrance of the university."),
                "Quit should prevent the following command from running");
    }

    /** 按原路线经过五个地点，验证地图拆分后的八条有向连接。 */
    private static void traversesCampus()
    {
        ByteArrayOutputStream messages = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(messages)) {
            int status = Main.run(new StringReader(
                    "go east\ngo west\ngo west\ngo east\ngo south\ngo east\ngo west\ngo north\nquit\n"),
                    output, output);
            check(status == 0, "The campus tour should complete successfully");
        }
        checkInOrder(messages.toString(), "You are outside the main entrance of the university.",
                "You are in a lecture theater.", "You are outside the main entrance of the university.",
                "You are in the campus pub.", "You are outside the main entrance of the university.",
                "You are in a computing lab.", "You are in the computing admin office.",
                "You are in a computing lab.", "You are outside the main entrance of the university.",
                "Good bye.");
    }

    /**
     * 只注册测试命令，验证游戏能够列出并执行它。
     *
     * @throws IOException 玩家输入读取失败
     */
    private static void runsAddedCommandAndListsItInHelp() throws IOException
    {
        ByteArrayOutputStream messages = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(messages)) {
            GameState state = new GameState(CampusMap.createStartRoom());
            CommandWords registry = Main.createCommands(state, output);
            registry.register("inspect", command -> {
                output.println("Inspect: " + command.getArguments().get(0));
                return false;
            });
            Game game = new Game(new StringReader("help\ninspect campus\nquit\n"),
                    output, state, registry);
            game.play();
        }
        checkInOrder(messages.toString(), "Your command words are:",
                "go  quit  help  look  back  take  drop  items  eat  talk  quests  achievements  give  inspect",
                "Inspect: campus", "Good bye.");
    }

    /** 验证空行仍可处理，空输入和读完命令后的输入结束均正常退出。 */
    private static void exitsAtEndOfInput()
    {
        for (String input : Arrays.asList("", "\ngo south")) {
            ByteArrayOutputStream messages = new ByteArrayOutputStream();
            ByteArrayOutputStream errors = new ByteArrayOutputStream();
            try (PrintStream output = new PrintStream(messages);
                    PrintStream errorOutput = new PrintStream(errors)) {
                check(Main.run(new StringReader(input), output, errorOutput) == 0,
                        "End of input should return a successful status");
            }
            check(errors.size() == 0, "End of input should not report a read error");
            String text = messages.toString();
            if (input.isEmpty()) {
                checkInOrder(text, "Good bye.");
            } else {
                checkInOrder(text, "I don't know what you mean...",
                        "You are in a computing lab.", "Good bye.");
            }
        }
    }

    /** 模拟输入读取失败，确认退出状态和提示均能反映真实错误。 */
    private static void reportsReadFailure()
    {
        Reader brokenInput = new Reader() {
            @Override
            public int read(char[] target, int start, int count) throws IOException
            {
                throw new IOException("simulated input failure");
            }

            @Override
            public void close()
            {
            }
        };
        ByteArrayOutputStream messages = new ByteArrayOutputStream();
        ByteArrayOutputStream errors = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(messages);
                PrintStream errorOutput = new PrintStream(errors)) {
            check(Main.run(brokenInput, output, errorOutput) == 1,
                    "Read failure should return a nonzero status");
        }
        check(errors.toString().contains("Could not read input: simulated input failure"),
                "The message should include the read failure cause");
        check(!messages.toString().contains("Good bye."),
                "A read failure should not be reported as a normal exit");
    }

    /**
     * 检查给定的消息片段是否按顺序出现。
     *
     * @param text 完整的游戏输出
     * @param fragments 依次应出现的消息片段
     */
    private static void checkInOrder(String text, String... fragments)
    {
        int start = 0;
        for (String fragment : fragments) {
            int found = text.indexOf(fragment, start);
            check(found >= 0, "Missing or out of order: " + fragment + "\n" + text);
            start = found + fragment.length();
        }
    }

    /**
     * 在结果不符合预期时终止测试并报告原因。
     *
     * @param passed 检查结果
     * @param message 未通过时的说明
     */
    private static void check(boolean passed, String message)
    {
        if (!passed) {
            throw new AssertionError(message);
        }
    }
}
