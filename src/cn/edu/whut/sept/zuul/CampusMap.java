package cn.edu.whut.sept.zuul;

/**
 * 该类是默认校园地图的构建器，负责创建五个地点及其出口。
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

        // 每次登记的是单向出口，双向通行需要分别设置两个房间。
        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);

        theater.setExit("west", outside);
        pub.setExit("east", outside);
        lab.setExit("north", outside);
        lab.setExit("east", office);
        office.setExit("west", lab);

        return outside;
    }
}
