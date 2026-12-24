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

使用 JDK 8 编译并运行了上一阶段的六组测试，全部通过。上述新功能通过命令行验证，完整的单元测试将在全部扩充完成后统一补充。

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
