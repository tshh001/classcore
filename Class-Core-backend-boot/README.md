# 后端本地存储

课程资料和数据库备份默认保存在应用工作目录下的 `resource/materials` 与
`resource/backups`。可通过 `CLASSCORE_STORAGE_ROOT` 指定两者共同的外部根目录；
例如设置为 `./data` 可继续使用旧版默认的 `data/materials` 和 `data/backups` 位置。
相对路径以启动应用时的工作目录为基准。

更改根目录不会删除、覆盖或自动搬迁旧文件。切换路径前，请自行备份并迁移需要保留的
文件，或继续将根目录配置为原来的 `./data`。
