package ru.vedamirs.exfa.browser;

import com.google.gson.Gson;
import io.github.trethore.graphene.api.browser.BrowserConsoleMessage;
import io.github.trethore.graphene.api.browser.BrowserLoadListener;
import io.github.trethore.graphene.api.browser.BrowserOptions;
import io.github.trethore.graphene.api.browser.BrowserSession;
import io.github.trethore.graphene.api.browser.bridge.BrowserBridgePolicy;
import io.github.trethore.graphene.api.runtime.GrapheneRuntimeState;
import io.github.trethore.graphene.fabric.api.surface.BrowserView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LoginNoticeMonitor {
    private static final Logger LOGGER = LoggerFactory.getLogger("vedamirs_browser");
    private static final Gson GSON = new Gson();
    private static final String MARKER = "VEDAMIRS_GATE ";
    private static final int PROBE_INTERVAL_TICKS = 40;

    private static final String PROBE_SCRIPT = """
            (() => {
              const report = (payload) => console.info('VEDAMIRS_GATE ' + JSON.stringify(payload));
              const labelOf = (el) => (el.innerText || el.value || '').replace(/\\s+/g, ' ').trim();
              const docs = [document];
              document.querySelectorAll('iframe').forEach((frame) => {
                try { if (frame.contentDocument) docs.push(frame.contentDocument); } catch (e) {}
              });
              const login = docs.some((doc) => doc.body && (doc.body.classList.contains('login-body') || doc.querySelector('form.login-card')));
              if (login) {
                report({ auth: false, items: [] });
                return;
              }
              const shown = (el) => {
                if (!el || el.hidden || el.getAttribute('aria-hidden') === 'true') return false;
                const view = el.ownerDocument.defaultView;
                const style = view ? view.getComputedStyle(el) : null;
                if (style && (style.display === 'none' || style.visibility === 'hidden')) return false;
                const rect = el.getBoundingClientRect();
                return rect.width > 2 && rect.height > 2;
              };
              const items = [];
              const seen = new Set();
              docs.forEach((doc) => {
                doc.querySelectorAll('button, a, input[type=submit], [role=button], .btn, [class*=btn]').forEach((button) => {
                  if (!shown(button) || !/^пустить$/i.test(labelOf(button))) return;
                  let node = button;
                  for (let depth = 0; depth < 8 && node; depth += 1) {
                    const text = node.innerText || '';
                    if (shown(node) && /Подтверждение входа/.test(text) && /IP/.test(text)) {
                      const name = (text.match(/Игрок\\s+(.+?)\\s+жд[её]т/) || [])[1] || '';
                      const ip = (text.match(/IP\\s+([0-9A-Fa-f:.]+)/) || [])[1] || '';
                      const until = (text.match(/до\\s+(\\S+)/) || [])[1] || '';
                      const id = name + '|' + ip + '|' + until;
                      if (!seen.has(id)) {
                        seen.add(id);
                        items.push({ name, ip, until });
                      }
                      return;
                    }
                    node = node.parentElement;
                  }
                });
              });
              report({ auth: true, items });
            })();
            """;

    private static BrowserView view;
    private static boolean loaded;
    private static int ticksUntilProbe = 20;
    private static int startCooldown;
    private static List<LoginNotice> notices = List.of();
    private static final Map<String, Boolean> answered = new HashMap<>();
    private static String problem = "";

    private LoginNoticeMonitor() {
    }

    public static List<LoginNotice> notices() {
        return notices;
    }

    public static String problem() {
        return problem;
    }

    public static void tick(Minecraft minecraft) {
        if (view == null) {
            if (startCooldown > 0) {
                startCooldown--;
                return;
            }
            start(minecraft);
            return;
        }
        if (!loaded) {
            return;
        }
        if (ticksUntilProbe > 0) {
            ticksUntilProbe--;
            return;
        }
        probe();
    }

    public static void start(Minecraft minecraft) {
        if (view != null) {
            return;
        }
        if (ru.vedamirs.exfa.ExfaClient.graphene().runtime().state() != GrapheneRuntimeState.RUNNING) {
            return;
        }
        try {
            BrowserOptions options = BrowserOptions.builder()
                    .maximumFrameRate(1)
                    .transparent(false)
                    .backgroundColor(0x10141C)
                    .javascriptEnabled(true)
                    .bridgePolicy(BrowserBridgePolicy.disabled())
                    .navigationPolicy(BrowserNavigation.backgroundPolicy())
                    .build();
            view = BrowserView.builder(ru.vedamirs.exfa.ExfaClient.graphene())
                    .url(SiteAddress.home())
                    .options(options)
                    .resolution(1100, 700)
                    .build();
            BrowserSession session = view.browser();
            session.onConsoleMessage(LoginNoticeMonitor::onConsole);
            session.onLoad(new BrowserLoadListener() {
                @Override
                public void onLoadCompleted(io.github.trethore.graphene.api.browser.BrowserLoadCompleted event) {
                    if (!event.mainFrame()) {
                        return;
                    }
                    minecraft.execute(() -> {
                        loaded = true;
                        ticksUntilProbe = 10;
                    });
                }
            });
            loaded = false;
            LOGGER.info("Vedamirs login watch started");
        } catch (RuntimeException exception) {
            startCooldown = 100;
            LOGGER.warn("Failed to start the Vedamirs login watch", exception);
        }
    }

    public static void activate(LoginNotice notice, LoginAction action) {
        if (view == null || !loaded || notice == null || action == null) {
            problem = "Панель ещё не готова";
            return;
        }
        String script = """
                (() => {
                  const want = '%s';
                  const player = '%s';
                  const labelOf = (el) => (el.innerText || el.value || '').replace(/\\s+/g, ' ').trim().toUpperCase();
                  const docs = [document];
                  document.querySelectorAll('iframe').forEach((frame) => {
                    try { if (frame.contentDocument) docs.push(frame.contentDocument); } catch (e) {}
                  });
                  for (const doc of docs) {
                    for (const button of doc.querySelectorAll('button, a, input[type=submit], [role=button], .btn, [class*=btn]')) {
                      const label = labelOf(button);
                      if (label !== want && !label.startsWith(want + ' ')) continue;
                      let node = button;
                      for (let depth = 0; depth < 8 && node; depth += 1) {
                        if (!player || (node.innerText || '').includes(player)) {
                          const form = button.form || button.closest('form');
                          button.click();
                          if (form && button.type === 'submit') {
                            try { form.requestSubmit(button); } catch (e) {}
                          }
                          return;
                        }
                        node = node.parentElement;
                      }
                    }
                  }
                })();
                """.formatted(js(action.siteLabel()), js(notice.name()));
        try {
            view.browser().executeScript(script);
            answered.put(notice.id(), Boolean.FALSE);
            notices = without(notices, notice);
            problem = "";
            ticksUntilProbe = 10;
        } catch (RuntimeException exception) {
            problem = "Не удалось нажать кнопку на сайте";
            LOGGER.warn("Failed to activate a Vedamirs login action", exception);
        }
    }

    private static void probe() {
        try {
            view.browser().executeScript(PROBE_SCRIPT);
            ticksUntilProbe = PROBE_INTERVAL_TICKS;
        } catch (RuntimeException exception) {
            ticksUntilProbe = PROBE_INTERVAL_TICKS;
            LOGGER.debug("Vedamirs login probe failed", exception);
        }
    }

    private static void onConsole(BrowserConsoleMessage message) {
        String text = message.message();
        if (text == null || !text.startsWith(MARKER)) {
            return;
        }
        String json = text.substring(MARKER.length()).trim();
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> applyPayload(json));
    }

    private static void applyPayload(String json) {
        GatePayload payload;
        try {
            payload = GSON.fromJson(json, GatePayload.class);
        } catch (RuntimeException exception) {
            LOGGER.debug("Ignored a bad Vedamirs login payload", exception);
            return;
        }
        if (payload == null || !payload.auth) {
            notices = List.of();
            answered.clear();
            return;
        }
        Set<String> stillVisible = new HashSet<>();
        List<LoginNotice> next = new ArrayList<>();
        if (payload.items != null) {
            for (GateItem item : payload.items) {
                if (item == null) {
                    continue;
                }
                LoginNotice notice = new LoginNotice(item.name, item.ip, item.until);
                stillVisible.add(notice.id());
                Boolean waitingForHide = answered.get(notice.id());
                if (Boolean.FALSE.equals(waitingForHide)) {
                    continue;
                }
                if (Boolean.TRUE.equals(waitingForHide)) {
                    answered.remove(notice.id());
                }
                if (ClientSettings.autoApprove() && ownNick(notice.name())) {
                    activate(notice, LoginAction.ALLOW);
                    continue;
                }
                if (next.stream().noneMatch(notice::sameAs)) {
                    next.add(notice);
                }
            }
        }
        for (String id : new ArrayList<>(answered.keySet())) {
            if (!stillVisible.contains(id) && Boolean.FALSE.equals(answered.get(id))) {
                answered.put(id, Boolean.TRUE);
            }
        }
        notices = List.copyOf(next);
        if (!next.isEmpty()) {
            problem = "";
        }
    }

    private static boolean ownNick(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return false;
        }
        return name.equalsIgnoreCase(minecraft.player.getGameProfile().name());
    }

    private static List<LoginNotice> without(List<LoginNotice> current, LoginNotice notice) {
        List<LoginNotice> next = new ArrayList<>();
        for (LoginNotice item : current) {
            if (!item.sameAs(notice)) {
                next.add(item);
            }
        }
        return List.copyOf(next);
    }

    private static String js(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("'", "\\'").replace("\r", "").replace("\n", " ");
    }

    private static final class GatePayload {
        boolean auth;
        List<GateItem> items;
    }

    private static final class GateItem {
        String name;
        String ip;
        String until;
    }
}
