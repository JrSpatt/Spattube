(() => {
  const widget = document.createElement("div");
  widget.id = "spattube-widget";
  widget.dataset.corner = "top-right";
  const download = document.createElement("button");
  download.textContent = "Spattube ile indir";
  const close = document.createElement("button");
  close.textContent = "×";
  close.setAttribute("aria-label", "Bu videoda gizle");
  widget.append(download, close);
  let currentVideo;
  let dismissed;
  function placement() {
    chrome.runtime.sendMessage({type: "settings"}, response => {
      if (!chrome.runtime.lastError && ["top-left","top-right","bottom-left","bottom-right"].includes(response?.corner))
        widget.dataset.corner = response.corner;
    });
  }
  function sync() {
    const shorts = location.pathname.startsWith("/shorts/");
    const video = shorts ? location.pathname : location.pathname === "/watch" && new URLSearchParams(location.search).get("v");
    if (currentVideo !== video) { currentVideo = video; dismissed = false; if (video) placement(); }
    const player = video && (shorts ? document.querySelector("ytd-reel-video-renderer[is-active] .html5-video-player") : document.querySelector("#movie_player"));
    if (!player || dismissed) widget.remove();
    else if (widget.parentElement !== player) player.append(widget);
  }
  close.onclick = e => { e.stopPropagation(); dismissed = true; widget.remove(); };
  download.onclick = e => {
    e.stopPropagation();
    download.disabled = true;
    chrome.runtime.sendMessage({type: "download", url: location.href}, response => {
      download.textContent = !chrome.runtime.lastError && response?.ok ? "Gönderildi" : "Bağlantı kurulamadı";
      setTimeout(() => { download.disabled = false; download.textContent = "Spattube ile indir"; }, 2000);
    });
  };
  let scheduled = false;
  new MutationObserver(() => {
    if (!scheduled) { scheduled = true; requestAnimationFrame(() => { scheduled = false; sync(); }); }
  }).observe(document.body, {childList:true, subtree:true, attributes:true, attributeFilter:["is-active"]});
  window.addEventListener("focus", () => { if (widget.isConnected) placement(); });
  window.addEventListener("yt-navigate-finish", sync);
  sync();
})();
