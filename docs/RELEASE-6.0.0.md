# INSFAV 6.0.0 — Final INSFAV release

INSFAV 6.0.0 is the final planned release of the original INSFAV application. The application remains usable. There is no forced migration, automatic uninstall, or automatic data removal. Further development and updates continue in INSFAV Plus.

## Highlights

- Ports the applicable INSFAV Plus favorites, original HD photo archive, thumbnail replacement history, queue ordering, fetcher lifecycle, notification, Keep Awake and recovery improvements while retaining INSFAV's package identity and AMOLED interface.
- Exports favorite usernames together with the existing collection JSON using the `insfav_plus_favorites` field. INSFAV Plus can import that field.
- Preserves existing collections, local image files and normal INSFAV usage.

## Move to INSFAV Plus

1. In INSFAV 6.0.0, open **Settings → Data & Diagnostics → Export Original JSON**. Save the backup somewhere safe. The exported JSON includes favorite usernames.
2. Install the latest [INSFAV Plus release](https://github.com/BlackWare-AI/INSFAV-Plus/releases/latest).
3. In Plus, open **Settings → Data & Diagnostics → Import JSON** and select the backup.
4. Select the same `.thumbnails` folder again in Plus. Android folder grants are app-specific.
5. Sign in to Instagram again in Plus. Instagram sessions and cookies are app-specific and are not transferred by the collection JSON. Other app settings also need to be configured again.

Do not uninstall INSFAV until you have confirmed the collections and favorites in Plus.

The original `.thumbnails` folder and its image files are not deleted by this process. Keep the INSFAV installation and its data until the imported collections and favorites have been checked in Plus.

## Verification boundary

CI and emulator checks do not replace physical-device interaction checks or live Instagram account verification. The 6.0.0 candidate must be built and signed with the existing release certificate. A different or unverified signing certificate must block publication.
