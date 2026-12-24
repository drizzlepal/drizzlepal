# Linux 网络命令速查：配置、连通性、端口、抓包与故障排查

> 归档自 `drizzlepal-tech-blog` | 标签：Linux、运维、网络与安全

服务连不上、端口不通、域名解析失败，是服务器排障里出现频率最高的一类问题。本文把 Linux 常用网络命令按「配置查看 → 连通性与路由 → 端口与连接 → DNS 解析 → 抓包 → 防火墙 → 故障排查」的顺序串起来，作为速查参考。

系列：Linux 运维系列 · 第 2 篇

## 一、查看网络配置

| 命令 | 作用 | 备注 |
|------|------|------|
| `ip addr` | 查看网卡与 IP 地址 | 简写 `ip a`，代替老工具 ifconfig |
| `ip -br addr` | 精简视图，一行一块网卡 | 排查时先看这个，输出最干净 |
| `ip link` | 查看链路状态 | UP/DOWN、MTU、MAC 地址 |
| `ip -s link` | 收发包与错误统计 | errors/dropped 增长说明在丢包 |
| `nmcli device status` | NetworkManager 设备状态 | 云镜像与桌面环境常用 |
| `nmcli con show` | 连接配置列表 | con 是 connection 的缩写 |

```bash
# 单看某块网卡的详细地址与统计
ip addr show eth0
ip -s link show eth0
```

修改地址推荐走 NetworkManager，改完即持久化：

```bash
nmcli con mod eth0 ipv4.addresses 192.168.1.10/24
nmcli con mod eth0 ipv4.gateway 192.168.1.1
nmcli con up eth0
```

Ubuntu 服务器走 netplan，改 `/etc/netplan/` 下的 YAML 后执行 `netplan apply`。

![网络命令分层全景：配置、连通性、端口、解析、抓包与防火墙](assets/net-01-command-map.drawio.svg)

## 二、连通性与路由

| 命令 | 作用 | 备注 |
|------|------|------|
| `ping -c 3 192.168.1.1` | 测试连通 | ICMP；`-c` 限次数，`-W` 每次等待秒数 |
| `traceroute example.com` | 逐跳查看路径 | 基于 TTL，默认发 UDP；tracepath 无需 root |
| `mtr example.com` | 实时路径质量 | 丢包率加延迟，排查抖动首选 |
| `ip route` | 查看路由表 | default 行就是默认网关 |
| `ip route add 10.0.0.0/8 via 192.168.1.254` | 添加静态路由 | 临时生效，重启丢失 |
| `ip neigh` | 查看 ARP 表 | 网关 MAC 学不到时看这个 |

ping 不通不一定是网络断：很多机房禁 ICMP。此时改用第 3 节的 `nc -zv` 直接测目标端口，结论更可靠。

![连通性三步定位：网关、外网 IP、域名对应不同故障层](assets/net-02-connectivity-chain.drawio.svg)

## 三、端口与连接

| 命令 | 作用 | 备注 |
|------|------|------|
| `ss -tlnp` | 查看监听中的 TCP 端口与进程 | -t TCP、-l 监听、-n 数字显示、-p 进程 |
| `ss -tn` | 查看当前连接 | 以 established 为主 |
| `ss -tn state time-wait` | 按状态过滤 | 排查短连接堆积 |
| `ss -s` | 连接数概览 | estab、timewait 总量一眼看清 |
| `lsof -i :80 -P -n` | 谁在占用 80 端口 | 与 `ss -p` 互补 |
| `nc -zv 192.168.1.1 80` | 测远程端口连通 | -z 只测不发数据 |
| `nc -l 9999` | 临时监听一个端口 | 配合另一台机器 nc 发数据，验证中间链路 |

`netstat` 的功能已由 `ss` 覆盖，速度更快，新系统直接用 `ss`。

两种堆积要区分开：TIME_WAIT 是本端主动关闭后的正常等待，大量出现说明短连接频繁，通常改长连接或调内核参数；CLOSE_WAIT 堆积说明程序收到对端关闭后没有调用 close，是代码缺陷，重启进程只是临时缓解。

![TCP 连接状态流转与 ss 过滤口径](assets/net-03-tcp-states.drawio.svg)

## 四、DNS 解析

| 命令 | 作用 | 备注 |
|------|------|------|
| `dig example.com` | 完整解析过程与结果 | 默认查 A 记录，ANSWER 段是答案 |
| `dig +short example.com` | 只输出结果 IP | 脚本里友好 |
| `dig example.com @8.8.8.8` | 指定 DNS 服务器 | 对比本地缓存或运营商劫持 |
| `dig example.com CNAME` | 查指定记录类型 | AAAA、MX、TXT 同理 |
| `getent hosts example.com` | 系统实际解析结果 | 走 nsswitch，包含 /etc/hosts |
| `host example.com` | 简洁版解析 | 输出比 dig 短 |

