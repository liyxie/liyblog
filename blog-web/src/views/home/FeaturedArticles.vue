<template>
  <section
    ref="featured"
    class="featured"
    aria-label="精选文章"
    @keydown.left="swiper.prev()"
    @keydown.right="swiper.next()"
  >
    <el-carousel
      ref="swiper"
      height="100%"
      arrow="never"
      indicator-position="none"
      :interval="6500"
      :autoplay="!paused && articles.length > 1"
      @change="active = $event"
    >
      <el-carousel-item v-for="(item, index) in articles" :key="item.id" :aria-hidden="active !== index">
        <router-link :to="'/article/' + item.id" :tabindex="index === active ? 0 : -1">
          <ArticleCover :id="item.id" :src="item.avatar" :eager="index === 0" />
          <div class="caption">
            <span
              ><el-icon><StarFilled /></el-icon>精选文章</span
            >
            <h2>{{ item.title }}</h2>
          </div>
        </router-link>
      </el-carousel-item>
    </el-carousel>
    <div v-if="articles.length > 1" class="controls">
      <div class="steps">
        <button
          v-for="(item, index) in articles"
          :key="item.id"
          :aria-label="'第 ' + (index + 1) + ' 篇'"
          :aria-current="index === active"
          @click="swiper.setActiveItem(index)"
        ></button>
      </div>
      <button :aria-label="paused ? '播放轮播' : '暂停轮播'" @click="paused = !paused">
        <el-icon><VideoPlay v-if="paused" /><VideoPause v-else /></el-icon>
      </button>
      <button aria-label="上一篇" @click="swiper.prev()">
        <el-icon><ArrowLeft /></el-icon>
      </button>
      <button aria-label="下一篇" @click="swiper.next()">
        <el-icon><ArrowRight /></el-icon>
      </button>
    </div>
  </section>
</template>

<script setup>
import { usePreferredReducedMotion, useSwipe } from "@vueuse/core";
import ArticleCover from "@/components/ArticleCover.vue";
defineProps({ articles: Array });
const featured = ref();
const swiper = ref();
useSwipe(featured, {
  threshold: 50,
  onSwipeEnd(_, direction) {
    if (direction === "left") swiper.value.next();
    if (direction === "right") swiper.value.prev();
  },
});
const active = ref(0);
const motion = usePreferredReducedMotion();
const paused = ref(motion.value === "reduce");
watch(motion, (value) => {
  if (value === "reduce") paused.value = true;
});
</script>

<style scoped>
.featured {
  touch-action: pan-y pinch-zoom;
  position: relative;
  height: clamp(268px, 23vw, 336px);
  border-radius: var(--radius);
  overflow: hidden;
}
.el-carousel,
.cover {
  height: 100%;
}
a {
  display: block;
  height: 100%;
  color: white;
  outline-offset: -4px;
}
.caption {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  justify-content: end;
  align-items: start;
  padding: 0 5% 68px;
  background: linear-gradient(180deg, transparent 12%, rgba(4, 13, 28, 0.2) 35%, rgba(4, 13, 28, 0.88));
}
span {
  display: flex;
  gap: 6px;
  align-items: center;
  font-size: 14px;
  text-shadow: 0 1px 5px #001b38;
}
h2 {
  margin-top: 9px;
  font-size: clamp(23px, 2.2vw, 32px);
  line-height: 1.36;
  text-wrap: balance;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  overflow-wrap: anywhere;
}
.controls,
.steps,
button {
  display: flex;
  align-items: center;
}
.controls {
  position: absolute;
  bottom: 18px;
  inset-inline: 5%;
  z-index: 4;
  gap: 8px;
}
button {
  border: 0;
  color: white;
  background: #ffffff24;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  font-size: 17px;
  justify-content: center;
}
button:hover {
  background: #ffffff55;
}
.steps {
  margin-right: auto;
  flex: 1;
  max-width: 52%;
}
.steps button {
  max-width: 24px;
  background: none;
}
.steps button::after {
  content: "";
  height: 4px;
  border-radius: 4px;
  width: 78%;
  background: #ffffff73;
}
.steps [aria-current="true"] {
  width: 54px;
  max-width: 42px;
}
.steps [aria-current="true"]::after {
  background: white;
}
@media (max-width: 640px) {
  .featured {
    height: 224px;
  }
  .caption {
    padding-bottom: 60px;
  }
  h2 {
    font-size: 21px;
  }
  .controls {
    bottom: 12px;
  }
}
</style>
