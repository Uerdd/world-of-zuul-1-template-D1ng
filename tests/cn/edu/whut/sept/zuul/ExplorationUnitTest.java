package cn.edu.whut.sept.zuul;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import cn.edu.whut.sept.zuul.ExplorationProgress.Category;
import cn.edu.whut.sept.zuul.ExplorationProgress.Goal;

import static cn.edu.whut.sept.zuul.单元测试.check;
import static cn.edu.whut.sept.zuul.单元测试.equal;

/** 该类是探索目标、奖励和「实验室寻访」规则的单元测试。 */
final class ExplorationUnitTest {
    private static final LocalDate TEST_DATE = LocalDate.of(2026, 1, 15);

    /** 测试用例通过静态方法注册。 */
    private ExplorationUnitTest() {
    }

    /**
     * 注册探索进度及多阶段任务的用例。
     *
     * @param suite 当前测试套件
     */
    static void run(单元测试 suite) {
        suite.run("E01 quest percentage counts tasks only", ExplorationUnitTest::countsOnlyQuests);
        suite.run("E02 task reward and completion callback happen once", ExplorationUnitTest::rewardsOnce);
        suite.run("E03 restored completion does not reward again", ExplorationUnitTest::keepsRestoredCompletion);
        suite.run("E04 achievement category and date follow progress", ExplorationUnitTest::showsAchievementDetails);
        suite.run("E05 campus master retains the original requirements", ExplorationUnitTest::keepsOriginalAchievement);
        suite.run("E06 lab quest follows dialogue and possession", ExplorationUnitTest::changesStageWithPossession);
        suite.run("E07 early or misplaced delivery preserves progress", ExplorationUnitTest::rejectsInvalidDelivery);
        suite.run("E08 accepted delivery consumes exactly one notebook", ExplorationUnitTest::deliversNotebookOnce);
        suite.run("E09 librarian respects capacity when supplying a copy", ExplorationUnitTest::lendsNotebookWhenItFits);
        suite.run("E10 exhibit access stays specific to the player", ExplorationUnitTest::unlocksExhibitForOnePlayer);
        suite.run("E11 delivery guidance handles every state", ExplorationUnitTest::guidesDelivery);
        suite.run("E12 repeating give does not consume another notebook or grant rewards", ExplorationUnitTest::settlesGiveOnce);
    }

    /** 达成两项任务和一项成就后，任务完成比例应为五分之二。 */
    private static void countsOnlyQuests() {
        ExplorationProgress progress = new ExplorationProgress(new CampusMap().start());
        equal("0 / 5（0%）", progress.questSummary());
        progress.collect("CAMPUS MAP");
        progress.talk("guide");
        List<Goal> completed = new ArrayList<>();
        progress.refresh(TEST_DATE, completed::add);
        equal(Arrays.asList(Goal.COLLECT_MAP, Goal.MEET_GUIDE, Goal.CAMPUS_SCOUT), completed);
        equal("2 / 5（40%）", progress.questSummary());
    }

    /** 重复处理同一交谈记录时，奖励、日期和完成回调都应只记一次。 */
    private static void rewardsOnce() {
        GameState state = new GameState(new CampusMap().start());
        List<Goal> completions = new ArrayList<>();
        state.progress().talk("guide");
        state.completeNewGoals(TEST_DATE, completions::add);
        state.progress().talk("guide");
        state.completeNewGoals(TEST_DATE.plusDays(1), completions::add);
        equal(Collections.singletonList(Goal.MEET_GUIDE), completions);
        equal(425, state.player().limit());
        equal(TEST_DATE, state.progress().completionDate(Goal.MEET_GUIDE));
    }

    /** 恢复已结算的记录后，重复核对条件不应增加负重或改写历史日期。 */
    private static void keepsRestoredCompletion() {
        GameState state = new GameState(new Player("Scout", new CampusMap().start(), 425, Collections.emptyList()));
        state.progress().talk("guide");
        state.progress().restoreCompleted(Goal.MEET_GUIDE, null);
        List<Goal> completions = new ArrayList<>();
        state.completeNewGoals(TEST_DATE, completions::add);
        check(completions.isEmpty(), "已结算的目标不应再次触发");
        equal(425, state.player().limit());
        check(state.progress().isComplete(Goal.MEET_GUIDE), "无日期的记录也应被识别为已完成");
        equal(null, state.progress().completionDate(Goal.MEET_GUIDE));
    }

