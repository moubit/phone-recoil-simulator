# Phone Recoil Simulator · 手机后坐力模拟器（磁吸触觉背板）

[![CI](https://github.com/moubit/phone-recoil-simulator/actions/workflows/ci.yml/badge.svg)](https://github.com/moubit/phone-recoil-simulator/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

**硬件 V40 · 触觉助手 V0.7 · 断电试装版**

[演示视频 (Bilibili)](https://www.bilibili.com/video/BV16v2Dz5EHY) · [装配手册](docs/ASSEMBLY.md) · [材料清单](docs/BOM.csv) · [打印文件](models/) · [Android 源码](app/) · [工作原理与已知问题](docs/CONTROL.md)

可拆卸的手机模拟套筒后座配件（当前原型适配一加 Turbo 7 Pro）。磁吸底座固定在成品壳背面，由 0420 微型电磁铁带动橙色滑套短距离往复，模拟套筒后座动作。项目没有发射功能。

[![V40 装配示意（点击观看 B 站演示视频）](docs/img/hero.png)](https://www.bilibili.com/video/BV16v2Dz5EHY)

> 🎬 **原视频演示**：[点击观看 Bilibili 实拍演示（BV16v2Dz5EHY）](https://www.bilibili.com/video/BV16v2Dz5EHY)

> **手感说明**　受限于一加原厂背壳触点的输出电流较小，推不动大功率电磁铁，所以本方案选用的 0420 微型电磁铁推力比较弱，不过还是能实现套筒往复运动的效果。

<details>
<summary>English Summary</summary>

An open-source detachable magnetic slide-recoil simulator prototype (hardware V40, companion Android app V0.7) built around an 0420 micro solenoid and 3D-printed reciprocating slide, prototyped on the OnePlus Turbo 7 Pro (`PYP110`). **Non-firing accessory only.** Due to the low current limit of the OEM back-cover pins, the 0420 solenoid produces weak force, though it still achieves the reciprocating slide motion effect. Currently recommended for unpowered mechanical fit-checks and offline software testing only — see [known issues](docs/CONTROL.md#松手后反复吸放) and the disclaimer below. Demo video: [Bilibili BV16v2Dz5EHY](https://www.bilibili.com/video/BV16v2Dz5EHY).

</details>

> [!WARNING]
> 旧样件曾在松手后无人触屏时反复吸放，原因仍在排查。软件显示关闭不能保证触点断电。当前建议只做断电试装、空载软件验证和离线测试。详见[故障记录](docs/CONTROL.md#松手后反复吸放)。
>
> **免责声明 / Disclaimer**：本项目仅作开源硬件与软件技术原型分享，不构成任何商业产品承诺。使用本项目涉及自行 3D 打印、焊接、电气连接及通过 Shizuku 调用系统权限，作者不对任何设备损坏、人身安全风险或第三方应用账号风控承担责任。

## 从这里开始

在仓库首页选择 **Code → Download ZIP** 并解压。首次装配按下面的顺序阅读。

1. 打开[图文安装指南](docs/ASSEMBLY.md)，先核对手机壳和 4P 的位置。[采购表](docs/BOM.csv)可以用表格软件打开。
2. 拓竹 A1 用户可分别打开 [01 主体盘](models/3mf/01-body.3mf) 和 [02 橙色滑套盘](models/3mf/02-slide.3mf)。其他设备请用下表中的 STL 自行切片。两种方式选一种即可。
3. 先完成断电试装与万用表检查。可选的 [Android 触觉助手](app/README.md) 单独构建。

> **验证边界**　V40 的 3 mm 预压是设计目标。模拟后移 2 mm 时杆尾仅余约 0.03 mm。机械极限、温升和手机带载关断尚未完成实物验证。请勿把手机当作首次试电电源。

## 只打印这四件

| 数量 | 零件 | 打印网格 | 可编辑实体 | 版本 |
|---|---|---|---|---|
| 1 | 磁吸底座与对接臂 | [frame](models/stl/frame.stl) | [STEP](models/step/frame.step) | V39 沿用 |
| 1 | 一体握把 | [bracket](models/stl/bracket.stl) | [STEP](models/step/bracket.step) | V39，内孔 Ø4.84 |
| 1 | 平面绝缘盖 | [lid](models/stl/lid.stl) | [STEP](models/step/lid.step) | V39 沿用 |
| 1 | 滑套 | [slide](models/stl/slide.stl) | [STEP](models/step/slide.step) | V40，盲孔深 7.50 |

单位均为 mm。已有 V39 三件主体的用户只需重印滑套。[总装 STEP](models/step/assembly.step) 包含成品壳及硬件参考几何，供量取尺寸，不能整件打印。请另购成品磁吸壳。

## 修改设计

使用 Python 3.12 在仓库根目录执行以下命令。生成器会覆盖 models/stl 和 models/step 下的同名文件。修改前请另存原件。

```sh
python3 -m venv .venv
. .venv/bin/activate
python -m pip install -r cad/requirements.txt
python cad/model.py
```

[参数源文件](cad/model.py) 中的 plate、frame、lid、slide 分别生成握把、底座、盖板和滑套。travel 保留旧长孔的设计参数 5，V40 预压后的理论行程约为 2。调整盲孔时同时复核动杆、弹簧、排气孔、装配原点及支撑屏蔽位置。3MF 是本版快照，脚本不会同步更新。

## 后续方向 / Roadmap

欢迎通过 Issue 或 PR 一起推进以下方向：

- [ ] **定位“松手后反复吸放”根因**：同步抓取触摸事件、软件开关、系统 409 节点与触点波形（见 [CONTROL.md](docs/CONTROL.md)）。
- [ ] **补齐硬件实测边界**：完成 V40 行程、温升、循环寿命与硬件级断电保护验证。
- [ ] **探索更强推力方案**：例如仅用手机触点（或蓝牙/音频/按键）作触发信号，搭配独立外置小电池 + MOS 驱动大推力电磁铁，实现更真实的后坐力手感。
- [ ] **更多机型适配**：整理通用底座接口，方便社区贡献其他机型的保护壳尺寸参数。

## 项目状态

[验证记录与发布前检查](docs/STATUS.md) · [第三方声明](NOTICE.md)。原创代码、模型及文档以 [MIT](LICENSE) 授权。欢迎按[贡献指南](CONTRIBUTING.md)提交修改。与一加及拓竹无官方隶属关系。

## 验证下载内容

在解压后的根目录运行 `python3 tools/check.py`（Python 3.9 或以上），检查校验清单、文档链接、3MF 容器和 STL 文件结构。该检查不验证实物装配和电气性能。
