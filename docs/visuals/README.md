# Beeldstijl van casteels.dev

De covers volgen één beeldstijl: rustige redactionele illustraties in de kleuren van de blog. Maarten heeft de
drie eerste voorbeelden goedgekeurd en gevraagd die richting op alle 20 bestaande posts toe te passen, inclusief
het concept. De twintig covers staan in `site/content/posts/`; het uitrolmanifest hieronder bewaart hun herkomst.

![Overzicht van alle 20 covers in de gedeelde beeldstijl](all-covers.png)

## Wat de bestaande covers laten zien

De oorspronkelijke 20 covers hadden allemaal het formaat 2400×1260 pixels. De beeldtaal liep uiteen: fotografie,
realistische illustraties, cartoons, abstracte beelden en eenvoudige diagrammen stonden naast elkaar. Een aantal
oudere beelden bevatte gegenereerde woorden of interfaces die op klein formaat moeilijk leesbaar waren.

Het doel is dat onderwerpen herkenbaar blijven en de covers toch bij dezelfde blog horen. Een technisch onderwerp
hoeft daarom geen scène met mensen te krijgen. Een persoonlijke reflectie hoeft geen schema te worden.

## De vaste beeldtaal

- Een rustige redactionele illustratie met eenvoudige, gelaagde vormen en subtiele papiertextuur.
- Warm gebroken wit als basis, mosgroen en donkergroen voor de hoofdvormen, beperkt mosterdgeel als accent.
- Eén duidelijke scène of visuele gedachte. Het onderwerp moet ook op een kaart van ongeveer 350 pixels breed werken.
- Genoeg vrije ruimte en een herkenbaar hoofdonderwerp in het centrale deel van het beeld, zodat een uitsnede bruikbaar blijft.
- Zachte diepte door overlap en lichte schaduw; geen glanzende 3D-objecten, neon of fotorealisme.
- Geen tekst, titels, code, leesbare scherminhoud, merken of watermerken in de afbeelding. De titel staat al in de pagina.
- Mensen mogen menselijk en verschillend zijn. Geen standaardfiguur die in elk verhaal dezelfde auteur moet voorstellen.
- Decoratie ondersteunt het onderwerp. Planten, koffiekoppen, laptops en achtergrondbogen zijn geen verplichte vaste set.

De richtkleuren komen uit `site/web/app/main.css`:

| Rol | Kleur |
|---|---|
| Achtergrond | Eggshell `#F0EADC` |
| Hoofdkleur | Moss `#576238` |
| Donkere vormen en lijnen | Forest `#1F2A1A` |
| Klein accent | Mustard `#FFD95D` |

Natuurlijke huidtinten en ingetogen warme neutrale kleuren mogen erbij. Dit zijn richtkleuren voor illustraties,
geen eis dat elke pixel exact een van deze kleurwaarden heeft.

## Elke nieuwe post krijgt drie coveropties

Dit is een vaste afspraak met Maarten:

1. Lees de post en formuleer de kern die het beeld moet ondersteunen.
2. Maak **drie verschillende concepten** binnen de afgesproken beeldstijl. Varieer de scène, metafoor of invalshoek;
   lever geen drie bijna identieke beelden met alleen een andere kleur.
3. Bewaar ze als `docs/visuals/candidates/<slug>/option-01.webp`, `option-02.webp` en `option-03.webp`.
   Noteer er de concepten, prompts en concrete voorstellen voor alt-tekst bij. Deze map blijft lokaal en is genegeerd
   door Git; commit alleen de gekozen `cover.webp` bij de post, geen opties of previews.
4. Toon de drie opties samen aan Maarten. Laat hem kiezen. Kies alleen zelf als hij dat expliciet vraagt.
5. Kopieer de gekozen optie naar `site/content/posts/<post-map>/cover.webp`. Vul `cover.alt` in op basis van wat werkelijk
   zichtbaar is. `images` bevat `cover.webp`; de caption mag de betekenis of context toelichten.
6. Controleer formaat, uitsnede, leesbaarheid op klein formaat, visuele fouten en front matter. Een post is pas
   klaar voor publicatie wanneer ook de coverkeuze gemaakt is.

Een enkele cover die al bestaat, vervangt deze keuze uit drie opties bij een nieuwe post niet. Voor een bestaande
post blijft de huidige cover behouden zolang een vervanging niet gekozen is.

Voor deze uitrol heeft Maarten expliciet gekozen om alle bestaande covers in de goedgekeurde richting te vervangen.
Daarvoor krijgt iedere bestaande post één nieuwe cover. De afspraak met drie opties blijft gelden voor iedere
nieuwe post.

## De drie goedgekeurde voorbeelden

Deze voorbeelden zijn de stijlreferentie voor de uitrol. Ze worden hergebruikt bij de bijbehorende posts.
Het zijn voorbeelden voor **drie verschillende bestaande posts**, niet drie keuzes voor één nieuwe post.

![De eerste drie voorbeelden: een interview, verbonden modules en servers met een monitor](preview.png)

| Onderwerp | Bestand | Wat zichtbaar is / voorstel alt-tekst |
|---|---|---|
| Interviews | [interviews.webp](examples/interviews.webp) | Twee mensen praten aan een tafel met een open notitieboek en een gesloten laptop. |
| Maven dependencies | [maven-dependencies.webp](examples/maven-dependencies.webp) | Groene modules zijn met snoeren verbonden; twee verschillend gevormde uiteinden passen niet op elkaar. |
| Monitoring | [monitoring.webp](examples/monitoring.webp) | Drie kleine servers staan naast een scherm met een signaallijn; één server en een piek zijn geel gemarkeerd. |

De drie voorbeeldbestanden zijn als WebP op 2400×1260 geëxporteerd. Hun gegenereerde bronbeelden zijn 1731×909;
de export schaalt ze naar de bestaande siteconventie. Dat voegt geen nieuwe details toe.

## Prompts en uitrol

De [eerste promptset](prompts.md) beschrijft de gedeelde stijl, de drie voorbeelden en de gerichte correctie op het
monitoringbeeld. Het [uitrolmanifest](rollout-prompts.json) legt de gebruikte prompts, bronformaten en bestemmingen
van de volledige reeks vast. De covers worden met de ingebouwde imagegen-tool gemaakt; WebP-export en maatcontrole
gebeuren met Java. Er is geen Python-tooling aan de repository toegevoegd.

Alle covers worden als `cover.webp` op 2400×1260 geëxporteerd. Dat is het formaat voor de site, niet noodzakelijk
de oorspronkelijke resolutie van het gegenereerde beeld. Een export naar meer pixels voegt geen details toe.
Controleer de bronformaten in het manifest wanneer een hogere resolutie nodig is.

Gebruik bij volgende beelden een gekozen voorbeeld uitsluitend als stijlreferentie. Neem niet onbedoeld ook de
planten, meubels of compositie uit dat voorbeeld over. Vergelijk iedere reeks op kleur, textuur, onderwerp,
contrast en detailniveau voordat ze aan de gebruiker wordt voorgelegd.

Bij iedere vervanging worden ook de concrete alt-tekst en eventuele caption nagekeken en de afbeeldingschecks
uitgevoerd. De posttitels, slugs en adressen blijven behouden. De volledige reeks wordt samen beoordeeld op
herkenbaarheid en samenhang, ook op klein formaat. Mergen en publiceren volgen pas na de beoordeling van de PR.
