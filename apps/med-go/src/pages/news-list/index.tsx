import { Text, View } from "@tarojs/components"
import { useEffect, useState } from "react"
import { loadNews } from "../../services/api"
import { openExternal } from "../../services/system"
import type { HospitalNews } from "../../services/types"
import { Empty, Loading } from "@workspace/taro-ui"
import "./index.scss"

export default function NewsList() {
  const [news, setNews] = useState<HospitalNews[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    void (async () => {
      setNews(await loadNews())
      setLoading(false)
    })()
  }, [])

  return (
    <View className="nl">
      {loading ? (
        <View className="nl__loading">
          <Loading size="lg" text="加载新闻" />
        </View>
      ) : news.length === 0 ? (
        <Empty title="暂无新闻" />
      ) : (
        <View>
          {news.map((n) => (
            <View key={n.id} className="nl__item" hoverClass="nl__item--hover" onTap={() => openExternal(n.externalUrl)}>
              <View className="nl__cover" style={{ background: n.coverColor }}>
                <Text className="nl__cover-text">NEWS</Text>
              </View>
              <View className="nl__body">
                <Text className="nl__title">{n.title}</Text>
                <Text className="nl__summary">{n.summary}</Text>
                <Text className="nl__date">{n.date}</Text>
              </View>
            </View>
          ))}
        </View>
      )}
    </View>
  )
}