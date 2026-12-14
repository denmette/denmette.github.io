---
title: "Mijn JSON-LD-instructies waren te stellig"
description: "Met JSON-LD kan je informatie over mensen, artikelen en websites verbinden. Waarom ik dat nuttig blijf vinden en mijn instructies toch moest herzien."
summary: "Een auteur op een blog en een host bij een podcast kunnen dezelfde persoon zijn. JSON-LD helpt om zulke verbanden expliciet te maken. Ik leg uit waarom dat nuttig is, waar mijn eerdere instructies te streng waren en hoe de nieuwe skill daarbij helpt."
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

Op mijn blog ben ik de auteur van artikelen. Op de website van JCast ben ik een van de hosts. Voor wie mij kent, is dat verband vanzelfsprekend. Voor software zijn het eerst afzonderlijke pagina’s met een naam erop.

Met JSON-LD kan ik expliciet beschrijven over welke persoon het gaat en hoe die verbonden is met een artikel of een podcast. Dat vind ik nog altijd interessant. Het maakt informatie op het web beter bruikbaar buiten de pagina waarop ze staat.

In [mijn eerdere walkthrough over JSON-LD](/posts/202601-jsonld-is-geen-seo-truc/) deelde ik daarom ook een instructiebestand voor een AI-assistent. Dat moest helpen om zulke beschrijvingen op te stellen. Tijdens de cleanup van deze website heb ik dat bestand opnieuw bekeken. Zou ik met die instructies vandaag nog krijgen wat ik bedoelde?

Op een paar belangrijke punten was het antwoord nee. Ik had keuzes voor mijn eigen website opgeschreven alsof ze algemene regels waren. Daarom heb ik de instructies herwerkt en er ook een herbruikbare skill van gemaakt: een werkinstructie die een AI-assistent bij dit soort taken kan gebruiken.

