# 软件工程实践一报告

## 一、样例工程代码结构分析

**记录日期：2026 年 12 月 12 日。** 对应提交 `20af19c`。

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

## 二、找出若干设计缺陷和改进点，并进行修正

**记录日期：2026 年 12 月 16 日。** 对应提交 `e984f3e`。此前于 2026 年 12 月 13 日完成样例代码的 Javadoc 和包级注释，见提交 `6b5b1f0`。

**改进前的检查。** 以添加注释后的提交 `6b5b1f0` 为基线，使用 JDK 8 的 `javac -Xlint:all` 编译，未出现警告。通过源码审查发现了命令分派难以扩展、地图构建和游戏循环集中在 `Game`、解析器直接依赖终端等设计问题。运行原版复现了两个行为问题。输入 `go east extra` 后仍会进入阶梯教室，输入 `go south` 后直接结束输入会抛出 `NoSuchElementException`，退出状态码为 `1`。

| 改进点 | 原版表现与原因 | 修正后的设计 |
| --- | --- | --- |
| 1. 命令分派难以扩展 | 每增加一个命令，都要在 `Game.processCommand()` 中增加 `if/else if`，还要在 `CommandWords` 中登记同一个命令词。只登记命令词时，帮助会列出它，但游戏不会执行它。 | **命令模式（Command Pattern）。** `GoCommand`、`HelpCommand` 和 `QuitCommand` 分别封装各自的行为，并实现 `GameAction` 接口。`Game` 从 `CommandWords` 注册表查找处理器，通过多态调用 `execute()`。`help` 也从同一张表读取命令词，新增命令时只需实现处理器并注册，无需在 `processCommand()` 中添加分支。 |
| 2. 多余参数被忽略 | `Parser` 原来只读取前两个词，输入 `go east extra` 仍会向东移动。 | **分离解析和参数校验。** `Parser.parse()` 保留全部参数，`Command` 用只读列表保存它们。`GoCommand` 要求恰好一个方向参数，`HelpCommand` 和 `QuitCommand` 要求无参数。输入 `go east extra` 时，游戏提示 `Usage: go <direction>`，玩家留在原地。 |
| 3. 输入结束时异常退出 | 原版直接调用 `Scanner.nextLine()`，脚本读完且没有 `quit` 时抛出 `NoSuchElementException`。发生读取故障时也看不到原始错误。 | **区分输入结束与读取故障。** `Game` 通过 `BufferedReader.readLine()` 读取输入。返回 `null` 时正常结束，空行仍交给解析器。读取失败抛出 `IOException`，由 `Main` 捕获并报告原因。正常结束返回状态码 `0`，读取失败返回 `1`。 |
| 4. 地图构建与运行流程集中在 `Game` | `Game` 既设置五个地点、出口和起点，也负责游戏循环。修改地图配置和修改运行流程都需要编辑这个类。 | **静态工厂方法。** `CampusMap.createStartRoom()` 集中创建五个房间、连接出口并返回起点。`Main` 用起点初始化 `GameState`，`GoCommand` 在找到目标房间后更新位置。地图构建和游戏循环由不同的类负责，体现了单一职责原则。 |
| 5. 命令解析与终端交互耦合 | 原 `Parser` 打印提示、读取 `System.in` 并拆解命令。直接测试解析规则需要先准备终端输入。 | **构造方法注入。** `Main` 创建 `Game` 时传入 `Reader` 和 `PrintStream`。命令行运行时接入终端，测试时可以传入 `StringReader` 并捕获输出。`Parser.parse()` 只接收字符串，解析规则可以独立测试。 |

### 修正后的 UML 类图

图中列出改进后各类的主要成员。实线箭头表示持有引用，虚线箭头表示在方法中使用或创建对象，带空心三角的虚线表示实现接口。

```mermaid
classDiagram
    direction LR
    class Main {
        +main(String[] args) void$
        ~run(Reader input, PrintStream output, PrintStream errors) int$
        ~createCommands(GameState state, PrintStream output) CommandWords$
    }
    class Game {
        -BufferedReader input
        -PrintStream output
        +play() void
        -processCommand(Command command) boolean
    }
    class Parser {
        +parse(String line) Command
    }
    class Command {
        -String commandWord
        -List~String~ arguments
        +getCommandWord() String
        +getArguments() List~String~
    }
    class CommandWords {
        -Map actions
        ~register(String word, GameAction action) void
        ~find(String word) GameAction
        ~words() Set~String~
    }
    class GameAction {
        <<interface>>
        +execute(Command command) boolean
    }
    class GoCommand {
        +execute(Command command) boolean
    }
    class HelpCommand {
        +execute(Command command) boolean
    }
    class QuitCommand {
        +execute(Command command) boolean
    }
    class CampusMap {
        ~createStartRoom() Room$
    }
    class GameState {
        -Room currentRoom
        ~getCurrentRoom() Room
        ~moveTo(Room destination) void
    }
    class Room {
        +setExit(String direction, Room neighbor) void
        +getExit(String direction) Room
        +getLongDescription() String
    }

    Main ..> Game : 组装并启动
    Main ..> CampusMap : 创建地图
    Main ..> GameState : 初始化位置
    Main ..> CommandWords : 注册内置命令
    Game --> Parser : 解析输入
    Game --> CommandWords : 查找处理器
    Game --> GameState : 读取起始位置
    Game ..> GameAction : 调用执行方法
    Game ..> Command : 分派解析结果
    Parser ..> Command : 创建解析结果
    CommandWords --> "0..*" GameAction : 保存处理器
    GameAction ..> Command : 接收命令
    GameAction <|.. GoCommand
    GameAction <|.. HelpCommand
    GameAction <|.. QuitCommand
    GoCommand --> GameState : 更新玩家位置
    GoCommand ..> Room : 查找并显示目标房间
    HelpCommand --> CommandWords : 读取命令列表
    CampusMap ..> Room : 创建房间并连接出口
    GameState --> Room : 当前房间
    Room --> "0..*" Room : 出口连接
```

