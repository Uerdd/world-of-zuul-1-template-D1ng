package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 该类检查帮助命令的列表、示例与用法提示。 */
final class HelpCommandExamplesTest {
    /** 默认注册表的帮助应同时显示命令列表和三条输入示例。 */
    @Test
    void showsTheCommandListAndExamples() {
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(text)) {
            GameState state = new GameState(new CampusMap().start());
            GameAction help = Main.createCommands(state, output).find("help");
            assertFalse(help.execute(new Command("help", Collections.emptyList())));
        }
        String message = text.toString();
        assertTrue(message.contains("Your command words are:"), message);
        assertTrue(message.contains("go  quit  help"), message);
        assertTrue(message.contains("Examples:"), message);
        assertTrue(message.contains("go east -"), message);
        assertTrue(message.contains("take campus map -"), message);
        assertTrue(message.contains("give notebook -"), message);
    }

    /** 自定义注册表只有移动命令时，帮助只显示移动示例。 */
    @Test
    void skipsExamplesForUnavailableCommands() {
        CommandWords registry = new CommandWords();
        registry.register("go", command -> false);
        String message = helpOutput(registry);
        assertTrue(message.contains("go east -"), message);
        assertFalse(message.contains("take campus map -"), message);
        assertFalse(message.contains("give notebook -"), message);
    }

    /** 没有可展示的示例时，帮助仍应列出已注册的命令。 */
    @Test
    void omitsTheExamplesHeadingWhenNoneAreAvailable() {
        CommandWords registry = new CommandWords();
        registry.register("look", command -> false);

        String message = helpOutput(registry);
        assertTrue(message.contains("Your command words are:" + System.lineSeparator() + "look"), message);
        assertFalse(message.contains("Examples:"), message);
    }

    /** 传入多余参数时，帮助命令应继续提示原有用法。 */
    @Test
    void rejectsExtraArguments() {
        assertEquals("Usage: help", helpOutput(new CommandWords(), "extra").trim());
    }

    /**
     * 使用内存流捕获自定义注册表的帮助输出。
     *
     * @param registry 当前可用的命令
     * @param arguments 传给帮助命令的参数
     * @return 帮助命令输出的文本
     */
    private static String helpOutput(CommandWords registry, String... arguments) {
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(text)) {
            new HelpCommand(registry, output).execute(new Command("help", Arrays.asList(arguments)));
        }
        return text.toString();
    }
}
