# SCP-001 Il Guardiano del Cancello (Forge 1.20.1)

Mod con una boss fight a tre fasi. Il modello, le texture e gli effetti sono generati dal codice.

## Come ottenere il .jar senza installare nulla

1. Crea un nuovo repository **pubblico** su GitHub (es. `scp001-forge`).
2. Clicca **Add file > Upload files** e trascina dentro tutti i file di questa cartella:
   `build.gradle`, `gradle.properties`, `settings.gradle`, `README.md`, la cartella `src`
   e la cartella nascosta `.github`.
   Se la cartella `.github` non si carica, creala a mano con **Add file > Create new file**
   scrivendo come nome `.github/workflows/build.yml` e incollandoci il contenuto.
3. Apri la scheda **Actions**: la compilazione parte da sola. Aspetta la spunta verde
   (la prima volta scarica Forge e ci mette parecchi minuti).
4. Apri l'esecuzione conclusa e scarica l'allegato **gateguardian-jar**.
5. Dentro lo ZIP c'e' `gateguardian-1.0.0.jar`. Estrailo.

Se la compilazione diventa rossa, apri lo step fallito e copia le righe di errore.

## Installazione in Minecraft

1. Forge 1.20.1: scarica l'**Installer** dal canale **Recommended** e scegli "Install client".
2. Apri la cartella di Minecraft: `Win + R`, scrivi `%appdata%\.minecraft`, Invio.
3. Copia il `.jar` nella cartella `mods` (creala se manca).
4. Avvia il profilo Forge 1.20.1 dal launcher.

## Evocare il boss

Sono richiesti i comandi attivi e la modalita' Sopravvivenza, perche' in Creativa il boss non attacca.

```
/summon gateguardian:gate_guardian
```

In alternativa l'uovo di evocazione e' nella scheda Creativa "Uova di evocazione",
e la Spada Infuocata si trova nella scheda "Combattimento".

## Cosa fa il boss

- **Fase I (100-66%)**: combatte a terra, fendenti ad arco e onde di fuoco a raggiera.
- **Fase II (66-33%)**: si alza in volo con quattro ali, scatta contro il giocatore e
  fa piovere pilastri di luce.
- **Fase III (33-0%)**: sei ali, cielo rosso, raggi di luce rotanti e tre anelli d'urto
  da schivare saltando.
- Ogni fase ha una transizione con scoppio, titolo a schermo e spinta.
- Subisce al massimo 40 di danno per colpo, cosi' non si possono saltare le fasi.
- Alla morte lascia una **Spada Infuocata del Cancello**: colpisce col fuoco e col tasto
  destro evoca un pilastro di luce.
- La telecamera trema durante scatti, anelli e transizioni.

## Se vuoi modificare

- Vita e danno: `GateGuardianEntity.createAttributes()`.
- Soglie delle fasi: la riga con `0.66F` e `0.33F` in `customServerAiStep()`.
- Quante ali per fase: `HolyLayer.render`, il ciclo `for (int pair = 0; ...)`.
- Colori delle fasi: `phaseColor()`.
