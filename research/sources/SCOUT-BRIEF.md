# SCOUT BRIEF — shared rules for every source-scout subagent (hearing-audio)

You are role `roles/02-source-scout.md` for the concept in this folder. Read `CHARTER.md`
first. You find LEADS; you do not judge them (role 03 does) and you do not analyse code.

## What the concept needs
An Android app plays the phone microphone into earphones for a hard-of-hearing listener.
It must make other people's speech clear, cut noise, and keep the wearer's own voice from
dominating, with as little delay as possible. It runs on an arm64 phone, in C++ inside an
Oboe audio callback at 48 kHz, and ships closed-source.

## Rules
1. Sweep your category from several angles (different phrasings, who-cites-whom, GitHub
   topic pages, "awesome" lists, paper reference lists). Say what you searched.
2. One line per lead, in exactly this shape:
   `URL | what it is | which RQ(s) | licence AS SHOWN ON THE PAGE or "not seen" | last
   activity AS SHOWN or "not seen" | how you found it | red flags`
3. Only report a URL you actually opened this run. Never write a version, star count, date,
   licence or latency number from memory: copy it from the page or write "not seen".
4. Do not dismiss anything. GPL / AGPL sources are still leads; write the licence.
5. Already registered (do not re-report unless you have a correction): the S-rows in
   `sources/SOURCES.md`.
6. Polite access only: no login walls, no CAPTCHA bypass, pause >= 2 s between requests to
   one site, prefer official pages and APIs.
7. Pause-safety: you cannot write files. Emit a text block `CHECKPOINT <n> - <HH:MM>` every
   3-5 leads, containing those leads in final form. Your final reply is the complete
   deliverable: a category table (found / none + why), the full lead list, and "angles for
   the next round". The main session saves your reply to the target file.
8. Stop at 40 leads or when two consecutive search angles return nothing new.
