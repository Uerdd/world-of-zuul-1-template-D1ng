package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.List;

/** 该类统一展示物品明细和总重量。 */
final class ItemDisplay {
    private ItemDisplay() { }

    /** 将指定容器的物品和合计重量写入输出流。 */
    static void print(PrintStream output, String title, List<Item> items) {
        output.println(title + ":");
        for (Item item : items) {
            output.println("- " + item.getName() + ": " + item.getDescription()
                    + " (" + item.getWeightGrams() + " g)");
        }
        output.println("Total: " + items.stream().mapToLong(Item::getWeightGrams).sum() + " g.");
    }
}