解析优先级由 `/etc/nsswitch.conf` 的 hosts 行决定，通常是 files 排在 dns 前面，所以 `/etc/hosts` 里的记录优先于 DNS。dig 只测 DNS 链路，看不到 hosts 与本地缓存；`getent` 才是程序实际拿到的结果，两者对不上时以 `getent` 为准。

![DNS 解析链路：hosts、缓存、递归与权威，dig 与 getent 的验证点](assets/net-04-dns-resolution.drawio.svg)

## 五、抓包分析

| 命令 | 作用 | 备注 |
|------|------|------|
| `tcpdump -i eth0 -nn port 80` | 抓指定端口 | -nn 禁用反向解析，输出快 |
| `tcpdump -i any host 10.0.0.5` | 任意网卡按主机抓 | -i any 覆盖全部接口 |
| `tcpdump -w /tmp/trace.pcap -i eth0 port 443` | 保存为 pcap | 拷出来用 Wireshark 分析 |
| `tcpdump -r /tmp/trace.pcap` | 离线回读 | 先限流量再保存，文件别撑爆磁盘 |
| `curl -v https://example.com` | HTTP 全过程 | DNS、TCP、TLS、HTTP 每一步都打出来 |

过滤条件用 and、or、not 组合，先缩小范围再抓：

```bash
tcpdump -i any -nn host 10.0.0.5 and port 443 and not port 22
```

`not port 22` 很实用：排除自己的 SSH 会话，避免刷屏。

Flags 列是读包的关键：`[S]` 发起连接，`[S.]` 应答握手，`[P.]` 携带数据，`[F.]` 正常关闭，`[R]` 异常重置。只看到反复 `[S]` 没有应答，说明对端不可达或中间有防火墙在丢包。

![tcpdump 过滤条件组合与握手包 Flags 读法](assets/net-05-tcpdump-filter.drawio.svg)

## 六、防火墙与端口放行

| 命令 | 作用 | 备注 |
|------|------|------|
| `ufw status verbose` | 查看防火墙状态 | Ubuntu 系 |
| `ufw allow 80/tcp` | 放行端口 | 立即生效 |
| `firewall-cmd --list-all` | 查看全部规则 | RHEL 系 |
| `firewall-cmd --add-port=80/tcp --permanent` | 永久放行 | 之后必须 `firewall-cmd --reload` |
| `iptables -L -n -v` | 查看原生规则与包计数 | pkts 列为 0 的 DROP 规则往往就是元凶 |

云主机有「安全组 + 系统防火墙」两层：控制台安全组放行了 80，系统 firewalld 还在拦，端口照样不通。排查时两层都要确认。

## 七、带宽与网卡

| 工具 | 作用 | 备注 |
|------|------|------|
| `iftop -P` | 按连接实时带宽 | -P 显示端口，找吃带宽的连接 |
| `nload eth0` | 单网卡吞吐曲线 | 只看总量时最直观 |
| `ethtool eth0` | 网卡速率与协商状态 | Speed 显示协商结果，没跑满先看这里 |
| `vnstat -l` | 流量长期统计 | 后台累计，不占实时资源 |

## 八、排查「网络不通」的套路

| 步骤 | 命令 | 目的 |
|------|------|------|
| 1 | `ip -br addr` | 地址在不在、网卡是不是 UP |
| 2 | `ping 网关` | 内网通不通 |
| 3 | `ping 8.8.8.8` | 外网通不通 |
| 4 | `dig +short example.com` | 域名解析对不对 |
| 5 | `ss -tlnp` | 本机服务在监听吗 |
| 6 | `nc -zv 目标 端口` | 目标端口通吗 |
| 7 | 检查防火墙与安全组 | 两层都要放行 |
| 8 | `tcpdump -i any` | 抓包看包走到哪一步没了 |

![网络不通的排查顺序：从本机配置到防火墙再到抓包](assets/net-06-troubleshoot.drawio.svg)

按结果分流：2 通 3 不通，查默认路由和出口 NAT；3 通 4 不通，是 DNS 的问题；5 在监听但 6 不通，问题在中间链路或对端防火墙。抓包放在最后：前面的步骤已经把范围缩到两台机器之间，抓包只需要回答「包有没有出去、有没有回来」这一个问题。

## 小结

- 查配置优先 `ip -br addr`，判断丢包看 `ip -s link` 的 errors/dropped。
- 连通性按「网关 → 外网 IP → 域名」三步走，一次就能分清链路问题和 DNS 问题。
- 端口排查用 `ss -tlnp` 看监听、`nc -zv` 测连通，`netstat` 已被 `ss` 取代。
- DNS 用 `dig` 看解析细节，用 `getent` 验证程序实际拿到的结果。
- 抓包先 `-nn` 加小范围过滤，pcap 交给 Wireshark，`not port 22` 防止刷屏。
- 云主机端口不通，先确认「安全组 + 系统防火墙」两层。
- 排查按第八节顺序由近及远，抓包放最后，前面的步骤已经把范围缩到位。
