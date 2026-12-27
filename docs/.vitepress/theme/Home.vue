<script setup lang="ts">
// 首页是一块卡片板：一组控件一张卡，卡里是用网页写的小样。光跟着指针走，挨着的卡片在朝着它的边上接到一线。
import { computed, ref } from "vue";
import { useData, withBase } from "vitepress";

type Item = { text: string; link: string };
type Shelf = { id: string; text: string; items: Item[] };

const { lang, theme } = useData();
const en = computed(() => lang.value.startsWith("en"));
const at = (path: string) => withBase((en.value ? "/en" : "") + path);
const t = (zh: string, english: string) => (en.value ? english : zh);
const shelves = computed(() => (theme.value.sidebar as Shelf[]).slice(1));
const shelf = (id: string) => shelves.value.find((s) => s.id === id);
const first = (id: string) => withBase(shelf(id)?.items[0]?.link ?? "/");

const board = ref<HTMLElement>();
function light(e: PointerEvent) {
  for (const card of board.value?.children ?? []) {
    const r = card.getBoundingClientRect();
    (card as HTMLElement).style.setProperty("--x", `${e.clientX - r.left}px`);
    (card as HTMLElement).style.setProperty("--y", `${e.clientY - r.top}px`);
  }
}

const on = ref(true);
const level = ref(62);
const seg = ref(1);
const tab = ref(0);
const gone = ref(2);
const count = ref(1284);
// 天空、太阳、两层山
const scene = (sky: string, sun: string, far: string, near: string) =>
  `radial-gradient(60% 46% at 24% 118%, ${near} 99%, transparent), radial-gradient(70% 52% at 88% 122%, ${near} 99%, transparent), ` +
  `radial-gradient(52% 60% at 58% 112%, ${far} 99%, transparent), radial-gradient(70% 58% at 4% 108%, ${far} 99%, transparent), ` +
  `radial-gradient(circle 19px at 72% 34%, ${sun} 97%, transparent), ${sky}`;
const looks = [
  scene("linear-gradient(#6fb7e9, #ffe2bd)", "#fff4cf", "#8fa9c4", "#4e7f86"),
  scene("linear-gradient(#3d4aa0, #d59a86)", "#f3e8ea", "#8b4d7d", "#3a2f5c"),
  scene("linear-gradient(#79c4c0, #d6eccb)", "#f4fbf0", "#4d8f69", "#1e5442"),
];
</script>

