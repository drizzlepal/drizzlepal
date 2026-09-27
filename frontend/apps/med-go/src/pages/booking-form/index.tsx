import { Input, Text, View } from "@tarojs/components"
import Taro, { useRouter } from "@tarojs/taro"
import { useEffect, useState } from "react"
import { deptName, doctorById, findZone, loadSources, reserveSource } from "../../services/api"
import { getPatient, savePatient } from "../../services/storage"
import { confirm, mockPay, requestVisitReminder, toast } from "../../services/system"
import type { Doctor, Patient } from "../../services/types"
import { Button, Card, Loading, Tag } from "@workspace/taro-ui"
import "./index.scss"

export default function BookingForm() {
  const router = useRouter()
  const doctorId = router.params.doctorId ?? ""
  const date = router.params.date ?? ""
  const zoneId = router.params.zoneId ?? ""
  const sourceId = router.params.sourceId ?? ""

  const [doctor, setDoctor] = useState<Doctor | null>(null)
  const [fee, setFee] = useState(0)
  const [timeText, setTimeText] = useState("")
  const [zoneLabel, setZoneLabel] = useState("")
  const [patient, setPatient] = useState<Patient>({ name: "", idCard: "", phone: "", cardNo: "" })
  const [ready, setReady] = useState(false)
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    void (async () => {
      const saved = getPatient()
      if (saved) setPatient(saved)
      const doc = doctorById(doctorId) ?? null
      const zone = await findZone(doctorId, date, zoneId)
      const source = (await loadSources(doctorId, date, zoneId)).find((s) => s.id === sourceId)
      setDoctor(doc)
      if (zone) setZoneLabel(zone.label)
      if (source) {
        setFee(source.fee)
        setTimeText(source.timeLabel)
      }
      setReady(true)
    })()
  }, [doctorId, date, zoneId, sourceId])

  const updateField = (field: keyof Patient, value: string) => {
    setPatient((prev) => ({ ...prev, [field]: value }))
  }

  const validate = (): boolean => {
    if (!patient.name.trim()) {
      toast("请填写就诊人姓名")
      return false
    }
    if (!/^\d{15}$|^\d{17}[\dXx]$/.test(patient.idCard.trim())) {
      toast("身份证号格式不正确")
      return false
    }
    if (!/^1\d{10}$/.test(patient.phone.trim())) {
      toast("手机号格式不正确")
      return false
    }
    return true
  }

  const submit = async () => {
    if (submitting || !validate()) return
    const ok = await confirm("确认挂号", `确认预约 ${doctor?.name ?? ""} ${date} ${timeText}，费用 ${fee} 元？`)
    if (!ok) return
    setSubmitting(true)
    try {
      await reserveSource(doctorId, date, zoneId, sourceId, { ...patient, name: patient.name.trim() })
      await mockPay(fee)
      savePatient(patient)
      requestVisitReminder()
      toast("挂号成功", "success")
      Taro.navigateTo({ url: "/pages/orders/index" })
    } catch (e) {
      toast(e instanceof Error ? e.message : "挂号失败")
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <View className="bf">
      {!ready ? (
        <View className="bf__loading">
          <Loading size="lg" text="加载信息" />
        </View>
      ) : (
        <>
          <View className="bf__section">
            <Card title="就诊信息">
              <View className="bf__summary">
                <View className="med-row">
                  {doctor ? (
                    <>
                      <Text className="bf__doc-name">{doctor.name}</Text>
                      <Tag type="primary" size="sm" round>
                        {doctor.title}
                      </Tag>
                    </>
                  ) : null}
                </View>
                <Text className="bf__summary-line">
                  {deptName(doctor?.deptId ?? "")} · {date} · {zoneLabel}
                </Text>
                <Text className="bf__summary-line">
                  时段：{timeText} · 挂号费 {fee} 元
                </Text>
              </View>
            </Card>
          </View>

          <View className="bf__section">
            <Card title="就诊人信息">
              <View className="bf__field">
                <Text className="bf__label">姓名</Text>
                <Input
                  className="bf__input"
                  placeholder="请输入就诊人姓名"
                  value={patient.name}
                  onInput={(e) => updateField("name", e.detail.value)}
                />
              </View>
              <View className="bf__field">
                <Text className="bf__label">身份证号</Text>
                <Input
                  className="bf__input"
                  placeholder="18 位身份证号"
                  type="idcard"
                  value={patient.idCard}
                  onInput={(e) => updateField("idCard", e.detail.value)}
                />
              </View>
              <View className="bf__field">
                <Text className="bf__label">手机号</Text>
                <Input
                  className="bf__input"
                  placeholder="11 位手机号"
                  type="number"
                  maxlength={11}
                  value={patient.phone}
                  onInput={(e) => updateField("phone", e.detail.value)}
                />
              </View>
              <View className="bf__field">
                <Text className="bf__label">就诊卡号</Text>
                <Input
                  className="bf__input"
                  placeholder="选填"
                  value={patient.cardNo}
                  onInput={(e) => updateField("cardNo", e.detail.value)}
                />
              </View>
            </Card>
          </View>

          <View className="bf__note">
            <Text className="bf__note-text">号源已为您锁定，请于 10 分钟内完成支付，逾期将自动释放。</Text>
          </View>

          <View className="bf__footer">
            <Button variant="primary" size="lg" block loading={submitting} onTap={() => void submit()}>
              提交并支付 {fee} 元
            </Button>
          </View>
        </>
      )}
    </View>
  )
}