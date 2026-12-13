# Структура базы данных

Файл `sports.db` — база SQLite. Таблицы создаются в конструкторе `SportDatabase` в `src/Main.java`.

## ER-диаграмма

```mermaid
erDiagram
    regions ||--o{ sport_objects : has

    regions {
        INTEGER id PK
        TEXT name UK
    }

    sport_objects {
        INTEGER id PK
        TEXT name
        INTEGER region_id FK
        TEXT address
        TEXT registration_date
    }
```

## Назначение таблиц

`regions` — справочник регионов. `id` — первичный ключ, `name` — уникальное название региона.

`sport_objects` — список спортивных объектов. `id` — первичный ключ, `region_id` — внешний ключ на `regions.id`. Один регион связан со многими объектами.

У 20 объектов `region_id` пустой, потому что в исходном CSV регион не указан.

Создание таблиц находится в `src/Main.java`, класс `SportDatabase`.