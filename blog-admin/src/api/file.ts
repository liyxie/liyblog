import request from "@/utils/request";

/**
 * 上传文件
 *
 * @param queryParams
 */
export function upload(data: FormData) {
  return request({
    url: "/system/file/upload",
    method: "POST",
    headers: { "Content-Type": "multipart/form-data" },
    data,
  });
}

export function uploadFile(file: File) {
  const data = new FormData();
  data.append("multipartFile", file);
  return upload(data);
}

/**
 * 删除文件
 * @param key
 * @returns
 */
export function delBatchFile(key: string) {
  return request({
    url: "/system/file/delete",
    method: "delete",
    params: {
      key: key,
    },
  });
}
