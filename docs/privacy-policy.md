# NauticleBC privacy policy

*Last updated December 2026. This is the same text the app shows under Account → Privacy. Keep the two in step.*

NauticleBC is an independent study aid. It is not connected with Transport Canada. It has no ads, no tracking and no
analytics. This page says plainly what the app keeps, where it keeps it, and how to remove it.

## Without an account

Everything stays on the phone: the lessons you have finished, your quiz scores, the questions saved for review, your
reading settings, the ticket you chose, your knot practice, your oral practice marks, any exam dates you set, your sea time log and your logbook. None of it is sent
anywhere. Read-aloud and the examiner's voice in oral practice only use voices that run on the phone itself, so text is
not sent out to be spoken. Oral practice answers are not saved, only the mark you gave yourself. If you tap Speak your answer, the phone's own speech
recognition service (often Google's) turns your words into text; depending on the phone's settings it may do that on its
maker's servers. NauticleBC only receives the text.

## With an account

An account is optional. If you make one, the app keeps your email address, the name Google gives it if you sign in with
Google, a nickname if you choose one, and an account number made by the sign-in service. A copy of the study data listed above is saved to your
account, including everything you type into the sea time log and the logbook, such as vessel names, official numbers, dates,
ranks, engine hours, maintenance and notes. It is used only to give your data back to you on this or another phone.

## Where it is kept

Accounts and the cloud copy use Google Firebase (Firebase Authentication and Cloud Firestore). Google runs those
services under its own privacy terms. The database rules (`firestore.rules` in this repository) let only the signed-in
owner read or change their own copy. Nobody else using the app can see it. The one exception is the beta testers list
below, and only if you turn it on.

## The beta testers list

This is off unless you tick it. If you do, your nickname and the date you joined are shown to everyone who opens
What's new, as a thank-you for testing. Nothing else about you goes on the list: no email, no study data. Untick it on
the account screen to come off the list, and deleting your account takes you off it too. Pick a nickname you are happy
for others to see.

## What the app never does

It does not sell or share your data, show ads, track you across other apps, or read your location, contacts, photos or
camera.

## Removing your data

On the account screen, **Delete my account** removes the account, its cloud copy and any place on
the beta testers list straight away. Signing out keeps
the cloud copy so you can sign back in later. To remove what is on the phone, uninstall the app or clear its storage in
the phone settings.

## Contact, questions and changes

If what the app keeps ever changes, this page changes with it in the same update. For questions, bugs and feedback,
email nauticlebc@gmail.com, or use **Contact us** on the app's Account screen. A bug report from the app starts with the
app version and phone model, which you can delete before sending. We use your email only to answer you and fix the app,
and we do not add you to any list. Issues can also be raised on the project page:
https://github.com/ertas-del/NauticleBC/issues
