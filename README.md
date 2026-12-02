# CavCals

## Firebase setup

The app needs `app/google-services.json`, which is not committed to the repo (it is gitignored).

To get it:

1. Open the Firebase console and go to **Project settings > General > Your apps**.
2. Select the Android app and download `google-services.json`.
3. Place it at `app/google-services.json`.

## Firestore rules

`firestore.rules` is the source of truth for who can read and write what. After changing it, deploy it:

```
firebase deploy --only firestore:rules
```

The Friends tab and the friend comparison on the Macro tab need these rules deployed. Until then,
those screens show "Couldn't load your friends".

## Friends

Friending is mutual: you send a request, and only after the other person accepts can either of
you see the other's meals. Only people who picked a username (Settings) can be searched for.

- `publicProfiles/{uid}`: `{username, usernameLower}`, the only part of a profile other users can
  read. Written together with the username; older accounts get one on their next app start.
- `friendRequests/{from}_{to}`: a pending request, visible only to the two people involved.
- `users/{uid}/friends/{friendUid}`: written on both sides when a request is accepted, deleted
  on both sides when either person removes the other.
- `users/{uid}/meals`: readable by the owner and by anyone in the owner's friends list.
