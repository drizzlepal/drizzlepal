import { Text, View } from "@tarojs/components"
import Taro, { useRouter } from "@tarojs/taro"
import { useEffect, useState } from "react"
import { DoctorCard } from "../../components/DoctorCard"
import { deptName, doctorById, loadStudioDoctors } from "../../services/api"
import { STUDIOS } from "../../services/data"
import { openCustomerService } from "../../services/system"
import type { Doctor } from "../../services/types"
import { Button, Card, Divider, Loading, Tag } from "@workspace/taro-ui"
import "./index.scss"

export default function DoctorDetail() {
  const router = useRouter()
  const doctorId = router.params.id ?? ""
  const [doctor, setDoctor] = useState<Doctor | null>(null)
  const [team, setTeam] = useState<Doctor[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    void (async () => {
      const doc = doctorById(doctorId) ?? null
      setDoctor(doc)
      if (doc?.studioId) {
        setTeam(await loadStudioDoctors(doc.studioId))
      }
      setLoading(false)
    })()
  }, [doctorId])

  if (loading) {
    return (
      <View className="dd">
        <View className="dd__loading">
          <Loading size="lg" text="加载中" />
        </View>
      </View>
    )
  }

  if (!doctor) {
    return (
      <View className="dd">
        <Text className="dd__empty">未找到该医生</Text>
      </View>
    )
  }

  const studio = doctor.studioId ? STUDIOS.find((s) => s.id === doctor.studioId) : undefined
  const goSchedule = () => Taro.navigateTo({ url: `/pages/schedule/index?doctorId=${doctor!.id}` })
  const goDoctor = (id: string) => Taro.redirectTo({ url: `/pages/doctor-detail/index?id=${id}` })

  return (
    <View className="dd">
      <View className="dd__hero">
        <View className="dd__avatar">{doctor.name.slice(0, 1)}</View>
        <View className="dd__hero-info">
          <View className="med-row">
            <Text className="dd__name">{doctor.name}</Text>
            <Tag type="primary" size="sm" round>
              {doctor.title}
            </Tag>
          </View>
          <Text className="dd__dept">
            {deptName(doctor.deptId)} · 评分 {doctor.rating.toFixed(1)} · {doctor.browseCount} 人浏览
          </Text>
        </View>
      </View>

      <View className="dd__section">
        <Card title="擅长方向">
          <View className="dd__skills">
            {doctor.skills.map((s) => (
              <Tag key={s} type="primary" size="md">
                {s}
              </Tag>
            ))}
          </View>
        </Card>
      </View>

      <View className="dd__section">
        <Card title="医生简介">
          <Text className="dd__intro">{doctor.intro}</Text>
        </Card>
      </View>

      {studio ? (
        <View className="dd__section">
          <Card title={`${studio.name}`}>
            <Text className="dd__studio-intro">{studio.intro}</Text>
            <Divider />
            <View className="dd__team">
              {team.map((mem) => (
                <DoctorCard key={mem.id} doctor={mem} onTap={() => goDoctor(mem.id)} />
              ))}
            </View>
          </Card>
        </View>
      ) : null}

      <View className="dd__footer">
        <Button variant="secondary" size="lg" block onTap={openCustomerService}>
          在线咨询
        </Button>
        <Button variant="primary" size="lg" block onTap={goSchedule}>
          预约挂号
        </Button>
      </View>
    </View>
  )
}