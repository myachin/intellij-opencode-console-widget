# Plan

Справочный документ: порядок реализации, файлы и ключевые фрагменты кода.

## 1. Ресурсы логотипа

Создать `src/main/resources/dev/local/opencode/usage/icons/opencode.svg` — оригинальные цвета:

```xml
<svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 240 300" fill="none">
  <path d="M180 240H60V120H180V240Z" fill="#CFCECD"/>
  <path d="M180 60H60V240H180V60ZM240 300H0V0H240V300Z" fill="#211E1E"/>
</svg>
```

Создать `src/main/resources/dev/local/opencode/usage/icons/opencode_dark.svg` — рамка светлая, плашка тёмная:

```xml
<svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 240 300" fill="none">
  <path d="M180 240H60V120H180V240Z" fill="#4A4A4A"/>
  <path d="M180 60H60V240H180V60ZM240 300H0V0H240V300Z" fill="#E1E1E1"/>
</svg>
```

`mask`/`clipPath` из исходника не нужны: геометрия сохраняется, `viewBox` обеспечивает пропорциональное вписывание в 14×14. Размер 14 выбран после живой проверки, чтобы логотип не выглядел крупным в Compact Mode.

## 2. Падающие тесты

В `UsageWidgetComponentTest` добавить:

- вспомогательный поиск по имени (`JLabel` с именем `opencode.usage.logo`);
- тест «renders logo in ready state» — логотип есть, у него непустая иконка, текст метрик не изменился;
- тест «renders logo without token» — логотип есть при `NoToken`, текст `Set token`;
- тест «renders logo when both indicators disabled» — логотип есть, текст `OpenCode`;
- тест «places logo left of text and keeps error icon on text» — `BorderLayout.WEST` у логотипа, `CENTER` у текстовой метки, при ошибке `label.icon != null`;
- тест «loads both logo theme variants» — ресурсы `/dev/local/opencode/usage/icons/opencode.svg` и `.../opencode_dark.svg` доступны.

Сначала запустить `./gradlew test --tests "...UsageWidgetComponentTest"` и зафиксировать падение.

## 3. Реализация

`UsageWidgetComponent`:

```kotlin
import com.intellij.openapi.util.IconLoader
import javax.swing.JLabel

companion object {
    const val LOGO_NAME = "opencode.usage.logo"
    private const val LOGO_PATH = "/dev/local/opencode/usage/icons/opencode.svg"
}

private val logo = JLabel(IconLoader.getIcon(LOGO_PATH, UsageWidgetComponent::class.java)).apply {
    name = LOGO_NAME
    isOpaque = false
    border = JBUI.Borders.emptyRight(4)
}

init {
    ...
    add(logo, BorderLayout.WEST)
    add(label, BorderLayout.CENTER)
    ...
}
```

`WidgetPresenter`, popup, настройки и `plugin.xml` не меняются.

## 4. Проверка

- `./gradlew test` — весь набор зелёный.
- `./gradlew build` — сборка проходит.
- `openspec validate add-widget-logo --strict` — изменение валидно.
- Живая проверка в sandbox WebStorm (светлая и тёмная темы) записывается в `verification.md`.

## 5. Документация и архивация

- Отметить задачи в `tasks.md`.
- Записать живую проверку в `verification.md`.
- После проверки архивировать изменение и обновить `openspec/specs/toolbar-usage-widget/spec.md` в той же ветке.
