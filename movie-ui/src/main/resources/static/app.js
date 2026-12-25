function dismissBanner(banner) {
  banner.classList.add("banner-hidden");
  setTimeout(() => banner.remove(), 300);
}
