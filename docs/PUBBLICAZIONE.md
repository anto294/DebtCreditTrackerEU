# Checklist per Google Play

Appunti basati sul codice attuale. Le regole di Play cambiano: verificare in Play Console.

## Da fare
- [ ] Completare `docs/PRIVACY.md` e pubblicarla a un indirizzo web; inserire il link in Play Console.
- [ ] Creare la chiave di firma (upload key) e attivare Play App Signing. `-PfirmaDebug` serve solo per prove locali.
- [ ] Generare l'AAB: `./gradlew bundleRelease`.
- [ ] Scegliere l'`applicationId` definitivo (non si può cambiare dopo la pubblicazione).
- [ ] Preparare scheda dello store (it, en), screenshot, icona 512x512.
- [ ] Compilare la dichiarazione sulle funzionalità finanziarie: l'app non eroga né intermedia prestiti,
      registra solo dati inseriti dall'utente.
- [ ] Classificazione dei contenuti e pubblico di destinazione.

## Sicurezza dei dati (bozza)
- Nessun permesso `INTERNET`, nessun SDK di analisi o pubblicità: lo sviluppatore non raccoglie né condivide dati.
- `android:allowBackup="true"`: il backup di sistema può includere il database. Decidere se tenerlo
  (comodo nel cambio telefono) o escludere il database in `res/xml/data_extraction_rules.xml` e `backup_rules.xml`.
- I file esportati non sono cifrati e sono creati solo su richiesta dell'utente.

## Prima di ogni rilascio
- [ ] `testDebugUnitTest` e `connectedDebugAndroidTest` (disinstalla l'app dal dispositivo di test).
- [ ] Provare la build release: avvio, salvataggio, impostazioni, notifiche, backup e ripristino, blocco.
- [ ] Provare un aggiornamento sopra la versione precedente per verificare le migrazioni del database.
