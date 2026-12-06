package ru.vedamirs.exfa.browser;

import java.net.URI;
import java.util.Locale;

public final class SitePolicy {
    private SitePolicy() {
    }

    public static boolean isAllowedPage(String url) {
        URI uri = parse(url);
        if (uri == null) {
            return false;
        }
        String scheme = uri.getScheme();
        if (scheme == null) {
            return false;
        }
        if (!scheme.equalsIgnoreCase("https") && !scheme.equalsIgnoreCase("http")) {
            return false;
        }
        return isAllowedHost(uri.getHost());
    }

    public static boolean isTransientBrowserUrl(String url) {
        return url != null && (url.equals("about:blank") || url.startsWith("about:blank#") || url.startsWith("about:blank?"));
    }

    public static boolean canOfferExternally(String url) {
        if (isAllowedPage(url)) {
            return false;
        }
        URI uri = parse(url);
        if (uri == null || uri.getScheme() == null) {
            return false;
        }
        String scheme = uri.getScheme();
        return scheme.equalsIgnoreCase("http")
                || scheme.equalsIgnoreCase("https")
                || scheme.equalsIgnoreCase("mailto");
    }

    private static boolean isAllowedHost(String host) {
        if (host == null || host.isBlank()) {
            return false;
        }
        String normalized = host.toLowerCase(Locale.ROOT);
        if (normalized.endsWith(".")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized.equals(SiteAddress.host()) || normalized.endsWith("." + SiteAddress.host());
    }

    private static URI parse(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        try {
            return URI.create(url.trim());
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
