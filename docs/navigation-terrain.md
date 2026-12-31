# 导航离线底图

[Chunky](https://github.com/pop4959/Chunky/wiki/Pregeneration) 可用来预生成区块。[C²ME](https://github.com/RelativityMC/C2ME-fabric) 是可选的性能优化。已有完整区块可以直接导出。Forge 实例可以只使用对应版本的 Chunky，读取底图时无需安装任何生成工具。

先让目标存档保存并退出，或使用一致的备份快照。下面用 Python 3.10+ 标准库运行随附的 `export_terrain.py`。在源码仓库根目录运行时将脚本名改成 `tools/export_terrain.py`。目录参数均可换成绝对路径。

### 单机

```powershell
python tools/export_terrain.py "D:\Minecraft\saves\Metro"
```

默认写入存档内的 `mtrnav/minecraft/overworld.mtn`。如果输入的是备份，把生成的 `mtrnav` 目录合并到实际存档根目录。导出器只读原区块文件，不触发世界生成。

### 联机

服主从存档导出，填入玩家服务器列表里的实际地址。下面的地址仅为示例。

```powershell
python tools/export_terrain.py "D:\Server\world" --server "metro.example.org:25565" --game "D:\map-pack"
```

把输出的 `D:\map-pack\config\mtrnav\maps` 连同目录结构分发，让玩家合并到各自实例的 `config/mtrnav/maps`。示例中的文件是 `server-metro.example.org%3A25565/minecraft/overworld.mtn`。地址忽略大小写，显式端口和省略端口会生成不同目录。不同地址连接同一世界时，可按地址复制对应目录。服务器更换世界时应替换旧底图。服务端不会自动推送地图。分发前请确认允许公开未探索区域的地表。

### 验证与更新

1. 重新进入世界，打开换乘查询，切到 2D 地图。缩小地图或拖到视距之外的已导出区域，等后台读取完成，查看“离线底图”标识。
2. 已加载区块优先采用当前地表，其他地方显示快照。未导出的位置继续显示示意背景。离线地形和线路数据各自独立。
3. 重建车站、改造地形或新增预生成区域后，重新导出并替换底图，再重新进服。切换维度会重新选择文件。

默认主世界。其他维度分别追加 `--dimension minecraft:the_nether`、`--dimension minecraft:the_end` 或 `--dimension namespace:path`。有基岩顶的维度会显示顶层。各版本可共用同一世界相同坐标的 .mtn 文件，无需用不同 Minecraft 版本反复打开存档。

每 4×4 格采样一个地表点，按方块名近似分类并添加高差阴影。支持标准 Java 版 Anvil 的 gzip、zlib 和未压缩区块，包括外置 .mcc，跳过未完成的区块。不支持 LZ4 等额外压缩格式。每个维度上限为 4096 个含有效数据的 512×512 区域，解压后的地形数组合计最多 64 MiB。工具返回 2 表示已写出部分结果且有区块读取失败，请检查控制台再分发。没有任何可用地形时不会替换已有文件。

