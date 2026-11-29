# Speaker identification and voice profiles

**Future capability; no prototype or engine selected.** Identify enrolled people from normal speech without requiring a fixed phrase. Speech-to-text (STT) determines **what was said**; speaker identification estimates **who said it**; diarization segments **who spoke when**, initially with labels such as “speaker A”. Keep these components separate.

The [Android voice preview](Android.md#voice-preview) verifies microphone capture and a voice turn using sample service responses. It does not enrol speakers, create voice profiles or identify anyone.

## First prototype

- **Enrolment:** With the speaker's consent and owner approval, collect several natural utterances, show engine-reported progress or quality where available, and save a versioned profile. Prefer local storage of embeddings or engine profiles over permanent raw recordings; delete temporary audio after enrolment or evaluation. Voice profiles are still sensitive biometric data. Protect adding, changing and deleting them; require owner authentication for replacing the owner's profile.
- **Recognition:** Use push-to-talk or another explicit capture entry point initially. Detect speech, segment it, compare it against enrolled profiles and combine the result with STT before sending the turn to Roxie. Recognition and STT can run in either order or in parallel. A wake word and continuous or background capture are separate future decisions.
- **Abstain:** Return `known`, `unknown` or `ambiguous`. Reject poor-quality and low-scoring samples; consider the gap between the top two candidates. Calibrate thresholds per engine with local tests; the notes' `0.75` was illustrative. Scores are not calibrated probabilities or proof of identity.
- **Interface:** Pass a structured hint such as `{ speakerId, matchState, score, modelVersion, text, timestamp }`, with nullable ID for uncertain matches. Keep authentication and permissions separate from the hint. Raw audio and embeddings need not accompany the model request.

## Options to compare

| Candidate | Why evaluate it |
| --- | --- |
| Picovoice Eagle — [Android](https://picovoice.ai/docs/quick-start/eagle-android/), [Node.js](https://picovoice.ai/docs/quick-start/eagle-nodejs/), [Web](https://picovoice.ai/docs/api/eagle-web/) | On-device enrolment and scoring SDK for a quick experiment. Proprietary and requires a Picovoice account/AccessKey; review licensing, activation and offline requirements. |
| SpeechBrain [ECAPA-TDNN](https://huggingface.co/speechbrain/spkrec-ecapa-voxceleb) | Pretrained speaker embeddings for local similarity scoring. Evaluate packaging and device cost; a small Python service on the owner's hardware is an option, not an Android dependency decision. |
| [NVIDIA NeMo / TitaNet](https://docs.nvidia.com/nemo-framework/user-guide/latest/nemotoolkit/asr/speaker_recognition/intro.html) and [pyannote.audio](https://github.com/pyannote/pyannote-audio) | Alternatives to assess if the first pair does not fit. NeMo is a candidate for embeddings and multi-speaker work; pyannote is a candidate for diarization. Check applicable model access and licences. |

Benchmark Eagle and ECAPA with the same consented speakers and held-out clips, including unenrolled speakers, different microphones/distances, quiet/noisy rooms, different voice levels, speaking pace and day-to-day changes. Measure correct matches, false matches, unknown rejection, latency, CPU/memory and enrolment effort. Prefer the local/open option if results are comparable and acceptable; only consider the proprietary dependency if it offers a meaningful measured advantage. No custom model training is required for the first comparison.

For a small enrolled set, start by comparing profiles locally; don't add another vector index by default. Decide whether to build one profile from several samples or keep several profiles per person, how to store engine/version and quality metadata, and what re-enrolment requires before settling the schema.

## Security and later stages

**A speaker match is not authentication.** Replay, synthetic voice, similar voices, noise, illness and microphone changes can cause errors. An unknown voice asking for the owner's schedule must not receive private information; a high score must not authorise disclosure, payments, password access, unlocking or security changes. Use a separate trusted check such as device credentials or owner confirmation when appropriate.

Proposed order: single-speaker enrolment and unknown handling; then separately authorised speaker context; then diarization plus known-profile matching for multi-person conversations; finally optional household features. Example: align speaker turns and transcripts so “What did she just say?” can use authorised short-term context. Do not assume permanent transcripts, multi-user data ownership, shared memory, calendar access or owner/household/trusted/guest roles; those policies and integrations are not approved.
