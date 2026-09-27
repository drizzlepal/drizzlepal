import { Input, ScrollView, Swiper, SwiperItem, Text, View } from "@tarojs/components"
import Taro from "@tarojs/taro"
import { useState, useEffect } from "react"
import {
  DoctorCard,
} from "../../components/DoctorCard"
import {
  deptName,
  loadBanners,
  loadNews,
  loadRecommendedDoctors,
  loadStudioDoctors,
  loadStudios,
} from "../../services/api"
import { DEPARTMENTS } from "../../services/data"
import { openCustomerService, toast } from "../../services/system"
import type { Banner, Doctor, HospitalNews, Studio } from "../../services/types"
import { Button, Divider, Loading, Tag } from "@workspace/taro-ui"
import "./index.scss"

const BANNER_GRADIENTS = [
  "linear-gradient(135deg, #6d8bff 0%, #4f6bf5 100%)",
  "linear-gradient(135deg, #17a673 0%, #0e8a5c 100%)",
  "linear-gradient(135deg, #fb9c2e 0%, #f08a10 100%)",
]

export default function Home() {
  const [keyword, setKeyword] = useState("")
  const [banners, setBanners] = useState<Banner[]>([])
  const [doctors, setDoctors] = useState<Doctor[]>([])
  const [studios, setStudios] = useState<Studio[]>([])
  const [news, setNews] = useState<HospitalNews[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    void (async () => {
      const [b, d, s, n] = await Promise.all([
        loadBanners(),
        loadRecommendedDoctors(),
        loadStudios(),
        loadNews(3),
      ])
      setBanners(b)
      setDoctors(d)
      setStudios(s)
      setNews(n)
      setLoading(false)
    })()
  }, [])

  const goSearch = () => {
    const kw = encodeURIComponent(keyword.trim())
    Taro.navigateTo({ url: `/pages/doctor-search/index?keyword=${kw}` })
  }

  const goBooking = () => Taro.switchTab({ url: "/pages/booking/index" })
  const goDoctor = (id: string) => Taro.navigateTo({ url: `/pages/doctor-detail/index?id=${id}` })
  const goNews = () => Taro.navigateTo({ url: "/pages/news-list/index" })
  const goStudio = async (studio: Studio) => {
    const s = await loadStudioDoctors(studio.id)
    if (s.length === 0) {
      toast("该工作室暂未配置出诊医生")
      return
    }
    goDoctor(s[0].id)
  }

  return (
    <View className="home">
      <View className="home__search">
        <View className="home__search-box">
          <Text className="home__search-icon">⌕</Text>
          <Input
            className="home__search-input"
            placeholder="搜索医生 / 科室 / 擅长病症"
            value={keyword}
            confirmType="search"
            onInput={(e) => setKeyword(e.detail.value)}
            onConfirm={goSearch}
          />
        </View>
        <Button size="sm" variant="primary" onTap={goSearch}>搜索</Button>
      </View>

      {loading ? (
        <View className="home__loading">
          <Loading size="lg" text="加载中" />
        </View>
      ) : (
        <>
          <Swiper
            className="home__banner"
            circular
            autoplay
            interval={4000}
            indicatorDots
            indicatorColor="rgba(255,255,255,0.5)"
            indicatorActiveColor="#ffffff"
          >
            {banners.map((b, i) => (
              <SwiperItem key={b.id}>
                <View
                  className="home__banner-card"
                  style={{ background: BANNER_GRADIENTS[i % BANNER_GRADIENTS.length] }}
                  onTap={() => (b.link ? toast(b.link) : undefined)}
                >
                  <Text className="home__banner-title">{b.title}</Text>
                  {b.subtitle ? <Text className="home__banner-sub">{b.subtitle}</Text> : null}
                </View>
              </SwiperItem>
            ))}
          </Swiper>

          <View className="home__actions">
            <View className="home__action home__action--primary" onTap={goBooking}>
              <Text className="home__action-name">门诊挂号</Text>
              <Text className="home__action-desc">在线选科选专家</Text>
            </View>
            <View className="home__action" onTap={openCustomerService}>
              <Text className="home__action-name">在线咨询</Text>
              <Text className="home__action-desc">微信客服接待</Text>
            </View>
            <View className="home__action" onTap={goNews}>
              <Text className="home__action-name">医院新闻</Text>
              <Text className="home__action-desc">资讯动态</Text>
            </View>
          </View>

          <View className="home__section">
            <View className="med-row">
              <Text className="home__section-title">科室推荐</Text>
              <View className="home__section-more" onTap={goBooking}>全部 ›</View>
            </View>
            <ScrollView scrollX className="home__dept-scroll">
              {DEPARTMENTS.filter((d) => d.parentId === null).map((d) => (
                <View key={d.id} className="home__dept-chip" onTap={goBooking}>
                  {d.name}
                </View>
              ))}
            </ScrollView>
          </View>

          <View className="home__section">
            <View className="med-row">
              <Text className="home__section-title">医生推荐</Text>
              <View className="home__section-more" onTap={goSearch}>更多 ›</View>
            </View>
            <ScrollView scrollX className="home__doctor-scroll">
              {doctors.map((d) => (
                <View key={d.id} className="home__doctor-item" onTap={() => goDoctor(d.id)}>
                  <DoctorCard doctor={d} />
                  <Tag type="primary" size="sm" round>{deptName(d.deptId)}</Tag>
                </View>
              ))}
            </ScrollView>
          </View>

          <View className="home__section">
            <View className="med-row">
              <Text className="home__section-title">名医工作室</Text>
            </View>
            {studios.map((s) => (
              <View key={s.id} className="home__studio" hoverClass="home__studio--hover" onTap={() => void goStudio(s)}>
                <View className="home__studio-icon">{s.name.slice(0, 1)}</View>
                <View className="home__studio-info">
                  <Text className="home__studio-name">{s.name}</Text>
                  <Text className="home__studio-intro">{s.intro}</Text>
                  <View className="home__studio-doctors">
                    {s.doctorIds.map((id) => (
                      <Tag key={id} type="warning" size="sm" round>专家</Tag>
                    ))}
                  </View>
                </View>
              </View>
            ))}
          </View>

          <View className="home__section">
            <View className="med-row">
              <Text className="home__section-title">医院新闻</Text>
              <View className="home__section-more" onTap={goNews}>更多 ›</View>
            </View>
            {news.map((n) => (
              <View key={n.id} className="home__news" onTap={goNews}>
                <View className="home__news-cover" style={{ background: n.coverColor }}>
                  <Text className="home__news-cover-text">NEWS</Text>
                </View>
                <View className="home__news-body">
                  <Text className="home__news-title">{n.title}</Text>
                  <Text className="home__news-date">{n.date}</Text>
                </View>
              </View>
            ))}
            <Divider />
            <Button size="sm" variant="outline" block onTap={goNews}>
              查看全部新闻
            </Button>
          </View>
        </>
      )}
    </View>
  )
}