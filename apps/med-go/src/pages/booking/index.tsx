import { Text, View } from "@tarojs/components"
import Taro from "@tarojs/taro"
import { useEffect, useState } from "react"
import { loadChildren, loadDeptTree } from "../../services/api"
import type { Dept } from "../../services/types"
import { Empty, Loading, Tag } from "@workspace/taro-ui"
import "./index.scss"

export default function Booking() {
  const [tops, setTops] = useState<Dept[]>([])
  const [childrenMap, setChildrenMap] = useState<Record<string, Dept[]>>({})
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    void (async () => {
      const list = await loadDeptTree()
      setTops(list)
      const map: Record<string, Dept[]> = {}
      await Promise.all(
        list.map(async (d) => {
          map[d.id] = await loadChildren(d.id)
        }),
      )
      setChildrenMap(map)
      setLoading(false)
    })()
  }, [])

  const goSchedule = (deptId: string, deptNameValue: string) => {
    Taro.navigateTo({ url: `/pages/schedule/index?deptId=${deptId}&deptName=${encodeURIComponent(deptNameValue)}` })
  }

  const goSearch = () => Taro.navigateTo({ url: "/pages/doctor-search/index" })

  return (
    <View className="bk">
      <View className="bk__search-entry" onTap={goSearch}>
        <Text className="bk__search-entry-icon">⌕</Text>
        <Text className="bk__search-entry-text">搜索医生 / 科室</Text>
      </View>

      {loading ? (
        <View className="bk__loading">
          <Loading size="lg" text="加载科室" />
        </View>
      ) : tops.length === 0 ? (
        <Empty title="暂无科室" />
      ) : (
        <View>
          {tops.map((d) => {
            const subs = childrenMap[d.id] ?? []
            return (
              <View key={d.id} className="bk__dept">
                <View className="bk__dept-head">
                  <Text className="bk__dept-name">{d.name}</Text>
                  <Text className="bk__dept-intro">{d.intro ?? ""}</Text>
                </View>
                <View className="bk__dept-subs">
                  {subs.length > 0 ? (
                    subs.map((s) => (
                      <View key={s.id} className="bk__sub" onTap={() => goSchedule(s.id, s.name)}>
                        <Text className="bk__sub-name">{s.name}</Text>
                        <Tag type="primary" size="sm" round>
                          挂号
                        </Tag>
                      </View>
                    ))
                  ) : (
                    <View className="bk__sub" onTap={() => goSchedule(d.id, d.name)}>
                      <Text className="bk__sub-name">院内门诊</Text>
                      <Tag type="primary" size="sm" round>
                        挂号
                      </Tag>
                    </View>
                  )}
                </View>
              </View>
            )
          })}
        </View>
      )}
    </View>
  )
}