# Publishing to Google Play

Steps to go from this repository to a public Play Store listing. Items marked **(you)**
need the owner's accounts and cannot be done from code.

## 1. Host the speech model (once)

1. **(you)** Sign in to Hugging Face, open
   https://huggingface.co/Muno459/fastconformer-quran and accept the model's terms.
2. **(you)** Create a Hugging Face access token with read access
   (Settings > Access Tokens).
3. **(you)** In this GitHub repository, add it as a secret named `HF_TOKEN`
   (Settings > Secrets and variables > Actions > New repository secret).
4. **(you)** Run the **Publish speech model** workflow from the Actions tab. It
   shrinks the model to int8, checks that it runs, and publishes it as the `model-v1`
   release that the app downloads from on first launch.

The model's license (NPL-1.1) allows this only because the app is free and
non-profit: no price, no in-app purchases, no ads, no paid features. The workflow
publishes the license file with the model, as the license requires.

## 2. Try the app on a phone

Every pull request builds a debug APK. Open the pull request's **Checks** tab, open the
**Android app** run, and download `quran-reviewer-debug-apk` from its artifacts.
Install it on an Android phone (allow installs from unknown sources when asked).

## 3. Test with real reciters

Before a public release, ask 10 to 20 people to use it for a week: men and women,
native and non-native Arabic speakers, from different regions. Note any report that
marks a correctly recited word as a mistake.

## 4. Create the signing key (once)

**(you)** Create an upload key and keep it safe. Losing it makes updates harder.

```
keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

Release builds read the key from environment variables, so it is never committed:
`RELEASE_KEYSTORE_PATH`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`,
`RELEASE_KEY_PASSWORD`. Then build the bundle:

```
tools/fetch_quran_text.sh
./gradlew :app:bundleRelease
```

The upload file is `app/build/outputs/bundle/release/app-release.aab`.

## 5. Google Play Console

1. **(you)** Create a developer account at https://play.google.com/console
   (one-time registration fee; identity verification is required).
2. **(you)** Create the app: free, category Education.
3. Store listing: name, short and full description in English and Arabic, icon
   (512 x 512), feature graphic (1024 x 500), and at least 2 phone screenshots.
4. Privacy policy URL: the published `PRIVACY.md` (for example via GitHub Pages).
5. Data safety form: no data collected or shared; microphone audio is processed on
   the device only.
6. Content rating questionnaire and target audience.
7. New personal developer accounts must run a closed test with testers for a period
   before production access; check the current requirement in the Play Console.
8. Upload the `.aab` to the testing track, then promote to production.

## 6. Credits shown in the app

The Settings screen shows the credits the licenses require: Tanzil for the Quran text
(CC BY 3.0, unmodified, with a link to tanzil.net), and the speech model's license.
