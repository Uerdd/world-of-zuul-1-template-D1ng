package cn.edu.whut.sept.zuul;

import java.util.Arrays;
import java.util.Collections;

import static cn.edu.whut.sept.zuul.单元测试.check;
import static cn.edu.whut.sept.zuul.单元测试.equal;
import static cn.edu.whut.sept.zuul.单元测试.expectException;

/** 该类是地图、位置历史和物品规则的单元测试。 */
final class WorldUnitTest {
    /** 测试用例通过静态方法注册。 */
    private WorldUnitTest() {
    }

    /**
     * 注册地图、移动和背包用例。
     *
     * @param suite 当前测试套件
     */
    static void run(单元测试 suite) {
        suite.run("W01 campus preserves original exits", WorldUnitTest::preservesOriginalExits);
        suite.run("W02 back consumes moves in reverse order", WorldUnitTest::backsUpOneMoveAtATime);
        suite.run("W03 random teleport only uses configured rooms", WorldUnitTest::usesConfiguredDestinations);
        suite.run("W04 teleport counts as one move", WorldUnitTest::teleportsInOneMove);
        suite.run("W05 room protects its item list", WorldUnitTest::protectsRoomItems);
        suite.run("W06 taking an item at the weight limit works", WorldUnitTest::acceptsExactCapacity);
        suite.run("W07 overweight pickup preserves both containers", WorldUnitTest::rejectsOverweightPickup);
        suite.run("W08 drop and drop all transfer items to the room", WorldUnitTest::dropsItemsIntoTheRoom);
        suite.run("W09 magic cookie raises capacity only once", WorldUnitTest::consumesMagicCookie);
    }

    /** 直接检查样例地图保留的八条有向连接。 */
    private static void preservesOriginalExits() {
        CampusMap map = new CampusMap();
        Room entrance = map.start();
        Room theater = map.room("theater");
        Room lab = map.room("lab");
        Room pub = map.room("pub");
        Room office = map.room("office");
        equal(theater, entrance.getExit("east"));
        equal(lab, entrance.getExit("south"));
        equal(pub, entrance.getExit("west"));
        equal(entrance, theater.getExit("west"));
        equal(entrance, pub.getExit("east"));
        equal(entrance, lab.getExit("north"));
        equal(office, lab.getExit("east"));
        equal(lab, office.getExit("west"));
        expectException(IllegalArgumentException.class, () -> map.room("missing"));
    }

    /** 移动两次后连续回退，验证顺序和空栈表现。 */
    private static void backsUpOneMoveAtATime() {
        Room start = new Room("entrance");
        Room lab = new Room("lab");
        GameState state = new GameState(start);
        state.moveTo(lab);
        state.moveTo(new Room("office"));
        equal(Arrays.asList(lab, start), state.history());
        check(state.goBack(), "第一次回退应成功");
        equal(lab, state.getCurrentRoom());
        check(state.goBack(), "第二次回退应成功");
        check(!state.goBack(), "第三次回退时历史为空");
        equal(start, state.getCurrentRoom());
    }

    /** 传送结果只能来自候选集合，空候选配置应被拒绝。 */
    private static void usesConfiguredDestinations() {
        Room entrance = new Room("entrance");
        Room lab = new Room("lab");
        TeleportRoom portal = new TeleportRoom("portal", Arrays.asList(entrance, lab));
        Room destination = portal.resolveArrival();
        check(destination == entrance || destination == lab, "应落在配置的候选房间内");
        expectException(IllegalArgumentException.class, () -> new TeleportRoom("empty", Collections.emptyList()));
    }

    /** 使用唯一落点验证实际位置、传送标记和单步回退。 */
    private static void teleportsInOneMove() {
        Room start = new Room("lab");
        Room destination = new Room("office");
        GameState state = new GameState(start);
        state.moveTo(new TeleportRoom("portal", Collections.singletonList(destination)));
        equal(destination, state.getCurrentRoom());
        check(state.lastMoveTeleported(), "应标记传送移动");
        equal(Collections.singletonList(start), state.history());
        check(state.goBack(), "传送后应能回退一次");
        equal(start, state.getCurrentRoom());
        check(!state.lastMoveTeleported() && state.history().isEmpty(), "回退后传送标记和历史应清空");
    }

    /** 房间能按名称查到物品，返回给调用方的清单不可直接改写。 */
    private static void protectsRoomItems() {
        Room room = new Room("entrance");
        Item leaflet = new Item("leaflet", "A flyer.", 10);
        room.addItem(leaflet);
        equal(leaflet, room.findItem("LEAFLET"));
        expectException(UnsupportedOperationException.class, () -> room.getItems().clear());
        equal(Collections.singletonList(leaflet), room.getItems());
    }

    /** 在负重等于上限时成功拾取，并从房间移除原物品。 */
    private static void acceptsExactCapacity() {
        Room room = new Room("entrance");
        Item box = new Item("box", "A box.", 400);
        room.addItem(box);
        Player player = new Player("Scout", room);
        equal(Player.TransferResult.SUCCESS, player.take("BOX"));
        equal(400L, player.weight());
        equal(Collections.singletonList(box), player.inventory());
        check(room.getItems().isEmpty(), "同一物品不能同时留在房间和背包");
    }

    /** 超重和查无物品时，房间和背包应保留原状态。 */
    private static void rejectsOverweightPickup() {
        Room room = new Room("entrance");
        Item box = new Item("box", "A heavy box.", 401);
        room.addItem(box);
        Player player = new Player("Scout", room);
        equal(Player.TransferResult.TOO_HEAVY, player.take("box"));
        equal(Player.TransferResult.NOT_FOUND, player.take("missing"));
        equal(Collections.singletonList(box), room.getItems());
        equal(0L, player.weight());
    }

    /** 单件放下、全部放下和空背包操作应得到对应结果。 */
    private static void dropsItemsIntoTheRoom() {
        Room room = new Room("entrance");
        Item map = new Item("campus map", "A map.", 30);
        Item book = new Item("notebook", "Notes.", 250);
        Player player = new Player("Scout", room, 400, Arrays.asList(map, book));
        equal(Player.TransferResult.NOT_FOUND, player.drop("missing"));
        equal(Player.TransferResult.SUCCESS, player.drop("CAMPUS MAP"));
        equal(250L, player.weight());
        equal(Collections.singletonList(map), room.getItems());
        equal(Player.TransferResult.SUCCESS, player.dropAll());
        equal(Player.TransferResult.EMPTY, player.dropAll());
        equal(Arrays.asList(map, book), room.getItems());
        check(player.inventory().isEmpty(), "全部放下后背包应为空");
    }

    /** 饼干被消耗一次，普通物品仍留在背包。 */
    private static void consumesMagicCookie() {
        Item map = new Item("campus map", "A map.", 30);
        Item cookie = new Item("magic cookie", "A cookie.", 20, 250);
        Player player = new Player("Scout", new Room("entrance"), 400, Arrays.asList(map, cookie));
        check(player.eatCookie(), "应能消耗背包里的饼干");
        equal(650, player.limit());
        equal(Collections.singletonList(map), player.inventory());
        check(!player.eatCookie(), "饼干消耗后应无法重复食用");
        equal(650, player.limit());
    }
}
