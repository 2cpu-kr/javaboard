"use strict";

// Fills the AdSense units drawn by fragments/banner: loads Google's ad script once (pages that may show ads allow
// it in their Content-Security-Policy) and asks it to fill each unit. Does nothing on pages without units.
(() => {
    const units = document.querySelectorAll("ins.adsbygoogle[data-ad-client]:not([data-banner-ready])");
    if (!units.length) {
        return;
    }
    if (!document.querySelector("script[data-adsense-loader]")) {
        const loader = document.createElement("script");
        loader.async = true;
        loader.crossOrigin = "anonymous";
        loader.dataset.adsenseLoader = "";
        loader.src = "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js?client="
            + encodeURIComponent(units[0].dataset.adClient);
        document.head.append(loader);
    }
    for (const unit of units) {
        unit.dataset.bannerReady = "";
        (window.adsbygoogle = window.adsbygoogle || []).push({});
    }
})();
