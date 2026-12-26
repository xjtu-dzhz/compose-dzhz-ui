<script setup lang="ts">
// 换明暗时从开关那一点漫开，和库里的 ThemeReveal 同一个意思；浏览器不支持或系统要求减少动画时直接换。
import DefaultTheme from "vitepress/theme";
import { nextTick, provide } from "vue";
import { useData } from "vitepress";

const { isDark } = useData();

provide("toggle-appearance", async (event: MouseEvent) => {
  const still = matchMedia("(prefers-reduced-motion: reduce)").matches;
  if (!document.startViewTransition || still) {
    isDark.value = !isDark.value;
    return;
  }
  const { clientX: x, clientY: y } = event;
  const far = Math.hypot(Math.max(x, innerWidth - x), Math.max(y, innerHeight - y));
  await document.startViewTransition(async () => {
    isDark.value = !isDark.value;
    await nextTick();
  }).ready;
  document.documentElement.animate(
    { clipPath: [`circle(0 at ${x}px ${y}px)`, `circle(${far}px at ${x}px ${y}px)`] },
    { duration: 520, easing: "cubic-bezier(0.3, 0, 0.2, 1)", pseudoElement: "::view-transition-new(root)" },
  );
});
</script>

<template>
  <DefaultTheme.Layout />
</template>