`Main` 创建地图和游戏状态，并在 `createCommands()` 中注册内置命令。收到 `go east` 时，`Game` 将一行输入交给 `Parser`，得到命令词 `go` 和参数 `east`。`processCommand()` 用命令词在注册表查找处理器，再通过 `GameAction.execute()` 执行。`GoCommand` 校验参数，根据当前房间的出口找到目的地，再更新玩家位置。执行 `help` 时，`HelpCommand` 从同一张表读取命令词。

新增命令时，可以实现一个 `GameAction` 并在组装处注册一次。分派方法可以继续使用原来的查表和调用流程，体现了开闭原则。游戏循环、命令解析、地图构建和各命令行为分别由对应的类承担，体现了单一职责原则。

### 测试用例与结果

测试入口是 [DesignRegressionTest.java](tests/cn/edu/whut/sept/zuul/DesignRegressionTest.java)。解析器用例直接调用 `Parser.parse()`，属于单元测试。其余用例向游戏传入预设命令或模拟读取故障，再检查输出与退出状态，验证多个类能否正确协作。

| 用例 | 输入与验证结果 |
| --- | --- |
| 命令解析 | 输入含空格和制表符的 `go east extra`，得到 `go` 及按顺序排列的 `east`、`extra`。空白行没有命令词或参数。 |
| 参数校验 | `go east extra` 提示正确用法，玩家留在原地。缺少方向、方向没有出口、帮助带参数、退出带参数和未知命令均提示相应信息。只有合法的 `go east` 进入阶梯教室，`quit` 后的命令不再执行。 |
| 校园地图 | 按路线遍历全部五个地点和八条有向连接，依次到达预期房间。 |
| 新增命令 | 仅在测试中注册 `inspect`，`help` 就会列出它，输入 `inspect campus` 会执行对应处理器。测试复用了现有的 `processCommand()`。 |
| 正常输入结束 | 无输入或读完最后一条命令时均正常退出，状态码为 `0`。空行仍会按普通输入处理。 |
| 输入读取失败 | 模拟 `IOException` 时，错误输出包含故障原因，状态码为 `1`。 |

使用 JDK 8 编译并运行测试，六组用例全部通过。

**改进后的代码检查。** 使用 JDK 8 对游戏源码和测试源码运行 `javac -Xlint:all`，编译通过且无警告。使用 `javadoc -private -Xdoclint:all` 检查 Javadoc 注释，文档生成成功，未报告问题。

## 三、功能扩充

### 3.1 新增 4 项功能：房间物品查看、单步返回、连续回退、随机传送

**记录日期：2026 年 12 月 19 日。**

| 扩充内容 | 实现与面向对象设计 |
| --- | --- |
| 1. 房间物品与 `look` | 新增 `Item` 类保存物品名称、描述和重量，重量以克为单位。`Room` 用列表存放多件物品。`LookCommand` 显示当前房间、出口和全部物品。校门外放有校园地图和传单，房间没有物品时会给出提示。 `Room` 通过只读接口提供物品清单，`LookCommand` 实现 `GameAction`，负责把房间信息呈现给玩家，体现了封装与单一职责。 |
| 2. 单步返回 | 输入一次 `back`，回到上一次成功移动前的房间。没有可回退的记录时，`BackCommand` 给出提示，玩家留在原地。 `BackCommand` 校验参数并显示结果，`GameState.goBack()` 负责改变当前位置，体现了单一职责原则。 |
| 3. 连续回退 | `GameState` 用栈保存每次成功移动前的位置。每输入一次 `back`，就取出最近一条记录。连续输入可以沿原路线退回起点。方向无效或参数错误时，移动历史保持不变。 `GameState` 封装栈的入栈与出栈操作，命令只调用移动和回退方法。位置与历史记录由同一对象维护，体现了封装原则。 |
| 4. 随机传送房间 | 从实验室输入 `go up` 进入 `TeleportRoom`，玩家会随机到达校门外、阶梯教室、校园酒吧或计算机管理办公室。游戏会显示实际到达的房间。进入传送房间和自动传送合计记为一步，传送后输入一次 `back` 即可回到实验室。 `TeleportRoom` 继承 `Room` 并重写 `resolveArrival()`。`GameState` 通过 `Room` 引用调用该方法，普通房间返回自身，传送房间返回随机落点，体现了继承与多态。 |

`LookCommand` 和 `BackCommand` 实现了现有的 `GameAction` 接口，在 `Main` 的命令注册处登记后即可执行，并自动出现在 `help` 列表中。`Game.processCommand()` 沿用上一阶段的分派逻辑。普通房间进入时返回自身作为落点，`TeleportRoom` 重写这一行为，在预设地点中随机选择实际落点。

#### 运行验证

- 在校门外输入 `look`，能看到校园地图和传单的描述与重量。到校园酒吧后输入 `look`，会提示该房间没有物品。
- 从校门外依次输入 `go south`、`go east`、`back`、`back`，依次到达实验室、办公室、实验室、校门外。额外输入 `back` 会提示没有返回记录，玩家仍留在校门外。
- 从实验室进入传送房间 24 次，四个候选地点都实际出现过。每次传送后，`look` 显示实际落点，输入一次 `back` 均能回到实验室。

使用 JDK 8 编译并运行了上一阶段的六组测试，全部通过。上述新功能通过命令行验证。本轮扩充完成后补充的单元测试见第四节。

### 3.2 新增 8 项功能：玩家建模、背包负重、拾取与放下、物品统计、魔法饼干、网络多人、单机图形界面、SQLite 存档

**记录日期：2026 年 12 月 20 日。**

