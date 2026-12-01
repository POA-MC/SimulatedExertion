# SimulatedExertion

Minecraft Forge 1.12.2 双端 Mod。生命值和饥饿值通过同一条二次曲线影响移动速度，两者乘法叠加；同时提供饥饿回复、饥饿消耗倍率和跳跃消耗倍率。

## 前置

- Minecraft Forge 1.12.2
- **MixinBooter**（服务端 jar 需要；universal 在服务端和客户端都需要；客户端 jar 不需要）
- JDK 8（开发和构建）

这是双端 Mod，并提供三种构建产物：

- 服务端 jar：仅包含服务端功能（生命/饥饿速度逻辑、配置、指令和服务端 Mixin），不含客户端跳跃组件；需要 MixinBooter。
- 客户端 jar：仅包含客户端跳跃组件（网络接收、跳跃倍率缓存和水平动量应用），不含服务端逻辑；不需要 MixinBooter。
- Universal jar：同时包含服务端功能和客户端跳跃组件，用于单人模式；使用 universal 时服务端和客户端都需要 MixinBooter。

三种 jar 使用相同 modid 和 version。多人服务器使用 server/client 组合；单人模式使用 universal。FML 握手会拒绝未安装或版本不匹配的客户端。

## 功能

- 生命值、饥饿值分别按 `y = a*x² + b*x + c` 计算速度倍率，最终倍率为两者乘积。
- 默认公式 `y = -x² + 2x`，结果限制在 0 到 1。
- 站立或普通步行时缓慢回复饥饿；疾跑、跳跃/空中、骑马、鞘翅和创造飞行时不回复。
- 可调整总饥饿消耗倍率，以及额外的跳跃消耗倍率。
- 疾跑跳跃时，服务端根据生命/饥饿计算跳跃倍率并发送，客户端只把该倍率应用到跳跃时的水平动量上。
- 配置和指令修改会持久化到 `config/SimulatedExertion/settings.cfg`。
- 首次运行时自动迁移旧 `config/VitalSpeed/settings.cfg` 或 `config/HealthSpeed/settings.cfg`。

## 指令

```text
/simulatedexertion set <a> <b> [c]
/simulatedexertion regen <点/秒>
/simulatedexertion decay <倍率>
/simulatedexertion jumpdecay <倍率>
/simulatedexertion get
/simulatedexertion reset
```

- `set`：设置生命值和饥饿值共用的二次曲线。
- `regen`：设置站立/步行时的回饿速率，范围 0–20 点/秒。
- `decay`：总饥饿消耗倍率，1 为原版，大于 1 更快。
- `jumpdecay`：在总倍率基础上额外乘到跳跃消耗上，1 为原版。
- `get` / `reset`：查看配置 / 恢复默认。

权限等级：4（管理员或控制台）。

## 配置

`config/SimulatedExertion/settings.cfg`：

```properties
a=-1.0
b=2.0
c=0.0
regen=0.1
decay=1.0
jumpdecay=1.0
```

## 构建与开发

在项目根目录使用 Gradle Wrapper。macOS 上可以用 `java_home` 选择已安装的 JDK 8。

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 1.8)"  # macOS
./gradlew clean build
```

Windows 使用 `gradlew.bat clean build`。首次构建会下载 Gradle、Forge、MixinBooter 和映射。三个发行包位于 `build/libs/`。

```text
SimulatedExertion-1.12.2-1.4.0-server.jar
SimulatedExertion-1.12.2-1.4.0-client.jar
SimulatedExertion-1.12.2-1.4.0-universal.jar
```

多人服务端安装 `server.jar`，多人客户端安装 `client.jar`；单人模式安装 `universal.jar`。同一侧不要同时安装多个同 modid 的 jar。

在 IntelliJ IDEA 中将根目录作为 Gradle 项目打开，Gradle JVM 选 JDK 8。ForgeGradle 使用 Forge `1.12.2-14.23.5.2859` 和 MCP `stable 39-1.12`。从 `EntityPlayer.jump()` 等调用跳转时，如果 IDEA 显示反编译视图，点击 **Download Sources** 即可加载映射后的 Minecraft 源码。Java 和 Mixin 注解均使用 MCP 名称。构建时会生成 Mixin refmap，并将三个发行包中的 Minecraft 成员引用转换为运行时使用的 SRG 名称。

开发环境默认加载 universal 入口。`./gradlew runClient` 和 `./gradlew runServer` 分别使用 `run/client/` 和 `run/server/`。在 Apple Silicon 上用 ARM64 JDK 8 运行时，Gradle 会自动准备客户端所需的原生库。运行 `./gradlew genIntellijRuns` 可生成 IDEA 调试配置。

## 测试

`integrationTest` 会在 `run/integration-test/` 安装独立的 Forge 服务端，装载 server 发行包、MixinBooter 和测试 Mod，并运行公式、回复规则、命令、配置迁移和 Mixin 注入用例。测试目录和端口 `127.0.0.1:25573` 专用于这组测试。首次运行前，请在该目录按 Minecraft 服务端的要求确认 `eula.txt`。

```bash
./gradlew integrationTest
```

服务端日志位于 `run/integration-test/logs/latest.log`。`./build-mod.sh` 和 `./build-test.sh` 也可以继续使用，两者分别调用 Gradle 的 `build` 和 `integrationTest` 任务。