    /** 对话类成就应在与三人交谈后解锁，并能显示准确日期。 */
    private static void showsAchievementDetails() {
        ExplorationProgress progress = new ExplorationProgress(new CampusMap().start());
        check(progress.achievements(Category.CONVERSATION).contains(Goal.CAMPUS_FRIEND), "成就应位于对话分类");
        progress.talk("guide");
        progress.talk("librarian");
        progress.refresh(TEST_DATE, goal -> { });
        check(progress.achievementDetails(Goal.CAMPUS_FRIEND).contains("尚未解锁"), "只交谈两人时应显示未解锁");
        progress.talk("professor");
        progress.refresh(TEST_DATE, goal -> { });
        String details = progress.achievementDetails(Goal.CAMPUS_FRIEND);
        check(details.contains("完成条件") && details.contains("提示") && details.contains(TEST_DATE.toString()),
                "解锁详情应包含条件、日期和提示");
    }

    /** 新增寻访任务后，原「校园探险家」仍使用原先四项条件。 */
    private static void keepsOriginalAchievement() {
        CampusMap map = new CampusMap();
        ExplorationProgress progress = new ExplorationProgress(map.start());
        progress.visit(map.room("lab"));
        progress.visit(map.room("teleport"));
        progress.collect("campus map");
        progress.talk("guide");
        progress.refresh(TEST_DATE, goal -> { });
        equal("4 / 5（80%）", progress.questSummary());
        check(progress.isComplete(Goal.MASTER_EXPLORER), "原成就不要求完成新增任务");
        check(!progress.isComplete(Goal.LAB_VISIT), "寻访任务仍应留待完成");
    }

    /** 交谈接取任务后，拾取及放下笔记会改变当前目标。 */
    private static void changesStageWithPossession() {
        CampusMap map = new CampusMap();
        GameState state = new GameState(map.room("lab"));
        LabQuest quest = state.labQuest();
        CampusPeople.Person teacher = CampusPeople.at(state.getCurrentRoom());
        equal(LabQuest.Stage.NOT_STARTED, quest.stage());
        check(quest.dialogue(teacher).contains("实验记录"), "首次见面应发布任务");
        equal(LabQuest.Stage.SEARCHING, quest.stage());
        check(quest.dialogue(teacher).contains("阶梯教室"), "寻找阶段应提供教室线索");
        check(state.player().carry(new Item("notebook", "Notes.", 250)), "测试背包应能放入笔记");
        equal(LabQuest.Stage.RETURNING, quest.stage());
        check(quest.dialogue(teacher).contains("give notebook"), "持有笔记时应提示交付");
        equal(Player.TransferResult.SUCCESS, state.player().drop("notebook"));
        equal(LabQuest.Stage.SEARCHING, quest.stage());
    }

    /** 未接取、无笔记和地点错误三种交付均应被拒绝。 */
    private static void rejectsInvalidDelivery() {
        CampusMap map = new CampusMap();
        GameState state = new GameState(map.room("lab"));
        LabQuest quest = state.labQuest();
        check(quest.deliver().contains("请先与"), "未接任务时应提示交谈");
        quest.dialogue(CampusPeople.at(state.getCurrentRoom()));
        check(quest.deliver().contains("没有笔记"), "应拒绝空手交付");
        check(state.player().carry(new Item("notebook", "Notes.", 250)), "测试背包应能放入笔记");
        state.moveTo(map.start());
        equal(LabQuest.DeliveryStatus.WRONG_LOCATION, quest.deliveryStatus());
        check(quest.deliver().contains("请到计算机实验室"), "应拒绝在校门交付");
        check(state.player().carries("notebook"), "交付失败后应保留笔记");
        equal(LabQuest.Stage.RETURNING, quest.stage());
    }

    /** 交付成功后，后续同名笔记不会再被此任务消耗。 */
    private static void deliversNotebookOnce() {
        GameState state = new GameState(new CampusMap().room("lab"));
        LabQuest quest = state.labQuest();
        CampusPeople.Person teacher = CampusPeople.at(state.getCurrentRoom());
        quest.dialogue(teacher);
        Item notebook = new Item("notebook", "Notes.", 250);
        check(state.player().carry(notebook), "测试背包应能放入笔记");
        equal(LabQuest.DeliveryStatus.READY, quest.deliveryStatus());
        check(quest.deliver().contains("展览室已开放"), "交付成功应指引新地点");
        check(state.player().inventory().isEmpty(), "交付应消耗笔记");
        equal(LabQuest.Stage.COMPLETED, quest.stage());
        check(quest.dialogue(teacher).contains("南边"), "完成后的老师对话应指引展览室");
        check(state.player().carry(notebook), "测试背包应能再收下同名笔记");
        check(quest.deliver().contains("已经交付"), "重复交付应提示此前已完成");
        equal(Collections.singletonList(notebook), state.player().inventory());
    }

