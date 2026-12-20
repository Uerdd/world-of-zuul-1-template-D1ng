package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.List;

/** 该类是物品清单的输出工具，统一展示物品明细和总重量。 */
final class ItemDisplay {
    /** 该工具类仅通过静态方法使用。 */
    private ItemDisplay() { }

    /**
     * 将指定容器的物品和合计重量写入输出流。
     *
     * @param output 用于显示物品清单的输出流
     * @param title 清单标题
     * @param items 按展示顺序排列的物品
     */
    static void print(PrintStream output, String title, List<Item> items) {
        output.println(title + ":");
        for (Item item : items) {
            output.println("- " + item.getName() + ": " + item.getDescription()
                    + " (" + item.getWeightGrams() + " g)");
        }
        output.println("Total: " + items.stream().mapToLong(Item::getWeightGrams).sum() + " g.");
    }
}
