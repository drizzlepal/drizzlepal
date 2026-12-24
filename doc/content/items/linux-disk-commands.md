# Linux 磁盘命令速查：查看、分区、挂载、扩容与故障排查

> 归档自 `drizzlepal-tech-blog` | 标签：Linux、运维、磁盘、文件系统、LVM

服务器上最常见的运维场景之一就是磁盘：新盘怎么分区格式化、哪个分区满了、inode 耗尽了怎么办、LVM 怎么在线扩容。本文把 Linux 磁盘常用命令按「查看 → 分区格式化 → 挂载 → 性能健康 → LVM 扩容 → 故障排查」的顺序串起来，作为速查参考。

系列：Linux 运维系列 · 第 1 篇

## 一、查看磁盘与分区

| 命令 | 作用 | 备注 |
|------|------|------|
| `lsblk` | 树形查看块设备 | 最常用，显示设备名、大小、挂载点 |
| `lsblk -f` | 同时显示文件系统类型、UUID、挂载点 | 排查挂载问题时推荐 |
| `fdisk -l` | 列出所有磁盘及分区表 | 需 root 权限 |
| `blkid` | 查看设备 UUID 和文件系统类型 | 编辑 /etc/fstab 时常用 |
| `parted -l` | 支持 GPT 的分区信息查看 | 大于 2TB 的磁盘推荐 |

示例：查看所有块设备及其文件系统：

```bash
lsblk -f
```

![磁盘设备与分区层级块设备 分区 文件系统 挂载点](assets/disk-01-overview.drawio.svg)

## 二、查看空间使用

| 命令 | 作用 | 备注 |
|------|------|------|
| `df -h` | 各挂载点的使用情况 | 人类可读单位 |
| `df -hT` | 同时显示文件系统类型 | 区分 ext4/xfs 等 |
| `df -i` | 查看 inode 使用情况 | 空间未满却写不进去时查这个 |
| `du -sh /path` | 某个目录总大小 | -h 人类可读 |
| `du -h --max-depth=1 /var \| sort -hr \| head` | 找出占用最大的子目录 | 逐层定位大目录 |
| `ncdu /path` | 交互式分析磁盘占用 | 需安装，使用体验最好 |

inode 耗尽的典型现象：`df -h` 显示空间还有余量，但新建文件时报「No space left on device」，此时用 `df -i` 确认。

![磁盘空间使用查看流程 df du inode ncdu](assets/disk-02-usage.flow.drawio.svg)

## 三、分区与格式化

⚠️ 分区和格式化会清空数据，操作前务必确认设备名。

| 命令 | 作用 | 备注 |
|------|------|------|
| `fdisk /dev/sdb` | 交互式分区 | MBR/GPT 均可 |
| `parted /dev/sdb` | 分区 | 大于 2TB 的磁盘建议用 GPT + parted |
| `mkfs.ext4 /dev/sdb1` | 格式化为 ext4 | 最常用 Linux 文件系统 |
| `mkfs.xfs /dev/sdb1` | 格式化为 xfs | 大文件、高并发场景常用 |
| `mkswap /dev/sdb2` | 创建 swap 分区 | 交换分区 |

![分区与格式化流程 fdisk parted mkfs mount](assets/disk-03-partition-format.drawio.svg)

## 四、挂载与卸载

| 命令 | 作用 |
|------|------|
| `mount /dev/sdb1 /mnt/data` | 挂载分区到目录 |
| `umount /mnt/data` | 卸载 |
| `mount \| grep sdb` | 查看指定设备的挂载情况 |
| `findmnt` | 树形查看所有挂载 |

![挂载与开机自挂载 mount fstab mount -a](assets/disk-04-mount-fstab.drawio.svg)

开机自动挂载，编辑 `/etc/fstab`，建议使用 UUID（避免设备名变化导致挂载失败）：

```text
UUID=xxxx-xxxx  /mnt/data  ext4  defaults  0  2
```

改完后用 `mount -a` 验证，避免配置错误导致无法开机。

## 五、磁盘 IO 与性能

| 工具 | 作用 | 备注 |
|------|------|------|
| `iostat -x 1` | 磁盘 IO 统计 | 需安装 sysstat 包 |
| `iotop` | 按进程查看 IO 占用 | 需 root 权限 |
| `dd if=/dev/zero of=./test bs=1M count=1024 oflag=direct` | 简单写入测速 | 快速粗略评估 |
| `fio` | 专业磁盘压测工具 | 适合详细性能分析 |

## 六、磁盘健康

| 命令 | 作用 | 备注 |
|------|------|------|
| `smartctl -a /dev/sda` | SMART 健康详细信息 | 需安装 smartmontools |
| `smartctl -H /dev/sda` | 仅查看健康结论 | PASSED 表示健康 |

## 七、LVM 扩容（常见场景）

LVM（逻辑卷管理）支持在线扩容，不需要停机。常见步骤：

```bash
# 1. 创建物理卷
pvcreate /dev/sdb

# 2. 加入卷组（vg0 为卷组名）
vgextend vg0 /dev/sdb

# 3. 扩展逻辑卷（使用卷组内全部剩余空间）
lvextend -l +100%FREE /dev/vg0/lv_root

# 4. 扩展文件系统
resize2fs /dev/vg0/lv_root        # ext4，支持在线扩容
xfs_growfs /                       # xfs，使用挂载点
```

![LVM 扩容流程 pvcreate vgextend lvextend resize2fs](assets/disk-05-lvm-expand.drawio.svg)

## 八、排查「磁盘满了」的套路

| 步骤 | 命令 | 目的 |
|------|------|------|
| 1 | `df -h` | 确认哪个分区满了 |
| 2 | `df -i` | 确认 inode 是否耗尽 |
| 3 | `du -h --max-depth=1 / 2>/dev/null \| sort -hr \| head` | 逐层定位占用空间最大的目录 |
| 4 | `lsof \| grep deleted` | 查找已删除但仍被进程占用的文件 |

![磁盘满排查套路 df du lsof deleted](assets/disk-06-troubleshoot.drawio.svg)

第 4 步很常见：日志文件被删除但进程还持有句柄，空间不会释放。此时 `df -h` 仍显示满，但 `du` 找不到对应大文件。解决方法：重启该进程，或用 `: > /proc/PID/fd/N` 清空对应句柄。

## 小结

- 查看设备：优先 `lsblk -f`，树形清晰且带文件系统信息。
- 查看空间：`df -h` 看分区，`df -i` 看 inode，`du` 定位大目录，`ncdu` 交互分析最方便。
- 分区格式化：大于 2TB 用 GPT + parted，格式化选 ext4 或 xfs，操作前确认设备名。
- 挂载：生产环境用 UUID 写入 /etc/fstab，改完用 `mount -a` 验证。
- 性能与健康：`iostat`/`iotop` 看 IO，`smartctl` 看硬盘健康。
- LVM 扩容：`pvcreate → vgextend → lvextend → resize2fs/xfs_growfs`，支持在线扩容。
- 磁盘满排查：先 `df -h` 再 `df -i`，再 `du` 定位，最后 `lsof \| grep deleted` 排查已删除但被占用的文件。
