---
title: "Traefik in mijn homelab: één ingang is nog geen overzicht"
description: "Waarom ik alle diensten in mijn homelab achter Traefik zet, wat dat oplost en waarom één ingang nog niet betekent dat je weet wat er achter zit."
summary: "Alles in mijn homelab komt binnen via Traefik. Dat maakt certificaten en routes eenvoudiger, maar het gaf me niet vanzelf overzicht. Over wat één ingang wel en niet oplost."
author: "Maarten"
date: 2027-01-13
lastmod: 2027-01-13
slug: "202701-traefik-in-mijn-homelab"
draft: true
tags: [homelab]
cover:
  image: "cover.webp"
  alt: "Tijdelijke cover: een effen leigrijs vlak met de werktitel van deze post in witte letters"
images: ["cover.webp"]
---

> **Werkversie: outline.** De vragen om dit uit te schrijven staan in de pull request. Titel, beschrijving,
> samenvatting en cover zijn voorlopig.

Opening: Een herkenbare situatie: een dienst die niet bereikbaar is, en de vraag of het aan de dienst, de route of het certificaat ligt.

## Waarom alles via één ingang loopt

- Voor Traefik: welke situatie, welke poorten en certificaten per dienst.
- Wat één reverse proxy concreet eenvoudiger maakt.

## Hoe een dienst bij Traefik terechtkomt

- Routes en middlewares naast de Compose-stack van de dienst (zie de GitOps-post).
- Certificaten: hoe ze aangevraagd en vernieuwd worden.

## Waar het overzicht ontbrak

- Het concrete moment waarop bleek dat één ingang nog geen overzicht is.
- Configuratie verspreid over stacks, het dashboard dat wel toont wat er is, maar niet waarom.

## Hoe ik dat nu aanpak

- Conventies voor namen en routes, wat er in de repo staat, wat gemonitord wordt.

## Wat blijft hangen

- Rustige synthese: een ingang is infrastructuur, overzicht is een gewoonte.
