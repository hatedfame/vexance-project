const CATEGORIES = [
  {
    id: "combat",
    label: "Бой",
    modules: [
      ["AimAssist", "Плавно подводит камеру к цели, пока включен", false],
      ["Aura", "Бьет цели рядом и держит ротацию под сервер", false],
      ["AutoClicker", "Бьет по цели, пока зажата ЛКМ", false],
      ["AutoSoup", "Ест суп при низком здоровье", false],
      ["AutoTotem", "Берет тотем во вторую руку", false],
      ["BackTrack", "Бьет по прошлым позициям целей", false],
      ["ElytraTarget", "Держит цель в прицеле на элитрах", false],
      ["HitboxExpand", "Расширяет хитбоксы целей", false],
      ["NeuroAura", "ИИ-ротация под твои криты", false],
      ["Reach", "Дальность атаки и взаимодействия", false],
      ["TriggerBot", "Бьет по цели под прицелом", false],
      ["Velocity", "Убирает отталкивание от игроков", false]
    ]
  },
  {
    id: "movement",
    label: "Движение",
    modules: [
      ["AutoJump", "Прыгает автоматически при движении", false],
      ["ElytraFly", "Управляемый полет на элитрах", false],
      ["FastClimb", "Быстро поднимается по лестницам и лозе", false],
      ["Flight", "Управляемый полет в трех режимах", false],
      ["Jesus", "Ходит по поверхности воды", false],
      ["NoFall", "Убирает урон от падения", false],
      ["NoSlow", "Убирает замедление при краде и использовании", false],
      ["Phase", "Прохождение сквозь блоки", false],
      ["SafeWalk", "Не дает сойти с края", false],
      ["Speed", "Разгоняет передвижение в режимах", false],
      ["Spider", "Ползает по стенам", false]
    ]
  },
  {
    id: "player",
    label: "Игрок",
    modules: [
      ["AttackRange", "Кольцо дистанции атаки вокруг тебя и цели", false],
      ["AutoEat", "Ест еду при низком голоде", false],
      ["ChinaHat", "Конус-шляпа над головой", false],
      ["ClickPearl", "Кидает жемчуг Эндера по своей кнопке", false],
      ["Fullbright", "Всегда максимальная яркость мира", false],
      ["MissDetector", "Показывает причину промаха по цели", false],
      ["NoDelay", "Убирает задержки действий", false],
      ["NoJumpDelay", "Убирает задержку между прыжками", false],
      ["ShulkerPreview", "Показывает содержимое шалкера при наведении", false],
      ["Sprint", "Спринт включается сам при движении", false]
    ]
  },
  {
    id: "render",
    label: "Рендер",
    modules: [
      ["Atmosphere", "Осадки, снеговики, отражения и неон", false],
      ["Chams", "Цветная подсветка сущностей сквозь стены", false],
      ["Crosshair", "Кастомный прицел вместо ванильного", false],
      ["Esp", "Обводка сущностей сквозь стены", false],
      ["HandShader", "Шейдер на руках и предмете в руке", false],
      ["JumpCircle", "Кольцо под ногами при прыжке", false],
      ["Nametag", "Кастомные неймтеги над сущностями", false],
      ["Optimization", "Повышает FPS: детализация и частицы", false],
      ["Removals", "Убирает траву, цветы, частицы и виньетку", false],
      ["Sky", "Небо шейдерами: аврора, туманность, закат", false],
      ["Sounds", "Звуки интерфейса и модулей", true],
      ["Trail", "След за игроком: шаги, искры или лента", false],
      ["VolumetricFog", "Объемный туман, расступается перед игроком", false]
    ]
  },
  {
    id: "world",
    label: "Мир",
    modules: [
      ["CameraClip", "Камера без столкновений с блоками", false],
      ["FakePlayer", "Фейковый игрок для тренировки", false],
      ["Freecam", "Свободная камера", false],
      ["FtRegions", "Зоны регионов по заданным координатам", false],
      ["Hitboxes", "Рамки и заливка хитбоксов сущностей", false],
      ["KillEffect", "Эффект после убийства цели", false],
      ["NoWeather", "Скрывает дождь и грозу на клиенте", false],
      ["Particles", "Декоративные частицы вокруг игрока", false]
    ]
  },
  {
    id: "hud",
    label: "HUD",
    modules: [
      ["HitMarker", "Показывает попадания по цели", false],
      ["HotBar", "Кастомный хотбар: здоровье, еда и предметы", true],
      ["Hud", "Элементы поверх экрана: ватермарка, бинды и медиаплеер", true],
      ["TntTimer", "Таймер до взрыва ТНТ и снарядов", false]
    ]
  },
  {
    id: "pve",
    label: "PvE",
    modules: [
      ["BaseFinder", "Ищет базы по целевым блокам", false],
      ["ClanUpgrade", "Прокачивает клан с помощью редстоуна", false]
    ]
  }
];

