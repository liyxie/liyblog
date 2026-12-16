<template>
  <div class="cover" :class="'tone-' + (Number(id) % 3)">
    <img
      v-if="src && failed !== src"
      :src="src"
      :loading="eager ? 'eager' : 'lazy'"
      alt=""
      @error="failed = src"
    />
  </div>
</template>

<script setup>
defineProps({ src: String, id: [Number, String], eager: Boolean });
const failed = ref(null);
</script>

<style scoped>
.cover {
  position: relative;
  overflow: hidden;
  background: #23466a;
}
.cover::before {
  content: "";
  position: absolute;
  inset: 0;
  background: url("@/assets/peaks.svg") center / cover;
}
.tone-1::before {
  filter: hue-rotate(10deg) saturate(0.9);
}
.tone-2::before {
  filter: hue-rotate(-22deg) saturate(0.75);
  transform: scale(1.18);
}
img {
  position: relative;
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.45s;
}
a:hover img {
  transform: scale(1.04);
}
</style>
