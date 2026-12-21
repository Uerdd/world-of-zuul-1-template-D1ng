package cn.edu.whut.sept.zuul;

import java.sql.SQLException;

/** 该接口定义游戏进度和界面设置的存取边界。 */
interface GameStore {
    /** 未设置字号的玩家使用此默认值。 */
    int DEFAULT_FONT_SIZE = 26;

    /**
     * 恢复本数据库的房间物品。
     *
     * @param map 接收存档物品的地图
     * @throws SQLException 无法读取地图存档
     */
    void loadWorld(CampusMap map) throws SQLException;

    /**
     * 读取已保存的玩家，首次启动时在校门创建玩家。
     *
     * @param name 玩家名
     * @param map 此会话使用的地图
     * @return 玩家及其回退记录和探索进度
     * @throws SQLException 无法读取玩家存档
     */
    GameState loadPlayer(String name, CampusMap map) throws SQLException;

    /**
     * 在一次事务中保存玩家、探索进度和地图物品。
     *
     * @param state 玩家及其回退记录
     * @param map 被保存的地图
     * @throws SQLException 无法保存进度
     */
    void save(GameState state, CampusMap map) throws SQLException;

    /**
     * 读取玩家的界面字号。
     *
     * @param name 玩家名
     * @return 保存的字号或默认字号
     * @throws SQLException 无法读取设置
     */
    int loadFontSize(String name) throws SQLException;

    /**
     * 保存玩家的界面字号。
     *
     * @param name 玩家名
     * @param size 字号
     * @throws SQLException 无法保存设置
     */
    void saveFontSize(String name, int size) throws SQLException;
}
