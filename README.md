# casteels.dev

De broncode en de inhoud van `https://casteels.dev`, de persoonlijke blog van Maarten Casteels. De site wordt gebouwd met
[Quarkus Roq](https://iamroq.com), een statische sitegenerator op Quarkus, en draait op S3 achter CloudFront.

## Wat je nodig hebt

- Temurin zoals vastgelegd in `.sdkmanrc` (Maven zit in de repo: `./mvnw`; bytecode blijft Java 25)
- Git voor sitemapgeschiedenis en repositorytests
- [JBang](https://www.jbang.dev) voor de controlescripts
- Node.js en npm, alleen voor Pagefind (de zoekindex)
- `bash`, `curl`, `jq` en `python3` voor de publicatiescripts

## Lokaal werken

Met [SDKMAN](https://sdkman.io/usage/#env-command) gebruik je de vastgelegde Temurin-versie:

```sh
sdk env install
sdk env
```

De build- en publicatieworkflows lezen hetzelfde `.sdkmanrc` via
[`actions/setup-java`](https://github.com/actions/setup-java/blob/d1374f8ac74474200d16ef8ecee22c7ae7a51880/docs/advanced-usage.md#java-version-file).

```sh
./mvnw quarkus:dev
```

De site draait dan op `http://localhost:8080` en herlaadt bij elke wijziging aan inhoud, templates of stijl. In deze
modus zie je ook concepten (`draft: true`) en posts met een datum in de toekomst; de echte build laat die weg.

Zoeken werkt pas na een volledige build, want Pagefind indexeert de gebouwde site.

## Bouwen

```sh
./mvnw verify quarkus:run -Dquarkus.roq.generator.batch=true   # tests, daarna de site in target/roq/
npm ci                                                        # na Maven: Pagefind uit package-lock
npm run pagefind                                              # de zoekindex
```

Wat de pipeline daarna nog controleert, kan je lokaal ook draaien:

```sh
jbang scripts/validate/Frontmatter.java                       # front matter van alle posts
./mvnw surefire:test -Dgroups=built-site -Dtests.excluded=    # browsertests op de gebouwde site
sh scripts/verify-image-output.sh                             # covers, breedtes en oude Hugo-afbeeldingsadressen
curl -fsS https://casteels.dev/sitemap.xml -o target/live-sitemap.xml
jbang scripts/validate/BuiltSite.java target/roq target/live-sitemap.xml   # links, en geen live adres kwijt
```

En wat een deploy naar IndexNow zou sturen, zonder iets te versturen:

```sh
DRY_RUN=true PREVIOUS_SITEMAP=target/live-sitemap.xml bash scripts/submit-indexnow.sh
```

## Structuur

- `site/content/posts/<datum>-<naam>/index.adoc`: een post, met `cover.webp` ernaast
- `site/content/`: de andere pagina's (home, artikels, onderwerpen, over mij, zoeken, 404, sitemap)
- `site/data/`: de onderwerpen (`tags.yml`), het menu en de instellingen van de blog
- `site/templates/`: de layouts en partials (Qute)
- `site/web/app/main.css`: Tailwind, gebundeld door de Web Bundler
- `site/static/`: bestanden die ongewijzigd in de root van de site komen (favicons, `robots.txt`, IndexNow-sleutel)
- `src/main/resources/application.properties`: Quarkus-configuratie, inclusief de Roq-root `site/`
- `src/main/java/`: wat de templates niet zelf kunnen: JSON-LD, afbeeldingen, leestijd, sitemapdatums
- `src/test/`: de tests per use case, de vastgelegde live site (`resources/live/`) en een kleine testsite
  (`fixture-site/`) voor de randgevallen
- `scripts/`: controles en publicatiescripts
- `docs/use_cases/`: wat de site doet, als use cases; elke test verwijst naar zijn use case met `@Tag("UC-0xx")`
- `src/test/resources/features/`: de scenario’s van elke use case in Gherkin (Cucumber)
- `ai/`: herbruikbare instructies en skills; het JSON-LD-instructiebestand is een publieke download vanuit een blogpost
- `infra/`: Terraform voor S3, CloudFront, certificaten, DNS en de security headers

## Architectuur

De Java-code staat in drie vlakke packages onder `dev.casteels.site`, binnen één Maven-project:

| Package | Verantwoordelijkheid |
|---|---|
| `posts` | Leesinformatie en artikelnavigatie (`Posts`), lijstselectie en paginering (`PostLists`), auteursdatums (`PostDates`) en onderwerpen (`Tags`) |
| `images` | Afbeeldingsvarianten, afmetingen, cache, oude adressen, HTTP-route en Roq-generatorselectie |
| `pages` | Paginasamenstelling, HTML en iconen, metadata (`PageMetadata`, `JsonLd`) en sitemapgeschiedenis (`LastModified`, `VisibleChanges`) |

`pages` gebruikt `images` en `posts`; `images` gebruikt `posts` voor de gepubliceerde artikels.
`posts` hangt niet af van de andere packages. Gedrag staat bij zijn eigenaar: `SiteExtensions` stelt alleen
pagina-uitvoer samen en artikelgedrag heeft rechtstreeks Qute-extensies, zonder doorgeefmethodes.
Lijstgedrag en datums staan apart zodat `Posts` niet alle verantwoordelijkheden verzamelt.

Implementaties zijn package-private waar mogelijk. Publieke toegang blijft voor samenwerking tussen packages
en Roq-datamappingrecords die ook templates gebruiken. De bestaande Roq-modellen blijven onderdeel van die
samenwerking; er zijn geen extra interfaces of DTO's. `pages` omvat het renderen van deze kleine website,
geen algemene infrastructuur. Splits een package pas verder als concrete verantwoordelijkheden dat vragen.

`ArchitectureTest` gebruikt ArchUnit 1.5.1 om packagecycli te verbieden. De test leest alleen gecompileerde
applicatiecode uit `target/classes`, zonder testcode en de apart gegenereerde Quarkus-resolvers/proxies.
Java bewaakt package-private toegang; de bestaande site- en browsertests controleren de dynamische
Qute/CDI-koppelingen. Er zijn geen contract- of dependencyallowlists. De test draait in de bestaande
Maven-testfase, dus ook in de gedeelde GitHub Actions-build. Alleen deze controle lokaal draaien:

```sh
TZ=Europe/Brussels ./mvnw test -Dtest=ArchitectureTest
```

## Repository-hygiene

Een nieuwe rootmap moet een eigen verantwoordelijkheid hebben die niet in een bestaande map past.
`target/` en `node_modules` zijn lokale buildoutput. `RepositoryHygieneTest` voorkomt dat deze output of
oude bronmappen buiten `site/` opnieuw worden ingecheckt; de controle draait mee met Maven, zonder extra CI-job.
Verplichte hulpmiddelen ontbreken of falen? Dan falen ook de controles, in plaats van tests over te slaan.
Git-fixtures maken uitsluitend lokale, ongetekende testcommits; ze gebruiken geen persoonlijke signing-agent.

`scripts/` bevat lokaal uitvoerbare, geteste publicatie- en controlelogica. `.github/workflows/` bepaalt wanneer
en met welke rechten die logica draait. Houd die workflowbestanden dun.

De redirect van `denmette.github.io` staat uitsluitend op de onafhankelijke `gh-pages`-branch als `index.html`.
GitHub Pages publiceert de root van die branch. De Roq-build en S3-deploy hebben er geen rol in.

## Een post schrijven

- Front matter: `title`, `description`, `summary`, `author`, `date`, `lastmod`, `slug`, `draft`, `tags`, `cover`
  en `images`. `Frontmatter.java` controleert ze allemaal, ook of elk onderwerp in `site/data/tags.yml` staat.
- Alle blogposts en gewone tekstpagina’s gebruiken AsciiDoc (`.adoc`) met YAML-front matter. Markdown-site-inhoud wordt
  door de bestaande front matter-check afgewezen, ook voor concepten. HTML-pagina’s voor Qute blijven templates;
  repositorydocumentatie blijft Markdown. Dit is vastgelegd in [UC-007](docs/use_cases/UC-007-publish-post.md) (BR-010 tot BR-012).
- Roqs Java AsciiDoc-plugin is vastgepind op de Roq-versie. Gebruik native `[%collapsible]`-blokken voor inklapbare voorbeelden
  en callouts (`<1>` met toelichting onder het codeblok). De JSON-LD-conceptpost bevat voorbeelden.
- Het adres komt uit de `slug`: `/posts/<slug>/`. Verander je de slug van een gepubliceerde post, zet dan het oude adres
  in `aliases`, anders faalt de build.
- Maak bij iedere nieuwe post drie verschillende coveropties in de afgesproken [beeldstijl](docs/visuals/README.md). Laat Maarten kiezen voordat de post publish-ready is.
- De gekozen cover heet `cover.webp`, bij voorkeur 2400x1260, met een concrete `cover.alt`.
- De reacties (utterances) hangen aan de exacte titel van de post. Verander de titel van een post met reacties niet.
- Link in de tekst naar nuttige officiële documentatie, oorspronkelijke bronnen en genoemde communities. Gebruik een
  beschrijvende linktekst; voeg geen links toe alleen om een quotum te halen.
- Externe artikellinks krijgen `utm_source=casteels.dev`, `utm_medium=referral` en `utm_campaign=<post-slug>`.
  Bewaar bestaande queryparameters en plaats UTM-parameters vóór een eventueel `#fragment`. Interne links,
  afbeeldingen, codevoorbeelden, identifiers en raw downloads krijgen geen UTM. Bestaande campagneparameters blijven
  behouden. Dit geeft de ontvangende website herkomstinformatie; het meet geen uitgaande klikken op deze blog.

## Publiceren

Alles loopt via GitHub Actions:

- `check.yml`: bij elke pull request naar `main` de volledige build en alle controles (`build / Build and check`),
  plus een voorbeeld van wat de deploy naar IndexNow zou sturen (`IndexNow preview`), met de reden per adres.
- `deploy.yml`: bij elke push naar `main` dezelfde build, dan de sync naar S3, dan wachten tot casteels.dev de nieuwe
  build toont, en pas dan de gewijzigde adressen naar IndexNow.
- `publish-due.yml`: elke ochtend om 5u30 UTC. Staat er op `main` een post waarvan de datum gekomen is maar die nog niet
  live staat, dan start die een deploy. Een post vooraf mergen met een datum in de toekomst is dus genoeg; tijdelijke
  cron-triggers per post zijn niet meer nodig.
- `terraform.yml`: de infrastructuur.

Alle tijden en datums volgen Europe/Brussels.

## Infrastructuur

Terraform staat in `infra/` en beheert de S3-buckets (`casteels.dev` en de `www`-redirect), de CloudFront-distributies,
de certificaten, de DNS-records en de security headers. De Content Security Policy staat in `infra/cloudfront.tf`; een
test vergelijkt ze met de policy van de live site (`src/test/resources/live/csp.txt`), zodat ze niet ongemerkt ruimer
wordt.

```sh
terraform -chdir=infra init
terraform -chdir=infra plan
```

## Reacties

Reacties komen van [utterances](https://utteranc.es), gekoppeld aan `denmette/denmette.github.io`. utterances zoekt het
issue van een post op zijn `og:title`.

## Schrijfcontrole met Vale

[Vale](https://vale.sh) geeft redactionele waarschuwingen voor blogposts, ook concepten. Installeer Vale 3.31.0
(bijvoorbeeld met `brew install vale`) en draai vanuit de root:

```sh
vale --no-global site/content/posts
```

De eigen regels in `.vale/styles/Casteels/` signaleren enkele Nederlandse vulzinnen en superlatieven uit de
schrijfpersona. Bekijk een melding in haar context: een citaat of een bewuste formulering hoeft niet weg.
Dit is geen volledige grammatica- of spellingcontrole. Er worden geen Engelse stijlpakketten gebruikt.
Codevoorbeelden worden overgeslagen; de tekst binnen een uitlegblok blijft controleerbaar.
In pull requests draait dit als aparte, adviserende job naast de verplichte build en de IndexNow-preview.
De bestaande front matter-check blijft verantwoordelijk voor metadata, datums, slugs en adressen.

De [schrijfstijlgids](docs/blog-schrijfstijl.md) bevat de praktische afspraken voor toon, opbouw, korte uitlegblokken
en redactie. Bestaande posts en ‘Over mij’ blijven de referentie voor Maartens stem.

De usecases volgen het [AI Unified Process-format](https://github.com/AI-Unified-Process/marketplace/tree/main/aiup-core/skills/use-case-spec).
Elke use case heeft zijn scenario’s in Gherkin, leesbaar zonder de code te kennen: één `.feature` per use case
onder `src/test/resources/features/`, uitgevoerd met [quarkus-cucumber](https://github.com/quarkiverse/quarkus-cucumber).
De stappen staan in `src/test/java/dev/casteels/site/`, per domein (pagina’s, browser, scripts, workflows), zodat
elke stapzin maar één keer bestaat. De verwachtingen komen uit de posts en `site/data/`, niet uit de code van de site.

- Een runner per use case (`UC00x…Test`) draait zijn scenario’s tegen de gegenereerde site of tegen de scripts, met
  `@Tag("UC-00x")`. Alleen de scenario’s van één use case draaien:

  ```sh
  TZ=Europe/Brussels ./mvnw test -Dgroups=UC-007
  ```

- Scenario’s met `@fixture-site` draaien in `FixtureSiteTest` op de kleine testsite (`src/test/fixture-site/`).
  Met `@browser` erbij draaien ze in `FixtureSiteBrowserTest` in een browser, onder de CSP van de live site, samen
  met de `@built-site`-scenario’s hieronder.
- Scenario’s met `@built-site` draaien in `BuiltSiteTest` in een browser op `target/roq/`, na de generator en
  Pagefind: `./mvnw surefire:test -Dgroups=built-site -Dtests.excluded=`. Bij een fout blijven een screenshot en een
  Playwright-trace per scenario achter in `target/browser-evidence/`.
