import { Text, View } from "@tarojs/components"
import Taro, { useDidShow } from "@tarojs/taro"
import { useState } from "react"
import { HOTLINES, HOSPITAL_LOCATION } from "../../services/data"
import { getOrders } from "../../services/storage"
import { callHotline, openCustomerService, openNavigation, toast } from "../../services/system"
import type { BookingOrder } from "../../services/types"
import { Badge, Divider } from "@workspace/taro-ui"
import "./index.scss"

type MenuItem = {
  key: string
  label: string
  desc: string
  badge?: number
  onTap: () => void
}

export default function Mine() {
  const [pendingCount, setPendingCount] = useState(0)

  const refresh = () => {
    const orders = getOrders()
    setPendingCount(orders.filter((o: BookingOrder) => o.status === "pending").length)
  }

  useDidShow(() => {
    refresh()
  })

  const goOrders = () => Taro.navigateTo({ url: "/pages/orders/index" })
  const goNews = () => Taro.navigateTo({ url: "/pages/news-list/index" })

  const callHotlineMenu = () => {
    const items = HOTLINES.map((h) => `${h.label}: ${h.phone}`).join("\n")
    toast(items)
    callHotline(HOTLINES[0].phone)
  }

  const menus: MenuItem[] = [
    { key: "orders", label: "我的预约", desc: `待就诊 ${pendingCount} 条`, badge: pendingCount, onTap: goOrders },
    { key: "consult", label: "在线咨询", desc: "微信客服接待", onTap: openCustomerService },
    { key: "hotline", label: "医院热线", desc: HOTLINES.map((h) => h.label).join(" / "), onTap: callHotlineMenu },
    { key: "nav", label: "就诊导航", desc: HOSPITAL_LOCATION.name, onTap: () => openNavigation(HOSPITAL_LOCATION) },
    { key: "news", label: "医院新闻", desc: "了解医院最新动态", onTap: goNews },
  ]

  return (
    <View className="mine">
      <View className="mine__header">
        <View className="mine__avatar">患</View>
        <View className="mine__info">
          <Text className="mine__name">微信用户</Text>
          <Text className="mine__sub">就诊人信息请于挂号时完善</Text>
        </View>
      </View>

      <View className="mine__panel">
        {menus.map((m, i) => (
          <View key={m.key}>
            <View className="mine__cell" hoverClass="mine__cell--hover" onTap={m.onTap}>
              <View className="mine__cell-main">
                <Text className="mine__cell-label">{m.label}</Text>
                <Text className="mine__cell-desc">{m.desc}</Text>
              </View>
              {m.badge !== undefined && m.badge > 0 ? (
                <Badge count={m.badge} max={99} />
              ) : null}
              <Text className="mine__cell-arrow">›</Text>
            </View>
            {i < menus.length - 1 ? <Divider /> : null}
          </View>
        ))}
      </View>

      <View className="mine__tip">
        <Text className="mine__tip-text">
          医院地址：{HOSPITAL_LOCATION.address}（就近导航请使用「就诊导航」）
        </Text>
      </View>
    </View>
  )
}