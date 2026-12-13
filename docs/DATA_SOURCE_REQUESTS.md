# Data source requests: contacts, trial and price

State: written on 2026-12-13 for the owner. No request has been sent yet.

The app needs tyre size, wheel bolt count, wheel bolt torque and tyre pressure
per vehicle. NHTSA vPIC returns none of them. These four vendors sell the data.
Every contact below was read on the vendor's own page on 2026-12-13.

## Contacts

| Vendor | Data product | Contact | Trial |
| --- | --- | --- | --- |
| TecAlliance GmbH, Ismaning | TecRMI (repair and maintenance data), TecDoc | Sales form: <https://www.tecalliance.net/contact-tecdoc> · TecRMI support: `support.wkh@tecalliance.net`, +49 2203 2020 2408 · TecDoc support: `support.cgn@tecalliance.net`, +49 2203 2020 2400 | Free 14 days on a first order of a package ([GTC](https://dwnld.aws.tecalliance.com/GTC/GTC-EN.pdf) §4.4.3); minimum contract term one year |
| Autodata (Solera), Germany | Service & Maintenance, Diagnostic & Repair | `deutschland@autodata-group.com`, +49 30 83 79 78 05 · global sales `sales@autodata.co.uk` | 14 days for €9.99, then a 12-month contract that renews by itself |
| HaynesPro (Infopro Digital Automotive) | WorkshopData | `info@haynespro.com`, +31 35 603 6270 (Leusden) · +49 7141 503 9003 (Kornwestheim) | Free trial for new customers, opened by a distributor |
| Hella Gutmann Solutions GmbH, Ihringen | HGS Data, macsData | `info@hella-gutmann.com`, +49 7668 9900-0 · service +49 7668 9900-888 · form <https://hella-gutmann.com/de/kontakt> | Not published; ask the sales desk |

Two more ways exist, and both are slower:

- A manufacturer portal, for example BMW AOS or Mercedes XENTRY WIS. Those
  portals are made for one brand and one workshop, not for an app.
- The workshop's own journal. It costs nothing and needs no contract, but it
  only covers the cars the workshop has seen.

## Can it be free with advertising in the app?

No vendor publishes a free tier with advertising. All four sell a licence, and
three of them state a 12-month minimum term. An advertising or sponsorship
deal is possible only as a negotiation with the vendor. Ask for it in the same
message, as one option among the paid ones. Do not expect it as a standard
offer, and do not promise the owner's customers a free app before the answer
arrives.

Also asked in the message: whether a licence may show the values inside a
third-party app, and whether the price is per workshop or per app user. The
TecAlliance contract FAQ says that use outside the licensed environment needs
prior agreement.

## Ready message (German)

> Betreff: Anfrage Datenlizenz für eine Werkstatt-App — Testzeitraum und Preis
>
> Guten Tag,
>
> ich baue eine Android-App für Reifenwerkstätten. Der Monteur liest die
> Fahrgestellnummer, die App zeigt danach Reifengröße, Anzahl der Radbolzen,
> Anzugsdrehmoment und Reifendruck für dieses Fahrzeug. Die Daten sollen auf
> dem Gerät gespeichert und offline angezeigt werden.
>
> Bitte senden Sie mir:
> 1. die Möglichkeit eines Testzugangs, damit ich 20 bis 30 Fahrzeuge prüfen kann;
> 2. den Preis pro Werkstatt und pro Nutzer, monatlich und jährlich;
> 3. die Vertragslaufzeit und die Kündigungsfrist;
> 4. ob die Werte in einer fremden App angezeigt werden dürfen und ob dafür
>    eine API oder ein Datenpaket nötig ist.
>
> Eine zweite Frage: Gibt es ein Modell ohne Lizenzgebühr, bei dem Ihr
> Firmenlogo oder Ihre Werbung in der App erscheint? Wenn ja, senden Sie mir
> bitte die Bedingungen.
>
> Mit freundlichen Grüßen
> Valerii Dubkoff, WMP

## Ready message (English)

> Subject: Data licence for a workshop app — trial period and price
>
> Hello,
>
> I am building an Android app for tyre workshops. The mechanic reads the VIN,
> and the app then shows the tyre size, the number of wheel bolts, the bolt
> torque and the tyre pressure for that vehicle. The values are stored on the
> device and shown offline.
>
> Please send me:
> 1. a trial access, so I can check 20 to 30 vehicles;
> 2. the price per workshop and per user, monthly and yearly;
> 3. the contract term and the notice period;
> 4. whether the values may be shown inside a third-party app, and whether
>    that needs an API or a data package.
>
> A second question: is there a model without a licence fee, where your logo or
> advertising appears in the app? If so, please send me the conditions.
>
> Kind regards
> Valerii Dubkoff, WMP

## How to send it

1. Send the German text to TecAlliance, Autodata Germany and Hella Gutmann.
   Send the English text to HaynesPro.
2. Do not send a VIN, a customer name or a plate in the first message. The
   trial decides whether the data is right.
3. Keep every answer in one place: vendor, date, trial period, price, term,
   and the person who answered.
4. Test with 20 to 30 real vehicles from the workshop before any contract.
   Compare the values with the sticker on the car and the manufacturer
   document. A wrong torque damages bolts and rims.

## What the app does with a licence

The values land in the same table as manual entry (`wheel_specs`), with the
vendor name and the retrieval date in the source note. The domain does not
change: one row per make, model and year, append-only, a missing number stays
`NULL`.
