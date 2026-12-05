package com.javaboard.controller.site;

import com.javaboard.config.PageContentSecurityPolicy;
import com.javaboard.service.banner.SiteBanners;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Lets the site pages ({@link SitePage}) run Google's ad script while an AdSense banner is being shown anywhere
 * ({@link PageContentSecurityPolicy#AD_PAGE_POLICY}); otherwise they keep the strict policy.
 */
@ControllerAdvice(annotations = SitePage.class)
public class BannerPageAdvice {

    private final SiteBanners banners;

    public BannerPageAdvice(SiteBanners banners) {
        this.banners = banners;
    }

    @ModelAttribute
    public void allowAds(HttpServletRequest request) {
        if (banners.adSenseShowing()) {
            PageContentSecurityPolicy.allowAds(request);
        }
    }
}
