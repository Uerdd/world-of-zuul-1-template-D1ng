package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 该类是传送房间，玩家进入时会随机到达已配置的普通房间。
 */
final class TeleportRoom extends Room
{
    /** 传送时可选择的普通房间。 */
    private final List<Room> destinations;
    /** 每次进入时用于选取目的地。 */
    private final Random random = new Random();

    /**
     * 创建通往指定房间的传送房间。
     *
     * @param description 传送房间的描述
     * @param destinations 至少一个非空普通房间
     * @throws IllegalArgumentException 没有目的地，或目的地为空或为传送房间
     * @throws NullPointerException 目的地列表为空引用
     */
    TeleportRoom(String description, List<Room> destinations)
    {
        super("teleport", description);
        this.destinations = new ArrayList<>(destinations);
        if (this.destinations.isEmpty()) {
            throw new IllegalArgumentException("Teleport room needs a destination");
        }
        for (Room destination : this.destinations) {
            if (destination == null || destination instanceof TeleportRoom) {
                throw new IllegalArgumentException("Teleport destinations must be ordinary rooms");
            }
        }
    }

    /** {@inheritDoc} */
    @Override
    Room resolveArrival()
    {
        return destinations.get(random.nextInt(destinations.size()));
    }
}
