<template>
  <div class="">
    <!-- 分页按钮 -->
    <button type="button"
      class="page hand-style no-select"
      v-if="pageNo < pages"
      @click="$emit('changePage', pageNo + 1 )"
    >
      加载更多
    </button>
    <div class="tips" v-else>
      <div class="divider"></div>
      <div class="content">没有更多了</div>
      <div class="divider"></div>
    </div>
  </div>
</template>
   
<script setup name='page'>

const props = defineProps({
  pageNo: {
    type: Number,
    default: 0,
  },
  pages: {
    type: Number,
    default: 0,
  },
  changePage: {
    type: Function,
    default: () => {},
  },
});

</script>
   
<style lang='scss' scoped>
.page {
  display: block;
  text-align: center;
  background-color: var(--pagination-background-color);
  width: 120px;
  height: 40px;
  line-height: 30px;
  border-radius: 50px;
  margin: 0 auto;
  margin-top: 20px;
  position: relative;
  white-space: nowrap;
  border: 1px solid var(--pagination-border-color);
  transition: all 0.3s;
  color: var(--theme-color);

  &:hover {
    background-color: var(--pagination-hover-color);
  }

  &:active {
    transform: scale(0.97);
  }
}

.tips {
  margin: 26px 0;
  text-align: center;
  color: var(--text-color);
  display: flex;
  align-items: center;

  .divider {
    display: inline-block;
    width: 100%;
    background-color: var(--border-line);
    height: 1px;
  }

  .content {
    display: inline-block;
    flex: none;
    padding: 0 16px;
    font-size: 14px;
  }
}
</style>