| 扩充内容 | 实现与面向对象设计 |
| --- | --- |
| 5. 玩家建模 | `Player` 封装玩家姓名和当前位置。`GameState` 管理移动及回退记录，`Room` 管理房间物品。 玩家数据、移动历史和房间物品分别由各自所属的对象管理，体现了封装与单一职责。 |
| 6. 背包负重 | `Player` 用列表保存随身物品，初始负重上限为 400 克。拾取超重时会给出提示，房间和背包的物品保持原状。 `Player.take()` 统一校验负重，并通过操作结果向命令报告是否超重。背包通过只读接口提供给调用方，体现了封装原则。 |
| 7. 拾取与放下 | `take <物品名>` 从当前房间拾取物品，`drop <物品名>` 将一件随身物品放回房间，`drop all` 放下全部物品。 `TakeCommand` 和 `DropCommand` 只解析参数并显示结果，实际转移由 `Player` 和 `Room` 协作完成，体现了命令模式与单一职责。 |
| 8. 物品统计 | `items` 分别列出房间物品和随身物品，显示两个清单的总重及玩家负重上限。 `ItemsCommand` 和 `LookCommand` 共用 `ItemDisplay` 输出清单及总重量。修改清单格式可以集中在同一个类中，体现了单一职责与代码复用。 |
| 9. 魔法饼干 | 地图在普通房间中随机放置一块 20 克的魔法饼干。拾取后输入 `eat cookie` 会消耗饼干，并将负重上限提高 250 克。 `Item` 保存物品提供的负重增量，`Player.eatCookie()` 负责消耗物品并更新负重上限，`EatCommand` 负责参数校验和反馈，体现了封装与单一职责。 |
| 10. 网络多人 | `OnlineServer` 管理账号、连接和共享地图，每个登录账号拥有独立玩家状态，同一个物品由服务器按顺序处理拾取。`OnlineClient` 负责终端交互，玩家可注册或登录，通过 `who` 查看在线玩家。默认支持本机双客户端，跨设备模式使用 TLS 并验证服务器身份。 客户端负责输入输出，服务端负责共享状态和会话顺序，多人会话复用 `GameSession` 的命令分派，体现了单一职责。 |
| 11. 单机图形界面 | `SwingGameView` 提供地图移动、查看、回退、背包、拾取和丢弃等操作。`CampusMapPanel` 把可到达的房间绑定到场景中的建筑和地点名称，`CampusArtwork` 绘制建筑、校园道路和背包人物。走路、回退和传送时，人物动画跟随游戏实际位置。窗口和终端都通过 `GameSession` 查表调用 `GameAction`，复用同一套游戏规则。 `SwingGameView` 组合地图面板和游戏会话。地图负责绘制和转发移动指令，游戏会话负责执行规则，体现了单一职责与组合复用。 |
| 12. SQLite 存档 | `GameStore` 定义存取接口，`SqliteGameStore` 实现 SQLite 持久化。房间物品、背包、负重、当前位置及回退历史在同一事务中保存。单机按玩家档案保存，窗口字号也会在下次启动时恢复。多人模式另存账号和共享世界。 `SwingGameView` 通过 `GameStore` 接口访问存档，SQL 和事务由 `SqliteGameStore` 封装，体现了依赖倒置与单一职责。 |

`Player` 返回操作结果，由命令处理器决定怎样向玩家提示。这使负重规则能用于不同界面。`GameSession` 管理解析和分派，各入口管理自己的输入输出，延续了单一职责原则和命令模式。原有类图记录各阶段当时的结构，最终类图将在后续整理。

#### 启动方式

从项目根目录运行以下 PowerShell 命令。需要 JDK 8 或更高版本，并确保 PowerShell 能运行 `java` 和 `javac`。首次运行窗口或多人模式需要联网下载 SQLite JDBC 驱动。

```powershell
.\run-game.ps1 terminal
.\run-game.ps1 gui Traveler
```

