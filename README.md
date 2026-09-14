# Albion Item Store

Spring Boot service that syncs Albion Online item data and market prices into MySQL.

## How the data flows

Albion doesn't expose one single API with both item names *and* prices, so this
project combines two sources:

1. **Item catalog** (`items` table) — names, tiers, categories — pulled from the
   community-maintained [ao-bin-dumps](https://github.com/ao-data/ao-bin-dumps)
   `items.json` export. This is what most third-party Albion tools use as the
   canonical item list.
2. **Market prices** (`item_prices` table) — pulled from the
   [Albion Online Data Project](https://www.albion-online-data.com/) (AODP,
   often called "Albion 2D" after its original name/UI), which only deals in
   item codes (e.g. `T4_BAG`) rather than friendly names.

## Requirements

- Java 17+
- MySQL 8+ running locally (or update `application.properties`)
- No local Maven install needed — this project includes the Maven Wrapper
  (`mvnw` / `mvnw.cmd`), which downloads the correct Maven version
  automatically on first run.

## Setup

1. Create the schema. Two options:
   - **Let Hibernate build it** (default): just run the app —
     `spring.jpa.hibernate.ddl-auto=update` plus
     `createDatabaseIfNotExist=true` on the datasource URL will create the
     database and tables on first startup.
   - **Run the SQL script yourself** (recommended once you care about the
     exact schema, indexes, or the FK constraint):
     ```bash
     mysql -u root -p < src/main/resources/schema.sql
     ```
     If you do this, set `spring.jpa.hibernate.ddl-auto=validate` (or `none`)
     in `application.properties` so Hibernate doesn't try to also manage the
     schema and fight with your script.
2. Update credentials in `src/main/resources/application.properties`:
   ```properties
   spring.datasource.username=root
   spring.datasource.password=changeme
   ```
3. Build and run using the wrapper — no local Maven install required:
   ```bash
   # macOS / Linux
   ./mvnw clean install
   ./mvnw spring-boot:run

   # Windows
   mvnw.cmd clean install
   mvnw.cmd spring-boot:run
   ```
   The app starts on `http://localhost:8080`.

## Loading data

The catalog and price syncs also run automatically on a schedule (see the
`albion.sync.items-cron` / `albion.sync.prices-cron` properties), but for a
first run, trigger them manually in this order:

```bash
# 1. Load the item catalog (do this first — prices are only fetched for
#    items already in the items table)
curl -X POST http://localhost:8080/api/sync/items

# 2. Pull current prices for every known item
curl -X POST http://localhost:8080/api/sync/prices

# Or fetch prices for specific items only
curl -X POST "http://localhost:8080/api/sync/prices?itemUniqueNames=T4_BAG,T5_SWORD"
```

## Query endpoints

```bash
GET  /api/items?page=0&size=50        # paged item list
GET  /api/items/{uniqueName}          # single item, e.g. /api/items/T4_BAG
GET  /api/items/{uniqueName}/prices   # price history snapshots for an item
```

## Notes / things to tune before production use

- **Rate limits**: AODP is a free community API — don't hammer it. The batch
  size (`albion.sync.batch-size`) and price sync interval are conservative on
  purpose; check https://www.albion-online-data.com/ for current usage
  guidance before turning these up.
- **Maven version**: the wrapper is pinned to Maven 3.9.9 in
  `.mvn/wrapper/maven-wrapper.properties` — bump `distributionUrl` there if
  you need a different version.
- **Regional endpoints**: prices differ by game server region. Swap
  `albion.api.prices-base-url` to `europe.`, `asia.`, or the default
  Americas/West endpoint as needed.
- **Schema management**: `spring.jpa.hibernate.ddl-auto=update` is convenient
  for getting started but isn't a substitute for real migrations — swap in
  Flyway or Liquibase once the schema stabilizes.
- **Price history growth**: every sync inserts new rows rather than
  overwriting old ones, so `item_prices` will grow steadily. Add a cleanup job
  or partition/prune old snapshots if you run this long-term.
- The `items.json` schema in ao-bin-dumps is community-maintained and can
  shift between game patches — `AlbionApiService.fetchItemCatalog()` parses
  fields defensively, but double-check field names if item metadata comes
  back empty.
