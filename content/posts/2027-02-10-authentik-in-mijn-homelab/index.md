---
title: "Authentik in mijn homelab: waarom centrale toegang rust brengt"
description: "Waarom ik ook in een kleine homelab-setup één centrale plek voor aanmelden wil, hoe Authentik daarin past en wat het kost."
summary: "Elke dienst met zijn eigen login en zijn eigen wachtwoord: in een homelab sluipt dat er snel in. Met Authentik kwam er één plek om toegang te regelen. Dat brengt rust, maar ook een nieuw onderdeel dat moet blijven werken."
author: "Maarten"
date: 2027-02-10
lastmod: 2027-02-10
slug: "202702-authentik-in-mijn-homelab"
draft: true
tags: [homelab]
cover:
  image: "cover.webp"
  alt: "Tijdelijke cover: een effen leigrijs vlak met de werktitel van deze post in witte letters"
images: ["cover.webp"]
---

> **Werkversie: outline.** De vragen om dit uit te schrijven staan in de pull request. Titel, beschrijving,
> samenvatting en cover zijn voorlopig.

Opening: Het aantal logins en wachtwoorden in de homelab voor Authentik, en het moment waarop dat begon te wringen.

## Elke dienst zijn eigen deur

- De situatie voor Authentik.

## Waarom één plek voor toegang

- Gebruikers, MFA, wie mag wat; ook voor huisgenoten?

## Hoe Authentik ingeplugd zit

- OIDC voor diensten die het kunnen (zoals Grafana, zie de secrets-post).
- Forward auth via Traefik voor diensten die het niet kunnen.

## Wat het kost

- Extra complexiteit, een onderdeel dat altijd moet werken, wat als Authentik zelf down is.

## Overkill voor een kleine setup?

- Eerlijke afweging en rustige synthese.
