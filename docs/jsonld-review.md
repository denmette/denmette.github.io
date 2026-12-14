# Review van de JSON-LD-instructies

Beoordeeld op 14 december 2026 aan de hand van het instructiebestand, de bestaande blogpost, `JsonLd.java`, UC-005, de gegenereerde pagina's en de primaire bronnen hieronder.

## Uitkomst

Het oorspronkelijke bestand blijft bruikbaar als vertrekpunt, maar was te absoluut en te breed. De vervanger blijft algemeen herbruikbaar en staat op hetzelfde publieke downloadpad: `ai/instructions/jsonld-master-instructions.md`. Een bestaande gebruiker kan dus het nieuwe bestand gebruiken zonder zijn werkwijze of links te veranderen.

De nieuwe generieke [jsonld-review-skill](../ai/skills/jsonld-review/SKILL.md) maakt hiervan een werkwijze voor genereren, beoordelen en aanpassen. Ze vraagt om werkelijk gerenderde data, behoudt bestaande identifiers en maakt onderscheid tussen Schema.org, voorwaarden van een zoekmachine en afspraken van het project. De bron staat in `ai/skills/jsonld-review/` en is ook geïnstalleerd in de persoonlijke Codex-skills. De skill maakt geen deel uit van de Java-runtime of CI.

## Wat is inhoudelijk gecorrigeerd?

| Oorspronkelijke aanwijzing | Correctie |
|---|---|
| Een basisgraph bevat bijna altijd Organization, WebSite en WebPage | Modelleer aantoonbare entiteiten; een persoonlijke uitgever hoeft geen Organization te zijn |
| De genoemde Article-velden zijn een algemene minimumset | Scheid projectafspraken van consumentvereisten; Google noemt bij Article momenteel aanbevolen eigenschappen, geen verplichte |
| Precies één primair type | Eén duidelijk hoofdonderwerp sluit meerdere passende typewaarden niet uit |
| MainEntity en mainEntityOfPage zijn uitwisselbare opties | Het zijn tegengestelde richtingen van een relatie; gebruik de richting die past |
| Verander identifiers naar een standaardpatroon | Behoud bestaande identiteit; een wijziging is een bewuste migratie |
| Altijd een vervangend snippet opleveren | Bij een review kunnen bevindingen en een wijzigingsvoorstel volstaan |

Daarnaast zijn gekwalificeerde relaties via Role verduidelijkt. De rol moet de betreffende deelnemer aanwijzen. Er is geen algemene eis dat een andere website dezelfde relatie ook terug publiceert. En geldige markup is geen garantie op zoekfuncties: Google heeft bijvoorbeeld de sitelinks search box in november 2024 verwijderd.

## Wat betekent dit voor deze site?

De generieke instructies zijn geen exacte uitvoerspecificatie voor casteels.dev. De bestaande renderer en tests leggen onder meer de identifiers `#org`, `#website`, `#blog`, `#person-maarten-casteels`, `#webpage` en `#article` vast. Die mogen niet vanzelf veranderen wanneer een generieke skill een eenvoudiger voorbeeld kiest.

De huidige JSON-LD is parseerbaar en de bestaande UC-005-tests controleren artikelen, datums, auteur, cover en enkele graph-entiteiten. Dat is geen volledige semantische validatie en geen Google Rich Results Test.

Drie afzonderlijke verbeterpunten voor de renderer verdienen een gerichte vervolgwijziging:

- De `memberOf`-organisatie bevat een `member`-Role met een `roleName`, maar die Role verwijst niet expliciet naar de persoon. Maak de deelnemer aan de rol duidelijk als die kwalificatie behouden blijft.
- Onderwerppagina's tonen een artikellijst, maar krijgen nu WebPage in plaats van CollectionPage; de huidige selectie voor JSON-LD-lijstitems omvat alleen home en het artikelenoverzicht.
- SearchAction is nog geldige modelinformatie, maar levert geen Google-sitelinkszoekvak meer op. Behouden of verwijderen is een doelbewuste productkeuze, geen noodzakelijke reparatie van ongeldige JSON-LD.

Deze review wijzigt de renderer niet. De mapverhuizing moet haar uitvoer behouden; inhoudelijke metadatawijzigingen horen in een eigen, toetsbare stap.

## Advies voor de bestaande blogpost

Behoud titel, slug, cover en de persoonlijke walkthrough. Corrigeer gericht twee stukken:

