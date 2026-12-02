<template>
    <template v-for="item in items" :key="item.id">
        <template v-if="item.type === 2">
            <el-sub-menu :index="'tool:' + item.id">
                <template #title>
                    <el-icon>
                        <Coin />
                    </el-icon>
                    <span>{{ item.name }}</span>
                </template>
                <menu-list :items="item.childToolList"></menu-list>
            </el-sub-menu>
        </template>

        <template v-else>

            <el-menu-item :index="'tool:' + item.id" @click="openTool(item.url)">
                <el-tooltip effect="dark" :content="item.describe" placement="top-start">
                    <span>
                        {{ item.name }}
                    </span>
                </el-tooltip>
            </el-menu-item>
        </template>

    </template>
</template>

<script setup name="MenuList">

defineProps({ items: { type: Array, default: () => [] } });

function openTool(value) {
    if (!value) return;
    let url;
    try { url = new URL(value, window.location.origin); } catch { return; }
    if (url.protocol === "https:" || url.protocol === "http:") {
        window.open(url.href, "_blank", "noopener,noreferrer");
    }
}
</script>

<style lang="scss" scoped>
.menu-class {
    border-radius: 4px;
    max-height: 85%;
    background-color: var(--background-color);
    overflow: auto;
    box-shadow: var(--el-box-shadow-light);
    border-right: rgba(0, 0, 0, 0.3);

    ::v-deep(.el-sub-menu__title) {
        color: var(--text-color);
    }

    ::v-deep(.el-menu-item) {
        color: var(--text-color);
    }

    ::v-deep(.el-menu) {
        background-color: var(--background-color);
    }


}
</style>
