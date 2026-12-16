package cn.edu.whut.sept.zuul;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 该类是游戏的命令注册表，为命令分派和帮助列表提供同一份命令定义。
 */
public class CommandWords
{
    /** 按注册顺序保存命令词及其处理器。 */
    private final Map<String, GameAction> actions = new LinkedHashMap<>();

    /**
     * 注册一个命令词及其处理器。
     *
     * @param word 命令词
     * @param action 执行该命令的处理器
     * @throws IllegalArgumentException 命令词已被注册
     * @throws NullPointerException 命令词或处理器为空
     */
    void register(String word, GameAction action)
    {
        Objects.requireNonNull(word, "word");
        Objects.requireNonNull(action, "action");
        if (actions.putIfAbsent(word, action) != null) {
            throw new IllegalArgumentException("Command already registered: " + word);
        }
    }

    /**
     * 查找命令词对应的处理器。
     *
     * @param word 玩家输入的命令词，空行对应 {@code null}
     * @return 对应的处理器，未注册时返回 {@code null}
     */
    GameAction find(String word)
    {
        return actions.get(word);
    }

    /**
     * 获取帮助信息需要显示的命令词。
     *
     * @return 按注册顺序排列的只读命令词集合
     */
    Set<String> words()
    {
        return Collections.unmodifiableSet(actions.keySet());
    }
}
