package ru.vedamirs.exfa.browser;

import io.github.trethore.graphene.api.GrapheneSubscription;
import io.github.trethore.graphene.api.browser.BrowserLoadCompleted;
import io.github.trethore.graphene.api.browser.BrowserLoadFailed;
import io.github.trethore.graphene.api.browser.BrowserLoadListener;
import io.github.trethore.graphene.api.browser.BrowserSession;
import io.github.trethore.graphene.api.runtime.GrapheneRuntimeState;
import io.github.trethore.graphene.fabric.api.surface.BrowserView;
import io.github.trethore.graphene.fabric.api.widget.GrapheneWebViewWidget;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BrowserManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("exfa");

    private final BrowserNavigation navigation;
    private final Consumer<String> loadError;
    private final Runnable loadSucceeded;
    private GrapheneWebViewWidget widget;
    @SuppressWarnings("unused") // keep subscription rooted so Graphene does not drop the listener
    private GrapheneSubscription loadSubscription;
    private String startupError;

    public BrowserManager(Consumer<String> externalOffer, Consumer<String> loadError, Runnable loadSucceeded) {
        this.navigation = new BrowserNavigation(externalOffer);
        this.loadError = loadError;
        this.loadSucceeded = loadSucceeded;
    }

    public GrapheneWebViewWidget widget() {
        return widget;
    }

    public String startupError() {
        return startupError;
    }

    public GrapheneWebViewWidget ensure(Screen screen, int x, int y, int width, int height, String url) {
        if (widget != null) {
            widget.setPosition(x, y);
            widget.setSize(Math.max(1, width), Math.max(1, height));
            return widget;
        }
        if (width < 1 || height < 1) {
            return null;
        }
        if (ru.vedamirs.exfa.ExfaClient.graphene().runtime().state() != GrapheneRuntimeState.RUNNING) {
            return null;
        }
        try {
            BrowserView view = BrowserView.builder(ru.vedamirs.exfa.ExfaClient.graphene())
                    .url(url)
                    .options(navigation.options())
                    .resolution(width, height)
                    .build();
            widget = new GrapheneWebViewWidget(screen, x, y, width, height, Component.empty(), view);
            startupError = null;
            subscribe(widget.view().browser());
            return widget;
        } catch (RuntimeException exception) {
            startupError = exception.getMessage();
            LOGGER.warn("Failed to open the EXFA browser", exception);
            return null;
        }
    }

    public void navigate(String url) {
        if (widget != null) {
            widget.navigate(url);
        }
    }

    public void back() {
        if (widget != null && widget.canGoBack()) {
            widget.goBack();
        }
    }

    public void forward() {
        if (widget != null && widget.canGoForward()) {
            widget.goForward();
        }
    }

    public void reload() {
        if (widget != null) {
            widget.reload();
        }
    }

    public boolean canGoBack() {
        return widget != null && widget.canGoBack();
    }

    public boolean canGoForward() {
        return widget != null && widget.canGoForward();
    }

    public boolean loading() {
        return widget != null && widget.view().browser().isLoading();
    }

    public String currentUrl(String fallback) {
        if (widget == null) {
            return fallback;
        }
        String current = widget.currentUrl();
        if (current == null || current.isBlank() || SitePolicy.isTransientBrowserUrl(current)) {
            return fallback;
        }
        return current;
    }

    private void subscribe(BrowserSession session) {
        loadSubscription = session.onLoad(new BrowserLoadListener() {
            @Override
            public void onLoadCompleted(BrowserLoadCompleted event) {
                if (event.mainFrame()) {
                    Minecraft.getInstance().execute(loadSucceeded);
                }
            }

            @Override
            public void onLoadFailed(BrowserLoadFailed event) {
                if (!event.mainFrame()) {
                    return;
                }
                String message = event.message();
                LOGGER.warn("Failed to load {}: {}", event.url(), message);
                Minecraft.getInstance().execute(() -> loadError.accept(message == null ? "" : message));
            }
        });
    }

}
