const HOST = "com.spattube.host";
const tabs = new Map();
const mediaTypes = new Set(["mp4", "webm", "m3u8", "mpd"]);
let bridge, idle, pending;
let queue = Promise.resolve();
let cornerCache;

function http(url) {
  try {
    const parsed = new URL(url);
    return ["http:", "https:"].includes(parsed.protocol) && !parsed.username && !parsed.password &&
      url.length <= 8192 && !/[\u0000-\u001f\u007f]/.test(url) ? parsed.href : null;
  } catch { return null; }
}

function askHost(message) {
  const call = queue.then(() => new Promise(resolve => {
    clearTimeout(idle);
    try {
      if (!bridge) {
        bridge = chrome.runtime.connectNative(HOST);
        const port = bridge;
        port.onMessage.addListener(response => pending?.(response));
        port.onDisconnect.addListener(() => {
          void chrome.runtime.lastError;
          if (bridge === port) {
            bridge = null;
            pending?.({ok:false});
          }
        });
      }
      const port = bridge;
      const deadline = setTimeout(() => { port.disconnect(); bridge = null; pending?.({ok:false}); }, 3000);
      pending = response => {
        clearTimeout(deadline);
        pending = null;
        idle = setTimeout(() => { if (bridge === port) { bridge = null; port.disconnect(); } }, 15000);
        resolve(response);
      };
      port.postMessage(message);
    } catch {
      if (pending) pending({ok:false});
      else resolve({ok:false});
    }
  }));
  queue = call.catch(() => {});
  return call;
}

function remember(tabId, url, contentType = "", partial = false) {
  url = http(url);
  if (tabId < 0 || !url) return;
  const suffix = new URL(url).pathname.split(".").at(-1).toLowerCase();
  const mime = contentType.split(";")[0].trim().toLowerCase();
  const type = mediaTypes.has(suffix) ? suffix : ({
    "video/mp4":"mp4", "video/webm":"webm", "application/vnd.apple.mpegurl":"m3u8",
    "application/x-mpegurl":"m3u8", "application/dash+xml":"mpd"
  })[mime];
  if (!type) return;
  const pageOnly = partial || new URL(url).searchParams.has("range");
  const key = pageOnly ? "page-media" : url;
  const records = tabs.get(tabId) || new Map();
  records.delete(key);
  records.set(key, {url:pageOnly ? null : url, pageOnly, type, at:Date.now()});
  if (records.size > 12) records.delete(records.keys().next().value);
  if (tabs.size >= 120 && !tabs.has(tabId)) tabs.delete(tabs.keys().next().value);
  tabs.set(tabId, records);
}

function capture(request) {
  if (![200, 206].includes(request.statusCode)) return;
  const mime = request.responseHeaders?.find(h => h.name.toLowerCase() === "content-type")?.value;
  remember(request.tabId, request.url, mime, request.statusCode === 206);
}
const watched = ["*://*.youtube.com/*", "*://*.googlevideo.com/*"];
function updateCapture() {
  const event = chrome.webRequest?.onHeadersReceived;
  if (!event || event.hasListener(capture)) return;
  try { event.addListener(capture, {urls:watched, types:["media","xmlhttprequest","other"]}, ["responseHeaders"]); }
  catch { /* Optional permission has not been granted. */ }
}
chrome.permissions.onAdded.addListener(updateCapture);
chrome.permissions.onRemoved.addListener(() => {
  chrome.webRequest?.onHeadersReceived.removeListener(capture);
  tabs.clear();
  updateCapture();
});
updateCapture();

chrome.tabs.onRemoved.addListener(id => tabs.delete(id));
chrome.tabs.onUpdated.addListener((id, change) => { if (change.status === "loading" || change.url) tabs.delete(id); });
chrome.runtime.onInstalled.addListener(() => chrome.contextMenus.create({
  id:"spattube", title:"Spattube ile indir", contexts:["page","link","video"],
}));

chrome.contextMenus.onClicked.addListener(async (info, tab) => {
  const url = http(info.linkUrl) || http(info.srcUrl) || http(info.pageUrl) || http(tab?.url);
  if (!url) return;
  const result = await askHost({url});
  if (tab?.id != null) {
    chrome.action.setBadgeText({text:result?.ok ? "✓" : "!", tabId:tab.id});
    setTimeout(() => chrome.action.setBadgeText({text:"", tabId:tab.id}).catch(() => {}), 2000);
  }
});

chrome.runtime.onMessage.addListener((msg, sender, respond) => {
  if (msg?.type === "media" && sender.tab) {
    remember(sender.tab.id, msg.url);
  } else if (msg?.type === "media-list" && !sender.tab) {
    const records = tabs.get(msg.tabId);
    const cutoff = Date.now() - 60_000;
    if (records) for (const [key, record] of records) if (record.at < cutoff) records.delete(key);
    respond([...(records?.values() || [])].reverse());
  } else if (msg?.type === "settings") {
    if (cornerCache?.until > Date.now()) respond({corner:cornerCache.value, showButton:cornerCache.show});
    else {
      askHost({type:"settings"}).then(result => {
        const value = result?.corner || "top-right";
        const show = result?.showButton !== false;
        cornerCache = {value, show, until:Date.now() + 10_000};
        respond({corner:value, showButton:show});
      });
      return true;
    }
  } else if (msg?.type === "download") {
    const url = http(msg.url);
    if (!url) respond({ok:false});
    else {
      askHost({url}).then(result => respond({ok:!!result?.ok}));
      return true;
    }
  }
});
