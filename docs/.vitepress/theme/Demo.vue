<script setup lang="ts">
// 页面里嵌一个能点能拖的真控件。滚到附近才加载；换明暗时只改 # 后面那段，不重新加载。
// finger：手机上的页面和手势。放进手机框里，按住鼠标左键当成手指。
import { computed, onBeforeUnmount, onMounted, ref, watch } from "vue";
import { useData, withBase } from "vitepress";

const props = withDefaults(defineProps<{ id: string; height?: number; finger?: boolean; bare?: boolean }>(), { height: 360 });
const { isDark, lang } = useData();
const box = ref<HTMLElement>();
const frame = ref<HTMLIFrameElement>();
const src = ref("");
const ready = ref(false);
let watcher: IntersectionObserver | undefined;

const hash = () => (isDark.value ? "#dark" : "#light");
const en = computed(() => lang.value.startsWith("en"));
const address = () => withBase(`/compose/index.html?id=${props.id}&lang=${en.value ? "en" : "zh"}${props.finger ? "&finger" : ""}`) + hash();

function restart() {
  ready.value = false;
  frame.value?.contentWindow?.location.reload();
}

onMounted(() => {
  watcher = new IntersectionObserver(
    ([entry]) => {
      if (!entry.isIntersecting) return;
      src.value = address();
      watcher?.disconnect();
    },
    { rootMargin: "300px" },
  );
  watcher.observe(box.value!);
});
onBeforeUnmount(() => watcher?.disconnect());
watch(isDark, () => {
  const view = frame.value?.contentWindow;
  if (view) view.location.hash = hash();
});
</script>

<template>
  <figure ref="box" class="demo" :class="{ finger, bare, tall: height >= 500 }">
    <div class="screen" :style="{ height: `${height}px` }">
      <iframe v-if="src" ref="frame" :src="src" :title="en ? 'Live demo' : '演示'" :class="{ ready }" @load="ready = true" />
      <span v-if="!ready" class="wait" role="status" :aria-label="en ? 'Loading the demo' : '正在载入演示'" />
    </div>
    <figcaption v-if="!bare">
      <span v-if="finger" class="mouse">{{ en ? "Hold the left mouse button and drag, as you would with a finger" : "按住鼠标左键拖动，就是手指" }}</span>
      <span v-else>{{ en ? "A real component, running live" : "真控件，可以直接操作" }}</span>
      <button type="button" @click="restart">{{ en ? "Restart" : "重来" }}</button>
    </figcaption>
  </figure>
</template>
