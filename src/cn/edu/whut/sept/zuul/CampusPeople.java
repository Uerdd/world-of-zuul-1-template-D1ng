package cn.edu.whut.sept.zuul;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** 该类是校园人物目录，保存人物的地点、称呼和对话内容。 */
final class CampusPeople {
    private static final List<Person> PEOPLE = Collections.unmodifiableList(Arrays.asList(
            new Person("guide", "校园向导", "entrance",
                    "欢迎来到校园。拿上校园地图，再去实验室和阶梯教室看看吧。"),
            new Person("librarian", "图书管理员", "theater",
                    "阶梯教室里留着一本笔记。探索校园时记得留意房间物品。"),
            new Person("professor", "实验室老师", "lab",
                    "实验室上方的传送室可以带你前往校园里的其他地点。")));

    /** 人物目录通过静态方法查询。 */
    private CampusPeople() {
    }

    /**
     * 查找当前地点可以交谈的人物。
     *
     * @param room 当前房间
     * @return 当前地点的人物，不存在时返回 {@code null}
     */
    static Person at(Room room) {
        for (Person person : PEOPLE) {
            if (person.roomId.equals(room.campusId())) {
                return person;
            }
        }
        return null;
    }

    /** 该类是一位可交谈的校园人物，保存其显示信息和对话。 */
    static final class Person {
        final String id;
        final String name;
        final String roomId;
        final String dialogue;

        /**
         * 创建一位校园人物。
         *
         * @param id 用于进度记录的人物编号
         * @param name 地图和交谈命令显示的人物称呼
         * @param roomId 人物所在的固定房间编号
         * @param dialogue 人物在游戏中的对话
         */
        Person(String id, String name, String roomId, String dialogue) {
            this.id = id;
            this.name = name;
            this.roomId = roomId;
            this.dialogue = dialogue;
        }
    }
}
