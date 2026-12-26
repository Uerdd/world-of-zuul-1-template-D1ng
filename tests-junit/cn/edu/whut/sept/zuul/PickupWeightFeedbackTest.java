package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 该类验证拾取超重时的提示及物品状态。 */
final class PickupWeightFeedbackTest {
    /** 背包只剩 100 克时拾取 250 克的笔记，应报告差额并保留原有物品位置。 */
    @Test
    void reportsHowMuchCapacityIsMissing() {
        Room room = new Room("a test room");
        Item notebook = new Item("notebook", "Lab notes.", 250);
        room.addItem(notebook);
        GameState state = new GameState(room);
        Item textbook = new Item("textbook", "A heavy book.", 300);
        assertTrue(state.player().carry(textbook));

        ByteArrayOutputStream text = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(text)) {
            TakeCommand take = new TakeCommand(state, output);
            assertFalse(take.execute(new Command("take", Collections.singletonList("notebook"))));
        }

        String message = text.toString();
        assertTrue(message.contains("Item weight: 250 g."), message);
        assertTrue(message.contains("Free capacity: 100 g."), message);
        assertTrue(message.contains("Free up 150 g"), message);
        assertSame(notebook, room.findItem("notebook"));
        assertEquals(Collections.singletonList(textbook), state.player().inventory());
    }

    /** 物品重量刚好等于剩余容量时，拾取成功并记录探索进度。 */
    @Test
    void picksUpAnItemThatExactlyFillsTheBackpack() {
        Room room = new Room("a test room");
        Item notebook = new Item("notebook", "Lab notes.", 250);
        room.addItem(notebook);
        GameState state = new GameState(room);
        assertTrue(state.player().carry(new Item("textbook", "A book.", 150)));

        ByteArrayOutputStream text = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(text)) {
            TakeCommand take = new TakeCommand(state, output);
            assertFalse(take.execute(new Command("take", Collections.singletonList("notebook"))));
        }

        assertEquals("Taken: notebook.", text.toString().trim());
        assertEquals(0L, state.player().remainingCapacity());
        assertTrue(state.player().inventory().contains(notebook));
        assertNull(room.findItem("notebook"));
        assertTrue(state.progress().records(ExplorationProgress.Activity.COLLECT).contains("notebook"));
    }
}
