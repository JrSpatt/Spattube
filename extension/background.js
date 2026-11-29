// Spattube — arka plan: linki Native Messaging ile masaüstü uygulamasına gönderir.
const HOST = "com.spattube.host";

function cleanUrl(u) {
  try {
    const x = new URL(u);
    // Playlist/zaman damgası eklerini at, sadece videoyu al
    if (/(^|\.)youtube\.com$/.test(x.hostname) && x.pathname === "/watch") {
      const v = x.searchParams.get("v");
      if (v) return `https://www.youtube.com/watch?v=${v}`;
    }
    return u;
  } catch {
    return u;
  }
}

function sendToApp(url) {
  return new Promise((resolve) => {
    chrome.runtime.sendNativeMessage(HOST, { url: cleanUrl(url) }, (res) => {
      if (chrome.runtime.lastError) {
        console.warn("Spattube:", chrome.runtime.lastError.message);
        resolve(false);
      } else {
        resolve(!!(res && res.ok));
      }
    });
  });
}

function badge(ok, tabId) {
  chrome.action.setBadgeText({ text: ok ? "✓" : "!", tabId });
  chrome.action.setBadgeBackgroundColor({ color: ok ? "#2e9e4f" : "#d62839", tabId });
  setTimeout(() => chrome.action.setBadgeText({ text: "", tabId }), 2500);
}

chrome.runtime.onInstalled.addListener(() => {
  chrome.contextMenus.create({
    id: "spattube",
    title: "Spattube ile indir",
    contexts: ["page", "link", "video"],
  });
});

chrome.contextMenus.onClicked.addListener(async (info, tab) => {
  const url = info.linkUrl || info.pageUrl || (tab && tab.url);
  if (!url) return;
  const ok = await sendToApp(url);
  if (tab) badge(ok, tab.id);
});

// Araç çubuğu simgesine tıklama
chrome.action.onClicked.addListener(async (tab) => {
  if (!tab.url) return;
  badge(await sendToApp(tab.url), tab.id);
});

// Sayfadaki "İndir" butonundan gelen istek
chrome.runtime.onMessage.addListener((msg, _sender, sendResponse) => {
  if (msg?.type === "settings") {
    chrome.runtime.sendNativeMessage(HOST, { type: "settings" }, result => {
      const failed = chrome.runtime.lastError;
      sendResponse({ corner: failed ? "top-right" : result?.corner });
    });
    return true;
  }
  if (msg && msg.type === "download") {
    sendToApp(msg.url).then((ok) => sendResponse({ ok }));
    return true; // asenkron cevap
  }
});