const state = {
  category: "combat",
  query: "",
  toggles: new Map()
};

CATEGORIES.forEach((category) => {
  category.modules.forEach(([name, description, enabled]) => {
    state.toggles.set(name, enabled);
  });
});

const pluralModules = (count) => {
  const absolute = Math.abs(count) % 100;
  const last = absolute % 10;
  if (absolute > 10 && absolute < 20) return "модулей";
  if (last > 1 && last < 5) return "модуля";
  if (last === 1) return "модуль";
  return "модулей";
};

const buildModule = (name, description) => {
  const module = document.createElement("button");
  module.type = "button";
  module.className = "module";
  module.dataset.module = name;
  module.setAttribute("aria-pressed", String(state.toggles.get(name)));

  const text = document.createElement("span");
  text.className = "module__text";
  const title = document.createElement("b");
  title.textContent = name;
  const note = document.createElement("small");
  note.textContent = description;
  text.append(title, note);

  const toggle = document.createElement("i");
  toggle.className = "switch";
  toggle.setAttribute("aria-hidden", "true");

  module.append(text, toggle);
  return module;
};

const renderModules = () => {
  const list = document.getElementById("module-list");
  const empty = document.getElementById("module-empty");
  const title = document.getElementById("app-title");
  const count = document.getElementById("app-count");
  if (!list || !empty || !title || !count) return;

  const category = CATEGORIES.find((item) => item.id === state.category) || CATEGORIES[0];
  const needle = state.query.trim().toLowerCase();
  const visible = category.modules.filter(([name, description]) => {
    if (!needle) return true;
    return name.toLowerCase().includes(needle) || description.toLowerCase().includes(needle);
  });

  title.textContent = category.label;
  count.textContent = `${visible.length} ${pluralModules(visible.length)}`;

  list.replaceChildren(...visible.map(([name, description]) => buildModule(name, description)));
  list.hidden = visible.length === 0;
  empty.hidden = visible.length > 0;
};

const setupCategories = () => {
  const chips = document.getElementById("category-chips");
  if (!chips) return;

  chips.addEventListener("click", (event) => {
    const chip = event.target.closest("[data-category]");
    if (!chip) return;
    state.category = chip.dataset.category;
    chips.querySelectorAll("[data-category]").forEach((item) => {
      item.setAttribute("aria-pressed", String(item === chip));
    });
    renderModules();
  });
};

const setupSearch = () => {
  const input = document.getElementById("module-search");
  if (!input) return;
  input.addEventListener("input", () => {
    state.query = input.value;
    renderModules();
  });
};

const setupModules = () => {
  const list = document.getElementById("module-list");
  if (!list) return;

  list.addEventListener("click", (event) => {
    const module = event.target.closest("[data-module]");
    if (!module) return;
    const next = module.getAttribute("aria-pressed") !== "true";
    module.setAttribute("aria-pressed", String(next));
    state.toggles.set(module.dataset.module, next);
  });

  setupCategories();
  setupSearch();
  renderModules();
};

const setupSettings = () => {
  const switches = document.querySelectorAll(".irc-settings .switch--button");
  switches.forEach((button) => {
    button.addEventListener("click", () => {
      const next = button.getAttribute("aria-pressed") !== "true";
      button.setAttribute("aria-pressed", String(next));
      button.classList.toggle("is-on", next);
    });
  });

  const app = document.getElementById("app");
  const blur = document.getElementById("blur-range");
  const blurValue = document.getElementById("blur-value");
  const alpha = document.getElementById("alpha-range");
  const alphaValue = document.getElementById("alpha-value");

  if (app && blur && blurValue) {
    const applyBlur = () => {
      app.style.setProperty("--app-blur", `${blur.value}px`);
      blurValue.textContent = `${blur.value} px`;
    };
    blur.addEventListener("input", applyBlur);
    applyBlur();
  }

  if (app && alpha && alphaValue) {
    const applyAlpha = () => {
      app.style.setProperty("--app-tint", String(Number(alpha.value) / 100));
      alphaValue.textContent = `${alpha.value}%`;
    };
    alpha.addEventListener("input", applyAlpha);
    applyAlpha();
  }

  const dots = document.querySelectorAll(".accent-dot");
  dots.forEach((dot) => {
    dot.addEventListener("click", () => {
      const accent = dot.dataset.accent;
      if (!accent) return;
      document.documentElement.style.setProperty("--p-accent", accent);
      document.documentElement.style.setProperty("--p-action", accent);
      dots.forEach((item) => item.setAttribute("aria-pressed", String(item === dot)));
      try {
        localStorage.setItem("vexance-site-accent", accent);
      } catch (error) {}
    });
  });

  try {
    const saved = localStorage.getItem("vexance-site-accent");
    if (saved) {
      dots.forEach((item) => item.setAttribute("aria-pressed", String(item.dataset.accent === saved)));
    }
  } catch (error) {}
};

