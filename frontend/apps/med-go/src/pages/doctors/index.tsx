import { ScrollView, Text, View } from "@tarojs/components"
import Taro from "@tarojs/taro"
import { useEffect, useState } from "react"
import { DoctorCard } from "../../components/DoctorCard"
import { loadChildren, loadDeptTree, loadDoctorsByDept } from "../../services/api"
import type { Dept, Doctor } from "../../services/types"
import { Empty, Loading, Tag } from "@workspace/taro-ui"
import "./index.scss"

export default function Doctors() {
  const [tops, setTops] = useState<Dept[]>([])
  const [activeDept, setActiveDept] = useState<Dept | null>(null)
  const [deptDocs, setDeptDocs] = useState<Doctor[]>([])
  const [loading, setLoading] = useState(true)
  const [loadingDocs, setLoadingDocs] = useState(false)

  useEffect(() => {
    void (async () => {
      setTops(await loadDeptTree())
      setLoading(false)
    })()
  }, [])

  const selectDept = async (dept: Dept) => {
    setActiveDept(dept)
    setLoadingDocs(true)
    setDeptDocs([])
    const docs = await loadDoctorsByDept(dept.id)
    if (docs.length > 0) {
      setDeptDocs(docs)
      setLoadingDocs(false)
      return
    }
    const subs = await loadChildren(dept.id)
    const collected: Doctor[] = []
    for (const s of subs) {
      collected.push(...(await loadDoctorsByDept(s.id)))
    }
    setDeptDocs(collected)
    setLoadingDocs(false)
  }

  const goDetail = (id: string) => Taro.navigateTo({ url: `/pages/doctor-detail/index?id=${id}` })
  const goSearch = () => Taro.navigateTo({ url: "/pages/doctor-search/index" })
  const goSchedule = (doctorId: string) => Taro.navigateTo({ url: `/pages/schedule/index?doctorId=${doctorId}` })

  return (
    <View className="dk">
      <View className="dk__search-entry" onTap={goSearch}>
        <Text className="dk__search-entry-icon">⌕</Text>
        <Text className="dk__search-entry-text">搜索医生 / 科室 / 擅长病症</Text>
      </View>

      {loading ? (
        <View className="dk__loading">
          <Loading size="lg" text="加载科室" />
        </View>
      ) : (
        <>
          <ScrollView scrollX className="dk__dept-bar">
            <View className="dk__dept-list">
              {tops.map((d) => (
                <View
                  key={d.id}
                  className={`dk__dept-chip${activeDept?.id === d.id ? " dk__dept-chip--active" : ""}`}
                  onTap={() => void selectDept(d)}
                >
                  {d.name}
                </View>
              ))}
            </View>
          </ScrollView>

          {activeDept === null ? (
            <Empty title="请选择科室" description="选择上方科室查看医生简介与出诊信息" />
          ) : loadingDocs ? (
            <View className="dk__loading">
              <Loading size="md" text="加载医生" />
            </View>
          ) : deptDocs.length === 0 ? (
            <Empty title="该科室暂无出诊医生" />
          ) : (
            <View className="dk__list">
              {deptDocs.map((doc) => (
                <View key={doc.id} className="dk__item">
                  <DoctorCard doctor={doc} onTap={() => goDetail(doc.id)} />
                  <View className="dk__item-foot">
                    <Tag type="primary" size="sm" round>
                      介绍
                    </Tag>
                    <View className="dk__book" onTap={() => goSchedule(doc.id)}>
                      <Text className="dk__book-text">去挂号</Text>
                    </View>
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