# Android assistant

**Current app:** [Roxie for Android](../roxie-android/README.md) uses native Kotlin and Jetpack Compose. It opens to an animated, visual-only voice preview. **Text chat** opens the offline conversation screen with scripted replies and simulated memory approvals.

**Long-term goal:** Replace Google Assistant **as far as standard Android allows**, including performing supported phone actions. [Transaction tracking](Transactions.md) is a core use case. Voice, assistant invocation and phone integrations are not implemented.

## Text chat

- **New chat** starts a separate conversation. **Chats** restores saved conversations, drafts, and pending approvals from app-private storage.
- Replies support Markdown formatting and web links, without loading remote images or executing HTML.
- Review a proposal’s details before approving or declining. Sending is disabled until you make a choice. No real memory is changed during the preview.
- Long-press a message and choose **Undo from here** to remove that message and everything after it. [Install or build the app](../roxie-android/README.md#run-on-a-phone-or-emulator) to try the offline flow.

## Platform limits

Investigate [`ROLE_ASSISTANT`](https://developer.android.com/reference/android/app/role/RoleManager#ROLE_ASSISTANT), [`VoiceInteractionService`](https://developer.android.com/reference/android/service/voice/VoiceInteractionService) and assist activity options. Check role availability and user consent, then test which gesture, button or device entry points actually work on Rahul's target Android 15 phone. Do not promise wake-word, lock-screen or background microphone access before API and OEM testing.

| Capability | Approach to evaluate | Limit |
| --- | --- | --- |
| Open apps or take supported actions | Intents and public APIs; app-specific actions where available | Calls and SMS are not categorically impossible, but may require user interaction, a permission or a separate default-app role. Silent Wi-Fi/mobile-data toggles and protected settings are not general assistant powers. |
| Read notifications or SMS | User-granted [Notification Access](Transactions.md#capture-scope); SMS inbox access is a separate decision | Notification access is not an SMS inbox API and cannot guarantee complete capture. |
| Observe app usage or support focus | Usage Access (`PACKAGE_USAGE_STATS`); platform-dependent events | Not unrestricted monitoring or app control. An app-blocker example did not establish a Roxie requirement. |
| Automate UI or manage device policy | Accessibility with explicit enablement, or applicable managed-device APIs | Accessibility is sensitive, fragile and policy-restricted. Legacy Device Admin provides narrow policies such as lock, not general app control. Neither is an approved core dependency. |
| Run voice in the background | Assistant/audio APIs or eligible foreground service | Microphone access and background service starts are restricted; validate on the target device. |

Default-assistant selection does not confer OEM privileges. Root/Magisk, custom ROMs, privileged app installation, ADB-grantable special permissions and managed-device ownership were discussed, **not approved**. The target phone was reported to have a locked bootloader. A system partition path alone grants no blanket permissions; allowlists and applicable signing rules still matter. Do not assume a Play Store release or ask for broad SMS or Accessibility permissions without a new decision. Check the [Android platform docs](https://developer.android.com/) and then-current [Google Play permissions policy](https://support.google.com/googleplay/android-developer/answer/9888170) before implementing.

## Proposed first sequence

1. Verify native text chat and approval with a compatible Brain on the target device. Design dedicated device credentials before broader deployment.
2. Validate default-assistant invocation and quick capture on Android 15. Prototype push-to-talk as voice components become available.
3. Use synthetic, sanitised notification fixtures to validate [transaction capture and review](Transactions.md). Add authenticated, purpose-built sync only after deciding the data and consent boundaries.
4. Add STT, TTS, voice activity detection, notifications/reminders and supported phone actions in stages. Usage or accessibility integrations are optional later. Wake word, offline sync, exact release scope, supported devices and distribution remain open.