const setupLightbox = () => {
  const dialog = document.getElementById("lightbox");
  const stage = document.getElementById("lightbox-stage");
  const image = document.getElementById("lightbox-img");
  const title = document.getElementById("lightbox-title");
  const zoomLabel = document.getElementById("zoom-label");
  if (!dialog || !stage || !image || !title || !zoomLabel) return;

  let scale = 1;
  let offsetX = 0;
  let offsetY = 0;
  let dragging = false;
  let startX = 0;
  let startY = 0;

  const MIN_SCALE = 1;
  const MAX_SCALE = 5;
  const STEP = 0.25;

  const apply = () => {
    image.style.transform = `translate(${offsetX}px, ${offsetY}px) scale(${scale})`;
    zoomLabel.textContent = `${Math.round(scale * 100)}%`;
  };

  const reset = () => {
    scale = 1;
    offsetX = 0;
    offsetY = 0;
    apply();
  };

  const zoom = (delta) => {
    scale = Math.min(MAX_SCALE, Math.max(MIN_SCALE, scale + delta));
    if (scale === 1) {
      offsetX = 0;
      offsetY = 0;
    }
    apply();
  };

  const close = () => dialog.close();

  const open = (trigger) => {
    const source = trigger.querySelector("img");
    if (!source) return;
    title.textContent = trigger.dataset.title || "";
    image.src = source.currentSrc || source.src;
    image.alt = source.alt || "";
    reset();
    if (dialog.open) dialog.close();
    dialog.showModal();
  };

  document.querySelectorAll("[data-title]").forEach((trigger) => {
    trigger.addEventListener("click", () => open(trigger));
  });

  dialog.querySelector('[data-action="zoom-in"]')?.addEventListener("click", () => zoom(STEP));
  dialog.querySelector('[data-action="zoom-out"]')?.addEventListener("click", () => zoom(-STEP));
  dialog.querySelector('[data-action="reset"]')?.addEventListener("click", reset);
  dialog.querySelector('[data-action="close"]')?.addEventListener("click", close);

  stage.addEventListener("wheel", (event) => {
    event.preventDefault();
    zoom(event.deltaY < 0 ? STEP : -STEP);
  }, { passive: false });

  stage.addEventListener("pointerdown", (event) => {
    if (scale <= 1) return;
    dragging = true;
    startX = event.clientX - offsetX;
    startY = event.clientY - offsetY;
    stage.classList.add("is-dragging");
    stage.setPointerCapture(event.pointerId);
  });

  stage.addEventListener("pointermove", (event) => {
    if (!dragging) return;
    offsetX = event.clientX - startX;
    offsetY = event.clientY - startY;
    apply();
  });

  const endDrag = (event) => {
    if (!dragging) return;
    dragging = false;
    stage.classList.remove("is-dragging");
    if (event.pointerId !== undefined && stage.hasPointerCapture(event.pointerId)) {
      stage.releasePointerCapture(event.pointerId);
    }
  };

  stage.addEventListener("pointerup", endDrag);
  stage.addEventListener("pointercancel", endDrag);

  stage.addEventListener("click", (event) => {
    if (event.target === stage) close();
  });

  dialog.addEventListener("click", (event) => {
    if (event.target === dialog) close();
  });

  dialog.addEventListener("close", () => {
    image.removeAttribute("src");
    reset();
  });
};

const setupSkipLink = () => {
  const link = document.querySelector(".skip-link");
  const target = document.getElementById("top") || document.querySelector("main");
  if (!link || !target) return;
  if (!target.hasAttribute("tabindex")) target.setAttribute("tabindex", "-1");
};

const init = () => {
  setupSkipLink();
  setupModules();
  setupSettings();
  setupLightbox();
};

if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", init, { once: true });
} else {
  init();
}