<template>
  <main class="home">
    <section class="opening">
      <div class="say">
        <h1>{{ t("岱宗盒子的控件库", "The components behind Daizong Box") }}</h1>
        <p>
          {{ t("一套 Compose Multiplatform 控件库，安卓、桌面、网页和 iOS 用同一份代码。按钮、列表、弹窗、图表、周表都有，外观和手感统一。",
            "A Compose Multiplatform component library. One codebase for Android, desktop, web and iOS, with buttons, lists, dialogs, charts and a week view that look and feel alike.") }}
        </p>
        <nav>
          <a class="pill main" :href="at('/guide/getting-started')">{{ t("开始使用", "Get started") }}</a>
          <a class="pill" :href="at('/components/button')">{{ t("看控件", "Browse components") }}</a>
          <a class="pill" :href="at('/guide/design')">{{ t("设计原则", "Design principles") }}</a>
          <a class="pill" href="https://github.com/xjtu-dzhz/compose-dzhz-ui/releases" target="_blank" rel="noreferrer">{{ t("下载展示应用", "Download the demo app") }}</a>
        </nav>
      </div>
      <div class="phone"><Demo id="app" :height="660" finger bare /></div>
    </section>

    <section ref="board" class="board" @pointermove="light">
      <article class="tile w2 h2">
        <h2><a :href="first('controls')">{{ shelf("controls")?.text }}</a></h2>
        <div class="try stack">
          <label class="row"><span>{{ t("跟随系统", "Follow system") }}</span><input v-model="on" type="checkbox" class="switch" /></label>
          <input v-model="level" type="range" class="slide" :style="{ '--at': `${level}%` }" :aria-label="t('亮度', 'Brightness')" />
          <div class="seg" :style="{ '--n': 3, '--i': seg }">
            <button v-for="(name, i) in [t('日', 'Day'), t('周', 'Week'), t('月', 'Month')]" :key="i" type="button" :aria-pressed="seg === i" @click="seg = i">{{ name }}</button>
          </div>
          <button type="button" class="pill main wide">{{ t("保存", "Save") }}</button>
        </div>
      </article>

      <article class="tile w2 picture" :style="{ background: looks[tab] }">
        <h2><a :href="first('glass')">{{ shelf("glass")?.text }}</a></h2>
        <div class="dock" :style="{ '--n': 3, '--i': tab }">
          <button v-for="(name, i) in [t('行程', 'Trips'), t('照片', 'Photos'), t('我的', 'Me')]" :key="i" type="button" :aria-pressed="tab === i" @click="tab = i">{{ name }}</button>
        </div>
      </article>

      <article class="tile">
        <h2><a :href="first('motion')">{{ shelf("motion")?.text }}</a></h2>
        <button type="button" class="roll" :aria-label="t('换一个数', 'Change the number')" @click="count = 1000 + Math.floor(Math.random() * 8999)">
          <span v-for="(d, i) in String(count)" :key="i" class="digit"><i :style="{ translate: `0 ${-10 * Number(d)}%` }">0<br />1<br />2<br />3<br />4<br />5<br />6<br />7<br />8<br />9</i></span>
        </button>
      </article>

      <article class="tile">
        <h2><a :href="first('page')">{{ shelf("page")?.text }}</a></h2>
        <div class="pages" aria-hidden="true"><i /><i /></div>
      </article>

      <article class="tile w2">
        <h2><a :href="first('feedback')">{{ shelf("feedback")?.text }}</a></h2>
        <div class="toast">
          <svg viewBox="0 0 200 48" preserveAspectRatio="none" aria-hidden="true"><rect :key="gone" x="1.5" y="1.5" width="197" height="45" rx="22.5" pathLength="100" /></svg>
          <span>{{ t(`已删除 ${gone} 项`, `${gone} deleted`) }}</span>
          <button type="button" @click="gone++">{{ t("再删一项", "Delete one") }}</button>
        </div>
      </article>

      <article class="tile w2">
        <h2><a :href="first('fields')">{{ shelf("fields")?.text }}</a></h2>
        <label class="find"><svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10.5" cy="10.5" r="6.5" /><path d="m15.5 15.5 5 5" /></svg><input type="text" :placeholder="t('搜索照片', 'Search photos')" /></label>
      </article>

      <article class="tile">
        <h2><a :href="first('board')">{{ shelf("board")?.text }}</a></h2>
        <div class="mini" aria-hidden="true"><i /><i /><i /><i /></div>
      </article>

      <article class="tile">
        <h2><a :href="first('media')">{{ shelf("media")?.text }}</a></h2>
        <svg class="chart" viewBox="0 0 120 48" preserveAspectRatio="none" aria-hidden="true"><path d="M2 38C14 36 18 20 30 22s14 16 26 12 14-26 26-26 16 18 36 12" /></svg>
      </article>

      <article class="tile w2">
        <h2><a :href="first('lists')">{{ shelf("lists")?.text }}</a></h2>
        <ul class="rows">
          <li><span>{{ t("自动备份", "Auto backup") }}</span><em>{{ t("每天", "Daily") }}</em></li>
          <li><span>{{ t("储存位置", "Storage") }}</span><em>{{ t("本机", "This device") }}</em></li>
        </ul>
      </article>

      <article class="tile w2">
        <h2><a :href="first('overlay')">{{ shelf("overlay")?.text }}</a></h2>
        <details class="pop">
          <summary>{{ t("排序方式", "Sort by") }}</summary>
          <div><b>{{ t("最近修改", "Last modified") }}</b><span>{{ t("名称", "Name") }}</span><span>{{ t("大小", "Size") }}</span></div>
        </details>
      </article>
    </section>

    <section class="shelves">
      <div v-for="s in shelves" :key="s.text">
        <h2>{{ s.text }}</h2>
        <ul><li v-for="item in s.items" :key="item.link"><a :href="withBase(item.link)">{{ item.text }}</a></li></ul>
      </div>
    </section>

    <footer>{{ t("dzhz-ui 是岱宗盒子的控件库，GPL-3.0 开源。", "dzhz-ui is the component library of Daizong Box, open source under GPL-3.0.") }}</footer>
  </main>
</template>
