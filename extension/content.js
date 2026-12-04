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
  const row = document.createElement("div");
  row.id = "spattube-placement";
  row.append(widget);
  let enabled = true; // Settings > "Videonun yanında ... düğmesini göster"
  let currentVideo;
  let currentMedia;
  let placementPlayer;
  let placementAnchor;
  let dismissed;
  let shortenedPlayer;
  function clearGutter() {
    if (shortenedPlayer) shortenedPlayer.removeAttribute("data-spattube-gutter");
    shortenedPlayer = null;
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
    const player = video && (placementPlayer?.isConnected && !shorts ? placementPlayer : (shorts ? document.querySelector("ytd-reel-video-renderer[is-active] .html5-video-player") : document.querySelector("#movie_player")));
    placementPlayer = player;
    if (!player || dismissed || !enabled || document.fullscreenElement) { clearGutter(); row.remove(); return; }
    if (shortenedPlayer !== player || !shorts) clearGutter();
    // A sibling row reserves space outside the player in normal and theater layouts.
    const anchor = shorts ? player.closest("ytd-reel-video-renderer") :
      player.closest("#full-bleed-container, #player-container-outer, #player-wide-container") || player.closest("ytd-player");
    if (!anchor || !anchor.parentElement) { row.remove(); return; }
    placementAnchor = anchor;
    const top = widget.dataset.corner.startsWith("top");
    row.style.justifyContent = widget.dataset.corner.endsWith("left") ? "flex-start" : "flex-end";
    if (shorts) {
      // Shorts use a viewport-height reel. Use its outer margin when there is space.
      if (row.parentNode !== document.body) document.body.append(row);
      row.classList.add("shorts");
      const onLeft = widget.dataset.corner.endsWith("left");
      const rect = player.getBoundingClientRect();
      const side = onLeft ? rect.left - row.offsetWidth - 4 : rect.right + 4;
      let x = side;
      let y;
      if (side < 0 || side + row.offsetWidth > innerWidth) {
        shortenedPlayer = player;
        player.setAttribute("data-spattube-gutter", top ? "top" : "bottom");
        const bounds = player.getBoundingClientRect();
        x = onLeft ? bounds.left : bounds.right - row.offsetWidth;
        y = top ? bounds.top - row.offsetHeight : bounds.bottom;
      } else {
        clearGutter();
        const bounds = player.getBoundingClientRect();
        y = top ? bounds.top : bounds.bottom - row.offsetHeight;
      }
      row.style.left = Math.max(0, Math.min(x, innerWidth - row.offsetWidth)) + "px";
      row.style.top = y + "px";
    } else {
      row.classList.remove("shorts");
      row.style.visibility = ""; row.style.left = ""; row.style.top = "";
      if (top && anchor.previousElementSibling !== row) anchor.before(row);
      if (!top && anchor.nextElementSibling !== row) anchor.after(row);
    }
  }
  close.onclick = e => { e.stopPropagation(); dismissed = true; clearGutter(); row.remove(); };
  download.onclick = e => {
    e.stopPropagation();
    download.disabled = true;
    chrome.runtime.sendMessage({type: "download", url: location.href}, response => {
      download.textContent = !chrome.runtime.lastError && response?.ok ? "Gönderildi" : "Bağlantı kurulamadı";
      setTimeout(() => { download.disabled = false; download.textContent = "Spattube ile indir"; }, 2000);
    });
  };
  let scheduled = false;
  new MutationObserver(records => {
    if (!location.pathname.startsWith("/shorts/") && placementPlayer?.isConnected &&
        placementAnchor?.isConnected && (dismissed || row.isConnected || document.fullscreenElement)) return;
    if (!records.some(record => record.type === "attributes" ||
        [...record.addedNodes, ...record.removedNodes].some(node => node.nodeType === 1 && node !== row))) return;
    if (!scheduled) { scheduled = true; requestAnimationFrame(() => { scheduled = false; sync(); }); }
  }).observe(document.body, {childList:true, subtree:true, attributes:true, attributeFilter:["is-active"]});
  document.addEventListener("loadedmetadata", event => {
    const src = event.target instanceof HTMLMediaElement && event.target.currentSrc;
    if (src && src !== currentMedia && /^https?:/.test(src)) {
      currentMedia = src;
      chrome.runtime.sendMessage({type:"media", url:src}, () => { void chrome.runtime.lastError; });
    }
  }, true);
  window.addEventListener("focus", () => { if (widget.isConnected) placement(); });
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
