# Bijdragen aan casteels.dev

Fijn dat je iets wilt voorstellen. Een bijdrage komt binnen als pull request naar `main` en volgt dezelfde regels als
alles wat ik zelf schrijf (UC-007 in `docs/use_cases/`). Een voorstel draait dezelfde controles als een publicatie (BR-013); ik
neem het pas op in `main` als die slagen.

## Inhoud schrijf je in AsciiDoc

- Elke post en elke tekstpagina is één `.adoc`-bestand met YAML-front matter. Een post staat in
  `site/content/posts/<jjjj-mm-dd>-<naam>/index.adoc`, met `cover.webp` en zijn afbeeldingen ernaast.
- Andere formaten worden geweigerd: Markdown (`.md`, `.markdown`, `.mdown`, `.mkd`), reStructuredText (`.rst`) en
  AsciiDoc onder een andere extensie (`.asciidoc`, `.asc`). Hugo-shortcodes (`{{< … >}}`) evenmin (BR-010).
- De titel van de post is de enige kop van het eerste niveau. Koppen in de tekst beginnen bij `==` en gaan nooit
  meer dan één niveau dieper dan de kop ervoor (`==` → `===`, niet `==` → `====`). Zo kan wie een schermlezer gebruikt
  de structuur volgen (BR-011).
- Elk onderwerp in `tags` moet in `site/data/tags.yml` staan.
- `title`, `description` en `summary` staan elk op één regel: ze verschijnen in lijsten, zoekresultaten en voorbeelden op
  andere sites (BR-001).
- De `slug` bestaat uit kleine letters, cijfers en koppeltekens, begint met `jjjjmm-` (jaar en een geldige maand) en
  hoort bij één post. Is een post live, dan blijft de slug; verandert hij toch, zet het oude adres in `aliases` (BR-002).
- Een post heeft alleen bekende sleutels en altijd `title`, `description`, `summary`, `slug`, `author`, `date`,
  `lastmod` (nooit vóór `date`) en `draft` (`true` of `false`), plus minstens één onderwerp, elk maar één keer (BR-003).
- Elke post heeft een `cover.webp` in zijn eigen map, met een `cover.alt` die beschrijft wat erop staat, en
  `cover.webp` in `images`. Een ander formaat dan 2400 × 1260 pixels geeft een waarschuwing, geen fout (BR-004).
- Een uitklapbaar voorbeeld (`[%collapsible]`) heeft een titel. Elk nummer in de code (`<1>`) heeft precies één
  uitleg met dat nummer onder de code, en elke uitleg heeft zijn nummer in de code (BR-012).

## Controleer vóór je pull request

```sh
jbang scripts/validate/Frontmatter.java   # formaat, front matter, cover en afbeeldingen: moet 0 error(s) geven
TZ=Europe/Brussels ./mvnw quarkus:dev     # voorbeeld op http://localhost:8080
```

## Wat de build beslist

Elke pull request draait de volledige build met dezelfde controle. Faalt die, dan kan de pull request niet in `main`
en wordt er niets gepubliceerd. Merges gebeuren als fast-forward met ondertekende commits, in
[Conventional Commits](https://www.conventionalcommits.org/) (bv. `docs(posts): …`).
