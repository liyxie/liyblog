import assert from "node:assert/strict";
import test from "node:test";
import { ElMessage, ElMessageBox } from "element-plus";
import { confirmDelete } from "../src/utils/confirmDelete.js";

test("row deletion uses only the clicked row, even with another row selected", async (t) => {
  t.mock.method(ElMessageBox, "confirm", async () => "confirm");
  assert.deepEqual(await confirmDelete(["selected"], "clicked"), ["clicked"]);
});

test("bulk deletion uses the selection at the time of confirmation", async (t) => {
  const selected = [1, 2];
  t.mock.method(ElMessageBox, "confirm", async () => selected.splice(0, 2, 3));
  assert.deepEqual(await confirmDelete(selected), [1, 2]);
});

test("empty selection and dismissed dialogs never produce delete targets", async (t) => {
  t.mock.method(ElMessage, "warning", () => {});
  const confirm = t.mock.method(ElMessageBox, "confirm", async () => {
    throw "cancel";
  });
  assert.deepEqual(await confirmDelete([]), []);
  assert.equal(confirm.mock.callCount(), 0);
  assert.deepEqual(await confirmDelete([1]), []);
});
