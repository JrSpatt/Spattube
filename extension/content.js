(() => {
  const widget = document.createElement("div");
  widget.id = "spattube-widget";
  widget.dataset.corner = "top-right";
  const download = document.createElement("button");
  download.textContent = "İndir";
  const close = document.createElement("button");
  close.textContent = "×";
  close.setAttribute("aria-label", "Bu videoda gizle");
  widget.append(download, close);
  const row = document.createElement("div");
  row.id = "spattube-placement";
  row.append(widget);
  let enabled = true; // Settings > "Videonun yanında ... düğmesini göster"
  let currentVideo;
  let currentMedia;
  let placementPlayer;
  let placementAnchor;
  let dismissed;
  let scheduled = false;
  function schedule() {
    if (!scheduled) { scheduled = true; requestAnimationFrame(() => { scheduled = false; sync(); }); }
  }
  const observer = new ResizeObserver(schedule);
  function overlaps(a, b) {
    return a.left < b.right && a.right > b.left && a.top < b.bottom && a.bottom > b.top;
  }
  function placement() {
    chrome.runtime.sendMessage({type: "settings"}, response => {
      if (!chrome.runtime.lastError && ["top-left","top-right","bottom-left","bottom-right"].includes(response?.corner))
        { widget.dataset.corner = response.corner; enabled = response.showButton !== false; sync(); }
    });
  }
  function sync() {
    const shorts = location.pathname.startsWith("/shorts/");
    const video = shorts ? location.pathname : location.pathname === "/watch" && new URLSearchParams(location.search).get("v");
    if (currentVideo !== video) {
      currentVideo = video; dismissed = false; placementPlayer = null; currentMedia = null;
      if (video) placement();
    }
    const player = video && document.querySelector(shorts
      ? "ytd-reel-video-renderer[is-active] .html5-video-player" : "#movie_player");
    if (placementPlayer !== player) {
      observer.disconnect();
      placementPlayer = player;
      if (player) observer.observe(player);
    }
    if (!player || dismissed || !enabled || document.fullscreenElement) { row.remove(); return; }
    const top = widget.dataset.corner.startsWith("top");
    const left = widget.dataset.corner.endsWith("left");
    const bounds = player.getBoundingClientRect();
    if (!bounds.width || !bounds.height) { row.remove(); return; }
    row.style.justifyContent = left ? "flex-start" : "flex-end";
    row.classList.toggle("shorts", shorts);
    if (shorts) {
      row.style.paddingLeft = ""; row.style.paddingRight = ""; row.style.marginTop = "";
      if (row.parentNode !== document.body) document.body.append(row);
      const w = row.offsetWidth, h = row.offsetHeight;
      const x = left ? bounds.left : bounds.right - w;
      const y = top ? bounds.top : bounds.bottom - h;
      const sides = [[bounds.left-w-4,y],[bounds.right+4,y]];
      if (!left) sides.reverse();
      const aboveBelow = [[x,bounds.top-h-4],[x,bounds.bottom+4]];
      if (!top) aboveBelow.reverse();
      const spot = [...sides,...aboveBelow].find(([a,b]) => a >= 0 && b >= 0 && a+w <= innerWidth && b+h <= innerHeight);
      if (spot) { row.style.left = spot[0]+"px"; row.style.top = spot[1]+"px"; }
      row.style.visibility = spot ? "visible" : "hidden";
    } else {
      // Reserve a separate row beside the actual player wrapper, never beside the description.
      const anchor = player.closest("#full-bleed-container, #player-wide-container") ||
        player.closest("#primary-inner > #player") || player.closest("#player-container-outer");
      placementAnchor = anchor;
      if (!anchor || player.contains(anchor)) { row.remove(); return; }
      row.style.left = ""; row.style.top = ""; row.style.marginTop = "";
      if (top && anchor.previousElementSibling !== row) anchor.before(row);
      if (!top && anchor.nextElementSibling !== row) anchor.after(row);
      if (top) {
        const masthead = document.querySelector("#masthead-container");
        const mastBottom = masthead ? masthead.getBoundingClientRect().bottom : 0;
        const rowTop = row.getBoundingClientRect().top;
        if (mastBottom > 0 && rowTop < mastBottom) row.style.marginTop = Math.ceil(mastBottom - rowTop) + "px";
      }
      const frame = placementPlayer.getBoundingClientRect();
      const strip = row.getBoundingClientRect();
      row.style.paddingLeft = Math.max(0, frame.left-strip.left)+"px";
      row.style.paddingRight = Math.max(0, strip.right-frame.right)+"px";
      const button = widget.getBoundingClientRect();
      row.style.visibility = overlaps(button, frame) || (top ? button.bottom > frame.top+1 : button.top < frame.bottom-1) ? "hidden" : "visible";
    }
  }
  close.onclick = e => { e.stopPropagation(); dismissed = true; row.remove(); };
  download.onclick = e => {
    e.stopPropagation();
    download.disabled = true;
    chrome.runtime.sendMessage({type: "download", url: location.href}, response => {
      download.title = !chrome.runtime.lastError && response?.ok ? "Gönderildi" : "Bağlantı kurulamadı";
      setTimeout(() => { download.disabled = false; download.removeAttribute("title"); }, 2000);
    });
  };
  new MutationObserver(records => {
    if (records.some(r => r.type === "attributes" ||
        [...r.addedNodes,...r.removedNodes].some(n => n.nodeType === 1 && n !== row &&
          (!placementAnchor?.isConnected || !placementPlayer?.isConnected || !row.isConnected ||
           n.matches?.("ytd-watch-metadata, #below, #movie_player, ytd-playlist-panel-renderer") ||
           n.contains?.(placementAnchor))))) schedule();
  }).observe(document.body, {childList:true, subtree:true, attributes:true, attributeFilter:["is-active","theater","playlist"]});
  document.addEventListener("loadedmetadata", event => {
    const src = event.target instanceof HTMLMediaElement && event.target.currentSrc;
    if (src && src !== currentMedia && /^https?:/.test(src)) {
      currentMedia = src;
      chrome.runtime.sendMessage({type:"media", url:src}, () => { void chrome.runtime.lastError; });
    }
  }, true);
  window.addEventListener("focus", () => { if (currentVideo) placement(); });
  document.addEventListener("visibilitychange", () => { if (!document.hidden && currentVideo) placement(); });
  window.addEventListener("yt-navigate-finish", sync);
  window.addEventListener("resize", sync);
  document.addEventListener("fullscreenchange", sync);
  document.addEventListener("scroll", () => {
    if (!scheduled && row.isConnected && row.classList.contains("shorts")) {
      scheduled = true;
      requestAnimationFrame(() => { scheduled = false; sync(); });
    }
  }, { capture: true, passive: true });
  sync();
})();
