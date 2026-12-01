# SimulatedExertion

Minecraft 26.3 双端 Mod，同时支持 **Fabric** 与 **Forge**。生命值和饥饿值通过同一条二次曲线影响移动速度，两者乘法叠加；同时提供饥饿回复、饥饿消耗倍率和跳跃消耗倍率。

## 前置与环境

- Minecraft **26.3**
- **Fabric**：Fabric Loader `>= 0.20.1` + Fabric API `0.167.0+26.3`
- **Forge**：Minecraft Forge `26.3-66.1.9`（`[66,)`）
- **JDK 25**（运行、开发与构建）

## 模块结构

项目采用 Multi-Loader 架构，最大化共享可复用代码：

- `common`：所有与加载器无关的核心逻辑、命令、配置、网络 Payload、客户端跳跃冲量处理以及 Mixin（`FoodDataMixin`、
  `ServerPlayerMixin`）。
- `fabric`：Fabric 模组入口（`SimulatedExertionFabric`、`SimulatedExertionFabricClient`）、事件与网络桥接、`fabric.mod.json`。
- `forge`：Forge 模组入口（`SimulatedExertionForge`、`SimulatedExertionForgeClient`）、事件与网络桥接、`META-INF/mods.toml`。

## 功能

- 生命值、饥饿值分别按 `y = a*x² + b*x + c` 计算速度倍率，最终倍率为两者乘积。
- 默认公式 `y = -x² + 2x`，结果限制在 0 到 1。
- 站立或普通步行时缓慢回复饥饿；疾跑、跳跃/空中、骑乘、鞘翅滑翔和创造飞行时不回复。
- 可调整总饥饿消耗倍率，以及额外的跳跃消耗倍率。
- 疾跑跳跃时，服务端根据生命/饥饿计算跳跃倍率并发送给客户端，客户端把该倍率应用到起跳时的水平动量上。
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

在项目根目录使用 Gradle Wrapper（需 Java 25）：

```bash
./gradlew clean build
```

构建完成后，Fabric 与 Forge 的发行包会汇总到根目录 `build/libs/`（同时各自位于 `fabric/build/libs/` 与
`forge/build/libs/`）：

```text
SimulatedExertion-fabric-26.3-1.4.0.jar
SimulatedExertion-forge-26.3-1.4.0.jar
```

开发环境运行客户端或服务端：

```bash
# Fabric
./gradlew :fabric:runClient
./gradlew :fabric:runServer

# Forge
./gradlew :forge:runClient
./gradlew :forge:runServer
```

运行单元测试：

```bash
./gradlew test
```
