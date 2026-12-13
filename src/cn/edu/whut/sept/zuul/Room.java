package cn.edu.whut.sept.zuul;

import java.util.Set;
import java.util.HashMap;

/**
 * 该类是校园地图中的房间类，用于保存地点描述和通往其他房间的出口。
 */
public class Room
{
    /** 用于描述玩家所在位置的文字。 */
    private String description;
    /** 从出口方向到目的房间的映射。 */
    private HashMap<String, Room> exits;

    /**
     * 创建一个尚未设置出口的房间。
     *
     * @param description 房间描述，可直接接在 {@code You are} 后面
     */
    public Room(String description)
    {
        this.description = description;
        exits = new HashMap<>();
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
}


