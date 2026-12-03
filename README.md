# 五脏诀

一书三卷的纯数据附属，依赖功法库与 Human。当前只放上卷「养」：强身五式、炼元五式。

文档入口：[五脏诀上手](docs/wiki/Getting-Started.md)（新角色从拿卷到放出金臂、试火水两行）、[接入与验证](docs/wiki/Integration.md)、[声音与图标素材](docs/wiki/Sound-Assets.md)、[卷轴与功法图标美术](docs/wiki/Art.md)。

## 构建与测试

不需要维护者用的 kz 脚本。装好 JDK 25，把 [Kizuna-Meridian-Mod-Framework](https://github.com/Kizunad/Kizuna-Meridian-Mod-Framework) 和本仓克隆到同一个目录，在本仓目录运行：

```sh
python3 ../Kizuna-Meridian-Mod-Framework/scripts/siblings.py
./gradlew test
```

`siblings.py` 克隆缺的兄弟仓，并编好编译时要读的别的仓 JAR。GameTest、客户端验收和提 PR 的约定见[参与开发](https://github.com/Kizunad/Kizuna-Meridian-Mod-Framework/blob/main/CONTRIBUTING.md)。
