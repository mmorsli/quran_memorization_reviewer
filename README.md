# Quran Memorization Reviewer

A free, non-profit Android app for people memorizing the Quran. It listens while you
recite a passage from memory and gives you an accuracy report: which words you said
correctly, which you skipped or changed, where you hesitated, and where you drifted
into a similar passage elsewhere.

It is built to be fair to reciters who are not native Arabic speakers, from any
region, and of any gender. Because the app already knows which passage you chose, it
checks each expected word rather than trying to transcribe Arabic perfectly, so an
accent that blurs a letter does not count as a memorization mistake.

- Riwaya: Hafs
- Interface: English and Arabic
- Runs fully offline on the phone

## Project layout

| Module | What it is |
| --- | --- |
| `matcher` | Pure Kotlin engine that compares a recitation with the expected text and builds the report. No Android dependencies, so it runs and is tested on any computer. |
| `app` | Android app (coming next): recording, speech recognition, and report screens. |

## Running the tests

```
./gradlew :matcher:test
```

## Data and model licenses

- Quran text: [Tanzil Project](https://tanzil.net), Creative Commons Attribution 3.0.
  The text must be used unmodified and credited, with a link to tanzil.net.
- Speech model: [FastConformer Quran](https://huggingface.co/Muno459/fastconformer-quran),
  NPL-1.1 (non-commercial only) on top of an NVIDIA CC-BY-4.0 base. This is why the app
  must stay free and non-profit. A paid or ad-supported version would need a different
  model, such as the Apache-2.0 Tarteel Whisper model.
