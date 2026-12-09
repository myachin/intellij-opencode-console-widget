# Verification

Дата: 2026-12-09. Ветка: `change/add-widget-logo`.

## Автоматические проверки

### TDD RED

`./gradlew test --tests "dev.local.opencode.usage.ui.UsageWidgetComponentTest" --rerun-tasks`

До реализации падали 5 тестов: `renders logo with metrics`, `renders logo without token`, `renders logo when both indicators are disabled`, `places logo left of text and keeps error indicator on text`, `loads both logo theme variants`. Причина падения — отсутствие логотипа и ресурсов.

После живой проверки в Compact Mode добавлен тест `renders logo at compact-friendly size`; до уменьшения SVG он падал на ожидании 14×14.

### TDD GREEN

`./gradlew test --tests "dev.local.opencode.usage.ui.UsageWidgetComponentTest" --rerun-tasks`

```
BUILD SUCCESSFUL
```

### Полный набор тестов

`./gradlew test --rerun-tasks`

```
BUILD SUCCESSFUL
tests=98 failures/errors=0 skipped=0
```

### Сборка

`./gradlew build`

```
BUILD SUCCESSFUL
```

### Валидация OpenSpec

`openspec validate add-widget-logo --strict`

```
Change 'add-widget-logo' is valid
```

### Проверка ресурсов

Оба SVG отрендерены через `qlmanage` в PNG и визуально проверены: рамка, внутренняя плашка и пропорции 4:5 сохранены; светлый вариант — чёрная рамка и серая плашка, тёмный — светлая рамка и тёмно-серая плашка. Холст уменьшен с 16×16 до 14×14; тест размера подтверждает 14×14.

Тест `platform resolves dark logo variant` подтверждает, что `IconLoader.getDarkIcon(..., strict = true)` находит `opencode_dark.svg` и возвращает иконку, отличную от светлой.

## Живая проверка

Первая проверка в sandbox (`./gradlew runIde`) выполнена пользователем 2026-12-09: логотип виден слева от метрик, в светлой и тёмной темах читается, порядок `[логотип] [⚠] [текст]` сохранён, клик по логотипу и тексту открывает popup.

В Compact Mode обнаружено, что логотип высотой 16 px выглядит крупнее текста. Размер уменьшен до 14×14. Повторная проверка пользователем 2026-12-09 подтвердила: в обычном режиме и в Compact Mode логотип выглядит соразмерно тексту и соседним элементам, результат принят.
