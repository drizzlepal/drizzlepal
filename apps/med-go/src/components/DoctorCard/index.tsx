import { View, Text, Image } from "@tarojs/components"
import { Doctor } from "../../services/types"
import { deptName } from "../../services/api"
import { Tag } from "@workspace/taro-ui"
import "./index.scss"

export interface DoctorCardProps {
  doctor: Doctor
  onTap?: (doctor: Doctor) => void
}

export function DoctorCard({ doctor, onTap }: DoctorCardProps) {
  return (
    <View className="doc-card" hoverClass="doc-card--hover" onTap={() => onTap?.(doctor)}>
      <View className="doc-card__main">
        {doctor.avatarUrl ? (
          <Image className="doc-card__avatar" src={doctor.avatarUrl} mode="aspectFill" />
        ) : (
          <View className="doc-card__avatar doc-card__avatar--fallback">{doctor.name.slice(0, 1)}</View>
        )}
        <View className="doc-card__info">
          <View className="med-row">
            <Text className="doc-card__name">{doctor.name}</Text>
            {doctor.studioId ? <Tag type="warning" size="sm" round>T 名医工作室</Tag> : null}
          </View>
          <Text className="doc-card__meta">
            {doctor.title} · {deptName(doctor.deptId)}
          </Text>
          <View className="doc-card__skills">
            <Tag type="primary" size="sm">{doctor.skills[0]}</Tag>
            {doctor.skills[1] ? <Tag type="primary" size="sm">{doctor.skills[1]}</Tag> : null}
          </View>
        </View>
      </View>
      <View className="doc-card__side">
        <Text className="doc-card__rating">{doctor.rating.toFixed(1)}</Text>
        <Text className="doc-card__count">{doctor.browseCount} 人浏览</Text>
      </View>
    </View>
  )
}