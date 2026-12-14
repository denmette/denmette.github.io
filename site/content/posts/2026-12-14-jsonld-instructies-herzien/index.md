---
title: "Mijn JSON-LD-instructies waren te stellig"
description: "Bij het herbekijken van mijn JSON-LD-instructies bleken eigen keuzes algemene regels geworden. Wat ik corrigeer en hoe een herbruikbare skill daarbij helpt."
summary: "Een vaste basisgraph, wederzijdse relaties en verplichte velden: mijn eerdere uitleg was op punten te stellig. Ik leg uit wat verkeerd zat, wat bruikbaar blijft en waarom ik de instructies heb herwerkt tot een gerichte reviewskill."
author: "Maarten"
date: 2026-12-14
lastmod: 2026-12-14
slug: "202612-jsonld-instructies-herzien"
draft: true
tags: ["webontwikkeling"]
cover:
  image: "cover.webp"
  alt: "In een open notitieboek staan twee groene netwerkdiagrammen; een hand tekent rechts met een geel potlood en een vergrootglas ligt bij de vouw."
images: ["cover.webp"]
---

Tijdens de cleanup van deze website kwam ik opnieuw bij mijn JSON-LD-instructiebestand terecht. Het bestand staat gelinkt in [mijn eerdere walkthrough over JSON-LD](/posts/202601-jsonld-is-geen-seo-truc/). De vraag was eenvoudig: zou ik met die instructies vandaag nog krijgen wat ik bedoelde?

Op een paar belangrijke punten was het antwoord nee.

Ik had keuzes voor mijn eigen website opgeschreven alsof ze algemene regels waren. In de blogpost stond bovendien dat een relatie pas werkt wanneer beide websites ze erkennen. Dat is te stellig. Wie mijn uitleg volgde, kon daardoor een uitgebreider model bouwen dan nodig of denken dat geldige verwijzingen onvolledig waren.

Daarom heb ik het bestand herbekeken en een herbruikbare skill gemaakt. Eerst wil ik uitleggen wat er verkeerd zat. Een nieuwe download alleen corrigeert de oude uitleg niet.

## JSON-LD in het kort

JSON-LD is een manier om gegevens en hun relaties in JSON te beschrijven. Op een website staat die informatie meestal in een `script`-blok naast de zichtbare inhoud. Zo kan een machine bijvoorbeeld herkennen dat een pagina een artikel bevat, wie de auteur is en naar welke persoon een identifier verwijst.

Schema.org levert daarvoor een gedeelde woordenschat, met types zoals `Person` en `BlogPosting` en eigenschappen zoals `author`. JSON-LD is het formaat; Schema.org geeft de gebruikte begrippen hun betekenis. Zoekmachines kunnen die informatie gebruiken, maar geldige markup garandeert geen bijzondere weergave in de zoekresultaten.

## Mijn basisgraph was een keuze, geen verplicht vertrekpunt

In de vorige post stelde ik een combinatie van `Organization`, `WebSite` en `WebPage` voor als basis die losse brokken voorkomt. Voor de inrichting van mijn eigen site was dat de gekozen structuur. Daaruit volgt niet dat iedere persoonlijke website een organisatie nodig heeft.

Een persoon kan zelf de uitgever zijn. Als de inhoud geen organisatie onderbouwt, hoort een instructiebestand er ook geen te verzinnen om een voorbeeldgraph compleet te maken.

Wat ik had moeten vragen, was: welke entiteiten zijn hier werkelijk aanwezig en welke relaties helpen om deze pagina te beschrijven? Dan volgt de structuur uit de inhoud. Mijn oude instructies stuurden te snel naar een vooraf gekozen antwoord.

Dat betekent overigens niet dat ik alle bestaande identifiers van deze site zomaar vervang. Ze worden al gebruikt door de renderer en de tests. Zo'n wijziging verdient een eigen afweging en een controle van de verwijzingen. Een generiek voorbeeld is geen migratieplan.

## Een relatie hoeft niet van twee kanten gepubliceerd te zijn

De vorige post bevat de tussentitel “Maar een relatie werkt pas als beide kanten ze erkennen”. Die formulering moet ik rechtzetten.

Met `memberOf` kan ik naar een organisatie op een andere website verwijzen. Die verwijzing is niet automatisch ongeldig omdat de andere site geen overeenkomstige `member` publiceert. De organisatie hoeft ook niet volledig in mijn eigen graph uitgeschreven te worden.

Beide sites kunnen dezelfde relatie beschrijven. Dat kan extra context geven, maar het is geen technische voorwaarde voor de eenzijdige verwijzing. En ook met overeenstemmende identifiers kan ik niet beloven hoe een zoekmachine die informatie samenbrengt.

De bruikbare les uit de vorige post blijft dat je zorgvuldig moet omgaan met identiteit en relaties. Mijn fout was om daar een extra geldigheidsvoorwaarde van te maken.

## Ik vermengde drie verschillende controles

Bij het nalezen van de instructies hielp het om drie vragen uit elkaar te halen:

1. Is de JSON-LD syntactisch correct en past het gebruik van types en eigenschappen bij Schema.org?
2. Worden de beschreven feiten ondersteund door de pagina en de beschikbare bronnen?
3. Voldoet de markup aan de actuele voorwaarden van de toepassing waarvoor ik ze maak?

Een parser beantwoordt slechts een deel van de eerste vraag. Die merkt niet dat ik een organisatie heb verzonnen of een verkeerde rol aan iemand geef. Een test in mijn eigen project bewijst evenmin dat Google een bepaald zoekresultaat zal tonen.

