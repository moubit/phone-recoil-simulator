# 触觉助手 V0.7 · 可选 Android 组件

本目录保存 PYP110 原型的触控区域检测、手动控制和 DIY 背壳开关代码，包名 cn.t7.pulse。依赖 Shizuku 提供的权限。机型、系统设置键、游戏包名和 /dev/input/event4 均有设备依赖。软件会读取输入事件、检查前台应用并修改系统设置。授权前请先审阅 src/FanService.java、src/Main.java 和 AndroidManifest.xml。

## 从源码构建

在 macOS 或 Linux 准备 JDK 17、Android SDK Platform 35、Build Tools 35、Bash、curl、zip、unzip 和 shasum。将 ANDROID_HOME 指向本机 SDK，构建工具目录按实际安装版本填写。

```sh
cd app
export PATH="$ANDROID_HOME/build-tools/35.0.0:$PATH"
bash build.sh
```

脚本从 Maven Central 读取 dev.rikka.shizuku 的 api、aidl、provider 和 shared 13.1.5，按 deps.sha256 校验后在临时目录解包。运行 TimingTest 和 ZoneTest，生成 out/T7-unsigned.apk。tests/Log.java 仅用于主机测试。签名密钥由使用者保管。已有不同签名的同包名应用不能直接覆盖。

使用自有测试密钥时可执行以下命令，按提示输入密码。不要提交密钥或密码。

```sh
keytool -genkeypair -keystore "$HOME/t7-test.jks" -alias t7 -keyalg RSA -validity 3650 -dname CN=T7Test
apksigner sign --ks "$HOME/t7-test.jks" --out out/T7-local.apk out/T7-unsigned.apk
apksigner verify out/T7-local.apk
adb install -r out/T7-local.apk
```

## 只做脱离负载的功能检查

1. 取下背板。按 [Shizuku 指南](https://shizuku.rikka.app/guide/setup/) 启动服务，打开助手并确认所授权限。
2. 先使用触控测试页验证坐标。重新定位时按界面提示点目标中心，旋转屏幕后重新检查。DIY 控制会改变真实系统开关，空载检查完成后关闭并复核。
3. 游戏联动按触控坐标判断，菜单同位置也会触发，按住时可能持续开启。手动点测时限不适用于联动。测试前了解相关应用的使用规则。
4. 读回值只能说明系统设置。进程被杀、服务掉线和系统卡顿时都无法保证硬件关断。不要在负载保护未经验证时连接背板。

本包未附个人签名、预编译 APK、调试设备信息或运行日志。主机单元测试不包含手机实机与负载测试。

## 离线回放

使用上面的 JDK 和 SDK 路径，在 app 目录用 Python 3 执行。无需手机或 Shizuku 服务。

```sh
python3 tests/timer_race.py direct
python3 tests/timer_race.py
python3 tests/timer_race.py --idle-series
```

三条命令分别覆盖直接写入、命令回退和连续按放后静置。测试使用临时 Java 模拟环境，替代系统设置、触摸和前台信息。最后一项还会人为改变模拟设置，展示一次性复核的局限。参见[控制逻辑与已知问题](../docs/CONTROL.md)。
