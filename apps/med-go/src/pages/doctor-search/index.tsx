import { Input, ScrollView, Text, View } from "@tarojs/components"
import Taro, { useRouter } from "@tarojs/taro"
import { useEffect, useMemo, useState } from "react"
import { DoctorCard } from "../../components/DoctorCard"
import { searchDoctors } from "../../services/api"
import { DEPARTMENTS } from "../../services/data"
import type { Doctor } from "../../services/types"
import { Empty, Loading } from "@workspace/taro-ui"
import "./index.scss"

const TITLES = ["主任医师", "副主任医师", "主治医师"]

export default function DoctorSearch() {
  const router = useRouter()
  const [keyword, setKeyword] = useState(decodeURIComponent(router.params.keyword ?? ""))
  const [deptId, setDeptId] = useState<string | null>(null)
  const [title, setTitle] = useState<string | null>(null)
  const [sort, setSort] = useState<"default" | "rating" | "browse">("default")
  const [results, setResults] = useState<Doctor[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let cancelled = false
    void (async () => {
      const list = await searchDoctors(keyword)
      if (!cancelled) setResults(list)
      setLoading(false)
    })()
    return () => {
      cancelled = true
    }
  }, [keyword])

  const shown = useMemo(() => {
    let list = [...results]
    if (deptId) list = list.filter((d) => d.deptId === deptId || d.deptId.startsWith(`${deptId}-`))
    if (title) list = list.filter((d) => d.title === title)
    if (sort === "rating") list.sort((a, b) => b.rating - a.rating)
    if (sort === "browse") list.sort((a, b) => b.browseCount - a.browseCount)
    return list
  }, [results, deptId, title, sort])

  const topDepts = DEPARTMENTS.filter((d) => d.parentId === null)
  const goDetail = (id: string) => Taro.navigateTo({ url: `/pages/doctor-detail/index?id=${id}` })

  const onSearch = () => {
    setLoading(true)
    void (async () => {
      setResults(await searchDoctors(keyword))
      setLoading(false)
    })()
  }

  return (
    <View className="ds">
      <View className="ds__search">
        <View className="ds__search-box">
          <Text className="ds__search-icon">⌕</Text>
          <Input
            className="ds__search-input"
            placeholder="医生姓名 / 科室 / 擅长病症"
            value={keyword}
            confirmType="search"
            onInput={(e) => setKeyword(e.detail.value)}
            onConfirm={onSearch}
          />
        </View>
        <View className="ds__search-btn" onTap={onSearch}>搜索</View>
      </View>

      <View className="ds__filters">
        <ScrollView scrollX className="ds__scroll">
          <View
            className={`ds__chip${deptId === null ? " ds__chip--active" : ""}`}
            onTap={() => setDeptId(null)}
          >
            全部科室
          </View>
          {topDepts.map((d) => (
            <View
              key={d.id}
              className={`ds__chip${deptId === d.id ? " ds__chip--active" : ""}`}
              onTap={() => setDeptId(d.id)}
            >
              {d.name}
            </View>
          ))}
        </ScrollView>
        <View className="ds__filter-row">
          <ScrollView scrollX className="ds__scroll">
            <View
              className={`ds__mini-chip${title === null ? " ds__mini-chip--active" : ""}`}
              onTap={() => setTitle(null)}
            >
              全部职称
            </View>
            {TITLES.map((t) => (
              <View key={t} className={`ds__mini-chip${title === t ? " ds__mini-chip--active" : ""}`} onTap={() => setTitle(t)}>
                {t}
              </View>
            ))}
          </ScrollView>
          <View className="ds__sort">
            {(["default", "rating", "browse"] as const).map((s) => (
              <View
                key={s}
                className={`ds__sort-item${sort === s ? " ds__sort-item--active" : ""}`}
                onTap={() => setSort(s)}
              >
                {s === "default" ? "综合" : s === "rating" ? "评分" : "热度"}
              </View>
            ))}
          </View>
        </View>
      </View>

      <View className="ds__result">
        {loading ? (
          <View className="ds__loading">
            <Loading size="lg" text="搜索中" />
          </View>
        ) : shown.length === 0 ? (
          <Empty title="未找到匹配医生" description="换个关键词或放宽筛选条件试试" />
        ) : (
          <View className="ds__list">
            {shown.map((doc) => (
              <View key={doc.id} className="ds__item">
                <DoctorCard doctor={doc} onTap={() => goDetail(doc.id)} />
              </View>
            ))}
          </View>
        )}
      </View>
    </View>
  )
}