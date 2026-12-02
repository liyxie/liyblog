<template>
  <div style="text-align: center">
    <svg style="margin: auto" :width="width" :height="height">
      <a
        class="fontA"
        v-for="(tag, index) in tags"
        :key="`tag-${index}`"
        :style="{ fill: tag.color }"
      >
        <text
          :id="tag.id"
          :x="tag.x"
          :y="tag.y"
          :font-size="16 * (600 / (600 - tag.z))"
          :fill-opacity="(400 + tag.z) / 600"
          @mouseenter="hovered = true"
          @mouseleave="hovered = false"
        >
          {{ tag.text }}
        </text>
      </a>
    </svg>
  </div>
</template>

<script setup>
const props = defineProps({
  data: {
    type: Array,
    default: () => [],
  },
});


const width = ref(330); //svg宽度
const height = ref(305); //svg高度
const RADIUS = ref(150); //球的半径
const speedX = ref(Math.PI / 360 / 1.5); //球一帧绕x轴旋转的角度
const speedY = ref(Math.PI / 360 / 1.5); //球-帧绕y轴旋转的角度
const tags = ref([]);


const active = ref(false);
const hovered = ref(false);
const { pause, resume } = useIntervalFn(() => {
  rotateX(speedX.value);
  rotateY(speedY.value);
}, 17, { immediate: false });
const CX = computed(function () {
  //球心x坐标
  return width.value / 2 - 40;
});
const CY = computed(function () {
  //球心y坐标
  return height.value / 2;
});

// 初始化数据
function initData(items) {
  //初始化标签位置
  let tagsa = [];
  const count = items.length;
  for (let i = 0; i < items.length; i++) {
    let tag = {};
    let k = -1 + (2 * (i + 1) - 1) / count;
    let a = Math.acos(k);
    let b = a * Math.sqrt(count * Math.PI); //计算标签相对于球心的角度
    tag.text = items[i].name;
    tag.x = CX.value + RADIUS.value * Math.sin(a) * Math.cos(b); //根据标签角度求出标签的x,y,z坐标
    tag.y = CY.value + RADIUS.value * Math.sin(a) * Math.sin(b);
    tag.z = RADIUS.value * Math.cos(a);
    tag.id = items[i].id; // 给标签添加id
    tag.color = randomColor();
    tagsa.push(tag);
  }
  tags.value = tagsa; //让vue替我们完成视图更新
}

// 纵向旋转
const rotateX = (angleX) => {
  var cos = Math.cos(angleX);
  var sin = Math.sin(angleX);
  for (let tag of tags.value) {
    var y1 = (tag.y - CY.value) * cos - tag.z * sin + CY.value;
    var z1 = tag.z * cos + (tag.y - CY.value) * sin;
    tag.y = y1;
    tag.z = z1;
  }
};
// 横向旋转
const rotateY = (angleY) => {
  var cos = Math.cos(angleY);
  var sin = Math.sin(angleY);
  for (let tag of tags.value) {
    var x1 = (tag.x - CX.value) * cos - tag.z * sin + CX.value;
    var z1 = tag.z * cos + (tag.x - CX.value) * sin;
    tag.x = x1;
    tag.z = z1;
  }
};
// 随机颜色
function randomColor() {
  return "#" + Math.floor(Math.random() * 0xFFFFFE + 1).toString(16).padStart(6, "0");
}

watch(() => props.data, initData, { immediate: true });
onMounted(() => { active.value = true; });
onActivated(() => { active.value = true; });
onDeactivated(() => {
  active.value = false;
  hovered.value = false;
});
watchEffect(() => {
  if (active.value && !hovered.value && tags.value.length) resume();
  else pause();
});
</script>

<style scoped>
.fontA {
  fill: rgb(90, 188, 250);
  font-weight: bold;
}
.fontA:hover {
  fill: plum;
  cursor: pointer;
}
</style>
