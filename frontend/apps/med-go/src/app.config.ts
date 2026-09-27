export default {
  pages: [
    "pages/home/index",
    "pages/booking/index",
    "pages/doctors/index",
    "pages/mine/index",
    "pages/doctor-search/index",
    "pages/doctor-detail/index",
    "pages/schedule/index",
    "pages/source/index",
    "pages/booking-form/index",
    "pages/orders/index",
    "pages/news-list/index",
  ],
  window: {
    backgroundTextStyle: "light",
    navigationBarBackgroundColor: "#4f6bf5",
    navigationBarTitleText: "挂号系统",
    navigationBarTextStyle: "white",
  },
  tabBar: {
    color: "#909399",
    selectedColor: "#4f6bf5",
    backgroundColor: "#ffffff",
    borderStyle: "black",
    list: [
      { pagePath: "pages/home/index", text: "首页" },
      { pagePath: "pages/booking/index", text: "预约挂号" },
      { pagePath: "pages/doctors/index", text: "医生介绍" },
      { pagePath: "pages/mine/index", text: "个人中心" },
    ],
  },
  permission: {
    "scope.userLocation": {
      desc: "用于为您定位并规划前往医院的路线",
    },
  },
}