    /** 原笔记缺失时，背包空间足够才会获得管理员提供的副本。 */
    private static void lendsNotebookWhenItFits() {
        CampusMap map = new CampusMap();
        GameState state = new GameState(map.room("lab"));
        LabQuest quest = state.labQuest();
        quest.dialogue(CampusPeople.at(state.getCurrentRoom()));
        Room theater = map.room("theater");
        theater.removeItem(theater.findItem("notebook"));
        state.moveTo(theater);
        CampusPeople.Person librarian = CampusPeople.at(theater);
        check(state.player().carry(new Item("box", "A box.", 151)), "只留 249 克空间");
        check(quest.dialogue(librarian).contains("250 克"), "空间差 1 克时应说明需要的容量");
        check(!state.player().carries("notebook"), "容量不足时应拒绝提供副本");
        equal(Player.TransferResult.SUCCESS, state.player().drop("box"));
        check(quest.dialogue(librarian).contains("背包"), "空间足够后应提供副本");
        equal(LabQuest.Stage.RETURNING, quest.stage());
    }

    /** 同一校园中的两名玩家有各自的出口，首次到访才记入成就。 */
    private static void unlocksExhibitForOnePlayer() {
        CampusMap map = new CampusMap();
        Room lab = map.room("lab");
        GameState ready = new GameState(new Player("Ready", lab));
        GameState other = new GameState(new Player("Other", lab));
        equal(null, ready.exit("south"));
        ready.labQuest().dialogue(CampusPeople.at(lab));
        check(ready.player().carry(new Item("notebook", "Notes.", 250)), "测试背包应能放入笔记");
        ready.labQuest().deliver();
        equal(map.room("exhibit"), ready.exit("south"));
        equal(null, other.exit("south"));
        ready.completeNewGoals(TEST_DATE, goal -> { });
        check(!ready.progress().isComplete(Goal.EXHIBIT_VISITOR), "解锁出口尚未等于到访");
        ready.moveTo(ready.exit("south"));
        ready.completeNewGoals(TEST_DATE, goal -> { });
        check(ready.progress().isComplete(Goal.EXHIBIT_VISITOR), "到访后应解锁成就");
    }

    /** 在不同地点检查五种交付状态，失败时返回与任务界面相同的提示。 */
    private static void guidesDelivery() {
        CampusMap map = new CampusMap();
        GameState state = new GameState(map.start());
        LabQuest quest = state.labQuest();
        equal(LabQuest.DeliveryStatus.NOT_ACCEPTED, quest.deliveryStatus());
        equal(LabQuest.DeliveryStatus.NOT_ACCEPTED.hint, quest.deliver());

        state.moveTo(map.room("lab"));
        quest.dialogue(CampusPeople.at(state.getCurrentRoom()));
        state.moveTo(map.start());
        equal(LabQuest.DeliveryStatus.MISSING_NOTEBOOK, quest.deliveryStatus());
        equal(LabQuest.DeliveryStatus.MISSING_NOTEBOOK.hint, quest.deliver());

        check(state.player().carry(new Item("notebook", "Notes.", 250)), "测试背包应能放入笔记");
        equal(LabQuest.DeliveryStatus.WRONG_LOCATION, quest.deliveryStatus());
        equal(LabQuest.DeliveryStatus.WRONG_LOCATION.hint, quest.deliver());
        check(state.player().carries("notebook"), "地点错误时应保留笔记");
        state.moveTo(map.room("lab"));
        equal(LabQuest.DeliveryStatus.READY, quest.deliveryStatus());
        quest.deliver();
        state.moveTo(map.start());
        equal(LabQuest.DeliveryStatus.COMPLETED, quest.deliveryStatus());
        equal(LabQuest.DeliveryStatus.COMPLETED.hint, quest.deliver());
    }

    /** 通过正式命令入口执行两次交付，核对实际发放的奖励和剩余物品。 */
    private static void settlesGiveOnce() {
        GameState state = new GameState(new CampusMap().start());
        try (java.io.PrintStream output = new java.io.PrintStream(new java.io.ByteArrayOutputStream())) {
            GameSession session = new GameSession(state, Main.createCommands(state, output), output);
            session.execute("go south");
            session.execute("talk professor");
            check(state.player().carry(new Item("notebook", "Original.", 250)), "应能放入用于交付的笔记");
            Item copy = new Item("notebook", "Small copy.", 100);
            check(state.player().carry(copy), "应能另外放入一本同名笔记");
            int before = state.player().limit();
            session.execute("give notebook");
            equal(before + 25, state.player().limit());
            equal(Collections.singletonList(copy), state.player().inventory());
            session.execute("give notebook");
            equal(before + 25, state.player().limit());
            equal(Collections.singletonList(copy), state.player().inventory());
            check(state.progress().isComplete(Goal.LAB_VISIT), "寻访应已结算");
        }
    }
}
