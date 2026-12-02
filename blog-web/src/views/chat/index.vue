<template>
  <div class="im-main container">
    <div id="im" class="im-warpper" @contextmenu.prevent>
      <el-card class="itemBox">
        <!-- 标题 -->
        <div class="title">{{ title }}</div>
        <el-button v-if="user && disconnected" @click="connect(user.id)">聊天连接已断开，重新连接</el-button>
        <div class="messageBox" id="messageBox" ref="messageContainer">
          <!-- 加载更多 -->
          <div class="more noSelect hand-style" v-show="pageData.pageNo < totalPage">
            <div v-if="isLoding" class="loading">
              <div class="spinner"></div>
            </div>
            <div @click="handleMore" v-else>加载更多</div>
          </div>
          <!-- 消息内容框 -->
          <div class="messageItem" v-for="item in messageList" :key="item.id">
            <!-- 左边消息框 别人发送的消息 -->
            <div :class="item.isWithdraw ? 'withdraw' : 'left'" v-if="user && item.fromUserId != user.id">
              <img class="noSelect" v-lazy="item.fromUserAvatar" :key="item.fromUserAvatar"
                />
              <div class="info">
                <div class="nickname noSelect userInfo">
                  {{ item.fromUserNickname }}
                  <span v-if="item.fromUserId == 1">
                    <el-tooltip effect="dark" content="作者" placement="top">
                      <svg-icon class="tag" name="bozhu"></svg-icon>
                    </el-tooltip>
                  </span>
                  <span v-if="item.ipSource" class="item">
                    <el-icon>
                      <LocationInformation />
                    </el-icon> IP属地:{{
                      splitIpAddress(item.ipSource)
                    }}
                  </span>
                  <span class="item">
                    <el-icon>
                      <Clock />
                    </el-icon> {{ item.createTimeStr }}</span>
                </div>

                <span v-if="!item.isWithdraw" v-safe-html="item.content" class="messageContent"
                  @contextmenu.prevent="openMenu($event, item)">
                </span>
                <span class="noSelect" v-else style="color: var(--text-color)">
                  " {{ item.fromUserNickname }} " 撤回了一条消息
                </span>
              </div>
            </div>
            <!-- 右边消息框 自己发送的消息 -->
            <div :class="item.isWithdraw ? 'withdraw' : 'right'" v-else>
              <div class="info">
                <div>
                  <img class="noSelect" v-lazy="item.fromUserAvatar" :key="item.fromUserAvatar" />
                </div>
                <div class="nickname">
                  <div class="userInfo">
                    <span class="item noSelect"><el-icon>
                        <Clock />
                      </el-icon>
                      {{ item.createTimeStr }}</span>
                    <span v-if="item.ipSource" class="item noSelect"><el-icon>
                        <LocationInformation />
                      </el-icon> IP属地:{{
                        splitIpAddress(item.ipSource)
                      }}
                    </span>
                    <span v-if="item.fromUserId == 1">
                      <el-tooltip effect="dark" content="作者" placement="top">
                        <svg-icon class="tag" name="bozhu"></svg-icon>
                      </el-tooltip>
                    </span>
                    <span class="noSelect">{{ item.fromUserNickname }}</span>
                  </div>

                  <div v-if="!item.isWithdraw" v-safe-html="item.content" class="nowMessageContent"
                    @contextmenu.prevent="openMenu($event, item)"></div>
                  <div style="color: var(--text-color)" v-else class="noSelect">
                    " {{ item.fromUserNickname }} " 撤回了一条消息
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
        <!-- 输入框 -->
        <div class="bottom">
          <!-- 输入选择 如表情、图片等 -->
          <div class="toolbars">
            <div>
              <span class="item hand-style" @click.stop="handleOpen">
                <i class="iconfont icon-biaoqing"></i>
              </span>
              <el-upload class="avatar-uploader" :show-file-list="false" name="filedatas" :action="uploadPictureHost"
                :http-request="uploadSectionFile" multiple>
                <span class="item hand-style">
                  <el-icon>
                    <PictureFilled />
                  </el-icon>
                </span>
              </el-upload>
            </div>
          </div>
          <!-- 表情框 -->
          <div class="emoji-wrapper" v-show="emojiShow">
            <Emoji @chooseEmoji="handleChooseEmoji" />
          </div>
          <!-- 输入内容 -->
          <div id="im-input-box" class="im-input-box" ref="inputRef" @input="updateContent" contenteditable="true"
            @paste="optimizePasteEvent" @keydown="handkeyEnter" data-placeholder="说点什么呢"></div>
          <el-button class="btn" @click="doSend(inputRef.innerHTML, 1)">发送[Enter]</el-button>
        </div>

        <!-- 自定义右键功能 -->
        <ul v-show="visible" :style="{ left: left + 'px', top: top + 'px' }" class="contextmenu">
          <li @click="doClipboard" class="copyBtn">
            <div class="menuitem hand-style">
              <i class="iconfont icon-fuzhi"></i> 复制
            </div>
          </li>
          <li @click="translate">
            <div class="menuitem hand-style">
              <i class="iconfont icon-fanyi"></i>翻译
            </div>
          </li>
          <li @click="handlePrivate" v-if="message && user && message.fromUserId != user.id">
            <div class="menuitem hand-style">
              <el-icon>
                <ChatDotRound />
              </el-icon>私信
            </div>
          </li>
          <li @click="doWithdraw" v-if="message && user && message.fromUserId == user.id">
            <div class="menuitem hand-style">
              <i class="iconfont icon-chehui"></i>撤回
            </div>
          </li>
          <li class="sousuo">
            <div class="menuitem hand-style">
              <el-icon>
                <Search />
              </el-icon>搜一搜
              <el-icon>
                <ArrowRight />
              </el-icon>

              <ul class="sousuomenu">
                <li @click="handleSearch(0)">
                  <div class="menuitem hand-style">百度搜索</div>
                </li>
                <li @click="handleSearch(1)">
                  <div class="menuitem hand-style">Gitee搜索</div>
                </li>
                <li @click="handleSearch(2)">
                  <div class="menuitem hand-style">Github搜索</div>
                </li>
              </ul>
            </div>
          </li>
        </ul>
      </el-card>
      <!-- 房间列表 -->
      <div class="online">
        <ul class="online-item">
          <li class="onlineLi hand-style" :class="{ active: item.receiveId === selectUserOnline?.receiveId }"
            v-for="(item, index) in roomList" :key="item.receiveId || 'group'">
            <div class="room-list-item" @click="selectUserIm(item)">
              <div class="room-list-item">
                <img class="img" :src="item.avatar" alt="" />
                <div class="roomName">
                  {{ item.nickname }}
                </div>
              </div>
              <div class="readNum" v-if="item.readNum">
                <span>{{ item.readNum }}</span>
              </div>
            </div>
            <div class="close" @click="closeRoom(item.id, index)">
              <span><el-icon>
                  <Close />
                </el-icon></span>
            </div>
          </li>
        </ul>
      </div>
    </div>
    <el-dialog :lock-scroll="false" title="粘贴图片" v-model="imgDialogVisible" @closed="clearPastedImage" width="30%" center>
      <div style="width: 100%" id="dialogImg">
        <img v-if="previewUrl" :src="previewUrl" alt="待发送的图片" />
      </div>
      <span class="dialog-footer">
        <el-button size="small" @click="imgDialogVisible = false">取 消</el-button>
        <el-button size="small" type="primary" @click="uploadSectionFile({ file: pastedImage })">发 送</el-button>
      </span>
    </el-dialog>
    <image-preview :img="images"></image-preview>
  </div>
