package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** 该类是校园地图工厂及房间编号表，供寻路和存档使用。 */
final class CampusMap {
    private final Map<String, Room> rooms = new LinkedHashMap<>();

    /** 构建一份独立的地图及其起始物品。 */
    CampusMap() {
        Room outside = add(new Room("entrance", "outside the main entrance of the university"));
        Room theater = add(new Room("theater", "in a lecture theater"));
        Room pub = add(new Room("pub", "in the campus pub"));
        Room lab = add(new Room("lab", "in a computing lab"));
        Room office = add(new Room("office", "in the computing admin office"));
        Room exhibit = add(new Room(LabQuest.EXHIBIT, "in the campus exhibition hall"));
        Room teleport = add(new TeleportRoom("in the campus teleport room",
                Arrays.asList(outside, theater, pub, office)));

        // 出口是有方向的，允许返回的路线需要分别登记两个方向。
        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);
        theater.setExit("west", outside);
        pub.setExit("east", outside);
        lab.setExit("north", outside);
        lab.setExit("east", office);
        lab.setExit("up", teleport);
        office.setExit("west", lab);
        // 地图定义路线，开放条件由每位玩家的任务进度决定。
        lab.setExit("south", exhibit);
        exhibit.setExit("north", lab);

        outside.addItem(new Item("campus map", "A folded map of the campus.", 30));
        outside.addItem(new Item("leaflet", "A leaflet about today's campus activities.", 10));
        theater.addItem(new Item("notebook", "A notebook left on a seat.", 250));
        lab.addItem(new Item("flashlight", "A small flashlight by the lab door.", 180));
        List<Room> ordinary = Arrays.asList(outside, theater, pub, lab, office);
        // 饼干只放在普通地点，玩家可以直接前往并拾取它。
        ordinary.get(new Random().nextInt(ordinary.size())).addItem(
                new Item("magic cookie", "A magic cookie that increases carrying capacity.", 20, 250));
    }

    /** @return 为兼容既有命令行入口创建的新地图起点 */
    static Room createStartRoom() { return new CampusMap().start(); }

    /** @return 校园起点 */
    Room start() { return room("entrance"); }

    /** @return 已登记的房间编号 */
    List<String> ids() { return new ArrayList<>(rooms.keySet()); }

    /**
     * 用固定编号查找房间。
     *
     * @param id 地图中的固定房间编号
     * @return 编号对应的房间
     * @throws IllegalArgumentException 编号未在地图中登记
     */
    Room room(String id) {
        Room room = rooms.get(id);
        if (room == null) {
            throw new IllegalArgumentException("Unknown room: " + id);
        }
        return room;
    }

    /**
     * 将房间引用转回其存档编号。
     *
     * @param room 在当前地图中登记的房间对象
     * @return 房间对应的固定编号
     * @throws IllegalArgumentException 房间对象未在当前地图中登记
     */
    String id(Room room) {
        for (Map.Entry<String, Room> entry : rooms.entrySet()) {
            if (entry.getValue() == room) {
                return entry.getKey();
            }
        }
        throw new IllegalArgumentException("Room is outside the campus");
    }

    /**
     * 将房间登记到地图中。
     *
     * @param room 要登记的房间
     * @return 传入的房间对象
     */
    private Room add(Room room) {
        rooms.put(room.campusId(), room);
        return room;
    }
}
