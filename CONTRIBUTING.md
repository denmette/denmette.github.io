# Bijdragen aan casteels.dev

Fijn dat je iets wilt voorstellen. Een bijdrage komt binnen als pull request naar `main` en volgt dezelfde regels als
alles wat ik zelf schrijf (UC-007 BR-010 tot BR-013 in `docs/use_cases/`).

## Inhoud schrijf je in AsciiDoc

- Elke post en elke tekstpagina is één `.adoc`-bestand met YAML-front matter. Een post staat in
  `site/content/posts/<jjjj-mm-dd>-<naam>/index.adoc`, met `cover.webp` en zijn afbeeldingen ernaast.
- Andere formaten worden geweigerd: Markdown (`.md`, `.markdown`, `.mdown`, `.mkd`), reStructuredText (`.rst`) en
  AsciiDoc onder een andere extensie (`.asciidoc`, `.asc`). Hugo-shortcodes (`{{< … >}}`) evenmin.
- De titel van de post is de enige kop van het eerste niveau. Koppen in de tekst beginnen bij `==` en gaan nooit
  meer dan één niveau dieper dan de kop ervoor (`==` → `===`, niet `==` → `====`). Zo kan wie een schermlezer gebruikt
  de structuur volgen.
- Elk onderwerp in `tags` moet in `site/data/tags.yml` staan.

## Controleer vóór je pull request

```sh
jbang scripts/validate/Frontmatter.java   # formaat, front matter, cover en afbeeldingen: moet 0 error(s) geven
TZ=Europe/Brussels ./mvnw quarkus:dev     # voorbeeld op http://localhost:8080
```

## Wat de build beslist

Elke pull request draait de volledige build met dezelfde controle. Faalt die, dan kan de pull request niet in `main`
en wordt er niets gepubliceerd. Merges gebeuren als fast-forward met ondertekende commits, in
[Conventional Commits](https://www.conventionalcommits.org/) (bv. `docs(posts): …`).