</template>

<script setup name='chat'>
import { upload } from "@/api";
import {
  getSocketTicket,
  getImHistory,
  getUserImHistoryList,
  send,
  withdraw,
  getRoomList,
  addRoom,
  read,
  deleteRoom,
} from "@/api/im";
import Emoji from "@/components/emoji/index.vue";
import imagePreview from "@/components/image-preview/index.vue";
import { useUserStore } from "@/store/moudel/user.js";
import { useSiteStore } from "@/store/moudel/site.js";
import { ElMessageBox } from "element-plus";
import Clipboard from "clipboard";

const { proxy } = getCurrentInstance();
const userStore = useUserStore();
const siteStore = useSiteStore();
const uploadPictureHost = ref(
  import.meta.env.VITE_APP_BASE_API + "/file/upload"
);
const websoketUrl = ref(import.meta.env.VITE_APP_WEBSOCKET_API);
const visible = ref(false);
const imgDialogVisible = ref(false);
const isLoding = ref(false);
const top = ref(0);
const left = ref(0);
const text = ref("");
const messageList = ref([]);
const emojiShow = ref(false);
const user = computed(() => userStore.getUserInfo);
const totalPage = ref(0);
const isBackTop = ref(false);
const message = ref(null);
const pastedImage = ref(null);
const previewUrl = ref("");
const selectIndex = ref(null);
const title = ref("交流群");

