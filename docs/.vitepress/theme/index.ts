import DefaultTheme from "vitepress/theme";
import type { App } from "vue";
import Demo from "./Demo.vue";
import Home from "./Home.vue";
import Layout from "./Layout.vue";
import "./style.css";

export default {
  extends: DefaultTheme,
  Layout,
  enhanceApp({ app }: { app: App }) {
    app.component("Demo", Demo);
    app.component("Home", Home);
  },
};
