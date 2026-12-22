const TOKEN_KEY_ADMIN = 'token_admin';
const TOKEN_KEY_USER = 'token_user';

function keyFor(role) {
  return role === 'user' ? TOKEN_KEY_USER : TOKEN_KEY_ADMIN;
}

export function isLoggedIn(role) {
  if (role) return !!localStorage.getItem(keyFor(role));
  return !!localStorage.getItem(TOKEN_KEY_ADMIN) || !!localStorage.getItem(TOKEN_KEY_USER);
}

export function saveToken(token, role = 'admin') {
  localStorage.setItem(keyFor(role), token);
}

export function removeToken(role) {
  if (role) {
    localStorage.removeItem(keyFor(role));
  } else {
    localStorage.removeItem(TOKEN_KEY_ADMIN);
    localStorage.removeItem(TOKEN_KEY_USER);
  }
}

export function getToken(role) {
  if (role) return localStorage.getItem(keyFor(role));
  return localStorage.getItem(TOKEN_KEY_ADMIN) || localStorage.getItem(TOKEN_KEY_USER);
}

export function parseJWT(token) {
  try {
    if (!token || typeof token !== 'string' || token.split('.').length !== 3) {
      return {};
    }

    const base64Url = token.split('.')[1];
    const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');

    const jsonPayload = decodeURIComponent(
      atob(base64)
        .split('')
        .map(function (c) {
          return '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2);
        })
        .join('')
    );

    const payload = JSON.parse(jsonPayload);

    if (payload.exp && payload.exp * 1000 < Date.now()) {
      return {};
    }

    return payload;
  } catch (error) {
    return {};
  }
}

// 后端 LocalDateTime 序列化为无时区字符串（服务器固定 Asia/Shanghai），
// 浏览器 new Date() 会按本地时区解析，跨时区用户有效期判断会偏移。
// 统一按服务器时区 +08:00 解析；已带 offset/Z 的字符串原样解析。
// ponytail: 服务器时区与前端硬编码耦合；升级路径是后端序列化 LocalDateTime 时附带 offset。
export function parseServerTime(value) {
  if (!value) return null
  if (typeof value !== 'string') return new Date(value)
  return new Date(/[zZ]$|[+-]\d{2}:?\d{2}$/.test(value) ? value : `${value}+08:00`)
}

export function formatDateTime(value) {
  if (!value) return ''
  const d = parseServerTime(value)
  if (isNaN(d.getTime())) return value
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

export function maskCardKey(key) {
  if (!key || typeof key !== 'string') return key
  if (key.length <= 6) return key
  return key.substring(0, 3) + '***' + key.substring(key.length - 3)
}
