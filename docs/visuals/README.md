# Beeldstijl van casteels.dev

De richting voor nieuwe covers: rustige redactionele illustraties in de kleuren van de blog. Deze eerste verkenning
bevat drie voorbeelden voor bestaande onderwerpen. Ze vervangen de gepubliceerde covers nog niet.

![Drie voorbeeldcovers: een interview, verbonden modules en servers met een monitor](preview.png)

## Wat de bestaande covers laten zien

Alle 20 bestaande covers zijn 2400×1260 pixels. De verschillen zitten in de beeldtaal: fotografie, realistische
illustraties, cartoons, abstracte beelden en eenvoudige diagrammen staan naast elkaar. Een aantal oudere beelden
bevat gegenereerde woorden of interfaces die op klein formaat moeilijk leesbaar zijn.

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

De richtkleuren komen uit `web/app/main.css`:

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
   Noteer er de concepten, prompts en concrete voorstellen voor alt-tekst bij.
4. Toon de drie opties samen aan Maarten. Laat hem kiezen. Kies alleen zelf als hij dat expliciet vraagt.
5. Kopieer de gekozen optie naar `content/posts/<post-map>/cover.webp`. Vul `cover.alt` in op basis van wat werkelijk
   zichtbaar is. `images` bevat `cover.webp`; de caption mag de betekenis of context toelichten.
6. Controleer formaat, uitsnede, leesbaarheid op klein formaat, visuele fouten en front matter. Een post is pas
   klaar voor publicatie wanneer ook de coverkeuze gemaakt is.

Een enkele cover die al bestaat, vervangt deze keuze uit drie opties bij een nieuwe post niet. Voor een bestaande
post blijft de huidige cover behouden zolang een vervanging niet gekozen is.

## Drie voorbeelden van de richting

Dit zijn voorbeelden voor **drie verschillende bestaande posts**, niet drie keuzes voor één nieuwe post.

| Onderwerp | Bestand | Wat zichtbaar is / voorstel alt-tekst |
|---|---|---|
| Interviews | [interviews.webp](examples/interviews.webp) | Twee mensen praten aan een tafel met een open notitieboek en een gesloten laptop. |
| Maven dependencies | [maven-dependencies.webp](examples/maven-dependencies.webp) | Groene modules zijn met snoeren verbonden; twee verschillend gevormde uiteinden passen niet op elkaar. |
| Monitoring | [monitoring.webp](examples/monitoring.webp) | Drie kleine servers staan naast een scherm met een signaallijn; één server en een piek zijn geel gemarkeerd. |

De bestanden zijn als WebP op 2400×1260 geëxporteerd. De gegenereerde bronbeelden zijn 1731×909; de export schaalt
ze naar de bestaande siteconventie. Dat voegt geen nieuwe details toe. De finale bestanden
zijn opnieuw geopend en gecontroleerd. De oorspronkelijke covers en hun adressen zijn in deze branch ongewijzigd.

## Prompts en verdere uitrol

De [promptset](prompts.md) beschrijft de gedeelde stijl, de drie onderwerpen en de gerichte correctie op het
monitoringbeeld. De voorbeelden zijn met de ingebouwde imagegen-tool gemaakt; WebP-export en maatcontrole gebeurden
met Java. Er is geen Python-tooling aan de repository toegevoegd.

Gebruik bij volgende beelden een gekozen voorbeeld uitsluitend als stijlreferentie. Neem niet onbedoeld ook de
planten, meubels of compositie uit dat voorbeeld over. Vergelijk iedere reeks op kleur, textuur, onderwerp,
contrast en detailniveau voordat ze aan de gebruiker wordt voorgelegd.

Een verdere vervanging van bestaande covers gebeurt na beoordeling van deze voorbeelden. Bij iedere gekozen
vervanging worden ook de concrete alt-tekst en eventuele caption nagekeken en de afbeeldingschecks uitgevoerd.
Titels en slugs veranderen daarvoor niet.
