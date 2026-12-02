# Home gallery (workboat photos)

The header of the home screen is a swipeable gallery. The first slide is John Brillon's painting with
"Welcome, Mariner"; after it come up to 100 workboat photos. Credit John wherever the painting is used.

## Adding photos

1. Firebase console > Storage > create the default bucket if it does not exist yet (pick a Canadian region).
2. Publish `storage.rules` from this repo under Storage > Rules.
3. Make a folder called `gallery` and upload photos into it (JPG, PNG or WebP). Name them `001.jpg`, `002.jpg` and so on,
   because the app shows them in name order.
4. Reopen the app. No app update is needed.

Only the first 100 files (by name) are shown. Anything that is not an image is ignored.

## Photo size

The app downloads each photo as uploaded and shrinks it on the phone, so a full-size phone photo costs several MB of data
the first time it is seen (only the slide being shown and the next one are loaded). Resize photos to about 1600 px wide
before uploading when you can. Later option: the Firebase "Resize Images" extension, which needs the Blaze plan.

## Rights

Use only photos you took or have permission to use, and avoid clear shots of people who have not agreed to appear.
