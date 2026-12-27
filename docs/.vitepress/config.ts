// 站点结构参考 compose-miuix-ui/miuix 的文档站（Apache-2.0）：VitePress 加一份编成网页的 Compose 演示。
import { readFileSync, readdirSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { defineConfig, type DefaultTheme } from "vitepress";

const root = fileURLToPath(new URL("..", import.meta.url));
const base = process.env.DOCS_BASE ?? "/";
const repo = "https://github.com/xjtu-dzhz/compose-dzhz-ui";

const groups: [string, string, string][] = [
  ["controls", "按钮与选择", "Controls"],
  ["fields", "输入与搜索", "Fields"],
  ["feedback", "加载与提示", "Feedback"],
  ["lists", "列表与设置", "Lists"],
  ["overlay", "面板、对话框、菜单", "Overlays"],
  ["page", "页面与导航", "Pages"],
  ["glass", "玻璃", "Glass"],
  ["board", "卡片板与头图", "Board"],
  ["motion", "动效与背景", "Motion"],
  ["media", "图表与文档", "Media"],
];

/** 每页开头写着它叫什么、属于哪组、排第几，侧栏照着排：加一页不用改这里。 */
function pages(dir: string) {
  return readdirSync(root + dir)
    .filter((f) => f.endsWith(".md") && f !== "index.md")
    .map((f) => {
      const head = readFileSync(`${root}${dir}/${f}`, "utf8").replace(/\r/g, "").split("\n---")[0];
      const read = (key: string) => head.match(new RegExp(`^${key}:\\s*(.+)$`, "m"))?.[1].trim() ?? "";
      return { link: `/${dir}/${f.slice(0, -3)}`, text: read("title"), group: read("group"), order: Number(read("order") || 99) };
    })
    .sort((a, b) => a.order - b.order);
}

function sidebar(prefix: string, english: boolean): DefaultTheme.SidebarItem[] {
  const all = pages(`${prefix}components`);
  return [
    { text: english ? "Guide" : "指南", items: pages(`${prefix}guide`) },
    ...groups
      .map(([id, zh, en]) => ({ id, text: english ? en : zh, collapsed: false, items: all.filter((p) => p.group === id) }))
      .filter((g) => g.items.length > 0),
  ];
}

export default defineConfig({
  base,
  title: "dzhz-ui",
  cleanUrls: true,
  srcExclude: ["WRITING.md"],
  lastUpdated: false,
  head: [
    ["link", { rel: "icon", type: "image/svg+xml", href: `${base}icon.svg` }],
  ],
  markdown: {
    theme: { light: "github-light", dark: "github-dark" },
    // 「弹性头图 StretchHeader」这种标题，代码里的名字单独一行、小一号
    config(md) {
      md.renderer.rules.text = (tokens, i) => {
        const text = md.utils.escapeHtml(tokens[i].content);
        return tokens[i].meta?.title ? text.replace(/^(.*[\u4e00-\u9fff]) ([A-Za-z][\w.、, ]*)$/, '$1 <span class="api">$2</span>') : text;
      };
      md.core.ruler.push("page_title", (state) => {
        state.tokens.forEach((token, i) => {
          if (token.type === "heading_open" && token.tag === "h1") state.tokens[i + 1]?.children?.forEach((child) => child.type === "text" && (child.meta = { title: true }));
        });
      });
    },
  },
  themeConfig: {
    socialLinks: [{ icon: "github", link: repo }],
    search: {
      provider: "local",
      options: {
        locales: {
          root: {
            translations: {
              button: { buttonText: "搜索", buttonAriaLabel: "搜索" },
              modal: {
                noResultsText: "没有找到",
                resetButtonTitle: "清空",
                footer: { selectText: "打开", navigateText: "切换", closeText: "关闭" },
              },
            },
          },
        },
      },
    },
  },
  locales: {
    root: {
      label: "简体中文",
      lang: "zh-CN",
      description: "Compose Multiplatform 控件库：安卓、iOS、鸿蒙、桌面和网页",
      themeConfig: {
        nav: [
          { text: "指南", link: "/guide/getting-started", activeMatch: "^/guide/" },
          { text: "控件", link: "/components/button", activeMatch: "^/components/" },
        ],
        sidebar: sidebar("", false),
        outline: { level: [2, 3], label: "本页内容" },
        docFooter: { prev: "上一页", next: "下一页" },
        returnToTopLabel: "回到顶部",
        sidebarMenuLabel: "目录",
        darkModeSwitchLabel: "主题",
        lightModeSwitchTitle: "切换到浅色",
        darkModeSwitchTitle: "切换到深色",
        langMenuLabel: "语言",
      },
    },
    en: {
      label: "English",
      lang: "en-US",
      link: "/en/",
      description: "A Compose Multiplatform component library for Android, iOS, HarmonyOS, desktop and web",
      themeConfig: {
        nav: [
          { text: "Guide", link: "/en/guide/getting-started", activeMatch: "^/en/guide/" },
          { text: "Components", link: "/en/components/button", activeMatch: "^/en/components/" },
        ],
        sidebar: sidebar("en/", true),
        outline: { level: [2, 3] },
      },
    },
  },
});
