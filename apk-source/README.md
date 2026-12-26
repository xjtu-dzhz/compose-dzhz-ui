# 演示包的完整源码

演示包从岱宗盒子的一个公开提交加这份补丁编译得到：

```
git clone https://github.com/xjtu-dzhz/dzhz && cd dzhz
git checkout 3476a2ff221c47fba22b9da0ce73f788ccb954c5
git apply --binary ../dzhz-3476a2ff2.patch
./gradlew :lab:assembleRelease
```