const pageData = ref({
  pageNo: 1,
  pageSize: 10,
});
const onlineUserList = ref([]);
const roomList = ref([
  {
    avatar: siteStore.getWebInfo.logo,
    nickname: "交流群",
  },
]);
const selectUserOnline = ref(null);
const atMember = ref("");
const searchUrl = ref([
  "https://www.baidu.com/s?&wd=",
  "https://search.gitee.com/?skin=rec&type=repository&q=",
  "https://github.com/search?q=",
]);
const lastEditRange = ref(null);
const RegEx = ref(/(?<=(img src="))[^"]*?(?=")/gims);
const images = ref({});
const inputRef = ref();
const messageContainer = ref();

onMounted(() => {
  document.addEventListener("click", handleClose);
  inputRef.value.onclick = () => {
    // 获取选定对象
    let selection = window.getSelection();
    // 设置最后光标对象
    if (selection.rangeCount > 0) {
      // 记录光标最后点击可编辑div中所选择的位置
      lastEditRange.value = selection.getRangeAt(0);
    }
  };
});
function updateContent(event) {
  let selection = window.getSelection();
  if (selection.rangeCount > 0) lastEditRange.value = selection.getRangeAt(0);
}
function clearPastedImage() {
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value);
  previewUrl.value = "";
  pastedImage.value = null;
}
function optimizePasteEvent(e) {
  e.preventDefault();
  const image = Array.from(e.clipboardData?.files || []).find(file => file.type.startsWith("image/"));
  if (image) {
    clearPastedImage();
    pastedImage.value = image;
    previewUrl.value = URL.createObjectURL(image);
    imgDialogVisible.value = true;
    return;
  }
  const text = e.clipboardData?.getData("text/plain") || "";
  if (document.queryCommandSupported("insertText")) {
    document.execCommand("insertText", false, text);
  } else {
    const selection = window.getSelection();
    if (!selection.rangeCount) return;
    const range = selection.getRangeAt(0);
    range.deleteContents();
    const node = document.createTextNode(text);
    range.insertNode(node);
    range.setStartAfter(node);
    range.collapse(true);
  }
}
//搜索
function handleSearch(type) {
  let url = searchUrl.value[type] + message.value.content.trim();
  window.open(url, "_blank");
}

//删除房间
function closeRoom(id, index) {
  ElMessageBox.confirm("此操作将把该聊天窗口删除, 是否继续?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  })
    .then(() => {
      if (!id) {
        proxy.$modal.msgWarning("群聊不允许删除");
        return;
      }
      deleteRoom(id).then((res) => {
        if (roomList.value[index]?.receiveId === selectUserOnline.value?.receiveId) selectUserIm(roomList.value[0]);
        roomList.value.splice(index, 1);

        proxy.$modal.msgSuccess("删除成功");
      });
    })
    .catch(() => {
      proxy.$modal.msg("取消");
    });
}

//发送图片
function uploadSectionFile(param) {
  if (!param.file) return;
  if (!user.value) { userStore.setLoginFlag(true); return; }
  const session = connectionVersion;
  const roomId = selectUserOnline.value?.receiveId;
  const formData = new FormData();
  formData.append("multipartFile", param.file);
  upload(formData)
    .then((res) => {
      if (session !== connectionVersion || roomId !== selectUserOnline.value?.receiveId) return;
      //上传之后发送消息
      const image = document.createElement("img");
      image.src = res.data.url;
      image.alt = "";
      image.className = "messageImg";
      const content = image.outerHTML;
      return doSend(content, 2).then(sent => { if (sent) imgDialogVisible.value = false; });
    })
    .catch((err) => { });
}
//截取地址
function splitIpAddress(address) {
  return address.split("|")[1];
}
//选择用户单聊
function selectUserIm(item) {
  if (!user.value || item.receiveId === selectUserOnline.value?.receiveId) return;
  selectUserOnline.value = item.receiveId ? item : null;
  title.value = item.receiveId ? item.nickname : "交流群";
  messageList.value = [];
  totalPage.value = 0;
  pageData.value.pageNo = 1;
  loadHistory(1);
  if (item.receiveId) {
    read(item.receiveId);
    item.readNum = 0;
  }
}
//右击
function openMenu(e, item) {
  var x = e.pageX; //这个应该是相对于整个浏览器页面的x坐标，左上角为坐标原点（0,0）
  var y = e.pageY; //这个应该是相对于整个浏览器页面的y坐标，左上角为坐标原点（0,0）
  top.value = y;
  left.value = x;
  visible.value = true; //显示菜单
  message.value = item;
}

//撤回
function doWithdraw() {
  withdraw({ id: message.value.id });
}
//私信
async function handlePrivate() {
  const userId = message.value.fromUserId;
  const version = connectionVersion;
  let room = roomList.value.find(item => item.receiveId == userId);
  if (!room) {
    const { data } = await addRoom(userId);
    if (version !== connectionVersion) return;
    if (data?.receiveId) {
      room = roomList.value.find(item => item.receiveId == userId);
      if (!room) {
        room = data;
        roomList.value.push(room);
      }
    } else {
      await refreshRooms(version);
      if (version !== connectionVersion) return;
      room = roomList.value.find(item => item.receiveId == userId);
    }
  }
  if (room) selectUserIm(room);
}
//翻译
function translate() {
  window.open(
    "https://fanyi.baidu.com/?aldtype=16047#zh/en/" + message.value.content,
    "_blank"
  );
}
//复制
function doClipboard() {
  const clipboard = new Clipboard(".copyBtn", {
    text: () => message.value.content,
  });
  clipboard.on("success", () => {
    clipboard.destroy();
  });
  clipboard.on("error", () => {
    clipboard.destroy();
  });
}
//关闭菜单
function closeMenu() {
  visible.value = false; //关闭菜单
}
//加载更多消息
function handleMore() {
  if (!isLoding.value) loadHistory(pageData.value.pageNo + 1);
}
let historyVersion = 0;
async function loadHistory(pageNo) {
  const version = ++historyVersion;
  const toUserId = selectUserOnline.value?.receiveId;
  const params = { pageNo, pageSize: pageData.value.pageSize };
  isLoding.value = true;
  try {
    const { data } = toUserId
      ? await getUserImHistoryList({ ...params, fromUserId: user.value.id, toUserId })
      : await getImHistory(params);
    if (version !== historyVersion) return;
    const shown = new Set(messageList.value.map(item => item.id));
    const older = data.records.filter(item => !shown.has(item.id)).reverse();
    isBackTop.value = pageNo > 1;
    messageList.value.unshift(...older);
    pageData.value.pageNo = pageNo;
    totalPage.value = data.pages;
  } catch {
    if (version === historyVersion) proxy.$modal.msgWarning("聊天记录加载失败");
  } finally {
    if (version === historyVersion) isLoding.value = false;
  }
}
//Enter事件
function handkeyEnter(event) {
  // 判断是否按下了Ctrl+Enter键
  if (event.ctrlKey && event.keyCode === 13) {
    // 在光标位置插入换行符
    event.preventDefault();
    const selection = window.getSelection();
    const range = selection.getRangeAt(0);
    const br = document.createElement("br");
    range.insertNode(br);
    range.setStartAfter(br);
    range.collapse(true);
    selection.removeAllRanges();
    selection.addRange(range);
    inputRef.value.innerText += "\n";

    // 阻止默认的换行行为
    return;
  }
  if (event.keyCode == 13) {
    // 阻止默认的换行行为
    event.preventDefault();
    doSend(inputRef.value.innerHTML);
  }
}
//打开表情框
function handleOpen() {
  emojiShow.value = !emojiShow.value;
}
//关闭表情框
function handleClose(e) {
  if (e.target.className == "messageImg") {
    images.value = {
      urls: e.target.currentSrc,
      time: new Date().getTime(),
    };
  }
  if (
    e.target.className != "el-radio-button__orig-radio" &&
    e.target.className != "el-radio-button__inner" &&
    e.target.className != "el-upload__input" &&
    e.target.className != "el-icon-plus avatar-uploader-icon"
  ) {
    emojiShow.value = false;
  }
}
//添加表情
function handleChooseEmoji(value) {
  // 创建一个img标签（表情）
  let img = document.createElement("img");
  img.src = value.url;
  img.width = parseInt(value.width, 10) || 25;
  img.style.verticalAlign = "middle";
  img.style.marginLeft = "2px";
  img.style.marginRight = "2px";

  img.style.maxHeight = value.maxHeight;
  img.style.height = value.width;
  img.style.width = value.width;
  let edit = inputRef.value;
  edit.focus();
  let selection = window.getSelection();
  // 如果存在最后的光标对象
  if (lastEditRange.value) {
    // 选区对象清除所有光标
    selection.removeAllRanges();
    // 并添加最后记录的光标，以还原之前的状态
    selection.addRange(lastEditRange.value);
    // 获取到最后选择的位置
    var range = selection.getRangeAt(0);
    // 在此位置插入表情图
    range.insertNode(img);
    // false，表示将Range对象所代表的区域的起点移动到终点处
    range.collapse(false);

    // 记录最后的位置
    lastEditRange.value = selection.getRangeAt(0);
  } else {
    // 将表情添加到可编辑的div中，作为可编辑div的子节点
    edit.appendChild(img);
    // 使用选取对象，选取可编辑div中的所有子节点
    selection.selectAllChildren(edit);
    // 合并到最后面，即实现了添加一个表情后，把光标移到最后面
    selection.collapseToEnd();
    return;
  }
}
//发送消息
async function doSend(content, type = 1) {
  if (typeof WebSocket == "undefined") {
    console.log("您的浏览器不支持WebSocket");
    return;
  }
  if (!user.value) {
    proxy.$modal.msgWarning("请先登录");
    userStore.setLoginFlag(true);
    return;
  }
  const reg = /^\s*$/;
  if (reg.test(content)) {
    console.log("输入值不能为空");
    return;
  }

  let message = {
    code: 2,
    fromUserId: user.value.id,
    content: content,
    fromUserAvatar: user.value.avatar,
    fromUserNickname: user.value.nickname,
    type: type,
    isRead: 0,
  };

  if (selectUserOnline.value != null) {
    message = {
      code: 1,
      fromUserId: user.value.id,
      fromUserAvatar: user.value.avatar,
      fromUserNickname: user.value.nickname,
      toUserId: selectUserOnline.value.receiveId,
      toUserAvatar: selectUserOnline.value.avatar,
      toUserNickname: selectUserOnline.value.nickname,
      content: content,
      type: type,
      isRead: 0,
    };
  }

  const editor = inputRef.value;
  const draft = editor.innerHTML;
  try { await send(message); } catch { return false; }
  if (type === 1 && editor.innerHTML === draft) editor.replaceChildren();
  return true;
}

let socket;
let connectionVersion = 0;
const disconnected = ref(false);

function closeSocket() {
  connectionVersion++;
  if (!socket) return;
  socket.onopen = socket.onmessage = socket.onerror = socket.onclose = null;
  socket.close();
  socket = null;
}

async function connect(userId) {
  closeSocket();
  const version = connectionVersion;
  disconnected.value = false;
  if (userId == null) return;
  try {
    const { data: ticket } = await getSocketTicket();
    if (version !== connectionVersion || user.value?.id !== userId) return;
    const url = new URL(websoketUrl.value);
    url.searchParams.set("ticket", ticket);
    socket = new WebSocket(url);
    socket.onmessage = receiveMessage;
    socket.onopen = () => {
      loadHistory(1);
      refreshRooms(version);
    };
    socket.onclose = socket.onerror = () => { disconnected.value = true; };
  } catch {
    if (version === connectionVersion) disconnected.value = true;
  }
}

async function refreshRooms(version) {
  try {
    const { data } = await getRoomList();
    if (version === connectionVersion) roomList.value = [roomList.value[0], ...data];
  } catch {
    if (version === connectionVersion) proxy.$modal.msgWarning("聊天房间加载失败");
  }
}

function receiveMessage(event) {
  let data;
  try { data = JSON.parse(event.data); } catch { return; }
  if (!data || data.id == null) return;
  const peer = selectUserOnline.value?.receiveId;
  if (data.code == 1) {
    if (peer == null || (peer != data.fromUserId && peer != data.toUserId)) {
      const room = roomList.value.find(item => item.receiveId == data.fromUserId);
      if (room && !Number(data.isWithdraw)) room.readNum = Number(room.readNum || 0) + 1;
      return;
    }
  } else if (data.code != 2 || peer != null) return;
  const existing = messageList.value.find(item => item.id == data.id);
  if (Number(data.isWithdraw)) {
    if (existing) Object.assign(existing, { content: data.content, isWithdraw: 1 });
  } else if (!existing) {
    messageList.value.push(data);
  }
}

watch(() => user.value?.id, id => {
  historyVersion++;
  message.value = null;
  visible.value = false;
  messageList.value = [];
  roomList.value = [{ avatar: siteStore.getWebInfo.logo, nickname: "交流群" }];
  title.value = "交流群";
  selectUserOnline.value = null;
  totalPage.value = 0;
  pageData.value.pageNo = 1;
  isLoding.value = false;
  connect(id);
}, { immediate: true });

onBeforeUnmount(() => {
  historyVersion++;
  closeSocket();
  clearPastedImage();
  document.removeEventListener("click", handleClose);
  document.body.removeEventListener("click", closeMenu);
});

watch(visible, (newValue) => {
  if (newValue) {
    document.body.addEventListener("click", closeMenu);
  } else {
    document.body.removeEventListener("click", closeMenu);
  }
});

watch(messageList, () => {
  if (isBackTop.value) {
    if (messageContainer.value) messageContainer.value.scrollTop = 0;
    isBackTop.value = false;
  } else {
    nextTick(() => {
      if (messageContainer.value) messageContainer.value.scrollTop = messageContainer.value.scrollHeight;
    });
  }
}, { deep: true });

</script>



<style lang="scss" scoped>
.loading {
  /* 加载中的样式 */
  position: relative;
  margin: 0 auto;
  margin-top: 20px;
}

::v-deep(#dialogImg) {
  img {
    width: 100%;
    height: 200px;
  }
}

.spinner {
  /* 转圈圈的样式 */
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 30px;
  height: 30px;
  border: 4px solid #ccc;
  border-top-color: var(--theme-color);
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  0% {
    transform: translate(-50%, -50%) rotate(0deg);
  }

  100% {
    transform: translate(-50%, -50%) rotate(360deg);
  }
}

.im-main {
  @media screen and (max-width: 1118px) {
    .im-warpper {
      width: 100%;
    }
  }

  @media screen and (min-width: 1119px) {
    .im-warpper {
      width: 60%;
    }
  }

  .im-warpper {
    color: var(--text-color1);
    display: flex;
    border: 2px solid var(--border-line);
    height: 100%;
    margin-top: 80px;
    background-color: #272a37;
    padding: 10px;
    border-radius: 10px;

    .noSelect {
      user-select: none;
    }

    .online {
      width: 250px;
      background-color: #323644;
      padding: 10px;
      color: #fff;

      .onlineCount {
        padding: 10px;
      }

      .online-item {
        list-style: none;

        .onlineLi {
          padding: 5px;
          line-height: 30px;
          border-radius: 5px;
          margin-top: 10px;
          position: relative;

          &:hover {
            background-color: #ccc;

            .close {
              display: block;
            }
          }

          .room-list-item {
            display: flex;
            align-items: center;

            .roomName {
              margin-left: 10px;
            }
          }

          .readNum {
            margin-left: 10px;
            display: inline-block;
            background-color: #e63131;
            border-radius: 50%;
            width: 25px;
            height: 25px;
            position: relative;

            span {
              position: absolute;
              left: -3px;
              top: -3px;
            }
          }

          .close {
            background-color: #fff;
            color: #000;
            width: 20px;
            height: 20px;
            border-radius: 50%;
            position: absolute;
            top: -15px;
            right: -5px;
            display: none;

            span {
              position: absolute;
              top: -5px;
              left: -8px;
            }
          }
        }

        .active {
          background-color: #ccc;
        }

        img {
          width: 30px;
          height: 30px;
          border-radius: 50%;
          vertical-align: middle;
        }

        span {
          line-height: 30px;
          margin-left: 10px;
        }
      }
    }

    .itemBox {
      background-color: #323644;
      width: 100%;
      box-shadow: none;
      margin-right: 10px;

      .title {
        text-align: center;
        height: 50px;
        line-height: 50px;
        font-size: 18px;
        color: var(--theme-color);
        border-bottom: 1px solid #666;
      }

      .messageBox,
      .emoji-wrapper {
        &::-webkit-scrollbar {
          width: 5px;
        }

        &::-webkit-scrollbar-thumb {
          background-color: #666;
          border-radius: 5px;
        }

        &::-webkit-scrollbar-track {
          background-color: #323644;
        }
      }

      .messageBox {
        height: 500px;
        overflow: auto;
        color: var(--text-color);

        .more {
          text-align: center;
          margin-top: 10px;
          color: rgba(185, 183, 183, 0.898);
        }

        .messageItem {
          margin-top: 20px;
          margin-bottom: 20px;

          .tag {
            width: 15px;
            height: 15px;
            vertical-align: -3px;
            margin: 0 5px;
          }

          .withdraw {
            text-align: center;

            .tag,
            img,
            .userInfo {
              display: none;
            }
          }

          .left {
            padding: 5px 10px;
            display: flex;

            .info {
              margin-left: 5px;

              .nickname {
                font-size: 0.8rem;
                display: block;
                margin-bottom: 3px;

                .item {
                  margin-left: 10px;
                  font-size: 12px;
                }
              }
            }
          }

          img {
            width: 45px;
            height: 45px;
            border-radius: 50%;
          }

          .messageContent,
          .nowMessageContent {
            display: inline-block;
            color: #555;
            border-radius: 3px;
            margin-top: 5px;
            max-width: 400px;
            padding: 8px;
            white-space: pre-wrap;
            user-select: auto;
            text-align: left;

            :deep(img) {
              max-width: 50px;
              max-height: 50px;
              vertical-align: middle;
            }
            :deep(img.messageImg) {
              width: 150px;
              max-width: 100%;
              max-height: 150px;
              object-fit: contain;
            }
            ::v-deep(a) {
              text-decoration: none;
            }
          }

          .messageContent {
            background-color: var(--im-box-backgroudColor);
            border-radius: 2px 18px 18px;
          }

          .right {
            margin: 2px;
            padding: 5px 10px;
            position: relative;
            display: flex;
            flex-direction: row-reverse;

            .info {
              float: right;
              display: flex;
              flex-direction: row-reverse;
              color: var(--text-color);

              .nickname {
                display: inline-block;
                text-align: right;
                margin-bottom: 3px;
                width: 100%;

                .userInfo {
                  font-size: 0.8rem;
                }

                .item {
                  margin-right: 10px;
                  font-size: 12px;
                }
              }
            }

            .nowMessageContent {
              background-color: var(--im-user-box-backgroudColor);
              border-radius: 18px 2px 18px 18px;
            }

            img {
              float: right;
              margin-left: 5px;
            }
          }
        }
      }

      .bottom {
        border-top: 1px solid #999;
        margin-top: 20px;
        position: relative;

        .toolbars {
          padding: 10px;

          .item {
            margin-left: 10px;
            padding: 5px;
            border-radius: 5px;

            &:hover {
              background-color: rgb(92, 89, 89);
            }
          }

          i {
            color: #fff;
            font-size: 1.1rem;
          }

          svg {
            width: 20px;
            height: 20px;
            vertical-align: -3px;
          }

          ::v-deep(.avatar-uploader) {
            display: inline-block;
          }
        }

        .emoji-wrapper {
          position: absolute;
          top: -210px;
          left: 10px;
        }

        .contentBox {
          height: 160px;
          width: 100%;
          padding: 20px;
          border: none;
          outline: none;
          resize: none;
          background-color: #323644;
          color: #fff;
          font-size: 15px;
        }

        .im-input-box {
          border: none;
          outline: none;
          color: #fff;
          padding-left: 10px;
          height: 166px;
          padding-top: 10px;

          ::v-deep(img) {
            height: 100px;
            vertical-align: middle;
          }

          ::v-deep(.at_member) {
            padding: 0;
            font-size: inherit;
            line-height: 1;
            color: var(--theme-color);
            background: transparent;
            border: none;
          }

          &:empty:before {
            content: attr(data-placeholder);
            color: #666;
          }
        }

        .btn {
          position: absolute;
          right: 10px;
          bottom: 10px;
          width: auto;
          height: 40px;
          border-radius: 10px;
          text-align: center;
          line-height: 40px;
          padding: 0 5px;
          background-image: linear-gradient(to left, #c3cb80, #4db66d, #26a6a0);
        }
      }

      .contextmenu {
        margin: 0;
        background: #424656;
        z-index: 3000;
        position: fixed; //关键样式设置固定定位
        list-style-type: none;
        font-weight: 400;
        color: #333;
        box-shadow: 2px 2px 3px 0 rgba(0, 0, 0, 0.3);
        border-radius: 5px;

        li {
          margin: 0;
          padding: 5px;
          width: 100px;
          color: #fff;
          position: relative;

          .menuitem {
            padding: 5px;
            font-size: 0.8rem;
            border-radius: 5px;

            i {
              margin-right: 3px;
            }

            &:hover {
              background: #ddaec8;
            }
          }

          .sousuomenu {
            list-style: none;
            position: absolute;
            top: -50px;
            right: -110px;
            background: #424656;
            display: none;
            border-radius: 5px;
          }
        }

        .sousuo:hover {
          .sousuomenu {
            display: block;
          }
        }
      }
    }
  }
}

.el-icon {
  vertical-align: -2px;
}
</style>
