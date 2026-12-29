// 文件地址工具：演示素材与上传文件统一走 /uploads 前缀
export function fileUrl(path) {
  if (!path) return ''
  if (/^(https?:)?\/\//.test(path) || path.startsWith('data:') || path.startsWith('blob:')) {
    return path
  }
  return path.startsWith('/') ? path : '/' + path
}

// 默认头像
export const DEFAULT_AVATAR = '/uploads/demo/avatar1.svg'
