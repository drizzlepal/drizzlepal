import { nextJsConfig } from "@workspace/eslint-config/next-js";

/** @type {import("eslint").Linter.Config} */
export default [
  ...nextJsConfig,
  {
    ignores: [".next/**", "next-env.d.ts"],
  },
  {
    // React Three Fiber 使用小写 intrinsic 元素（<mesh> / <boxGeometry> 等），
    // 这些属性对 react/no-unknown-property 而言是“未知属性”，属于预期情况。
    // 同时 R3F 场景是命令式、逐帧修改 three 对象的代码，React 的
    // purity / immutability 规则并不适用，这里统一关闭。
    files: ["components/aquarium/**/*.tsx"],
    rules: {
      "react/no-unknown-property": "off",
      "react-hooks/purity": "off",
      "react-hooks/immutability": "off",
    },
  },
];