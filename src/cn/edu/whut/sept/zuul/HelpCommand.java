package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * 该类是帮助命令的处理器，负责显示已注册的命令词及常用示例。
 */
final class HelpCommand implements GameAction
{
    /** 每行示例以命令词开头，用于匹配当前注册表。 */
    private static final String[] EXAMPLES = {
        "go east - Move east.",
        "take campus map - Pick up the campus map.",
        "give notebook - Deliver the notebook to the lab professor."
    };

    /** 供帮助列表读取的命令注册表。 */
    private final CommandWords registry;
    /** 接收帮助信息和用法提示。 */
    private final PrintStream output;

    /**
     * 创建帮助命令的处理器。
     *
     * @param registry 当前游戏使用的命令注册表
     * @param output 玩家消息的输出流
     */
    HelpCommand(CommandWords registry, PrintStream output)
    {
        this.registry = registry;
        this.output = output;
    }

    /** {@inheritDoc} */
    @Override
    public boolean execute(Command command)
    {
        if (!command.getArguments().isEmpty()) {
            output.println("Usage: help");
            return false;
        }

        output.println("You are lost. You are alone. You wander");
        output.println("around at the university.");
        output.println();
        output.println("Your command words are:");
        for (String word : registry.words()) {
            output.print(word + "  ");
        }
        output.println();
        String examples = Arrays.stream(EXAMPLES)
                .filter(example -> registry.find(example.split(" ", 2)[0]) != null)
                .collect(Collectors.joining(System.lineSeparator()));
        if (!examples.isEmpty()) {
            output.println("Examples:");
            output.println(examples);
        }
        return false;
    }
}
