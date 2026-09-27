import Taro from "@tarojs/taro"
import type { HospitalLocation } from "./types"

const isWeapp = process.env.TARO_ENV === "weapp"

export function toast(title: string, icon: "none" | "success" | "error" = "none"): void {
  try {
    Taro.showToast({ title, icon, duration: 2000 })
  } catch {
    /* noop */
  }
}

export async function confirm(title: string, content: string): Promise<boolean> {
  try {
    const res = await Taro.showModal({ title, content, confirmText: "确定", cancelText: "取消" })
    return !!res.confirm
  } catch {
    return false
  }
}

export function openCustomerService(): void {
  if (!isWeapp) {
    toast("客服会话需在微信小程序端使用")
    return
  }
  try {
    const option = {
      extInfo: { url: "" },
      corpId: "",
      success: () => undefined,
      fail: () => toast("暂未开通在线客服，可拨打医院热线"),
    } as Parameters<typeof Taro.openCustomerServiceChat>[0]
    Taro.openCustomerServiceChat(option)
  } catch {
    toast("暂未开通在线客服，可拨打医院热线")
  }
}

export function callHotline(phone: string): void {
  if (!isWeapp) {
    toast(`请拨打 ${phone}`)
    return
  }
  try {
    Taro.makePhoneCall({ phoneNumber: phone })
  } catch {
    toast(`请拨打 ${phone}`)
  }
}

export function openNavigation(location: HospitalLocation): void {
  if (isWeapp) {
    try {
      Taro.openLocation({
        latitude: location.latitude,
        longitude: location.longitude,
        name: location.name,
        address: location.address,
        scale: 16,
      })
      return
    } catch {
      /* fallthrough */
    }
  }
  try {
    Taro.showModal({
      title: location.name,
      content: `医院地址：${location.address}\n（小程序端将调起地图导航）`,
      showCancel: false,
    })
  } catch {
    /* noop */
  }
}

export function openExternal(url?: string): void {
  if (!url) {
    toast("该内容暂无跳转地址")
    return
  }
  if (isWeapp) {
    try {
      Taro.setClipboardData({ data: url })
      toast("公众号文章地址已复制，可在微信中打开")
      return
    } catch {
      /* noop */
    }
  }
  try {
    Taro.navigateTo({ url: "" })
  } catch {
    /* noop */
  }
  toast(`外部链接：${url}`)
}

export function mockPay(fee: number): Promise<void> {
  toast(`发起微信支付（模拟）：¥${fee.toFixed(0)}`, "none")
  return new Promise((resolve) => {
    setTimeout(() => {
      Taro.showToast({ title: "支付成功", icon: "success", duration: 1500 })
      resolve()
    }, 800)
  })
}

export function requestVisitReminder(): void {
  if (!isWeapp) return
  try {
    const option = {
      tmplIds: [],
      entityIds: [],
      fail: () => undefined,
    } as Parameters<typeof Taro.requestSubscribeMessage>[0]
    Taro.requestSubscribeMessage(option)
  } catch {
    /* noop */
  }
}