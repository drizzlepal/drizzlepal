import os from "node:os";
import { publicConfig, readConfig } from "../utils/config";
import { okJson } from "../utils/http";
import { listTree } from "../utils/paths";

export default defineEventHandler((event) => {
  const config = readConfig();
  const tree = listTree(os.homedir(), 2, 200);
  okJson(event, {
    config: publicConfig(config),
    workspace: config.workspace,
    tree,
    expanded: [tree.path],
  });
});
