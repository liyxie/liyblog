import { ElMessage, ElMessageBox } from "element-plus";

/**
 * @template {string | number} T
 * @param {readonly T[]} selectedIds
 * @param {T} [rowId]
 * @returns {Promise<T[]>} IDs confirmed by the user, captured before the dialog opens.
 */
export async function confirmDelete(selectedIds, rowId) {
  const targets = rowId === undefined ? [...selectedIds] : [rowId];
  if (targets.length === 0) {
    ElMessage.warning("请勾选删除项");
    return [];
  }

  try {
    await ElMessageBox.confirm(`确认删除这 ${targets.length} 项记录？`, "警告", {
      confirmButtonText: "确定",
      cancelButtonText: "取消",
      type: "warning",
    });
    return targets;
  } catch (action) {
    if (action === "cancel" || action === "close") return [];
    throw action;
  }
}