1. Bij **De basisgraph voorkomt losse brokken**: benoem de getoonde graph als de keuze voor deze blog, niet als universele voorwaarde. Voor een andere website kan Person als uitgever volstaan.
2. Bij **Maar een relatie werkt pas als beide kanten ze erkennen**: leg uit dat wederzijdse publicatie helpt om de relatie te onderbouwen, maar geen technische voorwaarde voor een geldige eenzijdige verwijzing is. Ook daarna blijft interpretatie door zoekmachines geen garantie.

Voeg bij de download een korte gedateerde update toe over de aangescherpte instructies en de skill. Verzin daarbij geen nieuwe praktijkervaring. Werk `lastmod` pas bij wanneer die tekst echt wordt aangepast.

Een eventuele vervolgpost heeft een ander onderwerp: van een groot instruction-bestand naar een herhaalbare review met een skill, bestaande projecttests en expliciete grenzen. Dat kan een praktisch vervolg zijn, maar vervangt bovenstaande correcties in de oorspronkelijke post niet. Er staat nu een [concept voor de vervolgpost](../site/content/posts/2026-12-14-jsonld-instructies-herzien/index.md), met een voorbereide correctienoot voor de oorspronkelijke post. De bestaande post is inhoudelijk ongewijzigd; de noot komt er bij publicatie van het vervolg bij.

## Controle van de nieuwe werkwijze

- Persoonlijke blog zonder aangetoonde organisatie: geen fictieve Organization toevoegen.
- Bestaande site met vaste identifiers en meerdere scriptblokken: identifiers behouden; uitsluitend conflicten samenvoegen, niet blind alles vervangen.
- Lidmaatschap met een rol: de gekwalificeerde relatie moet naar de betreffende deelnemer wijzen; wederkerigheid niet als geldigheidseis presenteren.

Het instructiebestand en de skill zijn op deze beslissingen nagekeken. De JSON-voorbeeldpayload is geparset. Automatische skill-validatie controleert daarnaast de frontmatter en structuur; dit is geen onafhankelijke gedragsbeoordeling door een tweede agent. Externe Schema.org- en Google-validatiediensten zijn niet uitgevoerd.

## Primaire bronnen

- [JSON-LD 1.1](https://www.w3.org/TR/json-ld11/)
- [Schema.org Role en relatievoorbeelden](https://schema.org/Role)
- [Google: algemene structured-dataregels](https://developers.google.com/search/docs/appearance/structured-data/sd-policies)
- [Google: Article](https://developers.google.com/search/docs/appearance/structured-data/article)
- [Google: afscheid van de sitelinks search box](https://developers.google.com/search/blog/2024/10/sitelinks-search-box)

## Gepubliceerde bestanden

De drie downloads zijn bewust afzonderlijke publieke gists:

- [Oorspronkelijke instructies, historische versie](https://gist.github.com/denmette/b0cbcbbb644332024af8ece08de44663)
- [Herziene instructies](https://gist.github.com/denmette/512d901748bd94713f6013f0fbf9b0ba)
- [Herbruikbare skill](https://gist.github.com/denmette/d2de83c5b05f0d45c7d92a597fb9cfac)

De oorspronkelijke gist is een snapshot van het bestand op `main` vóór deze herwerking. De twee nieuwe gists zijn publicatiekopieën van de bestanden onder `ai/`. Werk die bij een inhoudelijke wijziging bewust samen bij; er is geen automatische synchronisatie. Het bestaande raw-pad blijft beschikbaar om eerdere links te behouden.

## Correctienoot bij publicatie van het vervolg

Het vervolg staat als `draft: true` met de gekozen cover (optie 3). Voeg onderstaande noot bij publicatie toe aan de oorspronkelijke post en werk dan `lastmod` bij. Behoud titel, slug en bestaande cover. Zolang het vervolg een concept is, zou deze link niet werken op de publieke site.

> **Update:** mijn uitleg over een vaste basisgraph en wederzijds gepubliceerde relaties was te stellig. Een persoonlijke website heeft niet automatisch een Organization nodig en een relatie kan geldig zijn zonder wederzijdse publicatie. In [de terugblik op mijn JSON-LD-instructies](/posts/202612-jsonld-instructies-herzien/) leg ik uit wat ik corrigeer en deel ik de herziene instructies en reviewskill.
