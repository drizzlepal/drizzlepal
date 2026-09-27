import { ScrollView, Text, View } from "@tarojs/components"
import Taro, { useRouter } from "@tarojs/taro"
import { useEffect, useState } from "react"
import { DoctorCard } from "../../components/DoctorCard"
import {
  deptName,
  doctorById,
  loadDoctorsByDept,
  loadDoctorSchedule,
} from "../../services/api"
import { nextDays, formatMoney } from "../../utils/date"
import type { Doctor, ScheduleDay, ScheduleZone } from "../../services/types"
import { Empty, Loading, Tag } from "@workspace/taro-ui"
import "./index.scss"

export default function Schedule() {
  const router = useRouter()
  const deptId = router.params.deptId ?? ""
  const deptNameQuery = decodeURIComponent(router.params.deptName ?? "")
  const doctorId = router.params.doctorId ?? ""

  const [doctor, setDoctor] = useState<Doctor | null>(null)
  const [deptDoctors, setDeptDoctors] = useState<Doctor[]>([])
  const [days, setDays] = useState<ScheduleDay[]>([])
  const [selectedDate, setSelectedDate] = useState("")
  const [loading, setLoading] = useState(true)

  const dayList = nextDays(7)

  useEffect(() => {
    void (async () => {
      if (doctorId) {
        setDoctor(doctorById(doctorId) ?? null)
        const schedule = await loadDoctorSchedule(doctorId)
        setDays(schedule)
        setSelectedDate(schedule[0]?.date ?? "")
      } else if (deptId) {
        const docs = await loadDoctorsByDept(deptId)
        if (docs.length === 0) {
          const top = doctorById(deptId)
          if (top) {
            setDoctor(top)
          }
        }
        setDeptDoctors(docs)
      }
      setLoading(false)
    })()
  }, [doctorId, deptId])

  const selectedZones: ScheduleZone[] =
    days.find((d) => d.date === selectedDate)?.zones ?? []

  const goDoctorSchedule = (id: string) => {
    Taro.redirectTo({ url: `/pages/schedule/index?doctorId=${id}` })
  }

  if (loading) {
    return (
      <View className="sc">
        <View className="sc__loading">
          <Loading size="lg" text="加载排班" />
        </View>
      </View>
    )
  }

  if (deptId && !doctorId) {
    return (
      <View className="sc">
        <Text className="sc__dept-title">{deptNameQuery || deptName(deptId)}</Text>
        {deptDoctors.length === 0 ? (
          <Empty title="该科室暂无出诊医生" />
        ) : (
          <View className="sc__doc-list">
            {deptDoctors.map((doc) => (
              <View key={doc.id} className="sc__doc-item">
                <DoctorCard doctor={doc} onTap={() => goDoctorSchedule(doc.id)} />
                <View className="sc__doc-book" onTap={() => goDoctorSchedule(doc.id)}>
                  <Text className="sc__doc-book-text">查看排班</Text>
                </View>
              </View>
            ))}
          </View>
        )}
      </View>
    )
  }

  if (!doctor) {
    return (
      <View className="sc">
        <Empty title="未找到医生" />
      </View>
    )
  }

  const goSource = (zone: ScheduleZone) => {
    Taro.navigateTo({
      url: `/pages/source/index?doctorId=${doctor.id}&date=${selectedDate}&zoneId=${zone.id}`,
    })
  }

  return (
    <View className="sc">
      <View className="sc__doctor">
        <View className="sc__avatar">{doctor.name.slice(0, 1)}</View>
        <View className="sc__doctor-info">
          <View className="med-row">
            <Text className="sc__doctor-name">{doctor.name}</Text>
            <Tag type="primary" size="sm" round>
              {doctor.title}
            </Tag>
          </View>
          <Text className="sc__doctor-dept">{deptName(doctor.deptId)} · {doctor.skills.join(" / ")}</Text>
        </View>
      </View>

      <ScrollView scrollX className="sc__days">
        {dayList.map((d, i) => {
          const hasSchedule = days.some((day) => day.date === d.date && day.zones.some((z) => z.remain > 0))
          return (
            <View
              key={d.date}
              className={`sc__day${selectedDate === d.date ? " sc__day--active" : ""}${hasSchedule ? "" : " sc__day--empty"}`}
              onTap={() => setSelectedDate(d.date)}
            >
              <Text className="sc__day-label">{i === 0 ? "今天" : d.label}</Text>
              <Text className="sc__day-week">{d.weekday}</Text>
              <Text className="sc__day-mark">{hasSchedule ? "有号" : "无号"}</Text>
            </View>
          )
        })}
      </ScrollView>

      <View className="sc__zones">
        {selectedZones.length === 0 ? (
          <Empty title="该日未排班" description="请选择其他日期" />
        ) : (
          selectedZones.map((z) => (
            <View key={z.id} className="sc__zone" hoverClass="sc__zone--hover" onTap={() => (z.remain > 0 ? goSource(z) : undefined)}>
              <View className="sc__zone-info">
                <Text className="sc__zone-label">{z.label}</Text>
                <Text className="sc__zone-time">{z.timeRange}</Text>
              </View>
              <View className="sc__zone-side">
                <Text className="sc__zone-remain">
                  {z.remain > 0 ? `余 ${z.remain}/${z.total}` : "已约满"}
                </Text>
                <Text className="sc__zone-fee">{formatMoney(z.fee)}</Text>
                <View className={`sc__zone-btn${z.remain > 0 ? " sc__zone-btn--available" : ""}`}>
                  <Text className="sc__zone-btn-text">{z.remain > 0 ? "选号源" : "约满"}</Text>
                </View>
              </View>
            </View>
          ))
        )}
      </View>
    </View>
  )
}