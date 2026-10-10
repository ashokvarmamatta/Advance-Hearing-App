# CHARTER — hearing-audio (SEED, written by M1 on 2026-10-10; role 01 completes it)

## The user's ask, verbatim (2026-10-10)
> it was done by you  old models actually its not much perfect  i can t hear what  other
> speaking clearly toomuch noice and my voice combines,....tomuch clusy ,..... so audit it
> and lets do this i have D:\Ashok\olama\projects\research-roles  using this u need to get
> all ingo on audio related codes,repos,noise related,......everything that need our app to
> work perfect,.. but before after auditing if u know  or found issues fix them too get help
> of profesional sound enighinner,noise canceler enginer,..roles  act as them and do

Follow-up the same session:
> there is wired device if needed u can test on it

## Restatement
The Advance Hearing app (v1.3.0) does not do its job: other people's speech is unclear,
there is too much noise, and the wearer's own voice "combines" with what they hear. Two
pieces of work were requested, in this order:

1. **Audit the app and fix what is already known to be wrong** (done this session; see
   `analysis/FINDINGS-audit-v1.3.0.md`).
2. **Run this role library** to collect everything the app needs to work well: audio code,
   repositories, noise-reduction methods and the engineering knowledge of a sound engineer
   and a noise-cancellation engineer. Not started beyond this scaffold: the library
   requires the user's go-ahead before any subagent batch.

## Symptoms -> research questions (proposed; role 01 confirms with the user)
| RQ | Question | Symptom it serves |
|---|---|---|
| RQ1 | How do hearing aids and hearing apps stop the wearer's own voice from dominating: own-voice detection, two-microphone level difference, beamforming, compression settings? | "my voice combines" |
| RQ2 | Which real-time speech denoisers run on an arm64 phone, and what does each cost in latency, CPU, model size and licence? | "too much noise" |
| RQ3 | What end-to-end latency can an Android phone reach per output type, and how much latency can the wearer tolerate on their own voice? | "my voice combines" |
| RQ4 | How should amplification be done: single-band vs multiband WDRC, prescription rules, and which open implementations can be studied or reused? | "can't hear what others are speaking" |
| RQ5 | How is acoustic feedback (earphone -> mic) and echo controlled in open code? | noise / howl |
| RQ6 | Which Android capture paths give the cleanest signal and access to a second microphone? | all three |
| RQ7 | Which objective measures and test recordings let the offline harness score a change without a human listener? | "work perfect" needs a number |
| RQ8 | What do existing hearing-amplifier apps do and claim? | reference |

## Axes a source must cover
Method (denoise / WDRC / own-voice / feedback / capture / latency / metric) x form (code
repository, paper, platform documentation, shipped app) x constraint (runs real-time on
arm64, licence usable in a closed app, algorithmic latency in ms).

## Out of scope unless the user says otherwise
Whisper transcription quality; iOS; hardware hearing-aid fitting; cloud processing.

## Answers received 2026-10-10 (verbatim, second message of the day)
> ya send 2 scouts and and lets work on wired head phone or wired earphones  for now
> foucs in depth so i want person with def like hel can hear aduio clearly wit canceling
> his voice when hetalks and hears other persons,tv,....all other voices,...

Read as: Q-01 = WIRED headphones / earphones for now (Bluetooth deferred). The listener
is a deaf or hard-of-hearing person. Priority order: (1) cancel or suppress the wearer's
own voice while he talks (RQ1), (2) other people, the TV and every other voice stay
clearly audible (RQ2, RQ4). Depth over breadth. [inferred: the reading of "def" as
deaf / hard of hearing and of the priority order is mine.]
Still open: Q-02, Q-03, Q-04, Q-05, Q-06.

## Open questions for the user (role 01 asks these; nothing is assumed)
- Q-01 Which earphones are used day to day: wired, USB-C, or Bluetooth? (Bluetooth adds a
  delay no DSP can remove, and it changes which microphone the phone offers.)
- Q-02 Where is the phone during use: in the hand pointed at the talker, on a table, in a
  pocket?
- Q-03 Is there an audiogram or a known pattern of hearing loss (for example high
  frequencies worse)? It decides whether prescription rules (RQ4) matter.
- Q-04 Tier: Quick (top sources, hours), Standard (full registry, days) or Exhaustive?
- Q-05 May GPL / AGPL code be linked into the app, or is the app to stay closed? The seed
  assumes closed, because `docs/ROADMAP.md` in the app repo says permissive licences only.
- Q-06 Which language(s) do the people being listened to speak? Denoisers are trained
  mostly on English.
