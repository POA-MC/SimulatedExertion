# SimulatedExertion

Minecraft Forge 1.12.2 双端 Mod。生命值和饥饿值通过同一条二次曲线影响移动速度，两者乘法叠加；同时提供饥饿回复、饥饿消耗倍率和跳跃消耗倍率。

## 前置

- Minecraft Forge 1.12.2
- **MixinBooter**（服务端 jar 需要；universal 在服务端和客户端都需要；客户端 jar 不需要）
- Java 8（仅构建需要）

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

## 构建

需要 Java 8 和 MixinBooter 的开发环境：

```bash
./build-mod.sh
```

输出三个文件：

```text
/home/scottfoliage/simulatedexertion/build/SimulatedExertion-1.12.2-1.4.0-server.jar
/home/scottfoliage/simulatedexertion/build/SimulatedExertion-1.12.2-1.4.0-client.jar
/home/scottfoliage/simulatedexertion/build/SimulatedExertion-1.12.2-1.4.0-universal.jar
```

多人服务端安装 `server.jar`，多人客户端安装 `client.jar`；单人模式安装 `universal.jar`。同一侧不要同时安装多个同 modid 的 jar。

## 测试

`build-test.sh` 会构建测试 Mod，在独立目录启动一个临时 Forge 服务器，并验证公式、回复规则、命令、消耗倍率、旧配置迁移和 Mixin 注入。

```bash
./build-mod.sh
./build-test.sh
```

测试服务器使用 `25573` 端口，不会影响正式服务器。