Mijn oude bestand noemde bijvoorbeeld een minimumset voor artikelen. Als projectafspraak kan zo'n set nuttig zijn. Het is geen universele Schema.org-regel. De [Article-documentatie van Google](https://developers.google.com/search/docs/appearance/structured-data/article?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202612-jsonld-instructies-herzien) noemt op het moment van deze review aanbevolen eigenschappen en geen verplichte eigenschappen. Voor andere zoekfuncties gelden andere voorwaarden.

Ondersteuning kan ook verdwijnen. Google heeft het [sitelinkszoekvak in november 2024 verwijderd](https://developers.google.com/search/blog/2024/10/sitelinks-search-box?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202612-jsonld-instructies-herzien). Een `SearchAction` kan nog modelinformatie bevatten, maar levert dat zoekvak niet meer op. Dat verschil wil ik in instructies expliciet maken.

## Ook een rol moet naar iemand wijzen

Een ander aandachtspunt kwam uit de bestaande renderer. Daar bevat een lidmaatschap een `Role` met een `roleName`, maar wijst die rol niet expliciet naar de betreffende persoon.

De [voorbeelden bij Schema.org Role](https://schema.org/Role?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202612-jsonld-instructies-herzien) laten zien hoe de relatie via de rol naar de deelnemer doorloopt. Bij een gekwalificeerd lidmaatschap is dat bijvoorbeeld `Organization.member → Role.member → Person`. Alleen een rolnaam vertelt nog niet wie de rol vervult.

Dat is een apart verbeterpunt voor de implementatie. De herwerking van de instructies heeft mijn sitegraph niet automatisch veranderd. Ik wil kunnen beoordelen welke wijziging de uitleg verbetert en welke wijziging de gegenereerde metadata aanpast.

## Waarom er nu ook een skill is

Het oorspronkelijke bestand werkte als een grote opdracht: volg deze regels en lever een graph op. Maar bij een bestaande website wil ik vaak eerst een beoordeling. Misschien is de beste uitkomst een kleine correctie of helemaal geen nieuwe markup.

De nieuwe skill begint daarom bij de vraag en de bestaande uitvoer. Ze laat de renderer, de inhoud, de identifiers en de projecttests meewegen. Daarna volgt het onderscheid tussen fouten, ontbrekend bewijs, voorwaarden van een consument en optionele verbeteringen.

Een opdracht kan bijvoorbeeld zijn:

> Beoordeel de JSON-LD van deze pagina en de renderer die ze genereert. Behoud bestaande identifiers. Leg uit welke bevindingen fouten zijn en welke alleen relevant zijn voor de gevraagde zoekfunctie. Stel wijzigingen voor voordat je de uitvoer aanpast.

Het bestand heet `SKILL.md` en beschrijft die werkwijze. In een omgeving die zulke skills ondersteunt, kan de agent ze als herbruikbare instructie gebruiken. De skill bevat geen validator en maakt de beoordeling niet deterministisch. Een andere bestandsnaam geeft AI geen betere kennis van mijn domein.

Voor de vaste afspraken van deze site blijven de bestaande tests nodig. Voor actuele zoekfuncties blijven de primaire documentatie en een passende validatiedienst nodig. En iemand moet nog steeds beoordelen of de inhoud klopt.

## Oud, herzien en herbruikbaar

Ik publiceer de bestanden apart, zodat duidelijk blijft wat je bekijkt:

- [De oorspronkelijke instructies](https://gist.github.com/denmette/b0cbcbbb644332024af8ece08de44663), als historische versie bij de vorige post. Gebruik die niet als actueel advies.
- [De herziene instructies](https://gist.github.com/denmette/512d901748bd94713f6013f0fbf9b0ba), als vervanger voor wie een zelfstandig instructiebestand gebruikt.
- [De JSON-LD-reviewskill](https://gist.github.com/denmette/d2de83c5b05f0d45c7d92a597fb9cfac), voor wie deze werkwijze als skill wil gebruiken.

Voor Codex kan je de skillgist bijvoorbeeld klonen naar een eigen skillmap:

```sh
git clone https://gist.github.com/d2de83c5b05f0d45c7d92a597fb9cfac.git ~/.codex/skills/jsonld-review
```

Doe dat alleen als die map nog niet bestaat en lees de instructies voordat je ze gebruikt. Andere agents kunnen een andere installatieplaats of werkwijze hebben. Het oude downloadpad blijft beschikbaar, maar bevat voortaan de herziene instructies; de historische versie staat in de eerste gist.

Bij deze review zijn de JSON-voorbeelden geparset en is de structuur van de skill gecontroleerd. De werkwijze is ook nagekeken op een persoonlijke site zonder organisatie, bestaande identifiers en een lidmaatschap met een rol. Dat is geen onafhankelijke evaluatie van alle mogelijke agentantwoorden. De externe Schema.org Validator en Google Rich Results Test zijn bij deze review niet uitgevoerd.

## Wat ik nu anders zou doen

Ik zou opnieuw beginnen met de entiteiten en hun relaties. Dat deel van de vorige post blijft overeind.

Maar ik zou mijn eigen inrichting minder snel tot regel verheffen. Eerst bekijken wat de website werkelijk beschrijft. Dan vaststellen voor wie de data bedoeld is. En pas daarna bepalen welke structuur en controles daarbij passen.

Dat is ook de belangrijkste verandering in de instructies: ze moeten helpen om een keuze te beoordelen, zonder het antwoord vooraf al vast te leggen.
