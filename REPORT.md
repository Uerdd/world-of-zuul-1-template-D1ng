# 软件工程实践一报告

## 样例工程代码结构分析

World of Zuul 是一个 Java 文字冒险游戏。玩家从大学正门外出发，通过终端输入命令在预设的校园地图中移动。原始样例支持 `go`（移动）、`help`（查看帮助）和 `quit`（退出）。

### 工程组成

源码位于 `src/cn/edu/whut/sept/zuul/`，六个类都属于 `cn.edu.whut.sept.zuul` 包。

| 类 | 职责 |
| --- | --- |
| `Main` | 程序入口。`main()` 创建 `Game` 对象并调用 `play()`。 |
| `Game` | 创建并连接五个地点，记录玩家当前所在的房间，循环读取和处理命令。 |
| `Room` | 表示地图中的一个地点，保存描述和出口。`getExit()` 按方向查找相邻房间，`getLongDescription()` 返回包含出口的房间描述。 |
| `Parser` | 使用 `Scanner` 读取一行输入，取前两个词，借助 `CommandWords` 判断第一个词是否为有效命令，并返回 `Command` 对象。 |
| `CommandWords` | 保存 `go`、`quit` 和 `help` 三个命令词，供输入校验和帮助列表使用。 |
| `Command` | 保存解析后的命令词和可选的第二个词，提供判断命令是否未知、是否带有第二个词的方法。 |

### 原始样例工程 UML 类图

```mermaid
classDiagram
    class Main {
        +main(String[] args) void$
    }

    class Game {
        -Parser parser
        -Room currentRoom
        +Game()
        +play() void
        -createRooms() void
        -printWelcome() void
        -processCommand(Command command) boolean
        -printHelp() void
        -goRoom(Command command) void
        -quit(Command command) boolean
    }

    class Room {
        -String description
        -HashMap exits
        +Room(String description)
        +setExit(String direction, Room neighbor) void
        +getShortDescription() String
        +getLongDescription() String
        -getExitString() String
        +getExit(String direction) Room
    }

    class Parser {
        -CommandWords commands
        -Scanner reader
        +Parser()
        +getCommand() Command
        +showCommands() void
    }

    class CommandWords {
        -String[] validCommands$
        +CommandWords()
        +isCommand(String aString) boolean
        +showAll() void
    }

    class Command {
        -String commandWord
        -String secondWord
        +Command(String firstWord, String secondWord)
        +getCommandWord() String
        +getSecondWord() String
        +isUnknown() boolean
        +hasSecondWord() boolean
    }

    Main ..> Game : 创建并启动游戏
    Game --> Parser : 持有解析器
    Game --> Room : 记录当前房间
    Game ..> Command : 处理解析结果
    Parser --> CommandWords : 持有命令词表
    Parser ..> Command : 创建并返回命令
    Room --> "0..*" Room : 出口指向相邻房间

    note for Room "exits 的键是 String 类型的方向，值是 Room 类型的相邻房间"
    note for CommandWords "validCommands 在源码中声明为 static final"
```

### 类之间的关系

图中 `+` 表示 `public`，`-` 表示 `private`，`$` 表示 `static`。实线箭头表示通过字段保存的对象引用，虚线箭头表示在方法中创建或使用其他类的对象。

- **启动和控制。** `Main.main()` 创建 `Game` 并调用 `play()`。`Game` 通过 `parser` 字段持有一个 `Parser`，通过 `currentRoom` 字段记录玩家所在的 `Room`。每次循环中，`Game` 读取一个 `Command`，再交给 `processCommand()` 处理。
- **解析和识别。** `Parser` 持有一个 `CommandWords`，用它判断命令词是否有效。`Parser.getCommand()` 创建并返回一个 `Command`，把输入的解析结果交给 `Game`。当玩家输入 `help` 时，`Game` 也通过 `Parser` 让 `CommandWords` 输出有效命令列表。
- **地图和出口。** `Room.exits` 的源码类型是 `HashMap<String, Room>`。每条映射把一个方向关联到一个目的房间，所以 `Room` 在类图中有指向自身的关联。`0..*` 表示一个房间可以有零个或多个出口目标。大学正门外、阶梯教室、校园酒吧、计算机实验室和计算机管理办公室是 `Game.createRooms()` 创建的五个 `Room` 对象。

### 本地运行示例

1. 输入 `help` 时，`Game.processCommand()` 调用 `printHelp()`。帮助信息由 `Game` 打印，命令列表则由 `Parser.showCommands()` 调用 `CommandWords.showAll()` 输出。终端列出 `go`、`quit` 和 `help`，然后继续等待输入。
2. 在大学正门外输入 `go east` 时，`Parser` 将 `go` 和 `east` 保存到一个 `Command` 中。`Game.processCommand()` 将命令交给 `goRoom()`，后者调用当前房间的 `getExit("east")` 找到阶梯教室，更新 `currentRoom` 并显示新房间和它的西向出口。
3. 在阶梯教室输入 `go north` 时，`getExit("north")` 返回 `null`。游戏显示 `There is no door!`，玩家仍留在阶梯教室。随后输入 `go west` 可以回到正门外，再输入 `go south` 就能进入计算机实验室。
4. 输入 `quit` 时，`Game.quit()` 发现命令没有第二个词，返回 `true`。`play()` 的循环随之结束，终端显示 `Thank you for playing.  Good bye.`，然后返回 PowerShell。若输入 `quit now`，游戏会显示 `Quit what?` 并继续等待输入。
