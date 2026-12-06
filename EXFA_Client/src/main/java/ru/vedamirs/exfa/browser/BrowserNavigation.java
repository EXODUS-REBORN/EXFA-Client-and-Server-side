package ru.vedamirs.exfa.browser;

import io.github.trethore.graphene.api.browser.BrowserOptions;
import io.github.trethore.graphene.api.browser.bridge.BrowserBridgePolicy;
import io.github.trethore.graphene.api.browser.menu.BrowserContextMenuPolicy;
import io.github.trethore.graphene.api.browser.navigation.BrowserNavigationPolicy;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

public final class BrowserNavigation implements BrowserNavigationPolicy {
    private final Consumer<String> externalOffer;

    public BrowserNavigation(Consumer<String> externalOffer) {
        this.externalOffer = Objects.requireNonNull(externalOffer, "externalOffer");
    }

    public static BrowserNavigationPolicy backgroundPolicy() {
        return request -> {
            String url = request.targetUrl();
            if (SitePolicy.isTransientBrowserUrl(url) || SitePolicy.isAllowedPage(url)) {
                return Decision.SAME_SESSION;
            }
            return Decision.CANCEL;
        };
    }

    public BrowserOptions options() {
        return BrowserOptions.builder()
                .transparent(false)
                .backgroundColor(0x10141C)
                .javascriptEnabled(true)
                .bridgePolicy(BrowserBridgePolicy.disabled())
                .navigationPolicy(this)
                .contextMenuPolicy(BrowserContextMenuPolicy.standard())
                .build();
    }

    @Override
    public Decision decide(Request request) {
        String url = request.targetUrl();
        if (SitePolicy.isTransientBrowserUrl(url) || SitePolicy.isAllowedPage(url)) {
            return Decision.SAME_SESSION;
        }
        if (SitePolicy.canOfferExternally(url)) {
            String offer = url;
            Minecraft.getInstance().execute(() -> externalOffer.accept(offer));
        }
        return Decision.CONSUMER_MANAGED;
    }
}