如果 Windows PowerShell 提示禁止运行脚本，可以用以下方式单次启动。该选项只作用于这次启动的 PowerShell 进程。运行其他模式时，替换脚本名后的参数即可。

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\run-game.ps1 gui Traveler
```

同机多人演示使用三个 PowerShell 窗口。先在第一个窗口启动服务端并等待它开始监听，再在另外两个窗口分别启动客户端。

```powershell
.\run-game.ps1 server 5678
.\run-game.ps1 client localhost 5678 Alice register
.\run-game.ps1 client localhost 5678 Bob register
```

客户端会提示输入密码，之后用 `login` 代替 `register`。同机演示使用 `localhost`。跨设备时，服务端和客户端都加 `--tls`，并分别在 JVM 中配置服务端密钥库（`javax.net.ssl.keyStore`）和客户端信任库（`javax.net.ssl.trustStore`）。客户端使用与证书一致的主机名。两种模式的数据库保存在本地 `data/` 下。

#### 运行验证

- 用两个客户端验证注册、登录、拒绝错误密码和重复在线，以及共享物品的拾取与放下。
- 验证超重时物品留在房间、`drop all` 归还物品、饼干被消耗且负重从 400 克提高到 650 克。
- 重启服务并再次登录，确认能恢复背包、负重和回退记录。用临时证书测试了 TLS 登录与服务器身份验证。
- 在 Swing 窗口验证点击建筑和地点名称可以移动，传送后人物出现在实际落点。另验证了拾取后背包刷新、字号放大，以及重新读取数据库后恢复所在房间和字号。
- Java 8 编译检查和原有六组回归测试通过。本轮新增功能采用集成验证。

### 3.3 新增 3 项功能并优化 2 项界面操作（校园人物对话、探索任务、探索成就、地图地点按钮、游戏操作按钮）

**记录日期为 2026 年 12 月 21 日。**

| 扩充内容 | 实现与面向对象设计 |
| --- | --- |
| 13. 校园人物对话 | 在大学正门、阶梯教室和计算机实验室分别设置校园向导、图书管理员和实验室老师。人物资料与台词由 `CampusPeople` 管理。`TalkCommand` 根据当前房间查找可交谈人物，支持界面上的「交谈」按钮和 `talk [人物名]` 命令。 人物资料与命令处理分别由 `CampusPeople` 和 `TalkCommand` 负责。增加某个地点的人物或修改台词时，可以集中修改人物目录，体现了单一职责。 |
| 14. 探索任务 | 新增参观计算机实验室、拾取校园地图、与校园向导交谈、从实验室进入传送室四项任务。`ExplorationProgress` 根据实际到访、成功拾取和交谈记录判定任务完成，玩家可用「任务」按钮或 `quests` 查看进度。进入传送室即计入任务，人物仍移动到实际落点。 `GameState` 和相关命令记录成功发生的行为，`ExplorationProgress` 集中判断任务条件，`QuestsCommand` 读取完成状态，体现了封装与单一职责。 |
| 15. 探索成就与庆祝反馈 | 新增「迈出第一步」「校园探索者」「校园探险家」三项成就，可通过「成就」按钮或 `achievements` 查看。首次完成任务或解锁成就时，`AchievementDialog` 显示「恭喜！成就已达成。」和目标名称，并播放金色奖章与星点动画。弹窗按顺序显示，约三秒自动关闭。中文字体和字号跟随主界面，窗口按文字宽度调整，奖章与文字之间留出清楚的间距。 `ExplorationProgress` 判定成就是否达成，`AchievementsCommand` 查看结果，`AchievementDialog` 负责庆祝表现，体现了单一职责。 |
| 16. 地图地点按钮 | `CampusMapPanel` 根据当前位置和可用出口切换地点按钮样式。金色标记表示当前位置，绿边表示可前往地点，灰色空心标记表示暂不可前往。地点按钮支持悬停、按下和键盘焦点反馈，点击可用地点时仍由移动命令处理。 `CampusMapPanel` 通过创建时传入的回调提交 `go` 命令，房间移动由游戏逻辑执行。地图按钮的状态显示与移动规则各自独立，体现了单一职责。 |
| 17. 游戏操作按钮 | `GameButtonUI` 统一绘制地图按钮和普通操作按钮，处理圆角、边框、主次配色与交互反馈。「拾取」和「执行」使用主按钮样式，查看、统计等操作使用次按钮样式。当前位置无人可交谈时，「交谈」按钮禁用。 `GameButtonUI` 封装样式及绘制规则，按钮使用方负责选择样式和绑定动作。地图按钮和操作按钮共用绘制器，体现了封装与代码复用。 |

`TalkCommand`、`QuestsCommand` 和 `AchievementsCommand` 实现 `GameAction`，注册后复用已有命令分派流程。人物目录负责提供对话，`ExplorationProgress` 负责判定任务与成就，Swing 界面负责呈现提示。相关类、方法和参数使用 Javadoc 注释，传送计入进度等关键规则也有就地说明。

`SqliteGameStore` 按玩家在同一事务内保存到访地点、交谈人物和已拾取物品。重新加载时根据这些记录恢复任务与成就。对于旧存档，程序根据当前位置、回退记录和背包恢复能够确认的探索行为。

#### 运行验证

- 通过交谈、拾取校园地图、前往实验室和进入传送室，验证四项任务与三项成就能够达成。重复交谈只在首次完成目标时发出达成提示。
- 重新打开 SQLite 存档，验证任务与成就进度恢复、不同玩家的进度独立，以及旧存档可以继续加载。
- 在 Swing 窗口点击「交谈」，验证探索日志和庆祝弹窗均能显示任务完成提示。使用 22、26、30、34、38 五档字号检查弹窗布局，标题和任务名称均能完整显示。
- 使用 JDK 8 编译源码和测试，运行 Javadoc 检查。更新帮助列表的预期命令后，现有六组回归测试全部通过。

### 3.4 扩充 4 项功能：任务进度百分比、任务奖励、分类成就墙、成就详情

**记录日期为 2026 年 12 月 22 日。**

| 扩充内容 | 实现与面向对象设计 |
| --- | --- |
| 18. 任务进度百分比 | `ExplorationProgress` 统计已完成数量和任务总数，并计算百分比。图形界面的「任务」窗口用进度条和「2 / 4（50%）」等文字呈现完成情况，`quests` 命令也显示相同的统计结果。 进度的计算集中在 `ExplorationProgress`，终端命令和图形界面复用统计结果，各自负责显示，体现了单一职责。 |
| 19. 任务奖励 | 每项任务首次完成时，`GameState` 负责结算，调用 `Player` 将负重上限增加 25 克。任务窗口显示可得或已获得的奖励。在未使用魔法饼干的情况下，完成四项任务后，负重上限从 400 克提高到 500 克。 `ExplorationProgress` 封装目标完成状态，`GameState` 组织首次结算，`Player` 通过 `increaseLimit()` 更新自己的负重上限，体现了封装与单一职责。 |
| 20. 分类成就墙 | `ExplorationDialog` 按探索、收集和对话三个类别呈现成就，并标出每项成就的锁定状态。新增「校园新朋友」成就，与校园向导、图书管理员和实验室老师分别交谈后即可解锁。 成就目录集中定义分类与达成条件，成就墙读取目录生成列表。在现有类别中增加成就时，可以扩展目录并复用呈现流程，体现了开闭原则。 |
| 21. 成就详情 | 在成就墙选中一项成就，即可查看完成条件、解锁日期和提示。终端支持 `achievements [成就名称]` 查看详情。对于由旧存档恢复的成就，原始解锁日期无法确定时显示「日期未记录」。 `ExplorationProgress` 提供统一的成就详情，界面负责选择条目，终端负责解析名称，两种入口共用同一份详情，体现了单一职责与代码复用。 |

任务和成就的条件定义在 `ExplorationProgress` 中，终端命令与 Swing 窗口共用同一份进度及详情。SQLite 在同一事务中保存玩家负重与已完成目标，避免重启后对同一任务再次发放奖励。读取旧存档时，会根据已有记录补发能够确认已完成的任务奖励。

#### 运行验证

- 通过交谈、拾取地图、前往实验室和进入传送室，验证任务进度从 0% 到 50% 再到 100%，四项任务共增加 100 克负重上限。重复交谈或放下后重新拾取地图时，奖励只发放一次。
- 打开 Swing 任务窗口核对进度条和已获奖励。切换成就分类并选中不同条目，核对锁定状态、完成条件和解锁日期。
- 重新读取 SQLite 存档，验证任务进度、负重和解锁日期能够恢复，不同玩家的进度相互独立。旧存档可补领已完成任务的奖励，再次加载时不会重复发放。
- 使用 JDK 8 编译源码和测试，Javadoc 检查通过，原有六组回归测试全部通过。

### 3.5 改进 4 项功能（庆祝通知记录、旧存档兼容、任务与成就组件拆分、庆祝弹窗显示）

**记录日期为 2026 年 12 月 23 日。**

| 改进内容 | 实现与面向对象设计 |
| --- | --- |
| 22. 庆祝通知记录 | 主界面新增「通知记录」入口，按最近达成优先显示任务或成就名称及达成日期。弹窗关闭或重新进入游戏后，玩家仍可查看已保存的记录。旧记录的日期无法确定时显示「日期未记录」。 **封装与单一职责。** `ExplorationProgress` 封装目标的达成顺序和日期，通过只读接口提供记录。`NotificationPanel` 负责把记录呈现为列表，`SwingGameView` 在保存成功后将新达成的目标加入庆祝队列。 |
| 23. 旧存档兼容 | `SqliteGameStore` 启动时读取 SQLite 的 `user_version`，在事务中补齐缺失的进度表和目标结算表，并更新版本。加载档案时恢复已结算目标和日期，保留玩家原有进度及负重，避免重复发放奖励。 **封装与依赖倒置。** 数据表结构、版本判断和迁移事务由 `SqliteGameStore` 管理。图形界面通过 `GameStore` 接口请求存取，存档格式变化由实现类处理。 |
| 24. 任务与成就组件拆分 | `QuestPanel` 显示任务进度和奖励，`AchievementPanel` 显示分类成就及选中条目的详情，`AchievementDialog` 负责庆祝动画。`ExplorationDialog` 为任务、成就和通知记录提供通用窗口与关闭操作。 **单一职责与组合复用。** 各组件负责各自的呈现逻辑，主界面负责组装。新增使用现有分类和规则的目标时，可在 `ExplorationProgress` 的目标目录中定义名称及完成条件，面板会读取并呈现对应内容，体现了**开闭原则**。 |
| 25. 庆祝弹窗显示 | 弹窗沿用主界面当前的字体和字号，按字号调整文字间距和边距，再根据可用宽度换行。奖章与星点动画按实际经过的时间推进，约三秒后自动关闭。 **封装与单一职责。** `AchievementDialog` 接收提示文字和主界面字体，并在内部管理排版、绘制和动画计时。调整字号适配或动画时长可集中在弹窗类中。 |

#### 运行验证

- 在图形界面与校园向导交谈，确认进度保存后出现庆祝弹窗，且「通知记录」能查看同一条提示。通过重新读取存档验证记录顺序、日期及玩家间的进度隔离。
- 分别加载缺少进度表的旧存档和已有结算记录的未标版本存档，验证数据库能完成升级，已结算奖励再次加载时保持原值。
- 检查任务面板与分类成就墙。用 22、26、30、34、38 五档字号验证弹窗标题和正文完整显示，并验证较窄窗口中的换行及动画自动关闭。
- 使用 JDK 8 编译源码和测试，Javadoc 检查通过，原有六组回归测试全部通过。

### 3.6 扩充 4 项功能（多阶段任务、阶段对话、任务物品交付、新地图地点解锁）

**记录日期为 2026 年 12 月 24 日。**

| 扩充内容 | 实现与面向对象设计 |
| --- | --- |
| 26. 多阶段任务与当前目标 | 新增「实验室寻访」。`LabQuest` 根据接取记录、交付记录及玩家当前是否持有笔记，判断「等待接取」「寻找笔记」「交还笔记」「已完成」四种状态。任务面板和 `quests` 命令共用阶段说明，显示当前目标。**封装与单一职责。** 阶段转换由 `LabQuest` 管理，终端和图形界面负责呈现。 |
| 27. 人物对话随进度变化 | 实验室老师会发布任务、指引寻找笔记、提醒交付，并在任务完成后告知展览室的位置。阶梯教室的原笔记被取走时，图书管理员可以向正在寻找笔记且背包容量足够的玩家提供副本。**单一职责。** `TalkCommand` 查找并校验交谈对象，`LabQuest` 根据当前阶段选择任务对话。 |
| 28. 任务物品交付 | 玩家接取任务后，携带 `notebook` 回到计算机实验室，可以点击「交付」或输入 `give notebook`。成功后笔记从背包移除，首次完成任务时负重上限增加 25 克。**命令模式与封装。** `GiveCommand` 实现 `GameAction`，界面按钮和命令行共用命令入口。交付规则由 `LabQuest` 管理，背包修改由 `Player` 执行。 |
| 29. 解锁校园展览室 | `CampusMap` 定义实验室向南通往校园展览室的路线。完成「实验室寻访」后，当前玩家可以使用该出口，首次到访解锁「初访展览室」成就。**封装与单一职责。** `GameState` 根据玩家个人进度提供可用出口，文本命令和地图按钮共用这一判断。共享地图中的其他玩家继续按自己的进度解锁。 |

接取与交付记录复用 SQLite 的探索进度表，笔记是否仍在背包由背包存档恢复。交付结果、奖励和成就随玩家状态一起保存。旧档案中的「校园探险家」继续按原来的四项任务判定。

#### 运行验证

- 走完接取、拾取、交付和进入展览室的流程。未接任务、未持有笔记、地点错误或参数错误时均无法交付。成功交付后再次执行命令，奖励只发放一次。
- 在寻找笔记、携带笔记和首次到访展览室后分别保存并重新读取，验证阶段、位置、负重和成就能够恢复。验证已有成就和奖励得以保留。
- 检查共享地图中两名玩家的展览室权限，以及原笔记被取走后借用副本的流程。验证锁定时地图按钮不可用，解锁后点击会提交向南移动命令。
- 使用 JDK 8 编译源码和测试，Javadoc 检查通过，原有六组回归测试全部通过。

### 3.7 改进实验室寻访的交付提示

**记录日期为 2026 年 12 月 25 日。**

试走寻访路线时，「交付」变灰只能让我知道现在交不了。比如在校门带着笔记时，需要回实验室，但已经交过笔记时，再回去也没法交第二次。我把这次改动放在 `feature/lab-quest-feedback` 分支，先列出五种状态下玩家该看到的提示，再按这些情况改动和测试。

| 玩家状态 | 验收条件 |
| --- | --- |
| 尚未接取任务 | 提示到计算机实验室与老师交谈。 |
| 已接取，背包没有笔记 | 提示去阶梯教室寻找笔记，或向图书管理员询问。 |
| 带着笔记，人在其他地点 | 提示回实验室交付，尝试交付时保留笔记。 |
| 带着笔记，人在实验室 | 「交付」按钮可用，也可输入 `give notebook`。成功时移除一本笔记并发放一次奖励。 |
| 已经交付 | 提示从实验室向南前往校园展览室，再次尝试交付时保留现有背包和奖励。 |

把这些判断写在 `LabQuest` 里之后，任务面板和 `quests` 可以直接显示同一条行动提示，「交付」按钮也从同一结果决定是否可用。`give notebook` 会先检查这个状态，再决定是否从背包移除笔记。这样调整交付条件时，只需要在任务里改一次，界面和命令就能一起更新。

用例 E11 检查五种状态，E12 通过命令入口连续交付两次，核对剩余笔记和负重奖励，U08 检查玩家带着笔记离开与返回实验室后，任务面板是否显示对应的提示。本轮编译和 Javadoc 检查通过，42 项单元测试、6 项原有回归检查和 8 项集成测试全部通过。

### 3.8 改进 3 项功能（拾取超重提示、回退目的地、帮助命令示例）

**提交记录日期为 2026 年 12 月 26 日。**

| 改进内容 | 实现与面向对象设计 |
| --- | --- |
| 拾取超重提示 | 拾取失败时显示物品重量、剩余容量和需要腾出的重量。`Player` 统一计算剩余容量并判断能否装入，`TakeCommand` 根据拾取结果输出提示，让负重规则和文字提示各自集中在对应的类中。 |
| 回退目的地 | 悬停在「回退一步」时，可以先看到将返回的地点。`GameState` 提供历史中最近的地点，读取时不消耗记录。`SwingGameView` 用这个地点刷新按钮和提示，没有历史时禁用按钮。 |
| 帮助命令示例 | `help` 在命令词列表后给出 `go east`、`take campus map` 和 `give notebook` 的输入示例。`HelpCommand` 查询 `CommandWords`，只展示当前已注册命令的示例，仍按原来的规则处理额外参数。 |

#### 分支版本管理

我把一项功能及其测试放到一个 `feature/功能名` 分支，分支名用小写英文和连字符。三个分支依次从当时的 `master` 创建。每次修改和测试完成后，我先提交并推送功能分支，再在个人仓库中创建 PR，写清改动内容、测试方法和结果。确认 PR 中的文件后，用合并提交把它并入 `master`，同步本地后再建下一个分支。

| 功能分支 | 功能提交 | 合并版本 | PR |
| --- | --- | --- | --- |
| `feature/pickup-weight-feedback` | `a7077c7` | `9ca351a` | [PR #1](https://github.com/Uerdd/world-of-zuul-1-template-D1ng/pull/1) |
| `feature/back-destination-preview` | `a1392a6` | `a1c3939` | [PR #2](https://github.com/Uerdd/world-of-zuul-1-template-D1ng/pull/2) |
| `feature/help-command-examples` | `7697097` | `932b681` | [PR #3](https://github.com/Uerdd/world-of-zuul-1-template-D1ng/pull/3) |

我用 Git 短提交号定位每次修改后的版本，用提交说明标明改动内容。比如 `932b681` 是三个功能都合并后的版本，`24acb28` 是随后补齐测试的版本。回看记录时，想知道某个版本从哪里合进来，就看合并提交对应的 PR。想知道后来具体补了什么，就点开那次单独的测试提交。[JUnit 补充测试提交](https://github.com/Uerdd/world-of-zuul-1-template-D1ng/commit/24acb28)

#### 运行验证并测试

在项目根目录用 JDK 8 执行 `./run-junit.ps1`，运行 `tests-junit/` 下的 JUnit 5 用例。三个 PR 合并后，新增的 5 项 JUnit 用例、原有的 44 项单元测试、6 项回归检查和 8 项集成测试全部通过。随后我又单独补了 3 项边界用例，检查背包刚好装满、恢复移动历史后界面忙碌时的回退提示，以及 `help` 没有可展示示例时的输出。再次运行 JUnit，8 项全部通过。

## 四、单元测试

**记录日期为 2026 年 12 月 25 日。**

原有单元测试和集成测试编写在项目的 `tests/cn/edu/whut/sept/zuul/` 目录中。公开类 `单元测试` 放在同名的 `单元测试.java` 中，通过 JDK 8 直接编译执行。测试与游戏源码使用同一 Java 包，可以直接调用包级接口。各用例独立准备数据、执行操作并断言结果。命令输出使用内存流，传送回退用例使用唯一落点，Swing 组件在事件派发线程上按无窗口模式测试。第 3.8 节记录了后续加入的 JUnit 测试。

### 4.1 测试用例覆盖

下表逐项对应第二节的五项设计改进和第三节的 29 项扩充与优化。C、W、E、U、O 为单元测试编号，I 为涉及真实 SQLite、回环联机或桌面窗口的集成测试编号。一条用例可验证多项功能。

| 对应改进或功能 | 用例编号 | 主要断言 |
| --- | --- | --- |
| 设计改进 1 · 命令分派 | C04、C05、C10 | 注册后可查找并多态分派，重复注册保留原处理器，退出结果正确传回。 |
| 设计改进 2 · 多余参数校验 | C01、C06、C09 | 解析保留全部参数，多余移动参数及错误交付参数均被拒绝。 |
| 设计改进 3 · 输入结束和读取故障 | C11、C12 | 输入读完后正常退出，读取故障原样传给调用处。 |
| 设计改进 4 · 地图构建与游戏循环拆分 | W01 | 直接构造地图，核对原有八条有向连接。 |
| 设计改进 5 · 解析和终端交互解耦 | C01–C03、C10–C12 | 直接传入字符串验证解析与参数封装，用内存输入、输出及测试处理器验证游戏入口。 |
| 1 · 房间物品查看 | C07、W05 | 显示物品描述和重量，房间物品清单为只读。 |
| 2 · 单步返回 | W02 | 回到上一位置并消耗一条回退记录。 |
| 3 · 连续回退 | C06、W02 | 按后进先出的顺序回退，无效移动不增加历史，历史耗尽时原地停留。 |
| 4 · 随机传送 | W03、W04 | 落点属于预设候选范围，通过唯一落点验证传送后的单步回退。 |
| 5 · 玩家建模 | W02、W08、E10、I01 | 当前位置、物品和探索权限按玩家分别维护，保存后可恢复。 |
| 6 · 背包负重 | W06、W07 | 400 克可以拾取，401 克被拒绝，超重时两处物品保持原状。 |
| 7 · 拾取与放下 | W06–W08 | 覆盖拾取、单件放下、全部放下及背包为空。 |
| 8 · 物品统计 | C07 | 核对房间总重、背包总重及负重上限。 |
| 9 · 魔法饼干 | W09 | 食用后只增加一次负重上限，普通物品仍在背包。 |
| 10 · 网络多人 | O01、I05、I06 | 检查口令验证、注册与登录、重复上线、在线名单、共享物品、重启恢复及 TLS 主机名校验。 |
| 11 · 单机图形界面 | U04、U07、I08 | 验证地图按钮提交命令、双向步道动画坐标及真实主窗口的交谈和通知入口。 |
| 12 · SQLite 存档 | I01、I03、I04 | 重建存档服务后核对位置、回退历史、背包、房间物品、负重、字号和任务。模拟写入失败时检查事务回滚。 |
| 13 · 校园人物对话 | C08、E06、I08 | 只允许与当前房间的人交谈，成功交谈可触发或完成对应的探索任务。 |
| 14 · 探索任务 | E01、E05、E10 | 通过拾取、交谈、到访等记录完成目标，保留原有目标条件。 |
| 15 · 探索成就与庆祝反馈 | E04、E10、I07、I08 | 满足条件后解锁特定成就，真实弹窗能显示并自动关闭。 |
| 16 · 地图地点按钮 | U04、U05 | 锁定地点不可发送移动命令，解锁后可用，当前位置保留专用配色。 |
| 17 · 游戏操作按钮 | U05 | 在内存中绘制按钮，比较正常、悬停、按下及禁用状态。 |
| 18 · 任务进度百分比 | E01、U01 | 当前版本完成两项任务时显示 2 / 5（40%），成就不计入任务数。 |
| 19 · 任务奖励 | E02、E03、I02 | 重算或重新加载已完成的任务时不重复发放负重奖励。 |
| 20 · 分类成就墙 | E04、U02 | 核对探索、收集、对话分类以及选中成就时的状态显示。 |
| 21 · 成就详情 | E04、U02 | 核对解锁条件、提示、已保存日期和未解锁状态。 |
| 22 · 庆祝通知记录 | U03、I03、I08 | 只显示已保存范围内的通知，后达成的记录优先显示，验证重载和真实入口。 |
| 23 · 旧存档兼容 | E03、I02 | 没有进度表或版本号的旧档可继续加载，原有记录保留，未知日期不被改写。 |
| 24 · 任务与成就组件 | U01–U03、U06 | 分别构造任务面板、成就面板、通知列表和庆祝内容组件，核对各自的显示行为。 |
| 25 · 庆祝弹窗显示 | U06、I07 | 检查五档字号与窄窗口下的换行高度，再验证约三秒自动关闭。 |
| 26 · 多阶段任务与当前目标 | E06、U01、I03 | 完成接取、取得与放下笔记时状态切换正确，保存后能恢复任务阶段。 |
| 27 · 人物对话随进度变化 | C08、E06、E08、E09 | 老师根据阶段发布任务、提供线索或指引展览室，管理员借出副本时校验负重。 |
| 28 · 任务物品交付 | C09、E07、E08、I03 | 拒绝错误参数、未接取、空手或错误地点的交付，成功时只消耗一次笔记。 |
| 29 · 解锁校园展览室 | E10、U04、I03 | 实验室出口按玩家开放，首次到访后授予成就，档案重载后保留结果。 |
| 交付提示改进（第 3.7 节） | E11、E12、U08 | 五种交付状态有对应提示，任务面板随位置更新，重复交付不消耗额外笔记或发放奖励。 |

### 4.2 本地运行与结果

在项目根目录打开 PowerShell，先编译，再运行单元测试和原有回归测试。最后两条命令用于补充执行集成测试，需要桌面环境及游戏现有的 SQLite JDBC 驱动 `out/sqlite-jdbc-3.50.3.0.jar`。

```powershell
$classes = 'out/test-classes'
New-Item -ItemType Directory -Force -Path $classes | Out-Null
$sources = @(Get-ChildItem -Path src,tests -Recurse -Filter '*.java' | ForEach-Object FullName)
javac -encoding UTF-8 -Xlint:all -d $classes @sources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java '-Djava.awt.headless=true' -cp $classes 'cn.edu.whut.sept.zuul.单元测试'
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp $classes cn.edu.whut.sept.zuul.DesignRegressionTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
$driver = 'out/sqlite-jdbc-3.50.3.0.jar'
java -cp "$classes;$driver" cn.edu.whut.sept.zuul.IntegrationTestSuite
```

| 测试入口 | 交付提示改进阶段的结果 |
| --- | --- |
| `单元测试.java` | 42 项通过，0 项失败。 |
| `DesignRegressionTest.java` | 原有 6 项回归检查通过。 |
| `IntegrationTestSuite.java` | 8 项通过，0 项失败。 |

本次使用 OpenJDK 8（`1.8.0_492`）。`javac -Xlint:all` 编译和 Javadoc 检查均通过。存档、联机和完整弹窗测试使用临时文件与测试账号，联机验证通过本机回环连接完成。

## 五、实施过程问题记录与分析

**提交完以后，GitHub 上怎么还看不到？** 有一次我新开 PowerShell，直接输 Git 命令，结果提示 `not a git repository`。看了提示符才发现自己还在用户目录，切到项目目录后才查到提交。后来提交 `41e5cc1` 时又遇到了推送超时。这次 `git status -sb` 显示 `[ahead 1]`，说明本地已经有了这条提交。重新执行 `git push` 后，GitHub 的 `master` 才更新到 `41e5cc1`。这两次报错之后，我会先看当前目录，再看提交在哪个分支上，最后确认远程是否收到。

**弹窗弹出来了，但任务名只看得到一部分。** 第一次在界面里触发庆祝提示时，中文字体跟主界面对不上，长一点的任务名也会被挤出边框。后来字体统一了，文字看起来还是偏右，我又调整了奖章和文字之间的距离。最后让弹窗跟随主界面的字号，空间不够时就换行，用五档字号和较窄的窗口重新检查。现在想来，如果只拿「拾取地图」这类短标题试一遍，很容易漏掉「从实验室进入传送室」这种实际会出现的长标题。

**多人地图里，笔记先被别人拿走怎么办？** 「实验室寻访」在单人模式下只要按路线走一遍就能做完。放到共享地图里，前一个玩家拿走笔记后，后来的玩家即使找对了地方，也可能交不了任务。这里用了已有的图书管理员来补上这条路线。正在寻找笔记的玩家可以借到一份副本，前提是原笔记不在教室、背包还能装下 250 克。展览室也按个人进度开放，所以同在实验室的两个人可以看到不同的可用出口。

**旧存档该恢复多少进度？** 旧档里有位置、回退历史和背包。比如玩家保存时就在实验室，可以确认他去过那里。至于成就是哪天解锁的，旧档没有记录，界面就写「日期未记录」。程序读取旧档时会补齐数据表，并结算能确认且尚未发放的奖励。我用临时旧档保存、重开，再检查负重有没有增加第二次。这让我看到，存档升级除了让文件能打开，也要把旧数据能说明什么想清楚。

**测试读出了 700 克，为什么预期写的是 650 克？** 排查后发现，用例直接拾取地图和移动到实验室，漏掉了游戏通常会在保存前做的任务结算。重新读档时，两项任务各补发了 25 克，于是读出了 700 克。我把结算补回测试流程，按 400 克基础负重、250 克额外增量和 50 克任务奖励核对，并确认存档前后都为 700 克。这个用例提醒我，断言失败时要先把测试走的步骤和玩家实际走的步骤对一遍。

## 六、任务总结

最开始运行样例时，玩家主要是看文字、输方向、换房间。我先读代码、画类图，再改命令分派和参数处理，之后才加上背包、传送、图形界面、多人和存档。做完这些以后，我还想让地图上的地点有点联系。「实验室寻访」就用了原有的实验室、阶梯教室和笔记。老师给出线索，玩家去教室找笔记，再回来交还，最后从实验室走进展览室。这样，同一张地图里原来各自独立的地点和物品，成了一条能走完的任务路线。

加 `give` 的时候，我才更直观地体会到前面改命令分派的好处。写好 `GiveCommand`，再到 `Main.createCommands()` 里登记，键入命令和点击「交付」就可以走同一个入口。交付条件在 `LabQuest` 里判断，笔记由 `Player` 从背包移除。有一个细节是，玩家找到了笔记又把它放下，任务面板应该重新提示寻找笔记。现在阶段会根据背包内容来算，所以拾取和放下之后都能看到正确的下一步。

回看 Git 记录，`e984f3e` 时还在拆命令分派，到了 `41e5cc1` 已经能用这套结构接入交付任务。完成前 29 项功能扩充与优化后，我在 `d3c23bf` 记录了 39 项单元测试、6 项原有回归检查和 8 项集成测试的通过结果。后来又为交付提示和第 3.8 节的三项改进补充了测试。对我来说，最有启发的是学会从玩家可能做的事想测试，比如拿到笔记后又放下、在错误地点交付，或者做到一半就退出。以后如果再加一条任务，我想先把这些中途状态画出来，尤其想清楚玩家回来以后要接着做什么。这样写任务对话和测试时，都有具体的情况可以对照。

收尾时，我把剩下的工作分成超重提示、回退提示和帮助示例三项，每项开始前先写清楚怎么判断做完。比如超重提示除了要算对差多少克，还要检查拾取失败后笔记仍留在房间。每完成一项，我先看测试结果、检查 PR 里的文件，再从合并后的主分支开始下一项。补测时，我又把「刚好装满背包」这种边界情况加进用例。以后估算一项改动要花多少时间，我会把梳理边界情况、跑测试和检查合并结果的时间也算进去。

把改动分开提交，也让我回头查起来更容易。比如「回退一步」的实现和首个用例可以在 PR #2 找到，后来补测的存档恢复情形则记录在 `24acb28`。整理报告时，我给五个关键提交补上了版本标签。想看三个功能刚合并时的代码，可以打开 `v0.4.0`。想看 JUnit 测试补齐、分支过程写进报告时的版本，可以打开 `v1.0.0`。[版本标签](https://github.com/Uerdd/world-of-zuul-1-template-D1ng/tags)
