package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 该类是校园地图中的房间类，用于保存地点描述、出口和房间中的物品。
 */
public class Room
{
    /** 校园地图中的固定房间编号，自定义房间可以没有编号。 */
    private final String campusId;
    /** 用于描述玩家所在位置的文字。 */
    private String description;
    /** 从出口方向到目的房间的映射。 */
    private HashMap<String, Room> exits;
    /** 按放入顺序保存房间中的物品。 */
    private final List<Item> items = new ArrayList<>();

    /**
     * 创建一个尚未设置出口和放入物品的房间。
     *
     * @param description 房间描述，可直接接在 {@code You are} 后面
     */
    public Room(String description)
    {
        this(null, description);
    }

    /**
     * 创建带固定编号的校园房间。
     *
     * @param campusId 房间的地图编号
     * @param description 显示给玩家的房间描述
     */
    Room(String campusId, String description)
    {
        this.campusId = campusId;
        this.description = description;
        exits = new HashMap<>();
    }

    /** @return 固定地图编号，自定义房间没有编号时返回 {@code null} */
    String campusId()
    {
        return campusId;
    }

    /**
     * 设置指定方向的出口，同一方向已有出口时将其替换。
     *
     * @param direction 从当前房间出发的方向，例如 {@code east}
     * @param neighbor 该出口指向的房间
     */
    public void setExit(String direction, Room neighbor)
    {
        exits.put(direction, neighbor);
    }

    /**
     * 获取创建房间时提供的描述。
     *
     * @return 房间的位置描述
     */
    public String getShortDescription()
    {
        return description;
    }

    /**
     * 获取用于显示给玩家的房间信息。
     *
     * @return 当前位置的描述及下一行的出口列表
     */
    public String getLongDescription()
    {
        return "You are " + description + ".\n" + getExitString();
    }

    /**
     * 将已设置的出口方向拼成一行文字。
     *
     * @return 以 {@code Exits:} 开头的出口列表
     */
    private String getExitString()
    {
        String returnString = "Exits:";
        // 出口列表显示玩家可输入的方向，所以只取映射的键。
        Set<String> keys = exits.keySet();
        for(String exit : keys) {
            returnString += " " + exit;
        }
        return returnString;
    }

    /**
     * 查找沿指定方向可以到达的房间。
     *
     * @param direction 要查找的出口方向
     * @return 出口指向的房间，找不到目的房间时返回 {@code null}
     */
    public Room getExit(String direction)
    {
        return exits.get(direction);
    }

    /** @return 当前房间可用的方向集合，只读 */
    Set<String> exitDirections()
    {
        return Collections.unmodifiableSet(exits.keySet());
    }

    /**
     * 向房间放入一件物品。
     *
     * @param item 放入房间的物品
     * @throws NullPointerException 物品为空
     */
    void addItem(Item item)
    {
        items.add(Objects.requireNonNull(item, "item"));
    }

    /**
     * 获取房间中的物品，供查看命令使用。
     *
     * @return 按放入顺序排列的只读物品列表
     */
    List<Item> getItems()
    {
        return Collections.unmodifiableList(items);
    }

    /**
     * 查找第一件同名物品。
     *
     * @param name 要查找的物品名
     * @return 匹配的物品，找不到时返回 {@code null}
     */
    Item findItem(String name)
    {
        return items.stream().filter(item -> item.getName().equalsIgnoreCase(name))
                .findFirst().orElse(null);
    }

    /**
     * 移除已成功拾取的物品。
     *
     * @param item 被移走的物品
     */
    void removeItem(Item item)
    {
        items.remove(item);
    }

    /**
     * 恢复存档中的房间物品。
     *
     * @param savedItems 该房间保存的物品列表
     */
    void restoreItems(List<Item> savedItems)
    {
        items.clear();
        items.addAll(savedItems);
    }

    /**
     * 确定玩家进入本房间后的实际落点。
     *
     * @return 普通房间返回自身
     */
    Room resolveArrival()
    {
        return this;
    }
}


