import { Text, View } from "@tarojs/components"
import Taro, { useRouter } from "@tarojs/taro"
import { useEffect, useState } from "react"
import { deptName, doctorById, loadSources } from "../../services/api"
import { formatMoney } from "../../utils/date"
import type { Doctor, SourceItem } from "../../services/types"
import { Empty, Loading, Tag } from "@workspace/taro-ui"
import "./index.scss"

export default function Source() {
  const router = useRouter()
  const doctorId = router.params.doctorId ?? ""
  const date = router.params.date ?? ""
  const zoneId = router.params.zoneId ?? ""

  const [doctor, setDoctor] = useState<Doctor | null>(null)
  const [sources, setSources] = useState<SourceItem[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    void (async () => {
      const [doc, list] = await Promise.all([doctorById(doctorId) ?? null, loadSources(doctorId, date, zoneId)])
      setDoctor(doc)
      setSources(list)
      setLoading(false)
    })()
  }, [doctorId, date, zoneId])

  const goForm = (source: SourceItem) => {
    Taro.navigateTo({
      url: `/pages/booking-form/index?doctorId=${doctorId}&date=${date}&zoneId=${zoneId}&sourceId=${source.id}`,
    })
  }

  const zoneLabel = zoneId.endsWith("-am") ? "上午" : zoneId.endsWith("-pm") ? "下午" : "夜间"

  return (
    <View className="sr">
      {loading ? (
        <View className="sr__loading">
          <Loading size="lg" text="加载号源" />
        </View>
      ) : (
        <>
          <View className="sr__head">
            <View className="med-row">
              {doctor ? (
                <>
                  <Text className="sr__doc">医生：{doctor.name}</Text>
                  <Tag type="primary" size="sm" round>
                    {doctor.title}
                  </Tag>
                </>
              ) : null}
            </View>
            <Text className="sr__meta">
              {date} · {zoneLabel} · {deptName(doctor?.deptId ?? "")}
            </Text>
          </View>

          {sources.length === 0 ? (
            <Empty title="该时段暂无号源" description="请返回选择其他时段" />
          ) : (
            <View className="sr__list">
              {sources.map((s) => (
                <View
                  key={s.id}
                  className={`sr__item${s.remain <= 0 ? " sr__item--full" : ""}`}
                  hoverClass="sr__item--hover"
                  onTap={() => (s.remain > 0 ? goForm(s) : undefined)}
                >
                  <Text className="sr__time">{s.timeLabel}</Text>
                  <View className="sr__side">
                    <Text className="sr__fee">{formatMoney(s.fee)}</Text>
                    <Text className="sr__remain">{s.remain > 0 ? `余 ${s.remain} 号` : "约满"}</Text>
                  </View>
                  <View className={`sr__book${s.remain > 0 ? " sr__book--available" : ""}`}>
                    <Text className="sr__book-text">{s.remain > 0 ? "可约" : "已满"}</Text>
                  </View>
                </View>
              ))}
            </View>
          )}
        </>
      )}
    </View>
  )
}