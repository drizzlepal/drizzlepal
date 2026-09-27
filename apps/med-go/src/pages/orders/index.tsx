import { Text, View } from "@tarojs/components"
import Taro, { useDidShow } from "@tarojs/taro"
import { useState } from "react"
import { cancelOrder, listOrders } from "../../services/api"
import { confirm, toast } from "../../services/system"
import type { BookingOrder, OrderStatus } from "../../services/types"
import { formatMoney } from "../../utils/date"
import { Empty, Tag } from "@workspace/taro-ui"
import "./index.scss"

const FILTERS: Array<{ key: OrderStatus | "all"; label: string }> = [
  { key: "all", label: "全部" },
  { key: "pending", label: "待就诊" },
  { key: "done", label: "已完成" },
  { key: "cancelled", label: "已取消" },
]

const ORDER_TAG: Record<OrderStatus, { type: "danger" | "success" | "default"; text: string }> = {
  pending: { type: "danger", text: "待就诊" },
  done: { type: "success", text: "已完成" },
  cancelled: { type: "default", text: "已取消" },
}

export default function Orders() {
  const [orders, setOrders] = useState<BookingOrder[]>([])
  const [filter, setFilter] = useState<OrderStatus | "all">("all")

  const refresh = () => setOrders(listOrders())

  useDidShow(() => {
    refresh()
  })

  const shown = orders.filter((o) => (filter === "all" ? true : o.status === filter))

  const doCancel = async (order: BookingOrder) => {
    const ok = await confirm("取消预约", "取消后将释放该号源，挂号费将按医院退费规则原路退回。确认取消？")
    if (!ok) return
    try {
      await cancelOrder(order.id)
      toast("已取消预约", "success")
      refresh()
    } catch (e) {
      toast(e instanceof Error ? e.message : "取消失败")
    }
  }

  return (
    <View className="od">
      <View className="od__filters">
        {FILTERS.map((f) => (
          <View
            key={f.key}
            className={`od__filter${filter === f.key ? " od__filter--active" : ""}`}
            onTap={() => setFilter(f.key)}
          >
            {f.label}
          </View>
        ))}
      </View>

      {shown.length === 0 ? (
        <Empty title="暂无相关预约" description="预约挂号成功后记录将展示在这里">
          <View className="od__go-book" onTap={() => Taro.switchTab({ url: "/pages/booking/index" })}>
            <Text className="od__go-book-text">去挂号</Text>
          </View>
        </Empty>
      ) : (
        <View className="od__list">
          {shown.map((o) => {
            const tag = ORDER_TAG[o.status]
            return (
              <View key={o.id} className="od__card">
                <View className="od__head">
                  <View className="od__doc">
                    <Text className="od__doc-name">{o.doctorName}</Text>
                    <Tag type="primary" size="sm" round>
                      {o.doctorTitle}
                    </Tag>
                  </View>
                  <Tag type={tag.type} size="sm" round>
                    {tag.text}
                  </Tag>
                </View>
                <Text className="od__line">{o.deptName} · {o.date}（{o.weekday}）</Text>
                <Text className="od__line">{o.zoneLabel} {o.timeText} · {formatMoney(o.fee)}</Text>
                <Text className="od__line">就诊人：{o.patient.name} · {o.patient.phone}</Text>
                {o.status === "pending" ? (
                  <View className="od__actions">
                    <View className="od__cancel" onTap={() => void doCancel(o)}>
                      <Text className="od__cancel-text">取消预约</Text>
                    </View>
                  </View>
                ) : null}
              </View>
            )
          })}
        </View>
      )}
    </View>
  )
}