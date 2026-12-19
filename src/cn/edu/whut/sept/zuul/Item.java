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
        this.name = Objects.requireNonNull(name, "name");
        this.description = Objects.requireNonNull(description, "description");
        if (weightGrams < 0) {
            throw new IllegalArgumentException("Item weight cannot be negative");
        }
        this.weightGrams = weightGrams;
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
}
