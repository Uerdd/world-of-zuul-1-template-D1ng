package cn.edu.whut.sept.zuul;

import java.util.Objects;

/**
 * 该类是游戏中的物品，保存名称、描述和以克为单位的重量。
 */
final class Item
{
    /** 用于在游戏中识别物品的名称。 */
    private final String name;
    /** 用于向玩家介绍物品的描述。 */
    private final String description;
    /** 以克为单位的物品重量。 */
    private final int weightGrams;
    /** 食用后增加的负重，普通物品为零。 */
    private final int capacityBonus;

    /**
     * 创建一件物品。
     *
     * @param name 物品名称
     * @param description 可展示给玩家的描述
     * @param weightGrams 物品重量，单位为克
     * @throws IllegalArgumentException 重量为负数
     * @throws NullPointerException 名称或描述为空
     */
    Item(String name, String description, int weightGrams)
    {
        this(name, description, weightGrams, 0);
    }

    /**
     * 创建可以提升负重的物品，或从存档恢复物品。
     *
     * @param name 物品名称
     * @param description 可展示给玩家的描述
     * @param weightGrams 物品重量，单位为克
     * @param capacityBonus 食用后增加的负重，单位为克，普通物品为零
     * @throws IllegalArgumentException 重量或负重增量为负数
     * @throws NullPointerException 名称或描述为 {@code null}
     */
    Item(String name, String description, int weightGrams, int capacityBonus)
    {
        this.name = Objects.requireNonNull(name, "name");
        this.description = Objects.requireNonNull(description, "description");
        if (weightGrams < 0 || capacityBonus < 0) {
            throw new IllegalArgumentException("Item weight and bonus cannot be negative");
        }
        this.weightGrams = weightGrams;
        this.capacityBonus = capacityBonus;
    }

    /** @return 物品名称 */
    String getName()
    {
        return name;
    }

    /** @return 物品描述 */
    String getDescription()
    {
        return description;
    }

    /** @return 以克为单位的物品重量 */
    int getWeightGrams()
    {
        return weightGrams;
    }

    /** @return 食用后增加的负重 */
    int capacityBonus()
    {
        return capacityBonus;
    }
}
