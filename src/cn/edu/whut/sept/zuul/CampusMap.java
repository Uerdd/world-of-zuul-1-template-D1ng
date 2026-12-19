package cn.edu.whut.sept.zuul;

import java.util.Arrays;

/**
 * 该类是默认校园地图的构建器，负责安排地点、出口和初始物品。
 */
final class CampusMap
{
    /** 校园地图通过静态方法创建。 */
    private CampusMap()
    {
    }

    /**
     * 创建一份校园地图。
     *
     * @return 作为游戏起点的大学正门外
     */
    static Room createStartRoom()
    {
        Room outside = new Room("outside the main entrance of the university");
        Room theater = new Room("in a lecture theater");
        Room pub = new Room("in the campus pub");
        Room lab = new Room("in a computing lab");
        Room office = new Room("in the computing admin office");
        Room teleport = new TeleportRoom("in the campus teleport room",
                Arrays.asList(outside, theater, pub, office));

        // 每次登记的是单向出口，双向通行需要分别设置两个房间。
        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);

        theater.setExit("west", outside);
        pub.setExit("east", outside);
        lab.setExit("north", outside);
        lab.setExit("east", office);
        lab.setExit("up", teleport);
        office.setExit("west", lab);

        outside.addItem(new Item("campus map", "A folded map of the campus.", 30));
        outside.addItem(new Item("leaflet", "A leaflet about today's campus activities.", 10));
        theater.addItem(new Item("notebook", "A notebook left on a seat.", 250));
        lab.addItem(new Item("flashlight", "A small flashlight by the lab door.", 180));

        return outside;
    }
}
