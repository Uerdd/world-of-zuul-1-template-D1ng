package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/** 该类是校园探险玩家，封装姓名、当前位置、背包和负重。 */
final class Player {
    /** 物品转移的结果，供各命令决定如何提示。 */
    enum TransferResult { SUCCESS, NOT_FOUND, TOO_HEAVY, EMPTY }

    static final int START_LIMIT = 400;
    private final String name;
    private final List<Item> inventory = new ArrayList<>();
    private Room room;
    private int limit;

    /**
     * 创建使用默认负重的新玩家。
     *
     * @param name 玩家姓名
     * @param room 起始房间
     */
    Player(String name, Room room) {
        this(name, room, START_LIMIT, Collections.emptyList());
    }

    /**
     * 使用保存的负重和背包恢复玩家。
     *
     * @param name 玩家姓名
     * @param room 所在房间
     * @param limit 以克为单位的负重上限
     * @param savedItems 原背包中的物品
     * @throws IllegalArgumentException 存档中的负重数据不合法
     */
    Player(String name, Room room, int limit, List<Item> savedItems) {
        this.name = Objects.requireNonNull(name, "name");
        this.room = Objects.requireNonNull(room, "room");
        this.limit = limit;
        inventory.addAll(savedItems);
        if (limit < START_LIMIT || weight() > limit) {
            throw new IllegalArgumentException("Invalid saved carrying capacity");
        }
    }

    /** @return 玩家姓名 */
    String name() { return name; }
    /** @return 当前房间 */
    Room room() { return room; }
    /** @return 以克为单位的负重上限 */
    int limit() { return limit; }

    /**
     * 增加玩家可携带的重量上限。
     *
     * @param grams 奖励增加的克数
     */
    void increaseLimit(int grams) {
        limit = Math.addExact(limit, grams);
    }
    /**
     * 将玩家放到实际落点。
     *
     * @param destination 目的房间
     */
    void enter(Room destination) { room = Objects.requireNonNull(destination, "destination"); }
    /** @return 只读的随身物品列表 */
    List<Item> inventory() { return Collections.unmodifiableList(inventory); }
    /** @return 以克为单位的随身物品总重 */
    long weight() { return inventory.stream().mapToLong(Item::getWeightGrams).sum(); }

    /** @return 背包还能容纳的重量，单位为克 */
    long remainingCapacity() { return limit - weight(); }

    /**
     * 查询玩家是否持有同名物品。
     *
     * @param name 物品名称
     * @return 存在匹配的随身物品时返回 {@code true}
     */
    boolean carries(String name) {
        return inventory.stream().anyMatch(item -> item.getName().equalsIgnoreCase(name));
    }

    /**
     * 将已交付的第一件同名物品从背包移除。
     *
     * @param name 已确认持有的物品名称
     */
    void removeCarried(String name) {
        Iterator<Item> items = inventory.iterator();
        while (items.hasNext()) {
            if (items.next().getName().equalsIgnoreCase(name)) {
                items.remove();
                return;
            }
        }
    }

    /**
     * 将房间物品或人物交给玩家的物品放入背包，统一检查负重。
     *
     * @param item 要放入的物品
     * @return 负重允许且物品已放入时返回 {@code true}
     */
    boolean carry(Item item) {
        if (item.getWeightGrams() > remainingCapacity()) {
            return false;
        }
        inventory.add(item);
        return true;
    }

    /**
     * 仅在物品可拾取且不超重时，将它从房间转入背包。
     *
     * @param name 物品名称
     * @return 物品转移结果
     */
    TransferResult take(String name) {
        Item item = room.findItem(name);
        if (item == null) {
            return TransferResult.NOT_FOUND;
        }
        if (!carry(item)) {
            return TransferResult.TOO_HEAVY;
        }
        room.removeItem(item);
        return TransferResult.SUCCESS;
    }

    /**
     * 将第一件同名物品放入当前房间。
     *
     * @param name 物品名称
     * @return 物品转移结果
     */
    TransferResult drop(String name) {
        Iterator<Item> items = inventory.iterator();
        while (items.hasNext()) {
            Item item = items.next();
            if (item.getName().equalsIgnoreCase(name)) {
                room.addItem(item);
                items.remove();
                return TransferResult.SUCCESS;
            }
        }
        return TransferResult.NOT_FOUND;
    }

    /** @return 将所有随身物品放入当前房间的结果 */
    TransferResult dropAll() {
        if (inventory.isEmpty()) {
            return TransferResult.EMPTY;
        }
        inventory.forEach(room::addItem);
        inventory.clear();
        return TransferResult.SUCCESS;
    }

    /**
     * 消耗一块已拾取的魔法饼干，按物品定义提高负重。
     *
     * @return 是否成功吃掉一块饼干
     */
    boolean eatCookie() {
        Iterator<Item> items = inventory.iterator();
        while (items.hasNext()) {
            Item item = items.next();
            if (item.capacityBonus() > 0) {
                increaseLimit(item.capacityBonus());
                items.remove();
                return true;
            }
        }
        return false;
    }
}
