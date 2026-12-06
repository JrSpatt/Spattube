const page = document.getElementById("page");
const list = document.getElementById("media");
const status = document.getElementById("status");
const capture = document.getElementById("capture");
const permission = {permissions:["webRequest"], origins:["*://*.youtube.com/*", "*://*.googlevideo.com/*"]};

async function send(button, url) {
  button.disabled = true;
  status.textContent = "Gönderiliyor…";
  try {
    const result = await chrome.runtime.sendMessage({type:"download", url});
    status.textContent = result?.ok ? "Windows uygulamasına gönderildi." : "Windows uygulamasına ulaşılamadı.";
  } catch { status.textContent = "Bağlantı kurulamadı."; }
  finally { button.disabled = false; }
}

async function start() {
  const [tab] = await chrome.tabs.query({active:true, currentWindow:true});
  if (!tab?.id || !/^https?:/.test(tab.url || "")) return;
  page.disabled = false;
  page.onclick = () => send(page, tab.url);

  const found = new Set();
  function show(items) {
    for (const item of items) {
      const pageOnly = item.pageOnly || (item.url && /^https?:/.test(item.url) && new URL(item.url).searchParams.has("range"));
      const url = pageOnly ? tab.url : item.url;
      const type = item.type;
      if (!/^https?:/.test(url) || found.has(url)) continue;
      found.add(url);
      const button = document.createElement("button");
      button.textContent = pageOnly ? "Parçalı medya · sayfadan indir" : type.toUpperCase() + " · " + new URL(url).hostname;
      button.onclick = () => send(button, url);
      list.append(button);
    }
  }
  chrome.runtime.sendMessage({type:"media-list", tabId:tab.id}).then(show).catch(() => {});
  chrome.scripting.executeScript({target:{tabId:tab.id}, func:() =>
    [...document.querySelectorAll("video, audio")].flatMap(media => [media.currentSrc || media.src])
      .filter(url => /^https?:/.test(url)).slice(0,12).map(url => ({
        url, type: new URL(url).pathname.match(/\.(mp4|webm|m3u8|mpd)$/i)?.[1] || "Medya"
      }))
  }).then(results => show(results[0]?.result || [])).catch(() => {});
  if (/^(www\.)?youtube\.com$/.test(new URL(tab.url).hostname) && !(await chrome.permissions.contains(permission))) {
    capture.hidden = false;
    capture.onclick = async () => {
      if (await chrome.permissions.request(permission)) {
        capture.hidden = true;
        status.textContent = "Algılama açık. Yeni istekler oynatma sırasında listelenir.";
      }
    };
  }
}
start().catch(() => {});