{#note title="JSON-LD, kort uitgelegd"}
[JSON-LD](https://www.w3.org/TR/json-ld11/?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202612-jsonld-instructies-herzien) staat voor JavaScript Object Notation for Linked Data. Het is een tekstformaat waarmee je gegevens en hun relaties voor software beschrijft. Schema.org levert daarvoor gedeelde begrippen, zoals een persoon (`Person`), een blogartikel (`BlogPosting`) en de auteur ervan (`author`).
{/note}

## Waarom ik die informatie wil verbinden

Een gewone link brengt je naar een andere pagina. Met Linked Data kan je ook beschrijven wat het verband is: deze persoon schreef dit artikel, of deze aflevering hoort bij deze podcast.

Daarvoor geef je iets een vaste identifier: een herkenningsadres. In mijn geval is `https://casteels.dev/#person-maarten-casteels` de identifier voor mij als persoon. Andere beschrijvingen kunnen naar diezelfde persoon verwijzen, ook vanaf een andere website. Een *graph* is het geheel van die beschreven dingen en hun verbindingen.

Een toepassing die de gegevens leest, kan zo bijvoorbeeld artikelen en podcastoptredens bij dezelfde persoon samenbrengen. Ze hoeft dat verband dan niet alleen uit namen en lopende tekst af te leiden. Dat is een mogelijke toepassing; ik beweer niet dat iedere zoekmachine die koppeling automatisch maakt.

JSON-LD is een manier om zulke Linked Data te publiceren. Bij [Linked Open Data](https://5stardata.info/en/?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202612-jsonld-instructies-herzien) hoort daar ook een open licentie bij, zodat anderen weten dat ze de gegevens mogen hergebruiken. Publiek leesbaar betekent niet vanzelf vrij herbruikbaar.

Voor mij zit daar de waarde: informatie krijgt een betekenis die ook buiten mijn eigen website bruikbaar kan zijn. Een bijzondere weergave in Google kan een toepassing zijn, maar is geen voorwaarde om die beschrijving nuttig te vinden.

Juist daarom wil ik de instructies goed krijgen. Te strenge regels kunnen een verkeerde beschrijving opleveren, ook als het resultaat er technisch verzorgd uitziet.

## Mijn basisgraph was een keuze, geen verplicht vertrekpunt

In de vorige post stelde ik een combinatie van `Organization`, `WebSite` en `WebPage` voor als basis die losse brokken voorkomt. Voor de inrichting van mijn eigen site was dat de gekozen structuur. Daaruit volgt niet dat iedere persoonlijke website een organisatie nodig heeft.

Een persoon kan zelf de uitgever zijn. Als de inhoud geen organisatie onderbouwt, hoort een instructiebestand er ook geen te verzinnen om een voorbeeldgraph compleet te maken.

Wat ik had moeten vragen, was: welke entiteiten zijn hier werkelijk aanwezig en welke relaties helpen om deze pagina te beschrijven? Dan volgt de structuur uit de inhoud. Mijn oude instructies stuurden te snel naar een vooraf gekozen antwoord.

Dat betekent overigens niet dat ik alle bestaande identifiers van deze site zomaar vervang. Ze worden al gebruikt door de code die de JSON-LD opbouwt — de renderer — en door de tests. Zo'n wijziging verdient een eigen afweging en een controle van de verwijzingen. Een generiek voorbeeld is geen migratieplan.

## Een relatie hoeft niet van twee kanten gepubliceerd te zijn

De vorige post bevat de tussentitel “Maar een relatie werkt pas als beide kanten ze erkennen”. Die formulering moet ik rechtzetten.

Ik kan op mijn blog vermelden dat ik bij JCast hoor, ook wanneer de podcastwebsite mij niet vermeldt. Met `memberOf` leg ik dat lidmaatschap vast als een verwijzing naar de organisatie. Die verwijzing is niet automatisch ongeldig omdat de andere site geen overeenkomstige `member` publiceert. De organisatie hoeft ook niet volledig in mijn eigen graph uitgeschreven te worden.

Beide sites kunnen dezelfde relatie beschrijven. Dat kan extra context geven, maar het is geen technische voorwaarde voor de eenzijdige verwijzing. En ook met overeenstemmende identifiers kan ik niet beloven hoe een zoekmachine die informatie samenbrengt.

De bruikbare les uit de vorige post blijft dat je zorgvuldig moet omgaan met identiteit en relaties. Mijn fout was om daar een extra geldigheidsvoorwaarde van te maken.

## Ik vermengde drie verschillende controles

Bij het nalezen van de instructies hielp het om drie vragen uit elkaar te halen:

1. Is de JSON-LD technisch leesbaar en zijn de begrippen van Schema.org juist gebruikt?
2. Worden de beschreven feiten ondersteund door de pagina en de beschikbare bronnen?
3. Voldoet de beschrijving aan de actuele voorwaarden van de toepassing waarvoor ik ze maak?

Een parser, die controleert of de tekst als JSON te lezen is, beantwoordt slechts een deel van de eerste vraag. Die merkt niet dat ik een organisatie heb verzonnen of een verkeerde rol aan iemand geef. Een test in mijn eigen project bewijst evenmin dat Google een bepaald zoekresultaat zal tonen.

Mijn oude bestand noemde bijvoorbeeld een minimumset voor artikelen. Als projectafspraak kan zo'n set nuttig zijn. Het is geen universele Schema.org-regel. De [Article-documentatie van Google](https://developers.google.com/search/docs/appearance/structured-data/article?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202612-jsonld-instructies-herzien) noemt op het moment van deze review aanbevolen eigenschappen en geen verplichte eigenschappen. Voor andere zoekfuncties gelden andere voorwaarden.

Ondersteuning kan ook verdwijnen. Google heeft het [sitelinkszoekvak in november 2024 verwijderd](https://developers.google.com/search/blog/2024/10/sitelinks-search-box?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202612-jsonld-instructies-herzien). Een `SearchAction` kan nog modelinformatie bevatten, maar levert dat zoekvak niet meer op. Dat verschil wil ik in instructies expliciet maken.

## Ook een rol moet naar iemand wijzen

Een ander aandachtspunt kwam uit de bestaande renderer. Daar bevat een lidmaatschap een `Role` met een `roleName`, maar wijst die rol niet expliciet naar de betreffende persoon.

De [voorbeelden bij Schema.org Role](https://schema.org/Role?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202612-jsonld-instructies-herzien) laten zien hoe de relatie via de rol naar de deelnemer doorloopt. Bij een gekwalificeerd lidmaatschap is dat bijvoorbeeld `Organization.member → Role.member → Person`. Alleen een rolnaam vertelt nog niet wie de rol vervult.

Dat is een apart verbeterpunt voor de implementatie. De herwerking van de instructies heeft mijn sitegraph niet automatisch veranderd. Ik wil kunnen beoordelen welke wijziging de uitleg verbetert en welke wijziging de gegenereerde metadata aanpast.

## Waarom er nu ook een skill is

Het oorspronkelijke bestand werkte als een grote opdracht: volg deze regels en lever een graph op. Maar bij een bestaande website wil ik vaak eerst een beoordeling. Misschien is de beste uitkomst een kleine correctie of helemaal geen nieuwe markup.

Die skill helpt om Linked Data op te stellen of na te kijken zonder iedere website dezelfde structuur op te leggen. Ze begint bij de vraag en de bestaande beschrijvingen. Ze laat de renderer, de inhoud, de identifiers en de projecttests meewegen. Daarna volgt het onderscheid tussen fouten, ontbrekend bewijs, voorwaarden van een consument en optionele verbeteringen.

Een opdracht kan bijvoorbeeld zijn:

> Beoordeel de JSON-LD van deze pagina en de renderer die ze genereert. Behoud bestaande identifiers. Leg uit welke bevindingen fouten zijn en welke alleen relevant zijn voor de gevraagde zoekfunctie. Stel wijzigingen voor voordat je de uitvoer aanpast.

Het bestand heet `SKILL.md` en beschrijft die werkwijze. In een omgeving die zulke skills ondersteunt, kan de agent ze als herbruikbare instructie gebruiken. De skill is geen automatisch controleprogramma en garandeert niet dat een AI-assistent iedere keer hetzelfde oordeel geeft. Een andere bestandsnaam geeft AI geen betere kennis van mijn domein.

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

Ik wil nog steeds herkenbaar beschrijven wie een artikel schreef, welke podcast erbij hoort en hoe die informatie samenhangt. Die mogelijkheid om gegevens over websites heen te verbinden blijft de reden om JSON-LD te gebruiken.

Maar ik zou mijn eigen inrichting minder snel tot regel verheffen. Eerst bekijken wat de website werkelijk beschrijft. Dan vaststellen voor wie de data bedoeld is. En pas daarna bepalen welke structuur en controles daarbij passen.

Dat is ook de belangrijkste verandering in de instructies: ze moeten helpen om een keuze te beoordelen, zonder het antwoord vooraf al vast te leggen.
